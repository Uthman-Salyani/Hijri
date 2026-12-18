package com.example.hijricalendar.ui

import com.example.hijricalendar.data.CalendarRepository
import com.example.hijricalendar.data.HijriDate
import com.example.hijricalendar.data.IslamicEvents
import com.russhwolf.settings.MapSettings
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CalendarViewModelTest {

    private fun utcMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        LocalDateTime(LocalDate(year, month, day), LocalTime(hour, minute))
            .toInstant(TimeZone.UTC)
            .toEpochMilliseconds()

    @Test
    fun viewModelUpdatesStateOnManualDateSunsetAnd29thConfirmation() {
        var fakeNow = utcMillis(2026, 3, 2, 12, 0)
        val repo = CalendarRepository(
            settings = MapSettings(),
            nowProvider = { fakeNow },
            timeZoneProvider = { TimeZone.UTC },
            scheduleSunsetHook = { _, _, _ -> },
            widgetReloadHook = {},
            dismissNotificationHook = {},
        )
        val vm = CalendarViewModel(repository = repo)

        assertTrue(vm.setSunsetTime(18, 24))
        assertEquals(18 to 24, vm.uiState.value.sunsetTime)

        assertTrue(vm.setManualDate(29, 9, 1447))
        assertEquals(HijriDate(29, 9, 1447), vm.uiState.value.currentDate)
        assertFalse(vm.uiState.value.needsConfirmation)

        // Advance past sunset -> day-29 confirmation banner activates
        fakeNow = utcMillis(2026, 3, 2, 19, 0)
        vm.refresh()
        assertTrue(vm.uiState.value.needsConfirmation)

        // Confirm New Month -> 1 Shawwal 1447 (Eid al-Fitr!)
        assertTrue(vm.confirmNewMonth())
        assertEquals(HijriDate(1, 10, 1447), vm.uiState.value.currentDate)
        assertFalse(vm.uiState.value.needsConfirmation)
        assertTrue(vm.uiState.value.todayEvents.any { it.title == "Eid al-Fitr" })
    }

    @Test
    fun format12HourTimeFormatsMidnightNoonAndSunsetProperly() {
        assertEquals("12:00 AM", format12HourTime(0, 0))
        assertEquals("12:05 PM", format12HourTime(12, 5))
        assertEquals("6:24 PM", format12HourTime(18, 24))
        assertEquals("5:09 AM", format12HourTime(5, 9))
    }

    @Test
    fun islamicEventsIdentifyWhiteDaysAndKeyObservances() {
        assertTrue(IslamicEvents.isWhiteDay(13))
        assertTrue(IslamicEvents.isWhiteDay(14))
        assertTrue(IslamicEvents.isWhiteDay(15))
        assertFalse(IslamicEvents.isWhiteDay(16))

        val arafahEvents = IslamicEvents.eventsForDate(HijriDate(9, 12, 1447))
        assertTrue(arafahEvents.any { it.title == "Day of Arafah" })

        // 13 Dhu al-Hijjah is Tashriq (not a White Day fast)
        val tashriq13 = IslamicEvents.eventsForDate(HijriDate(13, 12, 1447))
        assertTrue(tashriq13.any { it.title == "Days of Tashriq" })
        assertFalse(tashriq13.any { it.category == IslamicEvents.EventCategory.WHITE_DAYS })
    }
}
