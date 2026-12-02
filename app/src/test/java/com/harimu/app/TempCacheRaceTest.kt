package com.harimu.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.files.FileStorageManager
import java.io.File
import java.util.Collections
import kotlin.concurrent.thread
import org.junit.After
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test race `clearTempCache` vs `cleanupJobTemp` (Fase 13, item 8 — flaky
 * `JobQueueAndManagerTest` di GREEN run 2).
 *
 * Mekanisme yang terdiagnosis (Fase 12 §5.3, dikoreksi Fase 13 dari bytecode
 * stdlib 2.2.10 + probe lokal): `File.deleteRecursively()` = `walkBottomUp()`;
 * `FileTreeWalkIterator.gotoNext()` memeriksa `isDirectory()` segar lalu
 * mengonstruksi `DirectoryState`, yang menegaskan `root.isDirectory`
 * (aktif bila -ea — probe membuktikan `desiredAssertionStatus=true` di JVM
 * test ini). Bila `ToolJobWorker` menghapus direktori `job_<id>` lewat
 * `cleanupJobTemp()` tepat di jendela antara cek dan konstruksi itu — saat
 * `clearTempCache()` sedang menuruni tree — konstruktor melempar
 * `AssertionError`. Root yang hilang SEBELUM walk dimulai aman (walk kosong,
 * tanpa throw): premis awal test mekanisme di bawah salah dan dikoreksi di
 * sini, bukan dihapus — jendela TOCTOU yang sebenarnya tidak bisa
 * direproduksi deterministik lewat API publik.
 *
 * Perbaikan yang diuji: guard `exists()` per-child + satu lock bersama
 * untuk `clearTempCache`/`cleanupJobTemp` (semua pemanggil produksi memakai
 * instance singleton `container.storage`, jadi lock meniadakan race di
 * semua jalur yang terjangkau; guard menutup penghapusan dari luar lock).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class TempCacheRaceTest {

    private lateinit var app: Context
    private lateinit var storage: FileStorageManager

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        storage = FileStorageManager(app)
    }

    @After
    fun tearDown() {
        runCatching { storage.clearTempCache() }
    }

    @Test
    fun deleteRecursivelyOnVanishedDirectoryDoesNotThrow() {
        // Premis awal ("root yang hilang → AssertionError") SALAH dan
        // dikoreksi dari bytecode stdlib 2.2.10: konstruktor
        // FileTreeWalkIterator mengawal DirectoryState dengan isDirectory() /
        // isFile() segar; root yang bukan direktori maupun berkas membuat
        // walk kosong (done()) — tidak pernah melempar. Yang diuji di sini:
        // (1) assertion AKTIF di JVM test ini (tanpa -ea, diagnosis CI
        // tidak berlaku), (2) root yang hilang aman (tanpa throw, walk
        // mengembalikan true).
        assertTrue(
            "Assertion harus aktif di JVM test ini (tanpa -ea, diagnosis CI tidak berlaku)",
            kotlin.io.FileTreeWalk::class.java.desiredAssertionStatus()
        )
        val dir = File(app.cacheDir, "race-vanished").apply { mkdirs() }
        assertTrue(dir.isDirectory)
        assertTrue(dir.delete())
        val error = runCatching { dir.deleteRecursively() }.exceptionOrNull()
        assertNull(
            "deleteRecursively() pada direktori yang sudah hilang tidak boleh melempar, dapat: $error",
            error
        )
        assertTrue(dir.deleteRecursively())
    }

    @Test
    fun concurrentClearAndCleanupNeverThrows() {
        val errors = Collections.synchronizedList(mutableListOf<Throwable>())
        repeat(20) { storage.createJobTempDir("race-$it") }
        val stop = java.util.concurrent.atomic.AtomicBoolean(false)
        val deleter = thread(isDaemon = true) {
            var i = 0
            while (!stop.get()) {
                val id = "race-${i % 20}"
                runCatching { storage.cleanupJobTemp(id) }.exceptionOrNull()?.let { errors.add(it) }
                runCatching { storage.createJobTempDir(id) }
                i++
            }
        }
        try {
            repeat(200) { iteration ->
                runCatching { storage.clearTempCache() }.exceptionOrNull()?.let { errors.add(it) }
                if (iteration % 10 == 0) repeat(5) { storage.createJobTempDir("race-$it") }
            }
        } finally {
            stop.set(true)
            deleter.join(10_000)
        }
        assertTrue(
            "clearTempCache() yang balapan dengan cleanupJobTemp() tidak boleh melempar: ${errors.firstOrNull()}",
            errors.isEmpty()
        )
    }
}
