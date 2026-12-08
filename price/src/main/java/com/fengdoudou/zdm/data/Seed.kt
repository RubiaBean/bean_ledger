package com.fengdoudou.zdm.data

import com.fengdoudou.zdm.domain.PromoCalendar
import com.fengdoudou.zdm.util.toEpochMillis
import java.time.LocalDate
import kotlin.random.Random

data class SeedChannel(
    val platform: ShopPlatform,
    val shop: String,
    val baseCents: Long,
    val floorCents: Long,
    val saleCents: Long,
    val todayCents: Long,
    val todayNote: String,
)

data class SeedItem(
    val name: String,
    val spec: String,
    val category: GoodsCategory,
    val emoji: String,
    val note: String,
    val targetCents: Long?,
    val watching: Boolean,
    val channels: List<SeedChannel>,
)

object SeedCatalog {
    val items: List<SeedItem> = listOf(
        SeedItem(
            name = "索尼 WH-1000XM5",
            spec = "头戴降噪 黑色",
            category = GoodsCategory.DIGITAL,
            emoji = "🎧",
            note = "日常价接近两千，大促经常掉到一千五上下。",
            targetCents = 139_900,
            watching = true,
            channels = listOf(
                SeedChannel(ShopPlatform.PDD, "百亿补贴", 189_900, 149_900, 152_900, 146_900, "百亿补贴，低于 618"),
                SeedChannel(ShopPlatform.JD, "京东自营", 199_900, 154_900, 156_900, 149_900, "限时立减"),
                SeedChannel(ShopPlatform.TMALL, "索尼旗舰店", 209_900, 159_900, 164_900, 159_900, "店铺券后"),
            ),
        ),
        SeedItem(
            name = "iPhone 16",
            spec = "128GB 黑色",
            category = GoodsCategory.DIGITAL,
            emoji = "📱",
            note = "官方价 5999。以旧换新另计，这里只记机器到手价。",
            targetCents = null,
            watching = false,
            channels = listOf(
                SeedChannel(ShopPlatform.PDD, "百亿补贴", 569_900, 529_900, 539_900, 564_900, "百亿补贴"),
                SeedChannel(ShopPlatform.JD, "京东自营", 599_900, 549_900, 559_900, 589_900, "PLUS 价，以旧换新另计"),
                SeedChannel(ShopPlatform.OFFICIAL, "Apple Store", 599_900, 579_900, 579_900, 599_900, "官方标价"),
            ),
        ),
        SeedItem(
            name = "飞天茅台 53度",
            spec = "500ml 现货",
            category = GoodsCategory.WINE,
            emoji = "🍶",
            note = "记的是电商现货价，不是 1499 的官方预约价。",
            targetCents = 239_900,
            watching = true,
            channels = listOf(
                SeedChannel(ShopPlatform.JD, "京东自营", 249_900, 239_900, 241_900, 272_900, "现货偏贵"),
                SeedChannel(ShopPlatform.TMALL, "天猫超市", 254_900, 242_900, 246_900, 269_900, "超市现货"),
            ),
        ),
        SeedItem(
            name = "戴森 V15 Detect",
            spec = "Absolute 无线吸尘器",
            category = GoodsCategory.APPLIANCE,
            emoji = "🧹",
            note = "金绿配色。618 之后又往下走了一截。",
            targetCents = 329_000,
            watching = true,
            channels = listOf(
                SeedChannel(ShopPlatform.JD, "戴森京东自营", 469_000, 349_000, 359_000, 329_000, "今日低于 618"),
                SeedChannel(ShopPlatform.TMALL, "戴森旗舰店", 479_000, 359_000, 369_000, 339_000, "旗舰店券后"),
            ),
        ),
        SeedItem(
            name = "任天堂 Switch OLED",
            spec = "白色",
            category = GoodsCategory.DIGITAL,
            emoji = "🎮",
            note = "日版和国行差价大，这里按国行现货记。",
            targetCents = 169_900,
            watching = true,
            channels = listOf(
                SeedChannel(ShopPlatform.PDD, "百亿补贴", 199_900, 174_900, 178_900, 179_900, "百亿补贴"),
                SeedChannel(ShopPlatform.JD, "京东自营", 209_900, 179_900, 184_900, 184_900, "自营现货"),
            ),
        ),
        SeedItem(
            name = "农夫山泉饮用天然水",
            spec = "550ml × 24瓶",
            category = GoodsCategory.FOOD,
            emoji = "💧",
            note = "白菜价看整箱。别和 380ml 装比。",
            targetCents = null,
            watching = false,
            channels = listOf(
                SeedChannel(ShopPlatform.PDD, "百亿补贴", 3_690, 2_990, 3_090, 3_050, "整箱补贴"),
                SeedChannel(ShopPlatform.JD, "京东超市", 3_990, 3_290, 3_390, 3_290, "超市价"),
                SeedChannel(ShopPlatform.TMALL, "天猫超市", 4_290, 3_490, 3_590, 3_390, "超市价"),
            ),
        ),
        SeedItem(
            name = "小米巨省电 1.5匹",
            spec = "新一级 壁挂空调",
            category = GoodsCategory.APPLIANCE,
            emoji = "❄️",
            note = "618 曾到 1699。双11 前先别按现在的价下单。",
            targetCents = 179_900,
            watching = true,
            channels = listOf(
                SeedChannel(ShopPlatform.OFFICIAL, "小米商城", 239_900, 179_900, 189_900, 209_900, "商城价"),
                SeedChannel(ShopPlatform.JD, "小米京东自营", 249_900, 169_900, 179_900, 219_900, "自营价"),
            ),
        ),
        SeedItem(
            name = "SK-II 护肤精华露",
            spec = "神仙水 230ml",
            category = GoodsCategory.BEAUTY,
            emoji = "✨",
            note = "大促券后经常掉到一千以内，日常价一千五上下。",
            targetCents = 89_900,
            watching = true,
            channels = listOf(
                SeedChannel(ShopPlatform.TMALL, "SK-II旗舰店", 159_000, 93_000, 99_000, 99_900, "大额券后"),
                SeedChannel(ShopPlatform.JD, "京东自营", 154_000, 98_000, 104_000, 109_000, "自营券后"),
            ),
        ),
        SeedItem(
            name = "美的空气炸锅",
            spec = "5.5L 无油",
            category = GoodsCategory.HOME,
            emoji = "🍳",
            note = "日用小家电，史低经常出现在百亿补贴。",
            targetCents = 23_900,
            watching = true,
            channels = listOf(
                SeedChannel(ShopPlatform.PDD, "百亿补贴", 35_900, 24_900, 26_900, 21_900, "百亿补贴，低于 618"),
                SeedChannel(ShopPlatform.JD, "美的京东自营", 39_900, 26_900, 28_900, 22_900, "限时价"),
            ),
        ),
    )

