# 04 — Prioritas Fitur: Skoring Berbobot (Fase 4, Agent 4)

> **Status:** Skoring selesai, 2026-12-01.
> **Sumber bukti:** `03-FEATURE-OPPORTUNITIES.md` (katalog kanonik 89 proposal),
> `02-API-VERIFICATION-RESULTS.json` (122 baris, verifikasi 2026-12-01),
> `00-BASELINE.md` (kode repo, commit `4d6995f`),
> `03-FEATURE-PRIORITY.md` (usulan Fase 3 — diuji ulang di sini, bukan diterima mentah-mentah).
> **Lingkup:** analisis + dokumentasi saja. Tidak ada file aplikasi yang diubah.
> **Reproduksibilitas:** semua total dihitung oleh `_work/04-scoring.py`
> (skor per kriteria + bobot di dalam berkas itu; hasil JSON di `_work/04-scoring.json`).
> **Bahasa:** Indonesia (mengikuti repo).

## 1. Metodologi

### 1.1 Kriteria dan bobot (sesuai direktif Fase 4)

| Kriteria | Bobot | Yang dinilai |
|---|---:|---|
| UV — User value | 25% | Nilai nyata bagi pengguna HariMu (mayoritas Indonesia), bukan nilai karena "API-nya ada" |
| TF — Technical feasibility | 20% | Ukuran pekerjaan Fase 3 (kecil/sedang/besar) + ketergantungan pada komponen/arsitektur baru |
| REL — Reliability | 15% | Status verifikasi Fase 2 + kestabilan provider + batas rate/kuota yang terbukti |
| AQ — API quality | 15% | Kualitas endpoint yang teruji (format respons, kelengkapan pengujian, kejelasan batas/lisensi) |
| UX — UX impact | 10% | Seberapa terlihat/terasa perbaikan itu oleh pengguna |
| MNT — Maintainability | 10% | Biaya pemeliharaan jangka panjang (jalur fallback tambahan, subsistem baru, migrasi) |
| PS — Privacy and security suitability | 5% | Kecocokan privasi/keamanan (data pengguna ke pihak ketiga, kredensial, kepatuhan lisensi) |

**Total = 0,25·UV + 0,20·TF + 0,15·REL + 0,15·AQ + 0,10·UX + 0,10·MNT + 0,05·PS.**
Skala tiap kriteria 1–5 (5 = terbaik). Total maksimum 5,00.

### 1.2 Aturan skoring (agar skor bukan tebakan)

1. **Bukti Fase 2, bukan klaim katalog.** Status VERIFIED → REL/AQ 4–5;
   VERIFIED_WITH_LIMITATIONS → REL/AQ 3–4 (turun bila batasannya material, mis. endpoint
   inti belum diuji); DOCUMENTATION_ONLY → REL/AQ 1–2; AUTH_REQUIRED → REL/AQ 1–2;
   UNAVAILABLE/REJECTED → REL/AQ 1.
2. **Endpoint yang belum diuji live menurunkan REL dan AQ — bukan TF.**
   Contoh: A-11/E-15 (POST belum diuji) mendapat REL 2 / AQ 2; B-01 (time-series v2
   belum diuji) mendapat REL 3 / AQ 3. Skor rendah di sini adalah sinyal "bukti belum
   cukup", bukan vonis bahwa API-nya buruk.
3. **Tanpa API = tanpa risiko API.** Proposal client-side murni (B-04, B-05, B-08, C-03,
   C-04, G-07, G-08) mendapat REL 5 / AQ 5 secara definisi — tidak ada provider yang
   bisa mati. Ini sengaja menguntungkan perbaikan murah yang andal, sejalan dengan
   prinsip direktif ("utamakan fitur yang andal").
4. **Privasi dinilai dari aliran data.** Pencarian publik tanpa data pribadi → PS 5.
   Teks/lokasi/judul lagu pengguna dikirim ke pihak ketiga → PS 3–4 (butuh consent,
   F3-H-03). Perbaikan keamanan (H-01/H-02) → PS 5.
5. **Duplikat antar-kategori tidak dihitung ganda.** 8 proposal adalah lensa yang sama
   atas satu pekerjaan (I-02=C-03, I-01=F-02, I-05=F-06, H-04=F-07, G-09=F-10,
   D-03→E-02, E-12→A-02, E-13→C-02, H-08→A-02, I-06→A-13). Masing-masing tetap
   diskoring (transparansi katalog 89), tetapi **pekerjaan yang dijadwalkan adalah
   79 item berbeda** — lihat §5.
6. **Skor bukan satu-satunya penentu.** Proposal yang tertahan prasyarat keputusan
   pemilik (§6) tidak boleh dijadwalkan sebagai implementasi betapa pun tinggi
   skornya — contoh: E-16 (4,10) tetap DITAHAN sampai keputusan komersial ada.
   Sebaliknya, pekerjaan verifikasi wajib (C-05, 3,85) dan perbaikan keamanan
   (H-01, 3,45) diprioritaskan di luar urutan skor — lihat §7.

### 1.3 Batas interpretasi

- Skor memakai **satu titik waktu** (verifikasi 2026-12-01). Provider komunitas dapat
  mati sewaktu-waktu; satu request Fase 2 membuktikan hidup + format, bukan ketahanan
  beban atau stabilitas lintas hari.
- Skor 4,00+ = layak gelombang awal; 3,50–3,99 = layak, jadwalkan sesudah quick wins;
  3,00–3,49 = layak bersyarat / nilai menengah; <3,00 = jangan jadwalkan sebelum
  prasyaratnya diputuskan (atau tolak).
- Selisih 0,05–0,10 antar proposal **bukan** perbedaan yang bermakna — gunakan
  kelompok (§4), bukan urutan desimal, untuk penjadwalan.

## 2. Sepuluh besar (hasil skoring)

| # | Skor | ID | Proposal | Kategori |
|---:|---:|---|---|---|
| 1 | **4,90** | F3-E-01 | Frankfurter (langsung) → CORE-13 Kurs | Fallback |
| 2 | **4,90** | F3-E-03 | Free Dictionary (langsung) → CORE-14 Kamus | Fallback |
| 3 | **4,65** | F3-B-04 | CORE-15 Sholat: hitung mundur | Improvement |
| 4 | **4,65** | F3-C-01 | NUS-01 Gempa: pakai feed `gempadirasakan.json` | Repair |
| 5 | **4,65** | F3-C-03 | CORE-16 Kode Pos: paging + debounce (503 KB) | Repair |
| 6 | **4,65** | F3-I-02 | Paging CORE-16 *(duplikat C-03 — pekerjaan yang sama)* | Performance |
| 7 | **4,45** | F3-A-01 | Ensiklopedia Wikipedia | New |
| 8 | **4,45** | F3-E-05 | Quran-api (langsung) → NUS-10 Qur'an | Fallback |
| 9 | **4,40** | F3-B-02 | CORE-14 Kamus: sinonim, contoh, audio pelafalan | Improvement |
| 10 | **4,40** | F3-B-08 | CORE-12 Cuaca: kota favorit + lokasi terakhir | Improvement |

**Sepuluh besar pekerjaan berbeda** (I-02 dilipat ke C-03): E-01, E-03, B-04, C-01,
C-03, A-01, E-05, B-02, B-08, **G-07** (4,40, peringkat 11 — loading/empty/retry
konsisten). Tiga dari sepuluh besar adalah fallback murah (E-01/E-03/E-05), empat
adalah perbaikan client-side tanpa API (B-04/C-01/C-03/B-02/B-08 — tanpa risiko
provider), dan satu fitur baru (A-01 Wikipedia).

### Perbandingan dengan usulan Fase 3 (diuji, bukan diterima mentah-mentah)

