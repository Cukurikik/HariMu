# 06 — P2 Remediation Report (Stage 6, Batch 3) — Consolidated

**Stage:** 6 — P2 remediation, Batch 3 (39 skills). **Date:** 2026-11-30 (WIB).
**Repository:** `Cukurikik/HariMu`, branch `main`, HEAD `2c45e90`.
**Scope:** skill documentation only. No commit / push / merge / branch change.
No `app/src/**`, build config, DB, or UI change. `skills-lock.json` was **not**
edited (its Stage 5 completion stands; the lock-drift note from Stage 5 still
applies — hashes were computed over the HEAD tree while skill edits are
uncommitted, so the lock must be refreshed after the skill edits are
committed). **Plan:** `Docs/AgentSkills/ROADMAP/03_ALL_SKILLS_REMEDIATION_PLAN.md`
(§4 P2 entries, §8.4–§8.7 cross-cutting passes, §9 decisions) and
`03_IMPLEMENTATION_ORDER.md` (§5 Batch 3, §3.4 pulled-forward one-liners).
**Sources:** the four group reports A/B/C/D (merged here and deleted — see §0),
Stage 1 audit (`01_INDIVIDUAL_SKILL_AUDIT.md`, `01_FINDINGS_REGISTER.md`),
Stage 2 standards (Standard §4.2, Taxonomy CAT-12, Metadata Guide §3.2/§6).

**Result: 39/39 P2 skills done.** Every finding the plan assigns to this batch
for these skills is addressed, except the decisions recorded as DEFERRED in §4
(D-BENCH, D-APS, D-IMPEC — decision-independent parts done in each case) and
the items listed as open in §7. One decision was **applied** in this stage:
**D-PLANS** (plans save to `.kilo/plans/`).

## 0. Consolidation notes (read first)

- **Merged reports:** `06_P2_REMEDIATION_REPORT_A.md` (10 skills),
  `_B.md` (10 skills + Cloudflare index + router), `_C.md` (10 skills),
  `_D.md` (9 skills). All four were read in full; their content is preserved
  below (per-skill logs in §1, boundary summary in §2, Cloudflare in §3,
  decisions in §4, validation in §5, open items in §7). The four group files
  were **deleted** after this merge was written.
