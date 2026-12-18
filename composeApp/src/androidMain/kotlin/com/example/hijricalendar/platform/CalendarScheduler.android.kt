package com.example.hijricalendar.platform

import com.example.hijricalendar.data.HijriDate
import com.example.hijricalendar.notifications.AlarmScheduler
import com.example.hijricalendar.notifications.NotificationHelper

actual object PlatformCalendarScheduler {

    actual fun scheduleDailySunset(
        anchor: HijriDate?,
        anchorTimestamp: Long?,
        sunsetHour: Int,
        sunsetMinute: Int,
        needsConfirmation: Boolean,
        highReliabilityMode: Boolean,
    ) {
        if (!AndroidAppBridge.isInitialized()) return
        val context = AndroidAppBridge.appContext
        AlarmScheduler.scheduleDailySunset(
            context = context,
            sunsetHour = sunsetHour,
            sunsetMinute = sunsetMinute,
            highReliabilityMode = highReliabilityMode,
        )
        AlarmScheduler.scheduleMidnightWidgetSync(context)
    }

    actual fun cancelScheduledAlarms() {
        if (!AndroidAppBridge.isInitialized()) return
        AlarmScheduler.cancelScheduledAlarms(AndroidAppBridge.appContext)
    }

    actual fun showMoonSightingNotification(date: HijriDate) {
        if (!AndroidAppBridge.isInitialized()) return
        NotificationHelper.showMoonSightingNotification(AndroidAppBridge.appContext, date)
    }

    actual fun dismissMoonSightingNotification() {
        if (!AndroidAppBridge.isInitialized()) return
        NotificationHelper.dismissMoonSightingNotification(AndroidAppBridge.appContext)
    }
}
