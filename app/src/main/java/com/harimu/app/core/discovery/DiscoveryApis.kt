package com.harimu.app.core.discovery

import com.harimu.app.core.network.ApiErrorKind
import com.harimu.app.core.network.FallbackStep
import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.HarimuHttpException
import com.harimu.app.core.network.ProviderChain
import java.net.URLDecoder
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Adapter API penemuan (Gelombang 1, Fase 7B). Semua provider di sini
 * VERIFIED oleh Fase 2 (lihat `02-API-VERIFICATION-RESULTS.json`) dan tanpa
 * kunci API — tidak ada secret yang disimpan di APK (H-02).
 *
 * Transport memakai [HarimuHttp] (profil TEXT): pre-check konektivitas,
 * retry terpadu, throttle per host (C-07 — mis. opentdb.com 1 req/5 dtk),
 * User-Agent terpusat, dan batas respons 2 MB (C-01 §5). Parser dipisah
 * sebagai objek `*Json` agar dapat diuji dari fixture respons nyata Fase 2
 * tanpa jaringan. Tidak ada hasil karangan: provider mengembalikan kosong
 * → daftar kosong; respons rusak → [HarimuHttpException] INVALID_RESPONSE.
 */

// ---------------------------------------------------------------------------
// Wikipedia (A-01) — Action API untuk pencarian + REST summary untuk artikel.
// ---------------------------------------------------------------------------

/** Satu hasil pencarian Wikipedia (judul + cuplikan teks polos). */
data class WikipediaSearchResult(val title: String, val snippet: String, val pageId: Long)

/** Ringkasan artikel Wikipedia (REST `page/summary`). */
data class WikipediaSummary(
    val title: String,
    val extract: String,
    val description: String?,
    val thumbnailUrl: String?,
    val pageUrl: String?
)

interface WikipediaApi {
    /** Cari artikel; `language` = "id" atau "en". Mengembalikan maks 10 hasil. */
    suspend fun search(query: String, language: String = "id"): List<WikipediaSearchResult>

    /** Ringkasan artikel berdasarkan judul persis; 404 → NOT_FOUND. */
    suspend fun summary(title: String, language: String = "id"): WikipediaSummary
}

class HttpWikipediaApi : WikipediaApi {

    override suspend fun search(query: String, language: String): List<WikipediaSearchResult> {
        val lang = sanitizeLanguage(language)
        val url = HarimuHttp.url("https://$lang.wikipedia.org", "w", "api.php").newBuilder()
            .addQueryParameter("action", "query")
            .addQueryParameter("format", "json")
            .addQueryParameter("list", "search")
            .addQueryParameter("srsearch", query.trim())
            .addQueryParameter("srlimit", "10")
            .addQueryParameter("utf8", "1")
            .build()
            .toString()
        return WikipediaJson.parseSearch(HarimuHttp.getText(url, SERVICE))
    }

    override suspend fun summary(title: String, language: String): WikipediaSummary {
        val lang = sanitizeLanguage(language)
        // REST summary terbukti bekerja (Action API `extracts` mengembalikan
        // extract kosong untuk artikel yang sama — diverifikasi Agen 7B).
        val url = HarimuHttp.url("https://$lang.wikipedia.org", "api", "rest_v1", "page", "summary", title.trim())
            .toString()
        return WikipediaJson.parseSummary(HarimuHttp.getText(url, SERVICE))
    }

    /** Hanya "id"/"en" yang didukung tool; bahasa lain jatuh ke "id". */
    private fun sanitizeLanguage(language: String): String = if (language.trim().lowercase() == "en") "en" else "id"

    companion object {
        const val SERVICE = "Wikipedia"
    }
}

object WikipediaJson {

    fun parseSearch(body: String): List<WikipediaSearchResult> {
        val response = decode<WikiSearchResponse>(body)
        return response.query?.search.orEmpty().mapNotNull { item ->
            val title = item.title.trim()
            if (title.isBlank()) {
                null
            } else {
                WikipediaSearchResult(
                    title = title,
                    snippet = stripHtml(item.snippet),
                    pageId = item.pageid
                )
            }
        }
    }

    fun parseSummary(body: String): WikipediaSummary {
        val response = decode<WikiSummaryResponse>(body)
        val title = response.title.trim()
        if (title.isBlank()) {
            throw HarimuHttpException(ApiErrorKind.INVALID_RESPONSE, HttpWikipediaApi.SERVICE)
        }
        return WikipediaSummary(
            title = title,
            extract = response.extract.orEmpty().trim(),
            description = response.description?.trim()?.takeIf { it.isNotBlank() },
            thumbnailUrl = response.thumbnail?.source?.trim()?.takeIf { it.isNotBlank() },
            pageUrl = response.content_urls?.desktop?.page?.trim()?.takeIf { it.isNotBlank() }
        )
    }

    private fun stripHtml(html: String): String = html
        .replace(Regex("<[^>]+>"), "")
        .replace("&quot;", "\"")
        .replace("&#039;", "'")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .trim()

    private inline fun <reified T> decode(body: String): T = HarimuHttp.decode<T>(body, HttpWikipediaApi.SERVICE)
}

@Serializable
private data class WikiSearchResponse(val query: WikiSearchQuery? = null)

@Serializable
private data class WikiSearchQuery(val search: List<WikiSearchItem> = emptyList())

@Serializable
private data class WikiSearchItem(val title: String = "", val snippet: String = "", val pageid: Long = 0)

@Serializable
private data class WikiSummaryResponse(
    val title: String = "",
    val extract: String? = null,
    val description: String? = null,
    val thumbnail: WikiThumbnail? = null,
    val content_urls: WikiContentUrls? = null
)

@Serializable
private data class WikiThumbnail(val source: String? = null)

@Serializable
private data class WikiContentUrls(val desktop: WikiContentUrl? = null)

@Serializable
private data class WikiContentUrl(val page: String? = null)

// ---------------------------------------------------------------------------
// Trivia (A-03) — Open Trivia DB (opentdb.com), tanpa kunci.
// ---------------------------------------------------------------------------

/** Satu soal trivia; jawaban di-decode dari `encode=url3986`. */
data class TriviaQuestion(
    val category: String,
    val difficulty: String,
    val type: String,
    val question: String,
    val correctAnswer: String,
    val incorrectAnswers: List<String>
)

