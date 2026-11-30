#!/usr/bin/env bash
set -euo pipefail
# Skill: Android Performance Observability
# Canonical path: .agents/skills/android-performance-observability
# Runs the skill's three example checks against the real repo.
cd "$(git rev-parse --show-toplevel)"
echo "== Happy path: audit the repo for profiling/benchmark hooks =="
rg -n "baseline|macrobenchmark|profileable|JankStats|Trace|Perfetto" . || true
echo "== Edge case: release-like build of the real app =="
gradle :app:assembleDebug
echo "== Failure recovery: which ladder rungs exist in the build files =="
rg -n "baseline|macrobenchmark|profileable|JankStats" gradle/libs.versions.toml app/build.gradle.kts || echo "(no matches — those rungs are absent/aspirational, see SKILL.md)"
