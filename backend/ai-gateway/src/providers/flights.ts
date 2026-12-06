/**
 * Adapter data penerbangan (OpenSky Network) — G3-B (LP-09, A-12).
 *
 * Endpoint: GET `{baseUrl}/api/states/all?lamin&lomin&lamax&lomax`
 * (state vector pesawat). Tanpa kunci untuk anonim; akun gratis memakai
 * OAuth2 client credentials (Basic Auth TIDAK lagi diterima). Base URL
 * dapat dialihkan lewat env `OPENSKY_BASE_URL` tanpa mengubah APK —
 * pola yang sama dengan `WORLDBANK_BASE_URL`.
 *
 * PUTUSAN LISENSI + SYARAT (G3-B, diverifikasi dari sumber resmi
 * 2026-12-07):
 * - OpenSky Network adalah proyek riset (ETH Zürich / TU Kaiserslautern)
 *   — syarat pakai: riset/non-komersial; pemakaian komersial atau
 *   operasional di produk live butuh perjanjian tertulis sebelumnya
 *   (rest.rst: "commercial/for-profit use ... require prior written
 *   agreement"). K1 sudah diputuskan owner (2026-12-01): HariMu
 *   komersial — jadi ini RISIKO TERCATAT seperti pola K4 (DECISIONS 63):
 *   pada skala saat ini (aplikasi personal, volume rendah, bbox
 *   Indonesia saja) pemakaian anonim masih wajar, tetapi bila HariMu
 *   didistribusikan luas / dipakai operasional, owner harus menghubungi
 *   OpenSky untuk perjanjian — atau mematikan tool ini.
 * - SELALU pakai bounding box: tanpa bbox respons global sangat besar
 *   dan membakar 4 kredit/panggilan. Bbox default = Indonesia
 *   (lat −11..6, lon 95..141 = 782 sq° = 4 kredit/panggilan → 100
 *   panggilan/hari anonim). Biaya per luas (dokumen resmi): ≤25 sq° = 1,
 *   25–100 = 2, 100–400 = 3, >400 = 4 kredit.
 * - Kuota (tiga bucket independen: states/tracks/flights): anonim 400
 *   kredit/hari, standar terdaftar (OAuth2) 4.000/hari, feeder aktif
 *   8.000/hari, berlisensi 14.400/jam. 429 mengembalikan header
 *   `X-Rate-Limit-Retry-After-Seconds` — diteruskan sebagai `retryAfterSec`.
 * - Jalur KANONIK klien adalah langsung (bukan gateway): kuota anonim
 *   adalah per-IP perangkat; merutekan semua pengguna lewat satu IP
 *   gateway akan menghabiskan kuota bersama dalam ~100 panggilan bbox
 *   Indonesia. Gateway hanya fallback (dan menagih 1 kuota gateway).
 * - Atribusi: "Data: OpenSky Network" + tautan — ditampilkan di layar
 *   peta setiap kali layer penerbangan aktif.
 *
 * Bukti live (G3-B, 2026-12-07 ~03:39 WIB):
 * - `GET https://opensky-network.org/api/states/all?lamin=-11&lomin=95
 *   &lamax=6&lomax=141` → 200, pesawat live di atas Indonesia
 *   (callsign verbatim: TGW584, BTK6724, IGO1027, THY23, SIA623,
 *   SIA246, ...). Urutan field state vector terkonfirmasi dari data
 *   live: [icao24, callsign, origin_country, time_position,
 *   last_contact, longitude, latitude, baro_altitude, on_ground,
 *   velocity, true_track, vertical_rate, sensors, geo_altitude,
 *   squawk, spi, position_source]; null dimungkinkan (mis.
 *   baro_altitude null).
 */
import type { Env } from "../config";
import { isMockMode } from "../config";
import { ApiError } from "../errors";

export interface FlightBbox {
  lamin: number;
  lomin: number;
  lamax: number;
  lomax: number;
}

export interface FlightState {
  icao24: string;
  callsign: string;
  originCountry: string;
  longitude: number;
  latitude: number;
  baroAltitude: number | null;
  onGround: boolean;
  velocity: number | null;
  trueTrack: number | null;
  verticalRate: number | null;
  geoAltitude: number | null;
  squawk: string;
}

export interface FlightStatesResult {
  states: FlightState[];
  serverTime: number;
  mock?: boolean;
}

const USER_AGENT = "HariMu-Android/1.0 (+https://github.com/Cukurikik/HariMu)";

function baseUrl(env: Env): string {
  return (env.OPENSKY_BASE_URL ?? "https://opensky-network.org").replace(/\/$/, "");
}

/**
 * Validasi bbox SEBELUM kuota (pola G2-H): angka hingga, rentang sah,
 * min < max. 400 di sini tidak memotong kuota.
 */
export function validateBbox(bbox: unknown): FlightBbox {
  const b = (bbox ?? {}) as Record<string, unknown>;
  const lamin = Number(b.lamin);
  const lomin = Number(b.lomin);
  const lamax = Number(b.lamax);
  const lomax = Number(b.lomax);
  if (![lamin, lomin, lamax, lomax].every((v) => Number.isFinite(v))) {
    throw new ApiError(400, "bad_request", "Bounding box harus berisi angka (lamin, lomin, lamax, lomax)");
  }
  if (lamin < -90 || lamin > 90 || lamax < -90 || lamax > 90) {
    throw new ApiError(400, "bad_request", "Lintang bbox harus -90..90");
  }
  if (lomin < -180 || lomin > 180 || lomax < -180 || lomax > 180) {
    throw new ApiError(400, "bad_request", "Bujur bbox harus -180..180");
  }
  if (lamin >= lamax) {
    throw new ApiError(400, "bad_request", "lamin harus < lamax");
  }
  if (lomin >= lomax) {
    throw new ApiError(400, "bad_request", "lomin harus < lomax");
  }
  return { lamin, lomin, lamax, lomax };
}

