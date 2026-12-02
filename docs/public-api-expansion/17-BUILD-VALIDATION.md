# Fase 17 — Build & Release Validation

- **Tanggal:** 2026-12-02 (WIB)
- **Agen:** Agent 17 (Build Engineer)
- **Remote HEAD terverifikasi:** `9e9d89f` (`9e9d89fc7ff325d977f460b3433f1e62ca7717ec`,
  halaman repo GitHub, 2026-12-02 07:16 UTC). Local git HEAD (`6092ac6`) basi —
  working tree berisi seluruh pekerjaan fase 7B–17 yang belum ter-commit.
- **Keputusan owner yang berlaku:** K1 Ya komersial, K3 Ya uji POST,
  K4 D (lirik apa adanya), geocoding DITUNDA, kamus v2 DITAHAN (G-4),
  E-15 DITUNDA. K2/K5 masih menunggu. Lihat `00-OWNER-DECISIONS.md`.

## 1. Ringkasan eksekutif

| Area | Hasil |
|---|---|
| Perbaikan temuan Fase 16 | **M-01, M-02, L-03, L-04, L-05, L-06, L-07, L-08, L-09, L-10, L-14 SELESAI** diimplementasikan + test (11 item) |
| Test baru | **27 test** (5 file baru + 2 di `HarimuHttpTest`); ekspektasi CI **606** (579 + 27) — **belum dijalankan lokal** (lihat §9) |
| ktlint (file yang disentuh) | **0 pelanggaran** (15 file; awalnya 38 pelanggaran, semua diperbaiki `ktlint --format` + verifikasi ulang) |
| check-secrets | **exit 0** (`check-secrets: OK`) |
| H-01 deploy gateway | **BELUM DIPERBAIKI — BLOKIR rilis gateway** (diagnosis kuat, perbaikan butuh persetujuan; §4) |
| Dependency locking | Blok `dependencyLocking` ditambahkan; **0 `.lockfile`** — `--write-locks` belum jalan (§5) |
| Kamus v2 (G-4) | **MASIH DITAHAN** (§6) |
| check-secrets di CI | Step disiapkan lokal di `android-ci.yml`; **belum hidup di CI** (§7) |
| KSP NPE | Tidak ada kejadian selama fase ini; tidak ada perubahan preemptif (§8) |

**Vonis Fase 17: TIDAK LAYAK RILIS PENUH.** Kode perbaikan selesai dan
teruji secara statis (ktlint + check-secrets), tetapi dua gerbang belum
terpenuhi: (a) H-01 — gateway produksi masih menjalankan kode lama;
(b) validasi Gradle lokal (kompilasi + unit test + lint + `--write-locks`)
**tidak dapat dijalankan** pada VM ini karena perintah Gradle menggantung
dan persetujuan lanjutannya kedaluwarsa (§9). Keduanya harus diselesaikan
koordinator/owner sebelum Fase 18 menyatakan rilis.

## 2. Perbaikan kode (temuan Fase 16)

Semua perbaikan memakai pola yang sudah ada di repo (seam injeksi klien,
`FakeSettings`, interceptor kalengan, Robolectric `@Config(sdk = [36])`).
Tidak ada test yang dilemahkan/dihapus/`@Ignore`; tidak ada perubahan
versi dependency; tidak ada secret yang ditulis ke file.

### M-01 — Radio CORE-24 gagal diam pada stream `http://` → HIGH, SELESAI

- **Prevalensi diukur 2026-12-02:** `GET
  https://de1.api.radio-browser.info/json/stations/topvote/100` → HTTP 200,
  100 stasiun: **73 memakai `http://`, 27 `https://`** (field
  `url_resolved`, dipakai sebagai `RadioStation.streamUrl` di
  `DiscoveryApis.kt:1048-1053`). Karena cleartext selalu gagal dan
  kegagalan diam, M-01 **naik menjadi HIGH** sesuai aturan klasifikasi
  Fase 16.
- **Perbaikan:**
  - `feature/tools/RadioViewModel.kt:49` — fungsi murni
    `upgradeStreamUrlToHttps(url)`: `http://` → `https://` saat stasiun
    dipilih (`selectStation`, baris ~149); URL lain tidak berubah.
  - `RadioViewModel.kt:37,160-166` — state baru `playbackError: String?`,
    `setPlaybackError(message)` (juga mematikan `isPlaying`), dibersihkan
    oleh `selectStation`/`stop()`.
  - `feature/tools/RadioScreen.kt` — listener ExoPlayer kini meng-override
    `onPlayerError` → `vm.setPlaybackError(...)`; kartu error tampil
    (`UtilityErrorCard`, tombol "Berhenti" → `vm.stop()`; mengulang URL
    yang sama akan gagal lagi, jadi tidak ada retry buta).
  - String `radio_play_error` ditambahkan di `res/values/strings.xml`
    (ID) dan `res/values-en/strings.xml` (EN).
