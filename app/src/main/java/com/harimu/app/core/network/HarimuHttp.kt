package com.harimu.app.core.network

import android.content.Context
import androidx.annotation.VisibleForTesting
import java.io.IOException
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody

/**
 * Lapisan HTTP bersama — tipis, bukan framework (C-01, ADR-06-01).
 * Satu jalur transport untuk semua HTTP keluar: satu factory `OkHttpClient`
 * dengan profil timeout per kelas operasi, retry terpadu, pre-check
 * `ConnectivityManager`, throttle per host, satu instance `Json` + `decode`
 * bersama, batas ukuran respons, User-Agent terpusat, dan error mapping
 * terpadu. Tanpa Retrofit/Ktor, tanpa modul Gradle baru (ADR-06-09).
 *
 * Bentuk repository tidak berubah: `suspend fun …(): Result<T>` via
 * [run]. `AiClient` tetap klien gateway yang terpisah — ia menjadi konsumen
 * lapisan ini untuk transport, tetapi logika auth/token/retry-nya
 * dipertahankan (F-8, batch 7B).
 */
object HarimuHttp {

    /** Satu instance Json bersama (C-01 §6): lenient + ignoreUnknownKeys. */
    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }

    private var connectivity: NetworkConnectivity? = null
    private val clients = mutableMapOf<HttpProfile, OkHttpClient>()
    private val clientsLock = Any()

    /** Daftarkan konteks aplikasi (dipanggil sekali dari `AppContainer`). */
    fun init(context: Context) {
        connectivity = NetworkConnectivity.fromContext(context)
    }

    /**
     * Status konektivitas terakhir yang diketahui: true = online, false =
     * offline, null = belum di-init / tidak diketahui (lanjutkan tanpa
     * pre-check). Dipakai [AiClient][com.harimu.app.core.ai.AiClient] agar
     * gateway juga gagal cepat saat offline (F-8).
     */
    fun isOnline(): Boolean? = connectivity?.isOnline()

    /** Klien bersama untuk [profile] (satu instance per profil). */
    fun clientFor(profile: HttpProfile): OkHttpClient = synchronized(clientsLock) {
        clients.getOrPut(profile) { HarimuHttpClientFactory.create(profile) }
    }

    @VisibleForTesting
    fun setConnectivityForTest(value: NetworkConnectivity?) {
        connectivity = value
    }

    /**
     * Ganti klien untuk [profile] di test (M-02): memungkinkan test
     * pembatalan in-flight memakai klien dengan interceptor pemblokir,
     * tanpa server TCP nyata — `ServerSocket.accept()` terbukti tidak
     * pernah kembali di sebagian lingkungan (CI head 47078fd + repro JVM
     * lokal). Pola yang sama dengan [setConnectivityForTest]; dibersihkan
     * oleh [resetForTest].
     */
    @VisibleForTesting
    fun setClientForTest(profile: HttpProfile, client: OkHttpClient) {
        synchronized(clientsLock) { clients[profile] = client }
    }

    @VisibleForTesting
    fun resetForTest() {
        connectivity = null
        synchronized(clientsLock) { clients.clear() }
    }

    fun url(baseUrl: String, vararg segments: String): HttpUrl =
        "${baseUrl.trimEnd('/')}/".toHttpUrl().newBuilder().apply {
            segments.forEach { addPathSegments(it.trim('/')) }
        }.build()

    /**
     * GET teks dengan pre-check konektivitas, retry, throttle, dan batas
     * ukuran 2 MB (C-01 §4–§5). Gagal cepat dengan [HarimuHttpException]
     * `NO_NETWORK` bila perangkat offline — tanpa menunggu timeout.
     */
    suspend fun getText(url: String, service: String, profile: HttpProfile = HttpProfile.TEXT): String =
        withContext(Dispatchers.IO) {
            if (connectivity?.isOnline() == false) {
                throw HarimuHttpException(ApiErrorKind.NO_NETWORK, service)
            }
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()
            try {
                executeCancellable(request, profile).use { response ->
                    if (!response.isSuccessful) {
                        throw mapHttpStatus(
                            code = response.code,
                            service = service,
                            retryAfterSeconds = RetryPolicy.retryAfterMillis(
                                response.header("Retry-After")
                            )?.div(1_000L) ?: 0L
                        )
                    }
                    readCapped(response.body, service).toString(Charsets.UTF_8)
                }
            } catch (error: HarimuHttpException) {
                throw error
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: IOException) {
                throw mapIoException(error, service)
            }
        }

    /**
     * POST form-urlencoded dengan pre-check konektivitas, retry, throttle,
     * dan batas ukuran 2 MB (C-01 §4–§5) — cerminan [getText] untuk endpoint
     * POST tanpa kunci (G2-F: LanguageTool `/v2/check`). Gagal cepat dengan
     * [HarimuHttpException] `NO_NETWORK` bila perangkat offline.
     */
    suspend fun postForm(
        url: String,
        formParams: Map<String, String>,
        service: String,
        profile: HttpProfile = HttpProfile.TEXT
    ): String = withContext(Dispatchers.IO) {
        if (connectivity?.isOnline() == false) {
            throw HarimuHttpException(ApiErrorKind.NO_NETWORK, service)
        }
        val formBody = FormBody.Builder().apply {
            formParams.forEach { (key, value) -> add(key, value) }
        }.build()
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .post(formBody)
            .build()
        try {
            executeCancellable(request, profile).use { response ->
                if (!response.isSuccessful) {
                    throw mapHttpStatus(
                        code = response.code,
                        service = service,
                        retryAfterSeconds = RetryPolicy.retryAfterMillis(
                            response.header("Retry-After")
                        )?.div(1_000L) ?: 0L
                    )
                }
                readCapped(response.body, service).toString(Charsets.UTF_8)
            }
        } catch (error: HarimuHttpException) {
            throw error
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: IOException) {
            throw mapIoException(error, service)
        }
    }

    /**
     * GET biner kecil (mis. audio pengucapan kamus, beberapa KB) dengan
     * pre-check, retry, throttle, dan batas ukuran [maxBytes] (default 2 MB).
     * Bukan untuk unduhan besar — pakai `AiClient.download` untuk itu.
     */
    suspend fun getBytes(
        url: String,
        service: String,
        profile: HttpProfile = HttpProfile.TEXT,
        maxBytes: Int = NetworkPolicy.MAX_JSON_BYTES
    ): ByteArray = withContext(Dispatchers.IO) {
        if (connectivity?.isOnline() == false) {
            throw HarimuHttpException(ApiErrorKind.NO_NETWORK, service)
        }
        val request = Request.Builder().url(url).build()
        try {
            executeCancellable(request, profile).use { response ->
                if (!response.isSuccessful) {
                    throw mapHttpStatus(code = response.code, service = service)
                }
                val body = response.body
                    ?: throw HarimuHttpException(ApiErrorKind.INVALID_RESPONSE, service)
                val source = body.source()
                val buffer = okio.Buffer()
                var total = 0L
                while (true) {
                    val read = source.read(buffer, 8_192)
                    if (read == -1L) break
                    total += read
                    if (total > maxBytes) {
                        throw HarimuHttpException(ApiErrorKind.PAYLOAD_TOO_LARGE, service)
                    }
                }
                buffer.readByteArray()
            }
        } catch (error: HarimuHttpException) {
            throw error
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: IOException) {
            throw mapIoException(error, service)
        }
    }

    /**
     * Eksekusi OkHttp yang cancellation-aware (F4, pola yang sama dengan
     * `AiClient.blockingCall` dan `CloudUploader.execute`):
     * coroutine cancel → `call.cancel()`.
     *
     * Tanpa ini, pembatalan saat `execute()` terblokir menunggu server tidak
     * menghentikan panggilan — thread IO + koneksi tertahan sampai
     * `callTimeout` (TEXT 30 dtk, TEXT_SLOW 60 dtk) dan panggilan yatim
     * menumpuk di jaringan buruk (M-02, Fase 16). `suspendCancellableCoroutine`
     * + `invokeOnCancellation` adalah pola publik resmi; `invokeOnCompletion`
     * biasa tidak cukup karena hanya jalan saat job SELESAI.
     */
    private suspend fun executeCancellable(request: Request, profile: HttpProfile): Response =
        suspendCancellableCoroutine { cont ->
            val call = clientFor(profile).newCall(request)
            cont.invokeOnCancellation { runCatching { call.cancel() } }
            try {
                val response = call.execute()
                // Bila coroutine sudah dibatalkan tepat saat respons tiba,
                // resume diabaikan — tutup respons agar socket tidak bocor.
                cont.resume(response) { response.close() }
            } catch (io: IOException) {
                // Bila dibatalkan, cont sudah tidak aktif: resumeWithException
                // diabaikan dan CancellationException yang merambat (benar).
                if (cont.isActive) cont.resumeWithException(io)
            }
        }

    /** Bungkus panggilan jaringan menjadi `Result` dengan pemetaan error terpadu (C-03). */
    suspend fun <T> run(service: String, block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(mapThrowable(error, service))
    }

    /**
     * Decode bersama (C-01 §6). Hanya [Exception] yang dipetakan ke
     * `INVALID_RESPONSE`; `CancellationException` diteruskan, `Error` tidak
     * pernah dibungkus (R-22).
     */
    inline fun <reified T> decode(body: String, service: String): T = try {
        json.decodeFromString<T>(body)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        throw HarimuHttpException(ApiErrorKind.INVALID_RESPONSE, service, cause = error)
    }

    /**
     * Baca body dengan batas ukuran (C-01 §5): bila melebihi
     * [NetworkPolicy.MAX_JSON_BYTES], gagal cepat dengan `PAYLOAD_TOO_LARGE`
     * tanpa mem-parse.
     */
    private fun readCapped(body: ResponseBody?, service: String): ByteArray {
        val source = body?.source()
            ?: throw HarimuHttpException(ApiErrorKind.INVALID_RESPONSE, service)
        val buffer = okio.Buffer()
        var total = 0L
        while (true) {
            val read = source.read(buffer, 8_192)
            if (read == -1L) break
            total += read
            if (total > NetworkPolicy.MAX_JSON_BYTES) {
                throw HarimuHttpException(ApiErrorKind.PAYLOAD_TOO_LARGE, service)
            }
        }
        return buffer.readByteArray()
    }
}
