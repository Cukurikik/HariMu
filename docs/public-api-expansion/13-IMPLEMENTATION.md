# FASE 13 — TESTING — IMPLEMENTATION

Fase 13 (Agent 13, 2026-12-02): verifikasi + sisa keandalan jaringan Fase 10 +
U-06 + keputusan JobQueue flaky + investigasi KSP NPE + handover. Baseline:
Fase 12 hijau **558/558** di CI (unit-tests run 46753646949 + android-ci
46753646982, head `36d4dfe`, dokumen `2a5abe64`).

## 1. Angka verifikasi (final)

| Jalur | Hasil | Cara |
|---|---|---|
| Android terarah lokal (6 kelas, 24 test) | **24/24 hijau, 0 gagal, 0 skip** | Gradle lokal, hitung ulang dari XML (§7) |
| Gateway vitest + typecheck | **51/51 hijau, typecheck bersih** | `npm test` + `npm run typecheck` lokal |
| ktlint (15 file Fase 13) | **0 pelanggaran** | `ktlint --relative` (check-only, setelah `-F`) |
| `scripts/check-secrets.sh` | **OK** | — |
| Full suite Android (ekspektasi CI) | **579 test (558 + 21 baru)** — BELUM terverifikasi, butuh CI (§8) | Koordinator |
| Instrumented tests | BELUM dijalankan — butuh CI (§8) | Koordinator |

Angka lokal di atas adalah hasil hitung ulang dari XML, bukan klaim dari log
Gradle saja: `app/build/test-results/testDebugUnitTest/TEST-*.xml`
(run terarah terakhir, `13-targeted3.txt`, BUILD SUCCESSFUL 7m 43d).

## 2. Temuan — status akhir per item brief

| # | Item | Status |
|---|---|---|
| 1 | Full suite 558 + instrumented (via CI) | SIAP DI-PUSH, belum jalan — §8 |
| 2 | Room v6 migration tests (G-5) | SELESAI, 3/3 hijau lokal |
| 3 | Process-dies-while-RUNNING; pensiunkan `recoverStaleRunning()`? | SELESAI — `recoverStaleRunning()` DIPERTAHANKAN (bukan dipensiunkan), kini eksak via `claimStale` (§3.2) |
| 4 | E-15 uji POST Translate langsung (K3) | DIBLOKIR — bukti live (§4) |
| 5 | Authenticated gateway route test (K3) | SELESAI — via `quota-order.test.ts` + translate tests gateway (§5) |
| 6 | Sisa Fase 10: idempotensi POST + pembatalan `blockingCall` | SELESAI, 4/4 hijau lokal |
| 7 | U-06 destinasi dinamis di dialog consent | SELESAI, 4/4 hijau lokal (kelas `ConsentDestinationUiTest`) |
| 8 | Keputusan JobQueue flaky | DIPUTUSKAN: guard + lock diterapkan (§3.3); premis mekanisme dikoreksi dari bukti bytecode (§6.2) |
| 9 | Investigasi KSP NPE | SELESAI — penyebab teridentifikasi dengan stack trace lokal (§6.1); bukan cacat kode aplikasi |
| 10 | Handover Fase 12 (Kamus v2 DITAHAN, S-6 menunggu Agent 14) | DICATAT — §9 |

## 3. Implementasi Android

### 3.1 AiClient: pembatalan in-flight + idempotensi POST (item 6)

`app/src/main/java/com/harimu/app/core/ai/AiClient.kt`

- `blockingCall()` (baris 341) ditulis ulang: `suspendCancellableCoroutine` +
  `invokeOnCancellation { call.cancel() }` (pola resmi F4, sama seperti
  `CloudUploader`). Pola lama (`invokeOnCompletion` pada Job) hanya jalan
  saat job SELESAI, sehingga `call.cancel()` tidak pernah dipanggil selama
  `call.execute()` masih terblokir. Respons yang tiba tepat saat dibatalkan
  ditutup lewat `resume(response) { response.close() }` agar socket tidak
  bocor. Import `Job` dan `InterruptedIOException` yang kini tak terpakai
  dihapus; tambah `kotlin.coroutines.resumeWithException` dan `java.util.UUID`.
