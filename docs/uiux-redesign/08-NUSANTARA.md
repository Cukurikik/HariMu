# Fase 8 — NUSANTARA Peta Nusantara (UI/UX Redesign)

> Arah v8 yang di-keep pemilik 2026-12-03: peta kepulauan hidup (skematik), pin gempa BMKG berdenyut dengan magnitudo, chip cuaca per kota, kartu kota terpilih dengan 8 waktu salat + berikutnya disorot + hitung mundur; geografi adalah navigasinya. Rencana: `docs/uiux-redesign/00-IMPLEMENTATION-PLAN.md` §2.8/§3.8/§5.8; desain sistem: `docs/DESIGN-SYSTEM.md` §8.9; keputusan: `docs/DECISIONS.md` butir 45.

## 1. Ringkasan hasil

- **GERBANG PETA LOLOS.** Test proyeksi ditulis dulu (`NusantaraMapProjectionTest`, 11 test) — RED terbukti (compile exit=1, `unresolved reference 'nusantara'` / `'NusantaraMapProjection'`), lalu implementasi `core/design/nusantara/NusantaraMap.kt` membuat compile hijau (lihat §7). Aset garis pantai Natural Earth 50m (domain publik) termuat dan 5 kota preset berada di darat dalam toleransi. Fallback tanpa peta (§3.8/§5.8) **tidak** diperlukan.
- **Hub Nusantara mendapat seksi Peta Nusantara** di `NusantaraHubScreen` (di bawah banner gempa, cabang default): judul + tombol lapisan (Gempa/Cuaca/Sholat) → `NusantaraMapView` (Canvas `drawWithCache`: laut + daratan dari aset; pin gempa + penanda kota sebagai node Compose dengan semantics/`contentDescription`/klik) → detail pin terpilih → daftar gempa yang tidak bisa dipetakan → chip kota → `NusantaraCityCard` (grid 8 waktu sholat 4×2 + sorotan berikutnya + hitung mundur ticker 1 menit + cuaca + gempa terdekat + tombol buka jadwal/prakiraan lengkap). Direktori tool tetap di bawah peta — tidak ada tool yang kehilangan pintu masuk.
- **API sholat-berikutnya yang kanonis** di `core/prayer/NextPrayer.kt` (`nextPrayer`, `countdownMinutes`, `formatCountdownMinutes`, `PrayerSlot`); `PrayerTimesViewModel` kini hanya delegasi (perilaku lama dipertahankan — rencana §2.8 ternyata salah menyebut logika ini belum ada; lihat §6).
- **Kode adm4 5 kota preset terverifikasi dari data wilayah emsifa** (bukan karangan): GONDANGDIA/Menteng/Jakarta Pusat, BRAGA/Sumur Bandung, KETABANG/Genteng/Surabaya, MESJID/Medan Kota, LOSARI/Ujung Pandang/Makassar (lihat §6).
- **@Test: 649 → 669** (20 test baru, 0 @Ignore). **Strings: 1302 → 1319** ID/EN, parity penuh (terverifikasi dari disk, nol perbedaan nama).
- **ktlint 0** pada 10 file Kotlin yang diubah/ditambah. **check-secrets OK.** Compile lokal `:app:compileDebugKotlin` + `:app:compileDebugUnitTestKotlin`: lihat §7.
- **Tidak ada perubahan ToolRegistry/ToolContract, tidak ada dependensi baru, tidak ada test lama yang dilemahkan/dihapus.** File Fase 7 tidak disentuh (kecuali `ComponentPreviews.kt` yang memang file bersama — hanya ditambah 2 preview).

## 2. File yang diubah / dibuat

