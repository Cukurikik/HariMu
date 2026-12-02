package com.harimu.app.core.design.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.harimu.app.R
import com.harimu.app.core.design.HariMuColors
import com.harimu.app.core.design.HariMuThemeTokens
import com.harimu.app.core.design.KpiCard
import com.harimu.app.core.design.StatusTone
import com.harimu.app.core.design.ToolIdBadge
import com.harimu.app.core.design.accentColor
import com.harimu.app.core.design.icon
import com.harimu.app.core.toolapi.Tool
import com.harimu.app.core.toolapi.ToolGroup
import com.harimu.app.feature.home.RecentActivityItem

/**
 * Komponen khusus dashboard Home (Fase 2 UI/UX) — dibangun di atas komponen
 * bersama Fase 1 ([KpiCard]) tanpa menduplikasinya.
 *
 * Desain mengikuti v8 "HOME — Pusat Kendali": strip status sistem, grid KPI
 * dengan count-up + sparkline, Akses Cepat dari favorit, Aktivitas Terbaru.
 * Semua angka berasal dari [com.harimu.app.feature.home.HomeViewModel]; tidak
 * ada angka simulasi di sini.
 */

/** Data tampilan satu kartu KPI — nilai sudah diformat oleh pemanggil. */
data class DashboardKpiDisplay(
    val label: String,
    val value: String,
    /** Bila tidak null, nilai dianimasikan count-up menuju angka ini. */
    val countUpTarget: Int? = null,
    val delta: String? = null,
    val deltaTone: StatusTone? = null,
    val sparkline: List<Float>? = null,
    val sparklineColor: Color = HariMuColors.TealEmerald,
    val testTag: String
)

/**
 * Animasi masuk bertahap (fade + naik 12 dp, 220 ms, jeda 40 ms per indeks)
 * sesuai ritme motion DESIGN-SYSTEM §8.3.
 */
@Composable
fun dashboardEntranceModifier(index: Int, visible: Boolean): Modifier {
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 220, delayMillis = index * 40),
        label = "dashboardEntranceAlpha"
    )
    val offsetY by animateFloatAsState(
        targetValue = if (visible) 0f else 12f,
        animationSpec = tween(durationMillis = 220, delayMillis = index * 40),
        label = "dashboardEntranceOffset"
    )
    return Modifier.graphicsLayer {
        this.alpha = alpha
        translationY = offsetY
    }
}

/** Animasi angka count-up 0 → [target] selama 400 ms. */
@Composable
private fun rememberCountUp(target: Int): Int {
    val animatable = remember { Animatable(0, Int.VectorConverter) }
    LaunchedEffect(target) {
        if (animatable.value != target) {
            animatable.animateTo(target, tween(durationMillis = 400))
        }
    }
    return animatable.value
}

