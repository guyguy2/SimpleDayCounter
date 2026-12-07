package com.happypuppy.daycounter.data.preferences

import android.content.Context
import androidx.annotation.StringRes
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.happypuppy.daycounter.R
import kotlinx.datetime.toJavaLocalDate
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Date
import java.util.Locale

// One instance per file per process: production passes this to DataStoreManager.
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = SETTINGS_DATASTORE_NAME)

@get:StringRes
val DateFormat.displayNameRes: Int
    get() = when (this) {
        DateFormat.SYSTEM -> R.string.date_format_system
        DateFormat.DEFAULT -> R.string.date_format_default
        DateFormat.US -> R.string.date_format_us
        DateFormat.EU -> R.string.date_format_eu
        DateFormat.ISO -> R.string.date_format_iso
        DateFormat.FULL -> R.string.date_format_full
    }

/**
 * Pure date formatter - no DataStore dependency (IMPROVEMENTS.md P1-1). [DateFormat.SYSTEM] uses
 * the locale's own medium date style; every other option is a fixed pattern with locale month names.
 */
fun formatDate(date: LocalDate, format: DateFormat, locale: Locale = Locale.getDefault()): String {
    val formatter = when (val pattern = format.formatPattern) {
        null -> DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
        else -> DateTimeFormatter.ofPattern(pattern, locale)
    }
    return formatter.format(date)
}

fun formatDate(date: kotlinx.datetime.LocalDate, format: DateFormat, locale: Locale = Locale.getDefault()): String =
    formatDate(date.toJavaLocalDate(), format, locale)

fun formatDate(date: Date, format: DateFormat, locale: Locale = Locale.getDefault()): String {
    val localDate = date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
    return formatDate(localDate, format, locale)
}
