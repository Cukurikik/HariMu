/**
 * Adapter pencarian metadata musik (iTunes Search API) — G2-G (S-9, A-10).
 *
 * Endpoint: GET `{baseUrl}/search?term=…&media=music&entity=song&limit=…&country=…`.
 * Tanpa API key, tanpa signup. Base URL dapat dialihkan lewat env
 * `ITUNES_BASE_URL` tanpa mengubah APK — pola yang sama dengan
 * `GRAMMAR_BASE_URL` / `DICTIONARY_BASE_URL`.
 *
 * PUTUSAN LISENSI (G2-G, diverifikasi dari sumber resmi 2026-12-06):
 * - MusicBrainz DITOLAK: dokumen resmi MusicBrainz API
 *   (musicbrainz.org/doc/MusicBrainz_API) — "Non-commercial use of this web
 *   service is free; please see our commercial plans or contact us if you
 *   would like to use this service commercially." + halaman Products:
 *   "all of our services are free for non-commercial use." K1 sudah
 *   diputuskan owner (2026-12-01): HariMu komersial — jadi Web Service
 *   MusicBrainz tidak boleh dipakai. Data inti CC0 memang domain publik,
 *   tetapi aksesnya lewat Web Service yang gratisnya non-komersial; mirror
 *   self-host di luar usaha "sedang" item ini.
 * - iTunes Search API DILOLOSKAN (parsial): halaman resmi Apple
 *   (performance-partners.apple.com/search-api) — gratis, tanpa kunci,
 *   ~20 panggilan/menit; tujuannya termasuk "call an ID-based lookup request
 *   to create mappings between your content library and the digital catalog"
 *   — persis alur S-9 (petakan koleksi audio pengguna → katalog → isi tag
 *   ID3). Pembatasan hanya berlaku untuk *promotional content* (preview
 *   lagu, sampul album, ikon): hanya untuk mempromosikan konten toko,
 *   berdekatan dengan badge "Download on iTunes", tidak diunduh/disimpan.
 *   Karena itu tool HANYA memakai metadata TEKS (judul, artis, album,
 *   genre, tahun, nomor trek/disk, durasi) — artworkUrl & previewUrl
 *   TIDAK pernah dipakai/diunduh/disematkan.
 *
 * Bukti live (G2-G, 2026-12-06, via fetch peramban — egress langsung VM
 * mati saat itu, bahkan ke api.languagetool.org yang lolos di G2-F):
 * - GET `/search?term=coldplay+yellow&media=music&entity=song&limit=3`
 *   → 200, `resultCount: 3`. Trek 1: Coldplay "Yellow", album
 *   "Parachutes", genre "Alternative", releaseDate 2000-06-26,
 *   track 5/10, disc 1/1, 269208 ms, notExplicit. Fixture respons ini
 *   dipakai test parser (disalin verbatim ke `MusicSearchJsonTest`).
 * - Batas gratis (dokumentasi Apple): ~20 panggilan/menit per IP,
 *   "subject to change"; pemakaian berat disarankan Enterprise Partner
 *   Feed. Apakah batas itu per-IP atau global TIDAK dapat diverifikasi
 *   dari satu VM — lewat gateway kuota dipakai bersama dan upstream 429
 *   diteruskan apa adanya (retryable); adapter langsung memakai kuota
 *   per-perangkat dan throttle klien `itunes.apple.com` 20/menit.
 */
import type { Env } from "../config";
import { isMockMode } from "../config";
import { ApiError } from "../errors";

export interface MusicTrack {
  trackName: string;
  artistName: string;
  collectionName: string;
  genre: string;
  releaseYear: number | null;
  trackNumber: number | null;
  trackCount: number | null;
  discNumber: number | null;
  discCount: number | null;
  durationMs: number | null;
  trackId: number | null;
  collectionId: number | null;
}

export interface MusicSearchResult {
  term: string;
  country: string;
  tracks: MusicTrack[];
  totalResults: number;
  truncated: boolean;
  mock?: boolean;
}

/** Batas hasil per pencarian (Apple mengizinkan 1..200; aplikasi memakai maks 10). */
export const MUSIC_MAX_LIMIT = 10;

/** Batas hasil default per pencarian. */
export const MUSIC_DEFAULT_LIMIT = 5;

/** Batas panjang istilah pencarian (validasi sebelum kuota). */
export const MUSIC_MAX_TERM_CHARS = 200;

/**
 * Toko iTunes yang ditawarkan aplikasi (kode negara ISO 3166-1 alpha-2).
 * Default "US" — katalog iTunes AS paling lengkap; "ID" untuk toko Indonesia.
 */
export const MUSIC_SUPPORTED_COUNTRIES = ["US", "ID", "GB", "JP", "DE", "FR", "AU", "CA"] as const;

const USER_AGENT = "HariMu-Android/1.0 (+https://github.com/Cukurikik/HariMu)";

function baseUrl(env: Env): string {
  return (env.ITUNES_BASE_URL ?? "https://itunes.apple.com").replace(/\/$/, "");
}

