# 03 — Penggantian Provider (Fase 3, Agent 3)

> **Status:** Analisis selesai, 2026-12-01.
> **Sumber bukti:** `02-API-VERIFICATION.md` + `02-API-VERIFICATION-RESULTS.json`
> (2026-12-01), `00-BASELINE.md` (kode repo, commit `4d6995f`).
> **Katalog kanonik:** `03-FEATURE-OPPORTUNITIES.md` (kategori D, proposal F3-D-01..06).
> Teks proposal di dokumen ini sama verbatim dengan katalog; bila terjadi selisih,
> katalog yang berlaku.
> **Lingkup:** analisis + dokumentasi saja. Tidak ada file aplikasi yang diubah.

## Temuan utama

**Tidak ada provider existing yang wajib diganti saat ini.** Ke-14 tool IN_USE (16 probe)
semuanya **VERIFIED hidup** pada 2026-12-01. Kategori ini berisi pengganti
bersyarat/antisipatif — keputusan yang harus diambil **sebelum** provider bermasalah,
bukan setelah. Bila Fase 5 menemukan provider mati, tabel ini adalah rencana yang
sudah siap.

## Ringkasan

| ID | Penggantian | Status | Tindakan di fase ini |
|---|---|---|---|
| F3-D-01 | Open-Meteo → P2 cuaca berkunci (bila monetisasi) | Keputusan tertunda | Tunda sampai ada kunci |
| F3-D-02 | Ergast (mati) → Jolpica | Untuk fitur baru A-08 | Keputusan provider (jangan pakai Ergast) |
| F3-D-03 | Currency-api: migrasi URL repo | Bila fallback E-02 dipakai | Perbarui URL + pin versi |
| F3-D-04 | Berita: tidak ada pengganti keyless Inshorts | — | Tunda (P2 berkunci) |
| F3-D-05 | Juhe AQI: jangan dipakai | — | Tunda (evaluasi OpenAQ/IQAir P2) |
| F3-D-06 | LibreTranslate: kontinjensi bila instansi berubah | Rencana kontinjensi | Rancang antarmuka yang dapat diganti |

---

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

## Catatan untuk Fase 4/6

- Satu-satunya pengganti yang **wajib diputuskan** di Fase 4 adalah F3-D-01 (keputusan
  monetisasi). Sisanya adalah kesiapan, bukan eksekusi.
- Bila Fase 5 menemukan provider IN_USE mati, urutan pengganti mengikuti tabel
  kanonik Fase 2 §10 (bukan tabel ini) — tabel ini hanya menambah konteks keputusan.
