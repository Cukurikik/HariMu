# 03 — Prioritas Fitur (Fase 3 → Fase 4, Agent 3)

> **Status:** Usulan prioritas selesai, 2026-12-01. **Bukan keputusan akhir** — Fase 4
> (Agent 4) menilai ulang dengan sistem skor berbobot (nilai pengguna 25%, feasibility
> 20%, reliabilitas 15%, kualitas API 15%, dampak UX 10%, maintainability 10%,
> privasi/keamanan 5%).
> **Sumber bukti:** `03-FEATURE-OPPORTUNITIES.md` (katalog kanonik, 89 proposal),
> `02-API-VERIFICATION.md` §10–§12, `00-BASELINE.md`.
> **Lingkup:** analisis + dokumentasi saja. Tidak ada file aplikasi yang diubah.

## 1. Kerangka prioritas (warisan rekomendasi Fase 2 §12)

| Gelombang | Isi | Syarat |
|---|---|---|
| **Gelombang 0 — Fallback murah** | E-01, E-03, E-05, E-08 (+ E-02, E-04, E-10, E-11) | Tanpa fitur baru; provider VERIFIED/VWL; tanpa kunci |
| **Gelombang 1 — Fitur baru risiko rendah** | A-01, A-02 (+ E-12), A-03, A-04, A-05 | Provider VERIFIED/VWL; tanpa kunci; tanpa komponen baru yang berat |
| **Gelombang 2 — Perbaikan yang terlihat** | C-01, C-03, C-04, B-02, B-04, B-05, B-08, C-07 (dengan fallbacknya) | Perilaku existing membaik; tanpa arsitektur baru |
| **Gelombang 3 — Risiko sedang** | A-06, A-07, A-08, A-09, A-10, A-11*, A-12, A-13*, B-03, B-06*, C-02, C-06 | * = ada prasyarat uji/keputusan (lihat §4) |
| **Gelombang 4 — Fondasi arsitektur** | F-01, F-02, F-03, F-04, F-06, F-07, F-09, F-10 + G-03, G-04, G-05, G-09 | Dijalankan paralel/lebih awal bila Fase 6 memutuskan — fondasi ini mempercepat semua gelombang di atas bila didahulukan, tetapi menunda nilai pengguna yang terlihat |
| **Ditunda — butuh kunci** | Seluruh §10.2 katalog (P2 + REST Countries + balldontlie + NASA + Juhe) | Akun/kunci didaftarkan pemilik; integrasi hanya via gateway/SecretBox |
| **Jangan sentuh** | §10.1 katalog (Ergast, Inshorts, MetaWeather, Quotable, Official Joke, Songsterr, translasi azharimm, Universities List, Indonesia Dictionary) + SpaceX sampai pulih | — |

**Catatan urutan:** Fase 2 mengusulkan fallback dulu, fitur baru kedua, risiko sedang
ketiga. Fase 3 mempertahankan urutan itu, dengan satu penyesuaian: **perbaikan yang
terlihat (Gelombang 2) ditarik lebih awal** karena C-01/C-03/C-04/B-02 hampir tanpa
biaya dan langsung dirasakan pengguna existing — sementara Gelombang 4 (arsitektur)
sengaja ditempatkan sebagai pekerjaan paralel, bukan gerbang, agar nilai pengguna
tidak tertahan menunggu fondasi selesai.

## 2. Sepuluh proposal teratas (usulan Fase 3 untuk Fase 4)

| # | Proposal | Kategori | Alasan singkat |
|---|---|---|---|
| 1 | **F3-E-01 — Frankfurter langsung → CORE-13** | Fallback | Termurah di inisiatif: VERIFIED, gratis termasuk komersial, tanpa kunci; kurs berfungsi tanpa gateway. |
| 2 | **F3-E-03 — Free Dictionary langsung → CORE-14** | Fallback | Sama murahnya: VERIFIED, "gratis selamanya"; kamus berfungsi tanpa gateway. |
| 3 | **F3-C-01 — NUS-01: pakai feed `gempadirasakan.json`** | Repair | Data sudah VERIFIED hidup tetapi tidak pernah dipanggil — perbaikan "gratis" dengan nilai nyata (gempa dirasakan). |
| 4 | **F3-A-01 — Ensiklopedia Wikipedia** | New | Provider paling stabil (Wikimedia), VERIFIED, tanpa kunci; mengisi celah pengetahuan umum terbesar; konten id tersedia. |
| 5 | **F3-E-05 — Quran-api → NUS-10 (fallback + 440 terjemahan)** | Fallback | Ketahanan tool harian terpenting + 440+ terjemahan sekaligus (juga F3-B-03); file statis via CDN stabil. |
| 6 | **F3-E-08 — Nominatim → geocode gateway** | Fallback | Nama kota berfungsi tanpa gateway; prasyarat perbaikan aktivasi C-07; batas 1 req/detik sudah dipetakan. |
| 7 | **F3-A-02 — Lirik Lagu (+ fallback Lyrics.ovh)** | New | Mengisi AUDIO yang kosong; dua provider VERIFIED; risiko azharimm sudah dimitigasi fallback. |
| 8 | **F3-A-03 — Kuis Trivia** | New | Terkecil di kategori A; VERIFIED, CC BY-SA 4.0, tanpa kunci; memberi alasan kembali ke aplikasi. |
| 9 | **F3-C-07 — 4 tool berfungsi tanpa gateway** | Repair | Perbaikan aktivasi terbesar: dari "4 tool mati" menjadi "4 tool berfungsi"; memakai fallback E-01/E-03/E-15/E-16. |
| 10 | **F3-F-01 — Lapisan HTTP bersama** | Arsitektur | Fondasi semua tool API berikut; tanpa ini, retry/cache/rate-limit/atribusi harus ditulis 4× dan akan divergen lagi. |

