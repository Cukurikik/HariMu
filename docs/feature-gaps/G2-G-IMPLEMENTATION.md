# G2-G — Metadata Musik (S-9 / A-10): AUD-29 "Cari Metadata Musik"

**Status: IMPLEMENTASI SELESAI DI DISK — BELUM DI-PUSH (parent verifikasi + push).**
**Tanggal: 2026-12-06. Head terakhir yang diverifikasi: `9a407db3` (G2-F HIJAU).**

## 1. Ringkasan

| Metrik | Sebelum (G2-F) | Sesudah (G2-G) | Delta |
|---|---|---|---|
| Registry (total tool) | 199 | **200** | +1 |
| Grup AUDIO | 28 | **29** | +1 (AUD-29) |
| Implementasi unik | 188 | **189** | +1 |
| @Test (dihitung dari disk) | 858 | **875** | +17 |
| Strings ID / EN (unique `name=`) | 1478 / 1478 | **1478 / 1478** | 0 |
| Test gateway (vitest) | 57 | **63** | +6 |
| Dependensi baru | — | **0** | — |

Tool baru **AUD-29 "Cari Metadata Musik"** (grup AUDIO, engine "CL"): cari lagu di
katalog iTunes, lalu isi tag ID3 berkas audio secara otomatis (judul, artis,
album, tahun, genre — sampul lama dipertahankan). Rantai provider
gateway → langsung, consent S-6 seperti CORE-13/14/29, tanpa kunci di APK.

## 2. Scope laporan vs brief — perbedaan yang dicatat

Laporan kesenjangan §S-9 (`report.md:147-150`) menulis alur
"audio → **sidik jari**/metadata → isi tag ID3 otomatis" dengan MusicBrainz
(+ iTunes opsional) sebagai sumber. Implementasi ini **mempersempit scope**:
**tanpa sidik jari audio** — hanya pencarian teks (artis/judul/album) atau
tag ID3 yang sudah ada di berkas. Alasannya adalah hasil gate lisensi §3:
MusicBrainz (satu-satunya sumber dalam laporan yang punya jalur sidik jari
lewat AcoustID) DITOLAK untuk pemakaian komersial, dan iTunes Search API
tidak punya endpoint sidik jari. Penyempitan ini dicatat di `DECISIONS.md`
butir 58, bukan diputuskan diam-diam. Bila owner suatu hari menginginkan
sidik jari, jalurnya adalah provider sidik jari lain yang lolos lisensi
komersial (mis. AcoustID langsung — belum diverifikasi) atau lisensi
komersial MusicBrainz — keduanya di luar item ini.

## 3. GATE LISENSI — diputuskan dari sumber resmi SEBELUM menulis kode

### 3.1 MusicBrainz Web Service: DITOLAK

- Dokumen resmi MusicBrainz API (`musicbrainz.org/doc/MusicBrainz_API`,
  dibaca verbatim via `browser.open` 2026-12-06):
  > "Non-commercial use of this web service is free; please see our
  > commercial plans or contact us if you would like to use this service
  > commercially."
- Halaman Products resmi: "all of our services are free for non-commercial
  use."
- Halaman Data License resmi: data inti CC0 (domain publik), data suplementer
  CC BY-NC-SA 3.0 (non-komersial saja), Live Data Feed CC BY-NC-SA 3.0,
  server GPLv2.
- K1 sudah diputuskan owner (2026-12-01 11:24 WIB): **HariMu komersial**.
  Jadi Web Service MusicBrainz tidak boleh dipakai. Nuansa CC0 TIDAK
  menyelamatkan jalur WS (WS menyajikan campuran data inti + suplementer,
  dan layanannya sendiri gratis hanya untuk non-komersial). Mirror self-host
  dari dump CC0 di luar usaha "sedang" item ini.
- Konfirmasi catatan Fase 4 dan F3-A-10 (yang sudah mencatat batasan yang sama).
- Throttle `musicbrainz.org` yang sudah ada di `NetworkPolicy.kt:174`
  (disiapkan Fase 2) **tetap tidak dipakai** — tidak ada pemakai baru.

### 3.2 iTunes Search API: LOLOS dengan syarat

- Halaman resmi Apple Performance Partners
  (`performance-partners.apple.com/search-api`, dibaca verbatim 2026-12-06):
  gratis, tanpa kunci, tanpa pendaftaran, ~20 panggilan/menit (saran pakai
  Enterprise Partner Feed bila lebih berat); tujuan yang dinyatakan secara
  eksplisit mencakup "call an ID-based lookup request to create mappings
  between your content library and the digital catalog" — persis alur S-9.
