package com.harimu.app.core.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.harimu.app.R

/**
 * Status tampilan pekerjaan — UI/UX Redesign Fase 1; dipakai Fase 3 (`HistoryScreen`).
 *
 * Empat status tampilan ini adalah penyederhanaan dari status `ToolJobWorker`
 * (`QUEUED`, `PREPARING`, `RUNNING`, `SUCCEEDED`, `FAILED`, `CANCELLED`,
 * `INTERRUPTED`); pemetaan status worker → status tampilan diputuskan di Fase 3
 * (rencana §2.3): Berjalan = `RUNNING` + `PREPARING`, Menunggu = `QUEUED`,
 * Selesai = `SUCCEEDED`, Gagal = `FAILED` + `INTERRUPTED`.
 */
enum class JobDisplayStatus(val labelRes: Int) {
    RUNNING(R.string.job_status_running_plain),
    QUEUED(R.string.job_status_queued),
    SUCCEEDED(R.string.job_status_completed),
    FAILED(R.string.job_status_failed);

    /**
     * Warna status dari token semantik (`HariMuSemanticColors.job*`, dipetakan
     * per tema di `Theme.kt#semanticColorsFor`): terang digelapkan agar lolos
     * WCAG AA, gelap/AMOLED memakai nilai riset v8 persis.
     */
    @Composable
    fun color(): Color {
        val semantic = HariMuThemeTokens.semantic
        return when (this) {
            RUNNING -> semantic.jobRunning
            QUEUED -> semantic.jobWaiting
            SUCCEEDED -> semantic.jobSucceeded
            FAILED -> semantic.jobFailed
        }
    }
}

/**
 * Chip status pekerjaan kecil (dot + label) — riset v8 "Ruang Job", mis. "BERJALAN 62%".
 *
 * Chip ini indikator status, bukan kontrol: tidak bisa diklik dan tidak punya
 * target sentuh 48 dp. Teks memakai `contrastSafeAccent` (DESIGN-SYSTEM.md §3.3)
 * agar kontras di tema terang; dot memakai warna status mentah (dekoratif).
 *
 * @param percent Hanya dipakai bila [status] == [JobDisplayStatus.RUNNING]:
 *   label menjadi "Berjalan (62%)" lewat `R.string.job_status_running` yang sudah
 *   ada. Untuk status lain, `percent` diabaikan.
 */
@Composable
fun JobStatusChip(
    status: JobDisplayStatus,
    modifier: Modifier = Modifier,
    percent: Int? = null,
    testTag: String? = null
) {
    val statusColor = status.color()
    val label = if (status == JobDisplayStatus.RUNNING && percent != null) {
        stringResource(R.string.job_status_running, percent)
    } else {
        stringResource(status.labelRes)
    }
    val textColor = HariMuThemeTokens.semantic.contrastSafeAccent(statusColor)
    Surface(
        modifier = modifier.then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        shape = HariMuThemeTokens.shapes.chip,
        color = statusColor.copy(alpha = 0.12f),
        border = BorderStroke(
            HariMuThemeTokens.borders.hairline,
            statusColor.copy(alpha = 0.35f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.xxs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(statusColor, CircleShape)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = textColor
            )
        }
    }
}

/**
 * Satu butir strip status sistem (riset v8 "Pusat Kendali"): label + nilai mono +
 * nada status. Nilai berasal dari data nyata yang dimuat `HomeViewModel` (Fase 2)
 * — komponen ini tidak membaca gateway/disk sendiri.
 */
@Immutable
data class SystemStatusItem(val label: String, val value: String, val tone: StatusTone)

/**
 * Strip status sistem horizontal — riset v8, mis. "Gateway LIVE · Penyimpanan
 * 2,1 GB / 8 GB · Tema Gelap".
 *
 * Baris bisa di-scroll horizontal bila tidak muat (layar kecil / `fontScale = 1.5f`);
 * butir tampil sebagai teks biasa (label + nilai mono), tanpa klik di Fase 1.
 */
@Composable
fun SystemStatusStrip(items: List<SystemStatusItem>, modifier: Modifier = Modifier, testTag: String? = null) {
    Row(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { index, item ->
            SystemStatusStripItem(
                item = item,
                modifier = if (testTag != null) Modifier.testTag("$testTag-item-$index") else Modifier
            )
        }
    }
}

@Composable
private fun SystemStatusStripItem(item: SystemStatusItem, modifier: Modifier = Modifier) {
    val toneColor = when (item.tone) {
        StatusTone.SUCCESS -> HariMuThemeTokens.semantic.success
        StatusTone.WARNING -> HariMuThemeTokens.semantic.warning
        StatusTone.ERROR -> MaterialTheme.colorScheme.error
        StatusTone.INFO -> HariMuThemeTokens.semantic.info
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.xxs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(toneColor, CircleShape)
        )
        Text(
            text = item.label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = item.value,
            style = MonoTextStyle,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
