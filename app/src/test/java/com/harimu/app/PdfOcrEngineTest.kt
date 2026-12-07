package com.harimu.app

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.pdf.PdfOcrEngine
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Validasi header `*.traineddata` (PDF-15): berkas rusak / halaman error
 * yang kebetulan >200 KB harus ditolak SEBELUM `TessBaseAPI.init`, dan
 * diperlakukan sebagai belum terpasang agar diunduh ulang.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class PdfOcrEngineTest {

    private val context: Context by lazy { ApplicationProvider.getApplicationContext() }

    @Before
    fun clearTessdata() {
        File(context.filesDir, "tessdata").deleteRecursively()
    }

    private fun traineddataFile(code: String): File = File(PdfOcrEngine.dataDir(context), "$code.traineddata")

    private fun writeBytes(code: String, bytes: ByteArray) {
        val file = traineddataFile(code)
        file.parentFile?.mkdirs()
        file.writeBytes(bytes)
    }

    /**
     * Berkas traineddata valid sintetik — struktur yang sama dengan
     * `eng.traineddata` asli tessdata_fast: int32 LE jumlah entri (24),
     * tabel offset int64 LE, entri versi "4.00.00alpha:eng:test" di indeks 23.
     */
    private fun writeValidTraineddata(code: String) {
        val offsets = LongArray(24) { -1L }
        offsets[17] = 196L
        offsets[18] = 196L + 250_000L
        offsets[19] = offsets[18] + 100L
        offsets[21] = offsets[19] + 100L
        offsets[22] = offsets[21] + 100L
        val version = "4.00.00alpha:eng:test".toByteArray(Charsets.US_ASCII)
        offsets[23] = offsets[22] + 100L
        val total = (offsets[23] + version.size).toInt()
        val bytes = ByteArray(total)
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        buffer.putInt(24)
        offsets.forEach { buffer.putLong(it) }
        bytes.fill(0x01, 196, 196 + 250_000)
        version.copyInto(bytes, offsets[23].toInt())
        writeBytes(code, bytes)
    }

    @Test
    fun installed_menolakFileKorupBerukuranBesar() {
        writeBytes("eng", ByteArray(300_000) { 0xFF.toByte() })
        assertFalse("Sampah 300 KB bukan traineddata valid", PdfOcrEngine.installed(context, "eng"))
        assertTrue(PdfOcrEngine.missing(context, listOf("eng")).contains("eng"))
    }

    @Test
    fun installed_menolakHalamanHtmlError() {
        val html = "<!DOCTYPE html><html><body>404 Not Found</body></html>".toByteArray(Charsets.US_ASCII)
        val bytes = ByteArray(250_000)
        html.copyInto(bytes)
        writeBytes("ara", bytes)
        assertFalse("Halaman HTML bukan traineddata valid", PdfOcrEngine.installed(context, "ara"))
    }

    @Test
    fun installed_menerimaFileDenganHeaderValid() {
        writeValidTraineddata("ind")
        assertTrue(PdfOcrEngine.installed(context, "ind"))
        assertTrue(PdfOcrEngine.missing(context, listOf("ind")).isEmpty())
    }

    @Test
    fun recognize_menolakDataKorupSebelumInit() {
        writeBytes("rus", ByteArray(300_000) { 0x7F })
        val bitmap = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
        val error = assertThrows(IllegalArgumentException::class.java) {
            PdfOcrEngine.recognize(context, bitmap, listOf("rus"))
        }
        assertTrue("Pesan harus menyebut data rusak", error.message.orEmpty().contains("rusak"))
        assertTrue(
            "Pesan harus menunjuk unduh ulang saat online",
            error.message.orEmpty().contains("unduh ulang")
        )
        bitmap.recycle()
    }

    @Test
    fun recognize_menolakDataBelumAdaDenganPesanInternet() {
        val bitmap = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
        val error = assertThrows(IllegalArgumentException::class.java) {
            PdfOcrEngine.recognize(context, bitmap, listOf("spa"))
        }
        assertTrue("Pesan harus menyebut data belum ada", error.message.orEmpty().contains("belum ada"))
        assertTrue("Pesan harus menyebut perlu internet", error.message.orEmpty().contains("internet"))
        bitmap.recycle()
    }
}