- Batasan HANYA pada konten promosi (`previewUrl`, `artworkUrl`): hanya
  untuk mempromosikan konten toko, berdekatan dengan badge
  "Download on iTunes/App Store", atribusi "provided courtesy of iTunes",
  preview hanya streaming (tidak diunduh/disimpan/cache/disinkronkan dengan
  video), bukan untuk nilai hiburan mandiri.
- **Tool memakai metadata TEKS saja** (trackName, artistName, collectionName,
  primaryGenreName, releaseDate, trackNumber/trackCount, discNumber/discCount,
  trackTimeMillis) — **TANPA menyematkan artwork ke tag ID3, TANPA
  memutar/mengunduh preview.** Parser (`DirectItunesJson`) dan normalisasi
  gateway sengaja TIDAK membaca `artworkUrl*`/`previewUrl`; test
  `directParserIgnoresArtworkAndPreviewFields` membuktikan field itu
  diabaikan.

### 3.3 Verifikasi live iTunes (2026-12-06)

Egress langsung VM mati saat verifikasi (curl ke `itunes.apple.com`,
`api.languagetool.org`, dan `musicbrainz.org` semuanya timeout 20–30 dtk,
0 byte — BUKAN spesifik iTunes; bahkan LanguageTool yang berhasil di G2-F
ikut mati; via MITM proxy `127.0.0.1:18080`: connection reset). Verifikasi
dilakukan via fetch peramban pada URL pencarian langsung:

- `GET https://itunes.apple.com/search?term=coldplay+yellow&media=music&entity=song&limit=3`
  → **200, `resultCount: 3`**, data nyata:
  1. Coldplay "Yellow", album "Parachutes", genre "Alternative",
     releaseDate 2000-06-26, track 5/10, disc 1/1, 269.208 ms, notExplicit.
  2. "Yellow (Live)", album "Live 2012", 2012-11-19.
  3. "Yellow", album "Yellow - Single", track 1/3.
- Field yang dikonfirmasi ada: trackName, artistName, collectionName,
  primaryGenreName, releaseDate, trackNumber, trackCount, discNumber,
  discCount, trackTimeMillis, artworkUrl30/60/100, previewUrl, harga,
  country, currency, isStreamable, artistId/collectionId/trackId, viewUrls.
- **Kejujuran fixture:** fixture di `MusicSearchJsonTest` direkonstruksi dari
  field live yang terverifikasi di atas (bukan tempelan byte-per-byte respons
  mentah — teks mentah respons tidak tersimpan di handoff); hanya field yang
  nilainya terverifikasi yang ditulis; harga/artwork/preview/artistId TIDAK
  ditulis di fixture live (diuji terpisah dengan JSON sintetis). ID trek/
  koleksi trek 1 (1122782283 / 1122782080) sesuai yang tercatat di brief G2-G.

## 4. Sudah ada vs benar-benar baru (bukti kode)

Grep `music|MusicBrainz|iTunes|metadata` di `app/src/main` + katalog
(sebelum implementasi):

- **SUDAH ADA — AUD-18 Audio Metadata Editor (ID3):**
  `feature/tools/AudioForgeBatch1ExtraTools.kt:449-451`,
  `core/media/Id3TagHelper.kt` (`readTags`/`writeId3v23Mp3` ID3v2.3 +
  `buildFfmpegMetadataArgs`, preview `AudioForgeVisualPreviews.kt:123,466`).
  AUD-18 mengedit tag yang diketik pengguna — tetapi **tidak bisa *mencari*
  metadata**. Itulah celah S-9.
- **TIDAK ADA:** MusicBrainz / iTunes / AcoustID di `app/src/main` (grep
  0 hasil); tidak ada tool, API, atau UI pencarian metadata musik; katalog
  tanpa A-10/AUD-29.
- **BENAR-BENAR BARU (G2-G):** tool AUD-29, `AiClient.musicSearch()`,
  `core/ai/MusicSearchApi.kt`, rute gateway `POST /v1/music-search`,
  `MusicMatchScorer`, throttle `itunes.apple.com`, override AUD-29.
- **Dipakai ulang (bukan ditulis baru):** jalur tulis tag AUD-18
  (`writeId3v23Mp3` untuk mp3, `buildFfmpegMetadataArgs` + FFmpeg copy untuk
  format lain), `MediaJob`, `MediaUriUtils`, `AudioToolMath.validateAudioInputs`
  + `FORMAT_SPECS`, `ProviderChain`, `ensureConsent`/`aiOrFail`.

## 5. Yang dikerjakan

### 5.1 Gateway (`backend/ai-gateway/`)

