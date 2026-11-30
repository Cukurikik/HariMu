#!/usr/bin/env bash
# Runs the Android UI States Validation example checks against the real HariMu
# screens. Run from the repo root (the checkout containing .agents/skills/).
# Canonical path: .agents/skills/android-ui-states-validation
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "$0")/../../../.." && pwd)"
cd "$REPO_ROOT"

echo "Skill: Android UI States Validation"
echo "Canonical path: .agents/skills/android-ui-states-validation"

echo "Happy path: a real screen state covers loading/error/stale branches"
rg -n "isLoading|error|isStale" \
  app/src/main/java/com/harimu/app/feature/nusantara/EarthquakeViewModel.kt

echo "Edge case: UiState holders exist across features"
rg -n "data class .*UiState" app/src/main/java/com/harimu/app/feature --type kotlin

echo "Failure recovery: JVM unit tests (connected tests need an emulator)"
gradle testDebugUnitTest

echo "All android-ui-states-validation example checks passed."
