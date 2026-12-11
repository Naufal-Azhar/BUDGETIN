package com.myduit.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.myduit.app.AppContainer
import com.myduit.app.data.Category
import com.myduit.app.data.Transaction
import com.myduit.app.ui.Accent
import com.myduit.app.ui.Bg
import com.myduit.app.ui.CardSurface
import com.myduit.app.ui.Expense
import com.myduit.app.ui.Income
import com.myduit.app.ui.Ink
import com.myduit.app.ui.InkSoft
import com.myduit.app.ui.Line
import com.myduit.app.ui.Muted
import com.myduit.app.ui.PillShape
import com.myduit.app.ui.Space
import com.myduit.app.ui.SurfaceSoft
import com.myduit.app.ui.categoryIcon
import com.myduit.app.ui.chartColor
import com.myduit.app.ui.components.CategoryOptionRow
import com.myduit.app.ui.components.DayCashFlow
import com.myduit.app.ui.components.EmptyState
import com.myduit.app.ui.components.MonthSelector
import com.myduit.app.ui.components.MonthYearPickerDialog
import com.myduit.app.ui.components.MyduitCard
import com.myduit.app.ui.components.PillChip
import com.myduit.app.ui.components.SectionHeader
import com.myduit.app.ui.components.TransactionCalendarHeatmap
import com.myduit.app.ui.components.TransactionCard
import com.myduit.app.ui.components.TransactionEditorSheet
import com.myduit.app.ui.fmtDateFull
import com.myduit.app.ui.fmtIDR
import com.myduit.app.ui.yearMonthLabel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun TransactionsScreen(container: AppContainer) {
    val vm: TransactionsViewModel = viewModel(factory = vmFactory(container))
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val monthTransactions by vm.monthTransactions.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val wallets by vm.wallets.collectAsStateWithLifecycle()
    val hide by vm.hideNominal.collectAsStateWithLifecycle()
    val period by vm.period.collectAsStateWithLifecycle()
    val type by vm.type.collectAsStateWithLifecycle()
    val categoryId by vm.categoryId.collectAsStateWithLifecycle()
    val query by vm.q.collectAsStateWithLifecycle()

    var showQuickAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Transaction?>(null) }
    var showMonthPicker by remember { mutableStateOf(false) }
    var showCategoryFilter by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }
    var lastSavedAsNew by remember { mutableStateOf(true) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(period) { selectedDate = null }

    val filtersActive = type != null || categoryId != null || query.isNotBlank()
    val selectedCategory = categories.firstOrNull { it.id == categoryId }
    val walletNames = remember(wallets) { wallets.associate { it.id to it.name } }
    val calendarDays = remember(monthTransactions) {
        monthTransactions.groupBy { it.date }.mapNotNull { (date, items) ->
            val day = runCatching { LocalDate.parse(date).dayOfMonth }.getOrNull() ?: return@mapNotNull null
            day to DayCashFlow(
                income = items.filter { it.type == "income" }.sumOf { it.amount },
                expense = items.filter { it.type == "expense" }.sumOf { it.amount }
            )
        }.toMap()
    }
    val displayedTransactions = if (selectedDate != null) {
        transactions.filter { it.date == selectedDate.toString() }
    } else {
        transactions
    }
    val subtitleText = if (selectedDate != null) {
        "${displayedTransactions.size} transaksi · ${fmtDateFull(selectedDate.toString())}"
    } else {
        "${displayedTransactions.size} transaksi · ${yearMonthLabel(period)}"
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(snackbar) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = SurfaceSoft,
                    contentColor = Ink,
                    shape = RoundedCornerShape(16.dp)
                )
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editing = null
                    showQuickAdd = true
                },
                containerColor = Accent,
                contentColor = com.myduit.app.ui.OnAccent,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.semantics { contentDescription = "Tambah transaksi" },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Tambah") }
            )
        }
    ) { inner ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(inner)
        ) {
            Column(Modifier.padding(horizontal = Space.xl, vertical = Space.lg)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Transaksi",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Ink
                        )
                        Text(
                            subtitleText,
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted
                        )
                    }
                }
                Spacer(Modifier.height(Space.md))
                MonthSelector(
                    period = period,
                    onPrevious = vm::previousMonth,
                    onNext = vm::nextMonth,
                    onOpenPicker = { showMonthPicker = true },
                    canGoNext = period < YearMonth.now()
                )
                Spacer(Modifier.height(Space.lg))
                SearchBar(value = query, onValueChange = vm::setQuery)
                Spacer(Modifier.height(Space.md))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    item {
                        PillChip(
                            text = "Semua",
                            selected = type == null,
                            onClick = { vm.setType(null) }
                        )
                    }
                    item {
                        PillChip(
                            text = "Pemasukan",
                            selected = type == "income",
                            onClick = { vm.setType("income") }
                        )
                    }
                    item {
                        PillChip(
                            text = "Pengeluaran",
                            selected = type == "expense",
                            onClick = { vm.setType("expense") }
                        )
                    }
                    item {
                        PillChip(
                            text = selectedCategory?.name ?: "Kategori",
                            selected = categoryId != null,
                            onClick = { showCategoryFilter = true },
                            icon = Icons.Filled.Category
                        )
                    }
                    if (filtersActive) {
                        item {
                            PillChip(
                                text = "Reset",
                                selected = false,
                                onClick = vm::clearFilters,
                                icon = Icons.Filled.Close
                            )
                        }
                    }
                }
            }

            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(
                    start = Space.xl,
                    end = Space.xl,
                    top = Space.sm,
                    bottom = 120.dp
                ),
                verticalArrangement = Arrangement.spacedBy(Space.sm)
            ) {
                item("calendar") {
                    TransactionCalendarCard(
                        month = period,
                        days = calendarDays,
                        selectedDate = selectedDate,
                        hide = hide,
                        onDayClick = { date ->
                            selectedDate = if (selectedDate == date) null else date
                        },
                        onClearDate = { selectedDate = null }
                    )
                }
                if (displayedTransactions.isEmpty()) {
                    item("empty") {
                        val dateSelected = selectedDate != null
                        MyduitCard {
                            EmptyState(
                                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                                title = when {
                                    dateSelected -> "Tidak ada transaksi"
                                    filtersActive -> "Tidak ada hasil"
                                    else -> "Belum ada transaksi"
                                },
                                subtitle = when {
                                    dateSelected -> "Tidak ada transaksi pada tanggal ini."
                                    filtersActive -> "Coba ubah kata kunci atau filter yang dipilih."
                                    else -> "Catat pengeluaran pertamamu untuk mulai melihat riwayat."
                                },
                                actionLabel = when {
                                    dateSelected -> "Tampilkan semua"
                                    filtersActive -> "Reset filter"
                                    else -> "Tambah transaksi"
                                },
                                onAction = {
                                    when {
                                        dateSelected -> {
                                            selectedDate = null
                                            vm.clearFilters()
                                        }
                                        filtersActive -> vm.clearFilters()
                                        else -> {
                                            editing = null
                                            showQuickAdd = true
                                        }
                                    }
                                }
                            )
                        }
                    }
                } else {
                    items(displayedTransactions, key = { it.id }) { transaction ->
                        val categoryName = categories.firstOrNull { it.id == transaction.categoryId }?.name
                            ?: "Lainnya"
                        val colorIndex = categories.indexOfFirst { it.id == transaction.categoryId }
                            .coerceAtLeast(0)
                        TransactionCard(
                            transaction = transaction,
                            categoryName = categoryName,
                            walletName = walletNames[transaction.walletId],
                            hide = hide,
                            onClick = {
                                editing = transaction
                                showQuickAdd = true
                            },
                            modifier = Modifier.animateItem(),
                            tint = chartColor(colorIndex)
                        )
                    }
                }
            }
        }
    }

    if (showMonthPicker) {
        MonthYearPickerDialog(
            period = period,
            onDismiss = { showMonthPicker = false },
            onSelect = {
                vm.setPeriod(if (it > YearMonth.now()) YearMonth.now() else it)
                showMonthPicker = false
            }
        )
    }

    if (showCategoryFilter) {
        CategoryFilterDialog(
            categories = categories,
            selectedId = categoryId,
            onDismiss = { showCategoryFilter = false },
            onSelect = { vm.setCategory(it) }
        )
    }

    if (showQuickAdd) {
        TransactionEditorSheet(
            categories = categories,
            wallets = wallets,
            editing = editing,
            hide = hide,
            settings = container.settings,
            onDismiss = {
                showQuickAdd = false
                editing = null
            },
            onCheckDuplicate = vm::hasSimilarTransaction,
            onLoadReceipt = vm::getReceiptDetails,
            onFindCorrections = vm::findReceiptCorrections,
            onSubmit = { draft ->
                lastSavedAsNew = draft.id == 0L
                vm.save(
                    id = draft.id,
                    type = draft.type,
                    amount = draft.amount,
                    categoryId = draft.categoryId,
                    walletId = draft.walletId,
                    date = draft.date,
                    note = draft.note,
                    photoPath = draft.photoPath,
                    newPhoto = draft.newPhoto,
                    barcode = draft.barcode,
                    createdAt = draft.createdAt,
                    receipt = draft.receipt,
                    learning = draft.learning
                )
            },
            onSubmitTransfer = { draft ->
                vm.addTransfer(
                    fromWalletId = draft.fromWalletId,
                    toWalletId = draft.toWalletId,
                    amount = draft.amount,
                    date = draft.date,
                    note = draft.note
                )
            },
            onDelete = { transaction -> vm.delete(transaction) },
            onDeleted = {
                scope.launch { snackbar.showSnackbar("Transaksi dihapus") }
            },
            onSaved = {
                scope.launch {
                    snackbar.showSnackbar(
                        if (lastSavedAsNew) "Transaksi disimpan" else "Transaksi diperbarui"
                    )
                }
            }
        )
    }
}

