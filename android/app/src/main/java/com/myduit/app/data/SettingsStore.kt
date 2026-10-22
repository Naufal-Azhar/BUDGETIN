package com.myduit.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "myduit_prefs")

class SettingsStore(private val ctx: Context) {
    private val keyHide = booleanPreferencesKey("dk_hide")

    val hideNominal: Flow<Boolean> = ctx.dataStore.data.map { it[keyHide] ?: false }

    suspend fun setHideNominal(v: Boolean) {
        ctx.dataStore.edit { it[keyHide] = v }
    }
}
