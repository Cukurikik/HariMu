package com.harimu.app.feature.tools

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.harimu.app.core.discovery.HttpRadioBrowserApi
import com.harimu.app.core.discovery.RadioBrowserApi
import com.harimu.app.core.discovery.RadioStation
import com.harimu.app.core.network.HarimuHttpException
import com.harimu.app.core.network.userMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * State layar Radio Internet (A-09, CORE-24): daftar stasiun dari Radio
 * Browser (mirror de1/de2/nl1) + stasiun yang sedang diputar. Pemutaran
 * sendiri (ExoPlayer) hidup di [RadioScreen] mengikuti
 * [RadioUiState.playingStation]; ViewModel hanya memegang pilihan dan
 * status putar.
 */
data class RadioUiState(
    val query: String = "",
    val stations: List<RadioStation> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val loaded: Boolean = false,
    val showingTopVoted: Boolean = false,
    val playingStation: RadioStation? = null,
    val isPlaying: Boolean = false,
    /** M-01: pesan kegagalan putar (stream tidak bisa diputar) — sebelumnya gagal diam. */
    val playbackError: String? = null
)

/**
 * M-01 (Fase 17): 73 dari 100 stasiun terpopuler memakai `http://`
 * (diukur 2026-12-02 dari Radio Browser `topvote/100`) — cleartext
 * diblokir Network Security Config, jadi stream itu selalu gagal dan
 * (tanpa `onPlayerError`) gagal diam. Naikkan ke `https://` saat diputar;
 * sebagian besar host Radio Browser melayani HTTPS di port yang sama.
 * Bila host tidak melayani HTTPS, pemutar gagal dan [RadioViewModel.setPlaybackError]
 * menampilkan pesan — bukan diam.
 */
fun upgradeStreamUrlToHttps(url: String): String {
    val trimmed = url.trim()
    if (!trimmed.startsWith("http://")) return trimmed
    return "https://" + trimmed.removePrefix("http://")
}

class RadioViewModel(private val api: RadioBrowserApi = HttpRadioBrowserApi()) : ViewModel() {

    private val _state = MutableStateFlow(RadioUiState())
    val state: StateFlow<RadioUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    fun onQueryChange(query: String) {
        _state.update { it.copy(query = query) }
    }

    /** Muat stasiun terpopuler (tampilan awal). */
    fun loadTopVoted(isEnglish: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, showingTopVoted = true) }
            val result = runCatching {
                withContext(Dispatchers.IO) { api.topVoted() }
            }
            _state.update { current ->
                result.fold(
                    onSuccess = { stations ->
                        current.copy(
                            stations = stations,
                            isLoading = false,
                            error = null,
                            loaded = true,
                            showingTopVoted = true
                        )
                    },
                    onFailure = { failure ->
                        current.copy(
                            isLoading = false,
                            error = (failure as? HarimuHttpException)?.userMessage(isEnglish)
                                ?: failure.localizedMessage
                                ?: if (isEnglish) "Could not load stations." else "Gagal memuat stasiun."
                        )
                    }
                )
            }
        }
    }

    /** Cari stasiun berdasarkan nama; kueri kosong kembali ke terpopuler. */
    fun search(isEnglish: Boolean) {
        val query = _state.value.query.trim()
        if (query.isEmpty()) {
            loadTopVoted(isEnglish)
            return
        }
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, showingTopVoted = false) }
            val result = runCatching {
                withContext(Dispatchers.IO) { api.search(query) }
            }
            _state.update { current ->
                result.fold(
                    onSuccess = { stations ->
                        current.copy(
                            stations = stations,
                            isLoading = false,
                            error = if (stations.isEmpty()) {
                                if (isEnglish) {
                                    "No stations found for \"$query\". Try another name."
                                } else {
                                    "Tidak ada stasiun untuk \"$query\". Coba nama lain."
                                }
                            } else {
                                null
                            },
                            loaded = true,
                            showingTopVoted = false
                        )
                    },
                    onFailure = { failure ->
                        current.copy(
                            isLoading = false,
                            error = (failure as? HarimuHttpException)?.userMessage(isEnglish)
                                ?: failure.localizedMessage
                                ?: if (isEnglish) "Could not search stations." else "Gagal mencari stasiun."
                        )
                    }
                )
            }
        }
    }

    /** Pilih stasiun untuk diputar (pemutar di layar mulai memutar). */
    fun selectStation(station: RadioStation) {
        _state.update {
            it.copy(
                playingStation = station.copy(streamUrl = upgradeStreamUrlToHttps(station.streamUrl)),
                isPlaying = false,
                playbackError = null
            )
        }
    }

    /** Status putar dari pemutar (listener ExoPlayer di layar). */
    fun setPlaying(playing: Boolean) {
        _state.update { it.copy(isPlaying = playing) }
    }

    /** Kegagalan putar dari pemutar (`onPlayerError` di layar) — tampilkan, jangan diam. */
    fun setPlaybackError(message: String) {
        _state.update { it.copy(playbackError = message, isPlaying = false) }
    }

    /** Hentikan pemutaran dan kosongkan pilihan. */
    fun stop() {
        _state.update { it.copy(playingStation = null, isPlaying = false, playbackError = null) }
    }

    class Factory : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = RadioViewModel() as T
    }
}
