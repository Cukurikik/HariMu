---
name: android-e2e-verification
description: >-
  Use when a feature slice needs proof it works end-to-end on a device, or
  when closing the implement → run → assert loop for any UI-facing change.
  Maestro YAML flows are a proposal (not adopted in this repo — see the
  status note); until adoption, E2E proof is instrumented
  Compose/Espresso tests plus `android screen` / `android layout`
  verification.
---

# Android E2E Verification (Maestro)

> **Status (2026-11-30): Maestro is NOT adopted in this repo — proposal only (owner decision D-MAESTRO, pending).** There is no `.maestro/` directory, no Maestro install step, and no Maestro step in either CI workflow; the emulator job in `.github/workflows/android-ci.yml` runs `gradle connectedDebugAndroidTest`, not `maestro test .maestro/`. Do not present the Maestro sections below as runnable here. **Until adoption, E2E proof is the tooling that exists:** instrumented Compose/Espresso tests (see `android-testing`, run via `connectedDebugAndroidTest` in the CI emulator job) plus `android screen` / `android layout` verification (see `android-cli`). The Maestro material is kept as an adoption proposal with its discipline intact (flows from acceptance criteria, `clearState: true`, `retry` instead of sleeps, deterministic selectors first).

## Overview

"It compiles and the unit tests pass" is not proof that a feature works. This skill closes the loop: every feature slice gets a Maestro flow — a YAML file of user actions and assertions derived from the spec's acceptance criteria — that runs black-box against the installed app. Implement, build, run the flow, watch it pass (or fix and re-run). The flow is committed next to the code, so the acceptance criterion stays executable forever.

Maestro drives the app over adb with no app-code changes, no test hooks, and no build instrumentation — it works on release builds (release-build E2E needs a signed release APK; release signing is not documented for this repo — CI generates only a debug keystore — so until that is documented, scope E2E to **debug builds**) and survives refactors that would break selector-heavy tests.

## When to Use

- Completing any feature slice with a user-visible flow (see `writing-plans` for slicing work into implementable pieces)
- Turning a spec's acceptance criteria into executable checks (see `writing-plans`)
- Verifying a bug fix actually fixes the user-facing behavior, not just the unit under test
- Regression-protecting critical journeys (login, checkout, sync) in CI
- Smoke-testing release candidates before rollout (see `release-pipeline`)

**Skip when:** The change has no runtime UI surface (pure data-layer refactor, build config) — unit/integration tests are the right layer. Don't use Maestro to test in-app logic permutations; that's what ViewModel and repository tests are for (see `android-testing`).

## Core Process

### Step 1: Install and Probe

> **Proposal only — Maestro is not installed in this repo.** Do not run the install below as a repo step until D-MAESTRO adopts it (install step + `.maestro/` flows + CI job — an app-repo change needing owner approval).

1. **Install Maestro** (single binary, Java 17+):

```bash
# Pin the version so CI and local runs agree
export MAESTRO_VERSION=2.6.1
curl -fsSL "https://get.maestro.mobile.dev" | bash
# or: brew install mobile-dev-inc/tap/maestro

maestro --version   # probe availability
```

Do not pipe a remote script into `bash` without verification: check the publisher's published checksum/signature for the installer if one is available, and verify the current Maestro version against the Maestro releases page before adopting — `MAESTRO_VERSION=2.6.1` above is unverified for currency. `maestro cloud` is a paid hosted-device service: it needs an account and a budget decision before use, it is not a free extension of local runs.

If Maestro is unavailable in the environment, say so explicitly and fall back to Compose/Espresso tests plus `android screen capture` verification — never silently skip E2E verification.

### Step 2: Write the Flow From Acceptance Criteria — Before Implementing

2. **Translate each acceptance criterion into a flow** under `.maestro/`, named after the slice. (Proposal — no `.maestro/` directory exists in this repo yet.)

```yaml
# .maestro/open-tool.yaml
# Acceptance: "User can open a tool from the home catalog and sees its screen"
appId: com.harimu.app
---
- launchApp:
    clearState: true
- tapOn: "Universal Converter"   # a real catalog group label (group_converter); use the tool's actual catalog label as rendered
- assertVisible: "Universal Converter"   # the tool screen, as rendered
```

3. **Flow rules:**
   - One flow per acceptance criterion; compose shared steps with `runFlow`:

     ```yaml
     - runFlow: subflows/login.yaml
     ```
   - `clearState: true` on `launchApp` for deterministic starts
   - Assert on user-visible text or content descriptions — the same things a user sees
   - Wrap genuinely async steps in `retry` blocks instead of sprinkling waits:

     ```yaml
     - retry:
         maxRetries: 3
         commands:
           - tapOn: "Sync"
           - assertVisible: "Synced"
     ```
   - Deterministic selectors first. `assertWithAI: "the task list shows one completed item"` is allowed only where a selector cannot express the assertion (visual patterns, dynamic third-party content) — AI assertions cost more and can flake

