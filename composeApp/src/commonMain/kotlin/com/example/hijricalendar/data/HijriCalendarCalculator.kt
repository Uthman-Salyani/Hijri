package com.example.hijricalendar.data

import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/**
 * Pure, deterministic sunset-boundary Hijri calendar engine and astronomical/tabular converter.
 *
 * All calculations use `kotlinx-datetime` in `commonMain` so Android, iOS, and widgets
 * compute identical results across timezones and DST transitions.
 */
object HijriCalendarCalculator {

    data class CalendarResult(
        val date: HijriDate,
        val needsConfirmation: Boolean,
        val pendingSinceTimestamp: Long? = null,
    )

    /**
     * Returns the epoch milliseconds of the first sunset boundary strictly after [instantMillis]
     * in [timeZone].
     */
    fun nextSunsetBoundaryAfter(
        instantMillis: Long,
        sunsetHour: Int,
        sunsetMinute: Int,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
    ): Long {
        val clampedHour = sunsetHour.coerceIn(0, 23)
        val clampedMinute = sunsetMinute.coerceIn(0, 59)
        val instant = Instant.fromEpochMilliseconds(instantMillis)
        val localDate = instant.toLocalDateTime(timeZone).date
        val sunsetTime = LocalTime(clampedHour, clampedMinute, 0, 0)

        val todaySunsetMillis = LocalDateTime(localDate, sunsetTime)
            .toInstant(timeZone)
            .toEpochMilliseconds()

        if (todaySunsetMillis > instantMillis) {
            return todaySunsetMillis
        }

        val tomorrowDate = localDate.plus(1, DateTimeUnit.DAY)
        return LocalDateTime(tomorrowDate, sunsetTime)
            .toInstant(timeZone)
            .toEpochMilliseconds()
    }

    /**
     * Walks forward sunset boundary by sunset boundary from [anchorTimestamp] to [nowMillis]:
     * - Days 1..28 auto-increment by 1 at each sunset boundary.
     * - Day 29 pauses when its sunset boundary is crossed and returns `needsConfirmation = true`
     *   along with [CalendarResult.pendingSinceTimestamp].
     * - Day 30 auto-rolls to day 1 of the next month (wrapping 12 -> 1 and incrementing year).
     */
    fun calculateCurrentDate(
        anchor: HijriDate,
        anchorTimestamp: Long,
        sunsetHour: Int,
        sunsetMinute: Int,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
    ): CalendarResult {
        if (!anchor.isValid() || nowMillis <= anchorTimestamp) {
            return CalendarResult(date = anchor, needsConfirmation = false)
        }

        var current = anchor
        var cursor = anchorTimestamp
        var steps = 0

        // Cap iterations (~11 years of daily transitions) to guard against malformed timestamps.
        while (steps < 4000) {
            steps++
            val nextSunset = nextSunsetBoundaryAfter(
                instantMillis = cursor,
                sunsetHour = sunsetHour,
                sunsetMinute = sunsetMinute,
                timeZone = timeZone,
            )
            if (nextSunset > nowMillis) {
                return CalendarResult(date = current, needsConfirmation = false)
            }

            when {
                current.day in 1..28 -> {
                    current = current.copy(day = current.day + 1)
                    cursor = nextSunset
                }
                current.day == 29 -> {
                    return CalendarResult(
                        date = current,
                        needsConfirmation = true,
                        pendingSinceTimestamp = nextSunset,
                    )
                }
                else -> {
                    current = current.nextMonthStart()
                    cursor = nextSunset
                }
            }
        }

        return CalendarResult(date = current, needsConfirmation = false)
    }

