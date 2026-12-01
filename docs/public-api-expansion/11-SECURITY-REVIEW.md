# FASE 11 — SECURITY REVIEW

**Tanggal:** 2026-12-01 · **Agen:** Agent 11 (Security Engineer) · **Ruang lingkup:** semua integrasi API baru dan yang diubah di Fase 7–10 (termasuk gateway AI + `HarimuHttp` + cache + fallback + WorkManager UploadQueue + diagnostik F-11).

**Ringkasan satu baris:** 7 dari 7 serahan Fase 6 (S-1…S-7) diputuskan dan dikerjakan; 1 bug HIGH ditutup (A5-B04), 2 celah consent ditutup (S-6), 1 bypass OAuth ditutup, 1 guard CI ditambahkan; tidak ada secret hardcoded, tidak ada bypass sertifikat, tidak ada tool baru.

## 1. Keputusan S-1…S-7

| # | Keputusan | Status | Bukti |
|---|---|---|---|
| S-1 | Token instal → SecretBox | **DITERAPKAN** | `SettingsRepository.kt` — kunci baru `ai_install_token_sealed` (`sb1:…`); migrasi sekali jalan dari plaintext; test `AiTokenSecretBoxTest` (4 test). A5-B04 DITUTUP. |
| S-2 | SQLCipher untuk Room | **DITOLAK dengan alasan terukur** | Eksperimen build: APK 181.250.925 → 192.461.525 B (**+11.210.600 B, +6,2%** universal; per-ABI +2,1–4,0 MB: `libsqlcipher.so` arm64 3,6 MB / armeabi 2,2 MB / x86 3,5 MB / x86_64 4,0 MB). Perlindungan parsial (berkas output tool tetap plaintext), secret sensitif sudah tersegel via SecretBox, storage privat sudah tersandbox di perangkat non-root. Revisit bila berkas output masuk vault terenkripsi. |
| S-3 | Certificate pinning gateway | **DITOLAK dengan alasan terukur** | Cloudflare merotasi sertifikat tanpa pemberitahuan — pin basi akan mematikan SEMUA tool cloud sekaligus (gateway adalah satu-satunya jalur CORE-11/12). Tidak ada bukti MITM. Mitigasi yang sudah ada: HTTPS + validasi sistem, token instal yang dapat dicabut (TTL 30 hari), rate limit 30/menit + kuota harian 20 per instal di sisi Worker. |
| S-4 | K4 hak cipta lirik | **DIPUTUSKAN — D** (§6) | Rekomendasi Fase 11 adalah A (jangan implementasikan); pemilik memilih D dengan sadar, 2026-12-01 20:12 WIB. A-02/E-12 kini diizinkan, penjadwalan oleh Agent 0 / fase berikutnya — BUKAN Fase 11. |
| S-5 | Guard C-06 (K1 komersial) | **DITEGAKKAN** | 0 kode Open-Meteo langsung di `app/src/main`; E-16/B-06 tidak diimplementasikan; guard otomatis di `scripts/check-secrets.sh` (gagal bila `api.open-meteo.com` muncul di `app/src/main`); baris C-06 diperbarui (K1 diputuskan). Tindak lanjut: default `GEOCODE_BASE_URL` gateway memakai `geocoding-api.open-meteo.com` — konfigurasi server, di luar cakupan guard; pemilik perlu memverifikasi lisensinya untuk pemakaian komersial atau mengganti defaultnya (§7). |
| S-6 | Consent ke direct REST tools | **DITERAPKAN** | Kebijakan baru: consent wajib untuk tool yang mengirim data pengguna ke provider mana pun (bukan hanya gateway). CORE-17/19/20 kini wajib consent + dialog menampilkan destinasi sebenarnya; CORE-18 opt-out eksplisit (tanpa data). Test `SecurityConsentPolicyTest`. |
| S-7 | CI guard pola kunci | **DITERAPKAN (skrip), pemasangan CI oleh Agent 17** | `scripts/check-secrets.sh` — 4 pemeriksaan (pola secret, bypass sertifikat, host terlarang, cleartext). Lolos di kode saat ini (exit 0); kontrol negatif membuktikan pola `sk-…` tertangkap. |

## 2. Metode audit

