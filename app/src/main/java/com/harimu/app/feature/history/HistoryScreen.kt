@file:androidx.annotation.OptIn(UnstableApi::class)

package com.harimu.app.feature.history

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import com.harimu.app.AppContainer
import com.harimu.app.R
import com.harimu.app.core.cloud.UploadQueue
import com.harimu.app.core.cloud.UploadStatus
import com.harimu.app.core.cloud.UploadTask
import com.harimu.app.core.data.AppSettings
import com.harimu.app.core.data.HistoryEntity
import com.harimu.app.core.data.JobEntity
import com.harimu.app.core.design.EmptyState
import com.harimu.app.core.design.HariMuThemeTokens
import com.harimu.app.core.design.JobDisplayStatus
import com.harimu.app.core.design.MonoTextStyle
import com.harimu.app.core.design.ToolIdBadge
import com.harimu.app.core.design.accentColor
import com.harimu.app.core.design.jobs.JobCenterFilter
import com.harimu.app.core.design.jobs.JobFilterChips
import com.harimu.app.core.design.jobs.JobRow
import com.harimu.app.core.design.jobs.JobStatusSummary
import com.harimu.app.core.design.jobs.UploadTaskStatusRow
import com.harimu.app.core.design.jobs.computeJobStatusSummary
import com.harimu.app.core.design.jobs.decodeHistoryOutputs
import com.harimu.app.core.design.jobs.decodeJobOutputs
import com.harimu.app.core.design.jobs.filterJobsByDisplayStatus
import com.harimu.app.core.design.jobs.groupHistoryByDate
import com.harimu.app.core.design.jobs.jobsScreenBackground
import com.harimu.app.core.design.jobs.toDisplayStatus
import com.harimu.app.core.design.jobs.toFilter
import com.harimu.app.core.toolapi.ToolGroup
import com.harimu.app.core.toolapi.ToolOutputFile
import com.harimu.app.feature.toolscreen.openFile
import com.harimu.app.feature.toolscreen.retryCloudUpload
import com.harimu.app.feature.toolscreen.saveFile
import com.harimu.app.feature.toolscreen.shareFile
import com.harimu.app.feature.toolscreen.uploadToCloud
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class DetailTarget(val jobId: String? = null, val history: HistoryEntity? = null)

private data class ResolvedHistoryFiles(val existing: List<ToolOutputFile> = emptyList(), val resolved: Boolean = false)

