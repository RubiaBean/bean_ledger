package com.fengdoudou.zdm.domain

import com.fengdoudou.zdm.data.ShopPlatform
import com.fengdoudou.zdm.util.toCentsOrNull

data class QuickLine(
    val platform: ShopPlatform?,
    val cents: Long,
    val note: String,
)

fun parseQuickLine(raw: String): QuickLine? {
    val text = raw.trim().replace(",", "").replace("，", "")
    if (text.isEmpty()) return null
    val platform = ShopPlatform.match(text)
    val number = Regex("""\d+(\.\d{1,2})?""").find(text)?.value ?: return null
    val cents = number.toCentsOrNull() ?: return null
    var note = text
    if (platform != null) note = note.replace(platform.label, "")
    note = note.replace(number, "")
    note = note.trim { it.isWhitespace() || it in "，,。元¥￥" }
    return QuickLine(platform, cents, note)
}
