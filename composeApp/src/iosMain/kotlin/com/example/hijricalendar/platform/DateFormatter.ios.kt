package com.example.hijricalendar.platform

import kotlinx.datetime.LocalDate
import platform.Foundation.NSCalendar
import platform.Foundation.NSDate
import platform.Foundation.NSDateComponents
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterMediumStyle
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.dateWithTimeIntervalSince1970

actual object PlatformDateFormatter {

    actual fun formatMediumDate(epochMillis: Long): String {
        val date = NSDate.dateWithTimeIntervalSince1970(epochMillis / 1000.0)
        val formatter = NSDateFormatter().apply {
            dateStyle = NSDateFormatterMediumStyle
            timeStyle = NSDateFormatterNoStyle
            locale = NSLocale.currentLocale
        }
        return formatter.stringFromDate(date)
    }

    actual fun formatMonthDay(epochMillis: Long): String {
        val date = NSDate.dateWithTimeIntervalSince1970(epochMillis / 1000.0)
        val formatter = NSDateFormatter().apply {
            setLocalizedDateFormatFromTemplate("MMMd")
            locale = NSLocale.currentLocale
        }
        return formatter.stringFromDate(date)
    }

    actual fun formatLocalDate(localDate: LocalDate): String {
        val date = localDateToNsDate(localDate) ?: return localDate.toString()
        val formatter = NSDateFormatter().apply {
            dateStyle = NSDateFormatterMediumStyle
            timeStyle = NSDateFormatterNoStyle
            locale = NSLocale.currentLocale
        }
        return formatter.stringFromDate(date)
    }

    actual fun formatWeekdayAndDate(localDate: LocalDate): String {
        val date = localDateToNsDate(localDate) ?: return localDate.toString()
        val formatter = NSDateFormatter().apply {
            setLocalizedDateFormatFromTemplate("EEEMMMdyyyy")
            locale = NSLocale.currentLocale
        }
        return formatter.stringFromDate(date)
    }

    private fun localDateToNsDate(localDate: LocalDate): NSDate? {
        val components = NSDateComponents().apply {
            year = localDate.year.toLong()
            month = localDate.monthNumber.toLong()
            day = localDate.dayOfMonth.toLong()
            hour = 12
        }
        return NSCalendar.currentCalendar.dateFromComponents(components)
    }
}
