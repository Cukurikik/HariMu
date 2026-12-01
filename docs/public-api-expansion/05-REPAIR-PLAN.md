# 05 — Repair Plan (Fase 5, Agent 5)

> **Tanggal:** 2026-12-01. **Auditor:** Agent 5.
> **Dasar:** `05-BUGS-AND-DEFECTS.md` (29 temuan) + `05-TECHNICAL-DEBT.md`
> (11 utang). Rencana ini memprioritaskan perbaikan, **bukan** menulis ulang fitur.
> **Estimasi biaya** dalam hari-kerja insinyur (kasar, 1 insinyur yang sudah
> mengenal kode; termasuk tes regresi, bukan termasuk review/CI). Tandai sebagai
> estimasi — bukan komitmen.
> **Prinsip:** perbaikan bertarget pada akar masalah; tanpa refactor di luar akar;
> setiap perbaikan membawa tes regresi; tanpa perubahan perilaku yang tidak
> didokumentasi.

---

## 0. Putusan yang harus dibuat dulu (prasyarat, bukan pekerjaan kode)

| # | Putusan | Pemilik | Memblokir |
|---|---|---|---|
| P-01 | **B-07 DITUTUP** — pemilih musim NUS-11 sudah ada (§3.1 audit). Jangan alokasikan implementasi F3-B-07/QW-18. | Agent 0 / Agent 4 | — (membebaskan kapasitas) |
| P-02 | **B-09 DISETUJUI** — field filter sekolah terbukti ada (§3.2 audit). Jalan sebagai quick win. | Agent 0 / Agent 4 | QW-19 |
| P-03 | **Deploy gateway: live atau belum?** Menentukan apakah A5-B05 berdampak pada pengguna sekarang dan apakah perbaikan gateway dapat diuji end-to-end. | Agent 0 / Agent 2 / Agent 17 | R-07 (perbaikan kamus), R-11 (verifikasi) |
| P-04 | **Nasib UploadQueue:** migrasi WorkManager penuh vs perbaikan minimal (reset RUNNING saat startup). | Agent 0 / Agent 6 | R-01 (bentuk akhir), R-02 |
| P-05 | **Kebijakan kredensial:** token instal ke SecretBox? SQLCipher untuk Room ya/tidak? | Agent 11 | R-05 |
| P-06 | **Kontrak dorman:** `requiresModel`/`heavyBackground` dipertahankan (dengan model nyata) atau dihapus? | Agent 0 / Agent 6 | R-09 |
| P-07 | **Fallback CORE-15:** C04 (statically) sebagai cadangan luring — diterima meski file bulanan kadang terlambat terbit? | Agent 0 | R-03 |

---

## Gelombang 1 — Quick wins (≤ 1 hari per item; total ~5–6 hari)

Perbaikan kecil, risiko rendah, tanpa perubahan arsitektur. Kerjakan bersama
Tier 1 quick wins Fase 4.

| # | Perbaikan | Temuan | Perkiraan | Prasyarat |
|---|---|---|---|---|
| R-01 | **Reset `RUNNING` → `QUEUED` saat startup** (`UploadQueue` init/`snapshot()` pertama) + tes regresi "proses mati saat RUNNING". | A5-B01 (HIGH) | 0,5 hari | — (bila P-04 memilih migrasi penuh, R-01 tetap dikerjakan dulu sebagai penahan sementara) |
| R-02 | **Tampilkan retry + hapus untuk tugas RUNNING basi** di `CloudConnectionsCard` + tampilkan semua tugas (ganti `take(5)` dengan daftar penuh/tautan "Lihat semua"). | A5-B01, A5-B24 | 0,5 hari | R-01 |
| R-03 | **CORE-14: perbaiki deskripsi** → "Free Dictionary API (data Wiktionary, CC BY-SA)". | A5-B25 (LOW), QW-21 | 0,25 hari | — |
| R-04 | **`ResultItemRow`: pakai `contrastSafeAccent`** untuk tint ikon. | A5-B11 | 0,25 hari | — |
| R-05 | **NUS-11: kosongkan `standings` saat musim berubah** (atau tambah penanda basi). | A5-B08 | 0,5 hari | — |
| R-06 | **NUS-07: umpan balik query < 3 karakter** ("Minimal 3 karakter") + pemetaan status eksplisit saat mengerjakan filter B-09. | A5-B18, A5-B19 | 0,5 hari | P-02 |
| R-07 | **B-09: filter negeri/swasta + jenjang (client-side)** atas halaman yang sudah dimuat. | QW-19 | 1 hari | P-02 |
| R-08 | **NUS-11: daftar musim dinamis** (tahun berjalan + 2 sebelumnya). | A5-B28 | 0,25 hari | P-01 (penutup B-07) |
| R-09 | **Hapus `CatalogMediaStubs`** (3 fungsi + 3 pemanggilan di `ToolRegistry`). | A5-B26 | 0,25 hari | — |
| R-10 | **I/O file keluar dari komposisi** (`ResultItemRow`, meta preview, `ConverterQueueComponents`, `JobCenterComponents`) → `produceState` + IO (pola `TextResultPreview`). | A5-B10 | 1 hari | — |
| R-11 | **Pola `isStale` ke 9 ViewModel** (Doas, Football, Pesantren, Quran, Reference, Regions, School, Sundanese, Tts) + label waktu muat terakhir. | A5-B09 | 1 hari | — |

