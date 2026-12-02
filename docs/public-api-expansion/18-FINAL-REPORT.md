# FASE 18 — LAPORAN AKHIR PROYEK

# HariMu Public API Expansion

- **Proyek:** HariMu (`com.harimu.app` v1.0.0) — repo `Cukurikik/HariMu`
- **Direktif:** `~/workspace/user/files/Big_Task.md` (diterima 2026-12-01 01:36 WIB)
- **Periode:** 2026-12-01 – 2026-12-02 (WIB)
- **Agen:** Agent 18 (laporan akhir; menyusun dari dokumen fase 0–17 + kode, bukan dari ingatan)
- **Remote HEAD saat laporan ditulis:** `ca07449` (`ca07449f57c33d533a29360b49532d0e8f70c368`)
- **Registry:** 191 tool (0 ID duplikat) · **Test unit:** 606 `@Test` terhitung di disk (579 + 27 baru Fase 17) · **Instrumented:** 22 · **`@Ignore`: 0**
- **Aturan penulisan laporan ini:** angka hanya yang terverifikasi dari dokumen fase / kode / log CI; yang belum terbukti ditulis sebagai belum terbukti. Tidak ada klaim "selesai" untuk pekerjaan yang masih terbuka.

---

## 1. Executive Summary

**Yang diselidiki:** seluruh katalog Public API repo (5.744 baris mentah → 3.647 unik / 2.178 nama distinct), 122 kandidat terverifikasi lewat request nyata, 89 proposal fitur, audit 29 bug existing, dan arsitektur integrasi yang dirancang ulang (14 ADR, 16 kontrak).

**Yang diimplementasikan:** fondasi arsitektur penuh (lapisan HTTP bersama, cache Room v6, rantai fallback per fungsi, migrasi UploadQueue ke WorkManager, idempotensi gateway C-16), **9 tool baru** (registry 182 → 191), riwayat kurs + grafik, aksi "Coba provider lain" saat gagal, kartu onboarding gateway, gate consent di `openTool`, dan hardening keamanan (token instal tersegel, validasi OAuth `state`, skrip check-secrets).

**Yang diperbaiki:** 20 dari 29 bug register Fase 5 sudah diperbaiki di Fase 7/8, 4 lagi di Fase 9, 3 bug baru ditemukan dan diperbaiki di Fase 9, 7 temuan keandalan jaringan (F1–F7) di Fase 10, 5 temuan UX (U-01–U-05) di Fase 12, keandalan `AiClient`/UploadQueue di Fase 13, dan 11 temuan review independen + 20 error kompilasi + 2 error kompilasi test + 7 kegagalan test di Fase 17 (tiga putaran perbaikan).

**Yang ditolak dengan bukti:** E-09 BigDataCloud (402 + IP diblokir + docs 404), E-15 translate langsung (LibreTranslate publik kini wajib API key), E-16 cuaca langsung (lisensi gratis non-komersial, K1 = komersial), SQLCipher (+11,2 MB untuk perlindungan parsial), certificate pinning gateway (rotasi Cloudflare), F8 Fase 10 (premis audit salah — `ensureActive()` sudah ada).

**Vonis akhir: PROYEK INI TIDAK DINYATAKAN SELESAI PENUH.** Substansi implementasi dan validasi sudah hijau (lihat §8 dan §12), tetapi satu pekerjaan kritis masih terbuka dan memblokir rilis gateway: **H-01 — deploy gateway patah** (Workers Builds gagal <1 detik di 9 head berturut-turut; kode gateway Fase 7B–13 ada di repo tapi belum hidup di produksi). Ditambah: dependency locking baru sebagian (0 `.lockfile`), step check-secrets belum hidup di CI, kamus v2 masih ditahan (G-4), dan empat keputusan owner (K2, K5, geocoding, pengganti translate) belum diputuskan. Rincian lengkap di §10–§12.

### Peta fase (19 fase, 0–18)

| Fase | Isi | Status akhir | Commit |
|---|---|---|---|
| 0 | Baseline + koordinasi + gate review | SELESAI — GATE APPROVED | — (dokumen) |
| 1 | Inventaris katalog | SELESAI | — (dokumen) |
| 2 | Verifikasi API | SELESAI — 122 baris | — (dokumen) |
| 3 | Peluang fitur (89 proposal) | SELESAI | — (dokumen) |
| 4 | Prioritisasi (skor) | SELESAI — 78 pekerjaan | — (dokumen) |
| 5 | Audit fitur existing (29 bug) | SELESAI | — (dokumen) |
| 6 | Arsitektur (14 ADR, 15 kontrak) | SELESAI | — (dokumen) |
| 7A | Fondasi: HarimuHttp, Room v6, quick wins | SELESAI | 74a1774 (bersama 7B–11) |
| 7B | Cache, fallback, AiClient, 6 tool baru | SELESAI — 450/450 | 74a1774 |
| 7C | WorkManager, diagnostik, 3 tool baru | SELESAI — 505/505 | 74a1774 |
| 8 | B-01, G-04, G-05, C-07 bertahap | SELESAI — 518/518 | d8fabef dst. (rangkaian Fase 12) |
| 9 | Perbaikan bug | SELESAI — 530/530 | 36d4dfe (bersama Fase 12) |
| 10 | Keandalan jaringan F1–F7 | SELESAI — 544/544 | 36d4dfe |
| 11 | Keamanan & privasi S-1…S-7 | SELESAI — 552/552 | 36d4dfe |
| 12 | UX: U-01–U-05 | SELESAI — 558/558 di CI | 36d4dfe |
| 13 | Testing + E-15 diblokir + C-16 | SELESAI — 579/579 di CI | daa12ce |
| 14 | Dokumentasi & konsistensi registry | SELESAI | 612dc44 |
| 15 | Review integrasi | SELESAI — 0 CRITICAL/HIGH/MEDIUM | 68b141d |
| 16 | Review kode independen | SELESAI — LAYAK LANJUT, 0 CRITICAL | 9e9d89f |
| 17 | Validasi build & rilis | SELESAI substansi, 3 putaran perbaikan | 8a72617 → d6592e1 → 47078fd → ca07449 |
| 18 | Laporan akhir | Dokumen ini | — |

---

## 2. API Discovery Summary

### 2.1 Katalog (Fase 1)

| Ukuran | Angka | Sumber |
|---|---|---|
| Baris mentah katalog (`docs/DATA_PUBLIC_API*.json` + `PUBLIC_API_STATUS.md` + `PUBLIC_API_AUTH.md`) | **5.744** | `01-API-INVENTORY.md` |
| Baris unik setelah normalisasi/duplikasi | **3.647** | `01-API-QUALITY-ANALYSIS.md` (§1, `_work/01-merged-inventory.json`) |
| Nama API distinct | **2.178** | Fase 1 |
| Dikeluarkan (aturan keras E1–E6: http-only, auth tak jelas, dsb.) | **382 baris (10,5%)** | `01-API-EXCLUSION-LIST.md` |
| Shortlist prioritas | P0 **15**, P1 **22**, P1-watchlist **18**, P2 **47** (nama), flagged-verify 2 | `01-API-QUALITY-ANALYSIS.md` §8 |

Catatan kejujuran katalog: hanya 1.525/3.647 baris yang terbukti `https=yes` di katalog; 314 terbukti `http` (dikeluarkan); 1.808 `unknown` — status HTTPS baru dipastikan saat verifikasi Fase 2.

### 2.2 Verifikasi (Fase 2 — 122 baris, request nyata)

Aturan emas Fase 2: status VERIFIED hanya bila perilaku API benar-benar diuji lewat request nyata; dokumentasi saja tidak pernah menghasilkan VERIFIED.

