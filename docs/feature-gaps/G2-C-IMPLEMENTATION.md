# Fase G2-C — Widget Layar Utama (Glance)

**Item laporan kesenjangan:** S-3, "mulai dari 1–2 widget kecil (sholat + job)"
**Tanggal:** 2026-12-05
**Status:** SELESAI DI DISK + TERVERIFIKASI (ktlint 0, check-secrets OK, bukti kotlinc JVM 18/18) — **BELUM PUSH, BELUM CI**

## 1. Ringkasan

Dua widget layar utama Glance, **bukan tool** — registry tetap **197 tool**, tidak ada ID baru, tidak ada count-lock yang berubah:

| Widget | Ukuran | Isi (data nyata saja) | Tap |
|---|---|---|---|
| **Sholat Berikutnya** (`PrayerWidget`) | 2×1 (180×110dp) | Slot sholat berikutnya + jam + hitung mundur + kota | Judul → layar Jadwal Sholat |
| **Job Berjalan** (`JobsWidget`) | 2×2 (180×180dp) | Job aktif + progres nyata + job terakhir selesai + jalan pintas favorit (maks. 4) | Judul → pusat Job; jalan pintas → tool itu |

Data hanya dibaca dari Room/cache aplikasi pada sinkronisasi (`WidgetSync`): jadwal sholat dari `PrayerTimesRepository.loadDetailed` (cache DAILY — jaringan paling banyak 1×/hari; cache basi tetap dilayani luring), job dari `JobDao`, favorit dari `FavoriteDao`. **Tidak ada angka simulasi** — hitung mundur dihitung saat komposisi dari epoch yang tersimpan, progres job = `JobEntity.progressPercent`, dan stempel "Diperbarui HH:mm" menunjukkan kapan data terakhir dibaca.

## 2. Verifikasi dulu — widget BENAR-BENAR baru

Grep `glance|AppWidgetProvider|GlanceAppWidget|RemoteViews|appwidget` di `app/src/main` = **0 berkas**; AndroidManifest tanpa receiver widget; katalog versi tanpa glance. G2-C benar-benar baru — bukan item "sudah jadi" seperti 4 dari 5 item G1-B.

## 3. Apa yang dibangun

### 3.1 Lapisan murni (`core/widget/`) — tanpa Glance, tanpa Room, tanpa WorkManager; diuji JVM

- **`WidgetState.kt`** (243 baris): `PrayerWidgetState` / `JobsWidgetState` / `JobSummary` / `FavoriteShortcut`; builder `buildPrayerWidgetState` (memakai `nextPrayer()` kanonis Fase 8; null bila tidak ada slot yang bisa di-parse) dan `buildJobsWidgetState` (RUNNING tertua didahulukan, kalau tidak job aktif tertua; progres dijepit 0–100; favorit dipotong ke `MAX_FAVORITE_SHORTCUTS = 4`); label bilingual murni `prayerSlotLabel` (sama persis dengan `PrayerTimesScreen.kt:213-220`) dan `jobStatusLabel` (7 status); `countdownText` (memakai `formatCountdownMinutes`), `prayerTimeText`, `formatUpdatedAt`; encode/decode `Map<String, String>` dengan `WidgetKeys` sebagai satu sumber kebenaran (judul disanitasi dari `\n`/`\u001F` saat encode; decode fail-closed — slot/epoch rusak → null untuk sholat, kunci hilang → default untuk job). `readWidgetMap` membaca kunci yang dikenal dari Glance `Preferences`.
- **`WidgetDeepLink.kt`** (47 baris): `WidgetDestination` (Prayer/Jobs/Tool), `parse` (`"prayer"` / `"jobs"` / `"tool:<id>"`; null untuk null/kosong/`"tool:"`/sampah), `WidgetDeepLinkBus` (MutableSharedFlow, pola yang sama dengan `OAuthCallbackBus`).
- **`WidgetSync.kt`** (186 baris): `WidgetSyncWorker: CoroutineWorker` (selalu `Result.success()` — sync gagal dibiarkan untuk siklus berikutnya), `schedulePeriodic` (15 menit, minimum WorkManager, `KEEP`), `request` (one-time, `KEEP`, `runCatching` — widget tidak pernah menggagalkan alur utama), `syncAllWidgets` / `buildPrayerSnapshot` / `buildJobsSnapshot` / `pushWidgetState`. **Semantik kegagalan tri-state:** `NoCity` → kunci sholat DIHAPUS (empty state, bukan data basi); `Available` → kunci ditulis; `KeepPrevious` → kunci lama DIBIARKAN. Seksi job yang gagal dibaca juga dibiarkan. `updatedAt` hanya ditulis bila seksi itu ditulis. **Pembersihan sendiri:** worker berkala membatalkan rantai periodik bila tidak ada widget terpasang (`hasAnyWidget` via `GlanceAppWidgetManager.getGlanceIds` kedua widget); widget baru menjadwalkan ulang lewat `onCreate`.

