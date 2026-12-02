package com.harimu.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.ai.AiClient
import com.harimu.app.core.data.AppSettings
import com.harimu.app.core.data.SettingsRepository
import com.harimu.app.core.network.HarimuHttp
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test keandalan AiClient (Fase 13, sisa Fase 10):
 *
 * - RED 1: pembatalan in-flight `blockingCall` — `invokeOnCompletion` biasa
 *   hanya jalan saat job SELESAI, sehingga `call.cancel()` tidak pernah
 *   dipanggil selama `call.execute()` masih terblokir (F4 membuktikan pola
 *   yang sama pada CloudUploader).
 * - RED 2: idempotensi POST — `authed()` tidak mengirim `Idempotency-Key`,
 *   sehingga retry (IOException / 401-refresh) mengulang POST yang sama
 *   tanpa kunci; di sisi gateway itu berarti kuota terpotong dua kali dan
 *   video-job bisa terduplikasi (terbukti live: kuota 0→1 pada 501).
 * - Penjaga: GET tidak boleh membawa kunci.
 *
 * Klien diinjeksi lewat konstruktor (seam Fase 13); `HarimuHttp` dipaksa
 * offline-pre-check nonaktif (`setConnectivityForTest(null)`) agar test
 * tidak menyentuh jaringan.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class AiClientReliabilityTest {

    private class FakeSettings(context: Context) : SettingsRepository(context) {
        var savedToken: String? = null

        override suspend fun current(): AppSettings = AppSettings(aiGatewayUrl = "https://gateway.test")

        override suspend fun aiToken(): Pair<String, Long> = "fake-token" to (System.currentTimeMillis() / 1000 + 3600)

        override suspend fun aiInstallId(): String = "test-install-id"

        override suspend fun saveAiToken(token: String, expiresAtEpochSec: Long) {
            savedToken = token
        }
    }

    private lateinit var app: Context

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        HarimuHttp.setConnectivityForTest(null)
    }

    private fun jsonResponse(request: okhttp3.Request, code: Int, body: String): Response = Response.Builder()
        .request(request)
        .protocol(Protocol.HTTP_1_1)
        .code(code)
        .message(if (code == 200) "OK" else "Error")
        .body(body.toResponseBody("application/json".toMediaTypeOrNull()))
        .build()

    @Test
    fun cancelledTranslateCancelsInFlightCall() = runBlocking {
        val callStarted = CountDownLatch(1)
        val cancelSeen = AtomicBoolean(false)
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            callStarted.countDown()
            // Blokir sampai panggilan dibatalkan (mensimulasikan server lambat).
            // Batas 30 dtk agar test RED tidak menggantung executor selamanya:
            // tanpa perbaikan, call tidak pernah dibatalkan dan loop ini hanya
            // berhenti oleh batas waktu.
            val deadline = System.currentTimeMillis() + 30_000
            while (!chain.call().isCanceled() && System.currentTimeMillis() < deadline) Thread.sleep(5)
            cancelSeen.set(chain.call().isCanceled())
            jsonResponse(chain.request(), 200, """{"text":"hello","mock":false,"quotaRemaining":19}""")
        }.build()
        val ai = AiClient(FakeSettings(app), textClient = client)

        val job = async(start = CoroutineStart.UNDISPATCHED) { ai.translate("halo", "id", "en") }
        assertTrue(callStarted.await(10, TimeUnit.SECONDS))

        job.cancel()
        val finished = withTimeoutOrNull(10_000) {
            job.join()
            true
        } ?: false
        assertTrue(
            "translate() harus selesai setelah dibatalkan, bukan menggantung di call.execute()",
            finished
        )
        assertTrue("Panggilan HTTP harus dibatalkan saat coroutine dibatalkan", cancelSeen.get())
        val error = runCatching { job.await() }.exceptionOrNull()
        assertTrue(
            "Harus CancellationException (bukan timeout test), dapat: $error",
            error is CancellationException && error !is TimeoutCancellationException
        )
    }

    @Test
    fun postRetrySendsSameIdempotencyKey() = runBlocking {
        val keys = mutableListOf<String?>()
        var attempts = 0
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            keys.add(chain.request().header("Idempotency-Key"))
            attempts++
            if (attempts == 1) throw IOException("simulasi putus")
            jsonResponse(chain.request(), 200, """{"text":"hello","mock":false,"quotaRemaining":19}""")
        }.build()
        val ai = AiClient(FakeSettings(app), textClient = client)

        val result = ai.translate("halo", "id", "en")
        assertEquals("hello", result.text)
        assertEquals(2, attempts)
        assertEquals(2, keys.size)
        assertNotNull("POST harus membawa Idempotency-Key", keys[0])
        assertEquals("Retry POST harus memakai kunci yang sama dengan percobaan pertama", keys[0], keys[1])
    }

    @Test
    fun post401RefreshReusesSameIdempotencyKey() = runBlocking {
        val translateKeys = mutableListOf<String?>()
        var translateAttempts = 0
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            when (chain.request().url.encodedPath) {
                "/v1/install" -> jsonResponse(
                    chain.request(),
                    200,
                    """{"token":"fake-token-2","expiresAt":${System.currentTimeMillis() / 1000 + 3600}}"""
                )
                else -> {
                    translateKeys.add(chain.request().header("Idempotency-Key"))
                    translateAttempts++
                    if (translateAttempts == 1) {
                        jsonResponse(chain.request(), 401, """{"code":"unauthorized","message":"token kedaluwarsa"}""")
                    } else {
                        jsonResponse(chain.request(), 200, """{"text":"hello","mock":false,"quotaRemaining":19}""")
                    }
                }
            }
        }.build()
        val ai = AiClient(FakeSettings(app), textClient = client)

        val result = ai.translate("halo", "id", "en")
        assertEquals("hello", result.text)
        assertEquals(2, translateAttempts)
        assertEquals(2, translateKeys.size)
        assertNotNull("POST harus membawa Idempotency-Key", translateKeys[0])
        assertEquals(
            "Refresh 401 harus memakai kunci yang sama (satu intent = satu kunci)",
            translateKeys[0],
            translateKeys[1]
        )
    }

    @Test
    fun getSendsNoIdempotencyKey() = runBlocking {
        var key: String? = "belum-diperiksa"
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            key = chain.request().header("Idempotency-Key")
            jsonResponse(chain.request(), 200, """{"used":3,"limit":20,"resetsInSec":3600}""")
        }.build()
        val ai = AiClient(FakeSettings(app), textClient = client)

        val quota = ai.quota()
        assertEquals(3, quota.used)
        assertNull("GET tidak boleh membawa Idempotency-Key", key)
    }
}
