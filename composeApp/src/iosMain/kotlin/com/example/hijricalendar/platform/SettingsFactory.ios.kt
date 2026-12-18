package com.example.hijricalendar.platform

import com.russhwolf.settings.NSUserDefaultsSettings
import com.russhwolf.settings.Settings
import platform.Foundation.NSUserDefaults

const val IOS_APP_GROUP_ID = "group.com.example.hijricalendar"

actual fun createCalendarSettings(): Settings {
    val sharedDefaults = NSUserDefaults(suiteName = IOS_APP_GROUP_ID)
        ?: NSUserDefaults.standardUserDefaults
    return NSUserDefaultsSettings(sharedDefaults)
}