- Baca kode semua integrasi Fase 7–10: `core/network/` (HarimuHttp, ProviderChain, ApiCache, NetworkPolicy), `core/ai/AiClient.kt`, `core/data/SettingsRepository.kt` + `AppDatabase.kt`, `core/cloud/` (OAuthPkce, CloudCredentialStore, CloudModels), `core/security/SecretBox.kt`, `feature/tools/DiscoveryTools.kt` + `NusantaraTools.kt`, `feature/toolscreen/` (validator + dialog consent), `feature/settings/` (CloudConnectionsCard, ApiDiagnosticsCard, SettingsScreen), `backend/ai-gateway/src/`.
- Grep pola: `TrustManager|HostnameVerifier`, secret literal (`sk-…`, `AKIA…`, `ghp_…`, `api_key = "…"`, `BEGIN PRIVATE KEY`), `Log.` di jalur token, `http://` cleartext, `WebView`, `console.log` gateway, `open-meteo`.
- Verifikasi live (hanya baca): metadata Maven Central untuk SQLCipher (rilis terbaru **4.5.4**); riset web untuk K4 (Lyrics.ovh, azharimm, Musixmatch, Genius).
- Setiap perbaikan dibuktikan dulu masalahnya (lihat §3) dan diberi regression test.

## 3. Temuan audit dan perbaikan

### 3.1 Kredensial & penyimpanan token

| Temuan | Bukti (file:line) | Tindakan |
|---|---|---|
| **A5-B04 — token instal plaintext di DataStore** (HIGH) | `SettingsRepository.kt:49` (`AI_TOKEN`), `aiToken()/saveAiToken()` menulis mentah; `AiClient.kt:237,257,266` | **DITUTUP (S-1).** Token kini disegel SecretBox (AES-256-GCM, kunci master AndroidKeyStore, prefix `sb1:`) di kunci `ai_install_token_sealed`. Migrasi sekali jalan: pembacaan pertama menyegel nilai legacy, menghapus kunci lama, dan tetap mengembalikan token — instalasi lama tidak perlu install ulang. Bila unseal gagal (Keystore di-reset / data rusak) kembalikan `""` agar `AiClient.ensureToken()` install ulang otomatis. Bila seal gagal (Keystore tidak tersedia), fallback plaintext sekali — pembacaan berikutnya memigrasikannya. `AiClient` tidak berubah (akses hanya lewat `aiToken()/saveAiToken()/clearAiToken()`); `SettingsScreen.kt:457` hanya memakai boolean `isNotBlank()`. |
| Kredensial cloud (S3/R2, Drive, Dropbox) | `CloudCredentialStore.kt` — seluruh `CloudConfig` JSON disegel SecretBox; tulis atomik (temp + rename) | Bersih — tidak diubah. |
| Tidak ada secret hardcoded | Grep pola secret di `app/src/main`, `app/src/test`, `backend/ai-gateway/src` = 0 | Bersih. Guard otomatis ditambahkan (S-7). |
| Token tidak bocor ke backup | `BackupEngine.kt` — `.omni` hanya berisi `manifest.json`/`settings.json`/`favorites.json`/history; `AppSettings` tidak punya field token; `applyImported` tidak menyalin `aiUploadConsent` (diasert test) | Bersih. |

### 3.2 OAuth

| Temuan | Bukti | Tindakan |
|---|---|---|
| **Bypass validasi `state`: pemeriksaan dilewati bila salah satu state kosong** | `CloudConnectionsCard.kt:125` (lama): `if (expectedState.isNotBlank() && PendingOAuth.state.isNotBlank() && expectedState != PendingOAuth.state)` — callback tanpa state (atau state yang hilang di sisi aplikasi) bisa menukar kode tanpa verifikasi CSRF | **DIPERBAIKI.** Fungsi murni baru `OAuthPkce.isStateValid(expected, pending)` — valid hanya bila keduanya tidak kosong DAN sama; `exchangeCode` kini memakai fungsi ini. Regression test di `SecurityConsentPolicyTest` (5 kasus). PKCE sendiri benar: `challengeS256` (SHA-256), verifier 48 byte acak, `state` 16 byte acak; scope minimal (`drive.file`, `files.content.write/read`); refresh token tersimpan terenkripsi. |

### 3.3 Jaringan, HTTPS, sertifikat

