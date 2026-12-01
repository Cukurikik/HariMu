# 00 — Baseline HariMu (Fase 0, Agent 0)

> **Status:** Baseline terverifikasi dari kode, bukan dari klaim dokumentasi.
> **Tanggal baseline:** 2026-12-01.
> **Sumber kebenaran:** working tree lokal `~/workspace/harimu` (kode sama dengan remote `4d6995f`;
> git lokal tertinggal di `6092ac6`, remote di `63fc22a` — git log lokal **bukan** sumber kebenaran).
> **Lingkup:** investigasi + dokumentasi saja. Tidak ada file aplikasi yang diubah di fase ini.
> **Bahasa dokumen:** Indonesia (mengikuti `01-ARSITEKTUR.md`, `02-KATALOG-FITUR.md`, `docs/DECISIONS.md`).

Setiap klaim di dokumen ini dapat ditelusur ke file + baris yang disebut. Bila sebuah angka
berasal dari dokumen lain dan belum terverifikasi ulang dari kode, itu ditandai eksplisit.

---

## 1. Ringkasan eksekutif

| Fakta | Nilai terverifikasi |
|---|---|
| Modul Gradle | Satu modul `:app` (`settings.gradle.kts:16`, `include(":app")`) |
| Bahasa / UI | Kotlin 2.2.10, Jetpack Compose BOM 2025.05.00 + Material 3 |
| Build | AGP 9.1.1, KSP 2.3.5, Gradle 9.3.1 (tanpa wrapper), Java 17/21 |
| SDK | compileSdk 36, targetSdk 36, minSdk 26; `applicationId`/`namespace` `com.harimu.app`, v1.0.0 (code 1) |
| Tool terdaftar | **182 ID unik** di `ToolRegistry` (terverifikasi grep; lihat §3) |
| Grup tool | 7: CORE 16, VIDEO 30, AUDIO 28, IMAGE 47, PDF 21, CONVERTER 28, NUSANTARA 12 |
| Tool ber-API publik | 14 langsung (NUS-01..12 + CORE-15 + CORE-16) + 26 tool via AI Gateway + 4 cloud connections |
| File Kotlin main | 234 (`app/src/main/java/com/harimu/app`) |
| Test | 44 file unit + 7 file instrumented (6 test + 1 support); 391 anotasi `@Test` = 369 unit + 22 instrumented |
| Status test terakhir | Unit 369/369, instrumented 22/22, Harness run #22 Success (commit `4d6995f`, 2026-11-30) |
| Backend | `backend/ai-gateway` — Cloudflare Worker (TypeScript, Hono-style routing manual), 17 route, 44 `test()` di `gateway.test.ts` |
| Arsitektur DI | Manual `AppContainer` (`HariMuApp.kt:35`); **tanpa Hilt, tanpa submodul** (keputusan pemilik, `docs/DECISIONS.md` §20) |

**Temuan terpenting untuk inisiatif ini:**

1. **Tidak ada lapisan HTTP bersama.** Empat `OkHttpClient` terpisah (Nusantara, Prayer, Area, AI Gateway)
   dengan timeout dan kebijakan retry yang berbeda; tidak ada interceptor, logging terpusat,
   cache respons, atau pengecekan konektivitas. Ini adalah titik arsitektur yang paling
   membutuhkan keputusan di Fase 6 sebelum tool API baru ditambahkan.
2. **Tidak ada caching dan tidak ada perilaku offline** untuk tool API mana pun. Setiap
   pemanggilan Nusantara/Prayer/Area adalah satu percobaan tanpa retry; kegagalan hanya
   dipetakan ke pesan pengguna.
3. **13 dari 14 host API langsung adalah layanan komunitas tanpa SLA** (Vercel/Fly.io/Firebase
   milik perseorangan). Sapuan 2026-11-26 (`docs/PUBLIC_API_STATUS.md`) menemukan 19 dari 102
   entri katalog Indonesia sudah mati — kerapuhan provider adalah risiko nyata, bukan teoretis.
4. **Dokumentasi mengandung drift terverifikasi** terhadap kode (versi dependency, jumlah tool
   di `docs/DECISIONS.md` §5, jumlah endpoint gateway di `01-ARSITEKTUR.md` §7, konfigurasi
   cleartext). Daftar lengkap di §13. Agent fase berikut **wajib** memverifikasi dari kode.
5. **Gateway AI belum terverifikasi ter-deploy.** `wrangler.toml` berisi account/KV/R2, tetapi
   tidak ada bukti deploy di repo; `docs/DECISIONS.md` §22 mencatat deploy menunggu pemilik.

---

## 2. Arsitektur aktual

### 2.1 Modul dan dependensi

```
harimu/
├── app/                                  # satu-satunya modul Gradle (:app)
│   └── src/main/java/com/harimu/app/
│       ├── HariMuApp.kt                  # Application + AppContainer (DI manual)
│       ├── MainActivity.kt               # NavHost + rute type-safe (598 baris)
│       ├── navigation/                   # HariMuAppShell, HariMuNavigator, TopLevelDestination
│       ├── core/                         # design, toolapi, data, files, backup, ai, area,
│       │                                 # converter, nusantara, prayer, engines, media,
│       │                                 # jobs, pdf, security, recording, cloud
│       └── feature/                      # home, catalog, toolscreen, studios, tools,
│                                          # history, settings, area, favorites, nusantara, prayer
├── backend/ai-gateway/                   # Cloudflare Worker (TypeScript)
├── docs/                                 # 29 dokumen + dataset API
├── 01-ARSITEKTUR.md  02-KATALOG-FITUR.md  README.md  SKILL.md
└── gradle/libs.versions.toml             # katalog versi (tanpa wrapper)
```

Aturan dependensi (konvensi paket, **tidak** ditegakkan otomatis): `feature/*` hanya bergantung
ke `core/*`. Pengecualian bersama yang disengaja: `feature/studios` memakai layar generik
`ToolScreen` dari `feature/toolscreen` (`SKILL.md` §4).

**Dependency utama** (`gradle/libs.versions.toml`, terverifikasi 2026-12-01):

| Area | Dependency (versi katalog) |
|---|---|
| AndroidX | core-ktx 1.18.0, activity-compose 1.10.1, lifecycle 2.8.7, navigation-compose 2.8.9, room 2.7.0, datastore 1.1.7, work 2.10.0, paging-compose 3.3.6, exifinterface 1.3.7 |
| UI | Compose BOM 2025.05.00, material3, material-icons-extended |
| Media | media3 **1.6.1** (transformer/effect/common/exoplayer/ui-compose), ffmpeg-kit-full 8.1.9 (LGPL, `dev.ffmpegkit-maintained`) |
| ML | mlkit face-detection 16.1.7, mlkit subject-segmentation 16.0.0-beta1 (Play Services) |
| Gambar/PDF | coil 2.7.0, pdfbox-android 2.0.27.0, tesseract4android **4.9.0**, androidsvg 1.4 |
| Arsip | commons-compress 1.27.1, xz 1.10, junrar 7.5.5 (baca RAR saja), zip4j 2.11.5 |
| Jaringan/serialisasi | okhttp 4.12.0, kotlinx-serialization-json 1.7.3, coroutines 1.10.2 |
| Test | junit 4.13.2, robolectric 4.16.1, androidx-test core 1.7.0 / ext-junit 1.3.0 / runner 1.7.0, work-testing (versi `work` 2.10.0) |

**Tidak ada di dependency:** Retrofit, Ktor, Hilt/Dagger, SQLCipher, Tink/BouncyCastle,
LiteRT/TFLite/ONNX Runtime, ML Kit Text Recognition, detekt (plugin; hanya `config/detekt/detekt.yml`
yang ada tanpa plugin terdeklarasi — `docs/DECISIONS.md` §21).

### 2.2 Pola registry-driven

Alur eksekusi (`01-ARSITEKTUR.md` §2, terverifikasi dari kode):

```
UI (Compose) ──► ToolScreen(params) ──► JobManager ──► WorkManager / in-process
                                            │
                    ┌───────────────────────┼───────────────────────┐
                    ▼                       ▼                       ▼
            core/media                core/engines, core/pdf     core/ai
          (FFmpeg + Media3)        (Bitmap, PdfRenderer,    (Cloudflare Worker)
                                    ML Kit, ONNX/LiteRT*)
Hasil ──► files/ (temp → output) ──► Room (riwayat) ──► Share / SAF / Cloud upload
```

\* ONNX/LiteRT disebut di arsitektur tetapi **tidak ada** runtime ONNX di dependency maupun kode.

