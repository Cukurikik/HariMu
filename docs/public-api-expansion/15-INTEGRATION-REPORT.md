# FASE 15 — INTEGRATION REVIEW — LAPORAN

> **Tanggal:** 2026-12-02 · **Agent:** 15 (Integration Engineer) · **Ruang lingkup:** `Big_Task.md` Fase 15
> **Dokumen yang dibaca:** `Big_Task.md` (Fase 15 + Execution Order), `00-OWNER-DECISIONS.md`,
> `00-PHASE7-BATCHES.md` (G-1..G-8), `06-ARCHITECTURE-DECISIONS.md` (ADR-06-01…14),
> `06-INTEGRATION-CONTRACTS.md` v1.3, `13-IMPLEMENTATION.md`, `14-IMPLEMENTATION.md`,
> `14-DOCUMENTATION-REVIEW.md`, `docs/DECISIONS.md` butir 32–37, `02-KATALOG-FITUR.md`,
> `SKILL.md` §1.
> **Skill repo yang dipakai:** root `harimu-android-dev`, `api-and-interface-design`,
> `android-data-persistence`, `android-background-work`, `dependency-conflict-resolver`,
> `android-navigation-deeplinks`. `api-endpoint-creator` TIDAK PERNAH dipakai (dikarantina).
> **Tidak ada kode produksi yang diubah** (0 file `.kt`); **tidak ada push** (koordinator yang
> menangani); **tidak ada pembacaan log CI**. Semua klaim file:line di bawah dicek ulang di
> disk pada 2026-12-02. `scripts/check-secrets.sh` — **OK, exit 0** (dijalankan koordinator
> review di akhir).

## 1. Ringkasan eksekutif

Fase 15 memeriksa integrasi seluruh pekerjaan Fase 7A–13 terhadap arsitektur Fase 6
(14 ADR, kontrak C-01…C-16), gate G-1…G-8, dan keputusan owner K1/K3/K4 — langsung
dari kode, bukan dari klaim dokumen.

**Hasil: TIDAK ADA konflik integrasi yang memblokir rilis. 0 CRITICAL, 0 HIGH, 0 MEDIUM.**

| Klasifikasi | Jumlah | Keterangan |
|---|---|---|
| CRITICAL | 0 | — |
| HIGH | 0 | — |
| MEDIUM | 0 | — |
| LOW | 6 | U-07 (bypass `openTool`, jinak), A5-B23, A5-B29, dependency locking, §11 design-system, status katalog CORE-11 |
| INFORMATIONAL | 6 | Idempotensi per-call, id provider C04, `Json` lokal, fasad NusantaraHttp, URL gateway tertunda, check-run gateway |

Temuan LOW semuanya adalah utang yang diketahui + terdokumentasi, atau polish UI — tidak
satupun mengubah perilaku integrasi, tidak satupun membutuhkan perbaikan sebelum Fase 16.
Dua koreksi faktual terhadap handover Fase 14: (a) Two-Pane ≥840dp di `ToolScreen` ternyata
**sudah diimplementasikan** (bukan butir terbuka); (b) klaim "11 file _work/" sudah dikoreksi
koordinator menjadi 10 file — laporan ini memakai angka yang dikoreksi.

**Angka yang diverifikasi ulang dari kode (bukan dari dokumen):** registry **191 tool**
(181 `id = "…"` + 10 `AliasTool`, dikurangi 1 false positive `aliasOfId`), **0 ID duplikat**,
grup **24/30/28/47/21/28/13**, **579 `@Test`**, **0 `@Ignore`**, **0 `.collectAsState()`** di
`app/src/main`, **0 kemunculan `api.open-meteo.com`** di `app/src/main`, **0 `OkHttpClient.Builder`**
di luar factory, **0 Retrofit/Ktor**, **13 opt-out consent** + **10 destinasi wajib-consent**.

## 2. Temuan

### 2.1 LOW — U-07: jalur Regions → Cuaca melewati `openTool` (jinak, tapi pola rapuh)

- **Lokasi:** `app/src/main/java/com/harimu/app/MainActivity.kt:595`
  (`onOpenWeather = { adm4 -> navController.navigate(BmkgWeatherRoute(initialAdm4 = adm4)) }`,
  di dalam `composable<RegionsRoute>`).
