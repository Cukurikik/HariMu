# 03 — Peningkatan Fitur Existing (Fase 3, Agent 3)

> **Status:** Analisis selesai, 2026-12-01.
> **Sumber bukti:** `02-API-VERIFICATION.md` + `02-API-VERIFICATION-RESULTS.json`
> (2026-12-01), `00-BASELINE.md` (kode repo, commit `4d6995f`).
> **Katalog kanonik:** `03-FEATURE-OPPORTUNITIES.md` (kategori B, proposal F3-B-01..09).
> Teks proposal di dokumen ini sama verbatim dengan katalog; bila terjadi selisih,
> katalog yang berlaku.
> **Lingkup:** analisis + dokumentasi saja. Tidak ada file aplikasi yang diubah.

## Ringkasan

| ID | Peningkatan | Tool | Ukuran | Risiko | Nilai |
|---|---|---|---|---|---|
| F3-B-01 | Riwayat + time-series kurs | CORE-13 | kecil–sedang | rendah | sedang–tinggi |
| F3-B-02 | Sinonim, contoh, audio pelafalan | CORE-14 | kecil | rendah | sedang |
| F3-B-03 | Terjemahan multi-bahasa + edisi | NUS-10 | sedang | rendah | tinggi |
| F3-B-04 | Hitung mundur ke sholat berikut | CORE-15 | kecil | rendah | sedang–tinggi |
| F3-B-05 | Pencarian client-side | NUS-04, NUS-05 | kecil | rendah | sedang |
| F3-B-06 | Prakiraan per jam + harian | CORE-12 | sedang | sedang | tinggi |
| F3-B-07 | Pilih musim | NUS-11 | kecil | rendah | sedang |
| F3-B-08 | Kota favorit + lokasi terakhir | CORE-12 | kecil | rendah | sedang |
| F3-B-09 | Filter negeri/swasta + jenjang | NUS-07 | kecil | rendah | sedang |

**Prinsip:** semua peningkatan di sini memakai data yang **sudah diterima** dari provider
yang sudah dipakai, atau parameter yang **sudah didukung** API-nya. Tidak ada provider
baru yang wajib; yang baru hanya cara menampilkan/memakai data.

---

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

## Catatan untuk Fase 5 (audit)

- F3-B-07 dan F3-B-09 **wajib dicek implementasinya dulu**: bila musim/filter ternyata
  sudah ada, kedua proposal ini batal (bukan peningkatan, melainkan temuan "sudah ada").
- F3-B-02 adalah peningkatan termurah di dokumen ini (data sudah diterima, hanya belum
  dirender) — kandidat quick win Fase 4.
- F3-B-06 bergantung pada keputusan komersial Open-Meteo (F3-D-01) dan uji parameter
  `hourly=`/`daily=` (Fase 13).
