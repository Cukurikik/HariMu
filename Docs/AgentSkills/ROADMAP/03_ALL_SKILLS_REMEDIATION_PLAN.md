# 03 — All-Skills Remediation Plan (Stage 3)

**Stage:** 3 — Remediation Plan for ALL Skills. **Plan only — no remediation is implemented here.**
**Date:** 2026-11-30 (WIB). **Repository:** `Cukurikik/HariMu`, branch `main`, HEAD `2c45e90` (`test: iter 18 — hapus CatalogStubs.kt`, per the Stage 2 report; the working tree has concurrent CI work in `app/src/**` — this stage touches no app code and no skill file).
**Sources:** Stage 0 inventory (`Docs/AgentSkills/AUDIT/00_REPOSITORY_SKILL_INVENTORY.md`, 84 skills), Stage 1 audit (`01_INDIVIDUAL_SKILL_AUDIT.md`, `01_FINDINGS_REGISTER.md` — **393 findings: 1 Critical, 68 High, 142 Medium, 125 Low, 57 Informational**), Stage 2 standards (`02_SKILL_DOCUMENTATION_STANDARD.md`, `02_SKILL_TAXONOMY_AND_RELATIONSHIPS.md`, `02_SKILL_METADATA_AND_STRUCTURE_GUIDE.md` — incl. §5.3 skills-lock.json proposal), and `skills-lock.json` v2 (20/83 directory skills covered, read for §7).
**Operating Contract:** the staged program's Operating Contract applies (preserve intent; no invented facts; no blanket rewrites; scope is skills and their documentation/supporting assets only — do **not** change application source, behaviour, dependency versions, build configuration, UI, database schemas, or production logic; do not claim completion prematurely; stage isolation — stop after Stage 3).

## 0. How this plan was built, and its limits

### 0.1 Priority rule (applied uniformly, then checked skill by skill)

- **P0** — a skill with the Critical finding, or a High finding that is actively misleading/dangerous/broken *and* fixable as a bounded text correction: a crashing or forgeable security snippet, a wrong live version pin, a dead router, a non-compiling central snippet, a wrong-framework prescription (Hilt in a no-Hilt repo), every runnable example broken, a workflow that cannot execute, or the repo's own CI described wrongly. These are Stage 4 (Batch 1).
- **P1** — a skill with remaining High findings that need a **decision first** (adoption, scope, or framework choice), or essential usability work without which the skill cannot be relied on: dead handoffs, wrong-stack framing, missing verification. These are Stage 5 (Batch 2). The `skills-lock.json` completion is also P1 (§7) — it is an explicit user requirement, not a correctness fix, so it is not P0; it is not P3 because the user requires it complete by the end of the program.
- **P2** — Medium-led substantial improvements: grounding in real HariMu surfaces, workflow/verification/stop-condition gaps, Compose-mapping notes, boundary statements for overlap clusters, thin-entrypoint growth, scope labels for adoption-conditional skills. Stage 6 (Batch 3).
- **P3** — optional/future: work whose value is real but small or conditional on a future adoption. Only one existing skill lands here (§5); the rest of P3 is future-skill candidates and deferred optional items, listed in §5.2. Stage 7 (Batch 4).
- **No change required** — a skill the audit found fit for purpose on content, with only bookkeeping-grade findings. One skill (§6). This is a verdict per skill, verified against the audit — it does **not** trust Stage 1's "17 skills with no change needed" count: that figure was finding-level remediation timing ("Not at all" for 27 of 393 findings, mostly *adoption* of a skill's subject, e.g. Durable Objects, ads SDK, JPA), not a skill-level verdict. Nearly every skill has at least one Medium finding that warrants a real edit; the two skills in §5/§6 are the only ones whose remaining findings are Low/Informational only (3 skills have zero High/Medium findings: `mobile-design`, `wrangler`, `workers-best-practices` — of those, `workers-best-practices` has a `now`-timed one-character fix, D-76, so it is P2, not no-change).

### 0.2 No merges, no deletions — except one decided case

Stage 2 proposed **no merges**, and this plan proposes **no merges**. Every overlap cluster (antislop 6, cloudflare/workers 12, compose 6+1, android-security 5, media3 4, design-core 3, api 3, ux 2, accessibility 2, android-permissions 2) is handled with **boundary statements in both skills**, not by merging — the audit explicitly records that the near-duplicates are each self-contained and correct (e.g. APS-5), and merging on name similarity alone is prohibited by the Standard (§8 Phase 3) and the Stage 3 prompt. The single deletion/retirement candidate is `api-endpoint-creator` (§2, Critical finding B-api-endpoint-creator-1): the plan does **not** decide it here — it schedules a Stage 4 decision (quarantine vs retire vs full rewrite to the real backend) with a minimum quarantine outcome if the decision is not taken. No other skill is proposed for deletion.

### 0.3 Evidence and traceability — read this before disputing a count

- Finding counts per skill are taken from `01_FINDINGS_REGISTER.md` ("Totals by skill" table) — the register is the authoritative count (393 total). Finding IDs, severities, problem text, and recommended changes are copied from `01_INDIVIDUAL_SKILL_AUDIT.md` §8 per-skill sections.
- **Known extraction gap (honest):** the Stage 3 detail extraction captured 386 of the 393 finding rows in machine-readable form (7 rows did not parse — multi-line or pipe-containing table rows). Where a skill's section below says "(No finding rows were captured …)", the register counts are still authoritative and the implementing batch **must re-read that skill's audit section** before editing. The coverage validation (§12) is done against the register/inventory, not against the extraction, so no skill is missing from the plan because of this gap.
- "What content must be preserved" is copied from each skill's audit "What works / preserve" section. Where the audit says a file needs no change, this plan does not propose changing it.
- Standard/Guide citations use the Stage 2 labels: **[VERIFIED]** = repository evidence; **[PROPOSAL]** = a convention Stage 2 introduced, not enforced by any loader (no loader exists in the repo — Metadata Guide §1.3). Nothing in this plan treats a [PROPOSAL] as a fact about loader behaviour.

### 0.4 Scope guard

No planned change in this document touches `app/src/**`, `app/build.gradle.kts`, `gradle/libs.versions.toml` (except *reading* it to verify pins), `.github/workflows/`, any database, or any UI code. The only app-repo files a batch may touch are the skill docs themselves, `skills-lock.json` (§7), and — only if a Stage 5/6 decision explicitly authorises it and the owner approves — adoption artefacts named in that decision (e.g. a `.maestro/` directory for D-MAESTRO, a `docs/superpowers/plans/` directory for D-PLANS). Such artefacts are flagged as out-of-scope-by-default in the relevant skill sections. If an implementing batch finds a fix that needs an app change, it stops that item and records it instead of making the change (Operating Contract rule 6).

### 0.5 Reading a skill entry

