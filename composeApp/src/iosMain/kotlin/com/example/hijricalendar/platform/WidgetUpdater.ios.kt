package com.example.hijricalendar.platform

actual object PlatformWidgetUpdater {
    var onReloadAllWidgets: (() -> Unit)? = null

    actual fun reloadAllWidgets() {
        onReloadAllWidgets?.invoke()
    }
}
