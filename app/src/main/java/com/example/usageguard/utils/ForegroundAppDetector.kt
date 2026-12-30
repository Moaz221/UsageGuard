package com.example.usageguard.utils

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi

/**
 * مين التطبيق اللي قدام المستخدم دلوقتي.
 *
 * ⚠️ المشكلة اللي كانت بتخلي الوضع الذكي "مش شغال خالص":
 * الكود القديم كان بيبص على آخر ١٠ ثواني بس. لو المستخدم فاتح تطبيق وبقاله أكتر من
 * ١٠ ثواني (وده الطبيعي)، مفيش حدث جديد في النافذة، فالدالة بترجع null،
 * والوضع الذكي كان بيحجب كل حاجة لأن مفيش تطبيق مسموح.
 *
 * الحل: نافذة أوسع + تتبّع آخر resumed/paused + كاش لآخر تطبيق معروف.
 */
class ForegroundAppDetector(private val context: Context) {

    companion object {
        private const val TAG = "ForegroundAppDetector"
        /** نافذة البحث: آخر ساعتين كفاية تغطي جلسة استخدام عادية */
        private const val WINDOW_MS = 2 * 60 * 60 * 1000L
        /** أقل من كده نعتبره "قديم" ونستخدمه بس كاحتياطي */
        private const val STALE_MS = 15 * 60 * 1000L
    }

    private val usageStatsManager =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    @Volatile
    private var lastKnown: String? = null

    @Volatile
    private var lastKnownAt: Long = 0L

    /** لو الإذن مرفوع، أي قراءة هترجع فاضي — بنقولها بصراحة */
    fun hasUsageAccess(): Boolean = try {
        val now = System.currentTimeMillis()
        usageStatsManager.queryEvents(now - 60_000, now).hasNextEvent()
    } catch (_: Exception) {
        false
    }

    @RequiresApi(Build.VERSION_CODES.LOLLIPOP_MR1)
    fun getCurrentForegroundApp(): String? {
        val now = System.currentTimeMillis()
        var resumedPkg: String? = null
        var resumedAt = 0L
        var pausedPkg: String? = null
        var pausedAt = 0L

        try {
            val events = usageStatsManager.queryEvents(now - WINDOW_MS, now)
            val event = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val pkg = event.packageName ?: continue
                when (event.eventType) {
                    UsageEvents.Event.MOVE_TO_FOREGROUND,
                    UsageEvents.Event.ACTIVITY_RESUMED -> {
                        resumedPkg = pkg
                        resumedAt = event.timeStamp
                    }
                    UsageEvents.Event.MOVE_TO_BACKGROUND,
                    UsageEvents.Event.ACTIVITY_PAUSED,
                    UsageEvents.Event.ACTIVITY_STOPPED -> {
                        pausedPkg = pkg
                        pausedAt = event.timeStamp
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error reading usage events: ${e.message}")
        }

        // التطبيق اللي كان في المقدمة وخرج بعده = مفيش حد في المقدمة (أو اللانشر)
        val candidate = if (resumedPkg != null && !(pausedPkg == resumedPkg && pausedAt > resumedAt)) {
            resumedPkg
        } else {
            null
        }

        if (candidate != null) {
            lastKnown = candidate
            lastKnownAt = now
            Log.v(TAG, "🎯 Foreground app: $candidate")
            return candidate
        }

        // مفيش حدث في النافذة: نستخدم آخر تطبيق معروف لو مش قديم
        val cached = lastKnown
        if (cached != null && now - lastKnownAt <= STALE_MS) {
            Log.v(TAG, "🎯 Foreground app (cached): $cached")
            return cached
        }

        // احتياطي أخير: أعلى تطبيق مستخدم في آخر دقيقة
        return queryMostRecentApp(now)?.also {
            lastKnown = it
            lastKnownAt = now
            Log.v(TAG, "🎯 Foreground app (stats): $it")
        }
    }

    private fun queryMostRecentApp(now: Long): String? = try {
        usageStatsManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 5 * 60_000, now)
            ?.filter { it.lastTimeUsed > 0L }
            ?.maxByOrNull { it.lastTimeUsed }
            ?.takeIf { now - it.lastTimeUsed <= STALE_MS }
            ?.packageName
    } catch (e: Exception) {
        Log.e(TAG, "❌ queryUsageStats failed: ${e.message}")
        null
    }

    @RequiresApi(Build.VERSION_CODES.LOLLIPOP_MR1)
    fun isAppInForeground(packageName: String): Boolean =
        getCurrentForegroundApp() == packageName
}
