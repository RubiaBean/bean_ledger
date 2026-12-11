package com.fengdoudou.ledger

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.fengdoudou.ledger.reminder.ReminderNotifier
import com.fengdoudou.ledger.ui.LedgerApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var openAdd by mutableStateOf(false)
    private var openAiRecord by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        if (savedInstanceState == null) {
            consumeLaunchExtras(intent)
        }
        val repository = (application as LedgerApplication).repository
        setContent {
            LedgerApp(
                repository = repository,
                openAdd = openAdd,
                onAddOpened = { openAdd = false },
                openAiRecord = openAiRecord,
                onAiRecordOpened = { openAiRecord = false },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeLaunchExtras(intent)
    }

    override fun onResume() {
        super.onResume()
        val repository = (application as LedgerApplication).repository
        lifecycleScope.launch(Dispatchers.IO) {
            repository.generateDueRecurring()
        }
    }

    private fun consumeLaunchExtras(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(ReminderNotifier.EXTRA_OPEN_ADD, false)) {
            openAdd = true
            intent.removeExtra(ReminderNotifier.EXTRA_OPEN_ADD)
            setIntent(intent)
        }
        if (intent.getBooleanExtra(EXTRA_OPEN_AI_RECORD, false)) {
            openAiRecord = true
            intent.removeExtra(EXTRA_OPEN_AI_RECORD)
            setIntent(intent)
        }
    }

    companion object {
        const val EXTRA_OPEN_AI_RECORD = "open_ai_record"
    }
}
