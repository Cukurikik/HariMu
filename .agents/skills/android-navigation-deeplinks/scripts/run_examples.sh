#!/usr/bin/env bash
set -euo pipefail
# Skill: Android Navigation Deep Links
# Canonical path: .agents/skills/android-navigation-deeplinks
# Runs the skill's three example checks against the real HariMu navigation code.
cd "$(git rev-parse --show-toplevel)"
echo "== Happy path: navigation UI tests =="
gradle :app:testDebugUnitTest --tests "com.harimu.app.HariMuUiAndNavigationTest"
echo "== Edge case: back-stack pattern present =="
rg -n "navigateToTopLevel|popUpTo|launchSingleTop" app/src/main/java/com/harimu/app/navigation/HariMuNavigator.kt
echo "== Failure recovery: OAuth deep link declared and handled =="
rg -n "harimu|OAuthCallbackBus" app/src/main/AndroidManifest.xml app/src/main/java/com/harimu/app/MainActivity.kt app/src/main/java/com/harimu/app/feature/settings/CloudConnectionsCard.kt