- **Bersih:** 0 `TrustManager`/`HostnameVerifier`/`X509TrustManager` di main; tidak ada `sslSocketFactory` kustom; `network_security_config.xml` melarang cleartext global kecuali localhost/10.0.2.2/127.0.0.1 (config debug terpisah); tidak ada WebView di main.
- **Cleartext yang diizinkan secara eksplisit:** `CloudModels.validationError` mengizinkan `http://` untuk S3/R2 dan Custom REST (pengguna memasukkan endpoint sendiri) — tetapi UI menampilkan peringatan (`CloudConnectionsCard.kt:510`) dan network security config tetap memblokir cleartext non-lokal saat runtime. **Perbaikan kecil:** string ID `cloud_rest_http_warning` tadinya hanya "Peringatan HTTP REST" (tanpa penjelasan risiko) sementara versi EN lengkap — kini ID: "Disarankan HTTPS untuk endpoint REST kustom."
- **Validasi URL gateway:** `AiClient.kt:216` menolak URL gateway non-https kecuali `http://10.0.2.2` (emulator); `SettingsScreen.kt:97` validasi yang sama untuk input pengguna.
- **Pinning:** ditolak, lihat S-3 di §1.

### 3.4 Logging & data sensitif di log

- **Bersih (sesuai kontrak C-14):** 0 `Log.` di `AiClient.kt`; `RedactedLoggingInterceptor` hanya mencatat method + host + path + status + durasi — tanpa query string, tanpa header, debug-only (`BuildConfig.DEBUG`); token dikirim sebagai header `Authorization: Bearer`, tidak pernah di URL; 0 `console.log` di `backend/ai-gateway/src`; diagnostik API (`ApiDiagnosticsCard`) tidak menampilkan token.
- Kontrak C-14 dipatuhi: tidak ada body berisi input pengguna, URL berparameter sensitif, isi `queue.json`/`credentials.bin`, atau isi penuh respons di log.

### 3.5 Injeksi, respons malformed, DoS

- **XXE:** `ConverterEngine` mengatur 4 fitur hardening XML; `EbookEngine` mengatur `disallow-doctype-decl` (sendirian sudah memblokir XXE). Bersih.
- **Respons malformed:** `HarimuHttp` membatasi JSON maks 2 MB (`NetworkPolicy.MAX_JSON_BYTES`); `ApiCache` maks 1 MB/entri + 50 MB total dengan LRU `pruneIfNeeded()`; parser memakai `kotlinx.serialization` dengan `ignoreUnknownKeys` (field tak dikenal diabaikan, bukan crash). Bersih.
- **DoS / request berlebihan:** retry hanya GET, maks 2×, menghormati `Retry-After`; throttle per host (Nominatim/MusicBrainz 1/detik, OpenTDB 1/5 detik); timeout per profil operasi; tidak ada polling periodik (health tracking pasif). Bersih.
- **Rate limit sisi server:** gateway menegakkan 30/menit + kuota harian 20 per instal (`backend/ai-gateway/src/limits.ts`, `index.ts:131,157-183`). Bersih.

### 3.6 Izin & WebView

- **Tidak ada izin baru** di fase ini. Manifest hanya memakai izin yang sudah ada (internet, akses jaringan, notifikasi, dsb. — diverifikasi, tidak ada tambahan).
- **Tidak ada WebView** di `app/src/main` — permukaan serangan WebView (JS bridge, file access) tidak ada.

### 3.7 Provider pihak ketiga — kepercayaan

Semua provider langsung Fase 7–10 diverifikasi Fase 2 (status VERIFIED / VERIFIED_WITH_LIMITATIONS) dan tidak ada yang berubah di fase ini. Catatan kepercayaan:

| Provider | Data yang diterima | Risiko yang dicatat |
|---|---|---|
| Wikipedia, Open Trivia DB, USGS, sunrise-sunset.org, Open Food Facts, OpenLigaDB, Jolpica, Radio Browser | Kueri / koordinat / barcode / pilihan katalog (lihat Privacy Review §2) | Layanan komunitas tanpa SLA; fallback berlapis sudah ada (ProviderChain); tidak ada data kredensial yang dikirim |
| Frankfurter, Free Dictionary, Quran Cloud, Wiktionary, Currency-api, devapi.id, vanmason, Nominatim | Data fungsi yang sama seperti provider primernya | Sama seperti di atas; E-09 BigDataCloud sudah DITOLAK 7C (402 + IP diblokir) |
| AI Gateway (Cloudflare Worker) | Prompt + berkas pengguna (dengan consent) + token instal | Satu-satunya jalur CORE-11/12; token dapat dicabut server-side; rate limit + kuota per instal |

