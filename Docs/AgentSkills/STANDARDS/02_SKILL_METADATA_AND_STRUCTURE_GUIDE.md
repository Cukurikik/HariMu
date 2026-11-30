# 02 — Skill Metadata and Structure Guide (Stage 2)

**Stage:** 2 — Skill Architecture, Taxonomy & Documentation Standards.
**Date:** 2026-11-30 (WIB). **Repository:** `Cukurikik/HariMu`, branch `main`.
**Sources:** Stage 0 inventory (`00_REPOSITORY_SKILL_INVENTORY.md`,
`00_SKILL_DIRECTORY_MAP.md`) and Stage 1 audit (`01_INDIVIDUAL_SKILL_AUDIT.md`,
`01_FINDINGS_REGISTER.md`).
**Status:** guide for incremental application. No skill file is changed by this
document; Stage 3 schedules the work.
**Companions:** `02_SKILL_DOCUMENTATION_STANDARD.md` (content standard, quality
checklist, migration) and `02_SKILL_TAXONOMY_AND_RELATIONSHIPS.md` (categories,
linking, dependency policy).

## How to read the labels in this document

- **[VERIFIED]** — established from repository evidence in Stage 0/1.
- **[PROPOSAL]** — introduced here. Nothing in the repo today enforces it.
- The single most important fact in this guide: **no loader, agent
  configuration, installer, validator, or CI check for skills exists in this
  repo** [VERIFIED]. Therefore *every* statement about what a field "does"
  is a proposal until the actual loading environment is confirmed. This guide
  separates what the repo proves from what it proposes, and never presents a
  proposal as a fact.

## 1. What the repo proves about structure and metadata

### 1.1 Physical layout [VERIFIED]

- 84 skills: 83 directory skills under `.agents/skills/<kebab-case-name>/`,
  each containing exactly one `SKILL.md` at its top level, plus 1 root skill
  (`./SKILL.md`, `harimu-android-dev`, not a directory skill — its supporting
  files are the sibling documents `01-ARSITEKTUR.md` and `02-KATALOG-FITUR.md`).
- No nested `SKILL.md` below `.agents/skills/<name>/` (0 found). No symlinks
  anywhere in the repo (0 found). No `.claude/skills/`, `.github/skills/`,
  or `skills/` directory exists. No index, README, or catalogue file exists
  at `.agents/` or `.agents/skills/`.
- No root `AGENTS.md` / `CLAUDE.md` / `GEMINI.md`. No GitHub workflow
  references skills (workflows are `android-ci.yml` and
  `android-unit-tests.yml` only). No repo-wide test or check validates
  frontmatter, links, or naming.
- 847 files under `.agents/` (746 `.md`, 13 `.py`, 12 `.yaml`, 9 `.sh`,
  9 `.json`, rest assorted). 29 skills are single-file (`SKILL.md` only);
  49 have subdirectories.
- Subdirectory vocabulary actually in use: `references/` (41 skills),
  `scripts/` (13), `agents/` (11), `templates/` (5), `.claude-plugin/` (3),
  plus one-offs (`analysis/` + `recording/`, `assets/`, `data/`,
  `reference/` singular, `.doctier/`, `.github/`, `.rubstack/`, `evals/`,
  `research/`, `rules/`).
- 9 `.sh` files exist; **0 are executable**.

### 1.2 Frontmatter census [VERIFIED]

Parsed with PyYAML over all 84 entrypoints (0 parse errors). Top-level keys:

| Field | Skills | Notes |
|---|---|---:|
| `name` | 84/84 | Always present; for the 83 directory skills always equals the directory name (0 exceptions). |
| `description` | 84/84 | Always present. Quality varies wildly — see §3. |
| `metadata` | 36/84 | 13 distinct subkey sets; 48 skills have no `metadata` block at all. |
| `license` | 24/84 | 11 findings name a `license:` line pointing at a `LICENSE.txt` that is absent from the skill directory. |
| `allowed-tools` | 9/84 | Hyphenated spelling. |
| `allowed_tools` | 3/84 | Underscored spelling — same intent, second spelling. |
| `argument-hint` | 1/84 | `design-system` only. |
| `category`, `date_added`, `risk`, `source` | 2/84 | Top-level (not inside `metadata`): `android-security-hardened` and `mobile-security-coder` only. |

