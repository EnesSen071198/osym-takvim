package tr.sinavtakip.core

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TR = Locale.forLanguageTag("tr-TR")
private val FULL = DateTimeFormatter.ofPattern("d MMMM yyyy", TR)
private val SHORT = DateTimeFormatter.ofPattern("d MMM", TR)

/** 28 Mart 2027 */
fun LocalDate.tr(): String = format(FULL)

/** 28 Mar */
fun LocalDate.trShort(): String = format(SHORT)

fun range(start: LocalDate?, end: LocalDate?): String? = when {
    start == null && end == null -> null
    start == null -> end!!.tr()
    end == null || end == start -> start.tr()
    else -> "${start.trShort()} – ${end.tr()}"
}

fun daysText(days: Long): String = when (days) {
    0L -> "Bugün"
    1L -> "Yarın"
    else -> "$days gün"
}

private val MONTH_YEAR = DateTimeFormatter.ofPattern("LLLL yyyy", TR)
private val MONTH_ABBR = DateTimeFormatter.ofPattern("LLL", TR)

/** Mart 2027 */
fun LocalDate.monthYear(): String = format(MONTH_YEAR).replaceFirstChar { it.titlecase(TR) }

/** MAR */
fun LocalDate.monthAbbr(): String = format(MONTH_ABBR).uppercase(TR).removeSuffix(".")
