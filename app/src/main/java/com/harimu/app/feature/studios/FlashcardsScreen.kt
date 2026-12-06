package com.harimu.app.feature.studios

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.harimu.app.AppContainer
import com.harimu.app.R
import com.harimu.app.core.design.HariMuThemeTokens
import com.harimu.app.core.design.utilities.UtilityScreenScaffold
import com.harimu.app.core.design.utilities.UtilitySectionCard
import com.harimu.app.core.flashcards.FlashcardDeckEntity
import com.harimu.app.core.flashcards.FlashcardEntity
import com.harimu.app.core.flashcards.ReviewGrade
import com.harimu.app.core.flashcards.stripClozeMarkup
import java.io.File
import kotlinx.coroutines.launch

/** Sembunyikan jawaban cloze saat belajar: `{{c1::Paris}}` → `________`. */
private val hideClozeAnswersRegex = Regex("\\{\\{c\\d+::.*?\\}\\}")

private fun hideClozeAnswers(text: String): String = hideClozeAnswersRegex.replace(text, "________")

/**
 * Layar Flashcard (BEL-01, Gelombang 2-J).
 *
 * Satu tool, tiga mode dalam satu layar: daftar deck, isi deck (kartu +
 * impor/ekspor CSV Anki), dan sesi belajar SM-2 (kartu jatuh tempo, yang
 * paling sulit dulu). Semua data tinggal di Room lokal; impor hanya
 * membaca teks/berkas yang dipilih pengguna, ekspor hanya menulis berkas
 * CSV ke cache lalu membagikannya lewat share sheet. Hapus hanya lewat
 * dialog konfirmasi — tidak pernah otomatis. Tanpa tutor AI (fase kedua).
 */
fun createFlashcardsViewModel(container: AppContainer): FlashcardsViewModel =
    FlashcardsViewModel(repository = container.flashcards)

@Composable
fun FlashcardsScreen(container: AppContainer, isEnglish: Boolean, onBack: () -> Unit) {
    val viewModel = remember(container) { createFlashcardsViewModel(container) }
    FlashcardsScreen(viewModel, container, isEnglish, onBack)
}

