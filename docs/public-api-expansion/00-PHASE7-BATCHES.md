# 00 — Phase 7 Batches (7A/7B/7C) + Gate Review (Fase 0, Agent 0)

> **Tanggal:** 2026-12-01.
> **Penulis:** Agent 0 — Chief Architect & Project Coordinator.
> **Status:** **GATE APPROVED** — Fase 7 boleh dimulai, batch 7A jalan duluan
> (lihat §9).
> **Dasar putusan:** `Big_Task.md` (Phase 6 gate + Phase 7),
> `06-API-ARCHITECTURE.md` §7.4 (gate G-1…G-8), `06-ARCHITECTURE-DECISIONS.md`
> (ADR-06-01…14), `06-INTEGRATION-CONTRACTS.md` (C-01…C-15),
> `06-API-SECURITY.md`, `00-BASELINE.md`, `00-IMPLEMENTATION-ROADMAP.md`,
> `00-OWNERSHIP-MATRIX.md`, `04-PRIORITY-SCORE.md` (§6–§7),
> `04-QUICK-WINS.md`, `05-REPAIR-PLAN.md` (§0, Gelombang 1–4),
> `03-FEATURE-OPPORTUNITIES.md` (F3-A/E/B/C/F/G/H/I),
> `02-API-VERIFICATION-RESULTS.json` (blok `gateway`).
> **Verifikasi kode (salinan kerja lokal, 2026-12-01):** tidak ada Retrofit/Ktor
> di `gradle/libs.versions.toml` maupun `app/build.gradle.kts`; Room v5
> (`AppDatabase.kt:19`, hanya `MIGRATION_4_5`); `UploadQueue` tanpa reset/
> pemulihan (hanya `RUNNING` disetel di `UploadQueue.kt:142`);
> `Tool.requiresModel` default `null`, `heavyBackground` default `false`
> (`ToolModels.kt:242-244`), `ModelRegistry.downloadUrls = emptyMap()`
> (`ModelManager.kt:48`); `ConnectivityManager` 0 kemunculan di `app/src/main`;
> 6 klien HTTP ada (`NusantaraHttp`, `PrayerTimesApi`, `AreaLookupApi`,
> `AiClient`, `ModelManager`, `CloudUploader`); gateway `GET /v1/health` →
> HTTP 200 `{"status":"ok","version":"1.0.0","mode":"live"}` (Fase 2, VERIFIED).
> **Ruang lingkup dokumen ini:** keputusan gate + pembagian batch + larangan.
> Bukan desain baru — bila sebuah kontrak perlu diubah, jalurnya adalah ADR
> baru + persetujuan Agent 0 (bukan edit diam-diam dokumen Fase 6).

---

## 1. Keputusan gate G-1…G-8

| Gate | Putusan | Ringkasan alasan (detail di bawah) |
|---|---|---|
| G-1 🔒 | **APPROVED** | `HarimuHttp` tipis (bukan framework); tanpa Retrofit/Ktor konsisten dengan baseline; cache Room + TTL masuk akal; fallback per fungsi mengikuti kanonik Fase 2. |
| G-2 🔒 | **APPROVED** | ADR-06-06: migrasi penuh ke WorkManager sebagai keadaan akhir + reset RUNNING→QUEUED sebagai penahan. Satu syarat mengikat: adendum C-15 soal antrean QUEUED lama sebelum F-12 (lihat G-2). |
| G-3 🔒 | **APPROVED** (dengan amandemen penjadwalan, ditutup di dokumen ini) | Cakupan file §3.3 jelas dan bebas tabrakan; satu celah ditemukan — migrasi transport `CloudUploader`/`ModelManager` tidak punya nomor tahap — ditutup dengan tahap baru F-8b (§4.6), bukan dikembalikan ke Agent 6. |
| G-4 | **APPROVED** (dengan syarat) | Kontrak kamus v2 disetujui; rilis wajib bersamaan gateway + APK; Agent 17 wajib mengonfirmasi tidak ada klien lama di lapangan sebelum rilis (lihat G-4). |
| G-5 | **APPROVED** | Room v6 + `MIGRATION_5_6` dijadwalkan eksplisit sebagai F-5 dengan SQL lengkap, skema `6.json`, dan uji migrasi wajib. |
| G-6 | **CONFIRMED** (larangan tetap berlaku) | Daftar larangan E-15/E-16/token/SecretBox/SQLCipher + turunan K1–K5 dicatat di §7; tidak satu pun dijadwalkan di batch mana pun. |
| G-7 | **CONFIRMED** (pagar tetap berlaku) | Larangan membangun di atas `requiresModel`/`heavyBackground`/`downloadUrls` dikonfirmasi; ketiganya terbukti dorman di kode. |
| G-8 | **CONFIRMED** (pagar + daftar paralel) | Tidak ada tool API baru sebelum F-1…F-4 selesai; pekerjaan yang BOLEH paralel ditetapkan di §3 (R-01…R-11 + item Gelombang 0 client-side). |

**Hasil keseluruhan: GATE APPROVED.** Tidak ada gate yang berstatus
REVISED-REQUIRED atau REJECTED. Dua gate membawa syarat mengikat (G-2, G-4)
dan satu membawa amandemen penjadwalan yang ditutup di dokumen ini (G-3);
ketiganya dicatat eksplisit di bawah agar tidak menjadi "catatan samar".

### G-1 — Desain 06-* disetujui

**APPROVED.** Pemeriksaan per butir:

1. **`HarimuHttp` tipis, bukan framework.** Delapan file baru semuanya di
   dalam `core/network/` tanpa modul Gradle baru (§3.3, §1.3); bentuk
   repository tidak berubah (`suspend fun …(): Result<T>` via
   `HarimuHttp.run`, §2.2/§3.2); 13 parser `*Json` dipertahankan, yang
   disatukan hanya instance `Json` + pembungkus `decode` (§4.6);
   `AiClient` tetap terpisah sebagai konsumen, logika auth/token/retry-nya
   tidak dilebur (§3.4); tidak ada registry provider global, tidak ada
   seleksi otomatis, tidak ada probe berkala (§1.3, ADR-06-05/06-13).
