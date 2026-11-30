# 02 — Skill Taxonomy and Relationships (Stage 2)

**Stage:** 2 — Skill Architecture, Taxonomy & Documentation Standards.
**Date:** 2026-11-30 (WIB). **Repository:** `Cukurikik/HariMu`, branch `main`.
**Sources:** Stage 0 inventory (`00_REPOSITORY_SKILL_INVENTORY.md`,
`00_SKILL_DIRECTORY_MAP.md`) and Stage 1 audit (`01_INDIVIDUAL_SKILL_AUDIT.md`,
`01_FINDINGS_REGISTER.md`).
**Status:** taxonomy and relationship policy for incremental application. No skill
is renamed, moved, merged, or retired by this document; merges and retirements
are Stage 3 decisions.
**Companions:** `02_SKILL_DOCUMENTATION_STANDARD.md` (content standard, quality
checklist, migration) and `02_SKILL_METADATA_AND_STRUCTURE_GUIDE.md` (verified
layout facts, metadata rules, `skills-lock.json` proposal).

## How to read the labels in this document

- **[VERIFIED]** — established from repository evidence in Stage 0/1.
- **[PROPOSAL]** — introduced here. Categories are a navigation aid, not a
  loader feature: nothing in the repo reads a category field, and no skill's
  behaviour changes by being assigned to a category.
- Categories are **derived from the actual 84 skills**, not imposed from a
  generic taxonomy. The test was: every skill must have exactly one primary
  category that a reader would reach for first, and no category may exist
  without members. §5 validates 84/84 coverage.

## 1. Taxonomy — 12 categories

Primary category = the first place an agent looks for this skill. A skill may
also carry secondary tags (cross-cutting concerns such as accessibility,
security, or testing) — tags are navigation hints, not second memberships.
"Hub" = the skill in the category an agent should usually read first or
route through. "Stage 1 note" summarises what the audit found for the category
as a whole; detail is in the per-skill audit sections.

### CAT-01 — HariMu project core (1 skill)

The root project skill. Everything else is a specialist; this is the
project's own operating manual.

| Skill | Path | Role |
|---|---|---|
| `harimu-android-dev` | `./SKILL.md` | Project skill: architecture, tool catalogue, conventions, CI. Hub of the whole collection. |

- **Stage 1 note:** 8 findings, 2 High. Broken core reference
  (`03-PROMPT-BERTAHAP.md` does not exist, R00-1) and stale product scope
  (±160 tools / 6 groups vs catalogue 182 entries / 7 groups, R00-2). The
  verified-accurate core (Tool contract, `ToolProgress`, filename convention,
  CI job names — R00-8) is preserved as-is.
- **Rule:** every specialist skill that contradicts the root skill loses. The
  root skill is the authority on HariMu architecture, DI (manual
  `AppContainer`, "tanpa Hilt"), dependency rules, and the tool catalogue
  (`02-KATALOG-FITUR.md` is the source of truth for counts).

### CAT-02 — Android platform engineering (12 skills)

Building Android app features with platform APIs: data, navigation,
permissions, media/files, concurrency, and app architecture.

| Skill | Path |
|---|---|
| `android-background-work` | `.agents/skills/android-background-work/SKILL.md` |
| `android-cli` | `.agents/skills/android-cli/SKILL.md` |
| `android-coil-compose` | `.agents/skills/android-coil-compose/SKILL.md` |
| `android-data-persistence` | `.agents/skills/android-data-persistence/SKILL.md` |
| `android-kotlin-coroutines` | `.agents/skills/android-kotlin-coroutines/SKILL.md` |
| `android-media-files-sharing` | `.agents/skills/android-media-files-sharing/SKILL.md` |
| `android-navigation-deeplinks` | `.agents/skills/android-navigation-deeplinks/SKILL.md` |
| `android-permissions-activity-results` | `.agents/skills/android-permissions-activity-results/SKILL.md` |
| `android-ui-states-validation` | `.agents/skills/android-ui-states-validation/SKILL.md` |
| `api-and-interface-design` | `.agents/skills/api-and-interface-design/SKILL.md` |
| `kotlin-tooling-immutable-collections-0-5-x-migration` | `.agents/skills/kotlin-tooling-immutable-collections-0-5-x-migration/SKILL.md` |
| `source-driven-development` | `.agents/skills/source-driven-development/SKILL.md` |

- **Hubs:** `android-data-persistence` (Room/DataStore patterns),
  `android-kotlin-coroutines` (async foundation).
- **Stage 1 note:** the Hilt pattern concentrates here (ABW-1, ADP-1/ADP-2:
  skills prescribing Hilt modules in a no-Hilt repo); the Orbittasks example
  rot concentrates here too (ACC-1, AMF-1, AND-1, and the same class in
  `android-ui-states-validation`); `api-and-interface-design` assumes a
  multi-module layout and Retrofit/Hilt/UseCase stacks the repo does not have
  (B-api-and-interface-design-1/2). `android-cli` is the companion tool skill
  other skills cite (`layout`, `screen`, `render-compose-preview`) — its help
  dump is the source of truth that proves `android-accessibility`'s
  `layout --diff` advice wrong (AAC-2: `--diff` is a deprecated no-op).

### CAT-03 — Jetpack Compose UI (7 skills)

Compose UI: state, animation, components, performance, testing of UI, and
Android accessibility (Compose semantics, TalkBack, focus).

