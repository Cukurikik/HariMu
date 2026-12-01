# FASE 11 — SECURITY & PRIVACY — IMPLEMENTATION

**Tanggal:** 2026-12-01 · **Agen:** Agent 11 (Security Engineer) · **Status: SELESAI & TERVERIFIKASI**

**Ringkasan satu baris:** 7/7 serahan Fase 6 (S-1…S-7) diputuskan dan dikerjakan; A5-B04 ditutup; 2 celah consent + 1 bypass OAuth diperbaiki; K4 diputuskan pemilik (D); tidak ada tool baru; registry tetap 191.

## 1. Angka verifikasi (final)

| Pemeriksaan | Hasil | Baseline Fase 10 |
|---|---|---|
| Full suite `:app:testDebugUnitTest` | **TOTAL=552, FAILURES=0, ERRORS=0, SKIPPED=0** (69 file XML, dihitung ulang dari `app/build/test-results/testDebugUnitTest/` segera setelah run) — BUILD SUCCESSFUL 34m 57s, log `11-full-tests.txt` | 544 test / 67 XML |
| ktlint (11 file Fase 11) | **0 pelanggaran** (log `11-ktlint2.txt`) | 0 |
| `:app:lintDebug` | **0 error, 322 warning, 10 hint** (dihitung dari `lint-results-debug.xml`) — BUILD SUCCESSFUL 7m 20s, log `11-lint.txt` | 0/322/10 |
| `:app:assembleDebug` | **BUILD SUCCESSFUL** 3m 5s, APK **178.973.744 B**, log `11-assemble.txt` | 181.250.925 B |
| `scripts/check-secrets.sh` | **exit 0** (bersih); kontrol negatif membuktikan pola `sk-…` tertangkap | — (baru) |
| Instrumented test | **Tidak dijalankan lokal** (tanpa emulator/KVM) → CI/Fase 13 | sama |

Catatan APK: 178.973.744 B vs 181.250.925 B Fase 10 (−2.277.181 B). Integritas diperiksa: 21 dex, `.so` per ABI 17/7/7/17 (selisih 1 per ABI vs eksperimen SQLCipher = persis `libsqlcipher.so` yang sudah di-revert; 0 referensi sqlcipher di APK), 439 entri `res`, 144 `assets`, `AndroidManifest.xml` + `resources.arsc` lengkap. Penurunan ukuran adalah variansi build inkremental, bukan penghapusan komponen — tidak ada dependensi yang dihapus Fase 11.

## 2. Tabel item

### 2.1 Keputusan S-1…S-7