@Composable
fun FlashcardsScreen(viewModel: FlashcardsViewModel, container: AppContainer, isEnglish: Boolean, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val decks by viewModel.decks.collectAsStateWithLifecycle()
    val spacing = HariMuThemeTokens.spacing
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedDeckId by remember { mutableStateOf<Long?>(null) }
    var deckCounts by remember { mutableStateOf<Map<Long, Pair<Int, Int>>>(emptyMap()) }
    var showDeckDialog by remember { mutableStateOf(false) }
    var editingDeck by remember { mutableStateOf<FlashcardDeckEntity?>(null) }
    var showDeleteDeck by remember { mutableStateOf<FlashcardDeckEntity?>(null) }
    var showCardDialog by remember { mutableStateOf(false) }
    var editingCard by remember { mutableStateOf<FlashcardEntity?>(null) }
    var showDeleteCard by remember { mutableStateOf<FlashcardEntity?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var studying by remember { mutableStateOf(false) }
    var studyQueue by remember { mutableStateOf<List<FlashcardEntity>>(emptyList()) }
    var studyIndex by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var sessionCorrect by remember { mutableIntStateOf(0) }

    val selectedDeck = decks.firstOrNull { it.id == selectedDeckId }

    LaunchedEffect(decks) {
        val counts = mutableMapOf<Long, Pair<Int, Int>>()
        for (deck in decks) {
            counts[deck.id] = viewModel.countByDeckNow(deck.id) to viewModel.countDueNow(deck.id)
        }
        deckCounts = counts
    }

    fun back() {
        if (studying) {
            studying = false
        } else if (selectedDeckId != null) {
            selectedDeckId = null
        } else {
            onBack()
        }
    }

    fun startStudy(deckId: Long) {
        scope.launch {
            val due = viewModel.dueCardsNow(deckId)
            studyQueue = due
            studyIndex = 0
            revealed = false
            sessionCorrect = 0
            studying = due.isNotEmpty()
        }
    }

    fun gradeCurrent(quality: Int) {
        val card = studyQueue.getOrNull(studyIndex) ?: return
        if (quality >= 3) sessionCorrect++
        viewModel.reviewCard(card.id, quality)
        revealed = false
        studyIndex++
    }

    fun shareExport(deckId: Long) {
        scope.launch {
            runCatching {
                val files = viewModel.exportCsvFilesNow(deckId)
                if (files.isEmpty()) {
                    viewModel.setInfo(context.getString(R.string.flashcards_export_empty))
                    return@launch
                }
                val dir = File(context.cacheDir, "flashcards").apply { mkdirs() }
                val uris = files.map { export ->
                    val file = File(dir, export.fileName)
                    file.writeText(export.content, Charsets.UTF_8)
                    container.storage.contentUriForFile(file)
                }
                val intent = if (uris.size == 1) {
                    container.storage.buildShareIntent(File(dir, files.first().fileName), "text/csv")
                } else {
                    Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                        type = "text/csv"
                        putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                }
                context.startActivity(
                    Intent.createChooser(intent, context.getString(R.string.flashcards_export_share_title))
                )
            }.onFailure { viewModel.setError(it.message ?: "") }
        }
    }

    UtilityScreenScaffold(
        title = stringResource(R.string.flashcards_screen_title),
        subtitle = stringResource(R.string.flashcards_screen_subtitle),
        onBack = ::back,
        content = { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = spacing.md)
            ) {
                if (state.errorMessage != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.errorMessage ?: "",
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.clearMessage() }) {
                            Text(stringResource(R.string.action_close))
                        }
                    }
                }
                if (state.infoMessage != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.infoMessage ?: "",
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.clearMessage() }) {
                            Text(stringResource(R.string.action_close))
                        }
                    }
                }
                when {
                    studying -> StudyView(
                        queue = studyQueue,
                        index = studyIndex,
                        revealed = revealed,
                        correct = sessionCorrect,
                        onReveal = { revealed = true },
                        onGrade = ::gradeCurrent,
                        onDone = { studying = false }
                    )
                    selectedDeck == null -> DeckListView(
                        decks = decks,
                        counts = deckCounts,
                        onAddDeck = {
                            editingDeck = null
                            showDeckDialog = true
                        },
                        onOpenDeck = { selectedDeckId = it.id },
                        onEditDeck = {
                            editingDeck = it
                            showDeckDialog = true
                        },
                        onDeleteDeck = { showDeleteDeck = it }
                    )
                    else -> DeckDetailView(
                        viewModel = viewModel,
                        deck = selectedDeck,
                        counts = deckCounts[selectedDeck.id] ?: (0 to 0),
                        onStudy = { startStudy(selectedDeck.id) },
                        onAddCard = {
                            editingCard = null
                            showCardDialog = true
                        },
                        onEditCard = {
                            editingCard = it
                            showCardDialog = true
                        },
                        onDeleteCard = { showDeleteCard = it },
                        onImport = { showImportDialog = true },
                        onExport = { shareExport(selectedDeck.id) }
                    )
                }
            }
        }
    )

    if (showDeckDialog) {
        DeckDialog(
            deck = editingDeck,
            onDismiss = { showDeckDialog = false },
            onSave = { name, description ->
                if (editingDeck == null) {
                    viewModel.addDeck(name, description)
                } else {
                    viewModel.updateDeck(editingDeck!!.copy(name = name, description = description))
                }
                showDeckDialog = false
            }
        )
    }
    if (showDeleteDeck != null) {
        val deck = showDeleteDeck!!
        AlertDialog(
            onDismissRequest = { showDeleteDeck = null },
            title = { Text(stringResource(R.string.flashcards_delete_deck_title)) },
            text = { Text(stringResource(R.string.flashcards_delete_deck_message)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteDeck(deck.id)
                    if (selectedDeckId == deck.id) selectedDeckId = null
                    showDeleteDeck = null
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDeck = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
    if (showCardDialog && selectedDeck != null) {
        CardDialog(
            card = editingCard,
            onDismiss = { showCardDialog = false },
            onSave = { front, back, cloze ->
                if (editingCard == null) {
                    viewModel.addCard(selectedDeck.id, front, back, cloze)
                } else {
                    viewModel.updateCard(editingCard!!.copy(front = front, back = back, cloze = cloze))
                }
                showCardDialog = false
            }
        )
    }
    if (showDeleteCard != null) {
        val card = showDeleteCard!!
        AlertDialog(
            onDismissRequest = { showDeleteCard = null },
            title = { Text(stringResource(R.string.flashcards_delete_card_title)) },
            text = { Text(stringResource(R.string.flashcards_delete_card_message)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteCard(card.id)
                    showDeleteCard = null
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteCard = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
    if (showImportDialog && selectedDeck != null) {
        ImportDialog(
            onDismiss = { showImportDialog = false },
            onImport = { text ->
                viewModel.importCsv(selectedDeck.id, text) { result ->
                    viewModel.setInfo(
                        context.getString(
                            R.string.flashcards_import_result,
                            result.added,
                            result.skippedDuplicate,
                            result.skippedEmpty
                        )
                    )
                }
                showImportDialog = false
            }
        )
    }
}

@Composable
private fun DeckListView(
    decks: List<FlashcardDeckEntity>,
    counts: Map<Long, Pair<Int, Int>>,
    onAddDeck: () -> Unit,
    onOpenDeck: (FlashcardDeckEntity) -> Unit,
    onEditDeck: (FlashcardDeckEntity) -> Unit,
    onDeleteDeck: (FlashcardDeckEntity) -> Unit
) {
    Button(
        onClick = onAddDeck,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("flashcards_add_deck_button")
    ) {
        Text(stringResource(R.string.flashcards_add_deck))
    }
    if (decks.isEmpty()) {
        Text(
            text = stringResource(R.string.flashcards_empty_decks),
            modifier = Modifier.padding(top = HariMuThemeTokens.spacing.md)
        )
        return
    }
    LazyColumn {
        items(decks, key = { it.id }) { deck ->
            val (total, due) = counts[deck.id] ?: (0 to 0)
            UtilitySectionCard(
                modifier = Modifier.padding(top = HariMuThemeTokens.spacing.sm)
            ) {
                Text(text = deck.name, fontWeight = FontWeight.Bold)
                if (deck.description.isNotBlank()) {
                    Text(text = deck.description)
                }
                Text(
                    text = stringResource(R.string.flashcards_cards_count, total) +
                        if (due > 0) " • " + stringResource(R.string.flashcards_due_count, due) else ""
                )
                Row(horizontalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.sm)) {
                    OutlinedButton(onClick = { onOpenDeck(deck) }) {
                        Text(stringResource(R.string.flashcards_study))
                    }
                    TextButton(onClick = { onEditDeck(deck) }) {
                        Text(stringResource(R.string.flashcards_edit_deck))
                    }
                    TextButton(onClick = { onDeleteDeck(deck) }) {
                        Text(stringResource(R.string.flashcards_delete_deck))
                    }
                }
            }
        }
    }
}

@Composable
private fun DeckDetailView(
    viewModel: FlashcardsViewModel,
    deck: FlashcardDeckEntity,
    counts: Pair<Int, Int>,
    onStudy: () -> Unit,
    onAddCard: () -> Unit,
    onEditCard: (FlashcardEntity) -> Unit,
    onDeleteCard: (FlashcardEntity) -> Unit,
    onImport: () -> Unit,
    onExport: () -> Unit
) {
    val cards by remember(deck.id) {
        viewModel.cardsFlow(deck.id)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val (total, due) = counts
    Button(
        onClick = onStudy,
        enabled = due > 0,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("flashcards_study_button")
    ) {
        Text(
            if (due > 0) {
                stringResource(R.string.flashcards_study) + " (" +
                    stringResource(R.string.flashcards_due_count, due) + ")"
            } else {
                stringResource(R.string.flashcards_study_empty)
            }
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = HariMuThemeTokens.spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.sm)
    ) {
        OutlinedButton(onClick = onAddCard, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.flashcards_add_card))
        }
        OutlinedButton(onClick = onImport, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.flashcards_import))
        }
        OutlinedButton(onClick = onExport, modifier = Modifier.weight(1f), enabled = total > 0) {
            Text(stringResource(R.string.flashcards_export))
        }
    }
    Text(
        text = stringResource(R.string.flashcards_cards_count, total),
        modifier = Modifier.padding(top = HariMuThemeTokens.spacing.md)
    )
    LazyColumn {
        items(cards, key = { it.id }) { card ->
            UtilitySectionCard(
                modifier = Modifier.padding(top = HariMuThemeTokens.spacing.sm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = card.front,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    if (card.cloze != null) {
                        Text(
                            text = stringResource(R.string.flashcards_cloze_label),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (card.back.isNotBlank()) {
                    Text(text = card.back)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.sm)) {
                    TextButton(onClick = { onEditCard(card) }) {
                        Text(stringResource(R.string.flashcards_edit_card))
                    }
                    TextButton(onClick = { onDeleteCard(card) }) {
                        Text(stringResource(R.string.action_delete))
                    }
                }
            }
        }
    }
}

@Composable
private fun StudyView(
    queue: List<FlashcardEntity>,
    index: Int,
    revealed: Boolean,
    correct: Int,
    onReveal: () -> Unit,
    onGrade: (Int) -> Unit,
    onDone: () -> Unit
) {
    if (index >= queue.size) {
        UtilitySectionCard {
            Text(
                text = stringResource(R.string.flashcards_session_done),
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.flashcards_session_done_detail, correct, queue.size)
            )
            Button(
                onClick = onDone,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = HariMuThemeTokens.spacing.sm)
            ) {
                Text(stringResource(R.string.flashcards_back_to_decks))
            }
        }
        return
    }
    val card = queue[index]
    val isCloze = card.cloze != null
    UtilitySectionCard {
        Text(
            text = stringResource(R.string.flashcards_study_progress, index + 1, queue.size),
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = if (isCloze && !revealed) hideClozeAnswers(card.cloze ?: card.front) else card.front,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = HariMuThemeTokens.spacing.md)
        )
        if (revealed) {
            Text(
                text = if (isCloze) stripClozeMarkup(card.cloze ?: card.front) else card.back,
                modifier = Modifier.padding(top = HariMuThemeTokens.spacing.sm)
            )
            if (isCloze && card.back.isNotBlank()) {
                Text(
                    text = card.back,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = HariMuThemeTokens.spacing.xs)
                )
            }
        }
        if (!revealed) {
            Button(
                onClick = onReveal,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = HariMuThemeTokens.spacing.md)
                    .testTag("flashcards_reveal_button")
            ) {
                Text(stringResource(R.string.flashcards_reveal))
            }
        } else {
            Column(modifier = Modifier.padding(top = HariMuThemeTokens.spacing.md)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.sm)
                ) {
                    OutlinedButton(
                        onClick = { onGrade(ReviewGrade.AGAIN.quality) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("flashcards_grade_again")
                    ) { Text(stringResource(R.string.flashcards_grade_again)) }
                    OutlinedButton(
                        onClick = { onGrade(ReviewGrade.HARD.quality) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("flashcards_grade_hard")
                    ) { Text(stringResource(R.string.flashcards_grade_hard)) }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = HariMuThemeTokens.spacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.sm)
                ) {
                    OutlinedButton(
                        onClick = { onGrade(ReviewGrade.GOOD.quality) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("flashcards_grade_good")
                    ) { Text(stringResource(R.string.flashcards_grade_good)) }
                    OutlinedButton(
                        onClick = { onGrade(ReviewGrade.EASY.quality) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("flashcards_grade_easy")
                    ) { Text(stringResource(R.string.flashcards_grade_easy)) }
                }
            }
        }
    }
}

@Composable
private fun DeckDialog(deck: FlashcardDeckEntity?, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var name by remember { mutableStateOf(deck?.name ?: "") }
    var description by remember { mutableStateOf(deck?.description ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (deck ==
                        null
                    ) {
                        R.string.flashcards_add_deck
                    } else {
                        R.string.flashcards_edit_deck
                    }
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.sm)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.flashcards_deck_name)) },
                    placeholder = { Text(stringResource(R.string.flashcards_deck_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.flashcards_deck_description)) },
                    placeholder = { Text(stringResource(R.string.flashcards_deck_description_hint)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, description) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.flashcards_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@Composable
private fun CardDialog(card: FlashcardEntity?, onDismiss: () -> Unit, onSave: (String, String, String?) -> Unit) {
    var front by remember { mutableStateOf(card?.front ?: "") }
    var back by remember { mutableStateOf(card?.back ?: "") }
    var cloze by remember { mutableStateOf(card?.cloze ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (card ==
                        null
                    ) {
                        R.string.flashcards_add_card
                    } else {
                        R.string.flashcards_edit_card
                    }
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.sm)) {
                OutlinedTextField(
                    value = front,
                    onValueChange = { front = it },
                    label = { Text(stringResource(R.string.flashcards_card_front)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = back,
                    onValueChange = { back = it },
                    label = { Text(stringResource(R.string.flashcards_card_back)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cloze,
                    onValueChange = { cloze = it },
                    label = { Text(stringResource(R.string.flashcards_card_cloze)) },
                    placeholder = { Text(stringResource(R.string.flashcards_card_cloze_hint)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cleanCloze = cloze.trim().ifEmpty { null }
                    val cleanFront = front.trim().ifEmpty { cleanCloze ?: "" }
                    onSave(cleanFront, back.trim(), cleanCloze)
                },
                enabled = front.isNotBlank() || cloze.isNotBlank()
            ) {
                Text(stringResource(R.string.flashcards_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@Composable
private fun ImportDialog(onDismiss: () -> Unit, onImport: (String) -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    val pickFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val read = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.readText()
            }.getOrNull()
            if (read != null) text = read
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.flashcards_import_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.sm)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(stringResource(R.string.flashcards_import)) },
                    placeholder = { Text(stringResource(R.string.flashcards_import_paste_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 5
                )
                OutlinedButton(
                    onClick = { pickFileLauncher.launch(arrayOf("text/csv", "text/plain")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.flashcards_import_pick_file))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onImport(text) }, enabled = text.isNotBlank()) {
                Text(stringResource(R.string.flashcards_import))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
