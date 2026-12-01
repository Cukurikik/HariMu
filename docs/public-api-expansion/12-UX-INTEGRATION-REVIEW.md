# FASE 12 — UI/UX INTEGRATION REVIEW

**Tanggal:** 2026-12-01 · **Agen:** Agent 12 (UI/UX Engineer) ·
**Status: SELESAI & TERVERIFIKASI — GREEN 558/558 di CI (unit-tests run 46753646949, android-ci run 46753646982, head 36d4dfe, 2026-12-02)**

**Ringkasan satu baris:** integrasi UI fitur Fase 7–11 sudah natural dan konsisten
dengan design system; ditemukan 1 celah nyata (dialog consent tidak pernah
muncul untuk tool dedicated lama — label `consentDestination` saja tidak
cukup), 1 kesenjangan discoverability (tool gelombang 2 tidak masuk bagian
"Baru"), dan 3 penyimpangan i18n kecil (string hardcode). U-01..U-05
**sudah diimplementasikan dan terverifikasi hijau penuh di GitHub Actions CI**
(perjalanan RED→GREEN lengkap di `12-IMPLEMENTATION.md` §4); U-06/U-07
tetap terbuka untuk Fase 13/15.

## 1. Ruang lingkup audit

Diperiksa (baca file aslinya, bukan dari ingatan):

- Navigasi: `MainActivity.kt` (`openTool`, `navigateToStudio`, NavHost),
  `HariMuAppShell`, 5 tab.
- Penemuan tool: `HomeScreen.kt` (bagian "Baru", pencarian, `NEW_TOOL_IDS`),
  `CatalogScreen` + `ToolRegistry.search`.
- Layar baru Fase 7–10: `TriviaScreen`, `RadioScreen`, `TimeSeriesChart`,
  `ApiDiagnosticsCard`, `GatewayOnboardingCard`, `ProviderFunctions` +
  tombol "coba provider lain" (`ToolScreen`), `DiscoveryTools.kt` (hasil
  Wikipedia/Trivia/Matahari/Pangan/Inspirasi/Gempa/F1/Sepak Bola).
- Consent: `ToolModels.kt` (doktrin S-6), `ToolScreen.kt` +
  `ToolWorkspaceSections.kt` (`UploadConsentDialog`, `AiToolGatewayCard`),
  `DiscoveryTools.kt`, `NusantaraTools.kt`, `CoreAndVideoTools.kt`,
  `SecurityConsentPolicyTest`, `11-SECURITY-REVIEW.md` §3/§6,
  `11-PRIVACY-REVIEW.md` §2/§3/§6.
- Design system: `docs/DESIGN-SYSTEM.md` §2–§3 (aturan keras), `03-UX-OPPORTUNITIES.md`
  (F3-G-01..G-09), klaim G-02/G-03/G-04/G-05/G-06/G-07/G-08 di
  `07B/07C/08-IMPLEMENTATION.md`.

## 2. Temuan — ringkasan

