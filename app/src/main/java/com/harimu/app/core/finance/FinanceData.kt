package com.harimu.app.core.finance

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Kategori keuangan (G3-A, S-7) — grup baru "Keuangan".
 *
 * Sepenuhnya lokal (Room v9): tanpa akun, tanpa kunci, tanpa jaringan.
 * `budgetLimitMinor` adalah anggaran bulanan kategori ini dalam minor
 * units (lihat [minorUnitScale]); 0 berarti tanpa batas (status
 * [BudgetStatus.TANPA_ANGGARAN]). Nama unik — repository menolak nama
 * ganda persis dan indeks unik di sini adalah pertahanan kedua.
 */
@Entity(
    tableName = "finance_categories",
    indices = [Index(value = ["name"], unique = true)]
)
data class FinanceCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val budgetLimitMinor: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Satu transaksi keuangan (G3-A, S-7).
 *
 * `type` menyimpan kode [FinanceType] ("EXPENSE"/"INCOME") sebagai String
 * — bukan enum Room — supaya skema JSON 9.json eksplisit (affinity TEXT)
 * dan migrasi bisa ditulis tangan tanpa konverter. `amountMinor` adalah
 * nominal dalam minor units mata uang `currency` (IDR: 1 unit = Rp1,
 * lihat [minorUnitScale]); `currency` default "IDR". `occurredAt` adalah
 * tanggal transaksi (epoch ms, boleh masa lalu atau masa depan — transaksi
 * berencana tidak dilarang); `createdAt`/`updatedAt` adalah stempel baris.
 */
@Entity(
    tableName = "finance_transactions",
    indices = [
        Index(value = ["categoryId", "occurredAt"]),
        Index(value = ["occurredAt"])
    ]
)
data class FinanceTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val amountMinor: Long,
    val currency: String = FINANCE_CURRENCY_DEFAULT,
    val categoryId: Long,
    val description: String,
    val occurredAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface FinanceCategoryDao {
    @Query("SELECT * FROM finance_categories ORDER BY name ASC")
    fun observeAll(): Flow<List<FinanceCategoryEntity>>

    @Query("SELECT * FROM finance_categories WHERE id = :id")
    suspend fun getById(id: Long): FinanceCategoryEntity?

    @Query("SELECT * FROM finance_categories WHERE name = :name")
    suspend fun getByName(name: String): FinanceCategoryEntity?

    @Insert
    suspend fun insert(category: FinanceCategoryEntity): Long

    /** Seed aman terhadap balapan: nama ganda diabaikan (indeks unik nama). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(category: FinanceCategoryEntity): Long

    @Update
    suspend fun update(category: FinanceCategoryEntity)

    @Query("DELETE FROM finance_categories WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM finance_categories")
    suspend fun count(): Int
}

@Dao
interface FinanceTransactionDao {
    @Query(
        "SELECT * FROM finance_transactions WHERE occurredAt >= :start AND occurredAt < :end " +
            "ORDER BY occurredAt DESC, createdAt DESC"
    )
    fun observeByMonth(start: Long, end: Long): Flow<List<FinanceTransactionEntity>>

    /** Satu bulan untuk ekspor CSV — kronologis menaik (buku besar dibaca dari awal). */
    @Query(
        "SELECT * FROM finance_transactions WHERE occurredAt >= :start AND occurredAt < :end " +
            "ORDER BY occurredAt ASC, createdAt ASC"
    )
    suspend fun getByMonth(start: Long, end: Long): List<FinanceTransactionEntity>

    @Query(
        "SELECT * FROM finance_transactions WHERE categoryId = :categoryId " +
            "ORDER BY occurredAt DESC, createdAt DESC"
    )
    fun observeByCategory(categoryId: Long): Flow<List<FinanceTransactionEntity>>

    @Query("SELECT * FROM finance_transactions WHERE id = :id")
    suspend fun getById(id: Long): FinanceTransactionEntity?

    @Insert
    suspend fun insert(transaction: FinanceTransactionEntity): Long

    @Update
    suspend fun update(transaction: FinanceTransactionEntity)

    @Query("DELETE FROM finance_transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM finance_transactions WHERE categoryId = :categoryId")
    suspend fun countByCategory(categoryId: Long): Int

    @Query(
        "SELECT COALESCE(SUM(amountMinor), 0) FROM finance_transactions " +
            "WHERE type = :type AND occurredAt >= :start AND occurredAt < :end"
    )
    suspend fun sumByTypeAndMonth(type: String, start: Long, end: Long): Long

    @Query(
        "SELECT COALESCE(SUM(amountMinor), 0) FROM finance_transactions " +
            "WHERE type = 'EXPENSE' AND categoryId = :categoryId " +
            "AND occurredAt >= :start AND occurredAt < :end"
    )
    suspend fun sumExpenseByCategoryAndMonth(categoryId: Long, start: Long, end: Long): Long
}
