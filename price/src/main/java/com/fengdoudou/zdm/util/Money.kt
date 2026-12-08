package com.fengdoudou.zdm.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val zone: ZoneId get() = ZoneId.systemDefault()
private val dayFmt = DateTimeFormatter.ofPattern("M月d日", Locale.CHINA)
private val dayTimeFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.CHINA)

fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(zone).toLocalDate()

fun LocalDate.toEpochMillis(hour: Int = 12): Long =
    atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

fun Long.toDayLabel(): String = toLocalDate().format(dayFmt)

fun Long.toDateTimeLabel(): String =
    Instant.ofEpochMilli(this).atZone(zone).format(dayTimeFmt)

fun Long.toInputYuan(): String {
    val abs = kotlin.math.abs(this)
    val yuan = abs / 100
    val cent = (abs % 100).toInt()
    return if (cent == 0) yuan.toString() else "%d.%02d".format(yuan, cent)
}

fun Long.toYuanLabel(): String {
    val negative = this < 0
    val abs = kotlin.math.abs(this)
    val yuan = abs / 100
    val cent = (abs % 100).toInt()
    val body = if (cent == 0) {
        groupYuan(yuan)
    } else {
        "${groupYuan(yuan)}.${cent.toString().padStart(2, '0')}"
    }
    return (if (negative) "-¥" else "¥") + body
}

fun String.toCentsOrNull(): Long? {
    var text = trim()
        .replace(",", "")
        .replace("，", "")
        .replace(" ", "")
        .removePrefix("¥")
        .removePrefix("￥")
    if (text.isEmpty()) return null
    val negative = text.startsWith("-")
    if (negative) text = text.drop(1)
    val parts = text.split('.')
    if (parts.size > 2 || parts[0].isEmpty() || parts[0].any { !it.isDigit() }) return null
    val yuan = parts[0].toLongOrNull() ?: return null
    val cent = if (parts.size == 1) {
        0
    } else {
        val frac = parts[1]
        if (frac.isEmpty() || frac.any { !it.isDigit() }) return null
        when (frac.length) {
            1 -> frac.toInt() * 10
            else -> frac.take(2).toInt()
        }
    }
    val value = yuan * 100 + cent
    return if (negative) -value else value
}

/** Empty means zero. Non-empty but not a price returns null. */
fun String.toOptionalCents(): Long? = if (isBlank()) 0L else toCentsOrNull()

private fun groupYuan(yuan: Long): String {
    val text = yuan.toString()
    val out = StringBuilder()
    for (index in text.indices) {
        if (index > 0 && (text.length - index) % 3 == 0) out.append(',')
        out.append(text[index])
    }
    return out.toString()
}