@Composable
fun HistoryScreen(
    container: AppContainer,
    initialFilter: JobCenterFilter = JobCenterFilter.ALL,
    onOpenTool: (toolId: String, jobId: String?) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val currentLocale = remember(configuration) {
        if (!configuration.locales.isEmpty) configuration.locales[0] else Locale.forLanguageTag("id")
    }
    val scope = rememberCoroutineScope()
    val settings by container.settings.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())
    val items by container.workspace.historyFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val jobs by container.jobManager.observeAllJobs().collectAsStateWithLifecycle(initialValue = emptyList())
    val uploadTasks by container.uploadQueue.tasksFlow.collectAsStateWithLifecycle()

    var selectedFilterName by rememberSaveable(initialFilter.name) { mutableStateOf(initialFilter.name) }
    val selectedFilter = remember(selectedFilterName) {
        JobCenterFilter.entries.firstOrNull { it.name == selectedFilterName } ?: initialFilter
    }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var detailTarget by remember { mutableStateOf<DetailTarget?>(null) }
    var pendingSave by remember { mutableStateOf<ToolOutputFile?>(null) }

    LaunchedEffect(Unit) {
        container.uploadQueue.snapshot()
    }

    val isEnglish = settings.isEnglish || currentLocale.language == "en"
    val savedToast = stringResource(R.string.toast_saved)
    val failedToast = stringResource(R.string.toast_save_failed)

    val safLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { destUri ->
        val src = pendingSave
        if (destUri != null && src != null && src.file.exists()) {
            scope.launch(Dispatchers.IO) {
                val ok = container.storage.copyFileToUri(src.file, destUri)
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, if (ok) savedToast else failedToast, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun triggerSave(output: ToolOutputFile) {
        saveFile(
            output = output,
            storage = container.storage,
            settings = settings,
            scope = scope,
            context = context,
            savedToast = savedToast,
            saveFailedToast = failedToast,
            pendingExportFile = { pendingSave = it },
            safSaveLauncher = safLauncher
        )
    }

    val jobsById = remember(jobs) { jobs.associateBy { it.jobId } }
    val summary = remember(jobs) { computeJobStatusSummary(jobs) }

    val query = remember(searchQuery) { searchQuery.trim().lowercase() }
    // matchesQuery("") selalu true, jadi satu filter cukup untuk query kosong/berisi.
    val filteredRunningJobs = remember(jobs, query) {
        filterJobsByDisplayStatus(jobs, JobDisplayStatus.RUNNING).filter { it.matchesQuery(query) }
    }
    val filteredQueuedJobs = remember(jobs, query) {
        filterJobsByDisplayStatus(jobs, JobDisplayStatus.QUEUED).filter { it.matchesQuery(query) }
    }
    val filteredSucceededJobs = remember(jobs, query) {
        filterJobsByDisplayStatus(jobs, JobDisplayStatus.SUCCEEDED).filter { it.matchesQuery(query) }
    }
    val filteredFailedJobs = remember(jobs, query) {
        filterJobsByDisplayStatus(jobs, JobDisplayStatus.FAILED).filter { it.matchesQuery(query) }
    }
    val filteredHistory = remember(items, query) {
        if (query.isBlank()) items else items.filter { it.matchesQuery(query) }
    }
    val filteredUploads = remember(uploadTasks, query) {
        if (query.isBlank()) {
            uploadTasks
        } else {
            uploadTasks.filter {
                it.displayName.lowercase().contains(query) ||
                    it.provider.name.lowercase().contains(query) ||
                    it.status.name.lowercase().contains(query) ||
                    it.lastError.lowercase().contains(query)
            }
        }
    }

    val spacing = HariMuThemeTokens.spacing
    val layout = HariMuThemeTokens.layout
    val dateFormatter = remember(currentLocale) { SimpleDateFormat("dd MMM HH:mm", currentLocale) }
    val zoneId = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now(zoneId) }
    val dateOnlyFormatter = remember(currentLocale) { SimpleDateFormat("dd MMM yyyy", currentLocale) }
    val historyEntries = remember(filteredHistory, zoneId) { buildHistoryEntries(filteredHistory, zoneId) }

    val isDark = HariMuThemeTokens.semantic.isDark
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(jobsScreenBackground(isDark)),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = layout.catalogMaxWidth)
                .testTag("job_center_list"),
            contentPadding = PaddingValues(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            item(key = "summary") {
                JobStatusSummary(
                    summary = summary,
                    selected = selectedFilter.toDisplayStatus(),
                    onSelect = { status ->
                        selectedFilterName = (status?.toFilter() ?: JobCenterFilter.ALL).name
                    }
                )
            }

            item(key = "search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("job_search_input"),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.job_search_hint),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_clear))
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }

            item(key = "filters") {
                JobFilterChips(
                    selected = selectedFilter,
                    summary = summary,
                    uploadCount = uploadTasks.size,
                    onSelect = { selectedFilterName = it.name }
                )
            }

            // Berjalan: RUNNING + PREPARING (tampil di Semua + filter Berjalan).
            if (selectedFilter == JobCenterFilter.ALL || selectedFilter == JobCenterFilter.RUNNING) {
                if (filteredRunningJobs.isNotEmpty()) {
                    item(key = "header_running") {
                        Text(
                            text = stringResource(R.string.job_filter_running, filteredRunningJobs.size),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.testTag("job_section_running")
                        )
                    }
                    items(
                        filteredRunningJobs,
                        key = { "running_${it.jobId}" },
                        contentType = { "job" }
                    ) { job ->
                        JobRowItem(
                            job = job,
                            container = container,
                            uploadTasks = uploadTasks,
                            isEnglish = isEnglish,
                            dateFormatter = dateFormatter,
                            scope = scope,
                            context = context,
                            onOpenTool = onOpenTool,
                            onOpenDetails = { detailTarget = DetailTarget(jobId = job.jobId) }
                        )
                    }
                } else if (selectedFilter == JobCenterFilter.RUNNING) {
                    item(key = "empty_running") {
                        EmptyState(
                            icon = Icons.Filled.WorkHistory,
                            title = stringResource(R.string.job_empty_active_title),
                            subtitle = stringResource(R.string.job_empty_active_desc)
                        )
                    }
                }
            }

            // Menunggu: QUEUED (tampil di Semua + filter Menunggu).
            if (selectedFilter == JobCenterFilter.ALL || selectedFilter == JobCenterFilter.QUEUED) {
                if (filteredQueuedJobs.isNotEmpty()) {
                    item(key = "header_queued") {
                        Text(
                            text = stringResource(R.string.job_filter_queued, filteredQueuedJobs.size),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.testTag("job_section_queued")
                        )
                    }
                    items(
                        filteredQueuedJobs,
                        key = { "queued_${it.jobId}" },
                        contentType = { "job" }
                    ) { job ->
                        JobRowItem(
                            job = job,
                            container = container,
                            uploadTasks = uploadTasks,
                            isEnglish = isEnglish,
                            dateFormatter = dateFormatter,
                            scope = scope,
                            context = context,
                            onOpenTool = onOpenTool,
                            onOpenDetails = { detailTarget = DetailTarget(jobId = job.jobId) }
                        )
                    }
                } else if (selectedFilter == JobCenterFilter.QUEUED) {
                    item(key = "empty_queued") {
                        EmptyState(
                            icon = Icons.Filled.WorkHistory,
                            title = stringResource(R.string.job_empty_queued_title),
                            subtitle = stringResource(R.string.job_empty_queued_desc)
                        )
                    }
                }
            }

            // Gagal: FAILED + INTERRUPTED + CANCELLED (ATTENTION lama — rencana §2.3).
            if (selectedFilter == JobCenterFilter.ALL || selectedFilter == JobCenterFilter.FAILED) {
                if (filteredFailedJobs.isNotEmpty()) {
                    item(key = "header_failed") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("job_section_failed"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.job_filter_failed, filteredFailedJobs.size),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { scope.launch(Dispatchers.IO) { container.jobManager.clearFinishedJobs() } },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("job_clear_finished")
                            ) {
                                Icon(
                                    Icons.Filled.DeleteSweep,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.job_clear_finished))
                            }
                        }
                    }
                    items(
                        filteredFailedJobs,
                        key = { "failed_${it.jobId}" },
                        contentType = { "job" }
                    ) { job ->
                        JobRowItem(
                            job = job,
                            container = container,
                            uploadTasks = uploadTasks,
                            isEnglish = isEnglish,
                            dateFormatter = dateFormatter,
                            scope = scope,
                            context = context,
                            onOpenTool = onOpenTool,
                            onOpenDetails = { detailTarget = DetailTarget(jobId = job.jobId) }
                        )
                    }
                } else if (selectedFilter == JobCenterFilter.FAILED) {
                    item(key = "empty_failed") {
                        EmptyState(
                            icon = Icons.Filled.ErrorOutline,
                            title = stringResource(R.string.job_empty_failed_title),
                            subtitle = stringResource(R.string.job_empty_failed_desc)
                        )
                    }
                }
            }

            // Selesai: SUCCEEDED + riwayat (keluaran yang sudah selesai, per tanggal).
            if (selectedFilter == JobCenterFilter.ALL || selectedFilter == JobCenterFilter.SUCCEEDED) {
                if (filteredSucceededJobs.isNotEmpty()) {
                    item(key = "header_succeeded") {
                        Text(
                            text = stringResource(R.string.job_filter_completed, filteredSucceededJobs.size),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.testTag("job_section_succeeded")
                        )
                    }
                    items(
                        filteredSucceededJobs,
                        key = { "succeeded_${it.jobId}" },
                        contentType = { "job" }
                    ) { job ->
                        JobRowItem(
                            job = job,
                            container = container,
                            uploadTasks = uploadTasks,
                            isEnglish = isEnglish,
                            dateFormatter = dateFormatter,
                            scope = scope,
                            context = context,
                            onOpenTool = onOpenTool,
                            onOpenDetails = { detailTarget = DetailTarget(jobId = job.jobId) }
                        )
                    }
                }
                if (filteredHistory.isNotEmpty()) {
                    item(key = "header_history") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.history_count_title, filteredHistory.size),
                                style = MaterialTheme.typography.titleMedium,
                                // Ruang Job tidak punya judul layar; judul seksi riwayat
                                // ini adalah heading-nya agar TalkBack bisa melompat ke sana.
                                modifier = Modifier.weight(1f).semantics { heading() },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            TextButton(
                                onClick = { scope.launch(Dispatchers.IO) { container.workspace.clearHistory() } },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("clear_history_button")
                            ) {
                                Icon(
                                    Icons.Filled.DeleteSweep,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.action_clear))
                            }
                        }
                    }

                    items(
                        historyEntries,
                        key = { entry ->
                            when (entry) {
                                is HistoryListEntry.DateHeader -> "date_${entry.date}"
                                is HistoryListEntry.HistoryItem -> "hist_${entry.item.id}"
                            }
                        },
                        contentType = { entry ->
                            when (entry) {
                                is HistoryListEntry.DateHeader -> "date_header"
                                is HistoryListEntry.HistoryItem -> "history"
                            }
                        }
                    ) { entry ->
                        when (entry) {
                            is HistoryListEntry.DateHeader -> {
                                Text(
                                    text = historyDateLabel(entry.date, today, dateOnlyFormatter),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.testTag("job_history_group_${entry.date}")
                                )
                            }
                            is HistoryListEntry.HistoryItem -> {
                                val item = entry.item
                                val outputs =
                                    remember(
                                        item.id,
                                        item.outputsJson,
                                        item.outputPath,
                                        item.outputName,
                                        item.mimeType
                                    ) {
                                        decodeHistoryOutputs(item)
                                    }
                                val resolvedFiles by produceState(
                                    initialValue = ResolvedHistoryFiles(),
                                    key1 = item.id,
                                    key2 = outputs
                                ) {
                                    value = withContext(Dispatchers.IO) {
                                        ResolvedHistoryFiles(
                                            existing = outputs.filter { it.file.exists() },
                                            resolved = true
                                        )
                                    }
                                }
                                val primaryOut = resolvedFiles.existing.firstOrNull()
                                val matchedUpload = (primaryOut?.file?.absolutePath ?: item.outputPath)
                                    .let { UploadQueue.findLatestForFile(it, uploadTasks) }
                                HistoryItemCard(
                                    item = item,
                                    primaryOut = primaryOut,
                                    hasMissingFile =
                                    resolvedFiles.resolved &&
                                        outputs.isNotEmpty() &&
                                        resolvedFiles.existing.isEmpty() &&
                                        item.textOutput.isBlank(),
                                    uploadTask = matchedUpload,
                                    dateFormatter = dateFormatter,
                                    storageFormat = { container.storage.formatBytes(it) },
                                    onClick = {
                                        val linkedJob = item.jobId.takeIf { it.isNotBlank() }?.let { jobsById[it] }
                                        detailTarget = DetailTarget(jobId = linkedJob?.jobId, history = item)
                                    },
                                    onDelete = {
                                        scope.launch(Dispatchers.IO) { container.workspace.deleteHistory(item.id) }
                                    },
                                    onOpen = { out -> openFile(out, container.storage, context) },
                                    onShare = { out -> shareFile(out, container.storage, context) },
                                    onSave = ::triggerSave,
                                    onUpload = { out ->
                                        uploadToCloud(out, container, settings, scope, context, isEnglish)
                                    },
                                    onRetryUpload = { task ->
                                        retryCloudUpload(task, container, scope, context, isEnglish)
                                    }
                                )
                            }
                        }
                    }
                } else if (selectedFilter == JobCenterFilter.SUCCEEDED && filteredSucceededJobs.isEmpty()) {
                    item(key = "empty_succeeded") {
                        EmptyState(
                            icon = Icons.Filled.History,
                            title = stringResource(R.string.job_empty_completed_title),
                            subtitle = stringResource(R.string.job_empty_completed_desc)
                        )
                    }
                }
            }

            val showEmptyAll = selectedFilter == JobCenterFilter.ALL &&
                filteredRunningJobs.isEmpty() &&
                filteredQueuedJobs.isEmpty() &&
                filteredFailedJobs.isEmpty() &&
                filteredHistory.isEmpty()
            if (showEmptyAll) {
                item(key = "empty_history") {
                    EmptyState(
                        icon = Icons.Filled.History,
                        title = stringResource(R.string.history_empty_title),
                        subtitle = stringResource(R.string.history_empty_desc)
                    )
                }
            }

            if (selectedFilter == JobCenterFilter.UPLOADS) {
                item(key = "upload_controls") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                    ) {
                        Button(
                            onClick = {
                                scope.launch(Dispatchers.IO) {
                                    // F-12: menjadwalkan ke WorkManager, bukan loop in-process.
                                    container.uploadQueue.schedulePendingUploads()
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) { Text(stringResource(R.string.job_upload_process)) }
                        OutlinedButton(
                            onClick = {
                                scope.launch(Dispatchers.IO) {
                                    container.uploadQueue.retryFailed()
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) { Text(stringResource(R.string.job_upload_retry_all)) }
                        TextButton(
                            onClick = { scope.launch(Dispatchers.IO) { container.uploadQueue.clearFinished() } },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) { Text(stringResource(R.string.job_upload_clear)) }
                    }
                }
                if (filteredUploads.isEmpty()) {
                    item(key = "empty_uploads") {
                        EmptyState(
                            icon = Icons.Filled.CloudQueue,
                            title = stringResource(R.string.job_empty_uploads_title),
                            subtitle = stringResource(R.string.job_empty_uploads_desc)
                        )
                    }
                } else {
                    items(filteredUploads, key = { "upload_${it.id}" }, contentType = { "upload" }) { task ->
                        UploadTaskStatusRow(
                            task = task,
                            onRetry = if (task.status == UploadStatus.FAILED) {
                                { retryCloudUpload(task, container, scope, context, isEnglish) }
                            } else {
                                null
                            },
                            modifier = Modifier.testTag("upload_task_${task.id}")
                        )
                    }
                }
            }
        }
    }

    val activeTarget = detailTarget
    if (activeTarget != null) {
        val currentJob = activeTarget.jobId?.let { jobsById[it] }
        val canRetryTarget = currentJob != null && container.jobManager.canRetry(currentJob)
        JobResultDetailSheet(
            job = currentJob,
            history = activeTarget.history,
            uploadTasks = uploadTasks,
            container = container,
            isEnglish = isEnglish,
            dateFormatter = dateFormatter,
            canRetry = canRetryTarget,
            onCancelJob = { id -> scope.launch { container.jobManager.cancelJob(id) } },
            onRetryJob = { id ->
                scope.launch {
                    val retried = container.jobManager.retryJob(id, isEnglish)
                    detailTarget = retried?.let { DetailTarget(jobId = it.jobId) }
                }
            },
            onRetryUpload = { task -> retryCloudUpload(task, container, scope, context, isEnglish) },
            onUploadOutput = { out -> uploadToCloud(out, container, settings, scope, context, isEnglish) },
            onSaveOutput = ::triggerSave,
            onOpenOutput = { out -> openFile(out, container.storage, context) },
            onShareOutput = { out -> shareFile(out, container.storage, context) },
            onOpenTool = onOpenTool,
            onDismiss = { detailTarget = null }
        )
    }
}

