package com.myduit.app.ui.screens

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myduit.app.AppContainer
import com.myduit.app.data.Goal
import com.myduit.app.data.GoalDeposit
import com.myduit.app.data.GoalWithProgress
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class GoalsViewModel(private val container: AppContainer) : ViewModel() {
    private val repo get() = container.repository

    val goals: StateFlow<List<GoalWithProgress>> =
        repo.observeGoals().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hideNominal: StateFlow<Boolean> =
        container.settings.hideNominal.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun deposits(id: Long): Flow<List<GoalDeposit>> = repo.observeDeposits(id)

    suspend fun save(
        id: Long, title: String, targetAmount: Long, period: String,
        deadline: String, photoPath: String?
    ): Long = repo.saveGoal(
        Goal(
            id = id, title = title, targetAmount = targetAmount,
            period = period, deadline = deadline, photo = photoPath
        )
    )

    suspend fun delete(g: Goal) = repo.deleteGoal(g)
    suspend fun markDone(id: Long) = repo.markGoalDone(id)
    suspend fun addDeposit(goalId: Long, amount: Long, date: String, note: String) =
        repo.addDeposit(GoalDeposit(goalId = goalId, amount = amount, date = date, note = note))
    suspend fun deleteDeposit(d: GoalDeposit) = repo.deleteDeposit(d)
    suspend fun savePhoto(uri: Uri): String = repo.savePhoto(uri)
}
