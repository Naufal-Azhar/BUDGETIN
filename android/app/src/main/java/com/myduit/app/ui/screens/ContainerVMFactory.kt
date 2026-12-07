package com.myduit.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.myduit.app.AppContainer

/** Minimal factory: any VM constructed with AppContainer. */
class ContainerVMFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        // Use reflection-free approach per VM via when below.
        return when (modelClass) {
            DashboardViewModel::class.java -> DashboardViewModel(container)
            TransactionsViewModel::class.java -> TransactionsViewModel(container)
            GoalsViewModel::class.java -> GoalsViewModel(container)
            MoreViewModel::class.java -> MoreViewModel(container)
            BudgetViewModel::class.java -> BudgetViewModel(container)
            WalletsViewModel::class.java -> WalletsViewModel(container)
            InsightsViewModel::class.java -> InsightsViewModel(container)
            RecurringViewModel::class.java -> RecurringViewModel(container)
            SubscriptionsViewModel::class.java -> SubscriptionsViewModel(container)
            DebtsViewModel::class.java -> DebtsViewModel(container)
            else -> throw IllegalArgumentException("Unknown VM ${modelClass.name}")
        } as T
    }
}

/** Helper so screens can write `viewModel(factory = vmFactory(container))` once. */
internal fun vmFactory(container: AppContainer) = ContainerVMFactory(container)