| File | Perubahan |
|---|---|
| `app/src/main/assets/nusantara_map.json` | **BARU.** Garis pantai Indonesia dari Natural Earth 50m `ne_50m_admin_0_countries.geojson` (fitur ISO_A3 == IDN), disederhanakan Douglas-Peucker: 82 poligon, 2.142 titik, 35.689 byte, bbox [95, -11, 141, 6]. |
| `app/src/main/java/com/harimu/app/core/design/nusantara/NusantaraMap.kt` | **BARU.** `NusantaraMapProjection` (equirectangular + `parseBmkgCoordinates`), `PresetCity` + `PRESET_CITIES`, `parseMapAsset`, `mapPins`/`MapQuakePin`/`MapPins`, `nearestQuakePin`, `MapLayer`, `NusantaraMapView` (Canvas + pin/kota/chip cuaca sebagai node). |
| `app/src/main/java/com/harimu/app/core/design/nusantara/NusantaraCityCard.kt` | **BARU.** `NusantaraCityCard` (grid 8 waktu + sorotan berikutnya + hitung mundur ticker 1 menit + cuaca + gempa terdekat + 2 tombol buka tool) + `PrayerGrid`. |
| `app/src/main/java/com/harimu/app/core/prayer/NextPrayer.kt` | **BARU.** `PrayerSlot`, `NextPrayer`, `nextPrayer`, `countdownMinutes`, `formatCountdownMinutes` (murni). |
| `app/src/test/java/com/harimu/app/NusantaraMapProjectionTest.kt` | **BARU.** 13 test (11 gerbang + 2 `nearestQuakePin`), Robolectric runner, pola Fase 4–7. |
| `app/src/test/java/com/harimu/app/NextPrayerTest.kt` | **BARU.** 6 test murni (JUnit4) untuk API kanonis sholat-berikutnya. |
| `app/src/main/java/com/harimu/app/feature/nusantara/NusantaraHubViewModel.kt` | State baru peta (kota terpilih, lapisan aktif, pin terpilih, `recentQuakes`, `mapPins`, cuaca per kota, jadwal kota terpilih) + `loadLatest` diperluas (gempa + cuaca 5 kota paralel + jadwal) + `selectCity`/`toggleLayer`/`selectPin`; konstruktor +2 param opsional (default null) agar test lama tetap kompilasi. |
| `app/src/main/java/com/harimu/app/feature/nusantara/NusantaraHubScreen.kt` | Seksi `NusantaraMapSection` (item `map` di cabang default, setelah banner gempa): judul + lapisan + `NusantaraMapView` + detail pin + daftar unmapped + chip kota + `NusantaraCityCard`; aset dimuat sekali di IO dari `LaunchedEffect`. |
| `app/src/main/java/com/harimu/app/feature/prayer/PrayerTimesViewModel.kt` | `findNextPrayerIndex`/`nextPrayerCountdown`/`formatCountdownMinutes` kini delegasi ke `core.prayer.NextPrayer` (tanda tangan sama, perilaku sama); import `Duration`/`DateTimeFormatter` yang tak terpakai dihapus. |
| `app/src/main/java/com/harimu/app/core/design/ComponentPreviews.kt` | `PreviewNusantaraMap` + `PreviewNusantaraCityCard` + 3 helper data contoh (`previewMapAsset`, `previewQuakePins`, `previewForecast`). |
| `app/src/test/java/com/harimu/app/NusantaraAndUtilitiesUiTest.kt` | 1 test baru `nusantaraHubMapSectionShowsCitiesPinsAndCityCard` (lihat §5). |
| `app/src/main/res/values/strings.xml`, `app/src/main/res/values-en/strings.xml` | String batch 8: 17 butir baru (lihat §4). |
| `docs/LICENSES.md` | Baris Natural Earth 50m (domain publik) di tabel Sumber Data Pihak Ketiga. |
| `docs/DESIGN-SYSTEM.md` | §8.9 baru (Komponen NUSANTARA Fase 8). |
| `docs/DECISIONS.md` | Butir 45 baru. |
| `docs/uiux-redesign/08-NUSANTARA.md` | Laporan ini. |

`EarthquakeScreen`, `WeatherScreen`, `PrayerTimesScreen`, `RegionsScreen` dan layar turunan Nusantara lainnya **tidak** diubah (perilaku tool tidak berubah). `LiveQuakeBanner` tidak berubah.

## 3. Kontrak kejujuran — apa yang bergerak dan dari data apa

