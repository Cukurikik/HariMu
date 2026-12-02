package com.harimu.app

import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.harimu.app.core.cloud.CloudConfig
import com.harimu.app.core.cloud.CloudProvider
import com.harimu.app.core.cloud.CloudUploader
import com.harimu.app.core.cloud.UploadOutcome
import com.harimu.app.core.cloud.UploadQueue
import com.harimu.app.core.cloud.UploadStatus
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test hardening antrean unggah (Fase 17, temuan Fase 16):
 *
 * - L-03: `processOne` konkuren untuk tugas yang sama tidak boleh
 *   mengunggah dua kali — klaim QUEUED→RUNNING harus atomik.
 * - L-04: `queue.json` korup harus dipulihkan dari `queue.json.bak`,
 *   bukan menghilangkan seluruh antrean diam-diam.
 * - L-05: dua `enqueue` dalam milidetik yang sama dengan nama yang sama
 *   tidak boleh saling menimpa berkas staged.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class Phase17UploadHardeningTest {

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

    private class SucceedingUploader : CloudUploader() {
        var calls = 0

        override suspend fun upload(
            file: File,
            displayName: String,
            mimeType: String,
            config: CloudConfig
        ): UploadOutcome {
            calls++
            return UploadOutcome(
                remoteUrl = "https://example.invalid/f.txt",
                bytes = 5L,
                provider = CloudProvider.S3_R2
            )
        }

        override suspend fun refreshTokenIfNeeded(config: CloudConfig, force: Boolean): CloudConfig = config
    }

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
        testFilesDir = File(app.cacheDir, "upload-queue-hardening-test").apply {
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
    fun concurrentProcessOneUploadsOnlyOnce() = runBlocking {
        val blocking = BlockingUploader()
        val queue = queueWith(blocking)
        val task = queue.enqueue(sourceFile("hard-a.txt"), "text/plain", CloudProvider.S3_R2)

        val job1 = async { queue.processOne(task.id, { CloudConfig() }, { _ -> }) }
        val job2 = async { queue.processOne(task.id, { CloudConfig() }, { _ -> }) }
        withTimeout(10_000) { blocking.started.await() }
        blocking.release.complete(Unit)
        val first = job1.await()
        val second = job2.await()

        assertEquals("Hanya satu pemanggil boleh mengunggah", 1, blocking.calls)
        assertNotNull(first)
        assertNotNull(second)
        assertEquals(UploadStatus.DONE, first?.status)
        // Pemanggil kedua mengembalikan tugas tanpa mengunggah ulang:
        // RUNNING (saat klaim kalah) atau DONE (bila selesai setelah yang pertama).
        assertTrue(
            "Pemanggil kedua harus RUNNING/DONE, bukan memulai unggahan baru: ${second?.status}",
            second?.status == UploadStatus.RUNNING || second?.status == UploadStatus.DONE
        )
        assertEquals(UploadStatus.DONE, queue.snapshot().first { it.id == task.id }.status)
    }

    @Test
    fun corruptQueueJsonRecoversFromBackup() = runBlocking {
        val queue = queueWith(SucceedingUploader())
        val taskA = queue.enqueue(sourceFile("hard-b1.txt"), "text/plain", CloudProvider.S3_R2)
        queue.enqueue(sourceFile("hard-b2.txt"), "text/plain", CloudProvider.S3_R2)

        // Tulis kedua membuat .bak berisi [taskA].
        val stateFile = File(testFilesDir, "cloud/queue.json")
        val backupFile = File(testFilesDir, "cloud/queue.json.bak")
        assertTrue("Salinan .bak harus ada setelah tulis kedua", backupFile.exists())

        // Rusak berkas utama; instance baru harus pulih dari .bak.
        stateFile.writeText("{bukan json", Charsets.UTF_8)
        val recovered = queueWith(SucceedingUploader()).snapshot()
        assertEquals(1, recovered.size)
        assertEquals(taskA.id, recovered.first().id)
        assertEquals(UploadStatus.QUEUED, recovered.first().status)
    }

    @Test
    fun enqueueSameNameTwiceProducesDistinctStagedFiles() = runBlocking {
        val queue = queueWith(SucceedingUploader())
        // sourceFile(name) menulis konten default "hello" — isi staged
        // harus "hello", bukan nama berkasnya. Ekspektasi lama
        // ("hard-c.txt") keliru membedakan isi dengan nama; yang diuji di
        // sini adalah: dua enqueue tidak saling menimpa DAN isi tersalin
        // utuh. Beri konten eksplisit sama dengan nama agar maksud test
        // terbaca langsung dari asersinya.
        val first = queue.enqueue(sourceFile("hard-c.txt", "hard-c.txt"), "text/plain", CloudProvider.S3_R2)
        val second = queue.enqueue(sourceFile("hard-c.txt", "hard-c.txt"), "text/plain", CloudProvider.S3_R2)

        assertNotEquals("Nama berkas staged harus unik", first.filePath, second.filePath)
        assertTrue(File(first.filePath).exists())
        assertTrue(File(second.filePath).exists())
        assertEquals("hard-c.txt", File(first.filePath).readText())
        assertEquals("hard-c.txt", File(second.filePath).readText())
    }
}
