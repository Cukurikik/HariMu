# Fase 7 — PDF Vault Cabinet (UI/UX Redesign)

> Arah v5 #02 yang di-keep pemilik 2026-12-03: lemari arsip baja, laci berlabel kuningan, folder bertab, stempel status Ditandatangani/Terenkripsi/Terkompres (ref. lemari arsip baja / brankas). Target: 21 tools PDF. Rencana: `docs/uiux-redesign/00-IMPLEMENTATION-PLAN.md` §2.7/§3.7; desain sistem: `docs/DESIGN-SYSTEM.md` §8.8; keputusan: `docs/DECISIONS.md` butir 44.

## 1. Ringkasan hasil

- **Layar PDF Vault disusun ulang menjadi lemari baja** di `PdfVaultScreen`: header brankas dengan `VaultDial` (dial kombinasi dekoratif kecil — statis, bukan kontrol) → **5 laci = 5 kategori `PdfVaultCategory`** (`VaultDrawer`: latar baja, pelat kuningan, pegangan 3 garis, lencana jumlah alat) → dalam laci terbuka: `FolderTabRow` (satu folder per tool kategori itu; ketuk folder = routing yang sama dengan kartu launcher) + kartu launcher yang sudah ada + `VaultDocumentSection` (dokumen hasil job PDF SUCCEEDED per laci).
- **Stempel HANYA dari klaim yang terverifikasi** — `stampForPdfTool` (murni, diuji): PDF-09 → TERKOMPRES, PDF-10 → TERENKRIPSI, semua tool lain → ASLI. **DITANDATANGANI tidak pernah dipakai**: tidak ada satu pun dari 21 tool PDF yang menandatangani dokumen.
- **Daftar dokumen = data job nyata, bukan tabel dokumen:** `JobDao.observeAll()` difilter `groupName == "PDF"` + `status == SUCCEEDED`, dikelompokkan per laci, `updatedAt` terbaru dulu (maks. 5 per laci + teks "+N dokumen lainnya"). Nama berkas dari `decodeJobOutputs`; keberadaan + ukuran dibaca di IO lewat `filesInfoState`; berkas hilang → baris `job_file_missing` tanpa tombol mati.
- **@Test: 643 → 649** (6 test murni baru, 0 @Ignore). **Strings: 1294 → 1302** ID/EN, parity penuh (terverifikasi dari disk, nol perbedaan nama).
- **ktlint 0** pada 5 file Kotlin yang diubah/ditambah. **check-secrets OK.** Compile lokal `:app:compileDebugKotlin` + `:app:compileDebugUnitTestKotlin`: lihat §7.
- **Tidak ada perubahan ToolRegistry/ToolContract, tidak ada dependensi baru, tidak ada test lama yang dilemahkan/dihapus.** File Fase 6 tidak disentuh. `PdfStudioScreen` tidak disentuh.

## 2. File yang diubah / dibuat

| File | Perubahan |
|---|---|
| `app/src/main/java/com/harimu/app/core/design/pdf/VaultDrawerComponents.kt` | **BARU.** `VaultStamp` (enum) + `stampForPdfTool` (murni) + `VaultDrawer` + `FolderTabRow` + `StampBadge` + `VaultDocumentSection` + `VaultDial`. |
| `app/src/test/java/com/harimu/app/VaultStampMappingTest.kt` | **BARU.** 6 test murni (Robolectric runner, pola Fase 4–6). |
| `app/src/main/java/com/harimu/app/feature/studios/PdfVaultScreen.kt` | Aliran job (`container.jobManager.observeAllJobs()` + `collectAsStateWithLifecycle`) + `vaultDocumentsByCategory` (murni) + loop kategori memakai `VaultDrawer` (folder + kartu + dokumen); hero/search/filter/hasil/bridge tidak berubah. |
| `app/src/main/java/com/harimu/app/core/design/pdf/PdfVaultLauncherCard.kt` | `PdfVaultHeroCard`: dial + border/lencana kuningan (CTA tetap `GroupPdf`); `PdfToolLauncherCard`: aksen `GroupPdf` → `VaultBrass`; `PdfCategorySection`: param baru `showHeader` + `expandedOverride` (dipakai laci; bridge tidak berubah). |
| `app/src/main/java/com/harimu/app/core/design/ComponentPreviews.kt` | `PreviewVaultCabinet` (terang + gelap) + import komponen vault + `ToolRegistry` + `Icons.Filled.Lock`. |
| `app/src/main/res/values/strings.xml`, `app/src/main/res/values-en/strings.xml` | String batch 7: 8 butir baru (lihat §4). |
| `docs/DESIGN-SYSTEM.md` | §8.8 baru (Komponen PDF Fase 7). |
| `docs/DECISIONS.md` | Butir 44 baru. |
| `docs/uiux-redesign/07-PDF.md` | Laporan ini. |

