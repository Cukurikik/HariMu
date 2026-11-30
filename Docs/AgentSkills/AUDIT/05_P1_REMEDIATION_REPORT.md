# 05 — P1 Remediation Report (Stage 5, Batch 2) — Consolidated

**Stage:** 5 — Remediate P1 Batch 2 (23 P1 skills + Stage 4 top-up + `skills-lock.json` completion).
**Date:** 2026-11-30 (WIB).
**Repository:** `Cukurikik/HariMu`, branch `main`, HEAD `2c45e90` at task start.
**Plan:** `Docs/AgentSkills/ROADMAP/03_ALL_SKILLS_REMEDIATION_PLAN.md` §3 (P1) + §7 (LOCK-1)
+ `Docs/AgentSkills/ROADMAP/03_IMPLEMENTATION_ORDER.md` §4 (Batch 2) + §3.4 (pulled-forward one-liners).
**Audit:** `Docs/AgentSkills/AUDIT/01_FINDINGS_REGISTER.md` (393 findings) and
`01_INDIVIDUAL_SKILL_AUDIT.md` §8 per-skill sections.
**Stage 4 report (top-up source):**
`Docs/AgentSkills/AUDIT/04_P0_REMEDIATION_REPORT.md` §7 reconciliation.

**Result: 23/23 P1 skills edited, 11/11 Stage 4 top-up gaps closed, lock 20/83 → 84/84.**
No commit, push, merge, or branch change. No `app/src/**`, build-config, DB,
or UI change by any Stage 5 group (the `app/**` and `gradle/libs.versions.toml`
modifications visible in the working tree are concurrent CI iter-18 work, not
Stage 5 — see §8). `Docs/AgentSkills/CHANGELOG.md` was updated by the
consolidation (Stage 5 entry); the four group reports
(`05_P1_REMEDIATION_REPORT_A/B/C/LOCK.md`) were merged into this file and
deleted after verification that their content is fully preserved here.

**Working-tree note:** the four groups edited concurrently in one working
tree, so `git status` shows files outside any single group's scope (other
P1 skills, Stage 4 hunks, `skills-lock.json`, `docs/CI-FIX-LOG.md`,
untracked `Docs/`). The per-file lists in §1–§2 are each group's own edits;
where a top-up file also carries uncommitted Stage 4 changes, only the
Stage 5 hunks are claimed (see §2).

**Method:** decision-independent edits first; decision-gated items were
either resolved by a reversible, documentation-only batch-lead decision
(§6.1) or honestly scoped with the adoption left to the owner (§6.2).
Every replacement was verified against the repo (version catalog,
`app/build.gradle.kts`, `gradle.properties`, manifest, app code,
`backend/ai-gateway/src/`) or an authoritative external source read during
the batch (the official AGP 9.0 release notes, the vercel-labs/skills
README "Lock File Content Hash" section, both fetched 2026-11-30). Where a
cited fact could not be verified it is recorded in §7, not asserted. No
P2/P3 work was done, except the plan's own "metadata normalisation on next
touch" (§8.5) applied to files already being edited.

## 1. Skill-by-skill change log — 23 P1 skills

### 1.1 Group A — 9 decision-independent skills

#### 1.1.1 `agp-9-upgrade` — AGP-1, AGP-2 [High]; AGP-3 [Medium]; AGP-4, AGP-5 [Low]

**Files changed:** `.agents/skills/agp-9-upgrade/SKILL.md`.

- **AGP-1:** the two missing reference files were **not** restored from
  upstream (no vendored copy exists in the repo); Steps 2–3 and the
  "Migration guide" section were rewritten per the audit's alternative to
  link the official online release notes —
  <https://developer.android.com/build/releases/agp-9-0-0-release-notes>
  (verified by fetching the page 2026-11-30; it is the AGP 9.0.1 release
  notes page) — and the key breaking changes are inlined: new-DSL-interfaces
  only (`BaseExtension` / `applicationVariants` gone, use
  `androidComponents`), built-in Kotlin on by default
  (`org.jetbrains.kotlin.android` incompatible), KGP 2.2.10 runtime
  dependency.
- **AGP-2:** added the "already migrated" guard at the top (new H1 +
  stop/verify-only box): HariMu is already AGP 9.1.1, Kotlin 2.2.10, KSP
  2.3.5, no kapt, no Hilt, no Paparazzi. The KSP floor was **verified and
  scoped, not deleted**: Google's AGP 9 upgrade skill states KSP 2.3.6+ /
  Hilt 2.59.2+, but the official AGP 9.0 release notes' compatibility table
  pins KGP 2.2.10 and AGP only forces a KSP upgrade below 2.2.10-2.0.2 —
  so 2.3.6+ is the floor when migrating with the Kotlin 2.3.x line (KSP
  versions track KGP versions), not a blanket AGP 9 floor. The skill now
  says so and forbids "fixing" HariMu's working KSP 2.3.5 pin on its
  strength; the Hilt and Paparazzi steps are scoped "only if used".
