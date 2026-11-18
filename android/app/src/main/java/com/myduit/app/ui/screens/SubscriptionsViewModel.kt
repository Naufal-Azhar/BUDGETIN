package com.myduit.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myduit.app.AppContainer
import com.myduit.app.data.Category
import com.myduit.app.data.Subscription
import com.myduit.app.data.Wallet
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

class SubscriptionsViewModel(private val container: AppContainer) : ViewModel() {
    private val repo get() = container.repository

    val subscriptions: StateFlow<List<Subscription>> =
        repo.observeSubscriptions()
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

    suspend fun save(subscription: Subscription) = repo.upsertSubscription(subscription)

    suspend fun delete(subscription: Subscription) = repo.deleteSubscription(subscription)

    suspend fun setActive(id: Long, active: Boolean) = repo.setSubscriptionActive(id, active)

    suspend fun markPaid(subscription: Subscription): Long? =
        repo.markSubscriptionPaid(subscription, LocalDate.now())
}
