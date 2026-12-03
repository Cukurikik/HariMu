# Fase 3 — JOBS Ruang Job (UI/UX Redesign)

**Tanggal:** 2026-12-03 · **Status:** SELESAI di disk, menunggu push koordinator + verifikasi CI
**Rencana:** `docs/uiux-redesign/00-IMPLEMENTATION-PLAN.md` §2.3 / §3.3 · **Riset:** `~/workspace/research_notes/harimu-uiux-directions-v8/report.md` (bagian JOBS — Ruang Job)
**Cakupan:** restyle layar pusat pekerjaan (`HistoryScreen` / Job Center) menjadi **Ruang Job** — latar lebih gelap, ringkasan status, chip filter status, daftar job padat dengan progress bar + %/ETA mono + aksi Batal/Ulangi/Buka, riwayat per tanggal.

Patokan pemilik (koreksi 2026-12-03 ~03:42 WIB): **UI/UX Jobs BERBEDA dengan dashboard.** Karena itu Ruang Job TIDAK berisi KPI, sapaan, atau Akses Cepat — itu wilayah Home (Fase 2). Route/tab tidak berubah (`HistoryRoute`, tab `HISTORY`).

## 1. Ringkasan hasil

| Butir | Nilai |
|---|---|
| File diubah | 8 |
| File baru | 2 (`JobRowComponents.kt`, `JobCenterLogicTest.kt`) |
| Test baru | 9 (murni, tanpa Robolectric) |
| Total @Test | 613 → **622** |
| String ID / EN | 1260 → **1267 / 1267** (paritas 0 ID-only / 0 EN-only) |
| ktlint (7 file diubah) | **0 pelanggaran** |
| `:app:compileDebugKotlin` | **BUILD SUCCESSFUL** (11 mnt 11 dtk) |
| `:app:compileDebugUnitTestKotlin` | **BUILD SUCCESSFUL** (6 mnt 58 dtk) |
| `scripts/check-secrets.sh` | **OK** |
| Eksekusi 9 test baru lokal | **BELUM terverifikasi** — 2× gagal infra (Gradle Test Executor timeout, 0 test jalan; lihat §7) → **wajib CI** |

## 2. File yang diubah / dibuat

### 2.1 Baru

| File | Baris | Isi |
|---|---|---|
| `app/src/main/java/com/harimu/app/core/design/jobs/JobRowComponents.kt` | 764 | Seluruh komponen + logika murni Ruang Job: `JobCenterFilter` (dipindah dari `HistoryScreen`), `toJobDisplayStatus`, `JobStatusCounts` + `computeJobStatusSummary`, `filterJobsByDisplayStatus`, `estimateRemainingMillis` + `formatJobEta`, `groupHistoryByDate` + `HistoryDateGroup`, `jobsScreenBackground`/`jobsRowBackground`, composable `JobStatusSummary`, `JobFilterChips`, `JobRow` |
| `app/src/test/java/com/harimu/app/JobCenterLogicTest.kt` | 196 | 9 test logika murni (lihat §5) |

### 2.2 Diubah