Usulan 10 besar Fase 3: E-01, E-03, C-01, A-01, E-05, E-08, A-02, A-03, C-07, F-01.
Skoring Fase 4 **mengubah** urutan itu pada 4 titik — semuanya beralasan:

| Perubahan | Alasan berbasis bukti |
|---|---|
| **B-04, C-03, B-02, B-08, G-07 naik ke 10 besar** (Fase 3 menaruhnya di Gelombang 2) | Aturan §1.2(3): tanpa API = REL/AQ 5. Perbaikan ini nyaris tanpa biaya dan tanpa risiko provider — skor 4,40–4,65 adalah konsekuensi metodologi, bukan kebetulan. Fase 3 meremehkannya karena menilai "nilai" saja. |
| **E-08 turun** dari #6 Fase 3 ke peringkat 39 (3,80) | Nominatim VWL: 1 req/detik + larang autocomplete + PS 3 (lokasi ke pihak ketiga). Tetap penting sebagai prasyarat C-07, tetapi skornya jujur: bukan fallback semurah E-01/E-03. |
| **A-02 turun** dari #7 Fase 3 ke peringkat 29 (3,95) | Risiko azharimm (4 deployment saudara mati) + hak cipta lirik belum dinilai + Lyrics.ovh batas/lisensi UNVERIFIED menekan REL/AQ ke 3. Tetap fitur baru terbaik kedua, tetapi bukan 10 besar. |
| **C-07 turun** dari #9 Fase 3 ke peringkat 43 (3,75) | C-07 adalah 4 perubahan perilaku sekaligus yang bergantung pada E-15 (POST belum diuji) dan E-16 (keputusan komersial). Nilainya tinggi (UV 5, UX 5) tetapi REL/AQ 3. Implementasi bertahap: E-01/E-03 dulu, E-15/E-16 sesudah prasyarat lolos. |
| **F-01 turun** dari #10 Fase 3 ke peringkat 57 (3,60) | Ukuran besar (TF 2) + UV tidak langsung. F-01 tetap fondasi terpenting — tetapi skor total tidak menangkap nilai fondasi; ia dijadwalkan sebagai proyek paralel (§7), bukan sebagai "fitur 10 besar". |

**Kesimpulan uji gelombang Fase 3:** Gelombang 0 (fallback murah) **terkonfirmasi** —
E-01/E-03/E-05 di puncak, E-02/E-04/E-10/E-11 di 3,60–3,75. Gelombang 1
**terkonfirmasi dengan koreksi**: A-01/A-03/A-04/A-05 valid; **A-06 (4,30) dipromosikan
ke Gelombang 1** (USGS VERIFIED, reuse pola NUS-01 — risikonya rendah, bukan sedang);
**B-03 (4,30) dipromosikan ke Gelombang 2** (440+ terjemahan, provider VERIFIED).
Gelombang 2 **terkonfirmasi dan dipercepat**: C-01/C-03/B-02/B-04/B-05/B-08 semuanya
≥4,30. Gelombang 3 **dipersempit**: A-09/A-10/A-12 tetap sedang; A-11/A-13 DITAHAN.
Gelombang 4 **terkonfirmasi sebagai paralel**, dengan F-03 (3,95) dan F-09 (3,80)
didahulukan di dalam fondasi.

## 3. Tabel skor lengkap — 89 proposal (terurut)