| Status | Jumlah | Arti |
|---|---|---|
| VERIFIED | **42** | Endpoint hidup, respons nyata berisi data, tanpa batasan material |
| VERIFIED_WITH_LIMITATIONS (VWL) | **19** | Hidup dan dapat dipakai, dengan batasan (lisensi, rate limit, atribusi, UA, dsb.) |
| DOCUMENTATION_ONLY | **47** | P2 (butuh API key): halaman dokumentasi katalog 200; endpoint tidak diuji (tanpa kredensial) |
| AUTH_REQUIRED | **4** | Butuh kunci/akun — katalog mencatat "none" secara salah/kedaluwarsa |
| UNAVAILABLE | **8** | Mati / deployment dimatikan / origin tidak merespons / endpoint dihapus |
| UNVERIFIED | **1** | Provider tidak dapat diidentifikasi |
| REJECTED | **1** | HTTP-only — tidak dapat dipakai dari APK (cleartext dilarang) |
| **Total** | **122** | |

**Dapat dipakai langsung: 61** (42 VERIFIED + 19 VWL). **Tidak dapat dipakai langsung: 14** (8 mati, 4 butuh kunci, 1 http-only, 1 tak teridentifikasi). Seluruh P2 adalah DOCUMENTATION_ONLY sesuai rencana.

Keputusan provider kanonik dari verifikasi (dipakai semua fase berikutnya):

- **F1 = Jolpica** untuk F1 (Ergast mati akhir 2024).
- **Open-Meteo = VWL, non-komersial saja** (CC BY 4.0, <10.000/hari, 5.000/jam, 600/menit) — ini yang kemudian membuat E-16/B-06 ditahan setelah K1 = komersial.
- **Frankfurter = VERIFIED**, gratis termasuk komersial, tanpa kunci (EUR→USD 1,0894, 30 Nov 2026).
- **Nominatim = VWL**, 1 req/detik, larang autocomplete.
- **Datamuse = kunci wajib mulai 2027-02-01.**
- **Gateway AI HariMu LIVE** saat Fase 2 (`/v1/health` → 200).

### 2.3 Prioritisasi (Fase 3–4)

- **89 proposal** (A 17, B 9, C 7, D 6, E 16, F 10, G 9, H 8, I 7) → **78 pekerjaan berbeda** setelah pelipatan duplikat.
- **24 quick wins** (3 tier; Tier 1 = 14 item, skor ≥ 4,30), **10 proyek besar**.
- **Skor tertinggi: E-01 dan E-03, masing-masing 4,90** (Frankfurter langsung → CORE-13; Free Dictionary langsung → CORE-14). Sepuluh besar: E-01, E-03, C-01, A-01, E-05, E-08, A-02, A-03, C-07, F-01.
- **Tidak ada provider existing yang perlu diganti** (Fase 3). E-09 BigDataCloud ditolak di Fase 7C; E-14 ditolak di Fase 4.

---

## 3. New Features

Registry: **182 → 191 tool** (rantai: 163 → 168 → 176 → 182 → 188 → 191). Grup kini 24/30/28/47/21/28/13. **180 implementasi unik** (191 − 11 alias: 10 `AliasTool` CNV-01/02/04/05/07/08/09/11/12/15 + IMG-46 alias VID-22). `ToolRegistryTest` mengunci 191 ID unik, 0 duplikat (guard `duplicateIds()` + `distinctBy`).

| ID | Fitur baru | Provider | Fase | Status implementasi | Status test | Batasan |
|---|---|---|---|---|---|---|
| CORE-17 (A-01) | Wikipedia / Ensiklopedia | Wikimedia (CC BY-SA) | 7B | SELESAI | Parser diuji (`DiscoveryApiTest`) | Membutuhkan consent (S-6) + `consentDestination` wikipedia.org |
| CORE-18 (A-03) | Trivia / Kuis | Open Trivia DB (CC BY-SA 4.0) | 7B | SELESAI | `TriviaViewModelTest` (7) | Opt-out consent (tanpa data pengguna) |
| NUS-13 (A-06) | Gempa Global USGS | USGS (domain publik) | 7B | SELESAI | Parser diuji | Sumber per bahasa (U-05, Fase 12) |
| CORE-19 (A-04) | Matahari Terbit/Terbenam | Sunrise-Sunset | 7B | SELESAI | Parser diuji | Membutuhkan consent + destinasi api.sunrise-sunset.org |
| CORE-20 (A-05) | Info Produk Pangan | Open Food Facts (ODbL) | 7B | SELESAI | Parser diuji | Membutuhkan consent + destinasi world.openfoodfacts.org |
| CORE-21 (A-14) | Inspirasi Harian | Advice Slip / Zen Quotes / JokeAPI / icanhazdadjoke / Cat Facts / Dog Facts | 7B | SELESAI | Parser via fixture JSON provider | Lisensi 6 provider **UNVERIFIED** (ditulis jujur di `LICENSES.md`) |
| CORE-22 (A-07) | Sepak Bola Jerman | OpenLigaDB (ODbL) | 7C | SELESAI | Parser + registrasi diuji | Dropdown musim hardcoded 2023/2024/2025 (L-11 — basi tiap Januari) |
| CORE-23 (A-08) | Formula 1 | Jolpica (F1 = Ergast) | 7C | SELESAI | Parser diuji | Dropdown musim hardcoded (L-11) |
| CORE-24 (A-09) | Radio Internet | Radio-Browser | 7C | SELESAI | Parser + registrasi diuji | 73/100 stasiun top-voted memakai `http://` — di-upgrade ke `https://` + `onPlayerError` di Fase 17 (M-01) |

**DIIZINKAN tapi BELUM diimplementasikan** (bukan kegagalan — penjadwalan di luar fase ini):

- **A-02 Lirik Lagu (azharimm primer) + E-12 fallback Lyrics.ovh** — diizinkan owner (K4 = D, 2026-12-01 20:12 WIB, melawan rekomendasi Fase 11 A). Penjadwalan diserahkan ke keputusan gelombang Agent 0 / fase berikutnya. Syarat minimum H-08 tetap berlaku: atribusi provider + judul + artis di setiap tampilan; lirik tidak pernah disimpan ke berkas output; tanpa redistribusi. Risiko takedown/klaim penerbit diterima pemilik secara sadar.
- **A-15/A-16/A-17** — menunggu keputusan gelombang Agent 0.
- **Semua P2** (berita, kualitas udara, dsb.) — ditahan, menunggu K2 (kunci API berbayar).
- **A-13 / A-12 versi peta** — ditahan, menunggu K5 (komponen peta).

**DITOLAK (bukan ditunda):** E-09 BigDataCloud — endpoint reverse-geocode 402 + IP diblokir + docs 404 (Fase 7C); jangan coba lagi tanpa provider baru yang terverifikasi.

---

## 4. Improvements

### 4.1 Fondasi arsitektur (Fase 7A/7B/7C)

