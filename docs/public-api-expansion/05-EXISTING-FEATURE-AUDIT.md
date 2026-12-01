# 05 — Existing Feature Audit (Fase 5, Agent 5)

> **Fase:** Phase 5 (direktif) — Existing Feature Audit.
> **Tanggal audit:** 2026-12-01.
> **Auditor:** Agent 5 — Application Feature Auditor.
> **Ruang lingkup:** implementasi di `app/src/main/java/com/harimu/app/` (234 file Kotlin)
> dan `backend/ai-gateway/src/` — dibaca langsung dari kode, bukan dari dokumentasi.
> **Repo:** salinan kerja lokal `~/workspace/harimu`, HEAD diverifikasi sama dengan commit
> final CI `4d6995f` untuk `app/src` (diff kosong). Tidak ada file aplikasi yang diubah,
> tidak ada push, tidak ada Gradle yang dijalankan pada fase ini.
> **Dokumen pendamping:** `05-BUGS-AND-DEFECTS.md` (register bug A5-B01…B29),
> `05-TECHNICAL-DEBT.md` (register utang D01…D11), `05-REPAIR-PLAN.md` (rencana perbaikan).
> **Dokumen acuan:** `00-BASELINE.md`, `02-API-VERIFICATION-RESULTS.json`,
> `03-FEATURE-OPPORTUNITIES.md`, `04-PRIORITY-SCORE.md`, `04-QUICK-WINS.md`.

---

## 1. Ringkasan eksekutif

Audit ini menemukan **29 temuan berkode (A5-B01…B29): 0 CRITICAL, 7 HIGH, 10 MEDIUM,
12 LOW** — semuanya dengan bukti kode (file + baris). Tidak ada bug CRITICAL
(crash saat start, kehilangan data massal, kebocoran kredensial ke publik) yang
terbukti dari kode.

Tiga kesimpulan terpenting:

1. **Lapisan API langsung rapuh secara sistemik, bukan per-tool.** Tiga dari empat
   klien HTTP (Nusantara, Prayer, Area) tanpa retry, tanpa cache, tanpa pengecekan
   konektivitas, dan tanpa mode offline. Satu kegagalan jaringan sesaat = kegagalan
   total bagi pengguna; setiap buka layar = panggilan baru. Ini temuan HIGH yang
   sama untuk 14 tool sekaligus (A5-B02).
2. **Satu bug HIGH dengan jalur pemulihan nol.** Tugas unggah yang tertinggal dalam
   status `RUNNING` saat proses aplikasi mati tidak pernah diproses lagi, tidak bisa
   di-retry, dan tidak bisa dihapus dari UI (A5-B01).
3. **Baseline §8 sudah setengah usang — ke arah yang baik.** Dari 7 cacat design
   system yang didokumentasi di `00-BASELINE.md` §8 / `docs/DESIGN-SYSTEM.md` §3.3/§9,
   **5 sudah diperbaiki di kode** (GroupGridCard, HariMuTopBar, TextResultPreview,
   SettingsScreen, AudioStudio px/dp, collectAsState). Yang masih hidup hanya
   `ResultItemRow` (warna mentah) dan — sebagai kelas baru — I/O file di dalam
   komposisi di tiga komponen (A5-B10). Dokumen design system perlu disinkronkan
   (Agent 14), bukan kodenya yang perlu diulang.

Dua putusan titipan Fase 3–4 yang membatalkan/mengubah proposal:

- **B-07 (QW-18) BATAL — pemilih musim NUS-11 SUDAH ADA di UI.** `FootballScreen.kt`
  sudah punya pemilih musim (2024–2026) yang memanggil parameter `?season=` API.
  Jangan bangun ulang. Sisa pekerjaan hanya mengganti daftar musim hardcode dengan
  daftar dinamis (LOW, A5-B28).
- **B-09 (QW-19) AMAN — kedua field filter ADA di respons nyata.** Fixture respons
  asli di `NusantaraPhase2Test.kt` membuktikan field `status` ("S" = swasta) dan
  `bentuk` (jenjang SD/SMP/…) tersedia dan sudah di-parse. Proposal dapat jalan
  sebagai filter client-side.

Koreksi penting terhadap klaim Fase 3 (F3-B-02): sinonim/contoh/audio CORE-14
**bukan** dibuang di UI — melainkan sudah dibuang di **gateway**
(`backend/ai-gateway/src/providers/dictionary.ts`), sebelum respons sampai ke
klien. Perbaikannya wajib menyentuh gateway + model klien + UI, bukan UI saja.

---

## 2. Metode audit

1. Membaca direktif Phase 5 (`Big_Task.md`) dan dokumen Fase 0–4 yang relevan.
2. Membaca implementasi: seluruh `core/nusantara/` (22 file), `core/prayer/`,
   `core/area/`, `core/ai/AiClient.kt` (756 baris), `core/cloud/UploadQueue.kt`,
   `core/data/SettingsRepository.kt` + `AppDatabase.kt`, `feature/nusantara/` (24 file),
   `feature/prayer/`, `feature/area/`, `feature/tools/AiCloudTools.kt`
   (bagian kamus), `feature/toolscreen/ToolViewModel.kt` (penanganan error),
   `core/design/ToolResultComponents.kt`, `HomeScreen.kt`, `DesignChrome.kt`,
   `AudioTimelineTrack.kt`, `SettingsScreen.kt`, `ToolRegistry.kt`,
   `backend/ai-gateway/src/index.ts` + `src/providers/dictionary.ts`.