interface TriviaApi {
    /**
     * Ambil [amount] soal (1–50). `category` memakai ID Open Trivia DB
     * (9 = Pengetahuan Umum, 17 = Sains & Alam, 23 = Sejarah, dst.) atau null
     * untuk campuran; `difficulty` = easy/medium/hard atau null; `type` =
     * multiple/boolean atau null.
     */
    suspend fun questions(
        amount: Int = 10,
        category: Int? = null,
        difficulty: String? = null,
        type: String? = null
    ): List<TriviaQuestion>
}

class HttpTriviaApi : TriviaApi {

    override suspend fun questions(
        amount: Int,
        category: Int?,
        difficulty: String?,
        type: String?
    ): List<TriviaQuestion> {
        val count = amount.coerceIn(1, 50)
        val builder = HarimuHttp.url("https://opentdb.com", "api.php").newBuilder()
            .addQueryParameter("amount", count.toString())
            .addQueryParameter("encode", "url3986")
        category?.let { builder.addQueryParameter("category", it.toString()) }
        difficulty?.takeIf { it in DIFFICULTIES }?.let { builder.addQueryParameter("difficulty", it) }
        type?.takeIf { it in TYPES }?.let { builder.addQueryParameter("type", it) }
        val body = HarimuHttp.getText(builder.build().toString(), SERVICE)
        return TriviaJson.parse(body)
    }

    companion object {
        const val SERVICE = "Open Trivia DB"
        val DIFFICULTIES = setOf("easy", "medium", "hard")
        val TYPES = setOf("multiple", "boolean")
    }
}

object TriviaJson {

    fun parse(body: String): List<TriviaQuestion> {
        val response = HarimuHttp.decode<TriviaResponse>(body, HttpTriviaApi.SERVICE)
        when (response.response_code) {
            0 -> Unit // sukses
            1 -> return emptyList() // tidak ada hasil untuk kombinasi ini
            5 -> throw HarimuHttpException(
                ApiErrorKind.RATE_LIMITED,
                HttpTriviaApi.SERVICE,
                retryAfterSeconds = 5
            )
            else -> throw HarimuHttpException(
                ApiErrorKind.INVALID_RESPONSE,
                HttpTriviaApi.SERVICE
            )
        }
        return response.results.mapNotNull { dto ->
            val question = urlDecode(dto.question)
            val correct = urlDecode(dto.correct_answer)
            if (question.isBlank() || correct.isBlank()) return@mapNotNull null
            TriviaQuestion(
                category = urlDecode(dto.category),
                difficulty = dto.difficulty.trim().lowercase().takeIf { it in HttpTriviaApi.DIFFICULTIES } ?: "medium",
                type = dto.type.trim().lowercase().takeIf { it in HttpTriviaApi.TYPES } ?: "multiple",
                question = question,
                correctAnswer = correct,
                incorrectAnswers = dto.incorrect_answers.map { urlDecode(it) }.filter { it.isNotBlank() }
            )
        }
    }

    private fun urlDecode(value: String): String = runCatching {
        URLDecoder.decode(value, "UTF-8")
    }.getOrDefault(value).trim()
}

@Serializable
private data class TriviaResponse(val response_code: Int = 1, val results: List<TriviaDto> = emptyList())

@Serializable
private data class TriviaDto(
    val category: String = "",
    val type: String = "",
    val difficulty: String = "",
    val question: String = "",
    val correct_answer: String = "",
    val incorrect_answers: List<String> = emptyList()
)

// ---------------------------------------------------------------------------
// Matahari terbit/terbenam (A-04) — api.sunrise-sunset.org, tanpa kunci.
// ---------------------------------------------------------------------------

/** Matahari terbit/terbenam + siang hari, waktu lokal perangkat. */
data class SunTimes(
    val sunriseLocal: String,
    val sunsetLocal: String,
    val solarNoonLocal: String,
    val dayLengthMinutes: Long,
    val civilTwilightBeginLocal: String,
    val civilTwilightEndLocal: String
)

interface SunriseApi {
    /** Hitung untuk koordinat + tanggal; `formatted=0` (ISO 8601 UTC). */
    suspend fun sunTimes(latitude: Double, longitude: Double, date: LocalDate): SunTimes
}

class HttpSunriseApi : SunriseApi {

    override suspend fun sunTimes(latitude: Double, longitude: Double, date: LocalDate): SunTimes {
        require(latitude in -90.0..90.0 && longitude in -180.0..180.0) {
            "Koordinat di luar rentang"
        }
        val url = HarimuHttp.url("https://api.sunrise-sunset.org", "json").newBuilder()
            .addQueryParameter("lat", latitude.toString())
            .addQueryParameter("lng", longitude.toString())
            .addQueryParameter("date", date.format(DateTimeFormatter.ISO_LOCAL_DATE))
            .addQueryParameter("formatted", "0")
            .build()
            .toString()
        return SunriseJson.parse(HarimuHttp.getText(url, SERVICE))
    }

    companion object {
        const val SERVICE = "Sunrise-Sunset"
    }
}

object SunriseJson {

    fun parse(body: String): SunTimes {
        val response = HarimuHttp.decode<SunResponse>(body, HttpSunriseApi.SERVICE)
        val results = response.results
        if (response.status != "OK" || results == null) {
            throw HarimuHttpException(ApiErrorKind.INVALID_RESPONSE, HttpSunriseApi.SERVICE)
        }
        return SunTimes(
            sunriseLocal = toLocal(results.sunrise),
            sunsetLocal = toLocal(results.sunset),
            solarNoonLocal = toLocal(results.solar_noon),
            dayLengthMinutes = results.day_length / 60,
            civilTwilightBeginLocal = toLocal(results.civil_twilight_begin),
            civilTwilightEndLocal = toLocal(results.civil_twilight_end)
        )
    }

    /** ISO 8601 UTC → "HH:mm" zona waktu perangkat. */
    private fun toLocal(isoUtc: String): String = runCatching {
        OffsetDateTime.parse(isoUtc.trim())
            .atZoneSameInstant(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("HH:mm"))
    }.getOrDefault(isoUtc.trim())
}

@Serializable
private data class SunResponse(val status: String = "", val results: SunResults? = null)

@Serializable
private data class SunResults(
    val sunrise: String = "",
    val sunset: String = "",
    val solar_noon: String = "",
    val day_length: Long = 0,
    val civil_twilight_begin: String = "",
    val civil_twilight_end: String = ""
)

