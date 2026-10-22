package com.myduit.app.ui.screens

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myduit.app.AppContainer
import com.myduit.app.data.Category
import com.myduit.app.data.Transaction
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

class TransactionsViewModel(private val container: AppContainer) : ViewModel() {
    private val repo get() = container.repository

    private val _month = MutableStateFlow("%02d".format(LocalDate.now().monthValue))
    private val _year = MutableStateFlow(LocalDate.now().year.toString())
    private val _type = MutableStateFlow<String?>(null)
    private val _categoryId = MutableStateFlow<Long?>(null)
    private val _q = MutableStateFlow("")

    val month: StateFlow<String> = _month.asStateFlow()
    val year: StateFlow<String> = _year.asStateFlow()
    val type: StateFlow<String?> = _type.asStateFlow()
    val categoryId: StateFlow<Long?> = _categoryId.asStateFlow()
    val q: StateFlow<String> = _q.asStateFlow()

    val categories: StateFlow<List<Category>> =
        repo.observeCategories().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<Transaction>> =
        combine(_month, _year, _type, _categoryId, _q) { m, y, t, c, query -> arrayOf(m, y, t, c, query) }
            .flatMapLatest { arr ->
                val m = arr[0] as String
                val y = arr[1] as String
                val t = arr[2] as String?
                val c = arr[3] as Long?
                val query = arr[4] as String
                repo.observeTrx(
                    month = m, year = y, type = t, categoryId = c,
                    q = query.ifBlank { null }
                )
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setType(t: String?) { _type.value = t }
    fun setCategory(c: Long?) { _categoryId.value = c }
    fun setQuery(s: String) { _q.value = s }

    suspend fun save(
        id: Long,
        type: String,
        amount: Long,
        categoryId: Long,
        date: String,
        note: String,
        photoPath: String?
    ): Long = repo.saveTrx(
        Transaction(
            id = id, type = type, amount = amount, categoryId = categoryId,
            note = note, date = date, photo = photoPath
        )
    )

    suspend fun delete(t: Transaction) = repo.deleteTrx(t)

    suspend fun savePhoto(uri: Uri): String = repo.savePhoto(uri)
}
