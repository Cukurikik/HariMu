# 01 — Exclusion List (Fase 1, Agent 1)

> **Status:** Daftar entri yang TIDAK boleh diintegrasikan (atau hanya boleh dengan syarat
> yang ditulis), 2026-12-01.
> **Sumber:** `_work/01-merged-inventory.json` (3.647 baris), `docs/PUBLIC_API_STATUS.md`.
> **Sifat daftar:** exclusion di sini berlaku pada **level katalog Fase 1**. "Exclude" berarti:
> jangan masuk shortlist, jangan diverifikasi dulu di Fase 2, jangan diimplementasikan —
> kecuali aturan itu sendiri menyatakan syarat re-admit. Aturan yang ditandai
> "sementara" dapat dicabut Fase 2 bila bukti baru muncul.

## 1. Aturan exclusion

| Kode | Aturan | Dasar |
|---|---|---|
| E1 | HTTPS = no (314 baris) — exclude dari integrasi langsung | `network_security_config.xml` melarang cleartext; pengecualian cleartext untuk pihak ketiga tidak boleh ditambahkan |
| E2 | Konten / ToS bermasalah — exclude permanen | Profanitas, konten dewasa, konten tak berlisensi, scraper yang melanggar ToS |
| E3 | Mati pada sapuan 2026-11-26 (19 Indonesia) — exclude sementara | `PUBLIC_API_STATUS.md`; re-admit hanya bila Fase 2 membuktikan hidup kembali |
| E4 | Bukan API ter-hosting (5 Indonesia) — exclude permanen | Library/wrapper; bukan HTTP API publik |
| E5 | Wajib self-host (4 baris global) — exclude permanen | HariMu tidak punya server self-host (kecuali AI Gateway Cloudflare) |
| E6 | Data COVID kedaluwarsa (32 baris) — exclude default | Sumber data berhenti diperbarui; re-admit hanya bila Fase 2 membuktikan feed masih diperbarui |
| E7 | Scraper tidak resmi / hak cipta tidak jelas (Indonesia, UNPROVEN) — exclude sementara | Hak cipta + ToS; re-admit hanya bila Fase 2/11 membuktikan lisensi memadai |
| E8 | Kategori developer-only sebagai fitur pengguna — exclude sebagai fitur | Development, Test Data, CI, Programming, dsb. (boleh dipakai sebagai dukungan dev/test) |
| E9 | Auth berat tanpa jalur kunci yang sah — bukan exclude, tetapi tidak masuk P0/P1 | 1.767 apiKey + 311 OAuth: hanya lewat gateway (server-side) atau kunci pengguna (SecretBox); tidak pernah hardcode di APK (Aturan 6) |
| E10 | Data pemerintah negara lain sebagai fitur Indonesia — di luar cakupan | Bukan exclude keras; jangan jadikan fitur NUSANTARA |

## 2. Ringkasan hitungan

| Ukuran | Nilai |
|---|---|
| Baris gabungan | 3.647 |
| Union aturan keras E1+E2+E3+E4+E5+E6 | **382 baris (10,5%)** |
| — di antaranya auth=none | 197 baris (yang paling menipu: tanpa kunci tetapi tetap tidak boleh dipakai) |
| Per aturan (tumpang tindih antar aturan ada) | E1: 314, E6: 32, E3: 19, E2: 13, E4: 5, E5: 4 |
| Baris yang TIDAK di-exclude keras | 3.265 (termasuk 670 auth-? dan 48 UNPROVEN Indonesia — keduanya "belum dinilai", bukan "layak") |

## 3. E1 — HTTPS = no (314 baris)

Seluruh daftar ada di inventory (filter `https=no`). 12 kategori terbesar: AI 53, Business 29,
Art & Design 27, Books 23, Animals 20, Anti-Malware 19, Anime 19, Calendar 18, Blockchain 16,
Transportation 14, Government 9, Authentication & Authorization 8.

**Dua baris yang dikecualikan dari E1 mutlak** (masuk flagged-verify, bukan exclude permanen —
lihat `01-API-QUALITY-ANALYSIS.md` §8.5): Quran Cloud (M-3429) dan Quran-api (M-3430).
Alasan: nilai https=no pada keduanya dicurigai sebagai data katalog kedaluwarsa, mengingat
inkonsistensi https yang terbukti pada 24/29 grup tautan-sama. Fase 2 memeriksa skema
endpoint asli; bila benar http → exclude permanen.

