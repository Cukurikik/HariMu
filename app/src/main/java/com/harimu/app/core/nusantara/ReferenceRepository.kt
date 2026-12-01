package com.harimu.app.core.nusantara

import com.harimu.app.core.network.ApiCache
import com.harimu.app.core.network.CacheOutcome
import com.harimu.app.core.network.CacheTtlClass
import com.harimu.app.core.network.CachedResult

/**
 * Repository referensi statis: unduh sekali, lalu pencarian dilakukan di perangkat.
 *
 * Cache (F-6): daftar pahlawan/gunung berapi di-cache dengan TTL STATIC (30 hari);
 * data ini praktis tidak berubah. [heroesDetailed]/[volcanoesDetailed]
 * mengembalikan metadata kesegaran agar UI bisa menandai "data per {waktu}".
 */
class ReferenceRepository(private val api: ReferenceApi = HttpReferenceApi(), private val cache: ApiCache? = null) {

    suspend fun heroes(): Result<List<Hero>> = NusantaraHttp.run(SERVICE) { api.heroes().sortedBy { it.name } }

    suspend fun volcanoes(): Result<List<Volcano>> = NusantaraHttp.run(SERVICE) { api.volcanoes().sortedBy { it.name } }

    /** Seperti [heroes] tetapi dengan cache STATIC + metadata kesegaran. */
    suspend fun heroesDetailed(): Result<CachedResult<List<Hero>>> {
        val httpApi = api as? HttpReferenceApi
        if (cache == null || httpApi == null) {
            return heroes().map {
                CachedResult(it, System.currentTimeMillis(), false, false, "indonesia-public-static-api")
            }
        }
        return NusantaraHttp.run(SERVICE) {
            val outcome = cache.getOrFetch(
                key = cache.key("NUS-04", "heroes"),
                functionId = "NUS-04",
                providerId = "indonesia-public-static-api",
                ttl = CacheTtlClass.STATIC,
                parse = { ReferenceJson.parseHeroes(it).sortedBy { hero -> hero.name } },
                fetchRaw = { NusantaraHttp.getText(httpApi.heroesUrl(), SERVICE) }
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

    /** Seperti [volcanoes] tetapi dengan cache STATIC + metadata kesegaran. */
    suspend fun volcanoesDetailed(): Result<CachedResult<List<Volcano>>> {
        val httpApi = api as? HttpReferenceApi
        if (cache == null || httpApi == null) {
            return volcanoes().map {
                CachedResult(it, System.currentTimeMillis(), false, false, "indonesia-public-static-api")
            }
        }
        return NusantaraHttp.run(SERVICE) {
            val outcome = cache.getOrFetch(
                key = cache.key("NUS-05", "volcanoes"),
                functionId = "NUS-05",
                providerId = "indonesia-public-static-api",
                ttl = CacheTtlClass.STATIC,
                parse = { ReferenceJson.parseVolcanoes(it).sortedBy { volcano -> volcano.name } },
                fetchRaw = { NusantaraHttp.getText(httpApi.volcanoesUrl(), SERVICE) }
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
        private const val SERVICE = HttpReferenceApi.SERVICE
    }
}

@JvmName("filterHeroesByQuery")
internal fun List<Hero>.filterByQuery(query: String): List<Hero> {
    val q = query.trim()
    if (q.isEmpty()) return this
    return filter { it.name.contains(q, ignoreCase = true) || it.description.contains(q, ignoreCase = true) }
}

@JvmName("filterVolcanoesByQuery")
internal fun List<Volcano>.filterByQuery(query: String): List<Volcano> {
    val q = query.trim()
    if (q.isEmpty()) return this
    return filter { it.name.contains(q, ignoreCase = true) || it.geolocation.contains(q, ignoreCase = true) }
}
