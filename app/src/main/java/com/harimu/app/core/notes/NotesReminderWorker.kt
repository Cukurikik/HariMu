package com.harimu.app.core.notes

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.harimu.app.R
import com.harimu.app.core.data.AppDatabase

/**
 * Worker pengingat todo (G2-I, S-2) — satu [androidx.work.OneTimeWorkRequest]
 * unik per todo, dijadwalkan tepat pada `dueAt` oleh [NotesRepository].
 *
 * Idempotent dan aman diulang OS: sebelum memberi notifikasi, baris todo
 * dibaca ulang dari Room — bila todo sudah selesai / dihapus / pengingat
 * dimatikan / tenggat diubah, worker diam (sukses tanpa notifikasi). Worker
 * TIDAK pernah membuat data; hanya membaca satu baris lalu memberi
 * notifikasi lokal. Tanpa jaringan, tanpa akun.
 *
 * Izin `POST_NOTIFICATIONS` (API 33+) diminta layar tepat saat pengguna
 * menyalakan pengingat; bila ditolak, todo tetap tersimpan tetapi
 * notifikasi tidak muncul (dicatat jujur di layar).
 */
class NotesReminderWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val todoId = inputData.getLong(KEY_TODO_ID, -1L)
        if (todoId < 0) return Result.success()
        val database = AppDatabase.create(applicationContext)
        try {
            val todo = database.todosDao().getById(todoId) ?: return Result.success()
            if (!shouldNotify(todo, System.currentTimeMillis())) return Result.success()
            postReminderNotification(applicationContext, todo)
            return Result.success()
        } finally {
            database.close()
        }
    }

    private fun postReminderNotification(context: Context, todo: TodoEntity) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notes_reminder_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notes_reminder_channel_desc)
            }
            manager.createNotificationChannel(channel)
        }
        val launchIntent: PendingIntent? = context.packageManager
            .getLaunchIntentForPackage(context.packageName)
            ?.let { intent ->
                PendingIntent.getActivity(
                    context,
                    todo.id.toInt(),
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle(todo.title)
            .setContentText(context.getString(R.string.notes_reminder_text, todo.title))
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setAutoCancel(true)
            .setContentIntent(launchIntent)
            .build()
        manager.notify(NOTIFICATION_ID_BASE + todo.id.toInt(), notification)
    }

    companion object {
        const val TAG = "notes-reminder"
        const val KEY_TODO_ID = "todo_id"
        const val CHANNEL_ID = "harimu_notes"

        /** Basis ID notifikasi — ditambah id todo agar tiap pengingat unik. */
        const val NOTIFICATION_ID_BASE = 40_000

        fun uniqueWorkName(todoId: Long): String = "notes-reminder-$todoId"

        /**
         * Keputusan murni JVM: beri notifikasi hanya bila todo belum selesai,
         * pengingat menyala, tenggat terisi, dan tenggat sudah lewat.
         */
        fun shouldNotify(todo: TodoEntity, nowMillis: Long): Boolean =
            !todo.done && todo.remind && todo.dueAt != null && todo.dueAt <= nowMillis
    }
}
