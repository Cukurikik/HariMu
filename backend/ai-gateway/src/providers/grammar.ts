/**
 * Adapter cek tata bahasa (LanguageTool `/v2/check`) — G2-F (S-8, A-11).
 *
 * Endpoint: POST `{baseUrl}/v2/check` (form-urlencoded: `text`, `language`).
 * Tanpa API key (tier gratis). Base URL dapat dialihkan lewat env
 * `GRAMMAR_BASE_URL` (mis. ke LanguageTool self-host di masa depan) tanpa
 * mengubah APK — pola yang sama dengan `DICTIONARY_BASE_URL`.
 *
 * Bukti live (G2-F, 2026-12-05, uji POST diizinkan K3):
 * - GET `/v2/languages` → 200, 3.425 B, 62 bahasa — IDENTIK dengan fixture
 *   Fase 2 (`_work/02-raw/P02-languagetool.body`).
 * - POST `/v2/check` en-US "This are a test. I has a book, and their is many
 *   mistake." → 200, 5 match (THIS_NNS, PLURAL_VERB_AFTER_THIS, BASE_FORM,
 *   THEIR_IS, MANY_NN) dengan rule id + pesan + konteks + saran pengganti.
 * - POST `/v2/check` language=`id` → **400** "'id' is not a language code
 *   known to LanguageTool" — **Bahasa Indonesia TIDAK didukung** tier gratis
 *   (tidak ada `id` di daftar 62 bahasa, live maupun fixture Fase 2).
 * - POST `/v2/check` language=`auto` pada teks Indonesia → 200 tetapi
 *   terdeteksi sebagai Esperanto (confidence 0,99) dengan 10 match palsu —
 *   auto-detect TIDAK BOLEH jadi default; default aplikasi adalah `en-US`
 *   eksplisit, `auto` hanya pilihan sadar di dropdown.
 * - POST teks 20.001 karakter → **413** "exceeds the limit of 20000
 *   characters" — batas per request 20.000 karakter; teks lebih panjang
 *   dipecah di sisi klien (chunking per kalimat).
 * - Batas gratis (dokumentasi LanguageTool + aturan throttle klien yang
 *   sudah ada di `NetworkPolicy`): 20 req/menit, 75.000 karakter/menit,
 *   20.000 karakter/request. Apakah 20 req/menit itu per-IP atau global
 *   TIDAK dapat diverifikasi dari satu VM — bila per-IP, panggilan langsung
 *   memberi tiap perangkat kuota sendiri; lewat gateway kuota dipakai
 *   bersama dan upstream 429 diteruskan apa adanya (retryable).
 */
import type { Env } from "../config";
import { isMockMode } from "../config";
import { ApiError } from "../errors";

export interface GrammarMatch {
  ruleId: string;
  message: string;
  shortMessage?: string;
  replacements: string[];
  offset: number;
  length: number;
  context: string;
  contextOffset: number;
  sentence?: string;
}

export interface GrammarLanguage {
  name: string;
  code: string;
  confidence?: number;
}

export interface GrammarCheckResult {
  language: GrammarLanguage;
  detectedLanguage?: GrammarLanguage;
  matches: GrammarMatch[];
  totalMatches: number;
  truncated: boolean;
  mock?: boolean;
}

/** Batas karakter per request (diverifikasi live: 20.001 karakter → 413). */
export const GRAMMAR_MAX_TEXT_CHARS = 20000;

/** Maks match yang dikembalikan per respons (sisanya ditandai terpotong). */
const MAX_MATCHES = 100;

const USER_AGENT = "HariMu-Android/1.0 (+https://github.com/Cukurikik/HariMu)";

/**
 * Bahasa yang ditawarkan aplikasi (kurasi dari 62 bahasa yang didukung
 * LanguageTool — diverifikasi dari `/v2/languages` live). `auto` = deteksi
 * otomatis; `id` SENGAJA tidak ada — provider menolaknya dengan 400.
 */
export const SUPPORTED_GRAMMAR_LANGUAGES = [
  "auto",
  "en-US",
  "en-GB",
  "de-DE",
  "fr-FR",
  "es-ES",
  "pt-BR",
  "nl-NL",
  "it-IT",
  "ja-JP",
  "zh-CN",
  "ru-RU",
  "ar",
] as const;

const LANGUAGE_NAMES: Record<string, string> = {
  auto: "Deteksi otomatis",
  "en-US": "English (US)",
  "en-GB": "English (GB)",
  "de-DE": "German",
  "fr-FR": "French",
  "es-ES": "Spanish",
  "pt-BR": "Portuguese (Brazil)",
  "nl-NL": "Dutch",
  "it-IT": "Italian",
  "ja-JP": "Japanese",
  "zh-CN": "Chinese",
  "ru-RU": "Russian",
  ar: "Arabic",
};

function baseUrl(env: Env): string {
  return (env.GRAMMAR_BASE_URL ?? "https://api.languagetool.org").replace(/\/$/, "");
}

