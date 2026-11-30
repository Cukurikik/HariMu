---
name: requesting-code-review
description: Use when completing tasks, implementing major features, or before merging to verify work meets requirements
metadata:
  version: "1.0.0"
  last-reviewed: "2026-11-30"
---

# Requesting Code Review

Dispatch a code reviewer subagent to catch issues before they cascade. The reviewer gets precisely crafted context for evaluation — never your session's history.

**Core principle:** Review early, review often.

> **Plans location (D-PLANS — decided in Stage 6).** Implementation plans live at `.kilo/plans/YYYY-MM-DD-<feature-name>.md` — the repo's existing plans location (verified 2026-11-30: it already holds a committed plan). The old default `docs/superpowers/plans/` does not exist and is deliberately **not** created — do not write plans there. `writing-plans` owns the save-path wording. **Review trigger in this repo:** a pull request / pre-merge review (there is no `superpowers` subagent-driven workflow here).

## HariMu review checklist (in addition to the template)

A reviewer of HariMu work must also check: the change follows `01-ARSITEKTUR.md` and `02-KATALOG-FITUR.md`; CI is green (`.github/workflows/android-ci.yml` and `android-unit-tests.yml` / Harness); ktlint passes; and **no test was weakened, skipped, `@Ignore`d, or deleted to get green**.

## When to Request Review

**Mandatory:**
- After each task in subagent-driven development
- After completing major feature
- Before merge to main

**Optional but valuable:**
- When stuck (fresh perspective)
- Before refactoring (baseline check)
- After fixing complex bug

## How to Request

**1. Get git SHAs:**
```bash
BASE_SHA=$(git merge-base origin/main HEAD)  # default; falls back to HEAD~1 only when there is no merge-base (e.g. a single-commit branch)
HEAD_SHA=$(git rev-parse HEAD)
```
`HEAD~1` is not the default: it breaks on merge commits, squashed history, and the first commit.

**2. Dispatch code reviewer subagent:**

Dispatch a reviewer subagent through this environment's subagent mechanism (the harness's subagent tool — there is no Claude Code `general-purpose` subagent type here), filling the template at [code-reviewer.md](code-reviewer.md)

**Placeholders:**
- `{DESCRIPTION}` - Brief summary of what you built
- `{PLAN_OR_REQUIREMENTS}` - What it should do
- `{BASE_SHA}` - Starting commit
- `{HEAD_SHA}` - Ending commit

**3. Act on feedback:**
- Fix Critical issues immediately
- Fix Important issues before proceeding
- Note Minor issues for later
- Push back if reviewer is wrong (with reasoning)

## Example

```
[Just completed Task 2: Add verification function]

You: Let me request code review before proceeding.

BASE_SHA=$(git merge-base origin/main HEAD)
HEAD_SHA=$(git rev-parse HEAD)

[Dispatch code reviewer subagent]
  DESCRIPTION: Added verifyIndex() and repairIndex() with 4 issue types
  PLAN_OR_REQUIREMENTS: Task 2 from the implementation plan for this feature (plan path: the plan file the work actually followed, e.g. `.kilo/plans/deployment-plan.md`)
  BASE_SHA: a7981ec
  HEAD_SHA: 3df7661

[Subagent returns]:
  Strengths: Clean architecture, real tests
  Issues:
    Important: Missing progress indicators
    Minor: Magic number (100) for reporting interval
  Assessment: Ready to proceed

You: [Fix progress indicators]
[Continue to Task 3]
```

## Common Rationalizations

| Excuse | Reality |
|--------|---------|
| "I'll just review the diff myself instead of dispatching a reviewer" | You're the coordinator — reviewing the diff inline burns the context window you need to keep driving the work. Dispatch a reviewer subagent: the diff and the evaluation live in its context, and only the findings come back to you. |
| "The reviewer needs my whole session history to understand the change" | Hand it precisely crafted context, never your session's history. That keeps the reviewer on the work product, not your thought process. |

## Red Flags

**Never:**
- Skip review because "it's simple"
- Ignore Critical issues
- Proceed with unfixed Important issues
- Argue with valid technical feedback

**If reviewer wrong:**
- Push back with technical reasoning
- Show code/tests that prove it works
- Request clarification

See template at: [code-reviewer.md](code-reviewer.md)
