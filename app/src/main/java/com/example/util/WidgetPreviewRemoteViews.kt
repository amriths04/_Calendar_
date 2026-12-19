package com.example.util

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.CalendarWidgetProvider
import com.example.CalendarWidgetWideProvider
import com.example.MainActivity
import com.example.R
import com.example.WidgetSizeOption
import com.example.data.WidgetSettings
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Shared RemoteViews renderer for BOTH:
 * 1. The system AppWidgetManager.requestPinAppWidget() confirmation preview dialog.
 * 2. Live placed home-screen 3x3 and 4x3 calendar widgets (direct AppWidgetProvider updates,
 *    bypassing Glance SessionWorker/DataStore/ActionCallback reflection so taps and theme
 *    changes always apply synchronously and reliably in both debug and release/R8 builds).
 */
object WidgetPreviewRemoteViews {

    private const val TAG = "CalendarWidget"

    const val ACTION_PREV_MONTH = "com.example.calendarplus.ACTION_WIDGET_PREV_MONTH"
    const val ACTION_NEXT_MONTH = "com.example.calendarplus.ACTION_WIDGET_NEXT_MONTH"
    const val ACTION_TODAY = "com.example.calendarplus.ACTION_WIDGET_TODAY"

    private const val REQ_CODE_PREV = 1
    private const val REQ_CODE_NEXT = 2
    private const val REQ_CODE_TODAY = 3
    private const val REQ_CODE_OPEN_APP = 4

    private val WEEK_HEADER_IDS = intArrayOf(
        R.id.week_header_0,
        R.id.week_header_1,
        R.id.week_header_2,
        R.id.week_header_3,
        R.id.week_header_4,
        R.id.week_header_5,
        R.id.week_header_6
    )

    private val CELL_TEXT_IDS = intArrayOf(
        R.id.cell_0, R.id.cell_1, R.id.cell_2, R.id.cell_3, R.id.cell_4, R.id.cell_5, R.id.cell_6,
        R.id.cell_7, R.id.cell_8, R.id.cell_9, R.id.cell_10, R.id.cell_11, R.id.cell_12, R.id.cell_13,
        R.id.cell_14, R.id.cell_15, R.id.cell_16, R.id.cell_17, R.id.cell_18, R.id.cell_19, R.id.cell_20,
        R.id.cell_21, R.id.cell_22, R.id.cell_23, R.id.cell_24, R.id.cell_25, R.id.cell_26, R.id.cell_27,
        R.id.cell_28, R.id.cell_29, R.id.cell_30, R.id.cell_31, R.id.cell_32, R.id.cell_33, R.id.cell_34,
        R.id.cell_35, R.id.cell_36, R.id.cell_37, R.id.cell_38, R.id.cell_39, R.id.cell_40, R.id.cell_41
    )

    private val CELL_TODAY_BG_IDS = intArrayOf(
        R.id.cell_bg_0, R.id.cell_bg_1, R.id.cell_bg_2, R.id.cell_bg_3, R.id.cell_bg_4, R.id.cell_bg_5, R.id.cell_bg_6,
        R.id.cell_bg_7, R.id.cell_bg_8, R.id.cell_bg_9, R.id.cell_bg_10, R.id.cell_bg_11, R.id.cell_bg_12, R.id.cell_bg_13,
        R.id.cell_bg_14, R.id.cell_bg_15, R.id.cell_bg_16, R.id.cell_bg_17, R.id.cell_bg_18, R.id.cell_bg_19, R.id.cell_bg_20,
        R.id.cell_bg_21, R.id.cell_bg_22, R.id.cell_bg_23, R.id.cell_bg_24, R.id.cell_bg_25, R.id.cell_bg_26, R.id.cell_bg_27,
        R.id.cell_bg_28, R.id.cell_bg_29, R.id.cell_bg_30, R.id.cell_bg_31, R.id.cell_bg_32, R.id.cell_bg_33, R.id.cell_bg_34,
        R.id.cell_bg_35, R.id.cell_bg_36, R.id.cell_bg_37, R.id.cell_bg_38, R.id.cell_bg_39, R.id.cell_bg_40, R.id.cell_bg_41
    )

