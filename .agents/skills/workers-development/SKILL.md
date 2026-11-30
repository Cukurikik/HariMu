---
name: workers-development
description: Run, inspect, and debug Cloudflare Workers during local development with wrangler dev (this repo's gateway), cf dev, or the Cloudflare Vite plugin, using Local Explorer to read and seed binding data and query local traces and logs. Also routes production debugging to Workers observability. Use for debugging requests whether or not the project uses Wrangler.
---

# Workers development and debugging

Use the project's existing tooling, scripts, and configuration. Installed help, the Local Explorer API schema, and current docs describe the supported operations; read them rather than guessing endpoints or flags.

Choosing between the Cloudflare/workers skills: start with the `cloudflare` skill — it is the selection router (`cloudflare` selects, `cloudflare-deploy` deploys, `cloudflare-worker-dev` codes).

In this repo the gateway is Wrangler-managed (`backend/ai-gateway`, `wrangler.toml`, `npm run dev` → `wrangler dev`), so **Wrangler is the first path here** — `cf dev` / Local Explorer / the Cloudflare MCP server are the alternative for `cf` projects, not the default.

| Need | Tools and discovery |
| --- | --- |
| Run locally | Use the project's existing dev command: `wrangler dev` for this repo's gateway (`backend/ai-gateway`, `npm run dev`); `cf dev` in a `cf` project, otherwise the Wrangler or Cloudflare Vite dev script. See [local development](https://developers.cloudflare.com/workers/local-development/index.md). |
| Inspect or seed local binding data | [Local Explorer](https://developers.cloudflare.com/workers/local-development/local-explorer/index.md) is a UI and API for local KV, R2, D1, SQLite-backed Durable Objects, and Workflows, and can trigger Cron handlers. Open `/cdn-cgi/local/explorer` on the dev server's origin. |
| Debug local requests | Local Explorer captures traces and logs from every local invocation, including binding operations, without code changes. Check traces before adding logging. |
| Debug a deployed Worker | Choose logs, traces, or metrics with [Workers observability](https://developers.cloudflare.com/workers/observability/index.md), or the `cloudflare` skill's observability reference when installed. If the Cloudflare MCP server is connected in your environment (bundled with the Cloudflare Vite plugin — not connected in this repo), use `search` to find the [Workers Observability API](https://developers.cloudflare.com/api/resources/workers/subresources/observability/index.md) operations, then `execute` to call them, scoped to the target account, Worker, and time window. |

## Verify before you finish

1. **Dev server up** — the local dev command is running and serving requests (not just started).
2. **Trace captured** — a trace/log exists for the request you debugged; check traces before adding logging, and after the fix confirm the new trace shows the expected behaviour.
3. **Binding state as expected** — the bindings the request touched hold the values you expect (local vs `remote: true` — see below); re-check after any seeding or write.

## Use the Local Explorer API

When the dev server detects an AI agent, including under `cf dev`, it prints a hint with the API URL and relevant endpoints. Fetch the OpenAPI specification from `/cdn-cgi/local/explorer/api` on the dev server's origin, then extract only the operations the task needs. If no hint appears, request that URL directly. If the API or an operation is missing, compare the installed Wrangler or Vite plugin version against the requirements in the Local Explorer docs.

Bindings are simulated locally by default, but a binding set to `remote: true` reaches the real deployed resource while the Worker runs locally. Traces also capture those remote calls. Identify which bindings are remote before seeding or writing data.

## Skill feedback

If the user reports that this skill gave incorrect or outdated guidance, or is missing information, read [references/skill-feedback.md](references/skill-feedback.md).
