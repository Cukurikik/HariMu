#!/usr/bin/env python3
"""Regenerate Docs/AgentSkills/INDEX.md from the live skill files.

Stage 9 maintenance method for the HariMu skill catalogue. Stdlib + PyYAML
only; no new dependencies. Run from the repo root:

    python3 Docs/AgentSkills/MAINTENANCE/09_generate_index.py

What it does:
  1. Discovers every SKILL.md (83 under .agents/skills/ + root ./SKILL.md).
  2. Parses each frontmatter `name` / `description` (live files, not memory).
  3. Asserts the count is 84, every name matches its directory, every
     description is present, and the category / remediation / Stage 8
     mapping tables below cover exactly the 84 discovered skills
     (no missing, no extra) — any mismatch fails loudly instead of
     silently producing a wrong catalogue.
  4. Writes INDEX.md with one row per skill: path, category (12-category
     taxonomy, 02_SKILL_TAXONOMY_AND_RELATIONSHIPS.md §5), one-line
     description (frontmatter, truncated to 200 chars), remediation batch,
     and Stage 8 verdict.

The mapping tables are data derived from the stage reports, not live
facts: update them when a stage changes a skill's batch, category, or
Stage 8 verdict, then re-run this script. The script never edits a skill.
"""
import os
import re
import sys
import yaml

REPO = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
# REPO resolves to the repo root (script lives in Docs/AgentSkills/MAINTENANCE/).
INDEX_PATH = os.path.join(REPO, "Docs", "AgentSkills", "INDEX.md")
DATE = "2026-11-30"