| # | ID | Proposal | UV 25% | TF 20% | REL 15% | AQ 15% | UX 10% | MNT 10% | PS 5% | **Total** | Catatan skor |
|---:|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---|
| 1 | F3-E-01 | Frankfurter (langsung) -> CORE-13 Kurs | 5 | 5 | 5 | 5 | 4 | 5 | 5 | **4.90** | VERIFIED; gratis termasuk komersial; tanpa kunci |
| 2 | F3-E-03 | Free Dictionary (langsung) -> CORE-14 Kamus | 5 | 5 | 5 | 5 | 4 | 5 | 5 | **4.90** | VERIFIED; 'gratis selamanya'; tanpa kunci |
| 3 | F3-B-04 | CORE-15 Sholat: hitung mundur | 4 | 5 | 5 | 5 | 4 | 5 | 5 | **4.65** | Client-side murni; tanpa panggilan baru |
| 4 | F3-C-01 | NUS-01 Gempa: pakai feed gempadirasakan.json | 4 | 5 | 5 | 5 | 4 | 5 | 5 | **4.65** | VERIFIED; feed sama/host sama; 0 pemakaian di kode saat ini |
| 5 | F3-C-03 | CORE-16 Kode Pos: paging + debounce (503 KB) | 4 | 5 | 5 | 5 | 4 | 5 | 5 | **4.65** | Perubahan klien saja; provider VERIFIED |
| 6 | F3-I-02 | Paging CORE-16 (503 KB -> halaman kecil) | 4 | 5 | 5 | 5 | 4 | 5 | 5 | **4.65** | Kecil; duplikat C-03 dari sisi kinerja -> dilipat ke C-03 |
| 7 | F3-A-01 | Ensiklopedia Wikipedia | 5 | 4 | 5 | 4 | 4 | 4 | 5 | **4.45** | VERIFIED; Wikimedia stabil; UA wajib + CC BY-SA -> AQ 4 |
| 8 | F3-E-05 | Quran-api (langsung) -> NUS-10 Qur'an | 5 | 4 | 5 | 4 | 4 | 4 | 5 | **4.45** | VERIFIED; file statis via jsDelivr; 440+ terjemahan (juga B-03) |
| 9 | F3-B-02 | CORE-14 Kamus: sinonim, contoh, audio pelafalan | 3 | 5 | 5 | 5 | 4 | 5 | 5 | **4.40** | Data sudah diterima gateway, hanya belum dirender |
| 10 | F3-B-08 | CORE-12 Cuaca: kota favorit + lokasi terakhir | 3 | 5 | 5 | 5 | 4 | 5 | 5 | **4.40** | DataStore saja; tanpa panggilan baru; tanpa izin lokasi |
| 11 | F3-G-07 | Loading/empty/retry konsisten (checklist + reuse) | 3 | 5 | 5 | 5 | 4 | 5 | 5 | **4.40** | Kecil; checklist pola + reuse ToolScreen; tanpa komponen baru |
| 12 | F3-G-08 | Aksesibilitas hasil API (TalkBack dsb.) | 3 | 5 | 5 | 5 | 4 | 5 | 5 | **4.40** | Kecil; audit per layar baru |
| 13 | F3-A-03 | Kuis Trivia | 4 | 5 | 4 | 4 | 4 | 5 | 5 | **4.35** | VERIFIED; 1 req/5 dtk; konten EN |
| 14 | F3-G-03 | Kesegaran data di UI (tanggal + sumber) | 4 | 4 | 5 | 5 | 4 | 4 | 5 | **4.35** | Kecil-sedang; prasyarat kejujuran cache F-02 |
| 15 | F3-A-06 | Gempa Global (USGS) | 3 | 5 | 5 | 5 | 3 | 5 | 5 | **4.30** | VERIFIED; lembaga pemerintah AS; reuse pola NUS-01 |
| 16 | F3-B-03 | NUS-10 Qur'an: terjemahan multi-bahasa + edisi | 5 | 4 | 4 | 4 | 4 | 4 | 5 | **4.30** | Quran-api VERIFIED (440+ terjemahan, file statis); Quran Cloud VERIFIED |
| 17 | F3-B-05 | NUS-04/05: pencarian client-side | 3 | 5 | 5 | 5 | 3 | 5 | 5 | **4.30** | Data sudah diunduh penuh; tanpa panggilan baru |
| 18 | F3-G-02 | Sorotan 'Baru' di Beranda + pencarian | 3 | 5 | 5 | 5 | 4 | 4 | 5 | **4.30** | Kecil; badge butuh kedaluwarsa (mis. 2 rilis) |
| 19 | F3-I-07 | Tanpa dependency baru (ukur APK tiap rilis) | 3 | 5 | 5 | 5 | 2 | 5 | 5 | **4.20** | Kebijakan + gerbang ukur Fase 17 |
| 20 | F3-G-04 | Error state membedakan penyebab + 'coba provider lain' | 4 | 4 | 4 | 4 | 5 | 4 | 5 | **4.15** | Sedang; butuh F-09 + F-04 |
| 21 | F3-E-16 | Open-Meteo langsung -> CORE-12 | 4 | 5 | 4 | 4 | 4 | 3 | 4 | **4.10** | VWL; HANYA bila non-komersial + guard; keputusan komersial -> DITAHAN |
| 22 | F3-G-01 | Penempatan tool baru (tanpa grup baru) | 3 | 4 | 5 | 5 | 4 | 4 | 5 | **4.10** | Keputusan IA Fase 12; tanpa kode mandiri |
| 23 | F3-G-05 | Onboarding gateway + mode tanpa-gateway | 4 | 4 | 4 | 4 | 5 | 4 | 4 | **4.10** | Sedang; pasangan C-07; fallback dulu, gateway sbg peningkatan |
| 24 | F3-H-02 | Kunci API tidak pernah di APK (kebijakan + guard) | 3 | 5 | 5 | 5 | 1 | 5 | 5 | **4.10** | Kecil; kebijakan + tinjau Fase 11/16; mencegah kebocoran massal |
| 25 | F3-B-06 | CORE-12 Cuaca: prakiraan per jam + harian | 5 | 4 | 3 | 3 | 5 | 4 | 4 | **4.05** | hourly/daily BELUM diuji; terikat keputusan komersial Open-Meteo -> DITAHAN |
| 26 | F3-B-07 | NUS-11 Klasemen: pilih musim | 3 | 5 | 4 | 4 | 3 | 5 | 5 | **4.00** | Parameter didukung provider; cek Fase 5 apakah sudah ada di UI |
| 27 | F3-B-09 | NUS-07 Sekolah: filter negeri/swasta + jenjang | 3 | 5 | 4 | 4 | 3 | 5 | 5 | **4.00** | Batal aman bila field filter tidak ada di respons (cek Fase 5) |
| 28 | F3-I-04 | Debounce pencarian (semua tool pencarian API) | 3 | 5 | 4 | 4 | 3 | 5 | 5 | **4.00** | Kecil; 300-500 ms; Nominatim larang autocomplete |
| 29 | F3-A-02 | Lirik Lagu (+fallback Lyrics.ovh) | 5 | 4 | 3 | 3 | 4 | 4 | 4 | **3.95** | VERIFIED berantai; risiko azharimm (4 deployment saudara mati); hak cipta -> Fase 11 |
| 30 | F3-A-04 | Matahari Terbit & Terbenam | 3 | 5 | 4 | 4 | 3 | 5 | 4 | **3.95** | VWL; atribusi wajib; koordinat dikirim -> PS 4 |
| 31 | F3-A-15 | Data Negara (World Bank) | 2 | 5 | 5 | 5 | 2 | 5 | 5 | **3.95** | VERIFIED; institusi stabil; referensi, bukan alat harian |
| 32 | F3-C-06 | NUS-10 Qur'an: cache surah (349 KB diunduh ulang) | 4 | 3 | 5 | 5 | 3 | 3 | 5 | **3.95** | Data statis; bagian dari F-02; dicatat sbg perbaikan perilaku |
| 33 | F3-F-03 | Retry + backoff terpadu | 4 | 4 | 4 | 4 | 3 | 4 | 5 | **3.95** | Sedang; pola AiClient terbukti; terbaik di dalam F-01 |
| 34 | F3-A-14 | Inspirasi Harian (bundle 6 provider) | 2 | 5 | 5 | 4 | 3 | 5 | 5 | **3.90** | 6 provider VERIFIED independen; JokeAPI safe-mode; icanhazdadjoke butuh header JSON |
| 35 | F3-F-05 | Offline-cache data statis | 4 | 3 | 4 | 5 | 4 | 3 | 5 | **3.90** | Sedang; bagian dari F-02 (prioritas data statis) |
| 36 | F3-C-05 | Uji route gateway ber-auth (26 tool cloud) | 5 | 4 | 3 | 3 | 2 | 5 | 4 | **3.85** | Pekerjaan pengujian, bukan fitur; health saja VERIFIED; DITAHAN uji |
| 37 | F3-H-06 | Tanpa pengecualian cleartext (Universities List tetap ditolak) | 2 | 5 | 5 | 5 | 1 | 5 | 5 | **3.85** | Keputusan dipertahankan; tanpa pekerjaan |
| 38 | F3-A-05 | Info Produk Pangan (Open Food Facts v3) | 4 | 4 | 4 | 3 | 3 | 4 | 5 | **3.80** | VWL; v2 deprecated; akurasi data tak dijamin; tanpa pemindai v1 |
| 39 | F3-E-08 | Nominatim (langsung) -> geocode gateway | 4 | 4 | 4 | 3 | 4 | 4 | 3 | **3.80** | VWL; 1 req/dtk; UA wajib; larang autocomplete; prasyarat C-07 |
| 40 | F3-F-09 | Validasi respons + error mapping terpadu | 3 | 4 | 4 | 4 | 4 | 4 | 5 | **3.80** | Sedang; menangkap 200 berisi payload error (REST Countries) |
| 41 | F3-H-03 | Consent + pengungkapan pengiriman data ke pihak ketiga | 3 | 3 | 5 | 5 | 3 | 4 | 5 | **3.80** | Sedang; perluas pola consent ke tool REST langsung; prasyarat E-15/E-16/A-11 |
| 42 | F3-B-01 | CORE-13 Kurs: riwayat + time-series (Frankfurter v2) | 4 | 4 | 3 | 3 | 4 | 4 | 5 | **3.75** | v1 VERIFIED; endpoint time-series v2 BELUM diuji -> syarat uji dulu |
| 43 | F3-C-07 | CORE-11/12/13/14: berfungsi tanpa gateway | 5 | 3 | 3 | 3 | 5 | 3 | 4 | **3.75** | Bergantung E-01/E-03/E-15/E-16; POST + komersial belum diputuskan |
| 44 | F3-E-06 | Quran Cloud (langsung) -> NUS-10 (fallback ke-2) | 3 | 5 | 4 | 3 | 3 | 4 | 5 | **3.75** | VERIFIED; lisensi tidak terekstrak -> Fase 11 |
| 45 | F3-E-11 | Kode Pos vanmason -> CORE-16 | 3 | 5 | 3 | 4 | 3 | 4 | 5 | **3.75** | VERIFIED; host perseorangan (web.id), tanpa SLA |
| 46 | F3-A-08 | Data Formula 1 (Jolpica) | 3 | 4 | 4 | 4 | 3 | 4 | 5 | **3.70** | VERIFIED; pengganti komunitas Ergast (mati) |
| 47 | F3-C-02 | CORE-15 Sholat: fallback + cache (C04) | 5 | 3 | 3 | 3 | 4 | 3 | 5 | **3.70** | MyQuran VERIFIED; lakuapik VWL tapi file Des 2026 404 |
| 48 | F3-E-04 | Wiktionary (langsung) -> CORE-14 (fallback ke-2) | 3 | 4 | 4 | 4 | 3 | 4 | 5 | **3.70** | VWL; UA wajib; format respons berbeda |
| 49 | F3-E-10 | Sekolah devapi.id -> NUS-07 | 3 | 4 | 4 | 4 | 3 | 4 | 5 | **3.70** | VERIFIED; paginasi tak terdokumentasi -> cek dulu |
| 50 | F3-E-12 | Lyrics.ovh -> Lirik azharimm | 3 | 5 | 4 | 3 | 3 | 4 | 4 | **3.70** | VERIFIED; butuh artis+judul persis; batas/lisensi UNVERIFIED; dilipat ke A-02 |
| 51 | F3-F-08 | Pagination terpadu | 3 | 4 | 4 | 4 | 3 | 4 | 5 | **3.70** | Sedang; pola NUS-03/NUS-07 sudah ada |
| 52 | F3-A-09 | Radio Internet (Radio Browser) | 4 | 4 | 3 | 3 | 4 | 3 | 5 | **3.65** | VWL; jalur mirror/DNS belum terkonfirmasi; stasiun bisa mati |
| 53 | F3-A-16 | Berita Antariksa (Spaceflight News) | 2 | 5 | 4 | 4 | 2 | 5 | 5 | **3.65** | VERIFIED; niche |
| 54 | F3-G-06 | Penanda bahasa + terjemahkan hasil (konten EN) | 3 | 4 | 4 | 4 | 3 | 4 | 4 | **3.65** | Kecil-sedang; pasangan A-03/A-14; via CORE-11 |
| 55 | F3-C-04 | CORE-14 Kamus: perbaiki deskripsi (Wiktionary) | 1 | 5 | 5 | 5 | 1 | 5 | 5 | **3.60** | Perbaiki string saja; nilai rendah tapi biaya nol |
| 56 | F3-E-02 | Currency-api (langsung) -> CORE-13 (fallback ke-2) | 3 | 5 | 3 | 3 | 3 | 4 | 5 | **3.60** | VWL; flakiness CDN (timeout 20 dtk sekali); klaim 'no rate limit' tak terbukti |
| 57 | F3-F-01 | Lapisan HTTP bersama | 4 | 2 | 4 | 4 | 3 | 5 | 4 | **3.60** | Besar; migrasi 4 klien bertahap; fondasi semua tool API |
| 58 | F3-F-06 | Rate-limit client-side (throttle per provider) | 3 | 4 | 4 | 4 | 2 | 4 | 5 | **3.60** | Sedang; batas Fase 2 sudah dipetakan; throttle hanya menunda |
| 59 | F3-H-05 | Batas ukuran respons + parse aman | 3 | 4 | 4 | 4 | 2 | 4 | 5 | **3.60** | Kecil-sedang; batas di lapisan bersama + uji payload besar |
| 60 | F3-I-05 | Rate-limit / backoff client-side | 3 | 4 | 4 | 4 | 2 | 4 | 5 | **3.60** | Sedang; duplikat F-06 -> dilipat ke F-06 |
| 61 | F3-A-07 | Hasil Pertandingan Liga (OpenLigaDB) | 3 | 4 | 4 | 3 | 3 | 4 | 5 | **3.55** | VERIFIED; fokus Bundesliga; cakupan liga lain belum teruji |
| 62 | F3-D-02 | F1: Ergast (mati) -> Jolpica | 2 | 5 | 4 | 4 | 1 | 5 | 5 | **3.55** | Keputusan provider saja; tanpa pekerjaan terpisah (masuk A-08) |
| 63 | F3-F-02 | Cache respons API (Room/OkHttp + TTL) | 4 | 2 | 4 | 4 | 4 | 3 | 5 | **3.55** | Besar; Room baru + Migration; TTL per provider |
| 64 | F3-F-07 | User-Agent + atribusi terpusat | 2 | 5 | 4 | 4 | 1 | 5 | 5 | **3.55** | Kecil-sedang; mencegah blokir + memenuhi lisensi |
| 65 | F3-H-04 | User-Agent identifikasi wajib | 2 | 5 | 4 | 4 | 1 | 5 | 5 | **3.55** | Kecil; duplikat F-07 dari sisi keamanan -> dilipat ke F-07 |
| 66 | F3-H-07 | Atribusi + lisensi di UI dan docs/LICENSES.md | 2 | 5 | 4 | 4 | 1 | 5 | 5 | **3.55** | Kecil; komponen atribusi + LICENSES.md (Agent 14) |
| 67 | F3-I-01 | Cache sebagai efisiensi jaringan | 4 | 2 | 4 | 4 | 4 | 3 | 5 | **3.55** | Besar; duplikat F-02 dari sisi kinerja -> dilipat ke F-02 |
| 68 | F3-F-10 | Pengaturan provider + diagnostik API (Settings) | 3 | 4 | 3 | 4 | 3 | 4 | 4 | **3.50** | Sedang; diagnostik read-only; pemilih provider opt-in |
| 69 | F3-G-09 | Diagnostik provider di Pengaturan (sisi UX) | 3 | 4 | 3 | 4 | 3 | 4 | 4 | **3.50** | Sedang; duplikat F-10 dari sisi UX -> dilipat ke F-10 |
| 70 | F3-H-01 | Token instal AI DataStore plaintext -> SecretBox | 3 | 3 | 4 | 5 | 1 | 4 | 5 | **3.45** | Sedang; migrasi kredensial (uji migrasi Fase 13); satu-satunya kredensial plaintext |
| 71 | F3-A-10 | Metadata Musik (MusicBrainz + iTunes) | 3 | 4 | 3 | 3 | 3 | 4 | 5 | **3.40** | VWL; MusicBrainz non-komersial + 1 req/dtk; iTunes batas UNVERIFIED |
| 72 | F3-I-03 | Parse streaming / lazy-load payload besar | 3 | 3 | 4 | 4 | 3 | 3 | 5 | **3.40** | Sedang; tunda sesudah F-02 |
| 73 | F3-H-08 | Hak cipta lirik (kutipan + atribusi) | 2 | 5 | 4 | 3 | 1 | 5 | 4 | **3.35** | Kecil; prasyarat Fase 11; dilipat ke A-02 |
| 74 | F3-F-04 | Provider registry + health tracking + fallback otomatis | 4 | 2 | 4 | 3 | 4 | 2 | 5 | **3.30** | Besar; awas over-engineering (direktif); Fase 6 merancang sederhana |
| 75 | F3-E-07 | firebaseio bachors -> NUS-10 (fallback ke-3) | 2 | 5 | 3 | 3 | 2 | 4 | 5 | **3.25** | VERIFIED; data tertua; Firebase milik perseorangan |
| 76 | F3-A-17 | Elevasi / Ketinggian (Open Topo Data) | 2 | 5 | 3 | 3 | 2 | 4 | 4 | **3.20** | VWL; 1.000 call/hari ketat; koordinat dikirim |
| 77 | F3-E-09 | BigDataCloud -> reverse-geocode | 2 | 5 | 3 | 3 | 2 | 4 | 3 | **3.15** | VWL; batas/lisensi UNVERIFIED; docs lama 404 |
| 78 | F3-A-13 | Radar Cuaca (RainViewer) | 4 | 2 | 3 | 3 | 4 | 2 | 4 | **3.10** | VWL; butuh komponen peta/tile baru (besar); batas komersial -> DITAHAN |
| 79 | F3-D-03 | Currency-api: migrasi URL repo lama -> baru | 1 | 5 | 4 | 3 | 1 | 4 | 5 | **3.05** | Dilipat ke E-02; bukan pekerjaan mandiri |
| 80 | F3-E-14 | EuroRates -> CORE-13 (opsional, EUR saja) | 1 | 5 | 4 | 3 | 1 | 4 | 5 | **3.05** | VERIFIED; hanya pasangan EUR; docs minimal -> DITOLAK (skip) |
| 81 | F3-E-13 | statically/lakuapik -> CORE-15 (cadangan luring) | 3 | 3 | 2 | 3 | 3 | 3 | 5 | **2.95** | VWL; file Des 2026 404; dilipat ke C-02 |
| 82 | F3-A-11 | Cek Tata Bahasa (LanguageTool) | 3 | 3 | 2 | 2 | 3 | 4 | 3 | **2.80** | VWL; POST /v2/check BELUM diuji; dukungan id belum dicek -> DITAHAN |
| 83 | F3-A-12 | Data Penerbangan (OpenSky, daftar saja) | 2 | 3 | 3 | 3 | 2 | 4 | 4 | **2.80** | VWL; anonim 400 kredit/hari; tanpa peta nilainya rendah -> DITAHAN (peta) |
| 84 | F3-E-15 | LibreTranslate langsung -> CORE-11 | 3 | 3 | 2 | 2 | 3 | 4 | 3 | **2.80** | VWL; POST /translate BELUM diuji -> DITAHAN |
| 85 | F3-D-06 | Terjemahan: kontinjensi bila libretranslate.de berubah | 2 | 4 | 2 | 3 | 1 | 4 | 3 | **2.70** | Rencana kontinjensi untuk Fase 6, bukan eksekusi |
| 86 | F3-I-06 | Cache tile radar (dengan A-13) | 2 | 2 | 3 | 3 | 3 | 3 | 5 | **2.65** | Sedang; tanpa komponen peta tidak berlaku -> dilipat ke A-13 |
| 87 | F3-D-04 | Berita: tidak ada pengganti keyless (Inshorts mati) | 2 | 1 | 1 | 1 | 2 | 5 | 5 | **1.95** | P2 berkunci saja; tidak ada jalan keyless -> DITUNDA |
| 88 | F3-D-05 | Kualitas udara: Juhe DITOLAK; OpenAQ/IQAir P2 | 2 | 1 | 1 | 1 | 2 | 5 | 5 | **1.95** | Juhe AUTH_REQUIRED + failing; pengganti P2 berkunci -> DITUNDA |
| 89 | F3-D-01 | Cuaca komersial: Open-Meteo -> P2 berkunci | 2 | 2 | 1 | 1 | 1 | 3 | 4 | **1.80** | P2 DOCUMENTATION_ONLY; butuh kunci + keputusan monetisasi -> DITUNDA |