3. Setiap klaim diverifikasi dengan `grep`/pembacaan file; nomor baris dicatat.
4. Yang tidak bisa dibuktikan dari kode (butuh runtime/emulator) dicatat di §8
   sebagai "butuh verifikasi runtime", bukan ditebak.

### Definisi severity yang dipakai

| Severity | Arti |
|---|---|
| CRITICAL | Kehilangan data, crash luas, kebocoran kredensial, atau fungsi inti mati total |
| HIGH | Dampak pengguna besar / sering terjadi / risiko keamanan nyata / utang arsitektural yang memblokir perbaikan |
| MEDIUM | Dampak nyata tetapi terbatas, atau inkonsistensi yang membingungkan pengguna |
| LOW | Dampak kecil, kosmetik, atau dokumentasi |

---

## 3. Jawaban atas 5 pemeriksaan khusus (titipan Fase 3–4)

### 3.1 B-07 — Apakah pemilih musim (NUS-11) sudah ada di UI?

**YA, SUDAH ADA. Proposal F3-B-07 / QW-18 BATAL.**

Bukti:

- `app/src/main/java/com/harimu/app/feature/nusantara/FootballScreen.kt:157-165` —
  pemilih musim sudah dirender (`UtilityQuickChips`, `items =
  FootballUiState.SEASONS`, `selectedKey = state.season.toString()`,
  `onSelect = { season -> vm.selectSeason(season, isEnglish) }`).
- `app/src/main/java/com/harimu/app/feature/nusantara/FootballViewModel.kt:36-37` —
  `DEFAULT_SEASON = 2026`, `SEASONS = listOf(2026, 2025, 2024)`.
- `app/src/main/java/com/harimu/app/core/nusantara/FootballApi.kt:38` —
  parameter musim sudah dikirim ke API
  (`.apply { season?.let { addQueryParameter("season", it.toString()) } }`).

Satu-satunya kekurangan: daftar musim **hardcode 3 tahun** (2024–2026). Musim 2027
tidak akan muncul tanpa rilis baru. Dicatat sebagai temuan LOW A5-B28
(bukan bug — perbaikan kecil di Fase 8).

**Keputusan untuk Agent 0/4:** tutup F3-B-07/QW-18 sebagai "sudah ada"; jangan
alokasikan pekerjaan implementasi. Bila diinginkan, ganti hardcode dengan daftar
dinamis (mis. tahun berjalan ±2) sebagai perbaikan LOW.

### 3.2 B-09 — Apakah field filter sekolah tersedia di respons API nyata?

**YA, KEDUA FIELD ADA. Proposal F3-B-09 / QW-19 AMAN untuk dikerjakan.**

Bukti dari fixture respons asli (bukan dokumentasi) di
`app/src/test/java/com/harimu/app/NusantaraPhase2Test.kt:32-45`:

```json
{"npsn":"20104775","sekolah":"SD MELANIA III","bentuk":"SD","status":"S",
 "alamat_jalan":"Jl. Percetakan Negara No. 31","propinsi":"Prov. D.K.I. Jakarta",
 "kabupaten_kota":"Kota Jakarta Pusat","kecamatan":"Kec. Cempaka Putih",
 "lintang":"-6.1824000","bujur":"106.8667000"}
```

- **Negeri/swasta** → field `status`: `"S"` = Swasta; nilai lain diasumsikan Negeri.
  Sudah di-parse (`SchoolApi.kt:66`, `status = item.status`) dan sudah ditampilkan
  sebagai badge di UI (`SchoolScreen.kt:221-227`).
- **Jenjang** → field `bentuk`: `"SD"` (dan analognya SMP/SMA/SMK). Sudah di-parse
  (`SchoolApi.kt:65`, `form = item.form`).

**Catatan kehati-hatian (LOW, A5-B19):** pemetaan status bersifat implisit —
kode UI menganggap semua yang bukan `"S"` sebagai Negeri
(`SchoolScreen.kt:223-225`). Bila provider kelak mengembalikan kode lain
(mis. `"N"` eksplisit atau kosong), perilakunya tetap benar secara kebetulan
untuk `"N"` tetapi salah untuk nilai tak dikenal lainnya. Filter B-09 sebaiknya
memakai pemetaan eksplisit (`"N"` → Negeri, `"S"` → Swasta, lain → "Tidak diketahui")
saat implementasi.

**Keputusan untuk Agent 0/4:** F3-B-09/QW-19 dapat jalan sebagai filter
client-side atas halaman yang sudah dimuat, tanpa panggilan baru — sesuai rencana
semula. Tidak ada field UI filter saat ini (grep `filter|negeri|swasta|jenjang` di
`SchoolScreen.kt`/`SchoolViewModel.kt` hanya menemukan badge tampilan status,
bukan kontrol filter).

