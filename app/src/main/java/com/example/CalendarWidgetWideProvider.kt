package com.example

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.example.data.WidgetSettings

class CalendarWidgetWideProvider : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = CalendarGlanceWidget()

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        MidnightWidgetReceiver.scheduleNextMidnightAlarm(context)
        CalendarWidgetProvider.triggerAllWidgetsUpdate(context)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        MidnightWidgetReceiver.scheduleNextMidnightAlarm(context)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        for (appWidgetId in appWidgetIds) {
            WidgetSettings.clearWidgetMonthOffset(context, appWidgetId)
        }
    }
}
