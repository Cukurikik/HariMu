# 09 — Skill Selection Guide

**Stage:** 9 — Documentation, Index & Maintenance System.
**Date:** 2026-11-30 (WIB). **Repository:** `Cukurikik/HariMu`, branch `main`.
**Companions:** `../INDEX.md` (the catalogue), `../STANDARDS/02_SKILL_TAXONOMY_AND_RELATIONSHIPS.md`
(12 categories, hubs, selection rules, dead-link register),
`../AUDIT/08_CONFLICTS_DUPLICATION_AND_LINK_CHECK.md` (§4 handoff map).
**Status:** guidance for agents. Nothing in this file is enforced by any
loader — no loader exists in this repo (see the maintenance policy §1).
When this guide and a skill's own "When to use" disagree, the skill's
own text wins for that skill; report the disagreement for the next audit.

## 1. The decision procedure

Follow the steps in order. Stop at the first step that gives a single
skill; if two skills still match, use the tie-breakers in §2.

### Step 0 — Is this HariMu work at all?

If the task touches HariMu architecture, a new tool, a media engine,
the AI gateway, storage, UI, testing, or release, load the root skill
first: **`harimu-android-dev`** (`./SKILL.md`). It is the authority on
architecture, DI (manual `AppContainer`, no Hilt), dependency rules,
and the tool catalogue (`02-KATALOG-FITUR.md`). It does not replace
specialist skills — it frames them. If the task is not HariMu work
(generic Cloudflare, generic design, generic method), skip to Step 1
without it.

### Step 1 — Read the task's trigger words, not the skill names

Match the task to a skill's frontmatter `description` — that is the
text a loader reads first, and it is what the catalogue (`../INDEX.md`)
lists for all 84 skills. A skill whose description names your task is
a candidate; a skill whose name merely resembles it is not. Example:
"focus/keyboard traversal" matches `android-accessibility` (focus order)
and the inlined guidance in `compose-state-and-effects` — it does
**not** match a `compose-focus-navigation` skill, because no such skill
exists (it was merged into `compose-state-and-effects` in Stage 5; do
not route to it).

### Step 2 — Narrow by category

Find the task's category in the taxonomy (12 categories, `../STANDARDS/02_SKILL_TAXONOMY_AND_RELATIONSHIPS.md` §1–§2):

| # | Category | Count | Hub(s) |
|---|---|---:|---|
| CAT-01 | HariMu project core | 1 | `harimu-android-dev` |
| CAT-02 | Android platform engineering | 12 | `android-data-persistence`, `android-kotlin-coroutines` |
| CAT-03 | Jetpack Compose UI | 7 | `jetpack-compose-performance` |
| CAT-04 | Android testing, verification & performance | 8 | `android-testing`, `android-profiler` |
| CAT-05 | Android security, privacy & compliance | 7 | none yet — boundaries still open (A-10, D-20) |
| CAT-06 | Media, on-device AI & ads | 6 | — |
| CAT-07 | Build, CI & release | 8 | `kotlin-android-ci`, `release-pipeline` |
| CAT-08 | Debugging & engineering method | 5 | `systematic-debugging` |
| CAT-09 | Design, UX & content | 9 | `mobile-design`, `design-system` |
| CAT-10 | Quality guardrails / anti-slop | 6 | `antislop` (core) |
| CAT-11 | Backend & API | 3 | — (1 skill quarantined) |
| CAT-12 | Cloudflare edge platform | 12 | `cloudflare` (router), `wrangler`, `workers-best-practices` |

A task about *proving* behaviour belongs in CAT-04 even when the
behaviour is Compose or Media3; a task about *writing* the UI test
belongs in CAT-03 (`compose-ui-testing-patterns`); a task about
*choosing* the test shape belongs in `android-testing`.

### Step 3 — Apply the category's selection rule

Where the taxonomy states a selection rule for the category, it
decides between members. The rules are quoted in §3 below (they live
in the taxonomy; this guide summarises them and points at the live
router where one exists). Where no rule exists, read both candidate
descriptions and pick the narrower scope — and record the ambiguity
for the next audit instead of guessing silently.

### Step 4 — Check status before loading

Look at the catalogue's **Stage 8** and **Remediation** columns:

