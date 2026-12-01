package com.harimu.app.core.network

import com.harimu.app.core.data.ApiCacheDao
import com.harimu.app.core.data.ApiCacheEntity
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Kelas TTL cache respons API (C-05 §2). TTL menyamai cache KV gateway bila
 * ada (RATES 12 jam, DICTIONARY 7 hari, GEOCODE 30 hari); bila tidak, dari
 * sifat data. `NONE` berarti tanpa cache.
 */
enum class CacheTtlClass(val ttlMillis: Long) {
    STATIC(30L * 24 * 60 * 60 * 1000),
    DAILY(24L * 60 * 60 * 1000),
    RATES(12L * 60 * 60 * 1000),
    DICTIONARY(7L * 24 * 60 * 60 * 1000),
    GEOCODE(30L * 24 * 60 * 60 * 1000),
    SHORT(15L * 60 * 1000),
    NONE(0L)
}

/** Statistik isi cache untuk kartu diagnostik (F-11). */
data class ApiCacheStats(val count: Int, val totalBytes: Long)

/** Hasil satu pemuatan yang mungkin berasal dari cache (C-05 §3–§5). */
data class CachedResult<T>(
    val value: T,
    /** Waktu respons diambil dari provider (untuk penanda "data per {waktu}"). */
    val fetchedAtMillis: Long,
    val fromCache: Boolean,
    /** True bila data sudah kedaluwarsa tetapi masih ditampilkan (basi). */
    val isStale: Boolean,
    val sourceProviderId: String
)

/** Hasil baca cache sebelum diputuskan tampil segar atau basi. */
sealed interface CacheOutcome<out T> {
    val value: T
    val fetchedAtMillis: Long
    val sourceProviderId: String

    data class Fresh<T>(
        override val value: T,
        override val fetchedAtMillis: Long,
        override val sourceProviderId: String,
        /** True bila dilayani dari cache tanpa unduh baru (untuk label "data per {waktu}"). */
        val fromCache: Boolean = false
    ) : CacheOutcome<T>

    data class Stale<T>(
        override val value: T,
        override val fetchedAtMillis: Long,
        override val sourceProviderId: String
    ) : CacheOutcome<T>
}

/**
 * Cache respons API di Room (C-05, ADR-06-04) — satu-satunya cache klien.
 * Menyimpan teks respons mentah (`responseJson`) agar parser existing dapat
 * dipakai ulang tanpa perubahan model domain; data cache selalu ditandai
 * ("data per {waktu}" / "luring") dan tidak pernah disajikan sebagai baru.
 *
 * Semantik baca (`getOrFetch`):
 * - Hit + belum kedaluwarsa → [CacheOutcome.Fresh].
 * - Hit + kedaluwarsa + kelas STATIC/DAILY → [CacheOutcome.Stale] sambil
 *   refresh berjalan di background (stale-while-revalidate).
 * - Gagal ambil baru tetapi ada entri basi (kelas apa pun) → [CacheOutcome.Stale]
 *   (luring — data per {tanggal}).
 * - Miss + gagal ambil → exception fetch diteruskan.
 *
 * Batas (C-05 §7): satu entri maks 1 MB (tidak pernah ditulis bila lebih),
 * total maks 50 MB (LRU via `fetchedAt` saat penuh).
 */
