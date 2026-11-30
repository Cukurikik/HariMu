# 07 — P3 & Future Skills Report (Stage 7, Batch 4)

**Stage:** 7 — Optional Enhancements (P3) & Future Skills. **Date:** 2026-11-30 (WIB).
**Repository:** `Cukurikik/HariMu`, branch `main`, HEAD `2c45e90`.
**Sources:** Stage 3 plan (`Docs/AgentSkills/ROADMAP/03_ALL_SKILLS_REMEDIATION_PLAN.md` §5/§5.2,
`03_IMPLEMENTATION_ORDER.md` §6 Batch 4), Stage 1 audit
(`01_INDIVIDUAL_SKILL_AUDIT.md`, `01_FINDINGS_REGISTER.md`), Stage 2 taxonomy
(`02_SKILL_TAXONOMY_AND_RELATIONSHIPS.md`), Stage 5 report (D-MAESTRO,
`security-auditor` disposition), Stage 6 report (CAT-12 flag, Cloudflare index,
`antislop-copywriting` finding 2, `cloudflare-deploy` finding 5), and direct
verification against the repo on 2026-11-30 (greps and file reads cited per item).
**Scope:** skill docs only. No `app/src/**`, build config, DB, or UI change was
made. No commit, push, merge, or branch change. No new skill was created.

## 1. `wrangler` (the only P3 skill) — D-93 / D-94 done

File edited: `.agents/skills/wrangler/SKILL.md` (2 lines changed, nothing else).

### D-93 [Low] — `cf-cli` reference dropped

- **Before:** "…use the Cloudflare CLI (`cf`) instead: load the `cf-cli` skill
  if it is installed, or follow [Use cf with coding agents](…)."
- **After:** "…use the Cloudflare CLI (`cf`) instead: follow [Use cf with coding
  agents](…). There is no `cf-cli` skill in this repo — verified 2026-11-30,
  `ls .agents/skills` — so do not route `cf` work through a skill that does
  not exist."
- **Why this wording:** the plan's recommended change was "drop the `cf-cli`
  reference or create the skill (Stage 3/7)". The skill is not created (§2,
  `cf-cli` deferred — no `cf` project exists), so the reference is dropped.
  The wording matches the identical fix already applied in Stages 5/6 to the
  neighbouring skills (`cloudflare` SKILL.md:15, `workers-best-practices`
  SKILL.md:64, `gateway-workers` SKILL.md:46), so all four skills now agree.
  The Cloudflare docs link is kept — the `cf` path itself is real, only the
  skill reference was false.
- **Verification:** `grep -rn "cf-cli" .agents/skills/wrangler/` now returns no
  routing to an installed skill; the only remaining `cf-cli` mentions in live
  skills are the explicit "not installed" notes (`cloudflare`,
  `workers-best-practices`, `gateway-workers`) and the `cloudflare` router
  table rows that name it as a not-installed skill with a docs link instead.

### D-94 [Low] — Previews version floor scope-noted, with a correction to the plan's suggested wording

- **Before:** "Workers Previews requires project-local Wrangler 4.135.0 or
  later; project commands do not use a newer global installation. Check the
  project's pinned version and make any required dependency upgrade explicit."
- **After:** same sentences, plus the parenthetical: "(This repo declares
  `wrangler ^4.20.0` in `backend/ai-gateway/package.json` — a range that admits
  versions below the floor — so verify the installed version before using
  Previews; the lockfile currently installs 4.168.0, which meets the floor.)"
- **Why not the plan's literal wording:** the plan suggested "this repo pins
  ^4.20.0 — upgrade first or skip". That is inaccurate as a statement about
  the repo today. Verified 2026-11-30: `backend/ai-gateway/package.json:18`
  declares `"wrangler": "^4.20.0"`, and
  `backend/ai-gateway/package-lock.json` installs **4.168.0**, which is
  **≥ 4.135.0** and therefore already meets the Previews floor. The real risk
  is the declared range, which admits versions below the floor on a fresh
  install — so the note says "verify the installed version", not "upgrade
  first or skip". Writing the plan's wording would have introduced a false
  claim; the deviation is recorded here, per the Operating Contract (no
  invented facts; verify against code).
- **Verification:** both cited files exist and the values above were read from
  them in this stage.

### Boundary vs `wrangler-coder` — verified, no drift, no rewrite