**Kontrak tool** (`core/toolapi/ToolModels.kt:224-252`):

```kotlin
interface Tool {
    val id: String                 // "VID-01"
    val group: ToolGroup           // CORE, VIDEO, AUDIO, IMAGE, PDF, CONVERTER, NUSANTARA
    val icon: ImageVector
    val engineLabel: String
    val inputSpec: InputSpec       // 19 varian: None, SingleImage, ..., TextInput
    val params: List<ToolParam>    // SliderParam, DropdownParam, ToggleParam, TextParam
    val isStub: Boolean            // default false
    val requiresNetwork: Boolean   // default false
    val requiresModel: ModelSpec?  // default null
    val dedicatedRoute: DedicatedScreenRoute?  // 23 rute layar khusus
    val heavyBackground: Boolean   // default false — TIDAK PERNAH di-override (dorman)
    val plannedPhase: String
    val aliasOfId: String?
    val titleRes / descriptionRes: Int
    suspend fun run(ctx: ToolContext, input: ToolInput): Flow<ToolProgress>
}
```

`ToolProgress` = `Queued | Running(percent, message) | Done(ToolResult) | Failed(error)`
(`ToolModels.kt:188-194`). `ToolContext` membawa `appContext`, `storage`, `isEnglish`,
`ai: AiClient?` (null di test/lingkungan tanpa gateway), `models: ModelManager?`.

**Registry** (`core/toolapi/ToolRegistry.kt:19-66`):

- 14 fungsi daftar digabung: `coreTools() + aiCloudTools() + utilityApiTools() + aiLocalTools() +
  videoTools() + stubVideoTools() + audioTools() + stubAudioTools() + imageTools() +
  stubImageTools() + pdfVaultTools() + converterTools() + converterSuiteTools() + nusantaraTools()`.
- `allTools` = `distinctBy { id }` + diurutkan per grup lalu nomor ID.
- `duplicateIds()` menangkap ID ganda (pernah terjadi CORE-05/06/07 di Fase 11; kini ada tes regresi).
- `findById` punya fallback ke `InternalMediaTestTool` (ID `DEV-REMUX`, bukan bagian registry).
- Pencarian: tokenisasi query, cocok di ID + judul id/en + deskripsi + engine + label grup,
  peringkat 0–4.

**Rute eksekusi** (`feature/toolscreen/ToolViewModel.kt:585-589`):

```kotlin
private fun shouldUseWorker(tool: Tool): Boolean = tool.requiresNetwork ||
    tool.requiresModel != null ||
    tool.group == ToolGroup.VIDEO ||
    tool.group == ToolGroup.AUDIO ||
    tool.group == ToolGroup.PDF ||
    tool.group == ToolGroup.CONVERTER
```

Artinya: grup VIDEO/AUDIO/PDF/CONVERTER + semua tool `requiresNetwork`/`requiresModel` berjalan
lewat `ToolJobWorker` (WorkManager, foreground service `dataSync`); grup CORE/IMAGE berjalan
in-process kecuali bila butuh network/model. `JobManager` memakai `JobQueuePolicy`
(`core/jobs/JobQueuePolicy.kt`) FIFO dengan **maksimal 2 job berat paralel**; `recoverPendingJobs()`
di `HariMuApp.onCreate()` menyelaraskan status WorkManager atau menjadwal ulang job yang terputus.

### 2.3 Navigasi

`navigation/TopLevelDestination.kt`: 5 tab utama — Beranda, Katalog, Favorit, Riwayat, Pengaturan.
Nusantara **bukan** tab (`showInNavigationBar = false`); dibuka dari kartu grup di Beranda
(`NusantaraRoute`, hub + data gempa). `HariMuAppShell.kt` (150 baris): `NavigationBar` compact
portrait, `NavigationRail` untuk lebar ≥600dp / landscape. `HariMuNavigator.kt` (20 baris):
`navigateToTopLevel` memakai `popUpTo(startDestination) + launchSingleTop + restoreState`.
Deep link OAuth: `harimu://oauth` (`AndroidManifest.xml`, `core/cloud/OAuthCallbackBus.kt`).

### 2.4 Engine

| Paket | File | Isi |
|---|---|---|
| `core/engines` | 17 | `ArchiveEngine`, `AudioEngine`, `ConverterEngine`, `EbookEngine`, `FontEngine`, `GifEncoder`, `ImageEngine`, `ImageFilterPipeline`, `ImageFormatMatrix`, `ImageGeometryMath`, `ImageIO`, `ImageLayerCompositor`, `ImageLutEngine`, `ImageOverlayEngine`, `PdfEngine`, `SvgEngine`, `VideoEngine` |
| `core/media` | 18 | `MediaJob` (FFmpeg), `Media3TransformerEngine`, `MediaProbe`, `FfmpegCapabilities` (probe runtime encoder/filter), `AudioStudioEngine`, `VideoEditorEngine`, `StemSplitterContract`, `SubtitleParser`, `Id3TagHelper`, dsb. |
| `core/pdf` | 4 | `PdfVaultEngine`, `OfficeConvertEngine`, `PdfOcrEngine`, `PdfRenderUtils` |
| `core/converter` | 2 | `ConverterFormatMatrix`, `ConverterWorkflow` |
| `core/ai` | 3 | `AiClient`, `AiLocalEngines`, `BackgroundSegmenter` |
| `core/nusantara` | 23 | 11 `*Api` + 11 `*Repository` + `NusantaraHttp` |
| `core/cloud` | 7 | `CloudUploader`, `UploadQueue`, `CloudCredentialStore`, `CloudModels`, `SigV4`, `OAuthPkce`, `OAuthCallbackBus` |
| `core/recording` | 6 | `ScreenRecorderEngine/Service`, `VoiceRecorderEngine/Service`, `SpectrumAnalyzer` |
| `core/security` | 2 | `SecretBox`, `VaultCryptoEngine` |
| `core/backup` | 1 | `BackupEngine` (`.omni` v2) |

**Dua jalur media** (`01-ARSITEKTUR.md` §3): Media3 Transformer/MediaCodec (hardware, cepat) dulu,
fallback otomatis ke FFmpeg bila gagal (`Media3TransformerEngine` → `MediaJob`). Encoder yang
dipakai hanya LGPL/native: `mpeg4`, `libvpx`, `libvorbis`, `libmp3lame`, `aac`, `flac`, `pcm_s16le`,
`mjpeg`, `copy` — **tanpa** `libx264`/`libx265`/`vidstab`/`rubberband`/`delogo`/`boxblur`
(`docs/DECISIONS.md` §19; guard runtime di `core/media/FfmpegCapabilities.kt`).

**Batas engine yang ditulis terbuka di katalog/dokumen** (bukan temuan baru Fase 0):

- PDF→Word/Excel/PowerPoint dan Word→PDF hanya "Dasar" (teks saja, tata letak hilang).
- VID-07 upscaler: Media3 H.264; jalur FFmpeg hanya penajaman (`mpeg4`+`unsharp`); **ditulis,
  belum diuji di perangkat**.
- IMG-11 upscale = resize lanczos + unsharp (bukan ESRGAN); IMG-12 hapus latar penuh = ML Kit
  Subject Segmentation (modul Play Services, **belum dijalankan di perangkat**), fallback flood-fill;
  IMG-19 bokeh = blur radial (bukan depth map); IMG-22 denoise = smart blur; AUD-20/AUD-04 stem
  split = mid/side DSP 2 jalur (bukan Demucs 4-stem).
- `ModelRegistry.downloadUrls` **sengaja kosong** (`core/files/ModelManager.kt:48`): 4 `ModelSpec`
  terdefinisi (u2net_seg 42 MB, whisper_tiny 75 MB, realesrgan_lite 18 MB, demucs_lite 84 MB)
  tetapi tidak ada URL unduhan — tidak ada tool yang mendeklarasikan `requiresModel` non-null.
- OCR Tesseract 8 bahasa; `tessdata` diunduh runtime dari `raw.githubusercontent.com/tesseract-ocr/tessdata_fast/main`,
  verifikasi hanya ukuran minimum 200 KB (tanpa checksum publik).

---

## 3. Feature groups (terverifikasi dari kode)

Dihitung dari literal ID di `feature/tools/*.kt` (`grep -rhoE '"(CORE|VID|AUD|IMG|PDF|CNV|NUS)-[0-9]+"'`):

