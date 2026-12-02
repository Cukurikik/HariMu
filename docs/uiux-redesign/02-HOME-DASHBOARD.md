# Fase 2 — HOME Dashboard (Pusat Kendali)

- **Tanggal:** 2026-12-03
- **Status:** selesai di lokal, menunggu push + CI (koordinator)
- **Patokan pemilik:** HOME itu DASHBOARD (v8 "Pusat Kendali")
- **Rencana:** `00-IMPLEMENTATION-PLAN.md` §3.2 (Fase 2); **fondasi:** `01-FOUNDATION.md`

## Ringkasan

`HomeScreen` direstruktur dari launcher (pencarian + favorit `LazyRow` +
"Terakhir Dipakai" + kartu grup) menjadi dashboard sungguhan:

> sapaan + tanggal → pencarian → strip status sistem → chip job berjalan →
> grid KPI → Akses Cepat → Aktivitas Terbaru → Baru → onboarding gateway →
> kartu grup

Job yang berjalan **hanya** muncul sebagai satu chip status yang menaut ke
Jobs (`HistoryRoute`) — progress per job **tidak** ditampilkan di Home
(wilayah Fase 3 / Ruang Job). Semua angka KPI berasal dari sumber data nyata
(`HomeViewModel`); tidak ada angka simulasi.

## File yang dibuat

| File | Isi |
|---|---|
| `app/src/main/java/com/harimu/app/feature/home/HomeViewModel.kt` | `HomeViewModel` + `computeDashboardKpis` (agregasi murni, unit test murni) + `HomeDashboardUiState` + `AiQuotaUi` + `RecentActivityItem` |
| `app/src/main/java/com/harimu/app/core/design/home/DashboardComponents.kt` | `DashboardKpiGrid`, `RunningJobsChip`, `QuickAccessGrid`, `FavoriteToolCard` (dipindah dari `HomeScreen`), `RecentActivityList`, `dashboardEntranceModifier` (fade + naik 12 dp, 220 ms, jeda 40 ms/indeks) |
| `app/src/test/java/com/harimu/app/HomeDashboardViewModelTest.kt` | 5 test baru (lihat § Verifikasi lokal) |
| `docs/uiux-redesign/02-HOME-DASHBOARD.md` | Laporan ini |

## File yang diubah

| File | Perubahan |
|---|---|
| `app/src/main/java/com/harimu/app/feature/home/HomeScreen.kt` | Ditulis ulang jadi dashboard; header kini sapaan + tanggal; `HomeFavoritesSection`/`HomeRecentToolsSection`/`HomeJobCenterBanner`/`HomeInlineStatusRow` dihapus (diganti komponen `DashboardComponents`); pencarian, `HomeNewToolsSection`, `GroupGridCard` dipertahankan |
| `app/src/main/java/com/harimu/app/MainActivity.kt` | `HomeViewModel` dibuat via `viewModel(factory = HomeViewModel.Factory(...))`; `historyItems`/`historyLoaded` dihapus (riwayat kini dibaca VM langsung dari DAO); `themeMode` + callback `onOpenHistoryItem`/`onShareHistoryItem` (buka/berbagi berkas keluaran, fallback buka tool bila berkas hilang) |
| `app/src/main/res/values/strings.xml` + `values-en/strings.xml` | +26 `dashboard_*`, −7 yatim (`home_job_banner_active/attention/title`, `home_discover_title/subtitle`, `recently_used_title/empty`); `home_job_banner_cta` dipakai ulang oleh chip. Paritas ID/EN: **1260/1260** |
| `app/src/test/java/com/harimu/app/HomeCatalogDiscoveryTest.kt` | `home_recent_section` → `home_activity_section` |
| `app/src/test/java/com/harimu/app/HariMuUiAndNavigationTest.kt` | Panggilan `HomeScreen` memakai signature baru (VM + `themeMode`) |
| `app/src/test/java/com/harimu/app/JobCenterAndMigrationTest.kt` | Test banner → chip (`home_running_jobs_chip`, nama test diubah) + signature baru |
| `docs/DESIGN-SYSTEM.md` §7.2 | Hierarki Home diperbarui ke 10 seksi dashboard |
| `docs/DECISIONS.md` | Butir 39 (keputusan Fase 2) |