- **BARU `src/providers/music.ts` (232 baris):** `searchMusic(env, term,
  country, limit)` — GET `{base}/search?term=…&media=music&entity=song&
  limit=…&country=…` + header UA; normalisasi ke `MusicTrack[]` (hanya
  metadata teks); maks 10 hasil; mock deterministik (term mengandung
  "yellow" → 1 track mock Coldplay/Yellow/Parachutes, cerminan fixture live);
  `ITUNES_BASE_URL` env override (pola `GRAMMAR_BASE_URL`); 429 upstream
  diteruskan sebagai `rate_limited` retryable. Header berkas mencatat
  putusan lisensi + bukti live selengkapnya.
- `src/index.ts`: rute `POST /v1/music-search` — validasi SEBELUM kuota
  (term 1..200 karakter, country dari daftar 8 toko, limit 1..10; 400 tidak
  memotong kuota, pola G2-F).
- `src/config.ts`: `ITUNES_BASE_URL?` (di samping `GRAMMAR_BASE_URL`).
- `src/limits.ts`: `QUOTA_COST.music = 1` (pola `grammar: 1`).
- `test/gateway.test.ts`: describe "music search" (+6 test): mock track +
  kuota 1, tanpa hasil, term kosong 400, term >200 karakter 400 + kuota 0,
  negara tak didukung 400, tanpa token 401.

### 5.2 Android

- `core/ai/AiClient.kt`: data class `AiMusicTrack` / `AiMusicSearchResult` +
  `musicSearch(term, country, limit)` — pola persis `grammarCheck()`
  (`authed` + `readJsonObject`, body dibangun dengan `jsonString()`).
- **BARU `core/ai/MusicSearchApi.kt` (213 baris):** interface
  `MusicSearchApi`; `GatewayMusicSearchApi(client)`; `HttpDirectItunesApi`
  (`PROVIDER_ID="itunes-direct"`, GET via `HarimuHttp.getText` +
  `DirectItunesJson.parse` pola `DirectLanguageToolJson`); konstanta
  `MUSIC_DEFAULT_COUNTRY="US"`, `MUSIC_SUPPORTED_COUNTRIES`
  (US/ID/GB/JP/DE/FR/AU/CA), `MUSIC_MAX_RESULTS=5`, `MUSIC_MIN_SCORE=0.60`;
  `MusicMatchScorer` murni JVM (normalisasi lowercase + buang diakritik +
  buang isi kurung + buang "feat./ft."; bobot 0,55 judul + 0,35 artis +
  0,10 kedekatan durasi; netral 0,5 bila artis/durasi tak diketahui; ambang
  0,60 + irisan token judul wajib).
- `core/network/NetworkPolicy.kt`: `"itunes.apple.com" to
  HostThrottleRule(maxPerMinute = 20)` (pola `api.languagetool.org`).
- `core/network/ProviderFunctions.kt`: `OverrideFunction` AUD-29
  ("Cari Metadata Musik", alternatif `gateway-music` / `itunes-direct`).
- `feature/tools/AiCloudTools.kt`: `musicSearchTool()` + masuk daftar
  `utilityApiTools()` (registry otomatis mencakupnya — `ToolRegistry.kt`
  menggabungkan `utilityApiTools()`; pola `grammarTool()`). Alur: validasi
  audio (pola AUD-18 — `validation.valid` diperiksa, `Failed` bila tidak
  valid); baca tag lama; param artis/judul/album bila kosong pakai tag lama;
  bila artis+judul kosong → gagal jelas sebelum jaringan; durasi via
  `MediaMetadataRetriever` best-effort (null bila gagal); rantai
  `ProviderChain` gateway → langsung (`allowNotConfiguredFallback=true`,
  override AUD-29, `ensureConsent` di langkah gateway); skor kecocokan;
  tanpa match → gagal jelas; tulis tag (mp3 langsung, format lain FFmpeg);
  sampul lama dipertahankan; berkas asli TIDAK PERNAH diubah; output: audio
  ber-tag + txt ringkasan (match, skor, sumber, catatan lisensi bahwa
  artwork/preview TIDAK dipakai). `requiresUploadConsent` default true +
  `consentDestination` null (preseden CORE-13/14/29; gate U-01 menampilkan
  host gateway + label fallback dari `OVERRIDE_FUNCTIONS`).
- `core/design/ComponentPreviews.kt:117`: "199 tools" → "200 tools".

**Koreksi saat implementasi (dicatat, bukan disembunyikan):** draf pertama
tool memanggil `AudioToolMath.validateAudioInputs(...)` sebagai statement
tanpa memeriksa hasilnya — padahal fungsi itu MENGEMBALIKAN
`AudioValidationResult`, bukan throw (AUD-18 memeriksanya). Diperbaiki
sebelum validasi: `if (!validation.valid) { emit(Failed(...));
return@flow }`. Draf pertama `AiClient.musicSearch()` juga sempat memakai
fungsi `call(...)` yang tidak ada — diperbaiki meniru persis `grammarCheck()`
(`authed` + `readJsonObject`).

