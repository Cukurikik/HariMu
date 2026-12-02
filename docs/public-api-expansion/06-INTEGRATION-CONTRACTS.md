# 06 — Integration Contracts (Fase 6, Agent 6)

> **Fase:** Phase 6 (direktif) — API Architecture Design.
> **Tanggal:** 2026-12-01.
> **Arsitek:** Agent 6 — API Architecture Engineer.
> **Sifat dokumen:** **normatif** — kontrak di sini mengikat implementasi
> Fase 7–10. Bila implementasi tidak dapat memenuhi sebuah kontrak, yang
> diubah adalah kontraknya (lewat ADR baru + persetujuan Agent 0), bukan
> dengan pelanggaran diam-diam.
> **Dokumen pendamping:** `06-API-ARCHITECTURE.md` (desain),
> `06-ARCHITECTURE-DECISIONS.md` (ADR-06-01…14),
> `06-API-SECURITY.md` (masukan keamanan ke Fase 11).
> **Versi kontrak:** 1.3 (2026-12-02). Perubahan dicatat di §16.

---

## C-01 — Kontrak klien HTTP bersama (`HarimuHttp`)

**Tujuan:** satu jalur transport untuk semua HTTP keluar (ADR-06-01, ADR-06-09).

1. **Satu factory.** Semua `OkHttpClient` dibangun lewat
   `HarimuHttpClientFactory` di `core/network/`. Konstruksi `OkHttpClient.Builder()`
   langsung di luar factory **dilarang** setelah migrasi selesai (pengecualian
   sementara selama migrasi bertahap — dicatat di kode dengan `// TODO(Fase 6)`).
2. **Profil timeout** (ADR-06-02). Nilai normatif:

   | Profil | connect | read | write | call |
   |---|---|---|---|---|
   | `TEXT` | 15 dtk | 20 dtk | 15 dtk | 30 dtk |
   | `TEXT_SLOW` | 15 dtk | 45 dtk | 15 dtk | 60 dtk |
   | `GATEWAY_TEXT` | 20 dtk | 30 dtk | 30 dtk | 60 dtk |
   | `GATEWAY_BINARY` | 20 dtk | 180 dtk | 180 dtk | 300 dtk |
   | `GATEWAY_JOB` | 20 dtk | 30 dtk | 30 dtk | 60 dtk |
   | `UPLOAD` | 30 dtk | 120 dtk | 180 dtk | — |
   | `MODEL_DOWNLOAD` | 20 dtk | 300 dtk | — | — |

   Profil dipilih oleh **kelas operasi**. Override per provider hanya bila ada
   bukti tertulis (dicatat di C-01 saat implementasi).
3. **Interceptor wajib** (urutan: UA → throttle → logging ter-redaksi):
   - `UserAgentInterceptor`: menambahkan `User-Agent: HariMu/1.0 (Android;
     +https://github.com/Cukurikik/HariMu)` di semua request (bentuk akhir
     diselaraskan dengan UA gateway `HariMu-Android/1.0 (…)` saat implementasi;
     satu bentuk untuk semua jalur).
   - `ThrottleInterceptor`: menegakkan C-07 per host.
   - `RedactedLoggingInterceptor`: mencatat method + host + path + status +
     durasi; aturan redaksi di C-14.
4. **Pre-check konektivitas** (ADR-06-03): sebelum request pertama dalam satu
   operasi, periksa `ConnectivityManager`; offline → `NO_NETWORK` tanpa
   menunggu timeout. Pre-check bukan pengganti penanganan `IOException`.
5. **Batas ukuran respons** (C-13 §3): JSON teks maks 2 MB; biner gateway
   96 MB; unduhan gateway 512 MB.
6. **`Json` bersama:** satu instance `Json { ignoreUnknownKeys = true;
   isLenient = true; explicitNulls = false }` + satu fungsi `decode<T>`.
   Parser per layanan tetap ada; instance `Json` ganda dihapus (R-26).
7. **`run` bersama:** `HarimuHttp.run(service) { … }` membungkus panggilan
   menjadi `Result<T>` dengan pemetaan C-03; `CancellationException` selalu
   diteruskan (bukan ditangkap sebagai kegagalan).
8. **Tanpa dependency baru.** Tanpa Retrofit/Ktor (ADR-06-09).
9. **Pengecualian:** `AiClient` memakai factory dengan profil gateway
   tetapi menyimpan logika auth/token/retry-nya sendiri (§3.4 arsitektur).

## C-02 — Kontrak adapter provider

**Tujuan:** bentuk adapter per layanan yang seragam tanpa interface generik
(ADR-06-01, ADR-06-05).

1. Setiap layanan punya: `interface *Api` (fungsi `suspend`, mengembalikan
   model domain — bukan DTO mentah) + `Http*Api` (implementasi memakai
   `HarimuHttp`) + `object *Json` (parser memakai `Json` bersama).
2. Adapter **tidak** membangun `OkHttpClient` sendiri; ia menerima client
   dari factory (constructor injection manual via `AppContainer`).
3. Adapter mendeklarasikan `ProviderDescriptor` (C-11 §2): id, nama tampil,
   baseUrl, `requiresKey`, `userAgentRequired`, `attribution`, `rateLimit`.
4. Adapter **tidak** menyimpan kredensial. Provider langsung tidak memakai
   kunci; bila suatu hari provider berkunci ditambahkan, kuncinya berasal
   dari pengguna (SecretBox) atau gateway — **tidak pernah** hardcode di APK
   (Aturan 6 direktif; F3-H-02).
5. Adapter **tidak** melakukan retry sendiri — retry adalah tanggung jawab
   lapisan bersama (C-04). Adapter hanya melempar exception terpadu (C-03).
6. Adapter **tidak** melakukan cache sendiri — cache adalah tanggung jawab
   repository + `api_cache` (C-05).

## C-03 — Kontrak error terpadu

**Tujuan:** kegagalan dibedakan, bukan disamaratakan (F3-F-09).

