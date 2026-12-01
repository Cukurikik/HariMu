# 02 — Verifikasi API (Fase 2, Agent 2)

> **Status:** Verifikasi selesai, 2026-12-01.
> **Sumber:** shortlist Fase 1 (`01-API-QUALITY-ANALYSIS.md` §8), sapuan 2026-11-26
> (`docs/PUBLIC_API_STATUS.md`), kode repo (`~/workspace/harimu`), dokumentasi resmi provider.
> **Aturan emas:** status VERIFIED hanya diberikan bila perilaku API benar-benar diuji lewat
> request nyata. Dokumentasi saja tidak pernah menghasilkan VERIFIED.
> **Hasil mesin:** `02-API-VERIFICATION-RESULTS.json` (122 baris). **Kegagalan:**
> `02-API-VERIFICATION-FAILURES.md`.

## 1. Metode

- **Satu request read-only (GET) per endpoint**, tanpa kredensial, tanpa volume berlebihan.
  Total request live: 56 (ronde 1) + 22 (ronde 2) + ~10 retry/konfirmasi = ±88 request ke ±80 host.
- Setiap respons mentah disimpan di `_work/02-raw/<id>.body` + ringkasan di
  `_work/02-raw/probe_summary.json` dan `probe_summary2.json`. Script probe:
  `_work/probe_phase2.py`, `_work/probe_phase2b.py`.
- **Dokumentasi vs endpoint dibedakan tegas.** Status VERIFIED mensyaratkan respons nyata.
  Bila hanya halaman dokumentasi yang dibaca (tanpa request endpoint), statusnya
  DOCUMENTATION_ONLY.
- **Tidak ada kredensial yang dibuat, disimpan, atau dipakai.** Endpoint ber-auth tidak diuji
  live; statusnya AUTH_REQUIRED berdasarkan dokumentasi + respons 401/403.
- **Tidak ada file aplikasi yang diubah.** Tidak ada push ke GitHub.
- User-Agent identifikasi dipakai pada provider yang mewajibkannya (Nominatim, MusicBrainz,
  NWS): `HariMu-Verification/1.0 (Phase-2 API verification, 2026-12-01; read-only)`.
- Tanggal verifikasi semua entri: **2026-12-01**.

## 2. Ringkasan hasil

| Status | Jumlah | Arti |
|---|---|---|
| VERIFIED | **42** | Endpoint hidup, respons nyata berisi data, tanpa batasan material |
| VERIFIED_WITH_LIMITATIONS | **19** | Hidup dan dapat dipakai, dengan batasan yang harus dipatuhi (lisensi, rate limit, atribusi, UA, dsb.) |
| DOCUMENTATION_ONLY | **47** | P2 (butuh API key): halaman dokumentasi katalog 200; endpoint tidak diuji (tanpa kredensial) |
| AUTH_REQUIRED | **4** | Butuh kunci/akun — katalog mencatat "none" secara salah/kedaluwarsa |
| UNAVAILABLE | **8** | Mati / deployment dimatikan / origin tidak merespons / endpoint dihapus |
| UNVERIFIED | **1** | Provider tidak dapat diidentifikasi (tidak ada yang dapat diuji) |
| REJECTED | **1** | HTTP-only — tidak dapat dipakai dari APK (cleartext dilarang) |
| SELF_HOSTED | 0 | — |
| **Total baris** | **122** | 104 kandidat shortlist Fase 1 + 14 tool IN_USE (16 probe) + gateway + Jolpica |

Per prioritas:

| Prioritas | VERIFIED | VWL | DOC_ONLY | AUTH_REQ | UNAVAIL | UNVERIF | REJECTED | Total |
|---|---|---|---|---|---|---|---|---|
| IN_USE (14 tool, 16 probe) | 16 | 0 | 0 | 0 | 0 | 0 | 0 | 16 |
| P0 (7 ID + 8 global) | 7 | 6 | 0 | 1 | 1 | 0 | 0 | 15 |
| Flagged-verify | 2 | 0 | 0 | 0 | 0 | 0 | 0 | 2 |
| P1 | 5 | 11 | 0 | 2 | 2 | 1 | 1 | 22 |
| P1-watchlist | 10 | 2 | 0 | 1 | 5 | 0 | 0 | 18 |
| P2 (47 baris, 46 API unik) | 0 | 0 | 47 | 0 | 0 | 0 | 0 | 47 |
| Gateway | 1 | 0 | 0 | 0 | 0 | 0 | 0 | 1 |
| Follow-up (Jolpica) | 1 | 0 | 0 | 0 | 0 | 0 | 0 | 1 |

