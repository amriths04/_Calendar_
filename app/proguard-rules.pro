# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

-keep class * implements androidx.glance.appwidget.action.ActionCallback { *; }
-keep class com.example.PrevMonthAction { *; }
-keep class com.example.NextMonthAction { *; }
-keep class com.example.TodayAction { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }
-keep class com.example.CalendarGlanceWidget { *; }
-keep class com.example.CalendarWidgetProvider { *; }
-keep class com.example.CalendarWidgetWideProvider { *; }
-keep class com.example.MidnightWidgetReceiver { *; }
-keep class com.example.PinSuccessActivity { *; }
-keep class com.example.util.LucentGlassUtil { *; }
-keep class com.example.util.WidgetPreviewRemoteViews { *; }
-keep enum com.example.data.** { *; }
-keep class com.example.data.** { *; }
-keep class androidx.glance.** { *; }
-keep class androidx.datastore.preferences.** { *; }

