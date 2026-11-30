#!/usr/bin/env bash
# Runs the Android Permissions Activity Results example checks against the real
# HariMu surfaces. Run from the repo root (the checkout containing .agents/skills/).
# Canonical path: .agents/skills/android-permissions-activity-results
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "$0")/../../../.." && pwd)"
cd "$REPO_ROOT"

echo "Skill: Android Permissions Activity Results"
echo "Canonical path: .agents/skills/android-permissions-activity-results"

echo "Happy path: Activity Result contracts and permission launch points exist"
rg -n "rememberLauncherForActivityResult|RequestPermission|RequestMultiplePermissions|PickVisualMedia|OpenDocument|TakePicture" \
  app/src/main/java/com/harimu/app/core/design/ToolFileComponents.kt \
  app/src/main/java/com/harimu/app/core/design/ToolInputComponents.kt

echo "Edge case: notification and media permission paths declared"
rg -n "POST_NOTIFICATIONS|READ_MEDIA_|READ_EXTERNAL_STORAGE|PickVisualMedia" \
  app/src/main/AndroidManifest.xml \
  app/src/main/java/com/harimu/app/core/design/ToolFileComponents.kt

echo "Failure recovery: runtime permission requests are distinguishable from picker flows"
rg -n "ActivityResultContracts.RequestPermission|ActivityResultContracts.RequestMultiplePermissions" \
  app/src/main/java

echo "All android-permissions-activity-results example checks passed."
