# 03 — Implementation Order (Stage 3)

**Stage:** 3 — Remediation Plan for ALL Skills (ordering companion to `03_ALL_SKILLS_REMEDIATION_PLAN.md`).
**Date:** 2026-11-30 (WIB). **Repository:** `Cukurikik/HariMu`, branch `main`, HEAD `2c45e90`.
**Rule for this order:** dependencies first, shared passes before one-off edits, and no skill edited twice in different batches for the same defect class. A skill appears in exactly one batch; a *pass* (e.g. the dead-link pass) may touch a skill in an earlier batch for a small, decision-independent fix, and that is listed explicitly so the later batch does not repeat it.

## 1. Batch map

| Batch | Stage | Priority | Skills | Cross-cutting passes inside the batch |
|---|---|---|---|---|
| 0 — Decisions & research | (before Stage 4) | — | 0 skills edited | D-API, D-AUTO, D-TEST, D-MAESTRO, D-KMP, D-HONO, D-LAYOUT decisions opened; D-LOCK-HASH research started |
| 1 | Stage 4 | P0 | 20 skills | Media3 pin pass; Hilt pass; Orbittasks pass (P0 skills); dead-link pass (incl. listed P1/P2 one-liners, §3.4); licence pass for P0 skills; scripts-executable for P0 skills |
| 2 | Stage 5 | P1 | 23 skills | Orbittasks pass (remaining skills); `skills-lock.json` completion (§7 of the plan); metadata normalisation on touch; licence pass for P1 skills |
| 3 | Stage 6 | P2 | 39 skills | Boundary statements for overlap clusters (all clusters, both skills in the same edit window); Cloudflare reference-dump index; thin-entrypoint growth; licence pass for P2 skills |
| 4 | Stage 7 | P3 + future | 1 skill (`wrangler`) | Future-skill candidate evaluation (§5.2 of the plan); adoption-conditional revisits |

**Counts per batch:** Batch 1 = 20 · Batch 2 = 23 · Batch 3 = 39 · Batch 4 = 1 · No batch = 1 (`mobile-design`, no change required). **Total = 84 skills.** Plus the `skills-lock.json` completion in Batch 2.

## 2. Batch 0 — Decisions & research (before Stage 4 edits start)

No skill file is edited in Batch 0. Its output is a short decision log (recorded in the Stage 4 report + CHANGELOG) for the gates that would otherwise block Batch 1/2 work:

1. **D-API** (`api-endpoint-creator`): quarantine vs retire vs full rewrite. This is the only Batch 1 item that cannot start without a decision — everything else in Batch 1 is decision-independent. If D-API is not decided by the time Batch 1 starts, Batch 1 implements the quarantine minimum (banner + index removal) and the rewrite/retire decision moves to Batch 2.
2. **Open the P1 decisions** (D-AUTO, D-TEST, D-MAESTRO, D-KMP, D-HONO, D-LAYOUT) so they are taken while Batch 1 runs — Batch 2 must not start with six undecided gates.
3. **D-LOCK-HASH research:** determine the `computedHash` algorithm (what is hashed, over which files) by checking the installer history and the upstream repos named in the existing 20 lock entries. If it cannot be determined, record that — the Batch 2 lock edit then uses `computedHash: null` for all new entries.
4. **Confirm the 11th licence finding** (plan §8.4): reconcile the Standard's "11 findings" against the 9–10 greppable rows in the register so the licence pass closes cleanly.

## 3. Batch 1 — Stage 4 (P0, 20 skills)

Order *inside* the batch (shared passes first, so no file is edited twice):

### 3.1 Shared passes (do these first; they span several P0 skills)

