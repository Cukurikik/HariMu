# 01 — Analisis Kualitas API (Fase 1, Agent 1)

> **Status:** Analisis kualitas katalog + shortlist kandidat, 2026-12-01.
> **Sumber:** `_work/01-merged-inventory.json` (3.647 baris), `docs/PUBLIC_API_STATUS.md`
> (sapuan 2026-11-26), `00-BASELINE.md` §4–§5 (provider existing + lisensi).
> **Aturan emas:** tidak ada kandidat di dokumen ini yang dinyatakan "bisa dipakai" — semua
> berstatus **UNVERIFIED** untuk operasional sampai Fase 2 memeriksa endpoint nyata.

## 1. Kualitas data autentikasi

| Ukuran | Nilai |
|---|---|
| Baris gabungan | 3.647 |
| Auth diketahui (merged MAIN+AUTH) | 2.977 (81,6%) |
| Auth TIDAK diketahui | **670 (18,4%)** — seluruhnya sisa `publicapis.dev` |
| auth=none | 877 (775 global + 102 Indonesia) |
| auth=apiKey (varian `apiKey`/`API Key`) | 1.767 |
| auth=OAuth | 311 |
| auth lain (X-Mashape-Key, `Yes`, `API Key + Bearer Token`, User-Agent, Bearer Token, `None, API Key`) | 22 | |

### 1.1 Dari 1.703 null menjadi 670 unknown

`DATA_PUBLIC_API.json` mencatat 1.703 entri `publicapis.dev` dengan `auth/https/cors = null`
(metadata file sendiri menjelaskan: halaman listing tidak menampilkan info itu). File AUTH
(2026-11-26) men-scrape 1.705 halaman resource dan menemukan 1.036 di antaranya ber-auth —
sehingga setelah digabung, yang tetap tidak diketahui tinggal **670**. Ketiganya:

- 670 baris itu **bukan** "tanpa auth". Mereka adalah halaman yang tidak ter-scrape sebagai
  ber-auth — bisa tanpa auth, bisa ber-auth, bisa sudah mati. Fase 2 harus memeriksa
  satu per satu bila ada yang masuk shortlist dari populasi ini (saat ini: tidak ada —
  shortlist P0/P1 hanya memakai entri yang auth-nya diketahui dari katalog).
- Nilai auth di katalog juga tidak konsisten antar sumber: contoh `OpenStreetMap` tercatat
  OAuth di `publicapi.dev` (itu API utama OSM — benar butuh OAuth), sementara `Nominatim`
  (layanan geocode OSM yang terpisah) tercatat none. Katalog tidak membedakan keduanya
  dengan jelas — Fase 2 harus memisahkan berdasarkan endpoint, bukan nama.

### 1.2 Varian nilai auth (masalah normalisasi)

Nilai mentah yang muncul: `apiKey`, `API Key`, `apikey`, `OAuth`, `X-Mashape-Key`, `Yes`,
`Bearer Token`, `API Key, Bearer Token`, `User-Agent`, `None, API Key`, `none`, `null`.
Artinya: (a) `apiKey` vs `API Key` vs `apikey` adalah nilai yang sama dari dua situs;
(b) `Yes` (4 entri) tidak menjelaskan jenis auth; (c) `None, API Key` (1 entri) ambigu
(sebagian endpoint tanpa kunci, sebagian berkunci). Semua varian dinormalisasi di inventory
(`auth_merged`), tetapi ambiguitas `Yes`/`None, API Key` tetap ditandai untuk Fase 2.

## 2. Kualitas data HTTPS

| Ukuran | Nilai |
|---|---|
| HTTPS = yes | 1.525 (41,8%) |
| HTTPS = no | **314 (8,6%)** — tidak dapat dipakai langsung (lihat §2.1) |
| HTTPS tidak diketahui | **1.808 (49,6%)** — 670 residual + 1.036 AUTH-publicapis.dev + 102 Indonesia |

### 2.1 HTTPS = no (314) — konsekuensi Android

`network_security_config.xml` HariMu melarang cleartext global (kecuali localhost/emulator).
Akibatnya 314 API ini **tidak dapat dipanggil langsung** dari APK tanpa pengecualian domain
— dan pengecualian cleartext untuk API pihak ketiga tidak boleh ditambahkan (keputusan
keamanan; lihat `01-API-EXCLUSION-LIST.md` E1). Dari 314 itu, 145 juga auth=none — kombinasi
paling menipu ("gratis dan tanpa kunci, tetapi http").

Distribusi https=no per kategori (12 besar): AI 53, Business 29, Art & Design 27, Books 23,
Animals 20, Anti-Malware 19, Anime 19, Calendar 18, Blockchain 16, Transportation 14,
Government 9, Authentication & Authorization 8.

**Dua pengecualian yang wajib diverifikasi ulang di Fase 2 (bukan langsung dipakai):**
Quran Cloud (M-3429) dan Quran-api (M-3430) tercatat `https=no` di snapshot `publicapi.dev`,
padahal keduanya adalah API Qur'an global yang relevan. Mengingat inkonsistensi field https
yang terbukti di §2.2, nilai ini dicurigai sebagai **data katalog kedaluwarsa/salah** —
Fase 2 harus memeriksa skema endpoint aslinya sebelum memutuskan. Keduanya TIDAK masuk P0;
masuk "flagged-verify" (§8.5).

### 2.2 Inkonsistensi https antar baris kembar (24 dari 29 grup)

