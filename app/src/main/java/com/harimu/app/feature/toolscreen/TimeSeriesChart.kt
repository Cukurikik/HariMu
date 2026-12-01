package com.harimu.app.feature.toolscreen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.harimu.app.R
import com.harimu.app.core.design.HariMuSectionCard
import com.harimu.app.core.toolapi.ChartPoint
import java.util.Locale

/**
 * Grafik garis sederhana untuk deret waktu hasil tool (B-01, riwayat kurs
 * CORE-13). Canvas Compose murni, tanpa dependency chart baru.
 *
 * Alasan tiap elemen (antislop R-31): garis menunjukkan arah tren; area di
 * bawah garis membantu membaca besar perubahan sekilas; titik awal/akhir
 * menandai batas rentang; label min/maks memberi skala tanpa sumbu penuh
 * yang memakan ruang. Tidak ada data palsu: hanya titik nyata yang
 * digambar; bila kurang dari 2 titik, komponen tidak tampil sama sekali.
 */
@Composable
fun TimeSeriesChart(points: List<ChartPoint>, title: String?, modifier: Modifier = Modifier) {
    if (points.size < 2) return
    val min = remember(points) { points.minOf { it.value } }
    val max = remember(points) { points.maxOf { it.value } }
    val firstLabel = points.first().label
    val lastLabel = points.last().label
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    val description = if (title.isNullOrBlank()) {
        stringResource(R.string.chart_min_max_fmt, formatChartValue(min), formatChartValue(max))
    } else {
        "$title. " + stringResource(
            R.string.chart_min_max_fmt,
            formatChartValue(min),
            formatChartValue(max)
        )
    }

    HariMuSectionCard(
        modifier = modifier
            .testTag("time_series_chart")
            .semantics { contentDescription = description }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = stringResource(
                    R.string.chart_min_max_fmt,
                    formatChartValue(min),
                    formatChartValue(max)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
            ) {
                val left = 8.dp.toPx()
                val right = 8.dp.toPx()
                val top = 8.dp.toPx()
                val bottom = 8.dp.toPx()
                val width = size.width - left - right
                val height = size.height - top - bottom
                val span = (max - min).takeIf { it > 0.0 } ?: 1.0
                fun x(index: Int): Float = left + index * width / (points.size - 1).coerceAtLeast(1)
                fun y(value: Double): Float = top + (1f - ((value - min) / span).toFloat()) * height
                // Garis grid horizontal (0%, 50%, 100%) sebagai patokan skala.
                listOf(0f, 0.5f, 1f).forEach { fraction ->
                    val gy = top + fraction * height
                    drawLine(
                        color = gridColor,
                        start = Offset(left, gy),
                        end = Offset(left + width, gy),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                val linePath = Path().apply {
                    points.forEachIndexed { index, point ->
                        if (index == 0) moveTo(x(index), y(point.value)) else lineTo(x(index), y(point.value))
                    }
                }
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(x(points.lastIndex), top + height)
                    lineTo(x(0), top + height)
                    close()
                }
                drawPath(path = fillPath, color = fillColor)
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
                points.forEachIndexed { index, point ->
                    drawCircle(
                        color = lineColor,
                        radius = 3.dp.toPx(),
                        center = Offset(x(index), y(point.value))
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = firstLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = lastLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun formatChartValue(value: Double): String = when {
    value >= 100 -> String.format(Locale.US, "%.2f", value)
    value >= 1 -> String.format(Locale.US, "%.4f", value)
    else -> String.format(Locale.US, "%.6f", value)
}
