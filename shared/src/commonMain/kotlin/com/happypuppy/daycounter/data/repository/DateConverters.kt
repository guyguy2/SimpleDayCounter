package com.happypuppy.daycounter.data.repository

import androidx.room.TypeConverter
import kotlinx.datetime.LocalDate

/**
 * Type converters to allow Room to persist ISO-8601 [LocalDate] strings identically across
 * Android and iOS without altering the v6 schema wire format.
 */
class DateConverters {
    @TypeConverter
    fun fromLocalDateString(value: String?): LocalDate? {
        return value?.let(LocalDate::parse)
    }

    @TypeConverter
    fun localDateToString(date: LocalDate?): String? {
        return date?.toString()
    }
}
