# 09 — Maintenance and Update Policy

**Stage:** 9 — Documentation, Index & Maintenance System.
**Date:** 2026-11-30 (WIB). **Repository:** `Cukurikik/HariMu`, branch `main`.
**Companions:** `../STANDARDS/02_SKILL_DOCUMENTATION_STANDARD.md` (§6
versioning, §7 quality checklist, §8 migration), `../STANDARDS/02_SKILL_METADATA_AND_STRUCTURE_GUIDE.md`
(§2–§3 metadata rules, §5 lock, §6 scriptable checks),
`../STANDARDS/02_SKILL_TAXONOMY_AND_RELATIONSHIPS.md` (§3 linking policy,
§3.2 dead-link register), `09_SKILL_SELECTION_GUIDE.md`,
`09_DEFERRED_IMPROVEMENTS.md`, `09_generate_index.py`.

This policy is the operating manual for keeping the skill system
accurate after Stage 9. It assumes the staged program's operating
contract (inventory before action, no invented facts, no blanket
rewrites, preserve intent, validate and report honestly, no
commit/push/merge/branch change unless explicitly requested).

## 1. What exists — and what does not

Read this first, because most maintenance mistakes in this repo come
from assuming a mechanism exists.

- **The loading convention is de-facto, not enforced.** Skills load by
  the layout `.agents/skills/<kebab-case-name>/SKILL.md` with a leading
  YAML frontmatter block (`name` + `description`). No agent
  configuration file, loader, or installer exists in the repo, and
  nothing in the repo reads the frontmatter fields. Which fields a
  loader honours is unverified. Do not build tooling that assumes a
  loader behaviour.
- **`skills-lock.json` is provenance, not a loader index.** It records
  where vendored skills came from (upstream repo, commit, hash). Nothing
  reads it. Completing it does not make it a manifest.
- **No skill-check harness exists.** No CI job, test, or linter
  validates skills. The checks in §6 below are one-liners a reviewer
  runs by hand; `09_generate_index.py` is the only script that
  validates the catalogue. Do not claim a check ran in CI unless you
  add a CI job — and adding one needs owner approval (it is a
  workflow change, and the GitHub App cannot push workflow files:
  see the Stage 4/iter-18 record of the 403 on `.github/workflows/`).
- **No automation is scheduled.** Nothing re-audits skills on a timer
  or on push. If you want that, it is a Stage 11 proposal, not a fact
  of this system.

## 2. Discovering skills

Run the Stage 0 discovery method whenever the count is in doubt —
after a vendor, a merge, or a cleanup. From the repo root:

```sh
# Every skill entrypoint, including hidden folders and nested locations:
find . -path ./.git -prune -o -type f -iname 'SKILL.md' -print | sort
# Skill directories (parents of SKILL.md):
find . -path ./.git -prune -o -type f -iname 'SKILL.md' -print | sed 's|/SKILL.md$||' | sort
# Symlinks anywhere (a skill symlink would surface here):
find . -path ./.git -prune -o -type l -print | sort
# Directories whose name contains 'skill':
find . -path ./.git -prune -o -type d -iname '*skill*' -print | sort
# All files under the skill root, for per-skill file counts:
find .agents -type f | sort
```

**Expected result (2026-11-30):** 84 `SKILL.md` files — 83 under
`.agents/skills/` (exactly one per directory, no nesting, no symlinks)
plus `./SKILL.md` (root skill `harimu-android-dev`). If the count
differs, do not edit the index to match — find the added/removed/
renamed skill first (§3), then update the inventory, the lock, and the
index in that order.

Also check for skill-adjacent files that are **not** skills:
`metadata.json` (app metadata), `ui_agent.md` (frontend master
directive), `01-ARSITEKTUR.md` / `02-KATALOG-FITUR.md` (root skill
supporting docs). They are not inventoried as skills and must not be
counted as such.

## 3. Auditing skills

### 3.1 When to audit

