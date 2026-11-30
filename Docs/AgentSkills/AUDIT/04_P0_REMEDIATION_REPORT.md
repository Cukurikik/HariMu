# 04 — P0 Remediation Report (Stage 4, consolidated)

**Stage:** 4 — Remediate P0 Batch 1 (20 skills). **Date:** 2026-11-30 (WIB).
**Repository:** `Cukurikik/HariMu`, branch `main`, HEAD `2c45e90` at the time the
groups ran (see note on concurrent CI work in §6).
**Plan:** `Docs/AgentSkills/ROADMAP/03_ALL_SKILLS_REMEDIATION_PLAN.md` §2 (P0)
+ `Docs/AgentSkills/ROADMAP/03_IMPLEMENTATION_ORDER.md` §3 (Batch 1).
**Audit:** `Docs/AgentSkills/AUDIT/01_FINDINGS_REGISTER.md` (393 findings) and
`01_INDIVIDUAL_SKILL_AUDIT.md`.

**Result: 20/20 P0 skills edited.** 44 files changed (+644/−367 in
`git diff --stat`, skill docs + `02-KATALOG-FITUR.md` only; see §6), including
1 file deletion (`android-coil-compose/scripts/run_examples.sh`). No commit,
push, merge, or branch change. No `app/src/**`, build-config, DB, or UI
change. `skills-lock.json` was not touched (Batch 2 / Stage 5 work).

This report consolidates the three group reports produced by the parallel
Stage 4 groups — Group A (7 skills), Group B (7 skills), Group C (6 skills) —
which were merged verbatim in substance and then **deleted** after
verification that every finding ID, file change, decision, and deferred item
they record is preserved here (see §8). The group reports' per-group
validation tables are reproduced in §5; §5.4 records the consolidation-time
re-run of the mechanical checks.

## 0. Scope rule and method

- **In scope:** every High finding for the 20 P0 skills, plus every
  Medium/Low finding that (a) a group task enumeration named, (b)
  `03_IMPLEMENTATION_ORDER.md` §3 explicitly assigns to Batch 1, or (c) was a
  small fix inside a file/block already being edited for a P0 item ("same edit
  pass" — plan §2 audit-timing language, e.g. "later for R00-3–R00-7
  (accuracy clean-up in the same edit pass)"). Group B applied rule (c)
  systematically; Group A applied a narrower rule (its task enumeration +
  order-doc §3 assignments only). The difference is reconciled in §7 — it
  left 10 findings open that the plan's "same edit pass" language covers.
- **Shared passes first** (order §3.1), then per-skill remainders (order
  §3.2): Media3 pin pass, Hilt pass, Orbittasks pass (P0 part), dead-link
  pass (P0 part), security-snippet fixes, licence pass for P0 skills,
  scripts-executable for P0 skills.
- **Out of scope, by design:** all P1/P2/P3 work; the §3.4 pulled-forward
  one-liners in P1/P2 skills (see §7.4 — **not executed** by any group);
  `skills-lock.json` completion (Batch 2); any app code, build config, DB,
  or UI change.
- **Verification standard:** every replacement was checked against the repo
  (version catalog, app code, manifests, workflows) or an authoritative
  external source, not assumed. Where a cited fact could not be verified, it
  is recorded in §5.5 rather than asserted.

## 1. Shared passes

### 1.1 Media3 pin pass (4 skills — Group C)

`1.10.1` → `1.6.1` in frontmatter (`target_media3_version`) and in the pin
rule of all four Media3 skills, verified against
`gradle/libs.versions.toml:13` (`media3 = "1.6.1"`). The pin rule now reads
"pin via `libs.versions.toml`, do not hard-code". `last_reviewed` refreshed
to `2026-11-30` in all four.

API re-check against 1.6.1 (upstream Media3 release notes,
developer.android.com, read 2026-11-30): the `androidx.media3.inspector`
module (`MetadataRetriever`, `MediaExtractorCompat`) was introduced in
**1.9.0**, and `FrameExtractor` moved to the separate
`media3-inspector-frame` module in **1.10.0**; `LottieOverlay` moved to the
separate `media3-effect-lottie` module in **1.10.0**; 1.6.0 introduced
`MediaExtractorCompat` (in `exoplayer`) and the experimental frame extractor.
So the inspector skill's MUST rules were 1.9/1.10-only and unusable at the
repo pin — they are now explicitly version-gated (see §2.16) instead of
silently re-pinned.

Transformer/Effect APIs (`Transformer`, `EditedMediaItem`, `Composition`,
`media3-effect`) were re-checked against 1.6.1 by repo evidence: HariMu's own
`app/src/main/java/com/harimu/app/core/media/Media3TransformerEngine.kt`
uses them at the 1.6.1 pin.

Post-edit verification: `grep -rn "1.10.1" .agents/skills/media3-*/` returns
nothing (re-verified at consolidation — still clean).

### 1.2 Hilt pass (3 skills — Group A)

`android-background-work` (ABW-1), `android-data-persistence` (ADP-1/ADP-2),
`android-kotlin-coroutines` (AKC-3): Hilt prescriptions replaced with the
identical `AppContainer` pattern, verified against the app code
(`HariMuApp` implements `Configuration.Provider`; `AppContainer` is
constructed in `HariMuApp.onCreate`; `AppDatabase.create(context)` is
`Room.databaseBuilder(...).build()` at `core/data/AppDatabase.kt:50-61`;
`AreaLookupScreen` provisions its ViewModel via
`UserViewModel.Factory(container)`).

Two corrections to the audit's own wording were made on code evidence and
are recorded, not silently applied:

- ABW-1: the audit said a "custom WorkerFactory" is wired in
  `HariMuApp.workManagerConfiguration`. The code does not support it —
  `workManagerConfiguration` is a plain `Configuration.Builder()` with no
  `WorkerFactory`; `ToolJobWorker` reaches the container via
  `(applicationContext as? HariMuApp)?.container`. The skill states the
  verified pattern and explicitly says no `WorkerFactory` is wired.
- ADP-1/ADP-2: HariMu has no Retrofit/`TaskApi`-style layer; history /
  favorites / vault are local-only, and where a repository genuinely needs
  the network it goes through `AiClient` (`container.aiClient`, Cloudflare
  AI Gateway).

Post-edit verification: `grep -ri hilt` over the three skills returns only
labelled "no Hilt" notes (re-verified at consolidation — still clean).

### 1.3 Orbittasks pass, P0 part (3 skills — Groups A + B)

`android-coil-compose` (ACC-1), `android-media-files-sharing` (AMF-1),
`android-ui-states-validation` (findings 1–2): all runnable examples
re-pointed at verified real HariMu surfaces, `run_examples.sh` fixed or
deleted, `metadata.test_targets` fixed.

- Coil: examples now use the `WeatherScreen` condition icon (`AsyncImage`,
  remote `iconUrl`, `WeatherScreen.kt:304`) and the `EarthquakeScreen` BMKG
  shakemap (`AsyncImage`, remote URL, `EarthquakeScreen.kt:237`); commands
  are `gradle :app:testDebugUnitTest --tests "com.harimu.app.Nusantara*"` /
  `...NusantaraAndUtilitiesUiTest` (test classes verified to exist);
  Roborazzi step removed with an explicit note that Roborazzi is not a repo
  dependency; `scripts/run_examples.sh` (non-executable, `cd` into
  nonexistent `examples/orbittasks-compose`) was **deleted** — the
  `scripts/` directory is gone with it.
- Media-files-sharing: `test_targets` re-pointed at
  `core/files/FileStorageManager.kt` and `core/design/ToolFileComponents.kt`;
  the three example commands are now runnable `rg` checks; `run_examples.sh`
  rewritten to actually run them (was echo-only with the wrong canonical
  path `skills/android-media-files-sharing`; fixed to
  `.agents/skills/android-media-files-sharing`); executable bit set
  (100644 → 100755).
- UI-states-validation: `test_targets` re-pointed at
  `feature/nusantara/EarthquakeViewModel.kt` and
  `feature/toolscreen/ToolViewModel.kt`; the three example commands replaced
  with runnable checks (`rg` over the real `*UiState` holders;
  `gradle testDebugUnitTest` for the failure-recovery case, with the
  emulator note); `run_examples.sh` rewritten the same way, executable bit
  set.

Post-edit verification: `grep -rni orbittasks` over the three skills returns
nothing except the intentional Roborazzi note (re-verified at consolidation
— still clean).

### 1.4 Dead-link pass, P0 part (Groups A + B)

- `android-profiler` (APR-1/2): the router mechanism fix — workflow
  discovery rewritten to list files with `find` and identify them by opening
  description + plain-text `keywords:` block, **not** by a frontmatter
  `name:` key (no workflow file has frontmatter); `grep_search` replaced
  with `rg`/`grep` via shell (APR-4, same pass). Example path corrected to
  `.agents/skills/android-profiler` with a persistent-anchor rule (APR-2).
- `android-security-hardened` (ASH-1/4/5): Guides section added linking both
  reference files (ASH-1); dead `android-ci-cd-expert` link retargeted to
  the `r8-analyzer` skill (ASH-4); all 24 quick-guide links retargeted from
  nonexistent `android-security.md` to `android-security-ninja.md`, dead
  `INDEX-sections.md` link replaced with a pointer to the full guide's Table
  of Contents, and the remaining dead outbound links trimmed/retargeted
  (ASH-5 — see the ASH-5 decision in §4.2).
- `android-accessibility` (AAC-1/2/4): dangling
  `../../references/android-cli-reference.md` references removed (point at
  the `android-cli` skill); deprecated no-op `android layout --diff`
  replaced with the dump-and-diff approach documented in
  `android-debugging`; pipe to nonexistent `review_target_sizes.sh`
  replaced with a self-contained `jq` filter (tested verbatim — see §5.1).
- `investigation-mode`: `root-cause-tracing` retargeted to the existing
  `.agents/skills/systematic-debugging/root-cause-tracing.md`;
  `uncertainty-verification` and `task-direction-approval` dropped as
  required sub-skills and inlined; "Sequential-thinking" replaced with an
  explicit hypothesis/evidence step.
- `cloudflare-worker-dev`: the References section (pointing at a nonexistent
  `references/` directory: `kv-patterns.md`, `durable-objects.md`,
  `debugging.md`) replaced with a Related skills section pointing at
  existing skills (`cloudflare`, `durable-objects`, `cloudflare-deploy`,
  `workers-best-practices`). No stub files were created.
- `wrangler-coder` (D-87): content fix done with its own section edit, not
  the link pass (see §2.19).

### 1.5 Security-snippet fixes (Groups A + B)

- `android-intent-security` (AIS-1/2): `setStrictColumns(true)` /
  `setStrictGrammar(true)` guarded with
  `if (Build.VERSION.SDK_INT >= 30)` (both added in API 30; `setStrict()`
  itself is API 11 and stays unguarded); the false "always available since
  minSdk is 36" comment replaced with the real facts (minSdk 26, targetSdk
  36, `app/build.gradle.kts:16-17`). The forgeable `validateIntent`
  (`hasExtra("VALID_PAYLOAD_MARKER")`) removed entirely; §4 now validates
  what a sender cannot forge — `ACTION_VIEW` + `harimu://oauth` data URI +
  resolved component's `packageName` — and states explicitly that an extra's
  presence proves nothing.
