# 16 — INDEPENDENT CODE REVIEW

**Fase 16 — Independent Code Review, Big Task "HariMu Public API Expansion"**
**Tanggal:** 2026-12-02 (siang WIB) · **Reviewer:** Agent 16 (independen dari implementasi)
**Ruang lingkup:** seluruh implementasi Fase 7A–15 di `~/workspace/harimu` (kode, bukan ringkasan agent lain) + gateway `backend/ai-gateway/` + dokumentasi pendukung.
**Status remote saat review:** HEAD remote `68b141d` (push Fase 15 BERHASIL — 3 file, 2026-12-02 11:16 WIB; keadaan "push tertahan" di handover Fase 15 sudah teratasi). Local HEAD git masih basi (`6092ac6`); working tree berisi seluruh pekerjaan Fase 12–16 yang belum ter-commit.

---

## 1. Ringkasan eksekutif

**Vonis keseluruhan: LAYAK LANJUT ke Fase 17, dengan 2 temuan HIGH yang wajib ditangani sebelum rilis berikutnya.**

Kualitas kode implementasi secara umum **tinggi**: penanganan `CancellationException` benar di hampir semua jalur baru, SecretBox + migrasi token + validasi `state` OAuth sudah hidup (bukan sekadar dokumen), guard `duplicateIds()` di registry nyata, dan kontrak idempotensi C-16 diimplementasikan dengan benar di kedua sisi. Tidak ada temuan **CRITICAL** (tidak ada kebocoran kredensial, tidak ada bypass keamanan yang dapat dieksploitasi, tidak ada korupsi data pengguna).

Dua temuan HIGH bukan cacat logika di kode aplikasi, melainkan **jalur rilis dan satu jalur pemutaran yang patah**:

1. **HIGH — Pipeline deploy gateway patah: "Workers Builds: harimu-ai-gateway" gagal instan (0 detik) di SEMUA head yang diperiksa** (36d4dfe Fase 12, daa12ce Fase 13, 612dc44 Fase 14, 68b141d Fase 15). Tidak ada `wrangler deploy` manual yang tercatat di dokumen fase mana pun. Bukti kuat produksi **belum menjalankan kode gateway Fase 13**: probe live Fase 13 menemukan `/v1/translate` 501 **dan kuota tetap terpotong** — persis perilaku kode lama sebelum perbaikan urutan provider-sebelum-kuota. Artinya perbaikan C-16 (idempotensi), kamus v2, dan urutan kuota **ada di repo tapi belum hidup di produksi**.
2. **MEDIUM (naik ke HIGH bila pengukuran membuktikan mayoritas stasiun terdampak) — Radio (CORE-24) kemungkinan gagal memutar stream `http://` tanpa pesan error apa pun.** `RadioScreen.kt:71` memakai `ExoPlayer.Builder(context)` default (HttpURLConnection) dan `network_security_config.xml` melarang cleartext kecuali localhost — stream `http://` (umum di data Radio-Browser) akan gagal, dan tidak ada listener `onPlayerError`: kegagalan pemutaran **diam**.

Temuan lain: **1 MEDIUM** (celah pembatalan di `HarimuHttp` — satu-satunya lapisan bersama yang belum memakai pola F4), **14 LOW**, dan beberapa INFORMATIONAL. Semua temuan LOW/INFO adalah cacat nyata dengan bukti file:line, tetapi tidak memblokir rilis.

**Angka yang saya hitung ulang sendiri (bukan dari laporan fase):**

| Pemeriksaan | Hasil saya | Metode |
|---|---|---|
| Registry | **191 tool, 0 ID duplikat** | `ToolRegistry.duplicateIds()` + `ToolRegistryTest` (191) + hitung `id =`/`AliasTool(` dari kode |
| @Test unit | **579** | `grep -rn "@Test" app/src/test/java` |
| @Test instrumented | **22** | `grep -rn "@Test" app/src/androidTest/java` |
| @Ignore | **0** | grep kedua direktori test |
| Gateway vitest | **51/51 lolos** | `npm test` dijalankan sendiri (7,7 dtk) |
| Gateway typecheck | **bersih** | `npm run typecheck` dijalankan sendiri |
| check-secrets | **exit 0** | `bash scripts/check-secrets.sh` dijalankan sendiri |
| `.lockfile` | **0** | belum ada dependency locking (tugas Fase 17) |
| `.collectAsState()` di main | **0** (77× `collectAsStateWithLifecycle`) | grep |

**Batasan review (jujur):** tidak ada full-suite Gradle lokal (RAM VM tidak cukup — rute verifikasi yang sah adalah CI), tidak ada uji instrumented/emulator, tidak ada probe gateway produksi dengan token (tidak ada token valid di tangan reviewer; tidak memfabrikasi), tidak ada akses dashboard Cloudflare (penyebab pasti gagalnya Workers Builds tidak dapat dilihat dari API — hanya gejala 0-detiknya), tidak ada pengujian radio di perangkat (tidak ada emulator/KVM).

---

## 2. Temuan

### 2.1 HIGH

#### H-01 — Deploy gateway tidak pernah berhasil sejak setidaknya Fase 12; kode gateway Fase 7B–13 belum hidup di produksi

