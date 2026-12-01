# 06 — API Architecture (Fase 6, Agent 6)

> **Fase:** Phase 6 (direktif) — API Architecture Design.
> **Tanggal:** 2026-12-01.
> **Arsitek:** Agent 6 — API Architecture Engineer.
> **Ruang lingkup:** desain + dokumentasi saja. Tidak ada file aplikasi yang diubah,
> tidak ada push, tidak ada Gradle yang dijalankan pada fase ini.
> **Dokumen pendamping:** `06-ARCHITECTURE-DECISIONS.md` (ADR-06-01…14),
> `06-INTEGRATION-CONTRACTS.md` (kontrak normatif C-01…C-15),
> `06-API-SECURITY.md` (desain keamanan sebagai masukan Fase 11).
> **Dokumen acuan:** `00-BASELINE.md`, `00-OWNERSHIP-MATRIX.md`,
> `02-API-VERIFICATION.md` + `02-API-VERIFICATION-RESULTS.json`,
> `03-FEATURE-OPPORTUNITIES.md` (kategori F), `03-PROVIDER-FALLBACKS.md`,
> `04-PRIORITY-SCORE.md`, `05-EXISTING-FEATURE-AUDIT.md`, `05-REPAIR-PLAN.md`,
> `05-TECHNICAL-DEBT.md`.
> **Bahasa:** Indonesia (mengikuti repo).

---

## 0. Koreksi status gateway (penting — mengubah asumsi Fase 5)

Agent 5 berasumsi gateway "belum terverifikasi ter-deploy" (`05-EXISTING-FEATURE-AUDIT.md`
§6 asumsi 4, §8 RV-05). **Asumsi itu sudah tidak berlaku.**

Fase 2 membuktikan gateway **live**:

- `GET https://harimu-ai-gateway.njirlah.workers.dev/v1/health` → **HTTP 200**,
  `{"status":"ok","version":"1.0.0","mode":"live"}` (2026-12-01,
  `02-API-VERIFICATION-RESULTS.json`, blok `gateway`, status `VERIFIED`).

Konsekuensi desain:

1. Gateway dirancang sebagai **komponen live**, bukan hipotetis. Arsitektur klien
   (`AiClient`) tetap satu-satunya jalur ke 18 tool cloud; tidak ada rencana
   "bila gateway sudah deploy" — ia sudah deploy.
2. Yang **belum** terverifikasi adalah route ber-auth (butuh `POST /v1/install`) —
   itu tugas Fase 13/17 (F3-C-05), bukan fase ini. Desain di sini tidak
   mengklaim route ber-auth berfungsi; ia merancang klien seolah-olah
   gateway hidup (karena memang hidup) dan menyerahkan pembuktian fungsional
   ke Fase 13/17.
3. Severity A5-B05 (kamus membuang sinonim/contoh/audio) **naik secara efektif**:
   data yang dibuang kini berdampak pada pengguna nyata, bukan hipotetis.
   Kontrak respons kamus v2 (C-09) menjadi prioritas Gelombang 3, bukan "nanti".

**Koreksi kedua (kecil, dari pembacaan kode fase ini):** audit Fase 5 (D01)
menyatakan `ModelManager` memakai "read default OkHttp 10 dtk". Kode sebenarnya
(`core/files/ModelManager.kt:110-112`) mengatur `.readTimeout(300, TimeUnit.SECONDS)`
— read 300 dtk, tanpa call timeout. Angka yang benar dipakai di dokumen ini (§2.1).

---

## 1. Ringkasan eksekutif

### 1.1 Masalah yang dijawab desain ini

Fase 5 membuktikan lapisan API langsung rapuh **secara sistemik, bukan per-tool**
(A5-B02, A5-B07, D01): 6 klien OkHttp terpisah, timeout tidak konsisten, tanpa
retry di 5 dari 6 klien, tanpa cache di semua klien, tanpa pengecekan konektivitas,
tanpa fallback untuk 13 dari 14 tool langsung. Setiap tool API baru yang
ditambahkan Fase 7 di atas fondasi ini akan menyalin pola yang sama.

### 1.2 Jawaban desain (satu paragraf)

Satu lapisan HTTP bersama tipis (`HarimuHttp`) di dalam `core/` — bukan modul baru,
bukan framework, bukan Retrofit/Ktor — yang menyatukan: satu factory `OkHttpClient`
dengan profil timeout per kelas operasi, retry terpadu mengikuti pola `AiClient`
yang sudah terbukti, pre-check `ConnectivityManager`, satu instance `Json` +
`decode` bersama, batas ukuran respons, User-Agent + atribusi terpusat, dan
error mapping terpadu. Di atasnya: repository yang bentuknya **tidak berubah**
(`Result<T>` via `NusantaraHttp.run`), fallback **per fungsi** mengikuti rantai
kanonik Fase 2 (bukan registry global otomatis), cache respons di Room
(tabel `api_cache`, TTL per kelas data) sebagai satu-satunya cache klien, dan
pelacakan kesehatan provider yang **pasif** (mencatat hasil, tanpa probe berkala).
`AiClient` tetap klien gateway yang terpisah — ia menjadi **konsumen** lapisan
bersama untuk transport, tetapi logika auth/token/retry-nya yang spesifik
gateway dipertahankan. `UploadQueue` dimigrasikan ke WorkManager sebagai keadaan
akhir, dengan reset `RUNNING`→`QUEUED` saat startup sebagai penahan sementara.
Kontrak tool (`ToolRegistry`/`ToolContract`/`ToolScreen`/`InputSpec`/`ToolParam`),
pola repository + ViewModel + StateFlow, Room, dan WorkManager **dipertahankan**.

### 1.3 Yang TIDAK dibangun (pagar anti-over-engineering)

| Yang tidak dibangun | Alasan |
|---|---|
| Retrofit / Ktor | OkHttp + kotlinx.serialization sudah ada, teruji, dan cukup; migrasi library adalah churn tanpa manfaat terukur (ADR-06-09). |
| Framework API / SDK internal | Direktif melarang tanpa manfaat terukur; lapisan bersama adalah refactor, bukan framework (ADR-06-01). |
| Modul Gradle baru | Satu modul `:app` dipertahankan (keputusan pemilik, `docs/DECISIONS.md` §20). |
| Registry provider global + fallback otomatis penuh | Skor F-04 hanya 3,30; registry sederhana per fungsi sudah cukup; otomatisasi penuh adalah over-engineering untuk 14 fungsi (ADR-06-05). |
| Hilt / DI framework | DI manual `AppContainer` dipertahankan; lapisan baru didaftarkan di sana. |
| Probe kesehatan berkala (background polling) | Boros data/baterai untuk manfaat yang dicapai pencatatan pasif + diagnostik manual (ADR-06-13). |
| SQLCipher / enkripsi Room penuh di fase ini | Keputusan diserahkan ke Fase 11; desain ini hanya menyiapkan titik integrasinya (ADR-06-14, `06-API-SECURITY.md` §6). |
| Certificate pinning untuk host komunitas | Risiko operasional (rotasi sertifikat mematikan tool) lebih besar dari manfaat untuk host tanpa SLA (06-API-SECURITY.md §5). |

### 1.4 Peta dokumen

| Dokumen | Isi | Pembaca utama |
|---|---|---|
| `06-API-ARCHITECTURE.md` (ini) | Desain lengkap, diagram, urutan fondasi | Agent 0, 7, 8, 10, 15 |
| `06-ARCHITECTURE-DECISIONS.md` | 14 ADR dengan konteks/opsi/keputusan/konsekuensi | Agent 0 (persetujuan), 16 (review) |
| `06-INTEGRATION-CONTRACTS.md` | 15 kontrak normatif (C-01…C-15) yang mengikat implementasi | Agent 7, 8, 9, 10, 13 |
| `06-API-SECURITY.md` | Desain keamanan + daftar keputusan yang diserahkan ke Fase 11 | Agent 11, 0 |

---

## 2. Keadaan saat ini (terverifikasi dari kode, 2026-12-01)

### 2.1 Enam klien HTTP terpisah

| # | Klien | File | Timeout connect/read/write/call | Retry | Cache | Dipakai oleh |
|---|---|---|---|---|---|---|
| 1 | `NusantaraHttp` | `core/nusantara/NusantaraHttp.kt:47-62` | 15 / 20 / — / 25 dtk | tidak ada | tidak ada | NUS-01…12 |
| 2 | `PrayerTimesApi` | `core/prayer/PrayerTimesApi.kt:81-84` | 15 / 15 / — / 20 dtk | tidak ada | tidak ada | CORE-15 |
| 3 | `AreaLookupApi` | `core/area/AreaLookupApi.kt:68-71` | 15 / 15 / — / 20 dtk | tidak ada | tidak ada | CORE-16 |
| 4 | `AiClient` | `core/ai/AiClient.kt:150-156` | 20 / 180 / 180 / **300 dtk** | maks 2, backoff eksponensial, hormati `retry-after` | tidak ada | 18 tool gateway |
| 5 | `ModelManager` | `core/files/ModelManager.kt:110-112` | 20 / **300** / — / — | tidak ada | tidak ada | unduh model (URL kosong) |
| 6 | `CloudUploader` | `core/cloud/CloudUploader.kt:29-33` | 30 / 120 / 180 / — | via antrean 2s/8s/30s, maks 3× | tidak ada | unggah hasil |

Fakta tambahan (grep, 2026-12-01):

- `ConnectivityManager` / `NetworkCapabilities`: **0 kemunculan** di `app/src/main`.
- `OkHttpClient.cache()`: **0 kemunculan** — tidak ada cache respons di klien mana pun.
- Retrofit / Ktor: **tidak ada** di kode maupun `gradle/libs.versions.toml`.
- 13 objek parser `*Json` masing-masing dengan instance `Json` sendiri (D02);
  `NusantaraHttp` sudah menyediakan `nusantaraJson` + `decodeNusantara()` bersama
  tetapi `PrayerTimesJson`/`AreaLookupJson` tidak memakainya.
