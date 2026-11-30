---
name: agp-9-upgrade
description: Upgrades, or migrates, an Android project to use Android Gradle Plugin
  (AGP) version 9. Do not use this skill for migrating Kotlin Multiplatform (KMP)
  projects.
metadata:
  author: Google LLC
  last-updated: '2026-11-21'
  keywords:
  - Android Gradle Plugin 9
  - AGP 9
  - AGP Upgrade
  - AGP Migration
  - New AGP DSL
  - Migrate to built-in Kotlin
---

# AGP 9 Upgrade

> **Already migrated? Stop here.** This skill is for migrating a project
> *to* AGP 9. If the project already runs AGP 9 or higher, do not run the
> migration steps — verify only (see Verification below). HariMu is already
> migrated: AGP 9.1.1, Kotlin 2.2.10, KSP 2.3.5, no kapt, no Hilt, no
> Paparazzi (`gradle/libs.versions.toml`). The Hilt/Paparazzi steps below
> apply only if the project actually uses them.

## Migration guide

See the [official AGP 9.0 release notes](https://developer.android.com/build/releases/agp-9-0-0-release-notes)
for the major changes, many breaking, in AGP 9 compared to AGP 8. Key breaking
changes, inlined so this skill does not depend on a vendored copy: AGP 9 uses
the new DSL interfaces exclusively (the old `BaseExtension` / variant APIs
such as `applicationVariants` are gone — use the `androidComponents` API);
built-in Kotlin is on by default (the `org.jetbrains.kotlin.android` plugin
is incompatible with the new DSL — migrate to built-in Kotlin or opt out);
AGP 9.0 has a runtime dependency on Kotlin Gradle Plugin 2.2.10.

## Requirements

If the user requests to update or migrate to AGP 9, first check the AGP version
used in the project. If it is lower than 9, stop and ask the user to run the AGP
Upgrade Assistant in Android Studio to update to the latest stable version of
AGP, and confirm when done. The user may also request that this requirement be
skipped; if this is the case, you should update the version of AGP to the latest
stable version as part of the AGP 9 migration. See the
[official AGP 9.0 release notes](https://developer.android.com/build/releases/agp-9-0-0-release-notes) for how to do this.

Each version of AGP has its own set of compatibilities with other tools, such as
Gradle, JDK, and Kotlin. The release notes for each of these versions will
include a **Compatibility** table indicating the minimum versions for these
tools.

Do not use this skill for KMP projects, as they are unsupported.

## Steps

If AGP is already at 9 or higher, then do the following:

### Step 1: Update dependencies

If KSP (`com.google.devtools.ksp`) is used in the project, ensure it is on
version 2.3.6 or higher **when migrating with the Kotlin 2.3.x line** — that
floor comes from Google's AGP 9 upgrade skill and tracks the Kotlin Gradle
Plugin version (KSP versions track KGP versions). It is not a blanket AGP 9
floor: the official AGP 9.0 release notes' compatibility table pins KGP
2.2.10, and AGP only forces a KSP upgrade when KSP is below 2.2.10-2.0.2.
HariMu runs AGP 9.1.1 with KGP 2.2.10 and KSP 2.3.5 and builds green in CI —
do **not** "fix" that working pin on the strength of this skill alone.
Before changing a KSP pin, verify the KSP↔KGP pairing in the KSP release
notes.

If Hilt is used in the project, ensure it is on version 2.59.2 or higher.
**Only if Hilt is used** — HariMu has no Hilt, so this step is a no-op here.

### Step 2: Migrate to built-in Kotlin

See the "Built-in Kotlin" section of the [official AGP 9.0 release notes](https://developer.android.com/build/releases/agp-9-0-0-release-notes) for detailed information.

### Step 3. Migrate to the new AGP DSL

See the [official AGP 9.0 release notes](https://developer.android.com/build/releases/agp-9-0-0-release-notes) for detailed information.

See also [gradle-recipes](references/recipes.md) for examples on how to migrate old code to code
that is compatible with AGP 9 and the new DSL.

### Step 4. Migrate kapt to KSP or legacy-kapt

If KSP (`com.google.devtools.ksp`) or kapt (`org.jetbrains.kotlin.kapt`) are
used in the project, see [KSP, kapt, and legacy-kapt](references/ksp-kapt.md) for detailed migration
steps.

### Step 5. BuildConfig

If any Android module contains custom BuildConfig fields, see [BuildConfig](references/buildconfig.md)
for detailed information.

### Step 6. Update gradle.properties

After the migration, check gradle.properties. Remove the following flags:

1. android.builtInKotlin
2. android.newDsl
3. android.uniquePackageNames
4. android.enableAppCompileTimeRClass

Additionally, delete all temporary files you've created.

## Guidelines

- Never write or run python scripts **as part of the migration itself**
  (upstream guideline for this skill). This does not ban the repo's
  established Python use elsewhere — Python is used for CI log/XML analysis
  in the HariMu CI-fix work.
- Only search the Gradle dependency cache when inspecting external dependencies, and only as a last resort.
- Never add `android.disallowKotlinSourceSets=false` to `gradle.properties`.
- When verifying changes, don't run the `clean` task. This is a waste of time.

## Verification

After migration, verify the following:

1. Gradle IDE sync succeeds.
2. `gradle help` succeeds.
3. `gradle build --dry-run` succeeds.

(HariMu has no Gradle wrapper — CI uses bare `gradle` 9.3.1 via
`gradle/actions/setup-gradle` — so use `gradle`, not `./gradlew`.)

## Troubleshooting

Paparazzi v2.0.0-alpha04 and lower versions have issues with AGP 9. See
[references/paparazzi-gradle-9.md](references/paparazzi-gradle-9.md) for details.
(Only if Paparazzi is used — HariMu does not use it.)