- `authed()` (baris 358): satu UUID per intent POST sebagai header
  `Idempotency-Key`, dibuat DI LUAR `build()` (baris 369) sehingga dipakai
  ulang pada retry IOException (request yang sama) maupun rebuild pasca-401.
  GET tidak membawa kunci (C-16).
- **Bug nyata yang ditemukan test 401**: cabang lama
  `if (response.code == 401)` adalah **dead code** — `execute()` melempar
  `AiException` untuk semua non-2xx (baris ~319 `throw error`), jadi respons
  401 tidak pernah sampai sebagai `Response` dan refresh token tidak pernah
  terjadi. Diganti dengan `catch (AiException)` di `authed()`: bila
  `httpStatus == 401` atau `code == "unauthorized"`, refresh sekali via
  `ensureToken(forceRefresh = true)` lalu ulangi dengan kunci yang sama.
  Error lain dilempar ulang apa adanya; `CancellationException` tidak
  tertangkap (bukan `AiException`).

Seam test (konstruktor `textClient`/`binaryClient`/`jobClient` opsional +
`SettingsRepository.current()/aiToken()/aiInstallId()/saveAiToken()` dibuat
`open`) sudah ada dari awal sesi; pemakaian produksi `AiClient(settings)`
tidak berubah perilakunya.

### 3.2 UploadQueue: klaim eksak, `recoverStaleRunning()` dipertahankan (item 3)

`app/src/main/java/com/harimu/app/core/cloud/UploadQueue.kt`,
`UploadWorker.kt`

- `claimStale(taskId)` (UploadQueue.kt:137, sudah ada dari awal sesi):
  klaim satu tugas RUNNING sebagai yatim bila statusnya RUNNING di
  `queue.json` DAN tidak ada di himpunan `activeUploads` per-instance
  (baris 119). Eksak, bukan heuristik waktu. `processOne` mendaftarkan
  diri di `activeUploads` SEBELUM menulis RUNNING dan membersihkannya di
  `finally` (termasuk jalur pembatalan F2).
