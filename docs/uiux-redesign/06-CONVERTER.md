# Fase 6 — CONVERTER+CORE Pipeline Factory (UI/UX Redesign)

> Arah v4 #04 yang di-keep pemilik 2026-12-03: bak input → mesin di ban berjalan → bak output, antrean batch (ref. Zapier / IFTTT / Shortcuts). Target: 52 tools Converter+Core. Rencana: `docs/uiux-redesign/00-IMPLEMENTATION-PLAN.md` §2.6/§3.6; desain sistem: `docs/DESIGN-SYSTEM.md` §8.7; keputusan: `docs/DECISIONS.md` butir 43.

## 1. Ringkasan hasil

- **Layar konverter disusun ulang menjadi 3 stasiun bernomor vertikal** di `ConverterWorkbenchPane`: **01 Input** (kartu sumber yang sudah ada + baris chip format "MP4 → MP3") → panah bawah → **02 Mesin** (matriks target + banner batas + parameter + banner batch + validasi + tombol Jalankan yang sudah ada + ban berjalan) → panah bawah → **03 Output** (berkas selesai terbaru + aksi lanjutan).
- **Ban berjalan HANYA dari progres nyata** — posisi kotak = fungsi murni `progressPercent` job aktif (`PipelineMath.activeJob`: RUNNING > PREPARING > QUEUED); idle / QUEUED / PREPARING → kotak parkir di ujung awal (fraksi 0). **Tanpa animasi, tanpa angka simulasi.**
- **Aksi baru "Konversi Lagi"** di stasiun Output: berkas hasil ditambahkan sebagai input baru lewat `vm.addFiles` + `contentUriForFile` + Toast konfirmasi (tanpa auto-scroll ke Input).
- **Aksen Pipeline Factory di kartu antrean:** border + progress job RUNNING/PREPARING kini `PipelineSteelBlue` (sebelumnya `GroupConverter`); progres tetap `progressPercent` nyata dari `JobManager`.
- **@Test: 637 → 643** (6 test murni baru, 0 @Ignore). **Strings: 1282 → 1294** ID/EN, parity penuh (terverifikasi dari disk, nol perbedaan nama).
- **ktlint 0** pada 5 file Kotlin yang diubah/ditambah. **check-secrets OK.** Compile lokal `:app:compileDebugKotlin` + `:app:compileDebugUnitTestKotlin`: **BUILD SUCCESSFUL in 14m 16s** (lihat §7).
- **Tidak ada perubahan ToolRegistry/ToolContract, tidak ada dependensi baru, tidak ada test lama yang dilemahkan/dihapus.** File Fase 5 tidak disentuh.

## 2. File yang diubah / dibuat

| File | Perubahan |
|---|---|
| `app/src/main/java/com/harimu/app/core/design/converter/PipelineStationComponents.kt` | **BARU** (551 baris). `PipelineMath` (objek murni) + `StationCard` + `ConveyorProgress` + `FormatChip` + `PipelineArrowDown` + `PipelineInputFormatRow` + `PipelineOutputStation`. |
| `app/src/test/java/com/harimu/app/PipelineStationComponentsTest.kt` | **BARU.** 6 test murni (Robolectric runner, pola Fase 4/5). |
| `app/src/main/java/com/harimu/app/feature/studios/UniversalConverterScreen.kt` | `ConverterWorkbenchPane` ditulis ulang menjadi 3 stasiun (signature baru: `jobs` + 4 callback output); kedua cabang layout (expanded + compact) mengoper `jobs` + callback yang sama; 4 lambda output di-hoist ke `val` agar dipakai ulang pane + antrean; early-return `if (!hasAnyInput) return` diganti cabang idle di stasiun Mesin; import `PipelineMath` dkk. |
| `app/src/main/java/com/harimu/app/core/design/converter/ConverterQueueComponents.kt` | Border + `LinearProgressIndicator` job RUNNING/PREPARING: `GroupConverter` → `PipelineSteelBlue` (2 baris). |
| `app/src/main/java/com/harimu/app/core/design/ComponentPreviews.kt` | `PreviewPipelineFactory` (terang + gelap) + import komponen pipeline + `ToolGroup`. |
| `app/src/main/res/values/strings.xml`, `app/src/main/res/values-en/strings.xml` | String batch 6: 12 butir baru (lihat §4). |
| `docs/DESIGN-SYSTEM.md` | §8.7 baru (Komponen Converter Fase 6). |
| `docs/DECISIONS.md` | Butir 43 baru. |
| `docs/uiux-redesign/06-CONVERTER.md` | Laporan ini. |