| Grup | ID unik | File definisi utama | Catatan |
|---|---|---|---|
| CORE | 16 | `CoreAndVideoTools.kt`, `AiCloudTools.kt`, `AiLocalTools.kt` | Termasuk 5 tool cloud gateway + 2 REST langsung (CORE-15/16) |
| VIDEO | 30 | `VideoForgeBatch1/2Tools.kt`, `*ExtraTools.kt`, `CoreAndVideoTools.kt` | |
| AUDIO | 28 | `AudioForgeBatch1/2Tools.kt`, `*ExtraTools.kt`, `AudioAndPdfTools.kt` | |
| IMAGE | 47 | `ImageForgeBatch1/2Tools.kt`, `ImageTools.kt` | |
| PDF | 21 | `PdfVaultTools.kt`, `AudioAndPdfTools.kt` | |
| CONVERTER | 28 | `ConverterTools.kt`, `ConverterSuiteTools.kt` | 10 alias mendelegasikan ke tool lain |
| NUSANTARA | 12 | `NusantaraTools.kt` | Semua `requiresNetwork = true` |
| **Total** | **182** | 22 file di `feature/tools/` | 195 registrasi → 182 setelah `distinctBy` |

**Duplikasi registrasi (13 ID muncul di 2 file):** VID-06, VID-07, VID-18, VID-22, AUD-05,
AUD-13, AUD-27, IMG-23, IMG-24, IMG-25, PDF-06, PDF-07, PDF-15 — semuanya alias konverter yang
mendaftarkan ulang ID tool asal. Registry menanganinya diam-diam via `distinctBy`; guard
`duplicateIds()` + tes regresi ada untuk menangkap tabrakan tak disengaja.

**Alias:** `AliasTool` (`ConverterSuiteTools.kt:852`) mendelegasikan `inputSpec`, `params`,
`requiresNetwork`, `requiresModel`, `dedicatedRoute` secara lazy dari tool tujuan via
`ToolRegistry.findById`, lalu `run()` memanggil delegate. CNV-01/02/04/05/07/08/09/11/12/15
adalah alias; CNV-13 router tipis (`.docx` → PDF-07, selain itu → PDF-06). Hanya IMG-46 yang
memakai `aliasOfId = "VID-22"` (implementasi sendiri via `VideoEngine.extractFramesZip`).
Klaim katalog "±156 implementasi unik" **tidak dapat direproduksi** dari angka di atas dan
dicatat sebagai estimasi tak terverifikasi — Agent 5/14 harus menghitung ulang dengan definisi
yang eksplisit (alias delegate vs implementasi berbagi engine).

**Stub:** kelas `StubTool` ada (`feature/tools/StubTool.kt`, 54 baris, `isStub = true`, hasil
"Segera hadir") tetapi **tidak ada satu pun yang diinstansiasi** — `stubVideoTools()`,
`stubAudioTools()`, `stubImageTools()` semuanya `return emptyList()`
(`CatalogMediaStubs.kt:10-14`). `ToolRegistryTest` menegaskan tidak ada stub di grup CONVERTER.

**Tool `requiresNetwork = true` (26):** 12 NUS + 9 AiCloud + 1 AiLocal (AUD-27 STT cloud) +
2 CoreAndVideo (CORE-15/16) + 1 PdfVault (PDF-17) + 1 `ConverterFormatMatrix.kt:909`.

---

## 4. Integrasi Public API yang sudah ada

### 4.1 API langsung tanpa kunci (14 tool)

Satu klien bersama `NusantaraHttp` (`core/nusantara/NusantaraHttp.kt:53-99`) + dua klien mandiri
dengan pola yang sama (`PrayerTimesApi.kt`, `AreaLookupApi.kt`). Semua memakai OkHttp +
`kotlinx.serialization` (lenient, `ignoreUnknownKeys = true`). Tidak ada API key, tidak ada
header auth, tidak ada cache, tidak ada retry (lihat §5).

| Tool | Host (terverifikasi dari `DEFAULT_BASE_URL` di kode) | Data |
|---|---|---|
| NUS-01 Gempa Terkini | `data.bmkg.go.id` | `autogempa.json`, `gempaterkini.json`, `gempadirasakan.json` |
| NUS-02 Cuaca BMKG | `api.bmkg.go.id` + `www.emsifa.com` | `publik/prakiraan-cuaca?adm4=…`, wilayah emsifa |
| NUS-03 Wilayah Indonesia | `www.emsifa.com` | `api-wilayah-indonesia` (Paging desa) |
| NUS-04 Pahlawan Nasional | `indonesia-public-static-api.vercel.app` | `/api/heroes` |
| NUS-05 Gunung Berapi | `indonesia-public-static-api.vercel.app` | `/api/volcanoes` |
| NUS-06 Doa Harian | `doa-doa-api-ahmadramadhan.fly.dev` | `/api` |
| NUS-07 Cari Sekolah | `api-sekolah-indonesia.vercel.app` | `/sekolah?nama=…&page=…` (5 baris/halaman) |
| NUS-08 Kamus Basa Sunda | `hibersunda.vercel.app` | `/undakusukbasa/{kata}` |
| NUS-09 Bantu TTS | `kunci-tts-api.vercel.app` | `/api/answers?question=…` |
| NUS-10 Al-Qur'an | `quran-api-id.vercel.app` | `/surah`, `/surah/{n}` |
| NUS-11 Klasemen Sepak Bola | `football-standings-api-azharimm.vercel.app` | `/leagues`, `/leagues/{id}/standings?season=` |
| NUS-12 Data Pesantren | `api-pesantren-indonesia.vercel.app` | `/provinsi.json` → `/kabupaten/{id}.json` → `/pesantren/{id}.json` |
| CORE-15 Jadwal Sholat | `api.myquran.com` | `/v2/sholat/…` (di luar katalog; entri katalog "Quran API ID" adalah host berbeda) |
| CORE-16 Cari Kode Pos & Wilayah | `alamat.thecloudalert.com` | `/api/cari/index/?keyword=…` |

Pola lapisan (Fase 16/17): `*Api` (interface + `Http*Api` + `object *Json` parser) →
`*Repository` (bungkus `NusantaraHttp.run`) → ViewModel `StateFlow` → layar Compose
(`feature/nusantara/`, 24 file: 12 layar + 11 ViewModel + hub). Setiap layar punya loading,
kartu error + tombol coba lagi, teks id/en, catatan sumber.

**Status operasional (per `docs/PUBLIC_API_STATUS.md`, sapuan 2026-11-26 — kondisi dapat berubah,
bukan verifikasi Fase 0):** 12 entri hidup dan dipakai; 7 hidup dan layak jadi tool baru
(duplikat sekolah, lirik lagu, Alquran firebaseio, jadwal sholat statically, kode pos vanmason,
translate azharimm, Wikipedia); 11 hidup tetapi tidak dipakai (di luar tema/kedaluwarsa/duplikat);
48 dokumentasi hidup tetapi endpoint tidak terbukti (README tanpa host / harus self-host);
19 host mati (402/403/404/500/DNS); 5 bukan API ter-hosting. Agent 1/2 harus menyapu ulang —
angka ini sudah berumur dan Vercel deployment dapat dimatikan sewaktu-waktu (4 kasus
`DEPLOYMENT_NOT_FOUND` + 4 `DEPLOYMENT_DISABLED` sudah tercatat).

### 4.2 AI Gateway — Cloudflare Worker (26 tool cloud + utilitas)

**Sisi klien** (`core/ai/AiClient.kt`, 756 baris):

- Konfigurasi: URL gateway dari `SettingsRepository.aiGatewayUrl` (default kosong — **tidak ada
  URL default di kode**; pengguna menempel URL Worker di Pengaturan → AI Gateway).
- Validasi URL: harus `https://` (kecuali `http://10.0.2.2` untuk emulator); bila kosong →
  `AiException("ai_not_configured")`.
- Auth: token instal per perangkat — `POST /v1/install` dengan `installId` (UUID, DataStore),
  token disimpan di DataStore biasa (bukan SecretBox; komentar kode: token dapat dicabut server
  dengan mengganti `INSTALL_TOKEN_SECRET`). Token di-cache di memori, refresh otomatis sekali
  saat 401. Header `Authorization: Bearer <token>`.
- Consent: tool `requiresNetwork` menampilkan lencana + dialog izin sekali
  (`ai_upload_consent`, DataStore).
- Retry: hanya untuk error `retryable`, maks 2 percobaan, backoff `2^attempt` detik (maks 15 dtk),
  hormati `retry-after` (maks 30 dtk). `retryOnConnectionFailure(false)`. Pembatalan coroutine →
  `call.cancel()`.
- Batas: respons biner maks 96 MB (`MAX_BINARY_BYTES`), unduhan maks 512 MB
  (`MAX_DOWNLOAD_BYTES`); progres unggah per 64 KB.
