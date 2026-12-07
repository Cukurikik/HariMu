package com.harimu.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.data.AppDatabase
import com.harimu.app.core.finance.BudgetStatus
import com.harimu.app.core.finance.FinanceRepository
import com.harimu.app.core.finance.FinanceType
import com.harimu.app.core.finance.budgetStatus
import com.harimu.app.core.finance.csvCell
import com.harimu.app.core.finance.dailyRemainingBudget
import com.harimu.app.core.finance.daysElapsedInMonth
import com.harimu.app.core.finance.daysRemainingInMonth
import com.harimu.app.core.finance.defaultCategories
import com.harimu.app.core.finance.financeTypeFrom
import com.harimu.app.core.finance.formatMinorAmount
import com.harimu.app.core.finance.minorUnitScale
import com.harimu.app.core.finance.monthKey
import com.harimu.app.core.finance.monthRange
import com.harimu.app.core.finance.projectedMonthEnd
import com.harimu.app.core.toolapi.DedicatedScreenRoute
import com.harimu.app.core.toolapi.ToolGroup
import com.harimu.app.core.toolapi.ToolRegistry
import com.harimu.app.feature.studios.FinanceViewModel
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test Keuangan Pribadi (KEU-01, G3-A, S-7): logika anggaran murni,
 * repository Room v9, ViewModel, dan registrasi tool.
 *
 * Pola yang sama dengan FlashcardsTest (G2-J): DB in-memory Robolectric,
 * zona UTC eksplisit untuk tanggal, `suspend fun …Now()` di ViewModel
 * dipanggil via `runBlocking`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class FinanceTest {

    private val utc = ZoneId.of("UTC")
    private val january2026 = YearMonth.of(2026, 1)
    private val jan15 = LocalDate.of(2026, 1, 15)

    private lateinit var db: AppDatabase
    private lateinit var repository: FinanceRepository

    private fun at(day: Int, hour: Int = 12): Long =
        LocalDate.of(2026, 1, day).atStartOfDay(utc).toInstant().toEpochMilli() + hour * 3_600_000L

    private suspend fun categoryId(name: String): Long =
        repository.observeCategories().first().first { it.name == name }.id

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = FinanceRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    // ---- Logika anggaran murni ----

    @Test
    fun budgetStatus_noBudgetWhenZeroOrNegative() {
        assertEquals(BudgetStatus.TANPA_ANGGARAN, budgetStatus(0, 0))
        assertEquals(BudgetStatus.TANPA_ANGGARAN, budgetStatus(50_000, 0))
        assertEquals(BudgetStatus.TANPA_ANGGARAN, budgetStatus(50_000, -1))
    }

    @Test
    fun budgetStatus_safeBelow75() {
        assertEquals(BudgetStatus.AMAN, budgetStatus(0, 100_000))
        assertEquals(BudgetStatus.AMAN, budgetStatus(74_000, 100_000))
        assertEquals(BudgetStatus.AMAN, budgetStatus(74_999, 100_000))
    }

    @Test
    fun budgetStatus_warningAt75Below90() {
        assertEquals(BudgetStatus.PERINGATAN, budgetStatus(75_000, 100_000))
        assertEquals(BudgetStatus.PERINGATAN, budgetStatus(89_000, 100_000))
        assertEquals(BudgetStatus.PERINGATAN, budgetStatus(89_999, 100_000))
    }

    @Test
    fun budgetStatus_criticalAt90To100() {
        assertEquals(BudgetStatus.KRITIS, budgetStatus(90_000, 100_000))
        assertEquals(BudgetStatus.KRITIS, budgetStatus(99_999, 100_000))
        assertEquals(BudgetStatus.KRITIS, budgetStatus(100_000, 100_000))
    }

    @Test
    fun budgetStatus_overAbove100() {
        assertEquals(BudgetStatus.LEWAT, budgetStatus(100_001, 100_000))
        assertEquals(BudgetStatus.LEWAT, budgetStatus(150_000, 100_000))
    }

    @Test
    fun monthKey_respectsZone() {
        // 2025-12-31T20:00Z masih Desember di UTC, sudah 1 Januari di WIB.
        val instant = 1_767_225_600_000L - 4 * 3_600_000L
        assertEquals(YearMonth.of(2025, 12), monthKey(instant, utc))
        assertEquals(YearMonth.of(2026, 1), monthKey(instant, ZoneId.of("Asia/Jakarta")))
        assertEquals(YearMonth.of(2026, 1), monthKey(1_767_225_600_000L + 12 * 3_600_000L, utc))
    }

    @Test
    fun monthRange_january2026Utc() {
        val (start, end) = monthRange(january2026, utc)
        assertEquals(1_767_225_600_000L, start)
        assertEquals(1_769_904_000_000L, end)
    }

    @Test
    fun daysElapsedAndRemaining_january() {
        assertEquals(15, daysElapsedInMonth(jan15))
        assertEquals(16, daysRemainingInMonth(jan15))
        assertEquals(0, daysRemainingInMonth(LocalDate.of(2026, 1, 31)))
        assertEquals(27, daysRemainingInMonth(LocalDate.of(2026, 2, 1)))
    }

    @Test
    fun dailyRemainingBudget_dividesByRemainingDays() {
        assertEquals(5_000L, dailyRemainingBudget(50_000, 100_000, 10))
        assertEquals(-5_000L, dailyRemainingBudget(150_000, 100_000, 10))
        // Hari tersisa 0 tidak boleh membagi nol — jatuh ke pembagi 1.
        assertEquals(50_000L, dailyRemainingBudget(50_000, 100_000, 0))
    }

    @Test
    fun projectedMonthEnd_scalesByDays() {
        assertEquals(1_033_333L, projectedMonthEnd(500_000, 15, 31))
        assertEquals(0L, projectedMonthEnd(0, 15, 31))
    }

    @Test
    fun minorUnitScale_idrZeroOthersTwo() {
        assertEquals(0, minorUnitScale("IDR"))
        assertEquals(0, minorUnitScale("idr"))
        assertEquals(2, minorUnitScale("USD"))
        assertEquals(2, minorUnitScale("EUR"))
    }

    @Test
    fun formatMinorAmount_idrContainsRupiahGrouping() {
        val formatted = formatMinorAmount(45_000, "IDR")
        assertTrue("harus diawali Rp: $formatted", formatted.startsWith("Rp"))
        assertTrue("harus mengelompokkan ribuan: $formatted", formatted.contains("45.000"))
        assertTrue(formatMinorAmount(0, "IDR").contains("0"))
    }

    @Test
    fun formatMinorAmount_usdExact() {
        assertEquals("$45.67", formatMinorAmount(4_567, "USD", Locale.US))
        assertEquals("$0.00", formatMinorAmount(0, "USD", Locale.US))
    }

    @Test
    fun financeTypeFrom_roundTripAndUnknown() {
        assertEquals(FinanceType.EXPENSE, financeTypeFrom("EXPENSE"))
        assertEquals(FinanceType.INCOME, financeTypeFrom("INCOME"))
        assertEquals(null, financeTypeFrom("X"))
        assertEquals(null, financeTypeFrom(""))
    }

    @Test
    fun defaultCategories_tenIndonesianNames() {
        val categories = defaultCategories()
        assertEquals(10, categories.size)
        assertEquals(10, categories.toSet().size)
        assertEquals("Tempat Tinggal", categories.first())
        assertTrue(categories.contains("Makanan"))
        assertTrue(categories.contains("Lainnya"))
    }

    @Test
    fun csvCell_quotesSeparatorsAndQuotes() {
        assertEquals("plain", csvCell("plain"))
        assertEquals("\"a;b\"", csvCell("a;b"))
        assertEquals("\"a\"\"b\"", csvCell("a\"b"))
        assertEquals("\"a\nb\"", csvCell("a\nb"))
    }

    // ---- Repository: kategori ----

    @Test
    fun seed_insertsTenDefaultCategoriesOnce() = runBlocking {
        val first = repository.ensureDefaultCategories()
        assertEquals(10, first.size)
        val second = repository.ensureDefaultCategories()
        assertEquals(10, second.size)
        assertEquals(first.map { it.name }, second.map { it.name })
    }

    @Test
    fun addCategory_trimsNameAndStoresBudget() = runBlocking {
        val id = repository.addCategory("  Baru  ", 250_000)
        assertTrue(id > 0)
        val stored = repository.observeCategories().first().first { it.id == id }
        assertEquals("Baru", stored.name)
        assertEquals(250_000L, stored.budgetLimitMinor)
    }

    @Test
    fun addCategory_duplicateNameThrows() = runBlocking {
        repository.addCategory("Makanan", 0)
        try {
            repository.addCategory("Makanan", 0)
            throw AssertionError("seharusnya melempar IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("sudah ada"))
        }
    }

    @Test
    fun addCategory_blankNameThrows() = runBlocking {
        try {
            repository.addCategory("   ", 0)
            throw AssertionError("seharusnya melempar IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("kosong"))
        }
    }

    @Test
    fun addCategory_negativeBudgetThrows() = runBlocking {
        try {
            repository.addCategory("Baru", -1)
            throw AssertionError("seharusnya melempar IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("negatif"))
        }
    }

    @Test
    fun updateCategory_renamesAndChangesBudget() = runBlocking {
        val id = repository.addCategory("Lama", 0)
        repository.updateCategory(id, "Baru", 100_000)
        val stored = repository.observeCategories().first().first { it.id == id }
        assertEquals("Baru", stored.name)
        assertEquals(100_000L, stored.budgetLimitMinor)
    }

    @Test
    fun updateCategory_nameClashThrows() = runBlocking {
        val first = repository.addCategory("Satu", 0)
        repository.addCategory("Dua", 0)
        try {
            repository.updateCategory(first, "Dua", 0)
            throw AssertionError("seharusnya melempar IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("sudah ada"))
        }
    }

    @Test
    fun updateCategory_unknownIdThrows() = runBlocking {
        try {
            repository.updateCategory(999_999, "Hantu", 0)
            throw AssertionError("seharusnya melempar IllegalStateException")
        } catch (expected: IllegalStateException) {
            assertTrue(expected.message!!.contains("tidak ditemukan"))
        }
    }

    @Test
    fun deleteCategory_emptySucceeds() = runBlocking {
        val id = repository.addCategory("Sementara", 0)
        repository.deleteCategory(id)
        assertTrue(repository.observeCategories().first().none { it.id == id })
    }

    @Test
    fun deleteCategory_withTransactionsThrows() = runBlocking {
        repository.ensureDefaultCategories()
        val food = categoryId("Makanan")
        repository.addTransaction(FinanceType.EXPENSE, 10_000, "IDR", food, "Jajan", at(5))
        try {
            repository.deleteCategory(food)
            throw AssertionError("seharusnya melempar IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("masih dipakai"))
        }
        assertTrue(repository.observeCategories().first().any { it.id == food })
    }

    @Test
    fun deleteCategory_afterRemovingTransactionsSucceeds() = runBlocking {
        repository.ensureDefaultCategories()
        val food = categoryId("Makanan")
        val txId = repository.addTransaction(FinanceType.EXPENSE, 10_000, "IDR", food, "Jajan", at(5))
        repository.deleteTransaction(txId)
        repository.deleteCategory(food)
        assertTrue(repository.observeCategories().first().none { it.id == food })
    }

    // ---- Repository: transaksi ----

    @Test
    fun addTransaction_storesExpenseFields() = runBlocking {
        repository.ensureDefaultCategories()
        val food = categoryId("Makanan")
        val id = repository.addTransaction(FinanceType.EXPENSE, 45_000, "IDR", food, "Makan siang", at(10))
        assertTrue(id > 0)
        val stored = repository.observeTransactions(january2026, utc).first().first { it.id == id }
        assertEquals("EXPENSE", stored.type)
        assertEquals(45_000L, stored.amountMinor)
        assertEquals("IDR", stored.currency)
        assertEquals(food, stored.categoryId)
        assertEquals("Makan siang", stored.description)
    }

    @Test
    fun addTransaction_zeroAmountThrows() = runBlocking {
        repository.ensureDefaultCategories()
        val food = categoryId("Makanan")
        try {
            repository.addTransaction(FinanceType.EXPENSE, 0, "IDR", food, "Nol", at(5))
            throw AssertionError("seharusnya melempar IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("lebih dari 0"))
        }
    }

    @Test
    fun addTransaction_negativeAmountThrows() = runBlocking {
        repository.ensureDefaultCategories()
        val food = categoryId("Makanan")
        try {
            repository.addTransaction(FinanceType.EXPENSE, -100, "IDR", food, "Minus", at(5))
            throw AssertionError("seharusnya melempar IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("lebih dari 0"))
        }
    }

    @Test
    fun addTransaction_unknownCategoryThrows() = runBlocking {
        try {
            repository.addTransaction(FinanceType.EXPENSE, 10_000, "IDR", 999_999, "Hantu", at(5))
            throw AssertionError("seharusnya melempar IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("tidak ditemukan"))
        }
    }

    @Test
    fun addTransaction_blankDescriptionThrows() = runBlocking {
        repository.ensureDefaultCategories()
        val food = categoryId("Makanan")
        try {
            repository.addTransaction(FinanceType.EXPENSE, 10_000, "IDR", food, "   ", at(5))
            throw AssertionError("seharusnya melempar IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("kosong"))
        }
    }

    @Test
    fun addTransaction_badCurrencyThrows() = runBlocking {
        repository.ensureDefaultCategories()
        val food = categoryId("Makanan")
        try {
            repository.addTransaction(FinanceType.EXPENSE, 10_000, "ID", food, "Dua huruf", at(5))
            throw AssertionError("seharusnya melempar IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("3 huruf"))
        }
    }

    @Test
    fun addTransaction_lowercaseCurrencyNormalizedToUppercase() = runBlocking {
        repository.ensureDefaultCategories()
        val food = categoryId("Makanan")
        val id = repository.addTransaction(FinanceType.EXPENSE, 4_567, "usd", food, "Dolar", at(5))
        val stored = repository.observeTransactions(january2026, utc).first().first { it.id == id }
        assertEquals("USD", stored.currency)
    }

    @Test
    fun updateTransaction_changesAmountAndDescription() = runBlocking {
        repository.ensureDefaultCategories()
        val food = categoryId("Makanan")
        val transport = categoryId("Transportasi")
        val id = repository.addTransaction(FinanceType.EXPENSE, 10_000, "IDR", food, "Lama", at(5))
        repository.updateTransaction(id, FinanceType.EXPENSE, 20_000, "IDR", transport, "Baru", at(6))
        val stored = repository.observeTransactions(january2026, utc).first().first { it.id == id }
        assertEquals(20_000L, stored.amountMinor)
        assertEquals(transport, stored.categoryId)
        assertEquals("Baru", stored.description)
        assertEquals(at(6), stored.occurredAt)
    }

    @Test
    fun updateTransaction_unknownIdThrows() = runBlocking {
        repository.ensureDefaultCategories()
        val food = categoryId("Makanan")
        try {
            repository.updateTransaction(999_999, FinanceType.EXPENSE, 10_000, "IDR", food, "Hantu", at(5))
            throw AssertionError("seharusnya melempar IllegalStateException")
        } catch (expected: IllegalStateException) {
            assertTrue(expected.message!!.contains("tidak ditemukan"))
        }
    }

    @Test
    fun deleteTransaction_removesRow() = runBlocking {
        repository.ensureDefaultCategories()
        val food = categoryId("Makanan")
        val id = repository.addTransaction(FinanceType.EXPENSE, 10_000, "IDR", food, "Hapus saya", at(5))
        repository.deleteTransaction(id)
        assertTrue(repository.observeTransactions(january2026, utc).first().none { it.id == id })
    }

    // ---- Repository: ringkasan + ekspor ----

    private suspend fun seedJanuaryLedger() {
        repository.ensureDefaultCategories()
        val food = categoryId("Makanan")
        val transport = categoryId("Transportasi")
        repository.addTransaction(FinanceType.EXPENSE, 500_000, "IDR", food, "Belanja bulanan", at(5))
        repository.addTransaction(FinanceType.EXPENSE, 1_000_000, "IDR", transport, "Bensin", at(10))
        repository.addTransaction(FinanceType.INCOME, 2_000_000, "IDR", food, "Gaji", at(1))
        // Februari — harus dikecualikan dari ringkasan Januari.
        val feb1 = LocalDate.of(2026, 2, 1).atStartOfDay(utc).toInstant().toEpochMilli() + 12 * 3_600_000L
        repository.addTransaction(FinanceType.EXPENSE, 100_000, "IDR", food, "Februari", feb1)
    }

    @Test
    fun monthlySummary_totalsAndPerCategory() = runBlocking {
        seedJanuaryLedger()
        val summary = repository.monthlySummary(january2026, utc, jan15)
        assertEquals(2_000_000L, summary.totalIncomeMinor)
        assertEquals(1_500_000L, summary.totalExpenseMinor)
        assertEquals(500_000L, summary.netMinor)
        val food = summary.perCategory.first { it.category.name == "Makanan" }
        assertEquals(500_000L, food.spentMinor)
        assertEquals(BudgetStatus.TANPA_ANGGARAN, food.status)
        val transport = summary.perCategory.first { it.category.name == "Transportasi" }
        assertEquals(1_000_000L, transport.spentMinor)
        assertEquals(10, summary.perCategory.size)
    }

    @Test
    fun monthlySummary_statusAndPace() = runBlocking {
        seedJanuaryLedger()
        val foodId = categoryId("Makanan")
        repository.updateCategory(foodId, "Makanan", 600_000)
        val summary = repository.monthlySummary(january2026, utc, jan15)
        val food = summary.perCategory.first { it.category.name == "Makanan" }
        // 500.000 / 600.000 = 0,833 → PERINGATAN; sisa harian (600.000−500.000)/16.
        assertEquals(BudgetStatus.PERINGATAN, food.status)
        assertEquals(6_250L, food.dailyRemainingMinor)
        assertEquals(1_033_333L, food.projectedMinor)
    }

    @Test
    fun monthlySummary_excludesOtherMonth() = runBlocking {
        seedJanuaryLedger()
        val february = repository.monthlySummary(YearMonth.of(2026, 2), utc, LocalDate.of(2026, 2, 1))
        assertEquals(0L, february.totalIncomeMinor)
        assertEquals(100_000L, february.totalExpenseMinor)
        assertEquals(-100_000L, february.netMinor)
    }

    @Test
    fun transactionsFlow_onlySelectedMonth() = runBlocking {
        seedJanuaryLedger()
        assertEquals(3, repository.observeTransactions(january2026, utc).first().size)
        assertEquals(1, repository.observeTransactions(YearMonth.of(2026, 2), utc).first().size)
    }

    @Test
    fun exportCsv_headerRowsAndQuoting() = runBlocking {
        repository.ensureDefaultCategories()
        val food = categoryId("Makanan")
        val other = categoryId("Lainnya")
        val transport = categoryId("Transportasi")
        repository.addTransaction(FinanceType.EXPENSE, 75_000, "IDR", food, "Belanja; pasar", at(5))
        repository.addTransaction(FinanceType.INCOME, 2_000_000, "IDR", other, "Gaji", at(10))
        repository.addTransaction(FinanceType.EXPENSE, 100_000, "IDR", transport, "Bensin", at(20))
        val export = repository.exportCsv(january2026, utc)
        assertEquals("keuangan_2026-01.csv", export.fileName)
        val lines = export.content.trimEnd().split("\n")
        assertEquals(4, lines.size)
        assertEquals("Tanggal;Jenis;Jumlah (minor);Mata Uang;Kategori;Deskripsi", lines[0])
        assertEquals("2026-01-05;Pengeluaran;75000;IDR;Makanan;\"Belanja; pasar\"", lines[1])
        assertEquals("2026-01-10;Pemasukan;2000000;IDR;Lainnya;Gaji", lines[2])
        assertEquals("2026-01-20;Pengeluaran;100000;IDR;Transportasi;Bensin", lines[3])
    }

    // ---- ViewModel ----

    @Test
    fun viewModel_addCategoryAndTransactionNow() = runBlocking {
        val viewModel = FinanceViewModel(repository, utc)
        viewModel.ensureDefaultsNow()
        val food = categoryId("Makanan")
        val id = viewModel.addTransactionNow(FinanceType.EXPENSE, 25_000, "IDR", food, "Via VM", at(7))
        assertTrue(id > 0)
        assertEquals(1, repository.observeTransactions(january2026, utc).first().size)
        val summary = viewModel.monthlySummaryNow(january2026, jan15)
        assertEquals(25_000L, summary.totalExpenseMinor)
    }

    @Test
    fun viewModel_monthlySummaryNowMatchesRepository() = runBlocking {
        seedJanuaryLedger()
        val viewModel = FinanceViewModel(repository, utc)
        val viaVm = viewModel.monthlySummaryNow(january2026, jan15)
        val viaRepo = repository.monthlySummary(january2026, utc, jan15)
        assertEquals(viaRepo.totalIncomeMinor, viaVm.totalIncomeMinor)
        assertEquals(viaRepo.totalExpenseMinor, viaVm.totalExpenseMinor)
        assertEquals(viaRepo.perCategory.size, viaVm.perCategory.size)
    }

    @Test
    fun viewModel_ensureDefaultsNowSeedsTen() = runBlocking {
        val viewModel = FinanceViewModel(repository, utc)
        viewModel.ensureDefaultsNow()
        assertEquals(10, repository.observeCategories().first().size)
    }

    /**
     * Regresi balapan seed (android-ci #196 attempt 1+2, 7 Des 2026):
     * `FinanceViewModel.init` men-seed kategori default di `Dispatchers.IO`
     * sementara `ensureDefaultsNow()` dipanggil dari thread test — bila
     * `ensureDefaultCategories()` hanya cek `count() == 0` lalu sisipkan
     * satu-satu tanpa transaksi, pemanggil yang melihat hitungan parsial
     * (mis. 3 dari 10) melewatkan seed-nya sendiri lalu mengamati daftar
     * parsial itu (`expected:<10> but was:<3>`, 0,054 detik, 1033 test
     * 1 failed). Tiap pemanggil serentak harus melihat tepat 10.
     */
    @Test
    fun ensureDefaults_concurrentSeedingStaysExactlyTen() = runBlocking {
        repeat(10) { round ->
            val freshDb = Room.inMemoryDatabaseBuilder(
                ApplicationProvider.getApplicationContext<Context>(),
                AppDatabase::class.java
            ).allowMainThreadQueries().build()
            val freshRepository = FinanceRepository(freshDb)
            try {
                val viewModelDeferred = async(Dispatchers.IO) {
                    FinanceViewModel(freshRepository, utc)
                }
                val results = (1..10).map {
                    async(Dispatchers.IO) { freshRepository.ensureDefaultCategories() }
                }.awaitAll()
                viewModelDeferred.await()
                assertTrue(
                    "ronde $round: semua pemanggil harus melihat 10 kategori, dapat ${results.map { it.size }}",
                    results.all { it.size == 10 }
                )
                assertEquals(10, freshRepository.observeCategories().first().size)
            } finally {
                freshDb.close()
            }
        }
    }

    // ---- Registrasi tool ----

    @Test
    fun keu01_registeredInKeuanganGroupWithoutConsent() {
        val tool = ToolRegistry.findById("KEU-01")
        assertNotNull("KEU-01 harus terdaftar", tool)
        assertEquals(ToolGroup.KEUANGAN, tool!!.group)
        assertEquals(DedicatedScreenRoute.FINANCE, tool.dedicatedRoute)
        assertFalse("KEU-01 lokal — tidak perlu consent", tool.requiresUploadConsent)
        assertFalse("KEU-01 tidak butuh jaringan", tool.requiresNetwork)
    }

    @Test
    fun keuanganGroup_hasExactlyOneTool() {
        assertEquals(1, ToolRegistry.allTools.count { it.group == ToolGroup.KEUANGAN })
        assertTrue(ToolGroup.entries.contains(ToolGroup.KEUANGAN))
    }
}
