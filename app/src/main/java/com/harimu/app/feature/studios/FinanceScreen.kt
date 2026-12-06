package com.harimu.app.feature.studios

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.harimu.app.AppContainer
import com.harimu.app.R
import com.harimu.app.core.design.HariMuThemeTokens
import com.harimu.app.core.design.utilities.UtilityScreenScaffold
import com.harimu.app.core.design.utilities.UtilitySectionCard
import com.harimu.app.core.finance.BudgetStatus
import com.harimu.app.core.finance.FINANCE_CURRENCY_DEFAULT
import com.harimu.app.core.finance.FinanceCategoryEntity
import com.harimu.app.core.finance.FinanceTransactionEntity
import com.harimu.app.core.finance.FinanceType
import com.harimu.app.core.finance.MonthlySummary
import com.harimu.app.core.finance.financeTypeFrom
import com.harimu.app.core.finance.formatMinorAmount
import java.io.File
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

private fun formatMonth(yearMonth: YearMonth, isEnglish: Boolean): String {
    val locale = if (isEnglish) Locale.ENGLISH else Locale("id", "ID")
    return yearMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
}

private fun formatDate(epochMillis: Long, isEnglish: Boolean): String {
    val locale = if (isEnglish) Locale.ENGLISH else Locale("id", "ID")
    return Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("d MMM yyyy", locale))
}

@Composable
private fun budgetStatusText(status: BudgetStatus): String = stringResource(
    when (status) {
        BudgetStatus.AMAN -> R.string.finance_status_safe
        BudgetStatus.PERINGATAN -> R.string.finance_status_warning
        BudgetStatus.KRITIS -> R.string.finance_status_critical
        BudgetStatus.LEWAT -> R.string.finance_status_over
        BudgetStatus.TANPA_ANGGARAN -> R.string.finance_status_no_budget
    }
)

/**
 * Layar Keuangan Pribadi (KEU-01, Gelombang 3-A).
 *
 * Satu tool, tiga tab dalam satu layar: Ringkasan (total bulan + anggaran
 * per kategori dengan status 75%/90% dan laju harian), Transaksi (daftar
 * bulan terpilih + tambah/ubah/hapus + ekspor CSV), dan Anggaran (daftar
 * kategori + ubah batas + tambah/hapus kategori). Semua data tinggal di
 * Room lokal; ekspor hanya menulis CSV ke cache lalu membagikannya lewat
 * share sheet. Hapus hanya lewat dialog konfirmasi — tidak pernah otomatis.
 * Mata uang layar ini IDR; skema menyimpan kode mata uang per transaksi
 * untuk tindak lanjut multi-mata uang. Tanpa impor struk OCR (fase kedua).
 */
fun createFinanceViewModel(container: AppContainer): FinanceViewModel = FinanceViewModel(repository = container.finance)