### 5.3 Count-lock (199→200, AUDIO 28→29)

`ToolRegistryTest.kt` (nama test + total + AUDIO + `expectedIds.size`),
`VideoForgeBatch2AndEditorTest.kt:140` (total; CORE=29 sudah benar dari
fix #2 G2-F, tidak diubah), `NusantaraPhase2Test.kt:271`,
`AudioForgeBatch1Test.kt:90-91`, `AudioForgeBatch2Test.kt:90-91`,
`MediaEngineTest.kt:416`, `VideoForgeBatch1Test.kt:193`,
`HomeCatalogDiscoveryTest.kt:64,68,301,305`,
`VideoToolbarAndTimelineTest.kt:100` (komentar). Tidak ada file berisi
'858' — hitungan @Test diverifikasi dari disk (875, §6).

### 5.4 Dokumen

- `02-KATALOG-FITUR.md`: baris AUD-29 setelah AUD-28 + total 199→200
  (188→189 unik).
- `SKILL.md`: frontmatter 199→200 tool, §1 (199 entri)→(200 entri),
  Audio (28 tool)→(29 tool).
- `docs/DESIGN-SYSTEM.md`: 6 situs "199"→"200" (:13,:21,:156,:170,:345,:354).
- `docs/DECISIONS.md`: butir **58**.
- `docs/LICENSES.md`: 2 baris baru di tabel "Sumber Data Pihak Ketiga
  (Fase 15)" — iTunes Search API (dipakai AUD-29) + MusicBrainz Web Service
  (DITOLAK, alasan lengkap).

## 6. Validasi

| Pemeriksaan | Hasil |
|---|---|
| vitest gateway (`npm test`) | **63/63 PASS** (57→63; `gateway.test.ts` 57 test, `quota-order.test.ts` 6 test) |
| `npx tsc --noEmit` gateway | **exit 0** |
| ktlint (18 berkas diubah, `--relative`, `$?` langsung) | **exit 0** (13 error awal di kode baru — signature/indent/condition-wrapping — diperbaiki semua, lalu 0) |
| `scripts/check-secrets.sh` | **OK** (tidak ada pola secret / bypass / host terlarang / cleartext) |
| Strings parity (unique `name=`) | **1478 / 1478, diff 0** |
| @Test (dihitung dari disk) | **875** = 858 + 17 baru (12 `MusicSearchJsonTest` + 5 `MusicToolTest`); 1 test consent dimodifikasi, bukan test baru |
| Bukti kotlinc (scorer, kontrol negatif) | **positif: kompilasi exit 0, run exit 0, 6/6 checks PASS** (scorer diekstrak verbatim dari sumber asli — diverifikasi `scorer verbatim in proof: True`); **negatif: bobot judul 0,55→0,00 → kompilasi exit 0, run exit 1 `IllegalStateException: exact != 1.0`** — harness membedakan kode benar vs rusak. Launcher: `kotlin-compiler-embeddable-2.2.21.jar` + stdlib + reflect + script-runtime + annotations + `kotlinx-coroutines-core-jvm-1.10.2.jar` (tanpa coroutines, kompiler gagal `NoClassDefFoundError: kotlinx/coroutines/CoroutineScope`). Bukti di `/tmp/g2g-kotlinc/` (ephemeral — parent boleh minta regenerasi). |

### Test baru (17)

- `MusicSearchJsonTest` (12, Robolectric): parser dari fixture live §3.3
  (3 trek, semua field trek 1; trek 2/3 nama+album+tahun); field promosi
  diabaikan; hasil kosong; field hilang; JSON invalid →
  `HarimuHttpException(INVALID_RESPONSE, "iTunes")`; scorer exact 1,0;
  akhiran "(Live)" + kapital diabaikan (≥0,9); lagu berbeda ditolak;
  studio menang atas live bila durasi cocok; judul wajib; netral
  tanpa artis/durasi = 0,775; normalisasi diakritik + feat.
- `MusicToolTest` (5, Robolectric, pola `GrammarToolTest` + shadow audio
  pola `AudioForgeBatch1Test`): tag mp3 via gateway (output audio dibaca
  ulang — title/artist/album/year/genre benar — + txt ringkasan);
  fallback langsung saat gateway 429; gagal bila tanpa kecocokan; gagal
  bila artis+judul kosong; pencarian dari tag ID3 lama bila param kosong.
  Berkas masukan: dummy mp3 1 KB + `registerShadowAudio` (durasi 269.208 ms)
  — cukup untuk jalur tulis ID3v2.3 yang tidak mem-parsing frame audio.
- `SecurityConsentPolicyTest`: daftar gateway diperluas CORE-13/14/29 →
  CORE-13/14/29/**AUD-29** (test yang sama, dimodifikasi — bukan +1 test).

## 7. Batas & risiko — jujur

1. **Tanpa sidik jari audio** (§2): hanya pencarian teks. Berkas tanpa tag
   dan tanpa param yang bisa ditebak pengguna tidak bisa dicari.
2. **Hanya katalog Apple** — lagu di luar katalog iTunes tidak ditemukan;
   toko default US (katalog AS paling lengkap); toko ID tersedia tapi
   katalognya lebih kecil.
3. **Rate limit Apple ~20/menit** (dokumentasi resmi); per-IP vs global
   TIDAK dapat diverifikasi dari satu VM. Lewat gateway kuota dipakai
   bersama dan 429 diteruskan apa adanya (retryable); adapter langsung
   memakai kuota per-perangkat + throttle klien 20/menit.
4. **Jalur tulis non-mp3 (FFmpeg copy + metadata) tidak dieksekusi di test**
   — mekanismenya sama persis dengan AUD-18 (yang punya cakupan sendiri);
   test tool-level hanya mengeksekusi jalur mp3 (ID3v2.3). CI tidak
   membuktikan jalur FFmpeg AUD-29 secara langsung.
5. **Tanpa runtime verification di device/emulator** (pola semua fase G2).
6. **Fixture parser direkonstruksi dari field terverifikasi** (§3.3) —
   bukan tempelan byte-per-byte respons mentah.
7. **Bukti kotlinc hanya mencakup scorer** (logika perilaku murni JVM);
   parser dicakup `MusicSearchJsonTest` (12 test) yang dijalankan CI,
   bukan kotlinc — parser butuh `HarimuHttp.decode` + kotlinx.serialization
   sehingga kompilasi standalone-nya tidak sebanding.
8. Bila pemakaian nyata melampaui tier gratis Apple, opsinya Enterprise
   Partner Feed (berbayar) atau tetap fallback langsung — keputusan itu
   belum diputuskan.

## 8. Berkas diubah

Baru (4):

- `backend/ai-gateway/src/providers/music.ts` (232 baris)
- `app/src/main/java/com/harimu/app/core/ai/MusicSearchApi.kt` (213 baris)
- `app/src/test/java/com/harimu/app/MusicSearchJsonTest.kt` (218 baris)
- `app/src/test/java/com/harimu/app/MusicToolTest.kt` (272 baris)

Diubah (24):

- `backend/ai-gateway/src/index.ts` (import + rute `POST /v1/music-search`)
- `backend/ai-gateway/src/config.ts` (`ITUNES_BASE_URL?`)
- `backend/ai-gateway/src/limits.ts` (`QUOTA_COST.music = 1`)
- `backend/ai-gateway/test/gateway.test.ts` (describe "music search", +6 test)
- `app/src/main/java/com/harimu/app/core/ai/AiClient.kt` (`AiMusicTrack` /
  `AiMusicSearchResult` + `musicSearch()`)
- `app/src/main/java/com/harimu/app/core/network/NetworkPolicy.kt`
  (throttle `itunes.apple.com`)
- `app/src/main/java/com/harimu/app/core/network/ProviderFunctions.kt`
  (override AUD-29)
- `app/src/main/java/com/harimu/app/feature/tools/AiCloudTools.kt`
  (`musicSearchTool()` + `utilityApiTools()` + `audioDurationMs()` + import)
- `app/src/main/java/com/harimu/app/core/design/ComponentPreviews.kt`
  ("200 tools")
- 9 berkas count-lock: `ToolRegistryTest.kt`,
  `VideoForgeBatch2AndEditorTest.kt`, `NusantaraPhase2Test.kt`,
  `AudioForgeBatch1Test.kt`, `AudioForgeBatch2Test.kt`, `MediaEngineTest.kt`,
  `VideoForgeBatch1Test.kt`, `HomeCatalogDiscoveryTest.kt`,
  `VideoToolbarAndTimelineTest.kt`
- `app/src/test/java/com/harimu/app/SecurityConsentPolicyTest.kt`
  (consent AUD-29)
- `02-KATALOG-FITUR.md`, `SKILL.md`, `docs/DESIGN-SYSTEM.md`,
  `docs/DECISIONS.md` (butir 58), `docs/LICENSES.md`

## 9. Fix #1 — API ProviderChain karangan (CI G2-G MERAH, TOTAL=0)

CI `a72b4152` MERAH: unit-tests run 47564097655 + android-ci run 47564097730,
`TOTAL=0 FAILURES=0` — kompilasi main gagal, 0 test jalan. Gateway job
SUCCESS, check-secrets OK. Tepat **27 error `e: file://`**, semuanya di
`AiCloudTools.kt` (~1371–1475).

### 9.1 Akar masalah

Agen G2-G **mengarang API ProviderChain yang tidak ada**:

```kotlin
val chain = ProviderChain<AiMusicSearchResult>(
    functionId = "AUD-29",
    settings = ctx.settings,
    steps = listOf(
        FallbackStep(providerId = "gateway-music", label = "AI Gateway",
            timeoutMs = 30_000,
            run = { GatewayMusicSearchApi(client).search(...) }),
        FallbackStep(providerId = "itunes-direct", label = "iTunes langsung",
            timeoutMs = 30_000,
            run = { HttpDirectItunesApi().search(...) },
            onHttpError = { e -> ... })
    )
)
val outcome = chain.run(ctx, allowNotConfiguredFallback = true)
val searchResult = outcome.result
```

API nyata (`core/network/ProviderChain.kt`, dibaca langsung + pemakaian
`grammarTool()` G2-F `AiCloudTools.kt:1101-1160` yang lolos CI):

- `ProviderChain` adalah **`object`**, bukan class — tidak bisa
  dikonstruksi (`ProviderChain<T>(...)` → `Unresolved reference
  'ProviderChain'` di :1371:21, error pertama log CI).
- `FallbackStep<T>(providerId, displayName, fetch: suspend () -> T)` —
  TIDAK ada parameter `label`/`timeoutMs`/`run`/`onHttpError`; `fetch`
  adalah trailing lambda.
- `ProviderChain.run(functionId, steps, health = null,
  allowNotConfiguredFallback = false): Result<ChainOutcome<T>>` —
  fungsi `object`, bukan method instance; TIDAK ada parameter `settings`
  atau `ctx`.
- `ChainOutcome<T>(value, providerId, attemptedProviderIds,
  fromFallback)` — field-nya **`value`**, bukan `result`.
- `ProviderChain.applyOverride(steps, overrideProviderId)` untuk
  override F-11/C-12; `ProviderChain.kindOf(failure)` untuk klasifikasi.

Import `ProviderChain`/`FallbackStep` memang sudah ada di berkas (:53/:55)
— yang salah murni pemanggilannya, bukan import yang hilang.

### 9.2 Perbaikan (1 berkas produksi, tanpa perubahan logika lain)

`AiCloudTools.kt` — tulis ulang HANYA pemanggilan rantai di
`musicSearchTool()` agar meniru persis `grammarTool()` (G2-F):

```kotlin
val outcome = ProviderChain.run(
    functionId = "AUD-29",
    steps = ProviderChain.applyOverride(
        listOf(
            FallbackStep("gateway-music", "AI Gateway") {
                GatewayMusicSearchApi(client).search(term, country, MUSIC_MAX_RESULTS)
            },
            FallbackStep(HttpDirectItunesApi.PROVIDER_ID, "iTunes langsung") {
                HttpDirectItunesApi().search(term, country, MUSIC_MAX_RESULTS)
            }
        ),
        ctx.settings?.providerOverride("AUD-29").orEmpty()
    ),
    health = ctx.providerHealth,
    allowNotConfiguredFallback = true
).getOrElse { failure ->
    if (ProviderChain.kindOf(failure) == ApiErrorKind.NO_NETWORK) throw failure
    val kind = ProviderChain.kindOf(failure)
    throw IllegalStateException(when {
        kind == ApiErrorKind.RATE_LIMITED -> /* pesan batas iTunes (ID/EN) */
        else -> /* pesan gateway + iTunes tak terjangkau (ID/EN) */
    })
}
val searchResult = outcome.value
```

- `getOrElse` mengikuti `grammarTool()` (bukan `getOrThrow()` ala
  CORE-13/14): NO_NETWORK dilempar apa adanya (pesan offline yang bicara),
  sisanya pesan ramah ID/EN.
- `onHttpError` karangan DIBUANG tanpa pengganti: `RATE_LIMITED` sudah
  `isFallbackable()` (`ApiError.kt:119`) — batas gateway jatuh ke langsung
  dengan sendirinya; pada langkah langsung (terakhir) kind hanya menentukan
  nilai kegagalan akhir.
- Hapus 1 import yang jadi tak terpakai: `AiMusicSearchResult` (hanya
  dipakai konstruktor karangan) — ktlint `no-unused-imports`.
- TIDAK diubah: scorer, `GatewayMusicSearchApi`, `HttpDirectItunesApi`,
  consent (tetap upfront), output, `sourceLabel` (`outcome.providerId`
  tetap `"gateway-music"` / `"itunes-direct"`).

### 9.3 Validasi

- **ktlint: 0** pada `AiCloudTools.kt` (`--relative`, `$?` langsung).
- **check-secrets: OK.**
- **Bukti kotlinc atas `AiCloudTools.kt` itu sendiri** (persisten di
  `~/workspace/harimu-local-logs/kotlinc-proof-g2g-fix1/` — `compile.sh`,
  `compile-old.log`, `compile-new.log`, `old/`/`new/`, `real/` =
  `ToolModels.kt` + `ProviderChain.kt` ASLI + `GrammarCheckApi.kt` ASLI,
  `stubs/` = permukaan verbatim `MusicTypes.kt`/`MediaTypes.kt` +
  `AiTypes.kt`/`NetworkTypes.kt`/`FileTypes.kt`/`DataTypes.kt`/
  `ImageIOStub.kt`/`RStub.kt`, `libs/` = `classes.jar` asli AAR):
  - Compiler `kotlin-compiler-embeddable-2.2.10` + plugin Compose 2.2.10.
  - **Kontrol negatif (varian `old`, rekonstruksi persis pra-fix,
    `val chain` di :1371): exit 1, TEPAT 27 error** — 26 di antaranya
    byte-identik dengan log CI (baris, kolom, pesan); 1 baris berbeda
    hanya pada nama member yang dipulihkan error-recovery di posisi yang
    sama (:1393:36 — CI: `Unresolved reference 'result'`, bukti CLI:
    `unresolved reference 'value'`; posisi + penyebab sama, beda
    rendering frontend CLI vs Gradle).
  - **Varian `new`: exit 0, 0 error**; `javap` memastikan kelas
    `musicSearchTool$1$run$2` memanggil `ProviderChain.INSTANCE` +
    `applyOverride` + `run` + `kindOf` (×2) dan konstruktor
    `FallbackStep(String, String, Function1)` (×2) — rantai nyata,
    bukan karangan.
  - Warning varian baru: 4 — 3 warning launcher kotlinc-home (artefak
    harness, bukan kode) + 1 deprecation yang sudah ada sebelumnya
    (`Icons.Filled.MenuBook` :894, `dictionaryTool()` CORE-14 Fase 7B —
    bukan dari fix ini, tidak disentuh).

### 9.4 Angka (tetap — fix ini tidak menambah apa pun)

| Registry | AUDIO | Unik | @Test | Strings ID / EN | Dep baru |
|---|---|---|---|---|---|
| 200 | 29 | 189 | **875** | **1478 / 1478** | tidak ada |

**JANGAN push** — parent verifikasi (compare vs `a72b4152`, baca kode yang
diubah, hitungan, ktlint + check-secrets sendiri) lalu push + monitor CI
(SHA PENUH, target TOTAL=**875**). **JANGAN edit `~/MEMORY.md`.**
Fase lain / Gelombang 3 tidak disentuh.

## 10. Fix #2 — Count-lock AUDIO stale 28→29 (CI fix #1 MERAH, TOTAL=875 FAILURES=2)

CI fix #1 (`3e2feb1f`, unit-tests run 47568711427, android-ci run 47568711421)
MERAH: `TOTAL=875 FAILURES=2 ERRORS=0 SKIPPED=0`, 0 error kompilasi —
fix #1 sudah memperbaiki ke-27 error. Gateway SUCCESS (vitest 63/63),
instrumented SUCCESS, check-secrets OK. Log:
`~/workspace/harimu-local-logs/g2g-fix1-unit-Android-unit-tests-JVM-log.txt`
(baris TOTAL 712, gagal 714 + 721).

### 10.1 Kegagalan 1 — count-lock stale (deterministik, BUKAN bug produksi)

`AudioForgeAndStudioTest#audioForgeHasAll28ToolsCategorizedCleanly`
(`AudioForgeAndStudioTest.kt:62`):

