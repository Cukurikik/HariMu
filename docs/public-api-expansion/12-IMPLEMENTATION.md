# FASE 12 — UI/UX INTEGRATION — IMPLEMENTATION

**Tanggal:** 2026-12-01–02 · **Agen:** Agent 12 (UI/UX Engineer) + agen perbaikan-1/2/3 ·
**Status: SELESAI & TERVERIFIKASI — GREEN 558/558 di CI**

**Ringkasan satu baris:** audit U-01..U-07 selesai; U-01..U-05 diimplementasikan
dan terverifikasi hijau penuh di GitHub Actions CI (unit-tests 558/558,
android-ci Success); U-06/U-07 sengaja tidak diperbaiki dan tercatat untuk
Fase 13/15; registry tetap 191 tool; tidak ada perubahan arsitektur.

## 1. Angka verifikasi (final)

| Pemeriksaan | Hasil | Baseline Fase 11 |
|---|---|---|
| Full suite `:app:testDebugUnitTest` (unit-tests run **46753646949**, job 143023194744, head `36d4dfe`) | **TOTAL=558, FAILURES=0, ERRORS=0, SKIPPED=0** — dibaca koordinator dari log CI asli (`~/workspace/harimu-local-logs/12-ci-green-run4-log.txt`) | 552 test |
| Workflow `android-ci` (run **46753646982**, head `36d4dfe`) | **conclusion Success** — ktlint lolos, build APK lolos, instrumented tests lolos, gateway tests + typecheck lolos | — |
| ktlint (file yang diubah Fase 12) | **0 pelanggaran** di setiap push (d8fabef, cf6ba7d, 8607d60, 36d4dfe) | 0 |
| `scripts/check-secrets.sh` | **exit 0** (bersih) di setiap push | bersih |
| Test baru Fase 12 | **+6** (552 → 558): 3 di `SecurityConsentPolicyTest` + 3 di `ConsentDestinationUiTest` | — |