1. **Enum terpadu** (nama akhir diputuskan saat implementasi; makna normatif):

   | Kind | Arti | Retry otomatis? | Fallback? |
   |---|---|---|---|
   | `NO_NETWORK` | Perangkat offline | tidak (tunggu pengguna) | tidak |
   | `TIMEOUT` | Timeout | ya (C-04) | ya |
   | `HTTP` (+ kode) | Provider menjawab error | 5xx ya; 4xx tidak | 5xx ya |
   | `PROVIDER_DOWN` | Host mati (DNS gagal / 5xx berulang / pola DEPLOYMENT_NOT_FOUND) | tidak | **ya** |
   | `RATE_LIMITED` | 429 / kuota habis | ya, hormati `retry-after` | ya (bila fallback tidak ikut dibatasi) |
   | `NOT_FOUND` | 404 / kata/kota tidak ada | tidak | tidak |
   | `INVALID_RESPONSE` | Parse gagal / payload error / 200 berisi error | tidak | ya |
   | `PAYLOAD_TOO_LARGE` | Melewati batas C-01 §5 | tidak | tidak |
   | `UNAUTHORIZED` | 401 | tidak (refresh token sekali — khusus gateway) | tidak |
   | `NOT_CONFIGURED` | Gateway belum diatur / provider belum dikonfigurasi | tidak | ya (ke fallback langsung) |

2. **Pesan pengguna** id + en untuk setiap kind, menyebut nama layanan dan
   (bila ada) kode HTTP. Pesan existing yang sudah teruji (`NusantaraException`,
   `PrayerTimesException`, `AreaLookupException`, `AiException.userMessage`)
   dipertahankan sebagai **isi** pesan; enum terpadu adalah **klasifikasi**,
   bukan pengganti pesan.
3. **Migrasi pesan:** enum lama menjadi alias/konversi ke enum terpadu saat
   migrasi transport tiap klien (§7.2 arsitektur). Tidak ada regresi pesan
   yang sudah teruji.
4. **Validasi isi (bukan hanya status):** parser memeriksa field penanda
   sukses per provider sebelum decode ke DTO (contoh: REST Countries —
   HTTP 200 berisi payload `version_deprecated` harus menjadi
   `INVALID_RESPONSE`, bukan sukses). Fixture respons nyata Fase 2 dipakai
   sebagai fixture uji.
5. **Kode tak dikenal:** `AiException` dengan kode tak dikenal memakai pesan
   generik (bukan crash, bukan pesan kosong) — R-22.

## C-04 — Kontrak retry

**Tujuan:** retry terpadu mengikuti pola `AiClient` (ADR-06-03).

1. Maks **2** percobaan ulang (total 3 percobaan).
2. Backoff `2^attempt` detik (1 dtk → 2 dtk), maks 15 dtk.
3. Hormati `retry-after` (header atau field `retryAfterSec`): tunggu nilai
   itu, dibatasi 1–30 dtk.
4. Retry hanya untuk: `IOException`, HTTP 5xx, HTTP 429 (dengan §3) —
   dan hanya untuk request aman (GET) atau operasi idempotent yang
   dirancang demikian (`POST /v1/install` dengan `installId` sama).
5. Tanpa retry untuk: HTTP 4xx selain 429, `NOT_FOUND`, `UNAUTHORIZED`
   (kecuali refresh token sekali — khusus gateway), `NOT_CONFIGURED`,
   `INVALID_RESPONSE`, `PAYLOAD_TOO_LARGE`, input tidak valid.
6. Pembatalan coroutine membatalkan panggilan (`call.cancel()`); bukan retry.
7. Tanpa loop tak berhingga; tanpa retry auth failure tanpa henti.

## C-05 — Kontrak cache respons API

**Tujuan:** cache klien yang jujur (ADR-06-04, F3-F-02/F-05).

1. **Penyimpanan:** tabel Room `api_cache` (v6, C-15 §2):
   `key` (PK, `"{function}:{params-hash}"`), `functionId`, `providerId`,
   `responseJson`, `fetchedAt`, `expiresAt`, `etag` (nullable).
2. **Kelas TTL** (normatif):

   | Kelas | TTL | Contoh |
   |---|---|---|
   | `STATIC` | 30 hari | Pahlawan, gunung, doa, daftar surah, edisi Qur'an |
   | `DAILY` | 24 jam | Jadwal sholat hari ini, klasemen |
   | `RATES` | 12 jam | Kurs (menyamai KV gateway) |
   | `DICTIONARY` | 7 hari | Kamus (menyamai KV gateway) |
   | `GEOCODE` | 30 hari | Geocode (menyamai KV gateway) |
   | `SHORT` | 15 menit | Cuaca saat ini, gempa terkini |
   | `NONE` | tanpa cache | (default pencarian bebas; cache per query 1 jam hanya bila terbukti bermanfaat, diputuskan per fungsi) |

3. **Semantik baca:**
   - Hit + belum kedaluwarsa → tampilkan langsung + penanda "data per {waktu}".
   - Hit + kedaluwarsa → STATIC/DAILY: tampilkan basi **sambil** refresh di
     background (stale-while-revalidate); SHORT: tampilkan basi hanya bila
     jaringan mati.
   - Miss / jaringan mati tanpa cache → error `NO_NETWORK` seperti sekarang.
4. **Semantik tulis:** hanya respons sukses yang lolos validasi C-13 yang
   ditulis; respons error tidak pernah menimpa cache baik.
5. **Offline:** cache (apa pun kedaluwarsanya) ditampilkan dengan penanda
   "luring — data per {tanggal}" (F3-F-05). Data cache tidak pernah
   disajikan sebagai data baru.
6. **Invalidasi:** tombol "muat ulang" memaksa refresh + menimpa cache;
   "hapus cache API" di Pengaturan menghapus semua entri.
7. **Batas:** satu entri maks 1 MB; total maks 50 MB; bila penuh, hapus yang
   paling lama tidak dipakai (LRU via `fetchedAt`).
