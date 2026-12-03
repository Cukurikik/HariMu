package com.harimu.app.feature.nusantara

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.harimu.app.AppContainer
import com.harimu.app.core.design.nusantara.MapLayer
import com.harimu.app.core.design.nusantara.MapPins
import com.harimu.app.core.design.nusantara.MapQuakePin
import com.harimu.app.core.design.nusantara.PRESET_CITIES
import com.harimu.app.core.design.nusantara.PresetCity
import com.harimu.app.core.design.nusantara.mapPins
import com.harimu.app.core.nusantara.Earthquake
import com.harimu.app.core.nusantara.EarthquakeRepository
import com.harimu.app.core.nusantara.WeatherForecast
import com.harimu.app.core.nusantara.WeatherRepository
import com.harimu.app.core.prayer.PrayerSchedule
import com.harimu.app.core.prayer.PrayerTimesException
import com.harimu.app.core.prayer.PrayerTimesRepository
import com.harimu.app.core.prayer.userMessage
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class NusantaraHubUiState(
    val isLoading: Boolean = false,
    val latest: Earthquake? = null,
    val error: String? = null,
    /** True ketika gempa yang tampil berasal dari pemuatan sebelumnya dan pembaruan gagal. */
    val isStale: Boolean = false,
    val fetchedAtMillis: Long? = null,
    // Fase 8 — Peta Nusantara (di bawah; field gempa di atas tidak berubah perilakunya).
    /** Kota preset yang terpilih di peta + kartu kota (default Jakarta). */
    val selectedCity: PresetCity = PRESET_CITIES[0],
    /** Lapisan peta yang aktif (Gempa/Cuaca/Sholat; default semua menyala). */
    val activeLayers: Set<MapLayer> = MapLayer.entries.toSet(),
    /** Pin gempa yang diketuk pengguna (null = tidak ada yang terpilih). */
    val selectedPin: MapQuakePin? = null,
    /** Daftar gempa terkini dari repository (sumber pin peta). */
    val recentQuakes: List<Earthquake> = emptyList(),
    /** Hasil pemetaan gempa ke pin (pin tampil + gempa yang tidak bisa dipetakan). */
    val mapPins: MapPins = MapPins(emptyList(), emptyList()),
    /** True bila feed daftar gempa gagal dan [recentQuakes] hanya berisi [latest] (R-18). */
    val recentFeedFailed: Boolean = false,
    /** Prakiraan BMKG per kota preset, kunci = adm4 kota. */
    val cityWeather: Map<String, WeatherForecast> = emptyMap(),
    /** adm4 kota yang prakiraannya gagal dimuat (chip menampilkan nama saja). */
    val cityWeatherFailed: Set<String> = emptySet(),
    val cityWeatherLoading: Boolean = false,
    /** Jadwal sholat kota terpilih (MyQuran via repository yang sudah ada). */
    val prayerSchedule: PrayerSchedule? = null,
    val prayerLoading: Boolean = false,
    val prayerError: String? = null,
    /** True bila jadwal yang tampil berasal dari cache yang sudah kedaluwarsa. */
    val prayerIsStale: Boolean = false
)

/**
 * ViewModel hub Nusantara. Repository cuaca + jadwal sholat bersifat opsional
 * (null di test yang hanya menyuntik repository gempa): bila null, bagian peta
 * yang membutuhkannya menampilkan status "tidak tersedia" — bukan crash,
 * bukan data karangan.
 */
class NusantaraHubViewModel(
    private val repository: EarthquakeRepository,
    private val weatherRepository: WeatherRepository? = null,
    private val prayerRepository: PrayerTimesRepository? = null
) : ViewModel() {

    private val _state = MutableStateFlow(NusantaraHubUiState())
    val state: StateFlow<NusantaraHubUiState> = _state.asStateFlow()

    private var job: Job? = null

    fun loadLatest(isEnglish: Boolean) {
        job?.cancel()
        job = viewModelScope.launch {
            _state.update {
                it.copy(isLoading = true, error = null, cityWeatherLoading = true, prayerLoading = true)
            }
            val result = withContext(Dispatchers.IO) { repository.load() }
            _state.update { current ->
                result.fold(
                    onSuccess = { snapshot ->
                        current.copy(
                            isLoading = false,
                            latest = snapshot.latest,
                            error = null,
                            fetchedAtMillis = System.currentTimeMillis(),
                            recentQuakes = snapshot.recent,
                            mapPins = mapPins(snapshot.recent),
                            recentFeedFailed = snapshot.recentFeedFailed
                        )
                    },
                    onFailure = {
                        current.copy(
                            isLoading = false,
                            error = it.toNusantaraMessage(isEnglish),
                            isStale = current.latest != null
                        )
                    }
                )
            }
            // Cuaca 5 kota preset (paralel) + jadwal kota terpilih; dilewati
            // bila repository-nya null (test).
            loadCityWeather()
            loadPrayer(_state.value.selectedCity, isEnglish)
        }
    }

    /** Pilih kota di peta + kartu kota; jadwal sholat dimuat ulang untuk kota itu. */
    fun selectCity(city: PresetCity, isEnglish: Boolean) {
        if (city == _state.value.selectedCity) return
        _state.update {
            it.copy(
                selectedCity = city,
                selectedPin = null,
                prayerSchedule = null,
                prayerError = null,
                prayerLoading = true
            )
        }
        viewModelScope.launch { loadPrayer(city, isEnglish) }
    }

    fun toggleLayer(layer: MapLayer) {
        _state.update { current ->
            val layers = if (layer in current.activeLayers) {
                current.activeLayers - layer
            } else {
                current.activeLayers + layer
            }
            current.copy(activeLayers = layers)
        }
    }

    fun selectPin(pin: MapQuakePin?) {
        _state.update { it.copy(selectedPin = pin) }
    }

    private suspend fun loadCityWeather() {
        val repo = weatherRepository
        if (repo == null) {
            _state.update { it.copy(cityWeatherLoading = false) }
            return
        }
        val results = coroutineScope {
            PRESET_CITIES.map { city ->
                async(Dispatchers.IO) { city.adm4 to repo.load(city.adm4) }
            }.awaitAll()
        }
        _state.update { current ->
            val ok = results.mapNotNull { (adm4, result) ->
                result.getOrNull()?.let { adm4 to it }
            }.toMap()
            val failed = results.mapNotNull { (adm4, result) ->
                adm4.takeIf { result.isFailure }
            }.toSet()
            current.copy(cityWeather = ok, cityWeatherFailed = failed, cityWeatherLoading = false)
        }
    }

    private suspend fun loadPrayer(city: PresetCity, isEnglish: Boolean) {
        val repo = prayerRepository
        if (repo == null) {
            _state.update { it.copy(prayerLoading = false) }
            return
        }
        val result = withContext(Dispatchers.IO) {
            repo.loadDetailed(city.prayerCity, LocalDate.now())
        }
        _state.update { current ->
            result.fold(
                onSuccess = { cached ->
                    current.copy(
                        prayerSchedule = cached.value,
                        prayerLoading = false,
                        prayerError = null,
                        prayerIsStale = cached.isStale
                    )
                },
                onFailure = { failure ->
                    val message = (failure as? PrayerTimesException)?.userMessage(isEnglish)
                        ?: failure.message.orEmpty()
                    current.copy(
                        prayerLoading = false,
                        prayerError = message.ifBlank { null },
                        prayerIsStale = current.prayerSchedule != null
                    )
                }
            )
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            NusantaraHubViewModel(container.earthquakes, container.weather, container.prayerTimes) as T
    }
}
