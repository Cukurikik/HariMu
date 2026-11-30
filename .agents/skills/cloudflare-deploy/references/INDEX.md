<!-- 307 reference files in 60 product directories. -->
# Cloudflare Deploy — Reference Index

> Generated structurally 2026-11-30 from the files themselves. Descriptions are each file's own first heading or first paragraph, copied verbatim — not summaries, not invented. If a file changes, its index line is stale until regenerated.

## Retrieval rule (read this before opening files)

1. Start at the product directory's `README.md` — it is the map for that product. 2. Then read **only the one file matching the task** (`api.md` for endpoints, `configuration.md` for setup, `gotchas.md` for failures, `patterns.md` for recipes). 3. Never load a whole product directory: this library is 307 files / ~46k lines and will blow the context budget. 4. File not listed here does not exist — do not guess a path; check the directory listing.

## agents-sdk — Cloudflare Agents SDK enables building AI-powered agents on Durable Objects with state, WebSockets, SQL, scheduling, and AI integration.

- [README.md](agents-sdk/README.md) — Cloudflare Agents SDK enables building AI-powered agents on Durable Objects with state, WebSockets, SQL, scheduling, and AI integration.
- [api.md](agents-sdk/api.md) — For AI chat with auto-streaming, message history, tools, resumable streaming.
- [configuration.md](agents-sdk/configuration.md) — **Best practice:** Define all DO bindings in Env interface for type safety.
- [gotchas.md](agents-sdk/gotchas.md) — **Cause:** Mutating state directly or not calling `setState()` after modifications
- [patterns.md](agents-sdk/patterns.md) — Patterns & Use Cases

## ai-gateway — Expert guidance for implementing Cloudflare AI Gateway - a universal gateway for AI model providers with analytics, caching, rate limiting, and routing capabilities.

- [README.md](ai-gateway/README.md) — Expert guidance for implementing Cloudflare AI Gateway - a universal gateway for AI model providers with analytics, caching, rate limiting, and routing capabilities.
- [configuration.md](ai-gateway/configuration.md) — AI > AI Gateway > Create Gateway > Configure (auth, caching, rate limiting, logging)
- [dynamic-routing.md](ai-gateway/dynamic-routing.md) — Configure complex routing in dashboard without code changes. Use route names instead of model names.
- [features.md](ai-gateway/features.md) — Dashboard: Settings → Cache Responses → Enable
- [sdk-integration.md](ai-gateway/sdk-integration.md) — AI Gateway SDK Integration
- [troubleshooting.md](ai-gateway/troubleshooting.md) — **Check:** `response.headers.get('cf-aig-cache-status')` → HIT or MISS

## ai-search — Expert guidance for implementing Cloudflare AI Search (formerly AutoRAG), Cloudflare's managed semantic search and RAG service.

- [README.md](ai-search/README.md) — Expert guidance for implementing Cloudflare AI Search (formerly AutoRAG), Cloudflare's managed semantic search and RAG service.
- [api.md](ai-search/api.md) — **Operators:** `eq`, `ne`, `gt`, `gte`, `lt`, `lte`
- [configuration.md](ai-search/configuration.md) — Dashboard: AI Search → Create Instance → Select R2 bucket
- [gotchas.md](ai-search/gotchas.md) — **Timestamp precision:** Use seconds (10-digit), not milliseconds.
- [patterns.md](ai-search/patterns.md) — AI Search Patterns

## analytics-engine — Expert guidance for implementing unlimited-cardinality analytics at scale using Cloudflare Workers Analytics Engine.

- [README.md](analytics-engine/README.md) — Expert guidance for implementing unlimited-cardinality analytics at scale using Cloudflare Workers Analytics Engine.
- [api.md](analytics-engine/api.md) — Fire-and-forget (returns `void`, not Promise). Writes happen asynchronously.
- [configuration.md](analytics-engine/configuration.md) — **Mitigate sampling:** Pre-aggregate, use multiple datasets, write only critical metrics.
- [gotchas.md](analytics-engine/gotchas.md) — **Problem:** Queries return fewer points than written at >1M writes/min.
- [patterns.md](analytics-engine/patterns.md) — Analytics Engine Patterns

## api — Guide for working with Cloudflare's REST API - authentication, SDK usage, common patterns, and troubleshooting.

- [README.md](api/README.md) — Guide for working with Cloudflare's REST API - authentication, SDK usage, common patterns, and troubleshooting.
- [api.md](api/api.md) — **Create token**: Dashboard → My Profile → API Tokens → Create Token
- [configuration.md](api/configuration.md) — **Security:** Never commit tokens. Use `.env` files (gitignored) or secret managers.
- [gotchas.md](api/gotchas.md) — **Problem:** Go SDK requires `cloudflare.F()` wrapper for optional fields.
- [patterns.md](api/patterns.md) — **Problem:** API returns paginated results. Default page size is 20.

## api-shield — Expert guidance for API Shield - comprehensive API security suite for discovery, protection, and monitoring.

- [README.md](api-shield/README.md) — Expert guidance for API Shield - comprehensive API security suite for discovery, protection, and monitoring.
- [api.md](api-shield/api.md) — Base: `/zones/{zone_id}/api_gateway`
- [configuration.md](api-shield/configuration.md) — **Body inspection:** Supports `application/json`, `*/*`, `application/*`. Disable origin MIME sniffing to prevent bypasses.
- [gotchas.md](api-shield/gotchas.md) — **Cause:** Classic rules still active, conflicting with new system
- [patterns.md](api-shield/patterns.md) — Detects sequential resource access (e.g., `/users/1`, `/users/2`, `/users/3`).

## argo-smart-routing — Cloudflare Argo Smart Routing is a performance optimization service that detects real-time network issues and routes web traffic across the most efficient network path. It continuously monitors net…

