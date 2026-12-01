package com.harimu.app

import com.harimu.app.core.network.HostThrottle
import com.harimu.app.core.network.HostThrottleRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test keandalan Fase 10 (bagian throttle): jaminan interval per host
 * (C-07) harus berlaku juga saat banyak pemanggil bersamaan. Sebelum
 * perbaikan, `acquire()` menghitung jeda dan mencatat pemakaian dalam
 * dua critical section terpisah — dua thread dapat sama-sama menghitung
 * jeda 0 sebelum satu pun mencatat, sehingga interval 1 req/detik
 * (Nominatim dsb.) dilanggar.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class HostThrottleTest {

    @Test
    fun concurrentAcquiresRespectMinInterval() {
        runBlocking {
            val throttle = HostThrottle(
                rules = mapOf("nominatim.openstreetmap.org" to HostThrottleRule(minIntervalMs = 100))
            )
            val startedAt = System.currentTimeMillis()
            val jobs = (1..10).map {
                async(Dispatchers.Default) { throttle.acquire("nominatim.openstreetmap.org", "test") }
            }
            jobs.awaitAll()
            val elapsed = System.currentTimeMillis() - startedAt
            assertTrue(
                "10 acquires @100ms harus >= 800ms (slot berurutan), nyatanya ${elapsed}ms",
                elapsed >= 800
            )
        }
    }

    @Test
    fun sequentialAcquiresStillEnforceInterval() {
        runBlocking {
            var fakeNow = 1_000_000L
            val waits = mutableListOf<Long>()
            val throttle = HostThrottle(
                rules = mapOf("nominatim.openstreetmap.org" to HostThrottleRule(minIntervalMs = 1_000)),
                nowMillis = { fakeNow },
                sleeper = { ms ->
                    fakeNow += ms
                    waits.add(ms)
                }
            )
            throttle.acquire("nominatim.openstreetmap.org", "test")
            throttle.acquire("nominatim.openstreetmap.org", "test")
            assertTrue(waits == listOf(1_000L))
        }
    }
}
