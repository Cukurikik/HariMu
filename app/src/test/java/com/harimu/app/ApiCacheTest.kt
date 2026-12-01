package com.harimu.app

import com.harimu.app.core.data.ApiCacheDao
import com.harimu.app.core.data.ApiCacheEntity
import com.harimu.app.core.network.ApiCache
import com.harimu.app.core.network.CacheOutcome
import com.harimu.app.core.network.CacheTtlClass
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test cache F-6 (ApiCache): TTL per kelas, stale-while-revalidate untuk
 * STATIC/DAILY, basi-saat-luring untuk kelas apa pun, batas 1 MB per entri
 * dan 50 MB total (LRU), serta kunci SHA-256 yang stabil.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class ApiCacheTest {

    private class FakeApiCacheDao : ApiCacheDao {
        val map = LinkedHashMap<String, ApiCacheEntity>()

        override suspend fun getByKey(key: String): ApiCacheEntity? = map[key]

        override suspend fun put(entity: ApiCacheEntity) {
            map[entity.key] = entity
        }

        override suspend fun deleteByKey(key: String) {
            map.remove(key)
        }

        override suspend fun deleteExpired(now: Long): Int {
            val expired = map.values.filter { it.expiresAt <= now }
            expired.forEach { map.remove(it.key) }
            return expired.size
        }

        override suspend fun clearAll() {
            map.clear()
        }

        override suspend fun count(): Int = map.size

        override suspend fun totalBytes(): Long =
            map.values.sumOf { it.responseJson.toByteArray(Charsets.UTF_8).size.toLong() }

        override suspend fun pruneOldest(count: Int) {
            repeat(count) {
                map.keys.firstOrNull()?.let { map.remove(it) }
            }
        }
    }

    private var now = 1_000_000L
    private val dao = FakeApiCacheDao()
    private val refreshScope = CoroutineScope(Job() + Dispatchers.Unconfined)
    private val cache = ApiCache(dao, nowMillis = { now }, refreshScope = refreshScope)

    @Test
    fun keyIsStableAndParamSensitive() {
        val a = cache.key("CORE-15", "schedule", "121", "2026-12-01")
        val b = cache.key("CORE-15", "schedule", "121", "2026-12-01")
        val c = cache.key("CORE-15", "schedule", "122", "2026-12-01")
        assertEquals(a, b)
        assertTrue(a.startsWith("CORE-15:"))
        assertFalse(a == c)
    }

    @Test
    fun missFetchesAndCachesFresh() = runBlocking {
        var fetches = 0
        val outcome = cache.getOrFetch(
            key = cache.key("NUS-09", "all"),
            functionId = "NUS-09",
            providerId = "doa-doa",
            ttl = CacheTtlClass.STATIC,
            parse = { it.length },
            fetchRaw = {
                fetches++
                "hello"
            }
        )
        assertEquals(1, fetches)
        assertTrue(outcome is CacheOutcome.Fresh)
        assertEquals(5, (outcome as CacheOutcome.Fresh).value)
        assertFalse(outcome.fromCache)
        assertEquals(1, dao.count())
    }

    @Test
    fun freshHitDoesNotFetch() = runBlocking {
        val key = cache.key("NUS-09", "all")
        cache.putRaw(key, "NUS-09", "doa-doa", "cached", CacheTtlClass.STATIC)
        var fetches = 0
        val outcome = cache.getOrFetch(
            key = key,
            functionId = "NUS-09",
            providerId = "doa-doa",
            ttl = CacheTtlClass.STATIC,
            parse = { it },
            fetchRaw = {
                fetches++
                "fresh"
            }
        )
        assertEquals(0, fetches)
        assertTrue(outcome is CacheOutcome.Fresh)
        assertEquals("cached", outcome.value)
        assertTrue((outcome as CacheOutcome.Fresh).fromCache)
    }

    @Test
    fun expiredStaticReturnsStaleAndRefreshesInBackground() = runBlocking {
        val key = cache.key("NUS-09", "all")
        cache.putRaw(key, "NUS-09", "doa-doa", "old", CacheTtlClass.STATIC)
        // Lewati TTL STATIC (30 hari).
        now += CacheTtlClass.STATIC.ttlMillis + 1_000
        val outcome = cache.getOrFetch(
            key = key,
            functionId = "NUS-09",
            providerId = "doa-doa",
            ttl = CacheTtlClass.STATIC,
            parse = { it },
            fetchRaw = { "new" }
        )
        assertTrue(outcome is CacheOutcome.Stale)
        assertEquals("old", outcome.value)
        // Refresh background berjalan di Unconfined: tunggu sebentar lalu cek.
        var waited = 0
        while (dao.getByKey(key)?.responseJson != "new" && waited < 20) {
            delay(50)
            waited++
        }
        assertEquals("new", dao.getByKey(key)?.responseJson)
    }

    @Test
    fun expiredShortReturnsStaleOnlyWhenFetchFails() = runBlocking {
        val key = cache.key("NUS-01", "latest")
        cache.putRaw(key, "NUS-01", "BMKG", "old-quake", CacheTtlClass.SHORT)
        now += CacheTtlClass.SHORT.ttlMillis + 1_000
        // SHORT tidak SWR: fetch gagal → Stale dari entri basi.
        val stale = cache.getOrFetch(
            key = key,
            functionId = "NUS-01",
            providerId = "BMKG",
            ttl = CacheTtlClass.SHORT,
            parse = { it },
            fetchRaw = { throw IllegalStateException("offline") }
        )
        assertTrue(stale is CacheOutcome.Stale)
        assertEquals("old-quake", stale.value)
        // Miss + gagal → exception diteruskan.
        var thrown: Throwable? = null
        try {
            cache.getOrFetch(
                key = cache.key("NUS-01", "missing"),
                functionId = "NUS-01",
                providerId = "BMKG",
                ttl = CacheTtlClass.SHORT,
                parse = { it },
                fetchRaw = { throw IllegalStateException("offline") }
            )
        } catch (error: Throwable) {
            thrown = error
        }
        assertTrue(thrown is IllegalStateException)
    }

    @Test
    fun entryLargerThan1MbIsNeverWritten() = runBlocking {
        val key = cache.key("NUS-03", "heroes")
        val big = "x".repeat(1_048_577)
        assertFalse(cache.putRaw(key, "NUS-03", "ref", big, CacheTtlClass.STATIC))
        assertNull(dao.getByKey(key))
        // Tepat 1 MB masih ditulis.
        assertTrue(cache.putRaw(key, "NUS-03", "ref", "x".repeat(1_048_576), CacheTtlClass.STATIC))
        assertEquals(1, dao.count())
    }

    @Test
    fun totalOver50MbPrunesOldestFirst() = runBlocking {
        // Isi cache dengan entri 1 MB hingga melewati 50 MB.
        repeat(51) { index ->
            cache.putRaw(
                cache.key("F", "e$index"),
                "F",
                "p",
                "y".repeat(1_048_576),
                CacheTtlClass.STATIC
            )
        }
        assertTrue(dao.totalBytes() <= 50L * 1024 * 1024)
        assertNull(dao.getByKey(cache.key("F", "e0")))
        assertTrue(dao.getByKey(cache.key("F", "e50")) != null)
    }

    @Test
    fun corruptCachedEntryIsIgnoredAndRefetched() = runBlocking {
        val key = cache.key("NUS-01", "latest")
        cache.putRaw(key, "NUS-01", "BMKG", "not-json{{{", CacheTtlClass.SHORT)
        var fetches = 0
        val outcome = cache.getOrFetch(
            key = key,
            functionId = "NUS-01",
            providerId = "BMKG",
            ttl = CacheTtlClass.SHORT,
            parse = { if (it.startsWith("not-json")) throw IllegalArgumentException("bad") else it },
            fetchRaw = {
                fetches++
                "good"
            }
        )
        assertEquals(1, fetches)
        assertEquals("good", outcome.value)
    }

    @Test
    fun cancelledFetchIsNotServedFromStaleCache() {
        runBlocking {
            // A9-B01: pembatalan coroutine bukan kegagalan ambil — harus merambat,
            // bukan disajikan sebagai data basi dari cache.
            val key = cache.key("CORE-15", "schedule", "x")
            cache.putRaw(key, "CORE-15", "myquran", """{"ok":true}""", CacheTtlClass.SHORT)
            now += CacheTtlClass.SHORT.ttlMillis + 1
            assertThrows(CancellationException::class.java) {
                runBlocking {
                    cache.getOrFetch(
                        key = key,
                        functionId = "CORE-15",
                        providerId = "myquran",
                        ttl = CacheTtlClass.SHORT,
                        parse = { it },
                        fetchRaw = { throw CancellationException("dibatalkan") }
                    )
                }
            }
        }
    }
}
