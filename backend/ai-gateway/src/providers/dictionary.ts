/**
 * Adapter kamus (Free Dictionary API / dictionaryapi.dev) — kontrak v2 (C-09).
 *
 * Endpoint: GET {baseUrl}/api/v2/entries/{lang}/{word}
 * Tanpa API key. Data berasal dari Wiktionary sehingga atribusi CC BY-SA wajib ditampilkan.
 * Layanan ini komunitas tanpa SLA (uptime 30 hari terakhir ±98%), jadi hasil di-cache 7 hari
 * dan kegagalannya harus ditampilkan sebagai kegagalan, bukan definisi kosong.
 *
 * v2 (F-10, breaking yang disengaja, rilis bersamaan gateway + APK — gate G-4):
 * definisi membawa contoh, makna membawa sinonim/antonim, hasil membawa URL audio
 * pengucapan + penanda pemotongan. Kunci cache berversi (`dict:v2:…`) agar entri
 * v1 tidak terbaca sebagai v2.
 */

import type { Env } from "../config";
import { isMockMode } from "../config";
import { ApiError } from "../errors";

export interface DictionaryDefinition {
  definition: string;
  example?: string;
}

export interface DictionaryMeaning {
  partOfSpeech: string;
  definitions: DictionaryDefinition[];
  synonyms: string[];
  antonyms: string[];
}

export interface DictionaryResult {
  word: string;
  phonetic?: string;
  audioUrl?: string;
  meanings: DictionaryMeaning[];
  source: string;
  totalDefinitions: number;
  truncated: boolean;
  mock?: boolean;
}

const CACHE_TTL_SEC = 7 * 24 * 3600;
const USER_AGENT = "HariMu-Android/1.0 (+https://github.com/Cukurikik/HariMu)";
const SUPPORTED_LANGUAGES = ["en", "hi", "es", "fr", "ja", "ru", "de", "it", "ko", "pt", "ar", "tr"];

function baseUrl(env: Env): string {
  return (env.DICTIONARY_BASE_URL ?? "https://api.dictionaryapi.dev").replace(/\/$/, "");
}

