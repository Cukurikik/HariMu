---
name: kotlin-android-ci
description: Expert guidance on CI/CD for Kotlin Android projects — GitHub Actions, Gradle remote cache, signing, Play Publisher, and Firebase App Distribution. Use this when setting up or debugging CI pipelines.
metadata:
  last-reviewed: "2026-11-30"
---

# Kotlin Android CI/CD with GitHub Actions

Release-lane detail (Play tracks, `versionCode` rules, signing boundaries):
[references/android-ci-cd-ninja.md](references/android-ci-cd-ninja.md).

## Instructions

### 1. Baseline Workflows (this repo)

HariMu has two Android workflows — there is **no** `.github/workflows/ci.yml`:

- **`.github/workflows/android-ci.yml`** ("HariMu CI"): jobs `android` (build, test & lint), `backend` (AI gateway typecheck + tests), `instrumented` (optional emulator tests, `continue-on-error: true`).
- **`.github/workflows/android-unit-tests.yml`** ("HariMu Unit Tests"): runs **only** the JVM unit tests plus a Python failure summary, so unit-test failures stay visible when the `android` job stops early on a ktlint failure.

The `android` job (all steps on `ubuntu-latest`, actions pinned to commit SHAs,
`concurrency: ci-${{ github.ref }}` with `cancel-in-progress: true`):

```yaml
jobs:
  android:
    name: Android build, test & lint
    runs-on: ubuntu-latest
    timeout-minutes: 40
    steps:
      - uses: actions/checkout@11bd71901bbe5b1630ceea73d27597364c9af683 # v4.2.2
        with: { persist-credentials: false }

      - uses: actions/setup-java@cf277c60eb25467037889841efdb72551f06f6c3 # v4
        with: { distribution: temurin, java-version: '21' }

      # This repo has no gradlew wrapper; CI uses an installed Gradle.
      - uses: gradle/actions/setup-gradle@ed408507eac070d1f99cc633dbcf757c94c7933a # v4.4.3
        with: { gradle-version: '9.3.1' }

      # ktlint 1.5.0 CLI, downloaded with a SHA-1 check:
      #   java -jar ktlint-cli.jar "app/src/**/*.kt"
      - name: Build debug APK
        run: gradle assembleDebug

      - name: Run unit tests
        run: gradle testDebugUnitTest

      - name: Run Android Lint
        run: gradle lintDebug

      - name: Build release APK (R8, unsigned unless secrets are set)
        run: gradle assembleRelease

      - name: Upload reports
        if: always()
        uses: actions/upload-artifact@ea165f8d65b6e75b540449e92b4886f43607fa02 # v4.6.2
        with:
          name: android-reports
          path: |
            app/build/reports/lint-results-debug.html
            app/build/reports/tests/testDebugUnitTest
            app/build/outputs/mapping/release/mapping.txt
          if-no-files-found: ignore
```

Notes:
- `concurrency` cancels stale runs on the same ref.
- Java is **21** (Temurin), Gradle **9.3.1** — not Java 17.
- There is **no detekt plugin** in this repo (only `config/detekt/detekt.yml` exists) and **no Paparazzi** — the quality gate is ktlint + Android Lint, not `./gradlew detekt` / `verifyPaparazziDebug`.
- Always upload reports on failure — they make red CI actionable.

### 2. Parallel Jobs — single module, no matrix

This repo is a **single-module app** (`settings.gradle.kts`: `include(":app")` only).
There are no `:core:data` or `:feature:articles:ui` modules, so there is nothing
to split across a test matrix. The parallelisation that exists is at workflow
level: the `android` and `backend` jobs in `android-ci.yml` run concurrently,
and `android-unit-tests.yml` runs the unit tests on their own so a ktlint
failure cannot hide them.

```yaml
  # One task, one module:
  - run: gradle testDebugUnitTest
```

Split big test tasks across jobs to stay under the job timeouts only if a
second module is ever added.

### 3. Remote Build Cache — not configured in this repo

`settings.gradle.kts` declares no `buildCache` block and no `gradleCacheUrl`, so
there is no remote cache to read from or poison today. The pattern below is a
setup recipe only — apply it only if a cache is deliberately introduced, with
`isPush` gated as shown so forked PRs cannot write to it.

In `settings.gradle.kts`:

