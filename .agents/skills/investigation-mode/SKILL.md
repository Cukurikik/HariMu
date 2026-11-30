---
name: investigation-mode
description: Use when there are 2+ consecutive failures, repeated errors, or the work feels stuck - pauses implementation, switches to root-cause investigation, gathers evidence, and resumes only after a verified plan and options
metadata:
  last-reviewed: "2026-11-30"
---

# Investigation Mode

## Overview

This skill provides a hard stop and a repeatable workflow when progress stalls or errors repeat. It prevents “random walk” fixes and forces evidence-first debugging.

## Use when...

- There are **2+ consecutive failures/errors** in the same feature or approach
- The same error comes back after “fixes”
- There is temptation to “just workaround” or change approach silently
- The problem statement is unclear and implementation would be guesswork

## Symptoms / keywords

- “stuck”, “still failing”, “same error”, “again”, “flaky”, “intermittent”, “can’t reproduce”, “works on my machine”
- “quick workaround”, “let’s just do it manually”, “skip validation”, “good enough”
- CI-only failures, nondeterministic tests, repeating TypeScript/build/lint errors

## Rules (verbatim triggers)

### Failure response rules

- **2+ consecutive failures**: Switch to investigation mode. "Consecutive" means failures of the same feature/approach in the same session — two failures in unrelated areas do not trigger this mode.
- **Ask before**: Using workarounds or alternatives
- **Explain**: Why original approach failed
- **Options**: Propose 2–3 options + trade-offs and ask the user before changing direction (inline approval gate — there is no `task-direction-approval` skill in this repo).

**Core**: Respect user's original intent. When stuck, find proper solutions rather than taking shortcuts.

### After 2 consecutive errors in same feature

1. 🛑 **PAUSE** - Stop implementation immediately
2. 🔍 **INVESTIGATION MODE** - Switch focus to root cause analysis
3. 📖 **Deep Research** - Read the repo's own logs and search the web for official docs, RFCs, and known issues; return a cited summary (exact error text + source links)
4. 🧠 **Think it through step by step** - State the current hypothesis, what evidence would confirm or refute it, and what to check next; do not assert tool/library behaviour from memory
5. 🧪 **Test First** - Write comprehensive tests before continuing

**Declare mode switch:** "🔍 **INVESTIGATION MODE**: Pausing to research root cause"

## Workflow

1. **Freeze changes**: stop making further edits that are not evidence-driven.
2. **Capture evidence**: record the exact error text, stack traces, logs, and minimal repro steps.
3. **Constrain scope**: isolate the smallest failing unit (single test, single endpoint, single build step).
4. **Run root cause analysis**:
   - Use the `systematic-debugging` skill's [`root-cause-tracing.md`](../systematic-debugging/root-cause-tracing.md) for systematic isolation techniques.
   - **Boundary vs `systematic-debugging`:** investigation-mode is the hard-stop trigger + evidence/options loop; `systematic-debugging` is the root-cause technique library.
   - When the fix depends on exact tool/library behaviour, verify that behaviour against the official docs or a minimal repro first — do not assert it from memory (there is no `uncertainty-verification` skill in this repo; this check is inlined here).
5. **Propose options**: Present 2–3 options with trade-offs and ask the user before changing direction.
6. **Ask approval if direction changes**:
   - Ask the user before switching library/tool/architecture or replacing automation with a manual workaround (inline approval gate — there is no `task-direction-approval` skill in this repo).
7. **Resume** only after selecting a plan and (when applicable) verifying it with a small test: the test must reproduce the original failure before the fix and pass after it. Timebox the investigation (e.g. 30 minutes); if still stuck, escalate to the user with the evidence gathered and the options.

## Common mistakes

- Continuing to code while the failure mode is not understood
- Changing direction silently instead of asking for approval
- “Fixing” by adding retries/timeouts without evidence
