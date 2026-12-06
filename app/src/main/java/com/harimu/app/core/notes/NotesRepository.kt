package com.harimu.app.core.notes

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.harimu.app.core.data.AppDatabase
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/**
 * Penjadwal pengingat todo — dipisah sebagai interface agar repository bisa
 * diuji tanpa WorkManager sungguhan (test memakai fake pencatat panggilan).
 */
interface NotesReminderScheduler {
    fun schedule(todoId: Long, dueAtMillis: Long, nowMillis: Long = System.currentTimeMillis())
    fun cancel(todoId: Long)
}

/** Implementasi nyata: satu [androidx.work.OneTimeWorkRequest] unik per todo. */
class WorkManagerNotesReminderScheduler(private val context: Context) : NotesReminderScheduler {
    override fun schedule(todoId: Long, dueAtMillis: Long, nowMillis: Long) {
        val delay = reminderDelayMillis(dueAtMillis, nowMillis)
        val request = OneTimeWorkRequestBuilder<NotesReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(NotesReminderWorker.KEY_TODO_ID to todoId))
            .addTag(NotesReminderWorker.TAG)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            NotesReminderWorker.uniqueWorkName(todoId),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    override fun cancel(todoId: Long) {
        WorkManager.getInstance(context)
            .cancelUniqueWork(NotesReminderWorker.uniqueWorkName(todoId))
    }
}

/** Jeda pengingat (ms) — murni JVM, diuji tanpa WorkManager. */
fun reminderDelayMillis(dueAtMillis: Long, nowMillis: Long): Long = (dueAtMillis - nowMillis).coerceAtLeast(0L)

/**
 * Repository Catatan & Todo (G2-I, S-2) — sumber kebenaran tunggal adalah
 * Room lokal; tidak ada sinkronisasi jaringan.
 *
 * Aturan pengingat (ditegakkan di sini, bukan di layar): pengingat dijadwalkan
 * hanya bila todo belum selesai DAN `remind` true DAN `dueAt` terisi DAN
 * `dueAt` masih di masa depan. Setiap perubahan yang membatalkan syarat itu
 * (selesai, hapus, matikan pengingat, tenggat lewat) membatalkan work unik
 * terkait — tidak pernah ada pengingat basi.
 */
class NotesRepository(private val database: AppDatabase, private val scheduler: NotesReminderScheduler) {
    fun observeNotes(): Flow<List<NoteEntity>> = database.notesDao().observeAll()

    fun observeTodos(): Flow<List<TodoEntity>> = database.todosDao().observeAll()

    /** Foto sekali jalan (untuk test dan pemakaian non-UI) dari Flow observasi. */
    suspend fun notes(): List<NoteEntity> = observeNotes().first()

    /** Foto sekali jalan (untuk test dan pemakaian non-UI) dari Flow observasi. */
    suspend fun todos(): List<TodoEntity> = observeTodos().first()

    suspend fun addNote(title: String, body: String): Long {
        val cleanTitle = requireNonBlankTitle(title)
        val now = System.currentTimeMillis()
        return database.notesDao().insert(
            NoteEntity(title = cleanTitle, body = body, createdAt = now, updatedAt = now)
        )
    }

    suspend fun updateNote(note: NoteEntity) {
        val cleanTitle = requireNonBlankTitle(note.title)
        database.notesDao().update(
            note.copy(title = cleanTitle, updatedAt = System.currentTimeMillis())
        )
    }

    suspend fun toggleNotePin(id: Long, pinned: Boolean) {
        val note = database.notesDao().getById(id) ?: return
        database.notesDao().update(
            note.copy(pinned = pinned, updatedAt = System.currentTimeMillis())
        )
    }

    suspend fun deleteNote(id: Long) {
        database.notesDao().deleteById(id)
    }

    suspend fun addTodo(
        title: String,
        detail: String = "",
        dueAt: Long? = null,
        remind: Boolean = false,
        priority: Int = 1
    ): Long {
        val cleanTitle = requireNonBlankTitle(title)
        val now = System.currentTimeMillis()
        val id = database.todosDao().insert(
            TodoEntity(
                title = cleanTitle,
                detail = detail,
                dueAt = dueAt,
                remind = remind,
                priority = priority.coerceIn(0, 2),
                createdAt = now,
                updatedAt = now
            )
        )
        syncReminder(id)
        return id
    }

    suspend fun updateTodo(todo: TodoEntity) {
        val cleanTitle = requireNonBlankTitle(todo.title)
        val updated = todo.copy(
            title = cleanTitle,
            priority = todo.priority.coerceIn(0, 2),
            updatedAt = System.currentTimeMillis()
        )
        database.todosDao().update(updated)
        syncReminder(updated.id)
    }

    suspend fun setTodoDone(id: Long, done: Boolean) {
        val todo = database.todosDao().getById(id) ?: return
        val now = System.currentTimeMillis()
        database.todosDao().update(
            todo.copy(done = done, completedAt = if (done) now else null, updatedAt = now)
        )
        syncReminder(id)
    }

    suspend fun deleteTodo(id: Long) {
        database.todosDao().deleteById(id)
        scheduler.cancel(id)
    }

    /** Baca ulang baris lalu jadwalkan/batalkan sesuai syarat — idempotent. */
    suspend fun syncReminder(todoId: Long) {
        val todo = database.todosDao().getById(todoId) ?: return
        val now = System.currentTimeMillis()
        if (!todo.done && todo.remind && todo.dueAt != null && todo.dueAt > now) {
            scheduler.schedule(todoId, todo.dueAt, now)
        } else {
            scheduler.cancel(todoId)
        }
    }

    private fun requireNonBlankTitle(title: String): String {
        val clean = title.trim()
        require(clean.isNotEmpty()) { "Judul tidak boleh kosong" }
        return clean
    }
}