- `recoverStaleRunning()` (baris 170) ditulis ulang: kini hanya mereset
  tugas yang `claimStale()` klaim (kumpulkan id RUNNING, klaim satu per
  satu). Versi lama mereset SEMUA RUNNING tanpa membedakan, sehingga
  balapan dengan worker yang baru mulai — `HariMuApp.onCreate()` memanggilnya
  secara async (`HariMuApp.kt:143`, di dalam `appScope.launch`).
  **Keputusan**: DIPERTAHANKAN, bukan dipensiunkan (brief bersyarat "bila
  lolos"). Alasan: ini satu-satunya mekanisme yang mengoreksi status
  TAMPILAN segera saat aplikasi dibuka; biaya satu baca JSON murah; dan
  kini eksak via `claimStale` (kontrak C-15-B di `06-INTEGRATION-CONTRACTS.md`).
- `processPending()` (baris 329): klaim dulu tugas RUNNING yang yatim,
  lalu proses yang QUEUED — tanpa ini tugas yatim menunggu startup
  berikutnya.
- `UploadWorker.doWork()` (UploadWorker.kt:36-50): tugas RUNNING tidak lagi
  langsung `Result.retry()` — coba `claimStale(taskId)` dulu; bila diklaim,
  `processOne` jalan; bila masih hidup di instance ini, baru `Result.retry()`.
  KDoc "Batas jujur" diperbarui mengikuti perilaku baru.

### 3.3 FileStorageManager: guard + lock (item 8 — keputusan)

`app/src/main/java/com/harimu/app/core/files/FileStorageManager.kt`

- Satu lock bersama `tempLock` (baris 29) untuk `clearTempCache()` dan
  `cleanupJobTemp()`; `cleanupJobTemp()` sudah punya guard `exists()`,
  `clearTempCache()` (baris 191) kini juga memakai guard per-child +
  lock. Semua pemanggil produksi memakai instance singleton
  `container.storage`, jadi lock meniadakan race di semua jalur yang
  terjangkau; guard menutup penghapusan dari jalur di luar lock.
- **Keputusan: TERAPKAN** (bukan biarkan). Bukti: (a) flaky nyata 1x di
  GREEN run 2 (AssertionError FileTreeWalk di CI); (b) test konkurensi
  `concurrentClearAndCleanupNeverThrows` (200 iterasi clear + deleter
  thread) hijau dengan perbaikan; (c) premis mekanisme awal SALAH dan
  dikoreksi dari bukti bytecode — lihat §6.2. Perbaikan tidak mengubah
  perilaku selain menutup race (tidak ada penghapusan/pengabaian error).

### 3.4 U-06: destinasi fallback di dialog consent (item 7)

`app/src/main/java/com/harimu/app/feature/toolscreen/ToolWorkspaceSections.kt`
(baris 607, 620, 641),
`ToolScreen.kt:653`, `MainActivity.kt:652`,
`app/src/main/res/values/strings.xml:608`,
`app/src/main/res/values-en/strings.xml:857`

- `UploadConsentDialog` mendapat parameter `fallbackDestinations: List<String>`
  (default kosong) dan merender baris `upload_consent_fallback_fmt` bila
  non-kosong: ID `"Atau langsung ke: %1$s"`, EN `"Or directly to: %1$s"`.
- Kedua call site mengoper `fallbackDestinationLabels(tool.id,
  tool.consentDestination)` / `(pendingTool.id, pendingTool.consentDestination)`.
  Helper itu (sudah ada dari awal sesi, `ProviderFunctions.kt:130`)
  mengembalikan nama provider dari katalog `OVERRIDE_FUNCTIONS`, dikurangi
  entri gateway dan destinasi utama. Provider efektif tidak bisa diketahui
  saat consent (dipilih ProviderChain saat eksekusi), jadi dialog menyebut
  SEMUA kemungkinan — itulah perbaikan yang jujur.
- Koreksi saat kompilasi: `Tool` adalah interface dengan properti `id`
  (`ToolModels.kt:272`), bukan `functionId` (itu milik
  `ToolFailureAction.TryOtherProvider`).

## 4. E-15 DIBLOKIR — bukti live (item 4)

Uji POST K3 (2026-12-02 ~06:15–06:20 WIB, dari VM ini):

- LibreTranslate publik kini **wajib API key**: `libretranslate.de` 301 →
  `de.libretranslate.com`; POST tanpa key → 400 "Visit
  portal.libretranslate.com to get an API key". **JANGAN aktifkan fallback
  langsung apa pun.**
- MyMemory (`api.mymemory.translated.net`) tidak terjangkau dari VM ini —
  TIDAK terbukti down, JANGAN jadikan pengganti buta.
- LanguageTool `/v2/check` bekerja live (200) tapi tidak dirujuk di mana
  pun di app/gateway — tidak ada yang perlu diaktifkan.
- **Gateway `/v1/translate` di produksi juga 501 `provider_not_configured`**
  (tidak ada provider translate terkonfigurasi); kuota tetap terpotong
  (used 0→1). Perbaikan urutan kuota ada di §5; translate tetap mati sampai
  owner melakukan langkah (A) di bawah.

Jalur yang bisa diaktifkan (bukan tugas fase ini):
(A) owner menyetel `TRANSLATE_API_KEY` (wrangler secret put) + memindah
`TRANSLATE_BASE_URL` ke `de.libretranslate.com` — tindakan server-side,
bukan kode APK; (B) fase berikutnya memverifikasi pengganti tanpa-key.
Kontrak C-06 diperbarui ke v1.3 (`06-INTEGRATION-CONTRACTS.md:212,615`).

## 5. Gateway: C-16 idempotensi + urutan kuota (item 5)

`backend/ai-gateway/src/idempotency.ts` (baru),
`src/index.ts` (lookup/store + reorder),
`src/errors.ts` (`idempotency_key_reused`),
`test/quota-order.test.ts` (baru, 6 test),
`test/gateway.test.ts` (+3 test translate).

- **Bug kuota**: resolusi provider dipindah SEBELUM `enforceQuota` di 9
  handler (tts, imageGenerate, imageEdit, imageAnalyze, speechToText, chat,
  translate, video-generate, weather). GET geocode/rates/dictionary
  dibiarkan (panggilan providernya ADALAH pekerjaan yang dicoba).
- **Protokol idempotensi (C-16)**: klien mengirim satu UUID per intent POST
  sebagai `Idempotency-Key`; gateway memeriksa KV `idem:<installId>:<key>`
  setelah auth, sebelum handler mana pun (replay: header
  `x-idempotency-replayed: 1`, tanpa potong kuota; kunci sama + body berbeda
  → 422 `idempotency_key_reused`; sidik jari = SHA-256 body mentah;
  multipart dikecualikan dari sidik jari; hanya 2xx disimpan; biner
  base64, batas 8 MB; TTL 24 jam; rate limit tetap berlaku untuk replay;
  klien lama tanpa header tidak terpengaruh). `idempotency-key` ditambah ke
  CORS allow-headers.
- Verifikasi lokal: **typecheck bersih, vitest 51/51** (42 baseline + 2
  translate mock + 1 replay translate via SELF/workerd + 6 quota-order).
  RED awal: 4 gagal / 2 lolos (translate 501 memotong kuota 1, video 501
  memotong 5). Satu celah ditutup sesudahnya: jalur workerd (SELF) belum
  teruji — hanya node-env — lalu ditambah test replay via SELF (§7).
- Token instal test (`phase13-test-001-ab`) TIDAK PERNAH muncul di file,
  dokumen, atau laporan mana pun.

## 6. Investigasi

### 6.1 KSP NPE — TERIDENTIFIKASI, bukan cacat kode aplikasi (item 9)

Selama `gradle clean` lokal, NPE yang sama muncul di log dan untuk pertama
kalinya stack trace lengkap tertangkap
(`~/workspace/harimu-local-logs/13-clean-aiclient.txt:37`):

```
Exception in thread "AWT-EventQueue-0" java.lang.NullPointerException:
  Cannot invoke "ksp.com.intellij.openapi.application.Application.getService(...)"
  because the return value of "...ApplicationManager.getApplication()" is null
    at ksp.com.intellij.openapi.fileEditor.FileDocumentManager.getInstance(FileDocumentManager.java:35)
    at ksp.com.intellij.openapi.fileTypes.BinaryFileTypeDecompilers.lambda$notifyDecompilerSetChange$1(BinaryFileTypeDecompilers.java:29)
    at java.desktop/java.awt.event.InvocationEvent.dispatch(InvocationEvent.java:318)
    ... (EventQueue / EventDispatchThread)
```

Temuan (bukti, bukan dugaan):

1. **Call site eksak**: `BinaryFileTypeDecompilers.notifyDecompilerSetChange`
   → `FileDocumentManager.getInstance()` (baris 35) → `getApplication().getService(...)`
   tanpa null-check. Ini MEMVALIDASI pemindaian bytecode sesi ini (246 kelas
   merujuk `ApplicationManager`, 63 berpola `getApplication() -> getService()`
   tanpa cek — `BinaryFileTypeDecompilers` ada di daftar itu).
2. **Thread**: AWT Event Dispatch Thread — event async, BUKAN thread
   kompilasi KSP. Mekanisme: platform IntelliJ di dalam KSP menembakkan
   event perubahan decompiler ke antrean AWT; saat event dieksekusi,
   `Application` mock sudah tidak ada (belum dibuat / sudah dibuang).
   Tidak ada anotasi dan tidak ada kode HariMu yang terlibat — deskripsi
   awal "annotation verbatim" adalah salah baca.
3. **Konsekuensi lokal: NON-FATAL** — exception tercetak tapi build
   berlanjut (`compileDebugKotlin` jalan sesudahnya; clean build selesai
   dan test jalan). Konsisten dengan CI: pertama kali muncul di run yang
   tetap Success (GREEN run 4).
4. **Teori versi-mismatch DITOLAK dengan bukti**: KSP 2.3.5 + Kotlin 2.2.10
   adalah pasangan yang dimaksud (dokumen Google KSP); `maybeRunInWriteAction`
   sendiri sudah null-check `getApplication()`.
5. **Keputusan: TIDAK ADA perubahan kode.** Perbaikan berada di upstream
   KSP (platform IntelliJ yang di-shade). Kandidat eksperimen CI yang belum
   terverifikasi: `ksp.incremental=false` (memperlambat build; tidak ada
   bukti membantu race ini) — JANGAN diterapkan buta. Rekomendasi: catat
   sebagai noise non-fatal yang diketahui; bila suatu hari benar-benar
   menggagalkan build, bukti yang dibutuhkan adalah stack trace CI-nya
   (koordinator yang punya akses).
6. Caveat jujur: kegagalan unit-tests run 1 di CI dulu diatribusikan ke KSP
   NPE, tapi thread/konteks di sana tidak diketahui (tidak ada akses log);
   yang dibuktikan di sini adalah SATU kelas kemunculan (AWT thread)
   non-fatal. Jangan klaim keenam kemunculan CI semuanya non-fatal.

NPE yang sama muncul lagi di log probe lokal (`13-probe.txt`) dan build
berlanjut — pengulangan independen kedua.

### 6.2 Koreksi mekanisme JobQueue flaky (item 8)

Premis awal test mekanisme (`deleteRecursively()` pada direktori yang sudah
hilang → AssertionError) SALAH. Bukti:

- Bytecode stdlib 2.2.10 (`kotlin-stdlib-2.2.10.jar`):
  `deleteRecursively()` = `walkBottomUp().fold(...)`;
  konstruktor `FileTreeWalkIterator` mengawal dengan `isDirectory()` /
  `isFile()` segar — root yang bukan direktori maupun berkas membuat walk
  kosong (`done()`), TIDAK PERNAH melempar.
- Pemicu assert yang sebenarnya: TOCTOU di `gotoNext()` — child directory
  yang hilang di antara cek `isDirectory()` dan konstruksi
  `DirectoryState` saat walk menuruni tree (jendela beberapa bytecode,
  tidak bisa direproduksi deterministik lewat API publik).
- Probe Robolectric lokal membuktikan assertion AKTIF di JVM test ini:
  `FileTreeWalk` dimuat AppClassLoader (bukan sandbox),
  `desiredAssertionStatus=true`, `assert(false)` melempar. Jadi diagnosis
  CI (AssertionError 1x di GREEN run 2) tetap mungkin — hanya pemicunya
  yang dikoreksi.
- Test mekanisme diperbaiki (bukan dilemahkan/dihapus): kini mengunci dua
  fakta yang bisa diuji — assertion aktif + root yang hilang aman
  (tanpa throw, mengembalikan `true`). Test regresi untuk perbaikannya
  adalah `concurrentClearAndCleanupNeverThrows` (hijau). File probe
  sementara (`ProbeAssertionsTest.kt`) sudah dihapus setelah diagnosa.

## 7. Perjalanan RED → GREEN (semua angka dari XML lokal)

| Tahap | Hasil | Log |
|---|---|---|
| RED AiClient (clean build pertama) | 4 test, 3 gagal, 1 lolos (61,24 dtk test cancel menggantung; POST tanpa kunci; 401 melempar `token kedaluwarsa`) | `13-clean-aiclient.txt` |
| Targeted setelah implementasi (kompilasi gagal) | 3 error: `Tool.functionId` tidak ada (2x), `resumeWithException` tanpa import | `13-targeted.txt` |
| Targeted ke-2 | 20 test, 4 gagal: Room 3 (autoindex + key `indices` absen) + TempCache 1 (premis mekanisme salah); ConsentDestinationUiTest tidak jalan (filter method tidak cocok) | `13-targeted2.txt` |
| Targeted ke-3 (final) | **24/24 hijau** | `13-targeted3.txt`, BUILD SUCCESSFUL 7m 43d |

Per-kelas (final, hitung ulang dari XML):

| Kelas | Test | Waktu |
|---|---|---|
| `AiClientReliabilityTest` | 4/4 | 27,2 dtk |
| `UploadQueueProcessDeathTest` | 3/3 | 54,7 dtk |
| `TempCacheRaceTest` | 2/2 | 32,8 dtk |
| `Phase13RoomMigrationTest` | 3/3 | 22,6 dtk |
| `ProviderFallbackLabelsTest` | 8/8 | 0,1 dtk |
| `ConsentDestinationUiTest` (utuh, 4 test) | 4/4 | 58,5 dtk |
| **Total** | **24/24, 0 gagal, 0 skip** | |

Catatan filter: `--tests "…ConsentDestinationUiTest#method"` TIDAK memilih
test apa pun (20 test, tanpa XML kelas itu) — filter level kelas yang
dipakai di run final. Penyebab pasti tidak diselidiki (bukan blocker);
koordinator menjalankan full suite tanpa filter method.

### Kompilasi lokal rusak lalu pulih (infrastruktur)

`compileDebugUnitTestKotlin` gagal 1.003x `Unresolved reference` ke SEMUA
simbol main pada run 3, 4, dan `--info` — setelah saya menghapus
`app/build/kotlin/compileDebugUnitTestKotlin`,
`tmp/kotlin-classes/debugUnitTest`, `intermediates/javac/debugUnitTest`
(run 1–2 sebelumnya hanya gagal pada 2 error test saya sendiri, lalu 1
error inferensi). Kelas main ada (`built_in_kotlinc/.../classes/`, 2.989
file); `classes.jar` sempat ditemukan KOSONG (0 class) lalu dibuat ulang
(3.274 class) — error tetap. **Perbaikan: `gradle clean` + `--no-build-cache`**
— kompilasi lolos dan test jalan (clean build 23m 33d). Pelajaran: jangan
hapus direktori incremental Kotlin secara sepotong; bila state rusak,
`clean` penuh. Selama clean build, satu proses OOM-killed oleh VM
(`oomKills:1`) — hasil test tetap lengkap dan valid; catat sebagai
peringatan RAM (Gradle `-Xmx2g` + test executor di RAM ~6 GB).

## 8. Yang butuh CI (serahan ke koordinator — JANGAN push dari sini)

1. **Full suite**: ekspektasi **579 test** (558 baseline Fase 12 + 21 baru:
   AiClient 4, ProcessDeath 3, TempCache 2, RoomMigration 3,
   FallbackLabels 8, ConsentDestinationUiTest +1). Hitung ulang dari XML
   seperti biasa; jangan percaya angka ringkasan Gradle saja.
2. **Instrumented tests**: tidak dijalankan lokal sama sekali.
3. **KSP NPE di android-ci**: bila muncul lagi, ambil stack trace-nya —
   bandingkan dengan §6.1 (AWT thread + `BinaryFileTypeDecompilers` =
   non-fatal; thread lain = bukti baru).
4. Perintah lokal yang dipakai (untuk reproduksi):
   `gradle :app:testDebugUnitTest --tests <kelas> --no-daemon` dengan env
   proxy MITM + `GRADLE_USER_HOME=$HOME/workspace/gradle-home`
   (lihat `~/workspace/harimu-local-logs/13-targeted3.txt` untuk env lengkap).
   Bila kompilasi rusak seperti §7: `gradle clean` + `--no-build-cache`,
   jangan hapus direktori incremental sepotong.

## 9. Keputusan & handover

**Diputuskan Fase 13 (dengan bukti):**
- E-15 DIBLOKIR (§4). Translate gateway produksi 501 + kuota terpotong —
  diperbaiki urutan kuotanya (C-16), tapi translate tetap mati sampai owner
  lakukan langkah (A).
- `recoverStaleRunning()` DIPERTAHANKAN dan dibuat eksak (§3.2).
- JobQueue flaky: guard + lock DITERAPKAN (§3.3); premis mekanisme
  dikoreksi (§6.2).
- KSP NPE: tidak ada perubahan kode; dokumentasikan sebagai noise non-fatal
  (§6.1).
- Test Room diperbaiki pada dua asumsi yang salah (autoindex SQLite +
  key `indices` yang absen di 6.json) — bukan pelemahan assertion.

**Menunggu owner (JANGAN diputuskan sendiri):** K2, K5 (tetap pending);
keputusan lisensi geocoding Open-Meteo komersial (tiga opsi sudah diajukan
2026-12-01, belum dijawab); langkah (A) E-15 (`TRANSLATE_API_KEY` +
`TRANSLATE_BASE_URL` baru).

**Handover ke Fase 14:**
- Kamus v2 masih DITAHAN (G-4, Agent 17 memastikan tidak ada APK lama) —
  tidak disentuh fase ini.
- S-6/`requiresUploadConsent`: `docs/DECISIONS.md` TIDAK mengandung
  "S-6" maupun "requiresUploadConsent" (dicek 2026-12-02) — Agent 14 belum
  mencatat; bukan tugas fase ini, dicatat saja.
- Token GitHub #1 (2026-11-29) + #2 (fine-grained, 2026-12-02 02:20 WIB)
  dan Harness PAT pernah tampil di chat — pemilik sudah memerintahkan
  "BIARIN saja" (2026-12-02 ~06:13 WIB, membatalkan instruksi rotasi);
  tetap dicatat di sini agar tidak hilang.
- Dependency locking (disepakati 2026-12-01, jatuh tempo setelah Fase 10)
  masih terutang — butuh run Gradle `--write-locks` saat viable.

## 10. File diubah / dibuat (Fase 13)

**Test baru (6 file, 21 test baru + 1 metode baru di kelas existing):**

| File | Test |
|---|---|
| `app/src/test/java/com/harimu/app/AiClientReliabilityTest.kt` | 4 |
| `app/src/test/java/com/harimu/app/UploadQueueProcessDeathTest.kt` | 3 |
| `app/src/test/java/com/harimu/app/TempCacheRaceTest.kt` | 2 |
| `app/src/test/java/com/harimu/app/Phase13RoomMigrationTest.kt` | 3 |
| `app/src/test/java/com/harimu/app/ProviderFallbackLabelsTest.kt` | 8 |
| `app/src/test/java/com/harimu/app/ConsentDestinationUiTest.kt` | +1 (`dedicatedToolDenganFallback_menampilkanDestinasiFallbackDiDialog`) |

**Kode main Android:**

| File | Perubahan |
|---|---|
| `core/ai/AiClient.kt` | `blockingCall` → `suspendCancellableCoroutine`; `authed()` Idempotency-Key + perbaikan 401 (dead code → catch) |
| `core/data/SettingsRepository.kt` | `current()/aiToken()/aiInstallId()/saveAiToken()` dibuat `open` (seam test) |
| `core/cloud/UploadQueue.kt` | `activeUploads` + `claimStale` + `recoverStaleRunning()` via klaim + `processPending()` klaim-dulu |
| `core/cloud/UploadWorker.kt` | `doWork()` klaim RUNNING yatim sebelum retry |
| `core/files/FileStorageManager.kt` | `tempLock` + guard `exists()` di `clearTempCache()` |
| `core/network/ProviderFunctions.kt` | `fallbackDestinationLabels()` |
| `feature/toolscreen/ToolWorkspaceSections.kt` | `UploadConsentDialog` param `fallbackDestinations` + render |
| `feature/toolscreen/ToolScreen.kt:653` | oper `fallbackDestinationLabels(tool.id, …)` |
| `MainActivity.kt:652` | oper `fallbackDestinationLabels(pendingTool.id, …)` |
| `res/values/strings.xml:608`, `res/values-en/strings.xml:857` | `upload_consent_fallback_fmt` |

**Gateway:**

| File | Perubahan |
|---|---|
| `backend/ai-gateway/src/idempotency.ts` | Baru: lookup/store/replay idempotensi (KV) |
| `backend/ai-gateway/src/index.ts` | Lookup sebelum handler; reorder provider-sebelum-kuota (9 handler); CORS `idempotency-key` |
| `backend/ai-gateway/src/errors.ts` | `idempotency_key_reused` |
| `backend/ai-gateway/test/quota-order.test.ts` | Baru: 6 test |
| `backend/ai-gateway/test/gateway.test.ts` | +2 test translate mock, +1 test replay via SELF |

**Dokumen:**

| File | Perubahan |
|---|---|
| `docs/public-api-expansion/06-INTEGRATION-CONTRACTS.md` (v1.3) | E-15 DIBLOKIR; Adendum C-15-B; kontrak baru C-16 |
| `docs/public-api-expansion/13-IMPLEMENTATION.md` | Dokumen ini |
| `docs/public-api-expansion/13-TESTING-REPORT.md` | Laporan testing |
| `docs/public-api-expansion/13-TEST-COVERAGE-AND-GAPS.md` | Cakupan + celah |

**TIDAK di-push.** Tidak ada test yang dilemahkan, di-`@Ignore`, atau
dihapus — kecuali koreksi dua asumsi faktual yang salah di test Room dan
satu premis mekanisme di test TempCache (masing-masing dengan bukti;
assertion yang dikoreksi tetap menguji hal yang sama).

## 11. Skills & konflik

Skill repo yang dipakai: root `SKILL.md` (`harimu-android-dev`),
`android-testing`, `api-and-interface-design`, `antislop` (mode during).
`api-endpoint-creator` TIDAK PERNAH dipakai (dikarantina). Tidak ada
konflik skill. Log lokal: `~/workspace/harimu-local-logs/13-*.txt`.