**Kriteria selesai Gelombang 1:** A5-B01 tidak lagi dapat direproduksi
(RV-07); 29 temuan berkurang 11 (B01 sebagian, B08, B09, B10, B11, B18, B19,
B24, B25, B26, B28); tes regresi untuk R-01/R-05/R-10 hijau.

---

## Gelombang 2 — Keandalan jaringan (1–3 hari per item; total ~8–10 hari)

Memerlukan desain Fase 6 (Agent 6) — jangan mulai sebelum kontrak lapisan HTTP
bersama disetujui.

| # | Perbaikan | Temuan | Perkiraan | Prasyarat |
|---|---|---|---|---|
| R-12 | **Lapisan HTTP bersama**: satu klien/factory (timeout per operasi, retry maks 2× backoff untuk `IOException`/5xx, pre-check `ConnectivityManager`, error mapping seragam). Ganti 6 klien secara bertahap (Nusantara → Prayer → Area → AiClient → CloudUploader → ModelManager). | A5-B02, A5-B07, A5-B17, D01, D11 | 3 hari | Desain Fase 6 |
| R-13 | **Cache respons API** (mulai: CORE-15 jadwal hari ini, NUS-01 gempa, data statis NUS-04/05/06) + TTL + tampilan "data terakhir \<waktu\>". | A5-B02, A5-B03, D04 | 2 hari | Desain Fase 6; Migration Room bila pakai tabel baru |
| R-14 | **CORE-15: fallback C04 + cache** (tampilkan jadwal bulan lalu dengan penanda bila file bulan berjalan 404). | A5-B03 | 2 hari | P-07; R-12; R-13 |
| R-15 | **CORE-16: batasi hasil (50/halaman) + syarat kata kunci minimal** (reuse pola paging NUS-07). | A5-B06 | 1 hari | R-12 |
| R-16 | **NUS-01: tambah feed `gempadirasakan.json`** (1 method repository + section "Dirasakan"). | A5-B12, F3-C-01 | 1 hari | R-12 |
| R-17 | **CORE-15: ingat kota terakhir** (DataStore) + muat otomatis. | A5-B13 | 0,5 hari | R-13 |
| R-18 | **NUS-01: kejujuran kegagalan parsial** (penanda saat feed daftar gagal; jangan isi daftar dengan `[latest]` diam-diam). | A5-B14 | 0,5 hari | R-11 |

**Kriteria selesai Gelombang 2:** matikan jaringan → semua layar API gagal
cepat (< 2 dtk) dengan pesan NETWORK; nyalakan kembali → retry berhasil;
buka ulang layar CORE-15/NUS-01 → data terakhir tampil luring dengan penanda
waktu; CORE-16 "jakarta" < 100 KB.

---

## Gelombang 3 — Data kamus + keamanan (2–5 hari; perlu keputusan pemilik)

| # | Perbaikan | Temuan | Perkiraan | Prasyarat |
|---|---|---|---|---|
| R-19 | **CORE-14 end-to-end**: tambah `synonyms/antonyms/examples/audioUrl` ke kontrak gateway (`DictionaryResult`) → `AiDictionaryResult` → UI + putar audio (Media3). Termasuk penanda "menampilkan 3 dari N definisi". | A5-B05, A5-B22 | 2 hari | P-03 (deploy gateway dapat diuji); desain Fase 6 |
| R-20 | **Token instal → SecretBox** (ganti `SettingsRepository` plaintext; migrasi token lama sekali jalan). | A5-B04, D05 | 1 hari | P-05 |
| R-21 | **Evaluasi SQLCipher untuk Room** (ukur ukuran APK + performa; bila ya: Migration + tes; bila tidak: dokumentasikan alasan di `docs/DECISIONS.md`). | A5-B04, D05 | 2–3 hari (termasuk pengukuran) | P-05 |
| R-22 | **Perbaiki `Throwable` → `INVALID_RESPONSE`** menjadi `Exception` saja (3 parser) + fallback pesan generik untuk kode `AiException` tak dikenal. | A5-B20, A5-B21 | 0,5 hari | — |
| R-23 | **`WeatherRepository`: jenis error `EMPTY_INPUT`** untuk adm4 kosong. | A5-B27 | 0,25 hari | — |