- **Bukti jinak:** data yang dikirim hanya kode `adm4` — seleksi dari katalog publik, kelas
  data yang sama dengan alur NUS-02 sendiri. `WeatherScreen` tidak mengirim teks bebas ke
  provider mana pun: search bar-nya (`WeatherScreen.kt:125`) adalah filter client-side atas
  daftar region yang sudah diunduh (`WeatherViewModel.kt:50` `filterRegionName`,
  `:132` `onRegionFilterChange`); prakiraan dimuat per `adm4`
  (`WeatherViewModel.kt:164` `loadForecastForAdm4`, `:260` `loadForecast`). NUS-02 sendiri
  opt-out (`NusantaraTools.kt:36-46`, `requiresUploadConsent = false`, rute
  `BMKG_WEATHER`) dengan alasan yang sama — konsisten dengan putusan U-01 Fase 12
  ("seleksi katalog publik = bukan data pengguna").
- **Yang rapuh (inti temuan):** gate consent hanya hidup di call site (`openTool`,
  `MainActivity.kt:302-321`, dan `ToolScreen`), bukan di batas navigasi.
  `navigateToStudio()` (`MainActivity.kt:274`) bersifat publik dan tanpa gate; siapa pun
  yang memanggilnya langsung membuka layar dedicated tanpa consent. Saat ini pemanggil
  langsungnya aman: `openTool` (ter-gate, `:312`/`:318`), pasca-dialog consent (`:642`),
  dan `SettingsScreen` (`:413` → hanya `KEY_VAULT` + `WORKSPACE_BACKUP`, keduanya lokal
  tanpa jaringan — `SettingsScreen.kt:742,758`).
- **Rekomendasi:** Fase 16 memutuskan apakah ini diterima sebagai desain (gate di call
  site + daftar pemanggil `navigateToStudio` yang diaudit) atau diperkeras (jadikan
  `navigateToStudio` privat / gate di destinasi). Bila doktrin S-6 kelak ditafsirkan lebih
  ketat ("kode adm4 yang dipilih pengguna = data pengguna"), maka NUS-02 + jalur ini
  harus di-gate — itu keputusan doktrin, bukan bug kode. **Bukan blokir.**

### 2.2 LOW — A5-B23: `queue.json` tetap sumber kebenaran antrean unggah (bukan Room)

- **Lokasi:** `app/src/main/java/com/harimu/app/core/cloud/UploadQueue.kt:72-73,100-101`
  (state di `filesDir/cloud/queue.json`); **tidak ada** tabel Room untuk unggahan
  (dicek di `Entities.kt` — nihil).
- **Penilaian dampak:** ini adalah keputusan yang disengaja dan dicatat (C-15-A:
  "Tidak ada tabel Room baru untuk unggahan pada F-12"), bukan kelalaian. Risiko
  korupsi yang dulu dikhawatirkan **sudah dimitigasi di lapisan berkas**:
  `writeLocked()` (`:412-421`) menulis ke `queue.json.part` lalu `renameTo` (atomik;
  fallback tulis langsung hanya bila rename gagal), dan `readLocked()` (`:404-410`)
  gagal-aman ke `emptyList()` bila isi korup. Konsistensi proses-mati ditutup
  `claimStale` + `recoverStaleRunning` (C-15-B, Fase 13).
- **Sisa utang yang nyata:** tidak ada query/observabilitas berbasis Room atas antrean
  (riwayat hanya bisa dibaca lewat JSON utuh) dan tidak ada transaksi multi-penulis —
  tetapi antrean ini single-writer di bawah `Mutex`, jadi keduanya tidak terasa kini.
- **Rekomendasi:** **bukan blokir rilis; tunda dengan aman.** Bila kelak dipindah ke Room,
  butuh ADR + desain migrasi (bukan sekadar "pindah berkas"), karena `queue.json` juga
  menyimpan riwayat DONE/FAILED yang ditampilkan UI. Pemilik: fase pasca-rilis.

### 2.3 LOW — A5-B29: protokol resumable/multipart penuh belum ada

- **Lokasi:** `app/src/main/java/com/harimu/app/core/cloud/CloudUploader.kt:22-29`
  (KDoc jujur): tanpa resumable upload >5 GB, tanpa presigned URL; Google Drive memakai
  `uploadType=multipart` satu permintaan (`:223-227`); "berkas sangat besar sebaiknya
  memakai resumable yang belum ada".
