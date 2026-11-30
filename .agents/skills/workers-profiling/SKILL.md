---
name: workers-profiling
description: Profile or debug CPU usage and memory allocation in deployed Cloudflare Workers and Durable Objects. Then use this information to optimize your code.
---

# Workers profiling

Find expensive functions or memory allocations in deployed code and come up with ways to fix them.

Choosing between the Cloudflare/workers skills: start with the `cloudflare` skill — it is the selection router (`cloudflare` selects, `cloudflare-deploy` deploys, `cloudflare-worker-dev` codes).

In this repo the Worker is `harimu-ai-gateway` (`backend/ai-gateway/wrangler.toml`); confirm the deployed version in the Cloudflare dashboard (Workers & Pages → `harimu-ai-gateway`) before profiling, and profile that version — not whatever is on your branch.

## Retrieve the docs

Start with the [production profiling guide](https://developers.cloudflare.com/workers/observability/profiling-in-production/index.md) to understand how
Workers and Durable Objects profiling works.

## Profiling steps

1. Identify the symptom and affected workload: CPU usage, latency, allocation pressure, or memory growth.
2. Confirm the account, Worker, environment, and deployed version with the user.
3. For a Durable Object, also confirm its owning Worker, namespace, and instance.
4. Choose CPU or heap profiling from the current guide's supported types and meanings.

Where possible, use the [`cf` CLI](https://developers.cloudflare.com/cf/index.md) to capture profiles. If the user requests `cf`, inspect the installed version's command help and schema where available.

If `cf` isn't available, do **not** ask the user to install it just to capture a profile. Use the Workers dashboard profiling flow described in the [production profiling guide](https://developers.cloudflare.com/workers/observability/profiling-in-production/index.md) instead — this repo's gateway is Wrangler-managed (`backend/ai-gateway`) and `cf` is not installed here.


The profiling API will return a pprof file which you can analyze directly, or using appropriate tools like Go's `pprof` utility.

## Inspect the evidence

Before analysing, confirm the profile is valid: its version/timestamp matches the deployed version confirmed in step 2, it is not empty, and its symbols are present. A stale, empty, or symbol-less profile is not evidence — re-capture before optimising.

- Read the pprof file and analyse it for hotspots
- Map hotspots to functions and source locations when evidence supports it; report missing symbols or source mappings.
- If filenames and function names are pointing at the generated JavaScript, consider suggesting to the user to enable source maps and re-do the profiling.

## Optimise

Propose the smallest code change supported by the capture which resolves the issues identified.

## Report findings

Return a concise report with:

- Evidence for each finding: file, function, source location, and metric with units, where available.
- The smallest actionable change and how to check its effect.

## Skill feedback

If the user reports that this skill gave incorrect or outdated guidance, or is missing information, read [references/skill-feedback.md](references/skill-feedback.md).