- **QUARANTINED** (`api-endpoint-creator`): do not load, do not follow.
  Its stack (Micronaut/PostgreSQL/Exposed/Arrow) does not exist in
  this repo. The real backend is `backend/ai-gateway`, a plain
  TypeScript Cloudflare Worker — that work belongs to CAT-12.
- **ISSUES** (7 skills): usable, but read the open defect first
  (defect IDs are in the Stage 8 column; detail in
  `09_DEFERRED_IMPROVEMENTS.md` §1). Example:
  `cloudflare-workers-ai` still teaches Hono in
  `references/best-practices.md` (M-1) while the rest of the skill is
  plain-Worker — trust the `SKILL.md` and templates, not that file.
- **PASS (decision)** (3 skills): the skill is a rules-only checklist
  pending a decision (Media3 spine, D8-08 boundary) — it will not give
  you a workflow. Do not invent the missing workflow from it.

### Step 5 — Load the skill, then follow its handoffs

Load the chosen skill's `SKILL.md` and follow *its* workflow and
handoff lines, not this guide's summary. Cross-skill handoffs in this
collection are one-way routings with a named terminating step; no
circular handoff exists (verified Stage 8, conflicts file §4). If a
skill routes you to a skill that does not exist, that is a defect —
stop, note it, and answer from the skill you have (or from the
Compose/Android API itself for `@ReadOnlyComposable` and focus
questions — see L-3/M-5 in the deferred list). Never invent the
missing skill's content.

### Step 6 — Guardrails load together; nothing else loads by default

The six `antislop*` skills (CAT-10) are the one family designed to
load together: `antislop` core first, satellites "Load with the core".
No other category gets an always-on default. A skill that wants
always-on status must justify it in a future stage, not assert it.

## 2. Tie-breakers (when two skills both match)

1. **Narrower scope wins.** `android-intent-security` (intent/component
   attacks) beats `android-security-best-practices` (general hardening)
   for an intent-redirection audit.
2. **The skill that names the repo's real stack wins.** A skill that
   says "generic reference — not in this repo" about its own examples
   (e.g. `api-and-interface-design` on Retrofit) loses to a skill
   written against the real code for the same task.
3. **Implementation vs design critique.** Design-level accessibility
   critique → `accessibility-inclusive-design` (CAT-09); implementation
   (Compose semantics, TalkBack, touch targets) → `android-accessibility`
   (CAT-03). Same split for UX: principles → `ux-usability-foundations`,
   copy → `ux-writing-content-design`.
4. **Router over memory.** For Cloudflare, the `cloudflare` router's
   "Which of the 12 Cloudflare/workers skills?" section decides — do
   not choose from memory among the 12 (see §4).
5. **If still tied, read both descriptions and pick the one whose
   "When NOT to use" does not exclude your task.** If both include it,
   load the hub skill of the category and let its handoff decide.

## 3. Common task → skill mappings

Grounded in the real skills and the taxonomy's selection rules. "Also
see" is a handoff, not a second load — load the first skill, follow
its pointer.

### HariMu app work

| Task | Load | Also see |
|---|---|---|
| Any task touching HariMu architecture, a new tool, or the tool catalogue | `harimu-android-dev` (root) | `02-KATALOG-FITUR.md` for counts |
| Room / DataStore / offline-first storage, migrations, Paging3 | `android-data-persistence` | `api-and-interface-design` for layer interfaces |
| Coroutines, Flow, StateFlow, concurrency | `android-kotlin-coroutines` | — |
| WorkManager, foreground services, exact alarms, Doze | `android-background-work` | — |
| Navigation graphs, back stack, deep links, app links | `android-navigation-deeplinks` | — |
| Runtime permissions, Activity Result APIs, capability-gated UX | `android-permissions-activity-results` | `android-permissions-security` for the security audit of the same surface |
| Files, media, pickers, FileProvider, share sheet | `android-media-files-sharing` | — |
| Images in Compose (Coil `AsyncImage`) | `android-coil-compose` | — |
| Empty / loading / error / offline UI states | `android-ui-states-validation` | — |
| Interfaces between layers (Repository, UseCase, API client), data contracts | `api-and-interface-design` | Generic Retrofit examples are labelled not-in-repo; Room/DAO parts apply |
| Kotlin `immutable-collections` 0.5.x migration | `kotlin-tooling-immutable-collections-0-5-x-migration` | Adoption deferred — the library is not in the repo; the skill is migration guidance, not a live migration |
| Writing code from a spec / source-first development | `source-driven-development` | `writing-plans` for the plan itself |

