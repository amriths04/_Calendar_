package com.example

import android.content.Context
import android.os.Build
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.data.GridDay
import com.example.data.WidgetSettings
import com.example.data.WidgetTheme
import com.example.util.LucentGlassUtil
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

class CalendarGlanceWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            // Read revision so state bumps force recomposition
            val revision = prefs[KEY_REVISION] ?: 0
            val monthOffset = prefs[KEY_MONTH_OFFSET] ?: 0

            val isDark = WidgetSettings.isDarkMode(context)
            val theme = WidgetSettings.getTheme(context)
            val firstDayOfWeek = WidgetSettings.getFirstDayOfWeek(context)
            val appearanceStyle = WidgetSettings.getAppearanceStyle(context)
            val glassOpacityPercent = WidgetSettings.getGlassOpacityPercent(context)

            GlanceTheme(colors = resolveColorProviders(context, isDark)) {
                CalendarGlanceContent(
                    isDark = isDark,
                    theme = theme,
                    firstDayOfWeek = firstDayOfWeek,
                    useTranslucent = appearanceStyle.isTranslucentEffective(Build.VERSION.SDK_INT),
                    glassOpacityPercent = glassOpacityPercent,
                    monthOffset = monthOffset,
                    revision = revision
                )
            }
        }
    }

    @Composable
    private fun CalendarGlanceContent(
        isDark: Boolean,
        theme: WidgetTheme,
        firstDayOfWeek: Int,
        useTranslucent: Boolean,
        glassOpacityPercent: Int,
        monthOffset: Int,
        revision: Int
    ) {
        val context = LocalContext.current
        val currentSize = LocalSize.current
        val rawWidthDp = currentSize.width.value
        val rawHeightDp = currentSize.height.value
        val safeWidthDp = if (rawWidthDp.isFinite() && rawWidthDp > 20f) rawWidthDp else 320f
        val safeHeightDp = if (rawHeightDp.isFinite() && rawHeightDp > 20f) rawHeightDp else 253f

        val classicSolidBackgroundColor = if (isDark) {
            Color(0xFF1B1C1E)
        } else {
            Color(0xFFF4F4F6)
        }

        val textColorPrimary = if (isDark) Color.White else Color(0xFF18191C)
        val textColorSecondary = if (isDark) Color(0xFFA0A3A8) else Color(0xFF4A4C52)
        val textColorSunday = Color(0xFFFF3B30)
        val textColorMuted = if (isDark) Color.White.copy(alpha = 0.34f) else Color(0xFF18191C).copy(alpha = 0.38f)
        val accentColor = Color(theme.primaryColor)

        if (useTranslucent) {
            val opticalGlassBitmap = remember(isDark, glassOpacityPercent, safeWidthDp, safeHeightDp) {
                LucentGlassUtil.getOrCreateOpticalGlassBitmap(
                    context = context,
                    isDark = isDark,
                    opacityPercent = glassOpacityPercent,
                    widthDp = safeWidthDp,
                    heightDp = safeHeightDp
                )
            }
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(24.dp)
            ) {
                Image(
                    provider = ImageProvider(opticalGlassBitmap),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(24.dp)
                )
                CalendarBody(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    isDark = isDark,
                    monthOffset = monthOffset,
                    firstDayOfWeek = firstDayOfWeek,
                    textColorPrimary = textColorPrimary,
                    textColorSecondary = textColorSecondary,
                    textColorSunday = textColorSunday,
                    textColorMuted = textColorMuted,
                    accentColor = accentColor
                )
            }
        } else {
            // Android 16 and below: Opaque classic card style (alpha = 1.0f)
            CalendarBody(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(24.dp)
                    .background(classicSolidBackgroundColor)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                isDark = isDark,
                monthOffset = monthOffset,
                firstDayOfWeek = firstDayOfWeek,
                textColorPrimary = textColorPrimary,
                textColorSecondary = textColorSecondary,
                textColorSunday = textColorSunday,
                textColorMuted = textColorMuted,
                accentColor = accentColor
            )
        }
    }

    @Composable
    private fun CalendarBody(
        modifier: GlanceModifier,
        isDark: Boolean,
        monthOffset: Int,
        firstDayOfWeek: Int,
        textColorPrimary: Color,
        textColorSecondary: Color,
        textColorSunday: Color,
        textColorMuted: Color,
        accentColor: Color
    ) {
        val today = LocalDate.now()
        val targetDate = today.plusMonths(monthOffset.toLong())
        val targetYearMonth = YearMonth.of(targetDate.year, targetDate.month)
        val monthTitle = targetYearMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))

        val headers = if (firstDayOfWeek == 1) {
            listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        } else {
            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        }

        val cellsList = buildMonthGrid(targetYearMonth, firstDayOfWeek)

        Column(modifier = modifier) {
            // Top Header Row
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = monthTitle,
                    style = TextStyle(
                        color = ColorProvider(textColorPrimary),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier
                        .defaultWeight()
                        .padding(start = 4.dp, top = 2.dp, bottom = 2.dp)
                        .clickable(actionStartActivity<MainActivity>())
                )

                if (monthOffset != 0) {
                    Box(
                        modifier = GlanceModifier
                            .cornerRadius(14.dp)
                            .background(accentColor.copy(alpha = 0.16f))
                            .clickable(actionRunCallback<TodayAction>())
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Today",
                            style = TextStyle(
                                color = ColorProvider(accentColor),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(4.dp))
                }

                Box(
                    modifier = GlanceModifier
                        .size(34.dp)
                        .cornerRadius(17.dp)
                        .clickable(actionRunCallback<PrevMonthAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(
                            if (isDark) R.drawable.ic_chevron_left_white else R.drawable.ic_chevron_left
                        ),
                        contentDescription = "Previous Month",
                        modifier = GlanceModifier.size(18.dp),
                        colorFilter = ColorFilter.tint(ColorProvider(textColorPrimary))
                    )
                }

                Box(
                    modifier = GlanceModifier
                        .size(34.dp)
                        .cornerRadius(17.dp)
                        .clickable(actionRunCallback<NextMonthAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(
                            if (isDark) R.drawable.ic_chevron_right_white else R.drawable.ic_chevron_right
                        ),
                        contentDescription = "Next Month",
                        modifier = GlanceModifier.size(18.dp),
                        colorFilter = ColorFilter.tint(ColorProvider(textColorPrimary))
                    )
                }
            }

            // Weekday Headers Row
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                headers.forEach { header ->
                    val isSunday = header == "Sun"
                    Box(
                        modifier = GlanceModifier.defaultWeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = header,
                            style = TextStyle(
                                color = ColorProvider(if (isSunday) textColorSunday else textColorSecondary),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            ),
                            maxLines = 1
                        )
                    }
                }
            }

            // 6x7 Calendar Grid
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
            ) {
                for (rowIdx in 0 until 6) {
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .defaultWeight(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (colIdx in 0 until 7) {
                            val idx = rowIdx * 7 + colIdx
                            val gridDay = cellsList[idx]
                            val isSundayCol = if (firstDayOfWeek == 1) colIdx == 6 else colIdx == 0
                            val isToday = gridDay.localDate.isEqual(today) && gridDay.isCurrentMonth

                            Box(
                                modifier = GlanceModifier
                                    .defaultWeight()
                                    .fillMaxHeight()
                                    .clickable(actionStartActivity<MainActivity>()),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isToday) {
                                    Box(
                                        modifier = GlanceModifier
                                            .size(28.dp)
                                            .cornerRadius(14.dp)
                                            .background(accentColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = gridDay.dayNumber.toString(),
                                            style = TextStyle(
                                                color = ColorProvider(Color.White),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            ),
                                            maxLines = 1
                                        )
                                    }
                                } else {
                                    val cellTextColor = when {
                                        !gridDay.isCurrentMonth -> textColorMuted
                                        isSundayCol -> textColorSunday
                                        else -> textColorPrimary
                                    }
                                    Text(
                                        text = gridDay.dayNumber.toString(),
                                        style = TextStyle(
                                            color = ColorProvider(cellTextColor),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            textAlign = TextAlign.Center
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun buildMonthGrid(targetYearMonth: YearMonth, firstDayOfWeek: Int): List<GridDay> {
        val lengthOfMonth = targetYearMonth.lengthOfMonth()
        val firstOfMonth = targetYearMonth.atDay(1)
        val dayOfWeekVal = firstOfMonth.dayOfWeek.value // 1 (Mon) .. 7 (Sun)

        val startOffset = if (firstDayOfWeek == 1) {
            dayOfWeekVal - 1
        } else {
            if (dayOfWeekVal == 7) 0 else dayOfWeekVal
        }

        val cellsList = ArrayList<GridDay>(42)

        val prevMonth = targetYearMonth.minusMonths(1)
        val prevMonthLength = prevMonth.lengthOfMonth()
        for (i in (prevMonthLength - startOffset + 1)..prevMonthLength) {
            cellsList.add(GridDay(i, false, prevMonth.atDay(i)))
        }

        for (i in 1..lengthOfMonth) {
            cellsList.add(GridDay(i, true, targetYearMonth.atDay(i)))
        }

        val remaining = 42 - cellsList.size
        val nextMonth = targetYearMonth.plusMonths(1)
        for (i in 1..remaining) {
            cellsList.add(GridDay(i, false, nextMonth.atDay(i)))
        }

        return cellsList
    }

    private fun resolveColorProviders(context: Context, isDark: Boolean): androidx.glance.color.ColorProviders {
        val scheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } catch (e: Exception) {
                if (isDark) FallbackDarkColorScheme else FallbackLightColorScheme
            }
        } else {
            if (isDark) FallbackDarkColorScheme else FallbackLightColorScheme
        }
        return ColorProviders(light = scheme, dark = scheme)
    }

    companion object {
        val KEY_MONTH_OFFSET = intPreferencesKey("widget_month_offset")
        val KEY_REVISION = intPreferencesKey("widget_revision")

        private val FallbackLightColorScheme = lightColorScheme(
            surfaceVariant = Color(0xFFDBEAFE)
        )

        private val FallbackDarkColorScheme = darkColorScheme(
            surfaceVariant = Color(0xFF1E293B)
        )

        suspend fun refreshAll(context: Context) {
            try {
                val manager = GlanceAppWidgetManager(context)
                val glanceIds = manager.getGlanceIds(CalendarGlanceWidget::class.java)
                val widget = CalendarGlanceWidget()
                for (glanceId in glanceIds) {
                    updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                        val nextRev = (prefs[KEY_REVISION] ?: 0) + 1
                        prefs.toMutablePreferences().apply {
                            this[KEY_REVISION] = nextRev
                        }
                    }
                    widget.update(context, glanceId)
                }
                if (glanceIds.isEmpty()) {
                    widget.updateAll(context)
                }
            } catch (e: Exception) {
                // Safe guard if widget manager is unavailable
            }
        }
    }
}

class PrevMonthAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            val currentOffset = prefs[CalendarGlanceWidget.KEY_MONTH_OFFSET] ?: 0
            val nextRev = (prefs[CalendarGlanceWidget.KEY_REVISION] ?: 0) + 1
            prefs.toMutablePreferences().apply {
                this[CalendarGlanceWidget.KEY_MONTH_OFFSET] = currentOffset - 1
                this[CalendarGlanceWidget.KEY_REVISION] = nextRev
            }
        }
        CalendarGlanceWidget().update(context, glanceId)
    }
}

class NextMonthAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            val currentOffset = prefs[CalendarGlanceWidget.KEY_MONTH_OFFSET] ?: 0
            val nextRev = (prefs[CalendarGlanceWidget.KEY_REVISION] ?: 0) + 1
            prefs.toMutablePreferences().apply {
                this[CalendarGlanceWidget.KEY_MONTH_OFFSET] = currentOffset + 1
                this[CalendarGlanceWidget.KEY_REVISION] = nextRev
            }
        }
        CalendarGlanceWidget().update(context, glanceId)
    }
}

class TodayAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            val nextRev = (prefs[CalendarGlanceWidget.KEY_REVISION] ?: 0) + 1
            prefs.toMutablePreferences().apply {
                this[CalendarGlanceWidget.KEY_MONTH_OFFSET] = 0
                this[CalendarGlanceWidget.KEY_REVISION] = nextRev
            }
        }
        CalendarGlanceWidget().update(context, glanceId)
    }
}