`metadata` subkeys in use (count of skills): `author` 23, `version` 18,
`keywords` 13, `last-updated` 9, `category` 9, `tags` 8, `triggers` 8,
`owners` 7, `test_targets` 7, `last_reviewed` 4, `target_media3_version` 4,
`short-description` 3, `source` 3, `pairs-with` 1, `origin` 1.
Distinct `metadata` subkey sets observed (13): `{author, keywords,
last-updated}` (9), `{category, owners, tags, test_targets, triggers,
version}` (7), `{author, keywords, last_reviewed, target_media3_version,
version}` (4), `{author}` (4), `{author, version}` (3),
`{author, short-description, source}` (2), `{version}` (2), `{triggers}` (1),
`{category, pairs-with, tags}` (1), `{origin}` (1), `{category, version}` (1),
plus the two top-level-field skills.

### 1.3 What is NOT evidenced [VERIFIED — by absence]

- Which agent system loads `.agents/skills/`, and which frontmatter fields it
  honours, **cannot be determined from this repo alone**. The layout matches
  the widely used Agent Skills convention (`SKILL.md` + `name`/`description`
  frontmatter), but that is an external convention, not a repo-proven fact.
- Whether any loader enforces `allowed-tools` / `allowed_tools` is unverified.
  The two spellings and three value shapes (YAML list, comma-separated
  string, space-separated string) coexist; no loader is present to prefer one.
- Whether supporting files are loaded by directory convention, by link, or by
  search is unverified — 467 supporting `.md` files across 18 skills are not
  named or linked from their entrypoint (Stage 0 preliminary check), and the
  audit could not settle how (or whether) they are consumed.
- `skills-lock.json` is not read by anything in the repo (see §5).

**Consequence:** every rule in §§2–4 marked [PROPOSAL] must be adopted as a
deliberate repo decision (ideally confirmed against the real loading
environment), and every rule marked [VERIFIED] is a description of what
already holds — not a behaviour to assume of a loader.

## 2. Entry-point conventions

### 2.1 Required [VERIFIED as current practice; MUST for any skill touched]

- **Location:** `.agents/skills/<name>/SKILL.md`. The root skill is the sole
  exception (`./SKILL.md`); no new root-level skill is created.
- **Frontmatter first:** the file MUST start with a YAML frontmatter block
  (`---` … `---`). All 84 entrypoints do today; a missing or unparseable block
  is a defect.
- **`name` MUST equal the directory name**, exactly (kebab-case). [VERIFIED:
  holds for 83/83 directory skills today.] A rename of either without the
  other breaks the convention.
- **`description` MUST be present.** It is the trigger text — the words an
  agent (or a human) matches against a task.

### 2.2 Directory and file naming [PROPOSAL, consistent with verified practice]

