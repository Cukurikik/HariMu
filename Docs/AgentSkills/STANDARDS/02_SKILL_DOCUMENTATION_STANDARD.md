# 02 — Skill Documentation Standard (Stage 2)

**Stage:** 2 — Skill Architecture, Taxonomy & Documentation Standards.
**Date:** 2026-11-30 (WIB). **Repository:** `Cukurikik/HariMu`, branch `main`.
**Sources:** Stage 0 inventory (`Docs/AgentSkills/AUDIT/00_REPOSITORY_SKILL_INVENTORY.md`,
`00_SKILL_DIRECTORY_MAP.md`) and Stage 1 audit
(`01_INDIVIDUAL_SKILL_AUDIT.md`, `01_FINDINGS_REGISTER.md` — 393 findings:
1 Critical, 68 High, 142 Medium, 125 Low, 57 Informational).
**Status:** standard for incremental application. It does not rewrite any skill by
itself; Stage 3 schedules the work, Stages 4–7 implement it.
**Companions:** `02_SKILL_TAXONOMY_AND_RELATIONSHIPS.md` (categories, linking,
dependency policy) and `02_SKILL_METADATA_AND_STRUCTURE_GUIDE.md` (verified
layout facts, metadata rules, `skills-lock.json` proposal).

## How to read the labels in this document

- **[VERIFIED]** — established from repository evidence in Stage 0/1 (filesystem,
  frontmatter parse, link resolution, or audit read). Safe to rely on.
- **[PROPOSAL]** — a convention this standard introduces. Nothing in the repo
  today enforces it, and no loader in the repo is known to read it. Treat it as
  a rule to adopt deliberately, not as a description of current behaviour.
- **MUST / SHOULD / MAY** — MUST is a conformance rule for any skill touched by
  remediation; SHOULD is the default with a documented exception allowed;
  MAY is permitted. Existing untouched skills are grandfathered: a skill that
  violates a SHOULD is not broken until it is edited for another reason.

## 0. Principles

These follow the Operating Contract of the staged program and the Stage 1
evidence. They outrank any single section below when the two conflict.

1. **Preserve intent.** Do not delete, downgrade, or radically rewrite useful
   content because it is lengthy or unconventionally formatted. Stage 1 names
   what must be preserved per skill (e.g. `systematic-debugging`'s Iron Law and
   four phases; `writing-plans`' task right-sizing rule;
   `requesting-code-review/code-reviewer.md`'s "Declined to judge" list; the root
   skill's Tool contract and filename convention, finding R00-8). Record evidence
   and reason before proposing a change.
2. **No blanket rewrites, no boilerplate.** The standard is a menu, not a
   template to paste into all 84 skills. A skill adopts only the sections its
   shape needs (§2). Copying the same preamble, checklist, or handoff block into
   every skill is a defect, not compliance.
3. **Actionable over descriptive.** A skill must guide an agent through concrete
   decisions, execution, verification, failure recovery, and handoff — not
   merely describe concepts. Stage 1's most common Medium findings are exactly
   "describes, does not instruct".
4. **Repo-true or labelled.** Every path, command, dependency, version, and
   tool a skill names MUST exist in this repo or be labelled as external /
   aspirational / prerequisite. The Critical finding (`B-api-endpoint-creator-1`:
   a whole skill targeting a Micronaut/PostgreSQL backend that does not exist)
   and the Hilt pattern (9 findings prescribing Hilt in a repo whose root skill
   §3 mandates manual `AppContainer` DI, "tanpa Hilt") are what happens when
   this rule is ignored.
5. **Incremental and non-destabilising.** Fix correctness first (broken links,
   wrong versions, non-compiling snippets), structure second, polish last.
   Nothing in this standard requires a skill to be restructured in the same
   edit as a correctness fix.

## 1. Main-file content standard (SKILL.md)

The ten sections below are the standard's vocabulary. **Not every skill needs
all ten** — §2 maps sections to skill shapes. When a section applies, this is
what it must contain. Section order in a skill SHOULD follow the order listed
here; headings MAY be renamed to fit the skill's voice, but the content
obligation stays.

### 1.1 Purpose

- One paragraph: what the skill does, for whom, and what "done" looks like.
- MUST be consistent with the frontmatter `description` — the description is
  the trigger text; this section is the expanded statement. Contradiction
  between the two is a defect (e.g. `antislop`: frontmatter says "Load always"
  while the body says "End the response after asking and wait for the answer",
  finding B-antislop-1).
- SHOULD name the outcome in repo terms where applicable (a file, a test run,
  a decision), not in generic terms.

### 1.2 Invocation / selection conditions ("When to use / When NOT to use")

- MUST list concrete triggers (task phrases, file types, error messages,
  situations) and MUST list exclusions — the neighbouring skill that owns the
  excluded case, by its real name.
- **Good model [VERIFIED]:** `android-coil-compose` "When To Use" pairs an
  include list with an explicit exclude list in `metadata.triggers`
  (`include: ["coil compose image loading", …]`, `exclude: ["retrofit only", …]`)
  and mirrors it in the body. The shape is right; its defect is elsewhere
  (examples point at nonexistent fixtures, ACC-1).
- **Good model [VERIFIED]:** `android-security-hardened`'s frontmatter
  `metadata.triggers` and the `media3-*` skills' "Don't use for …" lines.
- MUST NOT name a skill that does not exist in `.agents/skills/`. See the
  taxonomy companion for the dead-link register and the retarget table
  (e.g. `compose-performance` → `jetpack-compose-performance`;
  `compose-focus-navigation` → no in-repo equivalent, drop or fold).
- Skills that are always-on guardrails (the `antislop` family) MUST state their
  activation mode explicitly and MUST define a non-interactive default for
  autonomous/CI sessions — a skill that blocks until a human answers cannot be
  "Load always" in this repo's CI-fix loop.

### 1.3 Scope and exclusions

- MUST draw the boundary: what the skill covers, what it explicitly does not,
  and which skill owns each excluded part (real names only).
- MUST state the repo-applicability of the skill's stack: which frameworks,
  SDK versions, and modules it assumes, and what to do when the repo does not
  meet them. **Pattern to avoid [VERIFIED]:** `android-testing` presenting
  Compose UI-test v2 as available while the repo pins Compose BOM 2025.05.00
  (1.8.x) with no `ui-test-junit4` dependency (B-android-testing-1);
  `compose-multiplatform-patterns` teaching `expect`/`actual` with `iosMain`
  in a single-module Android-only repo (B-compose-multiplatform-patterns-1);
  `api-security-hardening` prescribing Express middleware for a repo whose only
  backend is the plain-TypeScript Cloudflare Worker `backend/ai-gateway`.
- A skill whose stack is absent from the repo MUST carry a precondition banner
  (see §1.4) or be quarantined/retired — Stage 3 decides per skill; this
  standard does not pre-decide merges or retirements.

### 1.4 Preconditions

- MUST list, before the workflow starts: required dependencies and their repo
  versions, required files/directories, required tools and how to check for
  them, and the "already done" guard (stop condition when the work is complete).
- **Good pattern to copy [VERIFIED]:** version pins stated as repo facts with a
  file reference, e.g. "repo pins Media3 `1.6.1`
  (`gradle/libs.versions.toml:13`)" — the `media3-*` skills fail this by
  pinning `1.10.1` instead (6 findings). "Check the current AGP version first;
  if already ≥ 9, stop" is the missing guard in `agp-9-upgrade` (AGP-2: the repo
  is already AGP 9.1.1).
