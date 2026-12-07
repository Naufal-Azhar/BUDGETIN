package com.myduit.app

import android.app.Application
import com.myduit.app.data.DebtReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MyduitApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        DebtReminderScheduler.schedule(this)
        // Transaksi berulang yang sudah jatuh tempo dicatat sekali saat aplikasi dibuka.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching { container.repository.runDueRecurring() }
        }
    }
}
