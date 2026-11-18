package com.myduit.app.ui.screens

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myduit.app.AppContainer
import com.myduit.app.data.Transfer
import com.myduit.app.data.Wallet
import com.myduit.app.data.WalletWithBalance
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

class WalletsViewModel(private val container: AppContainer) : ViewModel() {
    private val repo get() = container.repository

    val wallets: StateFlow<List<WalletWithBalance>> =
        repo.observeWallets()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transfers: StateFlow<List<Transfer>> =
        repo.observeTransfers()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hideNominal: StateFlow<Boolean> =
        container.settings.hideNominal
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    suspend fun addWallet(name: String, type: String, initialBalance: Long): Long =
        repo.addWallet(name, type, initialBalance)

    suspend fun updateWallet(wallet: Wallet) = repo.updateWallet(wallet)

    suspend fun deleteWallet(wallet: Wallet) = repo.deleteWallet(wallet)

    suspend fun setArchived(id: Long, archived: Boolean) = repo.setWalletArchived(id, archived)

    suspend fun addTransfer(
        fromWalletId: Long,
        toWalletId: Long,
        amount: Long,
        date: LocalDate,
        note: String
    ): Long = repo.addTransfer(fromWalletId, toWalletId, amount, date.toString(), note)

    suspend fun deleteTransfer(transfer: Transfer) = repo.deleteTransfer(transfer)
}
