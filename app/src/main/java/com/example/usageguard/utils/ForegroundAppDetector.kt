package com.example.usageguard.utils

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi

/**
 * يكتشف التطبيق اللي شغال حالياً في الـ foreground
 */
class ForegroundAppDetector(private val context: Context) {

    companion object {
        private const val TAG = "ForegroundAppDetector"
    }

    private val usageStatsManager =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    /**
     * جلب package name بتاع التطبيق المفتوح حالياً
     */
    @RequiresApi(Build.VERSION_CODES.LOLLIPOP_MR1)
    fun getCurrentForegroundApp(): String? {
        return try {
            val endTime = System.currentTimeMillis()
            val startTime = endTime - 10_000 // آخر 10 ثواني

            val events = usageStatsManager.queryEvents(startTime, endTime)
            var lastForegroundApp: String? = null
            val event = UsageEvents.Event()

            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND ||
                    event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
                ) {
                    lastForegroundApp = event.packageName
                }
            }

            Log.v(TAG, "🎯 Foreground app: $lastForegroundApp")
            lastForegroundApp
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error detecting foreground app: ${e.message}")
            null
        }
    }

    /**
     * يرجع لو التطبيق ده هو اللي مفتوح حالياً
     */
    @RequiresApi(Build.VERSION_CODES.LOLLIPOP_MR1)
    fun isAppInForeground(packageName: String): Boolean {
        return getCurrentForegroundApp() == packageName
    }
}
