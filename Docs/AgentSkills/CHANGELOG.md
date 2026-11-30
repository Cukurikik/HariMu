# Agent Skills — Changelog

Changelog for the HariMu agent-skills program (inventory → audit → standards
→ plan → remediation, Stages 0–7). All dates 2026-11-30 (WIB) unless stated.
This file is updated by each stage; entries record what was created or
changed and the decisions taken, not the full detail (that lives in the
per-stage reports under `Docs/AgentSkills/AUDIT/` and `ROADMAP/`).

## Stage 0 — Inventory (2026-11-30)

- Inventoried the repo's skills: **84 skills** (84 `SKILL.md` entrypoints,
  847 files under `.agents/`), no duplicate frontmatter `name` values, no
  duplicate directory basenames.
- Files created:
  - `Docs/AgentSkills/AUDIT/00_REPOSITORY_SKILL_INVENTORY.md`
  - `Docs/AgentSkills/AUDIT/00_SKILL_DIRECTORY_MAP.md`

## Stage 1 — Audit (2026-11-30)

- Audited all 84 skills against the repo (code, version catalog, manifests,
  workflows). **393 findings** registered: 1 Critical, 68 High, 142 Medium,
  125 Low, 57 Informational.
- Files created:
  - `Docs/AgentSkills/AUDIT/01_FINDINGS_REGISTER.md` (authoritative counts
    and finding IDs)
  - `Docs/AgentSkills/AUDIT/01_INDIVIDUAL_SKILL_AUDIT.md` (per-skill detail)

## Stage 2 — Standards (2026-11-30)

- Wrote the skill documentation standard, metadata/structure guide, and
  taxonomy/relationships guide that Stages 4–7 remediate against.
- Files created:
  - `Docs/AgentSkills/STANDARDS/02_SKILL_DOCUMENTATION_STANDARD.md`
  - `Docs/AgentSkills/STANDARDS/02_SKILL_METADATA_AND_STRUCTURE_GUIDE.md`
  - `Docs/AgentSkills/STANDARDS/02_SKILL_TAXONOMY_AND_RELATIONSHIPS.md`

## Stage 3 — Plan (2026-11-30)

- Wrote the remediation plan for all 84 skills and the implementation order
  (batches 0–4). Priorities: P0 = 20 skills, P1 = 23, P2 = 39, P3 = 1,
  no change = 1 (`mobile-design`). Batch 1 = Stage 4 (P0, 20 skills);
  Batch 2 = Stage 5 (P1, 23 skills + `skills-lock.json` completion);
  Batch 3 = Stage 6 (P2, 39 skills); Batch 4 = Stage 7 (P3, 1 skill).
  One skill per batch; shared passes (Media3 pin, Hilt, Orbittasks,
  dead-link) run before one-off edits inside Batch 1.
- Decisions opened (Batch 0): D-API (`api-endpoint-creator` — quarantine vs
  retire vs full rewrite), D-AUTO, D-TEST, D-MAESTRO, D-KMP, D-HONO,
  D-LAYOUT, D-LOCK-HASH research, 11th licence-finding reconciliation.
- Files created:
  - `Docs/AgentSkills/ROADMAP/03_ALL_SKILLS_REMEDIATION_PLAN.md`
  - `Docs/AgentSkills/ROADMAP/03_IMPLEMENTATION_ORDER.md`

## Stage 4 — P0 remediation, Batch 1 (2026-11-30)

- Remediated all **20 P0 skills** (20/20): `harimu-android-dev`,
  `android-accessibility`, `android-background-work`,
  `android-coil-compose`, `android-data-persistence`,
  `android-intent-security`, `android-kotlin-coroutines`,
  `android-media-files-sharing`, `android-profiler`,
  `android-security-hardened`, `android-ui-states-validation`,
  `api-endpoint-creator`, `cloudflare-worker-dev`, `investigation-mode`,
  `kotlin-android-ci`, `media3-inspector-metadata-thumbnails`,
  `media3-test-utils-robolectric`, `media3-transformer-editing`,
  `media3-video-effects-lottie-muxer`, `wrangler-coder`.
- Files changed: **44** (+644/−367), all skill docs plus
  `02-KATALOG-FITUR.md` (root fix), including 1 deletion
  (`android-coil-compose/scripts/run_examples.sh`). Shared passes done:
  Media3 pin `1.10.1` → `1.6.1` (4 skills), Hilt → `AppContainer` (3
  skills), Orbittasks re-pointing (3 skills), dead-link pass, licence pass
  (AIS-3, APR-8), scripts-executable pass.