Every entry has the same fields: current state + evidence (register counts, audit timing, findings by ID with the audit's recommended change), proposed changes, files to modify/create/delete, dependencies and ordering, expected benefit, estimated complexity (S/M/L/XL), risks, validation criteria, what must be preserved, what moves to supporting files, and what must not change. Complexity: **S** = one-line/link fix, ≤1 file; **M** = section rewrite, 1–3 files; **L** = multi-file or decision-gated rewrite; **XL** = full rewrite/retire decision (`api-endpoint-creator` only).


## 2. P0 — Critical reliability / security / correctness (Stage 4, Batch 1)

P0 is the Stage 4 batch (see `03_IMPLEMENTATION_ORDER.md` §3 for the order inside the batch: shared passes first — Media3 pin pass, Hilt pass, Orbittasks pass, dead-link pass — then the remaining P0 skills). A skill is P0 because an agent following it today gets wrong code, a wrong version, a dead end, or a security-relevant falsehood — not because it has the most findings. `android-testing` and `android-e2e-verification` are **not** P0 despite High findings: their fixes need an adoption/dependency decision first, so they are P1 (decision-gated). `api-endpoint-creator` is P0 because the Critical finding means it must not be left active as-is; its Stage 4 outcome is a *decision* (quarantine/retire/rewrite) with a quarantine minimum, not necessarily a finished rewrite.

### harimu-android-dev

- **Path:** `./SKILL.md` · **Category:** CAT-01 HariMu project core · **Priority: P0** · **Batch:** Stage 4 (Batch 1) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H2 / M4 / L1 / I1 — **8 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Now** for R00-1 and R00-2 (the most-read file in the repo points at a missing workflow document and misstates the product's scope); later for R00-3–R00-7 (accuracy clean-up in the same edit pass). ---.
- **Findings (traced by ID):**
  - `R00-1` [High] Broken core reference: "Urutan kerja ada di `03-PROMPT-BERTAHAP.md`" (`SKILL.md:18`); `03-PROMPT-BERTAHAP.md` does not exist in the repo. `02-KATALOG-FITUR.md`  …
    → Recommended: Either restore the file from history/project records, or remove the reference and inline the phase order (or point at the catalog's phase column). Do not leave  …
  - `R00-2` [High] Stale product scope: §1 says "±160 tool", "6 grup", and lists Core as 9 items. `02-KATALOG-FITUR.md` shows **182 entries / ±156 unique implementations, 7 groups …
    → Recommended: Update §1 counts and group list from the catalog (182 entries, 7 groups incl. Nusantara, Core 16). Add a rule that the catalog is the source of truth for counts …
  - `R00-3` [Medium] §4 module map is incomplete: it omits packages that exist — `core/area`, `core/converter`, `core/nusantara`, `core/prayer`, `feature/area`, `feature/favorites`, …
    → Recommended: Extend the tree to the real packages; add a concrete check (e.g. a grep/Detekt rule or a review checklist item) for the package-dependency convention, or mark i …
  - `R00-4` [Medium] §3 stack table lists libraries that are **not** dependencies: Tink/BouncyCastle, LiteRT/TFLite or ONNX Runtime Mobile, ML Kit Text Recognition, GPUImage. Grep o …
    → Recommended: Split the table into "in use (verified in version catalog)" vs "candidate / decision pending (see docs/DECISIONS.md)"; correct the OCR row to Tesseract (present …
  - `R00-5` [Medium] `01-ARSITEKTUR.md` §13 "Status 25 Nov 2026" is stale: "Unit test belum pernah dieksekusi sama sekali" — false now (CI runs `testDebugUnitTest`; android-unit-tes …
    → Recommended: Refresh §13 with the current test status or delete the dated status paragraph and point at CI as the source of truth.
  - `R00-6` [Medium] §2.5 "Pemilik tidak build lokal — verifikasi nyata hanya lewat CI" is superseded: on 2026-11-30 03:45 WIB the owner explicitly ordered local testing ("TEST SECA …
    → Recommended: Update §2.5 to the current verification policy (CI primary; local verification now permitted/expected per owner order) and record the decision in `docs/DECISION …
  - `R00-7` [Low] `02-KATALOG-FITUR.md` header says phases are "P0–P15" but the catalog lists P16, P17, P18, P19 (Sholat, Kode Pos, Nusantara). Internal inconsistency between the …
    → Recommended: Fix the header range to P0–P19 (or remove the range and keep the per-row phase column as truth).
  - `R00-8` [Informational] Verified accurate and worth preserving as-is: Tool contract, `ToolProgress`, filename convention, CI job names, Gradle 9.3.1, ffmpeg-kit/PdfBox/ML Kit/Tesseract …
    → Recommended: No change.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `./SKILL.md`; supporting files per audit: - `01-ARSITEKTUR.md`: refresh §13 test status (R00-5). - `02-KATALOG-FITUR.md`: fix phase-range header (R00-7); it is also the source for the §1 resync (R00-2). - `03-PROMPT-BERTAHAP.md`: restore or de-reference (R00-1).. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None — every other skill defers to this one; edit it first so later batches build on corrected counts/policy. Blocks: none, but R00-6 (local-testing policy) needs the owner-order fact already on record (2026-11-30 03:45 WIB) and a `docs/DECISIONS.md` entry.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Resyncing counts from the catalog can drift again — mitigate with the source-of-truth rule (R00-2 rec). Touching §2.5 policy without recording the decision would re-create the superseded-policy defect.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - The Tool contract (§5) matches `ToolModels.kt` field-for-field (`id`, `group`, `titleRes`, `descriptionRes`, `inputSpec`, `params`, `requiresNetwork`, `requiresModel`, `run(...): Flow<ToolProgress>`; `Queued | Running | Done | Failed`). - Mandatory rules §2 
- **What should be moved to supporting files, if applicable:** None. `03-PROMPT-BERTAHAP.md`, if restored, is a root-level sibling file, not a skill supporting file; do not move root-skill content into `.agents/skills/`.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
- **Notes:** R00-6 is a policy correction, not a wording tweak: the owner order supersedes §2.5. Record it in `docs/DECISIONS.md` in the same change.

### android-accessibility

- **Path:** `.agents/skills/android-accessibility/SKILL.md` · **Category:** CAT-03 Jetpack Compose UI · **Priority: P0** · **Batch:** Stage 4 (Batch 1) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H2 / M2 / L2 / I0 — **6 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Now** for AAC-1 and AAC-2 (the skill's testing section — its verification core — points at a missing file and a deprecated flag); later for AAC-3–AAC-6. ---.
- **Findings (traced by ID):**
  - `AAC-1` [High] Two references to a file that does not exist: Step 11 "See `../../references/android-cli-reference.md`" and the "No device needed" paragraph, same path. Resolve …
    → Recommended: Create the referenced file, or rewrite the two passages to point at the `android-cli` skill (which documents `layout`, `screen`, `studio render-compose-preview` …
  - `AAC-2` [High] Recommends a deprecated no-op: "Use `android layout --diff` after an interaction to inspect only what changed". The `android-cli` skill's own help output docume …
    → Recommended: Replace with the working approach the `android-debugging` skill already documents: dump with `android layout -o layout.json` before/after and diff the files.
  - `AAC-3` [Medium] Unverified command syntax: "`android studio render-compose-preview --print-semantics <file> <composable>` emits the accessibility semantics tree ... (requires a …
    → Recommended: Verify the exact command against the installed CLI (or `android studio --help`); if unverified, replace with `android preview render` + component-tree JSON, and …
  - `AAC-4` [Medium] Second jq example pipes to `review_target_sizes.sh`, a script that does not exist anywhere in the repo (`find . -name 'review_target_sizes.sh'` → empty). The "f …
    → Recommended: Provide the script, or replace the pipe with a self-contained `jq` filter that prints offending bounds.
  - `AAC-5` [Low] Overstatement: "Use Material theme colors — they're designed for contrast compliance: `onSurface` on `surface` — guaranteed contrast". Material 3 defaults are d …
    → Recommended: Soften to "Material 3 default pairings are designed to meet contrast — verify custom/AMOLED theme pairs with a contrast check".
  - `AAC-6` [Low] No HariMu grounding: no mention of the app's actual screens, `ToolScreen`, or the 48dp touch-target work already done (UniversalConverter compact fix, iter 17). …
    → Recommended: Add one paragraph grounding the checklist in HariMu's screens and the existing 48dp precedent.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/android-accessibility/SKILL.md`; supporting files per audit: - None exist (SKILL.md only). The fix is inside `SKILL.md` (AAC-1–AAC-4) plus optionally creating `../../references/android-cli-reference.md` — but that path would be a new shared location, which needs a Stage 2 decision; the cheaper fix is to point . No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** Retarget AAC-1 to the `android-cli` skill (exists, P1 — no ordering constraint, the link target is stable). AAC-2 replacement approach is already documented in `android-debugging` (P2) — cite it, do not copy it.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** AAC-4's missing script (`review_target_sizes.sh`): provide the script or replace the pipe with a self-contained `jq` filter — do not leave a pipe to a nonexistent file.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Step-by-step process with correct Compose code (`contentDescription = null` for decorative, `mergeDescendants = true`, `semantics { heading() }`, `liveRegion`, `defaultMinSize(48.dp)`). - "Common Rationalizations" table and "Red Flags" list are concrete and 
- **What should be moved to supporting files, if applicable:** None. Do NOT create `../../references/android-cli-reference.md` as a new shared location — that needs a Stage 2 decision; the cheaper fix (point at `android-cli`) is the plan.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### android-background-work

- **Path:** `.agents/skills/android-background-work/SKILL.md` · **Category:** CAT-02 Android platform engineering · **Priority: P0** · **Batch:** Stage 4 (Batch 1) · **Complexity: S**
- **Current state and evidence:** audit findings C0 / H1 / M1 / L1 / I1 — **4 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Now** for ABW-1 (a wrong-framework instruction in a core workflow skill); later for ABW-2/ABW-3. ---.
- **Findings (traced by ID):**
  - `ABW-1` [High] Wrong DI prescription: "Inject dependencies via Hilt's `@HiltWorker` + `HiltWorkerFactory`, not service locators". HariMu has **no Hilt** — no `hilt`/`dagger` e …
    → Recommended: Replace with the repo's real pattern: constructor injection via `AppContainer` / a custom `WorkerFactory` wired in `HariMuApp.workManagerConfiguration` (as `Too …
  - `ABW-2` [Medium] Dangling skill reference: Step 5 "On-device verification (see `android-device-testing`)" — no skill named `android-device-testing` exists in `.agents/skills/`.
    → Recommended: Point at the `android-cli` skill (adb/layout/screen commands) or `android-debugging`, whichever owns on-device verification, or drop the parenthetical.
  - `ABW-3` [Low] "`dataSync` type is being phased out — use WorkManager for transfers." Unverified as a platform claim, and it sits uneasily with repo reality: the manifest itse …
    → Recommended: Either source the deprecation (Android version, docs link) or soften to "prefer WorkManager over a hand-rolled `dataSync` service; the manifest's `dataSync` ent …
  - `ABW-4` [Informational] Verified accurate against the repo (see "What works"): WorkManager dep, `ToolJobWorker`, FGS types, `POST_NOTIFICATIONS`, `work-testing` test dep.
    → Recommended: No change.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/android-background-work/SKILL.md`; supporting files per audit: - None exist (SKILL.md only). Fix is inside `SKILL.md` (ABW-1–ABW-3).. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. The replacement pattern (`AppContainer` / custom `WorkerFactory` in `HariMuApp.workManagerConfiguration`, as `ToolJobWorker` does) is verified repo fact — re-verify by reading the code in the implementing batch.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** S (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low — single-pattern replacement in one skill.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Decision table (deferrable → WorkManager, periodic ≥15 min, user-visible → FGS with type, exact alarm → `AlarmManager` + permission, UI-alive → lifecycle scope) with Play-policy reasoning. - Constraints/backoff/unique-work code, idempotency rule, expedited-w
- **What should be moved to supporting files, if applicable:** None.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### android-coil-compose

- **Path:** `.agents/skills/android-coil-compose/SKILL.md` · **Category:** CAT-02 Android platform engineering · **Priority: P0** · **Batch:** Stage 4 (Batch 1) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H2 / M1 / L2 / I1 — **6 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Now** for ACC-1/ACC-2 (every runnable example and both handoffs are broken); later for ACC-3–ACC-5. ---.
- **Findings (traced by ID):**
  - `ACC-2` [High] Handoff skills don't exist: "Handoff skills when the scope expands: `android-compose-foundations`, `android-compose-performance`" (SKILL.md and `references/patt …
    → Recommended: Retarget the handoffs to `jetpack-compose-performance` (and `compose-state-and-effects` / `compose-component-design` where apt), or drop them.
  - `ACC-3` [Medium] Version mismatch: `references/patterns.md` — "Remote URLs in Coil 3 often require an explicit network module dependency." The repo uses **Coil 2.7.0** (`gradle/ …
    → Recommended: Rewrite the note for Coil 2 (default network stack; when an OkHttp module would be needed) or mark it as Coil 3-only.
  - `ACC-4` [Low] `agents/openai.yaml` `default_prompt` is malformed template text: "Use $android-coil-compose when the request is about Use Coil in Jetpack Compose with AsyncIma …
    → Recommended: Regenerate/fix the prompt string ("Use $android-coil-compose when the request is about Coil image loading in Jetpack Compose...").
  - `ACC-5` [Low] `metadata.owners: ["@android-agent-skills/maintainers"]` is a GitHub team handle with no meaning in this repo/org (`Cukurikik`); `metadata.version: "0.1.0"` wit …
    → Recommended: Replace owner with a repo-meaningful owner or drop the field; record version policy in Stage 2.
  - `ACC-6` [Informational] Core guidance is sound and repo-relevant (see "What works"). The skill's workflow/guardrails/anti-patterns need no content change — only its examples and handof …
    → Recommended: No content change.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/android-coil-compose/SKILL.md`; supporting files per audit: - `references/scenarios.md`: all three commands reference the nonexistent fixture (ACC-1). - `references/patterns.md`: Coil 3 note (ACC-3) + handoff shortlist (ACC-2). - `scripts/run_examples.sh`: wrong fixture path + non-executable; fix or delete (A. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** Part of the shared Orbittasks pass (with `android-media-files-sharing`, P0; and `android-performance-observability`, `android-permissions-activity-results`, `android-security-best-practices`, `android-ui-states-validation`, `android-navigation-deeplinks`, P1/P2). One shared pass: replace the fixture with real HariMu surfaces, fix `scripts/run_examples.sh` (executable bit + real path) or delete it, and fix `metadata.test_targets` in the same edit. Handoff retarget depends on `jetpack-compose-performance` existing (it does) — no ordering constraint.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Re-pointing examples at `WeatherScreen`/`EarthquakeScreen` requires verifying those screens actually load images with Coil in the current app code — verify by reading the code, do not assert it from memory.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - API-choice guidance is correct: `AsyncImage` first, `rememberAsyncImagePainter` only with an explicit size strategy, `SubcomposeAsyncImage` only when slot behavior is worth the overhead; sizing/placeholder/error-state/accessibility review focus. - `reference
- **What should be moved to supporting files, if applicable:** Decision guides stay in `references/patterns.md` (Standard §1.6 good model). Do NOT move the workflow into references; the entrypoint keeps the decision.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### android-data-persistence

- **Path:** `.agents/skills/android-data-persistence/SKILL.md` · **Category:** CAT-02 Android platform engineering · **Priority: P0** · **Batch:** Stage 4 (Batch 1) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H1 / M1 / L2 / I1 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Now** for ADP-1 (the skill's central code sample prescribes a framework the project rejected); later for ADP-2–ADP-4 in the same edit. ---.
- **Findings (traced by ID):**
  - `ADP-1` [High] Hilt module as the database-provisioning pattern: Step 1 ships "@Module @InstallIn(SingletonComponent::class) object DatabaseModule { @Provides @Singleton fun p …
    → Recommended: Replace the Hilt module with the repo's real pattern (`AppDatabase.create(context)` wired in `AppContainer`, as `HariMuApp` does) and add a "no Hilt in this pro …
  - `ADP-2` [Medium] Step 4 repository sample uses `@Inject constructor` and a fictional `TaskApi` network layer — same Hilt assumption, and the app has no Retrofit/`TaskApi`-style  …
    → Recommended: Rewrite the repository sample with manual construction and the repo's real data sources (Room DAOs + `AiClient` where network is involved).
  - `ADP-3` [Low] Proto DataStore section shows a `Serializer<AppSettings>` but never states the required dependency: only `datastore-preferences` is in the version catalog; Prot …
    → Recommended: Name the required artifacts and plugin, or mark Proto DataStore as "not wired in this repo — add deps first".
  - `ADP-4` [Low] Migration test uses `MigrationTestHelper` without naming the required `androidx.room:room-testing` artifact, which is not in the version catalog or `app/build.g …
    → Recommended: Name the `room-testing` test dependency (and its version alignment with Room 2.7.0).
  - `ADP-5` [Informational] Core Room/DataStore/Paging guidance verified accurate (see "What works"); the skill's "never `fallbackToDestructiveMigration`" is compatible with the repo's dow …
    → Recommended: No change; keep the nuance note if the skill is edited for ADP-1/ADP-2.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/android-data-persistence/SKILL.md`; supporting files per audit: - None exist (SKILL.md only). Fixes are inside `SKILL.md` (ADP-1–ADP-4).. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Same Hilt-removal class as `android-background-work` — do both in the same Hilt pass so the replacement pattern (`AppDatabase.create(context)` in `AppContainer`) is written identically in both skills.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** ADP-3/ADP-4 name dependencies (`datastore` + protobuf, `room-testing`) that are NOT in the version catalog — the fix must name them as 'add deps first', never imply they are already wired.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Decision guide (Room vs DataStore Preferences vs Proto vs Paging3 vs "never SharedPreferences for new code") is correct and matches the repo's actual choices. - Room examples are idiomatic and verified compatible: `@Upsert`, `Flow` DAOs, `PagingSource`, `@Tr
- **What should be moved to supporting files, if applicable:** None. The repository sample is rewritten inline with the repo's real data sources (Room DAOs + `AiClient` where network is involved).
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### android-intent-security

- **Path:** `.agents/skills/android-intent-security/SKILL.md` · **Category:** CAT-05 Android security, privacy & compliance · **Priority: P0** · **Batch:** Stage 4 (Batch 1) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H2 / M2 / L2 / I0 — **6 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Now** for AIS-1 and AIS-2 (a crashing snippet and a forgeable validation example in a security skill are the highest-leverage fixes in this slice); later for AIS-3–AIS-6. ---.
- **Findings (traced by ID):**
  - `AIS-1` [High] Wrong API-level claim with a crashing snippet: §6 ContentProvider example calls `queryBuilder.setStrict(true)`, `setStrictColumns(true)`, `setStrictGrammar(true …
    → Recommended: Guard with `if (Build.VERSION.SDK_INT >= 30)` (or require API 30 for the strict-columns/grammar calls) and fix the comment to state the real minSdk (26) and the …
  - `AIS-2` [High] Security-theater validation example: §4 "Safe onNewIntent lifecycle verification" validates an incoming intent with `private fun validateIntent(intent: Intent): …
    → Recommended: Replace the example with real validation (origin/allowlist/signature check, or explicit "no validation possible — reject untrusted extras" guidance) and never p …
  - `AIS-3` [Medium] Frontmatter: `license: Complete terms in LICENSE.txt`, but no `LICENSE.txt` exists in the skill directory.
    → Recommended: Add the license file or remove the license line.
  - `AIS-5` [Low] Code snippets reference undefined symbols (`TargetActivity`, `ReplyReceiver`, `IMyService`, `SecureDataProvider`, `dbHelper`, `tableName`) and are not compilabl …
    → Recommended: Label each snippet as a fragment ("adapt names to your code") or provide a single complete, compilable example.
  - `AIS-6` [Low] No HariMu grounding: the skill assumes exported services/providers/partner apps, but HariMu's actual exported surface is one launcher activity plus a `harimu:// …
    → Recommended: Add an applicability note (which of these patterns have a live surface in HariMu today) and raise the prerequisite to the repo's minSdk 26.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/android-intent-security/SKILL.md`; supporting files per audit: - None exist (SKILL.md only). Fixes are inside `SKILL.md` (AIS-1–AIS-6).. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Boundary statement vs `android-permissions-security` (P2) is a later, small addition — do not block the P0 snippet fixes on it.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** AIS-2 (forgeable `VALID_PAYLOAD_MARKER` presented as 'safe'): the fix must remove the 'safe' claim, not just reword it — a validation that can be forged must never be presented as a security boundary.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Intent redirection logic (sanitize-or-reject, strip URI grant flags, allowlist `packageName` + `className`, clear `selector`) and the `IntentSanitizer` builder example are correct; the AndroidX Core requirement (1.9.0+) is satisfied by the repo's core-ktx 1.
- **What should be moved to supporting files, if applicable:** None. Snippets stay inline; label each as a fragment (AIS-5) rather than moving them to a reference file.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### android-kotlin-coroutines

- **Path:** `.agents/skills/android-kotlin-coroutines/SKILL.md` · **Category:** CAT-02 Android platform engineering · **Priority: P0** · **Batch:** Stage 4 (Batch 1) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H2 / M1 / L2 / I1 — **6 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Now** for AKC-1 and AKC-2 (a non-compiling snippet and a leaking scope in the skill's core examples); later for AKC-3–AKC-5. ---.
- **Findings (traced by ID):**
  - `AKC-1` [High] Non-compiling snippet: "Retry with exponential backoff" uses `api.fetchData().retry(3) { cause -> if (cause is IOException) { delay(1000 * (2.0.pow(retryCount)) …
    → Recommended: Rewrite with `retryWhen { cause, attempt -> if (cause is IOException && attempt < 3) { delay(...); true } else false }`.
  - `AKC-2` [High] Leaking scope in a ViewModel: "SupervisorJob for independent child failures" builds `private val scope = CoroutineScope(Dispatchers.Main + supervisorJob)` insid …
    → Recommended: Use `viewModelScope` with a `SupervisorJob` child scope that is cancelled in `onCleared()`, or use `supervisorScope { }` inside a `viewModelScope.launch`.
  - `AKC-3` [Medium] Hilt + dead references: the lifecycle example uses `hiltViewModel()` — Hilt is not used in HariMu (no Hilt dep; manual `AppContainer` DI per root skill §3). "Re …
    → Recommended: Replace `hiltViewModel()` with the repo's manual ViewModel provisioning; retarget related skills to existing ones (`compose-state-and-effects`, root skill) or d …
  - `AKC-4` [Low] `fetchUserAsync(id): Deferred<User>` returns a `Deferred` from `viewModelScope.async` — exposing a `Deferred` invites un-awaited work and unstructured concurren …
    → Recommended: Return the value via a suspend function or a `StateFlow`, and note that exposed `Deferred` must be awaited/cancelled by its owner.
  - `AKC-5` [Low] `suspend fun fetchUserFromNetwork` wraps `api.getUser(id)` in `withContext(Dispatchers.IO)` — a redundant dispatcher hop for a main-safe suspend API (Retrofit/R …
    → Recommended: Drop the `withContext` (or explain when a dispatcher switch is actually needed) and ground the example in a real repo data source.
  - `AKC-6` [Informational] `allowed-tools` uses the hyphenated spelling (9 skills use it vs 3 using `allowed_tools`); Stage 0 notes it is unverified whether any loader honors either spell …
    → Recommended: No change; Stage 2 to settle the spelling question repo-wide.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/android-kotlin-coroutines/SKILL.md`; supporting files per audit: - None exist (SKILL.md only). Fixes are inside `SKILL.md` (AKC-1–AKC-5).. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** Hilt pass for AKC-3 (`hiltViewModel()` → manual ViewModel provisioning per root skill §3). The snippet fixes (AKC-1/2) are independent of it.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** AKC-2's leaking scope is a correctness defect in a code sample agents copy — the fix must cancel in `onCleared()` or use `viewModelScope`; verify the replacement compiles conceptually against the repo's coroutines usage.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Dispatchers, `stateIn`/`SharingStarted.WhileSubscribed`, `repeatOnLifecycle`, `catch` before `collect`, `flatMapLatest` for search, cancellation via `ensureActive()` / `currentCoroutineContext().isActive`, and the anti-patterns section (GlobalScope, `runBloc
- **What should be moved to supporting files, if applicable:** None.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### android-media-files-sharing

- **Path:** `.agents/skills/android-media-files-sharing/SKILL.md` · **Category:** CAT-02 Android platform engineering · **Priority: P0** · **Batch:** Stage 4 (Batch 1) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H1 / M0 / L1 / I1 — **3 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Now** for AMF-1 (every runnable example is broken); later for AMF-2. ---.
- **Findings (traced by ID):**
  - `AMF-1` [High] All runnable examples are broken (same defect class as ACC-1): SKILL.md edge case runs `cd examples/orbittasks-xml && ./gradlew :app:testDebugUnitTest`; failure …
    → Recommended: Re-point examples at HariMu's real sharing surfaces (`FileProvider` authority, `ToolFileComponents` pickers, share-sheet flows in ToolScreen/ResultCard) with re …
  - `AMF-2` [Low] No HariMu grounding: the skill never mentions the existing FileProvider authority, `file_paths.xml`, the picker helpers, or the share flows — an agent must disc …
    → Recommended: Add a "HariMu surfaces" paragraph naming the FileProvider authority, `file_paths.xml`, and `ToolFileComponents` picker contracts.
  - `AMF-3` [Informational] Content is sound and handoffs resolve (see "What works"). The skill is a keeper once AMF-1 is fixed; it is the natural companion to `android-permissions-activit …
    → Recommended: No content change.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/android-media-files-sharing/SKILL.md`; supporting files per audit: - `references/scenarios.md`: all three commands (AMF-1). - `scripts/run_examples.sh`: prints instead of running; wrong canonical path (AMF-1). - `agents/openai.yaml`: same malformed `default_prompt` template defect as ACC-4 (Low; fix in the same pass. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** Shared Orbittasks pass — see `android-coil-compose`.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** `scripts/run_examples.sh` only echoes commands via heredoc — it must actually run something or be deleted (Standard §4.5).
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Surface-selection guide (Photo Picker → SAF contracts → FileProvider + chooser → explicit MIME/URI validation on receipt) and the "narrowest platform surface first" workflow are correct and match the root skill's §6 conventions. - Guardrails ("content:// URI
- **What should be moved to supporting files, if applicable:** None. `references/scenarios.md` keeps the scenarios; only its commands change.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### android-profiler

- **Path:** `.agents/skills/android-profiler/SKILL.md` · **Category:** CAT-04 Android testing, verification & performance · **Priority: P0** · **Batch:** Stage 4 (Batch 1) · **Complexity: L**
- **Current state and evidence:** audit findings C0 / H2 / M2 / L3 / I1 — **8 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Now** for APR-1 (the skill cannot route to any workflow until discovery works); later for APR-2–APR-6. ---.
- **Findings (traced by ID):**
  - `APR-2` [High] Fragile environment anchoring: `references/env_setup.md` says to set `$SKILL_ROOT` to "/absolute/path/to/skills/profilers/android-profiler" — a path layout that …
    → Recommended: Correct the example path to the repo layout and add a persistent anchor (e.g. resolve the skill dir from the `SKILL.md` location rather than an env var).
  - `APR-3` [Medium] Unpinned remote code execution: `perfetto_trace_recording.md` §0 downloads helper scripts from `https://raw.githubusercontent.com/google/perfetto/main/tools` vi …
    → Recommended: Pin the helper scripts to a release tag/commit and verify a checksum; document the network requirement and the fallback (use the device's own `trace_processor`  …
  - `APR-4` [Medium] Orchestrators reference a `grep_search` tool ("Use your file search tools (for example, `grep_search`)") that does not exist in this environment (Muse has shell …
    → Recommended: Replace with the actual available mechanism (`rg`/`grep` via shell, or the file-search tool of the harness).
  - `APR-5` [Low] No level-1 (`# `) heading in the entrypoint (Stage 0 structural check); 13 supporting `.md` files are not named/linked from `SKILL.md` (Stage 0) — mitigated by  …
    → Recommended: Add an H1 and a short map of the directory (recording vs analysis vs references) in the entrypoint.
  - `APR-7` [Informational] The workflow content itself is the strongest in this slice (see "What works") and the example `.pftxt` configs (7 files: app_jank, cpu_profile, java_heap_dump,  …
    → Recommended: No content change.
  - `APR-8` [Low] Frontmatter: `license: Complete terms in LICENSE.txt`, but no `LICENSE.txt` exists in the skill directory. Same defect as AGP-3/AIS-3/APS-1/ACL-7.
    → Recommended: Add the license file or remove the license line.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/android-profiler/SKILL.md`; supporting files per audit: - All workflow `.md` files under `analysis/workflows/` and `recording/workflows/`: add frontmatter with `name:` (APR-1) — or change the orchestrators instead (one or the other, not both). - `references/env_setup.md`: correct the example path (APR-2).. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** Depends on nothing. Blocks: `android-benchmark-comparison` (P2) boundary statement, which cites this skill's A/B comparison role.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** L (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Fixing discovery by frontmatter scanning is impossible (no workflow file has frontmatter) — the fix must change the mechanism, not add frontmatter to 21 files.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - `analysis/workflows/perfetto-trace-analysis/perfetto_trace_analysis.md`: symptom → triage → parallel per-candidate investigation → consolidation with evidence tags and partial suspects — a rigorous analysis protocol. - `references/perfetto/sql.md` (244 lines
- **What should be moved to supporting files, if applicable:** Add a short entrypoint map (recording vs analysis vs references) — do NOT move the 21 workflow files; the router fix is a mechanism fix (directory listing / explicit index), not a restructure.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
- **Notes:** APR-3 (`curl -O` unpinned Perfetto helpers): pin to a release tag/commit with checksum verification, or document the fallback (device `trace_processor`). Do not leave an unverified remote fetch in a P0 fix.

### android-security-hardened

- **Path:** `.agents/skills/android-security-hardened/SKILL.md` · **Category:** CAT-05 Android security, privacy & compliance · **Priority: P0** · **Batch:** Stage 4 (Batch 1) · **Complexity: L**
- **Current state and evidence:** audit findings C0 / H3 / M2 / L1 / I0 — **6 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Now** for ASH-1 and ASH-2 (dead router + false dependency claims in a security skill); ASH-3–ASH-6 in the same edit pass — the guide needs a re-vendoring decision (complete it or trim it to what exists), which is a Stage 3 call if it grows beyond link fixes. ---.
- **Findings (traced by ID):**
  - `ASH-1` [High] The router is 100% dead links: `references/android-security-ninja-quick.md` — whose stated purpose is "Full guide: [android-security.md](android-security.md) (~ …
    → Recommended: Rename the links in the quick guide to `android-security-ninja.md` (or rename the file to `android-security.md` — pick one and fix all 20+ links), restore or dr …
  - `ASH-2` [High] False dependency claims: `references/android-security-ninja.md` "Dependencies" section states "Security-related libraries available in the version catalog: `and …
    → Recommended: security-crypto\
  - `ASH-3` [High] Written for a different target: the guide repeatedly rules for **target SDK 37** ("At target SDK 37, `android:usesCleartextTraffic` defaults to `false`..."; "At …
    → Recommended: Re-scope the guide to target SDK 36 / minSdk 26, marking API-37/Android-17 items as forward-looking, or split them into a separate forward-looking note.
  - `ASH-4` [Medium] Broken sibling link in the entrypoint: SKILL.md "ProGuard/R8 ... (See [CI/CD Expert Skill](../android-ci-cd-expert/SKILL.md) for R8 configuration guidelines)" — …
    → Recommended: Point at the existing `r8-analyzer` skill (or `release-pipeline`) for R8 guidance, or drop the link.
  - `ASH-5` [Medium] The full guide is an incomplete excerpt of a larger external set: `android-security-ninja.md` links to 10+ more missing files — `dependencies.md`, `android-perm …
    → Recommended: Either vendor the missing files, or rewrite the guide's outbound links to existing repo locations / remove them.
  - `ASH-6` [Low] SKILL.md is emoji-heavy checklist prose with no workflow, no verification steps, no stop condition, and no inputs/outputs — the entrypoint doesn't tell the agen …
    → Recommended: Add a minimal workflow (inventory → prioritize by risk → implement → verify with MobSF/OWASP MSTG checks the skill already names) and a boundary line vs `androi …
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/android-security-hardened/SKILL.md`; supporting files per audit: - `references/android-security-ninja-quick.md`: all 20+ links retargeted (ASH-1). - `references/android-security-ninja.md`: dependencies section corrected (ASH-2), target-SDK re-scoping (ASH-3), 10+ dead outbound links fixed/removed (ASH-5). - `SKILL. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** Retarget target is `kotlin-android-ci` (P0, same batch — order the link fix after that skill's entrypoint is stable) and `r8-analyzer` (P2). Decision: re-vendor the missing guide files vs trim to what exists (ASH-5) — if re-vendoring grows beyond link fixes, Stage 3 escalates it to a P1-sized decision, not a silent scope expansion in Stage 4.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** L (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** ASH-2 false dependency claims are the dangerous half: an agent following them adds dependencies that are not in the version catalog. Verify every claimed library against `gradle/libs.versions.toml` + `app/build.gradle.kts` during the edit.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - The ninja guide's substance is expert-grade where it is version-agnostic: server-as-trust- boundary, Play Integrity server-decoded with `requestHash`/`nonce`, Keystore/StrongBox key placement assertions (`KeyInfo.getSecurityLevel()`, API 31+), "never cache i
- **What should be moved to supporting files, if applicable:** None in Stage 4. If the re-vendor decision is taken later, missing files go under `references/` as they exist upstream; do not invent guide content.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
- **Notes:** ASH-3: re-scope to target SDK 36 / minSdk 26; API-37/Android-17 items become explicitly forward-looking, never the default.

### android-ui-states-validation

- **Path:** `.agents/skills/android-ui-states-validation/SKILL.md` · **Category:** CAT-02 Android platform engineering · **Priority: P0** · **Batch:** Stage 4 (Batch 1) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H2 / M2 / L2 / I0 — **6 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Now** — findings 1 and 2 make the skill actively misleading (dead commands, dead handoffs); the rest are small edits in the same pass. ---.
- **Findings (traced by ID):**
  - `1` [High] All three example commands are un-runnable: `cd examples/orbittasks-compose && ./gradlew :app:connectedDebugAndroidTest`, `cd examples/orbittasks-xml && ...`, ` …
    → Recommended: Replace with HariMu screens/commands or remove the runnable examples; fix `test_targets`.
  - `2` [High] Handoff skills do not exist: SKILL.md "Handoff skills" lists `android-compose-accessibility` and `android-testing-ui`; `references/patterns.md` "Handoff Shortli …
    → Recommended: Retarget handoffs to the existing skills.
  - `3` [Medium] SKILL.md never links any of its own supporting files (`references/patterns.md`, `references/scenarios.md`, `references/official-links.md`, `scripts/run_examples …
    → Recommended: Add a references section linking them, or delete the redundant ones.
  - `4` [Medium] Scope contradiction: purpose is "Review Android UI flows ... before release" (review-only), but Workflow step 3 says "Implement the flow with explicit loading,  …
    → Recommended: Decide review vs implement and rewrite the workflow to match; drop "showcase apps".
  - `5` [Low] `references/official-links.md` duplicates the "Official References" section of SKILL.md verbatim (same 4 URLs).
    → Recommended: Keep one copy and link to it.
  - `6` [Low] Metadata `owners: ["@android-agent-skills/maintainers"]` names a group with no presence in this repo; unverified.
    → Recommended: Replace with a real owner or drop the field.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/android-ui-states-validation/SKILL.md`; supporting files per audit: - `references/scenarios.md`: same dead commands as finding 1 — fix or delete. - `scripts/run_examples.sh`: prints dead commands; fix to print real HariMu commands or delete. - `references/patterns.md`: fix handoff shortlist (finding 2); the file othe. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** Shared Orbittasks pass for its example commands; handoff retarget to `android-accessibility` + `android-testing` (taxonomy §3.2 #13).
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Findings 1–2 make the skill actively misleading today (dead commands, dead handoffs) — this is why it is P0, not P2, despite only 6 findings.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - State-matrix framing and guardrails ("Treat loading, empty, error, offline, and permission-denied states as first-class UI states"; "Do not hide navigation or permission side effects inside reusable UI components"). - Official Android doc links (UI layer, ru
- **What should be moved to supporting files, if applicable:** None.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### api-endpoint-creator

- **Path:** `.agents/skills/api-endpoint-creator/SKILL.md` · **Category:** CAT-11 Backend & API · **Priority: P0** · **Batch:** Stage 4 (Batch 1) · **Complexity: XL**
- **Current state and evidence:** audit findings C1 / H1 / M2 / L1 / I0 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Now** — the Critical finding means the skill must not be left active as-is; Stage 3 decides retire vs rewrite, but Stage 1 records it as the slice's top priority. ---.
- **Findings (traced by ID):**
  - `1` [Critical] The entire skill targets a backend stack that does not exist here: Micronaut annotations (`@Controller`, `@ExecuteOn(TaskExecutors.IO)`, `@Secured`), PostgreSQL …
    → Recommended: Quarantine, retire, or fully rewrite for the Worker backend (Stage 3 decides). Do not leave it as an active skill for this repo.
  - `2` [High] `examples.md` claims "This file has real patterns from the codebase. **Follow these patterns exactly**." False for this repo — there is no such codebase here.
    → Recommended: Remove the claim; the examples are from the upstream project, not HariMu.
  - `3` [Medium] `error-handling-guide.md` contains invalid Kotlin: `return error...` in the "Success (Right)" example. `examples.md` Pattern 3 uses `ClientError.NOT_FOUND` and  …
    → Recommended: Fix the code sample; reconcile the enum with the examples.
  - `4` [Medium] Test commands target a nonexistent module (`./gradlew :app:api-application:test --tests "{Domain}ControllerTest"`), and fixtures `AbstractControllerTest`, `Retr …
    → Recommended: Remove or rewrite for the actual test setup (`backend/ai-gateway/test/gateway.test.ts`, vitest).
  - `5` [Low] SKILL.md never links two of its three supporting files (`error-handling-guide.md`, `examples.md`); only `testing-patterns.md` is referenced once.
    → Recommended: Link all supporting files or delete the unlinked ones.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/api-endpoint-creator/SKILL.md`; supporting files per audit: - `examples.md`, `error-handling-guide.md`, `testing-patterns.md`: all three are upstream-project documents; they need the same quarantine/rewrite decision as the entrypoint (findings 1–4).. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** DECISION D-API (Stage 4 gate, before any edit): quarantine vs retire vs full rewrite to the real backend (`backend/ai-gateway`, plain TypeScript Cloudflare Worker). No other skill depends on this skill, so the decision is self-contained. If retired: also update `skills-lock.json` (remove its entry) and the Stage 9 catalogue — NOT in Stage 4, record as follow-up.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** XL (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Highest risk in the program: a rewrite that keeps any Micronaut claim re-creates the Critical finding; a silent delete without the quarantine/retire decision hides a live trap. Mitigate: Stage 4 implements ONLY the decided outcome, with the decision recorded in the Stage 4 report and CHANGELOG.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Internal consistency of the layered pattern and its checklists (thin controllers, Either returns, transaction wrapping, auth/404/pagination/soft-delete test coverage). - Nothing in it is usable as-is for HariMu; preserve only as a record of the upstream patt
- **What should be moved to supporting files, if applicable:** If rewritten: the Micronaut/PostgreSQL/Exposed/Arrow material is deleted, not moved — it describes a backend that does not exist, so there is no supporting file that could hold it truthfully. If quarantined: no new files; a banner only.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
- **Notes:** Minimum Stage 4 outcome if the rewrite decision is not yet taken: a quarantine banner at the top of SKILL.md stating the skill targets a backend that does not exist and MUST NOT be followed for HariMu work, plus removal of the skill from any index that lists it as usable. The full rewrite (if chosen) is XL and may spill into Stage 5 — the plan does not pretend it fits in one small batch.

### cloudflare-worker-dev

- **Path:** `.agents/skills/cloudflare-worker-dev/SKILL.md` · **Category:** CAT-12 Cloudflare edge platform · **Priority: P0** · **Batch:** Stage 4 (Batch 1) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H3 / M3 / L1 / I0 — **7 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Now** for findings 1–4 (wrong limit, broken code, broken links — all small, all safety-relevant). ---.
- **Findings (traced by ID):**
  - `1` [High] "References" section points to `/references/kv-patterns.md`, `durable-objects.md`, `debugging.md` — the skill has no `references/` directory at all; all three l …
    → Recommended: Create the files or remove the section.
  - `2` [High] Wrong limit: "Workers \
    → Recommended: Request handling, API logic \
  - `3` [High] Code bug in the Geohash caching example: `env.ctx.waitUntil(...)` — but the function signature is `getMeetingsWithCache(lat, lng, radius, env: Env)` and `Env` h …
    → Recommended: Pass `ctx` in and call `ctx.waitUntil(...)`.
  - `4` [Medium] Rate-limit usage example calls `json({ error: 'Rate limit exceeded' }, 429, { 'X-RateLimit-Remaining': '0', ... })`, but the skill's own `json()` helper is defi …
    → Recommended: Fix the helper to accept headers or fix the call site.
  - `5` [Medium] Frontmatter `metadata.pairs-with` names 4 skills, none of which exist in the repo: `devops-automator`, `caching-strategies`, `modern-auth-2026`, `api-architect` …
    → Recommended: Remove or retarget to existing skills.
  - `6` [Medium] CORS template defaults to `'Access-Control-Allow-Origin': '*'` ("Or specific origin"). The repo's own gateway restricts origin via `ALLOWED_ORIGIN` and Bearer a …
    → Recommended: Default to a specific origin with `*` as the explicitly-marked public-API exception.
  - `7` [Low] `import Geohash from 'latlon-geohash'` and `Meeting`/`fetchMeetings` are undefined in the example; `latlon-geohash` is not a dependency of `backend/ai-gateway`. …
    → Recommended: Declare the import/dependency or simplify the example; prefer the space-form commands.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/cloudflare-worker-dev/SKILL.md`; supporting files per audit: - `.claude-plugin/plugin.json`: read (4 lines, valid JSON stub); no change. - Create or remove the three referenced files (finding 1).. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Its fix is self-contained; `cloudflare-security-hardening` (P1) and `wrangler-coder` (P0) are neighbours, not dependencies.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** The 50 ms vs 10 ms free-tier CPU limit is a factual claim — verify against official Cloudflare docs at implementation time and cite the source; do not swap one unverified number for another.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Anti-patterns section (waitUntil for KV writes, CORS preflight, secrets out of wrangler.toml, KV eventual consistency, AbortController timeouts) — all correct and repo-relevant. - Durable Objects WebSocket example and the deployment/debugging command referen
- **What should be moved to supporting files, if applicable:** Create the missing `references/kv-patterns.md`, `references/durable-objects.md`, `references/debugging.md` OR remove the References section — the plan does not prescribe which; the implementing batch chooses and records it. Do not create empty stub files.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### investigation-mode

- **Path:** `.agents/skills/investigation-mode/SKILL.md` · **Category:** CAT-08 Debugging & engineering method · **Priority: P0** · **Batch:** Stage 4 (Batch 1) · **Complexity: S**
- **Current state and evidence:** audit findings C0 / H1 / M1 / L2 / I1 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: now** — the required-sub-skill references make the workflow unexecutable; this is a one-edit fix (retarget to `systematic-debugging` or vendor the sub-skills). ---.
- **Findings (traced by ID):**
  - `1` [High] Steps 4 and 6 name REQUIRED sub-skills that do not exist: "REQUIRED SUB-SKILL: Use `root-cause-tracing` for systematic isolation techniques", "Use `uncertainty- …
    → Recommended: Either create/vendor the three sub-skills, or rewrite steps 4/6 to inline the techniques (or point at the existing `systematic-debugging` skill, which covers ro …
  - `2` [Medium] Step 3 "Dispatch a research subagent to execute web fetch … and return a cited Context Package" and step 4 "Sequential-thinking" name capabilities/tools that do …
    → Recommended: Replace with instructions executable here (e.g. use the repo's own log-reading + web search) or define the capabilities.
  - `3` [Low] Trigger "2+ consecutive failures" is undefined in scope: same command? same feature? same session? Two failures in unrelated areas would spuriously trigger inve …
    → Recommended: Define "consecutive" (same feature/approach, same session).
  - `4` [Low] No exit/stop condition beyond "resume only after selecting a plan and (when applicable) verifying it with a small test" — no definition of what counts as verifi …
    → Recommended: Add a resume criterion and a timebox/escalation rule.
  - `5` [Informational] Overlaps `systematic-debugging` (root-cause workflow, condition-based waiting, find-polluter script) — noted for Stage 3, not decided here.
    → Recommended: None in Stage 1.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/investigation-mode/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** Retarget depends on `systematic-debugging` (P2) — the file `root-cause-tracing.md` already exists there and is already linked from that skill (`SKILL.md:112,281`); the P0 edit only changes the reference, it does not depend on the P2 edit happening first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** S (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Changing a hard `Requires` to a `Hands off to` changes the workflow's semantics — state the new trigger explicitly so the skill remains executable.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None. Do NOT vendor the three missing sub-skills as new skills — retarget/inline instead (taxonomy §3.2 #7–#8).
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### kotlin-android-ci

- **Path:** `.agents/skills/kotlin-android-ci/SKILL.md` · **Category:** CAT-07 Build, CI & release · **Priority: P0** · **Batch:** Stage 4 (Batch 1) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H2 / M1 / L1 / I1 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: now** — this skill describes the repo's own CI and gets it wrong; highest priority in the slice alongside `investigation-mode`. ---.
- **Findings (traced by ID):**
  - `1` [High] SKILL.md never links `references/android-ci-cd-ninja.md` (grep for `android-ci-cd-ninja` or `references/` in SKILL.md → empty), and that reference links 7 times …
    → Recommended: Link the reference from SKILL.md and either create the 7 missing files or remove/repair those links.
  - `2` [High] The §1 baseline workflow does not describe this repo: file `.github/workflows/ci.yml` does not exist (actual workflows are `android-ci.yml`, `android-unit-tests …
    → Recommended: Rewrite §1/§7/§8 against the actual workflows and build files; mark detekt/Paparazzi/Play Publisher/Firebase steps as "only if configured".
  - `3` [Medium] §5 Play Publisher (`com.github.triplet.play` `3.11.0`) and §6 Firebase App Distribution (`5.0.0`) describe plugins the repo does not use (no mention in any buil …
    → Recommended: Label both sections optional with an "install first" precondition.
  - `4` [Low] Checklist: "Instrumented tests run on a matrix (API 28 + 34) weekly or on release branches" — contradicts the repo's single-API emulator job (`android-ci.yml` i …
    → Recommended: Align the checklist with the actual instrumented job or mark it aspirational.
  - `5` [Informational] No failure-recovery section (what to do when the cache is poisoned, a run is cancelled, or the emulator fails to boot).
    → Recommended: Add a short troubleshooting table.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/kotlin-android-ci/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** Depends on the real CI files (`.github/workflows/android-ci.yml`, `android-unit-tests.yml`) as the source of truth — read them in the implementing batch; do not copy the old skill text. Blocks: `android-security-hardened` ASH-4 retarget and `android-e2e-verification` (P1) CI references.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** The skill describes the repo's own CI and gets it wrong (Java 17 vs 21, phantom `ci.yml`, `./gradlew detekt` with no detekt plugin, `verifyPaparazziDebug` with no Paparazzi). Every claim must be re-checked against the workflows; do not fix by deleting the CI section — the skill's purpose is CI guidance.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### media3-inspector-metadata-thumbnails

- **Path:** `.agents/skills/media3-inspector-metadata-thumbnails/SKILL.md` · **Category:** CAT-06 Media, on-device AI & ads · **Priority: P0** · **Batch:** Stage 4 (Batch 1) · **Complexity: S**
- **Current state and evidence:** audit findings C0 / H2 / M1 / L0 / I1 — **4 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: now** — the version-pin conflict is a live trap for the repo's actual Media3 version. ---.
- **Findings (traced by ID):**
  - `1` [High] Version-pin conflict: "Pin Media3 to `1.10.1` through the version catalog" and `target_media3_version: "1.10.1"`, but the repo pins Media3 `1.6.1` (`gradle/libs …
    → Recommended: Either upgrade the repo to Media3 1.10.1 (a dependency decision, out of Stage 1 scope — flag for Stage 3) or version-gate the skill (1.6.1 path vs 1.10.1 path). …
  - `2` [High] First rule: "Start with `streaming-media-architecture` for ownership, KMP split, preload window, and telemetry." No `streaming-media-architecture` skill exists  …
    → Recommended: Remove/replace the prerequisite with the existing Media3 skills or inline the minimum ownership guidance.
  - `3` [Medium] 47-line thin entrypoint: rules only, no workflow (no inputs, sequence, decision points, outputs, validation, or failure handling), no example beyond a TOML snip …
    → Recommended: Add a minimal workflow (inspect → extract → verify → close) and an H1.
  - `4` [Informational] `metadata.last_reviewed: "2026-07-23"` and `version: "1.2"` are present — good; but the 1.10.1 pin postdates the review date with no note on what changed. Exter …
    → Recommended: Verify the 1.10 API claims in Stage 8.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/media3-inspector-metadata-thumbnails/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** Shared Media3 pin pass with the other three `media3-*` skills (one pass, same change: `1.10.1` → `1.6.1` per `gradle/libs.versions.toml:13`, plus the rule 'pin via `libs.versions.toml`, do not hard-code'). No other dependency.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** S (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** A pin change without re-checking the API guidance against 1.6.1 would leave correct pins next to wrong API advice. The pass must re-check the cited APIs against 1.6.1.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — compact/rules-only shape (Standard §2, shape B) is kept; do NOT grow these into full-workflow skills in Stage 4. Workflow/verification/failure-handling gaps are recorded for Stage 6 (P2), not fixed here.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### media3-test-utils-robolectric

- **Path:** `.agents/skills/media3-test-utils-robolectric/SKILL.md` · **Category:** CAT-04 Android testing, verification & performance · **Priority: P0** · **Batch:** Stage 4 (Batch 1) · **Complexity: S**
- **Current state and evidence:** audit findings C0 / H2 / M1 / L1 / I1 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: now** — same live version-pin trap as the inspector skill; fix together. ---.
- **Findings (traced by ID):**
  - `1` [High] Version-pin conflict (same as the inspector skill): "Pin Media3 to `1.10.1` through the version catalog" / `target_media3_version: "1.10.1"` vs the repo's Media …
    → Recommended: Version-gate the skill or align with the repo's Media3 upgrade decision (Stage 3); do not leave a MUST pin that contradicts the catalog.
  - `2` [High] "Related" lists `media3-lifecycle-state`, `media3-background-playback-service`, `media3-analytics-telemetry` — none of the three exists in the repo. All cross-s …
    → Recommended: Remove/replace with the existing Media3 skills (`media3-inspector-metadata-thumbnails`, `media3-transformer-editing`).
  - `3` [Medium] No example test and no workflow: the only code is a 2-line Truth assertion (`assertThat(viewState.isPlaying).isFalse()`). No Robolectric configuration, no fake- …
    → Recommended: Add one minimal fake-player + Robolectric test example using the repo's actual test setup (Robolectric 4.16.1, `test/` source set).
  - `4` [Low] No level-1 (`# `) heading in the entrypoint (Stage 0 structural check).
    → Recommended: Add an H1.
  - `5` [Informational] Metadata present (`version: "1.0"`, `target_media3_version: "1.10.1"`, `last_reviewed: "2026-05-24"` — the oldest review date in the slice).
    → Recommended: Refresh the review date when the version decision is made.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/media3-test-utils-robolectric/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** Shared Media3 pin pass (see inspector skill).
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** S (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Same pin/API re-check risk as the inspector skill.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — shape B kept; workflow/verification gaps are P2, not Stage 4.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### media3-transformer-editing

- **Path:** `.agents/skills/media3-transformer-editing/SKILL.md` · **Category:** CAT-06 Media, on-device AI & ads · **Priority: P0** · **Batch:** Stage 4 (Batch 1) · **Complexity: S**
- **Current state and evidence:** audit findings C0 / H2 / M2 / L0 / I1 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: now.** D-01/D-02 are incorrect claims about this repo that will mislead the next agent that loads the skill; the fix is a few lines. D-03/D-04 can ride along. ---.
- **Findings (traced by ID):**
  - `D-01` [High] Pins Media3 to `1.10.1` ("Pin Media3 to `1.10.1` through the version catalog", "target_media3_version: 1.10.1", `last_reviewed: 2026-05-24`). The repo pins `med …
    → Recommended: Change the pin to the repo's catalog version (`1.6.1`) and make the rule "pin via `libs.versions.toml`, do not hard-code"; re-check API guidance against 1.6.1.
  - `D-02` [High] "Keep Transformer code in Android source sets; expose KMP-safe job state upward." The repo is not KMP: no `commonMain`, no multiplatform plugin in `settings.gra …
    → Recommended: Delete the KMP clause; replace with the repo's real layering (e.g. engine in `core/media`, state to Compose UI).
  - `D-03` [Medium] Related links name `media3-workmanager-offline-ops`, which does not exist under `.agents/skills/`. (Sibling `media3-video-effects-lottie-muxer` also links a mis …
    → Recommended: Remove the dead link, or create the skill if the workflow is genuinely needed (Stage 3/7 decision).
  - `D-04` [Medium] No workflow: no inputs, no ordered steps, no decision rule for choosing trim vs transcode vs composition, no verification (how to confirm the export is valid),  …
    → Recommended: Add a minimal ordered workflow (pick input → check codec/container → build `Transformer`/`EditedMediaItem` → run off-UI-thread → verify output → clean up) with  …
  - `D-05` [Informational] No level-1 (`# `) heading in the entrypoint (Stage 0 structural note); frontmatter `last_reviewed: 2026-05-24` is ~6 months old and the version it reviewed is n …
    → Recommended: Add an H1; refresh `last_reviewed` when the pin is fixed.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/media3-transformer-editing/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** Shared Media3 pin pass (see inspector skill).
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** S (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Same pin/API re-check risk as the inspector skill. D-01/D-02 are incorrect claims about this repo — fix the claims, not just the number.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — shape B kept; workflow/verification gaps are P2, not Stage 4.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### media3-video-effects-lottie-muxer

- **Path:** `.agents/skills/media3-video-effects-lottie-muxer/SKILL.md` · **Category:** CAT-06 Media, on-device AI & ads · **Priority: P0** · **Batch:** Stage 4 (Batch 1) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H2 / M3 / L0 / I1 — **6 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: now.** D-06/D-07 are incorrect dependency claims; same small fix as D-01. D-08 is a scoping decision for Stage 3 (keep as future-use vs. retire). ---.
- **Findings (traced by ID):**
  - `D-06` [High] Pins Media3 `1.10.1` (frontmatter `target_media3_version: "1.10.1"`, rule "Pin Media3 to `1.10.1`"); repo is `1.6.1` (`gradle/libs.versions.toml:13`).
    → Recommended: Same fix as D-01: pin to the catalog version.
  - `D-07` [High] Example TOML adds `media3-effect-lottie` and `media3-muxer` with `version.ref = "media3"`. Neither module exists in `gradle/libs.versions.toml` (catalog has onl …
    → Recommended: Either add the two modules to the catalog first (repo change, outside this audit's scope) and say so, or mark the example as "add to catalog, then depend" and v …
  - `D-08` [Medium] The skill's core topic is Lottie effects, but no Lottie dependency exists in the repo (grep for `lottie` across `app/src/main`, `gradle/libs.versions.toml`, `ap …
    → Recommended: Scope-note the skill as aspirational/future-use, or add the Lottie dependency decision to Stage 3; do not present Lottie as an existing capability.
  - `D-09` [Medium] Related links name `media3-video-playback`, which does not exist under `.agents/skills/`.
    → Recommended: Remove or create (Stage 3/7).
  - `D-10` [Medium] No workflow: no effect-selection decision rule (which effect for which job), no steps to build/validate an effect pipeline, no verification that preview matches …
    → Recommended: Add a short ordered workflow and a preview-vs-export validation step.
  - `D-11` [Informational] No level-1 heading (Stage 0); `last_reviewed: 2026-05-24` predates the repo's Media3 version reality.
    → Recommended: Add H1; refresh review date with the pin fix.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/media3-video-effects-lottie-muxer/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** Shared Media3 pin pass (see inspector skill). D-08 scope decision (keep as future-use vs retire) is a Stage 4 decision recorded in the batch report — the pin fix does not wait for it.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Same pin/API re-check risk as the inspector skill.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — shape B kept.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### wrangler-coder

- **Path:** `.agents/skills/wrangler-coder/SKILL.md` · **Category:** CAT-12 Cloudflare edge platform · **Priority: P0** · **Batch:** Stage 4 (Batch 1) · **Complexity: S**
- **Current state and evidence:** audit findings C0 / H1 / M2 / L2 / I1 — **6 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: now for D-87** (teaching a deprecated command as step one is the kind of defect that compounds — every new Worker started from this skill starts wrong); **later for D-88/D-89**. ---.
- **Findings (traced by ID):**
  - `D-87` [High] "Project Initialization" teaches deprecated scaffolding first: `wrangler init my-worker`, `wrangler init my-worker --template cloudflare/worker-template`, `wran …
    → Recommended: Replace the section with `npm create cloudflare@latest` (and note `wrangler init` as deprecated); keep `wrangler dev/deploy` etc.
  - `D-88` [Medium] No retrieval discipline. The skill presents static commands and configs from memory (in contrast to the `wrangler` skill's "Prefer retrieval over pre-training…  …
    → Recommended: Add the `wrangler` skill's retrieval rule (check installed `wrangler --help` / `config-schema.json` and current docs before writing commands), and bump example  …
  - `D-89` [Medium] `references/workers-ai.md` example uses `@cf/meta/llama-2-7b-chat-int8` (text), `@cf/stabilityai/stable-diffusion-xl-base-1.0`, `@cf/baai/bge-base-en-v1.5`. The …
    → Recommended: Re-verify the example models against the current Workers AI catalog and align with the gateway's models, or mark the file as illustrative with a "check current  …
  - `D-90` [Low] Frontmatter `allowed-tools: Read Write Edit Grep Glob Bash` is a space-separated string — the third distinct shape in the repo (YAML list vs comma-separated str …
    → Recommended: Normalise to the repo's dominant shape when Stage 2 settles the metadata convention.
  - `D-91` [Low] `wrangler deploy --name my-custom-worker` (Deployment section) — the `--name` flag for `deploy` was not verified against installed Wrangler help in this audit ( …
    → Recommended: Confirm with `wrangler deploy --help` on next touch; remove or correct if the flag doesn't exist.
  - `D-92` [Informational] Extensive overlap with the `wrangler` skill: same commands (`dev`, `deploy`, `tail`, `secret`, `versions`), same topics (envs, secrets, KV/D1/R2, Pages, rollbac …
    → Recommended: Stage 3: define the boundary (or merge the example library into the retrieval-first skill). Do not decide here.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/wrangler-coder/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Boundary vs `wrangler` (P3) is stated in the same edit — one sentence, no dependency on the P3 batch.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** S (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Every new Worker started from this skill currently starts wrong (deprecated `wrangler init` as step one). The replacement (`npm create cloudflare@latest`) must be verified as the current Cloudflare-recommended scaffolding at implementation time.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).

## 3. P1 — Essential usability / major completeness (Stage 5, Batch 2)

P1 is the Stage 5 batch. Every P1 skill either needs a decision before its main edit (see §9 gates D-TEST, D-MAESTRO, D-AUTO, D-KMP, D-HONO, D-LAYOUT) or has High findings that make it unusable/unreliable without a substantial rewrite of a section. The `skills-lock.json` completion (§7) is also P1 and is implemented in this batch. Small P1 fixes that do not depend on a decision (e.g. one-line dead-link retargets inside a P1 skill) may be pulled forward into the Stage 4 dead-link pass — the Implementation Order (§3.4) lists them explicitly; the skill's main work stays in Stage 5.

### agp-9-upgrade

- **Path:** `.agents/skills/agp-9-upgrade/SKILL.md` · **Category:** CAT-07 Build, CI & release · **Priority: P1** · **Batch:** Stage 5 (Batch 2) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H2 / M1 / L2 / I1 — **6 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Later.** The migration is done, so nobody should run this skill against HariMu today; the broken links (AGP-1) and the KSP-floor conflict (AGP-2) matter the moment the skill is reused for another project or a future AGP major bump. Fix before any reuse. ---.
- **Findings (traced by ID):**
  - `AGP-1` [High] Broken references to the skill's core content: `references/android/build/releases/agp-9-0-0-release-notes.md` linked 3× ("Migration guide", Step 3) and `referen …
    → Recommended: Restore the two missing reference files from the upstream Google skill, or rewrite Steps 2–3 to link the official online release notes and inline the key breaki …
  - `AGP-2` [High] Skill is post-migration for this repo with no "already migrated" guard. Repo is already AGP 9.1.1 (`gradle/libs.versions.toml: agp = "9.1.1"`), uses KSP (not ka …
    → Recommended: Add a precondition: check the current AGP version first; if already ≥ 9, stop (or verify only). Correct or source the KSP floor, and scope the Hilt/Paparazzi st …
  - `AGP-3` [Medium] Frontmatter: `license: Complete terms in LICENSE.txt`, but no `LICENSE.txt` exists in the skill directory. Same defect in 4 other skills in this slice (S06, S11 …
    → Recommended: Add the license file or remove the license line.
  - `AGP-4` [Low] No level-1 (`# `) heading in the entrypoint (Stage 0 structural check); verification steps use `./gradlew help` / `./gradlew build --dry-run`, but the repo has  …
    → Recommended: Add an H1; use `gradle` (or note the wrapper-less setup) in verification commands.
  - `AGP-5` [Low] Guideline "Never write or run python scripts" is a blanket ban with no rationale, and it conflicts with established repo practice (Python is used for CI log/XML …
    → Recommended: Scope or delete the ban; if it comes from upstream, say so and note the local exception.
  - `AGP-6` [Informational] `references/recipes.md`: "DO NOT search the web for examples ... Use the gradle-recipes repository examples only." A deliberate upstream constraint; it limits t …
    → Recommended: No change unless the constraint is found to block real work.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/agp-9-upgrade/SKILL.md`; supporting files per audit: - Restore or replace the 2 missing reference files (AGP-1); add `LICENSE.txt` or drop the license line (AGP-3). Surviving references need no change.. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None — the skill is post-migration for this repo; the guard ('if already ≥ 9, stop') makes it safe to keep. Restore-vs-rewrite for AGP-1 is decided in the batch (restore from upstream Google skill, or rewrite Steps 2–3 to official online release notes).
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** AGP-5's 'Never write or run python scripts' ban conflicts with established repo practice (Python for CI log/XML analysis) — scope or delete it, and say if it comes from upstream.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - `references/ksp-kapt.md` (kapt→KSP check via `META-INF/services/...SymbolProcessorProvider`, legacy-kapt fallback), `references/buildconfig.md` (incl. the quoted-String `BuildConfigField` trap), `references/recipes.md` (AGP 9.0/9.1/9.2 branch table), `refere
- **What should be moved to supporting files, if applicable:** None.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### android-cli

- **Path:** `.agents/skills/android-cli/SKILL.md` · **Category:** CAT-02 Android platform engineering · **Priority: P1** · **Batch:** Stage 5 (Batch 2) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M3 / L3 / I1 — **7 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Later** for ACL-1/ACL-2 (availability + install safety must be settled before the skill is relied on); ACL-3 is a trivial fix that can ride along with any edit. ---.
- **Findings (traced by ID):**
  - `ACL-1` [Medium] Unverified premise: the `android` CLI is not installed in this environment (`which android` → nothing) and no evidence was found that the install URLs work or t …
    → Recommended: Add a precondition probe (`android --version`, install path) with an explicit fallback (plain `adb` + Android Studio) when the CLI is absent; verify the install …
  - `ACL-2` [Medium] Installation instructs piped remote-script execution on all four platforms, e.g. "Linux x86-64: curl -fsSL https://dl.google.com/android/cli/latest/linux_x86_64 …
    → Recommended: bash" — no checksum, signature, or hash verification. This contradicts the staged prompt's security rule (no untrusted remote scripts) and the root skill's veri …
  - `ACL-3` [Medium] Placeholder in the required output template: the journey summary example contains "- **Screenshot**: [switch_2_screenshot.png](path/to/screenshot)" — a literal  …
    → Recommended: Replace with a real example path pattern (e.g. the actual screenshot file from the run) and a rule that the link must resolve to a file the agent created.
  - `ACL-4` [Low] `android skills` ("Manages Android CLI skills... install, remove, list, search") manages the CLI's own skill store, but the skill never explains its relationshi …
    → Recommended: Add one paragraph: the repo's skills live in `.agents/skills/`; the CLI store is separate; prefer the local copy when both exist.
  - `ACL-5` [Low] "**IMPORTANT**: Always *VISUALLY* examine the PNG image returned from any `android screen` command BEFORE doing anything else." In headless/subagent contexts th …
    → Recommended: Add the fallback: if the image cannot be viewed, use `android layout --pretty` as the source of truth and say so.
  - `ACL-6` [Informational] The skill is internally consistent and its help dump matches the commands other skills cite (`layout`, `screen`, `studio render-compose-preview`, `preview`, `pr …
    → Recommended: No change.
  - `ACL-7` [Low] Frontmatter: `license: Complete terms in LICENSE.txt`, but no `LICENSE.txt` exists in the skill directory. Same defect as AGP-3/AIS-3/APS-1/APR-8.
    → Recommended: Add the license file or remove the license line.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/android-cli/SKILL.md`; supporting files per audit: - None exist (SKILL.md only). Fixes are inside `SKILL.md` (ACL-2, ACL-3, ACL-4, ACL-5) plus an availability check (ACL-1).. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** 
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** 
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - The `android help` dump is complete and internally consistent (all subcommands documented with options); `layout` JSON schema, `screen capture --annotate` + `screen resolve` flow, and `adb shell input` rules (focus before text, `%s` for spaces, slow swipes) 
- **What should be moved to supporting files, if applicable:** 
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### android-e2e-verification

- **Path:** `.agents/skills/android-e2e-verification/SKILL.md` · **Category:** CAT-04 Android testing, verification & performance · **Priority: P1** · **Batch:** Stage 5 (Batch 2) · **Complexity: L**
- **Current state and evidence:** audit findings C0 / H2 / M2 / L1 / I0 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Later** — this is an adoption decision, not a typo fix. Until Maestro adoption is decided, the skill should be marked as a proposal (or re-scoped); the dangling references (E2E-2) should be cleaned up whenever the skill is next touched. ---.
- **Findings (traced by ID):**
  - `E2E-1` [High] No Maestro anywhere: no `.maestro/` directory, no Maestro step in either workflow, no Maestro dependency. CI's emulator job (`.github/workflows/android-ci.yml:1 …
    → Recommended: Either adopt Maestro (add install step + `.maestro/` flows + CI job) as a deliberate decision, or re-scope the skill to the E2E tooling that does exist (Compose …
  - `E2E-2` [High] Five referenced skills don't exist: "see `incremental-implementation`", "see `spec-driven-development`", "see `shipping-and-launch`", "see `test-driven-developm …
    → Recommended: Remove the dangling references or vendor/point at the real local equivalents (`writing-plans`, `android-testing`, `release-pipeline`, `kotlin-android-ci` — whic …
  - `E2E-3` [Medium] Example flow uses `appId: com.example.tasks`; HariMu's real applicationId is `com.harimu.app` (`app/build.gradle.kts:15`). The skill never grounds any example i …
    → Recommended: Use `com.harimu.app` and a real HariMu journey (e.g. create-task equivalent in the actual catalog/home flow) in the example.
  - `E2E-4` [Medium] Install via piped remote script (`curl -fsSL "https://get.maestro.mobile.dev" \
    → Recommended: bash`) with no verification; `MAESTRO_VERSION=2.6.1` currency is unverified; `maestro cloud` (paid hosted devices) is mentioned with no cost/account note.
  - `E2E-5` [Low] "Maestro ... works on release builds" — release-build E2E presumes a signed release APK; the repo's release signing state (CI generates a debug keystore at `and …
    → Recommended: State the release-signing prerequisite explicitly, or scope the skill to debug builds until release signing is documented.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/android-e2e-verification/SKILL.md`; supporting files per audit: - None exist (SKILL.md only). The fix is a scoping decision (E2E-1) plus reference cleanup (E2E-2) inside `SKILL.md`.. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** DECISION D-MAESTRO (Stage 5 gate): adopt Maestro (install step + `.maestro/` flows + CI job — note: adding a CI job / `.maestro/` directory is an app-repo change outside skill docs and needs explicit owner approval per the Operating Contract) OR re-scope to existing E2E tooling (Compose/Espresso instrumented tests + `android screen`/`layout` verification) and mark Maestro as a proposal. The dangling-reference cleanup (E2E-2) does not wait for the decision.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** L (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Adopting Maestro is a tooling adoption, not a text edit — do not let the skill edit pretend Maestro exists if it is not adopted.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - The implement → run → assert loop, "write the flow from acceptance criteria before implementing", `clearState: true`, `retry` blocks instead of sleeps, deterministic selectors first with `assertWithAI` only as escape hatch — all sound E2E discipline. - Hones
- **What should be moved to supporting files, if applicable:** None.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### android-navigation-deeplinks

- **Path:** `.agents/skills/android-navigation-deeplinks/SKILL.md` · **Category:** CAT-02 Android platform engineering · **Priority: P1** · **Batch:** Stage 5 (Batch 2) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H1 / M2 / L1 / I0 — **4 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Later.** The workflow is generic-but-sound and nothing here will break a build; the HariMu grounding (AND-1) is the real work and belongs with a navigation-focused edit, not an emergency fix. ---.
- **Findings (traced by ID):**
  - `AND-1` [High] Fictional examples, no HariMu grounding: "Remediation Examples" use `sealed interface OrbitRoute { data object Board; data class Task(val taskId: String) }` — a …
    → Recommended: Rewrite examples against HariMu's real routes and the `harimu://oauth` deep link (including its OAuth/PKCE validation requirements); delete or re-point the Orbi …
  - `AND-2` [Medium] Handoff `android-testing-ui` doesn't exist; `android-permissions-activity-results` exists. Same dead-handoff defect as ACC-2.
    → Recommended: Retarget to an existing skill (`android-ui-states-validation`, `android-testing`) or drop it.
  - `AND-3` [Medium] Unsafe deep-link example: "Parse deep-link arguments in one place" does `val taskId = intent?.data?.getQueryParameter("taskId"); require(!taskId.isNullOrBlank() …
    → Recommended: Parse defensively (null-safe + validated + error/empty state, never `require` on untrusted input); add a note that deep-link input is untrusted (cf. `android-in …
  - `AND-4` [Low] `scripts/run_examples.sh` only echoes commands (same template defect as AMF-1) and claims the wrong canonical path.
    → Recommended: Make it run something real or delete it.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/android-navigation-deeplinks/SKILL.md`; supporting files per audit: - `references/scenarios.md`: all three commands (AND-1). - `references/patterns.md`: handoff shortlist (AND-2). - `scripts/run_examples.sh`: echo-only script (AND-4). - `agents/openai.yaml`: malformed `default_prompt` template defect (same as ACC-4).. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Workflow (confirm journey → identify owning screens/destinations/state holders → implement with loading/success/empty/error states → validate back-stack/config-change/accessibility) and guardrails ("do not hide navigation or permission side effects inside re
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### android-performance-observability

- **Path:** `.agents/skills/android-performance-observability/SKILL.md` · **Category:** CAT-04 Android testing, verification & performance · **Priority: P1** · **Batch:** Stage 5 (Batch 2) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H1 / M2 / L1 / I0 — **4 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Later.** The measurement discipline is sound; the repo-wiring gap (APO-1) is real work (benchmark module / Baseline Profile setup) and should be scheduled as such, not patched with wording alone. ---.
- **Findings (traced by ID):**
  - `APO-1` [High] Core tools are aspirational, not present: no macrobenchmark module, no baseline-profile setup, no `profileable`/JankStats/Perfetto wiring in the app (grep for ` …
    → Recommended: macrobenchmark\
  - `APO-2` [Medium] Examples reference the nonexistent fixture: edge case runs `cd examples/orbittasks-compose && ./gradlew :app:assembleDebug`; `scripts/run_examples.sh` echoes a  …
    → Recommended: Re-point at real repo commands (e.g. `gradle :app:assembleDebug`, the `rg` audit command) and delete or fix the script.
  - `APO-3` [Medium] Handoffs `android-compose-performance` and `android-ci-cd-release-playstore` don't exist (nearest: `jetpack-compose-performance`, `release-pipeline`). Same dead …
    → Recommended: Retarget to existing skills.
  - `APO-4` [Low] Overlaps `android-profiler` (Perfetto/System Tracing — which has the actual tooling, incl. a bundled `trace_processor`) and `android-benchmark-comparison` (A/B  …
    → Recommended: Add boundary lines (this skill = measurement strategy/ladder; `android-profiler` = trace execution/analysis). Stage 3 to decide wording.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/android-performance-observability/SKILL.md`; supporting files per audit: - `references/scenarios.md`: edge-case + failure-recovery commands (APO-2). - `references/patterns.md`: handoff shortlist (APO-3). - `scripts/run_examples.sh`: echo-only, shuffled broken commands (APO-2). - `agents/openai.yaml`: malformed `default_pr. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - The measurement ladder in `references/patterns.md` (Macrobenchmark → Baseline Profiles → Perfetto/System Tracing → JankStats/FrameMetrics → Play Vitals) and the workflow's "change one thing at a time, then compare before and after" discipline are correct. - 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### android-testing

- **Path:** `.agents/skills/android-testing/SKILL.md` · **Category:** CAT-04 Android testing, verification & performance · **Priority: P1** · **Batch:** Stage 5 (Batch 2) · **Complexity: L**
- **Current state and evidence:** audit findings C0 / H2 / M2 / L1 / I0 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Now** for findings 3 and 5 (link/wording fixes). **Later** for findings 1, 2, 4 — they depend on a decision (add Compose UI-test deps / bump BOM, or scope the skill as aspirational generic guidance rather than HariMu-ready). ---.
- **Findings (traced by ID):**
  - `1` [High] Central guidance is not actionable in this repo. "Use v2 for new tests" requires Compose UI-test v2 APIs (1.11.0-alpha03+), but the repo pins Compose BOM 2025.0 …
    → Recommended: Add a prerequisites block: required deps + minimum BOM, and note the repo currently has neither. Do not present v2 usage as immediately available.
  - `2` [High] The whole `commonTest`/KMP section is inapplicable: no KMP targets exist (single `:app` module, no `commonTest`, no iOS target). `compileTestKotlinIosSimulatorA …
    → Recommended: Scope the KMP section as "only if a KMP module is added" or move it to a KMP-only skill.
  - `3` [Medium] Broken reference: "(see `compose/references/focus-navigation.md`)" — path does not exist; skill `compose-focus-navigation` also absent.
    → Recommended: Point at `jetpack-compose-performance` or remove the pointer.
  - `4` [Medium] Presents as available: Turbine ("Turbine's timeout is wall-clock"), Roborazzi/Paparazzi screenshot testing, "Hilt rule", UI Automator, Google's `testing-setup`  …
    → Recommended: List them as "add this dependency first" with the exact catalog coordinates, or drop.
  - `5` [Low] External skills `superpowers:test-driven-development`, `ace:test-driven-development` and CLI `android skills add testing-setup` are cited without install/availa …
    → Recommended: Name them as external and optional, or drop the references.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/android-testing/SKILL.md`; supporting files per audit: None — SKILL.md only. No supporting files exist.. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** DECISION D-TEST (Stage 5 gate): add Compose UI-test deps / bump BOM, OR scope the skill as aspirational generic guidance rather than HariMu-ready. No code change in the skill until this is decided. Related: `compose-ui-testing-patterns` (P2) and `android-e2e-verification` (P1) cite the same test stack — keep their wording consistent with the decision.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** L (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Deciding by editing (e.g. quietly deleting the v2 guidance) would hide the gap instead of resolving it. The decision is recorded, then the skill is edited to match it.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - v1→v2 dispatcher explanation (Unconfined vs StandardTestDispatcher, `mainClock` drain on migration) — verified against Android developer docs; v2 APIs introduced in `ui-test` 1.11.0-alpha03. - Semantics-first selector priority with an honestly stated counter
- **What should be moved to supporting files, if applicable:** None until the decision is taken.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### antislop

- **Path:** `.agents/skills/antislop/SKILL.md` · **Category:** CAT-10 Quality guardrails / anti-slop · **Priority: P1** · **Batch:** Stage 5 (Batch 2) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H1 / M3 / L1 / I0 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Later** for finding 1 (needs a policy decision about autonomous mode). **Now** for findings 3 and 5 (path fixes). **Later** for findings 2 and 4 (maintenance/routing decisions). ---.
- **Findings (traced by ID):**
  - `1` [High] "Two Usage Modes" blocks autonomous use: with no saved preference it says "End the response after asking and wait for the answer before any UI review, planning, …
    → Recommended: Define a non-interactive default for agent/CI sessions (e.g. `during` with the notice, or `after` for audits) and record it in the repo; keep the question only  …
  - `2` [Medium] Update section instructs `npx antislop-ai --update`, which "replaces every antislop folder it finds, at project and global scope". In this repo the skills are v …
    → Recommended: Replace with the repo's update path (bump `skills-lock.json`, review the diff) or mark the section upstream-only.
  - `3` [Medium] R-02 carve-out cites `skills/antislop-copywriting/SKILL.md` — the upstream layout, not the repo path `.agents/skills/antislop-copywriting/SKILL.md`.
    → Recommended: Fix the path.
  - `4` [Medium] R-37 / Part 3 depend on `DESIGN.md` and routing via `AGENTS.md`/`CLAUDE.md` ("`AGENTS.md` (or `CLAUDE.md`, `GEMINI.md`, etc.) routes the agent..."). No `DESIGN. …
    → Recommended: Name the repo's actual routing/design files or record them as missing and define the fallback.
  - `5` [Low] Mode 2 audit output path `anti-slop/audit-001-YYYY-MM-DD.md` is a relative path with no repo location; it would create an unanchored directory at an unspecified …
    → Recommended: Anchor the path (e.g. under `Docs/AgentSkills/AUDIT/`).
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/antislop/SKILL.md`; supporting files per audit: - `VERSION` (3.2.33): consistent with `contrast-mcp.py` SERVER_VERSION 3.2.33; no change.. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** DECISION D-AUTO (Stage 5 gate): autonomous/CI non-interactive default for the 'Load always' guardrail (Standard §1.2). The path fixes (findings 3, 5) do not wait for the decision and can go in Stage 4 as part of the P0 dead-link pass — see Implementation Order §3.4.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** The core's 'Two Usage Modes' blocks autonomous use while the frontmatter says 'Load always' (B-antislop-1) — the contradiction must be resolved by the decision, not by deleting one side silently.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - The R-01–R-40 tier system (Hard Gate / Purpose-Gate / Quality Locks) and the purpose test. - Design Read + three dials (ENERGY/RHYTHM/MOTION) as a liveliness mechanism, not more bans. - Delivery Gate with per-item evidence requirement; "A report containing a
- **What should be moved to supporting files, if applicable:** None. `antislop` (702 lines) is the justified >500-line exception (Standard §3) — do NOT split a guardrail whose value is being loaded whole.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### antislop-layoutmobile

- **Path:** `.agents/skills/antislop-layoutmobile/SKILL.md` · **Category:** CAT-10 Quality guardrails / anti-slop · **Priority: P1** · **Batch:** Stage 5 (Batch 2) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H1 / M1 / L1 / I0 — **3 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Later** — finding 2 needs a Stage 3 scope decision; finding 1 is a one-line fix that can ride along. ---.
- **Findings (traced by ID):**
  - `1` [Medium] "Read together with `antislop.md`" — no such file exists; core is `.agents/skills/antislop/SKILL.md`.
    → Recommended: Change to `../antislop/SKILL.md`.
  - `2` [High] Entirely web-CSS vocabulary — breakpoints in px, `clamp()`, `100vh`/`dvh`, `grid-template-columns`, `minmax()`/`auto-fit`, `flex-wrap`, media queries — none of  …
    → Recommended: Either mark web-only and exclude from Android layout work, or write a Compose adaptation (Stage 3 decision).
  - `3` [Low] Verification is browser-based ("verify by dragging the viewport", R-35) with no Compose equivalent (window size classes, `@Preview`, screenshot tests).
    → Recommended: Add the Compose verification path or scope the skill to web.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/antislop-layoutmobile/SKILL.md`; supporting files per audit: None — SKILL.md only.. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** DECISION D-LAYOUT (Stage 5 gate): web-only scope label vs Compose adaptation (44×44 px → 48dp, breakpoints/clamp/100vh/grid/media queries → Compose equivalents). Finding 1 (one-line path fix) rides with the Stage 4 dead-link pass.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Adapting CSS vocabulary to Compose by search-and-replace would produce false equivalents — the adaptation, if chosen, is a rewrite of the rules, not a translation pass.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Reflow principle and the tablet/middle-band argument (600–1024px). - Tap-target spacing as the other half of tappability; hover-only interaction rule. - Checklist mirrors the core gate.
- **What should be moved to supporting files, if applicable:** None until the decision is taken.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### api-and-interface-design

- **Path:** `.agents/skills/api-and-interface-design/SKILL.md` · **Category:** CAT-02 Android platform engineering · **Priority: P1** · **Batch:** Stage 5 (Batch 2) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H2 / M1 / L1 / I0 — **4 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Later** — findings 1–2 need a scoping decision (generic-Android reference vs HariMu-specific rewrite). Finding 3 is a one-line fix that can ride along. ---.
- **Findings (traced by ID):**
  - `1` [High] Assumes a multi-module layout: example `interface TaskRepository` is placed "(in `:core:domain`)", and "Designing inter-module contracts in multi-module project …
    → Recommended: Re-scope examples to the single `:app` module (e.g. `core/data`, `core/domain` packages under `app/src/main/java/com/harimu/app`).
  - `2` [High] Core worked examples target stacks the repo does not use: Retrofit interfaces (no Retrofit in `libs.versions.toml`; 0 Retrofit references in `app/src`), Hilt `@ …
    → Recommended: Either add a prerequisites block naming the required stacks, or rewrite examples on the repo's actual stack (Room DAOs + Repository, 32 Repository files exist;  …
  - `3` [Medium] "See `deprecation-and-migration` for the full process" — no such skill exists in the repo.
    → Recommended: Remove the pointer or write the process inline.
  - `4` [Low] Room DAO / Flow / sealed-UiState guidance is repo-compatible (Room 2.7.0, DAOs present) — preserve. The naming table's Retrofit row is the only non-applicable r …
    → Recommended: Keep; no change beyond findings 1–2.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/api-and-interface-design/SKILL.md`; supporting files per audit: None — SKILL.md only.. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Contract-first design, sealed types / value classes, "extend, don't modify" compat rule. - Idempotency-key design: key the intent not the attempt, persist with the pending operation, never generate in an interceptor/`doWork()`, 409/422 handling per server co
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### api-security-hardening

- **Path:** `.agents/skills/api-security-hardening/SKILL.md` · **Category:** CAT-11 Backend & API · **Priority: P1** · **Batch:** Stage 5 (Batch 2) · **Complexity: L**
- **Current state and evidence:** audit findings C0 / H1 / M2 / L2 / I0 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Later** — needs a rewrite-for-Workers decision; findings 2–3 are small and can ride along. ---.
- **Findings (traced by ID):**
  - `1` [High] Express/Node-only stack: `helmet`, `express-rate-limit`, `express-mongo-sanitize`, `express-validator`. HariMu's only backend is `backend/ai-gateway`, a TypeScr …
    → Recommended: Rewrite for the Worker (edge rate limiting, `src/limits.ts`, WAF rules) or mark as generic Express reference, not a HariMu skill.
  - `2` [Medium] "see the `xss-prevention` skill" — no such skill exists in the repo.
    → Recommended: Remove the pointer or inline the guidance.
  - `3` [Medium] Recommends `X-XSS-Protection: 1; mode=block` in SKILL.md and again in `references/python-nginx.md` (both the FastAPI middleware and the Nginx config). The heade …
    → Recommended: Remove it; rely on CSP (`default-src 'self'` is already recommended).
  - `4` [Low] `references/python-nginx.md` uses Pydantic v1 `@validator` (deprecated in Pydantic v2; `@field_validator` is current).
    → Recommended: Update to `@field_validator` or note the version.
  - `5` [Low] No scope note: the skill never says which backend it applies to, so an agent could try to apply Express middleware guidance to the Worker.
    → Recommended: Add a one-line applicability statement.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/api-security-hardening/SKILL.md`; supporting files per audit: - `references/python-nginx.md`: findings 3–4 (drop `X-XSS-Protection`, update `@validator`).. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** DECISION D-HONO (shared with `cloudflare-security-hardening`, above): Express/Node-only (helmet, express-rate-limit) vs Worker-native alternative for `backend/ai-gateway`.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** L (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Same as `cloudflare-security-hardening` — do not present Express middleware as applicable to a plain-TypeScript Worker.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Security checklist and "Never Do" list. - The `xss-clean` deprecation warning and the express-validator v7 note (both show the file was maintained for currency).
- **What should be moved to supporting files, if applicable:** None until the decision is taken.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### cloudflare

- **Path:** `.agents/skills/cloudflare/SKILL.md` · **Category:** CAT-12 Cloudflare edge platform · **Priority: P1** · **Batch:** Stage 5 (Batch 2) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H1 / M1 / L2 / I1 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Now** for finding 1 (link fix). **Later** for finding 2 (installed-skill annotation). ---.
- **Findings (traced by ID):**
  - `1` [High] Broken link: `[nextjs-on-cloudflare skill](../nextjs-on-cloudflare/SKILL.md)` — skill does not exist. Plain-text references to `cloudflare-one` and `cloudflare- …
    → Recommended: Remove the link; retarget the Access/Cloudflare One rows to docs links only.
  - `2` [Medium] Table names ~15 skills that do not exist in this repo (`cf-cli`, `frameworks-on-cloudflare`, `cloudflare-app-bootstrap`, `agents-sdk`, `sandbox-next`/`sandbox-s …
    → Recommended: Annotate which named skills are actually installed in this repo (only `workers-best-practices`, `wrangler`, `durable-objects`, `workers-profiling`, `gateway-wor …
  - `3` [Low] "Choose the CLI" defaults to the `cf` CLI for new projects; no in-repo verification that `cf` is installed/available. Impact is limited: for this repo the `wran …
    → Recommended: Note the `cf` availability assumption.
  - `4` [Low] 103 of 129 reference files are not linked from SKILL.md directly — mitigated: each product README links its api/configuration/gotchas/patterns files (verified f …
    → Recommended: State the hub rule once ("start with the product README; it links the rest").
  - `5` [Informational] Reference files are thin stubs (13–27 lines) deferring to docs, while `cloudflare-deploy` ships full guides for the same products (e.g. `kv/README.md` 15 vs 89  …
    → Recommended: No change in Stage 1; flag for Stage 3.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/cloudflare/SKILL.md`; supporting files per audit: - `references/skill-feedback.md` (41 lines, read in full): no change. - Reference library sampled (`kv/README.md` read in full; structure verified for all 26 product dirs, each with README.md): no content changes proposed in Stage 1.. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** Dead-link fix (finding 1) is Stage 4-sized and may ride with the P0 dead-link pass; the installed-skill annotation (finding 2, taxonomy §3.2 #25) is the P1 work. Product-table annotation must be verified against `ls .agents/skills` at implementation time.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Annotating which named skills are installed is a snapshot — it rots when skills are added/removed. The annotation must name the check (`ls .agents/skills`), not just the result.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Router table (need → product → when-to-choose → skill/reference) and the "small, coherent combination" guidance. - "Choose the CLI" section — correctly routes `wrangler.toml` projects to Wrangler. - Error troubleshooting (502/504 branding, `cf-error-type` he
- **What should be moved to supporting files, if applicable:** None in Stage 5. The 129-file `references/` dump gains an index or stated retrieval rule in Stage 6 (P2, Standard §4.2) — not in this batch.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### cloudflare-security-hardening

- **Path:** `.agents/skills/cloudflare-security-hardening/SKILL.md` · **Category:** CAT-12 Cloudflare edge platform · **Priority: P1** · **Batch:** Stage 5 (Batch 2) · **Complexity: L**
- **Current state and evidence:** audit findings C0 / H2 / M1 / L2 / I0 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Later** — needs a Hono-vs-plain-Worker decision plus repo anchoring (findings 1–3). ---.
- **Findings (traced by ID):**
  - `1` [High] Assumes Hono throughout: all middleware examples `import ... from "hono"`, `c.env`, `app.post`, `hono/cors`. `backend/ai-gateway` uses no Hono (0 references in  …
    → Recommended: Rewrite examples for the plain-Worker handler style used in `src/index.ts`, or mark Hono as a prerequisite the repo does not meet.
  - `2` [High] "Interaction With Other Skills" names 7 skills, none of which exist in the repo: `cloudflare-worker-deployment`, `hono-authentication`, `hono-d1-integration`, ` …
    → Recommended: Remove or retarget to existing skills (`cloudflare-worker-dev`, `cloudflare-deploy`, `workers-best-practices`).
  - `3` [Medium] "If `CLAUDE.md` defines security standards (CORS policy, rate limits, allowed IP ranges), obey them." — no `CLAUDE.md` exists in the repo. The skill also never  …
    → Recommended: Anchor to `backend/ai-gateway/src/limits.ts` and `src/auth.ts`; drop the CLAUDE.md conditional.
  - `4` [Low] "Enable OWASP ModSecurity core rules (if available)" — Cloudflare WAF uses managed rulesets, not ModSecurity; the dashboard wording is wrong.
    → Recommended: Correct to "Cloudflare Managed Ruleset".
  - `5` [Low] KV rate-limiter example has a get-then-put race (two concurrent requests can both pass); the skill acknowledges best-effort but shows no atomic alternative (Dur …
    → Recommended: Note the race explicitly and point at the atomic alternative.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/cloudflare-security-hardening/SKILL.md`; supporting files per audit: None — SKILL.md only.. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** DECISION D-HONO (Stage 5 gate, shared with `api-security-hardening`): Hono throughout vs Worker-native (the gateway uses no Hono). The 7-skill 'Interaction With Other Skills' section retargets to `cloudflare-worker-dev`, `cloudflare-deploy`, `workers-best-practices` or is dropped (taxonomy §3.2 #15).
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** L (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** A Worker-native rewrite that keeps Hono middleware names as 'equivalents' would mislead — the rewrite must be written against the actual gateway code.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Defense-in-depth structure and the checklist. - KV limiter honestly labeled best-effort; CORS credentials warning (`origin: "*"` + `credentials: true`). - Secrets-via-`wrangler secret put` guidance; "never expose raw logs / env vars / debug dumps".
- **What should be moved to supporting files, if applicable:** None until the decision is taken.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### compose-multiplatform-patterns

- **Path:** `.agents/skills/compose-multiplatform-patterns/SKILL.md` · **Category:** CAT-03 Jetpack Compose UI · **Priority: P1** · **Batch:** Stage 5 (Batch 2) · **Complexity: L**
- **Current state and evidence:** audit findings C0 / H2 / M1 / L2 / I0 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Later** — needs a scoping decision (KMP-only vs salvage the Android parts). Finding 3 is a one-line fix that can ride along. ---.
- **Findings (traced by ID):**
  - `1` [High] KMP-specific content for a non-KMP repo: `expect`/`actual` `PlatformStatusBar` with `androidMain` and `iosMain` sections. The repo has no KMP targets, no `commo …
    → Recommended: Scope as KMP-only / future-use, or split the Android-applicable parts into the Compose family.
  - `2` [High] Worked examples use absent libraries: `koinViewModel()` in the state-collection example (no Koin in `libs.versions.toml`); `rememberSystemUiController()` in the …
    → Recommended: Replace with the repo's ViewModel acquisition (or plain `viewModel()`) and the platform APIs the repo actually uses.
  - `3` [Medium] "See skill: `android-clean-architecture` for module structure and layering. See skill: `kotlin-coroutines-flows` for coroutine and Flow patterns." — neither ski …
    → Recommended: Remove or retarget to existing skills (`api-and-interface-design`, `android-kotlin-coroutines`).
  - `4` [Low] `getItems(query).fold(onSuccess = ..., onFailure = ...)` — ambiguous: if `getItems` returns a Flow (as the surrounding code implies), `Flow.fold` has a differen …
    → Recommended: Clarify the return type or fix the example.
  - `5` [Low] "Using `LaunchedEffect(Unit)` as a substitute for ViewModel init — it re-runs on configuration change in some setups" — stated without the mechanism (compositio …
    → Recommended: Add the one-line mechanism or drop the claim.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/compose-multiplatform-patterns/SKILL.md`; supporting files per audit: None — SKILL.md only. (Also note: frontmatter has only `metadata: {origin: ECC}` — no version; consider adding one if Stage 2 standardizes metadata.). No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** DECISION D-KMP (Stage 5 gate): KMP-only scope label vs salvage the Android-applicable parts (with KMP parts split out or scoped as future-use). `compose-animations`/`compose-state-and-effects` boundary lines depend on this decision.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** L (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** The skill teaches `expect`/`actual` with `iosMain` in a single-module Android-only repo — any fix that keeps that framing without the scope label re-creates the defect.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Type-safe navigation with `@Serializable` routes (`composable<HomeRoute>`, `toRoute<T>()`) — matches repo's navigation-compose 2.8.9. - Single-state-object + `collectAsStateWithLifecycle`, event-sink sealed interface, stable types, `derivedStateOf`, keyed la
- **What should be moved to supporting files, if applicable:** None until the decision is taken.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### compose-state-and-effects

- **Path:** `.agents/skills/compose-state-and-effects/SKILL.md` · **Category:** CAT-03 Jetpack Compose UI · **Priority: P1** · **Batch:** Stage 5 (Batch 2) · **Complexity: S**
- **Current state and evidence:** audit findings C0 / H1 / M1 / L1 / I0 — **3 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Now** for finding 1 (link fixes across 3 files). **Later** for findings 2–3. ---.
- **Findings (traced by ID):**
  - `1` [High] Four broken links to nonexistent skills: SKILL.md step 7 and topic router → `../compose-performance/SKILL.md` and `../compose-focus-navigation/SKILL.md`; `refer …
    → Recommended: Retarget performance links to `jetpack-compose-performance`; remove or replace the focus-navigation links with the relevant `jetpack-compose-performance` focus  …
  - `2` [Medium] Step 4's Preview-tooling caveat ("confirm the module declares its tooling; do not assume...") is good but gives no way to confirm — the repo's app module does d …
    → Recommended: Name the check (`app/build.gradle.kts` / version catalog).
  - `3` [Low] `references/state-hoisting.md` example uses a `ProfileComponent` with `component.state` — a Decompose-style component architecture the repo does not use (no Dec …
    → Recommended: Replace the example's wiring with a ViewModel, or note the component pattern as optional.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/compose-state-and-effects/SKILL.md`; supporting files per audit: - `references/local-state.md`, `references/side-effects.md`, `references/state-hoisting.md`: fix links (finding 1); example wiring (finding 3). Content otherwise accurate.. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** S (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Lowest-responsible-owner principle and the screen-boundary seams (step 4). - "A missing provider, owner, or writer that the code never needs is at most a noted risk; do not recommend ownership... changes for it, even as optional" — good restraint. - Effect t
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### dependency-conflict-resolver

- **Path:** `.agents/skills/dependency-conflict-resolver/SKILL.md` · **Category:** CAT-07 Build, CI & release · **Priority: P1** · **Batch:** Stage 5 (Batch 2) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H1 / M2 / L0 / I1 — **4 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: later** — re-scope for HariMu's real stacks; the Gradle-diagnosis core is sound and reusable. ---.
- **Findings (traced by ID):**
  - `1` [High] Spring-centric throughout, but the repo has no Spring: "If the library family is managed by Spring Boot, prefer returning ownership to the BOM", "Shading … is r …
    → Recommended: Gate all Spring/BOM guidance behind "only if the target module is a Spring Boot service"; add an Android-first path (version catalog, AGP, KSP) or mark the skil …
  - `2` [Medium] "the fix must respect the repository's real version authorities" (frontmatter description) — yet the skill never names the repo's real authority, `gradle/libs.v …
    → Recommended: Name `gradle/libs.versions.toml` as the version authority for HariMu and require checking it before any pin.
  - `3` [Medium] Provenance line: "Source mapping: Tier 2 high-value skill derived from `Kotlin_Spring_Developer_Pipeline.md` (`SK-05`)". That source file does not exist anywher …
    → Recommended: Either vendor the source document or delete the source-mapping line.
  - `4` [Informational] `agents/openai.yaml` is interface-only (`display_name`, `short_description`, `default_prompt`) — adequate, nothing broken.
    → Recommended: No change.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/dependency-conflict-resolver/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### design-intelligence

- **Path:** `.agents/skills/design-intelligence/SKILL.md` · **Category:** CAT-09 Design, UX & content · **Priority: P1** · **Batch:** Stage 5 (Batch 2) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H1 / M2 / L2 / I1 — **6 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: later** — needs a scope decision (adapt to Compose vs mark web-only) before line edits matter. ---.
- **Findings (traced by ID):**
  - `1` [High] All three output formats are web-only: "Outputs in 3 formats: token reference doc, Tailwind config, CSS variables" and "Paste into tailwind.config.ts → theme.ex …
    → Recommended: Add a Compose output format (e.g. `Color.kt` / Material 3 `ColorScheme` tokens) or mark the skill web-only and out-of-scope for HariMu UI work.
  - `2` [Medium] "Setting up a new project's design system (`/spartan:ux system`)" — no `/spartan:ux` command exists in the repo (no such command, script, or workflow). A dead t …
    → Recommended: Remove the command reference or define the command.
  - `3` [Medium] "Read `.planning/design/system/tokens.md` or `.planning/design-config.md` FIRST" — `.planning/` does not exist in the repo. The constraint section keys all code …
    → Recommended: Point at the repo's real token source (`app/src/main/java/com/harimu/app/core/design/`, cf. `docs/DESIGN-SYSTEM.md`) or state the precondition (tokens must exis …
  - `4` [Low] Checklist item "Colors have enough contrast (4.5:1 for text)" provides no method or tool to check contrast.
    → Recommended: Name the check (e.g. a contrast-checker step or the `antislop-human` contrast script).
  - `5` [Low] Frontmatter uses `allowed_tools:` (underscore). Stage 0 found this spelling in only 3 of 84 skills vs `allowed-tools` in 9; which spelling a loader honours is u …
    → Recommended: Normalise to the Stage 2 metadata convention when decided.
  - `6` [Informational] No `metadata` block (no version / last-reviewed).
    → Recommended: Add version metadata per Stage 2 convention.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/design-intelligence/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### design-system

- **Path:** `.agents/skills/design-system/SKILL.md` · **Category:** CAT-09 Design, UX & content · **Priority: P1** · **Batch:** Stage 5 (Batch 2) · **Complexity: L**
- **Current state and evidence:** audit findings C0 / H1 / M2 / L2 / I1 — **6 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: later** — dependency/scope decisions first (Stage 2/3); the token core needs no urgent fix. ---.
- **Findings (traced by ID):**
  - `1` [High] "Skill Dependencies: brand, ui-styling" — neither skill exists in the repo. The Slide System section additionally depends on `docs/brand-guidelines.md`, `assets …
    → Recommended: Remove or replace the missing dependencies; either vendor the slide source-of-truth files or delete the Slide System section from this repo's copy.
  - `2` [Medium] The Scripts table lists only 5 of 11 scripts (`generate-tokens`, `validate-tokens`, `search-slides`, `slide-token-validator`, `fetch-background`). Unlisted and  …
    → Recommended: List every script with purpose, or state explicitly which are internal helpers.
  - `3` [Medium] `scripts/fetch-background.py`: "Fetches real images from Pexels for slide backgrounds. Uses web scraping (no API key required)". Scraping a stock-photo site to  …
    → Recommended: Prefer the official Pexels/Unsplash API with a key, or document the scraping risk and add a failure fallback.
  - `5` [Low] The slide system (HTML slides, Chart.js CDN, keyboard navigation) is web/presentation work; HariMu is an Android app with no slide pipeline. The token half fits …
    → Recommended: Split or scope-label: keep token architecture, mark slides as optional/external.
  - `6` [Informational] 8 decision-system CSVs are present and tabulated in SKILL.md; content was spot-checked only (headers + row counts not exhaustively validated).
    → Recommended: No change; Stage 8 can validate CSV contents if the slide system is kept.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/design-system/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** L (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### design-workflow

- **Path:** `.agents/skills/design-workflow/SKILL.md` · **Category:** CAT-09 Design, UX & content · **Priority: P1** · **Batch:** Stage 5 (Batch 2) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H1 / M1 / L1 / I1 — **4 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: later** — the fix depends on deciding the repo's canonical design-config location (Stage 2). ---.
- **Findings (traced by ID):**
  - `1` [High] Rule 1: "NEVER invent new colors, fonts, or spacing. Always use what the project defines" via "1. `.planning/design-config.md` — project colors, fonts, spacing, …
    → Recommended: Point Rule 1 at the repo's real sources (`app/src/main/java/com/harimu/app/core/design/`, `docs/DESIGN-SYSTEM.md`) or create the design-config the skill assumes …
  - `2` [Medium] Prototype standards are web-only: "Responsive: works at 375px, 768px, 1440px", "Default Tailwind colors", "Missing hover/focus states", "Load fonts from design- …
    → Recommended: Add a Compose/adaptive equivalent (window-size classes, touch targets, Material 3) or scope the skill to web prototypes.
  - `3` [Low] "See checklists.md for the self-check…" is plain text, not a Markdown link, though `checklists.md` exists in the same directory. Minor discoverability friction.
    → Recommended: Make it a link: `[checklists.md](checklists.md)`.
  - `4` [Informational] No `metadata` block (no version / last-reviewed); frontmatter uses `allowed_tools:` (underscore spelling, see design-intelligence #5).
    → Recommended: Add metadata per Stage 2 convention.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/design-workflow/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### gradle-build-performance

- **Path:** `.agents/skills/gradle-build-performance/SKILL.md` · **Category:** CAT-07 Build, CI & release · **Priority: P1** · **Batch:** Stage 5 (Batch 2) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H1 / M2 / L1 / I1 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: now** for finding 1 (the KSP-version claim touches the live AGP 9 repo and must be verified or corrected); **later** for findings 2–4. ---.
- **Findings (traced by ID):**
  - `1` [High] "AGP 9 needs KSP 2.3.6+ and Hilt 2.59.2+" — the repo runs AGP `9.1.1` with KSP `2.3.5` (below the claimed floor) and has no Hilt at all (grep for hilt in build  …
    → Recommended: Verify the KSP floor against the KSP/AGP compatibility matrix before any agent acts on it; correct the version or scope the claim; drop the Hilt version (no Hil …
  - `2` [Medium] "Move shared config into convention plugins (see `android-skills:android-gradle-logic`)" — no such skill exists in the repo. The migration pointer is also exter …
    → Recommended: Link the local `agp-9-upgrade` skill; remove or replace the `android-gradle-logic` pointer.
  - `3` [Medium] No failure handling, no verification commands beyond `--scan`/`--profile`, and no mapping to the repo's actual build: `gradle.properties` contains none of the s …
    → Recommended: Add a "check current state first" step (read `gradle.properties`, workflows) and a verification command per change.
  - `4` [Low] "KSP is ~2× faster than kapt" — unquantified, unsourced; presented as fact.
    → Recommended: Qualify ("typically ~2× in Google's guidance") or drop the number.
  - `5` [Informational] No `metadata` block (no version / last-reviewed); 37 lines is the smallest entrypoint in the slice.
    → Recommended: Add metadata per Stage 2 convention.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/gradle-build-performance/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** Finding 1 (KSP-version claim touching the live AGP 9 repo) must be verified or corrected — it is the P1 priority inside this skill. Thin-entrypoint growth (37 lines) is P2, not Stage 5.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Verifying the KSP claim may require checking the upstream KSP release notes — cite the source.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### gradle-kotlin-dsl-doctor

- **Path:** `.agents/skills/gradle-kotlin-dsl-doctor/SKILL.md` · **Category:** CAT-07 Build, CI & release · **Priority: P1** · **Batch:** Stage 5 (Batch 2) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H1 / M2 / L1 / I0 — **4 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: later** — re-scope to Android/Gradle with Spring gated; the diagnostic method needs no change. ---.
- **Findings (traced by ID):**
  - `1` [High] Spring framing throughout: "Verify `kotlin(\"plugin.spring\")` when Spring-managed classes rely on proxies", "Verify `kotlin(\"plugin.jpa\")` when JPA entities  …
    → Recommended: Gate the Spring section behind "only for Spring Boot modules"; add the Android path (AGP plugin, Kotlin Compose plugin, KSP, version catalog) as the default.
  - `2` [Medium] Never names the repo's actual version authorities: `gradle/libs.versions.toml` (AGP `9.1.1`, Kotlin `2.2.10`, KSP `2.3.5`), `gradle-wrapper.properties`, Java 21 …
    → Recommended: Name `gradle/libs.versions.toml` + wrapper + JDK 21 as the authorities to extract for HariMu.
  - `3` [Medium] Provenance line: "Source mapping: Tier 1 critical skill derived from `Kotlin_Spring_Developer_Pipeline.md` (`SK-04`)". That source file does not exist in the re …
    → Recommended: Vendor the source or delete the line.
  - `4` [Low] No HariMu-specific verification: commands are generic (`./gradlew help`, `./gradlew build`, `:module:compileKotlin`) with a `:module:` placeholder; the repo is  …
    → Recommended: Use the real module (`:app:…`) and the repo's actual failing-task patterns.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/gradle-kotlin-dsl-doctor/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### mobile-security-coder

- **Path:** `.agents/skills/mobile-security-coder/SKILL.md` · **Category:** CAT-05 Android security, privacy & compliance · **Priority: P1** · **Batch:** Stage 5 (Batch 2) · **Complexity: L**
- **Current state and evidence:** audit findings C0 / H2 / M2 / L2 / I0 — **6 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: later.** The content is not dangerous (the caveats paragraph actively prevents the worst mistakes), but as an agent skill it is near-unusable in its current form; rework belongs in the P1/P2 batch after the broken references (D-17) are fixed. D-17 alone is a now-sized one-line fix. ---.
- **Findings (traced by ID):**
  - `D-17` [High] "When to Use vs Security Auditor" routes work to a `security-auditor` skill/agent ("Use security-auditor for: High-level security audits, compliance assessments …
    → Recommended: Remove the routing, or point at the real skills that cover audit work (`android-intent-security`, `android-permissions-security`, `anr-audit-and-fix` are the cl …
  - `D-18` [High] No workflow. After "Use this skill when / Do not use", the file is a flat catalog of capability blurbs plus a 9-step "Response Approach" that is a topic list, n …
    → Recommended: Rewrite as an ordered workflow (threat-model → inventory the repo's actual surface → implement → verify with named checks), or demote the file to a reference an …
  - `D-19` [Medium] Large blocks are for stacks HariMu does not use: iOS Keychain/App Transport Security, React Native bridge, Flutter platform channels, Xamarin, Cordova/PhoneGap, …
    → Recommended: Scope the skill to Android/Kotlin for this repo (move cross-platform material to a reference or delete), and ground it in the manifest, R8 rules, and signing co …
  - `D-20` [Medium] Overlaps 4 other android-security skills (`android-intent-security`, `android-permissions-security`, `android-security-best-practices`, `android-security-harden …
    → Recommended: Stage 3: define the boundary or merge; do not decide here.
  - `D-21` [Low] Non-standard frontmatter (`risk: critical`, `source: community`, `date_added: '2026-02-27'`, no `license`, no `metadata`, no version). The `risk: critical` valu …
    → Recommended: Normalise frontmatter to the repo convention when the skill is reworked (Stage 2).
  - `D-22` [Low] Trigger is circular: "Use this skill when: Working on mobile security coder tasks or workflows / Needing guidance… for mobile security coder".
    → Recommended: Replace with concrete triggers (e.g. "adding a WebView, storing a token, requesting a dangerous permission, handling a deep link").
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/mobile-security-coder/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** D-17 retarget (remove the `security-auditor` triage; point at `android-intent-security` + `android-permissions-security`) is a one-line fix that may go in the Stage 4 dead-link pass. The rework (near-unusable as an agent skill despite non-dangerous content) is the P1 work.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** L (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** The skill's caveats paragraph actively prevents the worst mistakes — preserve it verbatim through the rework; the rework adds structure (workflow, verification, stop condition), it does not remove the caveats.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### observability-and-instrumentation

- **Path:** `.agents/skills/observability-and-instrumentation/SKILL.md` · **Category:** CAT-04 Android testing, verification & performance · **Priority: P1** · **Batch:** Stage 5 (Batch 2) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H2 / M2 / L1 / I1 — **6 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: now for D-23/D-25 (dead references, one-line fixes); later for D-24/D-26**, which are product decisions (adopt crash reporting / create runbooks) rather than text edits. ---.
- **Findings (traced by ID):**
  - `D-23` [High] References four skills that do not exist: `shipping-and-launch` ("Before any release… (see `shipping-and-launch`)", twice), `debugging-and-error-recovery`, `per …
    → Recommended: Remove the references or create the target skills / point at real ones (`release-pipeline`, `systematic-debugging`, `kotlin-android-ci` exist).
  - `D-24` [High] Core tooling is absent from the repo. The skill's Step 1–4 are built on Firebase Crashlytics (`FirebaseCrashlytics.getInstance()…`, "Upload the R8 mapping file  …
    → Recommended: Add a setup precondition (or a "not yet installed — install first" branch) naming the actual decision: adopt Crashlytics/Timber/Macrobenchmark, or retarget the  …
  - `D-25` [Medium] Step 3 claims "`Log.d`/`Log.v` stripped in release via R8 (`-assumenosideeffects`, see `../../references/security-checklist.md`)". Two defects: (a) the referenc …
    → Recommended: Fix the reference (point at the real R8 location or delete it) and either add the `-assumenosideeffects` rule to `proguard-rules.pro` (repo change, needs approv …
  - `D-26` [Medium] Step 6 (runbooks): "Store them in `docs/runbooks/`, named after the alert". `docs/runbooks/` does not exist. Verification checklist repeats it ("Every alert lin …
    → Recommended: Create `docs/runbooks/` (with an index/README) or retarget the path to an existing docs location.
  - `D-27` [Low] `recordException(cause, CustomKeysAndValues.Builder()…build())` (the two-argument per-event-keys form) is presented as current API. It could not be verified aga …
    → Recommended: Verify against the Crashlytics version if/when the SDK is adopted (with D-24).
  - `D-28` [Informational] The skill is Android-generic (example app is a task/checkout app: `TaskListActivity`, `checkout_flow`, `sync_failed`) with no HariMu mapping (no mention of Hari …
    → Recommended: Optionally add a HariMu mapping note (which flows are the "invisible-failure" ones).
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/observability-and-instrumentation/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** D-23 dead-reference fix (retarget to `release-pipeline`, `systematic-debugging`, `kotlin-android-ci`) may go in the Stage 4 dead-link pass. D-24/D-26 are product decisions (adopt crash reporting / create runbooks) — they are NOT text edits and must not be 'fixed' by wording alone.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Do not claim Crashlytics/Play Vitals wiring that does not exist in the app — verify each claimed integration against the app before writing it.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### release-pipeline

- **Path:** `.agents/skills/release-pipeline/SKILL.md` · **Category:** CAT-07 Build, CI & release · **Priority: P1** · **Batch:** Stage 5 (Batch 2) · **Complexity: L**
- **Current state and evidence:** audit findings C0 / H2 / M1 / L1 / I1 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: now for the scope headers (D-45/D-46)** — a few lines that stop the next agent from building a Flutter pipeline for a Kotlin app; **later for a real native-Android CI template**, which is a P1 build-out, not a text fix. ---.
- **Findings (traced by ID):**
  - `D-45` [High] The CI template is Flutter/Codemagic-only. `templates/codemagic.yaml` is "Codemagic workflows for a Flutter app" (`flutter pub get`, `flutter test`, `flutter bu …
    → Recommended: Add a native-Android / GitHub Actions path (or a scope header: "Flutter/Codemagic template; for HariMu's Gradle/GitHub Actions CI, translate §1 to the existing  …
  - `D-46` [High] Kill switches assume Supabase/Postgres. §6 specifies "a table `app_config(platform text primary key, min_version text, flags jsonb)` readable by anonymous clien …
    → Recommended: Scope §6: name the actual backend options available here (Cloudflare Worker + KV, which the repo already runs) or mark the Supabase template as "example backend …
  - `D-47` [Medium] "Prerequisites: `identity-and-signing` done (signing works in CI)." The `identity-and-signing` skill exists, but it is itself iOS/Codemagic-oriented (App Store  …
    → Recommended: Point the Android half of the prerequisite at the repo's actual signing setup (`app/build.gradle.kts` `releaseConfig`, `HARIMU_KEYSTORE_*` env vars, GitHub Acti …
  - `D-48` [Low] `templates/codemagic.yaml` header says "`tool/secret-scan.mjs` = skills/release-pipeline/scripts/secret-scan.mjs copied into the app repo." The copy step is man …
    → Recommended: Note the copy as a vendored snapshot with a date, or have CI call the skill path directly.
  - `D-49` [Informational] `scripts/secret-scan.mjs` blocks `.keystore`/`.jks`/`key.properties`/`.env` as tracked files — correct — but the repo's own CI history includes a missing-debug- …
    → Recommended: Add a debug-keystore note for Android CI (the repo generates it in Harness, not in `android-ci.yml`).
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/release-pipeline/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** D-45/D-46 scope headers are Stage 4-sized and may go with the P0 batch (a few lines stopping an agent building a Flutter pipeline for a Kotlin app); the native-Android CI template is the P1 build-out. `kotlin-android-ci` (P0) is the source of truth for the GitHub Actions path — read it after the P0 edit.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** L (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Presenting a Codemagic/Flutter template as the release path for a Kotlin app is the defect — the header must be unmissable, not a footnote.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** Templates stay in `templates/`; the Flutter/Codemagic template is labelled, not deleted, until a native template exists.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).

## 4. P2 — Substantial-value improvements (Stage 6, Batch 3)

P2 is the Stage 6 batch: substantial-value improvements that do not block correct use today. This is the largest batch (39 skills) because most of the audit's 142 Medium findings live here: HariMu grounding, missing workflow/verification/stop-condition sections (Standard §1), Compose-mapping notes for web-framed design skills, boundary statements for overlap clusters, thin-entrypoint growth, and scope labels for adoption-conditional skills (where the audit timing is 'not at all for HariMu now', the P2 work is the scope label only — the adoption work itself is P3/future, §5.2). The Cloudflare reference-dump index (Standard §4.2) is P2 work inside `cloudflare`/`cloudflare-deploy` — it is listed in those skills' entries via the cross-cutting pass (§8.4), not as a standalone rewrite.

### accessibility-inclusive-design

- **Path:** `.agents/skills/accessibility-inclusive-design/SKILL.md` · **Category:** CAT-09 Design, UX & content · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M1 / L2 / I1 — **4 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Later.** The skill is usable as-is for design critique; the Android bridge (AID-1) is worth adding but not blocking, since `android-accessibility` covers the implementation layer. ---.
- **Findings (traced by ID):**
  - `AID-1` [Medium] Web-only framing with no Android/Compose mapping. Every example is HTML (`<button>`, `aria-expanded`, `fieldset`, `lang`, skip links, "disabled CSS/JS"); HariMu …
    → Recommended: Add a short "Applying this to Android/Compose" bridge section mapping each web construct to its Compose equivalent and naming `android-accessibility` as the imp …
  - `AID-2` [Low] `references/principle-cards.md` and `references/decision-prompts.md` instruct the agent to call a `question({...})` tool ("Use a `question` tool or equivalent w …
    → Recommended: Name the actual mechanism available in this environment, or drop the pseudo-code tool calls and describe the question format in prose.
  - `AID-3` [Low] Provenance leak in the defaults table: "Uploaded sources repeatedly frame accessibility as built-in quality and identify AA as a common conformance target." The …
    → Recommended: Rephrase to a plain rationale ("Accessibility is treated as built-in quality; AA is the common conformance target").
  - `AID-4` [Informational] Overlaps `android-accessibility` (TalkBack/content descriptions/touch targets/Compose semantics) and `antislop-human` (contrast, keyboard, focus, states) by top …
    → Recommended: Note the split in both skills' "when to use" sections (Stage 3 to decide wording; no merge proposed here). No `metadata.version` on this skill.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/accessibility-inclusive-design/SKILL.md`; supporting files per audit: - `references/principle-cards.md`, `references/decision-prompts.md`: replace `question({...})` pseudo-tool calls (AID-2); rephrase the "uploaded sources" line (AID-3). No file is missing or broken.. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Defaults table (18 areas) with "override only when" conditions — the best decision-rule material in this slice. - Critique workflow A (10 ordered inspection steps with a fixed output shape: severity, who is affected, why, fix, implementation note, test) and 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### android-benchmark-comparison

- **Path:** `.agents/skills/android-benchmark-comparison/SKILL.md` · **Category:** CAT-04 Android testing, verification & performance · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M2 / L1 / I0 — **3 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Later / not at all as a standalone skill.** Nothing here is wrong enough to break work today, because nothing here can be executed against HariMu; the Stage 3 question is whether it survives as a method note or folds into `android-profiler`. No merge decided here. ---.
- **Findings (traced by ID):**
  - `ABC-1` [Medium] No repo connection: there is no benchmark module, no macrobenchmark/baseline-profile dependency, no device lab, and no runbook in the repo (`find . -type d -ina …
    → Recommended: Either ground it (name where benchmark configs/runbooks live, or state the prerequisite lab setup) or mark it as a general-method skill with no HariMu wiring.
  - `ABC-2` [Medium] No executable content: steps 1–7 are cautions and reporting rules with no commands, no inputs/outputs, no tool names, no verification step, and no stop conditio …
    → Recommended: Add a minimal runnable spine (how to run a comparison, where raw results/traces go, what the final report contains) or reclassify it as a principles note, not a …
  - `ABC-3` [Low] Overlaps `android-profiler` (A/B baseline trace comparison) and `android-performance-observability` (Macrobenchmark numbers, before/after comparison) with no cr …
    → Recommended: Add boundary lines (Stage 3 to decide whether this stays standalone). No merge proposed here.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/android-benchmark-comparison/SKILL.md`; supporting files per audit: - None exist (SKILL.md only). Any remediation is a `SKILL.md` rewrite/grounding, not a supporting-file fix.. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** DECISION D-BENCH (Stage 6 gate): survive as a method note vs fold into `android-profiler`. No merge is decided here (Standard §8 Phase 3). The boundary lines in all three skills (`android-profiler`, `android-performance-observability`, this skill) are written together once the decision is taken.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Folding by name similarity alone is prohibited — the decision needs content evidence (the skill's experimental discipline is sound and specific; what it lacks is any executable spine).
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - The experimental discipline itself is sound and specific: distinguish missing/failed/ excluded runs, don't compare only the fastest survivors, restore affinity settings and verify restoration, "fixed-performance mode does not prove CPU placement", name the a
- **What should be moved to supporting files, if applicable:** None.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### android-debugging

- **Path:** `.agents/skills/android-debugging/SKILL.md` · **Category:** CAT-08 Debugging & engineering method · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M3 / L2 / I0 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Later.** Usable as a pointer sheet today; the dead Compose pointer (ADB-1) and the skill-identity fix (ADB-2) are small and should ride along with any edit. ---.
- **Findings (traced by ID):**
  - `ADB-1` [Medium] Dead Compose pointer: "Stability, skipping and phase diagnosis live in `android-skills:compose` → `compose/references/performance.md`." No `compose/` directory  …
    → Recommended: Retarget to `jetpack-compose-performance` (and its `references/`), or inline the short strong-skipping guidance.
  - `ADB-2` [Medium] Wrong skill identity: "This layers on top of a dedicated debugging-discipline skill (`superpowers:systematic-debugging`, `ace:systematic-debugging`)". Those are …
    → Recommended: Name the local skill (`systematic-debugging`) and state the division of labour (this skill = Android-specifics; that skill = discipline).
  - `ADB-3` [Medium] No workflow of its own: 84 lines, no inputs/preconditions, no ordered execution sequence, no expected outputs, no verification checklist, no failure handling, n …
    → Recommended: Add a minimal ordered workflow (reproduce → gather evidence → isolate layer → fix → verify → remove instrumentation) with a checklist, or reclassify as a pointe …
  - `ADB-4` [Low] "use Google's `anr-audit-and-fix` skill (`android skills add anr-audit-and-fix`)" — that skill already exists in this repo (`.agents/skills/anr-audit-and-fix/`) …
    → Recommended: Say "the local `anr-audit-and-fix` skill" and drop the install command, or clarify the store distinction.
  - `ADB-5` [Low] Third-party plugin pointer: "The [`android-reverse-engineering` plugin](https://github.com/SimoneAvogadro/android-reverse-engineering-skill) covers the full wor …
    → Recommended: Add a vetting note (external code, review before running) or drop the pointer.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/android-debugging/SKILL.md`; supporting files per audit: - None exist (SKILL.md only). Fixes are inside `SKILL.md` (ADB-1–ADB-5).. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** Division of labour vs `systematic-debugging` (ADB-2): this skill = Android-specifics, that skill = discipline. State it in both skills in the same P2 pass.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** ADB-5's external third-party plugin pointer needs a vetting note or deletion — do not recommend unvetted external code without one.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - The two principles are the right discipline and are stated crisply. - ANR trace location (`/data/anr/anr_*` on current releases, `traces.txt` only on old ones; `adb bugreport` without root) is correct. - R8 retrace guidance (mapping at `app/build/outputs/map
- **What should be moved to supporting files, if applicable:** None.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### android-permissions-activity-results

- **Path:** `.agents/skills/android-permissions-activity-results/SKILL.md` · **Category:** CAT-02 Android platform engineering · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M2 / L2 / I1 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Later.** One-line grep-target fix (APA-1) plus a handoff fix (APA-2); the content is otherwise fit for purpose. ---.
- **Findings (traced by ID):**
  - `APA-1` [Medium] Example commands grep a nonexistent directory: happy path `rg -n "rememberLauncherForActivityResult
    → Recommended: RequestPermission
  - `APA-2` [Medium] Handoff `android-testing-ui` doesn't exist; `android-media-files-sharing` exists. Same dead-handoff defect as ACC-2/AND-2.
    → Recommended: Retarget to an existing skill (`android-ui-states-validation`, `android-testing`) or drop it.
  - `APA-3` [Low] No HariMu grounding: the app's actual permissions (`RECORD_AUDIO`, `POST_NOTIFICATIONS`, `SYSTEM_ALERT_WINDOW`, `FOREGROUND_SERVICE_*`) and just-in-time rationa …
    → Recommended: Add a "HariMu surfaces" paragraph naming the real permissions and where their flows live.
  - `APA-4` [Low] `metadata.test_targets` lists the nonexistent Orbittasks fixtures (`examples/orbittasks-compose`, `examples/orbittasks-xml`, `benchmarks/triggers.jsonl`) — same …
    → Recommended: Re-point test targets at real repo targets or drop the field.
  - `APA-5` [Informational] Content is accurate and complete for its scope (state space, API 13/14 differences, lifecycle ownership, denial recovery). No content change needed beyond APA-1 …
    → Recommended: No change.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/android-permissions-activity-results/SKILL.md`; supporting files per audit: - `references/scenarios.md`: both `rg ... examples` commands (APA-1). - `references/patterns.md`: handoff shortlist (APA-2). - `scripts/run_examples.sh`: echo-only script with the same broken commands (APA-1 class). - `agents/openai.yaml`: malformed . No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Workflow steps 1–5 (start from the capability, choose the contract, model the full state space, account for API-level differences, re-check on return from settings; validate rotation/process death/denial recovery) are ordered and complete. - `references/patt
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### android-permissions-security

- **Path:** `.agents/skills/android-permissions-security/SKILL.md` · **Category:** CAT-05 Android security, privacy & compliance · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M2 / L2 / I1 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Later.** The content is technically strong and the links resolve; the fixes are structural (APS-1) and scoping notes (APS-3). Nothing here will mislead an agent into a broken build. ---.
- **Findings (traced by ID):**
  - `APS-2` [Medium] Dead-code branch for this repo: §3 `revokeScopedUriAccess` has an `else` fallback "on API 25 and lower" (`context.revokeUriPermission(uri, ...)`), but HariMu's  …
    → Recommended: Drop the pre-26 branch (or guard the whole snippet with the repo's minSdk) and note minSdk 26.
  - `APS-3` [Low] Applicability gap: the skill's core scenario is partner/family-app IPC (custom signature permissions, `knownSigner` partner certs, `CallerVerifier`, bound-servi …
    → Recommended: Add an applicability note: which sections apply to HariMu today (runtime permissions, Photo Picker, URI grants) vs which are partner-IPC-only.
  - `APS-4` [Low] `CallerVerifier` fallback uses deprecated `GET_SIGNATURES` (suppressed with `@Suppress("DEPRECATION")`, fine) and the "Complete CallerVerifier implementation" f …
    → Recommended: Add a "replace the placeholder hash with the real partner cert digest; a placeholder hash makes every caller unauthorized" warning.
  - `APS-5` [Informational] Near-duplicate with `android-intent-security` §5–7: the `SecureBoundService` / Binder caller-verification / `enforceCallingPermission` material appears in both  …
    → Recommended: No change in Stage 1; flag for Stage 3.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/android-permissions-security/SKILL.md`; supporting files per audit: - `references/android/...` (4 files): no changes needed — genuine docs, all linked correctly. The fixes are inside `SKILL.md` (APS-1–APS-4).. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** Boundary vs `android-intent-security` (P0): the near-duplicate `SecureBoundService`/Binder material (APS-5) is a Stage 3 flag — Stage 6 decides which skill owns it. NO merge is proposed here; the decision needs content evidence and must be recorded, not executed silently in a P2 edit.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Each skill is self-contained and correct on this point — a merge that breaks self-containment would be a regression.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - §1 audit playbook table (vulnerability area → search pattern → risk → remediation) is the most actionable audit guidance in this slice. - Caller-identity rules are correct and consistent with `android-intent-security`: never trust intent extras for identity;
- **What should be moved to supporting files, if applicable:** None.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### android-security-best-practices

- **Path:** `.agents/skills/android-security-best-practices/SKILL.md` · **Category:** CAT-05 Android security, privacy & compliance · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M2 / L2 / I0 — **4 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Later.** Content is sound; the fixes are grep targets, handoffs, and a grounding paragraph. ---.
- **Findings (traced by ID):**
  - `ASB-1` [Medium] Example commands grep a nonexistent directory: happy path `rg -n "android:exported
    → Recommended: android:permission
  - `ASB-2` [Medium] Handoffs `android-modernization-upgrade` and `android-ci-cd-release-playstore` don't exist (nearest: `agp-9-upgrade`, `release-pipeline`). Same dead-handoff def …
    → Recommended: Retarget to existing skills.
  - `ASB-3` [Low] No HariMu grounding: the skill never mentions the existing `network_security_config.xml`, `allowBackup="false"`, the FileProvider authority, or the `harimu://oa …
    → Recommended: Add a "HariMu surfaces" paragraph naming the manifest, the network config, and the FileProvider.
  - `ASB-4` [Low] "Play Integrity ... as one layer in backend risk evaluation" — Play Integrity is not integrated in the app and there is no backend verdict-verification path; th …
    → Recommended: Note the integration status (not integrated; backend verification required before relying on it).
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/android-security-best-practices/SKILL.md`; supporting files per audit: - `references/scenarios.md`: both `rg ... examples` commands (ASB-1). - `references/patterns.md`: handoff shortlist (ASB-2). - `scripts/run_examples.sh`: echo-only script with the same broken commands (ASB-1 class). - `agents/openai.yaml`: malformed . No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Workflow order is right: inventory attack surface → remove avoidable risk → lock remaining boundaries → review regression-prone surfaces (WebView bridges, backup/extraction, cleartext, logs) → validate release posture + document residual risk. - `references/
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### anr-audit-and-fix

- **Path:** `.agents/skills/anr-audit-and-fix/SKILL.md` · **Category:** CAT-04 Android testing, verification & performance · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M3 / L2 / I1 — **6 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Now** — findings 1–3 are small, safe doc fixes. ---.
- **Findings (traced by ID):**
  - `1` [Medium] Frontmatter says `license: Complete terms in LICENSE.txt`, but no `LICENSE.txt` exists in the skill directory (only SKILL.md + 3 references).
    → Recommended: Add the license file or correct the frontmatter.
  - `2` [Medium] `references/trace_analysis_guide.md` line 2 links the report template to an external URL (`https://developer.android.com/agents/skills/performance/anr-audit-and …
    → Recommended: Link to the local file.
  - `3` [Medium] `references/anr_trace_report_template.md` has malformed markup the agent is told to use as a format: stray `</span>` in the Overview line (`**`<APP_DEFECT …>`** …
    → Recommended: b>ypassed").
  - `4` [Low] No level-1 (`# `) heading in SKILL.md (Stage 0 structural note; the file starts with the routing text).
    → Recommended: Add `# ANR audit and fix`.
  - `5` [Low] Android 17 / compileSdk 37 detection guidance (`View#registerCalledFromWrongThreadListener`, compat flag `ENFORCE_THREAD_CHECKS_ON_VIEW_ROOT_IMPL_APIS`) is ahea …
    → Recommended: Note the minimum SDK requirement and that the repo is currently on 36.
  - `6` [Informational] The Sync Barrier Leak mechanism (ViewRootImpl internals, `mTraversalBarrier` overwrite) is highly specific platform internals; not verified against AOSP in this …
    → Recommended: No change; re-verify against AOSP before relying on the mechanism description in Stage 8.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/anr-audit-and-fix/SKILL.md`; supporting files per audit: - `references/anr_trace_report_template.md`: fix malformed markup (finding 3). - `references/trace_analysis_guide.md`: fix template link (finding 2). - Add `LICENSE.txt` or fix frontmatter (finding 1).. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Two-path routing (static audit vs trace diagnosis) with explicit reference files. - Risk guide's dismissal discipline ("Dismiss unproven candidates", dismissed list with reasons) and the Sync Barrier Leak treatment. - Trace guide's verdict precedence and the
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### antislop-code

- **Path:** `.agents/skills/antislop-code/SKILL.md` · **Category:** CAT-10 Quality guardrails / anti-slop · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: S**
- **Current state and evidence:** audit findings C0 / H0 / M1 / L1 / I0 — **2 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Now** — finding 1 is a one-line path fix, same edit across the antislop family. ---.
- **Findings (traced by ID):**
  - `1` [Medium] "Read together with `antislop.md` (the core)" — no file named `antislop.md` exists anywhere in the repo. The core is `.agents/skills/antislop/SKILL.md`. Same br …
    → Recommended: Change to `../antislop/SKILL.md` in all five sub-skills (and in the core's own R-02 carve-out, which cites the upstream path `skills/antislop-copywriting/SKILL. …
  - `2` [Low] "The Over-Explained Comment" fix says "Drop the issue number, the version history, and the reasoning chain" — mild tension with the preserve-list (workarounds/h …
    → Recommended: Clarify that issue numbers may stay when they are the only pointer to the constraint.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/antislop-code/SKILL.md`; supporting files per audit: None — SKILL.md only.. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** S (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Tell/Why/Fix shape with governing core rule cited (R-31, verified to exist in the core). - Preserve-list with a concrete must-stay example (Stripe webhook retry comment). - The "value is not length" paragraph — guards against over-trimming valuable comments.
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### antislop-copywriting

- **Path:** `.agents/skills/antislop-copywriting/SKILL.md` · **Category:** CAT-10 Quality guardrails / anti-slop · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: S**
- **Current state and evidence:** audit findings C0 / H0 / M1 / L0 / I1 — **2 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Now** for finding 1 (path fix). **Not at all** for finding 2 unless Stage 3 scopes the skill. ---.
- **Findings (traced by ID):**
  - `1` [Medium] "Read together with `antislop.md` (the core)" — no such file exists in the repo; the core is `.agents/skills/antislop/SKILL.md`.
    → Recommended: Change to `../antislop/SKILL.md`.
  - `2` [Informational] Web/marketing-copy focus (landing pages, CTAs, social posts). HariMu is an Android app with Indonesian in-app strings; the skill gives no guidance on applying c …
    → Recommended: Add a one-line scope note on where the rules apply for this repo, or leave as generic guidance (Stage 3 decision).
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/antislop-copywriting/SKILL.md`; supporting files per audit: None — SKILL.md only.. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** S (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Pattern catalog depth and the Before/After discipline. - Anti-overreach sections ("Look for clusters, not isolated tells", "Signs of human writing"). - "Never invent facts" (R-17/R-36/R-38) and "Do not over-sterilize" (R-37) as governing rules. - Checklist a
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### antislop-human

- **Path:** `.agents/skills/antislop-human/SKILL.md` · **Category:** CAT-10 Quality guardrails / anti-slop · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M3 / L1 / I0 — **4 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Now** for findings 1–2. **Later** for findings 3–4 (needs a scope decision: web-only vs Compose adaptation). ---.
- **Findings (traced by ID):**
  - `1` [Medium] "Read together with `antislop.md`" — no such file exists; core is `.agents/skills/antislop/SKILL.md`.
    → Recommended: Change to `../antislop/SKILL.md`.
  - `2` [Medium] MCP tool claim is unwired: "call the `check_contrast` tool... Only the Claude plugin ships this tool" — but the skill ships no plugin manifest or registration i …
    → Recommended: Either add the plugin manifest + registration steps, or drop the MCP paragraph and document the script path for this repo.
  - `3` [Medium] Entirely web techniques (CSS `:focus-visible`, `outline: none`, `cursor: pointer`, `prefers-reduced-motion`, `<html lang>`, skip links, Tailwind preflight) for  …
    → Recommended: Add a Compose-mapping note or mark the skill web-only and route Android a11y work to `android-accessibility`.
  - `4` [Low] Tap target minimum given as 44×44 px (R-03, web); Android's minimum is 48dp, and HariMu itself enforces 48dp (UniversalConverterTest compact test). Unit/standar …
    → Recommended: State both standards with the platform condition.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/antislop-human/SKILL.md`; supporting files per audit: - `contrast-mcp.py`: valid Python (parsed), but needs registration/startup documentation or removal of the MCP claim (finding 2). `contrast-check.py`: verified working, no change. - `references/A11Y-PATTERNS.md`, `references/WCAG.md`: no changes need. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Contrast checker in four layers (MCP, script, formula, table) — script verified by execution; formula states the 0.03928 threshold and unrounded-comparison rule correctly. - `references/WCAG.md` (full 2.2 criterion list by level) and `references/A11Y-PATTERN
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### antislop-ui

- **Path:** `.agents/skills/antislop-ui/SKILL.md` · **Category:** CAT-10 Quality guardrails / anti-slop · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: S**
- **Current state and evidence:** audit findings C0 / H0 / M2 / L1 / I0 — **3 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Now** for finding 1. **Later** for finding 2 (needs a design-source decision). ---.
- **Findings (traced by ID):**
  - `1` [Medium] "Read together with `antislop.md`" — no such file exists; core is `.agents/skills/antislop/SKILL.md`.
    → Recommended: Change to `../antislop/SKILL.md`.
  - `2` [Medium] "pull the palette from `DESIGN.md` or the product's own identity" — no `DESIGN.md` exists anywhere in the repo; the core's R-37 likewise requires `DESIGN.md` or …
    → Recommended: Name the actual design source (or record that none exists and R-37's "draft without direction" path applies).
  - `3` [Low] Mostly web-only (HTML/CSS/JS, `fetchpriority`, Lucide, Tailwind preflight); only the "App & Dashboard" section transfers directly to Compose screens.
    → Recommended: Add a scope note; leave content as-is.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/antislop-ui/SKILL.md`; supporting files per audit: - `references/CORE-WEB-VITALS.md`, `references/WEB-BASELINE.md`: no changes needed (both read in full; accurate, correctly attributed to Addy Osmani web-quality-skills, MIT license file present).. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** S (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Pattern catalog with dose caps (glass 1–2 elements, glow 1–2, accent at the key moment only). - App/dashboard patterns — directly applicable to HariMu's tool screens. - R-40 handling: thresholds live in the reference, "Never report a number that was not meas
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### cloudflare-deploy

- **Path:** `.agents/skills/cloudflare-deploy/SKILL.md` · **Category:** CAT-12 Cloudflare edge platform · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: L**
- **Current state and evidence:** audit findings C0 / H0 / M2 / L2 / I1 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Later** for findings 1, 2, 4 (repo anchoring + read-order guidance). **Not at all** for finding 5 (Stage 3). ---.
- **Findings (traced by ID):**
  - `1` [Medium] No HariMu anchoring: never mentions `backend/ai-gateway`, its `wrangler.toml` (`harimu-ai-gateway`, account id, `AI`/`JOBS`/`ARTIFACTS` bindings), or that deplo …
    → Recommended: Add a repo-anchoring preamble naming `backend/ai-gateway` and its deploy command.
  - `2` [Medium] Decision trees and index reference bare directories (`workers/`, `kv/`, `d1/`, ...) with no file, and nothing says which of the ~5 files per product (README/api …
    → Recommended: Reference `references/<product>/README.md` explicitly and state the read order (README first, then the one file matching the task).
  - `3` [Low] "rerun with `sandbox_permissions=require_escalated`" is a Codex-sandbox-specific flag, presented without an environment condition; meaningless in other harnesse …
    → Recommended: Condition it on the harness or generalize to "escalate network permissions if the sandbox blocks the deploy".
  - `4` [Low] 307 reference files (~46k lines) with no context-budget guidance; an agent loading whole product directories could blow context.
    → Recommended: Add "read README first, then only the file for the task" guidance.
  - `5` [Informational] Reference library overlaps heavily with the `cloudflare` skill's `references/` for the same products at different depth (e.g. `kv/README.md` 15 lines in `cloudf …
    → Recommended: No change in Stage 1; flag for Stage 3.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/cloudflare-deploy/SKILL.md`; supporting files per audit: - Spot-checked `references/wrangler/auth.md` (read in full) and `references/workers/README.md` (head): accurate, no changes needed. The 307-file library was sampled, not read in full — full content audit of every reference file is out of proportion f. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** Index/retrieval rule for the 307-file `references/` dump is Stage 6 work (Standard §4.2) — repo anchoring + read-order guidance first. Do NOT attempt the index in the same edit as the anchoring.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** L (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** The 306-unlinked-files figure is a Stage 0 preliminary filename-match check, not proof of non-use — the implementing batch must confirm how the entrypoint instructs retrieval before treating files as dead weight.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Decision trees (run code / store data / AI / networking / security / media / IaC) — all targets verified to exist with README.md. - Auth section: `npx wrangler whoami` verification, `wrangler login` vs `CLOUDFLARE_API_TOKEN`, minimal-permissions table in `re
- **What should be moved to supporting files, if applicable:** None. The dump is not deleted (it is a reference library, not dead weight, once indexed) and not split.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### cloudflare-workers-ai

- **Path:** `.agents/skills/cloudflare-workers-ai/SKILL.md` · **Category:** CAT-12 Cloudflare edge platform · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M5 / L2 / I0 — **7 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Now** for findings 2–3 (link templates/references; note the Hono prerequisite). **Later** for findings 4–5 (catalog/pricing freshness). ---.
- **Findings (traced by ID):**
  - `1` [Medium] Header states "Dependencies: cloudflare-worker-base (for Worker setup)" — no such skill exists in the repo.
    → Recommended: Remove or retarget to `cloudflare-worker-dev`.
  - `2` [Medium] Patterns 1–4 and all 5 `.ts` templates use Hono (`app.post`, `c.req.json`, `c.env`, `c.json`; templates start `import { Hono } from 'hono'`), but Hono is not a  …
    → Recommended: Rewrite patterns/templates for the plain-Worker style, or declare Hono as a prerequisite.
  - `3` [Medium] `templates/` (6 files) and `references/best-practices.md` + `references/models-catalog.md` are never linked from SKILL.md (grep: zero `templates/` or `reference …
    → Recommended: Add a templates/references index to SKILL.md.
  - `4` [Medium] Model catalog omits the repo's actual models: no TTS section (`@cf/deepgram/aura-1`) and no STT section (`@cf/openai/whisper`), although `wrangler.toml` uses bo …
    → Recommended: Add TTS/STT sections matching `wrangler.toml`; prune or mark legacy models.
  - `5` [Medium] Version-sensitive numbers with no freshness check: "Last Updated: 2025-10-21", rate limits per model, neuron pricing ($0.011/1,000 neurons), "Latest Versions: w …
    → Recommended: Add a freshness note + link to the live models/pricing pages.
  - `6` [Low] "Workers: 30s CPU default, 5m max" (Production Checklist) and "Risk of Worker timeout (30s default)" (`references/best-practices.md`) conflate CPU-time with wal …
    → Recommended: State CPU-time vs wall-clock explicitly.
  - `7` [Low] `env.AI.gateway('my-gateway')` / `env.AI.aiGatewayLogId` API surface — unverified in this audit (not confirmed from repo or docs in this pass). Labelled unverif …
    → Recommended: Verify against current Workers AI docs before relying on it.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/cloudflare-workers-ai/SKILL.md`; supporting files per audit: - `references/best-practices.md` (524 lines, read head + structure): substantive, link it (finding 3); fix the 30s wording (finding 6). - `references/models-catalog.md` (245 lines): add TTS/STT, prune legacy (finding 4). - `templates/*.ts` + `templat. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** Description keyword dump (~40 terms) moves to `metadata.keywords`/`tags` (Metadata Guide §3.2) — a frontmatter change, not a body rewrite. Hono prerequisite note (findings 2–3) links to the D-HONO decision.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Catalog/pricing freshness (findings 4–5) rots quickly — the fix must state the check date and the source, not just update numbers.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - API reference (`env.AI.run`, streaming, embeddings, image, vision), model tables, RAG and structured-output patterns, retry-with-backoff, AI Gateway integration. - Relevance to the repo: the Quick Start's `wrangler.jsonc` AI binding matches the repo's `[ai] 
- **What should be moved to supporting files, if applicable:** Keyword dump → `metadata.keywords`. Templates stay in `templates/`.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### compose-animations

- **Path:** `.agents/skills/compose-animations/SKILL.md` · **Category:** CAT-03 Jetpack Compose UI · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: S**
- **Current state and evidence:** audit findings C0 / H0 / M1 / L1 / I1 — **3 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Now** — finding 1 is a two-line link fix. ---.
- **Findings (traced by ID):**
  - `1` [Medium] Two links to `../compose-performance/SKILL.md` (step 5, "When not to use this skill") — skill does not exist; nearest existing skill is `jetpack-compose-perform …
    → Recommended: Retarget to `../jetpack-compose-performance/SKILL.md`.
  - `2` [Low] "route deeper diagnosis to Compose performance" names no existing target; "dedicated libraries for art-based motion" names no library.
    → Recommended: Name the target skill / libraries or drop the pointers.
  - `3` [Informational] No HariMu-specific content (no mention of repo animation usage or test setup). Generic but accurate; acceptable as a general skill.
    → Recommended: No change.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/compose-animations/SKILL.md`; supporting files per audit: - `references/animated-content.md`: read in full; accurate, no changes needed.. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** S (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - API-choice table and the "smallest API that expresses the motion" principle. - AnimatedContent identity guidance and the `contentKey` table in the reference. - `updateTransition` synchronized-values example.
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### compose-component-design

- **Path:** `.agents/skills/compose-component-design/SKILL.md` · **Category:** CAT-03 Jetpack Compose UI · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: S**
- **Current state and evidence:** audit findings C0 / H0 / M1 / L1 / I0 — **2 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: **Now** — finding 1 is a link fix. ---.
- **Findings (traced by ID):**
  - `1` [Medium] References link to nonexistent files: `modifier-layout.md` step 5 → `../../compose-performance/references/deferred-reads.md`; `modifier-layout.md` "Related" → ` …
    → Recommended: Retarget to the matching `jetpack-compose-performance` references or drop the links.
  - `2` [Low] No verification/failure guidance: the finish condition ("callers can position the component...") has no check (preview, test, or lint) to confirm it.
    → Recommended: Add a verification step (e.g. `@Preview` with sample state, or a semantics assertion).
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/compose-component-design/SKILL.md`; supporting files per audit: - `references/modifier-layout.md`, `references/slot-apis.md`: fix links (finding 1); content otherwise accurate.. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** S (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** - Procedure steps 2–4 (inventory varying regions; root placement; slots over Boolean flags). - `references/modifier-layout.md` (conditional-root rule, `decorateMeasureConstraints` example) and `references/slot-apis.md` (optional-slot semantics, scope-receiver 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### compose-ui-testing-patterns

- **Path:** `.agents/skills/compose-ui-testing-patterns/SKILL.md` · **Category:** CAT-03 Jetpack Compose UI · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M2 / L1 / I1 — **4 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: now** for finding 1 (one-line link fix); **later** for findings 2–3. ---.
- **Findings (traced by ID):**
  - `1` [Medium] Broken sibling-skill link: "For focus graphs, restoration and key handlers, see [focus navigation](../compose-focus-navigation/SKILL.md)" — `.agents/skills/comp …
    → Recommended: Retarget the link to the existing `jetpack-compose-performance` focus content, or to `compose-state-and-effects`, or delete the link and inline the minimum focu …
  - `2` [Medium] "Keep tool-specific commands in the repository runbook." No runbook exists in the repo (`docs/` listing has no runbook file; the only occurrence of "runbook" in …
    → Recommended: Either create `docs/` runbook for Compose test commands or replace the sentence with the concrete commands (e.g. `./gradlew testDebugUnitTest`).
  - `3` [Low] The screenshot/baseline-recording section never names the recording tool. The repo has no Paparazzi or other screenshot-baseline infrastructure (grep for Papara …
    → Recommended: Name the tool the repo actually uses (or state that none is configured and recording claims must be marked unverifiable).
  - `4` [Informational] No `metadata` block (no version, author, or last-reviewed date).
    → Recommended: Add `metadata.version` / `last-reviewed` per whatever convention Stage 2 adopts.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/compose-ui-testing-patterns/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### durable-objects

- **Path:** `.agents/skills/durable-objects/SKILL.md` · **Category:** CAT-12 Cloudflare edge platform · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: S**
- **Current state and evidence:** audit findings C0 / H0 / M1 / L1 / I1 — **3 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: not at all** for HariMu now; revisit if Durable Objects are adopted. ---.
- **Findings (traced by ID):**
  - `1` [Medium] No local consumer: `backend/ai-gateway/wrangler.toml` declares no `durable_objects` bindings and `backend/ai-gateway/src` contains no Durable Object code (grep  …
    → Recommended: No content change needed; note as "no current in-repo use" in the catalogue (Stage 2/9) so it is not mistaken for active HariMu infrastructure.
  - `2` [Low] `references/rules.md` is 19 lines and mostly a link table that restates what SKILL.md already says; `references/skill-feedback.md` is byte-identical in purpose  …
    → Recommended: Either expand `rules.md` with repo-independent rules or fold it into SKILL.md; extract the feedback template to one shared location if Stage 2 allows it.
  - `3` [Informational] External doc links were not fetched in this audit, so the retrieval table's URLs are unverified here (they are canonical `developers.cloudflare.com` paths, plau …
    → Recommended: Verify external links in Stage 8.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/durable-objects/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Adoption-conditional: the substantive work is 'not at all for HariMu now' (audit) — Stage 6 does the scope label only; revisit if Durable Objects are adopted (P3/future).
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** S (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** None — scope label only.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### ffmpeg

- **Path:** `.agents/skills/ffmpeg/SKILL.md` · **Category:** CAT-06 Media, on-device AI & ads · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M2 / L2 / I1 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: later** — link fix is trivial and could go now; the Remotion/Android scoping needs a Stage 3 decision. ---.
- **Findings (traced by ID):**
  - `1` [Medium] `reference.md` (173 lines: filter syntax, codec/CRF/preset/container tables, ffprobe patterns) is never linked or named anywhere in `SKILL.md` (grep for `refere …
    → Recommended: Add a "Reference" link/section in SKILL.md pointing at `reference.md`.
  - `2` [Medium] Remotion-centric: "preparing assets for Remotion", `public/demos/…` paths, `out/video.mp4` Remotion render outputs, Remotion `playbackRate` section. The repo ha …
    → Recommended: Add an install/availability check (`ffmpeg -version`, or state the binary must exist) and a short "when to use ffmpeg vs Media3 Transformer" note; scope-label t …
  - `3` [Low] Feedback section: "Create a PR to github.com/digitalsamba/claude-code-video-toolkit" and "updating `.claude/skills/ffmpeg/SKILL.md`". Neither path exists in thi …
    → Recommended: Point feedback at this repo's path and contribution process.
  - `4` [Low] Platform limits table (Twitter/X 140s, Instagram Reels 90s, TikTok 10 min, YouTube 12 h) is undated — no version or last-reviewed date anywhere in the skill — s …
    → Recommended: Add `last-reviewed` metadata and a "verify limits before publishing" note.
  - `5` [Informational] No workflow preconditions (input validation, output overwrite behaviour — `-y`/`-n` only appear in the reference, not the main recipes) and no stop condition.
    → Recommended: Add a 3-line "before you run" check (input exists, output path, overwrite policy).
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/ffmpeg/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### gateway-workers

- **Path:** `.agents/skills/gateway-workers/SKILL.md` · **Category:** CAT-12 Cloudflare edge platform · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M3 / L1 / I0 — **4 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: now** for finding 1 (one-line link fix); **later** for findings 2–4. ---.
- **Findings (traced by ID):**
  - `1` [Medium] Broken sibling-skill link: "[cloudflare-one](../cloudflare-one/SKILL.md): Gateway policy design, traffic paths, identity, TLS, and rollout." `.agents/skills/clo …
    → Recommended: Remove the link or point at the Cloudflare One docs / a future skill; do not leave a dead handoff.
  - `2` [Medium] "choose the existing `cf-cli` or `wrangler` skill for project setup and deployment" — no `cf-cli` skill exists in the repo (only `wrangler` and `wrangler-coder` …
    → Recommended: Retarget to the existing `wrangler` skill or add the missing `cf-cli` skill (Stage 3 decision).
  - `3` [Medium] No local consumer: `backend/ai-gateway` is a plain Worker (Workers AI + KV + R2); nothing in the repo is invoked by a Gateway Forward policy, and no Gateway con …
    → Recommended: Catalogue note only (Stage 2/9); no content change needed unless Gateway is adopted.
  - `4` [Low] 43-line entrypoint delegates all substance to external Cloudflare docs (retrieval-first, defensible) but defines no fallback if the docs are unreachable and no  …
    → Recommended: Add one fallback line (work from the skill's own contract summary) and an explicit stop condition.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/gateway-workers/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### google-mobile-ads-validate

- **Path:** `.agents/skills/google-mobile-ads-validate/SKILL.md` · **Category:** CAT-06 Media, on-device AI & ads · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: S**
- **Current state and evidence:** audit findings C0 / H0 / M1 / L1 / I1 — **3 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: not at all** for HariMu unless an ads SDK is introduced. ---.
- **Findings (traced by ID):**
  - `1` [Medium] No local target: no Google Mobile Ads SDK in the repo — no `com.google.android.gms:play-services-ads` / `ads-mobile-sdk` in `gradle/libs.versions.toml` or `app/ …
    → Recommended: Catalogue note only ("no ads integration in HariMu"); no content change unless ads are added.
  - `2` [Low] The SKAdNetwork ID set (`GOOGLE_SKADNETWORK_IDS` in `references/google-skadnetwork-ids.md`) is a hardcoded, version-sensitive list with no last-reviewed date (s …
    → Recommended: Add a last-reviewed date and a "re-check against Google's current list" step.
  - `3` [Informational] No failure-recovery guidance if a check cannot run (e.g. no iOS project present when validating an Android-only repo — the N/A rule covers SKAdNetwork only).
    → Recommended: Add a one-line rule: checks that cannot apply to the project are N/A with a reason, not skipped silently.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/google-mobile-ads-validate/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Adoption-conditional: 'not at all for HariMu unless an ads SDK is introduced' (audit) — Stage 6 does the scope label only.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** S (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** None — scope label only.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### identity-and-signing

- **Path:** `.agents/skills/identity-and-signing/SKILL.md` · **Category:** CAT-07 Build, CI & release · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M1 / L2 / I1 — **4 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: later** — scoping + the `accounts-and-tax` fix; nothing here blocks current Android work. ---.
- **Findings (traced by ID):**
  - `1` [Medium] iOS-heavy for an Android-only app: App IDs, entitlements, `codemagic-cli-tools`, `codesign -d --entitlements - "path/to/Runner.app"` (a Flutter artifact path),  …
    → Recommended: Scope-label the iOS sections (or split); fix the `accounts-and-tax` reference to an existing skill or inline the API-key guidance.
  - `2` [Low] The Android section does not reference the repo's existing signing convention: `app/build.gradle.kts` already reads `keystore.properties` or `HARIMU_KEYSTORE_*` …
    → Recommended: Point the Android section at the existing `keystore.properties` / `HARIMU_KEYSTORE_*` convention.
  - `3` [Low] `scripts/verify-links.sh` uses `set -u` with positional `$1`/`$2`/`$3` and no argument check — invoked with missing args it dies with an unbound-variable error  …
    → Recommended: Add a 3-line argument guard printing usage.
  - `4` [Informational] No `metadata` block (no version / last-reviewed); templates correctly use placeholders rather than real IDs.
    → Recommended: Add metadata per Stage 2 convention.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/identity-and-signing/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### impeccable

- **Path:** `.agents/skills/impeccable/SKILL.md` · **Category:** CAT-09 Design, UX & content · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M3 / L2 / I1 — **6 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: later** — except finding 1, which should be decided before the skill is invoked (download-and-execute decision). ---.
- **Findings (traced by ID):**
  - `1` [Medium] Step 1 runs `<skill-base-dir>/scripts/impeccable context`; the launcher "runs a self-contained binary that ships next to it or is downloaded once on first run". …
    → Recommended: Document the download + checksum verification explicitly (verify against `engine-checksums.txt` before executing), or vendor/pin the binary; decide before any a …
  - `2` [Medium] Step 1 "loads PRODUCT.md and DESIGN.md" — neither file exists in the repo root. For HariMu the context load finds nothing; the skill routes missing context thro …
    → Recommended: Note the repo's actual design sources as the fallback context, or create PRODUCT.md/DESIGN.md via `init`/`document` before first use.
  - `3` [Medium] Two version numbers with no stated relationship: frontmatter `metadata.version: 4.11.1` vs `scripts/VERSION` containing `0.1.31`. An agent cannot tell which ver …
    → Recommended: State which version is authoritative (or align them).
  - `4` [Low] No level-1 (`# `) heading in the entrypoint (Stage 0 structural check). Also, reference files not in the Commands table — `reference/component-review.md`, `refe …
    → Recommended: Add an H1 and a reference index (or a "further reading" table) in SKILL.md.
  - `5` [Low] 69 files is the largest supporting set in the slice; no index/README maps the 50 reference files to commands. (Mitigated: the Commands table links each command  …
    → Recommended: Add a one-paragraph map or rely on the Commands table; no structural change needed.
  - `6` [Informational] Mechanical link check over SKILL.md + all references: no broken local links found. `agents/*.toml` sub-agent definitions are present and internally consistent ( …
    → Recommended: No change.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/impeccable/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** DECISION D-IMPEC (Stage 6 gate): download-and-execute decision for its scripts (finding 1) — decide before the skill is invoked. The Compose/Android adaptation note does not wait for it.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** 12 scripts + 50 reference files with a thin router — the router must link every file it routes to (Standard §2 shape C); do not fix by deleting unlinked files without checking whether the router loads them by directory convention.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None. `reference/` (singular, 50 files) is grandfathered — do NOT rename it to `references/` (Standard §4.6).
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### jetpack-compose-performance

- **Path:** `.agents/skills/jetpack-compose-performance/SKILL.md` · **Category:** CAT-03 Jetpack Compose UI · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M2 / L1 / I1 — **4 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: now** for finding 1 (trivial file/metadata fix); **later** for finding 2. ---.
- **Findings (traced by ID):**
  - `1` [Medium] Frontmatter: `license: Complete terms in LICENSE.txt` — no `LICENSE.txt` exists in `.agents/skills/jetpack-compose-performance/` (directory contains only `SKILL …
    → Recommended: Add the LICENSE.txt or correct the frontmatter.
  - `2` [Medium] Version-ahead guidance: "`computedStateOf` vs `derivedStateOf` (Compose 1.13+)" and "`SideEffect(keys)` (Compose 1.12+)". The repo's Compose BOM is `2025.05.00` …
    → Recommended: Add a version-detection step (read the BOM / resolved Compose version) and gate the 1.12+/1.13+ advice on it.
  - `3` [Low] No level-1 (`# `) heading in the entrypoint (Stage 0 structural check). Also, the "Exhaustive Scan" workflow defines no output format and no stop condition — an …
    → Recommended: Add an H1 and a short output contract (findings list + per-finding reference).
  - `4` [Informational] Mechanical link check over SKILL.md + all 9 references: no broken local links. Reference depth is the best in the slice. Note: the skill's "never add `@Immutabl …
    → Recommended: No change.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/jetpack-compose-performance/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### kotlin-backend-jpa-entity-mapping

- **Path:** `.agents/skills/kotlin-backend-jpa-entity-mapping/SKILL.md` · **Category:** CAT-11 Backend & API · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: S**
- **Current state and evidence:** audit findings C0 / H1 / M0 / L1 / I1 — **3 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: not at all** for HariMu code; **later** only to label scope (finding 2 is a one-line edit that can go with the catalogue work). ---.
- **Findings (traced by ID):**
  - `1` [High] No JPA/Hibernate/Spring anywhere in the repo: no `jakarta.persistence`/`javax.persistence`/Spring imports in any `.kt`/`.kts`/`.toml` (grep, excluding `.agents` …
    → Recommended: Catalogue the skill as "no in-repo use — generic reference only" (Stage 2/9); do not apply it to HariMu's Room entities (its `data class` prohibition is wrong f …
  - `2` [Low] The skill never states its own non-applicability boundary (e.g. "do not apply to Room/Android"). An agent could misapply the "never use `data class` for entitie …
    → Recommended: Add a one-line scope note: Spring Data JPA only; not Room.
  - `3` [Informational] Metadata is complete (`author: JetBrains`, `version: "1.0.0"`, `source` URL, Apache-2.0) — the best provenance in the slice.
    → Recommended: No change.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/kotlin-backend-jpa-entity-mapping/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Entirely JPA/Spring; for HariMu code the timing is 'not at all' (audit) — Stage 6 does the scope label (finding 2, one line) only; a rewrite for HariMu is out of scope because there is no HariMu JPA surface.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** S (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Do not 'fix' this skill by inventing a HariMu JPA use case.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### kotlin-tooling-immutable-collections-0-5-x-migration

- **Path:** `.agents/skills/kotlin-tooling-immutable-collections-0-5-x-migration/SKILL.md` · **Category:** CAT-02 Android platform engineering · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: S**
- **Current state and evidence:** audit findings C0 / H0 / M1 / L1 / I1 — **3 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: not at all** for HariMu unless the library is adopted. ---.
- **Findings (traced by ID):**
  - `1` [Medium] No local trigger: `kotlinx-collections-immutable` appears in no build file or catalog (grep over `.toml`/`.kts`, excluding `.agents`, → empty). The migration ca …
    → Recommended: Catalogue note ("no in-repo use"); fix Step 1 to check the workflows/`gradle` files when the usual docs are absent.
  - `2` [Low] Step 3: "set it to the latest 0.5.x on [Maven Central] (a `-beta` is fine)" — "latest" is unresolved in the text (no version number, no date), so the skill's ke …
    → Recommended: Pin the known-latest version with a date, or keep "latest" and add a last-reviewed date.
  - `3` [Informational] Metadata complete (`author: JetBrains`, `version: "2.4.0"`, Apache-2.0); all three links (KEEP-0459, 0.5.0-MIGRATION.md, Maven Central) are canonical upstream U …
    → Recommended: No change.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/kotlin-tooling-immutable-collections-0-5-x-migration/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Adoption-conditional: 'not at all unless the library is adopted' (audit) — Stage 6 does the scope label only. The skill name is grandfathered (version in the name is its identity — Metadata Guide §2.2).
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** S (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** None — scope label only. Do not rename the skill.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### litert-runtime

- **Path:** `.agents/skills/litert-runtime/SKILL.md` · **Category:** CAT-06 Media, on-device AI & ads · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M2 / L1 / I1 — **4 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: later** for finding 1; **not at all** for adoption. ---.
- **Findings (traced by ID):**
  - `1` [Medium] Two dead references: "suggest the `litert-lm` skill" (for `.litertlm` generative models) — no `litert-lm` skill exists in the repo; and frontmatter `license: Co …
    → Recommended: Remove/retarget the `litert-lm` pointer; add LICENSE.txt or fix the frontmatter.
  - `2` [Medium] No local consumer: no `.tflite` model in `app/src`, no `litert`/`play-services-litert`/`org.tensorflow` dependency or import anywhere in the app. HariMu's AI is …
    → Recommended: Catalogue note only ("no on-device inference in HariMu"); no content change unless on-device AI is adopted.
  - `3` [Low] Step 1 fallback: "Switch to the bundled runtime only when that build reports `Could not find com.google.android.gms:play-services-litert:17.0.0`" — the skill in …
    → Recommended: Prefer a catalog/availability check before the build-probe fallback.
  - `4` [Informational] All 4 references exist and are linked (`play-services.md`, `migration.md`, `verify.md`, `android/google/play/on-device-ai.md`); mechanical link check clean.
    → Recommended: No change.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/litert-runtime/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Adoption-conditional for the LiteRT surface; Stage 6 does finding 1 (licence line) + scope note. Licence line: restore the file or drop the line.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** None.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### play-store-review

- **Path:** `.agents/skills/play-store-review/SKILL.md` · **Category:** CAT-05 Android security, privacy & compliance · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M4 / L2 / I0 — **6 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: later.** Nothing here will break a build; D-30/D-32 matter at the next Play submission, not today. D-29 is a one-line metadata fix that can ride along. ---.
- **Findings (traced by ID):**
  - `D-29` [Medium] `.claude-plugin/marketplace.json` describes a different skill: `"name": "app-store-review"`, owner `safaiyeh`, "Apple App Store Review Guidelines skill for Clau …
    → Recommended: Replace `marketplace.json` with one that names `play-store-review` (or delete it if the marketplace entry is managed upstream).
  - `D-30` [Medium] Target-API guidance is stale and self-contradictory. `rules/7-app-quality-and-vitals.md:8` says "target API level 35/Android 15 by August 31, 2025"; the checkli …
    → Recommended: Update §7.1 to the current Play target-API requirement with a dated "verified on" note, and make the checklist cite the same number.
  - `D-31` [Medium] `rules/1-restricted-content.md:63`: "By January 2026, developers collecting age data… must strictly rely on the official Age Signals API data." It is now 2026-1 …
    → Recommended: Re-verify §1.5 and the "As of 2025" claims against current Play policy, add a `last_reviewed` / policy-as-of date, and schedule periodic re-verification (policy …
  - `D-32` [Medium] No HariMu scoping. The app has no Play Billing, no ads, no subscriptions, no UGC (grep for `billing
    → Recommended: playcore` in `app/src/main` returns nothing; manifest declares media/recording/notification permissions only). Yet billing/subscription sections dominate the sk …
  - `D-33` [Low] SKILL.md claims the skill "covers EVERY major policy point" — an overclaim: there is no dated policy snapshot, no section on AI-generated content, account delet …
    → Recommended: Soften to "covers the major policy areas listed below" and cross-link the production-access reference.
  - `D-34` [Low] `KULLANIM_KILAVUZU.md` (Turkish usage guide, 57 lines) duplicates the README and is not linked from `SKILL.md` or the README; a non-Turkish reader has no signal …
    → Recommended: Link it from the README (or delete it if Turkish docs are out of scope for this repo).
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/play-store-review/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### privacy-and-declarations

- **Path:** `.agents/skills/privacy-and-declarations/SKILL.md` · **Category:** CAT-05 Android security, privacy & compliance · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M2 / L2 / I1 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: later.** The Play half is usable today; D-35/D-36 matter when the next Data Safety / privacy review is actually run. ---.
- **Findings (traced by ID):**
  - `D-35` [Medium] iOS-heavy for an Android-only repo. Sections 2 (Apple App Privacy), 5 (Privacy manifest / `PrivacyInfo.xcprivacy`), 6 (export compliance / Info.plist), plus Hea …
    → Recommended: Add a scope header ("HariMu is Android-only: §3, §4, §8 apply; §2, §5, §6 are iOS-only and do not apply") or split the iOS material into a reference file.
  - `D-36` [Medium] `scripts/scan-sdks.mjs` does not read `gradle/libs.versions.toml` — the repo's dependency authority. Its `lockFiles` list includes `app/build.gradle.kts` (which …
    → Recommended: Add `gradle/libs.versions.toml` (and `app/build.gradle.kts` catalog refs) to the scan; document that the script's Flutter/iOS lock list does not apply to HariMu …
  - `D-37` [Low] The skill tells the agent to save the inventory as `docs/privacy-inventory.md` and keep the Data Safety CSV at `store/data-safety.csv`. Neither exists, and `sto …
    → Recommended: Cross-link `docs/PLAY-CHECKLIST.md` as the starting point for the Play half; note `store/` must be created.
  - `D-38` [Low] `templates/PrivacyInfo.xcprivacy` ships example collected-data types (email address, linked, App Functionality) as if they were the app's answers. A careless ag …
    → Recommended: Replace example data-type entries with clearly-marked placeholders (e.g. `NSPrivacyCollectedDataType…` commented out) or add a "do not ship as-is" header.
  - `D-39` [Informational] No version, `last_reviewed`, or policy-as-of date in frontmatter (only `name` + `description`). Privacy rules change yearly; the skill will rot silently.
    → Recommended: Add `metadata.last_reviewed` and a policy-as-of note (Stage 2).
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/privacy-and-declarations/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### r8-analyzer

- **Path:** `.agents/skills/r8-analyzer/SKILL.md` · **Category:** CAT-07 Build, CI & release · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: S**
- **Current state and evidence:** audit findings C0 / H0 / M2 / L2 / I1 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: now for D-40** (a broken command in the only path this repo can use — one-word fix); **later for D-41/D-42**. ---.
- **Findings (traced by ID):**
  - `D-40` [Medium] Path B's core command is not a valid Gradle invocation. `references/FULL_BUILD_CONFIG_ANALYZER.md:78`: `./gradlew :<module>:minify<Variant>WithR8 --rerun --no-b …
    → Recommended: Change `--rerun` to `--rerun-tasks` in `FULL_BUILD_CONFIG_ANALYZER.md` (and check the same string anywhere else in the skill).
  - `D-41` [Medium] Frontmatter: `license: Complete terms in LICENSE.txt`. There is no `LICENSE.txt` in `.agents/skills/r8-analyzer/` (directory contains only `SKILL.md`, `referenc …
    → Recommended: Add the upstream `LICENSE.txt` or change the frontmatter to name the actual license (Apache-2.0, per the Google Android-skills origin) with a URL.
  - `D-42` [Low] Path A (AGP ≥ 9.3.0, standalone `analyzeReleaseR8Config` task) does not apply to this repo (AGP 9.1.1), and `REPORT_FORMAT.md` §1 still frames the default advic …
    → Recommended: Add one line: Path A is unavailable below AGP 9.3; the AGP upgrade is out of scope for this analysis unless the owner approves it.
  - `D-43` [Low] The vendored doc `references/android/topic/performance/app-optimization/enable-app-optimization.md` (263 lines) is a copy of an Android developer page ("View on …
    → Recommended: Stamp vendored docs with source URL + retrieval date, or link instead of vendoring (Stage 2 convention).
  - `D-44` [Informational] `analyze.py`/`convert_pb_to_json.py` require `protobuf>=6.33.4` (`keep_radius_pb2.py` validates runtime version 6.33.4). The requirement is stated consistently  …
    → Recommended: No change.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/r8-analyzer/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** S (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### requesting-code-review

- **Path:** `.agents/skills/requesting-code-review/SKILL.md` · **Category:** CAT-08 Debugging & engineering method · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M2 / L2 / I1 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: later.** The template is usable today if the dispatcher adapts the mechanics; the fixes are small and can ride with the Stage 3 plan. ---.
- **Findings (traced by ID):**
  - `D-50` [Medium] The worked example references `docs/superpowers/plans/deployment-plan.md` ("PLAN_OR_REQUIREMENTS: Task 2 from docs/superpowers/plans/deployment-plan.md"). `docs …
    → Recommended: Retarget the example at a real HariMu plan/requirements location (or a generic placeholder that is labelled as such), and name the actual review trigger used in …
  - `D-51` [Medium] "Dispatch a `general-purpose` subagent, filling the template at [code-reviewer.md](code-reviewer.md)" — `general-purpose` is a Claude Code subagent type; this e …
    → Recommended: Name the mechanism for the actual agent system (or "dispatch a reviewer subagent via the harness's subagent tool with this prompt").
  - `D-52` [Low] `BASE_SHA=$(git rev-parse HEAD~1)` is fragile: it breaks on merge commits, squashed history, and the first commit; the alternative (`git merge-base origin/main  …
    → Recommended: grep "Task 1"` to find the base — grep over log subjects is unreliable.
  - `D-53` [Low] No repo-specific review criteria: nothing about HariMu's architecture docs (`01-ARSITEKTUR.md`, `02-KATALOG-FITUR.md`), the Harness/CI gate, ktlint/detekt, or t …
    → Recommended: Add a "HariMu review checklist" pointer (architecture docs + CI green + no test-weakening).
  - `D-54` [Informational] No frontmatter metadata beyond `name`/`description` (no version, no `last_reviewed`). The template is stable enough that this matters little.
    → Recommended: Add a version when the skill is next touched (Stage 2).
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/requesting-code-review/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** Save-path decision D-PLANS (see `writing-plans`) — decide once, apply to both.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Preserve `code-reviewer.md`'s 'Declined to judge' list verbatim (Standard §0 principle 1). The reviewer template is read-only — do not let the edit add subagent-spawning or implementation duties to the reviewer.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### source-driven-development

- **Path:** `.agents/skills/source-driven-development/SKILL.md` · **Category:** CAT-02 Android platform engineering · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M1 / L2 / I1 — **4 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: now for D-55** (dead reference, one line); **later for D-56/D-57**. ---.
- **Findings (traced by ID):**
  - `D-55` [Medium] Step 2.5: "See `../../references/android-cli-reference.md`." Resolved from `.agents/skills/source-driven-development/` that is `.agents/references/android-cli-r …
    → Recommended: Point at the real documentation — the `android-cli` skill (`android docs` is documented there: `android docs [-h] [COMMAND]` with `fetch`/`search` subcommands,  …
  - `D-56` [Low] Step 1's example `build.gradle.kts` shows `compileSdk = 37 // Android 17; requires AGP 9.1.1+`, `targetSdk = 37`, Compose BOM `2025.01.00`, Room `2.7.0`. The re …
    → Recommended: Mark the example as illustrative with the repo's real values alongside, or replace with the repo's actual `app/build.gradle.kts` values.
  - `D-57` [Low] Steps 2.4–2.5 assume the `android` CLI is installed and a running Android Studio is available (`android studio version-lookup …`, `android docs fetch kb://…`).  …
    → Recommended: Add a precondition check ("if `android` CLI is not installed, use the fallback: official release-notes pages") — the fallback is already mentioned for version-l …
  - `D-58` [Informational] The skill is Android-generic with no HariMu mapping (which libraries this repo actually uses — Room, Hilt, Retrofit, Coil, Media3 — and their pinned versions in …
    → Recommended: Optionally add a one-line pointer to the version catalog as the first thing to read.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/source-driven-development/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### systematic-debugging

- **Path:** `.agents/skills/systematic-debugging/SKILL.md` · **Category:** CAT-08 Debugging & engineering method · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M2 / L2 / I1 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: later.** The process is sound and usable today; D-59/D-60 are adaptation work for the P1 batch, not blockers — the agent can still follow the phases without the named sub-skills. ---.
- **Findings (traced by ID):**
  - `D-59` [Medium] Phase 4 requires skills that don't exist: step 1 "Use the `superpowers:test-driven-development` skill for writing proper failing tests", step 3 "Use the `superp …
    → Recommended: Replace with in-repo equivalents (`android-testing` exists and covers test-first work; a verification checklist can be inlined) or drop the skill names and keep …
  - `D-61` [Low] Red Flags section says "If 3+ fixes failed: Question the architecture (see Phase 4.5)". There is no Phase 4.5 — the rule lives in Phase 4, step 5 ("If 3+ Fixes  …
    → Recommended: Change "(see Phase 4.5)" to "(see Phase 4, step 5)".
  - `D-62` [Low] Impact claims are unattributed anecdotes from another codebase: "From debugging session (2025-10-03)… 1847 tests passed, zero pollution", "Pass rate: 60% → 100% …
    → Recommended: Label the examples as originating from the Lace codebase/session (2025-10-03) so a reader doesn't mistake them for HariMu evidence.
  - `D-63` [Informational] The skill is long and absolute in tone ("Violating the letter of this process is violating the spirit of debugging", "MUST complete each phase before proceeding …
    → Recommended: Add a proportionality note (trivial/obvious fixes still get Phase 1-lite: reproduce + check the diff). Stage 2/3 call.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/systematic-debugging/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** D-59/D-60 provenance port (TypeScript/Node examples, `superpowers:*` mechanics → in-repo equivalents) is the P2 work. `investigation-mode` (P0) already retargets to this skill's `root-cause-tracing.md` — that retarget does not depend on this P2 edit.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** The Iron Law, four phases, and '3+ fixes failed → question the architecture' rule are the best process material in the collection — preserve them verbatim. The defects are provenance, not structure.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** The four technique files stay as top-level files (grandfathered, Standard §4); the TypeScript example is labelled with its provenance or ported — not silently deleted.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### ui-visual-composition

- **Path:** `.agents/skills/ui-visual-composition/SKILL.md` · **Category:** CAT-09 Design, UX & content · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M1 / L2 / I1 — **4 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: later.** Design guidance is usable today; D-64 is the only substantive gap and it is a mapping note, not a rewrite. ---.
- **Findings (traced by ID):**
  - `D-64` [Medium] "Frontend implementation guidance" is HTML/CSS-only: "Use semantic HTML, design tokens, responsive CSS…", "Use CSS variables or theme tokens for light/dark mode …
    → Recommended: Add a Compose translation note (or a short "in this repo" mapping) for the implementation section; keep the design principles, which are platform-agnostic.
  - `D-65` [Low] Dangling bullet in "Common mistakes to avoid": after "See [references/anti-patterns.md](references/anti-patterns.md) for the full anti-pattern list." a lone lis …
    → Recommended: Move the bullet into the list above the "See" line (all three skills).
  - `D-66` [Low] Decision prompts use a `question({...})` tool-call format ("Use the `question` tool or equivalent when available"). There is no `question` tool in this environm …
    → Recommended: Add a fallback line in each `references/decision-prompts.md` ("if no question tool exists, ask in plain text with the recommended default stated").
  - `D-67` [Informational] Overlaps `mobile-design` (visual system, typography/color, depth, imagery) and `ux-usability-foundations` (hierarchy/grouping, states) with no selection guidanc …
    → Recommended: Stage 3: selection guidance; do not merge.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/ui-visual-composition/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### ux-usability-foundations

- **Path:** `.agents/skills/ux-usability-foundations/SKILL.md` · **Category:** CAT-09 Design, UX & content · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M1 / L2 / I1 — **4 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: later.** Same as D-64: usable today, mapping note in the P1/P2 batch. ---.
- **Findings (traced by ID):**
  - `D-68` [Medium] "Frontend implementation guidance" is HTML/ARIA-only: "Use `<button>` for actions and `<a>` for navigation", "Use `aria-expanded`, `aria-controls`… and live reg …
    → Recommended: Add a Compose mapping (semantics properties, TalkBack behaviour, focus order in Compose) alongside the HTML/ARIA guidance.
  - `D-69` [Low] Dangling bullet in "Common mistakes to avoid": after "See [references/anti-patterns.md](references/anti-patterns.md) for the full anti-pattern list." a lone ite …
    → Recommended: Move the bullet into the list above the "See" line.
  - `D-70` [Low] `references/decision-prompts.md` uses raw `question({...})` calls (7 occurrences) with no fallback for environments without a question tool (see D-66).
    → Recommended: Same fallback line as D-66.
  - `D-71` [Informational] Overlaps `ui-visual-composition` (grouping/hierarchy/states) and `mobile-design` (principles, states, accessibility) and `android-accessibility` (TalkBack, sema …
    → Recommended: Stage 3: selection guidance; consider cross-linking `android-accessibility` for the Android implementation half.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/ux-usability-foundations/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### ux-writing-content-design

- **Path:** `.agents/skills/ux-writing-content-design/SKILL.md` · **Category:** CAT-09 Design, UX & content · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M1 / L2 / I1 — **4 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: later.** Content is fit for purpose; D-72 is a mapping note for the P1/P2 batch. ---.
- **Findings (traced by ID):**
  - `D-72` [Medium] "Frontend implementation guidance" is HTML/ARIA-only ("Use real `<label>` elements…", "`aria-describedby`… `aria-invalid`… `role=\"alert\"`", "Store preferred t …
    → Recommended: Add an Android mapping (string resources, quantity strings, Compose `stringResource`, TalkBack announcements) to the implementation section.
  - `D-73` [Low] Dangling bullet in "Common mistakes to avoid": after "See [references/anti-patterns.md](references/anti-patterns.md) for the full anti-pattern list." a lone ite …
    → Recommended: Move the bullet into the list above the "See" line.
  - `D-74` [Low] `references/decision-prompts.md` uses raw `question({...})` calls with no fallback (see D-66/D-70). SKILL.md itself hedges ("Use the `question` tool or equivale …
    → Recommended: Same fallback line as D-66.
  - `D-75` [Informational] No `metadata.version` (only `author: hueyexe`); 409-line entrypoint is the longest of the three siblings, but it earns the length — the defaults table and per-s …
    → Recommended: Add a version on next touch; do not split the entrypoint for length alone.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/ux-writing-content-design/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### workers-best-practices

- **Path:** `.agents/skills/workers-best-practices/SKILL.md` · **Category:** CAT-12 Cloudflare edge platform · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: S**
- **Current state and evidence:** audit findings C0 / H0 / M0 / L3 / I2 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: now for D-76** (one-character-class fix); **later for D-77/D-78**. ---.
- **Findings (traced by ID):**
  - `D-76` [Low] Broken anchor in SKILL.md: `references/platform-apis.md#binding-access--the-most-common-error` (double hyphen). The actual heading is "### Binding access — the  …
    → Recommended: Fix the anchor to `#binding-access-the-most-common-error`.
  - `D-77` [Low] `references/configuration.md`: "Prefer `wrangler.jsonc` over `wrangler.toml`. Newer features are JSON-only… Flag `wrangler.toml` in new projects." The repo's on …
    → Recommended: Scope the rule to new projects and exempt the existing `wrangler.toml` unless a migration is decided.
  - `D-78` [Low] Scope section: "**CLI commands**: load the `cf-cli` skill, or the `wrangler` skill in a project with a Wrangler configuration file". The `cf-cli` skill does not …
    → Recommended: Drop the `cf-cli` alternative or create the skill (Stage 3/7); the `wrangler` skill covers this repo.
  - `D-79` [Informational] `references/runtime-patterns.md` pins "Use Zod 4.5.0 or later" — a version-pinned library recommendation with no date; it will age. Currency of the Zod version  …
    → Recommended: Date-stamp version pins in references, or re-verify on next touch.
  - `D-80` [Informational] The four `skill-feedback.md` files across `workers-*`/`wrangler` differ per skill (different hashes) — correctly, since each names its own skill and repo (`clou …
    → Recommended: Do not deduplicate the feedback files.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/workers-best-practices/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** S (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### workers-development

- **Path:** `.agents/skills/workers-development/SKILL.md` · **Category:** CAT-12 Cloudflare edge platform · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: S**
- **Current state and evidence:** audit findings C0 / H0 / M1 / L1 / I1 — **3 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: later.** The skill is not wrong in general; it is wrong-ordered for this repo. A scope note is P1-sized. ---.
- **Findings (traced by ID):**
  - `D-81` [Medium] Primary local-dev path is `cf dev` / Local Explorer / Cloudflare MCP: description says "with cf dev, wrangler dev, or the Cloudflare Vite plugin"; the table say …
    → Recommended: Reorder the guidance for this repo (Wrangler-first, `cf`/Local Explorer as the alternative when a `cf` project exists), or scope-note the skill as "for `cf` pro …
  - `D-82` [Low] 25-line entrypoint is thin: nearly all substance is deferred to external docs ("Installed help, the Local Explorer API schema, and current docs describe the sup …
    → Recommended: Acceptable as-is for a retrieval-first skill; optionally add a 3-step verification (dev server up → trace captured → binding state as expected). Later.
  - `D-83` [Informational] The reference to "the `cloudflare` skill's observability reference" resolves: `cloudflare/references/observability/` exists (README, api, configuration, gotchas …
    → Recommended: No change.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/workers-development/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** S (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### workers-profiling

- **Path:** `.agents/skills/workers-profiling/SKILL.md` · **Category:** CAT-12 Cloudflare edge platform · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: S**
- **Current state and evidence:** audit findings C0 / H0 / M1 / L1 / I1 — **3 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: later.** Same as D-81: usable once the capture path is fixed; not a blocker for anything running today. ---.
- **Findings (traced by ID):**
  - `D-84` [Medium] Capture depends on the `cf` CLI: "Where possible, use the [`cf` CLI](https://developers.cloudflare.com/cf/index.md) to capture profiles. If the user requests `c …
    → Recommended: Add the Wrangler/dashboard capture alternative (or a pointer to the Workers dashboard profiling flow) so the skill is usable without installing `cf`.
  - `D-85` [Low] No verification that a profile is valid (empty profile, missing symbols, wrong version) before the "Optimise" step; the report format is given but there is no c …
    → Recommended: Add one verification line: confirm the profile's version/timestamp matches the deployed version before analysing.
  - `D-86` [Informational] No repo grounding: the gateway (`harimu-ai-gateway`) has no profiling setup and no account/Worker names are recorded anywhere in the skill. That is fine for a g …
    → Recommended: Optionally add a HariMu note naming the gateway Worker and where its version is confirmed. Later.
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/workers-profiling/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** S (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).
### writing-plans

- **Path:** `.agents/skills/writing-plans/SKILL.md` · **Category:** CAT-08 Debugging & engineering method · **Priority: P2** · **Batch:** Stage 6 (Batch 3) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M2 / L1 / I1 — **4 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: later.** The planning method is sound and usable today if the executor adapts the mechanics; D-97/D-98 are adaptation work for the P1 batch..
- **Findings (traced by ID):**
  - `D-97` [Medium] Requires `superpowers` skills that don't exist: "it should have been created via the `superpowers:using-git-worktrees` skill", header "REQUIRED SUB-SKILL: Use s …
    → Recommended: Replace with the actual execution mechanisms available in this environment, or inline the essential behaviour (fresh reviewer per task) without the skill names.
  - `D-98` [Medium] Save path `docs/superpowers/plans/YYYY-MM-DD-<feature-name>.md` — `docs/superpowers/` does not exist. Examples are Python/pytest throughout (`def test_specific_ …
    → Recommended: Retarget the save path to an existing plans location (or create `docs/superpowers/plans/` deliberately) and add a Kotlin/Gradle task example alongside the Pytho …
  - `D-99` [Low] The handoff forces a user choice between "Subagent-driven" and "Native" with harness commentary ("Runs well with a mid-tier session model, since the plan carrie …
    → Recommended: Generalise the handoff to "review the plan, then choose how it is executed" without model-tier claims.
  - `D-100` [Informational] "Announce at start: 'I'm using the writing-plans skill to create the implementation plan.'" — a reasonable transparency rule; keep. No version metadata in front …
    → Recommended: Add a version on next touch (Stage 2).
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/writing-plans/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** DECISION D-PLANS (Stage 6): retarget the save path to an existing plans location, or deliberately create `docs/superpowers/plans/`. The same decision covers `requesting-code-review` D-50 — decide once, apply to both (taxonomy §3.2 #21).
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** The task right-sizing rule ('a plan longer than the code it describes has written the code instead') and the proportion check are the skill's core — preserve them.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).

## 5. P3 — Optional / future (Stage 7, Batch 4)

Only one existing skill's remaining work is purely optional (§5.1). P3 as a *batch* (Stage 7) is mostly about the future: candidates for new skills, adoption-conditional work deferred from P2 skills, and optional enhancements that the audit flagged but that no skill needs in order to be usable. Nothing in P3 blocks Stages 4–6, and nothing in P3 is a correctness fix in disguise — if an item turns out to be correctness-relevant during implementation, it is escalated to the batch that owns the skill, not fixed silently in Stage 7.

### 5.2 P3 / future items (not existing-skill assignments)

- **Future-skill candidates (Stage 7 to evaluate, not to create blindly — Standard §7 rules in the staged prompt):** `compose-focus-navigation` (dead-link register #2: no in-repo equivalent — either inline the guidance into `compose-state-and-effects` / `compose-component-design`, or create it as a real skill); `cf-cli` (taxonomy §3.2 #11 — only if a `cf` project appears; today the gateway uses `wrangler dev`); `media3-video-playback` / `media3-workmanager-offline-ops` / `streaming-media-architecture` (taxonomy §3.2 #16 — currently cited as prerequisites that do not exist; drop as prerequisites in P0/P2, create only if a real Media3 playback/offline need is demonstrated); a `security-auditor`-style triage (do **not** create — the audit's disposition is to remove the routing and point at the real audit skills).
- **Adoption-conditional work deferred from P2 skills:** Durable Objects adoption (`durable-objects`); Google Mobile Ads SDK introduction (`google-mobile-ads-validate`); kotlinx.collections.immutable 0.5.x adoption (`kotlin-tooling-immutable-collections-0-5-x-migration`); JPA/Spring backend work (`kotlin-backend-jpa-entity-mapping` — no HariMu surface exists); LiteRT adoption (`litert-runtime`); Maestro adoption if D-MAESTRO decides against it in Stage 5 (revisit in Stage 7); Benchmark module / Baseline Profile setup (`android-performance-observability` APO-1, `android-benchmark-comparison` — real setup work, not wording).
- **Optional enhancements:** the Cloudflare reference-dump index if it is not completed in Stage 6 (§8.4); `antislop-copywriting` finding 2 (scope decision, audit timing 'not at all' unless scoped); `cloudflare-deploy` finding 5 (audit timing 'not at all' — Stage 3 decision item, see its entry).

### wrangler

- **Path:** `.agents/skills/wrangler/SKILL.md` · **Category:** CAT-12 Cloudflare edge platform · **Priority: P3** · **Batch:** Stage 7 (Batch 4) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M0 / L3 / I1 — **4 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: later.** Fit for purpose; D-93/D-94 are one-line scope notes for the P1 batch. ---.
- **Findings (traced by ID):**
  - `D-93` [Low] "For a new project… use the Cloudflare CLI (`cf`) instead: load the `cf-cli` skill if it is installed". The `cf-cli` skill does not exist in this repo. The fall …
    → Recommended: Drop the `cf-cli` reference or create the skill (Stage 3/7).
  - `D-94` [Low] "Workers Previews requires project-local Wrangler 4.135.0 or later". The repo pins `wrangler ^4.20.0` (`backend/ai-gateway/package.json`) — far below the floor. …
    → Recommended: Scope-note the Previews section ("requires Wrangler ≥ 4.135.0; this repo pins ^4.20.0 — upgrade first or skip") or record the upgrade as a decision.
  - `D-95` [Low] Assumes a "Cloudflare MCP `docs` tool" ("Use the Cloudflare MCP `docs` tool if available, or fetch the relevant linked page directly"). No MCP server is present …
    → Recommended: No change needed; note the MCP path as environment-dependent (Stage 2).
  - `D-96` [Informational] No version metadata in frontmatter (only `name` + `description`). Given how fast Wrangler changes, a version/date would help future audits tell whether the Prev …
    → Recommended: Add `metadata.last_reviewed` on next touch (Stage 2).
- **Proposed changes:** Apply the audit's recommended change for each finding below (verbatim source: `01_INDIVIDUAL_SKILL_AUDIT.md` §8, register `01_FINDINGS_REGISTER.md`).
- **Files to modify/create/delete:** modify `.agents/skills/wrangler/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).

## 6. No change required

One skill is fit for purpose on content. "No change required" here means **no skill-file edit is planned in Stages 4–7**; it does not mean the skill is perfect, and it does not mean its Low/Informational findings are deleted from the register — they remain recorded, and they are handled (if at all) by the Stage 9 catalogue/index work, which describes the skill rather than editing it. If a later batch touches this skill for another reason, the Standard applies on next touch (Metadata Guide §3.4: version, `last-reviewed`, H1, `allowed-tools` spelling).

### mobile-design

- **Path:** `.agents/skills/mobile-design/SKILL.md` · **Category:** CAT-09 Design, UX & content · **Priority: No change** · **Batch:** — (no batch) · **Complexity: M**
- **Current state and evidence:** audit findings C0 / H0 / M0 / L3 / I2 — **5 total** (`01_FINDINGS_REGISTER.md`, totals-by-skill table). Audit timing: later.** Content is fit for purpose; D-12/D-13 are bookkeeping. No content rewrite needed. ---.
- **Findings (traced by ID):**
  - `D-12` [Low] Vendored upstream skill with no update path inside HariMu: not in `skills-lock.json`, and its own `AGENTS.md` release process ("bump `metadata.version` in `SKIL …
    → Recommended: Record provenance (upstream repo + commit/date vendored) in the skill or the audit, and add the skill to `skills-lock.json` or an equivalent vendor note (Stage  …
  - `D-13` [Low] Operating Loop step 1: "Read `DESIGN.md` if it exists; it overrides defaults here except the Floor." No `DESIGN.md` exists in this repo; the project's design do …
    → Recommended: Map the convention: treat `docs/DESIGN-SYSTEM.md` as this repo's `DESIGN.md`, or add a one-line repo note in the skill.
  - `D-14` [Low] `README.md` says "`SKILL.md` lives at the repo root, so `npx skills add` copies the whole repository" — true upstream, false for this vendored copy (it lives at …
    → Recommended: One-line correction in the vendored README, or accept as upstream text (note the discrepancy).
  - `D-15` [Informational] Heavy topical overlap with `ui-visual-composition`, `ux-usability-foundations`, `ux-writing-content-design` (all three have their own `references/ux-writing.md` …
    → Recommended: Stage 3: define selection guidance; do not merge on name similarity alone.
  - `D-16` [Informational] The v1.0.0 eval report (`evals/results-2026-11.md`) honestly records 2 skill failure flags (one unsourced benchmark, one overstated localization rule). Verified …
    → Recommended: No action now; note the evals as the model for other skills.
- **Proposed changes:** No content change. The audit's Low/Informational findings are bookkeeping only (D-12/D-13); they are handled by the Stage 9 catalogue/index work, not by editing this skill. If a later batch touches this skill for another reason, apply the Standard on next touch (H1, metadata) then.
- **Files to modify/create/delete:** modify `.agents/skills/mobile-design/SKILL.md`. No other files. Deletions: none proposed for this skill (any file deletion during implementation needs its own evidence and must be recorded in the batch report — see §6).
- **Dependencies and ordering:** None. Self-contained edit; no other skill must change first.
- **Expected benefit:** removes the misleading/wrong/missing guidance listed above so an agent following this skill no longer hits the cited dead ends, wrong pins, wrong frameworks, or broken examples; the skill becomes usable as written for its stated trigger.
- **Estimated complexity:** M (S = one-line/link fix, ≤1 file; M = section rewrite, 1–3 files; L = multi-file or decision-gated rewrite; XL = full rewrite/retire decision).
- **Risks:** Low. Bounded text edit; the main risk is scope creep (adding sections the audit did not ask for). Mitigate by editing only the findings listed.
- **Validation criteria:** re-run the Standard §7 checklist checks that failed for this skill; every local link in the edited files resolves (Metadata Guide §6 check 3); frontmatter still parses with `name` == directory and `description` present (check 2); every command/snippet cited in the edit exists or is labelled external; the `git diff` for this skill is reviewed and contains no app-source change.
- **What content must be preserved:** 
- **What should be moved to supporting files, if applicable:** None — no entrypoint material moves to a supporting file in this batch. Longer reference material already in `references/` stays there; new supporting files are created only if a finding above names one.
- **What must not change:** everything the audit lists under 'What works / preserve' (above); the skill's scope, trigger, and name/directory (no renames — Metadata Guide §2.2); no app source, build config, dependency version, UI, or DB change (out of scope — Operating Contract rule 6).

## 7. Mandatory plan item — complete `skills-lock.json` to 84/84

### LOCK-1 — Complete `skills-lock.json` to 84/84 coverage

- **Priority: P1 · Batch: Stage 5 (Batch 2) · Complexity: S** (one file, mechanical, no skill-content judgement) — **must NOT be deferred to P3/future.** It is an explicit user requirement for this program that the lock be complete by the end of it, and Stage 2 §5.3 already specifies the format. It is P1 rather than P0 because no skill's correctness depends on the lock: nothing in the repo reads it (Metadata Guide §5.1, verified by grep — no consumer outside the file itself), so an incomplete lock misleads no agent today; it is a provenance/catalogue-completeness defect, not a live trap. It is P1 rather than P2 because deferring it past Stage 5 would leave the Stage 6/9 catalogue work building on an incomplete provenance record.
- **Current state and evidence:** `skills-lock.json` v2, 20 entries keyed by skill name, each with exactly five fields (`source`, `commit`, `sourceType: "github"`, `skillPath`, `computedHash`). The 20 locked skills are: `antislop`, `antislop-code`, `antislop-copywriting`, `antislop-human`, `antislop-layoutmobile`, `antislop-ui`, `api-endpoint-creator`, `cloudflare`, `cloudflare-deploy`, `compose-multiplatform-patterns`, `dependency-conflict-resolver`, `design-intelligence`, `design-system`, `design-workflow`, `gateway-workers`, `google-mobile-ads-validate`, `investigation-mode`, `kotlin-backend-jpa-entity-mapping`, `kotlin-tooling-immutable-collections-0-5-x-migration`, `workers-development`. **63 of 83 directory skills are not in the lock; the root skill `harimu-android-dev` is also not in it (64 missing entries total).** Every existing `skillPath` describes the *upstream* repo layout (e.g. `skills/antislop/SKILL.md`, `.claude/skills/design-system/SKILL.md`) — none of those paths exists in this repo. The `computedHash` algorithm is unverified (no script or doc in the repo states what is hashed). Nothing reads the file.
- **Proposed changes (following Stage 2 §5.3 exactly):**
  1. Add a `repoPath` field to **every** entry: `.agents/skills/<name>/SKILL.md` for the 83 directory skills, `SKILL.md` for the root skill. Keep the existing `skillPath` field untouched — it records the upstream layout; renaming or overwriting it would destroy provenance. Document the two fields side by side in a comment-adjacent location (JSON has no comments — put the `skillPath` = upstream / `repoPath` = this repo distinction in the Stage 5 report and in `Docs/AgentSkills/CHANGELOG.md`, not in the JSON).
  2. Add the **64 missing entries** (63 directory skills + root skill). The 63 missing directory skills are: `accessibility-inclusive-design`, `agp-9-upgrade`, `android-accessibility`, `android-background-work`, `android-benchmark-comparison`, `android-cli`, `android-coil-compose`, `android-data-persistence`, `android-debugging`, `android-e2e-verification`, `android-intent-security`, `android-kotlin-coroutines`, `android-media-files-sharing`, `android-navigation-deeplinks`, `android-performance-observability`, `android-permissions-activity-results`, `android-permissions-security`, `android-profiler`, `android-security-best-practices`, `android-security-hardened`, `android-testing`, `android-ui-states-validation`, `anr-audit-and-fix`, `api-and-interface-design`, `api-security-hardening`, `cloudflare-security-hardening`, `cloudflare-worker-dev`, `cloudflare-workers-ai`, `compose-animations`, `compose-component-design`, `compose-state-and-effects`, `compose-ui-testing-patterns`, `durable-objects`, `ffmpeg`, `gradle-build-performance`, `gradle-kotlin-dsl-doctor`, `identity-and-signing`, `impeccable`, `jetpack-compose-performance`, `kotlin-android-ci`, `litert-runtime`, `media3-inspector-metadata-thumbnails`, `media3-test-utils-robolectric`, `media3-transformer-editing`, `media3-video-effects-lottie-muxer`, `mobile-design`, `mobile-security-coder`, `observability-and-instrumentation`, `play-store-review`, `privacy-and-declarations`, `r8-analyzer`, `release-pipeline`, `requesting-code-review`, `source-driven-development`, `systematic-debugging`, `ui-visual-composition`, `ux-usability-foundations`, `ux-writing-content-design`, `workers-best-practices`, `workers-profiling`, `wrangler`, `wrangler-coder`, `writing-plans`; plus the root skill `harimu-android-dev`.
  3. New-entry field rules: `sourceType: "local"` where the skill was authored in this repo or its upstream is unknown (Stage 2 §5.3 introduces `"local"` — Stage 5 confirms or replaces it; do not guess an upstream); `source: null`, `commit: null`, `skillPath: null` where unknown (a `null` `skillPath` means "no upstream path recorded", not "same as `repoPath`"); `computedHash: null` until the hash algorithm is determined and the hash can be computed honestly — **never invent a hash**. Determining the algorithm (what is hashed, over which files) is a Stage 5 research task done *before* the edit; if it cannot be determined, the field stays `null` and the gap is recorded in the Stage 5 report. Where an upstream *is* known for a missing skill, use `sourceType: "github"` with the real `source`/`commit`/`skillPath` — verified against the upstream, never guessed.
  4. **Preserve the existing 20 entries byte-for-byte in field values.** Add only the new `repoPath` field to them. Do not "correct" their `skillPath`, `commit`, or `computedHash` values and do not reformat the file (key order, indentation) beyond what adding fields requires. If a value in the existing 20 is later found wrong, that is a separate finding with evidence, not a silent fix.
  5. Do **not** build a loader around the lock. Completing coverage does not make the lock a loader manifest. Discoverability is the Stage 9 catalogue/index's job.
- **Files to modify/create/delete:** modify `skills-lock.json` only. No skill file is touched by this item. No file is deleted. (If `api-endpoint-creator` is retired in Stage 4, its lock entry is removed in the same retirement change — that is the only deletion this item anticipates, and it is conditional on the Stage 4 decision.)
- **Dependencies and ordering:** independent of all skill-content batches (no skill edit depends on the lock, and the lock edit depends on no skill edit). It is placed in Stage 5 only so that the Stage 4 P0 batch stays small and reviewable, and so the lock is complete before Stage 6/9 catalogue work builds on it. It must be sequenced *after* the Stage 4 `api-endpoint-creator` decision, so a retirement (if decided) is reflected instead of adding an entry that is immediately removed. Research the `computedHash` algorithm first (grep the installer history / upstream repos named in the existing entries); do the edit only after that research is recorded.
- **Expected benefit:** provenance is complete and repo-real for the whole collection (84/84) instead of 20/84; any future audit, re-vendoring, or upstream-update check has a real path (`repoPath`) for every skill and stops confusing upstream paths with repo paths.
- **Estimated complexity:** S (mechanical JSON edit + research spike for the hash algorithm).
- **Risks:** inventing a hash or an upstream source would create false provenance worse than a `null` — mitigate by the `null`-until-verified rule and by diff review of every new entry. Reformatting the file would obscure the byte-for-byte preservation — mitigate by reviewing the diff field-by-field. Treating the completed lock as a loader manifest would be a new false claim — mitigate by §5.3 rule 5 and by not adding any loader.
- **Validation criteria:** (1) the file is valid JSON; (2) coverage is **84/84** — every key exists as a directory under `.agents/skills/` or is the root skill, and every directory skill appears exactly once; (3) every `repoPath` resolves with `os.path.exists`; (4) no duplicate names; (5) the existing 20 entries' `source`/`commit`/`skillPath`/`computedHash` values are unchanged (diff review, field by field); (6) no `computedHash` value is invented — every new entry has `null` unless the algorithm was determined and the computation is reproducible and recorded. Script (Metadata Guide §6, check 5): `python3 -c "import json; d=json.load(open('skills-lock.json')); print(len(d['skills']), 'locked;', sorted(set(__import__('os').listdir('.agents/skills')) - set(d['skills'])), 'not in lock')"` must print `84 locked; [] not in lock` (plus the root skill, checked separately).
- **What content must be preserved:** the existing 20 entries' five field values, byte-for-byte (see above).
- **What should be moved to supporting files, if applicable:** nothing — the `skillPath` vs `repoPath` distinction is documented in the Stage 5 report / CHANGELOG, not in a new file.
- **What must not change:** no skill file; no `skillPath`/`commit`/`computedHash` value in the existing 20 entries; the file's format version (`"version": 2`) and key order beyond the added fields.


## 8. Cross-cutting passes (run inside the batches above, not as separate rewrites)

These passes cut across skills. Each pass is executed **inside** the batch that owns the affected skills (it is not a standalone rewrite pass), and each pass is verified with the scripted check named. A pass never expands into restructuring a skill it touches.

### 8.1 Dead-link / dead-handoff pass (Stages 4–5; taxonomy §3.2 dead-link register, 25 rows)

Retarget table (Stage 2 recommendation — Stage 3 confirms each row; the implementing batch verifies the target exists before retargeting): `compose-performance` → `jetpack-compose-performance` (#1); `compose-focus-navigation` → drop or fold (#2, P3 candidate); `android-ci-cd-expert` → `kotlin-android-ci` (#3); `cloudflare-one` / `cloudflare-one-migrations` → drop skill links, link docs only (#4); `nextjs-on-cloudflare` → drop (#5); `security-auditor` → `android-intent-security` + `android-permissions-security` (#6); `root-cause-tracing` (as a skill) → file `systematic-debugging/root-cause-tracing.md` (#7); `uncertainty-verification`, `task-direction-approval` → drop or inline (#8); `superpowers:*` → in-repo equivalents (`android-testing`, `writing-plans`, `requesting-code-review`, or inline checklist) and label as external where mentioned (#9); `ace:*` → `systematic-debugging` (#10); `cf-cli` (as a skill) → `wrangler` (#11); `android-compose-foundations` / `android-compose-performance` → `jetpack-compose-performance` + `compose-state-and-effects` / `compose-component-design` (#12); `android-compose-accessibility` / `android-testing-ui` → `android-accessibility` + `android-testing` (#13); the five `android-e2e-verification` skills → `writing-plans`, `android-testing`, `release-pipeline`, `kotlin-android-ci` or drop (#14); the seven `cloudflare-security-hardening` skills → `cloudflare-worker-dev`, `cloudflare-deploy`, `workers-best-practices` or drop (#15); `media3-video-playback` / `media3-workmanager-offline-ops` / `streaming-media-architecture` → drop as prerequisites (#16); `android-security.md` / `INDEX-sections.md` → `android-security-ninja.md` (#17); `API_RULES.md` → moot if `api-endpoint-creator` is quarantined (#18); `03-PROMPT-BERTAHAP.md` → restore or remove + inline phase order (#19, root skill P0); `../../references/android-cli-reference.md` → `android-cli` skill (#20); `docs/superpowers/plans/…` → repo decision D-PLANS (#21); the two missing AGP reference files → restore or rewrite to official online notes (#22); the three missing `cloudflare-worker-dev` references → create or remove the section (#23); `path/to/screenshot` → real path or drop (#24); the `cloudflare` product table → annotate installed vs not (#25). Verification: Metadata Guide §6 check 3 (local-link resolution over every edited `SKILL.md`).

### 8.2 Orbittasks example-rot pass (Stages 4–6; findings ACC-1, AMF-1, APO-1/2, AND-1, APA-4, B-android-ui-states-validation-1, B-android-security-best-practices-1)

Seven Google-family skills share one defect class: runnable examples / `scripts/run_examples.sh` / `metadata.test_targets` point at `examples/orbittasks-*`, `benchmarks/triggers.jsonl`, `scripts/eval_triggers.py` — none of which exists. Affected: `android-coil-compose` (P0), `android-media-files-sharing` (P0), `android-ui-states-validation` (P0), `android-performance-observability` (P1), `android-navigation-deeplinks` (P1), `android-permissions-activity-results` (P2), `android-security-best-practices` (P2). One shared pass, in the P0 batch for the three P0 skills and then repeated for the rest in their own batches: re-point at real HariMu surfaces (Coil in `WeatherScreen`/`EarthquakeScreen`; the real `FileProvider` authority; the real `harimu://oauth` deep link in `AndroidManifest.xml:36-40`; real `gradle` commands — the repo has no Gradle wrapper, CI uses bare `gradle` 9.3.1) and fix or delete each `run_examples.sh` (Standard §4.5: a script that only echoes commands is not a script). `metadata.test_targets` is re-pointed at real targets or deleted (Metadata Guide §3.4). Verification: every example command in the edited skills is run or checked against the repo (at least the central example per skill, Standard §7 check 7–8).

### 8.3 Hilt-removal pass (Stage 4; the audit's most common cross-cutting pattern)

Skills prescribing Hilt in a repo whose root skill §3 mandates manual `AppContainer` DI ("tanpa Hilt"): `android-background-work` (ABW-1), `android-data-persistence` (ADP-1/ADP-2), `android-kotlin-coroutines` (AKC-3), plus `api-and-interface-design` (P1, B-api-and-interface-design-1/2) and any other Hilt prescription found by grep during the batch. One pass, one replacement pattern written identically everywhere (`AppContainer` constructor injection; `AppDatabase.create(context)`; manual ViewModel provisioning), verified against the actual app code in the batch. Verification: `grep -ri hilt .agents/skills/` after the pass must return only labelled historical/external mentions, never a prescription.

### 8.4 Licence-line pass (on next touch; Standard §4.6 / Metadata Guide §3.5)

11 findings (per Standard §4.6) name a `license:` line pointing at an absent `LICENSE.txt`. Directly greppable in the register (9): AGP-3 (`agp-9-upgrade`), ACL-7 (`android-cli`), AIS-3 (`android-intent-security`), APS-1 (`android-permissions-security`), APR-8 (`android-profiler`), B-anr-audit-and-fix-1 (`anr-audit-and-fix`), C-jetpack-compose-performance-1 (`jetpack-compose-performance`), C-litert-runtime-1 (`litert-runtime`), D-41 (`r8-analyzer`); plus a licence-related finding in `mobile-security-coder`. The implementing batch must reconcile the 11-count against the register before closing the pass (the 11th entry is not identifiable from the greppable rows alone — do not invent it; record what was found). Rule per skill: restore the missing file from upstream, or drop the line. Never point at a licence in another skill's directory or at a URL as if it were a local file. Verification: Metadata Guide §6 check 2 (licence-file existence).

### 8.5 Metadata normalisation — on next touch only (Metadata Guide §§3.3–3.4)

No standalone "fix all metadata" pass. When a skill is edited for another reason, apply: `allowed-tools` (hyphenated) as a YAML list — the 3 underscored skills are `api-endpoint-creator`, `design-intelligence`, `design-workflow` (fix only if the skill is touched anyway; `api-endpoint-creator`'s fix rides with its Stage 4 decision); `metadata.version` SHOULD be present and bumped on behaviour-changing edits; `metadata.last-reviewed` set to the edit date; `category` only if it is a taxonomy category ID/name; `test_targets` only if every target exists; `target_media3_version` only on Media3 skills and equal to the repo pin (`1.6.1`); `metadata.owners` only if contactable in this repo (the Google-family `@android-agent-skills/maintainers` value is decoration here). `allowed-tools` is a hint, never a security boundary — tool restrictions go in the body as MUST/MUST NOT (Metadata Guide §3.3). Verification: YAML parse of every edited frontmatter (Metadata Guide §6 check 2).

### 8.6 Scripts-executable pass (on next touch; Standard §4.5)

9 `.sh` files exist under `.agents/skills/` and **0 are executable** [VERIFIED]. When a skill with a script is edited: make the script executable (`chmod +x`), give it a shebang and usage header, invoke it from the workflow step that uses it with the exact invocation and expected output — or delete it if it only echoes commands / runs `npm test` in a Gradle repo (`systematic-debugging/find-polluter.sh`, D-60). No `curl | bash` without verification (findings ACL-2, E2E-4, APR-3 — the P0/P1 fixes for those three are in their skill entries, not deferred to this pass). Verification: `find .agents/skills -name '*.sh' ! -executable -print` must be empty for every skill touched; untouched skills are grandfathered until their turn.

### 8.7 Heading / size hygiene — on next touch only (Metadata Guide §2.3, Standard §3)

15 entrypoints lack a level-1 heading (`agp-9-upgrade`, `android-intent-security`, `android-permissions-security`, `android-profiler`, `anr-audit-and-fix`, `impeccable`, `jetpack-compose-performance`, `litert-runtime`, `media3-inspector-metadata-thumbnails`, `media3-test-utils-robolectric`, `media3-transformer-editing`, `media3-video-effects-lottie-muxer`, `mobile-security-coder`, `r8-analyzer`, `workers-best-practices`): add an H1 when the skill is next touched, never as a standalone pass. Size bands are review triggers, not limits: `android-cli` (689 lines) is the split candidate for P2; `antislop` (702 lines) is the justified exception and is **not** split.


## 9. Decisions required before / during implementation (gates)

The following decisions gate P1/P2 work. Each is a **recorded decision** (owner or Stage 4/5/6 batch lead, with the decision written in the batch report and CHANGELOG), not a silent edit. No skill edit that depends on a decision starts before the decision is recorded. Decisions are listed here so Stage 4 can begin the P0 work that does *not* depend on them while the decisions are taken in parallel.

| ID | Decision | Gates | Options (from the audit/standard) |
|---|---|---|---|
| D-API | `api-endpoint-creator`: quarantine vs retire vs full rewrite | P0 (§2) | Quarantine banner (minimum Stage 4 outcome) / retire (delete directory + lock entry + index removal) / rewrite to `backend/ai-gateway` (plain TS Worker) — XL |
| D-TEST | `android-testing`: add Compose UI-test deps / bump BOM, or scope as aspirational generic guidance | P1 `android-testing` | Add deps (app change — needs owner approval) / scope label |
| D-MAESTRO | `android-e2e-verification`: adopt Maestro or re-scope to existing E2E tooling | P1 `android-e2e-verification` | Adopt (install + `.maestro/` + CI job — app-repo change, owner approval) / re-scope + mark Maestro as proposal |
| D-AUTO | `antislop`: non-interactive default for autonomous/CI sessions | P1 `antislop` | Define the default (e.g. ask-once-then-proceed / proceed-with-flag) — must resolve the 'Load always' vs 'wait for answer' contradiction (B-antislop-1) |
| D-KMP | `compose-multiplatform-patterns`: KMP-only scope vs salvage Android parts | P1 `compose-multiplatform-patterns` | Scope label / salvage + split KMP parts to future-use |
| D-HONO | Hono vs Worker-native for the gateway skills | P1 `cloudflare-security-hardening`, `api-security-hardening` | Worker-native rewrite against actual gateway code / Hono adoption (not currently used) |
| D-LAYOUT | `antislop-layoutmobile`: web-only scope vs Compose adaptation | P1 `antislop-layoutmobile` | Scope label / Compose rewrite (44×44 px → 48dp etc.) |
| D-BENCH | `android-benchmark-comparison`: method note vs fold into `android-profiler` | P2 `android-benchmark-comparison` | Keep + boundary lines / fold (content evidence required, never name similarity) |
| D-PLANS | Save path for plans: existing location vs create `docs/superpowers/plans/` | P2 `writing-plans`, `requesting-code-review` | Decide once, apply to both (taxonomy §3.2 #21) |
| D-IMPEC | `impeccable`: download-and-execute decision for its scripts | P2 `impeccable` | Decide before the skill is invoked (finding 1) |
| D-APS | `android-permissions-security` vs `android-intent-security`: who owns the `SecureBoundService`/Binder material (APS-5) | P2 `android-permissions-security` | One skill owns it, the other links — no merge proposed |
| D-LOCK-HASH | `computedHash` algorithm for `skills-lock.json` | §7 (Stage 5) | Determine (what is hashed, over which files) / leave `null` and record the gap — never invent |


## 10. What this plan deliberately does NOT propose

For the record — items the audit or Stage 2 discussed that this plan **does not** propose, and why:

- **No skill merges.** Stage 2 proposed none; the audit records the near-duplicates as self-contained and correct. Boundary statements instead (§0.2).
- **No skill renames or directory moves.** A rename breaks every relative link pointing at the skill (Metadata Guide §2.2). The one grandfathered odd name (`kotlin-tooling-immutable-collections-0-5-x-migration`) stays.
- **No new root-level skill.** The root skill is the sole exception to the directory layout (Metadata Guide §2.1).
- **No `reference/` → `references/` rename in `impeccable`.** It would break 50 internal links for zero agent benefit (Standard §4.6).
- **No loader, validator, CI job, or automation** is introduced by this plan. The Metadata Guide §6 checks are hand-run one-liners; turning them into a checked-in script or CI job is a Stage 9/11 decision, not a remediation item.
- **No per-skill changelog files** inside skill directories (Standard §6 — changes go in `Docs/AgentSkills/CHANGELOG.md` from Stage 4 onward).
- **No deletion of the Cloudflare reference dumps** (`cloudflare` 129 files, `cloudflare-deploy` 307 files). They gain an index/retrieval rule in Stage 6; deletion would destroy a reference library on the basis of a preliminary unlinked-file count (Stage 0 §5.2 — the count is a filename-match check, not proof of non-use).
- **No weakening, skipping, `@Ignore`-ing, or deleting of tests or skills to get green** (Operating Contract / Standard §8 guardrails).
- **`ui_agent.md` and `metadata.json` (repo root)** are not skills and are not in this plan: `ui_agent.md` is unclassified (Stage 0 §8.2) and `metadata.json` is app metadata, not skill metadata. If Stage 9 classifies `ui_agent.md`, it enters the plan then — this plan does not invent a skill entry for it.


## 11. Coverage table — every skill exactly once

| # | Skill | Category | Audit findings | Priority | Complexity |
|---:|---|---|---|:---:|:---:|
| 1 | `harimu-android-dev` | CAT-01 | C0 H2 M4 L1 I1 (8) | **P0** | M |
| 2 | `accessibility-inclusive-design` | CAT-09 | C0 H0 M1 L2 I1 (4) | **P2** | M |
| 3 | `agp-9-upgrade` | CAT-07 | C0 H2 M1 L2 I1 (6) | **P1** | M |
| 4 | `android-accessibility` | CAT-03 | C0 H2 M2 L2 I0 (6) | **P0** | M |
| 5 | `android-background-work` | CAT-02 | C0 H1 M1 L1 I1 (4) | **P0** | S |
| 6 | `android-benchmark-comparison` | CAT-04 | C0 H0 M2 L1 I0 (3) | **P2** | M |
| 7 | `android-cli` | CAT-02 | C0 H0 M3 L3 I1 (7) | **P1** | M |
| 8 | `android-coil-compose` | CAT-02 | C0 H2 M1 L2 I1 (6) | **P0** | M |
| 9 | `android-data-persistence` | CAT-02 | C0 H1 M1 L2 I1 (5) | **P0** | M |
| 10 | `android-debugging` | CAT-08 | C0 H0 M3 L2 I0 (5) | **P2** | M |
| 11 | `android-e2e-verification` | CAT-04 | C0 H2 M2 L1 I0 (5) | **P1** | L |
| 12 | `android-intent-security` | CAT-05 | C0 H2 M2 L2 I0 (6) | **P0** | M |
| 13 | `android-kotlin-coroutines` | CAT-02 | C0 H2 M1 L2 I1 (6) | **P0** | M |
| 14 | `android-media-files-sharing` | CAT-02 | C0 H1 M0 L1 I1 (3) | **P0** | M |
| 15 | `android-navigation-deeplinks` | CAT-02 | C0 H1 M2 L1 I0 (4) | **P1** | M |
| 16 | `android-performance-observability` | CAT-04 | C0 H1 M2 L1 I0 (4) | **P1** | M |
| 17 | `android-permissions-activity-results` | CAT-02 | C0 H0 M2 L2 I1 (5) | **P2** | M |
| 18 | `android-permissions-security` | CAT-05 | C0 H0 M2 L2 I1 (5) | **P2** | M |
| 19 | `android-profiler` | CAT-04 | C0 H2 M2 L3 I1 (8) | **P0** | L |
| 20 | `android-security-best-practices` | CAT-05 | C0 H0 M2 L2 I0 (4) | **P2** | M |
| 21 | `android-security-hardened` | CAT-05 | C0 H3 M2 L1 I0 (6) | **P0** | L |
| 22 | `android-testing` | CAT-04 | C0 H2 M2 L1 I0 (5) | **P1** | L |
| 23 | `android-ui-states-validation` | CAT-02 | C0 H2 M2 L2 I0 (6) | **P0** | M |
| 24 | `anr-audit-and-fix` | CAT-04 | C0 H0 M3 L2 I1 (6) | **P2** | M |
| 25 | `antislop` | CAT-10 | C0 H1 M3 L1 I0 (5) | **P1** | M |
| 26 | `antislop-code` | CAT-10 | C0 H0 M1 L1 I0 (2) | **P2** | S |
| 27 | `antislop-copywriting` | CAT-10 | C0 H0 M1 L0 I1 (2) | **P2** | S |
| 28 | `antislop-human` | CAT-10 | C0 H0 M3 L1 I0 (4) | **P2** | M |
| 29 | `antislop-layoutmobile` | CAT-10 | C0 H1 M1 L1 I0 (3) | **P1** | M |
| 30 | `antislop-ui` | CAT-10 | C0 H0 M2 L1 I0 (3) | **P2** | S |
| 31 | `api-and-interface-design` | CAT-02 | C0 H2 M1 L1 I0 (4) | **P1** | M |
| 32 | `api-endpoint-creator` | CAT-11 | C1 H1 M2 L1 I0 (5) | **P0** | XL |
| 33 | `api-security-hardening` | CAT-11 | C0 H1 M2 L2 I0 (5) | **P1** | L |
| 34 | `cloudflare` | CAT-12 | C0 H1 M1 L2 I1 (5) | **P1** | M |
| 35 | `cloudflare-deploy` | CAT-12 | C0 H0 M2 L2 I1 (5) | **P2** | L |
| 36 | `cloudflare-security-hardening` | CAT-12 | C0 H2 M1 L2 I0 (5) | **P1** | L |
| 37 | `cloudflare-worker-dev` | CAT-12 | C0 H3 M3 L1 I0 (7) | **P0** | M |
| 38 | `cloudflare-workers-ai` | CAT-12 | C0 H0 M5 L2 I0 (7) | **P2** | M |
| 39 | `compose-animations` | CAT-03 | C0 H0 M1 L1 I1 (3) | **P2** | S |
| 40 | `compose-component-design` | CAT-03 | C0 H0 M1 L1 I0 (2) | **P2** | S |
| 41 | `compose-multiplatform-patterns` | CAT-03 | C0 H2 M1 L2 I0 (5) | **P1** | L |
| 42 | `compose-state-and-effects` | CAT-03 | C0 H1 M1 L1 I0 (3) | **P1** | S |
| 43 | `compose-ui-testing-patterns` | CAT-03 | C0 H0 M2 L1 I1 (4) | **P2** | M |
| 44 | `dependency-conflict-resolver` | CAT-07 | C0 H1 M2 L0 I1 (4) | **P1** | M |
| 45 | `design-intelligence` | CAT-09 | C0 H1 M2 L2 I1 (6) | **P1** | M |
| 46 | `design-system` | CAT-09 | C0 H1 M2 L2 I1 (6) | **P1** | L |
| 47 | `design-workflow` | CAT-09 | C0 H1 M1 L1 I1 (4) | **P1** | M |
| 48 | `durable-objects` | CAT-12 | C0 H0 M1 L1 I1 (3) | **P2** | S |
| 49 | `ffmpeg` | CAT-06 | C0 H0 M2 L2 I1 (5) | **P2** | M |
| 50 | `gateway-workers` | CAT-12 | C0 H0 M3 L1 I0 (4) | **P2** | M |
| 51 | `google-mobile-ads-validate` | CAT-06 | C0 H0 M1 L1 I1 (3) | **P2** | S |
| 52 | `gradle-build-performance` | CAT-07 | C0 H1 M2 L1 I1 (5) | **P1** | M |
| 53 | `gradle-kotlin-dsl-doctor` | CAT-07 | C0 H1 M2 L1 I0 (4) | **P1** | M |
| 54 | `identity-and-signing` | CAT-07 | C0 H0 M1 L2 I1 (4) | **P2** | M |
| 55 | `impeccable` | CAT-09 | C0 H0 M3 L2 I1 (6) | **P2** | M |
| 56 | `investigation-mode` | CAT-08 | C0 H1 M1 L2 I1 (5) | **P0** | S |
| 57 | `jetpack-compose-performance` | CAT-03 | C0 H0 M2 L1 I1 (4) | **P2** | M |
| 58 | `kotlin-android-ci` | CAT-07 | C0 H2 M1 L1 I1 (5) | **P0** | M |
| 59 | `kotlin-backend-jpa-entity-mapping` | CAT-11 | C0 H1 M0 L1 I1 (3) | **P2** | S |
| 60 | `kotlin-tooling-immutable-collections-0-5-x-migration` | CAT-02 | C0 H0 M1 L1 I1 (3) | **P2** | S |
| 61 | `litert-runtime` | CAT-06 | C0 H0 M2 L1 I1 (4) | **P2** | M |
| 62 | `media3-inspector-metadata-thumbnails` | CAT-06 | C0 H2 M1 L0 I1 (4) | **P0** | S |
| 63 | `media3-test-utils-robolectric` | CAT-04 | C0 H2 M1 L1 I1 (5) | **P0** | S |
| 64 | `media3-transformer-editing` | CAT-06 | C0 H2 M2 L0 I1 (5) | **P0** | S |
| 65 | `media3-video-effects-lottie-muxer` | CAT-06 | C0 H2 M3 L0 I1 (6) | **P0** | M |
| 66 | `mobile-design` | CAT-09 | C0 H0 M0 L3 I2 (5) | **No change** | M |
| 67 | `mobile-security-coder` | CAT-05 | C0 H2 M2 L2 I0 (6) | **P1** | L |
| 68 | `observability-and-instrumentation` | CAT-04 | C0 H2 M2 L1 I1 (6) | **P1** | M |
| 69 | `play-store-review` | CAT-05 | C0 H0 M4 L2 I0 (6) | **P2** | M |
| 70 | `privacy-and-declarations` | CAT-05 | C0 H0 M2 L2 I1 (5) | **P2** | M |
| 71 | `r8-analyzer` | CAT-07 | C0 H0 M2 L2 I1 (5) | **P2** | S |
| 72 | `release-pipeline` | CAT-07 | C0 H2 M1 L1 I1 (5) | **P1** | L |
| 73 | `requesting-code-review` | CAT-08 | C0 H0 M2 L2 I1 (5) | **P2** | M |
| 74 | `source-driven-development` | CAT-02 | C0 H0 M1 L2 I1 (4) | **P2** | M |
| 75 | `systematic-debugging` | CAT-08 | C0 H0 M2 L2 I1 (5) | **P2** | M |
| 76 | `ui-visual-composition` | CAT-09 | C0 H0 M1 L2 I1 (4) | **P2** | M |
| 77 | `ux-usability-foundations` | CAT-09 | C0 H0 M1 L2 I1 (4) | **P2** | M |
| 78 | `ux-writing-content-design` | CAT-09 | C0 H0 M1 L2 I1 (4) | **P2** | M |
| 79 | `workers-best-practices` | CAT-12 | C0 H0 M0 L3 I2 (5) | **P2** | S |
| 80 | `workers-development` | CAT-12 | C0 H0 M1 L1 I1 (3) | **P2** | S |
| 81 | `workers-profiling` | CAT-12 | C0 H0 M1 L1 I1 (3) | **P2** | S |
| 82 | `wrangler` | CAT-12 | C0 H0 M0 L3 I1 (4) | **P3** | M |
| 83 | `wrangler-coder` | CAT-12 | C0 H1 M2 L2 I1 (6) | **P0** | S |
| 84 | `writing-plans` | CAT-08 | C0 H0 M2 L1 I1 (4) | **P2** | M |

**Counts:** P0 = **20** skills · P1 = **23** skills · P2 = **39** skills · P3 = **1** skill · No change = **1** skill · **Total = 84 skills.** Plus 1 cross-skill plan item (skills-lock.json completion, §7, assigned P1 / Stage 5).

## 12. Validation performed for this plan (Stage 3)

Performed by the Stage 3 agent (2026-11-30, HEAD `2c45e90`). No skill file and no `skills-lock.json` was modified in this stage (see the git-status check below).

1. **Coverage — all 84 skills appear, exactly once in the coverage table (§11).** Script-checked: the §11 table was generated from the Stage 0 inventory order (root skill + 83 directories, alphabetical) and cross-checked against `ls .agents/skills` (83) + `./SKILL.md` (1); the priority lists were asserted to partition the 84 names exactly (20 + 23 + 39 + 1 + 1 = 84) by the generator script before writing. The per-skill sections (§§2–6) contain one section per skill, in the same order as the table.
2. **Spot-check of planned changes against finding IDs (10+ checked):** B-api-endpoint-creator-1 (Critical → P0 quarantine/retire/rewrite decision); R00-1/R00-2 (root skill, P0); AIS-1/AIS-2 (security snippets, P0); ASH-1/ASH-2 (dead router/false deps, P0); APR-1 (profiler router, P0); ACC-1/AMF-1 (Orbittasks pass, P0); D-01/D-06 (Media3 pin 1.10.1 → 1.6.1, P0 shared pass); D-87 (`wrangler init` deprecated, P0); ABW-1/ADP-1 (Hilt prescriptions, P0 Hilt pass); E2E-1/E2E-2 (Maestro decision-gated, P1 — correctly *not* treated as a typo fix); APS-5 (near-duplicate, boundary decision D-APS, no merge — correctly not merged). No spot-check found a planned change contradicting the audit or the Stage 2 standard.
3. **No planned change touches app source / build / DB / UI.** Every skill entry's "Files to modify" is limited to that skill's `SKILL.md` and its named supporting files, plus `skills-lock.json` (§7) and (only if a decision authorises it) the adoption artefacts flagged in D-MAESTRO/D-PLANS. No entry proposes editing `app/src/**`, `app/build.gradle.kts`, `gradle/libs.versions.toml`, workflows, or any database/UI file. The §0.4 scope guard states this explicitly.
4. **No merge/delete proposed on superficial similarity.** §0.2 and §10 record this; the only deletion/retirement candidate (`api-endpoint-creator`) is evidence-based (Critical finding: whole skill targets a Micronaut/PostgreSQL backend that does not exist) and is a *decision*, not an executed deletion.
5. **No skill file or `skills-lock.json` modified:** `git status --porcelain=v1` was checked before and after writing the two output files (see the final report for the exact output). The only new files are the two Stage 3 outputs under `Docs/AgentSkills/ROADMAP/`; the pre-existing dirty working tree (`app/src/**`, `.github/workflows/android-ci.yml`, `docs/CI-FIX-LOG.md` — concurrent CI work) was left untouched.
6. **Known limits of this validation:** (a) the 386/393 finding-row extraction gap (§0.3) — per-skill finding *counts* are register-authoritative, but 7 finding rows were not reproduced verbatim in the plan text; implementing batches must re-read those audit sections; (b) link/claim verification inside the plan was not re-run against the live filesystem for every cited path (the audit's evidence is cited, not re-derived); (c) the `computedHash` algorithm and the 11th licence finding could not be determined from the repo (recorded as open research items in §7 and §8.4, not resolved by guessing).

**Files written by this stage (only these two):**
- `Docs/AgentSkills/ROADMAP/03_ALL_SKILLS_REMEDIATION_PLAN.md` (this file)
- `Docs/AgentSkills/ROADMAP/03_IMPLEMENTATION_ORDER.md`