- [README.md](argo-smart-routing/README.md) — Cloudflare Argo Smart Routing is a performance optimization service that detects real-time network issues and routes web traffic across the most efficient network path. It continuously monitors net…
- [api.md](argo-smart-routing/api.md) — API Reference
- [configuration.md](argo-smart-routing/configuration.md) — Configuration Management
- [gotchas.md](argo-smart-routing/gotchas.md) — Best Practices Summary
- [patterns.md](argo-smart-routing/patterns.md) — **Flow:** Visitor → Edge (Lower-Tier) → [Cache Miss] → Upper-Tier → [Cache Miss + Argo] → Origin

## bindings — Expert guidance on Cloudflare Workers Bindings - the runtime APIs that connect Workers to Cloudflare platform resources.

- [README.md](bindings/README.md) — Expert guidance on Cloudflare Workers Bindings - the runtime APIs that connect Workers to Cloudflare platform resources.
- [api.md](bindings/api.md) — Cloudflare generates binding types via `npx wrangler types`. This creates `.wrangler/types/runtime.d.ts` with your Env interface.
- [configuration.md](bindings/configuration.md) — Queue consumer handler: `export default { async queue(batch, env) { /* process batch.messages */ } }`
- [gotchas.md](bindings/gotchas.md) — **Cause:** Name mismatch or not configured
- [patterns.md](bindings/patterns.md) — **Why RPC?** Zero latency (same datacenter), no DNS, free, type-safe.

## bot-management — Enterprise-grade bot detection, protection, and mitigation using ML/heuristics, bot scores, JavaScript detections, and verified bot handling.

- [README.md](bot-management/README.md) — Enterprise-grade bot detection, protection, and mitigation using ML/heuristics, bot scores, JavaScript detections, and verified bot handling.
- [api.md](bot-management/api.md) — See patterns.md for Workers examples: mobile app allowlisting, corporate proxy exemption, datacenter detection, conditional delay, and more.
- [configuration.md](bot-management/configuration.md) — Both UIs access same settings.
- [gotchas.md](bot-management/gotchas.md) — **Cause:** Bot Management didn't run (internal Cloudflare request, Worker routing to zone (Orange-to-Orange), or request handled before BM (Redirect Rules, etc.))
- [patterns.md](bot-management/patterns.md) — Bot Management Patterns

## browser-rendering — **Description**: Expert knowledge for Cloudflare Browser Rendering - control headless Chrome on Cloudflare's global network for browser automation, screenshots, PDFs, web scraping, testing, and con…

- [README.md](browser-rendering/README.md) — **Description**: Expert knowledge for Cloudflare Browser Rendering - control headless Chrome on Cloudflare's global network for browser automation, screenshots, PDFs, web scraping, testing, and con…
- [api.md](browser-rendering/api.md) — **Base:** `https://api.cloudflare.com/client/v4/accounts/{accountId}/browser-rendering`
- [configuration.md](browser-rendering/configuration.md) — **Use Cloudflare packages** - standard `puppeteer`/`playwright` won't work in Workers.
- [gotchas.md](browser-rendering/gotchas.md) — *Subject to fair-use policy.
- [patterns.md](browser-rendering/patterns.md) — Browser Rendering Patterns

## c3 — Official CLI for scaffolding Cloudflare Workers and Pages projects with templates, TypeScript, and instant deployment.

- [README.md](c3/README.md) — Official CLI for scaffolding Cloudflare Workers and Pages projects with templates, TypeScript, and instant deployment.
- [api.md](c3/api.md) — `0` success, `1` user abort, `2` error
- [configuration.md](c3/configuration.md) — C3 Generated Configuration
- [gotchas.md](c3/gotchas.md) — **Error:** "Invalid namespace ID"
- [patterns.md](c3/patterns.md) — C3 detects workspace config (`package.json` workspaces or `pnpm-workspace.yaml`).

## cache-reserve — **Decision**: Already on Smart Shield Advanced? Cache Reserve is included. Otherwise evaluate standalone purchase vs Smart Shield upgrade.

- [README.md](cache-reserve/README.md) — **Decision**: Already on Smart Shield Advanced? Cache Reserve is included. Otherwise evaluate standalone purchase vs Smart Shield upgrade.
- [api.md](cache-reserve/api.md) — **IMPORTANT**: `cache.put()` is **NOT compatible** with Cache Reserve or Tiered Cache.
- [configuration.md](cache-reserve/configuration.md) — Cache Reserve works automatically with Workers deployed via Wrangler. No special wrangler.jsonc configuration needed - enable Cache Reserve via Dashboard or API for the zone.
- [gotchas.md](cache-reserve/gotchas.md) — **Cause:** Asset is not cacheable, TTL < 10 hours, Content-Length header missing, or blocking headers present (Set-Cookie, Vary: *)
- [patterns.md](cache-reserve/patterns.md) — **Note**: This modifies response headers to meet eligibility criteria but does NOT directly control Cache Reserve storage (which is zone-level automatic).

## containers — Use when working with Cloudflare Containers: deploying containerized apps on Workers platform, configuring container-enabled Durable Objects, managing container lifecycle, or implementing stateful/…

- [README.md](containers/README.md) — Use when working with Cloudflare Containers: deploying containerized apps on Workers platform, configuring container-enabled Durable Objects, managing container lifecycle, or implementing stateful/…
- [api.md](containers/api.md) — Container Class API
- [configuration.md](containers/configuration.md) — Wrangler Configuration
- [gotchas.md](containers/gotchas.md) — Critical Gotchas
- [patterns.md](containers/patterns.md) — Routing Patterns

## cron-triggers — Schedule Workers execution using cron expressions. Runs on Cloudflare's global network during underutilized periods.