## 4. Klasifikasi hasil skoring

### 4.1 High-impact (skor ≥ 4,30 — 18 proposal)

E-01, E-03, B-04, C-01, C-03, I-02 (duplikat C-03), A-01, E-05, B-02, B-08, G-07,
G-08, A-03, G-03, A-06, B-03, B-05, G-02. Dari 18 ini, **17 adalah pekerjaan
berbeda** (I-02 duplikat). Semuanya kecil/sedang, tanpa prasyarat keputusan pemilik
(kecuali B-03 yang memakai cache edisi — bukan prasyarat keputusan). Inilah
Gelombang 0–2 yang sudah teruji skor.

### 4.2 Quick wins (kecil + skor ≥ 3,90 + tanpa prasyarat — 24 item, rincian di `04-QUICK-WINS.md`)

Tier 1 (≥4,30): E-01, E-03, C-01, B-04, C-03, B-02, B-08, G-07, G-08, A-03, G-03,
A-06, B-05, G-02. Tier 2 (3,90–4,20): I-07, H-02, I-04, B-07*, B-09*, A-14
(* = syarat cek Fase 5). Tier 3 (murah + wajib/koreksi): C-04, F-07, H-07, H-05.

### 4.3 Medium improvements (skor 3,50–3,99 — 41 proposal)