- `android-security-hardened` (ASH-2/3): `EncryptedSharedPreferences`
  example annotated (the `androidx-security-crypto` library is **not** in
  the version catalog); Dependencies section rewritten (the four libraries
  are not in `gradle/libs.versions.toml` — verified by grep; "add
  deliberately with license/size review per root skill §2 rules 8–9");
  forward-looking rows marked (Certificate Transparency API 37,
  cross-profile loopback Android 17, key-count cap target SDK 37, Room 3
  section); cleartext rule reworded to the target-36 truth (default `false`
  since API 28). Two further false-tooling claims found by grep while
  editing were fixed in the same pass: `./gradlew detekt` (no detekt plugin,
  no `gradlew`) replaced with the repo's real ktlint-CLI step, and
  `./gradlew dependencyCheckAnalyze` (no such plugin) replaced with a note
  that no vulnerability scanner is wired in CI today.

### 1.6 Licence pass, P0 skills (Groups A + B)

The dangling frontmatter line `license: Complete terms in LICENSE.txt` was
removed where no `LICENSE.txt` exists in the skill directory:
`android-intent-security` (AIS-3) and `android-profiler` (APR-8). Inventing
license terms was not an option; restoring the file from upstream was not
in scope for these two skills.

**Not reconciled in Stage 4:** the plan (§8.4 / order §2 item 4) requires
the implementing batch to reconcile the Standard's "11 findings" against
the 9–10 greppable rows in the register before closing the licence pass.
That reconciliation was **not performed** — open item for the coordinator
(see §7.5).

### 1.7 Scripts-executable pass, P0 skills (Group B)

Executable bit set (100644 → 100755) on the two rewritten
`run_examples.sh` scripts (`android-media-files-sharing`,
`android-ui-states-validation`) and on the profiler's bundled
`references/perfetto/bin/trace_processor` (APR-6).
`android-coil-compose/scripts/run_examples.sh` was deleted, not fixed
(§1.3).

## 2. Skill-by-skill change log

### 2.1 `harimu-android-dev` (`./SKILL.md`) — R00-1, R00-2 [High]; R00-7 closed incidentally

**Files changed:** `SKILL.md`, `02-KATALOG-FITUR.md` (1 line).

- **R00-1:** removed the dangling "Urutan kerja ada di
  `03-PROMPT-BERTAHAP.md`" (`SKILL.md:18`; file does not exist and has no
  git history). §1 now states the work order follows the **Fase** column in
  `02-KATALOG-FITUR.md` (P0–P19) and that no separate
  `03-PROMPT-BERTAHAP.md` exists. The same dangling reference in
  `02-KATALOG-FITUR.md:4` ("Fase: merujuk ke `03-PROMPT-BERTAHAP.md`
  (P0–P15)") was replaced with "lihat kolom Fase per baris (P0–P19)".
- **R00-2:** §1 resynced from the catalog, verified by counting
  `02-KATALOG-FITUR.md` (182 table rows: Core 16, Video 30, Audio 28,
  Image 47, PDF 21, Converter 28, Nusantara 12; sum = 182): "6 grup" →
  **7 grup (182 entri)**; Core list extended with the 7 missing tools (AI
  Chat, AI Translate, AI Weather, Konversi Mata Uang, Kamus, Jadwal Sholat,
  Cari Kode Pos & Wilayah); **Nusantara** added as group 7 (12 tools).
  Added the source-of-truth rule: the catalog governs counts/groups and §1
  must be re-synced when the catalog changes.
- **R00-7 [Low] — closed incidentally by the R00-1 line edit:** the
  catalog header that said phases are "P0–P15" is the same
  `02-KATALOG-FITUR.md:4` line rewritten for R00-1; it now reads
  "(P0–P19)", which is exactly the R00-7 fix. Verified in the file at
  consolidation.
- **Verification note:** the audit's "±156 unique implementations" figure
  was **not** re-asserted — counting distinct tool names in the catalog
  gives 182 distinct names, and no reliable shared-implementation count was
  established, so §1 states entries only (182), not implementations.
- **Deliberately not changed:** R00-3, R00-4, R00-5, R00-6 — see §7.1.
  R00-8: no change (verified accurate).

### 2.2 `android-accessibility` — AAC-1, AAC-2 [High]; AAC-3, AAC-4 [Medium]; AAC-5, AAC-6 [Low]

**Files changed:** `.agents/skills/android-accessibility/SKILL.md`.

- **AAC-1:** both references to the nonexistent
  `../../references/android-cli-reference.md` removed; passages now point at
  the `android-cli` skill (verified to exist and to document `layout`,
  `screen`, `studio render-compose-preview`, `preview`).
- **AAC-2:** the deprecated no-op `android layout --diff` recommendation
  replaced with the working approach documented in `android-debugging`:
  dump with `android layout -o layout-before.json` /
  `-o layout-after.json` and `diff` the files. The skill now states
  `--diff` is a deprecated no-op (verified in the `android-cli` help dump:
  "`-d, --diff` Deprecated; no-op flag").
- **AAC-3:** the unverified `android studio render-compose-preview
  --print-semantics <file> <composable>` command removed. Verified against
  the `android-cli` help: no `--print-semantics` flag and no
  `<file> <composable>` positionals exist. Replaced with
  `android preview render`, which renders `@Preview` functions without a
  device or IDE and can export component-tree JSON; the Studio path is
  described only as rendering a preview, with an explicit "do not use that
  syntax" for the old form.
- **AAC-4:** the pipe to nonexistent `review_target_sizes.sh` replaced with
  a self-contained `jq` filter that parses the documented bounds format
  (`"[x1,y1][x2,y2]"`, per `android-cli` SKILL.md) and prints only buttons
  smaller than the 48px threshold, with a density-conversion note. The
  filter was **tested verbatim** (extracted from the file, run with `jq`
  against sample layout JSON): it flagged a 29×29px button and passed a
  300×400px button.
- **AAC-5:** "guaranteed contrast" softened to "designed to meet contrast —
  verify custom/AMOLED theme pairs with a contrast check" on all three
  pairings.
- **AAC-6:** added a "HariMu grounding" paragraph: apply the checklist to
  the generic `ToolScreen`, `WeatherScreen`/`EarthquakeScreen`, and the
  studios/editors; cites the UniversalConverter compact 48dp precedent
  (iter 17, `.heightIn(min = 48.dp)` on workflow-strip chips).
- **Deliberately not changed:** nothing remaining for this skill — all 6
  findings addressed.

**Task-wording note (Group A):** the group-A task described
`android-accessibility` as "ACC-1/2 Orbittasks pass". That skill has no
Orbittasks fixture, no `run_examples.sh`, and no `metadata.test_targets` —
the Orbittasks defect belongs to `android-coil-compose` (ACC-1). Group A
implemented the accessibility skill's actual P0 High findings instead
(AAC-1/AAC-2), and the Orbittasks fix in `android-coil-compose` (ACC-1).
This consolidation confirms that was the correct reading.

### 2.3 `android-background-work` — ABW-1 [High]

**Files changed:** `.agents/skills/android-background-work/SKILL.md`
(1 line changed).

- **ABW-1 (Hilt pass):** replaced "Inject dependencies via Hilt's
  `@HiltWorker` + `HiltWorkerFactory`, not service locators" with the repo's
  real pattern: constructor injection from the manual `AppContainer`; a
  worker reaches the container as `ToolJobWorker` does
  (`(applicationContext as? HariMuApp)?.container` → `container.jobManager`
  / `database` / `aiClient`). Verified against code: `HariMuApp` implements
  `Configuration.Provider`, `AppContainer` is constructed in
  `HariMuApp.onCreate`, and `HariMuApp.workManagerConfiguration` is a plain
  `Configuration.Builder()` — **there is no custom `WorkerFactory` in the
  repo**, so the skill now says so explicitly instead of repeating the
  audit's "custom WorkerFactory" phrasing (which the code does not support;
  see §1.2).
- **Deliberately not changed:** ABW-2, ABW-3 — see §7.2. ABW-4: no change
  (verified accurate).

### 2.4 `android-coil-compose` — ACC-1, ACC-2 [High]; ACC-3 [Medium]

**Files changed:** `.agents/skills/android-coil-compose/SKILL.md`,
`references/patterns.md`, `references/scenarios.md`,
`scripts/run_examples.sh` (**deleted**).

- **ACC-1 (Orbittasks pass):** all runnable examples re-pointed at verified
  real surfaces — `WeatherScreen` condition icon (`AsyncImage`, remote
  `iconUrl`, `WeatherScreen.kt:304`) and `EarthquakeScreen` BMKG shakemap
  (`AsyncImage`, remote URL, `FillWidth`, 260dp max height,
  `EarthquakeScreen.kt:237`). Commands are now
  `gradle :app:testDebugUnitTest --tests "com.harimu.app.Nusantara*"` /
  `...NusantaraAndUtilitiesUiTest` (test classes verified to exist). The
  Roborazzi step was removed with an explicit note that Roborazzi is not a
  repo dependency. `scripts/run_examples.sh` (non-executable, `cd` into
  nonexistent `examples/orbittasks-compose`) was **deleted** — the
  `scripts/` directory is gone with it. `metadata.test_targets` now lists
  the two real screens plus
  `app/src/test/java/com/harimu/app/NusantaraAndUtilitiesUiTest.kt` (all
  three paths verified to exist). `references/scenarios.md` rewritten the
  same way.
- **ACC-2:** dead handoffs `android-compose-foundations` /
  `android-compose-performance` retargeted to `jetpack-compose-performance`
  and `compose-component-design` (both verified to exist), in `SKILL.md`
  and `references/patterns.md` ("Handoff Shortlist").
- **ACC-3:** the Coil 3 network-module note in `references/patterns.md`
  rewritten for Coil 2: repo uses Coil 2.7.0
  (`gradle/libs.versions.toml:18`, `libs.coil.compose`), remote URLs load
  with the default network stack, no extra module needed; the
  explicit-module requirement is Coil 3-only.
- **Deliberately not changed:** ACC-4, ACC-5 — see §7.2. ACC-6: no change
  (verified accurate).

### 2.5 `android-data-persistence` — ADP-1 [High]; ADP-2 [Medium]; ADP-3, ADP-4 [Low]

**Files changed:** `.agents/skills/android-data-persistence/SKILL.md`.

- **ADP-1 (Hilt pass):** the Hilt `@Module`/
  `@InstallIn(SingletonComponent::class)` `DatabaseModule` sample deleted
  and replaced with the repo's real pattern: `AppContainer` holds
  `val database = AppDatabase.create(app)`; `AppDatabase.create(context)` is
  `Room.databaseBuilder(context.applicationContext, AppDatabase::class.java,
  "harimu.db").addMigrations(...).fallbackToDestructiveMigrationOnDowngrade().build()`
  (verified at `core/data/AppDatabase.kt:50-61`), plus an explicit "no Hilt
  in this project" note.
- **ADP-2:** the Step 4 repository sample rewritten with manual construction
  (no `@Inject`), no fictional `TaskApi`: local data via Room DAOs; where a
  repository genuinely needs the network it goes through `AiClient`
  (`container.aiClient`, Cloudflare AI Gateway) — HariMu has no
  Retrofit/`TaskApi`-style layer, and history/favorites/vault are
  local-only. Sync is labelled as local-only-optional.
- **ADP-3:** Proto DataStore section now states it is not wired in this repo
  — only `datastore-preferences` 1.1.7 is in the version catalog; Proto
  DataStore needs `androidx.datastore:datastore` + the protobuf plugin, to
  be added first.
- **ADP-4:** migration test now names the required
  `androidx.room:room-testing` artifact (align with Room 2.7.0) and states
  it is not in the version catalog or `app/build.gradle.kts`.
- **Deliberately not changed:** nothing remaining — all 5 findings addressed
  (ADP-5: no change, verified accurate).

### 2.6 `android-intent-security` — AIS-1, AIS-2 [High]; AIS-3 [Medium]; AIS-5, AIS-6 [Low]

**Files changed:** `.agents/skills/android-intent-security/SKILL.md`.

