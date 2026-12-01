# 05 — Technical Debt Register (Fase 5, Agent 5)

> **Tanggal:** 2026-12-01. **Auditor:** Agent 5.
> **Cakupan:** utang arsitektural, duplikasi, keamanan, dokumentasi, dan pengujian
> yang ditemukan saat audit implementasi. Bug pengguna langsung ada di
> `05-BUGS-AND-DEFECTS.md` (A5-B01…B29); dokumen ini mencatat utang yang
> membayar bunganya dari waktu ke waktu — bukan kerusakan yang terlihat hari ini.
> Setiap item: lokasi, bukti, biaya bunga (apa yang mahal bila dibiarkan), dan
> arah pelunasan.

---

## D01 — Enam klien OkHttp tanpa lapisan bersama (utang arsitektural, bunga TINGGI)

- **Lokasi:** `core/nusantara/NusantaraHttp.kt`, `core/prayer/PrayerTimesApi.kt`,
  `core/area/AreaLookupApi.kt`, `core/ai/AiClient.kt`, `core/files/ModelManager.kt`,
  `core/cloud/CloudUploader.kt`.
- **Bukti:** timeout 15/20/25 vs 15/15/20 vs 15/15/20 vs 20/180/180+300 vs
  (connect 20 saja) vs (connect 30 saja); retry hanya di 1 dari 6; cache di 0
  dari 6; `ConnectivityManager` di 0 dari 6. Tiga implementasi `get()` hampir
  identik.
- **Bunga:** setiap perbaikan perilaku jaringan harus diulang 4–6×; perilaku
  antar tool tidak konsisten; tool API baru di Fase 7 akan menyalin pola yang
  salah bila lapisan bersama belum ada.
- **Pelunasan:** lapisan HTTP bersama di Fase 6 (kontrak: timeout per operasi,
  retry, pre-check konektivitas, cache, error mapping). Lihat `05-REPAIR-PLAN.md`
  Gelombang 2. **Jangan** tambah klien ke-7 sebelum ini lunas.

## D02 — 13 objek parser `*Json` + 3 implementasi `get()` yang hampir identik (duplikasi)

- **Lokasi:** `object BmkgCuacaJson`, `BmkgGempaJson`, `DoaJson`, `FootballJson`,
  `PesantrenJson`, `QuranJson`, `ReferenceJson`, `SchoolJson`, `SundaneseJson`,
  `TtsJson`, `WilayahJson` (11 di `core/nusantara/`), `AreaLookupJson`,
  `PrayerTimesJson` — masing-masing dengan instance `Json { ignoreUnknownKeys;
  isLenient }` sendiri dan pembungkus decode sendiri.
- **Bukti:** `NusantaraHttp` sudah menyediakan `nusantaraJson` bersama +
  `decodeNusantara()` (`NusantaraHttp.kt:88-99`), tetapi `PrayerTimesJson` dan
  `AreaLookupJson` mendefinisikan `Json` sendiri; ketiga `get()` menduplikasi
  pola `newCall().execute().use { … isSuccessful … }`.
- **Bunga:** rendah hari ini (parser terisolasi dan teruji), tetapi perubahan
  kebijakan parsing (mis. `explicitNulls`, batas ukuran body) harus disentuh
  di 13 tempat.
- **Pelunasan:** saat membangun lapisan bersama (D01), satukan `Json` + `decode`
  + `get()` ke satu tempat; parser per-layanan tetap terpisah (itu pemisahan
  yang sehat — yang diduplikasi hanya boilerplate-nya).

## D03 — UploadQueue bukan WorkManager (utang arsitektural)

- **Lokasi:** `core/cloud/UploadQueue.kt:60-70` (komentar kode sendiri mengakui
  batasnya), pemanggil manual di `HistoryScreen.kt:573`,
  `CloudConnectionsCard.kt:721`, `ToolResultExportHandlers.kt:376`.
- **Bunga:** unggah hanya berjalan saat aplikasi hidup dan tombol ditekan;
  tanpa unggah paralel; tanpa resumable; tanpa penjadwalan ulang oleh sistem
  saat jaringan kembali; bug A5-B01 adalah gejala dari desain ini.
- **Pelunasan:** migrasi ke WorkManager (keputusan Fase 6; perlu migrasi status
  antrean `queue.json` → WorkManager/Room + tes "proses mati saat RUNNING").
  Alternatif murah: reset `RUNNING`→`QUEUED` saat startup (lihat A5-B01) bila
  migrasi penuh ditunda.