**Catatan khusus kategori AI:** 53 baris AI https=no kemungkinan besar artefak snapshot
(lihat `01-API-DUPLICATE-ANALYSIS.md` §3 — baris kembar ML-nya https=yes). Aturan E1 tetap
berlaku sebagai default, tetapi Fase 2 boleh menguji ulang endpoint AI yang masuk
pertimbangan — dengan prioritas rendah, karena hampir semua API AI juga apiKey (E9).

## 4. E2 — Konten / ToS bermasalah (13 baris bernama)

| Nama (UID) | Kategori | Alasan |
|---|---|---|
| Fuck Off As A Service (M-2057, M-2405) | Entertainment, Social | Profanitas sebagai layanan — tidak layak untuk aplikasi umum |
| NekosPro (M-2123) | Anime | Deskripsi katalog menyebut konten NSFW |
| LK21 & NontonDrama (ID-028) | Hiburan | Streaming tidak berlisensi |
| LK21 API (ID-029) | Hiburan | Streaming tidak berlisensi |
| Unofficial Youtube Api (ID-090) | Sosial Media | Scraper YouTube tidak resmi (ToS) |
| Facebook Video Downloader (ID-088) | Sosial Media | Pengunduh konten pihak ketiga (ToS + hak cipta) |
| Twitter Trends (ID-089) | Sosial Media | Bergantung endpoint Twitter yang tidak stabil + ToS |
| Google Playstore (ID-095) | Utilitas | Scraper toko aplikasi (ToS) |
| Catboy (M-3509) | Anime | Konten dewasa-adjacent; nilai nol untuk workshop — exclude |
| Wibu API (M-2121) | Anime | Konten anime NSFW-adjacent — exclude |
| PayUs-as-a-Service (M-0241, M-1806) | Development | Juga E5 (self-hostable); pesan tagihan palsu — bukan fitur |
| Proxmox VE API (M-0400, M-1920) | Development | Juga E5 (API server self-hosted) |

Catatan: entri klasifikasi NSFW (Imagga, Cloudmersive, Inferdo, Machinetutors, Verisys —
15 baris menyebut "NSFW" di deskripsi) **tidak** masuk E2 — mereka adalah layanan
*moderasi/deteksi* NSFW, bukan penyedia konten dewasa. Mereka tetap tidak masuk shortlist
(kategori AI, apiKey, E9), tetapi alasannya bukan konten.

## 5. E3 — Mati pada sapuan 2026-11-26 (19 entri Indonesia)

| Nama (ID) | Endpoint (sapuan) | Status |
|---|---|---|
| Masak Apa (ID-003) | masak-apa-tomorisakura.vercel.app/api/recipes | 500 FUNCTION_INVOCATION_FAILED |
| Rekeningku (ID-005) | api.rekeningku.com | DNS hilang |
| KBBI API / azharimm (ID-012) | kbbi-api-azharimm.vercel.app | 404 DEPLOYMENT_NOT_FOUND |
| Spesifikasi HP (ID-034) | phone-specs-api-azharimm.vercel.app | 404 DEPLOYMENT_NOT_FOUND |
| Currency Exchange / azharimm (ID-041) | currency-exchange-api-azharimm.vercel.app | 404 DEPLOYMENT_NOT_FOUND |
| Google Trends / azharimm (ID-096) | google-trends-api-azharimm.vercel.app | 404 DEPLOYMENT_NOT_FOUND |
| Info Gempa & Cuaca (ID-102) | cuaca-gempa-rest-api.vercel.app | 404 DEPLOYMENT_NOT_FOUND |
| Data COVID-19 Indonesia (ID-050) | apicovid19indonesia-v2.vercel.app/api | 500 FUNCTION_INVOCATION_FAILED |
| API Berita Indonesia (ID-081) | api-berita-indonesia.vercel.app/cnn/terbaru/ | 402 DEPLOYMENT_DISABLED |
| Berita Indo API (ID-082) | berita-indo-api.vercel.app | 402 DEPLOYMENT_DISABLED |
| Indo News API (ID-085) | indo-news-api.vercel.app | 402 DEPLOYMENT_DISABLED |
| Dayoff API (ID-044) | dayoffapi.vercel.app | 402 DEPLOYMENT_DISABLED |
| Kode Pos / sooluh (ID-072) | kodepos.vercel.app/search/?q=… | 402 (mirror onrender tidur di free tier) |
| Daftar Stasiun Kereta Api (ID-066) | booking.kai.id/api/stations2 | 403 menolak akses publik |
| Nusantara API (ID-075) | nusantara.clowdlab.com/docs | 403 Cloudflare challenge |
| KyioAPI (ID-078) | api.kyio.web.id/docs | 403 Cloudflare challenge |
| Manga/Komik Bahasa Indonesia (ID-030) | mangamint.kaedenoki.net/api/... | Hanya halaman pengalihan JavaScript |
| BMKG JSON API / ibnux (ID-101) | ibnux.github.io/BMKG-importer/… | 404 endpoint contoh hilang |
| Puasa Sunnah API (ID-060) | api.puasa-sunnah.granitebps.com/api/v1/puasa?year=… | 404 (Swagger hidup; path perlu dibaca dari swagger/doc.json) |