- **Full re-audit (Stage 1/8 shape):** after a remediation batch, or
  when the repo changes underneath the skills (see staleness triggers
  below). Follow the Stage 1 eight dimensions and the §7 checklist
  in the documentation standard; register findings with severity
  (Critical/High/Medium/Low/Informational) and confidence, with
  evidence. Do not audit from names or frontmatter alone — read the
  full entrypoint and its supporting files.
- **Staleness triggers (Standard §6):** re-review a skill when any of
  these change — its pinned versions (`gradle/libs.versions.toml`),
  its named tools or commands, the root skill's architecture decisions
  (`docs/DECISIONS.md`), or the app's module layout
  (`settings.gradle.kts`). The trigger is a review, not an automatic
  rewrite.
- **Targeted re-check:** after any edit to a skill, re-run only the
  checklist items that failed for that skill, plus the §6 checks below.

### 3.2 How to audit (short form)

1. Re-read the skill's full current content and supporting files.
2. Re-check every Stage 1 Critical/High finding that touched it
   (findings register `AUDIT/01_FINDINGS_REGISTER.md`).
3. Spot-check ≥3 claimed fixes per skill against the file (the Stage 8
   method) — a report claim is not evidence.
4. Verify every referenced path, module, tool, dependency, and version
   against the repo (`gradle/libs.versions.toml`,
   `app/build.gradle.kts`, manifests, workflows). Label anything
   external or aspirational; never present it as installed.
5. Check cross-skill links resolve and handoffs are non-circular
   (conflicts file §4 method: grep the named skill, confirm the target
   exists and the routing is one-way).
6. Record what you did not check and why. "Not run" is a valid result;
   an unrecorded gap is not.

## 4. Updating skills

### 4.1 Rules

- **Re-read before editing.** Confirm the planned change is still
  relevant against the current file and the current repo.
- **Skill-specific, justified changes only.** No boilerplate copied
  into every skill, no restructuring for its own sake, no speculative
  functionality. Preserve good material verbatim where possible.
- **Fix links before restructuring** (Standard §5, rule 6).
- **Never weaken, skip, `@Ignore`, or delete tests or skills to get
  green; never force-push, change the default branch, or delete
  history; never commit secrets.**
- **Do not touch `app/src/**`, build configuration, dependencies, UI,
  or database schemas** in skill work unless a stage explicitly
  authorises it and the change is essential — if such a change is
  proposed, stop and document it.
