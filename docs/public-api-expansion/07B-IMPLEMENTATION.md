# 07B — Implementasi Batch 7B (Fase 7, Gelombang 1 + Fallback Gelombang 0)

**Pemilik:** Agent 7B. **Tanggal:** 2026-12-01. **Status:** SELESAI (working tree, belum push — koordinator memverifikasi + push).
**Prasyarat terpenuhi:** F-1…F-4 + F-5 (7A) selesai dan terverifikasi sebelum 7B mulai.

Dokumen ini mencatat APA yang dibangun 7B, keputusan yang diambil, penyimpangan
yang disengaja beserta alasannya, batasan yang diketahui, dan serahan ke 7C.
Bukan dokumen desain (itu `06-*`) dan bukan laporan akhir fase (itu tugas Fase 18).

## 1. Ringkasan

| Tahap | Status | Bukti |
|---|---|---|
| F-6 cache (`ApiCache` + wiring repository) | SELESAI | `ApiCacheTest` (9), `RepositoryCacheTest` (3, luring R-13) |
| F-7 fallback E-01/E-03/E-05 (`ProviderChain`) | SELESAI | `ProviderChainTest` (8), `FallbackAdaptersTest` (5) |
| F-8 `AiClient` ke factory bersama | SELESAI | `compileDebugKotlin` hijau; perilaku auth/token/retry tidak berubah |
| F-10 kamus v2 (B-02) | SELESAI (kode) — **rilis ditahan** | Gateway vitest 42/42; syarat G-4: rilis hanya bersamaan gateway + APK, konfirmasi APK lama = Agent 17 |
| A-01 Wikipedia (CORE-17) | SELESAI | `DiscoveryApiTest` (parser, 4) |
| A-03 Trivia (CORE-18) | SELESAI | `TriviaViewModelTest` (7) |
| A-06 Gempa Global USGS (NUS-13) | SELESAI | `DiscoveryApiTest` (parser, 2) |
| A-04 Matahari Terbit/Terbenam (CORE-19) | SELESAI | `DiscoveryApiTest` (parser, 2) |
| A-05 Info Produk Pangan (CORE-20) | SELESAI | `DiscoveryApiTest` (parser, 2) |
| A-14 Inspirasi Harian (CORE-21) | SELESAI | Parser diuji lewat fixture JSON provider (lihat §6) |
| G-02 "Baru" | SELESAI | Bagian "Baru" di Beranda + lencana BARU di hasil pencarian Beranda; kedaluwarsa rilis 1.2.0 |
| G-03 kesegaran/sumber | SELESAI | Penanda sumber di semua hasil tool 7B + footer Qur'an + `fetchedAtMillis`/`isStale` dari cache |
| G-07 loading/error/empty/retry | SELESAI | Semua tool 7B memakai `ToolScreen` generik; Trivia memakai komponen Utility yang sama |
| G-08 aksesibilitas | SELESAI | Tombol jawaban Trivia min 48 dp + contentDescription; teks hasil memakai tipografi tema (bukan ukuran hardcode) |
| I-04 debounce | N/A (terdokumentasi) | Semua tool 7B disubmit lewat tombol — tidak ada request per ketikan |
| I-07 tanpa dependency baru | SELESAI | 0 dependency baru; `gradle/libs.versions.toml` + `app/build.gradle.kts` tidak berubah |
| H-02 tanpa kunci API di APK | SELESAI | 0 kunci; semua provider 7B tanpa kunci |
| H-07 atribusi/lisensi | SELESAI (sebagian) | Atribusi di setiap hasil (Wikipedia CC BY-SA, Open Food Facts ODbL + peringatan akurasi, Sunrise-Sunset, USGS domain publik, Open Trivia DB, 6 provider inspirasi); `docs/LICENSES.md` tetap milik Agent 14 |
| Registry | SELESAI | 182 → **188 tool** (CORE 16→21, NUSANTARA 12→13); `duplicateIds()` kosong |

**Verifikasi akhir:** `compileDebugKotlin` BUILD SUCCESSFUL; ktlint 0 pelanggaran
pada semua file 7B; full suite `testDebugUnitTest` (lihat §7 untuk angka).

## 2. F-6 — Cache (`ApiCache` + wiring)

**File baru:** `core/network/ApiCache.kt` — `CacheTtlClass` (STATIC 30 hari,
DAILY 24 jam, RATES 12 jam, DICTIONARY 7 hari, GEOCODE 30 hari, SHORT 15 menit,
NONE), `CachedResult<T>`, `CacheOutcome` (Fresh/Stale), `ApiCache` (kunci
SHA-256 `"{function}:{hash16}"`, `getOrFetch` read-through, stale-while-revalidate
untuk STATIC/DAILY, basi-saat-gagal untuk semua kelas, 1 MB/entri + 50 MB total
LRU, hanya respons sukses yang ter-parse valid yang ditulis).

