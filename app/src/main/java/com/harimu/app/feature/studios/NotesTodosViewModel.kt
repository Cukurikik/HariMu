package com.harimu.app.feature.studios

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harimu.app.core.notes.NoteEntity
import com.harimu.app.core.notes.NotesRepository
import com.harimu.app.core.notes.TodoEntity
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel Catatan & Todo (PRD-01, Gelombang 2-I).
 *
 * Daftar diamati langsung dari Room lewat [NotesRepository] (Flow) sehingga
 * layar selalu mencerminkan isi database tanpa refresh manual. Operasi inti
 * berbentuk `suspend fun …Now()` agar test bisa memanggilnya langsung via
 * `runBlocking` tanpa memompa Main dispatcher; pembungkus `viewModelScope`
 * untuk layar hanya meneruskan dan menampung pesan error.
 *
 * Validasi judul kosong melempar [IllegalArgumentException] dari repository —
 * layar menangkapnya menjadi [UiState.errorMessage]; test mengasert lemparan
 * itu langsung.
 */
class NotesTodosViewModel(
    private val repository: NotesRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    data class UiState(val errorMessage: String? = null)

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    val notes: StateFlow<List<NoteEntity>> = repository.observeNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val todos: StateFlow<List<TodoEntity>> = repository.observeTodos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun clearError() {
        _state.value = UiState()
    }

    suspend fun addNoteNow(title: String, body: String): Long = repository.addNote(title, body)

    suspend fun updateNoteNow(note: NoteEntity) {
        repository.updateNote(note)
    }

    suspend fun toggleNotePinNow(id: Long, pinned: Boolean) {
        repository.toggleNotePin(id, pinned)
    }

    suspend fun deleteNoteNow(id: Long) {
        repository.deleteNote(id)
    }

    suspend fun addTodoNow(
        title: String,
        detail: String = "",
        dueAt: Long? = null,
        remind: Boolean = false,
        priority: Int = 1
    ): Long = repository.addTodo(title, detail, dueAt, remind, priority)

    suspend fun updateTodoNow(todo: TodoEntity) {
        repository.updateTodo(todo)
    }

    suspend fun setTodoDoneNow(id: Long, done: Boolean) {
        repository.setTodoDone(id, done)
    }

    suspend fun deleteTodoNow(id: Long) {
        repository.deleteTodo(id)
    }

    fun addNote(title: String, body: String) {
        viewModelScope.launch(ioDispatcher) {
            runCatching { addNoteNow(title, body) }
                .onFailure { _state.value = UiState(errorMessage = it.message) }
        }
    }

    fun updateNote(note: NoteEntity) {
        viewModelScope.launch(ioDispatcher) {
            runCatching { updateNoteNow(note) }
                .onFailure { _state.value = UiState(errorMessage = it.message) }
        }
    }

    fun toggleNotePin(id: Long, pinned: Boolean) {
        viewModelScope.launch(ioDispatcher) { toggleNotePinNow(id, pinned) }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch(ioDispatcher) { deleteNoteNow(id) }
    }

    fun addTodo(title: String, detail: String = "", dueAt: Long? = null, remind: Boolean = false, priority: Int = 1) {
        viewModelScope.launch(ioDispatcher) {
            runCatching { addTodoNow(title, detail, dueAt, remind, priority) }
                .onFailure { _state.value = UiState(errorMessage = it.message) }
        }
    }

    fun updateTodo(todo: TodoEntity) {
        viewModelScope.launch(ioDispatcher) {
            runCatching { updateTodoNow(todo) }
                .onFailure { _state.value = UiState(errorMessage = it.message) }
        }
    }

    fun setTodoDone(id: Long, done: Boolean) {
        viewModelScope.launch(ioDispatcher) { setTodoDoneNow(id, done) }
    }

    fun deleteTodo(id: Long) {
        viewModelScope.launch(ioDispatcher) { deleteTodoNow(id) }
    }
}
