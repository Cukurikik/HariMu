# 04 — Proyek Besar (Fase 4, Agent 4)

> **Status:** Selesai, 2026-12-01.
> **Sumber skor:** `04-PRIORITY-SCORE.md` (sistem berbobot direktif; reproduksi di
> `_work/04-scoring.py`). Bukti API: `02-API-VERIFICATION-RESULTS.json` (2026-12-01).
> Arsitektur: `00-BASELINE.md` (4 klien HTTP, tanpa cache/retry/offline).
> **Definisi proyek besar di dokumen ini:** ukuran **besar** menurut Fase 3
> (arsitektur lintas tool atau komponen UI baru yang berat), **atau** pekerjaan yang
> menyentuh banyak tool sekaligus, **atau** pekerjaan pengujian/migrasi yang
> hasilnya menentukan kepercayaan pada banyak tool. Proyek besar dijadwalkan
> sebagai proyek (dengan desain Fase 6 dan uji regresi), bukan sebagai item
> antrean biasa.
> **Lingkup:** analisis + dokumentasi saja. Tidak ada file aplikasi yang diubah.
> **Bahasa:** Indonesia (mengikuti repo).

## 0. Ringkasan

| # | Proyek | Skor | Ukuran | Gelombang | Prasyarat |
|---|---|---:|---|---|---|
| LP-01 | Lapisan HTTP bersama (F-01) | 3,60 | Besar | Paralel (fondasi) | Desain Fase 6 |
| LP-02 | Cache respons API (F-02 + F-05 + I-01) | 3,55 | Besar | Paralel (fondasi) | Desain Fase 6; G-03 menyertai |
| LP-03 | Provider registry + health tracking (F-04) | 3,30 | Besar | Paralel (fondasi, belakangan) | Desain Fase 6; JANGAN over-engineering |
| LP-04 | 4 tool berfungsi tanpa gateway (C-07) | 3,75 | Sedang–besar | Gelombang 2 (bertahap) | E-01/E-03 dulu; E-15/E-16 sesudah K3/K1 |
| LP-05 | Uji route gateway ber-auth (C-05) | 3,85 | Sedang (proyek uji) | Fase 13/17 | Izin uji tulis ke Worker produksi (K3) |
| LP-06 | Token instal AI → SecretBox (H-01) | 3,45 | Sedang | Paralel (keamanan) | Uji migrasi Fase 13 |
| LP-07 | Radio Internet (A-09) | 3,65 | Sedang | Gelombang 3 | Cek filter/negara stasiun Indonesia (Fase 6) |
| LP-08 | Radar Cuaca (A-13 + I-06) | 3,10 | Besar | **DITAHAN** | K5 komponen peta + K1 komersial |
| LP-09 | Data Penerbangan versi peta (A-12) | 2,80 | Besar | **DITAHAN** | K5 komponen peta |
| LP-10 | Cuaca komersial P2 (D-01, bila dieksekusi) | 1,80 | Besar | **DITUNDA** | K1 monetisasi "ya" + K2 kunci P2 |

**Yang bukan proyek besar** meski skornya menengah: F-03 retry (3,95) dan F-09
validasi respons (3,80) — keduanya sedang dan dikerjakan di dalam/diiringi LP-01;
F-06 throttle (3,60), F-08 pagination (3,70), F-10 diagnostik (3,50) — sedang,
dijadwalkan biasa. A-02 Lirik (3,95) — kecil–sedang, bukan besar (tetapi butuh K4).

**Prinsip penjadwalan:** fondasi (LP-01–LP-03) berjalan **paralel** dan **bukan
gerbang** — nilai pengguna (quick wins) tidak boleh tertahan menunggu fondasi
selesai (keputusan Fase 3 yang dipertahankan). Tetapi fondasi yang sudah ada
membuat gelombang berikutnya lebih cepat; karena itu LP-01/LP-02 dimulai lebih
awal meski skornya sedang.

---

## LP-01 — Lapisan HTTP bersama (F3-F-01) — 3,60

- **Masalah:** 4 `OkHttpClient` terpisah (Nusantara 15/20/25 dtk, Prayer 15/15/20,
  Area 15/15/20, AiClient 20/180/180 + call 300 dtk) dengan timeout dan retry
  yang berbeda; tanpa interceptor, logging terpusat, cache, atau pengecekan
  konektivitas (`ConnectivityManager` tidak dipakai di kode main — baseline §5.1).