- `wrangler-coder` SKILL.md:13 (P0 edit, Stage 4) states: "this skill is the
  worked-example and command library. The `wrangler` skill is retrieval-first
  — before writing commands or config for a version you have not verified,
  follow its rule: check the installed `wrangler --help` / `wrangler
  <command> --help`, the installed `wrangler/config-schema.json`, and current
  Cloudflare docs, and use the project's pinned Wrangler version."
- `wrangler` SKILL.md still agrees: "Use the project's Wrangler version and
  retrieve the relevant documentation before writing commands or
  configuration. … do not rely on memorized examples." Retrieval-first on the
  `wrangler` side, worked-example library on the `wrangler-coder` side — the
  same split the P0 edit stated.
- `wrangler-coder`'s pin statement ("The repo's gateway pins Wrangler
  `^4.20.0` (`backend/ai-gateway/package.json`)") is accurate as a declared
  range (verified above). No edit was made to `wrangler-coder`.

### D-95 / D-96 — not changed in this stage

- **D-95 [Low]** (Cloudflare MCP `docs` tool assumption): the plan's
  recommendation is "no change needed; note the MCP path as
  environment-dependent (Stage 2)". No change made — the skill already phrases
  it conditionally ("if available").
- **D-96 [Informational]** (`metadata.last_reviewed`): the plan recommends
  adding it "on next touch". This stage's task scope is D-93/D-94 only, so the
  field was **not** added here. It is recorded as an open item for Stage 9
  (maintenance system, which owns version/`last-reviewed` policy), not
  silently dropped.

## 2. Future-skill candidates — verdicts

Evaluated against the Stage 7 new-skill rules (use case not already handled by
an existing skill; clear trigger and scope; intended audience and workflow;
why a separate skill is justified; relationship to existing skills;
verification and maintenance defined; metadata compatible; entrypoint focused
with long material in supporting files; no speculative skills with no real use
case). A candidate was created **only** if it passed all rules **and** its use
case is demonstrably real in this repo — the operative test being a live skill
today citing it as a prerequisite whose guidance is genuinely missing. No
candidate met that test.

| Candidate | Verdict | One-line reasoning |
|---|---|---|
| `compose-focus-navigation` | **Merged into an existing skill** (already done in Stage 5; verified here) | Focus guidance was inlined into `compose-state-and-effects`; no live skill references the missing skill any more. |
| `cf-cli` | **Deferred** | No `cf` project exists in this repo; the gateway uses `wrangler dev`. Revisit if a `cf` project appears. |
| `media3-video-playback` | **Deferred** | Real playback surfaces exist in the app, but no live skill cites it as a prerequisite and no concrete playback-guidance gap is evidenced. |
| `media3-workmanager-offline-ops` | **Rejected** | No offline media-download flow exists in the app; no live skill cites it. Re-open only if such a flow lands. |
| `streaming-media-architecture` | **Rejected** | Already handled: `media3-inspector-metadata-thumbnails` carries an explicit "no such skill — do not start from it" disclaimer; architecture guidance is task-level, not a separate skill. |
| `security-auditor`-style triage | **Rejected** | Already decided in Stage 5: the routing was removed from `mobile-security-coder` and the real audit skills are named instead. Do not create. |

### 2.1 `compose-focus-navigation` — merged (Stage 5 work, verified in Stage 7)

- **Evidence:** `grep -rn "compose-focus-navigation" .agents/` returns **zero**
  hits in live skills (the only remaining mentions are in the Stage 0/1 audit
  artifacts, which record the dead links as found). The Stage 5 edit inlined
  the guidance into `compose-state-and-effects` SKILL.md:73: "Focus ownership
  and keyboard/TV/D-pad behavior | No dedicated focus-navigation skill exists
  in this repo — handle focus ownership inline: keep `FocusRequester` with the
  composition that owns the focusable UI, request focus from a keyed effect
  (not from composition), and verify keyboard/TV/D-pad traversal on the real
  screen." `android-accessibility` Step 4 ("Focus Order", SKILL.md:171–216)
  covers focus order, `FocusRequester`, and dialog focus with working code.
- **Rules check:** the use case *is* handled (inlined guidance + accessibility
  skill), so a separate skill fails rule 1. No new skill. The plan's
  alternative ("either inline … or create it as a real skill") is satisfied by
  the inline branch, completed before this stage.

### 2.2 `cf-cli` — deferred

- **Evidence:** the repo has exactly one Cloudflare project,
  `backend/ai-gateway`, which has a `wrangler.toml` and runs `wrangler dev`
  (`package.json:8`). No `cloudflare.config.ts`, no `cf`-managed project, no
  `.agents/skills/cf-cli`. The `cloudflare` router (SKILL.md:15) already routes
  non-Wrangler projects to the `cf` docs with an explicit "not installed" note.
