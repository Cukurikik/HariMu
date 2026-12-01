# 01 — Analisis Duplikat (Fase 1, Agent 1)

> **Status:** Analisis duplikasi katalog, 2026-12-01.
> **Sumber:** `_work/01-merged-inventory.json` (3.647 baris) + 3 file sumber.
> **Metode:** kunci duplikat = (a) tautan katalog yang sama persis, (b) nama ternormalisasi
> (`lower` + rapikan spasi), (c) nama + host dokumentasi untuk katalog Indonesia.

## 1. Ringkasan

| Ukuran duplikasi | Nilai |
|---|---|
| Baris katalog mentah | 5.744 (MAIN 3.542 + AUTH 2.100 + INDONESIA 102) |
| Baris unik sesudah gabung per tautan | **3.647** (3.542 + 3 AUTH-only + 102 Indonesia) |
| Nama ternormalisasi berbeda | 2.178 |
| Nama muncul >1× | 1.423 grup, mencakup 2.892 baris (79,3% dari 3.647) |
| Grup tautan sama (>1 baris) | 29 grup, 58 baris |
| Grup tautan-sama dengan nilai auth/https berbeda antar baris | **24 dari 29** |
| Entri AUTH yang tidak ada di MAIN | 3 link |
| Entri MAIN `publicapis.dev` yang tidak ada di AUTH (auth tetap ?) | 670 |
| Duplikat internal katalog Indonesia (nama sama, provider beda) | 5 klaster nama (lihat §5) |

**Kesimpulan utama:** duplikasi katalog didominasi SATU pola — **API yang sama terdaftar di
dua situs katalog** (`publicapi.dev` + `publicapis.dev`) dengan baris terpisah. Ini bukan
3.542 API berbeda; populasi API unik global diperkirakan **≈2.076 nama berbeda di MAIN**
(2.178 nama berbeda di semua baris gabungan, termasuk Indonesia). Angka "3.542 API" tidak
boleh dikutip sebagai jumlah API unik.

## 2. Pola A — API yang sama di dua situs katalog (dominan)

Contoh terverifikasi (nama sama, kategori sama, tautan katalog berbeda situs):

| Nama | publicapis.dev | publicapi.dev | Field yang hilang di twin publicapis.dev |
|---|---|---|---|
| SniffCat | M-0001 (Anti-Malware, auth merged apiKey) | M-1751 (Anti-Malware, apiKey, https=no) | auth/https/cors di MAIN (auth terisi dari file AUTH) |
| Open-Meteo | M-1001 (auth ?, https ?, cors ?) | M-2143 (none/yes/yes) | auth/https/cors |
| Frankfurter | M-1373 (?) | M-3282 (none/yes/yes) | auth/https/cors |
| Currency-api | M-1477 (?) | M-3291 (none/yes/yes) | auth/https/cors |
| Free Dictionary | M-1370 (?) | M-3149 (none/yes/no) | auth/https/cors |
| LibreTranslate | M-1173 (?) | M-2308 (none/yes/no) | auth/https/cors |
| Nominatim | M-1073 (?) | M-2843 (none/yes/yes) | auth/https/cors |
| REST Countries | M-0897 (?) | M-2830 (none/yes/yes) | auth/https/cors |
| Quran Cloud | M-0925 (?) | M-3429 (none/**no**/yes) | auth/https/cors |
| JokeAPI | M-0512, M-1207 (?) | M-2056, M-2945 (none/yes/yes) | auth/https/cors |
| TheMealDB | M-0794 (apiKey/?/yes) | M-3000 (apiKey/yes/yes) | https |
| OpenWeatherMap | M-0987 (apiKey/?/unknown) | M-2140 (apiKey/yes/no) | https |

**Aturan kanonik untuk Fase 2:** bila sebuah API punya twin di dua situs, pakai **baris
`publicapi.dev`** sebagai kanonik (field lengkap), dan catat twin `publicapis.dev` sebagai
duplikat. Pengecualian: bila baris publicapi.dev-nya bertentangan dengan twin lain (lihat §3),
tandai keduanya UNVERIFIED dan verifikasi dari dokumentasi asli.

Dampak pada hitungan: 1.423 nama berulang mencakup 2.892 baris — artinya ~1.469 baris
(2.892 − 1.423) adalah baris duplikat-nama. Setelah gabung per tautan (3.647 baris), sisa
duplikasi nama antar-tautan tetap besar karena twin dua situs memakai tautan berbeda.

