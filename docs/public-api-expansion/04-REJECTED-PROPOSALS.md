# 04 — Proposal yang Ditolak / Ditunda (Fase 4, Agent 4)

> **Status:** Selesai, 2026-12-01.
> **Sumber bukti:** `03-FEATURE-OPPORTUNITIES.md` §10 (daftar penolakan Fase 3),
> `02-API-VERIFICATION-RESULTS.json` (122 baris, 2026-12-01),
> `02-API-VERIFICATION-FAILURES.md`, `01-API-EXCLUSION-LIST.md`,
> `04-PRIORITY-SCORE.md` (skor berbobot — alasan skor dikutip per item).
> **Prinsip direktif:** "Jangan memaksakan setiap API jadi fitur." Daftar ini sama
> pentingnya dengan daftar prioritas. Menolak dengan alasan yang tercatat adalah
> keputusan — bukan kelalaian.
> **Lingkup:** analisis + dokumentasi saja. Tidak ada file aplikasi yang diubah.
> **Bahasa:** Indonesia (mengikuti repo).

## 0. Ringkasan

| Kelompok | Jumlah | Isi |
|---|---:|---|
| **A. Ditolak keras — jangan bangun** | 13 item + 1 kebijakan | Provider mati / tidak dapat dipakai / nilai tidak sebanding |
| **B. Ditunda — butuh kunci P2 / akun** | 18 kelompok (47 baris P2 + 4 AUTH_REQUIRED) | Hanya "butuh kunci — tunda", bukan rencana implementasi |
| **C. Ditunda — butuh keputusan / uji pemilik** | 9 proposal | Skor dicatat; implementasi dilarang sampai prasyarat dipenuhi |
| **D. Ditunda — nilai rendah / bukti belum cukup** | 6 proposal | Dapat dihidupkan bila bukti atau permintaan berubah |
| **E. Ditolak sebagai pekerjaan mandiri (dilipat)** | 11 pelipatan | Bukan penolakan — pekerjaannya ada di proposal lain |

---

## A. Ditolak keras — jangan bangun

### A.1 Provider mati / tidak dapat dipakai (status Fase 2: UNAVAILABLE / REJECTED / UNVERIFIED)

| API | Status Fase 2 | Alasan penolakan | Pengganti (bila ada) |
|---|---|---|---|
| Translasi azharimm | UNAVAILABLE | Endpoint nyata `api-translate.azharimm.site` tidak dapat dihubungi (HTTP 000, 2×) | CORE-11 (LibreTranslate via gateway) tetap satu-satunya jalur terjemahan |
| Ergast F1 | UNAVAILABLE | Layanan dimatikan akhir 2024; seluruh `/api/*` 404 permanen | Jolpica (F3-A-08, VERIFIED) |
| Inshorts News | UNAVAILABLE | Deployment Vercel dimatikan (402 `DEPLOYMENT_DISABLED`) | Tidak ada pengganti berita keyless — fitur berita tidak dapat dibangun (lihat B) |
| MetaWeather | UNAVAILABLE | Koneksi gagal (HTTP 000, 2×) — layanan mati | Open-Meteo / BMKG (keduanya hidup) |
| Quotable Quotes | UNAVAILABLE | `api.quotable.io` menutup koneksi (2×) | Zen Quotes / Advice Slip (F3-A-14) |
| Official Joke | UNAVAILABLE | 503 Server Error (2×) | JokeAPI (F3-A-14) |
| Songsterr | UNAVAILABLE | Endpoint publik dihapus (404) | Tidak ada pengganti (niche musisi) |
| SpaceX | UNAVAILABLE | Cloudflare 522, origin down (2×) | Berita: Spaceflight News (F3-A-16). Data peluncuran: tidak ada pengganti — **tunda sampai pulih**, uji ulang murah di fase berikut |
| Universities List | REJECTED | HTTPS gagal; HTTP-only | Tidak ada — cleartext dilarang (E1); uji ulang HTTPS murah (1 request) bila provider memperbaiki TLS |
| Indonesia Dictionary | UNVERIFIED | Provider tidak dapat diidentifikasi (halaman katalog hanya daftar kategori) | Tidak ada yang dapat diuji — bukan proposal |

**Catatan Fase 4:** penolakan A.1 bersifat final untuk fase ini. Uji ulang hanya
masuk akal untuk SpaceX (pulih — 1 request) dan Universities List (TLS diperbaiki
— 1 request); keduanya murah dan dicatat sebagai "tunda sampai pulih", bukan
"tolak permanen".

### A.2 Ditolak karena nilai tidak sebanding / bukti belum cukup

