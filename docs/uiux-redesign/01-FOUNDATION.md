# 01 — Fondasi: Token, Komponen Bersama & Keputusan Font (Fase 1)

> **Status:** Fase 1 — selesai di disk, menunggu verifikasi CI (koordinator yang push)
> **Tanggal:** 2026-12-03
> **Rencana:** `00-IMPLEMENTATION-PLAN.md` §3.1 (gerbang untuk Fase 2–9)
> **Goal:** `goal_37b7363b4ed8` — "Implementasi UI/UX HariMu — 8 Arah"

## Laporan Fase 1

- **Selesai:** token aksen/status per area (§2.10 rencana) + komponen bersama
  `KpiComponents` + `StatusComponents` + keputusan font (opsi (b)) + string batch 1
  + pembaruan DESIGN-SYSTEM.md §3.5/§8.3 + DECISIONS.md butir 38.
- **File yang diubah/dibuat:**
  - **Ubah** `app/src/main/java/com/harimu/app/core/design/Tokens.kt` — 4 field
    semantik job (`jobRunning/jobWaiting/jobSucceeded/jobFailed`) + 25 konstanta
    aksen area di `HariMuColors` + KDoc keputusan font di `PlusJakartaSans`.
  - **Ubah** `app/src/main/java/com/harimu/app/core/design/Theme.kt` — pemetaan
    `job*` per tema di `semanticColorsFor` (terang digelapkan, gelap = nilai riset).
  - **Baru** `app/src/main/java/com/harimu/app/core/design/KpiComponents.kt` —
    `KpiCard` (label + nilai `displaySmall` + delta + sparkline opsional + klik
    opsional) + `Sparkline` (Canvas `drawWithCache`, 24 dp).
  - **Baru** `app/src/main/java/com/harimu/app/core/design/StatusComponents.kt` —
    `JobDisplayStatus` (4 status tampilan) + `JobStatusChip` (dot + label,
    `contrastSafeAccent`) + `SystemStatusItem` + `SystemStatusStrip` (scroll
    horizontal bila tidak muat).
  - **Ubah** `app/src/main/java/com/harimu/app/core/design/ComponentPreviews.kt` —
    `@Preview` KpiCard (Light + Dark `fontScale 1.4f`) dan Status Strip & Job Chips
    (Light + AMOLED), tiap state + slot opsional kosong.
  - **Ubah** `app/src/test/java/com/harimu/app/DesignSystemComponentTest.kt` —
    2 test baru: `areaAccentTokensAndJobStatusColorsResolvePerTheme` (25 konstanta
    + 8 pemetaan semantik Light/Dark) dan
    `kpiCardSparklineStatusStripAndJobChipRenderAtLargeFont` (render `fontScale
    1.5f`, node + teks chip + klik KPI).
  - **Ubah** `app/src/main/res/values/strings.xml` + `values-en/strings.xml` —
    1 butir baru: `job_status_running_plain` ("Berjalan"/"Running"). Paritas:
    1240 → 1241 di kedua file.
  - **Ubah** `docs/DESIGN-SYSTEM.md` — §3.5 baru (token aksen area + status job +
    verifikasi `semantic.info` + keputusan font) dan §8.3 baru (spesifikasi 4
    komponen bersama).
  - **Ubah** `docs/DECISIONS.md` — butir 38 (keputusan font + token + verifikasi
    `semantic.info` + string batch 1).
  - **Tidak berubah:** `docs/LICENSES.md` (tidak ada aset/dependensi baru);
    `ToolRegistry`/`Tool`/`ToolProgress` (0 sentuhan — redesign murni presentasi).
- **Build/test:** ktlint 0 (6 file); `:app:compileDebugKotlin` BUILD SUCCESSFUL
  (16 mnt 52 s); `:app:compileDebugUnitTestKotlin` BUILD SUCCESSFUL (5 mnt 42 s);
  @Test total 608 (606 + 2 baru). Test belum dijalankan lokal (butuh full suite —
  RAM); eksekusi test lewat CI setelah push koordinator.
