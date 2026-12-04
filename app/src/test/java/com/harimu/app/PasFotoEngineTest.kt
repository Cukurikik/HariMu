package com.harimu.app

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.ai.BackgroundSegmenter
import com.harimu.app.core.ai.BasicFloodFillSegmenter
import com.harimu.app.core.ai.ResilientBackgroundSegmenter
import com.harimu.app.core.ai.SegmentationEngineUsed
import com.harimu.app.core.passfoto.PasFotoEngine
import com.harimu.app.core.toolapi.InputSpec
import com.harimu.app.core.toolapi.ToolGroup
import com.harimu.app.core.toolapi.ToolRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test Pas Foto — IMG-48 (Gelombang 1-B, QW-8).
 *
 * Engine murni (crop/resize/pemetaan param) diuji langsung; alur penuh
 * `process()` diuji dengan segmenter yang mesin FULL-nya selalu gagal sehingga
 * jalur fallback BASIC (flood fill tepi) yang deterministik yang berjalan —
 * pola yang sama dipakai `BackgroundSegmenterTest`, tanpa Play Services.
 * Adegan sintetis: latar putih + subjek persegi biru di tengah.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class PasFotoEngineTest {

    private val context: Context by lazy { ApplicationProvider.getApplicationContext() }

    private fun sampleScene(size: Int = 48): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.WHITE)
        for (y in size / 3 until 2 * size / 3) {
            for (x in size / 3 until 2 * size / 3) {
                bmp.setPixel(x, y, Color.rgb(20, 60, 200))
            }
        }
        return bmp
    }

    private fun deterministicSegmenter(): ResilientBackgroundSegmenter {
        val failingFull = object : BackgroundSegmenter {
            override val engineKind = SegmentationEngineUsed.MLKIT_SUBJECT
            override suspend fun segment(
                context: Context,
                source: Bitmap,
                request: com.harimu.app.core.ai.BackgroundRemovalRequest
            ): Bitmap = throw IllegalStateException("Play Services tidak tersedia")
        }
        return ResilientBackgroundSegmenter(failingFull, BasicFloodFillSegmenter)
    }

    @Test
    fun sizeFromParamDefaultsTo3x4() {
        assertEquals(PasFotoEngine.PasFotoSize.TIGA_EMPAT, PasFotoEngine.PasFotoSize.fromParam(""))
        assertEquals(PasFotoEngine.PasFotoSize.TIGA_EMPAT, PasFotoEngine.PasFotoSize.fromParam("3×4"))
        assertEquals(354, PasFotoEngine.PasFotoSize.TIGA_EMPAT.widthPx)
        assertEquals(472, PasFotoEngine.PasFotoSize.TIGA_EMPAT.heightPx)
    }

    @Test
    fun sizeFromParamRecognizes4x6() {
        assertEquals(PasFotoEngine.PasFotoSize.EMPAT_ENAM, PasFotoEngine.PasFotoSize.fromParam("4×6"))
        assertEquals(2, PasFotoEngine.PasFotoSize.EMPAT_ENAM.ratioW)
        assertEquals(3, PasFotoEngine.PasFotoSize.EMPAT_ENAM.ratioH)
        assertEquals(472, PasFotoEngine.PasFotoSize.EMPAT_ENAM.widthPx)
        assertEquals(709, PasFotoEngine.PasFotoSize.EMPAT_ENAM.heightPx)
    }

    @Test
    fun backgroundFromParamMapsToConventionalHex() {
        assertEquals("#E30613", PasFotoEngine.PasFotoBackground.fromParam("Merah").hex)
        assertEquals("#0057B8", PasFotoEngine.PasFotoBackground.fromParam("Biru").hex)
        assertEquals("#FFFFFF", PasFotoEngine.PasFotoBackground.fromParam("Putih").hex)
        assertEquals(PasFotoEngine.PasFotoBackground.MERAH, PasFotoEngine.PasFotoBackground.fromParam(""))
    }

    @Test
    fun cropToRatioCropsLandscapeTo3x4() {
        val src = Bitmap.createBitmap(48, 24, Bitmap.Config.ARGB_8888)
        val out = PasFotoEngine.cropToRatio(src, 3, 4)
        assertEquals(18, out.width)
        assertEquals(24, out.height)
    }

    @Test
    fun cropToRatioCropsPortraitTo2x3() {
        val src = Bitmap.createBitmap(24, 48, Bitmap.Config.ARGB_8888)
        val out = PasFotoEngine.cropToRatio(src, 2, 3)
        assertEquals(24, out.width)
        assertEquals(36, out.height)
    }

    @Test
    fun resizeExactScalesToPrintPixels() {
        val src = Bitmap.createBitmap(18, 24, Bitmap.Config.ARGB_8888)
        val out = PasFotoEngine.resizeExact(src, 354, 472)
        assertEquals(354, out.width)
        assertEquals(472, out.height)
    }

    @Test
    fun processReplacesBackgroundRedAndSizesTo3x4() = runBlocking {
        val src = sampleScene()
        val out = PasFotoEngine.process(
            context = context,
            src = src,
            size = PasFotoEngine.PasFotoSize.TIGA_EMPAT,
            background = PasFotoEngine.PasFotoBackground.MERAH,
            watermarkText = "",
            watermarkOpacityPercent = 60,
            segmenter = deterministicSegmenter()
        )
        assertEquals(354, out.width)
        assertEquals(472, out.height)
        // Sudut = latar yang sudah diganti merah; tengah = subjek biru dipertahankan.
        assertEquals(Color.parseColor("#E30613"), out.getPixel(0, 0))
        assertEquals(Color.rgb(20, 60, 200), out.getPixel(177, 236))
        out.recycle()
        src.recycle()
    }

    @Test
    fun process4x6ReplacesBackgroundBlue() = runBlocking {
        val src = sampleScene()
        val out = PasFotoEngine.process(
            context = context,
            src = src,
            size = PasFotoEngine.PasFotoSize.EMPAT_ENAM,
            background = PasFotoEngine.PasFotoBackground.BIRU,
            watermarkText = "",
            watermarkOpacityPercent = 60,
            segmenter = deterministicSegmenter()
        )
        assertEquals(472, out.width)
        assertEquals(709, out.height)
        assertEquals(Color.parseColor("#0057B8"), out.getPixel(0, 0))
        assertEquals(Color.rgb(20, 60, 200), out.getPixel(236, 354))
        out.recycle()
        src.recycle()
    }

    @Test
    fun processWithWatermarkKeepsPrintSize() = runBlocking {
        val src = sampleScene()
        val out = PasFotoEngine.process(
            context = context,
            src = src,
            size = PasFotoEngine.PasFotoSize.TIGA_EMPAT,
            background = PasFotoEngine.PasFotoBackground.PUTIH,
            watermarkText = "Hanya untuk keperluan melamar kerja",
            watermarkOpacityPercent = 60,
            segmenter = deterministicSegmenter()
        )
        assertEquals(354, out.width)
        assertEquals(472, out.height)
        assertFalse(out.isRecycled)
        out.recycle()
        src.recycle()
    }

    @Test
    fun img48RegisteredAsOnDeviceImageTool() {
        val tool = ToolRegistry.findById("IMG-48")
        assertNotNull("IMG-48 harus terdaftar di ToolRegistry", tool)
        assertEquals(ToolGroup.IMAGE, tool!!.group)
        assertFalse("Pas Foto on-device: tidak butuh jaringan", tool.requiresNetwork)
        assertFalse("Pas Foto on-device: tidak mengirim data pengguna ke mana pun", tool.requiresUploadConsent)
        assertEquals(InputSpec.SingleImage, tool.inputSpec)
        assertEquals(
            setOf("size", "background", "watermark", "watermarkOpacity", "format"),
            tool.params.map { it.key }.toSet()
        )
        assertTrue(tool.title(isEnglish = false).isNotBlank())
        assertTrue(tool.title(isEnglish = true).isNotBlank())
        assertTrue(tool.description(isEnglish = false).isNotBlank())
        assertTrue(tool.description(isEnglish = true).isNotBlank())
    }
}