Catatan jujur: **tidak satu pun run test lokal yang pernah berhasil** di Fase 12
(7 percobaan RED lokal + 1 percobaan lokal perbaikan-3, semuanya gagal di
infrastruktur — Gradle Test Executor crash/timeout 120 dtk, Kotlin daemon
gagal connect, NPE internal `TestResultProcessor.resultProcessor is null`;
0 test berjalan, 0 XML). Seluruh verifikasi RED→GREEN Fase 12 dilakukan di
GitHub Actions CI, atas keputusan pemilik 2026-12-02 00:20 WIB ("Ya, push ke
main dan jalankan di CI"). TOTAL dihitung koordinator dari log CI, bukan dari
folder XML lokal.

## 2. Temuan — status akhir

| # | Temuan | Tingkat | Status akhir |
|---|---|---|---|
| U-01 | Dialog consent tidak pernah muncul untuk tool dedicated lama | Tinggi (privasi) | **SELESAI** — gate di `openTool` + destinasi jujur; hijau di GREEN run 4 (46753646949) |
| U-02 | Tool gelombang 2 (CORE-22/23/24) tidak masuk bagian "Baru" | Sedang | **SELESAI** — `NEW_TOOL_IDS` diperluas; hijau di GREEN run 4 |
| U-03 | Label kategori/kesulitan Trivia hardcode ID/EN | Rendah (i18n) | **SELESAI** — string pindah ke `strings.xml`; hijau di GREEN run 4 |
| U-04 | Sufiks "votes"/"suara" Radio hardcode | Rendah (i18n) | **SELESAI** — plurals `radio_votes`; hijau di GREEN run 4 |
| U-05 | Sumber USGS berbahasa Indonesia di mode EN | Rendah (i18n) | **SELESAI** — sumber per bahasa; hijau di GREEN run 4 |
| U-06 | CORE-13/14: dialog consent menampilkan host gateway padahal data bisa pergi langsung | Rendah–Sedang | **TERBUKA** — butuh destinasi dinamis per provider efektif; Fase 13/15 |
| U-07 | Deep-link cuaca bypass `openTool` | Rendah | **TERBUKA (tidak berbahaya saat ini)** — NUS-02 opt-out; dicatat bila NUS-02 kelak wajib consent |

Detail temuan (bukti, aturan klasifikasi data, penilaian per fitur,
penilaian G-01..G-09) ada di `12-UX-INTEGRATION-REVIEW.md` — tidak diulang
di sini kecuali yang berubah selama implementasi.

## 3. Implementasi U-01..U-05 (commit d8fabef, 10 file)

### 3.1 U-01 — Gate consent di `openTool`

- `MainActivity.kt:250` — state baru `pendingDedicatedTool: Tool?`
  (`remember { mutableStateOf<Tool?>(null) }`).
- `MainActivity.kt:308-314` — di `openTool`, bila tool dedicated dan
  `requiresNetwork && requiresUploadConsent` dan belum ada consent, simpan
  ke `pendingDedicatedTool` (jangan navigasi dulu); bila sudah consent,
  navigasi seperti biasa.
- `MainActivity.kt:636-645` — blok dialog: `pendingDedicatedTool?.let` →
  `UploadConsentDialog(onConfirm = { pendingDedicatedTool = null;
  scope.launch { setAiUploadConsent(true); navigate } }, onDismiss =
  { pendingDedicatedTool = null }, isEnglish = settings.isEnglish,
  directDestination = pendingTool.consentDestination)`. Pola meniru gate
  ToolScreen (`ToolScreen.kt:637-650`). `openTool` adalah satu-satunya
  choke point (Beranda, Katalog, Favorit, Riwayat, Nusantara Hub) — satu
  gate menutup semua jalur masuk tool dedicated.
- `CoreAndVideoTools.kt:270` — `DedicatedTool` mendapat parameter baru
  `override val consentDestination: String? = null` (properti sudah ada di
  interface `Tool`, `ToolModels.kt:302`, default null).
- Destinasi per tool (aturan klasifikasi §4 review: **teks bebas yang
  diketik = data pengguna; pilihan dari katalog publik bukan data
  pribadi**):
  - Wajib consent + destinasi: NUS-06 →
    `doa-doa-api-ahmadramadhan.fly.dev`, NUS-07 →
    `api-sekolah-indonesia.vercel.app`, NUS-08 → `hibersunda.vercel.app`,
    NUS-09 → `kunci-tts-api.vercel.app`
    (`feature/tools/NusantaraTools.kt:93,106,119,132`); CORE-15 →
    `api.myquran.com` (`CoreAndVideoTools.kt:217`); CORE-16 →
    `alamat.thecloudalert.com` (`CoreAndVideoTools.kt:230`); CORE-24 →
    `de1.api.radio-browser.info` (`DiscoveryTools.kt:828` — Radio tidak
    pernah menyentuh gateway, jadi tanpa destinasi ini dialognya akan
    menyesatkan).
  - Opt-out (`requiresUploadConsent = false`): NUS-01/02/03/04/05/10/11/12
    (`NusantaraTools.kt:28,41,54,67,80,145,158,171`).
- CORE-24 juga mendapat test policy sendiri
  (`radioInternet_wajibConsent_denganDestinasiRadioBrowser`) — total test
  policy Fase 12 menjadi 3, bukan 2 seperti rencana awal audit.

### 3.2 U-02 — Gelombang 2 masuk "Baru"

- `HomeScreen.kt:643-646` — `NEW_TOOL_IDS` ditambah `"CORE-22",
  "CORE-23", "CORE-24"` (kini CORE-17..21 + NUS-13 + CORE-22/23/24).
  Lencana BARU di pencarian mengikuti otomatis (`isNew = tool.id in
  NEW_TOOL_IDS`, baris 196).

### 3.3 U-03 — Label Trivia ke `strings.xml`

- `TriviaScreen.kt:56` — `val resources = LocalContext.current.resources`;
  `categoryLabel`/`difficultyLabel` (`:316` dst.) memakai
  `resources.getString(R.string.trivia_mixed / trivia_category_* /
  trivia_difficulty_*)`; string baru ID + EN di `values/strings.xml` dan
  `values-en/strings.xml` (9 kategori + 3 kesulitan + `trivia_mixed`).

### 3.4 U-04 — Sufiks Radio ke plurals

- `RadioScreen.kt:294` — `resources.getQuantityString(R.plurals.radio_votes,
  station.votes, station.votes)`; plurals `radio_votes` baru (ID + EN) —
  plurals pertama di repo.

### 3.5 U-05 — Sumber USGS per bahasa

- `DiscoveryTools.kt:554,556` — sumber USGS kini per bahasa lewat pola
  `sourceLine(isEnglish, ...)` yang sudah ada (`:87`): EN `"USGS
  (earthquake.usgs.gov), public domain data"`, ID `"USGS
  (earthquake.usgs.gov), data domain publik"`.

## 4. Perjalanan RED → GREEN (semua angka dari log CI asli)

| Langkah | Run / commit | Hasil | Isi |
|---|---|---|---|
| Push awal (Fase 7A–11 + RED test) | `74a1774` (202 file) + `6019e13` (hapus `CatalogMediaStubs.kt`) | — | Remote HEAD terverifikasi; 362/362 file `.kt`+`.xml`+build byte-identik dengan working tree |
| CI run 1 | unit-tests 46702552877 | Gagal compile, 0 test | **KSP NPE** Room (`ApplicationManager.getApplication()` null) — RED belum terbukti; android-ci gagal ktlint 1 import tak terpakai di test baru |
| Perbaikan ktlint | `28a1ec1` | — | Hapus import tak terpakai |
| CI run 2 | unit-tests 46705089585 | **TOTAL=558, FAILURES=6** | **RED TERBUKTI** (log dibaca koordinator, job 142848902426): 5 gagal sesuai prediksi (dialog consent NUS-06, kartu Baru CORE-22/23/24, 3 test policy consent) + 1 tak terduga: NUS-01 — test menunggu tag `nusantara_quake_card` (kartu hub) padahal layar gempa memakai `earthquake_latest_card` |
| Implementasi U-01..U-05 | `d8fabef` (10 file) | — | §3 di atas + perbaikan tag NUS-01 → `earthquake_latest_card` (harness test saja, tanpa perubahan kode produksi); ktlint 0, check-secrets bersih |
| GREEN run 1 | unit-tests 46728027671 | **TOTAL=558, FAILURES=3** | 3 test policy HIJAU. Sisa 3 UI: (1) body dialog tak ditemukan — **locale**: Robolectric default en-US, `stringResource` ambil EN, test cari ID (HariMuApp tidak mengatur locale); (2) kartu Baru CORE-22 tak terjangkau — `scrollUntilTag` hanya vertikal, section Baru LazyRow horizontal, CORE-22 posisi ke-7; (3) NUS-01 — fetch BMKG asli tak selesai dalam wait ~3 dtk |
| Perbaikan-1 | `cf6ba7d` (1 file test) | — | `@Config(qualifiers = "in-rID-w360dp-h640dp")` di 3 test; helper scroll horizontal `scrollNewRowUntilTag`; wait NUS-01 300 iterasi (~15–20 dtk) |
| GREEN run 2 | unit-tests 46735638195 | **TOTAL=558, FAILURES=3** (orang berbeda) | Baru + host/body dialog HIJAU (locale & scroll terbukti). Sisa: (1) klik "Batal" — `findByText` mengembalikan node teks tanpa OnClick (aksi ada di node tombol induk); (2) NUS-01 tetap gagal meski wait 15–20 dtk — **bukan masalah waktu tunggu**; (3) `JobQueueAndManagerTest#cancelJobMarksCancelledClearsTempAndPromotesQueuedJob` gagal BARU di luar scope Fase 12 — diduga flaky |
| Perbaikan-2 | `8607d60` (1 file test) | — | `clickNode` naik ke ancestor berclickable (`SemanticsNode.parent`); NUS-01: **seed cache gempa** (lihat §5.1); JobQueue tidak diperbaiki (lihat §5.3) |
| GREEN run 3 | unit-tests 46743844420 | **TOTAL=558, FAILURES=1** | Hanya `assertNull` baris 73 "Dialog must be gone after Batal". NUS-01 HIJAU, Baru HIJAU, JobQueue TIDAK kambuh |
| Perbaikan-3 | `36d4dfe` (1 file test) | — | Filter `.filter { it.isShowing }` + polling terbatas sesudah klik Batal (lihat §5.2) |
| **GREEN run 4** | unit-tests **46753646949** (job 143023194744) | **TOTAL=558, FAILURES=0, ERRORS=0, SKIPPED=0** | **FASE 12 HIJAU PENUH.** android-ci run **46753646982 conclusion Success** (ktlint, build APK, instrumented, gateway semua lolos) |

Android-ci gagal di step unit test pada GREEN run 1–3 (kegagalan test yang
sama dengan unit-tests run); pada GREEN run 4 android-ci Success penuh.
KSP NPE muncul di android-ci pada run 1, run 2, GREEN run 1–3, dan GREEN
run 4 — lihat §6.

## 5. Keputusan & penyimpangan

### 5.1 Seed cache NUS-01 (perbaikan-2) — penyimpangan dari "fetch live"

Bukti yang dikumpulkan agen perbaikan-2: **tidak satu pun test di
`app/src/test` melakukan network call sungguhan** (grep `HarimuHttp.get` /
`OkHttpClient(` / `URL(` / `HttpURLConnection` di test = kosong;
`HarimuHttpTest` memakai fake clock; tanpa MockWebServer di repo). NUS-01
adalah satu-satunya test yang bergantung pada fetch BMKG live di JVM
Robolectric CI — dan tidak ada bukti fetch live pernah berhasil di sana.
Navigasi sendiri tidak dicurigai (jalur hub → `openTool` →
`navigateToStudio` sama dengan test NUS-06 yang sudah hijau; cabang
NUS-01 sinkron, opt-out, tanpa gate).

Solusi yang dipakai (bukan saran awal "FakeQuakeApi via setTestContent",
yang akan memutus bukti navigasi): **seed `ApiCache`** sebelum ketuk
NUS-01 — `seedGempaCache()` (`ConsentDestinationUiTest.kt:108,148-151`)
memanggil `apiCache.putRaw(apiCache.key("NUS-01", <suffix>), "NUS-01",
"BMKG", <json>, CacheTtlClass.SHORT)` untuk ketiga feed
(`latest`/`recent`/`felt`). Payload = **respons BMKG asli yang direkam
2026-11-26** (fixture yang sama dipakai `NusantaraTest` dan lolos di CI;
`felt` memakai fixture recent — bentuk respons dan parser sama).
`EarthquakeRepository.loadDetailed()` membaca cache dulu via `getOrFetch`
dan tidak menyentuh network bila cache segar. Alur tetap end-to-end:
navigasi asli, ViewModel asli, repository asli — hanya sumber datanya
cache (kontrak offline C-05/F-6). Assertion tidak berubah; wait
dikembalikan ke default 60 iterasi. Risiko sisa yang dicatat agen: bila
seeding cache gagal karena alasan yang tak terlihat dari kode, test gagal
lagi dengan gejala sama — tidak terjadi di GREEN run 3 dan 4.

### 5.2 Koreksi bytecode `isShowing` (perbaikan-3) — premis brief SALAH

Diagnosis awal koordinator untuk GREEN run 3: `collectAllWindowSemanticsNodes`
menambahkan `ShadowDialog.getLatestDialog()` tanpa syarat, dan dialog yang
sudah di-dismiss masih mengembalikan tree semantics lamanya. Agen
perbaikan-3 memverifikasi dari **bytecode Robolectric 4.16.1**
(`shadows-framework-4.16.1.jar`, jar persis yang dipakai CI, via `javap`)
dan menemukan koreksi penting:

- `ShadowDialog.dismiss()` **HANYA** menandai `hasBeenDismissed = true` +
  memanggil dismiss asli. Ia **TIDAK** mengeluarkan dialog dari
  `shownDialogs` dan **TIDAK** mengosongkan `latestDialog` (keduanya baru
  bersih di `reset()`).
- `getShownDialogs()` mengembalikan list mentah itu apa adanya.

**Premis brief ("getShownDialogs() sudah mengecualikan yang di-dismiss")
SALAH untuk 4.16.1.** Sekadar membuang `getLatestDialog()` tidak akan
memperbaiki apa pun. Filter yang benar adalah `Dialog.isShowing` (field
`mShowing`, di-set `false` oleh dismiss() asli). Perbaikan:
`ConsentDestinationUiTest.kt:266-268` — gabungan
`getShownDialogs() + getLatestDialog()` difilter
`.filter { it.isShowing }`, dengan KDoc yang menjelaskan bukti bytecode-nya
(`:247-258`); `flushMainUi(activity, frames = 8)` yang fixed sesudah klik
Batal diganti polling terbatas `waitUntilNodes(activity) { findByText(nodes,
"Host: ...") == null }` (maks 60 iterasi, `:71-79`). **Assertion tidak
berubah** (teks, pesan, isi assert sama persis). Bukti pendukung: kegagalan
GREEN run 3 ada di baris 73, SETELAH assert hub lolos — bila klik Batal
mengenai tombol Confirm, test sudah berpindah layar dan assert hub yang
gagal duluan; jadi klik Batal memang benar, dismiss terpanggil dengan
benar, yang salah hanya koleksi node-nya.

### 5.3 JobQueueAndManagerTest flaky — TIDAK diperbaiki (isu terpisah)

Gagal 1x di GREEN run 2, lolos di RED run, GREEN run 1, GREEN run 3,
GREEN run 4, dan semua full suite lokal (505/518/530/544/552) — flaky,
1 kegagalan dalam 3 run CI terakhir saat itu. Mekanisme terdiagnosis
(agen perbaikan-2, terverifikasi dari kode + bytecode stdlib 2.2.21):

- `FileStorageManager.clearTempCache()` (`FileStorageManager.kt:181-184`)
  melakukan `tempDir.listFiles()?.forEach { it.deleteRecursively() }`
  **tanpa guard per-child** (bandingkan `cleanupJobTemp` di `:51` yang
  menjaga `dir.exists()`).
- `File.deleteRecursively()` = `walkBottomUp()`; konstruktor
  `FileTreeWalk$DirectoryState` punya `require(root.isDirectory)`
  ("rootDir must be verified to be directory beforehand") — assertion
  aktif hanya dengan `-ea` (JVM test; di perangkat assertion mati, jadi
  produksi tidak pernah kena).
- Race: child (`job_<id>`) terhapus antara `listFiles()` dan walk — mis.
  oleh coroutine `ToolJobWorker` yang memanggil `cleanupJobTemp(jobId)`
  (`ToolJobWorker.kt:214`) sementara `tearDown()` menjalankan
  `clearTempCache()`. Job ID `UUID.randomUUID()` (tanpa tabrakan antar
  test) dan fork sekuensial (`forkEvery = 1`) → race intra-test dengan
  jendela kecil, konsisten dengan sifat flaky.

**Perbaikan yang diusulkan tapi BELUM diputuskan/diterapkan:** tambah guard
`exists()`/`isDirectory` per child di `clearTempCache`, meniru
`cleanupJobTemp`. Bila kambuh, koordinator/Fase 13 memutuskan: terapkan
guard atau re-run. Bukan kegagalan Fase 12.

### 5.4 Harness dialog multi-window (ditemukan saat RED)

Versi pertama `ConsentDestinationUiTest` mengumpulkan node semantics hanya
dari `activity.window.decorView` — tetapi AlertDialog Compose hidup di
window dialog terpisah, jadi test tidak akan pernah melihat dialog, di RED
maupun GREEN. Diperbaiki dengan `collectAllWindowSemanticsNodes()`
mengikuti preseden repo (`P13UxAndAccessibilityTest`:
`ShadowDialog.getShownDialogs()` + `getLatestDialog()` +
`WindowInspector.getGlobalWindowViews()`); assertion tidak berubah —
perbaikan harness, bukan pelemahan.

### 5.5 Pola stale-dialog laten di 6 file test lain — TIDAK disentuh

`P13UxAndAccessibilityTest`, `AudioForgeAndStudioTest`,
`B12SettingsCloudAiSecurityTest`, `DesignSystemComponentTest`,
`ImageForgeAndMatrixTest`, `JobCenterAndMigrationTest` memakai pola
`getShownDialogs() + getLatestDialog()` yang sama dan punya staleness laten
yang sama — tidak disentuh sesuai lingkup, karena tak satu pun meng-assert
ketiadaan dialog. Bila suatu saat ada yang meng-assert itu, terapkan
filter `isShowing` yang sama.

### 5.6 Yang sengaja tidak diubah (dari review §7, tetap berlaku)

Label ID/EN di dalam ringkasan hasil tool (pola result-text repo-wide);
baris stasiun Radio clickable + tombol putar (redundansi minor); consent
per provider (pekerjaan desain bila pemilik menginginkannya); K4
(A-02/E-12 lirik) — penjadwalan Agent 0 / fase berikutnya.

## 6. KSP NPE — masalah terpisah, bukan cacat kode aplikasi

`ApplicationManager.getApplication()` null di dalam KSP (pemrosesan
anotasi Room) pada runner GitHub, **6x dalam rangkaian CI terakhir**
(unit-tests run 1; android-ci run 2, GREEN run 1–3, dan GREEN run 4).
Pada **GREEN run 4 ini PERTAMA KALINYA muncul pada run yang tetap
Success** — 2 annotation error di android-ci run 46753646982, tidak
menggagalkan. Ini menguatkan bahwa KSP NPE adalah flakiness infrastruktur
CI yang non-deterministik (diduga pemrosesan inkremental KSP / reuse
daemon/worker di runner), bukan cacat kode: tidak ada file/baris aplikasi
yang diimplikasikan, dan run yang sama bisa Success walau annotation-nya
muncul. Butuh investigasi tersendiri sebelum android-ci bisa hijau andal
(kandidat: pemrosesan inkremental KSP, reuse daemon/worker) — diserahkan
ke Fase 13/17. **Unit-tests workflow adalah sinyal otoritatif untuk test;
android-ci bisa gagal KSP NPE walau test hijau.**

## 7. Test

| File | Test | Yang dibuktikan | Status |
|---|---|---|---|
| `SecurityConsentPolicyTest.kt` (+3) | `oldDirectToolsYangMengirimDataPengguna_wajibConsent_denganDestinasiJujur` | NUS-06/07/08/09 + CORE-15/16 wajib consent + destinasi benar | HIJAU (GREEN run 1–4) |
| | `oldDirectToolsTanpaDataPengguna_bolehOptOut` | NUS-01/02/03/04/05/10/11/12 opt-out + tanpa destinasi | HIJAU (GREEN run 1–4) |
| | `radioInternet_wajibConsent_denganDestinasiRadioBrowser` | CORE-24 wajib consent + destinasi `de1.api.radio-browser.info` | HIJAU (GREEN run 1–4) |
| `ConsentDestinationUiTest.kt` (baru, Robolectric + MainActivity) | `dedicatedToolYangMengirimData_menampilkanDialogDenganDestinasiBenar` | Ketuk NUS-06 → dialog "Host: doa-doa-api-ahmadramadhan.fly.dev" + body direct; "Batal" → tetap di hub, dialog hilang | HIJAU (GREEN run 4; merah di RED + GREEN run 1–3, lihat §4) |
| | `dedicatedToolTanpaDataPengguna_membukaLayarLangsungTanpaDialog` | Ketuk NUS-01 → layar gempa langsung, tanpa dialog | HIJAU (GREEN run 3–4; merah di RED + GREEN run 1–2) |
| | `bagianBaru_menampilkanToolGelombang2` | `home_new_card_CORE-22/23/24` ada di Beranda | HIJAU (GREEN run 2–4; merah di RED + GREEN run 1) |

Total suite: **558/558, 0 failures, 0 errors, 0 skipped** (GREEN run 4).
Tidak ada test yang dilemahkan, di-`@Ignore`, atau dihapus di Fase 12 —
setiap perbaikan adalah perbaikan harness/implementasi, assertion tidak
berubah.

## 8. File diubah / dibuat (Fase 12)

| Commit | File | Perubahan |
|---|---|---|
| `74a1774` (push awal) | 202 file | Semua kode+test+dok Fase 7A–11 + RED test Fase 12 (`SecurityConsentPolicyTest` +3, `ConsentDestinationUiTest` baru) |
| `6019e13` | `CatalogMediaStubs.kt` | Dihapus (cleanup F-14 Fase 7C) |
| `28a1ec1` | `ConsentDestinationUiTest.kt` | Hapus import tak terpakai (ktlint) |
| `d8fabef` | `MainActivity.kt`, `HomeScreen.kt`, `CoreAndVideoTools.kt`, `DiscoveryTools.kt`, `NusantaraTools.kt`, `RadioScreen.kt`, `TriviaScreen.kt`, `res/values/strings.xml`, `res/values-en/strings.xml`, `ConsentDestinationUiTest.kt` | Implementasi U-01..U-05 + perbaikan tag NUS-01 |
| `cf6ba7d` | `ConsentDestinationUiTest.kt` | Perbaikan-1: locale `in-rID`, scroll horizontal Baru, wait 300 iterasi |
| `8607d60` | `ConsentDestinationUiTest.kt` | Perbaikan-2: `clickNode` ancestor berclickable + seed cache NUS-01 |
| `36d4dfe` | `ConsentDestinationUiTest.kt` | Perbaikan-3: filter `isShowing` + polling terbatas sesudah Batal |
| (dokumen ini) | `12-IMPLEMENTATION.md`, `12-UX-INTEGRATION-REVIEW.md` (status) | Dokumentasi penutup Fase 12 |

Tidak ada perubahan `.github/workflows/*` (403 — GitHub App tanpa izin
Workflows; tetap local-only). Tidak ada perubahan `ToolRegistry.kt`
(registry tetap 191 tool; tidak ada tool baru Fase 12).

## 9. Serahan ke Fase 13

1. **U-06** (destinasi dinamis CORE-13/14) dan **U-07** (deep-link cuaca
   bypass `openTool`) — terbuka, untuk Fase 13/15. U-07 tidak berbahaya
   saat ini (NUS-02 opt-out); bila NUS-02 kelak wajib consent, gate harus
   menutup jalur deep-link juga.
2. **KSP NPE 6x** — investigasi tersendiri (lihat §6) sebelum android-ci
   bisa hijau andal; kandidat: pemrosesan inkremental KSP, reuse
   daemon/worker di runner.
3. **JobQueue flaky** — kandidat guard per-child di
   `FileStorageManager.clearTempCache()` (§5.3) masih menunggu keputusan;
   bila kambuh, terapkan guard atau re-run.
4. **Kamus v2 (F-10) tetap DITAHAN (G-4)** — Agent 17 harus memastikan
   tidak ada APK lama di lapangan sebelum rilis gateway + APK bersama.
5. **E-15 uji POST K3** — pemilik mengizinkan uji POST ke Worker produksi
   (LibreTranslate `/translate`, LanguageTool `/v2/check`, route gateway
   terautentikasi); dapat diuji dan diaktifkan di Fase 13.
6. **S-6 / `requiresUploadConsent` default-true** — masih menunggu Agent 14
   mencatat keputusan ini di `docs/DECISIONS.md` (bersama keputusan gate
   G-1..G-8 dan K1/K3/K4).
7. **Pola stale-dialog laten** di 6 file test (§5.5) — terapkan filter
   `isShowing` bila ada yang kelak meng-assert ketiadaan dialog.
8. **K2/K5** masih menunggu keputusan pemilik; **A-15/A-16/A-17** menunggu
   keputusan gelombang Agent 0; **A-02/E-12** (K4=D) penjadwalan Agent 0 /
   fase berikutnya; **A5-B23 → Fase 15; A5-B29 → Fase 15**; idempotensi
   POST `AiClient` + pembatalan in-flight `AiClient.blockingCall`
   (residu Fase 10) → Fase 13; **tindak lanjut K1** (lisensi geocoding
   Open-Meteo — keputusan pemilik masih menunggu).
9. **Verifikasi lokal tetap tidak andal** di VM ini (RAM ~7,9 GB; semua run
   lokal Fase 12 gagal di infrastruktur). CI adalah rute verifikasi sampai
   ada mesin build yang lebih besar (VPS/UpCloud — keputusan pemilik
   menunggu).
10. `scripts/check-secrets.sh` dipasang ke CI oleh Agent 17 (Fase 17).

## 10. Skills & konflik

Skills repo yang dibaca: root `harimu-android-dev`,
`api-and-interface-design` (bagian kontrak antarmuka relevan dengan gate
consent sebagai kontrak antar-lapisan: `DedicatedTool.consentDestination`
sebagai data kontrak, bukan string ad-hoc; backward compatibility dijaga
dengan parameter default `null`). `api-endpoint-creator` tidak pernah
dipakai. **Tidak ada konflik skill-vs-dokumen** yang ditemukan. Catatan:
`api-and-interface-design` menganjurkan Retrofit/Hilt/UseCase — tidak ada
di repo; yang dipakai adalah pola repo (AppContainer manual, HarimuHttp,
Room) sesuai dokumen Fase 6/batch.
