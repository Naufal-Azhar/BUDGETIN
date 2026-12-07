package com.myduit.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myduit.app.AppContainer
import com.myduit.app.data.Category
import com.myduit.app.data.CategoryTotal
import com.myduit.app.data.BudgetWithSpent
import com.myduit.app.data.DailyTotal
import com.myduit.app.data.MonthlyTotal
import com.myduit.app.data.Subscription
import com.myduit.app.data.Transaction
import com.myduit.app.data.TrxTotals
import com.myduit.app.data.DebtWithProgress
import com.myduit.app.data.GoalWithProgress
import com.myduit.app.intelligence.analytics.FinancialIntelligence
import com.myduit.app.intelligence.analytics.InsightInput
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class InsightsViewModel(private val container: AppContainer) : ViewModel() {
    private val repo get() = container.repository

    val period: StateFlow<YearMonth> = container.period

    val totals: StateFlow<TrxTotals> =
        container.period.flatMapLatest { p ->
            repo.observeTotals("%02d".format(p.monthValue), p.year.toString())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TrxTotals(0, 0, 0))

    val breakdown: StateFlow<List<CategoryTotal>> =
        container.period.flatMapLatest { p ->
            repo.observeCategoryBreakdown(p.year.toString(), "%02d".format(p.monthValue))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val monthlyTotals: StateFlow<List<MonthlyTotal>> =
        repo.observeMonthlyTotals()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyExpense: StateFlow<List<DailyTotal>> =
        container.period.flatMapLatest { p -> repo.observeDailyExpense(p.toString()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<Transaction>> =
        container.period.flatMapLatest { p ->
            repo.observeTransactions(
                month = "%02d".format(p.monthValue),
                year = p.year.toString(),
                type = null,
                categoryId = null,
                q = null
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<Category>> =
        repo.observeCategories()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subscriptions: StateFlow<List<Subscription>> =
        repo.observeSubscriptions()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgets: StateFlow<List<BudgetWithSpent>> =
        container.period.flatMapLatest { period ->
            repo.observeBudgets(period.toString())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hideNominal: StateFlow<Boolean> =
        container.settings.hideNominal
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val debts: StateFlow<List<DebtWithProgress>> =
        repo.observeDebts()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val goals: StateFlow<List<GoalWithProgress>> =
        repo.observeGoals()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Insight deterministik dari data bulan terpilih; dihitung ulang saat input berubah. */
    val insights: StateFlow<List<com.myduit.app.intelligence.analytics.FinancialInsight>> =
        kotlinx.coroutines.flow.combine(
            period, totals, breakdown, budgets, debts, goals, monthlyTotals, categories
        ) { values ->
            @Suppress("UNCHECKED_CAST")
            val p = values[0] as YearMonth
            FinancialIntelligence.analyze(
                InsightInput(
                    period = p,
                    today = java.time.LocalDate.now(),
                    totals = values[1] as TrxTotals,
                    previousExpense = (values[6] as List<MonthlyTotal>)
                        .firstOrNull { it.month == p.minusMonths(1).toString() }?.expense,
                    categoryTotals = values[2] as List<CategoryTotal>,
                    categories = (values[7] as List<Category>).associate { it.id to it.name },
                    budgets = values[3] as List<BudgetWithSpent>,
                    debts = values[4] as List<DebtWithProgress>,
                    goals = values[5] as List<GoalWithProgress>
                )
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setPeriod(period: YearMonth) = container.setPeriod(period)

    fun previousMonth() = container.previousMonth()

    fun nextMonth() = container.nextMonth()
}