- **Penilaian dampak:** unggahan besar di jaringan fluktuatif gagal total lalu mulai dari
  nol (retry maks 3× via `UploadRetryPolicy`). Ini batasan CORE-09 yang sudah ada sebelum
  inisiatif ini, bukan regresi Fase 7–13; R-25 menaruhnya di Gelombang 4.
- **Rekomendasi:** **bukan blokir.** Tetap terbuka sebagai limitasi yang diketahui;
  dokumentasikan di laporan akhir Fase 18 (§10). Pemilik: fase pasca-rilis (R-25).

### 2.4 LOW — Dependency locking (`.lockfile`) masih belum dikerjakan

- **Bukti:** `find . -name "*.lockfile"` = 0 hasil; `gradle/` hanya berisi
  `libs.versions.toml`. Versi langsung terkunci rapi di katalog (53 pemakaian `libs.` di
  `app/build.gradle.kts`, 0 versi hardcode dependency — hanya `versionName = "1.0.0"` di
  `:19`, itu versi aplikasi, bukan dependency).
- **Penilaian risiko:** graf transitif deterministik untuk versi langsung yang tetap,
  dan CI hijau berulang (579/579 di `daa12ce`) — tidak ada bukti drift yang terjadi.
  Risikonya adalah reproduktibilitas jangka panjang: tanpa lockfile, resolusi transitif
  dapat bergeser saat cache/versi Gradle berubah.
- **Rekomendasi:** jalankan `--write-locks` di Fase 17 saat build validation (disepakati
  sejak 2026-12-01, jatuh tempo setelah Fase 10). **Bukan blokir Fase 16.**

### 2.5 LOW — Butir terbuka `DESIGN-SYSTEM.md` §11: dikonfirmasi masih terbuka, bukan blokir

Tiga dari empat butir terkonfirmasi masih terbuka di kode (semuanya polish, bukan
integrasi):

| Butir §11 | Bukti di kode | Penilaian |
|---|---|---|
| `key`/`contentType` LazyColumn | `HomeScreen.kt`: `key = { it.id }` ada di 5 tempat (`:188,269,403,515,591`); **`contentType` = 0 kemunculan** di file itu | Performa reuse slot Compose; bukan kebenaran data. LOW |
| `heightIn` FilterChip | `HistoryScreen.kt:276-300`: chip memakai `.minimumInteractiveComponentSize()` + `testTag` saja, tanpa `.heightIn(min = 48.dp)` | Aksesibilitas bounds semantics (DESIGN-SYSTEM §10); chip tetap dapat diklik. LOW |
| String hardcoded studio | `KeyVaultScreen.kt:379` `Text("Key Vault")` (judul hardcoded — paling nyata); `EqualizerScreen.kt:842` `"±12 dB"`; `AudioStudioScreen.kt:1067,1077` `"M"`/`"S"`; `ScreenRecorderScreen.kt:314` `"$option fps"` | Mayoritas simbol/satuan, bukan kalimat; satu judul perlu i18n. LOW |

**Koreksi terhadap handover Fase 14:** butir keempat §11 — **Two-Pane ≥840dp —
ternyata SUDAH diimplementasikan di `ToolScreen`** (`ToolScreen.kt:320`
`isWide = maxWidth >= 840.dp`; cabang lebar `:385` merender `Row` dua `Column`
`weight(1f)` dengan `testTag("tool_two_pane_layout")`, kolom kedua memuat
`RunButtonSection`). Proporsi 50/50, bukan 0.44f/0.56f kanonik §6.1 — deviasi
proporsi minor, bukan ketiadaan fitur. Sisa cakupan §11 yang benar-benar terbuka
adalah studio (workbench), bukan `ToolScreen`. `DESIGN-SYSTEM.md` §11 perlu
dikoreksi di Fase 16/18 agar tidak menyesatkan.

### 2.6 LOW — Status katalog CORE-11 (AI Translate) bertentangan dengan catatannya sendiri

- **Lokasi:** `02-KATALOG-FITUR.md:24` — kolom status `✅ (butuh gateway)` sementara
  sel yang sama berbunyi "**DIBLOKIR sejak Fase 13 … translate tetap mati … Jangan
  klaim translate berfungsi.**"