- **Rules check:** fails the "demonstrably real use case" test — there is no
  `cf` project to trigger it. Creating it would be a speculative skill (rule
  9). **Deferred**, not rejected: the trigger is well-defined (a `cf` project
  appears), so the candidate stays on the list for a future stage to re-check.
  The D-93 edit (§1) removes the last live routing that treated it as an
  installed skill.

### 2.3 `media3-video-playback` — deferred

- **Evidence for a real need:** the app genuinely does Media3 playback —
  `gradle/libs.versions.toml:13,64` pins Media3 `1.6.1` with `media3-exoplayer`
  and `media3-ui-compose` wired in `app/build.gradle.kts:176–177`, and
  ExoPlayer is used by real code (`core/media/Media3TransformerEngine.kt`,
  `feature/studios/AudioStudioPlaybackController.kt`,
  `feature/studios/VideoEditorScreen.kt`,
  `core/design/video/VideoPreview.kt`).
- **Evidence against creating it now:** no live skill cites
  `media3-video-playback` as a prerequisite today (`grep` across
  `.agents/skills/` returns zero hits — the P0/P2 batches already dropped the
  citations), and no audit finding evidences a concrete playback-guidance gap
  (no agent failure, no missing workflow, no wrong-version trap tied to
  playback). The four existing Media3 skills cover their niches
  (inspector/metadata/thumbnails, test-utils/Robolectric,
  transformer-editing, video-effects/Lottie/muxer) and were pin-corrected to
  1.6.1 in Stage 4.
- **Rules check:** a trigger and scope could be defined, but "why a separate
  skill is justified" (rule 4) cannot be demonstrated without an evidenced
  gap, and creating it on app-usage alone would be speculative (rule 9).
  **Deferred** with the evidence above recorded, so a future stage can create
  it on a demonstrated gap (e.g. a Stage 8 finding that playback work lacks
  guidance) rather than on usage alone. Not rejected — the playback need is
  real; only the *skill-creation* justification is not yet demonstrated.

### 2.4 `media3-workmanager-offline-ops` — rejected

- **Evidence:** no offline media-download flow exists in the app.
  `grep -rn -i "downloadmanager|DownloadService|offline.*media|media.*offline"
  app/src/main` returns no Media3 download usage (the only WorkManager hits
  are the unrelated `ToolJobWorker`/`JobManager`/`UploadQueue` job machinery).
  No live skill cites the candidate (`grep` across `.agents/skills/` returns
  zero hits).
- **Rules check:** fails rules 1–4 outright — no use case, no trigger, no
  audience, no justification. **Rejected.** Re-open only if an offline
  media-download flow (Media3 `DownloadManager`/`DownloadService` + WorkManager)
  lands in the app.

### 2.5 `streaming-media-architecture` — rejected

- **Evidence:** no live skill cites it as a prerequisite any more. The one
  remaining mention is the disclaimer added in an earlier batch to
  `media3-inspector-metadata-thumbnails` SKILL.md:28: "There is no
  `streaming-media-architecture` skill in this repo — do not start from it.
  This skill stands alone; ownership, preload, and telemetry guidance must
  come from the task at hand and the in-repo code, not from a prerequisite
  skill." That is the plan's "drop as prerequisite" disposition, already
  applied.
- **Rules check:** fails rule 1 (the "guidance" is architecture judgement that
  belongs to the task and the in-repo code, not a standalone skill with a
  trigger) and rule 9 (no concrete workflow to teach). **Rejected.**

### 2.6 `security-auditor`-style triage — rejected (already decided in Stage 5)

- **Evidence:** the audit's disposition was to remove the routing and point at
  the real audit skills (finding D-17, High). Stage 5 carried it out: the
  `security-auditor` routing was removed from `mobile-security-coder`
  (05 report §1, "Use vs Security Audit"), and the skill now states at
  SKILL.md:44: "There is no `security-auditor` skill in this repo — do not
  route work to it", with `android-intent-security` and
  `android-permissions-security` named as the audit owners.
  `grep -rn "security-auditor" .agents/skills/` returns only that one
  "does not exist" note.
- **Rules check:** the triage use case is already handled by the real audit
  skills; a separate triage skill would duplicate them (rule 1) with no
  distinct trigger (rule 2). **Rejected — do not create**, per the plan §5.2
  and the Stage 5 decision. No action needed in this stage.

