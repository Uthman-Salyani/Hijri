package com.example.hijricalendar.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.hijricalendar.data.HijriDate
import com.example.hijricalendar.platform.AndroidAppBridge

object NotificationHelper {

    const val CHANNEL_ID = "hijri_calendar_reminders"
    const val CHANNEL_NAME = "Calendar Reminders"
    const val MOON_NOTIFICATION_ID = 2901

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "Sunset moon-sighting confirmations and Hijri calendar reminders."
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun showMoonSightingNotification(context: Context, date: HijriDate?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context)

        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = launchIntent?.let {
            PendingIntent.getActivity(
                context,
                100,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        val confirm30Intent = Intent(context, MoonActionReceiver::class.java).apply {
            action = MoonActionReceiver.ACTION_CONFIRM_DAY_30
        }
        val confirm30PendingIntent = PendingIntent.getBroadcast(
            context,
            101,
            confirm30Intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val newMonthIntent = Intent(context, MoonActionReceiver::class.java).apply {
            action = MoonActionReceiver.ACTION_CONFIRM_NEW_MONTH
        }
        val newMonthPendingIntent = PendingIntent.getBroadcast(
            context,
            102,
            newMonthIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val dateSuffix = date?.let { " (${it.monthAndDayLabel()})" } ?: ""
        val smallIcon = if (AndroidAppBridge.isInitialized()) {
            AndroidAppBridge.notificationSmallIconResId
        } else {
            android.R.drawable.ic_menu_my_calendar
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(smallIcon)
            .setContentTitle("It's the 29th$dateSuffix")
            .setContentText("Please observe the moon and confirm the new date.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(false)
            .addAction(0, "Confirm 30th", confirm30PendingIntent)
            .addAction(0, "New Month", newMonthPendingIntent)

        if (contentIntent != null) {
            builder.setContentIntent(contentIntent)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(MOON_NOTIFICATION_ID, builder.build())
        }
    }

    fun dismissMoonSightingNotification(context: Context) {
        NotificationManagerCompat.from(context).cancel(MOON_NOTIFICATION_ID)
    }
}
