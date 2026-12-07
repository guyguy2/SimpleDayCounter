package com.happypuppy.daycounter.util

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * Returns today's calendar [LocalDate] from [clock] in [timeZone].
 */
fun currentLocalDate(
    clock: Clock = Clock.System,
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): LocalDate = clock.now().toLocalDateTime(timeZone).date

/**
 * Returns the milliseconds from `now` (per [clock]) until the next local midnight (`00:00`) in
 * [timeZone], coerced to at least `1L`. Using [LocalDate.atStartOfDayIn] handles 23-hour
 * spring-forward and 25-hour fall-back DST days accurately.
 */
fun millisUntilNextMidnight(
    clock: Clock = Clock.System,
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): Long {
    val now = clock.now()
    val today = now.toLocalDateTime(timeZone).date
    val nextMidnight = today.plus(1, DateTimeUnit.DAY).atStartOfDayIn(timeZone)
    return (nextMidnight - now).inWholeMilliseconds.coerceAtLeast(1L)
}

/** Emits the new [LocalDate] each time [clock] crosses local midnight in [timeZone]. */
fun midnightDateFlow(
    clock: Clock = Clock.System,
    timeZone: () -> TimeZone = { TimeZone.currentSystemDefault() }
): Flow<LocalDate> = flow {
    while (currentCoroutineContext().isActive) {
        delay(millisUntilNextMidnight(clock, timeZone()))
        emit(currentLocalDate(clock, timeZone()))
    }
}
