# 00 — Skill Directory Map (Stage 0)

**Stage:** 0 — Repository Discovery & Skill System Inventory. Companion to `00_REPOSITORY_SKILL_INVENTORY.md` (master table, counts, findings). This file maps **where everything lives**.
**Repository:** `Cukurikik/HariMu`, branch `main`, HEAD `7aec842` (2026-11-30). No skill file was edited in Stage 0.

## 1. Roots

```
harimu/                              (repo root)
├── SKILL.md                          R00 harimu-android-dev — root project skill (not a directory skill)
├── 01-ARSITEKTUR.md                  supporting doc for R00 (exists)
├── 02-KATALOG-FITUR.md               supporting doc for R00 (exists)
├── 03-PROMPT-BERTAHAP.md             REFERENCED by R00 (SKILL.md:18) — MISSING
├── skills-lock.json                  provenance lock: 20 of 83 directory skills (§5)
├── metadata.json                     app metadata — NOT skill metadata (see inventory §8)
├── ui_agent.md                       frontend master directive — unclassified (see inventory §8)
├── Docs/AgentSkills/AUDIT/           created by Stage 0 (this file + inventory)
│   ├── 00_REPOSITORY_SKILL_INVENTORY.md
│   └── 00_SKILL_DIRECTORY_MAP.md
└── .agents/
    └── skills/                       83 skill directories, 847 files total
        ├── <name>/SKILL.md           exactly one per directory (83/83)
        ├── <name>/references/        most common supporting subdir
        ├── <name>/scripts/           only where the skill ships scripts
        ├── <name>/agents/            only 11 skills (openai.yaml / *.toml)
        └── <name>/templates|data|examples|…  only where present (see §2)
```

There is no `.agents/skills` index/README/catalogue file, no `.claude/skills/`, no `.github/skills/`, and no `skills/` directory in this repo. The `skillPath` values in `skills-lock.json` refer to upstream layouts that do not exist here.

## 2. Per-skill directory map

Subdirectory counts are file counts inside that subdir. Top-level files other than `SKILL.md` are listed by name.

