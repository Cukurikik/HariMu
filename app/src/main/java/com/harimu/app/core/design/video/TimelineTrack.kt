package com.harimu.app.core.design.video

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.harimu.app.R
import com.harimu.app.core.data.EditorClipSpec
import com.harimu.app.core.design.HariMuColors
import com.harimu.app.core.design.HariMuThemeTokens
import com.harimu.app.core.design.MonoTextStyle
import com.harimu.app.core.media.VideoEditorMath
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineTrack(
    modifier: Modifier = Modifier,
    clips: List<EditorClipSpec>,
    selectedClipId: String?,
    onClipSelected: (String) -> Unit,
    onClipMoved: ((Int, Int) -> Unit)? = null,
    onClipRemoved: ((String) -> Unit)? = null,
    onClipDuplicated: ((String) -> Unit)? = null,
    zoomLevel: Float = 1.0f,
    onZoomChanged: ((Float) -> Unit)? = null,
    showThumbnails: Boolean = true,
    minClipWidth: Float = 80f,
    maxClipWidth: Float = 300f,
    /** Posisi playhead global timeline (ms) — dari posisi preview klip terpilih; 0 bila belum ada. */
    playheadMs: Long = 0L,
    /** Ketuk ruler timeline → minta preview pindah ke posisi global ini (ms). */
    onSeekToMs: ((Long) -> Unit)? = null
) {
    val totalDurationMs = VideoEditorMath.totalTimelineDurationMs(clips)
    val safePurple = HariMuThemeTokens.semantic.contrastSafeAccent(HariMuColors.CapCutPurple)

    // Lebar item dihitung fungsi murni yang sama dengan rumus playhead —
    // render dan playhead selalu sepakat tentang geometri timeline.
    val clipWidths = remember(clips, selectedClipId, zoomLevel, minClipWidth, maxClipWidth) {
        VideoEditorMath.timelineItemWidthsDp(clips, selectedClipId, zoomLevel, minClipWidth, maxClipWidth)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Zoom control
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.editor_timeline_zoom),
                style = MaterialTheme.typography.labelMedium
            )
            Slider(
                value = zoomLevel.coerceIn(0.25f, 4.0f),
                onValueChange = { onZoomChanged?.invoke(it) },
                valueRange = 0.25f..4.0f,
                steps = 15,
                colors = SliderDefaults.colors(
                    thumbColor = HariMuColors.CapCutPurple,
                    activeTrackColor = HariMuColors.CapCutPurple
                ),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            )
            Text(
                text = String.format(Locale.US, "%.1fx", zoomLevel),
                style = MonoTextStyle.copy(fontSize = 12.sp),
                modifier = Modifier.width(40.dp)
            )
        }

        // Timeline header with total duration
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.editor_timeline_header, clips.size, formatDurationMs(totalDurationMs)),
                style = MaterialTheme.typography.titleSmall
            )
            if (clips.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.editor_clips_count, clips.size),
                    style = MonoTextStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
            }
        }

        if (clips.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MovieCreation,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = stringResource(R.string.editor_timeline_empty_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Text(
                        text = stringResource(R.string.editor_timeline_empty_desc),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Klip + playhead: garis playhead menumpang di atas LazyRow
                // dan mengikuti scroll-nya (offset dibaca di fase layout,
                // bukan komposisi — §0.1 no. 6). Posisi garis dari data
                // nyata: posisi preview klip terpilih → ms global timeline.
                val listState = rememberLazyListState()
                val density = LocalDensity.current
                val playheadXDp = VideoEditorMath.playheadOffsetDp(playheadMs, clips, clipWidths)
                Box(
                    modifier = Modifier.fillMaxWidth().clipToBounds()
                ) {
                    LazyRow(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        userScrollEnabled = true
                    ) {
                        itemsIndexed(clips, key = { _, item ->
                            item.id
                        }, contentType = { _, _ -> "clip" }) { idx, clip ->
                            val isSelected = selectedClipId == clip.id
                            val effectiveMs = VideoEditorMath.effectiveClipDurationMs(clip)
                            val clipWidth = clipWidths[idx]

                            TimelineClipItem(
                                index = idx,
                                clip = clip,
                                clipWidth = clipWidth,
                                effectiveDurationMs = effectiveMs,
                                isSelected = isSelected,
                                onSelect = { onClipSelected(clip.id) },
                                onMoveLeft = { onClipMoved?.invoke(idx, idx - 1) },
                                onMoveRight = { onClipMoved?.invoke(idx, idx + 1) },
                                onDuplicate = { onClipDuplicated?.invoke(clip.id) },
                                onRemove = { onClipRemoved?.invoke(clip.id) },
                                showThumbnail = showThumbnails,
                                canMoveLeft = idx > 0,
                                canMoveRight = idx < clips.size - 1
                            )
                        }
                    }

                    if (playheadXDp != null) {
                        // Jarak yang sudah ter-scroll (dp): lebar item yang
                        // lewat + offset piksel item pertama yang terlihat.
                        // 12 dp = padding horizontal LazyRow; 8 dp = spasi
                        // antar item — sama dengan rumus playheadOffsetDp.
                        val lineXDp: () -> Float = {
                            var scrolled = 0f
                            for (i in 0 until listState.firstVisibleItemIndex.coerceIn(0, clipWidths.size)) {
                                scrolled += clipWidths[i] + 8f
                            }
                            scrolled += listState.firstVisibleItemScrollOffset / density.density
                            12f + playheadXDp - scrolled
                        }
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset((lineXDp() * density.density).roundToInt(), 0)
                                }
                                .fillMaxHeight()
                                .width(2.dp)
                                .background(HariMuColors.CapCutPink)
                                .testTag("timeline_playhead")
                        )
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        ((lineXDp() * density.density) - 20.dp.toPx()).roundToInt(),
                                        0
                                    )
                                }
                                .background(HariMuColors.CapCutPink, RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = formatDurationMs(playheadMs),
                                style = MonoTextStyle.copy(fontSize = 10.sp, color = Color.White)
                            )
                        }
                    }
                }

                TimeRuler(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    totalDurationMs = totalDurationMs,
                    onSeekToMs = onSeekToMs
                )
            }
        }
    }
}