- [README.md](cron-triggers/README.md) — Schedule Workers execution using cron expressions. Runs on Cloudflare's global network during underutilized periods.
- [api.md](cron-triggers/api.md) — **JavaScript:** Same signature without types
- [configuration.md](cron-triggers/configuration.md) — **Structure:** `minute hour day-of-month month day-of-week`
- [gotchas.md](cron-triggers/gotchas.md) — **Problem:** Cron runs at wrong time relative to local timezone
- [patterns.md](cron-triggers/patterns.md) — **View logs:** `npx wrangler tail` or Dashboard → Workers & Pages → Worker → Logs

## d1 — Expert guidance for Cloudflare D1, a serverless SQLite database designed for horizontal scale-out across multiple databases.

- [README.md](d1/README.md) — Expert guidance for Cloudflare D1, a serverless SQLite database designed for horizontal scale-out across multiple databases.
- [api.md](d1/api.md) — Long-running sessions for operations exceeding 30s timeout (up to 15 min).
- [configuration.md](d1/configuration.md) — File structure: `migrations/0001_initial_schema.sql`, `0002_add_posts.sql`, etc.
- [gotchas.md](d1/gotchas.md) — **Cause:** Using string interpolation instead of prepared statements with bind()
- [patterns.md](d1/patterns.md) — **Use replicas for**: Analytics dashboards, search results, public queries (eventual consistency OK)

## ddos — Autonomous, always-on protection against DDoS attacks across L3/4 and L7.

- [README.md](ddos/README.md) — Autonomous, always-on protection against DDoS attacks across L3/4 and L7.
- [api.md](ddos/api.md) — **SDK Version**: Requires `cloudflare` >= 3.0.0 for ruleset phase methods.
- [configuration.md](ddos/configuration.md) — **Example**: Zone rule for `/api/*` overrides account-level global settings.
- [gotchas.md](ddos/gotchas.md) — **Cause**: Sensitivity too high, wrong action, or missing exceptions
- [patterns.md](ddos/patterns.md) — Layered security stack: DDoS + WAF + Rate Limiting + Bot Management.

## do-storage — Persistent storage API for Durable Objects with SQLite and KV backends, PITR, and automatic concurrency control.