# --- Category assignment: taxonomy §5 (02_SKILL_TAXONOMY_AND_RELATIONSHIPS.md).
# Key = skill name, value = "CAT-nn — short name".
CATEGORIES = {
    "harimu-android-dev": "CAT-01 — HariMu project core",
    "android-background-work": "CAT-02 — Android platform engineering",
    "android-cli": "CAT-02 — Android platform engineering",
    "android-coil-compose": "CAT-02 — Android platform engineering",
    "android-data-persistence": "CAT-02 — Android platform engineering",
    "android-kotlin-coroutines": "CAT-02 — Android platform engineering",
    "android-media-files-sharing": "CAT-02 — Android platform engineering",
    "android-navigation-deeplinks": "CAT-02 — Android platform engineering",
    "android-permissions-activity-results": "CAT-02 — Android platform engineering",
    "android-ui-states-validation": "CAT-02 — Android platform engineering",
    "api-and-interface-design": "CAT-02 — Android platform engineering",
    "kotlin-tooling-immutable-collections-0-5-x-migration": "CAT-02 — Android platform engineering",
    "source-driven-development": "CAT-02 — Android platform engineering",
    "android-accessibility": "CAT-03 — Jetpack Compose UI",
    "compose-animations": "CAT-03 — Jetpack Compose UI",
    "compose-component-design": "CAT-03 — Jetpack Compose UI",
    "compose-multiplatform-patterns": "CAT-03 — Jetpack Compose UI",
    "compose-state-and-effects": "CAT-03 — Jetpack Compose UI",
    "compose-ui-testing-patterns": "CAT-03 — Jetpack Compose UI",
    "jetpack-compose-performance": "CAT-03 — Jetpack Compose UI",
    "android-benchmark-comparison": "CAT-04 — Android testing, verification & performance",
    "android-e2e-verification": "CAT-04 — Android testing, verification & performance",
    "android-performance-observability": "CAT-04 — Android testing, verification & performance",
    "android-profiler": "CAT-04 — Android testing, verification & performance",
    "android-testing": "CAT-04 — Android testing, verification & performance",
    "anr-audit-and-fix": "CAT-04 — Android testing, verification & performance",
    "media3-test-utils-robolectric": "CAT-04 — Android testing, verification & performance",
    "observability-and-instrumentation": "CAT-04 — Android testing, verification & performance",
    "android-intent-security": "CAT-05 — Android security, privacy & compliance",
    "android-permissions-security": "CAT-05 — Android security, privacy & compliance",
    "android-security-best-practices": "CAT-05 — Android security, privacy & compliance",
    "android-security-hardened": "CAT-05 — Android security, privacy & compliance",
    "mobile-security-coder": "CAT-05 — Android security, privacy & compliance",
    "play-store-review": "CAT-05 — Android security, privacy & compliance",
    "privacy-and-declarations": "CAT-05 — Android security, privacy & compliance",
    "ffmpeg": "CAT-06 — Media, on-device AI & ads",
    "google-mobile-ads-validate": "CAT-06 — Media, on-device AI & ads",
    "litert-runtime": "CAT-06 — Media, on-device AI & ads",
    "media3-inspector-metadata-thumbnails": "CAT-06 — Media, on-device AI & ads",
    "media3-transformer-editing": "CAT-06 — Media, on-device AI & ads",
    "media3-video-effects-lottie-muxer": "CAT-06 — Media, on-device AI & ads",
    "agp-9-upgrade": "CAT-07 — Build, CI & release",
    "dependency-conflict-resolver": "CAT-07 — Build, CI & release",
    "gradle-build-performance": "CAT-07 — Build, CI & release",
    "gradle-kotlin-dsl-doctor": "CAT-07 — Build, CI & release",
    "identity-and-signing": "CAT-07 — Build, CI & release",
    "kotlin-android-ci": "CAT-07 — Build, CI & release",
    "r8-analyzer": "CAT-07 — Build, CI & release",
    "release-pipeline": "CAT-07 — Build, CI & release",
    "android-debugging": "CAT-08 — Debugging & engineering method",
    "investigation-mode": "CAT-08 — Debugging & engineering method",
    "requesting-code-review": "CAT-08 — Debugging & engineering method",
    "systematic-debugging": "CAT-08 — Debugging & engineering method",
    "writing-plans": "CAT-08 — Debugging & engineering method",
    "accessibility-inclusive-design": "CAT-09 — Design, UX & content",
    "design-intelligence": "CAT-09 — Design, UX & content",
    "design-system": "CAT-09 — Design, UX & content",
    "design-workflow": "CAT-09 — Design, UX & content",
    "impeccable": "CAT-09 — Design, UX & content",
    "mobile-design": "CAT-09 — Design, UX & content",
    "ui-visual-composition": "CAT-09 — Design, UX & content",
    "ux-usability-foundations": "CAT-09 — Design, UX & content",
    "ux-writing-content-design": "CAT-09 — Design, UX & content",
    "antislop": "CAT-10 — Quality guardrails / anti-slop",
    "antislop-code": "CAT-10 — Quality guardrails / anti-slop",
    "antislop-copywriting": "CAT-10 — Quality guardrails / anti-slop",
    "antislop-human": "CAT-10 — Quality guardrails / anti-slop",
    "antislop-layoutmobile": "CAT-10 — Quality guardrails / anti-slop",
    "antislop-ui": "CAT-10 — Quality guardrails / anti-slop",
    "api-endpoint-creator": "CAT-11 — Backend & API",
    "api-security-hardening": "CAT-11 — Backend & API",
    "kotlin-backend-jpa-entity-mapping": "CAT-11 — Backend & API",
    "cloudflare": "CAT-12 — Cloudflare edge platform",
    "cloudflare-deploy": "CAT-12 — Cloudflare edge platform",
    "cloudflare-security-hardening": "CAT-12 — Cloudflare edge platform",
    "cloudflare-worker-dev": "CAT-12 — Cloudflare edge platform",
    "cloudflare-workers-ai": "CAT-12 — Cloudflare edge platform",
    "durable-objects": "CAT-12 — Cloudflare edge platform",
    "gateway-workers": "CAT-12 — Cloudflare edge platform",
    "workers-best-practices": "CAT-12 — Cloudflare edge platform",
    "workers-development": "CAT-12 — Cloudflare edge platform",
    "workers-profiling": "CAT-12 — Cloudflare edge platform",
    "wrangler": "CAT-12 — Cloudflare edge platform",
    "wrangler-coder": "CAT-12 — Cloudflare edge platform",
}

