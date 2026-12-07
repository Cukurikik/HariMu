package com.harimu.app.core.pdf

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.harimu.app.core.data.VaultKeyEntity
import com.harimu.app.core.files.FileStorageManager
import com.harimu.app.core.security.VaultCryptoEngine
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAppearanceDictionary
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAppearanceStream
import com.tom_roush.pdfbox.pdmodel.interactive.digitalsignature.PDSignature
import com.tom_roush.pdfbox.pdmodel.interactive.digitalsignature.SignatureInterface
import com.tom_roush.pdfbox.pdmodel.interactive.digitalsignature.SignatureOptions
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDSignatureField
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.math.BigInteger
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.Security
import java.security.cert.X509Certificate
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import org.bouncycastle.asn1.ASN1OctetString
import org.bouncycastle.asn1.cms.CMSAttributes
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.asn1.x509.BasicConstraints
import org.bouncycastle.asn1.x509.Extension
import org.bouncycastle.asn1.x509.KeyUsage
import org.bouncycastle.asn1.x509.SubjectKeyIdentifier
import org.bouncycastle.asn1.x509.SubjectPublicKeyInfo
import org.bouncycastle.cert.X509CertificateHolder
import org.bouncycastle.cert.jcajce.JcaCertStore
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509ExtensionUtils
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.cert.selector.X509CertificateHolderSelector
import org.bouncycastle.cms.CMSProcessableByteArray
import org.bouncycastle.cms.CMSSignedData
import org.bouncycastle.cms.CMSSignedDataGenerator
import org.bouncycastle.cms.SignerInformation
import org.bouncycastle.cms.jcajce.JcaSignerInfoGeneratorBuilder
import org.bouncycastle.cms.jcajce.JcaSimpleSignerInfoVerifierBuilder
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import org.bouncycastle.operator.jcajce.JcaDigestCalculatorProviderBuilder
import org.bouncycastle.util.Selector

/**
 * Tanda tangan digital PDF (Fase G2-B, PDF-22, QW-9 laporan kesenjangan):
 * tanda tangan KRIPTOGRAFIS CMS/PKCS#7 detached (`adbe.pkcs7.detached`) dengan
 * kunci RSA/ECDSA dari Key Vault (CORE-07) + sertifikat X.509 self-signed yang
 * dibuat per penandatanganan. BUKAN stempel visual — itu PDF-12 watermark.
 *
 * Alur memakai API penandatanganan PDFBox-Android (`PDSignature` +
 * `SignatureInterface` + `saveIncremental`) dan BouncyCastle untuk CMS +
 * sertifikat. BouncyCastle 1.72 (jdk15to18) sudah ditarik pdfbox-android secara
 * transitif; G2-B mendeklarasikannya eksplisit di katalog versi agar build tidak
 * bergantung pada kecelakaan transitif (lisensi: Bouncy Castle Licence, gaya MIT
 * — lihat `docs/LICENSES.md`).
 *
 * Kejujuran yang diikat di sini:
 * - Sertifikat bersifat SELF-SIGNED (bukan CA): pembaca PDF akan menampilkan
 *   penandatangan sebagai "validitas tidak diketahui" sampai pengguna mempercayai
 *   sertifikat itu secara manual. Tanda tangannya sendiri tetap dapat diverifikasi
 *   secara kriptografis dari berkas (lihat [verifyPdfSignatures]).
 * - Kunci privat vault TIDAK PERNAH ditulis ke disk: PEM dibuka segelnya di
 *   memori saja (`VaultCryptoEngine.exportPrivatePem`), dipakai membangun CMS,
 *   lalu dibuang bersama objek kuncinya.
 * - Tampilan tanda tangan visual (visible appearance) bersifat OPSIONAL
 *   ([VisualSignatureAppearance]): bila diminta, widget anotasi tanda tangan
 *   dibuat di halaman yang dipilih dengan kotak + teks nama, tanggal, alasan,
 *   dan lokasi — digambar sebagai appearance stream manual (lihat
 *   [attachVisualAppearance]). Tanpa gambar tanda tangan di v1.
 */