1. **Media3 pin pass** (4 skills, one change): `media3-inspector-metadata-thumbnails`, `media3-test-utils-robolectric`, `media3-transformer-editing`, `media3-video-effects-lottie-muxer` — `1.10.1` → `1.6.1` (`gradle/libs.versions.toml:13`), re-check each cited API against 1.6.1, add the rule "pin via `libs.versions.toml`, do not hard-code". Verify with `grep -rn "1.10.1" .agents/skills/media3-*/`.
2. **Hilt pass** (3 skills, one pattern): `android-background-work` (ABW-1), `android-data-persistence` (ADP-1/ADP-2), `android-kotlin-coroutines` (AKC-3) — replace Hilt prescriptions with the identical `AppContainer` pattern, verified against the app code. Verify with `grep -ri hilt .agents/skills/` (only labelled mentions may remain).
3. **Orbittasks pass, P0 part** (3 skills): `android-coil-compose` (ACC-1), `android-media-files-sharing` (AMF-1), `android-ui-states-validation` (findings 1–2) — re-point examples at real HariMu surfaces, fix or delete `run_examples.sh`, fix `metadata.test_targets`.
4. **Dead-link pass, P0 part + pulled-forward one-liners** (see §3.4): `android-profiler` (APR-1/2 — router mechanism fix), `android-security-hardened` (ASH-1/4/5), `android-accessibility` (AAC-1/2/4), `investigation-mode` (retarget to `systematic-debugging/root-cause-tracing.md`), `cloudflare-worker-dev` (broken References section), `wrangler-coder` (D-87 is a content fix, done with its own section edit, not the link pass).
5. **Security-snippet fixes** (do not batch with anything else — each needs its own review): `android-intent-security` (AIS-1/2), `android-security-hardened` (ASH-2/3, verified against the version catalog).

### 3.2 Remaining P0 skills (after the passes, in this order)

