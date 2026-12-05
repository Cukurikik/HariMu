package com.harimu.app.core.ai

import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.HttpProfile
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Locale
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Pencarian metadata musik — G2-G (S-9, A-10).
 *
 * Provider: iTunes Search API (tanpa kunci). MusicBrainz DITOLAK — Web
 * Service-nya gratis hanya non-komersial, sementara K1 (owner, 2026-12-01)
 * memutuskan HariMu komersial (bukti + batasan lengkap di
 * `backend/ai-gateway/src/providers/music.ts` dan laporan G2-G).
 *
 * Hanya metadata TEKS yang dipakai (judul, artis, album, genre, tahun,
 * nomor trek/disk, durasi). Artwork & preview TIDAK dipakai — ketentuan
 * Apple: konten promosi hanya untuk mempromosikan konten toko, tidak boleh
 * diunduh/disematkan ke tag.
 */

/** Toko iTunes default — katalog AS paling lengkap. */
const val MUSIC_DEFAULT_COUNTRY = "US"

/** Toko iTunes yang ditawarkan aplikasi (kode negara ISO 3166-1 alpha-2). */
val MUSIC_SUPPORTED_COUNTRIES = listOf("US", "ID", "GB", "JP", "DE", "FR", "AU", "CA")

/** Jumlah hasil maksimum yang diminta per pencarian. */
const val MUSIC_MAX_RESULTS = 5

/** Ambang skor kecocokan minimum (0..1) agar satu hasil diterima. */
const val MUSIC_MIN_SCORE = 0.60

/**
 * Kontrak pencarian metadata musik — bentuk hasil ternormalisasi yang sama
 * dipakai gateway (`GatewayMusicSearchApi`) maupun langsung
 * (`HttpDirectItunesApi`) agar tool tidak perlu membedakan sumber.
 */
interface MusicSearchApi {
    suspend fun search(
        term: String,
        country: String = MUSIC_DEFAULT_COUNTRY,
        limit: Int = MUSIC_MAX_RESULTS
    ): AiMusicSearchResult
}

/** Adapter gateway: `POST /v1/music-search` lewat [AiClient]. */
class GatewayMusicSearchApi(private val client: AiClient) : MusicSearchApi {
    override suspend fun search(term: String, country: String, limit: Int): AiMusicSearchResult =
        client.musicSearch(term, country, limit)
}

/**
 * Adapter langsung ke iTunes Search API (tanpa kunci) — fallback bila
 * gateway tidak terjangkau (pola `HttpDirectLanguageToolApi`, G2-F).
 * Throttle klien: `itunes.apple.com` maks 20/menit (`NetworkPolicy`).
 */
class HttpDirectItunesApi(private val baseUrl: String = DEFAULT_BASE_URL) : MusicSearchApi {

    override suspend fun search(term: String, country: String, limit: Int): AiMusicSearchResult {
        val q = term.trim()
        require(q.isNotEmpty()) { "Istilah pencarian tidak boleh kosong" }
        val encoded = URLEncoder.encode(q, "UTF-8")
        val url = "$baseUrl/search?term=$encoded&media=music&entity=song" +
            "&limit=${limit.coerceIn(1, 10)}&country=${country.uppercase(Locale.ROOT)}"
        val body = HarimuHttp.getText(url = url, service = SERVICE, profile = HttpProfile.TEXT)
        return DirectItunesJson.parse(body, q, country)
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://itunes.apple.com"
        const val SERVICE = "iTunes"
        const val PROVIDER_ID = "itunes-direct"
    }
}

/**
 * Parser respons mentah iTunes Search API → [AiMusicSearchResult].
 * Hanya field metadata teks yang dipetakan; `artworkUrl*`/`previewUrl`
 * sengaja TIDAK dibaca (ketentuan Apple, lihat header berkas).
 */
object DirectItunesJson {

    fun parse(body: String, term: String, country: String): AiMusicSearchResult {
        val response = HarimuHttp.decode<ItunesSearchDto>(body, HttpDirectItunesApi.SERVICE)
        val tracks = response.results.orEmpty().map { dto ->
            val releaseYear = dto.releaseDate?.take(4)?.toIntOrNull()
            AiMusicTrack(
                trackName = dto.trackName.orEmpty(),
                artistName = dto.artistName.orEmpty(),
                collectionName = dto.collectionName.orEmpty(),
                genre = dto.primaryGenreName.orEmpty(),
                releaseYear = releaseYear,
                trackNumber = dto.trackNumber,
                trackCount = dto.trackCount,
                discNumber = dto.discNumber,
                discCount = dto.discCount,
                durationMs = dto.trackTimeMillis,
                trackId = dto.trackId,
                collectionId = dto.collectionId
            )
        }
        return AiMusicSearchResult(
            term = term,
            country = country,
            tracks = tracks,
            totalResults = response.resultCount ?: tracks.size,
            truncated = (response.resultCount ?: tracks.size) > tracks.size,
            mock = false,
            quotaRemaining = null
        )
    }
}

