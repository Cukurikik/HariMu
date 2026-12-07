package com.harimu.app

import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.pdf.PdfSignatureEngine
import com.harimu.app.core.pdf.PdfSignatureEngine.VisualSignatureAppearance
import com.harimu.app.core.security.SecretBox
import com.harimu.app.core.security.VaultCryptoEngine
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationWidget
import java.io.File
import java.util.Calendar
import javax.crypto.spec.SecretKeySpec
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test tampilan tanda tangan visual PDF (tindak lanjut G2-B, PDF-22):
 * widget anotasi + appearance stream manual dengan nama, tanggal, alasan,
 * dan lokasi — mengikuti pola `PdfSignatureTest` (Robolectric + `HariMuApp` +
 * `PDFBoxResourceLoader.init` + seam `SecretBox.keyProviderForTest`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class PdfVisualSignatureTest {

    private lateinit var app: HariMuApp

    private val testKey = SecretKeySpec(ByteArray(32) { (it + 7).toByte() }, "AES")

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        PDFBoxResourceLoader.init(app)
        SecretBox.keyProviderForTest = { testKey }
    }

    @After
    fun tearDown() {
        SecretBox.keyProviderForTest = null
    }

    private fun createSamplePdf(file: File, pages: Int, text: String) {
        PDDocument().use { doc ->
            repeat(pages) { index ->
                val page = PDPage(PDRectangle.A4)
                doc.addPage(page)
                PDPageContentStream(doc, page).use { stream ->
                    stream.beginText()
                    stream.setFont(PDType1Font.HELVETICA, 12f)
                    stream.newLineAtOffset(56f, 760f)
                    stream.showText("$text ${index + 1}")
                    stream.endText()
                }
            }
            doc.save(file)
        }
    }

    private fun signSample(
        source: File,
        alias: String,
        appearance: VisualSignatureAppearance?,
        signerName: String = "Andi Wijaya"
    ): File {
        val key = VaultCryptoEngine.generateKey(alias, "RSA", 2048)
        val dest = File(app.cacheDir, "visual_signed_$alias.pdf")
        PdfSignatureEngine.signPdf(
            app,
            app.container.storage,
            Uri.fromFile(source),
            dest,
            key,
            signerName,
            "Pengujian visual",
            "Jakarta",
            appearance = appearance
        )
        return dest
    }

    private fun createSamplePdfWithOffsetCropBox(file: File, lowerLeftX: Float, lowerLeftY: Float) {
        PDDocument().use { doc ->
            val page = PDPage(PDRectangle.A4)
            page.cropBox = PDRectangle(lowerLeftX, lowerLeftY, PDRectangle.A4.width, PDRectangle.A4.height)
            doc.addPage(page)
            PDPageContentStream(doc, page).use { stream ->
                stream.beginText()
                stream.setFont(PDType1Font.HELVETICA, 12f)
                stream.newLineAtOffset(lowerLeftX + 56f, lowerLeftY + 700f)
                stream.showText("Dokumen uji cropBox ber-offset")
                stream.endText()
            }
            doc.save(file)
        }
    }

    /** Widget tanda tangan per halaman: (indeks halaman, kotak, isi stream /AP). */
    private fun signatureWidgets(file: File): List<Triple<Int, PDRectangle, String>> {
        PDDocument.load(file).use { doc ->
            val found = mutableListOf<Triple<Int, PDRectangle, String>>()
            for (pageIndex in 0 until doc.numberOfPages) {
                val page = doc.getPage(pageIndex)
                for (widget in page.annotations.filterIsInstance<PDAnnotationWidget>()) {
                    val stream = widget.normalAppearanceStream
                    val text = stream?.cosObject?.unfilteredStream
                        ?.readBytes()?.toString(Charsets.ISO_8859_1).orEmpty()
                    found.add(Triple(pageIndex, widget.rectangle, text))
                }
            }
            return found
        }
    }

    @Test
    fun defaultAppearance_onLastPage_validWidgetWithSignerName() {
        val source = File(app.cacheDir, "visual_default_plain.pdf")
        createSamplePdf(source, 3, "Dokumen uji visual default")
        val signed = signSample(source, "kunci-visual-default", VisualSignatureAppearance())
        val checks = PdfSignatureEngine.verifyPdfSignatures(app, signed)
        assertEquals(1, checks.size)
        assertTrue("Tanda tangan visual harus tetap valid kriptografis", checks.first().valid)

        val widgets = signatureWidgets(signed)
        assertEquals("Satu widget tanda tangan harus ada", 1, widgets.size)
        val (pageIndex, rect, streamText) = widgets.first()
        assertEquals("Default pageIndex null = halaman terakhir", 2, pageIndex)
        assertEquals(36f, rect.lowerLeftX, 0.001f)
        assertEquals(36f, rect.lowerLeftY, 0.001f)
        assertEquals(200f, rect.width, 0.001f)
        assertEquals(60f, rect.height, 0.001f)
        assertTrue("Stream /AP harus memuat nama penandatangan", streamText.contains("Andi Wijaya"))
        assertTrue("Stream /AP harus memuat lokasi", streamText.contains("Jakarta"))
        assertTrue("Stream /AP harus memuat alasan", streamText.contains("Pengujian visual"))
        val year = Calendar.getInstance().get(Calendar.YEAR).toString()
        assertTrue("Stream /AP harus memuat tahun tanda tangan", streamText.contains(year))
    }

    @Test
    fun explicitFirstPage_appearanceOnFirstPageOnly() {
        val source = File(app.cacheDir, "visual_first_plain.pdf")
        createSamplePdf(source, 3, "Dokumen uji visual halaman pertama")
        val rect = PDRectangle(50f, 700f, 180f, 50f)
        val signed = signSample(
            source,
            "kunci-visual-first",
            VisualSignatureAppearance(pageIndex = 0, rect = rect)
        )
        val checks = PdfSignatureEngine.verifyPdfSignatures(app, signed)
        assertEquals(1, checks.size)
        assertTrue(checks.first().valid)

        val widgets = signatureWidgets(signed)
        assertEquals(1, widgets.size)
        val (pageIndex, foundRect, streamText) = widgets.first()
        assertEquals("pageIndex 0 = halaman pertama", 0, pageIndex)
        assertEquals(50f, foundRect.lowerLeftX, 0.001f)
        assertEquals(700f, foundRect.lowerLeftY, 0.001f)
        assertEquals(180f, foundRect.width, 0.001f)
        assertEquals(50f, foundRect.height, 0.001f)
        assertTrue(streamText.contains("Andi Wijaya"))
    }

    @Test
    fun noAppearance_noWidget_backwardCompatible() {
        val source = File(app.cacheDir, "visual_none_plain.pdf")
        createSamplePdf(source, 2, "Dokumen uji tanpa visual")
        val signed = signSample(source, "kunci-visual-none", null)
        val checks = PdfSignatureEngine.verifyPdfSignatures(app, signed)
        assertEquals(1, checks.size)
        assertTrue("Tanda tangan tanpa visual harus tetap valid", checks.first().valid)
        assertTrue(
            "Tanpa appearance tidak boleh ada widget tanda tangan",
            signatureWidgets(signed).isEmpty()
        )
    }

    @Test
    fun pageIndexTooLarge_throwsIllegalArgument() {
        val source = File(app.cacheDir, "visual_range_plain.pdf")
        createSamplePdf(source, 3, "Dokumen uji rentang halaman")
        val thrown = runCatching {
            signSample(source, "kunci-visual-range", VisualSignatureAppearance(pageIndex = 3))
        }.exceptionOrNull()
        assertNotNull("pageIndex di luar rentang harus ditolak", thrown)
        assertTrue(thrown is IllegalArgumentException)
        assertTrue(
            "Pesan harus menyebut halaman di luar rentang",
            thrown?.message.orEmpty().contains("di luar rentang")
        )
    }

    @Test
    fun pageIndexNegative_throwsIllegalArgument() {
        val source = File(app.cacheDir, "visual_negative_plain.pdf")
        createSamplePdf(source, 3, "Dokumen uji halaman negatif")
        val thrown = runCatching {
            signSample(source, "kunci-visual-negative", VisualSignatureAppearance(pageIndex = -1))
        }.exceptionOrNull()
        assertNotNull("pageIndex negatif harus ditolak", thrown)
        assertTrue(thrown is IllegalArgumentException)
        assertTrue(
            "Pesan harus menyebut halaman di luar rentang",
            thrown?.message.orEmpty().contains("di luar rentang")
        )
    }

    @Test
    fun rectZeroWidth_throwsIllegalArgument() {
        val source = File(app.cacheDir, "visual_zerowidth_plain.pdf")
        createSamplePdf(source, 1, "Dokumen uji kotak nol")
        val thrown = runCatching {
            signSample(
                source,
                "kunci-visual-zerowidth",
                VisualSignatureAppearance(rect = PDRectangle(36f, 36f, 0f, 60f))
            )
        }.exceptionOrNull()
        assertNotNull("Kotak lebar 0 harus ditolak", thrown)
        assertTrue(thrown is IllegalArgumentException)
        assertTrue(
            "Pesan harus menyebut lebar dan tinggi minimal",
            thrown?.message.orEmpty().contains("lebar dan tinggi")
        )
    }

    @Test
    fun rectOutsidePage_throwsIllegalArgument() {
        val source = File(app.cacheDir, "visual_outside_plain.pdf")
        createSamplePdf(source, 1, "Dokumen uji kotak di luar halaman")
        val thrown = runCatching {
            signSample(
                source,
                "kunci-visual-outside",
                VisualSignatureAppearance(rect = PDRectangle(500f, 36f, 200f, 60f))
            )
        }.exceptionOrNull()
        assertNotNull("Kotak di luar halaman harus ditolak", thrown)
        assertTrue(thrown is IllegalArgumentException)
        assertTrue(
            "Pesan harus menyebut kotak di luar batas halaman",
            thrown?.message.orEmpty().contains("di luar batas halaman")
        )
    }

    @Test
    fun offsetCropBox_defaultAppearance_shiftedByCropBoxOrigin() {
        val source = File(app.cacheDir, "visual_offset_cropbox_plain.pdf")
        createSamplePdfWithOffsetCropBox(source, 100f, 100f)
        val signed = signSample(source, "kunci-visual-offset", VisualSignatureAppearance())
        val checks = PdfSignatureEngine.verifyPdfSignatures(app, signed)
        assertEquals(1, checks.size)
        assertTrue("Tanda tangan visual di PDF cropBox ber-offset harus tetap valid", checks.first().valid)

        val widgets = signatureWidgets(signed)
        assertEquals("Satu widget tanda tangan harus ada", 1, widgets.size)
        val (pageIndex, rect, streamText) = widgets.first()
        assertEquals("Satu halaman saja", 0, pageIndex)
        assertEquals(136f, rect.lowerLeftX, 0.001f)
        assertEquals(136f, rect.lowerLeftY, 0.001f)
        assertEquals(200f, rect.width, 0.001f)
        assertEquals(60f, rect.height, 0.001f)
        assertTrue("Stream /AP harus memuat nama penandatangan", streamText.contains("Andi Wijaya"))
    }

    @Test
    fun nonLatinSignerName_fallsBackToKeyAlias() {
        val source = File(app.cacheDir, "visual_nonlatin_plain.pdf")
        createSamplePdf(source, 1, "Dokumen uji nama non-Latin")
        val signed = signSample(
            source,
            "kunci-visual-cjk",
            VisualSignatureAppearance(),
            signerName = "张三"
        )
        val checks = PdfSignatureEngine.verifyPdfSignatures(app, signed)
        assertEquals(1, checks.size)
        assertTrue("Tanda tangan dengan nama non-Latin harus tetap valid", checks.first().valid)

        val widgets = signatureWidgets(signed)
        assertEquals("Satu widget tanda tangan harus ada", 1, widgets.size)
        val streamText = widgets.first().third
        assertTrue(
            "Nama non-Latin harus diganti alias kunci di stream /AP",
            streamText.contains("kunci-visual-cjk")
        )
    }

    @Test
    fun rectTooSmall_throwsIllegalArgument() {
        val source = File(app.cacheDir, "visual_toosmall_plain.pdf")
        createSamplePdf(source, 1, "Dokumen uji kotak terlalu kecil")
        val thrown = runCatching {
            signSample(
                source,
                "kunci-visual-toosmall",
                VisualSignatureAppearance(rect = PDRectangle(36f, 36f, 10f, 5f))
            )
        }.exceptionOrNull()
        assertNotNull("Kotak 10x5 pt harus ditolak", thrown)
        assertTrue(thrown is IllegalArgumentException)
        assertTrue(
            "Pesan harus menyebut lebar dan tinggi minimal",
            thrown?.message.orEmpty().contains("lebar dan tinggi")
        )
    }
}
