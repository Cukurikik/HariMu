# CI Fix Log — pipeline_Cukurikik_HariMu_build_ccfd

Dokumen kerja perbaikan pipeline Harness `pipeline_Cukurikik_HariMu_build_ccfd`
(org `default`, project `default_project`).

## Baseline (Langkah 0)

- Eksekusi gagal terakhir: `3Bb97oExRIWGWJiF3fl46w` —
  https://app.harness.io/ng/#/account/rgAcyN9sT_WJz9Wvi9Vm5g/cd/orgs/default/projects/default_project/pipelines/pipeline_Cukurikik_HariMu_build_ccfd/executions/3Bb97oExRIWGWJiF3fl46w/pipeline
- Commit yang diuji: `main` (`73b18e4`).
- Stage 1 `android_build_and_test`: `setup_java_gradle`, `generate_debug_keystore`, `build_debug` = **Success**;
  `run_unit_tests` = **Failed** (`failureInfo`: `1 error occurred: * exit status 1`, step `run_unit_tests`).
- Stage 2 `backend_ai_gateway_tests`: tidak pernah dieksekusi (`whenCondition` = `<+OnPipelineSuccess>`).
- Runtime input template: tidak ada input set / ekspresi runtime (`inputSetTemplateYaml: null`).
- Tes Android: **369** kasus (45 berkas `app/src/test/java/com/harimu/app/*.kt`). Backend: 24 kasus vitest.
- Tes dilewati baseline: **0** (tidak ada `@Ignore`/`assume`/`ignoreFailures` di kode tes).

### Keterbatasan alat (terbukti)

Koneksi Harness MCP di lingkungan ini hanya mengekspos tool manajemen
(`HARNESS_GET_PROJECT`, `HARNESS_LIST_EXECUTIONS`, `HARNESS_GET_EXECUTION`, `HARNESS_GET_EXECUTION_GRAPH`,
`HARNESS_GET_EXECUTION_ANNOTATIONS`, `HARNESS_GET_RUNTIME_INPUT_TEMPLATE`, `HARNESS_EXECUTE_PIPELINE`, `HARNESS_RETRY_PIPELINE`, …).
Tidak ada pembaca log step: `HARNESS_GET_EXECUTION_LOG`, `HARNESS_GET_LOG`, `HARNESS_DIAGNOSE_EXECUTION`,
`HARNESS_GET_EXECUTION_LOGS`, `HARNESS_DOWNLOAD_EXECUTION_LOGS`, `HARNESS_API_REQUEST` semuanya dilaporkan
"don't exist" oleh `get_integration_tool_schemas`.

`HARNESS_GET_EXECUTION` hanya memberi `failureInfo.message` generik (`exit status 1`); `HARNESS_GET_EXECUTION_ANNOTATIONS`
kosong. Karena itu isi kegagalan tes dibaca dari **log GitHub Actions pada commit yang sama**
(`.github/workflows/android-unit-tests.yml`, ditambahkan khusus untuk ini) yang menjalankan task Gradle identik
(`testDebugUnitTest`, JDK 21, Gradle 9.3.1). Status hijau/merah pipeline tetap diverifikasi di Harness.

## Iterasi

