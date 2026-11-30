# HariMu Agent Skills — Documentation Home

**Repository:** `Cukurikik/HariMu`, branch `main`.
**What this is:** the documentation system for HariMu's agent-skill
collection — 84 skills that teach an agent how to work on the HariMu
Android app (Kotlin + Jetpack Compose, ±182 catalogue entries across
7 groups), its Cloudflare Workers AI gateway, and the design, quality,
and method work around them.

**What this is not:** the skills themselves. The skills live in
`.agents/skills/` (83 directories, one `SKILL.md` each) plus the root
project skill `./SKILL.md`. Everything under `Docs/AgentSkills/` is
*about* the skills: catalogue, standards, audit record, roadmap, and
maintenance. Do not edit a skill by editing a file here.

## Start here

| I want to… | Go to |
|---|---|
| Find a skill for a task | [`INDEX.md`](INDEX.md) (the catalogue — all 84 skills) and [`MAINTENANCE/09_SKILL_SELECTION_GUIDE.md`](MAINTENANCE/09_SKILL_SELECTION_GUIDE.md) (how to choose) |
| Understand what a skill should look like | [`STANDARDS/02_SKILL_DOCUMENTATION_STANDARD.md`](STANDARDS/02_SKILL_DOCUMENTATION_STANDARD.md) (§7 is the quality checklist) |
| Know the categories and how skills relate | [`STANDARDS/02_SKILL_TAXONOMY_AND_RELATIONSHIPS.md`](STANDARDS/02_SKILL_TAXONOMY_AND_RELATIONSHIPS.md) (12 categories, overlap clusters, dead-link register) |
| Know the metadata / layout rules | [`STANDARDS/02_SKILL_METADATA_AND_STRUCTURE_GUIDE.md`](STANDARDS/02_SKILL_METADATA_AND_STRUCTURE_GUIDE.md) (§6 is the scriptable checks) |
| Add, update, audit, validate, or retire a skill | [`MAINTENANCE/09_MAINTENANCE_AND_UPDATE_POLICY.md`](MAINTENANCE/09_MAINTENANCE_AND_UPDATE_POLICY.md) |
| See what is still open or deferred | [`MAINTENANCE/09_DEFERRED_IMPROVEMENTS.md`](MAINTENANCE/09_DEFERRED_IMPROVEMENTS.md) (all 38 open Stage 8 rows, owner decisions, future candidates) |
| See what changed, stage by stage | [`CHANGELOG.md`](CHANGELOG.md) |
| See the audit evidence | [`AUDIT/`](AUDIT/) — inventory, findings register, remediation reports, Stage 8 regression audit |
| See the plan that was executed | [`ROADMAP/`](ROADMAP/) — remediation plan and implementation order |

## How to find a skill

1. **Read the task, not the skill name.** Match the task's trigger
   words to a skill's frontmatter `description` — that is the text a
   loader reads first. The catalogue (`INDEX.md`) lists every
   description in one place.
2. **Narrow by category.** The 12 categories in the taxonomy
   (CAT-01 project core … CAT-12 Cloudflare edge) are the first cut;
   each category names its hub skill.
3. **Use the selection guide** (`MAINTENANCE/09_SKILL_SELECTION_GUIDE.md`)
   when two skills both match — it has the decision procedure and the
   task→skill mappings, including the Cloudflare 12-skill router.
4. **Load the root skill first for HariMu work.** `harimu-android-dev`
   (`./SKILL.md`) is the authority on architecture, DI (manual
   `AppContainer`, no Hilt), dependency rules, and the tool catalogue
   (`02-KATALOG-FITUR.md`). Where a specialist skill contradicts it,
   the root skill wins.
5. **Check the status columns in the index.** One skill is
   **quarantined** (`api-endpoint-creator` — do not use, D-API pending);
   seven skills carry an **ISSUES** Stage 8 verdict (a repairable
   Medium still open — usable, but read the defect first).

## How to add / update / retire a skill

Short version — the full procedure, including validation and the
lock-refresh steps, is in
[`MAINTENANCE/09_MAINTENANCE_AND_UPDATE_POLICY.md`](MAINTENANCE/09_MAINTENANCE_AND_UPDATE_POLICY.md):

