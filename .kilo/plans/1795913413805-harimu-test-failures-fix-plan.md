# Plan: Fix Harimu Test Failures in Android Unit Tests

## Context
- Harness CLI pipeline `pipeline_Cukurikik_HariMu_build_ccfd` shows test failures in `run_unit_tests` step
- CI-FIX-LOG.md documents 8 failing tests from baseline execution
- Iteration 2 fixes were applied but tests may still fail due to additional issues or incorrect fixes

## Current Test Failure Categories (from CI-FIX-LOG.md Iteration 2)

| Test File | Test Method | Failure Reason |
|-----------|-------------|----------------|
| `UniversalConverterTest.kt:637` | `crossModeValidationParamIsolationBatchQueueAndMissingExportGuardWork` | `isTextMode` validation guard missing |
| `ToolScreenIntegrationTest.kt:357` | `workspaceValidatorCoversAllRealStages` | Used `PDF-11` instead of `PDF-12` |
| `UniversalConverterTest.kt:279` | `compactUniversalConverterWorkflowsAndTextConversionQueueWork` | LazyRow chip not composed (scroll needed) |
| `UniversalConverterTest.kt:387` | `expandedUniversalConverterShowsSideBySideQueueAndSupportsCancelAndBatchEnqueue` | Job still QUEUED (timing) |
| `NusantaraAndUtilitiesUiTest.kt:278` | `prayerTimesShowsScheduleAndRetryAndStaleBanner` | Stale banner not visible (scroll needed) |
| `NusantaraAndUtilitiesUiTest.kt:323` | `areaLookupShowsPromptEmptyClearAndCopyPostalCode` | `area_copy_40915` not found (scroll) |
| `ImageAuditB8Test.kt:102` | `imageMatrixUndoAfterDeleteRetainsBitmapForFullResExport` | `layers.size` == 0 (async wait needed) |

## Verification: Check if Iteration 2 Fixes Are Applied

### 1. ConverterFormatMatrix.kt - isTextMode Guard (lines 1288-1300)
**Status**: ✅ Applied - Guard exists at lines 1288-1300
**Verify**: Run test `crossModeValidationParamIsolationBatchQueueAndMissingExportGuardWork`

### 2. ToolScreenIntegrationTest.kt - PDF-11 → PDF-12 (line 311)
**Status**: ✅ Applied - Uses `PDF-12` at line 311
**Verify**: Run test `workspaceValidatorCoversAllRealStages`

### 3. UniversalConverterTest.kt - Scroll Fixes (lines 280, 281, 308, 318, 322, 381)
**Status**: ✅ Applied - Uses `scrollUntilTag` for LazyRow/LazyColumn elements
**Verify**: Run tests `compactUniversalConverterWorkflowsAndTextConversionQueueWork` and `expandedUniversalConverterShowsSideBySideQueueAndSupportsCancelAndBatchEnqueue`

### 4. NusantaraAndUtilitiesUiTest.kt - Scroll Fixes (lines 279-282, 330-331)
**Status**: ✅ Applied - Uses `scrollUntilPredicate` and `scrollUntilTag`
**Verify**: Run tests `prayerTimesShowsScheduleAndRetryAndStaleBanner` and `areaLookupShowsPromptEmptyClearAndCopyPostalCode`

### 5. ImageAuditB8Test.kt - Wait Condition (lines 102-106)
**Status**: ✅ Applied - Uses bounded wait loop instead of fixed sleep
**Verify**: Run test `imageMatrixUndoAfterDeleteRetainsBitmapForFullResExport`

## Plan: Execute & Verify

### Phase 1: Run Full Test Suite & Capture Failures
```bash
cd /workspace/app
./gradlew testDebugUnitTest --stacktrace --console=plain 2>&1 | tee test-output.log
```

**Expected**: Parse JUnit XML reports to get exact failure count and names
**Deliverable**: List of currently failing tests with stack traces

### Phase 2: Analyze & Fix Each Failure

For each failing test:

