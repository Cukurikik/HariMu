package com.harimu.app

import com.harimu.app.core.files.DuplicateFinderEngine
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Test murni JVM (CORE-28): hash SHA-256, pengelompokan dua tahap, ringkasan
 * per grup, dan penghapusan aman. Tanpa Robolectric, tanpa Android —
 * mesinnya memang murni `java.io` + `MessageDigest`.
 */
class DuplicateFinderEngineTest {

    private lateinit var root: File
    private lateinit var otherRoot: File

    @Before
    fun setUp() {
        root = Files.createTempDirectory("dup-root").toFile()
        otherRoot = Files.createTempDirectory("dup-other").toFile()
    }

    @After
    fun tearDown() {
        root.deleteRecursively()
        otherRoot.deleteRecursively()
    }

    private fun write(name: String, bytes: ByteArray, dir: File = root): File =
        File(dir, name).apply { writeBytes(bytes) }

    private fun groupOf(tag: String?): String? = when (tag) {
        "CORE-01" -> "CORE"
        "VID-01" -> "VIDEO"
        else -> null
    }

    @Test
    fun toolIdOf_parsesHariMuOutputName() {
        assertEquals("CORE-25", DuplicateFinderEngine.toolIdOf("HariMu_CORE-25_20261205_120000.png"))
        assertEquals("VID-01", DuplicateFinderEngine.toolIdOf("HariMu_VID-01_20260101_000000.mp4"))
    }

    @Test
    fun toolIdOf_tagWithUnderscore() {
        // TAG boleh mengandung `_` — jangkarnya stempel `_\d{8}_\d{6}`, bukan underscore pertama.
        assertEquals("MY_TAG", DuplicateFinderEngine.toolIdOf("HariMu_MY_TAG_20261205_120000.txt"))
    }

    @Test
    fun toolIdOf_returnsNullForNonHariMu() {
        assertNull(DuplicateFinderEngine.toolIdOf("photo.jpg"))
        assertNull(DuplicateFinderEngine.toolIdOf("HariMu_nostamp.txt"))
        assertNull(DuplicateFinderEngine.toolIdOf("HariMu__20261205_120000.txt"))
    }