- **AIS-1:** the crashing snippet fixed — `setStrictColumns(true)` /
  `setStrictGrammar(true)` are now guarded with
  `if (Build.VERSION.SDK_INT >= 30)` (both added in API 30; `setStrict()`
  itself is API 11 and stays unguarded). The false comment ("always
  available since minSdk is 36") replaced with the real facts: minSdk 26,
  targetSdk 36 (`app/build.gradle.kts:16-17`), unguarded calls throw
  `NoSuchMethodError` on API 26–29.
- **AIS-2:** the forgeable `validateIntent`
  (`hasExtra("VALID_PAYLOAD_MARKER")`) removed entirely. §4 now validates
  what a sender cannot forge — `ACTION_VIEW` + `harimu://oauth` data URI +
  resolved component's `packageName` — and states explicitly that an extra's
  presence proves nothing and must never be presented as a security control.
- **AIS-3 (licence pass):** removed the frontmatter line
  `license: Complete terms in LICENSE.txt` (no `LICENSE.txt` exists in the
  skill directory; inventing license terms was not an option).
- **AIS-5:** added a fragments note at the top of "Code and configuration
  patterns": all snippets are fragments, names (`TargetActivity`,
  `ReplyReceiver`, `IMyService`, `SecureDataProvider`, `dbHelper`,
  `tableName`) are placeholders, not compilable as written.
- **AIS-6:** added a "HariMu applicability" section verified against
  `app/src/main/AndroidManifest.xml`: the only exported component is
  `MainActivity` (launcher + `harimu://oauth` OAuth deep link); services are
  non-exported; `FileProvider` (`${applicationId}.fileprovider`) is
  non-exported; no partner/family apps, so the signature-permission /
  exported-service patterns have no live surface today. Prerequisite
  corrected: Minimum API Level 23 → **26** (HariMu minSdk).
- **Deliberately not changed:** AIS-4 — see §7.2.

### 2.7 `android-kotlin-coroutines` — AKC-1, AKC-2 [High]; AKC-3 [Medium]

**Files changed:** `.agents/skills/android-kotlin-coroutines/SKILL.md`.

- **AKC-1:** the non-compiling retry snippet rewritten with
  `retryWhen { cause, attempt -> ... }` (exponential backoff via
  `2.0.pow(attempt.toDouble())`, delays 1s/2s/4s, max 3 attempts), with a
  comment that `Flow.retry`'s predicate has no attempt count — the undefined
  `retryCount` is gone.
- **AKC-2:** the leaking
  `CoroutineScope(Dispatchers.Main + supervisorJob)` ViewModel scope
  removed; replaced with `supervisorScope { }` inside
  `viewModelScope.launch` (cancelled with the ViewModel), with an explicit
  "do not build a standalone scope" warning.
- **AKC-3 (Hilt pass):** `hiltViewModel()` replaced with the repo's manual
  provisioning — `viewModel(factory = UserViewModel.Factory(container))`
  with the container passed as a screen parameter, as `AreaLookupScreen`
  does (`feature/area/AreaLookupScreen.kt:54-55`,
  `AreaLookupViewModel.Factory(container)`). "Related Skills" retargeted
  from nonexistent `android-jetpack-compose` / `android-architecture` to
  `compose-state-and-effects` and the root skill `harimu-android-dev` (both
  verified to exist).
- **Deliberately not changed:** AKC-4, AKC-5 — see §7.2. AKC-6: no change.

### 2.8 `android-media-files-sharing` — AMF-1 [High], AMF-2 [Low]

**Files changed:** `.agents/skills/android-media-files-sharing/SKILL.md`,
`references/scenarios.md`, `scripts/run_examples.sh`,
`agents/openai.yaml`.

- **AMF-1 (Orbittasks pass):** `metadata.test_targets` re-pointed at the
  real surfaces (`core/files/FileStorageManager.kt`,
  `core/design/ToolFileComponents.kt`); new **HariMu surfaces** section
  (FileProvider authority `com.harimu.app.fileprovider`,
  `file_paths.xml` paths, `contentUriForFile()` / `buildShareIntent()` /
  `buildOpenIntent()`, `PickVisualMedia`/`OpenDocument` helpers, result-card
  share action); all three example commands replaced with runnable `rg`
  checks against those files. `references/scenarios.md` — same three
  commands, same re-pointing. `scripts/run_examples.sh` rewritten to
  actually run the three checks (was an echo-only heredoc with the wrong
  canonical path `skills/android-media-files-sharing`); canonical path fixed
  to `.agents/skills/android-media-files-sharing`; executable bit set
  (100644 → 100755).
- **AMF-2:** covered by the same re-pointing (the second finding's commands
  are the same three checks).
