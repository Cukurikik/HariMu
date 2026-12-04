package com.harimu.app

import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.pdf.PdfSignatureEngine
import com.harimu.app.core.security.SecretBox
import com.harimu.app.core.security.VaultCryptoEngine
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import java.io.File
import javax.crypto.spec.SecretKeySpec
import org.bouncycastle.cert.X509CertificateHolder
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.selector.X509CertificateHolderSelector
import org.bouncycastle.cms.CMSProcessableByteArray
import org.bouncycastle.cms.CMSSignedData
import org.bouncycastle.util.Selector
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

/**
 * Test engine tanda tangan digital PDF (G2-B, PDF-22): CMS/PKCS#7 detached +
 * sertifikat X.509 self-signed dari kunci Vault.
 *
 * Pola setup mengikuti `PdfVaultAndStudioTest` (Robolectric + `HariMuApp` +
 * `PDFBoxResourceLoader.init`) dan `AiTokenSecretBoxTest` (seam
 * `SecretBox.keyProviderForTest` agar kunci vault bisa dibuka segelnya di tes).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class PdfSignatureTest {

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

    private fun signSample(
        source: File,
        alias: String,
        algorithm: String,
        bits: Int,
        signerName: String = "Andi Wijaya"
    ): Pair<File, PdfSignatureEngine.SignReport> {
        val key = VaultCryptoEngine.generateKey(alias, algorithm, bits)
        val dest = File(app.cacheDir, "signed_${alias}_$bits.pdf")
        val report = PdfSignatureEngine.signPdf(
            app,
            app.container.storage,
            Uri.fromFile(source),
            dest,
            key,
            signerName,
            "Pengujian G2-B",
            "Jakarta"
        )
        return dest to report
    }

    @Test
    fun signRsa2048_thenVerifyValid() {
        val source = File(app.cacheDir, "rsa2048_plain.pdf")
        createSamplePdf(source, "Dokumen uji RSA-2048")
        val (signed, report) = signSample(source, "kunci-rsa", "RSA", 2048)
        assertTrue("Hasil tanda tangan harus lolos verifikasi internal", report.verified)
        assertEquals("Andi Wijaya", report.signerName)
        assertEquals("kunci-rsa", report.keyAlias)
        assertEquals("RSA-2048", report.keyAlgorithm)
        assertEquals(1, report.pages)
        assertTrue("Subjek sertifikat harus memuat CN penandatangan", report.certSubject.contains("CN=Andi Wijaya"))

        val checks = PdfSignatureEngine.verifyPdfSignatures(app, signed)
        assertEquals(1, checks.size)
        val check = checks.first()
        assertTrue(check.valid)
        assertTrue(check.digestMatches)
        assertTrue(check.signatureValid)
        assertTrue(check.certSelfSigned)
        assertTrue(check.certValidAtSigningDate)
        assertEquals("Andi Wijaya", check.signerName)
        assertEquals("SHA-256", check.digestAlgorithm)
        assertEquals("VALID", check.detail)
    }

    @Test
    fun signEcdsaP256_thenVerifyValid() {
        val source = File(app.cacheDir, "ecdsa_plain.pdf")
        createSamplePdf(source, "Dokumen uji ECDSA P-256")
        val (signed, report) = signSample(source, "kunci-ec", "ECDSA", 256)
        assertTrue(report.verified)
        assertEquals("ECDSA-P-256", report.keyAlgorithm)

        val checks = PdfSignatureEngine.verifyPdfSignatures(app, signed)
        assertEquals(1, checks.size)
        assertTrue("Tanda tangan ECDSA harus valid", checks.first().valid)
        assertTrue(checks.first().digestMatches)
        assertTrue(checks.first().signatureValid)
    }

    @Test
    fun signRsa4096_largestKey_fitsReservedSpace() {
        val source = File(app.cacheDir, "rsa4096_plain.pdf")
        createSamplePdf(source, "Dokumen uji RSA-4096")
        val (signed, report) = signSample(source, "kunci-rsa4096", "RSA", 4096)
        assertTrue("RSA-4096 harus muat di ruang tanda tangan yang dicadangkan", report.verified)
        val checks = PdfSignatureEngine.verifyPdfSignatures(app, signed)
        assertEquals(1, checks.size)
        assertTrue(checks.first().valid)
    }

    @Test
    fun tamperedDocument_failsDigestCheck() {
        val source = File(app.cacheDir, "tamper_plain.pdf")
        createSamplePdf(source, "ZULU-TAMPER-7 isi asli")
        val (signed, _) = signSample(source, "kunci-tamper", "RSA", 2048)
        val raw = signed.readBytes()
        val marker = "ZULU-TAMPER-7".toByteArray(Charsets.US_ASCII)
        val at = raw.indexOfSubsequence(marker)
        assertTrue("Penanda isi harus ditemukan di berkas", at >= 0)
        val tampered = raw.copyOf()
        tampered[at] = 'X'.code.toByte()
        val tamperedFile = File(app.cacheDir, "tamper_changed.pdf")
        tamperedFile.writeBytes(tampered)

        val checks = PdfSignatureEngine.verifyPdfSignatures(app, tamperedFile)
        assertEquals(1, checks.size)
        val check = checks.first()
        assertFalse("Dokumen yang diubah setelah ditandatangani harus gagal", check.valid)
        assertFalse("Digest harus tidak cocok setelah isi diubah", check.digestMatches)
        assertTrue(check.detail.contains("berubah"))
    }

    @Test
    fun verifyUnsignedPdf_returnsEmpty() {
        val source = File(app.cacheDir, "unsigned_plain.pdf")
        createSamplePdf(source, "Dokumen tanpa tanda tangan")
        val checks = PdfSignatureEngine.verifyPdfSignatures(app, source)
        assertTrue("PDF tanpa tanda tangan harus mengembalikan daftar kosong", checks.isEmpty())
    }

    @Test
    fun aesKey_isRejected() {
        val source = File(app.cacheDir, "aes_plain.pdf")
        createSamplePdf(source, "Dokumen uji kunci AES")
        val key = VaultCryptoEngine.generateKey("kunci-aes", "AES", 256)
        val dest = File(app.cacheDir, "aes_signed.pdf")
        val thrown = runCatching {
            PdfSignatureEngine.signPdf(
                app,
                app.container.storage,
                Uri.fromFile(source),
                dest,
                key,
                "Andi Wijaya",
                "",
                ""
            )
        }.exceptionOrNull()
        assertNotNull("Kunci AES harus ditolak", thrown)
        assertTrue(thrown is IllegalArgumentException)
    }

    @Test
    fun selfSignedCertificate_hasExpectedFields() {
        val source = File(app.cacheDir, "cert_plain.pdf")
        createSamplePdf(source, "Dokumen uji sertifikat")
        val (signed, report) = signSample(source, "kunci-cert", "RSA", 2048)
        assertTrue(report.certSubject.contains("CN=Andi Wijaya"))
        assertTrue(report.certSubject.contains("OU=HariMu Key Vault"))
        val tenYearsMs = 10L * 365 * 24 * 3600 * 1000
        val now = System.currentTimeMillis()
        // Toleransi 5 hari: 10 tahun kalender mengandung 2-3 hari kabisat.
        assertTrue("Masa berlaku harus ~10 tahun", report.certNotAfterMillis - now > tenYearsMs - 5 * 86_400_000L)
        assertTrue(report.certNotAfterMillis - now < tenYearsMs + 5 * 86_400_000L)

        PDDocument.load(signed).use { doc ->
            val sig = doc.signatureDictionaries.first()
            val cms = CMSSignedData(CMSProcessableByteArray(sig.getSignedContent(signed.readBytes())), sig.contents)
            // SignerId maupun X509CertificateHolderSelector hanya mengimplementasikan
            // Selector mentah (javap bcpkix 1.72) — dibungkus objek anonim yang
            // mengimplementasikan Selector<X509CertificateHolder> dan mendelegasikan
            // ke X509CertificateHolderSelector; pola yang sama seperti
            // PdfSignatureEngine.verifyOne.
            val sid = cms.signerInfos.signers.first().sid
            val certSelector = object : Selector<X509CertificateHolder> {
                private val delegate =
                    X509CertificateHolderSelector(sid.issuer, sid.serialNumber, sid.subjectKeyIdentifier)

                override fun match(obj: X509CertificateHolder): Boolean = delegate.match(obj)
                override fun clone(): Any = delegate.clone()
            }
            val holder = cms.certificates.getMatches(certSelector)
                .filterIsInstance<X509CertificateHolder>().first()
            val cert = JcaX509CertificateConverter().getCertificate(holder)
            assertEquals(
                "Penerbit harus sama dengan subjek (self-signed)",
                cert.subjectX500Principal,
                cert.issuerX500Principal
            )
            val keyUsage = cert.keyUsage
            assertNotNull(keyUsage)
            assertTrue("KeyUsage harus memuat digitalSignature", keyUsage[0])
            assertTrue("KeyUsage harus memuat nonRepudiation", keyUsage[1])
            assertEquals(false, cert.basicConstraints != -1)
        }
    }

    private fun ByteArray.indexOfSubsequence(needle: ByteArray): Int {
        if (needle.isEmpty() || size < needle.size) return -1
        outer@ for (i in 0..size - needle.size) {
            for (j in needle.indices) {
                if (this[i + j] != needle[j]) continue@outer
            }
            return i
        }
        return -1
    }
}