- **Lokasi:** `backend/ai-gateway/` (seluruhnya) + check-run GitHub "Workers Builds: harimu-ai-gateway".
- **Bukti (diperiksa langsung via API GitHub, tanpa membaca log CI):**
  - Check-runs per head, semuanya `Workers Builds: harimu-ai-gateway | completed | failure`, dengan `started_at == completed_at` (gagal dalam <1 detik — bukan error kompilasi, melainkan kegagalan instan, mis. konfigurasi build):
    - `36d4dfe` (Fase 12): started=completed `2026-12-01T21:53:27Z`
    - `daa12ce` (Fase 13): started=completed `2026-12-02T01:10:37Z`
    - `612dc44` (Fase 14): started=completed `2026-12-02T03:13:43Z`
    - `68b141d` (Fase 15, HEAD saat ini): `failure` (4 check lain: 2 success, 2 in_progress saat diperiksa)
  - Keempat check lainnya (unit tests, android-ci, instrumented, gateway tests & typecheck) **success** di head yang sama — jadi bukan masalah repo umum.
  - `grep -rn "wrangler deploy" docs/public-api-expansion/*.md` → **tidak ada satu pun** catatan deploy manual; satu-satunya penyebutan "Workers Builds" adalah handover Fase 15 (`15-INTEGRATION-REPORT.md:348`).
  - **Bukti perilaku produksi (dari laporan Fase 13, konsisten dengan gejala ini):** probe live `/v1/translate` → 501 `provider_not_configured` **dan kuota tetap terpotong**. Urutan provider-sebelum-kuota adalah perbaikan Fase 13 — bila produksi sudah menjalankan kode itu, 501 tidak boleh memotong kuota. Jadi produksi masih menjalankan kode pra-Fase-13.
- **Dampak:** semua perbaikan gateway Fase 7B–13 tidak efektif di lapangan: (a) C-16 idempotensi — retry POST tetap bisa memotong kuota dua kali / menduplikasi video-job; (b) kamus v2 — klien mem-parse dengan toleransi v1 (berfungsi, tetapi fitur `synonyms`/`audioUrl`/`truncated` tidak ada); (c) 501 tetap memotong kuota di 9 handler. Ini juga **memblokir syarat G-4** (rilis kamus v2 hanya bersamaan gateway + APK): gateway tidak bisa dibilang "ter-deploy" sampai build ini hijau.
- **Rekomendasi:** Fase 17 (atau tugas gateway khusus, sebelum rilis apa pun yang bergantung pada gateway): (1) buka build log di dashboard Cloudflare (Build ID contoh: `ed29f3b3-70b1-4106-9cc3-510fb3cc463a`, `details_url` di check-run) dan perbaiki konfigurasi Workers Builds (root directory / build command — repo memakai monorepo `backend/ai-gateway/`, kemungkinan build menunjuk root yang salah); (2) setelah hijau, **verifikasi versi yang ter-deploy** (tambahkan endpoint `/v1/version` atau periksa header respons) dan ulangi probe live Fase 13 (translate 501 **tanpa** potong kuota; kamus mengembalikan `dict:v2`); (3) sampai saat itu, jangan klaim perbaikan gateway apa pun sebagai "live". **Pemilik: Fase 17.**

#### H-02 — (dinaikkan dari kandidat MEDIUM setelah verifikasi mekanisme) — lihat M-01 di bawah; tidak ada HIGH kedua di kode aplikasi

> Catatan klasifikasi: radio (M-01) adalah satu-satunya kandidat HIGH di kode aplikasi. Saya menahannya di MEDIUM karena prevalensi stream `http://` di data Radio-Browser belum terukur dari disk; bila Fase 17 mengukur dan menemukan mayoritas stasiun top-voted memakai `http://`, naikkan ke HIGH. Tidak ada temuan CRITICAL.

### 2.2 MEDIUM

#### M-01 — Radio (CORE-24): stream `http://` kemungkinan besar gagal diputar, dan kegagalan pemutaran tidak pernah ditampilkan ke pengguna

- **Lokasi:** `app/src/main/java/com/harimu/app/feature/tools/RadioScreen.kt:71`, `app/src/main/java/com/harimu/app/feature/tools/RadioViewModel.kt`, `app/src/main/res/xml/network_security_config.xml`.
- **Bukti:**
  - `RadioScreen.kt:71`: `ExoPlayer.Builder(context).build()` — **default**, tanpa `DataSource.Factory` kustom. Media3 default memakai `DefaultHttpDataSource` (HttpURLConnection), yang **menegakkan Network Security Config**.
  - `network_security_config.xml`: `cleartextTrafficPermitted=false` di `base-config`, kecuali `localhost`/`10.0.2.2`/`127.0.0.1`. Stream `http://` ke host arbitrer → `IOException: Cleartext HTTP traffic … not permitted`.
  - **Tidak ada filter https di mana pun:** grep `RadioViewModel.kt` untuk `https|http|urlResolved|streamUrl` → **0 hasil**; tidak ada `startsWith("https")` di `RadioScreen.kt`/`RadioViewModel.kt`.
  - **Tidak ada penanganan error pemutaran:** `Player.Listener` di `RadioScreen.kt` hanya meng-override `onIsPlayingChanged`; tidak ada `onPlayerError`. `state.error` di UI (`RadioScreen.kt:192-193`) hanya menampilkan error **pemuat daftar stasiun** (`RadioViewModel.kt:71,116`), bukan error pemutaran. Stasiun `http://` yang dipilih akan diam saja — tombol play tidak berubah, tidak ada pesan.
- **Dampak:** CORE-24 adalah fitur unggulan Fase 7C. `url_resolved` Radio-Browser secara historis banyak yang `http://` (stasiun radio kecil tidak memakai TLS). Pengguna mengetuk stasiun, tidak ada suara, tidak ada penjelasan — tampak seperti aplikasi rusak.
- **Rekomendasi (Fase 17/18):** (1) ukur prevalensi: hitung share `http://` vs `https://` di respons `topvoted` Radio-Browser; (2) preferensi https saat memilih stream (bila API menyediakan varian), atau saring `http://` keluar dengan penjelasan di UI; (3) tambahkan `onPlayerError` → tampilkan pesan error pemutaran yang jujur (mis. "Stream tidak dapat diputar"); (4) **jangan** memperbaiki dengan pengecualian cleartext untuk host arbitrer di `network_security_config.xml` — itu melemahkan postur keamanan (S-5). **Pemilik: Fase 17 (pengukuran + error surfacing) / Fase 18 (preferensi https).**

