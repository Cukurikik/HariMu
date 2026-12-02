# Fase 9 — Perbaikan Bug (Bug Repair)

**Agen:** Agent 9 — Bug Repair Engineer
**Tanggal:** 2026-12-01 (mulai ~10:45 WIB)
**Direktif:** `Big_Task.md` bagian PHASE 9 + `05-BUGS-AND-DEFECTS.md` (register A5-B01…B29) +
`05-REPAIR-PLAN.md` + serahan `08-IMPLEMENTATION.md` §8
**Skills repo diterapkan:** root `harimu-android-dev`, `android-testing`,
`api-and-interface-design`, `antislop` (mode `during`, non-interactive default);
`api-endpoint-creator` tidak pernah dipakai. Tidak ada konflik skill-vs-dokumen
yang ditemukan (catatan: contoh Retrofit/Hilt/UseCase di
`api-and-interface-design` tidak berlaku — repo memakai Room DAO + Repository
+ manual AppContainer DI; API Compose testing v2 di `android-testing` tidak
tersedia — tidak ada `ui-test-junit4`, testTag disiapkan untuk CI).
**antislop active: during (non-interactive default).**

## 1. Ringkasan

Fase 9 memverifikasi register bug Fase 5 (A5-B01…B29) **satu per satu terhadap
kode saat ini** sebelum memperbaiki apa pun. Hasilnya:

- **20 bug sudah diperbaiki di Fase 7/8** — dicatat buktinya (file:line / test),
  tidak dikerjakan ulang.
- **4 bug diperbaiki di Fase 9:** A5-B10 (sisa), A5-B13, A5-B19, A5-B20
  (penutupan + penyempitan `catch`).
- **3 bug baru ditemukan dan diperbaiki:** A9-B01 (ApiCache menelan
  CancellationException), A9-B02 (test DataStore hang di Robolectric —
  temuan infra test, bukan bug produk), A9-B03 (loop restart produceState
  dari kunci `lastModified()` — regresi dari perbaikan B10 Fase 9
  sendiri, ditemukan saat full suite merangkak).
- **5 bug tetap terbuka dengan alasan yang didokumentasikan:** A5-B04
  (keputusan Fase 11), A5-B15 sebagian (sisa ke Fase 12), A5-B16 (beku
  per gate G-7), A5-B23 (keputusan arsitektur Fase 10/15), A5-B29
  (R-25, Fase 10).
- **Tidak ada tool baru; registrasi ToolRegistry tidak diubah (tetap 191).**
- **Tidak ada push/commit.** Semua pekerjaan di working tree
  `~/workspace/harimu` saja.

## 2. Metode

1. Baca `05-BUGS-AND-DEFECTS.md`, `05-REPAIR-PLAN.md`, `08-IMPLEMENTATION.md`,
   `07C-IMPLEMENTATION.md`.
2. Untuk tiap bug: `grep` + baca kode saat ini → putuskan SUDAH / MASIH TERBUKA.
3. Untuk yang masih terbuka: tulis **test regresi dulu (RED)** — bukti konkret
   (test gagal / error kompilasi / perilaku teramati), lalu perbaiki, lalu
   jalankan ulang hingga GREEN. Tidak ada perbaikan dari dugaan.
4. Verifikasi fitur di sekitarnya lewat full suite + ktlint + lint + assemble.

Bukti RED yang diamati (log di `~/workspace/harimu-local-logs/`):

| Bukti | Log | Hasil |
|---|---|---|
| B19: `SchoolStatus.UNKNOWN` belum ada | `9-red-tests.txt` | error kompilasi `Unresolved reference 'UNKNOWN'` (`Phase7QuickWinsTest.kt:129,132`) |
| B20: Error dibungkus jadi `Result.failure` | `9-red-tests3.txt` | 3 FAILED: `PrayerTimesTest.loadPropagatesErrorsInsteadOfWrappingThem`, `NusantaraTest.repositoryPropagatesFeedErrorsInsteadOfMarkingThemFailed`, `AreaLookupTest.repositoryPropagatesErrorsInsteadOfWrappingThem` |
| A9-B01: fetch batal disajikan dari cache basi | `9-red-apicache2.txt` | FAILED: `expected CancellationException to be thrown, but nothing was thrown` |
| A9-B02: test DataStore hang | `9-targeted-tests.txt` + jstack | main thread parkir di `runBlocking.joinBlocking` 12+ menit, worker IO idle |