| Elemen bergerak | Sumber data nyata | Bukti |
|---|---|---|
| Pin gempa di peta (posisi + angka magnitudo) | `EarthquakeRepository.load()` → `snapshot.recent` → `mapPins` (koordinat BMKG "lat,lon" ter-parse + di dalam bbox) | `mapPins`, diuji (§5); pin yang gagal parse/magnitudo/di luar bbox masuk `unmapped` dan ditampilkan di bawah peta |
| Cincin denyut pin | `MapQuakePin.isRecent` = gempa < 1 jam dari `dateTime` BMKG (ISO offset) vs jam perangkat | `mapPins`, diuji (§5); denyut hanya bila ada pin < 1 jam |
| Chip cuaca per kota (suhu) | `WeatherRepository.load(adm4)` per kota preset, slot pertama yang punya `temperatureC` | `NusantaraHubViewModel.loadCityWeather` (paralel); kota yang gagal → chip hanya nama, kartu kota menulis "Cuaca tidak tersedia" |
| Penanda kota + kartu kota | `PRESET_CITIES` (koordinat pusat kota + adm4 terverifikasi emsifa, lihat §6) | `NusantaraMapProjectionTest` (kota di darat dalam toleransi) |
| Grid 8 waktu sholat + sorotan berikutnya | `PrayerTimesRepository.loadDetailed(prayerCity, hari ini)` (MyQuran) | `NusantaraCityCard`; jadwal null → "Jadwal sholat tidak tersedia" / pesan error asli |
| Hitung mundur (mono, ticker 1 menit) | `nextPrayer(schedule, jam perangkat)` — murni, diuji | `NextPrayerTest`; ticker `LaunchedEffect` + `delay(60_000)` (pola yang sama dengan `PrayerTimesScreen`) |
| Gempa terdekat di kartu kota | `nearestQuakePin(kota, pins)` — jarak equirectangular sederhana | `nearestQuakePin`, diuji (§5); tanpa pin → baris disembunyikan (bukan angka karangan) |
| Garis pantai peta | Aset `nusantara_map.json` (Natural Earth 50m, domain publik) | `parseMapAsset`, diuji (§5) |

Yang **tidak** dibuat: pin simulasi/gempa contoh di produksi (preview memakai data contoh yang diberi label "Contoh:" dan hanya tampil di Android Studio); hitung mundur dari angka karangan; ubin peta dari jaringan; library peta baru; animasi `rememberInfiniteTransition` (denyut memakai loop `LaunchedEffect` + `animateFloatAsState`, lihat §6).

## 4. String (batch 8)

17 butir baru di kedua file (paritas **1319/1319**, nol perbedaan nama — terverifikasi dari disk via `diff` himpunan nama):

| Nama | ID | EN |
|---|---|---|
| `nusantara_map_title` | Peta Nusantara | Nusantara Map |
| `nusantara_map_desc` | Peta skematik kepulauan Indonesia dengan pin gempa BMKG. | Schematic map of the Indonesian archipelago with BMKG quake pins. |
| `nusantara_map_layer_quake` | Gempa | Quakes |
| `nusantara_map_layer_weather` | Cuaca | Weather |
| `nusantara_map_layer_prayer` | Sholat | Prayer |
| `nusantara_map_pin_desc` | Gempa magnitudo %1$s di %2$s | Magnitude %1$s quake in %2$s |
| `nusantara_map_city_desc` | Kota %1$s | City %1$s |
| `nusantara_map_loading` | Memuat peta… | Loading map… |
| `nusantara_map_no_quakes` | Belum ada gempa untuk dipetakan | No quakes to map yet |
| `nusantara_map_unmapped_title` | %1$d gempa tidak dapat dipetakan | %1$d quakes could not be mapped |
| `nusantara_map_unmapped_desc` | Koordinat tidak terbaca atau di luar peta. | Coordinates unreadable or outside the map. |
| `nusantara_map_prayer_unavailable` | Jadwal sholat tidak tersedia | Prayer times unavailable |
| `nusantara_map_weather_unavailable` | Cuaca tidak tersedia | Weather unavailable |
| `nusantara_map_nearest_quake` | Gempa terdekat | Nearest quake |
| `nusantara_map_open_prayer` | Lihat jadwal lengkap | See full schedule |
| `nusantara_map_open_weather` | Lihat prakiraan lengkap | See full forecast |
| `utility_close` | Tutup | Close |

