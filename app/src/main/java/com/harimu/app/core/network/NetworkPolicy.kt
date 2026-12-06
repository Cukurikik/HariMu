package com.harimu.app.core.network

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Profil timeout per kelas operasi (C-01 §2, ADR-06-02). Profil dipilih oleh
 * kelas operasi, bukan oleh provider. Setiap nilai berasal dari nilai existing
 * yang sudah terbukti, bukan tebakan. Override per provider hanya bila ada
 * bukti tertulis (dicatat di C-01 saat implementasi).
 */
enum class HttpProfile(
    val connectTimeout: Long,
    val readTimeout: Long,
    val writeTimeout: Long,
    /** 0 = tanpa call timeout. */
    val callTimeout: Long,
    val unit: TimeUnit = TimeUnit.SECONDS
) {
    /** Default teks: Nusantara, Prayer, Area, kamus/kurs/cuaca/geocode langsung. */
    TEXT(connectTimeout = 15, readTimeout = 20, writeTimeout = 15, callTimeout = 30),

    /** Provider yang terbukti lambat/flaky (CDN, file besar). */
    TEXT_SLOW(connectTimeout = 15, readTimeout = 45, writeTimeout = 15, callTimeout = 60),

    /** Operasi teks gateway (chat, translate, dictionary, rates, weather, quota). */
    GATEWAY_TEXT(connectTimeout = 20, readTimeout = 30, writeTimeout = 30, callTimeout = 60),

    /** Operasi biner gateway (TTS, image, STT) — nilai existing AiClient dipertahankan. */
    GATEWAY_BINARY(connectTimeout = 20, readTimeout = 180, writeTimeout = 180, callTimeout = 300),

    /** POST /v1/video-generate + GET /v1/jobs/:id (polling, bukan tunggu selesai). */
    GATEWAY_JOB(connectTimeout = 20, readTimeout = 30, writeTimeout = 30, callTimeout = 60),

    /** CloudUploader — nilai existing dipertahankan; tanpa call timeout (unggah besar). */
    UPLOAD(connectTimeout = 30, readTimeout = 120, writeTimeout = 180, callTimeout = 0),

    /** ModelManager — nilai existing dipertahankan (read 300 dtk, koreksi D01). */
    MODEL_DOWNLOAD(connectTimeout = 20, readTimeout = 300, writeTimeout = 0, callTimeout = 0)
}

/** Batas ukuran respons + kebijakan retry terpadu (C-01 §5, C-04). */
object NetworkPolicy {
    /** JSON teks maks 2 MB — payload terbesar yang terverifikasi adalah 503 KB (kode pos). */
    const val MAX_JSON_BYTES: Int = 2 * 1024 * 1024

    /** Antrean throttle yang melebihi 30 dtk dibatalkan (C-07). */
    const val MAX_THROTTLE_WAIT_MS: Long = 30_000L
}

/** Retry terpadu mengikuti pola `AiClient` yang sudah terbukti (C-04, ADR-06-03). */
object RetryPolicy {
    /** Maks 2 percobaan ulang (total 3 percobaan). */
    const val MAX_RETRIES: Int = 2

    /** Backoff `2^attempt` detik (1 dtk → 2 dtk), maks 15 dtk. */
    fun backoffMillis(attempt: Int): Long {
        val seconds = 1L shl attempt.coerceIn(0, 4)
        return minOf(seconds * 1_000L, 15_000L)
    }

    /** Hormati `retry-after`: tunggu nilainya, dibatasi 1–30 dtk. */
    fun retryAfterMillis(headerValue: String?): Long? {
        val seconds = headerValue?.trim()?.toLongOrNull() ?: return null
        if (seconds < 0) return null
        return minOf(maxOf(seconds, 1L), 30L) * 1_000L
    }
}

/** Aturan throttle satu host (C-07). Nol berarti tidak ada batas jenis itu. */
data class HostThrottleRule(
    /** Jeda minimum antar request ke host ini (milidetik). */
    val minIntervalMs: Long = 0,
    /** Maks request per jendela 60 detik. */
    val maxPerMinute: Int = 0,
    /** Maks request per hari kalender (dihitung in-memory; reset saat proses mati). */
    val maxPerDay: Int = 0
)

/**
 * Throttle per host (C-07, F3-F-06). Throttle **menunda, bukan menggagalkan**:
 * pemanggil menunggu sampai gilirannya; bila antrean melebihi
 * [NetworkPolicy.MAX_THROTTLE_WAIT_MS], dibatalkan dengan
 * [HarimuHttpException] `RATE_LIMITED`.
 *
 * Aturan bawaan mengikuti batas provider yang dipetakan Fase 2. Host yang
 * tidak tercantum tidak di-throttle (hormati 429 bila datang).
 */
