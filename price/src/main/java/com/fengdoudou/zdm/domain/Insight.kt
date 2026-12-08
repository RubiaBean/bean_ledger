package com.fengdoudou.zdm.domain

import com.fengdoudou.zdm.data.ProductEntity
import com.fengdoudou.zdm.data.QuoteEntity
import com.fengdoudou.zdm.data.categoryKind
import com.fengdoudou.zdm.data.platformKind
import com.fengdoudou.zdm.util.toLocalDate
import java.time.LocalDate

enum class Verdict(val label: String, val detail: String) {
    HISTORIC_LOW("史低", "已经是你记下的最低价"),
    NEAR_LOW("近史低", "距离历史最低不到 3%"),
    GOOD("好价", "比大多数记录便宜"),
    FAIR("适中", "不贵，也算不上捡漏"),
    HIGH("偏贵", "比你平时记下的价要高"),
    WAIT("等等党", "现在买不划算"),
}

data class PriceInsight(
    val currentCents: Long,
    val platformLabel: String,
    val shopName: String,
    val historicalLow: Long,
    val low30: Long?,
    val low90: Long?,
    val average: Long,
    val score: Int,
    val verdict: Verdict,
    val ready: Boolean,
    val cheaperThanPct: Int,
    val vsAveragePct: Int,
    val sampleCount: Int,
    val promoHint: String?,
)

data class DealCard(
    val product: ProductEntity,
    val offers: List<QuoteEntity>,
    val quotes: List<QuoteEntity>,
    val insight: PriceInsight?,
    val story: PriceStory? = null,
) {
    val targetGap: Long?
        get() {
            val target = product.targetCents ?: return null
            val current = insight?.currentCents ?: return null
            return current - target
        }

    val isTargetHit: Boolean
        get() = product.watching && targetGap != null && targetGap!! <= 0L
}

fun latestOffers(quotes: List<QuoteEntity>): List<QuoteEntity> =
    quotes.groupBy { it.platform to it.shopName.trim() }
        .map { (_, list) -> list.maxBy { it.recordedAt } }
        .sortedBy { it.priceCents }

fun buildCards(
    products: List<ProductEntity>,
    quotes: List<QuoteEntity>,
    today: LocalDate = LocalDate.now(),
): List<DealCard> {
    val grouped = quotes.groupBy { it.productId }
    return products.map { product ->
        val rows = grouped[product.id].orEmpty().sortedByDescending { it.recordedAt }
        val insight = insightOf(rows, today)
        DealCard(
            product = product,
            offers = latestOffers(rows),
            quotes = rows,
            insight = insight,
            story = storyOf(product, rows, insight, today),
        )
    }
}

fun chartPoints(quotes: List<QuoteEntity>, days: Int?, today: LocalDate = LocalDate.now()): List<Pair<LocalDate, Long>> {
    val cutoff = days?.let { today.minusDays(it.toLong()) }
    return quotes
        .filter { cutoff == null || !it.recordedAt.toLocalDate().isBefore(cutoff) }
        .groupBy { it.recordedAt.toLocalDate() }
        .map { (day, list) -> day to list.minOf { it.priceCents } }
        .sortedBy { it.first }
}

private fun insightOf(quotes: List<QuoteEntity>, today: LocalDate): PriceInsight? {
    if (quotes.isEmpty()) return null
    val offers = latestOffers(quotes)
    val best = offers.minBy { it.priceCents }
    val prices = quotes.map { it.priceCents }
    val low = prices.min()
    val average = prices.sum() / prices.size
    val current = best.priceCents
    val cheaperThan = prices.count { it > current } * 100 / prices.size
    val vsAverage = if (average == 0L) 0 else ((current - average) * 100 / average).toInt()
    val gap = if (low <= 0L) 0.0 else (current - low).toDouble() / low.toDouble()
    val ready = prices.size >= 3
    val promoSoon = (PromoCalendar.daysUntil(today) ?: 99) in 1..21
    val verdict = if (!ready) {
        Verdict.FAIR
    } else {
        when {
            current <= low -> Verdict.HISTORIC_LOW
            gap <= 0.03 -> Verdict.NEAR_LOW
            gap > 0.15 && promoSoon -> Verdict.WAIT
            gap > 0.18 -> Verdict.WAIT
            cheaperThan >= 68 && gap <= 0.10 -> Verdict.GOOD
            cheaperThan >= 58 && vsAverage <= -10 && gap <= 0.12 -> Verdict.GOOD
            vsAverage >= 6 && promoSoon -> Verdict.WAIT
            vsAverage >= 6 -> Verdict.HIGH
            cheaperThan < 35 -> Verdict.HIGH
            else -> Verdict.FAIR
        }
    }
    val score = if (!ready) 0 else displayScore(verdict, cheaperThan, gap)
    return PriceInsight(
        currentCents = current,
        platformLabel = best.platformKind.label,
        shopName = best.shopName,
        historicalLow = low,
        low30 = windowLow(quotes, today.minusDays(30)),
        low90 = windowLow(quotes, today.minusDays(90)),
        average = average,
        score = score,
        verdict = verdict,
        ready = ready,
        cheaperThanPct = cheaperThan,
        vsAveragePct = vsAverage,
        sampleCount = prices.size,
        promoHint = if (ready) promoHint(verdict, today) else "至少记下 3 笔价格，再判断值不值得买",
    )
}

private fun windowLow(quotes: List<QuoteEntity>, from: LocalDate): Long? =
    quotes.filter { !it.recordedAt.toLocalDate().isBefore(from) }
        .minOfOrNull { it.priceCents }

private fun displayScore(verdict: Verdict, cheaperThan: Int, gap: Double): Int {
    val gapScore = ((1.0 - (gap / 0.25).coerceIn(0.0, 1.0)) * 40).toInt()
    val raw = (gapScore + cheaperThan * 60 / 100).coerceIn(0, 100)
    return when (verdict) {
        Verdict.HISTORIC_LOW -> raw.coerceAtLeast(97)
        Verdict.NEAR_LOW -> raw.coerceAtLeast(90)
        Verdict.GOOD -> raw.coerceIn(75, 96)
        Verdict.FAIR -> raw.coerceIn(48, 74)
        Verdict.HIGH -> raw.coerceIn(30, 47)
        Verdict.WAIT -> raw.coerceAtMost(29)
    }
}

private fun promoHint(verdict: Verdict, today: LocalDate): String? {
    val event = PromoCalendar.next(today) ?: return null
    val days = PromoCalendar.daysUntil(today) ?: return null
    if (days !in 0..21) return null
    if (days == 0) return "今天是${event.name}"
    return when (verdict) {
        Verdict.HISTORIC_LOW -> "距${event.name}还有 $days 天，不过已经是你记录里的最低价"
        Verdict.NEAR_LOW -> "距${event.name}还有 $days 天，已经很接近史低"
        Verdict.GOOD -> "距${event.name}还有 $days 天。这是好价，大促仍可能再低一点"
        Verdict.WAIT, Verdict.HIGH -> "距${event.name}还有 $days 天，现在偏贵，可以再等等"
        Verdict.FAIR -> "距${event.name}还有 $days 天"
    }
}

fun DealCard.matches(query: String, categoryName: String?): Boolean {
    if (categoryName != null && product.category != categoryName) return false
    val text = query.trim()
    if (text.isEmpty()) return true
    return product.name.contains(text, ignoreCase = true) ||
        product.spec.contains(text, ignoreCase = true) ||
        product.note.contains(text, ignoreCase = true) ||
        product.categoryKind.label.contains(text) ||
        offers.any { it.shopName.contains(text) || it.platformKind.label.contains(text) }
}