// ---------------------------------------------------------------------------
// Info Produk Pangan (A-05) — Open Food Facts v3, barcode saja.
// ---------------------------------------------------------------------------

/** Info produk dari barcode (per 100 g bila tersedia). */
data class FoodProduct(
    val barcode: String,
    val name: String,
    val brands: String?,
    val categories: String?,
    val nutriscoreGrade: String?,
    val ecoscoreGrade: String?,
    val novaGroup: Int?,
    val energyKcal100g: Double?,
    val proteins100g: Double?,
    val carbohydrates100g: Double?,
    val sugars100g: Double?,
    val fat100g: Double?,
    val saturatedFat100g: Double?,
    val fiber100g: Double?,
    val salt100g: Double?,
    val ingredientsText: String?,
    val allergens: String?,
    val imageUrl: String?
)

interface FoodFactsApi {
    /**
     * Cari produk berdasarkan barcode (EAN-8/13, UPC-12: 8–14 digit).
     * Produk tidak dikenal → NOT_FOUND. Endpoint pencarian v3 TIDAK dipakai
     * (503 dua kali saat verifikasi Agen 7B) — hanya lookup barcode.
     */
    suspend fun productByBarcode(barcode: String): FoodProduct
}

class HttpFoodFactsApi : FoodFactsApi {

    override suspend fun productByBarcode(barcode: String): FoodProduct {
        val code = barcode.trim()
        require(code.length in 8..14 && code.all { it.isDigit() }) {
            "Barcode harus 8–14 digit angka"
        }
        val url = HarimuHttp.url("https://world.openfoodfacts.org", "api", "v3", "product", "$code.json")
            .toString()
        return FoodFactsJson.parse(code, HarimuHttp.getText(url, SERVICE))
    }

    companion object {
        const val SERVICE = "Open Food Facts"
    }
}

object FoodFactsJson {

    fun parse(barcode: String, body: String): FoodProduct {
        val response = HarimuHttp.decode<FoodProductResponse>(body, HttpFoodFactsApi.SERVICE)
        val product = response.product
        if (response.status != 1 || product == null) {
            throw HarimuHttpException(ApiErrorKind.NOT_FOUND, HttpFoodFactsApi.SERVICE)
        }
        val name = listOfNotNull(
            product.product_name_id?.trim(),
            product.product_name?.trim(),
            product.product_name_en?.trim()
        ).firstOrNull { it.isNotBlank() }
            ?: throw HarimuHttpException(ApiErrorKind.INVALID_RESPONSE, HttpFoodFactsApi.SERVICE)
        val nutriments = product.nutriments
        return FoodProduct(
            barcode = barcode,
            name = name,
            brands = product.brands?.trim()?.takeIf { it.isNotBlank() },
            categories = product.categories?.trim()?.takeIf { it.isNotBlank() },
            nutriscoreGrade = product.nutriscore_grade?.trim()?.uppercase()?.takeIf { it.isNotBlank() },
            ecoscoreGrade = product.ecoscore_grade?.trim()?.uppercase()?.takeIf { it.isNotBlank() },
            novaGroup = product.nova_group,
            energyKcal100g = nutriments?.energy_kcal_100g,
            proteins100g = nutriments?.proteins_100g,
            carbohydrates100g = nutriments?.carbohydrates_100g,
            sugars100g = nutriments?.sugars_100g,
            fat100g = nutriments?.fat_100g,
            saturatedFat100g = nutriments?.saturated_fat_100g,
            fiber100g = nutriments?.fiber_100g,
            salt100g = nutriments?.salt_100g,
            ingredientsText = (product.ingredients_text_id ?: product.ingredients_text)
                ?.trim()?.takeIf { it.isNotBlank() },
            allergens = product.allergens?.trim()?.takeIf { it.isNotBlank() },
            imageUrl = product.image_url?.trim()?.takeIf { it.isNotBlank() }
        )
    }
}

@Serializable
private data class FoodProductResponse(
    val status: Int = 0,
    val code: String? = null,
    val product: FoodProductDto? = null
)

@Serializable
private data class FoodProductDto(
    val product_name: String? = null,
    val product_name_id: String? = null,
    val product_name_en: String? = null,
    val brands: String? = null,
    val categories: String? = null,
    val nutriscore_grade: String? = null,
    val ecoscore_grade: String? = null,
    val nova_group: Int? = null,
    val nutriments: FoodNutriments? = null,
    val ingredients_text: String? = null,
    val ingredients_text_id: String? = null,
    val allergens: String? = null,
    val image_url: String? = null
)

@Serializable
private data class FoodNutriments(
    val energy_kcal_100g: Double? = null,
    val proteins_100g: Double? = null,
    val carbohydrates_100g: Double? = null,
    val sugars_100g: Double? = null,
    val fat_100g: Double? = null,
    val saturated_fat_100g: Double? = null,
    val fiber_100g: Double? = null,
    val salt_100g: Double? = null
)

// ---------------------------------------------------------------------------
// Gempa Global (A-06) — USGS FDSN GeoJSON, tanpa kunci.
// ---------------------------------------------------------------------------

/** Satu gempa global dari USGS (magnitudo ≥ ambang, 30 hari terakhir). */
data class GlobalQuake(
    val id: String,
    val magnitude: Double?,
    val place: String,
    val timeMillis: Long,
    val latitude: Double?,
    val longitude: Double?,
    val depthKm: Double?,
    val detailUrl: String?,
    val tsunami: Boolean,
    val alert: String?
)

interface UsgsApi {
    /** Gempa terbaru, diurutkan waktu menurun, maks [limit] (1–100). */
    suspend fun recentQuakes(minMagnitude: Double = 4.5, limit: Int = 20): List<GlobalQuake>
}

class HttpUsgsApi : UsgsApi {

    override suspend fun recentQuakes(minMagnitude: Double, limit: Int): List<GlobalQuake> {
        val startDate = LocalDate.now().minusDays(30).format(DateTimeFormatter.ISO_LOCAL_DATE)
        val url = HarimuHttp.url("https://earthquake.usgs.gov", "fdsnws", "event", "1", "query").newBuilder()
            .addQueryParameter("format", "geojson")
            .addQueryParameter("starttime", startDate)
            .addQueryParameter("minmagnitude", minMagnitude.coerceIn(0.0, 10.0).toString())
            .addQueryParameter("limit", limit.coerceIn(1, 100).toString())
            .addQueryParameter("orderby", "time")
            .build()
            .toString()
        return UsgsJson.parse(HarimuHttp.getText(url, SERVICE))
    }

