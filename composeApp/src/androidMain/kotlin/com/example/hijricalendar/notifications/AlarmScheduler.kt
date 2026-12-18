package com.example.hijricalendar.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.hijricalendar.data.HijriCalendarCalculator
import kotlin.time.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

object AlarmScheduler {

    private const val SUNSET_REQUEST_CODE = 4001
    private const val MIDNIGHT_REQUEST_CODE = 4002

    fun scheduleDailySunset(
        context: Context,
        sunsetHour: Int,
        sunsetMinute: Int,
        highReliabilityMode: Boolean,
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val nowMillis = Clock.System.now().toEpochMilliseconds()
        val triggerAtMillis = HijriCalendarCalculator.nextSunsetBoundaryAfter(
            instantMillis = nowMillis,
            sunsetHour = sunsetHour,
            sunsetMinute = sunsetMinute,
            timeZone = TimeZone.currentSystemDefault(),
        )

        val intent = Intent(context, SunsetAlarmReceiver::class.java).apply {
            action = SunsetAlarmReceiver.ACTION_SUNSET_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            SUNSET_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        if (highReliabilityMode) {
            val showIntent = context.packageManager
                .getLaunchIntentForPackage(context.packageName)
                ?.let { launch ->
                    PendingIntent.getActivity(
                        context,
                        SUNSET_REQUEST_CODE + 10,
                        launch,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                } ?: pendingIntent
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                pendingIntent,
            )
            return
        }

        val canUseExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()

        if (canUseExact) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent,
            )
        } else {
            // Android 14+ fallback: never silently abort when exact-alarm permission is denied.
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent,
            )
        }
    }

    fun scheduleMidnightWidgetSync(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val tz = TimeZone.currentSystemDefault()
        val now = Clock.System.now()
        val tomorrow = now.toLocalDateTime(tz).date.plus(1, DateTimeUnit.DAY)
        val midnightMillis = LocalDateTime(tomorrow, LocalTime(0, 0, 5))
            .toInstant(tz)
            .toEpochMilliseconds()

        val intent = Intent(context, SunsetAlarmReceiver::class.java).apply {
            action = SunsetAlarmReceiver.ACTION_MIDNIGHT_SYNC
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            MIDNIGHT_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC,
            midnightMillis,
            pendingIntent,
        )
    }

    fun cancelScheduledAlarms(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, SunsetAlarmReceiver::class.java).apply {
            action = SunsetAlarmReceiver.ACTION_SUNSET_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            SUNSET_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}