- Tiga implementasi `get()` hampir identik (Nusantara, Prayer, Area).

### 2.2 Pola lapisan yang sudah benar (dipertahankan, bukan ditulis ulang)

```
*Api (interface + Http*Api + object *Json parser)
    → *Repository (bungkus NusantaraHttp.run → Result<T>)
    → ViewModel (StateFlow: isLoading / data / error / fetchedAtMillis)
    → layar Compose (UtilityLoadingCard / UtilityErrorCard + coba lagi)
```

Pola ini konsisten di 14 tool langsung dan teruji (`NusantaraPhase2Test`,
`PrayerTimesTest`). **Desain ini tidak mengubah bentuk pola ini** — ia hanya
mengganti isi lapisan transport di bawah `*Api` dan menambahkan dua kemampuan
di samping repository (cache + fallback). Alasan: perubahan bentuk pola akan
memaksa penulisan ulang 14 repository + 14 ViewModel + 14 layar tanpa manfaat
yang terukur.

### 2.3 Gateway (sisi klien + sisi server) — keadaan live

**Klien** (`core/ai/AiClient.kt`, 756 baris) — bagian yang sudah matang dan
dipertahankan apa adanya:

- Auth token instal per perangkat (`POST /v1/install`, `installId` UUID DataStore),
  refresh otomatis sekali saat 401, header `Authorization: Bearer`.
- Retry hanya untuk error `retryable`, maks 2, backoff `2^attempt` dtk (maks 15 dtk),
  hormati `retry-after` (1–30 dtk); `retryOnConnectionFailure(false)`; cancel
  coroutine → `call.cancel()`.
- Batas: respons biner maks 96 MB, unduhan maks 512 MB, progres per 64 KB.
- Error terstruktur `{code, message, retryable, retryAfterSec}`; kode dipetakan
  ke pesan pengguna (`ai_not_configured`, `quota_exceeded`, `rate_limited`,
  `provider_not_configured`, `unauthorized`, `network_error`, `bad_response`,
  `payload_too_large`, `incomplete_download`).
- Kejujuran mock: semua hasil membawa flag `mock`; UI menampilkan "MOCK".

**Klien — bagian yang diperbaiki desain ini:**

- Timeout seragam 300 dtk untuk semua operasi (D11): kamus/kurs dapat menggantung
  5 menit. Dipecah menjadi profil per kelas operasi (§4.2).
- Token instal disimpan **plaintext di DataStore** (`SettingsRepository.kt:49-50`).
  Opsi migrasi ke SecretBox dirancang di `06-API-SECURITY.md` §4; keputusan
  final diserahkan ke Fase 11 (ADR-06-08).
- Tanpa cache klien (cache hanya di sisi server, KV).

**Server** (`backend/ai-gateway/`, TypeScript) — 17 route manual di `src/index.ts`
(`GET /v1/health`, `POST /v1/install`, `GET /v1/download/:key`, `GET /v1/quota`,
`POST /v1/text-to-speech`, `POST /v1/image-generate`, `POST /v1/image-edit/:op`,
`POST /v1/image-analyze`, `POST /v1/speech-to-text`, `POST /v1/chat`,
`POST /v1/translate`, `GET /v1/geocode`, `GET /v1/rates`, `GET /v1/dictionary`,
`GET /v1/weather`, `POST /v1/video-generate`, `GET /v1/jobs/:id`):

- Resolusi provider (`src/providers/index.ts`): 15 provider OpenAI-compatible
  berurutan (AION → Gonka → Groq → NVIDIA → RunCrate → Opencode → Agnes →
  Requesty → AMD → Coarena → B.AI → Inferx → Xkiro → Blueminds → Servernusa),
  masing-masing aktif hanya bila `*_BASE_URL` + `*_API_KEY` ada sebagai secret;
  `chainProvider` (`src/providers/chain.ts`) mencoba berurutan dan memakai
  yang pertama berhasil — **pola fallback berantai sisi server ini sudah ada
  dan dipertahankan**; desain klien menirunya dalam bentuk yang lebih sederhana.
- Utilitas tanpa kunci: geocoding Open-Meteo, kurs Frankfurter
  (`api.frankfurter.dev`), kamus `api.dictionaryapi.dev`, translasi LibreTranslate
  (`libretranslate.de`).
- Cache KV sisi server: geocode 30 hari, kurs 12 jam, kamus 7 hari
  (`geocoding.ts:28`, `rates.ts:24`, `dictionary.ts:24`).
- Limit produksi (`wrangler.toml` `[vars]`): `PROVIDER_MODE=live`, rate
  30/menit/instalasi, kuota harian 20 (bobot TTS 1, analisa 1, gambar 2, STT 2,
  video 5), `MAX_UPLOAD_BYTES` 10 MiB, `TOKEN_TTL_SEC` 2592000 (30 hari),
  install 10/menit + 40/hari/IP, job video TTL 24 jam, KV `JOBS`, R2
  `harimu-ai-artifacts`, unduhan bertanda tangan HMAC 10 menit.
- **Cacat kontrak kamus (A5-B05):** `dictionary.ts:119-131` hanya mempertahankan
  `partOfSpeech` + `definitions[].definition` (maks 3 per makna, maks 4 makna);
  `phonetics[].audio`, `meanings[].synonyms/antonyms`, `definitions[].example`
  tidak pernah diteruskan. Kontrak v2 di C-09.

### 2.4 UploadQueue dan JobManager — dua dunia yang berbeda

| Aspek | `UploadQueue` (cloud upload) | `JobManager`/`ToolJobWorker` (eksekusi tool) |
|---|---|---|
| Penyimpanan status | `filesDir/cloud/queue.json` (JSON utuh ditulis ulang per update) | Room tabel `jobs` |
| Eksekusi | Manual dari UI (`CloudConnectionsCard.kt:721`, `HistoryScreen.kt:573`, `ToolResultExportHandlers.kt:376`); hanya saat aplikasi hidup | WorkManager, foreground service `dataSync` |
| Pemulihan saat startup | **Tidak ada** — tugas `RUNNING` terjebak selamanya bila proses mati (A5-B01) | Ada — `recoverPendingJobs()` di `HariMuApp.onCreate()` (`JobManager.kt:324`) menyelaraskan status WorkManager / menjadwal ulang |
| Retry | 2s/8s/30s, maks 3× (`UploadRetryPolicy`, teruji unit) | Via `isRetryable` + aksi retry di UI |
| Paralelisme | Satu berkas pada satu waktu | Maks 2 job berat paralel (`JobQueuePolicy`) |

Pelajaran arsitektural: **pola pemulihan proses-mati sudah ada di repo** (JobManager).
UploadQueue tidak perlu menemukan pola baru — ia perlu mengadopsi pola yang
sudah terbukti, entah dengan migrasi ke WorkManager atau dengan meniru
`recoverPendingJobs()` (lihat ADR-06-06).

### 2.5 Penyimpanan yang relevan

- **Room v5** (`AppDatabase.kt`): 6 entitas (`history`, `favorites`, `vault_keys`,
  `jobs`, `video_projects`, `audio_projects`), `exportSchema = true`, hanya
  `MIGRATION_4_5`. **Upgrade wajib Migration eksplisit** (keputusan
  `docs/DECISIONS.md` §18); hanya downgrade yang boleh destruktif.
  → Tabel baru (`api_cache`, `provider_health`) berarti **Room v6 + Migration 5→6
  + skema `6.json`** — dijadwalkan sebagai pekerjaan eksplisit (§7.3).
- **DataStore `harimu_settings`** (`SettingsRepository.kt`): 15 kunci; yang
  relevan API: `ai_gateway_url` (kosong default), `ai_install_id` (UUID),
  `ai_install_token` + `ai_install_token_expires` (plaintext), `ai_upload_consent`.
  Tidak ada kunci timeout/retry/cache/provider/diagnostik — kunci baru
  ditambahkan sesuai C-12.
- **SecretBox** (`core/security/SecretBox.kt`): AES-256-GCM, kunci master
  AndroidKeyStore `harimu_secretbox_master_v1`, prefix `sb1:`, API
  `seal`/`unseal`/`sealBytes`/`unsealBytes`. Sudah dipakai `CloudCredentialStore`
  (`filesDir/cloud/credentials.bin`). **Infrastruktur enkripsi sudah ada —
  yang belum ada hanyalah keputusan untuk memakainya bagi token instal.**

### 2.6 Kontrak tool (tidak berubah)

`Tool` (`core/toolapi/ToolModels.kt:233-252`): `id`, `group`, `icon`,
`engineLabel`, `inputSpec` (19 varian), `params`, `isStub`, `requiresNetwork`,
`requiresModel`, `dedicatedRoute`, `heavyBackground` (dorman — tidak pernah
di-override), `plannedPhase`, `aliasOfId`, `titleRes`/`descriptionRes`,
`suspend fun run(ctx, input): Flow<ToolProgress>`.
`ToolProgress` = `Queued | Running(percent, message) | Done(ToolResult) | Failed(error)`.
Routing worker (`ToolViewModel.kt:585-589`): `requiresNetwork || requiresModel != null
|| grup VIDEO/AUDIO/PDF/CONVERTER` → `ToolJobWorker`; CORE/IMAGE in-process
kecuali butuh network/model.

**Keputusan: kontrak ini tidak diubah di fase ini.** Satu-satunya penambahan
yang diizinkan adalah field opsional yang tidak merusak implementasi existing
(bila diperlukan — lihat §5.5; defaultnya: tidak ada penambahan).

---

## 3. Arsitektur target

### 3.1 Diagram lapisan