- Validation: full diff reviewed; all 20 frontmatters YAML-parse with
  `name` == directory; 104 local links across the 36 edited skill `.md`
  files all resolve (22 in the entrypoints); residual-defect greps clean
  (no `1.10.1`, no Orbittasks fixture, Hilt only as labelled "no Hilt"
  notes). No `app/src/**`, build, DB, or UI change; `skills-lock.json`
  untouched; no commit/push.
- Decisions recorded:
  - **D-API — DEFERRED.** `api-endpoint-creator` was quarantined (banner in
    `SKILL.md` + all three supporting files, false "real patterns" claim
    fixed, bounded Kotlin fix), not retired or rewritten. Retire vs full
    rewrite still needs an owner decision; the decision moves to Batch 2 /
    Stage 5, and the skill must not be re-added to the lock before it is
    decided.
  - **ASH-5 — TRIM, not re-vendor.** `android-security-hardened` was
    trimmed to the guides that exist; the 10+ missing upstream guide files
    were not re-vendored (scope expansion with no source to vendor from).
    Every removal is recorded in the file itself.
- Open items carried forward (see `04_P0_REMEDIATION_REPORT.md` §7 for the
  full list): 11 P0 findings left open from Group A scope (R00-3, R00-4,
  R00-5, R00-6, ABW-2, ABW-3, ACC-4, ACC-5, AIS-4, AKC-4, AKC-5 — R00-7
  was closed incidentally by the R00-1 edit; R00-5/R00-6 are explicitly
  Batch 1 per the implementation order); the §3.4 pulled-forward one-liners
  in P1/P2 skills were not executed; Batch 0 items other than D-API (six P1
  decisions, D-LOCK-HASH research, 11th licence-finding reconciliation)
  were not done and gate Batch 2.
- Files created:
  - `Docs/AgentSkills/AUDIT/04_P0_REMEDIATION_REPORT.md` (consolidated;
    the three group reports A/B/C were merged into it and deleted)
  - `Docs/AgentSkills/CHANGELOG.md` (this file)

## Stage 5 — P1 remediation, Batch 2 (2026-11-30)

- Remediated all **23 P1 skills** (23/23): `agp-9-upgrade`, `android-cli`,
  `android-e2e-verification`, `android-navigation-deeplinks`,
  `android-performance-observability`, `android-testing`, `antislop`,
  `antislop-layoutmobile`, `api-and-interface-design`,
  `api-security-hardening`, `cloudflare`, `cloudflare-security-hardening`,
  `compose-multiplatform-patterns`, `compose-state-and-effects`,
  `dependency-conflict-resolver`, `design-intelligence`, `design-system`,
  `design-workflow`, `gradle-build-performance`,
  `gradle-kotlin-dsl-doctor`, `mobile-security-coder`,
  `observability-and-instrumentation`, `release-pipeline`.
- Stage 4 top-up: all **11** open P0 gaps closed (R00-3, R00-4, R00-5,
  R00-6, ABW-2, ABW-3, ACC-4, ACC-5, AIS-4, AKC-4, AKC-5; R00-7 was already
  closed in Stage 4). Root top-up also recorded `docs/DECISIONS.md` entry
  31 (CI primary + local verification now permitted/expected, per the
  owner order of 2026-11-30 03:45 WIB).
- Files changed by the groups: Group A 29 files (21 P1 + 8 top-up,
  +422/−149 on the P1 files), Group B 6 files (+96/−50), Group C 12
  modified + 1 new file (+359/−220, incl. the new native-Android CI
  template `release-pipeline/templates/android-github-actions.yaml`); plus
  the root top-up files (`SKILL.md`, `01-ARSITEKTUR.md`,
  `docs/DECISIONS.md`). No `app/src/**`, build, DB, or UI change; no
  commit/push.
- Validation (consolidation re-run): frontmatter 23/23 pass (`name` ==
  directory, `description` present); local links across the 23 edited
  `SKILL.md` files 52 checked, 0 broken (1 expected exception: the
  `android-cli` screenshot path pattern, a file the agent creates at
  runtime). Order §3.4 pulled-forward one-liners touching P1 skills are
  done; the §3.4 items touching P2 skills remain Stage 6 work.