## 3. Adoption-conditional items — verification outcomes

Each item was re-checked against the repo in this stage (build files and app
code). **None of the adoptions has happened; every item stays deferred.**
No speculative work was implemented for any of them.

| Item (source skill) | Verified 2026-11-30 | Outcome |
|---|---|---|
| Durable Objects adoption (`durable-objects`) | `backend/ai-gateway/wrangler.toml` declares **no** `durable_objects` bindings; `grep -r DurableObject backend/ai-gateway/src/` returns nothing | **Deferred — not adopted** |
| Google Mobile Ads SDK introduction (`google-mobile-ads-validate`) | No `ads` / `admob` / `play-services-ads` in `gradle/libs.versions.toml` or `app/build.gradle.kts` | **Deferred — not adopted** |
| kotlinx.collections.immutable 0.5.x adoption (`kotlin-tooling-immutable-collections-0-5-x-migration`) | No `kotlinx-collections-immutable` in the version catalog or `app/build.gradle.kts`; the only `Immutable` hits are `androidx.compose.runtime.Immutable` annotations in `core/design/Tokens.kt` (unrelated) | **Deferred — not adopted** |
| JPA / Spring backend work (`kotlin-backend-jpa-entity-mapping`) | `backend/` contains only `ai-gateway` (Cloudflare Worker, TypeScript); no Spring/JPA/Hibernate anywhere in `backend/` | **Deferred — not adopted** |
| LiteRT adoption (`litert-runtime`) | No `litert` / `tflite` / `tensorflow` in `gradle/libs.versions.toml` or `app/build.gradle.kts` | **Deferred — not adopted** |
| Maestro adoption if D-MAESTRO decided against it (`android-e2e-verification`) | D-MAESTRO was decided in Stage 5 as **re-scope to existing E2E tooling, Maestro kept as a labelled proposal** (05 report §1.2.2, decision table). Verified still true: no `.maestro/` directory, no Maestro in build files, CI runs `connectedDebugAndroidTest` | **Deferred — still a proposal, not adopted** |
| Benchmark module / Baseline Profile setup (`android-performance-observability` APO-1, `android-benchmark-comparison`) | No `benchmark*` module, no `baseline-profile` / `benchmark` in `app/build.gradle.kts`, `gradle/libs.versions.toml`, or `settings.gradle.kts` | **Deferred — not set up** |

## 4. Optional enhancements (plan §5.2) — status

- **Cloudflare reference-dump index:** already completed in Stage 6 —
  `.agents/skills/cloudflare-deploy/references/INDEX.md` (307/307 links
  verified). Nothing to do in Stage 7.
- **`antislop-copywriting` finding 2** (scope decision, audit timing "not at
  all"): already done in Stage 6 — one-line scope note added (rules apply to
  the prose this repo ships: Indonesian in-app strings, Play Store listing
  copy). Nothing to do in Stage 7.
- **`cloudflare-deploy` finding 5** (overlap with the `cloudflare` stub
  library, Informational): Stage 6 recorded "no change" — a Stage 3 flag, not
  a Stage 6 edit — and carried it as an open item for Stage 8 / taxonomy
  revision (06 report §7). It is not a P3 implementation item, so no change
  was made here; it stays open for Stage 8.

## 5. Taxonomy CAT-12 alignment item (Stage 6 flag)

- **What Stage 6 flagged:** "Taxonomy CAT-12 folds Durable Objects into the
  `cloudflare-worker-dev` row and never names `durable-objects` as its own
  row; the router added it" (06 report §7).
- **What verification in this stage found:** the flag is accurate about the
  taxonomy's **selection-rule prose** but not about the CAT-12 **table**. The
  table (`02_SKILL_TAXONOMY_AND_RELATIONSHIPS.md:368`) already lists
  `` `durable-objects` `` as its own row among the 12. The gap is only in the
  selection rule (CAT-12 section): "write Workers/KV/Durable Objects code →
  `cloudflare-worker-dev`" routes Durable Objects work to
  `cloudflare-worker-dev` and never names `durable-objects`, while the live
  `cloudflare` router (added Stage 6) has an explicit "Stateful per-entity
  coordination (chat rooms, games, per-user state) → `durable-objects`" row.