| # | Temuan | Bukti | Tingkat | Status |
|---|---|---|---|---|
| U-01 | Dialog consent **tidak pernah muncul** untuk tool dedicated lama (NUS-01..12, CORE-15/16) — `openTool` langsung `navigateToStudio` tanpa memeriksa consent. Mengisi `consentDestination` saja tidak mengubah apa pun yang terlihat pengguna. | `MainActivity.kt:297-302` (`openTool` → `navigateToStudio` tanpa gate); `grep hasUploadConsent` di `feature/nusantara/*`, `feature/prayer/*`, `feature/area/*` = 0 | **Tinggi (privasi)** | **SELESAI — terverifikasi hijau di CI (GREEN run 4, 46753646949, 558/558)** |
| U-02 | Tool gelombang 2 (CORE-22/23/24) tidak masuk bagian "Baru" dan tidak mendapat lencana BARU di pencarian. | `HomeScreen.kt:643` `NEW_TOOL_IDS` hanya CORE-17..21 + NUS-13; `isNew = tool.id in NEW_TOOL_IDS` (baris 196) | Sedang (discoverability) | **SELESAI — terverifikasi hijau di CI (GREEN run 4, 46753646949)** |
| U-03 | Label kategori/kesulitan Trivia hardcode ID/EN di Kotlin, bukan `strings.xml`. | `TriviaScreen.kt:312-331` (`categoryLabel`, `difficultyLabel`) | Rendah (i18n) | **SELESAI — terverifikasi hijau di CI (GREEN run 4, 46753646949)** |
| U-04 | Sufiks "votes"/"suara" Radio hardcode di Kotlin. | `RadioScreen.kt:293-298` (`radioStationDetail`) | Rendah (i18n) | **SELESAI — terverifikasi hijau di CI (GREEN run 4, 46753646949)** |
| U-05 | Sumber USGS berbahasa Indonesia di mode EN ("data domain publik"). | `DiscoveryTools.kt:548` | Rendah (i18n) | **SELESAI — terverifikasi hijau di CI (GREEN run 4, 46753646949)** |
| U-06 | CORE-13/14: dialog consent menampilkan host gateway padahal data bisa pergi langsung (fallback Frankfurter/Free Dictionary) bila gateway belum diatur. | `ToolScreen.kt:637-650` (`directDestination = tool.consentDestination` = null untuk CORE-13/14); Privacy Review §2.1 | Rendah–Sedang (kejujuran label) | **TERBUKA — tidak diperbaiki fase ini** — butuh destinasi dinamis per provider efektif; dicatat untuk Fase 13/15 |
| U-07 | Deep-link cuaca (`RegionsScreen.onOpenWeather`) mem-bypass `openTool`. | `MainActivity.kt:563` (`navController.navigate(BmkgWeatherRoute(...))` langsung) | Rendah | **TERBUKA (tidak berbahaya saat ini)** (NUS-02 opt-out, §4); dicatat agar tidak terlewat bila NUS-02 kelak wajib consent |

## 3. U-01 — Dialog consent tool dedicated lama (detail)

### Yang terbukti

1. **Satu-satunya gate consent** untuk tool generik ada di tombol Run
   `ToolScreen` (`ToolWorkspaceSections.kt:579`: `requiresNetwork &&
   requiresUploadConsent` → cek `hasUploadConsent()` → dialog atau eksekusi).
   Dialog meneruskan `tool.consentDestination` (`ToolScreen.kt:649`).
2. **Tool dedicated tidak pernah melewati gate itu.** Ketukan tool apa pun
   masuk `openTool` (`MainActivity.kt:297`), dan bila
   `tool.dedicatedRoute != null` langsung `navigateToStudio` — tanpa
   memeriksa consent. Layar dedicated (`NusantaraHubScreen`, prayer, area)
   tidak mengandung satu pun pemeriksaan `hasUploadConsent` /
   `UploadConsentDialog` (grep = 0).
3. Akibatnya: tool yang **mengirim data pengguna** — NUS-06 (kueri doa),
   NUS-07 (nama sekolah), NUS-08 (kata Sunda), NUS-09 (petunjuk TTS),
   CORE-15 (nama kota), CORE-16 (kata kunci alamat) — mengirim data tanpa
   dialog sama sekali, padahal doktrin S-6 mewajibkan consent dan Privacy
   Review §6 butir 1 berasumsi dialog itu ada (klaim "masih menampilkan
   host gateway" tidak akurat untuk tool ini; keadaan sebenarnya lebih
   buruk: dialog tidak muncul).
4. `openTool` adalah **satu-satunya choke point**: dipanggil dari Beranda,
   Katalog, Favorit, Riwayat, dan Nusantara Hub
   (`MainActivity.kt:346,374,548`, `NusantaraHubScreen.kt:96,217,281,295`
   memakai `onOpenTool`). `SettingsScreen.onOpenStudio` hanya membuka
   KEY_VAULT dan WORKSPACE_BACKUP (non-network) — bukan bypass.