- Lock completion (LOCK-1): coverage **20/83 → 84/84** (64 entries added).
  **D-LOCK-HASH resolved** — the algorithm is the vercel-labs/skills
  folder hash (SHA-256 over `path + NUL + length + NUL + content`, CRLF→LF
  for text files, sorted by UTF-8 path bytes, excluding `metadata.json`,
  `.git`, `__pycache__`, `__pypackages__`); it reproduces all 20 stored
  hashes from the HEAD tree (20/20) and all 3 README test vectors.
  Licence count reconciled: **9** dangling-`LICENSE.txt` findings, not 11
  (the 11th rows are D-21, a different defect, and ASH-2, an incidental
  mention). `skillPath` normalised by the consolidation: `null` for all 64
  new (local) entries per Standard §5.3 / plan §7, `repoPath` kept, the 20
  original entries untouched; hashes unchanged (84/84) and a 4-entry sample
  still re-verifies from the HEAD tree.
- **Lock drift note:** the lock hashes were computed over the HEAD tree
  (`2c45e90`) while Stage 4/5 edits are uncommitted, so **43/84** stored
  hashes differ from the working tree as re-measured by the consolidation
  (the lock worker measured 31/84 before the Stage 5 edits landed). The
  lock must be refreshed (recompute hashes) after the skill edits are
  committed; until then it reflects the last committed tree.
- Decisions applied (reversible, documentation-only): **D-AUTO**
  (non-interactive default `during`/`after`), **D-LAYOUT** (web-only scope
  label), **D-KMP** (KMP-only / future-use scope label), **D-HONO**
  (Worker-native rewrite of both security skills against the real gateway
  code), plus scope-label-don't-delete for the `design-system` Slide System
  section and a Compose output format (Format 4) for
  `design-intelligence`.
- Decisions deferred to the owner (decision-independent scoping done):
  **D-TEST** (add `ui-test-junit4`/`ui-test-manifest`, bump Compose BOM to
  a version shipping `ui-test` 1.11.0-alpha03+, adopt Turbine/Roborazzi/
  Paparazzi/UI Automator?), **D-MAESTRO** (adopt Maestro — install step,
  `.maestro/` flows, CI step, optional `maestro cloud` account/budget?),
  Hono adoption for `backend/ai-gateway`, observability-tooling adoption
  (Firebase Crashlytics + Timber + Macrobenchmark, D-24), adding
  `-assumenosideeffects` to `app/proguard-rules.pro` (D-25), creating
  `docs/runbooks/` (D-26), kill-switch host — Cloudflare Worker + KV vs
  static JSON on CDN/R2 — and app wiring (D-46), publishing the native CI
  template as a real workflow / Play Publisher / App Distribution (D-45
  follow-up), benchmark-module / Baseline-Profile setup, `android` CLI
  adoption, `metadata.version` policy, `allowed_tools` vs `allowed-tools`
  spelling; **D-API** still deferred (quarantine stands), **D-20**
  boundary decision moves to Stage 6.
- Files created:
  - `Docs/AgentSkills/AUDIT/05_P1_REMEDIATION_REPORT.md` (consolidated;
    the four group reports A/B/C/LOCK were merged into it and deleted)
  - `Docs/AgentSkills/CHANGELOG.md` (this file, Stage 5 entry)

## Stage 6 — P2 remediation, Batch 3 (2026-11-30)

- Remediated all **39 P2 skills** (39/39): `accessibility-inclusive-design`,
  `android-benchmark-comparison`, `android-debugging`,
  `android-permissions-activity-results`, `android-permissions-security`,
  `android-security-best-practices`, `anr-audit-and-fix`, `antislop-code`,
  `antislop-copywriting`, `antislop-human`, `antislop-ui`,
  `cloudflare-deploy`, `cloudflare-workers-ai`, `compose-animations`,
  `compose-component-design`, `compose-ui-testing-patterns`,
  `durable-objects`, `ffmpeg`, `gateway-workers`,
  `google-mobile-ads-validate`, `identity-and-signing`, `impeccable`,
  `jetpack-compose-performance`, `kotlin-backend-jpa-entity-mapping`,
  `kotlin-tooling-immutable-collections-0-5-x-migration`, `litert-runtime`,
  `play-store-review`, `privacy-and-declarations`, `r8-analyzer`,
  `requesting-code-review`, `source-driven-development`,
  `systematic-debugging`, `ui-visual-composition`,
  `ux-usability-foundations`, `ux-writing-content-design`,
  `workers-best-practices`, `workers-development`, `workers-profiling`,
  `writing-plans`.