## 3. Pola B — satu API di dua kategori (29 grup tautan-sama)

Seluruhnya dari `publicapi.dev` (tautan katalog sama, nama sama/persis, kategori berbeda).
22 dari 29 adalah pasangan **AI / Machine Learning** — cross-listing sistematis situs itu.

| # | Tautan | Baris |
|---|---|---|
| 1 | publicapi.dev/geekflare-api | Geekflare [Development, API Key, https=yes] / Geekflare [AI, API Key, https=no] |
| 2 | publicapi.dev/wolfram-alpha-api | WolframAlpha [AI, apiKey, no] / [Machine Learning, apiKey, yes] |
| 3 | publicapi.dev/unplugg-api | Unplugg [AI, no] / [Machine Learning, yes] |
| 4 | publicapi.dev/summarize-text-with-ai-api | Summarize Text with AI [AI, no] / [Machine Learning, yes] |
| 5 | publicapi.dev/sky-biometry-api | SkyBiometry [AI, no] / [Machine Learning, yes] |
| 6 | publicapi.dev/roboflow-universe-api | Roboflow Universe [AI, no] / [Machine Learning, yes] |
| 7 | publicapi.dev/perspective-api | Perspective [AI, no] / [Machine Learning, yes] |
| 8 | publicapi.dev/open-ai-api | OpenAI [AI, no] / [Machine Learning, yes] |
| 9 | publicapi.dev/nlp-cloud-api | NLP Cloud [AI, no] / [Machine Learning, yes] |
| 10 | publicapi.dev/messenger-x-io-api | MessengerX.io [AI, no] / [Machine Learning, yes] |
| 11 | publicapi.dev/machinetutors-api | Machinetutors [AI, no] / [Machine Learning, yes] |
| 12 | publicapi.dev/keen-io-api | Keen IO [AI, no] / [Machine Learning, yes] |
| 13 | publicapi.dev/irisnet-api | Irisnet [AI, no] / [Machine Learning, yes] |
| 14 | publicapi.dev/inferdo-api | Inferdo [AI, no] / [Machine Learning, yes] |
| 15 | publicapi.dev/imagga-api | Imagga [AI, no] / [Machine Learning, yes] |
| 16 | publicapi.dev/gladia-api | Gladia [AI, no] / [Machine Learning, yes] |
| 17 | publicapi.dev/eden-api | Eden [AI, no] / [Machine Learning, yes] |
| 18 | publicapi.dev/dialogflow-api | Dialogflow [AI, no] / [Machine Learning, yes] |
| 19 | publicapi.dev/cohere-api | Cohere [AI, no] / [Machine Learning, yes] |
| 20 | publicapi.dev/cloudmersive-api | Cloudmersive [AI, no] / [Machine Learning, yes] |
| 21 | publicapi.dev/clarifai-api | Clarifai [AI, OAuth, no] / [Machine Learning, OAuth, yes] |
| 22 | publicapi.dev/ai-ml-api | AI/ML [AI, no] / AI/ML API [Machine Learning, yes] |
| 23 | publicapi.dev/ai-for-thai-api | AI For Thai [AI, no] / [Machine Learning, yes] |
| 24 | publicapi.dev/databricks-api | Databricks [Cloud Storage & File Sharing, no] / [Development, yes] |
| 25 | publicapi.dev/spotify-api | Spotify [Podcasts] / [Music] |
| 26 | publicapi.dev/joke-api | JokeAPI [Entertainment] / [Games & Comics] |
| 27 | publicapi.dev/fuck-off-as-a-service-api | Fuck Off As A Service [Entertainment] / [Social] |
| 28 | publicapi.dev/cloudmersive-validate-api | Cloudmersive Validate [Phone] / [Email] |
| 29 | publicapi.dev/adopt-a-pet-api | AdoptAPet [Animals] / [Book] |

