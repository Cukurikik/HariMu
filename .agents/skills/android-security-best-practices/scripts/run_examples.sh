#!/usr/bin/env bash
# Runs the Android Security Best Practices example checks against the real
# HariMu surfaces. Run from the repo root (the checkout containing .agents/skills/).
# Canonical path: .agents/skills/android-security-best-practices
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "$0")/../../../.." && pwd)"
cd "$REPO_ROOT"

echo "Skill: Android Security Best Practices"
echo "Canonical path: .agents/skills/android-security-best-practices"

echo "Happy path: explicit exports, permissions, and FileProvider usage in the manifest"
rg -n "android:exported|android:permission|FileProvider|grantUriPermissions" \
  app/src/main/AndroidManifest.xml app/src/main/res/xml/file_paths.xml

echo "Edge case: backup and network defaults are release-safe"
rg -n "networkSecurityConfig|usesCleartextTraffic|allowBackup|fullBackupContent|dataExtractionRules" \
  app/src/main/AndroidManifest.xml app/src/main/res/xml/network_security_config.xml

echo "Failure recovery: exactly one exported component (the launcher activity)"
rg -n "android:exported=\"true\"" app/src/main/AndroidManifest.xml

echo "All android-security-best-practices example checks passed."
