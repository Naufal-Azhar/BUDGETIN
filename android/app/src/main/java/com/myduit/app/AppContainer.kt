package com.myduit.app

import android.content.Context
import com.myduit.app.data.MyduitDatabase
import com.myduit.app.data.MyduitRepository
import com.myduit.app.data.SettingsStore
import com.myduit.app.data.AppLockStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth

/**
 * Single DI container. Holds process-wide singletons and the persisted theme state.
 */
class AppContainer(private val ctx: Context) {
    val appContext: Context get() = ctx.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _period = MutableStateFlow(YearMonth.now())
    val period: StateFlow<YearMonth> = _period.asStateFlow()

    fun setPeriod(value: YearMonth) {
        if (value <= YearMonth.now()) _period.value = value
    }

    fun previousMonth() {
        _period.value = _period.value.minusMonths(1)
    }

    fun nextMonth() {
        val next = _period.value.plusMonths(1)
        if (next <= YearMonth.now()) _period.value = next
    }

    @Volatile private var _db: MyduitDatabase? = null
    val database: MyduitDatabase
        get() = _db ?: synchronized(this) {
            _db ?: MyduitDatabase.get(ctx).also { _db = it }
        }

    val settings: SettingsStore by lazy { SettingsStore(ctx) }
    val appLock: AppLockStore by lazy { AppLockStore(ctx) }

    fun applyScreenshotProtection(enabled: Boolean, activity: android.app.Activity) {
        if (enabled) activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        else activity.window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
    }

    val dark: StateFlow<Boolean> = settings.darkTheme
        .stateIn(scope, SharingStarted.Eagerly, true)

    fun toggleDark() {
        scope.launch { settings.setDarkTheme(!dark.value) }
    }

    fun setDark(value: Boolean) {
        scope.launch { settings.setDarkTheme(value) }
    }

    @Volatile private var _repo: MyduitRepository? = null
    val repository: MyduitRepository
        get() = _repo ?: synchronized(this) {
            _repo ?: MyduitRepository(database, ctx).also { _repo = it }
        }
}