- **Pekerjaan:** satu klien bersama + interceptor + logging + pemeriksaan koneksi;
  migrasi 4 klien **bertahap per klien, bukan big-bang**; wajib uji regresi 14
  tool IN_USE + 26 tool cloud.
- **Nilai:** perilaku jaringan konsisten, error lebih jelas; semua perbaikan
  berikut (retry/cache/rate-limit) cukup ditulis sekali. Skor total sedang (3,60)
  karena UV tidak langsung (4) dan TF 2 (besar) — tetapi ini fondasi terpenting
  di seluruh inisiatif.
- **Risiko:** sedang–tinggi (menyentuh semua tool API). **Mitigasi:** migrasi
  bertahap; tiap klien dimigrasikan + diuji regresi sebelum klien berikutnya.
- **Ketergantungan:** F-03 (retry), F-06 (throttle), F-09 (error mapping), H-05
  (batas respons) sebaiknya dibangun di atas lapisan ini — atau ditunda sampai
  lapisan ini ada, agar tidak ditulis 4× lalu divergen lagi.
- **Definition of done:** 4 klien lama bermigrasi; timeout/retry konsisten;
  logging terpusat; pemeriksaan konektivitas sebelum request; uji regresi 14 +
  26 tool hijau.
- **Pemilik fase:** Fase 6 (desain) → Fase 7/8/10 (implementasi bertahap).

## LP-02 — Cache respons API (F3-F-02 + F3-F-05 + F3-I-01) — 3,55

- **Masalah:** tidak satu pun klien mengonfigurasi `OkHttpClient.cache()`; tidak
  ada cache respons, TTL, atau invalidasi (baseline §5.2). Setiap buka layar =
  panggilan baru. Satu-satunya caching adalah di sisi server gateway (KV: geocode
  30 hari, kurs 12 jam, kamus 7 hari). Data statis (Qur'an, pahlawan, gunung,
  jadwal sholat) diunduh ulang tanpa alasan.
