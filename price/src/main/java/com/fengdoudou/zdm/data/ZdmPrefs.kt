package com.fengdoudou.zdm.data

import android.content.Context

class ZdmPrefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("zdm", Context.MODE_PRIVATE)

    fun seeded(): Boolean = sp.getBoolean("seeded", false)

    fun setSeeded() {
        sp.edit().putBoolean("seeded", true).apply()
    }

    fun reminderEnabled(): Boolean = sp.getBoolean("remind", false)

    fun reminderHour(): Int = sp.getInt("hour", 21)

    fun reminderMinute(): Int = sp.getInt("minute", 0)

    fun setReminder(enabled: Boolean, hour: Int, minute: Int) {
        sp.edit()
            .putBoolean("remind", enabled)
            .putInt("hour", hour)
            .putInt("minute", minute)
            .apply()
    }
}

data class ReminderSetting(val enabled: Boolean, val hour: Int, val minute: Int)
