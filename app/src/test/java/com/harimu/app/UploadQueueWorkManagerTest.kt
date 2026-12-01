package com.harimu.app

import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import androidx.work.workDataOf
import com.harimu.app.core.cloud.CloudConfig
import com.harimu.app.core.cloud.CloudException
import com.harimu.app.core.cloud.CloudProvider
import com.harimu.app.core.cloud.CloudUploader
import com.harimu.app.core.cloud.UploadOutcome
import com.harimu.app.core.cloud.UploadQueue
import com.harimu.app.core.cloud.UploadStatus
import com.harimu.app.core.cloud.UploadWorker
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test migrasi UploadQueue → WorkManager (F-12, C-15-A).
 *
 * Antrean diuji lewat `ContextWrapper` dengan `filesDir` terisolasi (pola yang
 * sama dengan [UploadQueueRecoveryTest]) dan penjadwal kerja yang dicatat,
 * agar tidak menyentuh WorkManager sungguhan — kecuali dua test terakhir
 * yang memang menguji penjadwalan unik + Worker lewat `WorkManagerTestInitHelper`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class UploadQueueWorkManagerTest {

    private lateinit var app: Context
    private lateinit var testFilesDir: File
    private val scheduled = mutableListOf<String>()

    private fun isolatedContext(): Context = object : ContextWrapper(app) {
        override fun getFilesDir(): File = testFilesDir
    }

    private class FakeUploader(private val result: Result<UploadOutcome>) : CloudUploader() {
        var calls = 0

        override suspend fun upload(
            file: File,
            displayName: String,
            mimeType: String,
            config: CloudConfig
        ): UploadOutcome {
            calls++
            return result.getOrThrow()
        }

        override suspend fun refreshTokenIfNeeded(config: CloudConfig, force: Boolean): CloudConfig = config
    }

    private fun successOutcome() = UploadOutcome(
        remoteUrl = "https://example.invalid/f.txt",
        bytes = 5L,
        provider = CloudProvider.S3_R2
    )

    private fun queueWith(uploader: CloudUploader = FakeUploader(Result.success(successOutcome()))): UploadQueue =
        UploadQueue(
            isolatedContext(),
            uploader = uploader,
            sleeper = { _ -> },
            workScheduler = { scheduled.add(it) }
        )

    private fun sourceFile(name: String, content: String = "hello"): File =
        File(app.cacheDir, name).apply { writeText(content) }

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        testFilesDir = File(app.cacheDir, "upload-queue-wm-test").apply {
            deleteRecursively()
            mkdirs()
        }
        val wmConfig = Configuration.Builder()
            .setMinimumLoggingLevel(Log.DEBUG)
            .setExecutor(SynchronousExecutor())
            .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(app, wmConfig)
    }

    @After
    fun tearDown() {
        testFilesDir.deleteRecursively()
    }

    @Test
    fun enqueueSchedulesUniqueWork() = runBlocking {
        val queue = queueWith()
        val task = queue.enqueue(sourceFile("wm-a.txt"), "text/plain", CloudProvider.S3_R2)

        assertEquals(listOf(task.id), scheduled)
        assertEquals(UploadQueue.uniqueWorkName(task.id), "UploadWork-${task.id}")
    }

    @Test
    fun schedulePendingUploadsSchedulesQueuedOnly() = runBlocking {
        val queue = queueWith()
        val done = queue.enqueue(sourceFile("wm-b.txt"), "text/plain", CloudProvider.S3_R2)
        val pending = queue.enqueue(sourceFile("wm-c.txt"), "text/plain", CloudProvider.S3_R2)
        queue.processOne(done.id, { CloudConfig() }, { _ -> })
        assertEquals(UploadStatus.DONE, queue.snapshot().first { it.id == done.id }.status)

        scheduled.clear()
        assertEquals(1, queue.schedulePendingUploads())
        assertEquals(listOf(pending.id), scheduled)
    }

    @Test
    fun recoverStaleRunningThenScheduleMigrates() = runBlocking {
        val queue = queueWith()
        val task = queue.enqueue(sourceFile("wm-d.txt"), "text/plain", CloudProvider.S3_R2)

        // Simulasi proses mati di tengah unggahan: tugas tertinggal RUNNING.
        val stateFile = File(testFilesDir, "cloud/queue.json")
        val raw = stateFile.readText(Charsets.UTF_8)
        stateFile.writeText(raw.replace("\"status\":\"QUEUED\"", "\"status\":\"RUNNING\""), Charsets.UTF_8)

        val restartedQueue = queueWith()
        assertEquals(1, restartedQueue.recoverStaleRunning())
        scheduled.clear()
        assertEquals(1, restartedQueue.schedulePendingUploads())
        assertEquals(listOf(task.id), scheduled)
    }

    @Test
    fun processOneSuccessMarksDoneAndDeletesQueuedFile() = runBlocking {
        val uploader = FakeUploader(Result.success(successOutcome()))
        val queue = queueWith(uploader)
        val task = queue.enqueue(sourceFile("wm-e.txt"), "text/plain", CloudProvider.S3_R2)
        val queuedCopy = File(task.filePath)
        assertTrue(queuedCopy.exists())

        val finished = queue.processOne(task.id, { CloudConfig() }, { _ -> })
        assertNotNull(finished)
        assertEquals(UploadStatus.DONE, finished?.status)
        assertEquals("https://example.invalid/f.txt", finished?.remoteUrl)
        assertFalse(queuedCopy.exists())
        assertEquals(1, uploader.calls)
    }

    @Test
    fun processOneRetryableFailureExhaustsAttempts() = runBlocking {
        val uploader = FakeUploader(Result.failure(CloudException("jaringan putus", retryable = true)))
        val queue = queueWith(uploader)
        val task = queue.enqueue(sourceFile("wm-f.txt"), "text/plain", CloudProvider.S3_R2)

        val finished = queue.processOne(task.id, { CloudConfig() }, { _ -> })
        assertNotNull(finished)
        assertEquals(UploadStatus.FAILED, finished?.status)
        assertEquals(3, finished?.attempts)
        assertEquals("jaringan putus", finished?.lastError)
        assertEquals(3, uploader.calls)
    }

    @Test
    fun processOneNonRetryableFailureFailsImmediately() = runBlocking {
        val uploader = FakeUploader(Result.failure(CloudException("konfigurasi salah", retryable = false)))
        val queue = queueWith(uploader)
        val task = queue.enqueue(sourceFile("wm-g.txt"), "text/plain", CloudProvider.S3_R2)

        val finished = queue.processOne(task.id, { CloudConfig() }, { _ -> })
        assertEquals(UploadStatus.FAILED, finished?.status)
        assertEquals(1, finished?.attempts)
        assertEquals(1, uploader.calls)
    }

    @Test
    fun processOneSkipsRunningTask() = runBlocking {
        val uploader = FakeUploader(Result.success(successOutcome()))
        val queue = queueWith(uploader)
        val task = queue.enqueue(sourceFile("wm-h.txt"), "text/plain", CloudProvider.S3_R2)

        val stateFile = File(testFilesDir, "cloud/queue.json")
        val raw = stateFile.readText(Charsets.UTF_8)
        stateFile.writeText(raw.replace("\"status\":\"QUEUED\"", "\"status\":\"RUNNING\""), Charsets.UTF_8)

        val result = queue.processOne(task.id, { CloudConfig() }, { _ -> })
        assertEquals(UploadStatus.RUNNING, result?.status)
        assertEquals(0, uploader.calls)
    }

    @Test
    fun uniqueWorkIsDedupedByKeep() {
        val workManager = WorkManager.getInstance(app)
        UploadQueue.defaultScheduleWork(app, "task-dedupe")
        UploadQueue.defaultScheduleWork(app, "task-dedupe")

        val infos = workManager.getWorkInfosForUniqueWork(UploadQueue.uniqueWorkName("task-dedupe")).get()
        assertEquals(1, infos.size)
    }

    @Test
    fun workerRunsTaskToFailureWithoutCloudConfig() = runBlocking {
        val containerQueue = (app as HariMuApp).container.uploadQueue
        containerQueue.clearFinished()
        val task = containerQueue.enqueue(sourceFile("wm-i.txt"), "text/plain", CloudProvider.S3_R2)
        try {
            // Batalkan kerja yang dijadwalkan enqueue() agar tidak balapan
            // dengan Worker yang dijalankan langsung di bawah ini.
            WorkManager.getInstance(app).cancelUniqueWork(UploadQueue.uniqueWorkName(task.id))
            val worker = TestWorkerBuilder.from(app, UploadWorker::class.java)
                .setInputData(workDataOf(UploadWorker.KEY_TASK_ID to task.id))
                .build()
            val result = worker.doWork()
            assertTrue(result is ListenableWorker.Result.Failure)
            val after = containerQueue.snapshot().firstOrNull { it.id == task.id }
            assertNotNull(after)
            assertEquals(UploadStatus.FAILED, after?.status)
            assertTrue(after?.lastError?.isNotBlank() == true)
        } finally {
            containerQueue.removeTask(task.id)
        }
    }
}
