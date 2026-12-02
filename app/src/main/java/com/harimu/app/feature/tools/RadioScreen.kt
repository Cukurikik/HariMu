package com.harimu.app.feature.tools

import android.content.res.Resources
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.harimu.app.R
import com.harimu.app.core.design.HariMuThemeTokens
import com.harimu.app.core.design.utilities.UtilityAttributionFooter
import com.harimu.app.core.design.utilities.UtilityEmptyState
import com.harimu.app.core.design.utilities.UtilityErrorCard
import com.harimu.app.core.design.utilities.UtilityHeroBanner
import com.harimu.app.core.design.utilities.UtilityLoadingCard
import com.harimu.app.core.design.utilities.UtilityScreenScaffold
import com.harimu.app.core.design.utilities.UtilitySearchBar
import com.harimu.app.core.design.utilities.UtilitySectionCard
import com.harimu.app.core.discovery.RadioStation

/**
 * Layar Radio Internet (A-09, CORE-24): stasiun terpopuler → cari → putar
 * stream langsung (tanpa unduhan) lewat ExoPlayer, mengikuti pola
 * [AudioResultPreview]. Mirror Radio Browser de1/de2/nl1; host `www`
 * mengembalikan HTML SPA sehingga tidak dipakai. Aksesibilitas (G-08):
 * tombol putar/jeda/berhenti min 48 dp dengan contentDescription.
 */