Untuk 24 dari 29 grup tautan-sama, nilai https berbeda antar baris kembar — polanya
sistematis: baris AI `https=no`, baris Machine Learning `https=yes` untuk API yang sama
(mis. OpenAI M-1767 vs M-2021). Kesimpulan: **field https snapshot `publicapi.dev` tidak
dapat dipercaya untuk kategori AI**, dan kemungkinan mengandung galat serupa di kategori
lain yang tidak punya pasangan kembar untuk membuktikannya. Fase 2 harus memverifikasi
skema endpoint dari dokumentasi asli untuk SETIAP kandidat, tanpa kecuali.

### 2.3 HTTPS tidak diketahui (1.808)

- 1.036 baris AUTH `publicapis.dev`: file AUTH tidak membawa field https sama sekali
  (semua null) — scrape hanya mengambil auth/cors.
- 670 baris residual: tidak ada info apa pun.
- 102 baris Indonesia: katalog tidak punya field https; tetapi sapuan 2026-11-26 memakai
  GET https dan mencatat status 200 untuk yang hidup — untuk 12 IN_USE + 7 CANDIDATE,
  https terbukti pada tanggal sapuan (bukan jaminan hari ini).

## 3. CORS — tidak relevan untuk Android native, tetap dicatat

| CORS (merged) | Jumlah |
|---|---|
| yes | 1.051 |
| no | 1.284 |
| tidak diketahui / `unknown` | 1.312 |

CORS adalah kebijakan browser (origin header). Aplikasi Android native (OkHttp) tidak
mengirim origin dan tidak diblokir CORS. Nilai cors hanya relevan bila API dipanggil dari
WebView — HariMu tidak memanggil API data dari WebView. Karena itu **cors=no bukan alasan
exclude**; dicatat apa adanya untuk kelengkapan dan untuk berjaga bila suatu integrasi
nantinya memakai WebView.

## 4. Lisensi, free-tier, rate limit — tidak ada di katalog

**Fakta paling penting bagian ini:** tidak satu pun dari 3 katalog berisi field lisensi,
free-tier, rate limit, atau ketentuan penggunaan. Yang ada hanya sinyal lemah di deskripsi:

| Sinyal deskripsi | Jumlah baris |
|---|---|
| "free tier" / "free plan" / "freemium" | 19 |
| "rate limit" | 8 |
| "paid" / "subscription" / "pricing" / "paywall" | 14 (sebagian false positive, mis. "pricing" pada ShopSavvy/Stripe) |
| "sign up" / "register" / "create account" | 11 |
| "API key required" / "requires API key" | 3 |
| "self-host" | 4 |

Konsekuensinya untuk shortlist:

- **Status free-tier semua kandidat = UNVERIFIED**, kecuali dinyatakan lain dari dokumen repo.
- **Rate limit semua kandidat = UNVERIFIED** (angka "No Rate Limits" pada deskripsi
  Currency-api adalah klaim katalog, bukan fakta terverifikasi).
- **Lisensi semua kandidat = UNVERIFIED**, dengan SATU pengecualian yang bersumber dari repo:
  **Open-Meteo — CC BY 4.0, non-komersial saja, <10.000/hari** (`docs/LICENSES.md`,
  dikutip `00-BASELINE.md` §5.4). Ini adalah **blocker komersialisasi CORE-12** bila HariMu
  dimonetisasi — keputusan harus diambil Fase 4/11 sebelum Open-Meteo dipakai langsung.
- Frankfurter: gratis termasuk komersial (baseline §5.4) — satu-satunya status lisensi
  positif lain yang bersumber dari repo.
- Atribusi: sebagian besar provider komunitas (BMKG, emsifa, sekolah, dsb.) adalah data
  publik tanpa SLA; atribusi sudah ditampilkan di ringkasan hasil tool NUS (baseline §5.4).
  Kandidat baru wajib mencantumkan atribusi yang sama.

## 5. Kualitas katalog Indonesia + kesegaran sapuan

Sapuan `PUBLIC_API_STATUS.md` (2026-11-26, GET read-only, batas 25 detik, paralel 10):

| Bucket | Jumlah | Kualitas |
|---|---|---|
| IN_USE | 12 | Endpoint teruji 200 pada 2026-11-26; dipakai tool NUS-01..12 + CORE-16 |
| CANDIDATE | 7 | Endpoint teruji 200 + JSON berisi data pada 2026-11-26 |
| ALIVE_UNUSED | 11 | Hidup tetapi tidak dipakai (duplikat / di luar tema / kedaluwarsa / sebagian rusak) |
| UNPROVEN | 48 | Dokumentasi hidup, endpoint tidak terbukti — 47% katalog Indonesia |
| DEAD | 19 | Mati pada 2026-11-26 (402/403/404/500/DNS) |
| NON_HOSTED | 5 | Bukan API (library/wrapper/token Meta) |

**Risiko kesegaran:** 5 hari sudah berlalu sejak sapuan; deployment Vercel komunitas dapat
dimatikan sewaktu-waktu (4 kasus `DEPLOYMENT_NOT_FOUND` + 4 `DEPLOYMENT_DISABLED` sudah
tercatat). **Fase 2 wajib menyapu ulang 19 entri (12 IN_USE + 7 CANDIDATE) sebelum
keputusan apa pun** — status 2026-11-26 bukan jaminan hari ini. Pola yang sama berlaku
untuk kandidat global: katalog global bertanggal 2026-11-25/26, tanpa sapuan endpoint
sama sekali.

## 6. Self-hosting

