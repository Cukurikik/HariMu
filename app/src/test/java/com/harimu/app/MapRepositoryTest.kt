package com.harimu.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.ai.AiClient
import com.harimu.app.core.ai.AiException
import com.harimu.app.core.data.AppSettings
import com.harimu.app.core.data.SettingsRepository
import com.harimu.app.core.map.FlightApi
import com.harimu.app.core.map.FlightState
import com.harimu.app.core.map.FlightStates
import com.harimu.app.core.map.INDONESIA_BBOX
import com.harimu.app.core.map.MapBbox
import com.harimu.app.core.map.MapRepository
import com.harimu.app.core.map.RadarApi
import com.harimu.app.core.map.RadarFrame
import com.harimu.app.core.map.RadarFrames
import com.harimu.app.core.network.ApiErrorKind
import com.harimu.app.core.network.HarimuHttpException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Rantai fallback repository peta (G3-B) — tanpa jaringan nyata.
 *
 * Urutan dibedakan per fungsi (keputusan G3-B): radar gateway dulu →
 * langsung; penerbangan langsung dulu → gateway (kuota anonim OpenSky
 * per-IP). Consent dicek sebelum rantai radar bila langkah gateway akan
 * jalan; pada penerbangan, penolakan consent di langkah gateway (terakhir)
 * mengakhiri rantai dengan error consent.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class MapRepositoryTest {

    private class FakeSettings(context: Context) : SettingsRepository(context) {
        override suspend fun current(): AppSettings = AppSettings(aiGatewayUrl = "https://gateway.test")

        override suspend fun aiToken(): Pair<String, Long> = "fake-token" to (System.currentTimeMillis() / 1000 + 3600)

        override suspend fun aiInstallId(): String = "test-install-id"
    }

    private class FakeRadarApi(private val result: RadarFrames? = null, private val failure: Throwable? = null) :
        RadarApi {
        var calls = 0
        override suspend fun fetchFrames(): RadarFrames {
            calls++
            failure?.let { throw it }
            return result ?: error("FakeRadarApi tanpa hasil")
        }
    }

    private class FakeFlightApi(private val result: FlightStates? = null, private val failure: Throwable? = null) :
        FlightApi {
        var calls = 0
        override suspend fun fetchStates(bbox: MapBbox): FlightStates {
            calls++
            failure?.let { throw it }
            return result ?: error("FakeFlightApi tanpa hasil")
        }
    }

    private lateinit var app: Context
    private lateinit var settings: FakeSettings
    private lateinit var aiClient: AiClient

    @Before
    fun setUp() = runBlocking {
        app = ApplicationProvider.getApplicationContext()
        settings = FakeSettings(app)
        aiClient = AiClient(settings)
        settings.setAiUploadConsent(false)
        settings.setProviderOverride("CORE-31", "")
        settings.setProviderOverride("CORE-32", "")
    }

    private fun repository(
        gatewayRadar: RadarApi = FakeRadarApi(FAKE_FRAMES),
        directRadar: RadarApi = FakeRadarApi(FAKE_FRAMES),
        gatewayFlights: FlightApi = FakeFlightApi(FAKE_STATES),
        directFlights: FlightApi = FakeFlightApi(FAKE_STATES)
    ) = MapRepository(
        aiClient = aiClient,
        settings = settings,
        health = null,
        gatewayRadar = gatewayRadar,
        directRadar = directRadar,
        gatewayFlights = gatewayFlights,
        directFlights = directFlights
    )

    @Test
    fun radarUsesGatewayFirst() = runBlocking {
        settings.setAiUploadConsent(true)
        val direct = FakeRadarApi(FAKE_FRAMES)
        val outcome = repository(directRadar = direct).refreshRadar(isEnglish = false).getOrThrow()
        assertEquals("gateway-radar", outcome.providerId)
        assertFalse(outcome.fromFallback)
        assertEquals(0, direct.calls)
    }

    @Test
    fun radarFallsBackToDirectWhenGatewayFails() = runBlocking {
        settings.setAiUploadConsent(true)
        val gateway = FakeRadarApi(failure = HarimuHttpException(ApiErrorKind.PROVIDER_DOWN, "Gateway"))
        val direct = FakeRadarApi(FAKE_FRAMES)
        val outcome = repository(gatewayRadar = gateway, directRadar = direct)
            .refreshRadar(isEnglish = false).getOrThrow()
        assertEquals("rainviewer-direct", outcome.providerId)
        assertTrue(outcome.fromFallback)
        assertEquals(1, gateway.calls)
        assertEquals(1, direct.calls)
    }

    @Test
    fun radarConsentRejectionBlocksChainBeforeDirect() = runBlocking {
        val gateway = FakeRadarApi(FAKE_FRAMES)
        val direct = FakeRadarApi(FAKE_FRAMES)
        try {
            repository(gatewayRadar = gateway, directRadar = direct)
                .refreshRadar(isEnglish = false).getOrThrow()
            fail("tanpa consent harus melempar upload_consent_required")
        } catch (error: AiException) {
            assertEquals("upload_consent_required", error.code)
        }
        assertEquals("gateway tidak boleh dipanggil", 0, gateway.calls)
        assertEquals("langsung tidak boleh dipanggil (consent memblokir rantai)", 0, direct.calls)
    }

    @Test
    fun radarDirectOnlySkipsGateway() = runBlocking {
        val gateway = FakeRadarApi(FAKE_FRAMES)
        val direct = FakeRadarApi(FAKE_FRAMES)
        val outcome = repository(gatewayRadar = gateway, directRadar = direct)
            .refreshRadar(isEnglish = false, allowGateway = false).getOrThrow()
        assertEquals("rainviewer-direct", outcome.providerId)
        assertEquals(0, gateway.calls)
        assertEquals(1, direct.calls)
    }

    @Test
    fun radarCachesFramesForTenMinutes() = runBlocking {
        settings.setAiUploadConsent(true)
        val gateway = FakeRadarApi(FAKE_FRAMES)
        val repo = repository(gatewayRadar = gateway)
        repo.refreshRadar(isEnglish = false).getOrThrow()
        repo.refreshRadar(isEnglish = false).getOrThrow()
        assertEquals("panggilan kedua harus dari cache", 1, gateway.calls)
        repo.refreshRadar(isEnglish = false, force = true).getOrThrow()
        assertEquals("force harus memanggil lagi", 2, gateway.calls)
    }

    @Test
    fun radarOverrideForcesDirectWithoutConsent() = runBlocking {
        settings.setProviderOverride("CORE-31", "rainviewer-direct")
        val gateway = FakeRadarApi(FAKE_FRAMES)
        val direct = FakeRadarApi(FAKE_FRAMES)
        val outcome = repository(gatewayRadar = gateway, directRadar = direct)
            .refreshRadar(isEnglish = false).getOrThrow()
        assertEquals("rainviewer-direct", outcome.providerId)
        assertEquals("override langsung = gateway tidak dipanggil", 0, gateway.calls)
        assertEquals(1, direct.calls)
    }

    @Test
    fun flightsUsesDirectFirst() = runBlocking {
        val gateway = FakeFlightApi(FAKE_STATES)
        val outcome = repository(gatewayFlights = gateway)
            .refreshFlights(INDONESIA_BBOX, isEnglish = false).getOrThrow()
        assertEquals("opensky-direct", outcome.providerId)
        assertFalse(outcome.fromFallback)
        assertEquals(0, gateway.calls)
    }

    @Test
    fun flightsFallsBackToGatewayWhenDirectFails() = runBlocking {
        settings.setAiUploadConsent(true)
        val direct = FakeFlightApi(failure = HarimuHttpException(ApiErrorKind.PROVIDER_DOWN, "OpenSky"))
        val gateway = FakeFlightApi(FAKE_STATES)
        val outcome = repository(directFlights = direct, gatewayFlights = gateway)
            .refreshFlights(INDONESIA_BBOX, isEnglish = false).getOrThrow()
        assertEquals("gateway-flights", outcome.providerId)
        assertTrue(outcome.fromFallback)
        assertEquals(1, direct.calls)
        assertEquals(1, gateway.calls)
    }

    @Test
    fun flightsConsentRejectionSurfacesWhenDirectFails() = runBlocking {
        val direct = FakeFlightApi(failure = HarimuHttpException(ApiErrorKind.PROVIDER_DOWN, "OpenSky"))
        val gateway = FakeFlightApi(FAKE_STATES)
        try {
            repository(directFlights = direct, gatewayFlights = gateway)
                .refreshFlights(INDONESIA_BBOX, isEnglish = false).getOrThrow()
            fail("tanpa consent + langsung gagal harus melempar upload_consent_required")
        } catch (error: AiException) {
            assertEquals("upload_consent_required", error.code)
        }
        assertEquals(1, direct.calls)
        assertEquals("consent dicek sebelum gateway dipanggil", 0, gateway.calls)
    }

    @Test
    fun flightsRejectsInvalidBboxBeforeAnyCall() = runBlocking {
        val direct = FakeFlightApi(FAKE_STATES)
        val gateway = FakeFlightApi(FAKE_STATES)
        try {
            repository(directFlights = direct, gatewayFlights = gateway)
                .refreshFlights(MapBbox(6.0, 95.0, -11.0, 141.0), isEnglish = false).getOrThrow()
            fail("bbox terbalik harus melempar")
        } catch (error: IllegalArgumentException) {
            assertTrue(error.message!!.contains("latMin"))
        }
        assertEquals(0, direct.calls)
        assertEquals(0, gateway.calls)
    }

    companion object {
        val FAKE_FRAMES = RadarFrames(
            host = "https://tilecache.rainviewer.com",
            generated = 1796589322L,
            past = listOf(RadarFrame("/v2/radar/1796589000", 1796589000L)),
            nowcast = emptyList()
        )

        val FAKE_STATES = FlightStates(
            states = listOf(
                FlightState(
                    icao24 = "7c6b2d",
                    callsign = "TGW584",
                    originCountry = "Indonesia",
                    longitude = 106.65,
                    latitude = -6.12,
                    baroAltitude = 10668.0,
                    onGround = false,
                    velocity = 232.5,
                    trueTrack = 95.0,
                    verticalRate = 0.0,
                    geoAltitude = 10972.8,
                    squawk = "1000"
                )
            ),
            serverTime = 1796589322L
        )
    }
}