    companion object {
        const val SERVICE = "USGS"
    }
}

object UsgsJson {

    fun parse(body: String): List<GlobalQuake> {
        val response = HarimuHttp.decode<UsgsResponse>(body, HttpUsgsApi.SERVICE)
        return response.features.mapNotNull { feature ->
            val props = feature.properties ?: return@mapNotNull null
            val place = props.place?.trim().orEmpty()
            if (place.isBlank() || props.time <= 0) return@mapNotNull null
            val coords = feature.geometry?.coordinates.orEmpty()
            GlobalQuake(
                id = feature.id.trim(),
                magnitude = props.mag,
                place = place,
                timeMillis = props.time,
                latitude = coords.getOrNull(1),
                longitude = coords.getOrNull(0),
                depthKm = coords.getOrNull(2),
                detailUrl = props.url?.trim()?.takeIf { it.isNotBlank() },
                tsunami = (props.tsunami ?: 0) != 0,
                alert = props.alert?.trim()?.takeIf { it.isNotBlank() }
            )
        }
    }
}

@Serializable
private data class UsgsResponse(val features: List<UsgsFeature> = emptyList())

@Serializable
private data class UsgsFeature(
    val properties: UsgsProperties? = null,
    val geometry: UsgsGeometry? = null,
    val id: String = ""
)

@Serializable
private data class UsgsProperties(
    val mag: Double? = null,
    val place: String? = null,
    val time: Long = 0,
    val url: String? = null,
    val tsunami: Int? = null,
    val alert: String? = null
)

@Serializable
private data class UsgsGeometry(val coordinates: List<Double> = emptyList())

// ---------------------------------------------------------------------------
// Inspirasi Harian (A-14) — 6 provider tanpa kunci, dipilih acak per jenis.
// ---------------------------------------------------------------------------

enum class InspirationKind { ADVICE, QUOTE, JOKE, FACT }

/** Satu butir inspirasi beserta sumbernya (atribusi wajib, H-07). */
data class Inspiration(val text: String, val author: String?, val kind: InspirationKind, val source: String)

interface InspirationApi {
    /** Satu butir acak; `kind` null = semua jenis. Gagal 2 provider → error. */
    suspend fun random(kind: InspirationKind? = null): Inspiration
}

class HttpInspirationApi : InspirationApi {

    override suspend fun random(kind: InspirationKind?): Inspiration {
        val providers = providersFor(kind).shuffled()
        var lastError: Throwable? = null
        // Coba maks 2 provider berbeda — satu provider mati bukan akhir dunia.
        for (provider in providers.take(2)) {
            try {
                return provider()
            } catch (error: Throwable) {
                lastError = error
                if (error is kotlinx.coroutines.CancellationException) throw error
            }
        }
        throw lastError ?: HarimuHttpException(ApiErrorKind.PROVIDER_DOWN, SERVICE)
    }

    private fun providersFor(kind: InspirationKind?): List<suspend () -> Inspiration> = when (kind) {
        InspirationKind.ADVICE -> listOf(::adviceSlip)
        InspirationKind.QUOTE -> listOf(::zenQuotes)
        InspirationKind.JOKE -> listOf(::jokeApi, ::dadJoke)
        InspirationKind.FACT -> listOf(::catFact, ::dogFact)
        null -> listOf(::adviceSlip, ::zenQuotes, ::jokeApi, ::dadJoke, ::catFact, ::dogFact)
    }

    private suspend fun adviceSlip(): Inspiration {
        val body = HarimuHttp.getText("https://api.adviceslip.com/advice", SERVICE)
        val advice = HarimuHttp.decode<AdviceSlipResponse>(body, SERVICE).slip?.advice?.trim().orEmpty()
        if (advice.isBlank()) throw HarimuHttpException(ApiErrorKind.INVALID_RESPONSE, SERVICE)
        return Inspiration(advice, null, InspirationKind.ADVICE, "Advice Slip (adviceslip.com)")
    }

    private suspend fun zenQuotes(): Inspiration {
        val body = HarimuHttp.getText("https://zenquotes.io/api/random", SERVICE)
        val quote = HarimuHttp.decode<List<ZenQuoteDto>>(body, SERVICE).firstOrNull()
        val text = quote?.q?.trim().orEmpty()
        if (text.isBlank()) throw HarimuHttpException(ApiErrorKind.INVALID_RESPONSE, SERVICE)
        return Inspiration(
            text,
            quote?.a?.trim()?.takeIf {
                it.isNotBlank()
            },
            InspirationKind.QUOTE,
            "Zen Quotes (zenquotes.io)"
        )
    }

    private suspend fun jokeApi(): Inspiration {
        val url = HarimuHttp.url("https://v2.jokeapi.dev", "joke", "Any").newBuilder()
            .addQueryParameter("safe-mode", "")
            .addQueryParameter("type", "single")
            .build()
            .toString()
        val body = HarimuHttp.getText(url, SERVICE)
        val joke = HarimuHttp.decode<JokeApiResponse>(body, SERVICE)
        val text = joke.joke?.trim().orEmpty()
        if (joke.error || text.isBlank()) {
            throw HarimuHttpException(ApiErrorKind.INVALID_RESPONSE, SERVICE)
        }
        return Inspiration(text, null, InspirationKind.JOKE, "JokeAPI (v2.jokeapi.dev, safe-mode)")
    }

    private suspend fun dadJoke(): Inspiration {
        // Endpoint /slack mengembalikan JSON tanpa header Accept khusus.
        val body = HarimuHttp.getText("https://icanhazdadjoke.com/slack", SERVICE)
        val text = HarimuHttp.decode<DadJokeSlackResponse>(body, SERVICE)
            .attachments.firstOrNull()?.text?.trim().orEmpty()
        if (text.isBlank()) throw HarimuHttpException(ApiErrorKind.INVALID_RESPONSE, SERVICE)
        return Inspiration(text, null, InspirationKind.JOKE, "icanhazdadjoke (icanhazdadjoke.com)")
    }

