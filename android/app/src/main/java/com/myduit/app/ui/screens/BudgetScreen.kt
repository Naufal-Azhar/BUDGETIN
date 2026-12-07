package com.myduit.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.myduit.app.AppContainer
import com.myduit.app.data.BudgetWithSpent
import com.myduit.app.data.Category
import com.myduit.app.ui.Accent
import com.myduit.app.ui.Bg
import com.myduit.app.ui.CardSurface
import com.myduit.app.ui.ChartBlue
import com.myduit.app.ui.ChartOrange
import com.myduit.app.ui.Expense
import com.myduit.app.ui.Income
import com.myduit.app.ui.Ink
import com.myduit.app.ui.InkSoft
import com.myduit.app.ui.InputShape
import com.myduit.app.ui.Line
import com.myduit.app.ui.Muted
import com.myduit.app.ui.OnAccent
import com.myduit.app.ui.PillShape
import com.myduit.app.ui.Space
import com.myduit.app.ui.SurfaceSoft
import com.myduit.app.ui.categoryIcon
import com.myduit.app.ui.chartColor
import com.myduit.app.ui.components.ConfirmDialog
import com.myduit.app.ui.components.EmptyState
import com.myduit.app.ui.components.IconBadge
import com.myduit.app.ui.components.MonthSelector
import com.myduit.app.ui.components.MonthYearPickerDialog
import com.myduit.app.ui.components.MyduitCard
import com.myduit.app.ui.components.PillChip
import com.myduit.app.ui.components.PrimaryButton
import com.myduit.app.ui.components.ProgressBar
import com.myduit.app.ui.components.SectionHeader
import com.myduit.app.ui.fmtIDR
import com.myduit.app.ui.formatWithThousands
import kotlinx.coroutines.launch
import java.time.YearMonth
import kotlin.math.roundToInt