| Skill | Path |
|---|---|
| `android-accessibility` | `.agents/skills/android-accessibility/SKILL.md` |
| `compose-animations` | `.agents/skills/compose-animations/SKILL.md` |
| `compose-component-design` | `.agents/skills/compose-component-design/SKILL.md` |
| `compose-multiplatform-patterns` | `.agents/skills/compose-multiplatform-patterns/SKILL.md` |
| `compose-state-and-effects` | `.agents/skills/compose-state-and-effects/SKILL.md` |
| `compose-ui-testing-patterns` | `.agents/skills/compose-ui-testing-patterns/SKILL.md` |
| `jetpack-compose-performance` | `.agents/skills/jetpack-compose-performance/SKILL.md` |

- **Hub:** `jetpack-compose-performance` — the real target of the three broken
  `../compose-performance/SKILL.md` links (see §3.2). It is also the
  performance escalation point for the other Compose skills.
- **Stage 1 note:** dead links cluster here (`compose-performance` ×3,
  `compose-focus-navigation` ×3). `compose-multiplatform-patterns` is
  KMP-framed for a non-KMP repo (B-compose-multiplatform-patterns-1); its
  Android-applicable parts belong with this family, the KMP parts do not
  apply here. `android-accessibility` is placed here (not in a separate
  accessibility category) because it is the *implementation* layer — Compose
  semantics, TalkBack, touch targets — while `accessibility-inclusive-design`
  (CAT-09) is the design-level critique; today no skill states that split
  (audit pattern 10), and Stage 3 should add the boundary statement to both.

### CAT-04 — Android testing, verification & performance (8 skills)

Proving Android work correct and fast: tests, E2E, benchmarks, profiling,
observability, ANR triage.

| Skill | Path |
|---|---|
| `android-benchmark-comparison` | `.agents/skills/android-benchmark-comparison/SKILL.md` |
| `android-e2e-verification` | `.agents/skills/android-e2e-verification/SKILL.md` |
| `android-performance-observability` | `.agents/skills/android-performance-observability/SKILL.md` |
| `android-profiler` | `.agents/skills/android-profiler/SKILL.md` |
| `android-testing` | `.agents/skills/android-testing/SKILL.md` |
| `anr-audit-and-fix` | `.agents/skills/anr-audit-and-fix/SKILL.md` |
| `media3-test-utils-robolectric` | `.agents/skills/media3-test-utils-robolectric/SKILL.md` |
| `observability-and-instrumentation` | `.agents/skills/observability-and-instrumentation/SKILL.md` |

- **Hubs:** `android-testing` (test-first foundation, RED-GREEN-REFACTOR),
  `android-profiler` (trace recording/analysis router).
- **Stage 1 note:** `android-testing`'s central guidance (Compose UI-test v2,
  `commonTest`/KMP) is not actionable in this repo (B-android-testing-1/2);
  `android-e2e-verification` assumes a Maestro pipeline that does not exist
  (E2E-1) and leans on five nonexistent methodology skills (E2E-2);
  `android-profiler`'s router mechanism is broken (APR-1: frontmatter
  discovery finds zero workflows); `android-performance-observability`'s
  ladder rungs (macrobenchmark, Baseline Profile) are aspirational, not
  present (APO-1). `media3-test-utils-robolectric` is placed here (not
  CAT-06) because it is a *testing* skill that happens to be about Media3;
  it also carries the Media3 1.10.1-vs-1.6.1 pin defect.
- **Selection rule [PROPOSAL]:** a task about *proving* behaviour belongs
  here even when the behaviour is Compose or Media3 — `compose-ui-testing-patterns`
  (CAT-03) covers *how to write* the UI test, `android-testing` covers *how
  to choose* the test shape, and this category owns the verification loop.

### CAT-05 — Android security, privacy & compliance (7 skills)

Securing the app, its components and data, and passing store review.

| Skill | Path |
|---|---|
| `android-intent-security` | `.agents/skills/android-intent-security/SKILL.md` |
| `android-permissions-security` | `.agents/skills/android-permissions-security/SKILL.md` |
| `android-security-best-practices` | `.agents/skills/android-security-best-practices/SKILL.md` |
| `android-security-hardened` | `.agents/skills/android-security-hardened/SKILL.md` |
| `mobile-security-coder` | `.agents/skills/mobile-security-coder/SKILL.md` |
| `play-store-review` | `.agents/skills/play-store-review/SKILL.md` |
| `privacy-and-declarations` | `.agents/skills/privacy-and-declarations/SKILL.md` |

- **Hub:** none yet — this is the category most in need of a boundary
  statement. `mobile-security-coder`'s description is indistinguishable from
  `android-security-hardened`'s, and its triage routes to a `security-auditor`
  skill that does not exist (D-17, D-20).
- **Stage 1 note:** the sharpest single-skill defects in the audit live here:
  AIS-1 (crashing `setStrictColumns` snippet + false minSdk claim),
  AIS-2 (forgeable `VALID_PAYLOAD_MARKER` presented as "safe" validation),
  ASH-1 (router 100% dead links), ASH-2 (four libraries claimed "available
  in the version catalog" that are not), ASH-3 (target SDK 37 / Android 17
  rules for a target-36 app). `play-store-review` and
  `privacy-and-declarations` are the compliance end of the category (store
  policy, privacy labels, data safety) rather than code security — Stage 3
  should state that split explicitly.
- **Selection rule [PROPOSAL]:** intent/component attacks →
  `android-intent-security`; permissions/IPC → `android-permissions-security`;
  general hardening (biometrics, encryption, Keystore) →
  `android-security-hardened`; code-level secure-coding review →
  `mobile-security-coder` (once its boundary is defined); store submission →
  `play-store-review` + `privacy-and-declarations`. Until Stage 3 defines
  these boundaries, overlapping skills MUST NOT claim each other's scope.

### CAT-06 — Media, on-device AI & ads (6 skills)

Media3 playback/editing pipelines, FFmpeg, LiteRT on-device inference, and
ads validation.

