package com.fengdoudou.zdm.domain

import com.fengdoudou.zdm.data.ProductEntity
import com.fengdoudou.zdm.data.QuoteEntity
import com.fengdoudou.zdm.util.toLocalDate
import com.fengdoudou.zdm.util.toYuanLabel
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class PriceStory(
    val compared: String?,
    val promoPrices: String?,
    val inflated: String?,
    val outlook: String?,
    val protect: String?,
    val protectClaim: Boolean,
)

fun storyOf(
    product: ProductEntity,
    quotes: List<QuoteEntity>,
    insight: PriceInsight?,
    today: LocalDate = LocalDate.now(),
): PriceStory? {
    if (insight == null) return null
    val points = chartPoints(quotes, null, today)
    val current = insight.currentCents
    val compared = compareLine(points, current)
    val promoPrices = promoLine(points)
    val inflated = inflateLine(points, current, today)
    val outlook = outlookLine(points, insight)
    val protect = protectLine(product, current, today)
    if (compared == null && promoPrices == null && inflated == null && outlook == null && protect == null) {
        return null
    }
    return PriceStory(
        compared = compared,
        promoPrices = promoPrices,
        inflated = inflated,
        outlook = outlook,
        protect = protect?.first,
        protectClaim = protect?.second == true,
    )
}

fun protectLine(product: ProductEntity, current: Long, today: LocalDate): Pair<String, Boolean>? {
    val bought = product.boughtCents ?: return null
    val boughtAt = product.boughtAt ?: return null
    val days = product.protectDays ?: return null
    if (days <= 0) return null
    val until = boughtAt.toLocalDate().plusDays(days.toLong())
    if (today.isAfter(until)) return null
    val left = ChronoUnit.DAYS.between(today, until).toInt()
    val window = "价保还剩 $left 天"
    return if (current < bought) {
        "$window，比入手价低 ${(bought - current).toYuanLabel()}，可以去申请" to true
    } else {
        "$window，现价还没低于入手价 ${bought.toYuanLabel()}" to false
    }
}

private fun compareLine(points: List<Pair<LocalDate, Long>>, current: Long): String? {
    if (points.size < 2) return null
    val parts = mutableListOf<String>()
    val previous = points[points.lastIndex - 1].second
    if (previous != current) {
        val gap = current - previous
        parts += if (gap < 0) "比上次低 ${(-gap).toYuanLabel()}" else "比上次高 ${gap.toYuanLabel()}"
    }
    val first = points.first().second
    if (points.size >= 3 && first != current) {
        val gap = current - first
        parts += if (gap < 0) "比第一次低 ${(-gap).toYuanLabel()}" else "比第一次高 ${gap.toYuanLabel()}"
    }
    return parts.joinToString("，").ifBlank { null }
}

private fun promoLine(points: List<Pair<LocalDate, Long>>): String? {
    val parts = listOf(
        salePrice(points, 6, 1, 18)?.let { (year, price) -> "${year}年618 ${price.toYuanLabel()}" },
        salePrice(points, 11, 1, 11)?.let { (year, price) -> "${year}年双11 ${price.toYuanLabel()}" },
    ).filterNotNull()
    return parts.joinToString("  ").ifBlank { null }
}

private fun salePrice(
    points: List<Pair<LocalDate, Long>>,
    month: Int,
    start: Int,
    end: Int,
): Pair<Int, Long>? {
    val hits = points.filter { it.first.monthValue == month && it.first.dayOfMonth in start..end }
    if (hits.isEmpty()) return null
    val year = hits.maxOf { it.first.year }
    return year to hits.filter { it.first.year == year }.minOf { it.second }
}

private fun inflateLine(points: List<Pair<LocalDate, Long>>, current: Long, today: LocalDate): String? {
    val baseline = points.filter { dayGap(it.first, today) in 15..45 }.map { it.second }
    val recent = points.filter { dayGap(it.first, today) in 0..14 }.map { it.second }
    if (baseline.size < 3 || recent.isEmpty()) return null
    val usual = baseline.sorted()[baseline.size / 2]
    val high = recent.max()
    if (usual <= 0 || high < usual * 108 / 100) return null
    if (current <= usual * 103 / 100 || current >= high) return null
    return "疑似先涨后降。近两周到过 ${high.toYuanLabel()}，再往前大约 ${usual.toYuanLabel()}，现在还没回到那时候"
}

private fun outlookLine(points: List<Pair<LocalDate, Long>>, insight: PriceInsight): String? {
    if (insight.ready && insight.verdict == Verdict.HISTORIC_LOW) {
        return "已经是你记过的最低。想再低，得等下一次大促"
    }
    val tail = points.takeLast(4).map { it.second }
    if (tail.size < 4) return null
    return when {
        tail.zipWithNext().all { (a, b) -> b < a } -> "最近四次都在降，不一定已经到底"
        tail.zipWithNext().all { (a, b) -> b > a } -> "最近四次都在涨"
        else -> null
    }
}

private fun dayGap(day: LocalDate, today: LocalDate): Long = ChronoUnit.DAYS.between(day, today)
