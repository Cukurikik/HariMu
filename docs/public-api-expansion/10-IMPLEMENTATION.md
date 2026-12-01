# 10 — IMPLEMENTATION (Keandalan Jaringan & API)

Fase 10 — Network Reliability Engineer. Audit + perbaikan temuan
F1–F7 (F8 stretch, DITOLAK setelah verifikasi ulang — bukan temuan).
Dokumen audit: `10-NETWORK-RELIABILITY.md`.

Status: **SELESAI & TERVERIFIKASI** 2026-12-01 ~12:40 WIB.
Lanjutan Agent 10: percobaan pertama terhenti 2026-12-01 ~14:04 WIB
(kartu persetujuan Gradle kedaluwarsa + RAM tinggal 141 MB free);
pemilik menyetujui jalankan ulang Gradle 2026-12-01 18:14 WIB;
pekerjaan dilanjutkan dari titik berhenti (audit + 5 file RED test
sudah ada), tanpa mengulang audit dari nol.

## Ringkasan verifikasi

| Pemeriksaan | Hasil |
|---|---|
| Full suite `:app:testDebugUnitTest` | **544/544, FAILURES=0, ERRORS=0, SKIPPED=0** (67 XML, dihitung ulang dari XML; log `10-tests-full.txt`, BUILD SUCCESSFUL 32m 30s) |
| Baseline Fase 9 | 530 test / 62 XML → **+14 test / +5 XML** = tepat 5 kelas test baru Fase 10 |
| Targeted test Fase 10 (5 kelas) | **14/14** hijau, 2× (sebelum & sesudah `ktlint --format`; log `10-targeted-tests3.txt`, `10-targeted-tests4.txt`) |
| ktlint (11 file Fase 10) | **0 pelanggaran** (26 pelanggaran awal diperbaiki `ktlint --format`; log `10-ktlint.txt`, 0 byte) |
| `:app:lintDebug` | **0 Error, 322 Warning** (sama dengan baseline Fase 9 0/322/10; log `10-lint.txt`, BUILD SUCCESSFUL 8m 21s) |
| `:app:assembleDebug` | **BUILD SUCCESSFUL** 2m 30s, APK 181.250.925 B (log `10-assemble.txt`) |
| Instrumented test | TIDAK dijalankan lokal (tanpa emulator/KVM) → CI/Fase 13, seperti fase-fase sebelumnya |
| ToolRegistry | tetap **191 tool** (tidak ada tool baru, tidak ada perubahan registrasi) |
| `.github/workflows/*` | tidak disentuh (diff 0 file) |
| `@Ignore` / pelemahan test | 0 di direktori yang diubah |

## Tabel perbaikan

