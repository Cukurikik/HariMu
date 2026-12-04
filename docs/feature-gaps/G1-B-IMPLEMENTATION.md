# G1-B — Implementasi Gelombang 1 (sisa 5 Quick Win)

**Tanggal:** 2026-12-05
**Sumber:** `~/workspace/research_notes/harimu-feature-gaps/report.md` §2.1 (QW-4..QW-8) + §4
**Status:** SELESAI di disk. **JANGAN push** — koordinator yang push.

## Ringkasan

| Metrik | Sebelum | Sesudah |
|---|---|---|
| Registry (`ToolRegistry.allTools`) | 194 tool | **195 tool** |
| Grup IMAGE | 47 | **48** (IMG-48) |
| Implementasi unik | 183 | **184** (11 alias tidak berubah) |
| @Test (seluruh repo, `grep -rh "@Test"`) | 751 | **762** (+11 baru) |
| @Test instrumented | 22 | **22** (tidak berubah) |
| @Ignore | 0 | **0** |
| Strings ID / EN (unique `name="..."`) | 1440 / 1440 | **1440 / 1440, diff 0** (tanpa string baru) |
| ktlint (15 berkas yang disentuh) | — | **0 error** |
| `scripts/check-secrets.sh` | — | **OK** |
| Kompilasi lokal `:app:compileDebugKotlin` | — | **GAGAL infrastruktur** (lihat §7) |
| Test lokal | — | **Tidak dapat dijalankan** (Gradle sama) |

Tanpa perubahan ToolRegistry/ToolContract di luar registrasi IMG-48. Tanpa kunci API. Tanpa jaringan. Tanpa dependensi baru. Tanpa implementasi palsu.

**Temuan audit utama — 4 dari 5 item ternyata SUDAH diimplementasikan di kode saat ini.** Dokumen Fase 3/4 yang dikutip laporan kesenjangan ditulis 2026-12-01; kodenya berkembang lewat Fase 7B/7C, 12, 13, dan redesign UI/UX. Yang dikerjakan G1-B hanyalah: (a) memverifikasi keempatnya dari kode + mengunci perilaku yang belum diuji dengan test baru, dan (b) membangun satu-satunya item yang benar-benar belum ada — Pas Foto (IMG-48). Tidak ada re-implementasi, tidak ada duplikasi fitur.

## 1. QW-4 — Kamus: sinonim + contoh + audio (B-02) — perbaikan CORE-14

**Status: SUDAH JADI — diverifikasi dari kode, dikunci dengan 1 test baru. Tidak ada perubahan produksi.**

Bukti dari kode (bukan dari dokumen):

- `app/src/main/java/com/harimu/app/feature/tools/AiCloudTools.kt` — `dictionaryTool()` (CORE-14): teks hasil sudah merangkai per makna definisi + `Contoh: <example>` + `Sinonim: <...>` + `Antonim: <...>` + catatan pemotongan; `AiDictionaryResult.audioUrl` sudah diunduh sebagai output `pengucapan.mp3` (`audio/mpeg`) dengan komentar sumber "Audio pengucapan (C-09)".
- `app/src/main/java/com/harimu/app/core/design/ToolResultComponents.kt:145` — hasil generik merutekan output bermime audio ke `AudioResultPreview` (ExoPlayer: putar/jeda + waveform + progres).
- Pemetaan datanya sudah diuji: `FallbackAdaptersTest.kt:47` `directDictionaryMapsMeaningLevelSynonymsAndAudio`.
- Yang **belum** ada sebelum G1-B: tidak satu pun test yang menyebut `pengucapan` — perilaku lampiran audio tidak terkunci.

**Test baru (1):** `app/src/test/java/com/harimu/app/GapWave1DictionaryAudioTest.kt` — menjalankan CORE-14 asli (`ToolRegistry.allTools.first { it.id == "CORE-14" }`) dengan gateway + audio dipalsukan lewat satu OkHttpClient yang sama: diinjeksi ke `AiClient` (seam konstruktor Fase 13) dan ke `HarimuHttp.setClientForTest(HttpProfile.TEXT, …)` (seam Fase 17); `HarimuHttp.setConnectivityForTest(null)` + `resetForTest()` di `@After`; `FakeSettings` pola `AiClientReliabilityTest` (token palsu + `setAiUploadConsent(true)`). Respons gateway kalengan mengikuti kontrak v2 (C-09: definisi membawa contoh, makna membawa sinonim/antonim, hasil membawa `audioUrl`). Asersi: teks memuat `Contoh: She felt happy.`, `Sinonim: glad, cheerful`, `Antonim: sad`; output memuat `audio/mpeg` bernama `pengucapan.mp3` yang filenya ada dan tidak kosong; output `text/plain` ada.