| # | Item | Keputusan | Bukti / file |
|---|---|---|---|
| S-1 | Token instal → SecretBox (A5-B04) | **DITERAPKAN — A5-B04 DITUTUP** | `SettingsRepository.kt` — kunci baru `ai_install_token_sealed` (`sb1:…`, AES-256-GCM + Keystore); migrasi sekali jalan dari plaintext (baca pertama menyegel + menghapus kunci lama, token tetap dikembalikan sekali); unseal gagal → `""` (install ulang otomatis); seal gagal → fallback plaintext sekali (dimigrasikan saat baca berikutnya). `AiClient` tidak berubah. Test: `AiTokenSecretBoxTest` (4 test). |
| S-2 | SQLCipher untuk Room | **DITOLAK dengan alasan terukur** | Eksperimen: tambah `net.zetetic:android-database-sqlcipher:4.5.4` (rilis terbaru, terverifikasi dari Maven Central) sementara → APK 181.250.925 → 192.461.525 B (**+11.210.600 B, +6,2%** universal; per-ABI +2,1–4,0 MB). Dependensi di-revert (`git checkout`). Alasan: perlindungan parsial (berkas output tool tetap plaintext), secret sensitif sudah tersegel via SecretBox, storage privat sudah tersandbox di perangkat non-root. Revisit bila berkas output masuk vault terenkripsi. |
| S-3 | Certificate pinning gateway | **DITOLAK dengan alasan terukur** | Cloudflare merotasi sertifikat tanpa pemberitahuan — pin basi mematikan SEMUA tool cloud. Tanpa bukti MITM. Mitigasi yang ada: HTTPS + validasi sistem, token instal dapat dicabut (TTL 30 hari), rate limit 30/menit + kuota harian 20 per instal di Worker. |
| S-4 | K4 hak cipta lirik | **DIPUTUSKAN PEMILIK — D** (2026-12-01 20:12 WIB) | Rekomendasi Fase 11 adalah A; pemilik memilih D dengan sadar. A-02/E-12 kini DIIZINKAN, penjadwalan oleh Agent 0 / fase berikutnya — **bukan Fase 11**. Syarat H-08 tetap berlaku. Detail lengkap di `11-SECURITY-REVIEW.md` §6; keputusan tercatat di `00-OWNER-DECISIONS.md` (K4). |
| S-5 | Guard C-06 (K1 komersial) | **DITEGAKKAN** | 0 kode Open-Meteo langsung di `app/src/main`; E-16/B-06 tidak diimplementasikan; guard otomatis di `scripts/check-secrets.sh`; baris C-06 di `06-INTEGRATION-CONTRACTS.md` diperbarui (K1 diputuskan). Tindak lanjut: default `GEOCODE_BASE_URL` gateway memakai `geocoding-api.open-meteo.com` — konfigurasi server, perlu verifikasi lisensi komersial (lihat §6). |
| S-6 | Consent ke direct REST tools | **DITERAPKAN** | Doktrin baru di `ToolModels.kt`: consent wajib bila tool mengirim data pengguna ke provider mana pun. CORE-17/19/20 kini wajib consent + `consentDestination` (wikipedia.org / api.sunrise-sunset.org / world.openfoodfacts.org); CORE-18 opt-out eksplisit (tanpa data). Dialog menampilkan destinasi sebenarnya; kartu gateway tidak tampil untuk tool langsung. Test: `SecurityConsentPolicyTest` (4 test). |
| S-7 | CI guard pola kunci | **DITERAPKAN (skrip); pemasangan CI oleh Agent 17** | `scripts/check-secrets.sh` — 4 pemeriksaan: pola secret, bypass sertifikat, host terlarang (`api.open-meteo.com`), literal endpoint cleartext `http://` (dengan allowlist URI namespace XML + validasi localhost). Lolos di kode saat ini (exit 0). |

### 2.2 Perbaikan lain

| Item | Root cause (file:line) | Perbaikan |
|---|---|---|
| Bypass validasi OAuth `state` | `CloudConnectionsCard.kt:125` (lama): pemeriksaan dilewati bila salah satu state kosong — callback tanpa state bisa menukar kode tanpa verifikasi CSRF | Fungsi murni baru `OAuthPkce.isStateValid()` — valid hanya bila keduanya tidak kosong DAN sama; `exchangeCode` memakainya. Test di `SecurityConsentPolicyTest` (5 kasus). |
| String peringatan HTTP ID tidak menjelaskan risiko | `strings.xml:832` (lama): "Peringatan HTTP REST" vs EN "HTTPS is recommended for custom REST endpoints." | ID menjadi "Disarankan HTTPS untuk endpoint REST kustom." |
| Body dialog consent ID terlalu samar | `strings.xml:608` (lama): "Setujui unggahan ke cloud?" vs EN yang menyebut gateway Cloudflare | ID menjadi "Prompt atau berkas pilihan Anda akan dikirim ke gateway AI Cloudflare yang Anda konfigurasikan." + string baru `upload_consent_body_direct` (ID/EN) untuk tool langsung. |

### 2.3 Diverifikasi bersih (tanpa perubahan)

0 `TrustManager`/`HostnameVerifier`; 0 secret hardcoded (main/test/gateway); 0 WebView; 0 `Log.` di `AiClient`; logging merahasiakan header + tanpa query string (debug-only); batas respons 2 MB; cache 1 MB/entri + 50 MB LRU; parser XML hardened (XXE); retry GET-only maks 2× + `Retry-After`; throttle per host; backup `.omni` tanpa token; tidak ada izin baru; tidak ada perubahan registrasi ToolRegistry (191 tool); tidak ada tool baru; tidak ada perubahan `.github/workflows/*`; tidak ada kontrak dormant yang disentuh.