| Perbaikan | Alasan | Perubahan |
|---|---|---|
| Lapisan HTTP bersama `HarimuHttp` (`core/network/`) | Tidak ada lapisan HTTP bersama; setiap klien menulis retry/cache/throttle sendiri | Satu `OkHttpClient.Builder` di factory; 7 profil `HttpProfile`; interceptor UA → throttle → retry → logging; cap JSON 2 MB; `Json` bersama; `CancellationException` diteruskan; 0 Retrofit/Ktor (ADR-06-09) |
| Cache respons API (Room v6) | Tanpa cache, retry, dan mode offline (A5-B02) | Tabel `api_cache` + `provider_health`, `MIGRATION_5_6`, skema `6.json`; kelas TTL STATIC 30h / DAILY 24j / RATES 12j / DICTIONARY 7h / GEOCODE 30h / SHORT 15m; batas 1 MB/entri + 50 MB total + LRU |
| Rantai fallback per fungsi (C-06) | Satu provider = satu titik gagal (A5-B03) | Kurs gateway → Frankfurter → Currency-api; kamus gateway v2 → Free Dictionary → Wiktionary; Qur'an 4 langkah; geocode gateway → Nominatim (berhenti di sana); sekolah; kode pos; sholat C04; radio mirror chain |
| `AiClient` ke factory bersama (F-8) | Klien AI memakai transport sendiri | Termigrasi ke `HarimuHttp` factory; perilaku auth/token/retry tidak berubah |
| Kamus gateway v2 (F-10, B-02) | Gateway membuang sinonim/contoh/audio (A5-B05) | Kode selesai (sinonim/antonym/audioUrl/totalDefinitions/truncated, cache `dict:v2:`) — **rilis DITAHAN (G-4)**, lihat §10 |
| UploadQueue → WorkManager (F-12) | Antrean in-process mati bersama proses (A5-B01) | `UploadWorker.kt`; unique work `UploadWork-<taskId>` + `ExistingWorkPolicy.KEEP`; `recoverStaleRunning()` via `claimStale` eksak (Fase 13); C-15 adendum: tugas QUEUED lama **dimigrasi**, bukan drain-first |
| Kartu diagnostik API (F-11) | Tidak ada visibilitas kesehatan provider | `ApiDiagnosticsCard` di Pengaturan: snapshot health + statistik cache + override provider |
| Diagnostik + override sekali-pakai (G-04 lanjutan, Fase 8) | `ToolProgress.Failed` hanya membawa string | Tombol "Coba provider lain" di ToolScreen (7 fungsi rantai, katalog `ProviderFunctions` bersama); override persisten seperti kartu diagnostik |
| Kartu onboarding gateway (G-05, Fase 8) | Pengguna baru tidak tahu tool mana butuh gateway | `GatewayOnboardingCard` di Beranda (bila gateway belum diatur) + Pengaturan (selalu) |
| Riwayat kurs + grafik (B-01, Fase 8) | CORE-13 tanpa riwayat | Frankfurter v2 diuji live dulu (parameter benar `from`/`to`, bukan `start`/`end` → 422); riwayat ECB-only agar titik terakhir cocok dengan angka konversi; grafik garis Canvas tanpa dependency baru; cache RATES 12 jam |

### 4.2 Keandalan jaringan (Fase 10 — F1–F7; F8 DITOLAK karena premis audit salah)

| Item | Perbaikan |
|---|---|
| F1 | `ProviderChain.run` tidak lagi menelan `Error` (`catch (Error) { throw }` sebelum catch umum) |
| F2 | `UploadQueue.processOne` me-rethrow `CancellationException` (pembatalan tidak lagi menandai tugas FAILED + menghanguskan percobaan) |
| F3 | 429 kini retryable di Drive/Dropbox/Custom REST (sebelumnya hanya S3) — 9 titik penanda |
| F4 | `CloudUploader.execute()` cancellation-aware (`suspendCancellableCoroutine` + `invokeOnCancellation { call.cancel() }`) |
| F5 | `uploadS3` streaming SHA-256 (buffer 8 KB) + `file.asRequestBody()` — tidak lagi memuat seluruh berkas ke memori |
| F6 | `HostThrottle` reservasi slot atomik (TOCTOU check-then-record ditutup; 10 pemanggil bersamaan menghormati 1 req/detik Nominatim) |
| F7 | Retry unggah menghormati header `Retry-After` (clamp 1–30 dtk) |

### 4.3 Keandalan lanjutan (Fase 13)

- `AiClient.blockingCall()` ditulis ulang ke `suspendCancellableCoroutine` + `invokeOnCancellation { call.cancel() }` (pola F4); respons yang tiba tepat saat dibatalkan ditutup agar socket tidak bocor.
- POST membawa `Idempotency-Key` (satu UUID per intent, dipakai ulang pada retry + rebuild pasca-401; GET tanpa kunci) — kontrak C-16.
- **Bug nyata ditemukan test:** cabang 401 lama adalah dead code (`execute()` melempar untuk semua non-2xx) → diganti `catch (AiException)` + satu kali refresh token.
- Gateway C-16: `src/idempotency.ts` (KV `idem:<installId>:<key>`, replay header, 422 `idempotency_key_reused`, hanya 2xx disimpan, TTL 24 jam) + resolusi provider dipindah SEBELUM `enforceQuota` di 9 handler.
- U-06: dialog consent menampilkan destinasi fallback dinamis (`fallbackDestinations` + `upload_consent_fallback_fmt`).
- `recoverStaleRunning()` **DIPERTAHANKAN** (bukan dipensiunkan) — kini eksak via `claimStale`; satu-satunya mekanisme yang mengoreksi status tampilan saat aplikasi dibuka.
- FileStorageManager: `tempLock` + guard `exists()` di `clearTempCache()` (keputusan item 8 Fase 13 — TERAPKAN).

### 4.4 UX (Fase 12 — U-01–U-05)

- **U-01 (HIGH, privasi):** gate consent di `openTool` — dialog consent yang tidak pernah muncul untuk tool dedicated lama kini muncul, dengan destinasi jujur per tool (NUS-06/07/08/09, CORE-15/16/24 wajib consent + destinasi; NUS-01/02/03/04/05/10/11/12 opt-out atas dasar "seleksi katalog publik = bukan data pengguna").
- **U-02:** tool gelombang 2 (CORE-22/23/24) masuk bagian "Baru".
- **U-03/U-04/U-05 (i18n):** label Trivia, sufiks "votes"/"suara" Radio (plurals pertama di repo), dan sumber USGS kini per bahasa.

### 4.5 Hardening Fase 17 (11 item Fase 16)

M-01 radio (`upgradeStreamUrlToHttps` + `onPlayerError` + state `playbackError`), M-02 `HarimuHttp.executeCancellable`, L-03 klaim atomik UploadQueue, L-04 backup `queue.json.bak`, L-05 nama staged `${millis}_${counter}_$safeName`, L-06 parse JSON regex → decoder kotlinx di 4 tempat, L-07 `escapeJson` dihapus → `Json.encodeToString`, L-08 probe S3 dihapus setelah PUT (+ `SigV4.signDelete`), L-09 `readBinaryCapped` (tanpa puncak memori 2×), L-10 cap 2 MB di `readJsonObject`, L-14 validasi menolak `http://` non-lokal. Rincian per item di `17-BUILD-VALIDATION.md` §2.

---

## 5. Repairs

### 5.1 Register bug Fase 5 (A5-B01…B29 — 0 CRITICAL, 7 HIGH, 10 MEDIUM, 12 LOW)

| Kelompok | Jumlah | Status akhir |
|---|---|---|
| Sudah diperbaiki di Fase 7/8 (dengan bukti file:line) | 20 | A5-B01, B02, B03, B05, B06, B07, B08, B09, B11, B12, B14, B17, B18, B21, B22, B24, B25, B26, B27, B28 |
| Diperbaiki di Fase 9 | 4 | A5-B10 (sisa), B13 (kota sholat terakhir diingat), B19 (status sekolah UNKNOWN eksplisit), B20 (`catch (Throwable)` → `catch (Exception)` di 9 situs) |
| Bug baru ditemukan + diperbaiki di Fase 9 | 3 | A9-B01 (ApiCache menelan CancellationException), A9-B02 (test DataStore hang — infra test), A9-B03 (loop restart produceState dari kunci `lastModified()` — regresi perbaikan B10 sendiri) |
| Tetap terbuka dengan alasan terdokumentasi | 5 | A5-B04 → Fase 11 (SELESAI, lihat §7); A5-B15 sebagian → Fase 12; A5-B16 beku (G-7, kontrak dorman); A5-B23 → Fase 15 (keputusan arsitektur, mitigasi berkas); A5-B29 → Fase 15 / R-25 (resumable belum ada) |

Perbaikan paling berdampak: A5-B01 (RUNNING terjebak selamanya bila proses mati — WorkManager + `claimStale`), A5-B02 (tanpa cache/retry/offline — fondasi 7A/7B), A5-B05 (kamus dibuang gateway — v2, rilis ditahan), A5-B04 (token plaintext — SecretBox, Fase 11).

### 5.2 Perjalanan RED → GREEN Fase 12 (contoh disiplin perbaikan)

CI Fase 12 merah 3 kali (558/6 → 558/3 → 558/3 → 558/1) sebelum hijau 558/0 — setiap putaran memperbaiki akar yang terbukti dari log: locale Robolectric (ID vs EN), scroll horizontal section "Baru", seed cache BMKG (tanpa network live di JVM test), klik "Batal" (naik ke ancestor berclickable), dan koreksi bytecode Robolectric 4.16.1 (`getShownDialogs()` TIDAK mengecualikan dialog yang di-dismiss — filter `isShowing` yang benar). Tidak ada test yang dilemahkan; assertion tidak berubah.