### 3.2 UI Glance (`feature/widget/`) — hanya `androidx.glance:glance-appwidget:1.2.0`, tanpa glance-material3

- **`PrayerWidget.kt`** (159 baris): `SizeMode.Responsive` 180×110 / 250×110 / 250×180; judul + tombol "Muat Ulang" (reuse `utility_refresh_btn`); baris besar slot (aksen Vermilion) + jam; hitung mundur + "• Besok" bila besok; kota + "Diperbarui HH:mm" hanya bila tinggi ≥ 140dp; empty state bila belum ada kota. `onCompositionError` → `RemoteViews` teks `widget_error`.
- **`JobsWidget.kt`** (204 baris): `SizeMode.Responsive` 180×180 / 250×180 / 250×250; job aktif (status • judul, `LinearProgressIndicator`, "%", "dan N job lain" bila > 1) / kalau tidak ada: "Terakhir: <judul> (<status>)" / kalau tidak ada juga: "Tidak ada job berjalan"; favorit (label reuse `nav_favorites` + baris 2 tombol) hanya bila lebar ≥ 250dp, baris kedua bila tinggi ≥ 240dp; "Diperbarui HH:mm" bila tinggi ≥ 140dp.
- **`WidgetTheme.kt`** (24 baris): warna siang/malam eksplisit dari token HariMu (Vermilion `#FF6B2C` aksen; latar `#FFFFFF`/`#12141A`) + 5 `TextStyle` + `DEST_KEY` (nama key = nama extra Intent).
- **`RefreshWidgetAction.kt`** (18 baris): `ActionCallback` konstruktor tanpa argumen → `WidgetSync.request(context)`; `<init>()` dijaga R8 (`proguard-rules.pro`).
- **Deep link:** `actionStartActivity(Intent(context, MainActivity::class.java), actionParametersOf(DEST_KEY to <nilai>))` — parameter mendarat sebagai extra intent dengan nama key-nya (dok. resmi `androidx.glance.appwidget.action`); library menambah URI unik otomatis sehingga PendingIntent tiap tujuan tidak tercampur.
- **`updatePeriodMillis = 0`** di kedua `widget_*_info.xml` — timer sistem MATI; pembaruan digerakkan WorkManager + hook job + tombol Perbarui + `onEnabled` saat pertama dipasang.

### 3.3 Integrasi (satu baris per titik, tanpa mengubah interface Tool)

- **`JobManager.kt`** — hook `WidgetSync.request(context)` di 9 titik: `enqueueToolJob` (kedua return: low-disk + sukses), `startInProcessJob`, `completeInProcessJob`, `failInProcessJob`, `cancelJob` (cabang in-process + akhir), `deleteJob`, `clearFinishedJobs`, `onWorkerFinished` (mencakup semua penyelesaian worker lewat `finally` di `ToolJobWorker`). **Tidak** di-hook: `updateInProcessJob` (spam per persen; start/complete sudah mencakup siklus hidup) dan `enqueueDummyJob` (jalur test).
- **`HariMuApp.kt`** — `WidgetSync.schedulePeriodic` + `request` di blok `appScope` `onCreate` (di samping `recoverPendingJobs` / `schedulePendingUploads`).
- **`MainActivity.kt`** — `handleWidgetIntent` di `onCreate` + `onNewIntent` (baca extra → parse → publish → `removeExtra` supaya rotasi tidak membuka tujuan dua kali); kolektor `LaunchedEffect(Unit)` di `HariMuRoot` setelah `openTool`: Prayer → `PrayerTimesRoute`, Jobs → `navigateToTopLevel(HISTORY)`, Tool → `ToolRegistry.findById(id)?.let { openTool(it) }` (gate consent U-01 tetap berlaku).
- **`Daos.kt`** — query aditif `JobDao.getLatestFinishedOnce()` (`status IN (SUCCEEDED, FAILED, CANCELLED, INTERRUPTED) ORDER BY completedAt DESC LIMIT 1`); tanpa perubahan skema/migrasi.
- **Manifest** — 2 receiver (`PrayerWidgetReceiver`, `JobsWidgetReceiver`), `exported=true`, filter `APPWIDGET_UPDATE`, meta-data provider. **Proguard** — keep `<init>()` untuk `ActionCallback`.
- **Dependensi** — `glance = "1.2.0"` + `androidx-glance-appwidget` di katalog versi; `implementation(libs.androidx.glance.appwidget)` di `app/build.gradle.kts`. **Tidak** ada bump compileSdk/targetSdk (36, Glance 1.2.0 menargetkan 35 — kompatibel).

