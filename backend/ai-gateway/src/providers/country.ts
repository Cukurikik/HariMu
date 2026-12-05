/**
 * Adapter data negara (World Bank API) — G2-H (S-10, A-15).
 *
 * Endpoint: GET `{baseUrl}/country/{code}?format=json` (metadata negara)
 * dan GET `{baseUrl}/country/{code}/indicator/{indicator}?format=json&per_page=5`
 * (deret tahunan, 5 observasi terbaru per indikator).
 * Tanpa API key, tanpa signup. Base URL dapat dialihkan lewat env
 * `WORLDBANK_BASE_URL` tanpa mengubah APK — pola yang sama dengan
 * `GRAMMAR_BASE_URL` / `ITUNES_BASE_URL`.
 *
 * PUTUSAN LISENSI (G2-H, diverifikasi dari sumber resmi 2026-12-06):
 * - World Bank Open Data DILOLOSKAN: halaman resmi Data Access and
 *   Licensing (`datacatalog.worldbank.org/public-licenses`) — "The World
 *   Bank Group makes data publicly available according to open data
 *   standards and licenses datasets under the Creative Commons Attribution
 *   4.0 International license (CC-BY 4.0). ... The Creative Commons
 *   Attribution 4.0 International license allows users to copy, modify and
 *   distribute data in any format for any purpose, including commercial
 *   use." + Summary Terms of Use (`data.worldbank.org/summary-terms-of-use`):
 *   "you are free to copy, distribute, adapt, display or include the data
 *   in other products for commercial or noncommercial purposes at no cost
 *   under a Creative Commons Attribution 4.0 International License" dan
 *   "You may use our application programming interfaces ("APIs") to
 *   facilitate access to the Datasets, whether through a separate Web site
 *   or through another type of software application."
 * - K1 sudah diputuskan owner (2026-12-01): HariMu komersial — CC BY 4.0
 *   mengizinkan pemakaian komersial. Syarat yang dipenuhi tool: atribusi
 *   "Sumber: World Bank, World Development Indicators (CC BY 4.0)" di
 *   setiap hasil + tidak ada klaim dukungan World Bank (no endorsement).
 * - Pengecualian yang dicatat: sebagian kecil dataset pihak ketiga di
 *   katalog Bank Dunia memakai lisensi lain — keenam indikator yang
 *   dipakai tool ini adalah World Development Indicators (dataset Bank
 *   Dunia sendiri, CC BY 4.0); indikator pihak ketiga TIDAK dipakai.
 * - REST Countries DITOLAK sebagai jalur (v1–v4 dimatikan; v5 butuh
 *   kunci — F3-A-15/F3-D-01). Metadata negara (ibu kota, kawasan,
 *   tingkat pendapatan) diambil dari endpoint `/v2/country` Bank Dunia
 *   sendiri, jadi REST Countries tidak diperlukan sama sekali.
 *
 * Bukti live (G2-H, 2026-12-06 — egress langsung VM mati saat itu,
 * fetch peramban ke api.worldbank.org gagal DNS/timeout; bukti diambil
 * dari hasil pencarian yang menampilkan respons mentah api.worldbank.org
 * + verifikasi Fase 3):
 * - `GET /v2/country/ID/indicator/SP.POP.TOTL?format=json&per_page=3`
 *   → 200, baris: {"indicator":{"id":"SP.POP.TOTL","value":"Population,
 *   total"},"country":{"id":"ID","value":"Indonesia"},
 *   "countryiso3code":"IDN","date":"2025","value":285721236,"unit":"",
 *   "obs_status":"","decimal":0} dan {"date":"2024","value":283487931}.
 *   Fixture dua nilai ini dipakai test parser (verbatim).
 * - F3-A-15 (Fase 3): `GET /v2/country/ID?format=json` → 200, data
 *   Indonesia: IDN, ibu kota Jakarta.
 * - Batas gratis (dokumentasi): World Bank API TIDAK mendokumentasikan
 *   batas laju publik; throttle klien `api.worldbank.org` 60/menit
 *   adalah batas sopan sisi klien, bukan batas provider. Per-IP vs
 *   global TIDAK dapat diverifikasi dari satu VM — lewat gateway kuota
 *   dipakai bersama dan upstream 429 diteruskan apa adanya (retryable);
 *   adapter langsung memakai kuota per-perangkat.
 */
import type { Env } from "../config";
import { isMockMode } from "../config";
import { ApiError } from "../errors";

export interface CountryMeta {
  code: string;
  name: string;
  iso3: string;
  region: string;
  incomeLevel: string;
  capital: string;
  longitude: number | null;
  latitude: number | null;
}

export interface IndicatorValue {
  year: number;
  value: number | null;
}

export interface CountryIndicator {
  code: string;
  name: string;
  unit: string;
  values: IndicatorValue[];
}

