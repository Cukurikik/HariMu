# Android Performance Observability Runnable Scenarios

## Happy path
- Goal: Find the current profiling and benchmark hooks before recommending a measurement plan.
- Command: `rg -n "baseline|macrobenchmark|profileable|JankStats|Trace|Perfetto" .`

## Edge case
- Goal: Keep startup and rendering investigations grounded in a repeatable release-like build of the real app.
- Command: `gradle :app:assembleDebug`

## Failure recovery
- Goal: Confirm which ladder rungs actually exist in this repo before recommending a measurement (most do not — see the repo-status table in SKILL.md).
- Command: `rg -n "baseline|macrobenchmark|profileable|JankStats" gradle/libs.versions.toml app/build.gradle.kts`
