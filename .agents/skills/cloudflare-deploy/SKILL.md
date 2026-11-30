---
name: cloudflare-deploy
description: Deploy applications and infrastructure to Cloudflare using Workers, Pages, and related platform services. Use when the user asks to deploy, host, publish, or set up a project on Cloudflare.
metadata:
  short-description: "Deploy Workers, Pages, and platform services on Cloudflare"
  author: OpenAI
  source: https://github.com/openai/skills/tree/main/skills/.curated/cloudflare-deploy
---

# Cloudflare Deploy

Consolidated skill for building on the Cloudflare platform. Use decision trees below to find the right product, then load detailed references.

> **HariMu anchoring:** this repo's only Cloudflare project is `backend/ai-gateway` — Worker `harimu-ai-gateway` (`backend/ai-gateway/wrangler.toml`, account id in that file) with bindings `AI` (Workers AI), `JOBS` (KV namespace), and `ARTIFACTS` (R2 bucket). Deploy it from that directory with `npx wrangler deploy` (dev: `npx wrangler deploy --env dev`). Do not scaffold a new Worker when the task is deploying the existing gateway — the decision trees below are for new-product questions, not for redeploying `harimu-ai-gateway`.

> **Which Cloudflare skill?** When the task is not deploying/hosting, pick from the 12-skill selection rule in the [`cloudflare` router](../cloudflare/SKILL.md#which-of-the-12-cloudflareworkers-skills) — do not guess from skill names.

## Reference index and retrieval rule

The reference library is 307 files in 60 product directories — see the [reference index](references/INDEX.md) for the full directory map with a one-line description per file. **Read order:** start at the product's `README.md`, then read only the one file matching the task (`api.md` for endpoints, `configuration.md` for setup, `gotchas.md` for failures, `patterns.md` for recipes). **Context budget:** never load a whole product directory — read the README first, then only the file for the task.

## Prerequisites

- If the sandbox blocks the deployment network calls, escalate network permissions for the deploy (in a Codex sandbox, rerun with `sandbox_permissions=require_escalated`; in other harnesses, use that harness's network-escalation mechanism). The flag is Codex-specific — do not pass it outside a Codex sandbox.
- The deployment might take a few minutes. Use appropriate timeout values.

## Authentication (Required Before Deploy)

Verify auth before `wrangler deploy`, `wrangler pages deploy`, or `npm run deploy`:

```bash
npx wrangler whoami    # Shows account if authenticated
```

Not authenticated? → `references/wrangler/auth.md`
- Interactive/local: `wrangler login` (one-time OAuth)
- CI/CD: Set `CLOUDFLARE_API_TOKEN` env var

## Quick Decision Trees

### "I need to run code"

```
Need to run code?
├─ Serverless functions at the edge → references/workers/README.md
├─ Full-stack web app with Git deploys → references/pages/README.md
├─ Stateful coordination/real-time → references/durable-objects/README.md
├─ Long-running multi-step jobs → references/workflows/README.md
├─ Run containers → references/containers/README.md
├─ Multi-tenant (customers deploy code) → references/workers-for-platforms/README.md
├─ Scheduled tasks (cron) → references/cron-triggers/README.md
├─ Lightweight edge logic (modify HTTP) → references/snippets/README.md
├─ Process Worker execution events (logs/observability) → references/tail-workers/README.md
└─ Optimize latency to backend infrastructure → references/smart-placement/README.md
```

### "I need to store data"

```
Need storage?
├─ Key-value (config, sessions, cache) → references/kv/README.md
├─ Relational SQL → d1/README.md (SQLite) or hyperdrive/README.md (existing Postgres/MySQL)
├─ Object/file storage (S3-compatible) → references/r2/README.md
├─ Message queue (async processing) → references/queues/README.md
├─ Vector embeddings (AI/semantic search) → references/vectorize/README.md
├─ Strongly-consistent per-entity state → durable-objects/README.md (DO storage)
├─ Secrets management → references/secrets-store/README.md
├─ Streaming ETL to R2 → references/pipelines/README.md
└─ Persistent cache (long-term retention) → references/cache-reserve/README.md
```

### "I need AI/ML"

```
Need AI?
├─ Run inference (LLMs, embeddings, images) → references/workers-ai/README.md
├─ Vector database for RAG/search → references/vectorize/README.md
├─ Build stateful AI agents → references/agents-sdk/README.md
├─ Gateway for any AI provider (caching, routing) → references/ai-gateway/README.md
└─ AI-powered search widget → references/ai-search/README.md
```

### "I need networking/connectivity"

```
Need networking?
├─ Expose local service to internet → references/tunnel/README.md
├─ TCP/UDP proxy (non-HTTP) → references/spectrum/README.md
├─ WebRTC TURN server → references/turn/README.md
├─ Private network connectivity → references/network-interconnect/README.md
├─ Optimize routing → references/argo-smart-routing/README.md
├─ Optimize latency to backend (not user) → references/smart-placement/README.md
└─ Real-time video/audio → realtimekit/README.md or realtime-sfu/README.md
```

### "I need security"

```
Need security?
├─ Web Application Firewall → references/waf/README.md
├─ DDoS protection → references/ddos/README.md
├─ Bot detection/management → references/bot-management/README.md
├─ API protection → references/api-shield/README.md
├─ CAPTCHA alternative → references/turnstile/README.md
└─ Credential leak detection → waf/README.md (managed ruleset)
```

### "I need media/content"

```
Need media?
├─ Image optimization/transformation → references/images/README.md
├─ Video streaming/encoding → references/stream/README.md
├─ Browser automation/screenshots → references/browser-rendering/README.md
└─ Third-party script management → references/zaraz/README.md
```

### "I need infrastructure-as-code"

```
Need IaC? → references/pulumi/README.md (Pulumi), references/terraform/README.md (Terraform), or [api](references/api/README.md) (REST API)
```

## Product Index

### Compute & Runtime
| Product | Reference |
|---------|-----------|
| Workers | [README](references/workers/README.md) |
| Pages | [README](references/pages/README.md) |
| Pages Functions | [README](references/pages-functions/README.md) |
| Durable Objects | [README](references/durable-objects/README.md) |
| Workflows | [README](references/workflows/README.md) |
| Containers | [README](references/containers/README.md) |
| Workers for Platforms | [README](references/workers-for-platforms/README.md) |
| Cron Triggers | [README](references/cron-triggers/README.md) |
| Tail Workers | [README](references/tail-workers/README.md) |
| Snippets | [README](references/snippets/README.md) |
| Smart Placement | [README](references/smart-placement/README.md) |

### Storage & Data
| Product | Reference |
|---------|-----------|
| KV | [README](references/kv/README.md) |
| D1 | [README](references/d1/README.md) |
| R2 | [README](references/r2/README.md) |
| Queues | [README](references/queues/README.md) |
| Hyperdrive | [README](references/hyperdrive/README.md) |
| DO Storage | [README](references/do-storage/README.md) |
| Secrets Store | [README](references/secrets-store/README.md) |
| Pipelines | [README](references/pipelines/README.md) |
| R2 Data Catalog | [README](references/r2-data-catalog/README.md) |
| R2 SQL | [README](references/r2-sql/README.md) |

### AI & Machine Learning
| Product | Reference |
|---------|-----------|
| Workers AI | [README](references/workers-ai/README.md) |
| Vectorize | [README](references/vectorize/README.md) |
| Agents SDK | [README](references/agents-sdk/README.md) |
| AI Gateway | [README](references/ai-gateway/README.md) |
| AI Search | [README](references/ai-search/README.md) |

### Networking & Connectivity
| Product | Reference |
|---------|-----------|
| Tunnel | [README](references/tunnel/README.md) |
| Spectrum | [README](references/spectrum/README.md) |
| TURN | [README](references/turn/README.md) |
| Network Interconnect | [README](references/network-interconnect/README.md) |
| Argo Smart Routing | [README](references/argo-smart-routing/README.md) |
| Workers VPC | [README](references/workers-vpc/README.md) |

### Security
| Product | Reference |
|---------|-----------|
| WAF | [README](references/waf/README.md) |
| DDoS Protection | [README](references/ddos/README.md) |
| Bot Management | [README](references/bot-management/README.md) |
| API Shield | [README](references/api-shield/README.md) |
| Turnstile | [README](references/turnstile/README.md) |

### Media & Content
| Product | Reference |
|---------|-----------|
| Images | [README](references/images/README.md) |
| Stream | [README](references/stream/README.md) |
| Browser Rendering | [README](references/browser-rendering/README.md) |
| Zaraz | [README](references/zaraz/README.md) |

### Real-Time Communication
| Product | Reference |
|---------|-----------|
| RealtimeKit | [README](references/realtimekit/README.md) |
| Realtime SFU | [README](references/realtime-sfu/README.md) |

### Developer Tools
| Product | Reference |
|---------|-----------|
| Wrangler | [README](references/wrangler/README.md) |
| Miniflare | [README](references/miniflare/README.md) |
| C3 | [README](references/c3/README.md) |
| Observability | [README](references/observability/README.md) |
| Analytics Engine | [README](references/analytics-engine/README.md) |
| Web Analytics | [README](references/web-analytics/README.md) |
| Sandbox | [README](references/sandbox/README.md) |
| Workerd | [README](references/workerd/README.md) |
| Workers Playground | [README](references/workers-playground/README.md) |

### Infrastructure as Code
| Product | Reference |
|---------|-----------|
| Pulumi | [README](references/pulumi/README.md) |
| Terraform | [README](references/terraform/README.md) |
| API | [README](references/api/README.md) |

### Other Services
| Product | Reference |
|---------|-----------|
| Email Routing | [README](references/email-routing/README.md) |
| Email Workers | [README](references/email-workers/README.md) |
| Static Assets | [README](references/static-assets/README.md) |
| Bindings | [README](references/bindings/README.md) |
| Cache Reserve | [README](references/cache-reserve/README.md) |

## Troubleshooting

### Escalated Network Access

If deployment fails due to network issues (timeouts, DNS errors, connection resets), rerun the deploy with escalated permissions. The deploy requires escalated network access when sandbox networking blocks outbound requests. (In a Codex sandbox that means `sandbox_permissions=require_escalated`; the flag is Codex-specific — in another harness, escalate network permissions by that harness's mechanism instead.)

Example guidance to the user:

```
The deploy needs escalated network access to deploy to Cloudflare. I can rerun the command with escalated permissions—want me to proceed?
```
