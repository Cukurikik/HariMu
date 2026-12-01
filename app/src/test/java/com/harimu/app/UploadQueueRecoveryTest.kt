package com.harimu.app

import android.content.Context
import android.content.ContextWrapper
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.cloud.CloudProvider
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
 * Test penahan F-9/R-01 (RV-07): proses mati saat tugas RUNNING → tugas
 * direset ke QUEUED saat startup dan dapat di-retry/dihapus lagi.
 * Mensimulasikan proses mati dengan menulis `queue.json` berstatus RUNNING
 * lalu membangun `UploadQueue` baru (seolah proses baru).
 *
 * Antrean diuji lewat `ContextWrapper` dengan `filesDir` terisolasi: coroutine
 * startup `HariMuApp.onCreate()` juga memanggil `recoverStaleRunning()` pada
 * antrean container (filesDir asli) secara asinkron, dan tanpa isolasi ia
 * bisa balapan dengan penulisan ulang RUNNING di test ini.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class UploadQueueRecoveryTest {

    private lateinit var app: Context
    private lateinit var testFilesDir: File

    /** Context dengan filesDir terisolasi agar tidak balapan dengan antrean container. */
    private fun isolatedContext(): Context = object : ContextWrapper(app) {
        override fun getFilesDir(): File = testFilesDir
    }

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        testFilesDir = File(app.cacheDir, "upload-queue-test").apply {
            deleteRecursively()
            mkdirs()
        }
    }

    @After
    fun tearDown() {
        testFilesDir.deleteRecursively()
    }

    @Test
    fun recoverStaleRunningResetsToQueuedAndIsIdempotent() = runBlocking {
        val source = File(app.cacheDir, "recovery-test.txt").apply { writeText("hello") }
        val queue = UploadQueue(isolatedContext())
        val task = queue.enqueue(source, "text/plain", CloudProvider.S3_R2)
        assertEquals(UploadStatus.QUEUED, task.status)

        // Simulasi proses mati di tengah unggahan: tugas tertinggal RUNNING.
        val stateFile = File(testFilesDir, "cloud/queue.json")
        val raw = stateFile.readText(Charsets.UTF_8)
        assertTrue(raw.contains("\"status\":\"QUEUED\""))
        stateFile.writeText(raw.replace("\"status\":\"QUEUED\"", "\"status\":\"RUNNING\""), Charsets.UTF_8)

        // Proses baru: recovery saat startup.
        val restartedQueue = UploadQueue(isolatedContext())
        assertEquals(1, restartedQueue.recoverStaleRunning())
        val recovered = restartedQueue.snapshot()
        assertEquals(1, recovered.size)
        assertEquals(UploadStatus.QUEUED, recovered.first().status)

        // Idempotent: panggilan kedua tidak mereset apa pun.
        assertEquals(0, restartedQueue.recoverStaleRunning())

        // Tugas yang dipulihkan dapat dihapus lagi (A5-B01).
        restartedQueue.removeTask(recovered.first().id)
        assertTrue(restartedQueue.snapshot().isEmpty())
    }

    @Test
    fun recoverStaleRunningReturnsZeroWhenNothingStale() = runBlocking {
        val source = File(app.cacheDir, "recovery-clean.txt").apply { writeText("hello") }
        val queue = UploadQueue(isolatedContext())
        queue.enqueue(source, "text/plain", CloudProvider.S3_R2)
        assertEquals(0, queue.recoverStaleRunning())
        assertEquals(UploadStatus.QUEUED, queue.snapshot().first().status)
    }
}
