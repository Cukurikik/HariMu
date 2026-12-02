package com.harimu.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.ai.AiClient
import com.harimu.app.core.ai.AiException
import com.harimu.app.core.data.AppSettings
import com.harimu.app.core.data.SettingsRepository
import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.NetworkPolicy
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test batas payload AiClient (Fase 17, temuan Fase 16):
 *
 * - L-10: `readJsonObject` tanpa cap — JSON raksasa di-parse ke JsonObject
 *   dan bisa memicu OOM. Sekarang ditolak sebelum parse
 *   (`payload_too_large`) bila melebihi [NetworkPolicy.MAX_JSON_BYTES].
 * - L-09: `toBinary` memuncak ~2x memori (ByteArrayOutputStream yang
 *   membesar ganda + `toByteArray()`). Sekarang, bila panjang
 *   dideklarasikan, baca tepat ke satu ByteArray; bila server mengirim
 *   lebih dari yang dideklarasikan, tetap terbaca penuh (bukan terpotong).
 *
 * Klien diinjeksi lewat konstruktor (seam Fase 13); `HarimuHttp` dipaksa
 * offline-pre-check nonaktif agar test tidak menyentuh jaringan.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class Phase17AiClientLimitsTest {

    private class FakeSettings(context: Context) : SettingsRepository(context) {
        override suspend fun current(): AppSettings = AppSettings(aiGatewayUrl = "https://gateway.test")

        override suspend fun aiToken(): Pair<String, Long> = "fake-token" to (System.currentTimeMillis() / 1000 + 3600)

        override suspend fun aiInstallId(): String = "test-install-id"
    }

    private lateinit var app: Context

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        HarimuHttp.setConnectivityForTest(null)
    }

    private fun response(request: Request, code: Int, body: ResponseBody, contentType: String? = null): Response {
        val builder = Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("OK")
            .body(body)
        if (contentType != null) builder.header("content-type", contentType)
        return builder.build()
    }

    @Test
    fun healthRejectsJsonOverCap() = runBlocking {
        val pad = "a".repeat((NetworkPolicy.MAX_JSON_BYTES + 1).toInt())
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            response(
                chain.request(),
                200,
                """{"status":"ok","pad":"$pad"}""".toResponseBody("application/json".toMediaType())
            )
        }.build()
        val ai = AiClient(FakeSettings(app), textClient = client)
        val error = runCatching { ai.health() }.exceptionOrNull()
        assertTrue(
            "Harus AiException payload_too_large, dapat: $error",
            error is AiException && error.code == "payload_too_large"
        )
    }

    @Test
    fun healthAcceptsSmallJson() = runBlocking {
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            response(
                chain.request(),
                200,
                """{"status":"ok","version":"1.0.0","mode":"live"}""".toResponseBody("application/json".toMediaType())
            )
        }.build()
        val ai = AiClient(FakeSettings(app), textClient = client)
        val payload = ai.health()
        assertEquals("ok", payload["status"]?.jsonPrimitive?.content)
    }

    @Test
    fun generateImageReadsDeclaredLengthExactly() = runBlocking {
        val bytes = byteArrayOf(1, 2, 3, 4, 5)
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            response(chain.request(), 200, bytes.toResponseBody("image/png".toMediaType()), "image/png")
        }.build()
        val ai = AiClient(FakeSettings(app), binaryClient = client)
        val result = ai.generateImage("kucing")
        assertEquals(5, result.bytes.size)
        assertTrue(result.bytes.contentEquals(bytes))
        assertEquals("image/png", result.mime)
    }

    @Test
    fun generateImageReadsBeyondLyingContentLength() = runBlocking {
        // Server mendeklarasikan 3 byte tapi mengirim 5 — jalur probe
        // readBinaryCapped harus tetap mengembalikan kelima byte, bukan
        // memotong diam-diam ke 3.
        val bytes = byteArrayOf(9, 8, 7, 6, 5)
        val lyingBody = object : ResponseBody() {
            override fun contentLength(): Long = 3L
            override fun contentType() = "image/png".toMediaType()
            override fun source() = Buffer().write(bytes)
        }
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            response(chain.request(), 200, lyingBody, "image/png")
        }.build()
        val ai = AiClient(FakeSettings(app), binaryClient = client)
        val result = ai.generateImage("kucing")
        assertEquals(5, result.bytes.size)
        assertTrue(result.bytes.contentEquals(bytes))
    }
}
