package com.harimu.app.core.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Kartu KPI dashboard — UI/UX Redesign Fase 1; dipakai Fase 2 (`HomeScreen`).
 *
 * Struktur (riset v8 "Pusat Kendali"): label kecil + angka besar + delta kecil +
 * sparkline tipis 24 dp. Nilai dan delta adalah data nyata yang dihitung
 * `HomeViewModel` (Fase 2) — komponen ini tidak menghitung apa pun sendiri.
 *
 * Catatan tipografi: riset memakai 34 sp untuk angka KPI, tetapi kartu grid 2 kolom
 * memakai `displaySmall` (26 sp) agar nilai tetap muat tanpa elipsis pada
 * `fontScale = 1.5f` (DESIGN-SYSTEM.md §4 membolehkan elipsis di grid padat, tetapi
 * nilai KPI yang terpotong adalah cacat, bukan toleransi).
 *
 * @param label Judul kartu (dari `strings.xml` di call site).
 * @param value Angka KPI, sudah diformat (mis. "128", "2,1 GB", "78%"); dirender
 *   mono? Tidak — angka KPI memakai PlusJakartaSans Bold (`displaySmall`); telemetri
 *   murni (ukuran byte, persen) tetap JetBrainsMono di tempat lain.
 * @param delta Teks delta kecil (mis. "+12 dari minggu lalu"); `null` = tidak tampil.
 * @param deltaTone Warna delta; `null` = `onSurfaceVariant`.
 * @param sparklineValues Titik sparkline (butuh ≥ 2 titik berhingga; bila kurang,
 *   sparkline tidak digambar — bukan error). Nilai dinormalisasi ke tinggi canvas.
 * @param sparklineColor Warna garis + isi sparkline.
 * @param onClick `null` = kartu informatif (tanpa klik); bila diisi, kartu menjadi
 *   tombol (`Role.Button`, target sentuh ≥ 48 dp).
 */
@Composable
fun KpiCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    delta: String? = null,
    deltaTone: StatusTone? = null,
    sparklineValues: List<Float>? = null,
    sparklineColor: Color = HariMuColors.TealEmerald,
    onClick: (() -> Unit)? = null,
    testTag: String? = null
) {
    val spacing = HariMuThemeTokens.spacing
    val deltaColor = when (deltaTone) {
        StatusTone.SUCCESS -> HariMuThemeTokens.semantic.success
        StatusTone.WARNING -> HariMuThemeTokens.semantic.warning
        StatusTone.ERROR -> MaterialTheme.colorScheme.error
        StatusTone.INFO -> HariMuThemeTokens.semantic.info
        null -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val rootModifier = modifier
        .then(
            if (onClick != null) {
                Modifier.clickable(role = Role.Button) { onClick() }
            } else {
                Modifier
            }
        )
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        .sizeIn(minHeight = HariMuThemeTokens.controls.minTouchTarget)
    Surface(
        modifier = rootModifier,
        shape = HariMuThemeTokens.shapes.card,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            HariMuThemeTokens.borders.hairline,
            MaterialTheme.colorScheme.outline.copy(alpha = HariMuThemeTokens.layout.cardBorderAlpha)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (delta != null) {
                Text(
                    text = delta,
                    style = MaterialTheme.typography.bodySmall,
                    color = deltaColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (sparklineValues != null) {
                Sparkline(
                    values = sparklineValues,
                    color = sparklineColor,
                    modifier = Modifier.heightIn(min = 24.dp)
                )
            }
        }
    }
}

/**
 * Sparkline tipis (garis + isi) untuk [KpiCard].
 *
 * Digambar dengan `drawWithCache` (tanpa alokasi `Path`/`Brush` per frame, sesuai
 * DESIGN-SYSTEM.md §9.4): titik dinormalisasi ke ukuran canvas; nilai non-finite
 * dibuang; bila tersisa < 2 titik, tidak ada yang digambar. Data sparkline bersifat
 * statis per pemuatan (bukan tick per frame), jadi tidak ada isolasi rekomposisi
 * tambahan yang dibutuhkan.
 *
 * @param contentDescription Bila diisi, sparkline mempublikasikan deskripsi itu ke
 *   TalkBack; bila `null` (default), sparkline murni dekoratif dan tidak punya node
 *   semantics — label + nilai [KpiCard] yang membacakan artinya.
 */
@Composable
fun Sparkline(
    values: List<Float>,
    modifier: Modifier = Modifier,
    color: Color = HariMuColors.TealEmerald,
    strokeWidth: Dp = 1.5.dp,
    contentDescription: String? = null
) {
    val finiteValues = values.filter { it.isFinite() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp)
            .then(modifier)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            )
            .drawWithCache {
                val points = if (finiteValues.size < 2) {
                    emptyList()
                } else {
                    val min = finiteValues.min()
                    val max = finiteValues.max()
                    val range = max - min
                    finiteValues.mapIndexed { index, value ->
                        val x = size.width * index / (finiteValues.size - 1).toFloat()
                        val y = if (range == 0f) {
                            size.height / 2f
                        } else {
                            size.height - (value - min) / range * size.height
                        }
                        Offset(x, y)
                    }
                }
                val linePath = Path().apply {
                    points.forEachIndexed { index, point ->
                        if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(linePath)
                    if (points.isNotEmpty()) {
                        lineTo(points.last().x, size.height)
                        lineTo(points.first().x, size.height)
                        close()
                    }
                }
                val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                onDrawBehind {
                    if (points.isNotEmpty()) {
                        drawPath(fillPath, color = color.copy(alpha = 0.12f))
                        drawPath(linePath, color = color, style = stroke)
                    }
                }
            }
    )
}
