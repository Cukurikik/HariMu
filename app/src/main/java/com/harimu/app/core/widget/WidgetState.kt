package com.harimu.app.core.widget

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.harimu.app.core.prayer.PrayerSchedule
import com.harimu.app.core.prayer.PrayerSlot
import com.harimu.app.core.prayer.formatCountdownMinutes
import com.harimu.app.core.prayer.nextPrayer
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * State murni kedua widget layar utama (Glance, G2-C) + builder dan
 * encode/decode-nya. Modul ini TIDAK mengenal API Glance, Room, atau
 * WorkManager — hanya data + fungsi murni — supaya bisa diuji JVM tanpa
 * Robolectric (lihat `WidgetStateTest`).
 *
 * Aturan kejujuran: widget hanya menampilkan data yang BENAR-BENAR dibaca
 * dari Room/cache aplikasi pada sinkronisasi terakhir. Tidak ada angka
 * karangan: hitung mundur dihitung dari epoch sholat berikutnya yang
 * tersimpan, progres job dari `JobEntity.progressPercent`, dan stempel
 * "Diperbarui HH:mm" menunjukkan kapan sinkronisasi terakhir berhasil.
 * Bila sinkronisasi gagal, seksi itu dibiarkan apa adanya (state lama
 * tetap tampil) — tidak pernah ditimpa kosong.
 */

/** Maksimal jalan pintas tool favorit di widget Job (4 tombol muat di lebar 2 sel). */
const val MAX_FAVORITE_SHORTCUTS = 4

/** Nama kunci state Glance (satu sumber kebenaran — dipakai sync, widget, dan test). */
object WidgetKeys {
    const val PRAYER_SLOT = "prayer_slot"
    const val PRAYER_EPOCH = "prayer_epoch"
    const val PRAYER_TOMORROW = "prayer_tomorrow"
    const val PRAYER_CITY = "prayer_city"
    const val PRAYER_UPDATED_AT = "prayer_updated_at"
    const val JOBS_ACTIVE_COUNT = "jobs_active_count"
    const val JOBS_ACTIVE_TITLE = "jobs_active_title"
    const val JOBS_ACTIVE_PROGRESS = "jobs_active_progress"
    const val JOBS_ACTIVE_STATUS = "jobs_active_status"
    const val JOBS_LAST_TITLE = "jobs_last_title"
    const val JOBS_LAST_STATUS = "jobs_last_status"

    /** Entri `toolId\u001Fjudul`, dipisah `\n` (judul disanitasi dari `\n`/`\u001F` saat encode). */
    const val JOBS_FAVORITES = "jobs_favorites"
    const val JOBS_UPDATED_AT = "jobs_updated_at"
}

/** Label slot sholat — SAMA dengan `PrayerTimesScreen.kt` (inline di layar). */
fun prayerSlotLabel(slot: PrayerSlot, isEnglish: Boolean): String = when (slot) {
    PrayerSlot.IMSAK -> "Imsak"
    PrayerSlot.SUBUH -> if (isEnglish) "Fajr" else "Subuh"
    PrayerSlot.TERBIT -> if (isEnglish) "Sunrise" else "Terbit"
    PrayerSlot.DHUHA -> if (isEnglish) "Duha" else "Dhuha"
    PrayerSlot.DZUHUR -> if (isEnglish) "Dhuhr" else "Dzuhur"
    PrayerSlot.ASHAR -> if (isEnglish) "Asr" else "Ashar"
    PrayerSlot.MAGHRIB -> "Maghrib"
    PrayerSlot.ISYA -> if (isEnglish) "Isha" else "Isya"
}

/** Label status job — kata yang sama dengan status `ToolJobWorker` (ID/EN). */
fun jobStatusLabel(status: String, isEnglish: Boolean): String = when (status) {
    "RUNNING" -> if (isEnglish) "Running" else "Berjalan"
    "QUEUED" -> if (isEnglish) "Queued" else "Antre"
    "PREPARING" -> if (isEnglish) "Preparing" else "Menyiapkan"
    "SUCCEEDED" -> if (isEnglish) "Done" else "Selesai"
    "FAILED" -> if (isEnglish) "Failed" else "Gagal"
    "CANCELLED" -> if (isEnglish) "Cancelled" else "Dibatalkan"
    "INTERRUPTED" -> if (isEnglish) "Interrupted" else "Terhenti"
    else -> status
}

