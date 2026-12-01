package com.harimu.app

import com.harimu.app.core.ai.AiException
import com.harimu.app.core.data.ProviderHealthDao
import com.harimu.app.core.data.ProviderHealthEntity
import com.harimu.app.core.network.ApiErrorKind
import com.harimu.app.core.network.FallbackStep
import com.harimu.app.core.network.HarimuHttpException
import com.harimu.app.core.network.ProviderChain
import com.harimu.app.core.network.ProviderHealthRecorder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test rantai fallback F-7 (ProviderChain): urutan, kind yang dapat
 * di-fallback, berhenti di kind non-fallbackable, NOT_CONFIGURED hanya bila
 * diizinkan, prioritas NO_NETWORK di akhir, pencatatan kesehatan pasif,
 * dan CancellationException yang selalu diteruskan.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class ProviderChainTest {

    private class FakeHealthDao : ProviderHealthDao {
        val map = LinkedHashMap<String, ProviderHealthEntity>()
        override suspend fun getById(providerId: String): ProviderHealthEntity? = map[providerId]
        override suspend fun getAll(): List<ProviderHealthEntity> = map.values.toList()
        override suspend fun upsert(entity: ProviderHealthEntity) {
            map[entity.providerId] = entity
        }
    }

    private fun httpError(kind: ApiErrorKind, service: String = "test") = HarimuHttpException(kind, service)

    @Test
    fun firstStepSuccessReturnsWithoutTryingFallback() = runBlocking {
        val dao = FakeHealthDao()
        val health = ProviderHealthRecorder(dao)
        val outcome = ProviderChain.run(
            functionId = "CORE-13",
            steps = listOf(
                FallbackStep("gateway-rates", "AI Gateway") { "gateway" },
                FallbackStep("frankfurter-direct", "Frankfurter") { "direct" }
            ),
            health = health
        )
        assertTrue(outcome.isSuccess)
        val value = outcome.getOrThrow()
        assertEquals("gateway", value.value)
        assertEquals("gateway-rates", value.providerId)
        assertFalse(value.fromFallback)
        assertEquals(listOf("gateway-rates"), value.attemptedProviderIds)
        assertEquals(1, dao.getById("gateway-rates")?.totalSuccess)
    }

    @Test
    fun fallbackableFailureFallsThroughToDirect() = runBlocking {
        val dao = FakeHealthDao()
        val health = ProviderHealthRecorder(dao)
        val outcome = ProviderChain.run(
            functionId = "CORE-13",
            steps = listOf(
                FallbackStep("gateway-rates", "AI Gateway") { throw httpError(ApiErrorKind.PROVIDER_DOWN) },
                FallbackStep("frankfurter-direct", "Frankfurter") { "direct" }
            ),
            health = health
        )
        assertTrue(outcome.isSuccess)
        val value = outcome.getOrThrow()
        assertEquals("direct", value.value)
        assertEquals("frankfurter-direct", value.providerId)
        assertTrue(value.fromFallback)
        assertEquals(listOf("gateway-rates", "frankfurter-direct"), value.attemptedProviderIds)
        assertEquals(1, dao.getById("gateway-rates")?.totalFailure)
        assertEquals("PROVIDER_DOWN", dao.getById("gateway-rates")?.lastFailureKind)
        assertEquals(1, dao.getById("frankfurter-direct")?.totalSuccess)
    }

    @Test
    fun nonFallbackableKindStopsChain() = runBlocking {
        var directTried = false
        val outcome = ProviderChain.run(
            functionId = "CORE-14",
            steps = listOf(
                FallbackStep("gateway-dictionary", "AI Gateway") { throw httpError(ApiErrorKind.NOT_FOUND) },
                FallbackStep("free-dictionary-direct", "Free Dictionary") {
                    directTried = true
                    "direct"
                }
            )
        )
        assertTrue(outcome.isFailure)
        assertFalse(directTried)
        assertTrue(outcome.exceptionOrNull() is HarimuHttpException)
    }

    @Test
    fun notConfiguredFallsBackOnlyWhenAllowed() = runBlocking {
        val steps: List<FallbackStep<String>> = listOf(
            FallbackStep("gateway-rates", "AI Gateway") { throw AiException("ai_not_configured", "belum diatur") },
            FallbackStep("frankfurter-direct", "Frankfurter") { "direct" }
        )
        val allowed = ProviderChain.run("CORE-13", steps, allowNotConfiguredFallback = true)
        assertTrue(allowed.isSuccess)
        assertEquals("direct", allowed.getOrThrow().value)
        val denied = ProviderChain.run("CORE-13", steps, allowNotConfiguredFallback = false)
        assertTrue(denied.isFailure)
        assertTrue(denied.exceptionOrNull() is AiException)
    }

    @Test
    fun aiExceptionCodesMapToKinds() {
        assertEquals(
            ApiErrorKind.NOT_CONFIGURED,
            ProviderChain.kindOf(AiException("ai_not_configured", "x"))
        )
        assertEquals(
            ApiErrorKind.PROVIDER_DOWN,
            ProviderChain.kindOf(AiException("network_error", "x"))
        )
        assertEquals(
            ApiErrorKind.RATE_LIMITED,
            ProviderChain.kindOf(AiException("quota_exceeded", "x"))
        )
        assertEquals(
            ApiErrorKind.INVALID_RESPONSE,
            ProviderChain.kindOf(AiException("upload_consent_required", "x"))
        )
    }

    @Test
    fun allStepsFailReturnsLastRelevantFailure() = runBlocking {
        val outcome = ProviderChain.run(
            functionId = "NUS-10",
            steps = listOf(
                FallbackStep("quran-api-id", "Quran API ID") { throw httpError(ApiErrorKind.TIMEOUT) },
                FallbackStep("quran-api-jsdelivr", "jsDelivr") { throw httpError(ApiErrorKind.HTTP) }
            )
        )
        assertTrue(outcome.isFailure)
        val failure = outcome.exceptionOrNull() as HarimuHttpException
        assertEquals(ApiErrorKind.HTTP, failure.kind)
    }

    @Test
    fun offlineFailureTakesPrecedenceAtEnd() = runBlocking {
        val outcome = ProviderChain.run(
            functionId = "NUS-10",
            steps = listOf(
                FallbackStep("quran-api-id", "Quran API ID") { throw httpError(ApiErrorKind.NO_NETWORK) },
                FallbackStep("quran-api-jsdelivr", "jsDelivr") { throw httpError(ApiErrorKind.NO_NETWORK) }
            )
        )
        assertTrue(outcome.isFailure)
        val failure = outcome.exceptionOrNull() as HarimuHttpException
        assertEquals(ApiErrorKind.NO_NETWORK, failure.kind)
    }

    @Test
    fun cancellationIsRethrownNotRecordedAsFailure() = runBlocking {
        val dao = FakeHealthDao()
        val health = ProviderHealthRecorder(dao)
        var thrown: Throwable? = null
        try {
            ProviderChain.run(
                functionId = "CORE-13",
                steps = listOf(
                    FallbackStep("gateway-rates", "AI Gateway") { throw CancellationException("batal") },
                    FallbackStep("frankfurter-direct", "Frankfurter") { "direct" }
                ),
                health = health
            )
        } catch (error: Throwable) {
            thrown = error
        }
        assertTrue(thrown is CancellationException)
        assertEquals(null, dao.getById("gateway-rates"))
    }

    @Test
    fun emptyStepsAreRejected() = runBlocking {
        var thrown: Throwable? = null
        try {
            ProviderChain.run<String>("CORE-13", emptyList())
        } catch (error: Throwable) {
            thrown = error
        }
        assertTrue(thrown is IllegalArgumentException)
    }

    @Test
    fun overrideFiltersStepsToForcedProvider() {
        val steps = listOf(
            FallbackStep("gateway-rates", "AI Gateway") { "gateway" },
            FallbackStep("frankfurter-direct", "Frankfurter") { "direct" }
        )
        assertEquals(steps, ProviderChain.applyOverride(steps, ""))
        assertEquals(steps, ProviderChain.applyOverride(steps, "  "))
        assertEquals(listOf(steps[1]), ProviderChain.applyOverride(steps, "frankfurter-direct"))
        assertEquals(steps, ProviderChain.applyOverride(steps, "provider-tidak-ada"))
    }

    @Test
    fun consentRejectionIsNotRecordedAsProviderFailure() = runBlocking {
        val dao = FakeHealthDao()
        val health = ProviderHealthRecorder(dao)
        val outcome = ProviderChain.run(
            functionId = "CORE-13",
            steps = listOf(
                FallbackStep("gateway-rates", "AI Gateway") {
                    throw AiException("upload_consent_required", "butuh konfirmasi")
                },
                FallbackStep("frankfurter-direct", "Frankfurter") { "direct" }
            ),
            health = health,
            allowNotConfiguredFallback = true
        )
        assertTrue(outcome.isSuccess)
        assertEquals("direct", outcome.getOrThrow().value)
        // Penolakan consent bukan kegagalan gateway: tidak ada baris gagal.
        assertEquals(null, dao.getById("gateway-rates"))
        assertEquals(1, dao.getById("frankfurter-direct")?.totalSuccess)
        assertTrue(ProviderChain.isConsentRejection(AiException("upload_consent_required", "x")))
        assertFalse(ProviderChain.isConsentRejection(AiException("network_error", "x")))
    }
}
