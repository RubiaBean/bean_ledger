package com.fengdoudou.zdm.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class PromoEvent(val name: String, val date: LocalDate)

object PromoCalendar {
    fun next(today: LocalDate = LocalDate.now()): PromoEvent? {
        val year = today.year
        val dates = listOf(
            PromoEvent("年货节", LocalDate.of(year, 1, 18)),
            PromoEvent("38大促", LocalDate.of(year, 3, 8)),
            PromoEvent("618", LocalDate.of(year, 6, 18)),
            PromoEvent("双11", LocalDate.of(year, 11, 11)),
            PromoEvent("双12", LocalDate.of(year, 12, 12)),
            PromoEvent("年货节", LocalDate.of(year + 1, 1, 18)),
        )
        return dates.filter { !it.date.isBefore(today) }.minByOrNull { it.date }
    }

    fun daysUntil(today: LocalDate = LocalDate.now()): Int? {
        val event = next(today) ?: return null
        return ChronoUnit.DAYS.between(today, event.date).toInt()
    }

    fun banner(today: LocalDate = LocalDate.now()): String? {
        val event = next(today) ?: return null
        val days = ChronoUnit.DAYS.between(today, event.date).toInt()
        return when {
            days == 0 -> "今天是${event.name}"
            days in 1..30 -> "距${event.name}还有 $days 天"
            else -> null
        }
    }

    fun isBigSale(day: LocalDate): Boolean {
        val key = day.monthValue * 100 + day.dayOfMonth
        return key in 601..618 || key in 1101..1111 || key == 1212 || key == 308 || key in 110..125
    }
}
