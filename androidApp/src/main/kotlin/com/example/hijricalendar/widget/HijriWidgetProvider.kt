package com.example.hijricalendar.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.example.hijricalendar.MainActivity
import com.example.hijricalendar.R
import com.example.hijricalendar.data.CalendarRepository
import com.example.hijricalendar.data.HijriMonths
import com.example.hijricalendar.platform.AndroidAppBridge
import com.example.hijricalendar.ui.lunarPhaseLabel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class HijriWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        ensureBridge(context)
        for (appWidgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        ensureBridge(context)
        updateSingleWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action == Intent.ACTION_DATE_CHANGED || action == Intent.ACTION_TIMEZONE_CHANGED) {
            ensureBridge(context)
            updateAllWidgets(context)
        }
    }

    companion object {

        fun updateAllWidgets(context: Context) {
            ensureBridge(context)
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, HijriWidgetProvider::class.java)
            val widgetIds = appWidgetManager.getAppWidgetIds(componentName)
            for (id in widgetIds) {
                updateSingleWidget(context, appWidgetManager, id)
            }
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
        ) {
            val views = RemoteViews(context.packageName, R.layout.hijri_widget)

            // Tap anywhere on widget to open MainActivity.
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val clickPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, clickPendingIntent)

            val state = CalendarRepository.shared.refresh(triggerSideEffects = false)
            val hijriDate = state.currentDate
            views.setImageViewBitmap(R.id.widget_skyline, WidgetArt.skylineBitmap(900, 330))
            views.setImageViewBitmap(R.id.widget_moon, WidgetArt.moonBitmap(hijriDate?.day ?: 1, 256))
            views.setTextViewText(R.id.widget_phase_label, if (hijriDate != null) lunarPhaseLabel(hijriDate.day) else "")

            val minWidthDp = appWidgetManager.getAppWidgetOptions(appWidgetId)
                .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
            val gregorianPattern = if (minWidthDp >= 260) "MMM dd, yyyy" else "MMM d, yy"
            val gregorianText = LocalDate.now().format(
                DateTimeFormatter.ofPattern(gregorianPattern, Locale.getDefault())
            )

            if (hijriDate == null) {
                views.setTextViewText(R.id.widget_arabic_month, "التقويم الهجري")
                views.setTextViewText(R.id.widget_arabic_day, "—")
                views.setViewVisibility(R.id.widget_pending_badge, View.GONE)
                views.setViewVisibility(R.id.widget_columns_container, View.GONE)
                views.setViewVisibility(R.id.widget_empty_state, View.VISIBLE)
            } else {
                views.setTextViewText(
                    R.id.widget_arabic_month,
                    HijriMonths.arabicName(hijriDate.month),
                )
                views.setTextViewText(
                    R.id.widget_arabic_day,
                    HijriMonths.toArabicNumerals(hijriDate.day),
                )
                views.setViewVisibility(
                    R.id.widget_pending_badge,
                    if (state.needsConfirmation) View.VISIBLE else View.GONE,
                )
                views.setViewVisibility(R.id.widget_empty_state, View.GONE)
                views.setViewVisibility(R.id.widget_columns_container, View.VISIBLE)
                views.setTextViewText(R.id.widget_gregorian_date, gregorianText)
                views.setTextViewText(R.id.widget_hijri_month_day, hijriDate.monthAndDayLabel())
                views.setTextViewText(R.id.widget_hijri_year, hijriDate.yearLabel())
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun ensureBridge(context: Context) {
            if (!AndroidAppBridge.isInitialized()) {
                AndroidAppBridge.init(
                    context = context.applicationContext,
                    notificationIconResId = R.drawable.ic_notification_moon,
                    reloadWidgets = { updateAllWidgets(context.applicationContext) },
                )
            }
        }
    }
}