/** State widget Sholat Berikutnya. `isEnglish` disimpan di state agar label slot konsisten dengan setelan bahasa aplikasi (bukan locale perangkat). */
data class PrayerWidgetState(
    val slot: PrayerSlot,
    /** Epoch millis waktu sholat berikutnya (zona perangkat). */
    val nextEpochMillis: Long,
    val isTomorrow: Boolean,
    val city: String,
    val isEnglish: Boolean,
    /** Epoch millis sinkronisasi terakhir yang berhasil mengisi state ini. */
    val updatedAtMillis: Long
)

/**
 * Sholat berikutnya dari [schedule] pada [now]. Null bila tidak ada satu pun
 * slot yang bisa di-parse (jadwal rusak/kosong). Jadwal yang dipakai sync
 * selalu jadwal tanggal [now] (lihat `WidgetSync`), jadi epoch yang
 * dihasilkan selalu untuk hari ini — atau besok bila semua slot sudah lewat.
 */
fun buildPrayerWidgetState(
    schedule: PrayerSchedule,
    city: String,
    isEnglish: Boolean,
    now: LocalDateTime = LocalDateTime.now(),
    updatedAtMillis: Long = System.currentTimeMillis()
): PrayerWidgetState? {
    val next = nextPrayer(schedule, now.toLocalTime()) ?: return null
    val date = if (next.isTomorrow) now.toLocalDate().plusDays(1) else now.toLocalDate()
    val epoch = date.atTime(next.time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    return PrayerWidgetState(next.slot, epoch, next.isTomorrow, city, isEnglish, updatedAtMillis)
}

/** Menit dari [nowMillis] ke waktu sholat; negatif bila sudah lewat (widget tidak boleh menampilkannya). */
fun minutesUntilPrayer(state: PrayerWidgetState, nowMillis: Long = System.currentTimeMillis()): Long =
    (state.nextEpochMillis - nowMillis) / 60_000L

/** Teks hitung mundur ("2 j 14 mnt" / "2 h 14 min"), dihitung SAAT komposisi — bukan saat sync — supaya segar di setiap update widget. */
fun countdownText(state: PrayerWidgetState, nowMillis: Long = System.currentTimeMillis()): String =
    formatCountdownMinutes(minutesUntilPrayer(state, nowMillis).coerceAtLeast(0), state.isEnglish)

/** Teks jam sholat ("12:04") dari epoch yang tersimpan. */
fun prayerTimeText(state: PrayerWidgetState): String {
    val time = LocalDateTime.ofInstant(Instant.ofEpochMilli(state.nextEpochMillis), ZoneId.systemDefault())
        .toLocalTime()
    return time.format(DateTimeFormatter.ofPattern("H:mm"))
}

/** Teks "Diperbarui HH:mm" ("HH:mm" saja — kata "Diperbarui/Updated" dari strings.xml di widget). */
fun formatUpdatedAt(epochMillis: Long): String {
    val time = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), ZoneId.systemDefault()).toLocalTime()
    return time.format(DateTimeFormatter.ofPattern("HH:mm"))
}

/** Ringkasan minimal satu job untuk widget (dipetakan dari `JobEntity` di `WidgetSync`, bukan Room di sini). */
data class JobSummary(val toolTitle: String, val status: String, val progressPercent: Int)

/** Satu jalan pintas tool favorit di widget Job. */
data class FavoriteShortcut(val toolId: String, val title: String)

/** State widget Job Berjalan. */
data class JobsWidgetState(
    val activeCount: Int,
    val activeTitle: String?,
    val activeProgress: Int,
    val activeStatus: String?,
    val lastFinishedTitle: String?,
    val lastFinishedStatus: String?,
    val favorites: List<FavoriteShortcut>,
    val isEnglish: Boolean,
    /** Epoch millis sinkronisasi terakhir yang berhasil mengisi state ini. */
    val updatedAtMillis: Long
)

/**
 * Job utama yang ditampilkan = job RUNNING tertua bila ada, kalau tidak job
 * aktif tertua (QUEUED/PREPARING). Progres dijepit 0..100. Favorit dipotong
 * ke [MAX_FAVORITE_SHORTCUTS].
 */
fun buildJobsWidgetState(
    activeJobs: List<JobSummary>,
    lastFinished: JobSummary?,
    favorites: List<FavoriteShortcut>,
    isEnglish: Boolean,
    updatedAtMillis: Long = System.currentTimeMillis()
): JobsWidgetState {
    val primary = activeJobs.firstOrNull { it.status == "RUNNING" } ?: activeJobs.firstOrNull()
    return JobsWidgetState(
        activeCount = activeJobs.size,
        activeTitle = primary?.toolTitle,
        activeProgress = primary?.progressPercent?.coerceIn(0, 100) ?: 0,
        activeStatus = primary?.status,
        lastFinishedTitle = lastFinished?.toolTitle,
        lastFinishedStatus = lastFinished?.status,
        favorites = favorites.take(MAX_FAVORITE_SHORTCUTS),
        isEnglish = isEnglish,
        updatedAtMillis = updatedAtMillis
    )
}