### Perbaikan yang direncanakan (belum diterapkan)

> **Catatan penutup (2026-12-02): rencana di bawah ini SUDAH diterapkan
> persis seperti tertulis (commit `d8fabef`) dan terverifikasi hijau penuh
> di CI — GREEN run 4, unit-tests run 46753646949, TOTAL=558 FAILURES=0.
> Detail implementasi + perjalanan RED→GREEN ada di
> `12-IMPLEMENTATION.md` §3–§4.

- Tambah parameter `consentDestination: String? = null` ke `DedicatedTool`
  (`CoreAndVideoTools.kt:249-275`).
- Isi per tool (aturan yang dipakai — konsisten dengan preseden Fase 11:
  **teks bebas yang diketik = data pengguna; pilihan dari katalog publik
  bukan data pribadi**; lihat §4):
  - Wajib consent + destinasi: NUS-06 → `doa-doa-api-ahmadramadhan.fly.dev`,
    NUS-07 → `api-sekolah-indonesia.vercel.app`, NUS-08 →
    `hibersunda.vercel.app`, NUS-09 → `kunci-tts-api.vercel.app`,
    CORE-15 → `api.myquran.com` (primer; fallback C04
    `raw.githubusercontent.com`), CORE-16 → `alamat.thecloudalert.com`
    (primer; fallback `nbc.vanmason.web.id`).
  - Opt-out (`requiresUploadConsent = false`): NUS-01 (feed publik BMKG),
    NUS-02 (desa dipilih dari hierarki katalog), NUS-03 (telusur wilayah),
    NUS-04 (daftar statis), NUS-05 (daftar statis), NUS-10 (surah dari
    katalog 114), NUS-11 (liga/musim katalog), NUS-12 (provinsi/kabupaten
    katalog).
- Gate di `openTool` (khusus tool dedicated — tool generik sudah di-gate
  di `ToolScreen`, jangan di-gate ganda): bila `dedicated != null &&
  requiresNetwork && requiresUploadConsent`, cek `hasUploadConsent()`
  secara async; bila belum ada, tampilkan `UploadConsentDialog` dengan
  `directDestination = tool.consentDestination`; konfirmasi →
  `setAiUploadConsent(true)` → navigasi; batal → tetap di tempat.
  Pola ini meniru `ToolScreen.kt:637-650` dan `PdfStudioScreen.kt:451-460`.

## 4. Aturan klasifikasi data (dipakai §3, didokumentasikan eksplisit)

| Jenis input | Data pengguna? | Contoh | Perlakuan |
|---|---|---|---|
| Teks bebas yang diketik pengguna | Ya | kueri doa, nama sekolah, kata Sunda, petunjuk TTS, nama kota, kata kunci alamat | Wajib consent + `consentDestination` = host primer |
| Koordinat / lokasi yang diketik | Ya | lat/lng CORE-19 | Wajib consent (sudah, Fase 11) |
| Pilihan dari katalog publik | Bukan | desa dari hierarki wilayah, liga/musim, nomor surah, provinsi pesantren, kategori trivia | Opt-out (preseden: CORE-22/23, NUS-13 di `SecurityConsentPolicyTest`) |
| Baca feed/daftar publik tanpa input | Bukan | feed gempa BMKG, daftar pahlawan/gunung | Opt-out |

Catatan: pilihan desa (NUS-02) adalah kode katalog publik, bukan lokasi
perangkat pengguna — pengguna bisa melihat cuaca desa mana pun. Bila doktrin
ini berubah (desa = lokasi), NUS-02 dan NUS-03 harus kembali wajib consent.

## 5. Penilaian per fitur (Fase 7–10)

Semua diverifikasi dengan membaca file aslinya.

