package com.happypuppy.daycounter

import com.happypuppy.daycounter.data.preferences.AppTheme
import com.happypuppy.daycounter.data.preferences.SETTINGS_DATASTORE_NAME
import com.happypuppy.daycounter.data.preferences.THEME_KEY
import com.happypuppy.daycounter.navigation.Screen
import com.happypuppy.daycounter.util.DayLabel
import com.happypuppy.daycounter.util.calculateDaysLeft
import com.happypuppy.daycounter.util.dayLabelFor
import com.happypuppy.daycounter.util.nextYearlyOccurrence
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SharedDomainTest {

    @Test
    fun dayLabelMapsSignedDayCounts() {
        assertEquals(DayLabel.Today, dayLabelFor(0))
        assertEquals(DayLabel.Left(5), dayLabelFor(5))
        assertEquals(DayLabel.Past(3), dayLabelFor(-3))
    }

    @Test
    fun appThemeResolvesDarkModeAndRoundTrips() {
        assertFalse(AppTheme.SYSTEM_DEFAULT.isDark(systemDark = false))
        assertTrue(AppTheme.SYSTEM_DEFAULT.isDark(systemDark = true))
        assertFalse(AppTheme.LIGHT.isDark(systemDark = true))
        assertTrue(AppTheme.DARK.isDark(systemDark = false))

        AppTheme.entries.forEach { theme ->
            assertEquals(theme, AppTheme.fromString(theme.value))
        }
        assertEquals("settings", SETTINGS_DATASTORE_NAME)
        assertEquals("app_theme", THEME_KEY.name)
    }

    @Test
    fun navigationRoutesSerializeAndDeserialize() {
        val mainEncoded = Json.encodeToString(Screen.Main.serializer(), Screen.Main)
        assertEquals(Screen.Main, Json.decodeFromString(Screen.Main.serializer(), mainEncoded))

        val settingsEncoded = Json.encodeToString(Screen.Settings.serializer(), Screen.Settings)
        assertEquals(Screen.Settings, Json.decodeFromString(Screen.Settings.serializer(), settingsEncoded))

        val catEncoded = Json.encodeToString(Screen.CategoryManagement.serializer(), Screen.CategoryManagement)
        assertEquals(
            Screen.CategoryManagement,
            Json.decodeFromString(Screen.CategoryManagement.serializer(), catEncoded),
        )
    }

    @Test
    fun sharedDateMathComputesDaysLeftAndClampsLeapDay() {
        val today = LocalDate(2026, 3, 1)
        assertEquals(0, calculateDaysLeft(LocalDate(2026, 3, 1), today))
        assertEquals(10, calculateDaysLeft(LocalDate(2026, 3, 11), today))
        assertEquals(-1, calculateDaysLeft(LocalDate(2026, 2, 28), today))

        // Feb 29 target clamps to Feb 28 in non-leap year 2027, stays Feb 29 in leap year 2028.
        val leapBirthday = LocalDate(2020, 2, 29)
        assertEquals(LocalDate(2027, 2, 28), nextYearlyOccurrence(leapBirthday, LocalDate(2026, 3, 1)))
        assertEquals(LocalDate(2028, 2, 29), nextYearlyOccurrence(leapBirthday, LocalDate(2027, 3, 1)))
    }
}
