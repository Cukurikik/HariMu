# 06 — Architecture Decisions (Fase 6, Agent 6)

> **Fase:** Phase 6 (direktif) — API Architecture Design.
> **Tanggal:** 2026-12-01.
> **Arsitek:** Agent 6 — API Architecture Engineer.
> **Dokumen pendamping:** `06-API-ARCHITECTURE.md` (desain),
> `06-INTEGRATION-CONTRACTS.md` (kontrak normatif),
> `06-API-SECURITY.md` (masukan keamanan ke Fase 11).
> **Status keputusan:** "Diputuskan" = disetujui untuk dilaksanakan setelah
> gate Agent 0 (§7.4 `06-API-ARCHITECTURE.md`); "Diusulkan ke Fase 11" =
> opsi dirancang di sini, keputusan final milik Fase 11; "Dibekukan" =
> tidak diputuskan sekarang, ada pagar yang melarang pembangunan di atasnya.
> **Penomoran:** ADR-06-xx (06 = fase direktif, bukan Fase P internal).
> Keputusan arsitektur repo yang sudah ada tetap dicatat di `docs/DECISIONS.md`
> (butir bernomor lanjut) oleh Agent 0/14 — dokumen ini merujuk, bukan
> menduplikasi.

---

## ADR-06-01 — Lapisan HTTP bersama (`HarimuHttp`) di dalam `core/`

- **Status:** Diputuskan (menunggu gate G-1/G-3).
- **Konteks:** 6 klien OkHttp terpisah (D01, A5-B07): timeout 15/20/25 vs
  15/15/20 vs 15/15/20 vs 20/180/180+300 vs 20/300 vs 30/120/180; retry
  hanya di 1 dari 6; cache di 0 dari 6; `ConnectivityManager` di 0 dari 6;
  3 implementasi `get()` hampir identik; 13 instance `Json` (D02). Setiap
  perbaikan perilaku jaringan harus diulang 4–6×. Fase 7 yang menambah tool
  API baru di atas fondasi ini akan menyalin pola yang salah.
- **Opsi yang dipertimbangkan:**
  1. **Lapisan bersama tipis di `core/network/`** (dipilih): satu factory
     `OkHttpClient` + profil per operasi + retry + pre-check + `Json` bersama.
  2. Migrasi ke Retrofit: tipe-aman, tetapi memaksa penulisan ulang 14
     adapter + 13 parser + `AiClient`; manfaatnya (anotasi) tidak sebanding
     dengan biaya pada codebase yang sudah teruji.
  3. Migrasi ke Ktor: multiplatform tidak dibutuhkan; dependency baru besar;
     tim tidak punya bukti Ktor lebih baik untuk kasus ini.
  4. Biarkan tiap klien diperbaiki satu per satu: biaya berulang, perilaku
     tetap tidak konsisten, dan Fase 7 tidak punya fondasi.
- **Keputusan:** Opsi 1. Satu factory + profil per kelas operasi + retry
  terpadu + pre-check + throttle + `Json`/`decode` bersama + batas ukuran +
  UA terpusat + error mapping terpadu + logging ter-redaksi. Migrasi
  bertahap per klien (§7.2 `06-API-ARCHITECTURE.md`); `NusantaraHttp`
  dipertahankan sebagai fasad selama migrasi.
- **Konsekuensi:**
  - Positif: perbaikan perilaku jaringan ditulis sekali; perilaku antar tool
    konsisten; tool baru memakai fondasi yang benar sejak hari pertama.
  - Negatif: migrasi 6 klien adalah pekerjaan 3–5 hari dengan risiko regresi
    (dimigasi uji regresi per klien + migrasi bertahap).
  - Netral: `AiClient` tetap terpisah sebagai konsumen (§3.4 arsitektur);
    `CloudUploader`/`ModelManager` hanya mengganti konstruksi transport.
- **Kontrak terkait:** C-01, C-02, C-13, C-14.
- **Rujukan:** F3-F-01 (3,60), D01, D02, A5-B07, R-12, R-26.

## ADR-06-02 — Timeout per kelas operasi (bukan satu timeout global)

