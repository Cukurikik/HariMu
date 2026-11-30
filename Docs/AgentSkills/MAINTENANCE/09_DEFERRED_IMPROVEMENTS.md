# 09 — Deferred Improvements

**Stage:** 9 — Documentation, Index & Maintenance System.
**Date:** 2026-11-30 (WIB). **Repository:** `Cukurikik/HariMu`, branch `main`.
**Sources:** `../AUDIT/08_CROSS_SKILL_REGRESSION_AUDIT.md` §5 (the 38 open
rows — the authoritative list), `../AUDIT/08_CONFLICTS_DUPLICATION_AND_LINK_CHECK.md`
§5 (open decisions), `../AUDIT/07_P3_AND_FUTURE_REPORT.md` §2–§3 (future
candidates, adoption-conditional items), `../CHANGELOG.md` (Stage 5 deferred
decisions).

This file is the single list of everything the Stages 0–9 program
deliberately did **not** finish. Nothing here is decided by Stage 9.
Each item names its status, who must decide it (owner / coordinator /
owning group), and what would unblock it. Items are closed only by the
evidence their "unblocks" column names — not by rewording this file.

## 1. Open Stage 8 rows — all 38, reconciled by ID

Source: Stage 8 report §5. Count check: 10 Medium + 13 Low +
15 Informational = 38 rows, of which **L-4 is not a defect at all**
(fragment error — the skill's citations are correct; do not re-flag).
Genuinely open: **37**.

### 1.1 Medium (10)

| ID | Skill(s) | Defect (one line) | Owner / decision needed | What unblocks it |
|---|---|---|---|---|
| M-1 | `cloudflare-workers-ai` | `references/best-practices.md` still teaches Hono (`app.use`/`app.post`/…; `app` undefined, no import) while the rest of the skill is plain-Worker. Stage 6 wrongly claimed removal complete. | Coordinator — file rewrite, beyond one-liners | Approval to rewrite the file's examples to plain-Worker style |
| M-2 | `cloudflare-worker-dev` | Frontmatter `metadata.pairs-with` still names 4 nonexistent skills (`devops-automator`, `caching-strategies`, `modern-auth-2026`, `api-architect`). Assigned to P2, never executed. | Coordinator — explicitly deferred twice | Approval to remove the 4 dead entries (or replace with installed equivalents) |
| M-3 | `cloudflare-worker-dev` | CORS template defaults to `'Access-Control-Allow-Origin': '*'` with no gateway-context note. Gateway itself defaults `ALLOWED_ORIGIN` to `*` but is safe only because Bearer-only/no-cookies. | Coordinator / owner — decision against real gateway behaviour | Decision: add the gateway-context justification, or default the template to a specific origin |
| M-4 | `api-endpoint-creator` | Frontmatter description + "When to Use" present the quarantined skill as active; the trigger text a loader reads first has no quarantine signal. | Owner — touches quarantined skill's metadata (see D-API, §2) | D-API decision, or approval to prefix the description with QUARANTINED / do-not-use |
| M-5 | `android-testing` | Focus row routes to `jetpack-compose-performance` "for focus/keyboard guidance", but that skill contains no focus-navigation content. | Coordinator — judgement call | Decision: inline the guidance (as `compose-state-and-effects` did) or drop the pointer |
| C8-02 | `media3-inspector-metadata-thumbnails`, `media3-test-utils-robolectric` | Both still rules-only with no workflow and (test-utils) no example test. | Owner / media3 group — Media3 spine decision (§2) | Spine decision (a) keep checklists separate, (b) add a shared workflow/verification spine, or (c) record why not; then add the per-skill minimal workflow |
| C8-03 | `impeccable` | D-IMPEC undecided: first-run download-and-execute of the engine binary (0.1.31, SHA-256-verified) vs vendor/pin offline. Step 1 gated; `scripts/bin/` does not exist. | Owner — D-IMPEC (§2) | Owner answers the D-IMPEC question; then ungate or vendor accordingly |
| D8-01 | `media3-transformer-editing` | No workflow (D-04): 58-line rules checklist; no ordered steps, no trim-vs-transcode decision rule, no export verification. | Owner / media3 group — same spine decision as C8-02 | Spine decision, then add the minimal ordered workflow from the D-04 recommendation |
| D8-02 | `media3-video-effects-lottie-muxer` | No workflow (D-10): no effect-selection decision rule, no pipeline build/validate steps, no preview-vs-export validation. | Owner / media3 group — same spine decision as C8-02 | Spine decision, then add the workflow |
| D8-08 | `mobile-security-coder` | Boundary one-sided (D-20): this skill states the split (implementation vs audit), but no reciprocal line exists in the four audit skills. | Owner — D-20 (§2) | Boundary or merge decision; then write the reciprocal line (or merge) |

### 1.2 Low (13)

| ID | Skill(s) | Defect (one line) | Owner / decision needed | What unblocks it |
|---|---|---|---|---|
| A-10 | `android-security-best-practices` | No boundary line vs `android-permissions-security` / `android-intent-security` in either direction. | Owner — security-cluster consolidation (§2) | Owner decision on the boundary wording; do not invent it unilaterally |
| A-11 | `android-kotlin-coroutines` | No validation/stop section (pattern-catalogue shape); consistent with its reference shape, not flagged in Stage 1. | — (accepted shape) | None — recorded only; no repair proposed |
| A-12 | `android-profiler` | Entry description is a paragraph-long "Use when:" list (the metadata guide §3.2 anti-pattern). | Coordinator — trigger-text rewrite | Approval to shorten to 1–3 trigger-first sentences |
| L-3 | `compose-state-and-effects` | Step 7 routes `@ReadOnlyComposable` contract questions to `jetpack-compose-performance`, which contains none (grep: 0 hits); contradicts `compose-component-design`'s `references/modifier-layout.md`. | Coordinator — judgement call | Decision: inline the contract guidance or retarget to the Compose API itself |
| L-4 | `compose-state-and-effects` | **INVALID — not a defect.** The fragment claimed Step 4 cites `app/build.gradle.kts:146`/`:150` while the lines are `:160`/`:164`. Re-verified: the skill's citations are correct (`:146`/`:150`); `:160–164` are Media3 lines. | — | None. Do not re-flag. Do not apply the fragment's "fix" — it would introduce an error |
| L-10 | `cloudflare` | Product-table rows still name not-installed skills inline without a qualifier (`cf-cli`, `cloudflare-app-bootstrap`, `frameworks-on-cloudflare`, `agents-sdk`, `sandbox-*`, `artifacts`, `basin`, `k2`, `flagship`, `turnstile-spin`, `cloudflare-email-service`, `web-perf`), relying on the annotation block ~60 lines above. | Coordinator — multi-row table edit | Approval for the multi-row edit: add "(not installed)" qualifiers inline, or move the annotation to the table header |
| L-12 | `cloudflare-deploy` | 3 broken cross-links inside the vendored `references/` dumps (`durable-objects/README.md` → `../websockets/README.md`; `tunnel/README.md` → `../access/`, `../warp/`). Pre-existing vendored-doc rot. | Owner / coordinator — dump-edit policy (§2) | Decision: are the upstream dumps edited at all? Then fix the targets or drop the links |
| L-17 | `cloudflare` | The 129-file `references/` dump has no `INDEX.md` (unlike `cloudflare-deploy`'s 307-file dump). Navigation gap, not a broken link. | Coordinator | Generate an `INDEX.md` mirroring `cloudflare-deploy`'s |
| C8-04 | `design-system` | All 11 scripts non-executable; pytest suite unrunnable (`ModuleNotFoundError` in this environment). P1 explicitly did not do it. | Coordinator — touches script modes + test setup | Approval to set executable bits (or record `node`/`python` invocation as the convention) and to record/vendor the pytest dependency or a runner |
| C8-05 | `durable-objects` | `references/skill-feedback.md` duplicated with `gateway-workers/references/skill-feedback.md` (same flow, only the skill name differs). | Coordinator | Decision on one shared location for the feedback template; both skills link it |
| C8-07 | `kotlin-android-ci` | §4 signing example uses `KEYSTORE_FILE`/`KEYSTORE_PASSWORD`/`KEY_ALIAS` and `register("release")`, while the repo uses `HARIMU_KEYSTORE_*` and `releaseConfig`. Mitigated by the note below, but copy-pasteable-wrong. | Coordinator — multi-line example rewrite | Approval to rewrite the §4 example to the repo's names |
| C8-12 | `design-system` | Untracked build artifact inside the skill directory: `scripts/__pycache__/` (working tree, not in git). | Coordinator — deletes untracked files | Approval to remove the directory and/or add `__pycache__/` to the repo ignore rules |
| D8-23 | `wrangler-coder` | Space-separated `allowed-tools` (D-90) — the third distinct spelling in the repo; which spelling a loader honours is unverified repo-wide. | Coordinator — repo-wide convention (D-90, §2) | Settle the spelling once, repo-wide; do not normalise this skill alone |

### 1.3 Informational (15)

| ID | Skill(s) | Item (one line) | Owner / decision needed | What unblocks it |
|---|---|---|---|---|
| I-1 | `anr-audit-and-fix` | Sync Barrier Leak mechanism stated as fact with no AOSP verification. | Coordinator — research | Verify against AOSP source, or reword as an unproven candidate |
| I-2 | `cloudflare-deploy` + `cloudflare` | Stub-library overlap (finding 5 in both skills) still open; deferred to Stage 8/taxonomy, no decision recorded. | Coordinator — taxonomy decision (§2) | Decision: merge, split, or keep as-is |
| I-3 | `api-security-hardening` + `cloudflare-security-hardening` | Near-identical Worker-native section in both files (deliberate per Order §4 item 3) — two copies to maintain if gateway facts change. | Coordinator (§2) | Decide a canonical home and cross-link the other |
| I-4 | `api-endpoint-creator` | Frontmatter uses `allowed_tools:` (underscore) vs `allowed-tools:` elsewhere; loader behaviour unverified repo-wide. | Coordinator — D-90 (§2) | Verify loader behaviour; normalise the spelling |
| C8-15 | `durable-objects` | Only the docs-index URL in the retrieval table was fetched live; the other four table URLs and the `references/rules.md` URLs were not individually fetched. | — (verification-only) | Fetch each retrieval URL once in a follow-up pass (or accept canonical `developers.cloudflare.com` paths as stable). No skill edit unless a URL fails |
| C8-16 | `design-system` | "Primary Agents: ui-ux-designer, frontend-developer" names agent roles that do not exist as skills or agents in this repo. | Coordinator | Clarify as role labels, not routable agents, or drop the line |
| C8-17 | `ffmpeg` | Platform-limits table values (Twitter/X 140s, Instagram Reels 90s) are stale against current platform limits; mitigated by the "verify before publishing (last reviewed 2026-11-30)" note. | — (verification-only) | Re-verify the table against current platform limits at the next review date; no edit needed now |
| C8-18 | `google-mobile-ads-validate` | The `GOOGLE_SKADNETWORK_IDS` set was not re-fetched against Google's current list; dated "Last reviewed: 2026-11-30" note + re-check step mitigate it. | — (verification-only) | Re-fetch Google's current SKAdNetwork list and refresh the set before relying on a pass |
| C8-20 | `kotlin-android-ci` | No failure-recovery/troubleshooting section (cache poisoning, cancelled runs, emulator boot failure). P0 explicitly deferred it as new content. | Coordinator — new content | Approval/scheduling to add a short troubleshooting table |
| D8-24 | `observability-and-instrumentation` | Adoption undecided (D-24): Crashlytics + Timber + Macrobenchmark labelled "not configured / adoption required"; Steps 1/3/4 un-runnable until decided. | Owner — D-24 (§2) | Adopt the tooling (dependencies + plugin + CI wiring) or retarget the skill at existing tooling |
| D8-25 | `observability-and-instrumentation` | `docs/runbooks/` still does not exist (D-26): the skill honestly says the step cannot be completed until the directory is created. | Owner — D-26 (§2) | Create `docs/runbooks/` (with index/README) or retarget runbooks to an existing docs location |
| D8-26 | `release-pipeline` | Kill-switch host undecided (D-46): §6 is a design, not a procedure; host choice (Worker + KV `config:android` vs static JSON on CDN/R2) and app wiring open. | Owner — D-46 (§2) | Pick a host and wire the app to read it |
| D8-27 | `wrangler-coder` / `wrangler` | Merge decision open (D-92): boundary lines agree (retrieval-first vs worked-example library); whether to merge is undecided. | Coordinator — D-92 (§2) | Decision: keep both with the agreed boundary, or merge. Do not merge on name similarity alone |
| D8-30 | `media3-transformer-editing` / `media3-video-effects-lottie-muxer` | Media3 spine decision open (Stage 6 §4.3): (a) keep the four checklists separate, (b) add a shared spine, (c) record why not. Blocks D8-01/D8-02/C8-02. | Owner / media3 group — spine decision (§2) | The decision itself |
| D8-31 | `workers-best-practices` / `workers-development` / `workers-profiling` / `wrangler` / `wrangler-coder` | Two wordings for the same Cloudflare selection pointer (plain line vs blockquote); both point at the same router section; both true. | — (optional cosmetic) | Harmonise into one wording if desired (trivial follow-up, churns 5 files) |

**Reconciliation check (Stage 9):** the 38 IDs above were counted
against Stage 8 §5 — 10 Medium + 13 Low + 15 Informational = 38.
Every ID in Stage 8 §5 appears here exactly once; no ID is added,
dropped, or renamed. (L-4 is included because it is an open row in
Stage 8 §5 — as a *not-a-defect* record, so the next audit does not
re-flag it.)

## 2. Deferred owner / coordinator decisions

Grouped by who must decide. Defect IDs refer to §1 unless noted.
Nothing here is decided by Stage 9.

### 2.1 Owner decisions

| ID | Decision | Skills / evidence | Blocks |
|---|---|---|---|
| D-API | `api-endpoint-creator`: quarantine vs retire vs full rewrite to the real `backend/ai-gateway` Worker backend | Stage 1 Critical finding 1, mitigated by quarantine; M-4, I-4 | Retire would also remove the `skills-lock.json` entry and the catalogue row. Until decided, the skill stays quarantined and the index keeps its QUARANTINED flag |
| D-MAESTRO | `android-e2e-verification`: adopt Maestro (install step + `.maestro/` flows + CI job) or re-scope to existing E2E tooling (instrumented tests + `android screen`/`layout`) | Status banner in-skill (2026-11-30): Maestro NOT adopted; CI's emulator job runs `gradle connectedDebugAndroidTest`. Stage 5 decided the *labelling* (re-scope, Maestro kept as a labelled proposal); the adoption itself is still open | Adding a CI job / `.maestro/` directory is an app-repo change outside skill docs and needs explicit owner approval |
| D-TEST | `android-testing`: add Compose UI-test dependencies / bump BOM, or scope the skill as aspirational generic guidance | `android-testing` (v2 guidance correctly stays conditional; D-TEST still undecided) | `compose-ui-testing-patterns` and `android-e2e-verification` cite the same test stack — keep wording consistent with the decision |
| D-IMPEC | `impeccable`: approve SHA-256-verified first-run download-and-execute of the engine binary (0.1.31), or vendor/pin the engine offline | C8-03; launcher verification confirmed (`scripts/engine-checksums.txt`); `scripts/bin/` does not exist; Step 1 gated | Skill not fully usable until decided |
| D-BENCH | `android-benchmark-comparison`: survive as a standalone method note vs fold into `android-profiler` | End note in-skill, evidence both ways, no merge made | Boundary lines in all three skills (`android-profiler`, `android-performance-observability`, this skill) are written together once decided |
| D-APS | `android-permissions-security` vs `android-intent-security`: who owns the `SecureBoundService`/Binder material | D-APS notes in both skills (mirrored) | One skill owns it, the other links — no merge proposed |
| D-24 | Observability tooling adoption: Crashlytics + Timber + Macrobenchmark (new dependencies + plugin + CI wiring) or retarget the skill at existing tooling | D8-24; Steps 1/3/4 labelled "adoption required" | App/build change — out of scope for skills-only work |
| D-26 | Create `docs/runbooks/` (with index/README) or retarget runbooks to an existing docs location | D8-25; directory verified still absent | Creates a repo directory outside skill docs |
| D-46 | Kill-switch host: Worker + KV `config:android` vs static JSON on CDN/R2 (and the app wiring) | D8-26; §6 correctly scoped as a design, not a procedure | Backend + app change |
| D-20 | `mobile-security-coder` boundary vs the android-security family — or merge | D8-08; no reciprocal line in any of the four audit skills | Boundary or merge decision (Stage 3 decision, deferred through Stages 5–6) |
| A-10 | Security-cluster consolidation: boundary wording for `android-security-best-practices` vs `android-permissions-security` / `android-intent-security` | A-10; P2 §7: "Not written — no plan-assigned pair" | Do not invent the wording unilaterally |

### 2.2 Coordinator / owning-group decisions

| ID | Decision | Skills / evidence | Blocks |
|---|---|---|---|
| Media3 spine | Shared workflow/verification spine for the four media3 skills: (a) keep the checklists separate, (b) add a shared spine, or (c) record why not | C8-02, D8-01, D8-02, D8-30; Stage 6 §4.3 left it open for Stage 8; no outcome exists in any stage | All four skills remain rules-only checklists until decided |
| D-92 | `wrangler` vs `wrangler-coder`: keep both with the agreed boundary, or merge | D8-27; boundaries agree and both link the router | Do not merge on name similarity alone |
| I-2 | Stub-library overlap: `cloudflare` vs `cloudflare-deploy` (finding 5 in both skills) — merge, split, or keep as-is | I-2; deferred to Stage 8/taxonomy, no taxonomy decision recorded | Taxonomy decision |
| I-3 | Worker-native section canonical home: `api-security-hardening` vs `cloudflare-security-hardening` — one canonical copy, the other cross-links | I-3 (deliberate per Order §4 item 3) | Two copies to maintain until decided |
| C8-05 | One shared location for the `skill-feedback.md` template (`durable-objects` vs `gateway-workers`) | C8-05 | Both link the shared location once decided |
| D-90 | `allowed-tools` vs `allowed_tools` vs space-separated spelling, repo-wide | D8-23, I-4, `android-kotlin-coroutines` (deliberate `allowed-tools`, AKC-6) | Which spelling the loader honours is unverified repo-wide; settle once, not per skill |
| D-96 / metadata policy | `metadata.version` / `last-reviewed` policy for untouched skills | D8-28 (repaired as a metadata touch on `wrangler`), D8-20 (repaired on `workers-best-practices`); Stage 9 owns the policy | The fields themselves are trivial; the policy is stated in the maintenance policy §4.2/§7 check 18 (set on next touch, bump version on behaviour-changing edits) — the *decision* recorded here is whether that proposal is accepted repo-wide. Until accepted, it stays a proposal |
| M-2 | `cloudflare-worker-dev` `metadata.pairs-with`: remove the 4 dead entries or replace with installed equivalents | M-2; explicitly deferred twice (Stage 4 → P2, P2 never executed) | Needs approval — explicitly deferred twice |
| M-3 | `cloudflare-worker-dev` CORS template: add the gateway-context justification or default to a specific origin | M-3; gateway defaults `ALLOWED_ORIGIN` to `*` but is safe only because Bearer-only/no-cookies | Decision against real gateway behaviour |
| M-4 | `api-endpoint-creator` frontmatter: prefix the description with QUARANTINED / do-not-use | M-4; frontmatter + "When to Use" vs quarantine banner | Touches quarantined skill's metadata; folded into D-API — if D-API retires the skill, M-4 is moot |
| M-1 | `cloudflare-workers-ai` Hono removal completion: rewrite `references/best-practices.md` to plain-Worker style | M-1; Stage 6 wrongly claimed removal complete | File rewrite, beyond one-liners. **Note:** the open item is completing the Hono *removal*; no Hono *adoption* is proposed anywhere. Hono adoption for `backend/ai-gateway` itself is a separate deferred item — see §4 |
| I-1 | Sync Barrier Leak mechanism: verify against AOSP source or reword as an unproven candidate | I-1; carried from Stage 6 §7 | Research |
| L-12 | Vendored-dump edit policy: are the `cloudflare-deploy/references/` dumps edited at all (3 broken links inside them)? | L-12; dumps are upstream docs, not HariMu-authored | Fix targets or drop links, after the policy decision |
| A-12 | `android-profiler` entry description rewrite (trigger-text rewrite, 1–3 sentences) | A-12; metadata guide §3.2 anti-pattern | Rewrites trigger/discovery text |

### 2.3 Decisions already applied (recorded so they are not re-opened)

| ID | Decision | Outcome (verified in Stage 8) |
|---|---|---|
| D-PLANS | Plans save path: existing location vs create `docs/superpowers/plans/` | **Applied.** `.kilo/plans/YYYY-MM-DD-<feature-name>.md` in both `writing-plans` and `requesting-code-review`, identically worded. Verified: `.kilo/plans/` exists and holds a committed plan; `docs/superpowers/` does not exist |
| D-HONO (partial) | Hono removal from `cloudflare-workers-ai` | **Applied everywhere except `references/best-practices.md`** (M-1, open). SKILL.md, all 5 templates, README.md verified clean |
| D-AUTO / D-KMP / D-LAYOUT | P1 gates named in the remediation plan §9 | Applied in Stage 5 (non-interactive default, KMP-only/future-use scope label, web-only scope label). No slice fragment records them as still open in Stage 8 |
| D-LOCK-HASH | Hash algorithm behind `skills-lock.json` `computedHash` | **Resolved Stage 5; re-verified Stage 9** — vercel-labs/skills folder hash reproduces 84/84 stored hashes from HEAD `2c45e90`. The remaining work is the refresh after commit (maintenance policy §5), not the algorithm |

## 3. Deferred future-skill candidates

Evaluated in Stage 7 against the new-skill rules; **no new skill was
created**. A deferred candidate stays on this list until its trigger
fires; a rejected candidate stays rejected until new in-repo evidence
appears.

| Candidate | Verdict | Trigger / what would unblock it |
|---|---|---|
| `cf-cli` | **Deferred** | A `cf` project appears in the repo. Today there is none: the only Cloudflare project is `backend/ai-gateway` (Wrangler). The `cloudflare` router already routes non-Wrangler projects to the `cf` docs with an explicit "not installed" note. Do not create speculatively |
| `media3-video-playback` | **Deferred** | A demonstrated playback-guidance gap: a live skill cites it as a prerequisite, or an evidenced agent failure shows playback work lacks guidance. Real playback surfaces exist in the app (ExoPlayer wired in `app/build.gradle.kts:176–177`), but that alone is usage, not a gap |
| `compose-focus-navigation` | **Merged into an existing skill** (Stage 5; verified Stage 7) | Closed. Focus guidance was inlined into `compose-state-and-effects`; zero live references to the missing skill remain. Do not create |
| `media3-workmanager-offline-ops` | **Rejected** | Re-open only if an offline media-download flow (Media3 `DownloadManager`/`DownloadService` + WorkManager) lands in the app. No such flow exists; no live skill cites it |
| `streaming-media-architecture` | **Rejected** | Re-open only with new evidence that architecture guidance needs a standalone skill with a trigger. Today it is a disclaimer in `media3-inspector-metadata-thumbnails` ("no such skill — do not start from it") and task-level judgement |
| `security-auditor`-style triage | **Rejected — do not create** | Decided in Stage 5 (finding D-17): the routing was removed from `mobile-security-coder` and the real audit skills (`android-intent-security`, `android-permissions-security`) are named instead. A triage skill would duplicate them |

## 4. Adoption-conditional items

Re-verified against the repo in Stage 7 (build files and app code).
**None has been adopted; every item stays deferred.** No speculative
work was implemented for any of them. An item leaves this list only
when the adoption itself happens (a dependency, a binding, a module,
or a CI job lands) — not when a skill mentions it.

| Item (source skill) | Verified 2026-11-30 | Unblocks |
|---|---|---|
| Durable Objects adoption (`durable-objects`) | `backend/ai-gateway/wrangler.toml` declares no `durable_objects` bindings; no `DurableObject` code in `backend/ai-gateway/src/` | A Durable Object binding + code lands in the gateway |
| Google Mobile Ads SDK introduction (`google-mobile-ads-validate`) | No `ads` / `admob` / `play-services-ads` in the version catalog or `app/build.gradle.kts` | The SDK is added to the app |
| kotlinx.collections.immutable 0.5.x adoption (`kotlin-tooling-immutable-collections-0-5-x-migration`) | No `kotlinx-collections-immutable` in the catalog or `app/build.gradle.kts` | The library is added |
| JPA / Spring backend work (`kotlin-backend-jpa-entity-mapping`) | `backend/` contains only `ai-gateway` (TypeScript Worker); no Spring/JPA/Hibernate anywhere in `backend/` | A Spring/JPA backend lands (none is planned) |
| LiteRT adoption (`litert-runtime`) | No `litert` / `tflite` / `tensorflow` in the catalog or `app/build.gradle.kts` | LiteRT/TFLite is added to the app |
| Maestro adoption (D-MAESTRO, `android-e2e-verification`) | No `.maestro/` directory, no Maestro in build files; CI runs `connectedDebugAndroidTest`. Stage 5 kept Maestro as a labelled proposal | Owner decision D-MAESTRO (§2.1) + install step + flows + CI job |
| Benchmark module / Baseline Profile setup (`android-performance-observability`, `android-benchmark-comparison`) | No `benchmark*` module; no `baseline-profile` / `benchmark` in `app/build.gradle.kts`, the catalog, or `settings.gradle.kts` | A benchmark module / Baseline Profile is set up |
| Hono adoption for `backend/ai-gateway` | The gateway uses no Hono; both security skills were rewritten Worker-native against the real gateway code (D-HONO, Stage 5). Distinct from M-1, which is completing Hono *removal* from one skill file | An owner decision to adopt Hono in the gateway (none is recorded; the Worker-native direction is the decided one) |
| Observability tooling adoption (D-24) | See D8-24 in §1.3 | Owner decision D-24 |
| `docs/runbooks/` creation (D-26) | See D8-25 in §1.3 | Owner decision D-26 |
| Kill-switch host + app wiring (D-46) | See D8-26 in §1.3 | Owner decision D-46 |
| Debug-keystore / CI follow-ups (D-45 follow-up, D-25) | Stage 5 deferred list: publishing the native CI template as a real workflow / Play Publisher / App Distribution (D-45 follow-up); adding `-assumenosideeffects` to `app/proguard-rules.pro` (D-25). Neither is a skill edit | Owner decisions; the CI-template publication is also blocked by the GitHub App's lack of Workflows permission (403 on `.github/workflows/`, see iter-18 record) |

## 5. Smaller open items (no decision needed, but not one-line repairs)

Grouped for the next batch. Most are already rows in §1; this section
exists so they are not lost between the row table and the batch plan.

| IDs | Item |
|---|---|
| M-5, L-3 | Dead-end handoffs needing an inline-vs-drop/retarget call: `android-testing` focus routing (M-5); `compose-state-and-effects` `@ReadOnlyComposable` routing (L-3) |
| L-10, L-17 | `cloudflare` router follow-ups: inline "(not installed)" qualifiers in the product table (L-10, multi-row); generate `references/INDEX.md` (L-17) |
| C8-04, C8-12 | `design-system` housekeeping: script executable bits + pytest runner (C8-04); remove `scripts/__pycache__/` / ignore rule (C8-12) |
| C8-07, C8-20 | `kotlin-android-ci` follow-ups: rewrite the §4 signing example to `HARIMU_KEYSTORE_*` / `releaseConfig` (C8-07, multi-line); add a failure-recovery/troubleshooting section (C8-20, new content) |
| C8-15, C8-17, C8-18 | Re-verification items: `durable-objects` retrieval URLs (C8-15); `ffmpeg` platform-limits table (C8-17); `google-mobile-ads-validate` SKAdNetwork ID set (C8-18) |
| C8-16 | `design-system` "Primary Agents" role labels — clarify or drop (C8-16) |
| A-11 | `android-kotlin-coroutines` has no validation/stop section — accepted shape, recorded only (no repair proposed) |
| D8-31 | Harmonise the two Cloudflare pointer wordings (optional cosmetic, 5 files) |
| N-1 | `litert-runtime` references `./gradlew` occurrences (5 in `references/migration.md`, 1 in `references/play-services.md`) — new item from Stage 8 §8: extend the C8-08 fix or record the references as upstream text. The repo has no `gradlew` wrapper; CI uses bare `gradle` |

## 6. Newly noticed in Stage 9 (not in any earlier stage's open list)

| ID | Item | Evidence | Next step |
|---|---|---|---|
| N-2 | Root skill frontmatter description still says "±160 tool" while the catalogue counts 182 entries / 7 groups | `SKILL.md` frontmatter `description` vs `02-KATALOG-FITUR.md` ("Total entri 182 (±156 implementasi unik…)"). Stage 1 finding R00-2 flagged the same staleness for the body counts; the body was fixed in Stages 4–5 but the frontmatter description was not. The index quotes the frontmatter verbatim and footnotes this | Fix the frontmatter description in a later skill batch (a skill edit, not an index edit) — e.g. "±182 catalogue entries (7 groups)". Do not silently correct it in the index |
| N-3 | `skills-lock.json` refresh still pending (84/84 hashes stale vs the working tree) | Stage 9 re-measured with the verified algorithm: 84/84 stored hashes differ from the working tree; every skill location has ≥1 uncommitted file. The lock reflects HEAD `2c45e90` | Refresh per the maintenance policy §5.3 after the skill edits are committed. Until then, do not treat a hash mismatch as a defect in any single skill |

## 7. What is NOT deferred (closed, do not re-open without new evidence)

- **Stage 1 Critical/High findings:** 64 fixed, 1 fixed-as-scoped
  (`design-system` finding 1 — scope-labelled, not vendored/deleted,
  per the P1 batch-lead decision). The 4 still open are in §1/§2
  (M-2, M-3, M-4 + the `cloudflare` finding 3, now L-9).
- **`compose-focus-navigation`:** merged, not deferred (§3).
- **The 52 trivial repairs applied in Stage 8** (consolidation §7) —
  verified in the files; re-checking them is regression-audit work,
  not deferred work.
- **The `cloudflare-deploy` INDEX.md** (307/307 links) and the
  Cloudflare router pointers (all 11 skills) — completed in Stage 6,
  verified in Stage 8.
- **D-LOCK-HASH** — resolved (§2.3). Only the refresh (N-3) is open.
