package com.harimu.app.feature.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.harimu.app.AppContainer
import com.harimu.app.BuildConfig
import com.harimu.app.core.ai.AiException
import com.harimu.app.core.map.FlightStates
import com.harimu.app.core.map.INDONESIA_BBOX
import com.harimu.app.core.map.MapBbox
import com.harimu.app.core.map.MapConfig
import com.harimu.app.core.map.MapLayer
import com.harimu.app.core.map.MapRepository
import com.harimu.app.core.map.RadarFrames
import com.harimu.app.core.network.HarimuHttpException
import com.harimu.app.core.network.userMessage
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel Peta Interaktif (G3-B, CORE-31 Radar + CORE-32 Penerbangan).
 *
 * Satu layar peta bersama dengan toggle layer (Radar | Penerbangan).
 * Refresh dibatalkan bila dipanggil ulang (ganti layer cepat) — hanya
 * refresh terakhir yang menulis state. Consent unggah TIDAK dipegang di
 * sini: layar yang memanggil `container.aiClient.grantUploadConsent()`
 * (pola PdfStudio/UniversalConverter) lalu memanggil [refresh]; ViewModel
 * hanya menandai [MapUiState.consentRequired] bila repository melempar
 * `upload_consent_required`.
 *
 * Operasi inti berbentuk `suspend fun …Now()` agar test bisa memanggilnya
 * langsung via `runBlocking` tanpa memompa Main dispatcher (pola
 * FinanceViewModel, G3-A); pembungkus `viewModelScope` untuk layar hanya
 * meneruskan.
 */
class MapViewModel(
    private val repository: MapRepository,
    private val cartoApiKey: String,
    private val isEnglish: Boolean,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    data class MapUiState(
        val layer: MapLayer = MapLayer.RADAR,
        val isLoading: Boolean = false,
        val radarFrames: RadarFrames? = null,
        val selectedFrameIndex: Int = 0,
        val radarProviderId: String? = null,
        val flights: FlightStates? = null,
        val flightsProviderId: String? = null,
        val errorMessage: String? = null,
        val consentRequired: Boolean = false,
        val styleError: String? = null,
        val lastRefreshAtMs: Long? = null
    ) {
        /** Frame radar yang sedang dipilih (terbaru bila indeks di luar rentang). */
        fun selectedFrame(): com.harimu.app.core.map.RadarFrame? =
            radarFrames?.past?.getOrNull(selectedFrameIndex) ?: radarFrames?.latestPast()
    }

    private val _state = MutableStateFlow(MapUiState())
    val state: StateFlow<MapUiState> = _state.asStateFlow()

    /** URL style CARTO (kunci dari BuildConfig — kosong = notice CARTO). */
    val styleUrl: String = MapConfig.cartoStyleUrl(cartoApiKey)

    /** True bila kunci CARTO terisi (bila tidak, layar menampilkan notice). */
    val cartoKeyConfigured: Boolean = cartoApiKey.isNotBlank()

    /** Bbox penerbangan saat ini (default: Indonesia). */
    var bbox: MapBbox = INDONESIA_BBOX
        private set

    private var refreshJob: Job? = null

    init {
        refresh()
    }

    fun selectLayer(layer: MapLayer) {
        if (_state.value.layer == layer) return
        _state.value = _state.value.copy(layer = layer, errorMessage = null, consentRequired = false)
        val hasData = when (layer) {
            MapLayer.RADAR -> _state.value.radarFrames != null
            MapLayer.FLIGHTS -> _state.value.flights != null
        }
        if (!hasData) refresh()
    }

    fun selectFrame(index: Int) {
        val count = _state.value.radarFrames?.past?.size ?: 0
        if (count == 0) return
        _state.value = _state.value.copy(selectedFrameIndex = index.coerceIn(0, count - 1))
    }

    /** Muat ulang layer aktif (force = abaikan cache radar 10 menit). */
    fun refresh(force: Boolean = false) {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch(ioDispatcher) {
            runCatching { refreshNow(force = force) }
                .onFailure { applyFailure(it) }
        }
    }

    /** Muat ulang layer aktif tanpa gateway (pilihan "langsung saja"). */
    fun retryDirectOnly() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch(ioDispatcher) {
            runCatching { refreshNow(allowGateway = false) }
                .onFailure { applyFailure(it) }
        }
    }

    suspend fun refreshNow(force: Boolean = false, allowGateway: Boolean = true) {
        _state.value = _state.value.copy(isLoading = true, errorMessage = null, consentRequired = false)
        when (_state.value.layer) {
            MapLayer.RADAR -> {
                val outcome = repository.refreshRadar(isEnglish, allowGateway, force).getOrThrow()
                val frames = outcome.value
                _state.value = _state.value.copy(
                    isLoading = false,
                    radarFrames = frames,
                    selectedFrameIndex = (frames.past.size - 1).coerceAtLeast(0),
                    radarProviderId = outcome.providerId,
                    lastRefreshAtMs = System.currentTimeMillis()
                )
            }
            MapLayer.FLIGHTS -> {
                val outcome = repository.refreshFlights(bbox, isEnglish, allowGateway).getOrThrow()
                _state.value = _state.value.copy(
                    isLoading = false,
                    flights = outcome.value,
                    flightsProviderId = outcome.providerId,
                    lastRefreshAtMs = System.currentTimeMillis()
                )
            }
        }
    }

    /** Dipanggil layar bila MapLibre gagal memuat style (mis. kunci CARTO kosong). */
    fun onStyleLoadFailed(error: String) {
        _state.value = _state.value.copy(styleError = error)
    }

    fun clearMessage() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    fun dismissConsent() {
        _state.value = _state.value.copy(consentRequired = false)
    }

    private fun applyFailure(error: Throwable) {
        if (error is AiException && error.code == "upload_consent_required") {
            _state.value = _state.value.copy(isLoading = false, consentRequired = true)
            return
        }
        val message = when (error) {
            is HarimuHttpException -> error.userMessage(isEnglish)
            is AiException -> error.userMessage(isEnglish)
            else -> error.message ?: if (isEnglish) "Unknown error" else "Error tidak dikenal"
        }
        _state.value = _state.value.copy(isLoading = false, errorMessage = message)
    }

    class Factory(private val container: AppContainer, private val isEnglish: Boolean) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = MapViewModel(
            repository = container.maps,
            cartoApiKey = BuildConfig.CARTO_API_KEY,
            isEnglish = isEnglish
        ) as T
    }
}