@Composable
fun BudgetScreen(container: AppContainer, onBack: () -> Unit) {
    val vm: BudgetViewModel = viewModel(factory = vmFactory(container))
    val budgets by vm.budgets.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val period by vm.period.collectAsStateWithLifecycle()
    val hide by vm.hideNominal.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var showMonthPicker by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<BudgetWithSpent?>(null) }
    var toDelete by remember { mutableStateOf<BudgetWithSpent?>(null) }

    val expenseCategories = categories.filter { it.type == "expense" }
    val totalLimit = budgets.sumOf { it.limitAmount }
    val totalSpent = budgets.sumOf { it.spent }
    val remaining = totalLimit - totalSpent
    val overallFraction = if (totalLimit > 0) (totalSpent.toFloat() / totalLimit).coerceIn(0f, 1f) else 0f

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
                    showEditor = true
                },
                containerColor = Accent,
                contentColor = OnAccent,
                shape = RoundedCornerShape(20.dp),
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Atur budget") }
            )
        }
    ) { inner ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(inner),
            contentPadding = PaddingValues(
                start = Space.xl,
                end = Space.xl,
                top = Space.lg,
                bottom = 120.dp
            ),
            verticalArrangement = Arrangement.spacedBy(Space.lg)
        ) {
            item("header") {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Ink)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Budget",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Ink
                            )
                            Text(
                                "Batas pengeluaran per kategori",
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
                }
            }

            item("summary") {
                MyduitCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Total budget",
                                style = MaterialTheme.typography.labelSmall,
                                color = Muted
                            )
                            Spacer(Modifier.height(Space.xs))
                            Text(
                                fmtIDR(totalLimit, hide),
                                style = MaterialTheme.typography.headlineSmall,
                                color = Ink
                            )
                            Text(
                                "Terpakai ${fmtIDR(totalSpent, hide)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Muted
                            )
                        }
                        IconBadge(Icons.Filled.Savings, ChartBlue, size = 48.dp)
                    }
                    Spacer(Modifier.height(Space.lg))
                    ProgressBar(
                        overallFraction,
                        when {
                            totalSpent > totalLimit -> Expense
                            overallFraction >= 0.8f -> ChartOrange
                            else -> ChartBlue
                        },
                        height = 10.dp
                    )
                    Spacer(Modifier.height(Space.sm))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            if (remaining >= 0) "Sisa ${fmtIDR(remaining, hide)}"
                            else "Lebih ${fmtIDR(-remaining, hide)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (remaining >= 0) Muted else Expense
                        )
                        Text(
                            "${(overallFraction * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (remaining >= 0) MaterialTheme.colorScheme.secondary else Expense
                        )
                    }
                }
            }

            item("list-header") {
                SectionHeader(
                    title = "Budget per kategori",
                    subtitle = "${budgets.size} kategori dipantau"
                )
            }

            if (budgets.isEmpty()) {
                item("empty") {
                    MyduitCard {
                        EmptyState(
                            icon = Icons.Filled.Savings,
                            title = "Belum ada budget",
                            subtitle = "Tetapkan batas pengeluaran untuk kategori yang paling sering dipakai.",
                            actionLabel = "Atur budget",
                            onAction = {
                                editing = null
                                showEditor = true
                            }
                        )
                    }
                }
            } else {
                items(budgets, key = { it.id }) { budget ->
                    val category = categories.firstOrNull { it.id == budget.categoryId }
                    BudgetRow(
                        budget = budget,
                        category = category,
                        hide = hide,
                        onClick = {
                            editing = budget
                            showEditor = true
                        },
                        onDelete = { toDelete = budget }
                    )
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

    if (showEditor) {
        val available = if (editing == null) {
            expenseCategories.filter { category -> budgets.none { it.categoryId == category.id } }
        } else {
            expenseCategories
        }
        BudgetEditorSheet(
            editing = editing,
            categories = available,
            onDismiss = {
                showEditor = false
                editing = null
            },
            onSubmit = { categoryId, limit ->
                vm.save(categoryId, period, limit)
            },
            onSaved = {
                scope.launch {
                    snackbar.showSnackbar(if (editing == null) "Budget dibuat" else "Budget diperbarui")
                }
            }
        )
    }

    toDelete?.let { budget ->
        val categoryName = categories.firstOrNull { it.id == budget.categoryId }?.name ?: "kategori ini"
        ConfirmDialog(
            title = "Hapus budget?",
            message = "Budget untuk $categoryName akan dihapus. Transaksi tetap tersimpan.",
            confirmLabel = "Hapus",
            destructive = true,
            onDismiss = { toDelete = null },
            onConfirm = {
                scope.launch {
                    runCatching { vm.delete(budget) }
                        .onSuccess { snackbar.showSnackbar("Budget dihapus") }
                        .onFailure { snackbar.showSnackbar(it.message ?: "Gagal menghapus budget") }
                }
            }
        )
    }
}

@Composable
private fun BudgetRow(
    budget: BudgetWithSpent,
    category: Category?,
    hide: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val fraction = if (budget.limitAmount > 0) {
        (budget.spent.toFloat() / budget.limitAmount).coerceIn(0f, 1f)
    } else 0f
    val over = budget.spent > budget.limitAmount
    val near = !over && fraction >= 0.8f
    val status = when {
        over -> "Lewat"
        near -> "Hampir"
        else -> "Aman"
    }
    val statusColor = when {
        over -> Expense
        near -> ChartOrange
        else -> Income
    }
    val remaining = budget.limitAmount - budget.spent

    MyduitCard(onClick = onClick, contentPadding = PaddingValues(Space.lg)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(
                categoryIcon(category?.name ?: "Lainnya", "expense"),
                chartColor(budget.categoryId.toInt()),
                size = 40.dp
            )
            Spacer(Modifier.width(Space.md))
            Column(Modifier.weight(1f)) {
                Text(
                    category?.name ?: "Lainnya",
                    style = MaterialTheme.typography.titleSmall,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${fmtIDR(budget.spent, hide)} / ${fmtIDR(budget.limitAmount, hide)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted
                )
            }
            Surface(
                shape = PillShape,
                color = statusColor.copy(alpha = 0.14f)
            ) {
                Text(
                    status,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    modifier = Modifier.padding(horizontal = Space.sm, vertical = 4.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Hapus budget", tint = Expense)
            }
        }
        Spacer(Modifier.height(Space.md))
        ProgressBar(fraction, statusColor, height = 8.dp)
        Spacer(Modifier.height(Space.xs))
        Text(
            if (remaining >= 0) "Sisa ${fmtIDR(remaining, hide)}"
            else "Lebih ${fmtIDR(-remaining, hide)}",
            style = MaterialTheme.typography.labelSmall,
            color = if (remaining >= 0) Muted else Expense
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun BudgetEditorSheet(
    editing: BudgetWithSpent?,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSubmit: suspend (Long, Long) -> Unit,
    onSaved: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var categoryId by remember(editing?.id) {
        mutableLongStateOf(editing?.categoryId ?: categories.firstOrNull()?.id ?: 0L)
    }
    var limit by remember(editing?.id) {
        mutableStateOf(editing?.limitAmount?.toString()?.let(::formatWithThousands) ?: "")
    }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = { if (!saving) onDismiss() },
        sheetState = sheetState,
        containerColor = CardSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = Space.xl)
                .padding(bottom = Space.xl)
        ) {
            Text(
                if (editing == null) "Budget baru" else "Edit budget",
                style = MaterialTheme.typography.headlineSmall,
                color = Ink
            )
            Text(
                "Tetapkan batas pengeluaran bulanan",
                style = MaterialTheme.typography.bodySmall,
                color = Muted
            )
            Spacer(Modifier.height(Space.lg))
            Text("Kategori", style = MaterialTheme.typography.labelLarge, color = InkSoft)
            Spacer(Modifier.height(Space.sm))
            if (editing != null) {
                val category = categories.firstOrNull { it.id == categoryId }
                PillChip(
                    text = category?.name ?: "Kategori",
                    selected = true,
                    onClick = {},
                    icon = category?.let { categoryIcon(it.name, it.type) }
                )
            } else if (categories.isEmpty()) {
                Text(
                    "Semua kategori pengeluaran sudah punya budget.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Space.sm),
                    verticalArrangement = Arrangement.spacedBy(Space.sm)
                ) {
                    categories.forEach { category ->
                        PillChip(
                            text = category.name,
                            selected = categoryId == category.id,
                            onClick = { categoryId = category.id },
                            icon = categoryIcon(category.name, category.type)
                        )
                    }
                }
            }
            Spacer(Modifier.height(Space.lg))
            Text("Batas budget", style = MaterialTheme.typography.labelLarge, color = InkSoft)
            Spacer(Modifier.height(Space.sm))
            OutlinedTextField(
                value = limit,
                onValueChange = { value ->
                    limit = if (value.isBlank()) "" else formatWithThousands(value)
                    error = null
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("0", color = Muted) },
                leadingIcon = {
                    Text("Rp", style = MaterialTheme.typography.titleMedium, color = InkSoft)
                },
                singleLine = true,
                shape = InputShape,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceSoft,
                    unfocusedContainerColor = SurfaceSoft,
                    focusedBorderColor = Accent,
                    unfocusedBorderColor = Line,
                    cursorColor = Accent
                )
            )
            if (error != null) {
                Spacer(Modifier.height(Space.md))
                Text(error!!, style = MaterialTheme.typography.bodySmall, color = Expense)
            }
            Spacer(Modifier.height(Space.xl))
            PrimaryButton(
                text = "Simpan budget",
                onClick = {
                    val parsed = limit.filter { it.isDigit() }.toLongOrNull() ?: 0L
                    when {
                        categoryId <= 0L -> error = "Pilih kategori"
                        parsed <= 0L -> error = "Batas budget harus > 0"
                        else -> scope.launch {
                            saving = true
                            error = null
                            runCatching { onSubmit(categoryId, parsed) }
                                .onSuccess {
                                    saving = false
                                    onSaved()
                                    onDismiss()
                                }
                                .onFailure {
                                    saving = false
                                    error = it.message ?: "Gagal menyimpan budget"
                                }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                loading = saving,
                enabled = !saving && (editing != null || categories.isNotEmpty())
            )
            Spacer(Modifier.height(Space.md))
        }
    }
}