### 5.3 Investigasi yang mengoreksi premis (bukan sekadar memperbaiki)

- **KSP NPE (Fase 13):** penyebab teridentifikasi dari stack trace lokal pertama — `BinaryFileTypeDecompilers` → `FileDocumentManager.getInstance()` → `getApplication()` null di thread AWT Event Dispatch; **non-fatal** (build berlanjut; muncul 7× di run sukses). Teori versi-mismatch ditolak dengan bukti. Tidak ada perubahan kode; jangan terapkan `ksp.incremental=false` membabi buta.
- **JobQueue flaky (Fase 13):** premis awal (root hilang → AssertionError) SALAH menurut bytecode stdlib 2.2.10 — pemicu sebenarnya TOCTOU di `gotoNext()` (child hilang antara cek `isDirectory()` dan konstruksi `DirectoryState`). Test mekanisme ditulis ulang mengunci fakta yang bisa diuji (assertion aktif + root hilang aman).
- **Fase 17, putaran perbaikan 1–3** (commit 8a72617 → d6592e1 → 47078fd → ca07449): 20 error kompilasi (CloudUploader snake_case token, UploadQueue smart-cast kotlinc 2.2.10, import `resumeWithException` hilang) → 2 error kompilasi test (import `jsonObject`/`jsonPrimitive` hilang) → 7 kegagalan test (B12 fixture `http://upload.local` kedaluwarsa oleh L-14; harness cancel HarimuHttp membekukan event loop — ditulis ulang dengan `BlockingCallInterceptor` + seam `setClientForTest`; ekspektasi escaping Dropbox salah prefiks `/Harimu/` vs default `/harimu/`; fixture staged salah isi; race TempCache nyata di kode — `deleteTreeQuietly`; bug klaim L-03 — penanda `claimed`, RUNNING dilewati). Semua diperbaiki dengan bukti; tidak ada test yang dilemahkan/dihapus/`@Ignore`.

### 5.4 Defect desain (Fase 5 §4.2 — 7 defect, SEMUANYA selesai)

`GroupGridCard`/`ResultItemRow` warna mentah → `contrastSafeAccent`; `HariMuTopBar` judul statis → `topBarTitleRes` per destinasi; `TextResultPreview` `readText()` sinkron → baca asinkron ≤ 64 KB; `SettingsScreen` scan disk sinkron → `withContext(Dispatchers.IO)`; `AudioStudioScreen` campur px/dp → ruang piksel eksplisit; `.collectAsState()` → **0 kemunculan** di `app/src/main` (77× `collectAsStateWithLifecycle`).

---

## 6. Architecture Changes

### 6.1 Keputusan arsitektur (Fase 6 — 14 ADR)

| ADR | Keputusan |
|---|---|
| ADR-06-01 | Lapisan HTTP bersama (`HarimuHttp`) di dalam `core/` — tipis, bukan framework |
| ADR-06-02 | Timeout per kelas operasi (bukan satu timeout global) |
| ADR-06-03 | Retry terpadu mengikuti pola `AiClient` |
| ADR-06-04 | Cache respons API di Room (`api_cache`), bukan `OkHttpClient.cache()` |
| ADR-06-05 | Fallback per fungsi (rantai kanonik Fase 2), bukan registry global |
| ADR-06-06 | UploadQueue: migrasi ke WorkManager (keadaan akhir) + reset RUNNING sebagai penahan |
| ADR-06-07 | Kontrak respons kamus gateway v2 (sinonim/contoh/audio) |
| ADR-06-08 | Token instal AI: opsi dirancang, keputusan final diserahkan ke Fase 11 (→ S-1 diterapkan) |
| ADR-06-09 | Tanpa Retrofit/Ktor — tetap OkHttp + kotlinx.serialization |
| ADR-06-10 | Pengaturan provider + Diagnostik API (opt-in, read-only dulu) |
| ADR-06-11 | Kontrak dorman dibekukan (`requiresModel`, `heavyBackground`, `downloadUrls`) |
| ADR-06-12 | User-Agent + atribusi terpusat; pagination dibatasi 50/halaman |
| ADR-06-13 | Pelacakan kesehatan provider pasif (tanpa probe berkala) |
| ADR-06-14 | SQLCipher untuk Room: opsi dirancang, keputusan diserahkan ke Fase 11 (→ S-2 ditolak) |

### 6.2 Kontrak integrasi (C-01…C-16)

15 kontrak Fase 6 (C-01 klien HTTP, C-02 adapter provider, C-03 error terpadu, C-04 retry, C-05 cache, C-06 fallback per fungsi, C-07 throttle, C-08 pagination, C-09 kamus v2, C-10 respons gateway, C-11 registry + health pasif, C-12 konfigurasi provider, C-13 validasi respons, C-14 logging + diagnostik, C-15 UploadQueue/WorkManager) + **C-16 idempotensi POST + urutan kuota (Fase 13)**. Versi kontrak: v1.0 → v1.1 (adendum C-15-A: QUEUED dimigrasi) → v1.2 → v1.3 (E-15 diblokir, C-15-B, C-16). Fase 15 memverifikasi: **0 konflik integrasi** — kontrak vs kode terpenuhi; tidak ada implementasi yang menyimpang tanpa pencatatan.

### 6.3 Yang TIDAK berubah (dijaga sesuai RULE 5)

ToolRegistry/ToolContract dipertahankan (guard `duplicateIds()` + `distinctBy` justru diperkuat setelah tabrakan CORE-05/06/07 Fase 11); DI manual AppContainer (tanpa Hilt); tanpa modul baru; tanpa Retrofit/Ktor; tanpa dependency baru di 7B/7C (I-07); versi dependency tidak berubah di semua fase (katalog `gradle/libs.versions.toml`, 0 versi hardcode).

### 6.4 Gate review (Agent 0, 2026-12-01)

**GATE APPROVED.** G-1 (desain disetujui), G-2 (ADR-06-06 + syarat mengikat adendum C-15), G-3 (amandemen penjadwalan F-8b), G-4 (kamus v2: rilis bersamaan + konfirmasi tidak ada klien lama), G-5 (Room v6 eksplisit), G-6 (larangan E-15/E-16/token/SecretBox/SQLCipher + turunan K1–K5), G-7 (kontrak dorman dibekukan), G-8 (tidak ada tool API baru sebelum F-1…F-4).

### 6.5 Doktrin baru

- **S-6 (Fase 11):** consent wajib setiap kali tool mengirim data pengguna ke provider mana pun. `Tool.requiresUploadConsent` default `true` (`ToolModels.kt:293`); 13 opt-out + 10 wajib-consent dengan `consentDestination`; gate di `openTool` (`MainActivity.kt:308-314`) + `ToolScreen`; dialog menampilkan destinasi sebenarnya (bukan host gateway bila data pergi langsung — U-06).
- **SecretBox (S-1):** token instal tersegel AES-256-GCM + AndroidKeyStore, kunci `ai_install_token_sealed`, migrasi satu kali dari plaintext, fail-closed.
- **Kamus v2 (G-4):** kontrak breaking, rilis hanya bersamaan gateway + APK; parser klien toleran v1 adalah toleransi yang disengaja dan terdokumentasi, bukan pelanggaran G-4.

---

## 7. Security & Privacy

### 7.1 Keputusan S-1…S-7 (Fase 11 — 7/7 diputuskan dan dikerjakan)