8. **Yang tidak di-cache:** input pengguna yang sensitif, hasil pencarian
   berdata pribadi, dan respons utilitas gateway (mengandalkan KV server —
   tanpa cache ganda).
9. **Penanda basi di UI:** pola `isStale` diperluas ke 9 ViewModel yang belum
   memilikinya (Doas, Football, Pesantren, Quran, Reference, Regions, School,
   Sundanese, Tts) — R-11.

## C-06 — Kontrak fallback per fungsi

**Tujuan:** rantai kanonik Fase 2 sebagai kontrak kode (ADR-06-05).

1. **Rantai normatif** (urutan adalah kontrak; perubahan butuh ADR baru +
   persetujuan Agent 0):

   | Fungsi | Kanonik | Fallback 1 | Fallback 2 | Fallback 3 |
   |---|---|---|---|---|
   | Kurs (CORE-13) | Frankfurter via gateway | Frankfurter langsung `api.frankfurter.dev/v1/latest` | Currency-api `cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/{code}.json` | EuroRates (EUR saja; opsional, boleh skip) |
   | Kamus (CORE-14) | Free Dictionary via gateway | Free Dictionary langsung `api.dictionaryapi.dev/api/v2/entries/{lang}/{word}` | Wiktionary `en.wiktionary.org/api/rest_v1/page/definition/{word}` (REST, bukan `w/api.php` — dikoreksi 7C) | — |
   | Qur'an (NUS-10) | `quran-api-id.vercel.app` | Quran-api / fawazahmed0 `cdn.jsdelivr.net/gh/fawazahmed0/quran-api@1/editions.json` (pin `@1`) | Quran Cloud `api.alquran.cloud/v1/surah/{n}` | firebaseio `al-quran-8d642.firebaseio.com/data.json` (darurat, daftar saja) |
   | Geocode (CORE-12) | Open-Meteo geocode via gateway | Nominatim `nominatim.openstreetmap.org/search` | BigDataCloud — **TIDAK DIIMPLEMENTASI (7C)**: endpoint reverse-geocode 402 + IP diblokir + docs 404 (verifikasi 2026-12-01). Rantai berhenti di Nominatim. | — |
   | Sekolah (NUS-07) | `api-sekolah-indonesia.vercel.app` | devapi.id `sekolah.devapi.id/sekolah` | — | — |
   | Kode pos (CORE-16) | `alamat.thecloudalert.com/api/cari/index/?keyword=…` | vanmason `nbc.vanmason.web.id/service/kodepos/{kode}` | — | — |
   | Lirik (A-02, baru) | azharimm `song-lyrics-api-azharimm.vercel.app` | Lyrics.ovh `api.lyrics.ovh/v1/{artist}/{title}` | — | — |
   | Sholat (CORE-15) | MyQuran `api.myquran.com/v2/sholat/…` | lakuapik/jadwalsholatorg via **raw.githubusercontent.com** (bukan statically — 301 ke `http://` cleartext, diblokir config keamanan; dikoreksi 7C) — **cadangan luring saja** | — | — |
   | Terjemah (CORE-11) | LibreTranslate via gateway | LibreTranslate langsung — **DIBLOKIR (Fase 13)**: instance publik kini wajib API key (`libretranslate.de` 301 → `de.libretranslate.com`; POST tanpa key → 400 "Visit portal.libretranslate.com to get an API key"); gateway `/v1/translate` sendiri 501 di produksi (TRANSLATE_API_KEY belum di-set — lihat status E-15 di bawah) | — | — |
   | Cuaca (CORE-12) | Open-Meteo via gateway | Open-Meteo langsung `api.open-meteo.com/v1/forecast` — **HANYA non-komersial** | — | — |

2. **Eksekusi:** berurutan, berhenti di sukses pertama. Kind yang dapat
   di-fallback: `PROVIDER_DOWN`, `HTTP` 5xx, `TIMEOUT`, `INVALID_RESPONSE`,
   `RATE_LIMITED`. Kind yang tidak dapat di-fallback: `NOT_FOUND`,
   `NOT_CONFIGURED`, `UNAUTHORIZED`, `PAYLOAD_TOO_LARGE`, input tidak valid.
3. **Penanda sumber wajib** di setiap hasil: "via gateway" /
   "langsung: {provider}". Tanpa penanda, fallback tidak boleh dirilis.
4. **Tahap sementara:** sebelum rantai otomatis ada, fallback boleh berupa
   tombol "coba sumber lain" (F3-G-04).