| ID | Directory | Files | Subdirectories / top-level files | Entry size |
|---|---|---:|---|---|---:|
| R00 | `.` (repo root) | 3 | `01-ARSITEKTUR.md`, `02-KATALOG-FITUR.md` (+ missing `03-PROMPT-BERTAHAP.md`) | 146 lines |
| S01 | `.agents/skills/accessibility-inclusive-design` | 5 | references/ (4) | 351 lines |
| S02 | `.agents/skills/agp-9-upgrade` | 5 | references/ (4) | 104 lines |
| S03 | `.agents/skills/android-accessibility` | 1 | — | 350 lines |
| S04 | `.agents/skills/android-background-work` | 1 | — | 163 lines |
| S05 | `.agents/skills/android-benchmark-comparison` | 1 | — | 69 lines |
| S06 | `.agents/skills/android-cli` | 1 | — | 689 lines |
| S07 | `.agents/skills/android-coil-compose` | 6 | agents/ (1); references/ (3); scripts/ (1) | 77 lines |
| S08 | `.agents/skills/android-data-persistence` | 1 | — | 366 lines |
| S09 | `.agents/skills/android-debugging` | 1 | — | 84 lines |
| S10 | `.agents/skills/android-e2e-verification` | 1 | — | 156 lines |
| S11 | `.agents/skills/android-intent-security` | 1 | — | 574 lines |
| S12 | `.agents/skills/android-kotlin-coroutines` | 1 | — | 480 lines |
| S13 | `.agents/skills/android-media-files-sharing` | 6 | agents/ (1); references/ (3); scripts/ (1) | 74 lines |
| S14 | `.agents/skills/android-navigation-deeplinks` | 6 | agents/ (1); references/ (3); scripts/ (1) | 89 lines |
| S15 | `.agents/skills/android-performance-observability` | 6 | agents/ (1); references/ (3); scripts/ (1) | 77 lines |
| S16 | `.agents/skills/android-permissions-activity-results` | 6 | agents/ (1); references/ (3); scripts/ (1) | 76 lines |
| S17 | `.agents/skills/android-permissions-security` | 5 | references/ (4) | 622 lines |
| S18 | `.agents/skills/android-profiler` | 26 | analysis/ (11); recording/ (10); references/ (4) | 58 lines |
| S19 | `.agents/skills/android-security-best-practices` | 6 | agents/ (1); references/ (3); scripts/ (1) | 78 lines |
| S20 | `.agents/skills/android-security-hardened` | 3 | references/ (2) | 82 lines |
| S21 | `.agents/skills/android-testing` | 1 | — | 83 lines |
| S22 | `.agents/skills/android-ui-states-validation` | 6 | agents/ (1); references/ (3); scripts/ (1) | 70 lines |
| S23 | `.agents/skills/anr-audit-and-fix` | 4 | references/ (3) | 36 lines |
| S24 | `.agents/skills/antislop` | 2 | VERSION | 702 lines |
| S25 | `.agents/skills/antislop-code` | 1 | — | 129 lines |
| S26 | `.agents/skills/antislop-copywriting` | 1 | — | 672 lines |
| S27 | `.agents/skills/antislop-human` | 6 | references/ (2); LICENSE-web-quality-skills; contrast-check.py; contrast-mcp.py | 207 lines |
| S28 | `.agents/skills/antislop-layoutmobile` | 1 | — | 171 lines |
| S29 | `.agents/skills/antislop-ui` | 4 | references/ (2); LICENSE-web-quality-skills | 352 lines |
| S30 | `.agents/skills/api-and-interface-design` | 1 | — | 301 lines |
| S31 | `.agents/skills/api-endpoint-creator` | 4 | error-handling-guide.md; examples.md; testing-patterns.md | 456 lines |
| S32 | `.agents/skills/api-security-hardening` | 2 | references/ (1) | 97 lines |
| S33 | `.agents/skills/cloudflare` | 130 | references/ (129) | 171 lines |
| S34 | `.agents/skills/cloudflare-deploy` | 312 | agents/ (1); assets/ (2); references/ (307); LICENSE.txt | 229 lines |
| S35 | `.agents/skills/cloudflare-security-hardening` | 1 | — | 398 lines |
| S36 | `.agents/skills/cloudflare-worker-dev` | 2 | .claude-plugin/ (1) | 533 lines |
| S37 | `.agents/skills/cloudflare-workers-ai` | 11 | .claude-plugin/ (1); references/ (2); templates/ (6); README.md | 630 lines |
| S38 | `.agents/skills/compose-animations` | 2 | references/ (1) | 72 lines |
| S39 | `.agents/skills/compose-component-design` | 3 | references/ (2) | 53 lines |
| S40 | `.agents/skills/compose-multiplatform-patterns` | 1 | — | 301 lines |
| S41 | `.agents/skills/compose-state-and-effects` | 4 | references/ (3) | 71 lines |
| S42 | `.agents/skills/compose-ui-testing-patterns` | 2 | references/ (1) | 104 lines |
| S43 | `.agents/skills/dependency-conflict-resolver` | 2 | agents/ (1) | 98 lines |
| S44 | `.agents/skills/design-intelligence` | 1 | — | 269 lines |
| S45 | `.agents/skills/design-system` | 28 | data/ (8); references/ (7); scripts/ (11); templates/ (1) | 249 lines |
| S46 | `.agents/skills/design-workflow` | 2 | checklists.md | 128 lines |
| S47 | `.agents/skills/durable-objects` | 5 | references/ (4) | 185 lines |
| S48 | `.agents/skills/ffmpeg` | 2 | reference.md | 433 lines |
| S49 | `.agents/skills/gateway-workers` | 2 | references/ (1) | 43 lines |
| S50 | `.agents/skills/google-mobile-ads-validate` | 6 | references/ (5) | 60 lines |
| S51 | `.agents/skills/gradle-build-performance` | 1 | — | 37 lines |
| S52 | `.agents/skills/gradle-kotlin-dsl-doctor` | 2 | agents/ (1) | 116 lines |
| S53 | `.agents/skills/identity-and-signing` | 4 | scripts/ (1); templates/ (2) | 139 lines |
| S54 | `.agents/skills/impeccable` | 69 | agents/ (6); reference/ (50); scripts/ (12) | 88 lines |
| S55 | `.agents/skills/investigation-mode` | 1 | — | 64 lines |
| S56 | `.agents/skills/jetpack-compose-performance` | 10 | references/ (9) | 194 lines |
| S57 | `.agents/skills/kotlin-android-ci` | 2 | references/ (1) | 234 lines |
| S58 | `.agents/skills/kotlin-backend-jpa-entity-mapping` | 1 | — | 183 lines |
| S59 | `.agents/skills/kotlin-tooling-immutable-collections-0-5-x-migration` | 1 | — | 173 lines |
| S60 | `.agents/skills/litert-runtime` | 5 | references/ (4) | 464 lines |
| S61 | `.agents/skills/media3-inspector-metadata-thumbnails` | 1 | — | 47 lines |
| S62 | `.agents/skills/media3-test-utils-robolectric` | 1 | — | 56 lines |
| S63 | `.agents/skills/media3-transformer-editing` | 1 | — | 58 lines |
| S64 | `.agents/skills/media3-video-effects-lottie-muxer` | 1 | — | 52 lines |
| S65 | `.agents/skills/mobile-design` | 34 | .doctier/ (1); .github/ (1); .rubstack/ (1); evals/ (2); references/ (19); research/ (1); .doctier.yml; .gitattributes; .gitignore; AGENTS.md; CHANGELOG.md; CLAUDE.md; LICENSE; README.md | 135 lines |
| S66 | `.agents/skills/mobile-security-coder` | 1 | — | 191 lines |
| S67 | `.agents/skills/observability-and-instrumentation` | 1 | — | 198 lines |
| S68 | `.agents/skills/play-store-review` | 13 | .claude-plugin/ (2); rules/ (7); KULLANIM_KILAVUZU.md; LICENSE; README.md | 153 lines |
| S69 | `.agents/skills/privacy-and-declarations` | 3 | scripts/ (1); templates/ (1) | 118 lines |
| S70 | `.agents/skills/r8-analyzer` | 9 | references/ (5); scripts/ (3) | 69 lines |
| S71 | `.agents/skills/release-pipeline` | 5 | references/ (1); scripts/ (1); templates/ (2) | 102 lines |
| S72 | `.agents/skills/requesting-code-review` | 2 | code-reviewer.md | 96 lines |
| S73 | `.agents/skills/source-driven-development` | 1 | — | 175 lines |
| S74 | `.agents/skills/systematic-debugging` | 6 | condition-based-waiting-example.ts; condition-based-waiting.md; defense-in-depth.md; find-polluter.sh; root-cause-tracing.md | 284 lines |
| S75 | `.agents/skills/ui-visual-composition` | 5 | references/ (4) | 272 lines |
| S76 | `.agents/skills/ux-usability-foundations` | 5 | references/ (4) | 294 lines |
| S77 | `.agents/skills/ux-writing-content-design` | 5 | references/ (4) | 410 lines |
| S78 | `.agents/skills/workers-best-practices` | 5 | references/ (4) | 69 lines |
| S79 | `.agents/skills/workers-development` | 2 | references/ (1) | 26 lines |
| S80 | `.agents/skills/workers-profiling` | 2 | references/ (1) | 49 lines |
| S81 | `.agents/skills/wrangler` | 2 | references/ (1) | 76 lines |
| S82 | `.agents/skills/wrangler-coder` | 7 | references/ (6) | 256 lines |
| S83 | `.agents/skills/writing-plans` | 1 | — | 205 lines |