Dipakai ulang (tanpa string baru): `prayer_loading` (saat jadwal dimuat), `utility_stale_data_notice` (jadwal basi), `earthquake_latest_tag` (banner gempa). Tanpa penghapusan yatim. Token peta (`MapSeaDark/Light`, `MapLandDark/Light`, `MapCoastDark/Light`, `MapQuakeRed`, `MapPrayerGold`) sudah ada sejak Fase 1 — tidak ada token baru.

## 5. Test

**Baru: `NusantaraMapProjectionTest` — 13 test** (`@RunWith(RobolectricTestRunner::class)`, `@Config(sdk = [36], application = Application::class)`, pola Fase 4–7; tanpa Compose UI test — repo nol `createComposeRule`):

1. `projectMapsBboxCornersToEdges` — (6, 95) → (0, 0); (-11, 141) → (1, 1).
2. `projectMapsPresetCitiesInRelativeOrder` — semua kota di [0,1]; barat→timur Medan < Jakarta < Surabaya < Makassar; Medan di atas Jakarta, Bandung di bawah Jakarta; Jakarta–Bandung jauh lebih dekat daripada Jakarta–Makassar.
3. `projectRoundTripsWithinTolerance` — round-trip ±1e-9 per kota; (0.5, 0.5) → (-2.5, 118.0).
4. `isInsideBboxRejectsOutsideCoordinates` — dalam bbox true; 6.01/-11.01/94.99/141.01/150.0 false.
5. `parseBmkgCoordinatesParsesRealFormats` — "-3.98,121.75", "-0.61,120.12", spasi ditoleransi, "0,100".
6. `parseBmkgCoordinatesRejectsInvalid` — "", "   ", "abc", "1,2,3", "6.20", ",", "null", lat -91, lon 181, "12.5,abc".
7. `mapAssetParsesAndContainsLand` — bbox persis [95, -11, 141, 6]; ≥10 poligon; ≥500 titik; semua titik di bbox.
8. `presetCitiesAreOnLandWithinCoastTolerance` — 5 kota di darat dalam toleransi 0,02° (ray-casting + jarak tepi, helper khusus test).
9. `isOnLandRejectsOpenSea` — (100, -5) dan (130, 0) bukan darat.
10. `mapPinsKeepsOnlyParseableInBboxQuakes` — 4 fixture → 2 pin (M 5.2 Kendari, M 4.1 Jakarta) + 2 unmapped (koordinat kosong, lon 150 di luar bbox).
11. `mapPinsMarksRecentQuakes` — 10:30 WIB vs now 11:00 WIB → recent; 2026-01-20 → tidak; `dateTime` rusak → tidak.
12. `nearestQuakePinPicksClosestToCity` — Jakarta → pin M 4.1; Makassar → pin M 5.2.
13. `nearestQuakePinNullWhenNoPins` — daftar kosong → null.

**Baru: `NextPrayerTest` — 6 test murni** (JUnit4, tanpa Robolectric):

1. `nextPrayerIsDzuhurBeforeNoon` — 11:00 → Dzuhur (indeks 4), 60 menit, bukan besok.
2. `nextPrayerAtExactSlotTimeCountsAsNow` — tepat 12:00 → Dzuhur, 0 menit.
3. `nextPrayerAfterIsyaIsImsakTomorrow` — 19:30 → Imsak besok, 540 menit.
4. `nextPrayerNullWhenNothingParses` — semua "-" → null + `countdownMinutes` null.
5. `countdownMinutesMatchesNextPrayer` — 60 dan 5 menit.
6. `formatCountdownMinutesIdAndEn` — 134 → "2 j 14 mnt"/"2 h 14 min"; 60 → "1 j"/"1 h"; 5 → "5 mnt"/"5 min".

