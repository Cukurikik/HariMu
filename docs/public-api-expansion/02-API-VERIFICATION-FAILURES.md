# 02 — Kegagalan Verifikasi API (Fase 2, Agent 2)

> **Status:** 2026-12-01. Dokumen pendamping `02-API-VERIFICATION.md` +
> `02-API-VERIFICATION-RESULTS.json`.
> **Cakupan:** semua kandidat berstatus UNAVAILABLE (8), AUTH_REQUIRED (4), REJECTED (1),
> dan UNVERIFIED (1) — total **14 entri**. Setiap entri memuat bukti mentah, akar masalah,
> apa yang dapat mengubah putusan, dan pengganti yang disarankan.
> **Bukan kegagalan:** kandidat VERIFIED / VERIFIED_WITH_LIMITATIONS / DOCUMENTATION_ONLY
> tidak ada di sini.

## Ringkasan

| # | Kandidat | Status | Akar masalah (satu baris) |
|---|---|---|---|
| 1 | Translasi azharimm (ID-099) | UNAVAILABLE | Endpoint nyata `api-translate.azharimm.site` tidak dapat dihubungi |
| 2 | Ergast F1 (M-2369) | UNAVAILABLE | Layanan dimatikan akhir 2024; `/api/*` 404 |
| 3 | Inshorts News (M-2620) | UNAVAILABLE | Deployment Vercel dimatikan (`DEPLOYMENT_DISABLED`, 402) |
| 4 | SpaceX (M-2476) | UNAVAILABLE | Origin tidak merespons (Cloudflare 522, dua kali) |
| 5 | Quotable Quotes (M-2547) | UNAVAILABLE | `api.quotable.io` menutup koneksi (dua kali) |
| 6 | Official Joke (M-2054) | UNAVAILABLE | Server Error 503 (dua kali) |
| 7 | Songsterr (M-2633) | UNAVAILABLE | Endpoint publik dihapus (404) |
| 8 | MetaWeather (M-2148) | UNAVAILABLE | Koneksi gagal (dua kali) — mati |
| 9 | REST Countries (M-2830) | AUTH_REQUIRED | v1–v4 dimatikan; v5 butuh akun + Bearer key |
| 10 | Air Quality Index / JuheAPI (M-1839) | AUTH_REQUIRED | Juhe mewajibkan API key; katalog "none" salah |
| 11 | balldontlie (M-2374) | AUTH_REQUIRED | Kini 401 tanpa kunci; katalog "none" kedaluwarsa |
| 12 | NASA (M-2487) | AUTH_REQUIRED | `api.nasa.gov` 403 tanpa kunci |
| 13 | Universities List (M-2580) | REJECTED | HTTPS gagal; HTTP-only (cleartext dilarang) |
| 14 | Indonesia Dictionary (M-3148) | UNVERIFIED | Provider tidak dapat diidentifikasi |

---

## 1. Translasi azharimm (ID-099) — UNAVAILABLE

- **Endpoint diuji:** `https://api-translate-azharimm.vercel.app/` (root) dan
  `https://api-translate.azharimm.site/translate?engine=google&text=Welcome&to=id` (endpoint nyata).
- **Bukti:**
  - Root: HTTP 200, 306 B — hanya metadata:
    `{"status":true,"data":{"maintainer":"Azhari Muhammad M <azhari.marzan@gmail.com>","source":"https://github.com/azharimm/api-translate","endpoint":"api-translate.azharimm.site/translate?engine={engine}&text={text}&to={to}","example":"api-translate.azharimm.site/translate?engine=google&text=Welcome&to=id"}}`
  - Endpoint nyata: HTTP 000 (urllib `RemoteDisconnected`, curl `HTTP 000`), https maupun http,
    dua kali. DNS resolve (`198.18.107.78`) tetapi koneksi gagal.
- **Akar masalah:** domain kustom `api-translate.azharimm.site` tidak melayani koneksi; root
  Vercel hanya papan petunjuk ke host yang mati. Status 2026-11-26 ("teruji 200") sudah tidak
  berlaku untuk fungsi terjemahannya — yang diuji saat itu kemungkinan hanya root.
- **Yang dapat mengubah putusan:** host `api-translate.azharimm.site` kembali merespons 200
  dengan terjemahan nyata.
- **Pengganti:** CORE-11 (LibreTranslate via gateway) tetap satu-satunya jalur terjemahan.

