package com.fengdoudou.zdm.domain

import com.fengdoudou.zdm.util.toYuanLabel

data class HandPriceInput(
    val listCents: Long,
    val qty: Int,
    val instantOffCents: Long,
    val shopFullCents: Long,
    val shopMinusCents: Long,
    val shopRepeat: Boolean,
    val couponFullCents: Long,
    val couponMinusCents: Long,
    val crossFullCents: Long,
    val crossMinusCents: Long,
    val redPacketCents: Long,
)

data class HandPriceResult(
    val payCents: Long,
    val unitCents: Long,
    val savedCents: Long,
    val steps: List<String>,
    val summary: String,
)

object HandPrice {
    /**
     * 估算顺序：标价 → 官方立减 → 店铺满减 → 店铺券 → 跨店满减 → 红包。
     * 和平台结算页可能差几块，以结算页为准。
     */
    fun calculate(input: HandPriceInput): HandPriceResult? {
        if (input.listCents <= 0) return null
        val qty = input.qty.coerceAtLeast(1)
        val steps = mutableListOf<String>()
        val goods = input.listCents * qty
        steps += "标价 ${input.listCents.toYuanLabel()} × $qty = ${goods.toYuanLabel()}"
        var price = goods

        val instant = (input.instantOffCents.coerceAtLeast(0) * qty).coerceAtMost(price)
        if (instant > 0) {
            price -= instant
            steps += "官方立减 -${instant.toYuanLabel()}，剩 ${price.toYuanLabel()}"
        }

        val shopOff = tierOff(price, input.shopFullCents, input.shopMinusCents, input.shopRepeat)
        if (shopOff > 0) {
            price -= shopOff
            val mode = if (input.shopRepeat) "每满" else "满"
            steps += "店铺$mode ${input.shopFullCents.toYuanLabel()}减${input.shopMinusCents.toYuanLabel()} -${shopOff.toYuanLabel()}，剩 ${price.toYuanLabel()}"
        }

        val couponOff = thresholdOff(price, input.couponFullCents, input.couponMinusCents)
        if (couponOff > 0) {
            price -= couponOff
            val gate = if (input.couponFullCents <= 0) "无门槛券" else "满${input.couponFullCents.toYuanLabel()}券"
            steps += "$gate -${couponOff.toYuanLabel()}，剩 ${price.toYuanLabel()}"
        }

        val crossOff = tierOff(price, input.crossFullCents, input.crossMinusCents, repeat = false)
        if (crossOff > 0) {
            price -= crossOff
            steps += "跨店满减 -${crossOff.toYuanLabel()}，剩 ${price.toYuanLabel()}"
        }

        val red = input.redPacketCents.coerceAtLeast(0).coerceAtMost(price)
        if (red > 0) {
            price -= red
            steps += "红包 -${red.toYuanLabel()}，剩 ${price.toYuanLabel()}"
        }

        val unit = if (qty <= 1) price else (price + qty / 2) / qty
        val saved = (goods - price).coerceAtLeast(0)
        steps += "到手共 ${price.toYuanLabel()}，单件 ${unit.toYuanLabel()}"
        return HandPriceResult(
            payCents = price,
            unitCents = unit,
            savedCents = saved,
            steps = steps,
            summary = steps.drop(1).dropLast(1).joinToString("，").ifBlank { "无优惠" },
        )
    }

    private fun tierOff(price: Long, full: Long, minus: Long, repeat: Boolean): Long {
        if (full <= 0 || minus <= 0 || price < full) return 0
        val times = if (repeat) price / full else 1L
        return (times * minus).coerceAtMost(price)
    }

    private fun thresholdOff(price: Long, full: Long, minus: Long): Long {
        if (minus <= 0) return 0
        if (full > 0 && price < full) return 0
        return minus.coerceAtMost(price)
    }
}
