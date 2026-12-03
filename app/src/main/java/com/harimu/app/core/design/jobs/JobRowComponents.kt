package com.harimu.app.core.design.jobs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.harimu.app.R
import com.harimu.app.core.cloud.UploadStatus
import com.harimu.app.core.cloud.UploadTask
import com.harimu.app.core.data.HistoryEntity
import com.harimu.app.core.data.JobEntity
import com.harimu.app.core.design.HariMuColors
import com.harimu.app.core.design.HariMuThemeTokens
import com.harimu.app.core.design.JobDisplayStatus
import com.harimu.app.core.design.MonoTextStyle
import com.harimu.app.core.design.ToolIdBadge
import com.harimu.app.core.design.accentColor
import com.harimu.app.core.design.filesInfoState
import com.harimu.app.core.files.FileStorageManager
import com.harimu.app.core.jobs.ToolJobWorker
import com.harimu.app.core.toolapi.ToolGroup
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date

/**
 * Filter Ruang Job (Fase 3 — UI/UX Redesign, rencana §2.3).
 *
 * Dipindah dari `HistoryScreen` ke sini agar komponen filter di `core/design/jobs`
 * dapat memakai enum yang sama tanpa bergantung ke paket `feature`
 * (SKILL.md §4: paket `feature` hanya bergantung ke paket `core`). Nilai lama
 * `ACTIVE`/`ATTENTION`/`HISTORY` diganti pemetaan baru: Berjalan = `RUNNING` +
 * `PREPARING`, Menunggu = `QUEUED`, Selesai = `SUCCEEDED`, Gagal = `FAILED` +
 * `INTERRUPTED` (+ `CANCELLED`, lihat [toJobDisplayStatus]). Nama filter lama
 * yang tersimpan di `rememberSaveable` jatuh ke filter awal lewat fallback yang
 * sudah ada.
 */
enum class JobCenterFilter {
    ALL,
    RUNNING,
    QUEUED,
    SUCCEEDED,
    FAILED,
    UPLOADS
}

/**
 * Status tampilan ([JobDisplayStatus]) dari status worker `ToolJobWorker`.
 *
 * Pemetaan (rencana §2.3 + KDoc `StatusComponents.kt`): Berjalan = `RUNNING` +
 * `PREPARING`, Menunggu = `QUEUED`, Selesai = `SUCCEEDED`, Gagal = `FAILED` +
 * `INTERRUPTED`. `CANCELLED` ikut kelompok Gagal karena sebelumnya ia bagian
 * dari `ATTENTION` (`ToolJobWorker.isAttentionStatus` mencakup `CANCELLED`) dan
 * rencana memetakan `ATTENTION` lama ke Gagal — kartu job-nya sendiri tetap
 * menampilkan label jujur "Dibatalkan" lewat `JobStatusBadgeRow`, hanya
 * ringkasan dan filter yang mengelompokkannya dengan yang gagal. Status yang
 * tidak dikenal ikut Gagal agar tidak hilang diam-diam dari daftar.
 */
fun toJobDisplayStatus(status: String): JobDisplayStatus = when (status) {
    ToolJobWorker.STATUS_RUNNING, ToolJobWorker.STATUS_PREPARING -> JobDisplayStatus.RUNNING
    ToolJobWorker.STATUS_QUEUED -> JobDisplayStatus.QUEUED
    ToolJobWorker.STATUS_SUCCEEDED -> JobDisplayStatus.SUCCEEDED
    else -> JobDisplayStatus.FAILED
}

/** Filter yang setara dengan satu status tampilan (`null` = Semua / Unggahan). */
fun JobCenterFilter.toDisplayStatus(): JobDisplayStatus? = when (this) {
    JobCenterFilter.RUNNING -> JobDisplayStatus.RUNNING
    JobCenterFilter.QUEUED -> JobDisplayStatus.QUEUED
    JobCenterFilter.SUCCEEDED -> JobDisplayStatus.SUCCEEDED
    JobCenterFilter.FAILED -> JobDisplayStatus.FAILED
    else -> null
}

/** Filter yang setara dengan satu status tampilan (untuk ketuk ubin ringkasan). */
fun JobDisplayStatus.toFilter(): JobCenterFilter = when (this) {
    JobDisplayStatus.RUNNING -> JobCenterFilter.RUNNING
    JobDisplayStatus.QUEUED -> JobCenterFilter.QUEUED
    JobDisplayStatus.SUCCEEDED -> JobCenterFilter.SUCCEEDED
    JobDisplayStatus.FAILED -> JobCenterFilter.FAILED
}

