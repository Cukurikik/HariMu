# 01 — Matriks Kategori API × HariMu (Fase 1, Agent 1)

> **Status:** Analisis kategori dari katalog, 2026-12-01.
> **Sumber angka:** `_work/01-merged-inventory.json` (3.647 baris unik gabungan).
> **Peringatan:** relevansi ≠ ketersediaan. Kategori yang "relevan" tetap butuh verifikasi
> endpoint di Fase 2 sebelum dipakai.

## 1. Definisi tier relevansi

| Tier | Arti | Kriteria |
|---|---|---|
| **HIGH** | Cocok langsung dengan grup tool HariMu atau pola NUS yang terbukti | Ada tool existing di grup itu, atau data sejenis sudah dipakai (NUS-01..12, CORE-11..16), atau mengisi celah yang jelas |
| **MEDIUM** | Berpotensi, perlu penilaian produk | Fitur baru yang masuk akal untuk "pocket workshop", atau perbaikan/fallback untuk tool existing, tetapi nilai pengguna belum terbukti |
| **LOW** | Di luar cakupan aplikasi | Alat developer, layanan enterprise, atau data yang tidak berhubungan dengan pekerjaan pengguna di perangkat |

Grup tool HariMu (baseline `00-BASELINE.md` §3): CORE 16, VIDEO 30, AUDIO 28, IMAGE 47,
PDF 21, CONVERTER 28, NUSANTARA 12 — total 182 tool. Tool ber-API: 14 langsung (NUS-01..12,
CORE-15/16) + 26 via AI Gateway + 4 cloud connections.

## 2. Matriks lengkap (70 kategori)

Kolom: **Total** = baris unik gabungan; **NoAuth** = auth=none; **HTTPS✓** = https=yes;
**Tier** = relevansi; **Kesesuaian** = pemetaan ke HariMu; **Kand.** = jumlah kandidat
shortlist P0/P1/P2 dari kategori ini (lihat `01-API-QUALITY-ANALYSIS.md` §8).

### 2.1 Kategori global (54)

