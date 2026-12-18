package com.example.hijricalendar.platform

actual object PlatformWidgetUpdater {
    actual fun reloadAllWidgets() {
        AndroidAppBridge.reloadWidgetsCallback?.invoke()
    }
}