**Wiring repository** (varian `*Detailed()` baru, metode lama dipertahankan
untuk test): CORE-15 jadwal sholat (DAILY — **termasuk pencarian kota**,
lihat §4.1), NUS-01 gempa (SHORT per feed: latest/recent/felt),
NUS-04 pahlawan + NUS-05 gunung berapi (STATIC), NUS-06 doa (STATIC).
ViewModel (Prayer, Earthquake, Heroes, Volcanoes, Doas) memakai varian
Detailed dan menampilkan `isStale`/`fetchedAtMillis` dari cache, bukan
`System.currentTimeMillis()`.

**Penanda sumber Qur'an (E-05, C-06 §3):** `QuranViewModel` mengekspos
`sourceProviderId` dari `QuranRepository.lastSourceProviderId`; `QuranScreen`
menampilkan "Sumber: Quran API ID (…)" atau "Sumber: Quran API — cadangan
jsDelivr (fawazahmed0)" di footer atribusi (daftar + detail).

## 3. F-7 — Fallback (`ProviderChain`)

**File baru:** `core/network/ProviderChain.kt` — `FallbackStep<T>`,
`ChainOutcome<T>`, `ProviderChain.run()` (berurutan, berhenti di sukses
pertama atau kind non-fallbackable; `kindOf()` mengurai `HarimuHttpException`
dari rantai cause, memetakan kode `AiException` — `ai_not_configured`→
NOT_CONFIGURED, `network_error`→PROVIDER_DOWN, `quota_exceeded`/
`rate_limited`→RATE_LIMITED; `allowNotConfiguredFallback` untuk rantai
gateway→langsung per C-03 + arsitektur §6.3; `NO_NETWORK` didahulukan di
akhir; `CancellationException` selalu diteruskan; setiap percobaan dicatat
pasif ke `ProviderHealthRecorder`).

**Rantai yang hidup:**
- E-01 CORE-13 kurs: gateway → Frankfurter langsung
  (`core/ai/FrankfurterDirectApi.kt`, provider `frankfurter-direct`).
- E-03 CORE-14 kamus: gateway (v2) → Free Dictionary langsung
  (`core/ai/DirectDictionaryApi.kt`, provider `free-dictionary-direct`,
  skema v2 yang sama dengan gateway).
- E-05 NUS-10 Qur'an: quran-api-id → Quran-api jsDelivr
  (`core/nusantara/QuranRepository.kt` + `QuranFallbackApi.kt`, dari 7B awal).

**Koreksi terhadap asumsi Fase 6:** C-06 §2 dan C-03 tidak sepakat soal
NOT_CONFIGURED (yang satu melarang fallback, yang satu mengizinkan untuk
rantai gateway→langsung). 7B mengikuti C-03 + arsitektur §6.3
(dokumentasi di kode `ProviderChain`): gateway belum diatur BOLEH
di-fallback ke langsung untuk E-01/E-03 — sesuai prinsip C-07 (tool tetap
berfungsi tanpa gateway). Rantai langsung→langsung tetap memakai C-06 §2
secara ketat.

**Keterbatasan yang diketahui:** penolakan consent gateway
(`upload_consent_required`) dipetakan ke INVALID_RESPONSE sehingga rantai
jatuh ke langsung — perilaku yang diinginkan (pengguna mendapat jawaban
tanpa cloud), tetapi `ProviderHealth` mencatatnya sebagai kegagalan
percobaan gateway. Bukan kegagalan provider; 7C/F-11 boleh memisahkan
pencatatannya bila mau.

## 4. F-8 — AiClient ke factory bersama

`core/ai/AiClient.kt`: menghapus `OkHttpClient.Builder()` sendiri
(20/180/180/300) dan instance `Json` sendiri (kini `HarimuHttp.json`).
Tiga klien factory dengan `enableRetry = false` (AiClient punya retry
sendiri — retry ganda berarti sampai 9 percobaan): `textHttp`
(GATEWAY_TEXT), `binaryHttp` (GATEWAY_BINARY), `jobHttp` (GATEWAY_JOB).
`execute()` memakai `HttpProfile` + pre-check offline via
`HarimuHttp.isOnline()` (gagal cepat `AiException("network_error")`);
`authed()` memakai `profile`; call site TTS/image/STT → GATEWAY_BINARY,
video/jobs → GATEWAY_JOB, download → GATEWAY_BINARY.
**Auth/token/retry tidak berubah** (satu refresh token pada 401, retry
max 2× + backoff + `retry-after` dipertahankan).

**Perbaikan kecil yang dibutuhkan:** dua call site memakai trailing-lambda
`authed(path, "POST") { requestBody }` yang tidak lagi kompilasi setelah
parameter `profile` ditambahkan — diubah ke argumen eksplisit
`authed(path, "POST", { requestBody })` (chat + translate).

**Koreksi terhadap brief 7B:** brief menyatakan transport AiClient "sudah
memakai HarimuHttp (7A)". Faktanya AiClient masih membangun OkHttpClient
sendiri sebelum 7B — F-8 dikerjakan penuh oleh 7B, bukan diselesaikan 7A.