/**
 * Satu baris daftar riwayat: header tanggal atau satu item riwayat.
 * Dibangun dari groupHistoryByDate (murni) — label "Hari ini"/"Kemarin"
 * diselesaikan saat render (historyDateLabel) karena butuh resource.
 */
private sealed interface HistoryListEntry {
    data class DateHeader(val date: LocalDate) : HistoryListEntry
    data class HistoryItem(val item: HistoryEntity) : HistoryListEntry
}

private fun buildHistoryEntries(items: List<HistoryEntity>, zoneId: ZoneId): List<HistoryListEntry> {
    val entries = mutableListOf<HistoryListEntry>()
    for (group in groupHistoryByDate(items, zoneId)) {
        entries.add(HistoryListEntry.DateHeader(group.date))
        for (item in group.items) entries.add(HistoryListEntry.HistoryItem(item))
    }
    return entries
}

@Composable
private fun historyDateLabel(date: LocalDate, today: LocalDate, dateOnlyFormatter: SimpleDateFormat): String =
    when (date) {
        today -> stringResource(R.string.job_history_today)
        today.minusDays(1) -> stringResource(R.string.job_history_yesterday)
        else -> dateOnlyFormatter.format(Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant()))
    }

/**
 * Satu baris job dengan seluruh aksi standar (Batal/Ulangi/Buka/Detail/Hapus
 * + unggahan). Guard di JobRow yang menentukan tombol mana yang tampil
 * (Batal hanya untuk job aktif, Ulangi hanya untuk yang perlu perhatian dan
 * bisa diulang, Hapus hanya untuk yang tidak aktif) — sama seperti perilaku
 * JobExecutionCard lama. Ulangi selalu memberi Toast hasil (dulu hanya di
 * bagian Perhatian); batal/ulangi/hapus memakai JobManager yang sama.
 */
