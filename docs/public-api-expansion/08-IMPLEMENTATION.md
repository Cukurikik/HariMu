# Fase 8 — Existing Feature Improvement (IMPLEMENTATION)

> Status: **SELESAI** (verifikasi penuh lihat §10).
> Tanggal: 2026-12-01. Agen: Agent 8. Basis: working tree setelah Fase 7C
> (registry 191 tool, full suite 505/505, ktlint 0, lint 0 error).
> Tidak ada commit/push (sesuai direktif Big Task — tidak ada instruksi push).

## 0. Ringkasan

Fase 8 memperbaiki empat fitur existing, tanpa tool baru dan tanpa perubahan
perilaku yang tidak diminta:

| Item | Status | Ringkas |
|---|---|---|
| **B-01** CORE-13 Kurs — riwayat + time-series | **SELESAI** | Frankfurter v2 diuji live dulu; parameter 7/30 hari; grafik garis Canvas; riwayat ECB-only + cache 12 jam |
| **G-04** Aksi terstruktur pada `ToolProgress.Failed` | **SELESAI** | Tombol "Coba provider lain" di ToolScreen; override tersimpan sama seperti kartu diagnostik F-11 |
| **G-05** Kartu onboarding gateway | **SELESAI** | `GatewayOnboardingCard` di Beranda (bila gateway belum diatur) + Pengaturan (selalu) |
| **C-07** Bertahap — CORE-11/12/13/14 tanpa gateway | **SELESAI SEBAGIAN (terdokumentasi)** | Yang bisa dikerjakan tanpa keputusan K-held sudah selesai di 7B/7C + diverifikasi di sini; sisa E-15/E-16 tertahan K3/K1 (owner) |

Tidak ada perubahan registry: tetap **191 tool** (`ToolRegistry.kt` tidak
disentuh untuk registrasi baru).

---

## 1. B-01 — Riwayat + time-series kurs (CORE-13)

### 1.1 Verifikasi endpoint live DULU (wajib, sebelum membangun)

Endpoint time-series Frankfurter v2 **belum pernah diuji live di Fase 2** —
diuji di sini sebelum satu baris kode pun ditulis (2026-12-01 ~09:20 WIB):

| Probe | Hasil |
|---|---|
| `GET /v2/rates?from=EUR&to=USD&start=…&end=…` | **422** `{"status":422,"message":"unknown parameter: start, end"}` — parameter `start`/`end` tidak dikenal |
| Docs `https://api.frankfurter.dev/docs` (200, 52.836 B) | Parameter time-series adalah `from`/`to` (tanggal), plus `base`, `quotes`, `group=week\|month`, `providers`, `expand=providers`; juga `/v2/rate/{base}/{quote}`, `/v2/currencies`, `/v2/providers`; gratis termasuk produk komersial; blended rate adalah perhitungan Frankfurter sendiri; histori sejak 1948 |
| `GET /v2/rates?from=2026-11-20&to=2026-11-30&base=EUR&quotes=USD` | **200, 694 B, 11 baris** `[{date,base,quote,rate}]` (20 Nov: 1,0987 … 30 Nov: 1,0938 — termasuk akhir pekan, karena default blended) |
| Sama + `providers=ecb` | **200, 441 B, 7 baris** (hari kerja saja: 20, 23–27, 30 Nov; 30 Nov ECB 1,0894 — **sama dengan nilai `latest` v1 yang dicatat Fase 2**) |

**Keputusan yang dicatat:** riwayat memakai `providers=ecb` agar kurs hari
ini (v1, sumber ECB) dan riwayatnya berasal dari sumber yang sama. Default
v2 (blended) berbeda sedikit (30 Nov: blended 1,0938 vs ECB 1,0894) — memakai
blended akan membuat titik terakhir grafik tidak cocok dengan angka konversi.

### 1.2 Yang dibangun

- **`core/ai/FrankfurterHistoryApi.kt`** (baru):
  `RateHistoryPoint(date, rate)`; `rateHistoryWindow(days, today)` — fungsi
  murni penghitung jendela tanggal; `HttpFrankfurterHistoryApi` dengan
  `history()` + `historyRaw()` (untuk penyimpanan body mentah ApiCache);
  `FrankfurterHistoryJson.parse` — memfilter rate null/non-finite/non-positif,
  mengurutkan menurut tanggal, `check` bila series kosong (series kosong
  adalah masalah data provider, bukan kesalahan pemakaian).