```
java.lang.AssertionError: expected:<28> but was:<29>
```

Akar: AUD-29 (G2-G) menambah AUDIO 28→29, tetapi test ini **terlewat**
dari daftar count-lock §5.3 G2-G (tidak ada di 9 berkas itu) — ekspektasinya
masih 28. Bukti dari disk:

- `grep -rhoE '"AUD-[0-9]{2}"' app/src/main` → **29 ID unik
  AUD-01..AUD-29** (AUD-29 terdaftar `AiCloudTools.kt:1269`,
  `override val id = "AUD-29"`).
- Registry di disk benar 29 AUD-* tools; produksi tidak salah.

Perbaikan (1 berkas test saja, **tanpa sentuh produksi**) — kelas koreksi
yang SAMA seperti fix #2 G2-F (ekspektasi test yang salah secara faktual
dengan bukti kode, BUKAN pelemahan test):

| Baris | Sebelum | Sesudah |
|---|---|---|
| :60 (nama test) | `audioForgeHasAll28ToolsCategorizedCleanly` | `audioForgeHasAll29ToolsCategorizedCleanly` |
| :62 | `assertEquals(28, audioTools.size)` | `assertEquals(29, audioTools.size)` |
| :64 | `(1..28).map { "AUD-…" }` | `(1..29).map { "AUD-…" }` |
| :70 | `assertEquals(28, byCategory.values.sumOf { it.size })` | `assertEquals(29, …)` |