| Item | Temuan (root cause) | Perbaikan (file:line) | Test |
|---|---|---|---|
| F1 | `ProviderChain.run` menelan `Error`: `catch (Throwable)` di `ProviderChain.kt:67` memetakan `Error` (mis. `OutOfMemoryError`) jadi `INVALID_RESPONSE` (fallbackable) + dicatat ke health — pola anti-A5-B20 | `catch (error: Error) { throw error }` sebelum catch umum; `CancellationException` sudah di-rethrow duluan (`core/network/ProviderChain.kt:67`) | `ProviderChainReliabilityTest.errorIsRethrownNotSwallowedAsFallback` + regresi (2 test) |
| F2 | `UploadQueue.processOne` menelan `CancellationException`: `catch (Exception)` mengubah pembatalan jadi `CloudException(retryable=false)` → tugas FAILED + 1 percobaan hangus, padahal seharusnya tetap RUNNING (dipulihkan saat startup) | `catch (CancellationException) { throw }` sebelum catch umum, mencakup `refreshTokenIfNeeded` + `upload` dalam try yang sama (`core/cloud/UploadQueue.kt:248`) | `UploadReliabilityTest.cancelledUploadIsNotMarkedFailed` |
| F3 | 429 tidak retryable di Drive/Dropbox/Custom REST: hanya S3 yang punya `\|\| response.code == 429` | Tambah `\|\| response.code == 429` di keempat jalur unggah + `exchange()` (9 titik penanda retryable: `core/cloud/CloudUploader.kt:85, 109, 129, 144, 195, 238, 276, 314, 415`) | `UploadReliabilityTest`: `drive429Retryable`, `dropbox429Retryable`, `customRest429Retryable` (+ S3 429/400 yang sudah lolos sebagai regresi) |
| F4 | `CloudUploader.execute()` blocking tanpa wiring pembatalan: coroutine cancel tidak menghentikan panggilan HTTP in-flight | `execute()` dijadikan suspend cancellation-aware dengan pola publik resmi `suspendCancellableCoroutine` + `invokeOnCancellation` → `call.cancel()` (`core/cloud/CloudUploader.kt:451-452`); `IOException` saat job dibatalkan tidak di-resume → coroutine melempar `CancellationException` | `UploadReliabilityTest.cancelledUploadCancelsInFlightCall` |
| F5 | `uploadS3` memuat seluruh berkas ke memori (`file.readBytes()`): risiko OOM untuk video ratusan MB | Hash SHA-256 streaming (buffer 8 KB) + `file.asRequestBody()` + `SigV4.signPutHashed()`; `signPut` lama mendelegasikan ke `signPutHashed` (output identik, dibuktikan test) (`core/cloud/CloudUploader.kt:176-177`, `core/cloud/SigV4.kt:53, 168`) | `SigV4Test` (2 test: header identik + hash streaming) + `UploadReliabilityTest.s3UploadStreamsFileBytesWithCorrectHash` (behavior preservation) |
| F6 | `HostThrottle` check-then-record tidak atomik (TOCTOU): hitung jeda dan pencatatan dalam dua critical section → 10 pemanggil bersamaan bisa sama-sama dapat jeda 0, melanggar 1 req/detik (Nominatim) | Reservasi slot: `computeAndReserve()` menghitung jeda DAN mencatat `lastRequestAt = now + wait` dalam lock yang sama; tidur di luar lock; tanpa loop hitung ulang setelah tidur (`core/network/NetworkPolicy.kt:112, 135`) | `HostThrottleTest.concurrentAcquiresRespectMinInterval` (10 pemanggil bersamaan, jeda ≥800 ms) + sekuensial (2 test) |
| F7 | Retry unggah tidak menghormati `Retry-After`: `CloudException` tanpa `retryAfterSec`; `delayMillis` tetap 2s/8s/30s | Field baru `retryAfterSec: Long = 0` di `CloudException` (`core/cloud/CloudModels.kt:223`); `delayMillis(attempt, retryAfterSec)` memakai nilai header bila > 0 (clamp 1–30 dtk, mengikuti C-04), bila tidak jadwal tetap (`core/cloud/UploadQueue.kt:54`); header dibaca di 5 jalur error (`core/cloud/CloudUploader.kt:199, 239, 277, 315, 416`); `processOne` memanggil `delayMillis(task.attempts, error.retryAfterSec)` (`UploadQueue.kt:259`) | `UploadRetryAfterTest.retryAfterHeaderIsHonoredOnUploadRetry` (tidur [7000] bukan [2000]) |
| F8 | (stretch) Premis audit SALAH: `AiClient.toBinary` dikira tanpa `ensureActive()` di loop baca | **BUKAN temuan — tidak ada perubahan kode.** `ensureActive()` sudah ada di loop baca sejak sebelum Fase 10 (HEAD `6092ac6`, `AiClient.kt:644`; kini baris 756); ketiga loop baca di `AiClient` sudah punya `ensureActive()` (baris 292, 712, 756) + satu di `blockingCall` (332). Injeksi konstruktor tidak diperlukan. | — (tidak ada test baru; dicatat sebagai koreksi audit) |

## Test baru (5 file, 14 test, 612 baris)

| File | Test | Item |
|---|---|---|
| `ProviderChainReliabilityTest.kt` (88 baris) | 2 | F1 |
| `HostThrottleTest.kt` (64 baris) | 2 | F6 |
| `UploadReliabilityTest.kt` (299 baris) | 7 | F2, F3 (×3), F4, F5b + 2 regresi S3 |
| `SigV4Test.kt` (55 baris) | 2 | F5a |
| `UploadRetryAfterTest.kt` (106 baris) | 1 | F7 |

## Perjalanan verifikasi (jujur, termasuk jalan buntu)