- Preconditions MUST be checkable commands or file reads, not prose
  ("ensure Gradle is set up" is not a precondition; "`./gradlew --version`,
  expect Gradle 9.3.1" is).
- If a precondition fails, the skill MUST say whether to stop, to set it up
  (with the setup step), or to proceed degraded — never leave the agent to
  guess.

### 1.5 Workflow

- MUST be an ordered sequence with explicit inputs, steps, decision points,
  and outputs. Numbered steps, not a wall of prose.
- MUST name the files the agent reads and writes at each step (repo-real
  paths). A step that says "update the config" without naming the file is
  incomplete.
- SHOULD include exit criteria per phase where the workflow has phases.
  **Good model [VERIFIED]:** `systematic-debugging` — four phases with exit
  criteria, the Iron Law ("no fixes without root-cause investigation"), and the
  "3+ fixes failed → question the architecture" rule. The process is the best
  in the collection for HariMu's actual work; its defects are provenance
  (TypeScript/Node examples from another codebase), not structure.
- SHOULD include a "proportion" rule: when the full workflow is
  disproportionate to a trivial fix, say what the lite path is. `systematic-debugging`
  lacks this (D-63); `writing-plans` models it with its proportion check
  ("A plan longer than the code it describes has written the code instead").
- MUST NOT route through a mechanism that does not work in this repo.
  **Anti-pattern [VERIFIED]:** `android-profiler`'s orchestrators instruct the
  agent to discover workflows by scanning for YAML frontmatter `name:` keys;
  no workflow file in the skill has frontmatter, so discovery finds zero
  workflows (APR-1). A router MUST route by a mechanism that exists
  (directory listing, headings, or an explicit index in the entrypoint).

### 1.6 Decision rules

- MUST separate required behaviour from optional behaviour. Use explicit
  markers: **MUST / MUST NOT** for requirements, **SHOULD** for strong
  defaults, **MAY** for options. A skill that presents everything as a
  suggestion leaves the agent guessing; a skill that marks everything MUST
  leaves no room for judgement.
- Decision rules MUST be testable: "prefer X over Y when <condition>" with the
  condition stated, not "use X for better performance".
- **Good model [VERIFIED]:** `android-coil-compose` "Read
  `references/patterns.md` for the `AsyncImage` vs painter vs subcomposition
  decision guide" — the decision lives in a reference file, the entrypoint
  points at it. **Good model [VERIFIED]:** `compose-animations` choosing
  between `AnimatedVisibility`, `animate*AsState`, `updateTransition`,
  `AnimatedContent`, and `Crossfade` by situation.
- Where two skills could both apply, the rule MUST name the tie-breaker
  (e.g. `android-accessibility` is the implementation layer for Compose
  semantics/TalkBack; `accessibility-inclusive-design` is the design-level
  critique — today no skill says so, finding pattern 10).

### 1.7 Quality and verification

- MUST state how the agent checks its own work: what command to run, what
  output counts as pass, and what evidence to report. "Test your changes" is
  not verification; "`./gradlew :app:testDebugUnitTest --tests '…'`; expect
  BUILD SUCCESSFUL" is.
- MUST NOT cite a verification command that does not exist in this repo.
  **Anti-pattern [VERIFIED]:** the seven Google-family skills whose runnable
  examples target `examples/orbittasks-*`, `benchmarks/triggers.jsonl`, and
  `scripts/eval_triggers.py` — none of which exists (ACC-1, AMF-1, AND-1,
  APO-1, B-android-ui-states-validation-1, and the same defect class in
  `android-permissions-activity-results` and `android-security-best-practices`).
  One shared fix pass covers all seven; this standard requires the replacement
  examples to target real HariMu surfaces (e.g. Coil loading in
  `WeatherScreen`/`EarthquakeScreen`, the real `harimu://oauth` deep link in
  `AndroidManifest.xml:36-40`, the real `FileProvider` authority).
- Verification MUST include the negative case where relevant (what failure
  looks like, and that the check can actually fail — a check that always
  passes is not a check).

### 1.8 Failure recovery

- MUST cover the known failure modes of the workflow: what breaks, how to
  recognise it, and the recovery step. At minimum, the failures Stage 1
  already documented for that skill.
- MUST NOT prescribe a recovery that depends on a missing tool or file
  (e.g. `android-e2e-verification` Step 4, "Run flows in the emulator job",
  assumes a Maestro pipeline that does not exist — no `.maestro/` directory,
  CI runs `connectedDebugAndroidTest`, E2E-1).
- SHOULD distinguish "retry with a different approach" from "stop and escalate":
  state the stop condition (e.g. the `systematic-debugging` 3-failed-fixes
  rule) rather than letting the agent loop.

### 1.9 Output expectations

- MUST state what the agent produces: files changed/created (by path pattern),
  report format, and what evidence to quote (commands run, test totals,
  log lines). If the skill's output is a document (plan, review, audit), MUST
  state its location and structure.
- **Good model [VERIFIED]:** `writing-plans` — plans written for an engineer
  who hasn't seen the codebase, exact files/names/signatures/tests pinned,
  each task ending with an independently testable deliverable, one action per
  step. (Its defect is the save path `docs/superpowers/plans/…`, which does not
  exist, D-98 — the output location must be a real directory or a deliberate
  decision to create one.)
- SHOULD state what the agent must NOT output (e.g. `requesting-code-review`'s
  reviewer template: read-only review, no subagent-spawning by the reviewer).

### 1.10 Handoff and stop conditions

- MUST state when the skill's work is finished and what happens next: the
  next skill (real name), the next human step, or "stop here".
- MUST define an explicit stop condition. A skill with no stop condition is
  unbounded work. **Good model [VERIFIED]:** `investigation-mode` — pauses
  implementation, investigates, and "resumes only after a verified plan and
  options" (its defect is that the plan step requires `root-cause-tracing`,
  `uncertainty-verification`, and `task-direction-approval`, none of which
  exists as a skill — see the taxonomy companion; `root-cause-tracing.md`
  exists as a *file* inside `systematic-debugging/`, which is the correct
  retarget).
