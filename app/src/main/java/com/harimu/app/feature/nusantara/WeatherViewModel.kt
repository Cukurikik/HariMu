package com.harimu.app.feature.nusantara

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.harimu.app.AppContainer
import com.harimu.app.core.data.SettingsRepository
import com.harimu.app.core.nusantara.Region
import com.harimu.app.core.nusantara.RegionRepository
import com.harimu.app.core.nusantara.WeatherForecast
import com.harimu.app.core.nusantara.WeatherRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class WeatherUiState(
    val provinces: List<Region> = emptyList(),
    val regencies: List<Region> = emptyList(),
    val districts: List<Region> = emptyList(),
    val villages: List<Region> = emptyList(),
    val province: Region? = null,
    val regency: Region? = null,
    val district: Region? = null,
    val village: Region? = null,
    val regionFilter: String = "",
    val directAdm4: String? = null,
    val isLoading: Boolean = false,
    val forecast: WeatherForecast? = null,
    val error: String? = null,
    /** True ketika prakiraan yang tampil berasal dari pemuatan sebelumnya dan pembaruan gagal. */
    val isStale: Boolean = false,
    val fetchedAtMillis: Long? = null,
    /** Kota favorit cuaca (B-08, kunci C-12 `api_favorite_cities`). */
    val favoriteCities: List<FavoriteCity> = emptyList(),
    /** Kota terakhir yang prakiraannya dimuat (B-08, kunci C-12 `api_last_city`). */
    val lastCity: FavoriteCity? = null
) {
    val visibleProvinces: List<Region> get() = provinces.filterRegionName(regionFilter)
    val visibleRegencies: List<Region> get() = regencies.filterRegionName(regionFilter)
    val visibleDistricts: List<Region> get() = districts.filterRegionName(regionFilter)
    val visibleVillages: List<Region> get() = villages.filterRegionName(regionFilter)
}

internal fun List<Region>.filterRegionName(query: String): List<Region> {
    val needle = query.trim().lowercase()
    if (needle.isEmpty()) return this
    return filter { it.name.lowercase().contains(needle) || it.id.contains(needle) }
}

/** Kota favorit/last cuaca (B-08): disimpan sebagai "adm4|nama". */
data class FavoriteCity(val adm4: String, val name: String)

internal fun encodeFavoriteCity(adm4: String, name: String): String =
    "${adm4.trim()}|${name.trim().ifBlank { adm4.trim() }}"

internal fun decodeFavoriteCity(raw: String): FavoriteCity? {
    val parts = raw.split("|", limit = 2)
    val adm4 = parts.getOrNull(0)?.trim().orEmpty()
    if (adm4.isBlank()) return null
    return FavoriteCity(adm4, parts.getOrNull(1)?.trim().ifNullOrBlank { adm4 })
}

private fun String?.ifNullOrBlank(default: () -> String): String = if (this.isNullOrBlank()) default() else this