### Step 3: Run the Loop

4. **Implement → build/install → run → fix → re-run:**

```bash
gradle installDebug          # or: android run --apks=...
maestro test .maestro/open-tool.yaml
```

A failing flow is the signal to keep working; a passing flow is the tangible evidence the slice is done. Capture evidence for the PR when useful:

```bash
maestro record .maestro/open-tool.yaml   # video of the run
```

5. **Agent-driven loop (MCP):** when the harness supports MCP, run `maestro mcp` to expose the device to the agent directly — the agent can tap, assert, and inspect live (Maestro Viewer) instead of shelling out per command. In headless/CI contexts, plain `maestro test` is the fallback. For ad-hoc exploration without Maestro, use `android screen capture --annotate` + `android screen resolve` (see the `android-cli` skill).

### Step 4: Wire Into CI

> **Proposal only.** The CI emulator job today (`.github/workflows/android-ci.yml`, "Instrumented tests (emulator, optional)") runs `gradle connectedDebugAndroidTest` via `reactivecircus/android-emulator-runner@v2.38.0` — it does **not** run Maestro. The snippet below is what adoption (D-MAESTRO) would add; do not describe it as current CI.

6. **Run flows in the emulator job** (see `kotlin-android-ci`):

```yaml
- name: E2E flows
  uses: reactivecircus/android-emulator-runner@a421e43855164a8197daf9d8d40fe71c6996bb0d # v2.38.0
  with:
    api-level: 36
    arch: x86_64
    script: |
      gradle installDebug
      maestro test .maestro/
```

`maestro test .maestro/` runs every committed flow — the acceptance criteria of all shipped slices become the regression suite. For device-farm scale, `maestro cloud` runs the same flows on hosted devices.

### Step 5: Choose the Right E2E Layer

7. **Maestro is one layer, not the only one:**

| Layer | Nature | Reach for it when |
|-------|--------|-------------------|
| Compose/Espresso tests | White-box, in-process, Android-only | Screen logic, state permutations, fastest feedback |
| **Maestro flows** | Black-box YAML over adb, release builds | Acceptance criteria per slice, cross-screen journeys, CI regression |
| Journeys (`android` CLI / Studio) | AI vision + natural language | Exploratory coverage where maintaining selectors isn't worth it |

Deterministic YAML sits between fully-scripted in-process tests and fully-AI Journeys: resilient like AI, repeatable like code.

## Common Rationalizations

| Shortcut | Why It Fails |
|----------|-------------|
| "The unit tests pass, the feature works" | Unit tests prove the pieces work in isolation. The user experiences the assembled flow — DI wiring, navigation, and manifest bugs live in the gaps. |
| "I'll write the flow after the feature is done" | Written after, the flow describes what you built, not what was asked. Written first, it's the acceptance criterion made executable. |
| "Maestro isn't installed, I'll just say it works" | "It works" without a run is an assertion, not evidence. Say the tool is unavailable and verify another way — never claim an unrun check. |
| "I'll use assertWithAI everywhere, it's easier" | AI assertions are slower, cost tokens, and can flake on ambiguity. Selectors are free and deterministic — AI is the escape hatch, not the default. |
| "E2E tests are flaky, not worth it" | Flakiness comes from timing hacks and shared state. `clearState`, `retry` blocks, and user-visible assertions make flows boringly stable. |

## Red Flags

- A completed feature slice with no flow under `.maestro/` (once Maestro is adopted) and no instrumented test covering the journey
- Flows that only `launchApp` and assert nothing
- `assertWithAI` used where `assertVisible` would do
- Sleep-style waits instead of `retry` blocks
- Flows passing locally but not wired into the CI emulator job
- "Verified manually" in a PR description with no recorded or committed flow
- Maestro testing logic permutations that belong in ViewModel unit tests

## Verification

Until Maestro is adopted (D-MAESTRO), the Maestro items below are proposal-only — verify with the existing tooling instead and state which one was used:

- [ ] Every acceptance criterion of the slice has a flow in `.maestro/` *(proposal — no `.maestro/` exists yet)*, or an instrumented test covering the same journey
- [ ] `maestro test .maestro/<slice>.yaml` passes against the current build (paste the output) *(proposal)*; until adoption: `gradle connectedDebugAndroidTest` passes in the CI emulator job, or the instrumented test passes locally
- [ ] Flows start from `clearState: true` (or document why not) *(proposal)*
- [ ] Assertions target user-visible text/content descriptions
- [ ] `assertWithAI` only where a selector cannot express the assertion *(proposal)*
- [ ] CI runs `maestro test .maestro/` in the emulator job *(proposal — CI currently runs `connectedDebugAndroidTest` only)*
- [ ] `android screen` / `android layout` verification recorded where a Maestro flow is unavailable (see `android-cli`)
- [ ] If Maestro was unavailable, the fallback verification used is stated explicitly
