# G3-B — Peta Interaktif + Radar Cuaca + Data Penerbangan, LP-08/LP-09: CORE-31 "Radar Cuaca" + CORE-32 "Data Penerbangan"

> Item **kedua Gelombang 3** (LP-08 + LP-09 laporan kesenjangan fitur;
> F3-A-12/A-13). Implementasi selesai di disk 2026-12-07 ~04:30 WIB.
> **BELUM push** — koordinator memverifikasi + push. **BELUM ada verdict CI.**

## 1. Ringkasan

| | Sebelum | Sesudah |
|---|---|---|
| Registry | 204 tool | **206 tool** |
| Grup | 10 | **10** (tanpa grup baru — keduanya CORE) |
| Implementasi unik | 193 | **195** |
| @Test unit | 1011 | **1033** (+22) |
| strings ID / EN | 1592 / 1592 | **1616 / 1616** (+24 `map_*`, paritas persis) |
| Gateway vitest | 69 | **75** (+6, 2 rute baru) |
| Dependensi baru | — | **1: MapLibre Native Android `android-sdk-opengl:13.8.0`** (BSD-2-Clause) |

Dua tool baru berbagi **satu layar peta** (MapLibre Native Android + style
vector CARTO Voyager): **CORE-31 "Radar Cuaca"** (overlay raster RainViewer,
pemilih frame 10 menitan) dan **CORE-32 "Data Penerbangan"** (marker pesawat
live OpenSky + daftar pesawat). Keputusan owner yang membuka fase ini
(2026-12-07 03:34 WIB): **K5 = MapLibre Native Android + tile CARTO
(gratis)** — menjawab pertanyaan K5 yang tertunda sejak Fase 15.

## 2. Scope laporan vs brief — perbedaan yang dicatat

Laporan gap §P-3 + `03-FEATURE-OPPORTUNITIES.md` F3-A-12/A-13 +
`04-LARGE-PROJECTS.md` LP-08/LP-09 meminta: peta interaktif, radar cuaca,
data penerbangan; usaha sedang–besar.

Yang dikerjakan persis itu — plus keputusan scope yang dicatat:

- **Satu layar, dua layer — bukan dua layar.** Toggle layer
  (Radar | Penerbangan) di satu `MapScreen`; dua rute (`MAP_RADAR`,
  `MAP_FLIGHTS`) hanya memilih layer awal.
- **Tanpa tabel Room baru.** Data radar/penerbangan sesaat; Room tetap v9.
  Radar di-cache di memori 10 menit; penerbangan tidak di-cache (live).
- **Tanpa prakiraan nowcast di layar.** Data nowcast ada di respons
  RainViewer, belum ditampilkan — tindak lanjut.
- **Tanpa detail pesawat per ketukan, tanpa riwayat/lintasan.** Marker
  hanya label callsign; daftar menampilkan callsign + ketinggian +
  kecepatan.
- **Tanpa wrapper Compose pihak ketiga** (Ramani Maps dsb.) — `AndroidView`
  + `MapView` View-based adalah pola standar.
- **Peta skematik Nusantara Fase 8 (Canvas + Natural Earth) TETAP**,
  tidak dihapus.
- **Jalur kanonik dibalik per arah** (bukan dua-duanya gateway-dulu —
  lihat §5.4). Radar gateway-dulu → langsung; penerbangan langsung-dulu →
  gateway. Alasannya kuota, bukan selera — dibuktikan angka di §5.4.

## 3. GATE LISENSI — diputuskan dari sumber resmi sebelum menulis kode

### 3.1 MapLibre Native Android — LOLOS (BSD-2-Clause, komersial OK)

- Library `org.maplibre.gl:android-sdk-opengl:13.8.0`, PIN di
  `gradle/libs.versions.toml`. Rilis stabil terbaru saat implementasi:
  `android-v13.8.0` (2026-11-26, `maplibre-native-android`).
- **Varian OpenGL ES dipilih, bukan artefak default.** Sejak 13.0.0
  artefak default (`android-sdk`) memakai Vulkan; OpenGL ES pindah ke
  `android-sdk-opengl`. Varian OpenGL paling kompatibel dengan minSdk 26
  (manifest AAR minSdk 23; AAR 15,9 MB). JANGAN pakai baris tanggal
  "globe" (`2026.11.2-globe`) — jalur terpisah.
- Lisensi **BSD-2-Clause** terverifikasi di POM Maven Central.
  Dependensi transitif: android-sdk-geojson 6.0.1, gestures 0.0.4,
  turf 6.0.1, **okhttp 4.12.0 (sama persis dengan versi repo — tanpa
  konflik)**, timber 5.0.1.
- API yang dipakai terverifikasi via `javap` dari AAR (bukan dari
  ingatan): `MapLibre.getInstance`, `MapView`, `getMapAsync`, lifecycle
  `onCreate/onStart/onResume/onPause/onStop/onDestroy/
  onSaveInstanceState`, `MapLibreMap.setStyle(String, OnStyleLoaded)`,
  `Style.addSource/addLayer/getSourceAs/removeSource/removeLayer`,
  `TileSet(String, String...)`, `RasterSource`, `GeoJsonSource` +
  `setGeoJson`, `RasterLayer`/`SymbolLayer`, `PropertyFactory.*`,
  `Expression.get`, `CameraUpdateFactory.newLatLngZoom/newLatLngBounds`,
  `LatLngBounds.Builder`, `UiSettings.setAttributionEnabled`,
  `MapView.OnDidFailLoadingMapListener`, `Feature.fromGeometry` +
  `addStringProperty`, `FeatureCollection.fromFeatures`,
  `Point.fromLngLat(lng, lat)` (lng dulu).

### 3.2 Tile CARTO + data OSM — LOLOS (kunci gratis, atribusi wajib)