- **Parameter rentang:** `DropdownParam("range", "Riwayat (hari)", …,
  ["7","30"], "7")` di `exchangeRateTool()` (`AiCloudTools.kt`). Default 7
  hari; 30 hari tersedia. ECB hanya punya data hari kerja — rentang 7 hari
  menghasilkan ~5 titik, 30 hari ~21 titik.
- **Cache:** riwayat diambil lewat `ctx.apiCache.getOrFetch(
  key("CORE-13","history",base,target,days), "CORE-13",
  "frankfurter-direct", CacheTtlClass.RATES, …)` — TTL 12 jam, sama seperti
  kurs. Cache basi dilabeli "(data basi)"/"(stale data)".
- **Kegagalan riwayat tidak pernah menggagalkan konversi** — dicatat sebagai
  "Riwayat kurs tidak tersedia (…)" di output teks. Konversi tetap berhasil
  dengan kurs hari ini.
- **Output teks** (catatan tahan lama): header
  `Riwayat {from} s.d. {to} • Frankfurter (ECB)` + satu baris
  `date: rate` per titik. Grafik **tidak** disimpan ke Riwayat — saat hasil
  dibuka ulang dari Riwayat hanya tabel yang tampil (keputusan sadar: grafik
  adalah tampilan live, tabel adalah catatan).
- **Grafik:** `feature/toolscreen/TimeSeriesChart.kt` (baru) — Canvas Compose,
  160dp, gridline, area fill, titik pertama/terakhir, label min/maks +
  tanggal pertama/terakhir, `testTag="time_series_chart"`, TalkBack
  contentDescription berisi judul + min/maks. Tidak merender apa pun bila
  < 2 titik. **Tanpa dependency chart baru.**
- **Kontrak:** `ToolModels.kt` — `ChartPoint(label, value)` +
  `ToolResult.chartSeries: List<ChartPoint>?` + `chartTitle: String?`
  (opsional, default null — tidak mengubah tool lain).
  `ToolResultExportHandlers.kt` `DetailedResultView` merender
  `TimeSeriesChart` setelah `ToolResultCard` bila series ≥ 2 titik.

### 1.3 Uji

`CurrencyHistoryTest.kt` (baru, 6 test, fixture live 11 baris disematkan):
jendela 7/30 hari, parse blended + ECB-only, filter rate buruk, series
kosong → `IllegalStateException`, chartSeries ≥ 2 titik.
Run pertama gagal 1 test (`require` → `IllegalArgumentException`, test
mengharapkan `IllegalStateException`); parser diubah ke `check(...)`;
run kedua **6/6 hijau** (`8-history-tests2.txt`, 1m 49s).

### 1.4 Batasan B-01

- ECB = hari kerja saja; akhir pekan tidak ada titik (bukan bug — sesuai
  sumber). Rentang 7 hari ≈ 5 titik.
- Riwayat selalu ECB-only (keputusan §1.1); tidak ada pilihan provider
  riwayat — provider riwayat mengikuti provider konversi bila `gateway-rates`
  gagal? **Tidak** — riwayat selalu dari Frankfurter langsung; bila
  konversi memakai Currency-api, riwayat tetap Frankfurter ECB (dicatat di
  teks sebagai "Frankfurter (ECB)").
- Grafik hanya di tampilan hasil saat itu; Riwayat hanya menyimpan tabel.
- `providers=ecb` mengasumsikan parameter `providers` v2 stabil (tercatat
  di docs resmi v2 saat verifikasi).

---

## 2. G-04 — Aksi terstruktur pada `ToolProgress.Failed`

### 2.1 Temuan arsitektur (audit sebelum membangun)

- `ToolProgress.Failed` sebelumnya hanya membawa `String` (error). Tidak ada
  jalan dari kegagalan ke aksi perbaikan.
