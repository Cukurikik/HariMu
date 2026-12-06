package com.harimu.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.data.AppDatabase
import com.harimu.app.core.flashcards.FlashcardEntity
import com.harimu.app.core.flashcards.FlashcardsRepository
import com.harimu.app.core.flashcards.ReviewGrade
import com.harimu.app.core.flashcards.buildBasicCsv
import com.harimu.app.core.flashcards.buildClozeCsv
import com.harimu.app.core.flashcards.firstClozeAnswer
import com.harimu.app.core.flashcards.isClozeText
import com.harimu.app.core.flashcards.parseAnkiCsv
import com.harimu.app.core.flashcards.sm2Review
import com.harimu.app.core.flashcards.stripClozeMarkup
import com.harimu.app.core.toolapi.DedicatedScreenRoute
import com.harimu.app.core.toolapi.ToolGroup
import com.harimu.app.core.toolapi.ToolRegistry
import com.harimu.app.feature.studios.FlashcardsViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test Flashcard (BEL-01, G2-J, S-6): SM-2 murni, helper cloze, parser /
 * builder CSV Anki, repository Room v8, ViewModel, dan registrasi tool.
 *
 * Pola yang sama dengan NotesTodosTest (G2-I): DB in-memory Robolectric,
 * `suspend fun …Now()` di ViewModel dipanggil via `runBlocking`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class FlashcardsTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: FlashcardsRepository
    private lateinit var viewModel: FlashcardsViewModel

    private val now = 1_700_000_000_000L
    private val day = 86_400_000L

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = FlashcardsRepository(db)
        viewModel = FlashcardsViewModel(repository)
    }

    @After
    fun tearDown() {
        db.close()
    }

    // ---- SM-2 murni ----

    @Test
    fun sm2_newCardGood_setsInterval1AndRepetitions1() {
        val result = sm2Review(2.5, 0, 0, 4, now)
        assertEquals(2.5, result.easeFactor, 1e-9)
        assertEquals(1, result.intervalDays)
        assertEquals(1, result.repetitions)
        assertEquals(now + day, result.dueAtMillis)
    }

    @Test
    fun sm2_secondGoodReview_setsInterval6() {
        val result = sm2Review(2.5, 1, 1, 4, now)
        assertEquals(2.5, result.easeFactor, 1e-9)
        assertEquals(6, result.intervalDays)
        assertEquals(2, result.repetitions)
        assertEquals(now + 6 * day, result.dueAtMillis)
    }

    @Test
    fun sm2_thirdGoodReview_multipliesIntervalByEaseFactor() {
        val result = sm2Review(2.5, 6, 2, 4, now)
        assertEquals(15, result.intervalDays)
        assertEquals(3, result.repetitions)
    }

    @Test
    fun sm2_easyReview_raisesEaseFactor() {
        val result = sm2Review(2.5, 1, 1, 5, now)
        assertEquals(2.6, result.easeFactor, 1e-9)
    }

    @Test
    fun sm2_hardReview_lowersEaseFactor() {
        val result = sm2Review(2.5, 1, 1, 3, now)
        assertEquals(2.36, result.easeFactor, 1e-9)
    }

    @Test
    fun sm2_failReview_resetsRepetitionsAndInterval() {
        val result = sm2Review(2.5, 15, 3, 2, now)
        assertEquals(2.18, result.easeFactor, 1e-9)
        assertEquals(1, result.intervalDays)
        assertEquals(0, result.repetitions)
    }

    @Test
    fun sm2_easeFactorNeverBelowFloor() {
        val result = sm2Review(1.3, 1, 1, 0, now)
        assertEquals(1.3, result.easeFactor, 1e-9)
    }

    @Test
    fun sm2_qualityOutOfRange_throws() {
        try {
            sm2Review(2.5, 0, 0, 6, now)
            fail("Kualitas 6 harus melempar")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("0..5"))
        }
        try {
            sm2Review(2.5, 0, 0, -1, now)
            fail("Kualitas -1 harus melempar")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("0..5"))
        }
    }

    // ---- Helper cloze ----

    @Test
    fun cloze_detectsMarkupAndStripsIt() {
        assertTrue(isClozeText("Ibu kota Prancis adalah {{c1::Paris}}."))
        assertTrue(isClozeText("DNA adalah {{c1::deoxyribonucleic acid::singkatan}}."))

        assertFalse(isClozeText("Ibu kota Prancis adalah Paris."))
        assertEquals("DNA adalah deoxyribonucleic acid.", stripClozeMarkup("DNA adalah {{c1::deoxyribonucleic acid}}."))

        assertEquals("Paris", firstClozeAnswer("Ibu kota Prancis adalah {{c1::Paris}}."))
        assertNull(firstClozeAnswer("Tidak ada cloze di sini."))
    }

    // ---- Parser CSV Anki ----

    @Test
    fun csv_basicParsesFrontBackAndSkipsHeader() {
        val parsed = parseAnkiCsv("Front;Back\n\"hola\";\"hello\"\n\"gracias\";\"thank you\"\n")
        assertEquals(2, parsed.cards.size)
        assertEquals("hola", parsed.cards[0].front)
        assertEquals("hello", parsed.cards[0].back)
        assertNull(parsed.cards[0].cloze)
        assertEquals(0, parsed.skippedRows)
    }

    @Test
    fun csv_clozeHeaderProducesClozeCards() {
        val parsed = parseAnkiCsv("Text;Extra\n\"Ibu kota Prancis adalah {{c1::Paris}}\";\"\"\n")
        assertEquals(1, parsed.cards.size)
        assertEquals("Ibu kota Prancis adalah {{c1::Paris}}", parsed.cards[0].cloze)
        assertEquals("Ibu kota Prancis adalah Paris.", stripClozeMarkup(parsed.cards[0].front))
    }

    @Test
    fun csv_quotedSemicolonsAndNewlinesInsideFields() {
        val parsed = parseAnkiCsv("Front;Back\n\"a;b\";\"baris1\nbaris2\"\n")
        assertEquals(1, parsed.cards.size)
        assertEquals("a;b", parsed.cards[0].front)
        assertEquals("baris1\nbaris2", parsed.cards[0].back)
    }

    @Test
    fun csv_shortRowsAndEmptyFrontSkipped() {
        val parsed = parseAnkiCsv("Front;Back\nsatu-kolom\n;\"tanpa depan\"\n\"ok\";\"baik\"\n")
        assertEquals(1, parsed.cards.size)
        assertEquals(2, parsed.skippedRows)
    }

    @Test
    fun csv_duplicateFrontsWithinFileDeduped() {
        val parsed = parseAnkiCsv("Front;Back\n\"sama\";\"satu\"\n\"sama\";\"dua\"\n")
        assertEquals(1, parsed.cards.size)
        assertEquals("satu", parsed.cards[0].back)
        assertEquals(1, parsed.skippedRows)
    }

    @Test
    fun csv_buildRoundTrip() {
        val parsed = parseAnkiCsv("Front;Back\n\"a;b\";\"x\"\n\"c\";\"y\"\n")
        val rebuilt = parseAnkiCsv(
            buildBasicCsv(
                parsed.cards.map {
                    FlashcardEntity(deckId = 1, front = it.front, back = it.back, cloze = it.cloze)
                }
            )
        )
        assertEquals(2, rebuilt.cards.size)
        assertEquals("a;b", rebuilt.cards[0].front)
        assertEquals("y", rebuilt.cards[1].back)
    }

    @Test
    fun csv_buildClozeCsvOnlyIncludesClozeCards() {
        val cards = listOf(
            FlashcardEntity(deckId = 1, front = "q", back = "a"),
            FlashcardEntity(deckId = 1, front = "t {{c1::x}}", back = "", cloze = "t {{c1::x}}")
        )
        val csv = buildClozeCsv(cards)
        assertTrue(csv.startsWith("Text;Extra\n"))
        assertTrue(csv.contains("t {{c1::x}}"))
        assertFalse(csv.contains("\"q\""))
        assertFalse(buildBasicCsv(cards).contains("{{c1::x}}"))
    }

    // ---- Repository: deck & kartu ----

    @Test
    fun deck_addAndReadBack() = runBlocking {
        val id = repository.addDeck("Bahasa Spanyol", "Kosakata dasar")
        val decks = repository.decks()
        assertEquals(1, decks.size)
        assertEquals("Bahasa Spanyol", decks[0].name)
        assertEquals(id, decks[0].id)
    }

    @Test
    fun deck_blankNameThrows() = runBlocking {
        try {
            repository.addDeck("   ")
            fail("Nama kosong harus melempar")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("tidak boleh kosong"))
        }
    }

    @Test
    fun card_addAndReadBack() = runBlocking {
        val deckId = repository.addDeck("Spanyol")
        val cardId = repository.addCard(deckId, "hola", "hello")
        val cards = repository.cards(deckId)
        assertEquals(1, cards.size)
        assertEquals("hola", cards[0].front)
        assertEquals(cardId, cards[0].id)
        assertEquals(2.5, cards[0].easeFactor, 1e-9)
        assertEquals(0, cards[0].intervalDays)
        assertTrue(cards[0].dueAt <= System.currentTimeMillis())
    }

    @Test
    fun card_blankFrontThrows() = runBlocking {
        val deckId = repository.addDeck("Spanyol")
        try {
            repository.addCard(deckId, "   ", "hello")
            fail("Depan kosong harus melempar")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("tidak boleh kosong"))
        }
    }

    @Test
    fun card_clozeWithoutMarkupThrows() = runBlocking {
        val deckId = repository.addDeck("Spanyol")
        try {
            repository.addCard(deckId, "teks biasa", "", "teks tanpa markup")
            fail("Cloze tanpa markup harus melempar")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("{{c1::"))
        }
    }

    @Test
    fun card_addToMissingDeckThrows() = runBlocking {
        try {
            repository.addCard(999L, "hola", "hello")
            fail("Deck hilang harus melempar")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("tidak ditemukan"))
        }
    }

    @Test
    fun deck_deleteDeletesCardsToo() = runBlocking {
        val deckId = repository.addDeck("Spanyol")
        repository.addCard(deckId, "hola", "hello")
        repository.addCard(deckId, "gracias", "thank you")
        assertEquals(2, repository.countByDeck(deckId))
        repository.deleteDeck(deckId)
        assertTrue(repository.decks().isEmpty())
        assertEquals(0, repository.countByDeck(deckId))
    }

    @Test
    fun review_appliesSm2AndUpdatesDue() = runBlocking {
        val deckId = repository.addDeck("Spanyol")
        val cardId = repository.addCard(deckId, "hola", "hello")
        val first = repository.reviewCard(cardId, ReviewGrade.GOOD.quality, now)!!
        assertEquals(1, first.intervalDays)
        assertEquals(1, first.repetitions)
        assertEquals(now + day, first.dueAt)
        val second = repository.reviewCard(cardId, ReviewGrade.GOOD.quality, now)!!
        assertEquals(6, second.intervalDays)
        assertEquals(2, second.repetitions)
        assertEquals(now + 6 * day, second.dueAt)
    }

    @Test
    fun review_missingCardReturnsNull() = runBlocking {
        assertNull(repository.reviewCard(999L, ReviewGrade.GOOD.quality, now))
    }

    @Test
    fun dueCards_weakestFirstAndFutureExcluded() = runBlocking {
        val deckId = repository.addDeck("Spanyol")
        db.flashcardsDao().insert(
            FlashcardEntity(deckId = deckId, front = "mudah", back = "easy", easeFactor = 2.5, dueAt = now)
        )
        db.flashcardsDao().insert(
            FlashcardEntity(deckId = deckId, front = "sulit", back = "hard", easeFactor = 1.8, dueAt = now)
        )
        db.flashcardsDao().insert(
            FlashcardEntity(deckId = deckId, front = "nanti", back = "later", easeFactor = 2.5, dueAt = now + day)
        )
        val due = repository.dueCards(deckId, now)
        assertEquals(listOf("sulit", "mudah"), due.map { it.front })
        assertEquals(2, repository.countDue(deckId, now))
    }

    @Test
    fun importCsv_addsAndReportsSkips() = runBlocking {
        val deckId = repository.addDeck("Spanyol")
        repository.addCard(deckId, "hola", "hello")
        val result = repository.importCsv(
            deckId,
            "Front;Back\n\"hola\";\"hello lagi\"\n\"gracias\";\"thank you\"\n;\"tanpa depan\"\n"
        )
        assertEquals(1, result.added)
        assertEquals(1, result.skippedDuplicate)
        assertEquals(1, result.skippedEmpty)
        assertEquals(2, repository.countByDeck(deckId))
    }

    @Test
    fun importCsv_clozeCardsStoredAsCloze() = runBlocking {
        val deckId = repository.addDeck("Biologi")
        val result = repository.importCsv(
            deckId,
            "Text;Extra\n\"Mitokondria adalah {{c1::pembangkit tenaga}} sel\";\"\"\n"
        )
        assertEquals(1, result.added)
        val cards = repository.cards(deckId)
        assertEquals("Mitokondria adalah {{c1::pembangkit tenaga}} sel", cards[0].cloze)
    }

    @Test
    fun importCsv_overLimitThrows() = runBlocking {
        val deckId = repository.addDeck("Besar")
        val big = buildString {
            append("Front;Back\n")
            for (i in 1..501) append("\"q$i\";\"a$i\"\n")
        }
        try {
            repository.importCsv(deckId, big)
            fail("501 kartu harus melempar")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("500"))
        }
    }

    @Test
    fun exportCsvFiles_splitsBasicAndCloze() = runBlocking {
        val deckId = repository.addDeck("Campur")
        repository.addCard(deckId, "hola", "hello")
        repository.addCard(deckId, "t {{c1::x}}", "", "t {{c1::x}}")
        val files = repository.exportCsvFiles(deckId)
        assertEquals(2, files.size)
        val basic = files.first { it.fileName.endsWith("_basic.csv") }
        val cloze = files.first { it.fileName.endsWith("_cloze.csv") }
        assertTrue(basic.content.startsWith("Front;Back\n"))
        assertTrue(basic.content.contains("hola"))
        assertTrue(cloze.content.startsWith("Text;Extra\n"))
        assertTrue(cloze.content.contains("t {{c1::x}}"))
    }

    @Test
    fun exportCsvFiles_emptyDeckReturnsEmpty() = runBlocking {
        val deckId = repository.addDeck("Kosong")
        assertTrue(repository.exportCsvFiles(deckId).isEmpty())
    }

    // ---- ViewModel ----

    @Test
    fun viewModel_addDeckAndReviewCardNow() = runBlocking {
        val deckId = viewModel.addDeckNow("Spanyol")
        val cardId = viewModel.addCardNow(deckId, "hola", "hello")
        val reviewed = viewModel.reviewCardNow(cardId, ReviewGrade.GOOD.quality, now)!!
        assertEquals(1, reviewed.intervalDays)
        assertEquals(1, viewModel.countByDeckNow(deckId))
    }

    @Test
    fun viewModel_blankDeckNameThrows() = runBlocking {
        try {
            viewModel.addDeckNow("   ")
            fail("Nama kosong harus melempar")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("tidak boleh kosong"))
        }
    }

    // ---- Registrasi tool ----

    @Test
    fun bel01_registeredInBelajarGroupWithoutConsent() {
        val tool = ToolRegistry.findById("BEL-01")
        assertNotNull("BEL-01 harus terdaftar", tool)
        assertEquals(ToolGroup.BELAJAR, tool!!.group)
        assertEquals(DedicatedScreenRoute.FLASHCARDS, tool.dedicatedRoute)
        assertFalse("BEL-01 lokal — tidak perlu consent", tool.requiresUploadConsent)
        assertFalse("BEL-01 tidak butuh jaringan", tool.requiresNetwork)
    }
}
