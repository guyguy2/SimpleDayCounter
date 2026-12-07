package com.happypuppy.daycounter.util

import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.daysUntil

/**
 * Multiplatform signed calendar-day difference between [today] and [targetDate].
 * Positive when [targetDate] is in the future, negative when in the past, 0 for today.
 */
fun calculateDaysLeft(targetDate: LocalDate, today: LocalDate): Int =
    today.daysUntil(targetDate)

/**
 * Multiplatform equivalent of yearly recurrence calculation.
 * Returns the next occurrence on or after [today] matching the month and day of [date],
 * clamping Feb 29 to Feb 28 in non-leap years.
 */
fun nextYearlyOccurrence(date: LocalDate, today: LocalDate): LocalDate {
    if (date >= today) return date
    val thisYear = date.withClampedYear(today.year)
    return if (thisYear >= today) thisYear else date.withClampedYear(today.year + 1)
}

private fun LocalDate.withClampedYear(targetYear: Int): LocalDate {
    val clampedDay = if (month == Month.FEBRUARY && day == 29 && !isLeapYear(targetYear)) {
        28
    } else {
        day
    }
    return LocalDate(targetYear, month, clampedDay)
}

private fun isLeapYear(year: Int): Boolean =
    (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
