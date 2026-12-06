package com.harimu.app

import android.app.NotificationManager
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.harimu.app.core.data.AppDatabase
import com.harimu.app.core.notes.NotesReminderScheduler
import com.harimu.app.core.notes.NotesReminderWorker
import com.harimu.app.core.notes.NotesRepository
import com.harimu.app.core.notes.reminderDelayMillis
import com.harimu.app.core.toolapi.DedicatedScreenRoute
import com.harimu.app.core.toolapi.ToolGroup
import com.harimu.app.core.toolapi.ToolRegistry
import com.harimu.app.feature.studios.NotesTodosViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/**
 * Test G2-I untuk Catatan & Todo Lokal (PRD-01, grup PRODUKTIVITAS):
 * CRUD Room, aturan pengingat WorkManager, pekerja pengingat, ViewModel,
 * dan registrasi tool. Tanpa jaringan, tanpa akun.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class NotesTodosTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: NotesRepository
    private lateinit var scheduler: RecordingScheduler

    private class RecordingScheduler : NotesReminderScheduler {
        val scheduled = mutableListOf<Pair<Long, Long>>()
        val cancelled = mutableListOf<Long>()

        override fun schedule(todoId: Long, dueAtMillis: Long, nowMillis: Long) {
            scheduled.add(todoId to dueAtMillis)
        }

        override fun cancel(todoId: Long) {
            cancelled.add(todoId)
        }
    }

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        scheduler = RecordingScheduler()
        repository = NotesRepository(db, scheduler)
    }

    @After
    fun tearDown() {
        db.close()
    }

    // ---- Catatan: CRUD ----

    @Test
    fun note_addAndReadBack() = runBlocking {
        val id = repository.addNote("Belanja", "Telur, susu")
        val notes = repository.notes()
        assertEquals(1, notes.size)
        assertEquals(id, notes.first().id)
        assertEquals("Belanja", notes.first().title)
        assertEquals("Telur, susu", notes.first().body)
        assertFalse(notes.first().pinned)
    }

    @Test
    fun note_blankTitleThrows() = runBlocking {
        try {
            repository.addNote("   ", "isi")
            throw AssertionError("seharusnya melempar IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("Judul"))
        }
        assertTrue(repository.notes().isEmpty())
    }

    @Test
    fun note_updateChangesTitleAndBody() = runBlocking {
        repository.addNote("Lama", "isi lama")
        val note = repository.notes().first()
        repository.updateNote(note.copy(title = "Baru", body = "isi baru"))
        val updated = repository.notes().first()
        assertEquals("Baru", updated.title)
        assertEquals("isi baru", updated.body)
    }

    @Test
    fun note_deleteRemovesRow() = runBlocking {
        val id = repository.addNote("Hapus saya", "")
        repository.deleteNote(id)
        assertTrue(repository.notes().isEmpty())
    }

    @Test
    fun note_pinnedFirstThenUpdatedAtDesc() = runBlocking {
        val first = repository.addNote("A", "")
        val second = repository.addNote("B", "")
        val third = repository.addNote("C", "")
        repository.toggleNotePin(second, true)
        // Sentuh C sesudah pin agar updatedAt-nya deterministik lebih baru dari A.
        repository.updateNote(repository.notes().first { it.id == third }.copy(body = "disentuh"))
        val titles = repository.notes().map { it.title }
        assertEquals(listOf("B", "C", "A"), titles)
        assertTrue(first > 0 && third > 0)
    }

    @Test
    fun note_togglePin() = runBlocking {
        val id = repository.addNote("Semat", "")
        repository.toggleNotePin(id, true)
        assertTrue(repository.notes().first().pinned)
        repository.toggleNotePin(id, false)
        assertFalse(repository.notes().first().pinned)
    }

    // ---- Todo: CRUD + pengingat ----

    @Test
    fun todo_addAndReadBack() = runBlocking {
        val id = repository.addTodo("Bayar listrik", "sebelum tanggal 20", null, false, 1)
        val todos = repository.todos()
        assertEquals(1, todos.size)
        assertEquals(id, todos.first().id)
        assertEquals("Bayar listrik", todos.first().title)
        assertEquals(1, todos.first().priority)
        assertFalse(todos.first().done)
        assertNull(todos.first().completedAt)
    }

    @Test
    fun todo_blankTitleThrows() = runBlocking {
        try {
            repository.addTodo("", "", null, false, 1)
            throw AssertionError("seharusnya melempar IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("Judul"))
        }
        assertTrue(repository.todos().isEmpty())
    }

    @Test
    fun todo_toggleDone_setsCompletedAtAndCancelsReminder() = runBlocking {
        val due = System.currentTimeMillis() + 3_600_000L
        val id = repository.addTodo("Lari pagi", "", due, true, 0)
        assertEquals(listOf(id to due), scheduler.scheduled)
        repository.setTodoDone(id, true)
        val todo = repository.todos().first()
        assertTrue(todo.done)
        assertNotNull(todo.completedAt)
        assertEquals(listOf(id), scheduler.cancelled)
    }

    @Test
    fun todo_toggleDoneBackToUndone_clearsCompletedAt() = runBlocking {
        val id = repository.addTodo("Baca", "", null, false, 2)
        repository.setTodoDone(id, true)
        assertNotNull(repository.todos().first().completedAt)
        repository.setTodoDone(id, false)
        val todo = repository.todos().first()
        assertFalse(todo.done)
        assertNull(todo.completedAt)
    }

    @Test
    fun todo_deleteCancelsReminder() = runBlocking {
        val due = System.currentTimeMillis() + 3_600_000L
        val id = repository.addTodo("Hapus", "", due, true, 1)
        scheduler.scheduled.clear()
        repository.deleteTodo(id)
        assertTrue(repository.todos().isEmpty())
        assertEquals(listOf(id), scheduler.cancelled)
    }

    @Test
    fun todo_addWithFutureDueAndRemind_schedules() = runBlocking {
        val due = System.currentTimeMillis() + 3_600_000L
        val id = repository.addTodo("Nanti", "", due, true, 1)
        assertEquals(listOf(id to due), scheduler.scheduled)
    }

    @Test
    fun todo_addWithPastDueAndRemind_doesNotSchedule() = runBlocking {
        val due = System.currentTimeMillis() - 60_000L
        val id = repository.addTodo("Terlambat", "", due, true, 1)
        assertTrue(scheduler.scheduled.isEmpty())
        // Tenggat lewat membatalkan work unik terkait (NotesRepository.syncReminder
        // cabang else -> scheduler.cancel): cancel DITERBITKAN, bukan tidak ada.
        assertEquals(listOf(id), scheduler.cancelled)
    }

    @Test
    fun todo_updateReschedulesWhenDueChanges() = runBlocking {
        val firstDue = System.currentTimeMillis() + 3_600_000L
        val id = repository.addTodo("Ubah", "", firstDue, true, 1)
        val secondDue = System.currentTimeMillis() + 7_200_000L
        val todo = repository.todos().first { it.id == id }
        repository.updateTodo(todo.copy(dueAt = secondDue))
        assertEquals(listOf(id to firstDue, id to secondDue), scheduler.scheduled)
    }

    @Test
    fun todo_updateToNoReminder_cancels() = runBlocking {
        val due = System.currentTimeMillis() + 3_600_000L
        val id = repository.addTodo("Matikan", "", due, true, 1)
        scheduler.scheduled.clear()
        val todo = repository.todos().first { it.id == id }
        repository.updateTodo(todo.copy(remind = false))
        assertTrue(scheduler.scheduled.isEmpty())
        assertEquals(listOf(id), scheduler.cancelled)
    }

    // ---- Fungsi murni: delay + keputusan notifikasi ----

    @Test
    fun reminderDelay_futureIsPositive() {
        assertEquals(60_000L, reminderDelayMillis(1_700_000_000_000L, 1_699_999_940_000L))
    }

    @Test
    fun reminderDelay_pastOrNowIsZero() {
        assertEquals(0L, reminderDelayMillis(1_700_000_000_000L, 1_700_000_000_000L))
        assertEquals(0L, reminderDelayMillis(1_699_999_999_000L, 1_700_000_000_000L))
    }

    @Test
    fun shouldNotify_exactDueNotifies() {
        val todo = com.harimu.app.core.notes.TodoEntity(
            title = "T",
            dueAt = 1000L,
            remind = true,
            done = false
        )
        assertTrue(NotesReminderWorker.shouldNotify(todo, 1000L))
    }

    @Test
    fun shouldNotify_doneNeverNotifies() {
        val todo = com.harimu.app.core.notes.TodoEntity(
            title = "T",
            dueAt = 1000L,
            remind = true,
            done = true
        )
        assertFalse(NotesReminderWorker.shouldNotify(todo, 1000L))
    }

    @Test
    fun shouldNotify_remindOffNeverNotifies() {
        val todo = com.harimu.app.core.notes.TodoEntity(
            title = "T",
            dueAt = 1000L,
            remind = false,
            done = false
        )
        assertFalse(NotesReminderWorker.shouldNotify(todo, 1000L))
    }

    @Test
    fun shouldNotify_futureDueNeverNotifies() {
        val todo = com.harimu.app.core.notes.TodoEntity(
            title = "T",
            dueAt = 2000L,
            remind = true,
            done = false
        )
        assertFalse(NotesReminderWorker.shouldNotify(todo, 1000L))
    }

    @Test
    fun shouldNotify_missingDueNeverNotifies() {
        val todo = com.harimu.app.core.notes.TodoEntity(
            title = "T",
            dueAt = null,
            remind = true,
            done = false
        )
        assertFalse(NotesReminderWorker.shouldNotify(todo, 1000L))
    }

    // ---- Pekerja pengingat (doWork nyata, DB file, ShadowNotificationManager) ----

    @Test
    fun worker_dueTodo_postsNotification() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Context>()
        val fileDb = Room.databaseBuilder(app, AppDatabase::class.java, "harimu.db")
            .allowMainThreadQueries()
            .build()
        val due = System.currentTimeMillis()
        val id = fileDb.todosDao().insert(
            com.harimu.app.core.notes.TodoEntity(
                title = "Bayar tagihan",
                detail = "",
                dueAt = due,
                remind = true,
                done = false,
                priority = 1,
                createdAt = due,
                updatedAt = due,
                completedAt = null
            )
        )
        fileDb.close()
        val worker = TestListenableWorkerBuilder<NotesReminderWorker>(app)
            .setInputData(
                workDataOf(
                    NotesReminderWorker.KEY_TODO_ID to id
                )
            )
            .build()
        val result = worker.doWork()
        assertEquals(ListenableWorker.Result.success(), result)
        val notificationManager =
            app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val posted = Shadows.shadowOf(notificationManager).allNotifications
        assertEquals(1, posted.size)
        assertTrue(
            posted.first().extras.getCharSequence("android.text").toString().contains("Bayar tagihan")
        )
    }

    @Test
    fun worker_doneTodo_postsNothing() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Context>()
        val fileDb = Room.databaseBuilder(app, AppDatabase::class.java, "harimu.db")
            .allowMainThreadQueries()
            .build()
        val due = System.currentTimeMillis()
        val id = fileDb.todosDao().insert(
            com.harimu.app.core.notes.TodoEntity(
                title = "Sudah selesai",
                detail = "",
                dueAt = due,
                remind = true,
                done = true,
                priority = 1,
                createdAt = due,
                updatedAt = due,
                completedAt = due
            )
        )
        fileDb.close()
        val worker = TestListenableWorkerBuilder<NotesReminderWorker>(app)
            .setInputData(
                workDataOf(
                    NotesReminderWorker.KEY_TODO_ID to id
                )
            )
            .build()
        assertEquals(ListenableWorker.Result.success(), worker.doWork())
        val notificationManager =
            app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        assertTrue(Shadows.shadowOf(notificationManager).allNotifications.isEmpty())
    }

    @Test
    fun worker_missingTodo_postsNothing() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Context>()
        val worker = TestListenableWorkerBuilder<NotesReminderWorker>(app)
            .setInputData(
                workDataOf(
                    NotesReminderWorker.KEY_TODO_ID to 9_999_999L
                )
            )
            .build()
        assertEquals(ListenableWorker.Result.success(), worker.doWork())
        val notificationManager =
            app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        assertTrue(Shadows.shadowOf(notificationManager).allNotifications.isEmpty())
    }

    // ---- ViewModel ----

    @Test
    fun viewModel_addToggleDeleteNoteNow() = runBlocking {
        val vm = NotesTodosViewModel(repository)
        val id = vm.addNoteNow("VM", "isi")
        assertEquals("VM", repository.notes().first().title)
        vm.toggleNotePinNow(id, true)
        assertTrue(repository.notes().first().pinned)
        vm.deleteNoteNow(id)
        assertTrue(repository.notes().isEmpty())
    }

    @Test
    fun viewModel_addToggleDeleteTodoNow() = runBlocking {
        val vm = NotesTodosViewModel(repository)
        val due = System.currentTimeMillis() + 3_600_000L
        val id = vm.addTodoNow("VM todo", "", due, true, 2)
        assertEquals("VM todo", repository.todos().first().title)
        assertEquals(listOf(id to due), scheduler.scheduled)
        vm.setTodoDoneNow(id, true)
        assertTrue(repository.todos().first().done)
        vm.deleteTodoNow(id)
        assertTrue(repository.todos().isEmpty())
    }

    // ---- Registrasi tool ----

    @Test
    fun prd01_registeredInProductivityGroupWithoutConsent() {
        val tools = ToolRegistry.allTools
        val prd01 = tools.single { it.id == "PRD-01" }
        assertEquals(ToolGroup.PRODUKTIVITAS, prd01.group)
        assertEquals(DedicatedScreenRoute.NOTES_TODOS, prd01.dedicatedRoute)
        assertFalse(prd01.requiresUploadConsent)
        assertEquals(1, tools.count { it.group == ToolGroup.PRODUKTIVITAS })
        assertEquals(1, tools.count { it.id == "PRD-01" })
    }
}