- **Tool yang memakai network berjalan lewat WorkManager**
  (`ToolViewModel.shouldUseWorker` = true untuk `requiresNetwork`) — jadi
  status Failed untuk CORE-13 dkk. datang dari `JobEntity` yang diamati
  (`applyObservedJob`, cabang `STATUS_FAILED`), **bukan** dari `.catch`
  in-process. Aksi harus dipasang di kedua jalur.
- `ToolJobWorker.runRealTool` sudah meneruskan `settings` ke `ToolContext`,
  jadi override provider F-11 **sudah dihormati** di eksekusi worker — tidak
  perlu plumbing baru lewat job record.
- 7 id provider di daftar diagnostik F-11 cocok dengan id langkah rantai
  yang sebenarnya (diverifikasi satu per satu: NUS-07, CORE-16, CORE-15,
  CORE-12, CORE-13, CORE-14, NUS-10).

### 2.2 Desain

Aksi dihitung di ViewModel dari **katalog bersama + override saat ini** —
tidak ada internals rantai yang perlu mengalir lewat job record:

- **`core/network/ProviderFunctions.kt`** (baru): `OverrideFunction`,
  `OVERRIDE_FUNCTIONS` (7 fungsi: NUS-07, CORE-16, CORE-15, CORE-12,
  CORE-13, CORE-14, NUS-10 — masing-masing dengan `displayName`),
  `failureActionFor(toolId, override)`.
- **`ToolModels.kt`:** `ProviderAlternative(providerId, displayName)` +
  `ToolFailureAction.TryOtherProvider(functionId, alternatives,
  currentOverrideProviderId)` +
  `ToolProgress.Failed(error, action: ToolFailureAction? = null)`
  (default null — semua konstruksi `Failed` lama tetap kompilasi).
- **Kartu diagnostik F-11 dimigrasikan ke katalog bersama**
  (`ApiDiagnosticsCard.kt`): definisi `OverrideFunction`/`OVERRIDE_FUNCTIONS`
  privat dihapus; label chip kini memakai `displayName`, bukan providerId
  mentah (perubahan label saja).
- **UI** (`ToolProgressComponents.kt`): `ToolProgressState.Failed` mendapat
  `action`; `ProgressCallbacks` mendapat
  `onTryProvider: ((String) -> Unit)?` ("" = kembali ke otomatis);
  `FailedProgressCard` mendapat tombol "Coba provider lain"
  (`testTag="try_other_provider_button"`, ikon `SwapHoriz`) yang membuka
  `FlowRow` chip inline: chip Otomatis
  (`testTag="try_provider_auto_chip"`) + satu chip per provider
  (`testTag="try_provider_chip_{providerId}"`) + catatan persistensi.
  `toProgressState()` memetakan aksi.
- **ViewModel** (`ToolViewModel.kt`):
  - `toUiProgressState()` meneruskan `progress.action`.
  - `failureActionForCurrentTool()` (suspend): baca override dari Settings,
    panggil `failureActionFor`; null bila tool bukan tool rantai. Aksi
    dihitung **sebelum** `_state.update {}` — suspend tidak boleh dipanggil
    di dalam lambda update (bukan suspend); ini sempat ditulis salah lalu
    diperbaiki sebelum kompilasi.
  - Aksi dipasang di 4 situs kegagalan: cabang `STATUS_FAILED` di
    `applyObservedJob`; cabang enqueue worker FAILED; `.catch` in-process;
    cabang `collect` `Failed` (mempertahankan `p.action` bila sudah ada,
    bila tidak dihitung ulang).
  - **Tidak** dipasang di cabang low-disk (bukan kegagalan provider).
  - `retryWithProvider(providerId, isEnglish)`: set/clear override F-11
    (persisten, sama seperti kartu diagnostik), lalu `retry()`. Dipanggil
    dari kedua layout `ToolScreen.kt` (lebar + sempit) lewat
    `onTryProvider = { providerId -> vm.retryWithProvider(providerId,
    isEnglish) }`.

### 2.3 Uji

