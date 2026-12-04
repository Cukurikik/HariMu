# G1-A — Implementasi Gelombang 1 (Quick Wins)

**Tanggal:** 2026-12-04
**Sumber:** `~/workspace/research_notes/harimu-feature-gaps/report.md` §2.1 (QW-1, QW-2, QW-3) + §4
**Status:** SELESAI di disk. **JANGAN push** — koordinator yang push (CI tindak lanjut a4d45ef masih merah; push ditahan).

## Ringkasan

| Metrik | Sebelum | Sesudah |
|---|---|---|
| Registry (`ToolRegistry.allTools`) | 191 tool | **194 tool** |
| Grup CORE | 24 | **26** (CORE-25, CORE-26) |
| Grup CONVERTER | 28 | **29** (CNV-29) |
| Implementasi unik | 180 | **183** (11 alias tidak berubah) |
| @Test (seluruh repo, `grep -rho "@Test"`) | 704 | **751** (+47 baru) |
| Strings ID / EN (unique `name="..."`) | 1366 / 1366 | **1440 / 1440, diff 0** |
| ktlint (27 berkas yang disentuh) | — | **0 error** |
| `scripts/check-secrets.sh` | — | **OK** |
| Kompilasi lokal `:app:compileDebugKotlin` | — | **GAGAL infrastruktur** (lihat §6) |
| Test lokal | — | **Tidak dapat dijalankan** (Gradle sama) |

Tanpa perubahan ToolRegistry/ToolContract di luar registrasi 3 tool. Tanpa kunci API. Tanpa jaringan. Tanpa implementasi palsu — QR generate/scan nyata (ZXing), generator acak nyata (SecureRandom), konversi rumus benar (diuji).

## 1. QW-1 — QR Code Generator + Scanner (CORE-25)

**ID:** `CORE-25` · grup CORE · `DedicatedTool` + layar khusus · `requiresUploadConsent = false` (S-6: tidak ada data yang dikirim ke mana pun).

**Pilihan library (dari bukti):**
- **ZXing core 3.5.4** — encode (`QRCodeWriter`) + decode (`QRCodeReader` + `HybridBinarizer` + `PlanarYUVLuminanceSource`). Metadata Maven Central terverifikasi 2026-12-04; lisensi **Apache-2.0**; ~593 KB; tanpa Play Services. Dicatat di `docs/LICENSES.md`.
- **CameraX 1.7.0** (`camera-camera2`, `camera-lifecycle`, `camera-view`) — pratinjau + `ImageAnalysis` frame real-time. Google Maven terverifikasi; lisensi **Apache-2.0**. Dicatat di `docs/LICENSES.md`.
- **ML Kit Barcode Scanning TIDAK dipakai** — butuh Play Services; ZXing jalan di semua perangkat dengan satu engine. (Keluarga ML Kit sudah dipakai repo untuk Face Detection + Subject Segmentation — itu bukan alasan memilih ML Kit di sini.)
- Manifest: `CAMERA` + `uses-feature android.hardware.camera required=false` — pindai dari galeri tetap jalan tanpa kamera.

**File:**
- Baru: `app/src/main/java/com/harimu/app/core/qr/QrCodeEngine.kt` (encode/decode murni JVM, payload Wi-Fi `WIFI:S:…;T:…;P:…;H:…;;` + escaping, batas isi 2.000 karakter), `app/src/main/java/com/harimu/app/core/qr/QrBitmaps.kt` (`BitMatrix`↔`Bitmap`, decode PNG/galeri).
- Baru: `app/src/main/java/com/harimu/app/feature/studios/QrScannerScreen.kt` (tab Buat/Pindai; Buat: teks/URL/Wi-Fi + simpan PNG ke outputsDir + bagikan via FileProvider; Pindai: CameraX `ImageAnalysis` → `decodeQrYuv` dengan penanganan `rowStride` plane Y, atau galeri via `decodeQrBitmap`; hasil Wi-Fi di-parse + peringatan kata sandi).
- Diubah: `gradle/libs.versions.toml` (versi + 4 library), `app/build.gradle.kts` (4 `implementation`), `app/src/main/AndroidManifest.xml`, `docs/LICENSES.md` (2 baris).
- Registrasi: `app/src/main/java/com/harimu/app/feature/tools/GapWave1Tools.kt`, `ToolRegistry.kt`, `ToolModels.kt` (rute `QR_SCANNER`), `MainActivity.kt` (rute `QrScannerRoute` + navigasi + NavHost).