`ConverterComponents.kt` sengaja **tidak** diubah (lihat §6). File Fase 5 tidak disentuh (mtime `AudioStudioScreen.kt` / `AnalogTapeComponents.kt` lebih lama dari semua edit Fase 6).

## 3. Kontrak kejujuran — apa yang bergerak dan dari data apa

| Elemen bergerak | Sumber data nyata | Bukti |
|---|---|---|
| Posisi kotak di ban berjalan | `progressPercent` job aktif (RUNNING > PREPARING > QUEUED), dijepit 0..100 | `PipelineMath.activeJob` + `boxFractionForJob`, diuji (§5) |
| Isi sabuk (fill kuning) | Fraksi yang sama dengan kotak | `ConveyorProgress` |
| Teks status conveyor | Status job nyata (`job_status_running(percent)`, `progress_preparing`, `converter_queue_status_queued`, idle) | `ConveyorProgress`, string batch 6 |
| Chip format "MP4 → MP3" | Ekstensi sumber nyata (`DetectedSource.extension`) + `outputExt` target terpilih | `PipelineMath.sourceFormatLabels` / `formatChipLabel`, diuji |
| Stasiun Output (nama/ukuran/aksi) | Job SUCCEEDED terbaru (`updatedAt` max) + `decodeJobOutputs` + `filesInfoState` | `PipelineMath.latestFinishedJob`, `PipelineOutputStation` |
| Progress kartu antrean | `job.progressPercent` dari `JobManager` (tidak berubah) | `ConverterQueueComponents.kt` (hanya warna) |

Yang **tidak** dibuat: animasi kotak bergerak sendiri (posisi fungsi murni persen — kotak "bergerak" hanya bila persen job nyata naik), chip format dengan ujung palsu (baris kosong bila tidak ada sumber; stasiun Output hanya menampilkan chip ekstensi output nyata), auto-scroll setelah "Konversi Lagi" (lihat §6).

## 4. String (batch 6)

12 butir baru di kedua file (paritas **1294/1294**, nol perbedaan nama — terverifikasi dari disk):

| Nama | ID | EN |
|---|---|---|
| `pipeline_conveyor_cd` | Ban berjalan, %1$d persen | Conveyor belt, %1$d percent |
| `pipeline_conveyor_idle` | Ban berjalan berhenti — tidak ada konversi berjalan | Belt stopped — no conversion running |
| `pipeline_convert_again` | Konversi Lagi | Convert Again |
| `pipeline_convert_again_added` | Berkas ditambahkan sebagai masukan baru | File added as a new input |
| `pipeline_machine_idle` | Pilih berkas di stasiun Input untuk menyiapkan mesin | Pick files in the Input station to set up the machine |
| `pipeline_output_empty` | Belum ada berkas selesai | No finished files yet |
| `pipeline_station_input` | Input | Input |
| `pipeline_station_input_sub` | Berkas masuk dan format asal | Incoming files and source format |
| `pipeline_station_machine` | Mesin | Machine |
| `pipeline_station_machine_sub` | Proses konversi di ban berjalan | Conversion running on the belt |
| `pipeline_station_output` | Output | Output |
| `pipeline_station_output_sub` | Berkas selesai dan format tujuan | Finished files and target format |

Dipakai ulang (tanpa string baru): `job_status_running`, `progress_preparing`, `converter_queue_status_queued`, `job_file_missing`, `converter_open_file`, `converter_share_file`, `converter_save_file`. Tanpa penghapusan yatim. Token pipeline (`PipelineSafetyYellow`, `PipelineSteelBlue`, `PipelineLightBg`, `PipelineDarkBg`) sudah ada sejak Fase 1 — tidak ada token baru.

## 5. Test

**Baru: `PipelineStationComponentsTest` — 6 test murni** (`@RunWith(RobolectricTestRunner::class)`, `@Config(sdk = [36], application = Application::class)`, pola Fase 4/5; tanpa Compose UI test — repo nol `createComposeRule`):