| # | Item | Keputusan | Bukti |
|---|---|---|---|
| S-1 | Token instal → SecretBox (A5-B04) | **DITERAPKAN — A5-B04 DITUTUP** | Kunci `ai_install_token_sealed` (`sb1:…`); migrasi sekali jalan; unseal gagal → `""` (install ulang otomatis). Test `AiTokenSecretBoxTest` (4). |
| S-2 | SQLCipher untuk Room | **DITOLAK terukur** | Eksperimen: APK 181.250.925 → 192.461.525 B (**+11.210.600 B, +6,2%**) untuk perlindungan parsial (berkas output tetap plaintext). Di-revert. |
| S-3 | Certificate pinning gateway | **DITOLAK terukur** | Cloudflare merotasi sertifikat tanpa pemberitahuan — pin basi mematikan SEMUA tool cloud. Mitigasi: HTTPS + validasi sistem, token dapat dicabut (TTL 30 hari), rate limit + kuota. |
| S-4 | K4 hak cipta lirik | **DIPUTUSKAN PEMILIK — D** | Rekomendasi Fase 11 adalah A; pemilik memilih D dengan sadar (lihat §7.2). |
| S-5 | Guard C-06 (K1 komersial) | **DITEGAKKAN** | 0 kode Open-Meteo langsung di `app/src/main`; E-16/B-06 tidak diimplementasikan; guard otomatis di `check-secrets.sh`. |
| S-6 | Consent ke direct REST tools | **DITERAPKAN** (doktrin baru, lihat §6.5) | CORE-17/19/20 wajib consent + destinasi; CORE-18 opt-out eksplisit. |
| S-7 | CI guard pola kunci | **DITERAPKAN (skrip); pemasangan CI oleh Agent 17** | `scripts/check-secrets.sh` (secret, bypass sertifikat, host terlarang, cleartext `http://`); exit 0. **Belum hidup di CI** — lihat §10. |

### 7.2 Perbaikan keamanan lain (Fase 11)

- **Bypass validasi OAuth `state` diperbaiki:** `OAuthPkce.isStateValid()` — valid hanya bila keduanya tidak kosong DAN sama; dipakai sebelum tukar kode (`CloudConnectionsCard.kt:125`). Sebelumnya pemeriksaan dilewati bila salah satu state kosong (callback tanpa state bisa menukar kode tanpa verifikasi CSRF).
- **Diverifikasi bersih:** 0 `TrustManager`/`HostnameVerifier` bypass, 0 secret hardcoded (main/test/gateway), 0 WebView, 0 `Log.` di `AiClient`, logging merahasiakan header + tanpa query string (debug-only), batas respons 2 MB, cache 1 MB/entri + 50 MB LRU, parser XML hardened (XXE), retry GET-only maks 2× + `Retry-After`, throttle per host, backup `.omni` tanpa token, tidak ada izin baru, manifest `allowBackup=false`, hanya MainActivity exported.

### 7.3 Risiko yang tersisa (jujur)

| Risiko | Status |
|---|---|
| **Geocoding default gateway tidak berlisensi komersial** (`geocoding-api.open-meteo.com`, gratis non-komersial; K1 = komersial) | TERBUKA — owner memutuskan DITUNDA (2026-12-02 11:15 WIB). Jangan langganan/ganti/self-host tanpa keputusan baru. |
| **K4 lirik (A-02/E-12):** lirik penuh tanpa lisensi di aplikasi komersial = risiko takedown/klaim penerbit; Lyrics.ovh men-scrape tanpa hak reproduksi; lisensi azharimm tidak terverifikasi | DITERIMA PEMILIK SECARA SADAR (K4 = D). Syarat H-08 berlaku saat implementasi. |
| **L-01:** gate consent pola call-site, bukan choke point (satu-satunya bypass nyata: `RegionsRoute.onOpenWeather` → cuaca tanpa gate; `adm4` dinilai bukan data pengguna di bawah S-6, jadi tidak melanggar doktrin hari ini) | TERBUKA — rekomendasi: jadikan `navigateToStudio` choke point (Fase 18). |
| **L-02:** consent satu boolean global, bukan per-destinasi (grant untuk provider A diam-diam mengotorisasi provider B) | TERBUKA — rekomendasi: consent per-destinasi dengan migrasi grant lama. |
| **CORE-11 translate tampil sebagai tool normal dan selalu gagal** (gateway 501) — perilaku kode jujur (pesan jelas), tetapi UX menyesatkan | TERBUKA (L-16) — tandai tidak tersedia / sembunyikan sampai pengganti tanpa-key terverifikasi. |
| **I-01/I-02:** idempotensi gateway mem-parse ulang installId dari header + race KV check-then-act (jendela kecil) | INFORMATIONAL — terima sebagai keterbatasan / teruskan installId terverifikasi. |
| **I-03:** `SecretBox.keyProviderForTest` adalah `var` publik | INFORMATIONAL — sebaiknya `@VisibleForTesting` + `internal`. |

### 7.4 Privasi (Fase 11 Privacy Review)

Data yang dikirim per tool didokumentasikan per kategori: tool baru dengan consent (destinasi jujur), tool baru tanpa consent (tidak ada data pengguna — mis. CORE-18/21, NUS-13, CORE-22/23), dan tool gateway (CORE-11/12 + semua tool AI — data ke gateway Cloudflare yang dikonfigurasi pengguna). Retensi: cache 1 MB/entri + 50 MB LRU; tidak ada pengumpulan data yang tidak perlu; tidak ada izin baru.

---

## 8. Testing

### 8.1 Progresi full suite (angka terverifikasi koordinator dari XML / log CI)

| Fase | Total | Hasil | Cara verifikasi | Catatan |
|---|---|---|---|---|
| 7A | 102/102 (kelas terdampak) | HIJAU | Lokal, terarah | Fondasi; full suite ditunda ke fase berikut |
| 7B | **450/450** | HIJAU | Lokal full suite (run 2) | Caveat: total XML tidak dapat dihitung ulang — run terarah kemudian menimpa folder hasil; diungkapkan |
| 7C | **505/505** | HIJAU | Lokal, dihitung ulang dari 58 XML | ktlint 0 (66 file), lint 0 error/322 warning, APK 179.759.233 B |
| 8 | **518/518** | HIJAU | Lokal, dihitung ulang dari 60 XML | ktlint 0, lint 0/322/10, APK 179.762.253 B. Caveat: full suite jalan SEBELUM reorder satu baris parameter `modifier`; ktlint/lint/assemble diverifikasi ulang sesudahnya |
| 9 | **530/530** | HIJAU | Lokal, dihitung ulang dari 62 XML | ktlint 0, lint 0/322/10, APK 180.330.343 B. Perjalanan: run ke-2 gagal 332/530 karena /tmp penuh (Robolectric) — penyebab infrastruktur, bukan kode |
| 10 | **544/544** | HIJAU | Lokal, dihitung ulang dari 67 XML | ktlint 0, lint 0/322/10, APK 181.250.925 B. Caveat: total XML tidak dapat dihitung ulang — run terarah menimpa folder; diungkapkan |
| 11 | **552/552** | HIJAU | Lokal, dihitung ulang dari 69 XML | ktlint 0, lint 0/322/10, APK 178.973.744 B, check-secrets exit 0 |
| 12 | **558/558** | HIJAU | **CI** (unit-tests 46753646949 + android-ci 46753646982, head `36d4dfe`) | 0 test lokal pernah jalan (infrastruktur VM); verifikasi penuh lewat CI atas keputusan owner. RED→GREEN 4 putaran |
| 13 | **579/579** | HIJAU | **CI** (unit-tests 46785000353 + android-ci 46785000415, head `daa12ce`) | Targeted lokal 24/24; gateway vitest 51/51 + typecheck bersih |
| 14 | — (dokumen) | — | check-secrets OK | 0 file `.kt` berubah |
| 15 | — (review) | 0 CRITICAL/HIGH/MEDIUM | Dihitung ulang dari kode: 191, 579 `@Test`, 0 `@Ignore` | 6 LOW + 6 informational |
| 16 | — (review) | 0 CRITICAL | Dihitung ulang dari kode + gateway dijalankan sendiri: 51/51, typecheck bersih | 1 HIGH (H-01) + M-01 naik HIGH setelah diukur Fase 17 + 1 MEDIUM + 16 LOW + 10 informational |
| 17 | **606 diharapkan** | **HIJAU SUBSTANSI** (lihat §8.2) | **CI**, head `ca07449` | 3 putaran perbaikan; gateway 51/51; instrumented hijau |

