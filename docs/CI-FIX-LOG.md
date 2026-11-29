# CI Fix Log — pipeline_Cukurikik_HariMu_build_ccfd

Dokumen kerja perbaikan pipeline Harness `pipeline_Cukurikik_HariMu_build_ccfd`
(org `default`, project `default_project`). Format baris per iterasi sesuai instruksi tugas.

## Baseline (Langkah 0)

- Eksekusi gagal terakhir: `3Bb97oExRIWGWJiF3fl46w` —
  https://app.harness.io/ng/#/account/rgAcyN9sT_WJz9Wvi9Vm5g/cd/orgs/default/projects/default_project/pipelines/pipeline_Cukurikik_HariMu_build_ccfd/executions/3Bb97oExRIWGWJiF3fl46w/pipeline
- Commit yang diuji oleh eksekusi-eksekusi tersebut: `main` (`73b18e4`).
- Stage 1 `android_build_and_test`: `setup_java_gradle`, `generate_debug_keystore`, `build_debug` = **Success**;
  `run_unit_tests` = **Failed** (`failureInfo`: `1 error occurred: * exit status 1`, step `run_unit_tests`).
- Stage 2 `backend_ai_gateway_tests`: tidak pernah dieksekusi karena stage 1 gagal
  (`whenCondition` stage 2 = `<+OnPipelineSuccess>`).
- Runtime input template: tidak ada input set / ekspresi runtime (`inputSetTemplateYaml: null`),
  jadi satu-satunya masukan adalah branch `main` yang di-clone (`codeBase.branch = main`).
- Jumlah tes Android menurut kode: **369** `@Test` pada 45 berkas `app/src/test/java/com/harimu/app/*.kt`.
  Jumlah tes backend: 24 kasus vitest (laporan JUnit `backend/ai-gateway/.harness/reports/junit.xml`).
- Tes dilewati pada baseline: tidak ada `@Ignore`/`assume` di kode tes (diverifikasi dengan grep).

### Keterbatasan alat yang terbukti pada sesi ini

Koneksi Harness MCP di lingkungan ini hanya mengekspos tool manajemen
(`HARNESS_GET_PROJECT`, `HARNESS_LIST_EXECUTIONS`, `HARNESS_GET_EXECUTION`, `HARNESS_GET_EXECUTION_GRAPH`,
`HARNESS_GET_EXECUTION_ANNOTATIONS`, `HARNESS_GET_RUNTIME_INPUT_TEMPLATE`, `HARNESS_EXECUTE_PIPELINE`,
`HARNESS_RETRY_PIPELINE`, dll). **Tidak ada** tool pembaca log step:
`HARNESS_GET_EXECUTION_LOG`, `HARNESS_GET_LOG`, `HARNESS_DIAGNOSE_EXECUTION`,
`HARNESS_GET_EXECUTION_LOGS`, `HARNESS_DOWNLOAD_EXECUTION_LOGS`, `HARNESS_API_REQUEST` semuanya
dilaporkan "don't exist" oleh `get_integration_tool_schemas`.
`HARNESS_GET_EXECUTION` hanya mengembalikan `failureInfo.message` generik (`exit status 1`) dan
`HARNESS_GET_EXECUTION_ANNOTATIONS` kosong, sehingga isi log build tidak dapat dibaca dari sisi Harness.

Karena itu diagnosis kegagalan tes dilakukan dari **log yang bisa dibaca**: job GitHub Actions pada
commit yang sama (`.github/workflows/android-unit-tests.yml`, ditambahkan khusus untuk ini), yang
menjalankan task Gradle yang sama (`testDebugUnitTest`) dengan JDK 21 + Gradle 9.3.1.
Status hijau/merah pipeline tetap diverifikasi dari Harness.

## Iterasi

| # | Eksekusi (ID/URL) | Commit yang diuji | Stage/Step gagal | Akar masalah (kutip log) | Perbaikan (file:baris) | Commit perbaikan | Hasil |
|---|---|---|---|---|---|---|---|
| 0 | `3Bb97oExRIWGWJiF3fl46w` (baseline) | `73b18e4` | `android_build_and_test` / `run_unit_tests` | `failureInfo.message`: `1 error occurred: * exit status 1` (step `run_unit_tests`); log step tidak dapat dibaca lewat MCP Harness (tidak ada tool log) | — | — | Failed |
