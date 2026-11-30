# 08 — Cross-Skill Regression Audit (Stage 8 consolidation)

**Stage:** 8 — Cross-Skill Integration, Consistency & Regression Audit (consolidated).
**Date:** 2026-11-30 (WIB). **Repository:** `Cukurikik/HariMu`, branch `main`.
**Sources merged:** `AUDIT/_stage8_fragments/A_regression_audit.md` (slice A, 21 skills),
`B_regression_audit.md` (slice B, 21 skills), `C_regression_audit.md` (slice C, 21 skills),
`D_regression_audit.md` (slice D, 21 skills). The four fragment files were the working
papers for this report; they were backed up to `/tmp/stage8_fragments_backup/` and deleted
from the repo after consolidation (see §9).
**Method:** every `SKILL.md` entrypoint re-read in full in its current (post-remediation)
state, plus the supporting files carrying Stage 1 findings; every Stage 1 Critical/High
finding re-checked; every claim in the Stage 4/5/6/7 remediation reports touching these
skills spot-checked (≥3 claimed fixes per skill). No commit/push/merge/branch change was
made. No `app/src/**` file was touched. Trivial repairs applied in this consolidation are
listed in full in §7; everything else stays open and is recorded as such.

## 0. Headline numbers (verified by recount)

| | Count |
|---|---:|
| Skills re-audited | **84 / 84** (83 under `.agents/skills/` + root `./SKILL.md`; `skills-lock.json` holds 84 entries) |
| Stage 1 findings in scope (all slices) | **393** (1 Critical, 68 High, 142 Medium, 125 Low, 57 Informational — `01_FINDINGS_REGISTER.md` totals) |
| Stage 1 Critical/High findings | **69** (1 Critical + 68 High) — **64 fully fixed, 1 fixed-as-scoped, 4 still open** (see §2) |
| Remaining defects found by Stage 8 (all four slices) | **90** (0 Critical, 0 High, **17 Medium, 53 Low, 20 Informational**) |
| Trivial repairs applied in this consolidation (§7) | **52 defect IDs** (7 Medium, 40 Low, 5 Informational) across 44 files |
| Remaining defects after those repairs | **38** (10 Medium, 13 Low, 15 Informational) — of which **1 (L-4) is not a defect at all** (fragment error, §8); **37 genuinely open** |
| Skills with no remaining defect above Low after repairs | **77 / 84** (58 fully clean + 16 Low/Informational-only + 3 Medium-that-is-an-open-decision) |
| Skills with a repairable Medium still open | **7** (see §1) |

**Defect-count reconciliation.** The four fragments' defect rows were recounted from their
"Remaining defects" tables: A 12 Low; B 5 Medium + 17 Low + 4 Informational = 26;
C 3 Medium + 11 Low + 7 Informational = 21; D 9 Medium + 13 Low + 9 Informational = 31.
Totals: 17 Medium, 53 Low, 20 Informational, 90 overall — exactly the expected totals.
(Counting note: in fragments A and B each defect appears twice — once in the per-skill
table and once in the slice "Remaining defects" table — so a naive row grep returns 24
and 52; the true counts are 12 and 26. Fragments C and D list each defect once.)

**One fragment count was wrong and is corrected here.** Slice A's headline says its 110
Stage 1 findings split as "36 Medium, 34 Low, 16 Informational". Recounting slice A's own
per-skill sections gives **38 Medium, 36 Low, 12 Informational** (24 High) — which matches
`01_FINDINGS_REGISTER.md` exactly. The register's split is used everywhere in this report;
the fragment's headline split is superseded.

## 1. Per-skill status — all 84 skills

Status scale: **PASS** = no remaining defect; **PASS (Low)** = only Low/Informational
defects remain; **PASS (decision)** = the only remaining Medium is an open owner/coordinator
decision, not a repairable defect; **ISSUES** = at least one repairable Medium remains.
"Remaining" is the post-repair state (after §7); the fragment verdict is the pre-repair state.

### Slice A (root + `accessibility-inclusive-design` … `android-security-hardened`)

| Skill | Fragment verdict | Defects (Stage 8) | Remaining after repairs |
|---|---|---|---|
| `harimu-android-dev` (root `./SKILL.md`) | PASS | — | PASS |
| `accessibility-inclusive-design` | PASS | — | PASS |
| `agp-9-upgrade` | PASS | — | PASS |
| `android-accessibility` | PASS | — | PASS |
| `android-background-work` | PASS (Low) | A-01 Low | PASS (A-01 repaired) |
| `android-benchmark-comparison` | PASS (Low) | A-05 Low | PASS (A-05 repaired) |
| `android-cli` | PASS | — | PASS |
| `android-coil-compose` | PASS | — | PASS |
| `android-data-persistence` | PASS (Low) | A-02 Low | PASS (A-02 repaired) |
| `android-debugging` | PASS | — | PASS |
| `android-e2e-verification` | PASS (Low) | A-03, A-04 Low | PASS (both repaired) |
| `android-intent-security` | PASS (Low) | A-07 Low | PASS (A-07 repaired) |
| `android-kotlin-coroutines` | PASS (Low) | A-08 Low; A-11 Low (accepted shape, no repair) | PASS (Low): A-11 only |
| `android-media-files-sharing` | PASS (Low) | A-06 Low | PASS (A-06 repaired) |
| `android-navigation-deeplinks` | PASS | — | PASS |
| `android-performance-observability` | PASS | — | PASS |
| `android-permissions-activity-results` | PASS | — | PASS |
| `android-permissions-security` | PASS | — | PASS |
| `android-profiler` | PASS (Low) | A-09 Low; A-12 Low (needs approval) | PASS (Low): A-12 only |
| `android-security-best-practices` | PASS (Low) | A-10 Low (deferred decision) | PASS (Low): A-10 only |
| `android-security-hardened` | PASS | — | PASS |

Slice A subtotal: 21 skills — 18 PASS, 3 PASS (Low) after repairs. Stage 1: 110 findings
(0 Critical, 24 High, 38 Medium, 36 Low, 12 Informational); **all 24 High fixed**.

### Slice B (`android-testing` … `compose-state-and-effects`)

| Skill | Fragment verdict | Defects (Stage 8) | Remaining after repairs |
|---|---|---|---|
| `android-testing` | ISSUES | M-5 Medium; L-2 Low | ISSUES: M-5 (L-2 repaired) |
| `android-ui-states-validation` | PASS | — | PASS |
| `anr-audit-and-fix` | Issues (Low/Info) | L-1 Low; I-1 Info | PASS (Info): I-1 only |
| `antislop-code` | PASS | — | PASS |
| `antislop-copywriting` | PASS | — | PASS |
| `antislop-human` | PASS | — | PASS |
| `antislop-layoutmobile` | Issues (Low) | L-13 Low | PASS (L-13 repaired) |
| `antislop-ui` | PASS | — | PASS |
| `antislop` (core) | Issues (Low) | L-14 Low | PASS (L-14 repaired) |
| `api-and-interface-design` | Issues (Low) | L-6 Low | PASS (L-6 repaired) |
| `api-endpoint-creator` | ISSUES | M-4 Medium; L-7, L-8 Low; I-4 Info | ISSUES: M-4, I-4 (L-7, L-8 repaired) |
| `api-security-hardening` | PASS | — (shared I-3, see §6) | PASS |
| `cloudflare-deploy` | Issues (Low/Info) | L-11, L-12 Low; I-2 Info | PASS (Low/Info): L-12, I-2 (L-11 repaired) |
| `cloudflare-security-hardening` | PASS | — (shared I-3, see §6) | PASS |
| `cloudflare-worker-dev` | ISSUES | M-2, M-3 Medium; L-16 Low | ISSUES: M-2, M-3 (L-16 repaired) |
| `cloudflare-workers-ai` | ISSUES | M-1 Medium; L-15 Low | ISSUES: M-1 (L-15 repaired) |
| `cloudflare` (router) | Issues (Low) | L-9, L-10, L-17 Low; I-2 Info | PASS (Low/Info): L-10, L-17, I-2 (L-9 repaired) |
| `compose-animations` | PASS | — | PASS |
| `compose-component-design` | PASS | — | PASS |
| `compose-multiplatform-patterns` | Issues (Low) | L-5 Low | PASS (L-5 repaired) |
| `compose-state-and-effects` | Issues (Low) | L-3 Low; L-4 Low (invalid — §8) | PASS (Low): L-3 only |

Slice B subtotal: 21 skills — 13 PASS, 4 PASS (Low/Info), 4 ISSUES after repairs.
Stage 1: 92 findings (1 Critical, 19 High, 39 Medium, 28 Low, 5 Informational);
**16 of 20 Critical/High fixed, 4 still open** (see §2).

### Slice C (`compose-ui-testing-patterns` … `media3-test-utils-robolectric`)