```
┌─────────────────────────────────────────────────────────────────────┐
│ UI (Compose) — ToolScreen / layar Nusantara / Pengaturan            │
│  • tidak berubah; tambahan: penanda isStale di 9 ViewModel,         │
│    label "data per {waktu} • sumber {provider}", aksi "coba         │
│    sumber lain" bila fallback tersedia, layar Diagnostik API        │
└──────────────────────────────┬──────────────────────────────────────┘
                               │ StateFlow (isLoading / data / error / fetchedAt)
┌──────────────────────────────▼──────────────────────────────────────┐
│ ViewModel + Repository (BENTUK TIDAK BERUBAH)                       │
│  • *Repository: suspend fun …(): Result<T> via HarimuHttp.run       │
│  • Repository fallback: rantai kanonik per fungsi (C-06)            │
│  • Repository cache: baca api_cache dulu / tulis sesudah sukses     │
│  • Repository health: catat hasil tiap percobaan (C-11)            │
└──────────────────────────────┬──────────────────────────────────────┘
                               │ DTO domain (tidak berubah bentuknya)
┌──────────────────────────────▼──────────────────────────────────────┐
│ Adapter provider (per layanan, pola existing dipertahankan)         │
│  • interface *Api + Http*Api + object *Json parser                  │
│  • parser memakai Json + decode bersama (bukan 13 instance)         │
│  • tiap adapter mendeklarasikan: baseUrl, capabilities, policy     │
└──────────────────────────────┬──────────────────────────────────────┘
                               │ Request (OkHttp) — satu jalur
┌──────────────────────────────▼──────────────────────────────────────┐
│ HarimuHttp — LAPISAN HTTP BERSAMA (BARU, core/network/)             │
│  • HarimuHttpClientFactory: satu OkHttpClient + profil per operasi  │
│  • Interceptor: User-Agent terpusat • logging ter-redaksi •         │
│    pre-check ConnectivityManager • throttle per host                │
│  • Retry terpadu • batas ukuran respons • error mapping terpadu     │
│  • Json bersama (lenient, ignoreUnknownKeys) + decode bersama       │
└──────────────────────────────┬──────────────────────────────────────┘
                               │ HTTPS (cleartext dilarang kecuali localhost/
                               │ 10.0.2.2/127.0.0.1 — network_security_config.xml)
┌──────────────────────────────▼──────────────────────────────────────┐
│ Provider langsung (14 tool)          │  AI Gateway — LIVE (18 tool) │
│  BMKG, emsifa, MyQuran, thecloud-   │  harimu-ai-gateway.njirlah.  │
│  alert, Vercel/Fly.io komunitas…    │  workers.dev (VERIFIED 200)  │
│  + fallback kanonik Fase 2          │  + fallback langsung E-01/   │
│                                     │  E-03/E-15/E-16 (tanpa gw)   │
└─────────────────────────────────────────────────────────────────────┘

  Samping (bukan di jalur request):
  ┌─────────────────────┐   ┌──────────────────────┐   ┌──────────────────┐
  │ Room v6             │   │ UploadQueue →        │   │ Diagnostik API   │
  │ api_cache (TTL)     │   │ WorkManager (ADR-    │   │ (Pengaturan):    │
  │ provider_health     │   │ 06-06)               │   │ status + riwayat │
  └─────────────────────┘   └──────────────────────┘   └──────────────────┘
```

### 3.2 Prinsip desain (mengikat)

1. **Satu jalur, bukan dua arsitektur.** Semua HTTP keluar lewat `HarimuHttp`
   — kecuali `AiClient`, yang memakai transport bersama tetapi menyimpan
   logika auth/token/retry-nya sendiri (§3.4). Tidak ada klien ke-7.
2. **Bentuk repository tidak berubah.** `suspend fun …(): Result<T>` +
   `HarimuHttp.run(service) { … }` tetap menjadi bentuk kanonik. Repository
   baru (fallback, Wikipedia, dsb.) menulis pola yang sama.
3. **Fallback eksplisit per fungsi, bukan mesin aturan umum.** Rantai kanonik
   Fase 2 ditulis sebagai data per fungsi (C-06), bukan sebagai framework
   pencocokan kapabilitas. Satu fungsi = satu rantai yang dapat dibaca manusia.
4. **Cache adalah kejujuran, bukan keajaiban.** Data cache selalu ditandai
   ("data per {waktu}", "luring"), tidak pernah disajikan sebagai data baru
   (Aturan 4 direktif; F3-G-03).
5. **Kegagalan dibedakan, bukan disamaratakan.** `NO_NETWORK` (perangkat
   offline) ≠ `PROVIDER_DOWN` (host mati) ≠ `RATE_LIMITED` ≠ `INVALID_RESPONSE`.
   Setiap jenis punya pesan + aksi yang berbeda (C-03).
6. **Tanpa dependency baru tanpa pengukuran.** Tidak ada library baru di fase
   ini; bila Fase 7 mengusulkan satu, wajib ukur dampak ukuran APK
   (F3-I-07; AAB terakhir tercatat 78,00 MiB, belum diverifikasi ulang).
7. **Keamanan sebagai masukan, bukan keputusan sepihak fase ini.**
   Opsi token/SecretBox/SQLCipher dirancang di `06-API-SECURITY.md`; keputusan
   final milik Fase 11 (ADR-06-08, ADR-06-14).

### 3.3 Penempatan file (di dalam `core/`, tanpa modul baru)

| Baru / diubah | File | Status |
|---|---|---|
| BARU | `core/network/HarimuHttp.kt` | Factory + profil + `run` + `Json` bersama + `decode` |
| BARU | `core/network/HarimuHttpClientFactory.kt` | (atau di dalam `HarimuHttp.kt` bila kecil — putuskan saat implementasi; satu file lebih disukai bila < 300 baris) |
| BARU | `core/network/NetworkPolicy.kt` | Retry, throttle per host, batas ukuran, timeout per operasi |
| BARU | `core/network/ApiError.kt` | Error kinds terpadu + `userMessage(isEnglish)` |
| BARU | `core/network/ProviderChain.kt` | Struktur data rantai fallback per fungsi + eksekutor berurutan |
| BARU | `core/network/ApiCache.kt` | DAO + entitas `api_cache` + kebijakan TTL |
| BARU | `core/network/ProviderHealth.kt` | DAO + entitas `provider_health` + pencatatan pasif |
| BARU | `core/network/UserAgent.kt` | Konstanta UA + atribusi |
| UBAH | `core/nusantara/NusantaraHttp.kt` | Menjadi fasad tipis di atas `HarimuHttp` (atau dihapus setelah migrasi — lihat §7.1) |
| UBAH | `core/prayer/PrayerTimesApi.kt`, `core/area/AreaLookupApi.kt` | `get()` + `Json` memakai bersama; interface tidak berubah |
| UBAH | `core/ai/AiClient.kt` | Transport memakai factory bersama (profil gateway); auth/token/retry tetap |
| UBAH | `core/cloud/CloudUploader.kt`, `core/files/ModelManager.kt` | Transport memakai factory bersama (profil upload/model) |
| UBAH | `core/data/AppDatabase.kt` + `Entities.kt` + `Daos.kt` | Room v6: + `ApiCacheEntity`, `ProviderHealthEntity`, + `MIGRATION_5_6`, + skema `6.json` |
| UBAH | `core/data/SettingsRepository.kt` | Kunci baru C-12 (provider override, diagnostik) |
| UBAH | `core/cloud/UploadQueue.kt` | Reset RUNNING saat startup (penahan) → migrasi WorkManager (ADR-06-06) |
| UBAH | `HariMuApp.kt` (`AppContainer`) | Daftarkan `HarimuHttp`, `ApiCache`, `ProviderHealth`, `ProviderChain` |
| UBAH | `feature/settings/*` | Layar Diagnostik API (F3-F-10) |
| UBAH | `backend/ai-gateway/src/providers/dictionary.ts` + `src/index.ts` | Kontrak kamus v2 (C-09); tanpa route baru |
| TIDAK DIUBAH | `core/toolapi/*`, `feature/toolscreen/*`, `core/jobs/*` (kecuali bila ADR-06-06 memilih integrasi WorkManager untuk UploadQueue — itu menyentuh `JobManager` hanya sebagai pola acuan, bukan perubahan perilaku job existing) | — |

### 3.4 Posisi `AiClient` — konsumen, bukan duplikat

`AiClient` **tidak** dilebur ke `HarimuHttp`. Alasannya teknis, bukan sentimental:

- Auth gateway (token instal, refresh 401, `POST /v1/install`) tidak berlaku
  untuk provider langsung; mencampurnya ke lapisan bersama akan memaksa
  lapisan bersama mengenal konsep "token instal" — pelanggaran pemisahan.
- Retry gateway sudah matang dan spesifik (bobot kuota, `retry-after` server,
  video job polling); menyamakannya paksa dengan retry provider langsung
  akan merusak perilaku yang teruji.
- Batas biner (96 MB / 512 MB) dan progres multipart spesifik gateway.

Yang berubah pada `AiClient`: konstruksi `OkHttpClient`-nya memakai
`HarimuHttpClientFactory` dengan **profil gateway** (§4.2), dan logging-nya
memakai interceptor logging ter-redaksi yang sama. Sisanya tetap.

### 3.5 Posisi `CloudUploader` dan `ModelManager`

- `CloudUploader`: transport memakai factory bersama (profil upload:
  connect 30 / read 120 / write 180 — nilai existing dipertahankan).
  Logika SigV4/OAuth/resumable tidak disentuh fase ini (R-25 adalah
  Gelombang 4).
- `ModelManager`: transport memakai factory bersama (profil model: connect 20 /
  read 300 — nilai existing dipertahankan; koreksi D01 dicatat §0).
  `downloadUrls` tetap kosong sampai keputusan P-06 (ADR-06-11).

---

## 4. Lapisan HTTP bersama (`HarimuHttp`)

### 4.1 Yang disatukan — dan yang tidak

