package com.myduit.app

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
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
        container.applyScreenshotProtection(true, this)
        setContent {
            MyduitTheme(container) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val lockState by lockVm.state.collectAsStateWithLifecycle()
                    val error by lockVm.error.collectAsStateWithLifecycle()
                    val biometricOn by lockVm.biometricEnabled.collectAsStateWithLifecycle()
                    val screenProtect by container.settings.screenshotProtection
                        .collectAsStateWithLifecycle(initialValue = true)
                    LaunchedEffect(screenProtect) {
                        container.applyScreenshotProtection(screenProtect, this@MainActivity)
                    }
                    if (lockState == LockState.LOCKED) {
                        Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(24.dp)) {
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
                    } else if (lockState != LockState.LOADING) {
                        MyduitNavHost(container = container)
                    }
                }
            }
        }
    }

    override fun onStop() {
        if (!isChangingConfigurations) lockVm.onBackground()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        lockVm.onForeground()
    }
}

/** Memegang status kunci selama proses hidup; tidak bergantung pada state Composable. */
internal enum class LockState { LOADING, DISABLED, LOCKED, UNLOCKED }

class LockViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(LockState.LOADING)
    internal val state = _state.asStateFlow()
    val biometricEnabled: StateFlow<Boolean> = container.appLock.biometricEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var leftAt = 0L
    private var timeoutSeconds = 0

    init {
        viewModelScope.launch {
            container.appLock.enabled.collect { enabled ->
                _state.value = when {
                    !enabled -> LockState.DISABLED
                    _state.value == LockState.LOADING -> LockState.LOCKED
                    _state.value == LockState.DISABLED -> LockState.UNLOCKED
                    else -> _state.value
                }
            }
        }
        viewModelScope.launch {
            container.settings.lockTimeoutSeconds.collect { timeoutSeconds = it }
        }
    }

    fun unlock(pin: String) {
        viewModelScope.launch {
            if (container.appLock.verify(pin)) {
                _error.value = null
                if (_state.value == LockState.LOCKED) _state.value = LockState.UNLOCKED
            } else {
                _error.value = "PIN salah atau sedang ditunda. Coba lagi."
            }
        }
    }

    fun unlockedByBiometric() {
        _error.value = null
        if (_state.value == LockState.LOCKED) _state.value = LockState.UNLOCKED
    }

    fun reportBiometricError(message: String) {
        _error.value = message
    }

    fun onBackground() {
        if (_state.value != LockState.UNLOCKED) return
        leftAt = SystemClock.elapsedRealtime()
        if (timeoutSeconds == 0) _state.value = LockState.LOCKED
    }

    fun onForeground() {
        if (leftAt == 0L) return
        val elapsed = SystemClock.elapsedRealtime() - leftAt
        leftAt = 0
        if (_state.value == LockState.UNLOCKED && elapsed >= timeoutSeconds * 1000L) {
            _state.value = LockState.LOCKED
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = LockViewModel(container) as T
    }
}