- **`agents/openai.yaml`:** fixed malformed `default_prompt` ("when the
  request is about use modern Android…" → "…about Android file, media,
  picker, FileProvider, and share-sheet APIs…").
- **Deliberately not changed:** `owners: ["@android-agent-skills/maintainers"]`
  (no audit finding for this skill; the equivalent owners finding in
  `android-ui-states-validation` was fixed there). No P1/P2/P3 work.

### 2.9 `android-profiler` — APR-1, APR-2 [High]; APR-3, APR-4 [Medium]; APR-5, APR-6, APR-8 [Low]

**Files changed (8):** `SKILL.md`,
`recording/recording_orchestrator.md`,
`analysis/analysis_orchestrator.md`,
`analysis/workflows/perfetto-trace-analysis/perfetto_trace_analysis.md`,
`analysis/workflows/perfetto-trace-analysis/references/per_candidate_analysis.md`,
`recording/workflows/perfetto-trace-recording/perfetto_trace_recording.md`,
`references/env_setup.md`, `references/perfetto/bin/trace_processor`
(mode change only).

- **APR-1:** discovery rewritten in both orchestrators and in the two
  workflow files that repeat it (analysis step 6, per-candidate steps 3–4):
  list workflow files with `find` and identify them by opening description
  + plain-text `keywords:` block, **not** by a frontmatter `name:` key (no
  workflow file has frontmatter).
- **APR-2:** example path corrected from the nonexistent
  `/absolute/path/to/skills/profilers/android-profiler` to
  `.agents/skills/android-profiler`; added a persistent anchor (derive
  `$SKILL_ROOT` from the loaded `SKILL.md` location, re-derive each session
  because the variable does not persist).
- **APR-3:** `curl -O` from `google/perfetto/main/tools` replaced with a pin
  to release tag **`v59.1`** (2026-10-23) plus a verification step (compare
  `git hash-object` of each download against the git blob SHA from the
  GitHub contents API at that tag; abort on mismatch), a
  network-requirement note, and the fallback (do not run the helpers; use
  the device's own `trace_processor` or the skill's bundled wrapper).
  Note: the verification compares against the GitHub contents API blob SHA
  at run time rather than a hard-coded SHA-256, because GitHub publishes no
  per-file checksum for raw files; a hard-coded hash would have been
  invented.
- **APR-4:** `grep_search` replaced with `rg`/`grep` via shell in both
  orchestrators.
- **APR-5:** added H1 `# Android Profiler` and a short skill map (recording
  vs analysis vs references, all linked).
- **APR-6:** executable bit set on `references/perfetto/bin/trace_processor`
  (100644 → 100755).
- **APR-8 (licence pass):** removed dangling
  `license: Complete terms in LICENSE.txt` (no `LICENSE.txt` exists).
- **Deliberately not changed:** workflow content, `.pftxt` configs, hint
  files, PerfettoSQL reference (audit: preserve). No frontmatter was added
  to the 21 workflow files — the plan forbids that fix direction ("the fix
  must change the mechanism, not add frontmatter to 21 files"). APR-7: no
  change (Informational — workflow content is the strongest in the slice,
  preserved as-is).

### 2.10 `android-security-hardened` — ASH-1, ASH-2, ASH-3 [High]; ASH-4 [Medium]; ASH-5 [Medium]; ASH-6 [Low]

**Files changed:** `SKILL.md`,
`references/android-security-ninja-quick.md`,
`references/android-security-ninja.md`.

- **ASH-1:** new **Guides** section in `SKILL.md` linking both reference
  files (they were undiscoverable from the entrypoint); all 24 quick-guide
  links retargeted from nonexistent `android-security.md` to
  `android-security-ninja.md`; dead `INDEX-sections.md` link replaced with
  a pointer to the full guide's Table of Contents.
- **ASH-2:** `EncryptedSharedPreferences` example annotated
  (`androidx-security-crypto` is **not** in the version catalog);
  Dependencies section rewritten (the four libraries are **not** in
  `gradle/libs.versions.toml`, verified by grep; "add deliberately with
  license/size review per root skill §2 rules 8–9"; samples treated as
  patterns, not compiling code).
- **ASH-3:** loopback (Android 17) and Room 3 rows and the 50,000-key-cap
  rule marked forward-looking; scope note added (target SDK 36 / minSdk 26 /
  Room 2.7.0); cleartext rule reworded to the target-36 truth (default
  `false` since API 28); Certificate Transparency (API 37), cross-profile
  loopback (Android 17), key-count cap (target SDK 37), and the Room 3
  section marked forward-looking with a "do not apply to the current target"
  note.
- **ASH-4:** dead `android-ci-cd-expert` link retargeted to the `r8-analyzer`
  skill.
- **ASH-5:** dead outbound links trimmed/retargeted: `dependencies.md` →
  root-skill rules; `android-permissions.md` →
  `android-permissions-security` skill; `android-accessibility.md` →
  `android-accessibility` skill; `gradle-setup.md` → `r8-analyzer` skill;
  `android-ci-cd.md` → `kotlin-android-ci` skill; `INDEX-sections.md` →
  Table of Contents; footer cross-links to the never-vendored
  `crashlytics.md` / `gradle-setup.md` / `architecture.md` /
  `android-data-sync.md` / `android-strictmode.md` removed (with a note
  saying so); `../assets/libs.versions.toml.template` →
  `gradle/libs.versions.toml`; `assets/proguard-rules.pro.template` → the
  real `app/proguard-rules.pro`;
  `references/crashlytics.md` / `references/android-permissions.md` inline
  references fixed the same way. Decision: **TRIM, not re-vendor** — see
  §4.2.
- **ASH-6:** minimal **Workflow** added (inventory → prioritize → implement
  → verify with MobSF/OWASP MSTG → stop) + boundary line vs
  `android-security-best-practices`.
- **Anchor caution (verified, not assumed):** renaming the Room 3 / loopback
  / CT headings would have changed their GitHub slugs and broken the quick
  guide's 23 section anchors, so the headings were left byte-identical and
  the forward-looking marking lives in the section bodies. All 23
  quick-guide anchors were verified to resolve against the guide's headings
  (re-verified at consolidation — see §5.4).
- **Deliberately not changed:** the ninja guide's version-agnostic substance
  (server trust boundary, Keystore/StrongBox, pinning, Play Integrity
  flows); no new guide files created; no dependency added to the repo.

### 2.11 `android-ui-states-validation` — findings 1, 2 [High]; 3, 4 [Medium]; 5, 6 [Low]

Register IDs: `B-android-ui-states-validation-1`, `B-android-ui-states-validation-2`, `B-android-ui-states-validation-3`, `B-android-ui-states-validation-4`, `B-android-ui-states-validation-5`, `B-android-ui-states-validation-6`.
**Files changed:** `SKILL.md`, `references/patterns.md`,
`references/scenarios.md`, `scripts/run_examples.sh`,
`agents/openai.yaml`.

- **Finding 1 (Orbittasks pass):** `metadata.test_targets` re-pointed at
  real state holders (`feature/nusantara/EarthquakeViewModel.kt`,
  `feature/toolscreen/ToolViewModel.kt`); all three example commands
  replaced with runnable checks (`rg` over the real `*UiState` holders;
  `gradle testDebugUnitTest` for the failure-recovery case, with the
  emulator note); `references/scenarios.md` — same three commands;
  `scripts/run_examples.sh` rewritten to actually run the checks (was
  echo-only with the wrong canonical path); executable bit set
  (100644 → 100755).
- **Finding 2:** dead handoffs `android-compose-accessibility` /
  `android-testing-ui` retargeted to `android-accessibility` /
  `android-testing` (incl. the "only validates that design" sentence), in
  `SKILL.md` and `references/patterns.md` ("Handoff Shortlist").
- **Finding 3:** new **References** section linking all four supporting
  files.
- **Finding 4:** workflow step 4's "showcase apps" replaced with the real
  screens (`EarthquakeUiState`: `isLoading` / `error` / `isStale`); Done
  Checklist "implementation path" reworded to review wording; review
  sequence steps 3–4 in `references/patterns.md` fixed to review wording /
  real screens.
- **Finding 5:** the duplicated Official References list replaced with a
  link to `references/official-links.md`.
- **Finding 6:** `owners` field dropped (no such group in this repo).
- **`agents/openai.yaml`:** fixed malformed `default_prompt` ("about review
  Android UI flows…" → "about reviewing…").
- **Deliberately not changed:** state-matrix framing and guardrails (audit:
  preserve). No P1/P2/P3 work.

### 2.12 `api-endpoint-creator` — B-api-endpoint-creator-1 [Critical]; -2 [High]; -3 [Medium]

**Files changed:** `SKILL.md`, `examples.md`, `error-handling-guide.md`,
`testing-patterns.md` (banner only).

- **B-api-endpoint-creator-1 [Critical] — quarantine minimum applied:**
  a banner at the top of `SKILL.md` states the skill targets a
  Micronaut/PostgreSQL/Exposed/Arrow backend that does NOT exist in this
  repo, that HariMu's only backend is `backend/ai-gateway` (plain
  TypeScript Cloudflare Worker), and that the skill must not be followed
  as-is. It points at `gateway-workers` / `wrangler-coder` against
  `backend/ai-gateway` instead. The same warning (one paragraph each) was
  added to the top of all three supporting files, so the trap does not stay
  open when they are read directly. Decision: **DEFERRED** — see §4.1.
- **B-api-endpoint-creator-2 [High]:** the false claim "This file has real
  patterns from the codebase. **Follow these patterns exactly**." in
  `examples.md` is replaced by the quarantine warning (examples are from an
  upstream project, not HariMu), and the closing line "Follow these patterns
  exactly for consistent code." is replaced with a do-not-follow pointer to
  the banner.
- **B-api-endpoint-creator-3 [Medium] — bounded fix only:** the invalid
  Kotlin `return error...` in the "Success (Right)" example in
  `error-handling-guide.md` is corrected to
  `?: return ClientError.USER_NOT_FOUND.asException().left()` (the enum
  value defined in that same file). Two further occurrences of enum names
  that do not exist in the file's own `ClientError` enum were corrected to
  values the file defines: `ClientError.NOT_FOUND` →
  `ClientError.USER_NOT_FOUND` (Quick Reference table and the "Wrong: Using
  !!" section) and `ClientError.ALREADY_EXISTS` →
  `ClientError.EMAIL_ALREADY_IN_USE` (Quick Reference table).
  `examples.md` Pattern 3: `ClientError.NOT_FOUND` →
  `ClientError.PROJECT_NOT_FOUND` (the value that file uses consistently
  for a `byId` lookup).
- **Directory NOT deleted. Skill NOT rewritten.** No owner approval exists
  for either.
- **Deliberately NOT changed / not fixed:** finding 4 [Medium] (test
  commands target the nonexistent `:app:api-application` module; fixtures
  `AbstractControllerTest` / Retrofit setup do not exist in HariMu) —
  rewriting it for the real vitest setup (`backend/ai-gateway/test/`) is
  part of a full rewrite, not the quarantine minimum; the
  `testing-patterns.md` banner now warns about exactly this. Finding 5 [Low]
  (SKILL.md never links `error-handling-guide.md` / `examples.md`) — not
  P0; the banner names all three supporting files, which is the
  quarantine-relevant part. `ClientError.UNAUTHORIZED` (used in
  `error-handling-guide.md` Quick Reference and `examples.md` Pattern 3)
  has **no matching value** in the `ClientError` enum shown in the skill —
  left as-is and flagged here rather than inventing an enum value.

### 2.13 `cloudflare-worker-dev` — findings 1, 2, 3 [High]; 4 [Medium]

Register IDs: `B-cloudflare-worker-dev-1`, `B-cloudflare-worker-dev-2`, `B-cloudflare-worker-dev-3`, `B-cloudflare-worker-dev-4` addressed; `B-cloudflare-worker-dev-5`, `B-cloudflare-worker-dev-6`, `B-cloudflare-worker-dev-7` deferred (see below).
**Files changed:** `SKILL.md` only.

- **Finding 2:** CPU limit corrected: "50ms CPU (free), 30s (paid)" →
  "**10 ms CPU (free), 30 s default paid (max 5 min)**", with a source note:
  verified against the official Cloudflare docs on 2026-11-30
  ([Workers platform limits](https://developers.cloudflare.com/workers/platform/limits/);
  Free 10 ms/request, Paid 30 s default / 5 min max; CPU time is compute
  only, I/O wait does not count). The old figure was a 5× overstatement
  that invites error 1102 on the Free plan.
- **Finding 3:** `env.ctx.waitUntil(...)` fixed: `getMeetingsWithCache` now
  takes `ctx: ExecutionContext` and calls `ctx.waitUntil(...)` (`Env` has
  no `ctx`); the fetch handler's `handleAPI(request, env, ctx)` call was
  also fixed to `handleAPI(request, env)` — its signature takes only
  `(request, env)`, so the extra argument would not compile. A one-line
  comment notes `Meeting`/`fetchMeetings` are app placeholders.
- **Finding 4:** the `json()` helper now accepts a third `headers`
  argument (`headers: Record<string, string> = {}`, spread after
  `CORS_HEADERS`), so the rate-limit call site's `X-RateLimit-*` headers
  are actually sent instead of silently dropped.
- **Finding 1:** the **References** section (pointing at a nonexistent
  `references/` directory: `kv-patterns.md`, `durable-objects.md`,
  `debugging.md`) was replaced with a **Related skills** section pointing
  at existing skills (`cloudflare`, `durable-objects`, `cloudflare-deploy`,
  `workers-best-practices`). No stub files were created.
- **Deliberately not changed (deferred to the P2 batch):** finding 5
  (`metadata.pairs-with` names 4 nonexistent skills); finding 6 (CORS
  template defaults to `'*'`); finding 7 (`latlon-geohash` import /
  undefined `Meeting`/`fetchMeetings` — only the one-line placeholder
  comment above was added while fixing finding 3; the import/dependency
  itself was not declared, since `latlon-geohash` is not a dependency of
  `backend/ai-gateway`).
- **Caveat for the P2 batch:** finding 6's premise ("the repo's own gateway
  restricts origin via `ALLOWED_ORIGIN`") is weaker than the audit states
  — `backend/ai-gateway/src/index.ts:30-32,105` defaults `ALLOWED_ORIGIN`
  to `"*"` ("default `*` aman karena semua endpoint data…"). The CORS fix
  should be decided against that reality, not the audit's wording.

### 2.14 `investigation-mode` — findings 1 [High]; 2 [Medium]; 3, 4 [Low]

Register IDs: `C-investigation-mode-1`, `C-investigation-mode-2`, `C-investigation-mode-3`, `C-investigation-mode-4` addressed; `C-investigation-mode-5` deferred.
**Files changed:** `SKILL.md` only.

- **Finding 1:** `root-cause-tracing` retargeted to the existing file
  `.agents/skills/systematic-debugging/root-cause-tracing.md` (verified to
  exist); `uncertainty-verification` and `task-direction-approval` dropped
  as required sub-skills and **inlined**: verify exact tool/library
  behaviour against docs or a minimal repro before proposing a fix, and
  propose 2–3 options + ask the user before changing direction. No
  `REQUIRED SUB-SKILL` points at a nonexistent skill anymore.
- **Finding 2:** "Dispatch a research subagent … return a cited Context
  Package" replaced with repo-executable instructions (read the repo's own
  logs + web search, return a cited summary); "Sequential-thinking"
  replaced with an explicit hypothesis/evidence step.
- **Finding 3:** "consecutive" defined: failures of the same
  feature/approach in the same session.
- **Finding 4:** resume criterion sharpened (small test must reproduce the
  failure before the fix and pass after it) + 30-minute timebox with
  escalation to the user.
- **Deliberately not changed:** finding 5 (overlap with
  `systematic-debugging`) — noted for Stage 3, no decision in Stage 1; no
  boundary statement added (P2/boundary work).

### 2.15 `kotlin-android-ci` — findings 1, 2 [High]; 3 [Medium, via finding 2's recommended change]; 4 [Low]

Register IDs: `C-kotlin-android-ci-1`, `C-kotlin-android-ci-2`, `C-kotlin-android-ci-3`, `C-kotlin-android-ci-4` addressed; `C-kotlin-android-ci-5` deferred.
**Files changed:** `SKILL.md`, `references/android-ci-cd-ninja.md`.

- **Finding 2:** §1 baseline rewritten against the real workflows: **no**
  `.github/workflows/ci.yml` (actual: `android-ci.yml` +
  `android-unit-tests.yml`); Java **21** (was 17); Gradle 9.3.1 via
  `gradle/actions/setup-gradle`, no `gradlew` wrapper; ktlint 1.5.0 CLI with
  SHA-1 check as the format gate; `gradle assembleDebug` /
  `testDebugUnitTest` / `lintDebug` / `assembleRelease`; SHA-pinned actions;
  `concurrency: ci-${{ github.ref }}`. §2 matrix replaced: single-module
  app (`include(":app")` only — no `:core:data` / `:feature:articles:ui`),
  parallelisation is at workflow level. §3 remote cache labelled **not
  configured** (no `buildCache` in `settings.gradle.kts`) — recipe kept,
  gated. §4 signing grounded in the repo's real wiring
  (`keystore.properties` / `HARIMU_KEYSTORE_*`, `releaseConfig`, release
  builds unsigned unless a real keystore is supplied;
  `android-ci.yml` wires no signing today). §5 Play Publisher and §6
  Firebase App Distribution labelled **not configured — install first**.
  §7 quality gates: detekt row removed (plugin not applied — only
  `config/detekt/detekt.yml` exists), Paparazzi row replaced with "not
  configured", unit tests → `gradle testDebugUnitTest`, format gate added.
  §8 instrumented job corrected to the real one (`ubuntu-latest`, API 34,
  `google_apis`, `reactivecircus/android-emulator-runner@v2.38.0`,
  `continue-on-error: true`, `androidTest` deps still TODO). Checklist
  aligned (Temurin 21, ktlint, `HARIMU_KEYSTORE_*`, single-API-34 optional
  instrumented job). `SKILL.md` now links
  `references/android-ci-cd-ninja.md`.
- **Finding 1:** `SKILL.md` now links `references/android-ci-cd-ninja.md`;
  all 7 dead links in the ninja file repaired: `android-security.md` (×3)
  → the `android-security-hardened` guide (`#cicd-security`,
  `#play-console-data-safety`); `gradle-setup.md` →
  `gradle-build-performance` skill; `android-performance.md` (×2) →
  `android-performance-observability` skill; `android-navigation.md` →
  `android-navigation-deeplinks` skill; `code-quality.md` → replaced with
  the ktlint gate note; `migration.md` → plain-text note (no local guide
  exists). `./gradlew` → `gradle` throughout; `detekt` mentions replaced
  with ktlint.
- **Finding 3:** addressed via finding 2's recommended change (§5/§6
  labelled not-configured, §7 gates corrected).
- **Finding 4:** (Low — checklist/baseline alignment; covered by the §1/§7
  rewrite above.)
- **Deliberately not changed:** finding 5 (Informational — add a
  failure-recovery/troubleshooting section) — new content, not a P0
  correction; left for a later batch. The generic §3–§6 setup recipes were
  kept (labelled, not deleted) because the skill's purpose is CI guidance,
  not only a description of today's pipeline.

### 2.16 `media3-inspector-metadata-thumbnails` — C-media3-inspector-metadata-thumbnails-1, C-media3-inspector-metadata-thumbnails-2 [High]

**Files changed:** `.agents/skills/media3-inspector-metadata-thumbnails/SKILL.md`.

- Pin `1.10.1` → `1.6.1` (frontmatter + rule); `last_reviewed`
  `2026-07-23` → `2026-11-30`. Added an H1
  (`# Media3 Inspector — Metadata & Thumbnails`).
- Dropped the `streaming-media-architecture` prerequisite (does not exist);
  replaced with an explicit statement that no such skill exists and the
  skill stands alone.
- Fixed the KMP clause ("expose KMP-safe state/events upward"): the repo is
  a single Android app with no `commonMain`/multiplatform plugin (verified
  in `settings.gradle.kts` / `app/build.gradle.kts`).
- Version-gated the inspector MUST rules: `androidx.media3.inspector.*`
  (1.9.0+) and `media3-inspector-frame` / `FrameExtractor` (1.10.0+) do
  **not** exist at 1.6.1 and must not be used as written. At 1.6.1 the skill
  now points at the platform `android.media.MediaMetadataRetriever` /
  `android.media.MediaExtractor` — the path HariMu already uses in
  `core/media/` and `core/design/video/` — and the 1.6.0-era
  `androidx.media3.exoplayer.MediaExtractorCompat`. The 1.9/1.10 rules are
  kept, labelled as applying only after a Media3 upgrade decision, so the
  material is preserved, not deleted.
- Example TOML for `media3-inspector` / `media3-inspector-frame` is now
  preceded by a "not in the repo catalog — do not copy as-is" note (neither
  module is in `gradle/libs.versions.toml`).
- Related: `media3-vod-playback`, `media3-video-playback` (both nonexistent)
  → `media3-transformer-editing`, `media3-video-effects-lottie-muxer`
  (both real).
- **Deliberately NOT changed:** the thin-entrypoint/workflow gap
  (`C-media3-inspector-metadata-thumbnails-3` [Medium]) — per the plan this
  is P2 / Stage 6 work, not Stage 4. No workflow was added.

### 2.17 `media3-test-utils-robolectric` — C-media3-test-utils-robolectric-1, C-media3-test-utils-robolectric-2 [High]

**Files changed:** `.agents/skills/media3-test-utils-robolectric/SKILL.md`.

- Pin `1.10.1` → `1.6.1` (frontmatter + rule); `last_reviewed`
  `2026-05-24` → `2026-11-30`. Added an H1. The rule now also records the
  repo's Robolectric pin (`4.16.1`, same catalog — verified in
  `gradle/libs.versions.toml:31`).
- Example TOML for `media3-test-utils` / `media3-test-utils-robolectric`
  now carries a "not in the repo catalog — add to the catalog first (at the
  `1.6.1` pin)" note; neither module is in `gradle/libs.versions.toml`.