1. **RED run 3** (`10-red-tests3.txt`, 1m 42s, EXIT=1): gagal kompilasi
   sebelum satu pun test jalan — `SigV4Test.kt:33` `signPutHashed`
   belum ada + `UploadRetryAfterTest.kt:65` tanpa param `retryAfterSec`
   (keduanya compile-RED yang diharapkan) **plus bug test asli**:
   `UploadRetryAfterTest.kt:98` `outcome.status` pada `UploadTask?`
   nullable. Karena kompilasi bersifat all-or-nothing, 3 file yang
   bisa dikompilasi pun tidak bisa RED-run mandiri.
2. **Prasyarat API minimal** (dilakukan lebih awal dari urutan brief,
   karena kompilasi): `retryAfterSec` di `CloudException`
   (14 call site main diverifikasi aman: named args / 1–2 argumen
   posisional) + `SigV4.signPutHashed()` (refaktor `signPut` mendelegasi,
   output identik) + perbaikan kompilasi test `outcome?.status`
   (assertion tetap gagal bila null — bukan pelemahan).
3. **RED run 4** (`10-red-tests4.txt`, 5m 7s, EXIT=1): **RED terbukti
   tepat seperti prediksi — TOTAL=14 FAILURES=8**: F1 FAIL; F6 FAIL
   (572 ms < 800 ms); F2 FAIL; F3 FAIL (drive/dropbox/custom 429);
   F4 FAIL; F7 FAIL (tidur [2000] bukan [7000]); lolos: regresi F1,
   F6 sekuensial, F5b (behavior preservation, sesuai prediksi),
   S3 429/400, SigV4 ×2.
4. **Implementasi F1–F7**, lalu **targeted run 1**
   (`10-targeted-tests.txt`, EXIT=1): gagal lingkungan, bukan kode —
   semua 5 kelas gagal di `classMethod`: "Failed to fetch maven
   artifact org.robolectric:android-all-instrumented". Penyebab:
   proxy MITM mati di tengah run (log terakhir 11:23:02 sukses fetch
   repo1.maven.org; supervisor loop juga hilang). Proxy dihidupkan
   ulang; RAM saat itu 1.580 MB free / 2.208 MB available.
5. **Targeted run 2** (`10-targeted-tests2.txt`, EXIT=1): **13/14** —
   hanya F4 gagal, tetap dengan "Panggilan tidak pernah dimulai".
6. **Investigasi F4 (tiga lapis, semuanya dibuktikan, bukan ditebak):**
   - *Lapis 1 — mekanisme test.* F4 gagal juga **sendirian**
     (`10-f4-alone.txt`, 19,167 dtk). Test diagnostik sementara
     `ScratchIoTest` (dihapus setelah dipakai) membuktikan pola
     minimal `async { withContext(IO) { …; latch.countDown() } }` +
     `latch.await()` gagal bahkan tanpa kode produksi: `async`
     DEFAULT hanya mengantre coroutine di event loop `runBlocking`,
     dan `latch.await()` memblokir thread tanpa memompa loop —
     coroutine tidak pernah mulai. Perbaikan mekanisme test (BUKAN
     pelemahan, assertion tidak berubah): `async(start =
     CoroutineStart.UNDISPATCHED)` di `UploadReliabilityTest`
     (+ komentar penjelasan di test).
   - *Lapis 2 — semantik `invokeOnCompletion`.* Setelah lapis 1,
     F4 gagal di assertion TERAKHIR: `cancelSeen` false padahal
     `CancellationException` merambat. `invokeOnCompletion` biasa
     (pola `AiClient.blockingCall`) hanya dipanggil saat job SELESAI
     — sementara coroutine terblokir di `call.execute()`, job tidak
     pernah selesai, jadi `call.cancel()` tidak pernah terpanggil.
     Bukti: run `10-f4-alone2.txt` (18,427 dtk — deadline interceptor
     5 dtk yang kedaluwarsa, bukan cancel).
   - *Lapis 3 — jalan buntu API internal.* Overload
     `invokeOnCompletion(onCancelling = true)` adalah
     `InternalCoroutinesApi` (compile error di proyek ini;
     `10-f4-alone3.txt`). Pola pengganti
     `suspendCancellableCoroutine` + `invokeOnCancellation` awalnya
     gagal kompilasi dua kali: `resumeWithException` butuh import
     eksplisit `kotlin.coroutines.resumeWithException`
     (`10-f4-alone4.txt`); `cont.resume(Unit)` gagal resolve karena
     member `resume(value, onCancellation)` di
     `CancellableContinuation` 1.10.2 — dipakai
     `resumeWith(Result.success(Unit))` (`10-f4-alone5.txt`).
   - Setelah lapis 3: **F4 hijau sendirian**
     (`10-f4-alone6.txt`, BUILD SUCCESSFUL 2m 22s, 14,504 dtk).
