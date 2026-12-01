package com.harimu.app.core.nusantara

import com.harimu.app.core.network.ApiCache
import com.harimu.app.core.network.CacheOutcome
import com.harimu.app.core.network.CacheTtlClass
import com.harimu.app.core.network.CachedResult

/**
 * Repository doa harian: unduh sekali, pencarian dan pemilihan dilakukan di perangkat.
 *
 * Cache (F-6): daftar doa di-cache dengan TTL STATIC (30 hari) — data ini
 * praktis tidak berubah. [allDetailed] mengembalikan metadata kesegaran agar
 * UI bisa menandai "data per {waktu}".
 */
class DoaRepository(private val api: DoaApi = HttpDoaApi(), private val cache: ApiCache? = null) {

    suspend fun all(): Result<List<Doa>> = NusantaraHttp.run(SERVICE) { api.all() }

    /** Seperti [all] tetapi dengan cache STATIC + metadata kesegaran. */
    suspend fun allDetailed(): Result<CachedResult<List<Doa>>> {
        val httpApi = api as? HttpDoaApi
        if (cache == null || httpApi == null) {
            return all().map { CachedResult(it, System.currentTimeMillis(), false, false, "doa-doa") }
        }
        return NusantaraHttp.run(SERVICE) {
            val outcome = cache.getOrFetch(
                key = cache.key("NUS-06", "all"),
                functionId = "NUS-06",
                providerId = "doa-doa",
                ttl = CacheTtlClass.STATIC,
                parse = { DoaJson.parse(it) },
                fetchRaw = { NusantaraHttp.getText(httpApi.allUrl(), SERVICE) }
            )
            CachedResult(
                value = outcome.value,
                fetchedAtMillis = outcome.fetchedAtMillis,
                fromCache = outcome is CacheOutcome.Fresh && outcome.fromCache || outcome is CacheOutcome.Stale,
                isStale = outcome is CacheOutcome.Stale,
                sourceProviderId = outcome.sourceProviderId
            )
        }
    }

    companion object {
        private const val SERVICE = HttpDoaApi.SERVICE
    }
}

@JvmName("filterDoasByQuery")
internal fun List<Doa>.filterByQuery(query: String): List<Doa> {
    val q = query.trim()
    if (q.isEmpty()) return this
    return filter { it.title.contains(q, ignoreCase = true) || it.meaning.contains(q, ignoreCase = true) }
}