### 3.3 Pola error/loading pada tool API existing (14 langsung + 26 via gateway)

Matriks perilaku — apa yang terjadi saat jaringan mati, timeout, respons kosong,
respons malformed, HTTP 4xx/5xx; apakah ada retry; apakah ada empty state yang jelas.

#### 3.3.1 Klien langsung — NusantaraHttp (NUS-01…12)

`app/src/main/java/com/harimu/app/core/nusantara/NusantaraHttp.kt:15-99`

| Kondisi | Perilaku (terbukti kode) |
|---|---|
| Jaringan mati (`IOException`) | `NusantaraErrorKind.NETWORK` → pesan "Tidak ada koneksi ke \<layanan\>. Periksa jaringan lalu coba lagi." (`:20-30`) |
| Timeout (connect 15 dtk / read 20 dtk / call 25 dtk) | `IOException` → NETWORK (sama seperti mati). Tanpa pengecekan `ConnectivityManager` — pengguna menunggu sampai timeout dulu. |
| HTTP 4xx/5xx | `NusantaraErrorKind.HTTP` + kode status (`:70-74`) → "Layanan \<x\> menjawab HTTP \<kode\>. Coba lagi beberapa saat." |
| Respons kosong | `body.orEmpty()` → decode gagal → `INVALID_RESPONSE` ("respons yang tidak bisa dibaca"). Bukan pesan "kosong". |
| Respons malformed | `decodeNusantara` (`:94-99`) → `INVALID_RESPONSE`. |
| Respons valid tapi daftar kosong | Diperlakukan sebagai "tidak ditemukan" / empty state (NUS-08/09/16; layar menampilkan `UtilityEmptyState`). |
| **Retry** | **TIDAK ADA** — satu percobaan, gagal = gagal. |
| **Cache** | **TIDAK ADA** (`OkHttpClient.cache()` tidak dikonfigurasi). |
| **Offline** | **TIDAK ADA** — kecuali NUS-01 yang mempertahankan kartu gempa terbaru bila feed daftar gagal (fallback parsial di repository, lihat §3.4). |

UI: **semua 14 layar** memakai `UtilityErrorCard` + tombol coba lagi dan
`UtilityLoadingCard` (grep: ke-14 file screen memakai `UtilityErrorCard`; tidak
ada layar tanpa kartu error). Pola state konsisten: `isLoading`, `error: String?`,
`fetchedAtMillis`. **Tetapi** hanya 5 dari 14 ViewModel yang menandai data basi
(`isStale`): Earthquake, Weather, Prayer, Area, Hub. Sembilan lainnya (Doas,
Football, Pesantren, Quran, Reference, Regions, School, Sundanese, Tts) menampilkan
data lama + kartu error tanpa penanda basi — lihat A5-B09.

#### 3.3.2 Klien langsung — PrayerTimesApi (CORE-15) & AreaLookupApi (CORE-16)

`core/prayer/PrayerTimesApi.kt:82-84,121-175`, `core/area/AreaLookupApi.kt:69-71,106-137`

- Pola identik dengan NusantaraHttp: timeout 15/15/20 dtk, **tanpa retry, tanpa
  cache**. Prayer punya 5 jenis error (`EMPTY_QUERY`, `CITY_NOT_FOUND`, `HTTP`,
  `INVALID_RESPONSE`, `NETWORK`) dengan pesan id/en yang baik — termasuk prinsip
  "tanpa pernah mengarang jadwal" (`:35`). `CITY_NOT_FOUND` dilempar hidup di
  `PrayerTimesRepository.kt:21` (bukan dead code).
- Area: **tanpa batas hasil** — `AreaLookupJson.parseSearch` mengembalikan seluruh
  `result` apa adanya; layar merender semuanya (`AreaLookupScreen.kt:186`,
  `items(state.entries, …)` tanpa `take()`). Lihat A5-B06 (payload 503 KB).

#### 3.3.3 Klien gateway — AiClient (26 tool cloud)

`app/src/main/java/com/harimu/app/core/ai/AiClient.kt:150-164,250-290,676-691`