**Yang nyaris masuk 10 besar:** F3-A-06 Gempa Global USGS (VERIFIED, pelengkap NUS-01
yang alami); F3-B-02 Kamus: sinonim/contoh/audio (data sudah diterima, hanya belum
dirender — quick win murni); F3-A-05 Open Food Facts v3 (nilai praktis tinggi, tetapi
tanpa pemindai barcode nilainya terpotong); F3-C-02 Sholat fallback + cache luring
(nilai tinggi, tetapi C04 bulan berjalan 404 membatasi manfaat).

## 3. Prioritas per kategori (ringkas)

### A. New Features — urutan usulan

1. A-01 Wikipedia · 2. A-02 Lirik · 3. A-03 Trivia · 4. A-05 Open Food Facts ·
   5. A-04 Matahari · 6. A-06 Gempa Global · 7. A-07 Liga · 8. A-08 F1 ·
   9. A-14 Inspirasi Harian · 10. A-09 Radio · 11. A-10 Metadata Musik ·
   12. A-15 Data Negara · 13. A-17 Elevasi · 14. A-12 Penerbangan ·
   15. A-16 Berita Antariksa · 16. A-11 Tata Bahasa* · 17. A-13 Radar*
   (* = prasyarat uji/keputusan, §4.)

### B. Improvements — urutan usulan

1. B-02 Kamus (render field yang ada) · 2. B-04 Hitung mundur sholat ·
   3. B-05 Pencarian daftar statis · 4. B-08 Kota favorit · 5. B-01 Tren kurs* ·
   6. B-07 Pilih musim · 7. B-09 Filter sekolah* · 8. B-03 Terjemahan Qur'an ·
   9. B-06 Prakiraan cuaca* (* = prasyarat uji/keputusan.)

### C. Repair — urutan usulan

1. C-01 Feed dirasakan · 2. C-04 Deskripsi kamus · 3. C-03 Payload kode pos ·
   4. C-07 Tool tanpa gateway · 5. C-06 Cache surah · 6. C-02 Fallback sholat ·
   7. C-05 Uji route gateway (pekerjaan Fase 13/17, bukan fitur).

### E. Fallback — urutan usulan

1. E-01 Frankfurter · 2. E-03 Free Dictionary · 3. E-05 Quran-api ·
   4. E-08 Nominatim · 5. E-10 Sekolah devapi.id · 6. E-11 Kode pos vanmason ·
   7. E-02 Currency-api · 8. E-04 Wiktionary · 9. E-06 Quran Cloud ·
   10. E-12 Lyrics.ovh · 11. E-09 BigDataCloud · 12. E-07 firebaseio ·
   13. E-13 statically (luring) · 14. E-15 LibreTranslate langsung* ·
   15. E-16 Open-Meteo langsung* · 16. E-14 EuroRates (opsional).
   (* = prasyarat uji/keputusan.)

### F/G/H/I — urutan usulan

- **Segera (paralel Gelombang 0–1):** F-07 UA + atribusi, F-06 throttle,
  G-02 sorotan "Baru", G-03 kesegaran data, H-07 atribusi/lisensi, I-04 debounce.
- **Berikutnya:** F-03 retry, F-09 validasi respons + error mapping, G-04 error state,
  G-05 onboarding gateway, H-03 consent pihak ketiga, I-02 paging CORE-16.
- **Fondasi besar (Fase 6):** F-01 lapisan HTTP, F-02 cache, F-04 registry + health,
  F-05 offline-cache, F-08 pagination, F-10 diagnostik + G-09, H-01 token ke SecretBox,
  H-02 pagar kunci P2 (kebijakan, segera ditulis meski tanpa kode).

## 4. Prasyarat keputusan / uji sebelum implementasi tertentu

