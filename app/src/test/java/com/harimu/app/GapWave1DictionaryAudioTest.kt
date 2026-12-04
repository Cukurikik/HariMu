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
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Pengunci B-02 (Gelombang 1-B, QW-4): kamus CORE-14 sudah merender sinonim +
 * contoh kalimat di teks hasil DAN melampirkan audio pelafalan sebagai output
 * `pengucapan.mp3` yang diputar `AudioResultPreview` di layar hasil
 * (`ToolResultComponents.kt:145` merutekan output bermime audio ke preview itu).
 *
 * Gateway + audio dipalsukan lewat satu OkHttpClient yang sama: klien itu
 * diinjeksi ke [AiClient] (seam konstruktor Fase 13) dan ke [HarimuHttp]
 * (seam `setClientForTest` Fase 17) — tanpa jaringan nyata. Pola FakeSettings
 * + `setConnectivityForTest(null)` mengikuti `AiClientReliabilityTest`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class GapWave1DictionaryAudioTest {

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
    }

    @After
    fun tearDown() {
        HarimuHttp.resetForTest()
    }

    private fun fakeDictionaryClient(): OkHttpClient = OkHttpClient.Builder().addInterceptor { chain ->
        val request = chain.request()
        val url = request.url.toString()
        when {
            url.contains("/v1/dictionary") -> Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(DICTIONARY_JSON.toResponseBody("application/json".toMediaTypeOrNull()))
                .build()
            url == AUDIO_URL -> Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(ByteArray(16) { it.toByte() }.toResponseBody("audio/mpeg".toMediaTypeOrNull()))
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

    @Test
    fun dictionaryToolRendersSynonymsExamplesAndAttachesAudio() = runBlocking {
        settings.setAiUploadConsent(true)
        val fakeClient = fakeDictionaryClient()
        val aiClient = AiClient(settings, textClient = fakeClient)
        HarimuHttp.setClientForTest(HttpProfile.TEXT, fakeClient)

        val tool = ToolRegistry.allTools.first { it.id == "CORE-14" }
        val ctx = ToolContext(appContext = app, storage = app.container.storage, isEnglish = false, ai = aiClient)
        val progress = tool.run(ctx, ToolInput(textInput = "happy")).toList()
        val done = progress.filterIsInstance<ToolProgress.Done>().single()
        val text = done.result.textOutput.orEmpty()

        assertTrue("Teks hasil harus memuat kata yang dicari", text.contains("happy"))
        assertTrue("Teks hasil harus memuat contoh kalimat", text.contains("Contoh: She felt happy."))
        assertTrue("Teks hasil harus memuat sinonim", text.contains("Sinonim: glad, cheerful"))
        assertTrue("Teks hasil harus memuat antonim", text.contains("Antonim: sad"))
        assertTrue("Ringkasan harus menyebut kata + jumlah makna", done.result.summary.contains("happy"))

        val audio = done.result.outputs.firstOrNull { it.mimeType == "audio/mpeg" }
        assertNotNull("Audio pelafalan harus dilampirkan sebagai output", audio)
        assertEquals("pengucapan.mp3", audio!!.displayName)
        assertTrue("File audio harus ada di penyimpanan", audio.file.exists())
        assertTrue("File audio tidak boleh kosong", audio.file.length() > 0)

        val textFile = done.result.outputs.firstOrNull { it.mimeType == "text/plain" }
        assertNotNull("Hasil teks harus disimpan sebagai file txt", textFile)
    }

    companion object {
        private const val AUDIO_URL = "https://audio.test/happy.mp3"

        // Respons gateway kontrak v2 (C-09): definisi membawa contoh, makna
        // membawa sinonim/antonim, hasil membawa URL audio.
        private const val DICTIONARY_JSON = "{" +
            "\"word\":\"happy\"," +
            "\"phonetic\":\"/ˈhæpi/\"," +
            "\"audioUrl\":\"https://audio.test/happy.mp3\"," +
            "\"meanings\":[{" +
            "\"partOfSpeech\":\"adjective\"," +
            "\"definitions\":[{\"definition\":\"feeling pleasure\",\"example\":\"She felt happy.\"}]," +
            "\"synonyms\":[\"glad\",\"cheerful\"]," +
            "\"antonyms\":[\"sad\"]" +
            "}]," +
            "\"source\":\"free-dictionary\"," +
            "\"totalDefinitions\":1," +
            "\"truncated\":false," +
            "\"mock\":false," +
            "\"quotaRemaining\":9" +
            "}"
    }
}