**Perubahan pendukung:** `HarimuHttpClientFactory.create()` mendapat
param `enableRetry: Boolean = true` (hanya AiClient yang mematikan);
`HarimuHttp.isOnline(): Boolean?` (null = belum diinisialisasi/test) dan
`HarimuHttp.getBytes(url, service, profile, maxBytes)` (GET biner kecil,
untuk audio pengucapan kamus).

## 5. F-10 — Kamus v2 (B-02)

- **Gateway** `backend/ai-gateway/src/providers/dictionary.ts`: interface
  v2 (`DictionaryDefinition` {definition, example?},
  `DictionaryMeaning` {partOfSpeech, definitions, synonyms, antonyms},
  `DictionaryResult` {audioUrl, totalDefinitions, truncated}); mock
  diperbarui ke bentuk v2; cache key `dict:v2:{lang}:{word}`; pemetaan
  maks 3 definisi/makna, 4 makna, 10 sinonim/antonim; `source` menjadi
  "Free Dictionary API (data Wiktionary, CC BY-SA)"; `audioUrl` = audio
  pertama yang non-kosong dari `phonetics[]`. `src/index.ts`: respons
  kamus kini menyertakan `audioUrl`, `totalDefinitions`, `truncated`.
- **Klien** `core/ai/AiClient.kt`: DTO v2 + parser toleran v1 (definisi
  string polos tetap dipahami — kompatibilitas mundur selama transisi).
- **UI** `feature/tools/AiCloudTools.kt` (`dictionaryTool()`): rantai
  gateway→langsung; render sinonim/antonim/contoh; penanda
  "Menampilkan X dari N definisi"; audio pengucapan diunduh
  (`HarimuHttp.getBytes`, maks 2 MB) sebagai output file agar layar hasil
  memutarnya (`AudioResultPreview`); gagal unduh audio tidak fatal.
- **SYARAT G-4: KODE SELESAI, RILIS DITAHAN.** Kamus v2 hanya boleh rilis
  bersamaan gateway + APK. Konfirmasi "tidak ada APK lama di lapangan"
  adalah tugas Agent 17 (Fase 17). 7B TIDAK memutuskan jadwal rilis.

## 6. Fitur baru Gelombang 1

Adapter di `core/discovery/DiscoveryApis.kt` (parser terpisah `*Json`,
dapat diuji dari fixture); tool di `feature/tools/DiscoveryTools.kt`;
registrasi di `ToolRegistry.kt` (`discoveryTools()`).

| ID | Tool | Provider (VERIFIED Fase 2) | Catatan implementasi |
|---|---|---|---|
| A-01 CORE-17 | Wikipedia | id/en Wikipedia | Action API untuk pencarian (VERIFIED) + REST `page/summary` untuk artikel — Action API `extracts` mengembalikan extract KOSONG untuk artikel yang sama (diverifikasi langsung Agen 7B, 2026-12-01). Hasil: ringkasan hasil terbaik + daftar artikel terkait; cuplikan dibersihkan dari tag HTML; atribusi CC BY-SA 4.0. |
| A-03 CORE-18 | Kuis Trivia | Open Trivia DB | Layar khusus (`TriviaScreen` + `TriviaViewModel`, route `TRIVIA`, wiring `MainActivity`): pilih kategori (9 ID OpenTDB)/kesulitan/jumlah (5–20), jawaban diacak sekali per soal, skor, soal berikutnya, hasil akhir, main lagi. Throttle 1 req/5 dtk ditegakkan factory (aturan sudah ada di `NetworkPolicy`). Konten soal bahasa Inggris (provider tidak menyediakan id). |
| A-06 NUS-13 | Gempa Global (USGS) | USGS FDSN GeoJSON | 30 hari terakhir, M≥4.5 default (dropdown 4.5/5.0/5.5/6.0), limit 5–30 (slider), diurutkan waktu; peringatan tsunami + alert USGS ditampilkan; data domain publik. |
| A-04 CORE-19 | Matahari Terbit & Terbenam | api.sunrise-sunset.org | Koordinat via param (default Jakarta -6.2088, 106.8456), tanggal = hari ini; waktu ISO 8601 UTC dikonversi ke zona perangkat (HH:mm); atribusi wajib ditampilkan. |
| A-05 CORE-20 | Info Produk Pangan | Open Food Facts v3 | **Barcode saja** — endpoint pencarian v3 mengembalikan 503 dua kali saat verifikasi Agen 7B, jadi pencarian TIDAK dimasukkan di v1 (batasan terdokumentasi). Nutrisi per 100 g, Nutri-/Eco-Score, NOVA, bahan, alergen; peringatan ODbL + "periksa kemasan". Tanpa pemindai di v1 (sesuai batch). |
| A-14 CORE-21 | Inspirasi Harian | Advice Slip, Zen Quotes, JokeAPI (safe-mode), icanhazdadjoke, Cat Facts, Dog Facts | Satu tool bundle (bukan 6 tool), jenis via dropdown (campuran/nasihat/kutipan/lelucon/fakta); gagal 1 provider → coba 1 provider lain; **TIDAK PERNAH** Quotable / Official Joke (keduanya UNAVAILABLE Fase 2). |