- **Scope labels over deletion.** A skill (or section) for a stack the
  repo does not have is labelled with its scope ("generic reference —
  not in this repo", "KMP-only", "adoption required") rather than
  deleted, unless a retirement decision exists (§8).

### 4.2 Per-edit checklist

- [ ] Frontmatter still parses; `name` == directory; `description`
      present and matching the body (Standard §7 checks 1, 16).
- [ ] "When to use / NOT to use" names only skills that exist
      (check 2; dead-link register, taxonomy §3.2).
- [ ] Every referenced path/tool/dependency/version exists in the repo
      or is labelled external/aspirational (check 6).
- [ ] Central code example spot-checked against the repo's stack
      (check 7). Examples must target real HariMu surfaces, not
      another codebase's fixtures (check 8).
- [ ] Supporting files all linked or covered by a stated discovery
      rule; no dead links (check 9).
- [ ] Scripts executable, with shebang, no unverified `curl | bash`
      (checks 10, 17).
- [ ] Verification step present, runnable, able to fail; failure
      recovery and stop condition stated (checks 12, 13).
- [ ] Handoff targets exist; no circular handoff (check 15).
- [ ] `metadata.last-reviewed` set to today; `metadata.version`
      bumped on a behaviour-changing edit (check 18; Standard §6).
- [ ] `CHANGELOG.md` entry appended (stage or edit, not per-skill
      changelog files — do not add `CHANGELOG.md` inside skill
      directories).
- [ ] §6 checks re-run for the touched skill(s); index regenerated
      if the description, category, or status changed.

### 4.3 Adding a new skill (Stage 7 rules)

Before creating a skill, all of these must hold — a candidate that
fails any of them is deferred or rejected, not created:

1. The use case is not already handled by an existing skill.
2. Clear trigger and scope.
3. Intended audience and workflow identified.
4. A separate skill is justified (why not a section in an existing
   skill, or an inlined note?).
5. Relationship to existing skills defined (hub, handoffs, overlaps).
6. Verification and maintenance defined.
7. Metadata convention compatible (`name` == directory, `description`
   present).
8. Entrypoint focused; long material in supporting files.
9. **Not speculative** — the use case must be demonstrably real in
   this repo. The operative test Stage 7 used: a live skill today
   cites it as a prerequisite whose guidance is genuinely missing,
   or an evidenced agent failure shows the gap. App usage alone
   (e.g. "the app does playback") is not enough.

Then: create `.agents/skills/<kebab-case-name>/SKILL.md` (see the
metadata guide §2.4 canonical layout and the Standard Appendix A
skeleton — do not copy the skeleton verbatim), assign exactly one
taxonomy category, add a lock entry (local, `skillPath: null`, hash
per §5), regenerate the index, and append a changelog entry.

## 5. `skills-lock.json` — refresh procedure

### 5.1 Current state (honest)

- The lock holds **84/84 entries** (83 directory skills + root skill).
  20 entries are vendored (upstream `source` + `commit` + `skillPath`
  in the upstream layout); 64 are local (`source: null`,
  `skillPath: null`, `sourceType: local`).
- The stored `computedHash` values were computed over the **HEAD
  tree `2c45e90`**. The Stage 4–8 skill edits are uncommitted, and
  **every one of the 84 skill locations has at least one modified
  file** in the working tree — Stage 9 re-measured this: **84/84
  stored hashes differ from the working tree**. Until the edits are
  committed and the lock refreshed, the lock reflects the last
  committed tree, not the skills as they are.
- The lock is not read by anything in the repo. Refreshing it changes
  no behaviour; it restores the lock as an honest provenance record.

### 5.2 The hash algorithm (determined Stage 5, re-verified Stage 9)

The algorithm is the vercel-labs/skills folder hash. Stage 9
re-implemented it independently and reproduced **84/84 stored hashes
from the HEAD tree** (`git ls-tree` + `git show`, bare relative paths):

- For each file in the skill folder, sorted by **UTF-8 path bytes**
  (path **relative to the skill directory**, e.g. `SKILL.md`,
  `references/patterns.md`):
- Feed `path + NUL + <decimal byte-length of content> + NUL + content`
  into a single SHA-256.
- **CRLF → LF** for text files (files decodable as UTF-8) before
  hashing; binary files hashed as-is.
- Exclude `metadata.json`, `.git`, `__pycache__`, `__pypackages__`.
- For the root skill, the folder is the repo root but only its three
  files count: `SKILL.md`, `01-ARSITEKTUR.md`, `02-KATALOG-FITUR.md`
  (the missing `03-PROMPT-BERTAHAP.md` is not hashed — it does not exist).

Common mistakes that break reproduction: hashing the repo-relative
path instead of the skill-relative path (reproduces 1/84); sorting by
the full path instead of the bare path; hashing `metadata.json`;
forgetting the CRLF normalisation.

### 5.3 When and how to refresh

**When:** after the skill edits are **committed** — never before.
Hashes are taken over the committed tree; refreshing over a dirty
tree bakes uncommitted state into the lock and the next commit
invalidates it again.

**How (manual, no installer exists):**

1. Commit the skill edits first. Note the new HEAD.
2. For each of the 84 lock entries, recompute `computedHash` over the
   new HEAD tree with the §5.2 algorithm (the Stage 9 verification
   script pattern: `git ls-tree -r HEAD -- <skill-dir>` for the file
   list, `git show HEAD:<path>` for content).
3. Update **only** the `computedHash` fields. Do not touch `source`,
   `commit`, `skillPath`, or `repoPath` — those are provenance, and
   the 20 vendored entries' upstream commits do not change because
   the local files changed.
4. For a newly added skill: add an entry with `sourceType: local`,
   `source: null`, `commit: null`, `skillPath: null`,
   `repoPath: .agents/skills/<name>/SKILL.md`, and the freshly
   computed hash. For a retired skill: remove its entry in the same
   change as the directory deletion.
5. Verify: re-run the reproduction against the new HEAD — expect
   84/84 (or N/N after an add/remove) matching. Record the result in
   the changelog entry for the refresh.
6. **Never invent a hash.** If the algorithm cannot be reproduced for
   an entry, leave its hash untouched and record the gap — a stale
   hash is honest, a fabricated one is not.

## 6. Validating skills (the checks that exist)

Run these from the repo root after any skill edit. They are checks,
not a test suite — no such suite exists in the repo today. (From the
metadata guide §6, repeated here so the procedure is in one place.)

```sh
cd ~/workspace/harimu   # repo root (adjust to the local clone)

# 1. Count: 84 entrypoints (83 under .agents/skills + 1 root)
find . -path ./.git -prune -o -type f -iname 'SKILL.md' -print | sort | wc -l
ls .agents/skills | wc -l

# 2. Frontmatter parses; name + description present; name == directory
python3 - <<'EOF'
import os, re, yaml
bad = []
for d in sorted(os.listdir('.agents/skills')):
    p = f'.agents/skills/{d}/SKILL.md'
    t = open(p).read()
    m = re.match(r'---\n(.*?)\n---', t, re.S)
    if not m:
        bad.append((d, 'no frontmatter')); continue
    fm = yaml.safe_load(m.group(1))
    if fm.get('name') != d: bad.append((d, 'name != dir'))
    if not fm.get('description'): bad.append((d, 'no description'))
    if 'allowed_tools' in fm: bad.append((d, 'uses allowed_tools, use allowed-tools'))
    if fm.get('license') and not os.path.exists(f'.agents/skills/{d}/LICENSE.txt'):
        # licence may live under a different filename; check by hand before failing
        bad.append((d, 'license: claimed, LICENSE.txt not found (verify filename)'))
print('\n'.join(f'{a}: {b}' for a, b in bad) or 'frontmatter OK')
EOF

# 3. Local links in every SKILL.md resolve (relative to the skill directory)
python3 - <<'EOF'
import os, re
for d in sorted(os.listdir('.agents/skills')):
    base = f'.agents/skills/{d}'
    t = open(f'{base}/SKILL.md').read()
    for link in re.findall(r'\]\(([^)]+)\)', t):
        target = link.split('#')[0]
        if not target or target.startswith(('http://', 'https://', 'mailto:')):
            continue
        if not os.path.exists(os.path.normpath(os.path.join(base, target))):
            print(f'{d}: broken link -> {target}')
print('link check done')
EOF

# 4. Shell scripts are executable
find .agents/skills -name '*.sh' ! -executable -print

# 5. skills-lock.json: valid JSON, keys match directories
python3 -c "import json; d=json.load(open('skills-lock.json')); print(len(d['skills']), 'locked;', sorted(set(__import__('os').listdir('.agents/skills')) - set(d['skills'])), 'not in lock')"

# 6. Regenerate + validate the catalogue (Stage 9; fails loudly on any mismatch)
python3 Docs/AgentSkills/MAINTENANCE/09_generate_index.py
```

**Non-scriptable checks** (human review, per edit): description
quality (metadata guide §3.2), metadata subkey use (§3.4),
supporting-file linkage (Standard §4.1), and the §7 quality
checklist in the documentation standard (reproduced in §7 below).

## 7. Quality checklist (Standard §7, reproduced for use)

Use this checklist for any skill edit and for regression audits. It
is the Stage 1 eight-dimension audit, operationalised. Severity:
**Critical** (misleading/dangerous, major broken workflow),
**High** (materially unusable, missing essential guidance, severe
conflict, significant incorrect claim), **Medium** (important
usability/accuracy/maintainability/completeness issue), **Low**
(minor improvement/clarity), **Informational** (observation/optional
enhancement). Confidence High/Medium/Low with evidence.

| # | Check | Fail = |
|---|---|---|
| 1 | Purpose unambiguous; description matches body | High if contradictory |
| 2 | "When to use / NOT to use" present, with real neighbour names | Medium if missing; High if it names nonexistent skills |
| 3 | Scope boundary stated; repo-applicability of the stack stated | High if the stack is absent and unlabelled (Critical if the whole skill targets an absent stack) |
| 4 | Preconditions checkable (commands/file reads), with stop-or-setup rule | Medium if vague; High if a required dep is missing and unflagged |
| 5 | Workflow ordered, with inputs/steps/decisions/outputs; exit criteria per phase | High if the workflow cannot be followed |
| 6 | Every referenced path, module, tool, dependency, version exists in the repo or is labelled external/aspirational | High per false claim; Critical if it would create files in nonexistent modules |
| 7 | Every code snippet compiles / runs against the repo's stack (spot-check at least the central example) | High if the central snippet does not compile |
| 8 | Examples target real HariMu surfaces, not another codebase's fixtures | High |
| 9 | Supporting files all linked or covered by a stated discovery rule; no dead links | High if the skill's core content is behind dead links |
| 10 | Scripts executable, with shebang, runnable in this repo, no unverified `curl \| bash` | Medium–High |
| 11 | Decision rules separate MUST/SHOULD/MAY; tie-breakers named where skills overlap | Medium |
| 12 | Verification step present, runnable, and able to fail; evidence to report stated | Medium if missing; High if the cited command does not exist |
| 13 | Failure recovery covers known failures; stop/escalate condition stated | Medium |
| 14 | Output expectations stated (files, format, evidence) | Medium |
| 15 | Handoff + stop condition present; targets exist; no circular handoff | Medium–High |
| 16 | Frontmatter valid; `name` == directory; `license:` file exists if claimed | Low–Medium |
| 17 | No `curl \| bash` without verification; no secrets; no destructive command without a guard | High |
| 18 | Version/review date updated on behaviour-changing edits | Low |
| 19 | Length/shape justified; no boilerplate copied from other skills | Low–Medium |
| 20 | External references labelled external; no invented APIs, commands, or capabilities | Medium–High |

**Scoring (for audit use, not a grade):** a skill with zero
High/Critical findings and at most a small number of Medium findings
is **fit for purpose**; a skill with any Critical finding is **not
usable as-is**; a skill whose High findings all concern
provenance/labelling (not wrong instructions) is **usable with
adaptation notes**.

## 8. Retiring a skill

Retirement is a decision, not a cleanup:

1. Evidence first: a Stage 3-style decision record stating why
   (quarantine → retire is the normal path; the current candidate is
   `api-endpoint-creator` under D-API). Never silently delete, never
   retire on name similarity alone.
2. In the same change: delete the skill directory; remove its
   `skills-lock.json` entry; remove its index row (regenerate the
   index); remove or retarget every link and handoff that named it
   (check the dead-link register and grep `.agents/skills` for the
   name); record the retirement in `CHANGELOG.md` and in the audit
   record.
3. Do not leave a stub directory, a stub `SKILL.md`, or a redirect
   file behind — a retired skill is gone, and the index is the record
   that it existed.

## 9. Troubleshooting guide — skill-system problems

| Symptom | Likely cause | Fix |
|---|---|---|
| A skill cannot be found / count is not 84 | Skill added, removed, or renamed without updating the inventory; or a nested `SKILL.md` exists | Run the §2 discovery commands; reconcile against `INDEX.md` and `skills-lock.json` before editing anything |
| `name` != directory, or frontmatter fails to parse | Hand edit broke the YAML block (often an unquoted `:` or a tab) | Fix the frontmatter in the skill file; re-run §6 check 2. `name` must equal the directory name exactly |
| Dead link inside a skill | Target file/skill never existed, was renamed, or lives in another skill's directory | Restore the file, re-point the link to the real target, or remove the link — never leave it. Check the dead-link register (taxonomy §3.2) for the known cases before inventing a fix |
| Link points at a skill that does not exist | Same as above, at skill level | Retarget to the installed equivalent (register §3.2 lists the verified retargets, e.g. `compose-performance` → `jetpack-compose-performance`), inline the guidance, or drop the routing. Do not link to it meanwhile |
| `allowed-tools` vs `allowed_tools` vs space-separated | Three spellings in the repo; which spelling a loader honours is unverified repo-wide | Do not normalise one skill alone. This is a coordinator decision (D-90) — see the deferred list |
| Lock hash mismatch for a skill | Skill edited after the last commit the lock was computed over | Expected. Do not "fix" the hash by hand — refresh per §5.3 after commit. If the mismatch is on a skill nobody edited, check for an untracked file inside the skill directory (e.g. `__pycache__`, generated output) polluting the folder hash |
| Untracked `__pycache__` / build output inside a skill directory | A prior Python/script run generated it (`design-system/scripts/__pycache__`, C8-12) | Remove the directory and/or add the ignore rule (needs approval — it deletes untracked files). Do not commit generated output |
| Scripts not executable (`-rw-rw----`) | Vendored without the exec bit, or created without `chmod +x` | Set the bit where the script is meant to run directly, or record that `node`/`python` invocation is the convention (C8-04 pattern). Verify the script runs — a bit without a working script is worse |
| Vendored dump links broken (`cloudflare-deploy/references/…`) | Upstream-doc rot inside the dumps (L-12: 3 broken links) | Decide first whether dumps are edited at all (open decision, L-12). Retrieval is via `INDEX.md`/`SKILL.md`, so impact is low; do not churn the dumps without that decision |
| Router names a skill that is not installed | `cloudflare` product table names ~15 not-installed skills inline (L-10) | Add "(not installed)" qualifiers inline or move the annotation to the table header — a multi-row edit, not a one-liner |
| A skill's examples reference a stack the repo does not have | Upstream skill vendored as-is (Hilt, Retrofit, Hono, Spring, JPA, Maestro…) | Scope-label the section ("generic reference — not in this repo", "adoption required") per §4.1; do not delete useful generic material, and do not present it as installed |
| `metadata.version` / `last-reviewed` missing or stale | Only 18/84 skills carry `metadata.version`; review dates were attached to wrong pins before (media3 1.10.1) | Set on next touch per Standard §6; when setting `last-reviewed`, re-check pins against `gradle/libs.versions.toml` — a date alone is not verification |
| Index rows do not match the filesystem | Index hand-edited, or a skill changed without regenerating | Never hand-edit the index — re-run `09_generate_index.py`. If it fails, read its error: it names the missing/extra skill |
| External URLs in a skill may be stale | Upstream docs move (e.g. `durable-objects` retrieval URLs, C8-15; `ffmpeg` platform limits, C8-17; SKAdNetwork list, C8-18) | Fetch each URL once and record the check date in the skill; do not assert a value you did not fetch |

## 10. What this policy does not do

- It does not introduce a CI job, a scheduled audit, or any new
  tooling. `09_generate_index.py` and the §6 one-liners are the only
  executable maintenance aids, and both are run by hand.
- It does not change any skill's content, category, or status. Status
  changes come from a stage's evidence, not from this policy.
- It does not settle the open decisions in `09_DEFERRED_IMPROVEMENTS.md`.
  Those need their owners; this policy only says how to record and
  revisit them.