- Global: hanya 4 baris menyebut "self-host" di deskripsi (2 API unik: PayUs-as-a-Service —
  self-hostable; Proxmox VE API — API dari server self-hosted). Keduanya di-exclude (E5).
- Indonesia: sebagian besar dari 48 UNPROVEN adalah proyek README-only yang **harus
  di-self-host** atau tidak menyebut host sama sekali (mis. KBBI Daring/Luring, Bahasa Daerah,
  Batik Indonesia, rs-bed, Quran JSON). Self-hosting bukan arsitektur HariMu (tidak ada
  server sendiri kecuali AI Gateway Cloudflare) — entri ini tidak dapat dipakai langsung.
- LibreTranslate dapat di-self-host tetapi TIDAK HARUS — instansi publik `libretranslate.de`
  dipakai gateway; kandidat P0 memakai instansi publik, bukan self-host.

## 7. Kesesuaian Android (penilaian katalog-level)

| Syarat Android | Penilaian |
|---|---|
| HTTPS wajib | Hanya 1.525/3.647 baris yang terbukti https=yes; 314 terbukti http (exclude); 1.808 unknown (verifikasi Fase 2) |
| Tanpa kunci di APK (Aturan 6) | Hanya 877 baris auth=none yang layak integrasi langsung; 1.767 apiKey + 311 OAuth butuh gateway atau kunci dari pengguna (P2) |
| REST + JSON | Katalog tidak mencatat format respons — diasumsikan JSON (standar katalog publicapis); Fase 2 harus mengonfirmasi per kandidat |
| Tanpa SDK khusus | Tidak ada kandidat yang membutuhkan SDK native (semua REST) — berdasarkan deskripsi katalog; konfirmasi Fase 2 |
| Izin | Tidak ada kandidat yang butuh izin baru (INTERNET sudah ada); geocoding/foto tidak butuh lokasi bila memakai input manual |
| Ukuran APK | Tidak ada kandidat yang menambah dependency (OkHttp + kotlinx-serialization sudah ada) — kecuali bila Fase 6 memutuskan sebaliknya |
| Offline | Hanya 1 kandidat yang mendukung cache offline (Jadwal Sholat statically — JSON statis); sisanya butuh jaringan (sesuai arsitektur: tidak ada cache API saat ini, baseline §5.2) |
| Privasi | Kandidat tanpa-auth tidak mengirim identitas pengguna; yang mengirim input pengguna (teks terjemahan, kata kamus, lokasi) harus dicatat di Fase 11 |

## 8. Shortlist kandidat

Metode seleksi (dapat diaudit dari `_work/01-merged-inventory.json`):
**P0** = auth=none (katalog) + https=yes (katalog) + tier HIGH + mengisi celah / memperbaiki
atau menggantikan provider existing / fallback — ATAU kandidat Indonesia yang endpoint-nya
sudah teruji 200 pada sapuan 2026-11-26. **P1** = kriteria yang sama dengan nilai fitur
baru yang jelas tetapi prioritas lebih rendah. **P2** = auth=apiKey + tier HIGH + free-tier
UNVERIFIED (verifikasi hanya setelah P0/P1). Semua status operasional = UNVERIFIED kecuali
dinyatakan "teruji 2026-11-26" untuk kandidat Indonesia.

**Jumlah shortlist: P0 = 15, P1 = 22, P1-watchlist = 18, flagged-verify = 2, P2 = 47 nama
dalam 14 kategori.** Total kandidat bernama: 104.

### 8.1 Prioritas P0 — verifikasi pertama di Fase 2 (15 kandidat)

#### I-P0-1 — API Data Sekolah Seluruh Indonesia (ID-007)
- **Kategori:** Pendidikan | **Auth:** none | **HTTPS/CORS:** tidak tercatat di katalog (?)
- **Deskripsi (katalog):** "API Data Sekolah Seluruh Indonesia"
- **Endpoint/dokumentasi:** `sekolah.devapi.id/sekolah?nama=madani` — teruji 200, respons `data[]` sekolah negeri/swasta (sapuan 2026-11-26). Dokumentasi: github.com/ikhsan-rfl/api-sekolah.
- **Kebutuhan API key:** tidak ada. **Free-tier:** UNVERIFIED (tanpa kunci; tanpa SLA). **Rate limit:** UNVERIFIED. **Lisensi:** UNVERIFIED.
- **Status operasional:** teruji hidup 2026-11-26; wajib sapu ulang Fase 2.
- **Kompatibilitas Android:** REST+JSON; pola NUS-07 sudah ada (paging manual 5/halaman).
- **Potensi HariMu:** pengganti/fallback NUS-07 (API Data Sekolah Indonesia, vercel.app). **Overlap:** penuh dengan NUS-07 — pilih SATU provider kanonik (Fase 4), jangan dua.
- **Risiko reliabilitas:** host komunitas tanpa SLA; duplikat fungsi. **Risiko privasi:** rendah (pencarian nama sekolah).
- **Kesulitan integrasi:** Rendah. **Rekomendasi:** verifikasi ulang, lalu putuskan kanonik vs NUS-07.