### 3.4 Strings — 11 baru per locale (paritas dijaga)

`widget_prayer_title/description/tomorrow/empty`, `widget_jobs_title/description/empty/last/more`, `widget_updated_at`, `widget_error`. Reuse (tanpa string baru): `nav_favorites`, `utility_refresh_btn`. Total **1440 → 1451/1451** (dihitung dari atribut `name=` unik: 1451 kemunculan = 1451 unik di kedua locale, tanpa duplikat, tanpa selisih ID↔EN).

### 3.5 Dokumen

- `docs/LICENSES.md` — baris Glance (Apache-2.0).
- `docs/DECISIONS.md` butir **54** (bukan tool; data nyata; semantik gagal; keputusan locale; yang belum terverifikasi).
- `SKILL.md` §1 — satu baris: widget adalah permukaan, bukan tool, registry tetap 197.
- `02-KATALOG-FITUR.md` — satu baris legenda + pointer ke laporan ini.

## 4. Registry / test / strings — sebelum → sesudah

| Ukuran | Sebelum | Sesudah |
|---|---|---|
| Registry tool | 197 | **197 (tetap — widget bukan tool)** |
| @Test | 788 | **806 (target CI)** — 18 baru di `WidgetStateTest` |
| Strings ID / EN | 1440 / 1440 | **1451 / 1451** |

18 test baru (`WidgetStateTest`, JUnit4 murni seperti `NextPrayerTest`, tanpa Robolectric): builder sholat (Dzuhur berikutnya 10:00; semua lewat → Imsak besok; slot rusak → dilewati ke Ashar; semua rusak → null), label slot 8 ID/EN, hitung mundur ID/EN, builder job (RUNNING didahulukan; tertua bila tanpa RUNNING; progres dijepit 150→100 / −5→0; kosong + terakhir selesai; favorit cap 4), encode/decode round-trip (sholat; job + sanitasi newline/`\u001F` di judul), decode kunci hilang/rusak → null/default, `WidgetDeepLink.parse` (prayer/jobs/tool:/""/"tool:"/bogus/null), label status 7 ID/EN, bentuk `formatUpdatedAt` (`\d{2}:\d{2}`).

## 5. Lisensi

Glance 1.2.0 (stabil, rilis 26 Agu 2026 — developer.android.com) — **Apache-2.0**, komponen resmi AndroidX; dicatat di `docs/LICENSES.md`. Alpha 1.3.0-alpha02 TIDAK dipakai.

## 6. Validasi

| Pemeriksaan | Hasil |
|---|---|
| ktlint (`--relative`, 12 berkas .kt, `$?` langsung) | **0** setelah 1 putaran perbaikan (5 pelanggaran pertama: 2× import `provideContent` tak terpakai, `spacing-between-declarations-with-comments`, `argument-list-wrapping` + `max-line-length` di test) |
| `scripts/check-secrets.sh` | **OK** (exit 0) |
| Bukti kotlinc JVM (lapisan murni) | **kotlinc 2.2.21 exit 0 + JUnitCore OK (18 tests)** — sumber ASLI `WidgetState.kt` + `WidgetDeepLink.kt` + `NextPrayer.kt` + `WidgetStateTest.kt` dikompilasi + dijalankan; `PrayerSchedule` disalin VERBATIM dari `PrayerTimesApi.kt:16-31` (diff kosong) karena sisa berkas itu menarik HarimuHttp/OkHttp/serialization; `Preferences` dari jar datastore-preferences-core 1.1.7 di cache Gradle; artefak di `/tmp/kotlinc-proof-g2c/` |
| Cross-check API pemanggil (grep kode) | `AppDatabase.jobDao()/favoriteDao()`, `SettingsRepository.prayerLastCity(): String` (suspend), `PrayerTimesRepository.loadDetailed(): Result<CachedResult<PrayerSchedule>>`, `CachedResult.value` — semua cocok dengan pemakaian di `WidgetSync.kt` |
| Kompilasi Gradle lokal | **TIDAK diklaim** (infra VM; CI adalah verdict) |
| CI | **BELUM** — parent memverifikasi + push |

## 7. Catatan jujur — yang TIDAK bisa dibuktikan lokal / batasan

