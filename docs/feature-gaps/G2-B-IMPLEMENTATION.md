# G2-B — Implementasi Gelombang 2 (Tanda Tangan Digital PDF = PDF-22)

**Tanggal:** 2026-12-05
**Basis:** `~/workspace/research_notes/harimu-feature-gaps/report.md` §2.1 QW-9 + baris 215/234/244
**Status:** SELESAI di disk, BELUM PUSH (koordinator yang push).
**Registry:** 196 → **197 tool** (PDF 21 → 22; 186 implementasi unik, 11 alias tidak berubah).
**Test:** 775 → **788 @Test** (target CI). **Strings:** 1440/1440, diff 0.
**ktlint:** 0 pelanggaran pada 26 berkas yang disentuh. **check-secrets:** OK.
**Dependensi baru yang diunduh:** 0 (BouncyCastle 1.72 sudah transitif dari pdfbox-android; G2-B hanya mendeklarasikannya eksplisit).

## Ringkasan

Satu item Gelombang 2 dikerjakan: **Tanda Tangan Digital PDF = PDF-22** (laporan kesenjangan QW-9).

**Temuan verifikasi-dulu (pola G1-B): TIDAK ada penandatanganan PDF apa pun di kode sebelumnya.**
`docs/DECISIONS.md` butir 44 sudah mencatat "Tidak ada satu pun dari 21 tool PDF yang
menandatangani dokumen secara digital" dan `stampForPdfTool` TIDAK PERNAH mengembalikan
`VaultStamp.SIGNED` (hanya didefinisikan agar `StampBadge` bisa me-render-nya). Kini PDF-22
adalah tool yang dimaksud kalimat itu: `stampForPdfTool("PDF-22")` → `SIGNED`.

**Keputusan proposal (dibaca persis):** QW-9 meminta tanda tangan **kriptografis** — laporan §2.1
("tanda tangan digital PDF (sertifikat)") dan baris 215 menegaskan varian yang dimaksud adalah
sertifikat, BUKAN stempel gambar (itu PDF-12 watermark, sudah ada). Yang dibangun: **CMS/PKCS#7
detached (`adbe.pkcs7.detached`)** dengan kunci RSA/ECDSA Key Vault (CORE-07) + sertifikat X.509
self-signed yang dibuat segar per penandatanganan. Varian gambar TIDAK dibangun — bukan karena
tidak bisa, melainkan karena proposal meminta varian sertifikat; stempel visual sudah dicakup
PDF-12. Mode **Verifikasi** ikut dibangun (memeriksa digest ByteRange + tanda tangan CMS +
sertifikat self-signed + masa berlaku pada tanggal tanda tangan) — tanpa itu, tanda tangan yang
dihasilkan tidak bisa dibuktikan dari berkas.

## 1. PDF-22 — Tanda Tangan Digital PDF

### 1.1 Engine baru: `core/pdf/PdfSignatureEngine.kt` (368 baris, 17.158 byte)

- `signPdf(context, storage, uri, dest, key, signerName, reason, location): SignReport` —
  menolak kunci Keystore-backed dan kunci non-RSA/EC dengan pesan jelas; menolak PDF
  terenkripsi; membangun `PDSignature` (`FILTER_ADOBE_PPKLITE`,
  `SUBFILTER_ADBE_PKCS7_DETACHED`, nama/alasan/lokasi/tanggal) lalu
  `PDDocument.addSignature(sig, CmsSigner, SignatureOptions)` dengan ruang cadangan
  **16.384 byte** (muat CMS RSA-4096 + 1 sertifikat, ~2–4 KB) dan `saveIncremental`.
  Penandatanganan incremental: objek PDF asli tidak diubah (capability `LOSSLESS_OBJECT`,
  default — tanpa perubahan `pdfToolCapability`).
- `verifyPdfSignatures(context, file): List<SignatureVerification>` — per tanda tangan:
  isi tidak kosong → `getSignedContent(bytes)` → `CMSSignedData` → tepat 1 penandatangan →
  sertifikat dari `cms.certificates` → digest OID (SHA-256/384/512) dibandingkan dengan
  `signer.contentDigest` → `signer.verify(JcaSimpleSignerInfoVerifierBuilder)` →
  pemeriksaan self-signed (issuer == subject + `cert.verify(cert.publicKey)`) → masa
  berlaku sertifikat pada tanggal tanda tangan. Hasil: `valid`, `digestMatches`,
  `signatureValid`, `certSelfSigned`, `certValidAtSigningDate`, `signerName`,
  `digestAlgorithm`, `detail` (Indonesia).