**Keamanan:** peringatan Wi-Fi QR tampil di layar Buat maupun hasil pindaian (kata sandi ikut terbagi dalam QR). Hasil pindaian tidak disimpan tanpa izin (hanya tampil + tombol Salin).

**Test baru (12):** `app/src/test/java/com/harimu/app/QrCodeEngineTest.kt` — round-trip encode→decode (teks/URL), round-trip YUV dari matriks, matriks kosong → null, validasi kosong/kepanjangan/ukuran, Wi-Fi build/parse round-trip WPA + escaping karakter `; \ : ,` + `nopass` + bukan-Wi-Fi → null + SSID kosong ditolak.

## 2. QW-2 — Password Generator (CORE-26)

**ID:** `CORE-26` · grup CORE · `DedicatedTool` + layar khusus · pendamping CORE-07 Key Vault · `requiresUploadConsent = false`.

**File:**
- Baru: `app/src/main/java/com/harimu/app/core/security/PasswordGenerator.kt` (`SecureRandom` di produksi; parameter `Random` agar test deterministik; panjang 4–128; kelas huruf besar/kecil, angka, simbol; `excludeAmbiguous` buang `Il1O0`; tiap kelas yang dipilih dijamin muncul ≥1x lalu Fisher-Yates shuffle; passphrase 64 kata Bahasa Indonesia; estimasi kekuatan entropi = panjang × log2(pool) + feedback berkode).
- Baru: `app/src/main/java/com/harimu/app/feature/studios/PasswordGeneratorScreen.kt` (mode Kata Sandi/Passphrase, slider panjang/kata, opsi kelas, meter kekuatan + entropi + feedback, tombol Salin ke clipboard + Toast; visibilitas on/off).

**Keamanan by-design (keputusan yang mengikat):** kata sandi HANYA hidup di `remember` layar (sengaja bukan `rememberSaveable` — hilang saat rotasi/layar ditutup) + clipboard sekali pakai. **TIDAK PERNAH** ke `Tool.run()`/textOutput (riwayat tool dipersist ke Room — `JobManager.kt:219`), file, log, atau Room.

**ANTI-POLA yang ditemukan di skill pendukung:** skill `password-generator` (openclaw-easy) menyimpan hasil generator ke `memory/passwords.md` **plaintext**. Itu pelanggaran keamanan — **tidak ditiru** dan dicatat di sini sebagai anti-pola.

**Test baru (14):** `app/src/test/java/com/harimu/app/PasswordGeneratorTest.kt` — panjang + tiap kelas terjamin, seed sama → hasil sama, SecureRandom → hasil berbeda, hanya-huruf-kecil, `excludeAmbiguous`, validasi panjang/kelas, passphrase (jumlah kata + kata dari daftar), daftar 64 kata unik huruf kecil, estimasi kekuatan (lemah/kuat/feedback).

## 3. QW-3 — Unit Converter (CNV-29)

**ID:** `CNV-29` · grup CONVERTER · `DedicatedTool` + layar khusus · `requiresUploadConsent = false`.

**File:**
- Baru: `app/src/main/java/com/harimu/app/core/converter/UnitConverter.kt` (murni matematika, tanpa jaringan; 7 kategori; tabel faktor ke satuan dasar; suhu via Celsius + rumus eksplisit; format angka gaya Indonesia; tiap hasil disertai `formula` + `factorText` — transparansi rumus pola skill medical-unit-converter).
- Baru: `app/src/main/java/com/harimu/app/feature/studios/UnitConverterScreen.kt` (chip kategori, dropdown dari/ke, tombol tukar, input desimal koma/titik, hasil + rumus + faktor live).