| Kategori | Total | NoAuth | HTTPS✓ | Tier | Kesesuaian HariMu | Kand. |
|---|---:|---:|---:|---|---|---|
| AI | 93 | 5 | 1 | HIGH | Gateway sudah pakai AI (TTS/gambar/STT/chat); API AI langsung hampir semua apiKey + 53 https=no — kualitas katalog terburuk | — |
| Machine Learning | 29 | 3 | 29 | HIGH | Sama dengan AI (OCR, klasifikasi gambar, NLP); 29/29 https=yes — tetapi ini baris kembar AI, nilai https-nya bertentangan (lihat §4) | — |
| Weather | 69 | 9 | 30 | HIGH | CORE-12 sudah ada (Open-Meteo via gateway). Fallback langsung + radar (RainViewer) | P0 1, P1 2, P2 5 |
| Geocoding | 194 | 45 | 94 | HIGH | Geocode gateway (Open-Meteo); NUS-03 wilayah; CORE-16 kode pos. Nominatim + REST Countries + BigDataCloud | P0 2, P1 2, P2 5 |
| Currency Exchange | 54 | 8 | 27 | HIGH | CORE-13 sudah ada (Frankfurter via gateway). Fallback langsung: Frankfurter, Currency-api, EuroRates | P0 3, P2 4 |
| Dictionaries | 23 | 5 | 12 | HIGH | CORE-14 sudah ada (dictionaryapi.dev via gateway). Fallback langsung: Free Dictionary, Wiktionary; KBBI dari katalog Indonesia | P0 1, P1 2, P2 4 |
| Text Analysis | 40 | 2 | 21 | HIGH | CORE-11 translate (LibreTranslate via gateway); LanguageTool = fitur baru (cek grammar) | P0 1, P1 1, P2 2 |
| News | 55 | 5 | 25 | HIGH | **Celah**: HariMu belum punya tool berita. Inshorts/Spaceflight = kandidat; berita Indonesia 4/7 mati (sweep) | P1 2, P2 4 |
| Books | 51 | 22 | 5 | HIGH | NUS-10 Al-Qur'an (Books). Quran Cloud/Quran-api = fallback — TETAPI katalog mencatat https=no (wajib verifikasi Fase 2) | P1-flag 2 |
| Music | 66 | 10 | 33 | HIGH | AUDIO: lirik (Lyrics.ovh), radio (Radio Browser), metadata (MusicBrainz, iTunes) — semua fitur baru | P1 3, P2 4 |
| Photography | 64 | 6 | 29 | HIGH | IMAGE: stok foto, hapus latar, thumbnail — sebagian besar apiKey (Pexels, Giphy) | P2 2 |
| Video | 107 | 31 | 47 | HIGH | VIDEO: metadata film/serial, quotes video — nilai hiburan, bukan alat kerja; prioritas rendah di tier HIGH | P2 3 |
| Documents & Productivity | 107 | 6 | 54 | HIGH | PDF/CONVERTER: konversi dokumen, PDF, OCR — hampir semua apiKey (CloudConvert dkk.) | P2 3 |
| Food & Drink | 52 | 14 | 24 | HIGH | **Celah**: resep & data pangan (Open Food Facts, TheMealDB). Resep Indonesia (Masak Apa) mati di sweep | P1 1, P2 4 |
| Government | 178 | 69 | 79 | HIGH | Pola NUS (data terbuka). Mayoritas pemerintah non-Indonesia — nilai langsung rendah, pola integrasinya yang berharga | — |
| Open Data | 80 | 21 | 37 | HIGH | Pola NUS; Wikipedia, arXiv, World Bank, Universities List | P0 1*, P1 1 |
| Sports & Fitness | 90 | 16 | 39 | HIGH | NUS-11 klasemen (azharimm). Ergast F1, OpenLigaDB, balldontlie = liga lain | P1 3, P2 1 |
| Calendar | 36 | 12 | 1 | HIGH | **Celah**: hari libur & penanggalan (Calendarific dkk. apiKey); jadwal sholat sudah CORE-15 | P2 3 |
| Science & Math | 65 | 30 | 31 | HIGH | Sunrise/Sunset (konteks sholat), USGS gempa (pelengkap NUS-01), NASA/SpaceX/World Bank | P0 1, P1 1 |
| Transportation | 142 | 33 | 59 | MEDIUM | OpenSky (penerbangan), transit kota-spesifik — nilai lokal rendah, kecuali pola fallback | P1 1 |
| Environment | 38 | 8 | 19 | HIGH | AQI (Air Quality Index) — pelengkap CORE-12 cuaca | P1 1, P2 3 |
| Health | 61 | 23 | 29 | MEDIUM | Data COVID kedaluwarsa (lihat exclusion E6); nutrisi/FDA = nilai menengah, data sensitif | — |
| Events | 6 | 0 | 3 | MEDIUM | Ticketmaster/SeatGeek — tiket, di luar cakupan workshop | — |
| Animals | 49 | 24 | 10 | MEDIUM | Konten ringan (fakta kucing/anjing) — murah, nilai rendah | P1-watch 3 |
| Anime | 48 | 17 | 9 | MEDIUM | Konten hiburan; NekosPro di-exclude (NSFW); Studio Ghibli/Waifu.pics nilai rendah | — |
| Art & Design | 55 | 16 | 4 | MEDIUM | Pixel Encounter (avatar) — lemah; 27/55 https=no | — |
| Entertainment | 36 | 17 | 19 | MEDIUM | Lelucon/kutipan — bundle konten ringan; FOAAS di-exclude (profanitas) | P1-watch 2 |
| Personality | 43 | 19 | 21 | MEDIUM | Kutipan/nasihat — bundle konten ringan (Advice Slip, Zen Quotes, Quotable) | P1-watch 4 |
| Games & Comics | 202 | 73 | 106 | MEDIUM | Kategori terbesar ke-2; Open Trivia = kuis (fitur baru); sisanya data game — nilai rendah untuk workshop | P1 1 |
| Podcasts | 11 | 1 | 4 | MEDIUM | AUDIO: pencarian podcast — pelengkap, belum ada kandidat bernama | — |
| Data Validation | 25 | 3 | 11 | MEDIUM | Validasi alamat/kode pos — pelengkap CORE-16 | — |
| URL Shorteners | 36 | 13 | 23 | MEDIUM | Utilitas berbagi tautan hasil — pelengkap cloud upload | — |
| Vehicle | 18 | 2 | 6 | LOW | NHTSA, harga kendaraan — lemah | — |
| Tracking | 17 | 3 | 8 | LOW | Lacak paket — utilitas lemah | — |
| Phone | 17 | 1 | 8 | MEDIUM | Spesifikasi HP (global) — versi Indonesia-nya mati di sweep | — |
| Finance | 149 | 12 | 67 | MEDIUM | Data saham/keuangan — tumpang tindih sebagian dengan CORE-13 (kurs); bukan inti | — |
| Cryptocurrency | 133 | 22 | 68 | MEDIUM | Harga kripto (CoinGecko dkk.) — fitur baru yang mungkin, bukan inti | — |
| Business | 66 | 8 | 8 | LOW | Data bisnis/B2B — di luar cakupan | — |
| Jobs | 48 | 5 | 20 | LOW | Lowongan kerja — di luar cakupan | — |
| Social | 92 | 9 | 43 | LOW | Data media sosial — di luar cakupan; sebagian scraper | — |
| Cloud Storage & File Sharing | 43 | 6 | 18 | MEDIUM | Berbagi berkas sekali pakai (File.io, Pantry) — pelengkap "bagikan hasil" | — (utilitas, lihat E8) |
| Blockchain | 33 | 8 | 2 | LOW | Data chain — di luar cakupan | — |
| Security | 86 | 16 | 41 | LOW | Perkakas keamanan/dev — bukan fitur pengguna | — |
| Email | 65 | 9 | 33 | LOW | Verifikasi/relay email — bukan fitur pengguna | — |
| Shopping | 39 | 0 | 19 | LOW | E-commerce — di luar cakupan; 0 no-auth | — |
| Development | 365 | 65 | 191 | LOW | Kategori terbesar; perkakas developer (QR, chart, JSON, IP) — beberapa berguna sebagai utilitas kecil (QR/Chart) tetapi bukan fitur pengguna | — (utilitas, lihat E8) |
| Continuous Integration | 14 | 1 | 5 | LOW | CI/dev — bukan fitur pengguna | — |
| Authentication & Authorization | 19 | 0 | 2 | LOW | Layanan auth — bukan fitur pengguna | — |
| Anti-Malware | 38 | 4 | 3 | LOW | Pemindai malware — bukan fitur pengguna | — |
| Patent | 8 | 2 | 4 | LOW | Data paten — bukan fitur pengguna | — |
| Programming | 19 | 5 | 9 | LOW | Kompetisi/konversi kode — bukan fitur pengguna | — |
| Open Source Projects | 20 | 9 | 9 | LOW | Data GitHub — bukan fitur pengguna (Datamuse pengecualian: mesin pencari kata) | P1 1 |
| Test Data | 49 | 22 | 25 | LOW | Data palsu untuk pengujian — hanya dukungan dev, bukan fitur | — |
| Book | 1 | 0 | 1 | LOW | Kategori sampah katalog (hanya AdoptAPet, salah klasifikasi) | — |
| All | 1 | 0 | 0 | LOW | Kategori sampah dari scrape AUTH (SniffCat) | — |

