package com.example.hijricalendar.ui

import androidx.lifecycle.ViewModel
import com.example.hijricalendar.data.CalendarRepository
import com.example.hijricalendar.data.CalendarState
import com.example.hijricalendar.data.HijriDate
import com.example.hijricalendar.data.IslamicEvents
import com.example.hijricalendar.platform.PermissionStatus
import com.example.hijricalendar.platform.PlatformPermissionHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

data class CalendarUiState(
    val calendarState: CalendarState = CalendarState(),
    val permissionStatus: PermissionStatus = PermissionStatus(),
    val todayGregorian: LocalDate = Clock.System.now()
        .toLocalDateTime(TimeZone.currentSystemDefault()).date,
    val todayEvents: List<IslamicEvents.IslamicEvent> = emptyList(),
) {
    val currentDate: HijriDate? get() = calendarState.currentDate
    val needsConfirmation: Boolean get() = calendarState.needsConfirmation
    val pendingSinceTimestamp: Long? get() = calendarState.pendingSinceTimestamp
    val sunsetTime: Pair<Int, Int>? get() = calendarState.sunsetTime
}

class CalendarViewModel(
    private val repository: CalendarRepository = CalendarRepository.shared,
) : ViewModel() {

    private val _uiState = MutableStateFlow(buildUiState(repository.state.value))
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        val updated = repository.refresh(triggerSideEffects = false)
        _uiState.value = buildUiState(updated)
    }

    fun refreshPermissions() {
        _uiState.update { it.copy(permissionStatus = PlatformPermissionHandler.checkStatus()) }
    }

    fun setManualDate(day: Int, month: Int, year: Int): Boolean {
        val ok = repository.setManualDate(day, month, year)
        if (ok) {
            _uiState.value = buildUiState(repository.state.value)
        }
        return ok
    }

    fun setSunsetTime(hour24: Int, minute: Int): Boolean {
        val ok = repository.setSunsetTime(hour24, minute)
        if (ok) {
            _uiState.value = buildUiState(repository.state.value)
        }
        return ok
    }

    fun confirmDay30(): Boolean {
        val ok = repository.confirmDay30()
        if (ok) {
            _uiState.value = buildUiState(repository.state.value)
        }
        return ok
    }

    fun confirmNewMonth(): Boolean {
        val ok = repository.confirmNewMonth()
        if (ok) {
            _uiState.value = buildUiState(repository.state.value)
        }
        return ok
    }

    fun setAutoSunset(
        enabled: Boolean,
        locationName: String?,
        latitude: Double?,
        longitude: Double?,
    ) {
        repository.setAutoSunset(enabled, locationName, latitude, longitude)
        _uiState.value = buildUiState(repository.state.value)
    }

    fun setHighReliabilityAlarm(enabled: Boolean) {
        repository.setHighReliabilityAlarm(enabled)
        _uiState.value = buildUiState(repository.state.value)
    }

    fun setEventRemindersEnabled(enabled: Boolean) {
        repository.setEventRemindersEnabled(enabled)
        _uiState.value = buildUiState(repository.state.value)
    }

    private fun buildUiState(state: CalendarState): CalendarUiState {
        val nowMillis = if (state.lastUpdatedMillis > 0L) {
            state.lastUpdatedMillis
        } else {
            Clock.System.now().toEpochMilliseconds()
        }
        val today = Instant.fromEpochMilliseconds(nowMillis)
            .toLocalDateTime(TimeZone.currentSystemDefault()).date
        val events = state.currentDate?.let { IslamicEvents.eventsForDate(it) }.orEmpty()
        return CalendarUiState(
            calendarState = state,
            permissionStatus = PlatformPermissionHandler.checkStatus(),
            todayGregorian = today,
            todayEvents = events,
        )
    }
}
