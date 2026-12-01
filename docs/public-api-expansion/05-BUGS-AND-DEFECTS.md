# 05 — Bugs and Defects Register (Fase 5, Agent 5)

> **Tanggal:** 2026-12-01. **Auditor:** Agent 5.
> **Sumber bukti:** kode di `~/workspace/harimu` (salinan kerja lokal, `app/src`
> sama dengan commit `4d6995f`). Setiap temuan mencantumkan file + baris.
> **Total: 29 temuan — 0 CRITICAL, 7 HIGH, 10 MEDIUM, 12 LOW.**
> Rencana perbaikan ada di `05-REPAIR-PLAN.md`; utang arsitektural di
> `05-TECHNICAL-DEBT.md`; ringkasan audit di `05-EXISTING-FEATURE-AUDIT.md`.

---

## HIGH (7)

### A5-B01 — UploadQueue: tugas RUNNING terjebak selamanya bila proses mati (HIGH)

- **Lokasi:** `app/src/main/java/com/harimu/app/core/cloud/UploadQueue.kt:172-176,216-222`
  dan `app/src/main/java/com/harimu/app/feature/settings/CloudConnectionsCard.kt:685,695-712`.
- **Bukti kode:**
  - `processPending` hanya memproses `initial.filter { it.status == UploadStatus.QUEUED }`
    (`UploadQueue.kt:172`). Tidak ada kode di mana pun yang mengembalikan tugas
    `RUNNING` ke `QUEUED` saat startup (grep `UploadStatus.RUNNING` di luar
    `UploadQueue.kt` hanya menemukan pembacaan status untuk UI, bukan reset).
  - `retryFailed`/`retryTask` hanya mereset status `FAILED` → `QUEUED`
    (`UploadQueue.kt:216-222,240-246`).
  - UI menyembunyikan **kedua** aksi untuk tugas RUNNING: tombol retry hanya untuk
    `FAILED` (`CloudConnectionsCard.kt:685`), tombol hapus hanya bila
    `task.status != UploadStatus.RUNNING` (`:695`).
- **Dampak pengguna:** aplikasi dibunuh/crash saat unggah berjalan → tugas tampil
  "RUNNING" selamanya di Pengaturan → Cloud, tidak pernah selesai, tidak bisa
  di-retry, tidak bisa dihapus. Satu-satunya jalan keluar adalah menghapus data
  aplikasi (menghapus semua pengaturan/riwayat) atau menghapus berkas manual.
  Salinan berkas di `filesDir/cloud_queue/` juga tidak pernah dibersihkan untuk
  tugas ini.
- **Frekuensi:** rendah per pengguna, tetapi deterministik bila terjadi (100%
  terjebak, tanpa pemulihan).
- **Rekomendasi perbaikan:** saat `UploadQueue` dibuat / `snapshot()` pertama,
  reset semua `RUNNING` → `QUEUED` (dengan `attempts` tetap, agar retry policy
  tetap berlaku); tampilkan tombol retry + hapus untuk RUNNING yang sudah basi;
  tambahkan tes regresi "proses mati saat RUNNING → tugas dapat diproses lagi".

### A5-B02 — Tanpa cache, retry, dan mode offline di 3 klien API langsung (HIGH, sistemik)

- **Lokasi:** `app/src/main/java/com/harimu/app/core/nusantara/NusantaraHttp.kt:53-62`,
  `core/prayer/PrayerTimesApi.kt:82-84`, `core/area/AreaLookupApi.kt:69-71`.
- **Bukti kode:** ketiga klien membangun `OkHttpClient` tanpa `.cache()`, tanpa
  interceptor retry, dan tanpa pengecekan `ConnectivityManager` (grep di
  `app/src/main` = 0). `NusantaraHttp.run` (`:80-93`) hanya memetakan error,
  tidak mencoba ulang. Dampaknya mencakup **14 tool langsung** (NUS-01…12,
  CORE-15, CORE-16).
- **Dampak pengguna:** (a) kegagalan jaringan sesaat (sinyal naik-turun, handover
  Wi-Fi→seluler) = kegagalan total — pengguna harus menekan "Coba lagi" manual;
  (b) setiap buka layar = panggilan jaringan baru, boros kuota dan lambat;
  (c) tidak ada konten apa pun saat offline, bahkan data yang baru saja dilihat.
