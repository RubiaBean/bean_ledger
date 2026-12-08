package com.fengdoudou.ledger.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalTime
import java.util.UUID

data class TimeCategoryRule(
    val id: String = UUID.randomUUID().toString(),
    val startMinutes: Int,
    val endMinutes: Int,
    val categoryId: Long = 0L,
    val categoryName: String,
) {
    fun contains(time: LocalTime): Boolean {
        val now = time.hour * 60 + time.minute
        return if (startMinutes <= endMinutes) {
            now in startMinutes..endMinutes
        } else {
            now >= startMinutes || now <= endMinutes
        }
    }

    fun resolve(categories: List<CategoryEntity>): CategoryEntity? {
        if (categoryId > 0) {
            categories.firstOrNull { it.id == categoryId }?.let { return it }
        }
        val names = aliases(categoryName)
        return categories.firstOrNull { it.name in names }
    }

    fun label(): String = "${formatMinutes(startMinutes)}～${formatMinutes(endMinutes)}"

    companion object {
        fun defaults(): List<TimeCategoryRule> = listOf(
            TimeCategoryRule(id = "morning", startMinutes = 7 * 60, endMinutes = 9 * 60, categoryName = "咖啡"),
            TimeCategoryRule(id = "noon", startMinutes = 10 * 60, endMinutes = 13 * 60, categoryName = "餐饮"),
            TimeCategoryRule(id = "evening", startMinutes = 18 * 60, endMinutes = 22 * 60, categoryName = "日常"),
        )

        fun formatMinutes(minutes: Int): String {
            val clamped = minutes.coerceIn(0, 23 * 60 + 59)
            return "%02d:%02d".format(clamped / 60, clamped % 60)
        }

        fun aliases(name: String): Set<String> = when (name) {
            "日常", "日用" -> setOf("日常", "日用")
            else -> setOf(name)
        }

        fun toJson(rules: List<TimeCategoryRule>): String {
            val array = JSONArray()
            rules.forEach { rule ->
                array.put(
                    JSONObject()
                        .put("id", rule.id)
                        .put("start", rule.startMinutes)
                        .put("end", rule.endMinutes)
                        .put("categoryId", rule.categoryId)
                        .put("name", rule.categoryName),
                )
            }
            return array.toString()
        }

        fun fromJson(raw: String): List<TimeCategoryRule>? {
            if (raw.isBlank()) return null
            return runCatching {
                val array = JSONArray(raw)
                (0 until array.length()).map { i ->
                    val obj = array.getJSONObject(i)
                    TimeCategoryRule(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        startMinutes = obj.getInt("start"),
                        endMinutes = obj.getInt("end"),
                        categoryId = obj.optLong("categoryId"),
                        categoryName = obj.optString("name"),
                    )
                }
            }.getOrNull()
        }
    }
}