\* Wikipedia dihitung di Open Data (M-2575) sekaligus kandidat Indonesia (ID-018).

### 2.2 Kategori Indonesia (16 — dari `DATA_PUBLIC_API_INDONESIA_NONE.json`)

| Kategori | Total | NoAuth | Tier | Kesesuaian HariMu | Kand. |
|---|---|---|---|---|---|
| Agama Islam | 12 | 12 | HIGH | Inti NUS-religi: Qur'an (NUS-10), doa (NUS-06), sholat (CORE-15). 6 varian API Qur'an = duplikasi terbesar | P0 2, IN_USE 2 |
| Pendidikan | 13 | 13 | HIGH | Inti NUS-edukasi: sekolah (NUS-07), Sunda (NUS-08), TTS (NUS-09); KBBI ×4 semua UNPROVEN/DEAD | P0 1, IN_USE 3 |
| Lokasi | 12 | 12 | HIGH | Inti NUS-lokasi: wilayah (NUS-02/03), kode pos (CORE-16), gunung (NUS-05), pesantren (NUS-12) | P0 1, IN_USE 4 |
| Cuaca | 3 | 3 | HIGH | BMKG (NUS-01/02); 2 dari 3 entri DEAD/UNPROVEN | IN_USE 1 |
| Berita | 7 | 7 | MEDIUM | **Celah** berita Indonesia: 3 DEAD, 4 UNPROVEN — tidak ada kandidat siap | — |
| Hiburan | 21 | 21 | MEDIUM | Anime/game unofficial (risiko hak cipta) + LK21 (exclude); lirik lagu ada di kategori Musik | — |
| Utilitas | 7 | 7 | MEDIUM | Translasi (P0), bank, screenshot, tren — campuran | P0 1 |
| Buku | 3 | 3 | MEDIUM | Buku Indonesia + Bukuacak — keduanya UNPROVEN (README tanpa host) | — |
| Musik | 1 | 1 | HIGH | Hanya Lirik lagu — tetapi itu kandidat P0 | P0 1 |
| Kesehatan | 4 | 4 | MEDIUM | RS-bed ×2 UNPROVEN + COVID ×2 (1 DEAD, 1 ALIVE_UNUSED-kedaluwarsa) | — |
| Finansial | 4 | 4 | MEDIUM | Emas ×2 + OJK + Currency Exchange (azharimm, DEAD) — semua UNPROVEN/DEAD | — |
| Pemerintahan | 4 | 4 | MEDIUM | Bahasa daerah + batik — UNPROVEN | — |
| Kripto | 2 | 2 | LOW | Indodax (UNPROVEN) + Rekeningku (DEAD) | — |
| Serba Guna | 3 | 3 | LOW | Agregator generik (Akuari, Ryzumi UNPROVEN; KyioAPI DEAD) | — |
| Umum | 1 | 1 | LOW | Dayoff API — DEAD | — |
| Sosial Media | 5 | 5 | LOW | Scraper/ToS: Youtube unofficial, FB downloader, Twitter Trends, WhatsApp ×2 (NON_HOSTED) | — |

