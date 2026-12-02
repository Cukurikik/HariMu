# FASE 13 — TESTING REPORT

Laporan testing Fase 13 (Agent 13, 2026-12-02). Baseline Fase 12: 558/558
hijau di CI. Dokumen pendamping: `13-IMPLEMENTATION.md` (apa yang diubah)
dan `13-TEST-COVERAGE-AND-GAPS.md` (apa yang belum teruji).

## 1. Ringkasan

| Jalur | Hasil | Bukti |
|---|---|---|
| Android terarah lokal | **24/24 hijau, 0 gagal, 0 skip** | XML `app/build/test-results/testDebugUnitTest/TEST-*.xml` |
| Gateway vitest + typecheck | **51/51 hijau, typecheck bersih** | `npm test`, `npm run typecheck` |
| ktlint (15 file) | 0 pelanggaran | check-only setelah `-F` |
| `scripts/check-secrets.sh` | OK | — |
| Full suite Android | Belum jalan — butuh CI (ekspektasi 579) | — |
| Instrumented tests | Belum jalan — butuh CI | — |

Semua angka Android di bawah adalah hitung ulang dari XML (bukan ringkasan
Gradle). Log: `~/workspace/harimu-local-logs/13-*.txt`.

## 2. Yang dijalankan lokal (terarah)

Perintah (env lengkap di `13-targeted3.txt` — proxy MITM 127.0.0.1:18080,
`GRADLE_USER_HOME=$HOME/workspace/gradle-home`, JDK 21, `--no-daemon`):

```
gradle :app:testDebugUnitTest
  --tests "com.harimu.app.AiClientReliabilityTest"
  --tests "com.harimu.app.UploadQueueProcessDeathTest"
  --tests "com.harimu.app.TempCacheRaceTest"
  --tests "com.harimu.app.Phase13RoomMigrationTest"
  --tests "com.harimu.app.ProviderFallbackLabelsTest"
  --tests "com.harimu.app.ConsentDestinationUiTest"
```

Hasil final (BUILD SUCCESSFUL, 7m 43d):

| Kelas | Test | Gagal | Skip | Waktu | Yang dibuktikan |
|---|---|---|---|---|---|
| `AiClientReliabilityTest` | 4 | 0 | 0 | 27,2 dtk | Cancel in-flight membatalkan call HTTP; POST retry + refresh 401 memakai kunci yang sama; GET tanpa kunci |
| `UploadQueueProcessDeathTest` | 3 | 0 | 0 | 54,7 dtk | Proses mati saat RUNNING → pulih + selesai; `claimStale` false saat unggah hidup, true sesudahnya; worker mengklaim RUNNING yatim, bukan retry |
| `TempCacheRaceTest` | 2 | 0 | 0 | 32,8 dtk | 200x clear balapan cleanup tanpa throw; root hilang aman + assertion aktif |
| `Phase13RoomMigrationTest` | 3 | 0 | 0 | 22,6 dtk | Migrasi 5→6 membentuk indeks deklarasi; isi 6.json cocok; fresh v6 membentuk tabel + indeks |
| `ProviderFallbackLabelsTest` | 8 | 0 | 0 | 0,1 dtk | Label fallback CORE-12/13/14/15/16, NUS-07, NUS-10, fungsi tanpa rantai → kosong |
| `ConsentDestinationUiTest` | 4 | 0 | 0 | 58,5 dtk | Dialog destinasi benar (NUS-06), fallback "Atau langsung ke: devapi.id" (NUS-07), tanpa-dialog untuk NUS-01, kartu Gelombang 2 |
| **Total** | **24** | **0** | **0** | | |

## 3. Perjalanan RED → GREEN

### 3.1 AiClientReliabilityTest — RED lalu GREEN

RED pertama (clean build, `13-clean-aiclient.txt`): 4 test, 3 gagal.

- `cancelledTranslateCancelsInFlightCall` (61,24 dtk): "translate() harus
  selesai setelah dibatalkan, bukan menggantung di call.execute()" —
  `invokeOnCompletion` lama tidak pernah memanggil `call.cancel()`.
- `postRetrySendsSameIdempotencyKey` (1,29 dtk): "POST harus membawa
  Idempotency-Key" — header belum ada.
- `post401RefreshReusesSameIdempotencyKey` (0,19 dtk): `AiException: token
  kedaluwarsa` dari `parseError` — cabang refresh 401 ternyata dead code
  (`execute()` melempar untuk semua non-2xx).
- `getSendsNoIdempotencyKey` lolos sejak awal (penjaga).

Setelah implementasi (§3.1 `13-IMPLEMENTATION.md`): 4/4 hijau (27,2 dtk —
test cancel kini selesai dalam ~1 dtk, bukan timeout 60 dtk).

### 3.2 Kegagalan kompilasi (bukan test)

Run targeted pertama gagal di `compileDebugKotlin` (3 error):
`Tool.functionId` tidak ada di interface `Tool` (yang benar `id`, 2 call
site U-06) dan `resumeWithException` tanpa import
(`kotlin.coroutines.resumeWithException`). Diperbaiki; bukan cacat desain.

### 3.3 Room + TempCache — RED lalu GREEN setelah koreksi test