- Style vector CARTO Voyager
  (`basemaps.cartocdn.com/gl/voyager-gl-style/style.json?key=...`).
  **JANGAN pakai `tile.openstreetmap.org` langsung** — OSM melarang heavy
  use oleh aplikasi yang didistribusikan (bisa diblokir tanpa
  pemberitahuan).
- Kunci CARTO gratis (tanpa akun/kartu, diminta via email ke
  `support-basemaps@carto.com` / `https://carto.com/basemaps/apikey/`);
  raster tidak dilayani tanpa kunci sejak 25 Sep 2026.
- **Kunci TIDAK pernah masuk repo.** Disimpan di `local.properties`
  (gitignored, `.gitignore:7`) sebagai `CARTO_API_KEY`, dibaca lewat
  `BuildConfig` (buildConfigField di `app/build.gradle.kts`, pola
  keystore.properties); default kosong → peta menampilkan notice CARTO
  (perilaku terdokumentasikan, bukan bug). **CI butuh GitHub secret
  `CARTO_API_KEY` yang diinjeksikan ke `local.properties` saat build**
  (langkah workflow diurus parent terpisah — push-files tidak bisa
  menyentuh `.github/workflows/*`).
- Atribusi `© OpenStreetMap contributors © CARTO` selalu terlihat
  (`uiSettings.isAttributionEnabled` tidak pernah dimatikan).

### 3.3 RainViewer — LOLOS BERSYARAT (bukan komersial bervolume tinggi)

- Gratis personal/pendidikan/komunitas kecil, **BUKAN untuk komersial
  bervolume tinggi**, tanpa SLA; atribusi wajib "Weather data by
  RainViewer" + link (ditampilkan di footer layar peta).
- Verifikasi live 2026-12-07 ~03:39 WIB: `GET
  api.rainviewer.com/public/weather-maps.json` → 200,
  `{"version":"2.0","generated":1796589322,"host":"https://tilecache.rainviewer.com","radar":{"past":[13 frame, langkah 10 menit],"nowcast":[]}}`.
  Template tile resmi
  `{host}{path}/{size}/{z}/{x}/{y}/{color}/{options}.png` (size 256/512,
  zoom maks 7, color 2 = Universal Blue, options `1_1`).
- **Risiko tercatat (pola K4):** K1 (owner, 2026-12-01) HariMu komersial
  — pemakaian RainViewer di produk komersial bervolume tinggi tidak
  tercakup lisensi gratis ini; keputusan owner (langganan/izin/ganti
  provider) menyusul. Lihat DECISIONS 63.

### 3.4 OpenSky Network — RISIKO TERCATAT (butuh perjanjian tertulis bila komersial)

- Syarat: riset/non-komersial; **pemakaian komersial/operasional di
  produk live butuh perjanjian tertulis** — risiko tercatat yang sama
  (K1 komersial). K2 (paid keys untuk Berita/Kualitas Udara) MASIH
  TERBUKA dan TIDAK disentuh fase ini.
- Verifikasi live 2026-12-07 ~03:39 WIB: `GET
  opensky-network.org/api/states/all?lamin=-11&lomin=95&lamax=6&lomax=141`
  → 200, pesawat live (callsign verbatim: TGW584, BTK6724, IGO1027,
  THY23, SIA623, SIA246). Urutan state vector terkonfirmasi (17 field,
  `[icao24, callsign, origin_country, time_position, last_contact,
  longitude, latitude, baro_altitude, on_ground, velocity, true_track,
  vertical_rate, sensors, geo_altitude, squawk, spi, position_source]`);
  null dimungkinkan.
- Kredit: anonim 400/hari, akun OAuth2 gratis (Basic Auth tidak lagi
  diterima) 4.000/hari; biaya `/states/all` per luas bbox: ≤25 sq°=1,
  25–100=2, 100–400=3, >400=4. **Bbox Indonesia (lat −11..6, lon
  95..141) = 782 sq° = 4 kredit/panggilan → 100 panggilan/hari
  anonim.**

### 3.5 Ikon — terverifikasi di AAR

`Map`, `Flight`, `Radar`, `Cloud`, `Layers`, `Navigation`, `MyLocation`,
`Public`, `Satellite`, `Thunderstorm` — semua ada di
material-icons-extended 1.7.8. Dipakai: `Icons.Filled.Radar` (CORE-31),
`Icons.Filled.Flight` (CORE-32).

## 4. Sudah ada vs benar-benar baru (bukti kode)

- **Peta interaktif BENAR-BENAR baru.** Grep `maplibre|MapView|MapLibre`
  di `app/src/main` sebelum fase ini: nihil. Tidak ada library peta,
  tidak ada layar peta, tidak ada tool radar/penerbangan di repo.
- **Yang sudah ada dan dipakai ulang:** pola rantai
  gateway → langsung + `OverrideFunction` + consent gateway
  (`AiCloudTools.kt`, G2-A/G2-F/G2-H); `UploadConsentDialog` + kartu
  consent inline (PdfStudio/UniversalConverter); `UtilityQuickChips`,
  `UtilityErrorCard`, `UtilityEmptyState`; `NetworkPolicy` throttle
  (throttle `opensky-network.org` 400/hari sudah ada sebelum fase ini);
  `ProviderChain`/`ProviderHealthRecorder`; pola `suspend fun …Now()`
  (FinanceViewModel); `ToolGroup.entries` di Home/Katalog/Favorit.
- **ID tool CORE-31/CORE-32** mengikuti urutan CORE terakhir CORE-30
  (G2-H). EngineLabel: CORE-31 "CL" (jalur kanonik gateway), CORE-32
  "REST" (jalur kanonik langsung).

## 5. Yang dikerjakan

### 5.1 Model + URL (`core/map/MapData.kt`, 190 baris)

