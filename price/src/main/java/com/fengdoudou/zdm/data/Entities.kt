package com.fengdoudou.zdm.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class GoodsCategory(val label: String, val emoji: String) {
    DIGITAL("数码", "📱"),
    COMPUTER("电脑", "💻"),
    APPLIANCE("家电", "🏠"),
    FOOD("食品", "🍜"),
    BEAUTY("美妆", "💄"),
    CLOTHES("服饰", "👕"),
    BABY("母婴", "🍼"),
    HOME("日用", "🧴"),
    SPORTS("运动", "⚽"),
    WINE("酒水", "🍶"),
    OTHER("其他", "📦"),
    ;

    companion object {
        fun from(name: String): GoodsCategory = entries.find { it.name == name } ?: OTHER
    }
}

enum class ShopPlatform(val label: String) {
    JD("京东"),
    DOUYIN("抖音"),
    PDD("拼多多"),
    TMALL("天猫"),
    TAOBAO("淘宝"),
    SUNING("苏宁"),
    OFFICIAL("官网"),
    OTHER("其他"),
    ;

    companion object {
        fun from(name: String): ShopPlatform = entries.find { it.name == name } ?: OTHER

        fun match(text: String): ShopPlatform? = entries.firstOrNull { text.contains(it.label) }
    }
}

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val spec: String,
    val category: String,
    val emoji: String,
    val note: String,
    val targetCents: Long?,
    val watching: Boolean,
    val boughtCents: Long?,
    val boughtAt: Long?,
    val protectDays: Int? = null,
    val sample: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val ledgerRecordId: Long? = null,
    val ledgerRefundId: Long? = null,
)

@Entity(
    tableName = "quotes",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("productId"), Index("recordedAt")],
)
data class QuoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val platform: String,
    val shopName: String,
    val priceCents: Long,
    val listCents: Long?,
    val promoNote: String,
    val url: String,
    val recordedAt: Long,
)

val ProductEntity.categoryKind: GoodsCategory
    get() = GoodsCategory.from(category)

val QuoteEntity.platformKind: ShopPlatform
    get() = ShopPlatform.from(platform)

enum class CouponKind(val label: String) {
    SHOP("店铺券"),
    CATEGORY("品类券"),
    CROSS("跨店券"),
    PACKET("红包"),
    SUBSIDY("国补"),
    ;

    companion object {
        fun from(name: String): CouponKind = entries.find { it.name == name } ?: SHOP
    }
}

@Entity(
    tableName = "coupons",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("productId")],
)
data class CouponEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long?,
    val title: String,
    val platform: String,
    val kind: String,
    val thresholdCents: Long,
    val minusCents: Long,
    val link: String,
    val note: String,
    val expireAt: Long?,
    val createdAt: Long,
)

val CouponEntity.kindType: CouponKind
    get() = CouponKind.from(kind)