**Pola yang perlu dicatat:** 5 dari 19 adalah deployment azharimm yang mati — kerapuhan
provider tunggal yang sama juga mengancam kandidat P0 lirik lagu & translasi (I-P0-2, I-P0-6).
Fase 2 harus menyapu ulang seluruh 19 entri ini; yang hidup kembali dapat keluar dari E3
dengan bukti.

## 6. E4 — Bukan API ter-hosting (5 entri Indonesia)

| Nama (ID) | Jenis | Alasan |
|---|---|---|
| API KBBI Luring (ID-009) | Basis data SQL | Harus dijalankan sendiri |
| Python 3 API wrapper PDDIKTI (ID-017) | Pustaka Python | Wrapper, bukan API |
| idn-area (ID-069) | Pustaka data wilayah | Library, bukan API |
| Whatsapp Cloud API Wrapper (ID-091) | Wrapper | Butuh token Meta |
| Whatsapp Official API (ID-092) | API resmi Meta | Butuh token Meta; di luar katalog tanpa-auth |

## 7. E5 — Wajib self-host (4 baris global)

PayUs-as-a-Service (M-0241, M-1806) — "self-hostable API"; Proxmox VE API (M-0400,
M-1920) — "API of self-hosted Proxmox VE". Keduanya juga tercakup E2/E8. Catatan: sebagian
besar dari 48 UNPROVEN Indonesia juga diduga self-host/README-only, tetapi mereka tidak
dimasukkan E5 — mereka sudah tertahan sebagai UNPROVEN (bukan exclude keras) karena
dokumentasinya belum dibaca satu per satu; Fase 2 yang memutuskan.

## 8. E6 — Data COVID kedaluwarsa (32 baris)

Seluruh entri bernama COVID/Coronavirus di kategori Health/Kesehatan — 15 nama unik global
(×2 twin situs) + 3 Indonesia:

Global (no-auth + https=yes, tetapi data berhenti diperbarui — exclude default):
COVID-19 Tracker Canada, COVID-19 Tracker Sri Lanka, Covid-19 Philippines, Covid-19 Live
Data, Covid-19 JHU CSSE, Covid-19 India, Covid-19 Government Response, Covid-19 Datenhub,
Covid-19, Covid Tracking Project, Coronavirus in the UK, Coronavirus, Dataflow Kit COVID-19,
Quarantine, Open Disease (juga mencakup Influenza — tetap exclude default karena sumber
utamanya COVID-era; re-admit bila terbukti diperbarui).

Indonesia: Data COVID-19 di Indonesia (ID-050, juga E3-DEAD), API ketersediaan kamar RS
COVID/Non-COVID (ID-049, UNPROVEN), Data RS rujukan covid-19 (ID-052, ALIVE_UNUSED —
data berhenti sekitar 2020).

**Syarat re-admit:** Fase 2 membuktikan feed masih diperbarui (tanggal pembaruan terakhir
di respons) DAN sumbernya otoritatif. Tanpa bukti itu, tetap exclude.

## 9. E7 — Scraper tidak resmi / hak cipta tidak jelas (Indonesia UNPROVEN)

Entri UNPROVEN berikut mengandung sinyal "Unofficial" di namanya atau pola scraper — jangan
jadikan kandidat sebelum Fase 2/11 memeriksa lisensi dan ToS sumbernya:

