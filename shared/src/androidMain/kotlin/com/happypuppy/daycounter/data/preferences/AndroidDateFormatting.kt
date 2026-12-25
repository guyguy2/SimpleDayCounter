package com.happypuppy.daycounter.data.preferences

import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

private val formatterCache = ConcurrentHashMap<Pair<DateFormat, Locale>, DateTimeFormatter>()

private fun cachedFormatter(format: DateFormat, locale: Locale): DateTimeFormatter =
    formatterCache.computeIfAbsent(format to locale) { (fmt, loc) ->
        when (val pattern = fmt.formatPattern) {
            null -> DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(loc)
            else -> DateTimeFormatter.ofPattern(pattern, loc)
        }
    }

actual fun formatDate(date: LocalDate, format: DateFormat): String =
    formatDate(date.toJavaLocalDate(), format, Locale.getDefault())

fun formatDate(
    date: LocalDate,
    format: DateFormat,
    locale: Locale = Locale.getDefault()
): String = formatDate(date.toJavaLocalDate(), format, locale)

fun formatDate(
    date: java.time.LocalDate,
    format: DateFormat,
    locale: Locale = Locale.getDefault()
): String = cachedFormatter(format, locale).format(date)

fun formatDate(
    date: Date,
    format: DateFormat,
    locale: Locale = Locale.getDefault()
): String {
    val localDate = date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
    return formatDate(localDate, format, locale)
}
