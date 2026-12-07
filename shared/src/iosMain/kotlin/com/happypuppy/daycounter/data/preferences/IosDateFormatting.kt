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
import platform.Foundation.NSTimeZone
import platform.Foundation.currentLocale
import platform.Foundation.localTimeZone
import platform.Foundation.timeZoneWithAbbreviation

actual fun formatDate(date: LocalDate, format: DateFormat): String {
    val calendar = NSCalendar(calendarIdentifier = NSCalendarIdentifierGregorian)
    val utc = NSTimeZone.timeZoneWithAbbreviation("UTC") ?: NSTimeZone.localTimeZone
    calendar.timeZone = utc

    val components = NSDateComponents().apply {
        year = date.year.toLong()
        month = date.month.number.toLong()
        day = date.day.toLong()
        hour = 12L
    }
    val nsDate = calendar.dateFromComponents(components) ?: return date.toString()

    val formatter = NSDateFormatter().apply {
        this.calendar = calendar
        this.timeZone = utc
        this.locale = NSLocale.currentLocale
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
    return formatter.stringFromDate(nsDate)
}