## 4. Hal yang diverifikasi bersih (tanpa perubahan)

1. 0 pola bypass sertifikat; 0 secret hardcoded; 0 WebView; 0 `Log.` di `AiClient`.
2. `ApiCache.deleteExpired()` sengaja tidak dipanggil — entri kedaluwarsa dipertahankan untuk penyajian luring (C-05 §5), bukan kebocoran.
3. `requiresUploadConsent` default `true` — semua tool existing (termasuk NUS-01..12, CORE-15/16) sudah meminta consent sebelum Fase 11.
4. Tidak ada perubahan registrasi ToolRegistry (tetap 191 tool), tidak ada tool baru, tidak ada perubahan `.github/workflows/*`, tidak ada kontrak dormant yang disentuh.

## 5. Keterbatasan audit

- **Tidak ada uji runtime di perangkat/emulator** (tanpa KVM di VM) — audit berbasis baca kode + grep + test unit Robolectric; instrumented test diserahkan ke CI/Fase 13.
- **Gateway tidak diubah** di fase ini — audit gateway sebatas baca kode (`index.ts`, `limits.ts`, provider `dictionary.ts`, `geocoding.ts`); uji POST ber-auth tetap dijadwalkan Fase 13 (K3 sudah diizinkan).
- **SQLCipher ditolak berdasarkan pengukuran APK debug universal** — pengukuran per-perangkat (AAB split) diperkirakan +2,1–4,0 MB dari ukuran `libsqlcipher.so` per ABI, bukan diukur langsung dari AAB.
- **Dialog consent untuk tool langsung lama** (NUS-01..12, CORE-15/16) masih menampilkan host gateway sebagai destinasi — kondisi pra-Fase-7, bukan diperkenalkan fase ini. Perbaikan label destinasi per tool lama diserahkan ke Fase 12 (lihat Privacy Review §6).

## 6. K4 — Rekomendasi hak cipta lirik (A-02 / E-12 / H-08)

**Status: DIPUTUSKAN — D (TERAPKAN APA ADANYA: azharimm primer, Lyrics.ovh fallback), 2026-12-01 20:12 WIB.** Rekomendasi Fase 11 adalah A (jangan implementasikan); pemilik memilih D dengan sadar setelah diberi tahu risikonya. **A-02/E-12 kini DIIZINKAN** — penjadwalan implementasi diserahkan ke keputusan gelombang Agent 0 / fase berikutnya, **BUKAN Fase 11** (Fase 11 tidak mengimplementasikan A-02/E-12). Syarat minimum H-08 tetap berlaku saat implementasi (lihat akhir §6).

**Risiko yang diterima pemilik:** lirik penuh tanpa lisensi di aplikasi komersial = risiko takedown / klaim penerbit; Lyrics.ovh terdokumentasi men-scrape lirik tanpa hak reproduksi; sumber data dan lisensi azharimm tidak terverifikasi.

### Fakta yang diverifikasi

1. **Lirik adalah karya berhak cipta yang terpisah dari rekaman**, dilisensikan oleh penerbit musik (bukan label). Menampilkan lirik penuh tanpa lisensi adalah pelanggaran hak reproduksi — atribusi saja tidak menyembuhkan (atribusi bukan lisensi).
2. **Lyrics.ovh** (`api.lyrics.ovh`, fallback E-12; VERIFIED 200 oleh Fase 2): proyek hobi satu maintainer, tanpa perusahaan di belakangnya, **men-scrape lirik tanpa memegang hak reproduksi**, tanpa lisensi yang diterbitkan, tanpa batas rate yang dipublikasikan. Sumber sekunder (FreeAPI.watch, Nov 2026; ByteTools, Agu 2026) sepakat: "baik untuk proyek pribadi, tetapi pemakaian komersial umumnya membutuhkan provider berlisensi seperti Musixmatch."
3. **azharimm** (`song-lyrics-api-azharimm.vercel.app`, kandidat primer A-02; VERIFIED 200+200 oleh Fase 2; 4 deployment saudaranya mati): sumber data dan lisensinya **tidak terverifikasi** — tidak ada dokumen lisensi yang ditemukan. Ketidakpastian ini saja sudah cukup untuk menahan di aplikasi komersial.
4. **K1 sudah diputuskan YA komersial (2026-12-01).** Argumen "untuk proyek pribadi tidak apa-apa" tidak berlaku lagi untuk HariMu.
5. **H-08** (Fase 3): lirik penuh tanpa atribusi/konteks adalah risiko hukum; penilaian Fase 11 adalah prasyarat rilis; lirik tidak boleh disimpan ke berkas output tanpa penanda sumber.