`ToolFailureActionTest.kt` (baru, 7 test, ditulis RED sebelum implementasi):
integritas katalog (≥ 2 provider/fungsi, id unik, display name non-blank),
kasus `failureActionFor` (tanpa override, provider dipaksa, override tidak
dikenal → null, tool non-rantai → null), `ToolProgress.Failed.toProgressState()`
mempertahankan aksi. **7/7 hijau** bersama CurrencyHistoryTest
(`8-g04-tests.txt`, BUILD SUCCESSFUL 4m 41s, total 13 test).

### 2.4 Batasan G-04

- Tombol hanya muncul untuk 7 fungsi rantai di katalog; tool gagal lain
  (mis. tool cloud AI) tetap hanya menampilkan pesan + Coba Lagi.
- Override bersifat persisten (sama seperti kartu diagnostik) — pengguna
  yang memilih provider lalu lupa dapat mengira tool "macet" di provider itu;
  kartu diagnostik + catatan di bawah chip menjelaskan cara mengembalikannya.
  (Fase 12 dapat mempertimbangkan override sekali-pakai bila diinginkan.)
- Aksi dihitung saat kegagalan terjadi; bila override diubah di Pengaturan
  saat ToolScreen masih menampilkan Failed lama, aksi tidak di-refresh
  sampai eksekusi berikutnya.

---

## 3. G-05 — Kartu onboarding gateway

- **`core/design/GatewayOnboardingCard.kt`** (baru): kartu bersama.
  Isi (fakta, sesuai C-07): gateway aktif di host X / belum diatur; tool
  cloud seperti Terjemah dan Cuaca memakai gateway; Kurs dan Kamus tetap
  berfungsi tanpa gateway lewat fallback langsung. Warna info bila
  terkonfigurasi, warning bila belum. `testTag="gateway_onboarding_card"`;
  tombol "Buka Pengaturan" (`testTag="gateway_onboarding_open_settings_button"`)
  hanya bila `onOpenSettings` diberikan.
- **Beranda** (`HomeScreen.kt`): param baru `gatewayUrl: String = ""` dan
  `onOpenSettings: (() -> Unit)? = null`; kartu tampil **hanya bila gateway
  belum diatur** (setelah diatur, kartu sudah menjalankan tugasnya), di
  antara seksi "Baru" dan header grup — dan tidak tampil saat pencarian
  aktif (cabang non-search). `MainActivity.kt` meneruskan
  `settings.aiGatewayUrl` + navigasi ke Pengaturan.
- **Pengaturan** (`SettingsScreen.kt`): kartu tampil **selalu**, tepat di
  atas kolom URL gateway (tanpa tombol — kolomnya ada tepat di bawah).
- String di kedua locale (`gateway_onboarding_body_configured_fmt`,
  `gateway_onboarding_body_missing`; memakai kembali
  `tool_ai_gateway_card_title` "AI Gateway" dan `tool_ai_open_settings`).
- Verifikasi: kompilasi (`8-compile.txt`, BUILD SUCCESSFUL 1m 40s) + full
  suite (§10). Tidak ada test Compose khusus — repo tidak punya
  `ui-test-junit4` (sama seperti 7B/7C); testTag disiapkan untuk CI/Fase 13.
  Catatan lint: urutan parameter `modifier` sempat melanggar
  `ModifierParameter` (bukan parameter opsional pertama) — diperbaiki,
  lint kembali ke baseline 322 warning (§10).

---

## 4. C-07 (bertahap) — CORE-11/12/13/14 tanpa gateway

F3-C-07: keempat tool memakai `ctx.aiOrFail()` — tanpa gateway, semuanya
gagal dengan `ai_not_configured`, padahal provider hulunya punya jalur
langsung tanpa kunci yang sudah VERIFIED.

### 4.1 Yang sudah selesai (diverifikasi ulang di Fase 8, bukan dibangun ulang)

