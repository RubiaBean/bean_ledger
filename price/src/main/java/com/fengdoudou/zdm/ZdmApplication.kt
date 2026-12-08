package com.fengdoudou.zdm

import android.app.Application
import com.fengdoudou.zdm.data.AppDatabase
import com.fengdoudou.zdm.data.ZdmPrefs
import com.fengdoudou.zdm.data.ZdmRepository
import com.fengdoudou.zdm.reminder.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object ZdmStartup {
    var repository: ZdmRepository? = null
        private set

    fun start(app: Application) {
        if (repository != null) return
        val prefs = ZdmPrefs(app)
        val repo = ZdmRepository(AppDatabase.get(app), prefs)
        repository = repo
        if (prefs.reminderEnabled()) {
            ReminderScheduler.schedule(app, prefs.reminderHour(), prefs.reminderMinute())
        }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            repo.seedIfNeeded()
        }
    }
}