- **Keputusan teknis:** lihat `docs/DECISIONS.md` butir 38 (ringkas di bawah).
- **Belum selesai / risiko:** verifikasi CI penuh (koordinator yang push);
  compile lokal dicoba sekali (lihat §"Verifikasi").
- **Rekomendasi fase berikutnya:** Fase 2 HOME Dashboard (memakai `KpiCard`,
  `Sparkline`, `SystemStatusStrip`, `JobStatusChip` dari fase ini).

## Keputusan teknis (ringkas — lengkap di DECISIONS.md butir 38)

1. **Font display — opsi (b): PlusJakartaSans Bold di semua area, TIDAK ada font
   baru.** Alasan: DESIGN-SYSTEM.md §4 menetapkan tepat dua typeface; opsi (a)
   (Poppins/Fraunces/Archivo/Barlow) menambah ±0,5–1,5 MB APK + 4 aset + lisensi
   OFL, dan Fraunces adalah variable font yang butuh `FontVariation` — risiko di
   fase gerbang. Karakter tiap area dibawa layout/komponen/aksen. Jalur kembali
   aditif bila owner meminta.
2. **Token aksen per area** (§2.10 rencana, nilai disalin dari riset v3/v4/v5/v8)
   sebagai primitif `HariMuColors`; warna status job sebagai semantik
   `HariMuSemanticColors.job*` (dipetakan per tema). `MapCoastDark/Light`
   (`#2E5A46`/`#8FC7A0`) ditambahkan dari riset v8 (garis pantai) — tabel §2.10
   rencana tidak mencantumkannya, tetapi riset memilikinya.
3. **Verifikasi `semantic.info`:** yang sudah ada adalah `#1D4ED8` (terang) /
   `#60A5FA` (gelap) — **bukan** `#38BDF8` seperti diduga rencana §2.10. Nilai
   `#38BDF8` kini hidup sebagai `jobRunning` (gelap) / `#0284C7` (terang,
   digelapkan agar lolos WCAG AA).
4. **Angka KPI memakai `displaySmall` (26 sp), bukan 34 sp riset** — agar muat
   tanpa elipsis pada `fontScale = 1.5f` di grid 2 kolom (DESIGN-SYSTEM.md §4
   membolehkan elipsis di grid padat, tetapi nilai KPI terpotong adalah cacat).
5. **String batch 1 minimal:** hanya `job_status_running_plain` yang baru; chip
   memakai string `job_status_*` yang sudah ada.
6. **Tidak ada perubahan visual pada layar yang sudah ada:** komponen baru belum
   dipakai layar mana pun; token baru belum dipakai di mana pun (DoD §3.1).

## Token yang ditambahkan

Primitif (`HariMuColors`): `CapCutPurple`, `CapCutPink`, `CapCutExportGreen`,
`TapeVuOrange`, `TapeRecordRed`, `TapeNeedleCream`, `TapeWood`, `TapeCreamBg`,
`TapeDarkBg`, `PipelineSafetyYellow`, `PipelineSteelBlue`, `PipelineLightBg`,
`PipelineDarkBg`, `VaultBrass`, `VaultStampRed`, `VaultSealGreen`, `VaultLightBg`,
`VaultDarkBg`, `MapSeaDark`, `MapLandDark`, `MapCoastDark`, `MapQuakeRed`,
`MapPrayerGold`, `MapSeaLight`, `MapLandLight`, `MapCoastLight` (25).

Semantik (`HariMuSemanticColors`, per tema di `Theme.kt`): `jobRunning`,
`jobWaiting`, `jobSucceeded`, `jobFailed` — gelap/AMOLED = nilai riset v8 persis
(`#38BDF8`, `#8B95A7`, `#00BFA5`, `#F04438`); terang digelapkan (`#0284C7`,
`#64748B`, `#007A6A`, `#DC2626`).

