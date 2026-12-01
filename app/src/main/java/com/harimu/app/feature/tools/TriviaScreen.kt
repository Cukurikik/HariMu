package com.harimu.app.feature.tools

import android.content.res.Resources
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.harimu.app.R
import com.harimu.app.core.design.HariMuStatusBanner
import com.harimu.app.core.design.HariMuThemeTokens
import com.harimu.app.core.design.StatusTone
import com.harimu.app.core.design.utilities.UtilityAttributionFooter
import com.harimu.app.core.design.utilities.UtilityEmptyState
import com.harimu.app.core.design.utilities.UtilityErrorCard
import com.harimu.app.core.design.utilities.UtilityHeroBanner
import com.harimu.app.core.design.utilities.UtilityLoadingCard
import com.harimu.app.core.design.utilities.UtilityQuickChips
import com.harimu.app.core.design.utilities.UtilityScreenScaffold
import com.harimu.app.core.design.utilities.UtilitySectionCard

/**
 * Layar Kuis Trivia (A-03, CORE-18): pengaturan → soal → jawaban → skor.
 * Soal dari Open Trivia DB (tanpa kunci); seluruh permainan berjalan di
 * perangkat. Aksesibilitas (G-08): tombol jawaban min 48 dp, label soal dan
 * skor terbaca TalkBack lewat teksnya, status benar/salah berupa teks.
 */