#### M-02 — `HarimuHttp.getText`/`getBytes` tidak membatalkan panggilan saat coroutine dibatalkan (pola F4 tidak diterapkan di lapisan bersama)

- **Lokasi:** `app/src/main/java/com/harimu/app/core/network/HarimuHttp.kt` (`getText`, `getBytes` memakai blocking `execute()` di dalam `withContext(Dispatchers.IO)` tanpa `call.cancel()` saat pembatalan).
- **Bukti:** pola F4 (`suspendCancellableCoroutine` + `invokeOnCancellation { call.cancel() }`) **sudah** diterapkan di `AiClient.blockingCall` (terverifikasi bersih, §3) dan `CloudUploader.execute()` — tetapi **tidak** di `HarimuHttp`, lapisan yang dipakai semua repositori API langsung (GeocodeApi, AreaLookupRepository, QuranRepository, SchoolRepository, DiscoveryApis, AiCloudTools). `RetryInterceptor` hanya me-retry GET (benar); `ThrottleInterceptor` memakai `runBlocking` (terdokumentasi, dapat diterima).
- **Dampak (dibatasi — itulah alasan ini MEDIUM, bukan HIGH):** `ToolViewModel.cancel()` (`ToolViewModel.kt:609-641`) mengatur state UI seketika (`isRunning=false`, `isCancelled=true`) — **pengguna tidak melihat hang**. Biaya: panggilan latar terus berjalan sampai `callTimeout` (TEXT 30 dtk, TEXT_SLOW 60 dtk), menahan satu thread IO + koneksi; pada jaringan buruk yang berulang, panggilan yatim menumpuk.
- **Rekomendasi:** terapkan pola F4 yang sama di `getText`/`getBytes` lewat satu helper bersama (`suspendCancellableCoroutine`), tanpa mengubah perilaku retry/timeout. Uji: batalkan panggilan lambat, pastikan `call.cancel()` terpanggil dan tidak ada thread yang tertahan. **Pemilik: Fase 17.**

### 2.3 LOW

#### L-01 — Gate consent adalah pola call-site, bukan choke point (U-07, dikoreksi dari Fase 15)

- **Lokasi:** `app/src/main/java/com/harimu/app/MainActivity.kt:274` (`navigateToStudio`), `:308-314` (`openTool`), `:595` (`RegionsRoute.onOpenWeather`).
- **Bukti & koreksi terhadap Fase 15:** (a) `navigateToStudio` adalah **fungsi lokal di dalam composable, BUKAN public** seperti yang ditulis Fase 15 — paparannya lebih sempit dari yang dilaporkan. (b) Satu-satunya gate ada di `openTool` (`:308-314`: `requiresNetwork && requiresUploadConsent` → cek `hasUploadConsent()`, bila belum ada simpan ke `pendingDedicatedTool`). (c) Bypass nyata yang tersisa: `RegionsRoute.onOpenWeather` → `navController.navigate(BmkgWeatherRoute(initialAdm4 = adm4))` (`:595`) — **tanpa gate sama sekali**, melewati `openTool`. (d) `SettingsScreen` memanggil `navigateToStudio` via `onOpenStudio` (`:413`) hanya untuk KEY_VAULT + WORKSPACE_BACKUP — keduanya lokal, tanpa jaringan (`SettingsScreen.kt:742,758`) — aman. (e) 26 cabang `navigateToStudio` semuanya tanpa pemeriksaan; setiap pemanggil baru di masa depan harus ingat meng-gate sendiri.
- **Penilaian atas pertanyaan U-07 ("apakah `adm4` data pengguna?"):** di bawah doktrin S-6 saat ini ("consent wajib setiap kali tool mengirim **data pengguna**"), `adm4` adalah **pilihan pengguna atas data publik** (kode wilayah), bukan data pengguna — dan NUS-02 (Regions) berstatus opt-out atas dasar yang sama. Jadi bypass hari ini **tidak melanggar doktrin** dan tidak berbahaya. Risiko sesungguhnya adalah **pola**: gate tersebar di call site, bukan di satu titik.
- **Rekomendasi:** jadikan `navigateToStudio` choke point: terima `Tool` (atau flag `requiresGate`) sebagai parameter dan lakukan pemeriksaan consent di dalamnya, sehingga `RegionsRoute.onOpenWeather` dan pemanggil masa depan otomatis ter-gate. Bila NUS-02 kelak menjadi wajib-consent, jalur ini sudah tertutup. **Pemilik: Fase 18.**

#### L-02 — Consent adalah satu boolean global, bukan per-destinasi (keterbatasan desain S-6)

- **Lokasi:** `app/src/main/java/com/harimu/app/core/data/SettingsRepository.kt:67,208-211` (`ai_upload_consent` di DataStore); pemanggil `setAiUploadConsent`: `AiClient.kt:215`, `SettingsScreen.kt:686` (toggle — revoke **bisa** dilakukan di Settings), `ToolScreen.kt:642`, `MainActivity.kt:641`.
- **Bukti:** sekali diberikan, grant berlaku untuk **semua tool/provider selamanya**. Dialog menampilkan destinasi sebenarnya saat pertama ditanya (S-6 terpenuhi secara harfiah), tetapi grant yang tersimpan tidak mengingat destinasi: consent untuk provider A diam-diam mengotorisasi provider B.
- **Dampak:** rendah — semua destinasi adalah provider publik yang sudah ditinjau; tetapi ini melemahkan janji "dialog menampilkan destinasi sebenarnya" bila pengguna mengira persetujuan itu spesifik.
- **Rekomendasi:** consent per-destinasi (`ai_upload_consent_<host>` atau map destinasi), dengan migrasi: grant global lama dianggap berlaku untuk semua destinasi yang sudah pernah disetujui (jangan meminta ulang semuanya sekaligus). **Pemilik: Fase 18.**