| Prasyarat | Menahan proposal | Pemilik |
|---|---|---|
| Keputusan monetisasi (ya/tidak) | D-01, E-16, B-06, A-13 (sebagian), A-10 (MusicBrainz non-komersial) | Fase 4 / 11 |
| Uji POST `/translate` LibreTranslate | E-15 | Fase 13 |
| Uji POST `/v2/check` LanguageTool + dukungan `id` | A-11 | Fase 13 |
| Uji route gateway ber-auth (alur install sungguhan) | C-05; kepercayaan pada 26 tool cloud | Fase 13 / 17 |
| Penilaian hak cipta lirik | A-02 (+ E-12) | Fase 11 |
| Keputusan komponen peta | A-13, A-12 (versi peta) | Fase 4 / 6 / 12 |
| Pendaftaran kunci P2 / akun gratis | Seluruh §10.2 katalog | Pemilik |
| Cek field respons (musim sudah dipilih? filter sekolah?) | B-07, B-09 | Fase 5 |
| Cek cakupan liga OpenLigaDB di luar Jerman | A-07 (di luar Bundesliga) | Fase 6 |
| Cek filter/negara Radio Browser (stasiun Indonesia) | A-09 | Fase 6 |

## 5. Yang ditolak / ditunda (ringkasan — rincian di katalog §10)

- **Jangan sentuh (provider mati/tidak dapat dipakai):** translasi azharimm, Ergast,
  Inshorts, MetaWeather, Quotable, Official Joke, Songsterr, Universities List
  (http-only), Indonesia Dictionary (tak teridentifikasi); SpaceX tunda sampai pulih.
- **Tunda sampai ada kunci (bukan rencana implementasi):** REST Countries, balldontlie,
  NASA, Juhe AQI (jangan pakai Juhe), dan seluruh P2 (47 baris: cuaca, geocoding,
  kurs, kamus, berita, musik, makanan, olahraga, lingkungan, teks, foto, video,
  dokumen, kalender).
- **Tolak/ditunda karena nilai/bukti:** Datamuse (tenggat kunci 2027-02-01),
  NWS (AS saja), City Bikes (cakupan Indonesia belum dicek), FishWatch (niche),
  arXiv (niche peneliti — ditunda, bukan ditolak keras), EuroRates sebagai fallback
  utama (EUR saja), grup tool baru (tidak dibenarkan), fitur berita keyless
  (tidak ada provider hidup).

## 6. Asumsi dan blocker Fase 3 (untuk Fase 4)

**Asumsi:** (1) Status API berlaku 2026-12-01 — provider komunitas dapat mati
sewaktu-waktu. (2) Satu request/endpoint di Fase 2 membuktikan hidup + format, bukan
ketahanan beban/429/stabilitas lintas hari. (3) POST tidak diuji live. (4) Lisensi/
rate-limit sebagian besar UNVERIFIED — Fase 11 menilai sebelum rilis. (5) Angka
existing (182 tool, 4 klien HTTP, tanpa cache/retry/offline) dari baseline kode
2026-12-01. (6) B-07/B-09 batal aman bila field API tidak tersedia.

**Blocker:** (1) Keputusan komersial Open-Meteo. (2) Keputusan kunci P2. (3) Uji POST
+ uji route gateway ber-auth. (4) Penilaian hak cipta lirik. (5) Keputusan komponen peta.

## 7. Rekomendasi titik mulai Fase 4

1. **Skor 10 besar §2 dulu** dengan sistem berbobot direktif (nilai 25%, feasibility
   20%, reliabilitas 15%, kualitas API 15%, UX 10%, maintainability 10%, privasi 5%).
   Bila skor mengubah urutan, itu hasil yang sah — dokumen ini adalah usulan, bukan
   keputusan.
2. **Putuskan 5 prasyarat §4 yang bersifat keputusan** (monetisasi, kunci P2, peta,
   lirik, komponen peta) sebelum memprioritaskan proposal yang tertahan olehnya —
   jangan beri skor tinggi pada proposal yang prasyaratnya belum diputuskan.
3. **Pisahkan quick wins** (E-01, E-03, C-01, C-04, B-02, B-04, B-05, A-03) dari
   proyek besar (F-01, F-02, F-04, A-13) — keduanya penting, tetapi dijadwalkan
   berbeda.
4. **Tetapkan "definition of done" per gelombang** mengikuti Aturan 4 direktif
   (tanpa mock, tanpa hasil palsu, tanpa klaim tanpa bukti) — khususnya untuk
   proposal yang bergantung pada POST yang belum teruji (A-11, E-15) dan route
   gateway (C-05).
5. **Serahkan ke Fase 5** daftar cek implementasi B-07/B-09 (apakah musim/filter
   sudah ada) dan audit pola error/loading tool API existing sebelum implementasi
   Gelombang 2–3.