/** Ringkasan 4 angka Ruang Job (riset v8: Berjalan · Menunggu · Selesai · Gagal). */
data class JobStatusCounts(val running: Int, val queued: Int, val succeeded: Int, val failed: Int) {
    val total: Int get() = running + queued + succeeded + failed
}

/** Hitung ringkasan dari daftar job apa adanya (tanpa query baru — agregasi di UI). */
fun computeJobStatusSummary(jobs: List<JobEntity>): JobStatusCounts {
    var running = 0
    var queued = 0
    var succeeded = 0
    var failed = 0
    for (job in jobs) {
        when (toJobDisplayStatus(job.status)) {
            JobDisplayStatus.RUNNING -> running++
            JobDisplayStatus.QUEUED -> queued++
            JobDisplayStatus.SUCCEEDED -> succeeded++
            JobDisplayStatus.FAILED -> failed++
        }
    }
    return JobStatusCounts(running = running, queued = queued, succeeded = succeeded, failed = failed)
}

/** Saring job menurut status tampilan (`null` = semua). */
fun filterJobsByDisplayStatus(jobs: List<JobEntity>, status: JobDisplayStatus?): List<JobEntity> =
    if (status == null) jobs else jobs.filter { toJobDisplayStatus(it.status) == status }

/**
 * Perkiraan sisa waktu job yang sedang berjalan, dihitung dari data nyata:
 * waktu berjalan (`referenceMillis - startedAt`) dan persen progres.
 * `referenceMillis` sebaiknya `job.updatedAt` (saat progres terakhir ditulis),
 * bukan jam dinding — agar hasilnya deterministik dari data job.
 *
 * Mengembalikan `null` bila tidak dapat dihitung (bukan `RUNNING`, persen
 * 0/100, atau `startedAt` kosong) — pemanggil TIDAK boleh menampilkan ETA
 * palsu; tanpa ETA, hanya persen yang ditampilkan.
 */
fun estimateRemainingMillis(job: JobEntity, referenceMillis: Long): Long? {
    if (job.status != ToolJobWorker.STATUS_RUNNING) return null
    if (job.startedAt <= 0L) return null
    val percent = job.progressPercent
    if (percent <= 0 || percent >= 100) return null
    val elapsed = (referenceMillis - job.startedAt).coerceAtLeast(0L)
    if (elapsed <= 0L) return null
    return elapsed * (100 - percent) / percent
}