export async function checkGrammar(
  env: Env,
  text: string,
  language = "en-US",
): Promise<GrammarCheckResult> {
  const q = text.trim();
  if (!q) throw new ApiError(400, "bad_request", "Teks tidak boleh kosong");
  if (q.length > GRAMMAR_MAX_TEXT_CHARS) {
    throw new ApiError(
      413,
      "payload_too_large",
      `Teks melebihi ${GRAMMAR_MAX_TEXT_CHARS} karakter (bagi menjadi bagian lebih pendek)`,
      { details: { maxChars: GRAMMAR_MAX_TEXT_CHARS } },
    );
  }
  if (!(SUPPORTED_GRAMMAR_LANGUAGES as readonly string[]).includes(language)) {
    throw new ApiError(
      400,
      "bad_request",
      `Bahasa '${language}' tidak didukung LanguageTool (Bahasa Indonesia belum didukung provider)`,
    );
  }

  if (isMockMode(env)) {
    return mockCheck(q, language);
  }

  const form = new URLSearchParams({ text: q, language });
  let response: Response;
  try {
    response = await fetch(`${baseUrl(env)}/v2/check`, {
      method: "POST",
      headers: {
        "content-type": "application/x-www-form-urlencoded",
        "user-agent": USER_AGENT,
        accept: "application/json",
      },
      body: form.toString(),
    });
  } catch (cause) {
    throw new ApiError(502, "provider_error", "Layanan tata bahasa tidak dapat dihubungi", {
      retryable: true,
      details: { cause: cause instanceof Error ? cause.message : String(cause) },
    });
  }

  if (response.status === 400) {
    throw new ApiError(
      400,
      "bad_request",
      `Bahasa '${language}' tidak didukung LanguageTool`,
      { details: { status: 400 } },
    );
  }
  if (response.status === 413) {
    throw new ApiError(
      413,
      "payload_too_large",
      `Teks melebihi ${GRAMMAR_MAX_TEXT_CHARS} karakter`,
      { details: { maxChars: GRAMMAR_MAX_TEXT_CHARS } },
    );
  }
  if (response.status === 429) {
    const retryAfter = Number(response.headers.get("retry-after") ?? "0");
    throw new ApiError(429, "rate_limited", "Batas pemakaian LanguageTool tercapai — coba lagi sebentar lagi", {
      retryable: true,
      retryAfterSec: Number.isFinite(retryAfter) && retryAfter > 0 ? retryAfter : undefined,
      details: { status: 429 },
    });
  }
  if (!response.ok) {
    throw new ApiError(502, "provider_error", `Layanan tata bahasa menolak permintaan (${response.status})`, {
      retryable: response.status >= 500,
      details: { status: response.status },
    });
  }

  let data: any;
  try {
    data = await response.json();
  } catch (cause) {
    throw new ApiError(502, "provider_error", "Layanan tata bahasa mengembalikan respons tidak valid", {
      retryable: true,
      details: { cause: cause instanceof Error ? cause.message : String(cause) },
    });
  }
  return normalize(data);
}

/** Normalisasi respons mentah LanguageTool ke bentuk yang dipakai klien. */
function normalize(data: any): GrammarCheckResult {
  const rawMatches: any[] = Array.isArray(data?.matches) ? data.matches : [];
  const totalMatches = rawMatches.length;
  const matches: GrammarMatch[] = rawMatches.slice(0, MAX_MATCHES).map((m: any) => ({
    ruleId: String(m?.rule?.id ?? ""),
    message: String(m?.message ?? ""),
    shortMessage: typeof m?.shortMessage === "string" && m.shortMessage ? m.shortMessage : undefined,
    replacements: (Array.isArray(m?.replacements) ? m.replacements : [])
      .map((r: any) => String(r?.value ?? ""))
      .filter((v: string) => v.length > 0)
      .slice(0, 3),
    offset: typeof m?.offset === "number" ? m.offset : 0,
    length: typeof m?.length === "number" ? m.length : 0,
    context: String(m?.context?.text ?? ""),
    contextOffset: typeof m?.context?.offset === "number" ? m.context.offset : 0,
    sentence: typeof m?.sentence === "string" && m.sentence ? m.sentence : undefined,
  }));
  const language: GrammarLanguage = {
    name: String(data?.language?.name ?? ""),
    code: String(data?.language?.code ?? ""),
  };
  const detected = data?.language?.detectedLanguage;
  const detectedLanguage: GrammarLanguage | undefined =
    detected && typeof detected.name === "string" && typeof detected.code === "string"
      ? {
          name: detected.name,
          code: detected.code,
          confidence: typeof detected.confidence === "number" ? detected.confidence : undefined,
        }
      : undefined;
  return { language, detectedLanguage, matches, totalMatches, truncated: totalMatches > matches.length };
}

/**
 * Mock deterministik (mode mock): tanpa "teh" → nol match; dengan kata "teh"
 * → satu match mock yang jelas berlabel [MOCK] (pola yang sama dengan mock
 * kamus "[MOCK] Definisi contoh"). Memberi test gateway sesuatu yang nyata
 * untuk di-assert tanpa memanggil provider.
 */
function mockCheck(text: string, language: string): GrammarCheckResult {
  const languageName = LANGUAGE_NAMES[language] ?? language;
  const found = /\bteh\b/i.exec(text);
  const matches: GrammarMatch[] = found
    ? [
        {
          ruleId: "MOCK_TEH",
          message: "[MOCK] Did you mean \u201cthe\u201d? (bukan pemeriksaan sungguhan)",
          shortMessage: "[MOCK] Did you mean \u201cthe\u201d?",
          replacements: ["the"],
          offset: found.index,
          length: 3,
          context: text.slice(Math.max(0, found.index - 10), found.index + 13),
          contextOffset: Math.max(0, found.index - 10),
          sentence: text,
        },
      ]
    : [];
  return {
    language: { name: languageName, code: language },
    matches,
    totalMatches: matches.length,
    truncated: false,
    mock: true,
  };
}
