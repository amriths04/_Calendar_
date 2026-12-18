package com.example

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.example.data.WidgetSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CalendarWidgetProvider : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = CalendarGlanceWidget()

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        MidnightWidgetReceiver.scheduleNextMidnightAlarm(context)
        triggerAllWidgetsUpdate(context)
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

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
    }

    companion object {
        private val updateScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun triggerAllWidgetsUpdate(context: Context) {
            val appContext = context.applicationContext
            updateScope.launch {
                CalendarGlanceWidget.refreshAll(appContext)
            }
        }
    }
}