**Bacaan cepat:** 61 dari 75 kandidat tanpa-kunci (P0+P1+watchlist+flagged+IN_USE+gateway+Jolpica, di luar P2)
terverifikasi hidup (42 VERIFIED + 19 VWL). 14 tidak dapat dipakai langsung (8 mati, 4 butuh
kunci, 1 http-only, 1 tak teridentifikasi). P2 seluruhnya DOCUMENTATION_ONLY sesuai rencana.

## 3. Blocker Fase 0: AI Gateway — TER-DEPLOY DAN LIVE ✅

**Status: VERIFIED (ter-deploy).** Temuan ini **membalikkan** baseline §4.2 dan
`backend/ai-gateway/README.md` ("Worker belum dideploy dari workspace ini").

Bukti (2026-12-01):

```
GET https://harimu-ai-gateway.njirlah.workers.dev/v1/health
HTTP 200, 98 B, 1,1 dtk
{"status":"ok","version":"1.0.0","mode":"live","corsOrigin":"*","time":"2026-11-30T18:58:24.180Z"}
```

Timestamp respons berjalan (menit yang sama dengan pengujian) — Worker benar-benar hidup
dalam mode `live` (`PROVIDER_MODE=live` di `wrangler.toml`), bukan mock. Pemilik rupanya
men-deploy setelah baseline ditulis; tidak ada bukti deploy di repo, tetapi endpoint live
adalah bukti yang lebih kuat daripada ketiadaan catatan.

**Batas verifikasi gateway:** route ber-auth (`/v1/rates`, `/v1/weather`, `/v1/dictionary`,
`/v1/geocode`, `/v1/translate`, `/v1/chat`, dst.) **tidak diuji** — semuanya memanggil
`requireInstallToken()` (`src/index.ts:154`) sebelum routing. Mengujinya butuh
`POST /v1/install` yang membuat install + token di KV Worker **produksi milik pemilik** —
ditolak sebagai penulisan state ke layanan produksi di luar cakupan read-only Fase 2.
Uji route ber-auth diserahkan ke Fase 13/17 lewat alur install sungguhan. Konsekuensinya:
provider hulu gateway (Open-Meteo, Frankfurter, dictionaryapi.dev, LibreTranslate) tetap
diverifikasi langsung sebagai kandidat P0 — dan semuanya hidup (lihat §5).

## 4. Sapu ulang Indonesia — 19/19 entri teruji (12 entri bucket IN_USE + 7 CANDIDATE; 16 probe mencakup 14 tool)

Semua 16 probe IN_USE mengembalikan HTTP 200 dengan data nyata. **Tidak satu pun dari 14
tool yang dipakai aplikasi mati** — status 2026-11-26 bertahan 5 hari kemudian.