| Fitur | Penemuan | Konsistensi design system | State loading/error/kosong | Aksesibilitas | Catatan |
|---|---|---|---|---|---|
| CORE-17 Wikipedia | Katalog + pencarian + "Baru" | ToolScreen generik (grammar A); sumber "Sumber: Wikipedia (…)" di hasil | Milik ToolScreen | Milik ToolScreen | — |
| CORE-18 Trivia | Katalog + pencarian + "Baru" | Utility components + token; **kecuali U-03** (label hardcode) | Loading/error/empty/hasil lengkap; banner EN (G-06) | Jawaban min 48 dp + contentDescription; benar/salah berupa teks | — |
| NUS-13 Gempa Global | Katalog + pencarian + "Baru" | Hasil via ToolScreen; sumber USGS di ringkasan | Milik ToolScreen | Milik ToolScreen | — |
| CORE-19 Matahari | Katalog + pencarian + "Baru" | ToolScreen generik | Milik ToolScreen | Milik ToolScreen | — |
| CORE-20 Info Pangan | Katalog + pencarian + "Baru" | ToolScreen generik; label Brand/Merek dll. di ringkasan hasil (pola result-text, lihat §7) | Milik ToolScreen | Milik ToolScreen | — |
| CORE-21 Inspirasi | Katalog + pencarian + "Baru" | ToolScreen generik; penanda Inggris (G-06) | Milik ToolScreen | Milik ToolScreen | — |
| CORE-22 Sepak Bola Jerman | Katalog + pencarian; **tidak di "Baru" (U-02)** | ToolScreen generik | Milik ToolScreen | Milik ToolScreen | — |
| CORE-23 Formula 1 | Katalog + pencarian; **tidak di "Baru" (U-02)** | ToolScreen generik | Milik ToolScreen | Milik ToolScreen | — |
| CORE-24 Radio Internet | Katalog + pencarian; **tidak di "Baru" (U-02)** | Utility components + token; **kecuali U-04** | Loading/error/empty lengkap; kartu "Sedang diputar" | Tombol putar/jeda/berhenti 48 dp + contentDescription; baris stasiun clickable (ganda dengan tombol putar — minor, lihat §7) | ExoPlayer dilepas saat layar ditinggalkan |
| B-01 Riwayat kurs + grafik | Di dalam layar CORE-13 (bukan tool baru — benar, tanpa badge) | `TimeSeriesChart`: Canvas murni, warna tema, semantics min/maks, sembunyi bila < 2 titik (tanpa data palsu) | Grafik tidak tampil bila data kurang | contentDescription min/maks | — |
| F-11 Kartu diagnostik API | Pengaturan (selalu terlihat saklarnya; detail di balik saklar — bukan kontrol mati) | Card + chip (pola CloudConnectionsCard); konfirmasi sebelum hapus cache | Status per provider + cache + kuota | Chip + tombol ≥ 48 dp | — |
| G-05 Kartu onboarding gateway | Beranda (hanya bila gateway belum diatur) + Pengaturan (selalu, di atas kolom URL) | Token semantik info/warning; `testTag="gateway_onboarding_card"` | — | Tombol "Buka Pengaturan" min 48 dp | Isi faktual sesuai C-07 (CORE-13/14 fallback; CORE-11/12 butuh gateway) |
| G-04 "Coba provider lain" | Di ToolScreen saat `ToolProgress.Failed` (4 situs kegagalan) | Satu sumber kebenaran `ProviderFunctions.OVERRIDE_FUNCTIONS`; id provider harus sama dengan id langkah rantai | — | Tombol aksi standar ToolScreen | Mencakup NUS-07, CORE-16, CORE-15, CORE-12, CORE-13, CORE-14, NUS-10 |

### Yang diverifikasi TIDAK bermasalah

