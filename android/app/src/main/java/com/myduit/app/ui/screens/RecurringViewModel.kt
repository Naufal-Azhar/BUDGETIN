package com.myduit.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myduit.app.AppContainer
import com.myduit.app.data.Category
import com.myduit.app.data.RecurringTemplate
import com.myduit.app.data.Wallet
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

class RecurringViewModel(private val container: AppContainer) : ViewModel() {
    private val repo get() = container.repository

    val templates: StateFlow<List<RecurringTemplate>> =
        repo.observeRecurring()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<Category>> =
        repo.observeCategories()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wallets: StateFlow<List<Wallet>> =
        repo.observeWalletOptions()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hideNominal: StateFlow<Boolean> =
        container.settings.hideNominal
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    suspend fun save(template: RecurringTemplate) = repo.upsertRecurring(template)

    suspend fun delete(template: RecurringTemplate) = repo.deleteRecurring(template)

    suspend fun setActive(id: Long, active: Boolean) = repo.setRecurringActive(id, active)

    suspend fun runDue(): Int = repo.runDueRecurring(LocalDate.now())
}
