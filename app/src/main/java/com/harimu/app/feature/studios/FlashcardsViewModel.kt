package com.harimu.app.feature.studios

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harimu.app.core.flashcards.FlashcardDeckEntity
import com.harimu.app.core.flashcards.FlashcardEntity
import com.harimu.app.core.flashcards.FlashcardsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel Flashcard (BEL-01, Gelombang 2-J).
 *
 * Daftar deck diamati langsung dari Room lewat [FlashcardsRepository]
 * (Flow) sehingga layar selalu mencerminkan isi database tanpa refresh
 * manual. Operasi inti berbentuk `suspend fun …Now()` agar test bisa
 * memanggilnya langsung via `runBlocking` tanpa memompa Main dispatcher;
 * pembungkus `viewModelScope` untuk layar hanya meneruskan dan menampung
 * pesan error. Kartu per deck diamati lewat [cardsFlow] (dipilih layar
 * berdasarkan deck yang dibuka).
 *
 * Validasi nama kosong / depan kosong / cloze tanpa markup melempar
 * [IllegalArgumentException] dari repository — layar menangkapnya menjadi
 * [UiState.errorMessage]; test mengasert lemparan itu langsung.
 */
class FlashcardsViewModel(
    private val repository: FlashcardsRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    data class UiState(val errorMessage: String? = null, val infoMessage: String? = null)

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    val decks: StateFlow<List<FlashcardDeckEntity>> = repository.observeDecks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun cardsFlow(deckId: Long): Flow<List<FlashcardEntity>> = repository.observeCards(deckId)

    fun clearMessage() {
        _state.value = UiState()
    }

    suspend fun addDeckNow(name: String, description: String = ""): Long = repository.addDeck(name, description)

    suspend fun updateDeckNow(deck: FlashcardDeckEntity) {
        repository.updateDeck(deck)
    }

    suspend fun deleteDeckNow(id: Long) {
        repository.deleteDeck(id)
    }

    suspend fun addCardNow(deckId: Long, front: String, back: String = "", cloze: String? = null): Long =
        repository.addCard(deckId, front, back, cloze)

    suspend fun updateCardNow(card: FlashcardEntity) {
        repository.updateCard(card)
    }

    suspend fun deleteCardNow(id: Long) {
        repository.deleteCard(id)
    }

    suspend fun reviewCardNow(id: Long, quality: Int, nowMillis: Long = System.currentTimeMillis()): FlashcardEntity? =
        repository.reviewCard(id, quality, nowMillis)

    suspend fun countByDeckNow(deckId: Long): Int = repository.countByDeck(deckId)

    suspend fun countDueNow(deckId: Long, nowMillis: Long = System.currentTimeMillis()): Int =
        repository.countDue(deckId, nowMillis)

    suspend fun dueCardsNow(deckId: Long, nowMillis: Long = System.currentTimeMillis()): List<FlashcardEntity> =
        repository.dueCards(deckId, nowMillis)

    suspend fun importCsvNow(deckId: Long, text: String): FlashcardsRepository.ImportResult =
        repository.importCsv(deckId, text)

    suspend fun exportCsvFilesNow(deckId: Long): List<FlashcardsRepository.ExportFile> =
        repository.exportCsvFiles(deckId)

    fun addDeck(name: String, description: String = "") {
        viewModelScope.launch(ioDispatcher) {
            runCatching { addDeckNow(name, description) }
                .onFailure { _state.value = UiState(errorMessage = it.message) }
        }
    }

    fun updateDeck(deck: FlashcardDeckEntity) {
        viewModelScope.launch(ioDispatcher) {
            runCatching { updateDeckNow(deck) }
                .onFailure { _state.value = UiState(errorMessage = it.message) }
        }
    }

    fun deleteDeck(id: Long) {
        viewModelScope.launch(ioDispatcher) { deleteDeckNow(id) }
    }

    fun addCard(deckId: Long, front: String, back: String = "", cloze: String? = null) {
        viewModelScope.launch(ioDispatcher) {
            runCatching { addCardNow(deckId, front, back, cloze) }
                .onFailure { _state.value = UiState(errorMessage = it.message) }
        }
    }

    fun updateCard(card: FlashcardEntity) {
        viewModelScope.launch(ioDispatcher) {
            runCatching { updateCardNow(card) }
                .onFailure { _state.value = UiState(errorMessage = it.message) }
        }
    }

    fun deleteCard(id: Long) {
        viewModelScope.launch(ioDispatcher) { deleteCardNow(id) }
    }

    fun reviewCard(id: Long, quality: Int) {
        viewModelScope.launch(ioDispatcher) { reviewCardNow(id, quality) }
    }

    fun importCsv(deckId: Long, text: String, onDone: (FlashcardsRepository.ImportResult) -> Unit) {
        viewModelScope.launch(ioDispatcher) {
            runCatching { importCsvNow(deckId, text) }
                .onSuccess { onDone(it) }
                .onFailure { _state.value = UiState(errorMessage = it.message) }
        }
    }

    fun setInfo(message: String) {
        _state.value = UiState(infoMessage = message)
    }

    fun setError(message: String) {
        _state.value = UiState(errorMessage = message)
    }
}
