package com.harimu.app.core.design.converter

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.harimu.app.R
import com.harimu.app.core.converter.DetectedSource
import com.harimu.app.core.data.JobEntity
import com.harimu.app.core.design.HariMuColors
import com.harimu.app.core.design.HariMuThemeTokens
import com.harimu.app.core.design.MonoTextStyle
import com.harimu.app.core.design.filesInfoState
import com.harimu.app.core.design.jobs.decodeJobOutputs
import com.harimu.app.core.files.FileStorageManager
import com.harimu.app.core.jobs.ToolJobWorker
import com.harimu.app.core.toolapi.ToolOutputFile

/**
 * Matematika murni Pipeline Factory (Fase 6 UI/UX Redesign).
 *
 * Semua posisi/keputusan di sini adalah fungsi murni dari data nyata
 * ([JobEntity] dari `JobManager`, [DetectedSource] dari workbench) — tidak ada
 * angka simulasi. Diuji murni di `PipelineStationComponentsTest`.
 */
object PipelineMath {

    /**
     * Job yang sedang "di atas ban berjalan": RUNNING didahulukan, lalu
     * PREPARING, lalu QUEUED. `null` bila tidak ada job aktif — ban berjalan
     * berhenti (jujur), bukan bergerak tanpa job.
     */
    fun activeJob(jobs: List<JobEntity>): JobEntity? {
        val running = jobs.firstOrNull { it.status == ToolJobWorker.STATUS_RUNNING }
        if (running != null) return running
        val preparing = jobs.firstOrNull { it.status == ToolJobWorker.STATUS_PREPARING }
        if (preparing != null) return preparing
        return jobs.firstOrNull { it.status == ToolJobWorker.STATUS_QUEUED }
    }

    /** Job SELESAI terbaru (berdasarkan `updatedAt`); `null` bila belum ada. */
    fun latestFinishedJob(jobs: List<JobEntity>): JobEntity? =
        jobs.filter { it.status == ToolJobWorker.STATUS_SUCCEEDED }
            .maxByOrNull { it.updatedAt }

    /** Posisi "kotak" di ban berjalan dari persen nyata (0..100 → 0f..1f, dijepit). */
    fun conveyorBoxFraction(percent: Int): Float = (percent.coerceIn(0, 100)) / 100f

    /**
     * Fraksi kotak untuk satu job: hanya job RUNNING yang menggerakkan kotak
     * (mengikuti `progressPercent` nyatanya); QUEUED/PREPARING/`null` → 0f
     * (kotak parkir di ujung awal ban — belum bergerak).
     */
    fun boxFractionForJob(job: JobEntity?): Float {
        if (job == null) return 0f
        if (job.status != ToolJobWorker.STATUS_RUNNING) return 0f
        return conveyorBoxFraction(job.progressPercent)
    }

    /**
     * Label chip format: `"MP4 → MP3"`. Bila salah satu ujung tidak diketahui,
     * hanya ujung yang diketahui yang tampil (tidak ada format yang ditebak);
     * bila keduanya kosong → `""`.
     */
    fun formatChipLabel(sourceExt: String?, targetExt: String?): String {
        val source = sourceExt?.trim()?.uppercase().orEmpty()
        val target = targetExt?.trim()?.uppercase().orEmpty()
        return when {
            source.isNotEmpty() && target.isNotEmpty() -> "$source → $target"
            source.isNotEmpty() -> source
            target.isNotEmpty() -> target
            else -> ""
        }
    }

    /**
     * Satu chip per format sumber yang berbeda (ekstensi unik, huruf besar),
     * masing-masing dipasangkan dengan format tujuan yang dipilih (`null` bila
     * target belum dipilih — chip hanya menampilkan format asal).
     */
    fun sourceFormatLabels(sources: List<DetectedSource>, targetExt: String?): List<Pair<String, String?>> {
        val distinctExts = sources
            .map { it.extension.trim().uppercase() }
            .filter { it.isNotEmpty() }
            .distinct()
        val target = targetExt?.trim()?.uppercase()?.ifEmpty { null }
        return distinctExts.map { it to target }
    }
}

/**
 * Kartu satu stasiun pabrik: lencana nomor (aksen baja) + judul + subjudul,
 * lalu isi dari pemanggil (slot). Modifier pemanggil diterapkan di root
 * (skill `compose-component-design`).
 */