| Tool / kandidat | Endpoint | Hasil |
|---|---|---|
| NUS-01 BMKG autogempa | `data.bmkg.go.id/.../autogempa.json` | 200, 416 B |
| NUS-01 BMKG gempaterkini | `.../gempaterkini.json` | 200, 4.172 B |
| NUS-01 BMKG gempadirasakan | `.../gempadirasakan.json` | 200, 4.544 B |
| NUS-02 BMKG prakiraan | `api.bmkg.go.id/publik/prakiraan-cuaca?adm4=31.71.01.1001` | 200, 8.013 B |
| NUS-02/03 emsifa provinsi | `www.emsifa.com/api-wilayah-indonesia/api/provinces.json` | 200, 1.165 B |
| NUS-04 Pahlawan | `indonesia-public-static-api.vercel.app/api/heroes` | 200, 32.076 B |
| NUS-05 Gunung Berapi | `.../api/volcanoes` | 200, 21.150 B |
| NUS-06 Doa Harian | `doa-doa-api-ahmadramadhan.fly.dev/api` | 200, 18.530 B |
| CORE-16 Alamat | `alamat.thecloudalert.com/api/cari/index/?keyword=jakarta` | 200, 503.543 B ⚠️ payload besar |
| NUS-07 Sekolah | `api-sekolah-indonesia.vercel.app/sekolah?nama=sman%201&page=1` | 200, 2.094 B |
| NUS-08 Hibersunda | `hibersunda.vercel.app/undakusukbasa/lebet` | 200, 478 B |
| NUS-09 Kunci TTS | `kunci-tts-api.vercel.app/api/answers?question=tidak` | 200, 341 B, total 7 |
| NUS-10 Quran API ID | `quran-api-id.vercel.app/surah/18` | 200, 349.281 B |
| NUS-11 Klasemen Bola | `football-standings-api-azharimm.vercel.app/leagues` | 200, 4.794 B |
| NUS-12 Pesantren | `api-pesantren-indonesia.vercel.app/provinsi.json` | 200, 1.155 B |
| CORE-15 MyQuran | `api.myquran.com/v2/sholat/jadwal/1301/2026-12-01` | 200, jadwal Jakarta 01/12/2026 |
| C01 Sekolah devapi.id | `sekolah.devapi.id/sekolah?nama=madani` | 200, 12.423 B ✅ |
| C02 Lirik azharimm | `song-lyrics-api-azharimm.vercel.app/search` + `/lyrics/{songId}` | 200 + 200 ✅ (dirantai) |
| C03 Alquran firebaseio | `al-quran-8d642.firebaseio.com/data.json` | 200, 85.519 B ✅ |
| C04 Sholat statically | `cdn.statically.io/.../semarang/2026/11.json` | 200 ✅, **2026/12.json 404** ⚠️ |
| C05 Kode Pos vanmason | `nbc.vanmason.web.id/service/kodepos/42173` | 200, 655 B ✅ |
| C06 Translasi azharimm | root `api-translate-azharimm.vercel.app/` | root 200, **endpoint nyata mati** ❌ |
| C07 Wikipedia ID | `id.wikipedia.org/w/api.php?...srsearch=Jakarta` | 200, 519 B ✅ |

Catatan penting:

- **C04 (statically):** file November hidup, tetapi file **Desember 2026 masih 404**
  (`Source repository returned status: 404`) pada 2026-12-01. File bulanan terbit dengan jeda
  (atau repo berhenti diperbarui). Nilai offline-cache tetap ada, tetapi sumber ini tidak
  dapat diandalkan sebagai sumber utama — hanya cadangan luring.
- **C06 (translasi azharimm):** root hanya mengembalikan metadata yang menunjuk endpoint
  nyata `api-translate.azharimm.site/translate?...`. Host itu **tidak dapat dihubungi**
  (DNS resolve, koneksi gagal https maupun http, dua kali). Fungsi terjemahan tidak dapat
  dipakai → UNAVAILABLE.
- **CORE-16:** respons 503 KB untuk kata kunci umum ("jakarta") — klien wajib membatasi /
  melakukan paging; bukan masalah provider.
- **Risiko azharimm tetap berlaku** (C02, NUS-11): 4 deployment azharimm lain tercatat mati.
  Lirik dan klasemen hidup hari ini, tetapi keduanya satu penyedia — fallback (Lyrics.ovh,
  OpenLigaDB) penting.

## 5. Global P0 — 8 kandidat

| Kandidat | Status | Bukti ringkas |
|---|---|---|
| Open-Meteo | VERIFIED_WITH_LIMITATIONS | 200, 25,6 °C/92% Jakarta. **Non-komersial saja**, CC BY 4.0, <10.000/hari, 5.000/jam, 600/menit (`open-meteo.com/en/terms`). Aplikasi berlangganan/beriklan = komersial → wajib langganan. |
| Frankfurter | VERIFIED | 200, EUR→USD 1,0894 (30 Nov 2026). Gratis **termasuk komersial**, tanpa kunci. v1 hidup; v2 tersedia. |
| Currency-api | VERIFIED_WITH_LIMITATIONS | 200 (curl), data 30 Nov 2026, segar. Repo **migrasi** ke `fawazahmed0/exchange-api` (nama paket npm tetap `@fawazahmed0/currency-api`). Percobaan urllib pertama timeout 20 dtk (flakiness CDN jsDelivr). |
| Free Dictionary | VERIFIED | 200, definisi "hello". "is—and always will be—free", tanpa kunci. |
| LibreTranslate | VERIFIED_WITH_LIMITATIONS | 200 `/languages`. `/translate` (POST) tidak diuji live. Instansi publik `libretranslate.de`; batas tidak dinyatakan di Swagger; AGPL-3.0. |
| Nominatim | VERIFIED_WITH_LIMITATIONS | 200 dengan UA identifikasi. Policy: **maks 1 req/detik**, UA/Referer wajib, atribusi OSM, ODbL, larang autocomplete/bulk/jual hasil, aplikasi harus bisa ganti layanan tanpa update. |
| REST Countries | AUTH_REQUIRED | v3.1 **dan** v5 tanpa kunci mengembalikan payload error `countries.version_deprecated` (HTTP 200 berisi error). v5 butuh akun + Bearer key (free tier ada). |
| Sunrise and Sunset | VERIFIED_WITH_LIMITATIONS | 200, status OK. Gratis, tanpa kunci, **atribusi wajib** (link terlihat), 429 bila berlebihan, "reasonable volumes". |