| Skill | Fragment verdict | Defects (Stage 8) | Remaining after repairs |
|---|---|---|---|
| `compose-ui-testing-patterns` | PASS | — | PASS |
| `dependency-conflict-resolver` | Issues (Low/Info) | C8-09 Low; C8-21 Info | PASS (both repaired) |
| `design-intelligence` | PASS | — | PASS |
| `design-system` | Issues (Low/Info) | C8-04, C8-12 Low; C8-16 Info | PASS (Low/Info): all 3 open |
| `design-workflow` | Issues (Low) | C8-10 Low | PASS (C8-10 repaired) |
| `durable-objects` | Issues (Low/Info) | C8-05 Low; C8-15, C8-21 Info | PASS (Low/Info): C8-05, C8-15 (C8-21 repaired) |
| `ffmpeg` | PASS | C8-17 Info (mitigated, no repair) | PASS (Info): C8-17 |
| `gateway-workers` | PASS | (C8-21 shared; repaired) | PASS |
| `google-mobile-ads-validate` | PASS | C8-18 Info (mitigated, no repair) | PASS (Info): C8-18 |
| `gradle-build-performance` | PASS | — | PASS |
| `gradle-kotlin-dsl-doctor` | Issues (Low/Info) | C8-13 Low; C8-21 Info | PASS (both repaired) |
| `identity-and-signing` | PASS | — | PASS |
| `impeccable` | Issues (Medium) | C8-03 Medium (D-IMPEC) | ISSUES: C8-03 |
| `investigation-mode` | Issues (Info) | C8-14, C8-21 Info | PASS (both repaired) |
| `jetpack-compose-performance` | Issues (Low) | C8-19 Low | PASS (C8-19 repaired) |
| `kotlin-android-ci` | Issues (Low/Info) | C8-06, C8-07 Low; C8-20, C8-21 Info | PASS (Low/Info): C8-07, C8-20 (C8-06, C8-21 repaired) |
| `kotlin-backend-jpa-entity-mapping` | PASS | — | PASS |
| `kotlin-tooling-immutable-collections-0-5-x-migration` | Issues (Medium) | C8-01 Medium | PASS (C8-01 repaired) |
| `litert-runtime` | Issues (Low) | C8-08 Low | PASS (C8-08 repaired; see new item N-1, §8) |
| `media3-inspector-metadata-thumbnails` | Issues (Medium/Low) | C8-02 Medium; C8-11 Low | ISSUES: C8-02 (C8-11 repaired) |
| `media3-test-utils-robolectric` | Issues (Medium) | C8-02 Medium | ISSUES: C8-02 |

Slice C subtotal: 21 skills — 13 PASS, 5 PASS (Low/Info), 3 ISSUES after repairs.
Stage 1: 91 findings (0 Critical, 14 High, 33 Medium, 25 Low, 19 Informational);
**13 of 14 High fixed, 1 fixed-as-scoped** (design-system finding 1 — scope-labelled rather
than vendored/deleted, per the P1 batch-lead decision in P1 §6.1; the safety goal is met).

### Slice D (`media3-transformer-editing` … `writing-plans`)

| Skill | Fragment verdict | Defects (Stage 8) | Remaining after repairs |
|---|---|---|---|
| `media3-transformer-editing` | PASS (decision) | D8-01 Medium (spine decision); D8-30 Info | PASS (decision): D8-01, D8-30 |
| `media3-video-effects-lottie-muxer` | PASS (decision) | D8-02 Medium (spine decision); D8-30 Info | PASS (decision): D8-02, D8-30 |
| `mobile-design` | PASS (Low/Info) | D8-03, D8-04, D8-05, D8-06 Low; D8-07 Info | PASS (all 5 repaired) |
| `mobile-security-coder` | PASS (decision) | D8-08 Medium (boundary decision) | PASS (decision): D8-08 |
| `observability-and-instrumentation` | PASS (Low/Info) | D8-09, D8-10 Low; D8-24, D8-25 Info | PASS (Info): D8-24, D8-25 (D8-09, D8-10 repaired) |
| `play-store-review` | PASS | — | PASS |
| `privacy-and-declarations` | PASS | — | PASS |
| `r8-analyzer` | ISSUES | D8-11 Medium | PASS (D8-11 repaired) |
| `release-pipeline` | ISSUES | D8-12 Medium; D8-13, D8-14 Low; D8-26 Info | PASS (Info): D8-26 (D8-12, D8-13, D8-14 repaired) |
| `requesting-code-review` | PASS | — | PASS |
| `source-driven-development` | PASS (Low) | D8-15 Low | PASS (D8-15 repaired) |
| `systematic-debugging` | ISSUES | D8-16 Medium; D8-17 Low | PASS (both repaired) |
| `ui-visual-composition` | PASS | D8-18 Info (see §8 correction) | PASS |
| `ux-usability-foundations` | PASS | D8-18 Info | PASS (D8-18 repaired) |
| `ux-writing-content-design` | PASS | D8-18 Info | PASS (D8-18 repaired) |
| `workers-best-practices` | PASS (Low) | D8-19, D8-20 Low; D8-31 Info (optional) | PASS (Info): D8-31 only |
| `workers-development` | PASS | — (shared D8-31) | PASS |
| `workers-profiling` | PASS | — (shared D8-31) | PASS |
| `wrangler-coder` | ISSUES | D8-21, D8-22 Medium; D8-23 Low; D8-27 Info | PASS (Low/Info): D8-23, D8-27 (D8-21, D8-22 repaired) |
| `wrangler` | PASS | D8-28 Info | PASS (D8-28 repaired) |
| `writing-plans` | ISSUES | D8-29 Medium | PASS (D8-29 repaired) |

Slice D subtotal: 21 skills — 14 PASS, 4 PASS (Low/Info), 3 PASS (decision), 0 ISSUES
after repairs. (Counting note: the D fragment's summary says "13 PASS / 8 issues found"
because it counts the 3 decision-Medium skills as "issues found" — 8 skills have a
remaining Medium of any kind. By the fragment's own verdict scale — PASS = no remaining
*repairable* defect above Low — the split is 16 PASS / 5 issues found pre-repair, and
0 repairable Mediums remain post-repair.)
Stage 1: 100 findings (0 Critical, 11 High, 32 Medium, 36 Low, 21 Informational);
**all 11 High fixed as text edits** (D-24 and D-46 adoptions remain open owner decisions,
recorded as D8-24 / D8-26); 27 of 32 Medium fixed, 5 still open (D-04, D-10, D-20,
D-88-references remainder, D-89 — the last two are now D8-21/D8-22, repaired in this
consolidation); 32 of 36 Low fixed, 4 still open (D-12 residual, D-13, D-14, D-90 —
the first three are now D8-03/D8-04/D8-05, repaired; D-90 is D8-23, still open);
17 of 21 Informational fixed / verified no-change, 3 still open (D-16, D-92, D-96 —
now D8-07, D8-27, D8-28; D8-07 repaired as a verification note, D8-28 repaired as a
metadata touch, D8-27 still open).

## 2. Stage 1 Critical/High disposition (all 69)

Stage 1 found 1 Critical + 68 High across the 84 skills (`01_FINDINGS_REGISTER.md`).
No Stage 1 Critical/High finding that had been fixed regressed in any slice.

| Slice | Critical/High | Fixed | Fixed-as-scoped | Still open |
|---|---:|---:|---:|---:|
| A | 24 High | 24 | 0 | 0 |
| B | 1 Critical + 19 High | 16 | 0 | 4 |
| C | 14 High | 13 | 1 (design-system finding 1) | 0 |
| D | 11 High | 11 (as text edits) | 0 | 0 |
| **Total** | **69** | **64** | **1** | **4** |

**The 4 still-open Critical/High findings (all slice B):**

| Finding | Status | Evidence |
|---|---|---|
| `api-endpoint-creator` finding 1 [Critical] — Micronaut/PostgreSQL/Exposed/Arrow stack for a repo with no such backend | **Mitigated by quarantine, NOT resolved.** The retire-vs-full-rewrite decision (D-API) is still deferred with no owner decision. | Quarantine banner verified present and accurate on `SKILL.md` (:~8–20) and all three supporting files (`examples.md`, `error-handling-guide.md`, `testing-patterns.md` headers). Content preserved intact inside the quarantine, as Stage 1 required. |
| `cloudflare-worker-dev` finding 5 [High] — `metadata.pairs-with` names 4 nonexistent skills | **Still open** (M-2). Assigned to the P2 batch by Stage 4 §7.3; never executed (see §3). | `SKILL.md:16–27` still names `devops-automator`, `caching-strategies`, `modern-auth-2026`, `api-architect`. |
| `cloudflare-worker-dev` finding 6 [High] — CORS template defaults to `'*'` | **Still open** (M-3). Needs a decision against real gateway behaviour. | `SKILL.md` CORS template still defaults to `'Access-Control-Allow-Origin': '*'` with no gateway-context note. Stage 4's own caveat: the gateway itself defaults `ALLOWED_ORIGIN` to `*` (`backend/ai-gateway/src/index.ts:30–32, 105`), safe only because all data endpoints require Bearer tokens and the gateway sets no cookies. |
| `cloudflare` finding 3 [High] — "Choose the CLI" defaults to `cf` | **Still open** (L-9, downgraded to Low in Stage 8). | `SKILL.md` "Choose the CLI" defaults new projects to `cf` with no in-repo verification that `cf` is installed/available. The "if installed" qualifier was added in this consolidation (§7), but the underlying availability question is still open. |

