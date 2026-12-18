package com.example.hijricalendar.data

import com.russhwolf.settings.MapSettings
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

class CalendarRepositoryTest {

    private fun utcMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        LocalDateTime(LocalDate(year, month, day), LocalTime(hour, minute))
            .toInstant(TimeZone.UTC)
            .toEpochMilliseconds()

    @Test
    fun recheckpointsAnchorOnNormalDaysAndPreservesAnchorTimestampDuringDay29Freeze() {
        var fakeNow = utcMillis(2026, 3, 1, 12, 0)
        val settings = MapSettings()
        val repo = CalendarRepository(
            settings = settings,
            nowProvider = { fakeNow },
            timeZoneProvider = { TimeZone.UTC },
            scheduleSunsetHook = { _, _, _ -> },
            widgetReloadHook = {},
            dismissNotificationHook = {},
        )

        assertTrue(repo.setSunsetTime(18, 0))
        assertTrue(repo.setManualDate(27, 9, 1447))
        assertEquals(fakeNow, repo.readAnchorTimestamp())

        // Advance past sunset 1 -> Day 28; anchor should re-checkpoint to fakeNow.
        fakeNow = utcMillis(2026, 3, 1, 19, 0)
        val day28State = repo.refresh()
        assertEquals(HijriDate(28, 9, 1447), day28State.currentDate)
        assertFalse(day28State.needsConfirmation)
        assertEquals(fakeNow, repo.readAnchorTimestamp())

        // Advance past sunset 2 (Day 29 begins) -> re-checkpoints to Day 29 before sunset.
        fakeNow = utcMillis(2026, 3, 2, 19, 0)
        val day29State = repo.refresh()
        assertEquals(HijriDate(29, 9, 1447), day29State.currentDate)
        assertFalse(day29State.needsConfirmation)
        val day29Checkpoint = repo.readAnchorTimestamp()
        assertEquals(fakeNow, day29Checkpoint)

        // Advance past sunset 3 (Day 29 ends -> moon-sighting gate!).
        val expectedPendingSince = utcMillis(2026, 3, 3, 18, 0)
        fakeNow = utcMillis(2026, 3, 3, 18, 30)
        val pendingState = repo.refresh()
        assertEquals(HijriDate(29, 9, 1447), pendingState.currentDate)
        assertTrue(pendingState.needsConfirmation)
        assertEquals(expectedPendingSince, pendingState.pendingSinceTimestamp)
        // Anchor timestamp MUST NOT be overwritten while awaiting day-29 confirmation.
        assertEquals(day29Checkpoint, repo.readAnchorTimestamp())

        // Re-refresh 3 days later without confirming: pendingSinceTimestamp & anchor remain preserved!
        fakeNow = utcMillis(2026, 3, 6, 10, 0)
        val stillPendingState = repo.refresh()
        assertTrue(stillPendingState.needsConfirmation)
        assertEquals(expectedPendingSince, stillPendingState.pendingSinceTimestamp)
        assertEquals(day29Checkpoint, repo.readAnchorTimestamp())
    }

    @Test
    fun confirmDay30AndConfirmNewMonthResolvePendingStateProperly() {
        var fakeNow = utcMillis(2026, 3, 3, 19, 0)
        val settings = MapSettings()
        val repo = CalendarRepository(
            settings = settings,
            nowProvider = { fakeNow },
            timeZoneProvider = { TimeZone.UTC },
            scheduleSunsetHook = { _, _, _ -> },
            widgetReloadHook = {},
            dismissNotificationHook = {},
        )

        repo.setSunsetTime(18, 0)
        repo.setManualDate(29, 12, 1447)

        // Cross sunset of 29 Dhu al-Hijjah -> pending
        fakeNow = utcMillis(2026, 3, 4, 18, 15)
        val pending = repo.refresh()
        assertTrue(pending.needsConfirmation)

        // User confirms 30th -> Day 30, not pending
        assertTrue(repo.confirmDay30())
        val day30State = repo.state.value
        assertEquals(HijriDate(30, 12, 1447), day30State.currentDate)
        assertFalse(day30State.needsConfirmation)
        assertNull(day30State.pendingSinceTimestamp)

        // Next sunset -> auto-rolls to 1 Muharram 1448
        fakeNow = utcMillis(2026, 3, 5, 18, 15)
        val newYearState = repo.refresh()
        assertEquals(HijriDate(1, 1, 1448), newYearState.currentDate)
        assertFalse(newYearState.needsConfirmation)

        // Test immediate confirmNewMonth on month 12 -> 1 Muharram 1449
        repo.setManualDate(29, 12, 1448)
        assertTrue(repo.confirmNewMonth())
        assertEquals(HijriDate(1, 1, 1449), repo.state.value.currentDate)
        assertFalse(repo.state.value.needsConfirmation)
    }

    @Test
    fun invalidManualDateAndSunsetTimeAreRejected() {
        val repo = CalendarRepository(
            settings = MapSettings(),
            nowProvider = { utcMillis(2026, 1, 1, 12, 0) },
            timeZoneProvider = { TimeZone.UTC },
            scheduleSunsetHook = { _, _, _ -> },
            widgetReloadHook = {},
            dismissNotificationHook = {},
        )

        assertFalse(repo.setManualDate(0, 5, 1447))
        assertFalse(repo.setManualDate(31, 5, 1447))
        assertFalse(repo.setManualDate(15, 13, 1447))
        assertFalse(repo.setManualDate(15, 5, 0))
        assertFalse(repo.setSunsetTime(24, 0))
        assertFalse(repo.setSunsetTime(18, 60))

        assertTrue(repo.setManualDate(15, 7, 1447))
        assertNotNull(repo.state.value.currentDate)
    }
}
