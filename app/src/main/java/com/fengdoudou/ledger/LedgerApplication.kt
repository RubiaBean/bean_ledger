package com.fengdoudou.ledger

import android.app.Application
import com.fengdoudou.ledger.data.AppDatabase
import com.fengdoudou.ledger.data.CategoryEntity
import com.fengdoudou.ledger.data.DefaultCategories
import com.fengdoudou.ledger.data.LedgerPrefs
import com.fengdoudou.ledger.data.LedgerRepository
import com.fengdoudou.ledger.data.RecordType
import com.fengdoudou.ledger.reminder.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class LedgerApplication : Application() {
    lateinit var repository: LedgerRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.get(this)
        val prefs = LedgerPrefs(this)
        repository = LedgerRepository(db, prefs)
        if (prefs.reminderEnabled()) {
            ReminderScheduler.schedule(this, prefs.reminderHour(), prefs.reminderMinute())
        }
        CoroutineScope(Dispatchers.IO).launch {
            val dao = db.categoryDao()
            if (dao.count() == 0) {
                dao.insertAll(DefaultCategories.all())
            }
            repository.ensureDefaultAccounts()
            repository.generateDueRecurring()
        }
    }
}
