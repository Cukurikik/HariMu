# 03 — Peluang Fitur (Fase 3, Agent 3)

> **Status:** Analisis peluang selesai, 2026-12-01.
> **Sumber bukti:** `02-API-VERIFICATION.md` + `02-API-VERIFICATION-RESULTS.json`
> (verifikasi 2026-12-01, 122 baris), `00-BASELINE.md` (kode repo, commit `4d6995f`),
> `01-API-QUALITY-ANALYSIS.md` (shortlist Fase 1).
> **Aturan emas Fase 3:** setiap proposal di dokumen ini memakai status verifikasi Fase 2,
> BUKAN klaim katalog. 6 titik katalog terbukti salah di Fase 2 (`https=no` salah untuk
> Quran Cloud + Quran-api; `auth=none` salah untuk REST Countries, balldontlie, Juhe AQI,
> NASA; Ergast tercatat hidup padahal mati).
> **Lingkup:** analisis + dokumentasi saja. Tidak ada file aplikasi yang diubah.
> **Bahasa:** Indonesia (mengikuti repo).

## 0. Cara membaca dokumen ini

- Setiap proposal memakai format tetap: **Masalah/Peluang — Provider/API (status Fase 2 +
  batasan) — Ukuran — Risiko — Nilai bagi pengguna**.
- **Ukuran:** kecil (1 tool + 1 repository + 1 layar, tanpa Room baru, tanpa dependency baru),
  sedang (beberapa layar/state, atau Room baru, atau streaming/playback), besar (arsitektur
  lintas tool atau komponen UI baru yang berat, mis. peta).
- **Risiko:** rendah / sedang / tinggi, dengan penyebab konkret (bukan "umum").
- **Nilai:** nilai nyata bagi pengguna HariMu (mayoritas pengguna Indonesia), bukan nilai
  karena "API-nya ada".
- Proposal memakai ID `F3-<Kategori>-<nomor>` (mis. `F3-A-01`). Dokumen kategori
  (`03-EXISTING-FEATURE-IMPROVEMENTS.md` dst.) memuat teks proposal yang sama verbatim
  untuk kategorinya; dokumen ini adalah katalog kanonik.
- **Yang tidak ada di sini sengaja:** daftar penolakan ada di §10; ringkasan prioritas ada di
  `03-FEATURE-PRIORITY.md` (untuk Fase 4).

## 0.1 Peta existing yang dipakai sebagai pembanding

| Grup | Jumlah tool | Tool ber-API (existing) | Celah yang relevan |
|---|---|---|---|
| CORE | 16 | CORE-11 Translate, CORE-12 Weather, CORE-13 Kurs, CORE-14 Kamus (semua via gateway); CORE-15 Sholat, CORE-16 Kode Pos (REST langsung) | Tidak ada ensiklopedia, kuis, atau konten ringan |
| NUSANTARA | 12 | NUS-01..12 (semua REST langsung, semua VERIFIED hidup 2026-12-01) | Gempa global, liga luar, F1, data negara |
| AUDIO | 28 | AUD-27 STT (cloud) | Tidak ada lirik, radio, metadata musik |
| VIDEO | 30 | — | Tidak ada radar/peta (butuh komponen baru) |
| IMAGE | 47 | — | Tidak ada info produk pangan (barcode) |
| PDF | 21 | PDF-17 (cloud) | — |
| CONVERTER | 28 | — | — |

**Fakta arsitektur yang membatasi semua proposal** (baseline §5, terverifikasi dari kode):

- **Tidak ada lapisan HTTP bersama:** 4 `OkHttpClient` terpisah (Nusantara, Prayer, Area,
  AI Gateway), tanpa interceptor, logging terpusat, cache, atau pengecekan konektivitas.
- **Tidak ada cache dan tidak ada retry** di Nusantara/Prayer/Area (AiClient punya retry
  maks 2×). Setiap buka layar = panggilan baru.
- **Tidak ada mode offline** untuk tool API mana pun.
- **Gateway sudah VERIFIED live** (`harimu-ai-gateway.njirlah.workers.dev/v1/health`, 200),
  tetapi route ber-auth (`/v1/rates`, `/v1/weather`, `/v1/dictionary`, `/v1/geocode`,
  `/v1/translate`, `/v1/chat`, dst.) **tidak diuji fungsional** di Fase 2 (butuh
  `POST /v1/install` yang menulis state ke Worker produksi — ditolak di Fase 2).
- **26 tool cloud mati total bila gateway belum dikonfigurasi** (`ai_not_configured`) —
  termasuk CORE-11/12/13/14 yang provider hulunya punya jalur langsung tanpa kunci.
- **Tidak ada dependency baru yang dibutuhkan** oleh proposal kategori A–E: semua REST+JSON
  via OkHttp + kotlinx-serialization yang sudah ada (kecuali arXiv yang memakai
  `XmlPullParser` bawaan Android — tanpa dependency baru).

---

# A. NEW FEATURES — Fitur yang belum ada di HariMu

## F3-A-01 — Ensiklopedia Wikipedia (pencarian + ringkasan artikel)

- **Masalah/Peluang:** HariMu tidak punya satu pun tool pengetahuan umum. Pengguna Indonesia
  yang ingin penjelasan cepat tentang tokoh, tempat, atau istilah harus keluar aplikasi.
  Wikipedia Bahasa Indonesia adalah sumber ensiklopedia terbesar berbahasa Indonesia.
- **Provider/API:** Wikipedia API (`id.wikipedia.org/w/api.php`, MediaWiki API) —
  **VERIFIED** (200, hasil pencarian "Jakarta", 519 B, 2026-12-01). Batasan: **User-Agent
  deskriptif wajib** (tanpa itu bisa diblokir tanpa pemberitahuan); error `ratelimited` bila
  dibatasi; cache hasil disarankan. Konten CC BY-SA (atribusi wajib). Versi Inggris
  (`en.wikipedia.org`) sebagai fallback bahasa.
- **Ukuran:** sedang (pencarian + layar artikel ringkasan + atribusi + cache hasil).
- **Risiko:** rendah (Wikimedia — provider paling stabil di shortlist; satu-satunya risiko
  adalah pelanggaran etiquette UA bila implementasi memakai UA default — diatasi F3-F-07).
- **Nilai bagi pengguna:** tinggi — pengetahuan umum berbahasa Indonesia, gratis, tanpa
  kunci, tanpa batas keras; mengisi celah grup CORE/NUSANTARA yang paling jelas.

## F3-A-02 — Lirik Lagu (cari + tampilkan lirik)

- **Masalah/Peluang:** Grup AUDIO (28 tool) tidak punya satu pun tool lirik. Pengguna yang
  mengedit/mendengarkan lagu tidak bisa melihat lirik di dalam aplikasi.
- **Provider/API:** (1) Lirik azharimm (`song-lyrics-api-azharimm.vercel.app/search` +
  `/lyrics/{songId}`) — **VERIFIED** (200 + 200 berantai; songId + lirik lengkap,
  2026-12-01). Batasan: **risiko provider tunggal** — 4 deployment azharimm lain tercatat
  mati (`DEPLOYMENT_NOT_FOUND`); wajib fallback. (2) Lyrics.ovh
  (`api.lyrics.ovh/v1/{artist}/{title}`) — **VERIFIED** (200, lirik "Yellow", 978 B).
  Batasan: butuh artis + judul persis (tanpa pencarian); batas/lisensi UNVERIFIED.
  Fallback: F3-E-12. Catatan hak cipta: lirik berhak cipta — tampilkan sebagai kutipan
  dengan atribusi + nama penyedia; Fase 11 menilai sebelum rilis.
- **Ukuran:** kecil–sedang (pencarian azharimm → detail lirik → fallback Lyrics.ovh bila
  search gagal; tanpa pemutar).
- **Risiko:** sedang (azharimm dapat mati diam-diam seperti 4 deployment saudaranya;
  mitigasi: fallback Lyrics.ovh + health tracking F3-F-04).
- **Nilai bagi pengguna:** tinggi — satu-satunya fitur lirik; pencarian lagu Indonesia
  (contoh teruji: Chrisye "Kala Cinta Menggoda") relevan dengan pengguna lokal.

## F3-A-03 — Kuis Trivia (soal pilihan ganda, kategori + tingkat)

- **Masalah/Peluang:** Tidak ada tool hiburan/edukasi interaktif. Kuis adalah fitur
  ringan yang memberi alasan kembali ke aplikasi, cocok untuk pengguna Indonesia (kategori
  umum, sains, sejarah, olahraga).
- **Provider/API:** Open Trivia Database (`opentdb.com/api.php`) — **VERIFIED** (200,
  1 soal, `response_code` 0). Batasan: gratis, tanpa kunci, CC BY-SA 4.0, **1 req/5 detik
  per IP** (klien wajib throttle — F3-F-06); soal berbahasa Inggris (perlu penanda bahasa
  + opsi terjemah via CORE-11, F3-G-06).
- **Ukuran:** kecil (1 tool, 1 layar kuis, state skor di memori; tanpa Room baru bila skor
  tidak disimpan — bila skor disimpan, tambah 1 tabel, menjadi sedang).
- **Risiko:** rendah (provider stabil, batas jelas, tanpa kunci).
- **Nilai bagi pengguna:** sedang–tinggi — hiburan + edukasi; nilai naik bila ada mode
  "10 soal" + skor (bukan 1 soal sekali panggil).

## F3-A-04 — Matahari Terbit & Terbenam (waktu + golden hour, koordinat bebas)

- **Masalah/Peluang:** CORE-15 sudah menampilkan "terbit" tetapi hanya untuk kota
  Indonesia yang dipilih (data MyQuran). Fotografer/videografer (grup IMAGE/VIDEO, 77 tool)
  tidak bisa mengetahui golden hour di koordinat mana pun.
- **Provider/API:** Sunrise and Sunset (`api.sunrise-sunset.org/json?lat=…&lng=…`) —
  **VERIFIED_WITH_LIMITATIONS** (200, status OK). Batasan: **atribusi wajib** (link
  terlihat ke sunrise-sunset.org); waktu default UTC (parameter `tz` tersedia, v2
  tersedia); 429 bila berlebihan ("reasonable volumes").
- **Ukuran:** kecil (input koordinat/nama kota via geocode existing → tampilkan
  terbit/terbenam + golden hour; tanpa peta).
- **Risiko:** rendah (provider sederhana, tanpa kunci; risiko utama adalah lupa atribusi —
  diatasi F3-H-07).
- **Nilai bagi pengguna:** sedang — pelengkap fotografi/video + pelengkap CORE-15; bukan
  duplikat CORE-15 karena berlaku untuk koordinat bebas, bukan kota.

## F3-A-05 — Info Produk Pangan (cek barcode / nama produk)

- **Masalah/Peluang:** Tidak ada tool yang menjawab "produk ini gizinya bagaimana?".
  Label pangan (Nutri-Score, bahan, alergen) adalah kebutuhan harian yang nyata.
- **Provider/API:** Open Food Facts (`world.openfoodfacts.org/api/v3/product/{barcode}.json`)
  — **VERIFIED_WITH_LIMITATIONS** (200 v2 dan v3; Nutella, ~157 KB). Batasan: **v2
  DEPRECATED — integrasi baru wajib v3 (v3.6 saat ini)**; 15 req/menit baca produk,
  10 req/menit pencarian; **User-Agent kustom wajib** (`AppName/Version (ContactEmail)`);
  data ODbL; **data kontribusi pengguna (akurasi tidak dijamin)** — tampilkan peringatan
  itu di UI. Tulis butuh autentikasi (tidak dipakai).
- **Ukuran:** sedang (input barcode manual + pencarian nama; tanpa pemindai kamera di v1 —
  tidak ada dependency CameraX/ML Kit Barcode di aplikasi; pemindai adalah pekerjaan
  lanjutan bila diputuskan).
- **Risiko:** sedang (akurasi data tidak dijamin; batas rate ketat untuk pencarian massal;
  tanpa pemindai, nilai v1 lebih rendah).
- **Nilai bagi pengguna:** sedang–tinggi — cek gizi/alergen produk sehari-hari; nilai
  penuh tercapai bila pemindai barcode ditambahkan belakangan.

## F3-A-06 — Gempa Global (USGS, pelengkap NUS-01)

- **Masalah/Peluang:** NUS-01 hanya gempa Indonesia (BMKG). Pengguna yang mengikuti gempa
  besar dunia (mis. Turki, Jepang) tidak punya sumber di aplikasi.
- **Provider/API:** USGS Earthquake Hazards Program
  (`earthquake.usgs.gov/fdsnws/event/1/query?format=geojson`) — **VERIFIED** (200,
  GeoJSON, 1 gempa terbaru). Batasan: tanpa kunci; tidak ada batasan material yang
  tercatat.
- **Ukuran:** kecil (1 layar daftar gempa global + filter magnitudo/waktu; pola NUS-01
  sudah ada — reuse `Earthquake` UI bila memungkinkan).
- **Risiko:** rendah (USGS — lembaga pemerintah AS, stabil).
- **Nilai bagi pengguna:** sedang — pelengkap alami NUS-01; relevan saat gempa besar
  dunia menjadi berita.

## F3-A-07 — Hasil Pertandingan Liga (OpenLigaDB, pelengkap NUS-11)

- **Masalah/Peluang:** NUS-11 hanya klasemen (standings) liga dari satu provider azharimm
  (berisiko). Tidak ada hasil pertandingan (skor per matchday) di aplikasi.
- **Provider/API:** OpenLigaDB (`api.openligadb.de/getmatchdata/bl1/2024/1`) —
  **VERIFIED** (200, hasil Bundesliga MD1 2024, 17.837 B). Batasan: data ODbL; **fokus
  liga Jerman** (bl1 = Bundesliga 1); cakupan liga lain perlu dicek per liga sebelum
  dipromosikan (Fase 4/6).
- **Ukuran:** kecil–sedang (1 layar hasil per matchday + pilih liga/musim; hanya liga
  yang terkonfirmasi cakupannya).
- **Risiko:** rendah–sedang (provider komunitas Jerman, stabil; risiko utama adalah
  cakupan liga di luar Jerman yang belum teruji — jangan klaim "semua liga").
- **Nilai bagi pengguna:** sedang — hasil pertandingan adalah pasangan alami klasemen;
  nilai naik bila liga Inggris/Spanyol/Italia terkonfirmasi.

