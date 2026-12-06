package com.harimu.app.core.flashcards

import androidx.room.withTransaction
import com.harimu.app.core.data.AppDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/**
 * Repository Flashcard (G2-J, S-6) — sumber kebenaran tunggal adalah Room
 * lokal; tidak ada sinkronisasi jaringan, tidak ada akun.
 *
 * Aturan yang ditegakkan di sini (bukan di layar): nama deck dan depan kartu
 * tidak boleh kosong; kartu cloze wajib mengandung markup `{{cN::...}}`;
 * kartu hanya bisa ditambahkan ke deck yang ada; hapus deck juga menghapus
 * kartunya; impor dibatasi [ANKI_IMPORT_MAX_CARDS] kartu per panggilan dan
 * melaporkan jumlah yang dilewati (duplikat / kosong) dengan jujur.
 */
class FlashcardsRepository(private val database: AppDatabase) {

    fun observeDecks(): Flow<List<FlashcardDeckEntity>> = database.flashcardDecksDao().observeAll()

    fun observeCards(deckId: Long): Flow<List<FlashcardEntity>> = database.flashcardsDao().observeByDeck(deckId)

    fun observeDueCards(deckId: Long, nowMillis: Long = System.currentTimeMillis()): Flow<List<FlashcardEntity>> =
        database.flashcardsDao().observeDue(deckId, nowMillis)

    /** Foto sekali jalan (untuk test dan pemakaian non-UI) dari Flow observasi. */
    suspend fun decks(): List<FlashcardDeckEntity> = observeDecks().first()

    /** Foto sekali jalan (untuk test dan pemakaian non-UI) dari Flow observasi. */
    suspend fun cards(deckId: Long): List<FlashcardEntity> = observeCards(deckId).first()

    /** Foto sekali jalan (untuk test dan pemakaian non-UI) dari Flow observasi. */
    suspend fun dueCards(deckId: Long, nowMillis: Long = System.currentTimeMillis()): List<FlashcardEntity> =
        observeDueCards(deckId, nowMillis).first()

    suspend fun countByDeck(deckId: Long): Int = database.flashcardsDao().countByDeck(deckId)

    suspend fun countDue(deckId: Long, nowMillis: Long = System.currentTimeMillis()): Int =
        database.flashcardsDao().countDue(deckId, nowMillis)

    suspend fun addDeck(name: String, description: String = ""): Long {
        val cleanName = requireNonBlankName(name)
        val now = System.currentTimeMillis()
        return database.flashcardDecksDao().insert(
            FlashcardDeckEntity(name = cleanName, description = description.trim(), createdAt = now, updatedAt = now)
        )
    }

    suspend fun updateDeck(deck: FlashcardDeckEntity) {
        val cleanName = requireNonBlankName(deck.name)
        database.flashcardDecksDao().update(
            deck.copy(name = cleanName, updatedAt = System.currentTimeMillis())
        )
    }

    /** Hapus deck beserta seluruh kartunya — satu transaksi, tanpa foreign key. */
    suspend fun deleteDeck(id: Long) {
        database.withTransaction {
            database.flashcardsDao().deleteByDeckId(id)
            database.flashcardDecksDao().deleteById(id)
        }
    }