| Tool | Tanpa gateway | Penanda sumber di hasil |
|---|---|---|
| CORE-13 Kurs (E-01/E-02, 7B/7C) | ✅ gateway → Frankfurter langsung → Currency-api | ✅ "Sumber: via gateway" / "Sumber: langsung, Frankfurter (api.frankfurter.dev)" / "Sumber: langsung, Currency-api (cdn.jsdelivr.net)" — `AiCloudTools.kt:783-792` |
| CORE-14 Kamus (E-03/E-04, 7B/7C) | ✅ gateway → Free Dictionary langsung → Wiktionary | ✅ "Sumber: via gateway" / "Sumber: langsung, Free Dictionary API" — `AiCloudTools.kt:939-948` |
| CORE-11 Terjemah (E-15) | ❌ tertahan K3 | — |
| CORE-12 Cuaca (E-16) | ❌ tertahan K1 | — |

### 4.2 Yang dikerjakan Fase 8 untuk C-07

- **Audit kejujuran kegagalan:** CORE-11/CORE-12 masih gagal jujur lewat
  `aiOrFail()` → `AiException(ai_not_configured)` (tidak ada fallback
  palsu, tidak ada data diam-diam salah). Jalur `translateTool`/`weatherTool`
  dikonfirmasi memakai `aiOrFail()` (`AiCloudTools.kt:530, 581`).
- **Bagian user-facing C-07 = kartu G-05 (§3):** pengguna baru kini
  dijelaskan di Beranda/Pengaturan tool mana yang butuh gateway dan mana
  yang tidak — sebelum ini, satu-satunya petunjuk adalah pesan error
  `ai_not_configured` setelah tool gagal.
- **Tidak ada perubahan kontrak:** `06-INTEGRATION-CONTRACTS.md` sudah
  mencatat E-15/E-16 sebagai tertunda (baris 210-212) dan rantai fallback di
  C-06 (baris 193-194); tidak ada baris kontrak yang perlu diubah di Fase 8.

### 4.3 Sisa C-07 — tertahan keputusan owner (JANGAN diputuskan agen)

- **E-15 (K3):** LibreTranslate langsung — POST `/translate` belum diuji
  live. Butuh keputusan owner untuk menguji POST + mengaktifkan jalur
  langsung CORE-11. (Fase 13 dapat menguji POST-nya; keputusan aktivasi
  tetap owner.)
- **E-16 (K1):** Open-Meteo langsung — hanya non-komersial (CC BY 4.0).
  Butuh keputusan komersial owner sebelum CORE-12 diberi jalur langsung.
  Sampai ada keputusan, CORE-12 tetap gateway-only dan B-06 tetap ditahan.

---

## 5. Yang TIDAK dikerjakan (di luar scope, sesuai brief)

- **B-06** prakiraan per jam/harian — ditahan K1. Tidak diimplementasikan.
- **B-02, B-03, B-04, B-05, B-08, B-09** — sudah selesai di Fase 7.
  **B-07** — batal (sudah ada).
- **K1–K5, semua P2, E-14** (ditolak Fase 4), **A-15/A-16/A-17** (menunggu
  keputusan wave Agent 0).
- **Rilis Kamus v2 / dictionary v2** — tetap ditahan (G-4, Agent 17).
- **E-09 BigDataCloud** — ditolak 7C, tidak dicoba lagi.
- **Tidak ada tool baru** — registry tetap 191.

---

## 6. Keputusan & penyimpangan

1. **Riwayat ECB-only, bukan blended** (§1.1) — agar titik terakhir grafik
   cocok dengan angka konversi (v1 ECB). Didukung data probe live.
2. **Grafik live-only; tabel di Riwayat** (§1.2) — `ToolResult` menyimpan
   `chartSeries` untuk tampilan saat itu; catatan Riwayat tetap teks.
   Alasan: Riwayat adalah catatan tahan lama; grafik adalah visualisasi
   sesaat.
3. **Aksi gagal dihitung di ViewModel, bukan lewat job record** (§2.2) —
   override sudah dihormati worker; tidak perlu mengubah skema job.
4. **Override persisten, bukan sekali-pakai** (§2.2) — konsisten dengan
   kartu diagnostik F-11; sekali-pakai dicatat sebagai opsi Fase 12.
5. **Kartu G-05 hanya di Beranda bila gateway kosong** (§3) — setelah
   diatur, kartu tidak lagi memberi nilai.
6. **Parser riwayat: `check` bukan `require`** (§1.3) — series kosong adalah
   masalah data provider (`IllegalStateException`), bukan argumen pemanggil.