- **Penilaian:** kode dan perilaku sudah benar — `translateTool()`
  (`AiCloudTools.kt:494-552`) hanya memanggil gateway (`client.translate`, `:537`),
  tanpa fallback langsung apa pun; saat gateway menjawab 501
  `provider_not_configured`, tool gagal jujur lewat `ToolProgress.Failed` (tidak ada
  hasil karangan, tidak ada fallback diam-diam). Yang bertentangan hanya penanda
  status di katalog: `✅` dibaca sebagai "berfungsi".
- **Rekomendasi:** ubah status CORE-11 menjadi `⏸️`/ditahan (atau beri keterangan
  "`✅` = terimplementasi, bukan berfungsi") — keputusan tampilan untuk Fase 16/18.
  Pertimbangan produk untuk owner (bukan diputuskan di sini): apakah tool yang selalu
  gagal ini tetap tampil di katalog, atau disembunyikan sampai langkah (A) dilakukan.
  **Bukan blokir.**

## 3. Konflik integrasi — tidak ditemukan

Tidak ada konflik integrasi antar-fase yang membutuhkan resolusi. Secara eksplisit,
yang berikut ini diperiksa dan dinyatakan **tidak berkonflik**:

- **Kontrak vs kode:** C-01…C-16 terpenuhi di kode (rincian §4). Tidak ada
  implementasi yang menyimpang dari kontrak tanpa pencatatan di
  `06-INTEGRATION-CONTRACTS.md` §16 — kecuali dua deviasi yang *sudah*
  didokumentasikan di kode/kontrak itu sendiri: id provider C04
  (`PrayerC04Api.kt:43,75`, `"c04-statically"` dipertahankan agar kunci
  health/override stabil, host sebenarnya `raw.githubusercontent.com`) dan
  proporsi Two-Pane 50/50 (§2.5).
- **File bersama:** `ToolRegistry.kt` (guard `duplicateIds()` + `distinctBy` dengan
  komentar regresi Fase 11 — duplikat tidak lagi hilang diam-diam),
  `ToolModels.kt`, `AppDatabase.kt`, `Entities.kt`, `Daos.kt`,
  `SettingsRepository.kt` — semuanya konsisten; tidak ada dua fase yang menulis
  semantik bertentangan ke file yang sama.
- **Duplikasi fungsionalitas:** tidak ada. `NusantaraHttp` adalah fasad tipis di atas
  `HarimuHttp` (`NusantaraHttp.kt:93-121`, transport/retry/throttle/`Json` dari
  lapisan bersama; 24 pemanggil) — penghapusan F-14 adalah churn, bukan perbaikan
  konflik. `AliasTool` mendelegasikan ke satu implementasi (mis. CNV-02 → VID-06
  Video to GIF, `ConverterSuiteTools.kt:672-682`). Parser `*Json` memakai
  `HarimuHttp.decode` (contoh `FrankfurterDirectApi.kt:40-48`) — R-26 terpenuhi
  untuk jalur API.
- **Pekerjaan agent lain:** tidak ada yang dibuang diam-diam. Satu-satunya
  "penghapusan" dalam cakupan ini adalah penolakan yang sudah diputuskan
  sebelumnya (E-09 BigDataCloud, E-15, E-16) — ketiganya terverifikasi tidak ada
  di kode (0 kemunculan `bigdatacloud` / `api.open-meteo.com` / `libretranslate`
  sebagai host di `app/src/main`).

## 4. Hal yang terverifikasi bersih (dengan bukti)

### 4.1 Registry & Tool ID (dihitung ulang dari kode)

- **191 tool:** 181 kemunculan `id = "XXX-NN"` di `app/src/main` + 10 konstruksi
  `AliasTool(` (`ConverterSuiteTools.kt:662-752`) − 1 false positive
  (`aliasOfId = "VID-22"`, `ImageForgeBatch2Tools.kt:897`) = **191**. Cocok dengan
  `ToolRegistryTest.kt:15` (`assertEquals(191, all.size)`) dan grup
  24/30/28/47/21/28/13 (`:18-24`) — test itu mengeksekusi registry yang sama dan
  hijau di CI (579/579, `daa12ce`).
- **0 ID duplikat:** `grep … | sort | uniq -d` kosong; guard `duplicateIds()`
  (`ToolRegistry.kt:31-32`) + test regresi ada.
- **9 tool baru hadir:** CORE-17/18/19/20/21, NUS-13, CORE-22/23/24
  (`DiscoveryTools.kt:107,211,231,321,430,491,587,693,822`).