#### L-03 — `UploadQueue.processOne`: race check-then-act — dua pemanggil konkuren bisa mengunggah tugas yang sama dua kali

- **Lokasi:** `app/src/main/java/com/harimu/app/core/cloud/UploadQueue.kt` (`processOne`: baca QUEUED → tandai RUNNING; `activeUploads`/`claimStale` hanya melindungi recovery startup, bukan eksekusi konkuren).
- **Bukti:** jendela sempit — butuh worker konkuren + `processPending` manual bersamaan untuk tugas yang sama. `CancellationException` di-rethrow dengan benar (F2); `UploadRetryPolicy` 3 percobaan (2 dtk/8 dtk/30 dtk); duplikasi-pada-reschedule sudah diungkap jujur di KDoc.
- **Rekomendasi:** jadikan transisi QUEUED→RUNNING atomik di bawah `mutex` yang sama dengan `processOne`, atau klaim via `activeUploads` sebelum membaca status. **Pemilik: Fase 17.**

#### L-04 — `queue.json` korup → seluruh antrean hilang diam-diam

- **Lokasi:** `UploadQueue.kt` (`readLocked` gagal → `emptyList()`; `writeLocked` rename atomik + fallback `writeText` langsung yang non-atomik).
- **Bukti:** bila `queue.json` korup (crash saat tulis, storage penuh), `readLocked` mengembalikan daftar kosong — **semua tugas antrean hilang**, sementara berkas staged tetap ada di `cloud_queue/` (yatim, tidak pernah diunggah, tidak pernah dibersihkan). Tidak ada backup, tidak ada log peringatan yang menonjol.
- **Rekomendasi:** simpan salinan `queue.json.bak` sebelum tulis (atau tulis ke berkas `.part` lalu rename — sudah dilakukan untuk tulis, tetapi tanpa backup); saat baca gagal, coba backup, lalu log `WARN` yang jelas dan laporkan ke diagnostics card (F-11). **Pemilik: Fase 17.**

#### L-05 — `UploadQueue.enqueue`: tabrakan nama berkas staged pada milidetik yang sama

- **Lokasi:** `UploadQueue.kt` (nama staged `${System.currentTimeMillis()}_$safeName`).
- **Bukti:** dua `enqueue` dalam milidetik yang sama dengan nama aman yang sama → berkas staged kedua **menimpa** yang pertama; saat tugas pertama selesai dan menghapus staged-nya, tugas kedua kehilangan berkasnya.
- **Rekomendasi:** tambahkan counter atomik / UUID pendek ke nama staged. **Pemilik: Fase 17.**

#### L-06 — `CloudUploader`: parsing JSON dengan regex di 4 tempat, padahal `Json` (kotlinx.serialization) sudah ada di file yang sama

- **Lokasi:** `app/src/main/java/com/harimu/app/core/cloud/CloudUploader.kt` (`uploadDrive`, `uploadDropbox`, `uploadCustomRest`, `exchange` — regex atas JSON; instans `Json` hanya dipakai untuk `applyCustomHeaders`).
- **Dampak:** rapuh terhadap perubahan format respons (spasi, urutan field, escaping). Upload S3 melakukan streaming hash (buffer 8 KB) + body tanpa memuat seluruh berkas — bagus.
- **Rekomendasi:** ganti keempat parse regex dengan `Json.decodeFromString` memakai data class kecil. **Pemilik: Fase 17.**

#### L-07 — `CloudUploader.escapeJson` tidak lengkap + duplikat dari `AiClient.jsonString`

- **Lokasi:** `CloudUploader.kt` (hanya escape backslash/quote/newline; tidak `\r`/`\t`/karakter kontrol) vs `AiClient.jsonString` (menyeluruh).
- **Dampak:** nama berkas atau header kustom dengan karakter kontrol bisa menghasilkan JSON tidak valid / merusak request.
- **Rekomendasi:** hapus `escapeJson`, pakai satu helper bersama (atau `Json.encodeToString` untuk nilai string). **Pemilik: Fase 17.**

#### L-08 — `testConnectionDetailed` S3 meninggalkan berkas probe di bucket pengguna dan tidak pernah menghapusnya

- **Lokasi:** `CloudUploader.kt` (`testConnectionDetailed` PUT `_harimu_test_<millis>.txt`).
- **Dampak:** sampah di bucket pengguna setiap kali uji koneksi S3; bila diuji berulang, menumpuk. (Juga: `exchange()` dan `testConnectionDetailed()` memakai blocking `client.newCall().execute()` langsung — tidak cancellation-aware, tidak seperti `execute()` yang sudah F4.)
- **Rekomendasi:** hapus objek probe setelah PUT berhasil (atau pakai HEAD/GET pada prefix sebagai gantinya); jadikan kedua fungsi cancellation-aware. **Pemilik: Fase 17.**

#### L-09 — `AiClient.toBinary()` memuat hingga ~2× puncak memori (buffer 96 MB + salinan `toByteArray()`)

- **Lokasi:** `app/src/main/java/com/harimu/app/core/ai/AiClient.kt` (`toBinary` memakai `ByteArrayOutputStream` lalu `toByteArray()` menyalin lagi — puncak transien ~192 MB pada kasus terburuk).
- **Dampak:** pada perangkat RAM kecil, bersamaan dengan beban Compose, berisiko OOM; `download()` sudah streaming dengan benar (cap 512 MB + completeness check) — `toBinary` adalah pengecualian.
- **Rekomendasi:** streaming ke berkas (seperti `download()`) atau kembalikan `ByteArrayOutputStream` tanpa salinan kedua. **Pemilik: Fase 17.**