### Compose UI

| Task | Load | Also see |
|---|---|---|
| Compose state, remember, hoisting, `LaunchedEffect`/`DisposableEffect`, Flow collection | `compose-state-and-effects` | Focus guidance is inlined here (§73); there is no focus-navigation skill |
| Compose animation (`AnimatedVisibility`, `animate*AsState`, transitions, `AnimatedContent`) | `compose-animations` | `jetpack-compose-performance` for deep recomposition diagnosis |
| Reusable component APIs (modifiers, slots, content parameters) | `compose-component-design` | Its `references/modifier-layout.md` for `@ReadOnlyComposable` contract guidance — do not route that question to `jetpack-compose-performance` (L-3) |
| Compose performance, recomposition, baseline profiles | `jetpack-compose-performance` | `android-profiler` for trace-level diagnosis |
| Compose UI tests, screenshot tests, semantics assertions | `compose-ui-testing-patterns` | `android-testing` for choosing the test shape |
| Compose Multiplatform / KMP UI patterns | `compose-multiplatform-patterns` | KMP-only scope — this repo is Android-only; Android-applicable parts only |
| Android accessibility implementation (TalkBack, semantics, focus order, touch targets) | `android-accessibility` | `accessibility-inclusive-design` for design-level critique |

### Testing, verification & performance

| Task | Load | Also see |
|---|---|---|
| Choosing a test shape, test-first (RED-GREEN-REFACTOR), Compose test dispatching | `android-testing` | Its focus row points at `jetpack-compose-performance`, which has no focus content (M-5) — use `compose-state-and-effects` / `android-accessibility` instead |
| End-to-end proof on a device (implement → run → assert) | `android-e2e-verification` | Maestro is NOT adopted (D-MAESTRO) — re-scoped to instrumented tests + `android screen`/`layout` |
| Comparing benchmark configurations / inconsistent rankings | `android-benchmark-comparison` | `android-profiler` for trace analysis; standalone-vs-fold decision open (D-BENCH) |
| Recording / analysing Perfetto traces, CPU, memory, startup, ANR | `android-profiler` | `android-benchmark-comparison` for configuration comparison |
| Startup / rendering / memory / jank / vitals measurement | `android-performance-observability` | Macrobenchmark / Baseline Profile rungs are aspirational, not present |
| Crash / log / observability wiring (Crashlytics, Timber) | `observability-and-instrumentation` | Adoption undecided (D-24) — Steps 1/3/4 are labelled "adoption required", not runnable |
| ANR risk scan / ANR stack-dump triage | `anr-audit-and-fix` | `android-profiler` for Perfetto traces (not ANR dumps) |
| Media3 testing with Robolectric | `media3-test-utils-robolectric` | Rules-only checklist; shared Media3 spine decision open (C8-02) |

### Security, privacy & compliance

| Task | Load | Also see |
|---|---|---|
| Intent / component attacks, Intent Redirection, manifest audit | `android-intent-security` | `android-permissions-security` for the shared `SecureBoundService`/Binder material (ownership undecided, D-APS) |
| Permissions / IPC audit, custom permissions, Binder caller checks | `android-permissions-security` | Same D-APS note as above |
| General hardening (biometrics, encryption, Keystore, secrets, network trust) | `android-security-hardened` | `android-security-best-practices` for the guidance-level view; the boundary between them is still open (A-10) |
| App security guidance (secrets, storage, network, exported components, least privilege) | `android-security-best-practices` | — |
| Secure-coding review / implementation of security fixes | `mobile-security-coder` | It states the split (implementation vs audit) but the audit skills carry no reciprocal line yet (D8-08 / D-20) |
| Play Store submission / review | `play-store-review` | `privacy-and-declarations` for data safety / privacy labels |
| Privacy labels, data safety, declarations | `privacy-and-declarations` | — |

### Media, on-device AI & ads

