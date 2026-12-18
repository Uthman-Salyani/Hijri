package com.example.hijricalendar.platform

import com.example.hijricalendar.data.HijriDate
import kotlinx.datetime.LocalDate

/**
 * Locale-aware Gregorian date and time formatting across platforms.
 */
expect object PlatformDateFormatter {
    /** Formats epoch milliseconds as locale medium date, e.g. "May 17, 2026". */
    fun formatMediumDate(epochMillis: Long): String

    /** Formats epoch milliseconds as short month and day, e.g. "May 17". */
    fun formatMonthDay(epochMillis: Long): String

    /** Formats a [LocalDate] as locale medium date, e.g. "May 17, 2026". */
    fun formatLocalDate(localDate: LocalDate): String

    /** Formats a [LocalDate] as short weekday + date, e.g. "Sun, May 17". */
    fun formatWeekdayAndDate(localDate: LocalDate): String
}
