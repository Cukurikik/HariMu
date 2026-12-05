package com.harimu.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.ai.AiClient
import com.harimu.app.core.data.AppSettings
import com.harimu.app.core.data.SettingsRepository
import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.HttpProfile
import com.harimu.app.core.toolapi.ToolContext
import com.harimu.app.core.toolapi.ToolInput
import com.harimu.app.core.toolapi.ToolProgress
import com.harimu.app.core.toolapi.ToolRegistry
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowStatFs

/**
 * Tool CORE-30 Data Negara (G2-H, S-10) — jalur gateway + fallback
 * langsung, tanpa jaringan nyata. Pola FakeSettings + klien OkHttp palsu
 * mengikuti `MusicToolTest` (G2-G): klien diinjeksi ke [AiClient] (seam
 * konstruktor Fase 13) dan ke [HarimuHttp] (seam `setClientForTest`
 * Fase 17).
 *
 * Gateway 429 dipalsukan dengan body `{"code":"rate_limited",...,
 * "retryable":false}` supaya [AiClient] TIDAK me-retry dan rantai fallback
 * langsung ke World Bank. Fixture populasi memakai baris live verbatim
 * (2025 → 285.721.236, 2024 → 283.487.931).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class CountryToolTest {

    private class FakeSettings(context: Context) : SettingsRepository(context) {
        override suspend fun current(): AppSettings = AppSettings(aiGatewayUrl = "https://gateway.test")

        override suspend fun aiToken(): Pair<String, Long> = "fake-token" to (System.currentTimeMillis() / 1000 + 3600)

        override suspend fun aiInstallId(): String = "test-install-id"
    }

    private lateinit var app: HariMuApp
    private lateinit var settings: FakeSettings

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        settings = FakeSettings(app)
        HarimuHttp.setConnectivityForTest(null)
        ShadowStatFs.registerStats(
            app.container.storage.outputsDir.absolutePath,
            2 * 1024 * 1024,
            1024 * 1024,
            1024 * 1024
        )
    }

    @After
    fun tearDown() {
        HarimuHttp.resetForTest()
    }

    private fun fakeCountryClient(gatewayCode: Int, gatewayBody: String): OkHttpClient =
        OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            val url = request.url.toString()
            when {
                url.contains("/v1/country-data") -> Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(gatewayCode)
                    .message(if (gatewayCode == 200) "OK" else "Too Many Requests")
                    .body(gatewayBody.toResponseBody("application/json".toMediaTypeOrNull()))
                    .build()
                url.contains("/v2/country/ID/indicator/") -> Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(POPULATION_JSON.toResponseBody("application/json".toMediaTypeOrNull()))
                    .build()
                url.contains("/v2/country/ID") -> Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(COUNTRY_META_JSON.toResponseBody("application/json".toMediaTypeOrNull()))
                    .build()
                url.contains("/v2/country/") -> Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(MESSAGE_JSON.toResponseBody("application/json".toMediaTypeOrNull()))
                    .build()
                else -> Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(404)
                    .message("Not Found")
                    .body("".toResponseBody(null))
                    .build()
            }
        }.build()

    private fun runCountryTool(
        code: String,
        indicator: String = "all",
        gatewayCode: Int = 200,
        gatewayBody: String = GATEWAY_JSON
    ): ToolProgress.Done = runBlocking {
        settings.setAiUploadConsent(true)
        val fakeClient = fakeCountryClient(gatewayCode, gatewayBody)
        val aiClient = AiClient(settings, textClient = fakeClient)
        HarimuHttp.setClientForTest(HttpProfile.TEXT, fakeClient)

        val tool = ToolRegistry.allTools.first { it.id == "CORE-30" }
        val ctx = ToolContext(appContext = app, storage = app.container.storage, isEnglish = false, ai = aiClient)
        val input = ToolInput(textInput = code, params = mapOf("indicator" to indicator))
        val progress = tool.run(ctx, input).toList()
        progress.filterIsInstance<ToolProgress.Done>().single()
    }

    @Test
    fun countryToolFetchesViaGateway() {
        val done = runCountryTool("ID")
        assertEquals("Harus ada 1 keluaran (txt)", 1, done.result.outputs.size)

        val textFile = done.result.outputs.firstOrNull { it.mimeType == "text/plain" }
        assertNotNull("Keluaran txt harus ada", textFile)
        assertTrue("Berkas txt keluaran harus ada di penyimpanan", textFile!!.file.exists())
        val text = textFile.file.readText()
        assertTrue("Keluaran harus memuat nama negara", text.contains("Indonesia"))
        assertTrue("Keluaran harus memuat ibu kota", text.contains("Ibu kota: Jakarta"))
        assertTrue("Keluaran harus memuat label indikator", text.contains("Populasi"))
        assertTrue("Keluaran harus memuat populasi terformat", text.contains("285.721.236"))
        assertTrue("Keluaran harus memuat grafik batang teks", text.contains("2025 |"))
        assertTrue("Keluaran harus menyebut sumber gateway", text.contains("Sumber: World Bank via gateway"))
        assertTrue(
            "Keluaran harus memuat atribusi CC BY 4.0",
            text.contains("World Development Indicators (CC BY 4.0)")
        )
        assertTrue("Ringkasan harus menyebut negara", done.result.summary.contains("Indonesia"))
        assertTrue("Ringkasan harus menyebut populasi", done.result.summary.contains("Populasi 285.721.236"))
        assertTrue("Ringkasan harus menyebut sisa kuota", done.result.summary.contains("sisa kuota: 4"))
    }

    @Test
    fun countryToolFallsBackToDirectWhenGatewayRateLimited() {
        val done = runCountryTool(
            "ID",
            indicator = "SP.POP.TOTL",
            gatewayCode = 429,
            gatewayBody = """{"code":"rate_limited","message":"Batas pemakaian tercapai","retryable":false}"""
        )
        val text = done.result.textOutput.orEmpty()
        assertTrue(
            "Fallback harus menyebut World Bank langsung",
            text.contains("Sumber: langsung, World Bank (api.worldbank.org)")
        )
        assertTrue("Fallback harus memuat nama negara", text.contains("Indonesia"))
        assertTrue("Fallback harus memuat populasi live", text.contains("285.721.236"))
        assertTrue(
            "Fallback harus memuat atribusi CC BY 4.0",
            text.contains("World Development Indicators (CC BY 4.0)")
        )
        assertTrue(
            "Ringkasan fallback harus menyebut World Bank langsung",
            done.result.summary.contains("langsung: World Bank")
        )
    }

    @Test
    fun countryToolFailsWhenCountryNotFound() {
        try {
            runCountryTool(
                "XX",
                gatewayCode = 404,
                gatewayBody = """{"error":"Negara tidak ditemukan","code":"not_found","retryable":false}"""
            )
            fail("Negara tak dikenal harus gagal")
        } catch (error: IllegalStateException) {
            assertTrue(
                "Pesan harus menjelaskan negara tidak ditemukan",
                error.message.orEmpty().contains("tidak ditemukan")
            )
        }
    }

    @Test
    fun countryToolRejectsInvalidCode() {
        try {
            runCountryTool("IND")
            fail("Kode 3 huruf harus ditolak sebelum jaringan")
        } catch (error: IllegalArgumentException) {
            assertTrue(
                "Pesan harus meminta kode 2 huruf",
                error.message.orEmpty().contains("2 huruf")
            )
        }
    }

    @Test
    fun countryToolSingleIndicatorOnly() {
        val single = GATEWAY_JSON_SINGLE_POPULATION
        val done = runCountryTool("ID", indicator = "SP.POP.TOTL", gatewayBody = single)
        val text = done.result.textOutput.orEmpty()
        assertTrue("Indikator tunggal harus memuat Populasi", text.contains("Populasi"))
        assertTrue("Indikator tunggal tidak boleh memuat PDB", !text.contains("PDB"))
        assertTrue("Ringkasan harus menyebut 1 indikator", done.result.summary.contains("1 indikator"))
    }

    companion object {
        private const val COUNTRY_META_JSON = "[{\"page\":1,\"pages\":1,\"per_page\":50,\"total\":1}," +
            "[{\"id\":\"IDN\",\"iso2Code\":\"ID\",\"name\":\"Indonesia\"," +
            "\"region\":{\"id\":\"EAP\",\"value\":\"East Asia & Pacific\"}," +
            "\"incomeLevel\":{\"id\":\"UMC\",\"value\":\"Upper middle income\"}," +
            "\"capitalCity\":\"Jakarta\",\"longitude\":\"113.9213\",\"latitude\":\"-0.7893\"}]]"

        // Dua baris populasi LIVE VERBATIM (api.worldbank.org, G2-H).
        private const val POPULATION_JSON = "[{\"page\":1,\"pages\":1,\"per_page\":5,\"total\":2," +
            "\"lastupdated\":\"2026-11-11\"}," +
            "[{\"indicator\":{\"id\":\"SP.POP.TOTL\",\"value\":\"Population, total\"}," +
            "\"country\":{\"id\":\"ID\",\"value\":\"Indonesia\"},\"countryiso3code\":\"IDN\"," +
            "\"date\":\"2025\",\"value\":285721236,\"unit\":\"\",\"obs_status\":\"\",\"decimal\":0}," +
            "{\"indicator\":{\"id\":\"SP.POP.TOTL\",\"value\":\"Population, total\"}," +
            "\"country\":{\"id\":\"ID\",\"value\":\"Indonesia\"},\"countryiso3code\":\"IDN\"," +
            "\"date\":\"2024\",\"value\":283487931,\"unit\":\"\",\"obs_status\":\"\",\"decimal\":0}]]"

        private const val MESSAGE_JSON = "[{\"message\":[{\"id\":\"120\",\"key\":\"Invalid value\"," +
            "\"value\":\"The provided parameter value is not valid\"}]}]"

        // Respons gateway kontrak G2-H (bentuk ternormalisasi AiCountryDataResult).
        private const val GATEWAY_JSON = "{" +
            "\"country\":{\"code\":\"ID\",\"name\":\"Indonesia\",\"iso3\":\"IDN\"," +
            "\"region\":\"East Asia & Pacific\",\"incomeLevel\":\"Upper middle income\"," +
            "\"capital\":\"Jakarta\",\"longitude\":113.9213,\"latitude\":-0.7893}," +
            "\"indicators\":[" +
            "{\"code\":\"SP.POP.TOTL\",\"name\":\"Population, total\",\"unit\":\"\"," +
            "\"values\":[{\"year\":2025,\"value\":285721236},{\"year\":2024,\"value\":283487931}]}," +
            "{\"code\":\"NY.GDP.MKTP.CD\",\"name\":\"GDP (current US$)\",\"unit\":\"\"," +
            "\"values\":[{\"year\":2024,\"value\":1396300000000}]}," +
            "{\"code\":\"NY.GDP.PCAP.CD\",\"name\":\"GDP per capita (current US$)\",\"unit\":\"\"," +
            "\"values\":[{\"year\":2024,\"value\":4925.43}]}," +
            "{\"code\":\"SP.DYN.LE00.IN\",\"name\":\"Life expectancy at birth, total (years)\",\"unit\":\"\"," +
            "\"values\":[{\"year\":2024,\"value\":71.3}]}," +
            "{\"code\":\"SP.URB.TOTL.IN.ZS\",\"name\":\"Urban population (% of total population)\",\"unit\":\"\"," +
            "\"values\":[{\"year\":2024,\"value\":58.8}]}," +
            "{\"code\":\"SL.UEM.TOTL.ZS\",\"name\":\"Unemployment, total " +
            "(% of total labor force) (modeled ILO estimate)\",\"unit\":\"\"," +
            "\"values\":[{\"year\":2024,\"value\":3.2}]}]," +
            "\"mock\":false,\"quotaRemaining\":4" +
            "}"

        private const val GATEWAY_JSON_SINGLE_POPULATION = "{" +
            "\"country\":{\"code\":\"ID\",\"name\":\"Indonesia\",\"iso3\":\"IDN\"," +
            "\"region\":\"East Asia & Pacific\",\"incomeLevel\":\"Upper middle income\"," +
            "\"capital\":\"Jakarta\",\"longitude\":113.9213,\"latitude\":-0.7893}," +
            "\"indicators\":[" +
            "{\"code\":\"SP.POP.TOTL\",\"name\":\"Population, total\",\"unit\":\"\"," +
            "\"values\":[{\"year\":2025,\"value\":285721236},{\"year\":2024,\"value\":283487931}]}]," +
            "\"mock\":false,\"quotaRemaining\":4" +
            "}"
    }
}
