# 04 — Quick Wins (Fase 4, Agent 4)

> **Status:** Selesai, 2026-12-01.
> **Sumber skor:** `04-PRIORITY-SCORE.md` (sistem berbobot direktif; reproduksi di
> `_work/04-scoring.py`). Bukti API: `02-API-VERIFICATION-RESULTS.json` (2026-12-01).
> **Definisi quick win di dokumen ini:** ukuran **kecil** (1 tool + 1 repository +
> 1 layar, tanpa Room baru, tanpa dependency baru — definisi Fase 3) **atau**
> pekerjaan kebijakan/koreksi nyaris tanpa kode; skor **≥ 3,90**; **tanpa prasyarat
> keputusan pemilik** (§6 `04-PRIORITY-SCORE.md`); tanpa arsitektur baru.
> **Lingkup:** analisis + dokumentasi saja. Tidak ada file aplikasi yang diubah.
> **Bahasa:** Indonesia (mengikuti repo).

## 0. Ringkasan

**24 quick wins** dalam 3 tier. Tier 1 (14 item, skor ≥ 4,30) adalah yang dikerjakan
pertama — semuanya kecil, tanpa prasyarat, dan 5 di antaranya tanpa risiko API sama
sekali (client-side murni). Tier 2 (6 item, skor 3,90–4,20) menyusul segera; dua
di antaranya bersyarat cek Fase 5. Tier 3 (4 item) adalah pekerjaan murah yang
wajib secara lisensi/keamanan/kebenaran — skor totalnya sedang karena nilai
penggunanya tidak langsung, tetapi biayanya nyaris nol dan risikonya bila
*tidak* dilakukan lebih besar daripada risikonya bila dilakukan.

| Tier | Jumlah | Skor | Sifat |
|---:|---:|---|---|
| 1 — Kerjakan pertama | 14 | ≥ 4,30 | Kecil, tanpa prasyarat, dampak langsung |
| 2 — Menyusul segera | 6 | 3,90–4,20 | Kecil, 2 bersyarat cek Fase 5 |
| 3 — Murah + wajib | 4 | 3,55–3,60 | Koreksi/lisensi/keamanan, biaya nyaris nol |
| **Total** | **24** | | |

**Yang sengaja TIDAK masuk daftar ini** meski skornya tinggi: F3-E-16 (4,10 —
DITAHAN keputusan komersial K1), F3-B-06 (4,05 — DITAHAN uji parameter + K1),
F3-G-01/G-05 (4,10 — keputusan/implementasi menengah, bukan kecil). Quick win
yang prasyaratnya belum diputuskan bukan quick win — ia adalah janji kosong.

---

## Tier 1 — Kerjakan pertama (skor ≥ 4,30)

### QW-01 — F3-E-01 · Frankfurter langsung → CORE-13 Kurs — 4,90

- **Bukti:** Frankfurter VERIFIED (200, EUR→USD 1,0894, 30 Nov 2026); v1 hidup,
  v2 tersedia; data ECB hari kerja; gratis **termasuk komersial**; tanpa kunci.