## 3. Test baru

| File | Test | Yang dibuktikan |
|---|---|---|
| `AiTokenSecretBoxTest.kt` (Robolectric, pola B12) | `saveAiToken_tersegel_dibuktikanDenganGantiKunci` | Nilai tersimpan tersegel: ganti kunci → baca gagal (`""`); kunci benar → terbaca lagi |
| | `aiToken_memigrasiPlaintextLama_sekaliJalan` | Fallback plaintext terbaca tanpa kunci → baca pertama dengan kunci pulih memigrasi → setelah migrasi, kunci salah membuat baca gagal, kunci benar membaca lagi |
| | `aiToken_unsealGagal_mengembalikanKosong` | Kunci master berganti → `""` + expires tetap |
| | `clearAiToken_menghapusTersegel` | Clear → `""` to 0 |
| `SecurityConsentPolicyTest.kt` (JUnit biasa) | `directToolsYangMengirimDataPengguna_wajibConsent_denganDestinasiJujur` | CORE-17/19/20 wajib consent + destinasi benar |
| | `directToolsTanpaDataPengguna_bolehOptOut` | CORE-18/21, NUS-13, CORE-22/23 opt-out |
| | `tidakAdaTool_denganDestinasi_tanpaConsent` | Invarian global: destinasi ⇒ wajib consent (191 tool) |
| | `oAuthState_hanyaValid_bilaKeduanyaTidakKosongDanSama` | 5 kasus `isStateValid` |

## 4. File diubah / dibuat (Fase 11)

**Diubah (9):** `core/data/SettingsRepository.kt` (S-1); `core/toolapi/ToolModels.kt` (doktrin S-6 + `consentDestination`); `feature/tools/DiscoveryTools.kt` (CORE-17/18/19/20); `feature/tools/CoreAndVideoTools.kt` (param `requiresUploadConsent` di `DedicatedTool`); `feature/toolscreen/ToolWorkspaceSections.kt` (dialog `directDestination` + guard kartu gateway); `feature/toolscreen/ToolScreen.kt` (teruskan destinasi); `core/cloud/OAuthPkce.kt` (`isStateValid`); `feature/settings/CloudConnectionsCard.kt` (pakai `isStateValid`); `res/values/strings.xml` + `res/values-en/strings.xml` (3 string).

**Dibuat (5):** `app/src/test/.../AiTokenSecretBoxTest.kt`; `app/src/test/.../SecurityConsentPolicyTest.kt`; `scripts/check-secrets.sh`; `docs/public-api-expansion/11-SECURITY-REVIEW.md`; `docs/public-api-expansion/11-PRIVACY-REVIEW.md`.

**Diperbarui (2):** `docs/public-api-expansion/06-INTEGRATION-CONTRACTS.md` (baris C-06 E-16 + Lirik); `docs/public-api-expansion/00-OWNER-DECISIONS.md` (K4 — oleh koordinator/parent, bukan Agent 11).

**Tidak disentuh Fase 11:** `ToolRegistry.kt` (modifikasi vs HEAD lama adalah kumulatif Fase 7B/7C), `.github/workflows/*` (modifikasi vs HEAD lama adalah keystore step Fase 7A), gateway, Kamus v2 (G-4), P2, E-14, E-09, A-15/A-16/A-17, kontrak dormant.

## 5. Penyimpangan & insiden (jujur)