**Koreksi terhadap Fase 1:** klaim katalog "No Rate Limits" untuk Currency-api **tidak
terbukti** (tetap UNVERIFIED); yang terbukti hanya kesegaran datanya.

## 6. Flagged-verify — katalog https=no TERBUKTI SALAH untuk keduanya

| Kandidat | Status | Bukti |
|---|---|---|
| Quran Cloud (M-3429) | VERIFIED | `https://api.alquran.cloud/v1/surah/1` → 200, 1.845 B, Al-Fatihah. **HTTPS bekerja**; nilai `https=no` di katalog adalah data kedaluwarsa. Tanpa kunci. Lisensi tidak terekstrak dari halaman docs. |
| Quran-api (M-3430) | VERIFIED | `https://cdn.jsdelivr.net/gh/fawazahmed0/quran-api@1/editions.json` → 200 (curl), 239.987 B, 90+ bahasa / 440+ terjemahan. **HTTPS bekerja** via jsDelivr CDN; `https=no` salah. Bukan REST dinamis — file JSON statis per edisi; pin versi `@1`. README: "No Rate limits". |

Keduanya **batal di-exclude** (E1 tidak berlaku). Keduanya kini kandidat fallback Qur'an yang sah.

## 7. P1 — 22 kandidat

| Kandidat | Status | Bukti ringkas |
|---|---|---|
| Wiktionary | VWL | 200. MediaWiki etiquette: UA deskriptif wajib, serial, error `ratelimited`, cache. Konten CC BY-SA. |
| LanguageTool | VWL | 200 `/v2/languages` (host gratis). Gratis: 20 req/menit, 75.000 karakter/menit, 20.000 karakter/request. `/v2/check` (POST) tidak diuji live. |
| Lyrics.ovh | VERIFIED | 200, lirik "Yellow". Butuh artis+judul persis. Batas/lisensi UNVERIFIED. |
| Radio Browser | VWL | 200, 5 stasiun. Tanpa kunci. Docs anjurkan mirror via DNS (tidak terkonfirmasi dari halaman docs). |
| MusicBrainz | VWL | 200 dengan UA. Non-komersial gratis; **maks 1 req/detik**; IP diblokir bila dilanggar; UA bermakna wajib. |
| Open Trivia | VERIFIED | 200. Gratis, tanpa kunci, CC BY-SA 4.0, **1 req/5 detik per IP**. |
| Open Food Facts | VWL | 200 (v2 dan v3). **v2 deprecated — pakai v3.6.** 15 req/menit baca produk, 10 req/menit pencarian; UA kustom wajib; data ODbL. |
| USGS Earthquake | VERIFIED | 200 GeoJSON, 1 gempa terbaru. Tanpa kunci. |
| Air Quality Index (JuheAPI) | AUTH_REQUIRED | Katalog "none" salah — Juhe mewajibkan API key; host tidak teridentifikasi dari katalog. |
| Open Topo Data | VWL | 200, elevasi 22 m Jakarta. Gratis; **maks 100 lokasi/req, 1 call/detik, 1.000 call/hari**. |
| EuroRates | VERIFIED | 200, kurs EUR lengkap. Hanya pasangan EUR; batas/lisensi UNVERIFIED. |
| Ergast F1 | UNAVAILABLE | **404 — layanan dimatikan akhir 2024.** Pengganti Jolpica teruji 200 (lihat §9). |
| OpenLigaDB | VERIFIED | 200, hasil Bundesliga. Data ODbL. |
| balldontlie | AUTH_REQUIRED | **401 Unauthorized** — kini butuh API key; katalog "none" kedaluwarsa. |
| Inshorts News | UNAVAILABLE | **402 `DEPLOYMENT_DISABLED`** — deployment Vercel dimatikan. |
| BigDataCloud | VWL | 200 reverse-geocode Jakarta. Gratis, tanpa kunci; URL docs lama 404; batas/lisensi UNVERIFIED. |
| US Weather (NWS) | VWL | 200 GeoJSON. Gratis, open data; UA wajib; batas tidak dipublikasikan; **cakupan AS saja**. |
| RainViewer | VWL | 200. Gratis personal/edukasi/komunitas kecil; **atribusi wajib**; bukan komersial bervolume tinggi; tanpa SLA. |
| Indonesia Dictionary | UNVERIFIED | Provider tidak dapat diidentifikasi (halaman katalog hanya daftar kategori). |
| Datamuse | VWL | 200. Gratis tanpa kunci **sampai 1 Feb 2027** — sesudah itu kunci wajib (100.000 req/hari/key). |
| OpenSky Network | VWL | 200, 2 pesawat di atas Indonesia. Anonim **400 kredit/hari**, resolusi 10 dtk, `/states/all` saja; riset/non-komersial. |
| Universities List | REJECTED | **HTTPS gagal** (koneksi ditutup); HTTP 200 dengan data nyata. HTTP-only → tidak dapat dipakai dari APK. |

