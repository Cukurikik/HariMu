// @vitest-environment node
/**
 * Test urutan kuota vs provider + idempotensi POST (Fase 13).
 *
 * Berbeda dengan gateway.test.ts (pool workers + SELF), file ini memanggil
 * export fetch Worker secara langsung dengan Env palsu (KV in-memory),
 * supaya mode LIVE bisa diuji tanpa TRANSLATE_API_KEY — persis kondisi
 * produksi yang terbukti live 2026-12-02: POST /v1/translate → 501
 * provider_not_configured TAPI kuota sudah terpotong 0→1.
 *
 * RED:
 * - translate/video-generate tanpa provider live: 501 tapi kuota tetap
 *   terpotong (enforceQuota jalan SEBELUM resolve provider).
 * - retry POST dengan Idempotency-Key yang sama: kuota terpotong dua kali
 *   (tidak ada replay).
 * - Idempotency-Key yang sama dengan body berbeda: lolos sebagai request
 *   baru (seharusnya 422 — kunci mengikat SATU intent).
 */
import worker from "../src/index";
import { issueInstallToken } from "../src/auth";
import type { Env } from "../src/config";
import { describe, expect, it } from "vitest";

const BASE = "https://gateway.test";

function memoryKv(): KVNamespace {
  const store = new Map<string, string>();
  return {
    get: async (key: string) => store.get(key) ?? null,
    put: async (key: string, value: string) => {
      store.set(key, value);
    },
    delete: async (key: string) => {
      store.delete(key);
    },
    list: async () => ({
      keys: [...store.keys()].map((name) => ({ name })),
      list_complete: true,
      cursor: "",
    }),
  } as unknown as KVNamespace;
}

function fakeEnv(overrides: Partial<Env> = {}): Env {
  return {
    JOBS: memoryKv(),
    ARTIFACTS: {} as unknown as R2Bucket,
    PROVIDER_MODE: "live",
    INSTALL_TOKEN_SECRET: "test-install-secret-0123456789",
    DOWNLOAD_SIGNING_SECRET: "test-download-secret-0123456789",
    RATE_LIMIT_PER_MIN: "30",
    DAILY_QUOTA: "5",
    ...overrides,
  } as Env;
}

async function tokenFor(env: Env, installId: string): Promise<string> {
  const issued = await issueInstallToken(env, installId);
  return issued.token;
}

async function quotaUsed(env: Env, token: string): Promise<number> {
  const response = await worker.fetch(
    new Request(`${BASE}/v1/quota`, {
      headers: { authorization: `Bearer ${token}` },
    }),
    env,
  );
  expect(response.status).toBe(200);
  const body = (await response.json()) as { used: number; limit: number };
  return body.used;
}

describe("kuota tidak boleh terpotong untuk 501 provider_not_configured", () => {
  it("translate tanpa provider live: 501 dan kuota tetap 0", async () => {
    const env = fakeEnv();
    const token = await tokenFor(env, "quota-translate-0001");
    const response = await worker.fetch(
      new Request(`${BASE}/v1/translate`, {
        method: "POST",
        headers: {
          authorization: `Bearer ${token}`,
          "content-type": "application/json",
        },
        body: JSON.stringify({ text: "halo", targetLang: "en" }),
      }),
      env,
    );
    expect(response.status).toBe(501);
    const body = (await response.json()) as { code: string };
    expect(body.code).toBe("provider_not_configured");
    expect(await quotaUsed(env, token)).toBe(0);
  });

  it("video-generate tanpa provider live: 501 dan kuota tetap 0", async () => {
    const env = fakeEnv();
    const token = await tokenFor(env, "quota-video-00001");
    const response = await worker.fetch(
      new Request(`${BASE}/v1/video-generate`, {
        method: "POST",
        headers: {
          authorization: `Bearer ${token}`,
          "content-type": "application/json",
        },
        body: JSON.stringify({ prompt: "kucing di pantai", durationSec: 4, aspect: "16:9" }),
      }),
      env,
    );
    expect(response.status).toBe(501);
    const body = (await response.json()) as { code: string };
    expect(body.code).toBe("provider_not_configured");
    expect(await quotaUsed(env, token)).toBe(0);
  });

  it("translate mock yang berhasil tetap memotong kuota 1", async () => {
    const env = fakeEnv({ PROVIDER_MODE: "mock" });
    const token = await tokenFor(env, "quota-translate-mock1");
    const response = await worker.fetch(
      new Request(`${BASE}/v1/translate`, {
        method: "POST",
        headers: {
          authorization: `Bearer ${token}`,
          "content-type": "application/json",
        },
        body: JSON.stringify({ text: "halo", targetLang: "en" }),
      }),
      env,
    );
    expect(response.status).toBe(200);
    const body = (await response.json()) as { text: string; mock: boolean };
    expect(body.mock).toBe(true);
    expect(body.text).toContain("halo");
    expect(await quotaUsed(env, token)).toBe(1);
  });
});

