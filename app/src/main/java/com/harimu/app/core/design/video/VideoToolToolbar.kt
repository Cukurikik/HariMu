package com.harimu.app.core.design.video

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.harimu.app.R
import com.harimu.app.core.data.EditorClipSpec
import com.harimu.app.core.design.HariMuColors
import com.harimu.app.core.design.HariMuThemeTokens

/**
 * Toolbar CapCut Mobile Studio (Fase 4): baris ikon bulat + label kecil
 * yang bisa di-scroll horizontal, di bawah preview dan di atas timeline.
 *
 * Setiap tombol adalah PINTASAN ke aksi yang sudah ada — tidak ada operasi
 * edit baru. Pemetaan ditulis sebagai data murni ([buildVideoToolbarItems])
 * agar dapat diuji tanpa Compose; composable hanya me-render dan
 * meneruskan target yang dipilih ke pemanggil.
 *
 * Pemetaan (rencana §3.4 (a) — tombol tanpa aksi nyata TIDAK dibuat):
 * - Potong → fokus seksi Trim di [ClipInspector] (navigasi, bukan edit).
 * - Teks → VID-15 Teks Overlay (parameter rentang trim klip aktif).
 * - Stiker → VID-17 Overlay Gambar (parameter rentang trim klip aktif).
 * - Efek → VID-28 Green Screen (tanpa parameter).
 * - Audio → VID-16 Tambah Audio (tanpa parameter).
 * - Filter → VID-26 Color Grading (preset "Manual").
 *
 * TIDAK ada chip template: tidak ada template/preset video yang benar-benar
 * ada di kode (hanya preset resolusi ekspor + "Manual" di atas) — chip mati
 * dilarang rencana §2.4.
 */
enum class VideoToolbarActionId {
    Trim,
    Text,
    Sticker,
    Effects,
    Audio,
    Filter
}

sealed interface VideoToolbarTarget {
    /** Fokus (scroll + sorot) satu seksi di [ClipInspector]. */
    data class FocusSection(val section: InspectorSection) : VideoToolbarTarget

    /** Buka tool video lewat `onOpenInTool` dengan parameter yang sama dengan tombol "Open in Tool" di inspector. */
    data class OpenTool(val toolId: String, val params: Map<String, Any>) : VideoToolbarTarget
}

data class VideoToolbarItem(val id: VideoToolbarActionId, val target: VideoToolbarTarget)

/**
 * Membangun 6 butir toolbar dari klip aktif. Rumus parameter trim
 * disalin persis dari `ClipInspector` (VID-15/VID-17): `endSec = 0f`
 * bila trim akhir mencapai akhir klip.
 */
fun buildVideoToolbarItems(clip: EditorClipSpec): List<VideoToolbarItem> {
    val trimRange = mapOf(
        "startSec" to (clip.trimStartMs / 1000f),
        "endSec" to if (clip.trimEndMs >= clip.durationMs) 0f else (clip.trimEndMs / 1000f)
    )
    return listOf(
        VideoToolbarItem(
            VideoToolbarActionId.Trim,
            VideoToolbarTarget.FocusSection(InspectorSection.Trim)
        ),
        VideoToolbarItem(
            VideoToolbarActionId.Text,
            VideoToolbarTarget.OpenTool("VID-15", trimRange)
        ),
        VideoToolbarItem(
            VideoToolbarActionId.Sticker,
            VideoToolbarTarget.OpenTool("VID-17", trimRange)
        ),
        VideoToolbarItem(
            VideoToolbarActionId.Effects,
            VideoToolbarTarget.OpenTool("VID-28", emptyMap())
        ),
        VideoToolbarItem(
            VideoToolbarActionId.Audio,
            VideoToolbarTarget.OpenTool("VID-16", emptyMap())
        ),
        VideoToolbarItem(
            VideoToolbarActionId.Filter,
            VideoToolbarTarget.OpenTool("VID-26", mapOf("preset" to "Manual"))
        )
    )
}

private fun VideoToolbarActionId.icon(): ImageVector = when (this) {
    VideoToolbarActionId.Trim -> Icons.Filled.ContentCut
    VideoToolbarActionId.Text -> Icons.Filled.TextFields
    VideoToolbarActionId.Sticker -> Icons.Filled.Image
    VideoToolbarActionId.Effects -> Icons.Filled.AutoFixHigh
    VideoToolbarActionId.Audio -> Icons.Filled.MusicNote
    VideoToolbarActionId.Filter -> Icons.Filled.Palette
}

private fun VideoToolbarActionId.labelRes(): Int = when (this) {
    VideoToolbarActionId.Trim -> R.string.video_toolbar_trim
    VideoToolbarActionId.Text -> R.string.video_toolbar_text
    VideoToolbarActionId.Sticker -> R.string.video_toolbar_sticker
    VideoToolbarActionId.Effects -> R.string.video_toolbar_effects
    VideoToolbarActionId.Audio -> R.string.video_toolbar_audio
    VideoToolbarActionId.Filter -> R.string.video_toolbar_filter
}

@Composable
fun VideoToolToolbar(
    modifier: Modifier = Modifier,
    items: List<VideoToolbarItem>,
    focusedSection: InspectorSection? = null,
    onTargetSelected: (VideoToolbarTarget) -> Unit
) {
    val safePurple = HariMuThemeTokens.semantic.contrastSafeAccent(HariMuColors.CapCutPurple)
    LazyRow(
        modifier = modifier.testTag("video_tool_toolbar"),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
    ) {
        items(items, key = { it.id }, contentType = { it.id }) { item ->
            val isFocused =
                (item.target as? VideoToolbarTarget.FocusSection)?.section == focusedSection
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    onClick = { onTargetSelected(item.target) },
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("video_toolbar_${item.id.name.lowercase()}"),
                    shape = CircleShape,
                    color = if (isFocused) {
                        HariMuColors.CapCutPurple.copy(alpha = 0.2f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isFocused) {
                            HariMuColors.CapCutPurple
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        }
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = item.id.icon(),
                            contentDescription = null,
                            tint = safePurple,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(item.id.labelRes()),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isFocused) safePurple else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
