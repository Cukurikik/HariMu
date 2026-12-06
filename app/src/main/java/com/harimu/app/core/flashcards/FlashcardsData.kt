package com.harimu.app.core.flashcards

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Deck flashcard (G2-J, S-6) — grup baru "Belajar".
 *
 * Sepenuhnya lokal (Room v8): tanpa akun, tanpa kunci, tanpa jaringan.
 * Satu deck berisi banyak kartu; penghapusan deck juga menghapus kartunya
 * (di repository — tidak ada foreign key, mengikuti pola G2-I).
 */
@Entity(
    tableName = "flashcard_decks",
    indices = [Index(value = ["updatedAt"])]
)
data class FlashcardDeckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Satu kartu flashcard (G2-J, S-6).
 *
 * `cloze` null berarti kartu Q&A biasa (depan/belakang); bila terisi, kartu
 * adalah cloze — teks lengkap dengan markup `{{c1::jawaban}}` (dan
 * `{{c1::jawaban::petunjuk}}`), sementara `back` dipakai sebagai Extra
 * (konteks tambahan, boleh kosong). `front` pada kartu cloze menyimpan teks
 * yang sama dengan `cloze` agar pencarian/dedup tetap memakai satu kolom.
 *
 * Status SM-2: `easeFactor` (awal 2.5, lantai 1.3), `intervalDays` (0 =
 * belum pernah direview), `repetitions` (0 = baru), `dueAt` (epoch ms;
 * kartu baru langsung jatuh tempo), `lastReviewedAt` null bila belum
 * pernah direview. `front` pada kartu cloze boleh berupa label pendek
 * (bila kosong saat dibuat, repository mengisinya dengan teks cloze) —
 * layar belajar selalu memakai `cloze` untuk kartu cloze, bukan `front`.
 */
@Entity(
    tableName = "flashcards",
    indices = [
        Index(value = ["deckId", "dueAt"]),
        Index(value = ["dueAt"])
    ]
)
data class FlashcardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deckId: Long,
    val front: String,
    val back: String = "",
    val cloze: String? = null,
    val easeFactor: Double = 2.5,
    val intervalDays: Int = 0,
    val repetitions: Int = 0,
    val dueAt: Long = System.currentTimeMillis(),
    val lastReviewedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface FlashcardDecksDao {
    @Query("SELECT * FROM flashcard_decks ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<FlashcardDeckEntity>>

    @Query("SELECT * FROM flashcard_decks WHERE id = :id")
    suspend fun getById(id: Long): FlashcardDeckEntity?

    @Insert
    suspend fun insert(deck: FlashcardDeckEntity): Long

    @Update
    suspend fun update(deck: FlashcardDeckEntity)

    @Query("DELETE FROM flashcard_decks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM flashcard_decks")
    suspend fun count(): Int
}

@Dao
interface FlashcardsDao {
    @Query("SELECT * FROM flashcards WHERE deckId = :deckId ORDER BY dueAt ASC, createdAt ASC")
    fun observeByDeck(deckId: Long): Flow<List<FlashcardEntity>>

    /**
     * Kartu yang jatuh tempo — yang paling lama jatuh tempo dulu, lalu yang
     * paling sulit (easeFactor terendah) dulu: "study weakest cards first"
     * (skill `flashcard`).
     */
    @Query(
        "SELECT * FROM flashcards WHERE deckId = :deckId AND dueAt <= :now " +
            "ORDER BY dueAt ASC, easeFactor ASC"
    )
    fun observeDue(deckId: Long, now: Long): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE id = :id")
    suspend fun getById(id: Long): FlashcardEntity?

    @Insert
    suspend fun insert(card: FlashcardEntity): Long

    @Insert
    suspend fun insertAll(cards: List<FlashcardEntity>): List<Long>

    @Update
    suspend fun update(card: FlashcardEntity)

    @Query("DELETE FROM flashcards WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM flashcards WHERE deckId = :deckId")
    suspend fun deleteByDeckId(deckId: Long)

    @Query("SELECT COUNT(*) FROM flashcards WHERE deckId = :deckId")
    suspend fun countByDeck(deckId: Long): Int

    @Query("SELECT COUNT(*) FROM flashcards WHERE deckId = :deckId AND dueAt <= :now")
    suspend fun countDue(deckId: Long, now: Long): Int

    @Query("SELECT COUNT(*) FROM flashcards WHERE deckId = :deckId AND front = :front")
    suspend fun countByFront(deckId: Long, front: String): Int
}