| Test | Action |
|------|--------|
| `UniversalConverterTest.crossModeValidationParamIsolationBatchQueueAndMissingExportGuardWork` | Check if `isTextMode` parameter is passed correctly from ViewModel to `validateInputs`. Verify `isTextMode` logic at line 601-602 in test matches implementation. |
| `ToolScreenIntegrationTest.workspaceValidatorCoversAllRealStages` | Verify `pdfWm` is correctly `PDF-12` and test logic matches `PdfAndImage` input spec. |
| `UniversalConverterTest.compactUniversalConverterWorkflowsAndTextConversionQueueWork` | Increase scroll frames or add explicit wait for LazyRow composition. |
| `UniversalConverterTest.expandedUniversalConverterShowsSideBySideQueueAndSupportsCancelAndBatchEnqueue` | Ensure seeded job is in QUEUED state before test starts; increase wait timeout. |
| `NusantaraAndUtilitiesUiTest.prayerTimesShowsScheduleAndRetryAndStaleBanner` | Verify stale banner text matches exactly; increase scroll iterations. |
| `NusantaraAndUtilitiesUiTest.areaLookupShowsPromptEmptyClearAndCopyPostalCode` | Add scroll before asserting `area_copy_40915` visibility. |
| `ImageAuditB8Test.imageMatrixUndoAfterDeleteRetainsBitmapForFullResExport` | Increase wait rounds or add condition check for layer addition. |

### Phase 3: Re-run & Validate
```bash
./gradlew testDebugUnitTest --tests "com.harimu.app.UniversalConverterTest" --stacktrace
./gradlew testDebugUnitTest --tests "com.harimu.app.ToolScreenIntegrationTest" --stacktrace
./gradlew testDebugUnitTest --tests "com.harimu.app.NusantaraAndUtilitiesUiTest" --stacktrace
./gradlew testDebugUnitTest --tests "com.harimu.app.ImageAuditB8Test" --stacktrace
```

### Phase 4: Full Suite Green Check
```bash
./gradlew testDebugUnitTest --stacktrace --console=plain
```

**Success Criteria**: All 369 tests pass (TOTAL=369 FAILURES=0 ERRORS=0 SKIPPED=0)

## Risk Mitigation

| Risk | Mitigation |
|------|------------|
| Flaky tests due to timing | Add bounded retries with explicit conditions instead of fixed sleeps |
| Robolectric SDK 36 compatibility | Verify all `@Config(sdk=[36])` annotations are correct |
| WorkManager test initialization | Ensure `initTestWorkManagerAndClearDb` is called in each test |
| Semantics node collection | Use `collectSemanticsNodes` with proper flushing between UI changes |

## Out of Scope
- Instrumented tests (`connectedDebugAndroidTest`) - run separately on emulator
- ktlint formatting - separate CI job
- Backend AI Gateway tests - separate workflow
- Release signing - requires keystore secrets

## Validation Commands

```bash
# Run single test class
./gradlew testDebugUnitTest --tests "com.harimu.app.UniversalConverterTest.crossModeValidationParamIsolationBatchQueueAndMissingExportGuardWork" --stacktrace

# Run with verbose output for debugging
./gradlew testDebugUnitTest --tests "com.harimu.app.ToolScreenIntegrationTest.workspaceValidatorCoversAllRealStages" --info

# Generate HTML report
./gradlew testDebugUnitTest jacocoTestReport
```

## Files Likely Needing Changes

1. `/workspace/app/app/src/main/java/com/harimu/app/core/converter/ConverterFormatMatrix.kt` - if `isTextMode` logic needs adjustment
2. `/workspace/app/app/src/test/java/com/harimu/app/UniversalConverterTest.kt` - scroll/wait adjustments
3. `/workspace/app/app/src/test/java/com/harimu/app/ToolScreenIntegrationTest.kt` - test data corrections
4. `/workspace/app/app/src/test/java/com/harimu/app/NusantaraAndUtilitiesUiTest.kt` - scroll adjustments
5. `/workspace/app/app/src/test/java/com/harimu/app/ImageAuditB8Test.kt` - wait condition tuning

---

**Next Step**: Run Phase 1 to get current failure snapshot, then proceed with targeted fixes.