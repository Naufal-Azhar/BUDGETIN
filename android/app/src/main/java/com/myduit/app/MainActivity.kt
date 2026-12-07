package com.myduit.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.myduit.app.ui.MyduitTheme
import com.myduit.app.ui.components.AppLockScreen
import com.myduit.app.ui.components.biometricStatus
import com.myduit.app.ui.components.promptBiometric
import com.myduit.app.ui.nav.MyduitNavHost
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    private val lockVm: LockViewModel by viewModels {
        LockViewModel.Factory((application as MyduitApp).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as MyduitApp).container
        val lockStatic = this
        setContent {
            MyduitTheme(container) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val lockEnabled by lockVm.lockEnabled.collectAsStateWithLifecycle()
                    val locked by lockVm.locked.collectAsStateWithLifecycle()
                    val error by lockVm.error.collectAsStateWithLifecycle()
                    val biometricOn by lockVm.biometricEnabled.collectAsStateWithLifecycle()
                    val screenProtect by container.settings.screenshotProtection
                        .collectAsStateWithLifecycle(initialValue = true)
                    LaunchedEffect(screenProtect) {
                        container.applyScreenshotProtection(screenProtect, lockStatic)
                    }
                    if (lockEnabled && locked) {
                        Box(Modifier.fillMaxSize().padding(24.dp)) {
                            AppLockScreen(
                                title = "Myduit terkunci",
                                subtitle = "Masukkan PIN untuk melanjutkan",
                                error = error,
                                biometricAvailable = biometricOn &&
                                    biometricStatus(this@MainActivity) == BiometricManager.BIOMETRIC_SUCCESS,
                                onPin = { lockVm.unlock(it) },
                                onBiometric = {
                                    promptBiometric(
                                        this@MainActivity,
                                        onSuccess = { lockVm.unlockedByBiometric() },
                                        onError = { lockVm.reportBiometricError(it) }
                                    )
                                }
                            )
                        }
                    } else {
                        MyduitNavHost(container = container)
                    }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        if (!isChangingConfigurations) lockVm.onBackground()
    }

    override fun onResume() {
        super.onResume()
        lockVm.onForeground()
    }
}

/** Memegang status kunci selama proses hidup; tidak bergantung pada state Composable. */
class LockViewModel(private val container: AppContainer) : ViewModel() {
    val lockEnabled: StateFlow<Boolean> = container.appLock.enabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val biometricEnabled: StateFlow<Boolean> = container.appLock.biometricEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _locked = MutableStateFlow(false)
    val locked: StateFlow<Boolean> = _locked.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var leftAt = 0L

    init {
        viewModelScope.launch {
            if (container.appLock.enabled.first()) _locked.value = true
        }
    }

    fun unlock(pin: String) {
        viewModelScope.launch {
            if (container.appLock.verify(pin)) {
                _error.value = null
                _locked.value = false
            } else {
                _error.value = "PIN salah atau sedang ditunda. Coba lagi."
            }
        }
    }

    fun unlockedByBiometric() {
        _error.value = null
        _locked.value = false
    }

    fun reportBiometricError(message: String) {
        _error.value = message
    }

    fun onBackground() {
        if (!lockEnabled.value) return
        leftAt = System.currentTimeMillis()
        viewModelScope.launch {
            // Timeout 0 berarti langsung terkunci; selain itu dicek saat kembali.
            if (container.settings.lockTimeoutSeconds.first() == 0) _locked.value = true
        }
    }

    fun onForeground() {
        if (!lockEnabled.value || _locked.value || leftAt == 0L) return
        val elapsed = (System.currentTimeMillis() - leftAt) / 1000
        viewModelScope.launch {
            if (elapsed >= container.settings.lockTimeoutSeconds.first()) _locked.value = true
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = LockViewModel(container) as T
    }
}
