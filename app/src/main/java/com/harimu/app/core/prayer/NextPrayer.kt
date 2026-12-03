package com.harimu.app.core.prayer

import java.time.Duration
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Delapan slot waktu sholat dalam satu hari, urutan sesuai [PrayerSchedule]. */
enum class PrayerSlot {
    IMSAK,
    SUBUH,
    TERBIT,
    DHUHA,
    DZUHUR,
    ASHAR,
    MAGHRIB,
    ISYA
}

/** Sholat berikutnya dari jadwal hari ini (atau besok bila semua sudah lewat). */
data class NextPrayer(
    val index: Int,
    val slot: PrayerSlot,
    val time: LocalTime,
    /** Menit dari [now] sampai waktu sholat (termasuk +24 jam bila besok). */
    val minutesUntil: Long,
    val isTomorrow: Boolean
)

private val PRAYER_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("H:mm")

/** Waktu sholat yang terurai dari jadwal, per slot (Imsak..Isya); null bila tak ter-parse. */
internal fun prayerSlotTimes(schedule: PrayerSchedule): List<LocalTime?> {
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

/**
 * Sholat berikutnya pada jam [now] (jam lokal perangkat). Bila semua slot hari ini
 * sudah lewat, mengembalikan slot pertama yang ter-parse sebagai sholat besok
 * ([NextPrayer.isTomorrow] true, [NextPrayer.minutesUntil] ditambah 24 jam).
 * Null bila tidak ada satu pun slot yang bisa di-parse.
 */
fun nextPrayer(schedule: PrayerSchedule, now: LocalTime = LocalTime.now()): NextPrayer? {
    val parsed = prayerSlotTimes(schedule)
    if (parsed.all { it == null }) return null
    val nextIdx = parsed.indexOfFirst { time -> time != null && !time.isBefore(now) }
    if (nextIdx >= 0) {
        val target = parsed[nextIdx] ?: return null
        return NextPrayer(
            index = nextIdx,
            slot = PrayerSlot.entries[nextIdx],
            time = target,
            minutesUntil = Duration.between(now, target).toMinutes(),
            isTomorrow = false
        )
    }
    val firstIdx = parsed.indexOfFirst { it != null }
    if (firstIdx < 0) return null
    val target = parsed[firstIdx] ?: return null
    return NextPrayer(
        index = firstIdx,
        slot = PrayerSlot.entries[firstIdx],
        time = target,
        minutesUntil = Duration.between(now, target).toMinutes() + 24 * 60,
        isTomorrow = true
    )
}

/** Menit sampai sholat berikutnya; null bila jadwal tidak bisa di-parse. */
fun countdownMinutes(schedule: PrayerSchedule, now: LocalTime = LocalTime.now()): Long? =
    nextPrayer(schedule, now)?.minutesUntil

/** Format "2 j 14 mnt" / "2 h 14 min" dari jumlah menit. */
fun formatCountdownMinutes(minutes: Long, isEnglish: Boolean): String {
    val hours = minutes / 60
    val mins = minutes % 60
    return when {
        hours > 0 && mins > 0 -> if (isEnglish) "$hours h $mins min" else "$hours j $mins mnt"
        hours > 0 -> if (isEnglish) "$hours h" else "$hours j"
        else -> if (isEnglish) "$mins min" else "$mins mnt"
    }
}