- **Add:** verify the use case is not already handled (Stage 7 rules);
  create `.agents/skills/<kebab-case-name>/SKILL.md` with `name` +
  `description` frontmatter (`name` == directory); assign exactly one
  taxonomy category; name its hub and handoffs; check the dead-link
  register before citing any neighbour; add it to `skills-lock.json`
  (local entry, `skillPath: null`) and regenerate the index.
- **Update:** re-read the skill, apply the Standard §7 checklist to
  the change, re-run the metadata guide §6 checks, update
  `metadata.last-reviewed` (and `metadata.version` on a
  behaviour-changing edit), append a `CHANGELOG.md` entry, and
  regenerate the index if the description, category, or status changed.
- **Retire:** only by a Stage 3-style decision with evidence
  (quarantine → retire, never silent delete). Remove the directory,
  the lock entry, and the index row in the same change.

## Current status — honest snapshot (2026-11-30)

| Measure | Number | Source |
|---|---:|---|
| Skills inventoried | **84** (83 directories + root skill) | `AUDIT/00_REPOSITORY_SKILL_INVENTORY.md` |
| Stage 1 findings registered | **393** (1 Critical, 68 High, 142 Medium, 125 Low, 57 Informational) | `AUDIT/01_FINDINGS_REGISTER.md` |
| Stage 1 Critical/High | **69** — 64 fixed, 1 fixed-as-scoped, **4 still open** | `AUDIT/08_CROSS_SKILL_REGRESSION_AUDIT.md` §2 |
| Remediation completed | P0 20/20 · P1 23/23 · P2 39/39 · P3 1/1 · No change 1 (`mobile-design`) | `CHANGELOG.md` Stages 4–7 |
| Stage 8 remaining defects | **90 found → 38 open** after 52 trivial repairs (10 Medium, 13 Low, 15 Informational; 1 row, L-4, is a fragment error, not a defect) | `AUDIT/08_CROSS_SKILL_REGRESSION_AUDIT.md` §0/§5 |
| Skills with no defect above Low | **77 / 84** (58 fully clean + 16 Low/Info-only + 3 decision-only) | Stage 8 §0 |
| Skills with a repairable Medium open | **7** (`android-testing`, `api-endpoint-creator`, `cloudflare-worker-dev`, `cloudflare-workers-ai`, `impeccable`, `media3-inspector-metadata-thumbnails`, `media3-test-utils-robolectric`) | Stage 8 §1 |
| Quarantined skill | **1** — `api-endpoint-creator` (Stage 1's only Critical finding; D-API owner decision still deferred) | Stage 8 §2 |
| `skills-lock.json` | **84/84 entries**, but hashes computed over HEAD `2c45e90`; **84/84 stored hashes differ from the working tree** (all skill edits since are uncommitted) — refresh after commit | `MAINTENANCE/09_MAINTENANCE_AND_UPDATE_POLICY.md` §5 |
| Skill-check harness / CI job | **None exists.** No test, linter, or workflow validates skills; the metadata guide §6 checks are hand-run one-liners and the index generator is the only validation script | `AUDIT/00_REPOSITORY_SKILL_INVENTORY.md` §2 |
| New skills created in Stages 0–9 | **0** — count stayed 84 throughout | `AUDIT/07_P3_AND_FUTURE_REPORT.md` §6 |

The four still-open Critical/High findings are all in slice B and all
recorded as open, not hidden: `api-endpoint-creator` finding 1
[Critical] (mitigated by quarantine, D-API undecided),
`cloudflare-worker-dev` findings 5 (dead `pairs-with` entries, M-2)
and 6 (CORS `*` default, M-3), and `cloudflare` finding 3 [High,
downgraded to Low in Stage 8] (`cf` CLI default unverified, L-9).
The full open list is in `MAINTENANCE/09_DEFERRED_IMPROVEMENTS.md`.

## Layout of this directory

```text
Docs/AgentSkills/
├── README.md                  this file — entry point
├── INDEX.md                   catalogue: all 84 skills (generated, see below)
├── CHANGELOG.md               stage-by-stage changelog (Stages 0–9)
├── AUDIT/                     inventory, audit, findings, remediation reports
│   ├── 00_REPOSITORY_SKILL_INVENTORY.md
│   ├── 00_SKILL_DIRECTORY_MAP.md
│   ├── 01_INDIVIDUAL_SKILL_AUDIT.md
│   ├── 01_FINDINGS_REGISTER.md
│   ├── 04_P0_REMEDIATION_REPORT.md
│   ├── 05_P1_REMEDIATION_REPORT.md
│   ├── 06_P2_REMEDIATION_REPORT.md
│   ├── 07_P3_AND_FUTURE_REPORT.md
│   ├── 08_CROSS_SKILL_REGRESSION_AUDIT.md
│   └── 08_CONFLICTS_DUPLICATION_AND_LINK_CHECK.md
├── STANDARDS/                 documentation standard, taxonomy, metadata guide
│   ├── 02_SKILL_DOCUMENTATION_STANDARD.md
│   ├── 02_SKILL_METADATA_AND_STRUCTURE_GUIDE.md
│   └── 02_SKILL_TAXONOMY_AND_RELATIONSHIPS.md
├── ROADMAP/                   remediation plan + implementation order
│   ├── 03_ALL_SKILLS_REMEDIATION_PLAN.md
│   └── 03_IMPLEMENTATION_ORDER.md
└── MAINTENANCE/               Stage 9 maintenance system
    ├── 09_SKILL_SELECTION_GUIDE.md
    ├── 09_MAINTENANCE_AND_UPDATE_POLICY.md
    ├── 09_DEFERRED_IMPROVEMENTS.md
    └── 09_generate_index.py   regenerates INDEX.md (stdlib + PyYAML only)
```

## How the index is maintained

`INDEX.md` is **generated**, not hand-written, by
`MAINTENANCE/09_generate_index.py` from the live `SKILL.md`
frontmatter. The script asserts 84/84 skills, `name` == directory,
a description present on every skill, and that its category /
remediation / Stage 8 tables cover exactly the discovered skills —
and fails loudly instead of writing a wrong catalogue. Re-run it
after any skill add, removal, rename, re-categorisation, or status
change; do not hand-edit the table. That script is the only
automation in this system. There is no CI job, no scheduled check,
and no loader that reads the index — nothing here pretends otherwise.
(Proposed future automation, and why it does not exist yet, is in
the maintenance policy §7.)

## Conventions and limits worth knowing before you touch anything

- **Operating contract:** the staged program's rules (inventory
  before action, no invented facts, no blanket rewrites, preserve
  intent, validate and report honestly) are in the Stage 0–11 prompt
  file the coordinator holds; Stage 9 changed no skill file and made
  no commit, push, merge, or branch change.