1. `activeJobPrefersRunningOverPreparingOverQueued` — RUNNING mengalahkan PREPARING mengalahkan QUEUED; list kosong → null.
2. `activeJobIgnoresFinishedJobs` — hanya SUCCEEDED/FAILED/CANCELLED → null.
3. `latestFinishedJobPicksNewestSucceeded` — SUCCEEDED dengan `updatedAt` terbesar yang menang; FAILED yang lebih baru tidak menggesernya; tanpa SUCCEEDED → null.
4. `conveyorBoxFractionClampsAndFollowsJob` — 0→0f, 50→0,5f, 100→1f, −5→0f, 150→1f; RUNNING 42 → 0,42f; QUEUED/PREPARING/null → 0f; RUNNING 150 → 1f.
5. `formatChipLabelFormatsArrow` — ("mp4","mp3") → "MP4 → MP3"; satu sisi null → sisi lain saja; keduanya null/kosong → ""; spasi di-trim + huruf besar.
6. `sourceFormatLabelsAreDistinctAndUppercase` — png+png+pdf → [("PNG","WEBP"), ("PDF","WEBP")]; target null → target null; sumber kosong → kosong; ekstensi kosong → dilewati.

**Total @Test: 637 → 643** (dihitung dari disk: `grep -rho "@Test"` = 643; **0 @Ignore**). **Test lama yang diperbarui: tidak ada.** Semua `testTag` converter lama dipertahankan di dalam stasiun (`converter_source_card`, `converter_source_mode_text`, `converter_sample_JSON`, `converter_target_matrix`, `converter_target_chip_*`, `converter_run_btn`, `converter_open_tool_screen_btn`, `converter_job_card_*`, `converter_queue_section`); tag baru: `pipeline_station_<01|02|03>`, `pipeline_arrow_down`, `pipeline_machine_idle`, `pipeline_output_<open|share|save|again>`.

## 6. Keputusan teknis (dicatat juga di `docs/DECISIONS.md` butir 43)

- **Stasiun vertikal di kedua layout (menyimpang dari riset v4).** Riset v4 mengusulkan 3 stasiun horizontal; rencana §2.6 hanya mewajibkan vertikal di HP. Kolom kiri layout expanded terlalu sempit untuk 3 stasiun horizontal (kolom kanan sudah ditempati antrean — test expanded `UniversalConverterTest` menegaskan antrean harus tetap di kolom kanan, terlihat di scroll 0), dan alur atas→bawah konsisten di semua ukuran. Panah `PipelineArrowDown` dekoratif (tanpa semantics).
- **Tombol Jalankan tetap hijau `GroupConverter`.** Aksen grup, konsisten dengan chip target/badges; biru baja adalah aksen mesin/stasiun, bukan CTA.
- **`ConverterComponents.kt` tidak diubah.** Bahasa pabrik dibawa komponen stasiun + conveyor + aksen antrean baru; kartu-kartu lama dibingkai `StationCard` (semangat scope minimal yang sama seperti slider Fase 5 yang dipertahankan).
- **"Konversi Lagi" = output file ditambahkan sebagai input baru** lewat `vm.addFiles(listOf(container.storage.contentUriForFile(out.file)))` + Toast `pipeline_convert_again_added`; tanpa auto-scroll ke Input (perubahan state terlihat saat pengguna menggulir ke atas). Menggunakan `FileProvider` URI yang sudah ada — tidak ada jalur berkas baru.
- **FormatChip dengan panah hidup di stasiun Input** (kedua ujung nyata: ekstensi sumber + `outputExt` target terpilih); stasiun Output hanya menampilkan chip ekstensi output nyata — job selesai tidak menyimpan pasangan sumber→target yang andal di record-nya (`JobEntity` tidak punya kolom itu).
- **Kotak ban berjalan parkir di ujung awal (fraksi 0) saat idle/QUEUED/PREPARING** — jujur, tidak bergerak tanpa job berjalan; tanpa animasi, posisi fungsi murni `progressPercent`. Offset kotak dihitung di fase Layout (`BoxWithConstraints` + `Modifier.offset`), status teks + `progressBarRangeInfo` untuk TalkBack.
- **Aksesibilitas:** conveyor punya `contentDescription` ("Ban berjalan, 42 persen"); stasiun memakai `StationCard` dengan lencana nomor + judul; semua tombol aksi ≥ 48 dp (mengikuti pola repo).

## 7. Verifikasi lokal

