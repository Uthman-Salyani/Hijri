package com.example.hijricalendar.platform

import android.content.Context

/**
 * Holds Android application context and Activity permission launchers needed by `androidMain`
 * actual implementations without coupling `composeApp` to `androidApp`'s `R` class.
 */
object AndroidAppBridge {
    lateinit var appContext: Context
        private set

    var notificationSmallIconResId: Int = android.R.drawable.ic_menu_my_calendar
        private set

    var reloadWidgetsCallback: (() -> Unit)? = null
    var requestNotificationPermissionCallback: (() -> Unit)? = null
    var requestLocationCallback: (((Double?, Double?) -> Unit) -> Unit)? = null

    fun init(
        context: Context,
        notificationIconResId: Int,
        reloadWidgets: () -> Unit,
    ) {
        appContext = context.applicationContext
        notificationSmallIconResId = notificationIconResId
        reloadWidgetsCallback = reloadWidgets
    }

    fun isInitialized(): Boolean = ::appContext.isInitialized
}