#### L-10 — `AiClient.readJsonObject()` tanpa batas ukuran (berbeda dengan cap 2 MB `HarimuHttp.MAX_JSON_BYTES`)

- **Lokasi:** `AiClient.kt` (`readJsonObject`).
- **Dampak:** gateway yang berperilaku buruk (atau respons besar yang tidak terduga) dapat membuat JSON raksasa yang di-parse sekaligus → OOM. Cap 2 MB sudah ada di lapisan bersama; celah ini hanya di jalur gateway.
- **Rekomendasi:** terapkan cap yang sama (2 MB, atau batas per-endpoint yang didokumentasikan) sebelum parse. **Pemilik: Fase 17.**

#### L-11 — Dropdown musim Football (CORE-22) dan F1 (CORE-23) hardcoded `2023/2024/2025` — basi setiap Januari

- **Lokasi:** `app/src/main/java/com/harimu/app/feature/tools/DiscoveryTools.kt:596` (Football), `:701` (F1).
- **Dampak:** di 2026 pengguna tidak bisa memilih musim berjalan. Perilaku fungsional lain di file ini bagus (validasi lat/lng sunrise, validasi barcode 8–14 digit, `SimpleDateFormat` dibuat per-panggilan sehingga thread-safe).
- **Rekomendasi:** hitung daftar musim dari tahun berjalan (`currentYear-1..currentYear+1`) atau ambil dari API. **Pemilik: Fase 18.**

#### L-12 — `englishContentMarker` mengarahkan pengguna ke CORE-11 yang mati

- **Lokasi:** `DiscoveryTools.kt:188` (Wikipedia EN), `:469` (Inspirasi).
- **Bukti:** marker memberitahu pengguna menerjemahkan dengan CORE-11 — padahal translate mati (gateway 501, E-15 ditunda owner 2026-12-02). Pengguna mengikuti petunjuk lalu selalu gagal.
- **Rekomendasi:** hapus/ganti marker sampai ada pengganti translate tanpa-key yang terverifikasi; atau tandai CORE-11 tidak tersedia (lihat L-16). **Pemilik: Fase 18.**

#### L-13 — Nama bulan hardcoded Bahasa Indonesia bahkan dalam mode EN + tidak ada cache untuk lookup stabil yang berulang

- **Lokasi:** `DiscoveryTools.kt` (`formatMatchDateTime`: "Mei", "Agu", "Okt", "Des" hardcoded); `DiscoveryApis.kt` (1.082 baris — parser kotlinx.serialization rapi, semua host https, **0 pemakaian `ApiCache`**).
- **Bukti:** (a) bulan hardcoded tampil salah di mode EN. (b) `ApiCache` sudah terhubung ke repo Nusantara (Doa, Gempa, Quran, Reference, PrayerTimes) + satu panggilan `AiCloudTools.kt:763`, tetapi **tidak** ke lookup discovery yang stabil dan berulang (sunrise per koordinat+tanggal, jadwal pertandingan, jadwal F1, daftar USGS) — konsisten dengan default C-05 `NONE` untuk pencarian gratis, tetapi tidak ada keputusan cache per-fungsi yang tercatat untuk lookup ini, padahal caching DAILY/SHORT akan memangkas traffic dan memungkinkan offline.
- **Rekomendasi:** pakai `DateTimeFormatter` dengan `Locale` yang benar; catat keputusan cache per-fungsi discovery (atau terapkan DAILY/SHORT untuk lookup stabil). **Pemilik: Fase 18.**

#### L-14 — Endpoint `http://` kustom diterima validasi (hanya peringatan lunak) padahal Network Security Config memblokirnya

- **Lokasi:** `app/src/main/java/com/harimu/app/core/cloud/CloudModels.kt:106-109,148-151` (validasi menerima `http://`), `:181-183` (`isInsecureHttp()`), `app/src/main/java/com/harimu/app/feature/settings/CloudConnectionsCard.kt:510` (peringatan), `app/src/main/res/values/strings.xml:834` ("Disarankan HTTPS untuk endpoint REST kustom.").
- **Bukti:** validasi menerima `http://`; UI hanya menampilkan saran ("Disarankan HTTPS…"), bukan bahwa endpoint **akan diblokir**. OkHttp 4.12.0 menegakkan Network Security Config, jadi endpoint `http://` non-localhost (mis. MinIO LAN `http://192.168.1.10:9000`) gagal di lapisan jaringan dengan error yang membingungkan — setelah aplikasi "menerima" konfigurasinya.
- **Rekomendasi:** tolak `http://` non-localhost di `validationError` dengan pesan yang menjelaskan pemblokiran, ATAU dokumentasikan kegagalan ini di pesan error upload. Jangan tambah pengecualian cleartext untuk host arbitrer. **Pemilik: Fase 17.**

#### L-15 — Sisa DESIGN-SYSTEM.md §11 (Fase A/B/C) masih terbuka — sebagian sudah terpenuhi secara fungsional

