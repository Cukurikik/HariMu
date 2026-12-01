# 07C — Implementasi Batch 7C (Fase 7, Diagnostik + Migrasi Upload + Fallback Lanjutan + Gelombang 2)

**Pemilik:** Agent 7C. **Tanggal:** 2026-12-01. **Status:** SELESAI (working tree, belum push — koordinator memverifikasi + push).
**Prasyarat terpenuhi:** F-1…F-5 (7A) dan F-6/F-7/F-8/F-10 + Gelombang 1 (7B) selesai dan terverifikasi sebelum 7C mulai.

Dokumen ini mencatat APA yang dibangun 7C, keputusan yang diambil, penyimpangan
yang disengaja beserta alasannya, batasan yang diketahui, dan serahan ke Fase 8.
Bukan dokumen desain (itu `06-*`) dan bukan laporan akhir fase (itu tugas Fase 18).

## 1. Ringkasan

| Tahap | Status | Bukti |
|---|---|---|
| C-15 adendum (syarat mengikat G-2) | SELESAI | `06-INTEGRATION-CONTRACTS.md` §15 v1.1: tugas QUEUED lama **dimigrasi**, bukan drain-first |
| F-12 UploadQueue → WorkManager | SELESAI | `UploadQueueWorkManagerTest` (9) + `UploadQueueRecoveryTest` (2) = 11/11 |
| F-11 API diagnostics | SELESAI | `compileDebugKotlin` hijau; kartu diagnostik di Pengaturan; `ProviderChainTest` (2 baru) |
| F-13 E-10 sekolah (devapi.id) | SELESAI | `SchoolFallbackTest` (5) |
| F-13 E-11 kode pos (vanmason) | SELESAI | `AreaLookupTest` (+4) |
| F-13 E-08 geocode (Nominatim) | SELESAI | `GeocodeFallbackTest` (6) |
| F-13 E-13 sholat (C04 lakuapik) | SELESAI | `PrayerTimesTest` (+7) |
| Lapis kedua E-02 kurs (Currency-api) | SELESAI | `FallbackAdaptersTest` (+2) |
| Lapis kedua E-04 kamus (Wiktionary) | SELESAI | `FallbackAdaptersTest` (+2) |
| Lapis kedua E-06 Qur'an (Quran Cloud) | SELESAI | `FallbackAdaptersTest` (+2), `QuranFallbackChainTest` (+3) |
| Lapis kedua E-07 Qur'an (firebaseio) | SELESAI | `FallbackAdaptersTest` (+1), `QuranFallbackChainTest` (+2, daftar saja) |
| E-09 BigDataCloud | **DITOLAK 7C** | Endpoint reverse-geocode 402 + IP diblokir + docs 404 (verifikasi 2026-12-01); rantai geocode berhenti di Nominatim |
| B-03 pemilih edisi terjemah Qur'an | SELESAI | `FallbackAdaptersTest` (+1), `RepositoryCacheTest` (+1) |
| B-05 pencarian pahlawan/gunung | SUDAH ADA (verifikasi saja) | Layar sudah memakai `UtilitySearchBar` + `state.visible` sejak sebelum 7C |
| C-06 Qur'an surah di-cache | SELESAI | `RepositoryCacheTest` (+1): detail surah dari cache STATIC tanpa jaringan |
| C-07 | DOKUMENTASI BERTAHAP | Penyelesaian penuh tertahan E-15/E-16 (K-held); lihat §8 |
| R-14 penanda bulan lalu (sholat) | SELESAI | Banner peringatan + `sourceProviderId` di `PrayerTimesViewModel` |
| R-18 kejujuran kegagalan parsial gempa | SELESAI | `NusantaraTest` (+1, diperkuat 1): `recentFeedFailed`/`feltFeedFailed` + banner |
| G-04 error membedakan penyebab | SEBAGIAN | Error sudah bertipe; tombol "coba provider lain" per-tool belum ada (lihat §12) |
| G-05 onboarding gateway | SEBAGIAN | Deskripsi CORE-13/14 diperbarui; kartu onboarding baru tidak dibangun (lihat §12) |
| G-06 penanda konten Inggris | SELESAI | `englishContentMarker` di Wikipedia + Inspirasi; banner di Trivia |
| F-14 cleanup | SELESAI | `CatalogMediaStubs.kt` dihapus; koreksi `ToolRegistry` (§9) |
| A-07 Sepak Bola Jerman (CORE-22) | SELESAI | `DiscoveryApiTest` (+1 parser, +1 registrasi) |
| A-08 Formula 1 (CORE-23) | SELESAI | `DiscoveryApiTest` (+2 parser) |
| A-09 Radio Internet (CORE-24) | SELESAI | `DiscoveryApiTest` (+1 parser, +1 registrasi) |
| Registry | SELESAI | 188 → **191 tool** (CORE 21→24); `duplicateIds()` kosong |
| I-07 tanpa dependency baru | SELESAI | 0 dependency baru; `gradle/libs.versions.toml` + `app/build.gradle.kts` tidak berubah |
| H-02 tanpa kunci API di APK | SELESAI | 0 kunci; semua provider 7C tanpa kunci |

**Verifikasi akhir:** full suite `testDebugUnitTest` **505/505 hijau**
(run 3, 30m 39s — lihat §10 untuk angka); ktlint 0 pelanggaran
pada 66 file 7C; `lintDebug` 0 error; `assembleDebug` sukses (APK 179.759.233 byte);
gateway tidak disentuh (tidak ada typecheck/vitest 7C).

## 2. C-15 adendum — jawaban tertulis G-2 (sebelum F-12)

Syarat mengikat gate G-2 dijawab di `06-INTEGRATION-CONTRACTS.md` §15 sebagai
"Adendum C-15-A (Fase 7 Batch 7C, Agent 7C, 2026-12-01)" + tabel versi v1.1:

**Tugas `QUEUED` lama DIMIGRASI, bukan drain-first.** Alasan: drain-first
menahan unggahan sebagai sandera loop in-process yang rusak (alasan migrasi
itu sendiri); migrasi bersifat idempotent lewat unique work
`UploadWork-<taskId>` + `ExistingWorkPolicy.KEEP`; `RUNNING` → `QUEUED` dulu
via `recoverStaleRunning()`; `DONE`/`FAILED` tetap sebagai riwayat; byte file
tidak disalin ulang; hitungan percobaan (`attempts`) dibawa; `queue.json`
tetap sumber kebenaran UI; tidak ada tabel Room baru; `recoverStaleRunning()`
tetap ada sampai uji Fase 13 "proses mati saat RUNNING" lolos; batasan
duplikasi didokumentasikan; daftar uji yang disyaratkan dicantumkan.

## 3. F-12 — UploadQueue → WorkManager

- Baru `core/cloud/UploadWorker.kt`: `CoroutineWorker`, adaptor tipis di atas
  `UploadQueue.processOne`, notifikasi foreground via channel `harimu_jobs`
  (sama seperti `ToolJobWorker`), `Result.success` (DONE) / `Result.failure`
  (FAILED) / `Result.retry()` (sudah RUNNING) / failure bila tugas hilang.
  Kunci companion: `KEY_TASK_ID`, `KEY_ERROR`, `KEY_REMOTE_URL`, `TAG_UPLOAD = "harimu_upload"`.
- `core/cloud/UploadQueue.kt`: konstruktor mendapat `workScheduler: (String) -> Unit`
  yang dapat di-inject (default = enqueue WorkManager asli, nama unik
  `"UploadWork-$taskId"`, `ExistingWorkPolicy.KEEP`,
  `Constraints(NetworkType.CONNECTED)`, tag `harimu_upload`); `scheduleUploadWork(taskId)`;
  `schedulePendingUploads(): Int` (hanya QUEUED); `enqueue()` ikut menjadwalkan;
  `processOne(taskId, ...)` diekstrak (loop retry per tugas, DONE menghapus file
  antrean; tugas DONE/RUNNING dikembalikan apa adanya sebagai pelindung
  unggah ganda oleh dua eksekutor); `processPending` direfaktor memanggil
  `processOne` per tugas QUEUED (tetap sebagai fallback sinkron/manual);
  `retryFailed()` / `retryTask(taskId)` kini reset FAILED→QUEUED lalu menjadwalkan
  ke WorkManager (mengembalikan jumlah yang dijadwalkan; tanpa parameter config).
