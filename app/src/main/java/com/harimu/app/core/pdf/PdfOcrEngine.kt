package com.harimu.app.core.pdf

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * OCR on-device memakai Tesseract4Android (Apache-2.0). Data bahasa (`*.traineddata`) diunduh
 * ke `filesDir/tessdata` saat pertama dipakai — tidak dibundel di APK agar tetap ringan.
 *
 * Sumber data: tessdata_fast resmi proyek Tesseract (Apache-2.0). Berkas tidak punya checksum
 * publik per bahasa, jadi integritas diverifikasi dengan ukuran minimum + struktur header
 * traineddata ([isValidTraineddata]: jumlah entri, tabel offset, entri versi). Berkas rusak
 * atau halaman error yang tersimpan sebagai `*.traineddata` ditolak sebelum `api.init` dan
 * diperlakukan sebagai belum terpasang, sehingga diunduh ulang saat online.
 */
object PdfOcrEngine {

    data class OcrLanguage(val code: String, val labelId: String, val labelEn: String)

    val LANGUAGES: List<OcrLanguage> = listOf(
        OcrLanguage("ind", "Indonesia", "Indonesian"),
        OcrLanguage("eng", "Inggris", "English"),
        OcrLanguage("ara", "Arab", "Arabic"),
        OcrLanguage("chi_sim", "Tionghoa Sederhana", "Chinese (Simplified)"),
        OcrLanguage("jpn", "Jepang", "Japanese"),
        OcrLanguage("kor", "Korea", "Korean"),
        OcrLanguage("rus", "Rusia", "Russian"),
        OcrLanguage("spa", "Spanyol", "Spanish")
    )

    private const val DOWNLOAD_BASE = "https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/main"
    private const val MIN_BYTES = 200_000L

    /** Indeks entri versi di tabel offset traineddata (TESSDATA_VERSION). */
    private const val TRAINEDDATA_VERSION_ENTRY = 23

    /** Batas kewarasan jumlah entri — file asli punya 24; sampah acak hampir pasti di luar ini. */
    private const val MAX_TRAINEDDATA_ENTRIES = 64