    /**
     * Computes the exact upcoming day-29 sunset timestamp (in epoch milliseconds) from the current
     * anchor state. Returns `null` if [anchor] is invalid or if day-29 confirmation is already pending.
     *
     * Used on iOS to pre-schedule the exact `UNCalendarNotificationTrigger` because iOS does not
     * wake apps silently on daily local notifications.
     */
    fun nextDay29SunsetTimestamp(
        anchor: HijriDate,
        anchorTimestamp: Long,
        sunsetHour: Int,
        sunsetMinute: Int,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
    ): Long? {
        if (!anchor.isValid()) return null

        val current = calculateCurrentDate(
            anchor = anchor,
            anchorTimestamp = anchorTimestamp,
            sunsetHour = sunsetHour,
            sunsetMinute = sunsetMinute,
            nowMillis = nowMillis,
            timeZone = timeZone,
        )
        if (current.needsConfirmation) return null

        var simulatedDate = current.date
        var cursor = maxOf(anchorTimestamp, nowMillis)
        var steps = 0

        while (steps < 60) {
            steps++
            val nextSunset = nextSunsetBoundaryAfter(
                instantMillis = cursor,
                sunsetHour = sunsetHour,
                sunsetMinute = sunsetMinute,
                timeZone = timeZone,
            )
            when {
                simulatedDate.day in 1..28 -> {
                    simulatedDate = simulatedDate.copy(day = simulatedDate.day + 1)
                    cursor = nextSunset
                }
                simulatedDate.day == 29 -> {
                    return nextSunset
                }
                else -> {
                    simulatedDate = simulatedDate.nextMonthStart()
                    cursor = nextSunset
                }
            }
        }
        return null
    }

    /**
     * Astronomical/tabular Hijri estimate for any Gregorian [LocalDate] using the standard
     * Kuwaiti/Civil tabular Islamic algorithm. Clearly distinct from the user's moon-sighting anchor.
     */
    fun gregorianToTabularHijri(date: LocalDate): HijriDate {
        val jd = gregorianToJulianDay(date.year, date.monthNumber, date.dayOfMonth)
        val l0 = jd - 1948440 + 10632
        val n = (l0 - 1) / 10631
        var l = l0 - 10631 * n + 354
        val j = ((10985 - l) / 5316) * ((50 * l) / 17719) + (l / 5670) * ((43 * l) / 15238)
        l = l - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
        val month = (24 * l) / 709
        val day = l - (709 * month) / 24
        val year = 30 * n + j - 30
        return HijriDate(day = day, month = month, year = year)
    }

    /**
     * Converts a tabular Hijri date to an estimated Gregorian [LocalDate].
     */
    fun tabularHijriToGregorian(hijri: HijriDate): LocalDate {
        val jd = ((11 * hijri.year + 3) / 30) +
            354 * hijri.year +
            30 * hijri.month -
            ((hijri.month - 1) / 2) +
            hijri.day + 1948440 - 385
        return julianDayToGregorian(jd)
    }

    /**
     * Returns the tabular month length (29 or 30 days) for an estimated Hijri month.
     * Odd months (1, 3, 5, 7, 9, 11) have 30 days; even months have 29 days, except
     * month 12 in a tabular leap year which has 30 days.
     */
    fun tabularMonthLength(month: Int, year: Int): Int {
        if (month % 2 == 1) return 30
        if (month == 12 && isTabularLeapYear(year)) return 30
        return 29
    }

    fun isTabularLeapYear(year: Int): Boolean = ((11 * year + 14) % 30) < 11

    /**
     * Computes the Gregorian [LocalDate] for day 1 of a target Hijri `(month, year)` when
     * anchored to the user's active [currentHijriDate] on [todayGregorian].
     */
    fun gregorianForDayInMonth(
        targetDay: Int,
        targetMonth: Int,
        targetYear: Int,
        currentHijriDate: HijriDate?,
        todayGregorian: LocalDate,
    ): LocalDate {
        if (currentHijriDate == null || !currentHijriDate.isValid()) {
            return tabularHijriToGregorian(HijriDate(targetDay, targetMonth, targetYear))
        }
        // Align anchor day in the tabular timeline to todayGregorian, then offset cleanly.
        val anchorTabularGregorian = tabularHijriToGregorian(currentHijriDate)
        val driftDays = anchorTabularGregorian.daysUntil(todayGregorian)
        val targetTabularGregorian = tabularHijriToGregorian(
            HijriDate(targetDay, targetMonth, targetYear)
        )
        return targetTabularGregorian.plus(driftDays, DateTimeUnit.DAY)
    }

    private fun gregorianToJulianDay(year: Int, month: Int, day: Int): Int {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        return day + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
    }

    private fun julianDayToGregorian(jd: Int): LocalDate {
        val a = jd + 32044
        val b = (4 * a + 3) / 146097
        val c = a - (146097 * b) / 4
        val d = (4 * c + 3) / 1461
        val e = c - (1461 * d) / 4
        val m = (5 * e + 2) / 153
        val day = e - (153 * m + 2) / 5 + 1
        val month = m + 3 - 12 * (m / 10)
        val year = 100 * b + d - 4800 + (m / 10)
        return LocalDate(year = year, monthNumber = month, dayOfMonth = day)
    }
}
