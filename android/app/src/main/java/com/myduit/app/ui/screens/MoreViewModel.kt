package com.myduit.app.ui.screens

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myduit.app.AppContainer
import com.myduit.app.backup.BackupPreview
import com.myduit.app.data.Category
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BackupUiState(
    val exporting: Boolean = false,
    val inspecting: Boolean = false,
    val preview: BackupPreview? = null,
    val pendingUri: Uri? = null,
    val restoring: Boolean = false,
    val message: String? = null,
    val error: String? = null
)

class MoreViewModel(private val container: AppContainer) : ViewModel() {
    private val repo get() = container.repository
    private val settings get() = container.settings

    val categories: StateFlow<List<Category>> =
        repo.observeCategories()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hideNominal: StateFlow<Boolean> =
        settings.hideNominal
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _backup = MutableStateFlow(BackupUiState())
    val backup: StateFlow<BackupUiState> = _backup.asStateFlow()

    suspend fun addCategory(name: String, type: String) = repo.addCategory(name, type)
    suspend fun deleteCategory(c: Category) = repo.deleteCategory(c)
    suspend fun setHideNominal(value: Boolean) = settings.setHideNominal(value)
    suspend fun clearReceiptCorrections() = repo.clearReceiptCorrections()

    suspend fun exportCsv(target: Uri) = repo.exportCsv(target)

    fun exportBackup(target: Uri) {
        viewModelScope.launch {
            _backup.update { it.copy(exporting = true, message = null, error = null) }
            runCatching { repo.exportBackup(target) }
                .onSuccess {
                    _backup.update {
                        it.copy(exporting = false, message = "Backup berhasil dibuat")
                    }
                }
                .onFailure { e ->
                    _backup.update {
                        it.copy(
                            exporting = false,
                            error = e.message ?: "Gagal membuat backup"
                        )
                    }
                }
        }
    }

    fun inspectBackup(zip: Uri) {
        viewModelScope.launch {
            _backup.update {
                it.copy(inspecting = true, preview = null, pendingUri = null, message = null, error = null)
            }
            runCatching { repo.inspectBackup(zip) }
                .onSuccess { preview ->
                    _backup.update {
                        it.copy(inspecting = false, preview = preview, pendingUri = zip)
                    }
                }
                .onFailure { e ->
                    _backup.update {
                        it.copy(
                            inspecting = false,
                            error = e.message ?: "Gagal membaca file backup"
                        )
                    }
                }
        }
    }

    fun restorePending() {
        val state = _backup.value
        val uri = state.pendingUri ?: return
        val preview = state.preview
        viewModelScope.launch {
            _backup.update { it.copy(restoring = true, error = null, message = null) }
            runCatching { repo.restoreBackup(uri) }
                .onSuccess {
                    _backup.update {
                        it.copy(
                            restoring = false,
                            preview = null,
                            pendingUri = null,
                            message = buildString {
                                append("Restore selesai")
                                if (preview != null) {
                                    append(": ${preview.transactions} transaksi, ")
                                    append("${preview.goals} target, ${preview.photoCount} foto")
                                }
                            }
                        )
                    }
                }
                .onFailure { e ->
                    _backup.update {
                        it.copy(
                            restoring = false,
                            error = e.message ?: "Restore gagal"
                        )
                    }
                }
        }
    }

    fun dismissPreview() {
        if (_backup.value.restoring) return
        _backup.update { it.copy(preview = null, pendingUri = null) }
    }

    fun clearFeedback() {
        _backup.update { it.copy(message = null, error = null) }
    }
}
