# 10 — NETWORK RELIABILITY (Audit Keandalan Jaringan & API)

Dokumen audit Fase 10. Audit membaca penuh lapisan HTTP bersama
(`HarimuHttp`, `HarimuHttpClientFactory`, `NetworkPolicy`,
`ApiError`, `ProviderChain`, `ApiCache`, `NetworkConnectivity`,
`RedactedLoggingInterceptor`, `UserAgent`, `ProviderDescriptor`,
`ProviderFunctions`, `ProviderHealthRecorder`) dan jalur unggah cloud
(`CloudUploader`, `UploadQueue`, `UploadWorker`, `CloudModels`,
`SigV4`, `AiClient`).

Status: audit selesai; perbaikan F1–F7 diimplementasikan di Fase 10
dan terverifikasi hijau pada targeted test 14/14
(dokumentasi implementasi di `10-IMPLEMENTATION.md`); F8 DITOLAK
setelah verifikasi ulang — bukan temuan (lihat di bawah).

## Temuan

### F1 — `ProviderChain.run` menelan `Error`

- Lokasi: `core/network/ProviderChain.kt:67`, `catch (Throwable)`.
- `kindOf()` memetakan `Error` (mis. `OutOfMemoryError`) menjadi
  `INVALID_RESPONSE` (fallbackable) dan mencatatnya ke kesehatan
  provider — pola anti-A5-B20 yang sudah diperbaiki Fase 9 di tempat
  lain. `Error` bukan kegagalan provider dan tidak boleh memicu
  fallback maupun dicatat sebagai kegagalan provider.
- Perbaikan: persempit catch ke `Exception`; `Error` merambat.
  `CancellationException` sudah di-rethrow duluan dan tidak berubah.

### F2 — `UploadQueue.processOne` menelan `CancellationException`

- Lokasi: `core/cloud/UploadQueue.kt`, `catch (error: Exception)`.
- Pembatalan diubah menjadi `CloudException(retryable=false)` →
  tugas FAILED + 1 percobaan hangus, padahal seharusnya tetap RUNNING
  (dipulihkan saat startup oleh `recoverStaleRunning`, F-9).
- Perbaikan: `catch (CancellationException) { throw }` sebelum catch
  umum, di `processOne` (mencakup `refreshTokenIfNeeded` dan `upload`
  yang berada dalam blok try yang sama).

### F3 — 429 tidak retryable di Drive/Dropbox/Custom REST

- Lokasi: `core/cloud/CloudUploader.kt` (`uploadDrive`,
  `uploadDropbox`, `uploadCustomRest`, `exchange`).
- Hanya S3 yang punya `|| response.code == 429`; tiga jalur lain hanya
  `>= 500`. Padahal 429 adalah sinyal rate limit sementara yang
  seharusnya bisa di-retry (C-04).
- Perbaikan: tambah `|| response.code == 429` di keempat jalur unggah
  (+ `exchange()`).

### F4 — `CloudUploader` tidak memasang `call.cancel()`

- Lokasi: `core/cloud/CloudUploader.kt`, helper `execute()` blocking
  (`client.newCall(request).execute()` tanpa wiring pembatalan).
  Tanpa ini, pembatalan unggah tidak menghentikan panggilan HTTP yang
  sedang berjalan.
- Perbaikan (final, berbeda dari rencana awal): `execute()` dijadikan
  suspend cancellation-aware memakai pola publik resmi
  `suspendCancellableCoroutine` + `invokeOnCancellation` →
  `call.cancel()`; `IOException` saat job dibatalkan disampaikan
  sebagai `CancellationException` agar antrean tidak menandai tugas
  FAILED. Dua jalan buntu yang dilewati sebelum pola final ini:
  (1) `invokeOnCompletion` biasa (pola `AiClient.blockingCall`)
  ternyata HANYA dipanggil saat job SELESAI — sementara coroutine
  terblokir di `execute()`, job tidak pernah selesai, jadi
  `call.cancel()` tidak pernah terpanggil (dibuktikan test F4:
  `CancellationException` merambat, tapi `cancelSeen` tetap false);
  (2) overload `invokeOnCompletion(onCancelling = true)` yang
  menyelesaikan itu adalah `InternalCoroutinesApi` (compile error di
  proyek ini), dan `cont.resume(Unit)` juga gagal resolve karena
  member `resume(value, onCancellation)` — dipakai
  `resumeWith(Result.success(Unit))`.
- Catatan residual: `AiClient.blockingCall` memakai pola (1) yang sama
  (plain `invokeOnCompletion`), sehingga pembatalan in-flight-nya juga
  tertunda sampai server merespons — TIDAK diubah di Fase 10 (di luar
  lingkup F4, butuh test sendiri; serahan ke Fase 13).

