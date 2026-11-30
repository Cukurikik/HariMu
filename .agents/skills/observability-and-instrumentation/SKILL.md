---
name: observability-and-instrumentation
description: >-
  Use when adding logging, crash reporting, or performance monitoring, or
  before shipping a release that must be watched in production. Covers
  Crashlytics, Play Vitals thresholds, structured logging with Timber,
  reportFullyDrawn, release-health monitoring, and CI performance gates.
---

# Observability and Instrumentation

## Overview

You cannot fix what you cannot see. This skill makes production behavior observable: crashes and ANRs reported with enough context to fix, startup and jank measured against Play Vitals thresholds, and logs structured so they help without leaking user data. Instrumentation is part of the feature, not an afterthought bolted on when the first bad review arrives.

## Setup precondition — read before following Steps 1–4

**Firebase Crashlytics, Timber, and Macrobenchmark are NOT installed in this repo** (verified 2026-11-30: no Firebase, Crashlytics, Timber, or Macrobenchmark/benchmark module in `gradle/libs.versions.toml`, `app/build.gradle.kts`, or `app/src/main`). Firebase Performance and `androidx.tracing` are not wired either. Steps 1, 3, and 4 below are written against that tooling and **cannot be executed as written until the tooling is adopted** — adopting it is an owner decision (new dependencies + Gradle plugin + CI wiring), not a text edit. Until then:

- Crash reporting: none in-app. Play Vitals (crash/ANR rates, no SDK needed) is the only production signal that exists today.
- Logging: plain `android.util.Log` only; there is no Timber tree and no release log tree. Treat every log line as public (logcat is world-readable on rooted devices).
- Performance: `reportFullyDrawn` (framework API, no dependency) works today; Macrobenchmark traces and CI performance gates do not exist yet.
- The process in Steps 2, 5, and 6 (Vitals thresholds, abort criteria before rollout, runbooks) applies regardless of tooling.