Satu-satunya "28" yang tersisa di berkas itu adalah `:354`
`toolId = "AUD-28"` — ID tool yang sah, bukan hitungan, dibiarkan.
Nama lama `audioForgeHasAll28…` sudah 0 hit di `app/src/test`.
Ekspektasi lain tidak diubah.

### 10.2 Kegagalan 2 — kemungkinan flake, SENGAJA TIDAK DISENTUH

`DuplicateFinderViewModelTest#clearTempCacheNow_freesTempBytes`
(`DuplicateFinderViewModelTest.kt:160`):

```
java.lang.AssertionError: expected:<2048> but was:<0>
```

Test menulis 2.048 byte ke `File(storage.tempDir, "sementara.bin")` lalu
`clearTempCacheNow()` harus membebaskan 2.048 — hasilnya 0, seolah berkas
sudah tidak ada saat dibersihkan. **Tidak disentuh** (test maupun produksi
terkait), karena:

- 0 hit `DuplicateFinder`/`FileStorageManager` di manifest push G2-G
  maupun fix #1 — tidak ada kode G2-G/fix #1 yang menyentuh jalur ini.
- Test ini **lolos** di TOTAL=858 (G2-F) dan 844 (G2-E).
- `tempDir` = `File(context.cacheDir, "temp")` dibagikan semua kelas test
  dalam satu JVM dan dibersihkan setUp/tearDown — vektornya interferensi
  antar-test, bukan regresi G2-G.
