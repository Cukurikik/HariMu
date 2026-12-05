package com.harimu.app.feature.studios

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.harimu.app.AppContainer
import com.harimu.app.R
import com.harimu.app.core.design.HariMuThemeTokens
import com.harimu.app.core.design.utilities.UtilityScreenScaffold
import com.harimu.app.core.design.utilities.UtilitySectionCard
import com.harimu.app.core.files.DuplicateFinderEngine.DuplicateGroup
import com.harimu.app.core.files.FileStorageManager
import com.harimu.app.core.jobs.ToolJobWorker
import com.harimu.app.core.toolapi.ToolGroup
import com.harimu.app.core.toolapi.ToolOutputCodec
import com.harimu.app.core.toolapi.ToolRegistry
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.first

/**
 * Layar Pencari Duplikat (CORE-28, Gelombang 2-E).
 *
 * Jalur dilindungi (job aktif + antrean unggah) dibaca dari container dan
 * diteruskan sebagai provider ke ViewModel — mesin menolak menghapusnya
 * walau pengguna sempat memilihnya sebelum job dimulai. Berkas tertua tiap
 * kelompok tidak bisa dipilih (checkbox nonaktif) sehingga selalu tersisa
 * satu salinan; ViewModel menegakkan aturan yang sama untuk pemanggil
 * langsung. Pemindaian tidak menghapus apa pun — hapus hanya lewat dialog
 * konfirmasi.
 */
fun createDuplicateFinderViewModel(container: AppContainer): DuplicateFinderViewModel {
    val storage = container.storage
    return DuplicateFinderViewModel(
        storage = storage,
        protectedPathsProvider = {
            val paths = HashSet<String>()
            runCatching { container.jobManager.observeAllJobs().first() }
                .getOrDefault(emptyList())
                .filter { ToolJobWorker.isActiveStatus(it.status) }
                .forEach { job ->
                    if (job.outputPath.isNotBlank()) paths += job.outputPath
                    paths += ToolOutputCodec.decode(job.outputsJson).map { it.path }
                }
            runCatching { container.uploadQueue.snapshot() }
                .getOrDefault(emptyList())
                .mapTo(paths) { it.filePath }
            paths
        },
        groupOfToolId = { tag -> ToolRegistry.findById(tag ?: "")?.group?.name }
    )
}

@Composable
fun DuplicateFinderScreen(container: AppContainer, isEnglish: Boolean, onBack: () -> Unit) {
    val viewModel = remember(container) { createDuplicateFinderViewModel(container) }
    DuplicateFinderScreen(viewModel, isEnglish, onBack)
}

