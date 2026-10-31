package com.myduit.app

import android.content.Context
import com.myduit.app.data.MyduitDatabase
import com.myduit.app.data.MyduitRepository
import com.myduit.app.data.SettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Single DI container. Holds singletons for the whole app process.
 *
 * shortcut: bukan full DI framework. Reset dipakai setelah backup/import
 * mengganti file money.db di disk; panggil dari Activity setelah operasi.
 */
class AppContainer(private val ctx: Context) {
    @Volatile private var _db: MyduitDatabase? = null
    val database: MyduitDatabase
        get() = _db ?: synchronized(this) {
            _db ?: MyduitDatabase.get(ctx).also { _db = it }
        }

    val settings: SettingsStore by lazy { SettingsStore(ctx) }

    // Mode layar: 0 = terang (default), 1 = hitam. Dibaca Theme + NavHost.
    private val _dark = MutableStateFlow(false)
    val dark: StateFlow<Boolean> = _dark.asStateFlow()
    fun toggleDark() { _dark.value = !_dark.value }

    @Volatile private var _repo: MyduitRepository? = null
    val repository: MyduitRepository
        get() = _repo ?: synchronized(this) {
            _repo ?: MyduitRepository(database, ctx).also { _repo = it }
        }

    /** Drop cached DB + repository. Next access rebuilds from on-disk money.db. */
    fun reset() {
        synchronized(this) {
            MyduitDatabase.reset(ctx)
            _db = null
            _repo = null
        }
    }
}