5. **Status prasyarat tiap rantai** (tidak boleh diaktifkan sebelum
   prasyaratnya lolos):

   | Rantai | Status |
   |---|---|
   | Kurs, Kamus, Qur'an, Sekolah, Kode pos, Geocode (Nominatim) | **Aktif** — semua provider VERIFIED / VERIFIED_WITH_LIMITATIONS; E-02/E-04/E-06/E-07 diimplementasi 7C |
   | Lirik | **DIIZINKAN (K4 = D, 2026-12-01)** — A-02/E-12 boleh diimplementasikan; penjadwalan diserahkan ke keputusan gelombang Agent 0 / fase berikutnya; syarat minimum H-08 berlaku (atribusi, tanpa simpan ke berkas, tanpa redistribusi) |
   | Geocode BigDataCloud (E-09) | **Ditolak 7C** — endpoint 402 + IP diblokir + docs 404; rantai CORE-12 berhenti di Nominatim |
   | Terjemah langsung (E-15) | **DIBLOKIR (Fase 13, uji POST K3 2026-12-02)** — LibreTranslate publik kini wajib API key (301 `libretranslate.de` → `de.libretranslate.com`; POST tanpa key → 400). JANGAN aktifkan fallback langsung apa pun sebelum ada provider tanpa-key yang terverifikasi (MyMemory tidak terjangkau dari VM ini — belum terverifikasi, jangan jadikan pengganti buta). Jalur yang bisa diaktifkan: (A) owner menyetel `TRANSLATE_API_KEY` (wrangler secret put) + memindah `TRANSLATE_BASE_URL` ke `de.libretranslate.com` — tindakan server-side, bukan kode APK; (B) fase berikutnya memverifikasi pengganti tanpa-key. Gateway `/v1/translate` di produksi juga 501 (provider tidak dikonfigurasi) + kuota terpotong pada 501 — diperbaiki Fase 13 (C-16) di sisi kode, tetapi translate tetap mati sampai (A) dilakukan. |
   | Cuaca langsung (E-16) | **DITAHAN permanen** — K1 diputuskan YA komersial 2026-12-01; lisensi gratis Open-Meteo non-komersial (CC BY 4.0). Guard: `scripts/check-secrets.sh` (Fase 11, S-7) gagal bila host `api.open-meteo.com` muncul di `app/src/main`. Cuaca tetap via gateway |
   | Sholat C04 (E-13) | **Cadangan luring saja** — file bulanan tidak terjamin (Des 2026 404); tampilkan jadwal bulan lalu hanya dengan penanda; URL raw GitHub (bukan statically) |
   | EuroRates (E-14) | **Opsional** — boleh skip bila 2 fallback kurs dinilai cukup (Fase 4) |
   | firebaseio (E-07) | **Darurat saja** — data tertua; hanya bila 3 di atas gagal |

6. **Bukti status** (Fase 2, 2026-12-01): Frankfurter VERIFIED (200,
   EUR→USD 1,0894); Free Dictionary VERIFIED (200, 2.007 B, sinonim +
   phonetics); Quran-api VERIFIED (200, 239.987 B, 440+ terjemahan);
   Quran Cloud VERIFIED (200, Al-Fatihah); firebaseio VERIFIED (200,
   85.519 B, 114 surah); devapi.id VERIFIED (200, 12.423 B); vanmason
   VERIFIED (200, 655 B); Lyrics.ovh VERIFIED (200, "Yellow"); Jolpica
   VERIFIED (pengganti Ergast); MyQuran VERIFIED (200);
   Currency-api VERIFIED_WITH_LIMITATIONS (flakiness CDN — wajib retry +
   timeout); Wiktionary VWL (UA wajib); Nominatim VWL (1 req/detik, UA
   wajib, larang autocomplete); BigDataCloud VWL (batas/lisensi UNVERIFIED);
   statically/lakuapik VWL (file Des 2026 404); LibreTranslate VWL (hanya
   GET `/languages` diuji); Open-Meteo VWL (non-komersial saja, CC BY 4.0,
   <10.000/hari).

   **Tambahan 7C (2026-12-01, verifikasi langsung):** Currency-api 200
   (`date: 2026-11-30`, berkas per mata uang dasar); Wiktionary REST
   `api/rest_v1/page/definition/hello` 200 (definisi ber-markup HTML —
   dilucuti adapter); Quran Cloud multi-edisi
   `/v1/surah/1/editions/quran-uthmani,id.indonesian,en.sahih` 200 —
   **jebakan**: meminta `en.abdelhaleem` (tidak ada di katalog) DIAM-DIAM
   diganti `quran-uthmani-quran-academy` (teks Arab); adapter memeriksa
   `identifier` setiap edisi; edisi Inggris yang dipakai `en.sahih`;
   firebaseio 200 (85.519 B, 114 surah, hanya tingkat surah — `nomor`
   string, `type` "mekah"/"madinah"); devapi.id 200 (12.423 B, param
   `page` diabaikan); vanmason 200 (655 B, 14 entri kode pos 42173);
   Nominatim 200 (Jakarta, lat/lon); BigDataCloud **402 + IP diblokir**
   (`reverse-geocode-client` menolak server-side) + docs 404 → E-09
   ditolak; C04 raw GitHub 200 (Semarang Nov 2026, 5.220 B), `2026/12.json`
   404, `2026/01.json` 200 vs `1.json` 404, slug `jakarta` polos 404;
   indeks edisi Quran-api ada di **root repo** (`.../quran-api@1/editions.json`,
   200, 239.987 B, 492 edisi — kunci garis bawah, `language` nama penuh);
   OpenLigaDB `api.openligadb.de/getmatchdata/bl1/2024/1` 200 (Bundesliga,
   17.837 B); Jolpica `api.jolpi.ca/ergast/f1/2024.json` 200 (24 balapan);
   Ergast asli MATI (404, tutup akhir 2024); Radio Browser `www`
   mengembalikan SPA HTML (bukan JSON) — wajib mirror host
   `de1/nl1.api.radio-browser.info` (200, JSON).

## C-07 — Kontrak rate-limit / throttle client-side

**Tujuan:** batas provider yang dipetakan Fase 2 ditegakkan di klien (F3-F-06).

| Host | Batas | Penegakan |
|---|---|---|
| `nominatim.openstreetmap.org` | 1 req/detik | Throttle serial per host |
| `musicbrainz.org` | 1 req/detik | Throttle serial per host |
| `opentdb.com` | 1 req/5 detik | Throttle serial per host |
| `api.openfoodfacts.org` | 15 req/menit (produk) / 10 req/menit (pencarian) | Throttle + jendela hitung |
| `api.opentopodata.org` | 1 req/detik, 1.000/hari | Throttle + penghitung harian (DataStore) |
| `opensky-network.org` | 400 kredit/hari (anonim) | Penghitung harian; berhenti sebelum habis + pesan jelas |
| `api.languagetool.org` | 20 req/menit | Throttle |
| Gateway (`harimu-ai-gateway…`) | 30/menit/instalasi, kuota 20/hari (server) | Hormati 429 + `retry-after` server; klien tidak menambah throttle sendiri |
| Host lain | (tidak ada batas yang diketahui) | Tanpa throttle; hormati 429 bila datang |