- **Rekomendasi perbaikan:** lapisan HTTP bersama (Fase 6): retry maks 2× untuk
  `IOException`/5xx dengan backoff; `OkHttpClient.cache()` + TTL per layanan;
  pre-check `ConnectivityManager` agar gagal cepat; simpan respons terakhir yang
  berhasil untuk dibaca luring (mulai dari CORE-15 + NUS-01).

### A5-B03 — CORE-15 Jadwal Sholat: satu provider, tanpa fallback, tanpa cache (HIGH)

- **Lokasi:** `app/src/main/java/com/harimu/app/core/prayer/PrayerTimesApi.kt:110-118`
  (`DEFAULT_BASE_URL = "https://api.myquran.com"` satu-satunya host);
  `core/prayer/PrayerTimesRepository.kt`.
- **Bukti kode:** tidak ada host kedua, tidak ada cache respons jadwal di mana pun
  (grep `cache` di `feature/prayer/` + `core/prayer/` = 0). Bila MyQuran mati,
  jadwal sholat hilang total. Kandidat fallback C04 (statically/lakuapik) belum
  dipakai, dan file bulan berjalan Desember 2026 tercatat 404 pada 2026-12-01
  (Fase 3, F3-C-02).
- **Dampak pengguna:** tool harian yang dipakai 5× sehari mati total saat satu
  provider komunitas bermasalah; tidak ada jadwal kemarin yang bisa ditampilkan
  sementara.
- **Rekomendasi perbaikan:** fallback C04 + cache file JSON terakhir yang berhasil
  (tampilkan dengan penanda "jadwal bulan lalu, belum diperbarui" bila file bulan
  berjalan belum terbit); periksa ketersediaan file bulan berjalan sebelum
  memakai fallback sebagai sumber utama.

### A5-B04 — Token instal AI plaintext di DataStore; database Room plaintext (HIGH, keamanan)

- **Lokasi:** `app/src/main/java/com/harimu/app/core/data/SettingsRepository.kt:49-50,122-136`
  (`AI_TOKEN = stringPreferencesKey("ai_install_token")`,
  `AI_TOKEN_EXPIRES`; `saveAiToken()` menulis mentah);
  `app/src/main/java/com/harimu/app/core/ai/AiClient.kt:157-159` (cache token di memori);
  `app/src/main/java/com/harimu/app/core/data/AppDatabase.kt:58-68`
  (`Room.databaseBuilder` tanpa `SupportFactory`/passphrase).
- **Bukti kode:** grep `sqlcipher|passphrase` di `app/src/main` + gradle = 0.
  Komentar kode mengakui penyimpanan token plaintext "disengaja & didokumentasi",
  tetapi tetap: di perangkat root, siapa pun yang membaca `harimu_settings`
  mendapatkan token instal (TTL 30 hari) dan dapat menghabiskan kuota gateway
  pemilik instalasi; riwayat/favorit/proyek di `harimu.db` terbaca bebas.
- **Dampak pengguna:** penyalahgunaan kuota gateway (20/hari) bila token bocor;
  privasi riwayat di perangkat root.
- **Rekomendasi perbaikan:** pindahkan token instal ke `SecretBox`
  (AES-256-GCM, kunci master AndroidKeyStore — infrastruktur sudah ada dan
  dipakai `CloudCredentialStore`); evaluasi SQLCipher untuk Room (keputusan
  Agent 11 — timbang ukuran APK + performa; bila ditolak, dokumentasikan
  alasannya di `docs/DECISIONS.md`).

### A5-B05 — CORE-14 Kamus: gateway membuang sinonim, contoh, dan audio (HIGH)

- **Lokasi:** `backend/ai-gateway/src/providers/dictionary.ts:119-131` (gateway),
  `app/src/main/java/com/harimu/app/core/ai/AiClient.kt:519-547` (klien),
  `app/src/main/java/com/harimu/app/feature/tools/AiCloudTools.kt:737-758` (UI).