### 4.2 Arsitektur & kontrak jaringan

- **C-01:** 7 profil `HttpProfile` dengan nilai persis kontrak
  (`NetworkPolicy.kt:17-36`); satu `OkHttpClient.Builder` hanya di factory
  (`HarimuHttpClientFactory.kt:74`); urutan interceptor UA → throttle → retry →
  logging (`:85-100`); `RetryPolicy` maks 2, backoff `2^attempt` maks 15 dtk,
  `retry-after` 1–30 dtk (`NetworkPolicy.kt:52-69`); `MAX_JSON_BYTES` 2 MB
  (`:43`); `Json` bersama (`HarimuHttp.kt:32`, `ignoreUnknownKeys = true`);
  `CancellationException` diteruskan (`HarimuHttp.kt:105,149,159,172`).
  **0 Retrofit/Ktor** di katalog maupun `app/build.gradle.kts`.
- **C-05 cache:** kelas TTL persis kontrak — STATIC 30h, DAILY 24j, RATES 12j,
  DICTIONARY 7h, GEOCODE 30h, SHORT 15m (`ApiCache.kt:17-25`); batas 1 MB/entri
  + 50 MB total + LRU via `fetchedAt` (`:217-233`).
- **C-06 rantai fallback:** kurs gateway → Frankfurter → Currency-api
  (`AiCloudTools.kt:713`, komentar E-01/E-02); kamus gateway v2 → Free Dictionary
  → Wiktionary (`:910`, E-03/E-04); Qur'an 4 langkah
  (`QuranRepository.kt:45,66,95` — firebaseio daftar saja, sesuai kontrak);
  geocode gateway → Nominatim, **berhenti di Nominatim**
  (`GeocodeApi.kt:64`); sekolah (`SchoolRepository.kt:40`); kode pos
  (`AreaLookupRepository.kt:54`); sholat C04 manual MyQuran → bulan berjalan →
  bulan lalu, P-07 (`PrayerTimesRepository.kt:28-29,100-125,168-173`); radio
  mirror chain (`DiscoveryApis.kt:1017`).
- **C-07 throttle:** ketujuh host ada di `HostThrottle.DEFAULT_RULES`
  (`NetworkPolicy.kt:172-180` — Open Food Facts memakai batas ketat 10/menit,
  didokumentasikan).
- **C-11/C-12:** tabel `provider_health` + DAO + `ProviderHealthRecorder`
  (`AppDatabase.kt:19,32`, `Daos.kt:181-189`, `Entities.kt:163`); kartu
  diagnostik membaca snapshot health + statistik cache
  (`ApiDiagnosticsCard.kt:71-93`, dipakai `SettingsScreen.kt:783`); kelima kunci
  C-12 ada (`SettingsRepository.kt:68-72,259-274`) + `providerOverride` /
  `setProviderOverride` (`:263,268`).

### 4.3 WorkManager & Room (C-15, G-2, G-5)

- **C-15-A (migrasi QUEUED):** `schedulePendingUploads()` dijalankan saat startup
  setelah `recoverStaleRunning()` (`HariMuApp.kt:143-147`); penjadwalan unik per
  tugas `UploadWork-<taskId>` + `ExistingWorkPolicy.KEEP`
  (`UploadQueue.kt:181-190,434-442`); `enqueue()` langsung menjadwalkan (`:203`+
  `scheduleUploadWork`).
- **C-15-B (klaim eksak):** `activeUploads` (`UploadQueue.kt:119`), `claimStale`
  (`:137`), `recoverStaleRunning()` via klaim (`:170`); `UploadWorker.doWork()`
  mengklaim RUNNING yatim sebelum retry (`UploadWorker.kt:36-50`).
- **Room v6:** `version = 6`, `exportSchema = true`, `MIGRATION_5_6`
  (`AppDatabase.kt:21-22,67,101`); skema `6.json` ada; uji migrasi 3 test
  (`Phase13RoomMigrationTest.kt`).

### 4.4 Kredensial & keamanan

- Token instal tersegel: kunci `ai_install_token_sealed`, `SecretBox`
  (AES-256-GCM, Keystore), migrasi satu kali dari kunci plaintext lama
  (`SettingsRepository.kt:64-65,141-193`); `SecretBox.isSealed` (`SecretBox.kt:35`).