## F3-A-08 — Data Formula 1 (Jolpica — pengganti Ergast yang mati)

- **Masalah/Peluang:** Tidak ada data F1 di aplikasi. Katalog sempat mencatat Ergast
  sebagai kandidat, tetapi Ergast **mati permanen akhir 2024** (UNAVAILABLE, 404).
- **Provider/API:** Jolpica (`api.jolpi.ca/ergast/f1/2024.json`) — **VERIFIED** (200,
  GP Bahrain 2024, 24 balapan, 787 B). Batasan: format kompatibel Ergast
  (`MRData`/`RaceTable`); bukan bagian shortlist Fase 1 — diuji atas inisiatif Fase 2
  sebagai pengganti. **JANGAN pakai Ergast** (lihat §10).
- **Ukuran:** kecil–sedang (jadwal + hasil balapan + klasemen pembalap/konstruktor;
  reuse pola NUS-11).
- **Risiko:** rendah (Jolpica adalah pengganti komunitas resmi Ergast; format stabil).
- **Nilai bagi pengguna:** sedang — niche F1 tetapi fanbase besar di Indonesia; tanpa
  ini, kategori olahraga hanya punya klasemen sepak bola.

## F3-A-09 — Radio Internet (Radio Browser)

- **Masalah/Peluang:** Grup AUDIO tidak punya sumber audio streaming. Radio internet
  (termasuk radio Indonesia) adalah konten audio harian yang tidak dimiliki aplikasi.
- **Provider/API:** Radio Browser (`www.radio-browser.info/webservice/json/stations/...`)
  — **VERIFIED_WITH_LIMITATIONS** (200, 5 stasiun teratas, 6.156 B). Batasan: tanpa
  kunci; dokumentasi menganjurkan pemilihan mirror via DNS (`dns.radio-browser.info`) —
  **jalur mirror tidak terkonfirmasi** dari halaman docs (hanya host `www` yang teruji).
  Pemutar memakai ExoPlayer/Media3 yang sudah ada (tanpa dependency baru).
- **Ukuran:** sedang (daftar stasiun + pencarian + pemutar streaming ExoPlayer +
  favorit; tanpa download).
- **Risiko:** sedang (mirror/DNS belum terkonfirmasi — implementasi wajib memakai host
  yang teruji dulu + fallback mirror dicoba di Fase 13; stasiun dapat mati sewaktu-waktu
  — tampilkan error per-stasiun, bukan gagal total).
- **Nilai bagi pengguna:** sedang–tinggi — radio adalah audio pasif harian; nilai naik
  bila stasiun Indonesia mudah ditemukan (filter negara — perlu uji Fase 6).

## F3-A-10 — Metadata Musik (MusicBrainz + iTunes opsional)

- **Masalah/Peluang:** Tool audio tidak bisa mengidentifikasi/mencari info artis, album,
  atau lagu. Metadata adalah fondasi untuk lirik (A-02), radio (A-09), dan pengelolaan
  koleksi audio.
- **Provider/API:** (1) MusicBrainz (`musicbrainz.org/ws/2/artist/?query=…&fmt=json`) —
  **VERIFIED_WITH_LIMITATIONS** (200, artis Coldplay, 2.339 B). Batasan: **non-komersial
  saja untuk gratis**; **maks 1 req/detik**; IP diblokir bila dilanggar; **UA bermakna
  wajib**; search butuh MBID untuk lookup lanjutan. (2) iTunes Search
  (`itunes.apple.com/search`) — **VERIFIED_WITH_LIMITATIONS** (200, 1 hasil Coldplay).
  Batasan: halaman dokumentasi Apple pindah (301); batas resmi UNVERIFIED — pakai hanya
  sebagai pelengkap (cover art/preview), bukan sumber utama.
- **Ukuran:** sedang (pencarian artis/album → detail + tautan ke lirik A-02).
- **Risiko:** sedang (rate 1 req/detik + non-komersial — bila HariMu dimonetisasi,
  MusicBrainz gratis tidak boleh dipakai; keputusan komersial Fase 4/11 berlaku di sini
  seperti pada Open-Meteo).
- **Nilai bagi pengguna:** sedang — fondasi ekosistem musik (lirik + radio + koleksi);
  nilai mandirinya lebih rendah daripada A-02/A-09.

## F3-A-11 — Cek Tata Bahasa (LanguageTool)

- **Masalah/Peluang:** Tidak ada tool pemeriksaan tata bahasa/ejaan. Pengguna yang menulis
  (teks, caption, dokumen) tidak punya pemeriksa di aplikasi.
- **Provider/API:** LanguageTool (`api.languagetool.org/v2/languages` + `/v2/check`) —
  **VERIFIED_WITH_LIMITATIONS** (200 `/v2/languages`, 3.425 B). Batasan: **hanya GET
  `/v2/languages` yang diuji live; `/v2/check` (POST) TIDAK diuji di Fase 2** — wajib
  diuji di Fase 13 sebelum rilis; gratis: 20 req/menit, 75.000 karakter/menit,
  20.000 karakter/request; host premium berbeda dari host gratis. Dukungan bahasa
  Indonesia wajib dicek dari daftar `/v2/languages` sebelum klaim apa pun.
- **Ukuran:** sedang (input teks + daftar saran + terapkan saran; tanpa penyimpanan).
- **Risiko:** sedang–tinggi (endpoint inti `/v2/check` belum teruji live; batas gratis
  ketat — teks panjang harus dipecah; bila bahasa Indonesia tidak didukung, nilai
  anjlok).
- **Nilai bagi pengguna:** sedang — pemeriksa tata bahasa berguna, tetapi nilai
  tergantung dukungan bahasa Indonesia; **jangan mulai implementasi sebelum
  `/v2/check` + dukungan `id` teruji**.

## F3-A-12 — Data Penerbangan (OpenSky — pesawat di atas wilayah)

- **Masalah/Peluang:** Tidak ada tool transportasi/aviasi. Pelacak penerbangan adalah
  fitur yang sering dicari saat bepergian.
- **Provider/API:** OpenSky Network (`opensky-network.org/api/states/all?lamin=…`) —
  **VERIFIED_WITH_LIMITATIONS** (200, 2 state vector di atas Indonesia — GIA648, TNU156).
  Batasan: **anonim 400 kredit/hari**, resolusi 10 detik, `/states/all` saja;
  riset/non-komersial; komersial wajib hubungi OpenSky; **selalu pakai bounding box**
  (tanpa itu respons sangat besar).
- **Ukuran:** sedang (peta sederhana berbasis koordinat? — tanpa library peta, tampilkan
  sebagai daftar pesawat + posisi + ketinggian/kecepatan; peta adalah pekerjaan besar
  terpisah).
- **Risiko:** sedang (kuota anonim 400/hari habis bila banyak pengguna tanpa akun;
  tanpa peta, nilai tampilan terbatas).
- **Nilai bagi pengguna:** rendah–sedang — niche aviasi; tanpa peta nilainya jauh di bawah
  pelacak penerbangan komersial.

## F3-A-13 — Radar Cuaca (RainViewer — overlay radar)

- **Masalah/Peluang:** CORE-12 hanya teks (suhu + kondisi). Pengguna tidak bisa melihat
  pergerakan hujan/awan (radar) — informasi yang paling dicari saat hujan.
- **Provider/API:** RainViewer (`api.rainviewer.com/public/weather-maps.json`) —
  **VERIFIED_WITH_LIMITATIONS** (200, daftar frame radar, 818 B). Batasan: **atribusi
  wajib** ("Weather data by RainViewer" + link); gratis personal/edukasi/komunitas kecil;
  **bukan untuk aplikasi komersial bervolume tinggi**; tanpa SLA; cache di sisi klien
  disarankan. API mengembalikan URL tile (bukan gambar statis) — **butuh komponen peta/
  tile renderer**; aplikasi saat ini tidak punya library peta.
- **Ukuran:** besar (komponen tile/peta baru + cache tile + atribusi; tanpa itu, fitur
  tidak dapat ditampilkan dengan benar).
- **Risiko:** sedang–tinggi (kebutuhan komponen peta adalah pekerjaan besar; batasan
  komersial perlu keputusan Fase 4/11).
- **Nilai bagi pengguna:** sedang–tinggi (radar hujan sangat dicari) — tetapi **jangan
  mulai sebelum keputusan komponen peta + komersial diambil**; alternatif murah: tautkan
  sebagai "lihat radar" tanpa overlay (nilai jauh lebih rendah).

## F3-A-14 — Inspirasi Harian (bundle konten ringan: nasihat, kutipan, lelucon, fakta)

- **Masalah/Peluang:** Tidak ada konten ringan harian. Satu tool bundle memberi alasan
  kembali tanpa menambah 6 tool ke katalog (prinsip direktif: jangan menambah fitur
  demi jumlah).
- **Provider/API (semua VERIFIED, tanpa kunci):** Advice Slip
  (`api.adviceslip.com/advice`, 200, 131 B); Zen Quotes (`zenquotes.io/api/random`, 200,
  188 B); JokeAPI (`v2.jokeapi.dev/joke/Any?safe-mode`, 200, 434 B; **120 req/menit**;
  hindari kategori "Dark" — pakai safe-mode); icanhazdadjoke (`icanhazdadjoke.com`,
  200, 119 B; **butuh header `Accept: application/json`** — tanpa itu mengembalikan
  HTML); Cat Facts (`catfact.ninja/fact`, 200); Dog Facts (`dogapi.dog/api/v2/facts`,
  200). **JANGAN pakai** Quotable (UNAVAILABLE — host mati) dan Official Joke
  (UNAVAILABLE — 503) — lihat §10.
- **Ukuran:** kecil (1 tool, 1 layar, konten bergilir per kategori; tanpa Room baru).
- **Risiko:** rendah (6 provider independen — matinya satu tidak mematikan tool;
  JokeAPI safe-mode wajib).
- **Nilai bagi pengguna:** rendah–sedang — delight/hiburan ringan; nilai utamanya
  adalah "alasan kembali", bukan utilitas.

## F3-A-15 — Data Negara (World Bank — pengganti parsial REST Countries)

- **Masalah/Peluang:** Tidak ada referensi data negara (ibu kota, populasi, PDB, wilayah).
  REST Countries — kandidat aslinya — kini **AUTH_REQUIRED** (v1–v4 dimatikan; v5 butuh
  kunci).
- **Provider/API:** World Bank (`api.worldbank.org/v2/country/ID?format=json`) —
  **VERIFIED** (200, data Indonesia: IDN, ibu kota Jakarta, 461 B). Batasan: tanpa kunci;
  cakupan indikator ekonomi/demografi (bukan data umum negara selengkap REST Countries).
- **Ukuran:** kecil (pencarian negara → kartu data + beberapa indikator; reuse pola
  NUS-03).
- **Risiko:** rendah (World Bank — institusi stabil).
- **Nilai bagi pengguna:** rendah–sedang — referensi edukasi; bukan alat harian.
  REST Countries tetap "butuh kunci — tunda" (F3-D-01 area, §10).

## F3-A-16 — Berita Antariksa (Spaceflight News)

- **Masalah/Peluang:** Tidak ada konten antariksa. SpaceX (kandidat aslinya) **UNAVAILABLE**
  (Cloudflare 522, origin down, dua kali).
- **Provider/API:** Spaceflight News (`api.spaceflightnewsapi.net/v4/articles/`) —
  **VERIFIED** (200, 1 artikel, 888 B). Batasan: niche penerbangan antariksa.
- **Ukuran:** kecil (daftar artikel + detail + tautan sumber).
- **Risiko:** rendah (provider hidup; niche).
- **Nilai bagi pengguna:** rendah — niche; hanya bernilai bila pengguna memang mengikuti
  antariksa. Prioritas paling bawah di kategori A.

## F3-A-17 — Elevasi / Ketinggian (Open Topo Data)

- **Masalah/Peluang:** Tidak ada tool elevasi. Pendaki (pelengkap NUS-05 Gunung Berapi)
  dan pesepeda tidak bisa mengetahui ketinggian suatu titik.
- **Provider/API:** Open Topo Data (`api.opentopodata.org/v1/srtm90m?locations=…`) —
  **VERIFIED_WITH_LIMITATIONS** (200, elevasi 22,0 m Jakarta, 176 B). Batasan: gratis;
  **maks 100 lokasi/request, 1 call/detik, 1.000 call/hari** — batas harian ketat untuk
  banyak pengguna.
- **Ukuran:** kecil (input koordinat/nama tempat → elevasi; tanpa peta).
- **Risiko:** rendah–sedang (batas 1.000 call/hari dapat habis — wajib throttle + cache
  per koordinat, F3-F-02/F-06).
- **Nilai bagi pengguna:** rendah–sedang — pelengkap NUS-05/outdoor; nilai naik bila
  digabung dengan rute/pendakian (di luar cakupan v1).

---

# B. EXISTING FEATURE IMPROVEMENTS — Peningkatan fitur existing

> Teks lengkap kategori ini juga ada di `03-EXISTING-FEATURE-IMPROVEMENTS.md`.

## F3-B-01 — CORE-13 Kurs: riwayat + time-series (Frankfurter v2)

- **Masalah/Peluang:** CORE-13 hanya menampilkan kurs hari ini (1 nilai + tanggal).
  Pengguna tidak bisa melihat tren (7/30 hari) — informasi yang justru dibutuhkan
  sebelum menukar uang.
- **Provider/API:** Frankfurter — **VERIFIED** untuk `/v1/latest` (200, EUR→USD 1,0894,
  30 Nov 2026); v2 tersedia (`api.frankfurter.dev/v2/rates`). Batasan: **endpoint
  time-series v2 BELUM diuji live di Fase 2** — wajib uji endpoint di Fase 6/13 sebelum
  klaim; data ECB (hari kerja); gratis termasuk komersial.
- **Ukuran:** kecil–sedang (tambah parameter rentang + grafik garis sederhana dari
  komponen yang sudah ada; tanpa dependency chart baru bila memakai Canvas Compose).
- **Risiko:** rendah (provider sama yang sudah VERIFIED; risiko hanya bila time-series
  v2 berperilaku berbeda — mitigasi: uji dulu, jangan bangun dulu).
