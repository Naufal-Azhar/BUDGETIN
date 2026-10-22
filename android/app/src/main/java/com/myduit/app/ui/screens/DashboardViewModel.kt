package com.myduit.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myduit.app.AppContainer
import com.myduit.app.data.Category
import com.myduit.app.data.CategoryTotal
import com.myduit.app.data.GoalWithProgress
import com.myduit.app.data.TrxTotals
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

class DashboardViewModel(private val container: AppContainer) : ViewModel() {
    private val repo get() = container.repository
    private val settings get() = container.settings

    private val _month = MutableStateFlow(todayMonth())
    private val _year = MutableStateFlow(todayYear())

    val month: StateFlow<String> = _month.asStateFlow()
    val year: StateFlow<String> = _year.asStateFlow()

    val totals: StateFlow<TrxTotals> =
        _month.flatMapLatest { m ->
            _year.flatMapLatest { y -> repo.observeTotals(m, y) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TrxTotals(0, 0, 0))

    val breakdown: StateFlow<List<CategoryTotal>> =
        _year.flatMapLatest { y ->
            _month.flatMapLatest { m -> repo.observeCategoryBreakdown(y, m) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<Category>> =
        repo.observeCategories().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val goals: StateFlow<List<GoalWithProgress>> =
        repo.observeGoals().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hideNominal: StateFlow<Boolean> =
        settings.hideNominal.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private fun todayMonth() = "%02d".format(LocalDate.now().monthValue)
    private fun todayYear() = LocalDate.now().year.toString()
}
