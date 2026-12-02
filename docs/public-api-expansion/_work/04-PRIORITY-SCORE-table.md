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