```kotlin
buildCache {
    local { isEnabled = true }
    remote<HttpBuildCache> {
        url = uri(providers.gradleProperty("gradleCacheUrl").orElse("https://cache.example.com/cache/"))
        isPush = (System.getenv("CI") == "true")
        credentials {
            username = System.getenv("GRADLE_CACHE_USER")
            password = System.getenv("GRADLE_CACHE_PASS")
        }
    }
}
```

Store credentials as repository secrets. On forked-PR builds, provide a read-only token or disable `isPush`.

### 4. Signing in CI

Keep the upload keystore out of the repo. In this repo the release signing
config (`app/build.gradle.kts`) reads `keystore.properties` at the repo root
(never committed) or the `HARIMU_KEYSTORE_FILE` / `HARIMU_KEYSTORE_PASSWORD` /
`HARIMU_KEY_ALIAS` / `HARIMU_KEY_PASSWORD` environment variables, and creates
`releaseConfig` only when a real keystore path is supplied — a clean clone
builds release unsigned. `android-ci.yml` does not wire signing in today
(`assembleRelease` runs unsigned unless secrets are set). The base64-secret
flow below is the pattern to use when signing is wired into CI:

```yaml
- name: Decode keystore
  env:
    KEYSTORE_BASE64: ${{ secrets.UPLOAD_KEYSTORE_BASE64 }}
  run: |
    echo "$KEYSTORE_BASE64" | base64 -d > $RUNNER_TEMP/upload.jks
    echo "KEYSTORE_FILE=$RUNNER_TEMP/upload.jks" >> $GITHUB_ENV

- name: Build release bundle
  env:
    KEYSTORE_PASSWORD: ${{ secrets.KEYSTORE_PASSWORD }}
    KEY_ALIAS: ${{ secrets.KEY_ALIAS }}
    KEY_PASSWORD: ${{ secrets.KEY_PASSWORD }}
  run: gradle :app:bundleRelease
```

Wire the env vars in `app/build.gradle.kts`:

```kotlin
android.signingConfigs {
    register("release") {
        storeFile = System.getenv("KEYSTORE_FILE")?.let(::file)
        storePassword = System.getenv("KEYSTORE_PASSWORD")
        keyAlias = System.getenv("KEY_ALIAS")
        keyPassword = System.getenv("KEY_PASSWORD")
    }
}
android.buildTypes.release.signingConfig = android.signingConfigs.getByName("release")
```

In this repo the config is named `releaseConfig` (not `release`) and reads
`HARIMU_KEYSTORE_FILE` / `HARIMU_KEYSTORE_PASSWORD` / `HARIMU_KEY_ALIAS` /
`HARIMU_KEY_PASSWORD` — adapt the env names above to that wiring
(`app/build.gradle.kts`).

### 5. Play Store Publishing — Gradle Play Publisher (not configured)

> **Not configured in this repo:** `com.github.triplet.play` appears in no
> build file or catalog. Install the plugin first before using any step below;
> do not present it as part of HariMu's current pipeline.

```kotlin
plugins { id("com.github.triplet.play") version "3.11.0" }

play {
    serviceAccountCredentials.set(file(System.getenv("PLAY_SERVICE_ACCOUNT_JSON") ?: "/dev/null"))
    defaultToAppBundles.set(true)
    track.set("internal")        // internal → alpha → beta → production
    releaseStatus.set(ReleaseStatus.DRAFT)
}
```

Release workflow (triggered by tag):

```yaml
on:
  push:
    tags: [ 'v*' ]

jobs:
  release:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@11bd71901bbe5b1630ceea73d27597364c9af683 # v4.2.2
      - uses: actions/setup-java@cf277c60eb25467037889841efdb72551f06f6c3 # v4
        with: { distribution: temurin, java-version: '21' }
      - uses: gradle/actions/setup-gradle@ed408507eac070d1f99cc633dbcf757c94c7933a # v4.4.3
      - name: Write service account JSON
        run: echo '${{ secrets.PLAY_SERVICE_ACCOUNT_JSON }}' > $RUNNER_TEMP/play.json
      - name: Publish internal track
        env:
          PLAY_SERVICE_ACCOUNT_JSON: ${{ runner.temp }}/play.json
          # keystore secrets as in step 4
        run: gradle publishReleaseBundle --track=internal
```