**Satuan Indonesia:** ons = 100 g, kuintal = 100 kg, are = 100 m², hektar = 10.000 m². Kategori: panjang (9), berat (8), suhu (4: °C/°F/K/°Ré), volume (7), data (6, biner 1024), kecepatan (4), area (7).

**Test baru (14):** `app/src/test/java/com/harimu/app/UnitConverterTest.kt` — km→m, ons/kuintal, are/hektar, suhu 8 arah, data biner, kecepatan, volume, rumus transparan (`1 km = 1.000 m`, `°F = °C × 9/5 + 32`), satuan tak dikenal/NaN/nol-mutlak ditolak, `formatNumber` gaya Indonesia.

## 4. Layar — smoke test Robolectric (7 test baru)

`app/src/test/java/com/harimu/app/GapWave1ScreensTest.kt` — **file BARU** (sengaja terpisah; `FinalisasiAccessibilityTest.kt` TIDAK disentuh per perintah koordinator 2026-12-04 18:20 WIB). Pola repo: Robolectric + `ActivityController<MainActivity>` + `setTestContent` + node semantics (nol `createComposeRule` di repo ini).

- UnitConverter default menampilkan `1.000 m` (1 km→m); input `abc` → pesan "Masukkan angka yang valid."
- PasswordGenerator: generate → hasil + kekuatan + tombol Salin tampil; mode passphrase → slider kata tampil.
- QrScanner: ketik URL → generate → gambar QR + tombol Simpan/Bagikan tampil; tab Pindai → tombol galeri tampil.
- Registry: CORE-25 → `QR_SCANNER`, CORE-26 → `PASSWORD_GENERATOR`, CNV-29 → `UNIT_CONVERTER`, ketiganya `requiresUploadConsent = false`.

## 5. Keputusan desain (dicatat di `docs/DECISIONS.md` butir 49)

1. **Penomoran:** QR = CORE-25, Password = CORE-26. Akibatnya **Lirik A-02 (Gelombang 2) yang dicadangkan laporan sebagai CORE-25 pindah menjadi CORE-27**.
2. **Ketiga tool `requiresUploadConsent = false`** (Fase 11, S-6) — dijepit `SecurityConsentPolicyTest` (3 ID ditambahkan ke daftar opt-out) + `GapWave1ScreensTest`.
3. **QR = DedicatedTool + layar khusus** (bukan Tool generik): butuh kamera live + tab Buat/Pindai. Password = DedicatedTool + layar khusus (alasan keamanan §2 — hasil tidak boleh lewat `Tool.run()`). Unit Converter = layar khusus (ToolScreen generik tidak punya dropdown dependen).
4. **Subtitle grup CONVERTER** `ToolModels.kt`: "28 konverter" → "29 konverter".
5. **String:** 74 string baru (31 QR + 29 Password + 14 Unit Converter), paritas ID/EN exact 1440/1440.

## 6. Yang TIDAK selesai + alasannya

1. **Kompilasi lokal GAGAL infrastruktur (bukan kode), 2 percobaan.** `:app:compileDebugKotlin --no-daemon` 2× gagal identik: `The first result from the daemon was empty. The daemon process may have died or a non-daemon process is reusing the same port.` — kegagalan handshake daemon Gradle yang sama seperti tindak lanjut Fase 10 (butir DECISIONS 48). `--stop` tidak membantu ("Unable to stop one of the daemons"). Proxy MITM dihidupkan ulang dulu (`127.0.0.1:18080` LISTEN) — tetap gagal di handshake, sebelum kompilasi apa pun. **CI adalah verdict.**
2. **Test lokal tidak dapat dijalankan** — alasan sama (Gradle tidak pernah mencapai fase kompilasi). Target CI: **TOTAL=751 FAILURES=0**.
3. **Ukuran APK** setelah ZXing (~593 KB) + CameraX belum terukur — dicatat dari CI setelah push.
4. **Push DITAHAN** — koordinator yang push setelah lampu hijau CI tindak lanjut a4d45ef.

## 7. Berkas untuk manifest push koordinator (36 berkas + laporan ini = 37)