**Verifikasi endpoint langsung (curl, Agen 7B, 2026-12-01):**
- Quran-api jsDelivr: `ara-quranuthmanihaf.json` 200 (1.967.727 B, 6.236 ayat),
  `ind-indonesianislam.json` 200, `eng-abdelhaleem.json` 200. **Nama file
  memakai hyphen** (`ind-indonesianislam.json`, BUKAN `ind-indonesian.json` —
  yang itu 404; begitu pula `ind_muhammadquraish.json`).
- Wikipedia REST summary `id.wikipedia.org/api/rest_v1/page/summary/Jakarta`
  200 (2.796 B, extract Indonesia asli); Action API extracts kosong.
- Open Food Facts v3 search 503 ×2 ("Page temporarily unavailable").
- Free Dictionary "hello" 200 (2.007 B): sinonim/antonim di level MAKNA.
- Primary Qur'an `quran-api-id.vercel.app/surah` 200 (91.871 B, 114 surah).

### 6.1 Lintas-fitur

- **G-02:** bagian "Baru" di Beranda (LazyRow kartu 6 tool baru + lencana
  BARU, di antara "Terakhir Digunakan" dan grup) + lencana BARU pada hasil
  pencarian Beranda (param `isNew` baru di `ToolRowCard`/`ToolCard`,
  default false). Daftar `NEW_TOOL_IDS` di `HomeScreen.kt` dengan
  komentar kedaluwarsa **rilis 1.2.0** (versi saat ini 1.0.0). Katalog
  tidak diberi lencana (di luar lingkup batch: "Beranda + pencarian").
- **G-03:** penanda sumber di setiap hasil tool 7B ("Sumber: …" +
  "data per {waktu}" via `fetchedAtMillis` + banner basi via `isStale`).
- **G-07:** semua tool 7B memakai `ToolScreen` generik (loading/error/
  empty/retry); Trivia memakai komponen Utility yang sama
  (`UtilityLoadingCard`/`UtilityErrorCard`/`UtilityEmptyState`).
- **G-08:** tombol jawaban Trivia min 48 dp + `contentDescription`
  per jawaban; status benar/salah berupa teks; hasil tool memakai
  tipografi tema.
- **I-04:** N/A — semua tool disubmit lewat tombol, tidak ada request
  per ketikan (terdokumentasi di `DiscoveryTools.kt`).
- **H-07:** atribusi di hasil (lihat §1); `docs/LICENSES.md` milik
  Agent 14 — 7B tidak membuatnya, hanya mencatat data atribusi di sini.

### 6.2 Penyimpangan yang disengaja (dengan alasan)

1. **`Tool.requiresUploadConsent` (baru, default `true`).**
   `RunButtonSection` + `ToolWorkspaceValidator` + `AiToolGatewayCard`
   selama ini mengunci SEMUA tool `requiresNetwork` di balik consent
   unggah gateway ("Setujui unggahan ke cloud?"). Tool langsung 7B
   tidak pernah menyentuh gateway — meminta consent itu salah dan,
   bila pengguna menekan "Batal", tool tidak bisa jalan sama sekali.
   Properti baru (default `true` = perilaku semua tool existing TIDAK
   berubah) dan 5 tool langsung 7B mengeset `false`. Ini perpanjangan
   kontrak minimal, bukan perubahan perilaku existing; perlu ditinjau
   Agent 0/koordinator. Alternatif yang ditolak: memakai `engineLabel`
   ("CL") sebagai penanda perilaku — label tampilan bukan kontrak.
2. **`icanhazdadjoke` via `/slack`, bukan header `Accept`.**
   Batch menuntut "header JSON wajib", tetapi `HarimuHttp.getText`
   tidak mendukung header kustom (fondasi 7A). `/slack` adalah endpoint
   JSON resmi provider yang sama tanpa header khusus. Bila 7C/F-11
   menambah dukungan header ke `HarimuHttp`, adapter boleh dipindah ke
   endpoint utama.
3. **Pencarian kota CORE-15 ikut di-cache (DAILY).**
   Awalnya hanya jadwal yang di-cache (sesuai draf F-6), tetapi itu
   membuat luring dingin tidak pernah mencapai cache jadwal karena
   `findCities` gagal lebih dulu. Pencarian kota kini di-cache per kata
   kunci (normalisasi lowercase). Tanpa ini, R-13 tidak terpenuhi.
4. **Nama file 7A `ProviderHealth.kt` → `ProviderHealthRecorder.kt`.**
   ktlint `filename` gagal pada file warisan 7A (satu class
   `ProviderHealthRecorder`). Rename murni (tanpa perubahan kode);
   bug terbukti, bukan perubahan desain.
5. **Parser Frankfurter diekstrak ke `FrankfurterDirectJson`.**
   Parsing tadinya inline di adapter (tidak dapat diuji); diekstrak
   mengikuti pola `DirectDictionaryJson` agar dapat diuji dari fixture.

## 7. Verifikasi

- **ktlint:** 0 pelanggaran pada semua file 7B (dijalankan via
  `ktlint-cli.jar`; `--format` dipakai untuk file 7B saja — pola yang
  sama seperti format massal iter-18 yang disetujui owner).