6. `harimu-android-dev` (R00-1/2/5/6 — root skill first among the singles, so later batches build on corrected counts/policy; R00-6 needs the `docs/DECISIONS.md` entry in the same change).
7. `kotlin-android-ci` (CI baseline — `android-security-hardened` ASH-4 retarget and Batch 2's `android-e2e-verification` CI references depend on it being correct).
8. `android-coil-compose` / `android-media-files-sharing` / `android-ui-states-validation` (remainder after the Orbittasks pass: handoffs, Coil 2 note, verification sections).
9. `api-endpoint-creator` (D-API decision outcome; quarantine minimum if undecided).
10. `android-data-persistence`, `android-background-work`, `android-kotlin-coroutines` (remainder after the Hilt pass: ADP-3/4 dependency notes, AKC-1/2 snippet fixes).
11. `android-profiler`, `android-security-hardened`, `android-intent-security`, `android-accessibility` (remainder after the link/security passes: APR-3/4, ASH-6 workflow, AIS-5/6, AAC-5/6).

### 3.3 Batch 1 exit criteria

- All 20 P0 skills pass the Standard §7 checks that failed for them; every local link in edited files resolves; no `1.10.1` pin, Hilt prescription, Orbittasks fixture, or dead router remains in a P0 skill (verified by the greps above); `api-endpoint-creator` is quarantined or decided; `Docs/AgentSkills/CHANGELOG.md` + `Docs/AgentSkills/AUDIT/04_P0_REMEDIATION_REPORT.md` are written per the Stage 4 prompt. **Stop after Stage 4 — do not start P1 work.**

### 3.4 Pulled-forward one-liners (small, decision-independent fixes in P1/P2 skills, done in Batch 1 so they are not repeated later)

These are one-line dead-link retargets only; the skills' main P1/P2 work stays in their own batch, and the Batch 2/3 reports must record that these lines were already fixed.

- `antislop` findings 3, 5 (path fixes); `antislop-code` finding 1; `antislop-copywriting` finding 1; `antislop-ui` finding 1; `antislop-layoutmobile` finding 1 — the antislop family path fixes, one edit across the family.
- `cloudflare` finding 1 (dead link); `compose-animations` finding 1; `compose-component-design` finding 1; `compose-ui-testing-patterns` finding 1; `compose-state-and-effects` finding 1 (link fixes); `gateway-workers` finding 1; `mobile-security-coder` D-17; `observability-and-instrumentation` D-23; `release-pipeline` D-45/D-46 scope headers; `r8-analyzer` D-40 (one-word command fix); `source-driven-development` D-55; `workers-best-practices` D-76 (one-character fix).

## 4. Batch 2 — Stage 5 (P1, 23 skills + lock completion)

Order inside the batch: decisions first, then edits.

1. **Record the P1 decisions** (D-AUTO, D-TEST, D-MAESTRO, D-KMP, D-HONO, D-LAYOUT) — no decision-dependent edit starts before its decision is recorded.
2. **Decision-independent P1 edits first:** `agp-9-upgrade` (guard + references), `cloudflare` (installed-skill annotation), `compose-state-and-effects` (remainder), `dependency-conflict-resolver`, `gradle-build-performance`, `gradle-kotlin-dsl-doctor`, `design-workflow`, `android-navigation-deeplinks`, `android-performance-observability` (incl. Orbittasks remainder).
3. **Decision-dependent edits:** `android-testing` (D-TEST), `android-e2e-verification` (D-MAESTRO), `antislop` (D-AUTO), `antislop-layoutmobile` (D-LAYOUT), `compose-multiplatform-patterns` (D-KMP), `cloudflare-security-hardening` + `api-security-hardening` (D-HONO, edited together so the Worker-native guidance is written identically), `api-and-interface-design`, `design-intelligence`, `design-system`, `mobile-security-coder`, `observability-and-instrumentation`, `release-pipeline` (native-Android template, after `kotlin-android-ci` P0 is stable).
4. **`skills-lock.json` completion (LOCK-1, plan §7)** — after the D-API outcome is known (so a retired `api-endpoint-creator` is not re-added), and after the D-LOCK-HASH research. Validated per plan §7 (84/84, all `repoPath`s resolve, existing 20 unchanged, no invented hash).
5. **Exit criteria:** all 23 P1 skills pass their failed Standard §7 checks; the lock is 84/84; `Docs/AgentSkills/AUDIT/05_P1_REMEDIATION_REPORT.md` + CHANGELOG updated. **Stop after Stage 5.**

## 5. Batch 3 — Stage 6 (P2, 39 skills)

1. **Boundary-statement pass first** (overlap clusters, both skills in the same edit window so the statements agree): accessibility (`accessibility-inclusive-design` ↔ `android-accessibility`); android-security (`android-permissions-security` ↔ `android-intent-security`, D-APS ownership decision); android-permissions (`android-permissions-activity-results` ↔ `android-permissions-security`); compose (`compose-multiplatform-patterns` remainder ↔ the compose family, after D-KMP); design-core (`design-intelligence` ↔ `design-system` ↔ `design-workflow`); ux (`ux-usability-foundations` ↔ `ux-writing-content-design`); media3 (shared workflow/verification spine decision — keep four checklists separate, add the spine, or record why not); cloudflare/workers (the 12-skill selection rule from the taxonomy, written into `cloudflare` as the router + one line in each of the 11 others).
2. **Cloudflare reference-dump index** (`cloudflare`, `cloudflare-deploy`): index or stated retrieval rule (Standard §4.2) — after the boundary pass, not before, so the index reflects the final skill boundaries.
3. **Remaining P2 skills in category order** (CAT-02 → CAT-12, so neighbouring skills are edited while their context is fresh): `android-benchmark-comparison` (D-BENCH decision first), `android-debugging`, `android-permissions-activity-results`, `android-permissions-security`, `android-security-best-practices`, `anr-audit-and-fix`, `antislop-code`, `antislop-copywriting`, `antislop-human`, `antislop-ui`, `cloudflare-deploy`, `cloudflare-workers-ai`, `compose-animations`, `compose-component-design`, `compose-ui-testing-patterns`, `durable-objects`, `ffmpeg`, `gateway-workers`, `google-mobile-ads-validate`, `identity-and-signing`, `impeccable` (D-IMPEC decision first), `jetpack-compose-performance`, `kotlin-backend-jpa-entity-mapping`, `kotlin-tooling-immutable-collections-0-5-x-migration`, `litert-runtime`, `play-store-review`, `privacy-and-declarations`, `r8-analyzer`, `requesting-code-review` (D-PLANS), `source-driven-development`, `systematic-debugging`, `ui-visual-composition`, `ux-usability-foundations`, `ux-writing-content-design`, `workers-best-practices`, `workers-development`, `workers-profiling`, `writing-plans` (D-PLANS).
4. **Exit criteria:** all 39 P2 skills pass their failed Standard §7 checks; the Cloudflare index/retrieval rule exists; `Docs/AgentSkills/AUDIT/06_P2_REMEDIATION_REPORT.md` + CHANGELOG updated. **Stop after Stage 6.**

## 6. Batch 4 — Stage 7 (P3, 1 skill + future candidates)

1. `wrangler` (D-93/D-94 one-line scope notes; boundary vs `wrangler-coder` already stated in the P0 edit — verify it still agrees, do not rewrite it).
2. Evaluate the future-skill candidates (plan §5.2) against the Stage 7 new-skill rules (use case not already handled; clear trigger/scope; relationship to existing skills; verification/maintenance defined; metadata compatible). Record each candidate as implemented / deferred / rejected / merged into an existing skill.
3. Revisit adoption-conditional items only if the adoption has happened by then (Durable Objects, ads SDK, immutable-collections 0.5.x, JPA backend, LiteRT, Maestro-if-rejected, benchmark/Baseline Profile setup). If the adoption has not happened, the item stays deferred — do not implement speculative work.
4. **Exit criteria:** `Docs/AgentSkills/AUDIT/07_P3_AND_FUTURE_REPORT.md` + inventory/taxonomy/roadmap/changelog updated if any new skill was created. **Stop after Stage 7.**

## 7. Coverage table — every skill exactly once, with batch

| # | Skill | Priority | Batch | Stage |
|---:|---|:---|:---|:---:|
| 1 | `harimu-android-dev` | P0 | 1 | 4 |
| 2 | `accessibility-inclusive-design` | P2 | 3 | 6 |
| 3 | `agp-9-upgrade` | P1 | 2 | 5 |
| 4 | `android-accessibility` | P0 | 1 | 4 |
| 5 | `android-background-work` | P0 | 1 | 4 |
| 6 | `android-benchmark-comparison` | P2 | 3 | 6 |
| 7 | `android-cli` | P1 | 2 | 5 |
| 8 | `android-coil-compose` | P0 | 1 | 4 |
| 9 | `android-data-persistence` | P0 | 1 | 4 |
| 10 | `android-debugging` | P2 | 3 | 6 |
| 11 | `android-e2e-verification` | P1 | 2 | 5 |
| 12 | `android-intent-security` | P0 | 1 | 4 |
| 13 | `android-kotlin-coroutines` | P0 | 1 | 4 |
| 14 | `android-media-files-sharing` | P0 | 1 | 4 |
| 15 | `android-navigation-deeplinks` | P1 | 2 | 5 |
| 16 | `android-performance-observability` | P1 | 2 | 5 |
| 17 | `android-permissions-activity-results` | P2 | 3 | 6 |
| 18 | `android-permissions-security` | P2 | 3 | 6 |
| 19 | `android-profiler` | P0 | 1 | 4 |
| 20 | `android-security-best-practices` | P2 | 3 | 6 |
| 21 | `android-security-hardened` | P0 | 1 | 4 |
| 22 | `android-testing` | P1 | 2 | 5 |
| 23 | `android-ui-states-validation` | P0 | 1 | 4 |
| 24 | `anr-audit-and-fix` | P2 | 3 | 6 |
| 25 | `antislop` | P1 | 2 | 5 |
| 26 | `antislop-code` | P2 | 3 | 6 |
| 27 | `antislop-copywriting` | P2 | 3 | 6 |
| 28 | `antislop-human` | P2 | 3 | 6 |
| 29 | `antislop-layoutmobile` | P1 | 2 | 5 |
| 30 | `antislop-ui` | P2 | 3 | 6 |
| 31 | `api-and-interface-design` | P1 | 2 | 5 |
| 32 | `api-endpoint-creator` | P0 | 1 | 4 |
| 33 | `api-security-hardening` | P1 | 2 | 5 |
| 34 | `cloudflare` | P1 | 2 | 5 |
| 35 | `cloudflare-deploy` | P2 | 3 | 6 |
| 36 | `cloudflare-security-hardening` | P1 | 2 | 5 |
| 37 | `cloudflare-worker-dev` | P0 | 1 | 4 |
| 38 | `cloudflare-workers-ai` | P2 | 3 | 6 |
| 39 | `compose-animations` | P2 | 3 | 6 |
| 40 | `compose-component-design` | P2 | 3 | 6 |
| 41 | `compose-multiplatform-patterns` | P1 | 2 | 5 |
| 42 | `compose-state-and-effects` | P1 | 2 | 5 |
| 43 | `compose-ui-testing-patterns` | P2 | 3 | 6 |
| 44 | `dependency-conflict-resolver` | P1 | 2 | 5 |
| 45 | `design-intelligence` | P1 | 2 | 5 |
| 46 | `design-system` | P1 | 2 | 5 |
| 47 | `design-workflow` | P1 | 2 | 5 |
| 48 | `durable-objects` | P2 | 3 | 6 |
| 49 | `ffmpeg` | P2 | 3 | 6 |
| 50 | `gateway-workers` | P2 | 3 | 6 |
| 51 | `google-mobile-ads-validate` | P2 | 3 | 6 |
| 52 | `gradle-build-performance` | P1 | 2 | 5 |
| 53 | `gradle-kotlin-dsl-doctor` | P1 | 2 | 5 |
| 54 | `identity-and-signing` | P2 | 3 | 6 |
| 55 | `impeccable` | P2 | 3 | 6 |
| 56 | `investigation-mode` | P0 | 1 | 4 |
| 57 | `jetpack-compose-performance` | P2 | 3 | 6 |
| 58 | `kotlin-android-ci` | P0 | 1 | 4 |
| 59 | `kotlin-backend-jpa-entity-mapping` | P2 | 3 | 6 |
| 60 | `kotlin-tooling-immutable-collections-0-5-x-migration` | P2 | 3 | 6 |
| 61 | `litert-runtime` | P2 | 3 | 6 |
| 62 | `media3-inspector-metadata-thumbnails` | P0 | 1 | 4 |
| 63 | `media3-test-utils-robolectric` | P0 | 1 | 4 |
| 64 | `media3-transformer-editing` | P0 | 1 | 4 |
| 65 | `media3-video-effects-lottie-muxer` | P0 | 1 | 4 |
| 66 | `mobile-design` | No change | — | — |
| 67 | `mobile-security-coder` | P1 | 2 | 5 |
| 68 | `observability-and-instrumentation` | P1 | 2 | 5 |
| 69 | `play-store-review` | P2 | 3 | 6 |
| 70 | `privacy-and-declarations` | P2 | 3 | 6 |
| 71 | `r8-analyzer` | P2 | 3 | 6 |
| 72 | `release-pipeline` | P1 | 2 | 5 |
| 73 | `requesting-code-review` | P2 | 3 | 6 |
| 74 | `source-driven-development` | P2 | 3 | 6 |
| 75 | `systematic-debugging` | P2 | 3 | 6 |
| 76 | `ui-visual-composition` | P2 | 3 | 6 |
| 77 | `ux-usability-foundations` | P2 | 3 | 6 |
| 78 | `ux-writing-content-design` | P2 | 3 | 6 |
| 79 | `workers-best-practices` | P2 | 3 | 6 |
| 80 | `workers-development` | P2 | 3 | 6 |
| 81 | `workers-profiling` | P2 | 3 | 6 |
| 82 | `wrangler` | P3 | 4 | 7 |
| 83 | `wrangler-coder` | P0 | 1 | 4 |
| 84 | `writing-plans` | P2 | 3 | 6 |

Plus the cross-skill item **LOCK-1 (`skills-lock.json` completion, P1) in Batch 2 / Stage 5** (plan §7).

**Counts per priority:** P0 = **20** · P1 = **23** · P2 = **39** · P3 = **1** · No change = **1** · **Total = 84.**
**Counts per batch:** Batch 0 (decisions, no skills) · Batch 1 (Stage 4) = **20** · Batch 2 (Stage 5) = **23** + lock item · Batch 3 (Stage 6) = **39** · Batch 4 (Stage 7) = **1** · No batch = **1**.

## 8. Why this order (and what would break if it changed)

- **Shared passes first** (Media3 pin, Hilt, Orbittasks, dead-link): the same defect class appears in 3–7 skills. Fixing it skill-by-skill across batches would produce inconsistent replacement wording and repeated edits to the same files. One pass, one wording, one verification grep.
- **Root skill and CI skill early in Batch 1:** every other skill defers to the root skill, and Batch 2's E2E/release work cites the CI skill. Editing them late would force re-checks of everything that cites them.
- **Decisions before decision-dependent edits:** a skill edited before its decision is recorded either guesses (and must be re-edited) or hides the gap (and re-creates the audit finding). Batch 0 exists so Batch 1 can run in parallel with the P1 decisions instead of waiting for them.
- **Lock completion in Batch 2, not Batch 1:** Batch 1 must stay small and reviewable (it is the correctness batch); the lock depends on no skill edit and no skill edit depends on it, so it can wait one batch — but it must be done before Stage 6/9 catalogue work, which is why it is P1 and not P3.
- **Boundary statements in Batch 3, not earlier:** a boundary statement written before the neighbouring skill's scope decision (e.g. D-KMP, D-HONO) would have to be rewritten. Batch 3 writes both sides together, after the decisions.
- **Cloudflare index last among P2:** an index built on pre-boundary skill scopes would index the wrong boundaries. Standard §4.2 already says the index is a Stage 6 task, not Stage 4.
- **No skill is edited in two batches for the same defect** — except the explicitly listed pulled-forward one-liners (§3.4), which are recorded in both batch reports so the later batch does not repeat them.
