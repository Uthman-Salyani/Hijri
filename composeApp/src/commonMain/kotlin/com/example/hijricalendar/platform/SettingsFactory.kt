package com.example.hijricalendar.platform

import com.russhwolf.settings.Settings

/**
 * Provides persistent key-value [Settings] backed by SharedPreferences on Android
 * and an App Group UserDefaults suite on iOS (shared with WidgetKit).
 */
expect fun createCalendarSettings(): Settings