## 2. QW-5 — Gempa Dirasakan (C-01) — perbaikan NUS-01

**Status: SUDAH JADI — diverifikasi dari kode, dikunci dengan 2 asersi UI baru. Tidak ada perubahan produksi.**

Bukti dari kode:

- `app/src/main/java/com/harimu/app/core/nusantara/BmkgGempaApi.kt` — `EarthquakeApi.felt()` + `HttpEarthquakeApi.felt()` mengambil `gempadirasakan.json`.
- `app/src/main/java/com/harimu/app/core/nusantara/GempaRepository.kt` — `load()` + `loadDetailed()` keduanya mengambil feed felt (cache SHORT 15 menit per feed); `EarthquakeSnapshot.felt` + `feltFeedFailed`.
- `app/src/main/java/com/harimu/app/feature/nusantara/EarthquakeScreen.kt:151-159` — seksi "Dirasakan" tampil bila `snapshot.felt` tidak kosong: judul `earthquake_felt_title` ("Gempa Dirasakan (%1$d)" / "Felt Earthquakes (%1$d)") + baris `EarthquakeRow` yang menampilkan `earthquake_felt` ("Dirasakan: …" / "Felt: …") berisi skala MMI + wilayah (mis. "II Kendari").
- String ID/EN sudah ada (`earthquake_felt`, `earthquake_felt_failed`, `earthquake_felt_title`).
- Repository sudah diuji: `NusantaraTest.kt:166-192` (`repositoryLoadsFeltFeed`, `repositoryMarksFeltFeedFailure`).
- Yang **belum** ada sebelum G1-B: tidak satu pun test UI yang mengasersi seksinya tampil.

**Diubah (test saja):** `app/src/test/java/com/harimu/app/NusantaraAndUtilitiesUiTest.kt` — 2 asersi baru di test gempa yang sudah ada (memakai `FakeQuakeApi` yang sama, 1 felt "II Kendari"): header `Felt Earthquakes (1)` tampil + teks MMI `Felt: II Kendari` tampil.

## 3. QW-6 — Cuaca: kota favorit + lokasi terakhir (B-08) — perbaikan CORE-12

**Status: SUDAH JADI — diverifikasi dari kode + test yang sudah ada. Tidak ada perubahan kode.**

Bukti dari kode:

- `app/src/main/java/com/harimu/app/feature/nusantara/WeatherScreen.kt` — `vm.loadLastCityIfAny(isEnglish)` saat tanpa deep-link; seksi chip favorit (`weather_favorites`); tombol toggle favorit (`weather_toggle_favorite`).
- `app/src/main/java/com/harimu/app/feature/nusantara/WeatherViewModel.kt` — `favoriteCities` (kunci C-12 `api_favorite_cities`), `lastCity`, `encodeFavoriteCity`/`decodeFavoriteCity`, `toggleFavoriteCurrent()`, `openFavorite()`, `setLastCity` saat forecast dimuat; persistensi DataStore via `SettingsRepository`.
- Sudah diuji: `Phase7QuickWinsTest.kt:187` (`favoriteCityRoundTripsThroughEncoding`) + `:197` (`settingsRepositoryPersistsFavoriteAndLastCity`).

## 4. QW-7 — Kode Pos: paging + debounce (C-03) — perbaikan CORE-16

**Status: SUDAH JADI — diverifikasi dari kode + test yang sudah ada. Tidak ada perubahan kode.**

Bukti dari kode:

- `app/src/main/java/com/harimu/app/feature/area/AreaLookupViewModel.kt` — debounce 400 ms (`DEBOUNCE_MS = 400L`, `onKeywordChange` membatalkan + `delay(400)`); paging 50/halaman (`visibleCount`, `visibleEntries`, `hasMoreResults`, `loadMore()`).
- `app/src/main/java/com/harimu/app/core/area/AreaLookupRepository.kt` — `PAGE_SIZE = 50`, `MAX_RESULTS = 200`, dedupe.
- `app/src/main/java/com/harimu/app/feature/area/AreaLookupScreen.kt:189-195` — merender `visibleEntries` + tombol "Muat lebih banyak" ke `vm.loadMore()` bila `hasMoreResults`.
- Sudah diuji: `Phase7QuickWinsTest.kt:143` (`areaPagingShowsFiftyAtATime`) + `:156` (`areaDebounceConstantIs400ms`).

## 5. QW-8 — Pas Foto / ID Photo — IMG-48 (BARU)

**ID:** `IMG-48` · grup IMAGE · `object : Tool` generik (tanpa layar khusus — parameternya independen) · `requiresUploadConsent = false` (S-6: on-device, tidak ada data yang dikirim ke mana pun) · `requiresNetwork = false` (default).

**Spesifikasi resmi — diverifikasi lewat pencarian web sebelum mengunci preset (sumber dicatat):**

- Ukuran (300 DPI, rumus px = cm ÷ 2,54 × 300): **3×4 cm = 354×472 px** (rasio 3:4), **4×6 cm = 472×709 px** (rasio 2:3). Sumber: https://swift.id/panduan/ukuran-pas-foto/ (juga dikuatkan paspoto.com + septian.web.id).
- Warna latar: regulasi Indonesia menyebut **nama warna, bukan kode hex**. Aturan tahun lahir ganjil = merah / genap = biru **hanya berlaku untuk foto KTP-el** (pernyataan Direktur Pendaftaran Penduduk Ditjen Dukcapil Muhammad Farid ke Kompas.com, Juni 2025, diulang Dirjen Teguh Setyabudi April 2026; tidak ada pasalnya di Permendagri 72/2022). Untuk dokumen lain yang menentukan adalah pengumuman instansinya — SKCK: 4×6 latar merah (Tribratanews Polri); buku nikah: latar biru; paspor/visa: latar putih polos. Karena itu tool ini **membiarkan pengguna memilih warna eksplisit** (Merah/Biru/Putih), bukan menebak dari tahun lahir.
- Nilai hex yang dipakai adalah **nilai konvensional studio, bukan nilai resmi**: Merah `#E30613`, Biru `#0057B8` (royal blue, sesuai "Royal Blue" untuk buku nikah), Putih `#FFFFFF`. Ketidakpastian ini ditulis jujur di KDoc engine, bukan disembunyikan.
- Skill pendukung aipoch id-photo-tool (offline, local-only; ganti latar biru/putih/merah + watermark teks) dibaca dulu; implementasinya di sini memakai bahan bangunan repo sendiri (di bawah), bukan port Python skill itu.

**File:**

- Baru: `app/src/main/java/com/harimu/app/core/passfoto/PasFotoEngine.kt` — `PasFotoSize` (3×4 / 4×6 + piksel cetak), `PasFotoBackground` (Merah/Biru/Putih + hex), `cropToRatio` (potong tengah ke rasio eksplisit — `ImageEngine.cropAspect` tidak mengenal label "2:3", jadi tidak dipakai agar perilaku IMG-01 tidak berubah), `resizeExact` (skala ke piksel cetak, filter bilinear), `process()` (alur: crop → segmentasi latar → resize → watermark opsional; parameter `segmenter` dapat diinjeksi untuk test).
- Diubah: `app/src/main/java/com/harimu/app/feature/tools/ImageTools.kt` — tool IMG-48 di akhir `listOf` `imageTools()`: param `size` (3×4/4×6), `background` (Merah/Biru/Putih), `watermark` (teks opsional, placeholder "cth: Hanya untuk keperluan melamar kerja"), `watermarkOpacity` (10–100%, default 60%), `format` (PNG/JPG); `run()` = `ImageIO.decodePreview(…, 2400)` → `PasFotoEngine.process()` → `ImageIO.encode()`; disiplin daur ulang bitmap pola IMG-02/IMG-42 (`try/finally`).
- Diubah: `app/src/main/java/com/harimu/app/feature/studios/ImageForgeScreen.kt` — `"IMG-48"` masuk cabang `GEOMETRY_CROP` di `categorizeImageTool`. **Tanpa ini IMG-48 jatuh ke `CONVERT_OPTIMIZE` lewat cabang `else`** — jebakan yang sama dengan CNV-29 di G1-A fix #3 (grup IMAGE tidak punya `ImageWorkflow`, tetapi punya pemetaan kategori ini).
- Bahan bangunan yang dipakai ulang (tanpa dependensi baru): `ResilientBackgroundSegmenter.removeBackground` (ML Kit Subject Segmentation FULL + fallback otomatis BASIC flood fill tepi; `BackgroundRemovalRequest.backgroundColorHex` mengomposit subjek di atas warna solid via `compositeAlphaMask`) + `ImageEngine.addWatermark` (posisi "Kanan Bawah", opasitas param).