`PdfDocumentPreview.kt` dan `PdfPageOrganizerComponents.kt` sengaja **tidak** diubah (komponen studio, di luar hub). File Fase 6 tidak disentuh.

## 3. Kontrak kejujuran — apa yang bergerak dan dari data apa

| Elemen bergerak | Sumber data nyata | Bukti |
|---|---|---|
| Daftar dokumen per laci | Job Room `groupName == "PDF"` + `status == SUCCEEDED`, dikelompokkan `categorizePdfTool(toolId)`, `updatedAt` terbaru dulu | `vaultDocumentsByCategory`, diuji (§5) |
| Stempel per dokumen | `toolId` job → `stampForPdfTool` (hanya PDF-09/10 punya klaim) | `stampForPdfTool`, diuji (§5) |
| Nama berkas dokumen | `decodeJobOutputs(job)` (fallback `outputPath`, lalu `toolTitle`) | `VaultDocumentSection` |
| Ukuran dokumen (mono) | `filesInfoState` di IO (`File.length()`), format `FileStorageManager.companionFormatBytes` | `VaultDocumentSection` |
| Berkas hilang | `filesInfoState.loaded && !exists` → teks `job_file_missing` | `VaultDocumentSection` |
| Folder tab + kartu launcher | Tool registry nyata (`ToolRegistry.byGroup(PDF)`), routing lama | `FolderTabRow`, `PdfCategorySection` |
| Dial kombinasi | — (statis: tidak bergerak, tidak diklik, disembunyikan dari TalkBack) | `VaultDial` |

Yang **tidak** dibuat: stempel DITANDATANGANI (tidak ada tool tanda tangan — lihat §6); parse ukuran sebelum→sesudah dari teks `summary` (tanpa regex atas ringkasan); tombol Buka/Bagikan pada baris dokumen (baris arsip status saja — buka/berbagi tetap lewat Jobs/Riwayat); animasi buka-tutup laci (state boolean saja); laci ke-6 untuk jembatan konverter (bridge tetap `PdfCategorySection` biasa).

## 4. String (batch 7)

8 butir baru di kedua file (paritas **1302/1302**, nol perbedaan nama — terverifikasi dari disk via `comm`):

| Nama | ID | EN |
|---|---|---|
| `vault_documents_title` | Dokumen | Documents |
| `vault_documents_more` | +%1$d dokumen lainnya | +%1$d more documents |
| `vault_stamp_original` | Asli | Original |
| `vault_stamp_compressed` | Terkompres | Compressed |
| `vault_stamp_encrypted` | Terenkripsi | Encrypted |
| `vault_stamp_signed` | Ditandatangani | Signed |
| `vault_drawer_open` | Laci terbuka | Drawer open |
| `vault_drawer_closed` | Laci tertutup | Drawer closed |

Dipakai ulang (tanpa string baru): `job_file_missing`, `pdf_vault_*` yang sudah ada. Tanpa penghapusan yatim. Token vault (`VaultBrass`, `VaultStampRed`, `VaultSealGreen`, `VaultLightBg`, `VaultDarkBg`) sudah ada sejak Fase 1 — tidak ada token baru.