- `MapLayer` (RADAR/FLIGHTS), `RadarFrame`/`RadarFrames`
  (+`latestPast()`, `mock`), `FlightState`/`FlightStates` (+`mock`),
  `MapBbox` (+`areaSqDegrees()`, `openSkyCreditCost()`,
  `requireValid()`), `INDONESIA_BBOX` (−11, 95, 6, 141), `MapConfig`
  (style URL CARTO, `radarTileUrl`, `radarTileUrlTemplate`, pusat/zoom
  Indonesia, konstanta atribusi/host).
- `mock` memakai nilai live verbatim (RainViewer: generated 1796589322
  + 3 frame terakhir; OpenSky: callsign TGW584/BTK6724/IGO1027 verbatim,
  icao24 + posisi ilustratif dengan catatan mock).

### 5.2 API + parser (`core/map/MapApi.kt`, 248 baris)

- `RadarApi`/`FlightApi`, `GatewayRadarApi`/`GatewayFlightApi`
  (memetakan hasil `AiClient` ke model core.map), `HttpDirectRainViewerApi`
  (service "RainViewer", id `rainviewer-direct`),
  `HttpDirectOpenSkyApi` (service "OpenSky", id `opensky-direct`, SELALU
  bbox), `DirectRainViewerJson`, `DirectOpenSkyJson`
  (`STATE_FIELD_COUNT = 17`, state tanpa koordinat dibuang).
- Parse error melempar `HarimuHttpException(ApiErrorKind.INVALID_RESPONSE,
  SERVICE)` (preseden G2-H `DirectWorldBankJson`, bukan `AiException`).
- `AiClient.kt` (+121 baris): data class `AiRadarFrame`,
  `AiRadarFramesResult`, `AiFlightState`, `AiFlightStatesResult`; method
  `radarFrames()` (`POST /v1/radar-frames`) dan `flightStates(lamin,
  lomin, lamax, lomax)` (`POST /v1/flight-states`); helper privat
  `parseAiRadarFrames`. Sengaja TIDAK mengimpor core.map dari core.ai —
  hasil gateway didefinisikan di core.ai seperti pola `AiCountryDataResult`
  G2-H; pemetaan ke model core.map ada di `Gateway*Api`.

### 5.3 Repository (`core/map/MapRepository.kt`, 148 baris)

- `refreshRadar(isEnglish, allowGateway, force)` +
  `refreshFlights(bbox, isEnglish, allowGateway)`; cache radar
  `RADAR_CACHE_MS = 600_000` (10 menit); id langkah gateway
  `gateway-radar`/`gateway-flights`; `ensureConsent` privat (duplikat
  pesan bilingual dari `AiClientReliabilityTest`/`AiCloudTools.kt`
  dengan komentar asal).
- Rantai hanya berisi langkah yang BISA jalan (cek
  `aiClient.isConfigured()` dulu; langkah gateway tidak dimasukkan bila
  gateway belum diatur — hasil sama dengan `allowNotConfiguredFallback`
  tanpa percobaan sia-sia). Override provider C-12 diterapkan
  (`api_provider_override_CORE-31/32`).

### 5.4 Jalur kanonik dibalik per arah — dan alasannya

| | Radar (CORE-31) | Penerbangan (CORE-32) |
|---|---|---|
| Kanonik | gateway → langsung | langsung → gateway |
| Alasan | Gateway men-cache weather-maps.json; semua pengguna satu IP gateway | Kuota anonim per-IP perangkat; merutekan semua lewat satu IP gateway menghabiskan kuota bersama dalam ~100 panggilan bbox Indonesia (4 kredit × 100 = 400/hari) |
| Kuota gateway | 1 | 1 |

- Consent (S-6): radar — pre-check consent SEBELUM rantai bila langkah
  gateway akan jalan (penolakan TIDAK boleh jatuh diam-diam ke langsung;
  pengguna melihat kartu consent dan memilih). Penerbangan — cek consent
  di dalam langkah gateway (langkah TERAKHIR, jadi penolakan mengakhiri
  rantai dengan error consent). Layar memakai `UploadConsentDialog` yang
  sudah ada + kartu consent inline dengan tombol "Izinkan unggah" dan
  "Muat langsung saja" (retry direct-only). Consent grant dilakukan layar
  via `container.aiClient.grantUploadConsent()`, bukan ViewModel.

### 5.5 Gateway (`backend/ai-gateway`, vitest 69 → 75)

- `src/providers/radar.ts` (149 baris) + `flights.ts` (264 baris) —
  header berisi putusan lisensi + bukti live; `validateBbox`,
  `openSkyCreditCost`, mock deterministik.
- `src/config.ts` (+`RAINVIEWER_BASE_URL?`, `OPENSKY_BASE_URL?`),
  `src/index.ts` (rute `POST /v1/radar-frames` dan `POST
  /v1/flight-states`, setelah rute country-data), `src/limits.ts`
  (`QUOTA_COST` tambah `radar: 1`, `flights: 1`),
  `test/gateway.test.ts` (+107 baris: describe "radar frames" 2 test +
  "flight states" 4 test). Validasi bbox dilakukan SEBELUM kuota (400
  tidak memotong kuota).

### 5.6 UI (`feature/map/MapViewModel.kt` 179 baris + `MapScreen.kt` 524 baris)

- `AndroidView` + `MapView` (tanpa wrapper Compose pihak ketiga),
  lifecycle diteruskan via `LifecycleEventObserver` (onStart/onResume/
  onPause/onStop; onDestroy HANYA di onDispose), `MapLibre.getInstance`,
  kamera awal Indonesia (−2.5, 118, zoom 4.0), `setStyle(vm.styleUrl)`,
  `addOnDidFailLoadingMapListener`, `applyMapLayer` (RasterSource+
  RasterLayer opacity 0.7 untuk radar; GeoJsonSource+SymbolLayer label
  callsign untuk penerbangan), toggle layer via `UtilityQuickChips`,
  slider frame + tombol prev/next (string `map_frame_prev/next` =
  "‹"/"›"), daftar penerbangan (diurutkan callsign, ketinggian m +
  kecepatan km/jam), `UtilityErrorCard`, kartu consent inline, footer
  atribusi per layer (+ "· MOCK" bila mock), notice kunci CARTO bila
  kosong.