| File | Perubahan |
|---|---|
| `app/src/main/java/com/harimu/app/core/design/Tokens.kt` | +1 primitif: `JobsRowDark = Color(0xFF131824)` (baris job gelap, riset v8; baris terang memakai `AlabasterBg` yang sudah ada) |
| `app/src/main/java/com/harimu/app/core/design/jobs/JobCenterComponents.kt` | 628 → 263 baris: **`JobExecutionCard` (337 baris) dihapus** + 27 import tak terpakai dibersihkan. `JobStatusBadgeRow` dipertahankan (juga dipakai `JobResultDetailSheet.kt`); `UploadTaskStatusRow` tetap di sini dan dipakai `HistoryScreen` |
| `app/src/main/java/com/harimu/app/feature/history/HistoryScreen.kt` | 938 → 944 baris: enum `JobCenterFilter` dihapus (pindah ke `core/design/jobs/`); daftar turunan diganti `filteredRunning/Queued/Succeeded/FailedJobs` + `summary`; seksi baru Berjalan / Menunggu / Gagal / Selesai; riwayat dikelompokkan per tanggal; seksi "job terbaru" lama dihapus; helper `HistoryListEntry` / `buildHistoryEntries` / `historyDateLabel` / `JobRowItem`; blok UPLOADS, detail sheet, SAF save, `HistoryItemCard`, `matchesQuery` tidak berubah |
| `app/src/main/java/com/harimu/app/core/design/ComponentPreviews.kt` | +`PreviewJobRoom` (gelap + `fontScale = 1.4f`): ringkasan + chip + 2 `JobRow` contoh (Berjalan 62% dengan ETA, Gagal dengan error) |
| `app/src/main/res/values/strings.xml` | +17 string baru, −10 string yatim (lihat §4) |
| `app/src/main/res/values-en/strings.xml` | sama, paritas terjaga |
| `app/src/test/java/com/harimu/app/JobCenterAndMigrationTest.kt` | `job_filter_attention` → `job_filter_failed` (2 kemunculan + komentar); perilaku filter identik |
| `docs/DESIGN-SYSTEM.md` | §7.4 baru (hierarki Ruang Job) + §8.4 baru (komponen Ruang Job) |
| `docs/DECISIONS.md` | Butir 40 (7 keputusan Fase 3) |

### 2.3 TIDAK diubah (sengaja)

- `ToolRegistry` / `ToolContract` / ID tool / grup — redesign murni presentasi.
- `JobManager`, `JobDao`, `UploadQueue`, `WorkManager` — tidak ada mekanisme baru (lihat keputusan "tanpa tombol bulk" §6).
- `MainActivity.kt` — route/tab tidak berubah; `HistoryScreen(container, onOpenTool)` tetap dipanggil dengan filter awal ALL.
- `JobResultDetailSheet.kt` — memakai `JobStatusBadgeRow` yang dipertahankan.

## 3. Sumber data tiap status / progress (semua nyata, tanpa simulasi)

| Yang ditampilkan | Sumber data | Cara baca |
|---|---|---|
| Ringkasan 4 angka (Berjalan / Menunggu / Selesai / Gagal) | `JobDao` → `jobs: List<JobEntity>` (sudah di-`collect` `HistoryScreen`) | `computeJobStatusSummary(jobs)` — agregasi di UI, tanpa query baru |
| Jumlah tiap chip filter | Sama + `UploadQueue`/`CloudUploader` untuk chip Unggahan (`uploadCount`) | `JobFilterChips(summary, uploadCount)` |
| Status tiap baris job | `JobEntity.status` (`ToolJobWorker.STATUS_*`) | `toJobDisplayStatus(status)` → `RUNNING` / `QUEUED` / `SUCCEEDED` / `FAILED` (lihat §6) |
| Progress bar + `%` | `JobEntity.progressPercent` + `progressMessage` | `JobRow`: `LinearProgressIndicator(progress = { percent / 100f })` — progress dibaca lewat lambda (fase Draw, DESIGN-SYSTEM.md §9.2) agar bar bergerak tanpa rekomposisi seluruh layar |
| ETA ("sisa ±1m 1d") | `JobEntity.startedAt` + `progressPercent`, referensi `job.updatedAt` | `estimateRemainingMillis(job, job.updatedAt)` = `elapsed * (100 - pct) / pct`; hanya `RUNNING` + persen 1..99 + `startedAt > 0`. Bila `null` → **tidak ada ETA yang ditampilkan** (bukan angka palsu) |
| Pesan tahapan (Menunggu / Menyiapkan) | `JobEntity.progressMessage` | Bar indeterminate + pesan; tanpa persen |
| Error job gagal | `JobEntity.errorMessage` | 1 baris, `maxLines = 1` + Ellipsis; tombol Ulangi hanya bila `isRetryable` (dan `canRetry` dari `JobManager`) |
| Peringatan output hilang | `filesInfoState(outputs, refreshKey = job.updatedAt)` (cek berkas di disk, IO) | Sama seperti kartu lama; sampai `loaded`, jangan simpulkan hilang |
| Riwayat per tanggal | `HistoryDao` → `history: List<HistoryEntity>` | `groupHistoryByDate(items, ZoneId.systemDefault())` — kelompok per tanggal kalender zona perangkat, terbaru dulu |
| Status unggahan cloud | `UploadQueue` / `CloudUploader` (blok UPLOADS) | Tidak berubah dari kode lama |

