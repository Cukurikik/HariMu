package com.harimu.app

import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.ai.AiClient
import com.harimu.app.core.ai.GeocodeRepository
import com.harimu.app.core.ai.GeocodeResult
import com.harimu.app.core.ai.HttpNominatimApi
import com.harimu.app.core.ai.NominatimApi
import com.harimu.app.core.ai.NominatimJson
import com.harimu.app.core.data.SettingsRepository
import com.harimu.app.core.network.ApiErrorKind
import com.harimu.app.core.network.HarimuHttpException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test geocode E-08 (Nominatim): parser fixture dari respons live 2026-12-01
 * + rantai gateway → Nominatim (gateway mati → Nominatim).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class GeocodeFallbackTest {

    private class FakeNominatimApi(private val result: Result<GeocodeResult>) : NominatimApi {
        var calls = 0
        override suspend fun search(query: String, language: String): GeocodeResult {
            calls++
            return result.getOrThrow()
        }
    }

    private val nominatimFixture = """
        [{"place_id":421787691,"licence":"Data © OpenStreetMap contributors, ODbL 1.0.",
         "osm_type":"relation","osm_id":6362934,"lat":"-6.1754049","lon":"106.8271680",
         "class":"boundary","type":"administrative","place_rank":7,"importance":0.748,
         "addresstype":"city","name":"Daerah Khusus Ibukota Jakarta",
         "display_name":"Daerah Khusus Ibukota Jakarta, Indonesia",
         "boundingbox":["-6.3744575","-4.9993635","106.3146732","106.9739750"]}]
    """.trimIndent()

    @Test
    fun nominatimParserMapsLiveResponse() {
        assertEquals("https://nominatim.openstreetmap.org", HttpNominatimApi.DEFAULT_BASE_URL)
        val result = NominatimJson.parse(nominatimFixture)
        assertEquals(-6.1754049, result.latitude, 0.0000001)
        assertEquals(106.8271680, result.longitude, 0.0000001)
        assertEquals("Daerah Khusus Ibukota Jakarta, Indonesia", result.displayName)
        assertEquals(NominatimApi.PROVIDER_ID, result.providerId)
    }

    @Test
    fun nominatimEmptyResultIsNotFound() {
        val error = runCatching { NominatimJson.parse("[]") }.exceptionOrNull()
        assertTrue(error is HarimuHttpException)
        assertEquals(ApiErrorKind.NOT_FOUND, (error as HarimuHttpException).kind)
    }

    @Test
    fun geocodeWithoutGatewayUsesNominatim() = runBlocking {
        val nominatim = FakeNominatimApi(
            Result.success(
                GeocodeResult(
                    latitude = -6.1754049,
                    longitude = 106.8271680,
                    displayName = "Daerah Khusus Ibukota Jakarta, Indonesia",
                    providerId = NominatimApi.PROVIDER_ID
                )
            )
        )
        val repo = GeocodeRepository(aiClient = null, nominatimApi = nominatim)
        val result = repo.geocode("Jakarta")
        assertTrue(result.isSuccess)
        val value = result.getOrThrow()
        assertEquals(-6.1754049, value.latitude, 0.0000001)
        assertEquals(NominatimApi.PROVIDER_ID, value.providerId)
        assertEquals(1, nominatim.calls)
    }

    @Test
    fun gatewayFailureFallsBackToNominatim() = runBlocking {
        val settings = SettingsRepository(ApplicationProvider.getApplicationContext())
        settings.setAiGatewayUrl("https://127.0.0.1:9")
        val client = AiClient(settings)
        val nominatim = FakeNominatimApi(
            Result.success(
                GeocodeResult(
                    latitude = -6.1754049,
                    longitude = 106.8271680,
                    displayName = "Jakarta",
                    providerId = NominatimApi.PROVIDER_ID
                )
            )
        )
        val repo = GeocodeRepository(aiClient = client, nominatimApi = nominatim)
        val result = repo.geocode("Jakarta")
        assertTrue(result.isSuccess)
        assertEquals(NominatimApi.PROVIDER_ID, result.getOrThrow().providerId)
        assertEquals(1, nominatim.calls)
        settings.setAiGatewayUrl("")
    }

    @Test
    fun bothFailSurfacesNominatimFailure() = runBlocking {
        val settings = SettingsRepository(ApplicationProvider.getApplicationContext())
        settings.setAiGatewayUrl("https://127.0.0.1:9")
        val client = AiClient(settings)
        val nominatim = FakeNominatimApi(
            Result.failure(HarimuHttpException(ApiErrorKind.NOT_FOUND, "nominatim.openstreetmap.org"))
        )
        val repo = GeocodeRepository(aiClient = client, nominatimApi = nominatim)
        val result = repo.geocode("TempatTidakAda12345")
        assertTrue(result.isFailure)
        assertEquals(1, nominatim.calls)
        settings.setAiGatewayUrl("")
    }

    @Test
    fun emptyQueryFailsWithoutCallingProviders() = runBlocking {
        val nominatim = FakeNominatimApi(
            Result.success(
                GeocodeResult(0.0, 0.0, "x", NominatimApi.PROVIDER_ID)
            )
        )
        val repo = GeocodeRepository(aiClient = null, nominatimApi = nominatim)
        val result = repo.geocode("   ")
        assertTrue(result.isFailure)
        assertEquals(0, nominatim.calls)
    }
}
