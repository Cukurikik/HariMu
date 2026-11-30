---
name: api-security-hardening
description: REST API security hardening with authentication, rate limiting, input validation, security headers. Use for production APIs, security audits, defense-in-depth, or encountering vulnerabilities, injection attacks, CORS issues.
license: MIT
---

# API Security Hardening

Protect REST APIs against common vulnerabilities with multiple security layers.

## Scope — read this first

**HariMu's only backend is `backend/ai-gateway`: a TypeScript Cloudflare Worker with a plain `fetch` handler in `src/index.ts`.** It uses no Hono (0 references in `src/` or `package.json`), no Express, no Node server, and no MongoDB. For HariMu work, use the Worker-native section below; the Express/FastAPI material further down is generic reference only and does not apply to the gateway. The applicable hardening skill for the gateway itself is `cloudflare-security-hardening`.

## Worker-native hardening (HariMu's gateway)

The gateway's own security code is the reference implementation:

- **Rate limiting + daily quota — `src/limits.ts`.** `enforceRateLimit` / `enforceQuota` / `enforceInstallRateLimit` count against the `JOBS` KV binding (`RATE_LIMIT_PER_MIN` 30/min, `DAILY_QUOTA` 20/day by default in `wrangler.toml`). KV counters are best-effort: the get-then-put is not atomic under concurrency (stated in `limits.ts` itself). For strict limits, use a Durable Object `RateLimiter` or the Workers Rate Limiting API.
- **Auth — `src/auth.ts`.** HMAC-SHA256 install tokens (`INSTALL_TOKEN_SECRET`, set with `wrangler secret put`); `requireInstallToken` enforces `Authorization: Bearer <token>` on every data route.
- **CORS — `corsHeaders` in `src/index.ts`.** Origin comes from `ALLOWED_ORIGIN`; the default `*` is safe only because every data endpoint requires a Bearer token and the gateway sets no cookies. Set `ALLOWED_ORIGIN` to an exact origin before adding any cookie-based or browser-credentialed flow.
- **Secrets — `wrangler secret put <NAME>` only; read via `env.<NAME>`.** Never in code, logs, or error responses.
- **Input validation — `src/http-util.ts`.** `readJson` (size-capped), `requireString` / `optionalString` / `optionalFile`; uploads via `readUploadForm` (enforces `MAX_UPLOAD_BYTES`, 10 MiB by default in `wrangler.toml`).
- **Security headers — wrap the `Response`.** The gateway's responses are built with `jsonResponse` / `binaryResponse` / `errorResponse` (`src/errors.ts`: `content-type`, `cache-control: no-store`, `x-request-id`, `retry-after` when applicable). Add further headers the same way `withCors` wraps responses in `src/index.ts` (`new Response(response.body, { status, headers })`); the gateway sets no `X-Frame-Options` / HSTS itself — add them only for browser-facing responses.
- **Hono adoption is a separate owner decision** (a new dependency). Until the owner adopts Hono, Hono middleware examples do not apply to this repo.

## Security Middleware Stack (Express) — generic reference only, not the gateway

```javascript
const helmet = require('helmet');
const rateLimit = require('express-rate-limit');
const mongoSanitize = require('express-mongo-sanitize');

app.use(helmet());
app.use(mongoSanitize());
// For input sanitization, do NOT use the
// deprecated `xss-clean` package (unmaintained since 2018; its own README
// recommends migrating off it). Escape untrusted values at render instead
// (see the express-validator note in Input Validation below).

app.use('/api/', rateLimit({
  windowMs: 15 * 60 * 1000,
  max: 100
}));

app.use('/api/auth/', rateLimit({
  windowMs: 15 * 60 * 1000,
  max: 5
}));
```

## Input Validation — generic reference only (Express); for the gateway, see the Worker-native section above

```javascript
const { body, validationResult } = require('express-validator');
const escapeHtml = require('escape-html');

app.post('/users',
  body('email').isEmail().normalizeEmail(),
  body('password').isLength({ min: 8 }).matches(/[A-Z]/).matches(/[0-9]/),
  // express-validator v7+ removed the built-in .escape() sanitizer; use a
  // customSanitizer backed by `escape-html` to HTML-escape the value.
  body('name').trim().isLength({ max: 100 }).customSanitizer(v => escapeHtml(v)),
  (req, res) => {
    const errors = validationResult(req);
    if (!errors.isEmpty()) {
      return res.status(400).json({ errors: errors.array() });
    }
    // Process request
  }
);
```

## Security Headers — generic reference only (Express); for the gateway, see the Worker-native section above

```javascript
app.use((req, res, next) => {
  res.setHeader('Content-Security-Policy', "default-src 'self'");
  res.setHeader('X-Frame-Options', 'DENY');
  res.setHeader('X-Content-Type-Options', 'nosniff');
  res.setHeader('Strict-Transport-Security', 'max-age=31536000; includeSubDomains');
  // No X-XSS-Protection: the header is deprecated and ignored by modern
  // browsers; CSP is the control.
  next();
});
```

## Security Checklist

- [ ] HTTPS everywhere
- [ ] Authentication on all protected routes
- [ ] Input validation and sanitization
- [ ] Rate limiting enabled
- [ ] Security headers configured
- [ ] CORS restricted to allowed origins
- [ ] No stack traces in production errors
- [ ] Audit logging enabled
- [ ] Dependencies regularly updated

## Additional Implementations — generic reference only (FastAPI/Nginx); not the gateway

See [references/python-nginx.md](references/python-nginx.md) for:
- Python FastAPI security middleware
- Pydantic input validation with password rules
- Nginx SSL/TLS and security headers configuration
- HTTP Parameter Pollution prevention

## Never Do

- Trust user input without validation
- Return detailed errors in production
- Store secrets in code
- Use GET for state-changing operations
- Disable security for convenience