- Kejujuran mock: **semua** hasil membawa flag `mock` (`x-mock: 1` / JSON `"mock": true`); UI
  menampilkan "MOCK" pada ringkasan.
- Error terstruktur `{code, message, retryable, retryAfterSec}`; kode yang dipetakan ke pesan
  pengguna: `ai_not_configured`, `quota_exceeded`, `rate_limited`, `provider_not_configured`,
  `unauthorized`, `network_error`, `bad_response`, `payload_too_large`, `incomplete_download`.

**Sisi server** (`backend/ai-gateway/`, TypeScript, `wrangler.toml`):

- 17 route di `src/index.ts`: `GET /v1/health`, `POST /v1/install`, `GET /v1/download/:key`,
  `GET /v1/quota`, `POST /v1/text-to-speech`, `POST /v1/image-generate`,
  `POST /v1/image-edit/:op`, `POST /v1/image-analyze`, `POST /v1/speech-to-text`,
  `POST /v1/chat`, `POST /v1/translate`, `GET /v1/geocode`, `GET /v1/rates`,
  `GET /v1/dictionary`, `GET /v1/weather`, `POST /v1/video-generate`, `GET /v1/jobs/:id`.
  (`01-ARSITEKTUR.md` §7 hanya mencantumkan 7 — drift, lihat §13.)
- Provider (`src/providers/`): `cloudflare` (Workers AI binding `AI`), `openai-compatible`
  (fallback bila binding AI tidak ada + `OPENAI_API_KEY`), `replicate` (video async, 501 bila
  token kosong), `mock` (default dev; WAV 440 Hz / PNG 1×1 / placeholder bertanda), `chain`
  (fallback berantai), `translation`, `weather`, `geocoding`, `rates`, `dictionary`.
- Model Workers AI (tanpa kunci pihak ketiga): TTS `@cf/deepgram/aura-1`, gambar
  `@cf/black-forest-labs/flux-1-schnell`, edit `@cf/runwayml/stable-diffusion-v1-5-img2img`,
  vision `@cf/meta/llama-3.2-11b-vision-instruct`, STT `@cf/openai/whisper`.
- Utilitas tanpa kunci di gateway: geocoding Open-Meteo, kurs Frankfurter
  (`api.frankfurter.dev`), kamus `api.dictionaryapi.dev`; translasi via LibreTranslate
  (`libretranslate.de`).
- Limit server (`wrangler.toml` `[vars]` produksi): `PROVIDER_MODE=live`, rate 30/menit/instalasi,
  kuota harian 20 (bobot: TTS 1, analisa 1, gambar 2, STT 2, video 5), `MAX_UPLOAD_BYTES` 10 MiB,
  `TOKEN_TTL_SEC` 2592000 (30 hari), install 10/menit + 40/hari/IP, job video TTL 24 jam,
  KV namespace `JOBS`, R2 bucket `harimu-ai-artifacts`, unduhan bertanda tangan HMAC 10 menit.
  Dev env (`[env.dev]`): `PROVIDER_MODE=mock`, rate 60/menit, kuota 50.
- Secret wajib (tidak ada di repo, via `wrangler secret put`): `INSTALL_TOKEN_SECRET`,
  `DOWNLOAD_SIGNING_SECRET`; opsional `INSTALL_REGISTRATION_KEY`, `REPLICATE_API_TOKEN` +
  `REPLICATE_VIDEO_VERSION`.
- **Status deploy: BELUM TERVERIFIKASI.** `wrangler.toml` berisi `account_id`
  `f42c984dced6af826814bc3cf0dd42da` + ID namespace KV + nama bucket R2, tetapi tidak ada bukti
  deploy di repo; `docs/DECISIONS.md` §22 mencatat deploy menunggu pemilik. Agent 2/17 harus
  memverifikasi sebelum mengklaim gateway "live".

**Tool yang memakai gateway** (via `AiClient`, `requiresNetwork = true`): CORE-02 (video gen),
CORE-03 (TTS), CORE-04 (analyze image), CORE-10 (chat), CORE-11 (translate), CORE-12 (weather),
CORE-13 (rates), CORE-14 (dictionary), IMG-13/14/15/16/17/18/20/21 (image edit/gen),
PDF-17 (document recognition), AUD-27 (STT). Tanpa gateway terkonfigurasi tool-tool ini gagal
dengan pesan jelas (bukan hasil palsu).

### 4.3 Cloud Connections (unggah hasil, bukan API data)

`core/cloud/` (7 file): S3/R2 SigV4 `PUT` path-style (`SigV4.kt`), Google Drive OAuth PKCE
(scope `drive.file`, `uploadType=multipart`, tanpa resumable), Dropbox OAuth PKCE
(`/2/files/upload`), REST kustom (multipart + header JSON). Kredensial disegel `SecretBox` ke
`filesDir/cloud/credentials.bin`. `UploadQueue.kt`: antrean persisten (`filesDir/cloud_queue/`),
proses berurutan, retry 2s/8s/30s maks 3× untuk galat jaringan/5xx, 4xx langsung FAILED,
diproses manual via tombol (bukan WorkManager), tanpa unggah paralel, tanpa multipart >5 GB.
Tombol "Unggah ke cloud" ada di `ResultCard` semua tool.

### 4.4 Dataset katalog (bukan runtime)

Tidak ada kode runtime yang membaca file-file ini; semuanya referensi/dokumentasi:

| File | Isi terverifikasi |
|---|---|
| `docs/DATA_PUBLIC_API.json` | 1.114.148 byte; `{"metadata", "apis": [...]}`; **3.542 entri**; 54 kategori; sumber `publicapi.dev` 1.839 + `publicapis.dev` 1.703; field `site, link, name, category, description, auth, https, cors`. **Cacat data: seluruh 1.703 entri `publicapis.dev` bernilai `auth/https/cors = null`** — Agent 1 harus menangani/memperbaiki, bukan menganggapnya "tanpa auth". Kategori terbesar: Development 365, Games & Comics 202, Geocoding 194, Government 178, Finance 149. |
| `docs/DATA_PUBLIC_API_AUTH.json` | 859.575 byte; **2.100 entri** (auth ≠ none); 55 kategori; `publicapi.dev` 1.064 + `publicapis.dev` 1.036; auth: apiKey 1.757, OAuth 311, X-Mashape-Key 12, API Key 8, Yes 4, API Key+Bearer 3, User-Agent 2, Bearer 1, dst. Field tambahan: `scrape_status`, `auth_required`, `auth_type`. |
| `docs/DATA_PUBLIC_API_INDONESIA_NONE.json` | 42.116 byte; **102 entri**, semua `authentication: false`; field `apiName, status, documentationUrl, developer, description, authentication, _category`. Sumber: `farizdotid.github.io/DAFTAR-API-LOKAL-INDONESIA`. |
| `docs/PUBLIC_API_AUTH.md` | Tabel 2.100 API ber-auth (dibuat 2026-11-26; ringkasan: API Key 1.783, OAuth 311, Bearer 1, API Key+Bearer 3, Header User-Agent 2). |
| `docs/PUBLIC_API_STATUS.md` | Sapuan 102 entri Indonesia 2026-11-26 (lihat §4.1). |
| `docs/DECISIONS.md` (31 butir) | Keputusan teknis P0–K8 + Fase 15–17 + kebijakan verifikasi §31. |
| `docs/LICENSES.md` | Lisensi library + sumber data pihak ketiga (lihat §5.4). |
| `02-KATALOG-FITUR.md` | 182 tool + referensi dataset. |
| `Docs/AgentSkills/` | Inisiatif terpisah (audit 84 skills, lock 84/84) — bukan bagian inisiatif ini; jangan campur. |

---

## 5. Infrastruktur provider / network / caching / offline / auth

### 5.1 Empat klien HTTP terpisah (tidak ada lapisan bersama)

| Klien | File | Timeout (connect/read/call) | Retry | Cache | Dipakai oleh |
|---|---|---|---|---|---|
| `NusantaraHttp` | `core/nusantara/NusantaraHttp.kt:55-62` | 15 / 20 / 25 dtk | tidak ada | tidak ada | NUS-01..12 |
| `PrayerTimesApi` | `core/prayer/PrayerTimesApi.kt:82-84` | 15 / 15 / 20 dtk | tidak ada | tidak ada | CORE-15 |
| `AreaLookupApi` | `core/area/AreaLookupApi.kt:69-71` | 15 / 15 / 20 dtk | tidak ada | tidak ada | CORE-16 |
| `AiClient` | `core/ai/AiClient.kt:158-164` | 20 / 180 / 180 dtk, call 300 dtk | maks 2, backoff eksponensial, hormati `retry-after` | tidak ada | semua tool gateway |
| `ModelManager` | `core/files/ModelManager.kt` | (OkHttp default — tidak di-set eksplisit) | tidak ada | tidak ada | unduh model (URL kosong) |
| `CloudUploader` | `core/cloud/CloudUploader.kt` | (per-provider) | antrean 2s/8s/30s, 3× | tidak ada | unggah hasil |

