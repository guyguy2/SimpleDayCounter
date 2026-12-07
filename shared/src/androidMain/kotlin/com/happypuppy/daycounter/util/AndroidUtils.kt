package com.happypuppy.daycounter.util

import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toKotlinLocalDate
import java.text.BreakIterator
import java.time.LocalDate
import java.util.Locale

actual fun isSingleGrapheme(text: String): Boolean {
    if (text.isEmpty()) return true
    val iterator = BreakIterator.getCharacterInstance(Locale.ROOT)
    iterator.setText(text)
    val firstEnd = iterator.next()
    return firstEnd != BreakIterator.DONE && iterator.next() == BreakIterator.DONE
}

// JVM/Android compatibility overloads for existing unit tests using java.time.LocalDate.
fun calculateDaysLeft(
    targetDate: LocalDate,
    today: LocalDate = LocalDate.now()
): Int = calculateDaysLeft(targetDate.toKotlinLocalDate(), today.toKotlinLocalDate())

fun nextYearlyOccurrence(date: LocalDate, today: LocalDate): LocalDate =
    nextYearlyOccurrence(date.toKotlinLocalDate(), today.toKotlinLocalDate()).toJavaLocalDate()

fun localDateToUtcPickerMillis(date: LocalDate): Long =
    localDateToUtcPickerMillis(date.toKotlinLocalDate())