- **Status:** Diputuskan.
- **Konteks:** D11 — satu `OkHttpClient` gateway dengan call timeout 300 dtk
  untuk semua operasi: kamus/kurs dapat menggantung 5 menit. Sebaliknya,
  timeout 15/20/25 dtk Nusantara terlalu pendek untuk provider lambat
  (Currency-api timeout 20 dtk sekali di Fase 2).
- **Opsi yang dipertimbangkan:**
  1. **Profil per kelas operasi** (dipilih): `TEXT`, `TEXT_SLOW`,
     `GATEWAY_TEXT`, `GATEWAY_BINARY`, `GATEWAY_JOB`, `UPLOAD`,
     `MODEL_DOWNLOAD` — nilai dari nilai existing yang terbukti.
  2. Satu timeout global (mis. 30 dtk): sederhana tetapi mengorbankan
     operasi biner (gambar/STT butuh 180 dtk) dan memaksa teks menunggu
     terlalu lama.
  3. Timeout per provider: terlalu halus — 14+ provider × nilai arbitrer,
     sulit dirawat; kelas operasi sudah menangkap perbedaan yang nyata.
- **Keputusan:** Opsi 1, dengan tabel nilai di §4.2 arsitektur. Profil
  dipilih oleh kelas operasi; override per provider hanya bila ada bukti
  tertulis (mis. CDN flaky).
- **Konsekuensi:** Kamus/kurs gateway gagal cepat (60 dtk) alih-alih 300 dtk;
  operasi biner tetap mendapat ruang yang dibutuhkan; perubahan profil
  wajib dicatat di C-01 dengan alasan + bukti.
- **Kontrak terkait:** C-01, C-07, C-13.
- **Rujukan:** F3-F-06 (3,60), F3-H-05 (3,60), D11, A5-B17.

## ADR-06-03 — Retry terpadu mengikuti pola `AiClient`

- **Status:** Diputuskan.
- **Konteks:** Nusantara/Prayer/Area tanpa retry (A5-B02): gagal sesaat =
  gagal total. `AiClient` sudah punya retry yang matang (maks 2, backoff
  eksponensial, hormati `retry-after`, refresh token sekali saat 401).
- **Opsi yang dipertimbangkan:**
  1. **Generalisasi pola `AiClient`** (dipilih): maks 2×, backoff `2^attempt`
     dtk (maks 15 dtk), hormati `retry-after` (1–30 dtk), hanya request aman
     (GET) + 5xx + `IOException`; tanpa retry untuk 4xx selain 429 dan
     request tidak aman.
  2. Retry agresif (maks 5×): meningkatkan keberhasilan sesaat tetapi
     memperbesar beban provider komunitas tanpa SLA dan memperpanjang
     waktu tunggu pengguna.
  3. Tanpa retry (status quo): ditolak — bukti Fase 5 menunjukkan kegagalan
     sesaat adalah pola umum, bukan pengecualian.
- **Keputusan:** Opsi 1. Retry gateway dipertahankan apa adanya (sudah
  memenuhi kebijakan ini). Larangan: tanpa retry auth failure tanpa henti;
  tanpa retry 429 tanpa hormati `retry-after`; tanpa loop tak berhingga.
- **Konsekuensi:** Kegagalan sesaat yang paling sering (jaringan fluktuatif)
  berubah dari "gagal" menjadi "berhasil setelah 1 retry"; provider tidak
  dibebani retry yang tidak sopan.
- **Kontrak terkait:** C-04.
- **Rujukan:** F3-F-03 (3,95), A5-B02, A5-B17.

## ADR-06-04 — Cache respons API di Room (`api_cache`), bukan `OkHttpClient.cache()`