### 2.1 Subdirectory vocabulary (across all 83 directory skills)

- `references/` — in 41 skill(s)
- `scripts/` — in 13 skill(s)
- `agents/` — in 11 skill(s)
- `templates/` — in 5 skill(s)
- `.claude-plugin/` — in 3 skill(s)
- `analysis/` — in 1 skill(s)
- `recording/` — in 1 skill(s)
- `assets/` — in 1 skill(s)
- `data/` — in 1 skill(s)
- `reference/` — in 1 skill(s)
- `.doctier/` — in 1 skill(s)
- `.github/` — in 1 skill(s)
- `.rubstack/` — in 1 skill(s)
- `evals/` — in 1 skill(s)
- `research/` — in 1 skill(s)
- `rules/` — in 1 skill(s)

### 2.2 Skills with no supporting subdirectory (SKILL.md only, 29)

`android-accessibility`, `android-background-work`, `android-benchmark-comparison`, `android-cli`, `android-data-persistence`, `android-debugging`, `android-e2e-verification`, `android-intent-security`, `android-kotlin-coroutines`, `android-testing`, `antislop-code`, `antislop-copywriting`, `antislop-layoutmobile`, `api-and-interface-design`, `cloudflare-security-hardening`, `compose-multiplatform-patterns`, `design-intelligence`, `gradle-build-performance`, `investigation-mode`, `kotlin-backend-jpa-entity-mapping`, `kotlin-tooling-immutable-collections-0-5-x-migration`, `media3-inspector-metadata-thumbnails`, `media3-test-utils-robolectric`, `media3-transformer-editing`, `media3-video-effects-lottie-muxer`, `mobile-security-coder`, `observability-and-instrumentation`, `source-driven-development`, `writing-plans`.

