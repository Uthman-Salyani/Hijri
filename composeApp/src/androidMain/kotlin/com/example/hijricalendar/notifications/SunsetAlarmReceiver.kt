package com.example.hijricalendar.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.hijricalendar.data.CalendarRepository
import com.example.hijricalendar.platform.PlatformWidgetUpdater

class SunsetAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: ACTION_SUNSET_ALARM
        when (action) {
            ACTION_MIDNIGHT_SYNC -> {
                CalendarRepository.shared.refresh(triggerSideEffects = false)
                PlatformWidgetUpdater.reloadAllWidgets()
                AlarmScheduler.scheduleMidnightWidgetSync(context)
            }
            ACTION_SUNSET_ALARM -> {
                val state = CalendarRepository.shared.refresh(triggerSideEffects = false)
                PlatformWidgetUpdater.reloadAllWidgets()

                if (state.needsConfirmation) {
                    NotificationHelper.showMoonSightingNotification(context, state.currentDate)
                }

                val sunset = state.sunsetTime
                if (sunset != null) {
                    AlarmScheduler.scheduleDailySunset(
                        context = context,
                        sunsetHour = sunset.first,
                        sunsetMinute = sunset.second,
                        highReliabilityMode = state.highReliabilityAlarm,
                    )
                }
            }
        }
    }

    companion object {
        const val ACTION_SUNSET_ALARM = "com.example.hijricalendar.ACTION_SUNSET_ALARM"
        const val ACTION_MIDNIGHT_SYNC = "com.example.hijricalendar.ACTION_MIDNIGHT_SYNC"
    }
}