7. **Konflik skill:** `api-and-interface-design` mencontohkan Retrofit/Hilt/
   UseCase; repo ini memakai Room DAO + Repository + manual AppContainer DI
   (Fase 6) — dokumen Fase 6 menang. `android-testing` menyarankan
   Compose v2 test APIs — tidak tersedia di repo (tanpa `ui-test-junit4`);
   testTag disiapkan untuk CI. `antislop` mode `during` aktif sepanjang
   fase; tidak ada konflik material yang ditemukan. `api-endpoint-creator`
   tidak pernah dipakai (dikarantina).

---

## 7. File diubah / dibuat

Dibuat (6):

- `app/src/main/java/com/harimu/app/core/ai/FrankfurterHistoryApi.kt`
- `app/src/main/java/com/harimu/app/feature/toolscreen/TimeSeriesChart.kt`
- `app/src/main/java/com/harimu/app/core/network/ProviderFunctions.kt`
- `app/src/main/java/com/harimu/app/core/design/GatewayOnboardingCard.kt`
- `app/src/test/java/com/harimu/app/CurrencyHistoryTest.kt`
- `app/src/test/java/com/harimu/app/ToolFailureActionTest.kt`

Diubah (12):

- `app/src/main/java/com/harimu/app/core/toolapi/ToolModels.kt` (ChartPoint,
  chartSeries/chartTitle, ProviderAlternative, ToolFailureAction,
  Failed.action)
- `app/src/main/java/com/harimu/app/feature/tools/AiCloudTools.kt`
  (parameter range + riwayat B-01 di exchangeRateTool)
- `app/src/main/java/com/harimu/app/feature/tools/ToolResultExportHandlers.kt`
  (render TimeSeriesChart di DetailedResultView)
- `app/src/main/java/com/harimu/app/feature/settings/ApiDiagnosticsCard.kt`
  (migrasi ke katalog ProviderFunctions bersama)
- `app/src/main/java/com/harimu/app/feature/toolscreen/ToolProgressComponents.kt`
  (Failed.action, onTryProvider, chip provider)
- `app/src/main/java/com/harimu/app/feature/toolscreen/ToolViewModel.kt`
  (aksi gagal di 4 situs + retryWithProvider + toUiProgressState)
- `app/src/main/java/com/harimu/app/feature/toolscreen/ToolScreen.kt`
  (onTryProvider di kedua layout)
- `app/src/main/java/com/harimu/app/feature/home/HomeScreen.kt`
  (param gatewayUrl/onOpenSettings + item kartu G-05)
- `app/src/main/java/com/harimu/app/MainActivity.kt`
  (teruskan gatewayUrl + onOpenSettings ke HomeScreen)
- `app/src/main/java/com/harimu/app/feature/settings/SettingsScreen.kt`
  (item kartu G-05 di atas kolom URL gateway)
- `app/src/main/res/values/strings.xml` + `values-en/strings.xml`
  (chart_min_max_fmt, failure_try_other_provider,
  failure_provider_choice_note, gateway_onboarding_body_configured_fmt,
  gateway_onboarding_body_missing)

Tidak disentuh: `ToolRegistry.kt` (registrasi), `.github/workflows/*`,
kontrak dormant (`requiresModel`, `heavyBackground`, `downloadUrls`),
versi dependency.

---

## 8. Serahan ke Fase 9

1. **K-held (owner):** K1 (E-16/B-06 — Open-Meteo komersial), K3 (E-15 —
   uji POST LibreTranslate + aktivasi), K2 (semua P2), K4 (lirik/hak cipta),
   K5 (komponen peta). A-15/A-16/A-17 menunggu keputusan wave Agent 0.
2. **Kamus v2** tetap ditahan (G-4, Agent 17).
3. **G-04 lanjutan (Fase 12):** pertimbangkan override sekali-pakai;
   refresh aksi bila override diubah dari Pengaturan saat Failed tampil.
4. **B-01 lanjutan:** tidak ada — selesai. Bila Frankfurter mengubah
   parameter `providers`, riwayat ECB-only perlu verifikasi ulang.