object PdfSignatureEngine {

    /** Ruang yang dicadangkan untuk isi CMS; CMS RSA-4096 + 1 sertifikat ~2-4 KB. */
    const val PREFERRED_SIGNATURE_SIZE = 16_384

    /** Masa berlaku sertifikat self-signed yang dibuat per penandatanganan. */
    const val CERT_VALIDITY_YEARS = 10

    private val BC_PROVIDER = BouncyCastleProvider()

    private const val SHA256_OID = "2.16.840.1.101.3.4.2.1"
    private const val SHA384_OID = "2.16.840.1.101.3.4.2.2"
    private const val SHA512_OID = "2.16.840.1.101.3.4.2.3"

    data class SignReport(
        val signerName: String,
        val keyAlias: String,
        val keyAlgorithm: String,
        val certSubject: String,
        val certNotAfterMillis: Long,
        val pages: Int,
        val verified: Boolean
    )

    data class SignatureVerification(
        val signerName: String,
        val signDateMillis: Long?,
        val digestAlgorithm: String,
        val certSubject: String,
        val certSelfSigned: Boolean,
        val certValidAtSigningDate: Boolean,
        val digestMatches: Boolean,
        val signatureValid: Boolean,
        val valid: Boolean,
        val detail: String
    )

    /**
     * Tampilan tanda tangan visual (tindak lanjut G2-B / PDF-22): kotak di
     * halaman yang dipilih, berisi garis batas + teks nama penandatangan,
     * tanggal tanda tangan (id-ID), alasan, dan lokasi. `pageIndex` null =
     * halaman TERAKHIR; selain itu indeks 0-based. `rect` dalam poin PDF,
     * RELATIF terhadap origin `cropBox` halaman target (sudut kiri-bawah
     * halaman yang terlihat): titik (0,0) = `cropBox.lowerLeft`. Untuk
     * cropBox (0,0) sama dengan koordinat absolut PDF. Tanpa gambar tanda
     * tangan di v1.
     */
    data class VisualSignatureAppearance(
        val pageIndex: Int? = null,
        val rect: PDRectangle = PDRectangle(36f, 36f, 200f, 60f)
    )