// ---- Encode / decode: Map<String, String> (murni JVM; Glance Preferences hanya salinan map ini) ----

fun PrayerWidgetState.toMap(): Map<String, String> = mapOf(
    WidgetKeys.PRAYER_SLOT to slot.name,
    WidgetKeys.PRAYER_EPOCH to nextEpochMillis.toString(),
    WidgetKeys.PRAYER_TOMORROW to isTomorrow.toString(),
    WidgetKeys.PRAYER_CITY to city,
    WidgetKeys.PRAYER_UPDATED_AT to updatedAtMillis.toString()
)

fun Map<String, String>.toPrayerWidgetState(isEnglish: Boolean): PrayerWidgetState? {
    val slot = get(WidgetKeys.PRAYER_SLOT)?.let { runCatching { PrayerSlot.valueOf(it) }.getOrNull() }
        ?: return null
    val epoch = get(WidgetKeys.PRAYER_EPOCH)?.toLongOrNull() ?: return null
    val tomorrow = get(WidgetKeys.PRAYER_TOMORROW)?.toBooleanStrictOrNull() ?: false
    val city = get(WidgetKeys.PRAYER_CITY).orEmpty()
    val updatedAt = get(WidgetKeys.PRAYER_UPDATED_AT)?.toLongOrNull() ?: 0L
    return PrayerWidgetState(slot, epoch, tomorrow, city, isEnglish, updatedAt)
}

fun JobsWidgetState.toMap(): Map<String, String> {
    val map = mutableMapOf(
        WidgetKeys.JOBS_ACTIVE_COUNT to activeCount.toString(),
        WidgetKeys.JOBS_ACTIVE_PROGRESS to activeProgress.toString(),
        WidgetKeys.JOBS_UPDATED_AT to updatedAtMillis.toString()
    )
    activeTitle?.let { map[WidgetKeys.JOBS_ACTIVE_TITLE] = it }
    activeStatus?.let { map[WidgetKeys.JOBS_ACTIVE_STATUS] = it }
    lastFinishedTitle?.let { map[WidgetKeys.JOBS_LAST_TITLE] = it }
    lastFinishedStatus?.let { map[WidgetKeys.JOBS_LAST_STATUS] = it }
    if (favorites.isNotEmpty()) {
        map[WidgetKeys.JOBS_FAVORITES] = favorites.joinToString("\n") { shortcut ->
            val safeTitle = shortcut.title.replace('\n', ' ').replace('\u001F', ' ')
            "${shortcut.toolId}\u001F$safeTitle"
        }
    }
    return map
}

fun Map<String, String>.toJobsWidgetState(isEnglish: Boolean): JobsWidgetState {
    val favorites = get(WidgetKeys.JOBS_FAVORITES).orEmpty().split("\n")
        .filter { it.isNotBlank() }
        .mapNotNull { line ->
            val parts = line.split("\u001F")
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                FavoriteShortcut(parts[0], parts[1])
            } else {
                null
            }
        }.take(MAX_FAVORITE_SHORTCUTS)
    return JobsWidgetState(
        activeCount = get(WidgetKeys.JOBS_ACTIVE_COUNT)?.toIntOrNull() ?: 0,
        activeTitle = get(WidgetKeys.JOBS_ACTIVE_TITLE)?.takeIf { it.isNotBlank() },
        activeProgress = get(WidgetKeys.JOBS_ACTIVE_PROGRESS)?.toIntOrNull()?.coerceIn(0, 100) ?: 0,
        activeStatus = get(WidgetKeys.JOBS_ACTIVE_STATUS)?.takeIf { it.isNotBlank() },
        lastFinishedTitle = get(WidgetKeys.JOBS_LAST_TITLE)?.takeIf { it.isNotBlank() },
        lastFinishedStatus = get(WidgetKeys.JOBS_LAST_STATUS)?.takeIf { it.isNotBlank() },
        favorites = favorites,
        isEnglish = isEnglish,
        updatedAtMillis = get(WidgetKeys.JOBS_UPDATED_AT)?.toLongOrNull() ?: 0L
    )
}

/** Baca kunci-kunci yang dikenal dari state Glance menjadi map (kunci tak dikenal diabaikan). */
fun Preferences.readWidgetMap(keys: List<String>): Map<String, String> {
    val map = mutableMapOf<String, String>()
    for (key in keys) {
        this[stringPreferencesKey(key)]?.let { map[key] = it }
    }
    return map
}