export interface CountryDataResult {
  country: CountryMeta;
  indicators: CountryIndicator[];
  mock?: boolean;
}

/** Indikator World Development Indicators yang ditawarkan tool (6). */
export const COUNTRY_INDICATORS = [
  "SP.POP.TOTL",
  "NY.GDP.MKTP.CD",
  "NY.GDP.PCAP.CD",
  "SP.DYN.LE00.IN",
  "SP.URB.TOTL.IN.ZS",
  "SL.UEM.TOTL.ZS",
] as const;

/** Nama indikator (bahasa Inggris, sesuai nama resmi WDI di API). */
export const COUNTRY_INDICATOR_NAMES: Record<string, string> = {
  "SP.POP.TOTL": "Population, total",
  "NY.GDP.MKTP.CD": "GDP (current US$)",
  "NY.GDP.PCAP.CD": "GDP per capita (current US$)",
  "SP.DYN.LE00.IN": "Life expectancy at birth, total (years)",
  "SP.URB.TOTL.IN.ZS": "Urban population (% of total population)",
  "SL.UEM.TOTL.ZS": "Unemployment, total (% of total labor force) (modeled ILO estimate)",
};

/** Jumlah observasi terbaru per indikator. */
export const COUNTRY_MAX_YEARS = 5;

const USER_AGENT = "HariMu-Android/1.0 (+https://github.com/Cukurikik/HariMu)";

function baseUrl(env: Env): string {
  return (env.WORLDBANK_BASE_URL ?? "https://api.worldbank.org/v2").replace(/\/$/, "");
}

export function validateCountryCode(country: string): string {
  const code = country.trim().toUpperCase();
  if (!/^[A-Z]{2}$/.test(code)) {
    throw new ApiError(
      400,
      "bad_request",
      "Kode negara harus 2 huruf (ISO 3166-1 alpha-2), contoh: ID",
    );
  }
  return code;
}

export function validateIndicators(indicators: unknown): string[] {
  if (indicators === undefined || indicators === null) return [...COUNTRY_INDICATORS];
  if (!Array.isArray(indicators) || indicators.length === 0 || indicators.length > COUNTRY_INDICATORS.length) {
    throw new ApiError(400, "bad_request", "indicators harus berisi 1..6 kode indikator WDI");
  }
  const codes = indicators.map((c) => String(c).trim().toUpperCase());
  for (const code of codes) {
    if (!(COUNTRY_INDICATORS as readonly string[]).includes(code)) {
      throw new ApiError(400, "bad_request", `Indikator '${code}' tidak didukung`);
    }
  }
  return [...new Set(codes)];
}

export async function fetchCountryData(
  env: Env,
  country: string,
  indicators: string[],
): Promise<CountryDataResult> {
  const code = validateCountryCode(country);
  const codes = validateIndicators(indicators);

  if (isMockMode(env)) {
    return mockCountryData(code, codes);
  }

  const meta = await fetchCountryMeta(env, code);
  const results = await Promise.all(codes.map((c) => fetchIndicator(env, code, c)));
  return { country: meta, indicators: results };
}

async function fetchJson(env: Env, url: string, what: string): Promise<any> {
  let response: Response;
  try {
    response = await fetch(url, {
      method: "GET",
      headers: { "user-agent": USER_AGENT, accept: "application/json" },
    });
  } catch (cause) {
    throw new ApiError(502, "provider_error", `Layanan World Bank tidak dapat dihubungi (${what})`, {
      retryable: true,
      details: { cause: cause instanceof Error ? cause.message : String(cause) },
    });
  }
  if (response.status === 429) {
    const retryAfter = Number(response.headers.get("retry-after") ?? "0");
    throw new ApiError(429, "rate_limited", "Batas pemakaian World Bank API tercapai — coba lagi sebentar lagi", {
      retryable: true,
      retryAfterSec: Number.isFinite(retryAfter) && retryAfter > 0 ? retryAfter : undefined,
      details: { status: 429 },
    });
  }
  if (!response.ok) {
    throw new ApiError(502, "provider_error", `Layanan World Bank menolak permintaan (${response.status})`, {
      retryable: response.status >= 500,
      details: { status: response.status },
    });
  }
  try {
    return await response.json();
  } catch (cause) {
    throw new ApiError(502, "provider_error", "Layanan World Bank mengembalikan respons tidak valid", {
      retryable: true,
      details: { cause: cause instanceof Error ? cause.message : String(cause) },
    });
  }
}

/**
 * Respons API World Bank berbentuk amplop [meta, baris]: meta berisi
 * `page`/`total`, baris berisi array observasi (atau null bila kosong).
 * Bila elemen pertama membawa `message`, itu error API (mis. kode negara
 * tidak dikenal) — dipetakan ke 404, bukan 502.
 */