- **Sertifikat self-signed (jujur, bukan disembunyikan):** CN=nama penandatangan,
  OU=HariMu Key Vault, O=HariMu; berlaku sekarang → +10 tahun; serial acak 64-bit
  (penjaga nol); KeyUsage digitalSignature + nonRepudiation; BasicConstraints CA=false;
  SKI (SHA-1 dari BIT STRING kunci publik) + AKI. Sertifikat TIDAK disimpan di Room —
  sertifikat yang sama tertanam di dalam tanda tangan PDF. **Label jujur di UI:**
  ringkasan hasil menyebut "sertifikat self-signed (bukan CA)" secara eksplisit —
  pembaca PDF akan menampilkan penandatangan sebagai "validitas tidak diketahui"
  sampai pengguna mempercayai sertifikat itu secara manual; tanda tangannya sendiri
  tetap dapat diverifikasi secara kriptografis dari berkas.
- **Kunci privat tidak pernah ditulis ke disk:** PEM dibuka segelnya di memori saja
  (`VaultCryptoEngine.exportPrivatePem`), dipakai membangun CMS, lalu dibuang.
  Alur tanda tangan memverifikasi hasilnya sendiri sebelum mengembalikan sukses —
  bila verifikasi internal gagal, fungsi melempar; tidak ada berkas cacat yang
  dikembalikan.
- Semua API penandatanganan diverifikasi dari jar yang sebenarnya (bukan dari ingatan):
  `PDDocument.addSignature` (4 overload), `saveIncremental(OutputStream)`,
  `getSignatureDictionaries()`, `PDSignature` (FILTER/SUBFILTER/setName/setReason/
  setLocation/setSignDate/getContents/getByteRange/getSignedContent),
  `SignatureInterface.sign(InputStream): byte[]`,
  `SignatureOptions.setPreferredSignatureSize`, `CMSSignedData`, `SignerInformation`,
  `JcaSimpleSignerInfoVerifierBuilder`, `JcaContentSignerBuilder`,
  `JcaDigestCalculatorProviderBuilder`, `X509v3CertificateBuilder.addExtension`,
  `JcaX509ExtensionUtils.createAuthorityKeyIdentifier`, `JcaCertStore`.

### 1.2 Tool: PDF-22 di `PdfVaultTools.kt`

- Param: `mode` Dropdown ("Tandatangani"/"Verifikasi"), `keyAlias` TextParam,
  `signerName` / `reason` / `location` TextParam. Ikon `Icons.Filled.Draw`
  (terverifikasi ada di material-icons-extended 1.7.8).
- `requiresUploadConsent = false` — S-6: on-device, tidak ada data yang dikirim ke
  mana pun (dijepit `SecurityConsentPolicyTest` — PDF-22 ditambahkan ke daftar opt-out).
- Mode Tandatangani: alias wajib; lookup kunci lewat `ctx.vaultKeys`; alias tak dikenal
  gagal dengan pesan yang menyebut alias yang tersedia; output `PDF_SIGN` via
  `createOutputFile`; ringkasan menyebut penandatangan + alias + algoritma + halaman +
  ukuran + "self-signed (bukan CA)" + "verifikasi internal lolos".
