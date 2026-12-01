package com.harimu.app.core.network

import java.io.IOException
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response

/**
 * Interceptor retry terpadu (C-04, ADR-06-03) — generalisasi pola `AiClient`.
 * Hanya untuk request aman (GET): maks 2×, backoff `2^attempt` dtk, hormati
 * `retry-after` (1–30 dtk) pada 429. Tanpa retry untuk 4xx selain 429 dan
 * request tidak aman (POST/PUT/DELETE) — kecuali operasi yang dirancang
 * idempotent oleh server.
 *
 * Interceptor OkHttp bersifat blocking, jadi jeda memakai `Thread.sleep`
 * (panggilan berjalan di `Dispatchers.IO`); [sleeper] dapat diganti di tes.
 */
class RetryInterceptor(private val sleeper: (Long) -> Unit = { millis -> Thread.sleep(millis) }) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.method != "GET") return chain.proceed(request)
        var attempt = 0
        while (true) {
            try {
                val response = chain.proceed(request)
                val code = response.code
                val retryable = code in 500..599 || code == 429
                if (!retryable || attempt >= RetryPolicy.MAX_RETRIES) return response
                val waitMs = if (code == 429) {
                    RetryPolicy.retryAfterMillis(response.header("Retry-After"))
                        ?: RetryPolicy.backoffMillis(attempt)
                } else {
                    RetryPolicy.backoffMillis(attempt)
                }
                response.close()
                attempt++
                sleeper(waitMs)
            } catch (error: IOException) {
                if (attempt >= RetryPolicy.MAX_RETRIES) throw error
                attempt++
                sleeper(RetryPolicy.backoffMillis(attempt - 1))
            }
        }
    }
}

/**
 * Satu factory untuk semua `OkHttpClient` (C-01 §1). Konstruksi
 * `OkHttpClient.Builder()` langsung di luar factory dilarang setelah migrasi
 * selesai (pengecualian sementara selama migrasi bertahap dicatat di kode
 * dengan `// TODO(Fase 6)`).
 *
 * Urutan interceptor (C-01 §3): UA → throttle → retry → logging ter-redaksi.
 */
object HarimuHttpClientFactory {

    /**
     * Bangun klien untuk [profile]. [throttle] dipakai untuk menegakkan C-07
     * per host; [retrySleeper] hanya dipakai tes (produksi memakai
     * `Thread.sleep` di dalam [RetryInterceptor]). [enableRetry] dimatikan
     * hanya oleh klien yang sudah punya retry sendiri — [AiClient] (F-8):
     * retry ganda (interceptor + `AiClient.execute`) akan melipatgandakan
     * percobaan sampai 9×.
     */
    fun create(
        profile: HttpProfile,
        throttle: HostThrottle = HostThrottle.shared,
        retrySleeper: ((Long) -> Unit)? = null,
        enableLogging: Boolean = com.harimu.app.BuildConfig.DEBUG,
        enableRetry: Boolean = true
    ): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(profile.connectTimeout, profile.unit)
            .readTimeout(profile.readTimeout, profile.unit)
            .writeTimeout(profile.writeTimeout, profile.unit)
            // Retry hanya oleh RetryInterceptor (C-04) agar jumlah percobaan
            // dapat diprediksi — seperti AiClient (retryOnConnectionFailure(false)).
            .retryOnConnectionFailure(false)
            .addInterceptor(UserAgentInterceptor())
            .addInterceptor(ThrottleInterceptor(throttle))
        if (enableRetry) {
            builder.addInterceptor(if (retrySleeper != null) RetryInterceptor(retrySleeper) else RetryInterceptor())
        }
        builder.addInterceptor(RedactedLoggingInterceptor(enabled = enableLogging))
        if (profile.callTimeout > 0) {
            builder.callTimeout(profile.callTimeout, profile.unit)
        }
        return builder.build()
    }
}

/**
 * Interceptor throttle per host (C-07). Menunda request sampai gilirannya;
 * bila antrean melebihi batas tunggu, [HostThrottle.acquire] melempar
 * `RATE_LIMITED` sebelum request dikirim.
 */
class ThrottleInterceptor(private val throttle: HostThrottle) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        // Interceptor OkHttp bersifat blocking; throttle memakai runBlocking
        // di atas dispatcher pemanggil (panggilan berjalan di Dispatchers.IO).
        kotlinx.coroutines.runBlocking {
            throttle.acquire(request.url.host, request.url.host)
        }
        return chain.proceed(request)
    }
}