## D04 — Tanpa lapisan cache respons API di klien (utang arsitektural)

- **Lokasi:** semua klien di D01; satu-satunya cache adalah KV sisi server
  gateway (geocode 30 hari, kurs 12 jam, kamus 7 hari).
- **Bunga:** setiap buka layar = panggilan baru; tidak ada konten luring; boros
  kuota — terutama untuk data yang jarang berubah (pahlawan, gunung, doa,
  jadwal sholat harian, klasemen).
- **Pelunasan:** cache per layanan dengan TTL (Room atau `OkHttpClient.cache()`),
  dimulai dari CORE-15 + NUS-01 + data statis (NUS-04/05/06). Perlu Migration
  Room bila memakai tabel baru (ingat: upgrade wajib Migration eksplisit).

## D05 — Penyimpanan sensitif plaintext (utang keamanan)

- **Lokasi:** token instal AI di DataStore biasa
  (`SettingsRepository.kt:49-50`); `harimu.db` tanpa SQLCipher
  (`AppDatabase.kt:58-68`).
- **Bunga:** token (TTL 30 hari) + riwayat/favorit dapat dibaca di perangkat
  root; penyalahgunaan kuota gateway.
- **Pelunasan:** token → `SecretBox` (infrastruktur sudah ada); evaluasi
  SQLCipher (Agent 11). Lihat A5-B04.

## D06 — Kontrak dorman: `requiresModel`, `heavyBackground`, `downloadUrls` kosong (utang desain)

- **Lokasi:** `core/toolapi/ToolModels.kt:242-244`;
  `core/files/ModelManager.kt:48` (`downloadUrls = emptyMap()`).
- **Bunga:** jalur eksekusi yang tidak pernah diuji; klaim "ML on-device" tidak
  didukung artefak; risiko regresi bila Fase 7 membangun di atasnya.
- **Pelunasan:** putuskan di Fase 6 — isi `downloadUrls` dengan model nyata
  (dan uji unduhannya) ATAU hapus kontrak + klaim dari katalog. Jangan biarkan
  kontrak dorman melewati Fase 7.

## D07 — Drift dokumentasi vs kode (utang dokumentasi)

| # | Dokumen | Klaim usang/salah | Kenyataan di kode |
|---|---|---|---|
| D07-1 | `docs/DESIGN-SYSTEM.md` §3.3 | `GroupGridCard` + `ResultItemRow` masih warna mentah | `GroupGridCard` sudah memakai `contrastSafeAccent` (`HomeScreen.kt:590`); hanya `ResultItemRow` yang masih mentah |
| D07-2 | `docs/DESIGN-SYSTEM.md` §9 | Target fix: `TextResultPreview` readText sinkron, `SettingsScreen` scan sinkron, AudioStudio px/dp, `collectAsState` | Keempatnya sudah diperbaiki di kode; §9 perlu diperbarui dengan target baru (A5-B10) |
| D07-3 | `docs/DECISIONS.md` §6/§7, `docs/LICENSES.md` | Media3 `1.11.1` | Katalog: `1.6.1` |
| D07-4 | `docs/DECISIONS.md` §15 | Tesseract `4.8.0` | Katalog: `4.9.0` |
| D07-5 | `docs/DECISIONS.md` §27, `docs/LICENSES.md` | paging-compose `3.3.2` | Katalog: `3.3.6` |
| D07-6 | `docs/DECISIONS.md` §5 | "163 tool unik" | 182 ID unik (dikoreksi §26–28, tetapi §5 belum diperbarui) |
| D07-7 | `02-KATALOG-FITUR.md` | "±156 implementasi unik" | Tidak dapat direproduksi dari 182 ID + 10 AliasTool + 1 aliasOfId |
| D07-8 | `docs/DECISIONS.md` §26 | Gateway vitest 42/42 | File test kini 44 `test()` (selisih 2 belum dijelaskan) |
| D07-9 | `01-ARSITEKTUR.md` §7 | Gateway 7 endpoint | `index.ts` punya 17 route |
| D07-10 | `docs/DECISIONS.md` §29 | Cleartext dev "dipisah ke `app/src/debug/`" | Main `network_security_config.xml` masih mengizinkan cleartext `localhost`/`10.0.2.2`/`127.0.0.1` |

- **Bunga:** keputusan fase berikut (termasuk Fase 5 awal) hampir didasarkan pada
  daftar cacat yang sudah kedaluwarsa; angka versi yang salah merambat ke
  keputusan dependensi.