export async function searchMusic(
  env: Env,
  term: string,
  country = "US",
  limit = MUSIC_DEFAULT_LIMIT,
): Promise<MusicSearchResult> {
  const q = term.trim();
  if (!q) throw new ApiError(400, "bad_request", "Istilah pencarian tidak boleh kosong");
  if (q.length > MUSIC_MAX_TERM_CHARS) {
    throw new ApiError(
      413,
      "payload_too_large",
      `Istilah pencarian melebihi ${MUSIC_MAX_TERM_CHARS} karakter`,
      { details: { maxChars: MUSIC_MAX_TERM_CHARS } },
    );
  }
  if (!(MUSIC_SUPPORTED_COUNTRIES as readonly string[]).includes(country)) {
    throw new ApiError(400, "bad_request", `Toko iTunes '${country}' tidak didukung`);
  }
  if (!Number.isInteger(limit) || limit < 1 || limit > MUSIC_MAX_LIMIT) {
    throw new ApiError(400, "bad_request", `limit harus 1..${MUSIC_MAX_LIMIT}`);
  }

  if (isMockMode(env)) {
    return mockSearch(q, country, limit);
  }

  const url =
    `${baseUrl(env)}/search?` +
    new URLSearchParams({
      term: q,
      media: "music",
      entity: "song",
      limit: String(limit),
      country,
    }).toString();
  let response: Response;
  try {
    response = await fetch(url, {
      method: "GET",
      headers: { "user-agent": USER_AGENT, accept: "application/json" },
    });
  } catch (cause) {
    throw new ApiError(502, "provider_error", "Layanan pencarian musik tidak dapat dihubungi", {
      retryable: true,
      details: { cause: cause instanceof Error ? cause.message : String(cause) },
    });
  }

  if (response.status === 429) {
    const retryAfter = Number(response.headers.get("retry-after") ?? "0");
    throw new ApiError(429, "rate_limited", "Batas pemakaian iTunes Search API tercapai — coba lagi sebentar lagi", {
      retryable: true,
      retryAfterSec: Number.isFinite(retryAfter) && retryAfter > 0 ? retryAfter : undefined,
      details: { status: 429 },
    });
  }
  if (!response.ok) {
    throw new ApiError(502, "provider_error", `Layanan pencarian musik menolak permintaan (${response.status})`, {
      retryable: response.status >= 500,
      details: { status: response.status },
    });
  }

  let data: any;
  try {
    data = await response.json();
  } catch (cause) {
    throw new ApiError(502, "provider_error", "Layanan pencarian musik mengembalikan respons tidak valid", {
      retryable: true,
      details: { cause: cause instanceof Error ? cause.message : String(cause) },
    });
  }
  return normalize(data, q, country, limit);
}

/**
 * Normalisasi respons mentah iTunes ke bentuk yang dipakai klien. Hanya
 * field metadata TEKS yang diambil — `artworkUrl*` dan `previewUrl`
 * sengaja TIDAK diteruskan (ketentuan Apple, lihat header berkas).
 */
function normalize(data: any, term: string, country: string, limit: number): MusicSearchResult {
  const raw: any[] = Array.isArray(data?.results) ? data.results : [];
  const totalResults = typeof data?.resultCount === "number" ? data.resultCount : raw.length;
  const tracks: MusicTrack[] = raw.slice(0, limit).map((r: any) => {
    const releaseYear = typeof r?.releaseDate === "string" ? Number(r.releaseDate.slice(0, 4)) : NaN;
    return {
      trackName: String(r?.trackName ?? ""),
      artistName: String(r?.artistName ?? ""),
      collectionName: String(r?.collectionName ?? ""),
      genre: String(r?.primaryGenreName ?? ""),
      releaseYear: Number.isFinite(releaseYear) ? releaseYear : null,
      trackNumber: typeof r?.trackNumber === "number" ? r.trackNumber : null,
      trackCount: typeof r?.trackCount === "number" ? r.trackCount : null,
      discNumber: typeof r?.discNumber === "number" ? r.discNumber : null,
      discCount: typeof r?.discCount === "number" ? r.discCount : null,
      durationMs: typeof r?.trackTimeMillis === "number" ? r.trackTimeMillis : null,
      trackId: typeof r?.trackId === "number" ? r.trackId : null,
      collectionId: typeof r?.collectionId === "number" ? r.collectionId : null,
    };
  });
  return { term, country, tracks, totalResults, truncated: totalResults > tracks.length };
}

/**
 * Mock deterministik (mode mock): istilah mengandung "yellow" → satu trek
 * mock Coldplay "Yellow" / "Parachutes" (2000) — cerminan fixture live
 * §header; istilah lain → nol hasil. Memberi test gateway sesuatu yang
 * nyata untuk di-assert tanpa memanggil provider.
 */
function mockSearch(term: string, country: string, limit: number): MusicSearchResult {
  const found = /yellow/i.test(term);
  const tracks: MusicTrack[] = found
    ? [
        {
          trackName: "Yellow",
          artistName: "Coldplay",
          collectionName: "Parachutes",
          genre: "Alternative",
          releaseYear: 2000,
          trackNumber: 5,
          trackCount: 10,
          discNumber: 1,
          discCount: 1,
          durationMs: 269208,
          trackId: 1122782283,
          collectionId: 1122782080,
        },
      ]
    : [];
  return {
    term,
    country,
    tracks: tracks.slice(0, limit),
    totalResults: tracks.length,
    truncated: false,
    mock: true,
  };
}
