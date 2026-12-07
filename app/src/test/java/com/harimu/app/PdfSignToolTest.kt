package com.harimu.app

import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.data.VaultKeyEntity
import com.harimu.app.core.pdf.PdfSignatureEngine
import com.harimu.app.core.security.SecretBox
import com.harimu.app.core.security.VaultCryptoEngine
import com.harimu.app.core.toolapi.Tool
import com.harimu.app.core.toolapi.ToolContext
import com.harimu.app.core.toolapi.ToolGroup
import com.harimu.app.core.toolapi.ToolInput
import com.harimu.app.core.toolapi.ToolProgress
import com.harimu.app.core.toolapi.ToolRegistry
import com.harimu.app.core.toolapi.ToolResult
import com.harimu.app.core.toolapi.VaultKeyLookup
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationWidget
import java.io.File
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowStatFs

/**
 * Test tool PDF-22 "Tanda Tangan Digital PDF" (G2-B): mode Tandatangani dan
 * Verifikasi lewat [ToolRegistry] dengan `VaultKeyLookup` palsu, mengikuti pola
 * `PdfVaultAndStudioTest` (Robolectric + `HariMuApp` + `ShadowStatFs` untuk
 * direktori output) dan `AiTokenSecretBoxTest` (seam `SecretBox.keyProviderForTest`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class PdfSignToolTest {

    private lateinit var app: HariMuApp
    private lateinit var ctx: ToolContext

    private val testKey = SecretKeySpec(ByteArray(32) { (it + 7).toByte() }, "AES")

    private class FakeVaultKeyLookup(private val keys: Map<String, VaultKeyEntity>) : VaultKeyLookup {
        override suspend fun byAlias(alias: String): VaultKeyEntity? = keys[alias]
        override suspend fun aliases(): List<String> = keys.keys.toList()
    }

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        PDFBoxResourceLoader.init(app)
        SecretBox.keyProviderForTest = { testKey }
        val rsa = VaultCryptoEngine.generateKey("kunci-rsa", "RSA", 2048)
        val aes = VaultCryptoEngine.generateKey("kunci-aes", "AES", 256)
        val lookup = FakeVaultKeyLookup(mapOf("kunci-rsa" to rsa, "kunci-aes" to aes))
        ctx = ToolContext(
            appContext = app,
            storage = app.container.storage,
            isEnglish = false,
            vaultKeys = lookup
        )
        ShadowStatFs.registerStats(
            app.container.storage.outputsDir.absolutePath,
            2 * 1024 * 1024,
            2 * 1024 * 1024,
            2 * 1024 * 1024
        )
    }

    @After
    fun tearDown() {
        SecretBox.keyProviderForTest = null
    }

    private fun createSamplePdf(file: File, text: String) {
        PDDocument().use { doc ->
            val page = PDPage(PDRectangle.A4)
            doc.addPage(page)
            PDPageContentStream(doc, page).use { stream ->
                stream.beginText()
                stream.setFont(PDType1Font.HELVETICA, 12f)
                stream.newLineAtOffset(56f, 760f)
                stream.showText(text)
                stream.endText()
            }
            doc.save(file)
        }
    }

    private fun runTool(tool: Tool, input: ToolInput): ToolResult = runBlocking {
        var terminal: ToolResult? = null
        tool.run(ctx, input).collect { progress ->
            if (progress is ToolProgress.Done) terminal = progress.result
        }
        terminal ?: error("Tool tidak menghasilkan Done")
    }

    private fun signInput(file: File, alias: String, signerName: String = "Andi Wijaya", visual: Boolean? = null) =
        ToolInput(
            uris = listOf(Uri.fromFile(file)),
            params = mapOf(
                "mode" to "Tandatangani",
                "keyAlias" to alias,
                "signerName" to signerName,
                "reason" to "",
                "location" to ""
            ) + (if (visual == null) emptyMap() else mapOf("visual" to visual))
        )

    private fun signatureWidgetCount(file: File): Int {
        PDDocument.load(file).use { doc ->
            var count = 0
            for (pageIndex in 0 until doc.numberOfPages) {
                count += doc.getPage(pageIndex).annotations
                    .filterIsInstance<PDAnnotationWidget>().size
            }
            return count
        }
    }

    private fun verifyInput(file: File) = ToolInput(
        uris = listOf(Uri.fromFile(file)),
        params = mapOf("mode" to "Verifikasi")
    )

    @Test
    fun pdf22_registeredWithCorrectMetadata() {
        val tool = ToolRegistry.findById("PDF-22") ?: error("PDF-22 harus terdaftar")
        assertEquals(ToolGroup.PDF, tool.group)
        assertEquals(false, tool.requiresUploadConsent)
        assertEquals(false, tool.requiresNetwork)
        assertTrue(tool.title(isEnglish = false).isNotBlank())
        assertTrue(tool.title(isEnglish = true).isNotBlank())
        assertTrue(tool.description(isEnglish = false).isNotBlank())
        assertTrue(tool.description(isEnglish = true).isNotBlank())
    }

    @Test
    fun toolSignsPdf_withVaultKey() {
        val source = File(app.cacheDir, "tool_sign_plain.pdf")
        createSamplePdf(source, "Dokumen uji tool PDF-22")
        val tool = ToolRegistry.findById("PDF-22")!!
        val result = runTool(tool, signInput(source, "kunci-rsa"))
        assertEquals(1, result.outputs.size)
        val signed = result.outputs.first().file
        assertTrue("Berkas hasil harus ada", signed.exists())
        assertTrue("Berkas hasil tidak boleh kosong", signed.length() > 0)
        val checks = PdfSignatureEngine.verifyPdfSignatures(app, signed)
        assertEquals(1, checks.size)
        assertTrue("Tanda tangan hasil tool harus valid", checks.first().valid)
        assertTrue(result.summary.contains("Andi Wijaya"))
        assertTrue(result.summary.contains("kunci-rsa"))
        assertTrue(result.summary.contains("self-signed"))
    }

    @Test
    fun toolVerifyMode_reportsValidSignature() {
        val source = File(app.cacheDir, "tool_verify_plain.pdf")
        createSamplePdf(source, "Dokumen uji verifikasi tool")
        val key = VaultCryptoEngine.generateKey("kunci-verify", "RSA", 2048)
        val signed = File(app.cacheDir, "tool_verify_signed.pdf")
        PdfSignatureEngine.signPdf(
            app,
            app.container.storage,
            Uri.fromFile(source),
            signed,
            key,
            "Andi Wijaya",
            "",
            ""
        )
        val tool = ToolRegistry.findById("PDF-22")!!
        val result = runTool(tool, verifyInput(signed))
        assertTrue("Mode Verifikasi tidak menghasilkan berkas output", result.outputs.isEmpty())
        assertTrue(result.textOutput?.contains("VALID") == true)
        assertTrue(result.summary.contains("1 dari 1"))
    }

    @Test
    fun toolVerifyMode_reportsNoSignature() {
        val source = File(app.cacheDir, "tool_verify_unsigned.pdf")
        createSamplePdf(source, "Dokumen tanpa tanda tangan")
        val tool = ToolRegistry.findById("PDF-22")!!
        val result = runTool(tool, verifyInput(source))
        assertTrue(result.outputs.isEmpty())
        assertTrue(result.textOutput?.contains("tidak memiliki tanda tangan digital") == true)
        assertTrue(result.summary.contains("Tidak ada tanda tangan digital"))
    }

    @Test
    fun toolSignsPdf_visualOnByDefault() {
        val source = File(app.cacheDir, "tool_visual_default_plain.pdf")
        createSamplePdf(source, "Dokumen uji visual default tool")
        val tool = ToolRegistry.findById("PDF-22")!!
        val result = runTool(tool, signInput(source, "kunci-rsa"))
        assertEquals(1, result.outputs.size)
        val signed = result.outputs.first().file
        assertEquals("Visual default menyala: satu widget harus ada", 1, signatureWidgetCount(signed))
        assertTrue(result.summary.contains("tampilan visual di halaman terakhir"))
        val checks = PdfSignatureEngine.verifyPdfSignatures(app, signed)
        assertEquals(1, checks.size)
        assertTrue(checks.first().valid)
    }

    @Test
    fun toolSignsPdf_visualOff_hasNoWidget() {
        val source = File(app.cacheDir, "tool_visual_off_plain.pdf")
        createSamplePdf(source, "Dokumen uji visual mati tool")
        val tool = ToolRegistry.findById("PDF-22")!!
        val result = runTool(tool, signInput(source, "kunci-rsa", visual = false))
        assertEquals(1, result.outputs.size)
        val signed = result.outputs.first().file
        assertEquals("Visual mati: tidak boleh ada widget", 0, signatureWidgetCount(signed))
        assertFalse("Ringkasan tidak boleh menyebut tampilan visual", result.summary.contains("tampilan visual"))
        val checks = PdfSignatureEngine.verifyPdfSignatures(app, signed)
        assertEquals(1, checks.size)
        assertTrue(checks.first().valid)
    }

    @Test
    fun toolVerifyMode_ignoresVisualParam() {
        val source = File(app.cacheDir, "tool_visual_verify_plain.pdf")
        createSamplePdf(source, "Dokumen uji verifikasi visual tool")
        val key = VaultCryptoEngine.generateKey("kunci-visual-verify", "RSA", 2048)
        val signed = File(app.cacheDir, "tool_visual_verify_signed.pdf")
        PdfSignatureEngine.signPdf(
            app,
            app.container.storage,
            Uri.fromFile(source),
            signed,
            key,
            "Andi Wijaya",
            "",
            ""
        )
        val tool = ToolRegistry.findById("PDF-22")!!
        val result = runTool(
            tool,
            ToolInput(
                uris = listOf(Uri.fromFile(signed)),
                params = mapOf("mode" to "Verifikasi", "visual" to false)
            )
        )
        assertTrue("Mode Verifikasi tidak menghasilkan berkas output", result.outputs.isEmpty())
        assertTrue(result.textOutput?.contains("VALID") == true)
        assertTrue(result.summary.contains("1 dari 1"))
    }

    @Test
    fun toolUnknownAlias_failsListingAvailableAliases() {
        val source = File(app.cacheDir, "tool_alias_plain.pdf")
        createSamplePdf(source, "Dokumen uji alias")
        val tool = ToolRegistry.findById("PDF-22")!!
        val thrown = runCatching { runTool(tool, signInput(source, "tidak-ada")) }.exceptionOrNull()
        assertNotNull("Alias tak dikenal harus gagal", thrown)
        assertTrue("Pesan harus menyebut alias yang tersedia", thrown?.message.orEmpty().contains("kunci-rsa"))
    }

    @Test
    fun toolAesKey_fails() {
        val source = File(app.cacheDir, "tool_aes_plain.pdf")
        createSamplePdf(source, "Dokumen uji kunci AES")
        val tool = ToolRegistry.findById("PDF-22")!!
        val thrown = runCatching { runTool(tool, signInput(source, "kunci-aes")) }.exceptionOrNull()
        assertNotNull("Kunci AES harus ditolak tool", thrown)
        assertTrue(thrown is IllegalArgumentException)
    }
}