Tidak ada `Retrofit`, `Ktor`, interceptor, `Cache`, `EventListener`, atau pengecekan
konektivitas (`ConnectivityManager`) di kode main. Tidak ada `TODO`/`FIXME` di `app/src/main`
(grep 2026-12-01: 0 hasil) — utang teknis hanya terdokumentasi di `docs/DESIGN-SYSTEM.md` §9/§11
dan `docs/DECISIONS.md`, bukan di kode.

**Error handling Nusantara** (`NusantaraHttp.kt:15-50`): tiga jenis — `HTTP` (kode status),
`INVALID_RESPONSE` (parse gagal), `NETWORK` (`IOException`) — masing-masing dengan pesan
pengguna id/en yang menyebut nama layanan. Hasil kosong dari provider diperlakukan sebagai
"tidak ditemukan", bukan error (NUS-08/09/16).

### 5.2 Caching — TIDAK ADA

Tidak satu pun klien HTTP di atas mengonfigurasi `OkHttpClient.cache()`. Tidak ada cache
respons API, tidak ada TTL, tidak ada invalidasi. Konsekuensinya:

- Setiap buka layar Nusantara = panggilan jaringan baru (kecuali data yang sudah dimuat di
  `StateFlow` selama layar hidup).
- Gateway melakukan caching **di sisi server** (KV: geocode 30 hari, kurs 12 jam, kamus 7 hari)
  — itu satu-satunya caching di seluruh jalur API.
- Coil dipakai untuk gambar (ikon cuaca BMKG, preview) dengan cache bawaan Coil — bukan cache
  data API.
- `NUS-03` memakai Paging (desa bertahap); `NUS-07` paging manual (5 baris/halaman).

### 5.3 Offline — TIDAK ADA (kecuali pesan error)

- Tidak ada mode offline, tidak ada antrean permintaan offline, tidak ada penyimpanan respons
  untuk dibaca luring. Tool API gagal dengan pesan "Tidak ada koneksi ke …" saat `IOException`.
- Pengecualian: `NUS-01` tetap menampilkan kartu gempa terbaru bila feed daftar gagal
  (fallback parsial di UI, bukan cache); jadwal sholat `lakuapik` (statically.io) dicatat di
  `PUBLIC_API_STATUS.md` sebagai kandidat cadangan luring — **belum** diimplementasikan.
- Semua tool non-API (182 − 26 tool network) bekerja penuh offline — itu kekuatan arsitektur
  yang harus dipertahankan (prinsip "on-device dulu", `01-ARSITEKTUR.md` §1).

### 5.4 Auth & kredensial

| Mekanisme | Lokasi | Catatan |
|---|---|---|
| Token instal AI | `SettingsRepository` (DataStore biasa) + `AiClient.ensureToken()` | UUID per perangkat; token HMAC-SHA256 `INSTALL_TOKEN_SECRET`, TTL 30 hari; dapat dicabut server. **Disimpan plaintext di DataStore** — disengaja & didokumentasi di komentar kode, tetapi tetap permukaan serangan bila perangkat di-root. Agent 11 harus menilai ulang. |
| SecretBox | `core/security/SecretBox.kt:21` | AES-256-GCM, kunci master AndroidKeyStore `harimu_secretbox`; `seal`/`unseal` string+byte. Dipakai `CloudCredentialStore`. |
| Key Vault | `core/security/VaultCryptoEngine.kt:34` | AES non-ekspor di Keystore; RSA/EC private key disegel kunci master `harimu_vault_master`; ekspor PEM digerbangi kredensial perangkat (`KeyguardManager`), **bukan** `setUserAuthenticationRequired` (keputusan tertulis). |
| OAuth PKCE | `core/cloud/OAuthPkce.kt` (82 baris) | Drive + Dropbox, tanpa client secret, `state` diverifikasi, redirect `harimu://oauth`; refresh token otomatis sebelum unggah, disimpan tersegel. |
| SigV4 | `core/cloud/SigV4.kt` (156 baris) | PUT path-style; vektor test AWS; tanpa virtual-host style, tanpa multipart, tanpa presigned URL. |
| API key provider | **Tidak ada di APK** | Semua kunci provider AI hanya sebagai `wrangler secret` di Worker. Aturan 6 direktif sudah dipatuhi di arsitektur ini. |
| Network security | `app/src/main/res/xml/network_security_config.xml` | Cleartext **dilarang** global, kecuali `localhost`, `10.0.2.2`, `127.0.0.1` (emulator/dev). Debug variant (`app/src/debug/res/xml/`) menambahkan domain `harimu-ai-gateway.njirlah.workers.dev` + `workers.dev`. |
| Izin manifest | `AndroidManifest.xml` | `INTERNET`, `RECORD_AUDIO`, `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE` (+`DATA_SYNC`, `MICROPHONE`, `MEDIA_PROJECTION`), `SYSTEM_ALERT_WINDOW` (dipertahankan atas keputusan pemilik — deklarasi Play "Display over other apps"). Tanpa izin lokasi/penyimpanan luas; Photo Picker/SAF dipakai. |

**Lisensi sumber data & library yang relevan dengan API** (`docs/LICENSES.md`, terverifikasi
terhadap katalog versi kecuali drift §13): semua library Apache-2.0/EPL-1.0/OFL/UnRAR/Public
Domain; FFmpeg LGPL-3.0 (tanpa GPL); iText/MuPDF AGPL **ditolak**. Sumber data: Open-Meteo
CC BY 4.0 **non-komersial saja** (<10.000/hari) — **blocker komersialisasi CORE-12** bila
HariMu dimonetisasi; Frankfurter gratis termasuk komersial; Wiktionary CC BY-SA; BMKG/emsifa/
yogski/doa-doa-api/sekolah/hibersunda/kunci-tts/quran-api-id/football-standings/pesantren —
data publik tanpa SLA, atribusi ditampilkan di ringkasan hasil.

---

## 6. Storage

### 6.1 Room — `harimu.db`, versi 5

`core/data/AppDatabase.kt:13-62`: 6 entitas, `exportSchema = true`, skema `5.json` sudah di-commit
(`app/schemas/com.harimu.app.core.data.AppDatabase/5.json`).

| Tabel | Entitas | Isi |
|---|---|---|
| `history` | `HistoryEntity` | toolId, judul, grup, outputPath/Name, mime, ukuran, ringkasan, sukses, `jobId`, `outputsJson`, `textOutput`, `errorMessage`, createdAt |
| `favorites` | `FavoriteEntity` | toolId (PK), addedAt |
| `vault_keys` | `VaultKeyEntity` | alias, algoritma, ukuran kunci, publicKeyPem, **privateKeyPem (tersegel Keystore)**, fingerprint SHA-256, keystoreBacked |
| `jobs` | `JobEntity` | jobId (PK), workRequestId, toolId, status, progres, output, `executionMode` (WORKER/IN_PROCESS), `inputJson`, `outputsJson`, `textOutput`, `isRetryable`, startedAt/completedAt |
| `video_projects` | `VideoProjectEntity` | id, judul, `clipsJson`, resolusi output, lastExportPath |
| `audio_projects` | `AudioProjectEntity` | id, judul, `tracksJson`, masterVolume, lastExportPath |

Migrasi: hanya `MIGRATION_4_5` yang ada; upgrade **wajib** Migration eksplisit (keputusan
`docs/DECISIONS.md` §18); `fallbackToDestructiveMigrationOnDowngrade()` saja (downgrade boleh
destruktif, upgrade tidak). **Implikasi Fase 7+:** tool API baru yang butuh tabel Room baru
(cache API, provider health, favorit API) wajib menulis Migration + skema — Agent 6/15 harus
menjadwalkan ini sebagai pekerjaan eksplisit, bukan "nanti".

**Tidak ada SQLCipher** — DB plaintext di disk; yang terlindungi hanya private key vault
(tersegel Keystore). Riwayat/favorit dapat dibaca bila perangkat di-root.

### 6.2 DataStore — `harimu_settings`