- **Navigasi:** 5 tab tidak bertambah; tidak ada grup tool baru; Nusantara
  tetap bukan tab (dibuka dari kartu grup Beranda); `HariMuAppShell`
  NavigationBar portrait / NavigationRail lebar ≥ 600 dp.
- **Penemuan:** pencarian registry mencakup semua 191 tool (termasuk
  CORE-22/23/24); `ToolRegistry.search` berbasis judul/deskripsi.
- **Responsif:** `HomeScreen` memakai `BoxWithConstraints` (3/2/1 kolom
  berdasar lebar + fontScale); LazyColumn/LazyRow memakai `key` +
  `contentType` di tempat yang diperiksa.
- **Dark mode:** semua layar baru memakai `MaterialTheme.colorScheme` +
  token (tanpa warna hardcode); `GatewayOnboardingCard` memakai token
  semantik info/warning.
- **Kontras aksen:** catatan DESIGN-SYSTEM.md §3.3 tentang
  `GroupGridCard`/`ResultItemRow` sudah tertangani — `HomeScreen.kt:693`
  memakai `contrastSafeAccent`, `ToolResultComponents.kt:798-799` memakai
  `contrastSafeAccent` untuk tint ikon.
- **String:** tidak ada `Text("...")` hardcode di layar baru yang diperiksa
  (kecuali U-03/U-04/U-05).
- **Tanpa tombol mati:** semua kontrol di layar baru terhubung ke aksi nyata
  (sesuai klaim 07B §"Baru (16)").

## 6. Penilaian terhadap peluang F3-G-01..G-09

| ID | Status setelah Fase 7–11 | Catatan Fase 12 |
|---|---|---|
| G-01 Penempatan tanpa grup baru | Selesai | Semua tool baru di CORE/NUSANTARA; tanpa grup baru. |
| G-02 Sorotan "Baru" + pencarian | **Selesai** | Gelombang 1 (7B) + gelombang 2 (7C: CORE-22/23/24) kini masuk "Baru" — U-02 selesai, hijau di GREEN run 4. |
| G-03 Kesegaran/sumber di hasil | Selesai | "Sumber: …" di semua hasil tool baru; `fetchedAtMillis`/`isStale` dari cache; banner bulan lalu untuk C04. |
| G-04 Error + "coba provider lain" | Selesai (Fase 8) | Tombol di ToolScreen; override tersimpan seperti diagnostik. |
| G-05 Onboarding gateway | Selesai (Fase 8) | Kartu di Beranda + Pengaturan; isi faktual C-07. |
| G-06 Penanda konten Inggris | Selesai | Banner Trivia; marker Wikipedia + Inspirasi. |
| G-07 Loading/error/empty/retry konsisten | Selesai | Semua tool baru memakai ToolScreen atau komponen Utility yang sama. |
| G-08 Aksesibilitas hasil API | Selesai (dengan catatan) | 48 dp + contentDescription + testTag di layar baru; **U-03/U-04** adalah pelanggaran string, bukan aksesibilitas. |
| G-09 Diagnostik provider | Selesai (Fase 7C) | Kartu diagnostik di Pengaturan; dapat dibaca pengguna biasa. |

## 7. Yang sengaja TIDAK diubah (dengan alasan)

1. **Label ID/EN di dalam ringkasan hasil tool** (`DiscoveryTools.kt`:
   "Brand/Merek", "Categories/Kategori", "Energi/Energy", dsb., dan
   `sourceLine` "Sumber:/Source:"): pola result-text yang dipakai puluhan
   tool di seluruh repo — merombak hanya untuk tool baru akan inkonsisten.
   Perbaikan menyeluruh pola ini adalah pekerjaan tersendiri, bukan Fase 12.
   **Pengecualian:** U-05 (USGS "data domain publik" di mode EN) adalah
   bug satu kata di hasil baru — diperbaiki (menunggu persetujuan Gradle).