- `scripts/check-secrets.sh`: **OK, exit 0** (dijalankan 2026-12-02).
  Guard E-16 aktif di script (`:47-50`) dan 0 host terlarang di `app/src/main`.
- **Kamus v2 (G-4):** klien `AiDictionaryResult` membawa `audioUrl` /
  `totalDefinitions` / `truncated` / `synonyms` (`AiClient.kt:150-167,664-684`);
  gateway `dictionary.ts` melayani v2 dengan kunci cache `dict:v2:…`
  (`:34-38,79`). Kedua sisi konsisten — yang tersisa adalah koordinasi
  **rilis bersamaan** (tugas Agent 17, lihat §6); tidak ada jalur kode yang
  merilis v2 diam-diam (tidak ada flag/feature-toggle yang mengaktifkan v2
  terpisah dari deploy gateway + APK).

### 4.5 Idempotensi & kuota (C-16)

- Klien: satu UUID per intent POST dibuat di luar `build()`, dipakai ulang pada
  retry IOException maupun rebuild pasca-401; GET tanpa kunci
  (`AiClient.kt:358-395`); cabang 401 dead code sudah diganti `catch (AiException)`.
- Gateway: `src/idempotency.ts` ada; `idempotency-key` di CORS allow-headers
  (`src/index.ts:36`); provider dicek SEBELUM `enforceQuota` di handler tts
  (`:179-182`), image-generate (`:197-200`), translate (`:311-317`) — ketiganya
  dengan komentar Fase 13.

### 4.6 Consent (S-6 / U-01 / U-06)

- Default `requiresUploadConsent = true` (`ToolModels.kt:293`); tepat **13 opt-out**
  (`= false`: 8 di `NusantaraTools.kt:28,41,54,67,80,145,158,171` + 5 di
  `DiscoveryTools.kt:219,436,497,593,699`) — cocok dengan butir 33 `DECISIONS.md`.
- Ke-10 tool wajib-consent punya `consentDestination`: NUS-06/07/08/09
  (`NusantaraTools.kt:93,106,119,132`), CORE-15/16 (`CoreAndVideoTools.kt:217,230`),
  CORE-17/19/20/24 (`DiscoveryTools.kt:119,239,333,828`). Default `DedicatedTool`
  adalah `null` = gateway (`CoreAndVideoTools.kt:270`).
- Gate di `openTool` (`MainActivity.kt:308-314`) + dialog fallback U-06
  (`ToolScreen.kt:648-654`, `MainActivity.kt:649-654`,
  `upload_consent_fallback_fmt` di `strings.xml:608` / `values-en:857`).

### 4.7 Build & test

- **579 `@Test`, 0 `@Ignore`**, 75 file test; `forkEvery = 1` dipertahankan
  (`app/build.gradle.kts:120`, komentar alasannya di `:114-118` — larangan L-13
  dipatuhi).
- **0 versi dependency hardcode** di `app/build.gradle.kts` (53 pemakaian `libs.`).
- **0 `.collectAsState()`** di `app/src/main` (klaim Fase 14 terkonfirmasi).
- **KSP NPE:** non-fatal, sudah diidentifikasi Fase 13 (AWT thread,
  `BinaryFileTypeDecompilers`); tidak ada tindakan integrasi yang dibutuhkan —
  dicatat sebagai noise yang diketahui, bukan cacat.

### 4.8 Dokumentasi

- `docs/DECISIONS.md` butir 32–37 hadir (6 butir, `grep -c` = 6).
- Katalog: CORE-11 membawa catatan DIBLOKIR + larangan klaim
  (`02-KATALOG-FITUR.md:24`); CORE-12 membawa catatan lisensi geocoding + K1
  (`:25`); CORE-22/23/24 + NUS-13 tercatat dengan provider + batas (`:35-37,238`).
- Klaim file:line `13-IMPLEMENTATION.md` yang di-spot-check persis:
  `AiClient` (`suspendCancellableCoroutine`, KDoc `:336-337`),
  `UploadQueue` (`activeUploads:119`, `claimStale:137`),
  `strings.xml:608` + `values-en:857` (persis).

## 5. Yang masih menunggu owner (bukan temuan — jangan diputuskan agent)