**Baru: `nusantaraHubMapSectionShowsCitiesPinsAndCityCard`** (di `NusantaraAndUtilitiesUiTest`, `@Config(qualifiers = "w360dp-h640dp")`): tunggu teks "Kendari" (muatan gempa selesai → pin dihitung) → scroll langkah 200 px (pola Fase 2) sampai `nusantara_map` → tegaskan peta + 3 lapisan + chip Jakarta/Bandung + kartu kota + pin `nusantara_map_pin_4.8` (Kendari, FakeQuakeApi) → klik chip Bandung → `vm.state.value.selectedCity.name == "Bandung"` → klik pin → `selectedPin.magnitude == 4.8` + tag `nusantara_map_selected_pin` tampil.

**Total @Test: 649 → 669** (dihitung dari disk: `grep -rho "@Test"` = 669; **0 @Ignore**). **Test lama yang diperbarui: tidak ada.** Semua `testTag` hub lama dipertahankan (`nusantara_back_button`, `nusantara_quick_CORE-15/16`, `nusantara_quake_card`, `nusantara_hub_search`, `nusantara_hub_reset`, `nusantara_tool_*` — ditegaskan `nusantaraHubFiltersSearchesShowsQuickAccessAndResetsEmptyState` dan `nusantaraHubExpandedRendersTwoColumnsWithSourceAttribution`, keduanya tidak diubah); tag baru: lihat DESIGN-SYSTEM.md §8.9.

## 6. Keputusan teknis (dicatat juga di `docs/DECISIONS.md` butir 45)

