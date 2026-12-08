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

@Composable
@ReadOnlyComposable
fun Long.toDisplayYuan(): String =
    if (LocalHideAmounts.current) MaskedYuan else toYuanString()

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