- Handoff targets MUST exist. Retarget table and rules are in the taxonomy
  companion (§3 there).

## 2. Skill shapes — one standard, five observed forms

[VERIFIED] The collection does not have one shape. Forcing one would destroy
good skills. These five shapes are derived from the actual 84; a skill SHOULD
match the shape it already is, and adopt only the §1 sections its shape needs.

| Shape | What it is | Examples [VERIFIED] | §1 sections required | Sections optional |
|---|---|---|---|---|
| **A. Full workflow** | Ordered end-to-end procedure in the entrypoint, possibly with references | `systematic-debugging` (284 lines + 4 supporting files), `writing-plans` (205 lines), `android-data-persistence` (366 lines), `android-intent-security` (574 lines) | 1.1–1.10 (all) | — |
| **B. Compact / rules-only** | Short entrypoint that is a checklist or rule set; completeness comes from precision, not length | `media3-*` (47–58 lines each), `workers-development` (26 lines), `gateway-workers` (43 lines), `gradle-build-performance` (37 lines) | 1.1, 1.2, 1.3, 1.4 | 1.5–1.10, **but** a compact skill that omits 1.7 (verification) or 1.8 (failure recovery) MUST say so deliberately and point at the skill that owns verification (e.g. `android-testing`) — silence is not a decision. The four `media3-*` skills currently omit workflow, verification, and failure handling entirely; that is a documented gap, not a shape. |
| **C. Thin router** | Short entrypoint that disambiguates intent and routes to supporting files, which carry the substance | `android-profiler` (58 lines + `analysis/` + `recording/` + `references/`), `google-mobile-ads-validate` (60 lines + 5 references), `impeccable` (88 lines + 50 `reference/` files + 12 scripts) | 1.1, 1.2, 1.5 (routing), 1.10 | 1.3, 1.4, 1.6–1.9 live in the routed files; the entrypoint MUST link every file it routes to, and the routing mechanism MUST work (APR-1). |
| **D. Guardrail / always-on** | Loaded alongside other work; constrains how work is done rather than doing a task | `antislop` (702 lines), `antislop-code`, `antislop-copywriting`, `antislop-human`, `antislop-layoutmobile`, `antislop-ui` | 1.1, 1.2 (incl. activation mode), 1.3, 1.6 | 1.4, 1.5, 1.7–1.10 as applicable; MUST define the non-interactive default (see §1.2). |
| **E. Single-file reference** | Everything inline; no supporting files; often long because the reference material is the skill | `android-cli` (689 lines), `android-kotlin-coroutines` (480 lines), `litert-runtime` (464 lines), `ffmpeg` (433 lines) | 1.1–1.10 as applicable | Supporting-file split is a judgement call under §3, not a requirement. |

