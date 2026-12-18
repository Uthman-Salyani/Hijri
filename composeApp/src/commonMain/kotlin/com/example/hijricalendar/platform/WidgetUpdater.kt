package com.example.hijricalendar.platform

/**
 * Triggers a reload of all platform home-screen widgets (AppWidgetProvider on Android,
 * WidgetCenter timelines on iOS).
 */
expect object PlatformWidgetUpdater {
    fun reloadAllWidgets()
}