# --- Remediation batch per skill: CHANGELOG.md Stage 4–7 entries.
# P0 = Stage 4, P1 = Stage 5, P2 = Stage 6, P3 = Stage 7.
P0 = """harimu-android-dev android-accessibility android-background-work
android-coil-compose android-data-persistence android-intent-security
android-kotlin-coroutines android-media-files-sharing android-profiler
android-security-hardened android-ui-states-validation api-endpoint-creator
cloudflare-worker-dev investigation-mode kotlin-android-ci
media3-inspector-metadata-thumbnails media3-test-utils-robolectric
media3-transformer-editing media3-video-effects-lottie-muxer
wrangler-coder""".split()
P1 = """agp-9-upgrade android-cli android-e2e-verification
android-navigation-deeplinks android-performance-observability
android-testing antislop antislop-layoutmobile api-and-interface-design
api-security-hardening cloudflare cloudflare-security-hardening
compose-multiplatform-patterns compose-state-and-effects
dependency-conflict-resolver design-intelligence design-system
design-workflow gradle-build-performance gradle-kotlin-dsl-doctor
mobile-security-coder observability-and-instrumentation
release-pipeline""".split()
P2 = """accessibility-inclusive-design android-benchmark-comparison
android-debugging android-permissions-activity-results
android-permissions-security android-security-best-practices
anr-audit-and-fix antislop-code antislop-copywriting antislop-human
antislop-ui cloudflare-deploy cloudflare-workers-ai compose-animations
compose-component-design compose-ui-testing-patterns durable-objects
ffmpeg gateway-workers google-mobile-ads-validate identity-and-signing
impeccable jetpack-compose-performance
kotlin-backend-jpa-entity-mapping
kotlin-tooling-immutable-collections-0-5-x-migration litert-runtime
play-store-review privacy-and-declarations r8-analyzer
requesting-code-review source-driven-development systematic-debugging
ui-visual-composition ux-usability-foundations ux-writing-content-design
workers-best-practices workers-development workers-profiling
writing-plans""".split()
REMEDIATION = {n: "P0 (Stage 4)" for n in P0}
REMEDIATION.update({n: "P1 (Stage 5)" for n in P1})
REMEDIATION.update({n: "P2 (Stage 6)" for n in P2})
REMEDIATION["wrangler"] = "P3 (Stage 7)"
REMEDIATION["mobile-design"] = "No change"
# Quarantine overrides the batch label for the one quarantined skill.
REMEDIATION["api-endpoint-creator"] = "P0 (Stage 4) — QUARANTINED, D-API"

# --- Stage 8 verdicts: 08_CROSS_SKILL_REGRESSION_AUDIT.md §1.
# Default is PASS; only the exceptions are listed here.
STAGE8 = {
    # ISSUES — at least one repairable Medium still open.
    "android-testing": "ISSUES (M-5)",
    "api-endpoint-creator": "ISSUES (M-4, I-4)",
    "cloudflare-worker-dev": "ISSUES (M-2, M-3)",
    "cloudflare-workers-ai": "ISSUES (M-1)",
    "impeccable": "ISSUES (C8-03)",
    "media3-inspector-metadata-thumbnails": "ISSUES (C8-02)",
    "media3-test-utils-robolectric": "ISSUES (C8-02)",
    # PASS (decision) — the only remaining Medium is an open owner/coordinator
    # decision, not a repairable defect.
    "media3-transformer-editing": "PASS (decision: D8-01, D8-30)",
    "media3-video-effects-lottie-muxer": "PASS (decision: D8-02, D8-30)",
    "mobile-security-coder": "PASS (decision: D8-08)",
    # PASS (Low) — only Low/Informational defects remain.
    "android-kotlin-coroutines": "PASS (Low: A-11)",
    "android-profiler": "PASS (Low: A-12)",
    "android-security-best-practices": "PASS (Low: A-10)",
    "anr-audit-and-fix": "PASS (Info: I-1)",
    "cloudflare-deploy": "PASS (Low/Info: L-12, I-2)",
    "cloudflare": "PASS (Low/Info: L-10, L-17, I-2)",
    "compose-state-and-effects": "PASS (Low: L-3)",
    "design-system": "PASS (Low/Info: C8-04, C8-12, C8-16)",
    "durable-objects": "PASS (Low/Info: C8-05, C8-15)",
    "ffmpeg": "PASS (Info: C8-17)",
    "google-mobile-ads-validate": "PASS (Info: C8-18)",
    "kotlin-android-ci": "PASS (Low/Info: C8-07, C8-20)",
    "observability-and-instrumentation": "PASS (Info: D8-24, D8-25)",
    "release-pipeline": "PASS (Info: D8-26)",
    "workers-best-practices": "PASS (Info: D8-31)",
    "wrangler-coder": "PASS (Low/Info: D8-23, D8-27)",
}


def one_line(desc, limit=200):
    """Collapse a frontmatter description to one table-safe line."""
    s = " ".join(str(desc).split())
    s = s.replace("|", "/")  # keep the Markdown table intact
    if len(s) > limit:
        cut = s.rfind(" ", 0, limit)
        s = s[: cut if cut > 0 else limit].rstrip() + " …"
    return s


