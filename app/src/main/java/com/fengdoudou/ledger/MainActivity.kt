package com.fengdoudou.ledger

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.fengdoudou.ledger.reminder.ReminderNotifier
import com.fengdoudou.ledger.ui.LedgerApp

class MainActivity : ComponentActivity() {
    private var openAdd by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        openAdd = intent.getBooleanExtra(ReminderNotifier.EXTRA_OPEN_ADD, false)
        val repository = (application as LedgerApplication).repository
        setContent {
            LedgerApp(
                repository = repository,
                openAdd = openAdd,
                onAddOpened = { openAdd = false },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(ReminderNotifier.EXTRA_OPEN_ADD, false)) {
            openAdd = true
        }
    }
}