@Composable
fun DuplicateFinderScreen(viewModel: DuplicateFinderViewModel, isEnglish: Boolean, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val spacing = HariMuThemeTokens.spacing
    var showConfirm by remember { mutableStateOf(false) }
    val dateFormat = remember {
        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
    }

    // Fix #1 G2-E: fungsi lokal yang memanggil @Composable (stringResource)
    // wajib beranotasi @Composable sendiri — tanpa itu compiler menolak
    // pemanggilan di :94 ("Functions which invoke @Composable functions
    // must be marked with the @Composable annotation").
    @Composable
    fun groupTitle(groupName: String?): String = when (groupName) {
        null -> stringResource(R.string.dup_group_other)
        else -> runCatching { ToolGroup.valueOf(groupName) }.getOrNull()?.let {
            if (isEnglish) it.titleEn else it.titleId
        } ?: groupName
    }

    fun isProtected(file: File): Boolean {
        if (state.protectedPaths.isEmpty()) return false
        val absolute = file.absolutePath
        if (absolute in state.protectedPaths) return true
        val canonical = runCatching { file.canonicalPath }.getOrDefault("")
        return canonical in state.protectedPaths
    }

    val selectedSize = state.result?.groups
        ?.flatMap { it.files }
        ?.filter { it.file.absolutePath in state.selectedPaths }
        ?.sumOf { it.sizeBytes } ?: 0L

    UtilityScreenScaffold(
        title = stringResource(R.string.dup_title),
        subtitle = stringResource(R.string.dup_subtitle),
        onBack = onBack
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item {
                when (state.phase) {
                    DuplicateFinderViewModel.Phase.IDLE -> {
                        Button(
                            onClick = { viewModel.startScan() },
                            modifier = Modifier.fillMaxWidth().testTag("dup_scan_button")
                        ) {
                            Text(stringResource(R.string.dup_scan))
                        }
                        if (state.errorMessage != null) {
                            Text(
                                text = stringResource(R.string.dup_scan_failed_fmt, state.errorMessage!!),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(top = spacing.sm)
                            )
                        }
                    }
                    DuplicateFinderViewModel.Phase.SCANNING -> {
                        UtilitySectionCard {
                            Text(
                                text = stringResource(R.string.dup_scanning),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            val progress = if (state.total > 0) {
                                state.scanned.toFloat() / state.total.toFloat()
                            } else {
                                0f
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().testTag("dup_progress")
                            )
                            Text(
                                text = "${state.scanned} / ${state.total}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { viewModel.cancelScan() },
                                modifier = Modifier.testTag("dup_cancel_button")
                            ) {
                                Text(stringResource(R.string.dup_cancel))
                            }
                        }
                    }
                    DuplicateFinderViewModel.Phase.READY,
                    DuplicateFinderViewModel.Phase.DELETING -> {
                        val result = state.result
                        if (result != null) {
                            UtilitySectionCard(modifier = Modifier.testTag("dup_summary_card")) {
                                Text(
                                    text = stringResource(R.string.dup_storage_summary),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = stringResource(
                                        R.string.dup_scanned_fmt,
                                        result.scannedFiles,
                                        FileStorageManager.companionFormatBytes(result.summary.totalBytes)
                                    ),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                SummaryRow(
                                    label = stringResource(R.string.dup_total_files),
                                    value = result.summary.totalFiles.toString()
                                )
                                SummaryRow(
                                    label = stringResource(R.string.dup_total_size),
                                    value = FileStorageManager.companionFormatBytes(result.summary.totalBytes)
                                )
                                SummaryRow(
                                    label = stringResource(R.string.dup_free_space),
                                    value = FileStorageManager.companionFormatBytes(result.summary.freeBytes)
                                )
                                SummaryRow(
                                    label = stringResource(R.string.dup_temp_cache),
                                    value = FileStorageManager.companionFormatBytes(result.summary.tempBytes)
                                )
                                if (result.summary.byGroup.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                                        for (usage in result.summary.byGroup) {
                                            SummaryRow(
                                                label = "${groupTitle(usage.groupName)} (${usage.fileCount})",
                                                value = FileStorageManager.companionFormatBytes(usage.totalBytes)
                                            )
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = { viewModel.clearTempCache() },
                                    modifier = Modifier.testTag("dup_clear_temp_button")
                                ) {
                                    Text(stringResource(R.string.dup_clear_temp))
                                }
                                if (state.lastTempClearedBytes != null) {
                                    Text(
                                        text = stringResource(
                                            R.string.dup_temp_cleared_fmt,
                                            FileStorageManager.companionFormatBytes(state.lastTempClearedBytes!!)
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (result.groups.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.dup_no_duplicates),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.testTag("dup_empty_text")
                                )
                            } else {
                                Text(
                                    text = stringResource(
                                        R.string.dup_groups_found_fmt,
                                        result.groups.size,
                                        FileStorageManager.companionFormatBytes(result.duplicateBytes)
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.testTag("dup_groups_header")
                                )
                            }
                            if (state.lastDelete != null) {
                                val deleted = state.lastDelete!!
                                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                                    Text(
                                        text = stringResource(
                                            R.string.dup_deleted_fmt,
                                            deleted.deletedCount,
                                            FileStorageManager.companionFormatBytes(deleted.freedBytes)
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.testTag("dup_result_message")
                                    )
                                    if (deleted.skippedProtected > 0) {
                                        Text(
                                            text = stringResource(
                                                R.string.dup_skipped_protected_fmt,
                                                deleted.skippedProtected
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (deleted.failedPaths.isNotEmpty()) {
                                        Text(
                                            text = stringResource(
                                                R.string.dup_delete_failed_fmt,
                                                deleted.failedPaths.size
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { viewModel.startScan() },
                                modifier = Modifier.testTag("dup_rescan_button")
                            ) {
                                Text(stringResource(R.string.dup_rescan))
                            }
                        }
                    }
                }
            }

            if (state.phase == DuplicateFinderViewModel.Phase.READY) {
                val result = state.result
                if (result != null) {
                    result.groups.forEachIndexed { groupIndex, group ->
                        item(key = "dup_group_$groupIndex") {
                            DuplicateGroupCard(
                                group = group,
                                groupIndex = groupIndex,
                                isSelected = { path -> path in state.selectedPaths },
                                isProtected = ::isProtected,
                                onToggle = { path, selected -> viewModel.toggleFile(path, selected) },
                                dateFormat = dateFormat
                            )
                        }
                    }
                    if (state.selectedPaths.isNotEmpty()) {
                        item {
                            Button(
                                onClick = { showConfirm = true },
                                enabled = state.phase == DuplicateFinderViewModel.Phase.READY,
                                modifier = Modifier.fillMaxWidth().testTag("dup_delete_button")
                            ) {
                                Text(stringResource(R.string.dup_delete_selected))
                            }
                        }
                    }
                }
            }
        }

        if (showConfirm) {
            AlertDialog(
                onDismissRequest = { showConfirm = false },
                title = { Text(stringResource(R.string.dup_confirm_title)) },
                text = {
                    Text(
                        stringResource(
                            R.string.dup_confirm_message_fmt,
                            state.selectedPaths.size,
                            FileStorageManager.companionFormatBytes(selectedSize)
                        )
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showConfirm = false
                            viewModel.deleteSelected()
                        },
                        modifier = Modifier.testTag("dup_confirm_button")
                    ) {
                        Text(stringResource(R.string.dup_confirm_delete))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showConfirm = false }) {
                        Text(stringResource(R.string.dup_cancel))
                    }
                },
                modifier = Modifier.testTag("dup_confirm_dialog")
            )
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun DuplicateGroupCard(
    group: DuplicateGroup,
    groupIndex: Int,
    isSelected: (String) -> Boolean,
    isProtected: (File) -> Boolean,
    onToggle: (String, Boolean) -> Unit,
    dateFormat: SimpleDateFormat
) {
    val spacing = HariMuThemeTokens.spacing
    UtilitySectionCard(modifier = Modifier.testTag("dup_group_$groupIndex")) {
        Text(
            text = "${group.files.size} × ${FileStorageManager.companionFormatBytes(group.sizeBytes)}",
            style = MaterialTheme.typography.titleSmall
        )
        Text(
            text = group.hash.take(12),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            group.files.forEachIndexed { fileIndex, scanned ->
                val file = scanned.file
                val isOldest = fileIndex == 0
                val protected = isProtected(file)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = isSelected(file.absolutePath),
                        // Berkas tertua tidak bisa dipilih (selalu tersisa satu
                        // salinan); berkas dilindungi juga tidak bisa dipilih.
                        enabled = !isOldest && !protected,
                        onCheckedChange = { checked -> onToggle(file.absolutePath, checked) },
                        modifier = Modifier.testTag("dup_file_checkbox_${groupIndex}_$fileIndex")
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = file.name,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "${FileStorageManager.companionFormatBytes(scanned.sizeBytes)} • " +
                                dateFormat.format(Date(file.lastModified())),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isOldest) {
                            Text(
                                text = stringResource(R.string.dup_keep_oldest),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (protected) {
                            Text(
                                text = stringResource(R.string.dup_protected),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}