Catatan: kolom HTTPS untuk semua kategori Indonesia = 0, bukan karena http — katalog
Indonesia tidak mencatat field https sama sekali (UNVERIFIED, bukan "tidak https").

## 3. Kategori yang relevan tetapi belum dimiliki HariMu (celah)

| Celah | Kategori | Bukti | Kandidat |
|---|---|---|---|
| Berita (umum + Indonesia) | News, Berita | 0 tool berita; 55 global + 7 Indonesia | Inshorts News, Spaceflight News (P1); berita Indonesia: tidak ada kandidat siap (3 DEAD, 4 UNPROVEN) |
| Lirik lagu | Music, Musik | 0 tool lirik; AUDIO tidak punya lirik | Lirik lagu ID (P0), Lyrics.ovh (P1) |
| Radio / streaming audio | Music | 0 tool radio | Radio Browser (P1) |
| Resep & data pangan | Food & Drink | 0 tool resep/makanan | Open Food Facts (P1), TheMealDB (P2) |
| Kualitas udara | Environment | CORE-12 hanya cuaca; tidak ada AQI | Air Quality Index (P1), IQAir/OpenAQ (P2) |
| Matahari terbit/terbenam | Science & Math | Tidak ada; relevan dengan konteks sholat | Sunrise and Sunset (P0) |
| Data negara | Geocoding | NUS-03 hanya wilayah Indonesia | REST Countries (P0) |
| Kuis/trivia | Games & Comics | 0 tool kuis | Open Trivia (P1) |
| Kutipan & lelucon | Personality, Entertainment | 0 tool konten ringan | Quotes bundle, Jokes bundle (P1) |
| Tata bahasa | Text Analysis | 0 tool cek grammar | LanguageTool (P1) |
| Hari libur | Calendar | 0 tool kalender libur | Calendarific dkk. (P2, apiKey) |
| Data gempa global | Science & Math | NUS-01 hanya BMKG | USGS Earthquake (P1) |
| Metadata musik | Music | 0 tool info lagu/album | MusicBrainz, iTunes Search (P1) |
| Ensiklopedia | Open Data, Pendidikan | 0 tool ensiklopedia | Wikipedia (P0) |