Mayoritas katalog ada di sini: seluruh fallback lapis kedua (E-02/E-04/E-06/E-10/
E-11/E-12), fitur baru sedang (A-05/A-08/A-09/A-16), perbaikan UX menengah
(G-04/G-05/G-06), fondasi menengah (F-03/F-06/F-08/F-09/F-10), dan perbaikan
keamanan/privasi (H-01/H-03/H-05). Dijadwalkan sesudah quick wins, sebagian paralel
dengan fondasi.

### 4.4 Large features / infrastructure projects (rincian di `04-LARGE-PROJECTS.md`)

F-01 (lapisan HTTP bersama), F-02 (cache respons API), F-04 (registry + health),
F-05 (offline-cache data statis), A-13 (radar — DITAHAN peta + komersial), A-09
(radio — streaming), C-07 (4 tool tanpa gateway — bertahap), C-05 (uji route
gateway — proyek verifikasi), H-01 (token → SecretBox), A-12 versi peta
(DITAHAN). Ukuran besar atau menyentuh banyak tool sekaligus; dijadwalkan sebagai
proyek, bukan sebagai item antrean biasa.

### 4.5 High-risk (skor REL atau AQ ≤ 2, atau risiko tercatat tinggi)

| ID | Skor | Risiko konkret |
|---|---|---|
| A-11 | 2,80 | POST `/v2/check` belum diuji; dukungan `id` belum dicek; batas gratis ketat |
| E-15 | 2,80 | POST `/translate` belum diuji; instansi publik bisa berubah kebijakan |
| A-12 | 2,80 | Kuota anonim 400/hari; tanpa peta nilai rendah; batas komersial |
| A-13 | 3,10 | Butuh komponen peta baru; batas komersial RainViewer; tanpa SLA |
| E-16 | 4,10 | **Skor tinggi tetapi risiko lisensi tinggi bila monetisasi** — DITAHAN keputusan komersial |
| C-05 | 3,85 | Uji menulis state ke Worker produksi; 26 tool cloud bergantung hasilnya |
| A-02 | 3,95 | azharimm bisa mati diam-diam; hak cipta lirik belum dinilai |
| D-01 | 1,80 | Pelanggaran lisensi bila diabaikan; eksekusi butuh kunci P2 |
| C-02 | 3,70 | File bulanan C04 tidak terjamin terbit (Des 2026 sudah 404) |

### 4.6 Low-value (skor UV ≤ 2 — nilai pengguna rendah, apa pun skor totalnya)

A-12 (UV 2), A-14 (UV 2 — delight saja), A-15 (UV 2), A-16 (UV 2), A-17 (UV 2),
E-07 (UV 2), E-09 (UV 2), E-14 (UV 1), D-02 (UV 2 — keputusan saja), D-03 (UV 1),
D-06 (UV 2), F-07 (UV 2 — tetapi wajib lisensi), H-04/H-06/H-07/H-08 (UV 1–2 —
tetapi wajib kepatuhan). "Low-value" di sini **bukan** "tolak": F-07/H-07/H-02
bernilai rendah bagi pengguna tetapi wajib bagi keberlanjutan/legalitas — mereka
masuk quick wins Tier 3, bukan daftar tolak.

### 4.7 Ditolak (rincian + alasan di `04-REJECTED-PROPOSALS.md`)

**Tolak keras (jangan bangun):** E-14 EuroRates sebagai fallback (EUR saja, nilai
marjinal); Datamuse (tenggat kunci 2027-02-01); NWS (AS saja); FishWatch (niche);
Juhe AQI (jangan pakai meski ada kunci); Universities List (REJECTED — cleartext);
provider mati — translasi azharimm, Ergast, Inshorts, MetaWeather, Quotable,
Official Joke, Songsterr; Indonesia Dictionary (UNVERIFIED — tak teridentifikasi);
grup tool baru; fitur berita keyless (tidak ada provider hidup).
**Tunda (butuh kunci/keputusan):** seluruh P2 (47 baris DOCUMENTATION_ONLY), REST
Countries, balldontlie, NASA, D-01, D-04, D-05, A-11, A-12 (versi peta), A-13,
E-15, E-16, B-01 (uji v2), B-06 (uji parameter + komersial), B-07/B-09 (cek field
Fase 5), E-07/E-09 (fallback lapis ke-3/ke-2 — opsional), A-16/A-17 (nilai rendah).