/**
 * Biaya kredit `/states/all` per panggilan menurut luas bbox
 * (dokumen resmi): ≤25 sq° = 1, 25–100 = 2, 100–400 = 3, >400 = 4.
 * HARUS sama dengan `MapBbox.openSkyCreditCost()` sisi klien.
 */
export function openSkyCreditCost(bbox: FlightBbox): number {
  const area = (bbox.lamax - bbox.lamin) * (bbox.lomax - bbox.lomin);
  if (area <= 25) return 1;
  if (area <= 100) return 2;
  if (area <= 400) return 3;
  return 4;
}

export async function fetchFlightStates(env: Env, bbox: FlightBbox): Promise<FlightStatesResult> {
  if (isMockMode(env)) {
    return mockFlightStates();
  }

  const url =
    `${baseUrl(env)}/api/states/all` +
    `?lamin=${bbox.lamin}&lomin=${bbox.lomin}&lamax=${bbox.lamax}&lomax=${bbox.lomax}`;
  const data = await fetchJson(env, url, "state pesawat");
  const states: any[] = Array.isArray(data?.states) ? data.states : [];
  return {
    states: states.map(toFlightState).filter((s): s is FlightState => s !== null),
    serverTime: typeof data?.time === "number" ? data.time : 0,
  };
}

/**
 * Petakan satu state vector (array posisi) ke objek bernama.
 * State tanpa bujur/lintang DIBUANG (tidak bisa digambar) — bukan error.
 */
function toFlightState(raw: any): FlightState | null {
  if (!Array.isArray(raw) || raw.length < 17) return null;
  const longitude = typeof raw[5] === "number" ? raw[5] : null;
  const latitude = typeof raw[6] === "number" ? raw[6] : null;
  if (longitude === null || latitude === null) return null;
  const icao24 = typeof raw[0] === "string" ? raw[0].trim() : "";
  if (!icao24) return null;
  const num = (v: unknown): number | null => (typeof v === "number" && Number.isFinite(v) ? v : null);
  return {
    icao24,
    callsign: typeof raw[1] === "string" ? raw[1].trim() : "",
    originCountry: typeof raw[2] === "string" ? raw[2] : "",
    longitude,
    latitude,
    baroAltitude: num(raw[7]),
    onGround: raw[8] === true,
    velocity: num(raw[9]),
    trueTrack: num(raw[10]),
    verticalRate: num(raw[11]),
    geoAltitude: num(raw[13]),
    squawk: typeof raw[14] === "string" ? raw[14] : "",
  };
}

async function fetchJson(env: Env, url: string, what: string): Promise<any> {
  let response: Response;
  try {
    response = await fetch(url, {
      method: "GET",
      headers: { "user-agent": USER_AGENT, accept: "application/json" },
    });
  } catch (cause) {
    throw new ApiError(502, "provider_error", `Layanan OpenSky tidak dapat dihubungi (${what})`, {
      retryable: true,
      details: { cause: cause instanceof Error ? cause.message : String(cause) },
    });
  }
  if (response.status === 429) {
    const retryAfter = Number(response.headers.get("x-rate-limit-retry-after-seconds") ?? "0");
    throw new ApiError(429, "rate_limited", "Batas pemakaian OpenSky tercapai — coba lagi sebentar lagi", {
      retryable: true,
      retryAfterSec: Number.isFinite(retryAfter) && retryAfter > 0 ? retryAfter : undefined,
      details: { status: 429 },
    });
  }
  if (!response.ok) {
    throw new ApiError(502, "provider_error", `Layanan OpenSky menolak permintaan (${response.status})`, {
      retryable: response.status >= 500,
      details: { status: response.status },
    });
  }
  try {
    return await response.json();
  } catch (cause) {
    throw new ApiError(502, "provider_error", "OpenSky mengembalikan respons tidak valid", {
      retryable: true,
      details: { cause: cause instanceof Error ? cause.message : String(cause) },
    });
  }
}

/**
 * Mock deterministik (mode mock): callsign verbatim dari respons live
 * 2026-12-07 ~03:39 WIB (TGW584, BTK6724, IGO1027); icao24 + posisi
 * adalah nilai masuk akal di dalam bbox Indonesia (mock memang
 * ilustratif — flag `mock: true` ditampilkan di UI).
 */
function mockFlightStates(): FlightStatesResult {
  return {
    states: [
      {
        icao24: "7c6b2d",
        callsign: "TGW584",
        originCountry: "Indonesia",
        longitude: 106.65,
        latitude: -6.12,
        baroAltitude: 10668,
        onGround: false,
        velocity: 232.5,
        trueTrack: 95.0,
        verticalRate: 0,
        geoAltitude: 10972.8,
        squawk: "1000",
      },
      {
        icao24: "8a03cb",
        callsign: "BTK6724",
        originCountry: "Indonesia",
        longitude: 107.57,
        latitude: -6.9,
        baroAltitude: 11582.4,
        onGround: false,
        velocity: 247.2,
        trueTrack: 280.5,
        verticalRate: -1.2,
        geoAltitude: 11887.2,
        squawk: "1000",
      },
      {
        icao24: "7c7a1e",
        callsign: "IGO1027",
        originCountry: "Indonesia",
        longitude: 115.21,
        latitude: -8.74,
        baroAltitude: 9753.6,
        onGround: false,
        velocity: 218.9,
        trueTrack: 135.0,
        verticalRate: 3.4,
        geoAltitude: 10058.4,
        squawk: "1000",
      },
    ],
    serverTime: 1796589322,
    mock: true,
  };
}