| Disatukan | Tidak disatukan (tetap per klien/layanan) |
|---|---|
| Konstruksi `OkHttpClient` (satu factory) | Auth per layanan (token gateway; OAuth cloud; tanpa auth untuk provider langsung) |
| Profil timeout per kelas operasi (§4.2) | Timeout eksak per provider bila ada bukti (mis. CDN flaky butuh read lebih panjang — dicatat sebagai override beralasan) |
| Retry + backoff (§4.3) | Retry gateway yang sudah ada (dipertahankan; selaras kebijakan, tidak diseragamkan paksa) |
| Pre-check konektivitas (§4.4) | — |
| Throttle per host (§4.5) | — |
| `Json` + `decode` bersama (§4.6) | Parser per layanan (`*Json` objects tetap — yang disatukan hanya instance `Json` + pembungkus decode) |
| Batas ukuran respons (§4.7) | Batas spesifik (96/512 MB gateway tetap) |
| User-Agent + atribusi (§4.8) | Atribusi per provider di UI hasil (komponen atribusi, F3-H-07) |
| Error mapping terpadu (§4.9) | Pesan spesifik layanan (nama layanan tetap disebut di pesan) |
| Logging ter-redaksi (§4.10) | Log bisnis (riwayat job, dsb.) |

### 4.2 Profil timeout per kelas operasi

Satu timeout global adalah akar D11. Profil berikut menggantikan nilai-nilai
existing — setiap nilai berasal dari nilai existing yang sudah terbukti, bukan
tebakan:

| Profil | connect | read | write | call | Dipakai oleh |
|---|---|---|---|---|---|
| `TEXT` (default) | 15 dtk | 20 dtk | 15 dtk | 30 dtk | Nusantara, Prayer, Area, kamus/kurs/cuaca/geocode langsung |
| `TEXT_SLOW` | 15 dtk | 45 dtk | 15 dtk | 60 dtk | Provider yang terbukti lambat/flaky (Currency-api via CDN — Fase 2 mencatat timeout 20 dtk sekali; Quran-api file besar) |
| `GATEWAY_TEXT` | 20 dtk | 30 dtk | 30 dtk | 60 dtk | Operasi teks gateway (chat, translate, dictionary, rates, weather, quota) |
| `GATEWAY_BINARY` | 20 dtk | 180 dtk | 180 dtk | 300 dtk | TTS, image generate/edit/analyze, STT (nilai existing AiClient dipertahankan) |
| `GATEWAY_JOB` | 20 dtk | 30 dtk | 30 dtk | 60 dtk | `POST /v1/video-generate` + `GET /v1/jobs/:id` (polling, bukan tunggu selesai) |
| `UPLOAD` | 30 dtk | 120 dtk | 180 dtk | — (tanpa call timeout; unggah besar) | CloudUploader (nilai existing dipertahankan) |
| `MODEL_DOWNLOAD` | 20 dtk | 300 dtk | — | — | ModelManager (nilai existing dipertahankan; koreksi §0) |

Aturan:

- Profil dipilih oleh **kelas operasi**, bukan oleh provider. Provider baru
  memakai `TEXT` kecuali ada bukti tertulis bahwa ia butuh `TEXT_SLOW`.
- `GATEWAY_TEXT` memecah D11: kamus/kurs tidak lagi menunggu 300 dtk.
  Nilai 30 dtk read/60 dtk call untuk teks gateway adalah batas atas yang
  aman — gateway sendiri membalas utilitas dalam < 5 dtk pada kondisi normal
  (cache KV); 60 dtk memberi ruang untuk cold start Worker.
- Perubahan profil wajib dicatat di C-01 dengan alasan + bukti.

### 4.3 Retry terpadu

Kebijakan ini adalah **generalisasi pola `AiClient` yang sudah terbukti**
(`AiClient.kt:250-290, 676-696`), bukan penemuan baru:

| Kondisi | Perilaku |
|---|---|
| `IOException` (timeout, putus, DNS) pada request aman (GET) | Retry maks **2×**, backoff `2^attempt` dtk (1 dtk → 2 dtk; maks 15 dtk) |
| HTTP 5xx pada request aman | Retry maks 2×, backoff sama |
| HTTP 429 | Retry **hanya bila** `retry-after` dihormati (tunggu nilai header, dibatasi 1–30 dtk); tanpa header → tunggu backoff; maks 2× |
| HTTP 4xx selain 429 (400/401/403/404) | **Tanpa retry** — gagal cepat dengan pesan yang tepat |
| Request tidak aman (POST/PUT/DELETE non-idempotent) | **Tanpa retry otomatis** — kecuali operasi yang dirancang idempotent oleh server (gateway `POST /v1/install` dengan `installId` yang sama adalah idempotent secara desain; retry diizinkan maks 1×) |
| Pembatalan coroutine | Batalkan panggilan (`call.cancel()`); **bukan** retry |
| Retry gateway (`AiClient.execute`) | Dipertahankan apa adanya (sudah memenuhi tabel ini) |

Yang dilarang (direktif Fase 10, dicatat di sini sebagai kontrak):
tanpa retry auth failure tanpa henti; tanpa retry 429 tanpa hormati
`retry-after`; tanpa retry loop tak berhingga.

### 4.4 Pre-check konektivitas

Sebelum request pertama dalam satu operasi, `HarimuHttp` memeriksa
`ConnectivityManager.activeNetwork` + `NetworkCapabilities.NET_CAPABILITY_INTERNET`:

- Offline → gagal cepat dengan `NO_NETWORK` **tanpa menunggu timeout**
  (menjawab A5-B17/RV-08: pengguna saat ini menunggu 15–25 dtk sebelum
  tahu jaringan mati).
- Pre-check adalah **optimasi UX, bukan pengganti penanganan `IOException`**:
  jaringan dapat mati di tengah request; `IOException` tetap dipetakan ke
  `NETWORK` seperti sekarang.
- Tanpa izin baru: `ACCESS_NETWORK_STATE` adalah izin normal (granted otomatis,
  tanpa dialog runtime). Bila Agent 17 menemukan izin ini belum dideklarasi,
  penambahannya adalah perubahan manifest yang wajib dicatat (bukan izin berbahaya).

### 4.5 Throttle per host (rate-limit client-side)

Batasan yang sudah dipetakan Fase 2 ditegakkan di lapisan bersama, bukan
diingat tiap developer (F3-F-06):

| Host | Batas | Penegakan |
|---|---|---|
| `nominatim.openstreetmap.org` | 1 req/detik | Throttle serial per host; antre, bukan gagal |
| `musicbrainz.org` | 1 req/detik | Sama |
| `opentdb.com` (Trivia) | 1 req/5 detik | Sama |
| `api.openfoodfacts.org` | 15 req/menit (produk) / 10 req/menit (pencarian) | Throttle + hitung jendela |
| `api.opentopodata.org` | 1 req/detik, 1.000/hari | Throttle + penghitung harian (DataStore) |
| `opensky-network.org` | 400 kredit/hari (anonim) | Penghitung harian; berhenti sebelum habis dengan pesan jelas |
| `api.languagetool.org` | 20 req/menit | Throttle |
| Host lain | (tidak ada batas yang diketahui) | Tanpa throttle; hormati 429 bila datang |

Aturan: throttle **menunda, bukan menggagalkan**; bila antrean throttle
melebihi 30 dtk, batalkan dengan pesan "terlalu banyak permintaan, coba lagi"
(bukan diam-diam menunggu). Throttle diterapkan per host (bukan global)
supaya satu provider lambat tidak memblokir provider lain.

### 4.6 Serialisasi bersama

- Satu instance `Json { ignoreUnknownKeys = true; isLenient = true;
  explicitNulls = false }` (nilai `AiClient` + `NusantaraHttp` disatukan;
  `explicitNulls = false` dari `AiClient` dipertahankan karena DTO gateway
  mengandalkannya).
- Satu fungsi `decode<T>(body, service)` — menggantikan 13 pembungkus decode
  (D02). Parser per layanan (`*Json` objects) **tetap ada**; yang dihapus
  hanya instance `Json` + `try/catch` duplikatif di dalamnya (R-26).
- Validasi respons (C-13): cek **isi**, bukan hanya status — pola error
  menipu (REST Countries: HTTP 200 berisi payload `version_deprecated`)
  ditangkap dengan memeriksa field penanda sukses per provider sebelum
  decode ke DTO. Parser yang sudah punya cek `status` (Prayer, Area)
  dipertahankan sebagai pola acuan.

### 4.7 Batas ukuran respons

| Jalur | Batas | Bila terlampaui |
|---|---|---|
| Teks JSON (provider langsung) | 2 MB | `PAYLOAD_TOO_LARGE` — gagal cepat, jangan parse |
| Teks JSON (gateway) | 2 MB | Sama (gateway membatasi juga di sisi server) |
| Biner gateway | 96 MB | `payload_too_large` (nilai existing) |
| Unduhan gateway | 512 MB | `payload_too_large` (nilai existing) |
| Unduhan model | (tanpa batas keras — file model 18–84 MB; batas = ruang disk, dicek `FileStorageManager` sebelum unduh) | Gagal dengan pesan ruang disk |

Alasan 2 MB untuk JSON: payload terbesar yang terverifikasi adalah surah
Qur'an 349 KB (Fase 2) dan hasil kode pos 503 KB (A5-B06) — 2 MB memberi
ruang 4× di atas yang terbesar yang diketahui, sambil mencegah OOM dari
payload tak terduga. Batas ini **bukan** pengganti paging (CORE-16 tetap
membutuhkan paging R-15/C-03).

### 4.8 User-Agent + atribusi terpusat

- Satu konstanta: `HariMu/1.0 (Android; +https://github.com/Cukurikik/HariMu)`
  (mengikuti UA gateway yang sudah ada di `dictionary.ts:25`
  `HariMu-Android/1.0 (+https://github.com/Cukurikik/HariMu)` — diselaraskan
  menjadi satu bentuk; bentuk akhir diputuskan saat implementasi, dicatat di C-01).
- UA dikirim di **semua** request HTTP keluar (langsung + gateway + upload +
  model). Alasan: Wikipedia, Wiktionary, Nominatim, MusicBrainz, Open Food
  Facts, NWS mewajibkan UA deskriptif (F3-F-07); tanpa UA, IP dapat diblokir.