2. **Tanpa Retrofit/Ktor, konsisten dengan baseline.** Diverifikasi dari
   kode: 0 kemunculan "retrofit"/"ktor" di `gradle/libs.versions.toml`
   dan `app/build.gradle.kts`. ADR-06-09 menolak keduanya dengan alasan
   biaya-manfaat yang tertulis (penulisan ulang 14 adapter + `AiClient`
   tanpa menyelesaikan masalah kebijakan timeout/retry/cache/fallback).
3. **Cache Room + TTL masuk akal.** TTL per kelas menyamai cache KV
   gateway bila ada (RATES 12 jam, DICTIONARY 7 hari, GEOCODE 30 hari,
   §5.4/C-05); batas 1 MB/entri dan 50 MB total dibenarkan payload
   terbesar yang terverifikasi (surah Qur'an 349 KB, kode pos 503 KB);
   penanda kejujuran ("data per {waktu}", "luring") wajib (C-05 §4–§5);
   respons error tidak pernah menimpa cache baik; tidak ada cache ganda
   untuk utilitas gateway (mengandalkan KV server).
4. **Fallback per fungsi mengikuti kanonik Fase 2.** Tabel §5.2 identik
   dengan C-06 §1 dan `03-PROVIDER-FALLBACKS.md`; semua provider
   VERIFIED / VERIFIED_WITH_LIMITATIONS; urutan adalah kontrak (perubahan
   butuh ADR baru + persetujuan Agent 0); penanda sumber wajib di UI.

**Koreksi kecil yang dicatat (bukan blocker):** baseline §5 menyebut
"empat klien HTTP", sedangkan arsitektur menghitung 6 (menambah
`ModelManager` + `CloudUploader`). Angka yang benar adalah 6, dan desain
memakai 6 — tidak ada pekerjaan yang terlewat karena selisih ini.
Klarifikasi: deskripsi F-1 menyebut tiga profil (`TEXT`/`GATEWAY_TEXT`/
`GATEWAY_BINARY`) sedangkan §4.2 mendefinisikan tujuh; empat profil
lainnya tiba bersama konsumennya (`UPLOAD`/`MODEL_DOWNLOAD` di F-8b,
`GATEWAY_JOB` di F-8/F-10). Bukan cacat — dicatat agar tidak dibaca
sebagai pengurangan cakupan.

### G-2 — ADR-06-06 (UploadQueue → WorkManager)

**APPROVED.** Migrasi penuh ke WorkManager sebagai keadaan akhir (F-12,
3–5 hari) + reset `RUNNING`→`QUEUED` saat startup sebagai penahan
sementara (F-9/R-01, 0,5–1 hari). Alasan:

- Bug A5-B01 (HIGH) terverifikasi nyata di kode: `UploadQueue` tidak
  punya reset/pemulihan apa pun (hanya `RUNNING` disetel di
  `UploadQueue.kt:142`; `writeLocked` menulis ulang `queue.json` utuh).
- Pola pemulihan proses-mati sudah terbukti di repo
  (`JobManager.recoverPendingJobs()`, `JobManager.kt:324`) — migrasi
  mengadopsi pola yang ada, bukan menemukan pola baru.
- `UploadRetryPolicy` (2s/8s/30s, maks 3×) dipertahankan sebagai kebijakan
  di dalam Worker (C-15 §2) — bukan diganti backoff WorkManager
  diam-diam.
- Opsi 3 (meniru `recoverPendingJobs()` tanpa WorkManager) ditolak
  sebagai keadaan akhir dengan alasan tertulis (setengah jalan: tanpa
  penjadwalan sistem) — penolakan ini disetujui.

**Syarat mengikat (bukan catatan samar):** pertanyaan terbuka ADR-06-06 —
"antrean lama yang `QUEUED` ikut bermigrasi atau diproses habis dulu" —
**wajib** dijawab tertulis sebagai adendum C-15 sebelum F-12 dimulai.
Pemilik: Agent 10; penyetuju: Agent 0. F-12 tidak boleh dimulai tanpa
adendum ini. Keputusan ini sekaligus menutup **P-04** (repair plan §0):
migrasi penuh sebagai keadaan akhir, reset dulu sebagai penahan.

### G-3 — Cakupan file §3.3 + ownership

**APPROVED, dengan amandemen penjadwalan yang ditutup di dokumen ini.**

- Cakupan file §3.3 lengkap dan bebas tabrakan: tiap file punya satu
  pemilik per tahap; file bersama (`AppDatabase`, `Entities`, `Daos`,
  `SettingsRepository`, `ToolRegistry`, `ToolModels`) bertanda 🔒 di
  matriks ownership dengan Agent 6 sebagai pemilik desain.
- **Celah yang ditemukan:** §3.3 mencantumkan `CloudUploader.kt` dan
  `ModelManager.kt` sebagai UBAH (transport memakai factory bersama),
  tetapi tabel tahap §7.2 tidak memberi nomor tahap untuk migrasi
  transport keduanya (F-2 = Nusantara, F-3 = Prayer+Area, F-8 =
  `AiClient`). Repair plan R-12 memang mencantumkan keenam klien, tetapi
  arsitektur tidak menjadwalkannya.
- **Penutup (keputusan Agent 0, bukan revisi desain):** tambah tahap
  **F-8b** — "Transport `CloudUploader` + `ModelManager` memakai factory
  bersama (profil `UPLOAD` / `MODEL_DOWNLOAD`); logika SigV4/OAuth/
  resumable dan `downloadUrls` tidak disentuh" — pemilik Agent 10,
  prasyarat F-1, dijadwalkan di batch 7A (§4.6). Tidak ada perubahan
  desain yang dibutuhkan; Agent 6 tidak perlu merevisi dokumennya.
- Amandemen ownership terkait dicatat di `00-OWNERSHIP-MATRIX.md`
  (file `core/network/*` baru, `UploadQueue.kt`,
  `backend/ai-gateway/src/providers/dictionary.ts`).

### G-4 — Kontrak kamus v2 (C-09), breaking, rilis bersamaan

**APPROVED, dengan syarat mengikat.**

- Kontraknya sendiri sehat: perubahan breaking disengaja dan
  terdokumentasi (`definitions` dari string menjadi
  `{definition, example?}`); penambahan `synonyms`/`antonyms`/`audioUrl`/
  `totalDefinitions`/`truncated` bersifat aditif; kunci cache KV
  diberi penanda versi (`dict:v2:{lang}:{word}`, C-09 §6) agar entri v1
  tidak terbaca sebagai v2; mapping fallback langsung ke skema v2
  didefinisikan (C-09 §5).
- Asumsi §9.2 ("tidak ada klien lama di lapangan yang perlu didukung"):
  tidak ada bukti rilis publik (Play Store) di baseline maupun dokumen
  fase mana pun; aplikasi v1.0.0 (versionCode 1) sejauh ini hanya
  dibangun sebagai debug APK via CI/Harness. Asumsi ini adalah bukti
  terbaik yang tersedia, tetapi berupa *ketiadaan* bukti — karena itu:
- **Syarat 1:** F-10 boleh diimplementasikan sekarang, tetapi **rilis
  hanya bersamaan** gateway + APK. Bila jadwal deploy gateway tidak
  dapat dipastikan, kode F-10 ditahan dari rilis (tidak dirilis
  setengah).
- **Syarat 2:** Agent 17 wajib mengonfirmasi sebelum rilis bahwa tidak
  ada APK lama di lapangan yang memakai kontrak kamus v1. Bila ternyata
  ada, rilis wajib memakai respons berversi/skema ganda — diputuskan
  lewat ADR baru, bukan dengan mengabaikan syarat ini.
- **Syarat 3:** koordinasi jadwal rilis gateway adalah milik Agent 17
  (Phase 17).
- **Koreksi terhadap Fase 4 yang dicatat di sini:** Fase 4 menaruh B-02
  (sinonim/contoh/audio) di Gelombang 0 sebagai quick win dengan catatan
  "data sudah diterima gateway, hanya belum dirender". Fase 6 membuktikan
  catatan itu salah: gateway **membuang** data tersebut
  (`dictionary.ts:119-131`). B-02 bukan quick win client-side — ia
  adalah F-10/R-19 dan dijadwalkan di batch 7B (§5), bukan 7A.

### G-5 — Room v6 + MIGRATION_5_6

**APPROVED.** Dijadwalkan eksplisit sebagai **F-5** (0,5–1 hari, pemilik
Agent 6/7, prasyarat F-0): SQL lengkap di §7.3 (`CREATE TABLE api_cache`
+ 2 indeks, `CREATE TABLE provider_health`), bersifat aditif saja (tidak
ada perubahan pada 6 tabel existing), skema `6.json` wajib di-commit,
uji migrasi wajib di Fase 13 (§8). Diverifikasi: database saat ini v5
dengan hanya `MIGRATION_4_5` (`AppDatabase.kt:19,31`). Tidak ada celah.

### G-6 — Pekerjaan tertunda prasyarat dilarang dijadwalkan

**CONFIRMED — larangan tetap berlaku.** Daftar larangan (§7) mencakup:

- **E-15** (LibreTranslate langsung, POST `/translate` belum diuji) —
  tertahan K3 (uji POST + uji route gateway ber-auth).
- **E-16** (Open-Meteo langsung) — tertahan K1 (keputusan komersial).
- **R-20** token instal → SecretBox dan **R-21** evaluasi SQLCipher —
  tertahan P-05; keputusan final milik Fase 11 (ADR-06-08/06-14).
  Ini sekaligus putusan **P-05**: *tidak diputuskan sekarang* — diserahkan
  ke Fase 11 sesuai desain. Tidak ada pekerjaan Fase 7 yang boleh
  mengasumsikan token tersegel atau Room terenkripsi.
- Turunan K1–K5: B-06 (prakiraan per jam/harian, K1 + endpoint belum
  diuji), A-10 (MusicBrainz non-komersial, K1), A-13 (K5 + K1), A-11
  (K3), A-12 versi peta (K5), D-01 (K1), seluruh P2 (K2), C-07 penuh
  (sampai E-15/E-16 lolos). **E-14** (EuroRates) ditolak/skip oleh Fase 4
  (skor 3,05, pasangan EUR saja) — juga dilarang dijadwalkan.

### G-7 — Larangan membangun di atas kontrak dorman

**CONFIRMED — pagar tetap berlaku.** Diverifikasi dari kode:
`Tool.requiresModel` default `null` (`ToolModels.kt:242`),
`heavyBackground` default `false` (`:244`),
`ModelRegistry.downloadUrls = emptyMap()` (`ModelManager.kt:48`).
ADR-06-11 membekukan ketiganya; Fase 7 dilarang membangun di atas
`requiresModel`/`heavyBackground`/`downloadUrls`. Ini sekaligus putusan
**P-06**: *dibekukan, bukan dihapus* — keputusan isi-vs-hapus tetap
terbuka untuk ADR baru bila model nyata disediakan di masa depan.
F-12 (WorkManager untuk UploadQueue) tidak terpengaruh pagar ini
(antrean unggah, bukan kontrak tool).

### G-8 — Tidak ada tool API baru sebelum F-1…F-4 selesai

**CONFIRMED — pagar berlaku, dengan daftar paralel yang ditetapkan di §3.**
F-1 (lapisan HTTP inti), F-2 (migrasi Nusantara), F-3 (migrasi Prayer +
Area), F-4 (pre-check + retry + throttle) adalah gerbang bagi semua tool
API baru (A-*) dan semua fallback (E-*). Yang BOLEH berjalan paralel
dengan F-1…F-4 — semuanya client-side, tanpa arsitektur — ditetapkan
di §3 (R-01…R-11 + item Gelombang 0 client-side + kebijakan QW-15/QW-16).
Yang secara eksplisit TIDAK BOLEH paralel: B-02 (butuh F-10/G-4), C-01
(butuh F-2), E-01/E-03/E-05 (butuh F-2 + F-6 → F-7), R-12…R-18
(Gelombang 2, butuh fondasi), dan segala sentuhan pada `core/network/`
atau Room v6 di luar F-5.

---

## 2. Putusan prasyarat P-03…P-07 (repair plan §0)

| # | Putusan | Dampak |
|---|---|---|
| P-01 | **SUDAH DIPUTUSKAN Fase 5 — B-07 DITUTUP.** Pemilih musim NUS-11 sudah ada di UI (`FootballScreen.kt:157-165`, `FootballViewModel.kt:36-37`). QW-18 batal; tidak ada pekerjaan implementasi. | Membebaskan kapasitas; R-08 (daftar musim dinamis, A5-B28) tetap sebagai perbaikan LOW. |
| P-02 | **SUDAH DIPUTUSKAN Fase 5 — B-09 DISETUJUI.** Field filter `status` ("S" = swasta) dan `bentuk` (jenjang) terbukti ada di respons nyata (fixture `NusantaraPhase2Test.kt`). | R-07/QW-19 jalan sebagai filter client-side (batch 7A paralel, §4). |
| P-03 | **DIPUTUSKAN DI SINI — gateway LIVE.** `GET /v1/health` → HTTP 200 `{"status":"ok","version":"1.0.0","mode":"live"}` (Fase 2, VERIFIED, 2026-12-01). Asumsi Fase 5 "belum terverifikasi ter-deploy" tidak berlaku lagi (koreksi arsitektur §0). | Membuka jalan R-19/F-10 (kamus v2 dapat diuji end-to-end) dan C-05 (uji route ber-auth tetap tugas Fase 13/17). |
| P-04 | **DIPUTUSKAN DI SINI — lihat G-2.** Migrasi penuh WorkManager sebagai keadaan akhir; reset sebagai penahan. | F-9 dulu, F-12 sesudah adendum C-15. |
| P-05 | **DITUNDA KE FASE 11 — lihat G-6.** Token → SecretBox dan SQLCipher tidak diputuskan di sini. | R-20/R-21 dilarang dijadwalkan di Fase 7. |
| P-06 | **DIPUTUSKAN DI SINI — lihat G-7.** Kontrak dorman dibekukan, bukan dihapus. | Pagar G-7 berlaku. |
| P-07 | **DIPUTUSKAN DI SINI — C04 diterima sebagai cadangan luring saja.** `statically`/lakuapik boleh dipakai sebagai cadangan luring CORE-15 (F-13/C-02/R-14) **dengan syarat**: jadwal bulan lalu hanya tampil dengan penanda eksplisit "data bulan lalu" dan tidak pernah disajikan sebagai jadwal bulan berjalan. Alasan: file bulanan tidak terjamin (Des 2026 sudah 404 — Fase 2/C-06 §5), tetapi sebagai cadangan berpenanda ia lebih baik daripada layar kosong. | Membuka C-02/R-14 di batch 7C (§6). |

---

## 3. Aturan urutan + yang BOLEH paralel dengan F-1…F-4

**Pagar G-8:** tidak ada tool API baru (A-*) dan tidak ada fallback (E-*)
sebelum F-1…F-4 selesai.

**BOLEH paralel** (client-side murni, tanpa menyentuh lapisan network /
Room baru / kontrak tool):

| Item | Pekerjaan | Prasyarat |
|---|---|---|
| R-01 + R-02 (= F-9) | Reset `RUNNING`→`QUEUED` saat startup + retry/hapus di UI + tampilkan semua tugas | F-0 |
| R-03 (= QW-21) | Deskripsi CORE-14 → "Free Dictionary API (data Wiktionary, CC BY-SA)" | — |
| R-04 | `ResultItemRow`: tint ikon `contrastSafeAccent` | — |
| R-05 | NUS-11: kosongkan `standings` saat musim berubah (atau penanda basi) | — |
| R-06 | NUS-07: umpan balik query < 3 karakter + pemetaan status eksplisit | P-02 |
| R-07 (= QW-19) | B-09: filter negeri/swasta + jenjang (client-side) | P-02 (diputuskan) |
| R-08 | NUS-11: daftar musim dinamis (tahun berjalan + 2 sebelumnya) — verifikasi dulu terhadap daftar hardcode existing (`FootballViewModel.kt:36-37`); bila sudah dinamis, item ini no-op | P-01 |
| R-09 | Hapus `CatalogMediaStubs` (3 fungsi + 3 pemanggilan di `ToolRegistry`) | — |
| R-10 | I/O file keluar dari komposisi (`ResultItemRow`, meta preview, `ConverterQueueComponents`, `JobCenterComponents`) → `produceState` + IO | — |
| R-11 | Pola `isStale` ke 9 ViewModel (Doas, Football, Pesantren, Quran, Reference, Regions, School, Sundanese, Tts) + label waktu muat terakhir | — |
| R-22 | `Throwable` → `INVALID_RESPONSE` menjadi `Exception` saja (3 parser) + pesan generik untuk kode `AiException` tak dikenal — **sesudah F-1** (agar tidak bertabrakan dengan error mapping terpadu C-03) | F-1 |
| R-23 | `WeatherRepository`: jenis error `EMPTY_INPUT` untuk adm4 kosong | — |
| B-04 (QW-03) | CORE-15: hitung mundur ke waktu sholat berikut (client-side murni) | — |
| B-08 (QW-07) | CORE-12: kota favorit + lokasi terakhir (kunci DataStore `api_favorite_cities` / `api_last_city` sesuai C-12) | — |
| C-03 (QW-05) | CORE-16: paging (50/halaman) + debounce | — |
| QW-15 (I-07) | Kebijakan tanpa dependency baru (ukur AAB tiap rilis) — checklist | — |
| QW-16 (H-02) | Kebijakan kunci API tidak pernah di APK (+ guard) — checklist | — |

**TIDAK BOLEH paralel** (menunggu fondasi): B-02 (butuh F-10), C-01
(butuh F-2 — dijadwalkan di 7A sesudah F-2), E-01/E-03/E-05 (butuh F-2 +
F-6), R-12…R-18 (Gelombang 2), semua sentuhan `core/network/` di luar
F-1…F-4, semua perubahan Room di luar F-5.

**Aturan file bersama selama paralel:** satu file = satu pemilik dalam satu
waktu. `AiCloudTools.kt` disentuh 7A (R-03) lalu 7B (B-02/F-10) secara
berurutan, tidak paralel. `ToolRegistry.kt` (🔒) hanya diubah lewat
koordinasi Agent 0; perubahan ID tool wajib lewat Agent 0. Rantai
fallback (C-06) didefinisikan sebagai data di repository yang memakainya —
`ProviderChain.kt` hanya berisi struktur data + eksekutor (milik 7A);
tidak ada file rantai global terpisah.

---

## 4. Batch 7A — Fondasi F-1…F-4 (+ F-5, F-8b, F-9) + quick wins Gelombang 0 client-side

**Pemilik:** Agent 7A. **Jalan duluan.** Prasyarat batch: gate ini (F-0).
Estimasi fondasi: F-1…F-4 ≈ 3,5–4 hari; F-5 ≈ 0,5–1 hari; F-8b ≈ 0,5 hari;
F-9 ≈ 0,5–1 hari (paralel dengan quick wins di bawah).

### 4.1 Fondasi

| Tahap | Pekerjaan | File yang disentuh (ownership) | Prasyarat |
|---|---|---|---|
| F-1 | Lapisan HTTP bersama — inti: `HarimuHttp` + factory + profil `TEXT`/`GATEWAY_TEXT`/`GATEWAY_BINARY` + `Json` bersama + `decode` + error mapping + logging ter-redaksi + UA (QW-22, QW-24) | BARU `core/network/HarimuHttp.kt`, `HarimuHttpClientFactory.kt` (atau di dalam `HarimuHttp.kt` bila < 300 baris), `NetworkPolicy.kt`, `ApiError.kt`, `UserAgent.kt`; UBAH `HariMuApp.kt` (`AppContainer`: daftarkan `HarimuHttp`) | F-0 |
| F-2 | Migrasi klien 1 — Nusantara: `NusantaraHttp` menjadi fasad tipis di atas `HarimuHttp`; 12 repository tidak berubah bentuk; uji regresi `NusantaraPhase2Test` + 12 layar | UBAH `core/nusantara/NusantaraHttp.kt` (🔒, pemilik Agent 10 + Agent 6) | F-1 |
| F-3 | Migrasi klien 2 — Prayer + Area: `get()` + `Json` bersama; interface tidak berubah; uji `PrayerTimesTest` + layar | UBAH `core/prayer/PrayerTimesApi.kt`, `core/area/AreaLookupApi.kt` | F-1 |
| F-4 | Pre-check konektivitas + retry terpadu + throttle per host; kriteria R-12: matikan jaringan → gagal < 2 dtk | `core/network/*` (F-1); tanpa file baru | F-2, F-3 |
| F-5 | Room v6: tabel `api_cache` + `provider_health`, `MIGRATION_5_6`, skema `6.json` | UBAH `core/data/AppDatabase.kt` 🔒, `Entities.kt` 🔒, `Daos.kt` 🔒 (pemilik desain Agent 6) | F-0 (dijadwalkan di 7A agar 7B tidak tertahan — hanya butuh F-0) |
| F-8b *(baru, amandemen G-3)* | Transport `CloudUploader` + `ModelManager` memakai factory bersama (profil `UPLOAD` / `MODEL_DOWNLOAD`); logika SigV4/OAuth/resumable dan `downloadUrls` TIDAK disentuh | UBAH `core/cloud/CloudUploader.kt`, `core/files/ModelManager.kt` | F-1 |
| F-9 | UploadQueue — penahan sementara: reset `RUNNING`→`QUEUED` saat startup + retry/hapus di UI (= R-01/R-02) | UBAH `core/cloud/UploadQueue.kt` (pemilik Agent 9), `feature/settings/CloudConnectionsCard.kt` | F-0 |

### 4.2 Quick wins Gelombang 0 client-side (paralel dengan fondasi, §3)

| Item | Pekerjaan | File yang disentuh |
|---|---|---|
| B-04 (QW-03, 4,65) | CORE-15: hitung mundur ke waktu sholat berikut | Layar + ViewModel CORE-15 (`core/prayer/*`, layar terkait) |
| B-08 (QW-07, 4,40) | CORE-12: kota favorit + lokasi terakhir | `core/data/SettingsRepository.kt` 🔒 (kunci C-12 baru), layar cuaca |
| C-03 (QW-05, 4,65) | CORE-16: paging 50/halaman + debounce (+ R-15) | `core/area/AreaLookupRepository.kt` + layar |
| C-01 (R-16, 4,65) | NUS-01: pakai feed `gempadirasakan.json` (1 method repository + section "Dirasakan") — **sesudah F-2** | `core/nusantara/GempaRepository.kt`, `BmkgGempaApi.kt`, `feature/nusantara/EarthquakeScreen.kt` |
| R-03…R-11, R-22, R-23 | Quick wins Gelombang 1 repair plan, per tabel §3 | Per item di §3 (R-09 menyentuh `ToolRegistry.kt` 🔒 via koordinasi Agent 0) |

### 4.3 Yang DILARANG disentuh di 7A

Tool API baru apa pun (A-*); fallback apa pun (E-*); B-02 (butuh F-10);
token instal / SecretBox; SQLCipher; kontrak dorman
(`requiresModel`/`heavyBackground`/`downloadUrls`); dependency baru;
modul Gradle baru; file `.github/workflows/*` (tidak dapat di-push);
`Docs/AgentSkills/`, `skills-lock.json` (di luar inisiatif).

### 4.4 Kriteria keluar 7A

F-1…F-4 + F-5 + F-8b selesai; regresi hijau tanpa perubahan ekspektasi
(`NusantaraPhase2Test`, `PrayerTimesTest`, `NusantaraTest`,
`ToolRegistryTest`); matikan jaringan → semua layar API gagal cepat
(< 2 dtk) dengan pesan NETWORK; R-01 tidak lagi dapat direproduksi
(RV-07); tidak ada tool API baru yang ter-merge.

---

## 5. Batch 7B — Fitur baru Gelombang 1 (risiko rendah) + fallback Gelombang 0 (E-01/E-03/E-05)

**Pemilik:** Agent 7B. **Mulai sesudah F-1…F-4 selesai (pagar G-8).**
Pekerjaan fallback (F-6/F-7) mulai sesudah F-2 + F-5 selesai.

### 5.1 Fondasi lanjutan (prasyarat fitur batch ini)

| Tahap | Pekerjaan | File yang disentuh | Prasyarat |
|---|---|---|---|
| F-6 | Cache di repository (mulai CORE-15, NUS-01, NUS-04/05/06); penanda "data per {waktu}"; uji luring (= R-13) | BARU `core/network/ApiCache.kt`; repository terkait | F-5 |
| F-7 | Fallback gelombang 0: rantai kurs (E-01), kamus (E-03), Qur'an (E-05); penanda sumber di UI | BARU `core/network/ProviderChain.kt` (struktur + eksekutor — bila belum dibuat di F-1); rantai sebagai data di repository masing-masing | F-2, F-6 |
| F-8 | `AiClient` memakai factory bersama (profil gateway); auth/token/retry tidak berubah; uji regresi gateway (mock) | UBAH `core/ai/AiClient.kt` 🔒 (pemilik Agent 10) | F-1 |
| F-10 | Kontrak kamus v2 (= R-19, B-02): gateway `dictionary.ts` + `AiDictionaryResult` + UI CORE-14 (sinonim + contoh + audio + penanda `truncated`) | UBAH `backend/ai-gateway/src/providers/dictionary.ts` + `src/index.ts` (🔒), `core/ai/AiClient.kt` (DTO), `feature/tools/AiCloudTools.kt` (`dictionaryTool()`) | F-0; P-03 (diputuskan); syarat G-4 (rilis bersamaan; Agent 17 konfirmasi) |

### 5.2 Fallback Gelombang 0

| ID | Pekerjaan | Provider | Prasyarat |
|---|---|---|---|
| E-01 (4,90) | Frankfurter langsung → CORE-13 Kurs | `api.frankfurter.dev` (VERIFIED) | F-7 |
| E-03 (4,90) | Free Dictionary langsung → CORE-14 Kamus | `api.dictionaryapi.dev` (VERIFIED) | F-7 |
| E-05 (4,45) | Quran-api langsung → NUS-10 Qur'an | jsDelivr `fawazahmed0/quran-api@1` (VERIFIED) | F-7 |

### 5.3 Fitur baru Gelombang 1 (risiko rendah)

Hanya A-01 yang masuk 10 besar Fase 4; A-03/A-06 adalah quick wins Tier 1
(4,35/4,30); A-04/A-05/A-14 adalah sisa fitur baru Gelombang 1 per Fase 4
§7.2. Semuanya memakai provider VERIFIED/VWL tanpa kunci.

| ID | Fitur (skor) | Provider | File utama (baru) |
|---|---|---|---|
| A-01 (4,45) | Ensiklopedia Wikipedia | Wikipedia/Wikimedia (VERIFIED; UA wajib + CC BY-SA) | Tool baru + adapter `core/` + layar; daftar di `ToolRegistry.kt` 🔒 |
| A-03 (4,35) | Kuis Trivia | Open Trivia DB (VERIFIED; 1 req/5 dtk; konten EN) | Tool baru + adapter + layar |
| A-06 (4,30) | Gempa Global (USGS) | USGS (VERIFIED; reuse pola NUS-01) | Tool baru + adapter + layar |
| A-04 (3,95) | Matahari Terbit & Terbenam | Sunrise-Sunset (VWL; atribusi wajib; koordinat dikirim) | Tool baru + adapter + layar |
| A-05 (3,80) | Info Produk Pangan | Open Food Facts v3 (VWL; tanpa pemindai v1) | Tool baru + adapter + layar |
| A-14 (3,90) | Inspirasi Harian (bundle) | Advice Slip, Zen Quotes, JokeAPI (safe-mode wajib), icanhazdadjoke (header JSON wajib), Cat Facts, Dog Facts — semua VERIFIED; **JANGAN** pakai Quotable / Official Joke (UNAVAILABLE) | Satu tool bundle (bukan 6 tool) + adapter + layar |

### 5.4 Lintas-fitur Gelombang 1

| ID | Pekerjaan | Catatan |
|---|---|---|
| G-02 (4,30) | Sorotan "Baru" di Beranda + pencarian | Badge kedaluwarsa (mis. 2 rilis) |
| G-03 (4,35) | Kesegaran data di UI (tanggal + sumber di setiap hasil API) | Berpasangan dengan F-6 (penanda cache) |
| G-07 (4,40) | Loading / empty / retry konsisten untuk tool API baru | Checklist + reuse `ToolScreen`; diterapkan ke semua tool 7B |
| G-08 (4,40) | Aksesibilitas hasil API (TalkBack, ukuran teks, kontras) | Audit per layar baru 7B |
| I-04 (4,00) | Debounce pencarian (semua tool pencarian API baru) | 300–500 ms; Nominatim: tombol cari, tanpa autocomplete |
| I-07 (4,20) | Tanpa dependency baru (ukur APK tiap rilis) | Kebijakan; gerbang ukur Fase 17 |
| H-02 (4,10) | Kunci API tidak pernah di APK (kebijakan + guard) | Kebijakan; tinjau Fase 11/16 |
| H-07 (3,55) | Atribusi + lisensi di UI dan `docs/LICENSES.md` | Komponen atribusi; `docs/LICENSES.md` milik Agent 14 |

### 5.5 Yang DILARANG disentuh di 7B

Fallback Gelombang 2 (E-02/E-04/E-06/E-10/E-11 — batch 7C); E-15/E-16;
semua yang tertahan K1–K5; token/SecretBox; SQLCipher; kontrak dorman;
dependency baru tanpa ADR + pengukuran APK; perubahan kontrak tool
(`ToolRegistry`/`ToolContract` — pendaftaran tool baru diizinkan,
perubahan kontrak tidak).

### 5.6 Kriteria keluar 7B

F-6/F-7/F-8/F-10 selesai; E-01/E-03/E-05 live dengan penanda sumber;
A-01/A-03/A-04/A-05/A-06/A-14 dirilis dengan loading/error/empty state +
test + dokumentasi limitasi; kamus v2 dirilis bersamaan gateway + APK
(atau ditahan menunggu jendela rilis Agent 17 — tidak dirilis setengah);
tidak ada fallback Gelombang 2 yang ter-merge.

---

## 6. Batch 7C — Fitur risiko sedang + perbaikan terlihat Gelombang 2 (hanya yang tidak tertahan K1–K5)

**Pemilik:** Agent 7C. **Mulai sesudah 7B** (khususnya F-7 untuk fallback
lapis kedua; item client-side dapat mulai sesudah prasyarat masing-masing).

### 6.1 Fondasi lanjutan + fallback gelombang 1

| Tahap/ID | Pekerjaan | Prasyarat |
|---|---|---|
| F-11 | Diagnostik API + pengaturan provider (F3-F-10): layar status + kunci DataStore C-12 | F-5, F-7 |
| F-12 | UploadQueue → WorkManager (migrasi penuh, R-24) — proyek tersendiri 3–5 hari, tidak memblokir item 7C lain | Adendum C-15 (syarat G-2); F-9 selesai |
| F-13 | Fallback gelombang 1: sekolah (E-10), kode pos (E-11), geocode (E-08), sholat C04 (E-13, cadangan luring) | F-7; prasyarat C-06 §5 |
| F-14 | Pembersihan: hapus `NusantaraHttp` sebagai implementasi ganda bila fasad sudah tidak diperlukan; satukan 13 parser (R-26); — R-09 sudah dikerjakan di 7A, jangan diulang | F-2, F-3 |
| E-02 (3,60) | Currency-api → CORE-13 (fallback ke-2; VWL — flakiness CDN, wajib retry + timeout) | F-7 |
| E-04 (3,70) | Wiktionary → CORE-14 (fallback ke-2; VWL — UA wajib; format respons berbeda) | F-7 |
| E-06 (3,75) | Quran Cloud → NUS-10 (fallback ke-2; VERIFIED) | F-7 |
| E-07 (3,25) | firebaseio bachors → NUS-10 (fallback ke-3, **darurat saja** — data tertua; hanya bila 3 di atas gagal) | F-7 |
| E-08 (3,80) | Nominatim → geocode gateway (VWL; 1 req/dtk; UA wajib; larang autocomplete) | F-7 |
| E-09 (3,15) | BigDataCloud → reverse-geocode (fallback ke-2 geocode; VWL — batas/lisensi UNVERIFIED, docs lama 404) — **bersyarat**: verifikasi dulu batas + lisensi; bila tidak dapat diverifikasi, kirim hanya Nominatim | F-7 |
| E-10 (3,70) | Sekolah devapi.id → NUS-07 (VERIFIED; paginasi tak terdokumentasi — cek dulu) | F-13 |
| E-11 (3,75) | Kode pos vanmason → CORE-16 (VERIFIED; host perseorangan, tanpa SLA) | F-13 |
| E-13 / C-02 (3,70) | CORE-15: fallback + cache C04 (statically/lakuapik, cadangan luring saja + penanda "data bulan lalu") — putusan P-07 §2 | P-07 (diputuskan); F-7; R-13/F-6 |

### 6.2 Perbaikan terlihat Gelombang 2

| ID | Pekerjaan (skor) | Prasyarat |
|---|---|---|
| B-03 (4,30) | NUS-10 Qur'an: terjemahan multi-bahasa + edisi (440+ terjemahan, Quran-api VERIFIED) | E-05 (7B); F-6 |
| B-05 (4,30) | NUS-04 Pahlawan & NUS-05 Gunung: pencarian client-side (data sudah diunduh penuh) | — |
| C-06 (3,95) | NUS-10: cache surah (349 KB diunduh ulang) — bagian dari rollout cache F-6 | F-6 |
| C-07-bertahap (3,75) | CORE-11/12/13/14 berfungsi tanpa gateway — **bertahap**: kurs + kamus (E-01/E-03, sudah di 7B); penuhnya tertahan E-15/E-16 (dilarang) | E-01, E-03 |
| R-14 | CORE-15: fallback C04 + cache (sama dengan E-13/C-02 di atas) | P-07; R-12; R-13 |
| R-18 | NUS-01: kejujuran kegagalan parsial (penanda saat feed daftar gagal; jangan isi daftar dengan `[latest]` diam-diam) | R-11 (7A) |
| G-04 (4,15) | Error state membedakan penyebab + tombol "coba provider lain" | F-7; C-03 |
| G-05 (4,10) | Onboarding gateway + mode tanpa-gateway | C-07-bertahap |
| G-06 (3,65) | Penanda bahasa + terjemahkan hasil (konten EN, via CORE-11) | — |

### 6.3 Fitur risiko sedang — Gelombang 3 yang ditarik maju (tanpa prasyarat K)

Fase 4 menaruh ketiganya di Gelombang 3 ("risiko sedang"), tetapi ketiganya
**tidak tertahan K1–K5** dan tidak butuh fondasi di luar F-1…F-4. Mereka
ditarik ke 7C dengan syarat: bila kapasitas terbatas, ketiganya adalah yang
**pertama ditunda** (urutan penundaan: A-09, A-07, A-08).

| ID | Fitur (skor) | Provider | Catatan |
|---|---|---|---|
| A-07 (3,55) | Hasil Pertandingan Liga (OpenLigaDB) | OpenLigaDB (VERIFIED; fokus Bundesliga; liga lain belum teruji) | — |
| A-08 (3,70) | Data Formula 1 (Jolpica) | Jolpica (VERIFIED; pengganti Ergast yang mati) | — |
| A-09 (3,65) | Radio Internet (Radio Browser) | Radio Browser (VWL; jalur mirror/DNS belum terkonfirmasi; stasiun bisa mati) | — |

### 6.4 Yang DILARANG disentuh di 7C

Gelombang 3 yang tertahan: **A-02** (K4 hak cipta lirik), **A-10**
(MusicBrainz non-komersial, K1), **B-01** (time-series v2 Frankfurter
belum diuji — uji dulu, jangan bangun), **B-06** (K1 + endpoint belum
diuji), **A-11** (K3), **A-12** versi peta (K5), **A-13** (K5 + K1),
**E-15/E-16**, seluruh **P2** (K2), **D-01** (K1); token/SecretBox;
SQLCipher; kontrak dorman; dependency baru tanpa ADR + pengukuran.

### 6.5 Kriteria keluar 7C

F-11/F-13/F-14 selesai; fallback lapis kedua live dengan penanda sumber;
F-12 bermigrasi dengan tes "proses mati saat RUNNING" hijau (Fase 13);
perbaikan Gelombang 2 dirilis; tidak ada item §6.4 yang ter-merge.

---

## 7. Daftar larangan global Fase 7 (berlaku untuk 7A, 7B, 7C)

| # | Larangan | Dasar |
|---|---|---|
| L-1 | Tool API baru sebelum F-1…F-4 selesai | G-8 |
| L-2 | Fallback E-15 (LibreTranslate langsung) | K3 — POST belum diuji |
| L-3 | Fallback E-16 (Open-Meteo langsung) + B-06 + A-13 + D-01 | K1 — keputusan komersial belum ada |
| L-4 | Semua P2 (47 baris katalog + REST Countries + balldontlie + NASA + Juhe) | K2 — kunci belum diputuskan |
| L-5 | A-11 (LanguageTool POST), C-05 sebagai implementasi (uji route ber-auth adalah pekerjaan Fase 13/17) | K3 |
| L-6 | A-02 + E-12 (lirik) | K4 — penilaian hak cipta (Fase 11) |
| L-7 | A-12 versi peta, A-13 | K5 — komponen peta belum diputuskan |
| L-8 | R-20 token → SecretBox, R-21 SQLCipher | P-05 — keputusan Fase 11 |
| L-9 | Membangun di atas `requiresModel` / `heavyBackground` / `downloadUrls` | G-7 / P-06 (dibekukan) |
| L-10 | B-07 / QW-18 (pemilih musim NUS-11) | P-01 — sudah ada, ditutup |
| L-11 | E-14 (EuroRates) | Fase 4 — ditolak/skip (skor 3,05) |
| L-12 | Dependency baru tanpa ADR + pengukuran dampak ukuran APK; modul Gradle baru; Retrofit/Ktor | ADR-06-09, F3-I-07 |
| L-13 | Perubahan kontrak tool (`ToolRegistry`/`ToolContract`/`ToolScreen`) di luar pendaftaran tool baru; rewrite layar Nusantara; hapus `forkEvery = 1` dari tes | Repair plan ("Yang TIDAK dilakukan") |
| L-14 | Mock sebagai fitur; provider belum terverifikasi; fitur di luar ownership | Direktif Phase 7 |
| L-15 | Perubahan `.github/workflows/*` (tidak dapat di-push — App tanpa izin Workflows) | Baseline §9.2 / roadmap §4 |

---

## 8. Perubahan ownership untuk Fase 7 (adendum matriks)

Rincian lengkap di `00-OWNERSHIP-MATRIX.md` §2.4 (ditambahkan bersama
dokumen ini). Ringkasnya:

| File / area baru | Pemilik |
|---|---|
| `core/network/*` (BARU: `HarimuHttp`, factory, `NetworkPolicy`, `ApiError`, `ProviderChain`, `ApiCache`, `ProviderHealth`, `UserAgent`) | Agent 7A (F-1…F-4, F-8b), Agent 7B (F-6/F-7), Agent 7C (F-11/F-13/F-14) — desain milik Agent 6; perubahan struktur butuh ADR baru |
| `core/cloud/UploadQueue.kt` | Agent 9 (F-9 penahan) → Agent 10 (F-12 migrasi) |
| `backend/ai-gateway/src/providers/dictionary.ts` | Agent 7B (F-10); `src/index.ts` tetap 🔒 (Agent 6/10) |
| Tool baru 7B (A-01/A-03/A-04/A-05/A-06/A-14) | Agent 7B — satu tool = satu file implementasi; pendaftaran via `ToolRegistry.kt` 🔒 (koordinasi Agent 0) |
| Tool baru 7C (A-07/A-08/A-09) | Agent 7C |
| `docs/DECISIONS.md` (pencatatan putusan gate ini) | Agent 14 (Phase 14) — putusan P-03…P-07 + G-1…G-8 dicatat di sana |

---

## 9. Keputusan akhir + urutan jalan

**GATE APPROVED — Fase 7 boleh dimulai. Batch 7A jalan duluan.**

Urutan:

1. **7A dulu** — fondasi F-1…F-4 (+ F-5, F-8b, F-9) dan quick wins
   paralel (§3). Tidak ada batch lain yang boleh memulai tool API baru
   sebelum kriteria keluar 7A §4.4 terpenuhi.
2. **7B sesudah F-1…F-4** — fallback Gelombang 0 + fitur baru Gelombang 1
   + F-6/F-7/F-8/F-10. F-10 (kamus v2) tunduk pada syarat G-4.
3. **7C sesudah 7B** — fallback lapis kedua + perbaikan Gelombang 2 +
   F-11/F-12/F-13/F-14 + tiga fitur Gelombang 3 yang ditarik maju (§6.3).

**Tidak dijadwalkan di Fase 7** (tetap ditahan): semua item §6.4 +
§7 (L-2…L-11); A-15 (Data Negara, 3,95), A-16 (Berita Antariksa, 3,65),
A-17 (Elevasi, 3,20) — ketiganya tidak masuk gelombang mana pun di
Fase 4 §7 dan butuh penetapan gelombang oleh Agent 0 sebelum
dijadwalkan (kandidat 7C bila kapasitas memungkinkan, A-15 didahulukan
berdasarkan skor); R-25 (resumable/multipart cloud, Gelombang 4);
proyek F-12 dicatat terpisah di 7C karena ukurannya (3–5 hari).

---

*Dokumen ini adalah hasil gate review Fase 0 (Agent 0) atas desain Fase 6.
Bila bukti baru muncul (uji POST lolos, keputusan komersial, kunci P2,
penilaian hak cipta), gate yang terkait dibuka kembali lewat adendum di
dokumen ini + pemberitahuan ke pemilik — bukan dengan mengubah putusan
lama diam-diam.*