2. **Dialog consent CORE-13/14 menampilkan host gateway saat fallback
   langsung aktif** (U-06): butuh destinasi dinamis per provider efektif —
   keputusan desain yang menyentuh `ProviderChain`; dicatat untuk Fase 13/15.
3. **Baris stasiun Radio yang clickable sekaligus berisi IconButton putar**
   (aksi sama dua kali): minor; TalkBack membaca teks baris + tombol "Putar"
   — tidak membingungkan, hanya redundan. Tidak diubah.
4. **Consent per provider** (bukan satu flag perangkat): Privacy Review §6
   butir 2 — pekerjaan desain bila pemilik menginginkannya; bukan Fase 12.
5. **K4 (A-02/E-12 lirik)**: diputuskan D oleh pemilik — penjadwalan oleh
   Agent 0 / fase berikutnya; bukan pekerjaan UI Fase 12.

## 8. RED test yang ditulis (belum terbukti hijau — menunggu Gradle)

> **Catatan penutup (2026-12-02): semua test di bawah ini TERBUKTI HIJAU
> di CI — GREEN run 4, unit-tests run 46753646949, TOTAL=558 FAILURES=0
> (android-ci run 46753646982 Success). RED terbukti dulu di run
> 46705089585 (TOTAL=558 FAILURES=6). Perjalanan lengkap di
> `12-IMPLEMENTATION.md` §4. Tabel di bawah ini dipertahankan sebagai
> catatan rencana awal.

| File | Test | Yang dibuktikan |
|---|---|---|
| `SecurityConsentPolicyTest.kt` (+2 test) | `oldDirectToolsYangMengirimDataPengguna_wajibConsent_denganDestinasiJujur` | NUS-06/07/08/09 + CORE-15/16 wajib consent + destinasi benar |
| | `oldDirectToolsTanpaDataPengguna_bolehOptOut` | NUS-01/02/03/04/05/10/11/12 opt-out + tanpa destinasi |
| `ConsentDestinationUiTest.kt` (baru, Robolectric + MainActivity) | `dedicatedToolYangMengirimData_menampilkanDialogDenganDestinasiBenar` | Ketuk NUS-06 di hub → dialog "Host: doa-doa-api-ahmadramadhan.fly.dev" + body direct; "Batal" → tetap di hub |
| | `dedicatedToolTanpaDataPengguna_membukaLayarLangsungTanpaDialog` | Ketuk NUS-01 → layar gempa langsung, tanpa dialog |
| | `bagianBaru_menampilkanToolGelombang2` | `home_new_card_CORE-22/23/24` ada di Beranda |

Harness UI test disalin dari `HariMuUiAndNavigationTest` (`withMainActivity`,
`scrollUntilTag`, `waitUntilNodes`, `collectSemanticsNodes`,
`findByTag`/`findByText`, `clickNode`, `flushMainUi`).

## 9. Status verifikasi — SELESAI (GREEN 558/558 di CI, 2026-12-02)

**Verifikasi akhir:** unit-tests run **46753646949** (job 143023194744, head
`36d4dfe`) — **TOTAL=558, FAILURES=0, ERRORS=0, SKIPPED=0** (dibaca
koordinator dari log CI asli); android-ci run **46753646982** —
**conclusion Success** (ktlint, build APK, instrumented, gateway semua
lolos). Perjalanan RED→GREEN lengkap (RED 558/6 → GREEN run 1–3 → GREEN
run 4) ada di `12-IMPLEMENTATION.md` §4.

**Catatan historis — kenapa verifikasi lokal tidak pernah berhasil:**
- **Run RED 1** (`12-red-tests.txt`, 3m 44s, EXIT=1): gagal kompilasi —
  `e: Daemon compilation failed: Could not connect to Kotlin compile daemon`
  (kegagalan infrastruktur yang sama seperti run 2 Agent 10).