## 4. String (batch 3)

**+17 string baru** (ID + EN, paritas terverifikasi 1267/1267, 0 ID-only / 0 EN-only):

- `job_filter_running/queued/completed/failed` — "Berjalan (%1$d)" dst. (chip + jumlah)
- `job_summary_running/queued/succeeded/failed` — "Berjalan" / "Menunggu" / "Selesai" / "Gagal" (ubin ringkasan)
- `job_eta_remaining` — "sisa ±%1$s" / "about %1$s left"
- `job_history_today` / `job_history_yesterday` — "Hari ini" / "Kemarin"
- `job_empty_queued/completed/failed` — judul + deskripsi (6 string, state kosong per filter)

**−10 string yatim dihapus** (grep membuktikan 0 referensi di `app/src/main` + `app/src/test` sebelum dihapus; preseden Fase 2):
`job_filter_active`, `job_filter_attention`, `job_filter_history`, `job_overview_active`, `job_overview_attention`, `job_overview_completed`, `job_overview_uploads`, `job_section_active_now`, `job_section_needs_attention`, `job_section_recent_jobs`.

## 5. Test

### 5.1 Baru — `JobCenterLogicTest.kt` (9 test, murni, tanpa Robolectric)

| Test | Yang dibuktikan |
|---|---|
| `toJobDisplayStatusMapsAllSevenWorkerStatuses` | 7 status worker → 4 status tampilan; `CANCELLED` + status tak dikenal → `FAILED` |
| `computeJobStatusSummaryCountsEachDisplayStatus` | Hitungan ringkasan (2 berjalan incl. PREPARING, 1 menunggu, 1 selesai, 3 gagal incl. INTERRUPTED+CANCELLED); daftar kosong → total 0 |
| `filterJobsByDisplayStatusKeepsOnlyMatchingGroup` | Filter tiap status + `null` = semua |
| `displayStatusAndFilterRoundTrip` | `JobDisplayStatus` ⇄ `JobCenterFilter` bolak-balik; `ALL`/`UPLOADS` → `null` |
| `estimateRemainingMillisDerivesFromElapsedAndPercent` | 50% setelah 60 dtk → sisa 60 dtk; 25% setelah 30 dtk → 90 dtk; 90% setelah 90 dtk → 10 dtk |
| `estimateRemainingMillisReturnsNullWhenNotComputable` | QUEUED/PREPARING, persen 0, persen 100, `startedAt` 0, belum ada waktu berjalan → `null` |
| `formatJobEtaFormatsDurations` | "41 dtk" / "41s", "2m 5d" / "2m 5s", "1j 3m" / "1h 3m" |
| `groupHistoryByDateGroupsNewestFirst` | 4 item lintas 2 hari → 2 kelompok terbaru dulu, dalam kelompok terbaru dulu |
| `groupHistoryByDateRespectsZoneBoundaries` | 2026-12-02 17:30 UTC = 3 Des WIB vs 2 Des UTC — tanggal mengikuti zona perangkat |

### 5.2 Diperbarui — `JobCenterAndMigrationTest.kt`

`historyScreenShowsJobCenterFiltersMissingFileAndOpensDetailSheet`: `job_filter_attention` → `job_filter_failed` (2 kemunculan). Perilaku yang diuji identik — filter Gagal kini mencakup FAILED+INTERRUPTED+CANCELLED (dulu ATTENTION), dan test ini memakai job `ui-failed-1` (FAILED) sehingga lolos dengan cara yang sama. `testTag` lain yang diuji (`job_overview_card`, `job_card_ui-active-1`, `cancel_job_*`, `retry_job_*`, `job_detail_sheet`) dipertahankan tanpa perubahan.

## 6. Keputusan teknis (dicatat juga di `docs/DECISIONS.md` butir 40)

