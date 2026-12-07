package com.happypuppy.daycounter.data.preferences

import com.happypuppy.daycounter.resources.Res
import com.happypuppy.daycounter.resources.date_format_default
import com.happypuppy.daycounter.resources.date_format_eu
import com.happypuppy.daycounter.resources.date_format_full
import com.happypuppy.daycounter.resources.date_format_iso
import com.happypuppy.daycounter.resources.date_format_system
import com.happypuppy.daycounter.resources.date_format_us
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource

val DateFormat.displayNameRes: StringResource
    get() = when (this) {
        DateFormat.SYSTEM -> Res.string.date_format_system
        DateFormat.DEFAULT -> Res.string.date_format_default
        DateFormat.US -> Res.string.date_format_us
        DateFormat.EU -> Res.string.date_format_eu
        DateFormat.ISO -> Res.string.date_format_iso
        DateFormat.FULL -> Res.string.date_format_full
    }

/**
 * Pure platform date formatter. [DateFormat.SYSTEM] uses the locale's medium date style;
 * every other option uses its fixed pattern with locale month names.
 */
expect fun formatDate(date: LocalDate, format: DateFormat): String