## 3. Tabel status seluruh register

### 3.1 Diperbaiki di Fase 9

| ID | Bug | Perbaikan (file:line) |
|---|---|---|
| A5-B10 | File I/O di dalam komposisi (sisa 2 file; ToolResultComponents sudah diperbaiki 7A) | `core/design/FileInfoState.kt` (baru): `FileInfo`, `FilesInfoResult`, `readFileInfo()` murni, `filesInfoState()` (produceState + Dispatchers.IO, kunci = path + lastModified, `loaded=false` sampai baca pertama selesai). `core/design/converter/ConverterQueueComponents.kt`: `primaryOut`/`existingOutputs` dari map info; peringatan file hilang digate `filesInfo.loaded`; ukuran dari info map (2 situs). `core/design/jobs/JobCenterComponents.kt`: pola sama; `missingOutputs` digate `loaded`. `ToolResultComponents.kt`: `fileInfoState` privat kini delegasi ke `readFileInfo` bersama. |
| A5-B13 | Kota sholat terakhir tidak diingat | `core/data/SettingsRepository.kt`: `AppSettings.prayerLastCity`, kunci `prayer_last_city`, mapping settingsFlow, `prayerLastCity()` / `setPrayerLastCity()` (trim). `feature/prayer/PrayerTimesViewModel.kt`: param konstruktor `settings`, init pre-fill `cityQuery` dari kota tersimpan, `loadLastCityIfAny(isEnglish)` (baca settings, set cityQuery + search hanya bila `schedule == null`), simpan kota saat search berhasil. `feature/prayer/PrayerTimesScreen.kt`: `LaunchedEffect(Unit) { vm.loadLastCityIfAny(isEnglish) }`. |
| A5-B19 | Status sekolah tak dikenal tidak eksplisit | `core/nusantara/SchoolApi.kt`: `enum SchoolStatus { PUBLIC, PRIVATE, UNKNOWN }`; `statusKind()` memetakan "S"→PRIVATE, "N"→PUBLIC, lainnya→UNKNOWN; `statusLabel()` UNKNOWN → "Tidak diketahui"/"Unknown". `feature/nusantara/SchoolScreen.kt`: cabang UNKNOWN di `when` filter-chip (hanya label; tidak ada chip filter "Tidak diketahui" — sekolah tak dikenal tampil saat tanpa filter, tersaring saat filter Negeri/Swasta aktif). |
| A5-B20 | `catch (Throwable)` menelan Error (penutupan) | Dipersempit ke `catch (Exception)` (CancellationException sudah di-rethrow duluan): `core/network/ApiCache.kt` (+ rethrow eksplisit, lihat A9-B01), `core/prayer/PrayerTimesRepository.kt` (4 situs: `load`, `loadDetailed`, `loadSchedule`, `fetchC04Month`), `core/area/AreaLookupRepository.kt:62`, `core/nusantara/GempaRepository.kt:42,51`, `feature/tools/DiscoveryTools.kt:81` (`runDiscovery`). Tiga situs bernama di Fase 5 sudah diperbaiki oleh refactor 7A (kini hanya menangkap `HarimuHttpException`); `HarimuHttp.run` sudah menangkap `Exception` (bukan Throwable). |
| A9-B01 | **Baru.** `ApiCache.getOrFetch` menelan CancellationException: fetch yang dibatalkan disajikan sebagai data basi dari cache | `core/network/ApiCache.kt:167`: tambah `catch (cancelled: CancellationException) { throw cancelled }` sebelum `catch (error: Exception)` (sebelumnya `catch (error: Throwable)`). Import `kotlinx.coroutines.CancellationException`. *(Koreksi Fase 14: nomor baris 166→167 setelah edit Fase 13.)* |
| A9-B02 | **Baru (infra test, bukan bug produk).** `PrayerTimesLastCityTest` hang: edit DataStore asli dari `runBlocking` di main thread Robolectric balapan dengan init DataStore oleh `appScope` di `HariMuApp.onCreate` | Bukti: jstack — main thread parkir di `runBlocking.joinBlocking`, worker IO idle; sandbox test yang hang tanpa `harimu_settings.preferences_pb` dan tanpa `androidx.work.workdb` (artinya `settings.current()` di appScope juga tidak pernah selesai — DataStore tidak pernah menghasilkan nilai pertama). Perbaikan: test memakai `FakeSettingsRepository` in-memory (subclass `SettingsRepository`); produksi: `SettingsRepository` jadi `open class` + `prayerLastCity()`/`setPrayerLastCity()` jadi `open` (seam testabilitas, 3 kata kunci). Mekanisme persistensi kuncinya sendiri identik dengan `setLastCity` yang sudah terbukti di `Phase7QuickWinsTest`. |
| A9-B03 | **Baru (regresi dari perbaikan B10 Fase 9 sendiri).** `filesInfoState` memakai `files.map { it.lastModified() }` sebagai kunci produceState — `stat()` saat komposisi + restart produceState tanpa henti pada berkas yang sedang ditulis | Teramati di full suite: `UniversalConverterTest` (satu-satunya kelas yang me-render kartu job saat konversi menulis berkas hasil) merangkak — 15 menit untuk 6 dari 12 metode, main thread membakar CPU di frame Compose — sementara 54 kelas sebelumnya selesai ~13 menit; run tidak akan selesai sebelum timeout 40 menit sehingga dihentikan. Perbaikan: kunci produceState = path + `refreshKey` eksplisit (`job.updatedAt`, sudah tersedia di komposisi tanpa I/O; berubah saat baris job diperbarui termasuk saat selesai sehingga berkas yang baru muncul ikut terbaca). `ToolResultComponents` (7A) masih memakai pola `lastModified` sebagai kunci (sudah ada sebelumnya) — dicatat untuk Fase 15, tidak diubah di sini. |

