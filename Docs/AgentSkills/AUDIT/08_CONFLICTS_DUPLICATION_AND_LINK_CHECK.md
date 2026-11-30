# 08 — Conflicts, Duplication & Link Check (Stage 8 consolidation)

**Stage:** 8 — Cross-Skill Integration, Consistency & Regression Audit (consolidated).
**Date:** 2026-11-30 (WIB). **Repository:** `Cukurikik/HariMu`, branch `main`.
**Companion file:** `08_CROSS_SKILL_REGRESSION_AUDIT.md` — per-skill status for all 84 skills,
Stage 1 Critical/High disposition, remediation-claim spot-checks, the 18 checks, the
remaining-defects table (38 rows), and the repairs applied in this consolidation (52 defect IDs).
**Sources merged:** `AUDIT/_stage8_fragments/A_regression_audit.md`,
`B_regression_audit.md`, `C_regression_audit.md`, `D_regression_audit.md`
(backed up to `/tmp/stage8_fragments_backup/` and deleted from the repo after consolidation).
No commit/push/merge/branch change was made. No `app/src/**` file was touched.

## 1. Cross-skill link resolution status (repo-wide)

Link sweeps were run per slice and consolidated here. "Broken" means the target does not
exist in the repo (or, for anchors, the heading slug does not exist).

| Scope | Method | Result |
|---|---|---|
| Slice A: 21 entrypoints + all supporting `.md` (70 files) | Link sweep + dead-name grep over every nonexistent skill/tool named in Stage 1 | **0 broken local `.md` links.** 0 remaining dead-name occurrences except intentional "do not use / do not install" warnings. The single relative-link hit (`android-cli/SKILL.md` → `screenshots/switch_2_screenshot.png`) is the P1-documented runtime-created template path (ACL-3 fix), not a missing file. |
| Slice B: 21 entrypoints + top-level supporting files | Read + grep of every retargeted link | **0 broken relative links** in any slice `SKILL.md` or top-level supporting file. All retargeted links verified by grep/read (`../antislop/SKILL.md`, `../../jetpack-compose-performance/references/animation.md`, gateway-worker links, etc.). |
| Slice C: 21 entrypoints | Every file referenced from a slice `SKILL.md` confirmed to exist | **0 missing references.** Dead-name sweep across the whole slice returns no live link to a nonexistent skill; every remaining mention of a missing skill is an explicit "does not exist" disclaimer. Ninja-file anchors `#cicd-security` / `#play-console-data-safety` verified as headings in `android-security-ninja.md`. Cloudflare router anchors `#choose-the-cli` / `#which-of-the-12-cloudflareworkers-skills` verified as headings. |
| Slice D: 21 `SKILL.md` files | Scripted pass over all 21 entrypoints | **0 broken relative links**; all 21 frontmatter `name` values equal their directory names; no `license: … LICENSE.txt` dangling line remains; the only dead-skill-name matches are intentional "does not exist / not installed" notes. |
| `cloudflare-deploy` Product Index | Scripted | **307/307 links resolve and 307/307 files listed** (308 `.md` files under `references/` = 307 + `INDEX.md` itself); all 60 Product Index README links resolve (62 links total incl. index link, 0 missing). |
| `cloudflare` router (12 skills) | Grep 2026-11-30 | Router names all 12 Cloudflare/workers skills; **pointer lines present in all 11 others** (linked blockquote with anchor `#which-of-the-12-cloudflareworkers-skills` in 8 skills; plain-line wording in `workers-best-practices`, `workers-development`, `workers-profiling`). Anchor matches the heading slug. |
| `android-security-hardened` quick guide | Anchor verification | All 20+ anchors resolve, including the four double-hyphen slugs (`#android-keystore-tee--strongbox`, `#root--emulator-detection`, `#screenshot--screen-recording-prevention`, `#proguard--r8-hardening` — correct GitHub slugs for headings containing `&` / `/`). |
| `kotlin-android-ci` ninja links | Read + verification | `references/android-ci-cd-ninja.md` links resolve: `android-security-hardened` guide anchors `#cicd-security` (heading at line 1733) and `#play-console-data-safety` (heading at line 939) verified; `gradle-build-performance`, `android-performance-observability`, `android-navigation-deeplinks` skills all exist. |