Run targeted ke-2: 20 test, 4 gagal.

- `migration5To6CreatesDeclaredIndices` + `freshDatabaseVersion6…`:
  ekspektasi 2 indeks, didapat 3 — tambahan `sqlite_autoindex_api_cache_1`
  (autoindex internal SQLite untuk PRIMARY KEY TEXT `ApiCacheEntity.key`).
  Perbaikan test: `indexNames()` mengecualikan `sqlite_autoindex%`
  (yang diuji adalah indeks yang DIDEKLARASIKAN Room).
- `schema6JsonMatchesMigratedDatabase`: NPE baris 164 —
  `health["indices"]!!` padahal Room menghilangkan key `indices` (bukan
  array kosong) untuk entitas tanpa indeks (dibuktikan dari isi 6.json).
  Perbaikan test: key absen = tidak ada indeks.
- `deleteRecursivelyOnVanishedDirectoryThrowsUnderEa`: `error` null —
  premis salah (lihat §4.2). Test ditulis ulang dengan bukti bytecode.
- `ConsentDestinationUiTest` tidak jalan pada run ini: filter method
  `--tests "…#method"` tidak memilih test apa pun (tanpa XML, tanpa baris
  log). Filter level kelas dipakai di run final dan 4/4 hijau.

### 3.4 Gateway — RED lalu GREEN

- RED awal (`quota-order.test.ts`): 4 gagal / 2 lolos — translate 501
  memotong kuota 1, video-generate 501 memotong 5.
- Setelah reorder provider-sebelum-kuota + idempotensi: **51/51**
  (42 baseline + 9 baru). Satu test tambahan (replay translate via SELF /
  workerd) ditambahkan sesudahnya untuk menutup celah cakupan jalur
  workerd; tetap 51/51.

## 4. Temuan infrastruktur & koreksi

### 4.1 Kompilasi lokal rusak lalu pulih

`compileDebugUnitTestKotlin` 1.003x `Unresolved reference` (run 3, 4,
`--info`) setelah penghapusan sepotong direktori incremental Kotlin.
`classes.jar` sempat kosong (0 class). Pulih dengan `gradle clean` +
`--no-build-cache` (clean build 23m 33d). Satu proses OOM-killed oleh VM
selama clean build; hasil test tetap lengkap. Pelajaran: jangan hapus
direktori incremental sepotong.

### 4.2 Koreksi mekanisme JobQueue flaky (bukti bytecode)

- Bytecode stdlib 2.2.10: `deleteRecursively()` = `walkBottomUp().fold()`;
  konstruktor `FileTreeWalkIterator` mengawal `DirectoryState` dengan
  `isDirectory()`/`isFile()` segar → root yang hilang = walk kosong,
  TIDAK PERNAH melempar.
- Pemicu assert sebenarnya: TOCTOU di `gotoNext()` (child dir hilang
  antara cek `isDirectory()` dan konstruksi `DirectoryState`) — tidak
  bisa direproduksi deterministik lewat API publik.
- Probe Robolectric: `FileTreeWalk` dimuat AppClassLoader,
  `desiredAssertionStatus=true`, `assert(false)` melempar — assertion
  AKTIF di JVM test ini, jadi diagnosis CI tetap mungkin.
- File probe sementara dihapus setelah diagnosa.

### 4.3 KSP NPE — stack trace lokal pertama

Selama clean build, stack trace lengkap tertangkap
(`13-clean-aiclient.txt:37`): `BinaryFileTypeDecompilers.notifyDecompilerSetChange`
→ `FileDocumentManager.getInstance()` → `getApplication().getService()`
null, di thread AWT Event Dispatch (bukan thread kompilasi). Non-fatal
(build berlanjut). Detail di `13-IMPLEMENTATION.md` §6.1. NPE yang sama
muncul lagi di log probe dan build tetap berlanjut.

## 5. Yang TIDAK dijalankan (butuh CI)

1. **Full suite** (`:app:testDebugUnitTest` tanpa filter): ekspektasi 579
   test (558 + 21 baru). Tidak dicoba lokal — run terarah 24 test saja
   7m 43d; full suite dengan `forkEvery=1` akan memakan waktu jauh lebih
   lama dan berisiko OOM di VM ini (sesuai arahan brief).
2. **Instrumented tests** (`connectedDebugAndroidTest`): tidak dijalankan
   lokal sama sekali.
3. **KSP NPE di android-ci**: bila muncul, ambil stack trace-nya untuk
   dibandingkan dengan §4.3.

## 6. Aturan yang dipatuhi

- RED dulu bila memungkinkan (AiClient 3 gagal, gateway 4 gagal), lalu
  implementasi, lalu ktlint 0 + check-secrets bersih.
- Tidak ada test yang dilemahkan, di-`@Ignore`, atau dihapus. Dua koreksi
  test (Room: autoindex + key `indices` absen; TempCache: premis mekanisme)
  memperbaiki asumsi faktual yang salah dengan bukti — assertion tetap
  menguji hal yang sama.
- Tidak ada perubahan dependency/versi. Tidak ada secret di commit.
  Tidak ada push (koordinator yang menangani).
