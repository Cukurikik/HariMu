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
import com.harimu.app.core.cloud.CloudProvider
import com.harimu.app.core.cloud.CloudUploader
import com.harimu.app.core.cloud.UploadOutcome
import com.harimu.app.core.cloud.UploadQueue
import com.harimu.app.core.cloud.UploadStatus
import com.harimu.app.core.cloud.UploadWorker
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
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
 * Test "proses mati saat RUNNING" (Fase 13, tindak lanjut G-2/F-12).
 *
 * Skenario kematian proses disimulasikan secara eksak: `processOne` dimulai
 * dengan uploader yang menggantung, lalu coroutine-nya dibatalkan — jalur F2
 * (`CancellationException` merambat apa adanya) meninggalkan tugas RUNNING di
 * `queue.json`, persis seperti proses yang mati di tengah unggah.
 *
 * RED:
 * - `claimStale` belum ada: worker mengembalikan `Result.retry()` untuk
 *   tugas RUNNING apa pun, termasuk yang sudah yatim (proses mati) — tugas
 *   tidak pernah maju sampai startup berikutnya memanggil
 *   `recoverStaleRunning()`.
 * - `recoverStaleRunning()` lama mereset SEMUA RUNNING tanpa membedakan
 *   unggahan yang masih hidup di proses ini (balapan dengan worker yang
 *   baru mulai — `HariMuApp.onCreate` memanggilnya secara async).
 *
 * Setelah perbaikan, klaim memakai himpunan unggahan aktif per instance:
 * proses baru (instance baru) melihat himpunan kosong → tugas RUNNING
 * adalah yatim dan bisa diklaim; instance yang sama melihat tugasnya
 * masih aktif → tidak diklaim.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class UploadQueueProcessDeathTest {

    private lateinit var app: Context
    private lateinit var testFilesDir: File
    private val scheduled = mutableListOf<String>()

    private fun isolatedContext(): Context = object : ContextWrapper(app) {
        override fun getFilesDir(): File = testFilesDir
    }

    private class BlockingUploader : CloudUploader() {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        var calls = 0

        override suspend fun upload(
            file: File,
            displayName: String,
            mimeType: String,
            config: CloudConfig
        ): UploadOutcome {
            calls++
            started.complete(Unit)
            release.await()
            return UploadOutcome(
                remoteUrl = "https://example.invalid/f.txt",
                bytes = 5L,
                provider = CloudProvider.S3_R2
            )
        }

        override suspend fun refreshTokenIfNeeded(config: CloudConfig, force: Boolean): CloudConfig = config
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

    private fun queueWith(uploader: CloudUploader): UploadQueue = UploadQueue(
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
        testFilesDir = File(app.cacheDir, "upload-queue-death-test").apply {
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
    fun processDiesWhileRunningThenRecoversAndCompletes() = runBlocking {
        val blocking = BlockingUploader()
        val queueA = queueWith(blocking)
        val task = queueA.enqueue(sourceFile("death-a.txt"), "text/plain", CloudProvider.S3_R2)

        // Proses "mati" di tengah unggah: batalkan coroutine processOne.
        val job = async { queueA.processOne(task.id, { CloudConfig() }, { _ -> }) }
        withTimeout(10_000) { blocking.started.await() }
        assertEquals(UploadStatus.RUNNING, queueA.snapshot().first { it.id == task.id }.status)
        job.cancel()
        job.join()

        // Tugas tertinggal RUNNING di queue.json (jalur F2).
        val orphaned = queueA.snapshot().first { it.id == task.id }
        assertEquals(UploadStatus.RUNNING, orphaned.status)

        // "Proses baru": instance baru, uploader yang berhasil.
        val queueB = queueWith(FakeUploader(Result.success(successOutcome())))
        assertEquals(1, queueB.recoverStaleRunning())
        assertEquals(UploadStatus.QUEUED, queueB.snapshot().first { it.id == task.id }.status)

        val finished = queueB.processOne(task.id, { CloudConfig() }, { _ -> })
        assertNotNull(finished)
        assertEquals(UploadStatus.DONE, finished?.status)
        assertEquals("https://example.invalid/f.txt", finished?.remoteUrl)
    }

    @Test
    fun claimStaleReturnsFalseWhileUploadIsLive() = runBlocking {
        val blocking = BlockingUploader()
        val queue = queueWith(blocking)
        val task = queue.enqueue(sourceFile("death-b.txt"), "text/plain", CloudProvider.S3_R2)

        val job = async { queue.processOne(task.id, { CloudConfig() }, { _ -> }) }
        withTimeout(10_000) { blocking.started.await() }

        // Masih hidup di instance ini → tidak boleh diklaim (bukan yatim).
        assertFalse(queue.claimStale(task.id))
        assertEquals(UploadStatus.RUNNING, queue.snapshot().first { it.id == task.id }.status)

        job.cancel()
        job.join()

        // Setelah coroutine mati, klaim berhasil dan tugas kembali QUEUED.
        assertTrue(queue.claimStale(task.id))
        assertEquals(UploadStatus.QUEUED, queue.snapshot().first { it.id == task.id }.status)
        // Klaim kedua: sudah QUEUED, bukan RUNNING → false.
        assertFalse(queue.claimStale(task.id))
    }

    @Test
    fun workerClaimsStaleRunningTaskInsteadOfRetrying() = runBlocking {
        val containerQueue = (app as HariMuApp).container.uploadQueue
        containerQueue.clearFinished()
        val task = containerQueue.enqueue(sourceFile("death-c.txt"), "text/plain", CloudProvider.S3_R2)
        try {
            WorkManager.getInstance(app).cancelUniqueWork(UploadQueue.uniqueWorkName(task.id))

            // Simulasi proses mati: tugas tertinggal RUNNING di queue.json.
            val stateFile = File(app.filesDir, "cloud/queue.json")
            val raw = stateFile.readText(Charsets.UTF_8)
            stateFile.writeText(raw.replace("\"status\":\"QUEUED\"", "\"status\":\"RUNNING\""), Charsets.UTF_8)

            val worker = TestWorkerBuilder.from(app, UploadWorker::class.java)
                .setInputData(workDataOf(UploadWorker.KEY_TASK_ID to task.id))
                .build()
            val result = worker.doWork()

            // Tanpa klaim: doWork mengembalikan Result.retry() dan tugas tidak
            // pernah maju. Dengan klaim: processOne jalan (tanpa konfigurasi
            // cloud → FAILED, sama seperti workerRunsTaskToFailureWithoutCloudConfig).
            assertTrue(
                "Worker harus memproses tugas RUNNING yang yatim, bukan retry: $result",
                result is ListenableWorker.Result.Failure
            )
            val after = containerQueue.snapshot().firstOrNull { it.id == task.id }
            assertNotNull(after)
            assertEquals(UploadStatus.FAILED, after?.status)
        } finally {
            containerQueue.removeTask(task.id)
        }
    }
}