**Test baru (10):** `app/src/test/java/com/harimu/app/PasFotoEngineTest.kt` — pemetaan param ukuran/latar (default 3×4 + Merah; hex konvensional), crop 3:4 dari lanskap (48×24 → 18×24) + 2:3 dari potret (24×48 → 24×36), resize ke piksel cetak (18×24 → 354×472), alur penuh `process()` dengan segmenter yang mesin FULL-nya selalu gagal (pola `BackgroundSegmenterTest` — jalur BASIC deterministik tanpa Play Services) pada adegan sintetis (latar putih + subjek biru): 3×4 merah → 354×472, sudut = `#E30613`, tengah = biru subjek; 4×6 biru → 472×709, sudut = `#0057B8`; watermark → ukuran cetak tetap; registrasi IMG-48 (grup IMAGE, `requiresNetwork = false`, `requiresUploadConsent = false`, `SingleImage`, 5 kunci param, judul/deskripsi ID+EN tidak kosong). Test piksel memakai `Bitmap.createBitmap`/`setPixel`/`getPixel` — operasi yang benar-benar dieksekusi `ShadowBitmap` di mode LEGACY (doktrin DECISIONS butir 50); tidak ada `Canvas.drawBitmap` + filter di jalur yang diuji pikselnya.

## 6. Keputusan desain (dicatat di `docs/DECISIONS.md` butir 51)

1. **Audit dulu, klaim kemudian (aturan SKILL.md §2.1):** 4 dari 5 item sudah jadi — dibuktikan dari file:baris kode + test yang sudah ada, bukan dari ingatan atau dari dokumen Fase 3/4 yang sudah kedaluwarsa. Laporan kesenjangan tetap benar pada zamannya (2026-12-01); kode yang menyusulnya yang menutup celah itu.
2. **IMG-48 = Tool generik, bukan DedicatedTool + layar khusus** (beda dengan G1-A): parameternya independen (dropdown/slider/teks) dan `ToolScreen` generik sudah merender semuanya; tidak ada kamera live, tidak ada state layar yang perlu dijaga. Konsekuensinya: **tanpa string baru** — label param inline seperti semua tool IMAGE lain; paritas strings tetap 1440/1440.
3. **Lirik A-02 tetap CORE-27** (keputusan G1-A, butir 49) — tidak berubah.
4. **Tanpa dependensi baru:** ML Kit Subject Segmentation + `ImageEngine` + `ImageIO` sudah ada. Tidak ada baris baru di `docs/LICENSES.md` (tidak ada library baru yang perlu dicek lisensinya).
5. **Test pengunci hitungan 194→195** diperbarui dengan bukti IMG-48 (`ToolRegistryTest` + 7 file lain; lihat §7) — ini BUKAN pelemahan: tidak ada assertion yang dihapus/dilemahkan, hanya ekspektasi hitungan yang mengikuti penambahan 1 tool. `TriviaViewModelTest` ("1945" sebagai jawaban kuis) sengaja TIDAK disentuh — bukan hitungan registry.

## 7. Yang TIDAK selesai + alasannya

