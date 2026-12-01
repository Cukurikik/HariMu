package com.harimu.app.core.network

/**
 * Deskriptor provider — data saja, bukan eksekusi (C-11 §2, C-02 §3).
 * Dipakai untuk diagnostik, logging, dan penanda sumber di hasil. Ia
 * **bukan** registry eksekusi — rantai fallback adalah data per fungsi (C-06).
 */
data class ProviderDescriptor(
    /** Id stabil, mis. "myquran", "frankfurter-direct". */
    val id: String,
    /** Nama untuk UI + diagnostik. */
    val displayName: String,
    val baseUrl: String,
    /** false untuk semua provider langsung saat ini. */
    val requiresKey: Boolean = false,
    val userAgentRequired: Boolean = true,
    /** Teks lisensi/atribusi, bila ada. */
    val attribution: String? = null,
    val rateLimit: HostThrottleRule? = null
)

/** Kebijakan rate-limit satu provider dalam bentuk data (lihat [HostThrottleRule]). */
typealias RateLimitPolicy = HostThrottleRule
