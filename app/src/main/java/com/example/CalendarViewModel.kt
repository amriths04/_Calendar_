package com.example

import android.app.ActivityOptions
import android.app.Application
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CalendarDatabase
import com.example.data.CalendarEvent
import com.example.data.CalendarRepository
import com.example.data.WidgetAppearanceStyle
import com.example.data.WidgetSettings
import com.example.data.WidgetTheme
import com.example.util.WidgetPreviewRemoteViews
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

enum class WidgetSizeOption(val displayName: String) {
    SIZE_3X3("Widget 3×3"),
    SIZE_4X3("Widget 4×3")
}

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModel(application: Application) : AndroidViewModel(application) {
    private val context = application.applicationContext
    private val repository: CalendarRepository
    
    // Current app display parameters
    val activeTab = MutableStateFlow("calendar") // "calendar" or "customise"
    val isDarkMode = MutableStateFlow(false) // Safe default to prevent blocking app startup

    // Widget specific configs
    val widgetTheme = MutableStateFlow(WidgetTheme.VIBRANT_PURPLE)
    val widgetTransparency = MutableStateFlow(0)
    val firstDayOfWeek = MutableStateFlow(1)
    val widgetAppearanceStyle = MutableStateFlow(WidgetAppearanceStyle.AUTO)
    val glassOpacityPercent = MutableStateFlow(28)

    // Active viewing Month
    val currentYearMonth = MutableStateFlow(YearMonth.now())

    // Current real-world date
    val today = MutableStateFlow(LocalDate.now())

    // Selected day in Calendar View
    val selectedDate = MutableStateFlow(LocalDate.now())

    fun refreshCurrentDate() {
        val currentDate = LocalDate.now()
        if (today.value != currentDate) {
            today.value = currentDate
            CalendarWidgetProvider.triggerAllWidgetsUpdate(context)
        }
    }

    init {
        val database = CalendarDatabase.getDatabase(context)
        repository = CalendarRepository(database.calendarEventDao())

        // Offload SharedPreferences disk reads to background I/O thread
        viewModelScope.launch(Dispatchers.IO) {
            isDarkMode.value = WidgetSettings.isDarkMode(context)
            widgetTheme.value = WidgetSettings.getTheme(context)
            widgetTransparency.value = WidgetSettings.getTransparency(context)
            firstDayOfWeek.value = WidgetSettings.getFirstDayOfWeek(context)
            widgetAppearanceStyle.value = WidgetSettings.getAppearanceStyle(context)
            glassOpacityPercent.value = WidgetSettings.getGlassOpacityPercent(context)
            CalendarWidgetProvider.triggerAllWidgetsUpdate(context)
        }
    }

    // List of events saved for the selected day
    val eventsForSelectedDate: StateFlow<List<CalendarEvent>> = selectedDate
        .flatMapLatest { date ->
            repository.getEventsForDate(date.toString())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
    }

    fun nextMonth() {
        currentYearMonth.value = currentYearMonth.value.plusMonths(1)
    }

    fun prevMonth() {
        currentYearMonth.value = currentYearMonth.value.minusMonths(1)
    }

    fun toggleDarkMode() {
        val nextMode = !isDarkMode.value
        isDarkMode.value = nextMode
        WidgetSettings.setDarkMode(context, nextMode)
        CalendarWidgetProvider.triggerAllWidgetsUpdate(context)
    }

    fun setWidgetTheme(theme: WidgetTheme) {
        widgetTheme.value = theme
        WidgetSettings.setTheme(context, theme)
        CalendarWidgetProvider.triggerAllWidgetsUpdate(context)
    }

    fun setWidgetTransparency(transparencyPercent: Int) {
        widgetTransparency.value = transparencyPercent
        WidgetSettings.setTransparency(context, transparencyPercent)
        CalendarWidgetProvider.triggerAllWidgetsUpdate(context)
    }

    fun setFirstDayOfWeek(firstDay: Int) {
        firstDayOfWeek.value = firstDay
        WidgetSettings.setFirstDayOfWeek(context, firstDay)
        CalendarWidgetProvider.triggerAllWidgetsUpdate(context)
    }

    fun setWidgetAppearanceStyle(style: WidgetAppearanceStyle) {
        widgetAppearanceStyle.value = style
        WidgetSettings.setAppearanceStyle(context, style)
        CalendarWidgetProvider.triggerAllWidgetsUpdate(context)
    }

    fun previewGlassOpacity(opacityPercent: Int) {
        glassOpacityPercent.value = opacityPercent.coerceIn(5, 100)
    }

    fun commitGlassOpacity(opacityPercent: Int) {
        val clamped = opacityPercent.coerceIn(5, 100)
        glassOpacityPercent.value = clamped
        WidgetSettings.setGlassOpacityPercent(context, clamped)
        CalendarWidgetProvider.triggerAllWidgetsUpdate(context)
    }

    fun addEvent(title: String, description: String = "", category: String = "Work") {
        viewModelScope.launch {
            repository.insert(
                CalendarEvent(
                    date = selectedDate.value.toString(),
                    title = title,
                    description = description,
                    category = category
                )
            )
            CalendarWidgetProvider.triggerAllWidgetsUpdate(context)
        }
    }

    fun deleteEvent(event: CalendarEvent) {
        viewModelScope.launch {
            repository.delete(event)
            CalendarWidgetProvider.triggerAllWidgetsUpdate(context)
        }
    }

    fun isPinWidgetSupported(): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val appWidgetManager = AppWidgetManager.getInstance(context)
                appWidgetManager?.isRequestPinAppWidgetSupported ?: false
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }

    fun pinWidget(sizeOption: WidgetSizeOption = WidgetSizeOption.SIZE_4X3) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val appWidgetManager = AppWidgetManager.getInstance(context)
                val (providerClass, requestCode) = when (sizeOption) {
                    WidgetSizeOption.SIZE_3X3 -> Pair(
                        CalendarWidgetProvider::class.java,
                        1033
                    )
                    WidgetSizeOption.SIZE_4X3 -> Pair(
                        CalendarWidgetWideProvider::class.java,
                        1043
                    )
                }
                val myProvider = ComponentName(context, providerClass)
                if (appWidgetManager != null && appWidgetManager.isRequestPinAppWidgetSupported) {
                    val previewRemoteViews = WidgetPreviewRemoteViews.build(
                        context = context,
                        sizeOption = sizeOption,
                        targetMonth = currentYearMonth.value,
                        today = today.value
                    )
                    val extras = Bundle().apply {
                        putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, previewRemoteViews)
                    }
                    val pinSuccessIntent = Intent(context, PinSuccessActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    val successCallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        val options = ActivityOptions.makeBasic()
                            .setPendingIntentCreatorBackgroundActivityStartMode(
                                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                            )
                            .toBundle()
                        PendingIntent.getActivity(context, requestCode, pinSuccessIntent, pendingFlags, options)
                    } else {
                        PendingIntent.getActivity(context, requestCode, pinSuccessIntent, pendingFlags)
                    }
                    appWidgetManager.requestPinAppWidget(myProvider, extras, successCallback)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