- **Action taken — trivial one-line correction, justified and documented:**
  the selection rule now reads "write Workers/KV code →
  `cloudflare-worker-dev`; stateful per-entity coordination →
  `durable-objects`". Justification: (a) it aligns the rule with the
  taxonomy's own table, which already treats `durable-objects` as a separate
  skill; (b) it aligns the rule with the live router, which already routes
  that work to `durable-objects`; (c) it touches one [PROPOSAL] line and no
  category, count, or skill placement. This is the one-line correction the
  Stage 7 task permits; it is not a silent rewrite — it is recorded here and
  in the changelog. No other taxonomy change was made.

## 6. New skills created — none

**No new skill was created in Stage 7.** Consequently, per the task
instructions, **nothing was updated except this report, the changelog, and the
two edited files** (`wrangler` SKILL.md, taxonomy selection rule — §5):

- Inventory (`00_REPOSITORY_SKILL_INVENTORY.md`): **not updated** — still 84 skills.
- Taxonomy category table / counts: **not updated** — CAT-12 still 12 skills;
  only the selection-rule line was aligned (§5).
- Roadmap (`03_ALL_SKILLS_REMEDIATION_PLAN.md`, `03_IMPLEMENTATION_ORDER.md`):
  **not updated** — no new skill status to record.
- Changelog (`Docs/AgentSkills/CHANGELOG.md`): Stage 7 entry appended.

## 7. Validation

- **Diff reviewed in full:** `git diff --stat` shows exactly 3 files changed
  (`.agents/skills/wrangler/SKILL.md`, `Docs/AgentSkills/STANDARDS/02_SKILL_TAXONOMY_AND_RELATIONSHIPS.md`,
  `Docs/AgentSkills/CHANGELOG.md`) plus this new report file. No `app/src/**`,
  build config, DB, or UI file appears in the diff. The `wrangler` diff is
  2 lines; the taxonomy diff is 1 line (plus reflow of the same sentence).
- **Local links / referenced files in edited content:** the D-93 edit keeps
  the existing Cloudflare docs link and adds no new link; the D-94 edit cites
  `backend/ai-gateway/package.json` (exists, `:18`) and
  `backend/ai-gateway/package-lock.json` (exists, wrangler 4.168.0) — both
  verified by reading them. The taxonomy edit adds no link. `wrangler`
  SKILL.md frontmatter unchanged (`name: wrangler`, `description` present,
  `name` == directory).
- **Re-verification greps (run after the edits):**
  `grep -rn "compose-focus-navigation" .agents/skills/` → 0 hits;
  `grep -rn "security-auditor" .agents/skills/` → only the "does not exist"
  note in `mobile-security-coder`;
  `grep -rn "media3-video-playback|media3-workmanager-offline-ops|streaming-media-architecture" .agents/skills/`
  → only the `streaming-media-architecture` disclaimer in
  `media3-inspector-metadata-thumbnails` (intended);
  `grep -rn "cf-cli" .agents/skills/wrangler/` → 1 hit, which is the new
  "no `cf-cli` skill in this repo" note itself (not a routing).
- **Checks not run, and why:** no repo skill checks exist — Stages 4–6
  likewise found none, and none was found in this stage (no lint/validation
  script for skills in the repo). External-link verification (Cloudflare docs
  URLs in the edited lines) is Stage 8 work; the links were not re-fetched
  here — the D-93 link is unchanged from before, and the D-94 edit adds no
  external link.

## 8. Scope confirmation and open items for Stage 8/9

- **Scope kept:** only the P3 skill `wrangler` (D-93/D-94) and the §5.2
  candidate/adoption evaluation were touched. No P0/P1/P2 work, no speculative
  skills, no app code, no commit/push/merge/branch change.
- **Open items carried forward:**
  - `media3-video-playback` — deferred candidate (§2.3); create only on a
    demonstrated playback-guidance gap.
  - `cf-cli` — deferred candidate (§2.2); create only if a `cf` project appears.
  - `media3-workmanager-offline-ops`, `streaming-media-architecture`,
    `security-auditor` — rejected (§2.4–2.6); do not re-open without new
    in-repo evidence.
  - All seven adoption-conditional items (§3) — deferred; re-check adoption
    before any implementation.
  - `wrangler` D-96 (`metadata.last_reviewed`) — for Stage 9 maintenance
    policy (§1).
  - `cloudflare-deploy` finding 5 (stub-library overlap) — for Stage 8 /
    taxonomy revision (§4).
  - The `skills-lock.json` drift note from Stage 5 (lock must be refreshed
    after the skill edits are committed) still applies to the Stage 4–7 edits
    as a whole.