@Composable
private fun TimelineClipItem(
    index: Int,
    clip: EditorClipSpec,
    clipWidth: Float,
    effectiveDurationMs: Long,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onDuplicate: () -> Unit,
    onRemove: () -> Unit,
    showThumbnail: Boolean,
    canMoveLeft: Boolean,
    canMoveRight: Boolean
) {
    val context = LocalContext.current
    val clipUri = remember(clip.uriString) { clip.uriString.toUri() }
    val thumbBitmap by produceState<Bitmap?>(initialValue = null, clip.uriString, showThumbnail) {
        value = if (showThumbnail) {
            withContext(Dispatchers.IO) {
                extractClipThumbnail(context, clipUri, clip.trimStartMs)
            }
        } else {
            null
        }
    }

    DisposableEffect(thumbBitmap) {
        val current = thumbBitmap
        onDispose {
            if (current != null && !current.isRecycled) current.recycle()
        }
    }

    val resolvedWidth = if (isSelected) {
        clipWidth.coerceAtLeast(212f).dp
    } else {
        clipWidth.dp.coerceIn(80.dp, 300.dp)
    }

    Card(
        modifier = Modifier
            .width(resolvedWidth)
            .heightIn(min = 100.dp)
            .clickable(onClick = onSelect),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            if (isSelected) 2.dp else 1.dp,
            if (isSelected) HariMuColors.CapCutPurple else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Top row: index & effective duration
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#${index + 1}",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = HariMuThemeTokens.semantic.contrastSafeAccent(HariMuColors.CapCutPurple)
                    )
                )
                Text(
                    text = formatDurationMs(effectiveDurationMs),
                    style = MonoTextStyle.copy(fontSize = 10.sp)
                )
            }

            // Thumbnail or color bar
            val bmp = thumbBitmap
            if (showThumbnail) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (bmp != null && !bmp.isRecycled) {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            } else {
                                // Fallback jujur bila ekstraksi thumbnail
                                // gagal/lambat: blok warna klip + durasi
                                // nyata — bukan placeholder palsu.
                                HariMuColors.TimelineClipPalette[index % HariMuColors.TimelineClipPalette.size]
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (bmp != null && !bmp.isRecycled) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = formatDurationMs(effectiveDurationMs),
                                style = MonoTextStyle.copy(fontSize = 10.sp, color = Color.White),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    // Handle trim visual di tepi klip terpilih (ala
                    // CapCut). Bukan drag handle: geser trim tetap lewat
                    // RangeSlider inspector — drag di sini bertabrakan
                    // dengan scroll horizontal LazyRow (lihat 04-VIDEO.md).
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .width(4.dp)
                                .fillMaxHeight()
                                .background(HariMuColors.CapCutPink)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .width(4.dp)
                                .fillMaxHeight()
                                .background(HariMuColors.CapCutPink)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(HariMuColors.TimelineClipPalette[index % HariMuColors.TimelineClipPalette.size])
                )
            }

            // Clip name and badges
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = clip.displayName,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.2gx", clip.speed),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                    if (clip.rotationDeg != 0) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "${clip.rotationDeg}°",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (clip.muteAudio) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = stringResource(R.string.editor_clip_muted),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Reorder, duplicate, remove controls
            if (isSelected) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onMoveLeft,
                        enabled = canMoveLeft,
                        modifier = Modifier.minimumInteractiveComponentSize().size(44.dp),
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.editor_cd_move_left),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onMoveRight,
                        enabled = canMoveRight,
                        modifier = Modifier.minimumInteractiveComponentSize().size(44.dp),
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.editor_cd_move_right),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDuplicate,
                        modifier = Modifier.minimumInteractiveComponentSize().size(44.dp),
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = stringResource(R.string.editor_cd_duplicate),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.minimumInteractiveComponentSize().size(44.dp),
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = stringResource(R.string.editor_cd_remove),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeRuler(modifier: Modifier = Modifier, totalDurationMs: Long, onSeekToMs: ((Long) -> Unit)? = null) {
    val totalSeconds = (totalDurationMs / 1000L).coerceAtLeast(1L)
    val majorInterval = when {
        totalSeconds <= 20 -> 5L
        totalSeconds <= 60 -> 15L
        totalSeconds <= 180 -> 30L
        totalSeconds <= 600 -> 60L
        totalSeconds <= 1800 -> 300L
        else -> 600L
    }

    val tickSeconds = remember(totalSeconds, majorInterval) {
        buildList {
            var currentSec = 0L
            while (currentSec < totalSeconds) {
                add(currentSec)
                currentSec += majorInterval
            }
            add(totalSeconds)
        }.distinct()
    }

    // Tinggi 48 dp agar strip ketuk memenuhi target sentuh minimum
    // (§0.1 no. 7); visual ruler tetap 24 dp di atas. Ketuk di mana saja
    // pada strip → seek ke fraksi yang sama dengan posisi tick (dipetakan
    // lewat usableWidth yang sama, bukan lebar penuh).
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        val usableWidth = (maxWidth - 40.dp).coerceAtLeast(1.dp)
        val density = LocalDensity.current
        val usableWidthPx = with(density) { usableWidth.toPx() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (onSeekToMs != null) {
                        Modifier
                            .testTag("timeline_ruler")
                            .pointerInput(totalDurationMs, usableWidthPx, onSeekToMs) {
                                detectTapGestures { offset ->
                                    onSeekToMs(
                                        VideoEditorMath.seekMsFromFraction(
                                            offset.x / usableWidthPx,
                                            totalDurationMs
                                        )
                                    )
                                }
                            }
                    } else {
                        Modifier
                    }
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .align(Alignment.TopStart)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            )
            tickSeconds.forEach { sec ->
                val fraction = (sec.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
                val xOffset = usableWidth * fraction
                Column(
                    modifier = Modifier.offset(x = xOffset),
                    horizontalAlignment = Alignment.Start
                ) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(6.dp)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                    )
                    Text(
                        text = formatTimeSec(sec),
                        style = MonoTextStyle.copy(fontSize = 8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                }
            }
        }
    }
}

private fun extractClipThumbnail(context: android.content.Context, uri: android.net.Uri, trimStartMs: Long): Bitmap? {
    val mmr = MediaMetadataRetriever()
    return try {
        mmr.setDataSource(context, uri)
        val timeUs = (trimStartMs.coerceAtLeast(0L) + 250L) * 1000L
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            mmr.getScaledFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 160, 90)
        } else {
            mmr.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let { raw ->
                val scaled = Bitmap.createScaledBitmap(raw, 160, 90, true)
                if (scaled != raw) raw.recycle()
                scaled
            }
        }
    } catch (_: Throwable) {
        null
    } finally {
        runCatching { mmr.release() }
    }
}

private fun formatDurationMs(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return if (minutes > 0) {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    } else {
        String.format(Locale.US, "%ds", seconds)
    }
}

private fun formatTimeSec(sec: Long): String {
    val minutes = sec / 60
    val seconds = sec % 60
    return if (minutes > 0) {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    } else {
        String.format(Locale.US, "%ds", seconds)
    }
}
