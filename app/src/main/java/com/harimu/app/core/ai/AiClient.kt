package com.harimu.app.core.ai

import com.harimu.app.core.data.SettingsRepository
import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.HarimuHttpClientFactory
import com.harimu.app.core.network.HttpProfile
import com.harimu.app.core.network.NetworkPolicy
import java.io.File
import java.io.IOException
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resumeWithException
import kotlin.math.min
import kotlin.math.pow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okio.BufferedSink

/** Error terstruktur dari AI Gateway: {code, message, retryable}. */
class AiException(
    val code: String,
    override val message: String,
    val retryable: Boolean = false,
    val retryAfterSec: Long? = null,
    val httpStatus: Int = 0
) : Exception(message) {

    val isQuota: Boolean get() = code == "quota_exceeded"
    val isNotConfigured: Boolean get() = code == "ai_not_configured"

    fun userMessage(isEnglish: Boolean): String = when (code) {
        "ai_not_configured" -> if (isEnglish) {
            "AI gateway URL is not set (Settings → AI Gateway)."
        } else {
            "URL AI Gateway belum diatur (Pengaturan → AI Gateway)."
        }
        "quota_exceeded" -> if (isEnglish) {
            "Daily AI quota is used up. Try again tomorrow or reduce usage."
        } else {
            "Kuota AI harian habis. Coba lagi besok atau kurangi pemakaian."
        }
        "rate_limited" -> if (isEnglish) {
            "Too many requests. Wait ${retryAfterSec ?: 30}s and retry."
        } else {
            "Terlalu banyak permintaan. Tunggu ${retryAfterSec ?: 30} detik lalu coba lagi."
        }
        "provider_not_configured" -> if (isEnglish) {
            "The gateway has no provider key for this feature (server configuration)."
        } else {
            "Gateway belum punya kunci provider untuk fitur ini (konfigurasi server)."
        }
        "unauthorized" -> if (isEnglish) {
            "Install token rejected. Reconnect the gateway."
        } else {
            "Token instal ditolak. Hubungkan ulang gateway."
        }
        // R-22: kode tak dikenal memakai pesan generik (bukan pesan mentah
        // server, bukan crash, bukan pesan kosong).
        else -> if (isEnglish) {
            "The AI service failed (code: $code). Try again."
        } else {
            "Layanan AI gagal (kode: $code). Coba lagi."
        }
    }
}

data class AiTextResult(val text: String, val mock: Boolean, val quotaRemaining: Int?)

/** Pesan chat dengan peran (system/user/assistant) dan isi konten. */
data class AiMessage(val role: String, val content: String)

data class AiQuota(val used: Int, val limit: Int, val resetsInSec: Long)

data class AiVideoJob(val jobId: String, val mock: Boolean, val pollAfterSec: Int)

data class AiVideoStatus(
    val status: String,
    val progress: Int,
    val downloadUrl: String?,
    val mime: String?,
    val error: String?,
    val mock: Boolean
) {
    val isDone: Boolean get() = status == "done"
    val isFailed: Boolean get() = status == "failed"
}

data class AiBinary(val bytes: ByteArray, val mime: String, val mock: Boolean, val quotaRemaining: Int?)

/** Hasil cuaca dari gateway. */
data class AiWeatherResult(
    val temperature: Double,
    val condition: String,
    val location: String,
    val mock: Boolean,
    val quotaRemaining: Int?
)

/** Hasil geocode dari gateway (`GET /v1/geocode`, Open-Meteo, CC BY 4.0). */
data class AiGeocodeResult(
    val name: String,
    val label: String,
    val latitude: Double,
    val longitude: Double,
    val country: String,
    val admin1: String,
    val timezone: String,
    val mock: Boolean,
    val quotaRemaining: Int?
)

/** Kurs referensi (Frankfurter/bank sentral) dari gateway. */
data class AiRatesResult(
    val base: String,
    val date: String,
    val rates: Map<String, Double>,
    val source: String,
    val mock: Boolean,
    val quotaRemaining: Int?
)

data class AiDictionaryDefinition(val definition: String, val example: String?)

/** Satu makna kamus v2 (C-09): definisi berisi contoh + sinonim/antonim. */
data class AiDictionaryMeaning(
    val partOfSpeech: String,
    val definitions: List<AiDictionaryDefinition>,
    val synonyms: List<String> = emptyList(),
    val antonyms: List<String> = emptyList()
)

/**
 * Definisi kamus (Wiktionary via dictionaryapi.dev) dari gateway — kontrak v2
 * (C-09): sinonim, antonim, contoh, dan URL audio pengucapan tidak lagi
 * dibuang gateway. `totalDefinitions`/`truncated` memberi tahu bila definisi
 * dipotong (maks 3 per makna, maks 4 makna).
 */
data class AiDictionaryResult(
    val word: String,
    val phonetic: String?,
    val audioUrl: String?,
    val meanings: List<AiDictionaryMeaning>,
    val source: String,
    val totalDefinitions: Int,
    val truncated: Boolean,
    val mock: Boolean,
    val quotaRemaining: Int?
)

/** Bahasa hasil cek tata bahasa (G2-F) — nama + kode dari LanguageTool. */
data class AiGrammarLanguage(val name: String, val code: String, val confidence: Double? = null)

/** Satu temuan tata bahasa/ejaan (G2-F): posisi dalam teks + saran. */
data class AiGrammarMatch(
    val ruleId: String,
    val message: String,
    val shortMessage: String?,
    val replacements: List<String>,
    val offset: Int,
    val length: Int,
    val context: String,
    val contextOffset: Int,
    val sentence: String?
)

/**
 * Hasil cek tata bahasa dari gateway (`POST /v1/grammar-check`, G2-F) —
 * bentuk ternormalisasi yang sama dipakai adapter langsung
 * (`HttpDirectLanguageToolApi`) agar UI tidak perlu membedakan sumber.
 * `totalMatches`/`truncated` memberi tahu bila temuan dipotong (maks 100).
 */
data class AiGrammarResult(
    val language: AiGrammarLanguage,
    val detectedLanguage: AiGrammarLanguage?,
    val matches: List<AiGrammarMatch>,
    val totalMatches: Int,
    val truncated: Boolean,
    val mock: Boolean,
    val quotaRemaining: Int?
)

/**
 * Satu lagu dari katalog iTunes (G2-G): hanya metadata TEKS — tanpa
 * artwork/preview (ketentuan Apple: konten promosi hanya untuk mempromosikan
 * konten toko, tidak boleh diunduh/disematkan — lihat
 * `backend/ai-gateway/src/providers/music.ts`).
 */