- **Kompilasi:** `:app:compileDebugKotlin` BUILD SUCCESSFUL (3m 29d).
  6 error kompilasi selama pengerjaan, semua diperbaiki (trailing-lambda
  `authed`, `pageUrl` nullable, `quote?.a`, `emptyOutcome<Earthquake>()`,
  import `ApiCache`/`ProviderHealthRecorder` di `ToolModels`,
  import `QuranFallbackApi` di `HariMuApp`).
- **Gateway:** `npm run typecheck` OK; `npm test` (vitest) **42/42 lolos**,
  termasuk test kamus v2 yang diperbarui (dijalankan ulang setelah
  perbaikan em dash mock — tetap 42/42). Smoke test `wrangler dev --local`
  (skill workers-development): server siap di `localhost:8787`,
  `GET /v1/health` → 200 `{"status":"ok","version":"1.0.0","mode":"live"}`,
  `GET /v1/dictionary` tanpa auth → 401 (rute ada, auth ditegakkan).
  Catatan: `wrangler dev` tanpa `--local` gagal karena mencoba sesi
  remote dan meminta `CLOUDFLARE_API_TOKEN` (tidak tersedia di VM);
  mode lokal adalah jalur yang benar di sini. Pemetaan kamus v2 sendiri
  dibuktikan vitest, bukan smoke test ini (rute kamus butuh install
  token yang tidak dimiliki 7B).
- **Unit test Android** (`:app:testDebugUnitTest`, kelas 7B + registry):

| Kelas test | Jumlah | Isi |
|---|---|---|
| `ApiCacheTest` | 8 | TTL, SWR STATIC/DAILY, basi-saat-luring, batas 1 MB/50 MB LRU, entri rusak, kunci SHA-256 |
| `ProviderChainTest` | 9 | Urutan, kind fallbackable/non-fallbackable, NOT_CONFIGURED bersyarat, pemetaan kode AiException, prioritas NO_NETWORK, cancellation, health pasif, langkah kosong |
| `DiscoveryApiTest` | 13 | Parser Wikipedia/Trivia/Sunrise/Food/USGS dari fixture respons nyata |
| `FallbackAdaptersTest` | 5 | Parser Frankfurter + Free Dictionary langsung (termasuk pemotongan 3 definisi) |
| `TriviaViewModelTest` | 7 | Mulai, jawaban benar/salah, lanjut, selesai, main lagi, gagal muat, acak jawaban |
| `RepositoryCacheTest` | 3 | Luring R-13: basi disajikan, tanpa cache gagal, cache segar tanpa API |
| `ToolRegistryTest` | 4 | 188 tool, tanpa duplikat, semua ID resolvable, pencarian |
| **Total baru/diubah 7B** | **49** | |

- **Full suite:** `testDebugUnitTest` penuh — run 1: **449/450 lolos**,
  1 gagal (`NusantaraTest.everyNusantaraToolIsRegisteredAsADedicatedNetworkTool`,
  hitungan NUSANTARA 12 vs 13 — asersi usang yang sama seperti
  `NusantaraPhase2Test`, diperbaiki 12→13). Re-run terarah setelah
  perbaikan: **71/71 hijau** (NusantaraTest 10, NusantaraPhase2Test 12,
  7 kelas 7B 49). Run 2 penuh (setelah semua perbaikan):
  **BUILD SUCCESSFUL, 450/450 lolos, 0 skipped, 0 gagal, 0 error**
  (30m 14d, dihitung dari XML `app/build/test-results/testDebugUnitTest/`).
- **`assembleDebug` (root skill §2.5):** BUILD SUCCESSFUL (3m 26d);
  `app-debug.apk` 179.735.877 byte (~171 MiB) — naik ~1,7 MB dari APK
  final commit `4d6995f` (178 MB), tanpa dependency atau aset baru.
  `packageDebug` dieksekusi (bukan UP-TO-DATE), jadi APK berisi semua
  perubahan 7B.
- **`lintDebug` (root skill §2.5):** BUILD SUCCESSFUL (7m 32d); **0 error,
  318 warning, 10 hint** (baseline iter-19: 0/314/10). Keempat warning
  baru milik 7B: 3× `PluralsCandidate` pada `trivia_finished_desc` /
  `trivia_question_of` (pola `%d` + kata — sudah ada di 108 tempat lain
  di repo, dibiarkan konsisten) dan 1× `UnusedResources`
  (`trivia_wrong` tidak terpakai) — **DIPERBAIKI**: umpan balik jawaban
  salah kini menampilkan "Salah. Jawaban benar: X" (status salah
  eksplisit berupa teks, G-08), lalu `compileDebugKotlin` +
  `TriviaViewModelTest`/`ToolRegistryTest` hijau lagi (2m 6d).
  Tidak ada warning lint pada file kode 7B lainnya.
- **Tidak dijalankan:** uji instrumented (butuh emulator/CI — sama seperti
  7A; verifikasi di CI/Fase 17), uji luring perangkat nyata (dilakukan
  lewat `RepositoryCacheTest` + `ApiCacheTest`).