| Task | Load | Also see |
|---|---|---|
| Media3 metadata / thumbnails / inspector | `media3-inspector-metadata-thumbnails` | Rules-only; Media3 pinned 1.6.1 in this repo |
| Media3 trim / transcode / export | `media3-transformer-editing` | Rules-only; spine decision open (D8-01) |
| Media3 effects / Lottie / muxer | `media3-video-effects-lottie-muxer` | Rules-only; spine decision open (D8-02) |
| Media transformation outside the app (convert, resize, compress, extract audio) | `ffmpeg` | Platform-limits table needs re-verification before publishing (C8-17) |
| On-device ML inference | `litert-runtime` | LiteRT is NOT adopted in this repo — guidance only |
| Google Mobile Ads SDK validation | `google-mobile-ads-validate` | GMA SDK is NOT in the repo — pre-launch audit guidance only; SKAdNetwork set not re-fetched (C8-18) |
| Media3 video playback guidance | — (no skill) | Deferred candidate `media3-video-playback` — create only on a demonstrated gap; the four Media3 skills cover their niches |

### Build, CI & release

| Task | Load | Also see |
|---|---|---|
| AGP 9 upgrade / migration | `agp-9-upgrade` | Repo already on AGP 9.1.1 — post-migration; use for reference, not for a migration that already happened |
| Slow Gradle builds, configuration cache, kapt→KSP, CI build times | `gradle-build-performance` | `gradle-kotlin-dsl-doctor` for broken `build.gradle.kts` |
| Broken / incompatible Gradle Kotlin DSL build | `gradle-kotlin-dsl-doctor` | `dependency-conflict-resolver` for classpath conflicts |
| Gradle / Spring classpath conflicts, version drift, linkage errors | `dependency-conflict-resolver` | Spring-framed; apply the diagnosis method, not the Spring specifics |
| CI pipelines for Android/Kotlin (GitHub Actions) | `kotlin-android-ci` | Repo CI uses bare `gradle` (no `gradlew` wrapper) and `HARIMU_KEYSTORE_*` / `releaseConfig` for signing — the §4 example still shows generic names (C8-07) |
| Signing, keystores, identity | `identity-and-signing` | — |
| R8 / shrinking analysis | `r8-analyzer` | — |
| Release path (tracks, staged rollout, kill-switch) | `release-pipeline` | Kill-switch host undecided (D-46) — §6 is a design, not a procedure |

### Debugging & method

| Task | Load | Also see |
|---|---|---|
| Stuck after repeated failures; need a hard stop + evidence/options loop | `investigation-mode` | `systematic-debugging` for root-cause techniques (`root-cause-tracing.md` lives there) |
| Any bug, before proposing a fix | `systematic-debugging` | `android-debugging` for Android-specific diagnostics |
| Android-specific diagnostics (crashes, ANRs, obfuscated traces, wrong on-screen state) | `android-debugging` | Division of labour with `systematic-debugging` is stated on both sides |
| Multi-step work, before touching code | `writing-plans` | Plans save to `.kilo/plans/YYYY-MM-DD-<feature-name>.md` (D-PLANS); `docs/superpowers/plans/` does not exist — do not write there |
| Work complete — verify before merging | `requesting-code-review` | Same D-PLANS save path as `writing-plans` |

### Design, UX & content

| Task | Load | Also see |
|---|---|---|
| Mobile product design / flows / platform conventions | `mobile-design` | The "Choosing between the design skills" block (shared by the four design skills) for the split |
| Critique or polish of an existing interface | `impeccable` | Step 1 is gated: first-run engine-binary download-and-execute undecided (D-IMPEC, C8-03) |
| Design tokens / component specs / slides | `design-system` | Slide System section is reference-only / external to HariMu (fixed-as-scoped); scripts are non-executable, pytest unrunnable (C8-04) |
| Bootstrapping tokens from project context | `design-intelligence` | Emits Tailwind/CSS — this repo has no Tailwind/CSS; take the tokens, not the output format |
| Anti-generic design guidelines / UI prototypes / design-system setup | `design-workflow` | — |
| Visual composition of a screen | `ui-visual-composition` | Web/HTML-framed; map to Compose semantics yourself |
| Usability principles | `ux-usability-foundations` | Web/HTML-framed; same mapping gap |
| Copy / microcopy / UX writing | `ux-writing-content-design` | Rules apply to the prose this repo ships (Indonesian in-app strings, Play listing copy) |
| Design-level accessibility critique | `accessibility-inclusive-design` | Implementation → `android-accessibility` (CAT-03) |