- State ViewModel: layer, frame terpilih, providerId, mock, error,
  consentRequired, styleError; `selectLayer`/`selectFrame`/
  `refresh(force)`/`retryDirectOnly()`/`refreshNow` (suspend, pola
  FinanceViewModel)/`onStyleLoadFailed`/`dismissConsent`; `styleUrl` +
  `cartoKeyConfigured` dari `BuildConfig.CARTO_API_KEY` (Factory saja
  yang menyentuh BuildConfig); pembatalan refresh sebelumnya via Job.
- Wiring: `ToolModels.kt` tambah `MAP_RADAR`, `MAP_FLIGHTS`;
  `GapWave3Tools.kt` CORE-31 (CL, `Icons.Filled.Radar`, MAP_RADAR,
  requiresNetwork) + CORE-32 (REST, `Icons.Filled.Flight`, MAP_FLIGHTS,
  requiresNetwork); keduanya `requiresUploadConsent = true` (default) +
  `consentDestination = null` (default). `MainActivity.kt`:
  `@Serializable data class MapRoute(val initialLayer: String? = null)`,
  cabang `navigateToStudio` MAP_RADAR → `MapRoute("RADAR")`, MAP_FLIGHTS
  → `MapRoute("FLIGHTS")`, `composable<MapRoute>`. `HariMuApp.kt`:
  `val maps: MapRepository by lazy`. `ProviderFunctions.kt`: override
  CORE-31 (gateway-radar, rainviewer-direct) + CORE-32 (opensky-direct,
  gateway-flights — urutan sesuai jalur kanonik). `NetworkPolicy.kt`:
  throttle `api.rainviewer.com` minInterval 1 detik (batas sopan klien).
  `app/build.gradle.kts`: `buildConfigField("String", "CARTO_API_KEY",...)`
  dari `local.properties` + `implementation(libs.maplibre.android.sdk.opengl)`.

### 5.7 Count-lock (204→206) — dikerjakan DI DEPAN (pelajaran G2-I fix #1)

- `ToolRegistryTest.kt`: nama test + 2× assertEquals 204→206,
  `countByGroup(CORE)` 30→32, `(1..30)`→`(1..32)`, `assertEquals(204,
  expectedIds.size)`→206.
- 6 test hitungan lain 204→206: `VideoForgeBatch2AndEditorTest`,
  `NusantaraPhase2Test`, `AudioForgeBatch1Test`, `AudioForgeBatch2Test`,
  `MediaEngineTest`, `VideoForgeBatch1Test` (`assertEquals(206,
  ToolRegistry.allTools.size)`).
- `HomeCatalogDiscoveryTest.kt`: 2 asersi 204→206 + komentar + asersi
  teks "204"→"206". `VideoToolbarAndTimelineTest.kt:100`: komentar
  "204 tool"→"206 tool".
- `SecurityConsentPolicyTest.kt`: tambah `"CORE-31"`, `"CORE-32"` ke
  daftar tool gateway di
  `gatewayToolsYangMengirimDataPengguna_wajibConsent_tanpaDestinasiHardcode`
  + komentar G3-B.
- Katalog: `02-KATALOG-FITUR.md` baris CORE-31/32 + Total 204→206
  (195 implementasi unik) + baris ringkasan grup Core 28→32 dan Audio
  28→29 (keduanya sudah usang sejak G2-F/G2-G — diperbaiki sekarang
  karena angkanya terverifikasi dari `ToolRegistryTest`; kolom Fase
  Core ditambah G2-F, G2-H, G3-B; Audio ditambah G2-G).

### 5.8 Dokumen

- `docs/DECISIONS.md` entri 63 (K5 + caveat RainViewer/OpenSky + wiring
  kunci CARTO via local.properties + secret CI).
- `docs/LICENSES.md`: MapLibre BSD-2-Clause (tabel library) + CARTO/OSM
  + RainViewer + OpenSky (tabel sumber data pihak ketiga).
- Laporan ini.

## 6. Validasi

### 6.1 Recount dari disk (bukan klaim)

- **@Test: 1033** (`grep -rho "@Test" app/src/test/java` = 1033;
  baseline 1011 + 22 baru: MapDataTest 10 + MapRepositoryTest 10 +
  MapToolTest 2).
- **strings: 1616/1616, diff kosong** (unique `name=` ID dan EN;
  baseline 1592/1592 di 7cfefbe7 + 24 `map_*` tiap file; catatan:
  hitung baris `<string name=` memberi 1615 karena satu entri
  ditulis multi-baris — metode unique-name yang dipakai sejak G3-A
  memberi 1592 baseline dan 1616 sekarang, konsisten).
- **Registry: CORE 32 ID unik** (`grep -rhoE '"CORE-[0-9]+"'`
  di feature/tools + core/toolapi, sort -u = 32; baseline 30).
  Total 206 ditegakkan `ToolRegistryTest` (registry memakai
  `distinctBy`, jadi grep konstruktor bukan metode recount yang sah —
  verdict total ada di CI).
- **Gateway vitest: 75/75 PASS** (fresh run 2026-12-07 ~21:08 WIB:
  `gateway.test.ts` 69 test + `quota-order.test.ts` 6 test; baseline
  69 total).
- **ktlint 0** pada 25 file Kotlin yang diubah/dibuat (ktlint-cli
  1.5.0, `java -jar …/ktlint-cli.jar --relative`). Awalnya 40 error
  (aturan class/function-signature ktlint 1.5.0 + 2 max-line-length di
  fixture JSON MapDataTest) — diperbaiki `--format` + pecah 2 konstanta
  JSON jadi konkatenasi multi-baris (byte JSON dibuktikan identik via
  skrip Python), lalu re-run 0.