| Kondisi | Perilaku (terbukti kode) |
|---|---|
| Jaringan mati / `IOException` | Retry maks 2×, backoff `2^attempt` dtk (maks 15 dtk) (`:250-258,694-696`); bila habis → `AiException("network_error", …, retryable = true)`. |
| HTTP error | `parseError` (`:676-691`): kode + `retryable` dari payload JSON; default `retryable = (status >= 500)`; hormati `retry-after` (dibatasi 1–30 dtk) (`:264-268`). |
| 401 | Token di-refresh sekali (`forceRefresh = true`) lalu panggilan diulang (`:313-320`). |
| 429 / kuota habis | Pesan pengguna khusus: `quota_exceeded` → "Kuota AI harian habis…", `rate_limited` → "Terlalu banyak permintaan. Tunggu N detik…" (`:50-75`). |
| Respons kosong / bukan JSON | `bad_response` (`:672`, `:639`, `:658`). |
| Respons malformed | `bad_response` dengan label operasi. |
| Timeout | connect 20 dtk / read 180 dtk / write 180 dtk / **call 300 dtk**; `retryOnConnectionFailure(false)` (`:150-156`). Call timeout 5 menit dipakai bersama untuk semua operasi — terlalu panjang untuk operasi teks cepat (kamus, kurs) dan tepat untuk video. Lihat D11. |
| Pembatalan | Coroutine cancel → `call.cancel()` (`:274-288`). |
| **Cache klien** | **TIDAK ADA.** Cache hanya di sisi server (KV: geocode 30 hari, kurs 12 jam, kamus 7 hari). |
| **Empty state** | Tool gateway gagal dengan pesan jelas bila gateway belum dikonfigurasi (`ai_not_configured` → "URL AI Gateway belum diatur (Pengaturan → AI Gateway)"), bukan hasil palsu. Semua hasil membawa flag `mock`; UI menampilkan "MOCK". |

Penanganan error di `ToolViewModel.kt` untuk tool gateway/in-process: `AiException`
dipetakan ke `userMessage` (`:489`), kegagalan job memakai `canRetry` +
`jobErrorMessage`, dan tersedia aksi retry (`retry()`, `:627-671`). Pola ini sudah
baik; kelemahannya ada di sisi provider (tanpa fallback — lihat §5.2).

### 3.4 Verifikasi temuan Fase 3 dari kode

| Klaim Fase 3 | Verdict | Bukti |
|---|---|---|
| NUS-01: feed `gempadirasakan.json` tidak pernah dipanggil | **TERBUKTI** | `BmkgGempaApi.kt:29,33` hanya memanggil `autogempa.json` + `gempaterkini.json`; grep `gempadirasakan` di `app/src/main` = 0 pemakaian. Feed VERIFIED hidup (200, 4.544 B, `02-API-VERIFICATION-RESULTS.json` entri IN03). → A5-B12 |
| CORE-14 membuang sinonim/contoh/audio | **TERBUKTI — dengan koreksi lokasi** | Pembuangan terjadi di **gateway**, bukan di UI: `backend/ai-gateway/src/providers/dictionary.ts:119-131` hanya mempertahankan `partOfSpeech` + `definitions[].definition` (maks 3 per makna, maks 4 makna). `phonetics[].audio`, `meanings[].synonyms/antonyms`, `definitions[].example` tidak pernah diteruskan. Klien (`AiClient.kt:519-547`) hanya merender apa yang dikirim gateway. F3-B-02 wajib menyentuh gateway + model klien + UI. → A5-B05 |
| CORE-14 deskripsi salah menyebut "Wiktionary" | **TERBUKTI SEBAGIAN — perlu nuansa** | Deskripsi memang menyebut Wiktionary (`AiCloudTools.kt:723,725,758`; `AiClient.kt:124`). Tetapi gateway sendiri yang menulis `source: "Wiktionary via dictionaryapi.dev (CC BY-SA)"` (`dictionary.ts:134`) dan header file-nya menjelaskan "Data berasal dari Wiktionary". API yang dipanggil adalah Free Dictionary API (`dictionaryapi.dev`); kontennya berasal dari Wiktionary. Jadi deskripsinya **tidak akurat sebagai nama provider**, tetapi **benar sebagai sumber konten**. Perbaikan: "Free Dictionary API (data Wiktionary, CC BY-SA)". → A5-B25 (LOW) |
| Cacat design system baseline §8 | **5 dari 7 SUDAH DIPERBAIKI; 1 masih hidup; 1 kelas baru** | Lihat §4.2 untuk tabel verifikasi per item. |

### 3.5 Empat klien HTTP, cache, offline, token, Room, UploadQueue