## 5. Duplikat dan pelipatan (89 proposal → 79 pekerjaan berbeda)

| Pekerjaan kanonik | Proposal yang dilipat | Alasan |
|---|---|---|
| C-03 paging + debounce CORE-16 | F3-I-02 | Lensa kinerja atas perbaikan yang sama |
| F-02 cache respons API | F3-I-01 | Lensa kinerja atas arsitektur yang sama |
| F-06 rate-limit client-side | F3-I-05 | Lensa kinerja atas throttle yang sama |
| F-07 UA + atribusi terpusat | F3-H-04 | Lensa keamanan atas pekerjaan yang sama |
| F-10 pengaturan + diagnostik | F3-G-09 | Lensa UX atas layar yang sama |
| E-02 Currency-api | F3-D-03 | Migrasi URL dilakukan saat E-02 dibangun |
| A-02 Lirik | F3-E-12, F3-H-08 | Fallback + atribusi lirik adalah bagian fitur |
| C-02 fallback + cache sholat | F3-E-13 | Cadangan luring adalah bagian C-02 |
| A-13 Radar | F3-I-06 | Cache tile adalah bagian komponen radar |
| — | F3-D-02 | Bukan pekerjaan: keputusan provider yang dicatat (masuk A-08) |

Setelah pelipatan: **78 pekerjaan berbeda** (17 A + 9 B + 7 C + 4 D efektif + 14 E
efektif + 10 F + 8 G efektif + 6 H efektif + 3 I efektif = 78). Jumlah ini yang
dipakai untuk penjadwalan Fase 5–7, bukan 89.

## 6. Butuh keputusan pemilik — DITAHAN, bukan diputuskan Fase 4

Lima keputusan ini menahan proposal di bawahnya. **Fase 4 tidak memutuskan satu pun
dari lima ini.** Proposal yang tertahan tetap diskoring (skor menunjukkan nilai
*bila* prasyarat terpenuhi), tetapi **dilarang dijadwalkan sebagai implementasi**
sampai keputusan ada.

| # | Keputusan | Menahan proposal | Dampak bila "ya" / bila "tidak" |
|---|---|---|---|
| K1 | **Komersial Open-Meteo** — apakah HariMu dimonetisasi (langganan/iklan)? | E-16 (4,10), B-06 (4,05), A-13 (3,10, sebagian), A-10 (3,40, MusicBrainz non-komersial), D-01 (1,80) | Ya → E-16/B-06 dilarang jalur langsung; D-01 diaktifkan (daftar kunci P2 cuaca). Tidak → E-16/B-06 boleh jalan dengan guard + atribusi. |
| K2 | **Keputusan kunci P2** — akun/kunci apa yang didaftarkan pemilik? | Seluruh §10.2 katalog: 47 baris P2 + REST Countries + balldontlie + NASA + Juhe (pengganti) | Tanpa kunci, semua tetap "tunda" — jangan diprioritaskan sebagai implementasi. Dengan kunci, yang pertama dipertimbangkan: P2 News (satu-satunya jalan berita) dan P2 Environment (satu-satunya jalan kualitas udara). |
| K3 | **Uji POST + uji route gateway ber-auth** — izinkan uji tulis ke Worker produksi? | A-11 (2,80), E-15 (2,80), C-05 (3,85) + kepercayaan pada 26 tool cloud | Uji lolos → A-11/E-15 naik ke implementasi (skor REL/AQ direvisi). Uji gagal → A-11/E-15 ditolak, C-05 menjadi daftar perbaikan gateway. |
| K4 | **Penilaian hak cipta lirik** (Fase 11) | A-02 (3,95) + E-12 + H-08 | Lolos → A-02 rilis sebagai kutipan + atribusi. Tidak lolos → A-02 ditolak meski skor 3,95. |
| K5 | **Keputusan komponen peta** — library peta apa (bila ada)? | A-13 (3,10), A-12 versi peta (2,80) | Ada → A-13/A-12-peta menjadi proyek besar. Tidak → A-13 ditolak; A-12 tetap versi daftar (nilai rendah, 2,80). |

## 7. Rekomendasi penjadwalan (untuk Fase 5–7)

1. **Gelombang 0 — Fallback murah + perbaikan tanpa API (mulai di sini):**
   E-01, E-03, E-05, B-04, C-01, C-03, B-02, B-08 — 8 item, skor 4,40–4,90,
   semuanya kecil, tanpa prasyarat, tanpa kunci. Selesai dulu sebelum fitur baru.
2. **Gelombang 1 — Fitur baru risiko rendah + quick wins Tier 1–2:**
   A-01, A-03, A-06 (dipromosikan), A-04, A-05, A-14, G-02, G-03, G-07, G-08,
   I-04, I-07, H-02.
3. **Gelombang 2 — Perbaikan terlihat + fallback lapis kedua:**
   B-03, B-05, B-07*, B-09*, E-08, E-02, E-04, E-06, E-10, E-11, C-02, C-06,
   C-07-bertahap (E-01/E-03 dulu), G-04, G-05, G-06. (* = sesudah cek Fase 5.)
4. **Gelombang 3 — Risiko sedang (sesudah prasyarat K3/K4):**
   A-02 (sesudah K4), A-08, A-09, A-10 (sesudah K1), A-07, B-01* (uji v2),
   B-06* (uji + K1). (* = uji endpoint dulu, jangan bangun dulu.)
5. **Paralel — Fondasi arsitektur (Fase 6, jangan jadikan gerbang):**
   F-07 + H-07 (lebih dulu — murah, lisensi), F-03, F-09, F-06, lalu F-01, F-02
   (+F-05 di dalamnya), F-04 (sederhana saja), F-08, F-10, H-03, H-05.
6. **Proyek verifikasi mendahului kepercayaan:** C-05 (uji route gateway) dikerjakan
   di Fase 13/17 — tetapi hasilnya menentukan apakah 26 tool cloud boleh diklaim
   bekerja. Jangan umumkan "26 tool cloud berfungsi" sebelum C-05 selesai.
7. **Yang tidak dijadwalkan:** semua di §4.7 + seluruh P2 (K2) + A-11/A-12/A-13/E-15/
   E-16 (K1/K3/K5) sampai keputusan/uji ada.

## 8. Asumsi, batasan, dan blocker Fase 4

**Asumsi:** (1) Status API berlaku 2026-12-01. (2) Satu request Fase 2 membuktikan
hidup + format, bukan ketahanan beban. (3) POST tidak diuji live. (4) Lisensi/
rate-limit sebagian besar UNVERIFIED — Fase 11 menilai sebelum rilis. (5) Angka
existing (182 tool, 4 klien HTTP, tanpa cache/retry/offline) dari baseline kode
2026-12-01. (6) B-07/B-09 batal aman bila field API tidak tersedia. (7) Skor
mengasumsikan implementasi mengikuti arsitektur existing (ToolRegistry/ToolContract,
OkHttp + kotlinx-serialization, tanpa dependency baru — sesuai temuan Fase 3).

**Batasan:** (1) Fase 4 tidak menguji endpoint baru dan tidak memeriksa kode di luar
yang sudah diverifikasi Fase 0–3. (2) Skor adalah penilaian analis berbasis bukti
tertulis — bukan hasil uji beban atau uji pengguna. (3) Selisih skor kecil
(≤0,10) tidak bermakna untuk penjadwalan. (4) Lima keputusan §6 sengaja tidak
diputuskan di fase ini.

