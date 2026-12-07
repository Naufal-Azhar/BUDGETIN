package com.myduit.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.myduit.app.core.calculator.CalculatorHistoryEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "myduit_prefs")

class SettingsStore(private val ctx: Context) {
    private val keyHide = booleanPreferencesKey("dk_hide")
    private val keyDark = booleanPreferencesKey("dark_theme")
    private val keyDashboardOrder = stringPreferencesKey("dashboard_order")
    private val keyDashboardHidden = stringPreferencesKey("dashboard_hidden")
    private val keyCalculatorHistory = stringPreferencesKey("calculator_history")
    private val keyDebtReminders = booleanPreferencesKey("debt_reminders")
    private val keyThemeMode = stringPreferencesKey("theme_mode")
    private val keyElderly = booleanPreferencesKey("elderly_mode")
    private val keyLockTimeout = intPreferencesKey("lock_timeout_seconds")
    private val keyScreenshotProtection = booleanPreferencesKey("screenshot_protection")

    val hideNominal: Flow<Boolean> = ctx.dataStore.data.map { it[keyHide] ?: false }

    /** Default true: the premium finance look is dark-first. */
    val darkTheme: Flow<Boolean> = ctx.dataStore.data.map { it[keyDark] ?: true }

    /** True hanya bila pengguna pernah menyimpan pilihan tema gelap/terang lama. */
    val hasLegacyThemeChoice: Flow<Boolean> = ctx.dataStore.data.map { it.contains(keyDark) }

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

    /** Riwayat kalkulator lokal; tidak memuat data transaksi atau identitas. */
    val calculatorHistory: Flow<List<CalculatorHistoryEntry>> = ctx.dataStore.data.map { prefs ->
        prefs[keyCalculatorHistory].orEmpty().lineSequence().mapNotNull { line ->
            val tab = line.indexOf('\t')
            if (tab <= 0) return@mapNotNull null
            val result = line.substring(tab + 1).toLongOrNull() ?: return@mapNotNull null
            CalculatorHistoryEntry(line.substring(0, tab), result)
        }.take(20).toList()
    }

    suspend fun addCalculatorHistory(expression: String, result: Long) {
        val clean = expression.replace('\t', ' ').replace('\n', ' ').trim().take(200)
        if (clean.isEmpty()) return
        ctx.dataStore.edit { prefs ->
            val existing = prefs[keyCalculatorHistory].orEmpty().lineSequence().mapNotNull { line ->
                val tab = line.indexOf('\t')
                if (tab <= 0) return@mapNotNull null
                val value = line.substring(tab + 1).toLongOrNull() ?: return@mapNotNull null
                CalculatorHistoryEntry(line.substring(0, tab), value)
            }
            val updated = (listOf(CalculatorHistoryEntry(clean, result)) + existing)
                .distinctBy { it.expression to it.result }
                .take(20)
            prefs[keyCalculatorHistory] = updated.joinToString("\n") { "${it.expression}\t${it.result}" }
        }
    }

    suspend fun clearCalculatorHistory() {
        ctx.dataStore.edit { it.remove(keyCalculatorHistory) }
    }

    /** Pengingat jatuh tempo memakai notifikasi lokal; default aktif. */
    val debtReminders: Flow<Boolean> = ctx.dataStore.data.map { it[keyDebtReminders] ?: true }

    suspend fun setDebtReminders(enabled: Boolean) {
        ctx.dataStore.edit { it[keyDebtReminders] = enabled }
    }

    /** null = pengguna lama tanpa pilihan; default baru ditangani oleh tema. */
    val themeMode: Flow<String?> = ctx.dataStore.data.map { it[keyThemeMode] }
    val elderMode: Flow<Boolean> = ctx.dataStore.data.map { it[keyElderly] ?: false }

    suspend fun setThemeMode(mode: String) {
        ctx.dataStore.edit { it[keyThemeMode] = mode }
    }

    suspend fun setElderMode(enabled: Boolean) {
        ctx.dataStore.edit { it[keyElderly] = enabled }
    }

    /** 0 = langsung; nilai lain dalam detik setelah aplikasi ke background. */
    val lockTimeoutSeconds: Flow<Int> = ctx.dataStore.data.map { it[keyLockTimeout] ?: 0 }

    suspend fun setLockTimeout(seconds: Int) {
        ctx.dataStore.edit { it[keyLockTimeout] = seconds.coerceIn(0, 3600) }
    }

    /** Default aktif: cegah screenshot/recent apps menampilkan isi. */
    val screenshotProtection: Flow<Boolean> = ctx.dataStore.data.map { it[keyScreenshotProtection] ?: true }

    suspend fun setScreenshotProtection(enabled: Boolean) {
        ctx.dataStore.edit { it[keyScreenshotProtection] = enabled }
    }
}