1. **`CANCELLED` → kelompok Gagal, label kartu tetap jujur.** Rencana §2.3 hanya mengenal 4 status tampilan. `CANCELLED` masuk bucket Gagal (dulu bagian ATTENTION via `ToolJobWorker.isAttentionStatus`); kartu tetap menampilkan label worker "Dibatalkan" lewat `JobStatusBadgeRow`. Status tak dikenal juga → Gagal agar tidak ada job yang hilang diam-diam.
2. **ETA diturunkan dari data job, bukan jam dinding di komposisi.** `estimateRemainingMillis(job, referenceMillis)`; `JobRow` memanggilnya dengan `referenceMillis = job.updatedAt` (deterministik dari data job). Bila `null`, baris meta tidak menampilkan ETA sama sekali.
3. **Tanpa tombol bulk.** "Jeda Semua" / "Ulangi yang Gagal" (riset v8) tidak diimplementasikan — `JobManager` hanya punya `cancelJob`/`retryJob`/`deleteJob`/`clearFinishedJobs` per job; menambah mekanisme bulk keluar dari cakupan Fase 3 (rencana §4.3).
4. **Aksi tetap teks+ikon `≥ 48.dp`, bukan ikon-saja** (riset v8) — demi kejelasan + aksesibilitas; `testTag` lama dipertahankan.
5. **Seksi "job terbaru" lama dihapus.** Job selesai tercakup filter Selesai + Gagal dan riwayat per tanggal; `filteredFinishedJobs.take(20)` di bawah HISTORY tidak dipertahankan.
6. **`JobExecutionCard` (628 baris) dihapus; `JobRow` menggantikannya.** Kartu lama hanya dipakai `HistoryScreen` (3 call site); `JobStatusBadgeRow` dipertahankan.
7. **Retry kini selalu memberi toast hasil.** Kode lama hanya memberi toast di seksi Attention, diam di seksi job terbaru — sekarang konsisten di `JobRowItem`.
8. **`JobCenterFilter` pindah ke `core/design/jobs/`** (layering SKILL.md §4: `feature` bergantung ke `core`, bukan sebaliknya). Nama filter lama yang tersimpan di `rememberSaveable` jatuh ke filter awal lewat fallback yang sudah ada (`?: initialFilter`).
9. **Nama ganda dirapikan:** data class ringkasan diganti nama `JobStatusSummary` → `JobStatusCounts` (composable tetap `JobStatusSummary`) agar tidak membingungkan.
10. **Insiden ktlint — `/*` di dalam KDoc membuka komentar bersarang.** KDoc `JobRowComponents.kt` sempat berisi `` `feature/*` ``; Kotlin memperlakukan `/*` di dalam komentar blok sebagai pembuka komentar bersarang sehingga file dianggap "unclosed comment". Diperbaiki dengan menulis "paket `feature`" (tanpa `/*`). Pelajaran: jangan tulis `/*` di dalam komentar/KDoc Kotlin.

## 7. Verifikasi lokal

| Pemeriksaan | Hasil | Bukti |
|---|---|---|
| ktlint (7 file) | **0 pelanggaran** | `java -jar ktlint-cli.jar` — awalnya 5 pelanggaran (unclosed comment, blank line, unused import, expression-body, signature) + 11 indentasi; diperbaiki, 2 di antaranya via `--format` |
| `:app:compileDebugKotlin` | **BUILD SUCCESSFUL in 11m 11s** | `~/workspace/harimu-local-logs/fase3-compile-main.txt` — 0 baris `error:`; daemon Kotlin sempat mati (RAM) lalu lanjut fallback in-process |
| `:app:compileDebugUnitTestKotlin` | **BUILD SUCCESSFUL in 6m 58s** | `~/workspace/harimu-local-logs/fase3-compile-test2.txt` — percobaan pertama gagal BUKAN karena kode: daemon sebelumnya masih memegang lock `gradle-home/caches/journal-1` (`Timeout waiting to lock journal cache`); diatasi `gradle --stop` lalu ulang |
| `scripts/check-secrets.sh` | **OK** | `check-secrets: OK (tidak ada pola secret / bypass / host terlarang / cleartext)` |
| `:app:testDebugUnitTest --tests JobCenterLogicTest` | **BELUM terverifikasi — 2× gagal infra** | Log `fase3-test-logic.txt` (3 mnt 2 dtk) + `fase3-test-logic2.txt` (18 mnt 44 dtk): `Unable to connect to the child process 'Gradle Test Executor 1' … timeout after 120.0 seconds … build machine is extremely loaded`. **0 test jalan** (tidak ada XML `JobCenterLogicTest` di `app/build/test-results/`). Sama seperti kegagalan eksekusi test Fase 2 — bukan kegagalan test. Percobaan ke-2 memakai heap daemon lebih ramping (`-Xmx1g`) tetap gagal di titik yang sama. Tidak dicoba ke-3 kalinya; verifikasi eksekusi diserahkan ke CI |
| Paritas string | **1267 / 1267** | Diff set nama ID vs EN: 0 ID-only / 0 EN-only |
| Referensi yatim | **0** | `JobExecutionCard` hanya tersisa di KDoc; nilai filter lama `ACTIVE/ATTENTION/HISTORY` 0 referensi; `JobCenterOverviewRow`/`OverviewStatTile` 0 referensi; 10 string yatim 0 referensi sebelum dihapus |

