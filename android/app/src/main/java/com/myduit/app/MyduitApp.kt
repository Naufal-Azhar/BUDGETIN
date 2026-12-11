package com.myduit.app

import android.app.Application
import com.myduit.app.data.DebtReminderScheduler
import com.myduit.app.data.PhotoStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

class MyduitApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        DebtReminderScheduler.schedule(this)
        // Snapshot the abandoned files before any activity can start a new operation.
        val stale = cacheDir.listFiles().orEmpty().filter {
            it.name.startsWith("myduit_enc_") || it.name.startsWith("myduit_dec_") ||
                it.name.startsWith("backup_export_") || it.name.startsWith("backup_preview_") ||
                it.name.startsWith("sealed_photo_")
        } + filesDir.listFiles().orEmpty().filter { it.name.startsWith("backup_restore_") }
        val expiredCaptures = File(cacheDir, "camera").listFiles().orEmpty().filter {
            it.isFile && it.name.startsWith("capture_") &&
                it.lastModified() < System.currentTimeMillis() - 86_400_000L
        }
        // Transaksi berulang yang sudah jatuh tempo dicatat sekali saat aplikasi dibuka.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            stale.forEach { it.deleteRecursively() }
            expiredCaptures.forEach { it.delete() }
            runCatching { container.repository.runDueRecurring() }
            PhotoStore.migrateLegacy(this@MyduitApp)
        }
    }
}