- Files changed by the groups: Group A 22 files (+367/−397), Group B 21
  modified + 1 created (incl. the 1,920-insertion Hono→Worker-native
  template rewrite in `cloudflare-workers-ai`, route count preserved 48 →
  48), Group C 20 files (+153/−54) + `verify-links.sh` executable, Group D
  19 files (+212/−36) + `find-polluter.sh` executable; **83 files total in
  the 39 P2 directories**. Boundary statements written for every overlap
  cluster on both sides (accessibility, benchmark, android-permissions,
  android-security, debugging, compose, ux/design, plans/review); the
  consolidator added the three still-missing reciprocal lines
  (`android-accessibility`, `android-profiler`, `android-intent-security`)
  and the four still-missing Cloudflare selection pointers
  (`cloudflare-security-hardening`, `cloudflare-worker-dev`, `wrangler`,
  `wrangler-coder`). No `app/src/**`, build, DB, or UI change; no
  commit/push.
- Cloudflare index + router: new `cloudflare-deploy/references/INDEX.md`
  (495 lines) indexes all **307** reference files in 60 product
  directories (307 + 129 in `cloudflare/references/` = the 436 files in the
  brief); retrieval rule stated (README first, then only the file for the
  task). Router section "Which of the 12 Cloudflare/workers skills?" added
  to `cloudflare` (names all 12; adds an explicit `durable-objects` row the
  taxonomy CAT-12 omits); all 11 other skills now carry a one-line pointer
  back to it.
- Order §3.4 pulled-forward one-liners are now **all closed**: the P1 items
  in Stage 5, the P2 items in this stage (`antislop-code`/`antislop-copywriting`/
  `antislop-ui` finding 1, `compose-animations`/`compose-component-design`/
  `compose-ui-testing-patterns` finding 1, `gateway-workers` finding 1,
  `r8-analyzer` D-40, `source-driven-development` D-55,
  `workers-best-practices` D-76), plus three licence one-liners found still
  pending at batch start (`anr-audit-and-fix` finding 1,
  `jetpack-compose-performance`, `litert-runtime`). The Stage 4 report's
  claim that these were done in Batch 1 was wrong; do not rely on it.
- Validation (consolidation re-run): frontmatter 39/39 pass (`name` ==
  directory, `description` present); local links across the 39 edited
  `SKILL.md` files 265 checked, 0 broken; every link in the new
  `cloudflare-deploy` index 307/307 resolves; §3.4 residual-defect greps
  clean. Group validation: A — 18 edited `.md` files' links all resolve,
  both rewritten `run_examples.sh` exit 0; B — 451 links 0 errors,
  5 `.ts` templates pass `node --check`; C — 16 changed `.md` files' links
  0 broken, `scan-sdks.mjs` reads the version catalog; D — 65 links pass
  under both GitHub-style and audit-style slug rules.
- Decisions applied: **D-PLANS** (plans save to the existing `.kilo/plans/`
  location, `.kilo/plans/YYYY-MM-DD-<feature-name>.md`;
  `docs/superpowers/plans/` deliberately NOT created — applied to both
  `writing-plans` and `requesting-code-review`); D-HONO already decided in
  Stage 5, applied here to `cloudflare-workers-ai` (Worker-native rewrite);
  D-60 applied as "mark `find-polluter.sh` Node-only" (Gradle port recorded
  as future work); licence lines per plan §8.4; immutable-collections
  "latest" kept with a `last-reviewed` date; Play Age Signals (D-31) and
  Cloudflare rate limits / SKAdNetwork IDs / Zod floor labelled
  not-re-verified with dated notes instead of fabricated re-verifications.
- Decisions deferred to the owner (decision-independent scoping done):
  **D-BENCH** (`android-benchmark-comparison` standalone vs fold into
  `android-profiler`), **D-APS** (which skill owns the near-duplicate
  `SecureBoundService` material — `android-permissions-security` vs
  `android-intent-security`), **D-IMPEC** (first-run download-and-execute of
  the `impeccable` engine binary approved, or vendor/pin offline?),
  `durable-objects` `skill-feedback.md` dedup (shared location needs a
  coordinator decision). Media3 workflow/verification spine: **no outcome
  exists in the plan or any group report — recorded as an open decision for
  Stage 8, not invented.**