## 5. Test

**Baru: `VaultStampMappingTest` — 6 test murni** (`@RunWith(RobolectricTestRunner::class)`, `@Config(sdk = [36], application = Application::class)`, pola Fase 4–6; tanpa Compose UI test — repo nol `createComposeRule`):

1. `stampForPdfToolMapsCompressAndEncrypt` — PDF-09 → COMPRESSED, PDF-10 → ENCRYPTED.
2. `stampForPdfToolMapsDecryptWatermarkRedactionToOriginal` — PDF-11 (dekripsi), PDF-12 (watermark), PDF-13 (hapus watermark), PDF-14 (redaksi) → ORIGINAL.
3. `stampForPdfToolNeverReturnsSigned` — semua PDF-01..PDF-21 → bukan SIGNED; "PDF-99" dan "" → ORIGINAL.
4. `vaultDocumentsByCategoryKeepsOnlyPdfSucceeded` — hanya job PDF SUCCEEDED yang masuk (RUNNING/FAILED/CNV dikeluarkan); diurutkan `updatedAt` terbaru dulu; kategori kosong → map kosong.
5. `vaultDocumentsByCategoryGroupsByToolCategory` — PDF-01 → PAGES_ORGANIZE, PDF-10 → SECURITY_PRIVACY, PDF-09 → CONVERT_COMPRESS, PDF-15 → OCR_AI, PDF-21 → FORMS_FINISHING.
6. `vaultDocumentsByCategoryEmptyWhenNoJobs` — daftar kosong / tanpa SUCCEEDED → map kosong.

**Total @Test: 643 → 649** (dihitung dari disk: `grep -rho "@Test"` = 649; **0 @Ignore**). **Test lama yang diperbarui: tidak ada.** Semua `testTag` PDF lama dipertahankan (`pdf_vault_screen`, `pdf_vault_open_studio_btn`, `pdf_vault_search_input`, `pdf_filter_*`, `pdf_tool_card_*` — ditegaskan `PdfVaultAndStudioTest.pdfVaultScreenFiltersCategoriesAndNavigatesToStudio`, yang mengklik filter SECURITY_PRIVACY lalu menuntut `pdf_tool_card_PDF-14` tampil); tag baru: `vault_drawer_*`, `vault_folder_tab_*`, `vault_documents_*`, `vault_doc_*`.

## 6. Keputusan teknis (dicatat juga di `docs/DECISIONS.md` butir 44)