    private suspend fun catFact(): Inspiration {
        val body = HarimuHttp.getText("https://catfact.ninja/fact", SERVICE)
        val fact = HarimuHttp.decode<CatFactResponse>(body, SERVICE).fact?.trim().orEmpty()
        if (fact.isBlank()) throw HarimuHttpException(ApiErrorKind.INVALID_RESPONSE, SERVICE)
        return Inspiration(fact, null, InspirationKind.FACT, "Cat Facts (catfact.ninja)")
    }

    private suspend fun dogFact(): Inspiration {
        val body = HarimuHttp.getText("https://dogapi.dog/api/v2/facts", SERVICE)
        val fact = HarimuHttp.decode<DogFactsResponse>(body, SERVICE)
            .data.firstOrNull()?.attributes?.body?.trim().orEmpty()
        if (fact.isBlank()) throw HarimuHttpException(ApiErrorKind.INVALID_RESPONSE, SERVICE)
        return Inspiration(fact, null, InspirationKind.FACT, "Dog Facts (dogapi.dog)")
    }

    companion object {
        const val SERVICE = "Inspirasi"
    }
}

@Serializable
private data class AdviceSlipResponse(val slip: AdviceSlipSlip? = null)

@Serializable
private data class AdviceSlipSlip(val advice: String? = null)

@Serializable
private data class ZenQuoteDto(val q: String? = null, val a: String? = null)

@Serializable
private data class JokeApiResponse(val error: Boolean = true, val joke: String? = null)

@Serializable
private data class DadJokeSlackResponse(val attachments: List<DadJokeAttachment> = emptyList())

@Serializable
private data class DadJokeAttachment(val text: String? = null)

@Serializable
private data class CatFactResponse(val fact: String? = null)

@Serializable
private data class DogFactsResponse(val data: List<DogFactItem> = emptyList())

@Serializable
private data class DogFactItem(val attributes: DogFactAttributes? = null)

@Serializable
private data class DogFactAttributes(val body: String? = null)

// ---------------------------------------------------------------------------
// Sepak Bola Jerman (A-07) — OpenLigaDB, tanpa kunci.
// ---------------------------------------------------------------------------

/** Satu pertandingan liga Jerman (skor final hanya bila sudah selesai). */
data class FootballMatch(
    val homeTeam: String,
    val awayTeam: String,
    val homeScore: Int?,
    val awayScore: Int?,
    val isFinished: Boolean,
    val matchDateTime: String,
    val groupName: String,
    val leagueName: String
)

interface OpenLigaDbApi {
    /**
     * Pertandingan satu pekan (`matchday` 1–34) satu musim. `league` =
     * "bl1"/"bl2"/"bl3" (Bundesliga, 2. Bundesliga, 3. Liga); `season` =
     * tahun mulai musim (2025 = musim 2025/26). Hanya liga Jerman yang
     * ditawarkan — cakupan liga lain belum diverifikasi.
     */
    suspend fun matches(league: String, season: Int, matchday: Int): List<FootballMatch>
}

class HttpOpenLigaDbApi : OpenLigaDbApi {

    override suspend fun matches(league: String, season: Int, matchday: Int): List<FootballMatch> {
        val leagueCode = league.trim().lowercase()
        require(leagueCode in LEAGUES) { "Liga tidak dikenal: $league" }
        require(season in 2020..2030) { "Musim harus 2020–2030" }
        require(matchday in 1..34) { "Pekan harus 1–34" }
        val url = HarimuHttp.url(
            "https://api.openligadb.de",
            "getmatchdata",
            leagueCode,
            season.toString(),
            matchday.toString()
        ).toString()
        return OpenLigaDbJson.parse(HarimuHttp.getText(url, SERVICE))
    }

    companion object {
        const val SERVICE = "OpenLigaDB"
        val LEAGUES = setOf("bl1", "bl2", "bl3")
    }
}

object OpenLigaDbJson {

    fun parse(body: String): List<FootballMatch> {
        val matches = HarimuHttp.decode<List<OpenLigaDbMatchDto>>(body, HttpOpenLigaDbApi.SERVICE)
        return matches.mapNotNull { dto ->
            val home = dto.team1?.teamName?.trim().orEmpty()
            val away = dto.team2?.teamName?.trim().orEmpty()
            if (home.isBlank() || away.isBlank()) return@mapNotNull null
            val finalResult = dto.matchResults?.firstOrNull { it.resultName == "Endergebnis" }
            FootballMatch(
                homeTeam = home,
                awayTeam = away,
                homeScore = finalResult?.pointsTeam1,
                awayScore = finalResult?.pointsTeam2,
                isFinished = dto.matchIsFinished,
                matchDateTime = dto.matchDateTime?.trim().orEmpty(),
                groupName = dto.group?.groupName?.trim().orEmpty(),
                leagueName = dto.leagueName?.trim().orEmpty()
            )
        }
    }
}

@Serializable
private data class OpenLigaDbMatchDto(
    val matchID: Int? = null,
    val matchDateTime: String? = null,
    val leagueName: String? = null,
    val leagueSeason: Int? = null,
    val group: OpenLigaDbGroupDto? = null,
    val team1: OpenLigaDbTeamDto? = null,
    val team2: OpenLigaDbTeamDto? = null,
    val matchIsFinished: Boolean = false,
    val matchResults: List<OpenLigaDbResultDto>? = null
)

@Serializable
private data class OpenLigaDbGroupDto(val groupName: String? = null)

@Serializable
private data class OpenLigaDbTeamDto(val teamName: String? = null, val shortName: String? = null)

@Serializable
private data class OpenLigaDbResultDto(
    val resultName: String? = null,
    val pointsTeam1: Int? = null,
    val pointsTeam2: Int? = null
)

// ---------------------------------------------------------------------------
// Formula 1 (A-08) — Jolpica (pengganti Ergast, format Ergast), tanpa kunci.
// ---------------------------------------------------------------------------

/** Satu balapan dalam jadwal musim F1. */
data class F1Race(
    val round: Int,
    val raceName: String,
    val date: String,
    val time: String?,
    val circuitName: String,
    val locality: String,
    val country: String
)

/** Satu baris hasil balapan F1. */
data class F1Result(
    val position: String,
    val driverName: String,
    val driverCode: String?,
    val constructorName: String,
    val grid: String,
    val laps: String,
    val status: String,
    val points: String
)