- Open items carried forward (see `06_P2_REMEDIATION_REPORT.md` §7 for the
  full list): the four deferred decisions above; the Media3 spine decision;
  the `android-security-best-practices` ↔ permissions/intent boundary (no
  plan-assigned pair); `contrast-mcp.py` unregistered file; `anr-audit-and-fix`
  finding 6 and `durable-objects` finding 3 (Stage 8 external verification);
  `KULLANIM_KILAVUZU.md` deletion (owner scope decision); the lock-drift
  note from Stage 5 (lock must be refreshed after the skill edits are
  committed).
- Files created:
  - `Docs/AgentSkills/AUDIT/06_P2_REMEDIATION_REPORT.md` (consolidated;
    the four group reports A/B/C/D were merged into it and deleted)
  - `Docs/AgentSkills/CHANGELOG.md` (this file, Stage 6 entry)

## Stage 7 — P3 & future skills, Batch 4 (2026-11-30)

- Remediated the only P3 skill, `wrangler` (D-93/D-94, 2 lines in
  `.agents/skills/wrangler/SKILL.md`): D-93 drops the `cf-cli` reference
  (no such skill exists — verified 2026-11-30; matches the fix already in
  `cloudflare`, `workers-best-practices`, `gateway-workers`); D-94
  scope-notes the Workers Previews floor (≥ 4.135.0) against this repo's
  declared `wrangler ^4.20.0` — the lockfile currently installs 4.168.0,
  which meets the floor, so the note says "verify the installed version"
  rather than the plan's literal "upgrade first or skip" (recorded with
  evidence in the Stage 7 report). Boundary vs `wrangler-coder` verified:
  still agrees (retrieval-first `wrangler` vs worked-example library),
  no drift, no rewrite. D-95 no change; D-96 (`metadata.last_reviewed`)
  deferred to Stage 9.
- Future-skill candidates evaluated against the Stage 7 new-skill rules;
  **no new skill created**: `compose-focus-navigation` merged into
  `compose-state-and-effects` (Stage 5 work, verified — zero live
  references remain); `cf-cli` deferred (no `cf` project; gateway uses
  `wrangler dev`); `media3-video-playback` deferred (real playback surfaces
  exist but no live prerequisite citation and no evidenced guidance gap);
  `media3-workmanager-offline-ops` rejected (no offline media-download flow
  in the app); `streaming-media-architecture` rejected (disclaimer already
  in `media3-inspector-metadata-thumbnails`); `security-auditor` rejected
  (routing already removed in Stage 5; real audit skills named instead).
- Adoption-conditional items re-verified against the repo — **none adopted,
  all stay deferred**: Durable Objects (no bindings/code in
  `backend/ai-gateway`), Google Mobile Ads SDK, immutable-collections
  0.5.x, JPA/Spring backend, LiteRT, Maestro (D-MAESTRO: still a labelled
  proposal per Stage 5), Benchmark/Baseline Profile setup.
- Optional enhancements (§5.2): Cloudflare reference-dump index and
  `antislop-copywriting` finding 2 were already done in Stage 6;
  `cloudflare-deploy` finding 5 stays open for Stage 8.
- Taxonomy CAT-12 alignment (Stage 6 flag): the CAT-12 table already lists
  `durable-objects` as its own row — the gap was only in the selection-rule
  prose, which routed Durable Objects work to `cloudflare-worker-dev`.
  Applied the permitted trivial one-line correction to the rule
  ("stateful per-entity coordination → `durable-objects`"), aligning it
  with the table and the live `cloudflare` router; documented in the
  Stage 7 report, no other taxonomy change.
- No new skill created, so the inventory (84 skills), taxonomy counts, and
  roadmap were not updated — only the report, this changelog entry, the
  `wrangler` edit, and the one-line taxonomy alignment.
- Files created:
  - `Docs/AgentSkills/AUDIT/07_P3_AND_FUTURE_REPORT.md`
  - `Docs/AgentSkills/CHANGELOG.md` (this file, Stage 7 entry)

## Stage 8 — Cross-skill regression audit (2026-11-30)