/** Format durasi sisa ("2m 5d", "1j 3m", "41 dtk") — gaya yang sama dengan `formatElapsedDuration`. */
fun formatJobEta(remainingMs: Long, isEnglish: Boolean): String {
    val totalSec = remainingMs.coerceAtLeast(0L) / 1_000L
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

/** Satu kelompok riwayat dalam satu tanggal kalender (diurutkan terbaru dulu). */
data class HistoryDateGroup(val date: LocalDate, val items: List<HistoryEntity>)

/**
 * Kelompokkan riwayat per tanggal kalender (zona perangkat), terbaru dulu —
 * di dalam kelompok pun terbaru dulu. Fungsi murni (tanpa Android framework).
 */
fun groupHistoryByDate(items: List<HistoryEntity>, zoneId: ZoneId): List<HistoryDateGroup> {
    if (items.isEmpty()) return emptyList()
    val groups = linkedMapOf<LocalDate, MutableList<HistoryEntity>>()
    for (item in items.sortedByDescending { it.createdAt }) {
        val date = Instant.ofEpochMilli(item.createdAt).atZone(zoneId).toLocalDate()
        groups.getOrPut(date) { mutableListOf() }.add(item)
    }
    return groups.map { (date, groupItems) -> HistoryDateGroup(date, groupItems) }
}

/** Latar layar Ruang Job (riset v8): gelap `#0B0E14` (`AmoledCard`) / terang `#FFFFFF`. */
fun jobsScreenBackground(isDark: Boolean): Color = if (isDark) HariMuColors.AmoledCard else HariMuColors.CrispWhite

/** Latar baris job (riset v8): gelap `#131824` (`JobsRowDark`) / terang `#F6F7FB` (`AlabasterBg`). */
fun jobsRowBackground(isDark: Boolean): Color = if (isDark) HariMuColors.JobsRowDark else HariMuColors.AlabasterBg

private fun summaryLabelRes(status: JobDisplayStatus): Int = when (status) {
    JobDisplayStatus.RUNNING -> R.string.job_summary_running
    JobDisplayStatus.QUEUED -> R.string.job_summary_queued
    JobDisplayStatus.SUCCEEDED -> R.string.job_summary_succeeded
    JobDisplayStatus.FAILED -> R.string.job_summary_failed
}

/**
 * Ringkasan 4 angka Ruang Job (riset v8: "Berjalan 2 · Menunggu 5 · Selesai 46 ·
 * Gagal 1") — satu permukaan dengan 4 ubin. Ubin adalah tombol: ketuk ubin
 * memilih filter status itu; ketuk ubin yang sudah aktif kembali ke Semua.
 * Angka dan label berasal dari [JobStatusSummary] (data `JobDao` nyata).
 */
@Composable
fun JobStatusSummary(
    summary: JobStatusCounts,
    selected: JobDisplayStatus?,
    onSelect: (JobDisplayStatus?) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("job_overview_card"),
        shape = HariMuThemeTokens.shapes.card,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (status in JobDisplayStatus.entries) {
                val count = when (status) {
                    JobDisplayStatus.RUNNING -> summary.running
                    JobDisplayStatus.QUEUED -> summary.queued
                    JobDisplayStatus.SUCCEEDED -> summary.succeeded
                    JobDisplayStatus.FAILED -> summary.failed
                }
                JobStatusSummaryTile(
                    status = status,
                    count = count,
                    selected = selected == status,
                    onClick = { onSelect(if (selected == status) null else status) },
                    tag = when (status) {
                        JobDisplayStatus.RUNNING -> "job_stat_running"
                        JobDisplayStatus.QUEUED -> "job_stat_queued"
                        JobDisplayStatus.SUCCEEDED -> "job_stat_succeeded"
                        JobDisplayStatus.FAILED -> "job_stat_failed"
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun JobStatusSummaryTile(
    status: JobDisplayStatus,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    val statusColor = status.color()
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(tag),
        shape = HariMuThemeTokens.shapes.control,
        color = if (selected) {
            statusColor.copy(alpha = 0.16f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            1.dp,
            if (selected) statusColor else MaterialTheme.colorScheme.outlineVariant
        ),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = statusColor,
                maxLines = 1
            )
            Text(
                text = stringResource(summaryLabelRes(status)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Chip filter status Ruang Job (riset v8: Semua, Berjalan, Menunggu, Selesai,
 * Gagal + Unggahan yang dipertahankan). Chip memfilter daftar di bawahnya;
 * angka di chip adalah hitungan nyata dari `JobDao` / antrean unggah.
 */
@Composable
fun JobFilterChips(
    selected: JobCenterFilter,
    summary: JobStatusCounts,
    uploadCount: Int,
    onSelect: (JobCenterFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.xs)
    ) {
        JobFilterChip(
            selected = selected == JobCenterFilter.ALL,
            onClick = { onSelect(JobCenterFilter.ALL) },
            label = stringResource(R.string.job_filter_all),
            tag = "job_filter_all"
        )
        JobFilterChip(
            selected = selected == JobCenterFilter.RUNNING,
            onClick = { onSelect(JobCenterFilter.RUNNING) },
            label = stringResource(R.string.job_filter_running, summary.running),
            tag = "job_filter_running"
        )
        JobFilterChip(
            selected = selected == JobCenterFilter.QUEUED,
            onClick = { onSelect(JobCenterFilter.QUEUED) },
            label = stringResource(R.string.job_filter_queued, summary.queued),
            tag = "job_filter_queued"
        )
        JobFilterChip(
            selected = selected == JobCenterFilter.SUCCEEDED,
            onClick = { onSelect(JobCenterFilter.SUCCEEDED) },
            label = stringResource(R.string.job_filter_completed, summary.succeeded),
            tag = "job_filter_completed"
        )
        JobFilterChip(
            selected = selected == JobCenterFilter.FAILED,
            onClick = { onSelect(JobCenterFilter.FAILED) },
            label = stringResource(R.string.job_filter_failed, summary.failed),
            tag = "job_filter_failed"
        )
        JobFilterChip(
            selected = selected == JobCenterFilter.UPLOADS,
            onClick = { onSelect(JobCenterFilter.UPLOADS) },
            label = stringResource(R.string.job_filter_uploads, uploadCount),
            tag = "job_filter_uploads"
        )
    }
}

@Composable
private fun JobFilterChip(selected: Boolean, onClick: () -> Unit, label: String, tag: String) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(tag)
    )
}

/**
 * Baris job padat Ruang Job (riset v8: satu baris per job — badge tool + nama job,
 * progress bar 4 dp penuh lebar di bawah nama, persen + ETA mono di kanan, aksi
 * Batal/Ulangi/Buka/Detail ≥ 48 dp; job gagal berbaris merah + pesan error
 * 1 baris + tombol Ulangi).
 *
 * Pengganti `JobExecutionCard`: perilaku sama (batal/ulangi/hapus/buka/detail +
 * unggahan + peringatan berkas hilang), hanya layout yang dipadatkan. Progress
 * dibaca lewat lambda `progress = { ... }` (fase Draw, bukan Composition —
 * DESIGN-SYSTEM.md §9.2); ETA dihitung dari `job.updatedAt` + persen
 * ([estimateRemainingMillis]) — tanpa ETA bila tidak dapat dihitung.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JobRow(
    job: JobEntity,
    canRetry: Boolean,
    uploadTask: UploadTask? = null,
    isEnglish: Boolean,
    dateFormatter: SimpleDateFormat,
    onCancel: (() -> Unit)? = null,
    onRetry: (() -> Unit)? = null,
    onRetryUpload: ((UploadTask) -> Unit)? = null,
    onOpenTool: (() -> Unit)? = null,
    onOpenDetails: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val semantic = HariMuThemeTokens.semantic
    val spacing = HariMuThemeTokens.spacing
    val isDark = semantic.isDark
    val group = ToolGroup.entries.firstOrNull { it.name == job.groupName } ?: ToolGroup.CORE
    val accent = group.accentColor()
    val isActive = ToolJobWorker.isActiveStatus(job.status)
    val isAttention = ToolJobWorker.isAttentionStatus(job.status)
    val displayStatus = toJobDisplayStatus(job.status)

    val borderColor = when (job.status) {
        ToolJobWorker.STATUS_SUCCEEDED -> semantic.successBorder.copy(alpha = 0.6f)
        ToolJobWorker.STATUS_FAILED -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
        ToolJobWorker.STATUS_INTERRUPTED -> semantic.warning.copy(alpha = 0.6f)
        ToolJobWorker.STATUS_PREPARING,
        ToolJobWorker.STATUS_RUNNING -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = HariMuThemeTokens.layout.cardBorderAlpha)
    }

    val outputs = decodeJobOutputs(job)
    // A5-B10: status berkas dibaca di IO (filesInfoState), bukan saat komposisi.
    // Sampai `loaded`, jangan simpulkan hilang. Refresh ikut `job.updatedAt`.
    val filesInfo by filesInfoState(outputs.map { it.file }, refreshKey = job.updatedAt)
    val infoByPath = filesInfo.infos.associateBy { it.file.absolutePath }
    val existingOutputs = outputs.filter { infoByPath[it.file.absolutePath]?.exists == true }
    val missingOutputs = filesInfo.loaded &&
        job.status == ToolJobWorker.STATUS_SUCCEEDED &&
        outputs.isNotEmpty() &&
        existingOutputs.isEmpty() &&
        job.textOutput.isBlank()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("job_card_${job.jobId}"),
        shape = HariMuThemeTokens.shapes.card,
        color = jobsRowBackground(isDark),
        border = BorderStroke(1.dp, borderColor),
        onClick = { onOpenDetails?.invoke() }
    ) {
        Column(
            modifier = Modifier.padding(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ToolIdBadge(id = job.toolId, accent = accent)
                    Text(
                        text = job.toolTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (onDelete != null && !isActive) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("delete_job_${job.jobId}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Status jujur dari worker (bukan status tampilan): "Dibatalkan" tetap
            // "Dibatalkan", bukan "Gagal" — pengelompokan Gagal hanya di ringkasan/filter.
            JobStatusBadgeRow(
                status = job.status,
                percent = job.progressPercent,
                isRetryable = canRetry,
                executionMode = job.executionMode
            )

            val metaParts = buildList {
                add(dateFormatter.format(Date(job.createdAt)))
                add("#${job.jobId.take(8)}")
                if (job.inputSummary.isNotBlank()) add(job.inputSummary)
                val firstExisting = existingOutputs.firstOrNull()
                if (firstExisting != null) add(firstExisting.displayName)
                if (!isActive && (job.startedAt > 0L || job.completedAt > 0L)) {
                    add(formatElapsedDuration(job.startedAt, job.completedAt, job.createdAt, isEnglish))
                }
                if (firstExisting != null) {
                    add(
                        FileStorageManager.companionFormatBytes(
                            infoByPath[firstExisting.file.absolutePath]?.sizeBytes ?: 0L
                        )
                    )
                }
            }
            Text(
                text = metaParts.joinToString(" • "),
                style = MonoTextStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            when (job.status) {
                ToolJobWorker.STATUS_QUEUED,
                ToolJobWorker.STATUS_PREPARING -> {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = displayStatus.color(),
                        strokeCap = StrokeCap.Round
                    )
                    if (job.progressMessage.isNotBlank()) {
                        Text(
                            text = job.progressMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                ToolJobWorker.STATUS_RUNNING -> {
                    val percent = job.progressPercent.coerceIn(0, 100)
                    val etaMillis = estimateRemainingMillis(job, job.updatedAt)
                    val telemetry = if (etaMillis != null) {
                        "$percent% · " + stringResource(
                            R.string.job_eta_remaining,
                            formatJobEta(etaMillis, isEnglish)
                        )
                    } else {
                        "$percent%"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                    ) {
                        LinearProgressIndicator(
                            progress = { percent / 100f },
                            modifier = Modifier.weight(1f),
                            color = displayStatus.color(),
                            strokeCap = StrokeCap.Round
                        )
                        Text(
                            text = telemetry,
                            style = MonoTextStyle,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                    if (job.progressMessage.isNotBlank()) {
                        Text(
                            text = job.progressMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                ToolJobWorker.STATUS_FAILED,
                ToolJobWorker.STATUS_INTERRUPTED -> {
                    val container = if (job.status == ToolJobWorker.STATUS_FAILED) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        semantic.warningContainer
                    }
                    val content = if (job.status == ToolJobWorker.STATUS_FAILED) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        semantic.onWarningContainer
                    }
                    val icon = if (job.status == ToolJobWorker.STATUS_FAILED) {
                        Icons.Filled.ErrorOutline
                    } else {
                        Icons.Filled.PauseCircleOutline
                    }
                    val msg = job.errorMessage.ifBlank { job.progressMessage }.ifBlank {
                        stringResource(
                            if (job.status == ToolJobWorker.STATUS_FAILED) {
                                R.string.job_status_failed
                            } else {
                                R.string.job_status_interrupted
                            }
                        )
                    }
                    Surface(
                        shape = HariMuThemeTokens.shapes.control,
                        color = container,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = content,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (!canRetry) {
                        Text(
                            text = stringResource(R.string.job_retry_unavailable),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                ToolJobWorker.STATUS_SUCCEEDED -> {
                    if (job.summary.isNotBlank()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = semantic.success,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = job.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (missingOutputs) {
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
                }
                ToolJobWorker.STATUS_CANCELLED -> {
                    if (!canRetry) {
                        Text(
                            text = stringResource(R.string.job_retry_unavailable),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (uploadTask != null) {
                UploadTaskStatusRow(
                    task = uploadTask,
                    onRetry = if (uploadTask.status == UploadStatus.FAILED && onRetryUpload != null) {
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
                if (isActive && onCancel != null) {
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("cancel_job_${job.jobId}")
                    ) {
                        Icon(Icons.Filled.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.action_cancel))
                    }
                }
                if (isAttention && canRetry && onRetry != null) {
                    OutlinedButton(
                        onClick = onRetry,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("retry_job_${job.jobId}")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.job_action_retry))
                    }
                }
                if (onOpenTool != null) {
                    TextButton(
                        onClick = onOpenTool,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("open_tool_job_${job.jobId}")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.job_action_open_tool))
                    }
                }
                if (onOpenDetails != null) {
                    TextButton(
                        onClick = onOpenDetails,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("details_job_${job.jobId}")
                    ) {
                        Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.action_details))
                    }
                }
            }
        }
    }
}