- **Lokasi:** `docs/DESIGN-SYSTEM.md:233-251` (§11 Peta Eksekusi).
- **Bukti (dihitung dari kode):**
  - `contentType`: **0** di keempat layar (HomeScreen, FavoritesScreen, HistoryScreen, CatalogScreen) — `key = {` sudah ada (5/2/5/4), `contentType` belum.
  - FilterChip `HistoryScreen.kt:276-308`: tidak ada `.heightIn(min = 48.dp)` — **tetapi** memakai `.minimumInteractiveComponentSize()` (standar Material 3, 48 dp) — persyaratan touch-target **terpenuhi secara fungsional**; yang belum adalah bentuk literal yang ditulis dokumen. Dokumen perlu dikoreksi, bukan kode.
  - Shortcut "Semua 191 Alat" (`CatalogRoute()`) dari HomeScreen: **tidak ditemukan** di `HomeScreen.kt`; `HariMuSearchBar` **sudah** dipakai (`:144`) — Fase B sebagian selesai.
  - String hardcoded tersisa di studio: `KeyVaultScreen.kt:379` (`Text("Key Vault")`), `EqualizerScreen.kt:842` (`Text("±12 dB")`), `AudioStudioScreen.kt:1067,1077` (`Text("M")`/`Text("S")`), `ScreenRecorderScreen.kt:314` (`Text("$option fps")`). Empat file lain yang disebut §11 (`ImageMatrixScreen`, `BackupScreen`, `FilterPreviewCard`, `PdfPagePickerCard`) sudah bersih dari `Text("…")` literal.
  - Two-Pane: **SELESAI** di `ToolScreen.kt:385` (`isWide` → Row, testTag `tool_two_pane_layout`) — koreksi Fase 15 dikonfirmasi. Studio utama punya varian lebar sendiri (`AudioStudioScreen.kt:444` `isWide = maxWidth >= 600.dp`; `AudioForgeScreen.kt:195` `BoxWithConstraints`) — bukan Two-Pane kanonis 840 dp, tetapi bukan layar sempit yang rusak.
- **Rekomendasi:** tambahkan `contentType` ke keempat layar; tambahkan shortcut katalog; pindahkan sisa literal ke `strings.xml` (kecuali simbol yang memang locale-independent seperti "±12 dB"/"fps" — putuskan dan catat); koreksi §11 soal FilterChip (minimumInteractiveComponentSize sudah memenuhi). **Pemilik: Fase 18.**

#### L-16 — CORE-11 (translate) tetap tampil sebagai tool normal dan selalu gagal

- **Lokasi:** `app/src/main/java/com/harimu/app/feature/tools/AiCloudTools.kt:494` (`translateTool()`, id `CORE-11`) — tidak ada flag ketersediaan; `AiClient.kt:69` memetakan `provider_not_configured` ke pesan jujur ("Gateway belum punya kunci provider untuk fitur ini (konfigurasi server).").
- **Bukti:** perilaku kode **jujur** (tidak crash, tidak sukses palsu, pesan jelas) — ini terverifikasi dan bagus. Tetapi UX-nya: pengguna masih bisa menjalankan tool yang **dijamin gagal** setiap kali (E-15 ditunda owner 2026-12-02, translate tetap mati).
- **Rekomendasi:** tandai CORE-11 tidak tersedia di katalog dengan penjelasan singkat (atau sembunyikan sampai ada pengganti tanpa-key yang terverifikasi). Jangan aktifkan fallback translate langsung tanpa keputusan owner baru. **Pemilik: Fase 18.**

### 2.4 INFORMATIONAL

- **I-01 — `storeIdempotentResponse` mem-parse ulang installId dari header Authorization** (`backend/ai-gateway/src/idempotency.ts`): `auth.slice(7).trim().split(".")[0]` — bukan memakai `auth.installId` yang sudah terverifikasi di `route()`. Hari ini format token stabil sehingga berfungsi; bila format token berubah, store diam-diam no-op (installId kosong → return) dan idempotensi berhenti bekerja tanpa error. Rekomendasi: teruskan `installId` terverifikasi sebagai parameter.
- **I-02 — Race KV pada idempotensi gateway:** dua request identik yang bersamaan bisa sama-sama lolos lookup (KV check-then-act) dan mengeksekusi dua kali. Jendela kecil; kelas yang sama dengan race KV di `limits.ts` yang sudah didokumentasikan. Terima sebagai keterbatasan, atau tambahkan penanda "in-flight" dengan TTL pendek.
- **I-03 — `SecretBox.keyProviderForTest` adalah `var` publik yang dapat diubah** (`SecretBox.kt`): seam test di kode produksi. Risiko produksi minimal (butuh eksekusi kode), tetapi sebaiknya `@VisibleForTesting` + `internal`. Fallback kunci JVM (in-memory, per-proses) fail-closed — benar.
- **I-04 — `UploadWorker`:** `setForeground` dibungkus `runCatching` (kegagalan ditelan — dapat diterima); id notifikasi dari `taskId.hashCode()` (tabrakan mungkin, tidak berbahaya); fallback `?: UploadQueue(applicationContext)` membuat instans kedua dengan `activeUploads` kosong (hazard klaim lintas-instans teoritis, praktis tidak terjangkau — satu proses). FAILED terminal, tanpa retry tak berhingga — benar.
- **I-05 — `ProviderChain.kindOf` hanya menelusuri 3 level cause** (fail-open ke `INVALID_RESPONSE`) — dapat diterima; 9 call site `ProviderChain.run` masing-masing mengulang ~5 baris boilerplate `applyOverride` — duplikasi minor, kandidat helper bersama.
- **I-06 — `ApiCache.putRaw` mengukur ukuran via salinan `toByteArray`** (transien 2×, minor); entri cache korup bertahan sampai kedaluwarsa tetapi self-heal pada fetch sukses berikutnya.
- **I-07 — KSP NPE: non-fatal, terkonfirmasi polanya** (thread AWT, `BinaryFileTypeDecompilers` → `FileDocumentManager.getInstance()` → `getApplication()` null). Muncul ke-7 kalinya di run sukses Fase 13 — konsisten dengan temuan Fase 13. Jangan terapkan `ksp.incremental=false` membabi buta; Fase 17 hanya perlu menangkap stack trace bila ia **pernah** menggagalkan build.
- **I-08 — `JobQueueAndManagerTest` flaky** (gagal sekali di run hijau Fase 12, lolos kemudian) — isu pre-existing terpisah, bukan regresi fase ini. `FileStorageManager.clearTempCache()` sudah punya guard + lock (Fase 13).
- **I-09 — `HostThrottle.dayStart` memakai tengah malam UTC** padahal KDoc menyebut "hari kalender" — nit dokumentasi.
- **I-10 — Sunrise memakai `LocalDate.now()` zona perangkat vs zona lokasi** — edge 1 hari di dekat dateline. Nit.