@Composable
fun FinanceScreen(container: AppContainer, isEnglish: Boolean, onBack: () -> Unit) {
    val viewModel = remember(container) { createFinanceViewModel(container) }
    FinanceScreen(viewModel, container, isEnglish, onBack)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceScreen(viewModel: FinanceViewModel, container: AppContainer, isEnglish: Boolean, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val selectedMonth by viewModel.selectedMonth.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val transactionsFlow = remember(selectedMonth) { viewModel.transactionsFlow(selectedMonth) }
    val transactions by transactionsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val spacing = HariMuThemeTokens.spacing
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showTransactionDialog by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<FinanceTransactionEntity?>(null) }
    var showDeleteTransaction by remember { mutableStateOf<FinanceTransactionEntity?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<FinanceCategoryEntity?>(null) }
    var showDeleteCategory by remember { mutableStateOf<FinanceCategoryEntity?>(null) }

    fun shareExport() {
        scope.launch {
            runCatching {
                val export = viewModel.exportCsvNow(selectedMonth)
                if (!export.content.lines().drop(1).any { it.isNotBlank() }) {
                    viewModel.setInfo(context.getString(R.string.finance_export_empty))
                    return@launch
                }
                val dir = File(context.cacheDir, "finance").apply { mkdirs() }
                val file = File(dir, export.fileName)
                file.writeText(export.content, Charsets.UTF_8)
                val intent = container.storage.buildShareIntent(file, "text/csv")
                context.startActivity(
                    Intent.createChooser(intent, context.getString(R.string.finance_export_share_title))
                )
            }.onFailure { viewModel.setError(it.message ?: "") }
        }
    }

    UtilityScreenScaffold(
        title = stringResource(R.string.finance_screen_title),
        subtitle = stringResource(R.string.finance_screen_subtitle),
        onBack = onBack
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = spacing.md)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.testTag("finance_tab_summary"),
                    text = { Text(stringResource(R.string.finance_tab_summary)) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.testTag("finance_tab_transactions"),
                    text = { Text(stringResource(R.string.finance_tab_transactions)) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    modifier = Modifier.testTag("finance_tab_budget"),
                    text = { Text(stringResource(R.string.finance_tab_budget)) }
                )
            }
            if (state.errorMessage != null) {
                Text(
                    text = state.errorMessage ?: "",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(vertical = spacing.sm)
                )
            }
            if (state.infoMessage != null) {
                Text(
                    text = state.infoMessage ?: "",
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = spacing.sm)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = spacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.selectMonth(selectedMonth.minusMonths(1)) },
                    modifier = Modifier.testTag("finance_prev_month")
                ) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = stringResource(R.string.finance_prev_month))
                }
                Text(
                    text = formatMonth(selectedMonth, isEnglish),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { viewModel.selectMonth(selectedMonth.plusMonths(1)) },
                    modifier = Modifier.testTag("finance_next_month")
                ) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = stringResource(R.string.finance_next_month))
                }
            }
            when (selectedTab) {
                0 -> FinanceSummaryTab(
                    summary = summary,
                    isEnglish = isEnglish,
                    onEditCategory = {
                        editingCategory = it
                        showCategoryDialog = true
                    }
                )
                1 -> FinanceTransactionsTab(
                    transactions = transactions,
                    categories = categories,
                    isEnglish = isEnglish,
                    onAdd = {
                        editingTransaction = null
                        showTransactionDialog = true
                    },
                    onEdit = {
                        editingTransaction = it
                        showTransactionDialog = true
                    },
                    onDelete = { showDeleteTransaction = it },
                    onExport = { shareExport() }
                )
                else -> FinanceBudgetTab(
                    summary = summary,
                    isEnglish = isEnglish,
                    onAddCategory = {
                        editingCategory = null
                        showCategoryDialog = true
                    },
                    onEditCategory = {
                        editingCategory = it
                        showCategoryDialog = true
                    },
                    onDeleteCategory = { showDeleteCategory = it }
                )
            }
        }
    }

    if (showTransactionDialog) {
        FinanceTransactionDialog(
            transaction = editingTransaction,
            categories = categories,
            isEnglish = isEnglish,
            onDismiss = { showTransactionDialog = false },
            onSave = { type, amountMinor, categoryId, description, occurredAt ->
                if (editingTransaction == null) {
                    viewModel.addTransaction(
                        type,
                        amountMinor,
                        FINANCE_CURRENCY_DEFAULT,
                        categoryId,
                        description,
                        occurredAt
                    )
                } else {
                    viewModel.updateTransaction(
                        editingTransaction!!.id,
                        type,
                        amountMinor,
                        FINANCE_CURRENCY_DEFAULT,
                        categoryId,
                        description,
                        occurredAt
                    )
                }
                showTransactionDialog = false
            }
        )
    }
    if (showCategoryDialog) {
        FinanceCategoryDialog(
            category = editingCategory,
            onDismiss = { showCategoryDialog = false },
            onSave = { name, budgetLimitMinor ->
                if (editingCategory == null) {
                    viewModel.addCategory(name, budgetLimitMinor)
                } else {
                    viewModel.updateCategory(editingCategory!!.id, name, budgetLimitMinor)
                }
                showCategoryDialog = false
            }
        )
    }
    if (showDeleteTransaction != null) {
        AlertDialog(
            onDismissRequest = { showDeleteTransaction = null },
            title = { Text(stringResource(R.string.finance_delete_transaction)) },
            text = { Text(stringResource(R.string.finance_delete_transaction_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteTransaction(showDeleteTransaction!!.id)
                    showDeleteTransaction = null
                }) { Text(stringResource(R.string.finance_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteTransaction = null }) {
                    Text(stringResource(R.string.finance_cancel))
                }
            }
        )
    }
    if (showDeleteCategory != null) {
        AlertDialog(
            onDismissRequest = { showDeleteCategory = null },
            title = { Text(stringResource(R.string.finance_delete_category)) },
            text = { Text(stringResource(R.string.finance_delete_category_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteCategory(showDeleteCategory!!.id)
                    showDeleteCategory = null
                }) { Text(stringResource(R.string.finance_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteCategory = null }) {
                    Text(stringResource(R.string.finance_cancel))
                }
            }
        )
    }
}

@Composable
private fun FinanceSummaryTab(
    summary: MonthlySummary?,
    isEnglish: Boolean,
    onEditCategory: (FinanceCategoryEntity) -> Unit
) {
    val spacing = HariMuThemeTokens.spacing
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        item {
            UtilitySectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    FinanceTotalRow(
                        label = stringResource(R.string.finance_income),
                        amountMinor = summary?.totalIncomeMinor ?: 0,
                        isEnglish = isEnglish,
                        positive = true
                    )
                    FinanceTotalRow(
                        label = stringResource(R.string.finance_expense),
                        amountMinor = summary?.totalExpenseMinor ?: 0,
                        isEnglish = isEnglish,
                        positive = false
                    )
                    FinanceTotalRow(
                        label = stringResource(R.string.finance_net),
                        amountMinor = summary?.netMinor ?: 0,
                        isEnglish = isEnglish,
                        positive = (summary?.netMinor ?: 0) >= 0
                    )
                }
            }
        }
        val perCategory = summary?.perCategory.orEmpty()
        if (perCategory.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.finance_no_transactions),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(perCategory, key = { it.category.id }) { spending ->
            UtilitySectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = spending.category.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { onEditCategory(spending.category) }) {
                            Text(stringResource(R.string.finance_edit_category))
                        }
                    }
                    val budget = spending.category.budgetLimitMinor
                    if (budget > 0) {
                        LinearProgressIndicator(
                            progress = { (spending.spentMinor.toFloat() / budget.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = stringResource(
                                R.string.finance_spent_of,
                                formatMinorAmount(spending.spentMinor, FINANCE_CURRENCY_DEFAULT),
                                formatMinorAmount(budget, FINANCE_CURRENCY_DEFAULT)
                            )
                        )
                        Text(
                            text = budgetStatusText(spending.status),
                            color = when (spending.status) {
                                BudgetStatus.AMAN -> MaterialTheme.colorScheme.primary
                                BudgetStatus.PERINGATAN -> MaterialTheme.colorScheme.tertiary
                                BudgetStatus.KRITIS, BudgetStatus.LEWAT -> MaterialTheme.colorScheme.error
                                BudgetStatus.TANPA_ANGGARAN -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Text(
                            text = stringResource(
                                R.string.finance_daily_remaining,
                                formatMinorAmount(spending.dailyRemainingMinor, FINANCE_CURRENCY_DEFAULT)
                            ) + " · " + stringResource(
                                R.string.finance_projected,
                                formatMinorAmount(spending.projectedMinor, FINANCE_CURRENCY_DEFAULT)
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = stringResource(
                                R.string.finance_spent_of,
                                formatMinorAmount(spending.spentMinor, FINANCE_CURRENCY_DEFAULT),
                                stringResource(R.string.finance_no_budget)
                            )
                        )
                        Text(
                            text = budgetStatusText(spending.status),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FinanceTotalRow(label: String, amountMinor: Long, isEnglish: Boolean, positive: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.titleMedium)
        Text(
            text = formatMinorAmount(amountMinor, FINANCE_CURRENCY_DEFAULT),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (positive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
        )
    }
}

@Composable
private fun FinanceTransactionsTab(
    transactions: List<FinanceTransactionEntity>,
    categories: List<FinanceCategoryEntity>,
    isEnglish: Boolean,
    onAdd: () -> Unit,
    onEdit: (FinanceTransactionEntity) -> Unit,
    onDelete: (FinanceTransactionEntity) -> Unit,
    onExport: () -> Unit
) {
    val spacing = HariMuThemeTokens.spacing
    val categoryNames = remember(categories) { categories.associate { it.id to it.name } }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                Button(
                    onClick = onAdd,
                    modifier = Modifier.weight(1f).testTag("finance_add_transaction")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text(stringResource(R.string.finance_add_transaction))
                }
                OutlinedButton(
                    onClick = onExport,
                    modifier = Modifier.testTag("finance_export_csv")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Text(stringResource(R.string.finance_export_csv))
                }
            }
        }
        if (transactions.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.finance_no_transactions),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(transactions, key = { it.id }) { transaction ->
            UtilitySectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = transaction.description,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = (categoryNames[transaction.categoryId] ?: "") + " · " +
                                formatDate(transaction.occurredAt, isEnglish),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatMinorAmount(transaction.amountMinor, transaction.currency),
                            color = if (transaction.type == FinanceType.EXPENSE.code) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = { onEdit(transaction) }) {
                        Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.finance_edit_transaction))
                    }
                    IconButton(onClick = { onDelete(transaction) }) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.finance_delete_transaction)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FinanceBudgetTab(
    summary: MonthlySummary?,
    isEnglish: Boolean,
    onAddCategory: () -> Unit,
    onEditCategory: (FinanceCategoryEntity) -> Unit,
    onDeleteCategory: (FinanceCategoryEntity) -> Unit
) {
    val spacing = HariMuThemeTokens.spacing
    val perCategory = summary?.perCategory.orEmpty()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        item {
            Button(
                onClick = onAddCategory,
                modifier = Modifier.fillMaxWidth().testTag("finance_add_category")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text(stringResource(R.string.finance_add_category))
            }
        }
        if (perCategory.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.finance_no_categories),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(perCategory, key = { it.category.id }) { spending ->
            UtilitySectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = spending.category.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (spending.category.budgetLimitMinor > 0) {
                                formatMinorAmount(spending.category.budgetLimitMinor, FINANCE_CURRENCY_DEFAULT)
                            } else {
                                stringResource(R.string.finance_no_budget)
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = budgetStatusText(spending.status) + " · " +
                                formatMinorAmount(spending.spentMinor, FINANCE_CURRENCY_DEFAULT),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onEditCategory(spending.category) }) {
                        Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.finance_edit_category))
                    }
                    IconButton(onClick = { onDeleteCategory(spending.category) }) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.finance_delete_category))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FinanceTransactionDialog(
    transaction: FinanceTransactionEntity?,
    categories: List<FinanceCategoryEntity>,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onSave: (FinanceType, Long, Long, String, Long) -> Unit
) {
    var type by remember { mutableStateOf(financeTypeFrom(transaction?.type ?: "") ?: FinanceType.EXPENSE) }
    var amountText by remember {
        mutableStateOf(transaction?.amountMinor?.toString() ?: "")
    }
    var selectedCategoryId by remember {
        mutableLongStateOf(transaction?.categoryId ?: (categories.firstOrNull()?.id ?: 0L))
    }
    var description by remember { mutableStateOf(transaction?.description ?: "") }
    var pickedDateMillis by remember {
        mutableLongStateOf(transaction?.occurredAt ?: System.currentTimeMillis())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (transaction == null) R.string.finance_add_transaction else R.string.finance_edit_transaction
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.sm)) {
                Row(horizontalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.sm)) {
                    FilterChip(
                        selected = type == FinanceType.EXPENSE,
                        onClick = { type = FinanceType.EXPENSE },
                        label = { Text(stringResource(R.string.finance_expense)) }
                    )
                    FilterChip(
                        selected = type == FinanceType.INCOME,
                        onClick = { type = FinanceType.INCOME },
                        label = { Text(stringResource(R.string.finance_income)) }
                    )
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(stringResource(R.string.finance_amount)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { categoryMenuExpanded = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(selectedCategory?.name ?: stringResource(R.string.finance_category))
                }
                DropdownMenu(
                    expanded = categoryMenuExpanded,
                    onDismissRequest = { categoryMenuExpanded = false }
                ) {
                    categories.forEach { category ->
                        DropdownMenuItem(
                            text = { Text(category.name) },
                            onClick = {
                                selectedCategoryId = category.id
                                categoryMenuExpanded = false
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.finance_description)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(formatDate(pickedDateMillis, isEnglish))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amount = amountText.toLongOrNull() ?: 0L
                onSave(type, amount, selectedCategoryId, description, pickedDateMillis)
            }) { Text(stringResource(R.string.finance_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.finance_cancel)) }
        }
    )
    if (showDatePicker) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis = pickedDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { pickedDateMillis = it }
                    showDatePicker = false
                }) { Text(stringResource(R.string.finance_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.finance_cancel))
                }
            }
        ) {
            DatePicker(state = dateState)
        }
    }
}

@Composable
private fun FinanceCategoryDialog(
    category: FinanceCategoryEntity?,
    onDismiss: () -> Unit,
    onSave: (String, Long) -> Unit
) {
    var name by remember { mutableStateOf(category?.name ?: "") }
    var budgetText by remember {
        mutableStateOf(category?.budgetLimitMinor?.takeIf { it > 0 }?.toString() ?: "")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (category == null) R.string.finance_add_category else R.string.finance_edit_category
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.sm)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.finance_category_name)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(stringResource(R.string.finance_budget)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(name, budgetText.toLongOrNull() ?: 0L)
            }) { Text(stringResource(R.string.finance_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.finance_cancel)) }
        }
    )
}