- **Test:** `Phase17RadioTest.kt` — 4 test (upgrade http→https, https/lain
  tidak berubah, `selectStation` meng-upgrade URL, error tampil lalu
  bersih saat pilih ulang/stop).

### M-02 — `HarimuHttp.getText/getBytes` tanpa `call.cancel()` → SELESAI

- `core/network/HarimuHttp.kt:170` — helper privat `executeCancellable`
  (`suspendCancellableCoroutine` + `invokeOnCancellation { call.cancel() }`,
  pola sama dengan `AiClient.blockingCall`), dipakai `getText` (baris 83)
  dan `getBytes` (baris 119).
- **Test:** `HarimuHttpTest.kt` +2 — `getTextCancelsInFlightCall`,
  `getBytesCancelsInFlightCall` (ServerSocket lokal yang diam; tanpa F4
  test gagal pada batas 5 dtk).

### L-03/L-04/L-05 — UploadQueue → SELESAI

- `core/cloud/UploadQueue.kt` — L-03: klaim QUEUED→RUNNING atomik dalam
  satu kunci mutex di `processOne` (baca + tandai RUNNING + daftarkan
  aktif sekaligus; `markActive` yang tak terpakai dihapus). L-04:
  `writeLocked` menyimpan `queue.json.bak` sebelum menimpa;
  `readLocked` memulihkan dari `.bak` bila berkas utama korup (dengan
  `Log.w`). L-05: nama staged `${millis}_${counterAtomik}_$safeName`
  (`AtomicLong`).
- **Test:** `Phase17UploadHardeningTest.kt` — 3 test
  (`concurrentProcessOneUploadsOnlyOnce`,
  `corruptQueueJsonRecoversFromBackup`,
  `enqueueSameNameTwiceProducesDistinctStagedFiles`).

### L-06/L-07/L-08 — CloudUploader + SigV4 → SELESAI