### F5 — `uploadS3` memuat seluruh berkas ke memori

- Lokasi: `core/cloud/CloudUploader.kt`, `uploadS3`
  (`file.readBytes()`).
- Risiko OOM untuk video ratusan MB; Drive/Dropbox sudah streaming
  (`file.asRequestBody`). Melanggar anti-pattern skill root (§8:
  jangan memuat file besar ke memori).
- Perbaikan: `SigV4.signPutHashed()` + hash SHA-256 streaming
  (buffer 8 KB) + `file.asRequestBody()`. Header yang dikirim identik
  (dibuktikan `SigV4Test` + `UploadReliabilityTest` F5b).

### F6 — `HostThrottle` check-then-record tidak atomik (TOCTOU)

- Lokasi: `core/network/NetworkPolicy.kt`, `HostThrottle.acquire()`.
- Hitung jeda dan pencatatan dalam dua critical section terpisah →
  10 pemanggil bersamaan bisa sama-sama mendapat jeda 0, melanggar
  1 req/detik (Nominatim, C-07).
- Perbaikan: reservasi slot — catat `lastRequestAt = now + wait`
  dalam lock yang sama dengan perhitungan, tidur di luar lock.
  Setelah tidur, slot sudah dijamin (tidak ada loop hitung ulang).

### F7 — retry unggah tidak menghormati `Retry-After`

- Lokasi: `core/cloud/CloudModels.kt` (`CloudException` tanpa
  `retryAfterSec`); `core/cloud/UploadQueue.kt`
  (`UploadRetryPolicy.delayMillis` tetap 2s/8s/30s).
- Perbaikan: tambah field `retryAfterSec` di `CloudException`, baca
  header `Retry-After` di jalur error unggah, dan
  `delayMillis(attempt, retryAfterSec)` memakai nilai header
  (clamp 1–30 dtk, mengikuti `RetryPolicy.retryAfterMillis` C-04).
  Tanpa header, jadwal tetap yang dipakai.

### F8 (stretch) — DITOLAK setelah verifikasi ulang: BUKAN temuan

- Premis awal audit ("`AiClient.toBinary` tanpa `ensureActive()` di
  loop baca") SALAH. `toBinary` SUDAH memanggil
  `currentCoroutineContext().ensureActive()` di tiap iterasi loop baca
  sejak sebelum Fase 10 (HEAD `6092ac6`, `AiClient.kt:644`; kini baris
  756). Ketiga loop baca di `AiClient` sudah punya `ensureActive()`
  (baris 292, 712, 756) plus satu di `blockingCall` (baris 332).
- Tidak ada perubahan kode, tidak perlu injeksi konstruktor klien.
  Dicatat sebagai koreksi audit agar tidak dikerjakan ulang di fase
  berikut.

## Keputusan audit (tidak diubah)

- `ApiCache.deleteExpired` tanpa pemanggil = **sengaja**: entri
  kedaluwarsa dipertahankan untuk offline serving (C-05 §5); jangan
  tambah pemanggilan.
- **A5-B23 (queue.json → Room): DITUNDA ke Fase 15** — C-15-A sudah
  menetapkan queue.json sebagai source of truth; `writeLocked`
  atomik (temp + renameTo); O(n) negligible; migrasi Room berisiko
  tanpa manfaat terukur.
- **A5-B29 (R-25 resumable Drive + S3 multipart >5 GB): protokol
  penuh DITUNDA ke Fase 15** — tanpa kredensial live untuk
  verifikasi, butuh state machine protokol baru + tanpa MockWebServer
  di repo; yang dikerjakan di Fase 10 hanya perbaikan sekitarnya
  (F3/F4/F5/F7).
- Idempotensi POST AiClient = risiko residual untuk Fase 13 (K3 kini
  mengizinkan uji POST live).
- `getBytes` tanpa `retryAfterSeconds` = inkonsistensi trivial,
  dilewati.
- `refreshInBackground` menelan cancellation = sengaja (Fase 9).
- `UploadWorker` tanpa `setBackoffCriteria` = hampir tak terjangkau,
  dibiarkan.

## Batasan audit

- Audit berbasis baca kode + RED test (tanpa server live): perilaku
  429/Retry-After provider nyata belum diuji terhadap server produksi
  (butuh kredensial + traffic nyata).
- Tidak ada MockWebServer di repo; test memakai interceptor OkHttp
  palsu dan `ContextWrapper` filesDir terisolasi (pola
  `UploadQueueRecoveryTest`).
- Instrumented test tidak bisa lokal (tanpa emulator/KVM) → CI/Fase 13.
