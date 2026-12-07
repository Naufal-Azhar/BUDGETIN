package com.myduit.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.myduit.app.AppContainer
import com.myduit.app.data.BudgetWithSpent
import com.myduit.app.data.DashboardWidget
import com.myduit.app.data.DebtWithProgress
import com.myduit.app.data.TrxTotals
import com.myduit.app.data.WalletWithBalance
import com.myduit.app.ui.Accent
import com.myduit.app.ui.Bg
import com.myduit.app.ui.CardShape
import com.myduit.app.ui.ChartBlue
import com.myduit.app.ui.ChartOrange
import com.myduit.app.ui.Expense
import com.myduit.app.ui.Income
import com.myduit.app.ui.Ink
import com.myduit.app.ui.Line
import com.myduit.app.ui.Muted
import com.myduit.app.ui.OnAccent
import com.myduit.app.ui.PillShape
import com.myduit.app.ui.Space
import com.myduit.app.ui.SurfaceSoft
import com.myduit.app.ui.components.CashFlowDonutChart
import com.myduit.app.ui.components.CalculatorSheet
import com.myduit.app.ui.components.CategoryProgressList
import com.myduit.app.ui.components.EmptyState
import com.myduit.app.ui.components.GoalCard
import com.myduit.app.ui.components.MetricCard
import com.myduit.app.ui.components.MonthSelector
import com.myduit.app.ui.components.MonthYearPickerDialog
import com.myduit.app.ui.components.MyduitCard
import com.myduit.app.ui.components.ProgressBar
import com.myduit.app.ui.components.SectionHeader
import com.myduit.app.ui.components.TransactionEditorSheet
import com.myduit.app.ui.components.TransactionRow
import com.myduit.app.ui.components.WalletMiniCard
import com.myduit.app.ui.fmtCompactIDR
import com.myduit.app.ui.fmtIDR
import com.myduit.app.ui.yearMonthLabel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToLong

@Composable
fun DashboardScreen(
    container: AppContainer,
    onOpenTransactions: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenWallets: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenMore: () -> Unit,
    onOpenDebts: () -> Unit
) {
    val vm: DashboardViewModel = viewModel(factory = vmFactory(container))
    val period by vm.period.collectAsStateWithLifecycle()
    val totals by vm.totals.collectAsStateWithLifecycle()
    val allTimeTotals by vm.allTimeTotals.collectAsStateWithLifecycle()
    val breakdown by vm.breakdown.collectAsStateWithLifecycle()
    val recent by vm.recentTransactions.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val wallets by vm.wallets.collectAsStateWithLifecycle()
    val budgets by vm.budgets.collectAsStateWithLifecycle()
    val goals by vm.goals.collectAsStateWithLifecycle()
    val debts by vm.debts.collectAsStateWithLifecycle()
    val hide by vm.hideNominal.collectAsStateWithLifecycle()
    val dark by container.dark.collectAsStateWithLifecycle()
    val widgetOrder by vm.dashboardOrder.collectAsStateWithLifecycle()
    val widgetHidden by vm.dashboardHidden.collectAsStateWithLifecycle()
    val visibleWidgets = widgetOrder.filterNot { it in widgetHidden }

    var showQuickAdd by remember { mutableStateOf(false) }
    var showCalculator by remember { mutableStateOf(false) }
    var showMonthPicker by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val walletNames = remember(wallets) { wallets.associate { it.id to it.name } }
    val walletTotal = if (wallets.isNotEmpty()) {
        wallets.sumOf { it.balance }
    } else {
        allTimeTotals.income - allTimeTotals.expense
    }
    val currentMonth = YearMonth.now()
    val daysInMonth = period.lengthOfMonth()
    val elapsedDays = if (period == currentMonth) LocalDate.now().dayOfMonth else daysInMonth
    val projectedExpense = if (period == currentMonth && elapsedDays > 0) {
        (totals.expense.toDouble() / elapsedDays * daysInMonth).roundToLong()
    } else {
        totals.expense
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
                onClick = { showQuickAdd = true },
                containerColor = Accent,
                contentColor = OnAccent,
                shape = RoundedCornerShape(20.dp),
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Tambah") }
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner),
            contentPadding = PaddingValues(
                start = Space.xl,
                end = Space.xl,
                top = Space.lg,
                bottom = 120.dp
            ),
            verticalArrangement = Arrangement.spacedBy(Space.xxl)
        ) {
            item("header") {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Myduit",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Ink
                            )
                            Text(
                                "Ringkasan keuanganmu",
                                style = MaterialTheme.typography.bodySmall,
                                color = Muted
                            )
                        }
                        IconButton(onClick = { showCalculator = true }) {
                            Icon(
                                Icons.Filled.Calculate,
                                contentDescription = "Buka kalkulator",
                                tint = Muted
                            )
                        }
                        IconButton(onClick = { container.toggleDark() }) {
                            Icon(
                                if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = if (dark) "Gunakan mode terang" else "Gunakan mode gelap",
                                tint = Muted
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

            if (visibleWidgets.isEmpty()) {
                item("empty-dashboard") {
                    MyduitCard {
                        EmptyState(
                            icon = Icons.Filled.Dashboard,
                            title = "Dashboard kosong",
                            subtitle = "Aktifkan kembali widget favoritmu di halaman Lainnya.",
                            actionLabel = "Buka Lainnya",
                            onAction = onOpenMore
                        )
                    }
                }
            }

            visibleWidgets.forEach { widget ->
                when (widget) {
                    DashboardWidget.HERO -> item("hero") {
                        BalanceHeroCard(
                            totalBalance = walletTotal,
                            monthTotals = totals,
                            hide = hide,
                            period = period
                        )
                    }

                    DashboardWidget.WALLETS -> item("wallets") {
                        WalletsWidget(wallets, hide, onOpenWallets)
                    }

                    DashboardWidget.METRICS -> item("metrics") {
                        Row(horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                            MetricCard(
                                label = "Masuk",
                                value = fmtCompactIDR(totals.income, hide),
                                icon = Icons.AutoMirrored.Filled.TrendingUp,
                                tint = Income,
                                modifier = Modifier.weight(1f)
                            )
                            MetricCard(
                                label = "Keluar",
                                value = fmtCompactIDR(totals.expense, hide),
                                icon = Icons.AutoMirrored.Filled.TrendingDown,
                                tint = Expense,
                                modifier = Modifier.weight(1f)
                            )
                            MetricCard(
                                label = "Sisa",
                                value = fmtCompactIDR(totals.income - totals.expense, hide),
                                icon = Icons.Filled.AccountBalanceWallet,
                                tint = ChartBlue,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    DashboardWidget.CHART -> item("chart") {
                        MyduitCard {
                            SectionHeader(
                                title = "Arus kas",
                                subtitle = yearMonthLabel(period),
                                actionLabel = "Analitik",
                                onAction = onOpenInsights
                            )
                            Spacer(Modifier.height(Space.lg))
                            CashFlowDonutChart(totals.income, totals.expense, hide)
                        }
                    }

                    DashboardWidget.FORECAST -> item("forecast") {
                        ForecastWidget(
                            projected = projectedExpense,
                            elapsedDays = elapsedDays,
                            daysInMonth = daysInMonth,
                            isCurrentMonth = period == currentMonth,
                            period = period,
                            hide = hide,
                            onOpenInsights = onOpenInsights
                        )
                    }

                    DashboardWidget.BUDGET -> item("budget-widget") {
                        BudgetWidget(
                            budgets = budgets,
                            hide = hide,
                            period = period,
                            onOpenBudgets = onOpenBudgets
                        )
                    }

                    DashboardWidget.CATEGORIES -> item("categories") {
                        MyduitCard {
                            SectionHeader(
                                title = "Pengeluaran per kategori",
                                subtitle = yearMonthLabel(period),
                                actionLabel = "Budget",
                                onAction = onOpenBudgets
                            )
                            Spacer(Modifier.height(Space.lg))
                            if (breakdown.none { it.type == "expense" && it.total > 0 }) {
                                EmptyState(
                                    icon = Icons.Filled.Category,
                                    title = "Belum ada pengeluaran",
                                    subtitle = "Catat transaksi agar insight kategori muncul di sini."
                                )
                            } else {
                                CategoryProgressList(breakdown, categories, hide)
                            }
                        }
                    }

                    DashboardWidget.GOALS -> item("goals") {
                        Column {
                            SectionHeader(
                                title = "Target",
                                subtitle = "Tabungan yang sedang berjalan",
                                actionLabel = if (goals.isEmpty()) null else "Lihat semua",
                                onAction = if (goals.isEmpty()) null else onOpenGoals
                            )
                            Spacer(Modifier.height(Space.md))
                            if (goals.isEmpty()) {
                                MyduitCard {
                                    EmptyState(
                                        icon = Icons.Filled.Flag,
                                        title = "Belum ada target",
                                        subtitle = "Mulai target pertamamu dan pantau progresnya.",
                                        actionLabel = "Buat target",
                                        onAction = onOpenGoals
                                    )
                                }
                            } else {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(Space.md)
                                ) {
                                    items(goals.take(4), key = { it.id }) { goal ->
                                        GoalCard(
                                            goal = goal,
                                            hide = hide,
                                            onClick = onOpenGoals,
                                            modifier = Modifier.width(280.dp),
                                            compact = true
                                        )
                                    }
                                }
                            }
                        }
                    }

                    DashboardWidget.DEBTS -> item("debts-widget") {
                        DebtSummaryWidget(
                            debts = debts,
                            hide = hide,
                            onOpenDebts = onOpenDebts
                        )
                    }

                    DashboardWidget.RECENT -> item("recent") {
                        Column {
                            SectionHeader(
                                title = "Transaksi terbaru",
                                actionLabel = if (recent.isEmpty()) null else "Lihat semua",
                                onAction = if (recent.isEmpty()) null else onOpenTransactions
                            )
                            Spacer(Modifier.height(Space.md))
                            if (recent.isEmpty()) {
                                MyduitCard {
                                    EmptyState(
                                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                                        title = "Belum ada transaksi",
                                        subtitle = "Catat pengeluaran pertamamu untuk memulai.",
                                        actionLabel = "Tambah transaksi",
                                        onAction = { showQuickAdd = true }
                                    )
                                }
                            } else {
                                MyduitCard(
                                    contentPadding = PaddingValues(
                                        horizontal = Space.lg,
                                        vertical = Space.xs
                                    )
                                ) {
                                    recent.forEachIndexed { index, transaction ->
                                        val name = categories.firstOrNull { it.id == transaction.categoryId }?.name
                                            ?: "Lainnya"
                                        TransactionRow(
                                            transaction = transaction,
                                            categoryName = name,
                                            walletName = walletNames[transaction.walletId],
                                            hide = hide,
                                            onClick = onOpenTransactions
                                        )
                                        if (index != recent.lastIndex) {
                                            HorizontalDivider(color = Line)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> Unit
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

    if (showQuickAdd) {
        TransactionEditorSheet(
            categories = categories,
            wallets = wallets,
            editing = null,
            hide = hide,
            settings = container.settings,
            onDismiss = { showQuickAdd = false },
            onCheckDuplicate = vm::hasSimilarTransaction,
            onLoadReceipt = vm::getReceiptDetails,
            onFindCorrections = vm::findReceiptCorrections,
            onSubmit = { draft ->
                vm.saveTransaction(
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
            onSaved = {
                scope.launch { snackbar.showSnackbar("Transaksi disimpan") }
            }
        )
    }

    if (showCalculator) {
        CalculatorSheet(
            settings = container.settings,
            onDismiss = { showCalculator = false }
        )
    }
}
@Composable
private fun BalanceHeroCard(
    totalBalance: Long,
    monthTotals: TrxTotals,
    hide: Boolean,
    period: YearMonth
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CardShape,
        color = Accent,
        contentColor = OnAccent,
        shadowElevation = 18.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
    ) {
        Column(Modifier.padding(Space.xxl)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Total Saldo",
                    style = MaterialTheme.typography.labelLarge,
                    color = OnAccent.copy(alpha = 0.7f),
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = PillShape,
                    color = OnAccent.copy(alpha = 0.1f)
                ) {
                    Text(
                        yearMonthLabel(period),
                        style = MaterialTheme.typography.labelSmall,
                        color = OnAccent,
                        modifier = Modifier.padding(horizontal = Space.md, vertical = 5.dp)
                    )
                }
            }
            Spacer(Modifier.height(Space.sm))
            Text(
                fmtIDR(totalBalance, hide),
                style = MaterialTheme.typography.displayMedium,
                color = OnAccent
            )
            Spacer(Modifier.height(Space.xl))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.xxl)) {
                HeroStat("Pemasukan", monthTotals.income, hide, isIncome = true)
                HeroStat("Pengeluaran", monthTotals.expense, hide, isIncome = false)
            }
        }
    }
}

@Composable
private fun HeroStat(label: String, value: Long, hide: Boolean, isIncome: Boolean) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(7.dp)
                    .background(
                        if (isIncome) Color(0xFF0B6B4F) else Color(0xFF9B2C2C),
                        CircleShape
                    )
            )
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = OnAccent.copy(alpha = 0.68f)
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            fmtCompactIDR(value, hide),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = OnAccent
        )
    }
}

@Composable
private fun ForecastWidget(
    projected: Long,
    elapsedDays: Int,
    daysInMonth: Int,
    isCurrentMonth: Boolean,
    period: YearMonth,
    hide: Boolean,
    onOpenInsights: () -> Unit
) {
    MyduitCard {
        SectionHeader(
            title = "Perkiraan akhir bulan",
            subtitle = yearMonthLabel(period),
            actionLabel = "Analitik",
            onAction = onOpenInsights
        )
        Spacer(Modifier.height(Space.md))
        Text(
            fmtIDR(projected, hide),
            style = MaterialTheme.typography.headlineSmall,
            color = Ink
        )
        Spacer(Modifier.height(Space.xs))
        Text(
            if (isCurrentMonth) {
                "Berdasarkan rata-rata $elapsedDays dari $daysInMonth hari."
            } else {
                "Periode ini sudah selesai."
            },
            style = MaterialTheme.typography.bodySmall,
            color = Muted
        )
    }
}

@Composable
private fun BudgetWidget(
    budgets: List<BudgetWithSpent>,
    hide: Boolean,
    period: YearMonth,
    onOpenBudgets: () -> Unit
) {
    val limit = budgets.sumOf { it.limitAmount }
    val spent = budgets.sumOf { it.spent }
    val fraction = if (limit > 0) (spent.toFloat() / limit).coerceIn(0f, 1f) else 0f
    val remaining = limit - spent
    val color = when {
        spent > limit -> Expense
        fraction >= 0.8f -> ChartOrange
        else -> ChartBlue
    }

    MyduitCard {
        SectionHeader(
            title = "Budget",
            subtitle = yearMonthLabel(period),
            actionLabel = "Atur",
            onAction = onOpenBudgets
        )
        Spacer(Modifier.height(Space.md))
        if (budgets.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.Savings,
                title = "Belum ada budget",
                subtitle = "Tetapkan batas pengeluaran per kategori.",
                actionLabel = "Atur budget",
                onAction = onOpenBudgets
            )
        } else {
            Text(
                "${fmtIDR(spent, hide)} / ${fmtIDR(limit, hide)}",
                style = MaterialTheme.typography.titleSmall,
                color = Ink
            )
            Spacer(Modifier.height(Space.sm))
            ProgressBar(fraction, color, height = 8.dp)
            Spacer(Modifier.height(Space.xs))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    if (remaining >= 0) "Sisa ${fmtIDR(remaining, hide)}"
                    else "Lebih ${fmtIDR(-remaining, hide)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (remaining >= 0) Muted else Expense
                )
                Text(
                    "${(fraction * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = color
                )
            }
        }
    }
}

@Composable
private fun DebtSummaryWidget(
    debts: List<DebtWithProgress>,
    hide: Boolean,
    onOpenDebts: () -> Unit
) {
    val payable = debts.filter { it.kind == "payable" }
        .sumOf { (it.principal - it.paid).coerceAtLeast(0) }
    val receivable = debts.filter { it.kind == "receivable" }
        .sumOf { (it.principal - it.paid).coerceAtLeast(0) }
    val dueSoon = debts.count { debt ->
        val remaining = debt.principal - debt.paid
        val date = debt.dueDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        remaining > 0 && date != null && !date.isBefore(LocalDate.now()) &&
            java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), date) <= 3
    }
    Column {
        SectionHeader(
            title = "Hutang & piutang",
            subtitle = if (dueSoon > 0) "$dueSoon mendekati jatuh tempo" else "Sisa kewajiban dan tagihan",
            actionLabel = if (debts.isEmpty()) null else "Kelola",
            onAction = if (debts.isEmpty()) null else onOpenDebts
        )
        Spacer(Modifier.height(Space.md))
        MyduitCard {
            if (debts.isEmpty()) {
                EmptyState(
                    icon = Icons.Filled.Payments,
                    title = "Belum ada catatan",
                    subtitle = "Catat hutang atau piutang agar sisa kewajiban terpantau.",
                    actionLabel = "Tambah catatan",
                    onAction = onOpenDebts
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(Space.lg)) {
                    Column(Modifier.weight(1f)) {
                        Text("Hutang", style = MaterialTheme.typography.bodySmall, color = Muted)
                        Text(fmtIDR(payable, hide), style = MaterialTheme.typography.titleLarge, color = Expense)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Piutang", style = MaterialTheme.typography.bodySmall, color = Muted)
                        Text(fmtIDR(receivable, hide), style = MaterialTheme.typography.titleLarge, color = Income)
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletsWidget(
    wallets: List<WalletWithBalance>,
    hide: Boolean,
    onOpenWallets: () -> Unit
) {
    Column {
        SectionHeader(
            title = "Dompet",
            subtitle = "${wallets.count { !it.archived }} dompet aktif",
            actionLabel = "Kelola",
            onAction = onOpenWallets
        )
        Spacer(Modifier.height(Space.md))
        if (wallets.isEmpty()) {
            MyduitCard {
                EmptyState(
                    icon = Icons.Filled.AccountBalanceWallet,
                    title = "Belum ada dompet",
                    subtitle = "Pisahkan uang tunai, bank, dan e-wallet.",
                    actionLabel = "Tambah dompet",
                    onAction = onOpenWallets
                )
            }
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                items(wallets, key = { it.id }) { wallet ->
                    WalletMiniCard(
                        wallet = wallet,
                        hide = hide,
                        onClick = onOpenWallets,
                        modifier = Modifier.width(190.dp)
                    )
                }
            }
        }
    }
}