### 2.3 Largest directories

- `.agents/skills/cloudflare-deploy` — 312 files (agents/ 1, assets/ 2, references/ 307)
- `.agents/skills/cloudflare` — 130 files (references/ 129)
- `.agents/skills/impeccable` — 69 files (agents/ 6, reference/ 50, scripts/ 12)
- `.agents/skills/mobile-design` — 34 files (.doctier/ 1, .github/ 1, .rubstack/ 1, evals/ 2, references/ 19, research/ 1)
- `.agents/skills/design-system` — 28 files (data/ 8, references/ 7, scripts/ 11, templates/ 1)
- `.agents/skills/android-profiler` — 26 files (analysis/ 11, recording/ 10, references/ 4)
- `.agents/skills/play-store-review` — 13 files (.claude-plugin/ 2, rules/ 7)

## 3. Topic-cluster map (preliminary — name/description families only)

Clusters are for navigation, not findings. Whether cluster members actually duplicate each other is a Stage 1 question.

- **antislop (6)**: `antislop`, `antislop-code`, `antislop-copywriting`, `antislop-human`, `antislop-layoutmobile`, `antislop-ui`
- **cloudflare / workers (12)**: `cloudflare`, `cloudflare-deploy`, `cloudflare-security-hardening`, `cloudflare-worker-dev`, `cloudflare-workers-ai`, `durable-objects`, `gateway-workers`, `workers-best-practices`, `workers-development`, `workers-profiling`, `wrangler`, `wrangler-coder`
- **compose (6)**: `compose-animations`, `compose-component-design`, `compose-multiplatform-patterns`, `compose-state-and-effects`, `compose-ui-testing-patterns`, `jetpack-compose-performance`
- **android-security (5)**: `android-intent-security`, `android-permissions-security`, `android-security-best-practices`, `android-security-hardened`, `mobile-security-coder`
- **media3 (4)**: `media3-inspector-metadata-thumbnails`, `media3-test-utils-robolectric`, `media3-transformer-editing`, `media3-video-effects-lottie-muxer`
- **design-core (3)**: `design-intelligence`, `design-system`, `design-workflow`
- **api (3)**: `api-and-interface-design`, `api-endpoint-creator`, `api-security-hardening`
- **ux (2)**: `ux-usability-foundations`, `ux-writing-content-design`
- **accessibility (2)**: `accessibility-inclusive-design`, `android-accessibility`
- **android-permissions (2)**: `android-permissions-activity-results`, `android-permissions-security`

Unclustered (39): `agp-9-upgrade`, `android-background-work`, `android-benchmark-comparison`, `android-cli`, `android-coil-compose`, `android-data-persistence`, `android-debugging`, `android-e2e-verification`, `android-kotlin-coroutines`, `android-media-files-sharing`, `android-navigation-deeplinks`, `android-performance-observability`, `android-profiler`, `android-testing`, `android-ui-states-validation`, `anr-audit-and-fix`, `dependency-conflict-resolver`, `ffmpeg`, `google-mobile-ads-validate`, `gradle-build-performance`, `gradle-kotlin-dsl-doctor`, `identity-and-signing`, `impeccable`, `investigation-mode`, `kotlin-android-ci`, `kotlin-backend-jpa-entity-mapping`, `kotlin-tooling-immutable-collections-0-5-x-migration`, `litert-runtime`, `mobile-design`, `observability-and-instrumentation`, `play-store-review`, `privacy-and-declarations`, `r8-analyzer`, `release-pipeline`, `requesting-code-review`, `source-driven-development`, `systematic-debugging`, `ui-visual-composition`, `writing-plans`.

## 4. Cross-skill reference map

### 4.1 References to sibling skills that exist (verified)

None found as Markdown links to an existing sibling `SKILL.md`. The only `.agents/skills/<name>` path mentions are self-mentions in `dependency-conflict-resolver` and `impeccable`. (Plain-text 'pairs-with' metadata exists in one skill — see inventory §4 — but it is not a file reference.)