class ApiCache(
    private val dao: ApiCacheDao,
    private val nowMillis: () -> Long = { System.currentTimeMillis() },
    private val refreshScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    /**
     * Saklar cache (F-11, C-12 `api_cache_enabled`): bila false, [getOrFetch]
     * tidak membaca maupun menulis cache — ambil langsung dari provider dan
     * gagal bila provider gagal (tanpa fallback basi). Default true.
     */
    private val isEnabled: suspend () -> Boolean = { true }
) {

    /** Kunci cache: `"{function}:{sha256(params)}"` (C-05 §1). */
    fun key(functionId: String, vararg params: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(params.joinToString("\u0000").toByteArray(Charsets.UTF_8))
        val hash = digest.joinToString("") { "%02x".format(it) }.take(16)
        return "$functionId:$hash"
    }

    suspend fun getRaw(key: String): ApiCacheEntity? = dao.getByKey(key)

    /**
     * Tulis entri. Mengembalikan false (tanpa menulis) bila respons melebihi
     * 1 MB. Respons error tidak pernah ditulis — pemanggil hanya memanggil
     * ini sesudah validasi C-13 lolos.
     */
    suspend fun putRaw(
        key: String,
        functionId: String,
        providerId: String,
        responseJson: String,
        ttl: CacheTtlClass
    ): Boolean {
        if (ttl == CacheTtlClass.NONE) return false
        if (responseJson.toByteArray(Charsets.UTF_8).size > MAX_ENTRY_BYTES) return false
        val now = nowMillis()
        dao.put(
            ApiCacheEntity(
                key = key,
                functionId = functionId,
                providerId = providerId,
                responseJson = responseJson,
                fetchedAt = now,
                expiresAt = now + ttl.ttlMillis
            )
        )
        pruneIfNeeded()
        return true
    }

    /**
     * Baca-dengan-ambil (read-through) dengan semantik C-05 §3. [parse]
     * mengubah teks mentah menjadi domain; [fetchRaw] mengambil teks mentah
     * dari provider (sudah lolos validasi C-13 oleh pemanggil — hanya
     * respons sukses yang ditulis ke cache).
     */
    suspend fun <T> getOrFetch(
        key: String,
        functionId: String,
        providerId: String,
        ttl: CacheTtlClass,
        parse: (String) -> T,
        fetchRaw: suspend () -> String
    ): CacheOutcome<T> {
        if (!isEnabled()) {
            val raw = fetchRaw()
            return CacheOutcome.Fresh(parse(raw), nowMillis(), providerId)
        }
        val entry = runCatching { dao.getByKey(key) }.getOrNull()
        val now = nowMillis()
        if (entry != null) {
            val parsed = runCatching { parse(entry.responseJson) }.getOrNull()
            if (parsed != null) {
                if (entry.expiresAt > now) {
                    return CacheOutcome.Fresh(parsed, entry.fetchedAt, entry.providerId, fromCache = true)
                }
                if (ttl == CacheTtlClass.STATIC || ttl == CacheTtlClass.DAILY) {
                    refreshInBackground(key, functionId, providerId, ttl, fetchRaw)
                    return CacheOutcome.Stale(parsed, entry.fetchedAt, entry.providerId)
                }
            }
        }
        return try {
            val raw = fetchRaw()
            val value = parse(raw)
            runCatching { putRaw(key, functionId, providerId, raw, ttl) }
            CacheOutcome.Fresh(value, nowMillis(), providerId)
        } catch (cancelled: CancellationException) {
            // A9-B01: pembatalan bukan kegagalan ambil — harus merambat,
            // bukan disajikan sebagai data basi dari cache.
            throw cancelled
        } catch (error: Exception) {
            if (entry != null) {
                val parsed = runCatching { parse(entry.responseJson) }.getOrNull()
                if (parsed != null) {
                    return CacheOutcome.Stale(parsed, entry.fetchedAt, entry.providerId)
                }
            }
            throw error
        }
    }

    /** Refresh basi di background; kegagalan refresh tidak mengganggu pemanggil. */
    private fun refreshInBackground(
        key: String,
        functionId: String,
        providerId: String,
        ttl: CacheTtlClass,
        fetchRaw: suspend () -> String
    ) {
        refreshScope.launch {
            runCatching {
                val raw = fetchRaw()
                putRaw(key, functionId, providerId, raw, ttl)
            }
        }
    }

    suspend fun deleteByKey(key: String) {
        dao.deleteByKey(key)
    }

    suspend fun clearAll() {
        dao.clearAll()
    }

    /** Statistik cache untuk kartu diagnostik (F-11): jumlah entri + total byte. */
    suspend fun stats(): ApiCacheStats {
        val count = runCatching { dao.count() }.getOrNull() ?: 0
        val totalBytes = runCatching { dao.totalBytes() }.getOrNull() ?: 0L
        return ApiCacheStats(count = count, totalBytes = totalBytes)
    }

    suspend fun deleteExpired() {
        dao.deleteExpired(nowMillis())
    }

    /** Hapus entri tertua bila total melebihi 50 MB (LRU via `fetchedAt`). */
    suspend fun pruneIfNeeded() {
        val total = runCatching { dao.totalBytes() }.getOrNull() ?: return
        if (total <= MAX_TOTAL_BYTES) return
        // Perkiraan kasar: hapus 10% entri tertua, lalu biarkan pemuatan
        // berikut memangkas lagi bila masih penuh.
        val count = runCatching { dao.count() }.getOrNull() ?: return
        val toPrune = (count / 10).coerceAtLeast(1)
        runCatching { dao.pruneOldest(toPrune) }
    }

    companion object {
        /** Satu entri maks 1 MB (surah terbesar yang terverifikasi: 349 KB). */
        const val MAX_ENTRY_BYTES: Int = 1 * 1024 * 1024

        /** Total cache maks 50 MB. */
        const val MAX_TOTAL_BYTES: Long = 50L * 1024 * 1024
    }
}
