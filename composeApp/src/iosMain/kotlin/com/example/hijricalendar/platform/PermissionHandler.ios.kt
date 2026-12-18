package com.example.hijricalendar.platform

import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNUserNotificationCenter

actual object PlatformPermissionHandler {

    private var cachedNotificationsGranted: Boolean = true

    init {
        refreshAsync()
    }

    fun refreshAsync() {
        UNUserNotificationCenter.currentNotificationCenter()
            .getNotificationSettingsWithCompletionHandler { settings ->
                val status = settings?.authorizationStatus
                cachedNotificationsGranted = status == UNAuthorizationStatusAuthorized ||
                    status == UNAuthorizationStatusProvisional
            }
    }

    actual fun checkStatus(): PermissionStatus {
        refreshAsync()
        return PermissionStatus(
            notificationsGranted = cachedNotificationsGranted,
            exactAlarmsGranted = true,
            ignoringBatteryOptimizations = true,
            coarseLocationGranted = false,
        )
    }

    actual fun requestNotificationPermission() {
        val center = UNUserNotificationCenter.currentNotificationCenter()
        center.requestAuthorizationWithOptions(
            options = UNAuthorizationOptionAlert or
                UNAuthorizationOptionSound or
                UNAuthorizationOptionBadge,
        ) { granted, _ ->
            cachedNotificationsGranted = granted
        }
    }

    actual fun openExactAlarmSettings() {
        openAppSettings()
    }

    actual fun openBatteryOptimizationSettings() {
        openAppSettings()
    }

    actual fun requestLocationAndFetchCoordinates(onResult: (lat: Double?, lon: Double?) -> Unit) {
        // Preset city or manual coordinates are primary offline sources on iOS.
        onResult(null, null)
    }

    private fun openAppSettings() {
        val url = NSURL.URLWithString(UIApplicationOpenSettingsURLString) ?: return
        UIApplication.sharedApplication.openURL(url)
    }
}