- **Run RED 2** (`12-red-tests2.txt`, 4m 44s, EXIT=1): kompilasi lolos
  (semua task UP-TO-DATE), tetapi **tidak ada satu pun test yang berjalan**
  — `Unable to connect to the child process 'Gradle Test Executor 1/2'`
  (timeout 120 dtk, "build machine is extremely loaded"); folder XML kosong.
  **Status RED/GREEN tiap test BELUM terbukti** — executor tidak pernah
  start; bukan kegagalan test.
- **Persetujuan eksekusi run RED 2 kedaluwarsa** (`userConfirmationStatus:
  timed_out`) — sesuai instruksi, run Gradle **tidak diulang** tanpa
  permintaan pemilik. Lingkungan saat itu: proxy MITM hidup, RAM available
  ~2.3 GB, /tmp bersih (88K/512M) — kegagalan bukan karena /tmp atau proxy.
- Atas keputusan pemilik 2026-12-02 00:20 WIB, verifikasi dipindah ke
  GitHub Actions CI (push ke main) — dan seluruh pembuktian RED→GREEN
  Fase 12 dilakukan di sana. Run lokal perbaikan-3 (1 class) juga gagal
  di infrastruktur (executor crash, 0 test berjalan).

## 10. Serahan ke Fase 13 (dan ke koordinator saat lanjut)

1. **Fase 12 SELESAI** — U-01..U-05 diimplementasikan (commit `d8fabef`)
   dan terverifikasi hijau penuh di CI (GREEN run 4, 46753646949, 558/558;
   android-ci 46753646982 Success). Detail di `12-IMPLEMENTATION.md`.
2. `requiresUploadConsent` default-true + doktrin S-6 masih menunggu
   Agent 14 catat di `docs/DECISIONS.md`.
3. Kamus v2 tetap DITAHAN (G-4).
4. K2/K5 menunggu; A-15/A-16/A-17 menunggu Agent 0; A5-B23 → Fase 15;
   A5-B29 → Fase 15; idempotensi POST `AiClient` → Fase 13.
5. Tindak lanjut K1 (lisensi geocoding Open-Meteo — keputusan pemilik
   masih menunggu).
6. U-06 (destinasi dinamis CORE-13/14) dan U-07 (deep-link cuaca bypass
   `openTool`) untuk Fase 13/15.
7. `scripts/check-secrets.sh` dipasang ke CI oleh Agent 17 (Fase 17).
8. KSP NPE muncul 6x dalam rangkaian CI terakhir — investigasi tersendiri
   sebelum android-ci bisa hijau andal (pertama kali muncul di run yang
   tetap Success pada GREEN run 4).
9. JobQueueAndManagerTest flaky — kandidat guard per-child di
   `FileStorageManager.clearTempCache()` masih menunggu keputusan
   (mekanisme terdiagnosis, lihat `12-IMPLEMENTATION.md` §5.3).
10. Pola stale-dialog laten di 6 file test lain — terapkan filter
    `isShowing` bila ada yang kelak meng-assert ketiadaan dialog
    (lihat `12-IMPLEMENTATION.md` §5.5).

## 11. Skills & konflik

Skills repo yang dibaca dan diterapkan sebelum menulis test: root
`harimu-android-dev`, `android-testing`, `api-and-interface-design`,
`antislop` mode `during` (non-interactive default), `antislop-ui`
(bagian App & Dashboard + checklist UI); `antislop-layoutmobile`
**tidak diterapkan** — skill itu sendiri menyatakan scope web-only dan
"Do not apply this skill to HariMu Android layout work". `api-endpoint-creator`
tidak pernah dipakai. **Tidak ada konflik skill-vs-dokumen** yang ditemukan.
Catatan: `android-testing` menganjurkan `runTest`/`kotlinx-coroutines-test`
(tidak ada di repo) — test memakai Robolectric + helper `waitUntil`
mengikuti pola `HariMuUiAndNavigationTest` yang sudah terbukti; Compose
UI-test v2 tidak tersedia (tanpa `ui-test-junit4`).