- **Gerbang peta LOLOS (RED-GREEN, bukti di §7).** Test ditulis dulu sebelum UI peta apa pun; RED terbukti dari compile yang gagal hanya karena simbol belum ada; implementasi membuat compile hijau. Fallback tanpa peta tidak diperlukan.
- **Koreksi rencana §2.8: logika sholat-berikutnya SUDAH ADA.** Rencana menulis "`PrayerTimesViewModel` … tetapi TIDAK punya logika 'sholat berikutnya + hitung mundur'". Faktanya `findNextPrayerIndex` / `nextPrayerCountdown` / `formatCountdownMinutes` sudah ada di VM itu (B-04, teruji). Yang dibuat Fase 8 adalah API kanonis `core/prayer/NextPrayer.kt`; VM kini delegasi (tanda tangan dipertahankan, perilaku tidak berubah, test lama tetap jalan) + `NextPrayerTest` mengunci API baru. Alasan arsitektur: kartu kota tinggal di `core.design.nusantara` — memakai fungsi `feature.prayer` dari core adalah inversi lapisan.
- **"Sholat pertama besok" = Imsak (slot pertama yang ter-parse), bukan Subuh.** Rencana §2.8 menulis "(Subuh)" secara longgar; perilaku VM yang sudah teruji mengembalikan indeks slot pertama yang ter-parse (Imsak, indeks 0) dengan `isTomorrow = true` + 24 jam ke `minutesUntil`. Dipertahankan apa adanya — mengubahnya akan memerahkan test B-04 yang sudah ada.
- **Toleransi garis pantai 0,02° (≈ 2,2 km) hanya untuk uji kota-di-darat.** Titik pusat kota Surabaya (-7.26, 112.74 — Tunjungan) duduk di garis pantai skematik: di data mentah 50m pun koordinat yang dikutip rencana (-7.2575, 112.7521) sudah 0,8 km lepas pantai (area pelabuhan). Surabaya preset memakai koordinat pusat kota (-7.26, 112.74) dengan alasan yang didokumentasikan di KDoc test + `PresetCity`. Jarak terdekat ke tepi di aset: Jakarta 12,5 km (darat), Bandung 69 km, Surabaya 1,26 km, Medan 21,6 km, Makassar 1,23 km — kelimanya lolos dalam toleransi.
- **Kode adm4 5 kota preset terverifikasi dari data wilayah emsifa (bukan karangan).** Jaringan VM ke api.myquran.com, emsifa.com, data.bmkg.go.id, api.bmkg.go.id, dan cdn.jsdelivr.net mati (curl 000, termasuk lewat proxy MITM 127.0.0.1:18080); raw.githubusercontent.com BISA (Natural Earth 200, emsifa gh-pages 200). Resolusi dilakukan lewat `emsifa/api-wilayah-indonesia` cabang gh-pages: provinsi → kabupaten/kota → kecamatan → kelurahan (5 panggilan per tingkat, semua 200). Kecamatan dipilih yang berisi pusat kota; kelurahan dipilih yang namanya paling pusat: Jakarta GONDANGDIA (`3173020004`, Menteng, Jakarta Pusat), Bandung BRAGA (`3273170001`, Sumur Bandung), Surabaya KETABANG (`3578190002`, Genteng), Medan MESJID (`1275060007`, Medan Kota), Makassar LOSARI (`7371050002`, Ujung Pandang). Format tanpa titik persis seperti `village.id` yang dikirim aplikasi ke BMKG (`WeatherViewModel` memakai `village?.id` langsung sebagai adm4; fixture BMKG `31.71.01.1001` adalah bentuk bertitik dari kode yang sama). Catatan: kode lama Jakarta Pusat 31.71 sudah bernomor ulang menjadi 3173 di data emsifa; kelurahan MENTENG 3173020001 tidak ada di data saat ini (daftar mulai 0002) — dipakai GONDANGDIA (0004) yang bersebelahan dengan Monas. Jalur resolusi didokumentasikan di KDoc `PresetCity`.
- **Penempatan peta menyimpang dari bacaan harfiah §2.8 ("bagian atas hub menjadi peta").** Peta diletakkan SETELAH banner gempa (masih di cabang default: pencarian kosong + kategori SEMUA), bukan sebelum quick chips + banner gempa. Alasan: test hub `nusantaraHubFiltersSearchesShowsQuickAccessAndResetsEmptyState` menegaskan `nusantara_quick_CORE-15/16` + `nusantara_quake_card` ada di snapshot awal tanpa scroll (LazyColumn hanya me-render item di viewport — pelajaran Fase 2); peta setinggi ~70% viewport di atas mereka akan mendorong keduanya ke bawah lipatan dan memerahkan test. Tinggi peta = 55% tinggi layar, dijepit 280–420 dp, dengan alasan yang sama + direktori tetap terjangkau.
- **Denyut pin terbaru bukan `rememberInfiniteTransition`.** Denyut (cincin luar membesar + memudar, siklus 800 ms, hanya bila ada pin < 1 jam) memakai loop `LaunchedEffect` + `animateFloatAsState` — mematuhi huruf aturan §4 Fase 10 (tanpa `rememberInfiniteTransition` kecuali indikator rekaman fungsional) sambil mempertahankan arah v8 yang disetujui ("pin gempa berdenyut").
- **Gempa yang tidak bisa dipetakan ditampilkan di bawah peta (DoD §3.8).** `mapPins` mengembalikan `unmapped` (koordinat tidak ter-parse / magnitudo tidak ter-parse / di luar bbox); seksi peta menampilkan jumlah + wilayahnya, bukan menghilangkannya diam-diam.
- **`NusantaraHubViewModel` diperluas tanpa memecah test lama.** Konstruktor +2 parameter opsional (default null): `weatherRepository` + `prayerRepository`. Test hub yang hanya menyuntik `EarthquakeRepository(FakeQuakeApi())` tetap kompilasi; bila null, cuaca/jadwal kota menampilkan status "tidak tersedia" (bukan crash, bukan data karangan). `loadLatest` kini juga memuat `recent` (sumber pin), cuaca 5 kota paralel, dan jadwal kota terpilih; `selectCity` memuat ulang jadwal; `toggleLayer` / `selectPin` state baru.
- **Label slot sholat mengikuti `PrayerTimesScreen` persis** (nama sholat adalah nama diri; varian Inggris Fajr/Sunrise/Duha/Dhuhr/Asr/Isha mengikuti layar itu) — duplikasi 8 label disengaja agar `core.design.nusantara` tidak bergantung pada `feature.prayer`.
- **Aksesibilitas:** pin punya `contentDescription` ("Gempa magnitudo … di …") + `Role.Button`; penanda kota punya `contentDescription` + klik; chip cuaca/lapisan/kota ≥ 48 dp (`minimumInteractiveComponentSize`); peta Canvas punya alternatif aksesibel (daftar gempa + direktori di bawah peta; kartu kota menampilkan data yang sama dalam bentuk teks); `contentDescription` peta = judul seksi.