@Serializable
private data class ItunesSearchDto(
    @SerialName("resultCount") val resultCount: Int? = null,
    @SerialName("results") val results: List<ItunesTrackDto>? = null
)

@Serializable
private data class ItunesTrackDto(
    @SerialName("trackName") val trackName: String? = null,
    @SerialName("artistName") val artistName: String? = null,
    @SerialName("collectionName") val collectionName: String? = null,
    @SerialName("primaryGenreName") val primaryGenreName: String? = null,
    @SerialName("releaseDate") val releaseDate: String? = null,
    @SerialName("trackNumber") val trackNumber: Int? = null,
    @SerialName("trackCount") val trackCount: Int? = null,
    @SerialName("discNumber") val discNumber: Int? = null,
    @SerialName("discCount") val discCount: Int? = null,
    @SerialName("trackTimeMillis") val trackTimeMillis: Long? = null,
    @SerialName("trackId") val trackId: Long? = null,
    @SerialName("collectionId") val collectionId: Long? = null
)

/**
 * Penilai kecocokan hasil pencarian terhadap file pengguna — murni JVM,
 * tanpa dependensi Android, supaya dapat diuji tanpa Robolectric.
 *
 * Bobot: judul 0,55 + artis 0,35 + kedekatan durasi 0,10. Bila artis atau
 * durasi tidak diketahui, komponennya bernilai netral 0,5 (tidak menghukum
 * maupun menguntungkan). Hasil diterima bila skor >= [MUSIC_MIN_SCORE]
 * DAN ada irisan token judul (mencegah lagu yang sama sekali berbeda lolos
 * hanya karena artisnya cocok).
 */
object MusicMatchScorer {

    /** Normalisasi untuk perbandingan: kecilkan huruf, buang diakritik, buang isi kurung & "feat.", buang non-alfanumerik. */
    fun normalize(text: String): String {
        val noDiacritics = Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
        val noParens = noDiacritics
            .replace(Regex("\\([^)]*\\)"), " ")
            .replace(Regex("\\[[^]]*\\]"), " ")
        val noFeat = noParens.replace(Regex("(?i)\\b(feat\\.?|ft\\.?|featuring)\\b.*$"), " ")
        return noFeat.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")
    }

    fun tokens(text: String): Set<String> = normalize(text).split(" ").filter { it.isNotBlank() }.toSet()

    /** Kemiripan dua string judul/artis: 1,0 sama persis; 0,85 bila saling memuat; selain itu Jaccard token. */
    fun fieldSimilarity(query: String, candidate: String): Double {
        val a = normalize(query)
        val b = normalize(candidate)
        if (a.isBlank() || b.isBlank()) return 0.0
        if (a == b) return 1.0
        if (a.contains(b) || b.contains(a)) return 0.85
        val setA = a.split(" ").toSet()
        val setB = b.split(" ").toSet()
        val union = (setA + setB).size
        if (union == 0) return 0.0
        return (setA intersect setB).size.toDouble() / union
    }

    /** Kedekatan durasi: <=2 dtk penuh, <=5 dtk 0,7, <=10 dtk 0,4, selebihnya 0; tidak diketahui → netral 0,5. */
    fun durationSimilarity(queryMs: Long?, candidateMs: Long?): Double {
        if (queryMs == null || candidateMs == null) return 0.5
        val diff = kotlin.math.abs(queryMs - candidateMs)
        return when {
            diff <= 2_000 -> 1.0
            diff <= 5_000 -> 0.7
            diff <= 10_000 -> 0.4
            else -> 0.0
        }
    }

    fun scoreTrack(track: AiMusicTrack, title: String, artist: String, durationMs: Long?): Double {
        val titleScore = fieldSimilarity(title, track.trackName)
        val artistScore = if (artist.isBlank()) 0.5 else fieldSimilarity(artist, track.artistName)
        val durationScore = durationSimilarity(durationMs, track.durationMs)
        return 0.55 * titleScore + 0.35 * artistScore + 0.10 * durationScore
    }

    /**
     * Hasil terbaik atau null bila tidak ada yang lolos ambang. Judul wajib
     * terisi; tanpa judul tidak ada yang bisa dicocokkan.
     */
    fun pickBest(tracks: List<AiMusicTrack>, title: String, artist: String, durationMs: Long?): AiMusicTrack? {
        if (title.isBlank()) return null
        val titleTokens = tokens(title)
        return tracks
            .filter { track -> tokens(track.trackName).intersect(titleTokens).isNotEmpty() }
            .maxByOrNull { track -> scoreTrack(track, title, artist, durationMs) }
            ?.takeIf { track -> scoreTrack(track, title, artist, durationMs) >= MUSIC_MIN_SCORE }
    }
}
