package com.harimu.app.feature.studios

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harimu.app.core.finance.FinanceExport
import com.harimu.app.core.finance.FinanceRepository
import com.harimu.app.core.finance.FinanceType
import com.harimu.app.core.finance.MonthlySummary
import com.harimu.app.core.finance.monthKey
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel Keuangan Pribadi (KEU-01, Gelombang 3-A).
 *
 * Kategori diamati langsung dari Room lewat [FinanceRepository] (Flow)
 * sehingga layar selalu mencerminkan isi database tanpa refresh manual.
 * Transaksi bulan terpilih diamati lewat [transactionsFlow]; ringkasan
 * bulan dihitung ulang tiap bulan berubah ([selectMonth]) dan disimpan di
 * [summary]. Operasi inti berbentuk `suspend fun …Now()` agar test bisa
 * memanggilnya langsung via `runBlocking` tanpa memompa Main dispatcher;
 * pembungkus `viewModelScope` untuk layar hanya meneruskan dan menampung
 * pesan error.
 *
 * Validasi (nominal > 0, kategori harus ada, deskripsi tidak kosong, nama
 * kategori unik, hapus kategori hanya bila kosong) melempar
 * [IllegalArgumentException]/[IllegalStateException] dari repository —
 * layar menangkapnya menjadi [UiState.errorMessage]; test mengasert
 * lemparan itu langsung.
 */
class FinanceViewModel(
    private val repository: FinanceRepository,
    private val zone: ZoneId = ZoneId.systemDefault(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    data class UiState(val errorMessage: String? = null, val infoMessage: String? = null)

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _selectedMonth = MutableStateFlow(monthKey(System.currentTimeMillis(), zone))
    val selectedMonth: StateFlow<YearMonth> = _selectedMonth.asStateFlow()

    private val _summary = MutableStateFlow<MonthlySummary?>(null)
    val summary: StateFlow<MonthlySummary?> = _summary.asStateFlow()

    val categories = repository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun transactionsFlow(yearMonth: YearMonth) = repository.observeTransactions(yearMonth, zone)

    init {
        viewModelScope.launch(ioDispatcher) {
            runCatching {
                repository.ensureDefaultCategories()
                refreshSummary()
            }.onFailure { _state.value = UiState(errorMessage = it.message) }
        }
    }

    fun clearMessage() {
        _state.value = UiState()
    }

    fun selectMonth(yearMonth: YearMonth) {
        _selectedMonth.value = yearMonth
        viewModelScope.launch(ioDispatcher) {
            runCatching { refreshSummary() }
                .onFailure { _state.value = UiState(errorMessage = it.message) }
        }
    }

    private suspend fun refreshSummary() {
        _summary.value = repository.monthlySummary(
            _selectedMonth.value,
            zone,
            LocalDate.now(zone)
        )
    }

    suspend fun monthlySummaryNow(yearMonth: YearMonth, today: LocalDate = LocalDate.now(zone)): MonthlySummary =
        repository.monthlySummary(yearMonth, zone, today)

    suspend fun ensureDefaultsNow() {
        repository.ensureDefaultCategories()
    }

    suspend fun addCategoryNow(name: String, budgetLimitMinor: Long): Long =
        repository.addCategory(name, budgetLimitMinor)

    suspend fun updateCategoryNow(id: Long, name: String, budgetLimitMinor: Long) {
        repository.updateCategory(id, name, budgetLimitMinor)
    }

    suspend fun deleteCategoryNow(id: Long) {
        repository.deleteCategory(id)
    }

    suspend fun addTransactionNow(
        type: FinanceType,
        amountMinor: Long,
        currency: String,
        categoryId: Long,
        description: String,
        occurredAt: Long
    ): Long = repository.addTransaction(type, amountMinor, currency, categoryId, description, occurredAt)

    suspend fun updateTransactionNow(
        id: Long,
        type: FinanceType,
        amountMinor: Long,
        currency: String,
        categoryId: Long,
        description: String,
        occurredAt: Long
    ) {
        repository.updateTransaction(id, type, amountMinor, currency, categoryId, description, occurredAt)
    }

    suspend fun deleteTransactionNow(id: Long) {
        repository.deleteTransaction(id)
    }

    suspend fun exportCsvNow(yearMonth: YearMonth): FinanceExport = repository.exportCsv(yearMonth, zone)

    fun addCategory(name: String, budgetLimitMinor: Long) {
        viewModelScope.launch(ioDispatcher) {
            runCatching { addCategoryNow(name, budgetLimitMinor) }
                .onFailure { _state.value = UiState(errorMessage = it.message) }
        }
    }

    fun updateCategory(id: Long, name: String, budgetLimitMinor: Long) {
        viewModelScope.launch(ioDispatcher) {
            runCatching { updateCategoryNow(id, name, budgetLimitMinor) }
                .onFailure { _state.value = UiState(errorMessage = it.message) }
        }
    }

    fun deleteCategory(id: Long) {
        viewModelScope.launch(ioDispatcher) {
            runCatching { deleteCategoryNow(id) }
                .onFailure { _state.value = UiState(errorMessage = it.message) }
        }
    }

    fun addTransaction(
        type: FinanceType,
        amountMinor: Long,
        currency: String,
        categoryId: Long,
        description: String,
        occurredAt: Long
    ) {
        viewModelScope.launch(ioDispatcher) {
            runCatching {
                addTransactionNow(type, amountMinor, currency, categoryId, description, occurredAt)
                refreshSummary()
            }.onFailure { _state.value = UiState(errorMessage = it.message) }
        }
    }

    fun updateTransaction(
        id: Long,
        type: FinanceType,
        amountMinor: Long,
        currency: String,
        categoryId: Long,
        description: String,
        occurredAt: Long
    ) {
        viewModelScope.launch(ioDispatcher) {
            runCatching {
                updateTransactionNow(id, type, amountMinor, currency, categoryId, description, occurredAt)
                refreshSummary()
            }.onFailure { _state.value = UiState(errorMessage = it.message) }
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch(ioDispatcher) {
            runCatching {
                deleteTransactionNow(id)
                refreshSummary()
            }.onFailure { _state.value = UiState(errorMessage = it.message) }
        }
    }

    fun exportCsv(yearMonth: YearMonth, onDone: (FinanceExport) -> Unit) {
        viewModelScope.launch(ioDispatcher) {
            runCatching { exportCsvNow(yearMonth) }
                .onSuccess { onDone(it) }
                .onFailure { _state.value = UiState(errorMessage = it.message) }
        }
    }

    fun setInfo(message: String) {
        _state.value = UiState(infoMessage = message)
    }

    fun setError(message: String) {
        _state.value = UiState(errorMessage = message)
    }
}
