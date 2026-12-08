package com.fengdoudou.zdm.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.fengdoudou.zdm.ZdmStartup
import com.fengdoudou.zdm.data.ZdmPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext
        val prefs = ZdmPrefs(app)
        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                if (prefs.reminderEnabled()) {
                    ReminderScheduler.schedule(app, prefs.reminderHour(), prefs.reminderMinute())
                }
            }
            ReminderScheduler.ACTION -> {
                if (!prefs.reminderEnabled()) return
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val repo = ZdmStartup.repository
                        val summary = repo?.watchSummary()
                        if (summary != null) {
                            val expiring = repo.expiringCouponTitles()
                            val protects = repo.protectClaimNames()
                            ReminderNotifier.showDaily(app, summary, expiring, protects)
                        }
                        ReminderScheduler.schedule(app, prefs.reminderHour(), prefs.reminderMinute())
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }
}