- Atribusi: komponen atribusi di UI hasil (F3-H-07) + `docs/LICENSES.md`
  (Agent 14). Lapisan HTTP tidak menampilkan atribusi — ia hanya memastikan
  UA + menyimpan nama sumber per respons untuk ditampilkan UI.

### 4.9 Error mapping terpadu

Satu enum + satu fungsi pesan (C-03). Jenis error:

| Kind | Arti | Aksi UI |
|---|---|---|
| `NO_NETWORK` | Perangkat offline (pre-check atau `IOException`) | "Periksa koneksi" + tombol coba lagi |
| `TIMEOUT` | Timeout (dipisah dari NETWORK agar dapat dibedakan — baru) | "Koneksi lambat" + coba lagi |
| `HTTP` (+ kode) | Provider menjawab error | Pesan + kode; 5xx → "coba lagi nanti" |
| `PROVIDER_DOWN` | Provider mati (HTTP 5xx berulang / DNS gagal / pola DEPLOYMENT_NOT_FOUND) | "Provider tidak dapat dihubungi" + **"coba sumber lain"** bila fallback ada |
| `RATE_LIMITED` | 429 / kuota habis | "Terlalu banyak permintaan, tunggu N detik" |
| `NOT_FOUND` | 404 / kata/kota tidak ada | Pesan "tidak ditemukan" (bukan error) |
| `INVALID_RESPONSE` | Parse gagal / payload error / kosong yang tak terduga | "Respons tidak dapat dibaca" |
| `PAYLOAD_TOO_LARGE` | Melewati batas §4.7 | Pesan batas |
| `UNAUTHORIZED` | 401 (token ditolak) | "Hubungkan ulang gateway" |
| `NOT_CONFIGURED` | Gateway belum diatur / provider belum dikonfigurasi | Panduan penyiapan (F3-G-05) |

Pemetaan existing dipertahankan: `NusantaraErrorKind` (HTTP/INVALID_RESPONSE/
NETWORK), `PrayerErrorKind` (5 jenis), `AreaErrorKind` (5 jenis) menjadi
**alias/konversi** ke enum terpadu — bukan dihapus sekaligus. Migrasi pesan
dilakukan per klien saat migrasi transport (§7.1) agar tidak ada regresi pesan
yang sudah teruji.

### 4.10 Logging + diagnostik

- Interceptor logging **ter-redaksi**: mencatat method + host + path +
  status + durasi; **tidak pernah** mencatat header `Authorization`,
  token, kunci, isi body yang mengandung input pengguna, atau URL
  berparameter sensitif. Aturan redaksi lengkap di C-14.
- Log hanya di build debug (atau di balik kunci diagnostik); tidak ada
  pengiriman log ke pihak ketiga.
- Diagnostik API (F3-F-10, layar di Pengaturan): status tiap provider
  (terakhir berhasil/gagal + kapan), rantai fallback aktif, ukuran cache,
  kuota gateway tersisa. Read-only; pemilih provider bersifat opt-in.

---

## 5. Abstraksi provider, fallback, dan cache

### 5.1 Abstraksi provider — seperlunya, bukan framework

Desain ini **menolak** abstraksi provider generik ("satu interface untuk semua
provider") karena 14 fungsi HariMu memiliki bentuk respons yang tidak dapat
disatukan tanpa kehilangan makna (gempa ≠ kamus ≠ jadwal sholat). Yang
dibangun adalah tiga hal kecil yang terbukti kurang:

**a) Adapter per layanan (sudah ada — dipertahankan bentuknya).**

```kotlin
interface PrayerTimesApi {
    suspend fun findCities(keyword: String): List<PrayerCity>
    suspend fun schedule(cityId: String, date: LocalDate): PrayerSchedule
}
```

Setiap layanan tetap punya interface + implementasi HTTP + parser sendiri.
Yang berubah: implementasi HTTP memakai `HarimuHttp` (bukan `OkHttpClient`
sendiri), dan parser memakai `Json` bersama. Tidak ada "Provider interface"
generik — interface per layanan **adalah** abstraksi provider di HariMu.

**b) Deskriptor provider (baru, kecil, data saja).**

```kotlin
data class ProviderDescriptor(
    val id: String,            // "myquran", "frankfurter-direct"
    val displayName: String,   // nama untuk UI + diagnostik
    val baseUrl: String,
    val requiresKey: Boolean,  // false untuk semua provider langsung saat ini
    val userAgentRequired: Boolean,
    val attribution: String?,  // teks lisensi/atribusi, bila ada
    val rateLimit: RateLimitPolicy?,
)
```

Deskriptor dipakai untuk: diagnostik, logging, dan penanda sumber di hasil.
Ia **bukan** registry eksekusi — ia metadata.

**c) Rantai fallback per fungsi (baru — C-06).**

```kotlin
data class ProviderChain<T>(
    val function: String,              // "CORE-13-rates"
    val steps: List<FallbackStep<T>>,  // urutan kanonik → fallback 1 → 2 → 3
)

data class FallbackStep<T>(
    val providerId: String,
    val fetch: suspend () -> Result<T>,
    val isOfflineCapable: Boolean = false,  // C04 statically: data dari cache/file
)
```

Eksekutor berurutan meniru `chainProvider` sisi server (`chain.ts`):
coba langkah pertama; bila gagal dengan kind yang **dapat di-fallback**
(`PROVIDER_DOWN`, `HTTP` 5xx, `TIMEOUT`, `INVALID_RESPONSE`, `RATE_LIMITED`),
coba langkah berikut; berhenti di sukses pertama atau bila kind **tidak
dapat di-fallback** (`NOT_FOUND`, `NOT_CONFIGURED`, `UNAUTHORIZED`,
`PAYLOAD_TOO_LARGE`, input tidak valid). Hasil selalu membawa
`sourceProviderId` untuk penanda di UI ("via gateway" / "langsung: Frankfurter").

**Yang sengaja tidak dibangun:** kapabilitas provider generik (`Capability`
seperti di gateway `providers/types.ts`), seleksi provider otomatis berbasis
skor kesehatan, dan load balancing. Alasannya: 14 fungsi, rantai maksimal
4 langkah, urutan kanonik sudah diputuskan manusia di Fase 2 — mesin
seleksi akan menambah kompleksitas tanpa menambah keputusan.

### 5.2 Rantai fallback kanonik (kontrak — detail normatif di C-06)

Rantai berikut adalah **kontrak**, mengikuti Fase 2 §10 dan
`03-PROVIDER-FALLBACKS.md` (semua provider VERIFIED / VERIFIED_WITH_LIMITATIONS;
tidak satu pun UNAVAILABLE / AUTH_REQUIRED / REJECTED):

| Fungsi | Kanonik | Fallback 1 | Fallback 2 | Fallback 3 |
|---|---|---|---|---|
| Kurs (CORE-13) | Frankfurter via gateway | **Frankfurter langsung** `api.frankfurter.dev` | Currency-api (jsDelivr) | EuroRates — EUR saja (opsional, boleh skip) |
| Kamus (CORE-14) | Free Dictionary via gateway | **Free Dictionary langsung** `api.dictionaryapi.dev` | Wiktionary `en.wiktionary.org` | — |
| Qur'an (NUS-10) | `quran-api-id.vercel.app` | Quran-api / fawazahmed0 (jsDelivr, pin `@1`) | Quran Cloud `api.alquran.cloud` | firebaseio bachors (darurat) |
| Geocode (CORE-12) | Open-Meteo geocode via gateway | Nominatim (1 req/dtk, UA wajib, larang autocomplete) | BigDataCloud reverse-geocode | — |
| Sekolah (NUS-07) | `api-sekolah-indonesia.vercel.app` | devapi.id `sekolah.devapi.id` | — | — |
| Kode pos (CORE-16) | `alamat.thecloudalert.com` | vanmason `nbc.vanmason.web.id` (arah: kode pos → wilayah) | — | — |
| Lirik (A-02, baru) | azharimm | Lyrics.ovh (butuh artis+judul persis) | — | — |
| Sholat (CORE-15) | MyQuran `api.myquran.com` | statically / lakuapik — **cadangan luring saja** (file bulanan tidak terjamin; Des 2026 sudah 404) | — | — |
| Terjemah (CORE-11) | LibreTranslate via gateway | LibreTranslate langsung (POST `/translate` **belum diuji** — wajib uji Fase 13 sebelum dipakai) | — | — |
| Cuaca (CORE-12) | Open-Meteo via gateway | Open-Meteo langsung — **HANYA bila non-komersial** (guard monetisasi wajib) | — | — |

Aturan rantai:

1. **Urutan adalah kontrak.** Repository tidak boleh mengubah urutan tanpa
   ADR baru + persetujuan Agent 0.
2. **Fallback bukan "coba semua sekaligus".** Berurutan, berhenti di sukses
   pertama. Sebelum registry + health tracking ada, fallback boleh berupa
   tombol "coba sumber lain" (F3-G-04) — otomatisasi penuh menunggu C-11.
3. **Penanda sumber wajib.** Setiap hasil API menampilkan sumbernya
   ("via gateway" / "langsung: {provider}") — kejujuran data (F3-G-03).
4. **Fallback yang tertunda prasyarat tidak diaktifkan:** E-15 (uji POST),
   E-16 (keputusan komersial K1), E-13 (file bulanan tidak terjamin — hanya
   cadangan luring dengan penanda). Lihat C-06 §5 untuk status tiap rantai.

### 5.3 Pelacakan kesehatan provider — pasif, bukan polling

F3-F-04 (skor 3,30) mengusulkan registry + health tracking + fallback otomatis.
Desain ini mengambil **separuh** usulan itu — bagian yang manfaatnya terukur —
dan menolak separuhnya:

| Bagian F-04 | Keputusan |
|---|---|
| Mencatat hasil tiap percobaan (sukses/gagal, kapan, kind) | **Ya** — tabel `provider_health` (Room v6), ditulis di repository setelah tiap percobaan |
| Menampilkan status di Diagnostik API | **Ya** — terakhir berhasil/gagal + kapan |
| Memilih provider otomatis berdasarkan skor kesehatan | **Tidak** — urutan kanonik tetap diputuskan manusia; kesehatan hanya memberi informasi + peringatan |
| Probe berkala otomatis (ping provider di background) | **Tidak** — boros data/baterai; tidak ada manfaat yang terukur di atas pencatatan pasif |
| Menonaktifkan provider otomatis bila "terlihat mati" | **Tidak** — risiko false positive (jaringan pengguna buruk ≠ provider mati); penonaktifan adalah keputusan manusia (Agent 0 + data diagnostik) |

Skema `provider_health` (C-11): `providerId` (PK), `functionId`,
`lastSuccessAt`, `lastFailureAt`, `lastFailureKind`, `consecutiveFailures`,
`totalSuccess`, `totalFailure`, `updatedAt`. `consecutiveFailures` dipakai
untuk peringatan di Diagnostik ("provider ini gagal 5× berturut-turut"),
bukan untuk penonaktifan otomatis.

### 5.4 Cache respons API (Room `api_cache`)

**Keputusan: Room, bukan `OkHttpClient.cache()` sebagai utama** (ADR-06-04).
Alasan: TTL per provider + pembacaan luring + penanda kejujuran membutuhkan
kontrol yang tidak diberikan cache HTTP (yang bergantung pada header
`Cache-Control` provider — provider komunitas sering tidak mengirimnya).

Skema `api_cache` (C-05): `key` (PK — `"{function}:{params-hash}"`),
`functionId`, `providerId`, `responseJson` (teks mentah), `fetchedAt`,
`expiresAt`, `etag` (bila ada, untuk revalidasi di masa depan — tidak
dipakai di v1).

**Kelas TTL** (menyamai cache KV gateway bila ada; bila tidak, dari sifat data):

| Kelas | TTL | Contoh |
|---|---|---|
| `STATIC` | 30 hari | Pahlawan, gunung, doa, daftar surah, edisi Qur'an |
| `DAILY` | 24 jam | Jadwal sholat hari ini, klasemen (selama musim berjalan) |
| `RATES` | 12 jam | Kurs (menyamai KV gateway 12 jam) |
| `DICTIONARY` | 7 hari | Kamus (menyamai KV gateway 7 hari) |
| `GEOCODE` | 30 hari | Geocode (menyamai KV gateway 30 hari) |
| `SHORT` | 15 menit | Cuaca saat ini, gempa terkini |
| `NONE` | tanpa cache | Pencarian bebas (kode pos, sekolah — hasil tergantung query; cache per query tetap diizinkan dengan TTL 1 jam bila terbukti bermanfaat — putuskan per fungsi) |

**Semantik:**

- Baca: cache hit + belum kedaluwarsa → tampilkan langsung (dengan penanda
  "data per {waktu}"); cache hit + kedaluwarsa → tampilkan sebagai data basi
  **sambil** refresh di background (stale-while-revalidate) — hanya untuk
  kelas STATIC/DAILY; untuk SHORT, tampilkan basi hanya bila jaringan mati.
- Tulis: hanya respons sukses yang divalidasi (C-13) yang ditulis; respons
  error tidak pernah menimpa cache baik.
- Offline: bila jaringan mati dan cache ada (apa pun kedaluwarsanya) →
  tampilkan cache dengan penanda "luring — data per {tanggal}" (F3-F-05).
  Bila tidak ada cache → error `NO_NETWORK` seperti sekarang.
- Invalidasi: manual per fungsi (tombol "muat ulang" memaksa refresh +
  menimpa cache); hapus semua saat pengguna memilih "hapus cache API"
  di Pengaturan.
- Batas ukuran: satu entri maks 1 MB (surah terbesar 349 KB — memberi ruang);
  total cache maks 50 MB; bila penuh, hapus yang paling lama tidak dipakai
  (LRU sederhana via `fetchedAt`).

**Yang tidak di-cache:** input pengguna yang sensitif (teks terjemahan,
gambar/audio), hasil pencarian yang mengandung data pribadi, dan respons
gateway yang sudah di-cache di sisi server (tidak ada cache ganda untuk
utilitas gateway — klien mengandalkan KV gateway; cache klien hanya untuk
provider langsung + fallback langsung).

### 5.5 Pagination terpadu

Pola yang sudah ada dipertahankan dan diperluas (F3-F-08):

- **Pola NUS-03** (Paging library, desa bertahap) dan **pola NUS-07**
  (paging manual 5 baris/halaman + dedup NPSN) adalah dua pola acuan.
- **Aturan baru:** setiap hasil daftar dari API dibatasi di klien —
  maks **50 item per halaman** (CORE-16 saat ini tanpa batas; R-15).
  Provider yang tidak mendukung paging server-side di-page client-side
  atas halaman yang sudah dimuat (seperti filter B-09).
- **Debounce pencarian:** 300–500 ms untuk semua tool pencarian API
  (F3-I-04) — kecuali provider yang melarang autocomplete (Nominatim:
  ketik lalu cari, bukan per karakter).
- Tidak ada komponen paging baru bila pola existing cukup; bila dibutuhkan,
  satu komponen bersama di `core/network/` (bukan per tool).

### 5.6 Konfigurasi provider (DataStore baru — C-12)

Kunci baru (semua opsional, default = perilaku kanonik):

| Kunci | Default | Fungsi |
|---|---|---|
| `api_provider_override_{function}` | (kosong = kanonik) | Paksa provider tertentu untuk satu fungsi (diagnostik / darurat) |
| `api_cache_enabled` | true | Matikan cache klien (diagnostik) |
| `api_diagnostics_enabled` | false | Tampilkan layar Diagnostik API |
| `api_last_city` | (kosong) | Kota terakhir CORE-15 (R-17) |
| `api_favorite_cities` | (kosong) | Kota favorit CORE-12 (B-08) |

Pemilih provider bersifat **opt-in dan per fungsi** — tidak ada "mode pakar"
global yang mengubah semua provider sekaligus. Override tidak mengubah
urutan kanonik untuk pengguna lain; ia hanya jalan keluar darurat.

---

## 6. Gateway — kontrak sisi klien dan sisi server

### 6.1 Yang tidak berubah di gateway

- 17 route, routing manual di `src/index.ts` (bukan framework router).
- Resolusi provider sisi server (`providers/index.ts` + `chain.ts`) —
  rantai 15 provider OpenAI-compatible + Workers AI + mock + replicate.
- Limit server (rate 30/menit, kuota 20/hari, token TTL 30 hari).
- Error envelope `{code, message, retryable, retryAfterSec}`.
- Cache KV (geocode 30 hari, kurs 12 jam, kamus 7 hari).
- Secret hanya via `wrangler secret put` — tidak ada di repo.

### 6.2 Kontrak respons kamus v2 (C-09) — perbaikan A5-B05

`DictionaryResult` gateway diperluas (perubahan **breaking yang disengaja**,
dengan versioning — lihat C-09 §4):

```typescript
interface DictionaryMeaningV2 {
  partOfSpeech: string;
  definitions: DictionaryDefinition[];  // { definition, example? }
  synonyms: string[];                   // maks 10 per makna
  antonyms: string[];                   // maks 10 per makna
}

interface DictionaryDefinition {
  definition: string;
  example?: string;
}

interface DictionaryResultV2 {
  word: string;
  phonetic?: string;
  audioUrl?: string;                    // phonetics[].audio pertama yang non-kosong
  meanings: DictionaryMeaningV2[];      // maks 4 makna (dipertahankan)
  source: string;                       // "Free Dictionary API (data Wiktionary, CC BY-SA)"
  totalDefinitions: number;             // jumlah definisi sebelum pemotongan
  truncated: boolean;                   // true bila definisi dipotong (maks 3 per makna)
  mock?: boolean;
}
```

Klien (`AiDictionaryResult` + `AiDictionaryMeaning`) diperluas sejalan;
UI CORE-14 menampilkan sinonim + contoh + tombol audio (Media3 untuk
memutar `audioUrl`) + penanda "menampilkan 3 dari N definisi" bila
`truncated`. Deskripsi tool diperbaiki menjadi
"Free Dictionary API (data Wiktionary, CC BY-SA)" (A5-B25/R-03).

**Jalur migrasi:** gateway mengirim v2; klien lama (bila ada) tetap dapat
membaca v2 karena field baru bersifat aditif kecuali `definitions` yang
berubah bentuk — oleh karena itu kontrak ini **wajib** dirilis bersamaan
dengan pembaruan klien (tidak ada klien lama di lapangan yang perlu
didukung: gateway + APK dirilis sebagai satu paket inisiatif; dicatat
sebagai asumsi §9.2).

### 6.3 Fallback langsung untuk 4 utilitas gateway (C-07)

Empat tool utilitas (CORE-11/12/13/14) tidak boleh mati total bila gateway
belum dikonfigurasi (F3-C-07). Urutan per tool:

| Tool | Bila gateway terkonfigurasi | Bila gateway tidak terkonfigurasi / mati |
|---|---|---|
| CORE-13 Kurs | Gateway (`/v1/rates`) | Frankfurter langsung → Currency-api (E-01/E-02) |
| CORE-14 Kamus | Gateway (`/v1/dictionary`, kontrak v2) | Free Dictionary langsung → Wiktionary (E-03/E-04) |
| CORE-11 Terjemah | Gateway (`/v1/translate`) | LibreTranslate langsung — **hanya sesudah uji POST Fase 13 lolos** (E-15) |
| CORE-12 Cuaca | Gateway (`/v1/weather`) | Open-Meteo langsung — **hanya bila flag non-komersial** (E-16, guard K1) |

Prinsip urutan (F3-G-05): **fallback dulu, gateway sebagai peningkatan.**
Pengguna tanpa gateway tetap mendapat 4 tool berfungsi; gateway menambah
22 tool cloud lainnya + kuota/kecepatan. Onboarding gateway menjelaskan hal
ini, bukan memaksa penyiapan gateway.

### 6.4 Video job (tidak berubah bentuk)