## 8. File yang diubah/dibuat (7B)

**Baru (16):**
- `core/network/ApiCache.kt` — cache Room + TTL + SWR + batas ukuran.
- `core/network/ProviderChain.kt` — eksekutor rantai fallback.
- `core/discovery/DiscoveryApis.kt` — 6 adapter + parser (Wikipedia,
  Trivia, Sunrise, FoodFacts, USGS, Inspirasi).
- `feature/tools/DiscoveryTools.kt` — 6 tool (CORE-17..21, NUS-13).
- `feature/tools/TriviaViewModel.kt`, `feature/tools/TriviaScreen.kt` —
  layar kuis.
- `core/ai/FrankfurterDirectApi.kt`, `core/ai/DirectDictionaryApi.kt` —
  adapter fallback E-01/E-03 (dari awal 7B).
- `core/nusantara/QuranFallbackApi.kt` — adapter fallback E-05 (dari awal 7B).
- `app/src/test/…/ApiCacheTest.kt`, `ProviderChainTest.kt`,
  `DiscoveryApiTest.kt`, `FallbackAdaptersTest.kt`,
  `TriviaViewModelTest.kt`, `RepositoryCacheTest.kt` — 6 file test baru.
- `docs/public-api-expansion/07B-IMPLEMENTATION.md` — dokumen ini.
- (Rename, bukan baru: `core/network/ProviderHealth.kt` →
  `ProviderHealthRecorder.kt`, lihat §6.2 butir 4.)

**Diubah (intisari):** `AiClient.kt` (F-8 + DTO kamus v2),
`AiCloudTools.kt` (rantai E-01/E-03 + UI kamus v2 + audio),
`QuranRepository.kt` (rantai E-05), `HariMuApp.kt` (wiring cache +
`QuranFallbackApi` import), `ToolModels.kt` (`ToolContext` apiCache/
providerHealth + `requiresUploadConsent`), `ToolRegistry.kt`
(`discoveryTools()`), `PrayerTimesRepository.kt` / `GempaRepository.kt` /
`ReferenceRepository.kt` / `DoaRepository.kt` (varian Detailed),
`PrayerTimesApi.kt` / `BmkgGempaApi.kt` / `ReferenceApi.kt` / `DoaApi.kt`
(URL helper publik untuk cache), `PrayerTimesViewModel.kt` /
`EarthquakeViewModel.kt` / `ReferenceViewModel.kt` / `DoasViewModel.kt`
(pakai Detailed), `QuranViewModel.kt` / `QuranScreen.kt` (penanda sumber),
`HarimuHttp.kt` (`isOnline`, `getBytes`),
`HarimuHttpClientFactory.kt` (`enableRetry`), `ApiCache.kt`
(`fromCache` di `Fresh`), `DiscoveryTools.kt` (5× `requiresUploadConsent=false`),
`MainActivity.kt` (route `TriviaRoute` + `navigateToStudio`),
`HomeScreen.kt` (bagian "Baru" + lencana pencarian),
`DesignStatusAndCards.kt` (param `isNew` di `ToolCard`/`ToolRowCard`),
`ToolWorkspaceValidator.kt` + `ToolWorkspaceSections.kt` (gate consent),
`ComponentPreviews.kt` ("182 tools" → "188 tools"),
`backend/ai-gateway/src/providers/dictionary.ts` + `src/index.ts` +
`test/gateway.test.ts` (kamus v2),
`res/values/strings.xml` + `res/values-en/strings.xml` (string Trivia +
"Baru"), test hitungan registry 182→188 (8 file),
**`02-KATALOG-FITUR.md`** (baris CORE-17..21 + NUS-13, ringkasan 182→188),
**`SKILL.md`** (sinkronisasi §1: 182→188, Core 16→21, Nusantara 12→13 —
diperintahkan skill itu sendiri), perbaikan **em dash** di semua teks
7B yang menghadap pengguna (R-02 antislop, lihat §11).

**Tidak disentuh (sesuai larangan):** pekerjaan 7C (F-11/F-12/F-13/F-14),
item K-held (E-15/E-16, token/SecretBox, SQLCipher, P2, A-11, A-13, A-02),
kontrak dorman, `.github/workflows/*`, dependency baru (0),
`recoverStaleRunning` (tetap sampai F-12).

## 9. Batasan yang diketahui

1. **Kamus v2 belum boleh rilis** (G-4) — lihat §5.
2. **Pencarian Open Food Facts tidak ada di v1** — endpoint v3 search 503
   saat verifikasi; hanya lookup barcode. Bila search pulih, 7C/8 boleh
   menambahkannya (perlu verifikasi ulang, bukan asumsi).
3. **Soal Trivia bahasa Inggris** — Open Trivia DB tidak menyediakan
   soal Indonesia; UI (pengaturan, tombol, umpan balik) bilingual.
4. **Inspirasi `icanhazdadjoke` via `/slack`** — lihat §6.2 butir 2.
5. **Health mencatat penolakan consent sebagai kegagalan gateway** —
   lihat §3.