**Blocker (diwarisi Fase 3, tidak berubah):** (1) Keputusan komersial Open-Meteo.
(2) Keputusan kunci P2. (3) Uji POST + uji route gateway ber-auth. (4) Penilaian
hak cipta lirik. (5) Keputusan komponen peta.

## 9. Lampiran — tabel skor per ID (urutan katalog)

| ID | Proposal | UV | TF | REL | AQ | UX | MNT | PS | **Total** |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|
| F3-A-01 | Ensiklopedia Wikipedia | 5 | 4 | 5 | 4 | 4 | 4 | 5 | **4.45** |
| F3-A-02 | Lirik Lagu (+fallback Lyrics.ovh) | 5 | 4 | 3 | 3 | 4 | 4 | 4 | **3.95** |
| F3-A-03 | Kuis Trivia | 4 | 5 | 4 | 4 | 4 | 5 | 5 | **4.35** |
| F3-A-04 | Matahari Terbit & Terbenam | 3 | 5 | 4 | 4 | 3 | 5 | 4 | **3.95** |
| F3-A-05 | Info Produk Pangan (Open Food Facts v3) | 4 | 4 | 4 | 3 | 3 | 4 | 5 | **3.80** |
| F3-A-06 | Gempa Global (USGS) | 3 | 5 | 5 | 5 | 3 | 5 | 5 | **4.30** |
| F3-A-07 | Hasil Pertandingan Liga (OpenLigaDB) | 3 | 4 | 4 | 3 | 3 | 4 | 5 | **3.55** |
| F3-A-08 | Data Formula 1 (Jolpica) | 3 | 4 | 4 | 4 | 3 | 4 | 5 | **3.70** |
| F3-A-09 | Radio Internet (Radio Browser) | 4 | 4 | 3 | 3 | 4 | 3 | 5 | **3.65** |
| F3-A-10 | Metadata Musik (MusicBrainz + iTunes) | 3 | 4 | 3 | 3 | 3 | 4 | 5 | **3.40** |
| F3-A-11 | Cek Tata Bahasa (LanguageTool) | 3 | 3 | 2 | 2 | 3 | 4 | 3 | **2.80** |
| F3-A-12 | Data Penerbangan (OpenSky, daftar saja) | 2 | 3 | 3 | 3 | 2 | 4 | 4 | **2.80** |
| F3-A-13 | Radar Cuaca (RainViewer) | 4 | 2 | 3 | 3 | 4 | 2 | 4 | **3.10** |
| F3-A-14 | Inspirasi Harian (bundle 6 provider) | 2 | 5 | 5 | 4 | 3 | 5 | 5 | **3.90** |
| F3-A-15 | Data Negara (World Bank) | 2 | 5 | 5 | 5 | 2 | 5 | 5 | **3.95** |
| F3-A-16 | Berita Antariksa (Spaceflight News) | 2 | 5 | 4 | 4 | 2 | 5 | 5 | **3.65** |
| F3-A-17 | Elevasi / Ketinggian (Open Topo Data) | 2 | 5 | 3 | 3 | 2 | 4 | 4 | **3.20** |
| F3-B-01 | CORE-13 Kurs: riwayat + time-series (Frankfurter v2) | 4 | 4 | 3 | 3 | 4 | 4 | 5 | **3.75** |
| F3-B-02 | CORE-14 Kamus: sinonim, contoh, audio pelafalan | 3 | 5 | 5 | 5 | 4 | 5 | 5 | **4.40** |
| F3-B-03 | NUS-10 Qur'an: terjemahan multi-bahasa + edisi | 5 | 4 | 4 | 4 | 4 | 4 | 5 | **4.30** |
| F3-B-04 | CORE-15 Sholat: hitung mundur | 4 | 5 | 5 | 5 | 4 | 5 | 5 | **4.65** |
| F3-B-05 | NUS-04/05: pencarian client-side | 3 | 5 | 5 | 5 | 3 | 5 | 5 | **4.30** |
| F3-B-06 | CORE-12 Cuaca: prakiraan per jam + harian | 5 | 4 | 3 | 3 | 5 | 4 | 4 | **4.05** |
| F3-B-07 | NUS-11 Klasemen: pilih musim | 3 | 5 | 4 | 4 | 3 | 5 | 5 | **4.00** |
| F3-B-08 | CORE-12 Cuaca: kota favorit + lokasi terakhir | 3 | 5 | 5 | 5 | 4 | 5 | 5 | **4.40** |
| F3-B-09 | NUS-07 Sekolah: filter negeri/swasta + jenjang | 3 | 5 | 4 | 4 | 3 | 5 | 5 | **4.00** |
| F3-C-01 | NUS-01 Gempa: pakai feed gempadirasakan.json | 4 | 5 | 5 | 5 | 4 | 5 | 5 | **4.65** |
| F3-C-02 | CORE-15 Sholat: fallback + cache (C04) | 5 | 3 | 3 | 3 | 4 | 3 | 5 | **3.70** |
| F3-C-03 | CORE-16 Kode Pos: paging + debounce (503 KB) | 4 | 5 | 5 | 5 | 4 | 5 | 5 | **4.65** |
| F3-C-04 | CORE-14 Kamus: perbaiki deskripsi (Wiktionary) | 1 | 5 | 5 | 5 | 1 | 5 | 5 | **3.60** |
| F3-C-05 | Uji route gateway ber-auth (26 tool cloud) | 5 | 4 | 3 | 3 | 2 | 5 | 4 | **3.85** |
| F3-C-06 | NUS-10 Qur'an: cache surah (349 KB diunduh ulang) | 4 | 3 | 5 | 5 | 3 | 3 | 5 | **3.95** |
| F3-C-07 | CORE-11/12/13/14: berfungsi tanpa gateway | 5 | 3 | 3 | 3 | 5 | 3 | 4 | **3.75** |
| F3-D-01 | Cuaca komersial: Open-Meteo -> P2 berkunci | 2 | 2 | 1 | 1 | 1 | 3 | 4 | **1.80** |
| F3-D-02 | F1: Ergast (mati) -> Jolpica | 2 | 5 | 4 | 4 | 1 | 5 | 5 | **3.55** |
| F3-D-03 | Currency-api: migrasi URL repo lama -> baru | 1 | 5 | 4 | 3 | 1 | 4 | 5 | **3.05** |
| F3-D-04 | Berita: tidak ada pengganti keyless (Inshorts mati) | 2 | 1 | 1 | 1 | 2 | 5 | 5 | **1.95** |
| F3-D-05 | Kualitas udara: Juhe DITOLAK; OpenAQ/IQAir P2 | 2 | 1 | 1 | 1 | 2 | 5 | 5 | **1.95** |
| F3-D-06 | Terjemahan: kontinjensi bila libretranslate.de berubah | 2 | 4 | 2 | 3 | 1 | 4 | 3 | **2.70** |
| F3-E-01 | Frankfurter (langsung) -> CORE-13 Kurs | 5 | 5 | 5 | 5 | 4 | 5 | 5 | **4.90** |
| F3-E-02 | Currency-api (langsung) -> CORE-13 (fallback ke-2) | 3 | 5 | 3 | 3 | 3 | 4 | 5 | **3.60** |
| F3-E-03 | Free Dictionary (langsung) -> CORE-14 Kamus | 5 | 5 | 5 | 5 | 4 | 5 | 5 | **4.90** |
| F3-E-04 | Wiktionary (langsung) -> CORE-14 (fallback ke-2) | 3 | 4 | 4 | 4 | 3 | 4 | 5 | **3.70** |
| F3-E-05 | Quran-api (langsung) -> NUS-10 Qur'an | 5 | 4 | 5 | 4 | 4 | 4 | 5 | **4.45** |
| F3-E-06 | Quran Cloud (langsung) -> NUS-10 (fallback ke-2) | 3 | 5 | 4 | 3 | 3 | 4 | 5 | **3.75** |
| F3-E-07 | firebaseio bachors -> NUS-10 (fallback ke-3) | 2 | 5 | 3 | 3 | 2 | 4 | 5 | **3.25** |
| F3-E-08 | Nominatim (langsung) -> geocode gateway | 4 | 4 | 4 | 3 | 4 | 4 | 3 | **3.80** |
| F3-E-09 | BigDataCloud -> reverse-geocode | 2 | 5 | 3 | 3 | 2 | 4 | 3 | **3.15** |
| F3-E-10 | Sekolah devapi.id -> NUS-07 | 3 | 4 | 4 | 4 | 3 | 4 | 5 | **3.70** |
| F3-E-11 | Kode Pos vanmason -> CORE-16 | 3 | 5 | 3 | 4 | 3 | 4 | 5 | **3.75** |
| F3-E-12 | Lyrics.ovh -> Lirik azharimm | 3 | 5 | 4 | 3 | 3 | 4 | 4 | **3.70** |
| F3-E-13 | statically/lakuapik -> CORE-15 (cadangan luring) | 3 | 3 | 2 | 3 | 3 | 3 | 5 | **2.95** |
| F3-E-14 | EuroRates -> CORE-13 (opsional, EUR saja) | 1 | 5 | 4 | 3 | 1 | 4 | 5 | **3.05** |
| F3-E-15 | LibreTranslate langsung -> CORE-11 | 3 | 3 | 2 | 2 | 3 | 4 | 3 | **2.80** |
| F3-E-16 | Open-Meteo langsung -> CORE-12 | 4 | 5 | 4 | 4 | 4 | 3 | 4 | **4.10** |
| F3-F-01 | Lapisan HTTP bersama | 4 | 2 | 4 | 4 | 3 | 5 | 4 | **3.60** |
| F3-F-02 | Cache respons API (Room/OkHttp + TTL) | 4 | 2 | 4 | 4 | 4 | 3 | 5 | **3.55** |
| F3-F-03 | Retry + backoff terpadu | 4 | 4 | 4 | 4 | 3 | 4 | 5 | **3.95** |
| F3-F-04 | Provider registry + health tracking + fallback otomatis | 4 | 2 | 4 | 3 | 4 | 2 | 5 | **3.30** |
| F3-F-05 | Offline-cache data statis | 4 | 3 | 4 | 5 | 4 | 3 | 5 | **3.90** |
| F3-F-06 | Rate-limit client-side (throttle per provider) | 3 | 4 | 4 | 4 | 2 | 4 | 5 | **3.60** |
| F3-F-07 | User-Agent + atribusi terpusat | 2 | 5 | 4 | 4 | 1 | 5 | 5 | **3.55** |
| F3-F-08 | Pagination terpadu | 3 | 4 | 4 | 4 | 3 | 4 | 5 | **3.70** |
| F3-F-09 | Validasi respons + error mapping terpadu | 3 | 4 | 4 | 4 | 4 | 4 | 5 | **3.80** |
| F3-F-10 | Pengaturan provider + diagnostik API (Settings) | 3 | 4 | 3 | 4 | 3 | 4 | 4 | **3.50** |
| F3-G-01 | Penempatan tool baru (tanpa grup baru) | 3 | 4 | 5 | 5 | 4 | 4 | 5 | **4.10** |
| F3-G-02 | Sorotan 'Baru' di Beranda + pencarian | 3 | 5 | 5 | 5 | 4 | 4 | 5 | **4.30** |
| F3-G-03 | Kesegaran data di UI (tanggal + sumber) | 4 | 4 | 5 | 5 | 4 | 4 | 5 | **4.35** |
| F3-G-04 | Error state membedakan penyebab + 'coba provider lain' | 4 | 4 | 4 | 4 | 5 | 4 | 5 | **4.15** |
| F3-G-05 | Onboarding gateway + mode tanpa-gateway | 4 | 4 | 4 | 4 | 5 | 4 | 4 | **4.10** |
| F3-G-06 | Penanda bahasa + terjemahkan hasil (konten EN) | 3 | 4 | 4 | 4 | 3 | 4 | 4 | **3.65** |
| F3-G-07 | Loading/empty/retry konsisten (checklist + reuse) | 3 | 5 | 5 | 5 | 4 | 5 | 5 | **4.40** |
| F3-G-08 | Aksesibilitas hasil API (TalkBack dsb.) | 3 | 5 | 5 | 5 | 4 | 5 | 5 | **4.40** |
| F3-G-09 | Diagnostik provider di Pengaturan (sisi UX) | 3 | 4 | 3 | 4 | 3 | 4 | 4 | **3.50** |
| F3-H-01 | Token instal AI DataStore plaintext -> SecretBox | 3 | 3 | 4 | 5 | 1 | 4 | 5 | **3.45** |
| F3-H-02 | Kunci API tidak pernah di APK (kebijakan + guard) | 3 | 5 | 5 | 5 | 1 | 5 | 5 | **4.10** |
| F3-H-03 | Consent + pengungkapan pengiriman data ke pihak ketiga | 3 | 3 | 5 | 5 | 3 | 4 | 5 | **3.80** |
| F3-H-04 | User-Agent identifikasi wajib | 2 | 5 | 4 | 4 | 1 | 5 | 5 | **3.55** |
| F3-H-05 | Batas ukuran respons + parse aman | 3 | 4 | 4 | 4 | 2 | 4 | 5 | **3.60** |
| F3-H-06 | Tanpa pengecualian cleartext (Universities List tetap ditolak) | 2 | 5 | 5 | 5 | 1 | 5 | 5 | **3.85** |
| F3-H-07 | Atribusi + lisensi di UI dan docs/LICENSES.md | 2 | 5 | 4 | 4 | 1 | 5 | 5 | **3.55** |
| F3-H-08 | Hak cipta lirik (kutipan + atribusi) | 2 | 5 | 4 | 3 | 1 | 5 | 4 | **3.35** |
| F3-I-01 | Cache sebagai efisiensi jaringan | 4 | 2 | 4 | 4 | 4 | 3 | 5 | **3.55** |
| F3-I-02 | Paging CORE-16 (503 KB -> halaman kecil) | 4 | 5 | 5 | 5 | 4 | 5 | 5 | **4.65** |
| F3-I-03 | Parse streaming / lazy-load payload besar | 3 | 3 | 4 | 4 | 3 | 3 | 5 | **3.40** |
| F3-I-04 | Debounce pencarian (semua tool pencarian API) | 3 | 5 | 4 | 4 | 3 | 5 | 5 | **4.00** |
| F3-I-05 | Rate-limit / backoff client-side | 3 | 4 | 4 | 4 | 2 | 4 | 5 | **3.60** |
| F3-I-06 | Cache tile radar (dengan A-13) | 2 | 2 | 3 | 3 | 3 | 3 | 5 | **2.65** |
| F3-I-07 | Tanpa dependency baru (ukur APK tiap rilis) | 3 | 5 | 5 | 5 | 2 | 5 | 5 | **4.20** |

---

*Dokumen ini adalah hasil Fase 4 (Agent 4). Keputusan akhir implementasi ada pada
Chief Architect (Fase 0) dan pemilik. Skor dapat direvisi bila bukti baru muncul
(uji POST lolos, kunci P2 didapat, keputusan pemilik diambil) — revisi dicatat
dengan tanggal dan alasan, bukan dengan mengubah skor lama diam-diam.*