    @Test
    fun sha256Hex_matchesKnownVector() {
        val file = write("abc.txt", "abc".toByteArray(Charsets.UTF_8))
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            DuplicateFinderEngine.sha256Hex(file)
        )
    }

    @Test
    fun scan_groupsIdenticalFilesByHash() = runBlocking {
        val content = "isi sama persis".toByteArray(Charsets.UTF_8)
        write("a.txt", content)
        write("b.txt", content)
        write("c.txt", "isi lain".toByteArray(Charsets.UTF_8))
        val progress = ArrayList<Pair<Int, Int>>()
        val result = DuplicateFinderEngine.scan(
            roots = listOf(root),
            tempDir = null,
            freeBytes = 0L,
            groupOfToolId = ::groupOf,
            onProgress = { scanned, total -> progress.add(scanned to total) }
        )
        assertEquals(1, result.groups.size)
        assertEquals(2, result.groups[0].files.size)
        assertEquals(content.size.toLong(), result.groups[0].sizeBytes)
        assertEquals(content.size.toLong(), result.duplicateBytes)
        assertEquals(3, result.scannedFiles)
        assertEquals(3 to 3, progress.last())
    }

    @Test
    fun scan_sameSizeDifferentContent_noGroup() = runBlocking {
        write("a.txt", "AAAA".toByteArray(Charsets.UTF_8))
        write("b.txt", "BBBB".toByteArray(Charsets.UTF_8))
        val result = DuplicateFinderEngine.scan(
            roots = listOf(root),
            tempDir = null,
            freeBytes = 0L,
            groupOfToolId = ::groupOf
        )
        assertTrue(result.groups.isEmpty())
        assertEquals(0L, result.duplicateBytes)
    }

    @Test
    fun scan_emptyFiles_grouped() = runBlocking {
        write("empty1.bin", ByteArray(0))
        write("empty2.bin", ByteArray(0))
        val result = DuplicateFinderEngine.scan(
            roots = listOf(root),
            tempDir = null,
            freeBytes = 0L,
            groupOfToolId = ::groupOf
        )
        assertEquals(1, result.groups.size)
        assertEquals(0L, result.groups[0].sizeBytes)
    }

    @Test
    fun scan_ignoresUniqueSizes() = runBlocking {
        val content = "kembar".toByteArray(Charsets.UTF_8)
        write("a.txt", content)
        write("b.txt", content)
        write("unik.txt", "x".toByteArray(Charsets.UTF_8))
        val result = DuplicateFinderEngine.scan(
            roots = listOf(root),
            tempDir = null,
            freeBytes = 0L,
            groupOfToolId = ::groupOf
        )
        assertEquals(1, result.groups.size)
        assertEquals(3, result.summary.totalFiles)
        assertTrue(result.groups[0].files.none { it.file.name == "unik.txt" })
    }

    @Test
    fun scan_summaryPerGroup() = runBlocking {
        val content = "data".toByteArray(Charsets.UTF_8)
        write("HariMu_CORE-01_20261205_120000.txt", content)
        write("HariMu_CORE-01_20261205_120001.txt", content)
        write("HariMu_VID-01_20261205_120000.mp4", "video".toByteArray(Charsets.UTF_8))
        write("catatan.txt", "bebas".toByteArray(Charsets.UTF_8))
        val result = DuplicateFinderEngine.scan(
            roots = listOf(root),
            tempDir = null,
            freeBytes = 123L,
            groupOfToolId = ::groupOf
        )
        assertEquals(4, result.summary.totalFiles)
        assertEquals(4L + 4L + 5L + 5L, result.summary.totalBytes)
        assertEquals(123L, result.summary.freeBytes)
        val byGroup = result.summary.byGroup.associateBy { it.groupName }
        assertEquals(2, byGroup["CORE"]?.fileCount)
        assertEquals(8L, byGroup["CORE"]?.totalBytes)
        assertEquals(1, byGroup["VIDEO"]?.fileCount)
        assertEquals(1, byGroup[null]?.fileCount)
        assertEquals(1, result.groups.size)
        assertEquals("CORE-01", result.groups[0].files[0].toolId)
    }

    @Test
    fun scan_skipsSymlink() = runBlocking {
        val target = write("target.txt", "sasaran".toByteArray(Charsets.UTF_8))
        val link = File(root, "tautan.txt")
        try {
            Files.createSymbolicLink(link.toPath(), target.toPath())
        } catch (e: UnsupportedOperationException) {
            return@runBlocking // Filesystem tidak mendukung symlink — lewati.
        } catch (e: java.io.IOException) {
            return@runBlocking
        }
        val twin = write("kembar.txt", "sasaran".toByteArray(Charsets.UTF_8))
        assertTrue(twin.exists())
        val result = DuplicateFinderEngine.scan(
            roots = listOf(root),
            tempDir = null,
            freeBytes = 0L,
            groupOfToolId = ::groupOf
        )
        // Symlink TIDAK dihitung: hanya target + kembar yang terpindai (1 kelompok).
        assertEquals(2, result.scannedFiles)
        assertEquals(1, result.groups.size)
    }

    @Test
    fun deleteFiles_deletesSelectedAndReportsFreed() {
        val file = write("hapus.txt", "hapus saya".toByteArray(Charsets.UTF_8))
        val size = file.length()
        val result = DuplicateFinderEngine.deleteFiles(
            files = listOf(file),
            protectedPaths = emptySet(),
            allowedRoots = listOf(root)
        )
        assertEquals(1, result.deletedCount)
        assertEquals(size, result.freedBytes)
        assertTrue(result.failedPaths.isEmpty())
        assertFalse(file.exists())
    }

    @Test
    fun deleteFiles_refusesProtected() {
        val file = write("lindungi.txt", "jangan hapus".toByteArray(Charsets.UTF_8))
        val result = DuplicateFinderEngine.deleteFiles(
            files = listOf(file),
            protectedPaths = setOf(file.absolutePath),
            allowedRoots = listOf(root)
        )
        assertEquals(0, result.deletedCount)
        assertEquals(1, result.skippedProtected)
        assertTrue(file.exists())
    }

    @Test
    fun deleteFiles_refusesOutsideRoot() {
        val outsider = write("luar.txt", "di luar".toByteArray(Charsets.UTF_8), dir = otherRoot)
        val result = DuplicateFinderEngine.deleteFiles(
            files = listOf(outsider),
            protectedPaths = emptySet(),
            allowedRoots = listOf(root)
        )
        assertEquals(0, result.deletedCount)
        assertEquals(listOf(outsider.absolutePath), result.failedPaths)
        assertTrue(outsider.exists())
    }

    @Test
    fun deleteFiles_reportsMissingFile() {
        val missing = File(root, "tidak-ada.txt")
        val result = DuplicateFinderEngine.deleteFiles(
            files = listOf(missing),
            protectedPaths = emptySet(),
            allowedRoots = listOf(root)
        )
        assertEquals(0, result.deletedCount)
        assertEquals(listOf(missing.absolutePath), result.failedPaths)
    }

    @Test
    fun defaultDeletePaths_keepsOldest() = runBlocking {
        val content = "tiga salinan".toByteArray(Charsets.UTF_8)
        val oldest = write("lama.txt", content).apply { setLastModified(1_000L) }
        val mid = write("tengah.txt", content).apply { setLastModified(2_000L) }
        val newest = write("baru.txt", content).apply { setLastModified(3_000L) }
        val result = DuplicateFinderEngine.scan(
            roots = listOf(root),
            tempDir = null,
            freeBytes = 0L,
            groupOfToolId = ::groupOf
        )
        assertEquals(1, result.groups.size)
        // Urutan kelompok: tertua dulu — yang dipertahankan adalah `lama.txt`.
        assertEquals(oldest.absolutePath, result.groups[0].files[0].file.absolutePath)
        val toDelete = DuplicateFinderEngine.defaultDeletePaths(result.groups)
        assertEquals(setOf(mid.absolutePath, newest.absolutePath), toDelete)
    }
}
