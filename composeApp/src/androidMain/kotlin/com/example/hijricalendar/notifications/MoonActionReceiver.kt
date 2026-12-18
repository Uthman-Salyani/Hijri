package com.example.hijricalendar.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.hijricalendar.data.CalendarRepository

class MoonActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            ACTION_CONFIRM_DAY_30 -> {
                CalendarRepository.shared.confirmDay30()
                NotificationHelper.dismissMoonSightingNotification(context)
            }
            ACTION_CONFIRM_NEW_MONTH -> {
                CalendarRepository.shared.confirmNewMonth()
                NotificationHelper.dismissMoonSightingNotification(context)
            }
        }
    }

    companion object {
        const val ACTION_CONFIRM_DAY_30 = "com.example.hijricalendar.ACTION_CONFIRM_DAY_30"
        const val ACTION_CONFIRM_NEW_MONTH = "com.example.hijricalendar.ACTION_CONFIRM_NEW_MONTH"
    }
}