Aturan: throttle **menunda, bukan menggagalkan**; antrean throttle > 30 dtk
→ batalkan dengan pesan "terlalu banyak permintaan, coba lagi". Throttle
per host (bukan global).

## C-08 — Kontrak pagination

**Tujuan:** daftar panjang menjadi cepat + hemat data (F3-F-08, F3-C-03).

1. Maks **50 item per halaman** untuk setiap hasil daftar API (klien).
2. Provider yang mendukung paging server-side dipakai apa adanya (NUS-03
   Paging library; NUS-07 manual 5/halaman + dedup NPSN — pola acuan).
3. Provider tanpa paging server-side di-page client-side atas halaman yang
   sudah dimuat.
4. Debounce pencarian **300–500 ms** untuk semua tool pencarian API —
   **kecuali** Nominatim (larang autocomplete: ketik lalu cari, bukan
   per karakter).
5. Tidak ada komponen paging baru bila pola existing cukup; bila dibutuhkan,
   satu komponen bersama di `core/network/`.

## C-09 — Kontrak respons kamus gateway v2

**Tujuan:** memperbaiki A5-B05 (ADR-06-07). Perubahan breaking yang disengaja;
wajib rilis bersamaan gateway + APK (gate G-4).

1. **Skema gateway** (`DictionaryResultV2`):

   ```typescript
   interface DictionaryDefinition { definition: string; example?: string; }
   interface DictionaryMeaningV2 {
     partOfSpeech: string;
     definitions: DictionaryDefinition[];   // maks 3 per makna
     synonyms: string[];                    // maks 10 per makna
     antonyms: string[];                    // maks 10 per makna
   }
   interface DictionaryResultV2 {
     word: string;
     phonetic?: string;
     audioUrl?: string;                     // phonetics[].audio pertama non-kosong
     meanings: DictionaryMeaningV2[];       // maks 4 makna (dipertahankan)
     source: string;                        // "Free Dictionary API (data Wiktionary, CC BY-SA)"
     totalDefinitions: number;              // jumlah definisi sebelum pemotongan
     truncated: boolean;                    // true bila definisi dipotong
     mock?: boolean;
   }
   ```

2. **Aturan pemotongan:** maks 3 definisi per makna, maks 4 makna,
   maks 10 sinonim/antonym per makna — tetapi `totalDefinitions` +
   `truncated` memberi tahu klien bahwa ada yang dipotong.
3. **Klien** (`AiDictionaryResult` + `AiDictionaryMeaning`) diperluas sejalan;
   UI CORE-14 menampilkan sinonim + contoh + tombol audio (Media3 memutar
   `audioUrl`) + penanda "menampilkan 3 dari N definisi" bila `truncated`.
4. **Deskripsi tool** diperbaiki menjadi "Free Dictionary API (data
   Wiktionary, CC BY-SA)" (A5-B25/R-03).
5. **Fallback langsung** (E-03/E-04) memakai skema yang sama di klien —
   mapping Free Dictionary langsung → `AiDictionaryResult` v2; mapping
   Wiktionary → v2 dengan `synonyms`/`antonyms` kosong bila tidak tersedia
   (dicatat, bukan diarang).
6. **Cache KV** kamus tetap 7 hari (`dictionary.ts`); kunci cache wajib
   menyertakan penanda versi skema (`dict:v2:{lang}:{word}`) agar entri v1
   tidak terbaca sebagai v2.

## C-10 — Kontrak respons gateway umum

**Tujuan:** envelope + perilaku yang sudah ada di gateway dijadikan kontrak
tertulis (tidak berubah di fase ini, kecuali C-09).

1. **Error envelope:** `{code, message, retryable, retryAfterSec?}`.
   Kode yang dipetakan klien: `ai_not_configured`, `quota_exceeded`,
   `rate_limited`, `provider_not_configured`, `unauthorized`, `network_error`,
   `bad_response`, `payload_too_large`, `incomplete_download`.
2. **Flag mock:** semua hasil membawa `mock` (`x-mock: 1` / JSON `"mock": true`);
   UI menampilkan "MOCK" (dipertahankan).
3. **Kuota:** header `x-quota-remaining` (bila ada) dibaca klien;
   `GET /v1/quota` memberi `used/limit/resetsInSec`.
4. **Video job:** `POST /v1/video-generate` → `{jobId, mock, pollAfterSec}`;
   `GET /v1/jobs/:id` → `{status, progress, downloadUrl?, mime?, error?, mock}`;
   unduhan bertanda tangan HMAC 10 menit (tanpa header auth).
5. **Limit server** (normatif, dari `wrangler.toml`): rate 30/menit/instalasi,
   kuota harian 20 (bobot TTS 1, analisa 1, gambar 2, STT 2, video 5),
   `MAX_UPLOAD_BYTES` 10 MiB, `TOKEN_TTL_SEC` 2592000, install 10/menit +
   40/hari/IP, job video TTL 24 jam.
6. **Secret server-side:** `INSTALL_TOKEN_SECRET`, `DOWNLOAD_SIGNING_SECRET`
   (wajib), `INSTALL_REGISTRATION_KEY`, `REPLICATE_API_TOKEN` +
   `REPLICATE_VIDEO_VERSION` (opsional) — hanya via `wrangler secret put`;
   tidak pernah di repo (Aturan 6).

## C-11 — Kontrak provider registry ringan + health tracking pasif

**Tujuan:** metadata + pencatatan kesehatan tanpa mesin seleksi otomatis
(ADR-06-05, ADR-06-13).

1. **Deskriptor** (data saja, bukan eksekusi):

   ```kotlin
   data class ProviderDescriptor(
       val id: String, val displayName: String, val baseUrl: String,
       val requiresKey: Boolean, val userAgentRequired: Boolean,
       val attribution: String?, val rateLimit: RateLimitPolicy?,
   )
   ```

