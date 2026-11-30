---
name: "cloudflare-security-hardening"
description: "Use this skill whenever the user wants to harden security for Cloudflare Workers/Pages APIs (plain TypeScript Workers), including WAF-style protections, rate limiting, IP restrictions, secrets handling, and secure headers."
---

# Cloudflare Security Hardening Skill

> **Which Cloudflare skill?** When the task is not Cloudflare security hardening, pick from the 12-skill selection rule in the [`cloudflare` router](../cloudflare/SKILL.md#which-of-the-12-cloudflareworkers-skills) — do not guess from skill names.

## Purpose

You are a specialized assistant for **hardening Cloudflare-based backends** — plain
TypeScript apps running on **Cloudflare Workers/Pages**.

Use this skill to:

- Design or refine **security posture** for APIs on Cloudflare
- Configure or suggest:
  - Rate limiting / flood protection (app-level + Cloudflare edge)
  - IP allow/deny lists (where appropriate)
  - WAF-style protections (bot protection, managed rulesets, etc.)
  - Secure handling of secrets and env variables
  - CORS & cookie security options
  - Secure response headers (where relevant)
- Ensure the Worker code is **defensive by default**

Do **not** use this skill for:

- Business auth logic (login, JWT creation, roles) — in HariMu's gateway that lives in `backend/ai-gateway/src/auth.ts` (HMAC install tokens); there is no separate auth skill in this repo
- Observability & logging → `cloudflare-worker-dev` / `workers-best-practices` (Worker Logs); there is no `cloudflare-observability-logging-monitoring` skill in this repo
- D1/R2 structural design → `cloudflare-deploy` / `workers-best-practices`

## Scope — HariMu's gateway is a plain Worker, not Hono

HariMu's only backend, `backend/ai-gateway`, is a TypeScript Cloudflare Worker with a plain
`fetch` handler in `src/index.ts`. It uses **no Hono** (0 references in `src/` or
`package.json`). Do not paste Hono middleware (`hono/cors`, `MiddlewareHandler`,
`c.env`, `app.post`, …) into it — the examples below are written in the plain-handler
style the gateway actually uses. **Hono adoption is a separate owner decision** (a new
dependency); until the owner adopts it, Hono middleware examples do not apply to this repo.

The gateway's own security code is the reference implementation for every section below:

- **Rate limiting + daily quota — `src/limits.ts`.** `enforceRateLimit` / `enforceQuota` / `enforceInstallRateLimit` count against the `JOBS` KV binding (`RATE_LIMIT_PER_MIN` 30/min, `DAILY_QUOTA` 20/day by default in `wrangler.toml`). KV counters are best-effort: the get-then-put is not atomic under concurrency (stated in `limits.ts` itself). For strict limits, use a Durable Object `RateLimiter` or the Workers Rate Limiting API.
- **Auth — `src/auth.ts`.** HMAC-SHA256 install tokens (`INSTALL_TOKEN_SECRET`, set with `wrangler secret put`); `requireInstallToken` enforces `Authorization: Bearer <token>` on every data route.
- **CORS — `corsHeaders` in `src/index.ts`.** Origin comes from `ALLOWED_ORIGIN`; the default `*` is safe only because every data endpoint requires a Bearer token and the gateway sets no cookies. Set `ALLOWED_ORIGIN` to an exact origin before adding any cookie-based or browser-credentialed flow.
- **Secrets — `wrangler secret put <NAME>` only; read via `env.<NAME>`.** Never in code, logs, or error responses.
- **Input validation — `src/http-util.ts`.** `readJson` (size-capped), `requireString` / `optionalString` / `optionalFile`; uploads via `readUploadForm` (enforces `MAX_UPLOAD_BYTES`, 10 MiB by default in `wrangler.toml`).
- **Security headers — wrap the `Response`.** The gateway's responses are built with `jsonResponse` / `binaryResponse` / `errorResponse` (`src/errors.ts`: `content-type`, `cache-control: no-store`, `x-request-id`, `retry-after` when applicable). Add further headers the same way `withCors` wraps responses in `src/index.ts` (`new Response(response.body, { status, headers })`); the gateway sets no `X-Frame-Options` / HSTS itself — add them only for browser-facing responses.

---

## When To Apply This Skill

Trigger this skill when the user asks for things like:

- “Harden security for my Cloudflare Worker API.”
- “Add rate limiting / abuse protection.”
- “Restrict access to specific IPs / regions.”
- “Secure CORS, cookies, and headers.”
- “Make sure secrets are handled safely with Workers.”

Avoid when:

- The question is purely business logic with no security angle.
- Security is enforced entirely by external infra (e.g. dedicated API gateway), and this Worker is a private backend behind that.

---

## Threat Model & Principles

This skill assumes:

- Your Workers API is **internet-exposed**.
- You want to protect against:
  - Brute-force / credential stuffing
  - Basic DDoS/flooding at the application level
  - Abuse of public endpoints (scrapers, bots, etc.)
  - CSRF / CORS misconfigurations for browser clients
  - Leaking secrets via logs or error responses

Guiding principles:

1. **Least privilege** – only expose necessary endpoints and data.
2. **Defense in depth** – combine Cloudflare edge protections + app-level checks.
3. **Secure defaults** – default to deny, then explicitly allow as needed.
4. **No secrets in code** – always use env/bindings for secrets.

---

## Edge-Level Protections (Cloudflare Dashboard)

Even though this skill cannot click the dashboard, it should **guide configuration**:

- **WAF / Security Center**:
  - Enable the Cloudflare Managed Ruleset.
  - Turn on basic bot protection for public APIs.
- **Rate Limiting Rules**:
  - Example: limit `/auth/login` to N requests per minute per IP.
- **IP Access Rules**:
  - Allowlist internal tools (admin panels, /internal endpoints).
  - Block known bad IP ranges or countries where appropriate.

Example conceptual rule:

- Limit `POST /v1/auth/login` to **5 requests per minute per IP**.
- Block IPs that exceed that limit repeatedly.

This skill will describe how to **combine** these with app-level limits.

---

## App-Level Rate Limiting

Inside the Worker, implement **additional rate protection** for critical routes.
HariMu's gateway already does this in `src/limits.ts` — extend that file rather than
adding a second limiter:

- **Option A**: Use Cloudflare KV for simple counters (what `limits.ts` does).
- **Option B**: Use D1 or Durable Objects for more advanced needs.

The gateway's pattern (`enforceRateLimit` in `src/limits.ts`, KV binding `JOBS`):

```ts
// src/limits.ts — existing pattern; extend it, do not duplicate it
export async function enforceRateLimit(env: Env, installId: string): Promise<void> {
  const limit = num(env.RATE_LIMIT_PER_MIN, 30);
  const minute = Math.floor(Date.now() / 60000);
  const key = `rl:${installId}:${minute}`;
  const used = Number((await env.JOBS.get(key)) ?? "0");
  if (used >= limit) {
    throw new ApiError(429, "rate_limited", `Batas ${limit} permintaan/menit tercapai`, {
      retryable: true,
      retryAfterSec: secondsUntilNextMinute(),
      details: { limit, used },
    });
  }
  await env.JOBS.put(key, String(used + 1), { expirationTtl: 180 });
}
```

Called from the route handler before the protected work, e.g. `await enforceRateLimit(env, auth.installId)` in `route()` (`src/index.ts`).

This skill will:

- Emphasize that KV-based rate limiting is **best-effort** (not perfect under heavy concurrency): the get-then-put above is not atomic — two concurrent requests can both read the same count and both pass. For a strict limit, use a Durable Object `RateLimiter` or the Workers Rate Limiting API instead.
- Suggest Cloudflare’s native rate limiting at edge as an additional layer.

---

## IP-based Restrictions (App Layer)

For admin or internal routes, add IP allowlisting. Read the client IP from the
`cf-connecting-ip` header, exactly as `enforceInstallRateLimit` in `src/limits.ts` does:

```ts
// Guard applied in the fetch/route handler, before the protected route runs
function requireAllowlistedIp(request: Request, allowedIps: string[]): void {
  const ip = request.headers.get("cf-connecting-ip") ?? "";
  if (!ip || !allowedIps.includes(ip)) {
    throw new ApiError(403, "forbidden", "Forbidden");
  }
}

// in route():
if (path.startsWith("/admin")) {
  requireAllowlistedIp(request, ["1.2.3.4", "5.6.7.8"]);
  // ...admin handling (plus install-token auth, see below)
}
```

This skill should:

- Warn that IP allowlists break for users behind VPNs / mobile networks unless you control the infra.
- Suggest using **zero-trust** or identity-aware proxies for high-security use cases.

---

## CORS & Browser Security

For browser clients, configure CORS carefully:

- Default to **deny-all** unless explicitly needed.
- For allowed origins, specify exact domains (no `*` unless truly public APIs).

HariMu's gateway already implements this in `corsHeaders` (`src/index.ts`) — extend it,
do not add a second CORS layer:

```ts
function corsHeaders(env: Env): Record<string, string> {
  // Origin can be restricted via ALLOWED_ORIGIN; the default "*" is safe here
  // because every data endpoint requires a Bearer token (no cookies), so there
  // is no credentialed CORS. Set ALLOWED_ORIGIN to an exact origin before
  // adding any cookie-based or browser-credentialed flow.
  const origin = (env.ALLOWED_ORIGIN ?? "*").trim() || "*";
  return {
    "access-control-allow-origin": origin,
    "access-control-allow-headers": "authorization, content-type, x-install-key",
    "access-control-allow-methods": "GET, POST, OPTIONS",
    vary: "origin",
  };
}

function withCors(response: Response, env: Env): Response {
  const headers = new Headers(response.headers);
  for (const [key, value] of Object.entries(corsHeaders(env))) headers.set(key, value);
  return new Response(response.body, { status: response.status, headers });
}
```

This skill will:

- Ensure you don’t accidentally allow cross-site credential sharing with `origin: "*"`, `credentials: true`.
- Advise per-env origin lists (dev vs prod).

---

## Cookie & Session Security

**Not applicable to HariMu's gateway as written:** it sets no cookies — auth is a
Bearer install token (`src/auth.ts`), and `corsHeaders` deliberately allows no
credentials. The rules below apply only if cookie-based auth is ever added; do not
add cookies to the gateway just to use them.

When using cookies (e.g. for auth tokens), enforce:

- `HttpOnly` – prevent JS access.
- `Secure` – only over HTTPS.
- `SameSite` – `Lax` or `Strict` unless you require cross-site flows.

Example cookie header for Workers:

```ts
const token = "jwt-token-here";
const headers = new Headers(response.headers);
headers.set("Set-Cookie",
  `access_token=${token}; HttpOnly; Secure; Path=/; SameSite=Lax; Max-Age=900`,
);
return new Response(response.body, { status: response.status, headers });
```

This skill should:

- Discourage storing sensitive tokens in localStorage.
- Encourage short-lived access tokens + robust refresh strategy when needed (handled in auth code, `src/auth.ts` in this repo).

---

## Secrets Management

This skill must enforce:

- All secrets are stored in Cloudflare **Worker secrets**, NOT in source code.

Use Wrangler:

```bash
wrangler secret put JWT_SECRET
wrangler secret put SENTRY_DSN
```

Then access via `env.JWT_SECRET`, `env.SENTRY_DSN` with proper typing in the `Env` interface (see `backend/ai-gateway/src/config.ts`; the gateway's required secrets are `INSTALL_TOKEN_SECRET` and `DOWNLOAD_SIGNING_SECRET`).

It should:

- Warn against logging secrets or including them in error messages.
- Keep secrets **env-specific** if necessary (different keys per env).

---

## Secure Response Headers

Even though Workers don’t control all headers like a full web server, this skill can help add:

- `X-Content-Type-Options: nosniff`
- `X-Frame-Options: DENY` (if no framing required)
- `Referrer-Policy: no-referrer` or similar
- `Strict-Transport-Security` *(only when behind HTTPS and with care)*

Wrap the `Response` the same way `withCors` does in `src/index.ts`:

```ts
// src/index.ts pattern — add headers by wrapping, not by mutating in place
function withSecurityHeaders(response: Response): Response {
  const headers = new Headers(response.headers);
  headers.set("X-Content-Type-Options", "nosniff");
  headers.set("X-Frame-Options", "DENY");
  headers.set("Referrer-Policy", "no-referrer");
  // HSTS usually added at the CDN/edge; be careful adding it here blindly.
  return new Response(response.body, { status: response.status, headers });
}
```

Apply it in the `fetch` handler (e.g. `return withSecurityHeaders(withCors(await route(...), env))`) or per route group, depending on needs. Note the gateway's own responses (`jsonResponse` / `binaryResponse` / `errorResponse` in `src/errors.ts`) already set `content-type`, `cache-control: no-store`, and `x-request-id` — do not duplicate those.

---

## Input Validation & Sanitization

Validate all external input before use. HariMu's gateway does this with the helpers in
`src/http-util.ts` — use them, do not write a second validation layer:

- `readJson(request, maxBytes)` — size-capped JSON body parsing (invalid JSON → 400).
- `requireString(value, field, maxLength)` — non-empty string within a length cap.
- `optionalString(form, field)` / `optionalFile(form, field)` — multipart form fields.
- `readUploadForm(request, maxBytes)` — multipart parsing with a per-file size cap (`MAX_UPLOAD_BYTES`, 10 MiB by default).

Example pattern (high-level):

- Validate `id` path params (UUID, numeric, etc.) — the gateway does this inline, e.g. `/v1/jobs/<id>` requires `/^[0-9a-fA-F-]{8,64}$/`.
- Validate file types and size limits for uploads before hitting R2 — `readUploadForm` enforces size; check `file.type` against an allowlist before storing.

---

## Upload & Download Security for R2

HariMu's gateway stores artifacts in the `ARTIFACTS` R2 binding (`wrangler.toml`) and
serves downloads only via short-lived HMAC-signed URLs (`signDownload` /
`verifyDownload` in `src/downloads.ts`) — never by raw object key. This skill should:

- Enforce **allowed MIME types** for uploads.
- Enforce **max file size** (either at app level via `readUploadForm` or via Cloudflare limits).
- Prevent directory traversal via keys — treat keys as opaque and sanitized.

Example in upload handler (plain-Worker style):

```ts
const allowedTypes = ["image/jpeg", "image/png"];
if (!allowedTypes.includes(file.type)) {
  throw new ApiError(415, "unsupported_media_type", "Unsupported file type");
}

if (file.size > 5 * 1024 * 1024) {
  throw new ApiError(413, "payload_too_large", "File too large");
}
```

---

## Admin & Debug Endpoint Lockdown

This skill will recommend:

- Protecting any admin/debug endpoints (`/admin`, `/metrics`, `/debug`) with:
  - Strong authentication — in this repo, `requireInstallToken` (`src/auth.ts`) plus an install-token scope/role check; there is no role middleware to import.
  - Optional IP allowlists (see IP-based Restrictions above).
- Never exposing:
  - Raw logs.
  - Environment variables.
  - Internal debug dumps to the public.

Example (plain-Worker style, in `route()`):

```ts
if (path === "/admin/health" && method === "GET") {
  const auth = await requireInstallToken(request, env); // Bearer install token
  requireAllowlistedIp(request, ["1.2.3.4"]);          // optional IP lock
  return jsonResponse({ status: "ok" }, 200, requestId);
}
```

---

## Security Review Checklist

When this skill is active, it can apply a checklist over the project:

1. **Secrets**: stored only in `env.*`, not in code/logs.
2. **Auth**: all protected routes use auth (`requireInstallToken` in this repo).
3. **Admin**: admin-only endpoints have auth + optional IP lock.
4. **Rate limit**: login & other sensitive routes protected (`src/limits.ts`).
5. **CORS**: strict origins, correct credentials settings (`ALLOWED_ORIGIN`).
6. **Uploads**: type/size validation, safe key naming (`readUploadForm`).
7. **Headers**: security headers present for browser-facing responses.
8. **Error messages**: no leakage of internals or stack traces to clients in prod (`ApiError` codes in `src/errors.ts`).
9. **WAF / Edge rules**: Cloudflare edge configured where possible.

---

## Interaction With Other Skills

- `cloudflare-worker-dev`:
  - Worker structure, KV patterns, and deployment/debugging commands this skill builds on.
- `cloudflare-deploy`:
  - Deployment, environment, and binding setup (including `wrangler secret put` and per-env vars).
- `workers-best-practices`:
  - Worker runtime guidance, bindings, and observability (Worker Logs) for security events such as rate-limit hits and blocked IPs.
- `api-security-hardening`:
  - Neighbour skill: generic API hardening checklist (Express/FastAPI reference) plus the same Worker-native gateway section; use this skill for the gateway itself.

---

## Example Prompts That Should Use This Skill

- “Harden security on my Worker API running on Cloudflare Workers.”
- “Add rate limiting and IP allowlists to sensitive routes.”
- “Lock down CORS and cookie security for my app.”
- “Secure R2 uploads and prevent abuse.”
- “Give me a security checklist for my Cloudflare Worker before going to prod.”

For such tasks, rely on this skill to push your Cloudflare Workers/Pages APIs towards a
**robust, production-ready security posture**, coordinated with auth, storage, and deployment skills.
