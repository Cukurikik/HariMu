package com.harimu.app

import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.files.FileStorageManager
import com.harimu.app.feature.studios.DuplicateFinderViewModel
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test G2-E untuk DuplicateFinderViewModel: pindai → pilihan default
 * (semua kecuali yang tertua) → hapus aman (lindungi job aktif, jangan
 * pernah habiskan salinan terakhir) → bersih cache temp. Pola
 * QuranViewModelTest (Robolectric + runBlocking, tanpa Main dispatcher).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class DuplicateFinderViewModelTest {

    private lateinit var storage: FileStorageManager

    @Before
    fun setUp() {
        storage = FileStorageManager(ApplicationProvider.getApplicationContext())
        storage.outputsDir.listFiles()?.forEach { it.deleteRecursively() }
        storage.recordingsDir.listFiles()?.forEach { it.deleteRecursively() }
        storage.tempDir.listFiles()?.forEach { it.deleteRecursively() }
    }

    @After
    fun tearDown() {
        storage.outputsDir.listFiles()?.forEach { it.deleteRecursively() }
        storage.recordingsDir.listFiles()?.forEach { it.deleteRecursively() }
        storage.tempDir.listFiles()?.forEach { it.deleteRecursively() }
    }

    private fun viewModel(protected: Set<String> = emptySet()): DuplicateFinderViewModel = DuplicateFinderViewModel(
        storage = storage,
        protectedPathsProvider = { protected },
        groupOfToolId = { tag -> if (tag == "CORE-01") "CORE" else null },
        freeBytesProvider = { 1_000_000L }
    )

    private fun seedDuplicates(): Pair<File, File> {
        val content = "duplikat viewmodel".toByteArray(Charsets.UTF_8)
        val oldest = File(storage.outputsDir, "HariMu_CORE-01_20261205_120000.txt").apply {
            writeBytes(content)
            setLastModified(1_000L)
        }
        val newest = File(storage.outputsDir, "HariMu_CORE-01_20261205_120001.txt").apply {
            writeBytes(content)
            setLastModified(2_000L)
        }
        return oldest to newest
    }

    @Test
    fun scanNow_findsDuplicateGroupAndSelectsAllButOldest() = runBlocking {
        val (oldest, newest) = seedDuplicates()
        File(storage.outputsDir, "unik.txt").writeText("unik")
        val vm = viewModel()
        vm.scanNow()
        val state = vm.state.value
        assertEquals(DuplicateFinderViewModel.Phase.READY, state.phase)
        val result = state.result!!
        assertEquals(1, result.groups.size)
        assertEquals(3, result.scannedFiles)
        assertEquals(oldest.absolutePath, result.groups[0].files[0].file.absolutePath)
        // Default: hanya yang terbaru yang terpilih; yang tertua dipertahankan.
        assertEquals(setOf(newest.absolutePath), state.selectedPaths)
        assertEquals("CORE", result.summary.byGroup.firstOrNull { it.groupName == "CORE" }?.groupName)
    }

    @Test
    fun scanNow_noDuplicates_readyWithEmptyGroups() = runBlocking {
        File(storage.outputsDir, "a.txt").writeText("satu")
        File(storage.outputsDir, "b.txt").writeText("dua-dua")
        val vm = viewModel()
        vm.scanNow()
        val state = vm.state.value
        assertEquals(DuplicateFinderViewModel.Phase.READY, state.phase)
        assertTrue(state.result!!.groups.isEmpty())
        assertTrue(state.selectedPaths.isEmpty())
    }

    @Test
    fun deleteSelectedNow_deletesSelectedKeepsOldestAndUpdatesResult() = runBlocking {
        val (oldest, newest) = seedDuplicates()
        val newestSize = newest.length()
        File(storage.outputsDir, "unik.txt").writeText("unik")
        val vm = viewModel()
        vm.scanNow()
        val deleted = vm.deleteSelectedNow()!!
        assertEquals(1, deleted.deletedCount)
        assertEquals(newestSize, deleted.freedBytes)
        assertFalse(newest.exists())
        assertTrue(oldest.exists())
        val state = vm.state.value
        assertEquals(DuplicateFinderViewModel.Phase.READY, state.phase)
        assertTrue(state.result!!.groups.isEmpty())
        assertEquals(2, state.result!!.summary.totalFiles)
        assertTrue(state.selectedPaths.isEmpty())
    }

    @Test
    fun deleteSelectedNow_protectedFileNotDeleted() = runBlocking {
        val (oldest, newest) = seedDuplicates()
        val vm = viewModel(protected = setOf(newest.absolutePath))
        vm.scanNow()
        // Fix #3 G2-E: ekspektasi lama salah — berkas dilindungi TIDAK masuk
        // seleksi default (scanNow menguranginya), jadi tidak ada yang
        // dipilih dan deleteSelectedNow() mengembalikan null sesuai kontrak
        // terdokumentasinya ("null bila tidak ada yang dipilih"); `!!` di
        // sini melempar NPE di CI (:119). Perlindungan yang benar diuji
        // dengan memaksa berkas dilindungi masuk seleksi (pola toggleFile
        // seperti neverDeletesLastCopy): mesin harus menolaknya.
        assertTrue(vm.state.value.selectedPaths.isEmpty())
        assertNull(vm.deleteSelectedNow())
        vm.toggleFile(newest.absolutePath, true)
        val deleted = vm.deleteSelectedNow()!!
        assertEquals(0, deleted.deletedCount)
        assertEquals(1, deleted.skippedProtected)
        assertTrue(newest.exists())
        assertTrue(oldest.exists())
        // Kelompok tetap utuh — tidak ada yang terhapus.
        assertEquals(1, vm.state.value.result!!.groups.size)
        assertEquals(2, vm.state.value.result!!.groups[0].files.size)
    }

    @Test
    fun deleteSelectedNow_neverDeletesLastCopy() = runBlocking {
        val (oldest, newest) = seedDuplicates()
        val vm = viewModel()
        vm.scanNow()
        // Pengguna memaksa memilih SEMUA berkas kelompok (termasuk yang tertua).
        vm.toggleFile(oldest.absolutePath, true)
        assertEquals(2, vm.state.value.selectedPaths.size)
        val deleted = vm.deleteSelectedNow()!!
        assertEquals(1, deleted.deletedCount)
        assertTrue("Salinan tertua harus selalu tersisa", oldest.exists())
        assertFalse(newest.exists())
    }

    @Test
    fun clearTempCacheNow_freesTempBytes() = runBlocking {
        val tempFile = File(storage.tempDir, "sementara.bin").apply {
            writeBytes(ByteArray(2048) { 7 })
        }
        val vm = viewModel()
        val freed = vm.clearTempCacheNow()
        assertEquals(2048L, freed)
        assertEquals(2048L, vm.state.value.lastTempClearedBytes)
        assertFalse(tempFile.exists())
    }

    @Test
    fun scanNow_emptyOutputs_readyWithZeroFiles() = runBlocking {
        val vm = viewModel()
        vm.scanNow()
        val state = vm.state.value
        assertEquals(DuplicateFinderViewModel.Phase.READY, state.phase)
        assertEquals(0, state.result!!.scannedFiles)
        assertNull(state.errorMessage)
    }
}
