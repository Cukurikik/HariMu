package com.harimu.app.core.design.image

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.PhotoSizeSelectLarge
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.harimu.app.R
import com.harimu.app.core.design.HariMuThemeTokens
import com.harimu.app.core.image.ImageOperation
import com.harimu.app.feature.studios.ImageOperationStackUiState
import kotlin.math.roundToInt

/**
 * Fase 9 — panel Tumpukan Operasi: pratinjau + lencana ukuran hasil +
 * saklar tumpukan + daftar langkah yang bisa diurutkan ulang.
 *
 * BUKAN panel lapisan komposisi matriks: di sini tiap kartu adalah SATU
 * operasi pada satu gambar (bukan satu gambar/teks/stiker di kanvas).
 * Urutan atas→bawah = urutan penerapan; kartu yang dimatikan dilewati.
 *
 * Kejujuran: pratinjau digambar dari bitmap hasil penerapan operasi yang
 * sebenarnya; lencana ukuran adalah estimasi yang selalu berlabel
 * "Perkiraan" (angka pasti hanya ada setelah ekspor).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OperationStackPanel(
    state: ImageOperationStackUiState,
    onToggleStack: (Boolean) -> Unit,
    onToggleOp: (String) -> Unit,
    onMoveOp: (String, Int) -> Unit,
    onRemoveOp: (String) -> Unit,
    onUpdateOp: (ImageOperation) -> Unit,
    onAddStep: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = HariMuThemeTokens.spacing
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        // ---- Pratinjau (gambar nyata hasil penerapan operasi aktif) ----
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .testTag("op_stack_preview"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                StackCheckerboard(modifier = Modifier.fillMaxSize())
                val preview = state.preview
                if (preview != null && !preview.isRecycled) {
                    Image(
                        bitmap = preview.asImageBitmap(),
                        contentDescription = stringResource(R.string.op_stack_preview),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = stringResource(R.string.op_stack_preview),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                if (state.isRendering) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter))
                }
            }
        }

        // ---- Lencana ukuran hasil (estimasi, selalu berlabel "Perkiraan") ----
        Text(
            text = state.estimatedSizeText.ifBlank { "—" },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("op_stack_badge")
        )

        // ---- Saklar cepat tumpukan ----
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.op_stack_stack_enabled),
                style = MaterialTheme.typography.bodyMedium
            )
            Switch(
                checked = state.stack.stackEnabled,
                onCheckedChange = onToggleStack,
                modifier = Modifier.testTag("op_stack_toggle")
            )
        }

        // ---- Daftar langkah ----
        if (state.stack.operations.isEmpty()) {
            Text(
                text = stringResource(R.string.op_stack_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = spacing.sm)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                itemsIndexed(
                    items = state.stack.operations,
                    key = { _, op -> op.id },
                    contentType = { _, op -> op::class.simpleName }
                ) { index, op ->
                    OperationStackCard(
                        op = op,
                        index = index,
                        canMoveUp = index > 0,
                        canMoveDown = index < state.stack.operations.lastIndex,
                        onToggle = { onToggleOp(op.id) },
                        onMoveUp = { onMoveOp(op.id, -1) },
                        onMoveDown = { onMoveOp(op.id, 1) },
                        onRemove = { onRemoveOp(op.id) },
                        onUpdate = onUpdateOp,
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onAddStep,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("op_stack_add_btn")
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(text = stringResource(R.string.op_stack_add_step))
        }
    }
}

/** Papan catur kecil untuk latar transparan pratinjau (pola yang sama dengan matriks). */
@Composable
private fun StackCheckerboard(modifier: Modifier = Modifier) {
    val light = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    val dark = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.12f)
    Canvas(modifier = modifier) {
        val cols = 12
        val rows = 8
        val cellW = size.width / cols
        val cellH = size.height / rows
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                drawRect(
                    color = if ((r + c) % 2 == 0) light else dark,
                    topLeft = androidx.compose.ui.geometry.Offset(c * cellW, r * cellH),
                    size = Size(cellW, cellH)
                )
            }
        }
    }
}

private fun operationIcon(op: ImageOperation): ImageVector = when (op) {
    is ImageOperation.Crop -> Icons.Filled.Crop
    is ImageOperation.Resize -> Icons.Filled.PhotoSizeSelectLarge
    is ImageOperation.Compress -> Icons.Filled.Compress
    is ImageOperation.Watermark -> Icons.Filled.TextFields
    is ImageOperation.Rotate -> Icons.Filled.RotateRight
    is ImageOperation.Filter -> Icons.Filled.Tune
}

