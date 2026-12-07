package com.happypuppy.daycounter.data.preferences

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey

// DataStore for preferences
const val SETTINGS_DATASTORE_NAME = "settings"

// Preference keys
val THEME_KEY = stringPreferencesKey("app_theme")
val VIBRATE_KEY = booleanPreferencesKey("vibrate_enabled")
val DATE_FORMAT_KEY = stringPreferencesKey("date_format")
val CUSTOM_CATEGORIES_KEY = stringSetPreferencesKey("custom_categories")
val CATEGORIES_MIGRATED_TO_ROOM_KEY = booleanPreferencesKey("categories_migrated_to_room")
val DYNAMIC_COLOR_KEY = booleanPreferencesKey("dynamic_color")
val SORT_OPTION_KEY = stringPreferencesKey("sort_option")
val FILTER_OPTION_KEY = stringPreferencesKey("filter_option")
val FILTER_CATEGORY_KEY = stringPreferencesKey("filter_category")

// Theme options
enum class AppTheme(val value: String) {
    SYSTEM_DEFAULT("system_default"),
    LIGHT("light"),
    DARK("dark");

    /** Whether this choice renders dark, given whether the device is currently in dark mode. */
    fun isDark(systemDark: Boolean): Boolean = when (this) {
        SYSTEM_DEFAULT -> systemDark
        LIGHT -> false
        DARK -> true
    }

    companion object {
        fun fromString(value: String): AppTheme {
            return entries.find { it.value == value } ?: SYSTEM_DEFAULT
        }
    }
}