    suspend fun addCard(deckId: Long, front: String, back: String = "", cloze: String? = null): Long {
        val cleanFront = requireNonBlankFront(front)
        val cleanCloze = cloze?.trim()?.ifEmpty { null }?.also {
            require(isClozeText(it)) { "Teks cloze harus mengandung {{c1::...}}" }
        }
        require(database.flashcardDecksDao().getById(deckId) != null) { "Deck tidak ditemukan" }
        val now = System.currentTimeMillis()
        return database.flashcardsDao().insert(
            FlashcardEntity(
                deckId = deckId,
                front = cleanFront,
                back = back.trim(),
                cloze = cleanCloze,
                dueAt = now,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun updateCard(card: FlashcardEntity) {
        val cleanFront = requireNonBlankFront(card.front)
        val cleanCloze = card.cloze?.trim()?.ifEmpty { null }?.also {
            require(isClozeText(it)) { "Teks cloze harus mengandung {{c1::...}}" }
        }
        database.flashcardsDao().update(
            card.copy(
                front = cleanFront,
                back = card.back.trim(),
                cloze = cleanCloze,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteCard(id: Long) {
        database.flashcardsDao().deleteById(id)
    }

    /**
     * Terapkan satu review SM-2 pada kartu; mengembalikan kartu yang sudah
     * diperbarui, atau null bila kartu tidak ada.
     */
    suspend fun reviewCard(id: Long, quality: Int, nowMillis: Long = System.currentTimeMillis()): FlashcardEntity? {
        val card = database.flashcardsDao().getById(id) ?: return null
        val result = sm2Review(card.easeFactor, card.intervalDays, card.repetitions, quality, nowMillis)
        val updated = card.copy(
            easeFactor = result.easeFactor,
            intervalDays = result.intervalDays,
            repetitions = result.repetitions,
            dueAt = result.dueAtMillis,
            lastReviewedAt = nowMillis,
            updatedAt = nowMillis
        )
        database.flashcardsDao().update(updated)
        return updated
    }

    data class ImportResult(val added: Int, val skippedDuplicate: Int, val skippedEmpty: Int)

    /**
     * Impor CSV Anki ke deck. Duplikat dihitung terhadap isi deck (depan sama
     * persis dilewati); baris yang dilewati parser (kolom kurang / depan
     * kosong / duplikat dalam berkas) dihitung sebagai `skippedEmpty`.
     */
    suspend fun importCsv(deckId: Long, text: String): ImportResult {
        require(database.flashcardDecksDao().getById(deckId) != null) { "Deck tidak ditemukan" }
        val parsed = parseAnkiCsv(text)
        require(parsed.cards.size <= ANKI_IMPORT_MAX_CARDS) {
            "Impor dibatasi $ANKI_IMPORT_MAX_CARDS kartu per berkas"
        }
        var added = 0
        var skippedDuplicate = 0
        val now = System.currentTimeMillis()
        val toInsert = mutableListOf<FlashcardEntity>()
        for (card in parsed.cards) {
            if (database.flashcardsDao().countByFront(deckId, card.front) > 0) {
                skippedDuplicate++
            } else {
                toInsert.add(
                    FlashcardEntity(
                        deckId = deckId,
                        front = card.front,
                        back = card.back,
                        cloze = card.cloze,
                        dueAt = now,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
        }
        if (toInsert.isNotEmpty()) {
            database.flashcardsDao().insertAll(toInsert)
            added = toInsert.size
        }
        return ImportResult(added = added, skippedDuplicate = skippedDuplicate, skippedEmpty = parsed.skippedRows)
    }

    data class ExportFile(val fileName: String, val content: String)

    /**
     * Ekspor deck ke CSV Anki — satu berkas per jenis catatan yang ada
     * (Basic dan Cloze adalah jenis catatan Anki yang berbeda dan tidak
     * boleh dicampur dalam satu berkas). Deck tanpa kartu menghasilkan
     * daftar kosong.
     */
    suspend fun exportCsvFiles(deckId: Long): List<ExportFile> {
        val deck = database.flashcardDecksDao().getById(deckId) ?: return emptyList()
        val cards = cards(deckId)
        if (cards.isEmpty()) return emptyList()
        val safeName = deck.name.map {
            if (it.isLetterOrDigit() ||
                it == '-' ||
                it == '_'
            ) {
                it
            } else {
                '_'
            }
        }.joinToString("")
            .ifEmpty { "deck" }
        val files = mutableListOf<ExportFile>()
        if (cards.any { it.cloze == null }) {
            files.add(ExportFile("${safeName}_basic.csv", buildBasicCsv(cards)))
        }
        if (cards.any { it.cloze != null }) {
            files.add(ExportFile("${safeName}_cloze.csv", buildClozeCsv(cards)))
        }
        return files
    }

    private fun requireNonBlankName(name: String): String {
        val clean = name.trim()
        require(clean.isNotEmpty()) { "Nama deck tidak boleh kosong" }
        return clean
    }

    private fun requireNonBlankFront(front: String): String {
        val clean = front.trim()
        require(clean.isNotEmpty()) { "Depan kartu tidak boleh kosong" }
        return clean
    }
}
