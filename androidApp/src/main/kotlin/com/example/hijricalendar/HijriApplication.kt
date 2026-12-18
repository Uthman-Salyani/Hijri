package com.example.hijricalendar

import android.app.Application
import com.example.hijricalendar.data.CalendarRepository
import com.example.hijricalendar.notifications.AlarmScheduler
import com.example.hijricalendar.notifications.NotificationHelper
import com.example.hijricalendar.platform.AndroidAppBridge
import com.example.hijricalendar.widget.HijriWidgetProvider

class HijriApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AndroidAppBridge.init(
            context = this,
            notificationIconResId = R.drawable.ic_notification_moon,
            reloadWidgets = { HijriWidgetProvider.updateAllWidgets(this) },
        )
        NotificationHelper.ensureChannel(this)
        CalendarRepository.shared.refresh(triggerSideEffects = true)
        AlarmScheduler.scheduleMidnightWidgetSync(this)
    }
}
