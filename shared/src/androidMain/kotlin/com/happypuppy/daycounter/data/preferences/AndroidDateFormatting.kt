package com.happypuppy.daycounter.data.preferences

import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Date
import java.util.Locale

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
): String {
    val formatter = when (val pattern = format.formatPattern) {
        null -> DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
        else -> DateTimeFormatter.ofPattern(pattern, locale)
    }
    return formatter.format(date)
}

fun formatDate(
    date: Date,
    format: DateFormat,
    locale: Locale = Locale.getDefault()
): String {
    val localDate = date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
    return formatDate(localDate, format, locale)
}
