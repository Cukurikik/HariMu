package com.harimu.app

import com.harimu.app.core.data.ProviderHealthDao
import com.harimu.app.core.data.ProviderHealthEntity
import com.harimu.app.core.network.ApiErrorKind
import com.harimu.app.core.network.FallbackStep
import com.harimu.app.core.network.HarimuHttpException
import com.harimu.app.core.network.ProviderChain
import com.harimu.app.core.network.ProviderHealthRecorder
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test keandalan Fase 10 (bagian rantai fallback): `Error` (mis.
 * `OutOfMemoryError`) tidak boleh ditelan rantai sebagai kegagalan
 * fallbackable — ia harus merambat, tanpa mencoba langkah berikut dan
 * tanpa dicatat sebagai kegagalan provider. Melengkapi A5-B20 (Fase 9):
 * `ProviderChain` adalah satu-satunya `catch (Throwable)` yang tersisa
 * di jalur jaringan.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class ProviderChainReliabilityTest {

    private class FakeHealthDao : ProviderHealthDao {
        val map = LinkedHashMap<String, ProviderHealthEntity>()
        override suspend fun getById(providerId: String): ProviderHealthEntity? = map[providerId]
        override suspend fun getAll(): List<ProviderHealthEntity> = map.values.toList()
        override suspend fun upsert(entity: ProviderHealthEntity) {
            map[entity.providerId] = entity
        }
    }

    @Test
    fun errorIsRethrownNotSwallowedAsFallback() {
        runBlocking {
            val dao = FakeHealthDao()
            val health = ProviderHealthRecorder(dao)
            var directTried = false
            var thrown: Throwable? = null
            try {
                ProviderChain.run(
                    functionId = "CORE-13",
                    steps = listOf(
                        FallbackStep("gateway-rates", "AI Gateway") { throw OutOfMemoryError("boom") },
                        FallbackStep("frankfurter-direct", "Frankfurter") {
                            directTried = true
                            "direct"
                        }
                    ),
                    health = health
                )
            } catch (error: Throwable) {
                thrown = error
            }
            assertTrue("OutOfMemoryError harus merambat, bukan ditelan rantai", thrown is OutOfMemoryError)
            assertFalse("Langkah fallback tidak boleh dicoba sesudah Error", directTried)
            assertEquals(
                "Error bukan kegagalan provider: tidak boleh dicatat ke kesehatan",
                null,
                dao.getById("gateway-rates")
            )
        }
    }

    @Test
    fun exceptionStillFallsBackAfterErrorFix() {
        runBlocking {
            val outcome = ProviderChain.run(
                functionId = "CORE-13",
                steps = listOf(
                    FallbackStep("gateway-rates", "AI Gateway") {
                        throw HarimuHttpException(ApiErrorKind.PROVIDER_DOWN, "test")
                    },
                    FallbackStep("frankfurter-direct", "Frankfurter") { "direct" }
                )
            )
            assertTrue(outcome.isSuccess)
            assertEquals("direct", outcome.getOrThrow().value)
        }
    }
}
