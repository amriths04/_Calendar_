package com.example

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.example.data.WidgetAppearanceStyle
import com.example.data.WidgetSettings
import com.example.data.WidgetTheme
import com.example.util.WidgetPreviewRemoteViews
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WidgetBehaviorTest {

    @Test
    fun `month navigation updates widget month title and Today button`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = AppWidgetManager.getInstance(context)
        val shadowManager = shadowOf(manager)
        val widgetId = shadowManager.createWidget(
            CalendarWidgetProvider::class.java,
            R.layout.widget_preview_layout
        )

        val formatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
        val currentMonth = YearMonth.now()

        // Tap Next Month
        val provider = CalendarWidgetProvider()
        provider.onReceive(
            context,
            Intent(context, CalendarWidgetProvider::class.java).apply {
                action = WidgetPreviewRemoteViews.ACTION_NEXT_MONTH
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            }
        )
        assertEquals(1, WidgetSettings.getWidgetMonthOffset(context, widgetId))
        var view = shadowManager.getViewFor(widgetId)
        assertNotNull(view)
        assertEquals(
            currentMonth.plusMonths(1).format(formatter),
            view.findViewById<TextView>(R.id.widget_month_title).text.toString()
        )
        assertEquals(View.VISIBLE, view.findViewById<TextView>(R.id.widget_today_btn).visibility)

        // Tap Today to return to current month
        provider.onReceive(
            context,
            Intent(context, CalendarWidgetProvider::class.java).apply {
                action = WidgetPreviewRemoteViews.ACTION_TODAY
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            }
        )
        assertEquals(0, WidgetSettings.getWidgetMonthOffset(context, widgetId))
        view = shadowManager.getViewFor(widgetId)
        assertEquals(
            currentMonth.format(formatter),
            view.findViewById<TextView>(R.id.widget_month_title).text.toString()
        )
        assertEquals(View.GONE, view.findViewById<TextView>(R.id.widget_today_btn).visibility)

        // Tap Prev Month
        provider.onReceive(
            context,
            Intent(context, CalendarWidgetProvider::class.java).apply {
                action = WidgetPreviewRemoteViews.ACTION_PREV_MONTH
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            }
        )
        assertEquals(-1, WidgetSettings.getWidgetMonthOffset(context, widgetId))
        view = shadowManager.getViewFor(widgetId)
        assertEquals(
            currentMonth.minusMonths(1).format(formatter),
            view.findViewById<TextView>(R.id.widget_month_title).text.toString()
        )
        assertEquals(View.VISIBLE, view.findViewById<TextView>(R.id.widget_today_btn).visibility)
    }

    @Test
    fun `app theme changes immediately update both 3x3 and 4x3 widgets while keeping independent offsets`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = AppWidgetManager.getInstance(context)
        val shadowManager = shadowOf(manager)
        val id3x3 = shadowManager.createWidget(
            CalendarWidgetProvider::class.java,
            R.layout.widget_preview_layout
        )
        val id4x3 = shadowManager.createWidget(
            CalendarWidgetWideProvider::class.java,
            R.layout.widget_preview_4x3_layout
        )

        val formatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
        val currentMonth = YearMonth.now()

        // Navigate 3x3 forward (+1) and 4x3 backward (-1)
        CalendarWidgetProvider().onReceive(
            context,
            Intent(context, CalendarWidgetProvider::class.java).apply {
                action = WidgetPreviewRemoteViews.ACTION_NEXT_MONTH
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id3x3)
            }
        )
        CalendarWidgetWideProvider().onReceive(
            context,
            Intent(context, CalendarWidgetWideProvider::class.java).apply {
                action = WidgetPreviewRemoteViews.ACTION_PREV_MONTH
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id4x3)
            }
        )

        // Change app settings: Dark mode + Emerald Teal + Lucent + Sunday start
        WidgetSettings.setDarkMode(context, true)
        WidgetSettings.setTheme(context, WidgetTheme.EMERALD_TEAL)
        WidgetSettings.setAppearanceStyle(context, WidgetAppearanceStyle.TRANSLUCENT)
        WidgetSettings.setGlassOpacityPercent(context, 40)
        WidgetSettings.setFirstDayOfWeek(context, 7)

        CalendarWidgetProvider.triggerAllWidgetsUpdate(context)

        val view3x3 = shadowManager.getViewFor(id3x3)
        val view4x3 = shadowManager.getViewFor(id4x3)

        // Both switched to Dark mode (white title text)
        assertEquals(Color.WHITE, view3x3.findViewById<TextView>(R.id.widget_month_title).currentTextColor)
        assertEquals(Color.WHITE, view4x3.findViewById<TextView>(R.id.widget_month_title).currentTextColor)

        // Both applied Emerald Teal accent on Today button
        assertEquals(
            WidgetTheme.EMERALD_TEAL.primaryColor.toInt(),
            view3x3.findViewById<TextView>(R.id.widget_today_btn).currentTextColor
        )
        assertEquals(
            WidgetTheme.EMERALD_TEAL.primaryColor.toInt(),
            view4x3.findViewById<TextView>(R.id.widget_today_btn).currentTextColor
        )

        // Both applied Sunday first day of week
        assertEquals("Sun", view3x3.findViewById<TextView>(R.id.week_header_0).text.toString())
        assertEquals("Sun", view4x3.findViewById<TextView>(R.id.week_header_0).text.toString())

        // Both rendered Lucent bitmap background
        assertNotNull(view3x3.findViewById<ImageView>(R.id.widget_preview_bg_image).drawable)
        assertNotNull(view4x3.findViewById<ImageView>(R.id.widget_preview_bg_image).drawable)

        // Independent month offsets preserved
        assertEquals(
            currentMonth.plusMonths(1).format(formatter),
            view3x3.findViewById<TextView>(R.id.widget_month_title).text.toString()
        )
        assertEquals(
            currentMonth.minusMonths(1).format(formatter),
            view4x3.findViewById<TextView>(R.id.widget_month_title).text.toString()
        )

        // Switch back to Light + Classic Solid and verify immediate update
        WidgetSettings.setDarkMode(context, false)
        WidgetSettings.setAppearanceStyle(context, WidgetAppearanceStyle.CLASSIC_SOLID)
        CalendarWidgetProvider.triggerAllWidgetsUpdate(context)

        val lightView3x3 = shadowManager.getViewFor(id3x3)
        assertEquals(
            Color.parseColor("#18191C"),
            lightView3x3.findViewById<TextView>(R.id.widget_month_title).currentTextColor
        )
    }
}