    fun quotesFor(productId: Long, item: SeedItem, today: LocalDate): List<QuoteEntity> {
        val random = Random(item.name.hashCode().toLong())
        val rows = mutableListOf<QuoteEntity>()
        var day = today.minusDays(186)
        while (day.isBefore(today)) {
            val sale = PromoCalendar.isBigSale(day)
            val juneLow = day.monthValue == 6 && day.dayOfMonth == 18
            for (channel in item.channels) {
                val anchor = if (sale) channel.saleCents else channel.baseCents
                var price = (anchor * (0.985 + random.nextDouble() * 0.03)).toLong()
                if (juneLow) price = channel.floorCents
                if (price < channel.floorCents) price = channel.floorCents
                price = snap(price, stepFor(channel.baseCents))
                rows += quote(productId, channel, day, price, if (sale) "大促价" else "")
            }
            day = day.plusDays(6)
        }
        for (channel in item.channels) {
            rows += quote(productId, channel, today, channel.todayCents, channel.todayNote)
        }
        return rows
    }

    private fun quote(
        productId: Long,
        channel: SeedChannel,
        day: LocalDate,
        price: Long,
        note: String,
    ) = QuoteEntity(
        productId = productId,
        platform = channel.platform.name,
        shopName = channel.shop,
        priceCents = price,
        listCents = channel.baseCents,
        promoNote = note,
        url = "",
        recordedAt = day.toEpochMillis(20),
    )

    private fun stepFor(base: Long): Long = if (base >= 10_000) 100L else 10L

    private fun snap(cents: Long, step: Long): Long = if (step <= 1) cents else cents / step * step
}
