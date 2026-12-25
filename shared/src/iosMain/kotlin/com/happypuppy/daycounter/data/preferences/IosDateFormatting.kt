package com.happypuppy.daycounter.data.preferences

import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSDateComponents
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterMediumStyle
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSLocale
import platform.Foundation.NSLock
import platform.Foundation.NSTimeZone
import platform.Foundation.currentLocale
import platform.Foundation.localTimeZone
import platform.Foundation.localeIdentifier
import platform.Foundation.timeZoneWithAbbreviation

private val utcTimeZone: NSTimeZone =
    NSTimeZone.timeZoneWithAbbreviation("UTC") ?: NSTimeZone.localTimeZone

private val utcCalendar: NSCalendar =
    NSCalendar(calendarIdentifier = NSCalendarIdentifierGregorian).apply {
        timeZone = utcTimeZone
    }

private val formatterCacheLock = NSLock()
private val formatterCache = mutableMapOf<Pair<String, DateFormat>, NSDateFormatter>()

private fun cachedFormatter(locale: NSLocale, format: DateFormat): NSDateFormatter {
    val key = locale.localeIdentifier to format
    formatterCacheLock.lock()
    try {
        return formatterCache.getOrPut(key) {
            NSDateFormatter().apply {
                this.calendar = utcCalendar
                this.timeZone = utcTimeZone
                this.locale = locale
                when (val pattern = format.formatPattern) {
                    null -> {
                        dateStyle = NSDateFormatterMediumStyle
                        timeStyle = NSDateFormatterNoStyle
                    }
                    else -> {
                        dateFormat = pattern
                    }
                }
            }
        }
    } finally {
        formatterCacheLock.unlock()
    }
}

actual fun formatDate(date: LocalDate, format: DateFormat): String {
    val components = NSDateComponents().apply {
        year = date.year.toLong()
        month = date.month.number.toLong()
        day = date.day.toLong()
        hour = 12L
    }
    val nsDate = utcCalendar.dateFromComponents(components) ?: return date.toString()
    return cachedFormatter(NSLocale.currentLocale, format).stringFromDate(nsDate)
}