@Composable
private fun operationName(op: ImageOperation): String = when (op) {
    is ImageOperation.Crop -> stringResource(R.string.op_crop)
    is ImageOperation.Resize -> stringResource(R.string.op_resize)
    is ImageOperation.Compress -> stringResource(R.string.op_compress)
    is ImageOperation.Watermark -> stringResource(R.string.op_watermark)
    is ImageOperation.Rotate -> stringResource(R.string.op_rotate)
    is ImageOperation.Filter -> stringResource(R.string.op_filter)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OperationStackCard(
    op: ImageOperation,
    index: Int,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggle: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    onUpdate: (ImageOperation) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = HariMuThemeTokens.spacing
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("op_stack_card_${op.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (op.enabled) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            }
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(spacing.sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Pegangan susun — motif visual saja (tanpa drag: drag
                // bertabrakan dengan scroll LazyColumn; urutan lewat tombol
                // Naik/Turun, sama seperti preseden Fase 4 trim handles).
                Icon(
                    Icons.Filled.DragHandle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Icon(
                    operationIcon(op),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "${index + 1}. ${operationName(op)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = op.enabled,
                    onCheckedChange = { onToggle() },
                    modifier = Modifier.testTag("op_stack_vis_${op.id}")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onMoveUp,
                    enabled = canMoveUp,
                    modifier = Modifier.testTag("op_stack_up_${op.id}")
                ) {
                    Icon(Icons.Filled.ArrowUpward, contentDescription = stringResource(R.string.cd_image_layer_up))
                }
                IconButton(
                    onClick = onMoveDown,
                    enabled = canMoveDown,
                    modifier = Modifier.testTag("op_stack_down_${op.id}")
                ) {
                    Icon(Icons.Filled.ArrowDownward, contentDescription = stringResource(R.string.cd_image_layer_down))
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("op_stack_del_${op.id}")
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.cd_image_layer_delete))
                }
            }
            OperationParamEditor(op = op, onUpdate = onUpdate)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OperationParamEditor(
    op: ImageOperation,
    onUpdate: (ImageOperation) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = HariMuThemeTokens.spacing
    when (op) {
        is ImageOperation.Crop -> {
            val ratios = listOf(
                ImageOperation.Crop.RATIO_ORIGINAL,
                "1:1",
                "16:9",
                "9:16",
                "4:3",
                "3:4"
            )
            Text(
                text = stringResource(R.string.op_stack_choose_ratio),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ratios.forEach { ratio ->
                    val label = if (ratio == ImageOperation.Crop.RATIO_ORIGINAL) {
                        stringResource(R.string.op_stack_ratio_original)
                    } else {
                        ratio
                    }
                    FilterChip(
                        selected = op.ratioLabel == ratio,
                        onClick = { onUpdate(op.copy(ratioLabel = ratio)) },
                        label = { Text(label) }
                    )
                }
            }
        }
        is ImageOperation.Resize -> {
            // Label ditempel sebagai contentDescription PADA Slider (bukan
            // mergeDescendants pada Column pembungkus): M3 1.3.2 Slider
            // adalah merge boundary sendiri — sliderSemantics merangkai
            // getIncreaseHorizontalSemanticsBounds() yang menerapkan
            // semantics(mergeDescendants = true) pada node akar Slider —
            // sehingga mergeConfig parent MELEWATINYA dan SetProgress /
            // ProgressBarRangeInfo tidak pernah mendarat di node Column
            // (CI f86b417). Node tergabung Slider sendiri kini membawa
            // label + SetProgress + ProgressBarRangeInfo (nilai eksak).
            // Label Text visual tetap ada untuk pengguna yang melihat;
            // TalkBack mengumumkannya sekali sebagai teks lalu sekali lagi
            // sebagai deskripsi slider — duplikasi kecil yang dicatat di
            // 10-FINAL.md §11.3 (bukan data palsu).
            val scaleLabel = stringResource(R.string.op_stack_scale, op.scalePercent)
            Column {
                Text(
                    text = scaleLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    // Label visual disembunyikan dari TalkBack: slider sudah
                    // mengumumkannya lewat contentDescription (10-FINAL.md §11.3).
                    modifier = Modifier.semantics { invisibleToUser() }
                )
                Slider(
                    value = op.scalePercent.toFloat(),
                    onValueChange = { onUpdate(op.copy(scalePercent = it.roundToInt())) },
                    valueRange = 25f..200f,
                    // Skala diabaikan engine bila maxEdge > 0 (lihat Resize
                    // di ImageOperationStack.kt) — slider dimatikan agar
                    // tidak menjadi kontrol mati.
                    enabled = op.maxEdge == 0,
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = scaleLabel }
                )
            }
            // Sisi terpanjang (maxEdge): 0 = tanpa batas, skala yang dipakai.
            // Nilai 0/256/…/4096 px (steps = 15 → interval 256 px).
            val maxEdgeLabel = stringResource(
                R.string.op_stack_max_edge,
                if (op.maxEdge == 0) stringResource(R.string.op_stack_no_limit) else "${op.maxEdge} px"
            )
            Column {
                Text(
                    text = maxEdgeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = spacing.xs).semantics { invisibleToUser() }
                )
                Slider(
                    value = op.maxEdge.toFloat(),
                    onValueChange = { onUpdate(op.copy(maxEdge = it.roundToInt())) },
                    valueRange = 0f..4096f,
                    steps = 15,
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = maxEdgeLabel }
                )
            }
        }
        is ImageOperation.Compress -> {
            Text(
                text = stringResource(R.string.op_stack_choose_format),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("JPG", "PNG", "WEBP").forEach { format ->
                    FilterChip(
                        selected = op.format == format,
                        onClick = { onUpdate(op.copy(format = format)) },
                        label = { Text(format) }
                    )
                }
            }
            // Label ditempel sebagai contentDescription PADA Slider (lihat
            // Resize di atas — mergeDescendants parent tidak pernah bisa
            // menarik properti keluar dari Slider yang adalah merge
            // boundary sendiri).
            val qualityLabel = stringResource(R.string.op_stack_quality, op.quality)
            Column {
                Text(
                    text = qualityLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    // Label visual disembunyikan dari TalkBack (lihat Resize).
                    modifier = Modifier.padding(top = spacing.xs).semantics { invisibleToUser() }
                )
                Slider(
                    value = op.quality.toFloat(),
                    onValueChange = { onUpdate(op.copy(quality = it.roundToInt())) },
                    valueRange = 10f..100f,
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = qualityLabel }
                )
            }
        }
        is ImageOperation.Watermark -> {
            OutlinedTextField(
                value = op.text,
                onValueChange = { onUpdate(op.copy(text = it)) },
                label = { Text(stringResource(R.string.op_stack_watermark_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            // Label ditempel sebagai contentDescription PADA Slider (lihat
            // Resize di atas — mergeDescendants parent tidak pernah bisa
            // menarik properti keluar dari Slider yang adalah merge
            // boundary sendiri).
            val opacityLabel = stringResource(R.string.op_stack_opacity, op.opacityPercent)
            Column {
                Text(
                    text = opacityLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    // Label visual disembunyikan dari TalkBack (lihat Resize).
                    modifier = Modifier.padding(top = spacing.xs).semantics { invisibleToUser() }
                )
                Slider(
                    value = op.opacityPercent.toFloat(),
                    onValueChange = { onUpdate(op.copy(opacityPercent = it.roundToInt())) },
                    valueRange = 5f..100f,
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = opacityLabel }
                )
            }
            Text(
                text = stringResource(R.string.op_stack_choose_position),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Label posisi adalah nilai data ImageEngine (sama seperti
                // label blend di matriks) — ditampilkan apa adanya.
                listOf("Kiri Atas", "Kanan Atas", "Tengah", "Kiri Bawah", "Kanan Bawah").forEach { pos ->
                    FilterChip(
                        selected = op.position == pos,
                        onClick = { onUpdate(op.copy(position = pos)) },
                        label = { Text(pos) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.op_stack_tiled),
                    style = MaterialTheme.typography.bodyMedium
                )
                Switch(checked = op.tiled, onCheckedChange = { onUpdate(op.copy(tiled = it)) })
            }
        }
        is ImageOperation.Rotate -> {
            Text(
                text = stringResource(R.string.op_stack_choose_degrees),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(90f, 180f, 270f).forEach { deg ->
                    FilterChip(
                        selected = op.degrees == deg,
                        onClick = { onUpdate(op.copy(degrees = deg)) },
                        label = { Text("${deg.toInt()}°") }
                    )
                }
            }
        }
        is ImageOperation.Filter -> {
            Text(
                text = stringResource(R.string.op_stack_choose_preset),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("grayscale", "sepia", "invert", "warm", "cool", "vintage").forEach { preset ->
                    FilterChip(
                        selected = op.preset == preset,
                        onClick = { onUpdate(op.copy(preset = preset)) },
                        label = { Text(preset.replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
            // Penyesuaian kecerahan/kontras/saturasi — parameter engine
            // `ImageEngine.applyFilter` yang sudah ada (bukan preset baru):
            // model Filter membawa ketiganya, default = netral (0/100/100).
            // Label ditempel sebagai contentDescription PADA Slider (pola
            // yang sama dengan Resize — Slider adalah merge boundary).
            val brightnessLabel = stringResource(R.string.op_stack_brightness, op.brightnessPercent)
            Column {
                Text(
                    text = brightnessLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = spacing.xs).semantics { invisibleToUser() }
                )
                Slider(
                    value = op.brightnessPercent.toFloat(),
                    onValueChange = { onUpdate(op.copy(brightnessPercent = it.roundToInt())) },
                    valueRange = -100f..100f,
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = brightnessLabel }
                )
            }
            val contrastLabel = stringResource(R.string.op_stack_contrast, op.contrastPercent)
            Column {
                Text(
                    text = contrastLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = spacing.xs).semantics { invisibleToUser() }
                )
                Slider(
                    value = op.contrastPercent.toFloat(),
                    onValueChange = { onUpdate(op.copy(contrastPercent = it.roundToInt())) },
                    valueRange = 0f..200f,
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = contrastLabel }
                )
            }
            val saturationLabel = stringResource(R.string.op_stack_saturation, op.saturationPercent)
            Column {
                Text(
                    text = saturationLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = spacing.xs).semantics { invisibleToUser() }
                )
                Slider(
                    value = op.saturationPercent.toFloat(),
                    onValueChange = { onUpdate(op.copy(saturationPercent = it.roundToInt())) },
                    valueRange = 0f..200f,
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = saturationLabel }
                )
            }
        }
    }
}