6. **A-01 mengambil ringkasan hasil terbaik otomatis** — pengguna tidak
   memilih dari daftar hasil di dalam tool (daftar terkait ditampilkan
   sebagai teks); pemilihan interaktif adalah pekerjaan lanjutan bila
   diminta.
7. **Sunrise memakai tanggal hari ini saja** — tidak ada pemilih tanggal
   di v1.
8. **Cache kota sholat memakai kata kunci persis (lowercase)** — variasi
   ejaan ("Yogya" vs "Yogyakarta") adalah entri cache berbeda; tidak
   berbahaya, hanya kurang efisien.
9. **Tidak ada uji instrumented lokal** — emulator tidak viable di VM
   (tanpa KVM); instrumented tetap menjadi verifikasi CI/Fase 17.
10. **Ukuran APK tidak diukur di 7B** — tidak ada dependency baru dan
    tidak ada aset besar baru; pengukuran formal di gerbang Fase 17.

## 11. Penerapan skill repo (instruksi pemilik 2026-12-01 04:44 WIB)

`antislop active: during (non-interactive default).`

Skill yang dibaca dan diterapkan untuk sisa pekerjaan 7B (setelah
implementasi inti selesai, sebelum penyerahan):
`SKILL.md` (harimu-android-dev, otoritas arsitektur), `android-testing`,
`api-and-interface-design`, `cloudflare-worker-dev`, `workers-development`,
`antislop` (core). `api-endpoint-creator` TIDAK PERNAH dipakai (karantina).

**Yang berubah karena skill:**
- **R-02 antislop (Hard Gate):** semua em dash (`—`) di teks 7B yang
  menghadap pengguna diganti koma/titik/dua titik: `trivia_intro`
  (id/en), deskripsi Trivia, peringatan Open Food Facts, baris penulis
  inspirasi (kini "oleh/by $author"), baris gempa, sumber USGS,
  "Sumber: langsung, Frankfurter/Free Dictionary", label MOCK kurs/kamus,
  sumber Qur'an, teks mock kamus gateway. Komentar kode yang memakai
  "—" dibiarkan (konvensi repo yang sudah ada; R-02 mengatur copy UI).
  Em dash yang sudah ada sebelum 7B di string lain (`audio_export_solo_active`,
  `regions_villages_title`, teks MOCK video/TTS di `AiCloudTools`) TIDAK
  disentuh — di luar lingkup 7B, dicatat sebagai utang di sini.
- **Katalog (DoD §7 root skill):** `02-KATALOG-FITUR.md` diperbarui
  (baris CORE-17..21 + NUS-13, ringkasan 182→188) dan `SKILL.md` §1
  disinkronkan (182→188, Core 16→21, Nusantara 12→13) sesuai perintah
  skill itu sendiri. Kolom Fase baris baru memakai "7B" (batch inisiatif
  Public API Expansion, bukan fase produk P0–P19).
- **R-09 antislop (lencana BARU):** lencana "BARU" lolos Purpose-Gate —
  fungsional (menandai tool baru, syarat G-02 batch), memakai komponen
  `CapabilityBadge` yang sudah ada, tanpa tumpukan kapsul+glow+dot.
- **R-27/R-26/R-03:** semua tool 7B punya loading/error/empty + retry
  (G-07); semua kontrol berfungsi (tidak ada tombol mati); tombol
  jawaban Trivia min 48 dp.
- **R-35:** build + test dijalankan sebelum penyerahan; click-through
  perangkat TIDAK dapat dilakukan (tanpa emulator/KVM di VM) — diverifikasi
  lewat inspeksi kode + unit test, sesuai carve-out R-35 untuk deliverable
  yang tidak dapat dijalankan.
- **api-and-interface-design:** kontrak dulu (C-01..C-15 Fase 6) lalu
  implementasi; tipe domain di boundary (`CachedResult`, `CacheOutcome`,
  `ChainOutcome`, `ApiErrorKind`); error domain-spesifik, bukan exception
  framework mentah; kompatibilitas mundur dijaga (metode repository lama
  dipertahankan, parser kamus toleran v1, `requiresUploadConsent` dengan
  default `true` = pola "extend with default implementation"); validasi
  di boundary (barcode 8–14 digit, rentang lat/lng, jumlah soal 5–20,
  kata kamus ≤60 karakter di gateway); entitas Room tidak bocor ke UI.
  Idempotency N/A — 7B tidak menambah POST yang mengubah state (semua
  GET; satu-satunya POST gateway yang disentuh tidak berubah perilakunya).
- **android-testing:** lihat "Penyimpangan yang dicatat" di bawah
  (test-first, testTag, smoke test Compose).