- Related: `media3-lifecycle-state`, `media3-background-playback-service`,
  `media3-analytics-telemetry` (all nonexistent) →
  `media3-inspector-metadata-thumbnails`,
  `media3-transformer-editing` (both real, per the audit recommendation).
- **Deliberately NOT changed:** the missing example test / workflow
  (`C-media3-test-utils-robolectric-3` [Medium]) — P2 / Stage 6 work, not
  Stage 4. No example test was added. The
  `media3-test-utils-robolectric` artifact's compatibility with Robolectric
  4.16.1 at Media3 1.6.1 was not compile-verified (no such check exists in
  the repo; see §5.5).

### 2.18 `media3-transformer-editing` — D-01 [High] (pin), D-02 [High] (false KMP claim), D-03 [Medium] (dead Related link)

**Files changed:** `.agents/skills/media3-transformer-editing/SKILL.md`.

- Pin `1.10.1` → `1.6.1` (frontmatter + rule); `last_reviewed`
  `2026-05-24` → `2026-11-30`. Added an H1.
- `D-02`: deleted the KMP clause; replaced with the repo's real layering —
  engine in
  `app/src/main/java/com/harimu/app/core/media/Media3TransformerEngine.kt`,
  state surfaced to Compose UI; no `commonMain`/multiplatform plugin
  exists. (Note: the task brief labelled this skill's pin fix "D-06"; D-06
  is the lottie-muxer pin finding. The transformer pin finding is D-01 —
  both were fixed.)
- `D-03`: removed the dead Related link `media3-workmanager-offline-ops`
  (does not exist); kept the two real siblings.
- **Deliberately NOT changed:** the missing workflow / trim-vs-transcode
  decision rule (`D-04` [Medium]) — P2 / Stage 6 work, not Stage 4.

### 2.19 `media3-video-effects-lottie-muxer` — D-06 [High] (pin), D-07 [High] (example catalog entries that do not exist), D-08 [Medium] (Lottie presented as an existing capability), D-09 [Medium] (dead Related link)

**Files changed:** `.agents/skills/media3-video-effects-lottie-muxer/SKILL.md`.

- Pin `1.10.1` → `1.6.1` (frontmatter + rule); `last_reviewed`
  `2026-05-24` → `2026-11-30`. Added an H1.
- `D-07`: removed `media3-effect-lottie` and `media3-muxer` from the
  example version catalog (neither is in `gradle/libs.versions.toml`,
  which has only `media3-transformer`, `media3-effect`, `media3-common`,
  `media3-exoplayer`, `media3-ui-compose`); only `media3-effect` remains,
  with a note that the removed entries must be added to the catalog first
  if genuinely needed.
- `D-08`: added a prominent Scope note — no Lottie dependency exists in the
  repo (verified: no `lottie` in `gradle/libs.versions.toml`,
  `app/build.gradle.kts`, or `app/src`); Lottie-dependent parts
  (`LottieOverlay` / `media3-effect-lottie`) require that dependency to be
  added first (adoption decision, not done here) and are not presented as
  ready-to-run. The note also records that the separate
  `media3-effect-lottie` module only split out of `media3-effect` in
  1.10.0 (at 1.6.1 the class was `androidx.media3.effect.LottieOverlay`
  inside `media3-effect`). The "Keep Lottie asset loading deterministic…"
  rule is now conditional on a Lottie dependency being added. The Trigger
  no longer lists `media3-effect-lottie` / `media3-muxer` as if they were
  available.
- `D-09`: removed the dead Related link `media3-video-playback` (does not
  exist).
- **Deliberately NOT changed:** the missing effect-selection workflow /
  preview-vs-export validation (`D-10` [Medium]) — P2 / Stage 6 work, not
  Stage 4. No Lottie dependency was added (that is a repo/adoption
  decision, out of scope for a skills-only batch).

### 2.20 `wrangler-coder` — D-87 [High] (deprecated `wrangler init`), D-88 [Medium] (stale `compatibility_date` + no retrieval discipline)

**Files changed:** `.agents/skills/wrangler-coder/SKILL.md`.

- `D-87`: "Project Initialization" no longer teaches `wrangler init` (all
  three forms removed). It now teaches the current flow,
  `npm create cloudflare@latest` (interactive, plus the named form
  `npm create cloudflare@latest my-worker`), with an explicit note that
  `wrangler init` is deprecated since Wrangler v3 and must not be used (the
  repo pins Wrangler `^4.20.0` in `backend/ai-gateway/package.json`).
  `wrangler dev` / `deploy` / etc. are untouched.
- `D-88`: all three `compatibility_date = "2024-12-01"` examples in SKILL.md
  → `"2026-11-25"`, matching the gateway's
  `backend/ai-gateway/wrangler.toml:5`. The Best Practices bullet now cites
  that file as the source. Added the retrieval rule from the `wrangler`
  skill (check installed `wrangler --help`, installed
  `wrangler/config-schema.json`, and current docs; use the project's pinned
  Wrangler version; do not rely on memorised examples) plus a one-sentence
  boundary vs the `wrangler` skill (this skill = worked-example/command
  library; `wrangler` = retrieval-first), as the plan directs for this edit.