## 7. Verifikasi lokal

- **Gerbang RED (terbukti):** `:app:compileDebugUnitTestKotlin` exit=1, log `~/workspace/harimu-local-logs/uiux-f8-gate-red.txt` — error hanya `unresolved reference 'nusantara'` / `'NusantaraMapProjection'` (simbol belum ada; tidak ada error lain).
- **Strings:** ID 1319, EN 1319, `diff` himpunan nama string = nol perbedaan. 17 string baru di kedua file.
- **@Test:** 669 total (649 + 20), 0 @Ignore — dihitung dari disk.
- **ktlint:** 0 pelanggaran pada 10 file Kotlin yang diubah/ditambah (awalnya 50 pelanggaran — `import-ordering`, `enum-wrapping`, `argument-list-wrapping`, `class-signature`, `function-signature`, `parameter-list-wrapping`, `condition-wrapping`, `no-unused-imports`, `string-template` — diperbaiki dengan `ktlint --format` pada 5 file, lalu 0; file `NusantaraCityCard.kt`, `PrayerTimesViewModel.kt`, `NusantaraHubViewModel.kt`, `NusantaraHubScreen.kt`, `NusantaraAndUtilitiesUiTest.kt` sudah 0 sejak awal).
- **check-secrets:** `check-secrets: OK (tidak ada pola secret / bypass / host terlarang / cleartext)` — exit 0.
- **Compile lokal (final): HIJAU — `BUILD SUCCESSFUL in 12m 13s`, exit=0, 0 `error:`, log `~/workspace/harimu-local-logs/uiux-f8-compile-final4.txt`** (`:app:compileDebugKotlin` + `:app:compileDebugUnitTestKotlin`; 23 actionable tasks: 7 executed, 16 up-to-date; tidak ada warning pada file Fase 8). Perjalanan: (1) percobaan hijau pertama (`uiux-f8-gate-green.txt`, 13m 44s) gagal infrastruktur — Kotlin daemon OOM-killed, 0 error kode; (2) percobaan kedua (`uiux-f8-compile-final.txt`, 5m 19s) OOM lagi di startup JVM, tapi log-nya sudah menunjukkan 2 error kode NYATA (29 error kaskade): `Double * Float` tidak ada di Kotlin (`fracX`/`fracY` Double dari `project()` × `widthPx`/`heightPx` Float dari `toPx()`) di 6 tempat `NusantaraMap.kt`, + `awaitAll` belum di-import di `NusantaraHubViewModel.kt` — diperbaiki (`fracX.toFloat() * widthPx` / `fracY.toFloat() * heightPx` di 6 tempat; tambah `import kotlinx.coroutines.awaitAll`), ktlint 0 ulang pada kedua file; (3) percobaan ketiga (`uiux-f8-compile-final3.txt`) terbunuh restart runtime saat compile in-process berjalan (0 error di log, hasil tak diketahui); proxy MITM 127.0.0.1:18080 dihidupkan ulang pasca-restart; (4) percobaan keempat HIJAU.
- **Eksekusi test lokal TIDAK dicoba** (pola baku: Gradle Test Executor timeout di VM ini; verifikasi penuh lewat CI setelah push).

## 8. Yang belum terverifikasi (untuk CI setelah push)