- **Nilai bagi pengguna:** sedang–tinggi — tren kurs adalah alasan utama membuka
  konverter kurs berulang kali.

## F3-B-02 — CORE-14 Kamus: sinonim, contoh kalimat, audio pelafalan

- **Masalah/Peluang:** CORE-14 hanya menampilkan definisi. Respons Free Dictionary
  yang sudah dipakai gateway **sudah berisi** phonetics (termasuk URL audio),
  synonyms, antonyms, dan example — semuanya dibuang di UI saat ini
  (`AiCloudTools.kt`, `dictionaryTool()` hanya merender `meanings[].definitions`).
- **Provider/API:** Free Dictionary (`api.dictionaryapi.dev`) — **VERIFIED** (200,
  definisi "hello" + phonetics/meanings/synonyms, 2.007 B). Batasan: tidak ada.
  Fallback: F3-E-03/E-04.
- **Ukuran:** kecil (render field yang sudah ada di respons; audio pelafalan memakai
  Media3/ExoPlayer yang sudah ada).
- **Risiko:** rendah (tanpa panggilan baru; hanya menampilkan data yang sudah diterima).
- **Nilai bagi pengguna:** sedang — kamus yang menampilkan sinonim + contoh + pelafalan
  jauh lebih berguna untuk belajar bahasa.

## F3-B-03 — NUS-10 Al-Qur'an: terjemahan multi-bahasa + edisi (Quran-api + Quran Cloud)

- **Masalah/Peluang:** NUS-10 hanya menyajikan surah + terjemahan + audio dari satu
  provider (`quran-api-id.vercel.app`). Pengguna yang memakai terjemahan selain yang
  disediakan tidak punya pilihan.
- **Provider/API:** (1) Quran-api (`cdn.jsdelivr.net/gh/fawazahmed0/quran-api@1/…`) —
  **VERIFIED** (200, `editions.json` 239.987 B, **90+ bahasa / 440+ terjemahan**).
  Batasan: file JSON statis per edisi (bukan REST dinamis); **pin versi `@1`**; katalog
  mencatat `https=no` — **salah**, HTTPS via jsDelivr terbukti. (2) Quran Cloud
  (`api.alquran.cloud/v1/surah/1`) — **VERIFIED** (200, Al-Fatihah, 1.845 B); lisensi
  tidak terekstrak dari halaman docs. Fallback: F3-E-05/E-06.
- **Ukuran:** sedang (pemilih edisi/terjemahan + cache edisi; tanpa perubahan struktur
  layar).
- **Risiko:** rendah (kedua provider VERIFIED; risiko utama adalah ukuran file edisi —
  cache per edisi, F3-F-02).
- **Nilai bagi pengguna:** tinggi — 440+ terjemahan adalah peningkatan terbesar untuk
  tool Qur'an; relevan untuk pengguna non-Indonesia juga.

## F3-B-04 — CORE-15 Jadwal Sholat: hitung mundur ke waktu sholat berikut

- **Masalah/Peluang:** CORE-15 hanya menampilkan jadwal hari ini (termasuk "terbit").
  Pengguna tidak tahu "berapa lama lagi ke Maghrib" tanpa menghitung sendiri.
- **Provider/API:** tidak ada API baru — memakai data jadwal yang sudah diambil dari
  MyQuran (`api.myquran.com`, **VERIFIED**). Batasan: jadwal mengikuti tanggal perangkat;
  butuh internet (tidak ada cache — lihat F3-C-02).
- **Ukuran:** kecil (komputasi client-side murni dari jadwal yang sudah ada + ticker
  per menit).
- **Risiko:** rendah (tanpa panggilan baru).
- **Nilai bagi pengguna:** sedang–tinggi — hitung mundur adalah fitur sholat yang paling
  sering dipakai sehari-hari.

## F3-B-05 — NUS-04 Pahlawan & NUS-05 Gunung Berapi: pencarian client-side

- **Masalah/Peluang:** Kedua tool menampilkan daftar statis (32 KB pahlawan, 21 KB gunung)
  tanpa pencarian. Pengguna harus menggulir seluruh daftar.
- **Provider/API:** tidak ada API baru — data sudah diunduh penuh dari
  `indonesia-public-static-api.vercel.app` (**VERIFIED**, data statis).
  Batasan: data statis (tidak berubah).
- **Ukuran:** kecil (filter client-side di `StateFlow`; reuse pola pencarian registry).
- **Risiko:** rendah (tanpa panggilan baru).
- **Nilai bagi pengguna:** sedang — pencarian mengubah daftar statis panjang dari
  "sekadar dibaca" menjadi "dapat dipakai".

## F3-B-06 — CORE-12 Cuaca: prakiraan per jam + harian (via gateway)

- **Masalah/Peluang:** CORE-12 hanya menampilkan cuaca saat ini (suhu + kondisi).
  Prakiraan adalah kebutuhan cuaca yang paling mendasar setelah kondisi saat ini.
- **Provider/API:** Open-Meteo via gateway (sudah dipakai CORE-12) — **VERIFIED_WITH_LIMITATIONS**
  untuk `current=` (200, 25,6 °C/92% Jakarta). Batasan: **parameter
  `hourly=`/`daily=` BELUM diuji live di Fase 2** — wajib uji di Fase 13; **non-komersial
  saja + CC BY 4.0 + <10.000/hari** — bila HariMu dimonetisasi, jalur ini wajib diganti
  (F3-D-01); atribusi wajib.
- **Ukuran:** sedang (tambah parameter + layar prakiraan per jam/harian; tanpa peta).
- **Risiko:** sedang (parameter belum teruji; blocker komersial mengikat).
- **Nilai bagi pengguna:** tinggi — prakiraan adalah 80% nilai sebuah tool cuaca.

## F3-B-07 — NUS-11 Klasemen Bola: pilih musim

- **Masalah/Peluang:** API klasemen mendukung parameter musim (`?season=`, tercatat di
  bukti Fase 2). Bila tool mengunci satu musim, pengguna tidak bisa melihat musim lalu.
- **Provider/API:** Klasemen azharimm (`football-standings-api-azharimm.vercel.app`) —
  **VERIFIED** (200, daftar liga). Batasan: provider azharimm (risiko tunggal — lihat
  F3-E-12 area lirik; untuk klasemen belum ada fallback teruji — F3-F-04 mencatatnya).
  Implementasi saat ini wajib dicek di Fase 5 (apakah musim sudah dapat dipilih).
- **Ukuran:** kecil (dropdown musim + parameter yang sudah didukung API).
- **Risiko:** rendah (parameter sudah didukung provider).
- **Nilai bagi pengguna:** sedang — musim lalu adalah referensi yang sering dicari.

## F3-B-08 — CORE-12 Cuaca: kota favorit + lokasi terakhir

- **Masalah/Peluang:** Setiap buka CORE-12, pengguna mengetik kota dari nol. Tidak ada
  lokasi terakhir atau favorit.
- **Provider/API:** tidak ada API baru — memakai geocode + cuaca yang sudah ada.
  Batasan: simpan hanya nama kota/koordinat di DataStore (bukan riwayat lokasi
  sensitif — lihat F3-H-03).
- **Ukuran:** kecil (1 kunci DataStore baru + chip favorit di layar).
- **Risiko:** rendah (tanpa panggilan baru; tanpa izin lokasi).
- **Nilai bagi pengguna:** sedang — menghilangkan gesekan terbesar tool cuaca.

## F3-B-09 — NUS-07 Cari Sekolah: filter negeri/swasta + jenjang (client-side)

- **Masalah/Peluang:** Hasil pencarian sekolah tidak dapat difilter. Pengguna yang
  mencari "SMA negeri" harus membaca semua hasil satu per satu.
- **Provider/API:** API Data Sekolah Indonesia (`api-sekolah-indonesia.vercel.app`) —
  **VERIFIED** (200, paging 5/halaman). Batasan: field yang tersedia untuk filter
  (negeri/swasta, jenjang) **wajib dicek dari respons nyata di Fase 5** — bila field
  tidak ada, proposal ini batal (jangan memaksakan).
- **Ukuran:** kecil (filter client-side atas halaman yang sudah dimuat; tanpa panggilan
  baru).
- **Risiko:** rendah (batal aman bila field tidak ada).
- **Nilai bagi pengguna:** sedang — filter adalah perbedaan antara "daftar" dan
  "pencarian yang berguna".

---

# C. EXISTING FEATURE REPAIR — Fungsionalitas rusak / tidak lengkap

> Teks lengkap kategori ini juga ada di `03-REPAIR-OPPORTUNITIES.md`.

## F3-C-01 — NUS-01 Gempa: feed `gempadirasakan.json` tidak dipakai sama sekali

- **Masalah/Peluang:** `HttpEarthquakeApi` (`core/nusantara/BmkgGempaApi.kt`) hanya
  memanggil `autogempa.json` (`latest()`) dan `gempaterkini.json` (`recent()`).
  Feed ketiga BMKG, `gempadirasakan.json` (daftar gempa yang dirasakan), **tidak
  dipanggil di mana pun di kode** (grep 2026-12-01: 0 pemakaian di luar file API).
  Padahal feed ini **VERIFIED hidup** (200, 4.544 B, 2026-12-01) — data yang sudah
  tersedia dan sudah terverifikasi, tetapi tidak sampai ke pengguna. Layar
  `EarthquakeScreen.kt` hanya menampilkan field `felt` dari dua feed yang ada.
- **Provider/API:** BMKG `data.bmkg.go.id/DataMKG/TEWS/gempadirasakan.json` — **VERIFIED**.
  Batasan: feed statis JSON; tidak ada.
- **Ukuran:** kecil (tambah 1 method repository + 1 tab/section "Dirasakan" di layar
  NUS-01 yang sudah ada; reuse model `Earthquake`).
- **Risiko:** rendah (feed yang sama, host yang sama, format yang sama dengan dua feed
  yang sudah dipakai).
- **Nilai bagi pengguna:** sedang–tinggi — "gempa yang dirasakan" adalah informasi
  gempa yang paling dicari pengguna (apakah gempa terasa di kotanya), dan datanya sudah
  ada di depan mata.

## F3-C-02 — CORE-15 Sholat: tidak ada fallback + tidak ada cache (C04 belum dipakai)

- **Masalah/Peluang:** CORE-15 hanya memakai MyQuran (`api.myquran.com`). Bila MyQuran
  mati, jadwal sholat hilang total — tidak ada fallback dan tidak ada cache (baseline
  §5.3: tidak ada mode offline untuk tool API mana pun). Kandidat fallback C04
  (statically/lakuapik) adalah **satu-satunya kandidat yang mendukung cache offline**
  (file JSON statis per kota/bulan), tetapi **file Desember 2026 masih 404** pada
  2026-12-01 (file November hidup) — file bulanan terbit terlambat/terhenti.
- **Provider/API:** (1) MyQuran — **VERIFIED** (kanonik, tetap). (2) Jadwal Sholat
  lakuapik (`cdn.statically.io/gh/lakuapik/jadwalsholatorg/master/adzan/{kota}/{tahun}/{bulan}.json`)
  — **VERIFIED_WITH_LIMITATIONS** (200 untuk 2026/11; **2026/12.json 404**). Batasan:
  cakupan kota mengikuti isi repo GitHub; file bulanan tidak terjamin terbit tepat waktu.
- **Ukuran:** sedang (fallback + pemeriksaan ketersediaan file bulan berjalan +
  cache file JSON terakhir yang berhasil diunduh untuk dibaca luring).
- **Risiko:** sedang (C04 tidak layak sumber utama — hanya cadangan luring; bila file
  bulan berjalan belum terbit, fallback tidak menolong — mitigasi: cache bulan lalu
  tetap ditampilkan dengan penanda "jadwal bulan lalu, belum diperbarui").
- **Nilai bagi pengguna:** tinggi — jadwal sholat adalah tool harian; ketahanan
  (fallback + luring) adalah perbaikan keandalan yang paling bernilai di grup CORE.

## F3-C-03 — CORE-16 Kode Pos: payload 503 KB untuk kata kunci umum

- **Masalah/Peluang:** Respons `alamat.thecloudalert.com` untuk kata kunci umum
  ("jakarta") adalah **503.543 B** (bukti Fase 2) — satu pencarian mengunduh setengah
  megabyte. Baseline §4.1 sudah mencatat "klien wajib membatasi/paging; bukan masalah
  provider" — tetapi pembatasan itu **belum diimplementasikan** (tidak ada paging di
  klien; NUS-03/NUS-07 punya pola paging, CORE-16 tidak).
- **Provider/API:** Alamat thecloudalert (`alamat.thecloudalert.com`) — **VERIFIED**.
  Batasan: payload besar untuk kata kunci umum; bukan masalah provider.
- **Ukuran:** kecil (batasi jumlah hasil per halaman di klien + syarat kata kunci
  minimal + debounce — F3-I-02/I-04).
- **Risiko:** rendah (perubahan klien saja; provider tidak berubah).
- **Nilai bagi pengguna:** sedang–tinggi — hemat kuota/data, respons lebih cepat,
  dan tidak membanjiri layar dengan ratusan hasil.

## F3-C-04 — CORE-14 Kamus: deskripsi tool salah (menyebut Wiktionary)

- **Masalah/Peluang:** Deskripsi CORE-14 di kode (`AiCloudTools.kt`, `dictionaryTool()`)
  berbunyi "Definitions from Wiktionary through the gateway (dictionaryapi.dev)" —
  padahal provider gateway adalah **Free Dictionary (`dictionaryapi.dev`)**, bukan
  Wiktionary. Wiktionary adalah API yang berbeda (F3-E-04, fallback). Deskripsi yang
  salah menyesatkan pengguna tentang sumber data.
- **Provider/API:** tidak ada perubahan provider — perbaikan string id/en saja.
  Free Dictionary **VERIFIED**; Wiktionary **VERIFIED_WITH_LIMITATIONS**.
- **Ukuran:** kecil (perbaiki `description()` + string terkait; tanpa perubahan perilaku).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** rendah (kebenaran atribusi/sumber), tetapi nol-biaya dan
  wajib sebelum atribusi Wiktionary dipakai di tempat lain.

## F3-C-05 — Utang verifikasi gateway: route ber-auth belum teruji fungsional