1. **Full suite run 1 terbunuh SIGTERM** (runtime restart, ~4 menit, tanpa hasil) — proxy ikut mati; proxy dihidupkan ulang via supervisor loop, /tmp bersih (0%), run 2 selesai BUILD SUCCESSFUL 34m 57s.
2. **Test migrasi token flaky pada run bertarget pertama** (21 test, 1 gagal): asersi berbasis baca berkas DataStore mentah gagal karena tulis DataStore di Robolectric kadang belum mendarat di berkas saat dibaca (balapan yang sama dengan A9-B02). Perbaikan BUKAN melemahkan test: pembuktian diubah menjadi **key-switch** (ganti kunci → baca gagal membuktikan nilai tersegel secara kriptografis, lebih kuat dari memeriksa prefix `sb1:` di berkas). Setelah perbaikan, 21/21 hijau; full suite 552/552 hijau.
3. **ktlint awal 4 pelanggaran** (`spacing-between-declarations-with-comments` pada komentar baru) — diperbaiki dengan `ktlint --format` (hanya baris kosong), lalu 0 pelanggaran. Format dilakukan saat full suite berjalan; perubahan hanya whitespace.
4. **SQLCipher diukur dengan APK debug universal** — angka per-perangkat (AAB split) adalah estimasi dari ukuran `.so` per ABI, bukan pengukuran AAB langsung.
5. **Dialog consent tool langsung lama** (NUS-01..12, CORE-15/16) masih menampilkan host gateway — kondisi pra-Fase-7, dicatat sebagai serahan Fase 12, bukan diperbaiki di sini.

## 6. Serahan ke Fase 12

1. **K4 DIPUTUSKAN D** (2026-12-01 20:12 WIB): A-02/E-12 diizinkan; penjadwalan implementasi oleh Agent 0 / fase berikutnya. Syarat minimum H-08 wajib saat implementasi: atribusi provider + judul + artis di setiap tampilan; lirik tidak pernah disimpan ke berkas output; tanpa redistribusi. Risiko takedown/klaim penerbit diterima pemilik.
2. **`requiresUploadConsent` default-true + doktrin S-6** masih menunggu Agent 14 mencatat di `docs/DECISIONS.md` (sejak Fase 7B).
3. **Kamus v2 tetap DITAHAN** (G-4, Agent 17 memastikan tidak ada APK lama sebelum rilis).
4. **K2/K5 masih menunggu** (K2 terkait opsi Musixmatch bila pemilik menginginkannya kelak).
5. **A-15/A-16/A-17** menunggu Agent 0 (keputusan gelombang).
6. **A5-B23 → Fase 15; A5-B29 → Fase 15; idempotensi POST `AiClient` → Fase 13** (serahan Fase 10).
7. **Label destinasi dialog consent untuk tool langsung lama** (NUS-01..12, CORE-15/16) — isi `consentDestination` per tool (lihat Privacy Review §6).
8. **Tindak lanjut K1:** verifikasi lisensi komersial default `GEOCODE_BASE_URL` gateway (`geocoding-api.open-meteo.com`, `backend/ai-gateway/src/providers/geocoding.ts:32`) atau ganti defaultnya.
9. **Agent 17 (Fase 17):** pasang `scripts/check-secrets.sh` ke CI.
10. **Fase 13:** uji POST ber-auth gateway + E-15 (K3 diizinkan); uji migrasi Room v6; instrumented test.
11. **Keterbatasan audit:** tanpa uji perangkat/emulator; gateway tidak diubah (hanya baca kode); SQLCipher ditolak berdasarkan APK debug universal.

## 7. Skills & konflik

Skills repo yang dibaca dan diterapkan sebelum kode: root `harimu-android-dev`, `android-testing`, `api-and-interface-design`, `antislop` (mode `during`, non-interactive default — diumumkan sebelum edit pertama). `api-endpoint-creator` tidak pernah dipakai. **Tidak ada konflik skill-vs-dokumen** yang ditemukan di fase ini. Catatan: `api-and-interface-design` mencontohkan Retrofit/Hilt/UseCase (tidak ada di repo ini) — tidak relevan karena Fase 11 tidak menambah endpoint baru; `android-testing` menganjurkan `runTest`/`kotlinx-coroutines-test` (tidak ada di repo) — test memakai Robolectric + `runBlocking` mengikuti pola B12/Phase7 yang sudah terbukti.
