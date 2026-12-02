# FASE 13 — TEST COVERAGE AND GAPS

Cakupan test Fase 13 (Agent 13, 2026-12-02): apa yang ditambah, apa yang
teruji, dan apa celahnya. Baseline Fase 12: 558 test.

## 1. Test baru Fase 13 (21 test)

| File | Jumlah | Area |
|---|---|---|
| `AiClientReliabilityTest.kt` | 4 | Idempotensi POST + pembatalan in-flight (sisa Fase 10) |
| `UploadQueueProcessDeathTest.kt` | 3 | Proses mati saat RUNNING; klaim eksak; worker klaim |
| `TempCacheRaceTest.kt` | 2 | Race `clearTempCache` vs `cleanupJobTemp` (item 8) |
| `Phase13RoomMigrationTest.kt` | 3 | Migrasi Room v6 + skema 6.json (G-5) |
| `ProviderFallbackLabelsTest.kt` | 8 | Label fallback dialog consent (U-06) |
| `ConsentDestinationUiTest.kt` | +1 | Dialog fallback NUS-07 (U-06) |
| **Total baru** | **21** | Ekspektasi full suite CI: **579** |

Semua 21 teruji hijau lokal (24/24 termasuk 3 test existing di
`ConsentDestinationUiTest` yang ikut dijalankan).

## 2. Cakupan per area

### 2.1 Teruji langsung (unit, Robolectric)

- **AiClient**: cancel in-flight (interceptor menggantung 30 dtk, dibatalkan
  → `CancellationException`, call terlihat dibatalkan); retry IOException
  memakai kunci yang sama; refresh 401 memakai kunci yang sama; GET tanpa
  kunci. Yang TIDAK teruji: retry pada 5xx `retryable` dengan kunci yang
  sama (jalur sama — request yang sama dipakai ulang — tapi tidak ada test
  khusus); perilaku kunci pada upload multipart (gateway mengecualikan
  sidik jari multipart; klien tetap mengirim kunci — tidak ada test).
- **UploadQueue/Worker**: kematian proses disimulasikan eksak (cancel
  `processOne` di tengah unggah, jalur F2 → RUNNING tertinggal); klaim
  ditolak saat unggah hidup, diterima sesudahnya; klaim kedua false;
  worker memproses RUNNING yatim (tanpa config cloud → FAILED, bukan
  retry). Yang TIDAK teruji: dua worker bersamaan mengklaim tugas yang
  sama (WorkManager KEEP + klaim mutex membuat ini tidak mungkin di satu
  proses — tidak ada test konkurensi antar-worker); `processPending()`
  klaim-dulu (tidak ada test khusus — jalurnya sama dengan
  `recoverStaleRunning()` yang teruji).
- **FileStorageManager**: 200 iterasi clear balapan cleanup + deleter
  thread tanpa throw; root hilang aman + assertion aktif. Yang TIDAK
  teruji: reproduksi deterministik pemicu assert yang sebenarnya (TOCTOU
  `gotoNext()`) — tidak mungkin lewat API publik (lihat §3.1).
- **Room v6**: indeks deklarasi terbentuk setelah migrasi 5→6; DAO baru
  bisa dipakai; isi 6.json (versi 6, 8 entitas, kolom + indeks
  `api_cache`/`provider_health`); fresh v6 membentuk tabel + indeks + DAO.
  Yang sudah teruji di Fase 7 dan TIDAK diulang: data legacy utuh setelah
  migrasi, operasi DAO dasar (`Phase7RoomMigrationTest`).
- **U-06**: label fallback untuk CORE-12/13/14/15/16, NUS-07, NUS-10,
  fungsi tanpa rantai → kosong; dialog menampilkan "Atau langsung ke:
  devapi.id" untuk NUS-07. Yang TIDAK teruji: dialog untuk CORE-13/14
  (jalur ToolScreen, bukan dedicated) — labelnya teruji di unit, render
  dialognya hanya teruji untuk NUS-07.

### 2.2 Teruji langsung (gateway, vitest)

- Replay idempotensi (node-env + workerd/SELF), 422 kunci dipakai ulang
  dengan body berbeda, tanpa potong kuota pada replay, kuota tidak
  terpotong pada 501 (translate + video-generate), translate mock 200/400.
  Total gateway: 51/51 (42 baseline + 9 baru).
