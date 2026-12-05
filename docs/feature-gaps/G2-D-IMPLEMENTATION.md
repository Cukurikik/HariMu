# Fase G2-D — Al-Qur'an: terjemahan multi-bahasa + cache, perbaikan NUS-10

**Tanggal:** 2026-12-05 · **Sumber:** `~/workspace/research_notes/harimu-feature-gaps/report.md` §S-4 +
`docs/public-api-expansion/03-EXISTING-FEATURE-IMPROVEMENTS.md` F3-B-03 / F3-C-06 ·
**Status:** implementasi selesai di disk, menunggu verifikasi parent + push + CI.

## 1. Verifikasi dari kode dulu (bukan dari dokumen)

S-4 ternyata **sebagian besar SUDAH ada di kode** — pola yang sama seperti 4 dari 5 item G1-B.
Yang sudah ada (semuanya dibaca dari berkas, bukan dari dokumen):

1. **Detail surah kanonik SUDAH di-cache STATIC 30 hari** —
   `HttpQuranApi.surah(number)` (`core/nusantara/QuranApi.kt:44-68`, KDoc: "Kini di-cache
   STATIC (30 hari)"), lewat `ApiCache.getOrFetch` kunci `cache.key("NUS-10", "surah", number)`.
2. **Pemilih terjemahan multi-bahasa SUDAH ada** — 14 edisi kurasi dari indeks `editions.json`
   (`QuranFallbackApi.translationEditions()` + `QuranEditionsJson.parse`, indeks di-cache
   STATIC; `CURATED_EDITION_IDS` = 6 `ind_*` + 8 `eng_*`:
   indonesianislam, jalaladdinalmah, kingfahdcomplex, muhammadquraish, thesabiqcompany, unknown;
   abdelhaleem, abdullahyusufal, mohammedmarmadu, mustafakhattabg, muhammadtaqiudd, muhammadasad,
   ahmedali, maududi). `surahWithEdition()` hanya mengganti slot bahasa yang dipilih
   (slot lain tetap Kemenag/Abdel Haleem). Repository: `QuranRepository.translationEditions()` +
   `surahWithEdition()` (`core/nusantara/QuranRepository.kt`). ViewModel: `loadEditions()` /
   `selectEdition()` (`feature/nusantara/QuranViewModel.kt`). Layar: `QuranEditionPicker` dengan
   FilterChips + test tag `quran_editions_toggle`, `quran_edition_<id>`, `quran_edition_default`
   (`feature/nusantara/QuranScreen.kt:419,459,468`).
3. **Rantai fallback C-06 SUDAH ada** — kanonik quran-api-id → jsDelivr → Quran Cloud →
   firebaseio (`ProviderChain` + provider override + atribusi sumber), plus test rantai
   (`QuranFallbackChainTest.kt`, `RepositoryCacheTest.kt` — termasuk
   `quranSurahDetailServedFromStaticCacheWithoutNetwork` dan
   `quranSurahWithEditionReplacesOnlyChosenLanguageSlot`).
4. **Semuanya SUDAH di-wire** di `HariMuApp.kt:99-104`
   (`QuranRepository(api = HttpQuranApi(apiCache), fallbackApi = QuranFallbackApi(apiCache),
   cloudApi = HttpQuranCloudApi(apiCache), firebaseApi = HttpQuranFirebaseApi(apiCache))`).

Yang benar-benar **KURANG** (pekerjaan nyata G2-D):

1. **Pilihan edisi hilang saat navigasi** — `openSurah()` selalu memuat kanonik;
   `closeSurah()` menghapus `selectedEdition`. Pengguna harus memilih ulang tiap surah.
2. **Daftar surah kanonik `surahs()` TIDAK di-cache** — diunduh ulang pada setiap buka layar
   Qur'an (hanya detail `surah(number)` yang di-cache). Ini persis keluhan di F3-B-03
   ("surah 349 KB diunduh ulang tiap buka").
3. **TIDAK ADA test** untuk `QuranEditionsJson.parse`, `QuranRepository.translationEditions()`,
   ViewModel `loadEditions`/`selectEdition`, maupun picker UI.

## 2. Yang dikerjakan

### 2.1 Cache daftar surah — `core/nusantara/QuranApi.kt`

`surahs()` kini read-through `ApiCache` dengan kunci `cache.key("NUS-10", "surah-list")`,
TTL `CacheTtlClass.STATIC` (30 hari) — pola yang sama persis seperti `surah()` di berkas yang
sama. Bila cache mati (`cache == null`), jalur lama (unduh langsung) tetap dipakai.
KDoc mencatat perubahan ini. Tidak ada mekanisme cache baru; tidak ada dependensi baru.

### 2.2 Persistensi pilihan edisi — `core/data/SettingsRepository.kt` + `feature/nusantara/QuranViewModel.kt`

- `SettingsRepository`: kunci baru `QURAN_LAST_EDITION_ID` (`quran_last_edition_id`);
  field `AppSettings.quranLastEditionId: String = ""` + pemetaan flow; getter
  `open suspend fun quranLastEditionId()` + setter `open suspend fun setQuranLastEditionId(id)`
  (keduanya `open` agar test bisa memakai fake in-memory — pola A9-B02, sama seperti
  `prayerLastCity`); disertakan di `applyImported` (backup/restore ikut membawa pilihan edisi).
- `QuranViewModel`: konstruktor mendapat `settings: SettingsRepository? = null` (opsional,
  default null — semua situs konstruksi lama tetap kompilasi); `Factory` meneruskan
  `container.settings`. `openSurah()` memakai `repository.surahWithEdition(number, edition)`
  bila `selectedEdition != null`. `closeSurah()` **tidak lagi** menghapus `selectedEdition`.
  `selectEdition()` hanya menyimpan id bila pemuatan detail berhasil (gagal → nilai tersimpan
  tidak berubah, jadi yang tersimpan selalu cocok dengan yang tampil). `loadEditions()`
  `onSuccess` memulihkan edisi tersimpan dari settings bila cocok dengan edisi yang dimuat;
  id yang tidak dikenal diabaikan (tidak dihapus dari settings).

Interface `Tool` TIDAK berubah. `ToolRegistry`/`ToolContract` TIDAK disentuh.

## 3. Tests (13 baru)

### 3.1 `app/src/test/java/com/harimu/app/QuranEditionsTest.kt` — baru, 190 baris, 6 test (Robolectric)

Pola `RepositoryCacheTest` (`FakeApiCacheDao` + cache seeded + base URL `offline.invalid`):

1. `parseReturnsExactlyFourteenCuratedEditionsInOrder` — indeks sintetis 14 kurasi + 1 entri
   bahasa Prancis + 1 entri Inggris non-kurasi → hasil tepat 14, urutan = `CURATED_EDITION_IDS`.
2. `parseSkipsUnknownLanguageMissingNameAndBlankName` — id kurasi berbahasa Prancis, nama
   kosong, indeks kosong → hasil kosong (parser tidak mengarang edisi).
3. `translationEditionsServedFromSeededIndexCache` — 14 edisi dari indeks yang di-seed di cache
   (tanpa jaringan).
4. `translationEditionsFailsHonestlyWithoutFallbackApi` — repository tanpa `fallbackApi` gagal
   jujur (tidak mengembalikan daftar kosong diam-diam).
5. `surahsServedFromStaticCacheWithoutNetwork` — daftar 2 surah dari cache STATIC (tanpa jaringan).
6. `surahWithEditionViaRepositorySetsSourceProvider` — Yusuf Ali mengganti slot EN saja,
   ID tetap Kemenag, latin `""`, `lastSourceProviderId == "quran-api-jsdelivr"`.

### 3.2 `app/src/test/java/com/harimu/app/QuranViewModelTest.kt` — baru, 251 baris, 6 test (Robolectric)

Pola `waitUntil` + shadow-looper dari `TriviaViewModelTest`/`PrayerTimesLastCityTest`;
`FakeSettingsRepository` in-memory (DataStore asli hang di Robolectric — A9-B02);
`FakeQuranApi` (surah 18 Al-Kahf, 1 ayat) + cache seeded (indeks + 4 berkas edisi,
surah 18 ayat 1):

1. `loadEditionsLoadsFourteenAndRestoresSavedEdition` — id tersimpan `eng_abdullahyusufal`
   dipulihkan saat edisi dimuat.
2. `loadEditionsIgnoresUnknownSavedEdition` — id tersimpan `eng_tidakada` → `selectedEdition` null.
3. `selectEditionPersistsIdAndReloadsDetailWithEdition` — pilih Yusuf Ali → teks ayat berubah
   + id tersimpan di settings.
4. `selectEditionNullReturnsToDefaultAndClearsSavedId` — pilih bawaan → teks kanonik kembali
   + id tersimpan `""`.
5. `openSurahKeepsSelectedEditionAcrossSurahs` — tutup + buka lagi surah 18 → edisi Yusuf Ali
   tetap dipakai (ini test langsung untuk bug navigasi §1 butir 1).
6. `loadEditionsFailureSetsError` — tanpa `fallbackApi` → `editionsError` terisi, daftar kosong.

### 3.3 `app/src/test/java/com/harimu/app/NusantaraAndUtilitiesUiTest.kt` — +1 test + helpers

- `quranEditionPickerSelectsTranslationAndKeepsItAcrossSurahs` (Robolectric, `w360dp-h640dp`):
  cache seeded (indeks + 4 berkas edisi) + `QuranRepository(FakeQuranApi(), fallbackApi =
  QuranFallbackApi(cache))` → buka surah 18 → tap `quran_editions_toggle` → tap chip
  `quran_edition_eng_abdullahyusufal` → assert teks Yusuf Ali
  "Praise be to Allah, the Cherisher and Sustainer of the worlds." tampil →
  Back → buka lagi surah 18 → assert teks Yusuf Ali masih tampil.
- Helper lokal: `FakeQuranCacheDao` (implementasi `ApiCacheDao` in-memory),
  `quranEditionsIndexJson()` (indeks 14 kurasi sintetis), `quranEditionFile(chapter, verses)`.

## 4. Registry / @Test / strings

| Metrik | Sebelum | Sesudah |
|---|---|---|
| Registry tool | 197 | **197 (tetap — bukan tool baru, tidak ada count-lock yang berubah)** |
| @Test (grep `^@Test`, seluruh `app/src/test`) | 806 | **819 (+13: 6 + 6 + 1)** |
| Strings ID unik (`name="..."`) | 1451 | **1451 (tetap — string pemilih sudah ada)** |
| Strings EN unik (`name="..."`) | 1451 | **1451 (tetap, paritas exact)** |
| Dependensi baru | — | **tidak ada** |

## 5. Berkas yang diubah

| Berkas | Perubahan |
|---|---|
| `app/src/main/java/com/harimu/app/core/nusantara/QuranApi.kt` | `surahs()` read-through `ApiCache` STATIC + KDoc |
| `app/src/main/java/com/harimu/app/core/data/SettingsRepository.kt` | kunci `QURAN_LAST_EDITION_ID`, field `AppSettings.quranLastEditionId`, getter/setter `open`, `applyImported` |
| `app/src/main/java/com/harimu/app/feature/nusantara/QuranViewModel.kt` | param `settings?`, `Factory` meneruskan `container.settings`, `openSurah` pakai edisi terpilih, `closeSurah` tidak menghapus edisi, `selectEdition` persistensi sukses-saja, `loadEditions` restore |
| `app/src/test/java/com/harimu/app/QuranEditionsTest.kt` | **baru, 190 baris, 6 test** |
| `app/src/test/java/com/harimu/app/QuranViewModelTest.kt` | **baru, 251 baris, 6 test** |
| `app/src/test/java/com/harimu/app/NusantaraAndUtilitiesUiTest.kt` | +1 test UI + `FakeQuranCacheDao` + 2 helper + 6 import |
| `docs/DECISIONS.md` | item **55** |
| `02-KATALOG-FITUR.md` | baris NUS-10 diperbarui (cache daftar + persistensi edisi) |

(Catatan: `git diff --stat` terhadap HEAD lokal yang sudah basi (`6092ac6`) menampilkan
151 berkas karena seluruh fase sebelumnya belum pernah di-commit lokal — angka di atas
adalah delta G2-D saja. Parent memverifikasi via API terhadap `961ace3` seperti fase-fase
sebelumnya.)

## 6. Validasi

- **ktlint: 0** pada 6 berkas yang diubah (`--relative`, `$?` langsung; 14 pelanggaran gaya
  awal — `class-signature`, `max-line-length`, `argument-list-wrapping`, `function-signature`,
  `binary-expression-wrapping` — semuanya diperbaiki, termasuk pelajaran bahwa bentuk
  `class QuranViewModel(...) : ViewModel()` satu baris 121 karakter harus dipecah menjadi
  param satu baris + supertype di baris baru).
- **check-secrets: OK** (`check-secrets: OK (tidak ada pola secret / bypass / host terlarang / cleartext)`).
- **Bukti kompilasi kotlinc:** (lihat §6.1).
- **Tidak ada test yang dilemahkan/dihapus/@Ignore.** Tidak ada ekspektasi test lama yang diubah.

### 6.1 Bukti kompilasi kotlinc (`/tmp/kotlinc-proof-g2d/`)

Kompilasi standalone dengan `kotlin-compiler-embeddable-2.2.21.jar` terhadap **3 berkas main
yang diubah + closure dependensinya** (21 berkas repo nyata: `QuranApi.kt`,
`QuranFallbackApi.kt`, `QuranRepository.kt`, `NusantaraHttp.kt`, `QuranCloudApi.kt`,
`QuranFirebaseApi.kt`, `SettingsRepository.kt`, `Daos.kt`, `Entities.kt`, `ApiCache.kt`,
`ApiError.kt`, `ProviderChain.kt`, `ProviderHealthRecorder.kt`, `HarimuHttp.kt`,
`HarimuHttpClientFactory.kt`, `NetworkConnectivity.kt`, `NetworkPolicy.kt`, `UserAgent.kt`,
`RedactedLoggingInterceptor.kt`, `SecretBox.kt`, `QuranViewModel.kt`) + 5 stub bukti-saja
(`AppContainer` — hanya properti `settings`/`quran` yang dipakai Factory;
`AiException` — konstruktor + `code` yang dipakai `ProviderChain`;
`ThemeMode` — nama enum yang dipakai `SettingsRepository`;
`toNusantaraMessage` — tanda tangan yang sama seperti `EarthquakeViewModel.kt:70`;
`BuildConfig` — konstanta `DEBUG` hasil generasi Gradle).
Classpath: `android.jar` 36 + coroutines-core 1.10.2 + serialization-json/core 1.7.3 +
DataStore 1.1.7 (3 jar JVM diunduh dari dl.google.com + classes.jar `datastore-preferences-android`) +
annotation-jvm 1.9.1 + lifecycle-common-jvm/java8 2.8.7 + room-common-jvm 2.7.0 +
classes.jar `lifecycle-viewmodel-android` 2.8.7 + `room-runtime` 2.7.0 (diekstrak dari AAR —
catatan: classes.jar hasil transformasi Gradle untuk lifecycle KOSONG, begitu pula AAR
`lifecycle-viewmodel` yang hanya berisi marker; AAR `*-android` yang berisi kelas aslinya) +
okhttp 4.12.0 + okio-jvm 3.9.0 + kotlin-stdlib/reflect 2.2.21.

**Hasil: LOLOS — `kotlinc exit: 0`, 0 error, kelas ter-emit untuk ketiga berkas yang diubah**
(log `kotlinc7.log`): `QuranViewModel.class` + `Factory` + lambda `selectEdition`/`loadEditions`/
`openSurah`, `HttpQuranApi.class` + `HttpQuranApi$surahs$1` (jalur cache baru `surahs()`),
`SettingsRepository.class` + `Keys`, `QuranTranslationEdition.class`, `QuranRepository.class`.
Peringatan: 3 baris benign soal Kotlin home (stdlib ditemukan lewat `-cp`) + 1 deprecation
yang sudah ada sebelumnya di `HarimuHttp.kt:192` (berkas tak disentuh G2-D).
Perjalanan bukti (dicatat jujur, 168 → 41 → 4 → 0 error): putaran awal gagal karena
closure tidak lengkap — entitas Room ada di `Entities.kt` (bukan `Daos.kt`),
`QuranTranslationEdition` ada di `QuranFallbackApi.kt` (bukan `QuranApi.kt`),
`preferencesDataStore` hanya ada di AAR `datastore-preferences-android`,
classes.jar hasil transformasi Gradle untuk lifecycle KOSONG (22 byte) dan AAR
`lifecycle-viewmodel` hanya marker — kelas asli ada di AAR `lifecycle-viewmodel-android`;
codegen sempat crash `NoClassDefFoundError: org/jetbrains/annotations/NotNull` karena
`annotations-13.0.jar` tidak ada di `gradle-9.3.1/lib/` — diganti `annotations-24.0.1.jar`,
lalu lolos.

## 7. Catatan jujur / batasan

1. **Daftar edisi dibatasi 14 kurasi** dari 492 entri indeks (hanya id/en). 440+ terjemahan penuh
   TIDAK diambil — indeks lengkap (~240 KB) tetap diunduh sekali lalu di-cache STATIC, tetapi
   hanya 14 yang ditampilkan. Memperluas daftar = menambah ID ke `CURATED_EDITION_IDS`
   (satu baris per edisi). Ini batasan yang diwarisi dari implementasi Fase 7B, bukan dibuat G2-D.
2. **Satu edisi penuh (~1,4–2,0 MB) diunduh per bahasa yang dipilih** — sama seperti sebelumnya;
   G2-D tidak mengubah perilaku ini.
3. **Jalur fallback tanpa transliterasi latin/audio** — sudah didokumentasikan di kode sebelumnya.
4. **Edisi tersimpan yang tidak ada di indeks yang dimuat diabaikan** (tidak dihapus dari
   settings) — bila edisi itu muncul lagi di indeks berikutnya, ia dipulihkan lagi.
5. **Test baru belum pernah dieksekusi di mana pun** — kompilasi test (Robolectric + Compose test)
   membutuhkan hampir seluruh aplikasi dan tidak bisa dibuktikan standalone dengan kotlinc;
   **CI adalah verdict** (target TOTAL=819). Yang dibuktikan lokal: kompilasi 3 berkas main
   yang diubah (§6.1), ktlint 0, check-secrets OK.
6. **Tidak diverifikasi:** ukuran APK; perilaku luring nyata di perangkat (cache STATIC
   sudah terbukti polanya di `surah()` sejak Fase 7B).

## 8. Fix #1 — koreksi 2 ekspektasi test yang salah salin (CI d39a759 MERAH, TOTAL=819 FAILURES=2)

**Verdict CI:** unit-tests run 47479274033 + android-ci run 47479275194 — kompilasi main +
test lolos penuh (0 `e: file://`), check-secrets OK, gateway + instrumented hijau. 11/13
test baru lolos; tidak ada test lama gagal.

**Akar masalah (sama untuk kedua gagal): ekspektasi test salah, bukan kode produksi.**
Kedua test menyalin ekspektasi dari `QuranEditionsTest.surahWithEditionViaRepositorySetsSourceProvider`
(`QuranEditionsTest.kt:158-186`) — tetapi test itu memakai fixture **surah 1** (ayat 1 =
Bismillah: "Dengan menyebut nama Allah." / "In the name of Allah, Most Gracious, Most
Merciful."), sementara kedua test G2-D ini memakai fixture **surah 18 ayat 1** ("Alhamdu
lillah": ID "Segala puji bagi Allah.", EN Yusuf Ali "Praise be to Allah, the Cherisher and
Sustainer of the worlds.").

1. `QuranViewModelTest.selectEditionPersistsIdAndReloadsDetailWithEdition` (`:201`,
   `ComparisonFailure`: expected `<[Dengan menyebut nama] Allah.>` but was `<[Segala puji
   bagi] Allah.>`): memilih edisi Inggris hanya mengganti slot EN — slot ID tetap edisi
   bawaan Indonesia (`QuranFallbackApi.surahWithEdition`, `:86-113`, KDoc + kode). Nilai
   aktual di log CI ("Segala puji bagi Allah.") persis isi berkas `ind-indonesianislam.json`
   yang di-seed fixture. Koreksi: ekspektasi → `"Segala puji bagi Allah."` — assertion ini
   kini justru membuktikan kontrak "hanya slot bahasa yang dipilih yang diganti"
   (slot EN sudah dibuktikan berubah oleh `waitUntil` di test yang sama).
2. `NusantaraAndUtilitiesUiTest.quranEditionPickerSelectsTranslationAndKeepsItAcrossSurahs`
   (`:649`, `AssertionError` tanpa pesan — `waitUntilNodes` mengembalikan node terakhir
   tanpa throw bila predikat tak terpenuhi): jarum "Most Gracious, Most Merciful" tidak ada
   di fixture mana pun (grep: hanya muncul di 4 baris test ini + fixture surah 1).
   Koreksi: keempat kemunculan diganti teks Yusuf Ali fixture
   ("Praise be to Allah, the Cherisher and Sustainer of the worlds."), diekstrak ke
   `val yusufAliText` lokal agar baris tetap ≤120 kolom (ktlint).

**Bukti eksekusi jalur produksi nyata** (`/tmp/kotlinc-proof-fix1/`, log `kotlinc3.log`):
`kotlin-compiler-embeddable-2.2.10` + plugin serialisasi 2.2.10 (pasangan cocok — plugin
2.2.10 + compiler 2.2.21 crash `ClassCastException` di `FirSerializationPluginClassChecker`;
tanpa plugin, `QuranEditionDto` gagal `Serializer ... not found`) mengompilasi 21 berkas
main G2-D + harness `Main.kt` (exit 0, 0 error) lalu menjalankan
`QuranFallbackApi.surahWithEdition(18, yusufAli)` ASLI dengan data fixture verbatim
(cache `ApiCache` in-memory yang di-seed):
`translationId = <Segala puji bagi Allah.>` dan
`translationEn = <Praise be to Allah, the Cherisher and Sustainer of the worlds.>` —
**PASS baru**; kontrol negatif: ekspektasi lama ID cocok? false, EN cocok? false —
**PASS negatif**. (Catatan: eksekusi test Robolectric/Compose sendiri tetap tidak mungkin
standalone — butuh hampir seluruh aplikasi; CI adalah verdict, target TOTAL=819.)

**Berkas fix #1:** `QuranViewModelTest.kt` (1 assertion + komentar bukti), 
`NusantaraAndUtilitiesUiTest.kt` (4 jarum → `yusufAliText` lokal + komentar bukti),
laporan ini (§3.3 + §8). Registry 197, @Test 819, strings 1451/1451 — semua tetap.
Validasi: **ktlint 0** (2 berkas diubah), **check-secrets OK**. Tidak ada test
dilemahkan/dihapus/@Ignore; tidak ada ekspektasi test lama diubah; tidak ada kode
produksi disentuh.

## 9. Fix #2 — kartu ayat di bawah lipatan setelah pemilih mengembang (CI d7777c21 MERAH, TOTAL=819 FAILURES=1)

**Verdict CI:** unit-tests run 47483864919 + android-ci run 47479275194 — kompilasi main +
test lolos penuh (0 `e: file://`), check-secrets OK, gateway + instrumented hijau.
818/819 lolos; tidak ada test lama gagal. **Fix #1 berhasil separuh:**
`QuranViewModelTest.selectEditionPersistsIdAndReloadsDetailWithEdition` kini LOLOS.

**Satu gagal tersisa:** `NusantaraAndUtilitiesUiTest.quranEditionPickerSelectsTranslationAndKeepsItAcrossSurahs`
(`AssertionError` di `:654` — titik assertion yang SAMA dengan `:649` di head
sebelumnya, cek pertama setelah klik chip Yusuf Ali; dua head berturut-turut,
dua jarum berbeda, titik gagal sama).

**Akar masalah: kartu ayat terdorong ke bawah lipatan — BUKAN reload gagal dan
BUKAN jarum.** Bukti (semua dibaca dari kode):

1. **Reload terbukti jalan** — `QuranViewModelTest` (level ViewModel, fixture dan
   repository yang sama persis) LOLOS; bukti kotlinc fix #1 menjalankan
   `QuranFallbackApi.surahWithEdition(18, yusufAli)` ASLI dan mengembalikan teks
   Yusuf Ali. Jalur produksi tidak disentuh fix ini.
2. **Jarum terbukti bukan masalah** — jarum fix #1 adalah teks verbatim dari
   fixture (`VerseCard` menampilkannya dalam satu `Text`, `QuranScreen.kt:577-580`;
   `hasTextContaining` mencocokkan substring per node). Dua jarum berbeda gagal
   di titik yang sama.
3. **Hitungan layout dari kode** (viewport test `w360dp-h640dp`, density 1.0,
   `spacing.md = 16.dp`, top bar scaffold ±64dp → viewport LazyColumn ±576dp):
   pemilih mengembang = 15 chip × ±32dp (±480dp, satu chip per baris — label
   "EN • Author eng_abdullahyusufal" ±31 karakter ≈ 200dp+ di lebar konten
   ±296dp) + baris judul + catatan + teks edisi aktif + padding ≈ ±645dp;
   kartu kepala detail ±140dp. Posisi atas kartu ayat ≈ 16 + 140 + 16 + 645 + 16
   ≈ **±833dp — ±257dp di bawah lipatan**. LazyColumn tanpa `beyondBounds`
   hanya mengomposisi item di viewport, jadi node teks ayat tidak ada di tree
   semantik dan `waitUntilNodes { hasTextContaining(...) }` tidak pernah
   terpenuhi. Sebelum pemilih mengembang, ayat di ±323dp (terlihat — itulah
   kenapa assertion `:640` lolos). Chip Yusuf Ali sendiri baris ke-8 pemilih
   (±490dp, masih terlihat — itulah kenapa wait chip lolos).
4. **Perilaku `waitUntilNodes` menguatkan ini** — ia mengembalikan node terakhir
   tanpa throw bila predikat tak terpenuhi, jadi kegagalan tampil sebagai
   `AssertionError` tanpa pesan di `assertTrue` berikutnya.

**Perbaikan (hanya test, 1 berkas):** `NusantaraAndUtilitiesUiTest.kt`
(test `quranEditionPickerSelectsTranslationAndKeepsItAcrossSurahs`):

1. **Guard edisi aktif** — setelah klik chip, tunggu teks
   "Active edition: EN • Author eng_abdullahyusufal"
   (`quran_editions_active_fmt` EN + `edition.language.uppercase()` +
   `edition.author` fixture). Teks ini muncul di pembaruan state yang SAMA
   dengan detail baru (`selectEdition` onSuccess), jadi guard yang lolos
   membuktikan klik chip + `selectEdition` jalan di UI — dan bila guard yang
   gagal, CI berikutnya langsung menunjukkan klik/reload yang bermasalah,
   bukan lipatan.
2. **Gulir dulu, baru assert** — `scrollUntilPredicate(activity, stepPx = 200f)`
   sampai `quran_copy_1` ada (langkah 200f — pelajaran G1-B: langkah 900f
   melompati seksi pada density 1.0), lalu `waitUntilNodes` untuk
   `yusufAliText`. Pola yang sama dengan test sekolah di berkas yang sama dan
   fix #1 G1-B. Jarum dan assertion TIDAK dilemahkan (jarum penuh yang sama).
3. **Cek buka-ulang yang sama** — pemilih masih mengembang setelah kembali
   (`rememberSaveable`), jadi kartu ayat kembali di bawah lipatan; gulir dulu
   dengan pola yang sama sebelum assert.

**Berkas fix #2:** `NusantaraAndUtilitiesUiTest.kt` (+31/−6, hanya metode test
ini) + laporan ini (§9). Registry 197, @Test 819, strings 1451/1451 — semua
tetap. Tidak ada kode produksi disentuh; tidak ada test dilemahkan/dihapus/
@Ignore. Validasi: **ktlint 0** (1 berkas diubah), **check-secrets OK**;
tanda tangan helper yang dipakai diverifikasi dari kode
(`scrollUntilPredicate(activity, stepPx, predicate)`, `assertNotNull`
ter-import). **Catatan jujur:** eksekusi test Robolectric/Compose tetap tidak
mungkin standalone (butuh hampir seluruh aplikasi; eksekusi Gradle lokal
diketahui tidak andal) — **CI adalah verdict, target TOTAL=819**. Bila CI
hijau, hipotesis lipatan terkonfirmasi end-to-end; bila guard edisi aktif yang
gagal, akar masalah ada di klik/reload dan harus diselidiki ulang dari situ.
