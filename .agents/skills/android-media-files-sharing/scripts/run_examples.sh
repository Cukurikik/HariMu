#!/usr/bin/env bash
# Runs the Android Media Files Sharing example checks against the real HariMu
# surfaces. Run from the repo root (the checkout containing .agents/skills/).
# Canonical path: .agents/skills/android-media-files-sharing
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "$0")/../../../.." && pwd)"
cd "$REPO_ROOT"

echo "Skill: Android Media Files Sharing"
echo "Canonical path: .agents/skills/android-media-files-sharing"

echo "Happy path: FileProvider + picker surfaces exist"
rg -n "getUriForFile|buildShareIntent|PickVisualMedia|OpenDocument" \
  app/src/main/java/com/harimu/app/core/files/FileStorageManager.kt \
  app/src/main/java/com/harimu/app/core/design/ToolFileComponents.kt

echo "Edge case: FileProvider authority and file_paths.xml declared"
rg -n "fileprovider|file_paths" \
  app/src/main/AndroidManifest.xml app/src/main/res/xml/file_paths.xml

echo "Failure recovery: share/open intents carry a temporary read grant"
rg -n "FLAG_GRANT_READ_URI_PERMISSION" \
  app/src/main/java/com/harimu/app/core/files/FileStorageManager.kt

echo "All android-media-files-sharing example checks passed."