- **Pemetaan stempel rencana §2.7 SALAH dan dikoreksi (temuan utama fase ini).** Rencana menulis PDF-11/12 → DITANDATANGANI dan PDF-13/14 → TERENKRIPSI. Verifikasi terhadap `PdfVaultTools.kt` membuktikan sebaliknya: PDF-10 = "Enkripsi PDF" (AES-256, satu-satunya tool enkripsi); PDF-11 = "Dekripsi PDF" (hasilnya justru TANPA enkripsi — mencap TERENKRIPSI adalah klaim palsu); PDF-12 = "Tambah Watermark" (watermark bukan tanda tangan digital — mencap DITANDATANGANI adalah klaim palsu); PDF-13 = "Hapus Watermark (objek)", PDF-14 = "Redaksi Permanen" (keduanya bukan enkripsi). Tidak ada tool tanda tangan di antara 21 tool PDF (PDF-21 hanya mengisi AcroForm). Per rencana §5.5/§8.4 ("stempel yang tidak terverifikasi tidak dipakai"), DITANDATANGANI tidak pernah dipakai: `VaultStamp.SIGNED` hanya didefinisikan agar `StampBadge` bisa me-render-nya, `stampForPdfTool` tidak pernah mengembalikannya (ditegaskan test no. 3).
- **5 laci = 5 kategori (rencana §8.3 ditegaskan ulang).** Riset v5 menggambarkan 3 laci, tetapi enum menggerakkan routing; mengubahnya dilarang §0.1 no. 1.
- **Kartu launcher dipertahankan di dalam laci (menyimpang dari bacaan harfiah §2.7).** Rencana menggambarkan laci berisi folder bertab + dokumen; kartu launcher tetap ada di bawah folder sebagai entri lengkap (deskripsi + lencana kapabilitas). Alasan: `PdfVaultAndStudioTest.pdfVaultScreenFiltersCategoriesAndNavigatesToStudio` menegaskan `pdf_tool_card_PDF-14` tampil setelah filter SECURITY_PRIVACY — menghapus kartu akan memerahkan test yang sudah ada. Folder tab adalah jalan pintas tambahan dengan routing yang sama, bukan pengganti.
- **`PdfCategorySection` mendapat 2 param opsional (`showHeader`, `expandedOverride`)** agar bisa dipakai di dalam laci tanpa header ganda (header laci yang jadi header); semua call site lama (jembatan konverter) tidak berubah karena nilai default-nya sama dengan perilaku lama.
- **Dial kombinasi dekoratif statis, bukan kontrol palsu.** `VaultDial` (Canvas 56 dp: lingkaran kuningan + 12 takik + jarum tetap 40°) tidak punya interaksi/animasi dan disembunyikan dari TalkBack (`clearAndSetSemantics`) — sesuai rencana §2.7 ("statis, BUKAN kontrol fungsional palsu").
- **Tombol CTA hero tetap `GroupPdf`.** Aksen kuningan dipakai untuk border/lencana/ikon kartu (bahasa brankas); CTA primer mempertahankan warna grup — preseden Fase 6 (tombol Jalankan tetap hijau `GroupConverter`). Teks putih di atas kuningan `#B7791F` hanya ~3,65:1 (gagal AA) sehingga kuningan tidak dipakai sebagai latar tombol.
- **Baris dokumen tidak bisa diklik (keputusan sadar).** Daftar dokumen adalah arsip status (nama + stempel + ukuran); tidak ada alur buka-berkas baru yang dibuat di fase ini — buka/berbagi berkas hasil tetap lewat Jobs/Riwayat yang sudah punya alur itu. Baris berkas hilang menampilkan `job_file_missing` tanpa tombol mati.
- **Ukuran dokumen: tanpa parse ringkasan.** Rencana §2.7 menyebut ukuran sebelum→sesudah PDF-09 "bila `summary` menyediakannya" — tidak di-parse (tanpa regex atas teks ringkasan); ukuran yang ditampilkan adalah ukuran berkas hasil nyata dari `filesInfoState`.
- **Aksesibilitas:** laci punya `stateDescription` buka/tutup (`vault_drawer_open/closed`); folder ≥ 48 dp (`minimumInteractiveComponentSize`); stempel adalah `Text` biasa (terbaca TalkBack); dial disembunyikan dari TalkBack.

## 7. Verifikasi lokal

- **Strings:** ID 1302, EN 1302, `comm` nama string = nol perbedaan. 8 string `vault_*` di kedua file.
- **@Test:** 649 total (643 + 6), 0 @Ignore — dihitung dari disk.
- **ktlint:** 0 pelanggaran pada 5 file Kotlin yang diubah/ditambah (awalnya ada pelanggaran format — `indent` 43 + `function-signature` 12 + `argument-list-wrapping` 6 + `function-expression-body` 1 + `max-line-length` 1, sebagian besar indentasi blok `if (showHeader)` di `PdfCategorySection` — diperbaiki dengan `ktlint --format`, lalu 0).
- **check-secrets:** `check-secrets: OK (tidak ada pola secret / bypass / host terlarang / cleartext)` — exit 0.
- **Compile lokal: BUILD SUCCESSFUL in 9m 22s, exit 0** (`:app:compileDebugKotlin` + `:app:compileDebugUnitTestKotlin`, log `~/workspace/harimu-local-logs/uiux-f7-compile2.txt`). Catatan: percobaan pertama GAGAL (3m 15s) dengan 1 error kompilasi nyata — `ComponentPreviews.kt:628: unresolved reference 'Alignment'` (import memang belum ada di file itu; asumsi saya dari ringkasan salah — diperbaiki dengan menambah import, ktlint 0 lagi, compile kedua sukses). Daemon Kotlin sempat gagal konek ("Failed connecting to the daemon in 4 retries", fallback tanpa daemon — catatan infrastruktur, sama seperti Fase 6). 19 baris "warning" di log pertama semuanya pra-ada, nol dari file Fase 7.
- **Eksekusi test lokal TIDAK dicoba** (pola baku: Gradle Test Executor timeout di VM ini; verifikasi penuh lewat CI setelah push).