- **check-secrets OK** (`bash scripts/check-secrets.sh` → "check-secrets:
  OK (tidak ada pola secret / bypass / host terlarang / cleartext)").
  Nilai kunci CARTO tidak ada di file mana pun yang di-commit:
  `local.properties` gitignored (`.gitignore:7`, `git check-ignore`
  terverifikasi); staged diff diperiksa tidak mengandung kunci.

### 6.2 Bukti kompilasi kotlinc + negative control (bukan sekadar klaim)

Kompilasi Gradle lokal tidak dicoba (infra Gradle lokal rusak, preseden
G2-I §6.3 — CI adalah verdict). Sebagai gantinya, kotlinc 2.2.10
(`kotlin-compiler-embeddable` dari Gradle cache) + JDK 21:

- **MapData.kt (murni, tanpa impor): exit 0, 8 file class dihasilkan**
  (`FlightState`, `FlightStates`, `MapBbox`, `MapConfig`, `MapDataKt`,
  `MapLayer`, `RadarFrame`, `RadarFrames`).
- **Negative control: exit 1** — salinan MapData.kt dengan `fun
  latestPast() broken:` gagal dengan `error: syntax error: Expecting
  member declaration` — membuktikan compiler benar-benar memeriksa.
- **Closure MapApi.kt + MapRepository.kt (18 file + 2 stub): exit 0, 209
  file class dihasilkan** — termasuk `DirectRainViewerJson`,
  `DirectOpenSkyJson`, `GatewayRadarApi`, `GatewayFlightApi`,
  `HttpDirectRainViewerApi`, `HttpDirectOpenSkyApi`, `MapRepository`.
  Set kompilasi: MapData/MapApi/MapRepository + AiClient +
  SettingsRepository + Daos + Entities + ApiError + HarimuHttp +
  HarimuHttpClientFactory + NetworkConnectivity + NetworkPolicy +
  ProviderChain + ProviderHealthRecorder + UserAgent +
  RedactedLoggingInterceptor + SecretBox. Stub kompilasi-saja (tidak
  di-commit): `BuildConfig` (hanya `DEBUG`) dan `ThemeMode` (bentuk enum
  disalin persis dari Theme.kt — Theme.kt butuh stack Compose penuh dan
  pra-ada/tak disentuh G3-B). Classpath: stdlib 2.2.10, coroutines
  1.10.2, serialization-json 1.7.3 (+ plugin compiler embeddable
  2.2.10), okhttp 4.12.0, okio 3.9.0, androidx.annotation 1.9.1,
  datastore (transformed classes.jar), room-runtime 2.7.0 +
  room-common-jvm 2.7.0, android.jar API 36. Iterasi menuju 0: tiga
  putaran memperbaiki closure (Daos/Entities multi-kelas yang terlewat
  skrip closure nama-file; `ApiErrorKind` di ApiError.kt; interceptor
  se-paket + `BuildConfig.DEBUG` + `NetworkConnectivity`) — semua error
  antar-iterasi ada di file pra-ada/closure, bukan di file G3-B.
- **Yang TIDAK bisa dibuktikan lokal:** MapScreen/MapViewModel (butuh
  Android SDK + Compose + MapLibre AAR di classpath Gradle) dan
  eksekusi test JUnit/Robolectric (butuh Gradle). Catat jujur — CI yang
  memutuskan.

### 6.3 Verifikasi API silang (bukan sekadar klaim)

- Selama implementasi, satu asersi test diperbaiki karena SALAH
  membaca kode sendiri (bukan pelemahan): di `MapRepositoryTest`,
  `flightsConsentRejectionSurfacesWhenDirectFails` semula mengasersi
  gateway terpanggil 1× — padahal `ensureConsent` di repository
  melempar SEBELUM `gatewayFlights.fetchStates` dipanggil, jadi yang
  benar 0 panggilan. Diperbaiki ke 0 dengan pesan yang benar
  ("consent dicek sebelum gateway dipanggil").
- `MapDataTest` fixture memakai JSON live verbatim (RainViewer
  generated 1796589322; OpenSky callsign TGW584/BTK6724/IGO1027 dengan
  spasi di sekeliling callsign — parser memangkas spasi, dites).

## 7. Batas & risiko — jujur

- **Tanpa verifikasi runtime di device/emulator** — MapLibre MapView
  belum pernah dirender di perangkat dalam fase ini. Style CARTO +
  overlay radar + marker penerbangan baru terbukti di CI (kompilasi)
  dan di device setelah push.
- **Kunci CARTO di CI belum terpasang** (langkah workflow parent).
  Tanpa kunci, peta menampilkan notice CARTO (bukan crash) — tapi
  style vector tidak termuat; CI tetap hijau karena ini runtime, bukan
  kompilasi.
- **RainViewer + OpenSky: risiko lisensi komersial tercatat** (§3.3,
  §3.4; DECISIONS 63). Bila owner memutuskan keduanya tidak boleh
  dipakai komersial, jalur fallback-nya: RainViewer → ganti provider
  radar / langganan; OpenSky → perjanjian tertulis / akun berlisensi.
  Tidak ada kode yang ditulis untuk itu di fase ini.
- **Kuota OpenSky anonim 100 panggilan/hari bbox Indonesia** — refresh
  penerbangan yang terlalu sering menghabiskan kuota; layar tidak
  membatasi frekuensi refresh manual (tindak lanjut: throttle UI).
- **Tanpa nowcast, tanpa detail pesawat per ketukan, tanpa
  riwayat/lintasan** (lihat §2).
- **K2 masih terbuka** (paid keys Berita/Kualitas Udara) — tidak
  disentuh fase ini. Gelombang 3 sisanya (Berita, Kualitas Udara, Game
  Lokal, Pemindai Dokumen) tetap ditahan sesuai keputusan owner.

## 8. Berkas diubah (vs head G3-A `7cfefbe7`)

28 file diubah (+502/−22) + 11 file baru:

| Berkas | Baris |
|---|---|
| `gradle/libs.versions.toml` (versi `maplibre = "13.8.0"` + library `maplibre-android-sdk-opengl`) | +12 |
| `app/build.gradle.kts` (buildConfigField CARTO_API_KEY + implementation MapLibre) | +21 |
| `app/src/main/java/com/harimu/app/core/ai/AiClient.kt` (radarFrames + flightStates + model gateway) | +121 |
| `app/src/main/java/com/harimu/app/core/toolapi/ToolModels.kt` (MAP_RADAR, MAP_FLIGHTS) | +6 |
| `app/src/main/java/com/harimu/app/feature/tools/GapWave3Tools.kt` (CORE-31/32) | +46 |
| `app/src/main/java/com/harimu/app/MainActivity.kt` (MapRoute + composable + cabang nav) | +21 |
| `app/src/main/java/com/harimu/app/HariMuApp.kt` (`maps: MapRepository`) | +10 |
| `app/src/main/java/com/harimu/app/core/network/ProviderFunctions.kt` (override CORE-31/32) | +18 |
| `app/src/main/java/com/harimu/app/core/network/NetworkPolicy.kt` (throttle RainViewer 1 dtk) | +4 |
| `app/src/main/res/values/strings.xml` + `values-en/strings.xml` (24 `map_*` tiap file) | +25/+25 |
| `backend/ai-gateway/src/config.ts` / `index.ts` / `limits.ts` | +2/+45/+5− |
| `backend/ai-gateway/test/gateway.test.ts` (6 test baru) | +107 |
| `02-KATALOG-FITUR.md` (baris CORE-31/32 + total + ringkasan grup) | +8− |
| `docs/DECISIONS.md` (entri 63) | +7 |
| `docs/LICENSES.md` (MapLibre + CARTO/OSM + RainViewer + OpenSky) | +4 |
| 10 test hitungan lama (204→206 / CORE 30→32 / consent) | ±2–12 tiap file |

File baru:

| Berkas | Baris |
|---|---|
| `app/src/main/java/com/harimu/app/core/map/MapData.kt` | 190 |
| `app/src/main/java/com/harimu/app/core/map/MapApi.kt` | 248 |
| `app/src/main/java/com/harimu/app/core/map/MapRepository.kt` | 148 |
| `app/src/main/java/com/harimu/app/feature/map/MapViewModel.kt` | 179 |
| `app/src/main/java/com/harimu/app/feature/map/MapScreen.kt` | 524 |
| `app/src/test/java/com/harimu/app/MapDataTest.kt` | 183 |
| `app/src/test/java/com/harimu/app/MapRepositoryTest.kt` | 255 |
| `app/src/test/java/com/harimu/app/MapToolTest.kt` | 53 |
| `backend/ai-gateway/src/providers/radar.ts` | 149 |
| `backend/ai-gateway/src/providers/flights.ts` | 264 |
| `docs/feature-gaps/G3-B-IMPLEMENTATION.md` (laporan ini) | — |

Tidak di-commit (sengaja): `local.properties` (gitignored — berisi
`CARTO_API_KEY`); `scripts/check-secrets.sh` hanya berubah mode
(100644→100755, tanpa perubahan isi — pra-ada, bukan G3-B);
`docs/public-api-expansion/_work/01-merged-inventory.json`,
`02-docs/`, `02-raw/` (artefak tak terlacak sejak 30 Nov, bukan G3-B).

## 9. Catatan repo lokal (untuk parent — bukan bagian kode)

- HEAD lokal `main` adalah `6092ac6` (STALE, tidak ada di histori remote —
  berisi commit docs/skills lokal yang tidak ada di remote). Remote head
  adalah `7cfefbe7` (G3-A fix #2). Commit G3-B dibuat di branch lokal
  baru **`g3-b`** yang dipindah ke `7cfefbe7` (`git reset --soft` +
  `git reset` campuran — hanya pointer + index, working tree tidak
  disentuh; `main` tetap di `6092ac6`). Push tetap lewat rute parent
  (`github push-files` + manifest), bukan `git push` dari sini.
- `git diff 7cfefbe7` sebelum reset menunjukkan 294 file berbeda —
  artefak index (index berbasis 6092ac6, bukan remote head), BUKAN
  kehilangan file: semua file remote ada di disk sebagai untracked.
  Setelah reset campuran, diff sejati vs `7cfefbe7` adalah persis
  file-file G3-B di §8 (+ 4 entri pra-ada yang tidak di-commit).

## 10. Perbaikan #1 — CI merah, compile error deterministik (2026-12-07)
CI merah pada commit G3-B `b8cb5f7`: Unit Tests run `47705211812`
FAILURE + android-ci run `47705211866` FAILURE — keduanya
`:app:compileDebugKotlin FAILED`, TOTAL=0 (tidak ada test yang jalan).
Gateway vitest 75/75 LOLOS. 10 error kompilasi identik di 3 job gagal
(bukan test failure, bukan flake; re-run tidak membantu). Log CI di
`~/workspace/harimu-local-logs/g3b-job-*.txt`,
verdict di `~/workspace/harimu-local-logs/g3b-verdict.json`.

### Penyebab (3 kelompok, semua produksi — tanpa perubahan test)

| # | Berkas:baris | Error CI | Akar masalah | Perbaikan |
|---|---|---|---|---|
| A | `MainActivity.kt:65` (+ 6 pemakaian: 381, 382, 738×2, 739×2) | 7× `unresolved reference 'MapLayer'` | Import salah: `com.harimu.app.feature.map.MapLayer` — simbol itu tidak ada. `MapLayer` didefinisikan di `core/map/MapData.kt:22`; `MapScreen.kt:53` dan `MapViewModel.kt:13` sudah mengimpor dari `com.harimu.app.core.map` dengan benar. | Import diubah ke `com.harimu.app.core.map.MapLayer` (pindah ke blok import core, urutan ktlint). |
| B | `MapScreen.kt:161-162` | 2× `@Composable invocations can only happen from the context of a @Composable function` | `stringResource(...)` dipanggil di dalam `labelOf = { ... }` yang diteruskan ke `UtilityQuickChips` — parameter `labelOf` bertipe `(T) -> String` BIASA, bukan `@Composable` (`UtilityComponents.kt:344-356`). | Kedua string di-resolve di scope `@Composable` sebelum diteruskan (`val radarLabel` / `val flightsLabel` di atas `UtilityQuickChips`, `labelOf` memakai val itu). Signature `UtilityQuickChips` TIDAK diubah (komponen bersama, banyak pemakai). |
| C | `MapViewModel.kt:164` | 1× `unresolved reference 'userMessage'` | `userMessage` untuk `HarimuHttpException` adalah top-level extension function di `core/network/ApiError.kt:61`; `MapViewModel` hanya mengimpor kelasnya. (`AiException.userMessage` di baris 165 adalah member function — tidak error.) | Tambah `import com.harimu.app.core.network.userMessage`. |

Diff perbaikan #1 vs `b8cb5f7`: 3 file, +6/−3.

### Bukti kotlinc (harness `~/workspace/harimu-local-logs/kotlinc-proof-g3b-fix1/`)

Pelajaran dari implementor G3-B: bukti kotlinc-nya hanya mengompilasi
closure `MapApi`+`MapRepository` (18 file + 2 stub) — `MainActivity.kt`,
`MapScreen.kt`, `MapViewModel.kt` TIDAK termasuk, persis 3 file yang
error di CI. Bukti perbaikan #1 mengompilasi **pohon penuh main
(332 file, setara `:app:compileDebugKotlin`)** + 26 stub (R,
BuildConfig, MapLibre, Glance, ZXing, CameraX) = 358 file, kotlinc
2.2.10 embeddable + plugin Compose/serialization 2.2.10, JDK 21,
classpath `cp-clean.txt` (375 entri):

- **Negative control (bentuk LAMA, 3 file versi `b8cb5f7`): exit 1,
  PERSIS 10 error CI** — 7× `MapLayer` (`MainActivity.kt:65, 381,
  382, 738×2, 739×2`), 2× `@Composable invocations`
  (`MapScreen.kt:161, 162`), 1× `userMessage`
  (`MapViewModel.kt:164`). Log: `compile-old.log`.
- **Bentuk BARU: exit 0, 0 error, 3.635 class file dihasilkan**
  (`out-new/`). Log: `compile-new.log`.
- Dua jebakan harness yang ditemukan & diperbaiki selama pembuktian
  (bukan bug aplikasi): (1) closure parsial 252 file TIDAK cukup —
  `closure.py` lama hanya memetakan import ke file yang namanya sama
  dengan simbol (gagal untuk `HariMuTopBar`/`HariMuNavigationDefaults`
  yang dideklarasi di `DesignChrome.kt` dsb.), sehingga kompilasi
  closure menghasilkan 1.917 error palsu; (2) classpath kotor —
  `intellij-core-32.1.1.jar` (artefak tooling AGP, tanpa
  `Implementation-Version`) membayangi `kotlinx.serialization.KSerializer`
  sehingga plugin serialization error `PROVIDED_RUNTIME_TOO_LOW`
  ("core version 2.2.10, plugin unknown") — dibersihkan di
  `clean_cp.py` (1.784 → 375 entri; sertest minimal exit 0 setelahnya);
  (3) stub `Expression.get` harus ditulis di Java, bukan Kotlin —
  Kotlin tidak bisa mengimpor member companion object lewat
  `import ...Expression.get` (terbukti V1/V2 lolos, V3 gagal di
  `/tmp/gettest`), sedangkan MapLibre asli adalah library Java dengan
  static method; (4) ekstensi `GlanceModifier` (`height`/`padding`/
  `fillMax*`) harus di paket `androidx.glance.layout` dan `background`
  di `androidx.glance` (sesuai import pemakai), plus stub
  `GlanceAppWidgetManager` yang tertinggal.

### Bukti lain (semua di commit ini)

- ktlint 0 pada 3 file yang diubah (`ktlint-cli.jar`, exit 0).
- `@Test` tetap **1033** (hitung ulang dari disk, tanpa perubahan test).
- strings tetap **1616/1616** (ID/EN, diff kosong).
- `scripts/check-secrets.sh`: OK (tidak ada pola secret / bypass /
  host terlarang / cleartext).
- Tidak ada perubahan dependensi/versi, tidak ada secret di commit.

### Status

Commit LOKAL saja di branch `g3-b` (belum push — push lewat rute
parent `github push-files` + manifest, setelah bandingkan pakai git).
Masih butuh CI hijau di commit ini sebagai verifikasi akhir
(`:app:compileDebugKotlin` + unit test); langkah workflow
`CARTO_API_KEY` tetap di tangan parent (push-files tidak bisa menyentuh
`.github/workflows/*`).

## 11. Perbaikan #2 — CI fix #1 merah, 2 kegagalan test deterministik (2026-12-07)

CI merah pada fix #1 `a18048ae`: Unit Tests run `47714716872`
FAILURE + android-ci run `47714716892` FAILURE — kompilasi LOLOS,
`TOTAL=1033 FAILURES=2 ERRORS=0 SKIPPED=0`. Gateway vitest 75/75 LOLOS;
job Instrumented tests SUCCESS. 2 kegagalan identik di kedua job gagal
(bukan flake; re-run tidak membantu). Log CI di
`~/workspace/harimu-local-logs/g3b-fix1-job-*.txt`,
verdict di `~/workspace/harimu-local-logs/g3b-fix1-verdict.json`.

### F1 — Bug produksi (delta G3-B): `MapDataTest > parseOpenSkyStatesDropsShortVectors`

- Log: `java.lang.IllegalArgumentException at MapDataTest.kt:100`.
- Test (BENAR, tidak diubah): input
  `{"time":1,"states":[["abc123","TEST1"],null]}` — ekspektasi
  `result.states.isEmpty()` ("vektor pendek + null harus dibuang",
  `MapDataTest.kt:99-104`).
- Kontrak produksi `core/map/MapApi.kt:197-199`: "State tanpa
  bujur/lintang DIBUANG (tidak bisa digambar di peta) — bukan error:
  provider memang mengembalikan null untuk posisi yang belum
  diketahui."
- Akar masalah: `MapApi.kt:224` `val arr = element.jsonArray` —
  properti `jsonArray` kotlinx.serialization MELEMPAR
  `IllegalArgumentException` bila elemen adalah `JsonNull`. Elemen
  `null` melempar DULUAN, sebelum cek ukuran di baris 225
  (`if (arr.size < STATE_FIELD_COUNT) return null`).
- Perbaikan (1 baris produksi, tanpa perubahan test):
  `val arr = (element as? JsonArray) ?: return null`
  (`JsonArray` sudah diimpor di baris 9).

### F2 — Ekspektasi test salah: `VideoForgeBatch2AndEditorTest > registryHasCore01AndAllBatch2VideoToolsAndLeavesVid07Stub`

- Log: `java.lang.AssertionError at VideoForgeBatch2AndEditorTest.kt:141`.
- Baris 141: `assertEquals(30, ToolRegistry.countByGroup(ToolGroup.CORE))`
  — G3-B menambah CORE-31 + CORE-32 (`GapWave3Tools.kt:60-75`);
  hitungan dari disk: **32** definisi `group = ToolGroup.CORE`.
  Baris 140 (`assertEquals(206, allTools.size)`) LOLOS di CI — hanya
  hitungan grup CORE yang tidak ikut diupdate. Test lain
  (`ToolRegistryTest.kt:20`) sudah menegaskan 32 untuk CORE.
- Perbaikan (test-only, 1 baris): 30 → 32 di baris 141. Ini koreksi
  ekspektasi yang salah secara faktual, BUKAN pelemahan — preseden G2.

Diff perbaikan #2 vs `de59d99e`: 3 file (2 kode + laporan ini).

### Bukti kotlinc + eksekusi (harness `~/workspace/harimu-local-logs/kotlinc-proof-g3b-fix2/`)

Pelajaran dari fix #1: bukti kompilasi saja TIDAK cukup untuk runtime
failure — bukti ini MENGEKSEKUSI jalur produksi yang sebenarnya
(`DirectOpenSkyJson.parseStates`) lewat runner `RunParseStates.kt`
(4 kasus: A = input persis test CI, B = vektor 17 elemen valid,
C = vektor tanpa lon/lat, D = JSON rusak). Pohon penuh main (332 file)
+ 26 stub + runner = 359 file, kotlinc 2.2.10 + plugin
Compose/serialization 2.2.10, JDK 21, classpath `cp-clean.txt`
(pakai ulang harness fix #1):

- **Kompilasi OLD (MapApi.kt versi `de59d99e`, bug masih ada): exit 0,
  0 error, 3.636 class** — sesuai harapan (bug ini runtime, bukan
  kompilasi). Log: `compile-old.log`.
- **Kompilasi NEW: exit 0, 0 error, 3.636 class.** Log:
  `compile-new.log`.
- **Eksekusi OLD (negative control): exit 1 — `CASE A THREW
  IllegalArgumentException: Element class
  kotlinx.serialization.json.JsonNull is not a JsonArray`** — reproduksi
  PERSIS kegagalan CI. Kasus B/C/D lolos di kode lama. Log:
  `run-old.log`.
- **Eksekusi NEW: exit 0 — ALL CASES PASS**: A = states kosong
  (0 state, vektor pendek + null dibuang), B = 1 state valid lolos
  (callsign di-trim), C = state tanpa lon/lat dibuang (0 state),
  D = JSON rusak melempar `HarimuHttpException`. Log: `run-new.log`.
- `MapDataTest` sendiri tidak dijalankan lewat harness ini: kelasnya
  `@RunWith(RobolectricTestRunner::class)` (butuh runtime Robolectric
  penuh); runner di atas mengeksekusi fungsi produksi yang sama
  (`parseStates` → `parseState`) dengan input yang sama persis dengan
  test CI — CI-lah yang menjalankan `MapDataTest` penuh sebagai
  verifikasi akhir.

### Bukti lain (semua di commit ini)

- ktlint 0 pada 2 file yang diubah (`ktlint-cli.jar`, exit 0).
- `@Test` tetap **1033** (hitung ulang dari disk, tanpa test baru).
- strings tetap **1616/1616** (ID/EN, diff kosong).
- `scripts/check-secrets.sh`: OK (tidak ada pola secret / bypass /
  host terlarang / cleartext).
- Tidak ada perubahan dependensi/versi, tidak ada secret di commit.
- Perubahan mode `scripts/check-secrets.sh` (100644→100755, pra-ada)
  sengaja TIDAK ikut commit — sama seperti fix #1.

### Status

Commit LOKAL saja di branch `g3-b` (belum push — push lewat rute
parent `github push-files` + manifest, setelah bandingkan pakai git).
Masih butuh CI hijau di commit ini sebagai verifikasi akhir
(`:app:compileDebugKotlin` + unit test 1033/0 + lint + release APK);
langkah workflow `CARTO_API_KEY` tetap di tangan parent (push-files
tidak bisa menyentuh `.github/workflows/*`).