**HariMu mapping (the skill's examples are a generic task/checkout app).** The invisible-failure flows here are background tool jobs (`app/src/main/java/com/harimu/app/core/jobs/JobManager.kt` and the JobCenter UI), media-engine work, and AI gateway calls (per-install quota/rate limits in `backend/ai-gateway/src/limits.ts`). Read `TaskListActivity` / `checkout_flow` / `sync_failed` in the examples below as those flows.

## When to Use

- Adding a feature whose failures would be invisible without instrumentation (payments, sync, background work)
- Setting up or auditing crash reporting and performance monitoring
- Before any release that will be watched during staged rollout (see `release-pipeline`)
- Investigating field-only issues where local reproduction failed (see `systematic-debugging`)

**Skip when:** Prototypes or internal builds that will never reach users — but wire observability in before the first external release, not after.

## Core Process

### Step 1: Crash and ANR Reporting

> **Adoption required — not configured in this repo.** See the Setup precondition above. The code below is the pattern to use *after* Crashlytics (or Sentry) is adopted; do not present it as current HariMu wiring.

1. **Crashlytics (or Sentry) with context, not just stack traces:**

```kotlin
// Attach the state that turns a stack trace into a diagnosis
FirebaseCrashlytics.getInstance().apply {
    setCustomKey("screen", "task_detail")
    setCustomKey("sync_state", syncState.name)
    setUserId(pseudonymousId)          // NEVER an email or real identifier
    recordException(NonFatalSyncError(cause))  // non-fatals for handled-but-wrong paths
}
```

2. **Reporting rules:**
   - Record **non-fatal** exceptions for caught-but-abnormal paths — a swallowed exception is an invisible bug
   - Custom keys over log spam: state at crash time beats a breadcrumb trail
   - Upload the R8 mapping file automatically in the release pipeline (Crashlytics Gradle plugin does this) — an obfuscated stack trace is noise
   - ANRs are surfaced by Play Vitals, not your crash SDK — watch both

### Step 2: Play Vitals Thresholds

3. **Know the numbers Google judges you by** (Play Console → Android Vitals):

| Metric | Bad-behavior threshold |
|--------|------------------------|
| User-perceived ANR rate | 0.47% |
| User-perceived crash rate | 1.09% |
| Excessive wakeups / stuck wake locks | per-device-hour budgets |

Exceeding a threshold suppresses your Play Store visibility. Vitals is the scoreboard; your in-app instrumentation exists to explain *why* a number moved.

### Step 3: Structured Logging

> **Adoption required — Timber is not installed in this repo.** See the Setup precondition. The Timber pattern below applies after adoption; today the app logs with plain `android.util.Log`, and the "no PII, one event one line" rules apply to those calls.

4. **Timber with a release tree — logs are for debug builds, telemetry is for release:**

```kotlin
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Timber.plant(
            if (BuildConfig.DEBUG) Timber.DebugTree()
            else CrashReportingTree()   // routes WARN/ERROR to Crashlytics, drops the rest
        )
    }
}

// GOOD: structured, no PII
Timber.w("sync_failed attempt=%d reason=%s", attempt, reason.name)

// BAD: PII in a log line — logcat is world-readable on rooted devices
Timber.d("sync failed for user %s token %s", email, token)
```

5. **Logging rules:**
   - No PII, tokens, or request bodies at any level
   - `Log.d`/`Log.v` are **not** stripped in release in this repo: `app/proguard-rules.pro` contains no `-assumenosideeffects` rule (verified 2026-11-30), so release builds do not strip them as this skill used to claim. Do not rely on stripping — keep DEBUG/VERBOSE lines free of anything sensitive. (Adding the rule is a repo change needing owner approval; it is not done here. The dead reference this claim used to cite, `../../references/security-checklist.md`, does not exist — `.agents/` contains only `skills/`.)
   - One event, one line, stable key=value shape — greppable beats prose

**When several entry points write to one log, name the entry point.** The same `SyncWorker` enqueued periodically, by an FCM push, and by pull-to-refresh — plus a foreground service and the UI reporting sync errors to the same tag — produces interchangeable `sync_failed` lines and non-fatals. Attributing one then falls back to elimination (WorkManager history, device state, release timing), which holds only while those records still exist. Stamp the entry point where the run starts and carry it across the boundary, never re-derive it downstream:

```kotlin
// Enqueue site names the path; the worker reads it, it doesn't guess
fun enqueueSync(entry: String) = WorkManager.getInstance(context).enqueue(
    OneTimeWorkRequestBuilder<SyncWorker>()
        .setInputData(workDataOf("entry" to entry))   // "fcm_push", "pull_to_refresh"; the periodic request sets "periodic"
        .build()
)

// In SyncWorker.doWork()
val entry = inputData.getString("entry") ?: "unknown"
Timber.w("sync_failed entry=%s attempt=%d reason=%s", entry, runAttemptCount, reason.name)
FirebaseCrashlytics.getInstance().recordException(
    NonFatalSyncError(cause),
    CustomKeysAndValues.Builder().putString("entry", entry).build()  // per-event, not global
)
```

Note: this two-argument per-event-keys form is presented as current Crashlytics API but could not be verified against any installed version — Crashlytics is not a dependency in this repo. Verify it against the adopted SDK version when adoption happens (see Setup precondition).

Prefer per-event keys over `setCustomKey("entry", ...)`: global custom keys are last-write-wins across the process, so concurrent workers overwrite each other's entry point. A field that merely correlates with an entry point (thread name, screen) is a hint, not an attribution.

### Step 4: Performance Instrumentation

6. **Measure startup honestly with `reportFullyDrawn`:**

```kotlin
// The system's TTID stops at first frame; report when content is actually usable
class TaskListActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            if (uiState is TaskListUiState.Success) {
                LaunchedEffect(Unit) { reportFullyDrawn() }
            }
            TaskListContent(uiState)
        }
    }
}
```

7. **Custom traces for the flows that matter** (Firebase Performance or `androidx.tracing`):

```kotlin
val trace = Firebase.performance.newTrace("checkout_flow")
trace.start()
// ...
trace.putMetric("items", cart.size.toLong())
trace.stop()
```

8. **Gate regressions in CI:** run Macrobenchmark on the release candidate and fail on startup/jank regressions against the previous baseline (see `kotlin-android-ci` for CI gating; `jetpack-compose-performance` for performance diagnosis). **Adoption required:** Macrobenchmark is not installed in this repo and no CI performance gate exists — see the Setup precondition. A regression caught in CI costs a re-run; caught in Vitals it costs users.

### Step 5: Release Health During Rollout

9. **Staged rollout is only as good as what you watch** (see `release-pipeline`):
   - Define the abort criteria *before* rolling: e.g. "halt at crash rate > 0.5% or ANR > 0.3% on the new version"
   - Compare version-over-version, not absolute: a new crash cluster at 5% rollout predicts the 100% disaster
   - Watch: Crashlytics velocity alerts, Vitals per-version, key business events (did sign-ins drop?)

### Step 6: Runbooks for Every Alert

10. **Every alert links to a runbook** — Crashlytics velocity alerts, ANR spikes, backend error rate on mobile endpoints. A runbook answers three questions without making the on-call reader think: what it means, what to check first, who to escalate to. Store them in `docs/runbooks/`, named after the alert, and put the link in the alert itself. Note: `docs/runbooks/` does not exist yet (verified 2026-11-30) — create the directory with the first runbook; until then this step cannot be completed as written.

```markdown
# Runbook: Crashlytics velocity alert on new version
**Means:** A crash cluster is growing fast — likely a regression in the version under staged rollout.
**First check:** Is the issue in the newest versionCode only? If yes, halt the staged rollout
  (Play Console → Release → Production → Halt rollout), then check the gateway/KV config or the last release's flags
  — a config change can crash old versions too.
**Escalate to:** Release owner for this version; #android-oncall if a kill switch is needed.
```

11. **Expand beyond three lines only when the first check can't decide.** Five steps covering the three most common causes beat twenty steps covering every edge case — the long one gets skimmed at 3 a.m.
12. **Update the runbook when closing every incident it was used in.** A wrong or missing step is fixed before the incident is marked resolved; a stale runbook builds false confidence.

## Common Rationalizations

| Shortcut | Why It Fails |
|----------|-------------|
| "We'll add monitoring after launch" | The launch is exactly when you need it. Post-hoc instrumentation can't explain last week's spike. |
| "Crashlytics is set up, we're covered" | Crash reporting without custom keys, non-fatals, and mapping uploads produces unactionable noise. |
| "Logs are enough" | Release logs are not stripped in this repo, but users still don't send logcat — telemetry is what you get from the field. |
| "PII in logs is fine, it's just debug" | Debug logs leak into bug reports, screenshots, and third-party SDK capture. Treat every log line as public. |
| "Vitals looks fine, ship it" | Vitals lags by days. Version-scoped Crashlytics velocity is your early-warning system during rollout. |
| "The stack trace tells us which path crashed" | Not when a periodic worker, a push-triggered run, and pull-to-refresh share the same code. Without an entry-point key you attribute by elimination and guess. |
| "Everyone knows what to do when that alert fires" | Until it fires at 3 a.m. for the one person who doesn't. An alert without a runbook turns every incident into rediscovery. |

## Red Flags

- `catch (e: Exception) { }` with no `recordException` — swallowed failures are invisible
- Log lines containing emails, tokens, or request bodies
- Release builds still planting `Timber.DebugTree()`
- No mapping file upload in the release pipeline
- Staged rollout with no written abort criteria
- One log tag or non-fatal type fed by several Workers, a service, and the UI, with no field naming which one produced it
- Entry point set via global `setCustomKey` from concurrent paths, or re-derived inside the Worker instead of passed in
- Alerts with no runbook link, or runbooks untouched after the incidents they were used in
- Startup "measured" only by TTID with no `reportFullyDrawn`
- Performance claims in PRs with no Macrobenchmark or trace evidence

## Verification

- [ ] Crash reporting captures custom keys and non-fatals for the changed flows (only once a crash SDK is adopted — none exists today)
- [ ] R8 mapping file uploaded automatically on release builds (mapping.txt is uploaded as a CI artifact by `android-ci.yml`; upload to a crash SDK does not exist until one is adopted)
- [ ] No PII/tokens in any log statement (grep the diff for log calls)
- [ ] Release builds contain no DEBUG/VERBOSE log calls with sensitive data (R8 stripping is NOT configured — see Step 3)
- [ ] `reportFullyDrawn` called when primary content is usable
- [ ] Macrobenchmark (or trace) evidence attached for performance-sensitive changes (only once Macrobenchmark is adopted — see Setup precondition)
- [ ] Rollout abort criteria written down with owner and thresholds
- [ ] Every log stream or non-fatal reached from more than one entry point carries an `entry` field, set where the run starts and passed across Worker/service boundaries
- [ ] Every alert links to a runbook in `docs/runbooks/` stating what it means, the first check, and who to escalate to (once `docs/runbooks/` exists — see Step 6)