## 2. Ergast F1 (M-2369) — UNAVAILABLE

- **Endpoint diuji:** `https://ergast.com/api/f1/2024.json?limit=1`
- **Bukti:** HTTP 404, 1.810 B, halaman `Page Not Found | ergast.com`.
- **Akar masalah:** layanan Ergast API dimatikan pada akhir 2024 (pengumuman penutupan oleh
  maintainer); seluruh path `/api/*` tidak lagi ada. Katalog masih mencatatnya hidup.
- **Yang dapat mengubah putusan:** tidak ada — penutupan bersifat permanen.
- **Pengganti:** **Jolpica** (`https://api.jolpi.ca/ergast/f1/2024.json?limit=1`) — TERUJI 200,
  787 B, format kompatibel Ergast (`MRData`/`RaceTable`, GP Bahrain 2024). Jadikan kanonik F1.

## 3. Inshorts News (M-2620) — UNAVAILABLE

- **Endpoint diuji:** `https://inshortsapi.vercel.app/news?category=all`
- **Bukti:** HTTP 402, 78 B: `Payment required / DEPLOYMENT_DISABLED / sfo1::69d6t-1796065276897-e44a7387e11a`
- **Akar masalah:** deployment Vercel `inshortsapi` dimatikan oleh pemilik (atau karena
  tunggakan) — pola yang sama dengan 4 deployment azharimm yang mati di sapuan 2026-11-26.
- **Yang dapat mengubah putusan:** deployment diaktifkan kembali oleh pemiliknya.
- **Pengganti:** tidak ada di shortlist; cari penyedia berita lain di Fase 3 (GNews dkk. adalah P2 berkunci).

## 4. SpaceX (M-2476) — UNAVAILABLE

- **Endpoint diuji:** `https://api.spacexdata.com/v4/launches/latest`
- **Bukti:** HTTP 522 (urllib dan curl, timeout 20 dtk), 16 B: `error code: 522`.
- **Akar masalah:** origin `api.spacexdata.com` tidak merespons; Cloudflare (yang menjadi
  proksi di depannya) kehabisan waktu menunggu origin. Bukan 404 (layanan masih dikenal),
  melainkan origin down.
- **Yang dapat mengubah putusan:** origin pulih (uji ulang di Fase 3+; dua percobaan dalam
  satu hari sama-sama 522, jadi bukan gangguan sesaat yang singkat).
- **Pengganti:** Spaceflight News (VERIFIED) untuk berita antariksa; tidak ada pengganti
  data peluncuran di shortlist.

## 5. Quotable Quotes (M-2547) — UNAVAILABLE

- **Endpoint diuji:** `https://api.quotable.io/quotes/random` dan `/random`
- **Bukti:** HTTP 000 — koneksi ditutup tanpa respons (urllib `RemoteDisconnected`, curl
  `HTTP 000` dalam 0,87 dtk), dua kali.
- **Akar masalah:** host `api.quotable.io` mati/pindah. Layanan Quotable diketahui menghentikan
  API gratisnya; domain API tidak lagi melayani.
- **Yang dapat mengubah putusan:** host kembali merespons, atau dokumentasi resmi menunjuk
  host pengganti.
- **Pengganti:** Zen Quotes / Advice Slip (keduanya VERIFIED) untuk bundle kutipan.

## 6. Official Joke (M-2054) — UNAVAILABLE

- **Endpoint diuji:** `https://official-joke-api.appspot.com/random_joke`
- **Bukti:** HTTP 503, 302 B: `<title>503 Server Error</title> ... Error: Server Error`
  (urllib dan curl, dua kali).
- **Akar masalah:** aplikasi Google App Engine di balik `official-joke-api.appspot.com`
  mengalami galat server (kemungkinan kuota habis / aplikasi rusak).
- **Yang dapat mengubah putusan:** layanan pulih (uji ulang di lain hari; dua percobaan
  dalam satu hari sama-sama 503).
- **Pengganti:** JokeAPI (VERIFIED, safe-mode, 120 req/menit).

## 7. Songsterr (M-2633) — UNAVAILABLE

- **Endpoint diuji:** `https://www.songsterr.com/a/ra/songs.json?pattern=Beatles`
- **Bukti:** HTTP 404, 89 B.
- **Akar masalah:** endpoint publik `/a/ra/songs.json` sudah dihapus Songsterr; tidak ada API
  publik resmi yang tersisa (layanan ini memang tidak pernah mendokumentasikan API publik).