**Kriteria selesai Gelombang 3:** kamus menampilkan sinonim + contoh + audio
untuk kata yang memilikinya (uji live); token tidak lagi ditemukan di
`harimu_settings` plaintext; keputusan SQLCipher tercatat.

---

## Gelombang 4 — Struktural (3–5+ hari; penjadwalan Fase 6/10/11)

| # | Perbaikan | Temuan | Perkiraan | Prasyarat |
|---|---|---|---|---|
| R-24 | **Migrasi UploadQueue → WorkManager** (migrasi status `queue.json`, penjadwalan ulang sistem, tes proses-mati). | A5-B01 (final), D03 | 3–5 hari | P-04; desain Fase 6 |
| R-25 | **CloudUploader: resumable Drive + multipart S3/R2** (bila ukuran hasil membenarkan). | A5-B29 | 3 hari | Desain Fase 6/10 |
| R-26 | **Satukan 13 parser `*Json`** (satu `Json` + `decode` bersama; parser per layanan tetap). | D02 | 1 hari | R-12 |
| R-27 | **Pengaturan + diagnostik jaringan** (timeout, cache on/off, layar diagnostik API). | A5-B15, D10 | 2 hari | Desain Fase 6/12 |
| R-28 | **Putuskan kontrak dorman** (`requiresModel`/`heavyBackground`/`downloadUrls`) — isi model nyata atau hapus. | A5-B16, D06 | 1 hari (+ isi model bila dipilih) | P-06 |

---

## Yang TIDAK dilakukan (penolakan eksplisit)

| Yang ditolak | Alasan |
|---|---|
| Menulis ulang `ToolRegistry`/`ToolContract`/`ToolScreen` | Tidak ada bukti kerusakan; registry justru terlindungi guard + tes. |
| Menulis ulang seluruh layar Nusantara (14 layar) | Pola state/error/loading konsisten dan teruji; yang dibutuhkan hanya penanda basi + cache + retry (Gelombang 1–2). |
| Membangun ulang pemilih musim NUS-11 | Sudah ada (P-01). |
| Menambah modul baru / framework API sendiri | Dilarang direktif Aturan 5 tanpa justifikasi terukur; lapisan bersama (R-12) adalah refactor di dalam `core/`, bukan modul baru. |
| Menghapus `forkEvery = 1` dari tes | Akar (DB tidak ditutup) belum diperbaiki; menghapusnya mengembalikan wedge (D08). |
| Mengubah `distinctBy` registry menjadi gagal keras | Guard `duplicateIds()` + tes sudah cukup; gagal keras akan memecahkan build saat tabrakan sementara. |
| Memaksakan filter B-09 bila field tidak ada | Field terbukti ada (P-02) — penolakan ini tidak terpicu, dicatat sebagai pagar. |
| Menambah tool API baru sebelum R-12 | Tool baru di atas 6 klien terpisah akan menambah utang yang sama. |

---

## Urutan yang disarankan (bila kapasitas terbatas)

1. **R-01 + R-02** (bug tanpa pemulihan) — hari pertama.
2. **R-03…R-11** (quick wins) — minggu pertama.
3. **R-12** (lapisan HTTP) — fondasi; tanpa ini Gelombang 2 tidak dapat jalan
   dengan benar.
4. **R-13/R-14/R-15/R-16** — keandalan yang dirasakan pengguna setiap hari.
5. **R-19/R-20** — kamus + token (perlu P-03/P-05).
6. **R-24** — WorkManager (setelah P-04).

## Ketergantungan antar fase

- **Fase 6 (Agent 6)** harus menghasilkan kontrak lapisan HTTP + cache +
  fallback + keamanan **sebelum** Gelombang 2 dimulai.
- **Fase 8 (Agent 8)** adalah pelaksana alami Gelombang 1–2 (perbaikan fitur
  existing); **Fase 9 (Agent 9)** pelaksana R-01/R-10/R-22 (bug regresi).
- **Fase 10 (Agent 10)** memvalidasi R-12/R-15/R-25 dari sisi keandalan jaringan.
- **Fase 11 (Agent 11)** memvalidasi R-20/R-21 dan menutup P-05.
- **Fase 13 (Agent 13)** menutup kesenjangan tes: `AiClient` langsung,
  skenario proses-mati UploadQueue, perilaku `isStale` di 9 ViewModel,
  selisih vitest 42 vs 44 (D07-8).
- **Fase 14 (Agent 14)** memperbaiki drift D07-1…D07-10 dan memperbarui
  `docs/DESIGN-SYSTEM.md` §3.3/§9 dengan status kode per 2026-12-01.
- **Fase 17 (Agent 17)** memverifikasi deploy gateway (P-03) dan mengukur ulang
  AAB (D09).
