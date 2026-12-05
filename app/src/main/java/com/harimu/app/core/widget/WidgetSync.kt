package com.harimu.app.core.widget

import android.content.Context
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.harimu.app.AppContainer
import com.harimu.app.HariMuApp
import com.harimu.app.core.jobs.ToolJobWorker
import com.harimu.app.core.toolapi.ToolRegistry
import com.harimu.app.feature.widget.JobsWidget
import com.harimu.app.feature.widget.PrayerWidget
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** Hasil baca jadwal sholat untuk satu sinkronisasi. */
sealed interface PrayerSyncOutcome {
    /** Belum ada kota yang diingat — widget sholat menampilkan empty state (kunci lama DIHAPUS). */
    data object NoCity : PrayerSyncOutcome

    /** Jadwal berhasil dibaca (dari cache DAILY / jaringan bila cache basi). */
    data class Available(val state: PrayerWidgetState) : PrayerSyncOutcome

    /** Baca gagal (luring + tanpa cache, dsb.) — kunci lama DIBIARKAN (state lama tetap tampil). */
    data object KeepPrevious : PrayerSyncOutcome
}

/** Sinkronisasi widget layar utama (Glance, G2-C). */
object WidgetSync {
    const val PERIODIC_UNIQUE_NAME = "harimu_widget_sync"
    const val ONCE_UNIQUE_NAME = "harimu_widget_sync_once"
    const val KEY_PERIODIC = "periodic"

    /** Sinkronisasi berkala tiap 15 menit (minimum WorkManager) — dijadwalkan sekali saat aplikasi mulai. */
    fun schedulePeriodic(context: Context) {
        runCatching {
            val request = PeriodicWorkRequestBuilder<WidgetSyncWorker>(15, TimeUnit.MINUTES)
                .setInputData(workDataOf(KEY_PERIODIC to true))
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_UNIQUE_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }

    /**
     * Minta satu sinkronisasi segera (best-effort). Aman dipanggil dari alur
     * job/aplikasi: `KEEP` membuat panggilan berulang menjadi no-op bila
     * sudah ada yang antre, dan `runCatching` menjaga widget tidak pernah
     * menggagalkan operasi utama (mis. WorkManager belum ter-init di test).
     */
    fun request(context: Context) {
        runCatching {
            val request = OneTimeWorkRequestBuilder<WidgetSyncWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                ONCE_UNIQUE_NAME,
                ExistingWorkPolicy.KEEP,
                request
            )
        }
    }
}

/** Worker sinkronisasi widget — baca data nyata lalu dorong ke state Glance. Tidak pernah gagal keras: sync yang gagal dibiarkan untuk siklus berikutnya (widget tetap menampilkan data terakhir + stempel waktunya). */
class WidgetSyncWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        // Pembersihan sendiri: bila tidak ada satu pun widget terpasang,
        // rantai berkala dibatalkan (tidak ada gunanya membangunkan aplikasi
        // tiap 15 menit); widget baru menjadwalkan ulang lewat onCreate.
        if (inputData.getBoolean(WidgetSync.KEY_PERIODIC, false) && !hasAnyWidget(applicationContext)) {
            WorkManager.getInstance(applicationContext).cancelUniqueWork(WidgetSync.PERIODIC_UNIQUE_NAME)
            return Result.success()
        }
        runCatching { syncAllWidgets(applicationContext) }
        return Result.success()
    }

    private suspend fun hasAnyWidget(context: Context): Boolean {
        val manager = GlanceAppWidgetManager(context)
        return manager.getGlanceIds(PrayerWidget::class.java).isNotEmpty() ||
            manager.getGlanceIds(JobsWidget::class.java).isNotEmpty()
    }
}

/** Baca kedua seksi dari container lalu dorong ke widget yang terpasang (bila tidak ada widget terpasang, tidak ada yang dilakukan). */
suspend fun syncAllWidgets(context: Context) {
    val app = context.applicationContext as? HariMuApp ?: return
    val container = app.container
    val now = LocalDateTime.now()
    val prayer = runCatching { buildPrayerSnapshot(container, now) }.getOrDefault(PrayerSyncOutcome.KeepPrevious)
    val jobs = runCatching { buildJobsSnapshot(container) }.getOrNull()
    pushWidgetState(context, prayer, jobs, System.currentTimeMillis())
}