- **What the consolidator did beyond merging** (the five cross-group loose
  ends from the task brief — small, plan-assigned Stage 6 edits, one
  line/paragraph per file):
  1. **Reciprocal boundary lines:** added to `android-accessibility`,
     `android-profiler`, and `android-intent-security` (wording agrees with
     the already-written counterpart side in each case). `systematic-debugging`
     needed **no** edit: group A flagged it as missing on a grep that predated
     group D's edit — group D had already written the division-of-labour line
     (`SKILL.md:299`), and `android-debugging` already carried its side
     (`SKILL.md:13`). The pair is now complete on both sides with no
     consolidator edit.
  2. **D-PLANS counterpart:** `requesting-code-review`'s DEFERRED note and
     worked-example placeholder replaced with the decided `.kilo/plans/`
     location (see §1, `requesting-code-review`, and §4).
  3. **Cloudflare selection pointers:** the 4 still-missing one-liners added
     to `cloudflare-security-hardening`, `cloudflare-worker-dev`, `wrangler`,
     and `wrangler-coder` (group B's linked wording). All 11 non-router skills
     now carry the pointer; the router's claim is now true. Group B's "7
     missing" became 4 because group D had already added 3 of them.
  4. **`litert-runtime` `references/migration.md:108`:** fixed — the bounded
     one-line check-first qualifier, matching SKILL.md Step 1 and migration
     step 3.
  5. **Media3 spine decision:** no outcome exists anywhere (plan states none;
     group D explicitly declined to decide it). Recorded as an open decision
     for Stage 8 in §4/§7 — **no outcome invented**.
- **Wording note on the Cloudflare pointers:** group B's 4 pointers and group
  D's 3 pointers use different wordings. Group B's is a blockquote linking to
  the router section ("Which Cloudflare skill? … pick from the 12-skill
  selection rule in the [`cloudflare` router](…#which-of-the-12-cloudflareworkers-skills)").
  Group D's is a plain line ("Choosing between the Cloudflare/workers skills:
  start with the `cloudflare` skill — it is the selection router …"). The 4
  consolidator-added pointers use group B's linked wording. Both wordings
  point at the same router section; harmonising them into one wording is a
  trivial follow-up, not done here to avoid churning 11 files.
- **Working-tree note:** the tree already contained uncommitted Stage 4/5
  edits and concurrent CI work when Batch 3 started. The pre-existing
  `app/src/**`, `.github/workflows/`, root `SKILL.md`, `01-ARSITEKTUR.md`,
  `02-KATALOG-FITUR.md`, `docs/DECISIONS.md`, `docs/CI-FIX-LOG.md`,
  `gradle/libs.versions.toml`, and `skills-lock.json` modifications are **not**
  Stage 6 work. Stage 6 touched only `.agents/skills/**` files (83 files in
  the 39 P2 directories, including the new Cloudflare index, plus 7
  plan-assigned one-line/paragraph edits outside the 39: 3 P0 boundary lines
  and 4 Cloudflare pointers) and `Docs/AgentSkills/` (this report +
  `CHANGELOG.md`).
- **Stage 4 §3.4 record-keeping gap (confirmed by three groups):** the Order
  claims several one-liners were pulled forward into Batch 1, but the Stage 4
  report records none was executed, and the groups verified the lines were
  still pending at Batch 3 start. They are all done in this stage (§1, §8);
  the Stage 4 report's claim should not be relied on for these lines.

## 1. Per-skill change log (39 skills)

Origin: (A) = group A report, (B) = group B, (C) = group C, (D) = group D.
Finding IDs are the audit's. "No change" entries record the audit's own
recommendation or a verified already-satisfied defect.

### 1.1 `accessibility-inclusive-design` (A) — AID-1, AID-2, AID-3, AID-4

Files: `SKILL.md`, `references/decision-prompts.md`,
`references/principle-cards.md`.

- **AID-1 [M]:** "Applying this to Android/Compose" bridge section (web
  construct → Compose equivalent; native HTML → Material 3, ARIA →
  `semantics {}`, headings/landmarks → TalkBack order, `lang`/`dir` →
  locale/RTL, keyboard → TalkBack/switch access, touch targets → **48dp**),
  naming `android-accessibility` as the implementation companion.
- **AID-4 [I] + boundary:** "Boundaries — related skills" section: this skill
  = platform-agnostic design critique; `android-accessibility` = Android/
  Compose implementation; `antislop-human` = contrast-checking depth.
- **AID-2 [L]:** all 36 `question({...})` pseudo-tool calls converted to
  prose (20 fenced blocks in `decision-prompts.md`, 16 inline in
  `principle-cards.md`); SKILL.md "Required user questions" now says to ask
  in plain text. Verified: 0 `question({` remain.
- **AID-3 [L]:** defaults-table provenance leak rephrased to a plain
  rationale; same class fixed in two more one-liners in the same pass.
- Added `metadata.version: "0.1.0"` (audit noted it missing).

### 1.2 `android-benchmark-comparison` (A) — ABC-1, ABC-2, ABC-3; D-BENCH DEFERRED

File: `SKILL.md`.

- **ABC-1 [M]:** "Status in this repo — general-method skill, no HariMu
  wiring" label: no benchmark module, no macrobenchmark/Baseline Profile
  dependency, no device lab, no runbook; setup is explicit pre-work.
- **ABC-2 [M]:** minimal runnable spine ("Running a comparison"): inputs →
  balanced/reversed runs with traces from `android-profiler` → raw
  results/traces in one named location → report contents → stop condition
  (unresolved reversal → keep the default or label provisional). No commands
  invented: the skill has none of its own, and the spine says so.
- **ABC-3 [L] + boundary:** "Boundaries — related skills": this skill owns
  the A/B comparison *method*; `android-profiler` owns trace execution and
  analysis; `android-performance-observability` owns measurement strategy
  (wording agrees with APO's Stage 5 line).
- **D-BENCH — DEFERRED** (see §4). Decision-independent part done; no merge
  made, none proposed.

### 1.3 `android-debugging` (A) — ADB-1, ADB-2, ADB-3, ADB-4, ADB-5

File: `SKILL.md`.

- **ADB-1 [M]:** dead Compose pointer (`android-skills:compose` →
  `compose/references/performance.md`) retargeted to
  `jetpack-compose-performance`, `references/state-and-stability.md` §4.
- **ADB-2 [M] + boundary:** external skill IDs
  (`superpowers:systematic-debugging`, `ace:systematic-debugging`) replaced
  with local `systematic-debugging`, division of labour stated (this skill =
  Android-specifics; that skill = discipline). Reciprocal line in
  `systematic-debugging` written by group D (§1.35); both sides now present.
- **ADB-3 [M]:** minimal ordered workflow (reproduce → gather evidence →
  isolate layer → fix → verify → remove instrumentation) with stop conditions.
- **ADB-4 [L]:** "use Google's `anr-audit-and-fix` skill" → "the local
  `anr-audit-and-fix` skill"; same store-confusion class fixed in the
  `android-profiler` line.
- **ADB-5 [L]:** third-party `android-reverse-engineering` plugin pointer
  kept with a vetting note (external, not vendored — review its code before
  running it).
- Incidental same-class fix: `./gradlew :app:assembleRelease` →
  `gradle :app:assembleRelease` (repo has no Gradle wrapper).

### 1.4 `android-permissions-activity-results` (A) — APA-1, APA-2, APA-3, APA-4 + boundary

Files: `SKILL.md`, `references/scenarios.md`, `references/patterns.md`,
`scripts/run_examples.sh`, `agents/openai.yaml`.

- **APA-1 [M]:** both `rg … examples` commands re-pointed at real files
  (`ToolFileComponents.kt` / `ToolInputComponents.kt`,
  `AndroidManifest.xml`); nonexistent `python3 scripts/eval_triggers.py`
  replaced with a real `rg` distinguishing runtime permission requests from
  picker flows.
- **APA-2 [M]:** dead handoff `android-testing-ui` → `android-testing`
  (SKILL.md + patterns.md).
- **APA-3 [L]:** "HariMu surfaces" paragraph (manifest permissions,
  picker contracts, launchers, just-in-time rationale; all verified by grep).
- **APA-4 [L]:** `metadata.test_targets` re-pointed at the three real files;
  meaningless `owners` field dropped.
- **Boundary:** "Boundaries — related skills" agreeing with §1.5: this skill
  owns the *request flow*; `android-permissions-security` owns *audit and
  hardening*; `android-media-files-sharing` owns what happens after a picker
  returns a URI.
- `agents/openai.yaml` `default_prompt` repaired; `scripts/run_examples.sh`
  rewritten as a real executable script (`chmod +x`) and executed
  successfully (exit 0).

### 1.5 `android-permissions-security` (A) — APS-1, APS-2, APS-3, APS-4, APS-5; D-APS DEFERRED

File: `SKILL.md`.

- **APS-1 [M]:** dropped the `license: Complete terms in LICENSE.txt` line
  (no `LICENSE.txt` exists); added missing level-1 heading; all 10 malformed
  `*** ** * ** ***` separators replaced with `---` (0 remain).
- **APS-2 [M]:** dropped the dead pre-26 `else` branch in
  `revokeScopedUriAccess` (HariMu minSdk 26, verified in
  `app/build.gradle.kts:16`); minSdk 26 noted in prose and snippet.
- **APS-3 [L]:** "Applicability to HariMu — read first" note (applies today
  vs partner-IPC-only sections) with a "do not introduce signature
  permissions or a bound service" guard; exported-surface facts verified
  (only launcher `MainActivity` exported; FileProvider not exported;
  `harimu://oauth` deep link exists).
- **APS-4 [L]:** placeholder-hash warning on `CallerVerifier`'s
  `TRUSTED_PARTNER_SHA256` ("A1B2C3…"): fails closed but silently never works
  — never ship it.
- **APS-5 [I] + boundary:** "Boundaries — related skills" (vs
  `android-permissions-activity-results`, agreeing with §1.4; vs
  `android-intent-security`, stating the duplication honestly) and an "Open
  decision — D-APS (deferred)" note at the end of §5. Reciprocal line in
  `android-intent-security` added by the consolidator (§0, item 1).
- **D-APS — DEFERRED** (see §4). Both `SecureBoundService` copies kept.

### 1.6 `android-security-best-practices` (A) — ASB-1, ASB-2, ASB-3, ASB-4

Files: `SKILL.md`, `references/scenarios.md`, `references/patterns.md`,
`scripts/run_examples.sh`, `agents/openai.yaml`.

- **ASB-1 [M]:** both `rg … examples` commands re-pointed at real files
  (`AndroidManifest.xml` + `file_paths.xml`, `network_security_config.xml`);
  `eval_triggers.py` replaced with a real `rg` for
  `android:exported="true"` (exactly one hit — the launcher activity).
- **ASB-2 [M]:** dead handoffs retargeted: `android-modernization-upgrade` →
  `agp-9-upgrade`, `android-ci-cd-release-playstore` → `release-pipeline`.
- **ASB-3 [L]:** "HariMu surfaces" paragraph with verified facts
  (`allowBackup="false"`, `networkSecurityConfig`, FileProvider non-exported,
  exactly one exported component, cleartext allowed only for
  `localhost`/`10.0.2.2`/`127.0.0.1`).
- **ASB-4 [L]:** Play Integrity integration-status note (SKILL.md +
  patterns.md decision matrix): **not integrated**, no backend
  verdict-verification path — advisory/future only, never the sole
  authorization check.
- `metadata.test_targets` re-pointed; `owners` dropped; `default_prompt`
  repaired; `run_examples.sh` rewritten as a real executable script and
  executed successfully (exit 0).
- Open (no plan-assigned boundary pair): overlap with
  `android-permissions-security` / `android-intent-security` (attack-surface
  inventory vs their deep patterns) has no boundary stated in either
  direction — belongs to a security-cluster consolidation, not a one-sided
  edit (§7).

### 1.7 `anr-audit-and-fix` (A) — findings 1–5 (finding 6: no change)

Files: `SKILL.md`, `references/trace_analysis_guide.md`,
`references/anr_trace_report_template.md`.

- **Finding 1 [M] (§3.4 licence one-liner, B-anr-audit-and-fix-1):** dropped
  the `license: Complete terms in LICENSE.txt` line. Was still pending at
  batch start despite the Order §3.4 listing — done here.
- **Finding 2 [M]:** trace guide now links the report template to the local
  file instead of the external developer.android.com URL.
- **Finding 3 [M]:** repaired the template's malformed markup (stray
  `</span>`, "term>ination", "b>ypassed").
- **Finding 4 [L]:** added level-1 heading `# ANR audit and fix`.
- **Finding 5 [L]:** "Repo status" note: HariMu is on `compileSdk = 36`, so
  the Android 17 paths do not apply until the repo moves.
- **Finding 6 [I]:** no change (Sync Barrier Leak mechanism unverified
  against AOSP; re-verify in Stage 8).

### 1.8 `antislop-code` (A) — findings 1, 2

File: `SKILL.md`.

- **Finding 1 [M] (§3.4 one-liner):** "Read together with `antislop.md`" →
  `../antislop/SKILL.md` in both occurrences. Was still pending at batch
  start — done here.
- **Finding 2 [L]:** "The Over-Explained Comment" fix now clarifies an issue
  number may stay when it is the only pointer to the constraint.

### 1.9 `antislop-copywriting` (A) — findings 1, 2

File: `SKILL.md`.

- **Finding 1 [M] (§3.4 one-liner):** `antislop.md` →
  `../antislop/SKILL.md` in all three occurrences. Was still pending at batch
  start — done here.
- **Finding 2 [I]:** one-line scope note: rules apply to the prose this repo
  ships (Indonesian in-app strings, Play Store listing copy);
  landing-page/CTA examples transfer by analogy.

### 1.10 `antislop-human` (A) — findings 1, 2, 3, 4

File: `SKILL.md`.

- **Finding 1 [M]:** `antislop.md` → `../antislop/SKILL.md` in both
  occurrences.
- **Finding 2 [M]:** dropped the unwired MCP paragraph ("call the
  `check_contrast` tool…"); documented the script path for this repo
  (`python3 .agents/skills/antislop-human/contrast-check.py …`). The checker
  is now "three layers", not four. `contrast-mcp.py` remains in the folder,
  unregistered — **not** deleted (no deletion was proposed); the skill states
  it is unregistered and must not be called (§7).
- **Finding 3 [M]:** "Android / Compose mapping — read first" section
  (web → Compose translation table) with explicit routing — Android
  implementation work goes to `android-accessibility`; platform-agnostic
  critique goes to `accessibility-inclusive-design`.
- **Finding 4 [L]:** tap-target standards with the platform condition: the
  core's R-03 figure is **44px (web)**; Android's minimum is **48dp**.

### 1.11 `antislop-ui` (B) — findings 1, 2, 3

File: `SKILL.md`.

- **Finding 1 [M] (§3.4 one-liner):** `antislop.md` → linked
  [`antislop` core](../antislop/SKILL.md) in the header quote and "How to use
  this skill".
- **Finding 2 [M]:** design-source decision mirrored from Stage 5's
  `antislop` core note (SKILL.md:88): no `DESIGN.md` in this repo, R-37's
  "draft without direction" path applies, closest in-repo design source is
  `HariMuTheme` / `app/src/main/java/com/harimu/app/core/design/` (plus
  `docs/DESIGN-SYSTEM.md`, verified to exist). Gradient Fix and "Sterile
  Default" Fix re-pointed; checklist item updated. No new decision invented.
- **Finding 3 [L]:** scope note — web-first skill (HTML/CSS/JS,
  `fetchpriority`, Lucide, Tailwind preflight); for HariMu Compose screens
  only "App & Dashboard" transfers directly.

### 1.12 `cloudflare-deploy` (B) — findings 1–4 + index (finding 5: no change)

Files: `SKILL.md`, `references/INDEX.md` (**created**).

- **Finding 1 [M]:** HariMu anchoring preamble — `backend/ai-gateway`,
  Worker `harimu-ai-gateway`, bindings `AI` / `JOBS` / `ARTIFACTS`, deploy
  from that directory (`npx wrangler deploy`, dev `--env dev`), verified
  against `backend/ai-gateway/wrangler.toml`. Account id pointed at via the
  file, not pasted.
- **Finding 2 [M]:** all decision-tree leaves now name
  `references/<product>/README.md` explicitly (37 tree leaves + IaC line);
  all 60 Product Index rows are now `[README](references/<product>/README.md)`
  links.
- **Finding 3 [L]:** `sandbox_permissions=require_escalated` conditioned on
  the Codex sandbox; generalised elsewhere to "escalate network permissions
  by that harness's mechanism".
- **Finding 4 [L] + index (Order §5 item 2):** retrieval rule + context-budget
  rule added (README first, then only the file for the task; never load a
  whole product directory) and the new index — see §3.
- **Finding 5 [I]:** no change — overlap with the `cloudflare` stub library
  is a Stage 3 flag, not a Stage 6 edit.
- Plus the Cloudflare selection pointer (see §3).

### 1.13 `cloudflare-workers-ai` (B) — findings 1–7

Files: `SKILL.md`, `README.md`, `references/best-practices.md`,
`references/models-catalog.md`, `templates/*.ts` (5 files).

- **Finding 1 [M]:** `Dependencies: cloudflare-worker-base` (nonexistent) →
  `cloudflare-worker-dev`.
- **Finding 2 [M]:** Hono removed throughout, per the decided D-HONO
  (Stage 5: Worker-native rewrite; Hono not adopted — the gateway has 0 Hono
  references). SKILL.md Patterns 1, 3, 4 rewritten as plain-`fetch`-handler
  code; Pattern 2 already plain, untouched. Monitoring `app.use` middleware
  became a self-contained `withAiLogging` wrapper. All 5 `.ts` templates
  mechanically rewritten (logic preserved verbatim apart from the Hono API
  substitutions); route count preserved exactly: 48 routes (41 POST + 6 GET
  + 1 DELETE) → 48 `if (method …)` branches. `README.md`'s Hono quick example
  rewritten the same way. Note records `zod` (Pattern 3) is not a gateway
  dependency and must be added first.
- **Finding 3 [M]:** "Templates and supporting files" index in SKILL.md with
  a per-file one-line description linking all 6 templates, both references,
  and `README.md`.
- **Finding 4 [M]:** TTS section added to `references/models-catalog.md`
  (`@cf/deepgram/aura-1`, the repo's `CF_TTS_MODEL`) and to SKILL.md's Model
  Selection Guide, plus an STT section in the guide (`@cf/openai/whisper`,
  the repo's `CF_ASR_MODEL`). **Correction to the audit:** the catalog's STT
  section already existed — only TTS was missing, and only the SKILL.md guide
  lacked both. Llama 2 rows marked legacy ("prefer Llama 3.1/3.2").
- **Finding 5 [M]:** freshness note added (dated 2026-11-30): model tables,
  rate limits, and neuron prices are the 2025-10-21 snapshot and were **not**
  re-verified in this batch; re-check the live models/pricing pages (linked)
  before quoting them.
- **Finding 6 [L]:** CPU-time vs wall-clock stated explicitly (Production
  Checklist, Limits Summary row, `best-practices.md:26`).
- **Finding 7 [L]:** **verified** against the live docs (Workers binding
  methods page, updated 2026-11-05): `env.AI.gateway(id)` and
  `env.AI.aiGatewayLogId` are real; verification note with the link added.
- Frontmatter: the ~40-term keyword dump moved out of `description` into
  `metadata.keywords` (Metadata Guide §3.2), plus `metadata.version: "1.0.0"`
  and `last-reviewed: "2026-11-30"`.
- Plus the Cloudflare selection pointer (see §3).

### 1.14 `compose-animations` (B) — findings 1, 2

File: `SKILL.md`.

- **Finding 1 [M] (§3.4 one-liner):** both `../compose-performance/SKILL.md`
  links retargeted to `../jetpack-compose-performance/SKILL.md`.
- **Finding 2 [L]:** diagnosis target now named
  (`jetpack-compose-performance`); the "dedicated libraries for art-based
  motion" pointer dropped with a scope line — no art-motion library is wired
  in this repo (verified: no lottie/rive in the version catalog or
  `app/build.gradle.kts`), so none is named and reaching for one needs an
  owner decision.

### 1.15 `compose-component-design` (B) — findings 1, 2

Files: `SKILL.md`, `references/modifier-layout.md`.

- **Finding 1 [M] (§3.4 one-liner):** `references/modifier-layout.md` step 5
  retargeted from nonexistent
  `../../compose-performance/references/deferred-reads.md` to the matching
  existing material,
  `../../jetpack-compose-performance/references/animation.md` (§1 phase
  deferral — verified it covers deferring state reads to Draw/Layout). The
  "Related" `composition-contracts.md` link could **not** be retargeted — no
  such file exists anywhere in `jetpack-compose-performance` (verified; no
  `ReadOnlyComposable` content there) — so it was dropped and replaced with a
  dated note saying so, rather than a wrong link.
- **Finding 2 [L]:** new procedure step 8 — verify the finish condition with
  a `@Preview` in representative state (and each optional slot omitted) plus
  a semantics assertion in a Compose test, linked to
  `compose-ui-testing-patterns`.

### 1.16 `compose-ui-testing-patterns` (B) — findings 1–4 + boundary

File: `SKILL.md`.

- **Finding 1 [M] (§3.4 one-liner):** the dead
  `../compose-focus-navigation/SKILL.md` link is removed and the minimum focus
  guidance is inlined instead. **Why not the audit's first option:**
  `jetpack-compose-performance` has no focus-navigation content (verified),
  so retargeting there would be a wrong link. The inline guidance uses the
  skill's own vocabulary (`performKeyInput` + `assertIsFocused`,
  `StateRestorationTester`).
- **Finding 2 [M]:** "Keep tool-specific commands in the repository runbook"
  replaced with the concrete commands — no runbook exists in the repo
  (verified). Unit/Robolectric: `gradle testDebugUnitTest` (CI
  `android-unit-tests.yml`); device/instrumented:
  `gradle connectedDebugAndroidTest` (CI emulator job in `android-ci.yml`).
- **Finding 3 [L]:** screenshot/baseline section now states no Paparazzi or
  other baseline tool is configured in this repo (verified: zero Paparazzi
  references) and a recording claim is unverifiable until a tool is adopted
  (owner decision).
- **Finding 4 [I]:** `metadata.version: "1.0.0"` + `last-reviewed:
  "2026-11-30"` added per the Metadata Guide convention.
- **Boundary:** "Boundaries" section written in **this** skill only — this
  skill owns the smallest-sufficient Compose test shape; `android-testing`
  owns test-first foundations/dispatching traps; `jetpack-compose-performance`
  owns performance diagnosis; `compose-multiplatform-patterns` is KMP-only/
  future-use (its Stage 5 scope note already says so; this side agrees and
  does not re-edit that skill). No missing counterpart remains.

### 1.17 `durable-objects` (B) — finding 1 (+ 2 partially; 3 no change)

File: `SKILL.md`.

- **Finding 1 [M]:** HariMu scope label — reference-only:
  `backend/ai-gateway/wrangler.toml` declares no `durable_objects` bindings
  and `src/` contains no Durable Object code (re-verified by grep); adoption,
  if it happens, puts bindings + `new_sqlite_classes` migration in
  `wrangler.toml`.
- **Finding 2 [L]:** **partially addressed, remainder DEFERRED (§4).** On
  re-read, `references/rules.md` is not a mere restatement — it is a 9-row
  task→docs retrieval table that SKILL.md's 5-row table lacks, so folding it
  would lose routing; kept as-is. The `skill-feedback.md` duplication vs
  `gateway-workers` is deferred (shared location needs a coordinator
  decision).
- **Finding 3 [I]:** no change — external-link verification is Stage 8 work.
- Plus the Cloudflare selection pointer (see §3).

### 1.18 `ffmpeg` (B) — findings 1–5

File: `SKILL.md`.

- **Finding 1 [M]:** `reference.md` linked from a new "Reference" section
  (filter syntax, codec/CRF/preset/container tables, ffprobe patterns).
- **Finding 2 [M]:** "Before you run" 3-line check (also finding 5); "When to
  use ffmpeg vs Media3 Transformer" note — host-side production uses the CLI;
  on-device HariMu work uses Media3 Transformer 1.6.1 / ffmpeg-kit-full
  8.1.9 (both verified in the version catalog; `media3-transformer`,
  `media3-effect`, and `ffmpeg-kit-full` are applied in
  `app/build.gradle.kts`); Remotion sections scope-labelled Remotion-only (no
  Remotion project in the repo, verified).
- **Finding 3 [L]:** feedback re-pointed at this repo — PR in
  `Cukurikik/HariMu` against `.agents/skills/ffmpeg/`, `CONTRIBUTING.md` at
  the repo root (verified to exist); the digitalsamba URL and
  `.claude/skills/` path removed.
- **Finding 4 [L]:** `metadata.version: "1.0.0"` + `last-reviewed:
  "2026-11-30"`; "verify before publishing" note on the platform-limits table.
- **Finding 5 [I]:** the "Before you run" check covers it — input exists,
  output directory exists, overwrite policy explicit (`-y`/`-n`).

### 1.19 `gateway-workers` (B) — findings 1–4

File: `SKILL.md`.

- **Finding 1 [M] (§3.4 one-liner):** dead `../cloudflare-one/SKILL.md` link
  removed; policy-design half now points at the [Cloudflare One
  docs](https://developers.cloudflare.com/cloudflare-one/index.md) (same URL
  the `cloudflare` router already uses).
- **Finding 2 [M]:** `cf-cli` retargeted to `wrangler` per Taxonomy §3.2 #11
  (the `cloudflare` router confirms `wrangler` is the CLI for `wrangler.toml`
  projects such as `backend/ai-gateway`).
- **Finding 3 [M]:** HariMu scope label — reference-only:
  `backend/ai-gateway` is a plain Worker (Workers AI + KV + R2); nothing is
  invoked by a Gateway Forward policy and no Gateway configuration exists
  (re-verified by grep).
- **Finding 4 [L]:** fallback line (work from the skill's own contract
  summary; mark limits/payloads unverified until the Forward guide is
  retrievable) + explicit stop condition.
- Plus the Cloudflare selection pointer (see §3).

### 1.20 `google-mobile-ads-validate` (B) — findings 1–3

Files: `SKILL.md`, `references/google-skadnetwork-ids.md`.

- **Finding 1 [M]:** HariMu scope label — no local target: no
  `play-services-ads`/`ads-mobile-sdk` in the version catalog or
  `app/build.gradle.kts`, no `MobileAds` usage in `app/src` (all
  re-verified); applies only if an ads SDK is introduced (owner decision).
- **Finding 2 [L]:** dated "Last reviewed: 2026-11-30" note on
  `references/google-skadnetwork-ids.md` with a re-check-against-Google's-
  current-list step. The ID set itself was **not** changed (no source was
  re-fetched; the note says so).
- **Finding 3 [I]:** one-line N/A rule in Scoring Rules — checks that cannot
  apply are N/A **with a reason stated in the report**, never silently
  skipped.

### 1.21 `identity-and-signing` (C) — findings 1, 2, 3, 4

Files: `SKILL.md`, `scripts/verify-links.sh` (arg guard + mode 644 → 755).

- **Finding 1 [M]:** Scope box — HariMu is Android-only; §3 (Android) and the
  App Links half of §4 apply, §1/§2 and the AASA half of §4 are
  reference-only. §2 and §4 headings labelled accordingly. Dead
  `accounts-and-tax` pointer replaced with an explicit note that no such
  skill exists and Android signing lives in §3 / `app/build.gradle.kts`.
- **Finding 2 [L]:** "HariMu signing convention" under §3, verified against
  `app/build.gradle.kts:24–72`: release via root `keystore.properties` or
  `HARIMU_KEYSTORE_*` env vars (`releaseConfig` only when a store path is
  present); debug via `debugConfig` from `$rootDir/debug.keystore`, generated
  by Harness / the android-ci.yml step, with AGP default fallback. Corrected
  the old "write `key.properties`" line — the repo has no such convention.
- **Finding 3 [L]:** 3-line arg guard in `verify-links.sh` (usage to stderr,
  exit 2 when arg count ≠ 3); script made executable per Standard §4.5.
  Verified: no-arg invocation prints usage and exits 2; `bash -n` passes.
- **Finding 4 [I]:** added `metadata: version "1.0.0"`, `last-reviewed
  "2026-11-30"`.
- Preserved: approval gates, profile-regeneration rule, upload-key vs
  app-signing-key distinction, AASA/assetlinks templates and checker logic.

### 1.22 `impeccable` (C) — findings 1–6 (1 decision-independent part + deferred decision; 2, 3, 4, 5 addressed; 6 no change)

Files: `SKILL.md` (references listed in the index, not renamed).

- **Finding 1 [M] — D-IMPEC, DEFERRED (see §4).** Decision-independent part
  done, and it corrects the audit's premise: the launcher
  (`scripts/impeccable`) **does** verify a downloaded / version-pinned cached
  engine binary against `scripts/engine-checksums.txt` (SHA-256, pinned to
  the engine version) and refuses an unverified download (verified by reading
  the launcher). What was missing was any statement of this in `SKILL.md`.
  Added to Setup step 1: the checksum-verification rule, the two un-hashed
  exceptions (sibling binary — local build passes the version probe; explicit
  `$IMPECCABLE_BIN` override, executed without a probe — do not set it to an
  unverified binary), and a gate: until the owner decides, if the engine is
  not already present and verified, use the launcher-unavailable fallback
  instead of letting the launcher download it.
- **Finding 2 [M]:** HariMu context fallback — this repo has no root
  `PRODUCT.md`/`DESIGN.md`; the incumbent design truth is
  `docs/DESIGN-SYSTEM.md` and `app/src/main/java/com/harimu/app/core/design/`
  (verified both exist). `init`/`document` may create the files, but their
  contents must not be invented.
- **Finding 3 [M]:** resolved by stating the relationship — frontmatter
  `metadata.version: 4.11.1` is the *skill* version, `scripts/VERSION`
  (`0.1.31`, verified) is the *engine* version; they are not expected to
  match.
- **Finding 4 [L] + Finding 5 [L]:** added H1 `# Impeccable` and a "Further
  reading" index listing the six references absent from the Commands table
  (`component-review.md`, `region-map.md`, `visualize.md`, `mode-operate.md`,
  `mode-persuade.md`, `mode-read.md` — all verified to exist) plus the native
  variants and routing. Did **not** rename `reference/` → `references/`
  (plan §10 prohibits it).
- **Finding 6 [I]:** no change, as recommended.
- Preserved: Modes model, refine-vs-redesign rule, launcher-failure fallback,
  "never repair drift as a side effect" rule, native reference variants.
  `metadata.last-reviewed` set to `2026-11-30`.
- **No binary was downloaded, vendored, or executed** in this batch (D-IMPEC
  pending); `scripts/bin/` still does not exist.

### 1.23 `jetpack-compose-performance` (C) — findings 1–4 (4 no change)

File: `SKILL.md`.

- **Finding 1 [M] (licence, C-jetpack-compose-performance-1):** the dangling
  `license: Complete terms in LICENSE.txt` line was **not** already fixed
  (verified: no diff in this skill at batch start, no `LICENSE.txt` in the
  directory). Removed the line per plan §8.4; no licence file was invented.
  `metadata.last-updated` bumped to `2026-11-30`.
- **Finding 2 [M]:** added Step 0 — determine the project's Compose version
  first from `gradle/libs.versions.toml` (`composeBom`; HariMu `2025.05.00`,
  the Compose 1.8.x line, verified) and gate the advice: `computedStateOf`
  is 1.13+ only (below: `remember { derivedStateOf { ... } }`); keyed
  `SideEffect(keys)` is 1.12+ only (below: key-less `SideEffect` + `remember`ed
  holder). Re-check the gates if the BOM moves.
- **Finding 3 [L]:** added H1 `# Jetpack Compose performance` and an output
  contract for the Exhaustive Scan (per-finding entry: composable/file +
  line, category/rule, prescribing reference, concrete fix or "no fix —
  scope guard applies") with a stop condition.
- **Finding 4 [I]:** no change, as recommended.
- Preserved: mandatory-reference-read discipline, scope guards, Strong
  Skipping analysis.

### 1.24 `kotlin-backend-jpa-entity-mapping` (C) — findings 1–3 (3 no change)

File: `SKILL.md`.

- **Finding 1 [High] + Finding 2 [L]:** Scope box at the top —
  reference-only for HariMu; no Spring backend, no JPA/Hibernate, no
  `jakarta.persistence`/`javax.persistence`/Spring import anywhere
  (re-verified by grep over `.kt`/`.kts`/`.toml`, excluding `.agents/` —
  empty); backend is the TypeScript Worker `backend/ai-gateway` (KV/R2); app
  persistence is Room. Explicitly forbids applying the "never use `data
  class` for entities" rule to Room entities, and points at
  `android-data-persistence` instead. Same one-line boundary added to
  Guardrails ("Spring Data JPA only; not Room"). No backend was invented; no
  HariMu JPA use case was created. Added `metadata.last-reviewed
  "2026-11-30"`.
- **Finding 3 [I]:** no change, as recommended.
- Preserved: all JPA content verbatim for its intended stack.

### 1.25 `kotlin-tooling-immutable-collections-0-5-x-migration` (C) — findings 1–3 (3 no change)

File: `SKILL.md`.

- **Finding 1 [M]:** Scope box — no in-repo use
  (`kotlinx-collections-immutable` in no build file/catalog; re-verified by
  grep — empty); reference-only unless the library is adopted; do not add the
  dependency to make the skill applicable. Fixed Step 1 with a HariMu note:
  no root `README.md` / `CLAUDE.md` / `AGENTS.md`; build is `./gradlew` per
  the two workflow files; versions live in `gradle/libs.versions.toml`.
- **Finding 2 [L]:** took the plan's second option — kept "latest" and added
  a `last-reviewed` date (`2026-11-30` in metadata and in the Step 3 note):
  "latest" is resolved at migration time from the linked Maven Central
  versions page and recorded in the migration commit. No version number was
  pinned, because no known-latest 0.5.x version was verified in this batch
  and a hard-coded number would rot.
- **Finding 3 [I]:** no change, as recommended.
- Preserved: compiler-driven rename loop, rename reference table,
  custom-implementer guidance. Skill name unchanged (grandfathered, plan §10).

### 1.26 `litert-runtime` (C + consolidator) — findings 1–4 (4 no change)

Files: `SKILL.md`, `references/migration.md` (consolidator one-line fix).

- **Finding 1 [M] (incl. C-litert-runtime-1):** the licence line was **not**
  already fixed (verified: no diff at batch start, no `LICENSE.txt` in the
  directory). Removed the dangling `license:` line per plan §8.4. Replaced
  "suggest the `litert-lm` skill" with an explicit statement that no
  `litert-lm` skill exists in the repo and generative `.litertlm` work is out
  of scope for this skill.
- **Finding 2 [M]:** Scope box — no on-device inference in HariMu; no
  `litert` / `play-services-litert` / `org.tensorflow` dependency or import;
  AI is server-side (Workers AI in `backend/ai-gateway`). Nuance recorded
  honestly: the only `.tflite` reference in the app is the filename
  convention in `ModelManager.kt` (`modelFile()` names downloaded files
  `<id>.tflite`) for models that are not distributed yet (`downloadUrls` is
  empty) — that is not a LiteRT consumer. `minSdk 24` prerequisite is
  compatible with the repo's `minSdk 26`. Reference-only unless on-device AI
  is adopted.
- **Finding 3 [L]:** Step 1 now requires a catalog/Play-services availability
  check *before* probing by breaking the build; the build-error fallback
  remains only as the last resort. Same check-first qualifier added to
  migration step 3 (SKILL.md). The same wording in
  `references/migration.md:108` was left by group C (vendored upstream file,
  plan lists only `SKILL.md` for this skill) and **fixed by the consolidator**
  with the bounded one-line qualifier — see §0 item 4.
- **Finding 4 [I]:** no change, as recommended.
- Added H1 `# LiteRT runtime`; `metadata.last-updated` bumped to
  `2026-11-30`. Preserved: single-thread confinement, buffer lifecycle,
  warm-up/close discipline, migration steps.

### 1.27 `play-store-review` (C) — findings D-29–D-34

Files: `SKILL.md`, `README.md`, `.claude-plugin/marketplace.json`,
`rules/7-app-quality-and-vitals.md`, `rules/1-restricted-content.md`.

- **D-29 [M]:** replaced `.claude-plugin/marketplace.json` (which named
  `app-store-review` by `safaiyeh`, Apple App Store) with one naming
  `play-store-review` by `enes-1`, mirroring the sibling `plugin.json`
  (Play, MIT, version 1.0.0). Validated with `python3 -m json.tool`.
- **D-30 [M]:** rewrote `rules/7-app-quality-and-vitals.md` §7.1 from the
  current requirement, verified by web search against the official pages on
  2026-11-30: from **August 31, 2026**, new apps and updates must target
  **API 36 (Android 16)** or higher (Wear/Automotive 35+, TV/XR 34+);
  existing apps must target API 35+ to stay visible to new users on newer OS.
  Checklist now cites the same number (API 36). Dated "Verified 2026-11-30"
  note with the two source URLs, and a HariMu note: `targetSdk = 36`
  (`app/build.gradle.kts:17`) already meets it. The SKILL.md checklist item
  was aligned to API 36.
- **D-31 [M]:** did **not** claim a re-verification that was not performed.
  Added a "Policy as of 2026-11-30" header to
  `rules/1-restricted-content.md` and a dated note under §1.5: the January
  2026 date has passed and enforcement as stated was **not** re-verified
  against current Play policy in this pass — re-verify in Play Console /
  current policy before relying on it. Added `metadata.last-reviewed
  "2026-11-30"` (D-31's scheduling ask).
- **D-32 [M]:** "HariMu scoping — read this first" section: no Play Billing /
  ads / subscriptions / UGC (grep for `billing`/`playcore` in `app/src/main`
  returns nothing — re-verified); §4, §1.2 and the matching checklist items
  are N/A unless those features are added; HariMu's real risks are
  foreground-service types, `SYSTEM_ALERT_WINDOW`, media/recording
  permissions, and AI-generated content. Links `docs/PLAY-CHECKLIST.md` as
  the authoritative HariMu checklist (verified it exists and records
  `targetSdk 36`, `applicationId com.harimu.app`) and
  `release-pipeline/references/play-production-access.md` for the
  production-access requirement.
- **D-33 [L]:** "covers EVERY major policy point" softened in `SKILL.md` to
  "covers the major policy areas listed below" and cross-linked the
  production-access reference; the same overclaim in `README.md`
  ("exhaustively … every point") was softened in the same pass.
- **D-34 [L]:** linked `KULLANIM_KILAVUZU.md` from `README.md` (structure
  table), labelled Turkish and duplicative of the README. The file was kept,
  not deleted (deletion is a scope decision for the owner — §7).
- Preserved: risk-level table, violation examples, Vitals numbers (1.09% /
  0.47%), checklist structure.

### 1.28 `privacy-and-declarations` (C) — findings D-35–D-39

Files: `SKILL.md`, `scripts/scan-sdks.mjs`, `templates/PrivacyInfo.xcprivacy`.

- **D-35 [M]:** Scope box — HariMu is Android-only; §3, §4, §8 (Play/web
  half) apply; §2, §5, §6 are iOS-only and do not apply; §7 applies in its
  Play/IARC half, §9 applies (AI), §10 in its Health Connect half. §2, §5, §6
  headings labelled iOS-only.
- **D-36 [M]:** added `gradle/libs.versions.toml` as the first entry of
  `lockFiles` in `scripts/scan-sdks.mjs`, plus a header comment stating the
  catalog is the HariMu dependency authority, the Flutter/iOS locks do not
  exist here, and the script does not recognise the Retrofit/OkHttp network
  layer (read it manually). Verified: `node --check` passes and a run at the
  repo root now reads the catalog (SDK hits cite
  `gradle/libs.versions.toml`) and lists the real manifest permissions.
- **D-37 [L]:** §1 now cross-links `docs/PLAY-CHECKLIST.md` as the starting
  point for the Play half and notes `store/` does not exist yet and must be
  created when `store/data-safety.csv` is first produced.
- **D-38 [L]:** "DO NOT SHIP AS-IS" header added to
  `templates/PrivacyInfo.xcprivacy` (example email/crash-data entries are not
  the app's answers; replace or delete before real use) and the same warning
  on the §5 template line. Template kept intact and still parses as XML
  (verified with `xml.etree.ElementTree`).
- **D-39 [I]:** added `metadata: version "1.0.0"`, `last-reviewed
  "2026-11-30"` (policy-as-of = the same date).
- **§9 AI grounding (audit note, not a numbered finding):** named
  `backend/ai-gateway` (Cloudflare Workers AI, Replicate as fallback —
  verified in `backend/ai-gateway/src/`) as HariMu's third-party AI processor
  for the consent sheet, policy, and store forms.
- Preserved: inventory-first method, consistency diff-check, AI
  consent-sheet pattern, health-data rule, script's "heuristic" header.

### 1.29 `r8-analyzer` (C) — findings D-40–D-44 (D-44 no change)

Files: `SKILL.md`, `references/FULL_BUILD_CONFIG_ANALYZER.md`,
`references/REPORT_FORMAT.md`,
`references/android/topic/performance/app-optimization/enable-app-optimization.md`.

- **D-40 [M] (§3.4 one-word fix):** the fix was listed as pulled forward into
  Batch 1, but it was **still present when this batch started** (no diff in
  this skill at batch start; grep found `--rerun` at
  `references/FULL_BUILD_CONFIG_ANALYZER.md:73,78`). Fixed here: both
  occurrences changed to `--rerun-tasks`; grep confirms no bare `--rerun`
  remains in the skill.
- **D-41 [M]:** frontmatter now names the actual licence per the plan —
  `license: Apache-2.0 (https://www.apache.org/licenses/LICENSE-2.0)` (Google
  Android-skills origin, as the plan states) — instead of the dangling
  `LICENSE.txt` line. No licence file was created.
- **D-42 [L]:** added to SKILL.md Step 1 (HariMu: AGP 9.1.1, verified in
  `gradle/libs.versions.toml`, so **Path B** is the applicable path; Path A is
  unavailable below AGP 9.3 and the AGP upgrade is out of scope unless the
  owner approves it) and the same qualifier on `references/REPORT_FORMAT.md`
  §1. Also verified the repo already has `isMinifyEnabled` /
  `isShrinkResources` / `proguard-android-optimize.txt` in
  `app/build.gradle.kts` and `app/proguard-rules.pro` exists.
- **D-43 [L]:** stamped the vendored doc with a provenance note (vendored copy
  from the Android skills collection; original retrieval date was **not**
  recorded when vendored — stated honestly rather than invented; re-check the
  live page before relying on versioned claims; last reviewed 2026-11-30).
- **D-44 [I]:** no change, as recommended.
- Added H1 `# R8 analyzer`; `metadata.last-updated` bumped to `2026-11-30`.
  Preserved: path selection, revert-after-analysis discipline, report format,
  `INSPECT-RULES.md`.

### 1.30 `requesting-code-review` (C + consolidator) — findings D-50–D-54 (D-50 decision-independent part + deferred decision, then applied by the consolidator)

File: `SKILL.md`.

- **D-50 [M] — D-PLANS.** Group C's decision-independent part: the worked
  example no longer cites `docs/superpowers/plans/deployment-plan.md` as if
  it existed — it used a labelled placeholder ("use the plan file the work
  actually followed, e.g. `<plan-path>/deployment-plan.md`"). Named the actual
  review trigger in this repo (PR / pre-merge; no `superpowers` workflow
  exists here). **Consolidator (this stage): D-PLANS was decided by group D
  (see §4) — the DEFERRED note is replaced with the decided path and the
  example now points at `.kilo/plans/deployment-plan.md`.** `code-reviewer.md`
  was **not** edited (template is read-only per the plan).
- **D-51 [M]:** dispatch is now "through this environment's subagent
  mechanism (the harness's subagent tool — there is no Claude Code
  `general-purpose` subagent type here)". Note: `code-reviewer.md:8` still
  contains the words "Subagent (general-purpose)" — inside the read-only
  template, intentionally untouched.
- **D-52 [L]:** `git merge-base origin/main HEAD` is now the default in both
  the instruction and the example; `HEAD~1` is fallback only, with the reason
  (breaks on merge commits, squashed history, first commit). The `git log …
  | grep "Task 1"` example is removed.
- **D-53 [L]:** "HariMu review checklist" added — `01-ARSITEKTUR.md` +
  `02-KATALOG-FITUR.md`, CI green (`android-ci.yml` /
  `android-unit-tests.yml` / Harness), ktlint, and **never weaken / skip /
  `@Ignore` / delete tests to get green**.
- **D-54 [I]:** added `metadata: version "1.0.0"`, `last-reviewed
  "2026-11-30"`.
- Preserved: `code-reviewer.md` in full, the Common Rationalizations table,
  the Red Flags list, the review-early/often principle.

### 1.31 `source-driven-development` (D) — D-55, D-56, D-57, D-58

File: `SKILL.md`.

- **D-55 [M] (§3.4 one-liner):** Step 2.5's `See
  ../../references/android-cli-reference.md` (a path that never existed —
  `.agents/` contains only `skills/`) now points at the `android-cli` skill:
  "`android docs [-h] [COMMAND]`, with `fetch`/`search` subcommands".
  Verified the commands are documented there. D-55 was listed as a
  pulled-forward one-liner for Batch 1, but the Stage 4 report records **none
  of those one-liners was executed** — fixed here, not repeated.
- **D-56 [L]:** Step 1's example replaced with HariMu's actual values,
  verified 2026-11-30 against `app/build.gradle.kts` and
  `gradle/libs.versions.toml`: `compileSdk = 36` (Android 16, was 37/"Android
  17"), `targetSdk = 36`, `minSdk = 26`, Compose BOM `2025.05.00` (was
  `2025.01.00`), Room `2.7.0` (unchanged). Labelled with its verification date
  and a "re-check those files before copying" note.
- **D-57 [L]:** Step 4 now opens with a precondition check — `which android`
  first; the CLI was **not** installed in this environment when the
  `android-cli` skill was audited, and that skill documents install. If it is
  not installed, the skill falls back to official release-notes pages and
  plain `developer.android.com` URLs instead of `kb://` citations.
- **D-58 [I]:** Step 1 now reads `gradle/libs.versions.toml` first and lists
  the pinned versions (AGP `9.1.1`, Compose BOM `2025.05.00`, Room `2.7.0`,
  Coil `2.7.0`, Media3 `1.6.1`). **Correction to the audit:** the audit's
  D-58 text names "Room, Hilt, Retrofit, Coil, Media3" as the libraries this
  repo uses. Verified by grep: **this repo uses neither Hilt nor Retrofit**
  (zero matches). DI is a hand-written `AppContainer`
  (`app/src/main/java/com/harimu/app/HariMuApp.kt`). The skill now says so
  explicitly instead of repeating the audit's assumption.

### 1.32 `systematic-debugging` (D) — D-59, D-60, D-61, D-62, D-63

Files: `SKILL.md`, `condition-based-waiting.md`, `defense-in-depth.md`,
`root-cause-tracing.md`, `find-polluter.sh` (mode 644 → 755).

- **D-59 [M]:** Phase 4 step 1's `superpowers:test-driven-development` → the
  in-repo `android-testing` skill (failing-test-first work for
  JUnit/Robolectric/Compose). Step 3's
  `superpowers:verification-before-completion` → an inlined verification rule
  (re-run the failing test plus the neighbouring suite; confirm the original
  reproduction no longer triggers; do not claim success on a single green
  run). No `superpowers:` reference remains in the skill (verified by grep).
- **D-60 [M]:** "Kotlin/Gradle adaptation (this repo)" section:
  `find-polluter.sh` is marked **Node-only** in its own header (it runs `npm
  test` against `src/**/*.test.ts`) with the Gradle bisection equivalent
  (`./gradlew testDebugUnitTest --tests '<fully-qualified TestClass>'`, the
  task CI uses per `.github/workflows/android-unit-tests.yml`);
  condition-based waiting maps to the repo's own `waitUntilNodes` helper
  (used across `app/src/test`); provenance of all three technique files is
  stated. The script was made executable (`chmod +x`, mode 100755) per plan
  §8.4 and syntax-checked with `bash -n` (OK). A Gradle port of the script is
  **not** done — recorded as future work in the skill, not silently dropped
  (§7). Note: the plan entry's findings list omits D-60, but the plan's own
  coverage table counts it (M2) and its Dependencies line names "D-59/D-60
  provenance port" as the P2 work, so it is in scope.
- **D-61 [L]:** Red Flags "(see Phase 4.5)" → "(see Phase 4, step 5)".
- **D-62 [L]:** the "1847 tests passed" / "60% → 100% pass rate" claims in
  `condition-based-waiting.md`, `root-cause-tracing.md`, and
  `defense-in-depth.md` are now labelled as the Lace codebase, debugging
  session 2025-10-03, "illustrative, not HariMu results".
  (`condition-based-waiting-example.ts` already carried that provenance at
  line 2; untouched.)
- **D-63 [I]:** "Proportionality" note after "When to Use": trivial/obvious
  fixes get Phase 1-lite (reproduce + check the diff + fix + verify); if that
  does not explain it, run the full process. The Iron Law and the four phases
  are preserved verbatim.
- **Division of labour (ADB-2 counterpart, this side):** "This skill is the
  debugging **discipline** (find root cause first, then fix, then verify).
  Android-specific diagnostics — logcat, Android Studio tooling, platform
  failure modes — live in the `android-debugging` skill; use that skill for
  the Android layer and this skill for the method." (This is the line group A
  flagged as missing — it was written by group D in parallel; the pair is
  now complete on both sides.)
- **Link verification (task brief):** `investigation-mode` (P0, Stage 4) links
  to `../systematic-debugging/root-cause-tracing.md`
  (`investigation-mode/SKILL.md:52`); the file exists and the skill documents
  it in Phase 1 step 5 and in "Supporting Techniques". Link target is stable;
  no change needed.

### 1.33 `ui-visual-composition` (D) — D-64, D-66, D-67 (D-65 verified already-satisfied)

Files: `SKILL.md`, `references/decision-prompts.md`.

- **D-64 [M]:** "In this repo: Jetpack Compose / Material 3" mapping table at
  the end of "Frontend implementation guidance": semantic HTML → Compose
  semantics; CSS/theme tokens → `MaterialTheme` tokens and this app's
  `HariMuThemeTokens` / `HariMuColors` (`core/design/Tokens.kt`, verified to
  exist); container queries/breakpoints → window-size classes and adaptive
  layouts; real buttons/links → `Button`/`TextButton`/real navigation
  destinations (never a clickable `Box`/`Text` without semantics); focus
  outlines → `Modifier.focusable()`; reduced-motion media queries → no system
  setting exposed to Compose, keep motion subtle and never meaning-carrying;
  images → Coil `AsyncImage` (Coil 2.7.0 in the version catalog). Design
  principles untouched.
- **D-65 [L]: verified already-satisfied — no edit.** The quoted bullet sits
  *inside* the "Common mistakes" list, before the "See
  [references/anti-patterns.md]…" line (`SKILL.md:253-254`). The defect as
  described (bullet *after* the "See" line) does not exist in this file at
  HEAD.
- **D-66 [L]:** `references/decision-prompts.md` ("How to use these prompts"):
  "If no `question` tool exists in your environment, ask in plain text with
  the recommended default stated — do not emit a `question({...})` call the
  environment cannot run." (SKILL.md already hedged with "or equivalent when
  available"; unchanged.)
- **D-67 [I]:** "Choosing between the design skills" block added — see §2.

### 1.34 `ux-usability-foundations` (D) — D-68, D-69, D-70, D-71

Files: `SKILL.md`, `references/decision-prompts.md`.

- **D-68 [M]:** "In this repo: Jetpack Compose" mapping table:
  `<button>`/`<a>` → `Button`/`IconButton` with `Role.Button` semantics and
  real Navigation Compose destinations; `aria-expanded`/`aria-selected`/
  `aria-invalid` → `stateDescription`, `selected`, `TextField(isError =
  true)`; `aria-describedby`/live regions → `semantics(mergeDescendants =
  true)` grouping + `liveRegion` semantics; fieldsets/legends →
  merged-descendants groups; focus order → layout order by default,
  `FocusRequester`/`focusProperties` only when task order differs; dialog
  focus trap → Compose `Dialog` (traps by default; verify restore); touch
  targets → 48dp minimum. Plus a pointer to `android-accessibility` for the
  Android implementation half.
- **D-69 [L]:** "- Ignoring empty, loading, offline, validation, permission,
  and edge states." moved from after the "See … anti-pattern list." line into
  the list above it.
- **D-70 [L]:** same `question()` fallback line as D-66, added at the top of
  `references/decision-prompts.md`.
- **D-71 [I]:** "Choosing between the design skills" block added — see §2.

### 1.35 `ux-writing-content-design` (D) — D-72, D-73, D-74, D-75

Files: `SKILL.md`, `references/decision-prompts.md`.

- **D-72 [M]:** "In this repo: Android string resources and Compose" mapping
  table: `<label>` → persistent visible labels (`TextField` `label`);
  `aria-describedby` → merged-descendants semantics grouping; `aria-invalid`
  → `isError = true` plus the error in words; `role="alert"`/live regions →
  `liveRegion` semantics (`LiveRegionMode.Assertive` for urgent status);
  content tokens/string IDs → string resources in
  `app/src/main/res/values/strings.xml` (+ `values-en/`, both verified to
  exist) read with `stringResource(R.string...)`, never hard-coded copy in
  composables; quantity strings → `<plurals>` + `pluralStringResource()`;
  translator comments → `translatable`/`xliff:g` and `<!-- -->` comments.
- **D-73 [L]:** "- Delivering copy without states, constraints, or
  implementation context." moved from after the "See …" line into the list.
- **D-74 [L]:** same `question()` fallback line as D-66, added at the top of
  `references/decision-prompts.md`.
- **D-75 [I]:** added `metadata.version: "0.1.0"` (the repo's most common
  versioned-skill value). Entrypoint **not** split — the audit says it earns
  its 409 lines.

### 1.36 `workers-best-practices` (D) — D-76, D-77, D-78, D-79 (D-80 no-change)

Files: `SKILL.md`, `references/configuration.md`,
`references/runtime-patterns.md`, `references/platform-apis.md` (one heading).

- **D-76 [L] (§3.4 one-character fix):**
  `references/platform-apis.md#binding-access--the-most-common-error` →
  `#binding-access-the-most-common-error`. **Caveat, applied and recorded:**
  the anchor alone does not resolve under every slug rule, because the cause
  is the em dash in the heading (`### Binding access — the most common
  error`): GitHub's slugger drops the em dash without collapsing, yielding
  the double-hyphen form, while the audit's resolver maps em dash → single
  hyphen. So the heading itself was changed, em dash → colon: `### Binding
  access: the most common error` (`references/platform-apis.md:25`). The
  approved single-hyphen anchor now resolves under **both** slug rules
  (verified, §5; consolidation re-verified, 0 link errors). If the
  consolidator prefers the em-dash heading, the link must go back to
  double-hyphen for GitHub rendering — the two cannot both stay as the plan
  printed them.
- **D-77 [L]:** `references/configuration.md` "Use wrangler.jsonc for config"
  is now scoped to **new** projects, with an explicit exemption:
  `backend/ai-gateway/wrangler.toml` stays TOML unless a migration is
  deliberately decided.
- **D-78 [L]:** Scope section now routes CLI commands to the `wrangler` skill
  only; the `cf-cli` alternative is dropped, with an explicit "(not installed
  in this repo — verified 2026-11-30, `ls .agents/skills`)" note so the next
  reader does not re-add it.
- **D-79 [I]:** `references/runtime-patterns.md` "Use Zod 4.5.0 or later" is
  date-stamped "(Version floor pinned 2026-11-30 — re-verify against the
  current Zod release before relying on it; the floor ages.)". The version
  itself was **not** re-verified (audit: currency unverified) — the stamp
  records that, it does not claim currency.
- **D-80 [I]:** no change, by design — the four `skill-feedback.md` files
  differ per skill correctly; not deduplicated.
- **Cloudflare/workers selection pointer (Order §5.1):** one line in the
  Scope section — see §3.

### 1.37 `workers-development` (D) — D-81, D-82 (D-83 no-change)

File: `SKILL.md`.

- **D-81 [M]:** description reordered to lead with `wrangler dev (this
  repo's gateway)`; the "Run locally" table row now gives `wrangler dev` for
  `backend/ai-gateway` (`npm run dev`, verified in
  `backend/ai-gateway/package.json:8`) first, `cf dev` second as the
  alternative for `cf` projects. Scope note that the gateway is
  Wrangler-managed (`wrangler.toml`) so Wrangler is the first path *here*.
  The Cloudflare MCP line is scoped: "connected in your environment (bundled
  with the Cloudflare Vite plugin — not connected in this repo)".
- **D-82 [L]:** "Verify before you finish" 3-step check added (dev server up
  → trace captured → binding state as expected, local vs `remote: true`).
  The skill stays retrieval-first; no new workflow invented.
- **D-83 [I]:** no change — the `cloudflare` observability reference
  resolves, as the audit verified.
- **Cloudflare/workers selection pointer (Order §5.1):** one line under the
  heading — see §3.

### 1.38 `workers-profiling` (D) — D-84, D-85, D-86

File: `SKILL.md`.

- **D-84 [M]:** the fallback is no longer "prompt the user to install `cf`".
  It now points at the Workers dashboard profiling flow described in the
  linked production profiling guide, with an explicit note that this repo's
  gateway is Wrangler-managed and `cf` is not installed here. No dashboard
  click-path is invented — the guide is the authority for the current flow.
- **D-85 [L]:** "Inspect the evidence" now opens with a verification line:
  confirm the profile's version/timestamp matches the deployed version from
  step 2, is not empty, and has symbols; a stale/empty/symbol-less profile is
  not evidence — re-capture before optimising.
- **D-86 [I]:** HariMu note added — the Worker is `harimu-ai-gateway`
  (`backend/ai-gateway/wrangler.toml`, `name` verified); confirm the deployed
  version in the Cloudflare dashboard (Workers & Pages →
  `harimu-ai-gateway`) before profiling, and profile that version, not the
  branch. No account name is recorded (none is stated anywhere verifiable
  in-repo).
- **Cloudflare/workers selection pointer (Order §5.1):** one line under the
  heading — see §3.

### 1.39 `writing-plans` (D) — D-97, D-98, D-99, D-100 (+ D-PLANS decision)

File: `SKILL.md`.

- **D-97 [M]:** all three `superpowers:*` references removed. Worktree
  context → plain `git worktree add <path> <branch>`. Plan header "REQUIRED
  SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or
  superpowers:executing-plans" → "Implement this plan task-by-task, with a
  fresh reviewer per task (see Execution Handoff)." Handoff "REQUIRED
  SUB-SKILL" lines → plain-language execution options. No `superpowers:`
  reference remains (verified by grep).
- **D-98 [M]:** see the D-PLANS decision in §4 for the path. Added a
  Kotlin/Gradle Task Structure example alongside the Python one: files under
  `app/src/main/java/com/harimu/app/<area>/…` and
  `app/src/test/java/com/harimu/app/<Test>.kt`, test run `./gradlew
  testDebugUnitTest --tests 'com.harimu.app.<Test>'` (the task CI uses),
  commit step included. The Python example is kept (generic shape), with an
  explicit "use this shape for HariMu tasks, not the Python shape above".
- **D-99 [L]:** generalised. The "Native" option no longer claims "the way
  this harness runs work" or "Runs well with a mid-tier session model, since
  the plan carries the design" — both model-tier/harness claims are removed.
  The choice is now "review the plan, then choose how it is executed", with
  the two approaches described without model claims.
- **D-100 [I]:** added `metadata.version: "0.1.0"`. The "Announce at start"
  transparency rule is kept.
- **Boundary/pointer to `requesting-code-review`:** Task Right-Sizing now
  states the reviewer's gate is the `requesting-code-review` skill — "the
  plan is the review input it expects, so each task's Files/Interfaces/test
  steps must be complete enough to review on their own." The reciprocal
  pointer lives in group C's skill (§1.30).

## 2. Boundary pass summary (both sides)

Order §5.1 required boundary statements for the overlap clusters, both skills
in the same edit window so the statements agree. Status after consolidation
(includes the consolidator's reciprocal lines from §0):

| Cluster | Pair | Side 1 | Side 2 | Status |
|---|---|---|---|---|
| Accessibility | `accessibility-inclusive-design` ↔ `android-accessibility` | Written by group A (§1.1): platform-agnostic critique vs Android/Compose implementation; `antislop-human` = contrast depth | **Added by consolidator** (§0.1): this skill = implementation; `accessibility-inclusive-design` = critique; `antislop-human` = contrast depth | **Complete both sides** |
| Accessibility | `antislop-human` ↔ `android-accessibility` / `accessibility-inclusive-design` | Written by group A (§1.10): Android work → `android-accessibility`; critique → `accessibility-inclusive-design`; this skill keeps contrast checker + human-side patterns | Same lines as the row above (the `android-accessibility` side names `antislop-human`; the AID side names `antislop-human`) | **Complete both sides** |
| Benchmark | `android-benchmark-comparison` ↔ `android-profiler` / `android-performance-observability` | Written by group A (§1.2): method vs trace execution vs measurement strategy; agrees with APO's Stage 5 line | **Added by consolidator** to `android-profiler` (§0.1): trace execution/analysis vs comparison method vs measurement strategy; D-BENCH noted undecided | **Complete both sides** (APO's side was Stage 5) |
| Android-permissions | `android-permissions-activity-results` ↔ `android-permissions-security` | Both written by group A in the same pass (§1.4, §1.5): request flow vs audit/hardening; wording agrees | Same pass | **Complete both sides** |
| Android-security | `android-permissions-security` ↔ `android-intent-security` | Written by group A (§1.5): intent handling vs audit/hardening; duplication stated honestly; D-APS deferred | **Added by consolidator** to `android-intent-security` (§0.1): same division; D-APS noted undecided; neither copy deleted | **Complete both sides** |
| Debugging | `android-debugging` ↔ `systematic-debugging` | Written by group A (§1.3): Android-specifics vs discipline | Written by group D (§1.32): discipline vs Android layer | **Complete both sides** (group A's "missing" flag predated group D's edit) |
| Compose | `compose-ui-testing-patterns` ↔ `android-testing` / `jetpack-compose-performance` / `compose-multiplatform-patterns` | Written by group B (§1.16) in this skill only | Counterpart sides already stated in Stage 5 (`compose-multiplatform-patterns` KMP-only/future-use); no missing counterpart remains | **Complete** |
| UX / design | `ui-visual-composition` ↔ `ux-usability-foundations` ↔ `ux-writing-content-design` (+ `mobile-design` pointed at) | Identical shared "Choosing between the design skills" block in all three, written by group D (§1.33–§1.35), with pairwise agreement lines on both sides of each pair | `mobile-design` (no-change skill) and `android-accessibility` are only *pointed at*, not edited — correct, they are out of this batch | **Complete both sides** (for the three edited skills) |
| Design-core | `design-intelligence` ↔ `design-system` ↔ `design-workflow` | P1 skills, Stage 5 — not this batch | — | Out of scope (Stage 5) |
| Compose family | `compose-multiplatform-patterns` remainder ↔ compose family (after D-KMP) | P1, Stage 5 — not this batch | — | Out of scope (Stage 5) |
| Plans/review | `writing-plans` ↔ `requesting-code-review` | Written by group D (§1.39): plan is the review input `requesting-code-review` expects | Written by group C (§1.30) + consolidator D-PLANS application | **Complete both sides** |
| Media3 | 4 media3 skills — shared workflow/verification spine | P0 skills, Stage 4 — the spine decision itself was **not** taken in any batch | — | **Open decision for Stage 8** (see §4) |
| Security cluster | `android-security-best-practices` ↔ `android-permissions-security` / `android-intent-security` | No boundary written in either direction — the plan assigns no boundary pair for this skill in this batch | — | **Open** (§7): belongs to a security-cluster consolidation |

## 3. Cloudflare index + router summary

### 3.1 Router section (`cloudflare`, P1 skill, one section only — group B)

Added to `.agents/skills/cloudflare/SKILL.md` after "Choose the CLI": **"Which
of the 12 Cloudflare/workers skills?"** It names **all 12** skills that exist
in the repo (verified 2026-11-30, `ls .agents/skills`): `cloudflare`,
`cloudflare-deploy`, `cloudflare-security-hardening`, `cloudflare-worker-dev`,
`cloudflare-workers-ai`, `durable-objects`, `gateway-workers`,
`workers-best-practices`, `workers-development`, `workers-profiling`,
`wrangler`, `wrangler-coder`. The rule follows Taxonomy CAT-12's selection
rule with one addition: the taxonomy folds Durable Objects into the
`cloudflare-worker-dev` row and never names `durable-objects` as a separate
row, so the router adds an explicit "stateful per-entity coordination →
`durable-objects`" row — otherwise the rule would name only 11. The
`wrangler-coder` row carries no deprecation qualifier: its deprecated
`wrangler init` first step was already fixed in Stage 4 (verified in the
file). No other part of the `cloudflare` skill was touched by group B (its P1
work stays with Batch 2; the diff vs HEAD also contains Batch 2's table edits,
which are not this batch's).

### 3.2 Selection pointers — now complete (11/11)

One line in each of the 11 non-router skills, pointing back at the router
section. Present after consolidation (verified by grep, §5):

| Skill | Pointer added by | Wording |
|---|---|---|
| `cloudflare-deploy` | Group B | Linked blockquote ("Which Cloudflare skill? …") |
| `cloudflare-workers-ai` | Group B | Linked blockquote |
| `durable-objects` | Group B | Linked blockquote |
| `gateway-workers` | Group B | Linked blockquote |
| `workers-best-practices` | Group D | Plain line ("Choosing between the Cloudflare/workers skills: start with the `cloudflare` skill …") |
| `workers-development` | Group D | Plain line |
| `workers-profiling` | Group D | Plain line |
| `cloudflare-security-hardening` | **Consolidator** | Linked blockquote (group B wording) |
| `cloudflare-worker-dev` | **Consolidator** | Linked blockquote (group B wording) |
| `wrangler` | **Consolidator** | Linked blockquote (group B wording) |
| `wrangler-coder` | **Consolidator** | Linked blockquote (group B wording) |

The router's statement that each of the other 11 skills carries a one-line
pointer back to it is now true. (Group B reported 7 still missing; group D
had already added 3 of the 7 in parallel, so the consolidator added the
remaining 4.) The two wordings both point at the same router section; see §0
for the harmonisation note. The `cloudflare-worker-dev` file also contains a
pre-existing line 545 mentioning `cloudflare` as a router in a references
list — that is not the selection pointer and was not counted as one.

### 3.3 Cloudflare reference-dump index (`cloudflare-deploy`)

**Created:** `.agents/skills/cloudflare-deploy/references/INDEX.md` (495 lines).

**Coverage: 307 reference files in 60 product directories** — every `.md`
file under `cloudflare-deploy/references/` is listed with a one-line
description. (Count note: the task brief says "436 .md files". The actual
counts are 307 in `cloudflare-deploy/references/` + 129 in
`cloudflare/references/` = **436 reference files across the two dumps**; this
index covers the `cloudflare-deploy` 307. The `cloudflare` 129-file dump is a
different skill's scope and is not indexed here.)

**Method (no contents invented):** generated structurally by script from the
files themselves — each description is the file's own first substantive
paragraph after its H1, falling back to the H1 text where a file has no prose
paragraph (10 files have no H1; their first H2 is used). Inline Markdown links
inside descriptions were reduced to their label text, because transplanted
relative links would resolve against the wrong directory. The generator
asserted every description is verbatim present in its source file
(whitespace-normalised, link-markup-stripped) and failed loudly on any
mismatch; two extraction edge cases were fixed during generation (code-fence
content, bold-label fragments, lead-in lines ending in ":"). The index header
states the method, the date (2026-11-30), and that lines go stale if files
change. The retrieval rule is stated in the index and repeated in SKILL.md:
README first, then only the file matching the task; never load a whole product
directory (307 files / ~46k lines).

**Spot verification (manual, 6 entries, group B):**
`workers-ai/api.md`, `queues/patterns.md`, `tunnel/networking.md`,
`zaraz/IMPLEMENTATION_SUMMARY.md`, `d1/configuration.md`, `stream/api-live.md`
— each index line checked against its source file; all accurate (one weak
lead-in description was fixed by the generator patch and re-verified).

**Link verification:** every link in the index was script-checked — **307/307
resolve** (consolidation re-ran the full check, §5).

## 4. Decisions

### 4.1 Applied

| ID | Outcome |
|---|---|
| **D-PLANS** — save path for plans (`requesting-code-review` + `writing-plans`) | **APPLIED in Stage 6 (group D lead for `writing-plans`, consolidator applied the counterpart). Decision: plans save to the existing `.kilo/plans/` location — `.kilo/plans/YYYY-MM-DD-<feature-name>.md`. `docs/superpowers/plans/` is deliberately NOT created.** Evidence: `.kilo/plans/` exists in-repo, is tracked in git (not ignored), and already holds a real committed implementation plan, `1795717693925-p6-video-forge-editor-redesign.md` (committed 2026-11-29, commit `8673189c`). It is the repo's only existing plans location. The other option in plan §9 — create `docs/superpowers/plans/` — is an adoption artefact: plan §0.4 allows it only if a Stage 5/6 decision explicitly authorises it **and the owner approves**. No owner approval is available to this batch, and creating an empty directory (git does not track empty dirs) would leave the same dangling-path defect D-98 complains about. The skill keeps the "(User preferences for plan location override this default)" line, and now states the old default does not exist and must not be used. The filename pattern stays the skill's own `YYYY-MM-DD-<feature-name>.md` (the existing file's epoch-based name is Kilo's convention, not the skill's; the *directory* is what is adopted, not the filename pattern). Applied to both skills: `writing-plans` (group D) and `requesting-code-review` (consolidator — DEFERRED note replaced, example now points at `.kilo/plans/deployment-plan.md`). |
| **D-HONO** (already decided Stage 5) | Applied in this stage to `cloudflare-workers-ai`: Worker-native rewrite, Hono removed throughout (§1.13). |
| **D-60** — `find-polluter.sh`: port vs mark Node-only | **APPLIED as "mark Node-only"** (group D). The audit and the plan offer two equal options. Marking Node-only was chosen because a Gradle port would be new, untested bisection logic (a wrong port is worse than an honestly-labelled Node script), while the skill now documents the Gradle equivalent one-liner. The port remains recorded as future work in the skill, not as a silent omission. The script is executable and syntax-checked. |
| **Licence lines (plan §8.4)** | `jetpack-compose-performance` and `litert-runtime` — dangling `license: Complete terms in LICENSE.txt` line dropped (no file invented). `r8-analyzer` — frontmatter now names `Apache-2.0` with URL, as the plan states for that skill. `anr-audit-and-fix` — licence line dropped (§3.4 one-liner). |
| **Impeccable versions (finding 3)** | Skill version vs engine version distinguished as documented in §1.22; no version number was changed. |
| **Immutable-collections "latest" (finding 2)** | Plan's second option applied — keep "latest", add `last-reviewed` date; no version pinned. |
| **Play-store Age Signals (D-31)** | No enforcement claim made; dated non-verification note added instead of a fabricated re-verification. |
| **`cloudflare-workers-ai` finding 5** | Freshness note added instead of a re-verification that was not performed. |
| **`google-mobile-ads-validate` finding 2** | Dated snapshot note + re-check step added; the ID list itself was not re-fetched. |
| **D-65** (`ui-visual-composition` orphan bullet) | **Verified already-satisfied, no edit** — the defect as described does not exist in the file at HEAD (§1.33). |
| **`durable-objects` `rules.md`** | **No change on re-read, with reason** — the file is a distinct 9-row task→docs retrieval table, not a restatement of SKILL.md's 5-row table; folding would lose routing (§1.17). |
| **`compose-component-design` `composition-contracts.md`** | **Dropped, not retargeted** — no matching target exists in `jetpack-compose-performance` (verified); a dated note in the file says so (§1.15). |
| **`compose-ui-testing-patterns` focus content** | **Inlined instead of retargeted** — the audit's fallback option; `jetpack-compose-performance` has no focus-navigation content (verified) (§1.16). |

### 4.2 DEFERRED — owner questions (exact wording)

| ID | Question for the owner | Decision-independent part done |
|---|---|---|
| **D-BENCH** (`android-benchmark-comparison`) | *Should `android-benchmark-comparison` survive as a standalone method note, or fold into `android-profiler`?* The plan (§9) states no default, and no batch-lead default was found in the Stage 4/5 reports, so no outcome was invented. Evidence recorded in the skill itself: for keeping standalone — its experimental discipline is specific to *comparing* configurations, not to recording/analysing a single trace, and `android-performance-observability` already routes the A/B comparison job to this skill; for folding — it has no executable content of its own and no HariMu wiring. | Scope label, runnable spine, boundary lines agreeing with APO's existing line. No merge made. |
| **D-APS** (`android-permissions-security` ↔ `android-intent-security`) | *Which skill owns the near-duplicate `SecureBoundService` / Binder caller-verification material — `android-permissions-security` (§4–§5: `CallerVerifier` + method-level `enforceCallingPermission`) or `android-intent-security` (§7: intent-side caller signature verification)?* The plan (§9) states no outcome. Decided outcome, once taken, is: one skill owns it, the other links — no merge proposed. | Boundary statements in both skills (the `android-intent-security` side added by the consolidator), both copies kept, duplication stated honestly. No merge made, nothing silently deleted. |
| **D-IMPEC** (`impeccable` download-and-execute, finding 1) | *Is the first-run download-and-execute of the `impeccable` engine binary (SHA-256-verified against `scripts/engine-checksums.txt`, engine 0.1.31) approved, or must the engine be vendored/pinned offline before any agent runs `impeccable context`?* | Checksum verification documented in the skill; Step 1 gated on an already-present-and-verified engine until decided. The skill also records the two un-hashed paths (sibling binary, `$IMPECCABLE_BIN`) so the decision is informed. No binary was downloaded, vendored, or executed. |
| **`durable-objects` finding 2** — `skill-feedback.md` byte-identical to `gateway-workers/references/skill-feedback.md` | *Where should the shared feedback template live?* Extracting it to one shared location needs a Stage 2/coordinator decision (a shared path is unowned; extracting unilaterally would break the other skill's link or invent a convention). | Both copies stay linked and correct. |

### 4.3 Open decision for Stage 8 (no outcome exists — not invented)

| ID | Options | Notes |
|---|---|---|
| **Media3 workflow/verification spine** (Order §5.1) | (a) Keep the four media3 checklists separate; (b) add a shared workflow/verification spine; (c) record why not. | The plan states no outcome for the spine. No media3 skill is in Batch 3 (all four are P0, Stage 4). Group D explicitly declined to decide it ("not this batch's decision … belongs to the media3-owning group / consolidator"). This consolidation likewise does not decide it and does not invent an adoption. It is recorded here as an open decision for Stage 8, with the options as the Order states them. |

## 5. Validation

### 5.1 Consolidation re-run (run by the consolidator, 2026-11-30, `/tmp/validate_stage6.py`)

- **All 39 P2 skills appear in this report** (§1.1–§1.39) — verified against
  plan §4 / Order §5.3 list: 39/39.
- **Frontmatter:** YAML-parsed all 39 edited `SKILL.md` files — **39/39
  pass** (`name` == directory name, `description` present, 0 errors).
- **Local links:** every Markdown link and backtick `../<skill>/SKILL.md`
  reference in the 39 edited `SKILL.md` files was resolved against the
  filesystem, including same-file and cross-file anchors under GitHub slugging
  — **265 links checked, 0 errors**. (One apparent failure during the run,
  `#rate-limits--pricing` in `cloudflare-workers-ai`, was a checker bug: the
  script collapsed double hyphens; GitHub's slugger keeps one hyphen per
  space, so the anchor is correct. The script was fixed and re-run to 0.)
- **Cloudflare index:** every link in
  `cloudflare-deploy/references/INDEX.md` resolved — **307/307** (full check,
  not a spot check).
- **Total consolidation link check: 572 links, 0 errors.**
- **§3.4 one-liner sweep:** grep over all skill directories for the residual
  defect patterns — bare `` `antislop.md` `` cross-skill links (only
  self-mentions inside `antislop/SKILL.md` itself remain),
  `compose-performance` skill links, `compose-focus-navigation`,
  `cloudflare-one` skill link, `cloudflare-worker-base`, bare `--rerun` in
  `r8-analyzer`, `references/android-cli-reference.md` dead refs,
  `LICENSE.txt` in any of the 39 P2 skills — **zero hits remain**.
- **Cloudflare pointers:** all 11 non-router skills carry the pointer (§3.2,
  verified by grep); the router section exists in `cloudflare/SKILL.md`
  (`## Which of the 12 Cloudflare/workers skills?`, :20).
- **D-PLANS application:** `requesting-code-review` no longer cites
  `docs/superpowers/plans/…` as an existing path (remaining mentions are the
  deliberate "do not write plans there" notes); `writing-plans` and
  `requesting-code-review` agree on `.kilo/plans/`.
- **D-76 anchor:** `workers-best-practices` link
  `references/platform-apis.md#binding-access-the-most-common-error`
  resolves (heading is now `### Binding access: the most common error`).
- **Diff scope:** `git status` over the 39 P2 skill directories shows **83
  files** (82 modified + the new `INDEX.md`), matching the groups' claimed
  totals (A 22 + B 21 modified + 1 created + C 20 + D 19). The full
  `.agents/skills` diff is 165 files — the other 82 are Stage 4/5 work, not
  Stage 6. Files outside `.agents/skills/**` and `Docs/AgentSkills/` in the
  working tree are concurrent CI work / Stage 4–5 items (see §0 and §8), not
  Stage 6. Stage 6's only files outside the 39 P2 directories are the 7
  plan-assigned edits (3 P0 boundary lines, 4 Cloudflare pointers) and this
  report + `CHANGELOG.md`.

### 5.2 Group validation summaries (as reported by the groups; not re-run wholesale)

- **Group A:** complete `git diff` reviewed (22 files, +367/−397); local links
  + backtick skill refs in all 18 edited `.md` files — all resolve; every
  skill name in a boundary/handoff line checked to exist (14/14);
  dead-reference sweep (`eval_triggers`, `examples/orbittasks`,
  `android-testing-ui`, `android-modernization-upgrade`,
  `android-ci-cd-release-playstore`, `` `antislop.md` ``, `question({`) —
  zero hits remain; frontmatter YAML-parsed for all 10 edited `SKILL.md` +
  both edited `agents/openai.yaml`; both rewritten `run_examples.sh`
  executed (exit 0); `contrast-check.py` output matches the audit's verified
  values (`4.48:1`, normal FAIL, large PASS).
- **Group B:** 451 local links checked across all 22 touched files (SKILL.md,
  references, templates, README, INDEX.md), **0 errors** — including all 307
  index links and the router anchors (an earlier run caught 24 broken links
  from transplanted inline links; fixed and re-run to 0); frontmatter YAML
  parse for all 11 touched SKILL.md files, 0 errors; all 5 rewritten `.ts`
  templates pass `node --check`; route-count check 48 → 48 `if (method …)`
  branches; grep confirms no `from 'hono'`, `new Hono`, `c.env.`, `c.req.`,
  `c.json(`, or `export default app` remains in the templates.
- **Group C:** complete `git diff` reviewed (20 files, +153/−54); frontmatter
  YAML-parsed for all 10 `SKILL.md` (name == directory, description present,
  all 10 now have an H1, version/last-reviewed present); local links in all
  16 changed `.md` files — zero broken links; `verify-links.sh` — `bash -n`
  passes, no-arg invocation prints usage, exit 2, now executable;
  `scan-sdks.mjs` — `node --check` passes, run at repo root reads
  `gradle/libs.versions.toml`; `PrivacyInfo.xcprivacy` still parses as XML;
  `marketplace.json` parses (`json.tool`); no bare `--rerun` remains in
  `r8-analyzer`.
- **Group D:** complete `git diff` reviewed (19 files, +212/−36); local links
  + anchors in all 9 skills' edited `.md` files — **65 links, PASS under
  both GitHub-style and audit-style slug rules**; frontmatter YAML-parse for
  all 9 `SKILL.md` (name == directory, description present); every
  `` `x` skill `` mention resolves to an installed skill directory except
  `cf-cli`, mentioned once and explicitly labelled **not installed**;
  `investigation-mode/SKILL.md:52` → `root-cause-tracing.md` resolves;
  `find-polluter.sh` executable and passes `bash -n`; code-fence balance in
  the edited `writing-plans/SKILL.md` verified.

## 6. Checks not run and why

- **No Gradle/CI run** (all four groups + consolidation): skill docs only —
  nothing to compile. No test suite exists for skills.
- **No repo skill-check suite run:** none exists — no validation script, CI
  job, or loader was found in the repo (same finding as Stages 4–5). The
  Metadata Guide §6 checks were therefore run by hand / by script as above;
  nothing was skipped that exists. (Per plan §10, introducing a
  loader/validator is a Stage 9/11 decision, not a remediation item.)
- **No live-browser verification of the two Cloudflare docs URLs cited by
  group B** (the AI Gateway binding-methods page was verified via web search
  results quoting its contents; the Cloudflare One docs URL is the one the
  `cloudflare` router already uses).
- **No re-verification of live external numbers** that the groups explicitly
  labelled as not re-verified: Cloudflare model tables / rate limits / neuron
  prices (2025-10-21 snapshot), Google SKAdNetwork ID set, Zod 4.5.0 floor,
  Play Age Signals enforcement (D-31). Each is dated in the skill with a
  re-check instruction instead of a fabricated re-verification.
- **Group scripts not preserved:** the generator/transformer/validator scripts
  used by the groups live in `/tmp` (`gen_cf_index.py`, `hono_to_plain.py`,
  `validate_b.py`, `/tmp/aid_question_convert.py`, `/tmp/validate_stage6.py`)
  and will not persist; their methods are described in §1.13/§3.3/§5 so the
  work can be reproduced.

## 7. Remaining P2 gaps

| Item | Status | Next owner |
|---|---|---|
| D-BENCH, D-APS, D-IMPEC | **Deferred — owner decision needed** (§4.2) | Owner |
| Media3 workflow/verification spine | **Open decision for Stage 8** (§4.3) | Stage 8 / media3-owning group |
| `durable-objects` `skill-feedback.md` dedup | **Deferred** — shared location needs a coordinator decision | Coordinator / Stage 8 |
| `android-security-best-practices` ↔ `android-permissions-security` / `android-intent-security` boundary | **Not written** — no plan-assigned pair; needs a security-cluster consolidation | Future stage |
| `antislop-human` `contrast-mcp.py` | Unregistered script left in place (no deletion proposed); remove or register only on an owner decision | Owner |
| `anr-audit-and-fix` finding 6 (Sync Barrier Leak) | Mechanism unverified against AOSP; re-verify in Stage 8 | Stage 8 |
| `durable-objects` finding 3 | External-link verification is Stage 8 work | Stage 8 |
| `cloudflare-deploy` finding 5 | Overlap with the `cloudflare` stub library — Stage 3 flag, not a Stage 6 edit | Stage 8 / taxonomy revision |
| `find-polluter.sh` Gradle port (D-60 option) | Deferred, recorded as future work in the skill; Node-only marking is the applied option | Future work |
| `KULLANIM_KILAVUZU.md` (D-34) | Linked, not deleted — deleting a Turkish doc is a scope decision for the owner | Owner |
| `impeccable` engine binary | Not downloaded/vendored/executed (D-IMPEC pending); `scripts/bin/` still does not exist | Owner (D-IMPEC) |
| Cloudflare pointer wording | Two wordings in use (group B linked blockquote vs group D plain line); harmonise into one wording if desired | Trivial follow-up |
| Taxonomy CAT-12 | Folds Durable Objects into the `cloudflare-worker-dev` row and never names `durable-objects` as its own row; the router added it. If the taxonomy is revised, align the two | Taxonomy revision |
| Audit correction (D-58) | The audit names Hilt and Retrofit as libraries this repo uses. Verified false — neither appears in `app/build.gradle.kts`, `gradle/libs.versions.toml`, or `app/src/main`. The skill now states the repo uses a hand-written `AppContainer`. If the audit register is ever corrected, D-58's evidence line should be fixed there too | Audit register |
| Lock drift (from Stage 5, still applies) | Lock hashes were computed over the HEAD tree (`2c45e90`) while Stage 4/5/6 edits are uncommitted; the lock must be refreshed (recompute hashes) after the skill edits are committed | Commit time |

## 8. Files changed by Stage 6

- **Group A:** 22 files (10 skills). **Group B:** 21 modified + 1 created
  (10 skills + `cloudflare` router section + `cloudflare-deploy`
  `references/INDEX.md`). **Group C:** 20 files + 1 mode change
  (`verify-links.sh` 644 → 755). **Group D:** 19 files + 1 mode change
  (`find-polluter.sh` 644 → 755). **Total in the 39 P2 directories: 82
  modified + 1 created = 83 files.**
- **Consolidator edits (plan-assigned, outside the 39):**
  `android-accessibility/SKILL.md`, `android-profiler/SKILL.md`,
  `android-intent-security/SKILL.md` (boundary paragraphs);
  `cloudflare-security-hardening/SKILL.md`, `cloudflare-worker-dev/SKILL.md`,
  `wrangler/SKILL.md`, `wrangler-coder/SKILL.md` (Cloudflare selection
  one-liners); `requesting-code-review/SKILL.md` (D-PLANS application);
  `litert-runtime/references/migration.md` (one-line check-first qualifier).
  Note: `wrangler` is a P3 skill (Stage 7), `cloudflare-worker-dev` and
  `wrangler-coder` are P0, `cloudflare-security-hardening` is P1, and
  `android-accessibility` / `android-profiler` / `android-intent-security`
  are P0 — in each case the edit is only the plan-assigned Stage 6 line
  (Order §5.1 boundary pass / router pointers), and nothing else in those
  skills was touched.
- **Reports:** this file created (`Docs/AgentSkills/AUDIT/06_P2_REMEDIATION_REPORT.md`);
  the four group reports A/B/C/D merged into it and **deleted**.
- **Changelog:** `Docs/AgentSkills/CHANGELOG.md` — Stage 6 entry appended.
- No files created or deleted among the skills except the Cloudflare index
  (created). No skill renamed or moved. No `skills-lock.json` change.
- **Order §3.4 pulled-forward one-liners — now all closed:** the P1 items
  were done in Stage 5 (§9 of the Stage 5 report); the P2 items are done in
  this stage — `antislop-code` finding 1, `antislop-copywriting` finding 1,
  `antislop-ui` finding 1, `compose-animations` finding 1,
  `compose-component-design` finding 1, `compose-ui-testing-patterns`
  finding 1, `gateway-workers` finding 1, `r8-analyzer` D-40,
  `source-driven-development` D-55, `workers-best-practices` D-76 — plus the
  licence one-liners found still pending at batch start
  (`anr-audit-and-fix` finding 1, `jetpack-compose-performance`
  C-jetpack-compose-performance-1, `litert-runtime` C-litert-runtime-1).
  **None still open.**

## 9. What was deliberately not done

- No P0/P1 work, except the boundary lines and router pointers the plan
  assigns to this batch (Order §5.1) and the §3.4 one-liners noted above.
- No P3 work. No merges, renames, or deletions among skills. No
  `metadata.version` bumps except where the audit flagged a missing version
  (`accessibility-inclusive-design`, `ux-writing-content-design`,
  `writing-plans` at `"0.1.0"`; `cloudflare-workers-ai`,
  `compose-ui-testing-patterns`, `ffmpeg`, `identity-and-signing`,
  `privacy-and-declarations`, `requesting-code-review` at `"1.0.0"`); other
  skills' versions were left as Stage 4/5 left them, except `last-reviewed` /
  `last-updated` dates added on touch where the groups recorded them.
- No `skills-lock.json` edit (coordinator consolidates; refresh is due at
  commit time — see §7).
- No commit, push, merge, or branch change.
