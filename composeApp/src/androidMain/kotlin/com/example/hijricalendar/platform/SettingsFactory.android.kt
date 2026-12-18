package com.example.hijricalendar.platform

import android.content.Context
import com.russhwolf.settings.Settings
import com.russhwolf.settings.SharedPreferencesSettings

actual fun createCalendarSettings(): Settings {
    val prefs = AndroidAppBridge.appContext.getSharedPreferences(
        "hijri_calendar_prefs",
        Context.MODE_PRIVATE,
    )
    return SharedPreferencesSettings(prefs)
}
