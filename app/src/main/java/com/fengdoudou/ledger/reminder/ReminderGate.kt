package com.fengdoudou.ledger.reminder

import android.app.AlarmManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

data class ReminderPermissionStatus(
    val missingNotification: Boolean,
    val missingExactAlarm: Boolean,
    val showXiaomiBackgroundTip: Boolean,
)

object ReminderGate {
    fun status(context: Context): ReminderPermissionStatus {
        val missingNotification = Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        val missingExactAlarm = Build.VERSION.SDK_INT >= 31 &&
            !context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
        val batteryUnrestricted = context.getSystemService(PowerManager::class.java)
            ?.isIgnoringBatteryOptimizations(context.packageName) == true
        val showXiaomiBackgroundTip = isXiaomi() && !batteryUnrestricted
        return ReminderPermissionStatus(
            missingNotification = missingNotification,
            missingExactAlarm = missingExactAlarm,
            showXiaomiBackgroundTip = showXiaomiBackgroundTip,
        )
    }

    fun isXiaomi(): Boolean {
        val maker = Build.MANUFACTURER.orEmpty().lowercase()
        val brand = Build.BRAND.orEmpty().lowercase()
        return maker == "xiaomi" || brand in setOf("xiaomi", "redmi", "poco")
    }

    fun openNotificationSettings(context: Context): Boolean {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        }
        return startSafely(context, intent) || openAppSettings(context)
    }

    fun openExactAlarmSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 31) return false
        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        return startSafely(context, intent) || openAppSettings(context)
    }

    fun openXiaomiBackgroundSettings(context: Context): Boolean {
        val candidates = listOf(
            Intent().setComponent(
                ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity",
                ),
            ),
            Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                putExtra("extra_pkgname", context.packageName)
            },
        )
        for (candidate in candidates) {
            if (startSafely(context, candidate)) return true
        }
        return openAppSettings(context)
    }

    fun openAppSettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        return startSafely(context, intent)
    }

    private fun startSafely(context: Context, intent: Intent): Boolean {
        if (context !is android.app.Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val resolved = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            ?: return false
        if (!resolved.activityInfo.exported) return false
        return runCatching { context.startActivity(intent) }.isSuccess
    }
}