| Klaim baseline §5/§6/§10 | Verdict | Bukti |
|---|---|---|
| 4 klien HTTP tanpa lapisan bersama, timeout/retry berbeda | **TERBUKTI — malah 6 klien** | `NusantaraHttp` 15/20/25 dtk tanpa retry (`NusantaraHttp.kt:55-62`); `PrayerTimesApi` 15/15/20 tanpa retry (`PrayerTimesApi.kt:82-84`); `AreaLookupApi` 15/15/20 tanpa retry (`AreaLookupApi.kt:69-71`); `AiClient` 20/180/180 + call 300 dtk, retry maks 2 (`AiClient.kt:150-156,752`); `ModelManager` hanya connect 20 dtk (read default OkHttp 10 dtk, tanpa call timeout) (`ModelManager.kt:110-111`); `CloudUploader` connect 30 dtk (`CloudUploader.kt:29-30`). Tidak ada Retrofit/Ktor/interceptor/`Cache`/`ConnectivityManager` di `app/src/main`. → A5-B07 |
| Tanpa cache | **TERBUKTI** | Tidak satu pun klien mengonfigurasi `OkHttpClient.cache()`. Satu-satunya cache adalah KV sisi server gateway. |
| Tanpa mode offline | **TERBUKTI** | Tidak ada antrean permintaan offline / penyimpanan respons. Pengecualian parsial: NUS-01 (kartu terbaru bertahan) dan `isStale` di 5 layar. |
| Token instal plaintext di DataStore | **TERBUKTI** | `SettingsRepository.kt:49-50` — `AI_TOKEN = stringPreferencesKey("ai_install_token")`, `AI_TOKEN_EXPIRES`; `saveAiToken()` (`:129`) menulis token mentah. Token di-cache juga di memori `AiClient` (`:157-159`). Komentar kode mengakui ini disengaja; tetap permukaan serangan di perangkat root. → A5-B04 |
| Room tanpa SQLCipher | **TERBUKTI** | `AppDatabase.kt:13-62` — `Room.databaseBuilder` tanpa `SupportFactory`/passphrase; grep `sqlcipher|passphrase` di main + gradle = 0. Riwayat/favorit plaintext di disk. → A5-B04 |
| UploadQueue bukan WorkManager | **TERBUKTI** | `UploadQueue.kt:60-70` — komentar kode sendiri: "Bukan oleh WorkManager"; `processPending` hanya dipanggil manual dari UI/Pengaturan (`HistoryScreen.kt:573`, `CloudConnectionsCard.kt:721`, `ToolResultExportHandlers.kt:376`). Tanpa unggah paralel, tanpa resumable Drive, tanpa multipart >5 GB. Plus bug RUNNING-terjebak (A5-B01). |

---

## 4. Area demi area — hasil audit

### 4.1 Yang sudah baik (jangan dirusak saat perbaikan)

- **Kejujuran data.** Tidak ada mock yang disajikan sebagai data nyata: semua hasil
  gateway membawa flag `mock` dan UI menampilkan "MOCK"; jadwal sholat tidak
  pernah dikarang (`PrayerTimesApi.kt:35`); `NusantaraHttp` membedakan NETWORK /
  HTTP / INVALID_RESPONSE dengan pesan id/en yang menyebut nama layanan.
- **Parsing defensif.** `ignoreUnknownKeys = true` + `isLenient` di semua parser;
  angka BMKG dibaca sebagai `JsonPrimitive` agar null tidak menggagalkan decode
  (`BmkgCuacaApi.kt`); suhu/humiditas null ditampilkan kosong, bukan 0 °C/0 %
  (komentar eksplisit di `WeatherSlot`); `parseLatest` gagal keras bila gempa
  terbaru tidak valid sementara `parseRecent` membuang entri rusak per-item
  (`BmkgGempaApi.kt:57-76`).
- **Error UI konsisten.** Ke-14 layar API memakai `UtilityErrorCard` + tombol coba
  lagi; semua memakai `collectAsStateWithLifecycle()` (grep `collectAsState()` di
  main = 0 hasil).
- **Retry gateway matang.** Backoff eksponensial, hormat `retry-after`, refresh token
  sekali saat 401, pembatalan coroutine membatalkan panggilan HTTP.
- **Registry terlindungi.** `ToolRegistry.duplicateIds()` + tes mengunci 182 tool
  unik (`ToolRegistryTest.kt:13-34`) — risiko "tool hilang diam-diam via distinctBy"
  (R9) sudah dimitigasi oleh guard + tes, bukan lagi sekadar harapan.
- **Keamanan kredensial cloud sudah benar.** `SecretBox` (AES-256-GCM, kunci master
  AndroidKeystore) dipakai `CloudCredentialStore`; OAuth PKCE tanpa client secret
  dengan verifikasi `state`; tidak ada API key provider di APK.

### 4.2 Verifikasi cacat design system (baseline §8 / DESIGN-SYSTEM §3.3, §9)

| # | Cacat yang didokumentasi | Status di kode saat ini | Bukti |
|---|---|---|---|
| 1 | `GroupGridCard` warna grup mentah | **SUDAH DIPERBAIKI** | `HomeScreen.kt:590` — `val safeAccent = …contrastSafeAccent(accent)`; dipakai untuk tint ikon + teks jumlah. Warna mentah hanya tersisa di background tint alpha 0,12–0,14 (bukan teks/ikon) — dapat diterima. `docs/DESIGN-SYSTEM.md` §3.3 masih mengklaim belum diperbaiki → drift dokumen. |
| 2 | `ResultItemRow` warna grup mentah | **MASIH HIDUP** | `ToolResultComponents.kt:753-800` — `HariMuColors.GroupVideo/GroupAudio/GroupPdf/GroupConverter` dipakai langsung sebagai `tint = color` tanpa `contrastSafeAccent`. Di tema terang, rasio kontras ikon kecil < 3:1. → A5-B11 |
| 3 | `HariMuTopBar` judul statis "HariMu" | **SUDAH DIPERBAIKI** | Komponen menerima `title: String` (`DesignChrome.kt:90-94`); semua 7 call site meneruskan judul destinasi (`MainActivity.kt:312` `stringResource(topBarTitleRes)`; `ToolScreen.kt:324` `tool.title(isEnglish)`). `title = toolId` hanya di cabang "tool tidak ditemukan" (`ToolScreen.kt:97`) — wajar sebagai diagnostik. |
| 4 | `TextResultPreview` `readText()` sinkron di komposisi | **SUDAH DIPERBAIKI** | `ToolResultComponents.kt:399-427` — kini `LaunchedEffect` + `withContext(Dispatchers.IO)`, batas 65.536 karakter + indikator terpotong. |
| 5 | `SettingsScreen` scan disk sinkron di `remember` | **SUDAH DIPERBAIKI** | `SettingsScreen.kt:137-149` — `refreshStorageAndModels()` memakai `withContext(Dispatchers.IO)` di dalam `LaunchedEffect(Unit)`. |
| 6 | `AudioStudioScreen` campur px/dp untuk playhead | **SUDAH DIPERBAIKI** | `AudioTimelineTrack.kt:109-110,116-117,122,137,416-418` — `AudioTimelineMath` + konversi eksplisit via `with(density)`. |
| 7 | `collectAsState()` (bukan `collectAsStateWithLifecycle`) | **SUDAH DIPERBAIKI** | grep `collectAsState()` di `app/src/main` = 0; semua layar memakai `collectAsStateWithLifecycle()`. |

