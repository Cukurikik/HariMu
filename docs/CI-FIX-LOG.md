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
| 2 | _(diisi setelah eksekusi)_ | _(commit iterasi 2)_ | `run_unit_tests` | `ConverterFormatMatrix.validateInputs` mengabaikan `isTextMode` sehingga sumber berkas lama tetap divalidasi: `UniversalConverterTest.kt:637 assertFalse(vm.state.value.validate(...).isValid)` gagal. `ToolScreenIntegrationTest.kt:357 assertFalse(imageModeMissing.isValid)` gagal karena tes memakai `PDF-11` (Dekripsi PDF, `InputSpec.SinglePdf`) padahal watermark = `PDF-12` (`InputSpec.PdfAndImage`). 5 tes lain gagal karena elemen LazyRow/LazyColumn belum terkomposisi atau menunggu IO tanpa batas: `UniversalConverterTest.kt:279` (`converter_workflow_chip_DATA_CODE`), `:387` (`converter_job_cancel_conv-cancel-test` masih `QUEUED`), `NusantaraAndUtilitiesUiTest.kt:278` (banner stale), `:323` (`area_copy_40915`), `ImageAuditB8Test.kt:102` (`layers.size` 0) | `ConverterFormatMatrix.kt:1288-1300` (guard `isTextMode`); `ToolScreenIntegrationTest.kt:304` (`PDF-11`→`PDF-12`); `UniversalConverterTest.kt:279,386` (scroll); `NusantaraAndUtilitiesUiTest.kt:278,323` (scroll); `ImageAuditB8Test.kt:98-107` (tunggu kondisi terbatas) | _(commit iterasi 2)_ | _(pending)_ |
