package com.harimu.app.core.nusantara

import com.harimu.app.core.network.ApiCache
import com.harimu.app.core.network.CacheOutcome
import com.harimu.app.core.network.CacheTtlClass
import com.harimu.app.core.network.CachedResult
import kotlinx.coroutines.CancellationException

data class EarthquakeSnapshot(
    val latest: Earthquake,
    val recent: List<Earthquake>,
    /** Gempa yang dirasakan (C-01); kosong bila feed gagal atau memang tidak ada. */
    val felt: List<Earthquake> = emptyList(),
    /**
     * True bila feed daftar gagal dimuat dan [recent] hanya berisi [latest]
     * sebagai pengganti (R-18) — UI wajib menandainya, bukan menyajikan
     * daftar pengganti itu sebagai daftar lengkap.
     */
    val recentFeedFailed: Boolean = false,
    /** True bila feed gempa dirasakan gagal dimuat (R-18). */
    val feltFeedFailed: Boolean = false
)

/**
 * Repository gempa BMKG: satu kali muat mengambil gempa terbaru dan daftar gempa terkini.
 * Bila daftar gagal dimuat tetapi gempa terbaru berhasil, layar tetap terisi data terbaru.
 *
 * Cache (F-6): ketiga feed di-cache terpisah dengan TTL SHORT (15 menit) — data
 * gempa adalah data cepat berubah; basi hanya disajikan saat luring dengan
 * penanda [CachedResult.isStale]. [loadDetailed] mengembalikan metadata
 * kesegaran; tanpa cache jalurnya sama dengan [load].
 */
class EarthquakeRepository(private val api: EarthquakeApi = HttpEarthquakeApi(), private val cache: ApiCache? = null) {

    suspend fun load(): Result<EarthquakeSnapshot> = NusantaraHttp.run(SERVICE) {
        val latest = api.latest()
        var recentFailed = false
        val recent = try {
            api.recent()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            recentFailed = true
            emptyList()
        }
        var feltFailed = false
        val felt = try {
            api.felt()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            feltFailed = true
            emptyList()
        }
        EarthquakeSnapshot(
            latest = latest,
            recent = recent.ifEmpty { listOf(latest) },
            felt = felt,
            recentFeedFailed = recentFailed,
            feltFeedFailed = feltFailed
        )
    }

    /** Seperti [load] tetapi dengan cache SHORT per feed + metadata kesegaran. */
    suspend fun loadDetailed(): Result<CachedResult<EarthquakeSnapshot>> {
        val httpApi = api as? HttpEarthquakeApi
        if (cache == null || httpApi == null) {
            return load().map {
                CachedResult(it, System.currentTimeMillis(), false, false, "BMKG")
            }
        }
        return NusantaraHttp.run(SERVICE) {
            val latest = cachedFeed("latest", "autogempa.json", BmkgGempaJson::parseLatest)
            val recentOutcome = runCatching {
                cachedFeed("recent", "gempaterkini.json", BmkgGempaJson::parseRecent)
            }
            val recent = recentOutcome.getOrElse { emptyOutcome<Earthquake>() }
            val feltOutcome = runCatching {
                cachedFeed("felt", "gempadirasakan.json", BmkgGempaJson::parseRecent)
            }
            val felt = feltOutcome.getOrElse { emptyOutcome<Earthquake>() }
            val outcomes = listOf(latest, recent, felt)
            CachedResult(
                value = EarthquakeSnapshot(
                    latest = latest.value,
                    recent = recent.value.ifEmpty { listOf(latest.value) },
                    felt = felt.value,
                    recentFeedFailed = recentOutcome.isFailure,
                    feltFeedFailed = feltOutcome.isFailure
                ),
                fetchedAtMillis = latest.fetchedAtMillis,
                fromCache = outcomes.any {
                    it is CacheOutcome.Fresh && it.fromCache || it is CacheOutcome.Stale
                },
                isStale = outcomes.any { it is CacheOutcome.Stale },
                sourceProviderId = latest.sourceProviderId
            )
        }
    }

    /** Satu feed BMKG lewat cache; kegagalan feed dikembalikan sebagai gagal (pemanggil memutuskan). */
    private suspend fun <T> cachedFeed(keySuffix: String, file: String, parse: (String) -> T): CacheOutcome<T> {
        val httpApi = api as HttpEarthquakeApi
        val cache = this.cache ?: error("cache tidak tersedia")
        return cache.getOrFetch(
            key = cache.key("NUS-01", keySuffix),
            functionId = "NUS-01",
            providerId = "BMKG",
            ttl = CacheTtlClass.SHORT,
            parse = parse,
            fetchRaw = { NusantaraHttp.getText(httpApi.feedUrl(file), SERVICE) }
        )
    }

    /** Hasil kosong saat sebuah feed gagal — snapshot tetap dibangun dari feed lain. */
    private fun <T> emptyOutcome(): CacheOutcome<List<T>> =
        CacheOutcome.Fresh(emptyList(), System.currentTimeMillis(), "BMKG")

    companion object {
        private const val SERVICE = HttpEarthquakeApi.SERVICE
    }
}