---

## 3. Hal yang terverifikasi bersih (dengan bukti, bukan klaim)

1. **Registry & test:** 191 tool / 0 ID duplikat / 579 @Test unit + 22 instrumented / 0 @Ignore — **dihitung ulang sendiri** (lihat §1). Guard `duplicateIds()` (`ToolRegistry.kt:37`) nyata dan KDoc-nya mencatat tabrakan CORE-05/06/07 Fase 11 yang pernah terjadi; `allTools` memakai `distinctBy` sehingga guard + test adalah mitigasi yang benar (tanpanya tool kedua hilang diam-diam). Koreksi terhadap metode Fase 15: `grep | sort | uniq -d` kosong tidak cukup — ada false positive `id = "VID-01"` di `ComponentPreviews.kt:37` (@Preview, bukan registrasi) dan `aliasOfId = "VID-22"` (`ImageForgeBatch2Tools.kt:897`).
2. **Gateway (dijalankan sendiri):** vitest **51/51**, `tsc --noEmit` bersih. Urutan provider-sebelum-kuota terverifikasi di **9 handler** (`index.ts`: tts :179-181, imageGenerate :197-199, imageEdit :216-218, imageAnalyze :236-238, speechToText :260-262, chat :292-294, translate :318, weather :441, video :462-465). Idempotensi: lookup mengembalikan replay + header `x-idempotency-replayed: 1`, 422 `idempotency_key_reused` bila fingerprint beda, hanya 2xx disimpan, cap 8 MB, TTL 24 jam. Kamus v2: cache key `dict:v2:…`, `synonyms`/`audioUrl`/`totalDefinitions`/`truncated` — dan **parser klien yang toleran terhadap v1 adalah toleransi yang disengaja dan terdokumentasi** (KDoc `AiClient.kt`: "agar tidak pecah bila gateway belum ter-deploy ulang") — **bukan** pelanggaran G-4.
3. **Keamanan:** `SecretBox` AES-256-GCM + master key AndroidKeyStore, IV 12 byte, tag 128 bit; `aiToken()` menjaga `isSealed` + `runCatching` → `""` saat gagal (fail-closed, install ulang otomatis); `CloudCredentialStore.load()` menjaga `isSealed` + `runCatching` → config kosong; `VaultCryptoEngine.exportPrivatePem` menjaga `require(...)` sebelum unseal; validasi `state` OAuth **hidup** (`OAuthPkce.isStateValid` — kedua non-blank DAN sama — dipanggil `CloudConnectionsCard.kt:125` sebelum tukar kode); `check-secrets.sh` exit 0; manifest: `allowBackup=false`, hanya MainActivity exported (launcher + deep link `harimu://oauth`), service non-exported dengan `foregroundServiceType` benar, FileProvider non-exported. 0 TrustManager bypass, 0 hardcoded secret, 0 WebView (sesuai Fase 11).
4. **Pembatalan & error handling (dibaca penuh):** `AiClient.blockingCall` (`suspendCancellableCoroutine` + `invokeOnCancellation { call.cancel() }`), `execute()` me-rethrow `CancellationException`, `download()` streaming; `ProviderChain` me-rethrow `CancellationException` + `Error`, penolakan consent tidak dicatat sebagai kegagalan provider; `ApiCache.getOrFetch` me-rethrow `CancellationException` (perbaikan A9-B01); `UploadQueue.processOne` me-rethrow; `ToolViewModel.cancel()` mengatur UI seketika + `runJob?.cancel()` + `.catch` me-rethrow sebelum `failInProcessJob` (job yang dibatalkan tetap CANCELLED di DB, bukan FAILED).
5. **Room:** `MIGRATION_5_6` lengkap dan aman (`CREATE TABLE IF NOT EXISTS` untuk `api_cache` + `provider_health` + 2 indeks; `fallbackToDestructiveMigrationOnDowngrade` **hanya** untuk downgrade); skema `6.json` ada; 3 uji migrasi hijau di CI Fase 13.
6. **Workflow remote:** `raw.githubusercontent.com …/android-ci.yml` (156 baris) vs lokal — **satu-satunya** perbedaan adalah dua step "Generate debug keystore" lokal (403, tidak bisa di-push). CI tetap hijau tanpa step itu.
7. **Keputusan owner tercatat benar:** geocoding **DITUNDA** 2026-12-02 11:15 WIB (00-OWNER-DECISIONS.md K1 + MEMORY.md) — tetapi `15-INTEGRATION-REPORT.md` §5 masih menulis geocoding "belum dijawab" (basi; koreksi dokumentasi). E-15 ditunda owner 2026-12-02 08:13 WIB; K2/K5 masih menunggu dan **tidak** diputuskan di sini.

## 4. Koreksi terhadap laporan Fase 15

1. `navigateToStudio` **bukan public** — fungsi lokal di dalam composable (`MainActivity.kt:274`). Paparan bypass lebih sempit dari yang ditulis Fase 15; koreksi ada di L-01.
2. `15-INTEGRATION-REPORT.md` §5 (geocoding belum dijawab) **basi** — owner memutuskan DITUNDA 2026-12-02 11:15 WIB.
3. Metode hitung duplikat Fase 15 (`grep | sort | uniq -d`) tidak presisi — ada false positive preview VID-01; hitung ulang yang benar ada di §3 butir 1.
4. Status §11 DESIGN-SYSTEM yang ditulis Fase 15 sebagai "6 LOW" sudah tepat arahnya; verifikasi saya di L-15 merinci mana yang masih terbuka vs yang sudah terpenuhi secara fungsional (FilterChip).

