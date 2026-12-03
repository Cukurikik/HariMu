package com.harimu.app.core.design.nusantara

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.harimu.app.R
import com.harimu.app.core.design.HariMuColors
import com.harimu.app.core.design.HariMuThemeTokens
import com.harimu.app.core.design.MonoTextStyle
import com.harimu.app.core.design.utilities.UtilityLoadingCard
import com.harimu.app.core.design.utilities.UtilitySectionCard
import com.harimu.app.core.nusantara.WeatherForecast
import com.harimu.app.core.prayer.PrayerSchedule
import com.harimu.app.core.prayer.formatCountdownMinutes
import com.harimu.app.core.prayer.nextPrayer
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.delay

/**
 * Kartu kota terpilih di bawah peta Nusantara (Fase 8): grid 8 waktu sholat +
 * sorotan berikutnya + hitung mundur (ticker 1 menit, dari jam perangkat) +
 * cuaca + gempa terdekat. Semua angka dari data nyata (jadwal MyQuran,
 * prakiraan BMKG, gempa BMKG); bila data belum ada, kartu menampilkan
 * statusnya dengan jujur, bukan angka karangan.
 *
 * Label slot mengikuti [PrayerTimesScreen] persis (nama sholat adalah nama diri;
 * varian Inggris mengikuti layar itu).
 */
@Composable
fun NusantaraCityCard(
    city: PresetCity,
    schedule: PrayerSchedule?,
    isPrayerLoading: Boolean,
    prayerError: String?,
    forecast: WeatherForecast?,
    nearestQuake: MapQuakePin?,
    isEnglish: Boolean,
    onOpenPrayer: () -> Unit,
    onOpenWeather: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Ticker per menit (pola yang sama dengan PrayerTimesScreen); dibatalkan
    // otomatis saat kartu keluar dari komposisi.
    var nowMinute by remember { mutableStateOf(LocalTime.now().truncatedTo(ChronoUnit.MINUTES)) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            nowMinute = LocalTime.now().truncatedTo(ChronoUnit.MINUTES)
        }
    }
    val next = schedule?.let { nextPrayer(it, nowMinute) }

    UtilitySectionCard(
        modifier = modifier.testTag("nusantara_city_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = city.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            forecast?.let {
                Text(
                    text = listOf(it.location.village, it.location.district, it.location.city)
                        .filter { part -> part.isNotBlank() }
                        .joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isPrayerLoading && schedule == null) {
                UtilityLoadingCard(message = stringResource(R.string.prayer_loading))
            } else if (schedule != null) {
                PrayerGrid(schedule = schedule, nextIndex = next?.index, isEnglish = isEnglish)
                next?.let { countdown ->
                    val slotNames = prayerSlotLabels(isEnglish)
                    Text(
                        text = buildString {
                            append(slotNames[countdown.index])
                            append(if (isEnglish) " in " else " dalam ")
                            append(formatCountdownMinutes(countdown.minutesUntil, isEnglish))
                            if (countdown.isTomorrow) {
                                append(if (isEnglish) " (tomorrow)" else " (besok)")
                            }
                        },
                        style = MonoTextStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("nusantara_city_countdown")
                    )
                }
            } else if (prayerError != null) {
                Text(
                    text = prayerError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Text(
                    text = stringResource(R.string.nusantara_map_prayer_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Cuaca kota (slot pertama yang punya suhu; jujur bila tidak ada).
            val weatherSlot = forecast?.slots?.firstOrNull { it.temperatureC != null }
            if (weatherSlot != null) {
                val condition = if (isEnglish) {
                    weatherSlot.conditionEn.ifBlank { weatherSlot.conditionDescId }
                } else {
                    weatherSlot.conditionDescId.ifBlank { weatherSlot.conditionEn }
                }
                Text(
                    text = buildString {
                        append("${weatherSlot.temperatureC}°")
                        if (condition.isNotBlank()) append(" • $condition")
                    },
                    style = MonoTextStyle,
                    modifier = Modifier.testTag("nusantara_city_weather")
                )
            } else {
                Text(
                    text = stringResource(R.string.nusantara_map_weather_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Gempa terdekat dari kota ini (bila ada pin).
            nearestQuake?.let { pin ->
                Text(
                    text = stringResource(R.string.nusantara_map_nearest_quake) +
                        ": M ${pin.quake.magnitude} • ${pin.quake.region}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("nusantara_city_nearest_quake")
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onOpenPrayer,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("nusantara_city_open_prayer")
                ) {
                    Text(stringResource(R.string.nusantara_map_open_prayer))
                }
                OutlinedButton(
                    onClick = onOpenWeather,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("nusantara_city_open_weather")
                ) {
                    Text(stringResource(R.string.nusantara_map_open_weather))
                }
            }
        }
    }
}

/** Label 8 slot sholat, urutan Imsak..Isya — sama dengan PrayerTimesScreen. */
private fun prayerSlotLabels(isEnglish: Boolean): List<String> = listOf(
    "Imsak",
    if (isEnglish) "Fajr" else "Subuh",
    if (isEnglish) "Sunrise" else "Terbit",
    if (isEnglish) "Duha" else "Dhuha",
    if (isEnglish) "Dhuhr" else "Dzuhur",
    if (isEnglish) "Asr" else "Ashar",
    "Maghrib",
    if (isEnglish) "Isha" else "Isya"
)

@Composable
private fun PrayerGrid(schedule: PrayerSchedule, nextIndex: Int?, isEnglish: Boolean) {
    val times = listOf(
        schedule.imsak,
        schedule.subuh,
        schedule.terbit,
        schedule.dhuha,
        schedule.dzuhur,
        schedule.ashar,
        schedule.maghrib,
        schedule.isya
    )
    val labels = prayerSlotLabels(isEnglish)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (row in 0 until 2) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                for (col in 0 until 4) {
                    val index = row * 4 + col
                    val isNext = index == nextIndex
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                color = if (isNext) {
                                    HariMuColors.MapPrayerGold.copy(alpha = 0.18f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                shape = HariMuThemeTokens.shapes.card
                            )
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = labels[index],
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = times[index],
                            style = MonoTextStyle.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}