- **K2** (kunci P2 berbayar), **K5** (komponen peta) — tetap menunggu.
- **Geocoding:** `GEOCODE_BASE_URL = "https://geocoding-api.open-meteo.com"`
  (`backend/ai-gateway/wrangler.toml:50`, fallback
  `src/providers/geocoding.ts:32`) — tidak berlisensi untuk pemakaian komersial
  (K1); tiga opsi sudah diajukan 2026-12-01, belum dijawab. Jangan sebut harga
  tanpa cek live halaman pricing Open-Meteo.
- **E-15 langkah (A):** `TRANSLATE_BASE_URL = "https://libretranslate.de"`
  (`wrangler.toml:43`) masih menunjuk host publik lama (301 → `de.libretranslate.com`);
  langkah (A) — set `TRANSLATE_API_KEY` + pindah base URL — ditunda owner
  2026-12-02. Keduanya harus berubah bersamaan bila kelak dilakukan; jangan ubah
  satu tanpa yang lain.
- **Kamus v2 (G-4):** rilis DITAHAN sampai Agent 17 mengonfirmasi tidak ada APK lama.

## 6. Handover ke Fase 16 (Independent Code Review)

Fase 16 tidak perlu mengulang verifikasi kontrak di §4 — itu sudah dilakukan di sini
dari kode. Yang harus diperiksa reviewer independen **secara khusus**:

1. **U-07 (§2.1):** nilai apakah gate consent di call site cukup, atau
   `navigateToStudio` harus diperkeras. Periksa juga apakah doktrin S-6
   ("data pengguna") seharusnya mencakup kode `adm4` pilihan pengguna — bila ya,
   NUS-02 + jalur Regions → Cuaca perlu di-gate, dan itu mengubah putusan U-01.
2. **A5-B23 (§2.2) & A5-B29 (§2.3):** uji ketahanan `queue.json` di bawah
   tekanan nyata (proses mati di tengah `writeLocked`, antrean besar) dan
   perilaku unggah berkas besar di jaringan buruk — apakah mitigasi yang
   dicatat di sini benar-benar menahan di lapangan.
3. **Kamus v2 (§4.4):** audit jalur rilis — adakah kondisi di mana gateway v2
   dapat melayani klien v1 (atau sebaliknya)? Konfirmasi asumsi G-4 ("tidak ada
   APK lama di lapangan") adalah tugas Agent 17, tetapi Fase 16 harus memeriksa
   apakah kode klien masih punya jalur parsing v1 yang tersisa.
4. **Idempotency key (§4.5):** kunci dibuat per panggilan `authed()` dan tidak
   dipersistensikan — periksa apakah ada jalur retry otomatis pasca-kematian
   proses untuk POST `AiClient` yang akan mencetak kunci baru (bila ada, itu
   duplikasi kuota; bila tidak ada, catat sebagai batas desain yang diterima).
5. **Design-system §11 (§2.5):** verifikasi independen atas tiga butir terbuka
   (contentType, heightIn FilterChip, string hardcoded) + koreksi catatan
   Two-Pane `ToolScreen` yang sudah selesai.
6. **CORE-11 (§2.6):** tinjau dari sisi UX — tool yang selalu gagal (501) tampil
   sebagai tool normal; nilai apakah perlu disembunyikan/dinonaktifkan sampai
   langkah (A), atau cukup penanda status katalog.
7. **Check-run "Workers Builds: harimu-ai-gateway"** yang gagal berulang di beberapa
   head (dicatat Fase 12, bukan bagian dari kedua workflow): konfirmasi statusnya —
   di luar jangkauan Fase 15 (tanpa akses log CI).
8. **Kualitas kode implementasi Fase 7–13** (bukan kontrak): baca diff aktual —
   penanganan error di repository baru, kebocoran `CancellationException`,
   alokasi di jalur panas Compose, dan duplikasi logika antar repository
   (mis. pola `ProviderChain.run` + `applyOverride` yang diulang di 9 call site:
   apakah perlu satu pembungkus bersama?).
9. **Dependency locking (§2.4):** bila Fase 17 belum menjalankannya, catat sebagai
   risiko rilis di laporan akhir.

## 7. File yang dibuat

| File | Isi |
|---|---|
| `docs/public-api-expansion/15-INTEGRATION-REPORT.md` | Dokumen ini (laporan review integrasi) |

**Tidak ada file lain yang diubah/dibuat.** Tidak ada test yang dilemahkan/dihapus/
`@Ignore`. Tidak ada secret yang ditulis ke file apa pun.