- `core/cloud/CloudUploader.kt` — L-06: 4 parse JSON regex (Drive
  id/webViewLink, Dropbox path_display, REST url/link/location/path,
  OAuth access_token/refresh_token/expires_in) diganti
  `Json.decodeFromString` + data class kecil (`DriveUploadResponse`,
  `DropboxUploadResponse`, `RestUploadResponse`, `OAuthTokenResponse`).
  L-07: `escapeJson` (hanya `\`, `"`, `\n`) **dihapus**, diganti
  `Json.encodeToString` (menangani `\r`, `\t`, karakter kontrol).
  L-08: uji koneksi S3 kini **menghapus objek probe** setelah PUT
  berhasil (DELETE bertanda tangan, best-effort — kegagalan hapus tidak
  menggagalkan uji koneksi). `exchange()` + `testConnectionDetailed()`
  kini cancellation-aware lewat helper F4 `execute()` (sebelumnya
  `client.newCall(...).execute()` blocking).
- `core/cloud/SigV4.kt:109` — fungsi baru `signDelete` (memakai helper
  publik `canonicalRequest` + `stringToSign` yang sudah ada; payload
  kosong).
- **Test:** `Phase17CloudUploaderTest.kt` — 7 test (Drive parse respons
  terbalik + spasi, Dropbox `path_display` dengan kutip ter-escape,
  header `Dropbox-API-Arg` lolos karakter kontrol, REST memilih field
  link pertama, `exchangeCode` ter-decode, probe S3 PUT lalu DELETE ke
  objek yang sama, probe tetap sukses bila DELETE 403).

### L-09/L-10 — AiClient → SELESAI

- `core/ai/AiClient.kt:805` — L-09: `readBinaryCapped(stream, declared)`:
  bila panjang dideklarasikan, baca tepat ke satu `ByteArray` (tanpa
  `ByteArrayOutputStream` + `toByteArray()` yang memuncak ~2x memori);
  bila server mengirim lebih dari yang dideklarasikan, lanjutkan ke
  buffer dinamis (tetap dibatasi `MAX_BINARY_BYTES` 96 MB).
- `core/ai/AiClient.kt:857` — L-10: `readJsonObject` kini menolak sebelum
  parse (`payload_too_large`) bila `contentLength` atau ukuran byte
  aktual melebihi `NetworkPolicy.MAX_JSON_BYTES` (2 MB).
- **Test:** `Phase17AiClientLimitsTest.kt` — 4 test (`health` menolak
  JSON > 2 MB, `health` menerima JSON kecil, `generateImage` membaca
  tepat panjang deklarasi, `generateImage` tetap membaca penuh bila
  `contentLength` berbohong).

### L-14 — validasi endpoint `http://` → SELESAI

- `core/cloud/CloudModels.kt` — `validationError` kini menolak `http://`
  non-lokal untuk S3_R2 dan CUSTOM_REST dengan pesan yang menjelaskan
  pemblokiran cleartext; `http://` ke `localhost` / `127.0.0.1` /
  `10.0.2.2` tetap diizinkan (sesuai Network Security Config).
- **Test:** `Phase17CloudValidationTest.kt` — 7 test (S3/REST http
  non-lokal + LAN privat ditolak, localhost/127.0.0.1/10.0.2.2/https
  diizinkan; pesan ID + EN).

## 3. Hasil validasi per area

| Area (direktif Fase 17) | Hasil | Bukti |
|---|---|---|
| Kompilasi | **TIDAK TERVERIFIKASI lokal** | Gradle tidak dapat dijalankan (§9); tunggu CI |
| Unit test | **27 test baru ditulis, BELUM DIJALANKAN lokal** | §9; ekspektasi CI 606 (579 + 27) |
| Lint (ktlint) | **0 pelanggaran** pada 15 file yang disentuh | `java -jar ktlint-cli.jar` 1.5.0, exit 0 (rerun pasca-format); awalnya 38 pelanggaran di 6 file, semua auto-format |
| Static analysis (check-secrets) | **exit 0** | `bash scripts/check-secrets.sh` → `check-secrets: OK (tidak ada pola secret / bypass / host terlarang / cleartext)` |
| Android Lint (`lintDebug`) | **TIDAK TERVERIFIKASI lokal** | Gradle tidak dapat dijalankan (§9); tunggu CI |
| Pembuatan APK | **TIDAK TERVERIFIKASI lokal** | `assembleDebug`/`assembleRelease` butuh Gradle (§9) |
| Konfigurasi build | Blok locking ditambahkan (§5); tidak ada perubahan toolchain/version | `app/build.gradle.kts:13-15` |
| Kompatibilitas Android / manifest / permission | **Tidak ada perubahan** pada manifest/permission/minSdk (26)/targetSdk (36) | — |
| Konflik dependensi | **Tidak ada perubahan dependency**; locking disiapkan (§5) | — |
| Migrasi Room | **Tidak ada perubahan skema** (tidak ada migrasi di fase ini) | — |
| Packaging | **Tidak ada perubahan** packaging; R8/release tidak diuji lokal | §9 |

## 4. H-01 — deploy gateway PATAH (BLOKIR rilis gateway)

**Status: BELUM DIPERBAIKI. Diagnosis kuat, perbaikan belum dilakukan —
butuh persetujuan.**

- **Bukti diagnosis (API Cloudflare, build
  `b4827205-36bf-47b4-9468-599d708234b4`, head `9e9d89f`,
  2026-12-02T05:57:45Z):** konfigurasi Workers Builds adalah
  `root_directory: "/"`, `build_command: ""`, `deploy_command: "npx
  wrangler deploy"`. Repo adalah monorepo — Worker ada di
  `backend/ai-gateway/` — tetapi **tidak ada `wrangler.toml` maupun
  `package.json` di root repo** (diverifikasi dari disk), sehingga
  `npx wrangler deploy` di root pasti gagal instan. Build record: status
  `stopped`, outcome `fail`, initializing 05:57:12Z → running 05:57:20Z →
  stopped 05:57:44Z. Check-run "Workers Builds: harimu-ai-gateway" =
  failure dalam <1 detik (started==completed) di head 36d4dfe, daa12ce,
  612dc44, 68b141d, **dan 9e9d89f**.
- **Dampak:** kode gateway Fase 7B–13 (C-16 idempotensi, reorder
  provider-sebelum-kuota, kamus v2) ada di repo tapi **belum hidup di
  produksi**. Konsisten dengan probe Fase 13 (`/v1/translate` 501 +
  kuota tetap terpotong). `/v1/health` live menjawab
  `{"status":"ok","version":"1.0.0","mode":"live"}` — tetapi `VERSION =
  "1.0.0"` di repo (`src/index.ts:20`) sama, jadi string versi **tidak
  bisa membedakan** deploy lama vs baru.
- **Perbaikan yang dibutuhkan (belum dilakukan):** ubah konfigurasi
  Workers Builds — root directory menjadi `backend/ai-gateway` dan build
  command `npm ci` (wrangler adalah devDependency), deploy command tetap
  `npx wrangler deploy`. Endpoint: `PATCH
  /accounts/{account_id}/builds/workers/{script_tag}` (akun
  `f42c984dced6af826814bc3cf0dd42da`).
- **RESOLUSI (2026-12-02 ~23:20 WIB): DIPERBAIKI.** Owner menyetujui
  via WhatsApp 22:30 WIB ("Lakukan saja"). Koordinator membaca
  konfigurasi (tag script yang benar `ce2748c7afcb4014a0c9f7fd0df50ade`
  — bukan `ed29f3b3-…` yang dicatat Fase 16, itu bukan script tag),
  lalu PATCH berhasil: `root_directory: backend/ai-gateway`,
  `build_command: npm ci` (produksi + previews). Build manual
  `775c08d3-2b6c-4ea4-ad62-34c8e6e16466` untuk head `576d6c3`:
  queued → running → `stopped`/`success` dalam ~93 detik.
  Check-run "Workers Builds: harimu-ai-gateway" untuk head `576d6c3`
  = **success** (pertama kali hijau setelah 9 head failure).
  `/v1/health` produksi menjawab 200 `mode: live`. Kode gateway Fase
  7B–13 kini hidup di produksi. Catatan: string versi `1.0.0` tidak
  membedakan deploy lama vs baru — bukti deploy adalah build sukses +
  check-run hijau di atas, bukan versi.
- **BLOKIR persetujuan:** pengambilan log build (`GET
  /accounts/{id}/builds/builds/b4827205-.../logs`) gagal karena kartu
  persetujuan kedaluwarsa (`approval_expired`, approval_id
  `connector-attempt-768dda38d804cc5bbdbcbd865dc58d9468ad92dccbe21ba0cbc57bf2b66c4f96`,
  2026-12-02). **Jangan ulangi pengambilan log itu kecuali user meminta.**
  Patch konfigurasi via API juga akan memicu kartu persetujuan baru —
  jangan dicoba sebelum user menyetujui. Log akan mengonfirmasi pesan
  error persisnya, tetapi diagnosis akar sudah kuat tanpa log.
- **Verifikasi pasca-perbaikan (belum bisa dilakukan):** setelah deploy
  hijau, ulangi probe live `GET /v1/health` + `POST /v1/translate`
  tanpa key (catat status + apakah kuota terpotong) dan konfirmasi marker
  kamus v2 (`dict:v2:` di `src/providers/dictionary.ts:79`).

## 5. Dependency locking

- **Status: SEBAGIAN.** Blok berikut ditambahkan di
  `app/build.gradle.kts:13-15`:
  ```kotlin
  dependencyLocking {
      lockAllConfigurations()
  }
  ```
- **`.lockfile`: masih 0 di repo** (dikonfirmasi `find . -name
  "*.lockfile"` kosong). Perintah untuk menghasilkannya:
  `gradle --write-locks` (menulis `app/gradle.lockfile`; commit file itu).
- **Tidak dapat dijalankan lokal pada fase ini** — Gradle tidak dapat
  dijalankan (§9). Jalankan lewat CI oleh koordinator (tambahkan langkah
  `gradle --write-locks` satu kali, lalu commit lockfile yang dihasilkan),
  atau lokal setelah persetujuan Gradle (§9) didapat.
- Tidak ada versi dependency yang diubah; katalog versi
  (`gradle/libs.versions.toml`) tidak disentuh.

## 6. Kamus v2 (G-4) — MASIH DITAHAN

- **Status: belum bisa dipenuhi.** Rilis bersamaan gateway + APK
  mensyaratkan (a) build gateway hijau — **belum** (H-01, §4), dan
  (b) konfirmasi tidak ada APK lama pemakai v1 di lapangan — **tidak ada
  sumber data** untuk memastikan ini (tidak ada telemetri instalasi yang
  dapat diakses agen); dicatat jujur, bukan diklaim.
- Parser klien yang toleran terhadap v1 adalah disengaja dan
  terdokumentasi; marker kamus v2 ada di repo (`dict:v2:` di
  `src/providers/dictionary.ts:79`, field `synonyms`/`audioUrl`/
  `totalDefinitions`/`truncated`).
- **Keputusan rilis kamus v2 tetap di tangan owner** setelah H-01 hijau.

## 7. check-secrets ke CI (S-7)

- **Status: disiapkan lokal, BELUM HIDUP di CI.** Step ditambahkan di
  `.github/workflows/android-ci.yml:54-55` (job `android`, setelah step
  ktlint):
  ```yaml
  - name: Check for secrets
    run: bash scripts/check-secrets.sh
  ```
- **File workflow TIDAK bisa di-push lewat MCP** (403 — GitHub App tidak
  punya izin Workflows; sama seperti 2 step keystore lokal yang sudah
  ada di file ini). File ini harus di-push **owner secara manual** atau
  lewat rute lain. **Jangan klaim step ini sudah terpasang di CI** bila
  belum — verifikasi dengan melihat run CI berikutnya setelah push
  manual.
- Skrip lokal terakhir OK (exit 0, §3).

## 8. KSP NPE

- **Tidak ada kejadian selama fase ini** (tidak ada build Gradle yang
  berjalan, §9). **Tidak ada perubahan preemptif**, sesuai temuan Fase 13
  (non-fatal, thread AWT Event Dispatch, `BinaryFileTypeDecompilers` →
  `getApplication()` null; 7× di run sukses tanpa menggagalkan build).
- Bila KSP NPE muncul dan menggagalkan build di CI Fase 17, tangkap
  stack trace lengkap dari log CI saat itu.

## 9. BLOKIR — validasi Gradle lokal tidak dapat dijalankan

**Fakta (2026-12-02 ~06:41–07:14 WIB):**

- Perintah `gradle --status` (JVM `jdk-21`, `GRADLE_USER_HOME =
  ~/workspace/gradle-home`, proxy MITM UP di `127.0.0.1:18080`, /tmp
  bersih 512 MB) **menggantung 33 menit tanpa output apa pun** (proses
  Java PID 8055, 6 detik CPU selama 33 menit; tidak ada daemon Gradle
  yang berjalan). Proses dihentikan paksa (SIGTERM) ~07:14 WIB.
- Persetujuan untuk melanjutkan eksekusi latar itu **kedaluwarsa tanpa
  jawaban** (timeout 30 menit). Sesuai instruksi, **bagian yang tidak
  disetujui itu TIDAK diulangi** kecuali user meminta — ini mencakup
  semua pemanggilan Gradle lokal pada fase ini.
- **Yang TIDAK sempat dijalankan lokal:** `compileDebugKotlin`,
  `compileDebugUnitTestKotlin`, unit test terarah (27 test baru),
  `--write-locks`, `lintDebug`, `assembleDebug`/`assembleRelease`.
- **Yang TETAP terverifikasi tanpa Gradle:** ktlint CLI standalone (0),
  `check-secrets.sh` (exit 0), verifikasi remote HEAD via halaman repo,
  pengukuran prevalensi radio via HTTPS publik.
- **Tindakan yang dibutuhkan:** (1) user/koordinator menyetujui percobaan
  Gradle ulang (atau koordinator menjalankan validasi penuh lewat CI
  setelah push — rute yang memang utama untuk repo ini); (2) bila
  `gradle --status` menggantung lagi, periksa kunci registry daemon di
  `~/workspace/gradle-home/daemon/` sebelum mencoba ulang. RAM VM saat
  itu: total 7.934 MB, tersedia ~426–498 MB — ketat, tetapi `gradle
  --status` tidak seharusnya butuh memori besar; gantung ini lebih
  menyerupai kunci daemon basi daripada kehabisan RAM.

## 10. Temuan baru Fase 17

| ID | Klasifikasi | Temuan |
|---|---|---|
| N-01 | **HIGH (proses)** | Validasi Gradle lokal terblokir (§9) — `gradle --status` menggantung 33 menit + persetujuan kedaluwarsa. Seluruh gerbang kompilasi/test/lint/APK lokal belum terverifikasi; harus lewat CI. |
| N-02 | **MEDIUM (proses)** | API GitHub tanpa token mengembalikan 403 (rate limit egress bersama). Verifikasi HEAD dilakukan via crawl halaman repo (berhasil: `9e9d89f`). Klaim ringkasan sebelumnya bahwa PAT GitHub "dapat dipulihkan lewat `muse.memory_search`" **SALAH** — memori menyatakan eksplisit nilai token TIDAK pernah dicatat di mana pun. Bila akses API terotentikasi dibutuhkan lagi, token harus diminta dari owner/chat, bukan dari memori. |
| N-03 | **LOW** | Crawl daftar commit GitHub sempat menampilkan halaman basi/parsial (commit terbaru yang terlihat `2a5abe6`); halaman repo utama yang otoritatif (`Current commit: 9e9d89f...`). Jangan jadikan daftar commit hasil crawl sebagai satu-satunya bukti HEAD. |

Tidak ada temuan kode baru di luar perbaikan §2. L-01, L-02, L-11, L-12,
L-13, L-15, L-16 dan informational I-01–I-10 dari Fase 16 tidak
dikerjakan pada fase ini (di luar ruang lingkup / butuh keputusan owner)
dan tetap terbuka untuk fase berikutnya.

## 11. Handover ke Fase 18 (laporan akhir)

**Yang sudah selesai dan siap diserahkan:**

- 11 perbaikan temuan Fase 16 (M-01, M-02, L-03–L-10, L-14) + 27 test
  baru; ktlint 0 pada file yang disentuh; check-secrets exit 0.
- Blok dependency locking + step check-secrets CI disiapkan lokal.
- Diagnosis H-01 lengkap dengan bukti dan langkah perbaikan yang persis.

**Yang memblokir rilis (harus selesai sebelum Fase 18 menyatakan rilis):**

1. **H-01** — perbaiki konfigurasi Workers Builds (root directory
   `backend/ai-gateway` + build command `npm ci`) setelah user menyetujui
   (kartu persetujuan baru akan muncul); verifikasi deploy hijau +
   ulangi probe live translate/kamus v2.
2. **Validasi CI penuh** — push pekerjaan Fase 17 (koordinator), lalu CI
   harus hijau: unit test **606/606** (579 + 27 baru), ktlint 0, lint 0
   error, check-secrets 0, `assembleDebug` + `assembleRelease` sukses.
   Bila CI merah pada test baru, laporkan nama test + log, jangan
   melemahkan test.
3. **`--write-locks`** — jalankan lewat CI, commit `app/gradle.lockfile`.
4. **Push manual file workflow** — `.github/workflows/android-ci.yml`
   (step check-secrets + 2 step keystore lokal) tidak bisa lewat MCP;
   owner harus push manual, lalu verifikasi step check-secrets muncul di
   run CI berikutnya.
5. **Kamus v2 (G-4)** — tetap ditahan sampai H-01 hijau + keputusan
   owner; konfirmasi APK lama v1 tetap tidak dapat diverifikasi dari
   sisi agen.

**Yang TIDAK boleh dilakukan tanpa keputusan owner:** langganan Open-Meteo
berbayar / ganti provider geocoding / self-host (DITUNDA); aktifkan
translate (E-15 DITUNDA); putuskan K2/K5; rotasi token GitHub (dibatalkan
owner 2026-12-02 — token tetap dipakai); klaim check-secrets sudah hidup
di CI sebelum push manual.

**File yang berubah pada fase ini (working tree, belum ter-commit):**

- Diubah: `app/build.gradle.kts` (locking),
  `.github/workflows/android-ci.yml` (step check-secrets),
  `app/src/main/java/com/harimu/app/core/network/HarimuHttp.kt`,
  `app/src/main/java/com/harimu/app/core/cloud/UploadQueue.kt`,
  `app/src/main/java/com/harimu/app/core/cloud/CloudUploader.kt`,
  `app/src/main/java/com/harimu/app/core/cloud/SigV4.kt`,
  `app/src/main/java/com/harimu/app/core/ai/AiClient.kt`,
  `app/src/main/java/com/harimu/app/core/cloud/CloudModels.kt`,
  `app/src/main/java/com/harimu/app/feature/tools/RadioViewModel.kt`,
  `app/src/main/java/com/harimu/app/feature/tools/RadioScreen.kt`,
  `app/src/main/res/values/strings.xml`,
  `app/src/main/res/values-en/strings.xml`,
  `app/src/test/java/com/harimu/app/HarimuHttpTest.kt`.
- Baru: `app/src/test/java/com/harimu/app/Phase17UploadHardeningTest.kt`,
  `Phase17CloudUploaderTest.kt`, `Phase17AiClientLimitsTest.kt`,
  `Phase17CloudValidationTest.kt`, `Phase17RadioTest.kt`,
  `docs/public-api-expansion/17-BUILD-VALIDATION.md` (dokumen ini).