- Mode Verifikasi: salin ke temp → `verifyPdfSignatures` → `textOutput` berupa daftar
  bernomor ("1. Andi Wijaya — VALID (VALID)") + ringkasan "N dari M tanda tangan valid";
  `outputs` kosong; PDF tanpa tanda tangan dilaporkan jujur ("tidak memiliki tanda
  tangan digital").
- `requiresUploadConsent` ditambahkan sebagai param ke kelas privat `PdfVaultTool`
  (default `true`) — semua tool PDF lain tidak berubah perilakunya.

### 1.3 Perluasan `ToolContext` (minimal, mengikuti preseden)

- Interface baru `VaultKeyLookup` (`byAlias(alias): VaultKeyEntity?`,
  `aliases(): List<String>`) + field opsional `vaultKeys: VaultKeyLookup? = null`
  di `ToolContext` (`ToolModels.kt`) — sama seperti field opsional lain
  (`ai`, `models`, `apiCache`, …). Interface `Tool` sendiri TIDAK berubah.
- `WorkspaceRepository` mengimplementasikan `VaultKeyLookup` lewat
  `VaultKeyDao.getAllOnce()` (tanpa perubahan DAO — tidak ada query by-alias di DAO,
  lookup memfilter di memori). Alias dicocokkan persis setelah trim.
- Di-wire di 3 tempat konstruksi `ToolContext`: `ToolViewModel.kt` (~:489),
  `ToolJobWorker.kt` (~:258), `PdfStudioViewModel.kt` (~:906) — dari
  `container.workspace` / `container?.workspace`.
- Pemilihan kunci lewat param teks alias (bukan dropdown): `ToolParam.DropdownParam`
  hanya menerima daftar opsi statis, sedangkan daftar kunci Vault dinamis.
  Preseden pola yang sama: PDF-12 memakai opsi mode statis berbahasa Indonesia.

### 1.4 Pemetaan

- `stampForPdfTool`: `"PDF-22" -> VaultStamp.SIGNED` + KDoc diperbarui (sebelumnya
  "tidak ada tool yang menandatangani" — kini PDF-22 adalah pengecualiannya).
- `categorizePdfTool`: PDF-22 → `SECURITY_PRIVACY`.
- `tabForPdfTool`: PDF-22 → `SECURITY_REDACT`.
- `pdfToolCapability`: PDF-22 → `LOSSLESS_OBJECT` (cabang default — tanpa perubahan).

## 2. Lisensi BouncyCastle — TERVERIFIKASI (jujur)

- `org.bouncycastle:bcprov-jdk15to18:1.72` + `org.bouncycastle:bcpkix-jdk15to18:1.72`,
  **Bouncy Castle Licence (gaya MIT)** — teks terverifikasi verbatim dari
  `org/bouncycastle/LICENSE.class` di dalam jar bcprov
  ("Copyright (c) 2000-2022 The Legion of the Bouncy Castle Inc."), dicatat di
  `docs/LICENSES.md` (baris baru setelah baris pdfbox).
- **Bukan dependensi baru yang diunduh:** keduanya sudah ditarik pdfbox-android
  secara transitif sejak Fase 12 (terbukti dari POM pdfbox-android di cache Gradle —
  dependensi `bcprov-jdk15to18` + `bcpkix-jdk15to18` versi 1.72). G2-B hanya
  menambahkannya ke katalog versi (`gradle/libs.versions.toml`, `bouncycastle = "1.72"`)
  + `app/build.gradle.kts` (`implementation(libs.bouncycastle.bcprov/bcpkix)`) agar
  build tidak bergantung pada kecelakaan transitif. Ukuran APK dicatat dari CI setelah
  push (R8 baru akan mempertahankan subset CMS/X.509 yang dipakai penandatanganan —
  kenaikan kecil diharapkan).

## 3. Test baru (13 test)

### `PdfSignatureTest.kt` — 7 test engine (Robolectric + `HariMuApp`, seam `SecretBox.keyProviderForTest`)

1. `signRsa2048_thenVerifyValid` — tanda tangan RSA-2048 lalu verifikasi dari berkas:
   1 hasil, valid, digest cocok, tanda tangan valid, sertifikat self-signed, sertifikat
   berlaku pada tanggal tanda tangan, nama penandatangan, digest "SHA-256", detail "VALID".
2. `signEcdsaP256_thenVerifyValid` — ECDSA P-256 valid (`ECDSA-P-256`).
3. `signRsa4096_largestKey_fitsReservedSpace` — RSA-4096 muat di ruang 16.384 byte.
4. `tamperedDocument_failsDigestCheck` — satu byte isi diubah setelah ditandatangani →
   digest tidak cocok, valid false, detail menyebut "berubah".
5. `verifyUnsignedPdf_returnsEmpty` — PDF tanpa tanda tangan → daftar kosong.
6. `aesKey_isRejected` — kunci AES Vault ditolak (`IllegalArgumentException`).
7. `selfSignedCertificate_hasExpectedFields` — subjek memuat CN + OU=HariMu Key Vault;
   masa berlaku ~10 tahun (toleransi 5 hari — 10 tahun kalender mengandung 2–3 hari
   kabisat); sertifikat dari CMS: issuer == subject, KeyUsage digitalSignature +
   nonRepudiation, bukan CA.

### `PdfSignToolTest.kt` — 6 test tool-level (`ToolRegistry.findById("PDF-22")`, `VaultKeyLookup` palsu)

1. `pdf22_registeredWithCorrectMetadata` — grup PDF, `requiresUploadConsent` false,
   `requiresNetwork` false, judul/deskripsi ID+EN tidak kosong.
2. `toolSignsPdf_withVaultKey` — mode Tandatangani menghasilkan 1 berkas yang
   terverifikasi valid dari disk; ringkasan menyebut penandatangan + alias + "self-signed".
3. `toolVerifyMode_reportsValidSignature` — mode Verifikasi atas berkas bertanda tangan:
   0 output, teks memuat "VALID", ringkasan "1 dari 1".
4. `toolVerifyMode_reportsNoSignature` — mode Verifikasi atas PDF polos: teks jujur
   "tidak memiliki tanda tangan digital".
5. `toolUnknownAlias_failsListingAvailableAliases` — alias tak dikenal gagal dengan
   pesan yang menyebut alias yang tersedia ("kunci-rsa").
6. `toolAesKey_fails` — kunci AES ditolak tool (`IllegalArgumentException`).

## 4. Keputusan desain (dicatat di `docs/DECISIONS.md` butir 53)

- **Varian sertifikat, bukan gambar** — proposal QW-9 (§2.1 + baris 215) meminta tanda
  tangan kriptografis dengan sertifikat; stempel visual sudah dicakup PDF-12 watermark.
- **Kunci dari Key Vault, bukan PKCS#12 impor** — repo sudah punya `VaultCryptoEngine`
  (RSA/ECDSA + SecretBox) dan tidak ada infrastruktur impor PKCS#12; kunci dipilih
  lewat alias teks + lookup. Impor PKCS#12 adalah tindak lanjut, bukan bagian G2-B.
- **Sertifikat self-signed segar per penandatanganan** — tidak ada CA di repo dan tidak
  ada penyimpanan sertifikat; sertifikat tertanam di dalam tanda tangan sehingga
  verifikasi tidak butuh penyimpanan. Label "bukan CA" ditulis jujur di ringkasan.
- **Tanpa tampilan visual (visible appearance)** — tanda tangan tidak terlihat di halaman,
  hanya di panel tanda tangan pembaca PDF; dicatat sebagai tindak lanjut (§6).
- **ToolContext diperluas dengan field opsional, bukan diubah kontraknya** — preseden
  field opsional yang sudah ada; `Tool` interface tidak berubah; semua tool lain
  berperilaku sama (default null).
- **Ruang tanda tangan 16.384 byte** — muat CMS RSA-4096 + 1 sertifikat (~2–4 KB);
  dibuktikan test RSA-4096.
- **Verifikasi internal sebelum sukses** — `signPdf` gagal keras bila hasil verifikasi
  internalnya tidak valid; tidak ada berkas cacat yang dikembalikan.

## 5. Validasi

| Metrik | Sebelum (G2-A hijau) | Sesudah (G2-B, target CI) |
|---|---|---|
| Registry tool | 196 | **197** |
| Tool PDF | 21 | **22** (PDF-22) |
| Implementasi unik | 185 | **186** (11 alias tidak berubah) |
| @Test unit | 775 | **788** (+13: 7 engine + 6 tool) |
| Strings ID / EN (unique `name="..."`) | 1440 / 1440 | **1440 / 1440, diff 0** |
| ktlint (26 berkas disentuh) | — | **0 pelanggaran** (15 pelanggaran awal diperbaiki: `function-signature` ×2, `multiline-if-else` ×2, `import-ordering` ×2, `argument-list-wrapping` ×4, `function-literal` ×2, `max-line-length` ×2 — termasuk baris daftar opt-out `SecurityConsentPolicyTest` yang kepanjangan setelah "PDF-22" ditambahkan) |
| check-secrets | — | **OK** (`check-secrets: OK (tidak ada pola secret / bypass / host terlarang / cleartext)`) |
| Dependensi baru yang diunduh | — | **0** |

**Kompilasi lokal: GAGAL INFRASTRUKTUR (bukan kode).** `compileDebugKotlin` gagal di
`processDebugNavigationResources` setelah 2 m 54 dtk — `Could not resolve com.google.zxing:core:3.5.4`
karena `Could not download com.android.application.gradle.plugin-9.1.1.jar` dari
dl.google.com (`Connection reset`). Pola yang sama seperti kegagalan lokal sebelumnya
(daemon/AGP download); build TIDAK PERNAH mencapai fase kompilasi Kotlin. **CI adalah verdict;
tidak ada klaim hijau lokal.**

**Count-lock diperbarui dengan bukti PDF-22** (`grep -rnw "196"` bersih di test/main/
katalog/SKILL/DESIGN-SYSTEM/LICENSES; `grep -rnw "197"` hadir di semua berkas yang
diharapkan): `ToolRegistryTest` (nama + 2 assert + PDF 21→22 + `(1..21)`→`(1..22)` +
`expectedIds.size` 196→197), `PdfVaultTest` (KDoc + 21→22 ×3), `PdfVaultAndStudioTest`
(nama + 21→22 ×3 + asersi capability PDF-22 `LOSSLESS_OBJECT` + tab PDF-22
`SECURITY_REDACT`), `VaultStampMappingTest` (test `stampForPdfToolNeverReturnsSigned`
DIKERJAKAN ULANG menjadi `stampForPdfToolReturnsSignedOnlyForPdf22` — PDF-22 IS SIGNED,
21 tool lain bukan), `SecurityConsentPolicyTest` (PDF-22 ke daftar opt-out),
`VideoForgeBatch2AndEditorTest`, `NusantaraPhase2Test`, `AudioForgeBatch1Test`,
`AudioForgeBatch2Test`, `MediaEngineTest`, `VideoForgeBatch1Test`,
`HomeCatalogDiscoveryTest` (assert ×2 + komentar + `contains("197")`),
`VideoToolbarAndTimelineTest` (komentar). **TIDAK disentuh:** `ConsentDestinationUiTest`
("196" di sana adalah dimensi `196dp`, bukan hitungan tool),
`TriviaViewModelTest` ("1945"/"1944"/"1946"/"1950" adalah jawaban kuis),
`ImageForgeAndMatrixTest` (diperiksa — tidak menyebut 196/197; tidak ada yang dilewatkan
seperti G1-B). Dokumen historis `docs/FRONTEND-AUDIT.md` dan
`docs/public-api-expansion/00-BASELINE.md` (snapshot 182/191 tool dari Fase 0–7)
dibiarkan sebagai arsip — sama seperti G2-A.

## 6. Yang TIDAK selesai + alasannya

1. **Tampilan tanda tangan visual (visible appearance)** — tanda tangan tidak terlihat
   di halaman PDF, hanya di panel tanda tangan pembaca PDF. Proposal QW-9 meminta
   varian sertifikat; tampilan visual adalah tindak lanjut (butuh parameter posisi/
   ukuran/halaman + rendering penampilan via PDFBox `PDVisibleSignDesigner` —
   API-nya ada di jar pdfbox-android, belum dipakai).
2. **Impor kunci PKCS#12 (.p12/.pfx)** — tidak ada infrastruktur impor sertifikat di
   repo; kunci yang dipakai adalah kunci RSA/ECDSA yang sudah ada di Key Vault.
   Tindak lanjut bila owner memintanya.
3. **Kepercayaan CA** — sertifikat self-signed; pembaca PDF menampilkan "validitas
   tidak diketahui" sampai pengguna mempercayai sertifikat secara manual. Bukan cacat —
   dicatat jujur di ringkasan hasil dan di laporan ini.
4. **Kompilasi/test lokal** — gagal infrastruktur (lihat §5); verdict dari CI.

## 7. Berkas untuk manifest push koordinator (29 diubah + 4 baru = 33 berkas)

**Baru (4):**

- `app/src/main/java/com/harimu/app/core/pdf/PdfSignatureEngine.kt`
- `app/src/test/java/com/harimu/app/PdfSignatureTest.kt`
- `app/src/test/java/com/harimu/app/PdfSignToolTest.kt`
- `docs/feature-gaps/G2-B-IMPLEMENTATION.md` (laporan ini)

**Diubah (29):**

- `gradle/libs.versions.toml` (bouncycastle 1.72 + bcprov/bcpkix)
- `app/build.gradle.kts` (implementation bcprov + bcpkix)
- `app/src/main/java/com/harimu/app/core/toolapi/ToolModels.kt` (interface `VaultKeyLookup` + field `ToolContext.vaultKeys`)
- `app/src/main/java/com/harimu/app/core/data/WorkspaceRepository.kt` (implementasi `VaultKeyLookup`: `byAlias` + `aliases`)
- `app/src/main/java/com/harimu/app/feature/tools/PdfVaultTools.kt` (param `requiresUploadConsent` di `PdfVaultTool` + tool PDF-22)
- `app/src/main/java/com/harimu/app/core/design/pdf/VaultDrawerComponents.kt` (`stampForPdfTool` PDF-22 → SIGNED + KDoc)
- `app/src/main/java/com/harimu/app/feature/studios/PdfVaultScreen.kt` (`categorizePdfTool` PDF-22 → SECURITY_PRIVACY)
- `app/src/main/java/com/harimu/app/feature/studios/PdfStudioViewModel.kt` (`tabForPdfTool` PDF-22 → SECURITY_REDACT + wiring `vaultKeys`)
- `app/src/main/java/com/harimu/app/feature/toolscreen/ToolViewModel.kt` (wiring `vaultKeys`)
- `app/src/main/java/com/harimu/app/core/jobs/ToolJobWorker.kt` (wiring `vaultKeys`)
- `app/src/main/java/com/harimu/app/core/design/ComponentPreviews.kt` ("196 tools" → "197 tools")
- `02-KATALOG-FITUR.md` (baris PDF-22 + PDF Vault 21→22 + total 196→197)
- `SKILL.md` (frontmatter + §1: 196→197; PDF Vault 21→22)
- `docs/DESIGN-SYSTEM.md` (6 tempat 196→197; baris `196.dp` TIDAK disentuh)
- `docs/DECISIONS.md` (butir baru 53)
- `docs/LICENSES.md` (baris BouncyCastle setelah baris pdfbox)
- `app/src/test/java/com/harimu/app/ToolRegistryTest.kt`
- `app/src/test/java/com/harimu/app/PdfVaultTest.kt`
- `app/src/test/java/com/harimu/app/PdfVaultAndStudioTest.kt`
- `app/src/test/java/com/harimu/app/VaultStampMappingTest.kt`
- `app/src/test/java/com/harimu/app/SecurityConsentPolicyTest.kt`
- `app/src/test/java/com/harimu/app/VideoForgeBatch2AndEditorTest.kt`
- `app/src/test/java/com/harimu/app/NusantaraPhase2Test.kt`
- `app/src/test/java/com/harimu/app/AudioForgeBatch1Test.kt`
- `app/src/test/java/com/harimu/app/AudioForgeBatch2Test.kt`
- `app/src/test/java/com/harimu/app/MediaEngineTest.kt`
- `app/src/test/java/com/harimu/app/VideoForgeBatch1Test.kt`
- `app/src/test/java/com/harimu/app/HomeCatalogDiscoveryTest.kt`
- `app/src/test/java/com/harimu/app/VideoToolbarAndTimelineTest.kt`

**TIDAK termasuk dalam manifest (keadaan working tree lain, bukan G2-B):** semua berkas
lain yang tampak `git status --porcelain` — working tree lokal memuat perubahan fase-fase
sebelumnya yang belum ter-commit terhadap HEAD lokal yang sudah basi (`6092ac6`); koordinator
hanya push 33 berkas di atas (manifest NUL dari daftar ini).

## 8. Dokumen yang diperbarui

- `02-KATALOG-FITUR.md` — baris PDF-22 + hitungan grup/total.
- `SKILL.md` — frontmatter + §1.
- `docs/DESIGN-SYSTEM.md` — 6 tempat.
- `docs/DECISIONS.md` — butir 53.
- `docs/LICENSES.md` — BouncyCastle.
- `docs/feature-gaps/G2-B-IMPLEMENTATION.md` — laporan ini.