**Shape changes are Stage 3 decisions, not edits.** A shape-B skill that is
really a shape-A skill missing its workflow (e.g. `anr-audit-and-fix`, 36 lines)
is recorded as a gap in Stage 1; whether to grow it, route it, or leave it is
for the remediation plan.

## 3. Size guidance — bands, not limits

[VERIFIED] Measured entrypoint distribution across the 83 directory skills:
median 138 lines / 938 words; smallest 26 lines (`workers-development`);
largest 702 lines (`antislop`); 12 skills under 60 lines; 12 skills over 400
lines. The root skill is 146 lines.

| Band | Guidance |
|---|---|
| **< 60 lines** | Acceptable only for shapes B and C, and only when the entrypoint links to supporting content that carries the substance, or the task is genuinely that small. A < 60-line entrypoint with no supporting files and no verification section is a gap until proven otherwise (`workers-development`, `gateway-workers`, `gradle-build-performance`, `anr-audit-and-fix`). |
| **60–300 lines** | The normal band for most skills. No action needed on size alone. |
| **300–500 lines** | Acceptable for shapes A and E where the content is dense and repo-specific. Review for duplication and for material that belongs in `references/` (see §4). |
| **> 500 lines** | Needs justification on next touch: either it is a guardrail whose rules must be loaded together (`antislop`, `antislop-copywriting`), or it is a candidate for a router split (shape C) with decision guides in `references/`. `android-cli` (689 lines, single file) is the split candidate; `antislop` (702 lines) is the justified exception — do not split a guardrail whose value is being loaded whole. |

These are review triggers, not hard limits. No skill is failed on line count
alone, and no skill is split merely to hit a band. **Bloat rule:** an
entrypoint is bloated when it contains material the agent does not need on
first read — background essays, vendored documentation, exhaustive option
lists, or examples for every edge case. That material moves to `references/`
(§4). **Splitting rule:** split only when the entrypoint can route by intent
(shape C) and each routed file is independently usable; never split into
fragments that must all be read together — that is bloat with extra steps.

## 4. Supporting-file conventions