**Tidak berubah:** `ToolRegistry`, `ToolContract`, ID tool/grup, perilaku
`run()` tool mana pun — redesign ini murni presentasi.

## Sumber data tiap KPI

| KPI | Sumber | Keterangan |
|---|---|---|
| Tool Dipakai Minggu Ini | `HistoryDao.observeAll()` → `computeDashboardKpis` | Tool berbeda dalam 7 hari kalender terakhir (termasuk hari ini, zona perangkat); delta = selisih vs 7 hari sebelumnya; sparkline = tool berbeda per hari (6 hari lalu → hari ini) |
| Job Selesai | `JobDao.observeAll()` → `computeDashboardKpis` | Job berstatus `SUCCEEDED` (total + "+N minggu ini"); sparkline = job selesai per hari; gagal/berjalan tidak dihitung |
| Penyimpanan | `FileStorageManager.tempCacheSizeBytes()` + `availableDiskSpaceBytes()` | Nilai = cache sementara; delta = ruang kosong tersisa |
| Kuota AI | `AiClient.quota()` via `quotaLoader` (disuntikkan ke VM) | Nilai = `used/limit` dalam persen; satu panggilan yang berhasil membuktikan gateway LIVE; gagal = "Tidak terjangkau"; URL kosong = "Gateway belum diatur" — tidak pernah angka palsu |
| Strip status sistem | `HomeViewModel.state` | Gateway (LIVE / Belum diatur / Tidak terjangkau) + Penyimpanan (cache) + Tema (`ThemeMode.labelRes`) |
| Aktivitas Terbaru | `HistoryDao.observeAll()` (5 pertama) | `hasOutputFile` dicek di VM (`File.exists()`, dispatcher IO) — **bukan** di komposisi; aksi Buka/Bagikan via `openFile`/`shareFile` yang sudah ada |
| Chip job berjalan | `JobManager.observeAllJobs()` (sudah ada di `MainActivity`) | `activeJobCount`/`attentionJobCount` → satu chip; klik → tab Jobs |

**Refresh:** VM memuat gateway + penyimpanan saat `init`; `HomeScreen`
memanggil `vm.refresh()` tiap kali muncul kembali, di-throttle 30 detik
(`REFRESH_THROTTLE_MILLIS`) agar navigasi bolak-balik tidak menghantam
gateway. `updateGatewayUrl()` memuat ulang bila URL berubah di Pengaturan.

## Keputusan yang dicatat (DECISIONS.md butir 39)

1. **Baca status gateway — opsi (b) rencana §2.2.1: load-on-resume via
   `AiClient.quota()`.** Opsi (a) (Flow `observeById` baru di
   `ProviderHealthDao`) ditolak: menambah API DAO + risiko stale health row
   tanpa manfaat — `quota()` sudah cukup sebagai probe liveness.
2. **Akses Cepat — 2 kolom di HP, 4 kolom di tablet** (menyimpang dari
   "grid 4×2" riset v8). 4 kolom di HP (tile ±76 dp) tidak muat ikon 44 dp +
   judul + toggle favorit ≥ 48 dp; 2 kolom memakai kembali kartu favorit lama
   tanpa perubahan perilaku/testTag. "4×2" tetap terpenuhi di tablet
   (lebar ≥ 840 dp).
3. **"Minggu ini" = 7 hari kalender terakhir termasuk hari ini**; delta job
   diganti "+N minggu ini" (total job selesai tidak punya pembanding minggu
   lalu yang bermakna di UI).

## Verifikasi lokal

- **String parity:** 1260 ID / 1260 EN (dihitung dari disk).
- **Test baru** (`HomeDashboardViewModelTest`, 5 test):
  1. `computeDashboardKpisCountsDistinctToolsAndSucceededJobs` — agregasi murni (nilai, delta, sparkline 7 hari, minggu ini/lalu).
  2. `viewModelLoadsKpisAndRecentActivityFromDaos` — VM dari DAO palsu (KPI + 5 aktivitas + `hasOutputFile` + kuota LIVE + penyimpanan dari disk nyata).
  3. `viewModelShowsNotConfiguredWhenGatewayUrlBlank` — URL kosong → `NotConfigured`.
  4. `viewModelShowsUnreachableWhenQuotaFails` — `quota()` melempar → `Unreachable`.
  5. `refreshIsThrottledWithinThirtySeconds` — refresh < 30 detik tidak memuat ulang; ≥ 31 detik memuat ulang.