/** Baca jadwal sholat kota terakhir (cache DAILY; jaringan hanya bila cache basi). */
suspend fun buildPrayerSnapshot(container: AppContainer, now: LocalDateTime): PrayerSyncOutcome {
    val city = container.settings.prayerLastCity().trim()
    if (city.isBlank()) return PrayerSyncOutcome.NoCity
    val schedule = container.prayerTimes.loadDetailed(city, now.toLocalDate()).getOrNull()?.value
        ?: return PrayerSyncOutcome.KeepPrevious
    val state = buildPrayerWidgetState(
        schedule = schedule,
        city = city,
        isEnglish = container.settings.current().isEnglish,
        now = now
    ) ?: return PrayerSyncOutcome.KeepPrevious
    return PrayerSyncOutcome.Available(state)
}

/** Baca job aktif + job terakhir selesai + favorit dari Room. */
suspend fun buildJobsSnapshot(container: AppContainer): JobsWidgetState {
    val db = container.database
    val isEnglish = container.settings.current().isEnglish
    val active = db.jobDao().getPendingOrRunning()
        .filter { ToolJobWorker.isActiveStatus(it.status) }
        .map { JobSummary(it.toolTitle, it.status, it.progressPercent) }
    val lastFinished = db.jobDao().getLatestFinishedOnce()
        ?.let { JobSummary(it.toolTitle, it.status, it.progressPercent) }
    val favorites = db.favoriteDao().getAllOnce()
        .mapNotNull { fav ->
            ToolRegistry.findById(fav.toolId)?.let { FavoriteShortcut(fav.toolId, it.title(isEnglish)) }
        }
    return buildJobsWidgetState(active, lastFinished, favorites, isEnglish)
}

/**
 * Dorong state ke widget yang terpasang. Seksi yang gagal dibaca (`KeepPrevious` /
 * `jobs == null`) TIDAK disentuh — kuncinya dibiarkan, dan `update()` tidak
 * dipanggil untuk widget itu. Seksi `NoCity` menghapus kunci sholat supaya
 * widget menampilkan empty state, bukan data basi kota yang sudah tidak diingat.
 */
suspend fun pushWidgetState(
    context: Context,
    prayer: PrayerSyncOutcome,
    jobs: JobsWidgetState?,
    updatedAtMillis: Long
) {
    val manager = GlanceAppWidgetManager(context)
    for (glanceId in manager.getGlanceIds(PrayerWidget::class.java)) {
        when (prayer) {
            is PrayerSyncOutcome.Available -> {
                val map = prayer.state.copy(updatedAtMillis = updatedAtMillis).toMap()
                updateAppWidgetState(context, glanceId) { prefs ->
                    map.forEach { (key, value) -> prefs[stringPreferencesKey(key)] = value }
                }
                PrayerWidget().update(context, glanceId)
            }

            PrayerSyncOutcome.NoCity -> {
                updateAppWidgetState(context, glanceId) { prefs ->
                    listOf(
                        WidgetKeys.PRAYER_SLOT,
                        WidgetKeys.PRAYER_EPOCH,
                        WidgetKeys.PRAYER_TOMORROW,
                        WidgetKeys.PRAYER_CITY,
                        WidgetKeys.PRAYER_UPDATED_AT
                    ).forEach { prefs.remove(stringPreferencesKey(it)) }
                }
                PrayerWidget().update(context, glanceId)
            }

            PrayerSyncOutcome.KeepPrevious -> {
                // Biarkan — state lama tetap tampil dengan stempel waktunya.
            }
        }
    }
    if (jobs != null) {
        val map = jobs.copy(updatedAtMillis = updatedAtMillis).toMap()
        for (glanceId in manager.getGlanceIds(JobsWidget::class.java)) {
            updateAppWidgetState(context, glanceId) { prefs ->
                map.forEach { (key, value) -> prefs[stringPreferencesKey(key)] = value }
            }
            JobsWidget().update(context, glanceId)
        }
    }
}
