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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Tool CORE-29 Cek Tata Bahasa (G2-F, S-8) — jalur gateway + fallback
 * langsung, tanpa jaringan nyata. Pola FakeSettings + klien OkHttp palsu
 * yang sama mengikuti `GapWave1DictionaryAudioTest`: klien itu diinjeksi
 * ke [AiClient] (seam konstruktor Fase 13) dan ke [HarimuHttp]
 * (seam `setClientForTest` Fase 17).
 *
 * Gateway 429 dipalsukan dengan body `{"code":"rate_limited",...,
 * "retryable":false}` supaya [AiClient] TIDAK me-retry (429 tanpa flag
 * itu juga tidak retryable, tetapi eksplisit lebih aman) dan rantai
 * fallback langsung ke LanguageTool.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class GrammarToolTest {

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

    private fun fakeGrammarClient(gatewayCode: Int, gatewayBody: String): OkHttpClient =
        OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            val url = request.url.toString()
            when {
                url.contains("/v1/grammar-check") -> Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(gatewayCode)
                    .message(if (gatewayCode == 200) "OK" else "Too Many Requests")
                    .body(gatewayBody.toResponseBody("application/json".toMediaTypeOrNull()))
                    .build()
                url == "https://api.languagetool.org/v2/check" -> Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(DIRECT_JSON.toResponseBody("application/json".toMediaTypeOrNull()))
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

    private fun runGrammarTool(
        text: String,
        language: String = "en-US",
        gatewayCode: Int = 200,
        gatewayBody: String = GATEWAY_JSON
    ): ToolProgress.Done = runBlocking {
        settings.setAiUploadConsent(true)
        val fakeClient = fakeGrammarClient(gatewayCode, gatewayBody)
        val aiClient = AiClient(settings, textClient = fakeClient)
        HarimuHttp.setClientForTest(HttpProfile.TEXT, fakeClient)

        val tool = ToolRegistry.allTools.first { it.id == "CORE-29" }
        val ctx = ToolContext(appContext = app, storage = app.container.storage, isEnglish = false, ai = aiClient)
        val input = ToolInput(textInput = text, params = mapOf("lang" to language))
        val progress = tool.run(ctx, input).toList()
        progress.filterIsInstance<ToolProgress.Done>().single()
    }

    @Test
    fun grammarToolRendersMatchesAndSuggestionsViaGateway() {
        val done = runGrammarTool("This are a test.")
        val text = done.result.textOutput.orEmpty()

        assertTrue("Teks hasil harus memuat saran perbaikan", text.contains("These"))
        assertTrue("Teks hasil harus memuat ID aturan", text.contains("THIS_NNS"))
        assertTrue("Teks hasil harus memuat jumlah temuan", text.contains("Ditemukan 2 masalah"))
        assertTrue("Teks hasil harus menyebut sumber gateway", text.contains("Sumber: LanguageTool via gateway"))
        assertTrue("Ringkasan harus menyebut jumlah masalah", done.result.summary.contains("2 masalah"))
        assertTrue("Ringkasan harus menyebut sisa kuota", done.result.summary.contains("sisa kuota: 4"))

        val textFile = done.result.outputs.firstOrNull { it.mimeType == "text/plain" }
        assertNotNull("Hasil teks harus disimpan sebagai file txt", textFile)
        assertTrue("File txt harus ada di penyimpanan", textFile!!.file.exists())
    }

    @Test
    fun grammarToolFallsBackToDirectWhenGatewayRateLimited() {
        val done = runGrammarTool(
            text = "I has a book, and their is many mistake.",
            gatewayCode = 429,
            gatewayBody = """{"code":"rate_limited","message":"Batas pemakaian tercapai","retryable":false}"""
        )
        val text = done.result.textOutput.orEmpty()

        assertTrue("Fallback harus menyebut sumber langsung", text.contains("Sumber: langsung, LanguageTool"))
        assertTrue("Fallback harus memuat temuan dari respons langsung", text.contains("MANY_NN"))
        assertTrue("Fallback harus memuat saran dari respons langsung", text.contains("many mistakes"))
        assertTrue(
            "Ringkasan fallback harus menyebut LanguageTool langsung",
            done.result.summary.contains("langsung: LanguageTool")
        )
    }

    @Test
    fun grammarToolShowsNoIssuesForCleanText() {
        val done = runGrammarTool(
            text = "This is a test.",
            gatewayBody = """{"language":{"name":"English (US)","code":"en-US"},"matches":[],""" +
                """"totalMatches":0,"truncated":false,"mock":false,"quotaRemaining":4}"""
        )
        val text = done.result.textOutput.orEmpty()
        assertTrue("Teks bersih harus dinyatakan tanpa masalah", text.contains("Tidak ditemukan masalah"))
        assertTrue("Ringkasan teks bersih harus 0 masalah", done.result.summary.contains("0 masalah"))
    }

    @Test
    fun grammarToolRejectsUnsupportedLanguage() {
        try {
            runGrammarTool(text = "Ini adalah tes.", language = "id")
            fail("Bahasa 'id' harus ditolak sebelum ada panggilan jaringan")
        } catch (error: IllegalArgumentException) {
            assertTrue(
                "Pesan harus menjelaskan bahasa tidak didukung",
                error.message.orEmpty().contains("tidak didukung")
            )
        }
    }

    @Test
    fun grammarToolRejectsEmptyText() {
        try {
            runGrammarTool(text = "   ")
            fail("Teks kosong harus ditolak")
        } catch (error: IllegalArgumentException) {
            assertTrue(error.message.orEmpty().contains("Tulis teks"))
        }
    }

    companion object {
        // Respons gateway kontrak G2-F (bentuk ternormalisasi AiGrammarResult).
        private const val GATEWAY_JSON = "{" +
            "\"language\":{\"name\":\"English (US)\",\"code\":\"en-US\"}," +
            "\"detectedLanguage\":{\"name\":\"English (US)\",\"code\":\"en-US\",\"confidence\":0.99}," +
            "\"matches\":[{" +
            "\"ruleId\":\"THIS_NNS\"," +
            "\"message\":\"The singular demonstrative pronoun ‘this’ does not agree with the plural verb.\"," +
            "\"shortMessage\":\"Grammatical problem: use ‘these’\"," +
            "\"replacements\":[\"These\"]," +
            "\"offset\":0,\"length\":4," +
            "\"context\":\"This are a test.\",\"contextOffset\":0," +
            "\"sentence\":\"This are a test.\"" +
            "},{" +
            "\"ruleId\":\"PLURAL_VERB_AFTER_THIS\"," +
            "\"message\":\"The verb ‘are’ is plural. Did you mean: “is”?\"," +
            "\"shortMessage\":\"Grammar error\"," +
            "\"replacements\":[\"is\"]," +
            "\"offset\":5,\"length\":3," +
            "\"context\":\"This are a test.\",\"contextOffset\":5," +
            "\"sentence\":\"This are a test.\"" +
            "}]," +
            "\"totalMatches\":2,\"truncated\":false,\"mock\":false,\"quotaRemaining\":4" +
            "}"

        // Respons mentah LanguageTool (bentuk /v2/check) — 1 match MANY_NN.
        private const val DIRECT_JSON = "{" +
            "\"software\":{\"name\":\"LanguageTool\",\"version\":\"6.9-SNAPSHOT\",\"apiVersion\":1}," +
            "\"warnings\":{\"incompleteResults\":false}," +
            "\"language\":{\"name\":\"English (US)\",\"code\":\"en-US\"," +
            "\"detectedLanguage\":{\"name\":\"English (US)\",\"code\":\"en-US\",\"confidence\":0.99}}," +
            "\"matches\":[{" +
            "\"type\":{\"typeName\":\"Other\"}," +
            "\"rule\":{\"id\":\"MANY_NN\",\"description\":\"Possible agreement error\"," +
            "\"issueType\":\"misspelling\"," +
            "\"category\":{\"id\":\"MISC\",\"name\":\"Miscellaneous\"}}," +
            "\"message\":\"Possible agreement error. The noun ‘mistake’ seems to be countable;" +
            " consider using: “many mistakes”.\"," +
            "\"shortMessage\":\"Grammatical problem\"," +
            "\"replacements\":[{\"value\":\"many mistakes\"}]," +
            "\"offset\":44,\"length\":12," +
            "\"context\":{\"text\":\"... are a test. I has a book, and their is many mistake.\"," +
            "\"offset\":43,\"length\":12}," +
            "\"sentence\":\"I has a book, and their is many mistake.\"" +
            "}]" +
            "}"
    }
}
