# Android UI States Validation Runnable Scenarios

## Happy path
- Goal: Review the loading, content, and error branches of a real HariMu screen state (`EarthquakeUiState`: `isLoading`, `error`, `isStale`).
- Command: `rg -n "isLoading|error|isStale" app/src/main/java/com/harimu/app/feature/nusantara/EarthquakeViewModel.kt`

## Edge case
- Goal: Find the `*UiState` holders across features to check empty-list and sync-failure branches.
- Command: `rg -n "data class .*UiState" app/src/main/java/com/harimu/app/feature --type kotlin`

## Failure recovery
- Goal: Run the JVM unit tests. (Connected tests need an emulator — see the optional `instrumented` job in `.github/workflows/android-ci.yml`, API 34.)
- Command: `gradle testDebugUnitTest`
