package com.harimu.app.feature.studios

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harimu.app.core.files.DuplicateFinderEngine
import com.harimu.app.core.files.DuplicateFinderEngine.DeleteResult
import com.harimu.app.core.files.DuplicateFinderEngine.DuplicateGroup
import com.harimu.app.core.files.DuplicateFinderEngine.ScanResult
import com.harimu.app.core.files.FileStorageManager
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel Pencari Duplikat (CORE-28, Gelombang 2-E).
 *
 * Alur: pindai (baca saja, SHA-256 streaming di IO) → kelompok duplikat
 * dengan pilihan hapus default "semua kecuali yang tertua" → hapus hanya
 * setelah pengguna mengonfirmasi di layar. Berkas yang dipakai job aktif
 * atau antrean unggah TIDAK PERNAH terhapus: [protectedPathsProvider]
 * dipanggil tepat sebelum hapus (bukan saat pindai — job bisa mulai
 * sesudah pindai selesai), dan mesin menolaknya lagi di level canonical path.
 *
 * Operasi inti berbentuk `suspend fun …Now()` agar test bisa memanggilnya
 * langsung via `runBlocking` tanpa memompa Main dispatcher; `startScan()` /
 * `deleteSelected()` / `clearTempCache()` hanyalah pembungkus
 * `viewModelScope` untuk layar.
 */