**Broken links remaining (all in vendored dumps, none in skill-authored routing):**

| # | Location | Broken link | Status |
|---|---|---|---|
| L-12 | `cloudflare-deploy/references/durable-objects/README.md` | → `../websockets/README.md` (no such directory under `references/`) | Open (Low). Pre-existing vendored-doc rot; retrieval is via `INDEX.md`/`SKILL.md`, so impact is low. Repair needs a decision on whether dumps are edited at all. |
| L-12 | `cloudflare-deploy/references/tunnel/README.md` | → `../access/` and `../warp/` (no such directories under `references/`) | Open (Low). Same as above. |

**Navigation gaps (not broken links):**

| # | Location | Gap | Status |
|---|---|---|---|
| L-17 | `cloudflare/references/` (129 files) | No `INDEX.md` (unlike `cloudflare-deploy`'s 307-file dump, which has one). The router prose states a retrieval rule, so this is a navigation gap. | Open (Low). Generate an INDEX.md mirroring `cloudflare-deploy`'s. |
| C8-15 | `durable-objects` retrieval table | Only the docs index URL was fetched live in Stage 8 (resolves); the other four table URLs and the `references/rules.md` URLs were not individually fetched. | Open (Informational). Verification-only. |

## 2. Contradictions found

Contradictions are grouped by state after this consolidation's repairs (§7 of the
companion file). "Repaired" means the contradiction no longer exists in the files;
"Open" means it still does. Cross-references to the companion file's defect IDs are given.

### 2.1 Contradictions repaired in this consolidation