[VERIFIED] Subdirectory vocabulary actually in use: `references/` (41 skills),
`scripts/` (13), `agents/` (11), `templates/` (5), `.claude-plugin/` (3),
and one-offs: `analysis/` + `recording/` (`android-profiler`), `assets/`
(`cloudflare-deploy`), `data/` (`design-system`), `reference/` singular
(`impeccable`, 50 files), `.doctier/` + `.github/` + `.rubstack/` + `evals/` +
`research/` (`mobile-design`), `rules/` (`play-store-review`).
Top-level loose files also exist (`api-endpoint-creator`'s
`error-handling-guide.md`, `examples.md`, `testing-patterns.md`;
`systematic-debugging`'s technique docs;
`design-workflow`'s `checklists.md`).

### 4.1 General rules

- A supporting file MUST be linked from `SKILL.md` or reachable by the skill's
  stated discovery mechanism. [VERIFIED] 467 supporting `.md` files across 18
  skills are not named or linked from their entrypoint (Stage 0, preliminary
  filename-match check) — dominated by `cloudflare-deploy/references/` (306 of
  307 unlinked) and `cloudflare/references/` (103 of 129). Unlinked files are
  either (a) loaded by a directory convention the entrypoint must state, or
  (b) dead weight to index or remove. Silence is not a convention.
  **The standard does not decide which; Stage 3 decides per skill.**
- Supporting files MUST be named in kebab-case, `.md` for prose, and MUST NOT
  duplicate the entrypoint's content. One source of truth per fact; the other
  location links to it.
- A supporting file that contradicts the entrypoint is a defect in the
  supporting file (fix it), not a judgement call.
- Do not create supporting files to hit a file count. A single-file skill is a
  legitimate shape (29 skills are single-file today, including good ones such
  as `writing-plans` and `android-accessibility`).

### 4.2 `references/` — deep detail the agent reads on demand

- For: decision guides, API/rule tables, checklists, environment setup,
  background that is too long for the entrypoint.
- MUST be referenced by relative link from `SKILL.md` (or from a router file
  the entrypoint links to), with a one-line statement of when to read it.
  **Good model [VERIFIED]:** `android-coil-compose` —
  "Read `references/patterns.md` for the `AsyncImage` vs painter vs
  subcomposition decision guide."
- MUST NOT contain the skill's only copy of a workflow step the entrypoint
  promises. MUST NOT link to files that do not exist — **anti-pattern
  [VERIFIED]:** `android-security-hardened/references/android-security-ninja-quick.md`
  links 20+ times to `android-security.md` and `INDEX-sections.md`, neither of
  which exists; the real file is `android-security-ninja.md` (ASH-1).
- A `references/` directory that is a vendored documentation dump
  (`cloudflare`, `cloudflare-deploy`) MUST have an index or a stated
  retrieval rule in the entrypoint (e.g. "search `references/` by product
  name; do not read whole"). Dumping 300 files with no index is not a
  reference library, it is a haystack.

### 4.3 `templates/` — copy-and-fill starting points

- For: file skeletons, checklists to fill in, form content (e.g.
  `privacy-and-declarations/templates/`, `release-pipeline/templates/`).
- MUST be valid as a starting point: placeholders clearly marked, no
  repo-false defaults (no example values presented as real values).
- A template MUST be referenced from the workflow step that uses it.

### 4.4 `examples/` — worked examples (directory or top-level files)

- For: complete worked examples that are too long for the entrypoint.
  [VERIFIED] No skill currently uses an `examples/` directory; three skills
  carry top-level example files (`api-endpoint-creator/examples.md`,
  `systematic-debugging/condition-based-waiting-example.ts`).
- MUST be repo-true: examples run against this repo's stack, or are labelled
  with their origin. **Anti-pattern [VERIFIED]:** `api-endpoint-creator/examples.md`
  claims "This file has real patterns from the codebase. **Follow these
  patterns exactly**." — false for this repo (B-api-endpoint-creator-2).
  **Anti-pattern [VERIFIED]:** `systematic-debugging`'s TypeScript example
  importing `~/threads/thread-manager` from another codebase (D-60) — label
  provenance or port it.
- Example commands MUST run in this repo. See §1.7 (Orbittasks rot).

### 4.5 `scripts/` — only when executable assets are justified

- For: scripts the agent actually runs as part of the workflow (verification,
  bisection, analysis). A script that only prints commands is not a script —
  delete it or make it run.
- **MUST be executable** (`chmod +x`) and MUST have a shebang and a `--help`
  or usage header. [VERIFIED] Today 9 `.sh` files exist under `.agents/skills/`
  and **0 are executable**; `systematic-debugging/find-polluter.sh` runs
  `npm test` in a Gradle repo and is not executable (D-60);
  `android-media-files-sharing/scripts/run_examples.sh` only echoes commands
  via heredoc (AMF-1).
- MUST be referenced from the workflow step that runs it, with the exact
  invocation and expected output. MUST NOT pipe a remote script into a shell
  without verification (`curl … | bash` with no checksum/signature — 3
  findings: ACL-2, E2E-4, APR-3; against the staged security rule and the root
  skill's verify-at-source discipline).
- MUST NOT hard-code a path layout that does not exist in this repo.
  **Anti-pattern [VERIFIED]:** `run_examples.sh` computing
  `ROOT` then `cd "$ROOT/examples/orbittasks-compose"` (ACC-1) and claiming
  "Canonical path: `skills/android-media-files-sharing`" when the real path is
  `.agents/skills/android-media-files-sharing` (AMF-1).
- Scripts that exist only to support another ecosystem (e.g. `agents/openai.yaml`
  in 10 Google-origin skills, `agents/*.toml` in `impeccable/`) are
  grandfathered: do not delete them for being non-HariMu, but do not invent
  new ones without a consumer.

### 4.6 Additional files — only when they materially help

- `agents/`, `data/`, `rules/`, `assets/`, `evals/`, `research/`,
  `analysis/`, `recording/`, `.claude-plugin/`, and the vendored configs inside
  `mobile-design/` (its own `AGENTS.md`, `CLAUDE.md`, `.github/`, `.rubstack/`)
  are **grandfathered one-offs**: they exist, they are not the standard, and
  no new skill SHOULD introduce a new directory name without a reason recorded
  in the skill. If a new directory is needed, prefer the canonical four
  (`references/`, `templates/`, `examples/`, `scripts/`).
- `reference/` (singular, `impeccable`) vs `references/` (plural, 41 skills):
  do not rename one to match the other. The rename would break 50 internal
  links for zero agent benefit. New skills use `references/`.
- Licence files: a skill MUST carry a `license:` frontmatter field only if the
  licence file it points at exists in the skill directory. [VERIFIED] 11
  findings name a `license:` line pointing at an absent `LICENSE.txt`
  (`agp-9-upgrade`, `android-cli`, `android-intent-security`,
  `android-permissions-security`, `android-profiler`, `anr-audit-and-fix`,
  `jetpack-compose-performance`, `r8-analyzer`, `litert-runtime`, …).
  Fix by restoring the file or dropping the line — Stage 3/4.

## 5. Cross-skill linking and dependency policy (summary)

Full policy, the dead-link register, and the retarget table are in
`02_SKILL_TAXONOMY_AND_RELATIONSHIPS.md` §3. The rules that apply when
editing any skill:

1. **Link only to skills that exist** in `.agents/skills/` (or the root skill),
   by exact directory name, with a relative link (`../<name>/SKILL.md`) from
   the entrypoint or supporting file. Plain-text skill mentions MUST also use
   exact names — a paraphrased name is an unresolvable link.
2. **Never invent a skill name.** If the ideal neighbour does not exist, write
   the behaviour inline (short) or name the gap as a Stage 7 future-skill
   candidate — do not link to it.
3. **Distinguish three relationship kinds** and label them in the skill:
   - *Requires* (hard dependency): the workflow cannot run without it. Rare;
     must be justified. (`investigation-mode` requiring `root-cause-tracing`
     is the cautionary case — it required a skill, but the content exists as
     a file inside `systematic-debugging/`.)
   - *Hands off to* (soft): scope boundary; the other skill owns the next step.
   - *Overlaps with*: same topic family; the boundary statement lives in
     §1.3 of both skills.
4. **No circular handoffs.** A hands off to B hands off to A, with no
   terminating step, is a defect. The terminating skill or the stop condition
   must be named.
5. **External skills are labelled external.** `superpowers:*`, `ace:*`,
   `cf-cli` (as a skill), framework skills from other ecosystems — if they are
   not installed in this repo, the skill MUST say "external, not installed;
   equivalent in-repo behaviour is …" or drop the reference. (30 findings
   contain "does not exist"; 17 name a missing skill.)
6. **Fix links before restructuring.** A broken link is a P0/P1 correctness
   fix; it is never deferred to "when we get around to the rewrite".

## 6. Documentation versioning and maintenance

- **Version [PROPOSAL]:** `metadata.version` (string, e.g. `"0.1.0"`,
  `"1.0"`) SHOULD be present on every skill on next touch, and MUST be
  bumped on any behaviour-changing edit. [VERIFIED] Only 18 of 84 skills carry
  `metadata.version` today; the two shapes in use are `"0.1.0"` (Google-family)
  and `"1.0"` (media3-family). Either shape is acceptable; do not reformat
  existing versions to match. No skill is failed for lacking a version until
  it is edited.
- **Review date [PROPOSAL]:** `metadata.last-reviewed` (ISO date) SHOULD be
  set when a skill is audited or substantively edited. [VERIFIED] The
  `media3-*` skills carry `last_reviewed: 2026-05-24` with
  `target_media3_version: "1.10.1"` — a review date attached to a wrong pin
  proves a date alone is not verification; the reviewer MUST re-check pins
  against the repo (`gradle/libs.versions.toml`, `app/build.gradle.kts`) when
  setting it.
- **Upstream provenance [PROPOSAL]:** skills vendored from elsewhere SHOULD
  record `metadata.source` (upstream repo) and keep `skills-lock.json`
  in sync — see the metadata companion for the lock proposal. Do not invent
  provenance: if the upstream is unknown, leave `source` out and record the
  gap for Stage 3 rather than guessing.
- **Changelog:** no per-skill changelog is required. Skill changes are
  recorded in `Docs/AgentSkills/CHANGELOG.md` (created Stage 4 onward, per the
  staged program) and in commit messages. Do not add `CHANGELOG.md` files
  inside skill directories.
- **Staleness triggers:** a skill SHOULD be re-reviewed when any of these
  change: its pinned versions (`libs.versions.toml`), its named tools or
  commands, the root skill's architecture decisions (`docs/DECISIONS.md`),
  or the app's module layout (`settings.gradle.kts`). The trigger is a review,
  not an automatic rewrite.
- **Retirement:** a skill is retired only by a Stage 3 decision with evidence
  (quarantine → retire, never silent delete). `api-endpoint-creator` is the
  current candidate (Critical finding). Retired skills are removed from the
  index and the lock; their directory is deleted, not left as a stub.

## 7. Skill quality checklist and audit criteria

Use this checklist for any skill edit and for Stage 8 regression audit. It is
the Stage 1 eight-dimension audit, operationalised. Severity scale is Stage 1's:
**Critical** (misleading/dangerous, major broken workflow),
**High** (materially unusable, missing essential guidance, severe conflict, or
significant incorrect claim), **Medium** (important usability/accuracy/
maintainability/completeness issue), **Low** (minor improvement/clarity),
**Informational** (observation/optional enhancement). Confidence High/Medium/Low
with evidence, as in Stage 1.

| # | Check | Stage 1 dimension | Fail = |
|---|---|---|---|
| 1 | Purpose unambiguous; description matches body | 1 Purpose/scope | High if contradictory (B-antislop-1) |
| 2 | "When to use / NOT to use" present, with real neighbour names | 1, 8 | Medium if missing; High if it names nonexistent skills |
| 3 | Scope boundary stated; repo-applicability of the stack stated | 1, 4 | High if the stack is absent and unlabelled (Critical if the whole skill targets an absent stack) |
| 4 | Preconditions checkable (commands/file reads), with stop-or-setup rule | 3 Workflow | Medium if vague; High if a required dep is missing and unflagged |
| 5 | Workflow ordered, with inputs/steps/decisions/outputs; exit criteria per phase | 3 | High if the workflow cannot be followed (APR-1) |
| 6 | Every referenced path, module, tool, dependency, version exists in the repo or is labelled external/aspirational | 4 Repository accuracy | High per false claim; Critical if it would create files in nonexistent modules |
| 7 | Every code snippet compiles / runs against the repo's stack (spot-check at least the central example) | 2, 4 | High if the central snippet does not compile (AKC-1, AIS-1) |
| 8 | Examples target real HariMu surfaces, not another codebase's fixtures | 4, 5 | High (Orbittasks class) |
| 9 | Supporting files all linked or covered by a stated discovery rule; no dead links | 5, 8 | High if the skill's core content is behind dead links (ASH-1, AGP-1) |
| 10 | Scripts executable, with shebang, runnable in this repo, no unverified `curl \| bash` | 5, 7 | Medium–High (ACC-1, AMF-1, D-60) |
| 11 | Decision rules separate MUST/SHOULD/MAY; tie-breakers named where skills overlap | 2, 8 | Medium |
| 12 | Verification step present, runnable, and able to fail; evidence to report stated | 3, 6 | Medium if missing; High if the cited command does not exist (E2E-1) |
| 13 | Failure recovery covers known failures; stop/escalate condition stated | 3, 6 | Medium |
| 14 | Output expectations stated (files, format, evidence) | 3, 6 | Medium |
| 15 | Handoff + stop condition present; targets exist; no circular handoff | 3, 8 | Medium–High |
| 16 | Frontmatter valid (see metadata companion); `name` == directory; `license:` file exists if claimed | 7 | Low–Medium (11 licence findings) |
| 17 | No `curl \| bash` without verification; no secrets; no destructive command without a guard | 7 | High |
| 18 | Version/review date updated on behaviour-changing edits [PROPOSAL] | 7 | Low |
| 19 | Length/shape justified (§2–§3); no boilerplate copied from other skills | 6 | Low–Medium |
| 20 | External references labelled external; no invented APIs, commands, or capabilities | 4, 7 | Medium–High |

**Scoring (for audit use, not a grade):** a skill with zero High/Critical
findings and at most a small number of Medium findings is **fit for purpose**;
a skill with any Critical finding is **not usable as-is**; a skill whose High
findings all concern provenance/labelling (not wrong instructions) is
**usable with adaptation notes**. Stage 1's per-skill "Remediation timing"
(Now 111 findings / Later 232 / Not at all 27 / unspecified 23) is the
sequencing input for Stage 3, not a verdict on this standard.

## 8. Migration strategy — apply without destabilising the current system

The current system works: 84 skills load by the de-facto convention
(`.agents/skills/<name>/SKILL.md`, see metadata companion), agents use them,
and no skill is being renamed or moved by this standard. Migration is
therefore **additive-first, correctness-first, structure-last**:

1. **Phase 0 — Freeze the shape (this stage).** No renames, no moves, no
   merges, no deletions. This standard and its companions are the only new
   files. (Stage 2 does not touch skill files.)
2. **Phase 1 — Correctness (Stages 4–5, P0/P1).** Fix what misleads: the
   Critical finding, broken links (dead routers, dead handoffs), wrong pins
   (Media3 1.10.1 → 1.6.1, KSP/Hilt floors), non-compiling snippets, false
   dependency claims, Orbittasks example rot (one shared pass over the seven
   Google-family skills). No restructuring in this phase unless the fix
   requires it (e.g. a dead router file must be re-pointed, not redesigned).
   Validate per skill: re-run the §7 checklist checks that failed, confirm
   links resolve, confirm cited commands exist.
3. **Phase 2 — Structure (Stage 6, P2).** Apply §1/§4 section by section to
   skills being touched anyway: add missing "When NOT to use", preconditions,
   verification, and stop conditions; move entrypoint bloat to `references/`;
   link unlinked supporting files or index them; make scripts executable or
   delete them. One skill at a time, reviewable diffs, preserving the
   Stage 1 "What works / preserve" material verbatim where possible.
4. **Phase 3 — Relationships (Stages 6–7, P2/P3).** Boundary statements for
   overlap clusters (antislop 6, cloudflare/workers 12, compose 6,
   android-security 5, media3 4, design-core 3, api 3, ux 2, accessibility 2);
   retarget or drop dead handoffs per the taxonomy companion; decide
   merges/retirements only with Stage 3 evidence (never on name similarity
   alone — `wrangler` vs `wrangler-coder`, `cloudflare` vs `cloudflare-deploy`
   vs `cloudflare-worker-dev` are distinct until proven otherwise).
5. **Phase 4 — Index and maintenance (Stage 9).** Catalogue/index, selection
   guide, relationship map, and the `skills-lock.json` completion (see metadata
   companion) land here, after the skills they describe are stable — an index
   built on broken links is worse than no index.
6. **Guardrails throughout.** Never weaken, skip, `@Ignore`, or delete tests
   or skills to get green; never force-push, change the default branch, or
   delete history; never commit secrets. Every phase validates with the §7
   checklist and reports what was not run and why. If a phase's validation
   fails, stop that skill's migration and report it — do not push through.

## 9. What this standard does NOT require

- No skill must adopt all ten §1 sections (see §2 shapes).
- No skill must be split, merged, renamed, or moved to comply.
- No skill must gain `references/`, `templates/`, `examples/`, or `scripts/`
  directories it does not need.
- No skill must adopt a new metadata field until the metadata companion's
  [PROPOSAL] is accepted (and no loader is known to read any of them — see
  the metadata companion).
- No per-skill changelog, no new tooling, no CI job, and no automation is
  required by this standard. (Stage 9/11 may propose automation; this stage
  does not pretend it exists.)

## Appendix A — Annotated entrypoint skeleton (do not copy verbatim)

For a **shape-A (full workflow)** skill. Adapt, shorten, or drop sections per
§2; the skeleton shows the *obligations*, not the wording.

```markdown
---
name: <kebab-case, == directory name>
description: "<trigger sentence: use when …; do not use when …>"
---

# <Skill name>

## Purpose
<one paragraph: outcome, audience, what "done" looks like>

## When to use / When NOT to use
- Use when: <concrete triggers>
- Do NOT use when: <excluded cases → real skill name that owns them>

## Scope and exclusions
<Covers … / Does not cover … / Assumes <stack + repo versions> /
 If the repo does not meet an assumption: <stop | set up | proceed degraded>>

## Preconditions
- <checkable check: command or file read, expected result>
- <"already done" guard: if <condition>, stop>

## Workflow
1. <step: read/write <repo-real path>>
2. <step with decision: if <condition>, do X, else Y>
3. …

## Decision rules
- MUST … / MUST NOT … / SHOULD … when <condition> / MAY …
- If <skill A> and <skill B> both apply: <tie-breaker>

## Quality and verification
- Run: `<repo-real command>` — expect `<pass output>`
- Evidence to report: <totals, log lines>

## Failure recovery
- If <known failure>: <recognition> → <recovery>; if it persists after <N>,
  stop and <escalate to …>

## Output expectations
- Produces: <files by path pattern / report format>

## Handoff and stop conditions
- Done when: <condition>. Then: <next skill (real name) | human step | stop>.
- Related skills: <real names only, with the relationship kind>
```

## Appendix B — Provenance

- Stage 0 inventory: 84 skills (83 under `.agents/skills/`, 1 root),
  847 files under `.agents/`, 29 single-file skills, 49 with subdirectories.
- Stage 1 audit: 393 findings; cross-cutting patterns §3 of
  `01_INDIVIDUAL_SKILL_AUDIT.md` (Hilt, wrong backends, Media3 pin,
  dead links, Orbittasks rot, missing licences, `curl | bash`, thin
  entrypoints, metadata inconsistency, web framing, overlap clusters).
- Every example in this standard cites a real skill and, where relevant, its
  Stage 1 finding ID. Where this standard proposes a convention the repo does
  not evidence, it is labelled [PROPOSAL].