data class AiMusicTrack(
    val trackName: String,
    val artistName: String,
    val collectionName: String,
    val genre: String,
    val releaseYear: Int?,
    val trackNumber: Int?,
    val trackCount: Int?,
    val discNumber: Int?,
    val discCount: Int?,
    val durationMs: Long?,
    val trackId: Long?,
    val collectionId: Long?
)

/**
 * Hasil pencarian metadata musik dari gateway (`POST /v1/music-search`,
 * G2-G) — bentuk ternormalisasi yang sama dipakai adapter langsung
 * (`HttpDirectItunesApi`) agar UI tidak perlu membedakan sumber.
 */
data class AiMusicSearchResult(
    val term: String,
    val country: String,
    val tracks: List<AiMusicTrack>,
    val totalResults: Int,
    val truncated: Boolean,
    val mock: Boolean,
    val quotaRemaining: Int?
)

/**
 * Metadata satu negara dari World Bank (G2-H): nama, kode, kawasan,
 * tingkat pendapatan, ibu kota, koordinat — dari endpoint
 * `/v2/country/{code}` (REST Countries TIDAK dipakai; v5 butuh kunci).
 */
data class AiCountryMeta(
    val code: String,
    val name: String,
    val iso3: String,
    val region: String,
    val incomeLevel: String,
    val capital: String,
    val longitude: Double?,
    val latitude: Double?
)

/** Satu observasi tahunan indikator (nilai null = tahun tanpa data). */
data class AiCountryIndicatorValue(val year: Int, val value: Double?)

/** Satu indikator WDI dengan deret tahunan (terbaru dulu). */
data class AiCountryIndicator(
    val code: String,
    val name: String,
    val unit: String,
    val values: List<AiCountryIndicatorValue>
)

/**
 * Hasil data negara dari gateway (`POST /v1/country-data`, G2-H) —
 * bentuk ternormalisasi yang sama dipakai adapter langsung
 * (`HttpDirectWorldBankApi`) agar UI tidak perlu membedakan sumber.
 */
data class AiCountryDataResult(
    val country: AiCountryMeta,
    val indicators: List<AiCountryIndicator>,
    val mock: Boolean,
    val quotaRemaining: Int?
)

/** Satu frame radar RainViewer dari gateway (G3-B) — cermin RadarFrame (core.map). */
data class AiRadarFrame(val path: String, val time: Long)

/**
 * Hasil radar dari gateway (`POST /v1/radar-frames`, G3-B) — bentuk
 * ternormalisasi yang sama dengan `HttpDirectRainViewerApi`.
 */
data class AiRadarFramesResult(
    val host: String,
    val generated: Long,
    val past: List<AiRadarFrame>,
    val nowcast: List<AiRadarFrame>,
    val mock: Boolean,
    val quotaRemaining: Int?
)

/** Satu state pesawat dari gateway (G3-B) — cermin FlightState (core.map). */
data class AiFlightState(
    val icao24: String,
    val callsign: String,
    val originCountry: String,
    val longitude: Double,
    val latitude: Double,
    val baroAltitude: Double?,
    val onGround: Boolean,
    val velocity: Double?,
    val trueTrack: Double?,
    val verticalRate: Double?,
    val geoAltitude: Double?,
    val squawk: String
)

/**
 * Hasil penerbangan dari gateway (`POST /v1/flight-states`, G3-B) —
 * bentuk ternormalisasi yang sama dengan `HttpDirectOpenSkyApi`
 * (array posisi OpenSky sudah dipetakan ke objek bernama di server).
 */
data class AiFlightStatesResult(
    val states: List<AiFlightState>,
    val serverTime: Long,
    val mock: Boolean,
    val quotaRemaining: Int?
)

/**
 * Klien AI Gateway (FASE 11).
 *
 * - Kunci provider tidak pernah ada di sini; klien hanya memegang token instal per perangkat.
 * - Retry eksponensial hanya untuk error `retryable`, menghormati `retry-after` (maks 30 detik).
 * - Unggahan melaporkan progres per 64 KB, dan pembatalan coroutine membatalkan panggilan HTTP.
 * - Semua hasil membawa flag `mock` supaya UI/katalog bisa jujur soal asal output.
 * - Transport memakai factory bersama (F-8, C-01 §9): profil gateway per kelas
 *   operasi — teks 30/60 dtk (bukan lagi 300 dtk untuk kamus/kurs, D11),
 *   biner 180/300 dtk, job 30/60 dtk. Retry interceptor factory DIMATIKAN di
 *   sini karena `execute()` sudah punya retry sendiri; auth/token/retry tidak berubah.
 *
 * Seam test (Fase 13): tiga klien OkHttp bisa diinjeksi lewat konstruktor;
 * `null` (default) memakai factory seperti biasa — pemakaian produksi
 * `AiClient(settings)` tidak berubah perilakunya.
 */
