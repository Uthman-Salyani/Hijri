package com.example.hijricalendar.platform

import com.example.hijricalendar.data.CalendarRepository
import com.example.hijricalendar.data.HijriCalendarCalculator
import com.example.hijricalendar.data.HijriDate
import com.example.hijricalendar.data.HijriMonths
import com.example.hijricalendar.data.SunsetCalculator
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

data class IosWidgetSnapshot(
    val hasDate: Boolean,
    val arabicMonth: String,
    val arabicDay: String,
    val hijriMonthDay: String,
    val hijriYear: String,
    val needsConfirmation: Boolean,
    val nextSunsetEpochSeconds: Double?,
)

/**
 * Exposes shared KMP date calculation and notification actions to Swift (`iosApp` and `HijriWidgetExtension`).
 */
object IosWidgetBridge {

    fun snapshotAt(epochSeconds: Double): IosWidgetSnapshot {
        val nowMillis = (epochSeconds * 1000.0).toLong()
        val settings = createCalendarSettings()
        val tz = TimeZone.currentSystemDefault()

        val hasAnchor = settings.hasKey(CalendarRepository.KEY_ANCHOR_DAY) &&
            settings.hasKey(CalendarRepository.KEY_ANCHOR_MONTH) &&
            settings.hasKey(CalendarRepository.KEY_ANCHOR_YEAR)
        val anchor = if (hasAnchor) {
            HijriDate(
                day = settings.getInt(CalendarRepository.KEY_ANCHOR_DAY, 0),
                month = settings.getInt(CalendarRepository.KEY_ANCHOR_MONTH, 0),
                year = settings.getInt(CalendarRepository.KEY_ANCHOR_YEAR, 0),
            ).takeIf { it.isValid() }
        } else {
            null
        }
        val anchorTs = settings.getLong(CalendarRepository.KEY_ANCHOR_TIMESTAMP, -1L)
            .takeIf { it > 0L }

        var sunsetHour = settings.getInt(CalendarRepository.KEY_SUNSET_HOUR, -1)
        var sunsetMinute = settings.getInt(CalendarRepository.KEY_SUNSET_MINUTE, -1)
        val autoSunset = settings.getBoolean(CalendarRepository.KEY_AUTO_SUNSET, false)
        if (autoSunset &&
            settings.hasKey(CalendarRepository.KEY_LATITUDE) &&
            settings.hasKey(CalendarRepository.KEY_LONGITUDE)
        ) {
            val today = Instant.fromEpochMilliseconds(nowMillis).toLocalDateTime(tz).date
            val computed = SunsetCalculator.calculateSunset(
                date = today,
                latitude = settings.getDouble(CalendarRepository.KEY_LATITUDE, 0.0),
                longitude = settings.getDouble(CalendarRepository.KEY_LONGITUDE, 0.0),
                timeZone = tz,
            )
            if (computed != null) {
                sunsetHour = computed.first
                sunsetMinute = computed.second
            }
        }

        val hasSunset = sunsetHour in 0..23 && sunsetMinute in 0..59
        val nextSunsetSec = if (hasSunset) {
            HijriCalendarCalculator.nextSunsetBoundaryAfter(
                instantMillis = nowMillis,
                sunsetHour = sunsetHour,
                sunsetMinute = sunsetMinute,
                timeZone = tz,
            ) / 1000.0
        } else {
            null
        }

        if (anchor == null || anchorTs == null) {
            return IosWidgetSnapshot(
                hasDate = false,
                arabicMonth = "التقويم الهجري",
                arabicDay = "—",
                hijriMonthDay = "",
                hijriYear = "",
                needsConfirmation = false,
                nextSunsetEpochSeconds = nextSunsetSec,
            )
        }

        val result = if (hasSunset) {
            HijriCalendarCalculator.calculateCurrentDate(
                anchor = anchor,
                anchorTimestamp = anchorTs,
                sunsetHour = sunsetHour,
                sunsetMinute = sunsetMinute,
                nowMillis = nowMillis,
                timeZone = tz,
            )
        } else {
            HijriCalendarCalculator.CalendarResult(
                date = anchor,
                needsConfirmation = settings.getBoolean(CalendarRepository.KEY_PENDING_CONFIRMATION, false) &&
                    anchor.day == 29,
            )
        }

        return IosWidgetSnapshot(
            hasDate = true,
            arabicMonth = HijriMonths.arabicName(result.date.month),
            arabicDay = HijriMonths.toArabicNumerals(result.date.day),
            hijriMonthDay = result.date.monthAndDayLabel(),
            hijriYear = result.date.yearLabel(),
            needsConfirmation = result.needsConfirmation,
            nextSunsetEpochSeconds = nextSunsetSec,
        )
    }

    fun handleNotificationAction(actionIdentifier: String) {
        when (actionIdentifier) {
            PlatformCalendarScheduler.ACTION_CONFIRM_DAY_30 -> {
                CalendarRepository.shared.confirmDay30()
            }
            PlatformCalendarScheduler.ACTION_CONFIRM_NEW_MONTH -> {
                CalendarRepository.shared.confirmNewMonth()
            }
        }
    }
}
