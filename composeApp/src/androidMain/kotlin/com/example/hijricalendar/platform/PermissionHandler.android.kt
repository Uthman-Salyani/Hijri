package com.example.hijricalendar.platform

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat

actual object PlatformPermissionHandler {

    actual fun checkStatus(): PermissionStatus {
        if (!AndroidAppBridge.isInitialized()) return PermissionStatus()
        val context = AndroidAppBridge.appContext

        val notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val exactAlarmsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            alarmManager?.canScheduleExactAlarms() ?: true
        } else {
            true
        }

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val ignoringBattery = powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true

        val coarseLocationGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

        return PermissionStatus(
            notificationsGranted = notificationsGranted,
            exactAlarmsGranted = exactAlarmsGranted,
            ignoringBatteryOptimizations = ignoringBattery,
            coarseLocationGranted = coarseLocationGranted,
        )
    }

    actual fun requestNotificationPermission() {
        val callback = AndroidAppBridge.requestNotificationPermissionCallback
        if (callback != null) {
            callback()
        } else if (AndroidAppBridge.isInitialized()) {
            val context = AndroidAppBridge.appContext
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    actual fun openExactAlarmSettings() {
        if (!AndroidAppBridge.isInitialized()) return
        val context = AndroidAppBridge.appContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    actual fun openBatteryOptimizationSettings() {
        if (!AndroidAppBridge.isInitialized()) return
        val context = AndroidAppBridge.appContext
        val directIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching { context.startActivity(directIntent) }.isSuccess
        if (!launched) {
            val fallbackIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallbackIntent) }
        }
    }

    @SuppressLint("MissingPermission")
    actual fun requestLocationAndFetchCoordinates(onResult: (lat: Double?, lon: Double?) -> Unit) {
        if (!AndroidAppBridge.isInitialized()) {
            onResult(null, null)
            return
        }
        val context = AndroidAppBridge.appContext
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            val coords = readBestLastKnownLocation(context)
            if (coords != null) {
                onResult(coords.first, coords.second)
                return
            }
        }

        val launcher = AndroidAppBridge.requestLocationCallback
        if (launcher != null) {
            launcher(onResult)
        } else {
            onResult(null, null)
        }
    }

    @SuppressLint("MissingPermission")
    fun readBestLastKnownLocation(context: Context): Pair<Double, Double>? {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null
        val providers = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        )
        var best: Location? = null
        for (provider in providers) {
            val loc = runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
            if (loc != null && (best == null || loc.time > best.time)) {
                best = loc
            }
        }
        return best?.let { it.latitude to it.longitude }
    }
}