**Fixed-as-scoped:** `design-system` finding 1 [High] (missing slide source-of-truth files)
was fixed by scope-labelling rather than vendoring/deleting, per the P1 batch-lead decision
recorded in P1 §6.1 — the section is kept as reference-only with an "optional / external
to HariMu" scope header. The safety goal (the workflow cannot run as written until files
are supplied) is met; counted as fixed-as-scoped, not as an open defect.

**High findings fixed as text edits with the adoption still open as a decision (slice D):**
`observability-and-instrumentation` D-24 (Crashlytics/Timber/Macrobenchmark labelled
"not configured / adoption required" — adoption itself undecided, D8-24) and
`release-pipeline` D-46 (kill-switch host undecided, D8-26). Both are counted fixed
because the skill text is now true; the open item is the adoption decision, not the skill.

**Other Stage 1 severities (for completeness):** Medium 142 (slice A 38, B 39, C 33,
D 32); Low 125 (36/28/25/36); Informational 57 (12/5/19/21). Slice D's own accounting:
27 of 32 Medium fixed, 5 still open (D-04, D-10, D-20, D-88-references remainder, D-89 —
the last two are D8-21/D8-22, repaired in this consolidation); 32 of 36 Low fixed;
17 of 21 Informational fixed / verified no-change. Slice-by-slice Medium/Low/Informational
disposition beyond what the fragments state was not re-derived in this consolidation;
the fragments' per-skill sections are the record.

## 3. Remediation-claim spot-checks (Stage 4/5/6/7 reports)

Every slice spot-checked ≥3 claimed fixes per skill by reading the current file.
**Result: all spot-checked claims held, except the corrections below.** The corrections
are recorded here (and in the affected skills where a repair was in scope); the Stage 6
report itself was not rewritten — this section is the correction record.

### 3.1 Report claims corrected in Stage 8

| # | Report claim | Verdict | Defect | Status after consolidation |
|---|---|---|---|---|
| R-1 | Stage 6: "all decision-tree leaves now name `references/<product>/README.md` explicitly" (`cloudflare-deploy`) | **False** — 4 lines still used bare directory names (`d1/`/`hyperdrive/`, `durable-objects/`, `realtimekit/`/`realtime-sfu/`, `waf/`). | L-11 (Low) | **Repaired** (§7). Stage 6 claim corrected by this section. |
| R-2 | Stage 6: "Hono removed throughout" (`cloudflare-workers-ai`) | **False for `references/best-practices.md`** — still contains Hono examples (`app.use`/`app.post`/`app.onError`/`app.get` with `c.req`/`c.env`/`c.json`; `app` undefined, no Hono import in the file). `SKILL.md`, all 5 templates, and `README.md` are clean. | M-1 (Medium) | **Still open** — file rewrite, needs approval (see §5). |
| R-3 | Stage 4 §7.3: `cloudflare-worker-dev` findings 5/6/7 assigned to the P2 batch (Stage 6) | **Never executed** — Stage 6 has no per-skill section for `cloudflare-worker-dev` (only router/pointer mentions), and all three defects were still present in the file. Plan-execution gap, not a new finding. | M-2, M-3, L-16 | L-16 **repaired** (§7); M-2, M-3 **still open** (see §5). |
| R-4 | P2 §1.25 on `kotlin-tooling-immutable-collections-0-5-x-migration`: "the build is `./gradlew`, per `.github/workflows/android-ci.yml` and `android-unit-tests.yml`" + "no root `README.md`" | **Inaccurate** — both workflows use bare `gradle` (unit-tests workflow line 43: `run: gradle testDebugUnitTest`; `android-ci.yml:36` comment states the repo has no gradlew/wrapper); root `README.md` exists. | C8-01 (Medium) | **Skill repaired** (§7). The P2 §1.25 text itself was not edited; this section is the correction record. |
| R-5 | Stage 6 (§1.32/§1.39): "`./gradlew testDebugUnitTest` (the task CI uses)" | **Wrong** — CI uses bare `gradle` (`android-unit-tests.yml:43`). The same error was copied into three skills. | D8-11, D8-16, D8-29 (Medium) | **All three skills repaired** (§7). |
| R-6 | Stage 5 D-49 note: "`android-ci.yml` does not generate the debug keystore" | **Accurate at HEAD `2c45e90`, stale against the current working tree** — the current `android-ci.yml` (uncommitted concurrent CI iter-18/19 work) generates it in both jobs (`:55`, `:145`). | D8-12 (Medium) | **Skill reworded to the current truth** (§7); re-check whenever the workflow changes. |
| R-7 | Stage 1 register, D-58 evidence: names Hilt/Retrofit as libraries this repo uses | **False** — the repo uses neither (verified by grep); DI is a hand-written `AppContainer`. | D8-15 (Low) | **Skill corrected** (§7; Stage 6 §7 already recorded the audit correction). |
| R-8 | Stage 1 audit, `mobile-security-coder`: "12 permissions" | **Wrong** — the manifest has 8 `uses-permission` entries (Stage 5 corrected it to 8; re-verified in Stage 8). | — (no defect) | No repair needed. |

### 3.2 Report claims verified accurate (sample — the fragments cite ≥3 per skill)

- **Slice A:** all spot-checked P0/P1/P2 claims held, except the three partial/inconsistent
  applications now filed as A-05, A-06, A-07 (all repaired in §7). Examples verified:
  root-skill §1 counts / §3 Dipakai-Kandidat split / §2.5 local-verification rule;
  `android-coil-compose` script deletion + test-target re-pointing; `android-profiler`
  orchestrator rewrite + `v59.1` pinning + exec bit; `android-security-hardened` Guides
  section + dependency correction + SDK-36 scoping + workflow.
- **Slice B:** all other spot-checked claims verified accurate, including the
  `api-endpoint-creator` quarantine banner on all 4 files, `cloudflare-deploy`
  INDEX.md 307/307 links resolving and 307/307 files listed with 60/60 Product Index
  README links resolving, the Cloudflare router naming all 12 skills with a pointer line
  in each of the 11 others (verified by grep), and the Stage 4 §7.4 pulled-forward
  one-liners for slice-B skills (all verified fixed).
- **Slice C:** all other checked claims accurate, including the reports' honest "not done /
  deferred" statements (design-system pytest, media3 workflows, D-IMPEC,
  `kotlin-android-ci` finding 5). Media3 pins verified: both slice media3 skills pin
  `1.6.1` (frontmatter + rule), matching `gradle/libs.versions.toml:13`; **zero
  occurrences of `1.10.1` remain anywhere in the slice**; the 1.9.0/1.10.0 version-gate
  claims were verified against upstream release notes (one sub-error: C8-11, repaired).
- **Slice D:** spot-checks passed for the Media3 pin corrections, the Lottie scope note,
  `mobile-security-coder`'s 8-permission correction, observability's setup precondition,
  `play-store-review`'s API-36 rewrite, privacy's scanner fix (`node --check` passes),
  `r8-analyzer`'s `--rerun-tasks` fix, the D-PLANS decision applied identically in both
  `writing-plans` and `requesting-code-review`, `systematic-debugging`'s provenance labels
  and executable `find-polluter.sh`, the three UX skills' Compose mapping tables and
  orphan-bullet fixes, `workers-best-practices`' anchor/heading fix, and `wrangler`'s
  D-94 correction (lockfile 4.168.0 verified). External facts re-verified by web search
  in slice D: `wrangler deploy --name` exists (D-91 closed by verification, no edit
  needed); Local Explorer works under `wrangler dev` (Wrangler 4.118.0+; lockfile installs
  4.168.0).

## 4. The 18 Stage 8 checks — consolidated verdicts