interface JolpicaApi {
    /** Jadwal satu musim (24 balapan, 2024). */
    suspend fun schedule(season: Int): List<F1Race>

    /** Balapan + hasil satu seri (round 1–24). */
    suspend fun results(season: Int, round: Int): Pair<F1Race, List<F1Result>>
}

class HttpJolpicaApi : JolpicaApi {

    override suspend fun schedule(season: Int): List<F1Race> {
        require(season in 2020..2030) { "Musim harus 2020–2030" }
        val url = HarimuHttp.url("https://api.jolpi.ca", "ergast", "f1", season.toString() + ".json").toString()
        return JolpicaJson.parseSchedule(HarimuHttp.getText(url, SERVICE))
    }

    override suspend fun results(season: Int, round: Int): Pair<F1Race, List<F1Result>> {
        require(season in 2020..2030) { "Musim harus 2020–2030" }
        require(round in 1..24) { "Seri harus 1–24" }
        val url = HarimuHttp.url(
            "https://api.jolpi.ca",
            "ergast",
            "f1",
            season.toString(),
            round.toString(),
            "results.json"
        ).toString()
        return JolpicaJson.parseResults(HarimuHttp.getText(url, SERVICE))
    }

    companion object {
        const val SERVICE = "Jolpica"
    }
}

object JolpicaJson {

    fun parseSchedule(body: String): List<F1Race> {
        val races = HarimuHttp.decode<JolpicaResponse>(body, HttpJolpicaApi.SERVICE)
            .mrData?.raceTable?.races.orEmpty()
        return races.mapNotNull { dto -> toRace(dto) }
    }

    fun parseResults(body: String): Pair<F1Race, List<F1Result>> {
        val race = HarimuHttp.decode<JolpicaResponse>(body, HttpJolpicaApi.SERVICE)
            .mrData?.raceTable?.races?.firstOrNull()
            ?: throw HarimuHttpException(ApiErrorKind.INVALID_RESPONSE, HttpJolpicaApi.SERVICE)
        val f1Race = toRace(race)
            ?: throw HarimuHttpException(ApiErrorKind.INVALID_RESPONSE, HttpJolpicaApi.SERVICE)
        val results = race.results.orEmpty().mapNotNull { dto ->
            val driver = dto.driver ?: return@mapNotNull null
            val name = listOf(driver.givenName, driver.familyName)
                .map { it?.trim().orEmpty() }.filter { it.isNotBlank() }.joinToString(" ")
            if (name.isBlank()) return@mapNotNull null
            F1Result(
                position = dto.position?.trim().orEmpty().ifBlank { dto.positionText?.trim().orEmpty() },
                driverName = name,
                driverCode = dto.code?.trim()?.takeIf { it.isNotBlank() },
                constructorName = dto.constructor?.name?.trim().orEmpty(),
                grid = dto.grid?.trim().orEmpty(),
                laps = dto.laps?.trim().orEmpty(),
                status = dto.status?.trim().orEmpty(),
                points = dto.points?.trim().orEmpty()
            )
        }
        return f1Race to results
    }

    private fun toRace(dto: JolpicaRaceDto): F1Race? {
        val name = dto.raceName?.trim().orEmpty()
        val date = dto.date?.trim().orEmpty()
        if (name.isBlank() || date.isBlank()) return null
        return F1Race(
            round = dto.round?.toIntOrNull() ?: 0,
            raceName = name,
            date = date,
            time = dto.time?.trim()?.takeIf { it.isNotBlank() },
            circuitName = dto.circuit?.circuitName?.trim().orEmpty(),
            locality = dto.circuit?.location?.locality?.trim().orEmpty(),
            country = dto.circuit?.location?.country?.trim().orEmpty()
        )
    }
}

@Serializable
private data class JolpicaResponse(@SerialName("MRData") val mrData: JolpicaMrData? = null)

@Serializable
private data class JolpicaMrData(@SerialName("RaceTable") val raceTable: JolpicaRaceTable? = null)

@Serializable
private data class JolpicaRaceTable(
    val season: String? = null,
    @SerialName("Races") val races: List<JolpicaRaceDto> = emptyList()
)

@Serializable
private data class JolpicaRaceDto(
    val season: String? = null,
    val round: String? = null,
    val raceName: String? = null,
    @SerialName("Circuit") val circuit: JolpicaCircuitDto? = null,
    val date: String? = null,
    val time: String? = null,
    @SerialName("Results") val results: List<JolpicaResultDto>? = null
)

@Serializable
private data class JolpicaCircuitDto(
    val circuitName: String? = null,
    @SerialName("Location") val location: JolpicaLocationDto? = null
)

@Serializable
private data class JolpicaLocationDto(val locality: String? = null, val country: String? = null)

@Serializable
private data class JolpicaResultDto(
    val number: String? = null,
    val position: String? = null,
    val positionText: String? = null,
    val points: String? = null,
    @SerialName("Driver") val driver: JolpicaDriverDto? = null,
    @SerialName("Constructor") val constructor: JolpicaConstructorDto? = null,
    val grid: String? = null,
    val laps: String? = null,
    val status: String? = null
) {
    // `code` ada di dalam Driver (tiga huruf, mis. VER).
    val code: String? get() = driver?.code
}

@Serializable
private data class JolpicaDriverDto(
    val driverId: String? = null,
    val code: String? = null,
    val givenName: String? = null,
    val familyName: String? = null
)

@Serializable
private data class JolpicaConstructorDto(val name: String? = null)

// ---------------------------------------------------------------------------
// Radio Internet (A-09) — Radio Browser, tanpa kunci. Host `www` mengembalikan
// HTML SPA, bukan JSON — pakai host mirror de1/de2/nl1 (verifikasi 2026-12-01).
// ---------------------------------------------------------------------------

/** Satu stasiun radio internet (stream langsung, tanpa unduhan). */
data class RadioStation(
    val stationUuid: String,
    val name: String,
    val streamUrl: String,
    val homepage: String?,
    val favicon: String?,
    val tags: String?,
    val country: String?,
    val language: String?,
    val votes: Int,
    val bitrate: Int,
    val codec: String?,
    val clickCount: Int
)

interface RadioBrowserApi {
    /** Cari stasiun berdasarkan nama (diurutkan suara terbanyak). */
    suspend fun search(query: String, limit: Int = 20): List<RadioStation>