- Re-audited all **84 skills** after remediation (every `SKILL.md` entrypoint
  re-read in full in its post-remediation state, plus the supporting files
  carrying Stage 1 findings; every Stage 1 Critical/High finding re-checked;
  ≥3 claimed fixes per skill spot-checked against the Stage 4/5/6/7 reports).
  No commit, push, merge, or branch change. No `app/src/**` file touched.
- Stage 1 Critical/High disposition (all 69): **64 fixed, 1 fixed-as-scoped**
  (`design-system` finding 1, fixed by scope-labelling per the P1 batch-lead
  decision), **4 still open** — all in slice B: `api-endpoint-creator`
  finding 1 [Critical] (mitigated by quarantine, D-API decision still open),
  `cloudflare-worker-dev` findings 5 (M-2, dead `pairs-with` entries) and 6
  (M-3, CORS template defaults to `*`), and `cloudflare` finding 3 (downgraded
  to Low L-9 in Stage 8; `cf` availability still unverified). No fixed
  Critical/High finding regressed.
- New defects found by Stage 8: **90** (0 Critical, 0 High, 17 Medium,
  53 Low, 20 Informational). Trivial one-line/mechanical repairs applied in
  the consolidation: **52 defect IDs** (7 Medium, 40 Low, 5 Informational)
  across 44 files, dry-run asserted 78/78 exact-match counts before apply.
  Remaining after repairs: **38 rows** (10 Medium, 13 Low, 15 Informational),
  of which 1 (L-4) is not a defect at all (fragment error — the skill's line
  citations were correct), so **37 genuinely open**. Per-skill verdicts:
  PASS 58 · PASS (Low/Info) 16 · PASS (decision) 3 · ISSUES 7 — 77/84 skills
  have no defect above Low.
- Report-claim corrections (Stage 8 §3.1, R-1–R-8): 8 earlier report claims
  corrected against the live files, including Stage 6 "Hono removed
  throughout" (false for `cloudflare-workers-ai/references/best-practices.md`,
  M-1, still open), Stage 6 "`./gradlew testDebugUnitTest` (the task CI uses)"
  (wrong — CI uses bare `gradle`; three skills repaired), and Stage 4 §7.3
  assigning `cloudflare-worker-dev` findings 5/6/7 to P2 (never executed;
  M-2/M-3 still open, L-16 repaired). The Stage 4/5/6/7 reports themselves
  were not rewritten; §3.1 is the correction record.
- Cross-skill checks: 0 broken local `.md` links in any skill entrypoint or
  top-level supporting file (the only broken links found are 3 inside vendored
  `cloudflare-deploy/references/` dumps, L-12, open); Cloudflare router names
  all 12 skills with a pointer line in each of the other 11 (8 anchored
  blockquotes + 3 plain-line wordings); `cloudflare-deploy` Product Index
  307/307 links resolve; no circular handoff found; no remediation-introduced
  duplication; every Stage 1 "preserve" item spot-checked still exists.
- Files created:
  - `Docs/AgentSkills/AUDIT/08_CROSS_SKILL_REGRESSION_AUDIT.md`
  - `Docs/AgentSkills/AUDIT/08_CONFLICTS_DUPLICATION_AND_LINK_CHECK.md`
- Working papers (`AUDIT/_stage8_fragments/`, 4 slice files) were backed up to
  `/tmp/stage8_fragments_backup/` and deleted from the repo after
  consolidation. This entry was added in Stage 10 (the Stage 9 entry records
  that the changelog had no Stage 8 entry at that point).

## Stage 9 — Documentation, index & maintenance system (2026-11-30)

- Finalized the documentation and maintenance system for the complete
  skills collection. **No skill file was modified in this stage** (no
  `.agents/skills/` or root `SKILL.md` change; verified by `git status`
  before/after — the only new files are under `Docs/AgentSkills/`).
  No commit, push, merge, or branch change.