- **Yang dapat mengubah putusan:** Songsterr menerbitkan API publik resmi (tidak ada tanda).
- **Pengganti:** tidak ada (niche musisi; nilai rendah) — MusicBrainz + Lyrics.ovh menutup
  kebutuhan metadata/lirik.

## 8. MetaWeather (M-2148) — UNAVAILABLE

- **Endpoint diuji:** `https://www.metaweather.com/api/location/search/?query=jakarta`
- **Bukti:** HTTP 000 — koneksi gagal (urllib dan curl, dua kali).
- **Akar masalah:** layanan MetaWeather mati (sudah dicurigai Fase 1: "status hidup sangat
  meragukan"). Domain tidak lagi melayani API.
- **Yang dapat mengubah putusan:** tidak ada — layanan sudah lama mati.
- **Pengganti:** Open-Meteo / BMKG (keduanya VERIFIED/VWL).

## 9. REST Countries (M-2830) — AUTH_REQUIRED

- **Endpoint diuji:** `https://restcountries.com/v3.1/name/indonesia`,
  `https://restcountries.com/v5/name/indonesia`, `https://restcountries.com/v5/alpha/IDN`
- **Bukti:** ketiganya HTTP 200 dengan **payload error yang sama** (313 B):
  `{"success": false, "data": null, "errors": [{"message": "This API version has been deprecated. Please visit https://restcountries.com/docs/countries/legacy-api-deprecation to migrate to our new version (v5).", "code": "countries.version_deprecated"}]}`
- **Akar masalah:** maintainer lama menjalankan API tanpa meteran/tanpa auth dan tidak
  menyimpan daftar email pengguna; v1–v4 **dimatikan paksa** tanpa pemberitahuan. v5 adalah
  versi stabil jangka panjang pertama, tetapi **butuh akun + header
  `Authorization: Bearer <key>`** (dokumen migrasi resmi). Tanpa kunci, v5 mengembalikan
  payload error yang sama.
- **Yang dapat mengubah putusan:** akun gratis dibuat (tanpa kartu kredit selama jendela
  migrasi; ada "enhanced free plan" untuk penelepon bervolume) dan kunci dipakai.
- **Pengganti parsial:** World Bank country API (VERIFIED, tanpa kunci) untuk data dasar negara.

## 10. Air Quality Index / JuheAPI (M-1839) — AUTH_REQUIRED

- **Endpoint diuji:** tidak ada yang dapat diuji — halaman katalog tidak mencantumkan host.
- **Bukti:**
  - Halaman `publicapi.dev/air-quality-index-api`: provider **JuheAPI**, contoh request hanya
    `GET /api/aqi?location=New York` tanpa host.
  - Platform Juhe (juhe.cn) mewajibkan API key (`key` = token yang dimohon) untuk **setiap**
    interface — dibuktikan dari dokumentasi dan contoh kode Juhe (mis. `v.juhe.cn/weather/index?key=...`).
  - Pemeriksa independen getfreeapis.com (cek 2026-10-24): "requires some form of
    authentication... you will need to register before your first call" dan "did not respond
    successfully" (status failing, 43/100).
- **Akar masalah:** katalog mencatat `auth=none` — salah. Provider adalah agregator berbayar/
  berkunci asal Tiongkok; tidak ada endpoint keyless.
- **Yang dapat mengubah putusan:** tidak ada untuk jalur keyless — kunci Juhe wajib (dan
  Juhe bukan penyedia yang direkomendasikan: dokumentasi berbahasa Mandarin, registrasi
  berbelit).
- **Pengganti:** evaluasi OpenAQ / IQAir (P2, berkunci) atau data kualitas udara BMKG bila ada.

## 11. balldontlie (M-2374) — AUTH_REQUIRED

- **Endpoint diuji:** `https://api.balldontlie.io/nba/v1/players?per_page=1`
- **Bukti:** HTTP 401, 12 B: `Unauthorized`.
- **Akar masalah:** balldontlie mengubah model akses (2024): API kini mewajibkan API key.
  Katalog mencatat `auth=none` — kedaluwarsa.
- **Yang dapat mengubah putusan:** kunci API didaftarkan (gratis, di situs balldontlie) dan
  dipakai lewat gateway.
- **Pengganti:** tidak ada di shortlist untuk statistik NBA.

## 12. NASA (M-2487) — AUTH_REQUIRED

- **Endpoint diuji:** `https://api.nasa.gov/planetary/apod` (tanpa kunci)
- **Bukti:** HTTP 403, 129 B.
- **Akar masalah:** `api.nasa.gov` mewajibkan API key untuk semua endpoint (termasuk APOD).
  Katalog mencatat `none` — salah untuk endpoint ini. (Kunci demo `DEMO_KEY` tidak dipakai —
  itu tetap kredensial bersama yang tidak boleh dipakai di produksi.)
- **Yang dapat mengubah putusan:** kunci NASA didaftarkan (gratis di `api.nasa.gov`) dan
  dipakai lewat gateway.
- **Pengganti:** tidak ada yang sepadan (data + citra NASA bersifat unik).

## 13. Universities List (M-2580) — REJECTED

- **Endpoint diuji:** `https://universities.hipolabs.com/search?country=Indonesia` dan
  `http://universities.hipolabs.com/search?country=Indonesia`
- **Bukti:**
  - HTTPS: HTTP 000 — koneksi ditutup tanpa respons (urllib `RemoteDisconnected` setelah
    10,38 dtk; curl `HTTP 000`), dua kali.
  - HTTP: HTTP 200, 36.630 B — data nyata (mis. `{"name": "Universitas Nusa Putra",
    "country": "Indonesia", "domains": ["nusaputra.ac.id"], ...}`).
- **Akar masalah:** server Hipolabs tidak melayani TLS dengan benar (kemungkinan sertifikat/
  konfigurasi rusak) — API ini **HTTP-only** dalam praktik.
- **Mengapa REJECTED, bukan UNAVAILABLE:** datanya nyata dan hidup, tetapi
  `network_security_config.xml` HariMu melarang cleartext global, dan pengecualian cleartext
  untuk API pihak ketiga dilarang (keputusan keamanan; exclusion E1). Tidak ada jalan
  integrasi langsung yang sah.
- **Yang dapat mengubah putusan:** penyedia memperbaiki HTTPS (uji ulang berkala; murah
  untuk dicek — satu request).
- **Pengganti:** tidak ada di shortlist.

## 14. Indonesia Dictionary (M-3148) — UNVERIFIED

- **Endpoint diuji:** tidak ada — tidak ditemukan.
- **Bukti:** halaman `publicapi.dev/indonesia-dictionary-api` hanya berisi daftar kategori
  kamus lain (WordsAPI, Wordnik, Wiktionary, Synonyms, Oxford, OwlBot) — tanpa nama penyedia,
  tanpa URL dokumentasi, tanpa endpoint, tanpa contoh request.
- **Akar masalah:** entri katalog tidak memiliki identitas yang dapat diverifikasi; nama
  "Indonesia Dictionary" tidak memetakan ke satu layanan yang dikenal (kemungkinan artefak
  katalog dari daftar API KBBI yang tidak pernah punya host).
- **Yang dapat mengubah putusan:** penyedia teridentifikasi dari sumber di luar katalog
  (mis. repositori GitHub bernama sama) dengan endpoint yang dapat diuji.
- **Pengganti:** KBBI daring/luring — keduanya di luar katalog dan butuh verifikasi terpisah
  (Fase 1 §8.4 mencatat Aladhan/Oxford juga di luar katalog; KBBI termasuk kelompok yang sama).

---

## Catatan penutup

- **Pola yang berulang:** 4 dari 14 kegagalan disebabkan **katalog kedaluwarsa** (REST
  Countries, balldontlie, Air Quality Index, NASA) dan 2 disebabkan **katalog salah field**
  (Quran Cloud / Quran-api justru terbukti hidup lewat HTTPS — keduanya TIDAK masuk dokumen
  ini karena lolos verifikasi). Jangan pernah memakai nilai `auth`/`https` katalog sebagai
  fakta tanpa uji endpoint.
- **Pola kedua:** 5 dari 8 UNAVAILABLE adalah **layanan komunitas yang mati diam-diam**
  (Vercel dimatikan, App Engine 503, domain API ditutup, origin down). Inilah risiko R1 di
  baseline — nyata, terukur, dan menjadi alasan utama arsitektur Fase 6 wajib menyediakan
  fallback + health tracking.
- **Uji ulang yang murah:** Universities List (1 request HTTPS), SpaceX, Official Joke
  (keduanya dapat pulih). Sisanya butuh keputusan (akun/kunci) atau pengganti.
