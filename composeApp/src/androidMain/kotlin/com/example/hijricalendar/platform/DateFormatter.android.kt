package com.example.hijricalendar.platform

import kotlinx.datetime.LocalDate
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

actual object PlatformDateFormatter {

    actual fun formatMediumDate(epochMillis: Long): String {
        val localDate = Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        return localDate.format(
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault())
        )
    }

    actual fun formatMonthDay(epochMillis: Long): String {
        val localDate = Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        return localDate.format(
            DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
        )
    }

    actual fun formatLocalDate(localDate: LocalDate): String {
        val javaDate = java.time.LocalDate.of(
            localDate.year,
            localDate.monthNumber,
            localDate.dayOfMonth,
        )
        return javaDate.format(
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault())
        )
    }

    actual fun formatWeekdayAndDate(localDate: LocalDate): String {
        val javaDate = java.time.LocalDate.of(
            localDate.year,
            localDate.monthNumber,
            localDate.dayOfMonth,
        )
        return javaDate.format(
            DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault())
        )
    }
}