    /** Stasiun dengan suara terbanyak. */
    suspend fun topVoted(limit: Int = 20): List<RadioStation>
}

class HttpRadioBrowserApi : RadioBrowserApi {

    override suspend fun search(query: String, limit: Int): List<RadioStation> {
        require(query.isNotBlank()) { "Kata kunci pencarian tidak boleh kosong" }
        return fetchAll { host -> searchUrl(host, query, limit) }
    }

    override suspend fun topVoted(limit: Int): List<RadioStation> = fetchAll { host ->
        HarimuHttp.url(host, "json", "stations", "topvote", limit.coerceIn(1, 100).toString()).toString()
    }

    /**
     * Coba host mirror satu per satu lewat [ProviderChain]: host `www`
     * mengembalikan HTML SPA (bukan JSON) sehingga selalu gagal parse dan
     * tidak pernah dipakai. Tanpa [ProviderHealthRecorder] — kesehatan
     * mirror tidak dicatat di kartu diagnostik.
     */
    private suspend fun fetchAll(urlForHost: (String) -> String): List<RadioStation> {
        val steps = MIRROR_HOSTS.map { host ->
            FallbackStep(
                providerId = "radio-browser-" + host.removePrefix("https://").substringBefore('.'),
                displayName = SERVICE,
                fetch = { RadioBrowserJson.parse(HarimuHttp.getText(urlForHost(host), SERVICE)) }
            )
        }
        return ProviderChain.run(FUNCTION_ID, steps).getOrThrow().value
    }

    private fun searchUrl(host: String, query: String, limit: Int): String {
        val base = HarimuHttp.url(host, "json", "stations", "search")
        return base.newBuilder()
            .addQueryParameter("name", query.trim())
            .addQueryParameter("hidebroken", "true")
            .addQueryParameter("order", "votes")
            .addQueryParameter("reverse", "true")
            .addQueryParameter("limit", limit.coerceIn(1, 100).toString())
            .build().toString()
    }

    companion object {
        const val SERVICE = "Radio Browser"
        const val FUNCTION_ID = "CORE-24"
        val MIRROR_HOSTS = listOf(
            "https://de1.api.radio-browser.info",
            "https://de2.api.radio-browser.info",
            "https://nl1.api.radio-browser.info"
        )
    }
}

object RadioBrowserJson {

    fun parse(body: String): List<RadioStation> {
        val stations = HarimuHttp.decode<List<RadioBrowserStationDto>>(body, HttpRadioBrowserApi.SERVICE)
        return stations.mapNotNull { dto ->
            val name = dto.name?.trim().orEmpty()
            val streamUrl = dto.urlResolved?.trim().orEmpty()
            if (name.isBlank() || streamUrl.isBlank()) return@mapNotNull null
            RadioStation(
                stationUuid = dto.stationuuid?.trim().orEmpty(),
                name = name,
                streamUrl = streamUrl,
                homepage = dto.homepage?.trim()?.takeIf { it.isNotBlank() },
                favicon = dto.favicon?.trim()?.takeIf { it.isNotBlank() },
                tags = dto.tags?.trim()?.takeIf { it.isNotBlank() },
                country = dto.country?.trim()?.takeIf { it.isNotBlank() },
                language = dto.language?.trim()?.takeIf { it.isNotBlank() },
                votes = dto.votes ?: 0,
                bitrate = dto.bitrate ?: 0,
                codec = dto.codec?.trim()?.takeIf { it.isNotBlank() },
                clickCount = dto.clickcount ?: 0
            )
        }
    }
}

@Serializable
private data class RadioBrowserStationDto(
    val stationuuid: String? = null,
    val name: String? = null,
    @SerialName("url_resolved") val urlResolved: String? = null,
    val homepage: String? = null,
    val favicon: String? = null,
    val tags: String? = null,
    val country: String? = null,
    val language: String? = null,
    val votes: Int? = null,
    val bitrate: Int? = null,
    val codec: String? = null,
    val clickcount: Int? = null
)

// ---------------------------------------------------------------------------
// Lirik Lagu (A-02, Gelombang 2) — azharimm primer + Lyrics.ovh fallback (E-12).
// Keputusan owner K4 (2026-12-01): D — terapkan lirik apa adanya. Risiko
// konten lirik diterima dengan sadar; H-08 mengikat: atribusi provider +
// judul + artis di setiap tampilan, lirik TIDAK PERNAH ditulis ke berkas
// output, tidak ada redistribusi (lihat lyricsTool di DiscoveryTools.kt).
//
// Bukti Fase 2 (respons nyata, docs/public-api-expansion/_work/02-raw/):
// - azharimm search `GET /search?q=Kala Cinta Menggoda` -> 200
//   {"status":true,"data":[{"songId":"-c-chrisye-kala+cinta+menggoda_20227653",
//   "artist":"· Chrisye","songTitle":"Kala Cinta Menggoda",
//   "songLyrics":"<url lyrics di host yang sama>/lyrics/..."}]}
//   (field songLyrics berisi URL cleartext http — itu URL yang dikembalikan
//   provider, BUKAN yang dipanggil aplikasi: aplikasi membangun URL https
//   sendiri dari songId; lyricsUrl disimpan tapi tidak pernah di-fetch.)
//   Perhatikan: field `artist` hasil search diawali "· " (bersihkan lewat
//   [AzharimmLyricsJson.cleanArtist]); detail mengembalikan artist bersih.
// - azharimm detail `GET /lyrics/{songId}` -> 200
//   {"status":true,"data":{"artist":"Chrisye","songTitle":"Kala Cinta Menggoda",
//   "songLyrics":"Sejak jumpa kita pertama\n...","songLyricsArr":[...]}}
// - Lyrics.ovh `GET /v1/Coldplay/Yellow` -> 200
//   {"lyrics":"Look at the stars\nLook how they shine for you\n..."} (978 B).
// azharimm adalah deployment Vercel tunggal (4 deployment saudara tercatat
// mati DEPLOYMENT_NOT_FOUND) — fallback Lyrics.ovh WAJIB, bukan opsional.
// Lisensi kedua provider BELUM TERVERIFIKASI (azharimm: repo publik tanpa
// file LICENSE; Lyrics.ovh: situs tidak menyatakan lisensi/ketentuan) —
// pemakaian API tidak menyalin kode; risiko konten lirik adalah risiko yang
// diterima owner lewat K4. Jangan klaim lisensi apa pun sebelum diverifikasi.
// ---------------------------------------------------------------------------