class WeatherViewModel(
    private val regions: RegionRepository,
    private val weather: WeatherRepository,
    private val settings: SettingsRepository? = null
) : ViewModel() {

    private val _state = MutableStateFlow(WeatherUiState())
    val state: StateFlow<WeatherUiState> = _state.asStateFlow()

    private var job: Job? = null
    private var provincesJob: Job? = null

    init {
        // B-08: muat favorit + kota terakhir dari DataStore.
        viewModelScope.launch {
            val repo = settings ?: return@launch
            val favorites = repo.favoriteCities().mapNotNull { decodeFavoriteCity(it) }
            val last = repo.lastCity().takeIf { it.isNotBlank() }?.let { decodeFavoriteCity(it) }
            _state.update { it.copy(favoriteCities = favorites, lastCity = last) }
        }
    }

    /** Muat prakiraan kota terakhir bila ada (B-08); tidak melakukan apa-apa bila belum ada. */
    fun loadLastCityIfAny(isEnglish: Boolean) {
        viewModelScope.launch {
            val last = settings?.lastCity()?.takeIf { it.isNotBlank() }?.let { decodeFavoriteCity(it) }
                ?: return@launch
            if (_state.value.forecast == null) {
                loadForecastForAdm4(last.adm4, isEnglish)
            }
        }
    }

    /** Buka prakiraan kota favorit (B-08). */
    fun openFavorite(city: FavoriteCity, isEnglish: Boolean) {
        loadForecastForAdm4(city.adm4, isEnglish)
    }

    /** Tambah/hapus kota yang sedang tampil dari favorit (B-08). */
    fun toggleFavoriteCurrent() {
        val current = _state.value
        val adm4 = current.village?.id
            ?: current.directAdm4
            ?: current.forecast?.location?.adm4
            ?: return
        val name = current.village?.name
            ?: current.forecast?.location?.village
            ?: adm4
        val city = FavoriteCity(adm4, name)
        val repo = settings ?: return
        viewModelScope.launch {
            val updated = if (current.favoriteCities.any { it.adm4 == adm4 }) {
                current.favoriteCities.filter { it.adm4 != adm4 }
            } else {
                (current.favoriteCities + city).distinctBy { it.adm4 }
            }
            repo.setFavoriteCities(updated.map { encodeFavoriteCity(it.adm4, it.name) })
            _state.update { it.copy(favoriteCities = updated) }
        }
    }

    fun onRegionFilterChange(value: String) {
        _state.update { it.copy(regionFilter = value) }
    }

    fun loadProvinces(isEnglish: Boolean) {
        provincesJob?.cancel()
        provincesJob = viewModelScope.launch {
            if (_state.value.provinces.isEmpty() && _state.value.forecast == null) {
                _state.update { it.copy(isLoading = true, error = null) }
            }
            val result = withContext(Dispatchers.IO) { regions.provinces() }
            _state.update { current ->
                result.fold(
                    onSuccess = {
                        current.copy(
                            isLoading = job?.isActive == true,
                            provinces = it,
                            error = null,
                            fetchedAtMillis = current.fetchedAtMillis ?: System.currentTimeMillis()
                        )
                    },
                    onFailure = {
                        current.copy(
                            isLoading = job?.isActive == true,
                            error = current.error ?: it.toNusantaraMessage(isEnglish)
                        )
                    }
                )
            }
        }
    }

    fun loadForecastForAdm4(adm4: String, isEnglish: Boolean) {
        val clean = adm4.trim()
        if (clean.isEmpty()) return
        _state.update { it.copy(directAdm4 = clean, error = null) }
        loadForecast(clean, isEnglish)
    }

    fun selectProvince(region: Region, isEnglish: Boolean) {
        _state.update {
            it.copy(
                province = region,
                regency = null,
                district = null,
                village = null,
                regencies = emptyList(),
                districts = emptyList(),
                villages = emptyList(),
                regionFilter = "",
                directAdm4 = null,
                forecast = null,
                error = null
            )
        }
        loadRegencies(region.id, isEnglish)
    }

    fun selectRegency(region: Region, isEnglish: Boolean) {
        _state.update {
            it.copy(
                regency = region,
                district = null,
                village = null,
                districts = emptyList(),
                villages = emptyList(),
                regionFilter = "",
                directAdm4 = null,
                forecast = null,
                error = null
            )
        }
        loadDistricts(region.id, isEnglish)
    }

    fun selectDistrict(region: Region, isEnglish: Boolean) {
        _state.update {
            it.copy(
                district = region,
                village = null,
                villages = emptyList(),
                regionFilter = "",
                directAdm4 = null,
                forecast = null,
                error = null
            )
        }
        loadVillages(region.id, isEnglish)
    }

    fun selectVillage(region: Region, isEnglish: Boolean) {
        _state.update { it.copy(village = region, regionFilter = "", directAdm4 = null, error = null) }
        loadForecast(region.id, isEnglish)
    }

    fun retry(isEnglish: Boolean) {
        val current = _state.value
        when {
            current.village != null -> loadForecast(current.village.id, isEnglish)
            !current.directAdm4.isNullOrBlank() -> loadForecast(current.directAdm4, isEnglish)
            current.district != null -> loadVillages(current.district.id, isEnglish)
            current.regency != null -> loadDistricts(current.regency.id, isEnglish)
            current.province != null -> loadRegencies(current.province.id, isEnglish)
            else -> loadProvinces(isEnglish)
        }
    }

    private fun loadRegencies(provinceId: String, isEnglish: Boolean) = runStep(isEnglish) {
        val list = regions.regencies(provinceId).getOrElse { throw it }
        _state.update { current ->
            current.copy(regencies = list, fetchedAtMillis = System.currentTimeMillis())
        }
    }

    private fun loadDistricts(regencyId: String, isEnglish: Boolean) = runStep(isEnglish) {
        val list = regions.districts(regencyId).getOrElse { throw it }
        _state.update { current ->
            current.copy(districts = list, fetchedAtMillis = System.currentTimeMillis())
        }
    }

    private fun loadVillages(districtId: String, isEnglish: Boolean) = runStep(isEnglish) {
        val list = regions.villages(districtId).getOrElse { throw it }
        _state.update { current ->
            current.copy(villages = list, fetchedAtMillis = System.currentTimeMillis())
        }
    }

    private fun loadForecast(adm4: String, isEnglish: Boolean) = runStep(isEnglish) {
        val forecast = weather.load(adm4).getOrElse { throw it }
        _state.update { current ->
            current.copy(forecast = forecast, fetchedAtMillis = System.currentTimeMillis())
        }
        // B-08: simpan sebagai kota terakhir.
        val name = _state.value.village?.name ?: forecast.location.village.ifBlank { adm4 }
        val city = FavoriteCity(adm4, name)
        settings?.setLastCity(encodeFavoriteCity(city.adm4, city.name))
        _state.update { it.copy(lastCity = city) }
    }

    private fun runStep(isEnglish: Boolean, step: suspend () -> Unit) {
        job?.cancel()
        job = viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            val failure = withContext(Dispatchers.IO) {
                try {
                    step()
                    null
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (t: Throwable) {
                    t
                }
            }
            _state.update {
                it.copy(
                    isLoading = false,
                    error = failure?.toNusantaraMessage(isEnglish),
                    isStale = failure != null && it.forecast != null
                )
            }
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            WeatherViewModel(container.regions, container.weather, container.settings) as T
    }
}