| Kandidat | Status Fase 2 | Skor Fase 4 | Alasan penolakan |
|---|---|---|---|
| **F3-E-14 EuroRates** sebagai fallback kurs | VERIFIED | 3,05 (UV 1) | Hanya pasangan EUR; dokumentasi minimal; batas/lisensi UNVERIFIED. Dua fallback kurs (Frankfurter + Currency-api) sudah cukup — nilai marjinal kecil. **Boleh di-skip.** |
| **Datamuse** (pencari kata) | VERIFIED_WITH_LIMITATIONS | — (tidak diproposalkan Fase 3) | **Tenggat kunci 2027-02-01** (~2 bulan): sesudah itu kunci wajib (100.000 req/hari/key). Membangun fitur yang mati dalam 2 bulan tanpa rencana kunci adalah investasi yang buruk. **Tolak sampai ada rencana kunci yang disetujui**; bila kunci didapat, nilainya menjadi sedang. |
| **US Weather (NWS)** | VERIFIED_WITH_LIMITATIONS | — | Cakupan **AS saja** — nilai rendah untuk pengguna Indonesia. |
| **FishWatch** | VERIFIED | — | Data spesies ikan NOAA (243 KB, seluruh spesies) — niche; nilai rendah untuk pengguna umum Indonesia. |
| **Juhe Air Quality Index** | AUTH_REQUIRED | 1,95 (F3-D-05) | Katalog mencatat `auth=none` secara salah; Juhe mewajibkan API key untuk semua interface; dokumentasi berbahasa Mandarin; registrasi berbelit; pemeriksa independen (getfreeapis, 2026-10-24) mencatat status failing. **Jangan pakai Juhe meski kunci tersedia.** Pengganti: OpenAQ / IQAir (P2, butuh kunci — lihat B). |
| **Grup tool baru** | — | — | Tidak ada grup baru yang dibenarkan (F3-G-01): semua fitur baru masuk CORE / NUSANTARA / AUDIO. |
| **Fitur berita (keyless)** | — | — | Tidak ada provider berita keyless yang hidup (Inshorts mati; P2 berkunci). Fitur berita **tidak dapat dibangun** di fase ini — bukan karena tidak diinginkan, melainkan karena tidak ada jalan yang sah. |

---

## B. Ditunda — butuh kunci / akun (bukan rencana implementasi)

Seluruh kelompok di bawah ini berstatus **DOCUMENTATION_ONLY** (halaman dokumentasi
katalog HTTP 200; endpoint tidak diuji; free-tier UNVERIFIED) atau **AUTH_REQUIRED**.
Fase 4 **tidak memprioritaskan satu pun sebagai implementasi** — skornya 1,80–1,95
(F3-D-01/D-04/D-05) justru karena REL/AQ 1: tidak ada bukti endpoint yang dapat
dipakai.

| API / Kelompok | Status Fase 2 | Yang dibutuhkan | Catatan Fase 4 |
|---|---|---|---|
| REST Countries | AUTH_REQUIRED | Akun gratis + Bearer key (v5) | Pengganti parsial: World Bank (F3-A-15, VERIFIED, 3,95) |
| balldontlie (NBA) | AUTH_REQUIRED | API key gratis (401 tanpa kunci) | Tidak ada pengganti statistik NBA di shortlist |
| NASA (APOD dkk.) | AUTH_REQUIRED | API key gratis (403 tanpa kunci) | Tidak ada pengganti sepadan |
| P2 Weather (OpenWeatherMap, WeatherAPI, AccuWeather, Meteosource, Meteoblue) | DOCUMENTATION_ONLY | API key; AccuWeather + Meteoblue wajib verifikasi skema HTTPS dulu (katalog null) | Relevan bila K1 (monetisasi) diputuskan "ya" |
| P2 Geocoding (Mapbox, TomTom, HERE Maps, GeoDB Cities, Bing Maps) | DOCUMENTATION_ONLY | API key; HERE Maps wajib verifikasi skema HTTPS dulu | — |
| P2 Currency (ExchangeRate-API, Currencylayer, Exchangerate.host, Exchange-Rate) | DOCUMENTATION_ONLY | API key | Tidak mendesak — Frankfurter + Currency-api sudah menutup kebutuhan tanpa kunci |
| P2 Dictionaries (WordsAPI, Merriam-Webster, Collins, Wordnik) | DOCUMENTATION_ONLY | API key | Tidak mendesak — Free Dictionary + Wiktionary sudah menutup kebutuhan tanpa kunci |
| P2 News (GNews, Currents, NewsData, NewsAPI.ai) | DOCUMENTATION_ONLY | API key | **Satu-satunya jalan fitur berita** (Inshorts mati) — prioritas pertama bila K2 diputuskan |
| P2 Music (Musixmatch, LastFm, TheAudioDB, AudD) | DOCUMENTATION_ONLY | API key | Tidak mendesak — lirik + metadata sudah tertutup tanpa kunci (A-02/A-10) |
| P2 Food (TheMealDB, TheCocktailDB, Spoonacular, Edamam) | DOCUMENTATION_ONLY | API key | Pelengkap Open Food Facts (resep/nutrisi terhitung) — nilai tambah, bukan kebutuhan |
| P2 Sports (API-FOOTBALL) | DOCUMENTATION_ONLY | API key (X-Mashape-Key) | Pelengkap NUS-11/OpenLigaDB |
| P2 Environment (IQAir, OpenAQ, BreezoMeter) | DOCUMENTATION_ONLY | API key | **Satu-satunya jalan fitur kualitas udara** (Juhe ditolak) — prioritas kedua bila K2 diputuskan |
| P2 Text (Detect Language, AI Translate text API) | DOCUMENTATION_ONLY | API key | Pelengkap LibreTranslate |
| P2 Photography (Pexels, Giphy) | DOCUMENTATION_ONLY | API key | Di luar tema tool HariMu — nilai rendah |
| P2 Video (OMDb, Mux, Shotstack) | DOCUMENTATION_ONLY | API key | Di luar tema — nilai rendah |
| P2 Documents (CloudConvert, Api2Convert, Cloudmersive) | DOCUMENTATION_ONLY | API key | Konverter dokumen cloud — duplikat sebagian dengan ConverterEngine lokal; nilai belum terbukti |
| P2 Calendar (Calendarific, Abstract Public Holidays = Holidays — 1 API, 2 baris) | DOCUMENTATION_ONLY | API key | Hari libur — nilai rendah untuk pengguna Indonesia (libur nasional sudah tercakup kalender sistem) |