## Cara memverifikasi

- **ktlint** (lokal): `java -jar ~/workspace/toolchain/ktlint/ktlint-cli.jar
  app/src/main/java/com/harimu/app/core/design/Tokens.kt
  app/src/main/java/com/harimu/app/core/design/Theme.kt
  app/src/main/java/com/harimu/app/core/design/KpiComponents.kt
  app/src/main/java/com/harimu/app/core/design/StatusComponents.kt
  app/src/main/java/com/harimu/app/core/design/ComponentPreviews.kt
  app/src/test/java/com/harimu/app/DesignSystemComponentTest.kt`
  (harus 0; aturan: `.editorconfig`, `max_line_length = 120`).
- **Test unit baru (CI + lokal):** `DesignSystemComponentTest` —
  `areaAccentTokensAndJobStatusColorsResolvePerTheme` +
  `kpiCardSparklineStatusStripAndJobChipRenderAtLargeFont`. Baseline tetap
  606 unit + 22 instrumented (fase ini menambah 2 test unit → 608).
- **Preview:** `ComponentPreviews.kt` — `PreviewKpiCard` (Light + Dark 1.4f) dan
  `PreviewStatusComponents` (Light + AMOLED).
- **CI (koordinator, setelah push):** `gradle :app:assembleDebug
  :app:testDebugUnitTest :app:lintDebug` + ktlint + `bash scripts/check-secrets.sh`
  (`.github/workflows/android-ci.yml`).

## Verifikasi

- **ktlint: 0** — dijalankan lokal pada 6 file Kotlin yang diubah
  (`Tokens.kt`, `Theme.kt`, `KpiComponents.kt`, `StatusComponents.kt`,
  `ComponentPreviews.kt`, `DesignSystemComponentTest.kt`).
  Perjalanan pertama menemukan 12 pelanggaran format (`function-signature` 8,
  `class-signature` 4: tiga signature multi-baris yang muat satu baris ≤ 120
  karakter + satu body expression) — semua diperbaiki, run kedua 0.
- **Compile lokal main: BUILD SUCCESSFUL dalam 16 mnt 52 s**
  (`gradle :app:compileDebugKotlin --no-daemon`, log
  `~/workspace/harimu-local-logs/uiux-f1-compile.txt`, `COMPILE_EXIT=0`).
  Catatan infra: daemon Kotlin gagal terhubung 4× (RAM VM ~1 GB tersedia) lalu
  fallback compile tanpa daemon; NPE KSP di AWT thread muncul seperti biasa
  (non-fatal, sudah dikenal sejak Fase 13); 0 error, 0 warning di file Fase 1.
  Warning deprecation yang muncul semuanya pre-existing di file lain
  (`AiCloudTools.kt`, `DiscoveryTools.kt`, `NusantaraTools.kt`, `ToolScreen.kt`,
  `ToolResultComponents.kt`).
- **Compile lokal test: BUILD SUCCESSFUL dalam 5 mnt 42 s**
  (`gradle :app:compileDebugUnitTestKotlin --no-daemon`, log
  `~/workspace/harimu-local-logs/uiux-f1-compile-test.txt`,
  `COMPILE_TEST_EXIT=0`) — kedua test baru terkompilasi; 0 error.
  (Sebelumnya sempat ada import `Row` yang kurang di `ComponentPreviews.kt`,
  ditemukan saat review dan diperbaiki sebelum compile selesai.)
- **Hitung @Test: 608** (606 baseline + 2 baru, dihitung ulang dari disk via
  `grep -r "@Test"`).
- **CI: belum** — menunggu push koordinator: `:app:testDebugUnitTest`
  (2 test baru harus hijau, total 608), `:app:lintDebug`, ktlint,
  `bash scripts/check-secrets.sh`.