class AiClient(
    private val settings: SettingsRepository,
    textClient: OkHttpClient? = null,
    binaryClient: OkHttpClient? = null,
    jobClient: OkHttpClient? = null
) {

    /** `Json` bersama (C-01 §6) — konfigurasinya identik dengan instance lama. */
    private val json: Json get() = HarimuHttp.json

    private val textHttp = textClient ?: HarimuHttpClientFactory.create(HttpProfile.GATEWAY_TEXT, enableRetry = false)
    private val binaryHttp =
        binaryClient ?: HarimuHttpClientFactory.create(HttpProfile.GATEWAY_BINARY, enableRetry = false)
    private val jobHttp = jobClient ?: HarimuHttpClientFactory.create(HttpProfile.GATEWAY_JOB, enableRetry = false)

    private val cachedTokenLock = Any()
    private var cachedToken: String? = null
    private var cachedTokenExpiresAt: Long = 0L

    // ------------------------------------------------------------ konfigurasi

    suspend fun configuredUrl(): String = settings.current().aiGatewayUrl.trim().trimEnd('/')

    suspend fun isConfigured(): Boolean = configuredUrl().isNotBlank()

    suspend fun hasUploadConsent(): Boolean = settings.aiUploadConsent()

    suspend fun grantUploadConsent() = settings.setAiUploadConsent(true)

    suspend fun setGatewayUrl(url: String) = settings.setAiGatewayUrl(url)

    private suspend fun requireBaseUrl(): String {
        val url = configuredUrl()
        if (url.isBlank()) {
            throw AiException(
                "ai_not_configured",
                "URL AI Gateway belum diatur. Buka Pengaturan → AI Gateway dan tempel URL Worker."
            )
        }
        if (!url.startsWith("https://") && !url.startsWith("http://10.0.2.2")) {
            throw AiException(
                "ai_not_configured",
                "URL AI Gateway harus https:// (atau http://10.0.2.2 untuk emulator)."
            )
        }
        return url
    }

    // ----------------------------------------------------------------- token

    private suspend fun installId(): String = settings.aiInstallId()

    suspend fun ensureToken(forceRefresh: Boolean = false): String {
        val base = requireBaseUrl()
        val nowSec = System.currentTimeMillis() / 1000
        synchronized(cachedTokenLock) {
            val token = cachedToken
            if (!forceRefresh && token != null && cachedTokenExpiresAt - 60 > nowSec) return token
        }
        if (!forceRefresh) {
            val (storedToken, storedExpires) = settings.aiToken()
            if (storedToken.isNotBlank() && storedExpires - 60 > nowSec) {
                synchronized(cachedTokenLock) {
                    cachedToken = storedToken
                    cachedTokenExpiresAt = storedExpires
                }
                return storedToken
            }
        }
        val body = """{"installId":"${installId()}"}"""
            .toRequestBody(JSON_MEDIA)
        val request = Request.Builder()
            .url("$base/v1/install")
            .post(body)
            .build()
        val response = execute(request)
        val payload = response.use { readJsonObject(it, "install") }
        val token = payload.string("token")
            ?: throw AiException("bad_response", "Gateway tidak mengembalikan token instal")
        val expiresAt = payload.long("expiresAt") ?: (nowSec + 3600)
        settings.saveAiToken(token, expiresAt)
        synchronized(cachedTokenLock) {
            cachedToken = token
            cachedTokenExpiresAt = expiresAt
        }
        return token
    }

    suspend fun forgetToken() {
        settings.clearAiToken()
        synchronized(cachedTokenLock) {
            cachedToken = null
            cachedTokenExpiresAt = 0L
        }
    }

    // --------------------------------------------------------------- request

    private suspend fun execute(request: Request, profile: HttpProfile = HttpProfile.GATEWAY_TEXT): Response {
        // Pre-check (F-4/F-8): offline → gagal cepat tanpa menunggu timeout.
        // `null` = konektivitas belum di-init (tes) — lanjutkan tanpa pre-check.
        if (HarimuHttp.isOnline() == false) {
            throw AiException(
                "network_error",
                "Tidak dapat menghubungi AI Gateway: perangkat sedang offline",
                retryable = true
            )
        }
        val client = when (profile) {
            HttpProfile.GATEWAY_BINARY -> binaryHttp
            HttpProfile.GATEWAY_JOB -> jobHttp
            else -> textHttp
        }
        var attempt = 0
        while (true) {
            currentCoroutineContext().ensureActive()
            val response = try {
                blockingCall(request, client)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (io: IOException) {
                if (attempt < MAX_RETRIES) {
                    delay(backoffMs(attempt))
                    attempt += 1
                    continue
                }
                throw AiException(
                    "network_error",
                    "Tidak dapat menghubungi AI Gateway: ${io.message ?: "koneksi gagal"}",
                    retryable = true
                )
            }
            if (response.isSuccessful) return response
            val error = parseError(response)
            response.close()
            if (error.retryable && attempt < MAX_RETRIES) {
                val waitMs = (error.retryAfterSec ?: backoffSec(attempt)).coerceIn(1, 30) * 1000
                delay(waitMs)
                attempt += 1
                continue
            }
            throw error
        }
    }

    /**
     * Panggilan di IO dengan pembatalan: coroutine cancel → call.cancel().
     *
     * Pola resmi (F4, sama seperti CloudUploader): `suspendCancellableCoroutine`
     * + `invokeOnCancellation`. Pola lama (`invokeOnCompletion` pada Job)
     * hanya jalan saat job SELESAI, sehingga `call.cancel()` tidak pernah
     * dipanggil selama `call.execute()` masih terblokir menunggu server.
     */
    private suspend fun blockingCall(request: Request, client: OkHttpClient): Response = withContext(Dispatchers.IO) {
        suspendCancellableCoroutine { cont ->
            val call = client.newCall(request)
            cont.invokeOnCancellation { runCatching { call.cancel() } }
            try {
                val response = call.execute()
                // Bila coroutine sudah dibatalkan tepat saat respons tiba,
                // resume diabaikan — tutup respons agar socket tidak bocor.
                cont.resume(response) { response.close() }
            } catch (io: IOException) {
                // Bila dibatalkan, cont sudah tidak aktif: resumeWithException
                // diabaikan dan CancellationException yang merambat (benar).
                cont.resumeWithException(io)
            }
        }
    }

    private suspend fun authed(
        path: String,
        method: String = "GET",
        bodyFactory: (() -> RequestBody)? = null,
        profile: HttpProfile = HttpProfile.GATEWAY_TEXT
    ): Response {
        val base = requireBaseUrl()
        var token = ensureToken()
        // C-16: satu UUID per intent POST — dipakai ulang pada retry
        // IOException (request yang sama) maupun rebuild pasca-refresh 401
        // (build ulang). GET tidak membawa kunci.
        val idempotencyKey = if (method == "POST") UUID.randomUUID().toString() else null
        fun build(currentToken: String): Request {
            val builder = Request.Builder()
                .url("$base$path")
                .header("authorization", "Bearer $currentToken")
                .header("accept", "application/json, audio/*, image/*")
            if (idempotencyKey != null) builder.header("Idempotency-Key", idempotencyKey)
            val body = bodyFactory?.invoke()
            when (method) {
                "GET" -> builder.get()
                "POST" -> builder.post(body ?: EMPTY_BODY)
                else -> builder.method(method, body ?: EMPTY_BODY)
            }
            return builder.build()
        }
        return try {
            execute(build(token), profile)
        } catch (unauthorized: AiException) {
            // execute() melempar AiException untuk semua non-2xx, jadi 401
            // tidak pernah sampai sebagai Response — cabang lama
            // `if (response.code == 401)` adalah dead code. Tangkap di sini,
            // refresh token sekali, ulangi dengan kunci yang sama.
            if (unauthorized.httpStatus != 401 && unauthorized.code != "unauthorized") {
                throw unauthorized
            }
            token = ensureToken(forceRefresh = true)
            execute(build(token), profile)
        }
    }

    // ---------------------------------------------------------------- health

    suspend fun health(): JsonObject {
        val base = requireBaseUrl()
        val response = execute(Request.Builder().url("$base/v1/health").get().build())
        return response.use { readJsonObject(it, "health") }
    }

    suspend fun quota(): AiQuota {
        val payload = authed("/v1/quota").use { readJsonObject(it, "quota") }
        return AiQuota(
            used = payload.int("used") ?: 0,
            limit = payload.int("limit") ?: 0,
            resetsInSec = payload.long("resetsInSec") ?: 0L
        )
    }

    // --------------------------------------------------------------- fitur

    suspend fun textToSpeech(
        text: String,
        voice: Int,
        language: String? = null,
        onUploadProgress: (Long, Long) -> Unit = { _, _ -> }
    ): AiBinary {
        val body = buildString {
            append("{\"text\":").append(jsonString(text))
            append(",\"voice\":").append(voice.coerceIn(1, 5))
            if (!language.isNullOrBlank()) append(",\"language\":").append(jsonString(language))
            append("}")
        }
        val requestBody = body.toRequestBody(JSON_MEDIA)
        onUploadProgress(0, body.toByteArray().size.toLong())
        val response = authed("/v1/text-to-speech", "POST", { requestBody }, HttpProfile.GATEWAY_BINARY)
        return response.use { toBinary(it, onUploadProgress) }
    }

    suspend fun generateImage(prompt: String, size: String = "1024x1024"): AiBinary {
        val body = """{"prompt":${jsonString(prompt)},"size":${jsonString(size)}}"""
            .toRequestBody(JSON_MEDIA)
        val response = authed("/v1/image-generate", "POST", { body }, HttpProfile.GATEWAY_BINARY)
        return response.use { toBinary(it) }
    }

    suspend fun editImage(
        operation: String,
        bytes: ByteArray,
        mime: String,
        prompt: String = "",
        onUploadProgress: (Long, Long) -> Unit = { _, _ -> }
    ): AiBinary {
        val response = authed("/v1/image-edit/$operation", "POST", {
            MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("image", "input.png", ProgressRequestBody(bytes, mime, onUploadProgress))
                .addFormDataPart("prompt", prompt)
                .build()
        }, HttpProfile.GATEWAY_BINARY)
        return response.use { toBinary(it) }
    }

    suspend fun analyzeImage(
        bytes: ByteArray,
        mime: String,
        question: String,
        onUploadProgress: (Long, Long) -> Unit = { _, _ -> }
    ): AiTextResult {
        val response = authed("/v1/image-analyze", "POST", {
            MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("image", "input.png", ProgressRequestBody(bytes, mime, onUploadProgress))
                .addFormDataPart("question", question)
                .build()
        }, HttpProfile.GATEWAY_BINARY)
        val payload = response.use { readJsonObject(it, "image-analyze") }
        return AiTextResult(
            text = payload.string("text").orEmpty(),
            mock = payload.boolean("mock") ?: false,
            quotaRemaining = payload.int("quotaRemaining")
        )
    }

    suspend fun speechToText(
        bytes: ByteArray,
        mime: String,
        language: String? = null,
        onUploadProgress: (Long, Long) -> Unit = { _, _ -> }
    ): AiTextResult {
        val response = authed("/v1/speech-to-text", "POST", {
            val builder = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("audio", "audio.wav", ProgressRequestBody(bytes, mime, onUploadProgress))
            if (!language.isNullOrBlank()) builder.addFormDataPart("language", language)
            builder.build()
        }, HttpProfile.GATEWAY_BINARY)
        val payload = response.use { readJsonObject(it, "speech-to-text") }
        return AiTextResult(
            text = payload.string("text").orEmpty(),
            mock = payload.boolean("mock") ?: false,
            quotaRemaining = payload.int("quotaRemaining")
        )
    }

    suspend fun chat(messages: List<AiMessage>, maxTokens: Int? = null, temperature: Double? = null): AiTextResult {
        val body = buildString {
            append("{\"messages\":[")
            messages.joinToString(separator = ",") { m ->
                "{\"role\":${jsonString(m.role)},\"content\":${jsonString(m.content)}}"
            }
            append("]")
            maxTokens?.let { append(",\"maxTokens\":$it") }
            temperature?.let { append(",\"temperature\":$it") }
            append("}")
        }
        val requestBody = body.toRequestBody(JSON_MEDIA)
        val response = authed("/v1/chat", "POST", { requestBody })
        return response.use {
            val payload = readJsonObject(it, "chat")
            AiTextResult(
                text = payload.string("text").orEmpty(),
                mock = payload.boolean("mock") ?: false,
                quotaRemaining = payload.int("quotaRemaining")
            )
        }
    }

    suspend fun translate(text: String, targetLang: String = "id", sourceLang: String? = null): AiTextResult {
        val body = buildString {
            append("{\"text\":").append(jsonString(text))
            append(",\"targetLang\":").append(jsonString(targetLang))
            if (!sourceLang.isNullOrBlank()) append(",\"sourceLang\":").append(jsonString(sourceLang))
            append("}")
        }
        val requestBody = body.toRequestBody(JSON_MEDIA)
        val response = authed("/v1/translate", "POST", { requestBody })
        return response.use {
            val payload = readJsonObject(it, "translate")
            AiTextResult(
                text = payload.string("text").orEmpty(),
                mock = payload.boolean("mock") ?: false,
                quotaRemaining = payload.int("quotaRemaining")
            )
        }
    }

    suspend fun weather(latitude: Double, longitude: Double): AiWeatherResult {
        val response = authed("/v1/weather?lat=$latitude&lon=$longitude", "GET")
        return response.use { readWeather(it) }
    }

    /** Cuaca berdasarkan nama tempat; gateway melakukan geocoding Open-Meteo. */
    suspend fun weatherAtPlace(place: String): AiWeatherResult {
        val encoded = URLEncoder.encode(place.trim(), "UTF-8")
        val response = authed("/v1/weather?q=$encoded", "GET")
        return response.use { readWeather(it) }
    }

    /**
     * Geocode nama tempat via gateway (E-08, `GET /v1/geocode`): hasil pertama
     * Open-Meteo, cache KV 30 hari di server. Dipakai rantai geocode sebelum
     * jatuh ke Nominatim langsung.
     */
    suspend fun geocode(place: String, language: String = "id"): AiGeocodeResult {
        val encoded = URLEncoder.encode(place.trim(), "UTF-8")
        val lang = language.trim().lowercase().takeIf { it.length == 2 } ?: "id"
        val response = authed("/v1/geocode?q=$encoded&lang=$lang", "GET")
        return response.use {
            val payload = readJsonObject(it, "geocode")
            AiGeocodeResult(
                name = payload.string("name").orEmpty(),
                label = payload.string("label").orEmpty(),
                latitude = payload["latitude"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                longitude = payload["longitude"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                country = payload.string("country").orEmpty(),
                admin1 = payload.string("admin1").orEmpty(),
                timezone = payload.string("timezone").orEmpty(),
                mock = payload.boolean("mock") ?: false,
                quotaRemaining = payload.int("quotaRemaining")
            )
        }
    }

    private suspend fun readWeather(response: Response): AiWeatherResult {
        val payload = readJsonObject(response, "weather")
        val temperature = payload["temperature"]?.jsonPrimitive?.doubleOrNull
            ?: payload.long("temperature")?.toDouble()
            ?: 0.0
        return AiWeatherResult(
            temperature = temperature,
            condition = payload.string("condition").orEmpty(),
            location = payload.string("location").orEmpty(),
            mock = payload.boolean("mock") ?: false,
            quotaRemaining = payload.int("quotaRemaining")
        )
    }

    /** Kurs referensi harian; `targets` maksimal 8 kode ISO-4217. */
    suspend fun exchangeRates(base: String, targets: List<String>): AiRatesResult {
        val baseCode = base.trim().uppercase(Locale.US)
        val symbols = targets
            .map { it.trim().uppercase(Locale.US) }
            .filter { it.isNotBlank() && it != baseCode }
            .distinct()
            .joinToString(",")
        require(symbols.isNotEmpty()) { "Pilih minimal satu mata uang tujuan yang berbeda" }
        val response = authed("/v1/rates?base=$baseCode&symbols=$symbols", "GET")
        return response.use {
            val payload = readJsonObject(it, "rates")
            val rates = payload["rates"]?.jsonObject
                ?.mapNotNull { (code, value) -> value.jsonPrimitive.doubleOrNull?.let { rate -> code to rate } }
                ?.toMap()
                ?: emptyMap()
            AiRatesResult(
                base = payload.string("base") ?: baseCode,
                date = payload.string("date").orEmpty(),
                rates = rates,
                source = payload.string("source").orEmpty(),
                mock = payload.boolean("mock") ?: false,
                quotaRemaining = payload.int("quotaRemaining")
            )
        }
    }

    /**
     * Definisi kamus; bahasa yang didukung gateway: en, hi, es, fr, ja, ru, de, it, ko, pt, ar, tr.
     * Kontrak v2 (C-09): definisi membawa contoh, makna membawa sinonim/antonim,
     * hasil membawa URL audio + penanda pemotongan. Parser toleran terhadap
     * bentuk v1 (definisi string polos) agar tidak pecah bila gateway belum
     * ter-deploy ulang saat rilis bertahap.
     */
    suspend fun dictionary(word: String, language: String = "en"): AiDictionaryResult {
        val encodedWord = URLEncoder.encode(word.trim(), "UTF-8")
        val encodedLang = URLEncoder.encode(language.trim(), "UTF-8")
        val response = authed("/v1/dictionary?word=$encodedWord&lang=$encodedLang", "GET")
        return response.use {
            val payload = readJsonObject(it, "dictionary")
            val meanings = payload["meanings"]?.jsonArray?.mapNotNull { element ->
                val obj = element.jsonObject
                val definitions = obj["definitions"]?.jsonArray
                    ?.mapNotNull { definitionElement ->
                        val definitionObj = definitionElement as? JsonObject
                        if (definitionObj != null) {
                            val text = definitionObj.string("definition").orEmpty().trim()
                            if (text.isBlank()) {
                                null
                            } else {
                                AiDictionaryDefinition(
                                    definition = text,
                                    example = definitionObj.string("example")?.trim()?.ifBlank { null }
                                )
                            }
                        } else {
                            // Bentuk v1: definisi berupa string polos.
                            val text = definitionElement.jsonPrimitive.contentOrNull.orEmpty().trim()
                            if (text.isBlank()) null else AiDictionaryDefinition(definition = text, example = null)
                        }
                    }
                    ?.filter { it.definition.isNotBlank() }
                    ?: emptyList()
                if (definitions.isEmpty()) {
                    null
                } else {
                    AiDictionaryMeaning(
                        partOfSpeech = obj.string("partOfSpeech").orEmpty(),
                        definitions = definitions,
                        synonyms = obj["synonyms"]?.jsonArray
                            ?.mapNotNull { item -> item.jsonPrimitive.contentOrNull?.trim() }
                            ?.filter { it.isNotBlank() }
                            ?: emptyList(),
                        antonyms = obj["antonyms"]?.jsonArray
                            ?.mapNotNull { item -> item.jsonPrimitive.contentOrNull?.trim() }
                            ?.filter { it.isNotBlank() }
                            ?: emptyList()
                    )
                }
            } ?: emptyList()
            val totalDefinitions = payload.int("totalDefinitions")
                ?: meanings.sumOf { it.definitions.size }
            AiDictionaryResult(
                word = payload.string("word").orEmpty(),
                phonetic = payload.string("phonetic"),
                audioUrl = payload.string("audioUrl")?.trim()?.ifBlank { null },
                meanings = meanings,
                source = payload.string("source").orEmpty(),
                totalDefinitions = totalDefinitions,
                truncated = payload.boolean("truncated") ?: false,
                mock = payload.boolean("mock") ?: false,
                quotaRemaining = payload.int("quotaRemaining")
            )
        }
    }

    /**
     * Cek tata bahasa (`POST /v1/grammar-check`, G2-F): satu panggilan =
     * satu teks (maks 20.000 karakter — teks lebih panjang dipecah di
     * [GatewayGrammarCheckApi], bukan di sini, seperti `dictionary()` yang
     * tidak pernah memecah kata). Bahasa `id` ditolak gateway dengan 400
     * (provider tidak mendukungnya) — daftar bahasa yang ditawarkan dijaga
     * di [GRAMMAR_SUPPORTED_LANGUAGES].
     */
    suspend fun grammarCheck(text: String, language: String = "en-US"): AiGrammarResult {
        val body = buildString {
            append("{\"text\":").append(jsonString(text))
            append(",\"language\":").append(jsonString(language))
            append("}")
        }
        val requestBody = body.toRequestBody(JSON_MEDIA)
        val response = authed("/v1/grammar-check", "POST", { requestBody })
        return response.use {
            val payload = readJsonObject(it, "grammar-check")
            AiGrammarResult(
                language = payload["language"]?.jsonObject?.let { lang ->
                    AiGrammarLanguage(
                        name = lang.string("name").orEmpty(),
                        code = lang.string("code").orEmpty()
                    )
                } ?: AiGrammarLanguage(name = language, code = language),
                detectedLanguage = payload["detectedLanguage"]?.jsonObject?.let { detected ->
                    AiGrammarLanguage(
                        name = detected.string("name").orEmpty(),
                        code = detected.string("code").orEmpty(),
                        confidence = detected["confidence"]?.jsonPrimitive?.doubleOrNull
                    )
                },
                matches = payload["matches"]?.jsonArray?.mapNotNull { element ->
                    val obj = element as? JsonObject ?: return@mapNotNull null
                    AiGrammarMatch(
                        ruleId = obj.string("ruleId").orEmpty(),
                        message = obj.string("message").orEmpty(),
                        shortMessage = obj.string("shortMessage"),
                        replacements = obj["replacements"]?.jsonArray
                            ?.mapNotNull { item -> item.jsonPrimitive.contentOrNull?.trim() }
                            ?.filter { replacement -> replacement.isNotBlank() }
                            ?: emptyList(),
                        offset = obj.int("offset") ?: 0,
                        length = obj.int("length") ?: 0,
                        context = obj.string("context").orEmpty(),
                        contextOffset = obj.int("contextOffset") ?: 0,
                        sentence = obj.string("sentence")
                    )
                } ?: emptyList(),
                totalMatches = payload.int("totalMatches") ?: 0,
                truncated = payload.boolean("truncated") ?: false,
                mock = payload.boolean("mock") ?: false,
                quotaRemaining = payload.int("quotaRemaining")
            )
        }
    }

    /**
     * Cari metadata musik lewat gateway (`POST /v1/music-search`, G2-G).
     * Server memvalidasi term/country/limit sebelum kuota; respons memakai
     * bentuk ternormalisasi yang sama dengan `HttpDirectItunesApi`
     * (hanya metadata teks — tanpa artwork/preview, ketentuan Apple).
     */
    suspend fun musicSearch(term: String, country: String = "US", limit: Int = 5): AiMusicSearchResult {
        val body = buildString {
            append("{\"term\":").append(jsonString(term))
            append(",\"country\":").append(jsonString(country))
            append(",\"limit\":").append(limit)
            append("}")
        }
        val requestBody = body.toRequestBody(JSON_MEDIA)
        val response = authed("/v1/music-search", "POST", { requestBody })
        return response.use {
            val payload = readJsonObject(it, "music-search")
            val tracks = payload["tracks"]?.jsonArray?.mapNotNull { element ->
                val obj = element as? JsonObject ?: return@mapNotNull null
                AiMusicTrack(
                    trackName = obj.string("trackName").orEmpty(),
                    artistName = obj.string("artistName").orEmpty(),
                    collectionName = obj.string("collectionName").orEmpty(),
                    genre = obj.string("genre").orEmpty(),
                    releaseYear = obj.int("releaseYear"),
                    trackNumber = obj.int("trackNumber"),
                    trackCount = obj.int("trackCount"),
                    discNumber = obj.int("discNumber"),
                    discCount = obj.int("discCount"),
                    durationMs = obj.long("durationMs"),
                    trackId = obj.long("trackId"),
                    collectionId = obj.long("collectionId")
                )
            } ?: emptyList()
            AiMusicSearchResult(
                term = payload.string("term").orEmpty(),
                country = payload.string("country").orEmpty(),
                tracks = tracks,
                totalResults = payload.int("totalResults") ?: tracks.size,
                truncated = payload.boolean("truncated") ?: false,
                mock = payload.boolean("mock") ?: false,
                quotaRemaining = payload.int("quotaRemaining")
            )
        }
    }

    /**
     * Data negara lewat gateway (`POST /v1/country-data`, G2-H).
     * Server memvalidasi country/indicators sebelum kuota; respons memakai
     * bentuk ternormalisasi yang sama dengan `HttpDirectWorldBankApi`
     * (World Bank API, CC BY 4.0 — pemakaian komersial diizinkan dengan
     * atribusi; REST Countries TIDAK dipakai, v5 butuh kunci).
     */
    suspend fun countryData(country: String, indicators: List<String>): AiCountryDataResult {
        val body = buildString {
            append("{\"country\":").append(jsonString(country))
            append(",\"indicators\":[")
            indicators.forEachIndexed { index, code ->
                if (index > 0) append(",")
                append(jsonString(code))
            }
            append("]}")
        }
        val requestBody = body.toRequestBody(JSON_MEDIA)
        val response = authed("/v1/country-data", "POST", { requestBody })
        return response.use {
            val payload = readJsonObject(it, "country-data")
            val metaObj = payload["country"] as? JsonObject
            val meta = AiCountryMeta(
                code = metaObj?.string("code").orEmpty(),
                name = metaObj?.string("name").orEmpty(),
                iso3 = metaObj?.string("iso3").orEmpty(),
                region = metaObj?.string("region").orEmpty(),
                incomeLevel = metaObj?.string("incomeLevel").orEmpty(),
                capital = metaObj?.string("capital").orEmpty(),
                longitude = metaObj?.double("longitude"),
                latitude = metaObj?.double("latitude")
            )
            val parsed = payload["indicators"]?.jsonArray?.mapNotNull { element ->
                val obj = element as? JsonObject ?: return@mapNotNull null
                val values = obj["values"]?.jsonArray?.mapNotNull { valueElement ->
                    val valueObj = valueElement as? JsonObject ?: return@mapNotNull null
                    val year = valueObj.int("year") ?: return@mapNotNull null
                    AiCountryIndicatorValue(year = year, value = valueObj.double("value"))
                } ?: emptyList()
                AiCountryIndicator(
                    code = obj.string("code").orEmpty(),
                    name = obj.string("name").orEmpty(),
                    unit = obj.string("unit").orEmpty(),
                    values = values
                )
            } ?: emptyList()
            AiCountryDataResult(
                country = meta,
                indicators = parsed,
                mock = payload.boolean("mock") ?: false,
                quotaRemaining = payload.int("quotaRemaining")
            )
        }
    }

    /**
     * Frame radar lewat gateway (`POST /v1/radar-frames`, G3-B; tanpa
     * parameter — server mengambil daftar frame RainViewer terbaru).
     * Server memvalidasi lalu mengambil upstream sebelum kuota; respons
     * memakai bentuk ternormalisasi yang sama dengan
     * `HttpDirectRainViewerApi`.
     */
    suspend fun radarFrames(): AiRadarFramesResult {
        val response = authed("/v1/radar-frames", "POST", { "{}".toRequestBody(JSON_MEDIA) })
        return response.use {
            val payload = readJsonObject(it, "radar-frames")
            AiRadarFramesResult(
                host = payload.string("host").orEmpty(),
                generated = payload.long("generated") ?: 0L,
                past = parseAiRadarFrames(payload, "past"),
                nowcast = parseAiRadarFrames(payload, "nowcast"),
                mock = payload.boolean("mock") ?: false,
                quotaRemaining = payload.int("quotaRemaining")
            )
        }
    }

    /**
     * State pesawat lewat gateway (`POST /v1/flight-states`, G3-B).
     * Server memvalidasi bbox SEBELUM kuota (400 tidak memotong kuota);
     * respons memakai bentuk ternormalisasi yang sama dengan
     * `HttpDirectOpenSkyApi` (server sudah memetakan array posisi OpenSky
     * ke objek bernama + membuang state tanpa koordinat).
     */
    suspend fun flightStates(lamin: Double, lomin: Double, lamax: Double, lomax: Double): AiFlightStatesResult {
        val body = buildString {
            append("{\"lamin\":").append(lamin)
            append(",\"lomin\":").append(lomin)
            append(",\"lamax\":").append(lamax)
            append(",\"lomax\":").append(lomax)
            append("}")
        }
        val requestBody = body.toRequestBody(JSON_MEDIA)
        val response = authed("/v1/flight-states", "POST", { requestBody })
        return response.use {
            val payload = readJsonObject(it, "flight-states")
            val states = payload["states"]?.jsonArray?.mapNotNull { element ->
                val obj = element as? JsonObject ?: return@mapNotNull null
                val longitude = obj.double("longitude") ?: return@mapNotNull null
                val latitude = obj.double("latitude") ?: return@mapNotNull null
                AiFlightState(
                    icao24 = obj.string("icao24").orEmpty(),
                    callsign = obj.string("callsign").orEmpty(),
                    originCountry = obj.string("originCountry").orEmpty(),
                    longitude = longitude,
                    latitude = latitude,
                    baroAltitude = obj.double("baroAltitude"),
                    onGround = obj.boolean("onGround") ?: false,
                    velocity = obj.double("velocity"),
                    trueTrack = obj.double("trueTrack"),
                    verticalRate = obj.double("verticalRate"),
                    geoAltitude = obj.double("geoAltitude"),
                    squawk = obj.string("squawk").orEmpty()
                )
            } ?: emptyList()
            AiFlightStatesResult(
                states = states,
                serverTime = payload.long("serverTime") ?: 0L,
                mock = payload.boolean("mock") ?: false,
                quotaRemaining = payload.int("quotaRemaining")
            )
        }
    }

    suspend fun startVideoJob(prompt: String, durationSec: Int, aspect: String): AiVideoJob {
        val body = """{"prompt":${jsonString(prompt)},"durationSec":$durationSec,"aspect":${jsonString(aspect)}}"""
            .toRequestBody(JSON_MEDIA)
        val payload = authed("/v1/video-generate", "POST", {
            body
        }, HttpProfile.GATEWAY_JOB).use { readJsonObject(it, "video-generate") }
        val jobId = payload.string("jobId")
            ?: throw AiException("bad_response", "Gateway tidak mengembalikan jobId")
        return AiVideoJob(
            jobId = jobId,
            mock = payload.boolean("mock") ?: false,
            pollAfterSec = payload.int("pollAfterSec") ?: 5
        )
    }

    suspend fun pollVideoJob(jobId: String): AiVideoStatus {
        val payload = authed("/v1/jobs/$jobId", profile = HttpProfile.GATEWAY_JOB).use { readJsonObject(it, "jobs") }
        return AiVideoStatus(
            status = payload.string("status") ?: "unknown",
            progress = payload.int("progress") ?: 0,
            downloadUrl = payload.string("downloadUrl"),
            mime = payload.string("mime"),
            error = payload.string("error"),
            mock = payload.boolean("mock") ?: false
        )
    }

    /** Mengunduh artefak lewat URL bertanda tangan (tanpa header auth). */
    suspend fun download(
        relativeOrAbsoluteUrl: String,
        dest: File,
        onProgress: (Long, Long) -> Unit = { _, _ -> }
    ): File {
        val base = requireBaseUrl()
        val url = if (relativeOrAbsoluteUrl.startsWith("http")) relativeOrAbsoluteUrl else base + relativeOrAbsoluteUrl
        val response = execute(Request.Builder().url(url).get().build(), HttpProfile.GATEWAY_BINARY)
        response.use { res ->
            val body = res.body ?: throw AiException("bad_response", "Unduhan kosong")
            val total = body.contentLength()
            if (total > MAX_DOWNLOAD_BYTES) {
                throw AiException(
                    "payload_too_large",
                    "Unduhan melebihi batas ${MAX_DOWNLOAD_BYTES / (1024 * 1024)} MB"
                )
            }
            dest.parentFile?.mkdirs()
            body.byteStream().use { input ->
                dest.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var written = 0L
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        written += read
                        if (written > MAX_DOWNLOAD_BYTES) {
                            dest.delete()
                            throw AiException(
                                "payload_too_large",
                                "Unduhan melebihi batas ${MAX_DOWNLOAD_BYTES / (1024 * 1024)} MB"
                            )
                        }
                        onProgress(written, total)
                    }
                }
            }
            if (total > 0 && dest.length() != total) {
                throw AiException(
                    "incomplete_download",
                    "Unduhan terpotong (${dest.length()}/$total byte)",
                    retryable = true
                )
            }
        }
        return dest
    }

    // --------------------------------------------------------------- helper

    private suspend fun toBinary(response: Response, onProgress: (Long, Long) -> Unit = { _, _ -> }): AiBinary {
        val mime = response.header("content-type")?.substringBefore(';') ?: "application/octet-stream"
        val declared = response.body?.contentLength() ?: -1L
        if (declared > MAX_BINARY_BYTES) {
            throw AiException(
                "payload_too_large",
                "Respons biner melebihi batas ${MAX_BINARY_BYTES / (1024 * 1024)} MB"
            )
        }
        val stream =
            response.body?.byteStream() ?: throw AiException("bad_response", "Gateway mengembalikan berkas kosong")
        val bytes = readBinaryCapped(stream, declared)
        if (bytes.isEmpty()) {
            throw AiException("bad_response", "Gateway mengembalikan berkas kosong", retryable = true)
        }
        onProgress(bytes.size.toLong(), bytes.size.toLong())
        return AiBinary(
            bytes = bytes,
            mime = mime,
            mock = response.header("x-mock") == "1",
            quotaRemaining = response.header("x-quota-remaining")?.toIntOrNull()
        )
    }

    /**
     * Baca seluruh stream biner dengan batas [MAX_BINARY_BYTES] (L-09, Fase 17).
     * Bila panjang dideklarasikan (`contentLength`), baca tepat ke satu
     * ByteArray — tanpa `ByteArrayOutputStream` + `toByteArray()` yang
     * memuncak ~2x memori (buffer yang membesar ganda + salinan akhir).
     * Bila panjang tidak diketahui (chunked), pakai buffer dinamis seperti
     * sebelumnya. Bila server mengirim lebih dari yang dideklarasikan,
     * lanjutkan ke buffer dinamis (tetap dibatasi MAX_BINARY_BYTES).
     */
    private suspend fun readBinaryCapped(stream: java.io.InputStream, declared: Long): ByteArray {
        if (declared > 0) {
            val exact = ByteArray(declared.toInt())
            var offset = 0
            stream.use { input ->
                while (offset < exact.size) {
                    currentCoroutineContext().ensureActive()
                    val read = input.read(exact, offset, exact.size - offset)
                    if (read <= 0) break
                    offset += read
                }
                if (offset < exact.size) return exact.copyOf(offset)
                val probe = ByteArray(1)
                if (input.read(probe) <= 0) return exact
                val buffer = java.io.ByteArrayOutputStream()
                buffer.write(exact)
                buffer.write(probe, 0, 1)
                val chunk = ByteArray(64 * 1024)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val read = input.read(chunk)
                    if (read <= 0) break
                    if (buffer.size().toLong() + read > MAX_BINARY_BYTES) {
                        throw AiException(
                            "payload_too_large",
                            "Respons biner melebihi batas ${MAX_BINARY_BYTES / (1024 * 1024)} MB"
                        )
                    }
                    buffer.write(chunk, 0, read)
                }
                return buffer.toByteArray()
            }
        }
        val buffer = java.io.ByteArrayOutputStream()
        val chunk = ByteArray(64 * 1024)
        stream.use { input ->
            while (true) {
                currentCoroutineContext().ensureActive()
                val read = input.read(chunk)
                if (read <= 0) break
                if (buffer.size().toLong() + read > MAX_BINARY_BYTES) {
                    throw AiException(
                        "payload_too_large",
                        "Respons biner melebihi batas ${MAX_BINARY_BYTES / (1024 * 1024)} MB"
                    )
                }
                buffer.write(chunk, 0, read)
            }
        }
        return buffer.toByteArray()
    }

    private suspend fun readJsonObject(response: Response, label: String): JsonObject {
        // L-10: JSON tanpa cap — gateway jahat/buggy bisa mengirim payload
        // raksasa yang di-parse ke JsonObject (jauh lebih besar dari string
        // aslinya) dan memicu OOM. Tolak sebelum parse: dari contentLength
        // bila diketahui, dan dari ukuran byte aktual setelah dibaca.
        val declared = response.body?.contentLength() ?: -1L
        if (declared > NetworkPolicy.MAX_JSON_BYTES) {
            throw AiException(
                "payload_too_large",
                "Respons $label melebihi batas ${NetworkPolicy.MAX_JSON_BYTES / (1024 * 1024)} MB"
            )
        }
        val text = response.body?.string().orEmpty()
        if (text.toByteArray(Charsets.UTF_8).size > NetworkPolicy.MAX_JSON_BYTES) {
            throw AiException(
                "payload_too_large",
                "Respons $label melebihi batas ${NetworkPolicy.MAX_JSON_BYTES / (1024 * 1024)} MB"
            )
        }
        return runCatching { json.parseToJsonElement(text).jsonObject }.getOrElse {
            throw AiException("bad_response", "Respons $label bukan JSON yang valid")
        }
    }

    private fun parseError(response: Response): AiException {
        val raw = runCatching { response.body?.string() }.getOrNull().orEmpty()
        val payload = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
        val code = payload?.string("code") ?: when (response.code) {
            401 -> "unauthorized"
            403 -> "forbidden"
            404 -> "not_found"
            413 -> "payload_too_large"
            429 -> "rate_limited"
            else -> "http_${response.code}"
        }
        val message = payload?.string("message") ?: "AI Gateway menolak permintaan (${response.code})"
        val retryable = payload?.boolean("retryable") ?: (response.code >= 500)
        val retryAfter = payload?.long("retryAfterSec")
            ?: response.header("retry-after")?.toLongOrNull()
        return AiException(code, message, retryable, retryAfter, response.code)
    }

    private fun backoffSec(attempt: Int): Long = (2.0.pow(attempt.toDouble())).toLong().coerceIn(1, 15)

    private fun backoffMs(attempt: Int): Long = backoffSec(attempt) * 1000

    private fun jsonString(value: String): String = buildString {
        append('"')
        value.forEach { ch ->
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch < ' ') append("\\u%04x".format(ch.code)) else append(ch)
            }
        }
        append('"')
    }

    private fun JsonObject.string(key: String): String? = this[key]?.jsonPrimitive?.contentOrNull

    /** Daftar frame radar dari satu kunci (`past`/`nowcast`) — G3-B. */
    private fun parseAiRadarFrames(payload: JsonObject, key: String): List<AiRadarFrame> =
        payload[key]?.jsonArray?.mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val path = obj.string("path") ?: return@mapNotNull null
            AiRadarFrame(path = path, time = obj.long("time") ?: 0L)
        } ?: emptyList()

    private fun JsonObject.int(key: String): Int? = this[key]?.jsonPrimitive?.intOrNull

    private fun JsonObject.long(key: String): Long? = this[key]?.jsonPrimitive?.longOrNull

    private fun JsonObject.double(key: String): Double? = this[key]?.jsonPrimitive?.doubleOrNull

    private fun JsonObject.boolean(key: String): Boolean? = this[key]?.jsonPrimitive?.booleanOrNull

    /** RequestBody multipart yang melaporkan progres tulis (0..total byte). */
    private class ProgressRequestBody(
        private val bytes: ByteArray,
        mime: String,
        private val onProgress: (Long, Long) -> Unit
    ) : RequestBody() {

        private val mediaType = mime.toMediaTypeOrNull()

        override fun contentType() = mediaType

        override fun contentLength(): Long = bytes.size.toLong()

        override fun writeTo(sink: BufferedSink) {
            val chunk = 64 * 1024
            var offset = 0
            onProgress(0L, bytes.size.toLong())
            while (offset < bytes.size) {
                val length = min(chunk, bytes.size - offset)
                sink.write(bytes, offset, length)
                offset += length
                onProgress(offset.toLong(), bytes.size.toLong())
            }
        }
    }

    companion object {
        /** Batas keras agar respons gateway tidak menghabiskan memori proses. */
        private const val MAX_BINARY_BYTES = 96L * 1024 * 1024
        private const val MAX_DOWNLOAD_BYTES = 512L * 1024 * 1024

        private const val MAX_RETRIES = 2
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaTypeOrNull()
        private val EMPTY_BODY = ByteArray(0).toRequestBody(null)
    }
}