### Rekomendasi

| Opsi | Penilaian |
|---|---|
| **A. JANGAN implementasikan A-02/E-12 (disarankan)** | Risiko hukum nol, biaya nol. Lirik bukan fitur inti HariMu; tidak ada kewajiban untuk memilikinya. |
| B. Provider berlisensi (Musixmatch) | Jalur yang sah untuk lirik penuh komersial. Biaya: tier developer gratis 2.000 panggilan/hari (untuk pengembangan, bukan produksi komersial); paket komersial berbayar (sekitar $79/bulan menurut FreeAPI.watch, Nov 2026 — verifikasi harga saat memutuskan). Keputusan kunci berbayar ini terkait **K2** (kunci API berbayar) — perlu diputuskan bersama K2, bukan oleh agen. |
| C. Cuplikan saja via Genius | Genius sengaja hanya mengembalikan cuplikan karena tidak memegang hak lirik penuh. Bentuk ini jauh lebih aman, tetapi tetap butuh API key Genius (gratis, client access token) + atribusi + tanpa simpan ke berkas + tanpa cache panjang. Hanya bila pemilik menginginkan lirik dalam bentuk terbatas. |
| D. Terapkan A-02 apa adanya (azharimm/Lyrics.ovh) | **DIPILIH PEMILIK (D), 2026-12-01 20:12 WIB** — diterapkan apa adanya; risiko diterima pemilik (takedown / klaim penerbit, lihat di atas). Syarat minimum H-08 wajib saat implementasi. |

**Bila pemilik memilih B atau C di masa depan**, syarat minimum yang harus dipenuhi: atribusi provider + judul + artis di setiap tampilan; lirik tidak pernah disimpan ke berkas output (H-08); tidak ada cache selain TTL singkat; tidak ada redistribusi (tidak ada endpoint/dump yang mengekspos lirik); dan provider tercatat di Privacy Review.

## 7. Tindak lanjut (untuk pemilik / fase berikut)

1. **K4 DIPUTUSKAN D (2026-12-01 20:12 WIB)** — A-02/E-12 diizinkan, penjadwalan implementasi oleh Agent 0 / fase berikutnya; syarat H-08 wajib saat implementasi (atribusi provider + judul + artis; lirik tidak pernah disimpan ke berkas output; tanpa redistribusi).
2. **K1 follow-up:** default `GEOCODE_BASE_URL` gateway (`backend/ai-gateway/src/providers/geocoding.ts:32`) memakai `geocoding-api.open-meteo.com`. Verifikasi apakah lisensi Open-Meteo Geocoding mengizinkan pemakaian komersial; bila tidak, ganti default env gateway. (Bukan bagian dari guard S-7 — konfigurasi server.)
3. **K2** masih menunggu (kunci API berbayar P2; terkait opsi B di atas).
4. **Agent 17 (Fase 17):** pasang `scripts/check-secrets.sh` ke CI (workflow tidak boleh disentuh Fase 11).
5. **Agent 14 (Fase 14):** catat keputusan `requiresUploadConsent` default-true + perubahan doktrin S-6 ke `docs/DECISIONS.md` (masih menunggu sejak Fase 7B).
6. **Fase 12:** label destinasi dialog consent untuk tool langsung lama (NUS-01..12, CORE-15/16); lihat Privacy Review §6.
7. **Fase 13:** uji POST ber-auth gateway + E-15 (K3 sudah diizinkan); uji migrasi Room v6; idempotensi POST `AiClient` (serahan Fase 10).