export async function lookupWord(
  env: Env,
  word: string,
  language = "en",
): Promise<DictionaryResult> {
  const q = word.trim();
  if (!q) throw new ApiError(400, "bad_request", "Kata tidak boleh kosong");
  if (q.length > 60) throw new ApiError(400, "bad_request", "Kata terlalu panjang (maks 60)");
  const lang = SUPPORTED_LANGUAGES.includes(language) ? language : "en";

  if (isMockMode(env)) {
    return {
      word: q,
      phonetic: "/mɒk/",
      meanings: [
        {
          partOfSpeech: "noun",
          definitions: [{ definition: "[MOCK] Definisi contoh, bukan data Wiktionary sungguhan." }],
          synonyms: ["contoh"],
          antonyms: [],
        },
      ],
      source: "MOCK, bukan data kamus nyata",
      totalDefinitions: 1,
      truncated: false,
      mock: true,
    };
  }

  const cacheKey = `dict:v2:${lang}:${q.toLowerCase().slice(0, 60)}`;
  const cached = await env.JOBS.get(cacheKey);
  if (cached) {
    try {
      return JSON.parse(cached) as DictionaryResult;
    } catch {
      // entri rusak: ambil ulang dari provider
    }
  }

  const url = `${baseUrl(env)}/api/v2/entries/${lang}/${encodeURIComponent(q)}`;
  let response: Response;
  try {
    response = await fetch(url, { headers: { "user-agent": USER_AGENT } });
  } catch (cause) {
    throw new ApiError(502, "provider_error", "Layanan kamus tidak dapat dihubungi", {
      retryable: true,
      details: { cause: cause instanceof Error ? cause.message : String(cause) },
    });
  }

  if (response.status === 404) {
    throw new ApiError(404, "not_found", `Kata '${q}' tidak ditemukan di kamus ${lang}`);
  }
  if (!response.ok) {
    throw new ApiError(502, "provider_error", `Layanan kamus menolak permintaan (${response.status})`, {
      retryable: response.status >= 500 || response.status === 429,
      details: { status: response.status },
    });
  }

  let data: any;
  try {
    data = await response.json();
  } catch (cause) {
    throw new ApiError(502, "provider_error", "Layanan kamus mengembalikan respons tidak valid", {
      retryable: true,
      details: { cause: cause instanceof Error ? cause.message : String(cause) },
    });
  }

  const entry = Array.isArray(data) ? data[0] : undefined;
  if (!entry) {
    throw new ApiError(404, "not_found", `Kata '${q}' tidak ditemukan`);
  }

  // v2: definisi membawa contoh + sinonim/antonim (maks 3 definisi per makna,
  // maks 4 makna, maks 10 sinonim/antonim per makna — A5-B05 diperbaiki di sini,
  // bukan di UI). `totalDefinitions`/`truncated` memberi tahu klien bila ada
  // definisi yang dipotong.
  const totalDefinitions = (Array.isArray(entry.meanings) ? entry.meanings : []).reduce(
    (sum: number, meaning: any) =>
      sum + (Array.isArray(meaning?.definitions) ? meaning.definitions.length : 0),
    0,
  );
  const meanings: DictionaryMeaning[] = (Array.isArray(entry.meanings) ? entry.meanings : [])
    .map((meaning: any) => ({
      partOfSpeech: typeof meaning?.partOfSpeech === "string" ? meaning.partOfSpeech : "",
      definitions: (Array.isArray(meaning?.definitions) ? meaning.definitions : [])
        .map((definition: any) => ({
          definition: typeof definition?.definition === "string" ? definition.definition.trim() : "",
          example:
            typeof definition?.example === "string" && definition.example.trim().length > 0
              ? definition.example.trim()
              : undefined,
        }))
        .filter((definition: DictionaryDefinition) => definition.definition.length > 0)
        .slice(0, 3),
      synonyms: (Array.isArray(meaning?.synonyms) ? meaning.synonyms : [])
        .filter((item: any) => typeof item === "string" && item.trim().length > 0)
        .slice(0, 10),
      antonyms: (Array.isArray(meaning?.antonyms) ? meaning.antonyms : [])
        .filter((item: any) => typeof item === "string" && item.trim().length > 0)
        .slice(0, 10),
    }))
    .filter((meaning: DictionaryMeaning) => meaning.definitions.length > 0)
    .slice(0, 4);

  if (meanings.length === 0) {
    throw new ApiError(404, "not_found", `Kata '${q}' tidak punya definisi yang bisa ditampilkan`);
  }

  const phonetic =
    typeof entry.phonetic === "string"
      ? entry.phonetic
      : (Array.isArray(entry.phonetics) ? entry.phonetics : []).find(
          (item: any) => typeof item?.text === "string" && item.text.trim().length > 0,
        )?.text;

  const audioUrl = (Array.isArray(entry.phonetics) ? entry.phonetics : []).find(
    (item: any) => typeof item?.audio === "string" && item.audio.trim().length > 0,
  )?.audio;

  const shownDefinitions = meanings.reduce((sum, meaning) => sum + meaning.definitions.length, 0);
  const result: DictionaryResult = {
    word: typeof entry.word === "string" ? entry.word : q,
    phonetic: typeof phonetic === "string" ? phonetic : undefined,
    audioUrl: typeof audioUrl === "string" ? audioUrl : undefined,
    meanings,
    source: "Free Dictionary API (data Wiktionary, CC BY-SA)",
    totalDefinitions,
    truncated: totalDefinitions > shownDefinitions,
  };
  await env.JOBS.put(cacheKey, JSON.stringify(result), { expirationTtl: CACHE_TTL_SEC });
  return result;
}
