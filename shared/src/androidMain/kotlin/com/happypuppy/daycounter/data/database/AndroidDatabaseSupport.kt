package com.happypuppy.daycounter.data.database

import androidx.room.migration.Migration
import kotlinx.datetime.toKotlinTimeZone
import java.time.ZoneId

/**
 * Android/JVM overload preserving existing [ZoneId]-based callers such as `Migration4To5Test`.
 */
fun migration4To5(zoneId: ZoneId): Migration = migration4To5(zoneId.toKotlinTimeZone())