- Files created:
  - `Docs/AgentSkills/README.md` — top-level entry point: what the
    skill system is, how to find a skill, how to add/update/retire
    one, where the audit/standards/roadmap live, and an honest status
    snapshot with numbers.
  - `Docs/AgentSkills/INDEX.md` — the catalogue: all **84 skills** with
    path, frontmatter description (truncated, verified), 12-category
    taxonomy assignment, remediation batch, and Stage 8 verdict.
    Generated by `MAINTENANCE/09_generate_index.py` from the live
    skill files; the script asserts 84/84, `name` == directory, and
    exact coverage of its mapping tables, and fails loudly on any
    mismatch.
  - `Docs/AgentSkills/MAINTENANCE/09_SKILL_SELECTION_GUIDE.md` — the
    decision procedure, the Cloudflare 12-skill router pointer, and
    task→skill mappings grounded in the real skills.
  - `Docs/AgentSkills/MAINTENANCE/09_MAINTENANCE_AND_UPDATE_POLICY.md`
    — how to discover, audit, update, validate, and retire skills;
    the Standard §7 quality checklist; troubleshooting guide; and the
    lock-refresh procedure.
  - `Docs/AgentSkills/MAINTENANCE/09_DEFERRED_IMPROVEMENTS.md` — the
    deferred list: all **38 open Stage 8 rows** reconciled by ID
    (10 Medium, 13 Low, 15 Informational; L-4 recorded as not-a-defect),
    the deferred owner decisions (D-API, D-MAESTRO, D-TEST, D-IMPEC,
    D-BENCH, D-APS, D-24, D-26, D-46, D-20, A-10, Media3 spine, Hono
    removal completion, etc.), the deferred future-skill candidates
    (`cf-cli`, `media3-video-playback`), the rejected candidates, and
    the adoption-conditional items — each with status, owner/decision
    needed, and what would unblock it.
  - `Docs/AgentSkills/MAINTENANCE/09_generate_index.py` — the index
    generator (stdlib + PyYAML only). The only new executable
    maintenance aid; run by hand, no CI job, no scheduled check.
- Validation (Stage 9, run by the stage):
  - Index generator: **84 rows** written; counts match the filesystem
    exactly (83 directories under `.agents/skills/` + root `SKILL.md`;
    84/84 frontmatter `name` == directory, descriptions present).
    Remediation split P0 20 / P1 23 / P2 39 / P3 1 / No change 1 /
    Quarantined 1. Stage 8 split PASS 58 / Low-Info 16 / decision 3 /
    ISSUES 7 (77/84 no defect above Low) — matches the Stage 8 report.
  - Link check over the six Stage 9 Markdown files: **95 relative
    links checked, 0 broken** (one link-prefix bug in the generated
    index — `../` instead of `../../` for skill paths — was caught by
    this check and fixed before delivery).
  - Deferred reconciliation: all 38 Stage 8 §5 IDs appear exactly once
    in the deferred list; no ID added, dropped, or renamed.
  - Lock verification: the Stage 5 hash algorithm (vercel-labs/skills
    folder hash) was re-implemented independently and reproduces
    **84/84 stored hashes from the HEAD tree (`2c45e90`)**; against the
    working tree **84/84 stored hashes differ** (every skill location
    has ≥1 uncommitted file) — the lock must be refreshed after the
    skill edits are committed (procedure in the maintenance policy §5).
  - No skill file modified: `git status` on `.agents/` and `SKILL.md`
    is identical before and after this stage.
- Discrepancies found (recorded, not silently fixed):
  - The changelog itself has **no Stage 8 entry** — Stages 0–7 only.
    Stage 9 does not retroactively write one; the two Stage 8 reports
    are the record.
  - The root skill's frontmatter description still says "±160 tool"
    while `02-KATALOG-FITUR.md` counts 182 entries / 7 groups
    (residual of Stage 1 finding R00-2; recorded as N-2 in the
    deferred list). The index quotes the frontmatter verbatim and
    footnotes the discrepancy.
  - `litert-runtime` still references `./gradlew` in 6 places
    (recorded as N-1 in the deferred list; the repo has no `gradlew`
    wrapper).
- Deliberately not created: no new templates (the Standard's Appendix A
  skeleton + the metadata guide §2.4 canonical layout already serve as
  the new-skill template; a second one would duplicate them); no
  separate cross-skill relationship-map file (the taxonomy §3–§4 and
  the conflicts file §4 already hold the relationship map and handoff
  verification — the selection guide points at them); no CI job, no
  scheduled audit, no loader, no automation beyond the index
  generator (proposed automation is documented as proposed in the
  maintenance policy §7/§10, not pretended to exist).
