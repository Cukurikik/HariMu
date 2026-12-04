@file:androidx.annotation.OptIn(UnstableApi::class)

package com.harimu.app.feature.studios

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import com.harimu.app.AppContainer
import com.harimu.app.R
import com.harimu.app.core.design.HariMuColors
import com.harimu.app.core.design.HariMuThemeTokens
import com.harimu.app.core.design.video.ToolCategorySection
import com.harimu.app.core.design.video.ToolLauncherVariant
import com.harimu.app.core.design.video.ToolSearchBar
import com.harimu.app.core.toolapi.Tool
import com.harimu.app.core.toolapi.ToolGroup
import com.harimu.app.core.toolapi.ToolRegistry
import com.harimu.app.feature.toolscreen.ToolScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoForgeScreen(
    container: AppContainer,
    isEnglish: Boolean,
    onOpenTool: ((Tool) -> Unit)? = null,
    onBack: () -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedToolId by rememberSaveable { mutableStateOf<String?>(null) }

    val allVideoTools = remember { ToolRegistry.byGroup(ToolGroup.VIDEO) }
    val filteredTools = remember(searchQuery, allVideoTools, isEnglish) {
        if (searchQuery.isBlank()) {
            allVideoTools
        } else {
            allVideoTools.filter { tool ->
                tool.title(isEnglish).lowercase().contains(searchQuery.lowercase()) ||
                    tool.description(isEnglish).lowercase().contains(searchQuery.lowercase()) ||
                    tool.id.lowercase().contains(searchQuery.lowercase())
            }
        }
    }

    // Group tools by category
    val categorizedTools = remember(filteredTools) {
        val categories = mutableMapOf<String, MutableList<Tool>>()
        filteredTools.forEach { tool ->
            val category = getToolCategory(tool.id)
            categories.getOrPut(category) { mutableListOf() }.add(tool)
        }
        categories.toMap()
    }

    // Standalone fallback when launched outside NavHost
    if (selectedToolId != null) {
        BackHandler { selectedToolId = null }
        val tool = allVideoTools.find { it.id == selectedToolId }
        tool?.let {
            ToolScreen(
                toolId = it.id,
                container = container,
                isEnglish = isEnglish,
                isFavorite = false,
                onToggleFavorite = {},
                onBack = { selectedToolId = null },
                onOpenPdfStudio = { _, _ -> },
                onOpenUniversalConverter = {},
                onOpenJobCenter = {},
                onOpenSettings = {}
            )
            return@VideoForgeScreen
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.video_forge_title),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        // Judul layar adalah heading agar TalkBack bisa melompat ke sana.
                        modifier = Modifier.semantics { heading() }
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .testTag("video_forge_back_button")
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = HariMuThemeTokens.layout.catalogMaxWidth)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Search bar
                ToolSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = stringResource(R.string.video_forge_search_hint)
                )

                // Header bahasa video (Fase 4): jumlah tool nyata dari
                // ToolRegistry — bukan angka tetap. Disembunyikan saat
                // mencari agar tidak duplikat dengan hitungan hasil.
                if (searchQuery.isBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MovieCreation,
                            contentDescription = null,
                            tint = HariMuThemeTokens.semantic.contrastSafeAccent(HariMuColors.CapCutPurple),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.tool_count_badge, allVideoTools.size),
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = HariMuThemeTokens.semantic.contrastSafeAccent(HariMuColors.CapCutPurple)
                            )
                        )
                    }
                }

                // Tool count indicator
                if (searchQuery.isNotBlank()) {
                    Text(
                        text = stringResource(R.string.video_forge_results_count, filteredTools.size),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }

                // Categories
                if (categorizedTools.isEmpty()) {
                    // Empty search results
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.3f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = stringResource(R.string.video_forge_empty_title),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                            Text(
                                text = stringResource(R.string.video_forge_empty_desc),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            )
                        }
                    }
                } else {
                    // Category order
                    val categoryOrder = listOf(
                        "Core Editing" to Icons.Filled.ContentCut,
                        "Audio" to Icons.Filled.MusicNote,
                        "Transform & Convert" to Icons.Filled.Transform,
                        "Overlays & Effects" to Icons.Filled.AutoFixHigh,
                        "Creative" to Icons.Filled.Palette,
                        "Other" to Icons.Filled.AutoAwesome
                    )

                    categoryOrder.forEach { (categoryName, categoryIcon) ->
                        categorizedTools[categoryName]?.let { tools ->
                            ToolCategorySection(
                                categoryTitle = stringResource(categoryName.toStringResource()),
                                categoryIcon = categoryIcon,
                                tools = tools,
                                isEnglish = isEnglish,
                                onToolClick = { tool ->
                                    if (onOpenTool != null) onOpenTool(tool) else selectedToolId = tool.id
                                },
                                variant = ToolLauncherVariant.Standard,
                                initiallyExpanded = true
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun getToolCategory(toolId: String): String = when (toolId) {
    "VID-01", "VID-02", "VID-03", "VID-04", "VID-05", "VID-09", "VID-10" -> "Core Editing"
    "VID-08", "VID-12", "VID-13", "VID-16", "VID-24" -> "Audio"
    "VID-07", "VID-18", "VID-19", "VID-20", "VID-21", "VID-22" -> "Transform & Convert"
    "VID-11", "VID-14", "VID-15", "VID-17", "VID-23", "VID-25", "VID-26" -> "Overlays & Effects"
    "VID-06", "VID-27", "VID-28", "VID-29", "VID-30" -> "Creative"
    else -> "Other"
}

private fun String.toStringResource(): Int = when (this) {
    "Core Editing" -> R.string.video_forge_category_core
    "Audio" -> R.string.video_forge_category_audio
    "Transform & Convert" -> R.string.video_forge_category_transform
    "Overlays & Effects" -> R.string.video_forge_category_effects
    "Creative" -> R.string.video_forge_category_creative
    else -> R.string.video_forge_category_other
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoForgeScreenPreview(container: AppContainer, isEnglish: Boolean) {
    VideoForgeScreen(
        container = container,
        isEnglish = isEnglish,
        onBack = {}
    )
}
