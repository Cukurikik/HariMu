package com.harimu.app

import android.content.Context
import android.net.ConnectivityManager
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.network.ApiErrorKind
import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.HarimuHttpClientFactory
import com.harimu.app.core.network.HarimuHttpException
import com.harimu.app.core.network.HarimuUserAgent
import com.harimu.app.core.network.HostThrottle
import com.harimu.app.core.network.HostThrottleRule
import com.harimu.app.core.network.HttpProfile
import com.harimu.app.core.network.NetworkConnectivity
import com.harimu.app.core.network.NetworkPolicy
import com.harimu.app.core.network.RetryInterceptor
import com.harimu.app.core.network.RetryPolicy
import com.harimu.app.core.network.UserAgentInterceptor
import com.harimu.app.core.network.isFallbackable
import com.harimu.app.core.network.mapHttpStatus
import com.harimu.app.core.network.mapIoException
import com.harimu.app.core.network.mapThrowable
import com.harimu.app.core.network.userMessage
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.ArrayDeque
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.SerializationException
import okhttp3.Call
import okhttp3.Connection
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test fondasi F-1 (HarimuHttp): error mapping, retry terpadu, throttle per
 * host, profil timeout, User-Agent, decode bersama, dan pre-check offline.
 * Tanpa server: interceptor diuji lewat `Interceptor.Chain` palsu, throttle
 * lewat jam palsu — tanpa dependency baru (tanpa MockWebServer).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class HarimuHttpTest {

    @After
    fun tearDown() {
        HarimuHttp.resetForTest()
    }

    // ---- Error mapping (C-03) ----

    @Test
    fun mapHttpStatusMapsCodes() {
        assertEquals(ApiErrorKind.UNAUTHORIZED, mapHttpStatus(401, "svc").kind)
        assertEquals(ApiErrorKind.NOT_FOUND, mapHttpStatus(404, "svc").kind)
        val limited = mapHttpStatus(429, "svc", retryAfterSeconds = 5)
        assertEquals(ApiErrorKind.RATE_LIMITED, limited.kind)
        assertEquals(5L, limited.retryAfterSeconds)
        assertEquals(ApiErrorKind.HTTP, mapHttpStatus(500, "svc").kind)
        assertEquals(ApiErrorKind.HTTP, mapHttpStatus(503, "svc").kind)
        assertEquals(ApiErrorKind.HTTP, mapHttpStatus(200, "svc").kind)
    }

    @Test
    fun mapIoExceptionMapsKinds() {
        assertEquals(ApiErrorKind.TIMEOUT, mapIoException(SocketTimeoutException(), "svc").kind)
        assertEquals(ApiErrorKind.PROVIDER_DOWN, mapIoException(UnknownHostException(), "svc").kind)
        assertEquals(ApiErrorKind.NO_NETWORK, mapIoException(IOException("putus"), "svc").kind)
    }

    @Test
    fun mapThrowablePassesThroughAndRethrowsErrors() {
        val existing = HarimuHttpException(ApiErrorKind.NOT_FOUND, "svc")
        assertEquals(existing, mapThrowable(existing, "svc"))
        assertEquals(
            ApiErrorKind.INVALID_RESPONSE,
            mapThrowable(SerializationException("bad json"), "svc").kind
        )
        assertEquals(
            ApiErrorKind.INVALID_RESPONSE,
            mapThrowable(IllegalStateException("x"), "svc").kind
        )
        // R-22: Error tidak pernah dibungkus menjadi INVALID_RESPONSE.
        try {
            mapThrowable(OutOfMemoryError("boom"), "svc")
            fail("Error harus diteruskan, bukan dipetakan")
        } catch (expected: OutOfMemoryError) {
            assertEquals("boom", expected.message)
        }
    }

    @Test
    fun userMessageMentionsServiceAndRetryDelay() {
        val offline = HarimuHttpException(ApiErrorKind.NO_NETWORK, "BMKG").userMessage(false)
        assertTrue(offline.contains("BMKG"))
        val limited = HarimuHttpException(ApiErrorKind.RATE_LIMITED, "BMKG", retryAfterSeconds = 7)
            .userMessage(true)
        assertTrue(limited.contains("7s"))
    }

    @Test
    fun isFallbackableSplitsKinds() {
        assertTrue(ApiErrorKind.TIMEOUT.isFallbackable())
        assertTrue(ApiErrorKind.HTTP.isFallbackable())
        assertTrue(ApiErrorKind.PROVIDER_DOWN.isFallbackable())
        assertTrue(ApiErrorKind.RATE_LIMITED.isFallbackable())
        assertTrue(ApiErrorKind.INVALID_RESPONSE.isFallbackable())
        assertFalse(ApiErrorKind.NO_NETWORK.isFallbackable())
        assertFalse(ApiErrorKind.NOT_FOUND.isFallbackable())
        assertFalse(ApiErrorKind.PAYLOAD_TOO_LARGE.isFallbackable())
        assertFalse(ApiErrorKind.UNAUTHORIZED.isFallbackable())
        assertFalse(ApiErrorKind.NOT_CONFIGURED.isFallbackable())
    }

    // ---- Retry terpadu (C-04) ----

    @Test
    fun retryPolicyBackoffAndRetryAfter() {
        assertEquals(1_000L, RetryPolicy.backoffMillis(0))
        assertEquals(2_000L, RetryPolicy.backoffMillis(1))
        assertEquals(4_000L, RetryPolicy.backoffMillis(2))
        assertEquals(15_000L, RetryPolicy.backoffMillis(10))
        assertEquals(5_000L, RetryPolicy.retryAfterMillis("5"))
        assertEquals(1_000L, RetryPolicy.retryAfterMillis("0"))
        assertEquals(30_000L, RetryPolicy.retryAfterMillis("120"))
        assertNull(RetryPolicy.retryAfterMillis("abc"))
        assertNull(RetryPolicy.retryAfterMillis("-3"))
        assertNull(RetryPolicy.retryAfterMillis(null))
    }

    @Test
    fun retryInterceptorRetries500ThenSucceeds() {
        val sleeps = mutableListOf<Long>()
        val chain = FakeChain(script = ArrayDeque(listOf(500 to null, 200 to null)))
        val response = RetryInterceptor(sleeper = { sleeps.add(it) }).intercept(chain)
        assertEquals(200, response.code)
        assertEquals(2, chain.calls)
        assertEquals(listOf(1_000L), sleeps)
    }

    @Test
    fun retryInterceptorRespectsRetryAfterOn429() {
        val sleeps = mutableListOf<Long>()
        val chain = FakeChain(script = ArrayDeque(listOf(429 to "5", 200 to null)))
        val response = RetryInterceptor(sleeper = { sleeps.add(it) }).intercept(chain)
        assertEquals(200, response.code)
        assertEquals(2, chain.calls)
        assertEquals(listOf(5_000L), sleeps)
    }

    @Test
    fun retryInterceptorDoesNotRetry404() {
        val sleeps = mutableListOf<Long>()
        val chain = FakeChain(script = ArrayDeque(listOf(404 to null)))
        val response = RetryInterceptor(sleeper = { sleeps.add(it) }).intercept(chain)
        assertEquals(404, response.code)
        assertEquals(1, chain.calls)
        assertTrue(sleeps.isEmpty())
    }

    @Test
    fun retryInterceptorDoesNotRetryPost() {
        val sleeps = mutableListOf<Long>()
        val post = Request.Builder().url("https://example.test/x")
            .post("body".toRequestBody("text/plain".toMediaType())).build()
        val chain = FakeChain(initialRequest = post, script = ArrayDeque(listOf(500 to null)))
        val response = RetryInterceptor(sleeper = { sleeps.add(it) }).intercept(chain)
        assertEquals(500, response.code)
        assertEquals(1, chain.calls)
        assertTrue(sleeps.isEmpty())
    }

    @Test
    fun retryInterceptorRetriesIoExceptionThenSucceeds() {
        val sleeps = mutableListOf<Long>()
        val chain = FakeChain(script = ArrayDeque(listOf(IOException("putus"), 200 to null)))
        val response = RetryInterceptor(sleeper = { sleeps.add(it) }).intercept(chain)
        assertEquals(200, response.code)
        assertEquals(2, chain.calls)
        assertEquals(listOf(1_000L), sleeps)
    }

    @Test
    fun retryInterceptorGivesUpAfterMaxRetries() {
        val sleeps = mutableListOf<Long>()
        val chain = FakeChain(script = ArrayDeque(listOf(500 to null, 500 to null, 500 to null, 200 to null)))
        val response = RetryInterceptor(sleeper = { sleeps.add(it) }).intercept(chain)
        assertEquals(500, response.code)
        assertEquals(3, chain.calls)
        assertEquals(listOf(1_000L, 2_000L), sleeps)
    }

    @Test
    fun userAgentInterceptorSetsHeader() {
        val chain = FakeChain(script = ArrayDeque(listOf(200 to null)))
        UserAgentInterceptor().intercept(chain)
        assertEquals(HarimuUserAgent.VALUE, chain.lastRequest.header("User-Agent"))
    }

    // ---- Throttle per host (C-07) ----

    @Test
    fun hostThrottleEnforcesNominatimInterval() = runBlocking {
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
        assertEquals(listOf(1_000L), waits)
    }

    @Test
    fun hostThrottleIgnoresUnknownHost() = runBlocking {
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
        throttle.acquire("example.test", "test")
        throttle.acquire("example.test", "test")
        assertTrue(waits.isEmpty())
    }

    // ---- Profil timeout + factory (C-01 §2) ----

    @Test
    fun httpProfileTimeoutsAreDocumentedValues() {
        assertEquals(15L, HttpProfile.TEXT.connectTimeout)
        assertEquals(20L, HttpProfile.TEXT.readTimeout)
        assertEquals(15L, HttpProfile.TEXT.writeTimeout)
        assertEquals(30L, HttpProfile.TEXT.callTimeout)
        assertEquals(30L, HttpProfile.UPLOAD.connectTimeout)
        assertEquals(120L, HttpProfile.UPLOAD.readTimeout)
        assertEquals(0L, HttpProfile.UPLOAD.callTimeout)
        assertEquals(300L, HttpProfile.MODEL_DOWNLOAD.readTimeout)
    }

    @Test
    fun factoryCreatesClientWithProfileTimeouts() {
        val client = HarimuHttpClientFactory.create(HttpProfile.TEXT, enableLogging = false)
        assertEquals(15_000, client.connectTimeoutMillis)
        assertEquals(20_000, client.readTimeoutMillis)
        assertEquals(15_000, client.writeTimeoutMillis)
        assertEquals(30_000, client.callTimeoutMillis)
        assertFalse(client.retryOnConnectionFailure)
    }

    // ---- Json/decode bersama + batas ukuran (C-01 §5–§6) ----

    @Test
    fun networkPolicyCaps() {
        assertEquals(2 * 1024 * 1024, NetworkPolicy.MAX_JSON_BYTES)
        assertEquals(30_000L, NetworkPolicy.MAX_THROTTLE_WAIT_MS)
    }

    @Test
    fun decodeValidAndInvalid() {
        val decoded: Map<String, String> = HarimuHttp.decode("{\"a\":\"b\"}", "test")
        assertEquals("b", decoded["a"])
        try {
            HarimuHttp.decode<Map<String, String>>("{bukan json", "BMKG")
            fail("JSON tak terbaca harus gagal")
        } catch (error: HarimuHttpException) {
            assertEquals(ApiErrorKind.INVALID_RESPONSE, error.kind)
        }
    }

    @Test
    fun runRethrowsCancellation() = runBlocking {
        try {
            HarimuHttp.run("svc") { throw CancellationException("batal") }
            fail("CancellationException harus diteruskan")
        } catch (expected: CancellationException) {
            assertEquals("batal", expected.message)
        }
    }

    // ---- Pre-check offline (C-01 §4, RV-08) ----

    @Test
    fun getTextFailsFastWhenOffline() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Context>()
        val manager = app.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        HarimuHttp.setConnectivityForTest(NetworkConnectivity(manager))
        val startedAt = System.currentTimeMillis()
        try {
            HarimuHttp.getText("https://example.test/x", "test")
            fail("Offline harus gagal dengan NO_NETWORK")
        } catch (error: HarimuHttpException) {
            assertEquals(ApiErrorKind.NO_NETWORK, error.kind)
        }
        val elapsed = System.currentTimeMillis() - startedAt
        assertTrue("Gagal offline harus < 2 detik, nyatanya ${elapsed}ms", elapsed < 2_000L)
    }

    // ---- Pembatalan in-flight (F4, M-02 Fase 16) ----
    //
    // Dulu memakai ServerSocket lokal yang diam (tidak menjawab) plus
    // `accepted.get(5 dtk)` untuk memastikan panggilan sudah masuk.
    // Test itu gagal di CI head 47078fd dengan TimeoutException — dan
    // penyebabnya ada DUA, keduanya di harness test (bukan di kode
    // produksi), dibuktikan dengan repro kotlinc 2.2.10:
    //
    // (a) `Future.get()` yang MEMBLOKIR di thread `runBlocking`
    // membekukan event loop-nya, sehingga coroutine `async` TIDAK PERNAH
    // mulai selama `get()` menunggu — panggilan HTTP tidak pernah
    // dimulai, jadi `accepted` tidak mungkin terpenuhi. Repro: `async`
    // + `started.get(2 dtk)` → TimeoutException, child baru jalan
    // setelah `get()` selesai dan `await()` dipanggil.
    // (b) `ServerSocket.accept()` di JVM juga rapuh antar-lingkungan
    // (repro lokal: koneksi TCP mentah berhasil 7 ms tapi `accept()`
    // Java tidak pernah mengembalikan koneksi itu).
    //
    // Perbaikan: tanpa soket nyata (interceptor pemblokir di bawah
    // mensimulasikan server yang tidak kunjung menjawab) DAN tanpa
    // blocking `.get()` — penantian memakai `CompletableDeferred.await()`
    // (titik suspensi, event loop tetap jalan). Yang diuji adalah kontrak
    // HariMu: pembatalan coroutine harus memanggil `call.cancel()`
    // (lewat `invokeOnCancellation` di `executeCancellable`) dan
    // panggilan berakhir CancellationException.

    /**
     * Interceptor pemblokir: mensimulasikan server yang tidak kunjung
     * menjawab. Menunggu sampai `call` dibatalkan (polling
     * `isCanceled()`), lalu melempar IOException — persis seperti
     * `execute()` yang terputus oleh `call.cancel()`. Batas 10 detik
     * adalah pengaman agar test tidak menggantung selamanya bila
     * `call.cancel()` tidak pernah dipanggil (regresi): dalam kasus itu
     * `cancelObserved` tetap false dan test gagal dengan pesan yang jelas.
     */
    private class BlockingCallInterceptor(
        private val started: CompletableDeferred<Unit>,
        private val cancelObserved: AtomicBoolean
    ) : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            started.complete(Unit)
            val deadline = System.currentTimeMillis() + 10_000L
            while (!chain.call().isCanceled()) {
                if (System.currentTimeMillis() > deadline) {
                    throw IOException("Pemblokir kehabisan waktu — call.cancel() tidak pernah dipanggil")
                }
                Thread.sleep(20)
            }
            cancelObserved.set(true)
            throw IOException("Canceled")
        }
    }

    private fun blockingClient(started: CompletableDeferred<Unit>, cancelObserved: AtomicBoolean): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(BlockingCallInterceptor(started, cancelObserved))
            .build()

    @Test
    fun getTextCancelsInFlightCall() = runBlocking {
        HarimuHttp.resetForTest()
        val started = CompletableDeferred<Unit>()
        val cancelObserved = AtomicBoolean(false)
        HarimuHttp.setClientForTest(HttpProfile.TEXT, blockingClient(started, cancelObserved))
        val job = async { HarimuHttp.getText("http://127.0.0.1/slow", "test") }
        // await() — BUKAN Future.get(): get() yang memblokir akan
        // membekukan event loop runBlocking sehingga job tidak pernah mulai.
        withTimeout(5_000) { started.await() } // pastikan panggilan sudah masuk
        delay(300)
        val startedAt = System.currentTimeMillis()
        job.cancel()
        try {
            withTimeout(10_000) { job.await() }
            fail("Pembatalan harus melempar CancellationException")
        } catch (expected: CancellationException) {
            val elapsed = System.currentTimeMillis() - startedAt
            assertTrue("Pembatalan harus cepat (<5 dtk), nyatanya ${elapsed}ms", elapsed < 5_000L)
        }
        assertTrue(
            "call.cancel() harus dipanggil saat coroutine dibatalkan",
            cancelObserved.get()
        )
    }

    @Test
    fun getBytesCancelsInFlightCall() = runBlocking {
        HarimuHttp.resetForTest()
        val started = CompletableDeferred<Unit>()
        val cancelObserved = AtomicBoolean(false)
        HarimuHttp.setClientForTest(HttpProfile.TEXT, blockingClient(started, cancelObserved))
        val job = async { HarimuHttp.getBytes("http://127.0.0.1/slow", "test") }
        withTimeout(5_000) { started.await() }
        delay(300)
        val startedAt = System.currentTimeMillis()
        job.cancel()
        try {
            withTimeout(10_000) { job.await() }
            fail("Pembatalan harus melempar CancellationException")
        } catch (expected: CancellationException) {
            val elapsed = System.currentTimeMillis() - startedAt
            assertTrue("Pembatalan harus cepat (<5 dtk), nyatanya ${elapsed}ms", elapsed < 5_000L)
        }
        assertTrue(
            "call.cancel() harus dipanggil saat coroutine dibatalkan",
            cancelObserved.get()
        )
    }

    /** `Interceptor.Chain` palsu: `script` berisi `Pair(kode, retryAfter)` atau `Throwable`. */
    private class FakeChain(
        private val initialRequest: Request = Request.Builder().url("https://example.test/x").build(),
        private val script: ArrayDeque<Any>
    ) : Interceptor.Chain {
        var calls = 0
        var lastRequest: Request = initialRequest
            private set

        override fun request(): Request = lastRequest

        override fun proceed(request: Request): Response {
            calls++
            lastRequest = request
            val next = script.removeFirst()
            if (next is Throwable) throw next
            @Suppress("UNCHECKED_CAST")
            val coded = next as Pair<Int, String?>
            val (code, retryAfter) = coded
            val builder = Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("test")
                .body("".toResponseBody("text/plain".toMediaType()))
            if (retryAfter != null) builder.header("Retry-After", retryAfter)
            return builder.build()
        }

        override fun connection(): Connection? = null
        override fun call(): Call = throw UnsupportedOperationException()
        override fun connectTimeoutMillis(): Int = 0
        override fun withConnectTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        override fun readTimeoutMillis(): Int = 0
        override fun withReadTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        override fun writeTimeoutMillis(): Int = 0
        override fun withWriteTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
    }
}