5. **Test instrumented** untuk TimeSeriesChart + kartu G-05 + alur
   "coba provider lain" end-to-end → CI/Fase 13 (tidak bisa lokal).
6. **`requiresUploadConsent`** (7B) tetap menunggu pencatatan di
   `docs/DECISIONS.md` oleh Fase 14.

---

## 9. Batasan

- Instrumented test tidak bisa jalan lokal (tanpa emulator/KVM) — serahkan
  ke CI/Fase 17 (sama seperti 7A/7B/7C).
- Trivia/riwayat: grafik hanya live-view; Riwayat hanya tabel (§1.4).
- G-04 hanya untuk 7 fungsi rantai; override persisten (§2.4).
- Fixture probe Frankfurter v2 (11 baris blended, 7 baris ECB) tercatat
  di §1.1 dan disematkan di `CurrencyHistoryTest.kt`; respons mentah live
  tidak disimpan (probe via curl, tidak ada file fixture mentah).

---

## 10. Verifikasi

- **Full `:app:testDebugUnitTest`: TOTAL=518 FAILURES=0 ERRORS=0 SKIPPED=0**
  (dihitung dari 60 file XML segera setelah run, sebelum run lain menimpa
  folder hasil — log `8-tests-full.txt`, BUILD SUCCESSFUL 33m 30s).
  505 (7C) + 13 test baru Fase 8 (6 CurrencyHistory + 7 ToolFailureAction).
- **Targeted:** `CurrencyHistoryTest` 6/6 + `ToolFailureActionTest` 7/7
  (`8-g04-tests.txt`, BUILD SUCCESSFUL 4m 41s).
- **`compileDebugKotlin`:** BUILD SUCCESSFUL 1m 40s (`8-compile.txt`).
- **ktlint: 0 pelanggaran** pada 16 file Fase 8 (`8-ktlint2.txt`).
  Run pertama menemukan 10 pelanggaran (6 function-signature di
  TimeSeriesChart, 2 baris > 120 karakter di CurrencyHistoryTest, 2
  import-ordering) — diperbaiki (`--format` + pecah fixture JSON manual),
  run kedua 0.
- **`:app:lintDebug`: 0 error, 322 warning** — sama dengan baseline 7C
  (`8-lint2.txt`, BUILD SUCCESSFUL 8m 11s; laporan
  `app/build/reports/lint-results-debug.xml` 03:33 UTC). Run lint pertama
  sempat menemukan 323 warning — 1 baru dari Fase 8
  (`ModifierParameter` di GatewayOnboardingCard: `modifier` bukan parameter
  opsional pertama); diperbaiki dengan menukar urutan parameter, lint
  diulang dan kembali ke 322.
- **`:app:assembleDebug`: BUILD SUCCESSFUL** 1m 1s (`8-assemble.txt`),
  APK 179.762.253 B (03:43 UTC = 10:43 WIB; +3.020 B vs 7C).
- **Gateway:** tidak disentuh Fase 8 (tidak ada typecheck/vitest).

**Caveat verifikasi (jujur):**

1. Full suite 518/518 jalan **sebelum** reorder satu baris parameter
   `modifier` di `GatewayOnboardingCard.kt` (perbaikan warning lint di
   atas). Perubahan itu murni urutan parameter — pemanggil memakai named
   argument, tidak ada perubahan logika — dan ktlint + lintDebug +
   assembleDebug diverifikasi ulang sesudahnya. Full suite tidak diulang
   penuh setelah reorder (33 menit) karena tidak ada perubahan perilaku.
2. Run gabungan `lintDebug + assembleDebug` pertama mati oleh SIGTERM
   eksternal (restart runtime, seperti yang pernah membunuh run 7B/7C)
   setelah task `assembleDebug` selesai dieksekusi dan APK sudah tertulis
   (03:20 UTC) — tetapi sebelum laporan lint ditulis. Lint diulang
   tersendiri sampai BUILD SUCCESSFUL; assemble diulang tersendiri sampai
   BUILD SUCCESSFUL (APK 03:43 UTC).
3. Instrumented test tidak bisa jalan lokal (tanpa emulator/KVM) — serahkan
   ke CI/Fase 17.