- **Deliberately NOT changed:** `D-89` [Medium] (stale Workers AI model
  names in `references/workers-ai.md` vs the gateway's models) — P1/P2
  verification work, not P0; `references/*.md` still carry
  `compatibility_date = "2024-12-01"` (6 files) — the plan scopes this
  batch's edit to SKILL.md, so those files were left untouched and are
  flagged here for the owning later batch; `D-90` [Low] (space-separated
  `allowed-tools` frontmatter) and `D-91` [Low] (`wrangler deploy --name`
  unverified against installed Wrangler help — Wrangler is not installed in
  this environment) and `D-92` [Informational] (overlap boundary/merge
  decision vs `wrangler`) — not P0, left for their own batches/decisions.

## 3. Files changed (44)

| # | File | Group | Findings |
|---|---|---|---|
| 1 | `SKILL.md` (root) | A | R00-1, R00-2 |
| 2 | `02-KATALOG-FITUR.md` | A | R00-1 (de-reference, 1 line); R00-7 closed incidentally |
| 3 | `.agents/skills/android-accessibility/SKILL.md` | A | AAC-1–AAC-6 |
| 4 | `.agents/skills/android-background-work/SKILL.md` | A | ABW-1 |
| 5 | `.agents/skills/android-coil-compose/SKILL.md` | A | ACC-1, ACC-2, ACC-3 |
| 6 | `.agents/skills/android-coil-compose/references/patterns.md` | A | ACC-2, ACC-3 |
| 7 | `.agents/skills/android-coil-compose/references/scenarios.md` | A | ACC-1 |
| 8 | `.agents/skills/android-coil-compose/scripts/run_examples.sh` | A | **Deleted** (ACC-1) |
| 9 | `.agents/skills/android-data-persistence/SKILL.md` | A | ADP-1–ADP-4 |
| 10 | `.agents/skills/android-intent-security/SKILL.md` | A | AIS-1, AIS-2, AIS-3, AIS-5, AIS-6 |
| 11 | `.agents/skills/android-kotlin-coroutines/SKILL.md` | A | AKC-1, AKC-2, AKC-3 |
| 12 | `.agents/skills/android-media-files-sharing/SKILL.md` | B | AMF-1, AMF-2 |
| 13 | `.agents/skills/android-media-files-sharing/agents/openai.yaml` | B | openai.yaml prompt defect |
| 14 | `.agents/skills/android-media-files-sharing/references/scenarios.md` | B | AMF-1 |
| 15 | `.agents/skills/android-media-files-sharing/scripts/run_examples.sh` | B | AMF-1 |
| 16 | `.agents/skills/android-profiler/SKILL.md` | B | APR-5, APR-8 |
| 17 | `.agents/skills/android-profiler/analysis/analysis_orchestrator.md` | B | APR-1, APR-4 |
| 18 | `.agents/skills/android-profiler/analysis/workflows/perfetto-trace-analysis/perfetto_trace_analysis.md` | B | APR-1 |
| 19 | `.agents/skills/android-profiler/analysis/workflows/perfetto-trace-analysis/references/per_candidate_analysis.md` | B | APR-1 |
| 20 | `.agents/skills/android-profiler/recording/recording_orchestrator.md` | B | APR-1, APR-4 |
| 21 | `.agents/skills/android-profiler/recording/workflows/perfetto-trace-recording/perfetto_trace_recording.md` | B | APR-3 |
| 22 | `.agents/skills/android-profiler/references/env_setup.md` | B | APR-2 |
| 23 | `.agents/skills/android-profiler/references/perfetto/bin/trace_processor` | B | APR-6 (mode 100644 → 100755) |
| 24 | `.agents/skills/android-security-hardened/SKILL.md` | B | ASH-1, ASH-2, ASH-4, ASH-6 |
| 25 | `.agents/skills/android-security-hardened/references/android-security-ninja-quick.md` | B | ASH-1 |
| 26 | `.agents/skills/android-security-hardened/references/android-security-ninja.md` | B | ASH-2, ASH-3, ASH-5 |
| 27 | `.agents/skills/android-ui-states-validation/SKILL.md` | B | B-android-ui-states-validation-1, -2, -3, -4, -5, -6 |
| 28 | `.agents/skills/android-ui-states-validation/agents/openai.yaml` | B | openai.yaml prompt defect |
| 29 | `.agents/skills/android-ui-states-validation/references/patterns.md` | B | findings 2, 4 |
| 30 | `.agents/skills/android-ui-states-validation/references/scenarios.md` | B | finding 1 |
| 31 | `.agents/skills/android-ui-states-validation/scripts/run_examples.sh` | B | finding 1 |
| 32 | `.agents/skills/api-endpoint-creator/SKILL.md` | C | B-api-endpoint-creator-1 |
| 33 | `.agents/skills/api-endpoint-creator/error-handling-guide.md` | C | B-api-endpoint-creator-3 |
| 34 | `.agents/skills/api-endpoint-creator/examples.md` | C | B-api-endpoint-creator-2, -3 |
| 35 | `.agents/skills/api-endpoint-creator/testing-patterns.md` | C | B-api-endpoint-creator-1 (banner only) |
| 36 | `.agents/skills/cloudflare-worker-dev/SKILL.md` | B | B-cloudflare-worker-dev-1, -2, -3, -4 |
| 37 | `.agents/skills/investigation-mode/SKILL.md` | B | C-investigation-mode-1, -2, -3, -4 |
| 38 | `.agents/skills/kotlin-android-ci/SKILL.md` | B | C-kotlin-android-ci-1, -2, -3, -4 |
| 39 | `.agents/skills/kotlin-android-ci/references/android-ci-cd-ninja.md` | B | C-kotlin-android-ci-1 |
| 40 | `.agents/skills/media3-inspector-metadata-thumbnails/SKILL.md` | C | C-media3-inspector-metadata-thumbnails-1, C-media3-inspector-metadata-thumbnails-2 |
| 41 | `.agents/skills/media3-test-utils-robolectric/SKILL.md` | C | C-media3-test-utils-robolectric-1, C-media3-test-utils-robolectric-2 |
| 42 | `.agents/skills/media3-transformer-editing/SKILL.md` | C | D-01, D-02, D-03 |
| 43 | `.agents/skills/media3-video-effects-lottie-muxer/SKILL.md` | C | D-06, D-07, D-08, D-09 |
| 44 | `.agents/skills/wrangler-coder/SKILL.md` | C | D-87, D-88 |

Group totals: A = 11 files, B = 24 files, C = 9 files; 11 + 24 + 9 = 44.
(`cloudflare-worker-dev`, `investigation-mode`, and `kotlin-android-ci`
were done by Group B; see §2.13–§2.15.)

## 4. Decisions recorded

### 4.1 D-API — `api-endpoint-creator`: quarantine vs retire vs full rewrite — DEFERRED, quarantine applied

| Decision | Outcome | Date | Decided by |
|---|---|---|---|
| D-API: `api-endpoint-creator` — quarantine vs retire vs full rewrite | **DEFERRED** — quarantine applied (banner in `SKILL.md` + all three supporting files, false claim fixed, bounded Kotlin fix); retire/rewrite still needs an owner decision | 2026-11-30 | No owner decision taken in Stage 4 |

- **Quarantine applied** is the plan's minimum Stage 4 outcome and is
  complete (order §2 item 1 / §3.2 item 9: "If D-API is not decided by the
  time Batch 1 starts, Batch 1 implements the quarantine minimum (banner +
  index removal) and the rewrite/retire decision moves to Batch 2").
  Note: the banner part was implemented; no index removal was performed —
  there is no Stage 4 index to remove it from, and the skill's
  `skills-lock.json` entry was left in place (lock work is Batch 2).
- **Retire** (delete the directory + remove its `skills-lock.json` entry +
  catalogue update) and **full rewrite** (re-target to
  `backend/ai-gateway`, plain TypeScript Cloudflare Worker) are both still
  open and require an owner decision. No deletion and no rewrite were
  performed. If retire is later decided, the lock-entry removal belongs
  with that change (not Stage 4). If retired, the Stage 9 catalogue must
  also be updated (plan §2, `api-endpoint-creator` entry).
- The decision moves to Batch 2 / Stage 5 per the order doc. Stage 5 must
  not re-add the skill to the lock (LOCK-1) before the D-API outcome is
  known (order §4 item 4).

### 4.2 ASH-5 — `android-security-hardened`: re-vendor vs trim — TRIM, not re-vendor

Re-vendoring the 10+ missing upstream guide files would have meant writing
new guide content from an external set that was never completed in this repo
— a scope expansion with no source to vendor from. The guide was trimmed to
what exists (retargets listed in §2.10) and every removal is recorded in the
file itself (footer note). If the owner wants the missing guides, that is a
P1-sized re-vendoring decision, not a silent Stage 4 expansion.

### 4.3 Other decisions and judgement calls recorded by the groups

- **APR-3 checksum mechanism:** the verification step compares against the
  GitHub contents API blob SHA at run time rather than a hard-coded SHA-256,
  because GitHub publishes no per-file checksum for raw files. The tag pin
  + live blob-SHA comparison is the verifiable mechanism available; a
  hard-coded hash would have been invented.
- **R00-2 "±156 unique implementations":** not re-asserted anywhere; §1
  states entries (182) only (see §2.1).
- **ABW-1 audit wording:** the audit's "custom WorkerFactory" phrasing was
  not repeated — the code does not support it (see §1.2).
- **ASH headings left byte-identical:** renaming the Room 3 / loopback / CT
  headings would have changed their GitHub slugs and broken the quick
  guide's 23 section anchors (see §2.10).
- **No frontmatter added to the profiler's 21 workflow files:** the plan
  forbids that fix direction (see §2.9).
- **Group A scope reading:** the accessibility skill's "ACC-1/2 Orbittasks"
  task wording was a mislabelling; Group A fixed AAC-1/AAC-2 instead and
  the Orbittasks fix in `android-coil-compose` (see §2.2).
- **Group C brief labelling:** the transformer pin finding is D-01, not
  D-06 (D-06 is the lottie-muxer pin finding); both were fixed (see §2.18).

## 5. Validation results

### 5.1 Group A (7 skills)

| Skill | Diff reviewed | Local links / referenced files exist | Frontmatter parses (`name` == directory, `description` present) | Residual-defect grep | Notes |
|---|---|---|---|---|---|
| harimu-android-dev | yes | yes (`01-ARSITEKTUR.md`, `02-KATALOG-FITUR.md` exist; no `03-PROMPT-BERTAHAP.md` reference remains except the sentence stating it does not exist) | yes (YAML-parsed) | clean — counts verified by recounting the catalog (182 rows, 7 groups) | — |
| android-accessibility | yes | yes (`android-cli`, `android-debugging` exist) | yes | clean — only intentional "do not use" mentions of `--diff` / `--print-semantics` | `jq` filter executed verbatim from the file against sample layout JSON: correct |
| android-background-work | yes | n/a (no local links) | yes | clean — remaining "Hilt" mentions are labelled "no Hilt" notes only | ABW-2 still dangling (deferred, §7.2) |
| android-coil-compose | yes | yes (all 3 `test_targets` paths exist; both handoff skills exist; Coil 2.7.0 verified in version catalog) | yes | clean — no `orbittasks` / `run_examples` / `android-compose-*` remains except the intentional "do not use Roborazzi" note | `run_examples.sh` deleted, not just fixed |
| android-data-persistence | yes | yes (`AppDatabase.create`, `AiClient`, Room 2.7.0, `datastore-preferences` 1.1.7 verified in code/catalog) | yes | clean — remaining "Hilt" mentions are labelled "no Hilt" notes only | — |
| android-intent-security | yes | yes (manifest facts verified: 1 exported activity, `harimu://oauth`, non-exported FileProvider/services) | yes | clean — `VALID_PAYLOAD_MARKER` remains only in the "never validate with…" warning | — |
| android-kotlin-coroutines | yes | yes (handoff skills exist; `Factory(container)` pattern verified in `AreaLookupScreen`) | yes | clean — remaining `retryCount` mention is the explanatory comment that `retry` has none | Snippets reviewed for compile-plausibility by inspection, not compiled |

**Shared-pass greps (Group A scope):** `grep -ri hilt` over the three
Hilt-pass skills returns only labelled "no Hilt" notes;
`grep -rn orbittasks|OrbitTasks|run_examples` over the coil skill returns
nothing except the intentional Roborazzi note; `git diff --stat` for the 11
files: 146 insertions, 92 deletions; no `app/src/**`, no `CHANGELOG.md`, no
`skills-lock.json`, no workflow/build file touched.

### 5.2 Group B (7 skills)

- **Full diff review:** `git diff` for the 7 skill directories reviewed in
  full (24 files, +427/−229 lines). No `app/src/**`, build-config, DB, UI,
  workflow, `CHANGELOG.md`, or `skills-lock.json` change. No commit/push.
- **Link check (mechanical):** 58 relative links across the 7 skills' files
  (37 files scanned) — **all resolve**, including all 23 quick-guide
  anchors into `android-security-ninja.md` and the new cross-skill anchors.
  The check caught one real bug during validation (links from `references/`
  files needed `../../`, not `../`); it was fixed and the check re-run
  green.
- **Frontmatter:** all 7 `SKILL.md` files parse (YAML), `name` == directory
  name, `description` present. Both edited `agents/openai.yaml` files
  parse.
- **Leftover-defect greps:** no `orbittasks`, `eval_triggers.py`,
  `android-security.md`, `android-ci-cd-expert`, `INDEX-sections.md`,
  `dependencies.md`, `gradle-setup.md`, `android-ci-cd.md`,
  `code-quality.md`, or `migration.md` link remains in the 7 skills; no
  unpinned Perfetto `main` fetch; no `env.ctx.waitUntil`; no required
  sub-skill points at a nonexistent skill. Remaining hits are explicit
  negations ("there is no…", "was wrong", "not configured").
- **Example scripts:** `android-media-files-sharing/scripts/run_examples.sh`
  executed end-to-end — pass. `bash -n` clean for both rewritten scripts.
  The Perfetto v59.1 pin + blob-SHA verification snippet was executed
  end-to-end against the live tag in `/tmp` — pass
  (`java_heap_dump`: API blob SHA `cad07a07…` == `git hash-object` output,
  "VERIFICATION SNIPPET WORKS").
- **Executable bits:** `trace_processor` (APR-6) and both rewritten
  `run_examples.sh` scripts are now 100755.
- **Per-skill validation notes:** media-files-sharing — `bash -n` OK, script
  executed end-to-end, all three `rg` checks pass ("All
  android-media-files-sharing example checks passed."). UI-states-validation
  — the two `rg` checks from the script were run manually and pass
  (`EarthquakeViewModel.kt` shows the three branches; 21 `*UiState` holders
  found across `feature/`); `gradle testDebugUnitTest` inside the script
  was **not** executed (see §5.5). Cloudflare-worker-dev — limit re-verified
  by web search against the official docs page; the three code fixes
  reviewed for consistency (`json()` call sites all pass ≤3 args; `ctx`
  flows from the handler into `getMeetingsWithCache`). Kotlin-android-ci —
  every claim re-checked against `.github/workflows/*.yml`,
  `settings.gradle.kts`, and `app/build.gradle.kts` during the edit; no
  `ci.yml` baseline, Java 17, `:core:data`, `:feature:articles:ui`,
  `./gradlew detekt`, or `verifyPaparazziDebug` gate remains (remaining
  mentions are explicit negations).

### 5.3 Group C (6 skills)

- **Full diff reviewed** (`git diff` over the 9 files): only skill docs
  changed; no `app/src/**`, build config, DB, or UI change.
- **Media3 pin:** `grep -rn "1.10.1" .agents/skills/media3-*/` → no matches.
  `target_media3_version` is `1.6.1` in all four frontmatters, matching
  `gradle/libs.versions.toml:13`.
- **Dead prerequisites:** no remaining prerequisite/related reference to
  `streaming-media-architecture`, `media3-vod-playback`,
  `media3-lifecycle-state`, `media3-background-playback-service`,
  `media3-analytics-telemetry`, `media3-workmanager-offline-ops`, or
  `media3-video-playback` in any of the four Media3 skills (one labelled
  negation of `streaming-media-architecture` remains in the inspector skill,
  by design).
- **Lottie/muxer example:** `media3-effect-lottie` / `media3-muxer` no
  longer appear as catalog entries in the lottie-muxer example; remaining
  mentions are the Scope / "not in catalog" warnings.
- **Wrangler:** no `wrangler init` remains as an instruction (only the
  deprecation notes); no `2024-12-01` remains in `wrangler-coder/SKILL.md`;
  `2026-11-25` matches `backend/ai-gateway/wrangler.toml:5`; Wrangler
  `^4.20.0` confirmed in `backend/ai-gateway/package.json`.
- **API quarantine:** no remaining "real patterns from the codebase" /
  "Follow these patterns exactly" claim in `api-endpoint-creator/`; no
  remaining `return error...`; banner present in all four files of the
  skill.
- **Metadata/frontmatter:** YAML-parsed all six edited `SKILL.md`
  frontmatters — all parse; `name` == directory name and `description`
  present in all six; `target_media3_version` == `1.6.1` and
  `last_reviewed` == `2026-11-30` in all four Media3 skills.
- **Local links / referenced files verified to exist:** all `Related` skill
  targets (`media3-transformer-editing`,
  `media3-video-effects-lottie-muxer`,
  `media3-inspector-metadata-thumbnails`) exist under `.agents/skills/`;
  `app/src/main/java/com/harimu/app/core/media/Media3TransformerEngine.kt`,
  `backend/ai-gateway/wrangler.toml`, `backend/ai-gateway/package.json`,
  `backend/ai-gateway/test/`, and `wrangler-coder/references/*.md` all
  exist.

### 5.4 Consolidation re-run (this report)

Run by the consolidator on 2026-11-30 against the working tree as left by
the three groups (no skill file was edited during consolidation):

- **Diff scope:** `git diff --stat` scoped to skill dirs — 44 files,
  +644/−367, all inside `.agents/skills/`, `./SKILL.md`, or
  `02-KATALOG-FITUR.md`. The only other dirty file in the working tree is
  `docs/CI-FIX-LOG.md` (1 line, +1/−1) — pre-existing concurrent CI work,
  not attributable to this program (see §6). No `app/src/**`, build, DB, or
  UI change attributable to Stage 4. `skills-lock.json` untouched.
  `Docs/` is untracked (Stage 0–3 outputs, pre-existing).
- **Frontmatter (mechanical, re-run):** all 20 edited `SKILL.md` files
  YAML-parse, `name` == directory name, `description` present — **20/20**.
- **Local links (mechanical, re-run):** 22 local links in the 20 edited
  `SKILL.md` entrypoints — **all resolve (0 broken)**; extended to all 36
  edited skill `.md` files: 104 local links — **all resolve (0 broken)**,
  using GitHub heading-slug rules (each space → one hyphen, so
  `#android-keystore-tee--strongbox` etc. resolve; a first pass with a
  whitespace-collapsing slugger falsely flagged 10 of those anchors and
  was corrected, not the files). This subsumes Group B's 58-link check over
  a wider file set.
- **Residual-defect greps (re-run):** no `1.10.1` in `.agents/skills/media3-*/`;
  no `orbittasks` in the three Orbittasks-pass skills; `grep -ri hilt` over
  the three Hilt-pass skills returns only labelled "no Hilt" notes.
- **Finding-ID preservation:** every finding ID the group reports claim
  addressed is preserved in §2 of this report (see §8 for the verification
  method).
- **20/20 coverage:** all 20 P0 skills from plan §2 appear in §2
  (§2.1–§2.20).

### 5.5 Checks not run (and why)

- **No repository skill checks exist to run.** Searched for
  skill-validation scripts and CI skill checks (`scripts/`,
  `*skill*check*`, `*validate*skill*`, workflow skill steps) — none found.
  Validation above is manual: diff review, link/file existence, YAML
  frontmatter parsing, and the executed checks noted per group.
- **No build/test run.** The changes are documentation-only; no skill file
  change alters build inputs. The cited verification commands
  (`gradle :app:testDebugUnitTest --tests "com.harimu.app.Nusantara*"`)
  were verified to name existing test classes but were **not executed**.
  `gradle testDebugUnitTest` (cited by the rewritten
  `android-ui-states-validation` example/script) was not executed: a full
  unit-test build (10+ minutes, needs the Android SDK + network proxy) and
  CI already runs it on every push; the script's `rg` checks were run
  manually instead and pass.
- **Kotlin snippets were not compiled.** They are doc fragments;
  compile-plausibility was checked by inspection against the cited APIs
  (`retryWhen { cause, attempt -> }`, `supervisorScope`,
  `viewModel(factory = ...)`, `Build.VERSION.SDK_INT >= 30`).
- **No TypeScript compile-check** of the `cloudflare-worker-dev` snippets:
  they live in Markdown with placeholder types (`Meeting`,
  `fetchMeetings`) and no repo harness exists for them; consistency was
  checked by review only.
- **No Media3 1.6.1 compile check** of the
  `media3-test-utils-robolectric` artifact against Robolectric 4.16.1 (no
  harness for it in the repo).
- **No `wrangler --help` check** (Wrangler is not installed in this
  environment — D-91 therefore stays open).
- **No live fetch of the Perfetto helper scripts beyond the one-file
  verification** in `/tmp` (the other three files use the identical
  pinned-URL + blob-SHA mechanism; the `/tmp` download was deleted after
  the check).

## 6. Working-tree state and scope attestation

At consolidation time (`git status`, branch `main`):

- 44 Stage 4 files modified/deleted as listed in §3 (+644/−367), all skill
  docs plus `02-KATALOG-FITUR.md` (root fix, R00-1/R00-7).
- One file outside the program's scope is dirty: `docs/CI-FIX-LOG.md`
  (+1/−1). It was already dirty before the Stage 4 groups ran (Group C
  records it as pre-dating its work; it was last touched by the CI-fix
  commit `a200edd`, iter 18) and was not touched by any group. It is
  concurrent CI work, not a Stage 4 change.
- `Docs/` is untracked as a whole (Stage 0–3 outputs, pre-existing).
- No other modified files. In particular: no `app/src/**`, no
  `app/build.gradle.kts`, no `gradle/libs.versions.toml`, no
  `.github/workflows/`, no database, no UI file is dirty; `skills-lock.json`
  is untouched.

## 7. Deferred items, open P0 gaps, and reconciliation

Group A deferred 10 findings as "not explicitly assigned to Batch 1"
(R00-3–R00-7, ABW-2/3, ACC-4/5, AIS-4, AKC-4/5). The coordinator asked for
a reconciliation of each against the plan's P0 sections and
`03_IMPLEMENTATION_ORDER.md` §3. The reconciliation below was done by
re-reading plan §2 per-skill "Audit timing" lines, the order doc §3.1–§3.2
assignments, and the register, and by **verifying each item is still open
in the files** (all 10 verified still present unfixed on 2026-11-30, except
R00-7 — see §7.1).

The plan's own structure constrains the answer: the coverage table (order
§7, plan §11) assigns each P0 skill to **exactly one batch (Batch 1)** —
no later batch owns any of these six skills — and order §8 states "no skill
is edited in two batches for the same defect class". So for every item
below, **there is no plan-sanctioned later batch it belongs to**. The
"later" in the plan's audit-timing lines means "later in the same edit
pass" (explicitly so for the root skill and the profiler/security skills;
see citations). The correct reading is therefore (b) in every case except
R00-7: **genuine Stage 4 gaps**, recorded here as open P0 gaps. Closing
them requires a coordinator decision — a Stage 5 top-up amendment (small,
same-file edits; the plan's own §2 "Files to modify" lines already cover
these findings inside the skill's single batch) or a Stage 8 verification
follow-up. They were **not** silently fixed during consolidation: no skill
file was edited by the consolidator.

### 7.1 Root skill (`harimu-android-dev`)

| Finding | Severity | Plan / order citation | Verdict |
|---|---|---|---|
| R00-3 (§4 module map incomplete) | Medium | Plan §2: "later for R00-3–R00-7 (accuracy clean-up **in the same edit pass**)". Order §3.2 item 6 lists only R00-1/2/5/6, so R00-3/4 rest on the plan's same-pass language alone. | **(b) Stage 4 gap.** Open P0 gap. |
| R00-4 (§3 stack table lists non-dependencies) | Medium | Same as R00-3. | **(b) Stage 4 gap.** Open P0 gap. |
| R00-5 (`01-ARSITEKTUR.md` §13 test status stale) | Medium | Plan §2 "Files to modify" lists `01-ARSITEKTUR.md` §13 refresh (R00-5); **order §3.2 item 6 explicitly lists `harimu-android-dev` (R00-1/2/5/6) as Batch 1**. | **(b) Stage 4 gap — explicitly Batch 1, not done.** Verified still stale: `01-ARSITEKTUR.md:132` still says "Unit test belum pernah dieksekusi sama sekali." Highest-priority top-up item. |
| R00-6 (§2.5 local-testing policy superseded + `docs/DECISIONS.md` entry) | Medium | Same as R00-5; order §3.2 item 6: "R00-6 needs the `docs/DECISIONS.md` entry in the same change". | **(b) Stage 4 gap — explicitly Batch 1, not done.** Verified still superseded: `SKILL.md:27` still says "Pemilik tidak build lokal". Note: `docs/DECISIONS.md` exists, so the entry can be written without creating the file. |
| R00-7 (catalog header "P0–P15") | Low | Plan §2 "Files to modify" lists the `02-KATALOG-FITUR.md` header fix (R00-7). | **Closed incidentally.** The R00-1 rewrite of `02-KATALOG-FITUR.md:4` now reads "(P0–P19)" — verified in the file. Not an open gap. |

### 7.2 Group A skills

| Finding | Severity | Plan / order citation | Verdict |
|---|---|---|---|
| ABW-2 (dangling `android-device-testing` reference) | Medium | Plan §2: "later for ABW-2/ABW-3"; "Files to modify: Fix is inside `SKILL.md` (ABW-1–ABW-3)". Order §3.2 item 10 lists ADP-3/4 and AKC-1/2 remainders but is silent on ABW-2/3. No later batch owns this skill. | **(b) Stage 4 gap.** Open P0 gap. Verified still dangling: `SKILL.md:126`. |
| ABW-3 (`dataSync` phase-out claim) | Low | Same as ABW-2. | **(b) Stage 4 gap.** Open P0 gap. Verified still present: `SKILL.md:87`. |
| ACC-4 (`agents/openai.yaml` malformed `default_prompt`) | Low | Plan §2: "later for ACC-3–ACC-5". The **same defect class was fixed in this same batch** in two sibling skills (AMF and UI-states-validation `openai.yaml`, Group B), and the plan's AMF entry explicitly says the AMF fix is the "same malformed `default_prompt` template defect as ACC-4 (Low; fix in the same pass". Leaving ACC-4 is inconsistent with the batch's own pass. | **(b) Stage 4 gap.** Open P0 gap. Verified still malformed: `agents/openai.yaml:4`. |
| ACC-5 (`metadata.owners` team handle / version policy) | Low | Plan §2: "later for ACC-3–ACC-5". The equivalent `owners` finding in UI-states-validation (finding 6) **was** fixed in this batch (field dropped). | **(b) Stage 4 gap.** Open P0 gap. Verified still present: `SKILL.md:11`. |
| AIS-4 (no H1 + malformed `*** ** * ** ***` separators) | Medium | Plan §2: "later for AIS-3–AIS-6". Order §3.2 item 11 names AIS-5/6 as Batch 1 remainder but is silent on AIS-4; AIS-3 (licence pass) and AIS-5/6 were fixed in this batch. Register `01_FINDINGS_REGISTER.md:285` confirms the finding (it is missing from the plan §2 extraction — one of the 7 unparsed rows, plan §0.3). | **(b) Stage 4 gap.** Open P0 gap. Verified still present: 4× malformed separators, no H1. |
| AKC-4 (exposed `Deferred`) | Low | Plan §2: "later for AKC-3–AKC-5"; "Files to modify: Fixes are inside `SKILL.md` (AKC-1–AKC-5)". Order §3.2 item 10 names only AKC-1/2 as remainder. No later batch owns this skill. | **(b) Stage 4 gap.** Open P0 gap. Verified still present: `SKILL.md:38`. |
| AKC-5 (redundant `withContext(Dispatchers.IO)`) | Low | Same as AKC-4. | **(b) Stage 4 gap.** Open P0 gap. Verified still present: `SKILL.md:47`. |

**Reconciliation summary:** Group A flagged 12 finding IDs (R00-3–R00-7,
ABW-2/3, ACC-4/5, AIS-4, AKC-4/5). Of those, **1 is closed (R00-7,
incidentally)** and **11 are genuine open Stage 4 gaps** (R00-3, R00-4,
R00-5, R00-6, ABW-2, ABW-3, ACC-4, ACC-5, AIS-4, AKC-4, AKC-5). R00-5 and
R00-6 are the only two the order doc explicitly assigns to Batch 1; the
other 9 rest on the plan §2 "same edit pass" / "Files to modify" language
and the one-batch-per-skill rule. None has an assigned closing batch in
the current plan.

### 7.3 Deferred items from Groups B and C (plan-assigned to later batches)

These were deferred with an explicit plan assignment, so they are **not**
Stage 4 gaps — they are recorded here so the owning batch does not lose
them:

- `cloudflare-worker-dev` findings 5, 6, 7 (`B-cloudflare-worker-dev-5/6/7`)
  — P2 batch (Stage 6). Finding 6 additionally needs a decision against
  the real gateway behaviour (its audit premise is weaker than stated —
  see §2.13 caveat).
- `kotlin-android-ci` finding 5 (`C-kotlin-android-ci-5`, Informational —
  failure-recovery/troubleshooting section) — later batch, new content.
- `investigation-mode` finding 5 (`C-investigation-mode-5`, overlap with
  `systematic-debugging`) — P2/boundary work (Stage 6).
- Media3 workflow gaps: `C-media3-inspector-metadata-thumbnails-3`,
  `C-media3-test-utils-robolectric-3`, `D-04`, `D-10` — P2 / Stage 6.
- `wrangler-coder`: `D-89` (stale Workers AI model names, P1/P2
  verification), `D-90`, `D-91` (needs installed Wrangler help), `D-92`
  (overlap boundary/merge decision vs `wrangler`) — their own
  batches/decisions. `wrangler-coder/references/*.md` (6 files) still carry
  `compatibility_date = "2024-12-01"` (same finding D-88, plan scopes this
  batch's edit to SKILL.md) — flagged for the owning later batch.
- `api-endpoint-creator`: finding 4 (test commands for a nonexistent
  module), finding 5 (missing links to supporting files),
  `ClientError.UNAUTHORIZED` with no matching enum value — all belong to
  the D-API full-rewrite/retire decision (§4.1), not to Stage 4.
- `android-security-hardened` re-vendoring (ASH-5 alternative) — declined;
  TRIM chosen (§4.2). A re-vendoring decision, if wanted, is P1-sized and
  belongs to a later batch with an owner decision.
- `android-profiler` APR-7 — Informational, no change (content preserved).

### 7.4 Batch 1 scope items not executed by any group

- **Order §3.4 pulled-forward one-liners** (small, decision-independent
  dead-link fixes in P1/P2 skills, explicitly Batch 1 scope so they are not
  repeated later): `antislop` findings 3, 5; `antislop-code` finding 1;
  `antislop-copywriting` finding 1; `antislop-ui` finding 1;
  `antislop-layoutmobile` finding 1; `cloudflare` finding 1;
  `compose-animations` finding 1; `compose-component-design` finding 1;
  `compose-ui-testing-patterns` finding 1; `compose-state-and-effects`
  finding 1; `gateway-workers` finding 1; `mobile-security-coder` D-17;
  `observability-and-instrumentation` D-23; `release-pipeline` D-45/D-46;
  `r8-analyzer` D-40; `source-driven-development` D-55;
  `workers-best-practices` D-76. **None was executed** — `git diff` shows
  zero P1/P2 skill files modified. Impact is low: every affected skill is
  edited in its own Batch 2/3 pass anyway, so the later batch simply does
  these lines then; but the order doc's "recorded in both batch reports so
  the later batch does not repeat them" bookkeeping did not happen, and is
  recorded here instead.
- **Batch 0 items:** D-API was deferred with the quarantine minimum (§4.1)
  as the order doc prescribes. The other Batch 0 items were **not done in
  Stage 4**: the P1 decisions (D-AUTO, D-TEST, D-MAESTRO, D-KMP, D-HONO,
  D-LAYOUT) were not opened/recorded; the D-LOCK-HASH research was not
  started; the 11th licence finding reconciliation (§1.6) was not
  performed. These gate Batch 2 and are for the coordinator to schedule —
  Batch 2 must not start with six undecided gates (order §2 item 2).

### 7.5 Remaining P0 gaps (consolidated list)

1. R00-3, R00-4, R00-5, R00-6 (root skill) — §7.1.
2. ABW-2, ABW-3; ACC-4, ACC-5; AIS-4; AKC-4, AKC-5 — §7.2.
3. §3.4 pulled-forward one-liners (17 findings across 16 P1/P2 skills) —
   §7.4; low impact, absorbed by Batches 2/3.
4. Batch 0: P1 decisions unopened, D-LOCK-HASH research unstarted, 11th
   licence finding unreconciled — §7.4; gates Batch 2.
5. D-API retire-vs-rewrite decision — §4.1; moves to Batch 2.

No other P0 finding from plan §2 remains open: every High finding for all
20 P0 skills is addressed in §2, and the Critical finding
(B-api-endpoint-creator-1) is quarantined.

## 8. Consolidation method and preservation check

This report was produced by merging the three group reports
(`04_P0_REMEDIATION_REPORT_A/B/C.md`, all dated 2026-11-30) in full: every
per-skill change log, file list, validation table, decision, caveat, and
deferred item was carried over; only the presentation was consolidated
(shared passes factored into §1, file lists unified into §3, validation
kept per group in §5.1–§5.3). No skill file was edited during
consolidation. The reconciliation in §7 is the only new analysis, and it
was done by re-reading the plan, the order doc, and the register, plus
verifying the deferred items in the current files.

**Preservation verification (before deleting the group reports):**

- All 20 P0 skills from plan §2 appear in §2 (§2.1–§2.20) — checked
  against `03_IMPLEMENTATION_ORDER.md` §7 coverage table rows 1, 4, 5, 8,
  9, 12, 13, 14, 19, 21, 23, 32, 37, 56, 58, 62, 63, 64, 65, 83.
- Every finding ID the group reports claim addressed is preserved in §2:
  R00-1, R00-2, R00-7; AAC-1–AAC-6; ABW-1; ACC-1, ACC-2, ACC-3; ADP-1–ADP-4;
  AIS-1, AIS-2, AIS-3, AIS-5, AIS-6; AKC-1, AKC-2, AKC-3; AMF-1, AMF-2;
  APR-1, APR-2, APR-3, APR-4, APR-5, APR-6, APR-8; ASH-1, ASH-2, ASH-3, ASH-4, ASH-5, ASH-6;
  B-android-ui-states-validation-1, B-android-ui-states-validation-2, B-android-ui-states-validation-3,
  B-android-ui-states-validation-4, B-android-ui-states-validation-5, B-android-ui-states-validation-6;
  B-cloudflare-worker-dev-1, B-cloudflare-worker-dev-2, B-cloudflare-worker-dev-3, B-cloudflare-worker-dev-4;
  C-investigation-mode-1, C-investigation-mode-2, C-investigation-mode-3, C-investigation-mode-4;
  C-kotlin-android-ci-1, C-kotlin-android-ci-2, C-kotlin-android-ci-3, C-kotlin-android-ci-4;
  C-media3-inspector-metadata-thumbnails-1, C-media3-inspector-metadata-thumbnails-2;
  C-media3-test-utils-robolectric-1, C-media3-test-utils-robolectric-2; D-01, D-02, D-03, D-06, D-07, D-08,
  D-09, D-87, D-88; B-api-endpoint-creator-1, -2, -3 — plus the two
  `openai.yaml` prompt defects (AMF, UI-states-validation). Each ID was
  checked to occur in this file.
- Every deferred item from the group reports is preserved in §7.3, and
  Group A's flagged items are reconciled in §7.1–§7.2.
- Both decisions (D-API DEFERRED, ASH-5 TRIM) are preserved in §4 with
  their full reasoning.
- After this verification, the three group report files
  (`04_P0_REMEDIATION_REPORT_A.md`, `..._B.md`, `..._C.md`) were **deleted**.

## 9. Blockers and handover

- **Blockers during Stage 4:** none for the groups. All 20 skills done
  (20/20) for their assigned scope.
- **Handover to the coordinator / Stage 5:** (1) assign the 11 open P0 gaps
  in §7.1–§7.2 to a Stage 5 top-up (plan amendment required — the plan
  currently assigns these skills to Batch 1 only) or to a Stage 8
  verification follow-up, with R00-5/R00-6 first (explicitly Batch 1 per
  order §3.2 item 6); (2) open/record the six P1 decisions and start the
  D-LOCK-HASH research before Batch 2 starts (order §2); (3) carry the
  D-API decision into Batch 2 and do not re-add `api-endpoint-creator` to
  the lock before it is decided; (4) reconcile the 11th licence finding;
  (5) note for Batches 2/3 that the §3.4 one-liners were not done in Batch
  1 and must be done in the skills' own passes.
- **Stop after Stage 4 — do not start Stage 5.** No P1 work was done.