- `CloudUploader.kt`: `class` + `upload()` + `refreshTokenIfNeeded()` dijadikan
  `open` (seam testabilitas minimal — uploader sudah dapat di-inject ke
  `UploadQueue` tapi metodenya final sehingga seam tidak dapat dipakai).
  Tanpa perubahan perilaku.
- `HariMuApp.kt`: `onCreate()` memanggil `uploadQueue.schedulePendingUploads()`
  setelah `recoverStaleRunning()`; `apiCache` di-wire dengan
  `isEnabled = { settings.apiCacheEnabled() }` (F-11).
- UI: tombol "Proses Antrian" di `CloudConnectionsCard` kini memanggil
  `schedulePendingUploads()` (string baru `cloud_queue_scheduled_fmt`);
  tombol retry memanggil signature baru `retryTask`/`retryFailed`;
  `HistoryScreen` dan `ToolResultExportHandlers` disesuaikan (aliran ekspor
  **sengaja** tetap memakai `processPending` sinkron — umpan balik toast
  langsung adalah UX aliran itu; toast retry diperbaiki: terjadwal →
  `cloud_upload_queued`, bukan "selesai").
- **Nuansa perilaku:** `processOne` mengembalikan null untuk tugas yang
  dihapus di tengah jalan, bukan menambahkannya lagi (loop lama menambah
  ulang tugas yang dihapus) — perbaikan kecil yang didokumentasikan.
- **Verifikasi:** 11/11 (`UploadQueueWorkManagerTest` 9 + `UploadQueueRecoveryTest` 2),
  log `7c-f12-tests5.txt`, 2m 18s. Riwayat run: run 1 gagal compile (snapshot
  campuran saat edit + call site `HistoryScreen` terlewat); run 2 gagal compile
  (`WorkInfo?` nullable di test); run 3 **terbunuh restart runtime di tengah
  eksekusi** (hasil tak diketahui, diulang sebagai run 4); run 4: 8/9 (timing
  worker — `TestDriver`/`setAllConstraintsMet` tidak deterministik, diganti
  `TestWorkerBuilder.from(...).build().doWork()`); run 5: 11/11 hijau.

## 4. F-11 — API diagnostics

- `SettingsRepository`: `AppSettings` mendapat `apiCacheEnabled: Boolean = true`,
  `apiDiagnosticsEnabled: Boolean = false`; kunci `API_CACHE_ENABLED`,
  `API_DIAGNOSTICS_ENABLED`; metode `apiCacheEnabled()`/`setApiCacheEnabled()`,
  `apiDiagnosticsEnabled()`/`setApiDiagnosticsEnabled()`,
  `providerOverride(functionId)`/`setProviderOverride`/`clearProviderOverride`
  (kunci dinamis `api_provider_override_{functionId}`, opt-in per fungsi,
  tanpa mode global — C-12).
- `ApiCache`: konstruktor mendapat `isEnabled: suspend () -> Boolean = { true }`;
  dengan cache mati, `getOrFetch` mengambil langsung, mengembalikan Fresh
  (bukan dari cache), tidak menulis apa pun, dan melempar saat provider gagal
  (tanpa fallback stale — itulah arti jujur "cache mati"). Di-wire di
  `AppContainer` (`isEnabled = { settings.apiCacheEnabled() }`).
  Tambah `ApiCacheStats(count, totalBytes)` + `stats()` (dari
  `ApiCacheDao.count()`/`totalBytes()`, runCatching → 0 saat gagal).
- `ProviderHealthRecorder`: tambah `snapshot(): List<ProviderHealthEntity>`
  (runCatching `dao.getAll()` atau kosong) untuk kartu diagnostik.
- Baru `feature/settings/ApiDiagnosticsCard.kt`: item LazyColumn di
  `SettingsScreen.kt` tepat setelah `CloudConnectionsCard`, sebelum kartu
  lisensi; memakai `ParamToggle` yang sudah ada. Menampilkan baris kesehatan
  provider (`providerId • functionId`, sukses terakhir `d MMM HH:mm`,
  `totalSuccess`/`totalFailure`, `consecutiveFailures` + `lastFailureKind`
  warna error bila >0), ukuran/hitungan cache, kuota gateway via
  `AiClient.quota()` (`GET /v1/quota`, runCatching → "gateway belum
  dikonfigurasi"), tombol "Hapus Cache API" (aktif hanya bila count>0, dialog
  konfirmasi → `apiCache.clearAll()`, C-14 §4). Pemilih override **hidup**
  (bukan kontrol mati, antislop R-26): chip per fungsi — "Otomatis" = rantai
  normal, chip = paksa provider itu — terhubung ke
  `settings.setProviderOverride`/`clearProviderOverride`. Fungsi: NUS-07
  Sekolah, CORE-16 Kode pos, CORE-15 Sholat, CORE-12 Cuaca/geocode, CORE-13
  Kurs, CORE-14 Kamus, NUS-10 Qur'an. Switch diagnostik mengendalikan bagian
  detail; kedua switch selalu terlihat. String `api_diag_*` id/en.
- **Pemisahan pencatatan consent (serahan 7B §9.5):** diimplementasikan di
  `ProviderChain.run()` — kegagalan yang merupakan penolakan consent
  (`AiException` kode `upload_consent_required`, dideteksi
  `ProviderChain.isConsentRejection()` menelusuri rantai cause ≤3 level)
  **tidak** dicatat via `recordFailure` (fallback tetap jalan — kind tetap
  `INVALID_RESPONSE`). Penyebab: `AiCloudTools.kt` `ensureConsent` melempar
  AiException itu di dalam langkah gateway (`FallbackStep`) kurs CORE-13 dan
  kamus CORE-14, sehingga setiap penolakan consent menggelembungkan
  `consecutiveFailures` gateway.
- `ToolJobWorker.runRealTool` kini meneruskan `apiCache` + `providerHealth`
  ke `ToolContext` (sebelumnya null di jalur worker, sehingga pencatatan
  kesehatan rantai diam-diam dilewati pada job latar — perbaikan konsistensi).
  `ToolViewModel` (~baris 480) juga me-wire `settings`.
  `PdfStudioViewModel:906` dibiarkan default null (tool PDF tidak butuh settings).
  `ToolContext` mendapat `settings: SettingsRepository? = null` (default null,
  kompatibel mundur) di `core/toolapi/ToolModels.kt`.
- **Verifikasi:** `:app:compileDebugKotlin` BUILD SUCCESSFUL 1m 43s, log
  `7c-f11-compile.txt`. ktlint 0 pada file F-11 setelah `--format` memperbaiki
  1 error `function-signature` di `ProviderHealthRecorder.kt:54`.

## 5. F-13 — Fallback lanjutan (pola `ProviderChain` 7B)

### E-10 sekolah — devapi.id (NUS-07)
- Baru `core/nusantara/DevapiSchoolApi.kt`: `HttpDevapiSchoolApi`
  (base `https://sekolah.devapi.id`, `GET /sekolah?nama=…`,
  `PROVIDER_ID = "devapi-id"`) + `DevapiSchoolJson.parse` + DTO.
  Pemetaan: `nama`→name, `bentukPendidikan`→form,
  `statusSatuanPendidikan` "SWASTA"→"S" selain itu "N" (agar
  `School.statusKind()` bekerja), `alamat.jalan`→address,
  `nama_provinsi`→province, `nama_kabupaten`→regency,
  `nama_kecamatan`→district, `lokasi.lintang/bujur`→latitude/longitude;
  `success != true` → `NusantaraException(INVALID_RESPONSE)`; page selalu 1,
  perPage = limit (10), total = jumlah sekolah (tanpa total di respons →
  `hasMore` false). `@SerialName` untuk `nama` dan `jalan`.
- `SchoolRepository`: konstruktor mendapat `fallbackApi`, `health`, `settings`;
  `search()` membangun rantai [kanonik `api-sekolah-indonesia` → devapi
  (hanya bila `page == 1`, karena devapi mengabaikan param `page`)],
  `FUNCTION_ID = "NUS-07"`, override via `ProviderChain.applyOverride`.