**Tetapi kelas cacat yang sama (§9.1: larangan I/O file di komposisi) masih hidup
di tempat lain** — lihat A5-B10: `ResultItemRow` (`exists()`/:761, `length()`/:804),
meta preview gambar/audio (`ToolResultComponents.kt:204,207,281,446`),
`ConverterQueueComponents.kt:388,415,473,557`, `JobCenterComponents.kt:323,394`.
Dua target bernama di §9 sudah diperbaiki, tetapi polanya belum diberantas.

### 4.3 Grup Nusantara (NUS-01…12) — ringkasan per tool

| Tool | Keadaan | Catatan audit |
|---|---|---|
| NUS-01 Gempa | Baik, 1 celah | `gempadirasakan.json` tidak dipakai (A5-B12); fallback parsial daftar→[terbaru] tanpa penanda (A5-B14); `isStale` ada. |
| NUS-02 Cuaca BMKG | Baik | Drill 4 tingkat (provinsi→desa) + adm4 langsung; parsing defensif; `isStale` ada. Tanpa prakiraan per jam/harian (F3-B-06, bukan bug). |
| NUS-03 Wilayah | Baik | Paging desa (satu-satunya paging Nusantara selain NUS-07). |
| NUS-04 Pahlawan | Lengkap, tanpa cari | Daftar statis tanpa pencarian client-side (F3-B-05, bukan bug). |
| NUS-05 Gunung | Lengkap, tanpa cari | Sama seperti NUS-04 (F3-B-05). |
| NUS-06 Doa Harian | Baik | Tanpa `isStale` (A5-B09). |
| NUS-07 Sekolah | Baik | Paging 5/halaman + dedup NPSN; tanpa filter (B-09 aman, §3.2); tanpa `isStale`; pencarian <3 karakter diam-diam tidak jalan (A5-B18). |
| NUS-08 Kamus Sunda | Baik | Respons kosong = "tidak ditemukan" (sengaja). Tanpa `isStale`. |
| NUS-09 TTS | Baik | Sama seperti NUS-08. Tanpa `isStale`. |
| NUS-10 Al-Qur'an | Baik | Surah + ayat + audio; tanpa `isStale`; tanpa pilihan edisi/terjemahan (F3-B-03, bukan bug). |
| NUS-11 Klasemen | **Sudah lengkap** | Pemilih musim sudah ada (§3.1). Tanpa `isStale`; tampilan musim basi saat ganti musim gagal (A5-B08). |
| NUS-12 Pesantren | Baik | Drill 3 tingkat + pencarian client-side + retry per tingkat (`PesantrenViewModel.kt:117-127`). Tanpa `isStale`. |

### 4.4 Grup CORE API (CORE-12…16 + gateway)

- **CORE-12 Cuaca (gateway):** hanya kondisi saat ini; Open-Meteo non-komersial
  (blocker komersialisasi, baseline §5.4/R6) — bukan bug kode, dicatat untuk Agent 11.
- **CORE-13 Kurs (gateway):** memakai Frankfurter (gratis termasuk komersial);
  tanpa tren historis (F3-B-01, bukan bug).
- **CORE-14 Kamus (gateway):** data dibuang di gateway (A5-B05); deskripsi
  Wiktionary (A5-B25); tanpa audio pelafalan (konsekuensi A5-B05).
- **CORE-15 Sholat:** tanpa fallback + tanpa cache + tanpa ingatan kota terakhir
  (A5-B03, A5-B13). Error handling-nya sendiri bagus (5 jenis error, tanpa
  mengarang jadwal).
- **CORE-16 Kode Pos:** payload tak terbatas (A5-B06); tanpa debounce tidak menjadi
  masalah karena pencarian eksplisit via tombol/`ImeAction`
  (`AreaLookupScreen.kt:94,110,148`).

### 4.5 Cloud, job, dan storage