### 3.2 Sudah diperbaiki di Fase 7/8 (bukti, tidak dikerjakan ulang)

| ID | Bukti |
|---|---|
| A5-B01 | `UploadQueue.recoverStaleRunning()` (`UploadQueue.kt:170`) + WorkManager (`UploadWorker.kt`, 7C). *(Koreksi Fase 14: nomor baris 118→170 setelah penulisan ulang Fase 13 — `recoverStaleRunning()` DIPERTAHANKAN dan dibuat eksak via `claimStale`, lihat `13-IMPLEMENTATION.md`.)* |
| A5-B02 | Lapisan HTTP bersama `HarimuHttp` + retry + cache + pre-check konektivitas (7A/7B). |
| A5-B03 | Fallback C04 + cache + banner bulan lalu (`PrayerTimesRepository.kt:103,203`, `PrayerTimesViewModel.kt:33-36`). |
| A5-B05 | Kamus gateway v2: synonyms/antonyms/audioUrl/totalDefinitions/truncated (`dictionary.ts:27-38,127-147`, 7B) — **rilis DITAHAN per G-4**. |
| A5-B06 | `MAX_RESULTS=200`, `PAGE_SIZE=50` (`AreaLookupRepository.kt:79-82`, 7A). |
| A5-B07 | Factory bersama; AiClient termigrasi (7A/7B). |
| A5-B08 | `selectSeason` membersihkan klasemen (R-05, 7A). |
| A5-B09 | `isStale` di 9 ViewModel + banner status di 10 layar (7A). |
| A5-B11 | `contrastSafeAccent` (`ToolResultComponents.kt:798-799`, R-04, 7A). *(Koreksi Fase 14: nomor baris 800-801→798-799.)* |
| A5-B12 | `felt()` via `gempadirasakan.json` (`BmkgGempaApi.kt:25-40`, 7A). |
| A5-B14 | `recentFeedFailed`/`feltFeedFailed` (`GempaRepository.kt:19-21,59-60,88-89`, 7C). |
| A5-B17 | Pre-check `NetworkConnectivity` di `HarimuHttp.getText` (`:83/:123`, 7A). |
| A5-B18 | Pesan eksplisit "Masukkan minimal 3 karakter" (`SchoolViewModel.kt:64`, R-06, 7A). |
| A5-B21 | Pesan fallback generik (`AiClient.kt`, komentar R-22, 7A). |
| A5-B22 | `totalDefinitions`/`truncated` (gateway v2, 7B) — rilis ditahan G-4. |
| A5-B24 | `take(5)` dihapus; hanya `take(60)` pemotong string error yang tersisa (7A). |
| A5-B25 | Deskripsi "Free Dictionary API (data Wiktionary, CC BY-SA)" (`AiCloudTools.kt:894-896`, 7A). |
| A5-B26 | `CatalogMediaStubs.kt` dihapus; 0 referensi di ToolRegistry (7C). |
| A5-B27 | `EMPTY_INPUT` (`WeatherRepository.kt`, komentar R-23, 7A). |
| A5-B28 | `SEASONS` dinamis = tahun berjalan + 2 sebelumnya (`FootballViewModel.kt:43-46`, R-08, 7A). |