**Temuan kritis (inkonsistensi data):** 24 dari 29 grup membawa nilai `https` (dan 1 grup
nilai `auth`) yang BERBEDA antar baris kembar untuk API dan tautan yang sama. Polanya
sistematis: baris AI hampir selalu `https=no`, baris Machine Learning hampir selalu
`https=yes`. Contoh paling jelas: OpenAI — `M-1767 [AI] https=no` vs `M-2021
[Machine Learning] https=yes`, tautan sama. Artinya **field https di snapshot
`publicapi.dev` tidak dapat dipercaya untuk kategori AI** — dan kemungkinan juga tidak
untuk kategori lain (hanya AI/ML yang punya pasangan kembar sehingga inkonsistensinya
terlihat). Implikasi:

- Jangan jadikan `https=no` di kategori AI sebagai alasan exclude mutlak tanpa cek Fase 2
  (tetap masuk exclusion list sebagai "butuh verifikasi", bukan "terbukti http").
- Sebaliknya, `https=yes` pada baris ML untuk API yang sama juga tidak membuktikan endpoint
  sebenarnya https — Fase 2 harus memeriksa endpoint asli, bukan baris katalog.
- Hitungan "AI: 53 https=no" di matriks kategori adalah artefak data, bukan 53 API http.

## 4. Pola C — nama sama, API berbeda (tabrakan nama)

Nama yang sama tidak selalu berarti API yang sama. Klaster yang terverifikasi:

| Nama | Baris | Kenyataan |
|---|---|---|
| Kode Pos | ID-070 (bachors), ID-071 (vanmason), ID-072 (sooluh) | 3 provider berbeda; nasib berbeda: ALIVE_UNUSED / CANDIDATE / DEAD |
| Quran API / Qur'an | ID-053, ID-058, ID-061, ID-062, ID-063 + M-0924, M-0926, M-3429 | ≥6 implementasi Qur'an berbeda (wanrabbae, dya, rzkytmgr, renomureza, penggguna, alquran.cloud, quran-api) |
| KBBI | ID-008, ID-012, ID-013, ID-016 (+ ID-009 luring) | 4 implementasi KBBI berbeda; 1 DEAD (azharimm), 3 UNPROVEN |
| LK21 | ID-028, ID-029 | 2 scraper berbeda untuk situs yang sama; keduanya di-exclude (konten tak berlisensi) |
| JokeAPI | M-0512/M-2056 (Entertainment) + M-1207/M-2945 (Games & Comics) | API yang sama di 2 kategori (Pola B) + twin dua situs (Pola A) — 4 baris, 1 API |
| Spotify | M-0612/M-2003 (Podcasts) + M-0842/M-2631 (Music) | 1 API, 2 kategori (Pola B) + twin dua situs |
| Indodax | M-1244, M-3313, ID-004 | API yang sama di katalog global (apiKey) + katalog Indonesia (UNPROVEN) |
| OpenAI | M-0442, M-1767, M-2021 | 1 API, 3 baris (twin situs + kembar kategori) |

**Aturan untuk Fase 2:** kunci identitas API adalah **nama + host endpoint asli**, bukan nama
saja. Untuk katalog Indonesia, kunci yang dipakai di analisis ini adalah `documentationUrl`.

## 5. Pola D — duplikat internal katalog Indonesia

| Klaster | Entri | Status sapuan 2026-11-26 | Keputusan Fase 1 |
|---|---|---|---|
| Kode Pos | bachors (ID-070), vanmason (ID-071), sooluh (ID-072) | ALIVE_UNUSED / CANDIDATE / DEAD | Hanya vanmason yang masuk shortlist P0 (fallback CORE-16) |
| Qur'an | Al-Qur'an Indonesia, Alquran ID, Holy Quran API, Quran API, Quran API ID, Quran JSON | UNPROVEN ×5, IN_USE ×1 (Quran API ID) | Hanya Quran API ID yang dipakai; Alquran ID (firebaseio) P0 sebagai fallback; sisanya UNPROVEN |
| KBBI | API KBBI Daring, KBBI API, KBBI Complete, New KBBI API (+ KBBI Luring) | UNPROVEN ×3, DEAD ×1, NON_HOSTED ×1 | Tidak ada kandidat KBBI siap — celah kamus Indonesia tetap terbuka |
| Sekolah | API Data Sekolah Indonesia (ID-006), API Data Sekolah Seluruh Indonesia (ID-007), Data Sekolah API (ID-010) | IN_USE / CANDIDATE / UNPROVEN | Pilih satu antara ID-006 (dipakai) dan ID-007 (fallback); ID-010 UNPROVEN |
| Berita Indonesia | API Berita Indonesia, Berita Indo API, Indo News API, CNN, Detik, Jakarta Post, Lazy Media | DEAD ×3, UNPROVEN ×4 | Tidak ada kandidat berita Indonesia siap |
| Hadith/Qur'an | Hadith API, Dua & Dhikr, Waktu Sholat, Jadwal Sholat | UNPROVEN ×3, CANDIDATE ×1 (Jadwal Sholat) | Hanya Jadwal Sholat yang P0 |
| RS-bed / COVID | rs-bed availability, rs-bed-covid-indo, Data COVID-19, RS rujukan COVID | UNPROVEN ×2, DEAD ×1, ALIVE_UNUSED-kedaluwarsa ×1 | Semua di-exclude default (E6) |