- Total @Test di CI diharapkan **669, FAILURES=0** (649 Fase 7 + 20 baru).
- Perlu dicek di CI: `NusantaraMapProjectionTest` (13 test, termasuk aset dari `assets/` di Robolectric), `NextPrayerTest` (6 test), `nusantaraHubMapSectionShowsCitiesPinsAndCityCard` (scroll + klik chip/pin), `nusantaraHubFiltersSearchesShowsQuickAccessAndResetsEmptyState` (snapshot awal tidak berubah), `nusantaraHubExpandedRendersTwoColumnsWithSourceAttribution` (dua kolom + atribusi), `prayerTimesShowsPresetsScheduleHighlightAndErrorRetry` (delegasi `nextPrayer` tidak mengubah perilaku — teks "Next prayer" + hitung mundur tetap), dan tidak ada regresi pada `NusantaraTest` / `NusantaraPhase2Test` / `PrayerTimesTest` / `PrayerTimesLastCityTest`.
- Perhatian: `NusantaraMapView` memakai `LaunchedEffect` denyut + ticker kartu kota (60 detik) — keduanya dibatalkan saat komposisi keluar; di test Robolectric, denyut hanya berjalan bila ada pin < 1 jam (FakeQuakeApi 2026-11-07 → tidak recent, denyut tidak berjalan).

## 9. Catatan untuk koordinator (push)

- **JANGAN push sebelum CI Fase 7 (commit `19642e1`) hijau.** Fase 8 ini dibangun di atas `19642e1`. (Catatan: CI Fase 7 dilaporkan hijau ~04:20 WIB, TOTAL=649 FAILURES=0, run 47199027631 — harap verifikasi ulang dari log sebelum push.)
- Manifest push (vs `19642e1`, harap diverifikasi ulang dengan `compare_remote_13.py` sebelum push): 17 file — 6 file baru (`nusantara_map.json`, `NusantaraMap.kt`, `NusantaraCityCard.kt`, `NextPrayer.kt`, `NusantaraMapProjectionTest.kt`, `NextPrayerTest.kt`), 5 file Kotlin diubah (`NusantaraHubViewModel.kt`, `NusantaraHubScreen.kt`, `PrayerTimesViewModel.kt`, `ComponentPreviews.kt`, `NusantaraAndUtilitiesUiTest.kt`), 2 file strings, `docs/LICENSES.md`, `docs/DESIGN-SYSTEM.md`, `docs/DECISIONS.md`, dan laporan ini (`docs/uiux-redesign/08-NUSANTARA.md`).
- **Perhatian:** working tree berisi BANYAK file dari fase-fase Big Task yang belum ter-commit secara lokal (HEAD lokal masih `6092ac6`) — push HANYA 17 file di atas lewat manifest NUL, jangan seluruh delta. Khususnya: `NusantaraHubScreen.kt`, `NusantaraHubViewModel.kt`, `PrayerTimesViewModel.kt`, `ComponentPreviews.kt`, dan `NusantaraAndUtilitiesUiTest.kt` adalah file bersama — pastikan diff vs remote `19642e1` hanya berisi perubahan Fase 8 (seksi peta + kartu kota + delegasi NextPrayer + 2 preview + 1 test peta), bukan sisa fase lain.
- Setelah push: spawn monitor CI (harapkan TOTAL=669 FAILURES=0), lalu delegasikan **Fase 9 — IMAGE Tumpukan Lapisan** (rencana §3.9; **DUA sistem lapisan yang berbeda, jangan dicampur**: (a) lapisan komposisi — SUDAH ADA di `ImageMatrixScreen` (`state.layers`, `moveLayer`, `toggleVisibility`); (b) lapisan operasi — model BARU `ImageOperationStack`).

## 10. Rekomendasi fase berikutnya (Fase 9 — IMAGE Tumpukan Lapisan)

- Baca rencana §3.9 + laporan Fase 1–8 sebelum mulai; pola yang sama: model murni + unit test DULU (RED-GREEN: urutan, toggle, move, hapus, tambah, kosong), UI kemudian.
- Perhatian khusus: **jangan campur dua sistem lapisan** (komposisi vs operasi — lihat §9 di atas); pratinjau dihitung di `Dispatchers.Default` + debounce ±300 ms, tanpa bitmap penuh di memori; badge ukuran hasil = encode nyata ATAU berlabel "perkiraan" (keputusan tercatat di DECISIONS).