- [README.md](do-storage/README.md) — Persistent storage API for Durable Objects with SQLite and KV backends, PITR, and automatic concurrency control.
- [api.md](do-storage/api.md) — DO Storage API Reference
- [configuration.md](do-storage/configuration.md) — **Migration lifecycle:** Migrations run once per deployment. Existing DO instances get new storage backend on next invocation. Renaming/removing classes requires `renamed_classes` or `deleted_class…
- [gotchas.md](do-storage/gotchas.md) — **Cause:** Multiple concurrent storage operations initiated from same event (e.g., `Promise.all()`) are not protected by input gate
- [patterns.md](do-storage/patterns.md) — DO Storage Patterns & Best Practices
- [testing.md](do-storage/testing.md) — Testing Durable Objects with storage using `vitest-pool-workers`.

## durable-objects — Expert guidance for building stateful applications with Cloudflare Durable Objects.

- [README.md](durable-objects/README.md) — Expert guidance for building stateful applications with Cloudflare Durable Objects.
- [api.md](durable-objects/api.md) — See **DO Storage** for complete storage API reference.
- [configuration.md](durable-objects/configuration.md) — Deploy: `npx wrangler deploy --env production`
- [gotchas.md](durable-objects/gotchas.md) — **Problem:** Variables lost after hibernation
- [patterns.md](durable-objects/patterns.md) — **RPC** (compat ≥2024-04-03): Type-safe, simpler, default for new projects

## email-routing — Cloudflare Email Routing enables custom email addresses for your domain that route to verified destination addresses. It's free, privacy-focused (no storage/access), and includes Email Workers for…

- [README.md](email-routing/README.md) — Cloudflare Email Routing enables custom email addresses for your domain that route to verified destination addresses. It's free, privacy-focused (no storage/access), and includes Email Workers for…
- [api.md](email-routing/api.md) — `subject`, `from`, `to`, `x-cf-spamh-score` (spam score), `message-id` (deduplication), `dkim-signature` (auth)
- [configuration.md](email-routing/configuration.md) — Dashboard: Email > Email Routing > [domain] > Settings > Email Workers > Select worker
- [gotchas.md](email-routing/gotchas.md) — **Problem:** "stream already consumed" or worker hangs
- [patterns.md](email-routing/patterns.md) — Common Patterns

## email-workers — Process incoming emails programmatically using Cloudflare Workers runtime.

- [README.md](email-workers/README.md) — Process incoming emails programmatically using Cloudflare Workers runtime.
- [api.md](email-workers/api.md) — Complete API reference for Cloudflare Email Workers runtime.
- [configuration.md](email-workers/configuration.md) — Use postal-mime v2.x, mimetext v3.x.
- [gotchas.md](email-workers/gotchas.md) — Replies fail silently without DMARC. Verify: `dig TXT _dmarc.example.com`
- [patterns.md](email-workers/patterns.md) — Email Workers Patterns

## hyperdrive — Accelerates database queries from Workers via connection pooling, edge setup, query caching.

- [README.md](hyperdrive/README.md) — Accelerates database queries from Workers via connection pooling, edge setup, query caching.
- [api.md](hyperdrive/api.md) — See README.md for overview, configuration.md for setup.
- [configuration.md](hyperdrive/configuration.md) — See README.md for overview.
- [gotchas.md](hyperdrive/gotchas.md) — See README.md, configuration.md, api.md, patterns.md.
- [patterns.md](hyperdrive/patterns.md) — See README.md, configuration.md, api.md.

## images — **Cloudflare Images** is an end-to-end image management solution providing storage, transformation, optimization, and delivery at scale via Cloudflare's global network.

- [README.md](images/README.md) — **Cloudflare Images** is an end-to-end image management solution providing storage, transformation, optimization, and delivery at scale via Cloudflare's global network.
- [api.md](images/api.md) — **Params:** `w=`, `h=`, `fit=`, `q=`, `f=`, `dpr=`, `gravity=`, `sharpen=`, `blur=`, `rotate=`, `background=`, `metadata=`
- [configuration.md](images/configuration.md) — Variants are named presets for transformations.
- [gotchas.md](images/gotchas.md) — **Support:** AVIF (Chrome 85+, Firefox 93+, Safari 16.4+), WebP (Chrome 23+, Firefox 65+, Safari 14+)
- [patterns.md](images/patterns.md) — Common Patterns

## kv — Globally-distributed, eventually-consistent key-value store optimized for high read volume and low latency.

- [README.md](kv/README.md) — Globally-distributed, eventually-consistent key-value store optimized for high read volume and low latency.
- [api.md](kv/api.md) — See gotchas.md for detailed error patterns and solutions.
- [configuration.md](kv/configuration.md) — KV Configuration
- [gotchas.md](kv/gotchas.md) — **Cause:** Eventual consistency means writes may not be immediately visible in other regions
- [patterns.md](kv/patterns.md) — KV Patterns & Best Practices

## miniflare — Local simulator for Cloudflare Workers development/testing. Runs Workers in workerd sandbox implementing runtime APIs - no internet required.

- [README.md](miniflare/README.md) — Local simulator for Cloudflare Workers development/testing. Runs Workers in workerd sandbox implementing runtime APIs - no internet required.
- [api.md](miniflare/api.md) — See configuration.md for all constructor options.
- [configuration.md](miniflare/configuration.md) — **Critical:** Use `compatibilityDate: "2026-01-01"` or latest to match production runtime. Old dates limit available APIs.
- [gotchas.md](miniflare/gotchas.md) — **Cause:** Module path wrong or `modulesRules` not configured
- [patterns.md](miniflare/patterns.md) — Lightweight unit testing - provides bindings without full Worker runtime.

## network-interconnect — Private, high-performance connectivity to Cloudflare's network. **Enterprise-only**.

- [README.md](network-interconnect/README.md) — Private, high-performance connectivity to Cloudflare's network. **Enterprise-only**.
- [api.md](network-interconnect/api.md) — See README.md for overview.
- [configuration.md](network-interconnect/configuration.md) — See README.md for overview.
- [gotchas.md](network-interconnect/gotchas.md) — **Cause:** Cross-connect not installed, RX/TX fibers reversed, wrong fiber type, or low light levels
- [patterns.md](network-interconnect/patterns.md) — See README.md for overview.

## observability — **Purpose**: Comprehensive guidance for implementing observability in Cloudflare Workers, covering traces, logs, metrics, and analytics.

- [README.md](observability/README.md) — **Purpose**: Comprehensive guidance for implementing observability in Cloudflare Workers, covering traces, logs, metrics, and analytics.
- [api.md](observability/api.md) — API Reference
- [configuration.md](observability/configuration.md) — Configuration Patterns
- [gotchas.md](observability/gotchas.md) — Common Errors
- [patterns.md](observability/patterns.md) — Observability Patterns

## pages — JAMstack platform for full-stack apps on Cloudflare's global network.

- [README.md](pages/README.md) — JAMstack platform for full-stack apps on Cloudflare's global network.
- [api.md](pages/api.md) — **Rules**: `[param]` = single segment, `[[param]]` = multi-segment catchall, more specific wins.
- [configuration.md](pages/configuration.md) — **Git deployment**: Dashboard → Project → Settings → Build settings
- [gotchas.md](pages/gotchas.md) — **Problem**: Function endpoints return 404 or don't execute
- [patterns.md](pages/patterns.md) — **Best for**: Read-heavy apps with D1/Durable Objects in specific regions.

## pages-functions — Serverless functions on Cloudflare Pages using Workers runtime. Full-stack dev with file-based routing.

- [README.md](pages-functions/README.md) — Serverless functions on Cloudflare Pages using Workers runtime. Full-stack dev with file-based routing.
- [api.md](pages-functions/api.md) — **TypeScript:** See configuration.md for `wrangler types` setup
- [configuration.md](pages-functions/configuration.md) — Creates `worker-configuration.d.ts` with typed `Env` interface based on your bindings.
- [gotchas.md](pages-functions/gotchas.md) — **Problem:** `ctx.env.MY_BINDING` shows type error
- [patterns.md](pages-functions/patterns.md) — **Integration:** `wrangler pages dev` + Playwright/Cypress

## pipelines — ETL streaming platform for ingesting, transforming, and loading data into R2 with SQL transformations.

- [README.md](pipelines/README.md) — ETL streaming platform for ingesting, transforming, and loading data into R2 with SQL transformations.
- [api.md](pipelines/api.md) — Get `{stream-id}` from: `npx wrangler pipelines streams list`
- [configuration.md](pipelines/configuration.md) — Get stream ID: `npx wrangler pipelines streams list`
- [gotchas.md](pipelines/gotchas.md) — **Most common issue.** Events accepted (HTTP 200) but never appear in sink.
- [patterns.md](pipelines/patterns.md) — **Why:** Structured streams drop invalid events silently. Client validation gives immediate feedback.

## pulumi — Expert guidance for Cloudflare Pulumi Provider (@pulumi/cloudflare).

- [README.md](pulumi/README.md) — Expert guidance for Cloudflare Pulumi Provider (@pulumi/cloudflare).
- [api.md](pulumi/api.md) — Use Cloudflare API directly or custom dynamic resources.
- [configuration.md](pulumi/configuration.md) — **When to use:** Blue-green deployments, canary releases, gradual rollouts
- [gotchas.md](pulumi/gotchas.md) — **Problem:** Worker fails with "Cannot use import statement outside a module"
- [patterns.md](pulumi/patterns.md) — **Use:** Canary releases, A/B testing, blue-green. Most apps use `WorkerScript` (auto-versioning).

## queues — Flexible message queuing for async task processing with guaranteed at-least-once delivery and configurable batching.

- [README.md](queues/README.md) — Flexible message queuing for async task processing with guaranteed at-least-once delivery and configurable batching.
- [api.md](queues/api.md) — Queues API Reference
- [configuration.md](queues/configuration.md) — **Default behavior:** If not specified, Cloudflare auto-selects `json` for JSON-serializable objects and `v8` for complex types.
- [gotchas.md](queues/gotchas.md) — **Problem:** Throwing uncaught error in queue handler retries the entire batch, not just the failed message
- [patterns.md](queues/patterns.md) — High priority: `max_batch_size: 5, max_batch_timeout: 1`. Low priority: `max_batch_size: 100, max_batch_timeout: 30`.

## r2 — S3-compatible object storage with zero egress fees, optimized for large file storage and delivery.

- [README.md](r2/README.md) — S3-compatible object storage with zero egress fees, optimized for large file storage and delivery.
- [api.md](r2/api.md) — R2 API Reference
- [configuration.md](r2/configuration.md) — **Best practice:** Separate tokens for Workers (read/write) vs admin tasks (CORS, lifecycles).
- [gotchas.md](r2/gotchas.md) — **Reason:** `include` with metadata may return fewer objects per page to fit metadata.
- [patterns.md](r2/patterns.md) — Enable r2.dev in dashboard for simple public access: `https://pub-${hashId}.r2.dev/${key}`

