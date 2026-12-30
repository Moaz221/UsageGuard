package com.example.usageguard.data.repository

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.util.Log

/**
 * وقت كل تطبيق قدام المستخدم في يوم معيّن، بالثواني.
 * بنجمع من UsageEvents: كل resume بيفتح عدّاد، وكل pause/stop بيقفله.
 */
class ScreenTimeRepository(context: Context) {

    private val usageStatsManager =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager

    /** @return package → ثواني الاستخدام */
    fun perAppSeconds(startMillis: Long, endMillis: Long): Map<String, Long> {
        val manager = usageStatsManager ?: return emptyMap()
        if (endMillis <= startMillis) return emptyMap()

        return try {
            val events = manager.queryEvents(startMillis, endMillis) ?: return emptyMap()
            val event = UsageEvents.Event()
            val openedAt = HashMap<String, Long>()
            val totals = HashMap<String, Long>()

            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val packageName = event.packageName ?: continue
                when (event.eventType) {
                    RESUMED -> openedAt[packageName] = event.timeStamp
                    PAUSED, STOPPED -> {
                        val opened = openedAt.remove(packageName) ?: continue
                        val delta = (event.timeStamp - opened) / 1000L
                        if (delta > 0) totals[packageName] = (totals[packageName] ?: 0L) + delta
                    }
                }
            }

            // تطبيق لسه مفتوح في آخر المدة: بنحسب لحد دلوقتي
            openedAt.forEach { (packageName, opened) ->
                val delta = (endMillis - opened) / 1000L
                if (delta > 0) totals[packageName] = (totals[packageName] ?: 0L) + delta
            }

            totals.filterValues { it > 0 }
        } catch (e: Exception) {
            Log.w("ScreenTimeRepository", "queryEvents failed: ${e.message}")
            emptyMap()
        }
    }

    private companion object {
        val RESUMED: Int =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) UsageEvents.Event.ACTIVITY_RESUMED
            else UsageEvents.Event.MOVE_TO_FOREGROUND

        val PAUSED: Int =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) UsageEvents.Event.ACTIVITY_PAUSED
            else UsageEvents.Event.MOVE_TO_BACKGROUND

        val STOPPED: Int =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) UsageEvents.Event.ACTIVITY_STOPPED
            else UsageEvents.Event.MOVE_TO_BACKGROUND
    }
}