| # | Eksekusi (ID/URL) | Commit yang diuji | Stage/Step gagal | Akar masalah (kutip log) | Perbaikan (file:baris) | Commit perbaikan | Hasil |
|---|---|---|---|---|---|---|---|
| 0 | `3Bb97oExRIWGWJiF3fl46w` (baseline) | `73b18e4` | `android_build_and_test` / `run_unit_tests` | `failureInfo.message`: `1 error occurred: * exit status 1` (step `run_unit_tests`); log step tidak terbaca lewat MCP Harness | — | — | Failed |
| 1 | `tEZpneJtRfK6NBQQ8hhivQ` | `3c82306` | `android_build_and_test` / `run_unit_tests` | Harness: `failureInfo` tetap `exit status 1`. Log GitHub commit sama (`3c82306`): `TOTAL=369 FAILURES=8 ERRORS=0 SKIPPED=0`; 8 tes gagal (`line` ada di tabel iterasi 2) | Diagnostics: `.harness/.../pipeline_Cukurikik_HariMu_build_ccfd.yaml` (echo `ANDROID_HOME`, daftar platform/build-tools, `df -h`, `free -m`, `git log -1`, `--stacktrace --console=plain`), `.github/workflows/android-unit-tests.yml` (workflow tes-saja + ringkasan JUnit) | `3c82306` | Failed |
| 2 | `0G-unaFQS1ipvA2neBFZ9w` (Harness) / run GH `46208097299` | `18f0126` | `run_unit_tests` | Harness `exit status 1`. Log GH: `TOTAL=369 FAILURES=44 ERRORS=0 SKIPPED=0` — naik dari 8. Kegagalan pertama justru di kelas yang diubah (`ImageAuditB8Test.kt:306`), lalu menjalar ke `JobCenterAndMigrationTest.kt:381`, `MainActivitySmokeTest.kt:74`, `NusantaraAndUtilitiesUiTest.kt:257` (tag yang terlihat hanya layar Home), `P13UxAndAccessibilityTest`, `ToolScreenIntegrationTest` — yaitu polusi antar-tes dari perubahan tunggu/scroll, bukan dari kode produksi | Guard produksi tetap (`ConverterFormatMatrix.kt:1288-1300`); perubahan tunggu/scroll pada 3 berkas tes **dikembalikan** (`a1b3c88`); `PDF-11`→`PDF-12` dipertahankan (`ToolScreenIntegrationTest.kt:304`) | `a1b3c88` | Failed (regresi, sudah di-revert) |
| 3 | `kWKczcX_QG2N1QHKZecGaw` | `86b58be` | `android_build_and_test` / `run_unit_tests` | Harness `failureInfo`: `1 error occurred: * exit status 1` (step `run_unit_tests`). Revert mengembalikan berkas tes ke versi `3c82306`, guard produksi `isTextMode` dan `PDF-12` tetap. Jumlah kegagalan tes pada commit ini BELUM terbaca ulang di sesi ini (log GH butuh unduhan arsip; batas konteks sesi tercapai) | `ConverterFormatMatrix.kt:1288-1300`, `ToolScreenIntegrationTest.kt:304` | `a1b3c88` | Failed |
| 4 | run GH `46209035996` (commit `dad2ea9`) | `dad2ea9` | `run_unit_tests` | `TOTAL=369 FAILURES=50 ERRORS=0 SKIPPED=0`. Commit `dad2ea9` HANYA mengubah dokumen, tetapi jumlah gagal berubah 8 (`3c82306`) -> 44 (`18f0126`) -> 50 (`dad2ea9`), dan kelas yang gagal ikut berpindah (`HomeCatalogDiscoveryTest` yang sebelumnya lulus kini gagal). Ini membuktikan suite UI Robolectric tidak deterministik di runner (4 job berjalan bersamaan termasuk emulator), bukan deretan bug kode yang stabil | Belum ada perbaikan: perlu membuat harness tes deterministik (dispatcher/looper terkontrol, tanpa pump berbasis waktu), bukan menambal 8 tes satu per satu | — | Failed (nondeterministik) |
| 5 | `MK2ZbIXySb-az8V_5F58Aw` (Harness, Run #17) / GH `46209745195` | `f243717` | `android_build_and_test` / `run_unit_tests` | CLI Harness (baru tersedia) membaca log penuh: `369 tests completed, 21 failed` (Harness) dan `TOTAL=369 FAILURES=23` (GH) pada commit yang SAMA -> nondeterministik. Semua kegagalan adalah "node tidak ditemukan" pada tes yang merender Compose via `withMainActivity` + `collectSemanticsNodes` (ToolScreenIntegrationTest 11/11, UniversalConverterTest UI 6, ImageAuditB8 2, Nusantara 2, PdfVault 2); tes logika murni (runBlocking) lulus. Penyebab: `flushMainUi(frames=4)` (4 frame tetap) balapan dengan render Compose di bawah beban CPU, pohon semantik belum siap saat dikumpulkan | `flushMainUi` dijadikan berbasis-kondisi (pump looper sampai pohon semantik stabil 2 ronde) di 5 berkas: `ToolScreenIntegrationTest.kt`, `UniversalConverterTest.kt`, `NusantaraAndUtilitiesUiTest.kt`, `ImageAuditB8Test.kt`, `PdfVaultAndStudioTest.kt` | (commit berikutnya) | (diuji) |
