package com.example.hijricalendar.platform

import com.example.hijricalendar.data.HijriDate

/**
 * Platform bridge for scheduling daily sunset transitions and day-29 moon-sighting notifications.
 */
expect object PlatformCalendarScheduler {
    /**
     * Schedules (or re-schedules) the next sunset alarm / upcoming day-29 moon-sighting notification
     * based on the persisted anchor and sunset configuration.
     */
    fun scheduleDailySunset(
        anchor: HijriDate?,
        anchorTimestamp: Long?,
        sunsetHour: Int,
        sunsetMinute: Int,
        needsConfirmation: Boolean,
        highReliabilityMode: Boolean,
    )

    /** Cancels any pending scheduled sunset alarm or pre-scheduled moon-sighting notification. */
    fun cancelScheduledAlarms()

    /** Shows the 29th-day moon-sighting notification immediately (used when sunset arrives). */
    fun showMoonSightingNotification(date: HijriDate)

    /** Dismisses any active 29th-day moon-sighting notification once resolved. */
    fun dismissMoonSightingNotification()
}