- **Strings:** ID 1294, EN 1294, `comm` nama string = nol perbedaan. 12 string `pipeline_*` di kedua file.
- **@Test:** 643 total (637 + 6), 0 @Ignore — dihitung dari disk.
- **ktlint:** 0 pelanggaran pada 5 file Kotlin yang diubah/ditambah (awalnya ada pelanggaran format — `argument-list-wrapping` di `UniversalConverterScreen.kt:619` (baris `Icon` yang kini lebih dalam setelah re-indent), `function-signature` di helper `job()` test, `import-ordering` + unused import di `ComponentPreviews.kt` — diperbaiki dengan `ktlint --format`, lalu 0; `Spacer`/`width` yang tidak terpakai dihapus format).
- **check-secrets:** `check-secrets: OK (tidak ada pola secret / bypass / host terlarang / cleartext)` — exit 0.
- **Compile lokal: BUILD SUCCESSFUL.** `:app:compileDebugKotlin` + `:app:compileDebugUnitTestKotlin` — **BUILD SUCCESSFUL in 14m 16s, exit 0** (log: `~/workspace/harimu-local-logs/uiux-f6-compile2.txt`, baris 272). Catatan: percobaan pertama GAGAL (7m 21s) dengan 1 error kompilasi nyata — `ComponentPreviews.kt:569: unresolved reference 'ToolGroup'` (import `ToolGroup` memang belum ada di file itu; asumsi saya dari ringkasan salah — diperbaiki dengan menambah import, ktlint 0 lagi, compile kedua sukses). Daemon Kotlin sempat gagal konek ("Failed connecting to the daemon in 4 retries", fallback "Compile without Kotlin daemon") — catatan infrastruktur, build tetap sukses tanpa daemon. 19 baris "warning" di log, semuanya pra-ada, nol dari file Fase 6.
- **Eksekusi test lokal TIDAK dicoba** (pola baku: Gradle Test Executor timeout di VM ini; verifikasi penuh lewat CI setelah push).

## 8. Yang belum terverifikasi (untuk CI setelah push)

- Total @Test di CI diharapkan **643, FAILURES=0** (637 Fase 5 + 6 baru).
- Tidak ada perubahan perilaku test lama yang diharapkan (semua `testTag` dipertahankan; satu-satunya perubahan perilaku: early-return tanpa masukan kini menjadi cabang idle di stasiun Mesin — `converter_run_btn` tetap tidak tampil tanpa masukan, sama seperti sebelumnya; antrean tetap di kolom kanan layout expanded).
- Perlu dicek di CI: `UniversalConverterTest` (compact + expanded, termasuk `converter_job_cancel_conv-cancel-test` terlihat di scroll 0) dan `ConverterFormatMatrixTest` / `ConverterRegistryTest` tetap hijau. Bila `ConverterWorkbenchPane` baru mengubah urutan komposisi sehingga `scrollUntilTag` pada `converter_run_btn` gagal, itu akan terlihat di log CI.

## 9. Catatan untuk koordinator (push)

- **JANGAN push sebelum CI Fase 5 (commit `3b20c3e`) hijau.** Fase 6 ini dibangun di atas `3b20c3e`.
- Manifest push (vs `3b20c3e`, harap diverifikasi ulang dengan `compare_remote_13.py` sebelum push): 10 file — 2 file baru (`PipelineStationComponents.kt`, `PipelineStationComponentsTest.kt`), 5 file Kotlin diubah (`UniversalConverterScreen.kt`, `ConverterQueueComponents.kt`, `ComponentPreviews.kt`), 2 file strings, `docs/DESIGN-SYSTEM.md`, `docs/DECISIONS.md`, dan laporan ini (`docs/uiux-redesign/06-CONVERTER.md`).
- **Perhatian:** working tree berisi BANYAK file dari fase-fase Big Task yang belum ter-commit secara lokal (HEAD lokal masih `6092ac6`) — push HANYA 10 file di atas lewat manifest NUL, jangan seluruh delta. Khususnya: `UniversalConverterScreen.kt` dan `ComponentPreviews.kt` adalah file bersama — pastikan diff vs remote `3b20c3e` hanya berisi perubahan Fase 6 (3 stasiun + preview pipeline), bukan sisa fase lain.
- Setelah push: spawn monitor CI (harapkan TOTAL=643 FAILURES=0), lalu delegasikan **Fase 7 — PDF Vault Cabinet** (rencana §3.7; ingat: `PdfVaultCategory` punya 5 kategori — 5 laci, bukan 3).

## 10. Rekomendasi fase berikutnya (Fase 7 — PDF Vault Cabinet)

- Baca rencana §3.7 + laporan Fase 1–6 sebelum mulai; pola yang sama: audit dulu, restyle tanpa mengubah perilaku, test murni untuk logika baru, tanpa Compose UI test.
- Perhatian khusus: 21 tools PDF; laci arsip = 5 kategori `PdfVaultCategory` yang sudah ada (jangan diubah jumlahnya); stempel status (Ditandatangani/Terenkripsi/Terkompres) hanya dari metadata nyata berkas — jangan stempel palsu.