| Skill | Path |
|---|---|
| `ffmpeg` | `.agents/skills/ffmpeg/SKILL.md` |
| `google-mobile-ads-validate` | `.agents/skills/google-mobile-ads-validate/SKILL.md` |
| `litert-runtime` | `.agents/skills/litert-runtime/SKILL.md` |
| `media3-inspector-metadata-thumbnails` | `.agents/skills/media3-inspector-metadata-thumbnails/SKILL.md` |
| `media3-transformer-editing` | `.agents/skills/media3-transformer-editing/SKILL.md` |
| `media3-video-effects-lottie-muxer` | `.agents/skills/media3-video-effects-lottie-muxer/SKILL.md` |

- **Stage 1 note:** all four `media3-*` skills pin Media3 `1.10.1` while the
  repo pins `1.6.1` (`gradle/libs.versions.toml:13`) — 6 findings; they are
  rules-only checklists of 47–58 lines with no workflow, verification, or
  failure handling. `media3-test-utils-robolectric` lives in CAT-04 (testing).
  Two named prerequisites do not exist as skills (`media3-video-playback`,
  `media3-workmanager-offline-ops`) and a third (`streaming-media-architecture`)
  is referenced as a prerequisite — see §3.2.
- **Selection rule [PROPOSAL]:** Media3 inspector/metadata →
  `media3-inspector-metadata-thumbnails`; trim/transcode/export →
  `media3-transformer-editing`; effects/Lottie/muxer →
  `media3-video-effects-lottie-muxer`; on-device ML inference → `litert-runtime`
  (not Media3); media transformation outside the app → `ffmpeg`.

### CAT-07 — Build, CI & release (8 skills)

Gradle builds, CI pipelines, signing, shrinking, and shipping.

| Skill | Path |
|---|---|
| `agp-9-upgrade` | `.agents/skills/agp-9-upgrade/SKILL.md` |
| `dependency-conflict-resolver` | `.agents/skills/dependency-conflict-resolver/SKILL.md` |
| `gradle-build-performance` | `.agents/skills/gradle-build-performance/SKILL.md` |
| `gradle-kotlin-dsl-doctor` | `.agents/skills/gradle-kotlin-dsl-doctor/SKILL.md` |
| `identity-and-signing` | `.agents/skills/identity-and-signing/SKILL.md` |
| `kotlin-android-ci` | `.agents/skills/kotlin-android-ci/SKILL.md` |
| `r8-analyzer` | `.agents/skills/r8-analyzer/SKILL.md` |
| `release-pipeline` | `.agents/skills/release-pipeline/SKILL.md` |

- **Hub:** `kotlin-android-ci` for CI, `release-pipeline` for the release
  path (Codemagic/TestFlight/Play tracks).
- **Stage 1 note:** `agp-9-upgrade` is post-migration for this repo (already
  AGP 9.1.1) with no "already migrated" guard and broken core references
  (AGP-1, AGP-2); `kotlin-android-ci` has the wrong CI baseline (no `ci.yml`,
  Java 17 vs 21, phantom modules, `./gradlew detekt` with no detekt plugin,
  `verifyPaparazziDebug` with no Paparazzi); `dependency-conflict-resolver`
  and `gradle-kotlin-dsl-doctor` are Spring-framed for a repo with no Spring.
  `gradle-build-performance` is the thinnest entrypoint in the build family
  (37 lines).

### CAT-08 — Debugging & engineering method (5 skills)

How to work, not what to build: debugging discipline, investigation,
planning, and review.

| Skill | Path |
|---|---|
| `android-debugging` | `.agents/skills/android-debugging/SKILL.md` |
| `investigation-mode` | `.agents/skills/investigation-mode/SKILL.md` |
| `requesting-code-review` | `.agents/skills/requesting-code-review/SKILL.md` |
| `systematic-debugging` | `.agents/skills/systematic-debugging/SKILL.md` |
| `writing-plans` | `.agents/skills/writing-plans/SKILL.md` |

