package com.myduit.app.ui.screens

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myduit.app.AppContainer
import com.myduit.app.domain.model.ReceiptDetails
import com.myduit.app.domain.model.ReceiptLearning
import com.myduit.app.data.Category
import com.myduit.app.data.Transaction
import com.myduit.app.data.WalletWithBalance
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth

private data class TransactionQuery(
    val period: YearMonth,
    val type: String?,
    val categoryId: Long?,
    val query: String
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class TransactionsViewModel(private val container: AppContainer) : ViewModel() {
    private val repo get() = container.repository

    private val _type = MutableStateFlow<String?>(null)
    private val _categoryId = MutableStateFlow<Long?>(null)
    private val _q = MutableStateFlow("")

    val period: StateFlow<YearMonth> = container.period
    val type: StateFlow<String?> = _type.asStateFlow()
    val categoryId: StateFlow<Long?> = _categoryId.asStateFlow()
    val q: StateFlow<String> = _q.asStateFlow()

    val categories: StateFlow<List<Category>> =
        repo.observeCategories()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hideNominal: StateFlow<Boolean> =
        container.settings.hideNominal
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val wallets: StateFlow<List<WalletWithBalance>> =
        repo.observeWallets()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<Transaction>> =
        combine(container.period, _type, _categoryId, _q) { period, type, categoryId, query ->
            TransactionQuery(period, type, categoryId, query)
        }.flatMapLatest { query ->
            repo.observeTransactions(
                month = "%02d".format(query.period.monthValue),
                year = query.period.year.toString(),
                type = query.type,
                categoryId = query.categoryId,
                q = query.query.ifBlank { null }
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Unfiltered month data for the calendar; independent of search/type/category filters. */
    val monthTransactions: StateFlow<List<Transaction>> =
        container.period.flatMapLatest { period ->
            repo.observeTransactions(
                month = "%02d".format(period.monthValue),
                year = period.year.toString(),
                type = null,
                categoryId = null,
                q = null
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setPeriod(period: YearMonth) {
        container.setPeriod(period)
    }

    fun previousMonth() {
        container.previousMonth()
    }

    fun nextMonth() {
        container.nextMonth()
    }

    fun setType(type: String?) {
        _type.value = type
    }

    fun setCategory(categoryId: Long?) {
        _categoryId.value = categoryId
    }

    fun setQuery(query: String) {
        _q.value = query
    }

    fun clearFilters() {
        _type.value = null
        _categoryId.value = null
        _q.value = ""
    }

    suspend fun hasSimilarTransaction(id: Long, type: String, amount: Long, walletId: Long?, date: LocalDate) =
        repo.hasSimilarTransaction(id, type, amount, walletId, date)

    suspend fun getReceiptDetails(id: Long) = repo.getReceiptDetails(id)
    suspend fun findReceiptCorrections(names: List<String>) = repo.findReceiptCorrections(names)

    suspend fun save(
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

    suspend fun delete(t: Transaction) = repo.deleteTrx(t)
}