`core/data/SettingsRepository.kt`: 15 kunci (lihat §7). Default: tema DARK, dynamicColor false,
bahasa Indonesia, kualitas output 90, autoCleanTemp true, `aiGatewayUrl` kosong,
`aiUploadConsent` false. `applyImported()` dipakai impor `.omni`.

### 6.3 File

`core/files/FileStorageManager.kt` (217 baris): nama keluaran
`HariMu_<tool>_<yyyyMMdd_HHmmss>.<ext>`; temp dibersihkan saat startup + setelah tiap job;
cek ruang disk sebelum eksekusi; ekspor ke folder SAF (`OpenDocumentTree`), MediaStore,
`CreateDocument`; berbagi via FileProvider (`${applicationId}.fileprovider`).
`ModelManager.kt` (166 baris): model di `noBackupFilesDir/models`, unduh atomik `.part`,
verifikasi SHA-256 bila `sha256` diisi, hapus bila checksum gagal.
`BackupEngine.kt`: `.omni` = ZIP (`manifest.json` skema 2 + settings/favorites/history +
metadata kunci); enkripsi `OMNIENC2` AES-GCM PBKDF2-HMAC-SHA256 310k iterasi; impor menerima
`OMNIENC1` + ZIP v1 (migrasi); private key **tidak** diekspor; riwayat dibatasi 500 entri.

---

## 7. Settings (pengaturan yang ada)

`feature/settings/SettingsScreen.kt` + `CloudConnectionsCard.kt` + `OpenSourceLicensesScreen.kt`
(lisensi statis dari `docs/LICENSES.md`).

| Pengaturan | Kunci DataStore | Default | Relevan API |
|---|---|---|---|
| Tema | `theme_mode` | DARK (SYSTEM/LIGHT/DARK/AMOLED) | — |
| Warna dinamis | `dynamic_color` | false (opt-in, Android 12+) | — |
| Bahasa | `is_english` | false (id default; en tersedia) | — |
| Kualitas output | `output_quality` | 90 (30–100) | — |
| Bersihkan temp otomatis | `auto_clean_temp` | true | — |
| Folder output | `output_folder_uri` / `output_folder_label` | kosong (SAF) | — |
| Cloud endpoint/bucket | `cloud_endpoint` / `cloud_bucket` | kosong (S3/R2) | Cloud Connections |
| URL AI Gateway | `ai_gateway_url` | kosong | Semua tool gateway |
| ID instal AI | `ai_install_id` | UUID digenerate | Auth gateway |
| Token instal AI | `ai_install_token` + `ai_install_token_expires` | kosong | Auth gateway |
| Izin unggah AI | `ai_upload_consent` | false | Consent tool cloud |

**Tidak ada** pengaturan: timeout jaringan, retry, cache API, pemilihan provider, API key
pengguna, pemilihan endpoint Nusantara, mode offline, atau diagnostik API. Semua ini adalah
celah yang akan diisi Fase 6/12 (bila disetujui) — bukan kekurangan yang boleh ditambal
diam-diam di Fase 7.

---

## 8. Design system

Sumber: `docs/DESIGN-SYSTEM.md` (257 baris) + `core/design/` (34 file: `Theme.kt`, `Tokens.kt`,
`DesignSurfaces.kt`, `DesignChrome.kt`, `DesignInputsAndActions.kt`, `DesignStatusAndCards.kt`,
`DesignFeedback.kt`, `ToolFileComponents.kt`, `ToolInputComponents.kt`,
`ToolParameterComponents.kt`, `ToolProgressComponents.kt`, `ToolResultComponents.kt`,
`ComponentPreviews.kt` + komponen per grup `audio/`, `converter/`, `image/`, `jobs/`, `pdf/`,
`utilities/`, `video/`).

- **Identitas:** "Precision Pocket Workshop" — permukaan tonal (bukan shadow), Material 3.
- **Warna:** Primary `ElectricOrange #FF6B2C` (dark/AMOLED) / `#C8430C` (light); sukses
  `TealEmerald #00BFA5` / `#007A6A`; 7 aksen grup (hanya badge/ikon tile, bukan seluruh kartu).
  Kanvas: Light `AlabasterBg #F6F7FB`, Dark `DeepObsidian #11141C`, AMOLED `PureBlack #000000`.
  Elevasi kartu `0.dp` (border hairline 1.dp, bukan shadow).
- **Tipografi:** `PlusJakartaSans` (UI, `res/font/plus_jakarta_sans.ttf`, OFL) +
  `JetBrainsMono` (telemetri, `tnum`, `res/font/jetbrains_mono.ttf`, OFL).
- **Token** (`HariMuThemeTokens`): spacing 4–40dp; layout `formMaxWidth 640dp`,
  `catalogMaxWidth 760dp`, `dashboardMaxWidth 1040dp`; elevation 0/1/2/6dp; borders hairline
  1dp; ikon 16–56dp; shapes 6–24dp; kontrol `minTouchTarget 48dp`; motion 150/220/280ms;
  semantik `success/warning/info` + `contrastSafeAccent(accent)`.
- **Pola eksekusi UI (3 grammar):** A — Quick Tool (`ToolScreen`, 4 langkah vertikal / 2-pane
  ≥840dp); B — Workbench Studio (canvas-first: Video Editor, Audio Studio, Image Matrix, PDF
  Studio, Recorder, Key Vault); C — Async Job (`ProgressSheet` + `ToolResultCard` dengan rantai
  aksi Buka/Bagikan/Simpan/Unggah Cloud/Lihat di Job Center).
- **Aturan keras:** tanpa gradien aurora/blur/glassmorphism; tanpa kartu-dalam-kartu (pakai
  `HariMuSectionCard` + `HariMuInsetPanel` tanpa border); tanpa emoji di judul/badge; tanpa
  angka/progres palsu; tanpa string hardcode (wajib `strings.xml` id+en); target sentuh ≥48dp;
  `LazyColumn`/`LazyRow` wajib `key` + `contentType`; tanpa I/O sinkron di komposisi.
- **Cacat yang sudah didokumentasi** (`docs/DESIGN-SYSTEM.md` §3.3, §7.1, §9, §11 — untuk
  Agent 5/12, bukan temuan baru Fase 0): `GroupGridCard` (`HomeScreen.kt`) dan `ResultItemRow`
  (`ToolResultComponents.kt`) masih memakai warna grup mentah (belum `contrastSafeAccent`);
  `HariMuTopBar` masih berjudul statis "HariMu" (bukan judul destinasi aktif); `TextResultPreview`
  (`ToolResultComponents.kt:309`) membaca file sinkron `readText()` di komposisi;
  `SettingsScreen.kt` memindai disk/model sinkron di `remember`; `AudioStudioScreen.kt`
  mencampur koordinat px/dp untuk playhead; `collectAsState()` masih dipakai di
  `AudioStudioScreen`/`ImageMatrixScreen` (seharusnya `collectAsStateWithLifecycle()`).

---

## 9. Testing & CI

### 9.1 Test Android

| Jenis | File | Jumlah |
|---|---|---|
| Unit (JVM/Robolectric) | `app/src/test/java/com/harimu/app/` — 44 file | 369 `@Test` (dihitung: total 391 − 22 instrumented) |
| Instrumented | `app/src/androidTest/` — 6 file test + `InstrumentedTestSupport.kt` | 22 `@Test` |
| Gateway (vitest/workerd) | `backend/ai-gateway/test/gateway.test.ts` | 12 `describe`, 44 `test()` |

Konfigurasi: `testOptions.unitTests.all { it.forkEvery = 1 }` (`app/build.gradle.kts`) —
isolasi JVM per kelas (perbaikan iter-17 CI-fix: wedge komposisi antar-kelas); biaya: suite
penuh ~13 menit di CI. `isIncludeAndroidResources = true`. Aset sampel kecil di
`app/src/androidTest/assets/`. `ToolRegistryTest` mengunci: 182 ID, tanpa duplikat, tanpa stub
di CONVERTER. `ConverterCoreTest` (16), `ConverterSuiteTest` (15), `NusantaraPhase2Test`
(parsing respons nyata + error mapping + registrasi 12 tool).

**Status terakhir terverifikasi (2026-11-30, commit `4d6995f`):** GH unit run 46353619787
TOTAL=369 FAILURES=0; CI run 46353619736 instrumented 22/22; Harness run #22 Success
(Stage 1 unit 50/50 dalam 5 kelas; Stage 2 vitest 42/42). **Catatan:** file gateway test kini
memiliki 44 `test()` vs run terakhir yang tercatat 42/42 (Fase 15) — selisih 2 belum
dijelaskan; Agent 13/17 harus menjalankan ulang dan mencatat.