1. **Tidak ada bukti kompilasi lokal untuk kode Glance.** Jar Glance TIDAK ada di cache Gradle dan egress ke dl.google.com mati saat implementasi (curl via MITM proxy → 000). Semua API Glance diambil verbatim dari skill referensi resmi Google (`SampleGlanceWidget.kt`, `WidgetStateAndActions.kt`, `FeedCollectionGlanceWidget.kt`, `ClassicWidgetImageUpdater.kt`, XML info + proguard) + halaman referensi resmi `androidx.glance.appwidget.action` (diverifikasi: `actionStartActivity(intent, parameters)`, parameter mendarat sebagai extra keyed by key name, `actionRunCallback<T>`, tidak ada overload `actionStartActivity<T: Activity>()`). **CI adalah verdict** — bila ada satu nama API yang bergeser, CI akan menunjukkannya.
2. **Hitung mundur hanya segar tiap 15 menit** (minimum WorkManager) + tombol Perbarui; stempel "Diperbarui HH:mm" menunjukkan kapan data terakhir dibaca. Bukan hitung mundur per menit.
3. **Keputusan locale (butir 54):** teks chrome widget (`getString`) mengikuti locale perangkat (standar platform); label data (slot, status job) mengikuti `isEnglish` setelan aplikasi yang disimpan di state. Keduanya bisa berbeda bila locale perangkat ≠ bahasa aplikasi — dicatat, bukan disembunyikan.
4. **`previewLayout` hanya tampil di pemilih widget API 31+** — perangkat lama menampilkan placeholder generik, bukan preview palsu.
5. **Tidak ada test manifest/receiver** — merge manifest CI + pemilih widget adalah pemeriksaan nyata.
6. **Tidak ada hook `PrayerTimesViewModel`** (tidak punya Context; periodik 15 menit cukup untuk jadwal yang berubah 1×/hari) dan **tidak ada hook `updateInProcessJob`** (per persen; start/complete mencakup siklus hidup).
7. **Koreksi saat implementasi:** edit pertama hook low-disk mendarat di `enqueueDummyJob` (pola `upsert(failed)/return failed` cocok 2 lokasi) — dipindah ke cabang low-disk `enqueueToolJob`; dummy tetap tanpa hook sesuai desain.

## 8. Yang TIDAK dikerjakan

- Tool baru di registry (bukan tool — sengaja).
- Gelombang 3 (Berita, Kualitas Udara, Peta/Radar/Penerbangan, Keuangan, Game, Pemindai Dokumen — DITAHAN).
- Catatan & Todo Lokal dan Flashcard (menunggu keputusan grup baru vs CORE dari owner).
- glance-material3 / GlanceTheme (warna eksplisit dari token HariMu).
- `updatePeriodMillis` (timer sistem mati dengan sengaja).
- ETA job (hanya % progres nyata — ETA butuh estimasi kecepatan yang tidak dimiliki semua tool).
- Jalan pintas tool di widget Sholat (di luar scope S-3).

## 9. File

**Baru (12 + laporan ini = 13):**

- `app/src/main/java/com/harimu/app/core/widget/WidgetState.kt` (243 baris)
- `app/src/main/java/com/harimu/app/core/widget/WidgetDeepLink.kt` (47 baris)
- `app/src/main/java/com/harimu/app/core/widget/WidgetSync.kt` (186 baris)
- `app/src/main/java/com/harimu/app/feature/widget/WidgetTheme.kt` (24 baris)
- `app/src/main/java/com/harimu/app/feature/widget/RefreshWidgetAction.kt` (18 baris)
- `app/src/main/java/com/harimu/app/feature/widget/PrayerWidget.kt` (159 baris)
- `app/src/main/java/com/harimu/app/feature/widget/JobsWidget.kt` (204 baris)
- `app/src/main/res/xml/widget_prayer_info.xml`
- `app/src/main/res/xml/widget_jobs_info.xml`
- `app/src/main/res/layout/widget_prayer_preview.xml`
- `app/src/main/res/layout/widget_jobs_preview.xml`
- `app/src/test/java/com/harimu/app/WidgetStateTest.kt` (237 baris, 18 test)
- `docs/feature-gaps/G2-C-IMPLEMENTATION.md` (laporan ini)

**Diubah (14):** `gradle/libs.versions.toml`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/proguard-rules.pro`, `app/src/main/java/com/harimu/app/core/data/Daos.kt`, `app/src/main/java/com/harimu/app/core/jobs/JobManager.kt`, `app/src/main/java/com/harimu/app/HariMuApp.kt`, `app/src/main/java/com/harimu/app/MainActivity.kt`, `app/src/main/res/values/strings.xml`, `app/src/main/res/values-en/strings.xml`, `docs/LICENSES.md`, `docs/DECISIONS.md` (butir 54), `SKILL.md` §1, `02-KATALOG-FITUR.md`.