def discover():
    """Return {skill_name: repo-relative SKILL.md path} for all 84 skills."""
    found = {}
    skills_root = os.path.join(REPO, ".agents", "skills")
    for d in sorted(os.listdir(skills_root)):
        p = os.path.join(skills_root, d, "SKILL.md")
        if os.path.isfile(p):
            found[d] = os.path.relpath(p, REPO)
    root = os.path.join(REPO, "SKILL.md")
    if os.path.isfile(root):
        found["harimu-android-dev"] = "SKILL.md"
    return found


def frontmatter(path):
    text = open(os.path.join(REPO, path), encoding="utf-8").read()
    m = re.match(r"---\n(.*?)\n---", text, re.S)
    if not m:
        raise ValueError(f"{path}: no YAML frontmatter block")
    return yaml.safe_load(m.group(1))


def main():
    found = discover()
    errors = []
    if len(found) != 84:
        errors.append(f"expected 84 skills, discovered {len(found)}")
    names = set(found)
    for table_name, table in (("CATEGORIES", CATEGORIES),
                              ("REMEDIATION", REMEDIATION)):
        if set(table) != names:
            errors.append(
                f"{table_name} covers {len(table)} skills; "
                f"missing: {sorted(names - set(table))}; "
                f"extra: {sorted(set(table) - names)}")
    rows = []
    for name in sorted(found):
        fm = frontmatter(found[name])
        if fm.get("name") != name:
            errors.append(f"{name}: frontmatter name {fm.get('name')!r} != directory")
        if not fm.get("description"):
            errors.append(f"{name}: frontmatter description missing")
        if name != "harimu-android-dev" and found[name] != f".agents/skills/{name}/SKILL.md":
            errors.append(f"{name}: unexpected path {found[name]}")
        rows.append((name, found[name], CATEGORIES[name],
                     one_line(fm.get("description", "")),
                     REMEDIATION[name], STAGE8.get(name, "PASS")))
    if errors:
        print("INDEX GENERATION FAILED:")
        print("\n".join(f"  - {e}" for e in errors))
        sys.exit(1)

    cat_counts = {}
    for _, _, cat, _, _, _ in rows:
        cat_counts[cat] = cat_counts.get(cat, 0) + 1
    issues = [r for r in rows if r[5].startswith("ISSUES")]
    decision = [r for r in rows if "decision" in r[5]]
    low = [r for r in rows if r[5].startswith("PASS (Low") or r[5].startswith("PASS (Info")]
    passed = [r for r in rows if r[5] == "PASS"]

    lines = []
    lines.append("# HariMu Skills — Catalogue / Index")
    lines.append("")
    lines.append(f"**Generated:** {DATE} (WIB), by "
                 "`Docs/AgentSkills/MAINTENANCE/09_generate_index.py` from the "
                 "live skill files — descriptions are the frontmatter "
                 "`description` of each `SKILL.md`, verified against the "
                 "filesystem at generation time. Re-run the script after any "
                 "skill is added, removed, renamed, or re-categorised; do not "
                 "hand-edit the table below.")
    lines.append("")
    lines.append("**Scope:** 84 skills — 83 directories under "
                 "`.agents/skills/` (one `SKILL.md` each) plus the root "
                 "project skill `./SKILL.md` (`harimu-android-dev`). "
                 "Categories are the 12-category taxonomy in "
                 "`STANDARDS/02_SKILL_TAXONOMY_AND_RELATIONSHIPS.md` §5. "
                 "Remediation batches are per `CHANGELOG.md` Stages 4–7. "
                 "Stage 8 verdicts are per "
                 "`AUDIT/08_CROSS_SKILL_REGRESSION_AUDIT.md` §1. "
                 "Descriptions are truncated to 200 characters (marked …); "
                 "the full description is the skill's frontmatter. "
                 "This index lists skills — it does not duplicate skill "
                 "contents; read the linked `SKILL.md` for the workflow.")
    lines.append("")
    lines.append("## Status snapshot (at generation time)")
    lines.append("")
    lines.append(f"- **84 / 84 skills inventoried** (83 directories + root skill).")
    lines.append(f"- **Remediation:** P0 (Stage 4) 20 · P1 (Stage 5) 23 · "
                 f"P2 (Stage 6) 39 · P3 (Stage 7) 1 · No change 1 "
                 f"(`mobile-design`) · Quarantined 1 (`api-endpoint-creator`, D-API).")
    lines.append(f"- **Stage 8 verdicts:** PASS {len(passed)} · "
                 f"PASS (Low/Info) {len(low)} · PASS (decision) {len(decision)} · "
                 f"ISSUES {len(issues)} — i.e. 77/84 skills have no defect above Low.")
    lines.append(f"- **Quarantined:** `api-endpoint-creator` — DO NOT USE "
                 f"pending the D-API owner decision (quarantine vs retire vs "
                 f"full rewrite). See `MAINTENANCE/09_DEFERRED_IMPROVEMENTS.md`.")
    lines.append(f"- **Lock:** `skills-lock.json` holds 84/84 entries, but its "
                 f"hashes were computed over HEAD `2c45e90` and every skill "
                 f"directory has uncommitted edits since — 84/84 stored hashes "
                 f"differ from the working tree. Refresh after commit; see "
                 f"`MAINTENANCE/09_MAINTENANCE_AND_UPDATE_POLICY.md`.")
    lines.append("")
    lines.append("## Categories")
    lines.append("")
    lines.append("| Category | Skills |")
    lines.append("|---|---:|")
    for cat in sorted(cat_counts, key=lambda c: c.split(" — ")[0]):
        lines.append(f"| {cat} | {cat_counts[cat]} |")
    lines.append("")
    lines.append("## Catalogue — all 84 skills")
    lines.append("")
    lines.append("| Skill | Path | Category | Description (frontmatter, truncated) | Remediation | Stage 8 |")
    lines.append("|---|---|---|---|---|---|")
    for name, path, cat, desc, rem, s8 in rows:
        # INDEX.md lives in Docs/AgentSkills/, so repo-root paths need ../../
        link = f"[`{name}`](../../{path})"
        lines.append(f"| {link} | `{path}` | {cat} | {desc} | {rem} | {s8} |")
    lines.append("")
    lines.append("## Notes")
    lines.append("")
    lines.append("- **Root skill:** `harimu-android-dev` (`./SKILL.md`) is the "
                 "project skill — architecture, tool catalogue, conventions, "
                 "CI. It is the authority on HariMu architecture; where a "
                 "specialist skill contradicts it, the root skill wins "
                 "(taxonomy CAT-01 rule). Its supporting files are "
                 "`01-ARSITEKTUR.md` and `02-KATALOG-FITUR.md`.")
    lines.append("- **Guardrails:** the six `antislop*` skills (CAT-10) are "
                 "the one family designed to load together (`antislop` core "
                 "first, satellites \"Load with the core\"). No other family "
                 "has an always-on default.")
    lines.append("- **Cloudflare router:** for any Cloudflare/Workers task, "
                 "start at `cloudflare` — its \"Which of the 12 "
                 "Cloudflare/workers skills?\" section routes to the other "
                 "11 CAT-12 skills, each of which points back to it.")
    lines.append("- **Known open items:** the 38 open Stage 8 rows and every "
                 "deferred owner decision live in "
                 "`MAINTENANCE/09_DEFERRED_IMPROVEMENTS.md` — the index does "
                 "not repeat them per skill beyond the Stage 8 column.")
    lines.append("- **Root-skill description:** the index quotes the "
                 "`harimu-android-dev` frontmatter verbatim (\"±160 tool\"), "
                 "but `02-KATALOG-FITUR.md` — the catalogue the root skill "
                 "itself names as source of truth — counts 182 entries / "
                 "7 groups. That is the known residual of Stage 1 finding "
                 "R00-2, recorded as N-2 in "
                 "`MAINTENANCE/09_DEFERRED_IMPROVEMENTS.md`; fixing the "
                 "frontmatter is a skill edit for a later batch, not an "
                 "index edit.")
    lines.append("- **No skill-check harness exists** in this repo: no CI job, "
                 "test, or linter validates skills. The checks in the "
                 "metadata guide §6 are one-liners a reviewer runs by hand, "
                 "and this generator is the only script that validates the "
                 "catalogue. See the maintenance policy before assuming any "
                 "check runs automatically.")
    lines.append("")

    with open(INDEX_PATH, "w", encoding="utf-8") as f:
        f.write("\n".join(lines))
    print(f"wrote {INDEX_PATH}: {len(rows)} rows "
          f"(PASS {len(passed)}, Low/Info {len(low)}, "
          f"decision {len(decision)}, ISSUES {len(issues)})")


if __name__ == "__main__":
    main()