describe("idempotensi POST (C-16)", () => {
  it("retry dengan kunci + body yang sama di-replay tanpa memotong kuota lagi", async () => {
    const env = fakeEnv({ PROVIDER_MODE: "mock" });
    const token = await tokenFor(env, "idem-replay-00001");
    const headers = {
      authorization: `Bearer ${token}`,
      "content-type": "application/json",
      "Idempotency-Key": "idem-key-replay-1",
    };
    const body = JSON.stringify({ text: "halo", targetLang: "en" });
    const first = await worker.fetch(
      new Request(`${BASE}/v1/translate`, { method: "POST", headers, body }),
      env,
    );
    expect(first.status).toBe(200);
    expect(first.headers.get("x-idempotency-replayed")).toBeNull();
    expect(await quotaUsed(env, token)).toBe(1);

    const second = await worker.fetch(
      new Request(`${BASE}/v1/translate`, { method: "POST", headers, body }),
      env,
    );
    expect(second.status).toBe(200);
    expect(second.headers.get("x-idempotency-replayed")).toBe("1");
    const secondBody = (await second.json()) as { text: string };
    expect(secondBody.text).toContain("halo");
    expect(await quotaUsed(env, token)).toBe(1);
  });

  it("kunci yang sama dengan body berbeda ditolak 422", async () => {
    const env = fakeEnv({ PROVIDER_MODE: "mock" });
    const token = await tokenFor(env, "idem-mismatch-0001");
    const headers = {
      authorization: `Bearer ${token}`,
      "content-type": "application/json",
      "Idempotency-Key": "idem-key-mismatch-1",
    };
    const first = await worker.fetch(
      new Request(`${BASE}/v1/translate`, {
        method: "POST",
        headers,
        body: JSON.stringify({ text: "halo", targetLang: "en" }),
      }),
      env,
    );
    expect(first.status).toBe(200);

    const second = await worker.fetch(
      new Request(`${BASE}/v1/translate`, {
        method: "POST",
        headers,
        body: JSON.stringify({ text: "selamat pagi", targetLang: "en" }),
      }),
      env,
    );
    expect(second.status).toBe(422);
    const body = (await second.json()) as { code: string };
    expect(body.code).toBe("idempotency_key_reused");
    // Permintaan yang ditolak tidak memotong kuota lagi.
    expect(await quotaUsed(env, token)).toBe(1);
  });

  it("POST tanpa kunci berjalan normal (kompatibel mundur)", async () => {
    const env = fakeEnv({ PROVIDER_MODE: "mock" });
    const token = await tokenFor(env, "idem-nokey-000001");
    const response = await worker.fetch(
      new Request(`${BASE}/v1/translate`, {
        method: "POST",
        headers: {
          authorization: `Bearer ${token}`,
          "content-type": "application/json",
        },
        body: JSON.stringify({ text: "halo", targetLang: "en" }),
      }),
      env,
    );
    expect(response.status).toBe(200);
    expect(response.headers.get("x-idempotency-replayed")).toBeNull();
    expect(await quotaUsed(env, token)).toBe(1);
  });
});
