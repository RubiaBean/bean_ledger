package com.fengdoudou.ledger.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.fengdoudou.ledger.LedgerApplication
import com.fengdoudou.ledger.data.LedgerPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext
        val prefs = LedgerPrefs(app)
        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_LOCKED_BOOT_COMPLETED -> {
                if (prefs.reminderEnabled()) {
                    ReminderScheduler.schedule(app, prefs.reminderHour(), prefs.reminderMinute())
                }
            }
            ReminderScheduler.ACTION -> {
                if (!prefs.reminderEnabled()) return
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val recorded = runCatching {
                            (app as? LedgerApplication)?.repository?.hasRecordOn(LocalDate.now())
                        }.getOrNull() == true
                        if (!recorded) {
                            ReminderNotifier.show(app)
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