- **Pelunasan:** Agent 14 (Fase 14) memperbaiki D07-1…D07-10; sementara itu,
  dokumen inisiatif ini (`05-*`) adalah rujukan yang benar untuk status kode
  per 2026-12-01.

## D08 — Suite tes lambat + DB tes tidak pernah ditutup (utang pengujian)

- **Lokasi:** `app/build.gradle.kts` (`testOptions.unitTests.all { it.forkEvery = 1 }`);
  `app/src/test/` (44 file).
- **Bukti:** isolasi JVM per kelas (perbaikan CI-fix iter 17) membuat suite penuh
  ~13 menit di CI; DB Room `harimu.db` tidak pernah ditutup oleh tes (diketahui
  sejak iter 17).
- **Bunga:** umpan balik lambat; risiko flakiness tersembunyi bila isolasi
  dihapus tanpa memperbaiki akar (state bersama antar kelas).
- **Pelunasan:** jangan hapus `forkEvery = 1` tanpa memperbaiki penutupan DB +
  isolasi state; pertimbangkan `TestRule` penutup DB (Agent 13/17).

## D09 — Tanpa Baseline Profile / macrobenchmark; ukuran APK tidak terukur ulang (utang performa)

- **Lokasi:** tidak ada `baselineprofile/` di repo; AAB terakhir tercatat 78,00 MiB
  (unsigned, 2026-11-25, `docs/DECISIONS.md` §25 — belum diverifikasi ulang).
- **Bunga:** klaim performa (mis. dampak A5-B10) tidak dapat diukur; setiap
  dependensi baru (FFmpeg ~30 MB AAR) memperbesar unduhan tanpa angka pembanding.
- **Pelunasan:** Baseline Profile + macrobenchmark untuk layar hasil/job (Agent 13/17);
  ukur ulang AAB setiap rilis.

## D10 — Tanpa permukaan diagnostik/konfigurasi jaringan (utang operasional)

- **Lokasi:** `SettingsRepository.kt` (15 kunci; tanpa timeout/retry/cache/
  provider/diagnostik); tidak ada layar diagnostik API.
- **Bunga:** kegagalan API hanya dapat didiagnosis dari log; pengguna tidak dapat
  membantu diri sendiri (mis. mengganti endpoint, mematikan cache).
- **Pelunasan:** pengaturan + layar diagnostik API (Fase 6/12, bila disetujui
  Agent 0). Lihat A5-B15.

## D11 — Timeout gateway seragam 300 dtk untuk semua operasi (utang konfigurasi)

- **Lokasi:** `core/ai/AiClient.kt:150-156` — satu `OkHttpClient` untuk TTS,
  gambar, chat, kamus, kurs, cuaca, dan video (call timeout 300 dtk, read 180 dtk).
- **Bunga:** operasi teks cepat (kamus, kurs) dapat menggantung sampai 5 menit
  sebelum gagal; sulit membedakan "video sedang dibuat" dari "kamus macet".
- **Pelunasan:** timeout per operasi (mis. teks 30 dtk, biner 180 dtk, video
  mengikuti polling job) saat membangun lapisan bersama (D01).

---

## Utang yang SUDAH lunas (dicatat agar tidak dibayar dua kali)

| Utang lama | Bukti pelunasan |
|---|---|
| Wedge komposisi antar-kelas (CI-fix iter 17) | `forkEvery = 1` + perbaikan `UniversalConverterTest` (iter 17, terverifikasi hijau 369/369) |
| 10.378 pelanggaran ktlint | Mass format iter 18 → 0 pelanggaran |
| 14 error lint + `AndroidJUnitRunner` hilang | Iter 19 (opt-in Media3 + runner dep) |
| ZipSlip / EXIF strip / PdfVault merge (instrumented) | Iter 20–21 (zip4j, phantom Orientation, hold-open-until-save) — 22/22 hijau |
| `TextResultPreview` readText sinkron | `LaunchedEffect` + IO + batas 64 KB |
| `SettingsScreen` scan sinkron | `withContext(Dispatchers.IO)` |
| AudioStudio px/dp | `AudioTimelineMath` |
| `collectAsState()` | 0 kemunculan; semua `collectAsStateWithLifecycle()` |
| `GroupGridCard` warna mentah | `contrastSafeAccent` |
| `HariMuTopBar` judul statis | Judul dinamis di semua call site |