@Composable
private fun TransactionCalendarCard(
    month: YearMonth,
    days: Map<Int, DayCashFlow>,
    selectedDate: LocalDate?,
    hide: Boolean,
    onDayClick: (LocalDate) -> Unit,
    onClearDate: () -> Unit
) {
    MyduitCard {
        SectionHeader(
            title = "Kalender transaksi",
            subtitle = yearMonthLabel(month)
        )
        Spacer(Modifier.height(Space.lg))
        TransactionCalendarHeatmap(
            month = month,
            days = days,
            selectedDate = selectedDate,
            onDayClick = onDayClick
        )
        Spacer(Modifier.height(Space.md))
        if (selectedDate != null) {
            val flow = days[selectedDate.dayOfMonth] ?: DayCashFlow()
            Text(
                "Tanggal ${fmtDateFull(selectedDate.toString())}",
                style = MaterialTheme.typography.titleSmall,
                color = Ink
            )
            Text(
                "Ringkasan harian",
                style = MaterialTheme.typography.bodySmall,
                color = Muted
            )
            Spacer(Modifier.height(Space.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.xl)) {
                if (flow.income > 0L) {
                    Column {
                        Text(
                            "Pemasukan",
                            style = MaterialTheme.typography.labelSmall,
                            color = Muted
                        )
                        Text(
                            "+${fmtIDR(flow.income, hide)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = Income
                        )
                    }
                }
                if (flow.expense > 0L) {
                    Column {
                        Text(
                            "Pengeluaran",
                            style = MaterialTheme.typography.labelSmall,
                            color = Muted
                        )
                        Text(
                            "-${fmtIDR(flow.expense, hide)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = Expense
                        )
                    }
                }
                if (flow.income <= 0L && flow.expense <= 0L) {
                    Text(
                        "Tidak ada transaksi",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                }
            }
            TextButton(
                onClick = onClearDate,
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(
                    "Tampilkan semua transaksi",
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        } else {
            Text(
                "Ketuk tanggal untuk melihat ringkasan harian.",
                style = MaterialTheme.typography.bodySmall,
                color = Muted
            )
        }
    }
}

@Composable
private fun SearchBar(value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text("Cari catatan…", color = Muted) },
        leadingIcon = {
            Icon(Icons.Filled.Search, contentDescription = null, tint = Muted)
        },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(Icons.Filled.Close, contentDescription = "Hapus pencarian", tint = Muted)
                }
            }
        },
        singleLine = true,
        shape = PillShape,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = SurfaceSoft,
            unfocusedContainerColor = SurfaceSoft,
            focusedBorderColor = MaterialTheme.colorScheme.secondary,
            unfocusedBorderColor = Line,
            cursorColor = MaterialTheme.colorScheme.secondary
        )
    )
}

@Composable
private fun CategoryFilterDialog(
    categories: List<Category>,
    selectedId: Long?,
    onDismiss: () -> Unit,
    onSelect: (Long?) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = CardSurface,
            border = BorderStroke(1.dp, Line)
        ) {
            Column(Modifier.padding(Space.xl)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Filter kategori",
                        style = MaterialTheme.typography.titleLarge,
                        color = Ink,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup", tint = InkSoft)
                    }
                }
                Spacer(Modifier.height(Space.sm))
                LazyColumn(
                    Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(Space.xs)
                ) {
                    item {
                        CategoryOptionRow(
                            label = "Semua kategori",
                            icon = Icons.Filled.Category,
                            selected = selectedId == null,
                            onClick = {
                                onSelect(null)
                                onDismiss()
                            }
                        )
                    }
                    items(categories, key = { it.id }) { category ->
                        CategoryOptionRow(
                            label = category.name,
                            icon = categoryIcon(category.name, category.type),
                            selected = selectedId == category.id,
                            onClick = {
                                onSelect(category.id)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        }
    }
}