## 8. P1-watchlist — 18 kandidat

| Kandidat | Status | Bukti ringkas |
|---|---|---|
| SpaceX | UNAVAILABLE | **522** Cloudflare origin timeout (dua kali). |
| World Bank | VERIFIED | 200, data negara Indonesia. Gratis, tanpa kunci. |
| arXiv | VWL | 200 Atom XML. Format XML (bukan JSON); batas UNVERIFIED. |
| Advice Slip | VERIFIED | 200. Gratis. |
| Zen Quotes | VERIFIED | 200. Gratis. |
| Quotable Quotes | UNAVAILABLE | **Koneksi gagal** (HTTP 000, dua kali) — `api.quotable.io` mati. |
| JokeAPI | VERIFIED | 200 (safe-mode). Gratis, tanpa kunci, **120 req/menit**. |
| Official Joke | UNAVAILABLE | **503** Server Error (dua kali). |
| icanhazdadjoke | VERIFIED | 200 (butuh header `Accept: application/json`). |
| Cat Facts | VERIFIED | 200. |
| Dog Facts | VERIFIED | 200. |
| FishWatch | VERIFIED | 200, 243 KB (pakai filter). NOAA. |
| Songsterr | UNAVAILABLE | **404** — endpoint publik dihapus. |
| iTunes Search | VWL | 200. Batas Apple UNVERIFIED (halaman docs pindah). |
| Spaceflight News | VERIFIED | 200. |
| City Bikes | VERIFIED | 200. Gratis; syarat: cantumkan pemakaian + link. Cakupan Indonesia belum dicek. |
| MetaWeather | UNAVAILABLE | **Koneksi gagal** (HTTP 000) — mati, sesuai kecurigaan Fase 1. |
| NASA | AUTH_REQUIRED | **403** tanpa kunci — `api.nasa.gov` mewajibkan API key. |

## 9. P2 — 47 baris (46 API unik), semua DOCUMENTATION_ONLY

Verifikasi tingkat dokumentasi dari `_work/02-p2-docs.json`: untuk setiap nama, UID + nilai
`auth`/`https` diambil dari `_work/01-merged-inventory.json`, lalu halaman dokumentasi
katalog (`publicapi.dev/...`) diambil dan dipastikan HTTP 200.

- **Semua 47 halaman dokumentasi: HTTP 200.**
- **Auth terkonfirmasi:** 46 × `apiKey`, 1 × `X-Mashape-Key` (API-FOOTBALL).
- **HTTPS:** 40 × `yes`, 7 baris (**6 API unik**) **tidak diketahui** (katalog null):
  AccuWeather, Meteoblue, AudD, Calendarific, Abstract Public Holidays (= Holidays),
  HERE Maps. Keenam API ini wajib diverifikasi skema endpoint sebelum promosi apa pun.