7. **Targeted run 3** (`10-targeted-tests3.txt`): **14/14,
   BUILD SUCCESSFUL 1m 51s.**
8. **Full suite** (`10-tests-full.txt`): **544/544, 0/0/0, 67 XML,
   BUILD SUCCESSFUL 32m 30s.** `/tmp` dibersihkan dulu (pelajaran
   Fase 9); proxy OK; RAM available 2.322 MB saat mulai.
9. **ktlint**: run pertama menemukan **26 pelanggaran** pada 11 file
   Fase 10 (20 function-signature, 3 max-line-length,
   2 function-expression-body, 1 import-ordering — sebagian besar
   karena penambahan kata `suspend` membuat 3 signature
   `uploadS3/uploadDrive/uploadDropbox` melewati 120 kolom, sisanya
   dari helper test percobaan pertama). Diperbaiki dengan
   `ktlint --format` (format saja, tanpa ubah logika); run ulang
   **0 pelanggaran** (`10-ktlint.txt`, 0 byte).
10. **lint**: **0 Error, 322 Warning** (`10-lint.txt`, BUILD
    SUCCESSFUL 8m 21s) — sama dengan baseline Fase 9.
11. **assemble**: **BUILD SUCCESSFUL** 2m 30s, APK 181.250.925 B
    (`10-assemble.txt`).
12. **Targeted pasca-format** (`10-targeted-tests4.txt`): **14/14,
    BUILD SUCCESSFUL 2m 49s** — memastikan reformat ktlint tidak
    merusak apa pun (full suite 544/544 jalan SEBELUM reformat;
    reformat hanya format).

## Penyimpangan dari brief / keputusan

- **Urutan langkah 2–3 dibalik sebagian**: prasyarat API
  (`retryAfterSec`, `signPutHashed`) ditambahkan SEBELUM RED run
  lengkap, karena kompilasi test bersifat all-or-nothing — tanpa itu
  3 file yang bisa dikompilasi pun tidak bisa RED-run. RED tetap
  terbukti pada run 4 (8 gagal sesuai prediksi).
- **Perbaikan mekanisme test F4** (`async UNDISPATCHED`): bukan
  pelemahan — assertion tidak berubah; tanpa ini test tidak bisa
  lolos dengan kode produksi apa pun (dibuktikan ScratchIoTest).
- **F4 tidak mengikuti pola `AiClient.blockingCall`**: pola itu
  terbukti tidak membatalkan panggilan in-flight secara tepat waktu
  (lihat lapis 2 di atas). Dipakai pola publik resmi
  `suspendCancellableCoroutine`.
- **F8 DITOLAK** (bukan temuan) — lihat tabel.
- **Catatan residual (tidak diubah di Fase 10)**:
  `AiClient.blockingCall` memakai pola `invokeOnCompletion` biasa
  yang sama seperti F4-sebelum-perbaikan, sehingga pembatalan
  in-flight-nya juga tertunda sampai server merespons. Di luar
  lingkup F4, butuh test sendiri — serahan ke Fase 13.
- Tidak ada perubahan dependency/versi; tidak ada tool baru; tidak
  ada perubahan registrasi ToolRegistry; tidak ada sentuhan
  `.github/workflows/*`; tidak ada keputusan K1–K5; tidak ada
  sentuhan P2, E-14, E-09, A-15/A-16/A-17; Kamus v2 tetap DITAHAN
  (G-4).

## File diubah / dibuat

Main (6 file):
`core/network/ProviderChain.kt`, `core/network/NetworkPolicy.kt`,
`core/cloud/UploadQueue.kt`, `core/cloud/CloudUploader.kt`,
`core/cloud/SigV4.kt`, `core/cloud/CloudModels.kt`.

