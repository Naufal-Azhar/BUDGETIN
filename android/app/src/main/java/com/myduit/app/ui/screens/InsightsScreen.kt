package com.myduit.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.myduit.app.AppContainer
import com.myduit.app.data.Category
import com.myduit.app.data.Transaction
import com.myduit.app.intelligence.analytics.FinancialInsight
import com.myduit.app.ui.Bg
import com.myduit.app.ui.CardSurface
import com.myduit.app.ui.ChartBlue
import com.myduit.app.ui.ChartOrange
import com.myduit.app.ui.Expense
import com.myduit.app.ui.Income
import com.myduit.app.ui.Ink
import com.myduit.app.ui.InkSoft
import com.myduit.app.ui.Line
import com.myduit.app.ui.Muted
import com.myduit.app.ui.Space
import com.myduit.app.ui.components.CalendarHeatmap
import com.myduit.app.ui.components.CashFlowDonutChart
import com.myduit.app.ui.components.CategoryDonutChart
import com.myduit.app.ui.components.IconBadge
import com.myduit.app.ui.components.LabelValue
import com.myduit.app.ui.components.MonthSelector
import com.myduit.app.ui.components.MonthYearPickerDialog
import com.myduit.app.ui.components.MyduitCard
import com.myduit.app.ui.components.SectionHeader
import com.myduit.app.ui.components.SpendingTrendChart
import com.myduit.app.ui.components.TransactionRow
import com.myduit.app.ui.fmtDateFull
import com.myduit.app.ui.fmtIDR
import com.myduit.app.ui.monthlySubscriptionEquivalent
import com.myduit.app.ui.yearMonthLabel
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToLong

@Composable
fun InsightsScreen(container: AppContainer, onBack: () -> Unit) {
    val vm: InsightsViewModel = viewModel(factory = vmFactory(container))
    val period by vm.period.collectAsStateWithLifecycle()
    val totals by vm.totals.collectAsStateWithLifecycle()
    val breakdown by vm.breakdown.collectAsStateWithLifecycle()
    val monthlyTotals by vm.monthlyTotals.collectAsStateWithLifecycle()
    val dailyExpense by vm.dailyExpense.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val subscriptions by vm.subscriptions.collectAsStateWithLifecycle()
    val budgets by vm.budgets.collectAsStateWithLifecycle()
    val hide by vm.hideNominal.collectAsStateWithLifecycle()
    val insights by vm.insights.collectAsStateWithLifecycle()

    var showMonthPicker by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }

    val currentMonth = YearMonth.now()
    val daysInMonth = period.lengthOfMonth()
    val elapsedDays = if (period == currentMonth) LocalDate.now().dayOfMonth else daysInMonth
    val projected = if (period == currentMonth && elapsedDays > 0) {
        (totals.expense.toDouble() / elapsedDays * daysInMonth).roundToLong()
    } else {
        totals.expense
    }
    val activeSubsMonthly = subscriptions
        .filter { it.active }
        .sumOf { monthlySubscriptionEquivalent(it.amount, it.cycle) }

    val averageDaily = if (elapsedDays > 0) totals.expense / elapsedDays else 0L
    val savingsRate = if (totals.income > 0) {
        ((totals.income - totals.expense).toDouble() / totals.income * 100).roundToLong()
    } else null
    val previousMonthExpense = monthlyTotals
        .firstOrNull { it.month == period.minusMonths(1).toString() }
        ?.expense
    val monthOverMonth = if (previousMonthExpense != null && previousMonthExpense > 0) {
        ((totals.expense - previousMonthExpense).toDouble() / previousMonthExpense * 100).roundToLong()
    } else null
    val topCategory = breakdown
        .filter { it.type == "expense" && it.total > 0 }
        .maxByOrNull { it.total }
        ?.let { total ->
            val name = categories.firstOrNull { it.id == total.categoryId }?.name ?: "Lainnya"
            name to total.total
        }
    val topTransaction = transactions
        .filter { it.type == "expense" }
        .maxByOrNull { it.amount }
    val budgetLimit = budgets.sumOf { it.limitAmount }
    val budgetSpent = budgets.sumOf { it.spent }
    val budgetPercent = if (budgetLimit > 0) {
        (budgetSpent.toDouble() / budgetLimit * 100).roundToLong()
    } else null

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { inner ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(inner),
            contentPadding = PaddingValues(
                start = Space.xl,
                end = Space.xl,
                top = Space.lg,
                bottom = 40.dp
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
                                "Analitik",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Ink
                            )
                            Text(
                                "Insight pengeluaran dan perkiraan",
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

            item("forecast") {
                MyduitCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (period == currentMonth) "Perkiraan akhir bulan" else "Total pengeluaran",
                                style = MaterialTheme.typography.labelSmall,
                                color = Muted
                            )
                            Spacer(Modifier.height(Space.xs))
                            Text(
                                fmtIDR(projected, hide),
                                style = MaterialTheme.typography.headlineLarge,
                                color = Ink
                            )
                        }
                        IconBadge(Icons.Filled.Insights, ChartBlue, size = 48.dp)
                    }
                    Spacer(Modifier.height(Space.sm))
                    Text(
                        if (period == currentMonth) {
                            "Perkiraan dari rata-rata harian: ${fmtIDR(totals.expense, hide)} dalam $elapsedDays dari $daysInMonth hari."
                        } else {
                            "Bulan ${yearMonthLabel(period)} sudah selesai."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                    if (activeSubsMonthly > 0L) {
                        Spacer(Modifier.height(Space.sm))
                        Text(
                            "Langganan aktif setara ${fmtIDR(activeSubsMonthly, hide)}/bulan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            item("highlights") {
                MyduitCard {
                    SectionHeader(
                        title = "Insight Myduit",
                        subtitle = "Dihitung dari data aktual · ${yearMonthLabel(period)}"
                    )
                    Spacer(Modifier.height(Space.md))
                    if (insights.isEmpty()) {
                        Text(
                            "Insight sedang dihitung…",
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted
                        )
                    }
                    insights.forEach { insight ->
                        InsightRow(insight)
                        Spacer(Modifier.height(Space.sm))
                    }
                }
            }

            item("summary") {
                MyduitCard {
                    SectionHeader(
                        title = "Ringkasan insight",
                        subtitle = yearMonthLabel(period)
                    )
                    Spacer(Modifier.height(Space.md))
                    LabelValue("Rata-rata harian", fmtIDR(averageDaily, hide))
                    if (savingsRate != null) {
                        Spacer(Modifier.height(Space.xs))
                        LabelValue(
                            "Rasio tabungan",
                            "$savingsRate%",
                            valueColor = if (savingsRate >= 0) Income else Expense
                        )
                    }
                    if (monthOverMonth != null) {
                        Spacer(Modifier.height(Space.xs))
                        LabelValue(
                            "Vs bulan lalu",
                            "${if (monthOverMonth > 0) "+" else ""}$monthOverMonth%",
                            valueColor = if (monthOverMonth > 0) Expense else Income
                        )
                    }
                    if (topCategory != null) {
                        Spacer(Modifier.height(Space.xs))
                        LabelValue(
                            "Kategori terbesar",
                            "${topCategory.first} · ${fmtIDR(topCategory.second, hide)}"
                        )
                    }
                    if (topTransaction != null) {
                        val name = categories.firstOrNull { it.id == topTransaction.categoryId }?.name
                            ?: "Lainnya"
                        Spacer(Modifier.height(Space.xs))
                        LabelValue(
                            "Transaksi terbesar",
                            "$name · ${fmtIDR(topTransaction.amount, hide)}"
                        )
                    }
                    if (budgetPercent != null) {
                        Spacer(Modifier.height(Space.xs))
                        LabelValue(
                            "Budget terpakai",
                            "$budgetPercent%",
                            valueColor = if (budgetPercent > 100) Expense else Income
                        )
                    } else {
                        Spacer(Modifier.height(Space.xs))
                        LabelValue("Budget", "Belum diatur")
                    }
                    if (activeSubsMonthly > 0L) {
                        Spacer(Modifier.height(Space.xs))
                        LabelValue(
                            "Langganan/bulan",
                            fmtIDR(activeSubsMonthly, hide)
                        )
                    }
                }
            }

            item("cash-flow") {
                MyduitCard {
                    SectionHeader("Arus kas", subtitle = yearMonthLabel(period))
                    Spacer(Modifier.height(Space.lg))
                    CashFlowDonutChart(totals.income, totals.expense, hide)
                }
            }

            item("trend") {
                MyduitCard {
                    SectionHeader("Tren pengeluaran", subtitle = yearMonthLabel(period))
                    Spacer(Modifier.height(Space.lg))
                    SpendingTrendChart(dailyExpense, period, hide)
                }
            }

            item("donut") {
                MyduitCard {
                    SectionHeader("Komposisi kategori", subtitle = yearMonthLabel(period))
                    Spacer(Modifier.height(Space.lg))
                    CategoryDonutChart(breakdown, categories, hide)
                }
            }

            item("heatmap") {
                MyduitCard {
                    SectionHeader(
                        "Kalender pengeluaran",
                        subtitle = "Ketuk tanggal untuk melihat transaksi"
                    )
                    Spacer(Modifier.height(Space.lg))
                    CalendarHeatmap(
                        daily = dailyExpense,
                        month = period,
                        onDayClick = { selectedDate = it }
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

    selectedDate?.let { date ->
        val dayTransactions = transactions.filter { it.date == date.toString() }
        val dayTotal = dayTransactions.filter { it.type == "expense" }.sumOf { it.amount }
        Dialog(onDismissRequest = { selectedDate = null }) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, Line)
            ) {
                Column(Modifier.padding(Space.xl)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                fmtDateFull(date.toString()),
                                style = MaterialTheme.typography.titleLarge,
                                color = Ink
                            )
                            Text(
                                "Pengeluaran ${fmtIDR(dayTotal, hide)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Muted
                            )
                        }
                        IconButton(onClick = { selectedDate = null }) {
                            Icon(Icons.Filled.Close, contentDescription = "Tutup", tint = Muted)
                        }
                    }
                    Spacer(Modifier.height(Space.sm))
                    if (dayTransactions.isEmpty()) {
                        Text(
                            "Tidak ada transaksi pada tanggal ini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted
                        )
                    } else {
                        LazyColumn(
                            Modifier.heightIn(max = 420.dp),
                            verticalArrangement = Arrangement.spacedBy(Space.xs)
                        ) {
                            items(dayTransactions, key = { it.id }) { transaction ->
                                val name = categories.firstOrNull { it.id == transaction.categoryId }?.name
                                    ?: "Lainnya"
                                TransactionRow(
                                    transaction = transaction,
                                    categoryName = name,
                                    hide = hide,
                                    onClick = {}
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightRow(insight: FinancialInsight) {
    val color = when (insight.tone) {
        FinancialInsight.Tone.POSITIVE -> Income
        FinancialInsight.Tone.NEGATIVE -> Expense
        FinancialInsight.Tone.WARNING -> ChartOrange
        FinancialInsight.Tone.NEUTRAL -> MaterialTheme.colorScheme.secondary
    }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Filled.Insights, color, size = 30.dp)
            Spacer(Modifier.width(Space.sm))
            Text(insight.title, style = MaterialTheme.typography.titleSmall, color = Ink)
        }
        Spacer(Modifier.height(Space.xs))
        Text(insight.detail, style = MaterialTheme.typography.bodySmall, color = InkSoft)
        Text(insight.source, style = MaterialTheme.typography.labelSmall, color = Muted)
    }
}