### 9.2 CI

- `.github/workflows/android-ci.yml` — 3 job: `android` (ktlint 1.5.0 dari Maven Central dengan
  verifikasi SHA-1 → generate debug keystore → `assembleDebug` → `testDebugUnitTest` →
  `lintDebug` → `assembleRelease` R8 unsigned), `backend` (Node 22, `npm ci`, typecheck, vitest),
  `instrumented` (`continue-on-error: true`, emulator API 34 google_apis x86_64, KVM,
  `connectedDebugAndroidTest`). Trigger push/PR ke main/master; `concurrency` cancel-in-progress.
  **Langkah "Generate debug keystore" di file ini HANYA ada di working tree lokal** —
  verifikasi via `raw.githubusercontent.com` 2026-12-01: remote 0 kecocokan. Push file workflow
  diblokir (GitHub App tanpa izin Workflows, 403). Agent 17 harus tahu ini sebelum mengklaim
  "CI hijau" dari file lokal.
- `.github/workflows/android-unit-tests.yml` — unit saja + ringkasan JUnit XML
  (`TOTAL=/FAILURES=/ERRORS=/SKIPPED=`).
- `.harness/.../pipeline_Cukurikik_HariMu_build_ccfd.yaml` — 2 stage: "Android Build and Test"
  (JDK 21 + Gradle 9.3.1, keystore, `assembleDebug`, unit test 5 kelas = 50 test) dan
  "Backend AI Gateway Tests" (`OnPipelineSuccess`, Node 22, typecheck, vitest). **Tanpa trigger
  push** — seluruh 20 eksekusi sebelum 2026-11-30 adalah manual.
- Tanpa Gradle wrapper (`gradlew` tidak ada); CI memasang Gradle 9.3.1.
- Lint: 0 error pada verifikasi terakhir yang tercatat; jumlah warning tidak diverifikasi
  ulang di Fase 0 (jangan kutip angka lama).

---

## 10. Keterbatasan teknis (terverifikasi)

1. **Tanpa cache respons API** di klien mana pun (§5.2).
2. **Tanpa retry** di Nusantara/Prayer/Area (§5.1); tanpa pengecekan konektivitas eksplisit.
3. **Tanpa mode offline** untuk tool API (§5.3).
4. **Empat klien HTTP terpisah** tanpa lapisan bersama — timeout/retry/error tidak konsisten.
5. **Gateway belum terverifikasi ter-deploy** (§4.2); tanpa gateway, 26 tool cloud tidak berfungsi.
6. **Model ML on-device belum ada yang benar-benar terunduh** — `downloadUrls` kosong; semua
   tool "ML" berjalan dengan algoritma klasik (heuristik) atau cloud.
7. **ML Kit Subject Segmentation belum dijalankan di perangkat** (modul Play Services);
   VID-07 belum diuji di perangkat; beberapa klaim "Ditulis, belum diuji" di katalog.
8. **Room tanpa SQLCipher**; riwayat/favorit plaintext; token instal AI plaintext di DataStore.
9. **Tanpa Play Integrity attestation** (dicatat di `docs/DECISIONS.md` §18).
10. **Tidak ada Baseline Profile / macrobenchmark**; ukuran AAB terakhir yang tercatat 78,00 MiB
    (unsigned, 2026-11-25, `docs/DECISIONS.md` §25 — belum diverifikasi ulang).
11. **Tidak ada Gradle wrapper**; build lokal butuh toolchain + MITM proxy
    (`127.0.0.1:18080`) karena egress TLS Java tanpa ALPN diblokir di VM ini.
12. **Workflow CI lokal ≠ remote** (langkah keystore hanya lokal; §9.2).
13. **Katalog dataset punya 1.703 entri tanpa field auth/https/cors** (§4.4) — Agent 1 wajib
    menangani.
14. **Fork-per-kelas (`forkEvery = 1`)** membuat suite lambat; DB Room `harimu.db` tidak pernah
    ditutup oleh test (diketahui sejak CI-fix iter 17).
15. **UploadQueue bukan WorkManager** — antrean cloud hanya diproses saat aplikasi berjalan dan
    tombol ditekan; tanpa unggah paralel; tanpa resumable Drive; tanpa multipart >5 GB.
16. **PDF→Office hanya "Dasar"**; RAR/7Z hanya baca; WOFF2 dan OTF(CFF)↔TTF ditolak eksplisit;
    HEIC/AVIF tulis tidak didukung; SVG baca via AndroidSVG (tanpa filter/teks font sistem).

---

## 11. Risiko arsitektural (untuk Fase 6)

| # | Risiko | Bukti | Dampak bila diabaikan |
|---|---|---|---|
| R1 | Provider komunitas mati tanpa pemberitahuan | 19/102 mati di sapuan 2026-11-26; 4 `DEPLOYMENT_NOT_FOUND` + 4 `DEPLOYMENT_DISABLED` | Tool NUS mati satu per satu; butuh fallback/abstraksi provider |
| R2 | Tanpa cache → setiap buka layar = panggilan baru | §5.2 | Boros kuota/data, lambat, rapuh saat jaringan fluktuatif |
| R3 | Tanpa retry di 3 dari 4 klien | §5.1 | Gagal sesaat = gagal total bagi pengguna |
| R4 | Empat klien HTTP terpisah | §5.1 | Perilaku tidak konsisten; perbaikan harus diulang 4× |
| R5 | Gateway single point of failure + belum terverifikasi deploy | §4.2 | 26 tool cloud mati bersamaan; tanpa gateway tidak ada fallback |
| R6 | Open-Meteo non-komersial | `docs/LICENSES.md` | CORE-12 ilegal dipakai bila HariMu dimonetisasi |
| R7 | Token instal plaintext di DataStore; tanpa Play Integrity | §5.4 | Penyalahgunaan kuota gateway bila token bocor/di-root |
| R8 | Room tanpa enkripsi; migrasi wajib manual | §6.1 | Risiko kehilangan data bila migrasi lupa ditulis; data terbaca di perangkat root |
| R9 | Alias mengandalkan `distinctBy` diam-diam | §3 | Tabrakan ID baru bisa menghilangkan tool tanpa suara (guard + tes ada, tetapi rapuh) |
| R10 | Ukuran APK (FFmpeg ~30 MB AAR; AAB 78 MiB tercatat) | `docs/DECISIONS.md` §6/§25 | Setiap dependency baru memperbesar unduhan; wajib ukur |
| R11 | `heavyBackground` + `requiresModel` dorman | §2.2, §4.2 | Kontrak tool punya jalur yang belum pernah dieksekusi — jangan bangun fitur di atasnya tanpa menguji dulu |
| R12 | Drift dokumentasi vs kode (§13) | §13 | Keputusan fase berikut bisa didasarkan pada angka yang salah |

---

## 12. Konflik potensial untuk fase berikut

1. **Penomoran fase bertabrakan:** katalog internal memakai "Fase P0–P19" (riwayat build
   P0–K8 + Fase 15–17), sedangkan inisiatif ini memakai "Phase 0–18". Keduanya akan muncul di
   dokumen yang sama. **Aturan:** selalu tulis "Fase Pxx" untuk riwayat internal dan
   "Phase N (direktif)" untuk inisiatif ini. Jangan pernah menulis "Fase 5" tanpa kualifikasi.
2. **File katalog ganda:** `02-KATALOG-FITUR.md` adalah sumber kebenaran jumlah tool; dokumen
   inisiatif (`docs/public-api-expansion/`) tidak boleh menjadi sumber kedua. Perubahan jumlah
   tool hanya lewat katalog + registry (Agent 14 menyinkronkan).
3. **`docs/DECISIONS.md` vs dokumen inisiatif:** keputusan arsitektur tetap dicatat di
   `docs/DECISIONS.md` (butir bernomor lanjut); dokumen inisiatif merujuk, bukan menduplikasi.
4. **Bahasa dokumen:** repo memakai Indonesia; direktif memakai Inggris. Dokumen inisiatif
   memakai Indonesia dengan istilah teknis Inggris (mengikuti repo).
5. **Dataset vs runtime:** file `DATA_PUBLIC_API*.json` bukan runtime — tool baru tidak boleh
   membaca JSON katalog di runtime; katalog hanya referensi desain (Agent 1/6).
6. **Inisiatif paralel di repo yang sama:** `Docs/AgentSkills` (audit skills) dan
   `workspace/goals/harimu-ci-fix` (CI-fix, selesai) berbagi repo tetapi bukan bagian inisiatif
   ini. Jangan ubah file mereka; jangan campur commit.