**Total akhir di disk: 606 `@Test` unit + 22 instrumented, 0 `@Ignore`** (dihitung ulang dari kode saat laporan ini ditulis: `grep -rn "@Test" app/src/test/java` = 606, `app/src/androidTest/java` = 22).

### 8.2 Fase 17 — vonis hijau substansi + caveat (dibaca dari log CI oleh koordinator)

Head `ca07449` (perbaikan ke-3):

- **Run `HariMu CI` (46906723092): SUCCESS.** Job `Android build, test & lint` (143550813312): `BUILD SUCCESSFUL in 19m 16s`, **0 baris FAILED** di seluruh log, task `testDebugUnitTest` jalan, step ktlint lolos, `lintDebug` jalan. Job instrumented: **success** (ketiga kalinya berturut-turut). Job gateway: **success, vitest 51/51**, typecheck bersih.
- **Run `HariMu Unit Tests` (46906723158): failure — INFRASTRUKTUR, bukan kode.** Log: `TOTAL=284 FAILURES=60`, tetapi **ke-60 kegagalan adalah `classMethod FAILED`** (`MavenArtifactFetcher` — Robolectric gagal mengunduh `android-all` dari Maven Central di runner itu); **0 kegagalan di level metode test**; ketujuh test yang dulu gagal (B12, HarimuHttpTest ×2, Phase17CloudUploaderTest, Phase17UploadHardeningTest, TempCacheRaceTest, UploadQueueWorkManagerTest) **tidak muncul sama sekali** di log ini — mereka tidak pernah jalan di run ini, bukan gagal.
- **Kesimpulan yang jujur:** ketujuh perbaikan Fase 17 **tervalidasi** oleh job android-ci (suite yang sama, head yang sama, hijau penuh). Yang **tidak bisa dikutip bersih dari log** adalah angka `TOTAL=606` persisnya — skrip ringkasan `TOTAL=` hanya ada di workflow unit-tests, dan run itu mati di infrastruktur sebelum sempat menghitung penuh (284 terhitung = 60 gagal setup kelas + 224 lolos; ~322 test anggota 60 kelas yang gagal setup tidak pernah dieksekusi dan tidak terhitung).
- **Langkah pembuktian yang masih terbuka:** re-run workflow unit-tests saja (re-run failed jobs pada run 46906723158). **Tidak bisa dipicu koordinator:** PAT GitHub 403 (Actions: Read saja, tanpa Write) dan MCP GitHub tidak punya tool rerun (diverifikasi dari daftar tool). Langkah ini dicatat untuk owner — bukan perbaikan kode, bukan push baru.

### 8.3 Yang TIDAK dieksekusi

- Instrumented test tidak pernah jalan lokal (tanpa emulator/KVM) — selalu lewat CI; hijau di CI sejak Fase 12.
- Detekt belum diaktifkan (catatan Fase 14).
- Uji perangkat fisik / emulator untuk radio (M-01) tidak dilakukan — prevalensi diukur dari data API, bukan dari pemutaran di perangkat.
- Probe gateway produksi dengan token tidak dilakukan Fase 16 (tidak ada token valid di tangan reviewer; tidak difabrikasi).
- Full suite lokal tidak pernah andal di VM ini (RAM ~7,9 GB; `/tmp` tmpfs 512 MB — Robolectric mengekstrak ~205 MB per run; Gradle pernah menggantung 33 menit). **CI adalah rute verifikasi yang sah** untuk repo ini (keputusan owner 2026-12-02).

### 8.4 Disiplin pengujian yang dipertahankan sepanjang proyek

Tidak ada test yang dilemahkan, dihapus, atau di-`@Ignore` untuk menjadi hijau (0 `@Ignore` di seluruh repo). Koreksi yang dilakukan adalah koreksi asumsi faktual yang salah **dengan bukti** (Fase 13: autoindex SQLite + key `indices` absen di `6.json`, premis mekanisme TempCache; Fase 17 putaran 3: fixture B12, ekspektasi prefiks Dropbox, fixture staged) — assertion yang dikoreksi tetap menguji hal yang sama. KSP NPE dicatat sebagai noise non-fatal yang diketahui (7× di run sukses), bukan disembunyikan dan bukan "diperbaiki" membabi buta.

---

## 9. Documentation

### 9.1 Dokumen fase (baru, `docs/public-api-expansion/`)

Fase 0: `00-BASELINE.md`, `00-AGENT-COORDINATION.md`, `00-IMPLEMENTATION-ROADMAP.md`, `00-OWNERSHIP-MATRIX.md`, `00-PHASE7-BATCHES.md`, `00-OWNER-DECISIONS.md`. Fase 1: `01-API-INVENTORY.md`, `01-API-CATEGORY-MATRIX.md`, `01-API-DUPLICATE-ANALYSIS.md`, `01-API-QUALITY-ANALYSIS.md`, `01-API-EXCLUSION-LIST.md`. Fase 2: `02-API-VERIFICATION.md`, `02-API-VERIFICATION-RESULTS.json`, `02-API-VERIFICATION-FAILURES.md`. Fase 3: `03-FEATURE-OPPORTUNITIES.md`, `03-FEATURE-PRIORITY.md`, `03-EXISTING-FEATURE-IMPROVEMENTS.md`, `03-REPAIR-OPPORTUNITIES.md`, `03-PROVIDER-REPLACEMENTS.md`, `03-PROVIDER-FALLBACKS.md`, `03-UX-OPPORTUNITIES.md`. Fase 4: `04-PRIORITY-SCORE.md`, `04-QUICK-WINS.md`, `04-LARGE-PROJECTS.md`, `04-REJECTED-PROPOSALS.md`. Fase 5: `05-EXISTING-FEATURE-AUDIT.md`, `05-BUGS-AND-DEFECTS.md`, `05-TECHNICAL-DEBT.md`, `05-REPAIR-PLAN.md`. Fase 6: `06-API-ARCHITECTURE.md`, `06-ARCHITECTURE-DECISIONS.md`, `06-INTEGRATION-CONTRACTS.md` (v1.0→v1.3), `06-API-SECURITY.md`. Fase 7: `07B-IMPLEMENTATION.md`, `07C-IMPLEMENTATION.md`. Fase 8–17: `08-` s.d. `17-BUILD-VALIDATION.md` + `10-NETWORK-RELIABILITY.md`, `11-SECURITY-REVIEW.md`, `11-PRIVACY-REVIEW.md`, `12-UX-INTEGRATION-REVIEW.md`, `13-TESTING-REPORT.md`, `13-TEST-COVERAGE-AND-GAPS.md`, `14-DOCUMENTATION-REVIEW.md`, `15-INTEGRATION-REPORT.md`, `16-INDEPENDENT-REVIEW.md`, dan dokumen ini (`18-FINAL-REPORT.md`).

### 9.2 Dokumen repo yang diperbarui

| Dokumen | Perubahan |
|---|---|
| `docs/DECISIONS.md` | Butir **32–37** (gate G-1…G-8 + G-2/C-15 + G-4/F-10; `requiresUploadConsent` default-true + S-6 — 13 opt-out, 10 wajib consent; K1/K3/K4 + E-15 DITUNDA; rantai registry 163→191; temuan Fase 13; sinkronisasi Fase 14) + koreksi butir basi 5/16/18 |
| `02-KATALOG-FITUR.md` | Total 188→**191**, 180 implementasi unik; CORE-11 catatan DIBLOKIR; CORE-12 catatan lisensi geocoding + K1; CORE-22/23/24 + NUS-13 tercatat |
| `SKILL.md` §1 | Core 21→**24** (+CORE-22/23/24); total header 191 |
| `docs/DESIGN-SYSTEM.md` | 182→191 di 6 tempat; §3.3 ditulis ulang; §7.1 "Target Upgrade P14+" → sudah diterapkan; §9 butir 1–2 SELESAI; §11 sebagian ditandai ✅ (sisa terbuka — lihat §10) |
| `docs/LICENSES.md` | Tabel baru 9 provider Fase 7B/7C (lisensi yang belum terverifikasi ditulis UNVERIFIED, bukan dikarang) + ML Kit Subject Segmentation `16.0.0-beta1` + catatan K1/E-15 |
| `06-INTEGRATION-CONTRACTS.md` | v1.1 (adendum C-15-A), v1.2, v1.3 (E-15 diblokir, C-15-B, C-16) |
| `docs/public-api-expansion/_work/` | 10 file di-push (6 skrip metodologi + `04-scoring.json` + 2 tabel + `02-p2-docs.json`, ±157 KB); 3 artefak besar TIDAK di-push (regenerable / sudah disuling) — salinan lokal tetap di workspace |