## 8. Yang belum terverifikasi (untuk CI setelah push)

- Total @Test di CI diharapkan **649, FAILURES=0** (643 Fase 6 + 6 baru).
- Perlu dicek di CI: `PdfVaultAndStudioTest.pdfVaultScreenFiltersCategoriesAndNavigatesToStudio` tetap hijau (laci terbuka default + `pdf_tool_card_PDF-14` setelah filter SECURITY_PRIVACY), `PdfVaultTest` (8 test murni) tetap hijau, dan tidak ada regresi pada `PdfVaultAndStudioTest` lainnya (engine PDF tidak disentuh, tetapi `PdfVaultScreen` direstruktur).
- Perhatian: `VaultDocumentSection` memakai `filesInfoState` (produceState + IO) di dalam `LazyRow`? Tidak — di dalam `Column` biasa di layar scroll; pola yang sama dengan kartu antrean Fase 6.

## 9. Catatan untuk koordinator (push)

- **JANGAN push sebelum CI Fase 6 (commit `d6013b9`) hijau.** Fase 7 ini dibangun di atas `d6013b9`.
- Manifest push (vs `d6013b9`, harap diverifikasi ulang dengan `compare_remote_13.py` sebelum push): 10 file — 2 file baru (`VaultDrawerComponents.kt`, `VaultStampMappingTest.kt`), 3 file Kotlin diubah (`PdfVaultScreen.kt`, `PdfVaultLauncherCard.kt`, `ComponentPreviews.kt`), 2 file strings, `docs/DESIGN-SYSTEM.md`, `docs/DECISIONS.md`, dan laporan ini (`docs/uiux-redesign/07-PDF.md`).
- **Perhatian:** working tree berisi BANYAK file dari fase-fase Big Task yang belum ter-commit secara lokal (HEAD lokal masih `6092ac6`) — push HANYA 10 file di atas lewat manifest NUL, jangan seluruh delta. Khususnya: `PdfVaultScreen.kt`, `PdfVaultLauncherCard.kt`, dan `ComponentPreviews.kt` adalah file bersama — pastikan diff vs remote `d6013b9` hanya berisi perubahan Fase 7 (laci + folder + dokumen + preview vault), bukan sisa fase lain.
- Setelah push: spawn monitor CI (harapkan TOTAL=649 FAILURES=0), lalu delegasikan **Fase 8 — NUSANTARA Peta Nusantara** (rencana §3.8; **gerbang peta di awal fase**: prototipe + `NusantaraMapProjectionTest` DULU — RED-GREEN — sebelum menulis UI peta; bila gerbang gagal, fallback hub + kartu kota + daftar gempa tanpa peta).

## 10. Rekomendasi fase berikutnya (Fase 8 — NUSANTARA Peta Nusantara)

- Baca rencana §3.8 + laporan Fase 1–7 sebelum mulai; pola yang sama: audit dulu, restyle tanpa mengubah perilaku, test murni untuk logika baru, tanpa Compose UI test.
- Perhatian khusus: **gerbang peta wajib di awal** (aset garis pantai + proyeksi lat/lon + parsing koordinat BMKG "lat,lon" pada data nyata); tanpa dependensi peta baru; pin gempa hanya bila koordinat ter-parse (yang gagal terdaftar di bawah peta, bukan hilang diam-diam); hitung mundur sholat harus benar (test).
