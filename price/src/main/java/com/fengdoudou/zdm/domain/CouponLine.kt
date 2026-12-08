package com.fengdoudou.zdm.domain

import com.fengdoudou.zdm.data.CouponEntity
import com.fengdoudou.zdm.data.CouponKind
import com.fengdoudou.zdm.util.toCentsOrNull
import com.fengdoudou.zdm.util.toEpochMillis
import com.fengdoudou.zdm.util.toLocalDate
import com.fengdoudou.zdm.util.toYuanLabel
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class ParsedCoupon(
    val kind: CouponKind,
    val thresholdCents: Long,
    val minusCents: Long,
    val expireAt: Long?,
    val title: String,
)

fun parseCouponLine(raw: String, today: LocalDate = LocalDate.now()): ParsedCoupon? {
    val text = raw.trim().replace(",", "").replace("，", "").replace(" ", "")
    if (text.isEmpty()) return null
    val kind = when {
        text.contains("国补") -> CouponKind.SUBSIDY
        text.contains("红包") || text.contains("津贴") -> CouponKind.PACKET
        text.contains("跨店") -> CouponKind.CROSS
        text.contains("品类") -> CouponKind.CATEGORY
        else -> CouponKind.SHOP
    }
    val fullMinus = Regex("""满(\d+(?:\.\d{1,2})?)(?:减|-)(\d+(?:\.\d{1,2})?)""").find(text)
    val (threshold, minus) = if (fullMinus != null) {
        val full = fullMinus.groupValues[1].toCentsOrNull() ?: return null
        val off = fullMinus.groupValues[2].toCentsOrNull() ?: return null
        full to off
    } else {
        val amount = Regex("""(\d+(?:\.\d{1,2})?)""").find(text)?.groupValues?.get(1)?.toCentsOrNull()
            ?: return null
        0L to amount
    }
    if (minus <= 0) return null
    val title = if (threshold <= 0) "无门槛${minus.toYuanLabel()}" else "满${threshold.toYuanLabel()}减${minus.toYuanLabel()}"
    return ParsedCoupon(kind, threshold, minus, parseExpire(text, today), "${kind.label} $title")
}

fun CouponEntity.faceLabel(): String =
    if (thresholdCents <= 0) "无门槛 ${minusCents.toYuanLabel()}"
    else "满${thresholdCents.toYuanLabel()}减${minusCents.toYuanLabel()}"

fun CouponEntity.usable(today: LocalDate = LocalDate.now()): Boolean {
    val end = expireAt?.toLocalDate() ?: return true
    return !end.isBefore(today)
}

fun CouponEntity.expireLabel(today: LocalDate = LocalDate.now()): String {
    val end = expireAt?.toLocalDate() ?: return "未设到期"
    val days = ChronoUnit.DAYS.between(today, end).toInt()
    return when {
        days < 0 -> "已过期"
        days == 0 -> "今天到期"
        else -> "还剩 $days 天"
    }
}

private fun parseExpire(text: String, today: LocalDate): Long? {
    val full = Regex("""(\d{4})[-/.年](\d{1,2})[-/.月](\d{1,2})""").find(text)
    if (full != null) {
        return runCatching {
            LocalDate.of(full.groupValues[1].toInt(), full.groupValues[2].toInt(), full.groupValues[3].toInt())
                .toEpochMillis(23)
        }.getOrNull()
    }
    val short = Regex("""(\d{1,2})月(\d{1,2})日""").find(text) ?: return null
    val month = short.groupValues[1].toInt()
    val day = short.groupValues[2].toInt()
    val thisYear = runCatching { LocalDate.of(today.year, month, day) }.getOrNull() ?: return null
    val date = if (thisYear.isBefore(today)) thisYear.plusYears(1) else thisYear
    return date.toEpochMillis(23)
}