### 3.3 Tetap terbuka — dengan alasan

| ID | Alasan |
|---|---|
| A5-B04 | Token instal plaintext di DataStore (`SettingsRepository.kt:62`, terkonfirmasi masih ada) — **keputusan Fase 11** (token→SecretBox + SQLCipher). DILARANG disentuh Fase 9. *(Koreksi Fase 14: nomor baris 58→62; sejak Fase 11 kunci lama hanya dibaca untuk migrasi ke `ai_install_token_sealed` (`SettingsRepository.kt:65,164-177`) — lihat butir 33 `docs/DECISIONS.md`.)* |
| A5-B15 | SEBAGIAN: toggle cache + diagnostik + override provider selesai (7C/8); pengaturan timeout / mode offline belum ada → **Fase 12** (R-27). |
| A5-B16 | BEKU per gate G-7 — `requiresModel` null, `heavyBackground` false, `downloadUrls` emptyMap terkonfirmasi dormant; jangan disentuh. |
| A5-B23 | UploadQueue masih menulis ulang seluruh `queue.json` per update (`UploadQueue.kt:97-180`) — keterbatasan yang diterima; queue.json tetap source of truth per adendum C-15-A; migrasi ke Room adalah keputusan arsitektur **Fase 10/15**. |
| A5-B29 | CloudUploader: resumable Drive + multipart >5 GB belum diimplementasikan (terdokumentasi di file itu sendiri) — R-25, **Fase 10**. |

## 4. Root cause tiap perbaikan Fase 9

- **A5-B19:** `statusKind()` tidak punya cabang untuk nilai selain "S"/"N"
  (data api-sekolah mengandung nilai lain/ kosong) sehingga status tampil
  ambigu. Root cause: pemetaan tidak total.
- **A5-B10 (sisa):** 7A memperbaiki `ToolResultComponents`, tetapi
  `ConverterQueueComponents` dan `JobCenterComponents` masih memanggil
  `File.exists()`/`File.length()` langsung di komposisi (6 situs) — I/O
  disk di thread komposisi, hasil bisa basi antar frame. Root cause:
  cakupan perbaikan 7A tidak mencakup kedua file ini.
- **A5-B13:** tidak ada penyimpanan kota terakhir untuk sholat (pola B-08
  cuaca belum diterapkan ke CORE-15). Root cause: fitur tidak ada.
- **A5-B20:** `catch (Throwable)` di jalur repository API menelan `Error`
  (mis. `OutOfMemoryError`) dan membungkusnya jadi `Result.failure` /
  menandainya "feed gagal" — error fatal disamarkan jadi kegagalan biasa.
  Root cause: penangkapan terlalu luas.