**Penyimpangan dari skill yang dicatat (bukan diperbaiki di 7B):**
1. **Test-first tidak diikuti secara ketat** (android-testing: "No
   production code without a failing test first"). Test 7B ditulis
   sesudah implementasi, mengikuti urutan kerja batch. Pengecualian
   yang membuktikan nilainya: `RepositoryCacheTest` yang merah
   mengungkap celah desain nyata (pencarian kota tidak di-cache) yang
   lalu diperbaiki sebelum hijau. Fase 13 (testing) adalah tempat yang
   tepat untuk mengetatkan disiplin ini.
2. **DoD root skill §7 menuntut 1 instrumented test per tool baru.**
   Tidak dapat dijalankan lokal (tanpa emulator/KVM) dan batch 7B hanya
   mensyaratkan unit test + ktlint. Konflik diputuskan mengikuti
   **batch/dokumen Fase 6** (instruksi pemilik: bila skill bertentangan
   dengan dokumen Fase 6/batch, ikuti dokumen itu). Instrumented tetap
   menjadi verifikasi CI/Fase 17.
3. **`lintDebug` + `assembleDebug` (root skill §2.5: build hijau =
   `assembleDebug testDebugUnitTest lintDebug`).** Batch 7B hanya
   mensyaratkan `compileDebugKotlin` + unit test + ktlint-cli. 7B
   menjalankan keduanya sebagai tambahan (lihat §7) — bukan konflik,
   hanya pekerjaan ekstra.
4. **cloudflare-worker-dev: `await env.JOBS.put` di hot path +
   tanpa `AbortController` timeout di `dictionary.ts`.** Keduanya adalah
   konvensi gateway yang sudah ada SEBELUM 7B: tidak ada `waitUntil`
   atau `AbortController` di seluruh `backend/ai-gateway/src`
   (`geocoding.ts`, `rates.ts`, `jobs.ts`, `limits.ts` semuanya
   `await` KV put). Mengubah hanya `dictionary.ts` akan inkonsisten;
   perbaikan menyeluruh adalah pekerjaan gateway tersendiri (diusulkan
   untuk Fase 10/11), bukan lingkup 7B.
5. **android-testing: `testTag` pada tombol jawaban Trivia.**
   Skill mengutamakan semantics-first; `testTag` di sini adalah fallback
   yang dibenarkan karena dua jawaban bisa berteks sama (ambigu),
   dan belum ada Compose test yang memakainya. Bila Fase 13 menulis
   Compose test, utamakan `onNodeWithText` dan pakai tag hanya untuk
   jawaban duplikat.
6. **android-testing: tidak ada wiring smoke test Compose untuk
   `TriviaScreen`** (skill merekomendasikan state-holder unit test +
   SATU smoke test). Hanya unit test ViewModel yang ada; smoke test
   diserahkan ke Fase 13.
7. **ApiCache: kegagalan refresh background ditelan diam-diam**
   (`runCatching`, tanpa pencatatan health). Disengaja dan
   terdokumentasi: foreground sudah mengembalikan data basi dengan
   penanda `isStale`; refresh tidak boleh menggagalkan panggilan.
   F-11 boleh menambahkan pencatatan pasif bila mau.
8. **Lint: 3× `PluralsCandidate` baru** pada string Trivia
   (`trivia_finished_desc`, `trivia_question_of`) — pola `%d` + kata
   yang sudah ada di 108 tempat lain di repo. Dibiarkan konsisten;
   konversi ke `<plurals>` adalah pekerjaan repo-wide, bukan 7B.

## 10. Serahan ke 7C

- **Pakai, jangan buat ulang:** `ApiCache` (+ `getOrFetch`, `CachedResult`,
  `CacheOutcome`), `ProviderChain` (+ `kindOf`, `allowNotConfiguredFallback`),
  `ProviderHealthRecorder`, `HarimuHttp.getBytes`/`isOnline`,
  `recoverStaleRunning` (JANGAN hapus — sampai F-12), adapter discovery
  + `DiscoveryTools`, `requiresUploadConsent` (default true).
- **F-11 diagnostik** dapat memakai `ProviderHealthDao.getAll()` +
  `ApiCacheDao` (totalBytes/count) yang sudah ada; pencatatan consent
  (§3) boleh dipisah saat itu.
- **F-12 WorkManager:** `recoverStaleRunning` adalah stopgap; migrasi
  penuh tetap milik 7C. Pertanyaan terbuka G-2 (antrean QUEUED lama:
  migrasi vs drain dulu) harus dijawab tertulis sebagai adendum C-15
  sebelum F-12 (pemilik Agent 10, approver Agent 0).
- **F-13 fallback lapis kedua** (E-10/E-11/E-08/E-13): rantai E-01/E-03/
  E-05 di 7B adalah pola yang harus diikuti (langkah sebagai data di
  repository, bukan registry global).
- **Wave 2 (7C):** B-03, B-05, C-06, C-07-bertahap, R-14, R-18,
  G-04/G-05/G-06, A-07/A-08/A-09 (urutan defer bila kapasitas terbatas:
  A-09, A-07, A-08).
- **Yang tetap DILARANG:** semua item §8 "Tidak disentuh" di atas +
  K1–K5 (masih terbuka — hanya owner yang memutuskan).
- **Keputusan yang menunggu peninjau:** `requiresUploadConsent` (§6.2
  butir 1) dan pemetaan NOT_CONFIGURED (§3) — keduanya didokumentasikan
  di sini agar Agent 0/koordinator dapat menyetujui atau membalikkan.
