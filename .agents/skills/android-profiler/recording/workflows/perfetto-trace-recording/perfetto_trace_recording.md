Records Java/native heap dumps, system traces, or custom configs via
Perfetto helper scripts on Android.
keywords:
- perfetto
- record
- system trace
- heap dump
- memory leak

## - custom config

> \[!IMPORTANT\] **Scope:** This guide is **strictly for recording traces on
> Android devices** . For other platforms (Linux, macOS, or Chrome), refer to the
> platform documentation on [perfetto.dev/docs](https://perfetto.dev/docs/).

Rather than running raw `adb` commands, use the official Perfetto helper
scripts. They automatically handle pushing configurations, starting tracing
daemons, pulling the trace file, and optionally opening it in the browser.

Ensure **Developer options** and **USB debugging** are enabled, and your device
is connected via USB before starting.

---

## 0. Download the Helper Scripts

Download the helper scripts from the official Perfetto repository, pinned to
release tag `v59.1` (2026-10-23). Never fetch from the `main` branch: an
unpinned fetch runs whatever `main` holds at that moment, with no version to
reproduce or roll back to.

```bash
PERFETTO_TAG="v59.1"
TOOLS_URL="https://raw.githubusercontent.com/google/perfetto/${PERFETTO_TAG}/tools"

# Java Heap Dump (ART)
curl -O "$TOOLS_URL/java_heap_dump"

# Native Heap Profiling (heapprofd)
curl -O "$TOOLS_URL/heap_profile"

# CPU Stack Sampling (traced_perf)
curl -O "$TOOLS_URL/cpu_profile"

# General Tracing (Ftrace, ATrace, custom configs)
curl -O "$TOOLS_URL/record_android_trace"
```

Verify every downloaded file against the tag **before** executing it. The
GitHub contents API returns the git blob SHA for each file at the tag; compare
it with `git hash-object` of the download (needs network; unauthenticated
calls are rate-limited to 60/hour):

```bash
for f in java_heap_dump heap_profile cpu_profile record_android_trace; do
  expected=$(curl -s "https://api.github.com/repos/google/perfetto/contents/tools/$f?ref=${PERFETTO_TAG}" \
    | grep '"sha"' | head -1 | cut -d'"' -f4)
  actual=$(git hash-object "$f")
  [ "$expected" = "$actual" ] || { echo "MISMATCH for $f — do not run it"; exit 1; }
done
chmod +x java_heap_dump heap_profile cpu_profile record_android_trace
```

Network is required for the download and the check. Fallback when there is no
network, or the check fails: do not run the helpers at all — record the trace
with the device's own `trace_processor` if present, or analyse an existing
trace with this skill's bundled wrapper
(`$SKILL_ROOT/references/perfetto/bin/trace_processor`, see
`references/perfetto/setup.md`).

---

## 1. Memory Tracing

Use these tools to analyze memory leaks, object retention, C/C++ allocations, or
system-wide memory counters.

### A. Java Heap Dump (ART)

Capture a snapshot of all Java objects in a process to investigate memory leaks.
Reference docs: <https://perfetto.dev/docs/data-sources/java-heap-profiler>.

```bash
# Trigger a Java heap dump for a specific app
./java_heap_dump -n YOUR_APP_PACKAGE_NAME -o ./heap_dump.perfetto-trace
```

### B. Native C/C++ Heap Profiling (heapprofd)

Track C/C++ memory allocations (malloc/free) to find native leaks. Reference
docs: <https://perfetto.dev/docs/data-sources/native-heap-profiler>.

```bash
# Profile native allocations for a specific app
./heap_profile -n YOUR_APP_PACKAGE_NAME

# Profile with custom sampling interval (default is 4096 bytes)
./heap_profile -n YOUR_APP_PACKAGE_NAME -i 2048
```

### C. System-wide Memory Counters

Track RSS, Swap, and process stats over time. Reference docs:
<https://perfetto.dev/docs/data-sources/memory-counters-sys-stats>.

**Note:** To record memory counters, you must use a custom config via
`record_android_trace` (see Section 4).

---

## 2. Stack Sampling / Callstack Profiling (traced_perf)

Identify CPU hotspots in C/C++ or Rust code by periodically sampling callstacks.
Reference docs: <https://perfetto.dev/docs/data-sources/cpu-profiler>.

```bash
# Profile CPU usage by sampling callstacks at 100Hz (default) for 10 seconds
./cpu_profile -n YOUR_APP_PACKAGE_NAME -d 10000

# Profile at a custom frequency (e.g., 200Hz)
./cpu_profile -n YOUR_APP_PACKAGE_NAME -f 200
```

---

## 3. System Tracing (CPU, Scheduling, \& ATrace)

Investigate jank, slow transitions, CPU scheduling, and system calls. Reference
docs: <https://perfetto.dev/docs/data-sources/ftrace>.

You can specify duration, buffer size, and categories directly on the command
line:

```bash
# Record scheduling, frequency, and window manager events for 5 seconds
./record_android_trace -t 5s -b 32mb sched gfx wm -a YOUR_APP_PACKAGE_NAME
```

Common categories: `sched` (CPU scheduling), `freq` (CPU frequency), `gfx`
(Graphics), `am` (Activity Manager), `wm` (Window Manager), `view` (View
System).

---

## 4. Custom Configs (Mix \& Match Data Sources)

If you need a custom mixture of data sources (e.g., combining Java heap dumps
with ftrace), or control that command-line flags do not offer (ring buffers,
long traces, per-counter polling), synthesize a config:

1. **Read the config reference:** `$SKILL_ROOT/recording/workflows/perfetto-trace-recording/references/trace_config_reference.md` explains config structure and data sources, pointing to exemplar configs in `$SKILL_ROOT/recording/workflows/perfetto-trace-recording/references/example-configs/` that you can start from and merge. For other sources, consult the official guide at <https://perfetto.dev/docs/data-sources/>.
2. **Save the Config:** Write the synthesized text configuration to a local file (e.g., `config.pftxt`).
3. **Execute the Trace:** Run the trace using the general recorder script `record_android_trace` (specialized scripts do not accept custom configs):

```bash
./record_android_trace -c config.pftxt -o ./my_trace.perfetto-trace
```

If the config has a typo, this fails fast with a parse error naming the bad
field - fix the config and retry.