- Yang TIDAK teruji: replay respons BINER (base64, batas 8 MB) — tidak ada
  test; race dua retry bersamaan dalam milidetik yang sama (jendela KV
  non-atomik, didokumentasikan di C-16 sebagai batas jujur); TTL 24 jam
  (tidak bisa ditunggu); perilaku klien lama tanpa header di sisi gateway
  (kompatibilitas mundur — implisit, tidak ada test eksplisit).

### 2.3 Teruji live (probe manual, bukan test otomatis)

- E-15: LibreTranslate POST tanpa key → 400 (DIBLOKIR); LanguageTool
  `/v2/check` → 200; gateway `/v1/translate` produksi → 501 +
  kuota terpotong (lalu diperbaiki urutannya). MyMemory tidak terjangkau
  dari VM — status tidak diketahui.
- KSP NPE: stack trace lokal (AWT thread, non-fatal).

## 3. Celah yang diketahui

### 3.1 Celah yang harus ditutup CI

1. **Full suite 579 test** belum jalan di mana pun (lokal hanya 24
   terarah). Risiko utama: regresi di 558 test existing akibat perubahan
   AiClient/UploadQueue/FileStorageManager/dialog — perubahan menyentuh
   jalur yang dipakai luas (`authed()` dipakai semua fitur AI;
   `clearTempCache()` dipakai startup; `UploadConsentDialog` dipakai
   semua tool consent).
2. **Instrumented tests** belum jalan sama sekali.
3. **KSP NPE di android-ci**: bila muncul di thread selain AWT, itu bukti
   baru — laporkan stack trace-nya.

### 3.2 Celah yang tidak bisa ditutup test (didokumentasikan)

1. **TOCTOU `FileTreeWalk.gotoNext()`**: pemicu assert yang sebenarnya
   (child dir hilang antara cek `isDirectory()` dan konstruksi
   `DirectoryState`) tidak bisa direproduksi deterministik. Perbaikan
   (lock + guard) menutup race di level aplikasi; test konkurensi adalah
   regresi terbaik yang tersedia.
2. **KV idempotensi non-atomik**: dua retry bersamaan dalam milidetik
   yang sama masih bisa lolos berdua. Butuh Durable Object untuk
   atomik — di luar lingkup.
3. **E-15**: tidak ada provider translate tanpa-key yang terverifikasi.
   Jalur (A) butuh tindakan owner (server-side); jalur (B) butuh fase
   berikutnya.
4. **KSP NPE upstream**: perbaikan berada di KSP/IntelliJ, bukan di repo
   ini. `ksp.incremental=false` kandidat eksperimen CI yang belum
   terverifikasi.

### 3.3 Celah cakupan test yang disengaja dibiarkan

- Retry 5xx dengan kunci idempotensi yang sama: jalur kode identik
  dengan retry IOException yang teruji (request yang sama dipakai ulang).
- `processPending()` klaim-dulu: jalur klaim yang sama dengan
  `recoverStaleRunning()` yang teruji.
- Render dialog fallback untuk CORE-13/14 (jalur ToolScreen): label
  teruji unit; render hanya teruji untuk NUS-07 (jalur MainActivity).
  Bila Fase 14 menyentuh dialog ini, tambah test render CORE-13.
- Replay biner gateway + TTL 24 jam: tidak teruji (lihat §2.2).

## 4. Regresi yang perlu diperhatikan CI

Perubahan Fase 13 yang paling berisiko regresi (urut dari yang paling luas
dampaknya):

1. `AiClient.authed()` — SEMUA fitur AI lewat sini. Bila 401-handling baru
   salah, semua fitur gateway yang tokennya kedaluwarsa akan gagal dengan
   cara baru (bukan `token kedaluwarsa` langsung, tapi sesudah satu refresh).
   Perhatikan test AI existing di full suite.
2. `AiClient.blockingCall()` — semua panggilan HTTP gateway. Bila
   `suspendCancellableCoroutine` salah, cancel bisa menelan respons atau
   membocorkan socket.
3. `UploadQueue.recoverStaleRunning()` + `processPending()` — startup +
   retry manual. Bila klaim salah, tugas RUNNING yang hidup bisa direset.
4. `UploadWorker.doWork()` — bila klaim salah, worker bisa memproses
   tugas yang sedang diunggah proses lain.
5. `FileStorageManager.clearTempCache()` — startup (`autoCleanTemp`) +
   tearDown banyak test. Bila lock salah, deadlock startup.
6. `UploadConsentDialog` — semua tool consent. Bila `fallbackDestinations`
   salah, dialog menampilkan baris yang salah (kosong secara default —
   aman).