2. **Rantai fallback** adalah data per fungsi (C-06), bukan registry global.
3. **Tabel `provider_health`** (Room v6): `providerId` (PK), `functionId`,
   `lastSuccessAt`, `lastFailureAt`, `lastFailureKind`,
   `consecutiveFailures`, `totalSuccess`, `totalFailure`, `updatedAt`.
4. **Pencatatan:** repository menulis hasil tiap percobaan (sukses/gagal,
   kapan, kind). Satu tulis Room per percobaan; tanpa background work baru.
5. **Larangan:** tanpa probe berkala otomatis; tanpa penonaktifan provider
   otomatis; tanpa seleksi berbasis skor. `consecutiveFailures` hanya untuk
   peringatan di Diagnostik API.
6. **Diagnostik API** menampilkan: status tiap provider (terakhir
   berhasil/gagal + kapan), rantai fallback aktif, ukuran cache, kuota
   gateway tersisa.

## C-12 — Kontrak konfigurasi provider

**Tujuan:** kunci DataStore baru untuk API (ADR-06-10; F3-F-10).

| Kunci DataStore | Default | Fungsi |
|---|---|---|
| `api_provider_override_{function}` | (kosong = kanonik) | Paksa provider tertentu untuk satu fungsi (diagnostik/darurat) |
| `api_cache_enabled` | true | Matikan cache klien (diagnostik) |
| `api_diagnostics_enabled` | false | Tampilkan layar Diagnostik API |
| `api_last_city` | (kosong) | Kota terakhir CORE-15 (R-17) |
| `api_favorite_cities` | (kosong) | Kota favorit CORE-12 (B-08) |

Aturan:

1. Kunci baru dicatat di `SettingsRepository.kt` + baseline §7 (matriks
   ownership: file ini milik Agent 6 untuk desain).
2. Pemilih provider bersifat opt-in dan **per fungsi** — tanpa mode global.
3. Override tidak mengubah urutan kanonik untuk pengguna lain.
4. Kunci kredensial **tidak** ditambahkan di sini: token instal tetap di
   kunci existing (`ai_install_token`) sampai Fase 11 memutuskan migrasi
   (ADR-06-08); kunci API provider **tidak pernah** disimpan di APK.

## C-13 — Kontrak validasi respons

**Tujuan:** validasi isi, bukan hanya status (F3-F-09).

1. Periksa **status HTTP + isi**: field penanda sukses per provider
   (`status`, `code`, dsb.) sebelum decode ke DTO.
2. HTTP 200 berisi payload error → `INVALID_RESPONSE` (contoh: REST
   Countries `version_deprecated`).
3. Respons kosong yang tak terduga → `INVALID_RESPONSE` (bukan "tidak
   ditemukan" — kecuali layanan yang memang mendefinisikan kosong =
   tidak ditemukan, mis. NUS-08/09/16).
4. Decode memakai `Json` bersama (C-01 §6); `ignoreUnknownKeys = true`
   agar field baru provider tidak memecahkan klien.
5. Batas ukuran (C-01 §5): JSON teks 2 MB; biner gateway 96 MB; unduhan
   512 MB. Pelanggaran → `PAYLOAD_TOO_LARGE`.
6. Fixture uji memakai **respons nyata Fase 2** (bukan respons karangan).

## C-14 — Kontrak logging + diagnostik

**Tujuan:** log yang berguna tanpa membocorkan kredensial (F3-F-10).

1. **Yang dicatat:** method + host + path + status + durasi + kind error
   (bila gagal) + `providerId` + `functionId`.
2. **Yang TIDAK PERNAH dicatat:** header `Authorization`, token instal,
   kunci API, isi body yang mengandung input pengguna, URL berparameter
   sensitif, isi `queue.json` / `credentials.bin`, dan isi penuh respons
   (hanya ukuran + status).
3. **Lingkungan:** log jaringan hanya di build debug (atau di balik kunci
   diagnostik C-12); tanpa pengiriman log ke pihak ketiga.
4. **Diagnostik API** (layar Pengaturan): data dari C-11 §6; read-only;
   tanpa aksi destruktif kecuali "hapus cache API" (dengan konfirmasi).
5. **Redaksi di crash report / logcat:** bila exception membawa URL/token
   di pesannya, pesan itu **tidak** ditulis ke log (bungkus ulang tanpa
   data sensitif).

## C-15 — Kontrak UploadQueue / migrasi WorkManager

**Tujuan:** keadaan akhir antrean unggah (ADR-06-06).

1. **Penahan sementara (Gelombang 1, R-01/R-02):**
   - Reset `RUNNING`→`QUEUED` saat startup (di init/`snapshot()` pertama
     `UploadQueue`).
   - UI menampilkan retry + hapus untuk tugas basi + menampilkan semua tugas
     (ganti `take(5)`).
   - Kriteria: bug A5-B01 tidak dapat direproduksi (RV-07).
2. **Keadaan akhir (F-12, R-24):** migrasi ke WorkManager.
   - Status antrean `queue.json` bermigrasi ke WorkManager/Room; tugas
     `QUEUED` yang belum selesai ikut bermigrasi atau diproses habis dulu
     (diputuskan saat implementasi F-12, dicatat di sini sebagai adendum).
   - `Constraints` jaringan + backoff sistem; penjadwalan ulang otomatis
     saat jaringan kembali / proses hidup lagi.
   - `UploadRetryPolicy` (2s/8s/30s, maks 3×) dipertahankan sebagai
     kebijakan di dalam Worker — bukan diganti backoff WorkManager
     secara diam-diam.
   - Tes "proses mati saat RUNNING" wajib lolos (Fase 13).
3. **Yang tidak berubah:** satu berkas pada satu waktu (tanpa unggah
   paralel) sampai ada bukti kebutuhan; tanpa multipart >5 GB; tanpa
   resumable Drive (R-25 adalah Gelombang 4, terpisah).

### Adendum C-15-A (Fase 7 Batch 7C, Agent 7C, 2026-12-01) — jawaban G-2:
tugas `QUEUED` lama **dimigrasi, bukan diproses habis dulu (drain-first)**.