| # | Check | A | B | C | D | Consolidated |
|---|---|---|---|---|---|---|
| 1 | Discoverable (entrypoint + frontmatter + H1) | PASS | PASS | PASS | PASS | **PASS** |
| 2 | No entrypoint deleted / orphaned | PASS | PASS | PASS | PASS | **PASS** — one untracked `__pycache__` in `design-system/scripts/` (C8-12, open); the only deliberate deletion in the slices (`android-coil-compose/scripts/run_examples.sh`) was a documented P0 deletion, not an entrypoint. |
| 3 | Metadata conforms to verified conventions | PASS except A-06, A-12 | PASS with notes | PASS with note | Mostly PASS | **PARTIAL** — A-06 repaired; A-12, D8-19/D8-20/D8-23/D8-28: D8-20, D8-28 repaired; A-12, D8-23 open. 8 slice-C skills now carry `last-reviewed` (C8-21 repaired). |
| 4 | Paths / references work | PASS (70-file sweep: 0 broken) | Mostly PASS | PASS | FAIL | **PARTIAL** — L-12 (3 broken links in vendored dumps) open; D8-11/D8-16/D8-29/D8-21/D8-22 repaired. |
| 5 | Cross-skill links resolve | PASS | PASS | PASS | PASS (mostly) | **PASS** — see `08_CONFLICTS_DUPLICATION_AND_LINK_CHECK.md`. |
| 6 | Handoffs logical and non-circular | PASS except A-05 | FAIL (M-5, L-3) | PASS | Mostly PASS | **PARTIAL** — A-05 repaired; M-5, L-3 open; no circular handoff found in any slice. |
| 7 | No contradictory instructions remain | PASS except A-05, A-07 | FAIL (L-3, L-6) | FAIL (C8-01, C8-06, C8-11) | FAIL (D8-09, D8-12, D8-13, D8-15) | **PARTIAL, mostly repaired** — repaired: A-05, A-07, L-6, C8-01, C8-06, C8-11, D8-09, D8-12, D8-13, D8-15. Still open: L-3. |
| 8 | No unnecessary duplication introduced | PASS | PASS with note | PASS | PASS | **PASS** — no remediation-introduced duplication in any slice. Pre-existing/deliberate duplication is listed in the companion file. |
| 9 | No important content lost vs Stage 1 "preserve" items | PASS | PASS | PASS | PASS | **PASS** — every Stage 1 preserve note spot-checked still exists. |
| 10 | No unavailable tools / capabilities claimed | PASS | Mostly PASS | PASS | PASS | **PARTIAL** — L-2, L-16 repaired; L-9 qualifier added; D-24 adoption still undecided (D8-24). |
| 11 | Examples / commands plausible and verified | PASS except A-01–A-04 | Mostly PASS | MOSTLY PASS | FAIL | **PARTIAL, mostly repaired** — repaired: A-01–A-04, L-15, L-16, C8-08, C8-11, D8-11, D8-16, D8-21, D8-22, D8-29. Still open: L-12 (vendored dumps), C8-15 (URLs not individually fetched). |
| 12 | Invocation, boundaries, workflow, output, validation, stop criteria | PASS except A-11, A-12 | PASS | PARTIAL | FAIL | **PARTIAL** — C8-02 (Media3 spine), D8-01/D8-02 (same spine), D8-19 repaired, D8-24/D8-25/D8-26 open decisions, C8-20 (new content, open). A-11 recorded, no repair. |
| 13 | No new skill created, count still 84 | PASS | PASS | PASS | PASS | **PASS** — 83 directories + root `SKILL.md` = 84; `skills-lock.json` holds 84 entries. |
| 14 | Repo-specific instructions consistent | PASS except A-08 | PASS with notes | FAIL (C8-01) | FAIL | **PARTIAL, mostly repaired** — repaired: A-08, C8-01, D8-12, D8-13, D8-15, D8-17. L-4 was a fragment error, not a skill defect (§8). |
| 15 | No instructions to modify app behaviour outside skill scope | PASS | PASS | PASS | PASS | **PASS** |
| 16 | Security / privacy proportionate and clear | PASS | PASS | PARTIAL | PASS | **PARTIAL** — D-IMPEC (C8-03) still undecided; the skill gates Step 1 until decided (safe posture). |
| 17 | Maintainable and appropriately split | PASS except A-09, A-10 | PASS | PASS with note | PASS | **PASS with notes** — A-09 repaired; A-10 open (decision); C8-04 (design-system scripts non-executable + pytest unrunnable) open. |
| 18 | Existing skill-system compatibility preserved | PASS | PASS | PASS | PASS | **PASS** |

## 5. Remaining defects after repairs (38 rows)

Status: **Open** = still present after this consolidation. **Invalid** = the fragment's
defect does not exist (see §8). Severity / Confidence are the fragments' ratings.
Suggested actions are the fragments' own, except where this consolidation verified a
different fix.

