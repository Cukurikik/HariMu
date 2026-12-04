package com.harimu.app.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.harimu.app.R
import com.harimu.app.core.data.HistoryEntity
import com.harimu.app.core.design.EmptyState
import com.harimu.app.core.design.GatewayOnboardingCard
import com.harimu.app.core.design.HariMuColors
import com.harimu.app.core.design.HariMuSearchBar
import com.harimu.app.core.design.HariMuTextAction
import com.harimu.app.core.design.HariMuThemeTokens
import com.harimu.app.core.design.MonoTextStyle
import com.harimu.app.core.design.StatusTone
import com.harimu.app.core.design.SystemStatusItem
import com.harimu.app.core.design.SystemStatusStrip
import com.harimu.app.core.design.ThemeMode
import com.harimu.app.core.design.ToolIdBadge
import com.harimu.app.core.design.ToolRowCard
import com.harimu.app.core.design.accentColor
import com.harimu.app.core.design.home.DashboardKpiDisplay
import com.harimu.app.core.design.home.DashboardKpiGrid
import com.harimu.app.core.design.home.QuickAccessGrid
import com.harimu.app.core.design.home.RecentActivityList
import com.harimu.app.core.design.home.RunningJobsChip
import com.harimu.app.core.design.home.dashboardEntranceModifier
import com.harimu.app.core.design.icon
import com.harimu.app.core.design.utilities.UtilityBadgePill
import com.harimu.app.core.files.FileStorageManager
import com.harimu.app.core.toolapi.Tool
import com.harimu.app.core.toolapi.ToolGroup
import com.harimu.app.core.toolapi.ToolRegistry
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Home — Pusat Kendali (Fase 2 UI/UX, v8 "Dashboard").
 *
 * Urutan seksi (DESIGN-SYSTEM §7.2): sapaan + tanggal → pencarian → strip
 * status sistem → chip job berjalan → grid KPI → Akses Cepat → Aktivitas
 * Terbaru → Baru → onboarding gateway → kartu grup.
 *
 * Patokan pemilik: HOME itu DASHBOARD. Job yang berjalan hanya muncul sebagai
 * satu chip status yang menaut ke Jobs — progress per job TIDAK ditampilkan
 * di sini (wilayah Fase 3 / Ruang Job). Semua angka KPI berasal dari
 * [HomeViewModel] (sumber data nyata); tidak ada angka simulasi.
 */
