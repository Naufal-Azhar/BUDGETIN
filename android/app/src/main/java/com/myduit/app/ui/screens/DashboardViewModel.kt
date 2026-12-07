package com.myduit.app.ui.screens

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myduit.app.AppContainer
import com.myduit.app.domain.model.ReceiptDetails
import com.myduit.app.domain.model.ReceiptLearning
import com.myduit.app.data.Category
import com.myduit.app.data.CategoryTotal
import com.myduit.app.data.BudgetWithSpent
import com.myduit.app.data.DashboardWidget
import com.myduit.app.data.DebtWithProgress
import com.myduit.app.data.GoalWithProgress
import com.myduit.app.data.Transaction
import com.myduit.app.data.TrxTotals
import com.myduit.app.data.WalletWithBalance
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class DashboardViewModel(private val container: AppContainer) : ViewModel() {
    private val repo get() = container.repository
    private val settings get() = container.settings

    val period: StateFlow<YearMonth> = container.period

    private fun monthKey(period: YearMonth): String = "%02d".format(period.monthValue)

    val totals: StateFlow<TrxTotals> =
        container.period.flatMapLatest { p ->
            repo.observeTotals(monthKey(p), p.year.toString())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TrxTotals(0, 0, 0))

    val allTimeTotals: StateFlow<TrxTotals> =
        repo.observeAllTimeTotals()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TrxTotals(0, 0, 0))

    val breakdown: StateFlow<List<CategoryTotal>> =
        container.period.flatMapLatest { p ->
            repo.observeCategoryBreakdown(p.year.toString(), monthKey(p))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentTransactions: StateFlow<List<Transaction>> =
        container.period.flatMapLatest { p ->
            repo.observeTransactions(monthKey(p), p.year.toString(), null, null, null)
                .map { it.take(4) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<Category>> =
        repo.observeCategories()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wallets: StateFlow<List<WalletWithBalance>> =
        repo.observeWallets()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgets: StateFlow<List<BudgetWithSpent>> =
        container.period.flatMapLatest { period ->
            repo.observeBudgets(period.toString())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val goals: StateFlow<List<GoalWithProgress>> =
        repo.observeGoals()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val debts: StateFlow<List<DebtWithProgress>> =
        repo.observeDebts()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hideNominal: StateFlow<Boolean> =
        settings.hideNominal
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val dashboardOrder: StateFlow<List<String>> =
        settings.dashboardOrder
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardWidget.defaultOrder)

    val dashboardHidden: StateFlow<Set<String>> =
        settings.dashboardHidden
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    fun setPeriod(period: YearMonth) {
        container.setPeriod(period)
    }

    fun previousMonth() {
        container.previousMonth()
    }

    fun nextMonth() {
        container.nextMonth()
    }

    suspend fun hasSimilarTransaction(id: Long, type: String, amount: Long, walletId: Long?, date: LocalDate) =
        repo.hasSimilarTransaction(id, type, amount, walletId, date)

    suspend fun getReceiptDetails(id: Long) = repo.getReceiptDetails(id)
    suspend fun findReceiptCorrections(names: List<String>) = repo.findReceiptCorrections(names)

    suspend fun saveTransaction(
        id: Long,
        type: String,
        amount: Long,
        categoryId: Long,
        walletId: Long?,
        date: LocalDate,
        note: String,
        photoPath: String?,
        newPhoto: Uri?,
        barcode: String? = null,
        createdAt: String = "",
        receipt: ReceiptDetails? = null,
        learning: ReceiptLearning? = null
    ): Long = repo.saveTrxWithPhoto(
        id = id,
        type = type,
        amount = amount,
        categoryId = categoryId,
        walletId = walletId,
        date = date.toString(),
        note = note,
        photoPath = photoPath,
        newPhoto = newPhoto,
        barcode = barcode,
        createdAt = createdAt,
        receipt = receipt,
        learning = learning
    )

    suspend fun addTransfer(
        fromWalletId: Long,
        toWalletId: Long,
        amount: Long,
        date: LocalDate,
        note: String
    ): Long = repo.addTransfer(fromWalletId, toWalletId, amount, date.toString(), note)

    suspend fun deleteTransaction(t: Transaction) = repo.deleteTrx(t)
}
