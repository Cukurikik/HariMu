package com.harimu.app.core.finance

import androidx.room.withTransaction
import com.harimu.app.core.data.AppDatabase
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/** Belanja satu kategori dalam satu bulan, beserta status dan laju anggarannya. */
data class CategorySpending(
    val category: FinanceCategoryEntity,
    val spentMinor: Long,
    val status: BudgetStatus,
    val dailyRemainingMinor: Long,
    val projectedMinor: Long
)

/** Ringkasan satu bulan: total pemasukan/pengeluaran + belanja per kategori. */
data class MonthlySummary(
    val yearMonth: YearMonth,
    val totalIncomeMinor: Long,
    val totalExpenseMinor: Long,
    val netMinor: Long,
    val perCategory: List<CategorySpending>
)

/** Satu berkas ekspor CSV: nama + isi utuh (ditulis pemanggil ke cacheDir). */
data class FinanceExport(val fileName: String, val content: String)

/**
 * Repository Keuangan Pribadi (G3-A, S-7) — grup baru "Keuangan".
 *
 * Aturan ditegakkan di sini (bukan di UI): nominal > 0, kategori harus ada,
 * deskripsi tidak kosong, kode mata uang 3 huruf, nama kategori unik persis,
 * hapus kategori hanya bila tidak ada transaksi (uang tidak boleh kehilangan
 * kategorinya diam-diam). Semua tulis lewat DAO Room; hapus kategori
 * dibungkus [withTransaction] supaya cek jumlah dan hapus atomik.
 */
class FinanceRepository(private val db: AppDatabase) {
    private val categories = db.financeCategoryDao()
    private val transactions = db.financeTransactionDao()

    fun observeCategories(): Flow<List<FinanceCategoryEntity>> = categories.observeAll()

    fun observeTransactions(yearMonth: YearMonth, zone: ZoneId): Flow<List<FinanceTransactionEntity>> {
        val (start, end) = monthRange(yearMonth, zone)
        return transactions.observeByMonth(start, end)
    }

    /**
     * Seed 10 kategori default sekali — hanya bila tabel masih kosong.
     * Cek + sisip dibungkus SATU transaksi ([withTransaction]) supaya aman
     * terhadap balapan: tanpa transaksi, dua pemanggil serentak (mis. init
     * ViewModel di IO + `ensureDefaultsNow()` dari test) bisa melihat
     * `count()` parsial lalu melewatkan seed-nya sendiri dan mengamati
     * daftar yang belum lengkap (android-ci #196: expected:<10> but
     * was:<3>). Transaksi Room diserialisasi pada satu executor, jadi
     * pemanggil pertama menyisipkan ke-10 nama sekaligus; pemanggil lain
     * melihat `count() == 10` lalu melewatkan sisipan. `insertIgnore` +
     * indeks unik nama tetap jadi pertahanan kedua.
     */
    suspend fun ensureDefaultCategories(): List<FinanceCategoryEntity> {
        db.withTransaction {
            if (categories.count() == 0) {
                val now = System.currentTimeMillis()
                defaultCategories().forEach { name ->
                    categories.insertIgnore(FinanceCategoryEntity(name = name, createdAt = now, updatedAt = now))
                }
            }
        }
        // Daftar sekali baca (first() — Flow Room memancarkan nilai kini lalu
        // tetap terbuka, jadi collect() biasa tidak pernah kembali).
        return categories.observeAll().first()
    }