- `HariMuApp`: `schools` di-wire dengan `HttpDevapiSchoolApi()`, health, settings.
- Uji: `SchoolFallbackTest` (5, Robolectric) — fixture dari respons live
  2026-12-01 (2 sekolah incl. normalisasi status S/N + koordinat); kanonik
  gagal → devapi; kanonik sukses → fallback tidak dipanggil; fallback tidak
  dipakai di luar page 1; override memaksa devapi tanpa mencoba kanonik
  (via `SettingsRepository` asli).

### E-11 kode pos — vanmason (CORE-16)
- Baru `core/area/VanmasonAreaApi.kt`: `HttpVanmasonAreaApi`
  (base `https://nbc.vanmason.web.id`, `GET /service/kodepos/{code}`,
  `PROVIDER_ID = "vanmason"`) + `VanmasonAreaJson.parse(body, kodepos)` + DTO.
  Pemetaan: `kelurahan`→desakel, `kecamatan`→kecamatan, kodepos=query,
  negara="Indonesia", provinsi/kabkota=""; error via `toAreaLookupException()`
  (mapper yang sama dengan kanonik, cause dipertahankan untuk
  `ProviderChain.kindOf`).
- `AreaLookupRepository`: konstruktor mendapat `fallbackApi`, `health`, `settings`;
  `load()` membangun rantai [kanonik `alamat.thecloudalert.com` → vanmason
  **hanya bila query cocok `\d{5}`**], `FUNCTION_ID = "CORE-16"`, override
  diterapkan; dedupe + `take(MAX_RESULTS)` tetap diterapkan setelah rantai.
- Uji: `AreaLookupTest` (+4, JUnit biasa) — fixture live 2026-12-01 untuk
  42173 (3 entri); kode pos gagal kanonik → vanmason; kata kunci tidak
  memanggil vanmason; kanonik sukses → fallback tidak dipanggil.

### E-08 geocode — Nominatim (CORE-12)
- `AiClient`: baru `AiGeocodeResult(...)` + `suspend fun geocode(place, language = "id")`
  → `GET /v1/geocode?q=&lang=` (rute gateway `backend/ai-gateway/src/index.ts:315`,
  `geocodePlace` di `src/providers/geocoding.ts`, Open-Meteo, cache KV 30 hari,
  mock mengembalikan Jakarta).
- Baru `core/ai/GeocodeApi.kt`: `GeocodeResult(latitude, longitude, displayName, providerId)`;
  `GeocodeRepository(aiClient?, nominatimApi = HttpNominatimApi(), health?, settings?)`
  dengan rantai [gateway `gateway-geocode` → Nominatim], `FUNCTION_ID = "CORE-12"`,
  override diterapkan; `NominatimApi` + `HttpNominatimApi`
  (`https://nominatim.openstreetmap.org/search?q=&format=json&limit=1&accept-language=`,
  throttle 1 req/detik sudah di `NetworkPolicy.kt:174`, User-Agent sentral) +
  `NominatimJson.parse` (array kosong → `HarimuHttpException(NOT_FOUND)`;
  lat/lon tak terurai → `INVALID_RESPONSE`).
- Tool cuaca CORE-12 (`AiCloudTools.kt`): kegagalan `weatherAtPlace` → bila kind
  `NOT_CONFIGURED`/`UNAUTHORIZED`/`PAYLOAD_TOO_LARGE`, lempar ulang yang asli;
  selain itu coba `GeocodeRepository(...).geocode(raw, "en"/"id")` →
  `client.weather(lat, lon)`; bila geocode gagal, lempar ulang error cuaca
  **asli**; flag `geocodedViaFallback` menambahkan
  "\nGeocode: Nominatim (OpenStreetMap)" ke output teks.
  Rasional tercatat: fallback ini hanya membantu bila gateway hidup tapi
  geocoder-nya melewatkan tempat itu (mis. desa yang dikenal Nominatim);
  tidak membantu bila gateway sendiri mati, karena cuaca tetap butuh gateway
  (E-16, K1-held).
- Uji: `GeocodeFallbackTest` (6, Robolectric) — fixture live 2026-12-01
  (Jakarta); hasil kosong Nominatim = NOT_FOUND; tanpa gateway memakai
  Nominatim; gateway gagal → Nominatim; keduanya gagal → error Nominatim;
  query kosong gagal tanpa memanggil provider.

### E-13 sholat — C04 lakuapik (CORE-15)
- Baru `core/prayer/PrayerC04Api.kt`: interface `PrayerC04Api`
  (`monthlySchedule(slug, year, month)`, `monthlyUrl(slug, year, month)`)
  diekstrak agar uji dapat memalsukannya; `HttpPrayerC04Api`
  (base `https://raw.githubusercontent.com/lakuapik/jadwalsholatorg/master` —
  **penyimpangan dari URL statically di C-06 §1**: statically 301 ke
  `http://` cleartext, diblokir network security config aplikasi; isi repo
  sama, terverifikasi 200 live 2026-12-01; id provider tetap `c04-statically`),
  `monthlyUrl(slug, year, month)` (bulan zero-padded `%02d`),
  `monthlySchedule(slug, year, month)`; `PrayerC04Json.parseMonthly`
  (DTO: `tanggal`, `imsyak`→imsak, `shubuh`→subuh, `terbit`, `dhuha`,
  `dzuhur`, `ashr`→ashar, `magrib`→maghrib, `isya`; baris kosong subuh+maghrib
  dibuang); `toC04Slug(cityName)` — pecah kata, buang kata pertama hanya bila
  persis `kota`/`kabupaten`/`kab`, gabung ("KOTA JAKARTA"→"jakarta",
  "KAB. BENGKAYANG"→"bengkayang", "Kabanjahe" tetap "kabanjahe" — versi
  `removePrefix` yang naif akan merusaknya); `pickC04Day(days, date)` —
  tanggal persis, bila tidak ada hari yang sama di bulan file (1 Des → 1 Nov),
  bila tidak ada hari terakhir file.
- `PrayerTimesRepository`: konstruktor mendapat `fallbackApi`, `health`, `settings`;
  pemuatan jadwal di `loadDetailed` diekstrak ke `loadSchedule(city, date, httpApi)`
  (urutan manual, BUKAN `ProviderChain`, karena kedua jalur memakai
  cache/parser berbeda + logika bulan lalu): MyQuran dulu (logika cache DAILY
  yang sudah ada di `loadScheduleMyQuran`); saat gagal mencatat
  `health.recordFailure("myquran", "CORE-15", ProviderChain.kindOf(t))`;
  override `"c04-statically"` → langsung ke C04, `"myquran"` → tanpa fallback,
  tak dikenal/kosong → normal; jalur C04 di `loadScheduleC04` (file bulan
  berjalan lalu bulan lalu via `fetchC04Month`, cache STATIC kunci
  `"CORE-15", "schedule-c04", slug, year, "%02d"`, `fetchRaw` via
  `api.monthlyUrl(...)`; mengembalikan null pada kegagalan apa pun kecuali
  `CancellationException` — pemanggil lalu melempar error MyQuran **asli**,
  bukan 404 C04); membangun `PrayerSchedule` dengan `isoDate`/`dateLabel` =
  tanggal data sebenarnya (agar UI dapat menurunkan penanda bulan lalu),
  `sourceProviderId = "c04-statically"`, mencatat
  `health.recordSuccess("c04-statically", "CORE-15")`.
  Pencarian kota TIDAK di-fallback (C04 butuh nama kota dari daftar kota MyQuran).
- `PrayerTimesViewModel`: `PrayerTimesUiState` mendapat `sourceProviderId: String?`
  dan `isPreviousMonthData: Boolean`; cabang sukses menurunkannya dari
  `LocalDate.parse(cached.value.isoDate)` bulan/tahun vs `today()` bulan/tahun.
- `PrayerTimesScreen`: banner WARNING `HariMuStatusBanner` dengan
  `prayer_previous_month_notice` (memakai `scheduleDateLabel` atau
  `scheduleIsoDate`) bila `isPreviousMonthData`; footer atribusi memakai
  `prayer_source_c04` ("Sumber: jadwalsholatorg (cadangan)") bila
  `sourceProviderId == "c04-statically"`, selain itu `prayer_source`.
  String `prayer_source_c04`, `prayer_previous_month_notice` id/en.
