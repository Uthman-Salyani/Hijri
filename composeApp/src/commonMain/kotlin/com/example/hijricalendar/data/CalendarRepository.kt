package com.example.hijricalendar.data

import com.example.hijricalendar.platform.PlatformCalendarScheduler
import com.example.hijricalendar.platform.PlatformWidgetUpdater
import com.example.hijricalendar.platform.createCalendarSettings
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

data class CalendarState(
    val currentDate: HijriDate? = null,
    val needsConfirmation: Boolean = false,
    val pendingSinceTimestamp: Long? = null,
    val sunsetTime: Pair<Int, Int>? = null,
    val autoSunsetEnabled: Boolean = false,
    val locationName: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val highReliabilityAlarm: Boolean = false,
    val eventRemindersEnabled: Boolean = true,
    val lastUpdatedMillis: Long = 0L,
)

class CalendarRepository(
    private val settings: Settings,
    private val nowProvider: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val timeZoneProvider: () -> TimeZone = { TimeZone.currentSystemDefault() },
    private val scheduleSunsetHook: (CalendarState, HijriDate?, Long?) -> Unit = { state, anchor, anchorTs ->
        val sunset = state.sunsetTime
        if (sunset != null) {
            PlatformCalendarScheduler.scheduleDailySunset(
                anchor = anchor,
                anchorTimestamp = anchorTs,
                sunsetHour = sunset.first,
                sunsetMinute = sunset.second,
                needsConfirmation = state.needsConfirmation,
                highReliabilityMode = state.highReliabilityAlarm,
            )
        }
    },
    private val widgetReloadHook: () -> Unit = { PlatformWidgetUpdater.reloadAllWidgets() },
    private val dismissNotificationHook: () -> Unit = {
        PlatformCalendarScheduler.dismissMoonSightingNotification()
    },
) {

    private val _state = MutableStateFlow(CalendarState())
    val state: StateFlow<CalendarState> = _state.asStateFlow()

    init {
        refresh()
    }

    /**
     * Recomputes the active Hijri date from the stored anchor and sunset configuration.
     * Re-checkpoints the anchor on normal progression, while preserving `anchorTimestamp`
     * and `pendingSinceTimestamp` whenever `needsConfirmation` is true.
     */
    fun refresh(triggerSideEffects: Boolean = false): CalendarState {
        val now = nowProvider()
        val tz = timeZoneProvider()

        val autoSunset = settings.getBoolean(KEY_AUTO_SUNSET, false)
        val locationName = settings.getStringOrNull(KEY_LOCATION_NAME)
        val lat = if (settings.hasKey(KEY_LATITUDE)) settings.getDouble(KEY_LATITUDE, 0.0) else null
        val lon = if (settings.hasKey(KEY_LONGITUDE)) settings.getDouble(KEY_LONGITUDE, 0.0) else null
        val highReliability = settings.getBoolean(KEY_HIGH_RELIABILITY, false)
        val eventReminders = settings.getBoolean(KEY_EVENT_REMINDERS, true)

        var sunsetHour = if (settings.hasKey(KEY_SUNSET_HOUR)) settings.getInt(KEY_SUNSET_HOUR, -1) else -1
        var sunsetMinute = if (settings.hasKey(KEY_SUNSET_MINUTE)) settings.getInt(KEY_SUNSET_MINUTE, -1) else -1

        if (autoSunset && lat != null && lon != null) {
            val today = Instant.fromEpochMilliseconds(now).toLocalDateTime(tz).date
            val computed = SunsetCalculator.calculateSunset(today, lat, lon, tz)
            if (computed != null) {
                sunsetHour = computed.first
                sunsetMinute = computed.second
                settings.putInt(KEY_SUNSET_HOUR, sunsetHour)
                settings.putInt(KEY_SUNSET_MINUTE, sunsetMinute)
            }
        }

        val sunsetPair = if (sunsetHour in 0..23 && sunsetMinute in 0..59) {
            sunsetHour to sunsetMinute
        } else {
            null
        }

        val storedAnchor = readAnchor()
        val storedAnchorTs = if (settings.hasKey(KEY_ANCHOR_TIMESTAMP)) {
            settings.getLong(KEY_ANCHOR_TIMESTAMP, -1L).takeIf { it > 0L }
        } else {
            null
        }
        val storedPending = settings.getBoolean(KEY_PENDING_CONFIRMATION, false)
        val storedPendingSince = if (settings.hasKey(KEY_PENDING_SINCE)) {
            settings.getLong(KEY_PENDING_SINCE, -1L).takeIf { it > 0L }
        } else {
            null
        }

        var resolvedDate: HijriDate? = storedAnchor
        var needsConfirmation = false
        var pendingSince: Long? = null

        if (storedAnchor != null && storedAnchorTs != null) {
            if (sunsetPair != null) {
                val result = HijriCalendarCalculator.calculateCurrentDate(
                    anchor = storedAnchor,
                    anchorTimestamp = storedAnchorTs,
                    sunsetHour = sunsetPair.first,
                    sunsetMinute = sunsetPair.second,
                    nowMillis = now,
                    timeZone = tz,
                )
                resolvedDate = result.date
                needsConfirmation = result.needsConfirmation

                if (result.needsConfirmation) {
                    // Do NOT overwrite anchorTimestamp while awaiting day-29 confirmation.
                    pendingSince = storedPendingSince ?: result.pendingSinceTimestamp ?: now
                    settings.putBoolean(KEY_PENDING_CONFIRMATION, true)
                    settings.putLong(KEY_PENDING_SINCE, pendingSince)
                } else {
                    if (storedPending) {
                        clearPendingFlags()
                    }
                    if (result.date != storedAnchor) {
                        // Anchor re-checkpointing rule for normal (non-pending) progressions.
                        saveAnchor(result.date, now)
                    }
                }
            } else {
                // Sunset not configured yet: preserve explicit pending flag if any.
                needsConfirmation = storedPending && storedAnchor.day == 29
                pendingSince = if (needsConfirmation) storedPendingSince else null
            }
        }

        val newState = CalendarState(
            currentDate = resolvedDate,
            needsConfirmation = needsConfirmation,
            pendingSinceTimestamp = pendingSince,
            sunsetTime = sunsetPair,
            autoSunsetEnabled = autoSunset,
            locationName = locationName,
            latitude = lat,
            longitude = lon,
            highReliabilityAlarm = highReliability,
            eventRemindersEnabled = eventReminders,
            lastUpdatedMillis = now,
        )
        _state.value = newState

        if (triggerSideEffects) {
            scheduleSunsetHook(newState, readAnchor(), readAnchorTimestamp())
            widgetReloadHook()
        }
        return newState
    }

    fun setManualDate(day: Int, month: Int, year: Int): Boolean {
        val candidate = HijriDate(day, month, year)
        if (!candidate.isValid()) return false

        val now = nowProvider()
        saveAnchor(candidate, now)
        clearPendingFlags()
        dismissNotificationHook()
        refresh(triggerSideEffects = true)
        return true
    }

    fun setSunsetTime(hour24: Int, minute: Int): Boolean {
        if (hour24 !in 0..23 || minute !in 0..59) return false

        settings.putBoolean(KEY_AUTO_SUNSET, false)
        settings.putInt(KEY_SUNSET_HOUR, hour24)
        settings.putInt(KEY_SUNSET_MINUTE, minute)
        refresh(triggerSideEffects = true)
        return true
    }

    fun setAutoSunset(
        enabled: Boolean,
        locationName: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
    ) {
        settings.putBoolean(KEY_AUTO_SUNSET, enabled)
        if (locationName != null) {
            settings.putString(KEY_LOCATION_NAME, locationName)
        }
        if (latitude != null && longitude != null) {
            settings.putDouble(KEY_LATITUDE, latitude)
            settings.putDouble(KEY_LONGITUDE, longitude)
        }
        refresh(triggerSideEffects = true)
    }

    fun setHighReliabilityAlarm(enabled: Boolean) {
        settings.putBoolean(KEY_HIGH_RELIABILITY, enabled)
        refresh(triggerSideEffects = true)
    }

    fun setEventRemindersEnabled(enabled: Boolean) {
        settings.putBoolean(KEY_EVENT_REMINDERS, enabled)
        refresh(triggerSideEffects = false)
    }

    /**
     * Confirms the 30th day of the current Hijri month.
     * At the next sunset boundary, `HijriCalendarCalculator` will auto-roll day 30 to day 1
     * of the next month.
     */
    fun confirmDay30(): Boolean {
        val current = _state.value.currentDate ?: readAnchor() ?: return false
        val day30 = current.copy(day = 30)
        val now = nowProvider()
        saveAnchor(day30, now)
        clearPendingFlags()
        dismissNotificationHook()
        refresh(triggerSideEffects = true)
        return true
    }

    /**
     * Confirms the sighting of the new crescent moon, advancing immediately to day 1 of the
     * next Hijri month (wrapping month 12 -> 1 and incrementing year).
     */
    fun confirmNewMonth(): Boolean {
        val current = _state.value.currentDate ?: readAnchor() ?: return false
        val nextMonth = current.nextMonthStart()
        val now = nowProvider()
        saveAnchor(nextMonth, now)
        clearPendingFlags()
        dismissNotificationHook()
        refresh(triggerSideEffects = true)
        return true
    }

    fun readAnchor(): HijriDate? {
        if (!settings.hasKey(KEY_ANCHOR_DAY) ||
            !settings.hasKey(KEY_ANCHOR_MONTH) ||
            !settings.hasKey(KEY_ANCHOR_YEAR)
        ) {
            return null
        }
        val d = settings.getInt(KEY_ANCHOR_DAY, 0)
        val m = settings.getInt(KEY_ANCHOR_MONTH, 0)
        val y = settings.getInt(KEY_ANCHOR_YEAR, 0)
        return HijriDate(d, m, y).takeIf { it.isValid() }
    }

    fun readAnchorTimestamp(): Long? =
        if (settings.hasKey(KEY_ANCHOR_TIMESTAMP)) {
            settings.getLong(KEY_ANCHOR_TIMESTAMP, -1L).takeIf { it > 0L }
        } else {
            null
        }

    private fun saveAnchor(date: HijriDate, timestampMillis: Long) {
        settings.putInt(KEY_ANCHOR_DAY, date.day)
        settings.putInt(KEY_ANCHOR_MONTH, date.month)
        settings.putInt(KEY_ANCHOR_YEAR, date.year)
        settings.putLong(KEY_ANCHOR_TIMESTAMP, timestampMillis)
    }

    private fun clearPendingFlags() {
        settings.putBoolean(KEY_PENDING_CONFIRMATION, false)
        settings.remove(KEY_PENDING_SINCE)
    }

    companion object {
        const val KEY_ANCHOR_DAY = "hijri_anchor_day"
        const val KEY_ANCHOR_MONTH = "hijri_anchor_month"
        const val KEY_ANCHOR_YEAR = "hijri_anchor_year"
        const val KEY_ANCHOR_TIMESTAMP = "hijri_anchor_timestamp"
        const val KEY_SUNSET_HOUR = "sunset_hour"
        const val KEY_SUNSET_MINUTE = "sunset_minute"
        const val KEY_PENDING_CONFIRMATION = "pending_confirmation"
        const val KEY_PENDING_SINCE = "pending_since_timestamp"
        const val KEY_AUTO_SUNSET = "auto_sunset_enabled"
        const val KEY_LOCATION_NAME = "location_name"
        const val KEY_LATITUDE = "location_latitude"
        const val KEY_LONGITUDE = "location_longitude"
        const val KEY_HIGH_RELIABILITY = "high_reliability_alarm"
        const val KEY_EVENT_REMINDERS = "event_reminders_enabled"

        val shared: CalendarRepository by lazy {
            CalendarRepository(settings = createCalendarSettings())
        }
    }
}