@Composable
private fun JobRowItem(
    job: JobEntity,
    container: AppContainer,
    uploadTasks: List<UploadTask>,
    isEnglish: Boolean,
    dateFormatter: SimpleDateFormat,
    scope: CoroutineScope,
    context: Context,
    onOpenTool: (toolId: String, jobId: String?) -> Unit,
    onOpenDetails: () -> Unit
) {
    val retryable = remember(job.jobId, job.status, job.isRetryable, job.updatedAt) {
        container.jobManager.canRetry(job)
    }
    JobRow(
        job = job,
        canRetry = retryable,
        uploadTask = decodeJobOutputs(job).firstOrNull()?.let { out ->
            UploadQueue.findLatestForFile(out.file.absolutePath, uploadTasks)
        },
        isEnglish = isEnglish,
        dateFormatter = dateFormatter,
        onCancel = { scope.launch { container.jobManager.cancelJob(job.jobId) } },
        onRetry = {
            scope.launch {
                val retried = container.jobManager.retryJob(job.jobId, isEnglish)
                val msg = if (retried != null) {
                    context.getString(R.string.job_retry_started, retried.toolTitle)
                } else {
                    context.getString(R.string.job_retry_unavailable)
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        },
        onRetryUpload = { task -> retryCloudUpload(task, container, scope, context, isEnglish) },
        onOpenTool = { onOpenTool(job.toolId, job.jobId) },
        onOpenDetails = onOpenDetails,
        onDelete = { scope.launch(Dispatchers.IO) { container.jobManager.deleteJob(job.jobId) } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoryItemCard(
    item: HistoryEntity,
    primaryOut: ToolOutputFile?,
    hasMissingFile: Boolean,
    uploadTask: UploadTask?,
    dateFormatter: SimpleDateFormat,
    storageFormat: (Long) -> String,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onOpen: (ToolOutputFile) -> Unit,
    onShare: (ToolOutputFile) -> Unit,
    onSave: (ToolOutputFile) -> Unit,
    onUpload: (ToolOutputFile) -> Unit,
    onRetryUpload: (UploadTask) -> Unit
) {
    val spacing = HariMuThemeTokens.spacing
    val layout = HariMuThemeTokens.layout
    val semantic = HariMuThemeTokens.semantic
    val group = ToolGroup.entries.firstOrNull { it.name == item.groupName } ?: ToolGroup.CORE
    val timeStr = dateFormatter.format(Date(item.createdAt))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_card_${item.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = layout.cardBorderAlpha)),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(spacing.sm), verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                ) {
                    ToolIdBadge(id = item.toolId, accent = group.accentColor())
                    Text(
                        text = item.toolTitle,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .testTag("delete_history_${item.id}")
                        .size(48.dp)
                ) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (item.summary.isNotBlank()) {
                Text(
                    item.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val meta = buildString {
                append("$timeStr • ${storageFormat(item.fileSizeBytes)}")
                if (item.jobId.isNotBlank()) append(" • #${item.jobId.take(8)}")
            }
            Text(text = meta, style = MonoTextStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (hasMissingFile) {
                Surface(
                    shape = HariMuThemeTokens.shapes.control,
                    color = semantic.warningContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Warning,
                            contentDescription = null,
                            tint = semantic.onWarningContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.job_file_missing),
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.onWarningContainer
                        )
                    }
                }
            }

            if (uploadTask != null) {
                UploadTaskStatusRow(
                    task = uploadTask,
                    onRetry = if (uploadTask.status == UploadStatus.FAILED) {
                        { onRetryUpload(uploadTask) }
                    } else {
                        null
                    }
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (primaryOut != null) {
                    OutlinedButton(
                        onClick = { onOpen(primaryOut) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.action_open), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { onShare(primaryOut) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.action_share), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = { onSave(primaryOut) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.action_save), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(
                        onClick = { onUpload(primaryOut) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            Icons.Filled.CloudUpload,
                            contentDescription = stringResource(R.string.action_upload_cloud)
                        )
                    }
                }
                TextButton(
                    onClick = onClick,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.action_details))
                }
            }
        }
    }
}

private fun JobEntity.matchesQuery(q: String): Boolean = toolId.lowercase().contains(q) ||
    toolTitle.lowercase().contains(q) ||
    jobId.lowercase().contains(q) ||
    inputSummary.lowercase().contains(q) ||
    summary.lowercase().contains(q) ||
    errorMessage.lowercase().contains(q)

private fun HistoryEntity.matchesQuery(q: String): Boolean = toolId.lowercase().contains(q) ||
    toolTitle.lowercase().contains(q) ||
    outputName.lowercase().contains(q) ||
    summary.lowercase().contains(q) ||
    jobId.lowercase().contains(q)
