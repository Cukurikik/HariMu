package com.harimu.app

import android.os.Looper
import com.harimu.app.core.discovery.TriviaApi
import com.harimu.app.core.discovery.TriviaQuestion
import com.harimu.app.feature.tools.TriviaViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/**
 * Test logika kuis Trivia (A-03): mulai, jawab benar/salah, lanjut, selesai,
 * dan main lagi. API dipalsukan; viewModelScope berjalan di looper utama
 * Robolectric yang di-idle oleh [waitUntil].
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class TriviaViewModelTest {

    private fun sampleQuestions() = listOf(
        TriviaQuestion(
            category = "Pengetahuan Umum",
            difficulty = "easy",
            type = "multiple",
            question = "Ibu kota Indonesia?",
            correctAnswer = "Jakarta",
            incorrectAnswers = listOf("Bandung", "Surabaya", "Medan")
        ),
        TriviaQuestion(
            category = "Sains & Alam",
            difficulty = "medium",
            type = "boolean",
            question = "Air mendidih pada 100°C di permukaan laut.",
            correctAnswer = "True",
            incorrectAnswers = listOf("False")
        ),
        TriviaQuestion(
            category = "Sejarah",
            difficulty = "hard",
            type = "multiple",
            question = "Tahun berapa Proklamasi dibacakan?",
            correctAnswer = "1945",
            incorrectAnswers = listOf("1944", "1946", "1950")
        )
    )

    private class FakeTriviaApi(private val questions: List<TriviaQuestion>, var shouldFail: Boolean = false) :
        TriviaApi {
        var lastAmount: Int? = null
        var lastCategory: Int? = null
        var lastDifficulty: String? = null

        override suspend fun questions(
            amount: Int,
            category: Int?,
            difficulty: String?,
            type: String?
        ): List<TriviaQuestion> {
            lastAmount = amount
            lastCategory = category
            lastDifficulty = difficulty
            if (shouldFail) throw IllegalStateException("offline")
            return questions.take(amount)
        }
    }

    private fun waitUntil(timeoutMs: Long = 5000, condition: () -> Boolean) {
        val shadowLooper = Shadows.shadowOf(Looper.getMainLooper())
        val end = System.currentTimeMillis() + timeoutMs
        while (!condition()) {
            shadowLooper.idle()
            if (System.currentTimeMillis() > end) error("Timeout menunggu kondisi")
            Thread.sleep(20)
            shadowLooper.idle()
        }
    }

    @Test
    fun startLoadsQuestionsAndShufflesAnswersOnce() {
        val vm = TriviaViewModel(FakeTriviaApi(sampleQuestions()))
        vm.start(isEnglish = false)
        waitUntil { vm.state.value.loaded }
        val state = vm.state.value
        assertEquals(3, state.questions.size)
        assertEquals(0, state.currentIndex)
        assertEquals(4, state.currentAnswers.size)
        assertTrue(state.currentAnswers.contains("Jakarta"))
        assertEquals(setOf("Jakarta", "Bandung", "Surabaya", "Medan"), state.currentAnswers.toSet())
        assertNull(state.selectedAnswer)
        assertEquals(0, state.score)
        assertFalse(state.finished)
    }

    @Test
    fun startPassesSelectedSettingsToApi() {
        val api = FakeTriviaApi(sampleQuestions())
        val vm = TriviaViewModel(api)
        vm.selectCategory(23)
        vm.selectDifficulty("hard")
        vm.selectAmount(5)
        vm.start(isEnglish = true)
        waitUntil { vm.state.value.loaded }
        assertEquals(23, api.lastCategory)
        assertEquals("hard", api.lastDifficulty)
        assertEquals(5, api.lastAmount)
    }

    @Test
    fun correctAnswerScoresAndWrongAnswerDoesNot() {
        val vm = TriviaViewModel(FakeTriviaApi(sampleQuestions()))
        vm.start(isEnglish = false)
        waitUntil { vm.state.value.loaded }
        vm.answer("Jakarta")
        assertEquals(1, vm.state.value.score)
        assertEquals(1, vm.state.value.answered)
        assertEquals("Jakarta", vm.state.value.selectedAnswer)
        // Jawaban kedua di soal yang sama diabaikan.
        vm.answer("Bandung")
        assertEquals(1, vm.state.value.score)
        assertEquals(1, vm.state.value.answered)
        vm.next()
        assertEquals(1, vm.state.value.currentIndex)
        assertNull(vm.state.value.selectedAnswer)
        assertEquals(2, vm.state.value.currentAnswers.size)
        vm.answer("False")
        assertEquals(1, vm.state.value.score)
        assertEquals(2, vm.state.value.answered)
    }

    @Test
    fun finishingLastQuestionMarksFinished() {
        val vm = TriviaViewModel(FakeTriviaApi(sampleQuestions()))
        vm.start(isEnglish = false)
        waitUntil { vm.state.value.loaded }
        vm.answer("Jakarta")
        vm.next()
        vm.answer("True")
        vm.next()
        vm.answer("1945")
        assertTrue(vm.state.value.isLastQuestion)
        vm.next()
        assertTrue(vm.state.value.finished)
        assertEquals(3, vm.state.value.score)
    }

    @Test
    fun restartResetsScoreAndReloads() {
        val vm = TriviaViewModel(FakeTriviaApi(sampleQuestions()))
        vm.start(isEnglish = false)
        waitUntil { vm.state.value.loaded }
        vm.answer("Jakarta")
        vm.next()
        vm.restart(isEnglish = false)
        waitUntil { vm.state.value.loaded && vm.state.value.currentIndex == 0 && vm.state.value.score == 0 }
        assertEquals(0, vm.state.value.score)
        assertEquals(0, vm.state.value.answered)
        assertFalse(vm.state.value.finished)
    }

    @Test
    fun failedLoadKeepsErrorAndNoQuestions() {
        val api = FakeTriviaApi(sampleQuestions(), shouldFail = true)
        val vm = TriviaViewModel(api)
        vm.start(isEnglish = false)
        waitUntil { vm.state.value.error != null }
        assertTrue(vm.state.value.error!!.isNotBlank())
        assertTrue(vm.state.value.questions.isEmpty())
        assertFalse(vm.state.value.loaded)
    }

    @Test
    fun answersAreShuffledNotInOriginalOrderEveryTime() {
        // Dengan 4 jawaban, peluang urutan asli 1/24 per soal; ulangi 12 kali
        // dan pastikan setidaknya sekali urutannya berbeda (sangat longgar).
        var differed = false
        repeat(12) {
            val vm = TriviaViewModel(FakeTriviaApi(sampleQuestions()))
            vm.start(isEnglish = false)
            waitUntil { vm.state.value.loaded }
            if (vm.state.value.currentAnswers != listOf("Jakarta", "Bandung", "Surabaya", "Medan")) {
                differed = true
            }
        }
        assertTrue(differed)
        // Pastikan jawaban benar tidak selalu di posisi yang sama.
        val positions = (0 until 8).map {
            val vm = TriviaViewModel(FakeTriviaApi(sampleQuestions()))
            vm.start(isEnglish = false)
            waitUntil { vm.state.value.loaded }
            vm.state.value.currentAnswers.indexOf("Jakarta")
        }
        assertTrue(positions.toSet().size > 1)
    }
}