- Files created:
  - `Docs/AgentSkills/README.md`
  - `Docs/AgentSkills/INDEX.md`
  - `Docs/AgentSkills/MAINTENANCE/09_SKILL_SELECTION_GUIDE.md`
  - `Docs/AgentSkills/MAINTENANCE/09_MAINTENANCE_AND_UPDATE_POLICY.md`
  - `Docs/AgentSkills/MAINTENANCE/09_DEFERRED_IMPROVEMENTS.md`
  - `Docs/AgentSkills/MAINTENANCE/09_generate_index.py`
  - `Docs/AgentSkills/CHANGELOG.md` (this file, Stage 9 entry)

## Stage 11 — Repeatable skill audit workflow (2026-11-30)

- Designed the repeatable maintenance/audit procedure for the skill
  system, for use after future repository changes. No skill file was
  modified in this stage; no commit, push, merge, or branch change; no
  `app/src/**` change; no CI job, cron, workflow, script file, or
  dependency added.
- The procedure (`Docs/AgentSkills/MAINTENANCE/11_REPEATABLE_SKILL_AUDIT_WORKFLOW.md`)
  covers: Phase A detection of added/removed/renamed/changed skills
  (Stage 0 discovery commands vs the recorded baseline); Phase B
  affected cross-references (Stage 8 grep method); Phase C skills
  mentioning changed architecture/dependencies/paths/tools/workflows
  (with the repo's verified pins table: Media3 1.6.1, AGP 9.1.1,
  Gradle 9.3.1 invoked as bare `gradle`, no `gradlew` wrapper, single
  `:app` module, only `backend/ai-gateway`); Phase D revalidation
  (count gate, frontmatter check, scoped link sweeps, index-generator
  re-run, lock-hash re-verification with the determined vercel-labs/skills
  folder-hash algorithm — published as a copy-pasteable script in the
  workflow's Appendix B, not as a repo file); Phase E staleness signals
  (E1–E8); Phase F audit-report format
  (`Docs/AgentSkills/AUDIT/11_YYYY-MM-DD_SKILL_AUDIT.md`); Phase G safe,
  reviewable remediation plan (P0–P3 per the Stage 3 definitions, with
  approval gates — the audit never edits a skill itself); and a manual
  fallback using only `ls`/`find`/`grep`/read.
- Trigger/schedule is a recommendation only (§1.2): after skill edits,
  dependency upgrades, CI changes, architecture decisions, deferred-list
  decisions, or at most quarterly. No schedule was installed.
- Automation considered and deliberately not built (§10): no CI job
  (owner approval needed; GitHub App cannot push workflow files, 403
  iter-18 record), no scheduled audit, no new script file (the generator
  and policy one-liners are reused), no lock refresh inside the audit
  (forbidden before commit, policy §5.3).
- Dry run (Appendix A of the workflow file, all commands run in this
  stage): discovery 84 skills / 83 directories / 0 symlinks; diff vs
  HEAD 180 files +5,331/−3,508 (Stage 10 recorded 179 — the +1 is the
  mode-only `trace_processor` change, not new content); **zero skill
  files changed since the Stage 10 gate** (mtime check empty);
  frontmatter 84/84 pass except the two known `allowed_tools` flags
  (I-4/D-90); skill link sweep 694 checks, 1 known non-defect
  (`android-cli` runtime screenshot); live-Docs links 95/95 pass; index
  generator exit 0, 84 rows, same verdict split as Stage 10; lock hash
  `--head` 84/84 match, `--work` 0/84 match (the known N-3 drift —
  expected while the Stages 4–10 edits are uncommitted); `bash -n` and
  `py_compile` pass. A naive link sweep over all of `Docs/AgentSkills/`
  flags 45 quoted fragments inside historical audit reports — recorded
  as the reason the procedure scopes the link check to live docs only.
  Checks not run: external URL fetching, `design-system` pytest
  (unrunnable, no pytest), `impeccable` binary verification (gated,
  D-IMPEC), lock refresh (forbidden before commit), full 84-skill
  re-read (out of scope for a maintenance audit).
- Note: this changelog still has **no Stage 10 entry** (Stage 10 added
  only the Stage 8 entry; see `FINAL/10_FINAL_SKILL_SYSTEM_REPORT.md`).
  The Stage 11 entry is appended here without retroactively writing one.
- Files created:
  - `Docs/AgentSkills/MAINTENANCE/11_REPEATABLE_SKILL_AUDIT_WORKFLOW.md`
  - `Docs/AgentSkills/CHANGELOG.md` (this file, Stage 11 entry)
