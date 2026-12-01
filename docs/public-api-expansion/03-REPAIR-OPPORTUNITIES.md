# 03 — Peluang Perbaikan (Fase 3, Agent 3)

> **Status:** Analisis selesai, 2026-12-01.
> **Sumber bukti:** `02-API-VERIFICATION.md` + `02-API-VERIFICATION-RESULTS.json`
> (2026-12-01), `00-BASELINE.md` (kode repo, commit `4d6995f`).
> **Katalog kanonik:** `03-FEATURE-OPPORTUNITIES.md` (kategori C, proposal F3-C-01..07).
> Teks proposal di dokumen ini sama verbatim dengan katalog; bila terjadi selisih,
> katalog yang berlaku.
> **Lingkup:** analisis + dokumentasi saja. Tidak ada file aplikasi yang diubah.
> Perbaikan di sini adalah **peluang yang ditemukan Fase 3** — implementasi dan
> reproduksi formal adalah pekerjaan Fase 9 (Agent 9) setelah prioritas Fase 4/5.

## Ringkasan

| ID | Perbaikan | Tool | Ukuran | Risiko | Nilai |
|---|---|---|---|---|---|
| F3-C-01 | Feed `gempadirasakan.json` tidak dipakai | NUS-01 | kecil | rendah | sedang–tinggi |
| F3-C-02 | Tanpa fallback + tanpa cache sholat | CORE-15 | sedang | sedang | tinggi |
| F3-C-03 | Payload 503 KB tanpa paging | CORE-16 | kecil | rendah | sedang–tinggi |
| F3-C-04 | Deskripsi kamus salah (Wiktionary) | CORE-14 | kecil | rendah | rendah |
| F3-C-05 | Route gateway ber-auth belum teruji | 26 tool cloud | sedang | sedang–tinggi | tinggi |
| F3-C-06 | Surah 349 KB diunduh ulang tiap buka | NUS-10 | sedang | rendah | sedang–tinggi |
| F3-C-07 | 4 tool mati tanpa gateway | CORE-11/12/13/14 | sedang | sedang | tinggi |

---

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

## Catatan untuk Fase 5 (audit) dan Fase 9 (repair)

- F3-C-01 adalah perbaikan yang paling "gratis" di dokumen ini: feed sudah VERIFIED,
  host sama, format sama — hanya belum dipanggil.
- F3-C-04 adalah perbaikan satu baris string; kerjakan bersama F3-B-02 (kamus) agar
  deskripsi dan isi konsisten.
- F3-C-05 bukan perbaikan kode — ini utang pengujian yang harus dilunasi Fase 13/17
  sebelum 26 tool cloud diklaim "bekerja".
- F3-C-02 + F3-C-06 + F3-C-07 semuanya bermuara pada satu arsitektur (F3-F-02 cache
  + F3-F-04 registry fallback); Fase 6 memutuskan apakah diperbaiki per-tool dulu
  atau menunggu arsitektur.
