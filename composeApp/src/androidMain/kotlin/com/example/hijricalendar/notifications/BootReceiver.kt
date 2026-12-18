package com.example.hijricalendar.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.hijricalendar.data.CalendarRepository

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_DATE_CHANGED
        ) {
            CalendarRepository.shared.refresh(triggerSideEffects = true)
            AlarmScheduler.scheduleMidnightWidgetSync(context)
        }
    }
}