- **UploadQueue:** bug RUNNING-terjebak (A5-B01); bukan WorkManager; UI hanya
  menampilkan 5 tugas pertama (A5-B24); tulis-ulang `queue.json` utuh per update
  (A5-B23). Retry policy-nya sendiri teruji unit (`UploadRetryPolicy`, 2s/8s/30s,
  maks 3×) dan komentar batasnya jujur.
- **JobManager/ToolViewModel:** error + retry sudah baik (lihat §3.3.3); jalur
  `requiresModel`/`heavyBackground` tidak pernah dieksekusi karena tidak ada tool
  yang meng-override default-nya (A5-B16).
- **Room:** v5, 6 entitas, `exportSchema = true`, hanya `MIGRATION_4_5`; tanpa
  SQLCipher (A5-B04); tanpa indeks eksplisit yang terverifikasi bermasalah —
  tidak diklaim sebagai temuan (butuh profiling).
- **File:** penamaan keluaran konsisten; temp dibersihkan saat startup; cek ruang
  disk sebelum eksekusi (`FileStorageManager.kt`, 217 baris).

### 4.6 Aksesibilitas (spot-check, bukan audit penuh)

- 240 kemunculan `contentDescription = null` di main — mayoritas ikon dekoratif
  di samping teks (benar; contoh `AudioClipInspector.kt:280` ikon Refresh di
  dalam `TextButton` berlabel "Reset gain" — TalkBack membaca teks tombol).
- Judul layar memakai `semantics { heading() }` (`DesignChrome.kt:117`).
- `minTouchTarget 48dp` adalah token; `minimumInteractiveComponentSize()` dipakai
  di tombol-tombol hasil (mis. `ToolResultComponents.kt`).
- **Tidak ditemukan** pelanggaran aksesibilitas yang terbukti dari kode pada
  pemeriksaan ini. Audit TalkBack runtime (navigasi nyata, urutan fokus, label
  tombol ikon tanpa teks) **belum dilakukan** — lihat §8.

### 4.7 Cakupan pengujian (yang teramati dari struktur tes)

- 44 file unit (369 `@Test`) + 7 file instrumented (22 `@Test`) + gateway vitest
  44 `test()` (vs 42/42 pada run terakhir tercatat — selisih 2 belum dijelaskan,
  drift D11 untuk Agent 13/17).
- Yang **terliput baik:** parsing respons nyata semua tool Nusantara
  (`NusantaraPhase2Test`, `NusantaraTest`), error mapping (`PrayerTimesTest`),
  registry (182 tool unik), keamanan cloud (`B12SettingsCloudAiSecurityTest`),
  aksesibilitas/adaptif (`B14AccessibilityAdaptiveTest`, `P13UxAndAccessibilityTest`).
- Yang **tidak ditemukan tes langsungnya** (grep nama kelas di `app/src/test` +
  `app/src/androidTest`): `AiClient` (hanya lewat integrasi), `UploadQueue`
  (hanya `UploadRetryPolicy` yang teruji unit — perilaku RUNNING-terjebak tidak
  tertangkap tes), `CloudUploader`/`SigV4`/`OAuthPkce` (hanya tersentuh sebagian
  lewat B12), `ModelManager` (tidak ada tes — konsisten dengan
  `downloadUrls = emptyMap()`), skenario "proses mati saat unggah berjalan".
- Tidak ada tes yang mengunci perilaku `isStale` di 9 ViewModel tanpa penanda basi.

---

## 5. Temuan menurut severity (ringkas — detail di 05-BUGS-AND-DEFECTS.md)

| Severity | Jumlah | ID |
|---|---|---|
| CRITICAL | 0 | — |
| HIGH | 7 | A5-B01…B07 |
| MEDIUM | 10 | A5-B08…B17 |
| LOW | 12 | A5-B18…B29 |
| **Total** | **29** | |

10 temuan teratas (diurutkan menurut dampak pengguna × frekuensi × risiko):

1. **A5-B01 (HIGH)** — UploadQueue: tugas `RUNNING` terjebak selamanya bila proses
   mati; tanpa retry/hapus di UI.
2. **A5-B02 (HIGH)** — Tanpa cache/retry/offline di 3 klien langsung (14 tool).
3. **A5-B03 (HIGH)** — CORE-15: satu provider MyQuran, tanpa fallback/cache.
4. **A5-B04 (HIGH)** — Token instal plaintext di DataStore; Room plaintext.
5. **A5-B05 (HIGH)** — CORE-14: gateway membuang sinonim/contoh/audio (+ potong
   3 definisi × 4 makna).
6. **A5-B06 (HIGH)** — CORE-16: payload 503 KB tanpa paging/batas.
7. **A5-B07 (HIGH)** — 6 klien OkHttp terpisah, timeout/retry tidak konsisten.
8. **A5-B08 (MEDIUM)** — NUS-11: ganti musim gagal → tabel musim lama tetap tampil
   tanpa penanda basi.
9. **A5-B09 (MEDIUM)** — 9 dari 14 ViewModel API tanpa penanda `isStale`.
10. **A5-B10 (MEDIUM)** — I/O file (`exists()`/`length()`) di dalam komposisi di
    3 komponen hasil.