| # | Contradiction | Evidence | Repair |
|---|---|---|---|
| A-05 | `android-benchmark-comparison` said "`android-profiler` does not yet carry its side of this boundary" while `android-profiler`'s "Boundaries" section already carried the reciprocal boundary (added by the P2 consolidator, P2 report §0.1). The two skills contradicted each other. | `android-benchmark-comparison/SKILL.md` "Boundaries — related skills" | Stale sentence corrected to "now carries the reciprocal boundary". |
| A-07 | `android-intent-security` §7 `SecureBoundService` shipped the placeholder hash with no replace-warning, while the near-identical `CallerVerifier` copy in `android-permissions-security` §4 had one (APS-4). An agent copying the first sample got a check that always fails closed with no explanation. | Both `SKILL.md` files, §7 vs §4 | Same warning comment added to the `android-intent-security` copy. |
| L-6 | `api-and-interface-design` frontmatter + Step 8 presented Retrofit interfaces as in-scope while the prerequisite block qualified them as not-in-repo; Step 2 was labelled "Generic reference only" but Step 8 was not. | `SKILL.md` frontmatter vs prerequisite block; Step 2 vs Step 8 | Description qualified; Step 8 labelled the same way as Step 2. |
| L-13 | `antislop-layoutmobile` scope banner correctly said 44px is web and Android requires 48dp, but the checklist still stated "at least 44 x 44 px" unqualified — a checklist-only reader could apply 44px to Android. | Checklist item vs scope banner | Checklist item qualified ("44px web / 48dp Android"). |
| L-15 | `cloudflare-workers-ai` Pattern 4's comment said the R2 binding is the gateway's `ARTIFACTS`, but the code used `env.BUCKET.put` (no `BUCKET` binding in the gateway); Pattern 2 used `env.VECTORIZE` with no Vectorize binding and no note. | `SKILL.md` Patterns 2, 4 vs `backend/ai-gateway/wrangler.toml` | `env.BUCKET` → `env.ARTIFACTS`; not-in-gateway note added for Vectorize. |
| C8-01 | `kotlin-tooling-immutable-collections-0-5-x-migration` Step 1 HariMu note claimed "the build is `./gradlew`" and "this repo has none of `README.md` / `CLAUDE.md` / `AGENTS.md`" — both false, contradicting `kotlin-android-ci` and the repo itself. P2 §1.25 repeated both false claims. | `SKILL.md:50` vs `.github/workflows/android-ci.yml:36`, root `README.md` | Note corrected (`gradle`, no wrapper; only `CLAUDE.md`/`AGENTS.md` absent). |
| C8-06 | `kotlin-android-ci` §5/§8 examples used unpinned `@v4` action tags while §9 requires pinning all GitHub Actions to a commit SHA; §1 baseline uses SHAs. The skill contradicted its own rule. | `SKILL.md:188–191, :249–252` vs §1/§9 | §5/§8 examples pinned to the same SHAs as §1. |
| C8-11 | `media3-inspector-metadata-thumbnails` said the `androidx.media3.exoplayer.*` variants "are deprecated in 1.10"; upstream release notes show they were deprecated in **1.9.0** (removal in 1.11 is correct). | `SKILL.md:36` vs androidx/media release notes | "deprecated in 1.10" → "deprecated in 1.9.0". |
| D8-09 | `observability-and-instrumentation` stated both "Release builds strip logs" (Common Rationalizations table) and "`Log.d`/`Log.v` are **not** stripped in release in this repo" (Step 3, the D-25 fix) — one file, both claims. | `SKILL.md:185` vs Step 3 (`SKILL.md:98`) | Rationalization row reworded to the verified truth. |
| D8-12 | `release-pipeline` §1 said "`android-ci.yml` in this checkout does **not** generate [the debug keystore]" while the current working tree's `android-ci.yml` generates it in both jobs. | `SKILL.md` §1 vs `.github/workflows/android-ci.yml:55, :145` | Note reworded to the current truth (verified 2026-11-30). |
| D8-13 | `release-pipeline` §2 said "Use the CI build counter (`--build-number=$BUILD_NUMBER`)" while the HariMu mapping directly below it says there is no `--build-number` flag in Gradle. | `SKILL.md:49` vs `:51` | Generic bullet scoped to Apple/Flutter. |
| D8-15 | `source-driven-development` Step 1 correction said the repo uses neither Hilt nor Retrofit, but four other places still presented them as in-scope (description, "When to Use", authority-hierarchy row 2, Step 2 link list). | `SKILL.md:5, :20, :30, :72` vs `:47` | All four mentions qualified as generic / where-the-project-uses-them. |
| L-11 / R-1 | Stage 6 report claimed "all decision-tree leaves now name `references/<product>/README.md` explicitly" while 4 `cloudflare-deploy` tree lines still used bare directory names. (Report-vs-skill contradiction, not skill-vs-skill.) | `cloudflare-deploy/SKILL.md:62, :66, :93, :105` | Tree lines now name the README explicitly; the report claim is corrected in the companion file §3.1. |
| R-2 | Stage 6 report claimed "Hono removed throughout" (`cloudflare-workers-ai`) while `references/best-practices.md` still contained Hono examples. (Report-vs-skill contradiction.) | `references/best-practices.md:156, :225–227, :317–320, :370–374, :402` | **Not repaired** — the file rewrite is M-1 (open, §2.2). The report claim is corrected in the companion file §3.1. |

### 2.2 Contradictions still open

