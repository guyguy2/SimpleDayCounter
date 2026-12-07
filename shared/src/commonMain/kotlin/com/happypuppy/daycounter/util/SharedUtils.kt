package com.happypuppy.daycounter.util

import androidx.compose.ui.graphics.Color
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Converts a [LocalDate] into UTC midnight milliseconds for Material3's `DatePicker`
 * (`initialSelectedDateMillis`).
 */
fun localDateToUtcPickerMillis(date: LocalDate): Long =
    date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

/**
 * Converts a UTC midnight millisecond timestamp from Material3's `DatePicker` into a [LocalDate].
 */
fun utcPickerMillisToLocalDate(utcMillis: Long): LocalDate =
    Instant.fromEpochMilliseconds(utcMillis).toLocalDateTime(TimeZone.UTC).date

/**
 * Returns true if [text] is empty or contains exactly one user-perceived grapheme cluster
 * (supporting variation-selector emojis, flags, skin-tone modifiers, and ZWJ sequences).
 */
expect fun isSingleGrapheme(text: String): Boolean

fun isColorBright(color: Color): Boolean {
    // Perceived brightness formula: (0.299*R + 0.587*G + 0.114*B)
    val brightness = (0.299f * color.red + 0.587f * color.green + 0.114f * color.blue)
    return brightness > 0.5f
}
