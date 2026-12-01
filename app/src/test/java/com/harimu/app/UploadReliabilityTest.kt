package com.harimu.app

import android.content.Context
import android.content.ContextWrapper
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.cloud.CloudConfig
import com.harimu.app.core.cloud.CloudException
import com.harimu.app.core.cloud.CloudProvider
import com.harimu.app.core.cloud.CloudUploader
import com.harimu.app.core.cloud.SigV4
import com.harimu.app.core.cloud.UploadOutcome
import com.harimu.app.core.cloud.UploadQueue
import com.harimu.app.core.cloud.UploadStatus
import java.io.File
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test keandalan Fase 10 (bagian unggah): pembatalan, 429, dan streaming
 * berkas besar. Tanpa server: klien OkHttp palsu lewat interceptor,
 * antrean lewat `ContextWrapper` dengan filesDir terisolasi (pola
 * `UploadQueueRecoveryTest`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class UploadReliabilityTest {

    private lateinit var app: Context
    private lateinit var testFilesDir: File

    private fun isolatedContext(): Context = object : ContextWrapper(app) {
        override fun getFilesDir(): File = testFilesDir
    }

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        testFilesDir = File(app.cacheDir, "upload-reliability-test").apply {
            deleteRecursively()
            mkdirs()
        }
    }

    @After
    fun tearDown() {
        testFilesDir.deleteRecursively()
    }

    /** Klien palsu yang selalu menjawab [code] (opsional header Retry-After). */
    private fun clientReturning(code: Int, retryAfter: String? = null): OkHttpClient =
        OkHttpClient.Builder().addInterceptor { chain ->
            val builder = Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("test")
                .body("".toResponseBody("text/plain".toMediaType()))
            if (retryAfter != null) builder.header("Retry-After", retryAfter)
            builder.build()
        }.build()

    private fun s3Config() = CloudConfig(
        provider = CloudProvider.S3_R2,
        endpoint = "https://example.test",
        bucket = "bucket",
        accessKeyId = "key",
        secretAccessKey = "secret"
    )

    private fun driveConfig() = CloudConfig(
        provider = CloudProvider.GOOGLE_DRIVE,
        driveClientId = "client-id",
        driveAccessToken = "token"
    )

    private fun dropboxConfig() = CloudConfig(
        provider = CloudProvider.DROPBOX,
        dropboxAppKey = "app-key",
        dropboxAccessToken = "token"
    )

    private fun customConfig() = CloudConfig(
        provider = CloudProvider.CUSTOM_REST,
        customUrl = "https://example.test/upload",
        customMethod = "POST"
    )

    private fun tempFile(name: String, bytes: ByteArray): File = File(app.cacheDir, name).apply { writeBytes(bytes) }

    private fun uploadError(uploader: CloudUploader, file: File, config: CloudConfig): CloudException? = try {
        runBlocking { uploader.upload(file, file.name, "application/octet-stream", config) }
        null
    } catch (error: CloudException) {
        error
    }

    // ---- F2: pembatalan tidak boleh ditelan processOne ----

    private class CancellingUploader : CloudUploader() {
        override suspend fun upload(
            file: File,
            displayName: String,
            mimeType: String,
            config: CloudConfig
        ): UploadOutcome = throw CancellationException("batal")
    }

    @Test
    fun cancelledUploadIsNotMarkedFailed() {
        runBlocking {
            val source = tempFile("cancel-test.txt", "hello".toByteArray(Charsets.UTF_8))
            val queue = UploadQueue(
                isolatedContext(),
                uploader = CancellingUploader(),
                sleeper = { },
                workScheduler = { }
            )
            val task = queue.enqueue(source, "text/plain", CloudProvider.S3_R2)
            var thrown: Throwable? = null
            try {
                queue.processOne(
                    task.id,
                    configProvider = { s3Config() },
                    persistConfig = { }
                )
            } catch (error: Throwable) {
                thrown = error
            }
            assertTrue(
                "Pembatalan harus merambat dari processOne, bukan ditelan jadi FAILED",
                thrown is CancellationException
            )
            val after = queue.snapshot().first()
            assertEquals(
                "Tugas yang dibatalkan tetap RUNNING (dipulihkan saat startup), bukan FAILED",
                UploadStatus.RUNNING,
                after.status
            )
            assertEquals("Pembatalan tidak boleh menghabiskan percobaan", 0, after.attempts)
        }
    }

    // ---- F3: 429 harus retryable di semua provider unggah ----

    @Test
    fun drive429IsRetryable() {
        runBlocking {
            val file = tempFile("drive-429.bin", ByteArray(16) { 1 })
            val error = uploadError(CloudUploader(client = clientReturning(429)), file, driveConfig())
            assertTrue("Drive 429 harus retryable", error?.retryable == true)
        }
    }

    @Test
    fun dropbox429IsRetryable() {
        runBlocking {
            val file = tempFile("dropbox-429.bin", ByteArray(16) { 2 })
            val error = uploadError(CloudUploader(client = clientReturning(429)), file, dropboxConfig())
            assertTrue("Dropbox 429 harus retryable", error?.retryable == true)
        }
    }

    @Test
    fun customRest429IsRetryable() {
        runBlocking {
            val file = tempFile("custom-429.bin", ByteArray(16) { 3 })
            val error = uploadError(CloudUploader(client = clientReturning(429)), file, customConfig())
            assertTrue("REST kustom 429 harus retryable", error?.retryable == true)
        }
    }

    @Test
    fun s3429IsRetryableAnd400IsNot() {
        runBlocking {
            val file = tempFile("s3-429.bin", ByteArray(16) { 4 })
            val limited = uploadError(CloudUploader(client = clientReturning(429)), file, s3Config())
            assertTrue("S3 429 harus retryable", limited?.retryable == true)
            val bad = uploadError(CloudUploader(client = clientReturning(400)), file, s3Config())
            assertTrue("S3 400 tidak boleh retryable", bad?.retryable == false)
        }
    }

    // ---- F4: pembatalan coroutine harus membatalkan panggilan HTTP ----

    @Test
    fun cancelledUploadCancelsInFlightCall() {
        runBlocking {
            val started = CountDownLatch(1)
            val cancelSeen = AtomicBoolean(false)
            val blockingClient = OkHttpClient.Builder().addInterceptor { chain ->
                started.countDown()
                val deadline = System.currentTimeMillis() + 5_000L
                while (!chain.call().isCanceled()) {
                    if (System.currentTimeMillis() > deadline) break
                    Thread.sleep(50)
                }
                if (chain.call().isCanceled()) {
                    cancelSeen.set(true)
                    throw IOException("Canceled")
                }
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("{}".toResponseBody("application/json".toMediaType()))
                    .build()
            }.build()
            val uploader = CloudUploader(client = blockingClient)
            val file = tempFile("cancel-call.bin", ByteArray(1024) { 7 })
            // UNDISPATCHED (perbaikan mekanisme test Fase 10, BUKAN pelemahan):
            // async DEFAULT hanya mengantre coroutine di event loop runBlocking,
            // dan latch.await() di bawah memblokir thread tanpa memompa loop
            // tersebut — coroutine tidak pernah mulai, apa pun kode produksinya
            // (dibuktikan ScratchIoTest: pola minimal yang sama gagal). Dengan
            // UNDISPATCHED, coroutine jalan sampai suspensi pertama
            // (withContext IO) sebelum await, jadi interceptor benar-benar
            // tercapai. Assertion tidak berubah.
            val deferred = async(start = CoroutineStart.UNDISPATCHED) {
                uploader.upload(file, file.name, "application/octet-stream", s3Config())
            }
            assertTrue("Panggilan tidak pernah dimulai", started.await(10, TimeUnit.SECONDS))
            delay(200)
            deferred.cancel()
            var thrown: Throwable? = null
            try {
                deferred.await()
            } catch (error: Throwable) {
                thrown = error
            }
            assertTrue("Pembatalan harus merambat sebagai CancellationException", thrown is CancellationException)
            assertTrue("Panggilan HTTP harus dibatalkan (call.cancel)", cancelSeen.get())
        }
    }

    // ---- F5: unggah S3 streaming (bukan readBytes seluruh berkas) ----

    @Test
    fun s3UploadStreamsFileBytesWithCorrectHash() {
        runBlocking {
            val payload = ByteArray(64 * 1024) { (it % 251).toByte() }
            val file = tempFile("s3-stream.bin", payload)
            var capturedBody: ByteArray? = null
            var capturedSha: String? = null
            val capturingClient = OkHttpClient.Builder().addInterceptor { chain ->
                val buffer = Buffer()
                chain.request().body?.writeTo(buffer)
                capturedBody = buffer.readByteArray()
                capturedSha = chain.request().header("x-amz-content-sha256")
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("".toResponseBody("text/plain".toMediaType()))
                    .build()
            }.build()
            val outcome = CloudUploader(client = capturingClient)
                .upload(file, file.name, "application/octet-stream", s3Config())
            assertTrue("Body yang dikirim harus sama persis dengan isi berkas", capturedBody.contentEquals(payload))
            assertEquals(
                "Header x-amz-content-sha256 harus cocok dengan hash berkas",
                SigV4.sha256Hex(payload),
                capturedSha
            )
            assertEquals(payload.size.toLong(), outcome.bytes)
        }
    }
}