- **Bukti kode:** gateway memetakan `entry.meanings` hanya ke
  `{partOfSpeech, definitions: string[]}` (maks 3 definisi per makna, maks
  4 makna) dan membuang `phonetics[].audio`, `meanings[].synonyms/antonyms`,
  `definitions[].example/synonyms/antonyms`. Respons Free Dictionary yang
  diverifikasi Fase 2 **memuat** field-field itu (entri G04: "phonetics,
  meanings, synonyms"). Klien `AiClient.dictionary()` hanya merender
  `meanings[].definitions` — ia tidak pernah menerima field yang dibuang.
  **Koreksi terhadap F3-B-02:** perbaikan bukan "render field yang sudah ada di
  respons" (tidak ada di respons gateway), melainkan perubahan kontrak gateway
  + model `AiDictionaryResult` + UI.
- **Dampak pengguna:** kamus hanya menampilkan definisi; tidak ada sinonim,
  contoh kalimat, maupun audio pelafalan — padahal datanya gratis dan sudah
  diverifikasi tersedia.
- **Rekomendasi perbaikan:** tambah field ke `DictionaryResult`/
  `DictionaryMeaning` gateway (`synonyms`, `antonyms`, `examples`, `audioUrl`),
  teruskan ke `AiDictionaryResult`, render di UI; putar audio via Media3/
  ExoPlayer yang sudah ada. Perlu deploy gateway ulang.

### A5-B06 — CORE-16 Kode Pos: payload tak terbatas, tanpa paging/batas (HIGH)

- **Lokasi:** `app/src/main/java/com/harimu/app/core/area/AreaLookupApi.kt:106-137`
  (`parseSearch` mengembalikan seluruh `result`); `app/src/main/java/com/harimu/app/feature/area/AreaLookupScreen.kt:186`
  (`items(state.entries, …)` tanpa `take()`).
- **Bukti kode:** tidak ada `take(n)`, paging, atau syarat panjang kata kunci
  minimum di klien. Bukti Fase 2: respons untuk kata kunci umum ("jakarta")
  **503.543 B**. Semua entri di-parse ke memori dan dirender.
- **Dampak pengguna:** satu pencarian mengunduh ~0,5 MB; layar dibanjiri ratusan
  hasil; lambat di koneksi lemah.
- **Rekomendasi perbaikan:** batasi hasil per halaman di klien (mis. 50,
  reuse pola paging NUS-07), syarat kata kunci minimal 3 karakter, debounce
  tidak diperlukan (pencarian sudah eksplisit via tombol — `AreaLookupScreen.kt:94,110,148`).

### A5-B07 — Enam klien OkHttp terpisah, timeout/retry tidak konsisten (HIGH)

- **Lokasi:** `NusantaraHttp.kt:55-62` (15/20/25 dtk, tanpa retry);
  `PrayerTimesApi.kt:82-84` (15/15/20, tanpa retry);
  `AreaLookupApi.kt:69-71` (15/15/20, tanpa retry);
  `AiClient.kt:150-156` (20/180/180 + call 300 dtk, retry maks 2);
  `ModelManager.kt:110-111` (hanya connect 20 dtk — read default OkHttp 10 dtk,
  tanpa call timeout); `CloudUploader.kt:29-30` (connect 30 dtk).
- **Bukti kode:** tidak ada `Retrofit`/`Ktor`/interceptor/`Cache`/
  `ConnectivityManager` di `app/src/main`. Tiga implementasi `get()` yang hampir
  identik (NusantaraHttp, Prayer, Area) menduplikasi logika baca-body + cek
  `isSuccessful` + lempar error.
- **Dampak pengguna:** perilaku tidak konsisten antar tool (mis. kamus bisa
  menunggu 5 menit sementara gempa gagal dalam 25 detik); setiap perbaikan
  timeout/retry/cache harus diulang 4–6×.
- **Rekomendasi perbaikan:** satu lapisan HTTP bersama (Fase 6) — jangan tambah
  klien baru di Fase 7 sebelum lapisan ini ada.

---

## MEDIUM (10)

### A5-B08 — NUS-11: ganti musim gagal → tabel musim lama tetap tampil tanpa penanda (MEDIUM)

- **Lokasi:** `app/src/main/java/com/harimu/app/feature/nusantara/FootballViewModel.kt:82-84`
  (`selectSeason` tidak mengosongkan `standings`); `FootballScreen.kt:170-196`.
- **Bukti kode:** `selectSeason` hanya mengubah `season` lalu memuat ulang; saat
  gagal, `standings` lama dipertahankan dan `error` di-set. Layar merender
  **keduanya**: kartu error + tabel lama. Chip musim menunjukkan musim yang
  baru dipilih (mis. 2025) sementara header tabel menunjukkan musim data lama
  ("2024-2025"). Tidak ada penanda "data basi".
- **Dampak pengguna:** membingungkan — pengguna dapat mengira tabel yang tampil
  adalah musim yang dipilih. (Header tabel jujur soal musim datanya, sehingga ini
  MEDIUM, bukan HIGH.)
- **Rekomendasi perbaikan:** kosongkan `standings` saat musim berubah (seperti
  `selectLeague` yang sudah mengosongkan), atau tambahkan penanda basi
  (`isStale`) + label "menampilkan musim \<x\>".

### A5-B09 — 9 dari 14 ViewModel API tanpa penanda data basi (MEDIUM, sistemik)

- **Lokasi:** tanpa `isStale`: `DoasViewModel.kt`, `FootballViewModel.kt`,
  `PesantrenViewModel.kt`, `QuranViewModel.kt`, `ReferenceViewModel.kt`,
  `RegionsViewModel.kt`, `SchoolViewModel.kt`, `SundaneseViewModel.kt`,
  `TtsViewModel.kt`. Dengan `isStale`: `EarthquakeViewModel.kt`,
  `WeatherViewModel.kt`, `PrayerTimesViewModel.kt`, `AreaLookupViewModel.kt`,
  `NusantaraHubViewModel.kt`.
- **Bukti kode:** pada 9 ViewModel tersebut, `onFailure` hanya mengisi `error`
  dan mempertahankan daftar lama tanpa penanda apa pun (contoh
  `SchoolViewModel.kt:100-113` — `schools` lama tetap tampil bersama kartu
  error; contoh `QuranViewModel.kt:62-63` — sama).
- **Dampak pengguna:** pengguna tidak tahu data yang dilihat sudah kedaluwarsa;
  pola ini tidak konsisten dengan 5 layar yang sudah punya penanda basi.
- **Rekomendasi perbaikan:** terapkan pola `isStale` + label "data terakhir
  berhasil dimuat \<waktu\>" ke 9 ViewModel (perubahan kecil, satu pola).

### A5-B10 — I/O file di dalam komposisi di 3 komponen hasil (MEDIUM)

- **Lokasi:** `app/src/main/java/com/harimu/app/core/design/ToolResultComponents.kt:516,570,761,804,204,207,281,446`;
  `core/design/converter/ConverterQueueComponents.kt:388,415,473,557`;
  `core/design/jobs/JobCenterComponents.kt:323,394`.
- **Bukti kode:** `val exists = output.file.exists()` (`:761`),
  `output.file.length()` (`:804`, `:204`, `:207`, `:281`, `:446`) dipanggil
  langsung di body composable — melanggar aturan keras
  `docs/DESIGN-SYSTEM.md` §9.1 yang melarang `File.exists()`/`File.length()` di
  komposisi. Dua target bernama di §9 itu sendiri (TextResultPreview,
  SettingsScreen) **sudah** diperbaiki; pola ini belum diberantas di komponen
  lain. Pengecualian yang benar: `ToolInputComponents.kt:721` (`File.length()`
  di dalam `LaunchedEffect` + `Dispatchers.IO` — sudah benar) dan
  `JobResultDetailSheet.kt:149` (`readText()` di `produceState` + IO + batas
  16 KB — sudah benar).
- **Dampak pengguna:** `stat()` syscall di setiap rekomposisi; di storage lambat
  dapat menyebabkan jank saat scroll daftar hasil/job.
- **Rekomendasi perbaikan:** pindahkan ke `produceState`/`LaunchedEffect` +
  `Dispatchers.IO` dengan cache per path+`lastModified()` (pola yang sudah
  dipakai `TextResultPreview`).

### A5-B11 — ResultItemRow memakai warna grup mentah sebagai tint ikon (MEDIUM)

- **Lokasi:** `app/src/main/java/com/harimu/app/core/design/ToolResultComponents.kt:753-800`.
- **Bukti kode:** `HariMuColors.GroupVideo/GroupAudio/GroupPdf/GroupConverter`
  dipakai langsung sebagai `tint = color` tanpa `contrastSafeAccent`
  (bandingkan `HomeScreen.kt:590` yang sudah memakai `safeAccent`).
  `docs/DESIGN-SYSTEM.md` §3.3 menyatakan warna-warna ini berasio kontras
  < 3,0:1 sebagai teks/ikon kecil di tema terang.
- **Dampak pengguna:** ikon hasil di tema terang berpotensi sulit dibaca
  (kontras rendah); inkonsisten dengan `GroupGridCard` yang sudah diperbaiki.
- **Rekomendasi perbaikan:** `val safeColor = HariMuThemeTokens.semantic.contrastSafeAccent(color)`
  sebelum dipakai sebagai tint (satu baris + ganti pemakaian).

### A5-B12 — NUS-01: feed `gempadirasakan.json` tidak pernah dipakai (MEDIUM)

- **Lokasi:** `app/src/main/java/com/harimu/app/core/nusantara/BmkgGempaApi.kt:29,33`.
- **Bukti kode:** hanya `autogempa.json` (`latest()`) dan `gempaterkini.json`
  (`recent()`). Grep `gempadirasakan` di `app/src/main` = 0 pemakaian. Feed
  VERIFIED hidup (HTTP 200, 4.544 B — `02-API-VERIFICATION-RESULTS.json`,
  entri IN03). Layar hanya menampilkan field `felt` dari dua feed yang ada.
- **Dampak pengguna:** "gempa yang dirasakan" — informasi gempa yang paling
  dicari ("apakah terasa di kotaku?") — tidak sampai ke pengguna padahal
  datanya sudah terverifikasi tersedia.
- **Rekomendasi perbaikan:** tambah `felt()` di `EarthquakeApi` + 1 tab/section
  "Dirasakan" di `EarthquakeScreen` (reuse model `Earthquake`; F3-C-01).

### A5-B13 — CORE-15: kota terakhir tidak diingat (MEDIUM)

- **Lokasi:** `app/src/main/java/com/harimu/app/feature/prayer/PrayerTimesViewModel.kt`
  (grep `lastCity|savedCity|settings.` = 0 hasil).
- **Bukti kode:** tidak ada kunci DataStore untuk kota terakhir; setiap buka
  tool, pengguna mengetik kota dari nol.
- **Dampak pengguna:** gesekan harian pada tool yang dipakai 5× sehari.
- **Rekomendasi perbaikan:** simpan `last_prayer_city_id` + nama di DataStore;
  muat otomatis saat buka layar (pola sama seperti F3-B-08 untuk CORE-12).

### A5-B14 — NUS-01: kegagalan parsial feed daftar disembunyikan (MEDIUM)

- **Lokasi:** `app/src/main/java/com/harimu/app/core/nusantara/GempaRepository.kt:22-31`.
- **Bukti kode:** bila `recent()` gagal, `catch (_: Throwable) { emptyList() }`
  lalu `recent.ifEmpty { listOf(latest) }` — daftar "terkini" diam-diam berisi
  satu entri (gempa terbaru) tanpa indikasi bahwa feed daftar gagal. Sebaliknya
  bila `latest()` gagal, seluruh pemuatan gagal meski `recent()` mungkin berhasil.
- **Dampak pengguna:** pengguna melihat "daftar gempa terkini" berisi 1 gempa
  dan mengira hanya ada 1 gempa terkini; kegagalan tidak jujur.
- **Rekomendasi perbaikan:** tampilkan daftar kosong + penanda "daftar gagal
  dimuat, menampilkan gempa terbaru saja", atau pisahkan status error per feed.

### A5-B15 — Tidak ada pengaturan perilaku jaringan (MEDIUM)

- **Lokasi:** `app/src/main/java/com/harimu/app/feature/settings/SettingsScreen.kt`
  + `core/data/SettingsRepository.kt` (15 kunci — lihat baseline §7).
- **Bukti kode:** tidak ada kunci untuk timeout, retry, cache API, pemilihan
  provider, endpoint Nusantara, mode offline, atau diagnostik API.
- **Dampak pengguna:** pengguna (dan pengembang) tidak dapat menyesuaikan atau
  mendiagnosis perilaku jaringan; perbaikan A5-B02 tidak memiliki permukaan
  konfigurasi.
- **Rekomendasi perbaikan:** tambah pengaturan (Fase 6/12, bila disetujui):
  timeout, cache on/off, diagnostik API — bukan tambalan diam-diam di Fase 7.

### A5-B16 — Kontrak `requiresModel` / `heavyBackground` dorman; model ML tidak pernah ada (MEDIUM)

- **Lokasi:** `app/src/main/java/com/harimu/app/core/toolapi/ToolModels.kt:242-244`
  (default `requiresModel = null`, `heavyBackground = false`);
  `app/src/main/java/com/harimu/app/core/files/ModelManager.kt:48`
  (`downloadUrls: Map<String, String> = emptyMap()`).
- **Bukti kode:** grep `requiresModel = true|heavyBackground = true` di
  `feature/tools/` = 0 hasil — tidak ada tool yang memakai kontrak ini, sehingga
  cabang `JobManager`/`ToolViewModel` untuk jalur tersebut tidak pernah
  dieksekusi. `ModelManager` tidak pernah dapat mengunduh model apa pun
  (URL kosong) — semua tool "ML" berjalan dengan algoritma klasik (heuristik)
  atau cloud.
- **Dampak pengguna:** klaim kemampuan ML on-device tidak didukung unduhan
  model; risiko regresi bila fitur dibangun di atas jalur yang belum pernah
  dieksekusi (risiko R11 baseline).
- **Rekomendasi perbaikan:** jangan bangun fitur di atas `requiresModel`/
  `heavyBackground` tanpa menguji jalurnya dulu; putuskan (Agent 0/6) apakah
  kontrak ini dipertahankan atau dihapus; isi `downloadUrls` dengan model nyata
  atau hapus klaim ML on-device dari katalog.

### A5-B17 — Tanpa pre-check konektivitas: pengguna menunggu timeout penuh saat jaringan mati (MEDIUM)

- **Lokasi:** `NusantaraHttp.kt:53-62` (connect 15 dtk), `PrayerTimesApi.kt:82-84`,
  `AreaLookupApi.kt:69-71`; grep `ConnectivityManager` di `app/src/main` = 0.
- **Bukti kode:** saat jaringan mati, kegagalan NETWORK baru muncul setelah
  `connectTimeout` (15 dtk) — pengguna menatap spinner sampai 15 detik sebelum
  kartu error muncul.
- **Dampak pengguna:** terasa lambat dan "macet" di jaringan mati; padahal
  perangkat sudah tahu tidak ada konektivitas.
- **Rekomendasi perbaikan:** cek `ConnectivityManager` sebelum memanggil;
  gagal cepat dengan pesan NETWORK yang sama.

---

## LOW (12)

### A5-B18 — NUS-07: pencarian < 3 karakter diam-diam tidak jalan (LOW)

- **Lokasi:** `app/src/main/java/com/harimu/app/feature/nusantara/SchoolViewModel.kt:50-53`
  (`if (query.length < MIN_QUERY_LENGTH) return` — tanpa pesan apa pun).
- **Dampak pengguna:** pengguna menekan Cari dengan 1–2 karakter; tidak terjadi
  apa-apa, tanpa penjelasan.
- **Rekomendasi:** tampilkan hint "Minimal 3 karakter" (atau nonaktifkan tombol
  Cari sampai 3 karakter).

### A5-B19 — NUS-07: pemetaan status sekolah implisit (LOW)

- **Lokasi:** `app/src/main/java/com/harimu/app/feature/nusantara/SchoolScreen.kt:221-227`
  (`if (school.status.equals("S", true)) "Swasta" else "Negeri"`).
- **Dampak pengguna:** kode status tak dikenal apa pun akan dilabeli "Negeri".
- **Rekomendasi:** pemetaan eksplisit (`"N"` → Negeri, `"S"` → Swasta, lain →
  "Tidak diketahui") saat mengerjakan filter B-09.

### A5-B20 — `decodeNusantara`/`decode` menangkap `Throwable` dan melabelinya INVALID_RESPONSE (LOW)

- **Lokasi:** `NusantaraHttp.kt:94-99`, `PrayerTimesApi.kt:168-172`,
  `AreaLookupApi.kt` (pola sama).
- **Dampak pengguna:** galat non-parsing (mis. `OutOfMemoryError`, `StackOverflowError`)
  akan dilaporkan sebagai "respons tidak bisa dibaca" — menyesatkan diagnosis.
- **Rekomendasi:** tangkap `Exception` saja (bukan `Throwable`); biarkan `Error`
  merambat.

### A5-B21 — `AiException`: kode tak dikenal menampilkan pesan mentah gateway (LOW)

- **Lokasi:** `app/src/main/java/com/harimu/app/core/ai/AiClient.kt:50-78`
  (`else -> message`).
- **Dampak pengguna:** pesan mentah server dapat bocor ke UI (detail internal).
- **Rekomendasi:** fallback ke pesan generik yang ramah + log kode aslinya.

### A5-B22 — Gateway kamus memotong diam-diam: maks 3 definisi × 4 makna (LOW)

- **Lokasi:** `backend/ai-gateway/src/providers/dictionary.ts:125-131`
  (`.slice(0, 3)` per makna, `.slice(0, 4)` makna).
- **Dampak pengguna:** pengguna tidak tahu ada definisi lain yang tidak
  ditampilkan.
- **Rekomendasi:** sertakan penanda "menampilkan 3 dari N definisi" atau
  naikkan batas dengan pagination.

### A5-B23 — UploadQueue: tulis-ulang `queue.json` utuh per update + salinan berkas ganda (LOW)

- **Lokasi:** `app/src/main/java/com/harimu/app/core/cloud/UploadQueue.kt:100-113,238-250`
  (`enqueue` menyalin berkas ke `cloud_queue/`; `writeLocked` menulis ulang
  seluruh daftar + `readLocked` membaca ulang di setiap `update()`).
- **Dampak pengguna:** pemakaian disk ganda sampai unggah selesai; I/O O(n)
  per update status (tidak terasa pada antrean kecil).
- **Rekomendasi:** pertimbangkan Room untuk antrean bila antrean tumbuh
  (keputusan Fase 6); hapus salinan setelah DONE (sudah dilakukan — `:196`).

### A5-B24 — UI antrean cloud hanya menampilkan 5 tugas pertama (LOW)

- **Lokasi:** `app/src/main/java/com/harimu/app/feature/settings/CloudConnectionsCard.kt:637`
  (`tasks.take(5)`).
- **Dampak pengguna:** tugas ke-6+ tidak terlihat; tidak ada "tampilkan semua".
- **Rekomendasi:** tambah tautan "Lihat semua (N)" ke Job Center / daftar penuh.

### A5-B25 — CORE-14: deskripsi menyebut Wiktionary, bukan Free Dictionary API (LOW)

- **Lokasi:** `app/src/main/java/com/harimu/app/feature/tools/AiCloudTools.kt:723,725,758`;
  `app/src/main/java/com/harimu/app/core/ai/AiClient.kt:124`.
- **Bukti/nuansa:** provider yang dipanggil adalah Free Dictionary API
  (`dictionaryapi.dev`); kontennya berasal dari Wiktionary (gateway sendiri
  menulis `source: "Wiktionary via dictionaryapi.dev (CC BY-SA)"` di
  `dictionary.ts:134`). Deskripsi tidak akurat sebagai nama provider.
- **Rekomendasi:** "Definisi dari Free Dictionary API (data Wiktionary, CC BY-SA)
  lewat gateway." (QW-21; biaya nyaris nol.)

### A5-B26 — `CatalogMediaStubs`: 3 fungsi stub kosong dipertahankan (LOW, dead code)

- **Lokasi:** `app/src/main/java/com/harimu/app/feature/tools/CatalogMediaStubs.kt:10-14`
  (`stubVideoTools() / stubAudioTools() / stubImageTools()` → `emptyList()`).
- **Bukti kode:** komentar menyatakan dipertahankan "supaya `ToolRegistry` tidak
  perlu diubah lagi" — tetapi `ToolRegistry.kt:19-28` sudah memanggil ketiganya
  secara eksplisit, jadi menghapus fungsi + panggilannya adalah perubahan
  4 baris yang aman. Tes mengunci "tanpa stub di CONVERTER" tetap lolos.
- **Rekomendasi:** hapus file + 3 pemanggilan di `ToolRegistry.kt` (Fase 9).

### A5-B27 — `WeatherRepository`: adm4 kosong dipetakan ke INVALID_RESPONSE (LOW)

- **Lokasi:** `app/src/main/java/com/harimu/app/core/nusantara/WeatherRepository.kt:12-18`.
- **Dampak pengguna:** kesalahan input pengguna ("kode wilayah kosong")
  dilaporkan sebagai "respons tidak bisa dibaca" — pesan yang salah.
- **Rekomendasi:** jenis error `EMPTY_INPUT` tersendiri atau pesan yang sesuai.

### A5-B28 — NUS-11: daftar musim hardcode 2024–2026 (LOW)

- **Lokasi:** `app/src/main/java/com/harimu/app/feature/nusantara/FootballViewModel.kt:37`
  (`SEASONS = listOf(2026, 2025, 2024)`).
- **Dampak pengguna:** musim 2027 tidak muncul tanpa rilis baru.
- **Rekomendasi:** daftar dinamis (tahun berjalan dan 2 tahun sebelumnya).

### A5-B29 — CloudUploader: tanpa resumable Drive, tanpa multipart > 5 GB (LOW)

- **Lokasi:** `app/src/main/java/com/harimu/app/core/cloud/CloudUploader.kt`
  (pola per-provider); baseline §4.3.
- **Dampak pengguna:** unggah besar ke Drive gagal total bila koneksi putus di
  tengah; berkas > 5 GB tidak dapat diunggah.
- **Rekomendasi:** resumable upload Drive + multipart S3/R2 bila ukuran berkas
  hasil membenarkan (Fase 10/6).

---

## Temuan yang TIDAK terbukti (dicatat agar tidak diklaim)

| Dugaan awal | Hasil pemeriksaan |
|---|---|
| `GroupGridCard` warna mentah | **Sudah diperbaiki** (`HomeScreen.kt:590`). Bukan temuan. |
| `HariMuTopBar` judul statis | **Sudah diperbaiki** (judul dinamis di semua call site). Bukan temuan. |
| `TextResultPreview` `readText()` sinkron | **Sudah diperbaiki** (`LaunchedEffect` + IO + batas 64 KB). Bukan temuan. |
| `SettingsScreen` scan sinkron | **Sudah diperbaiki** (`withContext(Dispatchers.IO)`). Bukan temuan. |
| AudioStudio campur px/dp | **Sudah diperbaiki** (`AudioTimelineMath`). Bukan temuan. |
| `collectAsState()` | **Sudah diperbaiki** (0 kemunculan; semua `collectAsStateWithLifecycle`). Bukan temuan. |
| `CITY_NOT_FOUND` dead code | **Hidup** — dilempar di `PrayerTimesRepository.kt:21`. Bukan temuan. |
| Mock disajikan sebagai data nyata | **Tidak terbukti** — semua hasil mock berlabel "MOCK" di UI. Bukan temuan. |
| Duplikat registrasi tool (13 ID ×2) | **Tidak terbukti sebagai bug** — `ToolRegistry.duplicateIds()` + tes mengunci 182 ID unik; `distinctBy` adalah dedup yang dijaga, bukan kebocoran diam-diam. |
| `TODO`/`FIXME` di kode main | **0 hasil** (grep 2026-12-01). |
