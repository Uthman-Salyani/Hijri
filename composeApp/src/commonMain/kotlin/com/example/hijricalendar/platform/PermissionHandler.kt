package com.example.hijricalendar.platform

data class PermissionStatus(
    val notificationsGranted: Boolean = true,
    val exactAlarmsGranted: Boolean = true,
    val ignoringBatteryOptimizations: Boolean = true,
    val coarseLocationGranted: Boolean = false,
)

/**
 * Platform bridge for checking and requesting runtime notification, exact-alarm, battery,
 * and optional coarse-location permissions.
 */
expect object PlatformPermissionHandler {
    fun checkStatus(): PermissionStatus
    fun requestNotificationPermission()
    fun openExactAlarmSettings()
    fun openBatteryOptimizationSettings()
    fun requestLocationAndFetchCoordinates(onResult: (lat: Double?, lon: Double?) -> Unit)
}
