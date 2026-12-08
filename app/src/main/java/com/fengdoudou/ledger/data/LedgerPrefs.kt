package com.fengdoudou.ledger.data

import android.content.Context

class LedgerPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("ledger_prefs", Context.MODE_PRIVATE)

    fun monthlyBudgetCents(): Long = prefs.getLong(KEY_BUDGET, 0L)

    fun setMonthlyBudgetCents(cents: Long) {
        prefs.edit().putLong(KEY_BUDGET, cents.coerceAtLeast(0L)).apply()
    }

    fun timeRulesEnabled(): Boolean = prefs.getBoolean(KEY_TIME_RULES_ON, true)

    fun setTimeRulesEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_TIME_RULES_ON, enabled).apply()
    }

    fun timeCategoryRules(): List<TimeCategoryRule> {
        val raw = prefs.getString(KEY_TIME_RULES, null) ?: return TimeCategoryRule.defaults()
        return TimeCategoryRule.fromJson(raw) ?: TimeCategoryRule.defaults()
    }

    fun setTimeCategoryRules(rules: List<TimeCategoryRule>) {
        prefs.edit().putString(KEY_TIME_RULES, TimeCategoryRule.toJson(rules)).apply()
    }

    fun ledgerSkin(): LedgerSkin {
        val raw = prefs.getString(KEY_SKIN, LedgerSkin.MINT.name) ?: LedgerSkin.MINT.name
        return runCatching { LedgerSkin.valueOf(raw) }.getOrDefault(LedgerSkin.MINT)
    }

    fun setLedgerSkin(skin: LedgerSkin) {
        prefs.edit().putString(KEY_SKIN, skin.name).apply()
    }

    fun appearanceMode(): AppearanceMode {
        val raw = prefs.getString(KEY_APPEARANCE, AppearanceMode.FOLLOW_SYSTEM.name)
            ?: AppearanceMode.FOLLOW_SYSTEM.name
        return runCatching { AppearanceMode.valueOf(raw) }.getOrDefault(AppearanceMode.FOLLOW_SYSTEM)
    }

    fun setAppearanceMode(mode: AppearanceMode) {
        prefs.edit().putString(KEY_APPEARANCE, mode.name).apply()
    }

    fun lastAccountId(): Long = prefs.getLong(KEY_LAST_ACCOUNT, 0L)

    fun setLastAccountId(id: Long) {
        prefs.edit().putLong(KEY_LAST_ACCOUNT, id).apply()
    }

    fun reminderEnabled(): Boolean = prefs.getBoolean(KEY_REMINDER_ON, false)

    fun setReminderEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_REMINDER_ON, enabled).apply()
    }

    fun reminderHour(): Int = prefs.getInt(KEY_REMINDER_HOUR, 21)

    fun reminderMinute(): Int = prefs.getInt(KEY_REMINDER_MINUTE, 0)

    fun setReminderTime(hour: Int, minute: Int) {
        prefs.edit()
            .putInt(KEY_REMINDER_HOUR, hour.coerceIn(0, 23))
            .putInt(KEY_REMINDER_MINUTE, minute.coerceIn(0, 59))
            .apply()
    }

    fun hideAmounts(): Boolean = prefs.getBoolean(KEY_HIDE_AMOUNTS, false)

    fun setHideAmounts(hide: Boolean) {
        prefs.edit().putBoolean(KEY_HIDE_AMOUNTS, hide).apply()
    }

    fun categoryBudgets(): Map<Long, Long> {
        val raw = prefs.getString(KEY_CATEGORY_BUDGETS, null) ?: return emptyMap()
        return runCatching {
            val obj = org.json.JSONObject(raw)
            buildMap {
                obj.keys().forEach { key ->
                    val id = key.toLongOrNull() ?: return@forEach
                    val cents = obj.optLong(key, 0L)
                    if (cents > 0) put(id, cents)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun setCategoryBudget(categoryId: Long, cents: Long) {
        val next = categoryBudgets().toMutableMap()
        if (cents <= 0) next.remove(categoryId) else next[categoryId] = cents
        val obj = org.json.JSONObject()
        next.forEach { (id, value) -> obj.put(id.toString(), value) }
        prefs.edit().putString(KEY_CATEGORY_BUDGETS, obj.toString()).apply()
    }

    fun geminiApiKey(): String = prefs.getString(KEY_GEMINI_API_KEY, "") ?: ""

    fun setGeminiApiKey(key: String) {
        prefs.edit().putString(KEY_GEMINI_API_KEY, key.trim()).apply()
    }

    fun geminiEndpoint(): String = prefs.getString(KEY_GEMINI_ENDPOINT, "") ?: ""

    fun setGeminiEndpoint(endpoint: String) {
        prefs.edit().putString(KEY_GEMINI_ENDPOINT, endpoint.trim()).apply()
    }

    fun aiPersonality(): com.fengdoudou.ledger.ai.AiPersonality {
        val raw = prefs.getString(KEY_AI_PERSONALITY, com.fengdoudou.ledger.ai.AiPersonality.HEALING.name)
        return com.fengdoudou.ledger.ai.AiPersonality.fromName(raw)
    }

    fun setAiPersonality(personality: com.fengdoudou.ledger.ai.AiPersonality) {
        prefs.edit().putString(KEY_AI_PERSONALITY, personality.name).apply()
    }

    fun geminiModel(): String = prefs.getString(KEY_GEMINI_MODEL, "gemini-3.6-flash") ?: "gemini-3.6-flash"

    fun setGeminiModel(model: String) {
        prefs.edit().putString(KEY_GEMINI_MODEL, model.trim()).apply()
    }

    private companion object {
        const val KEY_BUDGET = "monthly_budget_cents"
        const val KEY_TIME_RULES_ON = "time_category_rules_enabled"
        const val KEY_TIME_RULES = "time_category_rules"
        const val KEY_SKIN = "ledger_skin"
        const val KEY_APPEARANCE = "appearance_mode"
        const val KEY_LAST_ACCOUNT = "last_account_id"
        const val KEY_REMINDER_ON = "reminder_enabled"
        const val KEY_REMINDER_HOUR = "reminder_hour"
        const val KEY_REMINDER_MINUTE = "reminder_minute"
        const val KEY_HIDE_AMOUNTS = "hide_amounts"
        const val KEY_CATEGORY_BUDGETS = "category_budgets"
        const val KEY_GEMINI_API_KEY = "gemini_api_key"
        const val KEY_GEMINI_ENDPOINT = "gemini_endpoint"
        const val KEY_AI_PERSONALITY = "ai_personality"
        const val KEY_GEMINI_MODEL = "gemini_model"
    }
}