- **Masalah/Peluang:** Gateway **VERIFIED live** hanya di `/v1/health`. Semua route
  ber-auth (`/v1/rates`, `/v1/weather`, `/v1/dictionary`, `/v1/geocode`,
  `/v1/translate`, `/v1/chat`, dst.) **tidak diuji** di Fase 2 karena butuh
  `POST /v1/install` yang menulis state ke Worker produksi. Artinya 26 tool cloud
  (CORE-02/03/04/10/11/12/13/14, IMG-13..21, PDF-17, AUD-27) berjalan di atas jalur
  yang **belum pernah dibuktikan ujung-ke-ujung** di inisiatif ini.
- **Provider/API:** AI Gateway Cloudflare Worker — **VERIFIED** (health saja).
  Batasan: uji route ber-auth diserahkan ke Fase 13/17 lewat alur install sungguhan.
- **Ukuran:** sedang (pekerjaan pengujian, bukan fitur: alur install sungguhan +
  panggil tiap route + catat hasil; pemilik Fase 13/17).
- **Risiko:** sedang–tinggi (bila satu route gateway rusak, tool terkait gagal tanpa
  fallback — lihat F3-C-07; risiko ini tidak terlihat dari status "gateway live").
- **Nilai bagi pengguna:** tinggi (tidak langsung terlihat, tetapi menentukan apakah
  26 tool cloud benar-benar bekerja atau hanya "terlihat terhubung").

## F3-C-06 — NUS-10 Al-Qur'an: surah 349 KB diunduh ulang tiap buka (tanpa cache)

- **Masalah/Peluang:** Satu surah (mis. surah 18) adalah **349.281 B** dan tidak ada
  cache respons API di klien mana pun (baseline §5.2). Setiap buka surah yang sama =
  unduh ulang penuh. Data Qur'an bersifat statis — kasus cache yang paling jelas
  di seluruh aplikasi.
- **Provider/API:** Quran API ID (`quran-api-id.vercel.app`) — **VERIFIED**.
  Batasan: tidak ada (data statis).
- **Ukuran:** sedang (cache per surah di Room/file + TTL panjang/invalidasi manual;
  bagian dari F3-F-02 — di sini dicatat sebagai perbaikan perilaku, bukan arsitektur).
- **Risiko:** rendah (data statis; cache tidak bisa basi dengan cara yang berbahaya).
- **Nilai bagi pengguna:** sedang–tinggi — hemat kuota besar untuk tool yang dibuka
  berulang kali setiap hari.

## F3-C-07 — CORE-11/12/13/14: gagal total bila gateway belum dikonfigurasi

- **Masalah/Peluang:** Keempat tool ini memakai `ctx.aiOrFail()` — tanpa URL gateway
  yang dikonfigurasi pengguna, semuanya gagal dengan `ai_not_configured`. Padahal
  provider hulu keempatnya punya **jalur langsung tanpa kunci yang sudah VERIFIED**:
  Frankfurter (kurs), Free Dictionary (kamus), Open-Meteo (cuaca, dengan catatan
  komersial), LibreTranslate (terjemah, POST belum teruji). Pengguna baru yang belum
  menyiapkan gateway mendapat 4 tool mati, bukan 4 tool yang "berkurang".
- **Provider/API:** lihat F3-E-01/E-03/E-15/E-16/E-18 (semua VERIFIED/VWL).
  Batasan: Open-Meteo langsung hanya bila non-komersial; LibreTranslate `/translate`
  POST belum teruji live.
- **Ukuran:** sedang (jalur langsung sebagai fallback di tiap tool + penanda sumber
  di hasil: "via gateway" vs "langsung").
- **Risiko:** sedang (perubahan perilaku 4 tool sekaligus — wajib uji regresi Fase 13;
  risiko terbesar adalah inkonsistensi format respons gateway vs langsung).
- **Nilai bagi pengguna:** tinggi — mengubah 4 tool dari "mati tanpa gateway" menjadi
  "berfungsi tanpa gateway"; ini perbaikan aktivasi (onboarding) terbesar di aplikasi.

---

# D. PROVIDER REPLACEMENT — Ganti provider yang tidak andal / deprecated / tidak cocok

> Teks lengkap kategori ini juga ada di `03-PROVIDER-REPLACEMENTS.md`.

## Temuan utama kategori D

**Tidak ada provider existing yang wajib diganti saat ini.** Ke-14 tool IN_USE (16 probe)
semuanya **VERIFIED hidup** pada 2026-12-01. Kategori D di fase ini berisi pengganti
bersyarat/antisipatif — keputusan yang harus diambil sebelum provider bermasalah, bukan
setelah. Bila Fase 4/5 menemukan provider mati, tabel ini adalah rencana yang sudah siap.

## F3-D-01 — Cuaca komersial: Open-Meteo → provider P2 berkunci (TUNDA sampai ada kunci)

- **Masalah/Peluang:** CORE-12 memakai Open-Meteo via gateway. Open-Meteo adalah
  **non-komersial saja** (CC BY 4.0, <10.000/hari; `docs/LICENSES.md`, baseline §5.4).
  Bila HariMu dimonetisasi (langganan/iklan), pemakaian Open-Meteo menjadi pelanggaran
  ketentuan — **blocker komersialisasi** yang sudah diputuskan datanya di Fase 2.
- **Provider/API:** pengganti kandidat (semua P2, **DOCUMENTATION_ONLY**, butuh API key):
  OpenWeatherMap, WeatherAPI, AccuWeather, Meteosource, Meteoblue (halaman dokumentasi
  katalog HTTP 200; endpoint tidak diuji; free-tier UNVERIFIED; 6 API P2 tidak diketahui
  skema HTTPS-nya — AccuWeather dan Meteoblue termasuk di antaranya, wajib verifikasi
  skema sebelum promosi apa pun). **Proposal ini HANYA "butuh kunci — tunda sampai ada
  kunci", bukan rencana implementasi.**
- **Ukuran:** besar bila dieksekusi (ganti provider + kunci via gateway + uji) — tetapi
  **tidak dieksekusi di fase ini**.
- **Risiko:** tinggi bila diabaikan (pelanggaran lisensi); rendah bila diputuskan dini
  (keputusan Fase 4/11: monetisasi ya/tidak → bila ya, daftar kunci).
- **Nilai bagi pengguna:** tidak langsung (kepatuhan + keberlanjutan); nilai bisnis:
  menentukan apakah CORE-12 boleh hidup dalam model monetisasi apa pun.

## F3-D-02 — Data F1: Ergast (mati permanen) → Jolpica (untuk fitur baru F3-A-08)

- **Masalah/Peluang:** Ergast **UNAVAILABLE** — layanan dimatikan akhir 2024, seluruh
  `/api/*` 404, penutupan permanen. Katalog masih mencatatnya hidup (satu dari 6 galat
  katalog). Tidak ada tool F1 existing yang perlu diperbaiki — pengganti ini adalah
  **keputusan provider untuk fitur baru** F3-A-08, dicatat di sini agar tidak ada yang
  membangun di atas Ergast.
- **Provider/API:** Jolpica (`api.jolpi.ca/ergast/f1/…`) — **VERIFIED** (200, format
  kompatibel Ergast `MRData`/`RaceTable`).
- **Ukuran:** — (bagian dari F3-A-08).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** mencegah pembangunan di atas provider mati.

## F3-D-03 — Currency-api: migrasi URL repo lama → repo baru (bila dipakai sebagai fallback)

- **Masalah/Peluang:** Repo Currency-api **bermigrasi** dari
  `fawazahmed0/currency-api` ke `fawazahmed0/exchange-api` (nama paket npm tetap
  `@fawazahmed0/currency-api`; URL gh lama deprecated). Bila fallback F3-E-02 dipakai,
  URL lama berisiko berhenti diperbarui.
- **Provider/API:** Currency-api (fawazahmed0) — **VERIFIED_WITH_LIMITATIONS** (200 via
  curl, data 30 Nov 2026 segar; percobaan urllib pertama timeout 20 dtk — flakiness
  CDN jsDelivr).
- **Ukuran:** kecil (perbarui URL + pin versi paket; uji kesegaran).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** rendah (keberlanjutan fallback); mencegah fallback yang
  diam-diam basi.

## F3-D-04 — Berita: tidak ada pengganti keyless untuk Inshorts (P2 berkunci — tunda)

- **Masalah/Peluang:** Inshorts News **UNAVAILABLE** (402 `DEPLOYMENT_DISABLED` —
  deployment Vercel dimatikan). Tidak ada penyedia berita keyless lain di shortlist
  yang terverifikasi hidup. Berita adalah kategori yang sering diminta, tetapi tidak
  ada jalan keyless yang sah saat ini.
- **Provider/API:** pengganti kandidat (semua P2, **DOCUMENTATION_ONLY**, butuh API key):
  GNews, Currents, NewsData, NewsAPI.ai (halaman dokumentasi katalog HTTP 200; endpoint
  tidak diuji; free-tier UNVERIFIED). **Hanya "butuh kunci — tunda", bukan rencana
  implementasi.**
- **Ukuran:** — (tidak dieksekusi).
- **Risiko:** sedang bila dipaksakan tanpa kunci (tidak ada jalan); rendah bila ditunda
  dengan jujur.
- **Nilai bagi pengguna:** tidak ada di fase ini — dicatat agar Fase 4 tidak menganggap
  "berita" sebagai fitur yang tinggal dibangun.

## F3-D-05 — Kualitas udara: Juhe AQI jangan dipakai (evaluasi OpenAQ/IQAir P2 bila ada kunci)

- **Masalah/Peluang:** Air Quality Index (JuheAPI) **AUTH_REQUIRED** — katalog mencatat
  `auth=none` secara salah; Juhe mewajibkan API key untuk semua interface; dokumentasi
  berbahasa Mandarin; registrasi berbelit; pemeriksa independen (getfreeapis, 2026-10-24)
  mencatat status failing. **Juhe bukan pilihan** meski kunci tersedia.
- **Provider/API:** pengganti kandidat (semua P2, **DOCUMENTATION_ONLY**, butuh API key):
  IQAir, OpenAQ, BreezoMeter (halaman dokumentasi katalog HTTP 200; endpoint tidak
  diuji). **Hanya "butuh kunci — tunda", bukan rencana implementasi.** Alternatif tanpa
  kunci: data kualitas udara BMKG bila ada — **belum diverifikasi, bukan proposal**.
- **Ukuran:** — (tidak dieksekusi).
- **Risiko:** rendah (ditunda dengan benar).
- **Nilai bagi pengguna:** tidak ada di fase ini; kualitas udara tetap celah yang
  menunggu kunci.

## F3-D-06 — Terjemahan: kontinjensi bila `libretranslate.de` berubah kebijakan

- **Masalah/Peluang:** CORE-11 bergantung pada satu instansi publik LibreTranslate
  (`libretranslate.de`) — instansi publik dapat berubah kebijakan/rate limit tanpa
  pemberitahuan (batasan VWL Fase 2). Tidak ada alternatif keyless lain yang hidup:
  translasi azharimm **UNAVAILABLE** (endpoint nyata mati).
- **Provider/API:** LibreTranslate — **VERIFIED_WITH_LIMITATIONS** (hanya GET
  `/languages` diuji live; `/translate` POST tidak diuji). Kontinjensi: self-host
  LibreTranslate (AGPL-3.0; butuh server — di luar arsitektur HariMu kecuali via
  gateway) atau P2 berkunci (Detect Language, AI Translate text API —
  **DOCUMENTATION_ONLY**, "butuh kunci — tunda").
- **Ukuran:** — (rencana kontinjensi, bukan eksekusi).
- **Risiko:** sedang (satu titik kegagalan; mitigasi saat ini: tidak ada).
- **Nilai bagi pengguna:** keberlanjutan CORE-11; dicatat agar Fase 6 merancang
  provider terjemahan sebagai antarmuka yang dapat diganti, bukan hardcode satu host.

---

# E. PROVIDER FALLBACK — Tambah provider alternatif

> Teks lengkap kategori ini juga ada di `03-PROVIDER-FALLBACKS.md`.
> Urutan mengikuti rekomendasi Fase 2 §12 ("fallback murah" dulu). Semua fallback di sini
> memakai provider **VERIFIED / VERIFIED_WITH_LIMITATIONS**; tidak satu pun memakai
> UNAVAILABLE/AUTH_REQUIRED/REJECTED.

## F3-E-01 — Frankfurter (langsung) → CORE-13 Kurs

- **Masalah/Peluang:** CORE-13 mati bila gateway belum dikonfigurasi, padahal kurs
  Frankfurter gratis **termasuk komersial** dan tanpa kunci.
- **Provider/API:** Frankfurter (`api.frankfurter.dev/v1/latest`) — **VERIFIED** (200,
  EUR→USD 1,0894, 30 Nov 2026; v1 hidup, v2 tersedia; data ECB hari kerja).
  Batasan: tidak ada yang material.
- **Ukuran:** kecil (1 repository langsung + pemilih sumber gateway/langsung; reuse UI
  CORE-13).
