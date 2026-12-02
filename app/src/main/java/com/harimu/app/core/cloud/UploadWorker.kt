package com.harimu.app.core.cloud

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.harimu.app.HariMuApp
import com.harimu.app.R
import com.harimu.app.core.jobs.ToolJobWorker

/**
 * Worker unggah antrean cloud (F-12, C-15-A): menjalankan satu tugas [UploadQueue]
 * di luar proses UI, dijadwalkan sebagai kerja unik per tugas
 * (`UploadWork-<taskId>`, KEEP) dengan `Constraints(CONNECTED)`.
 *
 * Worker ini adaptor tipis: logika retry per tugas (2s/8s/30s, maks 3x)
 * tinggal di [UploadQueue.processOne]; Worker hanya menerjemahkan hasilnya
 * ke [Result] dan menampilkan notifikasi foreground (channel `harimu_jobs`,
 * sama seperti [ToolJobWorker]).
 *
 * Batas jujur: bila proses mati di tengah unggah, tugas tetap RUNNING di
 * `queue.json`; worker berikutnya mengklaimnya sendiri via
 * [UploadQueue.claimStale] (Fase 13) dan memproses ulang. [UploadQueue.recoverStaleRunning]
 * tetap menjadi jalur startup. Penjadwalan ulang dapat menduplikasi unggahan
 * pada provider yang tidak idempotent (Drive, Dropbox, REST kustom);
 * S3 PUT dengan key yang sama menimpa.
 */
class UploadWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getString(KEY_TASK_ID)
            ?: return Result.failure(workDataOf(KEY_ERROR to "ID tugas unggah tidak ada"))
        val app = applicationContext as? HariMuApp
        val queue = app?.container?.uploadQueue ?: UploadQueue(applicationContext)
        val cloudStore = app?.container?.cloudStore ?: CloudCredentialStore(applicationContext)

        val task = queue.snapshot().firstOrNull { it.id == taskId }
            ?: return Result.failure(workDataOf(KEY_ERROR to "Tugas unggah tidak ditemukan"))
        if (task.status == UploadStatus.DONE) return Result.success()
        if (task.status == UploadStatus.RUNNING) {
            // Fase 13: RUNNING bisa jadi yatim (proses mati) — klaim dulu.
            // Klaim gagal hanya bila unggahan masih hidup di instance ini;
            // saat itu retry adalah jawaban yang benar.
            if (!queue.claimStale(taskId)) return Result.retry()
        }
        if (task.status == UploadStatus.FAILED && task.attempts >= UploadRetryPolicy.MAX_ATTEMPTS) {
            return Result.failure(workDataOf(KEY_ERROR to task.lastError))
        }

        runCatching {
            setForeground(createForegroundInfo(taskId, task.displayName))
        }
        val finished = queue.processOne(
            taskId = taskId,
            configProvider = { cloudStore.load() },
            persistConfig = { cloudStore.save(it) }
        ) ?: return Result.failure(workDataOf(KEY_ERROR to "Tugas unggah dihapus saat berjalan"))
        return if (finished.status == UploadStatus.DONE) {
            Result.success(workDataOf(KEY_REMOTE_URL to finished.remoteUrl))
        } else {
            Result.failure(workDataOf(KEY_ERROR to finished.lastError.ifBlank { "Unggah gagal" }))
        }
    }

    private fun createForegroundInfo(taskId: String, displayName: String): ForegroundInfo {
        ensureNotificationChannel()
        val notificationId = (taskId.hashCode() and 0x7FFFFFFF).coerceAtLeast(1001)
        val notification = NotificationCompat.Builder(applicationContext, ToolJobWorker.CHANNEL_ID)
            .setContentTitle(applicationContext.getString(R.string.job_notif_title, displayName))
            .setContentText(applicationContext.getString(R.string.job_upload_status_running))
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, 0, true)
            .build()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(notificationId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(notificationId, notification)
        }
    }

    private fun ensureNotificationChannel() {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (manager.getNotificationChannel(ToolJobWorker.CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                ToolJobWorker.CHANNEL_ID,
                applicationContext.getString(R.string.job_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = applicationContext.getString(R.string.job_channel_desc)
            }
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val KEY_TASK_ID = "task_id"
        const val KEY_ERROR = "error"
        const val KEY_REMOTE_URL = "remote_url"
        const val TAG_UPLOAD = "harimu_upload"
    }
}
