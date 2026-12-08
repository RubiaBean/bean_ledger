package com.fengdoudou.zdm.data

import com.fengdoudou.zdm.util.toCentsOrNull
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal data class QuoteKey(
    val productId: Long,
    val platform: String,
    val recordedAt: Long,
    val priceCents: Long,
)

internal data class PriceCsvRow(
    val name: String,
    val spec: String,
    val category: GoodsCategory,
    val platform: ShopPlatform,
    val shopName: String,
    val priceCents: Long,
    val listCents: Long?,
    val promoNote: String,
    val recordedAt: Long,
)

private val recordedFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

internal fun parsePriceCsv(text: String): List<PriceCsvRow> {
    val rows = parseCsvRows(text.removePrefix("\uFEFF"))
    return rows.mapNotNull { cells ->
        if (cells.isEmpty() || cells[0] == "商品") return@mapNotNull null
        val name = cells.getOrNull(0)?.trim().orEmpty()
        val price = cells.getOrNull(5)?.toCentsOrNull()
        if (name.isEmpty() || price == null || price <= 0L) return@mapNotNull null
        val category = GoodsCategory.entries.find { it.label == cells.getOrNull(2)?.trim() } ?: GoodsCategory.OTHER
        val platform = ShopPlatform.entries.find { it.label == cells.getOrNull(3)?.trim() } ?: ShopPlatform.OTHER
        PriceCsvRow(
            name = name,
            spec = cells.getOrNull(1)?.trim().orEmpty(),
            category = category,
            platform = platform,
            shopName = cells.getOrNull(4)?.trim().orEmpty(),
            priceCents = price,
            listCents = cells.getOrNull(6)?.toCentsOrNull()?.takeIf { it > 0L },
            promoNote = cells.getOrNull(7)?.trim().orEmpty(),
            recordedAt = parseRecordedAt(cells.getOrNull(8)?.trim().orEmpty()),
        )
    }
}

private fun parseRecordedAt(text: String): Long {
    val parsed = runCatching {
        LocalDateTime.parse(text, recordedFmt).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }.getOrNull()
    return parsed ?: System.currentTimeMillis()
}

private fun parseCsvRows(text: String): List<List<String>> {
    val rows = mutableListOf<List<String>>()
    val row = mutableListOf<String>()
    val cell = StringBuilder()
    var quoted = false
    var index = 0
    while (index < text.length) {
        val char = text[index]
        when {
            quoted && char == '"' && index + 1 < text.length && text[index + 1] == '"' -> {
                cell.append('"')
                index += 1
            }
            char == '"' -> quoted = !quoted
            char == ',' && !quoted -> {
                row += cell.toString()
                cell.clear()
            }
            (char == '\n' || char == '\r') && !quoted -> {
                if (char == '\r' && index + 1 < text.length && text[index + 1] == '\n') index += 1
                row += cell.toString()
                cell.clear()
                if (row.any { it.isNotBlank() }) rows += row.toList()
                row.clear()
            }
            else -> cell.append(char)
        }
        index += 1
    }
    if (cell.isNotEmpty() || row.isNotEmpty()) {
        row += cell.toString()
        if (row.any { it.isNotBlank() }) rows += row.toList()
    }
    return rows
}