**Diubah (24):** `gradle/libs.versions.toml`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `docs/LICENSES.md`, `app/src/main/java/com/harimu/app/core/toolapi/ToolModels.kt`, `app/src/main/java/com/harimu/app/core/toolapi/ToolRegistry.kt`, `app/src/main/java/com/harimu/app/MainActivity.kt`, `app/src/main/java/com/harimu/app/core/design/ComponentPreviews.kt`, `app/src/main/res/values/strings.xml`, `app/src/main/res/values-en/strings.xml`, `app/src/test/java/com/harimu/app/ToolRegistryTest.kt`, `app/src/test/java/com/harimu/app/SecurityConsentPolicyTest.kt`, `app/src/test/java/com/harimu/app/NusantaraPhase2Test.kt`, `app/src/test/java/com/harimu/app/AudioForgeBatch1Test.kt`, `app/src/test/java/com/harimu/app/AudioForgeBatch2Test.kt`, `app/src/test/java/com/harimu/app/MediaEngineTest.kt`, `app/src/test/java/com/harimu/app/VideoForgeBatch1Test.kt`, `app/src/test/java/com/harimu/app/VideoForgeBatch2AndEditorTest.kt`, `app/src/test/java/com/harimu/app/HomeCatalogDiscoveryTest.kt`, `app/src/test/java/com/harimu/app/VideoToolbarAndTimelineTest.kt`, `02-KATALOG-FITUR.md`, `SKILL.md`, `docs/DESIGN-SYSTEM.md`, `docs/DECISIONS.md`.

**Baru (12):** `app/src/main/java/com/harimu/app/core/qr/QrCodeEngine.kt`, `app/src/main/java/com/harimu/app/core/qr/QrBitmaps.kt`, `app/src/main/java/com/harimu/app/core/security/PasswordGenerator.kt`, `app/src/main/java/com/harimu/app/core/converter/UnitConverter.kt`, `app/src/main/java/com/harimu/app/feature/tools/GapWave1Tools.kt`, `app/src/main/java/com/harimu/app/feature/studios/QrScannerScreen.kt`, `app/src/main/java/com/harimu/app/feature/studios/PasswordGeneratorScreen.kt`, `app/src/main/java/com/harimu/app/feature/studios/UnitConverterScreen.kt`, `app/src/test/java/com/harimu/app/QrCodeEngineTest.kt`, `app/src/test/java/com/harimu/app/PasswordGeneratorTest.kt`, `app/src/test/java/com/harimu/app/UnitConverterTest.kt`, `app/src/test/java/com/harimu/app/GapWave1ScreensTest.kt`.

**Laporan ini:** `docs/feature-gaps/G1-A-IMPLEMENTATION.md`.

**Catatan:** local git HEAD (`6092ac6`) sudah basi vs remote `a4d45ef` (push via API tidak memutakhirkan clone lokal) — working tree berisi perubahan tindak lanjut Fase 10 + G1-A; manifest di atas HANYA berkas G1-A. Test pengunci hitungan 191→194 diperbarui dengan bukti 3 tool di 8 file test (`ToolRegistryTest` + NusantaraPhase2, AudioForgeBatch1/2, MediaEngine, VideoForgeBatch1/2, HomeCatalogDiscovery incl. ringkasan dinamis "194") — ini BUKAN pelemahan: tidak ada assertion yang dihapus/dilemahkan, hanya ekspektasi hitungan yang mengikuti penambahan tool.

## 8. Dokumen yang diperbarui

- `02-KATALOG-FITUR.md` — baris CORE-25/26 + CNV-29; ringkasan 191→194, Core 24→26, Converter 28→29, unik 180→183.
- `SKILL.md` §1 — 191→194; Core (26 tool) + daftar QR/Password; Converter (29 tool).
- `docs/DESIGN-SYSTEM.md` — 6× 191→194 (semua referensi keadaan kini, bukan historis).
- `docs/DECISIONS.md` — butir 49 (butir 35 dibiarkan sebagai catatan historis keadaan 2026-12-02).
- `app/src/main/java/com/harimu/app/core/design/ComponentPreviews.kt:117` — subtitle "191 tools" → "194 tools".