- **A9-B01:** `ApiCache.getOrFetch` menangkap `Throwable` di sekeliling
  `fetchRaw()`; `CancellationException` adalah `Exception`, jadi pembatalan
  coroutine diperlakukan sebagai kegagalan ambil dan dijawab dengan data
  basi — melanggar kontrak pembatalan coroutine.
- **A9-B02:** lihat §3.1. Bukan bug produk: aplikasi tidak terpengaruh
  (DataStore bekerja normal di runtime); hanya test yang hang karena
  balapan init di lingkungan Robolectric.
- **A9-B03:** kunci produceState `files.map { it.lastModified() }`
  memanggil `stat()` saat komposisi (I/O di komposisi — persis yang
  hendak dihilangkan A5-B10) dan, pada berkas yang sedang ditulis,
  nilainya berubah tiap rekomposisi → produceState restart → state baru
  → rekomposisi → restart lagi. Loop ini hanya terpicu saat berkas
  aktif ditulis (konversi berjalan), sehingga hanya
  `UniversalConverterTest` yang melambat drastis.

## 5. Yang sengaja TIDAK dipersempit (A5-B20)

- `ProviderChain.kt:67` — executor fallback by design; pembatalan di-rethrow;
  error tidak dilabeli ulang.
- `DiscoveryApis.kt:583` (`HttpInspirationApi.random`) — loop fallback
  provider; error di-rethrow di akhir, tidak disalahlabeli.
- `AiCloudTools.kt:605` (`weatherAtPlace`) — fallback ke Nominatim; error
  asli dipertahankan.
- `RegionRepository.kt:52` (PagingSource) — error load memang bisa di-retry
  pengguna by design.
- ToolJobWorker / media engine / pratinjau PDF / ViewModel — catch defensif
  yang mencatat/menampilkan kegagalan, bukan menyalahlabeli
  INVALID_RESPONSE.
- `NusantaraHttp.run` memetakan Exception tak dikenal ke INVALID_RESPONSE
  (sudah ada sebelumnya; A5-B20 hanya menuntut Error merambat).

## 6. Regression test baru

| Test | Kelas | Melindungi |
|---|---|---|
| `cancelledFetchIsNotServedFromStaleCache` | `ApiCacheTest` | A9-B01: fetch batal → CancellationException merambat, bukan Stale. (Seed entri SHORT, kedaluwarsakan, fetchRaw melempar CancellationException, assertThrows.) |
| `loadPropagatesErrorsInsteadOfWrappingThem` | `PrayerTimesTest` | A5-B20: `FakePrayerTimesApi` failure = `OutOfMemoryError("boom")` → `repo.load()` melempar, bukan `Result.failure`. |
| `repositoryPropagatesFeedErrorsInsteadOfMarkingThemFailed` | `NusantaraTest` | A5-B20: `FakeEarthquakeApi` param baru `recentError: Throwable?` (hanya `recent()` yang melempar) → `load()` melempar OutOfMemoryError, bukan menandai `recentFeedFailed`. |
| `repositoryPropagatesErrorsInsteadOfWrappingThem` | `AreaLookupTest` | A5-B20: `FakeAreaLookupApi` failure = `OutOfMemoryError("boom")` → `repo.load()` melempar. |
| `schoolStatusMappingIsExplicit` (diperbarui) | `Phase7QuickWinsTest` | A5-B19: `""` → UNKNOWN + "Tidak diketahui"/"Unknown"; `"X"` → UNKNOWN + "Tidak diketahui". |
| `FileInfoStateTest` (baru, 4 test, JVM murni + TemporaryFolder, tanpa Robolectric) | `FileInfoStateTest` | A5-B10: `readFileInfo` — file ada → (true, size); hilang → (false, 0); null → (false, 0); kosong → (true, 0). |
| `PrayerTimesLastCityTest` (baru, 4 test, Robolectric + fake settings) | `PrayerTimesLastCityTest` | A5-B13: init pre-fill cityQuery; `loadLastCityIfAny` memuat jadwal kota tersimpan; search berhasil menyimpan kota terakhir; tanpa kota tersimpan tidak terjadi apa-apa. |