- **Pekerjaan:** 1 repository langsung + pemilih sumber gateway/langsung; reuse UI
  CORE-13. Fallback termurah di seluruh inisiatif (prioritas #1 Fase 2).
- **Nilai:** kurs berfungsi tanpa gateway. **Definition of done:** CORE-13
  menampilkan kurs dari Frankfurter langsung saat gateway belum dikonfigurasi,
  dengan penanda sumber "langsung" vs "via gateway".
- **Risiko:** rendah. Tidak ada prasyarat.

### QW-02 — F3-E-03 · Free Dictionary langsung → CORE-14 Kamus — 4,90

- **Bukti:** Free Dictionary VERIFIED (200, definisi + phonetics/meanings/synonyms,
  2.007 B); "gratis selamanya"; tanpa kunci.
- **Pekerjaan:** 1 repository langsung; reuse UI CORE-14 (+ peningkatan QW-09).
- **Nilai:** kamus berfungsi tanpa gateway. **DoD:** CORE-14 menampilkan definisi
  dari Free Dictionary langsung saat gateway belum dikonfigurasi, dengan penanda sumber.
- **Risiko:** rendah. Tidak ada prasyarat.

### QW-03 — F3-B-04 · CORE-15 Sholat: hitung mundur — 4,65

- **Bukti:** tidak ada API baru — memakai jadwal MyQuran yang sudah diambil
  (VERIFIED). Komputasi client-side murni + ticker per menit.
- **Pekerjaan:** kecil; tanpa panggilan baru; tanpa Room baru.
- **Nilai:** "berapa lama lagi ke Maghrib" — fitur sholat yang paling sering dipakai
  sehari-hari. **DoD:** layar CORE-15 menampilkan hitung mundur ke waktu sholat
  berikut, diperbarui tiap menit, mengikuti tanggal perangkat.
- **Risiko:** rendah. Tidak ada prasyarat.

### QW-04 — F3-C-01 · NUS-01 Gempa: pakai feed `gempadirasakan.json` — 4,65

- **Bukti:** feed BMKG VERIFIED hidup (200, 4.544 B, 2026-12-01) tetapi **tidak
  dipanggil di mana pun di kode** (grep 2026-12-01: 0 pemakaian di luar file API).
  Host dan format sama dengan dua feed yang sudah dipakai.
- **Pekerjaan:** kecil — tambah 1 method repository + 1 tab/section "Dirasakan" di
  layar NUS-01; reuse model `Earthquake`.
- **Nilai:** "gempa yang dirasakan" adalah info gempa yang paling dicari pengguna.
  Data sudah ada di depan mata. **DoD:** tab "Dirasakan" menampilkan daftar dari
  `gempadirasakan.json`.
- **Risiko:** rendah. Tidak ada prasyarat.

### QW-05 — F3-C-03 · CORE-16 Kode Pos: paging + debounce — 4,65

- **Bukti:** respons `alamat.thecloudalert.com` untuk kata kunci umum ("jakarta")
  adalah **503.543 B**; tidak ada paging di klien (NUS-03/NUS-07 punya pola paging,
  CORE-16 tidak). Provider VERIFIED; ini masalah klien, bukan provider.
- **Pekerjaan:** kecil — batasi hasil per halaman di klien + syarat kata kunci
  minimal + debounce (juga F3-I-02/I-04 yang dilipat ke sini).
- **Nilai:** hemat kuota/data, respons lebih cepat, layar tidak dibanjiri ratusan
  hasil. **DoD:** pencarian "jakarta" mengunduh dan menampilkan satu halaman kecil,
  bukan 503 KB sekaligus.
- **Risiko:** rendah. Tidak ada prasyarat.

### QW-06 — F3-B-02 · CORE-14 Kamus: sinonim, contoh kalimat, audio pelafalan — 4,40

- **Bukti:** respons Free Dictionary yang sudah dipakai gateway **sudah berisi**
  phonetics (termasuk URL audio), synonyms, antonyms, dan example — semuanya
  dibuang di UI saat ini (`AiCloudTools.kt`, `dictionaryTool()` hanya merender
  `meanings[].definitions`). Free Dictionary VERIFIED.
- **Pekerjaan:** kecil — render field yang sudah ada di respons; audio pelafalan
  memakai Media3/ExoPlayer yang sudah ada.
- **Nilai:** kamus yang menampilkan sinonim + contoh + pelafalan jauh lebih berguna
  untuk belajar bahasa. **DoD:** layar kamus menampilkan sinonim, contoh kalimat,
  dan tombol audio pelafalan dari data yang sudah diterima.
- **Risiko:** rendah (tanpa panggilan baru). Tidak ada prasyarat.

### QW-07 — F3-B-08 · CORE-12 Cuaca: kota favorit + lokasi terakhir — 4,40

- **Bukti:** tidak ada API baru — memakai geocode + cuaca yang sudah ada. Simpan
  hanya nama kota/koordinat di DataStore (bukan riwayat lokasi sensitif).
- **Pekerjaan:** kecil — 1 kunci DataStore baru + chip favorit di layar.
- **Nilai:** menghilangkan gesekan terbesar tool cuaca (mengetik kota dari nol
  setiap buka). **DoD:** CORE-12 membuka kota terakhir dan menampilkan chip
  favorit; tanpa izin lokasi.
- **Risiko:** rendah. Tidak ada prasyarat.

### QW-08 — F3-G-07 · Loading / empty / retry konsisten untuk tool API baru — 4,40

- **Bukti:** pola Nusantara sudah benar (loading, kartu error + coba lagi, teks
  id/en, catatan sumber); aturan design system sudah ada (tanpa angka/progres
  palsu). Pekerjaan ini adalah disiplin, bukan komponen baru.
- **Pekerjaan:** kecil — checklist pola + reuse komponen `ToolScreen`/
  `ToolResultCard`; tanpa komponen baru bila reuse disiplin.
- **Nilai:** konsistensi adalah kepercayaan; loading palsu adalah pelanggaran
  Aturan 4 direktif. **DoD:** setiap tool baru mengikuti checklist pola
  (loading jujur, empty state, error + coba lagi, teks id/en) sejak hari pertama.
- **Risiko:** rendah. Tidak ada prasyarat. (Dikerjakan sebagai checklist Fase 7,
  bukan sebagai rilis terpisah.)

### QW-09 — F3-G-08 · Aksesibilitas hasil API (TalkBack, ukuran teks, kontras) — 4,40

- **Bukti:** hasil API adalah teks dinamis — berisiko tidak terbaca TalkBack bila
  memakai komponen kustom tanpa `semantics`. Aturan design system mewajibkan
  target sentuh ≥48dp.
- **Pekerjaan:** kecil — audit aksesibilitas per layar baru; tanpa perubahan arsitektur.
- **Nilai:** pengguna TalkBack mendapat hasil yang sama dengan pengguna lain.
  **DoD:** tiap layar tool baru lolos audit TalkBack + target sentuh + kontras.
- **Risiko:** rendah. Tidak ada prasyarat. (Checklist Fase 7/12.)

### QW-10 — F3-A-03 · Kuis Trivia — 4,35

- **Bukti:** Open Trivia Database VERIFIED (200, 1 soal, `response_code` 0);
  gratis, tanpa kunci, CC BY-SA 4.0; **1 req/5 detik per IP** (klien wajib
  throttle — F3-F-06). Soal berbahasa Inggris (penanda bahasa + opsi terjemah
  via CORE-11, F3-G-06).
- **Pekerjaan:** kecil — 1 tool, 1 layar kuis, state skor di memori; tanpa Room
  baru bila skor tidak disimpan.
- **Nilai:** hiburan + edukasi; memberi alasan kembali ke aplikasi. **DoD:** mode
  "10 soal" + skor (bukan 1 soal sekali panggil); throttle 1 req/5 dtk ditegakkan;
  badge bahasa Inggris tampil.
- **Risiko:** rendah. Tidak ada prasyarat.

### QW-11 — F3-G-03 · Kesegaran data di UI (tanggal + sumber di setiap hasil API) — 4,35

- **Bukti:** hasil API tidak selalu menampilkan kapan datanya diambil (kurs sudah;
  cuaca/gempa/kamus tidak selalu). Prasyarat kejujuran cache (F3-F-02).
- **Pekerjaan:** kecil–sedang — komponen hasil bersama + field waktu di repository.
- **Nilai:** kejujuran data adalah kepercayaan; tanpa ini, cache menjadi sumber
  kebingungan. **DoD:** setiap hasil API menampilkan "data per {tanggal/waktu} •
  sumber {provider}".
- **Risiko:** rendah. Tidak ada prasyarat.

### QW-12 — F3-A-06 · Gempa Global (USGS, pelengkap NUS-01) — 4,30

- **Bukti:** USGS VERIFIED (200, GeoJSON, 1 gempa terbaru); tanpa kunci; lembaga
  pemerintah AS, stabil. NUS-01 hanya gempa Indonesia (BMKG).
- **Pekerjaan:** kecil — 1 layar daftar gempa global + filter magnitudo/waktu;
  reuse pola/UI NUS-01 bila memungkinkan.
- **Nilai:** pelengkap alami NUS-01; relevan saat gempa besar dunia menjadi berita.
  **DoD:** daftar gempa global + filter berfungsi; penempatan grup NUSANTARA.
- **Risiko:** rendah. **Catatan Fase 4:** Fase 3 menaruh ini di Gelombang 3
  ("risiko sedang"), tetapi bukti VERIFIED + reuse pola menempatkannya di
  quick win — dipromosikan ke Gelombang 1.
- **Tidak ada prasyarat.**

### QW-13 — F3-B-05 · NUS-04 Pahlawan & NUS-05 Gunung: pencarian client-side — 4,30

- **Bukti:** kedua tool menampilkan daftar statis (32 KB pahlawan, 21 KB gunung)
  tanpa pencarian; data sudah diunduh penuh dari
  `indonesia-public-static-api.vercel.app` (VERIFIED, data statis).
- **Pekerjaan:** kecil — filter client-side di `StateFlow`; reuse pola pencarian registry.
- **Nilai:** pencarian mengubah daftar statis panjang dari "sekadar dibaca" menjadi
  "dapat dipakai". **DoD:** kedua layar dapat dicari dari data yang sudah dimuat.
- **Risiko:** rendah (tanpa panggilan baru). Tidak ada prasyarat.

### QW-14 — F3-G-02 · Sorotan "Baru" di Beranda + pencarian — 4,30

- **Bukti:** 182 tool sudah sulit ditemukan; pencarian registry sudah ada
  (tokenisasi + peringkat 0–4) — tetapi tidak ada cara melihat "apa yang baru".
- **Pekerjaan:** kecil — badge "Baru" + seksi sorotan di Beranda + indeks pencarian
  mencakup tool baru sejak hari pertama; badge diberi kedaluwarsa (mis. 2 rilis).
- **Nilai:** tool baru langsung terlihat. **DoD:** tool baru tampil di sorotan
  Beranda dan hasil pencarian sejak hari pertama; badge kedaluwarsa otomatis.
- **Risiko:** rendah. Tidak ada prasyarat.

---

## Tier 2 — Menyusul segera (skor 3,90–4,20)

### QW-15 — F3-I-07 · Tanpa dependency baru (ukur APK tiap rilis) — 4,20

- **Bukti:** AAB tercatat 78,00 MiB (2026-11-25, belum diverifikasi ulang —
  baseline §10). Semua proposal A–E **tidak butuh dependency baru**.
- **Pekerjaan:** kebijakan — ukur AAB tiap rilis (Fase 17); tolak dependency baru
  tanpa justifikasi.
- **Nilai:** unduhan tetap ringan. **DoD:** gerbang ukur di Fase 17 aktif; tidak
  ada dependency baru yang masuk tanpa justifikasi tertulis.
- **Risiko:** rendah. Tidak ada prasyarat.

### QW-16 — F3-H-02 · Kunci API tidak pernah di APK (kebijakan + guard) — 4,10

- **Bukti:** 47 baris P2 semuanya butuh API key; Aturan 6 direktif melarang kunci
  di APK. Tanpa pagar eksplisit, implementasi P2 di masa depan berisiko menanam
  kunci di kode.
- **Pekerjaan:** kecil — kebijakan + guard: kunci P2 hanya sebagai `wrangler
  secret` di Worker atau kunci dari pengguna di SecretBox; tinjau di Fase 11/16.
- **Nilai:** mencegah kebocoran kredensial massal lewat APK publik (tidak
  terlihat, tetapi bernilai tinggi). **DoD:** kebijakan tertulis + tinjauan
  Fase 11/16; tidak ada kunci di kode.
- **Risiko:** rendah. Tidak ada prasyarat.

### QW-17 — F3-I-04 · Debounce pencarian (semua tool pencarian API) — 4,00

- **Bukti:** tanpa debounce, tiap ketikan = 1 request (NUS-07, CORE-16,
  Wikipedia, lirik). Nominatim bahkan **melarang autocomplete**.
- **Pekerjaan:** kecil — debounce 300–500 ms + tombol cari eksplisit untuk
  Nominatim.
- **Nilai:** hemat request + patuh kebijakan provider. **DoD:** tidak ada tool
  pencarian API yang memanggil per ketikan; Nominatim memakai tombol cari.
- **Risiko:** rendah. Tidak ada prasyarat. (Bagian dari QW-05 untuk CORE-16;
  diterapkan ke semua tool pencarian.)

### QW-18 — F3-B-07 · NUS-11 Klasemen: pilih musim — 4,00 ⚠️ syarat cek Fase 5

- **Bukti:** API klasemen mendukung parameter musim (`?season=`); provider
  azharimm VERIFIED (risiko tunggal — belum ada fallback teruji).
- **Pekerjaan:** kecil — dropdown musim + parameter yang sudah didukung API.
- **Syarat:** Fase 5 memeriksa apakah pemilihan musim **sudah ada** di UI saat
  ini — bila sudah ada, proposal ini batal (jangan bangun ulang). Bila belum,
  kerjakan.
- **Nilai:** musim lalu adalah referensi yang sering dicari. **Risiko:** rendah.

### QW-19 — F3-B-09 · NUS-07 Sekolah: filter negeri/swasta + jenjang — 4,00 ⚠️ syarat cek Fase 5

- **Bukti:** API Data Sekolah Indonesia VERIFIED (200, paging 5/halaman).
- **Pekerjaan:** kecil — filter client-side atas halaman yang sudah dimuat; tanpa
  panggilan baru.
- **Syarat:** Fase 5 memeriksa apakah field negeri/swasta dan jenjang **ada** di
  respons nyata — bila tidak ada, proposal ini **batal** (jangan memaksakan).
- **Nilai:** filter adalah perbedaan antara "daftar" dan "pencarian yang berguna".
- **Risiko:** rendah.

### QW-20 — F3-A-14 · Inspirasi Harian (bundle konten ringan) — 3,90

- **Bukti:** 6 provider VERIFIED tanpa kunci — Advice Slip (200, 131 B), Zen
  Quotes (200, 188 B), JokeAPI (200, 434 B; **120 req/menit**; safe-mode wajib),
  icanhazdadjoke (200, 119 B; **butuh header `Accept: application/json`**),
  Cat Facts (200), Dog Facts (200). **JANGAN pakai** Quotable (UNAVAILABLE) dan
  Official Joke (UNAVAILABLE — 503).
- **Pekerjaan:** kecil — 1 tool, 1 layar, konten bergilir per kategori; tanpa Room baru.
- **Nilai:** rendah–sedang (delight/hiburan ringan; "alasan kembali", bukan
  utilitas). **DoD:** satu tool bundle (bukan 6 tool); JokeAPI selalu safe-mode;
  icanhazdadjoke memakai header JSON; matinya satu provider tidak mematikan tool.
- **Risiko:** rendah (6 provider independen). Tidak ada prasyarat.

---

## Tier 3 — Murah + wajib (koreksi, lisensi, keamanan)

Skor total keempat item ini sedang (3,55–3,60) **hanya karena nilai penggunanya
tidak langsung**. Biayanya nyaris nol dan risikonya bila tidak dilakukan (blokir
provider, pelanggaran lisensi, crash) lebih besar daripada risikonya bila dilakukan.
Kerjakan bersama Tier 1, bukan sesudahnya.

### QW-21 — F3-C-04 · CORE-14 Kamus: perbaiki deskripsi (menyebut Wiktionary) — 3,60

- **Bukti:** deskripsi CORE-14 di kode berbunyi "Definitions from Wiktionary
  through the gateway (dictionaryapi.dev)" — padahal provider gateway adalah
  **Free Dictionary**, bukan Wiktionary. Wiktionary adalah API yang berbeda
  (F3-E-04, fallback).
- **Pekerjaan:** perbaiki `description()` + string terkait; tanpa perubahan perilaku.
- **Nilai:** kebenaran atribusi/sumber; wajib sebelum atribusi Wiktionary dipakai
  di tempat lain. **DoD:** deskripsi menyebut Free Dictionary dengan benar.

### QW-22 — F3-F-07 · User-Agent + atribusi terpusat — 3,55

- **Bukti:** UA deskriptif wajib untuk Wikipedia, Wiktionary, Nominatim,
  MusicBrainz, Open Food Facts; atribusi wajib untuk Sunrise-Sunset, RainViewer,
  Open-Meteo (CC BY 4.0), OpenLigaDB/Open Food Facts/Nominatim (ODbL),
  Wikipedia/Wiktionary (CC BY-SA). Saat ini tidak ada UA/atribusi terpusat.
- **Pekerjaan:** kecil–sedang — 1 konstanta UA `HariMu/1.0 (contact)` + komponen
  atribusi di UI hasil + catatan di `docs/LICENSES.md`. (Juga F3-H-04 yang
  dilipat ke sini.)
- **Nilai:** mencegah blokir IP tanpa pemberitahuan + memenuhi lisensi.
  **DoD:** semua tool baru memakai UA terpusat sejak hari pertama; tidak ada tool
  yang memakai UA default OkHttp.
- **Risiko:** rendah. Tidak ada prasyarat. **Didahulukan di dalam fondasi.**

### QW-23 — F3-H-07 · Atribusi + lisensi di UI dan `docs/LICENSES.md` — 3,55

- **Bukti:** lisensi wajib: CC BY-SA (Wikipedia, Wiktionary, Open Trivia), ODbL
  (Nominatim, OpenLigaDB, Open Food Facts), CC BY 4.0 (Open-Meteo), atribusi
  wajib (Sunrise-Sunset, RainViewer). Atribusi saat ini hanya di ringkasan hasil
  tool NUS — tidak sistematis.
- **Pekerjaan:** kecil — komponen atribusi di hasil + pembaruan `docs/LICENSES.md`
  (oleh Agent 14).
- **Nilai:** legalitas. **DoD:** setiap hasil berlisensi menampilkan atribusi;
  `docs/LICENSES.md` memuat semua provider baru.
- **Risiko:** rendah bila dilakukan sejak awal; tinggi bila dilupakan.

### QW-24 — F3-H-05 · Batas ukuran respons + parse aman — 3,60

- **Bukti:** payload besar yang sudah terukur: CORE-16 503 KB, NUS-10 349 KB/surah,
  C03 85 KB. AiClient sudah punya batas (biner 96 MB, unduhan 512 MB) — klien
  Nusantara/Prayer/Area tidak punya.
- **Pekerjaan:** kecil–sedang — batas ukuran di lapisan bersama + uji payload besar;
  parse lenient `ignoreUnknownKeys = true` sudah ada.
- **Nilai:** mencegah crash/OOM dari respons tak terduga. **DoD:** semua klien
  punya batas ukuran respons; uji payload besar lolos.
- **Risiko:** rendah. Tidak ada prasyarat.

---

## Urutan eksekusi yang disarankan

1. **Batch pertama (satu sprint):** QW-01, QW-02, QW-04, QW-05, QW-03, QW-06,
   QW-07 — 7 item, semuanya kecil, dampak langsung, tanpa prasyarat.
2. **Batch kedua:** QW-10, QW-12, QW-13, QW-14, QW-11, QW-20 — fitur baru
   + discoverability + kejujuran data. (QW-13 di sini adalah B-05 pencarian
   client-side; B-03/E-05 — terjemahan Qur'an — adalah item pertama Gelombang 2,
   bukan quick win, karena ukurannya sedang.)
3. **Bersamaan (checklist/kebijakan):** QW-08, QW-09, QW-15, QW-16, QW-21, QW-22,
   QW-23, QW-24 — tidak menunggu antrean fitur; QW-22/QW-23 dikerjakan sebelum
   tool baru pertama rilis (atribusi tidak boleh menyusul).
4. **Sesudah cek Fase 5:** QW-18, QW-19 — hanya bila syaratnya terpenuhi.

## Yang bukan quick win (jangan salah antre)

- **F3-E-16 (4,10) dan F3-B-06 (4,05):** skor tinggi tetapi DITAHAN (K1 + uji).
- **F3-G-01/G-05 (4,10):** keputusan/implementasi menengah, bukan kecil.
- **F3-A-01 (4,45) dan F3-B-03/E-05 (4,30/4,45):** skor tertinggi di luar
  quick wins — tetapi ukurannya **sedang** (A-01: pencarian + layar artikel +
  atribusi + cache; B-03/E-05: pemilih edisi + cache edisi). Keduanya adalah item
  pertama Gelombang 1 (A-01) dan Gelombang 2 (B-03/E-05), bukan quick win.
- **F3-A-02 (3,95):** fitur baru terbaik kedua, tetapi butuh K4 (hak cipta lirik)
  dan rantai fallback — masuk Gelombang 3, bukan quick win.
- **F3-F-03 (3,95) / F3-F-09 (3,80):** fondasi menengah — dikerjakan paralel,
  bukan sebagai quick win.
- **F3-C-07 (3,75):** perbaikan aktivasi terbesar, tetapi 4 tool sekaligus +
  bergantung E-15/E-16 — proyek bertahap, bukan quick win.

---

*Dokumen ini adalah hasil Fase 4 (Agent 4). Skor lengkap: `04-PRIORITY-SCORE.md`.*