| # | Contradiction | Evidence | Next step |
|---|---|---|---|
| L-3 | `compose-state-and-effects` Step 7 routes `@ReadOnlyComposable` contract questions to `jetpack-compose-performance`, which contains no `@ReadOnlyComposable` content (grep: 0 hits); `compose-component-design`'s `references/modifier-layout.md` says "Do not route @ReadOnlyComposable questions there; answer from the Compose API itself". | `compose-state-and-effects/SKILL.md` Step 7 vs `compose-component-design/references/modifier-layout.md` | Inline the contract guidance or retarget to the Compose API itself. Left open — the choice is a judgement call. |
| M-5 | `android-testing` focus row routes to `jetpack-compose-performance` "for focus/keyboard guidance", but that skill contains no focus-navigation content (Stage 6 §1.16 verified; same absence class re-verified for `@ReadOnlyComposable`). `compose-state-and-effects` inlined the same guidance instead of routing. | `android-testing/SKILL.md:79` | Inline the guidance or drop the pointer. Left open — the choice is a judgement call. (Related: `compose-ui-testing-patterns` removed its dead `compose-focus-navigation` link and inlined minimum focus guidance instead — the pattern M-5 should follow.) |
| M-1 | `cloudflare-workers-ai` `references/best-practices.md` still teaches Hono (`app.use`/`app.post`/…) while the rest of the skill (SKILL.md, all 5 templates, README) is plain-Worker. | `references/best-practices.md` vs the rest of the skill | Rewrite the file's examples to plain-Worker style. Needs approval (file rewrite). |
| M-4 | `api-endpoint-creator` frontmatter description + "When to Use" present the skill as active while the quarantine banner (same file) says DO NOT FOLLOW pending D-API. The trigger text contradicts the banner. | `SKILL.md` frontmatter / "When to Use" vs quarantine banner | Prefix the description with QUARANTINED / do-not-use. Needs approval (quarantined skill's metadata). |
| M-3 | `cloudflare-worker-dev` CORS template defaults to `'*'` while `api-security-hardening` and `cloudflare-security-hardening` carry the gateway-context justification (Bearer-only, no cookies) that makes the default safe. | `cloudflare-worker-dev/SKILL.md` CORS template vs the two hardening skills | Add the gateway-context justification or default to a specific origin. Needs approval (decision against real gateway behaviour). |
| L-12 | Vendored `cloudflare-deploy` dump links point at directories that do not exist under `references/` (`../websockets/`, `../access/`, `../warp/`), contradicting the dump's own retrieval structure. | `references/durable-objects/README.md`, `references/tunnel/README.md` | Fix the targets or drop the links — after deciding whether vendored dumps are edited at all. |

### 2.3 Apparent contradictions verified as non-contradictions

| # | Apparent contradiction | Resolution |
|---|---|---|
| L-4 | `compose-state-and-effects` Step 4 line numbers `:146`/`:150` vs the fragment's claim of `:160`/`:164`. | **Not a contradiction.** Re-verified: the skill's citations are correct (`app/build.gradle.kts:146` / `:150`); `:160–164` are Media3 lines. Fragment error (companion file §8, F-2). |
| D8-15 (Stage 1) | Stage 1 register D-58 evidence names Hilt/Retrofit as libraries the repo uses; `source-driven-development` Step 1 says the repo uses neither. | The register line is wrong (Stage 6 §7 already records this); the skill is right. |
| `android-performance-observability` step 3 vs repo-status table | Step 3 tool-selection guidance could read as recommending tools the ladder table marks Absent/Aspirational/Not wired. | Read under the table's "check before recommending" rule — no contradiction (slice A). |
| `requesting-code-review` `code-reviewer.md:8` "Subagent (general-purpose)" vs the D-51 fix | The words sit inside the **read-only template**, intentionally untouched per the Stage 6 plan — not a defect, not a contradiction with the fixed instruction text. | Recorded, no action. |
| `cloudflare` product-table not-installed names vs the annotation block | The table names not-installed skills inline while the annotation block (~60 lines above) lists them as not installed. Not a contradiction (both statements are true), but a readability gap (L-10, open). | Qualify inline or move the annotation to the table header. |

## 3. Duplication

### 3.1 Duplication introduced by remediation: none confirmed

All four slices checked for new duplication introduced by the Stage 4–7 remediation
batches. **None was found.** Specifically verified:

- Slice A: no new duplication; the D-APS duplication is pre-existing and kept by recorded
  decision (see §3.2).
- Slice B: no new boilerplate duplication, except the deliberate, plan-mandated
  near-identical Worker-native sections in `api-security-hardening` and
  `cloudflare-security-hardening` (I-3 — deliberate per Order §4 item 3, see §3.2).
- Slice C: no remediation-introduced duplication found.
- Slice D: no remediation-introduced duplication found; the two wordings for the same
  Cloudflare selection pointer (D8-31) predate remediation harmonisation attempts and
  are a wording variance, not content duplication.

### 3.2 Pre-existing / deliberate duplication (kept, with the decision that keeps it)

| # | Duplication | Why it stays | Next step |
|---|---|---|---|
| D-APS | `SecureBoundService` / `CallerVerifier` material duplicated between `android-permissions-security` §5 and `android-intent-security` §7 | Kept by recorded decision; a D-APS note at the end of each section states the duplication honestly and records the undecided ownership question (mirrored in both skills). | Owner decision D-APS: one skill owns it, the other links — no merge proposed. (The inconsistent placeholder warning between the two copies was A-07, repaired in this consolidation.) |
| I-3 | Near-identical Worker-native sections in `api-security-hardening` and `cloudflare-security-hardening` | Deliberate per Order §4 item 3 (plan-mandated). Two copies to maintain if gateway facts change. | Decide a canonical home and cross-link the other. |
| C8-05 | `references/skill-feedback.md` duplicated between `durable-objects` and `gateway-workers` (same feedback flow, only the skill name differs) | P2 §1.17 deferred it; a shared location needs a coordinator decision. | Coordinator decides one shared location; both skills link it. (Note: `workers-best-practices` D-80 correctly did NOT deduplicate its `skill-feedback` file — each names its own skill.) |
| Shared "Choosing between the design skills" block | Identical block in `ui-visual-composition`, `ux-usability-foundations`, `ux-writing-content-design` (each naming all four design skills incl. `mobile-design`), plus the one-line reciprocal pointer added to `mobile-design` in this consolidation (D8-06) | Deliberate shared routing text; the four skills agree with each other (verified in slice D). | None — keep in sync when the set changes. |
| Two wordings, one Cloudflare pointer (D8-31) | Plain line in `workers-best-practices` / `workers-development` / `workers-profiling` vs blockquote in `wrangler` / `wrangler-coder`; both point at the same router section. | Both wordings are true; Stage 6 §0 harmonisation note still stands. | Optional: harmonise into one wording (trivial follow-up, churns 5 files — left open as cosmetic). |

## 4. Handoff circularity check

**Result: no circular handoff found in any slice (84/84 skills).**

| Cluster | Structure verified | Evidence |
|---|---|---|
| `antislop` family | Satellites → core is one-way. | `antislop-code`, `antislop-copywriting`, `antislop-human`, `antislop-layoutmobile`, `antislop-ui` all link `../antislop/SKILL.md`; the core does not route back to the satellites as a workflow step. |
| Cloudflare (12 skills) | Hub-and-spoke. | The `cloudflare` router names all 12 skills; each of the 11 others points back to the router section only — a pointer, not a workflow cycle (verified by grep, slice B). |
| Compose family | Acyclic cross-links. | `compose-state-and-effects` ↔ `compose-component-design` ↔ `jetpack-compose-performance` links are one-way routings; the dead-end routings (L-3, M-5) are missing-target problems, not cycles. |
| Design family | Agreeing pairwise pointers. | The three single-angle skills and `mobile-design` carry the same "Choosing between the design skills" block with pairwise agreement lines (verified in slice D; reciprocal pointer added to `mobile-design` in this consolidation, D8-06). |
| Security cluster | One-way / stated splits. | `android-security-hardened` carries a one-way boundary vs `android-security-best-practices`; `android-permissions-security` ↔ `android-intent-security` is covered by the D-APS note; `mobile-security-coder` states its split (implementation vs audit) but has no reciprocal line — a missing line, not a cycle (D8-08, open). |
| Plans / review | Reciprocal pointers agree. | `writing-plans` Task Right-Sizing points at `requesting-code-review` as the reviewer's gate; `requesting-code-review`'s checklist points back at the plan contract. Both sides state the identical D-PLANS decision (same directory, filename pattern, "old default does not exist, do not write plans there"). No drift. |
| `wrangler` / `wrangler-coder` | Agreeing boundary, no cycle. | `wrangler` = retrieval-first; `wrangler-coder` = worked-example/command library; both link the `cloudflare` router's 12-skill selection rule. Same split, same wording direction, no drift since Stage 7 verified it. |
| `investigation-mode` / `systematic-debugging` | One-way use + boundary (added in this consolidation). | `investigation-mode` uses `systematic-debugging/root-cause-tracing.md` for isolation techniques; the boundary line added in this consolidation (C8-14) states investigation-mode is the hard-stop trigger + evidence/options loop and `systematic-debugging` is the root-cause technique library. `systematic-debugging` does not route back to `investigation-mode` as a workflow step. |
| `android-debugging` / `systematic-debugging` | Division of labour stated on both sides. | Verified in slice D (both sides present). |

**Dead-end handoffs (not circular, but broken — listed here because they are routing
failures, not contradictions):** M-5 (`android-testing` → `jetpack-compose-performance`
focus content that does not exist), L-3 (`compose-state-and-effects` →
`jetpack-compose-performance` `@ReadOnlyComposable` content that does not exist). Both
open; see the companion file §5.

## 5. Open decisions list

Nothing in this section is decided by Stage 8. Items are grouped by who must decide.
Defect IDs refer to the companion file §5 unless noted.

### 5.1 Owner decisions (need the project owner)

| ID | Decision | Skills / evidence | Blocks |
|---|---|---|---|
| D-API | `api-endpoint-creator`: quarantine vs retire vs full rewrite to the real `backend/ai-gateway` Worker backend | `api-endpoint-creator` (Stage 1 Critical finding 1, mitigated by quarantine; M-4, I-4) | Retire would also remove the `skills-lock.json` entry and the Stage 9 catalogue entry. |
| D-MAESTRO | `android-e2e-verification`: adopt Maestro (install step + `.maestro/` flows + CI job) or re-scope to existing E2E tooling (instrumented tests + `android screen`/`layout`) | Status banner in-skill (2026-11-30): Maestro NOT adopted; CI's emulator job runs `gradle connectedDebugAndroidTest` | Adding a CI job / `.maestro/` directory is an app-repo change outside skill docs and needs explicit owner approval. |
| D-TEST | `android-testing`: add Compose UI-test dependencies / bump BOM, or scope the skill as aspirational generic guidance | `android-testing` (v2 guidance correctly stays conditional; D-TEST still undecided) | `compose-ui-testing-patterns` and `android-e2e-verification` cite the same test stack — keep wording consistent with the decision. |
| D-IMPEC | `impeccable`: approve SHA-256-verified first-run download-and-execute of the engine binary (0.1.31), or vendor/pin the engine offline | `impeccable` (C8-03); launcher verification confirmed (`scripts/engine-checksums.txt`); `scripts/bin/` does not exist; Step 1 gated | Skill not fully usable until decided. |
| D-BENCH | `android-benchmark-comparison`: survive as a standalone method note vs fold into `android-profiler` | End note in-skill, evidence both ways, no merge made | Boundary lines in all three skills (`android-profiler`, `android-performance-observability`, this skill) are written together once decided. |
| D-APS | `android-permissions-security` vs `android-intent-security`: who owns the `SecureBoundService`/Binder material | D-APS notes in both skills (mirrored) | One skill owns it, the other links — no merge proposed. |
| D-24 | Observability tooling adoption: Crashlytics + Timber + Macrobenchmark (new dependencies + plugin + CI wiring) or retarget the skill at existing tooling | `observability-and-instrumentation` (D8-24); Steps 1/3/4 labelled "adoption required" | App/build change — out of scope for skills-only work. |
| D-26 | Create `docs/runbooks/` (with index/README) or retarget runbooks to an existing docs location | `observability-and-instrumentation` (D8-25); directory verified still absent | Creates a repo directory outside skill docs. |
| D-46 | Kill-switch host: Worker + KV `config:android` vs static JSON on CDN/R2 (and the app wiring) | `release-pipeline` §6 (D8-26); correctly scoped as a design, not a procedure | Backend + app change. |
| D-20 | `mobile-security-coder` boundary vs the android-security family — or merge | `mobile-security-coder` (D8-08); no reciprocal line in any of the four audit skills | Boundary or merge decision (Stage 3 decision, deferred through Stages 5–6). |
| A-10 | Security-cluster consolidation: boundary wording for `android-security-best-practices` vs `android-permissions-security` / `android-intent-security` | `android-security-best-practices` (A-10); P2 §7: "Not written — no plan-assigned pair" | Do not invent the wording unilaterally. |

### 5.2 Coordinator / Stage 8 decisions (need the coordinator or the owning group)

| ID | Decision | Skills / evidence | Blocks |
|---|---|---|---|
| Media3 spine | Shared workflow/verification spine for the four media3 skills: (a) keep the checklists separate, (b) add a shared spine, or (c) record why not | `media3-inspector-metadata-thumbnails`, `media3-test-utils-robolectric` (C8-02), `media3-transformer-editing` (D8-01), `media3-video-effects-lottie-muxer` (D8-02); Stage 6 §4.3 left it open for Stage 8; no outcome exists in any stage | All four skills remain rules-only checklists until decided. |
| D-92 | `wrangler` vs `wrangler-coder`: keep both with the agreed boundary, or merge | Both skills (D8-27); boundaries agree and both link the router | Do not merge on name similarity alone. |
| I-2 | Stub-library overlap: `cloudflare` vs `cloudflare-deploy` (finding 5 in both skills) — merge, split, or keep as-is | Both skills; deferred to Stage 8/taxonomy, no taxonomy decision recorded | Taxonomy decision. |
| I-3 | Worker-native section canonical home: `api-security-hardening` vs `cloudflare-security-hardening` — one canonical copy, the other cross-links | Both skills (deliberate per Order §4 item 3) | Two copies to maintain until decided. |
| C8-05 | One shared location for the `skill-feedback.md` template (`durable-objects` vs `gateway-workers`) | Both skills | Both link the shared location once decided. |
| D-90 | `allowed-tools` vs `allowed_tools` vs space-separated spelling, repo-wide (third spelling in `wrangler-coder`; underscore spelling in `api-endpoint-creator`) | `wrangler-coder` (D8-23), `api-endpoint-creator` (I-4), `android-kotlin-coroutines` (deliberate `allowed-tools`, AKC-6) | Which spelling the loader honours is unverified repo-wide; settle once, not per skill. |
| D-96 / metadata policy | `metadata.version` / `last-reviewed` policy for untouched skills | `wrangler` (D8-28, repaired as a metadata touch), `workers-best-practices` (D8-20, repaired); Stage 9 owns the policy | The fields themselves are trivial; the policy belongs to Stage 9. |
| M-2 | `cloudflare-worker-dev` `metadata.pairs-with`: remove the 4 dead entries or replace with installed equivalents | `SKILL.md:16–27`; explicitly deferred twice (Stage 4 → P2, P2 never executed) | Needs approval — explicitly deferred twice. |
| M-3 | `cloudflare-worker-dev` CORS template: add the gateway-context justification or default to a specific origin | CORS template; gateway defaults `ALLOWED_ORIGIN` to `*` but is safe only because Bearer-only/no-cookies | Decision against real gateway behaviour. |
| M-4 | `api-endpoint-creator` frontmatter: prefix the description with QUARANTINED / do-not-use | Frontmatter + "When to Use" vs quarantine banner | Touches quarantined skill's metadata. |
| M-1 | `cloudflare-workers-ai` Hono removal completion: rewrite `references/best-practices.md` to plain-Worker style | `references/best-practices.md` (Hono examples remain; Stage 6 wrongly claimed removal complete) | File rewrite, beyond one-liners. Listed in the task brief as "Hono adoption" — the actual open item is completing the Hono *removal*; no Hono adoption is proposed anywhere. |
| I-1 | Sync Barrier Leak mechanism: verify against AOSP source or reword as an unproven candidate | `anr-audit-and-fix` (`risk_analysis_guide.md:37`, `trace_analysis_guide.md:58`); carried from Stage 6 §7 | Research. |
| L-12 | Vendored-dump edit policy: are the `cloudflare-deploy/references/` dumps edited at all (3 broken links inside them)? | `references/durable-objects/README.md`, `references/tunnel/README.md` | Dumps are upstream docs, not HariMu-authored. |
| A-12 | `android-profiler` entry description rewrite (trigger-text rewrite, 1–3 sentences) | Frontmatter `description` (metadata guide §3.2 anti-pattern) | Rewrites trigger/discovery text. |

### 5.3 Decisions already applied (recorded for completeness — not open)

| ID | Decision | Outcome (verified in Stage 8) |
|---|---|---|
| D-PLANS | Plans save path: existing location vs create `docs/superpowers/plans/` | **Applied.** `.kilo/plans/YYYY-MM-DD-<feature-name>.md` in both `writing-plans` and `requesting-code-review`, identically worded (same directory, filename pattern, "old default does not exist, do not write plans there", "(User preferences for plan location override this default)"). Verified: `.kilo/plans/` exists and holds the committed plan `1795717693925-p6-video-forge-editor-redesign.md`; `docs/superpowers/` does not exist. |
| D-HONO (partial) | Hono removal from `cloudflare-workers-ai` | **Applied everywhere except `references/best-practices.md`** (M-1, open). SKILL.md, all 5 templates, README.md verified clean. |
| D-AUTO / D-KMP / D-LAYOUT | P1 gates named in the remediation plan §9 | Named in the plan as Stage 5 gates; no slice fragment records them as still open in Stage 8. (No Stage 8 evidence either way — not re-verified here; listed so they are not silently dropped.) |

### 5.4 Smaller open items (no decision needed, but not one-line repairs — grouped for the next batch)

| IDs | Item |
|---|---|
| M-5, L-3 | Dead-end handoffs needing an inline-vs-drop/retarget call: `android-testing` focus routing (M-5); `compose-state-and-effects` `@ReadOnlyComposable` routing (L-3). |
| L-10, L-17 | `cloudflare` router follow-ups: inline "(not installed)" qualifiers in the product table (L-10, multi-row); generate `references/INDEX.md` (L-17). |
| C8-04, C8-12 | `design-system` housekeeping: script executable bits + pytest runner (C8-04); remove `scripts/__pycache__/` / ignore rule (C8-12). |
| C8-07, C8-20 | `kotlin-android-ci` follow-ups: rewrite the §4 signing example to `HARIMU_KEYSTORE_*` / `releaseConfig` (C8-07, multi-line); add a failure-recovery/troubleshooting section (C8-20, new content). |
| C8-15, C8-17, C8-18 | Re-verification items: `durable-objects` retrieval URLs (C8-15); `ffmpeg` platform-limits table (C8-17); `google-mobile-ads-validate` SKAdNetwork ID set (C8-18). |
| C8-16 | `design-system` "Primary Agents" role labels — clarify or drop (C8-16). |
| A-11 | `android-kotlin-coroutines` has no validation/stop section — accepted shape, recorded only (no repair proposed). |
| D8-31 | Harmonise the two Cloudflare pointer wordings (optional cosmetic, 5 files). |
| N-1 | `litert-runtime` references `./gradlew` occurrences (5 in `references/migration.md`, 1 in `references/play-services.md`) — extend the C8-08 fix or record the references as upstream text. |

## 6. Validation

- **Link checks:** the sweeps in §1 are the slices' own runs (A: 70 files, 0 broken;
  B: 0 broken in entrypoints/supporting files; C: every referenced file confirmed to exist;
  D: scripted pass over 21 entrypoints, 0 broken). The two new report files' cited repo
  *file* paths were checked to exist in this consolidation (45 paths checked, 0 missing;
  the one apparent miss, `gradle/actions/setup-gradle`, is a GitHub Action identifier, not
  a repo path). Directory references were checked separately: `.agents/skills/` and
  `.kilo/plans/` exist; `docs/runbooks/`, `docs/superpowers/`, `docs/superpowers/plans/`
  are documented as absent (that absence is the point of D8-25 / D-PLANS);
  `_stage8_fragments/` existed at writing time and was deleted in the cleanup (companion
  file §9), as documented. The full checked path list is in `/tmp/stage8_linkcheck.txt`.
- **Contradiction re-checks performed in this consolidation (beyond the fragments):**
  `app/build.gradle.kts:146/150` vs the L-4 claim (fragment wrong, skill right);
  `backend/ai-gateway/wrangler.toml:5` (`compatibility_date = "2026-11-25"`) and `:36–40`
  (gateway models) for D8-21/D8-22; live Workers AI catalog for D8-22 (SDXL + bge still
  current); `.github/workflows/android-ci.yml:55, :145` (keystore steps) and `:149`
  (emulator-runner SHA) for D8-12/A-04; `app/src/main/java/com/harimu/app/navigation/HariMuAppShell.kt:33–36`
  (`shouldUseNavigationRail`) for C8-10; `gradle/libs.versions.toml` pins (Coil 2.7.0,
  Media3 1.6.1) for L-2/C8-11.
- **Limits:** external URLs were not re-fetched except where noted (Workers AI catalog,
  `wrangler deploy --name` / Local Explorer per slice D); `durable-objects` retrieval URLs
  beyond the docs index remain unfetched (C8-15).
