package com.happypuppy.daycounter.util

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit tests for [localDateToUtcPickerMillis] and [utcPickerMillisToLocalDate] across
 * standard, leap, and year-boundary dates.
 */
class DatePickerConversionTest {

    private fun expectedUtcMidnight(year: Int, month: Int, day: Int): Long =
        LocalDate(year, month, day).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

    @Test
    fun `localDateToUtcPickerMillis converts LocalDate to UTC midnight millis`() {
        assertEquals(
            expectedUtcMidnight(2026, 11, 22),
            localDateToUtcPickerMillis(LocalDate(2026, 11, 22))
        )
        assertEquals(
            expectedUtcMidnight(2026, 12, 31),
            localDateToUtcPickerMillis(LocalDate(2026, 12, 31))
        )
    }

    @Test
    fun `utcPickerMillisToLocalDate restores exact UTC calendar date`() {
        val utcMillis = expectedUtcMidnight(2026, 7, 4)
        assertEquals(LocalDate(2026, 7, 4), utcPickerMillisToLocalDate(utcMillis))
    }

    @Test
    fun `round trip preserves calendar date across leap and DST dates`() {
        val samples = listOf(
            LocalDate(2024, 2, 29),
            LocalDate(2026, 3, 8),
            LocalDate(2026, 11, 1),
            LocalDate(2027, 1, 1)
        )
        for (original in samples) {
            val pickerMillis = localDateToUtcPickerMillis(original)
            val restored = utcPickerMillisToLocalDate(pickerMillis)
            assertEquals(original, restored)
        }
    }
}