@Composable
fun HomeScreen(
    isEnglish: Boolean,
    favoriteIds: Set<String>,
    viewModel: HomeViewModel,
    themeMode: ThemeMode,
    onOpenTool: (Tool) -> Unit,
    onOpenGroup: (ToolGroup) -> Unit,
    onToggleFavorite: (String) -> Unit,
    activeJobCount: Int = 0,
    attentionJobCount: Int = 0,
    onOpenJobCenter: () -> Unit = {},
    isLoadingWorkspace: Boolean = false,
    onOpenCatalog: () -> Unit = {},
    onOpenFavorites: () -> Unit = {},
    onSearchInCatalog: (String) -> Unit = {},
    /** URL gateway (kosong = belum diatur) — kartu onboarding G-05 hanya tampil bila kosong. */
    gatewayUrl: String = "",
    onOpenSettings: (() -> Unit)? = null,
    onOpenHistoryItem: (HistoryEntity) -> Unit = {},
    onShareHistoryItem: (HistoryEntity) -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    LaunchedEffect(gatewayUrl) { viewModel.updateGatewayUrl(gatewayUrl) }

    val spacing = HariMuThemeTokens.spacing
    val fontScale = LocalDensity.current.fontScale
    val listState = rememberLazyListState()
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var sectionsVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { sectionsVisible = true }

    val searchResults = remember(searchQuery, isEnglish) {
        if (searchQuery.isBlank()) emptyList() else ToolRegistry.search(searchQuery, isEnglish)
    }
    val favoriteTools = remember(favoriteIds) {
        favoriteIds
            .mapNotNull { id -> ToolRegistry.findById(id)?.takeUnless { it.id.startsWith("DEV-") } }
    }
    // Tool baru Gelombang 1 (Fase 7B, G-02): tampil di bagian "Baru" sampai
    // 2 rilis setelahnya (versi saat ini 1.0.0 → hapus daftar ini di 1.2.0).
    val newTools = remember {
        NEW_TOOL_IDS.mapNotNull { id -> ToolRegistry.findById(id) }
    }

    // Sapaan + tanggal — dibekukan saat layar pertama dibuat, diperbarui saat kembali.
    val now = remember { LocalDateTime.now() }
    val greetingRes = when (now.hour) {
        in 5..10 -> R.string.dashboard_greeting_morning
        in 11..14 -> R.string.dashboard_greeting_afternoon
        in 15..18 -> R.string.dashboard_greeting_evening
        else -> R.string.dashboard_greeting_night
    }
    val dateText = remember(isEnglish) {
        now.format(
            DateTimeFormatter.ofPattern(
                "EEEE, d MMM yyyy",
                if (isEnglish) Locale.ENGLISH else Locale.forLanguageTag("id")
            )
        )
    }

    val stripItems = listOfNotNull(
        SystemStatusItem(
            label = stringResource(R.string.dashboard_status_gateway),
            value = when {
                !state.gatewayConfigured -> stringResource(R.string.dashboard_status_gateway_not_configured)
                state.gatewayLive == true -> stringResource(R.string.dashboard_status_gateway_live)
                state.gatewayLive == false -> stringResource(R.string.dashboard_status_gateway_unreachable)
                else -> stringResource(R.string.dashboard_status_gateway_loading)
            },
            tone = when {
                !state.gatewayConfigured -> StatusTone.WARNING
                state.gatewayLive == true -> StatusTone.SUCCESS
                state.gatewayLive == false -> StatusTone.ERROR
                else -> StatusTone.INFO
            }
        ),
        state.storageUsedBytes?.let { used ->
            SystemStatusItem(
                label = stringResource(R.string.dashboard_status_storage),
                value = FileStorageManager.companionFormatBytes(used),
                tone = StatusTone.INFO
            )
        },
        SystemStatusItem(
            label = stringResource(R.string.dashboard_status_theme),
            value = stringResource(themeMode.labelRes),
            tone = StatusTone.INFO
        )
    )

    val toolsDisplay = DashboardKpiDisplay(
        label = stringResource(R.string.dashboard_kpi_tools_week),
        value = state.toolsUsed?.value?.toString() ?: "—",
        countUpTarget = state.toolsUsed?.value,
        delta = state.toolsUsed?.delta?.let { delta ->
            when {
                delta > 0 -> stringResource(R.string.dashboard_kpi_tools_week_delta, delta)
                delta < 0 -> stringResource(R.string.dashboard_kpi_tools_week_delta_down, delta)
                else -> stringResource(R.string.dashboard_kpi_tools_week_delta_same)
            }
        },
        deltaTone = state.toolsUsed?.delta?.let { delta ->
            when {
                delta > 0 -> StatusTone.SUCCESS
                delta < 0 -> StatusTone.WARNING
                else -> null
            }
        },
        sparkline = state.toolsUsed?.sparkline?.takeIf { it.size >= 2 },
        sparklineColor = HariMuColors.TealEmerald,
        testTag = "home_kpi_tools_week"
    )
    val jobsDisplay = DashboardKpiDisplay(
        label = stringResource(R.string.dashboard_kpi_jobs_done),
        value = state.jobsCompleted?.value?.toString() ?: "—",
        countUpTarget = state.jobsCompleted?.value,
        delta = state.jobsCompletedThisWeek?.takeIf { it > 0 }?.let {
            stringResource(R.string.dashboard_kpi_jobs_done_delta, it)
        },
        deltaTone = if ((state.jobsCompletedThisWeek ?: 0) > 0) StatusTone.SUCCESS else null,
        sparkline = state.jobsCompleted?.sparkline?.takeIf { it.size >= 2 },
        sparklineColor = HariMuColors.GroupVideo,
        testTag = "home_kpi_jobs_done"
    )
    val storageDisplay = DashboardKpiDisplay(
        label = stringResource(R.string.dashboard_kpi_storage),
        value = state.storageUsedBytes?.let { FileStorageManager.companionFormatBytes(it) } ?: "—",
        delta = state.storageFreeBytes?.let {
            stringResource(
                R.string.dashboard_kpi_storage_free,
                FileStorageManager.companionFormatBytes(it)
            )
        },
        deltaTone = null,
        sparkline = null,
        sparklineColor = HariMuColors.ElectricOrange,
        testTag = "home_kpi_storage"
    )
    val quotaDisplay = when (val quota = state.aiQuota) {
        is AiQuotaUi.Available -> DashboardKpiDisplay(
            label = stringResource(R.string.dashboard_kpi_ai_quota),
            value = if (quota.limit > 0) "${quota.used * 100 / quota.limit}%" else "—",
            delta = "${quota.used} / ${quota.limit}",
            deltaTone = null,
            sparkline = null,
            sparklineColor = HariMuColors.GroupNusantara,
            testTag = "home_kpi_ai_quota"
        )
        AiQuotaUi.NotConfigured -> DashboardKpiDisplay(
            label = stringResource(R.string.dashboard_kpi_ai_quota),
            value = "—",
            delta = stringResource(R.string.dashboard_kpi_ai_quota_not_configured),
            deltaTone = StatusTone.WARNING,
            sparkline = null,
            sparklineColor = HariMuColors.GroupNusantara,
            testTag = "home_kpi_ai_quota"
        )
        AiQuotaUi.Unreachable -> DashboardKpiDisplay(
            label = stringResource(R.string.dashboard_kpi_ai_quota),
            value = "—",
            delta = stringResource(R.string.dashboard_kpi_ai_quota_unreachable),
            deltaTone = StatusTone.ERROR,
            sparkline = null,
            sparklineColor = HariMuColors.GroupNusantara,
            testTag = "home_kpi_ai_quota"
        )
        AiQuotaUi.Loading -> DashboardKpiDisplay(
            label = stringResource(R.string.dashboard_kpi_ai_quota),
            value = "—",
            delta = null,
            deltaTone = null,
            sparkline = null,
            sparklineColor = HariMuColors.GroupNusantara,
            testTag = "home_kpi_ai_quota"
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val columns = when {
            maxWidth >= 840.dp -> 3
            maxWidth >= 320.dp && fontScale < 1.5f -> 2
            else -> 1
        }
        val kpiColumns = if (maxWidth >= 840.dp) 4 else 2

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = HariMuThemeTokens.layout.dashboardMaxWidth),
            contentPadding = PaddingValues(horizontal = spacing.md, vertical = spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item(key = "home_discovery_header") {
                HomeDiscoveryHeader(
                    greeting = stringResource(greetingRes),
                    dateText = dateText,
                    onOpenCatalog = onOpenCatalog
                )
            }

            item(key = "home_search_bar") {
                HariMuSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    inputTestTag = "home_search_input",
                    clearTestTag = "home_search_clear",
                    onSearch = {
                        if (searchQuery.isNotBlank()) onSearchInCatalog(searchQuery)
                    }
                )
            }

            if (searchQuery.isNotBlank()) {
                item(key = "home_search_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.search_results_count, searchResults.size),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        if (searchResults.isNotEmpty()) {
                            HariMuTextAction(
                                text = stringResource(R.string.home_open_in_catalog),
                                onClick = { onSearchInCatalog(searchQuery) },
                                modifier = Modifier.testTag("home_search_in_catalog_button")
                            )
                        }
                    }
                }
                if (searchResults.isEmpty()) {
                    item(key = "home_search_empty") {
                        EmptyState(
                            icon = Icons.Filled.SearchOff,
                            title = stringResource(R.string.catalog_empty_title),
                            subtitle = stringResource(R.string.catalog_empty_desc),
                            actionLabel = stringResource(R.string.action_clear_search),
                            onAction = { searchQuery = "" },
                            actionTestTag = "home_clear_search_button"
                        )
                    }
                } else {
                    items(searchResults, key = { it.id }, contentType = { "tool" }) { tool ->
                        ToolRowCard(
                            tool = tool,
                            isEnglish = isEnglish,
                            isFavorite = tool.id in favoriteIds,
                            onClick = { onOpenTool(tool) },
                            onToggleFavorite = { onToggleFavorite(tool.id) },
                            showGroupBadge = true,
                            isNew = tool.id in NEW_TOOL_IDS
                        )
                    }
                }
            } else {
                item(key = "home_status_strip") {
                    SystemStatusStrip(
                        items = stripItems,
                        modifier = dashboardEntranceModifier(0, sectionsVisible),
                        testTag = "home_status_strip"
                    )
                }

                if (activeJobCount > 0 || attentionJobCount > 0) {
                    item(key = "home_running_jobs_chip") {
                        RunningJobsChip(
                            activeCount = activeJobCount,
                            attentionCount = attentionJobCount,
                            onClick = onOpenJobCenter,
                            modifier = dashboardEntranceModifier(1, sectionsVisible)
                        )
                    }
                }

                item(key = "home_kpi_grid") {
                    DashboardKpiGrid(
                        toolsUsed = toolsDisplay,
                        jobsCompleted = jobsDisplay,
                        storage = storageDisplay,
                        aiQuota = quotaDisplay,
                        columns = kpiColumns,
                        modifier = dashboardEntranceModifier(2, sectionsVisible)
                    )
                }

                item(key = "home_favorites_section") {
                    QuickAccessGrid(
                        favoriteTools = favoriteTools,
                        isEnglish = isEnglish,
                        isLoading = isLoadingWorkspace,
                        onOpenTool = onOpenTool,
                        onToggleFavorite = onToggleFavorite,
                        onOpenFavorites = onOpenFavorites,
                        columns = kpiColumns,
                        modifier = dashboardEntranceModifier(3, sectionsVisible)
                    )
                }

                item(key = "home_activity_section") {
                    RecentActivityList(
                        items = state.recentActivity,
                        isLoading = state.isLoading,
                        onOpenItem = { item -> onOpenHistoryItem(item.history) },
                        onShareItem = { item -> onShareHistoryItem(item.history) },
                        modifier = dashboardEntranceModifier(4, sectionsVisible)
                    )
                }

                item(key = "home_new_section") {
                    HomeNewToolsSection(
                        isEnglish = isEnglish,
                        newTools = newTools,
                        onOpenTool = onOpenTool
                    )
                }

                // G-05: onboarding gateway — hanya bila gateway belum diatur.
                if (gatewayUrl.isBlank()) {
                    item(key = "home_gateway_onboarding") {
                        GatewayOnboardingCard(
                            gatewayUrl = gatewayUrl,
                            isEnglish = isEnglish,
                            onOpenSettings = onOpenSettings
                        )
                    }
                }

                item(key = "home_groups_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.groups_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                        HariMuTextAction(
                            text = stringResource(R.string.catalog_all_count, ToolRegistry.allTools.size),
                            onClick = onOpenCatalog,
                            modifier = Modifier.testTag("home_groups_see_all_button")
                        )
                    }
                }

                val rows = ToolGroup.entries.chunked(columns)
                items(rows, key = { row ->
                    row.joinToString("_") { it.name }
                }, contentType = { "group_row" }) { rowGroups ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        rowGroups.forEach { group ->
                            GroupGridCard(
                                group = group,
                                count = ToolRegistry.countByGroup(group),
                                isEnglish = isEnglish,
                                onClick = { onOpenGroup(group) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(columns - rowGroups.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeDiscoveryHeader(greeting: String, dateText: String, onOpenCatalog: () -> Unit) {
    val spacing = HariMuThemeTokens.spacing
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_discovery_header"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = greeting,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                // Judul utama dashboard adalah heading agar TalkBack bisa melompat ke sana.
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = dateText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(spacing.sm))
        OutlinedButton(
            onClick = onOpenCatalog,
            shape = HariMuThemeTokens.shapes.control,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = HariMuThemeTokens.controls.buttonMinHeight)
                .testTag("home_open_catalog_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Apps,
                contentDescription = null,
                modifier = Modifier.size(HariMuThemeTokens.icons.sm)
            )
            Spacer(modifier = Modifier.width(spacing.xxs))
            Text(
                text = stringResource(R.string.home_open_catalog),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeNewToolsSection(isEnglish: Boolean, newTools: List<Tool>, onOpenTool: (Tool) -> Unit) {
    if (newTools.isEmpty()) return
    val spacing = HariMuThemeTokens.spacing

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_new_section"),
        verticalArrangement = Arrangement.spacedBy(spacing.xs)
    ) {
        Text(
            text = stringResource(R.string.home_new_title),
            style = MaterialTheme.typography.titleLarge
        )
        LazyRow(
            modifier = Modifier.testTag("home_new_list"),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            items(newTools, key = { it.id }, contentType = { "tool" }) { tool ->
                val accent = tool.group.accentColor()
                Card(
                    modifier = Modifier
                        .width(196.dp)
                        .testTag("home_new_card_${tool.id}")
                        .clip(HariMuThemeTokens.shapes.card)
                        .clickable(role = Role.Button) { onOpenTool(tool) },
                    shape = HariMuThemeTokens.shapes.card,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        HariMuThemeTokens.borders.hairline,
                        MaterialTheme.colorScheme.outline.copy(alpha = HariMuThemeTokens.layout.cardBorderAlpha)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ToolIdBadge(id = tool.id, accent = accent)
                            UtilityBadgePill(
                                text = stringResource(R.string.home_new_badge),
                                accent = accent
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tool.title(isEnglish),
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = tool.description(isEnglish),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/** ID tool baru yang ditampilkan di bagian "Baru" (G-02) — hapus di rilis 1.2.0. */
private val NEW_TOOL_IDS = listOf(
    "CORE-17", "CORE-18", "CORE-19", "CORE-20", "CORE-21", "NUS-13",
    "CORE-22", "CORE-23", "CORE-24"
)

@Composable
private fun GroupGridCard(
    group: ToolGroup,
    count: Int,
    isEnglish: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = group.accentColor()
    val safeAccent = HariMuThemeTokens.semantic.contrastSafeAccent(accent)
    val spacing = HariMuThemeTokens.spacing
    Card(
        modifier = modifier
            .testTag("group_card_${group.name}")
            .clip(HariMuThemeTokens.shapes.card)
            .clickable(role = Role.Button, onClick = onClick),
        shape = HariMuThemeTokens.shapes.card,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            HariMuThemeTokens.borders.hairline,
            MaterialTheme.colorScheme.outline.copy(alpha = HariMuThemeTokens.layout.cardBorderAlpha)
        )
    ) {
        Column(modifier = Modifier.padding(spacing.sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(HariMuThemeTokens.icons.tile)
                        .clip(HariMuThemeTokens.shapes.iconTile)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(group.icon(), contentDescription = null, tint = safeAccent)
                }
                androidx.compose.material3.Surface(
                    shape = HariMuThemeTokens.shapes.badge,
                    color = accent.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = stringResource(R.string.tool_count_label, count),
                        style = MonoTextStyle.copy(fontWeight = FontWeight.Bold),
                        color = safeAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(spacing.sm))
            Text(
                text = stringResource(group.titleRes),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = group.subtitle(isEnglish),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = stringResource(R.string.cd_open_group),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