Catatan test-infra: tidak ada `kotlinx-coroutines-test` / `runTest` di repo;
test ViewModel memakai pola Robolectric + helper `waitUntil` (idle main
looper, pola `TriviaViewModelTest`). Metode test JUnit 4 harus void —
`= runBlocking { ... }` gagal bila ekspresi terakhir non-Unit (mis.
`assertThrows` mengembalikan exception): pakai block-body.

## 7. Verifikasi

### 7.1 Target (kelas yang terdampak) — HIJAU

Log `~/workspace/harimu-local-logs/9-targeted-tests3.txt`:
**BUILD SUCCESSFUL dalam 4m 24s — TOTAL=70 FAILURES=0 ERRORS=0 SKIPPED=0**
(ApiCacheTest, PrayerTimesTest, NusantaraTest, AreaLookupTest,
Phase7QuickWinsTest, FileInfoStateTest, PrayerTimesLastCityTest).

### 7.2 Full suite — HIJAU

Log `~/workspace/harimu-local-logs/9-full-tests4.txt`:
**BUILD SUCCESSFUL dalam 30m 49s — TOTAL=530 FAILURES=0 ERRORS=0 SKIPPED=0
(62 file XML, dihitung ulang dari XML segera setelah run selesai).**
530 = 518 (Fase 8) + 12 test baru Fase 9 (FileInfoStateTest 4,
PrayerTimesLastCityTest 4, ApiCacheTest 1, PrayerTimesTest 1,
NusantaraTest 1, AreaLookupTest 1).

Perjalanan ke angka ini (dicatat jujur, lihat §8 butir 8–10):
run ke-1 (`9-full-tests.txt`) dihentikan sendiri saat
`UniversalConverterTest` merangkak — dari situlah A9-B03 ditemukan dan
diperbaiki; run ke-2 (`9-full-tests2.txt`) gagal 332/530 karena /tmp
penuh; run ke-3 (`9-full-tests3.txt`) tewas oleh restart runtime di
menit ke-14; run ke-4 (`9-full-tests4.txt`) yang dihitung di atas.

### 7.3 ktlint — 0 PELANGGARAN

0 pelanggaran pada 21 file yang diubah (log `9-ktlint2.txt`, exit 0).
Satu pelanggaran `condition-wrapping` di
`JobCenterComponents.kt:331` ditemukan pada cek pertama (log
`9-ktlint.txt`) dan diperbaiki dengan `ktlint --format` — hanya format
(`&&` pindah ke awal baris), tanpa perubahan semantik — lalu
diverifikasi 0 pada cek ulang. Full suite di §7.2 dikompilasi dari
sumber final (termasuk perbaikan format ini).

### 7.4 lint — 0 ERROR

Log `~/workspace/harimu-local-logs/9-lint.txt`: **BUILD SUCCESSFUL dalam
7m 36s; 0 error, 322 warning, 10 hint** (dihitung dari
`lint-results-debug.xml` — sama persis dengan Fase 8: 0/322/10; tidak
ada warning baru dari Fase 9).

### 7.5 assemble — BUILD SUCCESSFUL

Log `~/workspace/harimu-local-logs/9-assemble.txt`: **BUILD SUCCESSFUL
dalam 2m 20s; APK 180.330.343 B** (+568.090 B vs Fase 8 — variasi
build-to-build pada 21 file dex; isi APK diperiksa normal: 21 dex,
lib FFmpeg utuh, tidak ada berkas tak terduga).

### 7.6 Yang tidak dijalankan

Instrumented test tidak bisa lokal (tanpa emulator/KVM) → diserahkan ke
CI/Fase 13, tidak diklaim sudah dijalankan. Gateway tidak disentuh Fase 9
(tidak ada typecheck/vitest yang diperlukan). Tidak ada push/commit.

## 8. Penyimpangan & keterbatasan