### Quality guardrails

| Task | Load |
|---|---|
| Any code, UI, copy, or layout work — always-on filter against generic AI output | `antislop` (core) + the relevant satellite(s): `antislop-code` (comments), `antislop-ui` (visual), `antislop-layoutmobile` (layout; 44px is web — Android needs 48dp), `antislop-human` (contrast/keyboard/focus), `antislop-copywriting` (prose) |

### Backend & API

| Task | Load | Also see |
|---|---|---|
| New API endpoint / CRUD operation | **Do not load `api-endpoint-creator`** — quarantined (D-API). The real backend is `backend/ai-gateway` (TypeScript Worker) | `cloudflare-worker-dev` (CAT-12) for Worker code |
| REST API security hardening (auth, rate limiting, validation, headers) | `api-security-hardening` | `cloudflare-security-hardening` for the Worker-native version — the two share a near-identical Worker-native section by design (I-3) |
| JPA / Spring entity mapping | `kotlin-backend-jpa-entity-mapping` | JPA/Spring does not exist in this repo — guidance only, adoption deferred |

## 4. The Cloudflare 12-skill router

For **any** Cloudflare/Workers task, the router is the skill
**`cloudflare`** (`.agents/skills/cloudflare/SKILL.md`), section
"Which of the 12 Cloudflare/workers skills?". It names all 12 CAT-12
skills, and each of the other 11 carries a pointer back to that
section (verified Stage 8: pointer lines present in all 11). Start
there — do not pick among the 12 from memory. The router's own
summary, verified against the taxonomy CAT-12 selection rule:

| Task | Router sends you to |
|---|---|
| Which Cloudflare product? / architecture & product selection / Cloudflare error page or 52x / 1xxx / 403 triage | `cloudflare` (itself) |
| Deploy / host / publish / set up a project on Cloudflare | `cloudflare-deploy` |
| Write Workers / KV code | `cloudflare-worker-dev` |
| Stateful per-entity coordination (chat rooms, games, per-user state) | `durable-objects` |
| CLI commands | `wrangler` |
| New-Worker scaffolding + D1 / R2 / KV / Queues (worked examples, command library) | `wrangler-coder` |
| Production hardening (Worker-native, not Hono) | `cloudflare-security-hardening` or `workers-best-practices` |
| Local dev / debug | `workers-development` |
| CPU / memory profiling | `workers-profiling` |
| AI inference (LLM, image generation, embeddings, RAG) | `cloudflare-workers-ai` |
| Gateway Forward action (GatewayMiddleware entrypoint) | `gateway-workers` |
| The `cf` CLI (non-Wrangler projects) | No skill — follow the Cloudflare docs link in the router. `cf-cli` does not exist in this repo (deferred candidate; revisit if a `cf` project appears) |

Known router gaps (open, see the deferred list): several product-table
rows name not-installed skills inline without a qualifier (L-10);
`cloudflare/references/` (129 files) has no `INDEX.md` (L-17);
`cloudflare-worker-dev`'s `pairs-with` names 4 nonexistent skills
(M-2) and its CORS template defaults to `*` (M-3).

## 5. What to do when no skill fits

1. Check the deferred candidates first — `cf-cli` and
   `media3-video-playback` are deferred, not rejected, and the deferred
   list states what would unblock each. Do not create a skill on the
   spot for a one-off task.
2. Check the rejected list before proposing a skill — `media3-workmanager-offline-ops`,
   `streaming-media-architecture`, and a `security-auditor` triage
   skill were rejected with evidence; re-opening needs new in-repo
   evidence, not a new argument.
3. If the task is genuinely uncovered, do the work from the root skill
   + the in-repo code, and record the gap (task, what was missing,
   what you did instead) for the next audit — a demonstrated gap is
   the only justification Stage 7 accepts for a new skill.
4. Never route to a skill name you have not verified exists. The
   dead-link register (taxonomy §3.2) lists 25 missing targets found
   in Stages 0–1; most are fixed or labelled, but the register is the
   check before citing any neighbour.
