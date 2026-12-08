package com.fengdoudou.ledger.util

import com.fengdoudou.ledger.data.RecordType
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class CsvImportRow(
    val happenedAt: Long,
    val type: RecordType,
    val categoryName: String,
    val accountName: String,
    val toAccountName: String,
    val amountCents: Long,
    val note: String,
    val coffeeNo: String = "",
)

data class CsvImportParse(
    val rows: List<CsvImportRow>,
    val failed: Int,
)

object CsvImporter {
    private val dateTimeFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    private val dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    fun parse(raw: String): CsvImportParse {
        val text = raw.removePrefix("\uFEFF").trim()
        if (text.isEmpty()) return CsvImportParse(emptyList(), 0)
        val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (lines.isEmpty()) return CsvImportParse(emptyList(), 0)

        val headerCells = parseLine(lines.first()).map { it.trim() }
        val indexed = headerCells.withIndex().associate { it.value to it.index }
        val hasHeader = headerCells.any { it == "日期" || it == "类型" || it == "金额" }
        val dataLines = if (hasHeader) lines.drop(1) else lines
        val col = ColumnMap(indexed, hasHeader)

        var failed = 0
        val rows = buildList {
            dataLines.forEach { line ->
                val cells = parseLine(line)
                val row = col.read(cells)
                if (row == null) failed++ else add(row)
            }
        }
        return CsvImportParse(rows, failed)
    }

    private class ColumnMap(
        private val indexed: Map<String, Int>,
        private val hasHeader: Boolean,
    ) {
        private fun cell(cells: List<String>, name: String, fallback: Int): String {
            val index = if (hasHeader) indexed[name] ?: fallback else fallback
            return cells.getOrNull(index)?.trim().orEmpty()
        }

        fun read(cells: List<String>): CsvImportRow? {
            if (cells.isEmpty()) return null
            val dateText = cell(cells, "日期", 0)
            val typeText = cell(cells, "类型", 1)
            val category = cell(cells, "分类", 2)
            val newFormat = hasHeader && indexed.containsKey("账户")
            val account = if (newFormat) cell(cells, "账户", 3) else ""
            val toAccount = if (newFormat) cell(cells, "转入账户", 4) else ""
            val amountText = if (newFormat) cell(cells, "金额", 5) else cell(cells, "金额", 3)
            val note = if (newFormat) cell(cells, "备注", 6) else cell(cells, "备注", 4)
            val coffeeNo = if (newFormat) cell(cells, "编号", 7) else ""
            val happenedAt = parseDate(dateText) ?: return null
            val type = parseType(typeText) ?: return null
            val amount = amountText
                .replace("¥", "")
                .replace("￥", "")
                .replace(",", "")
                .replace("+", "")
                .trim()
                .yuanToCents()
                ?.let { kotlin.math.abs(it) }
                ?: return null
            if (amount <= 0) return null
            return CsvImportRow(
                happenedAt = happenedAt,
                type = type,
                categoryName = category.ifBlank { if (type == RecordType.TRANSFER) "转账" else "其他" },
                accountName = account,
                toAccountName = toAccount,
                amountCents = amount,
                note = note.trim('"').replace("\"\"", "\""),
                coffeeNo = coffeeNo.trim('"').replace("\"\"", "\""),
            )
        }
    }

    private fun parseType(raw: String): RecordType? = when (raw.trim()) {
        "支出" -> RecordType.EXPENSE
        "收入" -> RecordType.INCOME
        "转账" -> RecordType.TRANSFER
        else -> null
    }

    private fun parseDate(raw: String): Long? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        val zone = ZoneId.systemDefault()
        return runCatching {
            LocalDateTime.parse(text, dateTimeFmt).atZone(zone).toInstant().toEpochMilli()
        }.getOrNull() ?: runCatching {
            LocalDate.parse(text.take(10), dateFmt).atStartOfDay(zone).toInstant().toEpochMilli()
        }.getOrNull()
    }

    fun parseLine(line: String): List<String> {
        val out = mutableListOf<String>()
        val buf = StringBuilder()
        var quoted = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (quoted && i + 1 < line.length && line[i + 1] == '"') {
                        buf.append('"')
                        i++
                    } else {
                        quoted = !quoted
                    }
                }
                ch == ',' && !quoted -> {
                    out.add(buf.toString())
                    buf.clear()
                }
                else -> buf.append(ch)
            }
            i++
        }
        out.add(buf.toString())
        return out
    }
}