- **No loader is in this repo.** Nothing in the repo reads
  `.agents/skills/`, `skills-lock.json`, or the frontmatter fields —
  which agent system loads the skills and which fields it honours is
  unverified from repo evidence alone (inventory §4). Treat every
  metadata rule as a proposal until the loading environment is
  confirmed; do not build a loader around the lock.
- **The lock is provenance, not a catalogue.** `skills-lock.json`
  records where 20 vendored skills came from (upstream repo, commit,
  hash); the other 64 entries are local (`skillPath: null`). It must
  be refreshed after the skill edits are committed — see the
  maintenance policy §5 for the exact algorithm (vercel-labs/skills
  folder hash, verified 84/84 against HEAD `2c45e90` in Stage 9).
- **Vendored dumps are upstream docs, not HariMu-authored.**
  `cloudflare-deploy/references/` (307 files) and
  `cloudflare/references/` (129 files) are reference dumps; whether
  they are edited at all is an open decision (L-12).
- **Known stale text:** the root skill's frontmatter still says
  "±160 tool" while `02-KATALOG-FITUR.md` counts 182 entries / 7
  groups (residual of Stage 1 finding R00-2, recorded as N-2 in the
  deferred list). The index quotes the frontmatter verbatim and
  footnotes the discrepancy rather than silently correcting it.