    suspend fun addCategory(name: String, budgetLimitMinor: Long): Long {
        val cleanName = requireValidCategoryName(name)
        require(budgetLimitMinor >= 0) { "Anggaran tidak boleh negatif." }
        require(categories.getByName(cleanName) == null) { "Kategori \"$cleanName\" sudah ada." }
        val now = System.currentTimeMillis()
        return categories.insert(
            FinanceCategoryEntity(
                name = cleanName,
                budgetLimitMinor = budgetLimitMinor,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun updateCategory(id: Long, name: String, budgetLimitMinor: Long) {
        val cleanName = requireValidCategoryName(name)
        require(budgetLimitMinor >= 0) { "Anggaran tidak boleh negatif." }
        val existing = categories.getById(id) ?: error("Kategori tidak ditemukan.")
        val clash = categories.getByName(cleanName)
        require(clash == null || clash.id == id) { "Kategori \"$cleanName\" sudah ada." }
        categories.update(
            existing.copy(name = cleanName, budgetLimitMinor = budgetLimitMinor, updatedAt = System.currentTimeMillis())
        )
    }

    /**
     * Hapus kategori hanya bila tidak ada transaksi yang memakainya.
     * Kategori berkas uang yang masih terpakai TIDAK boleh hilang —
     * pengguna harus memindahkan/menghapus transaksinya dulu.
     */
    suspend fun deleteCategory(id: Long) {
        db.withTransaction {
            require(transactions.countByCategory(id) == 0) {
                "Kategori masih dipakai transaksi — hapus atau pindahkan transaksinya dulu."
            }
            categories.deleteById(id)
        }
    }

    suspend fun addTransaction(
        type: FinanceType,
        amountMinor: Long,
        currency: String,
        categoryId: Long,
        description: String,
        occurredAt: Long
    ): Long {
        val cleanCurrency = requireValidCurrency(currency)
        val cleanDescription = requireValidDescription(description)
        require(amountMinor > 0) { "Nominal harus lebih dari 0." }
        require(categories.getById(categoryId) != null) { "Kategori tidak ditemukan." }
        val now = System.currentTimeMillis()
        return transactions.insert(
            FinanceTransactionEntity(
                type = type.code,
                amountMinor = amountMinor,
                currency = cleanCurrency,
                categoryId = categoryId,
                description = cleanDescription,
                occurredAt = occurredAt,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun updateTransaction(
        id: Long,
        type: FinanceType,
        amountMinor: Long,
        currency: String,
        categoryId: Long,
        description: String,
        occurredAt: Long
    ) {
        val cleanCurrency = requireValidCurrency(currency)
        val cleanDescription = requireValidDescription(description)
        require(amountMinor > 0) { "Nominal harus lebih dari 0." }
        val existing = transactions.getById(id) ?: error("Transaksi tidak ditemukan.")
        require(categories.getById(categoryId) != null) { "Kategori tidak ditemukan." }
        transactions.update(
            existing.copy(
                type = type.code,
                amountMinor = amountMinor,
                currency = cleanCurrency,
                categoryId = categoryId,
                description = cleanDescription,
                occurredAt = occurredAt,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteTransaction(id: Long) {
        transactions.deleteById(id)
    }

    suspend fun monthlySummary(
        yearMonth: YearMonth,
        zone: ZoneId,
        today: LocalDate = LocalDate.now(zone)
    ): MonthlySummary {
        val (start, end) = monthRange(yearMonth, zone)
        val income = transactions.sumByTypeAndMonth(FinanceType.INCOME.code, start, end)
        val expense = transactions.sumByTypeAndMonth(FinanceType.EXPENSE.code, start, end)
        val daysElapsed = if (today.yearMonth() == yearMonth) daysElapsedInMonth(today) else yearMonth.lengthOfMonth()
        val daysRemaining = if (today.yearMonth() == yearMonth) daysRemainingInMonth(today) else 0
        val perCategory = categories.observeAll().first().map { category ->
            val spent = transactions.sumExpenseByCategoryAndMonth(category.id, start, end)
            CategorySpending(
                category = category,
                spentMinor = spent,
                status = budgetStatus(spent, category.budgetLimitMinor),
                dailyRemainingMinor = dailyRemainingBudget(spent, category.budgetLimitMinor, daysRemaining),
                projectedMinor = projectedMonthEnd(spent, daysElapsed, yearMonth.lengthOfMonth())
            )
        }
        return MonthlySummary(
            yearMonth = yearMonth,
            totalIncomeMinor = income,
            totalExpenseMinor = expense,
            netMinor = income - expense,
            perCategory = perCategory
        )
    }

    /**
     * Ekspor satu bulan sebagai CSV gaya id-ID (pemisah `;`, tanggal
     * ISO `yyyy-MM-dd`, jenis "Pengeluaran"/"Pemasukan"). Nominal diekspor
     * apa adanya dalam minor units + kolom mata uang, supaya impor ulang
     * tidak kehilangan sen. Nama berkas: `keuangan_YYYY-MM.csv`.
     */
    suspend fun exportCsv(yearMonth: YearMonth, zone: ZoneId): FinanceExport {
        val (start, end) = monthRange(yearMonth, zone)
        val rows = transactions.getByMonth(start, end)
        val categoryNames = categories.observeAll().first().associateBy { it.id }
        val dateFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd")
        val body = buildString {
            append("Tanggal;Jenis;Jumlah (minor);Mata Uang;Kategori;Deskripsi\n")
            rows.forEach { row ->
                val date = java.time.Instant.ofEpochMilli(row.occurredAt)
                    .atZone(zone)
                    .toLocalDate()
                    .format(dateFormat)
                val typeLabel = if (row.type == FinanceType.EXPENSE.code) "Pengeluaran" else "Pemasukan"
                val category = categoryNames[row.categoryId]?.name ?: ""
                append(csvCell(date))
                append(';')
                append(csvCell(typeLabel))
                append(';')
                append(row.amountMinor)
                append(';')
                append(csvCell(row.currency))
                append(';')
                append(csvCell(category))
                append(';')
                append(csvCell(row.description))
                append('\n')
            }
        }
        return FinanceExport(fileName = "keuangan_$yearMonth.csv", content = body)
    }

    private fun requireValidCategoryName(name: String): String {
        val clean = name.trim()
        require(clean.isNotEmpty()) { "Nama kategori tidak boleh kosong." }
        return clean
    }

    private fun requireValidDescription(description: String): String {
        val clean = description.trim()
        require(clean.isNotEmpty()) { "Deskripsi tidak boleh kosong." }
        return clean
    }

    private fun requireValidCurrency(currency: String): String {
        val clean = currency.trim().uppercase()
        require(clean.length == 3 && clean.all { it.isLetter() }) {
            "Kode mata uang harus 3 huruf (mis. IDR)."
        }
        return clean
    }
}

private fun LocalDate.yearMonth(): YearMonth = YearMonth.of(year, month)

/** Sel CSV: dikutip bila mengandung `;`, `"` atau baris baru; `"` digandakan. */
internal fun csvCell(value: String): String = if (value.any { it == ';' || it == '"' || it == '\n' || it == '\r' }) {
    "\"" + value.replace("\"", "\"\"") + "\""
} else {
    value
}