#### I-P0-2 — Lirik lagu (ID-080)
- **Kategori:** Musik | **Auth:** none | **HTTPS/CORS:** ?
- **Deskripsi (katalog):** "Lirik lagu"
- **Endpoint/dokumentasi:** `song-lyrics-api-azharimm.vercel.app/search?q=...` — teruji 200 (`songId`, artist, songTitle, URL lirik); detail `/lyrics/{songId}` (sapuan 2026-11-26).
- **Kebutuhan API key:** tidak ada. **Free-tier / rate limit / lisensi:** UNVERIFIED.
- **Status operasional:** teruji hidup 2026-11-26; wajib sapu ulang Fase 2.
- **Kompatibilitas Android:** REST+JSON; cocok dengan grup AUDIO.
- **Potensi HariMu:** FITUR BARU — lirik lagu (AUDIO belum punya). **Overlap:** tidak ada tool lirik.
- **Risiko reliabilitas:** TINGGI relatif — provider azharimm; 4 deployment azharimm lain tercatat mati (`DEPLOYMENT_NOT_FOUND`: KBBI, Spesifikasi HP, Currency Exchange, Google Trends). **Risiko privasi:** rendah (judul lagu). **Risiko konten:** lirik lagu berhak cipta — tampilkan sebagai kutipan dengan atribusi; Fase 11 menilai.
- **Kesulitan integrasi:** Rendah. **Rekomendasi:** P0 dengan catatan risiko provider; pertimbangkan Lyrics.ovh (P1) sebagai pembanding di Fase 2.

#### I-P0-3 — Alquran ID / bachors (ID-054)
- **Kategori:** Agama Islam | **Auth:** none | **HTTPS/CORS:** ?
- **Deskripsi (katalog):** "Alquran ID"
- **Endpoint/dokumentasi:** `al-quran-8d642.firebaseio.com/data.json` — teruji 200; 114 surah: arti, asma, audio, jumlah ayat (sapuan 2026-11-26).
- **Kebutuhan API key:** tidak ada. **Free-tier / rate limit / lisensi:** UNVERIFIED.
- **Status operasional:** teruji hidup 2026-11-26; wajib sapu ulang Fase 2.
- **Kompatibilitas Android:** JSON Firebase; cocok dengan NUS-10.
- **Potensi HariMu:** fallback NUS-10 (quran-api-id). **Overlap:** penuh dengan NUS-10; data lebih tua (catatan sapuan).
- **Risiko reliabilitas:** Firebase Realtime DB publik milik perseorangan; format data tua. **Risiko privasi:** rendah.
- **Kesulitan integrasi:** Rendah. **Rekomendasi:** verifikasi; jadikan fallback, bukan pengganti (data NUS-10 lebih baru).

#### I-P0-4 — Jadwal Sholat / lakuapik (ID-059)
- **Kategori:** Agama Islam | **Auth:** none | **HTTPS/CORS:** ?
- **Deskripsi (katalog):** "Jadwal Sholat"
- **Endpoint/dokumentasi:** `cdn.statically.io/gh/lakuapik/jadwalsholatorg/master/adzan/semarang/2026/11.json` — teruji 200; jadwal harian per kota per tahun (sapuan 2026-11-26).
- **Kebutuhan API key:** tidak ada. **Free-tier / rate limit / lisensi:** UNVERIFIED.
- **Status operasional:** teruji hidup 2026-11-26; wajib sapu ulang Fase 2.
- **Kompatibilitas Android:** JSON statis per kota/tahun; cocok dengan CORE-15.
- **Potensi HariMu:** fallback CORE-15 (api.myquran.com) + **satu-satunya kandidat yang mendukung cache offline** (file JSON statis dapat diunduh dan disimpan — baseline §5.3 mencatatnya sebagai kandidat cadangan luring).
- **Overlap:** penuh dengan CORE-15. **Risiko reliabilitas:** data statis per tahun (perlu file tahun berjalan); cakupan kota mengikuti isi repo GitHub. **Risiko privasi:** rendah.
- **Kesulitan integrasi:** Rendah–Sedang (perlu mapping kota + cache file). **Rekomendasi:** P0; nilai tambah terbesar adalah offline-cache.

#### I-P0-5 — Kode Pos / vanmason (ID-071)
- **Kategori:** Lokasi | **Auth:** none | **HTTPS/CORS:** ?
- **Deskripsi (katalog):** "Kode Pos"
- **Endpoint/dokumentasi:** `nbc.vanmason.web.id/service/kodepos/42173` — teruji 200; kelurahan + kecamatan per kode pos (sapuan 2026-11-26).
- **Kebutuhan API key:** tidak ada. **Free-tier / rate limit / lisensi:** UNVERIFIED.
- **Status operasional:** teruji hidup 2026-11-26; wajib sapu ulang Fase 2.
- **Kompatibilitas Android:** REST+JSON; cocok dengan CORE-16.
- **Potensi HariMu:** fallback CORE-16 (alamat.thecloudalert.com). **Overlap:** penuh dengan CORE-16; dua "Kode Pos" lain mati/sebagian (ID-070 ALIVE_UNUSED, ID-072 DEAD).
- **Risiko reliabilitas:** host perseorangan (web.id), tanpa SLA. **Risiko privasi:** rendah (kode pos).
- **Kesulitan integrasi:** Rendah. **Rekomendasi:** verifikasi; jadikan fallback CORE-16.