    fun build(
        context: Context,
        sizeOption: WidgetSizeOption,
        targetMonth: YearMonth = YearMonth.now(),
        today: LocalDate = LocalDate.now(),
        appWidgetId: Int? = null,
        providerClass: Class<*>? = null,
        monthOffset: Int = 0,
        overrideWidthDp: Float? = null,
        overrideHeightDp: Float? = null
    ): RemoteViews {
        val (layoutRes, defaultWidthDp, defaultHeightDp) = when (sizeOption) {
            WidgetSizeOption.SIZE_3X3 -> Triple(R.layout.widget_preview_layout, 240f, 240f)
            WidgetSizeOption.SIZE_4X3 -> Triple(R.layout.widget_preview_4x3_layout, 320f, 240f)
        }
        val widthDp = overrideWidthDp?.takeIf { it.isFinite() && it > 20f } ?: defaultWidthDp
        val heightDp = overrideHeightDp?.takeIf { it.isFinite() && it > 20f } ?: defaultHeightDp

        val remoteViews = RemoteViews(context.packageName, layoutRes)

        val isDark = WidgetSettings.isDarkMode(context)
        val theme = WidgetSettings.getTheme(context)
        val firstDayOfWeek = WidgetSettings.getFirstDayOfWeek(context)
        val appearanceStyle = WidgetSettings.getAppearanceStyle(context)
        val glassOpacityPercent = WidgetSettings.getGlassOpacityPercent(context)
        val useTranslucent = appearanceStyle.isTranslucentEffective(Build.VERSION.SDK_INT)

        // 1. Background bitmap matching Lucent smoky glass or Classic Solid exactly
        val bgBitmap = if (useTranslucent) {
            LucentGlassUtil.getOrCreateOpticalGlassBitmap(
                context = context,
                isDark = isDark,
                opacityPercent = glassOpacityPercent,
                widthDp = widthDp,
                heightDp = heightDp
            )
        } else {
            createSolidCardBitmap(isDark = isDark, widthDp = widthDp, heightDp = heightDp)
        }
        remoteViews.setImageViewBitmap(R.id.widget_preview_bg_image, bgBitmap)

        // 2. Dynamic text and icon colors bound to app theme
        val textPrimary = if (isDark) Color.White.toArgb() else Color(0xFF18191C).toArgb()
        val textSecondary = if (isDark) Color(0xFFA0A3A8).toArgb() else Color(0xFF4A4C52).toArgb()
        val textSunday = Color(0xFFFF3B30).toArgb()
        val textMuted = if (isDark) {
            Color.White.copy(alpha = 0.34f).toArgb()
        } else {
            Color(0xFF18191C).copy(alpha = 0.38f).toArgb()
        }
        val accentColor = Color(theme.primaryColor).toArgb()

        val monthTitle = targetMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
        remoteViews.setTextViewText(R.id.widget_month_title, monthTitle)
        remoteViews.setTextColor(R.id.widget_month_title, textPrimary)

        // 3. Today pill (shown on live widgets when navigated away from the current month)
        if (appWidgetId != null && monthOffset != 0) {
            remoteViews.setViewVisibility(R.id.widget_today_btn, View.VISIBLE)
            remoteViews.setTextColor(R.id.widget_today_btn, accentColor)
            remoteViews.setInt(
                R.id.widget_today_btn,
                "setBackgroundResource",
                if (isDark) R.drawable.widget_today_pill_bg_dark else R.drawable.widget_today_pill_bg_light
            )
        } else {
            remoteViews.setViewVisibility(R.id.widget_today_btn, View.GONE)
        }

        // 4. Navigation arrows synced with Light/Dark theme
        remoteViews.setImageViewResource(
            R.id.btn_prev_month,
            if (isDark) R.drawable.ic_chevron_left_white else R.drawable.ic_chevron_left
        )
        remoteViews.setImageViewResource(
            R.id.btn_next_month,
            if (isDark) R.drawable.ic_chevron_right_white else R.drawable.ic_chevron_right
        )

        // 5. Wire direct PendingIntents for live widgets (never needed for static dialog previews)
        if (appWidgetId != null && providerClass != null) {
            remoteViews.setOnClickPendingIntent(
                R.id.btn_prev_month,
                createActionPendingIntent(context, providerClass, ACTION_PREV_MONTH, appWidgetId, REQ_CODE_PREV)
            )
            remoteViews.setOnClickPendingIntent(
                R.id.btn_next_month,
                createActionPendingIntent(context, providerClass, ACTION_NEXT_MONTH, appWidgetId, REQ_CODE_NEXT)
            )
            remoteViews.setOnClickPendingIntent(
                R.id.widget_today_btn,
                createActionPendingIntent(context, providerClass, ACTION_TODAY, appWidgetId, REQ_CODE_TODAY)
            )

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId * 10 + REQ_CODE_OPEN_APP,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            remoteViews.setOnClickPendingIntent(R.id.widget_month_title, openAppPendingIntent)
            remoteViews.setOnClickPendingIntent(R.id.widget_grid_container, openAppPendingIntent)
        }

        // 6. Weekday headers synced with firstDayOfWeek and Sunday accent
        val headers = if (firstDayOfWeek == 1) {
            listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        } else {
            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        }
        for (i in 0 until 7) {
            val header = headers[i]
            val headerId = WEEK_HEADER_IDS[i]
            remoteViews.setTextViewText(headerId, header)
            remoteViews.setTextColor(headerId, if (header == "Sun") textSunday else textSecondary)
        }

        // 7. Real 6x7 day grid + today accent circle
        val daysInMonth = targetMonth.lengthOfMonth()
        val firstOfMonth = targetMonth.atDay(1)
        val dayOfWeekVal = firstOfMonth.dayOfWeek.value // 1 (Mon) .. 7 (Sun)
        val startOffset = if (firstDayOfWeek == 1) {
            dayOfWeekVal - 1
        } else {
            if (dayOfWeekVal == 7) 0 else dayOfWeekVal
        }

        val prevMonth = targetMonth.minusMonths(1)
        val prevMonthLength = prevMonth.lengthOfMonth()
        val nextMonth = targetMonth.plusMonths(1)

        for (idx in 0 until 42) {
            val colIdx = idx % 7
            val isSundayCol = if (firstDayOfWeek == 1) colIdx == 6 else colIdx == 0

            val date: LocalDate
            val isCurrentMonth: Boolean
            when {
                idx < startOffset -> {
                    val day = prevMonthLength - startOffset + 1 + idx
                    date = prevMonth.atDay(day)
                    isCurrentMonth = false
                }
                idx < startOffset + daysInMonth -> {
                    val day = idx - startOffset + 1
                    date = targetMonth.atDay(day)
                    isCurrentMonth = true
                }
                else -> {
                    val day = idx - startOffset - daysInMonth + 1
                    date = nextMonth.atDay(day)
                    isCurrentMonth = false
                }
            }

            val isToday = isCurrentMonth && date.isEqual(today)
            val cellId = CELL_TEXT_IDS[idx]
            val cellBgId = CELL_TODAY_BG_IDS[idx]

            remoteViews.setTextViewText(cellId, date.dayOfMonth.toString())
            if (isToday) {
                remoteViews.setViewVisibility(cellBgId, View.VISIBLE)
                remoteViews.setInt(cellBgId, "setColorFilter", accentColor)
                remoteViews.setTextColor(cellId, android.graphics.Color.WHITE)
            } else {
                remoteViews.setViewVisibility(cellBgId, View.GONE)
                val color = when {
                    !isCurrentMonth -> textMuted
                    isSundayCol -> textSunday
                    else -> textPrimary
                }
                remoteViews.setTextColor(cellId, color)
            }
        }

        return remoteViews
    }

