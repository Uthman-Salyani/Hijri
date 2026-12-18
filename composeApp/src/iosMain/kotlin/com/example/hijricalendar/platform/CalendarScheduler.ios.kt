package com.example.hijricalendar.platform

import com.example.hijricalendar.data.HijriCalendarCalculator
import com.example.hijricalendar.data.HijriDate
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitHour
import platform.Foundation.NSCalendarUnitMinute
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitSecond
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationAction
import platform.UserNotifications.UNNotificationActionOptionNone
import platform.UserNotifications.UNNotificationCategory
import platform.UserNotifications.UNNotificationCategoryOptionNone
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter

actual object PlatformCalendarScheduler {

    const val CATEGORY_MOON_SIGHTING = "HIJRI_MOON_SIGHTING"
    const val ACTION_CONFIRM_DAY_30 = "CONFIRM_DAY_30"
    const val ACTION_CONFIRM_NEW_MONTH = "CONFIRM_NEW_MONTH"
    private const val DAY_29_REQUEST_ID = "hijri_day29_sunset"
    private const val DAY_29_IMMEDIATE_ID = "hijri_day29_immediate"

    fun registerNotificationCategories() {
        val confirm30 = UNNotificationAction.actionWithIdentifier(
            identifier = ACTION_CONFIRM_DAY_30,
            title = "Confirm 30th",
            options = UNNotificationActionOptionNone,
        )
        val newMonth = UNNotificationAction.actionWithIdentifier(
            identifier = ACTION_CONFIRM_NEW_MONTH,
            title = "New Month",
            options = UNNotificationActionOptionNone,
        )
        val category = UNNotificationCategory.categoryWithIdentifier(
            identifier = CATEGORY_MOON_SIGHTING,
            actions = listOf(confirm30, newMonth),
            intentIdentifiers = emptyList<String>(),
            options = UNNotificationCategoryOptionNone,
        )
        val center = UNUserNotificationCenter.currentNotificationCenter()
        center.setNotificationCategories(setOf(category))
        center.requestAuthorizationWithOptions(
            options = UNAuthorizationOptionAlert or
                UNAuthorizationOptionSound or
                UNAuthorizationOptionBadge,
        ) { _, _ -> }
    }

    actual fun scheduleDailySunset(
        anchor: HijriDate?,
        anchorTimestamp: Long?,
        sunsetHour: Int,
        sunsetMinute: Int,
        needsConfirmation: Boolean,
        highReliabilityMode: Boolean,
    ) {
        val center = UNUserNotificationCenter.currentNotificationCenter()
        center.removePendingNotificationRequestsWithIdentifiers(listOf(DAY_29_REQUEST_ID))

        if (anchor == null || anchorTimestamp == null || needsConfirmation) {
            return
        }

        val nowMillis = Clock.System.now().toEpochMilliseconds()
        val day29SunsetMillis = HijriCalendarCalculator.nextDay29SunsetTimestamp(
            anchor = anchor,
            anchorTimestamp = anchorTimestamp,
            sunsetHour = sunsetHour,
            sunsetMinute = sunsetMinute,
            nowMillis = nowMillis,
            timeZone = TimeZone.currentSystemDefault(),
        ) ?: return

        val triggerDate = NSDate.dateWithTimeIntervalSince1970(day29SunsetMillis / 1000.0)
        val units = NSCalendarUnitYear or
            NSCalendarUnitMonth or
            NSCalendarUnitDay or
            NSCalendarUnitHour or
            NSCalendarUnitMinute or
            NSCalendarUnitSecond
        val components = NSCalendar.currentCalendar.components(units, fromDate = triggerDate)

        val content = UNMutableNotificationContent().apply {
            setTitle("It's the 29th")
            setBody("Please observe the moon and confirm the new date.")
            setSound(UNNotificationSound.defaultSound)
            setCategoryIdentifier(CATEGORY_MOON_SIGHTING)
        }

        val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(
            dateComponents = components,
            repeats = false,
        )

        val request = UNNotificationRequest.requestWithIdentifier(
            identifier = DAY_29_REQUEST_ID,
            content = content,
            trigger = trigger,
        )
        center.addNotificationRequest(request, withCompletionHandler = null)
    }

    actual fun cancelScheduledAlarms() {
        UNUserNotificationCenter.currentNotificationCenter()
            .removePendingNotificationRequestsWithIdentifiers(
                listOf(DAY_29_REQUEST_ID, DAY_29_IMMEDIATE_ID)
            )
    }

    actual fun showMoonSightingNotification(date: HijriDate) {
        val content = UNMutableNotificationContent().apply {
            setTitle("It's the 29th (${date.monthAndDayLabel()})")
            setBody("Please observe the moon and confirm the new date.")
            setSound(UNNotificationSound.defaultSound)
            setCategoryIdentifier(CATEGORY_MOON_SIGHTING)
        }
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(
            timeInterval = 1.0,
            repeats = false,
        )
        val request = UNNotificationRequest.requestWithIdentifier(
            identifier = DAY_29_IMMEDIATE_ID,
            content = content,
            trigger = trigger,
        )
        UNUserNotificationCenter.currentNotificationCenter()
            .addNotificationRequest(request, withCompletionHandler = null)
    }

    actual fun dismissMoonSightingNotification() {
        val center = UNUserNotificationCenter.currentNotificationCenter()
        center.removeDeliveredNotificationsWithIdentifiers(
            listOf(DAY_29_REQUEST_ID, DAY_29_IMMEDIATE_ID)
        )
    }
}