#### I-P0-6 — Translasi / azharimm (ID-099)
- **Kategori:** Utilitas | **Auth:** none | **HTTPS/CORS:** ?
- **Deskripsi (katalog):** "Translasi"
- **Endpoint/dokumentasi:** `api-translate-azharimm.vercel.app/` — teruji 200; terjemahan id/en (sapuan 2026-11-26).
- **Kebutuhan API key:** tidak ada. **Free-tier / rate limit / lisensi:** UNVERIFIED.
- **Status operasional:** teruji hidup 2026-11-26; wajib sapu ulang Fase 2.
- **Kompatibilitas Android:** REST; cocok dengan CORE-11.
- **Potensi HariMu:** alternatif CORE-11 (LibreTranslate via gateway). **Overlap:** penuh dengan CORE-11; nilai marjinal RENDAH (aplikasi sudah dwibahasa id/en).
- **Risiko reliabilitas:** Vercel azharimm (lihat I-P0-2). **Risiko privasi:** sedang — teks pengguna dikirim ke pihak ketiga.
- **Kesulitan integrasi:** Rendah. **Rekomendasi:** P0 urutan terakhir; verifikasi hanya bila CORE-11 butuh alternatif.

#### I-P0-7 — Wikipedia API (ID-018)
- **Kategori:** Pendidikan | **Auth:** none | **HTTPS/CORS:** ?
- **Deskripsi (katalog):** "Wikipedia API"
- **Endpoint/dokumentasi:** `www.mediawiki.org/wiki/API:Tutorial` — teruji 200 (sapuan 2026-11-26); pencarian & ringkasan artikel.
- **Kebutuhan API key:** tidak ada. **Free-tier / rate limit / lisensi:** UNVERIFIED (konten CC BY-SA — atribusi wajib; Fase 11).
- **Status operasional:** teruji hidup 2026-11-26; wajib sapu ulang Fase 2.
- **Kompatibilitas Android:** REST+JSON (MediaWiki API); cocok dengan grup CORE/NUSANTARA.
- **Potensi HariMu:** FITUR BARU — ensiklopedia (pencarian + ringkasan artikel). **Overlap:** tidak ada.
- **Risiko reliabilitas:** rendah (Wikimedia). **Risiko privasi:** rendah (kata kunci pencarian).
- **Kesulitan integrasi:** Sedang (pencarian + ringkasan + atribusi + batas respons). **Rekomendasi:** P0.

#### G-P0-1 — Open-Meteo (M-2143)
- **Kategori:** Weather | **Auth:** none | **HTTPS:** yes | **CORS:** yes
- **Deskripsi (katalog):** "Global weather forecast API for non-commercial use."
- **Endpoint/dokumentasi:** tautan katalog `publicapi.dev` (bukan endpoint); endpoint asli tidak ada di katalog — Fase 2 harus mengambil dari dokumentasi provider.
- **Kebutuhan API key:** tidak ada. **Free-tier:** non-komersial saja (deskripsi katalog + `docs/LICENSES.md`). **Rate limit:** UNVERIFIED.
- **Lisensi:** CC BY 4.0, non-komersial, <10.000/hari (baseline §5.4) — **blocker komersialisasi CORE-12** bila HariMu dimonetisasi; putuskan di Fase 4/11.
- **Status operasional:** UNVERIFIED (katalog saja; sudah dipakai gateway — tetapi gateway belum terverifikasi ter-deploy, baseline §4.2).
- **Kompatibilitas Android:** REST+JSON; pola CORE-12 sudah ada.
- **Potensi HariMu:** pemakaian langsung CORE-12 tanpa gateway (fallback/penyederhanaan). **Overlap:** penuh dengan CORE-12.
- **Risiko reliabilitas:** tanpa SLA; batas harian. **Risiko privasi:** rendah (koordinat).
- **Kesulitan integrasi:** Rendah. **Rekomendasi:** P0 dengan catatan lisensi — jangan implementasi sebelum keputusan komersial.

#### G-P0-2 — Frankfurter (M-3282)
- **Kategori:** Currency Exchange | **Auth:** none | **HTTPS:** yes | **CORS:** yes
- **Deskripsi (katalog):** "Exchange rates, currency conversion and time series."
- **Endpoint/dokumentasi:** tautan katalog (bukan endpoint); Fase 2 mengambil dari dokumentasi provider.
- **Kebutuhan API key:** tidak ada. **Free-tier:** gratis termasuk komersial (baseline §5.4). **Rate limit:** UNVERIFIED. **Lisensi:** UNVERIFIED (selain catatan gratis-komersial).
- **Status operasional:** UNVERIFIED (katalog saja; sudah dipakai gateway).
- **Kompatibilitas Android:** REST+JSON; pola CORE-13 sudah ada.
- **Potensi HariMu:** fallback langsung CORE-13. **Overlap:** penuh dengan CORE-13.
- **Risiko reliabilitas:** rendah. **Risiko privasi:** rendah.
- **Kesulitan integrasi:** Rendah. **Rekomendasi:** P0 — kandidat fallback paling bersih.

#### G-P0-3 — Currency-api (M-3291)
- **Kategori:** Currency Exchange | **Auth:** none | **HTTPS:** yes | **CORS:** yes
- **Deskripsi (katalog):** "Free Currency Exchange Rates API with 150+ Currencies & No Rate Limits." (klaim katalog — BUKAN fakta terverifikasi)
- **Endpoint/dokumentasi:** tautan katalog (bukan endpoint); Fase 2 mengambil dari dokumentasi provider.
- **Kebutuhan API key:** tidak ada. **Free-tier / rate limit / lisensi:** UNVERIFIED (klaim "No Rate Limits" wajib dibuktikan).
- **Status operasional:** UNVERIFIED.
- **Kompatibilitas Android:** REST+JSON; pola CORE-13 sudah ada.
- **Potensi HariMu:** alternatif kurs CORE-13 (150+ mata uang). **Overlap:** penuh dengan CORE-13.
- **Risiko reliabilitas:** kesegaran data tidak diketahui (distribusi data UNVERIFIED). **Risiko privasi:** rendah.
- **Kesulitan integrasi:** Rendah. **Rekomendasi:** P0; Fase 2 harus membuktikan kesegaran data sebelum dipakai.