- Uji: `PrayerTimesTest` (+7) — fixture file bulanan Semarang Nov 2026 asli
  (3 hari); slug; `pickC04Day`; MyQuran gagal → C04 bulan berjalan; file bulan
  berjalan hilang → bulan lalu dipakai (`isoDate` `2026-11-01`); MyQuran gagal
  + C04 hilang → error asli (kind NETWORK); MyQuran sukses → C04 tidak dipanggil;
  `FakeC04Api` (map `Triple(slug,year,month)` → hari) + `FakePrayerTimesApi`
  diperluas dengan `scheduleFailure`.

**Verifikasi F-13:** run 1 BUILD FAILED 1m 53s (compile: field DTO devapi
`alamat`/`lokasi` bukan `address`/`location`; konstruktor `GeocodeRepository`
butuh named args); setelah perbaikan run 2 **BUILD SUCCESSFUL 6m 45s**,
log `7c-f13-tests2.txt`: `ProviderChainTest` 11/0/0/0, `SchoolFallbackTest`
5/0/0/0, `AreaLookupTest` 12/0/0/0, `GeocodeFallbackTest` 6/0/0/0,
`PrayerTimesTest` 16/0/0/0 — **50/50**. ktlint 0 pada file F-13 setelah
`--format` (awal: `class-signature` 11, `function-signature` 11,
`function-expression-body` 1, `no-unused-imports` 1,
`spacing-between-declarations-with-comments` 1).

## 6. Fallback lapis kedua — E-02/E-04/E-06/E-07 (E-09 DITOLAK)

### E-02 Currency-api (kurs CORE-13)
- Baru `core/ai/CurrencyApiDirectApi.kt`: `HttpCurrencyApiDirectApi`, base
  `https://cdn.jsdelivr.net/npm`,
  `GET @fawazahmed0/currency-api@latest/v1/currencies/{base}.json`,
  `PROVIDER_ID = "currency-api-direct"`, `SERVICE = "Currency-api"`, profil
  `TEXT_SLOW`. Respons didekode sebagai `JsonObject` (kunci base dinamis —
  draf pertama dengan DTO field hardcode salah dan ditulis ulang);
  `CurrencyApiDirectJson.parse` hanya mengambil target yang diminta, melempar
  `IllegalStateException` bila target hilang. Retry/timeout adalah `RetryPolicy`
  factory bersama (maks 2 retry + backoff), bukan diimplementasikan ulang di
  adaptor. Tag `@latest` bergerak harian — `date` dari respons ditampilkan
  ke pengguna.

### E-04 Wiktionary (kamus CORE-14)
- Baru `core/ai/WiktionaryDirectApi.kt`: `HttpWiktionaryDirectApi`, base
  `https://en.wiktionary.org`,
  `GET api/rest_v1/page/definition/{word}`,
  `PROVIDER_ID = "wiktionary-direct"`, `SERVICE = "Wiktionary"`.
  `WiktionaryDirectJson.parse` mendekode `Map<String, List<WiktionaryEntryDto>>`,
  mengutamakan entri bahasa yang diminta, lalu "en", lalu pertama; menghapus
  tag HTML dan mendekode entitas umum (`stripHtml`); tanpa fonetik/audio
  (null — UI sudah menangani null); sumber "Wiktionary (en.wiktionary.org,
  CC BY-SA)". Syarat User-Agent dipenuhi User-Agent sentral factory bersama.

### E-06 Quran Cloud (Qur'an NUS-10)
- Baru `core/nusantara/QuranCloudApi.kt`: interface `QuranCloudApi` +
  `HttpQuranCloudApi`, base `https://api.alquran.cloud`, `SERVICE = "Quran Cloud"`,
  `PROVIDER_ID = "quran-cloud"`,
  `EDITIONS = "quran-uthmani,id.indonesian,en.sahih"`.
  `surahs()` → `GET /v1/surah`; `surah(number)` →
  `GET /v1/surah/{n}/editions/{EDITIONS}` (satu request, 3 edisi). Keduanya
  di-cache STATIC via `ApiCache` bila ada. `QuranCloudJson.parseSurah`
  **memeriksa `identifier` setiap edisi yang dikembalikan dan gagal bila
  tidak cocok** (menjaga jebakan substitusi diam-diam yang terverifikasi);
  edisi Inggris yang dipakai `en.sahih`, bukan Abdel Haleem (tidak tersedia
  di Quran Cloud); menghapus BOM awal (U+FEFF) dari ayah pertama
  `quran-uthmani`; nama/arti dari `SURAH_META` statis (sama seperti fallback
  jsDelivr); tanpa latin/audio.

### E-07 firebaseio (Qur'an NUS-10, daftar saja)
- Baru `core/nusantara/QuranFirebaseApi.kt`: interface `QuranFirebaseApi` +
  `HttpQuranFirebaseApi`, base `https://al-quran-8d642.firebaseio.com`,
  `GET /data.json`, `PROVIDER_ID = "quran-firebaseio"`,
  `SERVICE = "Quran Firebase"`, di-cache STATIC.
  `QuranFirebaseJson.parse`: `nomor` string → int, `type` "mekah"→"Makkiyyah" /
  "madinah"→"Madaniyyah", `translationEn` = `nama` (tanpa nama Inggris di sumber).
  **Hanya daftar surah — tanpa teks ayat — sehingga TIDAK di-wire ke `surah()`**;
  bila detail gagal pada tiga langkah pertama, error asli ditampilkan.

### Wiring lapis kedua
- `QuranRepository` mendapat param `cloudApi`, `firebaseApi`, `settings` dan
  `FUNCTION_ID = "NUS-10"`; rantai `surahs()` = quran-api-id → jsdelivr →
  quran-cloud → quran-firebaseio; rantai `surah()` = quran-api-id → jsdelivr →
  quran-cloud; override via `settings.providerOverride(FUNCTION_ID)` +
  `ProviderChain.applyOverride`. `HariMuApp` me-wire `quran` dengan
  `HttpQuranCloudApi(apiCache)`, `HttpQuranFirebaseApi(apiCache)`, health, settings.
- Tool kurs CORE-13 (`AiCloudTools.kt`): tambah langkah ketiga Currency-api,
  override via `ctx.settings?.providerOverride("CORE-13")`,
  `sourceLabel`/`summary` diperbarui untuk `currency-api-direct`.
  Tool kamus CORE-14: tambah langkah ketiga Wiktionary, override via
  `ctx.settings?.providerOverride("CORE-14")`, `sourceLabel`/`summary`
  diperbarui untuk `wiktionary-direct`.
- Uji: `FallbackAdaptersTest` (+7: Currency-api parse target saja + target
  hilang melempar; Wiktionary parse + strip HTML + preferensi bahasa;
  Quran Cloud parse multi-edisi + menolak substitusi diam-diam; firebaseio
  parse + normalisasi tipe). Baru `QuranFallbackChainTest` (5, Robolectric):
  cloud melayani daftar saat kanonik gagal; firebase melayani daftar saat
  cloud gagal; cloud melayani detail saat kanonik gagal; detail gagal saat
  cloud gagal karena firebase tanpa ayat; override memaksa cloud tanpa
  mencoba kanonik (via `SettingsRepository` asli, override dibersihkan setelahnya).

**Verifikasi lapis kedua:** run 1 BUILD FAILED 1m 27s (compile
`QuranCloudApi.kt:114` `sorted()` pada `Set<Int?>`); diperbaiki ke
`filterNotNull().sorted()` + `number = verseNumber` (non-null). Run 2
**BUILD SUCCESSFUL 3m 12s**, log `7c-layer2-tests2.txt`:
`FallbackAdaptersTest` 12/0/0/0, `QuranFallbackChainTest` 5/0/0/0,
`ProviderChainTest` 11/0/0/0 — **28/28**. ktlint 0 pada file lapis kedua
setelah `--format` (awal: `class-signature` 12, `argument-list-wrapping` 5,
`import-ordering` 1 di `HariMuApp.kt`).

### E-09 BigDataCloud — DITOLAK 7C (jangan diimplementasikan)
`https://api.bigdatacloud.net/data/reverse-geocode-client?...` → **402 +
"this endpoint does not support server-side operations... your ip address...
is now banned"**; URL docs `https://www.bigdatacloud.com/docs/api/free-api` → 404.
Hasil yang disetujui batch: kirim Nominatim saja. Kontrak C-06 diperbarui
(v1.2): Geocode Fallback 2: BigDataCloud **TIDAK DIIMPLEMENTASI (7C)**.

