import type { Env } from "./config";
import { isMockMode, num } from "./config";
import { signDownload, verifyDownload } from "./downloads";
import { ApiError, asApiError, binaryResponse, errorResponse, jsonResponse } from "./errors";
import { issueInstallToken, requireInstallToken } from "./auth";
import { enforceInstallRateLimit, enforceQuota, enforceRateLimit, quotaStatus, QUOTA_COST } from "./limits";
import { lookupIdempotentReplay, storeIdempotentResponse } from "./idempotency";
import { createVideoJob, refreshJob } from "./jobs";
import { resolveProvider, resolveTranslateProvider, resolveWeatherProvider } from "./providers";
import { geocodePlace } from "./providers/geocoding";
import { exchangeRates } from "./providers/rates";
import { lookupWord } from "./providers/dictionary";
import {
  checkGrammar,
  GRAMMAR_MAX_TEXT_CHARS,
  SUPPORTED_GRAMMAR_LANGUAGES,
} from "./providers/grammar";
import {
  MUSIC_DEFAULT_LIMIT,
  MUSIC_MAX_LIMIT,
  MUSIC_MAX_TERM_CHARS,
  MUSIC_SUPPORTED_COUNTRIES,
  searchMusic,
} from "./providers/music";
import {
  COUNTRY_INDICATORS,
  fetchCountryData,
  validateCountryCode,
  validateIndicators,
} from "./providers/country";
import { fetchRadarFrames } from "./providers/radar";
import { fetchFlightStates, validateBbox } from "./providers/flights";
import {
  optionalFile,
  optionalString,
  readJson,
  requireString,
} from "./http-util";

const VERSION = "1.0.0";

/** Perbandingan string waktu-konstan sederhana untuk kunci registrasi instalasi. */
function constantTimeStringEquals(a: string, b: string): boolean {
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i += 1) diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  return diff === 0;
}

function corsHeaders(env: Env): Record<string, string> {
  // Origin dapat dibatasi lewat ALLOWED_ORIGIN; default "*" aman karena semua endpoint data
  // memakai Bearer token (tanpa cookie), sehingga tidak ada credentialed CORS.
  const origin = (env.ALLOWED_ORIGIN ?? "*").trim() || "*";
  return {
    "access-control-allow-origin": origin,
    "access-control-allow-headers": "authorization, content-type, x-install-key, idempotency-key",
    "access-control-allow-methods": "GET, POST, OPTIONS",
    vary: "origin",
  };
}

function withCors(response: Response, env: Env): Response {
  const headers = new Headers(response.headers);
  for (const [key, value] of Object.entries(corsHeaders(env))) headers.set(key, value);
  return new Response(response.body, { status: response.status, headers });
}

function mockHeaders(providerMock: boolean): Record<string, string> {
  return providerMock ? { "x-mock": "1", "x-provider": "mock" } : { "x-mock": "0" };
}

async function readUploadForm(request: Request, maxBytes: number): Promise<FormData> {
  const declared = Number(request.headers.get("content-length") ?? "0");
  if (Number.isFinite(declared) && declared > maxBytes) {
    throw new ApiError(413, "payload_too_large", `Ukuran unggahan melebihi ${maxBytes} byte`, {
      details: { maxBytes },
    });
  }
  let form: FormData;
  try {
    form = await request.formData();
  } catch {
    throw new ApiError(400, "bad_request", "Body harus multipart/form-data");
  }
  for (const value of form.values()) {
    if (value instanceof File && value.size > maxBytes) {
      throw new ApiError(413, "payload_too_large", `Berkas '${value.name}' melebihi ${maxBytes} byte`, {
        details: { maxBytes, name: value.name, size: value.size },
      });
    }
  }
  return form;
}