## r2-data-catalog — Expert guidance for Cloudflare R2 Data Catalog - Apache Iceberg catalog built into R2 buckets.

- [README.md](r2-data-catalog/README.md) — Expert guidance for Cloudflare R2 Data Catalog - Apache Iceberg catalog built into R2 buckets.
- [api.md](r2-data-catalog/api.md) — R2 Data Catalog exposes standard Apache Iceberg REST Catalog API.
- [configuration.md](r2-data-catalog/configuration.md) — How to enable R2 Data Catalog and configure authentication.
- [gotchas.md](r2-data-catalog/gotchas.md) — Common problems → causes → solutions.
- [patterns.md](r2-data-catalog/patterns.md) — Practical patterns for R2 Data Catalog with PyIceberg.

## r2-sql — Expert guidance for Cloudflare R2 SQL - serverless distributed query engine for Apache Iceberg tables.

- [README.md](r2-sql/README.md) — Expert guidance for Cloudflare R2 SQL - serverless distributed query engine for Apache Iceberg tables.
- [api.md](r2-sql/api.md) — SQL syntax, functions, operators, and data types for R2 SQL queries.
- [configuration.md](r2-sql/configuration.md) — Setup and configuration for R2 SQL queries.
- [gotchas.md](r2-sql/gotchas.md) — Limitations, troubleshooting, and common pitfalls for R2 SQL.
- [patterns.md](r2-sql/patterns.md) — Common patterns, use cases, and integration examples for R2 SQL.

## realtime-sfu — Expert guidance for building real-time audio/video/data applications using Cloudflare Realtime SFU (Selective Forwarding Unit).

- [README.md](realtime-sfu/README.md) — Expert guidance for building real-time audio/video/data applications using Cloudflare Realtime SFU (Selective Forwarding Unit).
- [api.md](realtime-sfu/api.md) — **Sessions:** PeerConnection to Cloudflare edge
- [configuration.md](realtime-sfu/configuration.md) — **Backend (Workers):** Built-in fetch API, no additional packages required
- [gotchas.md](realtime-sfu/gotchas.md) — **Cause:** First STUN delayed during consensus forming (normal behavior)
- [patterns.md](realtime-sfu/patterns.md) — Anycast: Last-mile <50ms (95%), no region select, NACK shield, distributed consensus

## realtimekit — Expert guidance for building real-time video and audio applications using **Cloudflare RealtimeKit** - a comprehensive SDK suite for adding customizable live video and voice to web or mobile applic…

- [README.md](realtimekit/README.md) — Expert guidance for building real-time video and audio applications using **Cloudflare RealtimeKit** - a comprehensive SDK suite for adding customizable live video and voice to web or mobile applic…
- [api.md](realtimekit/api.md) — Complete API reference for Meeting object, REST endpoints, and SDK methods.
- [configuration.md](realtimekit/configuration.md) — Configuration guide for RealtimeKit setup, client SDKs, and wrangler integration.
- [gotchas.md](realtimekit/gotchas.md) — **Cause:** Auth token invalid/expired, API credentials lack permissions, or network blocks WebRTC
- [patterns.md](realtimekit/patterns.md) — **See full catalog**: https://docs.realtime.cloudflare.com/ui-kit

## sandbox — Secure isolated code execution in containers on Cloudflare's edge. Run untrusted code, manage files, expose services, integrate with AI agents.

- [README.md](sandbox/README.md) — Secure isolated code execution in containers on Cloudflare's edge. Run untrusted code, manage files, expose services, integrate with AI agents.
- [api.md](sandbox/api.md) — Each session maintains own shell state, env vars, cwd, process namespace.
- [configuration.md](sandbox/configuration.md) — **CRITICAL**: `EXPOSE` required for `wrangler dev` port access. Production auto-exposes all ports.
- [gotchas.md](sandbox/gotchas.md) — **Cause:** `keepAlive: true` without calling `destroy()`
- [patterns.md](sandbox/patterns.md) — Common Patterns

## secrets-store — Account-level encrypted secret management for Workers and AI Gateway.