- Skill directories: kebab-case, lowercase, hyphens, no version numbers in
  the name unless the version *is* the identity (the one existing case,
  `kotlin-tooling-immutable-collections-0-5-x-migration`, is grandfathered —
  its name describes a one-shot migration to a specific version line, which is
  the skill's whole purpose).
- Supporting files: kebab-case `.md`; scripts kebab-case with extension
  (`.sh`, `.py`); no spaces, no uppercase.
- No nested skill directories: one `SKILL.md` per skill directory, at the top
  level. A subdirectory MUST NOT contain its own `SKILL.md` (0 exist today;
  keep it 0).
- Do not rename existing directories to satisfy this guide. A rename breaks
  every relative link pointing at the skill (`../<name>/SKILL.md`) and any
  external reference; renames happen only as part of a Stage 3 merge/retire
  decision, with link updates in the same change.

### 2.3 Entrypoint heading [PROPOSAL]

- The body SHOULD start with a level-1 heading (`# <Skill name>`).
  [VERIFIED: 15 entrypoints lack one today — `agp-9-upgrade`,
  `android-intent-security`, `android-permissions-security`,
  `android-profiler`, `anr-audit-and-fix`, `impeccable`,
  `jetpack-compose-performance`, `litert-runtime`,
  `media3-inspector-metadata-thumbnails`, `media3-test-utils-robolectric`,
  `media3-transformer-editing`, `media3-video-effects-lottie-muxer`,
  `mobile-security-coder`, `r8-analyzer`, `workers-best-practices`.]
  This is a Low-severity consistency fix, applied on next touch, not a
  standalone pass.
- Section headings SHOULD use `##` for the ten standard sections
  (documentation standard §1) and `###` below them. Existing heading styles
  are grandfathered until the skill is edited.

### 2.4 Canonical directory layout [PROPOSAL — new skills; grandfathered for existing]

```
.agents/skills/<name>/
├── SKILL.md            # entrypoint (required, exactly one)
├── references/         # deep detail, read on demand (optional)
├── templates/          # copy-and-fill starting points (optional)
├── examples/           # worked examples (optional; no skill uses this dir yet)
└── scripts/            # runnable scripts only (optional; must be executable)
```

- Existing one-off directories (`agents/`, `data/`, `rules/`, `assets/`,
  `analysis/`, `recording/`, `.claude-plugin/`, `reference/` singular, and
  everything vendored inside `mobile-design/`) are **grandfathered**: do not
  rename or move them for conformity. New skills use the canonical four.
- Loose top-level files other than `SKILL.md` (e.g.
  `api-endpoint-creator/examples.md`, `systematic-debugging`'s technique docs,
  `design-workflow/checklists.md`) are acceptable where they already exist;
  new skills SHOULD prefer the canonical subdirectories instead.
- Rules for what belongs in each directory are in the documentation standard
  §4. The structural rule here is only: **every supporting file is either
  linked from `SKILL.md` (or a router file it links to) or covered by a
  stated discovery rule in the entrypoint.** Unlinked, undiscoverable files
  are dead weight until indexed or removed (Stage 3 decides per skill).

## 3. Metadata rules

### 3.1 Required fields

| Field | Rule | Evidence |
|---|---|---|
| `name` | MUST be present; MUST equal the directory name. | [VERIFIED] 84/84 present; 83/83 equal. |
| `description` | MUST be present; MUST describe when to use the skill. | [VERIFIED] 84/84 present. |

### 3.2 `description` — writing rules [PROPOSAL]

The description is the skill's trigger. Stage 1 shows the failure modes;
these rules prevent them:

- **1–3 sentences.** Long enough to carry triggers and exclusions, short
  enough to scan in an index. [VERIFIED anti-pattern:
  `cloudflare-workers-ai`'s description ends in a ~40-term keyword dump
  ("Keywords: workers ai, cloudflare ai, ai bindings, …"); `android-profiler`'s
  description is a paragraph-long "Use when:" list. Both are hard to match
  and hard to read. Keywords belong in `metadata.keywords`/`tags`, not in
  the description.]
- **Trigger-first:** start with the task or situation ("Use when …"), then
  the scope. The root skill models this ("Skill untuk agent yang membangun
  aplikasi Android … Gunakan setiap kali tugas menyentuh …").
- **Include at least one exclusion** where a neighbouring skill is easily
  confused ("Do not use for …", "NOT for …"). [VERIFIED models:
  `agp-9-upgrade` ("Do not use this skill for migrating Kotlin Multiplatform
  (KMP) projects"), `cloudflare-worker-dev` ("NOT for Cloudflare Pages
  configuration …"), `anr-audit-and-fix` ("Don't use for non-ANR crashes …").]
- **No skill names that do not exist.** A description that says "use X" where
  X is not installed sends the agent to a dead end before the body is read.
- **No version claims in the description** unless the version is the skill's
  identity (the `media3-*` "Compact skill for …" descriptions are fine; a
  description pinning a version that later changes is a staleness trap — pins
  belong in `metadata` and the body, where they can be checked).

### 3.3 `allowed-tools` — settling the spelling [PROPOSAL]

- **Use `allowed-tools` (hyphenated).** [VERIFIED: 9 skills use it vs 3 using
  `allowed_tools`; hyphenation also matches the kebab-case convention used
  for every directory and file name in the collection. The 3 underscored
  skills are `api-endpoint-creator`, `design-intelligence`,
  `design-workflow`.]
- **Value shape: YAML list.** [VERIFIED: the three shapes in use are YAML
  list (e.g. `android-kotlin-coroutines`: `[Read, Write, Edit, Bash, Grep,
  Glob]`), comma-separated string (e.g. `antislop-code`: `Read, Write, Edit,
  Glob, Grep`), and space-separated string (`wrangler-coder`:
  `Read Write Edit Grep Glob Bash`). A list is unambiguous to parse; the
  string shapes depend on a loader splitting on the right character.]
- **Enforcement is unverified.** [VERIFIED: no loader in the repo.] Do not
  write a skill that *depends* on `allowed-tools` being enforced (e.g. "this
  skill cannot write files because `allowed-tools` excludes Write"). State
  tool restrictions in the body as MUST/MUST NOT rules instead; treat
  `allowed-tools` as a hint to the loading environment, not a security
  boundary.
- **Migration:** change the spelling/shape only on next touch of each skill.
  There is no standalone "fix all `allowed_tools`" pass — it would churn 3
  files for an unverified benefit.

### 3.4 `metadata` block — canonical subkeys [PROPOSAL]

The 13 subkey sets in use today are the problem this section solves: a
maintainer cannot query or compare metadata that has no stable shape. The
canonical set below is assembled from the subkeys already in use — it invents
no new key except where noted. **Adoption is on next touch, per skill; no
skill is required to gain a `metadata` block before it is edited for another
reason.**

| Subkey | Type | Rule |
|---|---|---|
| `version` | string, e.g. `"0.1.0"`, `"1.0"` | SHOULD be present on next touch; MUST be bumped on behaviour-changing edits. [VERIFIED: 18 skills carry it today, in two shapes — both accepted, do not reformat.] |
| `author` | string | SHOULD be present where known (upstream author or team). [VERIFIED: 23 skills.] Do not invent an author; omit if unknown. |
| `last-reviewed` | ISO date `YYYY-MM-DD` | SHOULD be set when audited or substantively edited. [VERIFIED: `media3-*` use `last_reviewed` (underscored) with value `2026-05-24`; the canonical spelling is hyphenated `last-reviewed` to match `allowed-tools` and the Google-family `last-updated`. Existing `last_reviewed` values are grandfathered until next touch — the date matters more than the spelling.] |
| `category` | string, one of the 12 taxonomy categories (taxonomy companion §1) | MAY be present. [VERIFIED: 9 skills carry a `category` today, but with inconsistent values (e.g. `"ui"` in the Google-family skills).] If present, the value MUST be a taxonomy category ID or name — free-text categories defeat the purpose. |
| `tags` | list of strings | MAY be present. [VERIFIED: 8 skills.] Lowercase, kebab-case, drawn from the skill's actual topics. |
| `keywords` | list of strings | MAY be present; alternative to `tags`. [VERIFIED: 13 skills.] Do not carry both `tags` and `keywords` with the same content — pick one per skill. |
| `triggers` | `{include: […], exclude: […]}` | SHOULD be present for skills whose invocation is easily confused. [VERIFIED model: the 7 Google-family skills, e.g. `android-coil-compose` — include list of task phrases, exclude list of neighbouring tasks. `triggers` MUST mirror the body's "When to use / NOT to use" section.] |
| `owners` | list of strings | MAY be present. [VERIFIED: 7 Google-family skills use `["@android-agent-skills/maintainers"]` — a group that does not exist in this repo's context. An owner that cannot be contacted is decoration; use a real team/person or omit.] |
| `source` | string (upstream repo `owner/repo`) | SHOULD be present for vendored skills where the upstream is known. [VERIFIED: 3 skills carry it in `metadata`; the full provenance picture lives in `skills-lock.json` (§5).] Never guess a source. |
| `test_targets` | list of strings | MAY be present **only if every target exists**. [VERIFIED: 7 Google-family skills carry it, pointing at `examples/orbittasks-*` and `benchmarks/triggers.jsonl`, none of which exists — the field as it stands is false. On next touch, either re-point at real HariMu test targets or delete the field.] |
| `target_media3_version` | string | MAY be present only on Media3 skills, and MUST equal the repo pin (`1.6.1`) unless the skill is deliberately forward-looking and says so. [VERIFIED: 4 `media3-*` skills carry `"1.10.1"` — wrong for this repo.] Do not invent per-domain `target_*_version` keys for other stacks without a reason. |

**Subkeys NOT in the canonical set** (exist today, grandfathered, do not add
to new skills): `short-description` (duplicates `description`; 3 skills),
`pairs-with` (1 skill — use the taxonomy companion's relationship kinds in
the body instead), `origin` (1 skill — use `source`), top-level `category` /
`date_added` / `risk` / `source` outside `metadata` (2 skills — move inside
`metadata` on next touch, or leave; do not create new top-level fields).

**Rules:**

- No new top-level frontmatter field is introduced without recording the
  reason in the skill's Stage 3/4 change note. The frontmatter vocabulary
  grows by decision, not by accretion.
- `metadata` MUST be valid YAML; a malformed block fails the whole skill
  (the entrypoint cannot be parsed). Validate with a YAML parse on every
  edit (see §6).
- Values MUST NOT contain secrets, credentials, tokens, or internal URLs.
  (None found in Stage 0/1; the rule is preventive.)

### 3.5 `license` field [PROPOSAL]

- Carry a `license:` frontmatter field **only if the licence file it points
  at exists in the skill directory**. [VERIFIED: 24 skills carry the field;
  11 findings name a `license:` line pointing at an absent `LICENSE.txt`.]
- On next touch: restore the missing file from upstream, or drop the line.
  Do not point at a licence in another skill's directory or at a URL as if
  it were a local file.

### 3.6 `argument-hint` [VERIFIED, grandfathered]

- Present on `design-system` only. It is a single-skill convention; do not
  adopt it elsewhere unless a skill genuinely takes an argument, and do not
  remove it from `design-system` without understanding why it is there.

## 4. Structure guide — entrypoint and supporting files

### 4.1 Entrypoint structure

- Frontmatter (§§2–3), then body per the documentation standard §1
  (ten sections, adopted per skill shape — documentation standard §2).
- **Size bands** (documentation standard §3): < 60 lines only for router /
  compact shapes with linked substance; 60–300 normal; 300–500 acceptable
  for dense workflow/reference skills; > 500 needs justification on next
  touch. [VERIFIED distribution: median 138 lines / 938 words; min 26
  (`workers-development`); max 702 (`antislop`); 12 skills < 60 lines;
  12 skills > 400 lines.]
- **Link rules:** relative links from the skill directory (`references/…`,
  `../<skill>/SKILL.md`). Absolute paths (`/absolute/path/to/skills/…`)
  MUST NOT appear — [VERIFIED anti-pattern:
  `android-profiler/references/env_setup.md` anchors `$SKILL_ROOT` at
  "/absolute/path/to/skills/profilers/android-profiler", a layout that does
  not exist here (APR-2)]. A skill MUST anchor paths at its own directory
  (resolve from the `SKILL.md` location), never at an environment variable
  the agent must remember to export.

### 4.2 Supporting-file structure

Canonical directories and their rules are in the documentation standard §4.
The structural additions here:

- `references/` files SHOULD be one topic each, named for the topic
  (`patterns.md`, `scenarios.md`, `env_setup.md` as they exist today).
  A `references/` file MUST NOT be the skill's only copy of a step the
  entrypoint promises without a link to it.
- `templates/` files MUST be valid starting points (placeholders marked, no
  repo-false defaults).
- `scripts/` MUST be executable, with a shebang and usage header, and MUST be
  invoked from the workflow step that uses them. [VERIFIED: 0 of 9 `.sh`
  files are executable today — the single most mechanical fix in the
  collection.]
- Vendored doc dumps (`cloudflare/references/` 129 files,
  `cloudflare-deploy/references/` 307 files) MUST gain an index or a stated
  retrieval rule in the entrypoint before any other structural work on those
  skills (documentation standard §4.2). The index is a Stage 6 task, not a
  Stage 4 task — correctness of the entrypoint comes first.

## 5. `skills-lock.json` — current state and completion proposal

### 5.1 Current state [VERIFIED — read from the file itself, 2026-11-30]

- Format version 2 (`"version": 2`, top level). One object, `"skills"`,
  keyed by skill name (20 keys).
- Each entry has exactly five fields: `source` (upstream repo,
  e.g. `"miqdadbadjuber/anti-slop"`), `commit` (full 40-hex upstream commit),
  `sourceType` (always `"github"` in the current file),
  `skillPath` (path in the *upstream* repo, e.g.
  `"skills/antislop/SKILL.md"`, `".claude/skills/design-system/SKILL.md"`,
  `"cloudflare-deploy/SKILL.md"`), `computedHash` (64-hex string).
- The 20 locked skills: `antislop`, `antislop-code`, `antislop-copywriting`,
  `antislop-human`, `antislop-layoutmobile`, `antislop-ui`,
  `api-endpoint-creator`, `cloudflare`, `cloudflare-deploy`,
  `compose-multiplatform-patterns`, `dependency-conflict-resolver`,
  `design-intelligence`, `design-system`, `design-workflow`,
  `gateway-workers`, `google-mobile-ads-validate`, `investigation-mode`,
  `kotlin-backend-jpa-entity-mapping`,
  `kotlin-tooling-immutable-collections-0-5-x-migration`,
  `workers-development`.
- **63 of the 83 directory skills are not in the lock.** The root skill
  (`harimu-android-dev`) is also not in the lock.
- **Every `skillPath` describes the upstream layout, not this repo's.**
  None of the upstream paths (`.claude/skills/…`, `.github/skills/…`,
  `skills/…`) exists in this repo. The lock is therefore **provenance
  metadata from the installer, not a map of this repo's paths**.
- **Nothing in the repo reads this file.** Grep for `skills-lock` outside the
  file itself returns nothing; no installer script or config for it is
  present. No loader, no validator, no CI job consumes it.
- The hash algorithm behind `computedHash` is **unverified** (no script or
  doc in the repo states what is hashed). Do not recompute hashes blindly.

### 5.2 What the lock is and is not [VERIFIED conclusion]

- **It is:** a provenance record for 20 vendored skills — where each came
  from, at which upstream commit, and a hash taken at install time.
- **It is not:** a catalogue of the collection (it covers 20/84), an index
  agents read, a loader manifest, or a map of repo paths. Any convention
  that treats it as one of those is a proposal, not a fact.
- **It must not be cited as the source of truth for what skills exist.**
  The inventory (`00_REPOSITORY_SKILL_INVENTORY.md`, regenerated by
  filesystem discovery) is the source of truth until Stage 9 builds the
  catalogue.

### 5.3 Completion proposal [PROPOSAL — Stage 3 schedules, a later remediation batch implements; do NOT edit `skills-lock.json` in this stage]

**Goal:** complete coverage to all 84 inventoried skills using repo-real
paths, preserving the existing 20 entries' `source` / `commit` / `hash`
fields, and documenting the ambiguity that no loader is known to read the
file.

**Proposed changes (for Stage 3 to schedule):**

1. **Add a `repoPath` field to every entry** with the skill's real path in
   this repo: `".agents/skills/<name>/SKILL.md"` for the 83 directory
   skills, `"SKILL.md"` for the root skill. Keep the existing `skillPath`
   field untouched — it records the *upstream* layout, and renaming or
   overwriting it would destroy provenance. The two fields must be
   documented side by side (`skillPath` = upstream, `repoPath` = this repo)
   so no future reader confuses them.
2. **Add the 64 missing entries** (63 directory skills + the root skill) so
   coverage becomes 84/84. The 63 missing directory skills are:
   `accessibility-inclusive-design`, `agp-9-upgrade`,
   `android-accessibility`, `android-background-work`,
   `android-benchmark-comparison`, `android-cli`, `android-coil-compose`,
   `android-data-persistence`, `android-debugging`,
   `android-e2e-verification`, `android-intent-security`,
   `android-kotlin-coroutines`, `android-media-files-sharing`,
   `android-navigation-deeplinks`, `android-performance-observability`,
   `android-permissions-activity-results`, `android-permissions-security`,
   `android-profiler`, `android-security-best-practices`,
   `android-security-hardened`, `android-testing`,
   `android-ui-states-validation`, `anr-audit-and-fix`,
   `api-and-interface-design`, `api-security-hardening`,
   `cloudflare-security-hardening`, `cloudflare-worker-dev`,
   `cloudflare-workers-ai`, `compose-animations`,
   `compose-component-design`, `compose-state-and-effects`,
   `compose-ui-testing-patterns`, `durable-objects`, `ffmpeg`,
   `gradle-build-performance`, `gradle-kotlin-dsl-doctor`,
   `identity-and-signing`, `impeccable`, `jetpack-compose-performance`,
   `kotlin-android-ci`, `litert-runtime`,
   `media3-inspector-metadata-thumbnails`,
   `media3-test-utils-robolectric`, `media3-transformer-editing`,
   `media3-video-effects-lottie-muxer`, `mobile-design`,
   `mobile-security-coder`, `observability-and-instrumentation`,
   `play-store-review`, `privacy-and-declarations`, `r8-analyzer`,
   `release-pipeline`, `requesting-code-review`,
   `source-driven-development`, `systematic-debugging`,
   `ui-visual-composition`, `ux-usability-foundations`,
   `ux-writing-content-design`, `workers-best-practices`,
   `workers-profiling`, `wrangler`, `wrangler-coder`, `writing-plans`;
   plus the root skill `harimu-android-dev`.
3. **New-entry field rules (proposed):**
   - `sourceType`: `"github"` where the upstream repo is known,
     `"local"` where the skill was authored in this repo or its upstream
     is unknown. Do not guess an upstream.
   - `source`: the upstream `owner/repo` where known, else `null`.
   - `commit`: the upstream commit where known, else `null`.
   - `skillPath`: the upstream path where known, else `null`. (A `null`
     `skillPath` means "no upstream path recorded", not "same as
     `repoPath`".)
   - `computedHash`: `null` until the hash algorithm is determined and the
     hash can be computed honestly. **Never invent a hash.** Determining
     the algorithm (what is hashed, over which files) is a Stage 3 research
     task; if it cannot be determined, the field stays `null` and the gap
     is recorded.
   - `repoPath`: always present, always repo-real (rule 1).
4. **Preserve the existing 20 entries byte-for-byte in field values.**
   Add only the new `repoPath` field to them. Do not "correct" their
   `skillPath`, `commit`, or `computedHash` values, and do not reformat
   the file (key order, indentation) beyond what adding fields requires.
   If a value in the existing 20 is later found wrong, that is a separate
   finding with evidence, not a silent fix.
5. **Do not build a loader around the lock.** Completing coverage does not
   make the lock a loader manifest. Discoverability is the Stage 9
   catalogue/index's job. If a future loader is introduced, its contract
   with this file (which fields it reads, what it does when a hash
   mismatches, what `sourceType: local` means) must be specified then —
   not assumed now.
6. **Validation for the completion batch:** every key in the lock exists as
   a directory under `.agents/skills/` (or is the root skill); every
   directory skill appears exactly once; every `repoPath` resolves with
   `os.path.exists`; no existing field value changed (diff review); the
   file remains valid JSON.

**Open ambiguities (recorded, not resolved):** the `computedHash` algorithm;
whether the lock is still maintained (how the 20 skills were installed, and
whether the lock is updated on re-install, is unverified); whether
`sourceType` admits values other than `"github"` (the proposal introduces
`"local"` — Stage 3 confirms or replaces it). These stay open until Stage 3
researches them; the completion batch must not resolve them by guessing.

## 6. Validation checklist (scriptable checks)

Run these from the repo root after any skill edit. They are checks, not a
test suite — no such suite exists in the repo today [VERIFIED].

```sh
cd ~/workspace/harimu   # repo root (adjust to the local clone)

# 1. Count: 84 entrypoints (83 under .agents/skills + 1 root)
find . -path ./.git -prune -o -type f -iname 'SKILL.md' -print | sort | wc -l
ls .agents/skills | wc -l

# 2. Frontmatter parses; name + description present; name == directory
python3 - <<'EOF'
import os, re, yaml
bad = []
for d in sorted(os.listdir('.agents/skills')):
    p = f'.agents/skills/{d}/SKILL.md'
    t = open(p).read()
    m = re.match(r'---\n(.*?)\n---', t, re.S)
    if not m:
        bad.append((d, 'no frontmatter')); continue
    fm = yaml.safe_load(m.group(1))
    if fm.get('name') != d: bad.append((d, 'name != dir'))
    if not fm.get('description'): bad.append((d, 'no description'))
    if 'allowed_tools' in fm: bad.append((d, 'uses allowed_tools, use allowed-tools'))
    if fm.get('license') and not os.path.exists(f'.agents/skills/{d}/LICENSE.txt'):
        # licence may live under a different filename; check by hand before failing
        bad.append((d, 'license: claimed, LICENSE.txt not found (verify filename)'))
print('\n'.join(f'{a}: {b}' for a, b in bad) or 'frontmatter OK')
EOF

# 3. Local links in every SKILL.md resolve (relative to the skill directory)
python3 - <<'EOF'
import os, re
for d in sorted(os.listdir('.agents/skills')):
    base = f'.agents/skills/{d}'
    t = open(f'{base}/SKILL.md').read()
    for link in re.findall(r'\]\(([^)]+)\)', t):
        target = link.split('#')[0]
        if not target or target.startswith(('http://', 'https://', 'mailto:')):
            continue
        if not os.path.exists(os.path.normpath(os.path.join(base, target))):
            print(f'{d}: broken link -> {target}')
print('link check done')
EOF

# 4. Shell scripts are executable
find .agents/skills -name '*.sh' ! -executable -print

# 5. skills-lock.json: valid JSON, keys match directories (after the §5.3 batch)
python3 -c "import json; d=json.load(open('skills-lock.json')); print(len(d['skills']), 'locked;', sorted(set(__import__('os').listdir('.agents/skills')) - set(d['skills'])), 'not in lock')"
```

**Non-scriptable checks** (human review, per edit): description quality (§3.2),
metadata subkey use (§3.4), supporting-file linkage (documentation standard
§4.1), and the §7 quality checklist in the documentation standard.

## 7. What this guide does NOT do

- It does not claim any loader behaviour. Every statement about what a field
  "does" is labelled [PROPOSAL] or explicitly unverified.
- It does not require any existing skill to change metadata before it is
  edited for another reason.
- It does not edit `skills-lock.json` — §5.3 is a proposal for Stage 3 to
  schedule and a later batch to implement.
- It does not introduce new tooling, CI checks, or automation. The §6 checks
  are shell/Python one-liners a reviewer runs by hand; turning them into a
  checked-in script or CI job is a Stage 9/11 decision.