### 4.2 References to sibling skills that do NOT exist (broken — verified)

| From | Missing target | Note |
|---|---|---|
| `android-security-hardened` | `android-ci-cd-expert` | link `../android-ci-cd-expert/SKILL.md` |
| `cloudflare` | `nextjs-on-cloudflare` | link `../nextjs-on-cloudflare/SKILL.md`; also plain-text `cloudflare-one`, `cloudflare-one-migrations` |
| `compose-animations` | `compose-performance` | link `../compose-performance/SKILL.md` (×2); nearest existing skill is `jetpack-compose-performance` |
| `compose-state-and-effects` | `compose-performance`, `compose-focus-navigation` | links `../compose-performance/SKILL.md`, `../compose-focus-navigation/SKILL.md` |
| `compose-ui-testing-patterns` | `compose-focus-navigation` | link `../compose-focus-navigation/SKILL.md` |
| `gateway-workers` | `cloudflare-one` | link `../cloudflare-one/SKILL.md` |

### 4.3 References to missing files inside the same skill

| From | Missing target(s) |
|---|---|
| `agp-9-upgrade` | `references/android/build/releases/agp-9-0-0-release-notes.md` (×3), `references/android/build/migrate-to-built-in-kotlin.md` |
| `android-cli` | `path/to/screenshot` (placeholder) |
| root `harimu-android-dev` | `03-PROMPT-BERTAHAP.md` (referenced at `SKILL.md:18`) |

### 4.4 External references (not checked in Stage 0)

Entrypoints link heavily to external documentation (e.g. `developers.cloudflare.com`, Android developer docs). No external URL was fetched or verified in Stage 0; external-link validation is Stage 1/8 work.

## 5. Index coverage — `skills-lock.json`

`skills-lock.json` (version 2) covers 20 of the 83 directory skills. Its `skillPath` values describe the **upstream** repo layout, not this repo's `.agents/skills/<name>/SKILL.md` paths. Nothing in the repo reads this file.

| Skill (in lock) | Upstream source | Upstream commit | Upstream `skillPath` |
|---|---|---|---|
| `antislop` | `miqdadbadjuber/anti-slop` | `f07c57244fdb` | `skills/antislop/SKILL.md` |
| `antislop-code` | `miqdadbadjuber/anti-slop` | `f07c57244fdb` | `skills/antislop-code/SKILL.md` |
| `antislop-copywriting` | `miqdadbadjuber/anti-slop` | `f07c57244fdb` | `skills/antislop-copywriting/SKILL.md` |
| `antislop-human` | `miqdadbadjuber/anti-slop` | `f07c57244fdb` | `skills/antislop-human/SKILL.md` |
| `antislop-layoutmobile` | `miqdadbadjuber/anti-slop` | `f07c57244fdb` | `skills/antislop-layoutmobile/SKILL.md` |
| `antislop-ui` | `miqdadbadjuber/anti-slop` | `f07c57244fdb` | `skills/antislop-ui/SKILL.md` |
| `api-endpoint-creator` | `c0x12c/ai-toolkit` | `96b2c9d099f8` | `.claude/skills/api-endpoint-creator/SKILL.md` |
| `cloudflare` | `cloudflare/skills` | `ff191de7d903` | `skills/cloudflare/SKILL.md` |
| `cloudflare-deploy` | `JetBrains/skills` | `3f53782dec7b` | `cloudflare-deploy/SKILL.md` |
| `compose-multiplatform-patterns` | `affaan-m/ecc` | `4adeee6732a1` | `skills/compose-multiplatform-patterns/SKILL.md` |
| `dependency-conflict-resolver` | `JetBrains/skills` | `3f53782dec7b` | `dependency-conflict-resolver/SKILL.md` |
| `design-intelligence` | `c0x12c/ai-toolkit` | `96b2c9d099f8` | `.claude/skills/design-intelligence/SKILL.md` |
| `design-system` | `nextlevelbuilder/ui-ux-pro-max-skill` | `11ca2b3bdd55` | `.claude/skills/design-system/SKILL.md` |
| `design-workflow` | `c0x12c/ai-toolkit` | `96b2c9d099f8` | `.claude/skills/design-workflow/SKILL.md` |
| `gateway-workers` | `cloudflare/skills` | `ff191de7d903` | `skills/gateway-workers/SKILL.md` |
| `google-mobile-ads-validate` | `google/skills` | `27c1beae9cd7` | `skills/ads/google-mobile-ads-validate/SKILL.md` |
| `investigation-mode` | `xebia/gino-gelato-webinar` | `a96bb6b42c4e` | `.github/skills/investigation-mode/SKILL.md` |
| `kotlin-backend-jpa-entity-mapping` | `JetBrains/skills` | `3f53782dec7b` | `kotlin-backend-jpa-entity-mapping/SKILL.md` |
| `kotlin-tooling-immutable-collections-0-5-x-migration` | `shirulot/codex-skill` | `b69de221062b` | `kotlin-tooling-immutable-collections-0-5-x-migration/SKILL.md` |
| `workers-development` | `cloudflare/skills` | `ff191de7d903` | `skills/workers-development/SKILL.md` |

