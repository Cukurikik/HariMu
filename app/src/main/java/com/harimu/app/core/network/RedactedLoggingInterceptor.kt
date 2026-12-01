package com.harimu.app.core.network

import android.util.Log
import com.harimu.app.BuildConfig
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Interceptor logging ter-redaksi (C-01 §3, C-14). Mencatat method + host +
 * path + status + durasi saja. **Tidak pernah** mencatat header
 * `Authorization`, token, kunci, isi body, atau URL berparameter sensitif
 * (hanya `encodedPath` yang dicatat, tanpa query string).
 *
 * Log hanya di build debug (atau di balik kunci diagnostik); tidak ada
 * pengiriman log ke pihak ketiga.
 */
class RedactedLoggingInterceptor(
    private val enabled: Boolean = BuildConfig.DEBUG,
    private val logger: (String) -> Unit = { message -> Log.d(TAG, message) }
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (!enabled) return chain.proceed(request)
        val startNs = System.nanoTime()
        val response = chain.proceed(request)
        val durationMs = (System.nanoTime() - startNs) / 1_000_000L
        logger(
            "${request.method} ${request.url.host}${request.url.encodedPath} " +
                "-> ${response.code} (${durationMs}ms)"
        )
        return response
    }

    companion object {
        const val TAG = "HarimuHttp"
    }
}