- **CI fix #2 adalah re-run penentunya:** bila lolos → flake terbukti;
  bila gagal lagi dengan `was:<0>` → selidiki sebagai bug nyata di fix #3.

### 10.3 Validasi fix #2

- **ktlint: 0** pada `AudioForgeAndStudioTest.kt` (`--relative`,
  `$?` langsung).
- **check-secrets: OK.**
- **@Test 875, strings 1478 / 1478** (dihitung ulang dari disk —
  tidak berubah, fix ini hanya mengoreksi ekspektasi).
- **Bukti kotlinc/ekstraktor mekanis** (persisten di
  `~/workspace/harimu-local-logs/kotlinc-proof-g2g-fix2/` —
  `Extractor.kt`, `compile.sh`, `compile-new.log`, `run-new.log`,
  `run-old.log`, `old/` = varian test 28, `shadow-old/` = repo bayangan
  dengan test lama + `app/src/main` asli; compiler
  kotlin-compiler-embeddable 2.2.10 dari Gradle cache, sama seperti bukti
  fix #1 — catatan: `kotlin-compiler-embeddable-2.2.21.jar` di
  `gradle-9.3.1/lib/` gagal codegen pada program ini, jadi dipakai
  2.2.10; launcher tetap butuh coroutines di `java -cp`):
  - **Positif (test baru): kompilasi exit 0, run exit 0** —
    `AUD-* unik di app/src/main: 29 -> [AUD-01..AUD-29]`,
    `Ekspektasi test: range=1..29 size=29 sum=29 namaFun=29`,
    `PASS: semua ekspektasi test == 29 AUD-* terdaftar`.
    Ekstraktor tidak meng-hardcode 29 — angka datang dari berkas yang
    dibaca (range + assertEquals dari test, enumerasi ID dari main).
  - **Kontrol negatif (varian lama 28): run exit 1** —
    `java.lang.AssertionError: audioTools.size: expected:<28> but was:<29>`
    — **byte-identik dengan pesan CI fix #1**. Harness membedakan
    ekspektasi benar vs stale.

### 10.4 Angka (tetap — fix ini tidak menambah apa pun)

| Registry | AUDIO | Unik | @Test | Strings ID / EN | Dep baru |
|---|---|---|---|---|---|
| 200 | 29 | 189 | **875** | **1478 / 1478** | tidak ada |

**JANGAN push** — parent verifikasi (compare vs `3e2feb1f`, baca kode yang
diubah, hitungan, ktlint + check-secrets sendiri) lalu push + monitor CI
(SHA PENUH, target TOTAL=**875**; perhatikan hasil
`DuplicateFinderViewModelTest#clearTempCacheNow_freesTempBytes` di re-run
sebagai penentu flake §10.2). **JANGAN edit `~/MEMORY.md`.** Fase lain /
Gelombang 3 tidak disentuh.