### 9.3 Koreksi dokumentasi yang dilakukan

Fase 14 memperbaiki 8 nomor baris basi di `12-IMPLEMENTATION.md` (4) + `09-IMPLEMENTATION.md` (4); mengoreksi klaim "11 file _work/, ±192 KB" menjadi **10 file, 160.615 B**; mengoreksi "5 dari 7 defect desain" menjadi **7 dari 7 sudah diperbaiki di kode**; mengoreksi total implementasi unik "±162" menjadi **180** (dihitung dari kode). Fase 16 mengoreksi Fase 15: `navigateToStudio` bukan public (fungsi lokal), §5 geocoding basi (owner sudah memutuskan DITUNDA), metode hitung duplikat tidak presisi (false positive preview VID-01).

---

## 10. Remaining Issues

### 10.1 Kritis — memblokir rilis

| ID | Masalah | Bukti | Yang dibutuhkan |
|---|---|---|---|
| **H-01** | **Deploy gateway PATAH.** Check-run "Workers Builds: harimu-ai-gateway" gagal <1 detik di **9 head berturut-turut** (36d4dfe, daa12ce, 612dc44, 68b141d, 9e9d89f, 8a72617, d6592e1, 47078fd, **ca07449**). Kode gateway Fase 7B–13 (C-16 idempotensi, reorder provider-sebelum-kuota, kamus v2) ada di repo tapi **belum hidup di produksi** — probe Fase 13: `/v1/translate` 501 **dan kuota tetap terpotong** (perilaku kode lama). | Diagnosis Fase 17: konfigurasi Workers Builds `root_directory: "/"` + `npx wrangler deploy` tanpa `wrangler.toml`/`package.json` di root (monorepo — Worker ada di `backend/ai-gateway/`). Build `b4827205-…`: stopped/fail. | **Persetujuan owner** untuk PATCH konfigurasi (root directory `backend/ai-gateway` + build command `npm ci`); lalu verifikasi deploy hijau + ulangi probe live (translate 501 tanpa potong kuota; kamus mengembalikan `dict:v2:`). Pertanyaan diajukan 2026-12-02 15:11 WIB, belum dijawab. |

### 10.2 Terbuka — butuh tindakan (bukan keputusan owner)

| ID | Masalah | Bukti / status |
|---|---|---|
| Dependency locking | **SEBAGIAN.** Blok `dependencyLocking { lockAllConfigurations() }` ditambahkan (`app/build.gradle.kts:13-15`), tetapi **0 `.lockfile`** — `gradle --write-locks` belum pernah jalan (Gradle lokal menggantung 33 menit di Fase 17; validasi lewat CI). | Jalankan `--write-locks` (lewat CI atau lokal setelah persetujuan Gradle), commit `app/gradle.lockfile`. |
| Check-secrets di CI (S-7) | Step disiapkan lokal di `.github/workflows/android-ci.yml:54-55`, **belum hidup di CI**. File workflow tidak bisa di-push via MCP (403 — GitHub App tanpa izin Workflows; sama seperti 2 step keystore lokal). | Owner push manual file workflow, lalu verifikasi step muncul di run CI berikutnya. |
| Re-run unit-tests (TOTAL=606 bersih) | Workflow unit-tests head `ca07449` mati di infrastruktur (60 classMethod Robolectric, §8.2). Re-run failed jobs tidak bisa dipicu koordinator (PAT 403 Actions: Read saja; MCP GitHub tanpa tool rerun). | Owner / seseorang dengan akses Actions: Write me-re-run run 46906723158 (failed jobs saja). Bukan perbaikan kode, bukan push baru. |
| Kamus v2 (G-4) | **DITAHAN.** Rilis bersamaan gateway + APK mensyaratkan (a) build gateway hijau — belum (H-01), dan (b) konfirmasi tidak ada APK lama pemakai v1 di lapangan — **tidak ada sumber data** (tidak ada telemetri instalasi yang dapat diakses agen). | Keputusan rilis tetap di tangan owner setelah H-01 hijau. |
| L-01 | Gate consent pola call-site, bukan choke point (bypass `RegionsRoute.onOpenWeather`, jinak hari ini). | Jadikan `navigateToStudio` choke point. |
| L-02 | Consent satu boolean global, bukan per-destinasi. | Consent per-destinasi + migrasi grant lama. |
| L-11 | Dropdown musim Football/F1 hardcoded 2023/2024/2025 — basi setiap Januari. | Hitung dari tahun berjalan atau ambil dari API. |
| L-12 / L-16 | `englishContentMarker` mengarahkan ke CORE-11 yang mati; CORE-11 tampil sebagai tool normal dan selalu gagal. | Hapus/ganti marker; tandai CORE-11 tidak tersedia / sembunyikan sampai pengganti translate terverifikasi. |
| L-13 | Nama bulan hardcoded Bahasa Indonesia bahkan dalam mode EN + 0 ApiCache di lookup discovery yang stabil/berulang. | `DateTimeFormatter` dengan `Locale` benar; catat keputusan cache per-fungsi discovery. |
| L-15 | Sisa DESIGN-SYSTEM §11: `contentType` 0 di 4 layar; shortcut "Semua 191 Alat" tidak ditemukan di HomeScreen; string hardcoded studio tersisa (`KeyVaultScreen.kt:379` dkk.); FilterChip tanpa `heightIn` (tetapi `minimumInteractiveComponentSize` sudah memenuhi touch-target — dokumen perlu dikoreksi, bukan kode). | Kerjakan butir terbuka; koreksi §11 soal FilterChip. |
| A5-B23 | `queue.json` tetap source of truth antrean (bukan Room) — risiko korupsi dimitigasi (tulis atomik `.part` + rename, baca fail-safe, backup `.bak` Fase 17). | Tunda dengan aman; bila pindah ke Room butuh ADR + desain migrasi. |
| A5-B29 | Resumable/multipart penuh belum ada (didokumentasikan jujur di `CloudUploader.kt:22-29`); unggahan besar di jaringan buruk gagal total lalu mulai dari nol. | R-25 Gelombang 4, fase pasca-rilis. |
| I-01…I-10 | Informational Fase 16: parse ulang installId di idempotensi gateway, race KV, `keyProviderForTest` publik, `UploadWorker` fallback instance kedua, `ProviderChain.kindOf` 3 level, `ApiCache.putRaw` salinan 2×, KSP NPE (noise non-fatal), `JobQueueAndManagerTest` flaky (pre-existing), `HostThrottle.dayStart` UTC vs "hari kalender", Sunrise zona perangkat vs zona lokasi. | Terima / perbaiki seperlunya di fase pasca-rilis. |

### 10.3 Terbuka — butuh keputusan owner (agen dilarang memutuskan)