- **Risiko:** rendah (provider paling bersih di shortlist; gratis komersial pula).
- **Nilai bagi pengguna:** tinggi — kurs berfungsi tanpa gateway; fallback termurah
  di seluruh inisiatif (prioritas #1 Fase 2).

## F3-E-02 — Currency-api (langsung) → CORE-13 Kurs (fallback kedua)

- **Masalah/Peluang:** Satu fallback saja masih satu titik kegagalan (Frankfurter down
  = kurs mati). Currency-api memberi 150+ mata uang (Frankfurter memakai ECB — cakupan
  mata uang perlu dicek per pasangan).
- **Provider/API:** Currency-api (`cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/…`)
  — **VERIFIED_WITH_LIMITATIONS** (200 via curl, data 30 Nov 2026 segar). Batasan:
  repo bermigrasi ke `exchange-api` (F3-D-03); **flakiness CDN** (urllib timeout 20 dtk
  pada percobaan pertama; curl 200 dalam 0,74 dtk) — klien wajib retry + timeout
  (F3-F-03); klaim katalog "No Rate Limits" **tidak terbukti**.
- **Ukuran:** kecil (repository kedua + urutan fallback Frankfurter → Currency-api).
- **Risiko:** rendah–sedang (flakiness CDN; mitigasi: retry + timeout).
- **Nilai bagi pengguna:** sedang — ketahanan kurs + cakupan mata uang lebih luas.

## F3-E-03 — Free Dictionary (langsung) → CORE-14 Kamus

- **Masalah/Peluang:** Sama dengan F3-E-01 untuk kamus: CORE-14 mati tanpa gateway,
  padahal Free Dictionary gratis selamanya dan tanpa kunci.
- **Provider/API:** Free Dictionary (`api.dictionaryapi.dev/api/v2/entries/en/hello`) —
  **VERIFIED** (200, definisi + phonetics/meanings/synonyms, 2.007 B). Batasan:
  "is—and always will be—free", tanpa kunci; tidak ada.
- **Ukuran:** kecil (1 repository langsung; reuse UI CORE-14 + peningkatan F3-B-02).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** tinggi — kamus berfungsi tanpa gateway; fallback termurah
  kedua (prioritas #1 Fase 2).

## F3-E-04 — Wiktionary (langsung) → CORE-14 Kamus (fallback kedua)

- **Masalah/Peluang:** Free Dictionary tidak punya entri untuk semua kata/bahasa.
  Wiktionary (MediaWiki) adalah kamus kolaboratif terbesar — fallback alami.
- **Provider/API:** Wiktionary (`en.wiktionary.org/w/api.php`) — **VERIFIED_WITH_LIMITATIONS**
  (200, hasil pencarian "hello", 661 B). Batasan: **UA deskriptif wajib**, serial,
  error `ratelimited` bila dibatasi, cache hasil; konten CC BY-SA.
- **Ukuran:** kecil–sedang (repository kedua + mapping respons MediaWiki yang berbeda
  format dari Free Dictionary).
- **Risiko:** rendah–sedang (format respons berbeda; UA wajib — F3-F-07).
- **Nilai bagi pengguna:** sedang — menutup kata yang tidak ada di Free Dictionary.

## F3-E-05 — Quran-api / fawazahmed0 (langsung) → NUS-10 Al-Qur'an

- **Masalah/Peluang:** NUS-10 bergantung pada satu host Vercel perseorangan
  (`quran-api-id.vercel.app`). Bila host itu mati (pola umum: 19/102 mati di sapuan
  2026-11-26), tool Qur'an mati total.
- **Provider/API:** Quran-api (`cdn.jsdelivr.net/gh/fawazahmed0/quran-api@1/editions.json`)
  — **VERIFIED** (200, 239.987 B, 90+ bahasa / 440+ terjemahan). Batasan: file JSON
  statis per edisi (bukan REST dinamis); **pin versi `@1`**; katalog `https=no` salah.
  Bonus: fallback ini sekaligus memberi 440+ terjemahan (F3-B-03).
- **Ukuran:** kecil–sedang (repository kedua + pemilih edisi; cache edisi — F3-F-02).
- **Risiko:** rendah (jsDelivr CDN stabil; file statis tidak bisa "mati sebagian").
- **Nilai bagi pengguna:** tinggi — ketahanan tool Qur'an + terjemahan terbanyak.

## F3-E-06 — Quran Cloud (langsung) → NUS-10 Al-Qur'an (fallback kedua)

- **Masalah/Peluang:** Lapisan fallback kedua untuk Qur'an (bila quran-api-id dan
  Quran-api sama-sama bermasalah).
- **Provider/API:** Quran Cloud (`api.alquran.cloud/v1/surah/1`) — **VERIFIED** (200,
  Al-Fatihah, 1.845 B). Batasan: lisensi/ketentuan tidak dapat diekstrak dari halaman
  docs (Fase 11 menilai sebelum promosi sebagai sumber utama — sebagai fallback
  darurat dapat diterima dengan atribusi).
- **Ukuran:** kecil (repository ketiga; format edisi/surah berbeda — mapping terpisah).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang — ketahanan berlapis untuk tool harian terpenting.

## F3-E-07 — Alquran firebaseio / bachors → NUS-10 (fallback ketiga, data tertua)

- **Masalah/Peluang:** Lapisan terakhir bila semua di atas gagal. Data tertua, tetapi
  tetap 114 surah lengkap.
- **Provider/API:** `al-quran-8d642.firebaseio.com/data.json` — **VERIFIED** (200,
  85.519 B, 114 surah: arti, asma, audio, jumlah ayat). Batasan: **data lebih tua
  dari NUS-10**; Firebase Realtime DB publik milik perseorangan.
- **Ukuran:** kecil (repository keempat; prioritas terakhir).
- **Risiko:** rendah (hanya dipakai bila 3 di atas gagal).
- **Nilai bagi pengguna:** rendah–sedang — ketahanan ekstrem; nilai nyata hanya saat
  darurat.

## F3-E-08 — Nominatim (langsung) → geocode gateway (CORE-12 `weatherAtPlace`)

- **Masalah/Peluang:** CORE-12 memakai geocode gateway untuk nama kota. Bila gateway
  mati/belum dikonfigurasi, pengguna hanya bisa memasukkan koordinat manual.
- **Provider/API:** Nominatim (`nominatim.openstreetmap.org/search`) —
  **VERIFIED_WITH_LIMITATIONS** (200, geocode Jakarta, 463 B). Batasan: **maks
  1 req/detik**; **UA/Referer wajib**; atribusi OSM; ODbL; **larang autocomplete,
  query sistematis, scraping detail, jual hasil**; aplikasi harus bisa ganti layanan
  tanpa update + proxy/cache disarankan.
- **Ukuran:** kecil–sedang (repository geocode langsung + throttle 1 req/detik +
  atribusi OSM di UI).
- **Risiko:** sedang (pelanggaran usage policy = diblokir; mitigasi: throttle ketat +
  cache + jangan pakai untuk autocomplete — ketik lalu cari, bukan per-karakter).
- **Nilai bagi pengguna:** tinggi — nama kota berfungsi tanpa gateway; prasyarat
  F3-C-07.

## F3-E-09 — BigDataCloud (langsung) → geocode client-side (reverse-geocode)

- **Masalah/Peluang:** Reverse-geocode (koordinat → nama tempat) tanpa kunci untuk
  pelengkap Nominatim; berguna bila Nominatim dibatasi.
- **Provider/API:** BigDataCloud (`api.bigdatacloud.net/data/reverse-geocode-client`) —
  **VERIFIED_WITH_LIMITATIONS** (200, reverse-geocode Jakarta, 2.773 B). Batasan:
  URL docs lama 404 (dokumentasi pindah); batas/lisensi UNVERIFIED.
- **Ukuran:** kecil (endpoint reverse saja; tanpa autocomplete).
- **Risiko:** rendah–sedang (batas/lisensi belum terverifikasi — Fase 11 menilai
  sebelum promosi luas).
- **Nilai bagi pengguna:** rendah–sedang — pelengkap geocode; nilai mandiri kecil.

## F3-E-10 — Sekolah devapi.id (langsung) → NUS-07 Cari Sekolah

- **Masalah/Peluang:** NUS-07 bergantung pada satu host Vercel
  (`api-sekolah-indonesia.vercel.app`). Duplikat sekolah sudah terverifikasi hidup.
- **Provider/API:** API Data Sekolah Seluruh Indonesia (`sekolah.devapi.id/sekolah`) —
  **VERIFIED** (200, 12.423 B, `data[]` sekolah negeri/swasta). Batasan: paginasi
  tidak terdokumentasi pada respons uji; pola paging perlu dicek sebelum dipakai.
- **Ukuran:** kecil (repository kedua + mapping `data[]`; paging dicek dulu).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang — ketahanan pencarian sekolah; keputusan kanonik
  (NUS-07 tetap kanonik — Fase 2 §10; fallback hanya bila kanonik gagal).

## F3-E-11 — Kode Pos vanmason (langsung) → CORE-16 Kode Pos & Wilayah

- **Masalah/Peluang:** CORE-16 bergantung pada satu host (`alamat.thecloudalert.com`).
  Vanmason memberi arah sebaliknya: kode pos → kelurahan/kecamatan.
- **Provider/API:** Kode Pos vanmason (`nbc.vanmason.web.id/service/kodepos/42173`) —
  **VERIFIED** (200, 655 B, kelurahan + kecamatan per kode pos). Batasan: host
  perseorangan (web.id), tanpa SLA.
- **Ukuran:** kecil (repository kedua; arah pencarian berbeda — kode pos sebagai input).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang — ketahanan + arah pencarian baru (dari kode pos,
  bukan hanya dari nama).

## F3-E-12 — Lyrics.ovh (langsung) → Lirik azharimm (F3-A-02)

- **Masalah/Peluang:** Lirik azharimm adalah provider tunggal berisiko (4 deployment
  saudara mati). Tanpa fallback, fitur lirik mati bersama providernya.
- **Provider/API:** Lyrics.ovh (`api.lyrics.ovh/v1/{artist}/{title}`) — **VERIFIED**
  (200, lirik "Yellow"). Batasan: butuh artis + judul persis (tanpa pencarian) —
  alurnya: search azharimm dulu (memberi artis+judul) → bila detail gagal, coba
  Lyrics.ovh dengan artis+judul yang sama; batas/lisensi UNVERIFIED.
- **Ukuran:** kecil (bagian dari F3-A-02; dicatat terpisah agar urutan fallback eksplisit).
- **Risiko:** rendah (mekanisme sudah didefinisikan).
- **Nilai bagi pengguna:** sedang — ketahanan fitur lirik.

## F3-E-13 — Jadwal Sholat statically / lakuapik → CORE-15 (cadangan luring saja)

- **Masalah/Peluang:** Satu-satunya fallback sholat + satu-satunya kandidat offline-cache.
  Lihat F3-C-02 untuk detail (file Desember 2026 masih 404).
- **Provider/API:** `cdn.statically.io/gh/lakuapik/jadwalsholatorg/…` —
  **VERIFIED_WITH_LIMITATIONS**. Batasan: file bulanan tidak terjamin terbit;
  cakupan kota mengikuti isi repo.
- **Ukuran:** sedang (bagian dari F3-C-02).
- **Risiko:** sedang (tidak layak sumber utama).
- **Nilai bagi pengguna:** tinggi sebagai cadangan luring — tetapi jujur: nilainya
  terbatas bila file bulan berjalan belum terbit.

## F3-E-14 — EuroRates (langsung) → CORE-13 Kurs (opsional, pasangan EUR saja)

- **Masalah/Peluang:** Lapisan ketiga kurs, khusus pasangan EUR.
- **Provider/API:** EuroRates (`euroratesapi.dev/exchange-rate`) — **VERIFIED** (200,
  kurs EUR lengkap, 29.973 B). Batasan: **hanya pasangan EUR**; dokumentasi minimal
  (halaman docs tidak memuat ketentuan); batas/lisensi UNVERIFIED.
- **Ukuran:** kecil.
- **Risiko:** rendah (opsional; hanya dipakai untuk pasangan EUR bila dua di atas gagal).
- **Nilai bagi pengguna:** rendah — nilai marjinal kecil; **boleh di-skip bila Fase 4
  menilai 2 fallback kurs sudah cukup**.

## F3-E-15 — LibreTranslate langsung → CORE-11 Terjemah (bila gateway mati)

- **Masalah/Peluang:** CORE-11 mati tanpa gateway. Instansi publik LibreTranslate dapat
  dipanggil langsung — tetapi `/translate` (POST) **belum diuji live** di Fase 2.
- **Provider/API:** LibreTranslate (`libretranslate.de`) — **VERIFIED_WITH_LIMITATIONS**
  (hanya GET `/languages` diuji live, 200, 20.936 B). Batasan: `/translate` POST
  tidak diuji — **wajib uji di Fase 13 sebelum dipakai**; instansi publik dapat berubah
  kebijakan; AGPL-3.0; teks pengguna dikirim ke pihak ketiga (privasi — F3-H-03).
- **Ukuran:** sedang (repository langsung + uji POST + consent).
- **Risiko:** sedang–tinggi (endpoint inti belum teruji; jangan jadikan fallback
  "otomatis" sebelum uji lolos).
- **Nilai bagi pengguna:** sedang — terjemahan tanpa gateway; nilai tertunda sampai uji
  POST lolos.

## F3-E-16 — Open-Meteo langsung → CORE-12 Cuaca (HANYA bila non-komersial)

- **Masalah/Peluang:** Cuaca langsung tanpa gateway — tetapi **terikat keputusan
  komersial** (F3-D-01).
- **Provider/API:** Open-Meteo (`api.open-meteo.com/v1/forecast`) —
  **VERIFIED_WITH_LIMITATIONS** (200, 25,6 °C/92% Jakarta). Batasan: **non-komersial
  saja + CC BY 4.0 + <10.000/hari, 5.000/jam, 600/menit**; aplikasi berlangganan/
  beriklan = komersial → wajib langganan berbayar; atribusi wajib.
- **Ukuran:** kecil (repository langsung + guard komersial di kode: jangan panggil
  langsung bila flag monetisasi aktif).
- **Risiko:** tinggi bila keputusan komersial belum diambil (pelanggaran lisensi);
  rendah bila keputusan sudah ada dan guard diterapkan.
- **Nilai bagi pengguna:** tinggi bila non-komersial (cuaca tanpa gateway); **dilarang
  bila monetisasi** — keputusan Fase 4/11 adalah prasyarat.

---

# F. ARCHITECTURE IMPROVEMENTS — Provider infra, networking, caching, state, integrasi API

> Kategori ini adalah prasyarat bagi hampir semua proposal A–E. Tanpa F-01/F-02/F-03,
> setiap tool API baru mengulang 4 masalah yang sama (baseline §5, §11 R2–R4).
> Desain rinci adalah pekerjaan Fase 6 (Agent 6); di sini hanya peluang + arah.

## F3-F-01 — Lapisan HTTP bersama (satu OkHttpClient + interceptor + logging + connectivity)

- **Masalah/Peluang:** 4 `OkHttpClient` terpisah (Nusantara 15/20/25 dtk, Prayer 15/15/20,
  Area 15/15/20, AiClient 20/180/180 + call 300 dtk) dengan timeout dan retry yang
  berbeda; tanpa interceptor, logging terpusat, cache, atau pengecekan konektivitas
  (`ConnectivityManager` tidak dipakai di kode main — baseline §5.1).
- **Provider/API:** semua (tidak terikat satu provider).
- **Ukuran:** besar (satu klien bersama + interceptor + logging + pemeriksaan koneksi;
  migrasi 4 klien bertahap; wajib uji regresi 14 tool IN_USE + 26 tool cloud).
- **Risiko:** sedang–tinggi (menyentuh semua tool API; migrasi harus bertahap per klien,
  bukan big-bang).
- **Nilai bagi pengguna:** tinggi (tidak langsung terlihat) — perilaku jaringan konsisten,
  error lebih jelas, dan semua perbaikan berikut (retry/cache/rate-limit) cukup ditulis
  sekali.

## F3-F-02 — Cache respons API (Room/OkHttp + TTL per provider)

- **Masalah/Peluang:** Tidak satu pun klien mengonfigurasi `OkHttpClient.cache()`;
  tidak ada cache respons, TTL, atau invalidasi (baseline §5.2). Setiap buka layar =
  panggilan baru. Gateway melakukan caching di sisi server (KV: geocode 30 hari, kurs
  12 jam, kamus 7 hari) — satu-satunya caching di seluruh jalur API. Data statis
  (Qur'an, pahlawan, gunung, jadwal sholat) diunduh ulang tanpa alasan.
- **Provider/API:** semua; prioritas TTL: Qur'an/pahlawan/gunung = panjang (data statis);
  kurs = 12 jam (menyamai gateway); kamus = 7 hari (menyamai gateway); cuaca/gempa =
  pendek (menit–jam).
- **Ukuran:** besar (tabel Room baru + Migration + skema — baseline §6.1: migrasi wajib
  eksplisit; atau OkHttp `Cache` + `Cache-Control` bila provider mengirim header —
  dua jalur, putuskan di Fase 6).
- **Risiko:** sedang (risiko data basi bila TTL salah; mitigasi: TTL per provider +
  invalidasi manual + penanda "data per {waktu}" di UI — F3-G-03).
- **Nilai bagi pengguna:** tinggi — hemat kuota, lebih cepat, dan fondasi mode offline
  (F3-F-05).

## F3-F-03 — Retry + backoff terpadu (Nusantara/Prayer/Area)

- **Masalah/Peluang:** Nusantara/Prayer/Area **tanpa retry** (baseline §5.1); AiClient
  punya retry maks 2× dengan backoff eksponensial + hormati `retry-after`. Gagal
  sesaat (timeout 20 dtk Currency-api pada percobaan pertama Fase 2) = gagal total
  bagi pengguna.
- **Provider/API:** semua; pola yang sudah terbukti di AiClient dipakai sebagai acuan.
- **Ukuran:** sedang (kebijakan retry di lapisan bersama F3-F-01; tanpa itu, perbaikan
  harus diulang per klien).
- **Risiko:** rendah–sedang (jangan retry auth failure tanpa henti; jangan retry
  429 tanpa hormati `retry-after`; jangan retry request tidak aman).
- **Nilai bagi pengguna:** sedang–tinggi — kegagalan sesaat yang paling sering
  (jaringan fluktuatif) berubah dari "gagal" menjadi "berhasil setelah 1 retry".

## F3-F-04 — Provider registry + health tracking + fallback otomatis

- **Masalah/Peluang:** Keputusan kanonik vs fallback Fase 2 §10 (sekolah, Qur'an, kode
  pos, sholat, kurs, kamus, cuaca, terjemahan, geocode, lirik, F1, negara) saat ini
  hanya ada di dokumen — tidak ada di kode. Tidak ada yang mendeteksi provider mati
  (pola R1: 19/102 mati diam-diam) atau beralih otomatis ke fallback.
- **Provider/API:** semua (tabel kanonik + fallback per fungsi dari Fase 2 §10).
- **Ukuran:** besar (registry provider + pemeriksaan kesehatan berkala + pemilihan
  otomatis + status di UI/diagnostik; Room baru untuk riwayat kesehatan — Migration
  wajib).
- **Risiko:** sedang–tinggi (jangan over-engineering: registry sederhana per fungsi
  sudah cukup; jangan bangun "framework API" tanpa manfaat terukur — Aturan direktif).
- **Nilai bagi pengguna:** tinggi — tool yang "tiba-tiba mati" menjadi tool yang
  "beralih sendiri ke cadangan"; ini jawaban arsitektural atas risiko R1.

## F3-F-05 — Offline-cache untuk data statis (jadwal sholat, Qur'an, daftar statis)

- **Masalah/Peluang:** Tidak ada mode offline untuk tool API mana pun (baseline §5.3).
  Satu-satunya kandidat offline-cache adalah C04 (jadwal sholat statically) — dan
  data statis lain (Qur'an per surah, pahlawan, gunung, doa) juga layak di-cache.
- **Provider/API:** C04 (F3-C-02/F3-E-13) + NUS-10 + NUS-04/05/06.
- **Ukuran:** sedang (bagian dari F3-F-02; di sini dicatat sebagai perilaku offline:
  tampilkan data cache dengan penanda "luring — data per {tanggal}").
- **Risiko:** rendah–sedang (penanda kejujuran wajib — jangan tampilkan data basi
  sebagai data baru; Aturan 4 direktif).
- **Nilai bagi pengguna:** tinggi — tool harian (sholat, Qur'an, doa) tetap berguna
  tanpa internet; ini satu-satunya "offline" yang jujur dan layak di fase ini.

## F3-F-06 — Rate-limit client-side (throttle per provider)

- **Masalah/Peluang:** Batasan ketat yang sudah dipetakan Fase 2 tidak ditegakkan di
  klien: Nominatim 1 req/detik, MusicBrainz 1 req/detik, Open Trivia 1 req/5 detik/IP,
  Open Food Facts 15 req/menit (produk) / 10 req/menit (pencarian), Open Topo Data
  1 call/detik + 1.000/hari, OpenSky 400 kredit/hari (anonim), LanguageTool 20 req/menit.
  Pelanggaran = IP diblokir (MusicBrainz) atau 429.
- **Provider/API:** semua provider di atas (batas dari bukti Fase 2).
- **Ukuran:** sedang (throttle + antrean per host di lapisan bersama; hormati 429 +
  `retry-after`).
- **Risiko:** rendah (throttle hanya menunda, tidak mengubah hasil).
- **Nilai bagi pengguna:** sedang — mencegah blokir yang mematikan tool untuk semua
  pengguna; mencegah 429 yang terlihat sebagai "error misterius".

## F3-F-07 — User-Agent + atribusi terpusat

- **Masalah/Peluang:** UA deskriptif wajib untuk Wikipedia, Wiktionary, Nominatim,
  MusicBrainz, Open Food Facts, NWS; atribusi wajib untuk Sunrise-Sunset, RainViewer,
  Open-Meteo (CC BY 4.0), OpenLigaDB/Open Food Facts/Nominatim (ODbL),
  Wikipedia/Wiktionary (CC BY-SA). Saat ini tidak ada UA/atribusi terpusat — setiap
  tool baru berisiko lupa.
- **Provider/API:** semua provider di atas.
- **Ukuran:** kecil–sedang (1 konstanta UA `HariMu/1.0 (contact)` + komponen atribusi
  di UI hasil + catatan di `docs/LICENSES.md`).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** rendah langsung; tinggi untuk keberlanjutan (mencegah blokir
  + memenuhi lisensi — Fase 11).

## F3-F-08 — Pagination terpadu (pola NUS-03/NUS-07 diperluas)

- **Masalah/Peluang:** NUS-03 memakai Paging (desa) dan NUS-07 paging manual (5/halaman)
  — pola sudah ada tetapi tidak dipakai di tempat yang membutuhkan: CORE-16 (503 KB
  tanpa paging, F3-C-03) dan hasil pencarian Wikipedia/lirik (daftar panjang).
- **Provider/API:** CORE-16, Wikipedia, lirik, sekolah (C01 — paging belum terdokumentasi).
- **Ukuran:** sedang (komponen paging bersama + batas halaman per provider).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang — daftar panjang menjadi cepat + hemat data.

## F3-F-09 — Validasi respons + error mapping terpadu

- **Masalah/Peluang:** `NusantaraHttp` memetakan 3 jenis error (HTTP / INVALID_RESPONSE /
  NETWORK) dengan pesan id/en — tetapi hanya untuk Nusantara. Tool baru (dan gateway)
  memakai pemetaan berbeda. Bukti Fase 2 menunjukkan pola error yang menipu: REST
  Countries mengembalikan **HTTP 200 berisi payload error** (`version_deprecated`) —
  klien yang hanya cek status akan mengira sukses.
- **Provider/API:** semua (kontrak: cek isi, bukan hanya status; petakan 429/401/403/
  5xx ke pesan + aksi yang berbeda).
- **Ukuran:** sedang (kontrak error bersama di lapisan F3-F-01; uji dengan respons
  nyata Fase 2 — mis. payload error REST Countries sebagai fixture).
- **Risiko:** rendah–sedang.
- **Nilai bagi pengguna:** sedang — error yang jujur dan dapat ditindaklanjuti
  ("provider mati — coba cadangan" vs "tidak ada internet").

## F3-F-10 — Pengaturan provider + diagnostik API (Settings)

- **Masalah/Peluang:** Settings saat ini **tidak punya** pengaturan timeout, retry,
  cache API, pemilihan provider, API key pengguna, pemilihan endpoint Nusantara, mode
  offline, atau diagnostik API (baseline §7 — 15 kunci DataStore, tidak satu pun
  untuk hal di atas). Pengguna dan pengembang buta terhadap kesehatan provider.
- **Provider/API:** semua (layar diagnostik: status tiap provider, terakhir dicek,
  terakhir berhasil; pemilih kanonik/fallback bila lebih dari satu).
- **Ukuran:** sedang (1 layar diagnostik + kunci DataStore baru; tanpa mengubah
  perilaku default).
- **Risiko:** rendah (diagnostik read-only; pemilih provider bersifat opt-in).
- **Nilai bagi pengguna:** sedang — transparansi + jalan keluar saat provider mati;
  nilai pengembang (debugging) lebih besar daripada nilai pengguna akhir.

---

# G. USER EXPERIENCE IMPROVEMENTS — Usability, navigasi, discoverability, aksesibilitas, onboarding, error handling, konfigurasi

> Teks lengkap kategori ini juga ada di `03-UX-OPPORTUNITIES.md`.

## F3-G-01 — Penempatan tool baru (grup CORE/NUSANTARA; tanpa grup baru)

- **Masalah/Peluang:** 17 fitur baru (kategori A) harus ditempatkan tanpa mengacaukan
  navigasi (5 tab: Beranda, Katalog, Favorit, Riwayat, Pengaturan; Nusantara bukan tab).
  Grup baru tanpa justifikasi dilarang (direktif).
- **Provider/API:** — (keputusan IA, bukan provider).
- **Usulan penempatan:** CORE: Wikipedia (A-01), Kuis Trivia (A-03), Matahari (A-04),
  Info Pangan (A-05), Inspirasi Harian (A-14), Data Negara (A-15), Elevasi (A-17);
  NUSANTARA: Gempa Global (A-06), Hasil Liga (A-07), Data F1 (A-08);
  AUDIO: Lirik (A-02), Radio (A-09), Metadata Musik (A-10), Cek Tata Bahasa (A-11,
  berbasis teks — atau CORE; putuskan di Fase 12);
  CORE (cuaca): Radar (A-13 — bila diputuskan), Data Penerbangan (A-12 — atau grup
  baru? tidak — CORE).
- **Ukuran:** sedang (keputusan Fase 12; implementasi mengikuti tiap tool).
- **Risiko:** rendah (keputusan, bukan kode).
- **Nilai bagi pengguna:** sedang — tool baru yang tidak ditemukan = tool yang tidak ada.

## F3-G-02 — Sorotan "Baru" di Beranda + pencarian (discoverability)

- **Masalah/Peluang:** 182 tool sudah sulit ditemukan; 17 tool baru akan tenggelam
  tanpa sorotan. Pencarian registry sudah ada (tokenisasi + peringkat 0–4) — tetapi
  tidak ada cara melihat "apa yang baru".
- **Provider/API:** —.
- **Ukuran:** kecil (badge "Baru" + seksi sorotan di Beranda + indeks pencarian
  mencakup tool baru sejak hari pertama).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang — tool baru langsung terlihat; nilai turun bila
  badge tidak pernah dicabut (atur kedaluwarsa badge, mis. 2 rilis).

## F3-G-03 — Kesegaran data di UI (tanggal + sumber di setiap hasil API)

- **Masalah/Peluang:** Hasil API tidak selalu menampilkan kapan datanya diambil.
  Kurs menampilkan tanggal (CORE-13 sudah); cuaca/gempa/kamus tidak selalu. Data basi
  (mis. C04 bulan lalu, cache lama) harus terlihat sebagai basi — Aturan 4.
- **Provider/API:** semua (penanda "data per {tanggal/waktu} • sumber {provider}").
- **Ukuran:** kecil–sedang (komponen hasil bersama + field waktu di repository).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang–tinggi — kejujuran data adalah kepercayaan; tanpa
  ini, cache (F3-F-02) menjadi sumber kebingungan.

## F3-G-04 — Error state yang membedakan penyebab + tombol "coba provider lain"

- **Masalah/Peluang:** Layar Nusantara sudah punya kartu error + tombol coba lagi —
  tetapi tidak membedakan "tidak ada internet" vs "provider mati" vs "rate limit".
  Pengguna menekan "coba lagi" berulang kali untuk provider yang mati.
- **Provider/API:** semua (memakai pemetaan F3-F-09 + registry F3-F-04).
- **Ukuran:** sedang (3 varian error + aksi kontekstual: "coba cadangan" bila fallback
  tersedia; "periksa koneksi" bila offline; "coba lagi nanti" bila 429).
- **Risiko:** rendah–sedang.
- **Nilai bagi pengguna:** sedang–tinggi — error yang dapat ditindaklanjuti mengubah
  frustrasi menjadi "oh, pakai cadangan saja".

## F3-G-05 — Onboarding gateway + mode tanpa-gateway untuk tool ber-fallback

- **Masalah/Peluang:** 26 tool cloud mati dengan `ai_not_configured` bila gateway belum
  disiapkan; tidak ada panduan di aplikasi untuk menyiapkan gateway (URL ditempel
  manual di Pengaturan → AI Gateway). Pengguna baru melihat 4 tool utilitas
  (CORE-11/12/13/14) mati tanpa tahu mengapa.
- **Provider/API:** gateway + fallback langsung (F3-E-01/E-03/E-15/E-16).
- **Ukuran:** sedang (kartu penyiapan gateway di Beranda/Pengaturan + penjelasan
  "tool ini bekerja tanpa gateway" bila fallback tersedia + tautan ke panduan).
- **Risiko:** rendah–sedang (jangan memaksa pengguna menyiapkan gateway untuk tool
  yang punya fallback — urutan: fallback dulu, gateway sebagai peningkatan).
- **Nilai bagi pengguna:** tinggi — aktivasi: dari "4 tool mati" menjadi "4 tool
  berfungsi, 22 tool cloud menunggu penyiapan".

## F3-G-06 — Penanda bahasa + terjemahkan hasil (konten Inggris)

- **Masalah/Peluang:** Open Trivia, Wikipedia EN, JokeAPI, dan sebagian kamus
  mengembalikan konten Inggris. Pengguna Indonesia mendapat konten yang tidak
  dipahami tanpa penanda.
- **Provider/API:** Open Trivia, Wikipedia EN, JokeAPI (semua VERIFIED) + CORE-11
  (terjemah) sebagai aksi lanjutan.
- **Ukuran:** kecil–sedang (badge bahasa di hasil + tombol "terjemahkan" yang
  memanggil CORE-11; tanpa terjemahan otomatis — pengguna memilih).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang — konten Inggris menjadi dapat dipakai, bukan
  diabaikan.

## F3-G-07 — Loading / empty / retry konsisten untuk tool API baru

- **Masalah/Peluang:** Pola Nusantara sudah benar (loading, kartu error + coba lagi,
  teks id/en, catatan sumber) — tetapi setiap tool baru berisiko mengulang dari nol
  atau menyimpang. Aturan design system sudah ada (tanpa angka/progres palsu).
- **Provider/API:** semua tool baru.
- **Ukuran:** kecil (checklist pola + reuse komponen `ToolScreen`/`ToolResultCard`;
  tanpa komponen baru bila reuse disiplin).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang — konsistensi adalah kepercayaan; loading palsu
  adalah pelanggaran Aturan 4.

## F3-G-08 — Aksesibilitas hasil API (TalkBack, ukuran teks, kontras)

- **Masalah/Peluang:** Hasil API adalah teks dinamis (daftar, definisi, lirik) —
  berisiko tidak terbaca TalkBack bila memakai komponen kustom tanpa `semantics`.
  Aturan design system sudah mewajibkan target sentuh ≥48dp dan
  `collectAsStateWithLifecycle()` (beberapa layar masih memakai `collectAsState()` —
  baseline §8).
- **Provider/API:** semua tool baru.
- **Ukuran:** kecil (audit aksesibilitas per layar baru; tanpa perubahan arsitektur).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang — pengguna TalkBack mendapat hasil yang sama
  dengan pengguna lain.

## F3-G-09 — Diagnostik provider di Pengaturan (kesehatan, terakhir dicek)

- **Masalah/Peluang:** Sama dengan F3-F-10 dari sisi pengguna: pengguna tidak tahu
  provider mana yang mati dan sejak kapan. Lihat F3-F-10 (implementasi) — di sini
  dicatat sebagai kebutuhan UX: layar yang jujur dan dapat dibaca pengguna biasa,
  bukan log teknis.
- **Provider/API:** semua.
- **Ukuran:** sedang (bagian dari F3-F-10).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang — transparansi + jalan keluar.

---

# H. SECURITY AND PRIVACY IMPROVEMENTS — Kredensial, data, permission, privasi, keamanan API

## F3-H-01 — Token instal AI dari DataStore plaintext → SecretBox

- **Masalah/Peluang:** Token instal gateway disimpan **plaintext di DataStore biasa**
  (baseline §5.4; komentar kode menyebut disengaja karena dapat dicabut server).
  Bila perangkat di-root, token dapat diambil dan dipakai menyalahgunakan kuota gateway.
- **Provider/API:** AI Gateway (token HMAC-SHA256 `INSTALL_TOKEN_SECRET`, TTL 30 hari).
- **Ukuran:** sedang (pindah ke SecretBox — AES-256-GCM, kunci master AndroidKeyStore —
  yang sudah dipakai `CloudCredentialStore`; migrasi token lama + uji).
- **Risiko:** sedang (migrasi kredensial — jangan sampai token hilang dan pengguna
  harus install ulang; uji migrasi di Fase 13).
- **Nilai bagi pengguna:** sedang (keamanan; tidak terlihat) — tetapi ini satu-satunya
  kredensial plaintext di aplikasi.

## F3-H-02 — Kunci API tidak pernah di APK (P2 hanya via gateway / kunci pengguna)

- **Masalah/Peluang:** 47 baris P2 semuanya butuh API key. Aturan 6 direktif melarang
  kunci di APK. Tanpa pagar yang eksplisit, implementasi P2 di masa depan berisiko
  menanam kunci di kode.
- **Provider/API:** semua P2 (DOCUMENTATION_ONLY) — lihat §10.
- **Ukuran:** kecil (kebijakan + guard: kunci P2 hanya sebagai `wrangler secret` di
  Worker atau kunci dari pengguna di SecretBox; tinjau di Fase 11/16).
- **Risiko:** rendah (kebijakan, bukan kode — tetapi wajib ditulis sebelum P2 apa pun
  dipertimbangkan).
- **Nilai bagi pengguna:** tinggi (tidak terlihat) — mencegah kebocoran kredensial
  massal lewat APK yang didistribusikan publik.

## F3-H-03 — Consent + pengungkapan pengiriman data ke pihak ketiga

- **Masalah/Peluang:** Beberapa tool mengirim input pengguna ke pihak ketiga: teks
  terjemahan (LibreTranslate), lokasi/koordinat (Nominatim, BigDataCloud, Open-Meteo,
  geocode gateway), kata kamus (Free Dictionary/Wiktionary), judul lagu (lirik).
  Pola consent sudah ada (`ai_upload_consent`, dialog sekali) — tetapi hanya untuk
  tool gateway, bukan untuk tool REST langsung.
- **Provider/API:** LibreTranslate, Nominatim, BigDataCloud, Open-Meteo, Free Dictionary,
  lirik (azharimm/Lyrics.ovh).
- **Ukuran:** sedang (perluas pola consent ke tool REST langsung yang mengirim input
  pengguna + kalimat pengungkapan di layar tool).
- **Risiko:** rendah–sedang (jangan consent-fatigue: sekali per tool, bukan per
  panggilan).
- **Nilai bagi pengguna:** sedang–tinggi — privasi yang jujur; pengguna tahu datanya
  pergi ke mana sebelum menekan tombol.

## F3-H-04 — User-Agent identifikasi wajib (bukan UA default OkHttp)

- **Masalah/Peluang:** Wikipedia, Wiktionary, Nominatim, MusicBrainz, Open Food Facts,
  NWS mewajibkan UA bermakna; tanpa itu IP dapat diblokir tanpa pemberitahuan.
  OkHttp default UA tidak memenuhi.
- **Provider/API:** semua provider di atas (bagian dari F3-F-07; di sini dicatat
  sebagai kewajiban keamanan/operasional).
- **Ukuran:** kecil (bagian dari F3-F-07).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** rendah langsung; tinggi untuk keberlanjutan.

## F3-H-05 — Batas ukuran respons + parse aman (payload besar)

- **Masalah/Peluang:** Payload besar yang sudah terukur: CORE-16 503 KB, NUS-10
  349 KB/surah, C03 85 KB, FishWatch 243 KB. Tanpa batas, satu respons jahat/besar
  dapat menghabiskan memori (AiClient sudah punya batas: biner 96 MB, unduhan 512 MB —
  klien Nusantara/Prayer/Area tidak punya).
- **Provider/API:** semua (batas per klien + parse lenient yang sudah ada
  `ignoreUnknownKeys = true`).
- **Ukuran:** kecil–sedang (batas ukuran di lapisan bersama + uji payload besar).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang — mencegah crash/OOM dari respons tak terduga.

## F3-H-06 — Tanpa pengecualian cleartext (Universities List tetap ditolak)

- **Masalah/Peluang:** Universities List **REJECTED** — HTTPS gagal, HTTP 200 dengan
  data nyata. Godaan: tambah pengecualian cleartext untuk satu domain. Keputusan
  keamanan (exclusion E1) melarangnya.
- **Provider/API:** Universities List (`universities.hipolabs.com`) — REJECTED.
- **Ukuran:** — (tidak ada pekerjaan; keputusan dipertahankan).
- **Risiko:** rendah bila dipertahankan; tinggi bila dilanggar (membuka cleartext
  untuk pihak ketiga).
- **Nilai bagi pengguna:** tidak langsung — keamanan transport tetap utuh.

## F3-H-07 — Atribusi + lisensi di UI dan `docs/LICENSES.md`

- **Masalah/Peluang:** Lisensi yang wajib dipenuhi: CC BY-SA (Wikipedia, Wiktionary,
  Open Trivia), ODbL (Nominatim, OpenLigaDB, Open Food Facts), CC BY 4.0 (Open-Meteo),
  atribusi wajib (Sunrise-Sunset, RainViewer, City Bikes). Atribusi saat ini hanya
  ditampilkan di ringkasan hasil tool NUS (baseline §5.4) — tidak sistematis.
- **Provider/API:** semua provider di atas.
- **Ukuran:** kecil (komponen atribusi di hasil + pembaruan `docs/LICENSES.md`
  oleh Agent 14).
- **Risiko:** rendah bila dilakukan sejak awal; tinggi bila dilupakan (pelanggaran
  lisensi).
- **Nilai bagi pengguna:** rendah langsung; tinggi untuk legalitas.

## F3-H-08 — Hak cipta lirik (tampilkan sebagai kutipan + atribusi)

- **Masalah/Peluang:** Lirik lagu berhak cipta. Menampilkan lirik penuh tanpa
  atribusi/konteks berisiko hukum; Fase 11 harus menilai sebelum rilis.
- **Provider/API:** Lirik azharimm + Lyrics.ovh (keduanya VERIFIED; batas/lisensi
  Lyrics.ovh UNVERIFIED).
- **Ukuran:** kecil (atribusi + catatan sumber di layar lirik; jangan simpan lirik
  ke file output tanpa penanda sumber).
- **Risiko:** sedang (penilaian hukum Fase 11 adalah prasyarat rilis fitur lirik).
- **Nilai bagi pengguna:** tidak langsung — keberlanjutan fitur lirik.

---

# I. PERFORMANCE IMPROVEMENTS — Efisiensi network, caching, pagination, memori, responsivitas

## F3-I-01 — Cache sebagai efisiensi jaringan (bagian dari F3-F-02)

- **Masalah/Peluang:** Tanpa cache, setiap buka layar = panggilan baru (baseline §5.2).
  Dampak kinerja terbesar di seluruh inisiatif adalah F3-F-02 — di sini dicatat dari
  sisi kinerja: kurangi request berulang untuk data yang tidak berubah (Qur'an, doa,
  pahlawan, gunung, kurs 12 jam, kamus 7 hari — TTL menyamai gateway).
- **Ukuran:** besar (bagian dari F3-F-02).
- **Risiko:** sedang (data basi — mitigasi F3-G-03).
- **Nilai bagi pengguna:** tinggi — lebih cepat + hemat kuota.

## F3-I-02 — Paging CORE-16 (503 KB → halaman kecil)

- **Masalah/Peluang:** Sama dengan F3-C-03 dari sisi kinerja: satu pencarian "jakarta"
  mengunduh 503 KB sekaligus. Paging klien mengubahnya menjadi halaman kecil.
- **Ukuran:** kecil (bagian dari F3-C-03 + pola F3-F-08).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang–tinggi — hemat data + respons lebih cepat.

## F3-I-03 — Parse streaming / lazy-load untuk payload besar

- **Masalah/Peluang:** NUS-10 surah 349 KB, C03 85 KB, FishWatch 243 KB (bila dipakai),
  Open Food Facts ~157 KB/produk — semuanya di-parse penuh sekaligus. Untuk daftar
  panjang (114 surah, 243 spesies ikan), lazy-load per item lebih hemat memori.
- **Provider/API:** NUS-10, C03, Open Food Facts, FishWatch (bila dipakai).
- **Ukuran:** sedang (parse bertahap + LazyColumn dengan `key`/`contentType` —
  sudah aturan design system).
- **Risiko:** rendah–sedang.
- **Nilai bagi pengguna:** sedang — memori lebih hemat, scroll lebih halus.

## F3-I-04 — Debounce pencarian (semua tool pencarian API)

- **Masalah/Peluang:** Tanpa debounce, tiap ketikan = 1 request (NUS-07, CORE-16,
  Wikipedia, lirik). Nominatim bahkan **melarang autocomplete** (query per karakter
  = pelanggaran usage policy).
- **Provider/API:** semua tool pencarian (Nominatim, Wikipedia, sekolah, kode pos, lirik).
- **Ukuran:** kecil (debounce 300–500 ms + tombol cari eksplisit untuk Nominatim).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang — hemat request + patuh kebijakan provider.

## F3-I-05 — Rate-limit / backoff client-side (bagian dari F3-F-06)

- **Masalah/Peluang:** Sama dengan F3-F-06 dari sisi kinerja: throttle mencegah 429
  dan blokir; backoff eksponensial + hormati `retry-after` (pola AiClient) mencegah
  retry badai.
- **Ukuran:** sedang (bagian dari F3-F-06).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang.

## F3-I-06 — Cache tile radar (dengan F3-A-13)

- **Masalah/Peluang:** Tile radar diunduh per frame; tanpa cache, geser/zoom peta =
  unduh ulang. RainViewer sendiri menyarankan cache di sisi klien.
- **Provider/API:** RainViewer — **VERIFIED_WITH_LIMITATIONS**.
- **Ukuran:** sedang (bagian dari F3-A-13; tanpa komponen peta, item ini tidak berlaku).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang — radar yang halus, bukan yang tersendat.

## F3-I-07 — Tanpa dependency baru (ukur APK)

- **Masalah/Peluang:** AAB tercatat 78,00 MiB (2026-11-25, belum diverifikasi ulang —
  baseline §10). Setiap dependency baru memperbesar unduhan. Semua proposal A–E di
  dokumen ini **tidak butuh dependency baru** (OkHttp + kotlinx-serialization sudah
  ada; arXiv memakai `XmlPullParser` bawaan Android; pemutar memakai Media3 yang
  sudah ada).
- **Provider/API:** — (kebijakan).
- **Ukuran:** — (pengawasan di Fase 17: ukur AAB tiap rilis; tolak dependency baru
  tanpa justifikasi).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang — unduhan tetap ringan.

---

# 10. Yang DITOLAK / DITUNDA di Fase 3 (dengan alasan)

> "Jangan memaksakan setiap API jadi fitur." Daftar ini sama pentingnya dengan proposal
> di atas. Rincian bukti ada di `02-API-VERIFICATION-FAILURES.md`.

## 10.1 Ditolak — provider mati / tidak dapat dipakai

| API | Status Fase 2 | Alasan |
|---|---|---|
| Translasi azharimm | UNAVAILABLE | Endpoint nyata `api-translate.azharimm.site` tidak dapat dihubungi (HTTP 000, 2×). CORE-11 (LibreTranslate via gateway) tetap satu-satunya jalur terjemahan. |
| Ergast F1 | UNAVAILABLE | Layanan dimatikan akhir 2024; `/api/*` 404 permanen. Pengganti: Jolpica (F3-A-08). |
| Inshorts News | UNAVAILABLE | Deployment Vercel dimatikan (402 `DEPLOYMENT_DISABLED`). Tidak ada pengganti berita keyless. |
| MetaWeather | UNAVAILABLE | Koneksi gagal (HTTP 000, 2×) — layanan mati. Pengganti: Open-Meteo / BMKG (keduanya hidup). |
| Quotable Quotes | UNAVAILABLE | `api.quotable.io` menutup koneksi (2×). Pengganti: Zen Quotes / Advice Slip (F3-A-14). |
| Official Joke | UNAVAILABLE | 503 Server Error (2×). Pengganti: JokeAPI (F3-A-14). |
| Songsterr | UNAVAILABLE | Endpoint publik dihapus (404). Tidak ada pengganti (niche musisi). |
| SpaceX | UNAVAILABLE | Cloudflare 522, origin down (2×). Pengganti berita: Spaceflight News (F3-A-16). Data peluncuran: tidak ada pengganti di shortlist — **tunda sampai pulih**, uji ulang murah di Fase 3+. |
| Universities List | REJECTED | HTTPS gagal; HTTP-only. Cleartext dilarang (E1) — jangan tambah pengecualian. Uji ulang HTTPS murah (1 request) bila provider memperbaiki TLS. |
| Indonesia Dictionary | UNVERIFIED | Provider tidak dapat diidentifikasi (halaman katalog hanya daftar kategori). Tidak ada yang dapat diuji. |

## 10.2 Ditunda — butuh kunci / akun (hanya "butuh kunci — tunda", bukan rencana implementasi)

| API / Kelompok | Status Fase 2 | Yang dibutuhkan |
|---|---|---|
| REST Countries | AUTH_REQUIRED | Akun gratis + Bearer key (v5). Pengganti parsial: World Bank (F3-A-15). |
| balldontlie (NBA) | AUTH_REQUIRED | API key gratis (401 tanpa kunci). Tidak ada pengganti statistik NBA di shortlist. |
| NASA (APOD dkk.) | AUTH_REQUIRED | API key gratis (403 tanpa kunci). Tidak ada pengganti sepadan. |
| Juhe Air Quality Index | AUTH_REQUIRED | **Jangan pakai Juhe** (dok. Mandarin, registrasi berbelit, failing). Pengganti: OpenAQ / IQAir (P2, butuh kunci). |
| P2 Weather (OpenWeatherMap, WeatherAPI, AccuWeather, Meteosource, Meteoblue) | DOCUMENTATION_ONLY | API key; AccuWeather + Meteoblue wajib verifikasi skema HTTPS dulu (katalog null). Relevan bila D-01 (monetisasi) diputuskan. |
| P2 Geocoding (Mapbox, TomTom, HERE Maps, GeoDB Cities, Bing Maps) | DOCUMENTATION_ONLY | API key; HERE Maps wajib verifikasi skema HTTPS dulu. |
| P2 Currency (ExchangeRate-API, Currencylayer, Exchangerate.host, Exchange-Rate) | DOCUMENTATION_ONLY | API key. Tidak mendesak — Frankfurter + Currency-api sudah menutup kebutuhan tanpa kunci. |
| P2 Dictionaries (WordsAPI, Merriam-Webster, Collins, Wordnik) | DOCUMENTATION_ONLY | API key. Tidak mendesak — Free Dictionary + Wiktionary sudah menutup kebutuhan tanpa kunci. |
| P2 News (GNews, Currents, NewsData, NewsAPI.ai) | DOCUMENTATION_ONLY | API key. Satu-satunya jalan fitur berita (Inshorts mati). |
| P2 Music (Musixmatch, LastFm, TheAudioDB, AudD) | DOCUMENTATION_ONLY | API key. Tidak mendesak — lirik + metadata sudah tertutup tanpa kunci (A-02/A-10). |
| P2 Food (TheMealDB, TheCocktailDB, Spoonacular, Edamam) | DOCUMENTATION_ONLY | API key. Pelengkap Open Food Facts (resep/nutrisi terhitung) — nilai tambah, bukan kebutuhan. |
| P2 Sports (API-FOOTBALL) | DOCUMENTATION_ONLY | API key (X-Mashape-Key). Pelengkap NUS-11/OpenLigaDB. |
| P2 Environment (IQAir, OpenAQ, BreezoMeter) | DOCUMENTATION_ONLY | API key. Satu-satunya jalan fitur kualitas udara (Juhe ditolak). |
| P2 Text (Detect Language, AI Translate text API) | DOCUMENTATION_ONLY | API key. Pelengkap LibreTranslate. |
| P2 Photography (Pexels, Giphy) | DOCUMENTATION_ONLY | API key. Di luar tema tool HariMu — nilai rendah. |
| P2 Video (OMDb, Mux, Shotstack) | DOCUMENTATION_ONLY | API key. Di luar tema — nilai rendah. |
| P2 Documents (CloudConvert, Api2Convert, Cloudmersive) | DOCUMENTATION_ONLY | API key. Konverter dokumen cloud — duplikat sebagian dengan ConverterEngine lokal; nilai belum terbukti. |
| P2 Calendar (Calendarific, Abstract Public Holidays = Holidays — 1 API, 2 baris) | DOCUMENTATION_ONLY | API key. Hari libur — nilai rendah untuk pengguna Indonesia (libur nasional sudah tercakup kalender sistem). |

## 10.3 Ditolak / ditunda — nilai tidak sebanding / bukti belum cukup

| Kandidat | Status Fase 2 | Alasan |
|---|---|---|
| Datamuse (pencari kata) | VERIFIED_WITH_LIMITATIONS | **Tenggat kunci 2027-02-01** (~2 bulan): sesudah itu kunci wajib (100.000 req/hari/key). Membangun fitur yang mati dalam 2 bulan tanpa rencana kunci adalah investasi yang buruk. **Tolak sampai ada rencana kunci yang disetujui**; bila kunci didapat, nilai (sinonim/rima) menjadi sedang. |
| US Weather (NWS) | VERIFIED_WITH_LIMITATIONS | Cakupan **AS saja** — nilai rendah untuk pengguna Indonesia. |
| City Bikes | VERIFIED | Cakupan Indonesia **belum dicek** pada uji Fase 2. **Tunda sampai cakupan dicek** (1 request + filter lokasi). |
| FishWatch | VERIFIED | Data spesies ikan NOAA (243 KB, seluruh spesies) — niche; nilai rendah untuk pengguna umum Indonesia. |
| arXiv | VERIFIED_WITH_LIMITATIONS | Makalah riset (Atom XML) — niche peneliti; nilai rendah untuk pengguna umum. **Ditunda** (bukan ditolak keras — dapat dihidupkan bila ada permintaan). |
| EuroRates sebagai fallback utama | VERIFIED | Hanya pasangan EUR — nilai marjinal kecil; jadikan opsional (F3-E-14) atau skip. |
| Grup tool baru | — | Tidak ada grup baru yang dibenarkan (F3-G-01): semua fitur baru masuk CORE / NUSANTARA / AUDIO. |
| Berita (fitur) | — | Tidak ada provider berita keyless yang hidup (Inshorts mati; P2 berkunci). Fitur berita **tidak dapat dibangun** di fase ini. |

## 10.4 Hitungan proposal

| Kategori | Jumlah proposal | ID |
|---|---|---|
| A. New Features | 17 | F3-A-01..17 |
| B. Existing Feature Improvements | 9 | F3-B-01..09 |
| C. Existing Feature Repair | 7 | F3-C-01..07 |
| D. Provider Replacement | 6 | F3-D-01..06 |
| E. Provider Fallback | 16 | F3-E-01..16 |
| F. Architecture Improvements | 10 | F3-F-01..10 |
| G. User Experience Improvements | 9 | F3-G-01..09 |
| H. Security and Privacy Improvements | 8 | F3-H-01..08 |
| I. Performance Improvements | 7 | F3-I-01..07 |
| **Total** | **89** | |
| Ditolak/ditunda (§10) | 10 mati/tidak dapat dipakai + 18 kelompok P2 + 7 nilai/bukti | — |

---

# 11. Asumsi, batasan, dan blocker Fase 3

## Asumsi

1. Semua status API berlaku **2026-12-01** (satu titik waktu). Provider komunitas dapat
   mati sewaktu-waktu — 8 kasus mati ditemukan di Fase 2 saja.
2. **Satu request per endpoint** di Fase 2 membuktikan endpoint hidup + format respons,
   bukan ketahanan beban, perilaku 429, atau stabilitas lintas hari (Fase 2 §11.2).
3. **POST tidak diuji live** (LibreTranslate `/translate`, LanguageTool `/v2/check`, semua
   route gateway ber-auth). Proposal yang bergantung pada POST (F3-A-11, F3-E-15) secara
   eksplisit menandai prasyarat uji Fase 13.
4. Lisensi/rate-limit **UNVERIFIED** untuk sebagian besar kandidat Indonesia dan watchlist
   konten — Fase 11 menilai ulang sebelum rilis (terutama lirik dan konten CC BY-SA).
5. Jumlah tool existing (182) dan arsitektur (4 klien HTTP, tanpa cache/retry/offline)
   diambil dari baseline yang terverifikasi dari kode pada 2026-12-01.
6. Proposal B-07/B-09 mengasumsikan field API tersedia dari respons nyata; bila field
   tidak ada, proposal batal aman (dicatat di tiap proposal).

## Batasan

1. Fase 3 **tidak menguji endpoint baru** — semua bukti berasal dari Fase 2. Kandidat
   yang tidak ada di shortlist Fase 1/2 (mis. KBBI, Aladhan, Oxford) tidak diusulkan.
2. Tidak ada implementasi, tidak ada perubahan arsitektur, tidak ada modul baru di fase ini.
3. Proposal yang menyebut "perlu dicek di Fase 5/6/12/13" secara sengaja tidak mengklaim
   fakta yang belum diperiksa dari kode/endpoint.
4. Dokumen kategori (B/C/D/E/G) memuat teks proposal yang sama dengan dokumen ini;
   bila terjadi selisih, dokumen ini (katalog kanonik) yang berlaku.

## Blocker untuk Fase 4

1. **Keputusan komersial Open-Meteo** (F3-D-01): monetisasi ya/tidak menentukan apakah
   CORE-12/A-13/F3-E-16 boleh memakai Open-Meteo langsung — dan apakah kunci P2 cuaca
   perlu didaftarkan.
2. **Keputusan kunci P2**: tanpa kunci, seluruh §10.2 tetap "tunda" — Fase 4 tidak boleh
   memprioritaskan P2 sebagai implementasi.
3. **Uji POST** (LibreTranslate `/translate`, LanguageTool `/v2/check`) dan **uji route
   gateway ber-auth** — prasyarat rilis untuk F3-A-11, F3-E-15, dan kepercayaan pada
   26 tool cloud.
4. **Penilaian hak cipta lirik** (Fase 11) — prasyarat rilis F3-A-02.
5. **Keputusan komponen peta** — prasyarat F3-A-13 (radar) dan F3-A-12 (penerbangan
   dengan peta).

---

# 12. Indeks bukti

| Klaim | Bukti |
|---|---|
| Status semua API | `02-API-VERIFICATION-RESULTS.json` (122 baris; 42 VERIFIED + 19 VWL + 47 DOC_ONLY + 4 AUTH_REQUIRED + 8 UNAVAILABLE + 1 UNVERIFIED + 1 REJECTED) |
| 6 galat katalog | `02-API-VERIFICATION.md` §11.6 |
| Keputusan kanonik/fallback | `02-API-VERIFICATION.md` §10 |
| Urutan rekomendasi | `02-API-VERIFICATION.md` §12 |
| 182 tool, 7 grup, 4 klien HTTP, tanpa cache/retry/offline | `00-BASELINE.md` §3–§5, §10–§11 |
| CORE-11/12/13/14 memakai gateway; `ai_not_configured` | `00-BASELINE.md` §4.2; `AiCloudTools.kt` (`aiOrFail`) |
| NUS-01 tidak memakai `gempadirasakan.json` | `core/nusantara/BmkgGempaApi.kt` (hanya `autogempa` + `gempaterkini`); grep 2026-12-01 |
| CORE-15 menampilkan "terbit" (MyQuran) | `core/prayer/PrayerTimesApi.kt:28,151`; `feature/prayer/PrayerTimesScreen.kt:190` |
| CORE-14 deskripsi menyebut Wiktionary | `AiCloudTools.kt`, `dictionaryTool()` |
| CORE-14 membuang sinonim/contoh/audio dari respons | `AiCloudTools.kt`, `dictionaryTool()` (hanya `meanings[].definitions`) |
| Tidak ada tool lirik/trivia/Wikipedia/radio/F1/pangan di katalog | grep judul tool + `02-KATALOG-FITUR.md` (2026-12-01) |
| Gateway live; route ber-auth belum teruji | `02-API-VERIFICATION.md` §3 |
