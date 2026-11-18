package com.myduit.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "myduit_prefs")

class SettingsStore(private val ctx: Context) {
    private val keyHide = booleanPreferencesKey("dk_hide")
    private val keyDark = booleanPreferencesKey("dark_theme")
    private val keyDashboardOrder = stringPreferencesKey("dashboard_order")
    private val keyDashboardHidden = stringPreferencesKey("dashboard_hidden")

    val hideNominal: Flow<Boolean> = ctx.dataStore.data.map { it[keyHide] ?: false }

    /** Default true: the premium finance look is dark-first. */
    val darkTheme: Flow<Boolean> = ctx.dataStore.data.map { it[keyDark] ?: true }

    val dashboardOrder: Flow<List<String>> = ctx.dataStore.data.map { prefs ->
        val stored = prefs[keyDashboardOrder]
            ?.split(",")
            ?.filter { it in DashboardWidget.all }
            ?.distinct()
            .orEmpty()
        val base = stored.ifEmpty { DashboardWidget.defaultOrder }
        base + DashboardWidget.all.filter { it !in base }
    }

    val dashboardHidden: Flow<Set<String>> = ctx.dataStore.data.map { prefs ->
        prefs[keyDashboardHidden]
            ?.split(",")
            ?.filter { it in DashboardWidget.all }
            ?.toSet()
            .orEmpty()
    }

    suspend fun setHideNominal(v: Boolean) {
        ctx.dataStore.edit { it[keyHide] = v }
    }

    suspend fun setDarkTheme(v: Boolean) {
        ctx.dataStore.edit { it[keyDark] = v }
    }

    suspend fun setDashboardOrder(order: List<String>) {
        val normalized = order.filter { it in DashboardWidget.all }.distinct()
        ctx.dataStore.edit { prefs ->
            prefs[keyDashboardOrder] = normalized.joinToString(",")
        }
    }

    suspend fun setDashboardWidgetVisible(key: String, visible: Boolean) {
        ctx.dataStore.edit { prefs ->
            val current = prefs[keyDashboardHidden]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toMutableSet()
                ?: mutableSetOf()
            if (visible) current.remove(key) else current.add(key)
            prefs[keyDashboardHidden] = current.joinToString(",")
        }
    }

    suspend fun resetDashboard() {
        ctx.dataStore.edit { prefs ->
            prefs.remove(keyDashboardOrder)
            prefs.remove(keyDashboardHidden)
        }
    }
}