#### G-P0-4 — Free Dictionary (M-3149)
- **Kategori:** Dictionaries | **Auth:** none | **HTTPS:** yes | **CORS:** no (tidak relevan untuk Android native)
- **Deskripsi (katalog):** "Definitions, phonetics, pronounciations, parts of speech, examples, synonyms."
- **Endpoint/dokumentasi:** tautan katalog (bukan endpoint); Fase 2 mengambil dari dokumentasi provider.
- **Kebutuhan API key:** tidak ada. **Free-tier / rate limit / lisensi:** UNVERIFIED.
- **Status operasional:** UNVERIFIED (katalog saja; sudah dipakai gateway sebagai dictionaryapi.dev).
- **Kompatibilitas Android:** REST+JSON; pola CORE-14 sudah ada.
- **Potensi HariMu:** fallback langsung CORE-14. **Overlap:** penuh dengan CORE-14.
- **Risiko reliabilitas:** rendah. **Risiko privasi:** rendah (kata yang dicari).
- **Kesulitan integrasi:** Rendah. **Rekomendasi:** P0.

#### G-P0-5 — LibreTranslate (M-2308)
- **Kategori:** Text Analysis | **Auth:** none | **HTTPS:** yes | **CORS:** no (tidak relevan untuk Android native)
- **Deskripsi (katalog):** "Translation tool with 17 available languages."
- **Endpoint/dokumentasi:** tautan katalog (bukan endpoint); Fase 2 mengambil dari dokumentasi provider.
- **Kebutuhan API key:** tidak ada (instansi publik). **Free-tier / rate limit / lisensi:** UNVERIFIED.
- **Status operasional:** UNVERIFIED (katalog saja; sudah dipakai gateway di libretranslate.de).
- **Kompatibilitas Android:** REST+JSON; pola CORE-11 sudah ada.
- **Potensi HariMu:** alternatif langsung CORE-11 tanpa gateway. **Overlap:** penuh dengan CORE-11.
- **Risiko reliabilitas:** instansi publik dapat berubah kebijakan/rate limit tanpa pemberitahuan. **Risiko privasi:** sedang — teks pengguna dikirim ke pihak ketiga.
- **Kesulitan integrasi:** Rendah. **Rekomendasi:** P0.

#### G-P0-6 — Nominatim (M-2843)
- **Kategori:** Geocoding | **Auth:** none | **HTTPS:** yes | **CORS:** yes
- **Deskripsi (katalog):** "Provides worldwide forward / reverse geocoding."
- **Endpoint/dokumentasi:** tautan katalog (bukan endpoint); Fase 2 mengambil dari dokumentasi provider (OpenStreetMap).
- **Kebutuhan API key:** tidak ada. **Free-tier / rate limit / lisensi:** UNVERIFIED — provider menerbitkan usage policy (atribusi + batas penggunaan); Fase 2 wajib membacanya dan Fase 11 menilai kepatuhan.
- **Status operasional:** UNVERIFIED.
- **Kompatibilitas Android:** REST+JSON; cocok dengan geocode gateway + NUS-03.
- **Potensi HariMu:** fallback geocode gateway. **Overlap:** sebagian dengan geocode gateway.
- **Risiko reliabilitas:** pelanggar usage policy dapat diblokir. **Risiko privasi:** sedang (koordinat/alamat pengguna).
- **Kesulitan integrasi:** Rendah. **Rekomendasi:** P0 dengan catatan usage policy.

#### G-P0-7 — REST Countries (M-2830)
- **Kategori:** Geocoding | **Auth:** none | **HTTPS:** yes | **CORS:** yes
- **Deskripsi (katalog):** "Get information about countries via a RESTful API."
- **Endpoint/dokumentasi:** tautan katalog (bukan endpoint); Fase 2 mengambil dari dokumentasi provider.
- **Kebutuhan API key:** tidak ada. **Free-tier / rate limit / lisensi:** UNVERIFIED.
- **Status operasional:** UNVERIFIED.
- **Kompatibilitas Android:** REST+JSON; cocok dengan pola NUS-03 (data wilayah).
- **Potensi HariMu:** FITUR BARU — data negara (pelengkap wilayah Indonesia). **Overlap:** tidak ada (NUS-03 hanya Indonesia).
- **Risiko reliabilitas:** rendah. **Risiko privasi:** rendah.
- **Kesulitan integrasi:** Rendah. **Rekomendasi:** P0.

#### G-P0-8 — Sunrise and Sunset (M-2475)
- **Kategori:** Science & Math | **Auth:** none | **HTTPS:** yes | **CORS:** no (tidak relevan untuk Android native)
- **Deskripsi (katalog):** "Sunset and sunrise times for a given latitude and longitude."
- **Endpoint/dokumentasi:** tautan katalog (bukan endpoint); Fase 2 mengambil dari dokumentasi provider.
- **Kebutuhan API key:** tidak ada. **Free-tier / rate limit / lisensi:** UNVERIFIED.
- **Status operasional:** UNVERIFIED.
- **Kompatibilitas Android:** REST+JSON; cocok dengan konteks CORE-15 (sholat).
- **Potensi HariMu:** FITUR BARU — waktu terbit/terbenam matahari. **Overlap:** tidak ada.
- **Risiko reliabilitas:** rendah. **Risiko privasi:** rendah (koordinat).
- **Kesulitan integrasi:** Rendah. **Rekomendasi:** P0.

