package com.example

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.example.data.WidgetSettings
import com.example.util.WidgetPreviewRemoteViews

class CalendarWidgetWideProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        if (WidgetPreviewRemoteViews.handleAction(
                context = context,
                intent = intent,
                providerClass = CalendarWidgetWideProvider::class.java,
                sizeOption = WidgetSizeOption.SIZE_4X3
            )
        ) {
            return
        }
        super.onReceive(context, intent)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            WidgetPreviewRemoteViews.updateWidget(
                context = context,
                appWidgetManager = appWidgetManager,
                appWidgetId = appWidgetId,
                sizeOption = WidgetSizeOption.SIZE_4X3,
                providerClass = CalendarWidgetWideProvider::class.java,
                options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            )
        }
        MidnightWidgetReceiver.scheduleNextMidnightAlarm(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        WidgetPreviewRemoteViews.updateWidget(
            context = context,
            appWidgetManager = appWidgetManager,
            appWidgetId = appWidgetId,
            sizeOption = WidgetSizeOption.SIZE_4X3,
            providerClass = CalendarWidgetWideProvider::class.java,
            options = newOptions
        )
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