@Composable
fun TriviaScreen(isEnglish: Boolean, onBack: () -> Unit) {
    val vm: TriviaViewModel = viewModel(factory = TriviaViewModel.Factory())
    val state by vm.state.collectAsStateWithLifecycle()
    val spacing = HariMuThemeTokens.spacing
    val resources = LocalContext.current.resources

    UtilityScreenScaffold(
        title = stringResource(R.string.trivia_title),
        onBack = onBack,
        onRefresh = { if (state.loaded) vm.restart(isEnglish) },
        isRefreshing = state.isLoading,
        backTestTag = "trivia_back_button",
        refreshTestTag = "trivia_refresh_button"
    ) { _ ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item(key = "hero") {
                UtilityHeroBanner(
                    title = stringResource(R.string.trivia_title),
                    description = stringResource(R.string.trivia_intro),
                    badge = stringResource(R.string.trivia_badge)
                )
            }

            if (state.isLoading) {
                item(key = "loading") {
                    UtilityLoadingCard(message = stringResource(R.string.trivia_loading))
                }
            }

            state.error?.let { message ->
                item(key = "error") {
                    UtilityErrorCard(
                        message = message,
                        onRetry = { vm.start(isEnglish) },
                        testTag = "trivia_retry_button"
                    )
                }
            }

            if (!state.loaded && !state.isLoading) {
                item(key = "settings") {
                    UtilitySectionCard {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                            UtilityQuickChips(
                                items = TRIVIA_CATEGORIES,
                                selectedKey = state.category?.toString() ?: "all",
                                keyOf = { it?.toString() ?: "all" },
                                labelOf = { categoryLabel(it, resources) },
                                label = stringResource(R.string.trivia_category_label),
                                tag = "trivia_categories",
                                onSelect = { vm.selectCategory(it) }
                            )
                            UtilityQuickChips(
                                items = TRIVIA_DIFFICULTIES,
                                selectedKey = state.difficulty ?: "all",
                                keyOf = { it ?: "all" },
                                labelOf = { difficultyLabel(it, resources) },
                                label = stringResource(R.string.trivia_difficulty_label),
                                tag = "trivia_difficulties",
                                onSelect = { vm.selectDifficulty(it) }
                            )
                            UtilityQuickChips(
                                items = TRIVIA_AMOUNTS,
                                selectedKey = state.amount.toString(),
                                keyOf = { it.toString() },
                                labelOf = { it.toString() },
                                label = stringResource(R.string.trivia_amount_label),
                                tag = "trivia_amounts",
                                onSelect = { vm.selectAmount(it) }
                            )
                            Button(
                                onClick = { vm.start(isEnglish) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    .testTag("trivia_start_button")
                            ) {
                                Text(stringResource(R.string.trivia_start))
                            }
                        }
                    }
                }
            }

            val question = state.currentQuestion
            if (state.loaded && question != null && !state.finished) {
                // G-06: soal Open Trivia DB berbahasa Inggris.
                if (!isEnglish) {
                    item(key = "english-note") {
                        HariMuStatusBanner(
                            message = stringResource(R.string.trivia_english_note),
                            tone = StatusTone.INFO
                        )
                    }
                }
                item(key = "progress") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(
                                R.string.trivia_question_of,
                                state.currentIndex + 1,
                                state.questions.size
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.trivia_score, state.score),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                item(key = "question") {
                    UtilitySectionCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = question.category,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = question.question,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                state.currentAnswers.forEachIndexed { index, option ->
                    item(key = "answer-$index") {
                        val selected = state.selectedAnswer == option
                        val isCorrect = option == question.correctAnswer
                        val answered = state.selectedAnswer != null
                        val containerColor = when {
                            answered && isCorrect -> MaterialTheme.colorScheme.primaryContainer
                            answered && selected -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.surface
                        }
                        val contentColor = when {
                            answered && isCorrect -> MaterialTheme.colorScheme.onPrimaryContainer
                            answered && selected -> MaterialTheme.colorScheme.onErrorContainer
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        val button = @Composable {
                            Text(
                                text = option,
                                style = MaterialTheme.typography.bodyLarge,
                                color = contentColor
                            )
                        }
                        if (selected) {
                            Button(
                                onClick = {},
                                enabled = false,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = containerColor,
                                    contentColor = contentColor,
                                    disabledContainerColor = containerColor,
                                    disabledContentColor = contentColor
                                ),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    .testTag("trivia_answer_$index")
                                    .semantics { contentDescription = option }
                            ) { button() }
                        } else {
                            OutlinedButton(
                                onClick = { vm.answer(option) },
                                enabled = !answered,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    .testTag("trivia_answer_$index")
                                    .semantics { contentDescription = option }
                            ) { button() }
                        }
                    }
                }

                if (state.selectedAnswer != null) {
                    item(key = "feedback") {
                        val correct = state.selectedAnswer == question.correctAnswer
                        Text(
                            text = if (correct) {
                                stringResource(R.string.trivia_correct)
                            } else {
                                stringResource(R.string.trivia_wrong) + ". " +
                                    stringResource(R.string.trivia_correct_answer, question.correctAnswer)
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (correct) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    item(key = "next") {
                        Button(
                            onClick = { vm.next() },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .testTag("trivia_next_button")
                        ) {
                            Text(
                                if (state.isLastQuestion) {
                                    stringResource(R.string.trivia_see_results)
                                } else {
                                    stringResource(R.string.trivia_next)
                                }
                            )
                        }
                    }
                }
            }

            if (state.loaded && state.finished) {
                item(key = "result") {
                    UtilityEmptyState(
                        icon = Icons.Filled.CheckCircle,
                        title = stringResource(R.string.trivia_finished_title),
                        subtitle = stringResource(
                            R.string.trivia_finished_desc,
                            state.score,
                            state.questions.size
                        ),
                        actionLabel = stringResource(R.string.trivia_play_again),
                        onAction = { vm.restart(isEnglish) },
                        actionTag = "trivia_play_again_button"
                    )
                }
            }

            item(key = "source") {
                UtilityAttributionFooter(
                    sourceText = stringResource(R.string.trivia_source),
                    freshnessNote = "Open Trivia DB (opentdb.com)",
                    fetchedAtMillis = null,
                    onlineOnlyNote = null,
                    showSessionStatus = false
                )
            }
        }
    }
}

/** ID kategori Open Trivia DB; null = campuran. */
private val TRIVIA_CATEGORIES: List<Int?> = listOf(
    null, 9, 11, 12, 17, 18, 21, 22, 23, 27
)

/** Tingkat kesulitan Open Trivia DB; null = campuran. */
private val TRIVIA_DIFFICULTIES: List<String?> = listOf(null, "easy", "medium", "hard")

private val TRIVIA_AMOUNTS: List<Int> = listOf(5, 10, 15, 20)

/** Label kategori dari strings.xml (Fase 12, U-03) — bukan hardcode. */
private fun categoryLabel(category: Int?, resources: Resources): String = when (category) {
    null -> resources.getString(R.string.trivia_mixed)
    9 -> resources.getString(R.string.trivia_category_general)
    11 -> resources.getString(R.string.trivia_category_film)
    12 -> resources.getString(R.string.trivia_category_music)
    17 -> resources.getString(R.string.trivia_category_science)
    18 -> resources.getString(R.string.trivia_category_computers)
    21 -> resources.getString(R.string.trivia_category_sports)
    22 -> resources.getString(R.string.trivia_category_geography)
    23 -> resources.getString(R.string.trivia_category_history)
    27 -> resources.getString(R.string.trivia_category_animals)
    else -> resources.getString(R.string.trivia_mixed)
}

private fun difficultyLabel(difficulty: String?, resources: Resources): String = when (difficulty) {
    null -> resources.getString(R.string.trivia_mixed)
    "easy" -> resources.getString(R.string.trivia_difficulty_easy)
    "medium" -> resources.getString(R.string.trivia_difficulty_medium)
    "hard" -> resources.getString(R.string.trivia_difficulty_hard)
    else -> difficulty
}
