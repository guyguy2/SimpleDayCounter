package com.happypuppy.daycounter

import com.happypuppy.daycounter.data.database.DEFAULT_CATEGORY_ID
import com.happypuppy.daycounter.data.database.Item
import com.happypuppy.daycounter.ui.screens.FilterOption
import com.happypuppy.daycounter.ui.screens.FilterState
import com.happypuppy.daycounter.ui.screens.SortOption
import com.happypuppy.daycounter.ui.screens.filterEvents
import com.happypuppy.daycounter.ui.screens.sortEvents
import com.happypuppy.daycounter.ui.screens.toEventUi
import com.happypuppy.daycounter.util.DayLabel
import com.happypuppy.daycounter.util.millisUntilNextMidnight
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

class SharedViewModelAndClockTest {

    @Test
    fun millisUntilNextMidnightComputesRemainingDay() {
        val zone = TimeZone.UTC
        val now = LocalDateTime(2026, 6, 15, 23, 0, 0).toInstant(zone)
        val clock = object : Clock {
            override fun now(): Instant = now
        }
        assertEquals(3_600_000L, millisUntilNextMidnight(clock, zone))
    }

    @Test
    fun itemToEventUiComputesYearlyRecurrenceAndSortsFilters() {
        val today = LocalDate(2026, 6, 15)
        val birthday = Item(
            id = 1,
            name = "Birthday",
            categoryId = DEFAULT_CATEGORY_ID,
            targetDate = LocalDate(2020, 6, 10),
            repeatsYearly = true
        ).toEventUi(today)
        val todayEvent = Item(
            id = 2,
            name = "Demo",
            categoryId = DEFAULT_CATEGORY_ID,
            targetDate = today,
            repeatsYearly = false
        ).toEventUi(today)

        assertEquals(LocalDate(2027, 6, 10), birthday.targetDate)
        assertEquals(7, birthday.years)
        assertEquals(DayLabel.Today, todayEvent.dayLabel)

        val all = listOf(birthday, todayEvent)
        assertEquals(listOf(todayEvent), filterEvents(all, FilterState(FilterOption.TODAY)))
        assertEquals(listOf(birthday, todayEvent), sortEvents(all, SortOption.NAME_ASC))
    }
}
