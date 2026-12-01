package com.harimu.app.core.network

import okhttp3.Interceptor
import okhttp3.Response

/**
 * User-Agent terpusat (C-01 §3, ADR-06-12). Satu bentuk untuk semua jalur
 * HTTP keluar (langsung + gateway + upload + model): provider yang
 * mewajibkan UA deskriptif (Wikipedia, Wiktionary, Nominatim, MusicBrainz,
 * Open Food Facts, NWS) tidak akan memblokir IP aplikasi karena UA kosong.
 */
object HarimuUserAgent {
    const val VALUE = "HariMu/1.0 (Android; +https://github.com/Cukurikik/HariMu)"
}

/** Menambahkan header `User-Agent` terpusat di setiap request (mengganti bila sudah ada). */
class UserAgentInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request().newBuilder()
            .header("User-Agent", HarimuUserAgent.VALUE)
            .build()
        return chain.proceed(request)
    }
}