class DuplicateFinderViewModel(
    private val storage: FileStorageManager,
    private val protectedPathsProvider: suspend () -> Set<String> = { emptySet() },
    private val groupOfToolId: (String?) -> String? = { null },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    /** Di-inject agar test tidak bergantung pada StatFs perangkat. */
    private val freeBytesProvider: () -> Long = { storage.availableDiskSpaceBytes() }
) : ViewModel() {

    enum class Phase { IDLE, SCANNING, READY, DELETING }

    data class UiState(
        val phase: Phase = Phase.IDLE,
        val scanned: Int = 0,
        val total: Int = 0,
        val result: ScanResult? = null,
        val selectedPaths: Set<String> = emptySet(),
        /** Path canonical yang dipakai job aktif / antrean unggah — tidak boleh dihapus, ditandai di UI. */
        val protectedPaths: Set<String> = emptySet(),
        val lastDelete: DeleteResult? = null,
        val lastTempClearedBytes: Long? = null,
        val errorMessage: String? = null
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var scanJob: Job? = null

    /** Akar pindai: keluaran tool + rekaman. Cache temp sengaja TIDAK dipindai (dilaporkan terpisah). */
    val roots: List<File> get() = listOf(storage.outputsDir, storage.recordingsDir)

    fun startScan() {
        scanJob?.cancel()
        scanJob = viewModelScope.launch { scanNow() }
    }

    fun cancelScan() {
        scanJob?.cancel()
    }

    suspend fun scanNow() {
        val previous = _state.value
        // Jalur dilindungi dibaca dulu (job bisa mulai sesudah pindai —
        // dibaca ulang lagi tepat sebelum hapus di deleteSelectedNow).
        val protected = withContext(ioDispatcher) {
            runCatching { protectedPathsProvider() }.getOrDefault(emptySet())
        }
        _state.update {
            it.copy(
                phase = Phase.SCANNING,
                scanned = 0,
                total = 0,
                protectedPaths = protected,
                lastDelete = null,
                lastTempClearedBytes = null,
                errorMessage = null
            )
        }
        try {
            val result = withContext(ioDispatcher) {
                DuplicateFinderEngine.scan(
                    roots = roots,
                    tempDir = storage.tempDir,
                    freeBytes = freeBytesProvider(),
                    groupOfToolId = groupOfToolId,
                    onProgress = { scanned, total ->
                        _state.update { it.copy(scanned = scanned, total = total) }
                    }
                )
            }
            _state.update {
                it.copy(
                    phase = Phase.READY,
                    result = result,
                    // Default: semua kecuali yang tertua — minus berkas yang dilindungi.
                    selectedPaths = DuplicateFinderEngine.defaultDeletePaths(result.groups) -
                        protected.map { File(it).absolutePath }.toSet() -
                        protected
                )
            }
        } catch (cancelled: CancellationException) {
            // Batal: kembalikan hasil sebelumnya bila ada (pindai batal bukan error).
            _state.update {
                if (previous.result != null) {
                    it.copy(phase = Phase.READY, result = previous.result, selectedPaths = previous.selectedPaths)
                } else {
                    it.copy(phase = Phase.IDLE, scanned = 0, total = 0)
                }
            }
            throw cancelled
        } catch (e: Exception) {
            _state.update { it.copy(phase = Phase.IDLE, errorMessage = e.message ?: e.javaClass.simpleName) }
        }
    }

    fun toggleFile(path: String, selected: Boolean) {
        _state.update {
            val next = if (selected) it.selectedPaths + path else it.selectedPaths - path
            it.copy(selectedPaths = next)
        }
    }

    fun setGroupSelected(group: DuplicateGroup, selected: Boolean) {
        _state.update {
            val paths = group.files.map { file -> file.file.absolutePath }.toSet()
            val next = if (selected) it.selectedPaths + paths else it.selectedPaths - paths
            it.copy(selectedPaths = next)
        }
    }

    fun resetSelection() {
        _state.update {
            val result = it.result ?: return@update it
            it.copy(selectedPaths = DuplicateFinderEngine.defaultDeletePaths(result.groups))
        }
    }

    fun deleteSelected() {
        viewModelScope.launch { deleteSelectedNow() }
    }

    /**
     * Hapus pilihan. Mengembalikan null bila tidak ada hasil pindai atau
     * tidak ada yang dipilih. Hasil pindai diperbarui dari memori (berkas
     * yang terhapus dikeluarkan dari kelompoknya) — tanpa pindai ulang.
     */
    suspend fun deleteSelectedNow(): DeleteResult? {
        val current = _state.value
        val result = current.result ?: return null
        if (current.selectedPaths.isEmpty()) return null
        _state.update { it.copy(phase = Phase.DELETING) }
        // Pengaman terakhir: bila semua berkas sebuah kelompok terpilih,
        // salinan tertua TIDAK dihapus (selalu sisakan satu salinan).
        // Layar juga menonaktifkan checkbox berkas tertua — ini jaring
        // pengaman untuk pemanggil langsung (test / API).
        val effectiveSelection = current.selectedPaths.filter { path ->
            val group = result.groups.firstOrNull { g ->
                g.files.any { it.file.absolutePath == path }
            } ?: return@filter true
            val oldest = group.files.firstOrNull()?.file?.absolutePath
            !(group.files.all { it.file.absolutePath in current.selectedPaths } && path == oldest)
        }.toSet()
        val deleteResult = withContext(ioDispatcher) {
            val protected = runCatching { protectedPathsProvider() }.getOrDefault(emptySet())
            _state.update { it.copy(protectedPaths = protected) }
            DuplicateFinderEngine.deleteFiles(
                files = effectiveSelection.map { File(it) },
                protectedPaths = protected,
                allowedRoots = roots
            )
        }
        val deletedCanonical = deleteResult.deletedPaths.toSet()
        val deletedEntries = result.groups.flatMap { it.files }
            .filter { scanned ->
                scanned.file.absolutePath in deletedCanonical ||
                    runCatching { scanned.file.canonicalPath }.getOrDefault("") in deletedCanonical
            }
        val deletedSizes = deletedEntries.sumOf { it.sizeBytes }
        val remainingGroups = result.groups.mapNotNull { group ->
            val kept = group.files.filter { scanned ->
                scanned.file.absolutePath !in deletedCanonical &&
                    runCatching { scanned.file.canonicalPath }.getOrDefault("") !in deletedCanonical
            }
            if (kept.size < 2) null else group.copy(files = kept)
        }
        val remainingByGroup = result.summary.byGroup.mapNotNull { usage ->
            val removed = deletedEntries.filter { groupOfToolId(it.toolId) == usage.groupName }
            val count = usage.fileCount - removed.size
            if (count <= 0) {
                null
            } else {
                usage.copy(
                    fileCount = count,
                    totalBytes = (usage.totalBytes - removed.sumOf { it.sizeBytes }).coerceAtLeast(0L)
                )
            }
        }
        val updated = result.copy(
            groups = remainingGroups,
            summary = result.summary.copy(
                totalFiles = result.summary.totalFiles - deleteResult.deletedCount,
                totalBytes = (result.summary.totalBytes - deletedSizes).coerceAtLeast(0L),
                byGroup = remainingByGroup
            ),
            duplicateBytes = remainingGroups.sumOf { it.reclaimableBytes }
        )
        _state.update {
            it.copy(
                phase = Phase.READY,
                result = updated,
                selectedPaths = it.selectedPaths.filter { path ->
                    path !in deletedCanonical &&
                        runCatching { File(path).canonicalPath }.getOrDefault("") !in deletedCanonical
                }.toSet(),
                lastDelete = deleteResult
            )
        }
        return deleteResult
    }

    fun clearTempCache() {
        viewModelScope.launch { clearTempCacheNow() }
    }

    suspend fun clearTempCacheNow(): Long {
        val freed = withContext(ioDispatcher) { storage.clearTempCache() }
        _state.update {
            val updatedResult = it.result?.copy(
                summary = it.result.summary.copy(tempBytes = 0L)
            )
            it.copy(result = updatedResult, lastTempClearedBytes = freed)
        }
        return freed
    }
}