    private fun ensureBcProvider() {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(BC_PROVIDER)
        }
    }

    private fun jcaAlgorithm(key: VaultKeyEntity): String = when {
        key.algorithm.startsWith("ECDSA") -> "EC"
        key.algorithm.startsWith("RSA") -> "RSA"
        else -> error("Kunci ${key.algorithm} tidak mendukung tanda tangan asimetris (pakai RSA/ECDSA Vault)")
    }

    private fun signatureAlgorithm(jcaAlg: String): String = if (jcaAlg == "EC") "SHA256withECDSA" else "SHA256withRSA"

    private fun decodePem(pem: String): ByteArray {
        val clean = pem.lines().filter { !it.startsWith("-----") && it.isNotBlank() }.joinToString("")
        return Base64.decode(clean, Base64.DEFAULT)
    }

    private fun privateKeyFromVault(key: VaultKeyEntity, jcaAlg: String): PrivateKey {
        val der = decodePem(VaultCryptoEngine.exportPrivatePem(key))
        return KeyFactory.getInstance(jcaAlg).generatePrivate(PKCS8EncodedKeySpec(der))
    }

    private fun publicKeyFromVault(key: VaultKeyEntity, jcaAlg: String): PublicKey {
        val der = decodePem(key.publicKeyPem)
        return KeyFactory.getInstance(jcaAlg).generatePublic(X509EncodedKeySpec(der))
    }

    /** Buang karakter yang merusak parsing DN (RFC 4514) + batasi panjang CN. */
    private fun sanitizeDnValue(raw: String): String = raw
        .map { if (it in ",=+\"\\<>;") ' ' else it }
        .joinToString("")
        .trim()
        .replace(Regex("\\s+"), " ")
        .take(64)

    /**
     * Sertifikat X.509 self-signed dari pasangan kunci vault. Dibuat segar di
     * setiap penandatanganan (tidak disimpan di Room — sertifikat yang sama
     * tertanam di dalam tanda tangan PDF, jadi verifikasi tidak butuh penyimpanan
     * terpisah). Subjek = penandatangan; penerbit = subjek yang sama.
     */
    private fun buildSelfSignedCertificate(
        key: VaultKeyEntity,
        jcaAlg: String,
        sigAlg: String,
        signerName: String
    ): X509Certificate {
        ensureBcProvider()
        val publicKey = publicKeyFromVault(key, jcaAlg)
        val privateKey = privateKeyFromVault(key, jcaAlg)
        val cleanName = sanitizeDnValue(signerName).ifBlank { sanitizeDnValue(key.alias) }
        val subject = X500Name("CN=$cleanName, OU=HariMu Key Vault, O=HariMu")
        val serial = BigInteger(64, SecureRandom()).let { if (it == BigInteger.ZERO) BigInteger.ONE else it }
        val notBefore = Date()
        val notAfter = Calendar.getInstance().apply { add(Calendar.YEAR, CERT_VALIDITY_YEARS) }.time
        val skiDigest = MessageDigest.getInstance("SHA-1")
            .digest(SubjectPublicKeyInfo.getInstance(publicKey.encoded).publicKeyData.bytes)
        val builder = JcaX509v3CertificateBuilder(subject, serial, notBefore, notAfter, subject, publicKey)
        builder.addExtension(Extension.basicConstraints, true, BasicConstraints(false))
        builder.addExtension(
            Extension.keyUsage,
            true,
            KeyUsage(KeyUsage.digitalSignature or KeyUsage.nonRepudiation)
        )
        builder.addExtension(Extension.subjectKeyIdentifier, false, SubjectKeyIdentifier(skiDigest))
        builder.addExtension(
            Extension.authorityKeyIdentifier,
            false,
            JcaX509ExtensionUtils().createAuthorityKeyIdentifier(publicKey)
        )
        val holder = builder.build(
            JcaContentSignerBuilder(sigAlg).setProvider(BC_PROVIDER).build(privateKey)
        )
        return JcaX509CertificateConverter().setProvider(BC_PROVIDER).getCertificate(holder)
    }

    /** Membangun CMS/PKCS#7 detached dari byte konten yang diberikan PDFBox. */
    private class CmsSigner(
        private val privateKey: PrivateKey,
        private val sigAlg: String,
        private val cert: X509Certificate
    ) : SignatureInterface {
        override fun sign(content: InputStream): ByteArray {
            try {
                val contentBytes = content.readBytes()
                val contentSigner = JcaContentSignerBuilder(sigAlg)
                    .setProvider(BC_PROVIDER).build(privateKey)
                val digestProvider = JcaDigestCalculatorProviderBuilder()
                    .setProvider(BC_PROVIDER).build()
                val generator = CMSSignedDataGenerator()
                generator.addSignerInfoGenerator(
                    JcaSignerInfoGeneratorBuilder(digestProvider)
                        .build(contentSigner, X509CertificateHolder(cert.encoded))
                )
                generator.addCertificates(JcaCertStore(listOf(cert)))
                return generator.generate(CMSProcessableByteArray(contentBytes), false).encoded
            } catch (e: IOException) {
                throw e
            } catch (e: Exception) {
                throw IOException("Gagal membangun tanda tangan CMS: ${e.message}", e)
            }
        }
    }

    /**
     * Menandatangani PDF dengan kunci vault. Hasil ditulis sebagai incremental
     * update (dokumen asli utuh + blok tanda tangan), lalu diverifikasi internal
     * sebelum dikembalikan — bila verifikasi internal gagal, fungsi melempar dan
     * TIDAK mengembalikan berkas yang cacat. Param `appearance` null (default)
     * = tanda tangan tak terlihat seperti G2-B; bila diisi, widget anotasi
     * dengan kotak + teks dibuat di halaman yang dipilih.
     */
    fun signPdf(
        context: Context,
        storage: FileStorageManager,
        uri: Uri,
        dest: File,
        key: VaultKeyEntity,
        signerName: String,
        reason: String,
        location: String,
        appearance: VisualSignatureAppearance? = null
    ): SignReport {
        require(!key.keystoreBacked) {
            "Kunci Keystore tidak dapat dipakai di sini; pilih kunci RSA/ECDSA Vault"
        }
        val jcaAlg = jcaAlgorithm(key)
        val sigAlg = signatureAlgorithm(jcaAlg)
        val cleanSigner = signerName.trim().ifBlank { key.alias }
        PdfVaultEngine.ensureInit(context)
        val temp = storage.copyUriToTemp(uri, "pdfsign", "pdf")
        try {
            PDDocument.load(temp).use { doc ->
                require(!doc.isEncrypted) { "PDF ini terenkripsi — dekripsi lebih dahulu dengan PDF-11" }
                val visualTarget = appearance?.let { resolveVisualPage(doc, it) }
                val targetPageIndex = visualTarget?.first
                val cert = buildSelfSignedCertificate(key, jcaAlg, sigAlg, cleanSigner)
                val privateKey = privateKeyFromVault(key, jcaAlg)
                val signature = PDSignature().apply {
                    // getFilter()/getSubFilter() mengembalikan String sementara
                    // setFilter()/setSubFilter() menerima COSName — pasangan
                    // JavaBean asimetris, jadi Kotlin hanya mensintesis val
                    // String; pakai setter eksplisit (javap PDSignature 2.0.27.0).
                    setFilter(PDSignature.FILTER_ADOBE_PPKLITE)
                    setSubFilter(PDSignature.SUBFILTER_ADBE_PKCS7_DETACHED)
                    name = cleanSigner
                    if (reason.isNotBlank()) this.reason = reason.trim()
                    if (location.isNotBlank()) this.location = location.trim()
                    signDate = Calendar.getInstance()
                }
                val fieldsBefore = doc.documentCatalog.acroForm?.fields
                    ?.filterIsInstance<PDSignatureField>().orEmpty().toSet()
                val options = SignatureOptions().apply {
                    setPreferredSignatureSize(PREFERRED_SIGNATURE_SIZE)
                    if (targetPageIndex != null) setPage(targetPageIndex)
                }
                doc.addSignature(signature, CmsSigner(privateKey, sigAlg, cert), options)
                if (appearance != null && visualTarget != null) {
                    attachVisualAppearance(
                        doc,
                        signature,
                        fieldsBefore,
                        visualTarget.first,
                        visualTarget.second,
                        cleanSigner,
                        key.alias,
                        reason,
                        location
                    )
                }
                FileOutputStream(dest).use { out -> doc.saveIncremental(out) }
                val pages = doc.numberOfPages
                val checks = verifyPdfSignatures(context, dest)
                val check = checks.firstOrNull()
                require(checks.size == 1 && check != null && check.valid) {
                    "Verifikasi internal gagal setelah penandatanganan: ${check?.detail}"
                }
                return SignReport(
                    signerName = cleanSigner,
                    keyAlias = key.alias,
                    keyAlgorithm = key.algorithm,
                    certSubject = cert.subjectX500Principal.name,
                    certNotAfterMillis = cert.notAfter.time,
                    pages = pages,
                    verified = true
                )
            }
        } finally {
            runCatching { temp.delete() }
        }
    }

    /**
     * Validasi tampilan visual terhadap dokumen yang dibuka; mengembalikan
     * indeks halaman target (null di `pageIndex` = halaman terakhir) +
     * rect EFEKTIF dalam koordinat absolut PDF. `rect` di
     * [VisualSignatureAppearance] relatif terhadap origin `cropBox` halaman
     * target (sudut kiri-bawah halaman yang terlihat), jadi digeser sebesar
     * `cropBox.lowerLeft` sebelum divalidasi terhadap `cropBox`; untuk
     * cropBox (0,0) hasilnya identik dengan rect apa adanya.
     */
    private fun resolveVisualPage(doc: PDDocument, appearance: VisualSignatureAppearance): Pair<Int, PDRectangle> {
        val pageCount = doc.numberOfPages
        val index = appearance.pageIndex ?: (pageCount - 1)
        require(index in 0 until pageCount) {
            "Halaman tanda tangan visual $index di luar rentang (0..${pageCount - 1})"
        }
        val rect = appearance.rect
        require(rect.width >= 20f && rect.height >= 12f) {
            "Kotak tanda tangan visual harus punya lebar dan tinggi minimal 20 pt dan 12 pt"
        }
        val crop = doc.getPage(index).cropBox
        val effective = PDRectangle(
            crop.lowerLeftX + rect.lowerLeftX,
            crop.lowerLeftY + rect.lowerLeftY,
            rect.width,
            rect.height
        )
        require(
            effective.lowerLeftX >= crop.lowerLeftX &&
                effective.lowerLeftY >= crop.lowerLeftY &&
                effective.upperRightX <= crop.upperRightX &&
                effective.upperRightY <= crop.upperRightY
        ) {
            "Kotak tanda tangan visual di luar batas halaman"
        }
        return index to effective
    }

    /**
     * Menempelkan tampilan visual ke widget anotasi field tanda tangan yang
     * baru dibuat `addSignature` (dipanggil SEBELUM `saveIncremental`, jadi
     * widget + appearance stream ikut masuk ke dalam ByteRange yang
     * ditandatangani).
     *
     * Cara render: appearance stream MANUAL (`PDAnnotationWidget` +
     * `PDAppearanceStream` + `PDPageContentStream`), BUKAN API visible PDFBox
     * (`PDVisibleSignDesigner` + `PDVisibleSigProperties` +
     * `SignatureOptions.setVisualSignature`) — javap pdfbox-android 2.0.27.0:
     * semua konstruktor `PDVisibleSignDesigner` butuh gambar (Bitmap /
     * InputStream gambar) atau template PDF, dan `PDVisibleSigProperties`
     * membangun tampilannya dari designer bergambar itu; v1 ini tanpa gambar
     * tanda tangan, jadi jalur visible tidak bisa dipakai. `addSignature`
     * sendiri sudah membuat `PDSignatureField` + satu widget (bytecode
     * `PDDocument.addSignature`: `getWidgets()[0]`, `setPage`,
     * `setPrinted(true)`, lalu `prepareNonVisibleSignature` bila tanpa visual)
     * — di sini widget itu dipakai ulang: diberi kotak + `/AP` + ditambahkan
     * ke `/Annots` halaman target. `effectiveRect` sudah dalam koordinat
     * absolut PDF (hasil `resolveVisualPage`); bila nama penandatangan kosong
     * setelah sanitasi WinAnsi (mis. sepenuhnya non-Latin), alias kunci
     * dipakai sebagai baris nama — bila alias juga kosong setelah sanitasi,
     * baris dibiarkan kosong.
     */
    private fun attachVisualAppearance(
        doc: PDDocument,
        signature: PDSignature,
        fieldsBefore: Set<PDSignatureField>,
        pageIndex: Int,
        effectiveRect: PDRectangle,
        signerName: String,
        keyAlias: String,
        reason: String,
        location: String
    ) {
        val page = doc.getPage(pageIndex)
        val field = doc.documentCatalog.acroForm?.fields
            ?.filterIsInstance<PDSignatureField>()
            ?.firstOrNull { it !in fieldsBefore }
            ?: error("Field tanda tangan tidak ditemukan setelah addSignature")
        val widget = field.widgets.firstOrNull()
            ?: error("Widget tanda tangan tidak ditemukan")
        val displayName = sanitizeAppearanceText(signerName)
            .ifBlank { sanitizeAppearanceText(keyAlias) }
        val lines = buildList {
            add(PDType1Font.HELVETICA_BOLD to displayName)
            add(PDType1Font.HELVETICA to formatSignDate(signature.signDate))
            if (reason.isNotBlank()) {
                add(PDType1Font.HELVETICA to sanitizeAppearanceText(reason.trim()))
            }
            if (location.isNotBlank()) {
                add(PDType1Font.HELVETICA to sanitizeAppearanceText(location.trim()))
            }
        }
        val stream = buildVisualAppearanceStream(doc, effectiveRect, lines)
        val appearanceDict = PDAppearanceDictionary()
        appearanceDict.setNormalAppearance(stream)
        widget.rectangle = effectiveRect
        widget.appearance = appearanceDict
        widget.setPrinted(true)
        val annotations = page.annotations.toMutableList()
        if (annotations.none { it.cosObject === widget.cosObject }) {
            annotations.add(widget)
            page.setAnnotations(annotations)
        }
        page.cosObject.setNeedToBeUpdated(true)
        widget.cosObject.setNeedToBeUpdated(true)
    }

    /** Menggambar garis batas + baris teks ke dalam appearance stream baru. */
    private fun buildVisualAppearanceStream(
        doc: PDDocument,
        rect: PDRectangle,
        lines: List<Pair<PDType1Font, String>>
    ): PDAppearanceStream {
        val stream = PDAppearanceStream(doc)
        stream.bBox = PDRectangle(0f, 0f, rect.width, rect.height)
        val resources = PDResources()
        resources.add(PDType1Font.HELVETICA)
        resources.add(PDType1Font.HELVETICA_BOLD)
        stream.resources = resources
        PDPageContentStream(doc, stream).use { content ->
            content.setLineWidth(0.75f)
            content.addRect(0.5f, 0.5f, rect.width - 1f, rect.height - 1f)
            content.stroke()
            var y = rect.height - 8f
            for ((font, text) in lines) {
                val size = if (font == PDType1Font.HELVETICA_BOLD) 10f else 8f
                y -= size
                if (y < 2f) break
                content.beginText()
                content.setFont(font, size)
                content.newLineAtOffset(6f, y)
                content.showText(truncateToWidth(font, size, text, rect.width - 12f))
                content.endText()
                y -= 3f
            }
        }
        return stream
    }

    /**
     * Font Type1 Helvetica memakai WinAnsiEncoding — karakter di luar
     * WinAnsi akan membuat `showText` melempar, jadi ganti dengan spasi.
     * Slot WinAnsi tak terdefinisi (kontrol C1 0x81, 0x8D, 0x8F, 0x90, 0x9D
     * + soft hyphen 0xAD) dikecualikan eksplisit: tak ada glifnya.
     */
    private val undefinedWinAnsiCodes = setOf(0x81, 0x8D, 0x8F, 0x90, 0x9D, 0xAD)

    private fun isWinAnsiPrintable(code: Int): Boolean =
        (code in 0x20..0x7E) || ((code in 0xA0..0xFF) && (code !in undefinedWinAnsiCodes))

    private fun sanitizeAppearanceText(raw: String): String = raw
        .map { if (isWinAnsiPrintable(it.code)) it else ' ' }
        .joinToString("")
        .trim()
        .replace(Regex("\\s+"), " ")

    /** Memotong teks dengan "..." bila lebarnya melebihi kotak. */
    private fun truncateToWidth(font: PDType1Font, fontSize: Float, text: String, maxWidth: Float): String {
        if (text.isEmpty()) return text
        val width = runCatching { font.getStringWidth(text) / 1000f * fontSize }.getOrNull()
            ?: return text
        if (width <= maxWidth) return text
        var end = text.length
        while (end > 1) {
            val candidate = text.take(end - 1) + "..."
            val candidateWidth = runCatching {
                font.getStringWidth(candidate) / 1000f * fontSize
            }.getOrNull() ?: return text.take(end - 1)
            if (candidateWidth <= maxWidth) return candidate
            end--
        }
        return ""
    }

    private fun formatSignDate(signDate: Calendar?): String {
        val date = signDate?.time ?: Date()
        return SimpleDateFormat("d MMMM yyyy, HH:mm", Locale.forLanguageTag("id-ID")).format(date)
    }

    /**
     * Memverifikasi semua tanda tangan di sebuah PDF dari berkasnya saja
     * (sertifikat penandatangan dibaca dari dalam tanda tangan — tidak butuh
     * akses ke Key Vault). Daftar kosong = PDF tidak memiliki tanda tangan.
     */
    fun verifyPdfSignatures(context: Context, file: File): List<SignatureVerification> {
        ensureBcProvider()
        PdfVaultEngine.ensureInit(context)
        val fileBytes = file.readBytes()
        PDDocument.load(file).use { doc ->
            return doc.signatureDictionaries.map { sig -> verifyOne(fileBytes, sig) }
        }
    }

    private fun invalidVerification(detail: String): SignatureVerification = SignatureVerification(
        signerName = "",
        signDateMillis = null,
        digestAlgorithm = "",
        certSubject = "",
        certSelfSigned = false,
        certValidAtSigningDate = false,
        digestMatches = false,
        signatureValid = false,
        valid = false,
        detail = detail
    )

    private fun verifyOne(fileBytes: ByteArray, sig: PDSignature): SignatureVerification {
        val contents = sig.contents
        // getContents() mengembalikan byte[] (javap PDSignature 2.0.27.0) dan
        // stdlib tidak punya ByteArray?.isNullOrEmpty() — cek eksplisit.
        if (contents == null || contents.isEmpty()) return invalidVerification("Isi tanda tangan kosong")
        val signedContent = runCatching { sig.getSignedContent(fileBytes) }.getOrNull()
            ?: return invalidVerification("ByteRange tanda tangan tidak dapat dibaca")
        val cms = runCatching { CMSSignedData(CMSProcessableByteArray(signedContent), contents) }.getOrNull()
            ?: return invalidVerification("Isi CMS (PKCS#7) tidak dapat diurai")
        val signers = cms.signerInfos.signers
        if (signers.size != 1) {
            return invalidVerification("Jumlah penandatangan ${signers.size}, diharapkan 1")
        }
        val signer: SignerInformation = signers.first()
        // SignerId maupun X509CertificateHolderSelector hanya mengimplementasikan
        // Selector mentah (javap bcpkix 1.72), jadi getMatches(Selector<X509CertificateHolder>)
        // menolak keduanya di Kotlin (Java lolos lewat raw-type — bukti javac fix #1
        // menyesatkan). Dibungkus objek anonim yang mengimplementasikan
        // Selector<X509CertificateHolder> dan mendelegasikan ke
        // X509CertificateHolderSelector — semantik pencocokan sama persis
        // (issuer+serial bila serial ada, bila tidak SKID; bytecode match()
        // membuktikan itu, dan SignerId.match sendiri mendelegasikan ke
        // baseSelector bertipe X509CertificateHolderSelector). Pola ini terbukti
        // lolos kotlinc 2.2.21 terhadap jar asli; kontrol negatif pola lama gagal
        // dengan error yang sama persis seperti CI.
        val sid = signer.sid
        val certSelector = object : Selector<X509CertificateHolder> {
            private val delegate =
                X509CertificateHolderSelector(sid.issuer, sid.serialNumber, sid.subjectKeyIdentifier)

            override fun match(obj: X509CertificateHolder): Boolean = delegate.match(obj)
            override fun clone(): Any = delegate.clone()
        }
        val certHolder = cms.certificates.getMatches(certSelector)
            .filterIsInstance<X509CertificateHolder>().firstOrNull()
            ?: return invalidVerification("Sertifikat penandatangan tidak tertanam di tanda tangan")
        val cert = runCatching {
            JcaX509CertificateConverter().setProvider(BC_PROVIDER).getCertificate(certHolder)
        }.getOrNull() ?: return invalidVerification("Sertifikat penandatangan tidak dapat dibaca")
        val digestAlgName = when (signer.digestAlgOID) {
            SHA256_OID -> "SHA-256"
            SHA384_OID -> "SHA-384"
            SHA512_OID -> "SHA-512"
            else -> null
        } ?: return invalidVerification("Algoritma digest ${signer.digestAlgOID} tidak didukung")
        // URUTAN WAJIB: signer.verify() DULU, baru baca digest. BouncyCastle
        // baru mengisi resultDigest saat verify() (doVerify() menghitung digest
        // isi lalu memanggil verifyMessageDigestAttribute()); getContentDigest()
        // melempar IllegalStateException bila dipanggil sebelumnya — javap
        // SignerInformation 1.72: getContentDigest() melempar bila resultDigest
        // == null. Inilah penyebab 7 test gagal di CI fix #3.
        val signatureValid = runCatching {
            val verifier = JcaSimpleSignerInfoVerifierBuilder()
                .setProvider(BC_PROVIDER).build(certHolder)
            signer.verify(verifier)
        }.getOrDefault(false)
        // Digest yang DIKLAIM penandatangan (atribut messageDigest yang
        // ditandatangani) dibandingkan dengan digest isi saat ini — ini
        // pemeriksaan pemalsuan yang sesungguhnya. signer.contentDigest TIDAK
        // boleh dipakai untuk ini: itu digest yang dihitung BC atas isi saat
        // ini saat verify(), jadi selalu sama dengan digest isi saat ini
        // (pemeriksaan yang hampa). Atribut dibaca seperti yang dilakukan BC
        // sendiri di verifyMessageDigestAttribute() (javap 1.72).
        val claimedDigest = runCatching {
            val attrValue = signer.signedAttributes
                ?.get(CMSAttributes.messageDigest)
                ?.attrValues?.getObjectAt(0)
            (attrValue as? ASN1OctetString)?.octets
        }.getOrNull()
        val digestMatches = claimedDigest != null &&
            MessageDigest.getInstance(digestAlgName).digest(signedContent).contentEquals(claimedDigest)
        val issuerIsSubject = cert.issuerX500Principal == cert.subjectX500Principal
        val selfSignatureOk = runCatching { cert.verify(cert.publicKey) }.isSuccess
        val certSelfSigned = issuerIsSubject && selfSignatureOk
        val signDate = sig.signDate?.time
        val certValidAtSigning = signDate == null ||
            (signDate >= cert.notBefore && signDate <= cert.notAfter)
        val valid = digestMatches && signatureValid && certSelfSigned && certValidAtSigning
        val signerName = sig.name?.takeIf { it.isNotBlank() }
            ?: Regex("CN=([^,]+)").find(cert.subjectX500Principal.name)?.groupValues?.getOrNull(1).orEmpty()
        val detail = when {
            claimedDigest == null -> "Atribut messageDigest tidak ditemukan — digest tidak dapat dibuktikan"
            !digestMatches -> "Digest dokumen tidak cocok — dokumen berubah setelah ditandatangani"
            !signatureValid -> "Tanda tangan kriptografis tidak cocok dengan sertifikat"
            !certSelfSigned -> "Sertifikat bukan self-signed yang valid"
            !certValidAtSigning -> "Sertifikat tidak berlaku pada tanggal penandatanganan"
            else -> "VALID"
        }
        return SignatureVerification(
            signerName = signerName,
            signDateMillis = signDate?.time,
            digestAlgorithm = digestAlgName,
            certSubject = cert.subjectX500Principal.name,
            certSelfSigned = certSelfSigned,
            certValidAtSigningDate = certValidAtSigning,
            digestMatches = digestMatches,
            signatureValid = signatureValid,
            valid = valid,
            detail = detail
        )
    }
}
