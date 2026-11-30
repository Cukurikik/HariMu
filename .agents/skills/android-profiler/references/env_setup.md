## Set `$SKILL_ROOT`

Every file this skill references - workflow markdown, reference docs, helper
scripts, and downloaded dependencies - is written in the form `$SKILL_ROOT/...`,
relative to the **skill root** (the directory holding this skill's `SKILL.md`).

In this repo the skill root is `.agents/skills/android-profiler`, relative to
the checkout root. Set it from the repo root:

```bash
# From the repo root (the checkout containing .agents/skills/):
export SKILL_ROOT="$PWD/.agents/skills/android-profiler"
```

Or derive it from the `SKILL.md` file you loaded, instead of hard-coding any
absolute path:

```bash
# SKILL_MD is the path of the SKILL.md you loaded for this skill:
export SKILL_ROOT="$(dirname "$SKILL_MD")"
```

`$SKILL_ROOT` is a shell variable: it does **not** persist across agent
sessions or turns that start a new shell. Re-derive it at the start of each
session from the `SKILL.md` location (as above) instead of assuming a previous
export is still set. Never invent a path such as
`/absolute/path/to/skills/profilers/android-profiler` — that layout does not
exist in this repo.