**Not in the lock (63):** `accessibility-inclusive-design`, `agp-9-upgrade`, `android-accessibility`, `android-background-work`, `android-benchmark-comparison`, `android-cli`, `android-coil-compose`, `android-data-persistence`, `android-debugging`, `android-e2e-verification`, `android-intent-security`, `android-kotlin-coroutines`, `android-media-files-sharing`, `android-navigation-deeplinks`, `android-performance-observability`, `android-permissions-activity-results`, `android-permissions-security`, `android-profiler`, `android-security-best-practices`, `android-security-hardened`, `android-testing`, `android-ui-states-validation`, `anr-audit-and-fix`, `api-and-interface-design`, `api-security-hardening`, `cloudflare-security-hardening`, `cloudflare-worker-dev`, `cloudflare-workers-ai`, `compose-animations`, `compose-component-design`, `compose-state-and-effects`, `compose-ui-testing-patterns`, `durable-objects`, `ffmpeg`, `gradle-build-performance`, `gradle-kotlin-dsl-doctor`, `identity-and-signing`, `impeccable`, `jetpack-compose-performance`, `kotlin-android-ci`, `litert-runtime`, `media3-inspector-metadata-thumbnails`, `media3-test-utils-robolectric`, `media3-transformer-editing`, `media3-video-effects-lottie-muxer`, `mobile-design`, `mobile-security-coder`, `observability-and-instrumentation`, `play-store-review`, `privacy-and-declarations`, `r8-analyzer`, `release-pipeline`, `requesting-code-review`, `source-driven-development`, `systematic-debugging`, `ui-visual-composition`, `ux-usability-foundations`, `ux-writing-content-design`, `workers-best-practices`, `workers-profiling`, `wrangler`, `wrangler-coder`, `writing-plans`.

## 6. Supporting-asset map

| Asset kind | Where | Count |
|---|---|---:|
| Markdown (all) | `.agents/` | 746 |
| Python scripts | inside skills | 13 |
| YAML agent defs | `*/agents/openai.yaml` | 10 |
| TOML agent defs | `impeccable/agents/*.toml` | 6 |
| Shell scripts | `*/scripts/*.sh` | 9 (0 executable) |
| JSON | inside skills | 9 |
| Other YAML | `release-pipeline/templates/codemagic.yaml`, `mobile-design/.doctier.yml` | 2 |
| CSV / `.pftxt` / TS / JS-family | inside skills | 8 / 7 / 6 / 10 (5 `.js` + 3 `.cjs` + 2 `.mjs`) |
| Licence files | 5 skills | 5 (`antislop-human`, `antislop-ui`, `cloudflare-deploy`, `mobile-design`, `play-store-review`) |
| Vendored agent configs | `mobile-design/` | `AGENTS.md`, `CLAUDE.md`, `README.md`, `CHANGELOG.md`, `LICENSE`, `.github/`, `.rubstack`, `.gitignore` |

## 7. How to re-verify this map

```sh
cd ~/workspace/harimu   # repo root
find . -path ./.git -prune -o -type f -iname 'SKILL.md' -print | sort   # expect 84 lines
ls .agents/skills | wc -l                                                 # expect 83
find .agents -type f | wc -l                                              # expect 847
git status --porcelain=v1 --untracked-files=all | grep -c '^?? Docs/AgentSkills'  # expect 2 (the Stage 0 outputs)
```

Ambiguous items are listed in `00_REPOSITORY_SKILL_INVENTORY.md` §8; nothing else in this map is asserted beyond the filesystem evidence above.