**Bila K2 diputuskan (kunci didaftarkan), urutan pertimbangan pertama:**
1. P2 News — satu-satunya jalan fitur berita.
2. P2 Environment — satu-satunya jalan kualitas udara.
3. P2 Weather — hanya bila K1 "ya" (monetisasi).
4. Sisanya — hanya bila ada permintaan pengguna yang tercatat.

**Peringatan keamanan (F3-H-02):** kunci P2 **hanya** sebagai `wrangler secret` di
Worker atau kunci dari pengguna di SecretBox. Kunci tidak pernah di APK (Aturan 6
direktif).

---

## C. Ditunda — butuh keputusan / uji pemilik

Proposal-proposal ini **sudah diskoring** (skor menunjukkan nilai *bila* prasyarat
terpenuhi) tetapi **dilarang dijadwalkan sebagai implementasi** sampai prasyaratnya
dipenuhi. Fase 4 tidak memutuskan satu pun dari lima keputusan di bawah ini.

| Keputusan pemilik | Proposal tertahan (skor) | Prasyarat konkret | Bila prasyarat gagal |
|---|---|---|---|
| **K1 — Komersial Open-Meteo** (monetisasi ya/tidak) | F3-E-16 (4,10), F3-B-06 (4,05), F3-A-13 (3,10, sebagian), F3-A-10 (3,40, MusicBrainz non-komersial), F3-D-01 (1,80) | Keputusan ya/tidak + (bila "ya") pendaftaran kunci P2 cuaca | "Ya" → E-16/B-06 dilarang jalur langsung; D-01 diaktifkan. "Tidak" → E-16/B-06 boleh jalan dengan guard + atribusi |
| **K2 — Keputusan kunci P2** | Seluruh §B di atas (47 baris P2 + REST Countries + balldontlie + NASA) | Akun/kunci didaftarkan pemilik; integrasi hanya via gateway/SecretBox | Tanpa kunci, semua tetap "tunda" |
| **K3 — Uji POST + uji route gateway ber-auth** | F3-A-11 (2,80), F3-E-15 (2,80), F3-C-05 (3,85) + kepercayaan pada 26 tool cloud | Izin uji tulis ke Worker produksi; uji `POST /translate` LibreTranslate, `POST /v2/check` LanguageTool, dan tiap route gateway ber-auth lewat alur install sungguhan | Uji gagal → A-11/E-15 ditolak; C-05 menjadi daftar perbaikan gateway |
| **K4 — Penilaian hak cipta lirik (Fase 11)** | F3-A-02 (3,95) + E-12 + H-08 | Penilaian Fase 11 sebelum rilis | Tidak lolos → A-02 ditolak meski skor 3,95 |
| **K5 — Keputusan komponen peta** | F3-A-13 (3,10), F3-A-12 versi peta (2,80) | Library peta diputuskan (Fase 4/6/12) | Tidak ada peta → A-13 ditolak; A-12 tetap versi daftar (nilai rendah) |

---

## D. Ditunda — nilai rendah / bukti belum cukup

