package com.fengdoudou.ledger.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.fengdoudou.ledger.ui.theme.LocalHideAmounts
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

const val MaskedYuan = "****"

fun Long.toYuanString(): String {
    val negative = this < 0
    val abs = kotlin.math.abs(this)
    val yuan = abs / 100
    val cents = abs % 100
    val text = "%d.%02d".format(yuan, cents)
    return if (negative) "-$text" else text
}

fun Long.toCompactYuan(): String {
    val negative = this < 0
    val abs = kotlin.math.abs(this)
    val body = when {
        abs >= 1_000_000L -> {
            val tenths = abs / 100_000L
            if (tenths % 10L == 0L) "${tenths / 10L}w" else "${tenths / 10L}.${tenths % 10L}w"
        }
        abs >= 100_000L -> {
            val tenths = abs / 10_000L
            if (tenths % 10L == 0L) "${tenths / 10L}k" else "${tenths / 10L}.${tenths % 10L}k"
        }
        abs % 100L == 0L -> "${abs / 100L}"
        else -> {
            val yuan = abs / 100L
            val cents = abs % 100L
            if (cents % 10L == 0L) "$yuan.${cents / 10L}" else "%d.%02d".format(Locale.US, yuan, cents)
        }
    }
    return if (negative) "-$body" else body
}

@Composable
@ReadOnlyComposable
fun Long.toDisplayYuan(): String =
    if (LocalHideAmounts.current) MaskedYuan else toYuanString()

@Composable
@ReadOnlyComposable
fun Long.toCompactDisplayYuan(): String =
    if (LocalHideAmounts.current) MaskedYuan else toCompactYuan()

fun hasMathOperator(raw: String): Boolean {
    val trimmed = raw.trim()
    return trimmed.drop(1).any { it == '+' || it == '-' }
}

fun evaluateAmountExpression(raw: String): Long? {
    val clean = raw.replace(" ", "").trim()
    if (clean.isEmpty()) return null
    if (!hasMathOperator(clean)) return clean.yuanToCents()
    var index = 0
    var sign = 1L
    if (clean[0] == '-') {
        sign = -1L
        index = 1
    } else if (clean[0] == '+') {
        index = 1
    }
    if (index >= clean.length) return null
    var totalCents = 0L
    val token = StringBuilder()
    while (index < clean.length) {
        val ch = clean[index]
        if (ch == '+' || ch == '-') {
            if (token.isEmpty()) return null
            val partCents = token.toString().yuanToCents() ?: return null
            totalCents += sign * partCents
            token.clear()
            sign = if (ch == '-') -1L else 1L
        } else if (ch.isDigit() || ch == '.') {
            token.append(ch)
        } else {
            return null
        }
        index++
    }
    if (token.isEmpty()) return null
    val lastCents = token.toString().yuanToCents() ?: return null
    totalCents += sign * lastCents
    return totalCents
}

fun String.yuanToCents(): Long? {
    val trimmed = trim()
    if (trimmed.isEmpty()) return null
    val isNegative = trimmed.startsWith("-")
    val clean = if (isNegative) trimmed.substring(1).trim() else trimmed
    if (clean.isEmpty()) return null
    val parts = clean.split('.')
    return try {
        val cents = when (parts.size) {
            1 -> parts[0].toLong() * 100
            2 -> {
                val yuan = parts[0].ifEmpty { "0" }.toLong()
                val frac = parts[1].padEnd(2, '0').take(2)
                yuan * 100 + frac.toLong()
            }
            else -> null
        } ?: return null
        if (isNegative) -cents else cents
    } catch (_: NumberFormatException) {
        null
    }
}

private val zone: ZoneId get() = ZoneId.systemDefault()
private val monthTitleFmt = DateTimeFormatter.ofPattern("yyyy年M月", Locale.CHINA)
private val dayTitleFmt = DateTimeFormatter.ofPattern("M月d日 EEEE", Locale.CHINA)
private val dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.CHINA)

fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(zone).toLocalDate()

fun YearMonth.toTitle(): String = format(monthTitleFmt)

fun LocalDate.toDayTitle(): String = format(dayTitleFmt)

fun LocalDate.toIso(): String = format(dateFmt)