## 7. Fitur baru A-07/A-08/A-09 (ditarik maju dari Wave 3)

Semua mengikuti pola Wikipedia 7B (`DiscoveryApis.kt`: interface +
`Http*Api` via `HarimuHttp.getText` + objek `*Json` parser + DTO
`@Serializable`, batas 2 MB, tanpa hasil yang dikarang) + tool di
`DiscoveryTools.kt` + baris katalog di `./02-KATALOG-FITUR.md` (repo root).

### A-07 Sepak Bola Jerman — OpenLigaDB (CORE-22)
- `FootballMatch(homeTeam, awayTeam, homeScore, awayScore, isFinished, matchDateTime, groupName, leagueName)`;
  `OpenLigaDbApi.matches(league, season, matchday)`; `HttpOpenLigaDbApi`
  (base `https://api.openligadb.de`, `GET getmatchdata/{league}/{season}/{matchday}`,
  `LEAGUES = {bl1, bl2, bl3}`); `OpenLigaDbJson.parse` — skor akhir diambil
  dari `matchResults` bernama "Endergebnis" (bukan "Halbzeitergebnis").
- Tool CORE-22: param liga (dropdown bl1/bl2/bl3, default bl1), musim
  (dropdown 2023/2024/2025, default 2025), pekan (slider 1–34, default 1);
  output teks + file, sumber "OpenLigaDB (api.openligadb.de, ODbL)",
  tanggal diformat "24 Agu 2024 15:30" via `formatMatchDateTime`.
  Batas: **khusus liga Jerman** — cakupan liga lain tidak diverifikasi.
- Uji: `DiscoveryApiTest.openLigaDbParsesRealMatchday` (fixture respons live
  bl1/2024/1: Augsburg–Bremen 2–2 selesai + Dortmund–Frankfurt belum main).

### A-08 Formula 1 — Jolpica (CORE-23)
- `F1Race(round, raceName, date, time, circuitName, locality, country)`;
  `F1Result(position, driverName, driverCode, constructorName, grid, laps, status, points)`;
  `JolpicaApi.schedule(season)` + `results(season, round)`; `HttpJolpicaApi`
  (base `https://api.jolpi.ca`, `GET ergast/f1/{season}.json` dan
  `ergast/f1/{season}/{round}/results.json`); `JolpicaJson.parseSchedule` /
  `parseResults` (DTO dengan `@SerialName` untuk kunci PascalCase `MRData`/
  `RaceTable`/`Races`/`Circuit`/`Results`/`Driver`/`Constructor`/`Location`;
  `code` diambil dari dalam `Driver`).
  **Ergast asli sudah tutup (404, akhir 2024) — jangan pernah pakai Ergast.**
- Tool CORE-23: param musim (dropdown 2023/2024/2025, default 2025), seri
  (dropdown "all" + 1–24, default "all"); "all" → jadwal musim (24 balapan),
  satu seri → balapan + hasil lengkap (posisi, pembalap, konstruktor, grid,
  lap, status, poin); sumber "Jolpica (api.jolpi.ca, Ergast-compatible)".
  Batas: tanpa kualifikasi/lap tercepat.
- Uji: `DiscoveryApiTest.jolpicaParsesSchedule` + `jolpicaParsesResults`
  (fixture respons live 2024.json + 2024/1/results.json: Bahrain, P1 Max
  Verstappen VER Red Bull 26 pts, P2 Sergio Pérez 18 pts).
- **Verifikasi A-07/A-08:** run 1 BUILD FAILED 2m 8s — BUKAN kode A-07/A-08:
  `ToolRegistry.kt` masih mereferensikan `stubVideoTools`/`stubAudioTools`/
  `stubImageTools` dari `CatalogMediaStubs.kt` yang dihapus di F-14 (grep
  referensi F-14 melewatkannya — lihat §9). Setelah koreksi, run 2
  **BUILD SUCCESSFUL 3m 19s**, log `7c-a78-tests2.txt`:
  `DiscoveryApiTest` 17/0/0/0, `ToolRegistryTest` 4/0/0/0 — **21/21**.

### A-09 Radio Internet — Radio Browser (CORE-24)
- `RadioStation(stationUuid, name, streamUrl, homepage, favicon, tags, country, language, votes, bitrate, codec, clickCount)`;
  `RadioBrowserApi.search(query, limit)` + `topVoted(limit)`;
  `HttpRadioBrowserApi` — host mirror `de1`/`de2`/`nl1.api.radio-browser.info`
  dicoba satu per satu lewat `ProviderChain` (langkah per host, id
  `radio-browser-de1` dst, tanpa `ProviderHealthRecorder`); host `www`
  mengembalikan HTML SPA sehingga tidak pernah dipakai;
  `GET json/stations/search?name=&hidebroken=true&order=votes&reverse=true&limit=`
  dan `GET json/stations/topvote/{limit}`; `RadioBrowserJson.parse`
  (melewati stasiun tanpa nama/`url_resolved` — tidak bisa diputar).
- Baru `RadioViewModel.kt`: state (query, stations, isLoading, error, loaded,
  showingTopVoted, playingStation, isPlaying); `loadTopVoted()`,
  `search()` (kueri kosong → kembali ke terpopuler), `selectStation()`,
  `setPlaying()`, `stop()`; error via `HarimuHttpException.userMessage`.
- Baru `RadioScreen.kt`: `UtilityScreenScaffold` + `UtilityHeroBanner` +
  `UtilitySearchBar` (pencarian lewat `onSearch`) + kartu "Sedang diputar"
  (nama, detail, tombol jeda/putar + berhenti, testTag
  `radio_play_pause_button`/`radio_stop_button`) + daftar stasiun (baris
  dapat diklik, tombol putar per baris) + `UtilityLoadingCard` /
  `UtilityErrorCard` (retry) / `UtilityEmptyState` + footer atribusi
  "Radio Browser (radio-browser.info)". Pemutaran: ExoPlayer dibuat di layar
  mengikuti `playingStation` (`remember(playingStation)` + `DisposableEffect`
  release, pola yang sama dengan `AudioResultPreview`), `MediaItem.fromUri`
  URL stream, `playWhenReady = true`, listener → `vm.setPlaying()`.
  Aksesibilitas (G-08): tombol putar/jeda/berhenti dengan contentDescription.
  **Tanpa unduhan** — stream langsung saja.
- Wiring layar khusus: `DedicatedScreenRoute.RADIO` (baru) +
  `RadioRoute` (`@Serializable data object`) + case navigasi di
  `MainActivity.navigateToStudio` + `composable<RadioRoute>`; tool CORE-24
  sebagai `DedicatedTool` (id CORE-24, grup CORE, ikon Radio, route RADIO,
  requiresNetwork true).
- Uji: `DiscoveryApiTest.radioBrowserParsesRealTopVotedResponse` (fixture
  respons live topvote: Prambors FM valid + stasiun rusak tanpa
  `url_resolved` dilewati) + `core24IsRegistered`.
- **Verifikasi A-09:** run 1 BUILD FAILED 1m 47s (compile: `FallbackStep`
  butuh import sendiri — kelas top-level terpisah dari `ProviderChain`);
  setelah perbaikan run 2 **BUILD SUCCESSFUL 4m 14s**, log
  `7c-a9-tests2.txt`: `DiscoveryApiTest` 19/0/0/0, `ToolRegistryTest`
  4/0/0/0, `HomeCatalogDiscoveryTest` 6/0/0/0 — **29/29**.

### Sinkronisasi jumlah tool (188 → 191)
- `02-KATALOG-FITUR.md`: baris CORE-22/23/24 ditambahkan.
- `SKILL.md` (repo root): 188 → 191 (deskripsi baris 3 + §1 baris 9).
- Uji hitungan diperbarui 188→190 (A-07/A-08) lalu 190→191 (A-09):
  `ToolRegistryTest` (total + CORE 21→23→24 + rentang id CORE 1..21→1..24 +
  nama test), `HomeCatalogDiscoveryTest` (total + jumlah section + teks UI
  "190"→"191"), `ComponentPreviews` (subtitle "188 tools"→"191 tools"),
  `NusantaraPhase2Test`, `AudioForgeBatch1Test`, `AudioForgeBatch2Test`,
  `MediaEngineTest`, `VideoForgeBatch1Test`, `VideoForgeBatch2AndEditorTest`
  (`assertEquals(188, ToolRegistry.allTools.size)` → 191).