1. **Kompilasi lokal GAGAL infrastruktur (bukan kode).** `:app:compileDebugKotlin --no-daemon` (7m 49s, log `~/workspace/harimu-local-logs/g1b-compile-main.txt`): `BUILD FAILED` karena gagal mengunduh `com.android.application.gradle.plugin-9.1.1.jar` dari `dl.google.com` — `Could not HEAD … Got socket exception … Connection reset` (3 kegagalan identik). Build tidak pernah mencapai fase kompilasi; tidak ada error kompilasi Kotlin. Kegagalan yang sama seperti G1-A fix #1 (AGP plugin download `Connection reset`). MITM proxy hidup (`127.0.0.1:18080` LISTEN), `/tmp` dibersihkan dulu. **CI adalah verdict.** Target CI: **TOTAL=762 FAILURES=0**.
2. **Test lokal tidak dapat dijalankan** — alasan infrastruktur yang sama seperti semua fase sebelumnya (Gradle VM bermasalah).
3. **Ukuran APK** setelah IMG-48 (tanpa dependensi baru — hanya kode) belum terukur; dicatat dari CI setelah push.
4. **Push DITAHAN** — koordinator yang push.

## 8. Berkas untuk manifest push koordinator (17 diubah + 3 baru + laporan ini = 21)

**Diubah (17):** `app/src/main/java/com/harimu/app/feature/tools/ImageTools.kt`, `app/src/main/java/com/harimu/app/feature/studios/ImageForgeScreen.kt`, `app/src/main/java/com/harimu/app/core/design/ComponentPreviews.kt`, `app/src/test/java/com/harimu/app/ToolRegistryTest.kt`, `app/src/test/java/com/harimu/app/NusantaraPhase2Test.kt`, `app/src/test/java/com/harimu/app/AudioForgeBatch1Test.kt`, `app/src/test/java/com/harimu/app/AudioForgeBatch2Test.kt`, `app/src/test/java/com/harimu/app/MediaEngineTest.kt`, `app/src/test/java/com/harimu/app/VideoForgeBatch1Test.kt`, `app/src/test/java/com/harimu/app/VideoForgeBatch2AndEditorTest.kt`, `app/src/test/java/com/harimu/app/HomeCatalogDiscoveryTest.kt`, `app/src/test/java/com/harimu/app/VideoToolbarAndTimelineTest.kt`, `app/src/test/java/com/harimu/app/NusantaraAndUtilitiesUiTest.kt`, `02-KATALOG-FITUR.md`, `SKILL.md`, `docs/DESIGN-SYSTEM.md`, `docs/DECISIONS.md`.

**Baru (3):** `app/src/main/java/com/harimu/app/core/passfoto/PasFotoEngine.kt`, `app/src/test/java/com/harimu/app/PasFotoEngineTest.kt`, `app/src/test/java/com/harimu/app/GapWave1DictionaryAudioTest.kt`.

**Laporan ini:** `docs/feature-gaps/G1-B-IMPLEMENTATION.md`.

**Catatan verifikasi manifest:** daftar di atas disusun dari berkas yang saya ubah sendiri pada sesi ini dan diperiksa ulang lewat `find -mmin` (semua berkas G1-B muncul; berkas G1-A yang ikut muncul di jendela waktu itu sudah ter-push di `fd6d9f3`/sebelumnya dan TIDAK saya sentuh sesi ini — `ConverterWorkflow.kt`, `PasswordGenerator*.kt`, `QrScannerScreen.kt`, `UnitConverterScreen.kt`, `GapWave1ScreensTest.kt`, `UniversalConverterTest.kt`, `strings.xml` ID/EN, `docs/UNIVERSAL_CONVERTER_GUIDE.md`). Perbandingan resmi vs remote `fd6d9f3` lewat `compare_remote_13.py` tidak dijalankan — PAT GitHub tidak dapat dipulihkan dari memory pada sesi ini (pencarian `github_pat_` hanya mengembalikan catatan tanpa nilai token); koordinator harap memverifikasi ulang dengan compare sebelum push.

## 9. Dokumen yang diperbarui

- `02-KATALOG-FITUR.md` — baris IMG-48; ringkasan 194→195, Image Forge/Matrix 47→48, unik 183→184.
- `SKILL.md` §1 — 194→195 (deskripsi + §1); Image Forge & Matrix (48 tool).
- `docs/DESIGN-SYSTEM.md` — 6× 194→195 (semua referensi keadaan kini, bukan historis).
- `docs/DECISIONS.md` — butir 51 (butir 49/50 dibiarkan sebagai catatan historis).
- `app/src/main/java/com/harimu/app/core/design/ComponentPreviews.kt:117` — subtitle "194 tools" → "195 tools".