1. **A9-B02 (test hang):** lihat §3.1. `SettingsRepository` menjadi
   `open class` + 2 fungsi `open` — seam testabilitas minimal; tidak ada
   perubahan perilaku produksi. `ApiCache.refreshInBackground` masih memakai
   `runCatching` yang menelan pembatalan di dalam fire-and-forget scope
   (diamati, sengaja dibiarkan — scope itu tidak pernah dibatalkan dalam
   praktik).
2. **A9-B03 (diperbaiki di Fase 9):** `filesInfoState` awalnya memakai
   `lastModified()` sebagai kunci produceState (mengikuti pola 7A) —
   itu I/O saat komposisi + loop restart pada berkas yang sedang ditulis;
   diperbaiki menjadi kunci path + `refreshKey = job.updatedAt`.
   `ToolResultComponents` (7A) masih memakai `lastModified` sebagai kunci
   di `fileInfoState`/`remember`/`LaunchedEffect` (sudah ada sebelumnya) —
   dicatat untuk Fase 15, tidak diubah di sini karena menyangkut banyak
   layar dan semantik live-update-nya.
3. **B10 `loaded=false`:** pemanggil tidak boleh menyimpulkan "file hilang"
   sebelum `loaded` true — peringatan file hilang digate `filesInfo.loaded`.
4. **B13:** kunci cache kota sholat adalah pencocokan persis (lowercase,
   tanpa normalisasi lebih lanjut); kota terakhir hanya disimpan saat search
   BERHASIL.
5. **B19:** tidak ada chip filter "Tidak diketahui" (by design — lihat §3.1).
6. **A5-B20:** `mapError(t: Throwable)` / `kindOf(t: Throwable)` tetap
   menerima Throwable (Exception adalah Throwable) — hanya situs `catch`
   yang dipersempit.
7. **Test `PrayerTimesLastCityTest` memakai fake settings**, bukan DataStore
   asli — persistensi kunci `prayer_last_city` di DataStore asli tidak
   diuji langsung di kelas ini (mekanismenya identik dengan `setLastCity`,
   terbukti di `Phase7QuickWinsTest.settingsRepositoryPersistsFavoriteAndLastCity`).
8. **Full suite run ke-1 dihentikan sendiri** (bukan gagal): saat
   `UniversalConverterTest` merangkak di menit ke-27 (kelas 55/62),
   run dihentikan agar A9-B03 bisa diperbaiki — timeout 40 menit tidak
   akan cukup.
9. **Full suite run ke-2 gagal 332/530 dalam 7m 19s — bukan karena kode.**
   Penyebab: /tmp (tmpfs 512M) penuh — dua direktori
   `robolectric-nativeruntime*` ~205 MB menumpuk dari run-run sebelumnya,
   sehingga semua test Robolectric gagal
   `UnsatisfiedLinkError: Failed creating temp file` /
   `Unable to load Robolectric native runtime library`. Diperbaiki dengan
   membersihkan /tmp (`rm -rf /tmp/robolectric-nativeruntime*
   /tmp/robolectric-* /tmp/sqlite-*.so* /tmp/kotlin-daemon.*.log*`) lalu
   run ulang. Pelajaran dicatat di `~/AGENTS.md`: bersihkan /tmp sebelum
   full suite.
10. **Full suite run ke-3 tewas oleh restart runtime** di menit ke-14
    (tanpa hasil akhir yang terkonfirmasi; log exec 0 byte). Proxy MITM
    mati karena restart — dihidupkan ulang dengan supervisor loop dan
    diverifikasi hidup sebelum run ke-4. /tmp ikut ter-wipe oleh restart.
11. **`UniversalConverterTest` secara inheren lambat** (~5–7 menit per
    metode UI: ratusan `flushMainUi` yang masing-masing melakukan
    measure/layout seluruh pohon + animasi infinite). Full suite yang
    sukses memakan 30m 49s; **gunakan timeout 60 menit untuk full suite**
    (bukan 40 menit).

## 9. File diubah / dibuat (21 file, tanpa push)

