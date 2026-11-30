# Android Coil Compose Runnable Scenarios

## Happy path
- Goal: Verify a stable `AsyncImage` surface renders on a real HariMu screen — the weather condition icon in `WeatherScreen` or the BMKG shakemap image in `EarthquakeScreen`.
- Command: `gradle :app:testDebugUnitTest --tests "com.harimu.app.Nusantara*"`

## Edge case
- Goal: Re-check list performance, placeholder behavior, and network-module assumptions after an image-loading change (e.g. the `EarthquakeScreen` shakemap: remote URL, constrained size, content description).
- Command: `gradle :app:testDebugUnitTest --tests "com.harimu.app.NusantaraAndUtilitiesUiTest"`

## Failure recovery
- Goal: Re-check the image surface after changing image placeholders or layout.
- Command: `gradle :app:testDebugUnitTest --tests "com.harimu.app.NusantaraAndUtilitiesUiTest"` — re-run after the fix. There is no screenshot/Roborazzi validation in this repo (Roborazzi is not a dependency), so do not use a `verifyRoborazziDebug` step.