@Composable
fun RadioScreen(isEnglish: Boolean, onBack: () -> Unit) {
    val vm: RadioViewModel = viewModel(factory = RadioViewModel.Factory())
    val state by vm.state.collectAsStateWithLifecycle()
    val spacing = HariMuThemeTokens.spacing
    val context = LocalContext.current

    // Pemutar mengikuti stasiun yang dipilih; dilepas saat stasiun berganti
    // atau layar ditinggalkan (pola yang sama dengan AudioResultPreview).
    val playingStation = state.playingStation
    val player = remember(playingStation) {
        playingStation?.let {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(it.streamUrl))
                prepare()
                playWhenReady = true
            }
        }
    }
    // M-01: tanpa onPlayerError, stream yang gagal (mis. http:// yang
    // lolos upgrade karena host tidak melayani HTTPS) gagal diam —
    // layar tetap menampilkan "Sedang diputar" tanpa suara.
    val playErrorMessage = stringResource(R.string.radio_play_error)
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                vm.setPlaying(playing)
            }

            override fun onPlayerError(error: PlaybackException) {
                vm.setPlaybackError(playErrorMessage)
            }
        }
        player?.addListener(listener)
        onDispose {
            player?.removeListener(listener)
            player?.release()
        }
    }

    UtilityScreenScaffold(
        title = stringResource(R.string.radio_title),
        onBack = onBack,
        onRefresh = { vm.loadTopVoted(isEnglish) },
        isRefreshing = state.isLoading,
        backTestTag = "radio_back_button",
        refreshTestTag = "radio_refresh_button"
    ) { _ ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item(key = "hero") {
                UtilityHeroBanner(
                    title = stringResource(R.string.radio_title),
                    description = stringResource(R.string.radio_intro),
                    badge = stringResource(R.string.radio_badge)
                )
            }

            item(key = "search") {
                UtilitySearchBar(
                    value = state.query,
                    onValueChange = vm::onQueryChange,
                    label = stringResource(R.string.radio_search_label),
                    tag = "radio_search",
                    placeholder = stringResource(R.string.radio_search_placeholder),
                    onSearch = { vm.search(isEnglish) }
                )
            }

            if (playingStation != null && player != null) {
                item(key = "now-playing") {
                    UtilitySectionCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(spacing.md),
                            verticalArrangement = Arrangement.spacedBy(spacing.sm)
                        ) {
                            Text(
                                text = stringResource(R.string.radio_now_playing),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = playingStation.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val detail = radioStationDetail(playingStation, context.resources)
                            if (detail.isNotBlank()) {
                                Text(
                                    text = detail,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        if (state.isPlaying) player.pause() else player.play()
                                    },
                                    modifier = Modifier.testTag("radio_play_pause_button")
                                ) {
                                    val playPauseIcon = if (state.isPlaying) {
                                        Icons.Filled.Pause
                                    } else {
                                        Icons.Filled.PlayArrow
                                    }
                                    Icon(
                                        imageVector = playPauseIcon,
                                        contentDescription = stringResource(
                                            if (state.isPlaying) R.string.radio_pause else R.string.radio_play
                                        )
                                    )
                                }
                                IconButton(
                                    onClick = { vm.stop() },
                                    modifier = Modifier.testTag("radio_stop_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Stop,
                                        contentDescription = stringResource(R.string.radio_stop)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // M-01: kegagalan putar ditampilkan (dulu gagal diam). Tombolnya
            // menghentikan pemutaran — mengulang URL yang sama akan gagal
            // lagi (host tidak melayani HTTPS / stream mati).
            state.playbackError?.let { playbackError ->
                item(key = "playback-error") {
                    UtilityErrorCard(
                        message = playbackError,
                        onRetry = { vm.stop() },
                        retryLabel = stringResource(R.string.radio_stop),
                        testTag = "radio_playback_error_dismiss"
                    )
                }
            }

            if (state.isLoading) {
                item(key = "loading") {
                    UtilityLoadingCard(message = stringResource(R.string.radio_loading))
                }
            }

            state.error?.let { error ->
                item(key = "error") {
                    UtilityErrorCard(
                        message = error,
                        onRetry = {
                            if (state.showingTopVoted) vm.loadTopVoted(isEnglish) else vm.search(isEnglish)
                        }
                    )
                }
            }

            if (!state.isLoading && state.error == null && state.loaded && state.stations.isEmpty()) {
                item(key = "empty") {
                    UtilityEmptyState(
                        icon = Icons.Filled.Radio,
                        title = stringResource(R.string.radio_empty),
                        subtitle = stringResource(R.string.radio_empty_hint)
                    )
                }
            }

            if (state.stations.isNotEmpty()) {
                item(key = "section-title") {
                    Text(
                        text = if (state.showingTopVoted) {
                            stringResource(R.string.radio_top_voted)
                        } else {
                            stringResource(R.string.radio_search_results)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(state.stations, key = { it.stationUuid.ifBlank { it.streamUrl } }) { station ->
                    val isCurrent = station.stationUuid == playingStation?.stationUuid &&
                        station.stationUuid.isNotBlank()
                    UtilitySectionCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { vm.selectStation(station) }
                                .padding(spacing.md)
                                .testTag("radio_station_${station.stationUuid}"),
                            horizontalArrangement = Arrangement.spacedBy(spacing.md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = station.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val detail = radioStationDetail(station, context.resources)
                                if (detail.isNotBlank()) {
                                    Text(
                                        text = detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = { vm.selectStation(station) },
                                modifier = Modifier.testTag("radio_play_${station.stationUuid}")
                            ) {
                                Icon(
                                    imageVector = if (isCurrent && state.isPlaying) {
                                        Icons.Filled.Pause
                                    } else {
                                        Icons.Filled.PlayArrow
                                    },
                                    contentDescription = stringResource(R.string.radio_play)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "attribution") {
                UtilityAttributionFooter(
                    sourceText = stringResource(R.string.radio_source)
                )
            }
        }
    }
}

/** "Indonesia • Indonesian • 128 kbps • 1.234 suara" (bagian kosong dilewati). */
private fun radioStationDetail(station: RadioStation, resources: Resources): String {
    val parts = mutableListOf<String>()
    station.country?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
    station.language?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
    if (station.bitrate > 0) parts.add("${station.bitrate} kbps")
    station.codec?.takeIf { it.isNotBlank() }?.let { parts.add(it.uppercase()) }
    if (station.votes > 0) {
        // Fase 12, U-04: plurals pertama di repo — "1 vote" vs "N votes",
        // "1 suara" vs "N suara" (ID tidak membedakan bentuk jamak).
        parts.add(resources.getQuantityString(R.plurals.radio_votes, station.votes, station.votes))
    }
    return parts.joinToString(" • ")
}
