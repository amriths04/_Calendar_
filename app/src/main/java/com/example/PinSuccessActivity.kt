package com.example

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast

/**
 * Lightweight invisible activity invoked by AppWidgetManager.requestPinAppWidget()'s
 * successCallback PendingIntent. Because it launches in the foreground when the user
 * confirms "Add to home screen", it reliably displays the confirmation toast, refreshes
 * widgets, and takes the user directly to the Home screen without Android 14+ BAL issues.
 */
class PinSuccessActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Toast.makeText(applicationContext, "Widget added!", Toast.LENGTH_SHORT).show()
        CalendarWidgetProvider.triggerAllWidgetsUpdate(applicationContext)

        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
        finish()
    }
}
