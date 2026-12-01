package com.harimu.app.feature.tools

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.harimu.app.core.discovery.HttpTriviaApi
import com.harimu.app.core.discovery.TriviaApi
import com.harimu.app.core.discovery.TriviaQuestion
import com.harimu.app.core.network.HarimuHttpException
import com.harimu.app.core.network.userMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * State kuis trivia (A-03, CORE-18). Soal diambil sekali dari Open Trivia DB
 * lalu dimainkan sepenuhnya di perangkat; jawaban soal berjalan diacak sekali
 * dan disimpan di state agar tidak berubah saat recomposition.
 */
data class TriviaUiState(
    val questions: List<TriviaQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val currentAnswers: List<String> = emptyList(),
    val selectedAnswer: String? = null,
    val score: Int = 0,
    val answered: Int = 0,
    val isLoading: Boolean = false,
    val error: String? = null,
    val loaded: Boolean = false,
    val finished: Boolean = false,
    val category: Int? = null,
    val difficulty: String? = null,
    val amount: Int = 10
) {
    val currentQuestion: TriviaQuestion? get() = questions.getOrNull(currentIndex)
    val isLastQuestion: Boolean get() = questions.isNotEmpty() && currentIndex >= questions.lastIndex
}

class TriviaViewModel(private val api: TriviaApi = HttpTriviaApi()) : ViewModel() {

    private val _state = MutableStateFlow(TriviaUiState())
    val state: StateFlow<TriviaUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    fun selectCategory(category: Int?) {
        _state.update { it.copy(category = category) }
    }

    fun selectDifficulty(difficulty: String?) {
        _state.update { it.copy(difficulty = difficulty) }
    }

    fun selectAmount(amount: Int) {
        _state.update { it.copy(amount = amount.coerceIn(5, 20)) }
    }

    /** Ambil soal baru sesuai pengaturan dan mulai kuis dari awal. */
    fun start(isEnglish: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val settings = _state.value
            _state.update { it.copy(isLoading = true, error = null, finished = false) }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    api.questions(
                        amount = settings.amount,
                        category = settings.category,
                        difficulty = settings.difficulty
                    )
                }
            }
            _state.update { current ->
                result.fold(
                    onSuccess = { questions ->
                        if (questions.isEmpty()) {
                            current.copy(
                                isLoading = false,
                                error = if (isEnglish) {
                                    "No questions were found for this combination. Try another category or difficulty."
                                } else {
                                    "Tidak ada soal untuk kombinasi ini. Coba kategori atau tingkat kesulitan lain."
                                }
                            )
                        } else {
                            current.copy(
                                questions = questions,
                                currentIndex = 0,
                                currentAnswers = shuffledAnswers(questions.first()),
                                selectedAnswer = null,
                                score = 0,
                                answered = 0,
                                isLoading = false,
                                error = null,
                                loaded = true,
                                finished = false
                            )
                        }
                    },
                    onFailure = { failure ->
                        current.copy(
                            isLoading = false,
                            error = (failure as? HarimuHttpException)?.userMessage(isEnglish)
                                ?: failure.localizedMessage
                                ?: if (isEnglish) "Could not load the quiz." else "Gagal memuat kuis."
                        )
                    }
                )
            }
        }
    }

    /** Pilih jawaban soal berjalan; sekali dipilih tidak bisa diubah. */
    fun answer(option: String) {
        val current = _state.value
        val question = current.currentQuestion ?: return
        if (current.selectedAnswer != null || current.isLoading) return
        _state.update {
            it.copy(
                selectedAnswer = option,
                score = if (option == question.correctAnswer) it.score + 1 else it.score,
                answered = it.answered + 1
            )
        }
    }

    /** Lanjut ke soal berikut, atau tutup kuis bila sudah soal terakhir. */
    fun next() {
        val current = _state.value
        if (current.selectedAnswer == null) return
        if (current.isLastQuestion) {
            _state.update { it.copy(finished = true) }
            return
        }
        val nextIndex = current.currentIndex + 1
        val nextQuestion = current.questions[nextIndex]
        _state.update {
            it.copy(
                currentIndex = nextIndex,
                currentAnswers = shuffledAnswers(nextQuestion),
                selectedAnswer = null
            )
        }
    }

    fun restart(isEnglish: Boolean) = start(isEnglish)

    private fun shuffledAnswers(question: TriviaQuestion): List<String> =
        (listOf(question.correctAnswer) + question.incorrectAnswers).shuffled()

    class Factory : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = TriviaViewModel() as T
    }
}