## 8. Wave-2 fixes

### R-18 — kejujuran kegagalan parsial gempa (NUS-01) — SELESAI
- `EarthquakeSnapshot` mendapat `recentFeedFailed: Boolean = false`,
  `feltFeedFailed: Boolean = false`. `GempaRepository.load()` mengatur flag
  saat catch; `loadDetailed()` memakai hasil `runCatching`
  (`recentOutcome.isFailure` / `feltOutcome.isFailure`).
- `EarthquakeScreen.kt`: banner WARNING (`HariMuStatusBanner`,
  `StatusTone.WARNING`) dengan string baru `earthquake_recent_failed`
  ("Daftar gempa terkini gagal dimuat. Yang tampil hanya gempa terbaru,
  bukan daftar lengkap.") dan `earthquake_felt_failed` ("Daftar gempa
  dirasakan gagal dimuat.").
- `NusantaraTest.kt` diperkuat: `repositoryFallsBackWhenRecentFeedFails` kini
  mengassert `recentFeedFailed=true`, `feltFeedFailed=false`; baru
  `repositoryMarksFeltFeedFailure` dengan `FakeEarthquakeApi(feltFails=true)`.

### C-06 — detail surah Qur'an di-cache — SELESAI
- `HttpQuranApi` kini menerima param `cache: ApiCache?`; `surah(number)`
  di-cache STATIC (30 hari) via `ApiCache` kunci
  `"NUS-10", "surah-kanonik", number.toString()` bila cache ada, selain itu
  unduhan langsung seperti dulu. `HariMuApp` me-wire `api = HttpQuranApi(apiCache)`.
- Uji di `RepositoryCacheTest`: `quranSurahDetailServedFromStaticCacheWithoutNetwork`
  men-seed entri STATIC via `putRaw` dan memakai base URL
  `https://offline.invalid` untuk membuktikan jaringan tidak disentuh;
  mengassert nama/terjemahan/teks ayat.

### B-03 — pemilih edisi terjemah Qur'an — SELESAI
- `QuranFallbackApi.kt`: tambah `QuranTranslationEdition(id, fileName, author, language)`;
  `translationEditions()` mengambil indeks dari
  `EDITIONS_INDEX_URL = "https://cdn.jsdelivr.net/gh/fawazahmed0/quran-api@1/editions.json"`
  (**indeks ada di root repo, BUKAN di bawah `editions/`** —
  `.../editions/editions.json` → 404, terverifikasi), di-cache STATIC;
  `CURATED_EDITION_IDS` = 14 id (semua 6 Indonesia + 8 Inggris populer:
  `eng_abdelhaleem`, `eng_abdullahyusufal`, `eng_mohammedmarmadu`,
  `eng_mustafakhattabg`, `eng_muhammadtaqiudd`, `eng_muhammadasad`,
  `eng_ahmedali`, `eng_maududi`); `QuranEditionsJson.parse` (diekstrak agar
  dapat diuji) hanya memetakan id kurasi, `language` "Indonesian"→"id" /
  "English"→"en", `fileName = name + ".json"`.
  `surahWithEdition(number, edition)` hanya mengganti slot bahasa yang
  dipilih (slot lain tetap default Kemenag/Abdel Haleem); `buildDetail`
  diekstrak dan `surah()` direfaktor ke atasnya.
- `QuranRepository`: tambah `translationEditions(): Result<List<QuranTranslationEdition>>`
  dan `surahWithEdition(number, edition): Result<QuranSurahDetail>`
  (rantai `ProviderChain` satu langkah hanya jsDelivr; gagal jujur bila
  `fallbackApi` null).
- `QuranViewModel`: state tambah `translationEditions`, `isLoadingEditions`,
  `editionsError`, `selectedEdition`; `loadEditions(isEnglish)` memuat sekali;
  `selectEdition(edition?, isEnglish)` memuat ulang detail via `surah` atau
  `surahWithEdition`; `closeSurah()` membersihkan `selectedEdition`.
- `QuranScreen.kt`: tambah composable `QuranEditionPicker`
  (`@OptIn(ExperimentalLayoutApi::class)`, `FlowRow` berisi `FilterChip`,
  toggle, loading, error, baris edisi aktif, testTag `quran_editions_toggle`,
  `quran_edition_default`, `quran_edition_{id}`), ditempatkan sebagai item
  `detail-editions` sebelum ayat, `editionsExpanded` via `rememberSaveable`,
  lazy load saat pertama dibuka; `sourceNote` diperluas untuk `quran-cloud`
  dan `quran-firebaseio`. String `quran_editions_*` id/en (judul, catatan
  yang menjelaskan batasan jalur fallback — tanpa transliterasi/audio di
  jalur ini, pilih/tutup, default, format aktif).
- Uji: `FallbackAdaptersTest.quranEditionsIndexParsesCuratedListOnly`
  (3 dari 5 entri lolos, Arab/Prancis dikecualikan);
  `RepositoryCacheTest.quranSurahWithEditionReplacesOnlyChosenLanguageSlot`
  (men-seed 4 file edisi ke `FakeApiCacheDao`, mengassert Yusuf Ali EN
  menggantikan, ID tetap Kemenag, latin kosong).

### B-05 — verifikasi saja, sudah selesai sebelum 7C
Layar pahlawan/gunung sudah memiliki `UtilitySearchBar` yang terikat ke
`vm::onQueryChange` dan daftar me-render `state.visible`. Tidak ada yang
diubah; dicatat sebagai sudah diimplementasikan.

### R-14 — penanda bulan lalu — SELESAI (bersama E-13)
Lihat §5 E-13: banner peringatan + `isPreviousMonthData` +
`sourceProviderId = "c04-statically"` + footer `prayer_source_c04`.

### C-07 — dokumentasi bertahap
Penyelesaian penuh tertahan oleh E-15/E-16 yang K-held (K3/K1 — hanya owner
yang memutuskan). Tidak ada pekerjaan C-07 lebih lanjut di 7C; dicatat di
sini agar Fase 8 tidak mengira C-07 selesai.

### G-06 — penanda bahasa + hasil terjemah — SELESAI
- Baru `englishContentMarker(isEnglish)` di `DiscoveryTools.kt` —
  mengembalikan null bila UI berbahasa Inggris, selain itu
  "Konten berbahasa Inggris (EN). Terjemahkan dengan tool Terjemah AI (CORE-11)."
  Ditambahkan ke tool Wikipedia bila `language == "en"` dan ke tool Inspirasi
  (semua sumbernya EN).
- `TriviaScreen.kt`: tambah banner INFO `HariMuStatusBanner` dengan string
  baru `trivia_english_note` ("Soal berbahasa Inggris (EN). Terjemahkan dengan
  tool Terjemah AI (CORE-11).") bila `!isEnglish` dan soal sudah dimuat.
  Tanpa terjemahan otomatis — pengguna yang memilih.

### G-05 — onboarding gateway + mode tanpa gateway — SEBAGIAN
Deskripsi CORE-13 dan CORE-14 diperbarui dengan "Works without a gateway
(direct fallback)" / "Tetap berfungsi tanpa gateway (fallback langsung)".
UI pengaturan URL gateway sudah ada di `SettingsScreen.kt` (`gatewayUrl`,
`isValidAiGatewayInput`); tidak ada kartu onboarding Beranda/Pengaturan baru
yang dibangun. Sisa: kartu onboarding — untuk Fase 8/Agent 14 bila diputuskan.

### G-04 — state error yang membedakan penyebab + "coba provider lain" — SEBAGIAN
Error sudah bertipe dan membedakan penyebab — `AiException.userMessage`
(`ai_not_configured`, `quota_exceeded`, `rate_limited`,
`provider_not_configured`, `unauthorized`, generik R-22),
`HarimuHttpException` kinds, `NusantaraException.userMessage`;
"coba provider lain" tersedia lewat pemilih override di kartu diagnostik
(F-11). Tombol "coba provider lain" per-tool belum ditambahkan di ToolScreen
— `ToolProgress.Failed` hanya membawa `String`, tanpa aksi terstruktur.
Sisa: aksi terstruktur pada `ToolProgress.Failed` — untuk Fase 8.

**Verifikasi Wave-2:** run bertarget **BUILD SUCCESSFUL 3m 55s**,
log `7c-wave2-tests.txt`: `NusantaraTest` 11/0/0/0, `RepositoryCacheTest`
5/0/0/0, `FallbackAdaptersTest` 13/0/0/0, `QuranFallbackChainTest` 5/0/0/0
— **34/34**. ktlint 0 pada file Wave-2 setelah `--format` (awal:
`class-signature` 8, `function-signature` 4).
Catatan: hitungan run bertarget tumpang tindih antar run (mis.
`ProviderChainTest`, `FallbackAdaptersTest` muncul di beberapa run) —
jangan dijumlahkan sebagai total unik; total penuh harus dari run penuh §10.

## 9. F-14 — cleanup

- Verifikasi tidak ada duplikasi konstruksi `Json {` di objek `*Json`: grep
  `Json {` di `core/` hanya menunjukkan deklarasi objek `*Json` ditambah tiga
  instance privat yang sah (`BackupEngine.kt:71`, `CloudCredentialStore.kt:23`,
  `CloudUploader.kt:42` dengan `ignoreUnknownKeys = true`). `NusantaraHttp`
  dipertahankan sebagai facade tipis — masih permukaan panggilan semua API
  Nusantara; menghapusnya akan jadi churn mekanis di ~13 file tanpa nilai
  pengguna. Unifikasi parser R-26 sebagian besar sudah dikerjakan 7A
  (instance `Json` bersama + `decode`).
- **R-09 — SELESAI:** `CatalogMediaStubs.kt` (14 baris, `stubVideoTools()`/
  `stubAudioTools()`/`stubImageTools()` semuanya mengembalikan `emptyList()`,
  komentar mengklaim stub FASE 11) dihapus dengan `rm`; `git status`
  menunjukkan `D app/src/main/java/com/harimu/app/feature/tools/CatalogMediaStubs.kt`.
  Dapat dipulihkan dari git bila perlu.
- **Koreksi F-14 (ditemukan saat verifikasi A-07/A-08):** grep referensi
  F-14 melewatkan bahwa `ToolRegistry.kt` mengimpor dan memanggil ketiga
  fungsi stub itu (`requestedTools`). Karena ketiganya mengembalikan
  `emptyList()`, koreksinya adalah menghapus tiga import + tiga call site
  dari `ToolRegistry.kt` — total registry tidak berubah (tetap 191 setelah
  A-07/A-08/A-09). Pelajaran: grep penghapusan file harus mencakup seluruh
  `app/src` termasuk import, dan compile penuh adalah penangkap terakhir.

## 10. Verifikasi

### Run bertarget (7C, semua hijau)
| Run | Log | Hasil |
|---|---|---|
| F-12 WorkManager | `7c-f12-tests5.txt` | 11/11 (9 + 2) |
| F-13 fallback | `7c-f13-tests2.txt` | 50/50 (11+5+12+6+16) |
| Lapis kedua | `7c-layer2-tests2.txt` | 28/28 (12+5+11) |
| Wave-2 | `7c-wave2-tests.txt` | 34/34 (11+5+13+5) |
| A-07/A-08 | `7c-a78-tests2.txt` | 21/21 (17+4) |
| A-09 | `7c-a9-tests2.txt` | 29/29 (19+4+6) |
| F-11 compile | `7c-f11-compile.txt` | `compileDebugKotlin` BUILD SUCCESSFUL 1m 43s |

### Verifikasi akhir (wajib)
- Full `:app:testDebugUnitTest`: run 1 **BUILD FAILED 34m 52s**,
  log `7c-full-tests.txt`: **TOTAL 505, FAILURES 2, ERRORS 0** —
  (1) `VideoForgeBatch2AndEditorTest:141` `expected:<21> but was:<24>`:
  asersi hitungan grup CORE yang terlewat saat sinkronisasi 188→191
  (grep "188" tidak menangkap asersi `21`); diperbaiki 21→24.
  (2) `NusantaraAndUtilitiesUiTest.prayerTimesShowsPresetsScheduleHighlightAndErrorRetry:265`:
  banner bulan lalu (R-14) menambah satu item sebelum kartu jadwal sehingga
  pada h640dp tombol salin berada di bawah lipatan dan baru ter-composed
  setelah scroll — diadaptasi memakai pola file itu sendiri
  (`scrollUntilTag`, sama seperti banner stale): asersi tetap sama, tidak
  ada yang dilemahkan. Perbaikan terverifikasi terisolasi 14/14
  (`NusantaraAndUtilitiesUiTest` 9/9 + `VideoForgeBatch2AndEditorTest` 5/5),
  log `7c-fix-tests2.txt`. Run 2 (tree final) **terbunuh restart runtime
  ~25 menit setelah mulai** (log `7c-full-tests2.txt` hanya berisi baris awal
  Gradle, tanpa BUILD/EXIT; hasil tak diketahui — diulang sebagai run 3).
  Run 3 (tree final): **BUILD SUCCESSFUL 30m 39s**, log `7c-full-tests3.txt`:
  **TOTAL 505, FAILURES 0, ERRORS 0, SKIPPED 0** (58 kelas test, dihitung dari
  XML segera setelah run — sebelum run lain menimpanya).
- ktlint: **0 pelanggaran** pada 66 file 7C (65 file 7C + `NusantaraAndUtilitiesUiTest.kt`
  dari perbaikan run-1; daftar di `/tmp/7c-ktlint-files.txt`;
  log akhir `7c-ktlint3.txt`) + 0 pada `VideoForgeBatch2AndEditorTest.kt`
  (perbaikan run-1). Pelanggaran yang
  ditemukan selama 7C semuanya di file baru A-07/A-08/A-09 + 2
  `function-signature` di `SettingsRepository.kt` (F-11); diperbaiki dengan
  `--format` + perbaikan manual 3 baris >120 kolom.
- `:app:lintDebug`: **BUILD SUCCESSFUL 7m 27s**, log `7c-lint.txt`:
  **0 error, 322 warning** (7B: 318 — naik 4 dari kode baru; syarat 0 error terpenuhi).
- `:app:assembleDebug`: **BUILD SUCCESSFUL 2m 24s**, log `7c-assemble.txt`:
  APK `app-debug.apk` **179.759.233 byte** (+23.356 byte vs 7B).
- Gateway: tidak disentuh 7C (tidak ada typecheck/vitest).

## 11. File yang diubah/dibuat (7C)

### Dokumen
- `docs/public-api-expansion/06-INTEGRATION-CONTRACTS.md` (v1.1 C-15-A, v1.2:
  Kamus Fallback 2 dikoreksi ke REST Wiktionary; Qur'an Fallback 3
  diklarifikasi darurat-daftar-saja; Geocode Fallback 2: BigDataCloud TIDAK
  DIIMPLEMENTASI (7C); Sholat Fallback 1 dikoreksi ke raw.githubusercontent.com;
  tabel status + bukti §6 diperluas dengan verifikasi live 7C).
- `docs/public-api-expansion/07C-IMPLEMENTATION.md` (dokumen ini).

### Main baru (12)
`core/cloud/UploadWorker.kt`, `core/nusantara/DevapiSchoolApi.kt`,
`core/area/VanmasonAreaApi.kt`, `core/ai/GeocodeApi.kt`,
`core/prayer/PrayerC04Api.kt`, `core/ai/CurrencyApiDirectApi.kt`,
`core/ai/WiktionaryDirectApi.kt`, `core/nusantara/QuranCloudApi.kt`,
`core/nusantara/QuranFirebaseApi.kt`, `feature/settings/ApiDiagnosticsCard.kt`,
`feature/tools/RadioScreen.kt`, `feature/tools/RadioViewModel.kt`.

### Main dihapus (1)
`feature/tools/CatalogMediaStubs.kt` (R-09; lihat koreksi §9).

### Main diubah
`core/cloud/UploadQueue.kt`, `core/cloud/CloudUploader.kt`, `HariMuApp.kt`,
`MainActivity.kt`, `core/ai/AiClient.kt`, `core/area/AreaLookupRepository.kt`,
`core/data/SettingsRepository.kt`, `core/design/ComponentPreviews.kt`,
`core/discovery/DiscoveryApis.kt`, `core/jobs/ToolJobWorker.kt`,
`core/network/ApiCache.kt`, `core/network/ProviderChain.kt`,
`core/network/ProviderHealthRecorder.kt`,
`core/nusantara/GempaRepository.kt`, `core/nusantara/QuranApi.kt`,
`core/nusantara/QuranFallbackApi.kt`, `core/nusantara/QuranRepository.kt`,
`core/nusantara/SchoolRepository.kt`, `core/prayer/PrayerTimesRepository.kt`,
`core/toolapi/ToolModels.kt`, `core/toolapi/ToolRegistry.kt`,
`feature/history/HistoryScreen.kt`,
`feature/nusantara/EarthquakeScreen.kt`,
`feature/nusantara/QuranScreen.kt`, `feature/nusantara/QuranViewModel.kt`,
`feature/prayer/PrayerTimesScreen.kt`,
`feature/prayer/PrayerTimesViewModel.kt`,
`feature/settings/CloudConnectionsCard.kt`,
`feature/settings/SettingsScreen.kt`, `feature/tools/AiCloudTools.kt`,
`feature/tools/DiscoveryTools.kt`, `feature/tools/TriviaScreen.kt`,
`feature/toolscreen/ToolResultExportHandlers.kt`,
`feature/toolscreen/ToolViewModel.kt`,
`res/values/strings.xml`, `res/values-en/strings.xml`,
`02-KATALOG-FITUR.md` (repo root), `SKILL.md` (repo root, 188→191).

### Test baru (4)
`UploadQueueWorkManagerTest.kt`, `SchoolFallbackTest.kt`,
`GeocodeFallbackTest.kt`, `QuranFallbackChainTest.kt`.

### Test diubah
`ProviderChainTest.kt`, `AreaLookupTest.kt`, `PrayerTimesTest.kt`,
`FallbackAdaptersTest.kt`, `NusantaraTest.kt`, `RepositoryCacheTest.kt`,
`DiscoveryApiTest.kt`, `ToolRegistryTest.kt`, `HomeCatalogDiscoveryTest.kt`,
`NusantaraPhase2Test.kt`, `AudioForgeBatch1Test.kt`, `AudioForgeBatch2Test.kt`,
`MediaEngineTest.kt`, `VideoForgeBatch1Test.kt`,
`VideoForgeBatch2AndEditorTest.kt`.
(`UploadQueueRecoveryTest.kt` tidak disentuh dan tetap lolos.)

## 12. Batasan yang diketahui

1. **E-09 BigDataCloud ditolak** — rantai geocode berhenti di Nominatim
   (lihat §6). Bila owner menginginkan geocode lapis kedua, perlu provider
   lain yang terverifikasi (bukan BigDataCloud).
2. **E-13 C04 hanya cadangan luring** — file bulan berjalan/bulan lalu dari
   GitHub mentah; bila keduanya hilang, error MyQuran asli ditampilkan.
   Pencarian kota tidak di-fallback (butuh daftar kota MyQuran). Slug
   `jakarta` (tanpa arah mata angin) tidak ada — hanya jakarta
   barat/pusat/selatan/timur/utara.
3. **E-07 firebaseio hanya daftar surah** — detail ayat tidak di-fallback
   ke firebaseio; bila tiga langkah detail gagal, error asli ditampilkan.
4. **E-06 Quran Cloud: edisi Inggris `en.sahih`, bukan Abdel Haleem**
   (tidak tersedia di Quran Cloud); `identifier` setiap edisi diperiksa
   untuk menjaga jebakan substitusi diam-diam.
5. **E-02 Currency-api tag `@latest` bergerak harian** — `date` respons
   ditampilkan ke pengguna.
6. **E-10 devapi.id mengabaikan param `page`** — fallback hanya dipakai
   di page 1; tanpa total di respons (`hasMore` false).
7. **E-08 Nominatim 1 req/detik, butuh User-Agent** — throttle sudah di
   `NetworkPolicy`; fallback geocode hanya membantu bila gateway hidup tapi
   geocoder-nya melewatkan tempat itu (E-16 K1-held).
8. **G-04 sebagian** — tombol "coba provider lain" per-tool belum ada
   (`ToolProgress.Failed` hanya membawa `String`); override tersedia lewat
   kartu diagnostik.
9. **G-05 sebagian** — kartu onboarding gateway baru tidak dibangun.
10. **C-07 bertahap** — penyelesaian penuh tertahan E-15/E-16 (K-held).
11. **F-12 batasan duplikasi** — didokumentasikan di adendum C-15-A;
    `recoverStaleRunning()` tetap ada sampai uji Fase 13 "proses mati saat
    RUNNING" lolos.
12. **A-07 hanya liga Jerman** (bl1/bl2/bl3); **A-08 tanpa kualifikasi/lap
    tercepat**; **A-09 kualitas stream tergantung stasiun**; host `www`
    Radio Browser tidak dipakai (HTML SPA).
13. **Total 450 (7B) tidak dapat dihitung ulang dari file hasil test**
    karena run terakhir menimpa folder hasilnya — caveat yang sama berlaku
    untuk hitungan run penuh 7C: angka diambil dari log run penuh itu sendiri
    (lihat §10), bukan dari XML setelah run bertarget berikutnya.
14. **Tidak ada instrumented test yang dijalankan lokal** (tanpa emulator/KVM)
    — CI/Fase 17.

## 13. Penerapan skill repo (instruksi pemilik 2026-12-01 04:44 WIB)

Skill yang dibaca dan diterapkan sebelum menulis kode: root
`harimu-android-dev` (`SKILL.md` repo root), `android-testing`,
`api-and-interface-design`, `antislop` (mode non-interactive default →
`during`; hard gate R-02 tanpa em dash, R-17 tanpa statistik palsu, R-26
tanpa kontrol mati, R-27 tiga state UI, R-35 verifikasi sebelum serah),
`cloudflare-worker-dev` + `workers-development` (gateway tidak disentuh,
skill dibaca sebagai persiapan). **Tidak pernah memakai `api-endpoint-creator`
(dikarantina).** Tidak ada konflik skill vs dokumen Fase 6/batch yang
ditemukan di 7C.

**Penyimpangan proses (dicatat):** pengumuman antislop dibuat terlambat
(setelah edit dokumen C-15, sebelum edit kode) — bukan sebelum pekerjaan
dimulai seperti yang diinstruksikan skill.

## 14. Serahan ke Fase 8

1. **Kamus v2 (F-10) masih ditahan** (G-4, dari 7B): rilis hanya bersamaan
   gateway + APK; Agent 17 harus mengonfirmasi tidak ada APK lama di lapangan.
2. **Item terbuka untuk Agent 0 / owner:** A-15/A-16/A-17 (menunggu keputusan
   wave Agent 0); K1–K5 (hanya owner yang memutuskan); P2; E-14 (ditolak Fase 4).
3. **G-04/G-05 sebagian** (§12 butir 8–9): aksi terstruktur pada
   `ToolProgress.Failed` + kartu onboarding gateway.
4. **C-07 bertahap** — butuh keputusan E-15/E-16 (K-held).
5. **`requiresUploadConsent` default true** — sudah diverifikasi koordinator:
   default true mempertahankan perilaku gate yang sudah ada; tool langsung
   opt-out false; **Agent 14 agar mencatat keputusan ini di `docs/DECISIONS.md`**.
6. **`ToolJobWorker` kini meneruskan `apiCache` + `providerHealth` ke
   `ToolContext`** (perbaikan konsistensi F-11) — Fase 8 tidak perlu mengulang.
7. **E-09 ditolak** — jangan coba lagi tanpa verifikasi provider baru.
8. **Fixture respons live** (devapi, C04, editions, E-07, Quran Cloud,
   OpenLigaDB, Jolpica) ada di `/tmp` (tmpfs, hilang saat restart VM) —
   bentuk kuncinya tercatat di dokumen ini (§5–§7) dan di fixture test.
9. **Log run 7C:** `~/workspace/harimu-local-logs/7c-*.txt`
   (f12-tests5, f13-tests2, layer2-tests2, wave2-tests, a78-tests2,
   a9-tests2, f11-compile, ktlint, ktlint-format, ktlint2, ktlint3,
   full-tests (run 1: 505 total 2 gagal), full-tests2 (run 2: terbunuh
   restart runtime, tak selesai), full-tests3 (run 3: 505/505 hijau),
   fix-tests2 (perbaikan run-1 terisolasi 14/14), lint, assemble — lihat §10).