/** Satu hasil pencarian lirik azharimm (songId + artis + judul). */
data class LyricsSearchResult(val songId: String, val artist: String, val songTitle: String, val lyricsUrl: String?)

/** Lirik lengkap satu lagu + nama provider untuk atribusi (H-08). */
data class LyricsDetail(val artist: String, val songTitle: String, val lyrics: String, val source: String)

interface AzharimmLyricsApi {
    suspend fun search(query: String): List<LyricsSearchResult>
    suspend fun lyrics(songId: String): LyricsDetail
}

class HttpAzharimmLyricsApi(private val baseUrl: String = DEFAULT_BASE_URL) : AzharimmLyricsApi {
    override suspend fun search(query: String): List<LyricsSearchResult> {
        val q = query.trim()
        require(q.isNotEmpty()) { "Kueri lirik tidak boleh kosong" }
        val url = HarimuHttp.url(baseUrl, "search").newBuilder()
            .addQueryParameter("q", q).build().toString()
        return AzharimmLyricsJson.parseSearch(HarimuHttp.getText(url, SERVICE))
    }

    override suspend fun lyrics(songId: String): LyricsDetail {
        val id = songId.trim()
        require(id.isNotEmpty()) { "songId lirik tidak boleh kosong" }
        val url = HarimuHttp.url(baseUrl, "lyrics", id).toString()
        return AzharimmLyricsJson.parseLyrics(HarimuHttp.getText(url, SERVICE))
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://song-lyrics-api-azharimm.vercel.app"
        const val SERVICE = "azharimm"
        const val PROVIDER_ID = "song-lyrics-api-azharimm.vercel.app"
    }
}

interface LyricsOvhApi {
    suspend fun lyrics(artist: String, title: String): LyricsDetail
}

class HttpLyricsOvhApi(private val baseUrl: String = DEFAULT_BASE_URL) : LyricsOvhApi {
    override suspend fun lyrics(artist: String, title: String): LyricsDetail {
        val artistClean = AzharimmLyricsJson.cleanArtist(artist)
        val titleClean = title.trim()
        require(artistClean.isNotEmpty() && titleClean.isNotEmpty()) {
            "Artis dan judul lagu tidak boleh kosong"
        }
        val url = HarimuHttp.url(baseUrl, "v1", artistClean, titleClean).toString()
        return LyricsOvhJson.parse(HarimuHttp.getText(url, SERVICE), artistClean, titleClean)
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://api.lyrics.ovh"
        const val SERVICE = "Lyrics.ovh"
        const val PROVIDER_ID = "api.lyrics.ovh"
    }
}

object AzharimmLyricsJson {
    fun parseSearch(body: String): List<LyricsSearchResult> {
        val response = HarimuHttp.decode<AzharimmSearchResponse>(body, HttpAzharimmLyricsApi.SERVICE)
        if (!response.status) return emptyList()
        return response.data.orEmpty().mapNotNull { item ->
            val id = item.songId.orEmpty().trim()
            val title = item.songTitle.orEmpty().trim()
            if (id.isBlank() || title.isBlank()) {
                null
            } else {
                LyricsSearchResult(
                    songId = id,
                    artist = item.artist.orEmpty().trim(),
                    songTitle = title,
                    lyricsUrl = item.songLyrics?.trim()?.takeIf { it.isNotBlank() }
                )
            }
        }
    }

    fun parseLyrics(body: String): LyricsDetail {
        val response = HarimuHttp.decode<AzharimmLyricsResponse>(body, HttpAzharimmLyricsApi.SERVICE)
        val data = response.data
        val lyrics = data?.songLyrics.orEmpty().trim()
        if (!response.status || data == null || lyrics.isBlank()) {
            throw HarimuHttpException(ApiErrorKind.INVALID_RESPONSE, HttpAzharimmLyricsApi.SERVICE)
        }
        return LyricsDetail(
            artist = data.artist.orEmpty().trim(),
            songTitle = data.songTitle.orEmpty().trim(),
            lyrics = lyrics,
            source = HttpAzharimmLyricsApi.SERVICE
        )
    }

    /**
     * Hasil search azharimm mengawali nama artis dengan "· " (bukti Fase 2:
     * "· Chrisye", sedangkan detail mengembalikan "Chrisye" bersih).
     * Bersihkan sebelum dipakai sebagai input Lyrics.ovh (yang butuh artis
     * persis) dan sebelum ditampilkan sebagai atribusi.
     */
    fun cleanArtist(raw: String): String = raw.trim().trimStart('·').trim()
}

object LyricsOvhJson {
    fun parse(body: String, artist: String, title: String): LyricsDetail {
        val response = HarimuHttp.decode<LyricsOvhResponse>(body, HttpLyricsOvhApi.SERVICE)
        val lyrics = response.lyrics.orEmpty().trim()
        if (lyrics.isBlank()) {
            throw HarimuHttpException(ApiErrorKind.INVALID_RESPONSE, HttpLyricsOvhApi.SERVICE)
        }
        return LyricsDetail(
            artist = artist.trim(),
            songTitle = title.trim(),
            lyrics = lyrics,
            source = HttpLyricsOvhApi.SERVICE
        )
    }
}

@Serializable
private data class AzharimmSearchResponse(val status: Boolean = false, val data: List<AzharimmSearchItem>? = null)

@Serializable
private data class AzharimmSearchItem(
    @SerialName("songId") val songId: String? = null,
    @SerialName("artist") val artist: String? = null,
    @SerialName("songTitle") val songTitle: String? = null,
    @SerialName("songLyrics") val songLyrics: String? = null
)

@Serializable
private data class AzharimmLyricsResponse(val status: Boolean = false, val data: AzharimmLyricsData? = null)

@Serializable
private data class AzharimmLyricsData(
    @SerialName("artist") val artist: String? = null,
    @SerialName("songTitle") val songTitle: String? = null,
    @SerialName("songLyrics") val songLyrics: String? = null,
    @SerialName("songLyricsArr") val songLyricsArr: List<String>? = null
)

@Serializable
private data class LyricsOvhResponse(
    @SerialName("lyrics") val lyrics: String? = null,
    @SerialName("error") val error: String? = null
)