## 6. Pola E — duplikasi AUTH vs MAIN (file AUTH bukan katalog terpisah)

- 2.070 dari 2.100 link AUTH (98,6%) sudah ada di MAIN. File AUTH adalah **irisan ber-auth
  dari MAIN + data scrape**, bukan katalog independen.
- 3 link AUTH tidak ada di MAIN (semua `publicapis.dev`, hasil scrape 1.705 halaman vs 1.703
  baris MAIN): SniffCat (`A-1034`, kategori sampah `All`), 0xArchive (`A-1035`,
  Cryptocurrency), WordsAPI (`A-1036`, Dictionaries). Ketiganya apiKey.
- Sebaliknya, 670 baris MAIN `publicapis.dev` tidak ada di AUTH — inilah sisa "auth tidak
  diketahui" (lihat `01-API-QUALITY-ANALYSIS.md` §1). Bukan duplikat yang hilang, melainkan
  halaman yang tidak ter-scrape atau tidak ber-auth saat scrape (tidak dapat dibedakan dari
  katalog — Fase 2 harus memeriksa).

## 7. Pola F — varian nama kategori (duplikasi taksonomi)

| Varian | Keterangan |
|---|---|
| `Documents &amp; Productivity` (MAIN) vs `Documents & Productivity` (AUTH) | Entitas HTML yang sama; dinormalisasi di inventory |
| `Games &amp; Comics` vs `Games & Comics` | Sama; dinormalisasi |
| `Book` (1 entri) vs `Books` (51) | `Book` hanya berisi AdoptAPet (juga di Animals) — salah klasifikasi, bukan kategori nyata |
| `All` (1 entri, hanya di AUTH) | Kategori sampah scrape (SniffCat) |
| `AI` vs `Machine Learning` | 22 API sama di keduanya — bukan dua populasi |
| Kategori Indonesia (16) vs global (54) | Dua taksonomi berbeda; nama bisa sama arti beda (mis. `Buku` vs `Books`, `Berita` vs `News`) |

## 8. Rekomendasi untuk Fase 2/3

1. **Pakai UID inventory** (`M-####`/`A-####`/`ID-###`) sebagai kunci rujukan, bukan nama —
   nama bertabrakan (Kode Pos, Qur'an, KBBI).
2. **Kanonkikasi twin dua situs** sebelum verifikasi: verifikasi SATU endpoint per API unik,
   bukan per baris katalog (menghemat ~1.469 verifikasi duplikat).
3. **Untuk 29 grup tautan-sama**, verifikasi dari dokumentasi asli; jangan percaya field
   https/auth salah satu baris kembar.
4. **Untuk klaster Indonesia (Kode Pos, Qur'an, KBBI, Sekolah, Berita)**, putuskan SATU
   provider kanonik per fungsi di Fase 3/4 — jangan bawa dua provider fungsi-sama ke
   implementasi tanpa alasan fallback yang eksplisit.
5. **Perkiraan populasi API unik** (untuk laporan akhir): global ≈2.076 nama berbeda di MAIN
   (batas atas; sebagian nama sama = API berbeda, sebagian nama beda = API sama) + Indonesia
   102 baris dengan `documentationUrl` yang semuanya berbeda (tidak ada duplikat URL persis),
   tetapi ~7 klaster fungsi-duplikat (Kode Pos, Qur'an, KBBI, Sekolah, Berita, RS-bed, COVID)
   − tumpang tindih global↔Indonesia ≈1 (Indodax). Angka 3.542/5.744 **bukan** jumlah API unik.