**Keputusan: MIGRASI.** Alasan:
- Drain-first menyandera antrean lama pada loop in-process yang justru
  sedang diperbaiki F-12 (loop hanya jalan selagi aplikasi terbuka dan
  pengguna menekan "Proses antrean"; proses mati di tengah jalan
  membatalkan semuanya). Drain tidak punya batas akhir yang wajar:
  satu tugas `QUEUED` yang providernya sedang gagal akan menahan
  migrasi tanpa batas, atau memaksa aturan timeout yang pada akhirnya
  tetap merupakan keputusan migrasi.
- Migrasi bersifat idempotent: satu permintaan kerja unik per tugas
  (`UploadWork-<taskId>`, `ExistingWorkPolicy.KEEP`) — penjadwalan
  dua kali adalah no-op; tidak ada duplikasi antrean.

**Yang dimigrasi (saat startup, setelah F-12):**
1. `recoverStaleRunning()` jalan dulu (stopgap F-9): `RUNNING`→`QUEUED`.
   Tanpa ini, tugas yang mati di tengah unggah tidak pernah dijadwalkan.
2. Setiap tugas `QUEUED` dijadwalkan sebagai satu `OneTimeWorkRequest`
   unik dengan `Constraints(NetworkType.CONNECTED)` + tag `upload`.
   Berkasnya **tidak** disalin ulang — salinan sudah ada di
   `filesDir/cloud_queue/` sejak `enqueue()`; yang dimigrasi hanya
   penjadwalannya.
3. Penghitung percobaan (`attempts`) ikut terbawa dari `queue.json`;
   Worker melanjutkan dari angka itu, tetap dibatasi maks 3×.
4. `DONE`/`FAILED` **tidak** dijadwalkan — tetap sebagai riwayat di
   `queue.json`. `FAILED` tetap bisa di-retry manual dari UI.

**Yang TIDAK berubah pada F-12:**
- `queue.json` tetap sumber kebenaran untuk daftar UI + riwayat;
  WorkManager adalah penjadwal, bukan penyimpanan. Tidak ada tabel
  Room baru untuk unggahan pada F-12 (menjaga migrasi tetap kecil).
- `enqueue()` langsung menjadwalkan kerja WorkManager untuk tugas baru,
  selain menulis `queue.json`.
- Tombol UI "Proses antrean" berubah arti: dari menjalankan loop
  in-process menjadi menjadwalkan ulang tugas `QUEUED` yang tertunda
  (fallback bila penjadwalan otomatis gagal).

**Batasan jujur (bukan janji palsu):** penjadwalan ulang setelah proses
mati dapat menduplikasi unggahan pada provider yang unggahannya tidak
idempotent (Drive: multipart create selalu membuat berkas baru;
Dropbox: mode "add" + autorename; Custom REST: tergantung server).
S3 PUT dengan key yang sama menimpa (idempotent). Jendela duplikasi
(server sudah menerima byte tetapi proses mati sebelum penulisan DONE)
kecil dan **sudah ada** pada loop in-process lama — F-12 tidak
memperlebarnya. Deduplikasi berbasis hash konten adalah pekerjaan fase
berikutnya, bukan F-12.

**Siklus hidup stopgap F-9:** `recoverStaleRunning()` **tetap ada**
selama 7C — ia menjadi langkah pertama migrasi di atas. Penghapusannya
bukan bagian 7C; diputuskan setelah tes "proses mati saat RUNNING"
lolos (Fase 13).

**Tes yang wajib ada (F-12):** (1) tugas `QUEUED` dijadwalkan tepat
sekali; (2) `RUNNING` direset lalu dijadwalkan; (3) `DONE`/`FAILED`
tidak dijadwalkan; (4) penjadwalan dua kali → satu permintaan kerja
(idempotent); (5) Worker menyelesaikan unggahan dan menulis `DONE`
ke `queue.json` (TestDriver WorkManager).

### Adendum C-15-B (Fase 13, Agent 13, 2026-12-02) — klaim eksak + keputusan pensiun stopgap:

Tes "proses mati saat RUNNING" (C-15 §2) **lolos** (`UploadQueueProcessDeathTest`:
kematian disimulasikan eksak lewat pembatalan coroutine `processOne` di
tengah unggah — jalur F2 meninggalkan RUNNING di `queue.json`; instance
baru memulihkan lalu menyelesaikan sampai DONE; `UploadWorker` memproses
tugas RUNNING yatim, bukan `Result.retry()`).

**Keputusan pensiun: `recoverStaleRunning()` DIPERTAHANKAN, tidak dipensiunkan.**
Alasan (brief mengizinkan "bila lolos, pensiunkan" — bersyarat, dan bukti
mendukung mempertahankannya):
1. Ia satu-satunya mekanisme yang mengoreksi status TAMPILAN segera saat
   aplikasi dibuka — tanpa itu, tugas RUNNING yatim tampil "sedang berjalan"
   sampai WorkManager kebetulan menjadwalkannya ulang (bisa berjam-jam bila
   constraint jaringan belum terpenuhi).
2. Biayanya satu baca JSON murah saat startup.
3. Mekanismenya kini eksak (lihat di bawah), bukan lagi reset membabi buta.

**Mekanisme klaim eksak (menggantikan reset membabi buta):**
- `UploadQueue` menyimpan himpunan unggahan aktif per instance
  (`activeUploads`): `processOne` mendaftarkan tugas SEBELUM menulis
  status RUNNING, dan menghapusnya di `finally` (termasuk saat dibatalkan
  — jalur F2). Proses baru mulai dengan himpunan kosong, jadi RUNNING
  yang tidak ada di himpunan pasti ditinggalkan proses yang sudah mati.
- `claimStale(taskId)`: true bila status RUNNING DAN tidak aktif di
  instance ini — tugas direset ke QUEUED. False bila tidak ditemukan,
  bukan RUNNING, atau masih aktif (unggahan hidup tidak boleh diklaim).