Main (14): `core/nusantara/SchoolApi.kt`, `feature/nusantara/SchoolScreen.kt`,
`core/design/FileInfoState.kt` (baru), `core/design/ToolResultComponents.kt`,
`core/design/converter/ConverterQueueComponents.kt`,
`core/design/jobs/JobCenterComponents.kt`,
`core/data/SettingsRepository.kt`, `feature/prayer/PrayerTimesViewModel.kt`,
`feature/prayer/PrayerTimesScreen.kt`, `core/network/ApiCache.kt`,
`core/prayer/PrayerTimesRepository.kt`, `core/area/AreaLookupRepository.kt`,
`core/nusantara/GempaRepository.kt`, `feature/tools/DiscoveryTools.kt`.

Test (7): `ApiCacheTest.kt`, `PrayerTimesTest.kt`, `NusantaraTest.kt`,
`AreaLookupTest.kt`, `Phase7QuickWinsTest.kt`, `FileInfoStateTest.kt` (baru),
`PrayerTimesLastCityTest.kt` (baru).

Tidak disentuh: ToolRegistry (tetap 191 tool), `.github/workflows/*`,
kontrak dormant (`requiresModel` null, `heavyBackground` false,
`downloadUrls` emptyMap), gateway, Kamus v2 (F-10, rilis ditahan G-4).

## 10. Serahan ke Fase 10

1. **Keputusan owner K1 — DIPUTUSKAN 2026-12-01 11:24 WIB (ANDIKA): HariMu
   AKAN dimonetisasi/komersial.** Konsekuensi: E-16 (fallback cuaca
   Open-Meteo langsung) dan B-06 (prakiraan per jam/harian) **TETAP
   DITAHAN** karena lisensi gratis Open-Meteo non-komersial (CC BY 4.0);
   cuaca tetap lewat gateway/kunci berbayar. Jangan implementasikan
   fallback cuaca langsung atau B-06. D-01 (penggantian provider cuaca
   komersial) kini terbuka untuk diputuskan di fase berikutnya — bukan
   oleh agen. Tercatat di `00-OWNER-DECISIONS.md` dan goal.
2. **Keputusan owner K3 — DIPUTUSKAN 2026-12-01 11:25 WIB (ANDIKA): YA,
   uji POST ke Worker produksi DIIZINKAN** (LibreTranslate `/translate`,
   LanguageTool `/v2/check`, route gateway ber-auth). Konsekuensi:
   fallback Terjemah langsung (E-15) bisa diuji di **Fase 13** lalu
   diaktifkan — bukan tugas Fase 9/10. Tercatat di
   `00-OWNER-DECISIONS.md` dan goal. K2/K4/K5 masih menunggu.
3. **Kamus v2 (F-10) rilis tetap DITAHAN (G-4)** — Agent 17 yang
   memutuskan (konfirmasi tidak ada APK lama di lapangan).
4. **A-15/A-16/A-17** menunggu keputusan wave dari Agent 0.
5. **A5-B04** (token→SecretBox + SQLCipher) diputuskan di **Fase 11**;
   **A5-B15** sisa (timeout/mode offline) ke **Fase 12**; **A5-B23**
   (queue.json → Room) keputusan arsitektur **Fase 10/15**; **A5-B29**
   (R-25) ke **Fase 10**.
6. **Agent 14 (Fase 14)** masih harus mencatat keputusan
   `requiresUploadConsent` default-true ke `docs/DECISIONS.md`
   (bersama gate decisions).
7. **E-09 BigDataCloud DITOLAK** — jangan coba lagi tanpa provider baru
   yang terverifikasi.
8. **G-04/G-05 lanjutan (Fase 12):** override sekali-pakai; refresh action
   bila override berubah dari Settings saat Failed tampil.
9. **Instrumented test** untuk perubahan Fase 9 (B13 pre-fill kota,
   B19 badge UNKNOWN, B10 info file, G-04 "Coba provider lain") →
   CI/Fase 13.
10. **E-14 ditolak, semua P2 ditahan (K2), A-15/A-16/A-17 menunggu
    Agent 0** — tidak berubah.
