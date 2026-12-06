/**
 * Adapter radar cuaca (RainViewer) — G3-B (LP-08, A-13).
 *
 * Endpoint: GET `{baseUrl}/public/weather-maps.json` (daftar frame radar
 * + satelit). Tanpa API key, tanpa signup. Base URL dapat dialihkan lewat
 * env `RAINVIEWER_BASE_URL` tanpa mengubah APK — pola yang sama dengan
 * `WORLDBANK_BASE_URL` / `GRAMMAR_BASE_URL` / `ITUNES_BASE_URL`.
 *
 * PUTUSAN LISENSI + SYARAT (G3-B, diverifikasi dari sumber resmi
 * 2026-12-07):
 * - RainViewer gratis untuk penggunaan personal, edukasi, dan komunitas
 *   kecil; BUKAN untuk komersial bervolume tinggi; tanpa SLA. Atribusi
 *   wajib: "Weather data by RainViewer" + tautan ke rainviewer.com —
 *   ditampilkan di layar peta (footer) setiap kali layer radar aktif.
 * - K1 sudah diputuskan owner (2026-12-01): HariMu komersial. Pada skala
 *   HariMu saat ini (aplikasi personal, volume rendah) pemakaian gratis
 *   ini masih wajar, tetapi risiko TERCATAT: bila distribusi membesar
 *   sampai volume komersial, RainViewer bisa meminta kesepakatan
 *   komersial — lihat DECISIONS 63. Risiko yang sama dicatat untuk
 *   OpenSky di `flights.ts`.
 * - Cache di sisi klien (repository memegang frame 10 menit; MapLibre
 *   men-cache tile) — sesuai anjuran RainViewer ("cache aggressively").
 *   Gateway TIDAK men-cache (tidak ada binding KV cache umum).
 * - Tile: `{host}{path}/{size}/{z}/{x}/{y}/{color}/{options}.png`
 *   (size 256/512, zoom maks 7, color 2 = Universal Blue,
 *   options `1_1` = smooth + snow) — URL dibangun di klien
 *   (`MapConfig.radarTileUrl`), bukan di gateway.
 *
 * Bukti live (G3-B, 2026-12-07 ~03:39 WIB):
 * - `GET https://api.rainviewer.com/public/weather-maps.json` → 200,
 *   `{"version":"2.0","generated":1796589322,
 *   "host":"https://tilecache.rainviewer.com","radar":{"past":[
 *   13 frame, langkah 10 menit],"nowcast":[]}}`.
 * - Tiga frame mock di bawah memakai `generated` + 3 frame terakhir
 *   verbatim dari respons itu (path `/v2/radar/<epoch>`); nowcast
 *   kosong seperti respons live.
 */
import type { Env } from "../config";
import { isMockMode } from "../config";
import { ApiError } from "../errors";

export interface RadarFrame {
  path: string;
  time: number;
}

export interface RadarFramesResult {
  host: string;
  generated: number;
  past: RadarFrame[];
  nowcast: RadarFrame[];
  mock?: boolean;
}

function baseUrl(env: Env): string {
  return (env.RAINVIEWER_BASE_URL ?? "https://api.rainviewer.com").replace(/\/$/, "");
}

const USER_AGENT = "HariMu-Android/1.0 (+https://github.com/Cukurikik/HariMu)";

export async function fetchRadarFrames(env: Env): Promise<RadarFramesResult> {
  if (isMockMode(env)) {
    return mockRadarFrames();
  }

  const data = await fetchJson(env, `${baseUrl(env)}/public/weather-maps.json`, "daftar frame radar");
  const host = typeof data?.host === "string" ? data.host : "";
  if (!host) {
    throw new ApiError(502, "provider_error", "RainViewer mengembalikan respons tanpa host tile", {
      retryable: true,
    });
  }
  const radar = data?.radar;
  if (!radar || !Array.isArray(radar.past)) {
    throw new ApiError(502, "provider_error", "RainViewer mengembalikan respons tanpa daftar frame radar", {
      retryable: true,
    });
  }
  return {
    host,
    generated: typeof data?.generated === "number" ? data.generated : 0,
    past: toFrames(radar.past),
    nowcast: Array.isArray(radar.nowcast) ? toFrames(radar.nowcast) : [],
  };
}

function toFrames(frames: any[]): RadarFrame[] {
  return frames
    .map((f: any) => ({
      path: typeof f?.path === "string" ? f.path : "",
      time: typeof f?.time === "number" ? f.time : 0,
    }))
    .filter((f) => f.path !== "");
}

async function fetchJson(env: Env, url: string, what: string): Promise<any> {
  let response: Response;
  try {
    response = await fetch(url, {
      method: "GET",
      headers: { "user-agent": USER_AGENT, accept: "application/json" },
    });
  } catch (cause) {
    throw new ApiError(502, "provider_error", `Layanan RainViewer tidak dapat dihubungi (${what})`, {
      retryable: true,
      details: { cause: cause instanceof Error ? cause.message : String(cause) },
    });
  }
  if (response.status === 429) {
    const retryAfter = Number(response.headers.get("retry-after") ?? "0");
    throw new ApiError(429, "rate_limited", "Batas pemakaian RainViewer tercapai — coba lagi sebentar lagi", {
      retryable: true,
      retryAfterSec: Number.isFinite(retryAfter) && retryAfter > 0 ? retryAfter : undefined,
      details: { status: 429 },
    });
  }
  if (!response.ok) {
    throw new ApiError(502, "provider_error", `Layanan RainViewer menolak permintaan (${response.status})`, {
      retryable: response.status >= 500,
      details: { status: response.status },
    });
  }
  try {
    return await response.json();
  } catch (cause) {
    throw new ApiError(502, "provider_error", "RainViewer mengembalikan respons tidak valid", {
      retryable: true,
      details: { cause: cause instanceof Error ? cause.message : String(cause) },
    });
  }
}

/**
 * Mock deterministik (mode mock): `generated` + 3 frame terakhir verbatim
 * dari respons live 2026-12-07 ~03:39 WIB; nowcast kosong seperti live.
 */
function mockRadarFrames(): RadarFramesResult {
  return {
    host: "https://tilecache.rainviewer.com",
    generated: 1796589322,
    past: [
      { path: "/v2/radar/1796587800", time: 1796587800 },
      { path: "/v2/radar/1796588400", time: 1796588400 },
      { path: "/v2/radar/1796589000", time: 1796589000 },
    ],
    nowcast: [],
    mock: true,
  };
}