function unwrapRows(data: any, what: string): any[] {
  if (Array.isArray(data) && data.length > 0 && data[0]?.message) {
    const detail = Array.isArray(data[0].message) ? data[0].message[0] : data[0].message;
    throw new ApiError(404, "not_found", `Data World Bank tidak ditemukan (${what}): ${detail?.value ?? detail?.key ?? "tidak dikenal"}`, {
      retryable: false,
    });
  }
  if (!Array.isArray(data) || data.length < 2) {
    throw new ApiError(502, "provider_error", `Respons World Bank tidak dikenali (${what})`, { retryable: true });
  }
  const rows = data[1];
  if (rows === null) return [];
  if (!Array.isArray(rows)) {
    throw new ApiError(502, "provider_error", `Respons World Bank tidak dikenali (${what})`, { retryable: true });
  }
  return rows;
}

async function fetchCountryMeta(env: Env, code: string): Promise<CountryMeta> {
  const url = `${baseUrl(env)}/country/${code}?format=json`;
  const data = await fetchJson(env, url, "metadata negara");
  const rows = unwrapRows(data, "metadata negara");
  if (rows.length === 0) {
    throw new ApiError(404, "not_found", `Negara '${code}' tidak ditemukan di World Bank`, { retryable: false });
  }
  const r = rows[0] as any;
  return {
    code: String(r?.iso2Code ?? code),
    name: String(r?.name ?? code),
    iso3: String(r?.id ?? ""),
    region: String(r?.region?.value ?? ""),
    incomeLevel: String(r?.incomeLevel?.value ?? ""),
    capital: String(r?.capitalCity ?? ""),
    longitude: typeof r?.longitude === "number" ? r.longitude : Number(r?.longitude ?? NaN) || null,
    latitude: typeof r?.latitude === "number" ? r.latitude : Number(r?.latitude ?? NaN) || null,
  };
}

async function fetchIndicator(env: Env, code: string, indicator: string): Promise<CountryIndicator> {
  const url =
    `${baseUrl(env)}/country/${code}/indicator/${indicator}?format=json` +
    `&per_page=${COUNTRY_MAX_YEARS}`;
  const data = await fetchJson(env, url, `indikator ${indicator}`);
  const rows = unwrapRows(data, `indikator ${indicator}`);
  const values: IndicatorValue[] = rows
    .map((r: any) => ({
      year: Number(r?.date),
      value: r?.value === null || r?.value === undefined ? null : Number(r.value),
    }))
    .filter((v) => Number.isFinite(v.year) && (v.value === null || Number.isFinite(v.value)))
    .sort((a, b) => b.year - a.year)
    .slice(0, COUNTRY_MAX_YEARS);
  return {
    code: indicator,
    name: COUNTRY_INDICATOR_NAMES[indicator] ?? indicator,
    unit: "",
    values,
  };
}

/**
 * Mock deterministik (mode mock): hanya negara "ID" yang punya data mock —
 * cerminan nilai live yang terverifikasi (§header): populasi 2025
 * 285.721.236 dan 2024 283.487.931 (verbatim dari api.worldbank.org);
 * PDB 2024 US$1.396,3 miliar (angka publikasi, dibulatkan ke miliar);
 * PDB per kapita 2024 US$4.925,43; harapan hidup 2024 71,3 tahun;
 * populasi perkotaan 2024 58,8%; pengangguran 2025 3,2%. Kode lain → 404.
 */
function mockCountryData(code: string, codes: string[]): CountryDataResult {
  if (code !== "ID") {
    throw new ApiError(404, "not_found", `Negara '${code}' tidak ditemukan di World Bank`, { retryable: false });
  }
  const meta: CountryMeta = {
    code: "ID",
    name: "Indonesia",
    iso3: "IDN",
    region: "East Asia & Pacific",
    incomeLevel: "Upper middle income",
    capital: "Jakarta",
    longitude: 113.9213,
    latitude: -0.7893,
  };
  const mockValues: Record<string, IndicatorValue[]> = {
    "SP.POP.TOTL": [
      { year: 2025, value: 285721236 },
      { year: 2024, value: 283487931 },
    ],
    "NY.GDP.MKTP.CD": [{ year: 2024, value: 1396300000000 }],
    "NY.GDP.PCAP.CD": [{ year: 2024, value: 4925.43 }],
    "SP.DYN.LE00.IN": [{ year: 2024, value: 71.3 }],
    "SP.URB.TOTL.IN.ZS": [{ year: 2024, value: 58.8 }],
    "SL.UEM.TOTL.ZS": [{ year: 2025, value: 3.2 }],
  };
  return {
    country: meta,
    indicators: codes.map((c) => ({
      code: c,
      name: COUNTRY_INDICATOR_NAMES[c] ?? c,
      unit: "",
      values: mockValues[c] ?? [],
    })),
    mock: true,
  };
}