### 6. Firebase App Distribution (Internal Builds) (not configured)

> **Not configured in this repo:** the Firebase App Distribution plugin
> (`com.google.firebase.appdistribution`) appears in no build file or catalog.
> Install it first before using any step below.

```kotlin
plugins { id("com.google.firebase.appdistribution") version "5.0.0" }

firebaseAppDistribution {
    artifactType = "APK"
    groups = "qa,stakeholders"
    releaseNotesFile = "release-notes.txt"
    serviceCredentialsFile = System.getenv("FIREBASE_SERVICE_ACCOUNT_JSON") ?: ""
}
```

```yaml
- run: gradle :app:appDistributionUploadRelease
  env:
    FIREBASE_SERVICE_ACCOUNT_JSON: ${{ runner.temp }}/firebase.json
```

### 7. Quality Gates

This repo has no `gradlew` wrapper — use the installed `gradle` command, as CI does.

| Gate | Command | Fail criterion |
|---|---|---|
| Compile | `gradle assembleDebug` | any error |
| Format | `java -jar ktlint-cli.jar "app/src/**/*.kt"` (ktlint 1.5.0, SHA-1 verified — see §1) | any formatting violation |
| Lint | `gradle lintDebug` | warnings with `-Dlint.abortOnError=true` for new issues |
| Unit tests | `gradle testDebugUnitTest` | any failure |
| Screenshots | not configured (no Paparazzi or screenshot-test dependency in this repo) | — |
| Baseline profile | not configured (no baseline-profile setup in this repo) | — |

detekt is **not** a gate here: the plugin is not applied (only `config/detekt/detekt.yml` exists), so `./gradlew detekt` does not exist.

### 8. Instrumented Tests on Emulator

The repo's instrumented job (`.github/workflows/android-ci.yml`, `instrumented`) runs on `ubuntu-latest` with `reactivecircus/android-emulator-runner@v2.38.0`, API level 34, `target: google_apis`, and is **optional** (`continue-on-error: true` — a failure here does not fail the workflow). It also has a known TODO: the `androidTest` dependencies are not added yet, so the job cannot pass until they are.

```yaml
  instrumented:
    runs-on: ubuntu-latest
    timeout-minutes: 45
    continue-on-error: true   # optional: failure here does NOT fail the workflow
    steps:
      - uses: actions/checkout@11bd71901bbe5b1630ceea73d27597364c9af683 # v4.2.2
      - uses: actions/setup-java@cf277c60eb25467037889841efdb72551f06f6c3 # v4
        with: { distribution: temurin, java-version: '21' }
      - uses: gradle/actions/setup-gradle@ed408507eac070d1f99cc633dbcf757c94c7933a # v4.4.3
        with: { gradle-version: '9.3.1' }
      - uses: reactivecircus/android-emulator-runner@a421e43855164a8197daf9d8d40fe71c6996bb0d # v2.38.0
        with:
          api-level: 34
          target: google_apis
          arch: x86_64
          disable-animations: true
          script: gradle connectedDebugAndroidTest
```

Gradle Managed Devices (`gradle pixel6api34DebugAndroidTest`) is an alternative — no external action required, AGP starts the emulator — but no managed device is configured in this repo today.

### 9. Secrets Hygiene

- Never log secrets. `echo "::add-mask::$VALUE"` if you must interact with one.
- Rotate Play and Firebase service accounts annually.
- Pin all GitHub Actions to a commit SHA, not a mutable tag, for supply-chain safety.

## Checklist
- [ ] Workflow uses `actions/setup-java` (Temurin 21) + `gradle/actions/setup-gradle` (Gradle 9.3.1).
- [ ] `concurrency.cancel-in-progress: true` is set.
- [ ] ktlint 1.5.0 formatting passes (`android-ci.yml` `android` job).
- [ ] Keystore is supplied via `keystore.properties` or `HARIMU_KEYSTORE_*` env vars, never committed.
- [ ] Play Publisher / Firebase App Distribution steps are marked "only if configured" — neither plugin is installed in this repo.
- [ ] Reports upload as artifacts on failure.
- [ ] Instrumented tests run as the single-API (34), optional, `continue-on-error` emulator job — not a matrix.
- [ ] All third-party actions are pinned to SHAs.
