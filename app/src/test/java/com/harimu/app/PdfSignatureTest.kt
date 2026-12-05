package com.harimu.app

import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.pdf.PdfSignatureEngine
import com.harimu.app.core.security.SecretBox
import com.harimu.app.core.security.VaultCryptoEngine
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.cos.COSObjectKey
import com.tom_roush.pdfbox.cos.COSStream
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
        // Isi stream konten terkompresi (FlateDecode), jadi teks literal TIDAK
        // pernah muncul di byte mentah berkas — pencarian marker "ZULU-TAMPER-7"
        // selalu gagal sebelum verifikasi sempat dipanggil (CI fix #4). Sebagai
        // gantinya, balik satu byte di tengah data stream konten halaman pertama:
        // byte itu berada di dalam ByteRange yang ditandatangani (dicek di
        // findSignedContentDataOffset) dan membaliknya tidak merusak parsing PDF
        // karena loader tidak mendekode stream saat load.
        val at = findSignedContentDataOffset(signed, raw)
        assertTrue("Byte isi yang ditandatangani harus ditemukan di berkas", at >= 0)
        val tampered = raw.copyOf()
        tampered[at] = (tampered[at].toInt() xor 0x01).toByte()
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

    /**
     * Cari offset satu byte di tengah data stream konten halaman pertama pada
     * berkas PDF yang sudah ditandatangani. Offset dicari lewat nomor objek
     * stream + tabel xref (offset berkas objek yang persis), lalu kata kunci
     * "stream" + EOL; byte yang dikembalikan berada di tengah data FlateDecode
     * — dijamin di dalam ByteRange yang ditandatangani (dicek eksplisit
     * terhadap [PDSignature.getByteRange]). Mengembalikan -1 bila ada langkah
     * yang gagal, supaya test gagal dengan jelas di assertion, bukan diam-diam
     * menguji bukan apa-apa.
     */
    private fun findSignedContentDataOffset(signed: File, raw: ByteArray): Int {
        val (byteRange, objectOffset, streamLength) = PDDocument.load(signed).use { doc ->
            val byteRange = doc.signatureDictionaries.firstOrNull()?.byteRange ?: return -1
            val contentsRef = doc.getPage(0).cosObject.getCOSObject(COSName.CONTENTS) ?: return -1
            val offset = doc.document.xrefTable[COSObjectKey(contentsRef.objectNumber, 0)] ?: return -1
            val length = (contentsRef.getObject() as? COSStream)?.length ?: -1L
            Triple(byteRange, offset, length)
        }
        val keyword = "stream".toByteArray(Charsets.US_ASCII)
        var keywordAt = raw.indexOfSubsequence(keyword, objectOffset.toInt())
        // Kata kunci "stream" harus langsung diikuti EOL (CRLF/LF/CR) — bila
        // tidak, itu kemunculan palsu di dalam data; cari kemunculan berikutnya.
        while (keywordAt >= 0) {
            val after = keywordAt + keyword.size
            val eolLength = when {
                after + 1 < raw.size && raw[after] == '\r'.code.toByte() && raw[after + 1] == '\n'.code.toByte() -> 2
                after < raw.size && (raw[after] == '\n'.code.toByte() || raw[after] == '\r'.code.toByte()) -> 1
                else -> 0
            }
            if (eolLength > 0) {
                val dataStart = after + eolLength
                val at = if (streamLength > 16) dataStart + (streamLength / 2).toInt() else dataStart + 8
                if (at >= raw.size) return -1
                // Penjaga: byte yang dibalik harus berada di dalam ByteRange
                // yang ditandatangani.
                val inFirst = byteRange.size >= 2 && at >= byteRange[0] && at < byteRange[1]
                val inSecond = byteRange.size >= 4 && at >= byteRange[2] && at < byteRange[2] + byteRange[3]
                return if (inFirst || inSecond) at else -1
            }
            keywordAt = raw.indexOfSubsequence(keyword, keywordAt + 1)
        }
        return -1
    }

    private fun ByteArray.indexOfSubsequence(needle: ByteArray, fromIndex: Int = 0): Int {
        if (needle.isEmpty() || size < needle.size) return -1
        val start = fromIndex.coerceIn(0, size)
        outer@ for (i in start..size - needle.size) {
            for (j in needle.indices) {
                if (this[i + j] != needle[j]) continue@outer
            }
            return i
        }
        return -1
    }
}
