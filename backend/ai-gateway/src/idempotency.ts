import { ApiError } from "./errors";
import type { Env } from "./config";

/**
 * Idempotensi POST (Fase 13, C-16).
 *
 * Masalah yang terbukti live 2026-12-02: retry POST yang sama (IOException
 * lalu retry, atau refresh 401) mengulang pekerjaan server — kuota
 * terpotong dua kali dan video-job bisa terduplikasi. Klien (AiClient)
 * mengirim satu `Idempotency-Key` (UUID) per intent; gateway:
 *
 * - Lookup SEBELUM handler mana pun (di route(), setelah autentikasi —
 *   butuh installId terverifikasi — dan sebelum enforceQuota): kunci yang
 *   sudah ada + body yang sama → replay respons tersimpan tanpa memotong
 *   kuota lagi; kunci yang sama + body berbeda → 422 (satu kunci = satu
 *   intent; body berbeda = bug klien).
 * - Store SETELAH route() mengembalikan respons 2xx (di fetch()): hanya
 *   respons sukses yang disimpan; error (400/500) tidak pernah disimpan
 *   supaya retry setelah error mengulang pekerjaan, bukan mengulang error.
 * - Sidik jari = SHA-256 body mentah. Multipart dikecualikan dari sidik
 *   jari (boundary acak per kirim) — kecocokan hanya berdasarkan kunci.
 * - Respons biner (TTS audio, gambar) disimpan sebagai base64 dengan batas
 *   8 MB; di atas itu replay tidak dijamin (didokumentasikan, bukan error).
 * - Rate limit tetap berlaku untuk replay (membatasi laju request, bukan
 *   kuota) — enforceRateLimit jalan sebelum lookup.
 * - Klien lama tanpa header berjalan normal (kompatibel mundur).
 */

const HEADER = "Idempotency-Key";
const MAX_STORED_BYTES = 8 * 1024 * 1024;
const IDEMPOTENCY_TTL_SEC = 24 * 3600;

interface StoredIdempotentResponse {
  status: number;
  contentType: string;
  fingerprint: string | null;
  bodyB64: string;
}

function idempotencyKey(installId: string, key: string): string {
  return `idem:${installId}:${key}`;
}

function bytesToBase64(bytes: Uint8Array): string {
  let binary = "";
  const chunk = 0x8000;
  for (let i = 0; i < bytes.length; i += chunk) {
    binary += String.fromCharCode(...bytes.subarray(i, i + chunk));
  }
  return btoa(binary);
}

function base64ToBytes(b64: string): Uint8Array {
  const binary = atob(b64);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i += 1) bytes[i] = binary.charCodeAt(i);
  return bytes;
}

async function fingerprintOf(request: Request): Promise<string | null> {
  const contentType = request.headers.get("content-type") ?? "";
  if (contentType.includes("multipart/form-data")) return null;
  const text = await request.clone().text();
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(text));
  return [...new Uint8Array(digest)].map((b) => b.toString(16).padStart(2, "0")).join("");
}

export async function lookupIdempotentReplay(
  env: Env,
  installId: string,
  request: Request,
  requestId: string,
): Promise<Response | null> {
  if (request.method.toUpperCase() !== "POST") return null;
  const key = request.headers.get(HEADER)?.trim();
  if (!key) return null;
  const raw = await env.JOBS.get(idempotencyKey(installId, key));
  if (!raw) return null;
  let stored: StoredIdempotentResponse;
  try {
    stored = JSON.parse(raw) as StoredIdempotentResponse;
  } catch {
    return null;
  }
  const fingerprint = await fingerprintOf(request);
  if (stored.fingerprint !== null && fingerprint !== null && stored.fingerprint !== fingerprint) {
    throw new ApiError(
      422,
      "idempotency_key_reused",
      "Idempotency-Key sudah dipakai untuk isi permintaan yang berbeda",
    );
  }
  const headers = new Headers();
  headers.set("content-type", stored.contentType);
  headers.set("cache-control", "no-store");
  headers.set("x-request-id", requestId);
  headers.set("x-idempotency-replayed", "1");
  return new Response(base64ToBytes(stored.bodyB64), { status: stored.status, headers });
}

export async function storeIdempotentResponse(
  env: Env,
  request: Request,
  response: Response,
): Promise<void> {
  if (request.method.toUpperCase() !== "POST") return;
  const key = request.headers.get(HEADER)?.trim();
  if (!key) return;
  if (response.status < 200 || response.status >= 300) return;
  // Token sudah diverifikasi di dalam route(); bila tidak valid, route()
  // melempar sebelum ada respons 2xx — jadi installId dari header di sini
  // selalu sudah terverifikasi. /v1/install tidak pernah sampai ke sini
  // (tidak memakai Idempotency-Key).
  const auth = request.headers.get("authorization") ?? "";
  const installId = auth.toLowerCase().startsWith("bearer ")
    ? auth.slice(7).trim().split(".")[0]
    : "";
  if (!installId) return;
  const fingerprint = await fingerprintOf(request);
  const bytes = new Uint8Array(await response.clone().arrayBuffer());
  if (bytes.byteLength > MAX_STORED_BYTES) return;
  const envelope: StoredIdempotentResponse = {
    status: response.status,
    contentType: response.headers.get("content-type") ?? "application/octet-stream",
    fingerprint,
    bodyB64: bytesToBase64(bytes),
  };
  await env.JOBS.put(idempotencyKey(installId, key), JSON.stringify(envelope), {
    expirationTtl: IDEMPOTENCY_TTL_SEC,
  });
}