Test (5 file baru, 612 baris): `ProviderChainReliabilityTest.kt`,
`HostThrottleTest.kt`, `UploadReliabilityTest.kt`, `SigV4Test.kt`,
`UploadRetryAfterTest.kt`.

Dokumen (2 file): `docs/public-api-expansion/10-NETWORK-RELIABILITY.md`
(audit, diperbarui dengan koreksi F4/F8),
`docs/public-api-expansion/10-IMPLEMENTATION.md` (file ini).

Log: `~/workspace/harimu-local-logs/10-*.txt`
(`10-red-tests3.txt`, `10-red-tests4.txt`,
`10-targeted-tests.txt`, `10-targeted-tests2.txt`,
`10-f4-alone.txt`, `10-f4-alone2.txt` … `10-f4-alone6.txt`,
`10-targeted-tests3.txt`, `10-tests-full.txt`, `10-ktlint.txt`,
`10-ktlint-format.txt`, `10-lint.txt`, `10-assemble.txt`,
`10-targeted-tests4.txt`).

## Keterbatasan

- Audit berbasis baca kode + RED test (tanpa server live): perilaku
  429/`Retry-After` provider nyata belum diuji terhadap server
  produksi (butuh kredensial + traffic nyata).
- Tidak ada MockWebServer di repo; test memakai interceptor OkHttp
  palsu dan `ContextWrapper` filesDir terisolasi.
- Instrumented test tidak bisa lokal (tanpa emulator/KVM) → CI/Fase 13.
- APK 181.250.925 B (+920.582 B vs Fase 9 180.330.343 B); penyebab
  selisih tidak ditelusuri (bukan gate — build sukses, test hijau).
- Lingkungan: proxy MITM sempat mati 2× selama fase ini (tengah
  targeted run 1 + sebelum lanjutan); supervisor loop dihidupkan
  ulang tiap kali; RAM sempat ketat di percobaan pertama (141 MB
  free) tetapi 2.322 MB available saat full suite lanjutan.

## Skills

Dibaca & diterapkan sebelum menulis kode: root `harimu-android-dev`,
`android-testing`, `api-and-interface-design`, `antislop` mode
`during` (diumumkan sebelum edit pertama). `api-endpoint-creator`
tidak pernah dipakai. Konflik skill-vs-dokumen (sama seperti
percobaan pertama, tetap berlaku): `api-and-interface-design`
mencontohkan Retrofit/Hilt/UseCase (tidak ada di repo — adaptasi ke
Room DAO + Repository + AppContainer manual); `android-testing` API
Compose v2 tidak tersedia (tanpa `ui-test-junit4`); tanpa
`kotlinx-coroutines-test`/`runTest` (test memakai Robolectric +
helper `waitUntil`); metode test JUnit 4 harus void (block-body,
bukan `= runBlocking {…}`).

## Serahan ke Fase 11

- A5-B23 (queue.json → Room) → **Fase 15** (keputusan audit, tidak
  berubah).
- A5-B29 (R-25 resumable Drive + S3 multipart >5 GB, protokol penuh)
  → **Fase 15** (keputusan audit, tidak berubah).
- Idempotensi POST AiClient = risiko residual → **Fase 13**
  (K3 kini mengizinkan uji POST live).
- `requiresUploadConsent` default-true masih menunggu **Agent 14**
  mencatat di `docs/DECISIONS.md`.
- Kamus v2 (F-10) rilis tetap **DITAHAN** (G-4, Agent 17).
- K2/K4/K5 pending; A-15/A-16/A-17 menunggu Agent 0.
- Residual baru dari Fase 10: `AiClient.blockingCall` memakai pola
  `invokeOnCompletion` biasa — pembatalan in-flight tertunda sampai
  server merespons; butuh test + perbaikan sendiri (usulan: Fase 13,
  bersama uji POST gateway).
- Keputusan audit yang tidak boleh diubah: `ApiCache.deleteExpired`
  tanpa pemanggil = sengaja (offline serving C-05 §5);
  `refreshInBackground` menelan cancellation = sengaja (Fase 9);
  `UploadWorker` tanpa `setBackoffCriteria` = dibiarkan;
  `getBytes` tanpa `retryAfterSeconds` = dilewati (trivial).