- **Status:** Diputuskan.
- **Konteks:** Tanpa cache di klien mana pun (D04): setiap buka layar =
  panggilan baru; data statis (Qur'an 349 KB, pahlawan, gunung, doa) diunduh
  ulang tanpa alasan; tidak ada konten luring. Dua jalur tersedia: cache
  HTTP (`OkHttpClient.cache()`) atau tabel Room.
- **Opsi yang dipertimbangkan:**
  1. **Tabel Room `api_cache` + TTL per kelas data** (dipilih): kontrol
     penuh atas TTL, pembacaan luring, penanda kejujuran, invalidasi manual,
     dan batas ukuran.
  2. `OkHttpClient.cache()` sebagai utama: murah, tetapi bergantung pada
     header `Cache-Control` provider — provider komunitas sering tidak
     mengirimnya; tidak ada pembacaan luring yang eksplisit; TTL per
     provider tidak dapat diatur.
  3. Tanpa cache klien (andalkan KV gateway saja): ditolak — KV hanya
     membantu 4 utilitas gateway; 14 tool langsung tetap tanpa cache.
- **Keputusan:** Opsi 1. Skema + kelas TTL di §5.4 arsitektur dan C-05.
  Room v6 + `MIGRATION_5_6` + skema `6.json`. Cache klien hanya untuk
  provider langsung + fallback langsung; utilitas gateway mengandalkan KV
  server (tanpa cache ganda). Data cache selalu ditandai ("data per
  {waktu}", "luring").
- **Konsekuensi:**
  - Positif: hemat kuota, lebih cepat, fondasi offline jujur (F3-F-05).
  - Negatif: tabel + migrasi baru; risiko data basi bila TTL salah
    (dimigasi TTL per kelas + penanda + invalidasi manual).
  - Biaya: 1–2 hari implementasi + uji migrasi (Fase 13).
- **Kontrak terkait:** C-05.
- **Rujukan:** F3-F-02 (3,55), F3-F-05 (3,90), D04, A5-B02, A5-B03, R-13.

## ADR-06-05 — Fallback per fungsi (rantai kanonik Fase 2), bukan registry global

- **Status:** Diputuskan.
- **Konteks:** Keputusan kanonik vs fallback Fase 2 §10 hanya ada di dokumen,
  tidak di kode (F3-F-04). 13 dari 14 host langsung adalah layanan komunitas
  tanpa SLA; 19/102 mati di sapuan 2026-11-26 (R1). F-04 sendiri hanya
  mendapat skor 3,30 — peringatan over-engineering dari direktif.
- **Opsi yang dipertimbangkan:**
  1. **Rantai eksplisit per fungsi** (dipilih): satu struktur data per
     fungsi (kanonik → fallback 1 → 2 → 3), eksekutor berurutan meniru
     `chainProvider` server, berhenti di sukses pertama; penanda sumber
     wajib di hasil.
  2. Registry provider global + seleksi otomatis berbasis skor kesehatan:
     ditolak — 14 fungsi, rantai maks 4 langkah, urutan sudah diputuskan
     manusia; mesin seleksi menambah kompleksitas tanpa menambah keputusan.
  3. Fallback manual saja (tombol "coba sumber lain", F3-G-04): diterima
     sebagai **tahap sementara** sebelum rantai otomatis ada — bukan sebagai
     keadaan akhir.
  4. Tanpa fallback: ditolak — R1 adalah risiko yang terbukti, bukan teoritis.
- **Keputusan:** Opsi 1, dengan rantai di §5.2 arsitektur dan C-06.
  Otomatisasi penuh menunggu C-11; sebelum itu, tombol "coba sumber lain"
  adalah jalan yang sah. Urutan rantai adalah kontrak — perubahan urutan
  butuh ADR baru + persetujuan Agent 0.
- **Konsekuensi:** Tool yang "tiba-tiba mati" menjadi tool yang "beralih
  sendiri ke cadangan"; biaya implementasi kecil (satu eksekutor + data
  per fungsi); risiko false-positive dari seleksi otomatis dihindari.
- **Kontrak terkait:** C-06, C-11.
- **Rujukan:** F3-F-04 (3,30), F3-E-01…E-16, A5-B03, R-14, R-07.

## ADR-06-06 — Nasib UploadQueue: migrasi ke WorkManager (keadaan akhir) + reset RUNNING sebagai penahan

- **Status:** Diputuskan (keadaan akhir); penahan sementara disetujui untuk
  Gelombang 1. Menunggu keputusan pemilik P-04 sebagai gate G-2.
- **Konteks:** A5-B01 (HIGH) — satu-satunya bug tanpa jalur pemulihan: tugas
  `RUNNING` terjebak selamanya bila proses mati; tidak bisa di-retry, tidak
  bisa dihapus dari UI. `UploadQueue` bukan WorkManager (D03): antrean hanya
  diproses manual dari UI saat aplikasi hidup; tanpa unggah paralel; tanpa
  resumable; tanpa penjadwalan ulang sistem saat jaringan kembali. Di sisi
  lain, `JobManager` sudah membuktikan pola pemulihan proses-mati
  (`recoverPendingJobs()`, `JobManager.kt:324`) untuk job tool.
- **Opsi yang dipertimbangkan:**
  1. **Migrasi penuh ke WorkManager** (dipilih sebagai keadaan akhir):
     antrean persisten dipindah dari `queue.json` ke WorkManager/Room;
     sistem menjadwalkan ulang saat jaringan kembali / proses hidup lagi;
     `Constraints` (network) + backoff sistem; konsisten dengan
     `JobManager` yang sudah memakai WorkManager untuk semua tool berat.
  2. **Perbaikan minimal saja** (reset `RUNNING`→`QUEUED` saat startup +
     retry/hapus di UI): murah (0,5–1 hari), menutup lubang pemulihan, tetapi
     **tidak** memperbaiki akar: unggah tetap hanya berjalan saat aplikasi
     hidup dan tombol ditekan; tanpa penjadwalan ulang sistem.
  3. **Meniru `recoverPendingJobs()` tanpa WorkManager** (reset + resume
     otomatis saat startup di `HariMuApp.onCreate()`): menengah — memperbaiki
     pemulihan, tetapi tetap tanpa penjadwalan sistem dan tanpa `Constraints`.
  4. Biarkan seperti sekarang: ditolak — A5-B01 adalah HIGH tanpa pemulihan.
- **Keputusan:** Opsi 1 sebagai keadaan akhir; **opsi 2 dikerjakan dulu**
  sebagai penahan sementara (R-01/R-02, Gelombang 1) karena migrasi penuh
  memakan 3–5 hari dan menyentuh migrasi status antrean. Opsi 3 ditolak
  sebagai keadaan akhir (setengah jalan: menambah kompleksitas tanpa
  mendapat penjadwalan sistem) — tetapi pola `recoverPendingJobs()` dipakai
  sebagai acuan perilaku yang harus dicapai migrasi.
- **Konsekuensi:**
  - Penahan (opsi 2): bug A5-B01 tidak lagi dapat direproduksi (RV-07);
    pengguna dapat me-retry/menghapus tugas basi; UI menampilkan semua
    tugas (ganti `take(5)`).
  - Migrasi (opsi 1): unggah berjalan di background sistem, dijadwalkan
    ulang otomatis, menghormati konektivitas; perlu migrasi status
    `queue.json` → WorkManager/Room + tes "proses mati saat RUNNING"
    (Fase 13); perlu keputusan apakah antrean lama yang `QUEUED` ikut
    bermigrasi atau diproses habis dulu (diputuskan saat implementasi F-12,
    dicatat di C-15).
  - Risiko migrasi: perubahan perilaku antrean yang sudah teruji
    (`UploadRetryPolicy` 2s/8s/30s maks 3× dipertahankan sebagai kebijakan
    di dalam Worker — bukan diganti backoff WorkManager secara diam-diam).
- **Kontrak terkait:** C-15.
- **Rujukan:** A5-B01, D03, R-01, R-02, R-24, P-04.

## ADR-06-07 — Kontrak respons kamus gateway v2 (sinonim/contoh/audio)

- **Status:** Diputuskan (menunggu gate G-4: rilis bersamaan gateway + APK).
- **Konteks:** A5-B05 (HIGH) — `dictionary.ts:119-131` membuang
  `phonetics[].audio`, `meanings[].synonyms/antonyms`,
  `definitions[].example`, dan memotong 3 definisi × 4 makna. Gateway kini
  **live** (koreksi §0), sehingga data yang dibuang berdampak pada pengguna
  nyata. Klien (`AiClient.kt:519-547`) hanya merender apa yang dikirim gateway.
- **Opsi yang dipertimbangkan:**
  1. **Kontrak v2 aditif + perubahan bentuk `definitions`** (dipilih):
     `definitions` menjadi `{definition, example?}`, tambah `synonyms`,
     `antonyms`, `audioUrl`, `totalDefinitions`, `truncated`; batas
     3 definisi × 4 makna dipertahankan tetapi **diberi penanda**.
  2. Kirim semua field mentah tanpa batas: ditolak — respons kamus bisa
     besar (puluhan definisi); batas melindungi kuota + memori.
  3. Hanya tambah field tanpa mengubah bentuk: ditolak — `example` melekat
     pada definisi, bukan pada makna; bentuk datar tidak dapat
     merepresentasikannya dengan benar.
  4. Perbaiki hanya di UI: ditolak — data sudah dibuang di gateway sebelum
     sampai ke klien (koreksi Fase 5 §1).
- **Keputusan:** Opsi 1. Detail normatif di C-09. Deskripsi tool diperbaiki
  menjadi "Free Dictionary API (data Wiktionary, CC BY-SA)" (A5-B25/R-03).
  UI menampilkan sinonim + contoh + tombol audio (Media3) + penanda
  "menampilkan 3 dari N definisi".
- **Konsekuensi:** Perubahan breaking yang disengaja — wajib rilis bersamaan
  gateway + APK (gate G-4); tidak ada dukungan klien lama (asumsi §9.2
  arsitektur: gateway + APK dirilis sebagai satu paket inisiatif).
- **Kontrak terkait:** C-09, C-10.
- **Rujukan:** A5-B05, A5-B22, A5-B25, F3-B-02 (4,40), R-19, R-03.

## ADR-06-08 — Token instal AI: opsi dirancang, keputusan final diserahkan ke Fase 11

- **Status:** **Diusulkan ke Fase 11** (bukan diputuskan di sini).
- **Konteks:** Token instal AI disimpan plaintext di DataStore
  (`SettingsRepository.kt:49-50`, A5-B04/D05/H-01). Komentar kode mengakui
  ini disengaja (token dapat dicabut server). Permukaan serangan: perangkat
  root dapat membaca token (TTL 30 hari) dan memakai kuota gateway.
  Infrastruktur enkripsi sudah ada (`SecretBox`, AES-256-GCM, Keystore).
- **Opsi yang dirancang (untuk Fase 11):**
  1. **Migrasi token ke SecretBox** (direkomendasikan fase ini):
     `SettingsRepository.saveAiToken()` menulis `SecretBox.seal(token)`
     ke kunci DataStore yang sama (format `sb1:…`); `aiToken()` melakukan
     `unseal` bila `isSealed`; migrasi satu kali jalan untuk token lama
     (baca plaintext → segel → tulis kembali). Tanpa perubahan skema
     DataStore; tanpa perubahan API `AiClient` (ia tetap memanggil
     `settings.aiToken()`).
  2. Tetap plaintext + andalkan revokasi server: biaya nol, tetapi
     permukaan serangan tetap; hanya dapat diterima bila Fase 11 menilai
     risiko root rendah.
  3. Token di Keystore langsung (tanpa SecretBox): lebih rumit, tanpa
     manfaat di atas SecretBox yang sudah ada.
  4. Token per sesi (tanpa penyimpanan): memaksa `POST /v1/install` tiap
     buka aplikasi — boros kuota install (10/menit + 40/hari/IP) dan
     memperlambat startup.
- **Rekomendasi fase ini (bukan keputusan):** opsi 1. Alasan: infrastruktur
  sudah ada dan teruji (`CloudCredentialStore` memakai pola yang sama);
  migrasi satu kali jalan; biaya ~1 hari (R-20).
- **Konsekuensi bila opsi 1 dipilih:** token tidak lagi ditemukan di
  `harimu_settings` plaintext; kunci master Keystore menjadi titik
  kegagalan baru (bila Keystore di-reset, token lama tidak dapat dibuka —
  ditangani dengan `install` ulang otomatis saat `unseal` gagal).
- **Yang tidak diputuskan di sini:** pilihan akhir, jadwal migrasi, dan
  evaluasi SQLCipher (ADR-06-14). Fase 11 memutuskan.
- **Kontrak terkait:** C-12; detail ancaman di `06-API-SECURITY.md` §4.
- **Rujukan:** A5-B04, D05, F3-H-01 (3,45), R-20, P-05.

## ADR-06-09 — Tanpa Retrofit / Ktor — tetap OkHttp + kotlinx.serialization

- **Status:** Diputuskan.
- **Konteks:** Tidak ada Retrofit/Ktor di repo (grep 0). Usulan migrasi
  library muncul secara berkala; direktif (Aturan 5) melarang arsitektur
  baru tanpa justifikasi terukur.
- **Opsi yang dipertimbangkan:**
  1. **Tetap OkHttp 4.12.0 + kotlinx-serialization 1.7.3** (dipilih):
     sudah ada, teruji (369 unit + 22 instrumented hijau), cukup untuk
     semua kebutuhan (GET/POST/multipart/streaming).
  2. Retrofit: anotasi + converter; biaya migrasi 14 adapter + `AiClient`;
     manfaat utamanya (deklaratif) tidak menyelesaikan masalah nyata
     (timeout/retry/cache/fallback adalah masalah kebijakan, bukan library).
  3. Ktor: client multiplatform; tidak dibutuhkan (Android saja); dependency
     besar; tim belum punya bukti keunggulan untuk kasus ini.
- **Keputusan:** Opsi 1. Bila Fase 7 mengusulkan library baru, wajib ukur
  dampak ukuran APK (F3-I-07) + tulis ADR baru.
- **Konsekuensi:** Tidak ada churn migrasi; lapisan bersama (§4) dibangun di
  atas OkHttp yang sudah dikenal tim.
- **Kontrak terkait:** C-01.
- **Rujukan:** F3-I-07 (4,20), Aturan 5 direktif.

## ADR-06-10 — Pengaturan provider + Diagnostik API (opt-in, read-only dulu)

- **Status:** Diputuskan.
- **Konteks:** Settings tidak punya pengaturan timeout/retry/cache/provider/
  diagnostik (baseline §7, D10, A5-B15). Pengguna dan pengembang buta
  terhadap kesehatan provider; kegagalan hanya dapat didiagnosis dari log.
- **Opsi yang dipertimbangkan:**
  1. **Layar Diagnostik read-only + pemilih provider opt-in per fungsi**
     (dipilih): status tiap provider (terakhir berhasil/gagal + kapan),
     rantai fallback aktif, ukuran cache, kuota gateway; override per
     fungsi via kunci DataStore C-12.
  2. Layar diagnostik + kontrol penuh (ubah timeout, matikan retry, ganti
     base URL bebas): ditolak — terlalu banyak tombol yang dapat merusak
     perilaku; pengguna yang membutuhkan itu adalah pengembang, bukan
     pengguna akhir.
  3. Tanpa permukaan diagnostik (diagnosis hanya lewat log): ditolak —
     D10 adalah utang operasional yang nyata.
- **Keputusan:** Opsi 1. Diagnostik tidak mengubah perilaku default;
  pemilih provider bersifat opt-in dan per fungsi (bukan mode global).
- **Konsekuensi:** Transparansi + jalan keluar darurat saat provider mati;
  nilai pengembang (debugging) lebih besar daripada nilai pengguna akhir —
  itu diterima secara eksplisit.
- **Kontrak terkait:** C-12, C-14.
- **Rujukan:** F3-F-10 (3,50), F3-G-09, D10, A5-B15, R-27.

## ADR-06-11 — Kontrak dorman dibekukan (`requiresModel`, `heavyBackground`, `downloadUrls`)

- **Status:** **Dibekukan** (tidak diputuskan isi vs hapus; ada pagar).
- **Konteks:** `Tool.requiresModel` tidak pernah non-null;
  `heavyBackground` tidak pernah di-override (dorman);
  `ModelRegistry.downloadUrls` sengaja kosong — 4 `ModelSpec` terdefinisi
  tetapi tidak ada URL unduhan (D06, A5-B16). Jalur eksekusi yang tidak
  pernah diuji; klaim "ML on-device" tidak didukung artefak.
- **Opsi yang dipertimbangkan:**
  1. **Bekukan + pagar** (dipilih): kontrak tetap ada; Fase 7 **dilarang**
     membangun di atas `requiresModel`/`heavyBackground` (gate G-7);
     keputusan isi-vs-hapus ditunda sampai Agent 0 tahu apakah model
     nyata akan disediakan.
  2. Hapus sekarang: membersihkan, tetapi churn tanpa manfaat pengguna
     (tidak ada perilaku yang berubah); risiko merusak tes yang merujuk
     field tersebut.
  3. Isi `downloadUrls` dengan model nyata: di luar lingkup fase ini —
     butuh keputusan lisensi + hosting + uji unduhan (P-06).
- **Keputusan:** Opsi 1. Pagar G-7 dicatat di gate arsitektur. Bila model
  nyata disediakan di masa depan, keputusan diaktifkan kembali lewat ADR baru.
- **Konsekuensi:** Tidak ada pekerjaan di fase ini; risiko regresi dari
  pembangunan di atas kontrak dorman dicegah oleh pagar.
- **Kontrak terkait:** — (pagar, bukan kontrak).
- **Rujukan:** D06, A5-B16, R-28, P-06.

## ADR-06-12 — User-Agent + atribusi terpusat; pagination dibatasi 50/halaman

- **Status:** Diputuskan.
- **Konteks:** Dua kekurangan kecil yang berbiaya rendah tetapi wajib
  kepatuhan: (a) tidak ada UA terpusat — Wikipedia/Wiktionary/Nominatim/
  MusicBrainz/Open Food Facts mewajibkan UA deskriptif, tanpanya IP dapat
  diblokir (F3-F-07); (b) CORE-16 tanpa batas hasil — payload 503 KB
  dirender utuh (A5-B06, F3-C-03).
- **Opsi yang dipertimbangkan:**
  - UA: (1) **satu konstanta + interceptor** (dipilih) vs (2) UA per tool
    (ditolak — mudah lupa, tidak konsisten).
  - Pagination: (1) **batas 50 item/halaman + reuse pola NUS-03/NUS-07**
    (dipilih) vs (2) komponen paging baru (ditolak bila pola existing cukup).
- **Keputusan:** UA `HariMu/1.0 (Android; +https://github.com/Cukurikik/HariMu)`
  (bentuk akhir diselaraskan dengan UA gateway yang sudah ada) dikirim di
  semua request keluar; komponen atribusi di UI hasil + `docs/LICENSES.md`
  (Agent 14). Setiap hasil daftar API dibatasi 50 item/halaman; debounce
  pencarian 300–500 ms (kecuali Nominatim: tanpa autocomplete).
- **Konsekuensi:** Mencegah blokir + memenuhi lisensi; CORE-16 "jakarta"
  < 100 KB (kriteria R-15).
- **Kontrak terkait:** C-01, C-08, C-14.
- **Rujukan:** F3-F-07 (3,55), F3-F-08 (3,70), F3-H-04, F3-H-07, F3-I-04,
  A5-B06, R-15.

## ADR-06-13 — Pelacakan kesehatan provider pasif (tanpa probe berkala)

- **Status:** Diputuskan.
- **Konteks:** F3-F-04 mengusulkan registry + health tracking + fallback
  otomatis. Bagian "registry + fallback otomatis penuh" ditolak di ADR-06-05
  sebagai over-engineering; bagian "health tracking" masih perlu diputuskan
  bentuknya.
- **Opsi yang dipertimbangkan:**
  1. **Pencatatan pasif** (dipilih): setiap percobaan repository menulis
     hasil ke tabel `provider_health` (sukses/gagal, kapan, kind,
     `consecutiveFailures`); Diagnostik API menampilkan status; **tidak ada**
     probe berkala, **tidak ada** penonaktifan otomatis.
  2. Probe berkala (WorkManager periodik ping provider): ditolak — boros
     data/baterai untuk 14 host; manfaatnya (deteksi mati lebih cepat)
     tidak sebanding karena pengguna akan menemukan kegagalan saat memakai
     tool itu juga.
  3. Penonaktifan otomatis berbasis skor: ditolak — false positive
     (jaringan pengguna buruk ≠ provider mati); penonaktifan adalah
     keputusan manusia.
  4. Tanpa pelacakan sama sekali: ditolak — tanpa data, keputusan fallback
     berikutnya dibuat buta.
- **Keputusan:** Opsi 1. Skema di C-11. `consecutiveFailures` dipakai untuk
  peringatan di Diagnostik, bukan untuk aksi otomatis.
- **Konsekuensi:** Data kesehatan tersedia untuk keputusan manusia; biaya
  runtime nyaris nol (satu tulis Room per percobaan); tidak ada background
  work baru.
- **Kontrak terkait:** C-11, C-14.
- **Rujukan:** F3-F-04 (3,30), R1.

## ADR-06-14 — SQLCipher untuk Room: opsi dirancang, keputusan diserahkan ke Fase 11

- **Status:** **Diusulkan ke Fase 11** (bukan diputuskan di sini).
- **Konteks:** Room tanpa SQLCipher (`AppDatabase.kt`): riwayat/favorit
  plaintext di disk; hanya private key vault yang tersegel Keystore
  (A5-B04, D05). Enkripsi penuh akan melindungi data di perangkat root,
  tetapi menambah ukuran APK + overhead performa + risiko migrasi.
- **Opsi yang dirancang (untuk Fase 11):**
  1. **SQLCipher untuk seluruh `harimu.db`** (via `SupportFactory` +
     passphrase yang disimpan di Keystore/SecretBox): perlindungan penuh;
     biaya: ukuran APK bertambah (library SQLCipher ~beberapa MB — wajib
     diukur, F3-I-07), overhead baca/tulis, migrasi database terenkripsi
     (export + re-encrypt) yang berisiko bila gagal di tengah jalan.
  2. **Enkripsi selektif kolom sensitif saja** (mis. `textOutput`/
     `errorMessage` di `history` bila mengandung data sensitif): biaya
     lebih kecil, tetapi cakupan parsial dan kompleksitas query meningkat.
  3. **Tetap plaintext + dokumentasikan alasan**: dapat diterima bila
     Fase 11 menilai data riwayat/favorit bukan data sensitif (bukan
     kredensial, bukan isi pribadi) dan biaya SQLCipher tidak sebanding.
- **Rekomendasi fase ini (bukan keputusan):** Fase 11 mengukur dulu
  (ukuran APK + performa baca/tulis + keberhasilan migrasi di perangkat
  uji) sebelum memutuskan — R-21 (2–3 hari termasuk pengukuran). Bila
  diputuskan "ya", migrasi dilakukan sebagai proyek tersendiri dengan
  cadangan (backup `.omni` sebelum migrasi) + tes pemulihan.
- **Yang tidak diputuskan di sini:** pilihan akhir dan jadwal. Fase 11
  memutuskan; desain ini hanya memastikan tidak ada pekerjaan Fase 7 yang
  mengasumsikan Room terenkripsi atau tidak.
- **Kontrak terkait:** — (masukan keamanan).
- **Rujukan:** A5-B04, D05, R-21, P-05, `06-API-SECURITY.md` §6.

---

## Ringkasan keputusan

| ADR | Keputusan | Status |
|---|---|---|
| ADR-06-01 | Lapisan HTTP bersama tipis di `core/network/` | Diputuskan |
| ADR-06-02 | Timeout per kelas operasi | Diputuskan |
| ADR-06-03 | Retry terpadu (pola `AiClient`) | Diputuskan |
| ADR-06-04 | Cache Room `api_cache` + TTL per kelas | Diputuskan |
| ADR-06-05 | Fallback per fungsi (rantai kanonik) | Diputuskan |
| ADR-06-06 | UploadQueue → WorkManager (akhir) + reset sebagai penahan | Diputuskan (akhir) |
| ADR-06-07 | Kontrak kamus gateway v2 | Diputuskan |
| ADR-06-08 | Token instal → opsi SecretBox | Diusulkan ke Fase 11 |
| ADR-06-09 | Tanpa Retrofit/Ktor | Diputuskan |
| ADR-06-10 | Diagnostik API + pemilih provider opt-in | Diputuskan |
| ADR-06-11 | Kontrak dorman dibekukan + pagar G-7 | Dibekukan |
| ADR-06-12 | UA + atribusi terpusat; paging 50/halaman | Diputuskan |
| ADR-06-13 | Health tracking pasif (tanpa probe) | Diputuskan |
| ADR-06-14 | SQLCipher — opsi dirancang | Diusulkan ke Fase 11 |

**Keputusan yang diserahkan ke Fase 11 (jangan diputuskan sepihak di fase lain):**
ADR-06-08 (token instal → SecretBox) dan ADR-06-14 (SQLCipher). Keduanya
dirancang opsinya di sini + di `06-API-SECURITY.md`, tetapi keputusan final
milik Fase 11 (Security Engineer) dengan persetujuan pemilik.

---

*Dokumen ini adalah hasil Fase 6 (Agent 6). Bila sebuah ADR perlu diubah,
tulis ADR baru yang menggantikan (dengan nomor baru + merujuk ADR lama),
jangan ubah isi ADR lama diam-diam.*
