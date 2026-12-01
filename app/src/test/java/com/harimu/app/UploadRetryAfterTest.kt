package com.harimu.app

import android.content.Context
import android.content.ContextWrapper
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.cloud.CloudConfig
import com.harimu.app.core.cloud.CloudException
import com.harimu.app.core.cloud.CloudProvider
import com.harimu.app.core.cloud.CloudUploader
import com.harimu.app.core.cloud.UploadOutcome
import com.harimu.app.core.cloud.UploadQueue
import com.harimu.app.core.cloud.UploadStatus
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test keandalan Fase 10 (bagian backoff unggah): retry unggah harus
 * menghormati header `Retry-After` dari provider (C-04), bukan hanya
 * jadwal tetap 2s/8s/30s. Melengkapi F3: 429 tanpa Retry-After tetap
 * memakai jadwal tetap.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class UploadRetryAfterTest {

    private lateinit var app: Context
    private lateinit var testFilesDir: File

    private fun isolatedContext(): Context = object : ContextWrapper(app) {
        override fun getFilesDir(): File = testFilesDir
    }

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        testFilesDir = File(app.cacheDir, "upload-retry-after-test").apply {
            deleteRecursively()
            mkdirs()
        }
    }

    @After
    fun tearDown() {
        testFilesDir.deleteRecursively()
    }

    private class FlakyUploader : CloudUploader() {
        var calls = 0
        override suspend fun upload(
            file: File,
            displayName: String,
            mimeType: String,
            config: CloudConfig
        ): UploadOutcome {
            calls++
            if (calls == 1) {
                throw CloudException("rate limited", retryable = true, retryAfterSec = 7)
            }
            return UploadOutcome("https://example.test/x", file.length(), CloudProvider.S3_R2)
        }
    }

    @Test
    fun retryAfterHeaderIsHonoredOnUploadRetry() {
        runBlocking {
            val sleeps = mutableListOf<Long>()
            val uploader = FlakyUploader()
            val source = File(app.cacheDir, "retry-after-test.txt")
                .apply { writeBytes("hello".toByteArray(Charsets.UTF_8)) }
            val queue = UploadQueue(
                isolatedContext(),
                uploader = uploader,
                sleeper = { sleeps.add(it) },
                workScheduler = { }
            )
            val task = queue.enqueue(source, "text/plain", CloudProvider.S3_R2)
            val outcome = queue.processOne(
                task.id,
                configProvider = {
                    CloudConfig(
                        provider = CloudProvider.S3_R2,
                        endpoint = "https://example.test",
                        bucket = "bucket",
                        accessKeyId = "key",
                        secretAccessKey = "secret"
                    )
                },
                persistConfig = { }
            )
            assertEquals(UploadStatus.DONE, outcome?.status)
            assertEquals(2, uploader.calls)
            assertTrue(
                "Retry pertama harus menunggu 7000ms (Retry-After: 7), nyatanya $sleeps",
                sleeps.firstOrNull() == 7_000L
            )
        }
    }
}