Dapat dihidupkan bila bukti baru atau permintaan pengguna berubah. Bukan penolakan
keras — tetapi tidak masuk antrean fase ini.

| Proposal | Skor | Alasan penundaan | Syarat menghidupkan |
|---|---|---|---|
| F3-A-16 Berita Antariksa (Spaceflight News) | 3,65 | Niche; nilai pengguna rendah (UV 2) | Permintaan pengguna tercatat; prioritas paling bawah di kategori A |
| F3-A-17 Elevasi (Open Topo Data) | 3,20 | Batas 1.000 call/hari ketat; nilai rendah (UV 2) | Digabung rute/pendakian (di luar cakupan v1) atau batas longgar |
| F3-A-12 Data Penerbangan versi daftar (OpenSky) | 2,80 | Kuota anonim 400/hari; tanpa peta nilai rendah | K5 memutuskan ada peta → tinjau ulang sebagai proyek besar |
| F3-E-07 firebaseio → NUS-10 (fallback ke-3) | 3,25 | Data tertua; Firebase milik perseorangan; nilai hanya saat darurat | Dua fallback Qur'an terbukti tidak cukup |
| F3-E-09 BigDataCloud reverse-geocode | 3,15 | Batas/lisensi UNVERIFIED; nilai mandiri kecil | Fase 11 menilai batas/lisensi; Nominatim terbukti tidak cukup |
| F3-arXiv (makalah riset) | — | Niche peneliti; Atom XML; nilai rendah untuk pengguna umum | Permintaan pengguna tercatat |

---

## E. Ditolak sebagai pekerjaan mandiri — dilipat ke proposal lain

Ini **bukan penolakan substansi**: pekerjaannya tetap ada, hanya dicatat sekali
agar tidak dijadwalkan dua kali. Skor masing-masing tetap ada di
`04-PRIORITY-SCORE.md` untuk transparansi katalog 89.

| Proposal | Dilipat ke | Alasan |
|---|---|---|
| F3-I-02 Paging CORE-16 | F3-C-03 | Lensa kinerja atas perbaikan yang sama |
| F3-I-01 Cache sebagai efisiensi | F3-F-02 | Lensa kinerja atas arsitektur yang sama |
| F3-I-05 Rate-limit/backoff | F3-F-06 | Lensa kinerja atas throttle yang sama |
| F3-H-04 UA identifikasi wajib | F3-F-07 | Lensa keamanan atas pekerjaan yang sama |
| F3-G-09 Diagnostik provider (UX) | F3-F-10 | Lensa UX atas layar yang sama |
| F3-D-03 Migrasi URL Currency-api | F3-E-02 | Dilakukan saat E-02 dibangun |
| F3-E-12 Lyrics.ovh | F3-A-02 | Fallback adalah bagian fitur lirik |
| F3-H-08 Hak cipta lirik | F3-A-02 | Atribusi adalah bagian fitur lirik (prasyarat K4) |
| F3-E-13 statically/lakuapik | F3-C-02 | Cadangan luring adalah bagian C-02 |
| F3-I-06 Cache tile radar | F3-A-13 | Cache tile adalah bagian komponen radar |
| F3-D-02 Ergast → Jolpica | F3-A-08 | Keputusan provider saja; tanpa pekerjaan terpisah |

---

## F. Yang tidak boleh terjadi (pengingat dari Fase 2/3)

1. **Jangan membangun di atas Ergast** (mati permanen) — pakai Jolpica.
2. **Jangan memakai Quotable / Official Joke** (mati) di F3-A-14 — pakai 6
   provider VERIFIED yang tercatat.
3. **Jangan memakai Juhe AQI** meski kunci tersedia (failing, dok. Mandarin,
   registrasi berbelit).
4. **Jangan menambah pengecualian cleartext** untuk Universities List.
5. **Jangan memakai Open-Meteo langsung bila monetisasi** (K1 belum diputuskan).
6. **Jangan memakai Currency-api URL lama** bila E-02 dibangun (repo bermigrasi
   ke `exchange-api`; F3-D-03).
7. **Jangan memakai Frankfurter v1 untuk fitur baru** tanpa memeriksa v2
   (B-01: time-series v2 belum diuji — uji dulu, jangan bangun dulu).
8. **Jangan memakai Open Food Facts v2** (deprecated) — integrasi baru wajib v3.
9. **Jangan memakai REST Countries v1–v4** (dimatikan; v5 butuh kunci).
10. **Jangan mengklaim "berita" sebagai fitur yang tinggal dibangun** — tidak ada
    provider berita keyless yang hidup.

---

*Dokumen ini adalah hasil Fase 4 (Agent 4). Skor lengkap: `04-PRIORITY-SCORE.md`.*