- [README.md](secrets-store/README.md) — Account-level encrypted secret management for Workers and AI Gateway.
- [api.md](secrets-store/api.md) — **CRITICAL**: Async `.get()` required - secrets NOT directly available.
- [configuration.md](secrets-store/configuration.md) — **CRITICAL**: Production secrets (`--remote`) NOT accessible in local dev.
- [gotchas.md](secrets-store/gotchas.md) — **Cause:** Assuming `.get()` returns null on failure instead of throwing
- [patterns.md](secrets-store/patterns.md) — Workflow: Create `api_key_v2` → add fallback binding → deploy → swap primary → deploy → remove `v1`

## smart-placement — Automatic workload placement optimization to minimize latency by running Workers closer to backend infrastructure rather than end users.

- [README.md](smart-placement/README.md) — Automatic workload placement optimization to minimize latency by running Workers closer to backend infrastructure rather than end users.
- [api.md](smart-placement/api.md) — **`UNSUPPORTED_APPLICATION`** (rare, <1% of Workers)
- [configuration.md](smart-placement/configuration.md) — **Note:** Smart Placement vs Explicit Placement are separate features. Smart Placement (`mode: "smart"`) uses automatic analysis. For manual placement control, see explicit placement options (`regi…
- [gotchas.md](smart-placement/gotchas.md) — **Cause:** Not enough traffic for Smart Placement to analyze
- [patterns.md](smart-placement/patterns.md) — **Frontend:** Runs at edge for fast user response

## snippets — Expert guidance for **Cloudflare Snippets ONLY** - a lightweight JavaScript-based edge logic platform for modifying HTTP requests and responses. Snippets run as part of the Ruleset Engine and are i…

- [README.md](snippets/README.md) — Expert guidance for **Cloudflare Snippets ONLY** - a lightweight JavaScript-based edge logic platform for modifying HTTP requests and responses. Snippets run as part of the Ruleset Engine and are i…
- [api.md](snippets/api.md) — **Use cases**: Geo-routing, bot detection, security decisions, analytics.
- [configuration.md](snippets/configuration.md) — **Best for**: Quick tests, single snippets, visual rule building
- [gotchas.md](snippets/gotchas.md) — Code takes >5ms CPU. Simplify logic or move to Workers.
- [patterns.md](snippets/patterns.md) — **Rule:** `true` (all requests)

## spectrum — Cloudflare Spectrum provides security and acceleration for ANY TCP or UDP-based application. It's a global Layer 4 (L4) reverse proxy running on Cloudflare's edge nodes that routes MQTT, email, fil…

- [README.md](spectrum/README.md) — Cloudflare Spectrum provides security and acceleration for ANY TCP or UDP-based application. It's a global Layer 4 (L4) reverse proxy running on Cloudflare's edge nodes that routes MQTT, email, fil…
- [api.md](spectrum/api.md) — REST API Endpoints
- [configuration.md](spectrum/configuration.md) — Origin Types
- [gotchas.md](spectrum/gotchas.md) — Common Issues
- [patterns.md](spectrum/patterns.md) — Common Use Cases

## static-assets — Expert guidance for deploying and configuring static assets with Cloudflare Workers. This skill covers configuration patterns, routing architectures, asset binding usage, and best practices for SPA…

- [README.md](static-assets/README.md) — Expert guidance for deploying and configuring static assets with Cloudflare Workers. This skill covers configuration patterns, routing architectures, asset binding usage, and best practices for SPA…
- [api.md](static-assets/api.md) — The `ASSETS` binding provides access to static assets via the `Fetcher` interface.
- [configuration.md](static-assets/configuration.md) — Configuration
- [gotchas.md](static-assets/gotchas.md) — Best Practices
- [patterns.md](static-assets/patterns.md) — ### Common Patterns

## stream — Serverless live and on-demand video streaming platform with one API.

- [README.md](stream/README.md) — Serverless live and on-demand video streaming platform with one API.
- [api-live.md](stream/api-live.md) — Live input creation, status checking, simulcast, and WebRTC streaming.
- [api.md](stream/api.md) — Upload, playback, live streaming, and management APIs.
- [configuration.md](stream/configuration.md) — Setup, environment variables, and wrangler configuration.
- [gotchas.md](stream/gotchas.md) — **Cause:** Uploaded file is not a valid video format
- [patterns.md](stream/patterns.md) — Common workflows, full-stack flows, and best practices.

## tail-workers — Specialized Workers that consume execution events from producer Workers for logging, debugging, analytics, and observability.

- [README.md](tail-workers/README.md) — Specialized Workers that consume execution events from producer Workers for logging, debugging, analytics, and observability.
- [api.md](tail-workers/api.md) — **CRITICAL:** Tail handlers don't return values. Use `ctx.waitUntil()` for async operations.
- [configuration.md](tail-workers/configuration.md) — **Note:** Each consumer receives ALL events independently.
- [gotchas.md](tail-workers/gotchas.md) — **Problem:** Async work doesn't complete or tail Worker times out
- [patterns.md](tail-workers/patterns.md) — **Note:** Most integrations require custom tail handler implementation. See integration examples below.

## terraform — **Critical:** v5 renamed many resources (`cloudflare_record` → `cloudflare_dns_record`, `cloudflare_worker_*` → `cloudflare_workers_*`). See gotchas.md for migration details.

- [README.md](terraform/README.md) — **Critical:** v5 renamed many resources (`cloudflare_record` → `cloudflare_dns_record`, `cloudflare_worker_*` → `cloudflare_workers_*`). See gotchas.md for migration details.
- [api.md](terraform/api.md) — Query existing Cloudflare resources to reference in your configurations.
- [configuration.md](terraform/configuration.md) — Complete resource configurations for Cloudflare infrastructure.
- [gotchas.md](terraform/gotchas.md) — Common issues, security considerations, and best practices.
- [patterns.md](terraform/patterns.md) — Architecture patterns, multi-environment setups, and real-world use cases.

## tunnel — Secure outbound-only connections between infrastructure and Cloudflare's global network.

- [README.md](tunnel/README.md) — Secure outbound-only connections between infrastructure and Cloudflare's global network.
- [api.md](tunnel/api.md) — **Base URL**: `https://api.cloudflare.com/client/v4`
- [configuration.md](tunnel/configuration.md) — **Token-based tunnels** = config source: Cloudflare
- [gotchas.md](tunnel/gotchas.md) — **Cause:** Tunnel not running or not connected
- [networking.md](tunnel/networking.md) — **Note:** Use DNS resolution for `*.argotunnel.com` rather than hardcoding IPs. Cloudflare may add edge locations.
- [patterns.md](tunnel/patterns.md) — Run same config on multiple machines. Cloudflare automatically load balances. Long-lived connections (WebSocket, SSH) may drop during updates.

## turn — Expert guidance for implementing Cloudflare TURN Service in WebRTC applications.

- [README.md](turn/README.md) — Expert guidance for implementing Cloudflare TURN Service in WebRTC applications.
- [api.md](turn/api.md) — Complete API documentation for Cloudflare TURN service credentials and key management.
- [configuration.md](turn/configuration.md) — Setup and configuration for Cloudflare TURN service in Workers and applications.
- [gotchas.md](turn/gotchas.md) — Common mistakes, security best practices, and troubleshooting for Cloudflare TURN.
- [patterns.md](turn/patterns.md) — Production-ready patterns for implementing Cloudflare TURN in WebRTC applications.

## turnstile — Expert guidance for implementing Cloudflare Turnstile - a smart CAPTCHA alternative that protects websites from bots without showing traditional CAPTCHA puzzles.

- [README.md](turnstile/README.md) — Expert guidance for implementing Cloudflare Turnstile - a smart CAPTCHA alternative that protects websites from bots without showing traditional CAPTCHA puzzles.
- [api.md](turnstile/api.md) — The Turnstile JavaScript API is available at `window.turnstile` after loading the script.
- [configuration.md](turnstile/configuration.md) — Automatically renders widgets with `class="cf-turnstile"` on page load.
- [gotchas.md](turnstile/gotchas.md) — **Problem:** Client-only validation is easily bypassed.
- [patterns.md](turnstile/patterns.md) — Common Patterns

## vectorize — Globally distributed vector database for AI applications. Store and query vector embeddings for semantic search, recommendations, RAG, and classification.

- [README.md](vectorize/README.md) — Globally distributed vector database for AI applications. Store and query vector embeddings for semantic search, recommendations, RAG, and classification.
- [api.md](vectorize/api.md) — **returnMetadata:** `"none"` (fastest) → `"indexed"` (recommended) → `"all"` (topK max 20)
- [configuration.md](vectorize/configuration.md) — **⚠️ Dimensions and metric are immutable** - cannot change after creation.
- [gotchas.md](vectorize/gotchas.md) — Insert/upsert/delete return immediately but vectors aren't queryable for 5-10 seconds.
- [patterns.md](vectorize/patterns.md) — Vectorize Patterns

## waf — **Expertise**: Cloudflare Web Application Firewall (WAF) configuration, custom rules, managed rulesets, rate limiting, attack detection, and API integration

- [README.md](waf/README.md) — **Expertise**: Cloudflare Web Application Firewall (WAF) configuration, custom rules, managed rulesets, rate limiting, attack detection, and API integration
- [api.md](waf/api.md) — **Skip current ruleset**: Skip remaining rules in current phase only
- [configuration.md](waf/configuration.md) — **API Token**: Create at https://dash.cloudflare.com/profile/api-tokens
- [gotchas.md](waf/gotchas.md) — **Problem:** Rules execute in unexpected order
- [patterns.md](waf/patterns.md) — Common Patterns

## web-analytics — Privacy-first web analytics providing Core Web Vitals, traffic metrics, and user insights without compromising visitor privacy.

- [README.md](web-analytics/README.md) — Privacy-first web analytics providing Core Web Vitals, traffic metrics, and user insights without compromising visitor privacy.
- [configuration.md](web-analytics/configuration.md) — Dashboard → Web Analytics → Add site → Select hostname → Done
- [gotchas.md](web-analytics/gotchas.md) — **Symptom:** Only initial pageload counted
- [integration.md](web-analytics/integration.md) — **Web Analytics is dashboard-only** - no programmatic API. This covers beacon integration.
- [patterns.md](web-analytics/patterns.md) — Dashboard → Core Web Vitals → Click metric → Debug View shows top 5 problematic elements.

## workerd — V8-based JS/Wasm runtime powering Cloudflare Workers. Use as app server, dev tool, or HTTP proxy.

- [README.md](workerd/README.md) — V8-based JS/Wasm runtime powering Cloudflare Workers. Use as app server, dev tool, or HTTP proxy.
- [api.md](workerd/api.md) — **Available:** `node:buffer`, `node:crypto`, `node:stream`, `node:util`, `node:events`, `node:assert`, `node:path`, `node:querystring`, `node:url`
- [configuration.md](workerd/configuration.md) — Bindings expose resources to workers. ES modules: `env.BINDING`, Service workers: globals.
- [gotchas.md](workerd/gotchas.md) — **Cause:** Compatibility date not set
- [patterns.md](workerd/patterns.md) — Test files must be included in `modules = [...]` config.

## workers — Expert guidance for building, deploying, and optimizing Cloudflare Workers applications.

- [README.md](workers/README.md) — Expert guidance for building, deploying, and optimizing Cloudflare Workers applications.
- [api.md](workers/api.md) — **Never** `await` background operations - use `ctx.waitUntil()`.
- [configuration.md](workers/configuration.md) — **Inheritable**: `name`, `main`, `compatibility_date`, `routes`, `workers_dev`
- [frameworks.md](workers/frameworks.md) — Workers-native web framework with excellent TypeScript support and middleware ecosystem.
- [gotchas.md](workers/gotchas.md) — **Cause:** Worker exceeded CPU time limit (10ms standard, 30ms unbound)
- [patterns.md](workers/patterns.md) — **Production**: Use Hono, itty-router, or Worktop (see frameworks.md)

## workers-ai — Expert guidance for Cloudflare Workers AI - serverless GPU-powered AI inference at the edge.

- [README.md](workers-ai/README.md) — Expert guidance for Cloudflare Workers AI - serverless GPU-powered AI inference at the edge.
- [api.md](workers-ai/api.md) — Workers AI API Reference
- [configuration.md](workers-ai/configuration.md) — Create API token at: dash.cloudflare.com/profile/api-tokens (Workers AI - Read permission)
- [gotchas.md](workers-ai/gotchas.md) — Only `@cf/meta/llama-3.1-*` and `mistral-7b-instruct-v0.2` support tools.
- [patterns.md](workers-ai/patterns.md) — Workers AI Patterns

## workers-for-platforms — Multi-tenant platform with isolated customer code execution at scale.

- [README.md](workers-for-platforms/README.md) — Multi-tenant platform with isolated customer code execution at scale.
- [api.md](workers-for-platforms/api.md) — **Pagination:** SDK supports async iteration. Manual: add `?per_page=100&page=1` query params.
- [configuration.md](workers-for-platforms/configuration.md) — **When to use:** Internal platforms, A/B testing platforms, need geolocation data
- [gotchas.md](workers-for-platforms/gotchas.md) — **Cause:** Attempting to get Worker that doesn't exist in namespace
- [patterns.md](workers-for-platforms/patterns.md) — **Complete isolation:** Create unique resources per customer

## workers-playground — Cloudflare Workers Playground is a browser-based sandbox for instantly experimenting with, testing, and deploying Cloudflare Workers without authentication or setup. This skill provides patterns, A…

- [README.md](workers-playground/README.md) — Cloudflare Workers Playground is a browser-based sandbox for instantly experimenting with, testing, and deploying Cloudflare Workers without authentication or setup. This skill provides patterns, A…
- [api.md](workers-playground/api.md) — Workers Playground API
- [configuration.md](workers-playground/configuration.md) — Navigate to workers.cloudflare.com/playground
- [gotchas.md](workers-playground/gotchas.md) — **Limit:** 10ms (free), 50ms (paid)
- [patterns.md](workers-playground/patterns.md) — **Note:** In-memory state (Maps, variables) resets on Worker cold start. Use Durable Objects or KV for persistence.

## workers-vpc — Connect Cloudflare Workers to private networks and internal infrastructure using TCP Sockets.

- [README.md](workers-vpc/README.md) — Connect Cloudflare Workers to private networks and internal infrastructure using TCP Sockets.
- [api.md](workers-vpc/api.md) — Complete API reference for the Cloudflare Workers TCP Sockets API (`cloudflare:sockets`).
- [configuration.md](workers-vpc/configuration.md) — Setup and configuration for TCP Sockets in Cloudflare Workers.
- [gotchas.md](workers-vpc/gotchas.md) — Common pitfalls, limitations, and solutions for TCP Sockets in Cloudflare Workers.
- [patterns.md](workers-vpc/patterns.md) — Real-world patterns and examples for TCP Sockets in Cloudflare Workers.

## workflows — Durable multi-step applications with automatic retries, state persistence, and long-running execution.

- [README.md](workflows/README.md) — Durable multi-step applications with automatic retries, state persistence, and long-running execution.
- [api.md](workflows/api.md) — Units: second, minute, hour, day, week, month, year. Max: 365 days.
- [configuration.md](workflows/configuration.md) — Each class extends `WorkflowEntrypoint` with its own `Params` type.
- [gotchas.md](workflows/gotchas.md) — **Cause:** Step execution exceeding 10 minute default timeout or configured timeout
- [patterns.md](workflows/patterns.md) — See: configuration.md, api.md, gotchas.md

## wrangler — Official CLI for Cloudflare Workers - develop, manage, and deploy Workers from the command line.

- [README.md](wrangler/README.md) — Official CLI for Cloudflare Workers - develop, manage, and deploy Workers from the command line.
- [api.md](wrangler/api.md) — Node.js APIs for testing and development.
- [auth.md](wrangler/auth.md) — Authenticate with Cloudflare before deploying Workers or Pages.
- [configuration.md](wrangler/configuration.md) — Configuration reference for wrangler.jsonc (recommended).
- [gotchas.md](wrangler/gotchas.md) — **Cause:** Confusion between binding name (code) and resource ID
- [patterns.md](wrangler/patterns.md) — Common workflows and best practices.

## zaraz — Expert guidance for Cloudflare Zaraz - server-side tag manager for loading third-party tools at the edge.

- [IMPLEMENTATION_SUMMARY.md](zaraz/IMPLEMENTATION_SUMMARY.md) — All tasks loaded 366 lines regardless of need.
- [README.md](zaraz/README.md) — Expert guidance for Cloudflare Zaraz - server-side tag manager for loading third-party tools at the edge.
- [api.md](zaraz/api.md) — Client-side JavaScript API for tracking events, setting properties, and managing consent.
- [configuration.md](zaraz/configuration.md) — Fires on `pushState`, `replaceState`, hash changes. **No manual tracking needed.**
- [gotchas.md](zaraz/gotchas.md) — **Tools firing before consent:** Map tool to consent purpose with "Do not load until consent granted".
- [patterns.md](zaraz/patterns.md) — **History Change Trigger (Recommended):** Configure in dashboard - no code needed, Zaraz auto-detects route changes.