## 4. Kategori yang sudah dimiliki HariMu (overlap — perbaikan / fallback)

| Kategori | Tool existing | Peluang |
|---|---|---|
| Weather | CORE-12 (Open-Meteo via gateway) | Fallback langsung Open-Meteo (P0) + RainViewer radar (P1); lisensi non-komersial Open-Meteo wajib diputuskan (baseline §5.4) |
| Geocoding | Gateway geocode (Open-Meteo); NUS-03; CORE-16 | Fallback Nominatim (P0); BigDataCloud (P1) |
| Currency Exchange | CORE-13 (Frankfurter via gateway) | Fallback langsung Frankfurter (P0), Currency-api (P0), EuroRates (P1) |
| Dictionaries | CORE-14 (dictionaryapi.dev via gateway) | Fallback langsung Free Dictionary (P0), Wiktionary (P1); KBBI Indonesia belum ada yang terbukti hidup |
| Text Analysis | CORE-11 (LibreTranslate via gateway) | Alternatif langsung LibreTranslate (P0); LanguageTool baru (P1) |
| Books (Qur'an) | NUS-10 (quran-api-id) | Fallback Alquran firebaseio (P0); Quran Cloud/Quran-api global (flag https=no — verifikasi) |
| Sports & Fitness | NUS-11 (football-standings azharimm) | Liga lain: Ergast F1, OpenLigaDB, balldontlie (P1) |
| Government / Open Data | NUS-01..05, NUS-12 | Pola integrasi yang sama untuk data terbuka lain; pemerintah non-ID nilai rendah |
| Music | AUD-27 STT (gateway) | Lirik/radio/metadata = ekspansi AUDIO yang nyata |
| Science & Math | — (parsial: kalkulator ada di CONVERTER) | Sunrise/Sunset, USGS, NASA (P0/P1) |

## 5. Kategori yang harus TIDAK dikejar sebagai fitur pengguna

| Kategori | Alasan |
|---|---|
| Development (365), Test Data (49), Continuous Integration (14), Programming (19) | Perkakas developer. Pengecualian kecil sebagai utilitas (QR code, QuickChart, Statically) dicatat di watchlist, bukan fitur utama |
| Authentication & Authorization (19), Anti-Malware (38), Security (86) | Layanan keamanan/auth — bukan fitur pengguna; sebagian butuh kredensial enterprise |
| Shopping (39), Jobs (48), Business (66), Social (92), Email (65) | Di luar identitas "pocket workshop"; 0–9 no-auth; sebagian besar apiKey/OAuth |
| Blockchain (33), Patent (8) | Di luar cakupan |
| Book (1), All (1) | Artefak katalog, bukan kategori nyata |

## 6. Temuan taksonomi

1. **Kategori global ≠ kategori Indonesia.** 16 kategori Indonesia (Agama Islam, Pendidikan,
   Hiburan, dst.) tidak ada padanannya di katalog global — pemetaan relevansi memakai dua
   taksonomi sekaligus. Fase 3 harus memakai taksonomi HariMu (grup tool), bukan taksonomi katalog.
2. **AI vs Machine Learning adalah satu populasi yang sama** (22 API terdaftar di keduanya;
   nilai https bertentangan pada 24 dari 29 grup tautan-sama — lihat
   `01-API-DUPLICATE-ANALYSIS.md` §3). Jangan hitung AI+ML sebagai 122 API berbeda.
3. **Kategori terbesar bukan yang paling relevan.** Development (365) dan Games & Comics (202)
   mendominasi jumlah, tetapi nilai fiturnya rendah; kategori HIGH yang paling padat kandidat
   justru Weather, Geocoding, Currency Exchange, Dictionaries — kecil tetapi bersih.
4. **Kategori Calendar menipu:** 36 entri tetapi hanya 1 HTTPS-yes dan 12 no-auth — hampir
   semua kalender/libur butuh apiKey. Jangan rencanakan fitur libur tanpa kunci.
5. **Books global (51) vs Qur'an:** hanya 3–4 entri Qur'an global; ekosistem Qur'an yang
   relevan justru di katalog Indonesia (12 entri Agama Islam).
