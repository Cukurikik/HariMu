---
name: android-benchmark-comparison
description: Use when comparing physical Android benchmark configurations, investigating inconsistent rankings, or selecting an Android default from measured results. Do not use for code-level Compose performance diagnosis without a configuration comparison.
---

# Android benchmark comparison

## Status in this repo — general-method skill, no HariMu wiring

There is no benchmark module, no macrobenchmark or Baseline Profile dependency, and no device lab or runbook in this repo. Do not present any step below as runnable against HariMu today: setting up a benchmark module, a Macrobenchmark suite, or Baseline Profiles is explicit pre-work (a new module + dependencies), not a step you can run. The procedure below is a general method for comparing physical Android configurations once such a setup exists; use it to design the comparison and its report, not to claim one has been run.

## Boundaries — related skills

- **This skill** owns the A/B comparison *method*: how to run a controlled configuration comparison and how to decide from it (balanced/reversed run order, missing/failed/excluded runs, unrounded aggregation, provisional defaults on reversal).
- **`android-profiler`** owns trace *execution and analysis*: recording and querying Perfetto traces. When a comparison needs trace evidence, the traces come from `android-profiler`; this skill says which traces to collect and how to interpret the comparison.
- **`android-performance-observability`** owns measurement *strategy*: which measurement (Macrobenchmark, Baseline Profile, Perfetto, JankStats, Play Vitals) answers the symptom. It already states this division ("`android-benchmark-comparison` owns the A/B trace-comparison method").
- Whether this skill stays standalone or folds into `android-profiler` is **undecided (D-BENCH)** — see the note at the end of this file. `android-profiler` now carries the reciprocal boundary (added by the P2 consolidator).

## Core principle

Treat a physical Android configuration comparison as a reproducible experiment:
verify comparable workloads and device conditions before interpreting a ranking
or choosing a default.

## Procedure

1. State the decision, configurations, workloads, metric definitions, and
   repetitions. Preserve exact build identity, configuration, raw results, and
   traces; then verify every intended case and iteration ran. Distinguish
   missing, failed, and excluded runs; do not compare only the fastest
   survivors.
2. Control and record relevant device conditions, including device model and
   state, thermal and power mode, display brightness, background load, and
   network or input conditions. Keep device-specific commands and CPU masks in
   the comparison's own raw-evidence location (there is no project runbook
   in this repo — record the location in the final report, step 7).
3. Balance or reverse run order and repeat the comparison. Report the spread
   and whether the ordering holds; do not discard slow iterations after seeing
   the result.
4. When rankings reverse or variability is material, defer a firm default
   decision until the reversal is resolved. Give the complete next comparison,
   not just its first blocker: confirm the same named cases and iterations,
   repeat with balanced or reversed run order, and inspect trace data whose
   timestamps overlap each measured interval for placement, contention, or
   thermal changes. Fixed-performance mode does not
   prove CPU placement. If an affinity experiment was attempted, discover the
   device topology and verify placement during the measured interval. Restore
   the recorded original affinity settings after the experiment and verify that
   restoration before another run; do not merely note that restoration needs
   checking. Label verified affinity runs as controlled comparisons. If the
   original settings or any other check are unavailable, state the gap and keep
   any default choice explicitly provisional.
5. Calculate summaries from unrounded observations, then round only for
   presentation. Name the aggregation explicitly: the mean of per-run
   percentiles is not a percentile of pooled observations. Choose an
   aggregation that answers the stated decision; do not prescribe one statistic
   universally.
6. Separate controlled-experiment evidence from normal user performance. If
   several conditions changed together, report the comparison as more
   controlled but do not attribute its whole difference to one control. Use
   CPU frame-duration evidence to inform a visual quality/performance decision,
   without claiming it measures GPU shader time.
7. Finish with the raw-evidence location, completed-case counts, variability,
   trace findings, controls and restoration status, plus the bounded decision
   or remaining uncertainty. When a reversal is unresolved, state the full
   sequence still needed: matching coverage, balanced or reversed order,
   measured-interval trace inspection, and restoration of any changed affinity
   settings. If fixed-performance mode or an affinity command is cited, state
   that neither proves CPU placement without trace verification. Name *run order* explicitly in the recommendation: a "balanced
   comparison" alone does not tell the team to balance or reverse run order.
   Label any earlier default choice provisional.

## Boundaries

- A single stable benchmark run can support a narrow observation, but not a
  robust configuration ranking.
- Do not turn a device-specific CPU mask, brightness value, iteration count, or
  summary statistic into a permanent default.
- When traces or repeat coverage cannot resolve a reversal, keep the default
  unchanged or make a provisional decision with that limitation explicit.

## Running a comparison — minimal spine

This is a method note, not a runnable workflow: it has no commands of its own
because the lab setup it assumes does not exist in this repo. When a
comparison is run (on a device/lab set up for it), the spine is:

1. **Inputs:** the named decision, the two (or more) configurations, the
   workload, the metric definitions, and the repetition count (step 1).
2. **Run:** execute the cases in balanced or reversed order (step 3),
   recording device conditions per run (step 2). Capture traces with the
   `android-profiler` skill wherever a placement, contention, or thermal
   claim needs evidence — this skill does not record traces itself.
3. **Store:** keep the raw results and traces in one named location recorded
   in the final report; never report a summary without its raw-evidence
   location.
4. **Report:** raw-evidence location, completed-case counts (missing / failed
   / excluded distinguished), variability and whether the ordering holds,
   trace findings, controls and affinity-restoration status, plus the bounded
   decision or the remaining uncertainty (step 7).
5. **Stop condition:** if the ranking reverses and the reversal cannot be
   resolved with traces and repeat coverage, stop — keep the default
   unchanged or label the choice provisional and state the full sequence
   still needed. Do not ship a default from a single stable run.

## Open decision — D-BENCH (deferred)

**Question for the owner:** should this skill survive as a standalone method
note, or fold into `android-profiler`? Evidence for keeping it standalone:
its experimental discipline (missing/failed/excluded runs, balanced order,
affinity restoration, unrounded aggregation) is specific to *comparing*
configurations, not to recording or analysing a single trace, and
`android-performance-observability` already routes the A/B comparison job to
this skill. Evidence for folding: it has no executable content of its own and
no HariMu wiring, so on its own it can only be read, not run. No merge is
proposed and none has been made; the boundary lines above describe the
current division of labour, not a decided outcome.