- **Total @Test:** 608 → **613** (dihitung dari disk).
- **ktlint:** 0 pelanggaran pada 8 file yang diubah/dibuat (dijalankan lokal; `--format` memperbaiki 30 pelanggaran awal: urutan import + format signature).
- **Kompilasi lokal:** `:app:compileDebugKotlin` **BUILD SUCCESSFUL** (13 mnt 12 dtk, log `~/workspace/harimu-local-logs/fase2-compile2.txt`; satu-satunya warning adalah deprecation `Icons.Filled.Help` di `ToolScreen.kt` yang sudah ada sebelumnya, bukan dari Fase 2). Percobaan pertama GAGAL dengan 30+ error `unresolved reference` di `DashboardComponents.kt` (simbol yang diasumsikan ada ternyata tidak: `HariMuSpacing` → `HariMuThemeTokens.spacing`, `HariMuColors.StatusWarning` → `semantic.warningContainer/onWarningContainer`, string `home_favorites_title`/`action_see_all`/`home_favorites_loading` → `favorites_title`/`home_see_all_count`/`home_loading_workspace`, plus import `graphicsLayer` + `VectorConverter` yang hilang) — semuanya diperbaiki lalu kompilasi hijau. Catatan infra: Kotlin compile daemon gagal connect 2× ("Failed connecting to the daemon in 4 retries") — build lanjut via fallback in-process; bukan error kode.
- **Kompilasi test lokal:** `:app:compileDebugUnitTestKotlin` **BUILD SUCCESSFUL**
  (8 mnt 25 dtk, log `~/workspace/harimu-local-logs/fase2-compile-test.txt`;
  satu-satunya warning adalah `Json` redundan di `Phase13RoomMigrationTest.kt`
  yang sudah ada sebelumnya).

## Cara memverifikasi (manual / CI)

1. **CI (jalur utama):** setelah push koordinator, periksa workflow
   unit-tests — `HomeDashboardViewModelTest` (5 test) hijau dan total
   @Test = 613, FAILURES = 0; android-ci hijau (ktlint + lint + instrumented).
2. **Manual di aplikasi:** buka Home — sapaan sesuai jam + tanggal hari ini;
   strip menampilkan "Gateway LIVE" (atau "Belum diatur" bila gateway kosong);
   4 kartu KPI berisi angka nyata (Tool Dipakai = tool berbeda 7 hari terakhir,
   Job Selesai = job SUCCEEDED, Penyimpanan = ukuran cache, Kuota AI = persen
   `used/limit`); Akses Cepat menampilkan favorit (toggle bintang tetap bekerja);
   Aktivitas Terbaru menampilkan 5 riwayat terakhir dengan aksi Buka/Bagikan;
   jalankan satu job lalu kembali ke Home — hanya chip "N job berjalan" yang
   muncul (tanpa progress bar); ketuk chip → tab Jobs.
3. **Regresi:** `HomeCatalogDiscoveryTest` (favorit + pencarian + kembali ke
   Home), `JobCenterAndMigrationTest` (chip hanya bila ada job), dan
   `HariMuUiAndNavigationTest` (kartu grup + navigasi) harus tetap hijau.

## Belum terverifikasi (untuk CI)

- **Eksekusi 5 test baru (`HomeDashboardViewModelTest`) — TIDAK terverifikasi
  lokal (2× gagal karena infrastruktur, bukan karena test).** Kedua percobaan
  `:app:testDebugUnitTest --tests "com.harimu.app.HomeDashboardViewModelTest"`
  gagal sebelum satu test pun berjalan: `Unable to connect to the child
  process 'Gradle Test Executor 1' … timeout after 120.0 seconds … build
  machine is extremely loaded` (log `fase2-test-vm.txt` + `fase2-test-vm2.txt`;
  tidak ada XML hasil). Ini pola yang sama dengan kegagalan lokal Fase 12/13
  (RAM VM ~7,9 GB tidak cukup untuk daemon Gradle + test executor Robolectric
  sekaligus). **CI harus menjalankan 5 test ini dan mencatat hasilnya.**
- Seluruh suite unit (613 test) + instrumented — hanya lewat CI.
- Tampilan visual (angka KPI, animasi count-up/entrance, layout 2 vs 4 kolom)
  — hanya verifikasi manual di perangkat/emulator.