## 8. Yang belum terverifikasi (untuk CI setelah push)

1. **Eksekusi 9 test baru `JobCenterLogicTest`** — ekspektasi 9/9 lolos (logika murni; kompilasi test sudah hijau).
2. **Eksekusi `JobCenterAndMigrationTest` (UI, Robolectric)** — ekspektasi lolos dengan `job_filter_failed`; perhatikan test ini juga disentuh perbaikan Fase 2 (`bdac412`, helper gulir) — gabungan kedua perubahan harus hijau bersama.
3. **Full suite — ekspektasi TOTAL=622, FAILURES=0** (613 + 9 baru; tidak ada test yang dilemahkan/dihapus — hanya 2 referensi tag yang diganti namanya).
4. **ktlint + lint CI** — ktlint lokal 0 pada file yang diubah; lint penuh belum dijalankan lokal (RAM).

## 9. Catatan untuk koordinator (push)

- **Basis push: `bdac412`** (perbaikan CI Fase 2, ~06:13 WIB), bukan `76ddedc`. Perbaikan itu menyentuh 3 file (`DashboardComponents.kt`, `HariMuUiAndNavigationTest.kt`, `HomeCatalogDiscoveryTest.kt`) — **tidak ada yang bersinggungan dengan file Fase 3**. Diverifikasi dari disk: ketiga file lokal **identik** dengan remote `bdac412` (diff kosong via raw.githubusercontent.com), dan `JobCenterAndMigrationTest.kt` lokal = remote `bdac412` + tepat 3 baris perubahan Fase 3 (komentar + 2 tag). **Tidak ada risiko revert.**
- Manifest: bandingkan tree remote `bdac412` vs lokal (pola `compare_remote_13.py` / `compare_uiux_fN.py`); ekspektasi **tepat 12 file** (9 kode/string/test + `DESIGN-SYSTEM.md` + `DECISIONS.md` + laporan ini `03-JOBS.md`).
- **JANGAN push file log lokal** (`~/workspace/harimu-local-logs/` bukan bagian repo).
- Setelah push: pantau CI seperti Fase 1/2 (Unit Tests + android-ci); total yang diharapkan **622**.

## 10. Rekomendasi fase berikutnya (Fase 4 — VIDEO CapCut)

- Fondasi Fase 3 (token status job + `JobStatusChip` + `JobRow` + `JobDisplayStatus`) sudah siap dipakai ulang bila Fase 4 butuh menampilkan progres job video.
- Perhatian: `VideoEditorScreen` + hub video memakai pola eksekusi B (workbench) — restyle CapCut (preview besar, toolbar bawah, timeline) menyentuh layar yang lebih berat daripada `HistoryScreen`; siapkan waktu kompilasi lokal yang sama panjangnya (±11 menit main) dan jangan andalkan eksekusi test lokal (RAM).
- Risiko yang masih terbuka dari rencana: Peta Nusantara (Fase 8) tanpa library peta — gerbang prototipe tetap berlaku.