---

## 13. Drift dokumentasi vs kode (terverifikasi 2026-12-01)

| # | Dokumen | Klaim dokumen | Kenyataan di kode | Status |
|---|---|---|---|---|
| D1 | `docs/DECISIONS.md` §5 | "163 tool unik (9/30/28/47/21/28)" | 182 ID unik (16/30/28/47/21/28/12) | **Usang** — dikoreksi §26–28 (168→176→182); §5 belum diperbarui |
| D2 | `docs/DECISIONS.md` §6/§7, `docs/LICENSES.md` | Media3 `1.11.1` | `gradle/libs.versions.toml`: media3 `1.6.1` | **Salah** — angka 1.11.1 tidak ada di katalog versi |
| D3 | `docs/DECISIONS.md` §15 | Tesseract `4.8.0` | Katalog: `tesseract4android` `4.9.0` | **Salah** |
| D4 | `docs/DECISIONS.md` §27, `docs/LICENSES.md` | paging-compose `3.3.2` | Katalog: `3.3.6` | **Salah** |
| D5 | `docs/LICENSES.md` | work-testing `2.10.1` | Katalog `work` `2.10.0` (work-testing memakai ref yang sama) | **Salah** (minor) |
| D6 | `docs/DECISIONS.md` §29 | Cleartext dev "dipisah ke `app/src/debug/...`" agar main bebas error | Main `network_security_config.xml` **masih** mengizinkan cleartext `localhost`/`10.0.2.2`/`127.0.0.1` | **Tidak akurat** — pemisahan tidak terjadi di main |
| D7 | `01-ARSITEKTUR.md` §7 | Gateway punya 7 endpoint | `backend/ai-gateway/src/index.ts` punya **17 route** | **Tidak lengkap** |
| D8 | `docs/DECISIONS.md` §20 | "Pemilik tidak melakukan build lokal" | Dicabut §31 (2026-11-30): verifikasi lokal diizinkan/diharapkan | **Dicabut** — §20 usang |
| D9 | `docs/DECISIONS.md` §25 | Skema Room v4 ter-commit | Kode kini v5; `app/schemas/.../5.json` ada; `MIGRATION_4_5` ada | **Usang** (perkembangan sah, bukan kesalahan) |
| D10 | `02-KATALOG-FITUR.md` | "±156 implementasi unik" | Tidak dapat direproduksi dari 182 ID + 10 AliasTool + 1 aliasOfId | **Tak terverifikasi** — butuh definisi ulang (Agent 5/14) |
| D11 | `docs/DECISIONS.md` §26 | Gateway vitest 42/42 | File test kini berisi 44 `test()` | **Selisih 2** — belum dijelaskan (Agent 13/17) |
| D12 | `docs/DECISIONS.md` §18 | CI membangun `assembleRelease` | Benar — `android-ci.yml` punya langkah itu | ✅ Terverifikasi |
| D13 | `docs/DECISIONS.md` §21 | Skema Room "belum ada" | `app/schemas/.../5.json` sudah ada | **Usang** (perkembangan sah) |

Agent 14 wajib memperbaiki D1–D7 dan D10–D11 di Fase 14; Agent 0 mencatat D8/D9/D13 sebagai
perkembangan yang sah, bukan kesalahan.

---

## 14. File yang tidak boleh diubah bersamaan

Daftar lengkap + aturan koordinasi ada di `00-OWNERSHIP-MATRIX.md`. Ringkasnya, file bersama
berisiko tabrakan tertinggi:

| File | Alasan |
|---|---|
| `app/src/main/java/com/harimu/app/core/toolapi/ToolRegistry.kt` | Satu titik pendaftaran semua tool; setiap tool baru menyentuhnya |
| `app/src/main/java/com/harimu/app/core/toolapi/ToolModels.kt` | Kontrak `Tool`/`ToolGroup`/`InputSpec`/`ToolParam` — perubahan merambat ke semua tool |
| `app/src/main/java/com/harimu/app/core/data/AppDatabase.kt` + `Entities.kt` + `Daos.kt` | Skema Room; perubahan butuh Migration + skema baru |
| `app/build.gradle.kts` + `gradle/libs.versions.toml` | Dependency & konfigurasi build; satu perubahan versi memengaruhi semua |
| `app/src/main/java/com/harimu/app/core/design/Theme.kt` + `Tokens.kt` | Token dipakai semua layar |
| `app/src/main/java/com/harimu/app/feature/toolscreen/ToolScreen.kt` + `ToolViewModel.kt` | Renderer generik semua tool |
| `app/src/main/java/com/harimu/app/core/jobs/JobManager.kt` + `ToolJobWorker.kt` | Antrean + eksekusi semua tool berat |
| `app/src/main/java/com/harimu/app/core/ai/AiClient.kt` | Satu klien gateway untuk 26 tool cloud |
| `app/src/main/java/com/harimu/app/core/nusantara/NusantaraHttp.kt` | Satu klien HTTP untuk 12 tool NUS |
| `backend/ai-gateway/src/index.ts` + `src/providers/index.ts` + `wrangler.toml` | Routing + resolusi provider + konfigurasi Worker |
| `02-KATALOG-FITUR.md`, `docs/DECISIONS.md`, `docs/LICENSES.md` | Dokumen sumber kebenaran (hanya Agent 14 + Agent 0 yang menyentuh) |
| `docs/DATA_PUBLIC_API*.json` | Dataset referensi — **jangan diubah** tanpa keputusan Agent 0 + Agent 1 |

Aturan: file di atas hanya diubah oleh pemilik yang ditunjuk di matriks ownership, atau lewat
proposal tertulis yang disetujui Agent 0. Dua agent tidak boleh membuka PR/ubah pada file yang
sama di fase yang sama tanpa koordinasi eksplisit.

---

## 15. Indeks bukti (file → klaim)

| Klaim | Bukti |
|---|---|
| 182 tool, 7 grup | `grep` literal ID di `feature/tools/*.kt` (2026-12-01): 182 unik; 195 registrasi |
| 13 ID ganda | `grep … \| sort \| uniq -c` → 13 ID ×2 |
| Tanpa stub | `CatalogMediaStubs.kt:10-14` (`emptyList()` ×3) |
| Kontrak Tool | `core/toolapi/ToolModels.kt:224-252` |
| Registry | `core/toolapi/ToolRegistry.kt:19-66` |
| Routing worker | `feature/toolscreen/ToolViewModel.kt:585-589` |
| Antrean maks 2 | `core/jobs/JobQueuePolicy.kt` (`maxParallel = 2`) |
| Room v5, 6 entitas | `core/data/AppDatabase.kt:13-62`, `Entities.kt`, `app/schemas/.../5.json` |
| DataStore 15 kunci | `core/data/SettingsRepository.kt:24-38` |
| NusantaraHttp tanpa retry/cache | `core/nusantara/NusantaraHttp.kt:53-99` |
| AiClient retry/batas | `core/ai/AiClient.kt:158-164, 250-290, 730-736` |
| Gateway 17 route | `backend/ai-gateway/src/index.ts` (grep `"/v1/` → 17 cabang) |
| Gateway limit | `backend/ai-gateway/wrangler.toml` `[vars]` |
| Dataset 3.542/2.100/102 | `python3 json.load` atas `docs/DATA_PUBLIC_API*.json` (2026-12-01) |
| Sapuan 102 entri | `docs/PUBLIC_API_STATUS.md` (2026-11-26) |
| CI 3 job + unit workflow | `.github/workflows/android-ci.yml`, `android-unit-tests.yml` |
| Keystore hanya lokal | `curl raw.githubusercontent.com/.../android-ci.yml` → 0 kecocokan "Generate debug keystore" (2026-12-01) |
| Test 369+22 | `@Test` grep: 391 total; CI run 46353619787 (369/369), instrumented 22/22 |
| Drift versi | `gradle/libs.versions.toml` vs `docs/DECISIONS.md` §6/§15/§27, `docs/LICENSES.md` |

---

## 16. Apa yang TIDAK dilakukan Fase 0

- Tidak ada implementasi fitur, tidak ada perubahan arsitektur, tidak ada modul baru.
- Tidak ada verifikasi ulang endpoint API (itu Fase 2, Agent 2 — status di §4.1 berasal dari
  sapuan 2026-11-26 dan dapat berubah).
- Tidak ada pengujian build/test di fase ini (tidak ada Gradle yang dijalankan; status test
  dikutip dari run CI/Harness terakhir yang tercatat).
- Tidak ada push ke GitHub.