---

## 6. Asumsi audit

1. Kode di salinan kerja lokal = kode commit final `4d6995f` untuk `app/src`
   (diff kosong vs `4d6995f`); file `.github/workflows/android-ci.yml` lokal
   berbeda dari remote (langkah keystore hanya lokal — diketahui dari Fase 0,
   tidak memengaruhi audit ini).
2. Fixture JSON di `NusantaraPhase2Test.kt` adalah salinan respons asli provider
   (komentar file menyatakan demikian) — dipakai sebagai bukti field B-09.
3. Status operasional provider mengikuti verifikasi Fase 2 (2026-12-01); audit ini
   tidak menguji ulang endpoint (tidak ada panggilan jaringan yang dilakukan).
4. Gateway diasumsikan **belum terverifikasi ter-deploy** (baseline §4.2) — semua
   temuan gateway dinilai dengan asumsi itu; bila deploy sudah live, severity
   A5-B05 naik (data yang dibuang kini berdampak pada pengguna nyata).
5. Estimasi biaya di `05-REPAIR-PLAN.md` adalah perkiraan kasar (hari-kerja
   insinyur), bukan komitmen.

---

## 7. Blocker audit

Tidak ada blocker yang menghentikan audit. Catatan:

- **Tidak ada emulator/perangkat** di VM ini (tanpa KVM — sudah diverifikasi
  pada pekerjaan sebelumnya) sehingga perilaku visual/runtime tidak dapat
  diamati langsung; semua temuan berbasis kode.
- **Gateway tidak dapat diuji live** dari audit ini (URL gateway default kosong;
  deploy belum terverifikasi) — perilaku runtime 26 tool cloud dinilai dari
  kode klien + kode Worker saja.

---

## 8. Butuh verifikasi runtime (bukan ditebak)

| # | Item | Alasan | Cara verifikasi |
|---|---|---|---|
| RV-01 | TalkBack: urutan fokus, label tombol ikon tanpa teks, pengumuman error/stale | Tidak dapat dinilai dari kode statis | Perangkat/emulator + TalkBack, jalankan 14 layar API |
| RV-02 | Jank akibat `File.exists()`/`length()` di komposisi (A5-B10) | Dampaknya tergantung kecepatan storage perangkat | Macrobenchmark / systrace saat scroll hasil |
| RV-03 | Kontras aktual `ResultItemRow` di tema terang (A5-B11) | Rasio kontras perlu diukur pada warna render | Screenshot tema terang + pengukur kontras WCAG |
| RV-04 | Perilaku nyata CORE-15 saat MyQuran mati >1 hari | Fallback C04 (statically) 404 untuk Des 2026 — perlu cek file bulan berjalan | Panggilan live ke kedua provider |
| RV-05 | Deploy gateway live atau tidak | Menentukan apakah A5-B05 berdampak pada pengguna sekarang | `GET /v1/health` ke URL produksi + 1 panggilan `/v1/dictionary` ber-auth |
| RV-06 | Ukuran payload nyata CORE-16 untuk kata kunci umum saat ini | Angka 503 KB dari Fase 2 (2026-12-01) dapat berubah | Panggilan live `alamat.thecloudalert.com` |
| RV-07 | Perilaku UploadQueue saat proses dibunuh di tengah unggah | Membuktikan A5-B01 secara runtime | Bunuh proses saat `RUNNING`, buka ulang, lihat status tugas |
| RV-08 | Waktu tunggu nyata pengguna saat jaringan mati (timeout 15–25 dtk) | Mengonfirmasi A5-B17 terasa oleh pengguna | Matikan jaringan, buka layar NUS, ukur waktu sampai kartu error |

---

## 9. Rekomendasi titik mulai Fase 6 (untuk Agent 6)

1. **Desain lapisan HTTP bersama dulu** (kontrak: timeout per operasi, retry,
   `ConnectivityManager` pre-check, cache, error mapping) — karena A5-B02/B07
   adalah akar dari separuh temuan HIGH/MEDIUM. Jangan biarkan Fase 7 menambah
   tool API baru di atas 4–6 klien yang terpisah.
2. **Putuskan nasib UploadQueue** (WorkManager vs perbaikan `RUNNING`-reset +
   pemulihan saat startup) sebelum fitur cloud baru apa pun — A5-B01 adalah
   satu-satunya bug tanpa jalur pemulihan.
3. **Kontrak provider fallback** untuk CORE-15 (dan pola umumnya) — A5-B03.
4. **Keputusan keamanan (Agent 11):** token instal ke SecretBox + evaluasi
   SQLCipher — A5-B04. Jangan biarkan Fase 7 menyimpan kredensial baru di
   DataStore biasa.
5. **Kontrak respons kamus gateway** (field sinonim/contoh/audio) — A5-B05 —
   karena memengaruhi model `AiDictionaryResult` dan UI CORE-14.
6. **Tutup B-07 sebagai selesai; lanjutkan B-09** sebagai quick win (field sudah
   terbukti ada).
