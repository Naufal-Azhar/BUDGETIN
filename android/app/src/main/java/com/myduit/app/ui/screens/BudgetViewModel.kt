package com.myduit.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myduit.app.AppContainer
import com.myduit.app.data.BudgetWithSpent
import com.myduit.app.data.Category
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetViewModel(private val container: AppContainer) : ViewModel() {
    private val repo get() = container.repository

    val period: StateFlow<YearMonth> = container.period

    val categories: StateFlow<List<Category>> =
        repo.observeCategories()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgets: StateFlow<List<BudgetWithSpent>> =
        container.period.flatMapLatest { month ->
            repo.observeBudgets(month.toString())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hideNominal: StateFlow<Boolean> =
        container.settings.hideNominal
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setPeriod(period: YearMonth) = container.setPeriod(period)

    fun previousMonth() = container.previousMonth()

    fun nextMonth() = container.nextMonth()

    suspend fun save(categoryId: Long, month: YearMonth, limitAmount: Long) =
        repo.upsertBudget(categoryId, month.toString(), limitAmount)

    suspend fun delete(budget: BudgetWithSpent) =
        repo.deleteBudget(
            com.myduit.app.data.Budget(
                id = budget.id,
                categoryId = budget.categoryId,
                month = budget.month,
                limitAmount = budget.limitAmount,
                createdAt = budget.createdAt
            )
        )
}