`POST /v1/video-generate` → `jobId` → polling `GET /v1/jobs/:id` →
unduhan bertanda tangan HMAC (10 menit). Polling memakai profil
`GATEWAY_JOB` (§4.2). Tidak ada perubahan kontrak di fase ini.

---

## 7. Urutan implementasi fondasi

### 7.1 Prinsip urutan

Fondasi dibangun **sebelum** Fase 7 menambah tool API baru (perintah Fase 5 §9
dan `05-REPAIR-PLAN.md` Gelombang 2: "jangan mulai sebelum kontrak lapisan
HTTP bersama disetujui"). Tetapi fondasi **bukan** gerbang yang memblokir
semua pekerjaan lain: quick wins Gelombang 1 (R-01…R-11 — client-side,
tanpa arsitektur) berjalan paralel. Yang diblokir fondasi hanyalah:
tool API baru dan perbaikan Gelombang 2 (R-12…R-18).

### 7.2 Tahapan

| Tahap | Pekerjaan | Prasyarat | Estimasi | Pemilik |
|---|---|---|---|---|
| **F-0** | **Persetujuan desain ini oleh Agent 0** (gate §7.4) + putusan P-04/P-05/P-06/P-07 dari `05-REPAIR-PLAN.md` | Dokumen ini | — | Agent 0 |
| **F-1** | **Lapisan HTTP bersama — inti**: `HarimuHttp` + factory + profil `TEXT`/`GATEWAY_TEXT`/`GATEWAY_BINARY` + `Json` bersama + `decode` + error mapping + logging ter-redaksi + UA | F-0 | 1–1,5 hari | Agent 7/10 |
| **F-2** | **Migrasi klien 1 — Nusantara**: `NusantaraHttp` menjadi fasad tipis di atas `HarimuHttp`; 12 repository tidak berubah bentuk; uji regresi `NusantaraPhase2Test` + 12 layar | F-1 | 1 hari | Agent 7/10 |
| **F-3** | **Migrasi klien 2 — Prayer + Area**: `get()` + `Json` bersama; interface tidak berubah; uji `PrayerTimesTest` + layar | F-1 | 0,5 hari | Agent 7/10 |
| **F-4** | **Pre-check konektivitas + retry terpadu + throttle per host** di lapisan bersama; uji: matikan jaringan → gagal < 2 dtk (kriteria R-12) | F-2, F-3 | 1 hari | Agent 10 |
| **F-5** | **Room v6**: tabel `api_cache` + `provider_health`, `MIGRATION_5_6`, skema `6.json`; uji migrasi (Fase 13) | F-0 | 0,5–1 hari | Agent 6/7 |
| **F-6** | **Cache**: baca/tulis cache di repository (mulai CORE-15, NUS-01, NUS-04/05/06); penanda "data per {waktu}"; uji luring | F-5 | 1–2 hari | Agent 8 |
| **F-7** | **Fallback per fungsi — gelombang 0**: rantai kurs (E-01), kamus (E-03), Qur'an (E-05); penanda sumber di UI | F-2, F-6 | 1–2 hari | Agent 7 |
| **F-8** | **`AiClient` memakai factory bersama** (profil gateway); auth/token/retry tidak berubah; uji regresi gateway (mock) | F-1 | 0,5 hari | Agent 10 |
| **F-9** | **UploadQueue — penahan sementara**: reset `RUNNING`→`QUEUED` saat startup + retry/hapus di UI (R-01/R-02) | F-0 | 0,5–1 hari | Agent 9 |
| **F-10** | **Kontrak kamus v2**: gateway `dictionary.ts` + `AiDictionaryResult` + UI CORE-14 (R-19) | F-0, P-03 (deploy dapat diuji) | 2 hari | Agent 7 |
| **F-11** | **Diagnostik API + pengaturan provider** (F3-F-10): layar status + kunci DataStore C-12 | F-5, F-7 | 1–2 hari | Agent 7/12 |
| **F-12** | **UploadQueue → WorkManager** (migrasi penuh, R-24): migrasi status `queue.json`, penjadwalan ulang sistem, tes proses-mati | ADR-06-06 disetujui; F-9 selesai | 3–5 hari | Agent 10 |
| **F-13** | **Fallback gelombang 1**: sekolah (E-10), kode pos (E-11), geocode (E-08), sholat C04 (E-13, cadangan luring) | F-7; prasyarat C-06 §5 | 2–3 hari | Agent 7 |
| **F-14** | **Pembersihan**: hapus `NusantaraHttp` sebagai implementasi ganda bila fasad sudah tidak diperlukan; satukan 13 parser (R-26); hapus `CatalogMediaStubs` (R-09) | F-2, F-3 | 1 hari | Agent 7/9 |

Estimasi total fondasi (F-1…F-11, tanpa F-12): **~9–13 hari-kerja** (1 insinyur
yang mengenal kode; termasuk tes regresi). F-12 adalah proyek terpisah
(3–5 hari). Estimasi ini kasar, mengikuti konvensi `05-REPAIR-PLAN.md`.

**Catatan migrasi bertahap (bukan big-bang):** tiap klien dimigrasikan satu
per satu dengan uji regresi per klien. Pada setiap titik tengah, aplikasi
tetap dapat dibangun dan diuji — tidak ada keadaan "setengah migrasi yang
tidak dapat dirilis". `NusantaraHttp` dipertahankan sebagai fasad selama
migrasi agar 12 repository tidak perlu diubah serentak.

### 7.3 Room v6 — isi migrasi

```sql
-- MIGRATION_5_6 (skema 6.json wajib di-commit)
CREATE TABLE api_cache (
    key TEXT NOT NULL PRIMARY KEY,
    functionId TEXT NOT NULL,
    providerId TEXT NOT NULL,
    responseJson TEXT NOT NULL,
    fetchedAt INTEGER NOT NULL,
    expiresAt INTEGER NOT NULL,
    etag TEXT
);
CREATE INDEX index_api_cache_functionId ON api_cache(functionId);
CREATE INDEX index_api_cache_expiresAt ON api_cache(expiresAt);

CREATE TABLE provider_health (
    providerId TEXT NOT NULL PRIMARY KEY,
    functionId TEXT NOT NULL,
    lastSuccessAt INTEGER NOT NULL DEFAULT 0,
    lastFailureAt INTEGER NOT NULL DEFAULT 0,
    lastFailureKind TEXT NOT NULL DEFAULT '',
    consecutiveFailures INTEGER NOT NULL DEFAULT 0,
    totalSuccess INTEGER NOT NULL DEFAULT 0,
    totalFailure INTEGER NOT NULL DEFAULT 0,
    updatedAt INTEGER NOT NULL
);
```

Tidak ada perubahan pada 6 tabel existing. Migrasi bersifat aditif
(`CREATE TABLE` saja) — risiko kehilangan data nol bila migrasi ditulis
dengan benar; uji migrasi wajib di Fase 13.

### 7.4 Gate arsitektur — yang harus disetujui Agent 0 sebelum implementasi

Gate ini adalah **daftar periksa persetujuan**, bukan birokrasi. Tanpa
persetujuan atas butir bertanda 🔒, implementasi tidak boleh dimulai.

| # | Gate | Status yang dibutuhkan |
|---|---|---|
| G-1 🔒 | **Desain ini (06-*) disetujui** sebagai arsitektur fondasi | Persetujuan tertulis Agent 0 |
| G-2 🔒 | **ADR-06-06 (UploadQueue → WorkManager)** diputuskan: migrasi penuh sebagai keadaan akhir + reset sebagai penahan | Keputusan Agent 0 (P-04) |
| G-3 🔒 | **ADR-06-01 (lapisan HTTP bersama)** — cakupan file §3.3 disetujui, termasuk kepemilikan file bersama (matriks ownership) | Persetujuan Agent 0 |
| G-4 | **Kontrak kamus v2 (C-09)** — perubahan breaking gateway + klien dirilis bersamaan | Persetujuan Agent 0 + Agent 17 (jadwal rilis gateway) |
| G-5 | **Room v6** — kenaikan versi + migrasi dijadwalkan sebagai pekerjaan eksplisit | Persetujuan Agent 0 |
| G-6 | **Keputusan yang DITUNDA (bukan gate implementasi, tetapi gate jadwal):** E-15 (uji POST), E-16 (komersial K1), SQLCipher + token SecretBox (Fase 11) — pekerjaan yang bergantung padanya **dilarang dijadwalkan** sampai keputusan ada | Dicatat; Agent 0 mengawasi |
| G-7 | **Kontrak dorman (ADR-06-11)** — Fase 7 dilarang membangun di atas `requiresModel`/`heavyBackground` sampai diputuskan | Dicatat sebagai pagar |
| G-8 | **Tidak ada tool API baru sebelum F-1…F-4 selesai** (lapisan bersama + migrasi Nusantara/Prayer/Area + retry) | Pagar Fase 7 (repair plan: "Jangan tambah tool API baru sebelum R-12") |

---

## 8. Pengujian arsitektur (untuk Fase 13)

Desain ini mensyaratkan — bukan menyarankan — tes berikut (pemilik: Agent 13):

| Area | Tes yang disyaratkan |
|---|---|
| Lapisan HTTP | Unit: profil timeout per kelas; retry (2× lalu gagal; 429 hormati `retry-after`; 4xx tanpa retry; POST tanpa retry); pre-check offline → gagal < 2 dtk; throttle Nominatim 1 req/dtk; batas 2 MB; redaksi log (token tidak pernah muncul di log) |
| Migrasi klien | Regresi existing: `NusantaraPhase2Test`, `PrayerTimesTest`, `NusantaraTest`, `ToolRegistryTest` — semua harus hijau tanpa perubahan ekspektasi |
| Cache | Unit: TTL per kelas; stale-while-revalidate; offline → cache tampil dengan penanda; invalidasi manual; batas 50 MB / LRU |
| Fallback | Unit: rantai berhenti di sukses pertama; kind yang tidak dapat di-fallback tidak memicu langkah berikut; penanda sumber benar; uji dengan fixture respons nyata Fase 2 (mis. payload error REST Countries sebagai fixture `INVALID_RESPONSE`) |
| UploadQueue | Regresi "proses mati saat RUNNING" (RV-07): bunuh proses → buka ulang → tugas dapat di-retry/dihapus (penahan); setelah F-12: WorkManager menjadwalkan ulang otomatis |
| Kamus v2 | Kontrak: gateway mengembalikan sinonim/contoh/audio untuk kata yang memilikinya; klien merender + penanda `truncated`; uji live sesudah P-03 |
| Migrasi Room | Uji migrasi 5→6: data existing utuh; skema `6.json` cocok dengan entitas |
| Gateway | Vitest existing (44 `test()` — selisih 42 vs 44 tetap harus dijelaskan Agent 13/17) + uji kontrak v2 |

**Yang tidak diklaim di sini:** uji live route gateway ber-auth (Fase 13/17,
F3-C-05); uji TalkBack runtime (RV-01); uji perangkat nyata (tanpa KVM di VM).

---

## 9. Risiko, asumsi, dan pertanyaan terbuka

### 9.1 Risiko sisa

| # | Risiko | Mitigasi dalam desain ini |
|---|---|---|
| R-A | Migrasi 6 klien menimbulkan regresi perilaku yang sudah teruji | Migrasi bertahap per klien + uji regresi per klien; fasad `NusantaraHttp` dipertahankan selama migrasi |
| R-B | Cache menampilkan data basi sebagai data baru | Penanda "data per {waktu}" + "luring" wajib (C-05 §4); stale-while-revalidate hanya untuk STATIC/DAILY |
| R-C | Provider komunitas mati mendadak (pola R1) | Rantai fallback + pencatatan kesehatan pasif; bukan jaminan — provider dapat mati lebih cepat dari rantai yang tersedia |
| R-D | Token instal disalahgunakan sebelum Fase 11 memutuskan | Revokasi server-side sudah ada (ganti `INSTALL_TOKEN_SECRET`); rate 30/menit + kuota 20/hari membatasi dampak |
| R-E | Throttle per host memperlambat UX bila antrean panjang | Batas antre 30 dtk + pesan jelas; throttle hanya untuk host yang terbukti membatasi |
| R-F | Room v6 tanpa migrasi yang benar menghapus data pengguna | Migrasi aditif saja; uji migrasi wajib; `fallbackToDestructiveMigration` hanya untuk downgrade (dipertahankan) |
| R-G | Kontrak kamus v2 dirilis tanpa klien yang cocok | Gate G-4: rilis bersamaan gateway + APK |

### 9.2 Asumsi

1. Kode di salinan kerja lokal = kode commit final `4d6995f` untuk `app/src`
   (diff kosong vs `4d6995f` — diverifikasi ulang di fase ini untuk
   `app/src/main/java/com/harimu/app/core/nusantara`,
   `core/prayer`, `core/area`, `core/ai`, `core/cloud`, `core/data`).
2. Gateway live (koreksi §0) — `GET /v1/health` 200 pada 2026-12-01.
   Route ber-auth **belum** dibuktikan fungsional; desain tidak bergantung
   pada bukti itu.
3. Status provider mengikuti verifikasi Fase 2 (2026-12-01); satu request
   membuktikan hidup + format, bukan ketahanan beban (batasan Fase 4 §1.3).
4. Gateway + APK dirilis sebagai satu paket inisiatif sehingga kontrak kamus
   v2 tidak perlu mendukung klien lama di lapangan.
5. Tidak ada tool API baru yang ditambahkan sebelum fondasi (F-1…F-4) selesai.
6. Estimasi hari-kerja mengikuti konvensi `05-REPAIR-PLAN.md` (kasar, 1 insinyur
   yang mengenal kode, termasuk tes regresi).

### 9.3 Pertanyaan terbuka (untuk Agent 0 — bukan blocker fondasi)

| # | Pertanyaan | Dampak bila belum dijawab |
|---|---|---|
| Q-1 | Apakah `NusantaraHttp` dihapus setelah migrasi, atau dipertahankan sebagai fasad permanen? | Kecil — fasad tipis tidak merugikan; hapus hanya bila tidak ada pemakai |
| Q-2 | Apakah Diagnostik API terlihat oleh semua pengguna, atau hanya di balik kunci diagnostik? | UX — default: terlihat (transparansi), tanpa pemilih provider sampai pengguna mengaktifkannya |
| Q-3 | Apakah cache klien juga dipakai untuk hasil gateway (di luar KV server)? | Diputuskan: tidak (C-05 §5) — kecuali bukti baru menunjukkan KV tidak cukup |
| Q-4 | Apakah `heavyBackground` dihapus dari kontrak `Tool`? | Kecil — ADR-06-11 membekukan, tidak menghapus |
| Q-5 | Siapa yang memantau kesehatan provider secara operasional (manusia)? | Proses, bukan kode — Agent 0 menetapkan peninjau berkala memakai data Diagnostik |

---

## 10. Ketertelusuran (temuan → desain → kontrak)

| Temuan Fase 5 / proposal Fase 3–4 | Desain (§) | Kontrak | ADR |
|---|---|---|---|
| A5-B01 UploadQueue RUNNING terjebak | §2.4, §7.2 F-9/F-12 | C-15 | ADR-06-06 |
| A5-B02 Tanpa cache/retry/offline (14 tool) | §4.3, §4.4, §5.4 | C-04, C-05 | ADR-06-03, ADR-06-04 |
| A5-B03 CORE-15 satu provider | §5.2 (rantai sholat) | C-06 | ADR-06-05 |
| A5-B04 Token plaintext; Room plaintext | `06-API-SECURITY.md` §4, §6 | C-12 (kunci baru) | ADR-06-08, ADR-06-14 (diserahkan ke Fase 11) |
| A5-B05 Kamus dibuang di gateway | §6.2 | C-09 | ADR-06-07 |
| A5-B06 CORE-16 payload 503 KB | §5.5 (batas 50/halaman) + §4.7 (batas 2 MB) | C-08, C-01 | ADR-06-12 |
| A5-B07 6 klien terpisah | §4 (seluruhnya) | C-01 | ADR-06-01 |
| A5-B08 NUS-11 musim basi | §5.4 (kelas DAILY) + isStale | C-05 | — (Gelombang 1) |
| A5-B09 9 ViewModel tanpa isStale | §3.1 (UI) | C-05 §4 | — (Gelombang 1) |
| A5-B15 Tanpa diagnostik/konfigurasi | §4.10, §5.6 | C-12, C-14 | ADR-06-10 |
| A5-B17 Tunggu timeout saat offline | §4.4 (pre-check) | C-01 | ADR-06-03 |
| A5-B20/B21 `Throwable` → INVALID_RESPONSE | §4.9 (error mapping) | C-03 | — (Gelombang 3) |
| D01 6 klien tanpa lapisan bersama | §4 | C-01 | ADR-06-01 |
| D02 13 parser + 3 `get()` identik | §4.6 | C-01, C-02 | ADR-06-01 |
| D03 UploadQueue bukan WorkManager | §2.4 | C-15 | ADR-06-06 |
| D04 Tanpa cache | §5.4 | C-05 | ADR-06-04 |
| D05 Plaintext sensitif | `06-API-SECURITY.md` | — | ADR-06-08, ADR-06-14 |
| D06 Kontrak dorman | §2.6 | — | ADR-06-11 |
| D10 Tanpa diagnostik | §4.10, §5.6 | C-12, C-14 | ADR-06-10 |
| D11 Timeout gateway 300 dtk seragam | §4.2 (profil) | C-01 | ADR-06-02 |
| F3-F-01 Lapisan HTTP bersama (3,60) | §4 | C-01 | ADR-06-01 |
| F3-F-02 Cache (3,55) | §5.4 | C-05 | ADR-06-04 |
| F3-F-03 Retry terpadu (3,95) | §4.3 | C-04 | ADR-06-03 |
| F3-F-04 Registry + health (3,30) | §5.1, §5.3 | C-06, C-11 | ADR-06-05, ADR-06-13 |
| F3-F-05 Offline-cache statis (3,90) | §5.4 | C-05 | ADR-06-04 |
| F3-F-06 Rate-limit client-side (3,60) | §4.5 | C-07 | ADR-06-02 |
| F3-F-07 UA + atribusi (3,55) | §4.8 | C-01, C-14 | ADR-06-12 |
| F3-F-08 Pagination terpadu (3,70) | §5.5 | C-08 | ADR-06-12 |
| F3-F-09 Validasi + error mapping (3,80) | §4.6, §4.9 | C-03, C-13 | ADR-06-03 |
| F3-F-10 Pengaturan + diagnostik (3,50) | §4.10, §5.6 | C-12, C-14 | ADR-06-10 |
| F3-E-01…E-16 Fallback (skor 2,80–4,90) | §5.2, §6.3 | C-06 | ADR-06-05 |
| F3-H-01 Token → SecretBox (3,45) | `06-API-SECURITY.md` §4 | — | ADR-06-08 (diserahkan) |
| F3-H-02 Kunci tidak pernah di APK (4,10) | `06-API-SECURITY.md` §3 | C-12 | — (kebijakan) |
| F3-H-03 Consent pihak ketiga (3,80) | `06-API-SECURITY.md` §7 | C-12 | ADR-06-10 |
| F3-H-05 Batas ukuran respons (3,60) | §4.7 | C-01, C-13 | ADR-06-02 |
| F3-I-07 Tanpa dependency baru (4,20) | §1.3, §3.2 prinsip 6 | C-01 | ADR-06-09 |

---

*Dokumen ini adalah hasil Fase 6 (Agent 6). Keputusan akhir implementasi ada pada
Chief Architect (Fase 0). Bila bukti baru muncul (uji POST lolos, kunci P2
didapat, keputusan pemilik diambil), dokumen ini direvisi dengan tanggal dan
alasan — bukan dengan mengubah isi lama diam-diam.*