/** Grid KPI dashboard — 2 kolom di HP, 4 kolom di tablet (lebar ≥ 840 dp). */
@Composable
fun DashboardKpiGrid(
    toolsUsed: DashboardKpiDisplay,
    jobsCompleted: DashboardKpiDisplay,
    storage: DashboardKpiDisplay,
    aiQuota: DashboardKpiDisplay,
    columns: Int,
    modifier: Modifier = Modifier
) {
    val spacing = HariMuThemeTokens.spacing
    val items = listOf(toolsUsed, jobsCompleted, storage, aiQuota)
    Column(
        modifier = modifier.testTag("home_kpi_grid"),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        items.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                row.forEach { item ->
                    KpiCard(
                        label = item.label,
                        value = if (item.countUpTarget != null) {
                            rememberCountUp(item.countUpTarget).toString()
                        } else {
                            item.value
                        },
                        delta = item.delta,
                        deltaTone = item.deltaTone,
                        sparklineValues = item.sparkline,
                        sparklineColor = item.sparklineColor,
                        modifier = Modifier.weight(1f),
                        testTag = item.testTag
                    )
                }
                repeat(columns - row.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * Chip satu baris untuk job yang berjalan — SATU-SATUNYA jejak job di Home.
 * Progress per job TIDAK ditampilkan di sini (wilayah Fase 3 / Ruang Job).
 */
@Composable
fun RunningJobsChip(activeCount: Int, attentionCount: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val spacing = HariMuThemeTokens.spacing
    val semantic = HariMuThemeTokens.semantic
    val isAttentionOnly = activeCount == 0 && attentionCount > 0
    val text = if (isAttentionOnly) {
        stringResource(R.string.dashboard_attention_jobs, attentionCount)
    } else {
        stringResource(R.string.dashboard_running_jobs, activeCount)
    }
    val containerColor = if (isAttentionOnly) {
        semantic.warningContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val contentColor = if (isAttentionOnly) {
        semantic.onWarningContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    // Klik dipasang pada Surface yang sama dengan testTag, supaya node
    // "home_running_jobs_chip" sendiri memiliki aksi OnClick (dulu klik ada
    // pada Row di dalam Surface sehingga node bertag tidak bisa diklik —
    // JobCenterAndMigrationTest membuktikannya).
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_running_jobs_chip"),
        shape = RoundedCornerShape(spacing.md),
        color = containerColor,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = spacing.md, vertical = spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.WorkHistory,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(spacing.sm))
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                color = contentColor,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.home_job_banner_cta),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/**
 * Kartu tool favorit — dipindah dari HomeScreen (dulu kartu inline LazyRow) agar
 * dipakai ulang oleh grid Akses Cepat. Lebar mengikuti pemanggil (weight di grid).
 */
@Composable
fun FavoriteToolCard(
    tool: Tool,
    isEnglish: Boolean,
    onOpenTool: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = HariMuThemeTokens.spacing
    val semantic = HariMuThemeTokens.semantic
    val accent = tool.group.accentColor()
    Card(
        modifier = modifier
            .testTag("home_fav_card_${tool.id}")
            .clip(HariMuThemeTokens.shapes.card)
            .clickable(role = Role.Button) { onOpenTool() },
        shape = HariMuThemeTokens.shapes.card,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            HariMuThemeTokens.borders.hairline,
            accent.copy(alpha = 0.42f)
        )
    ) {
        Column(
            modifier = Modifier.padding(
                start = spacing.sm,
                top = spacing.xs,
                end = spacing.xxs,
                bottom = spacing.sm
            ),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToolIdBadge(id = tool.id, accent = accent)
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .semantics { selected = true }
                        .testTag("home_fav_toggle_${tool.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = stringResource(
                            R.string.cd_remove_favorite,
                            tool.title(isEnglish)
                        ),
                        tint = semantic.favoriteAccent,
                        modifier = Modifier.size(HariMuThemeTokens.icons.md)
                    )
                }
            }
            Text(
                text = tool.title(isEnglish),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = spacing.xs)
            )
            Text(
                text = stringResource(tool.group.titleRes),
                style = MaterialTheme.typography.bodySmall,
                color = semantic.contrastSafeAccent(accent),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = spacing.xs)
            )
        }
    }
}

/**
 * Akses Cepat — grid tool favorit.
 * 2 kolom di HP (tile cukup lebar untuk ikon + judul + toggle favorit ≥ 48 dp),
 * 4 kolom di tablet. [FavoriteToolCard] sama seperti kartu favorit lama, supaya
 * testTag lama tetap berfungsi.
 */
