package com.example.hijricalendar.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HijriCalendarCalculatorTest {

    private val utc = TimeZone.UTC
    private val ny = TimeZone.of("America/New_York")

    private fun instantMillis(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        tz: TimeZone = utc,
    ): Long = LocalDateTime(LocalDate(year, month, day), LocalTime(hour, minute))
        .toInstant(tz)
        .toEpochMilliseconds()

    @Test
    fun anchorBeforeSunsetAdvancesAtSameDaySunset() {
        val anchor = HijriDate(10, 7, 1447)
        val anchorTs = instantMillis(2026, 1, 1, 15, 0) // 3:00 PM
        val beforeSunset = instantMillis(2026, 1, 1, 17, 59)
        val atSunset = instantMillis(2026, 1, 1, 18, 0)

        val beforeRes = HijriCalendarCalculator.calculateCurrentDate(
            anchor = anchor,
            anchorTimestamp = anchorTs,
            sunsetHour = 18,
            sunsetMinute = 0,
            nowMillis = beforeSunset,
            timeZone = utc,
        )
        assertEquals(HijriDate(10, 7, 1447), beforeRes.date)
        assertFalse(beforeRes.needsConfirmation)

        val atRes = HijriCalendarCalculator.calculateCurrentDate(
            anchor = anchor,
            anchorTimestamp = anchorTs,
            sunsetHour = 18,
            sunsetMinute = 0,
            nowMillis = atSunset,
            timeZone = utc,
        )
        assertEquals(HijriDate(11, 7, 1447), atRes.date)
        assertFalse(atRes.needsConfirmation)
    }

    @Test
    fun anchorAfterSunsetDoesNotAdvanceAgainSameEvening() {
        val anchor = HijriDate(10, 7, 1447)
        val anchorTs = instantMillis(2026, 1, 1, 19, 0) // 7:00 PM, after 6:00 PM sunset
        val sameNight = instantMillis(2026, 1, 1, 23, 30)
        val nextDayAfterSunset = instantMillis(2026, 1, 2, 18, 5)

        val sameNightRes = HijriCalendarCalculator.calculateCurrentDate(
            anchor = anchor,
            anchorTimestamp = anchorTs,
            sunsetHour = 18,
            sunsetMinute = 0,
            nowMillis = sameNight,
            timeZone = utc,
        )
        assertEquals(HijriDate(10, 7, 1447), sameNightRes.date)

        val nextDayRes = HijriCalendarCalculator.calculateCurrentDate(
            anchor = anchor,
            anchorTimestamp = anchorTs,
            sunsetHour = 18,
            sunsetMinute = 0,
            nowMillis = nextDayAfterSunset,
            timeZone = utc,
        )
        assertEquals(HijriDate(11, 7, 1447), nextDayRes.date)
    }

    @Test
    fun days1To28AutoIncrementAcrossMultipleSunsets() {
        val anchor = HijriDate(1, 9, 1447)
        val anchorTs = instantMillis(2026, 2, 1, 10, 0) // Before 18:00 sunset
        // 27 sunsets later (Feb 1..Feb 27 sunsets = 27 transitions -> day 28)
        val day28Afternoon = instantMillis(2026, 2, 28, 12, 0)

        val result = HijriCalendarCalculator.calculateCurrentDate(
            anchor = anchor,
            anchorTimestamp = anchorTs,
            sunsetHour = 18,
            sunsetMinute = 0,
            nowMillis = day28Afternoon,
            timeZone = utc,
        )
        assertEquals(HijriDate(28, 9, 1447), result.date)
        assertFalse(result.needsConfirmation)
    }

    @Test
    fun day29FreezesAtSunsetWithPendingSinceTimestampEvenDaysLater() {
        val anchor = HijriDate(28, 9, 1447)
        val anchorTs = instantMillis(2026, 2, 28, 12, 0)

        // After Feb 28 18:00 -> Day 29 begins (needsConfirmation is still false during Day 29!)
        val duringDay29 = instantMillis(2026, 3, 1, 14, 0)
        val day29Res = HijriCalendarCalculator.calculateCurrentDate(
            anchor = anchor,
            anchorTimestamp = anchorTs,
            sunsetHour = 18,
            sunsetMinute = 0,
            nowMillis = duringDay29,
            timeZone = utc,
        )
        assertEquals(HijriDate(29, 9, 1447), day29Res.date)
        assertFalse(day29Res.needsConfirmation)

        // After Mar 1 18:00 -> Day 29 sunset crossed -> pauses at Day 29 with needsConfirmation = true
        val expectedPendingSince = instantMillis(2026, 3, 1, 18, 0)
        val fourDaysLater = instantMillis(2026, 3, 5, 10, 0)
        val frozenRes = HijriCalendarCalculator.calculateCurrentDate(
            anchor = anchor,
            anchorTimestamp = anchorTs,
            sunsetHour = 18,
            sunsetMinute = 0,
            nowMillis = fourDaysLater,
            timeZone = utc,
        )
        assertEquals(HijriDate(29, 9, 1447), frozenRes.date)
        assertTrue(frozenRes.needsConfirmation)
        assertEquals(expectedPendingSince, frozenRes.pendingSinceTimestamp)
    }

    @Test
    fun day30AutoRollsToDay1OfNextMonthAndWrapsYearOnMonth12() {
        // Regular month rollover
        val anchor30 = HijriDate(30, 7, 1447)
        val anchorTs = instantMillis(2026, 1, 20, 12, 0)
        val afterSunset = instantMillis(2026, 1, 20, 18, 1)

        val nextMonthRes = HijriCalendarCalculator.calculateCurrentDate(
            anchor = anchor30,
            anchorTimestamp = anchorTs,
            sunsetHour = 18,
            sunsetMinute = 0,
            nowMillis = afterSunset,
            timeZone = utc,
        )
        assertEquals(HijriDate(1, 8, 1447), nextMonthRes.date)
        assertFalse(nextMonthRes.needsConfirmation)

        // Month 12 -> Month 1 & year + 1 wrap
        val dhuAlHijjah30 = HijriDate(30, 12, 1447)
        val newYearRes = HijriCalendarCalculator.calculateCurrentDate(
            anchor = dhuAlHijjah30,
            anchorTimestamp = anchorTs,
            sunsetHour = 18,
            sunsetMinute = 0,
            nowMillis = afterSunset,
            timeZone = utc,
        )
        assertEquals(HijriDate(1, 1, 1448), newYearRes.date)
        assertFalse(newYearRes.needsConfirmation)
    }

    @Test
    fun dstSpringForwardAndFallBackTransitionsPreserveDailySunsetProgression() {
        // 2026 US DST spring forward in America/New_York is Sunday, March 8, 2026
        val anchor = HijriDate(18, 9, 1447)
        val beforeDstTs = instantMillis(2026, 3, 7, 12, 0, ny) // EST (-5)
        val afterDstTs = instantMillis(2026, 3, 9, 20, 0, ny) // EDT (-4), crossed Mar 7, 8, 9 sunsets (3 sunsets)

        val springRes = HijriCalendarCalculator.calculateCurrentDate(
            anchor = anchor,
            anchorTimestamp = beforeDstTs,
            sunsetHour = 18,
            sunsetMinute = 50,
            nowMillis = afterDstTs,
            timeZone = ny,
        )
        assertEquals(HijriDate(21, 9, 1447), springRes.date)

        // 2026 US DST fall back in America/New_York is Sunday, November 1, 2026
        val fallBefore = instantMillis(2026, 10, 31, 12, 0, ny)
        val fallAfter = instantMillis(2026, 11, 2, 20, 0, ny) // Crossed Oct 31, Nov 1, Nov 2 sunsets (3 sunsets)
        val fallRes = HijriCalendarCalculator.calculateCurrentDate(
            anchor = HijriDate(20, 5, 1448),
            anchorTimestamp = fallBefore,
            sunsetHour = 17,
            sunsetMinute = 50,
            nowMillis = fallAfter,
            timeZone = ny,
        )
        assertEquals(HijriDate(23, 5, 1448), fallRes.date)
    }

    @Test
    fun nextDay29SunsetTimestampComputesExactFutureNotificationTime() {
        val anchor = HijriDate(27, 9, 1447)
        val anchorTs = instantMillis(2026, 3, 16, 12, 0)
        val now = instantMillis(2026, 3, 16, 14, 0)

        // Mar 16 18:00 -> day 28
        // Mar 17 18:00 -> day 29 begins
        // Mar 18 18:00 -> day 29 sunset (confirmation trigger!)
        val expectedTrigger = instantMillis(2026, 3, 18, 18, 0)
        val computed = HijriCalendarCalculator.nextDay29SunsetTimestamp(
            anchor = anchor,
            anchorTimestamp = anchorTs,
            sunsetHour = 18,
            sunsetMinute = 0,
            nowMillis = now,
            timeZone = utc,
        )
        assertEquals(expectedTrigger, computed)

        // Once already past day-29 sunset, returns null
        val afterDay29Sunset = instantMillis(2026, 3, 18, 18, 5)
        val alreadyPending = HijriCalendarCalculator.nextDay29SunsetTimestamp(
            anchor = anchor,
            anchorTimestamp = anchorTs,
            sunsetHour = 18,
            sunsetMinute = 0,
            nowMillis = afterDay29Sunset,
            timeZone = utc,
        )
        assertNull(alreadyPending)
    }

    @Test
    fun tabularConverterRoundTripsCleanly() {
        val sampleGregorian = LocalDate(2026, 5, 17)
        val hijri = HijriCalendarCalculator.gregorianToTabularHijri(sampleGregorian)
        assertTrue(hijri.isValid())
        val roundTrip = HijriCalendarCalculator.tabularHijriToGregorian(hijri)
        assertEquals(sampleGregorian, roundTrip)
    }

    @Test
    fun arabicNumeralsAndSunsetCalculatorProduceValidResults() {
        assertEquals("١٥", HijriMonths.toArabicNumerals(15))
        assertEquals("٢٩", HijriMonths.toArabicNumerals(29))
        assertEquals("١٤٤٧", HijriMonths.toArabicNumerals(1447))

        val makkahSunset = SunsetCalculator.calculateSunset(
            date = LocalDate(2026, 6, 21),
            latitude = 21.4225,
            longitude = 39.8262,
            timeZone = TimeZone.of("Asia/Riyadh"),
        )
        assertNotNull(makkahSunset)
        assertTrue(makkahSunset.first in 18..19)
    }
}
