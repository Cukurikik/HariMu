package com.harimu.app.feature.prayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.harimu.app.AppContainer
import com.harimu.app.core.data.SettingsRepository
import com.harimu.app.core.prayer.PrayerErrorKind
import com.harimu.app.core.prayer.PrayerSchedule
import com.harimu.app.core.prayer.PrayerTimesException
import com.harimu.app.core.prayer.PrayerTimesRepository
import com.harimu.app.core.prayer.userMessage
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PrayerTimesUiState(
    val cityQuery: String = "Jakarta",
    val isLoading: Boolean = false,
    val schedule: PrayerSchedule? = null,
    val error: String? = null,
    /** True ketika jadwal yang tampil berasal dari pemuatan sebelumnya dan pembaruan gagal. */
    val isStale: Boolean = false,
    val fetchedAtMillis: Long? = null,
    /** Provider yang melayani jadwal ini ("myquran" / "c04-statically"). */
    val sourceProviderId: String? = null,
    /** True bila jadwal berasal dari berkas bulan lalu (fallback C04, P-07). */
    val isPreviousMonthData: Boolean = false
)

class PrayerTimesViewModel(
    private val repository: PrayerTimesRepository,
    private val today: () -> LocalDate = { LocalDate.now() },
    private val settings: SettingsRepository? = null
) : ViewModel() {

    private val _state = MutableStateFlow(PrayerTimesUiState())
    val state: StateFlow<PrayerTimesUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        // A5-B13: isi kolom kota dengan kota terakhir dari DataStore
        // (pola yang sama dengan B-08 cuaca).
        viewModelScope.launch {
            val last = settings?.prayerLastCity()?.takeIf { it.isNotBlank() } ?: return@launch
            _state.update { it.copy(cityQuery = last) }
        }
    }

    /** Muat jadwal kota terakhir bila ada (A5-B13); tidak melakukan apa-apa bila belum ada. */
    fun loadLastCityIfAny(isEnglish: Boolean) {
        viewModelScope.launch {
            val last = settings?.prayerLastCity()?.takeIf { it.isNotBlank() } ?: return@launch
            if (_state.value.schedule == null) {
                _state.update { it.copy(cityQuery = last) }
                search(isEnglish)
            }
        }
    }

    fun onCityQueryChange(value: String) {
        _state.update { it.copy(cityQuery = value, error = null) }
    }

    fun selectPresetCity(city: String, isEnglish: Boolean) {
        _state.update { it.copy(cityQuery = city, error = null) }
        search(isEnglish)
    }

    fun search(isEnglish: Boolean) {
        val query = _state.value.cityQuery
        if (query.trim().isEmpty()) {
            _state.update {
                it.copy(error = PrayerTimesException(PrayerErrorKind.EMPTY_QUERY).userMessage(isEnglish))
            }
            return
        }
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            val result = withContext(Dispatchers.IO) { repository.loadDetailed(query, today()) }
            _state.update { current ->
                result.fold(
                    onSuccess = { cached ->
                        // Penanda bulan lalu (E-13/R-14): tanggal data dari arsip
                        // C04 dibandingkan dengan tanggal yang diminta — bila
                        // bulannya berbeda, jadwal itu dari bulan lalu (P-07).
                        val dataDate = runCatching { LocalDate.parse(cached.value.isoDate) }.getOrNull()
                        val requested = today()
                        current.copy(
                            isLoading = false,
                            schedule = cached.value,
                            error = null,
                            // Penanda kesegaran cache (F-6): basi bila disajikan dari
                            // cache kedaluwarsa saat luring; waktu = saat diambil provider.
                            isStale = cached.isStale,
                            fetchedAtMillis = cached.fetchedAtMillis,
                            sourceProviderId = cached.sourceProviderId,
                            isPreviousMonthData = dataDate != null &&
                                (dataDate.year != requested.year || dataDate.month != requested.month)
                        )
                    },
                    onFailure = { failure ->
                        val message = (failure as? PrayerTimesException)?.userMessage(isEnglish)
                            ?: failure.localizedMessage
                            ?: if (isEnglish) "Could not load the prayer schedule." else "Gagal memuat jadwal sholat."
                        current.copy(
                            isLoading = false,
                            error = message,
                            isStale = current.schedule != null
                        )
                    }
                )
            }
            if (result.isSuccess) {
                // A5-B13: ingat kota yang berhasil dimuat.
                viewModelScope.launch { settings?.setPrayerLastCity(query) }
            }
        }
    }

    fun refresh(isEnglish: Boolean) = search(isEnglish)

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            PrayerTimesViewModel(container.prayerTimes, settings = container.settings) as T
    }
}

private val PRAYER_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("H:mm")

/**
 * Returns the 0-based row index inside the 8 daily prayer slots (Imsak..Isya) that falls at or
 * after [now] on the device's local clock, or 0 (Imsak) if all times for today have passed.
 * Returns null when none of the slot strings can be parsed as HH:mm.
 */
/** Waktu sholat yang terurai dari jadwal, per slot (Imsak..Isya). */
private fun prayerSlotTimes(schedule: PrayerSchedule): List<LocalTime?> {
    val slots = listOf(
        schedule.imsak,
        schedule.subuh,
        schedule.terbit,
        schedule.dhuha,
        schedule.dzuhur,
        schedule.ashar,
        schedule.maghrib,
        schedule.isya
    )
    return slots.map { raw ->
        runCatching { LocalTime.parse(raw.trim(), PRAYER_TIME_FORMATTER) }.getOrNull()
    }
}

internal fun findNextPrayerIndex(schedule: PrayerSchedule, now: LocalTime = LocalTime.now()): Int? {
    val parsed = prayerSlotTimes(schedule)
    if (parsed.all { it == null }) return null
    val nextIdx = parsed.indexOfFirst { time -> time != null && !time.isBefore(now) }
    return if (nextIdx >= 0) nextIdx else parsed.indexOfFirst { it != null }.takeIf { it >= 0 }
}

/** Hasil hitung mundur ke waktu sholat berikutnya (B-04, fungsi murni). */
data class NextPrayerCountdown(val index: Int, val minutesUntil: Long, val isTomorrow: Boolean)

internal fun nextPrayerCountdown(schedule: PrayerSchedule, now: LocalTime = LocalTime.now()): NextPrayerCountdown? {
    val parsed = prayerSlotTimes(schedule)
    if (parsed.all { it == null }) return null
    val nextIdx = parsed.indexOfFirst { time -> time != null && !time.isBefore(now) }
    if (nextIdx >= 0) {
        val target = parsed[nextIdx] ?: return null
        return NextPrayerCountdown(nextIdx, Duration.between(now, target).toMinutes(), false)
    }
    // Semua slot hari ini sudah lewat: sholat pertama besok.
    val firstIdx = parsed.indexOfFirst { it != null }
    if (firstIdx < 0) return null
    val target = parsed[firstIdx] ?: return null
    return NextPrayerCountdown(firstIdx, Duration.between(now, target).toMinutes() + 24 * 60, true)
}

/** Format "2 j 14 mnt" / "2 h 14 min" dari jumlah menit (B-04). */
internal fun formatCountdownMinutes(minutes: Long, isEnglish: Boolean): String {
    val hours = minutes / 60
    val mins = minutes % 60
    return when {
        hours > 0 && mins > 0 -> if (isEnglish) "$hours h $mins min" else "$hours j $mins mnt"
        hours > 0 -> if (isEnglish) "$hours h" else "$hours j"
        else -> if (isEnglish) "$mins min" else "$mins mnt"
    }
}