class HostThrottle(
    private val rules: Map<String, HostThrottleRule> = DEFAULT_RULES,
    private val nowMillis: () -> Long = { System.currentTimeMillis() },
    private val sleeper: suspend (Long) -> Unit = { delay(it) }
) {
    private val mutex = Mutex()
    private val lastRequestAt = mutableMapOf<String, Long>()
    private val windowStarts = mutableMapOf<String, MutableList<Long>>()
    private val dayCounts = mutableMapOf<String, Pair<Long, Int>>()

    /**
     * Tunggu sampai request ke [host] diizinkan. Melempar
     * [HarimuHttpException] `RATE_LIMITED` bila antrean melebihi batas
     * tunggu atau kuota harian host sudah habis.
     *
     * F6: slot direservasi — perhitungan jeda dan pencatatan pemakaian
     * terjadi dalam satu lock yang sama (`computeAndReserve`), sehingga
     * pemanggil bersamaan mendapat slot berurutan, bukan jeda 0 yang
     * sama. Tidur dilakukan di luar lock; setelah tidur, slot sudah
     * dijamin (tidak ada hitung ulang).
     */
    suspend fun acquire(host: String, service: String) {
        val rule = rules[host.lowercase()] ?: return
        val startedAt = nowMillis()
        val waitMs = mutex.withLock { computeAndReserve(host, rule, nowMillis()) }
            ?: throw HarimuHttpException(
                ApiErrorKind.RATE_LIMITED,
                service,
                retryAfterSeconds = 60
            )
        if (waitMs == 0L) return
        if (nowMillis() - startedAt + waitMs > NetworkPolicy.MAX_THROTTLE_WAIT_MS) {
            throw HarimuHttpException(ApiErrorKind.RATE_LIMITED, service, retryAfterSeconds = 60)
        }
        sleeper(waitMs)
    }

    /**
     * Hitung jeda yang harus ditunggu sebelum request berikutnya DAN
     * reservasi slotnya dalam satu critical section. Mengembalikan 0 bila
     * boleh jalan sekarang, atau null bila kuota harian sudah habis.
     * Slot dicatat pada `now + wait` (waktu request benar-benar jalan),
     * jadi pemanggil berikutnya menghitung dari slot tersebut.
     */
    private fun computeAndReserve(host: String, rule: HostThrottleRule, now: Long): Long? {
        var waitMs = 0L
        if (rule.minIntervalMs > 0) {
            val last = lastRequestAt[host]
            if (last != null) {
                waitMs = maxOf(waitMs, last + rule.minIntervalMs - now)
            }
        }
        if (rule.maxPerMinute > 0) {
            val window = windowStarts.getOrPut(host) { mutableListOf() }
            window.removeAll { it <= now - 60_000L }
            if (window.size >= rule.maxPerMinute) {
                val oldest = window.minOrNull() ?: now
                waitMs = maxOf(waitMs, oldest + 60_000L - now)
            }
        }
        if (rule.maxPerDay > 0) {
            val dayStart = now - (now % 86_400_000L)
            val (countDay, count) = dayCounts[host] ?: (dayStart to 0)
            val todayCount = if (countDay == dayStart) count else 0
            if (todayCount >= rule.maxPerDay) return null
        }
        val slotAt = now + waitMs
        lastRequestAt[host] = slotAt
        if (rule.maxPerMinute > 0) {
            windowStarts.getOrPut(host) { mutableListOf() }.add(slotAt)
        }
        if (rule.maxPerDay > 0) {
            val dayStart = now - (now % 86_400_000L)
            val (countDay, count) = dayCounts[host] ?: (dayStart to 0)
            dayCounts[host] = dayStart to if (countDay == dayStart) count + 1 else 1
        }
        return waitMs
    }

    companion object {
        /** Aturan bawaan (C-07). Gateway tidak di-throttle klien (hormati 429 server). */
        val DEFAULT_RULES: Map<String, HostThrottleRule> = mapOf(
            "nominatim.openstreetmap.org" to HostThrottleRule(minIntervalMs = 1_000),
            "musicbrainz.org" to HostThrottleRule(minIntervalMs = 1_000),
            "opentdb.com" to HostThrottleRule(minIntervalMs = 5_000),
            // 15/menit (produk) / 10/menit (pencarian): pakai batas yang lebih ketat.
            "api.openfoodfacts.org" to HostThrottleRule(maxPerMinute = 10),
            "api.opentopodata.org" to HostThrottleRule(minIntervalMs = 1_000, maxPerDay = 1_000),
            "opensky-network.org" to HostThrottleRule(maxPerDay = 400),
            // RainViewer TIDAK mendokumentasikan batas laju — interval 1 detik
            // adalah batas sopan sisi klien (G3-B); frame di-cache 10 menit
            // di repository sehingga panggilan jarang terjadi.
            "api.rainviewer.com" to HostThrottleRule(minIntervalMs = 1_000),
            "api.languagetool.org" to HostThrottleRule(maxPerMinute = 20),
            "itunes.apple.com" to HostThrottleRule(maxPerMinute = 20),
            // World Bank API tidak mendokumentasikan batas laju — 60/menit
            // adalah batas sopan sisi klien (G2-H), bukan batas provider.
            "api.worldbank.org" to HostThrottleRule(maxPerMinute = 60)
        )

        /** Instance bersama untuk factory. */
        val shared: HostThrottle = HostThrottle()
    }
}