@Composable
fun QuickAccessGrid(
    favoriteTools: List<Tool>,
    isEnglish: Boolean,
    isLoading: Boolean,
    onOpenTool: (Tool) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenFavorites: () -> Unit,
    columns: Int,
    modifier: Modifier = Modifier
) {
    val spacing = HariMuThemeTokens.spacing
    Column(modifier = modifier.testTag("home_favorites_section")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.favorites_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            if (favoriteTools.isNotEmpty()) {
                TextButton(
                    onClick = onOpenFavorites,
                    modifier = Modifier.testTag("home_favorites_see_all")
                ) {
                    Text(stringResource(R.string.home_see_all_count, favoriteTools.size))
                }
            }
        }
        when {
            isLoading && favoriteTools.isEmpty() -> {
                DashboardInlineStatusRow(
                    text = stringResource(R.string.home_loading_workspace),
                    testTag = "home_favorites_loading"
                )
            }
            favoriteTools.isEmpty() -> {
                DashboardInlineStatusRow(
                    text = stringResource(R.string.home_favorites_empty_inline),
                    testTag = "home_favorites_empty"
                )
            }
            else -> {
                val shown = favoriteTools.take(columns * 2)
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    shown.chunked(columns).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            row.forEach { tool ->
                                FavoriteToolCard(
                                    tool = tool,
                                    isEnglish = isEnglish,
                                    onOpenTool = { onOpenTool(tool) },
                                    onToggleFavorite = { onToggleFavorite(tool.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - row.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Aktivitas Terbaru — 5 riwayat terakhir (dari [RecentActivityItem]).
 * Tiap baris: ikon grup, judul tool, ringkasan mono (jam · nama berkas · ukuran),
 * aksi Buka + Bagikan (Bagikan hanya bila berkas keluaran masih ada).
 */
@Composable
fun RecentActivityList(
    items: List<RecentActivityItem>,
    isLoading: Boolean,
    onOpenItem: (RecentActivityItem) -> Unit,
    onShareItem: (RecentActivityItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = HariMuThemeTokens.spacing
    Column(modifier = modifier.testTag("home_activity_section")) {
        Text(
            text = stringResource(R.string.dashboard_activity_title),
            style = MaterialTheme.typography.titleLarge
        )
        when {
            isLoading && items.isEmpty() -> {
                DashboardInlineStatusRow(
                    text = stringResource(R.string.home_loading_workspace),
                    testTag = "home_activity_loading"
                )
            }
            items.isEmpty() -> {
                DashboardInlineStatusRow(
                    text = stringResource(R.string.dashboard_activity_empty),
                    testTag = "home_activity_empty"
                )
            }
            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    items.forEach { item ->
                        RecentActivityRow(
                            item = item,
                            onOpen = { onOpenItem(item) },
                            onShare = { onShareItem(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentActivityRow(
    item: RecentActivityItem,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = HariMuThemeTokens.spacing
    val history = item.history
    val group = ToolGroup.entries.firstOrNull { it.name == history.groupName }
    val groupIcon = group?.icon() ?: Icons.Filled.WorkHistory
    val groupColor = group?.accentColor() ?: HariMuColors.ElectricOrange
    val timeText = remember(history.createdAt) {
        java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date(history.createdAt))
    }
    val sizeText = remember(history.fileSizeBytes) {
        com.harimu.app.core.files.FileStorageManager.companionFormatBytes(history.fileSizeBytes)
    }
    val subtitle = buildString {
        append(timeText)
        if (history.outputName.isNotBlank()) {
            append(" · ")
            append(history.outputName)
        }
        if (history.fileSizeBytes > 0) {
            append(" · ")
            append(sizeText)
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_activity_item_${history.id}")
            .padding(vertical = spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(
                    color = groupColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(spacing.sm)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = groupIcon,
                contentDescription = null,
                tint = groupColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(spacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = history.toolTitle,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = onOpen,
            modifier = Modifier.testTag("home_activity_open_${history.id}")
        ) {
            Icon(
                imageVector = Icons.Filled.OpenInNew,
                contentDescription = stringResource(R.string.action_open)
            )
        }
        if (item.hasOutputFile) {
            IconButton(
                onClick = onShare,
                modifier = Modifier.testTag("home_activity_share_${history.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = stringResource(R.string.action_share)
                )
            }
        }
    }
}

/** Baris status sebaris (loading/kosong) untuk seksi dashboard. */
@Composable
fun DashboardInlineStatusRow(text: String, testTag: String, modifier: Modifier = Modifier) {
    val spacing = HariMuThemeTokens.spacing
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
            .padding(vertical = spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