- `recoverStaleRunning()` kini hanya mereset tugas yang berhasil diklaim
  (bukan semua RUNNING) — menutup balapan dengan worker yang baru mulai
  (dulu: `HariMuApp.onCreate` memanggilnya async dan bisa mereset unggahan
  yang baru saja dimulai worker sebelum recover berjalan).
- `UploadWorker.doWork()`: RUNNING → coba klaim; berhasil → `processOne`;
  gagal (masih hidup) → `Result.retry()`.
- `processPending()` (jalur manual): mengklaim dulu tugas RUNNING yatim,
  lalu memproses QUEUED.

---

## C-16 — Kontrak idempotensi POST + urutan kuota (Fase 13)

**Tujuan:** retry POST yang aman + kuota yang tidak terpotong untuk pekerjaan yang tidak pernah dilakukan.

1. **Kunci idempotensi (klien):** setiap panggilan POST `AiClient.authed()`
   menghasilkan SATU UUID per intent dan mengirimnya sebagai header
   `Idempotency-Key` di semua percobaan — termasuk retry IOException DAN
   rebuild sesudah refresh 401 (kunci dibuat DI LUAR `build()`, jadi kedua
   percobaan memakai kunci yang sama; 401 berarti percobaan pertama tidak
   pernah sampai ke handler, jadi tidak ada risiko replay). GET tidak
   membawa kunci. Kunci mengikat SATU intent: memakai kunci yang sama
   untuk body berbeda adalah bug klien (gateway menolak 422).
2. **Replay (gateway):** untuk POST dengan `Idempotency-Key`, gateway
   memeriksa KV `idem:<installId>:<key>` SEBELUM `route()` — jadi sebelum
   `enforceQuota` handler mana pun. Hit + sidik jari sama → replay respons
   tersimpan dengan header `x-idempotency-replayed: 1`, tanpa memotong
   kuota. Hit + sidik jari berbeda → 422 `idempotency_key_reused`
   (retryable=false). Miss → jalankan normal, lalu simpan respons 2xx.
   Sidik jari = SHA-256 body mentah; multipart dikecualikan (boundary
   acak per kirim — kecocokan hanya berdasarkan kunci, didokumentasikan).
3. **Yang disimpan:** hanya respons 2xx. Error (400/422/500) TIDAK pernah
   disimpan — retry setelah error mengulang pekerjaan, bukan mengulang
   error. Respons biner disimpan sebagai base64 dengan batas 8 MB; di atas
   itu replay tidak dijamin. TTL entri 24 jam. Klien lama tanpa header
   berjalan normal (kompatibel mundur).
4. **Urutan kuota vs provider:** di SEMUA handler yang memotong kuota,
   resolusi provider + pemeriksaan 501 WAJIB mendahului `enforceQuota`
   (9 handler: tts, imageGenerate, imageEdit, imageAnalyze, speechToText,
   chat, translate, video-generate, weather). Kuota TIDAK BOLEH terpotong
   untuk 501 `provider_not_configured` — terbukti live: translate 501
   memotong kuota 0→1, video-generate 501 memotong 5 (seluruh kuota harian
   test). Rate limit tetap berlaku sebelum lookup idempotensi (membatasi
   laju request, bukan kuota). Pengecualian yang diterima: GET
   geocode/rates/dictionary — tidak ada pemeriksaan 501 di sana; panggilan
   providernya ADALAH pekerjaan yang dicoba, jadi error sesudahnya tetap
   memotong kuota.
5. **Batas jujur:** KV tidak atomik — dua retry yang benar-benar bersamaan
   (race dalam milidetik yang sama) masih bisa lolos berdua sebelum salah
   satu menyimpan; jendela ini jauh lebih kecil daripada retry berurutan
   (kasus nyata: timeout lalu retry) yang sudah ditutup. Deduplikasi
   atomik butuh Durable Object — di luar lingkup fase ini.

---

## 16. Perubahan kontrak

| Versi | Tanggal | Perubahan |
|---|---|---|
| 1.0 | 2026-12-01 | Versi awal (Fase 6, Agent 6). |
| 1.1 | 2026-12-01 | Adendum C-15-A (Agent 7C, syarat G-2): tugas `QUEUED` lama dimigrasi ke WorkManager, bukan drain-first; `recoverStaleRunning()` tetap sebagai langkah pertama migrasi. |
| 1.2 | 2026-12-01 | Koreksi 7C (verifikasi langsung): Wiktionary memakai REST `api/rest_v1/page/definition` (bukan `w/api.php`); Sholat C04 memakai raw GitHub (bukan statically — 301 ke `http://`); BigDataCloud E-09 ditolak (402 + IP diblokir + docs 404); firebaseio daftar saja; bukti status §6 dilengkapi hasil verifikasi 7C (Currency-api, Wiktionary, Quran Cloud multi-edisi + jebakan substitusi edisi, devapi/vanmason/Nominatim, C04, indeks edisi root repo, OpenLigaDB, Jolpica, Radio Browser mirror). |
| 1.3 | 2026-12-02 | Fase 13: E-15 DIBLOKIR (LibreTranslate publik kini wajib API key; gateway translate produksi 501 — butuh TRANSLATE_API_KEY + TRANSLATE_BASE_URL baru); Adendum C-15-B (klaim eksak `claimStale` + `recoverStaleRunning()` DIPERTAHANKAN); kontrak baru C-16 (idempotensi POST + kuota tidak terpotong untuk 501). |

Perubahan kontrak setelah 1.0 dicatat di sini dengan tanggal + alasan +
ADR yang menyetujuinya. Implementasi yang menyimpang dari kontrak tanpa
pencatatan di sini adalah pelanggaran yang harus ditangkap Fase 15/16.

---

*Dokumen ini adalah hasil Fase 6 (Agent 6). Kontrak mengikat implementasi
Fase 7–10; perubahan lewat ADR baru + persetujuan Agent 0.*
