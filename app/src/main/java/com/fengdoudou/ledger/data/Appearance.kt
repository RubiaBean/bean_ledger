package com.fengdoudou.ledger.data

enum class LedgerSkin {
    MINT,
    TEAL,
    OCEAN,
    MATCHA,
    LAVENDER,
    PEACH,
    SUNSET,
    ROSE,
    ;

    val title: String
        get() = when (this) {
            MINT -> "薄荷"
            TEAL -> "青绿"
            OCEAN -> "雾蓝"
            MATCHA -> "抹茶"
            LAVENDER -> "雾紫"
            PEACH -> "蜜桃"
            SUNSET -> "暖橙"
            ROSE -> "玫瑰"
        }

    fun next(): LedgerSkin {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

enum class AppearanceMode {
    FOLLOW_SYSTEM,
    LIGHT,
    DARK,
}