---

## 5. Handover ke Fase 17 (Build Validation)

Fase 17 adalah **build engineer**: validasi build, bukan fitur baru. Prioritas, berurutan:

1. **Perbaiki dan verifikasi deploy gateway (H-01) — PALING PENTING.** Buka build log Cloudflare (Build ID `ed29f3b3-70b1-4106-9cc3-510fb3cc463a`), perbaiki konfigurasi Workers Builds (periksa root directory — repo monorepo `backend/ai-gateway/`), pastikan check-run hijau di push berikutnya, lalu **verifikasi versi ter-deploy** (tambahkan `/v1/version` bila belum ada) dan ulangi probe live Fase 13: translate 501 **tanpa** potong kuota; kamus mengembalikan bentuk v2. Sampai ini hijau, jangan klaim perbaikan gateway sebagai live.
2. **Dependency locking (`--write-locks`).** `.lockfile` = 0 (terverifikasi). Jalankan dan commit lockfile; laporkan delta versi transitif apa pun yang berubah.
3. **KSP NPE:** jangan ubah apa pun preemptif. Tangkap **stack trace lengkap** bila ia pernah menggagalkan build; bila hanya muncul di run sukses (pola 7× sejauh ini), biarkan.
4. **Koordinasi rilis kamus v2 (G-4):** rilis gateway + APK hanya bersamaan; **Agent 17 wajib mengonfirmasi** tidak ada APK lama di lapangan yang memakai kontrak v1 (syarat G-4 butir 2) — dan ingat H-01: gateway belum ter-deploy, jadi G-4 belum bisa dipenuhi sampai build hijau.
5. **Pasang `scripts/check-secrets.sh` ke CI (S-7)** — belum terpasang; verifikasi exit 0 di workflow (saat ini hanya dijalankan manual; terakhir exit 0 di review ini).
6. **Validasi perbaikan yang ditargetkan Fase 17 dari review ini:** pola F4 di `HarimuHttp` (M-02), hardening `UploadQueue` (L-03/L-04/L-05), `CloudUploader` regex → `Json` (L-06/L-07), hapus probe S3 (L-08), cap `readJsonObject` + streaming `toBinary` (L-09/L-10), tolak `http://` non-localhost di validasi cloud (L-14), pengukuran prevalensi stream radio `http://` + `onPlayerError` (M-01).
7. **Kunci integritas:** full suite CI harus tetap **579/579** (atau lebih bila test baru ditambah — jangan pernah turun), ktlint 0, lint 0 error, `check-secrets` 0. **Jangan** melemahkan/menghapus/@Ignore test untuk menjadi hijau; jangan force-push; jangan commit secret. Remote HEAD saat review: `68b141d` — verifikasi ulang sebelum push apa pun (local HEAD `6092ac6` basi; working tree berisi pekerjaan Fase 12–16 yang belum ter-commit).
8. **Tidak diputuskan di sini:** K2 (kunci API berbayar), K5 (komponen peta), geocoding (DITUNDA owner), E-15 (DITUNDA owner). Bila Fase 17 menemukan pengganti translate tanpa-key, verifikasi saja — jangan aktifkan tanpa keputusan owner baru.

---

## 6. Lampiran — log verifikasi independen (perintah yang dijalankan reviewer)

- `grep -rn "@Test" app/src/test/java` → 579; `app/src/androidTest/java` → 22; `@Ignore` → 0.
- `npm test` di `backend/ai-gateway` → 51/51 (gateway.test.ts 45 + quota-order.test.ts 6); `npm run typecheck` → bersih.
- `bash scripts/check-secrets.sh` → OK, exit 0.
- API GitHub `…/commits/<sha>/check-runs` untuk `36d4dfe`, `daa12ce`, `612dc44`, `68b141d` → "Workers Builds: harimu-ai-gateway" failure di keempatnya (0 detik), check lain success.
- `curl raw.githubusercontent.com …/android-ci.yml` → diff vs lokal hanya 2 step keystore.
- `grep contentType` di 4 layar → 0; `key = {` → 5/2/5/4; `heightIn` di HistoryScreen → 0 (tetapi `minimumInteractiveComponentSize` ada di semua FilterChip).
- File dibaca penuh: `AiClient.kt` (~900 baris), `UploadQueue.kt`, `UploadWorker.kt`, `CloudUploader.kt`, `ProviderChain.kt`, `ApiCache.kt`, `DiscoveryTools.kt` (834 baris), `DiscoveryApis.kt` (1.082 baris, 200 pertama + grep), `SecretBox.kt`, `AndroidManifest.xml`, `ToolRegistry.kt`, `AppDatabase.kt` (migrasi), `backend/ai-gateway/src/idempotency.ts` + `src/index.ts` (9 handler) + `src/providers/dictionary.ts` + `wrangler.toml`.
- Dokumen dibaca: `Big_Task.md` (Fase 16/17/18), `15-INTEGRATION-REPORT.md` (penuh), `14-DOCUMENTATION-REVIEW.md` (penuh), `13-IMPLEMENTATION.md` (penuh), `12-IMPLEMENTATION.md` (U-01..U-07 + serahan), `00-OWNER-DECISIONS.md` (penuh), `docs/DECISIONS.md` butir 32–37, `DESIGN-SYSTEM.md` §11, `SKILL.md` root.
- Skill repo yang dipakai: root `harimu-android-dev`; `requesting-code-review`, `android-security-best-practices`, `api-security-hardening`, `android-background-work`, `android-data-persistence`, `android-kotlin-coroutines`. **Tidak pernah** memakai `api-endpoint-creator` (karantina).
- **Tidak ada file `.kt` yang diubah dalam fase ini** (fase review; 0 perubahan kode produksi) — ktlint tidak diperlukan untuk deliverable `.md` ini.