    /**
     * Validasi struktur header berkas `*.traineddata` (format Tesseract,
     * `src/ccutil/tessdatamanager.h`): int32 LE jumlah entri, lalu tabel offset
     * int64 LE (satu per entri, -1 = entri tidak ada), dan entri versi
     * (indeks 23) yang diawali angka versi ("4." / "5.").
     *
     * Diverifikasi pada `eng.traineddata` asli tessdata_fast (4.113.088 byte,
     * 24 entri, 7 hadir, offset monoton naik, versi "4.00.00alpha:eng:…").
     * Berkas sampah, HTML halaman error, atau unduhan terpotong yang
     * kebetulan >200 KB ditolak di sini — bukan di `api.init`.
     */
    fun isValidTraineddata(file: File): Boolean {
        if (!file.isFile || file.length() <= MIN_BYTES) return false
        return try {
            RandomAccessFile(file, "r").use { raf ->
                val numEntries = raf.readInt32Le()
                if (numEntries <= 0 || numEntries > MAX_TRAINEDDATA_ENTRIES) return false
                val headerEnd = 4L + numEntries * 8L
                if (file.length() < headerEnd) return false
                var previous = -1L
                var present = 0
                var versionOffset = -1L
                for (i in 0 until numEntries) {
                    val offset = raf.readInt64Le()
                    if (i == TRAINEDDATA_VERSION_ENTRY) versionOffset = offset
                    if (offset < 0) continue
                    if (offset < headerEnd || offset >= file.length()) return false
                    if (offset < previous) return false
                    previous = offset
                    present++
                }
                if (present == 0) return false
                if (numEntries <= TRAINEDDATA_VERSION_ENTRY || versionOffset < 0) return false
                raf.seek(versionOffset)
                val versionBytes = ByteArray(16)
                val read = raf.read(versionBytes)
                if (read < 3) return false
                val version = String(versionBytes, 0, read, Charsets.US_ASCII)
                version[0].isDigit() && version[1] == '.'
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun RandomAccessFile.readInt32Le(): Int {
        val bytes = ByteArray(4)
        readFully(bytes)
        return (bytes[0].toInt() and 0xFF) or
            ((bytes[1].toInt() and 0xFF) shl 8) or
            ((bytes[2].toInt() and 0xFF) shl 16) or
            ((bytes[3].toInt() and 0xFF) shl 24)
    }

    private fun RandomAccessFile.readInt64Le(): Long {
        val bytes = ByteArray(8)
        readFully(bytes)
        var value = 0L
        for (i in 7 downTo 0) value = (value shl 8) or (bytes[i].toLong() and 0xFF)
        return value
    }

    fun codeFromLabel(label: String): String =
        LANGUAGES.firstOrNull { label.equals(it.labelId, true) || label.equals(it.labelEn, true) }?.code
            ?: if (LANGUAGES.any { it.code == label }) label else "eng"

    fun dataDir(context: Context): File = File(context.filesDir, "tessdata").apply { mkdirs() }

    /**
     * Terpasang = berkas ada DAN lolos [isValidTraineddata]. Berkas rusak
     * diperlakukan sebagai belum terpasang, jadi [ensureTrainedData]
     * mengunduhnya ulang alih-alih gagal di `api.init`.
     */
    fun installed(context: Context, code: String): Boolean =
        isValidTraineddata(File(dataDir(context), "$code.traineddata"))

    fun missing(context: Context, codes: List<String>): List<String> =
        codes.distinct().filterNot { installed(context, it) }

    /** Unduh data bahasa yang belum ada. [onProgress] menerima 0..100. */
    suspend fun ensureTrainedData(
        context: Context,
        codes: List<String>,
        isEnglish: Boolean = false,
        onProgress: suspend (Int, String) -> Unit = { _, _ -> }
    ) = withContext(Dispatchers.IO) {
        val needed = missing(context, codes)
        needed.forEachIndexed { index, code ->
            onProgress(
                index * 100 / needed.size,
                if (isEnglish) "Downloading OCR data: $code" else "Mengunduh data OCR: $code"
            )
            downloadLanguage(context, code, isEnglish)
        }
        onProgress(100, if (isEnglish) "OCR data ready" else "Data OCR siap")
    }

    private fun downloadLanguage(context: Context, code: String, isEnglish: Boolean = false) {
        val target = File(dataDir(context), "$code.traineddata")
        val temp = File(dataDir(context), "$code.traineddata.part")
        val connection = (URL("$DOWNLOAD_BASE/$code.traineddata").openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 60_000
            instanceFollowRedirects = true
            requestMethod = "GET"
        }
        try {
            // Hanya kegagalan membangun koneksi yang diterjemahkan sebagai
            // "tidak ada internet". Gagal tulis disk / putus di tengah
            // unduh dibiarkan apa adanya — bukan masalah koneksi.
            val inputStream = try {
                if (connection.responseCode !in 200..299) {
                    error(
                        if (isEnglish) {
                            "Failed to download $code (HTTP ${connection.responseCode}). " +
                                "Check your connection and retry when online."
                        } else {
                            "Unduh $code gagal (HTTP ${connection.responseCode}). " +
                                "Periksa koneksi lalu coba lagi saat online."
                        }
                    )
                }
                connection.inputStream
            } catch (e: IOException) {
                throw IOException(
                    if (isEnglish) {
                        "No internet connection. Download OCR data for $code when the device is online."
                    } else {
                        "Tidak ada koneksi internet. Unduh data OCR $code saat perangkat online."
                    },
                    e
                )
            }
            inputStream.use { input ->
                temp.outputStream().use { output -> input.copyTo(output, 64 * 1024) }
            }
            require(isValidTraineddata(temp)) {
                if (isEnglish) {
                    "Invalid $code language data (corrupt header or ${temp.length()} bytes). " +
                        "Check your connection and retry."
                } else {
                    "Data bahasa $code tidak valid (header rusak atau ${temp.length()} byte). " +
                        "Periksa koneksi lalu coba lagi."
                }
            }
            if (target.exists()) target.delete()
            require(temp.renameTo(target)) {
                if (isEnglish) "Failed to save $code language data" else "Gagal menyimpan data bahasa $code"
            }
        } finally {
            connection.disconnect()
            if (temp.exists()) temp.delete()
        }
    }

    /** OCR satu bitmap. Melempar error jelas bila data bahasa belum tersedia / rusak. */
    fun recognize(context: Context, bitmap: Bitmap, codes: List<String>, isEnglish: Boolean = false): String {
        val resolved = codes.ifEmpty { listOf("eng") }.distinct()
        val absent = missing(context, resolved)
        require(absent.isEmpty()) {
            // Berkas rusak sudah masuk `absent` (installed() memakai header) —
            // bedakan pesannya: rusak = unduh ulang, belum ada = unduh dulu.
            val corrupt = absent.filter { File(dataDir(context), "$it.traineddata").isFile }
            if (corrupt.isNotEmpty()) {
                if (isEnglish) {
                    "OCR data for ${corrupt.joinToString(", ")} is corrupt or incomplete. " +
                        "Run this tool again while online to re-download it."
                } else {
                    "Data OCR ${corrupt.joinToString(", ")} rusak atau tidak lengkap. " +
                        "Jalankan lagi tool ini saat perangkat online untuk mengunduh ulang."
                }
            } else if (isEnglish) {
                "Missing OCR data: ${absent.joinToString(", ")}. " +
                    "Download language data first (needs internet)."
            } else {
                "Data OCR belum ada: ${absent.joinToString(", ")}. " +
                    "Jalankan unduhan data bahasa dahulu (perlu internet)."
            }
        }
        val api = TessBaseAPI()
        try {
            val ok = api.init(
                dataDir(context).absolutePath,
                resolved.joinToString("+"),
                TessBaseAPI.OEM_LSTM_ONLY
            )
            check(ok) {
                if (isEnglish) {
                    "OCR engine failed to initialize for ${resolved.joinToString("+")}"
                } else {
                    "Mesin OCR gagal diinisialisasi untuk ${resolved.joinToString("+")}"
                }
            }
            api.setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO)
            val width = bitmap.width
            val height = bitmap.height
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            val rgba = ByteArray(width * height * 4)
            for (i in pixels.indices) {
                val p = pixels[i]
                val off = i * 4
                rgba[off] = ((p shr 16) and 0xFF).toByte()
                rgba[off + 1] = ((p shr 8) and 0xFF).toByte()
                rgba[off + 2] = (p and 0xFF).toByte()
                rgba[off + 3] = ((p shr 24) and 0xFF).toByte()
            }
            api.setImage(rgba, width, height, 4, width * 4)
            val text = api.getUTF8Text() ?: ""
            Log.d("PdfOcrEngine", "OCR ${resolved.joinToString("+")} conf=${api.meanConfidence()}")
            return text.trim()
        } finally {
            runCatching { api.recycle() }
        }
    }
}