- **Hub:** `systematic-debugging` — the method hub. `android-debugging` is
  its Android-specific layer (the audit's own wording: "this skill =
  Android-specifics; that skill = discipline", ADB-2).
- **Stage 1 note:** the best process material in the collection lives here
  (`systematic-debugging`'s Iron Law and phases; `writing-plans`' task
  right-sizing), and the worst provenance problems too: all five skills
  assume a `superpowers` harness / external skill IDs that do not exist in
  this repo (`superpowers:test-driven-development`,
  `superpowers:verification-before-completion`,
  `superpowers:using-git-worktrees`, `superpowers:subagent-driven-development`;
  `requesting-code-review`'s `docs/superpowers/plans/` path). The method
  transfers; the mechanics must be retargeted at this environment (see §3.2).
- **Selection rule [PROPOSAL]:** stuck after repeated failures →
  `investigation-mode`; any bug before proposing a fix →
  `systematic-debugging`; Android-specific diagnostics (crashes, ANRs,
  obfuscated traces, wrong on-screen state) → `android-debugging`; multi-step
  work before touching code → `writing-plans`; work complete, verify before
  merging → `requesting-code-review`.

### CAT-09 — Design, UX & content (9 skills)

Design systems, product design, visual composition, usability, UX writing,
and design-level accessibility.

| Skill | Path |
|---|---|
| `accessibility-inclusive-design` | `.agents/skills/accessibility-inclusive-design/SKILL.md` |
| `design-intelligence` | `.agents/skills/design-intelligence/SKILL.md` |
| `design-system` | `.agents/skills/design-system/SKILL.md` |
| `design-workflow` | `.agents/skills/design-workflow/SKILL.md` |
| `impeccable` | `.agents/skills/impeccable/SKILL.md` |
| `mobile-design` | `.agents/skills/mobile-design/SKILL.md` |
| `ui-visual-composition` | `.agents/skills/ui-visual-composition/SKILL.md` |
| `ux-usability-foundations` | `.agents/skills/ux-usability-foundations/SKILL.md` |
| `ux-writing-content-design` | `.agents/skills/ux-writing-content-design/SKILL.md` |

- **Hubs:** `mobile-design` for mobile product design (platform-agnostic,
  HIG + Material); `design-system` for tokens and component specs.
- **Stage 1 note:** four skills in this category are written entirely in
  HTML/ARIA/WCAG terms (`<button>`, `aria-*`, skip links, viewports) with no
  mapping to Compose semantics, TalkBack, or string resources
  (`accessibility-inclusive-design`, `ux-usability-foundations`,
  `ux-writing-content-design`, `ui-visual-composition` — audit pattern 10);
  `design-intelligence` and `design-workflow` emit Tailwind/CSS for a repo
  with no Tailwind/CSS. `impeccable` (88-line router + 50 reference files +
  12 scripts) and `mobile-design` (vendored `AGENTS.md`/`CLAUDE.md`/`.github/`)
  are the two largest non-Cloudflare skill directories; both are usable, both
  need a Compose/Android adaptation note, not a rewrite.
- **Selection rule [PROPOSAL]:** mobile product design / flows / platform
  conventions → `mobile-design`; critique or polish of an existing interface →
  `impeccable`; tokens / component specs / slides → `design-system`;
  bootstrapping tokens from context → `design-intelligence`; usability
  principles → `ux-usability-foundations`; copy/microcopy →
  `ux-writing-content-design`; design-level accessibility critique →
  `accessibility-inclusive-design` (implementation → `android-accessibility`,
  CAT-03).

### CAT-10 — Quality guardrails / anti-slop (6 skills)

Always-on filters against generic AI output, loaded alongside other work.

| Skill | Path |
|---|---|
| `antislop` | `.agents/skills/antislop/SKILL.md` |
| `antislop-code` | `.agents/skills/antislop-code/SKILL.md` |
| `antislop-copywriting` | `.agents/skills/antislop-copywriting/SKILL.md` |
| `antislop-human` | `.agents/skills/antislop-human/SKILL.md` |
| `antislop-layoutmobile` | `.agents/skills/antislop-layoutmobile/SKILL.md` |
| `antislop-ui` | `.agents/skills/antislop-ui/SKILL.md` |

- **Hub:** `antislop` (core filter, "Load always").
- **Stage 1 note:** the family's own instructions say "Load with the core",
  which is a real dependency pattern — the only family in the collection that
  states its internal loading order. Defects: the core's "Two Usage Modes"
  blocks autonomous use (B-antislop-1); `antislop-layoutmobile` is entirely
  web-CSS vocabulary (breakpoints in px, `clamp()`, `100vh`, grid, media
  queries) with no Compose mapping, and prescribes 44×44 px targets vs
  Android's 48dp (B-antislop-layoutmobile-2). All six are in
  `skills-lock.json` (upstream `miqdadbadjuber/anti-slop`).
- **Rule [PROPOSAL]:** guardrails are the one family allowed to be loaded
  together by default. No other category gets an always-on default; a skill
  that wants always-on status must justify it in Stage 3/7, not assert it.

### CAT-11 — Backend & API (3 skills)

Server-side API work. The smallest category, and the least applicable to this
repo — that is itself a finding, not a reason to pad the category.

| Skill | Path |
|---|---|
| `api-endpoint-creator` | `.agents/skills/api-endpoint-creator/SKILL.md` |
| `api-security-hardening` | `.agents/skills/api-security-hardening/SKILL.md` |
| `kotlin-backend-jpa-entity-mapping` | `.agents/skills/kotlin-backend-jpa-entity-mapping/SKILL.md` |

- **Stage 1 note:** `api-endpoint-creator` carries the audit's only Critical
  finding (B-api-endpoint-creator-1: Micronaut + PostgreSQL + Exposed + Arrow
  backend that does not exist; the repo's only backend is
  `backend/ai-gateway`, a plain TypeScript Cloudflare Worker) — Stage 3
  decides quarantine, retirement, or full rewrite. `api-security-hardening`
  is Express/Node-only (helmet, express-rate-limit) with no Worker-native
  alternative. `kotlin-backend-jpa-entity-mapping` is entirely JPA/Spring.
  `api-and-interface-design` is deliberately in CAT-02, not here: it is about
  *interfaces between layers* inside the app, not about a server.
- **Rule:** no new skill is added to this category until a real HariMu
  backend need is demonstrated. Backend work on the actual gateway belongs
  to CAT-12 (`cloudflare-worker-dev`, `cloudflare-security-hardening`).

### CAT-12 — Cloudflare edge platform (12 skills)

Cloudflare Workers, Pages, KV, Durable Objects, Workers AI, Wrangler, and
deployment — the platform that hosts the repo's only backend
(`backend/ai-gateway`).

| Skill | Path |
|---|---|
| `cloudflare` | `.agents/skills/cloudflare/SKILL.md` |
| `cloudflare-deploy` | `.agents/skills/cloudflare-deploy/SKILL.md` |
| `cloudflare-security-hardening` | `.agents/skills/cloudflare-security-hardening/SKILL.md` |
| `cloudflare-worker-dev` | `.agents/skills/cloudflare-worker-dev/SKILL.md` |
| `cloudflare-workers-ai` | `.agents/skills/cloudflare-workers-ai/SKILL.md` |
| `durable-objects` | `.agents/skills/durable-objects/SKILL.md` |
| `gateway-workers` | `.agents/skills/gateway-workers/SKILL.md` |
| `workers-best-practices` | `.agents/skills/workers-best-practices/SKILL.md` |
| `workers-development` | `.agents/skills/workers-development/SKILL.md` |
| `workers-profiling` | `.agents/skills/workers-profiling/SKILL.md` |
| `wrangler` | `.agents/skills/wrangler/SKILL.md` |
| `wrangler-coder` | `.agents/skills/wrangler-coder/SKILL.md` |

- **Hubs:** `cloudflare` (product selection / router — "find the relevant
  skill or documentation"), `wrangler` (CLI), `workers-best-practices`
  (production baseline).
- **Stage 1 note:** the largest category and the noisiest. `cloudflare-deploy`
  (312 files) and `cloudflare` (130 files) are mostly unlinked reference
  dumps (306 and 103 files unlinked respectively, Stage 0 preliminary check).
  `cloudflare-security-hardening` assumes Hono throughout; the gateway uses
  no Hono. `cloudflare-worker-dev` has a broken References section (three
  links, no `references/` directory), a wrong free-tier CPU limit (50 ms
  claimed vs 10 ms official), and a `ctx.waitUntil` code bug.
  `wrangler-coder` teaches deprecated `wrangler init` as the first step.
  `workers-development` (26 lines) is the thinnest entrypoint in the repo and
  routes local development through `cf dev` / Local Explorer / Cloudflare
  MCP, none of which the repo uses — the gateway uses `wrangler dev`.
- **Selection rule [PROPOSAL]:** "which Cloudflare product?" → `cloudflare`;
  deploy/host/publish → `cloudflare-deploy`; write Workers/KV code →
  `cloudflare-worker-dev`; stateful per-entity coordination →
  `durable-objects`; CLI commands → `wrangler`;
  new-Worker scaffolding + D1/R2/KV/Queues → `wrangler-coder` (once its
  deprecated first step is fixed); production hardening → `cloudflare-security-hardening`
  (Worker-native, not Hono) or `workers-best-practices`; local dev/debug →
  `workers-development`; CPU/memory profiling → `workers-profiling`; AI
  inference → `cloudflare-workers-ai`; Gateway Forward action →
  `gateway-workers`.

## 2. Category summary and counts

| ID | Category | Skills | Share |
|---|---|---:|---:|
| CAT-01 | HariMu project core | 1 | 1% |
| CAT-02 | Android platform engineering | 12 | 14% |
| CAT-03 | Jetpack Compose UI | 7 | 8% |
| CAT-04 | Android testing, verification & performance | 8 | 10% |
| CAT-05 | Android security, privacy & compliance | 7 | 8% |
| CAT-06 | Media, on-device AI & ads | 6 | 7% |
| CAT-07 | Build, CI & release | 8 | 10% |
| CAT-08 | Debugging & engineering method | 5 | 6% |
| CAT-09 | Design, UX & content | 9 | 11% |
| CAT-10 | Quality guardrails / anti-slop | 6 | 7% |
| CAT-11 | Backend & API | 3 | 4% |
| CAT-12 | Cloudflare edge platform | 12 | 14% |
| **Total** | | **84** | **100%** |

Reading the shape of the collection: 49 of 84 skills (58%) are Android-side
(CAT-01–CAT-07 minus CAT-05's compliance end, roughly); 12 are Cloudflare;
9 are design; 6 are guardrails; 5 are method; 3 are backend skills for
backends the repo does not have. The taxonomy makes that imbalance visible
instead of hiding it — CAT-11's thinness is a prompt for Stage 3 (quarantine
or rewrite), not a reason to invent members.

## 3. Cross-skill linking and dependency policy

### 3.1 Relationship kinds

Every cross-skill statement in a skill MUST use one of these kinds, labelled
as such. Plain-text mentions without a kind are treated as *overlaps* by
default (the weakest claim).

| Kind | Meaning | When to use | Example [VERIFIED] |
|---|---|---|---|
| **Requires** (hard) | The workflow cannot run without the other skill's content. | Rare. Only when the step is genuinely delegated. | `antislop-code` "Load with the core" (`antislop`) — the only stated hard load order in the collection. |
| **Hands off to** (soft) | Scope boundary; the other skill owns the next step. | The normal case. | `compose-animations` → `jetpack-compose-performance` for deep recomposition diagnosis (after the §3.2 retarget). |
| **Overlaps with** | Same topic family; boundary statement needed in both skills. | Cluster members (see §4). | `wrangler` vs `wrangler-coder`; five android-security skills. |
| **Prerequisite** | Knowledge or setup the agent needs first, not a skill to load. | Version/tool prerequisites. | `media3-*` skills naming a Media3 version (the version is the prerequisite, not a skill). |
| **External** | Named capability not installed in this repo. | Must be labelled; never linked as if local. | `superpowers:*`, `ace:*`, `cf-cli` as a skill. |

**Rules:**

1. Link only to skills that exist, by exact directory name, with a relative
   link (`../<name>/SKILL.md`). A paraphrased name is an unresolvable link.
2. Never invent a skill name. If the ideal neighbour does not exist, write the
   behaviour inline (short) or record a Stage 7 future-skill candidate.
3. A *Requires* link MUST be justified in the skill (one sentence: what the
   other skill provides that this one cannot). Unjustified *Requires* is
   downgraded to *Hands off to* in review.
4. No circular handoffs: A → B → A with no terminating step is a defect.
   The terminating skill or the stop condition must be named.
5. External references MUST be labelled "external, not installed" with the
   in-repo equivalent (or "no in-repo equivalent"). An unlabelled external
   name is a broken link with better manners.
6. A skill MUST NOT require a skill that requires it back (circular *Requires*).
7. Fix links before restructuring (documentation standard §5, rule 6).

### 3.2 Dead-link register — every missing target found in Stages 0–1

[VERIFIED] Stage 0 found 8 entrypoints with broken local links; Stage 1
confirmed the pattern runs through supporting files (30 findings contain
"does not exist"; 17 name a missing skill). This register is the complete
list to work from in Stages 3–4. **Disposition** is a recommendation for
Stage 3 to confirm, not a decision taken here — except where marked
[VERIFIED] because the target demonstrably exists under a different name or
as a file.

| # | Missing target (as cited) | Cited by | Disposition (recommended) |
|---|---|---|---|
| 1 | `compose-performance` | `compose-animations` (×2), `compose-state-and-effects` | **Retarget → `jetpack-compose-performance`** [VERIFIED: nearest and only Compose-performance skill in the repo] |
| 2 | `compose-focus-navigation` | `compose-state-and-effects`, `compose-ui-testing-patterns` | **Drop or fold** — no in-repo equivalent. Stage 3: either inline the focus-navigation guidance into `compose-state-and-effects` / `compose-component-design`, or record a Stage 7 future skill. Do not link to it meanwhile. |
| 3 | `android-ci-cd-expert` | `android-security-hardened` | **Retarget → `kotlin-android-ci`** (CI/CD expertise for this repo) |
| 4 | `cloudflare-one`, `cloudflare-one-migrations` | `cloudflare` (plain text), `gateway-workers` (link) | **Drop the skill links; link docs only** — Cloudflare One/Access guidance must point at official docs, not at a skill that was never vendored |
| 5 | `nextjs-on-cloudflare` | `cloudflare` | **Drop** — no Next.js surface in this repo |
| 6 | `security-auditor` | `mobile-security-coder` ("When to Use vs Security Auditor" triage) | **Remove the routing**; point at the real audit skills (`android-intent-security`, `android-permissions-security`) — D-17 |
| 7 | `root-cause-tracing` (cited as a skill) | `investigation-mode` (required sub-skill) | **Retarget to a file, not a skill** [VERIFIED: `root-cause-tracing.md` exists at `.agents/skills/systematic-debugging/root-cause-tracing.md` and is linked from that skill's SKILL.md:112,281]. Change the reference to a relative file link and the *Requires* to a *Hands off to* `systematic-debugging`. Same treatment for `investigation-mode`'s other two required sub-skills (see #9). |
| 8 | `uncertainty-verification`, `task-direction-approval` | `investigation-mode` | **Drop or inline** — no in-repo equivalent; the verified-plan behaviour can be inlined (Stage 3) |
| 9 | `superpowers:test-driven-development`, `superpowers:verification-before-completion`, `superpowers:using-git-worktrees`, `superpowers:subagent-driven-development`, `superpowers:executing-plans` | `systematic-debugging` (D-59), `writing-plans` (D-97), `android-testing` context | **Retarget to in-repo equivalents:** test-first → `android-testing`; verification-before-completion → inline a verification checklist (or `requesting-code-review`); plans/execution → `writing-plans` + the actual execution mechanism in this environment. Label `superpowers:*` as external, not installed, wherever it remains mentioned. (`requesting-code-review`'s `superpowers` problem is the save path, row 21, not a skill name.) |
| 10 | `ace:systematic-debugging`, `ace:test-driven-development`, `superpowers:systematic-debugging` | `android-debugging` (ADB-2), `android-testing` context | **Retarget → `systematic-debugging`** (local skill, 284 lines) and state the division of labour (Android-specifics vs discipline) |
| 11 | `cf-cli` (as a skill) | `cloudflare` (CLI-selection section), `workers-development` (D-81), `wrangler` (D-78 context) | **Retarget → `wrangler`** — the repo's gateway uses `wrangler dev` (`backend/ai-gateway/package.json:8`); `cf dev` / Local Explorer / Cloudflare MCP are not installed here. A `cf-cli` skill is a Stage 7 candidate only if a `cf` project appears. |
| 12 | `android-compose-foundations`, `android-compose-performance` | `android-coil-compose` (ACC-2, "Handoff Shortlist") | **Retarget → `jetpack-compose-performance`** (performance) and `compose-state-and-effects` / `compose-component-design` (foundations) |
| 13 | `android-compose-accessibility`, `android-testing-ui` | `android-ui-states-validation` (B-android-ui-states-validation-2) | **Retarget → `android-accessibility`** and **`android-testing`** |
| 14 | `incremental-implementation`, `spec-driven-development`, `shipping-and-launch`, `test-driven-development`, `ci-cd-and-automation` | `android-e2e-verification` (E2E-2) | **Retarget → `writing-plans`, `android-testing`, `release-pipeline`, `kotlin-android-ci`** (whichever actually covers each point) or drop |
| 15 | `cloudflare-worker-deployment`, `hono-authentication`, `hono-d1-integration`, `hono-r2-integration`, `cloudflare-d1-migrations-and-production-seeding`, `cloudflare-r2-bucket-management-and-access`, `cloudflare-observability-logging-monitoring` | `cloudflare-security-hardening` ("Interaction With Other Skills", 7 skills, none exist) | **Retarget → `cloudflare-worker-dev`, `cloudflare-deploy`, `workers-best-practices`** or drop |
| 16 | `media3-video-playback`, `media3-workmanager-offline-ops`, `streaming-media-architecture` | `media3-*` skills (prerequisites) | **Drop as prerequisites** (Stage 3) or record as Stage 7 future skills. No in-repo equivalent; a prerequisite that does not exist blocks the workflow. |
| 17 | `android-security.md`, `INDEX-sections.md` | `android-security-hardened/references/android-security-ninja-quick.md` (20+ links) | **Retarget → `android-security-ninja.md`** [VERIFIED: the real file in the same directory]; restore or drop `INDEX-sections.md` (ASH-1) |
| 18 | `API_RULES.md` | `api-endpoint-creator` | **Moot if quarantined** (Critical finding). If the skill is rewritten, the reference goes with the rewrite. |
| 19 | `03-PROMPT-BERTAHAP.md` | root skill `SKILL.md:18`; also `02-KATALOG-FITUR.md` | **Restore from history/project records or remove the reference** and inline the phase order (R00-1). The phased work order is the root skill's own §10 step 1 — it cannot dangle. |
| 20 | `../../references/android-cli-reference.md` | `android-accessibility` (Step 11, "No device needed") | **Retarget → `android-cli` skill** (documents `layout`, `screen`, `studio render-compose-preview`) — AAC-1. Resolved from the skill directory, `../../` is `.agents/`, where no such file exists. |
| 21 | `docs/superpowers/plans/YYYY-MM-DD-<feature>.md` | `writing-plans` (D-98), `requesting-code-review` (D-50) | **Repo decision, not a link fix:** retarget the save path to an existing plans location, or deliberately create `docs/superpowers/plans/`. Do not leave a save path that does not exist. |
| 22 | `references/android/build/releases/agp-9-0-0-release-notes.md`, `references/android/build/migrate-to-built-in-kotlin.md` | `agp-9-upgrade` (Steps 2–3) | **Restore from upstream Google skill or rewrite** Steps 2–3 to link official online release notes and inline key breaking changes (AGP-1) |
| 23 | `references/kv-patterns.md`, `references/durable-objects.md`, `references/debugging.md` | `cloudflare-worker-dev` (References section) | **Create the files or remove the section** (B-cloudflare-worker-dev-1) — the skill has no `references/` directory at all |
| 24 | `path/to/screenshot` (placeholder link) | `android-cli` | **Replace with a real path or drop** (Stage 0 §5.1) |
| 25 | `frameworks-on-cloudflare`, `cloudflare-app-bootstrap`, `agents-sdk`, `sandbox-*`, `artifacts`, `basin`, `k2`, `flagship`, `turnstile-spin`, `cloudflare-email-service`, `web-perf` (~15 names) | `cloudflare` (product table) | **Annotate which named skills are actually installed** — only `workers-best-practices`, `wrangler`, `durable-objects`, `workers-profiling`, `gateway-workers` exist among those named. The table's hedge ("sibling skills are optional") mitigates but does not fix the sending of agents to look for uninstalled skills. |

### 3.3 Missing-file references inside skills (same-skill, for completeness)

Covered in the register above (#17, #22–#24) and in Stage 0 §5.1 / Stage 1.
The rule is the same: a link to a file that does not exist is fixed by
restoring the file, re-pointing the link, or removing the link — never by
leaving it.

### 3.4 Dependency policy — what "depends on" is allowed to mean

- **Hard dependencies SHOULD be rare.** The collection works today with
  almost no hard dependencies (Stage 0 §4.1: no Markdown link to an existing
  sibling skill anywhere; only self-mentions and one `metadata.pairs-with`).
  That is a strength, not a gap: a skill that can be used alone is a skill
  that can be used.
- **A new hard dependency needs a reason in the skill text.** "Load X first"
  without saying what X provides is not a reason.
- **The root skill depends on nothing; everything may depend on it.** The
  root skill (`harimu-android-dev`) is the authority other skills defer to on
  architecture, DI, and dependency rules. It MUST NOT depend on any specialist
  skill — it would create a cycle through the whole collection.
- **Guardrail loading is the exception.** CAT-10 (`antislop` family) is
  designed to load together; its internal "Load with the core" order is the
  model for how a load order is stated (explicit, in the description and the
  body).
- **No skill may depend on a skill in a category the repo does not use.**
  (E.g. a Compose skill must not require a KMP skill; a Worker skill must not
  require a Hono skill.)

## 4. Overlap clusters — noted, not decided

[VERIFIED] Stage 0 name/description families, confirmed as topic overlaps in
Stage 1. **No merge is proposed here.** Merges and splits are Stage 3 work,
decided on content evidence, never on name similarity alone. For each cluster,
the table states what Stage 3 must determine.

| Cluster | Skills | What Stage 3 must determine |
|---|---|---|
| antislop (6) | `antislop`, `antislop-code`, `antislop-copywriting`, `antislop-human`, `antislop-layoutmobile`, `antislop-ui` | Keep as a family (stated load order works). Only `antislop-layoutmobile`'s web framing needs a scope decision. |
| cloudflare / workers (12) | CAT-12, all 12 | Boundaries between `cloudflare` (selection) / `cloudflare-deploy` (deploy) / `cloudflare-worker-dev` (code) / `wrangler` vs `wrangler-coder` (CLI vs scaffolding). `wrangler` vs `wrangler-coder` and `cloudflare` vs `cloudflare-deploy` vs `cloudflare-worker-dev` are distinct until proven otherwise. |
| compose (6 + 1) | `compose-animations`, `compose-component-design`, `compose-multiplatform-patterns`, `compose-state-and-effects`, `compose-ui-testing-patterns`, `jetpack-compose-performance` (+ `android-accessibility` as neighbour) | Whether `compose-multiplatform-patterns`' Android-applicable parts belong here and the KMP parts are split out or scoped as future-use. |
| android-security (5) | `android-intent-security`, `android-permissions-security`, `android-security-best-practices`, `android-security-hardened`, `mobile-security-coder` | Boundary statements per skill (see CAT-05 selection rule); the `security-auditor` triage must go. |
| media3 (4) | `media3-inspector-metadata-thumbnails`, `media3-test-utils-robolectric`, `media3-transformer-editing`, `media3-video-effects-lottie-muxer` | Whether four rules-only checklists stay separate or gain a shared workflow/verification spine. Pin fix (1.10.1 → 1.6.1) comes first regardless. |
| design-core (3) | `design-intelligence`, `design-system`, `design-workflow` | Token bootstrapping vs token architecture vs workflow — three genuinely different jobs; likely keep, with boundary statements. |
| api (3) | `api-and-interface-design`, `api-endpoint-creator`, `api-security-hardening` | `api-endpoint-creator`'s fate (Critical) dominates this cluster; the other two are unrelated in practice (in-app interfaces vs server hardening). |
| ux (2) | `ux-usability-foundations`, `ux-writing-content-design` | Usability principles vs copy — distinct; keep, with the Compose-mapping gap fixed in both. |
| accessibility (2) | `accessibility-inclusive-design`, `android-accessibility` | Design critique vs implementation — the split must be stated in both skills (see CAT-03). |
| android-permissions (2) | `android-permissions-activity-results`, `android-permissions-security` | Runtime permission UX vs permission/IPC security audit — distinct jobs sharing a word; keep, with the boundary stated. |

## 5. Validation — taxonomy coverage (84/84)

**Method:** every skill name from the Stage 0 inventory was assigned exactly
one primary category above. The full assignment list below is the checkable
record; it was verified against `ls .agents/skills` (83 directories) plus the
root skill. **Skills that fit no category: none.**

```
# CAT-01 (1)
harimu-android-dev
# CAT-02 (12)
android-background-work, android-cli, android-coil-compose,
android-data-persistence, android-kotlin-coroutines,
android-media-files-sharing, android-navigation-deeplinks,
android-permissions-activity-results, android-ui-states-validation,
api-and-interface-design,
kotlin-tooling-immutable-collections-0-5-x-migration,
source-driven-development
# CAT-03 (7)
android-accessibility, compose-animations, compose-component-design,
compose-multiplatform-patterns, compose-state-and-effects,
compose-ui-testing-patterns, jetpack-compose-performance
# CAT-04 (8)
android-benchmark-comparison, android-e2e-verification,
android-performance-observability, android-profiler, android-testing,
anr-audit-and-fix, media3-test-utils-robolectric,
observability-and-instrumentation
# CAT-05 (7)
android-intent-security, android-permissions-security,
android-security-best-practices, android-security-hardened,
mobile-security-coder, play-store-review, privacy-and-declarations
# CAT-06 (6)
ffmpeg, google-mobile-ads-validate, litert-runtime,
media3-inspector-metadata-thumbnails, media3-transformer-editing,
media3-video-effects-lottie-muxer
# CAT-07 (8)
agp-9-upgrade, dependency-conflict-resolver, gradle-build-performance,
gradle-kotlin-dsl-doctor, identity-and-signing, kotlin-android-ci,
r8-analyzer, release-pipeline
# CAT-08 (5)
android-debugging, investigation-mode, requesting-code-review,
systematic-debugging, writing-plans
# CAT-09 (9)
accessibility-inclusive-design, design-intelligence, design-system,
design-workflow, impeccable, mobile-design, ui-visual-composition,
ux-usability-foundations, ux-writing-content-design
# CAT-10 (6)
antislop, antislop-code, antislop-copywriting, antislop-human,
antislop-layoutmobile, antislop-ui
# CAT-11 (3)
api-endpoint-creator, api-security-hardening,
kotlin-backend-jpa-entity-mapping
# CAT-12 (12)
cloudflare, cloudflare-deploy, cloudflare-security-hardening,
cloudflare-worker-dev, cloudflare-workers-ai, durable-objects,
gateway-workers, workers-best-practices, workers-development,
workers-profiling, wrangler, wrangler-coder
# Total: 1+12+7+8+7+6+8+5+9+6+3+12 = 84
```

**Deliberate placements a reader might question** (recorded so Stage 3 does
not "fix" them by moving skills on a hunch):

- `android-accessibility` in CAT-03, not with `accessibility-inclusive-design`
  (CAT-09): implementation vs design critique; the boundary is the point.
- `media3-test-utils-robolectric` in CAT-04, not CAT-06: it is a testing
  skill about Media3, and its verification role matters more than its topic.
- `api-and-interface-design` in CAT-02, not CAT-11: in-app layer interfaces,
  not a server API.
- `android-debugging` in CAT-08, not CAT-04: it is the Android layer of the
  debugging *method* (systematic-debugging's discipline), while CAT-04 owns
  proving/verification tooling.
- `play-store-review` and `privacy-and-declarations` in CAT-05, not CAT-07:
  they are compliance gates on the security/privacy side of shipping, and
  their natural handoff partners are the security skills.
- `api-endpoint-creator` stays in CAT-11 even though it is quarantined: the
  taxonomy describes what the skill *is*, not whether it is usable. Its fate
  is a Stage 3 decision; the category does not change until then.

## 6. How to use this taxonomy

- **Agent selection (until Stage 9 writes the selection guide):** match the
  task to a category by its trigger words, then to a skill by §1.2 of that
  skill. When two skills in one category both match, the category's selection
  rule (where present) decides; where no rule exists yet, read both
  descriptions and pick the narrower scope — and record the ambiguity for
  Stage 3.
- **Adding a skill (Stage 7 rules apply):** verify the use case is not already
  handled; assign exactly one primary category from §1; name its hub and its
  handoffs; check the dead-link register before citing any neighbour.
- **Changing a category:** categories change only when the skills change
  (a merge, a split, a retirement). Do not re-taxonomise on taste.