- **Sinyal free-tier di halaman katalog** (kata "free tier/plan/freemium", bukan bukti paket):
  15 dari 47 baris (14 API unik) menyebutkannya (OpenWeatherMap, WeatherAPI, Meteosource,
  Meteoblue, GeoDB Cities, Currencylayer, Exchange-Rate, ExchangeRate-API, Exchangerate.host,
  AudD, CloudConvert, Api2Convert, Calendarific, Abstract Public Holidays/Holidays). **Detail paket
  free-tier semua UNVERIFIED** — tidak ada yang diperiksa ke halaman harga provider.
- **Duplikat:** "Holidays" dan "Abstract Public Holidays" adalah UID yang sama (M-1281) —
  daftar P2 menghitung satu API dua kali.
- **Tidak ada endpoint P2 yang diuji** (sesuai rencana; tanpa kredensial). Integrasi P2 hanya
  via gateway (secret server-side) atau kunci dari pengguna (SecretBox) — tidak pernah di APK
  langsung (Aturan 6).

Ringkasan per kategori (jumlah baris): Weather 5, Geocoding 5, Currency 4, Dictionaries 4,
News 4, Music 4, Food & Drink 4, Sports 1, Environment 3, Text Analysis 2, Photography 2,
Video 3, Documents 3, Calendar 3.

## 10. Keputusan kanonik per fungsi duplikat (rekomendasi Fase 2 → Fase 4)

| Fungsi | Kanonik (tetap/pakai) | Fallback | Alasan |
|---|---|---|---|
| Sekolah | NUS-07 `api-sekolah-indonesia.vercel.app` (terintegrasi) | C01 `sekolah.devapi.id` | Keduanya VERIFIED; NUS-07 sudah punya paging 5/halaman. Satu tool saja. |
| Qur'an (surah/ayat) | NUS-10 `quran-api-id.vercel.app` | F02 `quran-api` (jsDelivr, 440+ terjemahan) → F01 Quran Cloud → C03 firebaseio | NUS-10 paling lengkap (audio+terjemahan); F02 terbaik untuk terjemahan; C03 data tertua. |
| Kode pos | CORE-16 `alamat.thecloudalert.com` | C05 `nbc.vanmason.web.id` | Keduanya VERIFIED; CORE-16 sudah terintegrasi. |
| Jadwal sholat | CORE-15 `api.myquran.com` | C04 statically (cadangan luring saja) | C04 file Desember belum terbit — tidak layak sumber utama. |
| Kurs | Frankfurter (via gateway saat ini; direct fallback) | Currency-api (jsDelivr) | Frankfurter gratis termasuk komersial; Currency-api bergantung CDN + repo bermigrasi. |
| Kamus Inggris | Free Dictionary `api.dictionaryapi.dev` | Wiktionary | Keduanya VERIFIED; Free Dictionary paling sederhana. |
| Cuaca global | **Tetap via gateway** (Open-Meteo) | BMKG untuk Indonesia | Open-Meteo langsung = non-komersial saja; jangan panggil langsung bila dimonetisasi. |
| Terjemahan | LibreTranslate via gateway (CORE-11) | `libretranslate.de` langsung (hati-hati) | azharimm UNAVAILABLE; tidak ada alternatif lain yang hidup. |
| Geocode | Nominatim (fallback gateway) | BigDataCloud client-side | Nominatim 1 req/detik + atribusi; BigDataCloud tanpa kunci. |
| Lirik | C02 azharimm (search) | Lyrics.ovh (butuh artis+judul persis) | Keduanya VERIFIED; azharimm berisiko provider tunggal. |
| Data F1 | **Jolpica** `api.jolpi.ca` (VERIFIED) | — | Ergast mati; Jolpica format-kompatibel. |
| Data negara | — (tidak ada) | World Bank (parsial) | REST Countries kini butuh kunci. |

## 11. Asumsi, batasan, dan blocker

1. **Satu titik waktu.** Semua status berlaku 2026-12-01. Provider komunitas (Vercel/Fly.io/
   Firebase perseorangan) dapat mati sewaktu-waktu — 8 kasus mati ditemukan di fase ini saja.
