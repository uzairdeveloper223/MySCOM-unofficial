package dev.uzair.myscom.alerts

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * The daily expiry check, and the boot hook that puts the alarm back after a
 * restart or an update.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            ReminderScheduler.sync(app)
            return
        }
        if (intent.action != ReminderScheduler.ACTION) return

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                BalanceAlerts.checkExpiry(app)
                ReminderScheduler.sync(app)
            } finally {
                pending.finish()
            }
        }
    }
}