### 8.2 Prioritas P1 — fitur baru / perbaikan (22 kandidat)

Semua: auth=none (katalog), https=yes (katalog), status operasional UNVERIFIED, free-tier /
rate limit / lisensi UNVERIFIED, endpoint asli tidak ada di katalog (Fase 2). CORS=no
tidak menghalangi Android native.

| # | Nama (UID) | Kategori | Deskripsi katalog | Potensi HariMu |
|---|---|---|---|---|
| P1-1 | Wiktionary (M-3142) | Dictionaries | Collaborative dictionary data | Fallback kamus CORE-14 |
| P1-2 | LanguageTool (M-1980) | Text Analysis | Style and Grammar Checker for 25+ Languages | BARU: cek grammar/tata bahasa |
| P1-3 | Lyrics.ovh (M-2643) | Music | Simple API to retrieve the lyrics of a song | BARU: lirik (bandingkan I-P0-2 di Fase 2) |
| P1-4 | Radio Browser (M-2636) | Music | List of internet radio stations | BARU: radio internet (AUDIO) |
| P1-5 | MusicBrainz (M-2641) | Music | Music | BARU: metadata musik |
| P1-6 | Open Trivia (M-2933) | Games & Comics | Trivia Questions | BARU: kuis/trivia |
| P1-7 | Open Food Facts (M-3009) | Food & Drink | Food Products Database | BARU: data produk pangan |
| P1-8 | USGS Earthquake Hazards Program (M-2472) | Science & Math | Earthquakes data real-time | Pelengkap NUS-01 (gempa global) |
| P1-9 | Air Quality Index (M-1839) | Environment | Real-time air quality data including AQI and pollutant concentrations for worldwide locations | BARU: kualitas udara (pelengkap CORE-12) |
| P1-10 | Open Topo Data (M-2840) | Geocoding | Elevation and ocean depth for a latitude and longitude | BARU: elevasi/kedalaman |
| P1-11 | EuroRates (M-1813) | Currency Exchange | Exchange rates for EUR pairs, historical and real-time data | Fallback CORE-13 (pasangan EUR) |
| P1-12 | Ergast F1 (M-2369) | Sports & Fitness | F1 data from the beginning of the world championships in 1950 | BARU: data F1 |
| P1-13 | OpenLigaDB (M-2357) | Sports & Fitness | Crowd sourced sports league results | BARU: hasil liga (pelengkap NUS-11) |
| P1-14 | balldontlie (M-2374) | Sports & Fitness | Balldontlie provides access to stats data from the NBA | BARU: statistik NBA |
| P1-15 | Inshorts News (M-2620) | News | Provides news from inshorts | BARU: berita |
| P1-16 | BigDataCloud's Free API (M-2032) | Geocoding | Get free client-side reverse geocoding API and Client Info API. No account creation and API key required | Fallback geocode (tanpa akun) |
| P1-17 | US Weather (M-2135) | Weather | US National Weather Service | Cuaca AS saja — cakupan terbatas, nilai rendah di Indonesia |
| P1-18 | RainViewer (M-2138) | Weather | Radar data collected from different websites across the Internet | BARU: radar cuaca |
| P1-19 | Indonesia Dictionary (M-3148) | Dictionaries | Indonesia dictionary many words | BARU: kamus Indonesia (alternatif KBBI — verifikasi isi!) |
| P1-20 | Datamuse (M-2571) | Open Source Projects | Word-finding query engine | BARU: pencari kata (sinonim/rima) |
| P1-21 | OpenSky Network (M-2270) | Transportation | Free real-time ADS-B aviation data | BARU: data penerbangan |
| P1-22 | Universities List (M-2580) | Open Data | University names, countries and domains | BARU: daftar universitas |

### 8.3 P1-watchlist — nilai rendah atau butuh verifikasi ekstra (18 kandidat)

Satu baris per kandidat; semua auth=none + https=yes (katalog), UNVERIFIED operasional.

| Nama (UID) | Kategori | Catatan |
|---|---|---|
| NASA (M-2487) | Science & Math | Data + citra NASA; katalog mencatat none — verifikasi apakah kunci diperlukan untuk endpoint tertentu |
| SpaceX (M-2476) | Science & Math | Data perusahaan/peluncuran; nilai hiburan-edukasi |
| World Bank (M-2470) | Science & Math | Data dunia; nilai edukasi, bukan alat harian |
| arXiv (M-2498) | Science & Math | Makalah riset; nilai rendah untuk pengguna umum |
| Advice Slip (M-2560) | Personality | Nasihat acak — bundle konten ringan |
| Zen Quotes (M-2538) | Personality | Kutipan Zen — bundle konten ringan |
| Quotable Quotes (M-2547) | Personality | Kutipan open source — bundle konten ringan |
| JokeAPI (M-2056 / M-2945) | Entertainment / Games & Comics | Lelucon multi-format — bundle; hindari kategori "Dark" |
| Official Joke (M-2054) | Entertainment | Lelucon acak/programming — bundle |
| icanhazdadjoke (M-2553) | Personality | Dad jokes — bundle |
| Cat Facts (M-3540) | Animals | Fakta kucing — bundle |
| Dog Facts (M-3537) | Animals | Fakta anjing — bundle |
| FishWatch (M-3534) | Animals | Info spesies ikan — bundle edukasi |
| Songsterr (M-2633) | Music | Tab/chord gitar — nilai niche (musisi) |
| iTunes Search (M-2649) | Music | Metadata produk Apple — pelengkap MusicBrainz |
| Spaceflight News (M-2613) | News | Berita penerbangan antariksa — niche |
| City Bikes (M-2372) | Sports & Fitness | Sepeda kota dunia — cakupan Indonesia tidak diketahui |
| MetaWeather (M-2148) | Weather | Deskripsi katalog hanya "Weather" — **status hidup sangat meragukan**; Fase 2 harus memeriksa dulu sebelum pertimbangan apa pun; jangan asumsikan hidup |