@Composable
fun StationCard(
    number: String,
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pipeline_station_$number"),
        shape = HariMuThemeTokens.shapes.card,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = HariMuThemeTokens.shapes.iconTile,
                    color = HariMuColors.PipelineSteelBlue,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = number,
                            style = MonoTextStyle.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            content()
        }
    }
}

/**
 * Ban berjalan: rel baja + isi kuning keselamatan sepanjang persen nyata +
 * "kotak" berkas yang posisinya fungsi murni dari persen ([PipelineMath]).
 * Tidak ada animasi: posisi hanya berubah saat persen nyata berubah
 * (rekomposisi dari `JobManager`); saat tidak ada job berjalan, kotak parkir
 * di ujung awal dan ban menampilkan status jujur (bukan bergerak kosong).
 */
@Composable
fun ConveyorProgress(job: JobEntity?, modifier: Modifier = Modifier) {
    val fraction = PipelineMath.boxFractionForJob(job)
    val isRunning = job?.status == ToolJobWorker.STATUS_RUNNING
    val percent = job?.progressPercent?.coerceIn(0, 100) ?: 0
    val statusText = when {
        job == null -> stringResource(R.string.pipeline_conveyor_idle)
        job.status == ToolJobWorker.STATUS_QUEUED ->
            stringResource(R.string.converter_queue_status_queued)

        job.status == ToolJobWorker.STATUS_PREPARING ->
            stringResource(R.string.progress_preparing)

        job.status == ToolJobWorker.STATUS_RUNNING ->
            job.progressMessage.ifBlank {
                stringResource(R.string.job_status_running, percent)
            }

        else -> job.progressMessage.ifBlank {
            stringResource(R.string.pipeline_conveyor_idle)
        }
    }
    val beltDescription = if (isRunning) {
        stringResource(R.string.pipeline_conveyor_cd, percent)
    } else {
        statusText
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pipeline_conveyor"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .semantics {
                    contentDescription = beltDescription
                    if (isRunning) {
                        progressBarRangeInfo = ProgressBarRangeInfo(
                            current = fraction,
                            range = 0f..1f
                        )
                    }
                }
        ) {
            // Rel ban berjalan.
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                border = BorderStroke(1.dp, HariMuColors.PipelineSteelBlue.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxHeight())
            }
            // Isi kuning keselamatan sepanjang persen nyata.
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fraction)
                        .background(
                            HariMuColors.PipelineSafetyYellow.copy(alpha = 0.85f),
                            RoundedCornerShape(8.dp)
                        )
                )
            }
            // "Kotak" berkas: posisi fungsi murni dari persen (fase Layout).
            val boxSize = 36.dp
            val boxOffset = (maxWidth - boxSize) * fraction
            Box(
                modifier = Modifier
                    .size(boxSize)
                    .offset(x = boxOffset)
                    .align(Alignment.CenterStart)
                    .background(
                        HariMuColors.PipelineSteelBlue,
                        RoundedCornerShape(6.dp)
                    )
                    .testTag("pipeline_conveyor_box"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Archive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isRunning) {
                Text(
                    text = "$percent%",
                    style = MonoTextStyle.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        if (job != null) {
            Text(
                text = job.toolTitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Chip format mono: `"MP4 → MP3"` (atau satu ujung bila ujung lain tak diketahui). */
@Composable
fun FormatChip(sourceExt: String?, targetExt: String?, modifier: Modifier = Modifier) {
    val label = PipelineMath.formatChipLabel(sourceExt, targetExt)
    if (label.isEmpty()) return
    Surface(
        shape = HariMuThemeTokens.shapes.control,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, HariMuColors.PipelineSteelBlue.copy(alpha = 0.5f)),
        modifier = modifier.testTag("pipeline_format_chip")
    ) {
        Text(
            text = label,
            style = MonoTextStyle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

/** Panah penghubung antar stasiun pada susunan vertikal (HP). Dekoratif. */
@Composable
fun PipelineArrowDown(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pipeline_arrow_down"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.ArrowDownward,
            contentDescription = null,
            tint = HariMuColors.PipelineSteelBlue,
            modifier = Modifier.size(24.dp)
        )
    }
}

/**
 * Baris chip format stasiun Input: satu chip per format sumber yang berbeda
 * ("MP4 → MP3", "PNG → WEBP", …) dari data nyata workbench. Tidak tampil
 * bila belum ada berkas masuk.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PipelineInputFormatRow(sources: List<DetectedSource>, targetExt: String?, modifier: Modifier = Modifier) {
    val labels = remember(sources, targetExt) {
        PipelineMath.sourceFormatLabels(sources, targetExt)
    }
    if (labels.isEmpty()) return
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pipeline_input_formats"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        labels.forEach { (sourceExt, target) ->
            FormatChip(sourceExt = sourceExt, targetExt = target)
        }
    }
}

/**
 * Stasiun Output: berkas selesai terbaru (job SUCCEEDED terbaru dari
 * `JobManager`) + aksi Buka / Bagikan / Simpan / Konversi Lagi — semuanya
 * memanggil callback yang sudah ada di layar (tidak ada aksi baru yang
 * diklaim). Bila berkas hasil sudah terhapus dari disk, tampilkan banner
 * `job_file_missing` (pola yang sama dengan kartu antrean); bila belum ada
 * job selesai, tampilkan teks kosong yang jujur.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PipelineOutputStation(
    job: JobEntity?,
    onOpenOutput: (ToolOutputFile) -> Unit,
    onShareOutput: (ToolOutputFile) -> Unit,
    onSaveOutput: (ToolOutputFile) -> Unit,
    onConvertAgain: (ToolOutputFile) -> Unit,
    modifier: Modifier = Modifier
) {
    if (job == null) {
        Text(
            text = stringResource(R.string.pipeline_output_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
                .fillMaxWidth()
                .testTag("pipeline_output_empty")
        )
        return
    }

    val outputs = remember(job.jobId, job.outputsJson, job.outputPath) {
        decodeJobOutputs(job)
    }
    // A5-B10: status berkas dibaca di IO (filesInfoState), bukan saat komposisi.
    val filesInfo by filesInfoState(outputs.map { it.file }, refreshKey = job.updatedAt)
    val infoByPath = filesInfo.infos.associateBy { it.file.absolutePath }
    val existingOutputs = outputs.filter { infoByPath[it.file.absolutePath]?.exists == true }
    val primaryOut = existingOutputs.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pipeline_output_station"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = HariMuThemeTokens.semantic.success,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = job.toolTitle,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        if (job.summary.isNotBlank()) {
            Text(
                text = job.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        if (filesInfo.loaded && outputs.isNotEmpty() && primaryOut == null) {
            Surface(
                shape = HariMuThemeTokens.shapes.control,
                color = HariMuThemeTokens.semantic.warningContainer,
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
                        tint = HariMuThemeTokens.semantic.onWarningContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.job_file_missing),
                        style = MaterialTheme.typography.bodySmall,
                        color = HariMuThemeTokens.semantic.onWarningContainer,
                        modifier = Modifier.testTag("pipeline_output_missing")
                    )
                }
            }
        }
        if (primaryOut != null) {
            val sizeBytes = infoByPath[primaryOut.file.absolutePath]?.sizeBytes ?: 0L
            Text(
                text = "${primaryOut.displayName} • " +
                    FileStorageManager.companionFormatBytes(sizeBytes),
                style = MonoTextStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("pipeline_output_file")
            )
            FormatChip(
                sourceExt = null,
                targetExt = primaryOut.file.extension
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextButton(
                    onClick = { onOpenOutput(primaryOut) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("pipeline_output_open")
                ) {
                    Text(stringResource(R.string.action_open))
                }
                TextButton(
                    onClick = { onShareOutput(primaryOut) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("pipeline_output_share")
                ) {
                    Text(stringResource(R.string.action_share))
                }
                TextButton(
                    onClick = { onSaveOutput(primaryOut) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("pipeline_output_save")
                ) {
                    Text(stringResource(R.string.action_save))
                }
                TextButton(
                    onClick = { onConvertAgain(primaryOut) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("pipeline_output_again")
                ) {
                    Text(stringResource(R.string.pipeline_convert_again))
                }
            }
        }
        if (existingOutputs.size > 1) {
            Text(
                text = stringResource(
                    R.string.converter_queue_extra_outputs,
                    existingOutputs.size - 1
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