async function fileBytes(file: File): Promise<Uint8Array> {
  return new Uint8Array(await file.arrayBuffer());
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const requestId = crypto.randomUUID().slice(0, 8);
    try {
      // route() bekerja pada clone agar body request asli tetap bisa dibaca
      // storeIdempotentResponse() di bawah (Fase 13, C-16).
      const response = await route(request.clone(), env, requestId);
      // Simpan respons 2xx POST dengan Idempotency-Key untuk replay.
      // Gagal simpan tidak boleh menggagalkan respons yang sudah jadi.
      await storeIdempotentResponse(env, request, response).catch(() => undefined);
      return withCors(response, env);
    } catch (cause) {
      return withCors(errorResponse(asApiError(cause), requestId), env);
    }
  },
};

async function route(request: Request, env: Env, requestId: string): Promise<Response> {
  const url = new URL(request.url);
  const path = url.pathname.replace(/\/+$/, "") || "/";
  const method = request.method.toUpperCase();
  const maxUploadBytes = num(env.MAX_UPLOAD_BYTES, 10 * 1024 * 1024);

  if (method === "OPTIONS") {
    return new Response(null, { status: 204, headers: corsHeaders(env) });
  }

  if (path === "/v1/health" && method === "GET") {
    return jsonResponse(
      {
        status: "ok",
        version: VERSION,
        mode: isMockMode(env) ? "mock" : "live",
        corsOrigin: (env.ALLOWED_ORIGIN ?? "*").trim() || "*",
        time: new Date().toISOString(),
      },
      200,
      requestId,
    );
  }

  if (path === "/v1/install" && method === "POST") {
    await enforceInstallRateLimit(env, request);
    const registrationKey = env.INSTALL_REGISTRATION_KEY ?? "";
    if (registrationKey) {
      const provided = request.headers.get("x-install-key") ?? "";
      if (!constantTimeStringEquals(provided, registrationKey)) {
        throw new ApiError(401, "unauthorized", "Header x-install-key tidak valid");
      }
    }
    const body = await readJson<{ installId?: string }>(request, 4096);
    const installId = requireString(body.installId, "installId", 64);
    const issued = await issueInstallToken(env, installId);
    return jsonResponse(
      {
        token: issued.token,
        expiresAt: issued.expiresAt,
        mode: isMockMode(env) ? "mock" : "live",
        limits: {
          ratePerMinute: num(env.RATE_LIMIT_PER_MIN, 30),
          dailyQuota: num(env.DAILY_QUOTA, 20),
          maxUploadBytes,
        },
      },
      200,
      requestId,
    );
  }

  // Unduhan artefak: tanda tangan HMAC berumur pendek adalah autentikasinya, bukan token instal.
  if (path.startsWith("/v1/download/") && method === "GET") {
    const objectKey = decodeURIComponent(path.slice("/v1/download/".length));
    await verifyDownload(env, objectKey, url.searchParams.get("exp"), url.searchParams.get("sig"));
    const object = await env.ARTIFACTS.get(objectKey);
    if (!object) throw new ApiError(404, "not_found", "Artefak tidak ditemukan atau sudah dihapus");
    const headers = new Headers();
    headers.set("content-type", object.httpMetadata?.contentType ?? "application/octet-stream");
    headers.set("cache-control", "no-store");
    headers.set("x-request-id", requestId);
    return new Response(object.body, { status: 200, headers });
  }

  const auth = await requireInstallToken(request, env);
  await enforceRateLimit(env, auth.installId);

  // Idempotensi POST (Fase 13, C-16): replay SEBELUM handler mana pun,
  // jadi sebelum enforceQuota — retry klien tidak pernah memotong kuota
  // dua kali. Rate limit di atas tetap berlaku untuk replay.
  const replay = await lookupIdempotentReplay(env, auth.installId, request, requestId);
  if (replay) return replay;

  if (path === "/v1/quota" && method === "GET") {
    return jsonResponse(await quotaStatus(env, auth.installId), 200, requestId);
  }

  if (path === "/v1/text-to-speech" && method === "POST") {
    const body = await readJson<{ text?: string; voice?: number; language?: string }>(request, 65536);
    const text = requireString(body.text, "text", 4000);
    const voice = Math.min(5, Math.max(1, Math.round(Number(body.voice ?? 1)) || 1));
    // Fase 13: provider dicek SEBELUM kuota — 501 tidak memotong kuota.
    const provider = resolveProvider(env, "tts");
    if (!provider.tts) throw new ApiError(501, "provider_not_configured", "Provider TTS tidak tersedia");
    const quota = await enforceQuota(env, auth.installId, QUOTA_COST.tts);
    const result = await provider.tts({ text, voice, language: body.language });
    const response = binaryResponse(result.bytes, result.mime, requestId);
    Object.entries(mockHeaders(provider.mock)).forEach(([k, v]) => response.headers.set(k, v));
    response.headers.set("x-quota-remaining", String(Math.max(0, quota.limit - quota.used)));
    return response;
  }

  if (path === "/v1/image-generate" && method === "POST") {
    const body = await readJson<{ prompt?: string; size?: string }>(request, 65536);
    const prompt = requireString(body.prompt, "prompt", 2000);
    const size = (body.size ?? "1024x1024").replace("×", "x");
    if (!/^\d{2,4}x\d{2,4}$/.test(size)) {
      throw new ApiError(400, "bad_request", "size harus dalam bentuk LEBARxTINGGI, mis. 1024x1024");
    }
    // Fase 13: provider dicek SEBELUM kuota — 501 tidak memotong kuota.
    const provider = resolveProvider(env, "imageGenerate");
    if (!provider.imageGenerate) throw new ApiError(501, "provider_not_configured", "Provider gambar tidak tersedia");
    const quota = await enforceQuota(env, auth.installId, QUOTA_COST.imageGenerate);
    const result = await provider.imageGenerate({ prompt, size });
    const response = binaryResponse(result.bytes, result.mime, requestId);
    Object.entries(mockHeaders(provider.mock)).forEach(([k, v]) => response.headers.set(k, v));
    response.headers.set("x-quota-remaining", String(Math.max(0, quota.limit - quota.used)));
    return response;
  }

  if (path.startsWith("/v1/image-edit/") && method === "POST") {
    const op = path.slice("/v1/image-edit/".length);
    if (!/^[a-z0-9-]{2,32}$/.test(op)) {
      throw new ApiError(400, "bad_request", "Operasi edit tidak valid");
    }
    const form = await readUploadForm(request, maxUploadBytes);
    const image = optionalFile(form, "image");
    const params: Record<string, string> = { prompt: optionalString(form, "prompt") };
    // Fase 13: provider dicek SEBELUM kuota — 501 tidak memotong kuota.
    const provider = resolveProvider(env, "imageEdit");
    if (!provider.imageEdit) throw new ApiError(501, "provider_not_configured", "Provider edit gambar tidak tersedia");
    const quota = await enforceQuota(env, auth.installId, QUOTA_COST.imageEdit);
    const result = await provider.imageEdit({
      op,
      bytes: await fileBytes(image),
      mime: image.type || "image/png",
      params,
    });
    const response = binaryResponse(result.bytes, result.mime, requestId);
    Object.entries(mockHeaders(provider.mock)).forEach(([k, v]) => response.headers.set(k, v));
    response.headers.set("x-quota-remaining", String(Math.max(0, quota.limit - quota.used)));
    return response;
  }

  if (path === "/v1/image-analyze" && method === "POST") {
    const form = await readUploadForm(request, maxUploadBytes);
    const image = optionalFile(form, "image");
    const question = requireString(optionalString(form, "question"), "question", 1000);
    // Fase 13: provider dicek SEBELUM kuota — 501 tidak memotong kuota.
    const provider = resolveProvider(env, "imageAnalyze");
    if (!provider.imageAnalyze) throw new ApiError(501, "provider_not_configured", "Provider vision tidak tersedia");
    const quota = await enforceQuota(env, auth.installId, QUOTA_COST.imageAnalyze);
    const result = await provider.imageAnalyze({
      bytes: await fileBytes(image),
      mime: image.type || "image/png",
      question,
    });
    return jsonResponse(
      {
        text: result.text,
        mock: provider.mock || result.mock === true,
        quotaRemaining: Math.max(0, quota.limit - quota.used),
      },
      200,
      requestId,
    );
  }

  if (path === "/v1/speech-to-text" && method === "POST") {
    const form = await readUploadForm(request, maxUploadBytes);
    const audio = optionalFile(form, "audio");
    const language = optionalString(form, "language");
    // Fase 13: provider dicek SEBELUM kuota — 501 tidak memotong kuota.
    const provider = resolveProvider(env, "speechToText");
    if (!provider.speechToText) throw new ApiError(501, "provider_not_configured", "Provider STT tidak tersedia");
    const quota = await enforceQuota(env, auth.installId, QUOTA_COST.speechToText);
    const result = await provider.speechToText({
      bytes: await fileBytes(audio),
      mime: audio.type || "audio/wav",
      language: language || undefined,
    });
    return jsonResponse(
      {
        text: result.text,
        mock: provider.mock || result.mock === true,
        quotaRemaining: Math.max(0, quota.limit - quota.used),
      },
      200,
      requestId,
    );
  }

  if (path === "/v1/chat" && method === "POST") {
    const body = await readJson<{ messages?: unknown; maxTokens?: number; temperature?: number }>(request, 65536);
    const messages = Array.isArray(body.messages) ? body.messages : [];
    if (messages.length === 0) {
      throw new ApiError(400, "bad_request", "Field 'messages' wajib berupa array non-kosong");
    }
    const normalized = messages
      .filter((m: any) => m && typeof m.role === "string" && typeof m.content === "string")
      .map((m: any) => ({ role: m.role, content: m.content }));
    if (normalized.length === 0) {
      throw new ApiError(400, "bad_request", "Setidaknya satu pesan dengan role dan content wajib ada");
    }
    // Fase 13: provider dicek SEBELUM kuota — 501 tidak memotong kuota.
    const provider = resolveProvider(env, "chat");
    if (!provider.chat) throw new ApiError(501, "provider_not_configured", "Provider chat tidak tersedia");
    const quota = await enforceQuota(env, auth.installId, QUOTA_COST.chat);
    const result = await provider.chat({
      messages: normalized,
      maxTokens: body.maxTokens,
      temperature: body.temperature,
    });
    return jsonResponse(
      {
        text: result.text,
        mock: provider.mock,
        quotaRemaining: Math.max(0, quota.limit - quota.used),
      },
      200,
      requestId,
    );
  }

  if (path === "/v1/translate" && method === "POST") {
    const body = await readJson<{ text?: string; targetLang?: string; sourceLang?: string }>(request, 65536);
    const text = requireString(body.text, "text", 4000);
    // Fase 13: provider dicek SEBELUM kuota — 501 tidak memotong kuota.
    // resolveTranslateProvider sendiri melempar 501 bila tidak ada provider.
    const provider = resolveTranslateProvider(env);
    if (!provider.translate) throw new ApiError(501, "provider_not_configured", "Provider translate tidak tersedia");
    const quota = await enforceQuota(env, auth.installId, QUOTA_COST.translate);
    const result = await provider.translate({
      text,
      targetLang: body.targetLang ?? "id",
      sourceLang: body.sourceLang,
    });
    return jsonResponse(
      {
        text: result.text,
        sourceLang: result.sourceLang,
        mock: provider.mock,
        quotaRemaining: Math.max(0, quota.limit - quota.used),
      },
      200,
      requestId,
    );
  }

  if (path === "/v1/geocode" && method === "GET") {
    const query = (url.searchParams.get("q") ?? "").trim();
    if (!query) {
      throw new ApiError(400, "bad_request", "Parameter 'q' (nama tempat) wajib diisi");
    }
    const language = url.searchParams.get("lang") ?? "id";
    const quota = await enforceQuota(env, auth.installId, QUOTA_COST.geocode);
    const place = await geocodePlace(env, query, language);
    return jsonResponse(
      {
        name: place.name,
        label: place.label,
        latitude: place.latitude,
        longitude: place.longitude,
        country: place.country,
        admin1: place.admin1,
        timezone: place.timezone,
        mock: place.mock === true,
        attribution: "Open-Meteo Geocoding (CC BY 4.0)",
        quotaRemaining: Math.max(0, quota.limit - quota.used),
      },
      200,
      requestId,
    );
  }

  if (path === "/v1/rates" && method === "GET") {
    const base = (url.searchParams.get("base") ?? "IDR").trim();
    const symbolsRaw = (url.searchParams.get("symbols") ?? "").trim();
    if (!symbolsRaw) {
      throw new ApiError(400, "bad_request", "Parameter 'symbols' wajib diisi (mis. USD,EUR)");
    }
    const symbols = symbolsRaw.split(",").map((code) => code.trim()).filter(Boolean);
    const quota = await enforceQuota(env, auth.installId, QUOTA_COST.rates);
    const result = await exchangeRates(env, base, symbols);
    return jsonResponse(
      {
        base: result.base,
        date: result.date,
        rates: result.rates,
        source: result.source,
        mock: result.mock === true,
        attribution: "Frankfurter — kurs referensi bank sentral",
        quotaRemaining: Math.max(0, quota.limit - quota.used),
      },
      200,
      requestId,
    );
  }

  if (path === "/v1/dictionary" && method === "GET") {
    const word = (url.searchParams.get("word") ?? "").trim();
    if (!word) {
      throw new ApiError(400, "bad_request", "Parameter 'word' wajib diisi");
    }
    const language = url.searchParams.get("lang") ?? "en";
    const quota = await enforceQuota(env, auth.installId, QUOTA_COST.dictionary);
    const result = await lookupWord(env, word, language);
    return jsonResponse(
      {
        word: result.word,
        phonetic: result.phonetic,
        audioUrl: result.audioUrl,
        meanings: result.meanings,
        source: result.source,
        totalDefinitions: result.totalDefinitions,
        truncated: result.truncated,
        mock: result.mock === true,
        attribution: result.source,
        quotaRemaining: Math.max(0, quota.limit - quota.used),
      },
      200,
      requestId,
    );
  }

  // G2-F (S-8, A-11): cek tata bahasa via LanguageTool (tier gratis, tanpa
  // API key). Validasi dilakukan SEBELUM kuota — 400 tidak memotong kuota
  // (pola yang sama dengan translate Fase 13: provider dicek sebelum kuota).
  if (path === "/v1/grammar-check" && method === "POST") {
    const body = await readJson<{ text?: string; language?: string }>(request, 131072);
    const text = requireString(body.text, "text", GRAMMAR_MAX_TEXT_CHARS);
    const language = (body.language ?? "en-US").trim() || "en-US";
    if (!(SUPPORTED_GRAMMAR_LANGUAGES as readonly string[]).includes(language)) {
      throw new ApiError(
        400,
        "bad_request",
        `Bahasa '${language}' tidak didukung LanguageTool (Bahasa Indonesia belum didukung provider)`,
      );
    }
    const quota = await enforceQuota(env, auth.installId, QUOTA_COST.grammar);
    const result = await checkGrammar(env, text, language);
    return jsonResponse(
      {
        language: result.language,
        detectedLanguage: result.detectedLanguage,
        matches: result.matches,
        totalMatches: result.totalMatches,
        truncated: result.truncated,
        mock: result.mock === true,
        quotaRemaining: Math.max(0, quota.limit - quota.used),
      },
      200,
      requestId,
    );
  }

  // G2-G (S-9, A-10): cari metadata musik via iTunes Search API (tanpa
  // kunci). Validasi dilakukan SEBELUM kuota — 400 tidak memotong kuota
  // (pola yang sama dengan grammar-check G2-F). MusicBrainz DITOLAK
  // (Web Service-nya gratis hanya non-komersial; K1 = komersial).
  if (path === "/v1/music-search" && method === "POST") {
    const body = await readJson<{ term?: string; country?: string; limit?: number }>(request, 131072);
    const term = requireString(body.term, "term", MUSIC_MAX_TERM_CHARS);
    const country = (body.country ?? "US").trim().toUpperCase() || "US";
    if (!(MUSIC_SUPPORTED_COUNTRIES as readonly string[]).includes(country)) {
      throw new ApiError(400, "bad_request", `Toko iTunes '${country}' tidak didukung`);
    }
    const limit = body.limit ?? MUSIC_DEFAULT_LIMIT;
    if (!Number.isInteger(limit) || limit < 1 || limit > MUSIC_MAX_LIMIT) {
      throw new ApiError(400, "bad_request", `limit harus 1..${MUSIC_MAX_LIMIT}`);
    }
    const quota = await enforceQuota(env, auth.installId, QUOTA_COST.music);
    const result = await searchMusic(env, term, country, limit);
    return jsonResponse(
      {
        term: result.term,
        country: result.country,
        tracks: result.tracks,
        totalResults: result.totalResults,
        truncated: result.truncated,
        mock: result.mock === true,
        quotaRemaining: Math.max(0, quota.limit - quota.used),
      },
      200,
      requestId,
    );
  }

  // G2-H (S-10, A-15): data negara via World Bank API (tanpa kunci,
  // CC BY 4.0 — pemakaian komersial diizinkan dengan atribusi; REST
  // Countries DITOLAK karena v5 butuh kunci). Validasi dilakukan SEBELUM
  // kuota — 400/404 tidak memotong kuota (pola yang sama dengan
  // music-search G2-G).
  if (path === "/v1/country-data" && method === "POST") {
    const body = await readJson<{ country?: string; indicators?: string[] }>(request, 131072);
    const country = validateCountryCode(body.country ?? "");
    const indicators = validateIndicators(body.indicators);
    const quota = await enforceQuota(env, auth.installId, QUOTA_COST.country);
    const result = await fetchCountryData(env, country, indicators);
    return jsonResponse(
      {
        country: result.country,
        indicators: result.indicators,
        mock: result.mock === true,
        quotaRemaining: Math.max(0, quota.limit - quota.used),
      },
      200,
      requestId,
    );
  }

  // G3-B (LP-08, A-13): frame radar RainViewer (tanpa kunci; gratis
  // personal/komunitas kecil, atribusi wajib — lihat providers/radar.ts).
  // Tanpa parameter; kuota 1; mock mode mengembalikan frame mock.
  if (path === "/v1/radar-frames" && method === "POST") {
    const quota = await enforceQuota(env, auth.installId, QUOTA_COST.radar);
    const result = await fetchRadarFrames(env);
    return jsonResponse(
      {
        host: result.host,
        generated: result.generated,
        past: result.past,
        nowcast: result.nowcast,
        mock: result.mock === true,
        quotaRemaining: Math.max(0, quota.limit - quota.used),
      },
      200,
      requestId,
    );
  }

  // G3-B (LP-09, A-12): state pesawat OpenSky dalam bbox (SELALU pakai
  // bbox — tanpa itu respons global + 4 kredit; lihat providers/flights.ts).
  // Validasi dilakukan SEBELUM kuota — 400 tidak memotong kuota (pola G2-H).
  if (path === "/v1/flight-states" && method === "POST") {
    const body = await readJson<{ lamin?: number; lomin?: number; lamax?: number; lomax?: number }>(
      request,
      131072,
    );
    const bbox = validateBbox(body);
    const quota = await enforceQuota(env, auth.installId, QUOTA_COST.flights);
    const result = await fetchFlightStates(env, bbox);
    return jsonResponse(
      {
        states: result.states,
        serverTime: result.serverTime,
        mock: result.mock === true,
        quotaRemaining: Math.max(0, quota.limit - quota.used),
      },
      200,
      requestId,
    );
  }

  if (path === "/v1/weather" && method === "GET") {
    const latStr = url.searchParams.get("lat");
    const lonStr = url.searchParams.get("lon");
    const placeQuery = (url.searchParams.get("q") ?? "").trim();

    let latitude: number;
    let longitude: number;
    let locationLabel = "";

    if (placeQuery) {
      // Geocoding di dalam /v1/weather tidak menagih kuota terpisah: satu permintaan = satu kredit.
      const place = await geocodePlace(env, placeQuery, url.searchParams.get("lang") ?? "id");
      latitude = place.latitude;
      longitude = place.longitude;
      locationLabel = place.label;
    } else {
      if (!latStr || !lonStr) {
        throw new ApiError(400, "bad_request", "Isi 'q' (nama tempat) atau 'lat'+'lon'");
      }
      latitude = Number(latStr);
      longitude = Number(lonStr);
      if (!Number.isFinite(latitude) || !Number.isFinite(longitude)) {
        throw new ApiError(400, "bad_request", "Parameter 'lat' dan 'lon' harus berupa angka");
      }
    }

    // Fase 13: provider dicek SEBELUM kuota — 501 tidak memotong kuota.
    const provider = resolveWeatherProvider(env);
    if (!provider.weather) throw new ApiError(501, "provider_not_configured", "Provider weather tidak tersedia");
    const quota = await enforceQuota(env, auth.installId, QUOTA_COST.weather);
    const result = await provider.weather({ latitude, longitude });
    return jsonResponse(
      {
        temperature: result.temperature,
        condition: result.condition,
        location: locationLabel || result.location,
        mock: provider.mock,
        attribution: "Open-Meteo (CC BY 4.0)",
        quotaRemaining: Math.max(0, quota.limit - quota.used),
      },
      200,
      requestId,
    );
  }

  if (path === "/v1/video-generate" && method === "POST") {
    const body = await readJson<{ prompt?: string; durationSec?: number; aspect?: string }>(request, 8192);
    const prompt = requireString(body.prompt, "prompt", 1000);
    const durationSec = Math.min(10, Math.max(1, Math.round(Number(body.durationSec ?? 4)) || 4));
    const aspect = ["16:9", "9:16", "1:1"].includes(String(body.aspect)) ? String(body.aspect) : "16:9";
    // Fase 13: resolveProvider("video") melempar 501 bila tidak ada provider
    // — dicek SEBELUM kuota supaya 501 tidak memotong 5 kuota.
    resolveProvider(env, "video");
    await enforceQuota(env, auth.installId, QUOTA_COST.video);
    const job = await createVideoJob(env, auth.installId, { prompt, durationSec, aspect });
    return jsonResponse(
      {
        jobId: job.id,
        status: job.status,
        mock: job.mock,
        statusUrl: `/v1/jobs/${job.id}`,
        pollAfterSec: 5,
      },
      202,
      requestId,
    );
  }

  if (path.startsWith("/v1/jobs/") && method === "GET") {
    const id = path.slice("/v1/jobs/".length);
    if (!/^[0-9a-fA-F-]{8,64}$/.test(id)) {
      throw new ApiError(400, "bad_request", "Format job id tidak valid");
    }
    const job = await refreshJob(env, id, auth.installId);
    let downloadUrl: string | undefined;
    let expiresAt: number | undefined;
    if (job.status === "done" && job.objectKey) {
      const signed = await signDownload(env, job.objectKey, 600);
      downloadUrl = signed.path;
      expiresAt = signed.expiresAt;
    }
    return jsonResponse(
      {
        jobId: job.id,
        status: job.status,
        progress: job.progress,
        mock: job.mock,
        mime: job.mime,
        bytes: job.bytes,
        downloadUrl,
        downloadExpiresAt: expiresAt,
        error: job.error,
      },
      200,
      requestId,
    );
  }

  throw new ApiError(404, "not_found", `Endpoint tidak dikenal: ${method} ${path}`);
}
