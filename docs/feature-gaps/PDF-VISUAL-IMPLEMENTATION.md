# Tanda Tangan Visual PDF — Tindak Lanjut G2-B / PDF-22

**Tanggal:** 2026-12-07
**Basis:** `docs/DECISIONS.md` butir 53 (G2-B: "tampilan tanda tangan visual — dicatat
sebagai tindak lanjut") + `docs/feature-gaps/G2-B-IMPLEMENTATION.md`
**Status:** SELESAI di disk, BELUM PUSH (koordinator yang push).
**Branch:** `feat/pdf-visual-signature` (dari `fix/finance-seed-race` 9eac655 = remote main f083ca9e).
**Registry:** 206 → **206 tool** (bukan tool baru; PDF-22 diperluas saja).
**Test:** 1034 → **1047 @Test** (target CI; 10 awal + 3 ronde perbaikan review).
**Strings:** 1616/1616, diff 0.
**ktlint:** 0 pelanggaran pada 4 berkas yang disentuh (ronde perbaikan review:
0 pelanggaran pada 2 berkas Kotlin yang diubah lagi). **check-secrets:** tidak dijalankan ulang
(tidak ada secret yang disentuh; skrip `scripts/check-secrets.sh` sudah kotor di tree sebelum
pekerjaan ini dimulai — 0 byte diff — dan tidak diubah).
**Dependensi baru yang diunduh:** 0 (hanya API pdfbox-android 2.0.27.0 + BouncyCastle 1.72
yang sudah ada).

## Ringkasan

Tindak lanjut G2-B yang dicatat di butir 53: tanda tangan digital PDF-22 kini bisa
**terlihat di halaman** — widget anotasi tanda tangan dengan kotak + teks nama
penandatangan, tanggal tanda tangan (id-ID), alasan, dan lokasi. Default tool
**menyala** (itulah gunanya fitur ini); dimatikan lewat toggle "Tampilan Visual".
Mode "Verifikasi" tidak berubah. Tanpa gambar tanda tangan di v1.

## 1. Pilihan cara render — diputuskan dari jar, bukan dari ingatan

Dua kandidat dari brief, keduanya diverifikasi dengan `javap` terhadap
`classes.jar` di dalam `pdfbox-android-2.0.27.0.aar` dari cache Gradle
(`~/.gradle/caches/modules-2/files-2.1/com.tom-roush/pdfbox-android/2.0.27.0/…`):

- **(a) API visible PDFBox — DITOLAK untuk v1.** Kelas-kelasnya ADA:
  `PDVisibleSignDesigner`, `PDVisibleSigProperties`, `SignatureOptions.setVisualSignature`
  (3 overload: `File` / `InputStream` / `PDVisibleSigProperties`) + `setPage(int)`.
  Tetapi SEMUA konstruktor `PDVisibleSignDesigner` butuh gambar (Bitmap / InputStream
  gambar) atau template PDF (`InputStream` saja = template) — dan
  `PDVisibleSigProperties.buildSignature()` membangun tampilannya dari designer
  bergambar itu. Tanpa gambar tanda tangan di v1, jalur ini tidak bisa dipakai.
- **(b) Appearance stream manual — DIPAKAI.** `PDAnnotationWidget` (javap:
  `setParent`, `setAppearance`/`getAppearance` di induk `PDAnnotation`,
  `setRectangle`, `setPrinted`), `PDAppearanceDictionary.setNormalAppearance
  (PDAppearanceStream)`, `PDAppearanceStream(PDDocument)`,
  `PDPageContentStream(PDDocument, PDAppearanceStream)`, `PDFormXObject.setBBox`
  (di Kotlin: properti `bBox` — `bbox` huruf kecil semua TIDAK dikenali kotlinc,
  terbukti lewat negative control: berkas mini dengan `stream.bbox` gagal
  `unresolved reference 'bbox'`, dengan `stream.bBox` lolos exit 0),
  `PDTerminalField.getWidgets()`, `PDPage.getAnnotations()/setAnnotations()`,
  `PDResources.add(PDFont)`, `PDFont.getStringWidth(String)`,
  `PDSignatureField(PDAcroForm)`, `PDDocumentCatalog.getAcroForm()`.
  Detail perilaku `addSignature` dibuktikan dari bytecode (`javap -c PDDocument`):
  ia membuat `PDSignatureField` + satu widget (`getWidgets()[0]`, `setPage`,
  `setPrinted(true)`), lalu memanggil `prepareNonVisibleSignature(widget)` bila
  tanpa visual — widget itu dipakai ulang di sini, bukan dibuat baru.

## 2. Engine: `core/pdf/PdfSignatureEngine.kt`

- `data class VisualSignatureAppearance(pageIndex: Int? = null, rect: PDRectangle =
  PDRectangle(36f, 36f, 200f, 60f))` — `pageIndex` null = halaman TERAKHIR,
  selain itu indeks 0-based; `rect` dalam poin PDF, RELATIF terhadap origin
  `cropBox` halaman target (sudut kiri-bawah halaman yang terlihat) — bukan
  koordinat absolut. `resolveVisualPage` mengembalikan indeks + rect EFEKTIF
  (rect digeser sebesar `cropBox.lowerLeft`) dan widget + appearance stream
  memakai rect efektif itu; untuk cropBox (0,0) perilaku identik dengan
  koordinat absolut (regresi N1 ronde review: PDF dengan `cropBox.lowerLeft`
  bukan (0,0) — mis. trim/bleed offset — sebelumnya gagal ditandatangani
  dengan visual default menyala, padahal tanpa visual bisa).
- `signPdf(..., appearance: VisualSignatureAppearance? = null)` — parameter
  TERAKHIR, default null = perilaku lama (tanda tangan tak terlihat); semua
  pemanggil lama tidak berubah.
- Validasi dengan `require` (pesan id-ID) SEBELUM sertifikat dibuat:
  `pageIndex` dalam `0 until numberOfPages`; `rect` lebar minimal 20 pt dan
  tinggi minimal 12 pt (kotak degenerat ditolak — sebelumnya 0,5×0,5 pt lolos
  lalu semua baris teks dilewati diam-diam); rect EFEKTIF seluruhnya di dalam
  `cropBox` halaman target.
- Nama penandatangan di baris pertama stream: bila `sanitizeAppearanceText`
  menghasilkan string kosong (nama sepenuhnya non-Latin), dipakai alias kunci
  sebagai fallback; bila alias juga kosong setelah sanitasi, baris dibiarkan
  kosong seperti sebelumnya.
- Urutan di dalam `signPdf`: validasi → `SignatureOptions.setPage(target)` →
  `doc.addSignature(...)` → `attachVisualAppearance(...)` → `saveIncremental`.
  Semua modifikasi visual terjadi SEBELUM `saveIncremental`, jadi widget +
  appearance stream ikut masuk ke dalam ByteRange yang ditandatangani.
- `attachVisualAppearance`: field baru dicari lewat selisih snapshot field
  sebelum/sesudah `addSignature` (bukan lewat nama — `PDSignatureField`
  tidak punya nama stabil); widget = `field.widgets.firstOrNull()` (dipakai
  `getWidgets()`, BUKAN `getWidget()` yang deprecated di Java — kotlinc
  memperingatkan itu pada percobaan pertama); widget diberi `rectangle`,
  `PDAppearanceDictionary` + normal appearance stream, `setPrinted(true)`,
  lalu ditambahkan ke `/Annots` halaman target bila belum ada (plus
  `setNeedToBeUpdated(true)` pada halaman + widget, mengikuti jalur visible
  PDFBox sendiri).
- `buildVisualAppearanceStream`: `PDAppearanceStream(doc)` + `bBox` (0,0,w,h)
  + `PDResources` (HELVETICA + HELVETICA_BOLD) + `PDPageContentStream`:
  garis batas 0.75 pt (`addRect` inset 0.5 pt + `stroke`), lalu baris teks:
  nama penandatangan (HELVETICA_BOLD 10 pt), tanggal `d MMMM yyyy, HH:mm`
  locale `id-ID` (HELVETICA 8 pt), alasan (bila non-blank), lokasi (bila
  non-blank). Baris yang tidak muat (kotak terlalu pendek) dilewati.
- Teks disanitasi ke WinAnsiEncoding (karakter di luar 0x20–0x7E / 0xA0–0xFF
  diganti spasi — `showText` Helvetica melempar untuk glif yang tidak bisa
  di-encode; slot WinAnsi tak terdefinisi — kontrol C1 0x81, 0x8D, 0x8F, 0x90,
  0x9D + soft hyphen 0xAD — dikecualikan eksplisit, kondisi ditulis dengan
  tanda kurung eksplisit supaya presedensi `||`/`&&` terbaca jelas) dan
  dipotong dengan `...` bila lebih lebar dari kotak
  (`getStringWidth`, dihitung per baris).
- KDoc engine diperbarui: klaim "Tidak ada tampilan tanda tangan visual"
  dihapus, diganti deskripsi appearance opsional + rujukan ke
  `attachVisualAppearance`.

## 3. Tool: PDF-22 di `PdfVaultTools.kt`

- Param baru `ToolParam.ToggleParam("visual", "Tampilan Visual", "Visual
  Appearance", true)` — ToggleParam sudah ada (`ToolModels.kt`) dan polanya
  dipakai banyak tool lain (`input.getBoolean("visual", true)`); DropdownParam
  "Ya"/"Tidak" tidak diperlukan.
- Cabang Tandatangani: `appearance = if (visual) VisualSignatureAppearance()
  else null` (default halaman terakhir, kotak default). Cabang Verifikasi:
  tidak menyentuh param visual sama sekali.
- Ringkasan hasil menyebut "tampilan visual di halaman terakhir" (id) /
  "visual appearance on the last page" (en) bila visual menyala; tidak ada
  sebutan itu bila mati. Judul/deskripsi/param inline bilingual seperti semua
  tool PDF — tanpa entri strings.xml (paritas 1616/1616 dipertahankan).

## 4. Test baru (13 test)

### `PdfVisualSignatureTest.kt` — 10 test engine (Robolectric + `HariMuApp`, pola `PdfSignatureTest`)

1. `defaultAppearance_onLastPage_validWidgetWithSignerName` — PDF 3 halaman,
   appearance default: `verifyPdfSignatures` valid + 1 widget di halaman
   terakhir + rect sama persis dengan yang diminta (36, 36, 200×60) +
   stream /AP (dibaca lewat `COSStream.getUnfilteredStream()`) mengandung
   nama, alasan, lokasi, dan tahun tanda tangan.
2. `explicitFirstPage_appearanceOnFirstPageOnly` — `pageIndex = 0` pada PDF
   3 halaman: widget hanya di halaman pertama, rect sesuai permintaan.
3. `noAppearance_noWidget_backwardCompatible` — appearance null: verifikasi
   valid + TIDAK ADA widget di halaman mana pun.
4. `pageIndexTooLarge_throwsIllegalArgument` — pageIndex 3 pada PDF 3 halaman.
5. `pageIndexNegative_throwsIllegalArgument` — pageIndex -1.
6. `rectZeroWidth_throwsIllegalArgument` — lebar 0.
7. `rectOutsidePage_throwsIllegalArgument` — kotak keluar dari A4 (500+200 > 595).
   Keempat test penolakan ini mengassert juga pesan `IllegalArgumentException`
   ("di luar rentang" / "lebar dan tinggi" / "di luar batas halaman").
8. `offsetCropBox_defaultAppearance_shiftedByCropBoxOrigin` (ronde perbaikan
   review, N1) — PDF 1 halaman dengan `cropBox.lowerLeft` (100,100) +
   appearance default: penandatanganan BERHASIL, `verifyPdfSignatures` valid,
   widget rect = (136, 136, 200×60) = rect default digeser origin cropBox.
9. `nonLatinSignerName_fallsBackToKeyAlias` (ronde perbaikan review, N3) —
   signerName "张三" + appearance: `verifyPdfSignatures` valid, stream /AP
   memuat alias kunci ("kunci-visual-cjk"), bukan baris nama kosong.
10. `rectTooSmall_throwsIllegalArgument` (ronde perbaikan review, N5) — kotak
    10×5 pt ditolak `IllegalArgumentException` dengan pesan "lebar dan tinggi".

### `PdfSignToolTest.kt` — 3 test tool-level (tambahan; 6 test lama TIDAK diubah isinya)

1. `toolSignsPdf_visualOnByDefault` — tanpa param `visual`: 1 widget +
   ringkasan menyebut tampilan visual + tanda tangan valid.
2. `toolSignsPdf_visualOff_hasNoWidget` — `visual = false`: 0 widget +
   ringkasan tidak menyebut tampilan visual + tanda tangan valid.
3. `toolVerifyMode_ignoresVisualParam` — mode Verifikasi + param visual:
   tetap VALID, tanpa output berkas.

Helper `signInput` hanya ditambah param opsional `visual: Boolean? = null`
(default null = perilaku lama); helper baru `signatureWidgetCount` menghitung
`PDAnnotationWidget` di semua halaman.

## 5. Validasi

- ktlint 1.5.0 (jar diunduh dari Maven Central dengan verifikasi SHA-1, sama
  seperti langkah CI): **0 pelanggaran** pada 4 berkas yang disentuh
  (`PdfSignatureEngine.kt`, `PdfVaultTools.kt`, `PdfVisualSignatureTest.kt`,
  `PdfSignToolTest.kt`). Putaran pertama menemukan 12 pelanggaran format
  (`condition-wrapping` 2 + `function-signature` 10) — diperbaiki dengan
  `ktlint --format`, lalu 0.
- Bukti kompilasi kotlinc 2.2.10 (kotlin-compiler-embeddable dari cache Gradle):
  closure `PdfSignatureEngine.kt` + 4 stub kompilasi-saja
  (`VaultKeyEntity`/`FileStorageManager`/`VaultCryptoEngine`/`PdfVaultEngine`,
  signature disalin dari sumber asli) dengan classpath android.jar API 36 +
  pdfbox-android 2.0.27.0 `classes.jar` + bcprov/bcpkix/bcutil 1.72 +
  kotlin-stdlib 2.2.10 → **exit 0, 7 class, 0 warning**. Negative control:
  `stream.bbox` exit 1 (`unresolved reference`), `stream.bBox` exit 0.
  Catatan: `CMSAttributes` ternyata tinggal di **bcutil** 1.72 (transitif
  bcpkix), bukan di bcprov/bcpkix — closure awal gagal sebelum bcutil
  ditambahkan; build Gradle tidak terpengaruh (transitif sudah ikut).
- Total @Test dihitung ulang dari disk: 1034 → **1047** (`grep -rn "@Test"`; 10 awal +
  3 ronde perbaikan review).
- Registry TIDAK berubah (206); strings TIDAK berubah (1616/1616).
- **Ronde perbaikan review (fix-up, 7 Des):** N1 rect relatif origin cropBox +
  test cropBox ber-offset; N3 fallback alias kunci untuk nama non-Latin + test;
  N4 slot WinAnsi tak terdefinisi dikecualikan eksplisit; N5 minimum rect 20×12 pt
  + test; N8 assertion pesan di 4 test penolakan; N10 angka §7 diperbaiki
  (5 diubah + 2 baru = 7); N2 batasan rotasi halaman didokumentasikan (§6).
  ktlint 1.5.0 **0** pada 2 berkas Kotlin yang diubah lagi
  (`PdfSignatureEngine.kt`, `PdfVisualSignatureTest.kt`).
- **Belum terverifikasi lokal:** kompilasi Gradle penuh + eksekusi test
  (lihat §6); penampilan visual belum pernah dirender di pembaca PDF
  sungguhan (hanya dibuktikan lewat struktur /AP + isi stream) — verifikasi
  visual di perangkat/emulator adalah tindak lanjut.

## 6. Yang TIDAK selesai + alasannya

- **Kompilasi Gradle lokal + run test lokal:** dicoba `:app:compileDebugKotlin
  --offline --no-daemon` (Gradle 9.3.1 dari `~/gradle-dists`, JDK 17,
  `ANDROID_HOME=~/Android/sdk`) — GAGAL 2× dengan pesan yang sama persis:
  `FAILURE: Build failed with an exception. * What went wrong: The first
  result from the daemon was empty. The daemon process may have died`
  (percobaan 1: `-Xmx1536m`; percobaan 2: `-Xmx1024m`; log
  `~/workspace/pdf-visual-gradle.log` / `pdf-visual-gradle2.log`).
  BUKAN error kompilasi kode — daemon mati sebelum konfigurasi selesai
  (RAM bebas VM saat itu ~133–171 MB). Pola yang sudah diketahui
  (daemon Gradle lokal sering mati, RAM rendah). CI adalah verdict untuk
  kompilasi penuh + 1047 test.
- **Tanpa gambar tanda tangan di v1** (sesuai brief): appearance hanya
  garis batas + teks. Menambah gambar berarti jalur (a) `PDVisibleSignDesigner`
  (butuh Bitmap) atau `PDImageXObject` di dalam appearance stream manual —
  tindak lanjut bila owner meminta.
- **Tanpa pilihan halaman/kotak di UI tool v1:** tool selalu memakai halaman
  terakhir + kotak default 200×60 pt di (36,36). Engine sudah mendukung
  `pageIndex`/`rect` eksplisit; mengeksposnya sebagai param tool adalah
  tindak lanjut kecil (2 param) bila owner meminta.
- **Teks appearance hanya WinAnsi:** nama/alasan/lokasi dengan karakter di
  luar Latin-1 (mis. aksara non-Latin) diganti spasi secara diam-diam —
  dicatat jujur di sini; font Type1 Helvetica tidak punya glif itu.
  Pengecualian: nama penandatangan yang sepenuhnya non-Latin kini memakai
  alias kunci sebagai fallback (bukan baris kosong). Mengganti ke font
  TrueType berlisensi bebas dengan cakupan lebih luas adalah tindak lanjut
  bila dibutuhkan.
- **Halaman ter-rotasi (90°/270°) diabaikan:** rotasi halaman tidak diterapkan
  ke rect — widget tetap valid, tapi kotak muncul di sisi yang tidak diduga
  pada halaman yang dirotasi. Mendukung rotasi (memutar rect mengikuti
  `/Rotate`) adalah tindak lanjut bila dibutuhkan.

## 7. Berkas untuk manifest push koordinator (5 diubah + 2 baru = 7 berkas)

Diubah:
- `app/src/main/java/com/harimu/app/core/pdf/PdfSignatureEngine.kt` (+204/-~0)
- `app/src/main/java/com/harimu/app/feature/tools/PdfVaultTools.kt` (param + summary)
- `app/src/test/java/com/harimu/app/PdfSignToolTest.kt` (+3 test, helper `signInput` opsional)
- `02-KATALOG-FITUR.md` (baris PDF-22)
- `docs/DECISIONS.md` (butir baru 65)

Baru:
- `app/src/test/java/com/harimu/app/PdfVisualSignatureTest.kt` (7 test)
- `docs/feature-gaps/PDF-VISUAL-IMPLEMENTATION.md` (dokumen ini)

TIDAK disentuh: `.github/workflows/*`, secret apa pun, `~/MEMORY.md`,
`ToolRegistry`/`ToolContract`, test lama (isi tidak diubah), versi/dependensi.

## 8. Dokumen yang diperbarui

- `docs/DECISIONS.md` butir 65 (pilihan render + bukti javap + batasan jujur).
- `02-KATALOG-FITUR.md` baris PDF-22 (tampilan visual opsional default menyala).
- KDoc `PdfSignatureEngine` (hapus klaim "tidak ada tampilan visual").
