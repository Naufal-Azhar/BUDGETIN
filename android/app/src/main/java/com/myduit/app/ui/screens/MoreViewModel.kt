package com.myduit.app.ui.screens

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myduit.app.AppContainer
import com.myduit.app.data.Category
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MoreViewModel(private val container: AppContainer) : ViewModel() {
    private val repo get() = container.repository
    private val settings get() = container.settings

    val categories: StateFlow<List<Category>> =
        repo.observeCategories().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hideNominal: StateFlow<Boolean> =
        settings.hideNominal.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    suspend fun addCategory(name: String, type: String) = repo.addCategory(name, type)
    suspend fun deleteCategory(c: Category) = repo.deleteCategory(c)
    suspend fun setHideNominal(v: Boolean) = settings.setHideNominal(v)

    suspend fun exportBackup(target: Uri) = repo.exportBackup(target)
    suspend fun restoreBackup(zip: Uri) = repo.restoreBackup(zip)
    suspend fun importLegacy(zip: Uri) = repo.importLegacy(zip)
}
