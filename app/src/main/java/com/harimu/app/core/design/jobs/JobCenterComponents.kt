package com.harimu.app.core.design.jobs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.harimu.app.R
import com.harimu.app.core.cloud.UploadStatus
import com.harimu.app.core.cloud.UploadTask
import com.harimu.app.core.data.HistoryEntity
import com.harimu.app.core.data.JobEntity
import com.harimu.app.core.design.CapabilityBadge
import com.harimu.app.core.design.HariMuThemeTokens
import com.harimu.app.core.design.MonoTextStyle
import com.harimu.app.core.jobs.ToolJobWorker
import com.harimu.app.core.toolapi.ToolOutputCodec
import com.harimu.app.core.toolapi.ToolOutputFile
import java.io.File

fun decodeJobOutputs(job: JobEntity): List<ToolOutputFile> {
    val decoded = ToolOutputCodec.decode(job.outputsJson).map { entry ->
        ToolOutputFile(
            file = File(entry.path),
            mimeType = entry.mimeType,
            displayName = entry.displayName
        )
    }
    if (decoded.isNotEmpty()) return decoded
    if (job.outputPath.isBlank()) return emptyList()
    val f = File(job.outputPath)
    return listOf(
        ToolOutputFile(
            file = f,
            mimeType = job.outputMime.ifBlank { "application/octet-stream" },
            displayName = f.name
        )
    )
}

fun decodeHistoryOutputs(item: HistoryEntity): List<ToolOutputFile> {
    val decoded = ToolOutputCodec.decode(item.outputsJson).map { entry ->
        ToolOutputFile(
            file = File(entry.path),
            mimeType = entry.mimeType,
            displayName = entry.displayName
        )
    }
    if (decoded.isNotEmpty()) return decoded
    if (item.outputPath.isBlank()) return emptyList()
    val f = File(item.outputPath)
    return listOf(
        ToolOutputFile(
            file = f,
            mimeType = item.mimeType.ifBlank { "application/octet-stream" },
            displayName = item.outputName.ifBlank { f.name }
        )
    )
}

fun formatElapsedDuration(startedAt: Long, completedAt: Long, createdAt: Long, isEnglish: Boolean): String {
    val start = if (startedAt > 0L) startedAt else createdAt
    val end = if (completedAt > 0L) completedAt else System.currentTimeMillis()
    val elapsedMs = (end - start).coerceAtLeast(0L)
    if (elapsedMs < 1_000L) return if (isEnglish) "<1s" else "<1 dtk"
    val totalSec = elapsedMs / 1_000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return when {
        mins >= 60L -> {
            val hrs = mins / 60L
            val remMins = mins % 60L
            if (isEnglish) "${hrs}h ${remMins}m" else "${hrs}j ${remMins}m"
        }
        mins > 0L -> if (isEnglish) "${mins}m ${secs}s" else "${mins}m ${secs}d"
        else -> if (isEnglish) "${secs}s" else "$secs dtk"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JobStatusBadgeRow(
    status: String,
    percent: Int,
    isRetryable: Boolean = false,
    executionMode: String? = null,
    modifier: Modifier = Modifier
) {
    val semantic = HariMuThemeTokens.semantic
    val (label, container, content) = when (status) {
        ToolJobWorker.STATUS_QUEUED -> Triple(
            stringResource(R.string.job_status_queued),
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
        ToolJobWorker.STATUS_PREPARING -> Triple(
            stringResource(R.string.job_status_preparing),
            semantic.infoContainer,
            semantic.onInfoContainer
        )
        ToolJobWorker.STATUS_RUNNING -> Triple(
            stringResource(R.string.job_status_running, percent.coerceIn(0, 100)),
            semantic.infoContainer,
            semantic.onInfoContainer
        )
        ToolJobWorker.STATUS_SUCCEEDED -> Triple(
            stringResource(R.string.job_status_completed),
            semantic.successContainer,
            semantic.onSuccessContainer
        )
        ToolJobWorker.STATUS_FAILED -> Triple(
            stringResource(R.string.job_status_failed),
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer
        )
        ToolJobWorker.STATUS_INTERRUPTED -> Triple(
            stringResource(R.string.job_status_interrupted),
            semantic.warningContainer,
            semantic.onWarningContainer
        )
        else -> Triple(
            stringResource(R.string.job_status_cancelled),
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        CapabilityBadge(
            label = label,
            containerColor = container,
            contentColor = content
        )
        if (isRetryable && ToolJobWorker.isAttentionStatus(status)) {
            CapabilityBadge(
                label = stringResource(R.string.job_badge_retryable),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        if (!executionMode.isNullOrBlank()) {
            val modeLabel = if (executionMode == ToolJobWorker.MODE_IN_PROCESS) {
                stringResource(R.string.job_badge_in_process)
            } else {
                stringResource(R.string.job_badge_worker)
            }
            CapabilityBadge(
                label = modeLabel,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun UploadTaskStatusRow(task: UploadTask, onRetry: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    val semantic = HariMuThemeTokens.semantic
    val (label, icon, container, content) = when (task.status) {
        UploadStatus.QUEUED -> UploadPalette(
            stringResource(R.string.job_upload_status_queued),
            Icons.Filled.CloudQueue,
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
        UploadStatus.RUNNING -> UploadPalette(
            stringResource(R.string.job_upload_status_running),
            Icons.Filled.CloudUpload,
            semantic.infoContainer,
            semantic.onInfoContainer
        )
        UploadStatus.DONE -> UploadPalette(
            stringResource(R.string.job_upload_status_done),
            Icons.Filled.CloudDone,
            semantic.successContainer,
            semantic.onSuccessContainer
        )
        UploadStatus.FAILED -> UploadPalette(
            stringResource(R.string.job_upload_status_failed),
            Icons.Filled.CloudOff,
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = HariMuThemeTokens.shapes.control,
        color = container
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "$label • ${task.provider.name}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val detail = when {
                    task.status == UploadStatus.DONE && task.remoteUrl.isNotBlank() -> task.remoteUrl
                    task.status == UploadStatus.FAILED && task.lastError.isNotBlank() -> task.lastError
                    task.attempts > 0 -> "${task.attempts}x"
                    else -> task.displayName
                }
                if (detail.isNotBlank()) {
                    Text(
                        text = detail,
                        style = MonoTextStyle,
                        color = content,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (task.status == UploadStatus.FAILED && onRetry != null) {
                TextButton(
                    onClick = onRetry,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(stringResource(R.string.job_upload_retry), color = content)
                }
            }
        }
    }
}

private data class UploadPalette(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val container: androidx.compose.ui.graphics.Color,
    val content: androidx.compose.ui.graphics.Color
)