- **AGP-3 (licence pass):** removed the dangling frontmatter line
  `license: Complete terms in LICENSE.txt` (no `LICENSE.txt` exists in the
  skill directory; inventing license terms was not an option — same
  treatment as Stage 4's licence pass).
- **AGP-4:** added H1 `# AGP 9 Upgrade`; verification commands changed
  from `./gradlew` to `gradle` (repo has no wrapper; CI uses bare `gradle`
  9.3.1).
- **AGP-5:** the "Never write or run python scripts" ban is scoped to the
  migration itself and labelled upstream; the repo's established Python use
  for CI log/XML analysis is recorded as an explicit exception.
- **Preserved / not changed:** AGP-6 — no change (upstream constraint in
  `references/recipes.md`, noted not judged). The four surviving reference
  files were not touched.

#### 1.1.2 `android-cli` — ACL-1, ACL-2, ACL-3 [Medium]; ACL-4, ACL-5, ACL-7 [Low]

**Files changed:** `.agents/skills/android-cli/SKILL.md`.

- **ACL-1:** added an "Availability — check first" section (`android
  --version` / `which android` probe) stating the CLI was not installed in
  this environment at audit time and the install URLs are unverified from
  here, with an explicit fallback (plain `adb` + Android Studio) when it is
  absent.
- **ACL-2:** the piped remote-script install (`curl … | bash` on all four
  platforms) is replaced with download → inspect → verify (checksum /
  signature if Google publishes one for the platform) → execute. The
  skill states plainly that no checksum/signature was verified for these
  installers by this batch — the fix is the verification *step*, not a
  claimed hash.
- **ACL-3:** the journey-summary placeholder link
  `[switch_2_screenshot.png](path/to/screenshot)` is replaced with a real
  path pattern (`screenshots/switch_2_screenshot.png`) plus the rule that
  the link must resolve to a file the agent actually created during the run.
- **ACL-4:** added the paragraph distinguishing the CLI's own skill store
  (`android skills`) from the repo's `.agents/skills/` collection, with the
  prefer-the-local-copy rule.
- **ACL-5:** added the headless/subagent fallback after the "VISUALLY
  examine" rule: if the image cannot be viewed, use
  `android layout --pretty` as the source of truth and say so.
- **ACL-7 (licence pass):** removed the dangling `license: Complete terms
  in LICENSE.txt` frontmatter line (no `LICENSE.txt` in the directory).
- **Preserved / not changed:** ACL-6 — no change (help dump verified
  internally consistent). No command in the help dump was altered.

#### 1.1.3 `android-navigation-deeplinks` — AND-1 [High]; AND-2, AND-3 [Medium]; AND-4 [Low]

**Files changed:** `.agents/skills/android-navigation-deeplinks/SKILL.md`,
`references/patterns.md`, `references/scenarios.md`,
`scripts/run_examples.sh`, `agents/openai.yaml`.

- **AND-1 (Orbittasks remainder):** all three example commands re-pointed
  at real HariMu surfaces; the `OrbitRoute` / showcase-app material is
  gone. New "HariMu navigation" section verified against the app: type-safe
  `@Serializable` routes in `MainActivity.kt` (`HomeRoute`,
  `CatalogRoute(groupName)`, `ToolRoute(toolId, jobId)`, `NusantaraRoute`,
  …), `navigation/` (`HariMuNavigator.kt`, `TopLevelDestination.kt`,
  `HariMuAppShell.kt`), the canonical `navigateToTopLevel` pattern
  (`popUpTo(findStartDestination) { saveState = true }` +
  `launchSingleTop` + `restoreState`), and the single real deep link
  `harimu://oauth` (OAuth PKCE, `AndroidManifest.xml:36-42`). Commands are
  now `gradle :app:testDebugUnitTest --tests
  "com.harimu.app.HariMuUiAndNavigationTest"` (test class verified to
  exist) and two `rg` checks against the real files.
  `metadata.test_targets` re-pointed at `HariMuNavigator.kt`,
  `TopLevelDestination.kt`, `MainActivity.kt`, and
  `HariMuUiAndNavigationTest.kt` (all four paths verified to exist).
  The meaningless `owners: ["@android-agent-skills/maintainers"]` field
  was dropped in the same edit (same defect class Stage 4 fixed in
  `android-ui-states-validation`).
- **AND-2:** dead handoff `android-testing-ui` retargeted to
  `android-testing` in `SKILL.md` and `references/patterns.md`.
- **AND-3:** the unsafe `require(!taskId.isNullOrBlank())` deep-link
  example is replaced with defensive parsing of the real
  `harimu://oauth?code=…&state=…` link, mirroring the actual handling
  (`MainActivity.handleOAuthIntent` — accept only scheme `harimu` + host
  `oauth` — and `CloudConnectionsCard`: missing/blank code, an `error`
  param, or a `state` mismatch against `PendingOAuth.state` is an error
  state, never a crash; only a non-blank code with matching state is
  exchanged via `OAuthCallbackBus` with the PKCE `code_verifier`). A note
  states deep-link input is untrusted (cf. `android-intent-security`).
- **AND-4:** `scripts/run_examples.sh` rewritten to actually run the three
  checks (was echo-only with the wrong canonical path
  `skills/android-navigation-deeplinks`); canonical path fixed to
  `.agents/skills/android-navigation-deeplinks`; executable bit set
  (100644 → 100755).
- **`agents/openai.yaml`:** fixed the malformed `default_prompt` ("about
  handle navigation graphs…" → "about navigation graphs…").

#### 1.1.4 `android-performance-observability` — APO-1 [High]; APO-2, APO-3 [Medium]; APO-4 [Low]

**Files changed:** `.agents/skills/android-performance-observability/SKILL.md`,
`references/patterns.md`, `references/scenarios.md`,
`scripts/run_examples.sh`, `agents/openai.yaml`.

- **APO-1:** added a "Repo status of the measurement ladder" table,
  verified 2026-11-30 by grep over `gradle/libs.versions.toml` and
  `app/build.gradle.kts` (no matches for `baseline|macrobenchmark|
  profileable|JankStats`): Macrobenchmark **absent** (no benchmark module);
  Baseline Profiles **aspirational** (`01-ARSITEKTUR.md` §12 lists it as
  something to measure, not something wired); Perfetto/System Tracing
  **available via tooling** (`android-profiler` skill); JankStats
  **not wired in the app**; Play Vitals **field evidence only, no repo
  wiring claimed**. Benchmark-module / Baseline-Profile setup is labelled
  explicit pre-work, not a runnable step. No benchmark module, Baseline
  Profile, or wiring was created — that is a setup decision, not a text
  edit (see §6.2).
- **APO-2 (Orbittasks remainder):** edge-case command re-pointed at
  `gradle :app:assembleDebug`; failure-recovery command is now the `rg`
  check that grounds the status table; the `eval_triggers.py` command is
  gone. `scripts/run_examples.sh` rewritten to actually run the three
  checks (was echo-only, shuffled broken commands, wrong canonical path);
  executable bit set (100644 → 100755). The happy-path `rg` audit command
  was already real and is kept.
  `metadata.test_targets` re-pointed at `gradle/libs.versions.toml` and
  `app/build.gradle.kts` (the files the status claims are checked against).
  The meaningless `owners` field was dropped (same class as §1.1.3).
- **APO-3:** dead handoffs retargeted in `SKILL.md` and
  `references/patterns.md`: `android-compose-performance` →
  `jetpack-compose-performance`, `android-ci-cd-release-playstore` →
  `release-pipeline`.
- **APO-4:** boundary lines added in `SKILL.md` and
  `references/patterns.md`: this skill = measurement strategy/ladder;
  `android-profiler` = trace execution/analysis;
  `android-benchmark-comparison` = the A/B trace-comparison method. The
  ladder rungs in `patterns.md` now carry their repo status.
- **`agents/openai.yaml`:** fixed the malformed `default_prompt` ("about
  measure startup…" → "about measuring startup…").

#### 1.1.5 `compose-state-and-effects` — finding 1 [High]; finding 2 [Medium]; finding 3 [Low]

**Files changed:** `.agents/skills/compose-state-and-effects/SKILL.md`,
`references/local-state.md`, `references/side-effects.md`,
`references/state-hoisting.md`.

- **Finding 1 (incl. the Order §3.4 pulled-forward one-liner, never
  executed in Stage 4 — see §9):** all four broken links fixed.
  Performance links retargeted to `jetpack-compose-performance`
  (`SKILL.md` step 7, `local-state.md` step 4, `side-effects.md` step 6).
  The focus-navigation links were **not** retargeted to a section that
  does not exist: `jetpack-compose-performance` contains no focus material
  (verified by grep), so the three focus links were replaced with the
  audit's inline-guidance alternative — keep `FocusRequester` with the
  composition that owns the focusable UI, request focus from a keyed
  effect, verify keyboard/TV/D-pad traversal on the real screen.
- **Finding 2:** Step 4's Preview-tooling caveat now names the check:
  `app/build.gradle.kts:146` (`libs.androidx.ui.tooling.preview`,
  `implementation`) and `:150` (`libs.androidx.ui.tooling`,
  `debugImplementation`), backed by the `androidx-ui-tooling(-preview)`
  entries in `gradle/libs.versions.toml`.
- **Finding 3:** the `ProfileComponent` / `component.state` example in
  `references/state-hoisting.md` is rewired to a `ViewModel` exposing
  `state: StateFlow<ProfileUiState>`, with a note that the repo uses
  ViewModels (no Decompose dependency). The three-seam boundary and the
  rest of the file are unchanged.

#### 1.1.6 `dependency-conflict-resolver` — finding 1 [High]; findings 2, 3 [Medium]

**Files changed:** `.agents/skills/dependency-conflict-resolver/SKILL.md`.

- **Finding 1:** the Spring-centric framing is gated, not deleted. New
  "Scope — read first" section: Android-first default for HariMu, and
  Spring Boot / BOM guidance applies **only if the target module is a
  Spring Boot service**. HariMu has no Spring Boot service (Android app +
  TypeScript Cloudflare Worker backend `backend/ai-gateway`), so the
  Spring path is never presented as the default. The Spring-only rules
  are marked inline (`**Spring-only**`): the shading sentence, the
  "return ownership to the BOM" heuristic (HariMu equivalent: return
  ownership to `gradle/libs.versions.toml`), and the Jackson/Hibernate/
  SLF4J family examples (with the HariMu families named alongside: Room +
  KSP, Media3 modules, Compose BOM libraries move together). No Spring
  backend was invented.
- **Finding 2:** `gradle/libs.versions.toml` is named as the version
  authority (AGP 9.1.1, Kotlin 2.2.10, KSP 2.3.5, Compose BOM 2025.05.00,
  Room 2.7.0, Media3 1.6.1 — all verified in the catalog) in the Scope
  section, the description, and "Read First"; the Android-first path
  (diagnose with `gradle :app:dependencyInsight`, align the family at the
  catalog) is stated. `./gradlew` commands corrected to `gradle :app:…`
  (no wrapper; single `:app` module).
- **Finding 3:** the provenance line ("Source mapping: … derived from
  `Kotlin_Spring_Developer_Pipeline.md` (`SK-05`)") is **deleted** — the
  source file does not exist anywhere in the repo, so vendoring was not
  possible and the claim stays unverifiable.
- **Preserved:** the ordered diagnosis, family-alignment heuristics,
  output contract, and guardrails against `force`/exclusion-spraying.

#### 1.1.7 `gradle-build-performance` — finding 1 [High]; findings 2, 3 [Medium]; finding 4 [Low]

**Files changed:** `.agents/skills/gradle-build-performance/SKILL.md`.

- **Finding 1 (verified before acting):** the KSP-version claim was
  checked against the repo *and* the official AGP 9.0 release notes
  (fetched 2026-11-30 — see §1.1.1). The blanket "AGP 9 needs KSP
  2.3.6+ and Hilt 2.59.2+" is replaced with the sourced, scoped version:
  2.3.6+ is the floor for the Kotlin 2.3.x line; the release notes pin KGP
  2.2.10 and only force KSP ≥ 2.2.10-2.0.2. HariMu runs AGP 9.1.1 + KGP
  2.2.10 + KSP 2.3.5 (Room compiler via KSP) and builds green in CI — the
  skill now forbids "fixing" that pin on its strength, and the Hilt floor
  is marked moot (no Hilt in the repo). The kapt→KSP migration is marked
  already done here (no kapt to migrate). The `legacy-kapt` fallback for
  processors with no KSP equivalent was kept.
- **Finding 2:** the nonexistent `android-skills:android-gradle-logic`
  pointer is removed and replaced with a link to the local `agp-9-upgrade`
  skill; the external Google skill link is replaced the same way, and the
  JetBrains link is kept labelled external.
- **Finding 3:** added a "Check current state first" step naming the
  repo's actual build state — `gradle.properties` contains only
  `org.gradle.jvmargs`, `android.useAndroidX`, `kotlin.code.style`,
  `android.nonTransitiveRClass` (none of the suggested flags are set), CI
  runs `gradle testDebugUnitTest` with no build-scan step — plus a
  verification command per change (e.g. `gradle :app:assembleDebug
  --configuration-cache`, second run to confirm reuse). The
  `gradle.properties` baseline block is now labelled target state, not
  current state. `./gradlew` → `gradle` throughout.
- **Finding 4:** "KSP is ~2× faster than kapt" is qualified per the
  audit's recommendation ("typically ~2× in Google's guidance — a rough
  figure, not a measured fact for this repo; measure before/after here").
- **Finding 5 (Informational):** minimal `metadata` block added
  (`version: "0.1.0"`, `last-reviewed: "2026-11-30"`) — plan §8.5
  metadata normalisation on next touch. Thin-entrypoint growth (37 lines)
  is P2 and was **not** done.

#### 1.1.8 `gradle-kotlin-dsl-doctor` — finding 1 [High]; findings 2, 3 [Medium]; finding 4 [Low]

**Files changed:** `.agents/skills/gradle-kotlin-dsl-doctor/SKILL.md`.

- **Finding 1:** same Spring-gating treatment as §1.1.6, no Spring backend
  invented. New "Scope — read first" section (Android-first default);
  "Kotlin And Spring Checks" split into "Kotlin And Android Checks"
  (AGP plugin, Kotlin Compose plugin, KSP, catalog agreement; JDK 21;
  KSP-not-kapt) as the default and a gated "Spring-only checks" subsection
  (`plugin.spring`, `plugin.jpa`); the "let the Spring Boot BOM manage…"
  fix-style line and the Boot-plugin diagnostics are gated the same way.
- **Finding 2:** Work Sequence step 3 now extracts HariMu's real
  authorities — `gradle/libs.versions.toml` (AGP 9.1.1, Kotlin 2.2.10,
  KSP 2.3.5), Kotlin Compose/serialization plugins, Gradle 9.3.1 via
  `setup-gradle` (no wrapper, no `gradle-wrapper.properties` — verified
  absent), JDK 21 toolchain. Step 4's Spring Boot BOM question is gated
  Spring-only.
- **Finding 3:** the provenance line ("Source mapping: … derived from
  `Kotlin_Spring_Developer_Pipeline.md` (`SK-04`)") is **deleted** (same
  missing source file as §1.1.6 finding 3).
- **Finding 4:** "High-Signal Commands" now use the real module and the
  repo's wrapper-less setup: `gradle help`, `gradle build`,
  `gradle :app:compileKotlin`, `gradle :app:dependencies`,
  `gradle :app:dependencyInsight --dependency <artifact>`, plus a note
  naming the repo's actual failing-task patterns (`gradle
  testDebugUnitTest`, `gradle assembleDebug`, `gradle lintDebug`). The
  Quality Bar's "ignores the Spring Boot compatibility model" now reads
  "ignores the version-authority model (the version catalog for HariMu)".
- **Preserved:** the failure-classification taxonomy, smallest-defensible-
  change doctrine, advanced diagnostics, and output contract.

#### 1.1.9 `design-workflow` — finding 1 [High]; finding 2 [Medium]; finding 3 [Low]; finding 4 [Informational]

**Files changed:** `.agents/skills/design-workflow/SKILL.md`,
`checklists.md`.

- **Finding 1:** Rule 1's `.planning/design-config.md` (does not exist)
  is replaced with the repo's real sources:
  `app/src/main/java/com/harimu/app/core/design/` (`Tokens.kt`, `Theme.kt`,
  and the component files) and `docs/DESIGN-SYSTEM.md` (master UI/UX
  specification). "CSS tokens" → Compose theme tokens
  (`HariMuThemeTokens`, `MaterialTheme.colorScheme`); "exact hex values" →
  exact token values, no hardcoded hex. The design-personality and
  reference-apps pointers are retargeted the same way. `checklists.md`
  inherits finding 1 and was fixed in the same pass (its three
  "design-config" lines now point at `core/design/` / `docs/DESIGN-
  SYSTEM.md`).
- **Finding 2:** prototype standards now carry the Compose/adaptive
  equivalent alongside the web-viewport line: window size classes
  (compact/medium/expanded; the shell uses `NavigationBar` on compact and
  `NavigationRail` at ≥600dp, `navigation/HariMuAppShell.kt`), minimum
  48dp touch target (`Tokens.kt: minTouchTarget: 48.dp`, verified), Material
  3 instead of Tailwind, and focus states for keyboard/TV/D-pad traversal
  instead of hover (no hover on touch screens). The web lines are kept,
  labelled web-prototype-only — the skill covers both.
- **Finding 3:** "See checklists.md…" is now a Markdown link
  (`[checklists.md](checklists.md)`).
- **Finding 4:** minimal `metadata` block added (`version: "0.1.0"`,
  `last-reviewed: "2026-11-30"`). The `allowed_tools:` (underscore)
  spelling was **left as-is** — which spelling a loader honours is
  unverified repo-wide (cf. AKC-6 in the audit); normalising it in one
  skill would be churn, not a fix.

**Group A totals:** 9/9 skills, 21 P1 files (+422/−149), plus 8 top-up
files (§2). Group A validation: frontmatter parse + H1 presence for all 13
touched skills pass; local links resolve (one expected exception: the
`android-cli` screenshot path pattern, see §7); `agents/openai.yaml`
validity for the 3 edited files pass; `bash -n` on both rewritten
`run_examples.sh` pass; leftover-defect greps clean (remaining hits are
intentional and labelled).

### 1.2 Group B — 6 decision-dependent skills

#### 1.2.1 `android-testing` — findings 1–5 (all 5; C0/H2/M2/L1/I0)

**Files changed:** `.agents/skills/android-testing/SKILL.md`.

- **Finding 1 [High] + finding 4 [Medium]:** added a "Prerequisites — what
  this repo actually has (read first)" block, verified against the repo:
  test stack is JUnit 4.13.2, Robolectric 4.16.1, androidx-test core /
  ext-junit; **no** `ui-test-junit4` / `ui-test-manifest` in
  `gradle/libs.versions.toml` or `app/build.gradle.kts`; Compose BOM
  `2025.05.00` (1.8.x). The "Use v2 for new tests" line is now qualified
  ("once the prerequisites above are met") and the v2 requirement
  (ui-test 1.11.0-alpha03+) is stated with the pending D-TEST decision.
  Turbine, Roborazzi/Paparazzi, the Hilt test rule, and UI Automator are
  listed as "not configured — add the dependency first". The
  integration-test table row no longer presents a "Hilt rule" (repo has no
  Hilt; DI is manual via `AppContainer`).
- **Finding 2 [High]:** the `commonTest`/KMP section is labelled "KMP-only"
  (applies only if a KMP module is added); the prerequisites block states
  there is no `commonTest`, no iOS target, no
  `compileTestKotlinIosSimulatorArm64` / `allTests` task.
- **Finding 3 [Medium]:** dead reference `(see
  compose/references/focus-navigation.md)` retargeted to
  `jetpack-compose-performance` (exists).
- **Finding 5 [Low]:** `superpowers:test-driven-development`,
  `ace:test-driven-development`, and Google's `testing-setup` skill are now
  labelled external / not installed in this repo.
- Added handoff link to `compose-ui-testing-patterns` (exists; audit
  "Dependencies" note).
- Preserved: v1→v2 dispatcher explanation, semantics-first selector
  priority + counterview, test-clock vs wall-clock rules.

#### 1.2.2 `android-e2e-verification` — E2E-1, E2E-2, E2E-3, E2E-4, E2E-5 (all 5; C0/H2/M2/L1/I0)

**Files changed:** `.agents/skills/android-e2e-verification/SKILL.md`.

- **E2E-1 [High]:** re-scoped to the E2E tooling that exists. A status
  banner (frontmatter description updated to match) states Maestro is
  **not adopted — proposal only (D-MAESTRO pending)**: no `.maestro/`
  directory (verified absent), no Maestro install step, no Maestro step in
  either workflow. Until adoption, E2E proof is instrumented
  Compose/Espresso tests (`connectedDebugAndroidTest` in the CI emulator
  job) plus `android screen` / `android layout` verification (see
  `android-cli`). All Maestro material is kept, labelled proposal, with its
  discipline intact.
- **E2E-2 [High]:** the five dangling skill references were retargeted to
  existing skills: `incremental-implementation` → `writing-plans`;
  `spec-driven-development` → `writing-plans`; `shipping-and-launch` →
  `release-pipeline`; `test-driven-development` → `android-testing`;
  `ci-cd-and-automation` → `kotlin-android-ci`.
- **E2E-3 [Medium]:** example flow now uses `appId: com.harimu.app`
  (verified `app/build.gradle.kts:15`) and a real HariMu journey — open
  "Universal Converter" from the home catalog and assert its screen (label
  verified: `group_converter` / `converter_hub_title` in `strings.xml`,
  `CatalogScreen.kt`).
- **E2E-4 [Medium]:** install section labelled proposal-only; added
  verification guidance (check the publisher's checksum/signature if
  published; `MAESTRO_VERSION=2.6.1` currency unverified — check the
  Maestro releases page before adopting) and a cost/account note for
  `maestro cloud` (paid hosted devices).
- **E2E-5 [Low]:** release-build claim qualified — release-build E2E needs
  a signed release APK; release signing is not documented for this repo
  (CI generates only a debug keystore), so E2E is scoped to **debug
  builds** until release signing is documented.
- Step 4 (CI) rewritten as proposal with the real current state: the
  emulator job (`.github/workflows/android-ci.yml`, "Instrumented tests
  (emulator, optional)", `reactivecircus/android-emulator-runner@v2.38.0`)
  runs `gradle connectedDebugAndroidTest`, not `maestro test .maestro/`.
- Verification checklist: Maestro items marked proposal-conditional; added
  the until-adoption alternatives (`connectedDebugAndroidTest`, `android
  screen` / `android layout` verification recorded).
- Additional fix found while editing (same defect class, not in the P1
  list): Step 5 cited the nonexistent
  `../../references/android-cli-reference.md` — retargeted to the
  `android-cli` skill.
- Preserved: implement → run → assert loop, flow-from-acceptance-criteria-
  before-implementing, `clearState: true`, `retry` instead of sleeps,
  deterministic-selectors-first / `assertWithAI` as escape hatch, layer
  table, "never silently skip E2E verification" rule.

#### 1.2.3 `antislop` — findings 1–5 (all 5; C0/H1/M3/L1/I0)

**Files changed:** `.agents/skills/antislop/SKILL.md`.

- **Finding 1 [High] (D-AUTO — applied, see §6.1):** non-interactive
  default defined — in agent/CI sessions (no user present to answer) do
  not block: default to `during` for build/edit work and `after` for
  audit-only work, announce `antislop active: <mode> (non-interactive
  default).` once, and proceed. The question is kept only for interactive
  sessions. Header line updated to match.
- **Finding 2 [Medium]:** update section now opens with a HariMu note —
  the skills are vendored via `skills-lock.json` (miqdadbadjuber/anti-slop
  @ `f07c572`, verified in the lock file); **do not run `npx antislop-ai
  --update`** or any in-place overwrite here (bypasses review, invalidates
  the lock hash); updates go through the lock (bump entry, review diff,
  commit). The `npx` / plugin-door commands below are marked upstream-only.
- **Finding 3 [Medium]:** R-02 carve-out path fixed to
  `.agents/skills/antislop-copywriting/SKILL.md`. (Order §3.4
  pulled-forward item; Stage 4 had not executed it — see §9.)
- **Finding 4 [Medium]:** HariMu note added to the three-files section —
  this repo has no `DESIGN.md` and no root `AGENTS.md` / `CLAUDE.md`
  (verified absent); until the owner creates a design source, direction
  comes from the user's brief and R-37's "draft without direction" path
  applies when there is none; closest in-repo design source is the app's
  existing theme (`HariMuTheme`, `app/src/main/java/com/harimu/app/core/design/`);
  routing is via the skill system itself (`.agents/skills/`).
- **Finding 5 [Low]:** Mode 2 audit output path anchored to
  `Docs/AgentSkills/AUDIT/antislop-audit-001-YYYY-MM-DD.md`. (Order §3.4
  pulled-forward item; Stage 4 had not executed it.)
- Preserved: R-01–R-40 tier system and purpose test, Design Read + three
  dials, Delivery Gate with per-item evidence. File stays a single
  700-line entrypoint (Standard §3 justified exception — not split).

#### 1.2.4 `antislop-layoutmobile` — findings 1, 2, 3 (all 3; C0/H1/M1/L1/I0)

**Files changed:** `.agents/skills/antislop-layoutmobile/SKILL.md`.

- **Finding 2 [High] + finding 3 [Low] (D-LAYOUT — applied, see §6.1):**
  scope banner added — **web-only**; every technique is web CSS (px
  breakpoints, `clamp()`, `100vh`/`dvh`, grid/flexbox, media queries) and
  none applies to HariMu's Jetpack Compose UI; do not apply this skill to
  HariMu Android layout work. Android layout reflow is routed to window
  size classes / adaptive layouts; the 44×44 px target is noted as the web
  standard vs Android's **48dp** (see `android-accessibility`);
  verification is browser-based (drag the viewport, R-35) with no Compose
  equivalent defined in this skill. A Compose adaptation is recorded as
  deferred, not done here.
- **Finding 1 [Medium]:** both "Read together with `antislop.md`"
  references fixed to `../antislop/SKILL.md`. (Order §3.4 pulled-forward
  item; Stage 4 had not executed it.)
- Preserved: reflow principle, tablet/middle-band argument (600–1024px),
  tap-target spacing, hover-only rule, checklist mirroring the core gate.

#### 1.2.5 `compose-multiplatform-patterns` — findings 1–5 (all 5; C0/H2/M1/L2/I0)

**Files changed:** `.agents/skills/compose-multiplatform-patterns/SKILL.md`.

- **Finding 1 [High] (D-KMP — applied, see §6.1):** scope banner added —
  **KMP-only / future-use for this repo**; HariMu is a single `:app`
  Android module with no KMP targets, no `commonMain` / `iosMain`, no
  iOS/desktop target; `expect`/`actual` + `iosMain` content does not apply
  here. The Android-applicable patterns (single-state-object, event sink,
  type-safe navigation, theming, performance) remain usable as generic
  Jetpack Compose guidance. A salvage splitting the Android parts into the
  Compose family is recorded as deferred.
- **Finding 2 [High]:** `koinViewModel()` replaced with the repo's
  acquisition pattern — `viewModel(factory =
  ItemListViewModel.Factory(container))` with the `AppContainer` from the
  Application (verified: `AreaLookupScreen.kt:55`, `HariMuApp.kt:35`);
  `rememberSystemUiController()` (Accompanist, not a dependency) replaced —
  the `androidMain` actual now notes edge-to-edge is enabled in the
  Activity (`MainActivity.kt:167` calls `enableEdgeToEdge()`) and there is
  no per-composable status-bar API here.
- **Finding 3 [Medium]:** dead skill references retargeted —
  `android-clean-architecture` → `api-and-interface-design`;
  `kotlin-coroutines-flows` → `android-kotlin-coroutines` (both exist).
- **Finding 4 [Low]:** clarified that `GetItemsUseCase` returns
  `Result<List<Item>>`, so `.fold(onSuccess, onFailure)` is `Result.fold`,
  not `Flow.fold` (which takes an initial value + operation).
- **Finding 5 [Low]:** `LaunchedEffect(Unit)` claim now carries the
  mechanism (composable leaves/re-enters composition; on configuration
  change the Activity is recreated, composition restarts, the effect runs
  again) and the fix (initialise in the ViewModel's `init`).
- Preserved: type-safe navigation (`@Serializable` routes,
  `composable<HomeRoute>`, `toRoute<T>()` — matches navigation-compose
  2.8.9), single-state-object + `collectAsStateWithLifecycle`, event-sink
  sealed interface, stable types, `derivedStateOf`, keyed lazy items.

#### 1.2.6 `api-and-interface-design` — findings 1, 2, 3 (finding 4 is preserve-only; C0/H2/M1/L1/I0)

**Files changed:** `.agents/skills/api-and-interface-design/SKILL.md`.

- **Finding 1 [High]:** examples re-scoped to the single `:app` module —
  `TaskRepository` is now placed in `core/data` (a package under
  `app/src/main/java/com/harimu/app`); "shared module" → "shared package";
  "inter-module contracts in multi-module projects" → "contracts between
  layers/packages in the single `:app` module".
- **Finding 2 [High]:** added a prerequisites block, verified against the
  repo — single `:app` module only (`settings.gradle.kts` includes only
  `:app`); **no Retrofit, no Hilt/Dagger, no UseCase pattern** (0
  references in `app/src`, none in `gradle/libs.versions.toml`); network
  layer is `AiClient` (`core/ai`, `java.net`-based); data layer is Room
  2.7.0 (`core/data`: `AppDatabase`, `Daos.kt`, 29 files declaring a
  Repository type); DI is manual via `AppContainer` in `HariMuApp`.
  Step 2 (Retrofit) is labelled generic reference only (add Retrofit
  first, or use `AiClient`); Step 7's `@Inject constructor(private val
  api: TaskApi, …)` is rewritten as manual construction with a Room DAO
  only (the example body never used the API client).
- **Finding 3 [Medium]:** dangling "See `deprecation-and-migration`"
  pointer removed; the inline deprecation process (deprecate with
  guidance, migration period, update all callers in the same PR) already
  present is kept as the process.
- **Finding 4 [Low]:** per the audit, Room DAO / Flow / sealed-`UiState`
  guidance and the naming table are kept unchanged (the prerequisites
  block now covers the table's non-applicable Retrofit/UseCase rows).
- Preserved: contract-first design, sealed types / value classes,
  "extend, don't modify" compat rule, the idempotency-key section (Step 8,
  incl. Room + WorkManager outbox, 409/422 handling).

**Group B totals:** 6/6 skills, 6 files changed (+96/−50). Group B
validation: full diff reviewed; every skill name cited in the edits checked
against `.agents/skills/` (all exist); dead-reference sweep over the 6
edited files — zero live occurrences remain (remaining matches are
intentional: `test-driven-development` / `testing-setup` now explicitly
labelled external-and-not-installed; `rememberSystemUiController()` once in
a "do not use" comment); frontmatter parses with `name` == directory and
`description` present in all 6 (only the `android-e2e-verification`
description changed, for proposal status).

### 1.3 Group C — 8 skills

| # | Skill | Findings addressed | Files changed |
|---|---|---|---|
| 1 | `cloudflare` | 1 [High], 2 [Medium] | `SKILL.md` |
| 2 | `api-security-hardening` | 1 [High], 2 [Medium], 3 [Medium], 4 [Low], 5 [Low] | `SKILL.md`, `references/python-nginx.md` |
| 3 | `cloudflare-security-hardening` | 1 [High], 2 [High], 3 [Medium], 4 [Low], 5 [Low] | `SKILL.md` |
| 4 | `design-intelligence` | 1 [High], 2 [Medium], 3 [Medium], 4 [Low], 5 [Low], 6 [Informational] | `SKILL.md` |
| 5 | `design-system` | 1 [High], 2 [Medium], 3 [Medium], 5 [Low], 6 [Informational] | `SKILL.md`, `scripts/fetch-background.py` (docstring only) |
| 6 | `mobile-security-coder` | D-17 [High], D-18 [High], D-19 [Medium], D-21 [Low], D-22 [Low] | `SKILL.md` |
| 7 | `observability-and-instrumentation` | D-23 [High], D-24 [High], D-25 [Medium], D-26 [Medium], D-27 [Low], D-28 [Informational] | `SKILL.md` |
| 8 | `release-pipeline` | D-45 [High], D-46 [High], D-47 [Medium], D-48 [Low], D-49 [Informational] | `SKILL.md`, `templates/android-github-actions.yaml` (new), `templates/codemagic.yaml`, `templates/app_config.sql` |

Group C totals: 12 modified files + 1 new file, +359/−220.

#### 1.3.1 `cloudflare` — findings 1, 2

- **Finding 1 [High]:** removed the dead link `[nextjs-on-cloudflare
  skill](../nextjs-on-cloudflare/SKILL.md)` (skill does not exist); the row
  now links the Next.js docs only. Retargeted the four Access/Cloudflare
  One rows to docs links only, dropping the `cloudflare-one` /
  `cloudflare-one-migrations` skill names (taxonomy §3.2 #4/#5
  disposition). (Order §3.4 pulled-forward item; Stage 4 had not executed
  it.)
- **Finding 2 [Medium]:** added an installed-skill annotation block before
  the product table, verified against `ls .agents/skills` at implementation
  time (2026-11-30): installed among the named skills are
  `workers-best-practices`, `wrangler`, `durable-objects`,
  `workers-profiling`, `gateway-workers`, **and `workers-development`**
  (named in the "Debug failures" row; the audit's list of five omitted it —
  the annotation corrects that). The 17 uninstalled names are listed
  explicitly, with the instruction to re-check with `ls .agents/skills`
  because the list rots when skills change. Also fixed the two prose
  mentions the same defect class covers: "Choose the CLI" no longer says
  "Load the `cf-cli` skill if it is installed" (cf-cli is not installed;
  taxonomy §3.2 #11 retargets to `wrangler`, and for this repo's
  `wrangler.toml` Worker the Wrangler bullet applies), the
  `frameworks-on-cloudflare` mention is marked not-installed, and the
  "apart from the `npx wrangler` commands the `cf-cli` skill lists…"
  sentence now points at the Wrangler-to-cf reference instead of the
  missing skill.
- **Not done (Low, later batch):** finding 3 (`cf` availability note) and
  finding 4 (hub rule "start with the product README"). Finding 5
  (reference-stub overlap vs `cloudflare-deploy`) is a Stage 6 matter per
  the plan.

#### 1.3.2 `api-security-hardening` — findings 1–5 (with #3, D-HONO)

- **Finding 1 [High] + 5 [Low]:** added a scope header and a Worker-native
  hardening section grounded in the gateway's actual code (`src/limits.ts`,
  `src/auth.ts`, `src/index.ts` `corsHeaders`, `src/http-util.ts`,
  `src/errors.ts`, `wrangler.toml` defaults). The Express/FastAPI sections
  are now explicitly labelled "generic reference only, not the gateway".
  The Worker-native section is written identically to the one in
  `cloudflare-security-hardening` (§1.3.3), per Order §4 item 3.
- **Finding 2 [Medium]:** removed the "see the `xss-prevention` skill"
  pointer (no such skill); the guidance is inlined (do not use deprecated
  `xss-clean`; escape untrusted values at render — the express-validator
  note below shows the pattern).
- **Finding 3 [Medium]:** removed `X-XSS-Protection: 1; mode=block` from
  SKILL.md and from `references/python-nginx.md` (FastAPI middleware and
  Nginx config), with a comment in each place that the header is deprecated
  and CSP is the control.
- **Finding 4 [Low]:** `references/python-nginx.md` Pydantic v1 `@validator`
  → v2 `@field_validator` + `@classmethod` (both validators); syntax
  verified with `ast.parse`.
- **Preserved:** security checklist, "Never Do" list, `xss-clean`
  deprecation warning, express-validator v7 note.

#### 1.3.3 `cloudflare-security-hardening` — findings 1–5 (with #2, D-HONO)

Full example rewrite to the plain-Worker handler style; section order,
defense-in-depth structure, and checklist preserved.

- **Finding 1 [High]:** every Hono example replaced with the gateway's own
  patterns, verified against `backend/ai-gateway/src/`: KV limiter
  rewritten as the `enforceRateLimit` pattern from `src/limits.ts` (KV
  binding `JOBS`); IP allowlist rewritten as a `cf-connecting-ip` guard
  (same header `enforceInstallRateLimit` reads); CORS rewritten as the
  gateway's `corsHeaders`/`withCors`; security headers rewritten as a
  `withSecurityHeaders` Response wrapper (same shape as `withCors`); secrets
  `c.env.X` → `env.X`; admin lockdown rewritten with `requireInstallToken`
  + IP guard; R2 uploads grounded in `readUploadForm` + the `ARTIFACTS`
  binding and HMAC-signed download URLs (`src/downloads.ts`); input
  validation grounded in `src/http-util.ts` helpers. Frontmatter description
  no longer says "Hono + TypeScript". A scope section states Hono is not
  used (0 references in `src/` or `package.json`, re-verified) and must not
  be pasted in. The cookie section is kept but scoped: the gateway sets no
  cookies (Bearer tokens only), so it applies only if cookie auth is ever
  added.
- **Finding 2 [High]:** "Interaction With Other Skills" retargeted per
  taxonomy §3.2 #15 → `cloudflare-worker-dev`, `cloudflare-deploy`,
  `workers-best-practices`, plus `api-security-hardening` as neighbour. All
  7 nonexistent skills removed.
- **Finding 3 [Medium]:** the `CLAUDE.md` conditional is gone; the skill
  anchors to `src/limits.ts` and `src/auth.ts` (scope section).
- **Finding 4 [Low]:** "OWASP ModSecurity core rules" → "Cloudflare
  Managed Ruleset".
- **Finding 5 [Low]:** the KV race is now stated explicitly in the
  rate-limiting section (get-then-put is not atomic; two concurrent requests
  can both pass) with the atomic alternatives (Durable Object `RateLimiter`,
  Workers Rate Limiting API) — the same wording as in
  `api-security-hardening`.
- **Preserved:** defense-in-depth structure, checklist, KV-limiter
  best-effort honesty, CORS credentials warning, secrets-via-`wrangler
  secret put`, "never expose raw logs / env vars / debug dumps".

#### 1.3.4 `design-intelligence` — findings 1–6

- **Finding 1 [High]:** added **Format 4: Compose Tokens (Material 3)** —
  the format HariMu consumes — mapping generated tokens onto the real
  files: `Tokens.kt` (`HariMuColors`, `HariMuSemanticColors`,
  `HariMu*Tokens` data classes) and `Theme.kt` (`lightColorScheme` /
  `darkColorScheme`), documented in `docs/DESIGN-SYSTEM.md`. Formats 2
  (Tailwind) and 3 (CSS variables) are labelled web-only / not consumable
  by HariMu. Unmapped tokens go in the token doc as "unmapped", never as
  one-off `Color(...)` literals at a call site.
- **Finding 2 [Medium]:** removed the dead `/spartan:ux system` trigger (no
  such command exists).
- **Finding 3 [Medium]:** the constraint section now points at the repo's
  real token source (`app/src/main/java/com/harimu/app/core/design/`,
  `Tokens.kt`/`Theme.kt`, `docs/DESIGN-SYSTEM.md`) with the precondition
  "if no tokens exist yet, generate them first (Format 4)".
  Component-inventory save path likewise retargeted from
  `.planning/design/system/components.md` (`.planning/` does not exist) to
  `docs/DESIGN-SYSTEM.md`.
- **Finding 4 [Low]:** the contrast checklist item now names the check —
  the `antislop-human` contrast checker
  (`.agents/skills/antislop-human/contrast-check.py`, verified to exist) —
  and forbids asserting a pairing passes by eye.
- **Findings 5 [Low] / 6 [Informational]:** frontmatter normalised per the
  metadata guide (§3.3–3.4, "on next touch"): `allowed_tools:` →
  `allowed-tools:`, added `metadata: {version: "1.0.0", last-reviewed:
  "2026-11-30"}`.

#### 1.3.5 `design-system` — findings 1, 2, 3, 5, 6

- **Finding 1 [High] + 5 [Low]:** removed the false "Skill Dependencies:
  brand, ui-styling" line and the "With brand / With ui-styling"
  integration lines (neither skill exists). The Slide System section is
  scope-labelled "optional / external to HariMu" with the verified-absent
  source-of-truth files listed (`docs/brand-guidelines.md`,
  `assets/design-tokens.json`, `assets/design-tokens.css`,
  `assets/css/slide-animations.css`,
  `assets/designs/slides/claudekit-pitch-251223.html` — all verified absent
  2026-11-30) and the `/slides:create` command noted as nonexistent. The
  section is **kept, not deleted** (batch-lead decision, reversible — see
  §6.1): the slide scripts and all 8 CSVs ship with the skill, are present,
  and are verified below; deleting the section would destroy a working
  reference library on the basis of missing external inputs. The workflow
  "cannot run as written … until those files are supplied" is stated in the
  header itself.
- **Finding 2 [Medium]:** the Scripts table now lists all 9 scripts plus
  `scripts/tests/` with purposes, verified against each file's header:
  `embed-tokens.cjs`, `generate-slide.py`, `html-token-validator.py` (with
  the note that `slide-token-validator.py` is legacy — its own docstring
  says to prefer `html-token-validator.py`), `slide_search_core.py` marked
  as an internal helper (not a CLI), and the two pytest files named.
- **Finding 3 [Medium]:** the claim was wrong in the opposite direction —
  `fetch-background.py` does **no scraping at all**: it serves a curated
  list of direct Pexels image URLs and falls back to a manual Pexels search
  URL (verified by reading the code; no network fetch in the main flow).
  The Scripts-table row and the script's own docstring are corrected to say
  that, with the note to prefer the official Pexels API with a key if
  curated URLs go stale and not to add scraping (ToS/robustness risk).
  Docstring-only change to the script; no behaviour change.
- **Finding 6 [Informational]:** CSV contents verified beyond the Stage 1
  spot-check — headers + row counts for all 8 CSVs match the SKILL.md table
  exactly (strategies 15, layouts 25, layout-logic 15, typography 14,
  color-logic 13, backgrounds 10, copy 25, charts 25), and the table now
  carries a "verified 2026-11-30" stamp.
- **Not done:** finding 4 [Low] (11 scripts non-executable; pytest suite) —
  not in the plan's P1 entry for this skill. The pytest part is reported
  here because the task asked: **the suite is still unrunnable** —
  `python3 -c "import pytest"` fails with `ModuleNotFoundError: No module
  named 'pytest'` in this environment. The scripts are invoked via
  `node`/`python`, so the missing executable bits do not block execution.

#### 1.3.6 `mobile-security-coder` — D-17, D-18, D-19, D-21, D-22

- **D-17 [High]:** "When to Use vs Security Auditor" replaced with "When
  to Use vs Security Audit": the `security-auditor` routing is removed;
  audit work routes to `android-intent-security` +
  `android-permissions-security` (Stage 2 retarget table #6), with the
  explicit note that no `security-auditor` skill exists in this repo.
  (Order §3.4 pulled-forward item; Stage 4 had not executed it.)
- **D-18 [High]:** added a minimal ordered **Workflow** (threat-model →
  inventory the repo's actual surface → implement from the catalog →
  verify with named checks → stop condition), scoped to HariMu's actual
  surface. The old 9-step "Response Approach" topic list is replaced with
  a pointer to the Workflow; the Capabilities catalog is kept as the step-3
  reference. The closing caveats paragraph is preserved verbatim.
- **D-19 [Medium]:** scope header (Android/Kotlin for HariMu;
  iOS/React Native/Flutter/Xamarin/Cordova/Unity/PWA sections are
  reference-only). Workflow step 2 grounds the surface in verified files:
  manifest (one launcher activity, `harimu://oauth` deep link, FileProvider
  `${applicationId}.fileprovider`, `res/xml/file_paths.xml`), **8
  permissions** (verified by grep — the audit's "12 permissions" is wrong;
  the manifest has 8 `uses-permission` entries), no WebView in the app
  today (verified: no `WebView` in `app/src/main`), Room + DataStore,
  gateway install tokens, R8 (`app/proguard-rules.pro`), signing
  (`releaseConfig`, `HARIMU_KEYSTORE_*`).
- **D-21 [Low]:** frontmatter normalised: dropped non-standard `risk:
  critical`, `source: community`, `date_added: '2026-02-27'`; added
  `metadata: {version: "1.0.0", last-reviewed: "2026-11-30"}`.
- **D-22 [Low]:** circular triggers replaced with concrete ones (adding a
  WebView, storing a token, requesting a dangerous permission, handling a
  deep link, sharing a file).
- **Not decided here:** D-20 [Medium] (boundary vs the 4 other
  android-security skills / merge) — the plan records it as a Stage 3
  decision, and the Order puts boundary statements in Batch 3 (Stage 6).
  The Workflow's step 5 and the retargeted triage state the working split
  (this skill = implementation; audits =
  `android-intent-security`/`android-permissions-security`) without
  pre-empting the Batch 3 boundary pass.

#### 1.3.7 `observability-and-instrumentation` — D-23–D-28

- **D-23 [High]:** dead handoffs retargeted to existing skills:
  `shipping-and-launch` (×2) → `release-pipeline`;
  `debugging-and-error-recovery` → `systematic-debugging`;
  `performance-optimization` + `ci-cd-and-automation` →
  `kotlin-android-ci` (CI gating) and `jetpack-compose-performance`
  (performance diagnosis). (Order §3.4 pulled-forward item; Stage 4 had
  not executed it.)
- **D-24 [High]:** added a **Setup precondition** section: Firebase
  Crashlytics, Timber, and Macrobenchmark are NOT installed (verified
  2026-11-30: no match in `gradle/libs.versions.toml`,
  `app/build.gradle.kts`, or `app/src/main`); Firebase Performance and
  `androidx.tracing` are not wired either. Steps 1, 3, and 4 are labelled
  "adoption required — not configured" and cannot be executed as written
  until adoption. What exists today is stated honestly: Play Vitals only
  (no SDK), plain `android.util.Log` only (verified in use in
  `app/src/main`, e.g. `PdfOcrEngine.kt`, `HariMuApp.kt`), `reportFullyDrawn`
  (framework API). Steps 2/5/6 (Vitals thresholds, abort criteria, runbooks)
  apply regardless of tooling. The adoption itself is DEFERRED (see §6.2).
- **D-25 [Medium]:** the dead reference
  `../../references/security-checklist.md` is removed (`.agents/` contains
  only `skills/`), and the false claim is corrected:
  `app/proguard-rules.pro` contains **no** `-assumenosideeffects` rule
  (verified), so release builds do NOT strip `Log.d`/`Log.v`. The
  verification checklist item is corrected to match. Adding the rule is a
  repo change and is DEFERRED (see §6.2).
- **D-26 [Medium]:** `docs/runbooks/` is labelled as not existing yet
  (verified 2026-11-30); the step "cannot be completed as written" until
  the directory is created with the first runbook. Creating it is DEFERRED
  (see §6.2) — it is outside skill docs.
- **D-27 [Low]:** the two-argument `recordException` form is flagged as
  unverified against any installed Crashlytics version, to be verified when
  the SDK is adopted.
- **D-28 [Informational]:** added a HariMu mapping note — the
  invisible-failure flows are background tool jobs (`core/jobs/JobManager.kt`,
  JobCenter UI), media-engine work, and AI gateway calls
  (`backend/ai-gateway/src/limits.ts` quotas) — and how to read the generic
  task/checkout examples against them.
- **Preserved:** entry-point attribution pattern, runbook discipline,
  staged-rollout abort-criteria-first rule, Vitals thresholds table.

#### 1.3.8 `release-pipeline` — D-45–D-49

- **D-45 [High]:** unmissable scope header at the top + rewritten
  description: HariMu is native Android Kotlin on GitHub Actions; the
  Flutter/Codemagic template is for Flutter projects only. Added the
  native-Android CI template as a new file,
  `templates/android-github-actions.yaml` — modelled on the repo's real
  workflows (`.github/workflows/android-ci.yml`, read in full) and the
  P0-fixed `kotlin-android-ci` skill: SHA-pinned actions (same pins as
  `android-ci.yml`), JDK 21 Temurin, Gradle 9.3.1 (no `gradlew` wrapper),
  ktlint 1.5.0 with SHA-1 check, secret scan first (called by repo path, no
  vendored copy), `testDebugUnitTest`, `lintDebug`, `assembleRelease`,
  secrets-gated signing via `UPLOAD_KEYSTORE_BASE64` → `HARIMU_KEYSTORE_*`
  env vars (the `kotlin-android-ci` §4 pattern, adapted to this repo's
  `releaseConfig` wiring), and a signature-verification step that runs only
  when signing was configured (an unsigned APK has no certificate to
  print). The template uploads nothing and states the per-build approval
  requirement. `version`/`build number` (§2) now maps to `versionName`/
  `versionCode` in `app/build.gradle.kts` (currently `1.0.0` / `1`); there
  is no `--build-number` flag in Gradle. (Order §3.4 pulled-forward item;
  Stage 4 had not executed it.)
- **D-46 [High]:** §6 scoped — the Supabase/Postgres design is labelled "an
  example backend, not HariMu's" (no Supabase/Postgres, no remote-config
  mechanism in the app today — verified: no `app_config`/`remoteconfig` in
  `app/src/main`). The options that actually exist here are named:
  Cloudflare Worker + KV (the repo already runs `backend/ai-gateway` with
  a `JOBS` KV binding; a `config:android` key is the natural host) or
  static JSON on a CDN/R2. Choosing one and wiring the app is DEFERRED
  (owner decision, §6.2). `templates/app_config.sql` carries the same
  "example backend only" header. The §6 flip example now uses `platform =
  'android'` (was `'ios'`). (Order §3.4 pulled-forward item.)
- **D-47 [Medium]:** prerequisites point the Android half at the repo's
  actual signing setup (`releaseConfig`, `keystore.properties` or
  `HARIMU_KEYSTORE_*`, GitHub Actions secrets); the App Store Connect half
  is labelled iOS-only / not HariMu.
- **D-48 [Low]:** the `codemagic.yaml` copy is dated as a vendored snapshot
  (2026-11-30) with a re-copy instruction; the native template avoids the
  copy by calling the skill path directly. `codemagic.yaml` also carries a
  FLUTTER-ONLY header now.
- **D-49 [Informational]:** debug-keystore note added to §1, stated
  accurately against the checked-out tree: `debug.keystore` is generated by
  the Harness pipeline; the `android-ci.yml` in this checkout does **not**
  generate it (grep for `keystore` in both workflows returns nothing — the
  Generate-debug-keystore workflow step was part of the unpushed iter-18
  workflow change), but `app/build.gradle.kts` falls back to AGP's default
  debug signing when the file is absent, so `validateSigningDebug` does not
  fail.
- **Preserved:** approval gates, Play tracks §4 (incl. 12-tester/14-day
  rule), `references/play-production-access.md`, staged-rollout/halt
  discipline, secret-scan-first principle, `scripts/secret-scan.mjs`.
  TestFlight (§3) and iOS phased release (§5) are scope-labelled iOS-only
  rather than deleted.

**Group C validation:** repo facts re-verified against the working tree at
implementation time (not taken from the audit on trust) — see §1.3.1–§1.3.8
for the per-fact evidence; full diff reviewed (12 modified + 1 new file, no
app source / build config / DB / UI / `skills-lock.json` / `CHANGELOG.md`
change, no other skill touched); local links: every Markdown link in the
edited files resolves (scripted check over all 8 `SKILL.md` files +
`python-nginx.md` + the new template) — **none broken**; frontmatter: all 8
`SKILL.md` files parse as YAML with `name` == directory and `description`
present; syntax: new `templates/android-github-actions.yaml` parses as YAML
(11 steps, 1 job; the `on:` key parses as boolean `True` per YAML 1.1 —
the standard GitHub Actions quirk, not an error); `fetch-background.py`
passes `python3 -m py_compile`; all 3 Python blocks in `python-nginx.md`
pass `ast.parse`; residual dead-reference greps clean (remaining hits are
intentional "not installed / do not use" notes, docs URLs, and the
`honour` false positive in `release-pipeline`).

## 2. Stage 4 top-up — 11 genuine P0 gaps, closed in Stage 5

Per the task amendment and Stage 4 §7 reconciliation. Each gap was
re-verified still open in the file before editing (all 11 confirmed open;
R00-7 was verified already closed incidentally in Stage 4 and was **not**
redone — the `02-KATALOG-FITUR.md:4` line reads "(P0–P19)", confirmed).

### 2.1 `harimu-android-dev` (`./SKILL.md`, `01-ARSITEKTUR.md`, `docs/DECISIONS.md`) — R00-3, R00-4, R00-5, R00-6

- **R00-3 [Medium]:** §4 module map extended to the real packages,
  verified by `find app/src/main/java/com/harimu/app -maxdepth 2 -type d`:
  added `MainActivity.kt`, `navigation/` (`HariMuAppShell`,
  `HariMuNavigator`, `TopLevelDestination`), `core/area`,
  `core/converter`, `core/nusantara`, `core/prayer`, `feature/area`,
  `feature/favorites`, `feature/nusantara`, `feature/prayer`. The
  package-dependency rule now carries a concrete check: the `rg` command
  listing cross-feature imports, with the honest statement that the rule
  is **not** enforced automatically and existing code already has
  deliberate shared-surface exceptions (e.g. `feature/studios` reusing the
  generic `ToolScreen` from `feature/toolscreen` — verified by grep, so the
  check does not pretend the codebase is clean).
- **R00-4 [Medium]:** §3 stack table split into "Dipakai (terverifikasi)"
  vs "Kandidat / belum diputuskan", verified by grep over
  `gradle/libs.versions.toml` + `app/build.gradle.kts` (no Tink/
  BouncyCastle, LiteRT/TFLite, ONNX, ML Kit Text Recognition, or GPUImage
  anywhere; ML Kit present is only face-detection 16.1.7 + subject-
  segmentation 16.0.0-beta1; OCR present is Tesseract 4.9.0). OCR row now
  reads Tesseract; ML Kit Text Recognition, LiteRT/TFLite/ONNX, GPUImage/
  OpenGL ES, and Tink/BouncyCastle are Kandidat rows requiring a decision
  + `docs/DECISIONS.md` entry before use.
- **R00-5 [Medium]:** `01-ARSITEKTUR.md` §13 refreshed: the stale "Unit
  test belum pernah dieksekusi sama sekali" paragraph is replaced with the
  current status — unit tests run in CI (`gradle testDebugUnitTest`) and
  were fully green on run 46337878613 (commit 7aec842, 2026-11-30 09:11
  WIB: TOTAL=369, FAILURES=0, BUILD SUCCESSFUL in 12m58s); the instrumented
  job exists in `android-ci.yml` (emulator API 34, `continue-on-error:
  true`, optional); CI is named the source of truth. The superseded
  "pemilik tidak build lokal" line in the same section is replaced per
  R00-6. **Incidental, same-file, same staleness class:** §1's "±160 tool"
  is corrected to 182 (the R00-2 resync Stage 4 applied to `SKILL.md` §1
  only) — recorded here, not hidden.
- **R00-6 [Medium]:** `SKILL.md` §2 rule 5 rewritten to the current
  policy — CI primary **and** local verification now permitted/expected
  per the owner order of 2026-11-30 03:45 WIB — and the decision is
  recorded in `docs/DECISIONS.md` as **entry 31** (next free number; the
  file ends at 30): it quotes the owner order, states what it supersedes,
  and records the local setup (JDK 21 + Gradle 9.3.1 + Android SDK 36 +
  local MITM proxy) and the local evidence (full suite run locally on
  8673189c; `PdfVaultAndStudioTest` 12/12 alone locally).

### 2.2 `android-background-work` — ABW-2 [Medium], ABW-3 [Low]

**Files changed:** `.agents/skills/android-background-work/SKILL.md`.

- **ABW-2:** the dangling Step 5 reference "(see
  `android-device-testing`)" (no such skill exists) is retargeted to the
  `android-cli` skill (`adb`/`layout`/`screen`) with `android-debugging`
  named for Doze/`force-idle` verification.
- **ABW-3:** the unverified "`dataSync` type is being phased out" claim is
  replaced with the audit's recommended softening: prefer WorkManager over
  a hand-rolled `dataSync` service; the manifest's own `dataSync` entry
  (`AndroidManifest.xml:57`, verified) belongs to WorkManager's
  `SystemForegroundService` itself. No deprecation was sourced because
  none was found to source.

### 2.3 `android-coil-compose` — ACC-4 [Low], ACC-5 [Low]

**Files changed:** `.agents/skills/android-coil-compose/SKILL.md`,
`agents/openai.yaml`.

- **ACC-4:** fixed the malformed `default_prompt` in
  `agents/openai.yaml` ("…about Use Coil in Jetpack Compose with
  AsyncImage, painter variants, sizing, and accessible image loading
  patterns.." → "…about Coil image loading in Jetpack Compose with
  AsyncImage, painter variants, sizing, and accessible image loading
  patterns."). Same defect class Stage 4 fixed in the sibling skills
  `android-media-files-sharing` and `android-ui-states-validation`.
- **ACC-5:** dropped the `metadata.owners:
  ["@android-agent-skills/maintainers"]` field (a GitHub team handle with
  no meaning in this repo/org `Cukurikik`) — same treatment as Stage 4's
  fix of the equivalent `owners` finding in `android-ui-states-validation`.
  `metadata.version: "0.1.0"` is kept; no version policy was invented
  (that is a Stage 2 convention question, not a per-skill fix).

### 2.4 `android-intent-security` — AIS-4 [Medium]

**Files changed:** `.agents/skills/android-intent-security/SKILL.md`.

- Added H1 `# Android Intent Security` (the entrypoint had none) and
  replaced all 4 occurrences of the malformed separator
  `*** ** * ** ***` with plain `---` (verified: 4 replaced, 0 remain).

### 2.5 `android-kotlin-coroutines` — AKC-4 [Low], AKC-5 [Low]

**Files changed:** `.agents/skills/android-kotlin-coroutines/SKILL.md`.

- **AKC-4:** the exposed `fetchUserAsync(id): Deferred<User>` example is
  replaced: the ViewModel now exposes a suspend function / `StateFlow`
  (`loadUserState`), and the Deferred case is shown kept private and
  awaited in the same owner (`loadUserDeferred`), with the rule that an
  exposed `Deferred` must be awaited/cancelled by its owner and must
  never be handed to a caller without that contract.
- **AKC-5:** the redundant `withContext(Dispatchers.IO)` wrapper around
  `api.getUser(id)` is dropped; the example now calls the repository
  directly with the rule that Room suspend DAOs and Retrofit suspend calls
  are main-safe and a dispatcher switch is only for genuinely blocking
  work — and a note that HariMu has no Retrofit `UserApi` (repositories
  here go through Room DAOs or `AiClient`).

**Top-up tally: 11/11 closed** (R00-3, R00-4, R00-5, R00-6, ABW-2, ABW-3,
ACC-4, ACC-5, AIS-4, AKC-4, AKC-5). R00-7 confirmed already closed in
Stage 4, not redone.

## 3. Lock completion (LOCK-1, plan §7)

**Before:** `"version": 2`, **20** entries, all `sourceType: "github"`.
**After:** `"version": 2` (unchanged), **84 entries** (83 directory skills +
root skill `harimu-android-dev`), keys alphabetical, 2-space indent,
trailing newline. Coverage **20/83 → 84/84**. **64 entries added** (63
directory skills + root skill). `git diff --stat` for `skills-lock.json`:
552 insertions, 20 deletions — the 20 deletions are the 20 `computedHash`
lines of the old entries gaining a trailing comma when `repoPath` was
appended; no value on those lines changed.

### 3.1 D-LOCK-HASH — algorithm DETERMINED and verified 20/20

- **(a) Repo grep (re-verified):** `grep -rn 'skills-lock' .` (excluding
  `.git` and the file itself) returns only mentions in the Stage 0/1/2/3
  audit documents — **no loader, installer, validator, or CI job consumes
  the file**. `grep -rn 'computedHash' .` outside the lock file returns only
  the same audit documents. No installer script or config for the lock
  exists in the repo. The only other `*lock*.json` is the unrelated
  `backend/ai-gateway/package-lock.json`.
- **(b) Upstream / installer documentation:** the 20 existing entries name
  9 distinct upstream sources (`miqdadbadjuber/anti-slop`,
  `c0x12c/ai-toolkit`, `cloudflare/skills`, `JetBrains/skills`,
  `affaan-m/ecc`, `nextlevelbuilder/ui-ux-pro-max-skill`, `google/skills`,
  `xebia/gino-gelato-webinar`, `shirulot/codex-skill`). Those repos are skill
  *sources*, not the lock-format authority: the lock format (v2, `source` /
  `commit` / `sourceType` / `skillPath` / `computedHash`) is written by the
  installer CLI, **`npx skills`** from **`vercel-labs/skills`** ("the CLI
  for the open agent skills ecosystem", `skills.sh`). Its README documents
  the hash under **"Lock File Content Hash"** (`skills-lock.json` version 2
  records a `computedHash` for each project skill; the hash covers the files
  the CLI installs into `.agents/skills/`). Source:
  `https://raw.githubusercontent.com/vercel-labs/skills/main/README.md`.
- **The algorithm (as documented, quoted in substance):**
  1. Collect every file in the skill folder. Leave out `metadata.json`
     files and the `.git`, `__pycache__`, and `__pypackages__` folders. A
     symlink counts as the file or folder it points to; leave out a symlink
     that is broken, loops, or points outside the skill folder.
  2. Give each file a path relative to the skill folder, with `/`
     separators.
  3. For a text file (a file containing no NUL byte), replace each CRLF
     with LF. Do not change binary files.
  4. Sort the files by the UTF-8 bytes of their paths (not locale-aware).
  5. For each file in that order, feed `path`, a NUL byte, the content
     length in bytes as decimal ASCII, a NUL byte, and the content into one
     SHA-256. The content length is counted after step 3.
  6. The hash is the lowercase hex digest.
  Test vectors from the same README section (all reproduced): no files →
  `e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855`;
  `SKILL.md` = `# hi\n` →
  `93c36952d8843b33e68ae970ebabcc03e1687c9bb0dd1ecaf357060318952f55`;
  `SKILL.md` = `a\n`, `docs/b.md` = `b\n` →
  `b22c4d22aa319d2924312fa18fcbfedc88fa89c74dbd8f298c683e1caf7b7f24`.
- **(c) Hypothesis tests against the local lock:**
  1. Naive hypothesis (rejected): SHA-256 / SHA-1 over the raw `SKILL.md`
     bytes alone, for 6 locked skills (`antislop`, `antislop-code`,
     `cloudflare`, `design-system`, `api-endpoint-creator`,
     `workers-development`), computed over both the working tree and the
     HEAD tree — **0/12 matches**.
  2. Documented folder-hash algorithm: implemented in Python; **all 3
     README test vectors pass**.
  3. Reproduction against the stored hashes: the algorithm computed over
     the skill folders as committed at HEAD reproduces the stored
     `computedHash` for **20/20 existing entries** — including the large
     folders (`cloudflare`: 130 files; `cloudflare-deploy`: 312 files;
     `design-system`: 28 files). Computed over the working tree it matched
     **18/20** at lock-worker time; the 2 mismatches were exactly the skills
     with uncommitted concurrent edits (`api-endpoint-creator`,
     `investigation-mode` — both `M` in `git status`), which is the
     expected lockfile behaviour (the stored hash reflects committed
     content; an edit makes it stale until the lock is refreshed).

**Conclusion: D-LOCK-HASH is resolved.** No hash value was invented: every
`computedHash` in the lock is either a preserved original (20) or a value
computed with this algorithm over a stated input (64).

**Hash input rule used for the 64 new entries:** the skill folder as
committed at **HEAD `2c45e90`** (`git ls-tree -r HEAD` + `git show`), not
the working tree. Rationale: the existing 20 entries demonstrably follow
the committed-content rule (20/20 match HEAD); the working tree is
mid-edit by concurrent Stage 4/5 work, so worktree hashes would be stale
as soon as those edits land, while HEAD hashes are stable and reproducible.

**Root-skill hash input (judgement call, documented):** the root skill has
no folder; its hash was computed over exactly the 3 files that constitute
it per the Stage 0 inventory — `SKILL.md`, `01-ARSITEKTUR.md`,
`02-KATALOG-FITUR.md` (HEAD versions), with those bare filenames as the
relative paths. The referenced-but-missing `03-PROMPT-BERTAHAP.md` is not
included (it does not exist).

### 3.2 Fields used

| Field | Existing 20 entries | New 64 entries |
|---|---|---|
| `source` | preserved byte-for-byte (upstream `owner/repo`) | `null` |
| `commit` | preserved byte-for-byte (upstream 40-hex) | `null` |
| `sourceType` | preserved (`"github"`) | `"local"` |
| `skillPath` | preserved (upstream path) | `null` after the §3.3 normalisation (was repo-real path — see §3.3) |
| `computedHash` | preserved byte-for-byte | real value, computed per §3.1 over the HEAD tree |
| `repoPath` | **added**: `.agents/skills/<name>/SKILL.md` | `.agents/skills/<name>/SKILL.md`; root skill: `SKILL.md` |

Field order is uniform in all 84 entries:
`source, commit, sourceType, skillPath, computedHash, repoPath`
(`repoPath` appended last; the pre-existing field order was preserved).

The 64 added entries: accessibility-inclusive-design, agp-9-upgrade,
android-accessibility, android-background-work,
android-benchmark-comparison, android-cli, android-coil-compose,
android-data-persistence, android-debugging, android-e2e-verification,
android-intent-security, android-kotlin-coroutines,
android-media-files-sharing, android-navigation-deeplinks,
android-performance-observability, android-permissions-activity-results,
android-permissions-security, android-profiler,
android-security-best-practices, android-security-hardened,
android-testing, android-ui-states-validation, anr-audit-and-fix,
api-and-interface-design, api-security-hardening,
cloudflare-security-hardening, cloudflare-worker-dev,
cloudflare-workers-ai, compose-animations, compose-component-design,
compose-state-and-effects, compose-ui-testing-patterns, durable-objects,
ffmpeg, gradle-build-performance, gradle-kotlin-dsl-doctor,
identity-and-signing, impeccable, jetpack-compose-performance,
kotlin-android-ci, litert-runtime,
media3-inspector-metadata-thumbnails, media3-test-utils-robolectric,
media3-transformer-editing, media3-video-effects-lottie-muxer,
mobile-design, mobile-security-coder, observability-and-instrumentation,
play-store-review, privacy-and-declarations, r8-analyzer,
release-pipeline, requesting-code-review, source-driven-development,
systematic-debugging, ui-visual-composition, ux-usability-foundations,
ux-writing-content-design, workers-best-practices, workers-profiling,
wrangler, wrangler-coder, writing-plans, harimu-android-dev (root).
The derived 63-name missing set is identical to the list printed in
Standard §5.3 rule 2 (checked programmatically).

**`api-endpoint-creator` (D-API deferred, quarantined):** kept in the lock
— entry untouched apart from added `repoPath`.

### 3.3 `skillPath` normalisation (done by this consolidation, not by the lock worker)

The lock worker's report §2.3 flagged a deliberate deviation: the Stage 5
task instruction for that batch directed `skillPath` = the repo-real path
("do NOT invent upstream paths"), so all 64 new entries had `skillPath` ==
`repoPath`. Standard §5.3 / plan §7 specify `skillPath` = upstream path and
`null` where no upstream is known, with `repoPath` carrying the repo-real
path — so `skillPath` meant "upstream path" for the 20 old entries and
"repo path" for the 64 new ones.

**Fix applied in this consolidation (one-field normalisation, not a skill
edit):** `skillPath: null` for all **64** new (local) entries; `repoPath`
kept as-is; the 20 original entries untouched (their `skillPath` values
stay as they were). Re-validation after the fix (§7): JSON valid, 84/84
coverage, all repoPaths resolve, no duplicate names, the 20 original
entries' fields unchanged except `repoPath`, and the `computedHash` values
unchanged (84/84 identical to before the fix — they are hashes of
skill-folder contents, not of the lock file; a sample still re-verifies
from the HEAD tree: `antislop`, `cloudflare-deploy`, `agp-9-upgrade`, and
the root skill all match — see §7).

### 3.4 Licence-count reconciliation (plan §8.4 / Order §2 item 4)

**Reconciled count: 9 — not 11.** The "11" is explained, not a missing
finding: it is a literal substring count, not a count of the defect.

Evidence:

1. **Register rows containing "licen" (case-insensitive, whole file,
   586 lines): exactly 11 lines**, with these finding IDs:
   AGP-3, AIS-3, APS-1, ACL-7, APR-8, B-anr-audit-and-fix-1,
   C-jetpack-compose-performance-1, C-litert-runtime-1, D-41 (9 rows) +
   D-21 + ASH-2 (2 rows).
2. **The 9 defect rows** (all with the identical defect — frontmatter
   `license: Complete terms in LICENSE.txt` but no `LICENSE.txt` in the
   skill directory):
   - AGP-3 — `agp-9-upgrade` (also notes "same defect in 4 other skills
     in this slice (S06, S11, S17, S18)" — those four have their own rows:
     ACL-7, AIS-3, APS-1, APR-8)
   - ACL-7 — `android-cli`
   - AIS-3 — `android-intent-security`
   - APS-1 — `android-permissions-security`
   - APR-8 — `android-profiler`
   - B-anr-audit-and-fix-1 — `anr-audit-and-fix`
   - C-jetpack-compose-performance-1 — `jetpack-compose-performance`
   - C-litert-runtime-1 — `litert-runtime` (licence is one of two defects
     in this finding; the other is the dead `litert-lm` pointer)
   - D-41 — `r8-analyzer`
3. **The 10th licence-related row, D-21** (`mobile-security-coder`): a
   *different* defect — its frontmatter has **no** `license` field at all
   (listed among non-standard frontmatter items). Licence-related, but not
   a dangling `LICENSE.txt` reference. This is the "plus a licence-related
   finding in `mobile-security-coder`" in plan §8.4 (9 + 1 = 10 greppable).
4. **The 11th row, ASH-2** (`android-security-hardened`): the word
   "license" appears **only inside the recommended-change text** ("add
   deliberately, with a license/size review") — it is not a licence
   defect of any kind. This is the unidentifiable "11th" entry from plan
   §8.4: it exists in the register, but only as an incidental mention.
5. **Independent ground truth from the filesystem (HEAD tree):** 24/84
   skills carry a `license:` frontmatter field (confirming Standard §1.2's
   24/84). Of those 24, exactly **9** have the
   `license: Complete terms in LICENSE.txt` shape with no `LICENSE.txt`
   present — precisely the 9 skills in point 2. The other 15 carry an
   SPDX identifier (`MIT` / `Apache-2.0`), which names a licence rather
   than pointing at a file, so they are not dangling references. The only
   licence files under `.agents/skills/` at HEAD are
   `antislop-human/LICENSE-web-quality-skills`,
   `antislop-ui/LICENSE-web-quality-skills`,
   `cloudflare-deploy/LICENSE.txt`, `mobile-design/LICENSE`,
   `play-store-review/LICENSE` — none inside the 9 dangling skills.
6. **Where the "11" came from:** the Stage 1 individual-audit summary
   (§6 item 6) states "11 findings mention LICENSE" and then enumerates
   only the 9 skills in point 2 — the count was the substring grep (11
   rows), the enumeration was the defect (9 skills). The Standard (§3.5)
   and plan §8.4 inherited the 11 without re-deriving it.

**Corrected statement for the licence pass:** 9 findings name a
`license:` line pointing at an absent `LICENSE.txt` (the 9 IDs in point 2);
1 further finding (D-21) is licence-related in a different way (missing
`license` field); 1 further row (ASH-2) merely mentions the word
"license" in its remediation text. No Standard edit was made — this
reconciliation is recorded here only.

**Licence-pass status after Stage 5:** of the 9 dangling-licence findings,
AGP-3 and ACL-7 were fixed in this stage (§1.1.1, §1.1.2); AIS-3 and APR-8
were already fixed in the working tree by Stage 4's licence pass (their
HEAD versions still carry the line); D-21 was fixed in this stage as part
of the `mobile-security-coder` frontmatter normalisation (§1.3.6). The
remaining 5 (APS-1 `android-permissions-security`, B-anr-audit-and-fix-1,
C-jetpack-compose-performance-1, C-litert-runtime-1, D-41 `r8-analyzer`)
belong to P2 skills and are for the Stage 6 licence pass.

### 3.5 Lock drift — read this before trusting a hash

The lock hashes were computed over the **HEAD tree (`2c45e90`)** while
Stage 4/5 edits are uncommitted, so stored hashes differ from the working
tree for **43/84** entries as re-measured by this consolidation (the lock
worker measured 31/84 at its own time; the increase is the Stage 5 P1 edits
themselves landing after that measurement — the drift list now includes the
P1 skills edited in §1 plus the Stage 4 skills). The 43 drifting entries:
agp-9-upgrade, android-accessibility, android-background-work, android-cli,
android-coil-compose, android-data-persistence, android-e2e-verification,
android-intent-security, android-kotlin-coroutines,
android-media-files-sharing, android-navigation-deeplinks,
android-performance-observability, android-profiler,
android-security-hardened, android-testing, android-ui-states-validation,
antislop, antislop-layoutmobile, api-and-interface-design,
api-endpoint-creator, api-security-hardening, cloudflare,
cloudflare-security-hardening, cloudflare-worker-dev,
compose-multiplatform-patterns, compose-state-and-effects,
dependency-conflict-resolver, design-intelligence, design-system,
design-workflow, gradle-build-performance, gradle-kotlin-dsl-doctor,
harimu-android-dev (root), investigation-mode, kotlin-android-ci,
media3-inspector-metadata-thumbnails, media3-test-utils-robolectric,
media3-transformer-editing, media3-video-effects-lottie-muxer,
mobile-security-coder, observability-and-instrumentation,
release-pipeline, wrangler-coder.

This is expected while parallel stages edit skills; it is not an error in
the lock. **Follow-up: the lock must be refreshed (recompute hashes with
the §3.1 algorithm over the then-current tree) after the skill edits are
committed; until then the lock reflects the last committed tree** and
`npx skills check` would flag those 43 entries. (The CLI is not installed
or run in this repo — no `skills check` was executed in any Stage 5 work.)

**Reproduction** (Python 3, stdlib only; from the lock worker's report):

```python
import hashlib, subprocess, os
def folder_hash(rev, skilldir):
    h = hashlib.sha256()
    files = {}
    r = subprocess.run(['git','ls-tree','-r','--name-only',rev,skilldir],
                       capture_output=True, text=True)
    for p in r.stdout.splitlines():
        if os.path.basename(p) == 'metadata.json': continue
        files[os.path.relpath(p, skilldir)] = subprocess.run(
            ['git','show',f'{rev}:{p}'], capture_output=True).stdout
    for rel in sorted(files, key=lambda s: s.encode()):
        c = files[rel]
        if b'\x00' not in c: c = c.replace(b'\r\n', b'\n')
        h.update(rel.encode()); h.update(b'\x00')
        h.update(str(len(c)).encode()); h.update(b'\x00'); h.update(c)
    return h.hexdigest()
# e.g. folder_hash('HEAD', '.agents/skills/antislop')
#      -> 461fe0d1355a364085060a42df11983ff23ac0192bab466f23ae5938f51a9454
```

Installer reference: `vercel-labs/skills` README, "Lock File Content
Hash" section —
`https://raw.githubusercontent.com/vercel-labs/skills/main/README.md`.

## 4. Corrections to audit evidence found during implementation

- The audit states the manifest has "12 permissions incl.
  `SYSTEM_ALERT_WINDOW`" (`mobile-security-coder` D-19). The manifest has
  **8** `uses-permission` entries (verified by grep). The skill now says 8.
- The audit's `cloudflare` finding 2 says only 5 named skills exist
  in-repo; **`workers-development` also exists** and is named in the table,
  so the annotation lists 6 installed skills.
- The audit's `design-system` finding 3 says `fetch-background.py` "uses
  web scraping (no API key required)". The script does **no scraping** —
  it serves curated direct Pexels URLs with a manual-search fallback. The
  skill and the script docstring now say that.
- The audit's `android-testing` "Coil 3's test double" in the
  screenshot-determinism paragraph: the repo uses Coil 2.7.0 (per the
  `android-coil-compose` audit), so the Coil 3 reference is suspect — but
  it was **not** in this skill's P1 finding list (findings 1–5), so it was
  left untouched for a later batch to verify rather than expanding scope.
- The `compose-state-and-effects` state-hoisting table row "Screen-level
  holder such as `ViewModel` or component" — the Decompose wording in the
  *table* was left; only the *example* was rewired per finding 3. The
  table's "or component" is generic, not a claim the repo uses Decompose;
  flagging it is a judgement call for a later touch, not a defect this
  batch was asked to fix.
- The `01-ARSITEKTUR.md` §6/§12 LiteRT/ONNX/Baseline-Profile wording —
  those sections present *approaches/aspirations*, not stack claims, so
  they were left alone while R00-4 fixed the §3 table that presented them
  as current choices.

## 5. Findings this stage could not fix, with reasons

- **Nothing assigned to Stage 5 as a P1 finding remains unfixed.** Every
  High/Medium/Low finding in the 23 P1 skills' plan entries is addressed in
  §1, and all 11 top-up gaps are closed in §2 — except the items listed
  below, which are out of P1 scope by the plan or deferred to the owner
  (§6.2).
- **Out-of-scope by the plan, noted for the owning batch (not fixed here):**
  - `gradle-build-performance` thin-entrypoint growth (37 lines) — P2 /
    Stage 6, explicitly not Stage 5.
  - `cloudflare` findings 3 [Low] (`cf` availability note) and 4 [Low]
    (hub rule) — Low findings, not in this batch's P1 scope; later batch.
  - `cloudflare` finding 5 (reference-stub overlap vs
    `cloudflare-deploy`) — Stage 6 matter per the plan.
  - `design-system` finding 4 [Low] (11 scripts non-executable; pytest
    suite) — not in the plan's P1 entry for this skill; pytest still
    unrunnable (not installed — see §1.3.5).
  - `mobile-security-coder` D-20 [Medium] (boundary vs 4 android-security
    skills / merge) — Stage 3 decision + Batch 3 boundary pass (Stage 6);
    working split stated in the skill meanwhile.
  - `antislop` core self-references to `antislop.md` (e.g. "`antislop.md`
    is a filter", "one of three files") were left as-is: they are the
    upstream document referring to itself by its own filename, not file
    references pointing elsewhere, and the audit did not flag them.
  - Boundary statements for the overlap clusters these skills sit in (e.g.
    `compose-multiplatform-patterns` ↔ the Compose family,
    `android-e2e-verification` ↔ `android-testing`) are Stage 6 work per
    the plan, not done here.
- **Caveats on fixes made:**
  - The `android-cli` screenshot link
    (`screenshots/switch_2_screenshot.png`) is a path *pattern*, not an
    existing file — by design (see §7).
  - The nav deep-link example (`handleOAuthDeepLink`) is a sketch
    mirroring the real `MainActivity`/`CloudConnectionsCard` handling;
    `OAuthResult`/`expectedState` are illustrative names, not symbols in
    the app — the surrounding comment names the real files.
  - The AGP-1 fix chose the audit's rewrite alternative (link the official
    online release notes + inline breaking changes) over restoring the two
    missing reference files; no vendored copy exists in the repo to restore
    from, and no upstream file was copied in.
  - The `cloudflare` installed-skill annotation is a dated snapshot
    (2026-11-30) and will rot when skills are added/removed; it names its
    own re-check (`ls .agents/skills`).
  - `templates/android-github-actions.yaml` is a template, not a workflow
    — it must be reviewed against the then-current
    `.github/workflows/android-ci.yml` before anyone copies it into
    `.github/workflows/`.

## 6. Decisions

### 6.1 Applied — batch-lead decisions, reversible, documentation-only

| ID | Decision | Reasoning |
|---|---|---|
| **D-AUTO** | **Applied.** Non-interactive default for autonomous/CI sessions: `during` for build/edit work, `after` for audit-only work, announced once as `antislop active: <mode> (non-interactive default).`; the mode question is kept only for interactive sessions. | The audit's recommended outcome, and the plan's §9 option ("define the default"). It is a text-only rule change, fully reversible by deleting the exception, and it resolves the documented contradiction between the "Load always" frontmatter and the "wait for the answer" rule (finding 1). Recorded in the skill itself (step 3 exception, dated 2026-11-30). No owner adoption is involved — no dependency, tool, or repo structure changes. |
| **D-LAYOUT** | **Applied: web-only scope label** for `antislop-layoutmobile`. No Compose adaptation written. | The scope label is the reversible, documentation-only option in the plan. The alternative (Compose adaptation) is a rewrite of the rules, not a translation pass (plan §2 risk note: search-and-replace adaptation would produce false equivalents), so it is not something a remediation batch should invent. The label is honest, preserves all web content, and leaves the adaptation as a future, explicitly deferred item. |
| **D-KMP** | **Applied: KMP-only / future-use scope label** for `compose-multiplatform-patterns`. No salvage/split into the Compose family. | The scope label is the reversible, documentation-only option in the plan. The salvage alternative is a restructure that interacts with the Stage 6 boundary pass (`compose-animations` / `compose-state-and-effects` boundary lines depend on this decision), so doing it now would pre-empt that pass. The label preserves the KMP content for future use and keeps the Android-applicable patterns usable as generic Compose guidance. |
| **D-HONO** | **Applied: Worker-native rewrite** for `cloudflare-security-hardening` + `api-security-hardening`, against the actual gateway code (`src/index.ts`, `src/limits.ts`, `src/auth.ts`, `src/http-util.ts`, `src/errors.ts`, `wrangler.toml`). Hono adoption NOT made. | Plan §9 options were "Worker-native rewrite / Hono adoption (not currently used)". The rewrite is the plan's recommended change for both skills, is reversible, and is documentation-only. Hono adoption would be a new dependency (framework + code changes), which the task forbids the batch from deciding. The Worker-native guidance is written identically in both skills (Order §4 item 3). |
| D-DESIGN-SYSTEM-1 | **Scope-label, don't delete** the Slide System section in `design-system`. | Plan offered "vendor the source-of-truth files or delete the section". There is nothing to vendor from (the files exist nowhere in the repo — they belong to the upstream ClaudeKit project), and the shipped scripts + all 8 CSVs are present and verified. Deletion would destroy a working reference library on a preliminary basis (same reasoning as plan §10 for the Cloudflare dumps). The scope header makes the section unusable-as-written until the files are supplied, which achieves finding 1's safety goal without the deletion. Reversible: a later batch can delete it with one edit if the owner wants it gone. |
| D-DESIGN-INTELLIGENCE-1 | **Add a Compose output format** (Format 4) rather than marking the skill web-only. | Plan finding 1 offered either. The Compose format is grounded in files that exist (`Tokens.kt`, `Theme.kt`, `docs/DESIGN-SYSTEM.md`) and keeps the skill usable for HariMu; the web formats are retained but labelled web-only. Reversible: the section can be removed if the owner prefers web-only. |

### 6.2 Deferred — genuinely need the owner (decision-independent part done, adoption not made)

| ID | Exact question for the owner | What was done instead |
|---|---|---|
| **D-TEST** | "Should HariMu add Compose UI-test dependencies (`ui-test-junit4`, `ui-test-manifest`) and bump the Compose BOM from 2025.05.00 (Compose 1.8.x) to a version shipping `ui-test` 1.11.0-alpha03+ so the v2 test APIs are available — and should it also adopt Turbine, Roborazzi or Paparazzi, and UI Automator as test dependencies? Until you decide, `android-testing` stays scoped as edited in this batch (v2 guidance conditional, KMP section KMP-only)." | Prerequisites block, KMP scoping, not-configured labels, link/external fixes (§1.2.1). The v2 guidance stays conditional on the adoption. Adopting means adding test dependencies and bumping the Compose BOM — an app/build change, out of scope for a skills-only batch and explicitly needing owner approval per the plan. No adoption, dependency, or test result was invented. |
| **D-MAESTRO** | "Should HariMu adopt Maestro for E2E verification — install step, committed `.maestro/` flows, and a CI emulator-job step running `maestro test .maestro/` — and, if device-farm runs are wanted, a `maestro cloud` account and budget? Until you decide, `android-e2e-verification` stays a proposal and E2E proof is instrumented tests (`connectedDebugAndroidTest`) plus `android screen` / `android layout` verification." | Re-scope to existing E2E tooling, Maestro kept as a labelled proposal, dangling references fixed, example grounded, install/CI/release claims qualified (§1.2.2). Adopting means an install step, a `.maestro/` directory with flows, and a CI emulator-job step — app-repo changes needing explicit owner approval per the Operating Contract. No Maestro wiring was created or claimed. |
| **D-HONO (adoption half)** | Adopt Hono for `backend/ai-gateway`? | Worker-native rewrite applied; Hono examples removed; the skill states adoption is a separate owner decision. No Hono dependency, code, or config was added or implied. |
| **D-24 (observability tooling)** | Adopt Firebase Crashlytics + Timber + Macrobenchmark (new dependencies, Gradle plugin, CI wiring), or retarget observability at existing tooling? | Skill scoped honestly: tooling labelled "not configured", steps that need it labelled "adoption required", what exists today (Play Vitals, `android.util.Log`, `reportFullyDrawn`) stated. No adoption invented; no SDK presented as configured. |
| **D-25 (observability)** | Add `-assumenosideeffects` to `app/proguard-rules.pro`? | False claim removed and corrected; the rule-addition is recorded here, not made (repo change, needs owner approval). |
| **D-26 (observability)** | Create `docs/runbooks/` (with index/README), or retarget runbooks to an existing docs location? | Skill states the directory does not exist and the step cannot be completed until it is created. No directory created (outside skill docs). |
| **D-46 (kill-switch host)** | Which remote-config host for kill switches — Cloudflare Worker + KV, or static JSON on CDN/R2 — and wire the app to read it? | §6 scoped as a design, not a procedure; both available options named; Supabase template kept as the worked example. No backend or app wiring invented. |
| **D-45 follow-up (release-pipeline)** | Publish the native template as a real workflow (`.github/workflows/`) / wire Play Publisher / Firebase App Distribution? | Template delivered as a template only; it uploads nothing. The `kotlin-android-ci` skill already records Play Publisher and App Distribution as not configured in this repo. |
| **Benchmark / Baseline Profiles (APO-1)** | Create a benchmark module and wire Baseline Profiles / JankStats (new module + dependencies + CI)? | Skill marks Macrobenchmark and Baseline Profiles absent/aspirational and labels setup as explicit pre-work. Actually creating a benchmark module or wiring Baseline Profiles / JankStats is a repo/setup decision, not a skills-doc edit, and was not done. Owner decision needed before the skill can present those rungs as runnable. |
| **`android` CLI adoption (ACL-1/ACL-2)** | Should the team install the `android` CLI at all, and which install path / checksum to trust? | Skill probes first, falls back to `adb` + Studio, and requires download-inspect-verify before executing any installer; it does not claim the CLI is available. No live check of the install URLs was run. |
| **Version policy for `metadata.version` (ACC-5)** | What is the version-update process for skill metadata? | The meaningless `owners` field was dropped, but no version-update process was invented. That is a Stage 2 convention question. |
| **`allowed_tools` vs `allowed-tools` spelling** | Which spelling does a loader honour? | Left as-is in `design-workflow` (and `android-kotlin-coroutines`, AKC-6); which spelling a loader honours is unverified repo-wide and must be settled once, not per skill. |
| **D-API (carried from Stage 4)** | `api-endpoint-creator` — quarantine vs retire vs full rewrite? | Still deferred. The skill stays quarantined as Stage 4 left it and stays in the lock (§3.2). The decision moves to a later stage; the skill must not be re-added to the lock before it is decided (it was never removed — see §3.2). |
| **D-20 (boundary)** | Boundary vs the 4 other android-security skills / merge for `mobile-security-coder`? | Stage 3 decision + Batch 3 (Stage 6) boundary pass. Working split stated in the skill meanwhile (§1.3.6). |
| **D-DESIGN-SYSTEM-1 (deletion option)** | Delete the Slide System section in `design-system` outright? | Scope-labelled and kept (§6.1); a later batch can delete it with one edit if the owner wants it gone. |
| **Compose adaptation / KMP salvage** | Write a Compose adaptation of `antislop-layoutmobile`? Salvage the Android parts of `compose-multiplatform-patterns` into the Compose family? | Deferred by the applied scope labels (§6.1); they remain future work, not silent gaps. |

## 7. Validation (consolidated)

### 7.1 Per-group validation (from the group reports)

- **Group A:** complete `git diff` review for its files (P1 skills: 21
  files, +422/−149; top-up hunks reviewed individually); frontmatter
  validation (PyYAML parse; `name` == directory, `description` present)
  for all 13 touched skills — pass; H1 presence in all 13 touched
  entrypoints — pass; local-link resolution across all edited files —
  pass, with one expected exception (the `android-cli` screenshot path
  pattern, see §7.2); `agents/openai.yaml` validity for the 3 edited files
  — pass; leftover-defect greps clean; example `rg` checks executed and
  match (nav edge-case `rg` matches `HariMuNavigator.kt:14-17`; nav
  failure-recovery `rg` matches the manifest deep link,
  `MainActivity:220`, `CloudConnectionsCard:171`; perf failure-recovery
  `rg` returns no matches, the expected result proving the rungs absent);
  `bash -n` on both rewritten `run_examples.sh` — pass; KSP-floor
  verification done (repo evidence + official AGP 9.0 release notes
  fetched 2026-11-30).
- **Group B:** full diff reviewed (6 files, +96/−50); local links /
  referenced files exist (all cited skill names checked against
  `.agents/skills/`); dead-reference sweep — zero live occurrences remain;
  frontmatter parses with `name` == directory and `description` present in
  all 6; repo facts re-verified at edit time (Compose BOM, no `ui-test`
  deps, `applicationId`, no `.maestro/`, CI emulator job, no
  `DESIGN.md`/root `AGENTS.md`/`CLAUDE.md`, 0 Retrofit/Hilt/Koin/UseCase
  references, 29 Repository files, `AiClient`, `AppContainer`,
  antislop lock entry @ `f07c572`).
- **Group C:** full diff reviewed (12 modified + 1 new file, +359/−220);
  local links — every Markdown link in the edited files resolves, none
  broken; frontmatter — all 8 parse with `name` == directory and
  `description` present; syntax — new template parses as YAML,
  `fetch-background.py` passes `py_compile`, all 3 Python blocks in
  `python-nginx.md` pass `ast.parse`; residual dead-reference greps clean.
- **Lock worker:** `python3 -m json.tool` — valid JSON; raw-text
  duplicate-key check — no duplicate keys; coverage 84/84; `repoPath`
  existence 84/84; existing-20 preservation — 0 values changed, only
  `repoPath` added; keys alphabetical; field order uniform; new-entry field
  rules 64/64; hash re-verification 84/84 recompute exactly from the HEAD
  tree (independent re-implementation, second run), incl. `antislop` and
  `cloudflare-deploy` (312 files) spot-checked.

### 7.2 Consolidation re-run (by the consolidator, 2026-11-30, HEAD `2c45e90`)

| Check | Result |
|---|---|
| All 23 P1 skills from plan §3 appear in this report | **23/23** (§1.1–§1.3) |
| The 11 top-up finding IDs appear as closed | **11/11** (§2: R00-3, R00-4, R00-5, R00-6, ABW-2, ABW-3, ACC-4, ACC-5, AIS-4, AKC-4, AKC-5; R00-7 noted already closed in Stage 4) |
| Frontmatter over the 23 edited P1 `SKILL.md` files (YAML parse; `name` == directory, `description` present) | **23/23 pass** |
| Local links over the 23 edited P1 `SKILL.md` files | **52 checked, 0 broken**; 1 expected exception: `android-cli` `screenshots/switch_2_screenshot.png` is a *template path pattern* for a file the agent creates at runtime (the audit's fix for ACL-3), not a link to an existing file |
| Diff scope check (§8) | Stage 5 edits touch only skill docs + `skills-lock.json` + `Docs/AgentSkills/` + the root top-up files (`SKILL.md`, `01-ARSITEKTUR.md`, `docs/DECISIONS.md`); `02-KATALOG-FITUR.md` change is Stage 4; `app/**`, `gradle/libs.versions.toml`, `docs/CI-FIX-LOG.md` are concurrent non-skills work |
| Lock re-validation after the §3.3 normalisation | JSON valid; **84/84** coverage; **84/84** repoPaths resolve; no duplicate names; keys alphabetical; **64/64** local entries have `skillPath: null` with `repoPath` kept; **20/20** original entries keep their `skillPath`; original-20 field changes (excl. `repoPath` add): **none**; `computedHash` unchanged by the normalisation: **84/84** |
| Hash sample re-verified from the HEAD tree after normalisation | `antislop`, `cloudflare-deploy`, `agp-9-upgrade`, `harimu-android-dev` (root) — **4/4 match** |
| Worktree drift vs stored hash (re-measured) | **43/84** differ (see §3.5; lock worker measured 31/84 before the Stage 5 edits landed) |

### 7.3 Checks not run, and why

- **No repo skill-check script exists** (Stage 4 found none; re-checked by
  all groups: no script or workflow in the repo validates skills). The
  Standard §7 / Metadata Guide §6 checks above were hand-run, as the plan
  prescribes. No automated skill linter was run (none exists); no
  test-suite run (skills-only change; no app code touched by Stage 5).
- **The `gradle :app:testDebugUnitTest` happy-path commands** in the two
  rewritten `run_examples.sh` scripts (Group A) were **not executed**
  (each is a full unit-test run; the navigation one alone is a multi-minute
  Gradle invocation and the observability one is `assembleDebug`). The test
  class (`HariMuUiAndNavigationTest`) and the `assembleDebug` task were
  verified to exist / be real CI tasks, and the `rg` halves of both scripts
  were executed and match. Running the Gradle halves is left to CI or a
  later verification pass.
- **No live check of the `android` CLI install URLs** (ACL-1/ACL-2): the
  skill now requires verifying an install URL before use rather than
  claiming the URLs work — the URLs were not fetched in this batch.
- **No web verification of the AGP 9.0 release-notes URL beyond the fetch**
  reported in §1.1.1 (page fetched 2026-11-30, confirmed the AGP 9.0.1
  release-notes content and the KGP/KSP compatibility statements used).
- **No TypeScript compile-check** of the rewritten Worker examples (Group
  C; no `tsc` run against the skill snippets — the examples are adapted
  from the gateway's own compiling code, quoted or paraphrased, but were not
  compiled as a standalone file).
- **No live run** of the new GitHub Actions template (Group C; it is a
  template, not a workflow — it has not been copied into
  `.github/workflows/` or executed in CI).
- **No pytest run** of the design-system test suite (Group C; `pytest` is
  not installed in this environment — `ModuleNotFoundError`, same as in
  Stage 1). The `node --check`-style verification of the `.cjs` scripts was
  not re-run (scripts unmodified except the `fetch-background.py` docstring,
  which passed `py_compile`).
- **No `npx skills check`** (lock worker; the CLI is not installed or run
  in this repo).

## 8. Diff scope — what changed outside `.agents/skills/`

Working tree vs HEAD `2c45e90` (97 paths total; 84 under
`.agents/skills/`, including Stage 4 + Stage 5 edits and one untracked
`__pycache__/` directory). The 13 paths outside `.agents/skills/`:

**Stage 5-attributable:**
- `SKILL.md`, `01-ARSITEKTUR.md`, `docs/DECISIONS.md` — root top-up
  (§2.1: R00-3, R00-4, R00-5, R00-6; `docs/DECISIONS.md` entry 31).
  Note: `SKILL.md` and `01-ARSITEKTUR.md` also carry uncommitted Stage 4
  hunks, so no single +/- total is claimed for them.
- `skills-lock.json` — LOCK-1 completion (§3) + the §3.3 `skillPath`
  normalisation by this consolidation.
- `Docs/` (untracked) — the skills-program documents themselves (Stages
  0–5: inventory, audit, standards, plan, reports, this changelog).

**Not Stage 5 (present in the working tree from other work):**
- `02-KATALOG-FITUR.md` — Stage 4 (R00-7 header fix, 1 line: phase range
  "P0–P15" → "P0–P19"); no Stage 5 hunk.
- `docs/CI-FIX-LOG.md` — concurrent CI work (iter-18 row update), not the
  skills program.
- `app/build.gradle.kts`, `app/src/main/java/com/harimu/app/core/design/ToolInputComponents.kt`,
  `app/src/main/java/com/harimu/app/core/design/ToolResultComponents.kt`,
  `app/src/main/java/com/harimu/app/core/design/video/VideoPreview.kt`,
  `app/src/main/res/values-en/strings.xml`, `gradle/libs.versions.toml` —
  concurrent CI iter-18 work (6 files, +14/−1), not Stage 5. No Stage 5
  group touched `app/src/**`, build config, DB, or UI (each group report
  states this and their file lists contain no such path).

## 9. Order §3.4 pulled-forward one-liners — status after Stage 5

Stage 4 §7.4 records that **none** of the §3.4 one-liners was executed in
Stage 4. The ones touching P1 skills are done in this stage, inside the
skills' own P1 edits (not repeated anywhere else):

- `compose-state-and-effects` finding 1 — done in §1.1.5 (Group A).
- `antislop` findings 3, 5 and `antislop-layoutmobile` finding 1 — done in
  §1.2.3/§1.2.4 (Group B; Group B verified at batch start that no antislop
  file was modified in Stage 4).
- `cloudflare` finding 1, `mobile-security-coder` D-17,
  `observability-and-instrumentation` D-23, `release-pipeline` D-45/D-46 —
  done in §1.3.1/§1.3.6/§1.3.7/§1.3.8 (Group C).

The remaining §3.4 items touch **P2 skills** and are therefore Stage 6
work, not Stage 5: `antislop-code` finding 1, `antislop-copywriting`
finding 1, `antislop-ui` finding 1, `compose-animations` finding 1,
`compose-component-design` finding 1, `compose-ui-testing-patterns`
finding 1, `gateway-workers` finding 1, `r8-analyzer` D-40,
`source-driven-development` D-55, `workers-best-practices` D-76.
(Verified: none of those skill files is modified in the working tree.)

## 10. Files changed by Stage 5 (all groups + consolidation)

**Group A (29 files):** `.agents/skills/agp-9-upgrade/SKILL.md`;
`android-cli/SKILL.md`; `android-navigation-deeplinks/SKILL.md`,
`agents/openai.yaml`, `references/patterns.md`, `references/scenarios.md`,
`scripts/run_examples.sh` (mode 100644 → 100755);
`android-performance-observability/SKILL.md`, `agents/openai.yaml`,
`references/patterns.md`, `references/scenarios.md`,
`scripts/run_examples.sh` (mode 100644 → 100755);
`compose-state-and-effects/SKILL.md`, `references/local-state.md`,
`references/side-effects.md`, `references/state-hoisting.md`;
`dependency-conflict-resolver/SKILL.md`;
`gradle-build-performance/SKILL.md`; `gradle-kotlin-dsl-doctor/SKILL.md`;
`design-workflow/SKILL.md`, `checklists.md`; plus top-up (8 files):
`SKILL.md`, `01-ARSITEKTUR.md`, `docs/DECISIONS.md`,
`android-background-work/SKILL.md`,
`android-coil-compose/SKILL.md`, `agents/openai.yaml`,
`android-intent-security/SKILL.md`, `android-kotlin-coroutines/SKILL.md`.

**Group B (6 files):** `android-testing/SKILL.md`;
`android-e2e-verification/SKILL.md`; `antislop/SKILL.md`;
`antislop-layoutmobile/SKILL.md`; `compose-multiplatform-patterns/SKILL.md`;
`api-and-interface-design/SKILL.md`.

**Group C (12 modified + 1 new):** `cloudflare/SKILL.md`;
`api-security-hardening/SKILL.md`, `references/python-nginx.md`;
`cloudflare-security-hardening/SKILL.md`; `design-intelligence/SKILL.md`;
`design-system/SKILL.md`, `scripts/fetch-background.py` (docstring only);
`mobile-security-coder/SKILL.md`;
`observability-and-instrumentation/SKILL.md`;
`release-pipeline/SKILL.md`, `templates/android-github-actions.yaml`
(new), `templates/codemagic.yaml`, `templates/app_config.sql`.

**Lock worker (1 file):** `skills-lock.json` (552 insertions, 20
deletions vs HEAD).

**Consolidation (this report + changelog + lock normalisation):**
`Docs/AgentSkills/AUDIT/05_P1_REMEDIATION_REPORT.md` (this file, new);
`Docs/AgentSkills/CHANGELOG.md` (Stage 5 entry appended);
`skills-lock.json` (§3.3: 64 `skillPath` values set to `null`);
deleted after verification: `Docs/AgentSkills/AUDIT/05_P1_REMEDIATION_REPORT_A.md`,
`05_P1_REMEDIATION_REPORT_B.md`, `05_P1_REMEDIATION_REPORT_C.md`,
`05_P1_REMEDIATION_REPORT_LOCK.md` (content fully preserved above —
verified by re-reading all four in full before merging and by the §7.2
coverage checks).

**Not touched by Stage 5:** `app/src/**`, build config (except the
concurrent non-skills work listed in §8), DB, UI, any P2/P3 skill (other
than the §3.4 one-liners in §9, which belong to Stage 6). No commit, push,
merge, or branch change was made by any Stage 5 group or by this
consolidation.

**Stop after Stage 5 consolidation — do not start Stage 6.**