| Keputusan | Status | Dampak bila tidak diputuskan |
|---|---|---|
| **K2** — kunci API berbayar P2 (berita, kualitas udara, dsb.) | MENUNGGU (belum ditanyakan) | P2 tetap ditahan; tidak ada tool P2 baru |
| **K5** — komponen peta (A-13, A-12 versi peta) | MENUNGGU (belum ditanyakan) | A-13 / A-12-map tetap ditahan |
| **Geocoding** — langganan Open-Meteo Standard $29/bulan (1 juta panggilan, lisensi komersial; harga dicek live dari halaman pricing resmi) / ganti provider / self-host | **DITUNDA** owner 2026-12-02 11:15 WIB ("biarkan seperti sekarang") | Gateway default `geocoding-api.open-meteo.com` tetap dipakai — gratis, non-komersial, **belum berlisensi** untuk pemakaian komersial HariMu |
| **E-15 translate** — langkah (A) set `TRANSLATE_API_KEY` + pindah `TRANSLATE_BASE_URL` ke `de.libretranslate.com` | **DITUNDA** owner 2026-12-02 08:13 WIB ("Tunda dulu, translate tetap mati") | Translate tetap mati; pengganti tanpa-key boleh diverifikasi fase berikutnya, jangan aktifkan fallback langsung tanpa keputusan baru |
| **H-01** — perbaiki konfigurasi Workers Builds | MENUNGGU (ditanyakan 2026-12-02 15:11 WIB) | Gateway tetap menjalankan kode lama; kamus v2 tetap ditahan |
| **Rotasi token GitHub** | DIBATALKAN owner 2026-12-02 ("biarin aja token itu, kamu gunakan saja terus") | Token tetap dipakai untuk baca log CI; jangan rotasi tanpa perintah baru |

### 10.4 Sudah diputuskan owner (tercatat, jangan dibuka ulang tanpa perintah)

- **K1 — YA, KOMERSIAL** (2026-12-01 11:24 WIB) → E-16 + B-06 tetap ditahan; cuaca tetap lewat gateway.
- **K3 — YA, UJI POST DIIZINKAN** (2026-12-01 11:25 WIB) → E-15 bisa diuji di Fase 13 (hasil: DIBLOKIR, lihat §10.3).
- **K4 — D, TERAPKAN LIRIK APA ADANYA** (2026-12-01 20:12 WIB) → A-02 + E-12 diizinkan, risiko diterima sadar, syarat H-08 berlaku.

---

## 11. Recommendations

Urutan prioritas (yang pertama memblokir semua yang lain):

1. **Perbaiki H-01 sekarang juga** (butuh persetujuan owner): PATCH konfigurasi Workers Builds (root directory `backend/ai-gateway` + build command `npm ci`), verifikasi build hijau, ulangi probe live (`/v1/translate` 501 tanpa potong kuota; kamus `dict:v2:`). Sampai ini hijau, **jangan klaim perbaikan gateway apa pun sebagai "live"** — dan jangan rilis kamus v2.
2. **Re-run workflow unit-tests** (run 46906723158, failed jobs saja) oleh pemilik/akses Actions: Write — agar angka `TOTAL=606` tercatat bersih dari log, bukan hanya disimpulkan dari BUILD SUCCESSFUL android-ci.
3. **Jalankan `--write-locks` + commit `app/gradle.lockfile`** (lewat CI atau lokal setelah persetujuan Gradle) — menutup utang reproduktibilitas yang jatuh tempo sejak Fase 10.
4. **Push manual `.github/workflows/android-ci.yml`** oleh owner (step check-secrets + 2 step keystore lokal) — lalu verifikasi step check-secrets muncul di run CI berikutnya.
5. **Putuskan kamus v2 (G-4)** setelah H-01 hijau — termasuk cara mengonfirmasi tidak ada APK lama v1 di lapangan (telemetri instalasi tidak tersedia bagi agen; pemilik yang punya akses).
6. **Tanyakan K2 dan K5** (belum pernah ditanyakan) — keduanya menahan seluruh P2 dan semua fitur peta.
7. **Verifikasi pengganti translate tanpa-key** (bukan mengaktifkan) — MyMemory tidak terjangkau dari VM Fase 13 (belum terbukti down); kandidat lain perlu probe live sebelum diusulkan.
8. **Perbaiki L-01/L-02 (consent):** jadikan `navigateToStudio` choke point; consent per-destinasi dengan migrasi grant lama — menutup pola rapuh sebelum tool baru menambah call site.
9. **Bereskan L-11–L-16 + §11 design-system** (musim dinamis, marker CORE-11, bulan per-locale, `contentType`, shortcut katalog, string studio) — polish yang murah dan terlihat pengguna.
10. **Jadwalkan A-02/E-12 (lirik, K4 = D)** lewat keputusan gelombang Agent 0 — dengan syarat H-08 ditegakkan sejak baris pertama (atribusi, tanpa simpan ke berkas output, tanpa redistribusi).
11. **Fase pasca-rilis:** A5-B23 (Room untuk antrean, butuh ADR), A5-B29 (resumable/multipart R-25), I-01/I-02 (idempotensi gateway: teruskan installId terverifikasi; penanda in-flight), dan peninjauan ulang `JobQueueAndManagerTest` flaky (I-08).
12. **Jaga disiplin yang terbukti bekerja:** verifikasi dari kode/log (bukan dari klaim dokumen), hitung ulang total test dari XML/log, jangan pernah melemahkan test untuk hijau, jangan force-push, jangan commit secret, dan laporkan caveat dengan jujur — termasuk kegagalan infrastruktur yang bukan kegagalan kode.

---

## 12. Final Status

**Vonis: TIDAK DINYATAKAN SELESAI PENUH — tetapi substansi proyek HIJAU.**

Yang **selesai dan terverifikasi**:

- Investigasi penuh: katalog 3.647 unik, 122 API terverifikasi, 89 proposal, 29 bug diaudit, 14 ADR + 16 kontrak.
- Implementasi penuh: 9 tool baru (191 tool), fondasi HarimuHttp + Room v6 + fallback + WorkManager + idempotensi, B-01/G-04/G-05, U-01–U-05, hardening keamanan S-1/S-6/S-7, dan 11 perbaikan Fase 17.
- Perbaikan penuh: register bug Fase 5 (kecuali yang ditahan dengan alasan), F1–F7, 7 kegagalan test Fase 17 (tiga putaran perbaikan, semuanya dengan bukti).
- Pengujian: suite tumbuh 450 → 505 → 518 → 530 → 544 → 552 → 558 → 579 → 606 `@Test` (dihitung di disk) + 22 instrumented, 0 `@Ignore`; **android-ci head `ca07449` SUCCESS penuh** (BUILD SUCCESSFUL 19m 16s, 0 FAILED, ktlint lolos, lint jalan, instrumented hijau, gateway vitest 51/51).
- Dokumentasi: seluruh dokumen fase 0–18 + `DECISIONS.md` butir 32–37 + katalog/SKILL.md/DESIGN-SYSTEM.md/LICENSES.md yang disinkronkan dengan kode.

Yang **masih terbuka dan menghalangi pernyataan "selesai"**:

1. **H-01 — deploy gateway patah** (9 head berturut-turut). Kode gateway Fase 7B–13 belum hidup di produksi. Perbaikan butuh persetujuan owner.
2. **Dependency locking sebagian** (0 `.lockfile`).
3. **Check-secrets belum hidup di CI** (butuh push manual owner).
4. **Kamus v2 ditahan (G-4)** sampai H-01 hijau + keputusan owner.
5. **TOTAL=606 belum tercatat bersih dari log** (re-run unit-tests terbuka untuk owner).
6. **K2/K5 belum diputuskan; geocoding + E-15 ditunda owner.**

Proyek ini membuat HariMu **secara substansial lebih baik** — sesuai direktif akhir Big Task ("Prefer a small number of excellent, reliable, useful and well-integrated features over a large number of unreliable API wrappers") — tetapi laporan ini **tidak mendeklarasikan penyelesaian** selama H-01 masih terbuka. Begitu H-01 hijau, lockfile ter-commit, check-secrets hidup di CI, dan re-run unit-tests mencatat 606/606 bersih, proyek ini layak dinyatakan selesai — dengan kamus v2 dan keputusan K2/K5 sebagai tindak lanjut pemilik.

---

*Dokumen ini disusun Agent 18 dari dokumen fase 0–17, `docs/DECISIONS.md`, `SKILL.md`, dan hitung ulang langsung dari kode pada 2026-12-02. Angka test yang dikutip adalah yang terverifikasi koordinator dari XML/log CI; caveat dicatat di tempatnya masing-masing (§8). Remote HEAD: `ca07449`.*