    fun updateWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        sizeOption: WidgetSizeOption,
        providerClass: Class<*>,
        options: Bundle? = null
    ) {
        try {
            val resolvedOptions = options ?: appWidgetManager.getAppWidgetOptions(appWidgetId)
            val minW = resolvedOptions?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
            val maxH = resolvedOptions?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0) ?: 0
            val overrideWidthDp = if (minW > 20) minW.toFloat() else null
            val overrideHeightDp = if (maxH > 20) maxH.toFloat() else null

            val today = LocalDate.now()
            val monthOffset = WidgetSettings.getWidgetMonthOffset(context, appWidgetId)
            val targetMonth = YearMonth.from(today).plusMonths(monthOffset.toLong())

            val remoteViews = build(
                context = context,
                sizeOption = sizeOption,
                targetMonth = targetMonth,
                today = today,
                appWidgetId = appWidgetId,
                providerClass = providerClass,
                monthOffset = monthOffset,
                overrideWidthDp = overrideWidthDp,
                overrideHeightDp = overrideHeightDp
            )
            appWidgetManager.updateAppWidget(appWidgetId, remoteViews)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update widget id=$appWidgetId", e)
        }
    }

    fun updateAllWidgets(context: Context) {
        val appContext = context.applicationContext
        val appWidgetManager = AppWidgetManager.getInstance(appContext) ?: return

        try {
            val ids3x3 = appWidgetManager.getAppWidgetIds(
                ComponentName(appContext, CalendarWidgetProvider::class.java)
            )
            for (id in ids3x3) {
                updateWidget(
                    context = appContext,
                    appWidgetManager = appWidgetManager,
                    appWidgetId = id,
                    sizeOption = WidgetSizeOption.SIZE_3X3,
                    providerClass = CalendarWidgetProvider::class.java
                )
            }

            val ids4x3 = appWidgetManager.getAppWidgetIds(
                ComponentName(appContext, CalendarWidgetWideProvider::class.java)
            )
            for (id in ids4x3) {
                updateWidget(
                    context = appContext,
                    appWidgetManager = appWidgetManager,
                    appWidgetId = id,
                    sizeOption = WidgetSizeOption.SIZE_4X3,
                    providerClass = CalendarWidgetWideProvider::class.java
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update all widgets", e)
        }
    }

    /**
     * Handles direct navigation broadcast actions from home-screen widgets.
     * Returns true if the intent action belonged to widget navigation.
     */
    fun handleAction(
        context: Context,
        intent: Intent,
        providerClass: Class<*>,
        sizeOption: WidgetSizeOption
    ): Boolean {
        val action = intent.action ?: return false
        if (action != ACTION_PREV_MONTH && action != ACTION_NEXT_MONTH && action != ACTION_TODAY) {
            return false
        }

        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            return true
        }

        val currentOffset = WidgetSettings.getWidgetMonthOffset(context, appWidgetId)
        val nextOffset = when (action) {
            ACTION_PREV_MONTH -> currentOffset - 1
            ACTION_NEXT_MONTH -> currentOffset + 1
            ACTION_TODAY -> 0
            else -> currentOffset
        }
        WidgetSettings.setWidgetMonthOffset(context, appWidgetId, nextOffset)

        val appWidgetManager = AppWidgetManager.getInstance(context)
        if (appWidgetManager != null) {
            updateWidget(
                context = context,
                appWidgetManager = appWidgetManager,
                appWidgetId = appWidgetId,
                sizeOption = sizeOption,
                providerClass = providerClass
            )
        }
        return true
    }

    private fun createActionPendingIntent(
        context: Context,
        providerClass: Class<*>,
        action: String,
        appWidgetId: Int,
        actionCode: Int
    ): PendingIntent {
        val intent = Intent(context, providerClass).apply {
            this.action = action
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        return PendingIntent.getBroadcast(
            context,
            appWidgetId * 10 + actionCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createSolidCardBitmap(isDark: Boolean, widthDp: Float, heightDp: Float): Bitmap {
        val aspect = (widthDp / heightDp).coerceIn(0.5f, 2.5f)
        val bmpW = 320
        val bmpH = (bmpW / aspect).roundToInt().coerceIn(160, 384)
        val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val pxPerDp = min(bmpW / widthDp, bmpH / heightDp)
        val cornerPx = (24f * pxPerDp).coerceIn(14f, min(bmpW, bmpH) * 0.25f)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDark) Color(0xFF1B1C1E).toArgb() else Color(0xFFF4F4F6).toArgb()
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDark) Color(0x33FFFFFF).toArgb() else Color(0x1A000000).toArgb()
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        val rect = RectF(0.75f, 0.75f, bmpW - 0.75f, bmpH - 0.75f)
        canvas.drawRoundRect(rect, cornerPx, cornerPx, bgPaint)
        canvas.drawRoundRect(rect, cornerPx, cornerPx, strokePaint)
        return bitmap
    }
}