| ID | Skill(s) | Sev. | Conf. | Defect + evidence | Suggested action |
|---|---|---|---|---|---|
| M-1 | `cloudflare-workers-ai` | Medium | High | `references/best-practices.md` still contains Hono examples (`app.use`/`app.post`/`app.onError`/`app.get` with `c.req`/`c.env`/`c.json`; `app` undefined, no Hono import): :156, :225–227, :317–320, :370–374, :402. SKILL.md, templates, README are clean. Stage 6 "Hono removed throughout" claim is false for this file. | Rewrite the file's examples to plain-Worker style (same treatment the rest of the skill received). Needs approval — file rewrite, beyond one-liners. |
| M-2 | `cloudflare-worker-dev` | Medium | High | Finding 5 still open: frontmatter `metadata.pairs-with` still names 4 nonexistent skills — `devops-automator`, `caching-strategies`, `modern-auth-2026`, `api-architect` (`SKILL.md:16–27`). Assigned to P2, never executed. | Remove the 4 dead entries (or replace with installed equivalents). Needs approval — explicitly deferred twice. |
| M-3 | `cloudflare-worker-dev` | Medium | High | Finding 6 still open: CORS template still defaults to `'Access-Control-Allow-Origin': '*'` ("Or specific origin") with no gateway-context note. Gateway itself defaults `ALLOWED_ORIGIN` to `*` (`src/index.ts:30–32, 105`), safe only because Bearer-only/no-cookies. | Add the gateway-context justification (Bearer-only, no cookies) or default the template to a specific origin. Needs approval — decision against real gateway behaviour. |
| M-4 | `api-endpoint-creator` | Medium | High | Frontmatter description still presents the quarantined skill as active ("Creates RPC-style endpoint… Use when creating new API endpoints") with no quarantine signal; "When to Use" likewise lists triggers as if active. The description is the trigger text a loader reads first; the banner is only reached after loading. | Prefix the description with QUARANTINED / do-not-use. Needs approval — touches quarantined skill's metadata. |
| M-5 | `android-testing` | Medium | High | Focus row routes to `jetpack-compose-performance` "for focus/keyboard guidance", but that skill contains no focus-navigation content (`SKILL.md:79`). | Inline the guidance as `compose-state-and-effects` did, or drop the pointer. In-scope in the fragment, but the choice between inlining new content and dropping the pointer is a judgement call — left open by this consolidation; needs a coordinator call. |
| C8-02 | `media3-inspector-metadata-thumbnails`; `media3-test-utils-robolectric` | Medium | High | Both skills still rules-only with no workflow and (test-utils) no example test: Stage 1 findings C-media3-inspector-3 and C-media3-test-utils-3. P0 deferred to Stage 6; no Stage 6 batch covered them; P2 §4.3 records the shared workflow/verification spine as an open decision for Stage 8 with no decision taken. (Also D8-01/D8-02 — same spine, see below.) | Decide: (a) keep the four media3 checklists separate, (b) add a shared workflow/verification spine, or (c) record why not — then add the per-skill minimal workflow. Needs a decision before editing. |
| C8-03 | `impeccable` | Medium | High | D-IMPEC still undecided: no owner decision on first-run download-and-execute of the engine binary (0.1.31, SHA-256-verified per `scripts/engine-checksums.txt` — verification confirmed in the launcher). Step 1 is gated and `scripts/bin/` still does not exist; no binary downloaded/vendored/executed. | Owner answers the D-IMPEC question (approve SHA-256-verified download-and-execute, or vendor/pin the engine offline); then ungate or vendor accordingly. |
| D8-01 | `media3-transformer-editing` | Medium | High | No workflow (D-04, Stage 1): 58-line rules checklist; no ordered steps, no trim-vs-transcode decision rule, no export verification, no failure recovery beyond "don't leave partial files". Same spine decision as C8-02. | Add the minimal ordered workflow from the D-04 recommendation, or adopt the shared Media3 spine — only after the spine decision is taken. |
| D8-02 | `media3-video-effects-lottie-muxer` | Medium | High | No workflow (D-10, Stage 1): no effect-selection decision rule, no pipeline build/validate steps, no preview-vs-export validation step. Same spine decision as C8-02. | Same as D8-01 — same spine decision covers both skills. |
| D8-08 | `mobile-security-coder` | Medium | High | Boundary still one-sided (D-20, Stage 1): this skill states the working split (implementation vs audit), but `grep -rn "mobile-security-coder"` over `android-intent-security/`, `android-permissions-security/`, `android-security-best-practices/`, `android-security-hardened/` returns nothing; no reciprocal line names it as the implementation owner. | Write the reciprocal boundary line in the audit skills, or decide the merge (Stage 3 decision, deferred through Stages 5–6). Needs approval — boundary/merge decision. |
| A-10 | `android-security-best-practices` | Low | Medium | No boundary line vs `android-permissions-security` / `android-intent-security` in either direction. P2 §7 records this as "Not written — no plan-assigned pair; needs a security-cluster consolidation" (future stage). | Decide the security-cluster boundary wording in a future stage (owner decision); do not invent it unilaterally. |
| A-11 | `android-kotlin-coroutines` | Low | Medium | No validation/stop section (pattern catalogue shape); check 12 partially unmet, but consistent with its reference shape and not flagged in Stage 1. | None — accepted shape; recorded only. |
| A-12 | `android-profiler` | Low | Medium | Entry description is a paragraph-long "Use when:" list, cited as the hard-to-match anti-pattern in metadata guide §3.2 (proposal-level rule, not a verified-convention breach). | Shorten to 1–3 trigger-first sentences. Needs approval (trigger-text rewrite). |
| L-3 | `compose-state-and-effects` | Low | High | Step 7 routes `@ReadOnlyComposable` contract questions to `jetpack-compose-performance`, which contains no `@ReadOnlyComposable` content (grep: 0 hits, 2026-11-30). Contradicts `compose-component-design`'s `references/modifier-layout.md` ("Do not route @ReadOnlyComposable questions there; answer from the Compose API itself"). | Inline the contract guidance (as the focus guidance was inlined) or retarget to the Compose API itself, matching `modifier-layout.md`. In-scope in the fragment, but the choice between inlining and retargeting is a judgement call — left open by this consolidation. |
| L-4 | `compose-state-and-effects` | Low | High | **INVALID — not a defect.** The fragment claims Step 4 cites `app/build.gradle.kts:146`/`:150` while the actual lines are `:160`/`:164`. Re-verified in this consolidation: `libs.androidx.ui.tooling.preview` is at `:146` and `libs.androidx.ui.tooling` at `:150` — the skill's citations are correct; `:160–164` are Media3 lines. No repair made; applying the fragment's fix would have introduced an error. | None. Do not re-flag. |
| L-10 | `cloudflare` | Low | Medium | Several product-table rows still name not-installed skills inline without a qualifier (`cf-cli`, `cloudflare-app-bootstrap`, `frameworks-on-cloudflare`, `agents-sdk`, `sandbox-*`, `artifacts`, `basin`, `k2`, `flagship`, `turnstile-spin`, `cloudflare-email-service`, `web-perf`), relying on the annotation block ~60 lines above. | Add "(not installed)" qualifiers inline, or move the annotation to the table header. Multi-row table edit — left open by this consolidation (not a one-line fix). |
| L-12 | `cloudflare-deploy` | Low | High | 3 broken cross-links inside the vendored `references/` dumps: `durable-objects/README.md` → `../websockets/README.md`; `tunnel/README.md` → `../access/` and `../warp/` (no such directories under `references/`). Pre-existing vendored-doc rot, not introduced by remediation; retrieval is via INDEX.md/SKILL.md so impact is low. | Fix the targets or drop the links. Left open — the fragment itself flags the decision ("dumps are upstream docs, not HariMu-authored — decide whether dumps are edited at all"). |
| L-17 | `cloudflare` | Low | Medium | The 129-file `references/` dump has no INDEX.md (unlike `cloudflare-deploy`'s 307-file dump, which has one). The router prose states a retrieval rule, so this is a navigation gap, not a broken link. | Generate an INDEX.md mirroring `cloudflare-deploy`'s. Not a one-line fix — left open. |
| C8-04 | `design-system` | Low | High | Stage 1 finding 4 still open: all 11 scripts non-executable (`-rw-rw----`, verified); pytest suite still unrunnable (`python3 -c "import pytest"` → `ModuleNotFoundError` in this environment). P1 explicitly did not do it. | Set executable bits where scripts are meant to run directly (or record that `node`/`python` invocation is the convention); record the pytest dependency or vendor a runner. Needs approval (touches script modes + test setup). |
| C8-05 | `durable-objects` | Low | High | Stage 1 finding 2 remainder: `references/skill-feedback.md` is duplicated with `gateway-workers/references/skill-feedback.md` (same feedback flow, only the skill name differs). P2 §1.17 deferred it. | Coordinator decides one shared location for the feedback template; both skills link it. |
| C8-07 | `kotlin-android-ci` | Low | High | §4 signing example uses `KEYSTORE_FILE`/`KEYSTORE_PASSWORD`/`KEY_ALIAS` env names and `register("release")`, while the repo uses `HARIMU_KEYSTORE_*` and `releaseConfig` (`app/build.gradle.kts:39–86`). Mitigated by the correction note directly below the example, but the example is copy-pasteable-wrong for this repo. | Rewrite the §4 example to the repo's `HARIMU_KEYSTORE_*` names and `releaseConfig`. Multi-line example rewrite — left open by this consolidation (not a one-line fix). |
| C8-12 | `design-system` | Low | High | Untracked build artifact inside the skill directory: `scripts/__pycache__/` (present in the working tree, not in git). Generated by a prior Python run of the skill's scripts. | Remove the directory and/or add `__pycache__/` to the repo ignore rules. Needs approval (deletes untracked files). |
| D8-23 | `wrangler-coder` | Low | High | Space-separated `allowed-tools` (D-90): frontmatter still reads `allowed-tools: Read Write Edit Grep Glob Bash` — the third distinct spelling in the repo; which spelling a loader honours is unverified repo-wide. | Normalise only when the repo-wide convention is settled (Stage 5 recorded it as a coordinator decision); do not normalise this skill alone. |
| I-1 | `anr-audit-and-fix` | Informational | Medium | Finding 6 still open: Sync Barrier Leak mechanism stated as fact with no AOSP verification. Stage 6 §7 explicitly carried it to Stage 8. | Verify against AOSP source (or reword as an unproven candidate per the guide's own dismissal discipline). Needs approval (research). |
| I-2 | `cloudflare-deploy` + `cloudflare` | Informational | High | Stub-library overlap (finding 5 in both skills) still open; deferred to Stage 8/taxonomy, no taxonomy decision recorded. | Taxonomy decision: merge, split, or keep as-is. |
| I-3 | `api-security-hardening` + `cloudflare-security-hardening` | Informational | High | Near-identical Worker-native section shared in both files (deliberate per Order §4 item 3) — two copies to maintain if gateway facts change. | Decide a canonical home and cross-link the other. |
| I-4 | `api-endpoint-creator` | Informational | Low | Frontmatter uses `allowed_tools:` (underscore) vs `allowed-tools:` elsewhere; which spelling the loader honours is unverified repo-wide. | Verify loader behaviour; normalise the spelling. Needs approval. |
| C8-15 | `durable-objects` | Informational | Medium | Stage 1 finding 3 only partly closed: the retrieval table's docs index URL was fetched live in this pass (resolves, crawled 2026-11-30); the other four table URLs and the `references/rules.md` URLs were not individually fetched. | Fetch each retrieval URL once in a follow-up pass (or accept canonical `developers.cloudflare.com` paths as stable). Verification-only; no skill edit needed unless a URL fails. |
| C8-16 | `design-system` | Informational | Medium | "Primary Agents: ui-ux-designer, frontend-developer" names agent roles that do not exist as skills or agents in this repo (pre-existing text, not flagged in Stage 1). | Clarify as role labels, not routable agents, or drop the line. Needs approval per the fragment. |
| C8-17 | `ffmpeg` | Informational | High | Platform-limits table values (Twitter/X 140s, Instagram Reels 90s) are stale against current platform limits, but the skill now carries an explicit "verify before publishing (last reviewed 2026-11-30)" note, so the risk is mitigated. | Re-verify the table against current platform limits at the next review date; no edit needed now. |
| C8-18 | `google-mobile-ads-validate` | Informational | High | The `GOOGLE_SKADNETWORK_IDS` set itself was not re-fetched against Google's current list (P2 §1.20 states this); the dated "Last reviewed: 2026-11-30" note + re-check step mitigate it. | Re-fetch Google's current SKAdNetwork list and refresh the set before relying on a pass. Verification-only. |
| C8-20 | `kotlin-android-ci` | Informational | High | Stage 1 finding 5 still open: no failure-recovery/troubleshooting section (cache poisoning, cancelled runs, emulator boot failure). P0 explicitly deferred it as new content. | Add a short troubleshooting table in a later batch. New content; needs approval/scheduling. |
| D8-24 | `observability-and-instrumentation` | Informational | High | Adoption still undecided (D-24): Crashlytics + Timber + Macrobenchmark are correctly labelled "not configured / adoption required", but no adoption decision exists; Steps 1/3/4 remain un-runnable until one is taken. | Owner decision: adopt the tooling (new dependencies + plugin + CI wiring) or retarget the skill at existing tooling. |
| D8-25 | `observability-and-instrumentation` | Informational | High | `docs/runbooks/` still does not exist (D-26): the skill honestly says the step cannot be completed until the directory is created with the first runbook. | Owner decision: create `docs/runbooks/` (with index/README) or retarget runbooks to an existing docs location. |
| D8-26 | `release-pipeline` | Informational | High | Kill-switch host still undecided (D-46): §6 is correctly scoped as a design, not a procedure; the host choice (Worker + KV `config:android` vs static JSON on CDN/R2) and the app wiring are still open. | Owner decision: pick a host and wire the app to read it. |
| D8-27 | `wrangler-coder` / `wrangler` | Informational | High | Merge decision still open (D-92): boundary lines on both sides agree (retrieval-first vs worked-example library) and both link the `cloudflare` router; whether to merge the example library into the retrieval-first skill is undecided (Stage 3 decision). | Owner/coordinator decision: keep both with the agreed boundary, or merge. Do not merge on name similarity alone. |
| D8-30 | `media3-transformer-editing` / `media3-video-effects-lottie-muxer` | Informational | High | Media3 spine decision still open (Stage 6 §4.3): options (a) keep the four media3 checklists separate, (b) add a shared workflow/verification spine, (c) record why not. No outcome exists in any stage. D8-01/D8-02 are the concrete defects it blocks. | Stage 8 / media3-owning group decision. |
| D8-31 | `workers-best-practices` / `workers-development` / `workers-profiling` / `wrangler` / `wrangler-coder` | Informational | High | Two wordings for the same Cloudflare selection pointer (Stage 6 §0 note, still true): the three `workers-*` skills' plain line vs the blockquote in `wrangler` / `wrangler-coder`. Both point at the same router section; the claim is true either way. | Harmonise into one wording if desired (trivial follow-up, churns 5 files). Left open as optional cosmetic churn. |

## 6. Most serious remaining defects

1. **M-1** — `cloudflare-workers-ai` `references/best-practices.md` still contains Hono
   examples (wrong framework, `app` undefined). The rest of the skill was converted to
   plain-Worker style; this file was missed, and the Stage 6 report wrongly claimed the
   removal was complete.
2. **M-2 / M-3** — `cloudflare-worker-dev` findings 5 and 6, assigned to P2 and never
   executed: dead `pairs-with` entries and a CORS template that defaults to `*` without
   the gateway-context justification.
3. **M-4** — `api-endpoint-creator`'s frontmatter description still presents a quarantined
   skill as active; the trigger text a loader reads first has no quarantine signal.
4. **C8-02 / D8-01 / D8-02 / D8-30** — the Media3 workflow/verification spine decision is
   still open; all four media3 skills remain rules-only checklists with no workflow.
5. **C8-03 (D-IMPEC)** — first-run download-and-execute of the `impeccable` engine binary
   still undecided; Step 1 stays gated (safe posture, but the skill is not fully usable).

**Verified not defects (do not re-flag):** `accessibility-inclusive-design` `license: MIT`
(licence identifier, not a `LICENSE.txt` pointer); `android-cli`
`screenshots/switch_2_screenshot.png` (P1-documented runtime-created template path);
the four double-hyphen quick-guide anchors in `android-security-hardened` (correct GitHub
slugs); `android-security-hardened` top-level frontmatter fields (grandfathered, metadata
guide §3.4); `android-kotlin-coroutines` `allowed-tools` spelling (deliberate, P1/AKC-6);
`agp-9-upgrade` `references/recipes.md:7` "DO NOT search the web" (upstream constraint,
AGP-6, no change decided); `api-security-hardening` / `cloudflare-security-hardening`
`license: MIT` values (licence identifiers, Standard §4.6); `wrangler deploy --name`
(flag exists — verified against current Cloudflare docs, D-91 closed); `ui-visual-composition`
has no raw `question({...})` block in its entrypoint (D8-18 fragment claim corrected, §8);
`compose-state-and-effects` Step 4 line numbers `:146`/`:150` are correct (L-4, §8);
`@cf/stabilityai/stable-diffusion-xl-base-1.0` and `@cf/baai/bge-base-en-v1.5` are still
current Workers AI models (D8-22 fragment claim corrected, §8).

## 7. Repairs applied in this consolidation (52 defect IDs, 78 operations)

Rule applied: a repair was made ONLY if (a) the fragment marked it in-scope to repair
now, (b) it is a one-line/mechanical change, (c) the evidence is cited in the fragment,
(d) no owner/coordinator decision is needed. Every repair below was verified against the
file before editing (exact-match counts asserted by script; dry-run 78/78 OK before apply).
Before/after shows the changed text; `…` marks unchanged context on the same line.

### Slice A (9 defects)

| ID | File | Before → After |
|---|---|---|
| A-01 | `.agents/skills/android-background-work/SKILL.md:161` | `` `./gradlew test` `` → `` `gradle test` `` |
| A-02 | `.agents/skills/android-data-persistence/SKILL.md:372` | `` `./gradlew test` and `./gradlew connectedAndroidTest` `` → `` `gradle test` and `gradle connectedAndroidTest` `` |
| A-03 | `.agents/skills/android-e2e-verification/SKILL.md:92, :117` | `./gradlew installDebug` (×2) → `gradle installDebug` |
| A-04 | `.agents/skills/android-e2e-verification/SKILL.md:114` | `uses: reactivecircus/android-emulator-runner@v2` → `uses: reactivecircus/android-emulator-runner@a421e43855164a8197daf9d8d40fe71c6996bb0d # v2.38.0` (SHA verified in `.github/workflows/android-ci.yml:149`) |
| A-05 | `.agents/skills/android-benchmark-comparison/SKILL.md:17` | "`android-profiler` does not yet carry its side of this boundary." → "`android-profiler` now carries the reciprocal boundary (added by the P2 consolidator)." |
| A-06 | `.agents/skills/android-media-files-sharing/SKILL.md:11` | Deleted frontmatter line `owners: ["@android-agent-skills/maintainers"]` (same treatment as ACC-5) |
| A-07 | `.agents/skills/android-intent-security/SKILL.md` §7 `SecureBoundService` companion object | Added the placeholder warning comment copied from `android-permissions-security` §4 (APS-4): "PLACEHOLDER — replace with the real partner certificate SHA-256 digest before using this code. A placeholder hash makes every caller unauthorized … Never ship the placeholder." |
| A-08 | `.agents/skills/android-kotlin-coroutines/SKILL.md` ("Dispatchers") | Added one line before the first later `api` use: "The `api`/`UserApi` in the samples below is a generic placeholder, not a HariMu class (HariMu has no Retrofit `UserApi` — see the note at `fetchUserFromNetwork` above)." |
| A-09 | `.agents/skills/android-profiler/recording/workflows/perfetto-trace-recording/perfetto_trace_recording.md` | Malformed separator `*** ** * ** ***` (×5, at :23, :71, :109, :124, :143 — the fragment cited one; five were present) → `---` |

### Slice B (12 defects)

| ID | File | Before → After |
|---|---|---|
| L-1 | `.agents/skills/anr-audit-and-fix/references/trace_analysis_guide.md:4, :21, :47` | Malformed separator `*** ** * ** ***` (×3) → `---` |
| L-2 | `.agents/skills/android-testing/SKILL.md` ("Screenshot determinism") | "Coil 3's test double: …" → "Coil 3-only test double: …" |
| L-5 | `.agents/skills/compose-multiplatform-patterns/SKILL.md` frontmatter `description` | "… in a KMP project." → "… in a KMP project (KMP-only scope — this repo is Android-only; see the scope banner in the body)." |
| L-6 | `.agents/skills/api-and-interface-design/SKILL.md` | (a) Description: "Covers Retrofit interfaces, Room …" → "Covers Retrofit interfaces (generic reference — not in this repo), Room …"; (b) added the Step 2 label under Step 8: "> Generic reference only: the Retrofit/OkHttp examples below (`OrderApi`, `@Tag`, `retryOnConnectionFailure`) are generic — Retrofit/OkHttp are not dependencies in this repo." |
| L-7 | `.agents/skills/api-endpoint-creator/error-handling-guide.md:236`; `examples.md:435–437` | Removed the `ClientError.UNAUTHORIZED` table row and the 3-line `if (existing.ownerId != currentUserId)` guard (no matching enum value exists; nothing invented). Files are quarantined content; the removals are mechanical and do not change the quarantine. |
| L-8 | `.agents/skills/api-endpoint-creator/SKILL.md:18` | "Its supporting files (`examples.md`, `error-handling-guide.md`, `testing-patterns.md`) …" → "Its supporting files ([`examples.md`](examples.md), [`error-handling-guide.md`](error-handling-guide.md), [`testing-patterns.md`](testing-patterns.md)) …" |
| L-9 | `.agents/skills/cloudflare/SKILL.md:12` | "Use the Cloudflare CLI (`cf`) unless …" → "Use the Cloudflare CLI (`cf`, if installed) unless …" |
| L-11 | `.agents/skills/cloudflare-deploy/SKILL.md:62, :66, :93, :105` | Bare directory names in 4 decision-tree lines → explicit README paths: `d1/` → `d1/README.md`, `hyperdrive/` → `hyperdrive/README.md`, `durable-objects/` → `durable-objects/README.md`, `realtimekit/` → `realtimekit/README.md`, `realtime-sfu/` → `realtime-sfu/README.md`, `waf/` → `waf/README.md` (all six targets verified to exist under `references/`) |
| L-13 | `.agents/skills/antislop-layoutmobile/SKILL.md:168` (checklist) | "Are interactive targets at least 44 x 44 px with spacing between them?" → "… at least 44 x 44 px (web; 48dp on Android) with spacing between them?" |
| L-14 | `.agents/skills/antislop/SKILL.md` (HariMu note) | Added one line: "> (Upstream calls this file `antislop.md`; in this repo it is `SKILL.md`.)" |
| L-15 | `.agents/skills/cloudflare-workers-ai/SKILL.md` | (a) Pattern 4: `await env.BUCKET.put(` → `await env.ARTIFACTS.put(` (the comment already named the gateway's `ARTIFACTS` binding); (b) Pattern 2: added a note above "Step 2: Search Vectorize" — "Vectorize is not bound in the gateway (no VECTORIZE binding in `backend/ai-gateway/wrangler.toml`); this pattern is generic, not HariMu-wired." |
| L-16 | `.agents/skills/cloudflare-worker-dev/SKILL.md` ("Geohash-Based Caching") | Added one line above the snippet (the fragment's "mark illustrative" alternative — dropping the `import` was rejected because `Geohash.encode` is used twice in the body, so the import removal would have left an undefined reference): "> **Note:** illustrative example — `latlon-geohash` is not a dependency of `backend/ai-gateway`; do not install it to copy this snippet." |

### Slice C (10 defects)

| ID | File | Before → After |
|---|---|---|
| C8-01 | `.agents/skills/kotlin-tooling-immutable-collections-0-5-x-migration/SKILL.md:50` | "**HariMu note:** this repo has none of `README.md` / `CLAUDE.md` / `AGENTS.md` at the root; the build is `./gradlew`, per …" → "**HariMu note:** this repo has no `CLAUDE.md` / `AGENTS.md` at the root (a root `README.md` exists); the build is `gradle` (no wrapper — see `.github/workflows/android-ci.yml:36`), per …" (The P2 §1.25 report text repeating the false claims was NOT edited; §3.1 R-4 is the correction record.) |
| C8-06 | `.agents/skills/kotlin-android-ci/SKILL.md:188–191, :249–252` (§5/§8) | Unpinned `@v4` tags (×6) → the same SHAs as §1 (verified against the real workflows): `actions/checkout@11bd71901bbe5b1630ceea73d27597364c9af683 # v4.2.2`, `actions/setup-java@cf277c60eb25467037889841efdb72551f06f6c3 # v4`, `gradle/actions/setup-gradle@ed408507eac070d1f99cc633dbcf757c94c7933a # v4.4.3` |
| C8-08 | `.agents/skills/litert-runtime/SKILL.md:57, :464` | `` `./gradlew assembleDebug` `` (×2, Step 1 + Checklist) → `` `gradle assembleDebug` `` (references/*.md occurrences were NOT flagged in the fragment — see new item N-1, §8) |
| C8-09 | `.agents/skills/dependency-conflict-resolver/SKILL.md` frontmatter `description` | "… Jackson or Hibernate mismatches, or BOM-versus-explicit-version conflicts …" → "… Jackson or Hibernate mismatches (Spring Boot modules only), or BOM-versus-explicit-version conflicts …" |
| C8-10 | `.agents/skills/design-workflow/SKILL.md:124–127` | "… the app shell uses `NavigationBar` on compact and `NavigationRail` at ≥600dp, see `navigation/HariMuAppShell.kt` …" → "… `NavigationRail` when the width size class is not compact (≥600dp) or the height is compact (landscape), see `navigation/HariMuAppShell.kt` …" (verified: `shouldUseNavigationRail` returns true when width is not Compact **or** height is Compact) |
| C8-11 | `.agents/skills/media3-inspector-metadata-thumbnails/SKILL.md:36` | "The `androidx.media3.exoplayer.*` variants are deprecated in 1.10 and removed in 1.11." → "… deprecated in 1.9.0 and removed in 1.11." |
| C8-13 | `.agents/skills/gradle-kotlin-dsl-doctor/SKILL.md:98` | "If the build fails only in CI, compare wrapper version, JDK vendor, …" → "If the build fails only in CI, compare the Gradle version provisioned in CI (`gradle/actions/setup-gradle`, 9.3.1), JDK vendor, …" |
| C8-14 | `.agents/skills/investigation-mode/SKILL.md` (Workflow step 4) | Added one boundary line next to the `systematic-debugging` reference: "**Boundary vs `systematic-debugging`:** investigation-mode is the hard-stop trigger + evidence/options loop; `systematic-debugging` is the root-cause technique library." |
| C8-19 | `.agents/skills/jetpack-compose-performance/SKILL.md:42` | "3. **Baseline Profiles**: Generate baseline profiles for critical user journeys (cold start, key scrolling feeds) so the ART VM pre-compiles and preloads classes ahead of time." → same + " (Not configured in HariMu — no baseline-profile setup; see `android-performance-observability`.)" |
| C8-21 | 8 frontmatter touches (one line each): `dependency-conflict-resolver`, `design-system`, `durable-objects`, `gateway-workers`, `google-mobile-ads-validate`, `gradle-kotlin-dsl-doctor`, `investigation-mode`, `kotlin-android-ci` | Added `metadata.last-reviewed: "2026-11-30"` (new `metadata:` block where the file had none; inside the existing block where it had one). The review this date records is the Stage 8 re-audit itself. |

### Slice D (21 defects)

| ID | File | Before → After |
|---|---|---|
| D8-03 | `.agents/skills/mobile-design/SKILL.md` (after H1) | Added one provenance line: "> **HariMu note (vendored):** vendored from `RubenGlez/mobile-design`; the vendored commit/date is unrecorded (`skills-lock.json` entry has `source`/`commit: null`) — record it on the next maintenance touch. The release process in `AGENTS.md` targets the upstream repo, not HariMu." |
| D8-04 | `.agents/skills/mobile-design/SKILL.md` (Operating Loop step 1) | Added one line: "> **HariMu note:** there is no root `DESIGN.md` in this repo — `docs/DESIGN-SYSTEM.md` is the design source; do not offer to create a duplicate `DESIGN.md`." (Covers both the step-1 read and the closing offer to write one.) |
| D8-05 | `.agents/skills/mobile-design/README.md:66` | Added one note line after the upstream install sentence: "> **HariMu note:** this vendored copy lives at `.agents/skills/mobile-design/SKILL.md`, not at a repo root — the sentence above describes the upstream install, not this copy." (Upstream text itself untouched.) |
| D8-06 | `.agents/skills/mobile-design/SKILL.md` (after the Modes paragraph) | Added one routing line: "For a single-angle task, use `ui-visual-composition` (how it looks), `ux-usability-foundations` (how it behaves), or `ux-writing-content-design` (what it says) instead of this whole-design skill." |
| D8-07 | `.agents/skills/mobile-design/evals/results-2026-11.md:29` | Added one verification note after the "Skill failure flags" line: "Stage 8 note (2026-11-30): the overstated localization rule was not re-verified against the current reference in any remediation stage — treat it as unverified." |
| D8-09 | `.agents/skills/observability-and-instrumentation/SKILL.md:185` | "\| \"Logs are enough\" \| Release builds strip logs, and users don't send logcat. …" → "\| \"Logs are enough\" \| Release logs are not stripped in this repo, but users still don't send logcat — telemetry is what you get from the field. \|" |
| D8-10 | `.agents/skills/observability-and-instrumentation/SKILL.md:171–172` | "… then check Remote Config flags changed in the last 24h — a flag flip can crash old versions too." → "… then check the gateway/KV config or the last release's flags — a config change can crash old versions too." |
| D8-11 | `.agents/skills/r8-analyzer/SKILL.md:47`; `references/FULL_BUILD_CONFIG_ANALYZER.md:78` | `./gradlew :<module>:analyze<Variant>R8Config` (×2 on the line, incl. the `:app:` example) and `./gradlew :<module>:minify<Variant>WithR8 …` → bare `gradle` in both places |
| D8-12 | `.agents/skills/release-pipeline/SKILL.md` §1 (debug-keystore note) | "The `android-ci.yml` in this checkout does **not** generate it — but `app/build.gradle.kts` falls back …" → "The current `android-ci.yml` also generates it in both jobs (\"Generate debug keystore\" step, verified 2026-11-30). `app/build.gradle.kts` falls back …" (verified: `android-ci.yml:55` and `:145` both run the `keytool -genkeypair … -keystore debug.keystore` step) |
| D8-13 | `.agents/skills/release-pipeline/SKILL.md:49` | "Use the CI build counter (`--build-number=$BUILD_NUMBER`) so it is monotonic." → "Use the CI build counter (`--build-number=$BUILD_NUMBER`, Apple/Flutter only) so it is monotonic." |
| D8-14 | `.agents/skills/release-pipeline/templates/android-github-actions.yaml` (header comment) | Added one header line: "# - Secret scan: the template runs it first, but the real `.github/workflows/android-ci.yml` has no secret-scan step yet — the scan is a skill recommendation, not wired CI." (Template only; no CI change.) |
| D8-15 | `.agents/skills/source-driven-development/SKILL.md` | Four one-line qualifications: description "(Jetpack Compose, Room, Hilt, Navigation, etc. — Hilt/Retrofit only where the project uses them)"; "When to Use" "(Retrofit, Hilt, Coil, etc. — where the project uses them)"; hierarchy row 2 "Kotlin docs, Hilt docs, Retrofit docs (only where the project uses them)"; Step 2 link list "**Hilt:** dagger.dev/hilt/ (generic; not used in HariMu)". |
| D8-16 | `.agents/skills/systematic-debugging/SKILL.md:293`; `find-polluter.sh:6` | `` `./gradlew testDebugUnitTest --tests '<fully-qualified TestClass>'` `` → `` `gradle testDebugUnitTest --tests '<fully-qualified TestClass>'` `` (SKILL.md + script header comment) |
| D8-17 | `.agents/skills/systematic-debugging/SKILL.md` (Phase 1 step 4 example) | Added one label line above the multi-layer example: "*Generic illustration — the signing layers below use macOS commands (`security`, `codesign`); HariMu signing is via `keytool`/Gradle, not macOS signing.*" |
| D8-18 | `.agents/skills/ux-usability-foundations/SKILL.md` (after the `question({...})` block, :112); `.agents/skills/ux-writing-content-design/SKILL.md` (after the block, :120) | Added the same one-line fallback next to each block (wording copied from each skill's own `references/decision-prompts.md`): "> If no `question` tool exists in your environment, ask in plain text with the recommended default stated — do not emit a `question({...})` call the environment cannot run." `ui-visual-composition` needed no edit — it has no raw block (§8). |
| D8-19 | `.agents/skills/workers-best-practices/SKILL.md` | Added `# Workers best practices` as the level-1 heading after the frontmatter. |
| D8-20 | `.agents/skills/workers-best-practices/SKILL.md` frontmatter | Added `metadata:` with `version: "1.0.0"` + `last-reviewed: "2026-11-30"`. (`"1.0.0"` follows the batch convention used for other version-less skills, e.g. `mobile-security-coder`; no prior version existed to preserve.) |
| D8-21 | `.agents/skills/wrangler-coder/references/` (6 files, 8 occurrences) | `compatibility_date = "2024-12-01"` → `compatibility_date = "2026-11-25"` (target verified: `backend/ai-gateway/wrangler.toml:5`) — `d1-r2.md` ×2, `kv-namespaces.md` ×1, `pages.md` ×1, `queues-durable-objects.md` ×2, `worker-example.md` ×1, `workers-ai.md` ×1 |
| D8-22 | `.agents/skills/wrangler-coder/references/workers-ai.md:24` | `env.AI.run("@cf/meta/llama-2-7b-chat-int8"` → `env.AI.run("@cf/meta/llama-3.1-8b-instruct"` (current general-purpose text model, verified against the live Workers AI catalog, 2026-11-30). The fragment listed two further "stale" models — `@cf/stabilityai/stable-diffusion-xl-base-1.0` and `@cf/baai/bge-base-en-v1.5` — but both are still in the current catalog, so they were NOT changed (see §8). |
| D8-28 | `.agents/skills/wrangler/SKILL.md` frontmatter | Added `metadata:` with `last-reviewed: "2026-11-30"`. (Hyphenated `last-reviewed` used, matching the repo-wide convention; the fragment wrote `last_reviewed`.) |
| D8-29 | `.agents/skills/writing-plans/SKILL.md:172, :181` | `` `./gradlew testDebugUnitTest --tests 'com.harimu.app.<Test>'` `` (×2, Steps 2 and 4) → `` `gradle testDebugUnitTest --tests 'com.harimu.app.<Test>'` `` |

**Repairs deliberately NOT made (in-scope-looking items declined in this consolidation):**
L-4 (fragment error — the cited lines are correct, §8); L-3 and M-5 (the fragment's
suggested action is a choice between two different edits — inlining new content vs
dropping/retargeting the pointer — which is a judgement call, not a mechanical fix);
L-10 (multi-row table edit, not one line); L-12 (the fragment itself flags a decision
about editing vendored dumps); L-17 (generating an INDEX.md is not a one-line fix);
C8-07 (multi-line example rewrite); D8-31 (optional cosmetic churn across 5 files).
All are recorded open in §5 with the reason.

## 8. Fragment corrections found during consolidation + newly-noticed items

These are errors or gaps in the four slice fragments themselves, found by re-verifying
each repair's evidence before editing. They do not change the 90-defect total except
where noted.

| # | Item | Finding |
|---|---|---|
| F-1 | Slice A headline Stage 1 split | Fragment says 36 Medium / 34 Low / 16 Informational; recount from its own per-skill sections gives 38 / 36 / 12, matching `01_FINDINGS_REGISTER.md`. Register's split used in §0/§2. |
| F-2 | B L-4 (fragment error) | Fragment claims `compose-state-and-effects` Step 4 cites wrong lines (`:146`/`:150` vs actual `:160`/`:164`). Verified: `libs.androidx.ui.tooling.preview` is at `app/build.gradle.kts:146` and `libs.androidx.ui.tooling` at `:150`; `:160–164` are Media3 lines. The skill is correct; **L-4 is not a defect** and no repair was made. The 90-defect total therefore contains 1 invalid row; genuinely open defects are 37. |
| F-3 | D D8-18 (fragment error, partial) | Fragment says all three UX skills have a raw `question({...})` block in `SKILL.md`. `ui-visual-composition/SKILL.md` has none — only prose ("Use the `question` tool or equivalent when available", :84) and a pointer to `references/decision-prompts.md` (:94), which already carries the fallback line (:11). Only the two other skills were repaired. |
| F-4 | D D8-22 (fragment error, partial) | Fragment lists three "stale" Workers AI models. Live catalog check (2026-11-30) shows `@cf/stabilityai/stable-diffusion-xl-base-1.0` and `@cf/baai/bge-base-en-v1.5` are still current served models; only `@cf/meta/llama-2-7b-chat-int8` is superseded (replaced with `@cf/meta/llama-3.1-8b-instruct`). |
| F-5 | D summary PASS/Issues count | Fragment summary says "13 PASS / 8 issues found", but by its own verdict scale (PASS = no remaining *repairable* defect above Low) the split is 16 PASS / 5 issues found; the 8 counts the 3 decision-only Mediums as well. Both numbers are reported in §1. |
| F-6 | A-09 count | Fragment cites one malformed separator ("before §0"); five occurrences were present in the file (all replaced). |
| N-1 | **New item (not in any fragment): `./gradlew` in `litert-runtime` references** | C8-08 covered only `SKILL.md`. The same defect class survives in the vendored reference files: `references/migration.md` :22, :63, :68, :284, :291 (5 occurrences) and `references/play-services.md:54` (1 occurrence). Not repaired here (the fragment did not mark them in-scope). Follow-up for Stage 9: extend the C8-08 fix to the references, or record the references as upstream text. |
| N-2 | **New item: `./gradlew` inside quarantined content** | `api-endpoint-creator/SKILL.md:386–387` and `testing-patterns.md:3` still mention `./gradlew` — inside quarantined content describing the nonexistent Micronaut/Gradle stack (the :3 occurrence is the quarantine banner itself, describing what does not exist). Left as-is: the skill is quarantined pending D-API, and the mentions describe the nonexistent stack rather than instructing a run. |
| N-3 | **New item: intentional `./gradlew` mentions left in place** | After repairs, 3 `./gradlew` mentions remain in touched skills, all intentional negations/generic text, not commands: `kotlin-tooling-immutable-collections-0-5-x-migration/SKILL.md:46` (generic "Gradle (`./gradlew`)" tool listing, not a HariMu claim); `kotlin-android-ci/SKILL.md:71, :239` ("not `./gradlew detekt`" — the command does not exist). Not defects. |

## 9. Validation + cleanup

**Validation run in this consolidation (all from the repo root):**

- **84 skills:** all 84 appear in §1 (21 + 21 + 21 + 21). Skill count re-verified:
  83 directories under `.agents/skills/` + root `./SKILL.md` = 84; `skills-lock.json`
  holds 84 entries.
- **Defect reconciliation:** fragment defect rows recounted — A 12, B 26, C 21, D 31
  (total 90; 0 Critical, 0 High, 17 Medium, 53 Low, 20 Informational), matching the
  expected totals. After the §7 repairs: 52 repaired (7 Medium, 40 Low, 5 Informational),
  38 remaining (10 Medium, 13 Low, 15 Informational), of which 1 (L-4) is invalid —
  37 genuinely open.
- **Repairs:** dry-run asserted every exact-match count before applying (78/78 OK, 0
  failures); apply re-ran clean (78/78). Post-repair grep over the touched skills:
  no remaining `./gradlew` commands (the 3 remaining mentions are the intentional
  negations/generic text in N-3); `compatibility_date = "2024-12-01"` occurrences in
  `wrangler-coder/references/`: 0; "does not yet carry its side of this boundary": 0;
  `ClientError.UNAUTHORIZED` in `api-endpoint-creator`: 0.
- **Diff scope:** `git status` after repairs vs the pre-consolidation baseline shows
  exactly 9 newly-modified files, all in the repair list
  (`mobile-design/README.md`, `mobile-design/SKILL.md`,
  `mobile-design/evals/results-2026-11.md`, and the 6 `wrangler-coder/references/*.md`
  files — the other repaired files were already modified by earlier stages). No skill
  file was modified except the §7 repairs. No `app/src/**` file was touched (the 16
  `app/src/` entries in `git status` are byte-identical to the pre-consolidation baseline
  — pre-existing concurrent CI work, not this consolidation).
- **Links in this report:** every backticked repo *file* path cited in this file and in the
  companion file was checked to exist (45 paths checked, 0 missing; the one apparent miss,
  `gradle/actions/setup-gradle`, is a GitHub Action identifier, not a repo path).
  Directory references were checked separately: `.agents/skills/`, `.kilo/plans/` exist;
  `docs/runbooks/`, `docs/superpowers/`, `docs/superpowers/plans/` are documented as
  absent (that absence is the point of D8-25 / D-PLANS); `_stage8_fragments/` existed at
  writing time and was deleted in the cleanup below, as documented.
- **Known validation limits:** external URLs were not re-fetched in this consolidation
  except the Workers AI catalog check for D8-22 (§7) and the `wrangler deploy --name`
  / Local Explorer checks carried over from slice D; `durable-objects` retrieval URLs
  beyond the docs index remain unfetched (C8-15).

**Cleanup:** after both files were written and validated, `_stage8_fragments/` was copied
to `/tmp/stage8_fragments_backup/` (4 files) and then deleted from the repo. Deletion
verified with `ls` (`Docs/AgentSkills/AUDIT/_stage8_fragments/` no longer exists).
The two new report files were left uncommitted in the working tree, per the task
(no commit/push/merge/branch change).

**What this report does not do:** it does not start Stage 9; it does not decide any open
decision in §5/§6 or in the companion file's §5; it does not edit any remediation report
(§3.1 is the correction record for the inaccurate report claims).