- **Pekerjaan:** tabel Room baru + Migration (baseline §6.1: migrasi wajib
  eksplisit) **atau** OkHttp `Cache` + `Cache-Control` bila provider mengirim
  header — dua jalur, putuskan di Fase 6. TTL per provider: Qur'an/pahlawan/
  gunung = panjang (statis); kurs = 12 jam (menyamai gateway); kamus = 7 hari
  (menyamai gateway); cuaca/gempa = pendek (menit–jam). F-05 (offline-cache
  data statis: sholat, Qur'an, daftar statis) adalah prioritas pertama di dalam
  proyek ini; I-01 adalah lensa kinerjanya (dilipat).
- **Nilai:** hemat kuota, lebih cepat, fondasi mode offline (satu-satunya "offline"
  yang jujur: tampilkan data cache dengan penanda "luring — data per {tanggal}").
- **Risiko:** sedang (data basi bila TTL salah). **Mitigasi:** TTL per provider +
  invalidasi manual + penanda kesegaran di UI (QW-11/G-03 — wajib menyertai).
- **Pekerjaan terkait yang TIDAK menunggu proyek ini:** C-06 (cache surah, 3,95)
  dan C-02 (fallback + cache sholat, 3,70) dapat dikerjakan lebih dulu sebagai
  cache per-fitur; LP-02 kemudian menyeragamkannya.
- **Definition of done:** cache aktif per provider dengan TTL terdokumentasi;
  penanda kesegaran tampil di UI; data statis tidak diunduh ulang; migrasi Room
  (bila dipakai) teruji.
- **Pemilik fase:** Fase 6 (desain) → Fase 8/10.

## LP-03 — Provider registry + health tracking + fallback otomatis (F3-F-04) — 3,30

- **Masalah:** keputusan kanonik vs fallback Fase 2 §10 (sekolah, Qur'an, kode
  pos, sholat, kurs, kamus, cuaca, terjemahan, geocode, lirik, F1, negara) saat
  ini hanya ada di dokumen — tidak ada di kode. Tidak ada yang mendeteksi
  provider mati (pola R1: 19/102 mati diam-diam) atau beralih otomatis.
- **Pekerjaan:** registry provider + pemeriksaan kesehatan berkala + pemilihan
  otomatis + status di UI/diagnostik; Room baru untuk riwayat kesehatan —
  Migration wajib.
- **Nilai:** tool yang "tiba-tiba mati" menjadi tool yang "beralih sendiri ke
  cadangan" — jawaban arsitektural atas risiko R1.
- **Risiko:** sedang–tinggi. **Peringatan direktif (dicatat Fase 3): jangan
  over-engineering** — registry sederhana per fungsi sudah cukup; jangan bangun
  "framework API" tanpa manfaat terukur. Skor terendah di antara fondasi (3,30)
  terutama karena MNT 2 (subsistem baru yang harus dipelihara) dan AQ 3.
- **Urutan:** **paling belakangan di antara fondasi** — setelah LP-01/LP-02 dan
  setelah fallback manual (Gelombang 0–2) terbukti bekerja. Registry mengotomasi
  apa yang sudah bekerja manual; ia bukan prasyarat fallback manual.
- **Definition of done:** tiap fungsi API punya kanonik + fallback tercatat di
  kode; health check berkala; fallback otomatis saat kanonik gagal; status
  terlihat di diagnostik (F-10).
- **Pemilik fase:** Fase 6 (desain — putuskan "sederhana saja" secara eksplisit).

## LP-04 — 4 tool berfungsi tanpa gateway (F3-C-07) — 3,75

- **Masalah:** CORE-11/12/13/14 memakai `ctx.aiOrFail()` — tanpa URL gateway yang
  dikonfigurasi pengguna, semuanya gagal dengan `ai_not_configured`. Padahal
  provider hulu keempatnya punya jalur langsung tanpa kunci yang sudah VERIFIED:
  Frankfurter (kurs), Free Dictionary (kamus), Open-Meteo (cuaca, dengan catatan
  komersial), LibreTranslate (terjemah, POST belum teruji). Pengguna baru yang
  belum menyiapkan gateway mendapat 4 tool mati, bukan 4 tool yang "berkurang".
- **Pekerjaan (bertahap — JANGAN sekaligus):**
  1. **Tahap 1 (tanpa prasyarat):** jalur langsung Frankfurter (QW-01) + Free
     Dictionary (QW-02) → CORE-13 dan CORE-14 berfungsi tanpa gateway.
  2. **Tahap 2 (sesudah K3 — uji POST lolos):** LibreTranslate langsung (E-15)
     → CORE-11 berfungsi tanpa gateway.
  3. **Tahap 3 (sesudah K1 — bila non-komersial):** Open-Meteo langsung (E-16)
     → CORE-12 berfungsi tanpa gateway. Bila K1 "ya" (monetisasi), tahap ini
     **batal** dan CORE-12 tetap via gateway/P2.
  4. Jalur Nominatim (E-08, 3,80) sebagai prasyarat geocode CORE-12 tanpa gateway.
- **Nilai:** perbaikan aktivasi (onboarding) terbesar di aplikasi — dari "4 tool
  mati" menjadi "4 tool berfungsi". UV 5, UX 5.
- **Risiko:** sedang — perubahan perilaku 4 tool sekaligus; wajib uji regresi
  Fase 13; risiko terbesar adalah inkonsistensi format respons gateway vs
  langsung. **Mitigasi:** penanda sumber di hasil ("via gateway" vs "langsung");
  tiap tahap diuji terpisah.
- **Definition of done:** tiap tahap lolos uji regresi; penanda sumber tampil;
  tidak ada tool yang gagal `ai_not_configured` bila fallback-nya tersedia.
- **Pemilik fase:** Fase 7 (tahap 1) → Fase 8/13 (tahap 2–3 sesudah keputusan).

## LP-05 — Uji route gateway ber-auth / utang verifikasi gateway (F3-C-05) — 3,85

- **Masalah:** gateway VERIFIED live **hanya** di `/v1/health`. Semua route
  ber-auth (`/v1/rates`, `/v1/weather`, `/v1/dictionary`, `/v1/geocode`,
  `/v1/translate`, `/v1/chat`, dst.) **tidak diuji** di Fase 2 karena butuh
  `POST /v1/install` yang menulis state ke Worker produksi. Artinya 26 tool
  cloud (CORE-02/03/04/10/11/12/13/14, IMG-13..21, PDF-17, AUD-27) berjalan di
  atas jalur yang **belum pernah dibuktikan ujung-ke-ujung** di inisiatif ini.
- **Pekerjaan:** pekerjaan pengujian, bukan fitur — alur install sungguhan +
  panggil tiap route + catat hasil. Pemilik: Fase 13/17.
- **Nilai:** menentukan apakah 26 tool cloud benar-benar bekerja atau hanya
  "terlihat terhubung". Skor 3,85 meremehkan kepentingannya (UX 2 karena tidak
  terlihat) — proyek ini adalah **prasyarat kepercayaan**, bukan antrean biasa.
- **Risiko:** sedang–tinggi — bila satu route gateway rusak, tool terkait gagal
  tanpa fallback; risiko ini tidak terlihat dari status "gateway live".
- **Prasyarat (K3):** izin pemilik untuk uji tulis ke Worker produksi.
- **Definition of done:** tiap route ber-auth terpanggil lewat alur install
  sungguhan dan hasilnya tercatat (lolos/gagal + bukti); bila ada route gagal,
  daftar perbaikannya diserahkan ke Fase 9.
- **Aturan:** jangan umumkan "26 tool cloud berfungsi" sebelum proyek ini selesai.

## LP-06 — Token instal AI dari DataStore plaintext → SecretBox (F3-H-01) — 3,45

- **Masalah:** token instal gateway disimpan **plaintext di DataStore biasa**
  (baseline §5.4; komentar kode menyebut disengaja karena dapat dicabut server).
  Bila perangkat di-root, token dapat diambil dan dipakai menyalahgunakan kuota
  gateway. Ini satu-satunya kredensial plaintext di aplikasi.
- **Pekerjaan:** sedang — pindah ke SecretBox (AES-256-GCM, kunci master
  AndroidKeyStore — yang sudah dipakai `CloudCredentialStore`); migrasi token
  lama + uji.
- **Nilai:** keamanan; tidak terlihat pengguna. Skor 3,45 meremehkan urgensi
  keamanan (UX 1, TF 3) — sebagai satu-satunya kredensial plaintext, proyek ini
  diprioritaskan di luar urutan skor.
- **Risiko:** sedang — migrasi kredensial; jangan sampai token hilang dan
  pengguna harus install ulang. **Mitigasi:** uji migrasi di Fase 13; migrasi
  bertahap dengan fallback baca token lama.
- **Definition of done:** token baru tersimpan di SecretBox; token lama
  termigrasi tanpa install ulang; uji migrasi hijau.
- **Pemilik fase:** Fase 11 (tinjau) → Fase 8/9 (implementasi + uji migrasi).

## LP-07 — Radio Internet (F3-A-09) — 3,65

- **Masalah:** grup AUDIO tidak punya sumber audio streaming. Radio internet
  (termasuk radio Indonesia) adalah konten audio harian yang tidak dimiliki aplikasi.
- **Bukti:** Radio Browser VERIFIED_WITH_LIMITATIONS (200, 5 stasiun teratas,
  6.156 B); tanpa kunci; dokumentasi menganjurkan pemilihan mirror via DNS —
  **jalur mirror tidak terkonfirmasi** (hanya host `www` yang teruji). Pemutar
  memakai ExoPlayer/Media3 yang sudah ada (tanpa dependency baru).
- **Pekerjaan:** sedang — daftar stasiun + pencarian + pemutar streaming
  ExoPlayer + favorit; tanpa download.
- **Nilai:** sedang–tinggi — radio adalah audio pasif harian; nilai naik bila
  stasiun Indonesia mudah ditemukan (filter negara — perlu uji Fase 6).
- **Risiko:** sedang — mirror/DNS belum terkonfirmasi (implementasi wajib memakai
  host yang teruji dulu + fallback mirror dicoba di Fase 13); stasiun dapat mati
  sewaktu-waktu (tampilkan error per-stasiun, bukan gagal total).
- **Prasyarat:** cek filter/negara Radio Browser (stasiun Indonesia) di Fase 6
  sebelum membangun pencarian negara.
- **Definition of done:** daftar + cari + putar stasiun berfungsi; favorit
  tersimpan; stasiun mati menampilkan error per-stasiun.
- **Pemilik fase:** Fase 7 (Gelombang 3).

## LP-08 — Radar Cuaca (F3-A-13 + F3-I-06) — 3,10 — ⛔ DITAHAN

- **Masalah:** CORE-12 hanya teks (suhu + kondisi). Radar (pergerakan hujan/awan)
  adalah informasi yang paling dicari saat hujan.
- **Bukti:** RainViewer VERIFIED_WITH_LIMITATIONS (200, daftar frame radar,
  818 B); atribusi wajib; gratis personal/edukasi/komunitas kecil; **bukan untuk
  aplikasi komersial bervolume tinggi**; tanpa SLA; cache di sisi klien
  disarankan. API mengembalikan URL tile (bukan gambar statis) — **butuh
  komponen peta/tile renderer; aplikasi saat ini tidak punya library peta**.
- **Pekerjaan:** besar — komponen tile/peta baru + cache tile (I-06 dilipat) +
  atribusi; tanpa itu, fitur tidak dapat ditampilkan dengan benar.
- **Nilai:** sedang–tinggi bila jadi — tetapi **jangan mulai sebelum keputusan
  komponen peta (K5) + komersial (K1) diambil**. Alternatif murah (tautkan
  sebagai "lihat radar" tanpa overlay) nilainya jauh lebih rendah dan tidak
  direkomendasikan sebagai pengganti.
- **Status Fase 4:** DITAHAN. Skor 3,10 mencerminkan TF 2 + MNT 2, bukan
  keraguan pada nilai radarnya.

## LP-09 — Data Penerbangan versi peta (F3-A-12) — 2,80 — ⛔ DITAHAN

- **Masalah:** tidak ada tool transportasi/aviasi.
- **Bukti:** OpenSky VERIFIED_WITH_LIMITATIONS (200, 2 state vector di atas
  Indonesia — GIA648, TNU156); anonim 400 kredit/hari, resolusi 10 detik,
  `/states/all` saja; riset/non-komersial; komersial wajib hubungi OpenSky;
  **selalu pakai bounding box**.
- **Pekerjaan:** versi daftar (tanpa peta) adalah sedang — daftar pesawat +
  posisi + ketinggian/kecepatan. Versi peta adalah besar dan **ditahan K5**.
- **Nilai:** rendah–sedang — niche aviasi; tanpa peta nilainya jauh di bawah
  pelacak penerbangan komersial. Versi daftar (2,80) **tidak direkomendasikan**
  sebagai proyek: kuota anonim 400/hari habis bila banyak pengguna tanpa akun,
  dan tampilannya terbatas. Bila K5 memutuskan ada komponen peta, nilai
  proyek ini naik dan dapat ditinjau ulang — bila tidak, tetap ditunda.
- **Status Fase 4:** DITAHAN (versi peta) / nilai rendah (versi daftar).

## LP-10 — Cuaca komersial: Open-Meteo → provider P2 berkunci (F3-D-01) — 1,80 — ⏸️ DITUNDA

- **Masalah:** CORE-12 memakai Open-Meteo via gateway. Open-Meteo adalah
  **non-komersial saja** (CC BY 4.0, <10.000/hari). Bila HariMu dimonetisasi
  (langganan/iklan), pemakaian Open-Meteo menjadi pelanggaran ketentuan —
  **blocker komersialisasi**.
- **Pekerjaan (bila dieksekusi):** besar — ganti provider + kunci via gateway + uji.
  Kandidat P2 (semua DOCUMENTATION_ONLY, butuh API key): OpenWeatherMap,
  WeatherAPI, AccuWeather, Meteosource, Meteoblue. Free-tier UNVERIFIED; 6 API
  P2 tidak diketahui skema HTTPS-nya — AccuWeather dan Meteoblue termasuk di
  antaranya, wajib verifikasi skema sebelum promosi apa pun.
- **Nilai:** tidak langsung bagi pengguna (kepatuhan + keberlanjutan); nilai
  bisnis: menentukan apakah CORE-12 boleh hidup dalam model monetisasi apa pun.
- **Status Fase 4:** DITUNDA sampai K1 (monetisasi "ya") + K2 (kunci P2
  didaftarkan). **Bukan rencana implementasi di fase ini.** Bila K1 "tidak",
  proyek ini batal permanen dan Open-Meteo tetap dipakai dengan guard + atribusi.

---

## Urutan proyek besar

1. **Mulai paralel lebih awal:** LP-01 (HTTP) + LP-02 (cache) + LP-06 (SecretBox)
   + LP-05 (uji gateway — Fase 13/17). QW-23/QW-24 (UA + atribusi) mendahului
   semuanya karena murah.
2. **Sesudah fondasi berjalan:** LP-04 tahap 1 (E-01/E-03 — tanpa prasyarat);
   LP-07 (radio) di Gelombang 3.
3. **Sesudah keputusan:** LP-04 tahap 2–3 (K3/K1), LP-08/LP-09 (K5 + K1),
   LP-10 (K1 "ya" + K2).
4. **Paling belakangan:** LP-03 (registry) — setelah fallback manual terbukti
   bekerja; desainnya diputuskan "sederhana saja" di Fase 6.

---

*Dokumen ini adalah hasil Fase 4 (Agent 4). Skor lengkap: `04-PRIORITY-SCORE.md`.*