1Cak API (ID-019), AnimeAPI (ID-020), Anitop API (ID-021), Epic Free Games API (ID-022),
FILMAPIK API (ID-023), JagoKata (ID-024), Katanime (ID-025), Manga/Komik (ID-030 — juga
E3), MyInstants (ID-031), Otakudesu API (ID-032), Strygwyr Dota 2 API (ID-035),
Unofficial Liga Indonesia (ID-038), YAAAS (ID-039), Distrowatch API unofficial (ID-094),
CNN Indonesia (ID-083), Detik News API (ID-084), Jakarta Post API (ID-086),
The Lazy Media API (ID-087) — keempat berita ini UNPROVEN; path beritanya 404 pada sapuan
(`jakpost.vercel.app/api` dan `the-lazy-media-api.vercel.app/api` hanya menjawab JSON
sapaan; `/api/latest` dan `/api/terbaru` 404).

## 10. E8 — Kategori developer-only sebagai fitur pengguna

| Kategori | Baris | Alasan |
|---|---|---|
| Development | 365 | Perkakas developer (IP, JSON, QR, chart, mock) |
| Test Data | 49 | Data palsu untuk pengujian |
| Continuous Integration | 14 | CI/dev |
| Programming | 19 | Kompetisi/konversi kode |
| Authentication & Authorization | 19 | Layanan auth |
| Anti-Malware | 38 | Pemindai malware |
| Patent | 8 | Data paten |
| Open Source Projects | 20 | Data GitHub (kecuali Datamuse — sudah P1 sebagai pencari kata) |

Pengecualian kecil yang dicatat sebagai watchlist (bukan fitur utama, hanya utilitas yang
mungkin berguna di dalam tool existing): QR code / Qrcode Monkey (M-3179), QuickChart
(M-3178), Image-Charts (M-3213), Statically (M-3158), RSS feed to JSON (M-3174),
Postman Echo (M-3277, dukungan dev). Keputusan ada di Fase 3/4.

## 11. E9 — Auth berat (bukan exclude, tetapi pagar)

1.767 baris apiKey + 311 baris OAuth **tidak** di-exclude — mereka adalah populasi P2.
Tetapi: tidak satu pun boleh diintegrasikan dengan kunci yang di-hardcode di APK (Aturan 6).
Jalur yang sah: (a) lewat AI Gateway (secret di Worker), (b) kunci dari pengguna yang
disimpan di SecretBox. Bila tidak ada jalur sah untuk suatu API, API itu praktis
ter-exclude sampai jalurnya dibangun (keputusan Fase 6/11).

## 12. E10 — Data pemerintah negara lain (di luar cakupan, bukan exclude keras)

60 baris no-auth Government (Open Government ACT/Australia/Argentina/…/USA, Census.gov,
Data.gov, dsb.) tidak dijadikan fitur NUSANTARA — nilai langsung untuk pengguna Indonesia
rendah. Pola integrasi data terbukanya tetap relevan sebagai referensi arsitektur.
Bila Fase 3 menginginkan data pemerintah non-Indonesia, harus ada justifikasi produk
yang eksplisit.

## 13. Yang TIDAK di-exclude tetapi belum dinilai

| Populasi | Jumlah | Status |
|---|---|---|
| Auth tidak diketahui (residual publicapis.dev) | 670 | Belum dinilai — butuh verifikasi Fase 2 bila masuk pertimbangan |
| Indonesia UNPROVEN | 48 | Belum dinilai — dokumentasi hidup, endpoint tidak terbukti |
| ALIVE_UNUSED Indonesia | 11 | Hidup tetapi tidak dipakai — dapat dipertimbangkan ulang Fase 3 (dengan alasan produk) |
| P2 (apiKey, tier HIGH) | 34 nama | Belum dinilai free-tier/lisensinya |
| Kategori LOW sebagai fitur | ~1.000+ baris | Tidak di-exclude keras, tetapi tidak direkomendasikan (lihat matriks kategori) |

## 14. Riwayat perubahan daftar ini

| Tanggal | Perubahan | Oleh |
|---|---|---|
| 2026-12-01 | Daftar awal (Fase 1) | Agent 1 |
| — | Re-admit / perubahan hanya lewat adendum Fase 2+ dengan bukti | Agent 2+ |
