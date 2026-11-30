---
name: gradle-build-performance
description: Use when Android/Gradle builds are slow — diagnosing bottlenecks with build scans, enabling configuration cache, migrating kapt to KSP, fixing cache misses, and optimizing CI/CD build times.
metadata:
  version: "0.1.0"
  last-reviewed: "2026-11-30"
---

# Gradle Build Performance

This reference covers the workflow discipline plus the patterns that move the needle and are easy to get wrong, not the standard knobs (`org.gradle.caching`, `org.gradle.parallel`, `org.gradle.jvmargs`, `android.nonTransitiveRClass`, `kapt` → `ksp`).

**Workflow:** check the current state first (see below) → measure a baseline (clean + incremental) → `gradle assembleDebug --scan` (or `--profile` for a no-upload report) → find the slow phase (configuration / execution / dependency resolution) in the Build Scan timeline → apply **one** optimization at a time → measure again. Batching changes means you never learn what helped.

(HariMu has no Gradle wrapper — CI uses bare `gradle` 9.3.1 via
`gradle/actions/setup-gradle` — so use `gradle`, not `./gradlew`.)

## Check current state first

Before recommending any flag, read the repo's actual build state:

- `gradle.properties` — HariMu's contains only `org.gradle.jvmargs`,
  `android.useAndroidX`, `kotlin.code.style`, and
  `android.nonTransitiveRClass`. None of the suggested flags below
  (`org.gradle.configuration-cache`, `org.gradle.caching`,
  `org.gradle.parallel`) are set today, so do not claim they are.
- `.github/workflows/android-ci.yml` and `android-unit-tests.yml` — CI runs
  `gradle testDebugUnitTest` (plus `assembleDebug` / `lintDebug`); there is
  no build-scan step in CI.
- `gradle/libs.versions.toml` — the version authority (AGP 9.1.1, Kotlin
  2.2.10, KSP 2.3.5).

Verify each change with its own command, e.g. after enabling the
configuration cache: `gradle :app:assembleDebug --configuration-cache`
then a second run to confirm the cache is reused; after a dependency change:
`gradle :app:dependencies` / `gradle testDebugUnitTest`. If a change cannot
be verified, say so instead of claiming a speedup.

## Configuration phase — the cheapest wins

- **Configuration cache** (`org.gradle.configuration-cache=true`, AGP 8+) skips the entire configuration phase when inputs are unchanged. Start with `org.gradle.configuration-cache.problems=warn`, move to `fail` once clean.
- **No I/O during configuration.** A `file("version.txt").readText()`, a network call, or `exec {}` at configuration time breaks the configuration cache and slows every build — defer it to execution: `providers.fileContents(layout.projectDirectory.file("version.txt")).asText`.
- **Lazy task registration** — `tasks.register("x") { … }` (configured only if it's in the execution graph), never `tasks.create("x") { … }` (eager).
- **Convention plugins, not `subprojects {}` / `allprojects {}`** — those root-build blocks eagerly evaluate every subproject. Move shared config into convention plugins (see the local [`agp-9-upgrade`](../agp-9-upgrade/SKILL.md) skill for the AGP 9 migration context; there is no `android-gradle-logic` skill in this repo).

## kapt → KSP (mandatory on AGP 9)

KSP is typically ~2× faster than kapt in Google's guidance — treat that as
a rough figure, not a measured fact for this repo; measure the before/after
here rather than assuming the number. **AGP 9 makes the migration mandatory**
— it has built-in Kotlin support and `org.jetbrains.kotlin.kapt` is
incompatible with it. That migration is **already done in HariMu**: the repo
uses KSP (`com.google.devtools.ksp`, Room compiler via KSP) and has no kapt
to migrate. For annotation processors with no KSP equivalent, the fallback
is `com.android.legacy-kapt` (same version as AGP).

Do not "fix" HariMu's KSP pin on the strength of the old claim that "AGP 9
needs KSP 2.3.6+ and Hilt 2.59.2+": that floor comes from Google's AGP 9
upgrade skill and tracks the Kotlin 2.3.x line (KSP versions track the
Kotlin Gradle Plugin version). It is not the AGP 9.0 floor in the official
release notes, whose compatibility table pins KGP 2.2.10 and only forces a
KSP upgrade below 2.2.10-2.0.2. HariMu runs AGP 9.1.1 with KGP 2.2.10 and
KSP 2.3.5 and builds green in CI. The Hilt floor is moot here — the repo
has no Hilt at all. Before changing any KSP/Hilt pin, verify the pairing in
the KSP release notes. The step-by-step migration is in the local
[`agp-9-upgrade`](../agp-9-upgrade/SKILL.md) skill; see JetBrains'
[`kotlin-tooling-agp9-migration`](https://github.com/Kotlin/kotlin-agent-skills/tree/main/skills/kotlin-tooling-agp9-migration)
skill (external) for the broader AGP 9 mechanics.

## Dependency resolution

- **Pin versions** — a dynamic `1.0.+` or `-SNAPSHOT` forces a network resolution check on every build. Pin `1.2.3`.
- **Repository order** — Gradle checks repositories in declaration order; put the most-used first (`google()` then `mavenCentral()`, third-party last).

## A reasonable `gradle.properties` baseline (target state, not current state)

The block below is a *proposed* baseline to adopt one flag at a time with
verification (see "Check current state first") — HariMu's
`gradle.properties` does not contain these flags today.

```properties
org.gradle.configuration-cache=true
org.gradle.caching=true
org.gradle.parallel=true
org.gradle.jvmargs=-Xmx4g -XX:+UseParallelGC
android.nonTransitiveRClass=true
```