### 8.4 Prioritas P2 — butuh API key, free-tier UNVERIFIED (34 nama, 13 kategori)

Verifikasi hanya setelah P0/P1. Integrasi kunci API **tidak boleh** di APK langsung (Aturan 6):
opsinya gateway (server-side secret) atau kunci dari pengguna (SecretBox). Daftar ini BUKAN
rekomendasi — hanya populasi yang layak dipertimbangkan Fase 2.

| Kategori | Kandidat apiKey (https=yes, katalog) |
|---|---|
| Weather | OpenWeatherMap (M-2140), WeatherAPI (M-2133), AccuWeather, Meteosource, Meteoblue |
| Geocoding | Mapbox (M-2846), TomTom (M-2824), HERE Maps, GeoDB Cities, Bing Maps |
| Currency Exchange | ExchangeRate-API (M-3285), Currencylayer (M-3289), Exchangerate.host, Exchange-Rate |
| Dictionaries | WordsAPI (M-3140; juga A-1036), Merriam-Webster (M-3146), Collins, Wordnik |
| News | GNews, Currents, NewsData, NewsAPI.ai |
| Music | Musixmatch, LastFm, TheAudioDB, AudD |
| Food & Drink | TheMealDB (M-3000), TheCocktailDB (M-3001), Spoonacular, Edamam |
| Sports & Fitness | API-FOOTBALL |
| Environment | IQAir (M-3077), OpenAQ, BreezoMeter |
| Text Analysis | Detect Language, AI Translate text API |
| Photography | Pexels, Giphy |
| Video | Open Movie Database (OMDb), Mux, Shotstack |
| Documents & Productivity | CloudConvert, Api2Convert, Cloudmersive Document and Data Conversion |
| Calendar | Calendarific, Abstract Public Holidays, Holidays |

Catatan: Aladhan (jadwal sholat global) dan Oxford Dictionaries **tidak ada di katalog**
— bila Fase 3 menginginkannya, harus dicari di luar katalog (bukan temuan Fase 1).

### 8.5 Flagged-verify — jangan pakai sebelum Fase 2 memeriksa (2 kandidat)

| Nama (UID) | Masalah |
|---|---|
| Quran Cloud (M-3429) | Katalog mencatat auth=none TETAPI https=no. Kemungkinan data katalog kedaluwarsa (endpoint asli diduga https). Fase 2 harus memeriksa skema endpoint asli; bila benar http → exclude permanen (E1). |
| Quran-api (M-3430) | Sama: auth=none, https=no. 90+ bahasa, 400+ terjemahan (klaim deskripsi). Perlakuan sama dengan Quran Cloud. |

## 9. Yang harus diverifikasi Fase 2 untuk setiap kandidat (checklist)

1. Endpoint asli (path + method + parameter) dari dokumentasi provider — bukan dari katalog.
2. Respons nyata atas permintaan read-only (status, format, contoh isi).
3. Skema endpoint (https?) — terutama untuk Quran Cloud/Quran-api dan kategori AI.
4. Kebutuhan auth yang sebenarnya (apakah "none" di katalog benar-benar tanpa kunci).
5. Free-tier / batas penggunaan / rate limit dari dokumentasi atau ketentuan provider.
6. Lisensi data + ketentuan penggunaan (komersial? atribusi? redistribusi?).
7. Kesegaran data (khususnya: Currency-api, Open Disease/COVID, berita, harga).
8. Usage policy (khususnya Nominatim; juga Wikipedia/CC BY-SA).
9. Keputusan komersial Open-Meteo (non-komersial) sebelum implementasi langsung.
10. Perilaku error (4xx/5xx/429) dan format error.

## 10. Asumsi dan batasan Fase 1

1. **Asumsi:** field katalog `publicapi.dev` dianggap lebih dapat dipercaya daripada
   `publicapis.dev` bila keduanya bertentangan (karena field-nya lengkap). Asumsi ini
   melemah setelah temuan §2.2 — Fase 2 tidak boleh mengandalkannya.
2. **Asumsi:** deskripsi katalog cukup untuk menilai relevansi kategori. Deskripsi pendek
   (sering 1 kalimat) berarti penilaian relevansi bersifat awal; Fase 3 dapat mengubahnya.
3. **Batasan:** tidak ada panggilan endpoint yang dilakukan di Fase 1 — semua status
   operasional berasal dari katalog atau sapuan 2026-11-26 (Indonesia saja).
4. **Batasan:** lisensi/free-tier/rate-limit tidak dapat ditentukan dari katalog; semua
   UNVERIFIED kecuali dua catatan repo (Open-Meteo, Frankfurter).
5. **Batasan:** katalog global tidak berisi API Indonesia kecuali Indodax — seluruh
   ekosistem API lokal hanya tercakup katalog Indonesia (102 entri).
6. **Batasan:** analisis duplikat memakai nama ternormalisasi; API berbeda yang kebetulan
   bernama sama (dan sebaliknya) hanya dapat dipisahkan definitif oleh endpoint asli
   (Fase 2).