2. **Satu request per endpoint.** Verifikasi membuktikan endpoint hidup + format respons,
   bukan ketahanan beban, bukan perilaku 429, bukan stabilitas lintas hari. Uji beban dan
   pemantauan berkala adalah pekerjaan Fase 10/13.
3. **POST tidak diuji live** (LibreTranslate `/translate`, LanguageTool `/v2/check`, dan
   semua route gateway ber-auth). Status keduanya VWL dengan batasan ini dicatat eksplisit.
4. **Lisensi/rate-limit UNVERIFIED** untuk sebagian besar kandidat Indonesia dan watchlist
   konten — provider komunitas umumnya tidak mempublikasikan ketentuan. Fase 11 harus menilai
   ulang sebelum rilis, terutama lirik lagu (hak cipta) dan konten berlisensi (CC BY-SA).
5. **Gateway:** deploy terverifikasi (health), tetapi route ber-auth belum teruji fungsional.
   Blocker Fase 0 **selesai untuk status deploy**, tersisa verifikasi fungsional (Fase 13/17).
6. **Katalog terbukti tidak dapat dipercaya pada 6 titik:** `https=no` salah untuk Quran
   Cloud + Quran-api; `auth=none` salah untuk REST Countries (kini berkunci), balldontlie,
   Air Quality Index (Juhe), NASA; Ergast tercatat hidup padahal mati. **Setiap kandidat
   yang dipromosikan Fase 3 wajib membawa bukti Fase 2, bukan klaim katalog.**
7. **Datamuse punya tenggat:** kunci wajib mulai 2027-02-01. Jangan bangun fitur di atasnya
   tanpa rencana kunci.
8. **Open-Meteo adalah blocker komersial yang sudah diputuskan datanya** (bukan asumsi):
   non-komersial + CC BY 4.0 + 10.000/hari. Keputusan monetisasi ada di Fase 4/11.

## 12. Rekomendasi titik mulai Fase 3

Urutan yang disarankan (berdasarkan VERIFIED + nilai + risiko):

1. **Fallback murah (tanpa fitur baru):** Frankfurter → CORE-13; Free Dictionary → CORE-14;
   Nominatim → geocode gateway; Quran-api (F02) → fallback NUS-10. Semuanya VERIFIED/VWL
   dengan batasan yang sudah dipetakan.
2. **Fitur baru risiko rendah:** Wikipedia (ensiklopedia), Lirik azharimm + Lyrics.ovh
   (dengan atribusi + catatan hak cipta), Open Trivia (kuis), Sunrise-Sunset (pelengkap
   sholat), Open Food Facts v3 (produk pangan).
3. **Fitur baru risiko sedang:** USGS gempa global (pelengkap NUS-01), OpenLigaDB (liga),
   Jolpica F1 (pengganti Ergast), Radio Browser, MusicBrainz (metadata musik, 1 req/detik),
   LanguageTool (cek grammar, batas ketat), OpenSky (penerbangan, anonim 400 kredit/hari),
   RainViewer (radar, non-komersial).
4. **Tunda sampai ada kunci/akun:** REST Countries (daftar akun gratis), balldontlie, NASA
   (kunci gratis), Air Quality Index (ganti provider — Juhe bukan pilihan), P2 apa pun.
5. **Jangan sentuh:** Ergast, Inshorts, MetaWeather, Quotable, Official Joke, Songsterr,
   SpaceX (sampai pulih), Universities List (http-only), Indonesia Dictionary (tak
   teridentifikasi), Translasi azharimm (endpoint mati).

## Lampiran — bukti mentah

- `_work/probe_phase2.py`, `_work/probe_phase2b.py` — script probe (dapat diulang).
- `_work/02-raw/probe_summary.json`, `_work/02-raw/probe_summary2.json` — ringkasan tiap
  request (status, waktu, ukuran, content-type, cuplikan isi).
- `_work/02-raw/*.body` — isi respons mentah tiap probe (56 + 22 file).
- `_work/02-docs/*.html` — halaman dokumentasi provider yang diambil (27 halaman).
- `_work/02-p2-docs.json` — hasil cek dokumentasi 47 baris P2.
- `_work/build_results_json.py` — pembangun `02-API-VERIFICATION-RESULTS.json` dari bukti di atas.
