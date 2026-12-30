package com.example.usageguard.utils

import android.content.Context
import com.example.usageguard.R
import com.example.usageguard.data.model.InsightType
import com.example.usageguard.data.model.SmartInsight
import com.example.usageguard.data.repository.DataUsageRepository
import com.example.usageguard.data.settings.SettingsDataStore
import com.example.usageguard.ui.apps.AppItem
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class InsightsEngine(
    private val context: Context,
    private val repository: DataUsageRepository,
    private val settingsStore: SettingsDataStore
) {

    /**
     * توليد كل الـ insights بناءً على البيانات الحالية
     */
    suspend fun generateInsights(): List<SmartInsight> {
        val insights = mutableListOf<SmartInsight>()
        
        try {
            val limitGB = settingsStore.dataLimitGB.first()
            // ⭐ نفس أساس الباقة: بيانات الموبايل بس ونفس نافذة الدورة (مش موبايل + واي فاي)
            val period = settingsStore.limitPeriod.first()
            val startDay = settingsStore.billingCycleStartDay.first()
            val cycleStart = BillingCycle.startMillis(period, startDay)
            val now = System.currentTimeMillis()

            val apps = repository.getAppsDataUsage(cycleStart, includeWifi = false).first()
            val totalBytes = apps.sumOf { it.usageBytes }
            val usedGB = bytesToGB(repository.getMobileUsageBytes(cycleStart, now))
            val percentage = if (limitGB > 0) usedGB / limitGB else 0.0
            
            // ─── 1. Critical Usage (>= 95%) ───
            if (percentage >= 0.95) {
                insights.add(
                    SmartInsight(
                        id = "critical_usage_${currentDayId()}",
                        type = InsightType.CRITICAL_USAGE,
                        title = context.getString(R.string.ins_critical_title),
                        message = context.getString(
                            R.string.ins_critical_msg,
                            // ⭐ مفيش نسبة مستحيلة: 100% كحد أقصى
                            (percentage * 100).toInt().coerceIn(0, 100),
                            DataSizeFormatter.format(limitGB),
                            // ⭐ المتبقي مينفعش يبقى سالب
                            DataSizeFormatter.format((limitGB - usedGB).coerceAtLeast(0.0))
                        ),
                        actionLabel = context.getString(R.string.ins_critical_action),
                        actionRoute = "block_all"
                    )
                )
            }
            
            // ─── 2. Limit Prediction (Smart Forecasting) ───
            val prediction = predictLimitReach(usedGB, limitGB, cycleStart, now)
            if (prediction != null) {
                insights.add(prediction)
            }
            
            // ─── 3. Top Consumer Detection ───
            val topConsumer = findTopConsumer(apps, totalBytes)
            if (topConsumer != null) {
                insights.add(topConsumer)
            }
            
            // ─── 4. Unusual Usage Spike ───
            val unusual = detectUnusualUsage(apps)
            if (unusual != null) {
                insights.add(unusual)
            }
            
            // ─── 5. Saving Tips ───
            insights.addAll(generateSavingTips(apps, percentage))
            
            // ─── 6. Good News ───
            if (percentage < 0.5 && getCurrentHour() > 18) {
                insights.add(
                    SmartInsight(
                        id = "good_news_${currentDayId()}",
                        type = InsightType.GOOD_NEWS,
                        title = context.getString(R.string.ins_good_title),
                        message = context.getString(
                            R.string.ins_good_msg,
                            (percentage * 100).toInt()
                        )
                    )
                )
            }
            
        } catch (e: Exception) {
            // Silent fail
        }
        
        return insights.sortedBy { it.type.priority }
    }

    /**
     * ⭐ التوقع الذكي - متى هتخلص الباقة
     */
    private fun predictLimitReach(
        usedGB: Double,
        limitGB: Double,
        cycleStart: Long,
        nowMillis: Long
    ): SmartInsight? {
        if (limitGB <= 0 || usedGB <= 0) return null
        
        val percentage = usedGB / limitGB
        if (percentage >= 1.0) return null
        if (percentage < 0.3) return null  // مفيش داعي للقلق
        
        // ⭐ المعدل على الوقت اللي عدّى من الدورة (مش من نص الليل بالضرورة)
        val elapsedHours = ((nowMillis - cycleStart).coerceAtLeast(0L) / 3_600_000.0)
        if (elapsedHours <= 0.0) return null
        val ratePerHour = usedGB / elapsedHours
        if (ratePerHour <= 0) return null
        
        val remainingGB = limitGB - usedGB
        val hoursUntilLimit = remainingGB / ratePerHour
        
        // محاسبة الوقت المتوقع
        val predictedTime = Calendar.getInstance().apply {
            add(Calendar.HOUR_OF_DAY, hoursUntilLimit.toInt())
            add(Calendar.MINUTE, ((hoursUntilLimit - hoursUntilLimit.toInt()) * 60).toInt())
        }
        
        val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault())
            .format(predictedTime.time)
        
        val today = Calendar.getInstance()
        val isToday = predictedTime.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
        val daysAhead = predictedTime.get(Calendar.DAY_OF_YEAR) - today.get(Calendar.DAY_OF_YEAR)
        
        return when {
            hoursUntilLimit < 2 -> SmartInsight(
                id = "prediction_${currentDayId()}_critical",
                type = InsightType.CRITICAL_USAGE,
                title = context.getString(R.string.ins_pred_critical_title, formatHours(hoursUntilLimit)),
                message = context.getString(R.string.ins_pred_critical_msg, timeStr),
                actionLabel = context.getString(R.string.ins_pred_critical_action),
                actionRoute = "activate_shield"
            )
            
            isToday -> SmartInsight(
                id = "prediction_${currentDayId()}_today",
                type = InsightType.LIMIT_PREDICTION,
                title = context.getString(R.string.ins_pred_today_title, timeStr),
                message = context.getString(R.string.ins_pred_today_msg, timeStr),
                actionLabel = context.getString(R.string.ins_pred_today_action),
                actionRoute = "view_stats"
            )
            
            daysAhead in 1..3 -> {
                val dayName = SimpleDateFormat("EEEE", Locale.getDefault())
                    .format(predictedTime.time)
                SmartInsight(
                    id = "prediction_${currentDayId()}_week",
                    type = InsightType.LIMIT_PREDICTION,
                    title = context.getString(R.string.ins_pred_day_title, dayName),
                    message = context.getString(R.string.ins_pred_day_msg, dayName, timeStr),
                    actionLabel = context.getString(R.string.ins_pred_day_action),
                    actionRoute = "set_app_limits"
                )
            }
            
            else -> null
        }
    }

    /**
     * أكتر تطبيق بياكل داتا
     */
    private fun findTopConsumer(apps: List<AppItem>, totalBytes: Long): SmartInsight? {
        if (apps.isEmpty() || totalBytes == 0L) return null
        
        val topApp = apps.firstOrNull { it.usageBytes > 0 } ?: return null
        val percentage = (topApp.usageBytes.toDouble() / totalBytes.toDouble()) * 100
        
        if (percentage < 30) return null  // مش mhم لو أقل من 30%
        
        return SmartInsight(
            id = "top_${topApp.packageName}_${currentDayId()}",
            type = InsightType.TOP_CONSUMER,
            title = context.getString(R.string.ins_top_title, topApp.name),
            message = context.getString(
                R.string.ins_top_msg,
                topApp.name,
                DataSizeFormatter.format(bytesToGB(topApp.usageBytes)),
                percentage.toInt()
            ),
            actionLabel = context.getString(R.string.ins_top_action),
            actionRoute = "block:${topApp.packageName}",
            packageName = topApp.packageName
        )
    }

    /**
     * كشف الاستخدام غير المعتاد
     */
    private fun detectUnusualUsage(apps: List<AppItem>): SmartInsight? {
        val avgBytesPerApp = if (apps.isNotEmpty()) {
            apps.sumOf { it.usageBytes } / apps.size
        } else return null
        
        // ابحث عن تطبيق استخدامه أعلى من المتوسط بـ 3 مرات
        val unusualApp = apps.find { it.usageBytes > avgBytesPerApp * 3 && it.usageBytes > 100_000_000 }
            ?: return null
        
        return SmartInsight(
            id = "unusual_${unusualApp.packageName}_${currentDayId()}",
            type = InsightType.UNUSUAL_USAGE,
            title = context.getString(R.string.ins_unusual_title),
            message = context.getString(
                R.string.ins_unusual_msg,
                unusualApp.name,
                DataSizeFormatter.format(bytesToGB(unusualApp.usageBytes))
            ),
            actionLabel = context.getString(R.string.ins_unusual_action),
            actionRoute = "review:${unusualApp.packageName}",
            packageName = unusualApp.packageName
        )
    }

    /**
     * تلميحات ذكية للتوفير
     */
    private fun generateSavingTips(apps: List<AppItem>, percentage: Double): List<SmartInsight> {
        val tips = mutableListOf<SmartInsight>()
        
        // Tip 1: تطبيقات الفيديو
        val videoApps = apps.filter { it.isVideoApp && it.usageBytes > 100_000_000 }
        if (videoApps.isNotEmpty() && percentage > 0.5) {
            val videoNames = videoApps.take(2).joinToString(", ") { it.name }
            tips.add(
                SmartInsight(
                    id = "tip_video_${currentDayId()}",
                    type = InsightType.SAVING_TIP,
                    title = context.getString(R.string.ins_video_title),
                    message = context.getString(R.string.ins_video_msg, videoNames),
                    actionLabel = context.getString(R.string.ins_video_action),
                    actionRoute = "wifi_only:${videoApps.first().packageName}"
                )
            )
        }
        
        // Tip 2: لو الـ Smart Mode غير مفعل
        if (percentage > 0.7) {
            tips.add(
                SmartInsight(
                    id = "tip_smart_mode_${currentDayId()}",
                    type = InsightType.SAVING_TIP,
                    title = context.getString(R.string.ins_smart_title),
                    message = context.getString(R.string.ins_smart_msg),
                    actionLabel = context.getString(R.string.ins_smart_action),
                    actionRoute = "smart_mode"
                )
            )
        }
        
        // Tip 3: Schedule night blocking
        val hour = getCurrentHour()
        if (hour in 21..23 && percentage < 0.7) {
            tips.add(
                SmartInsight(
                    id = "tip_night_${currentDayId()}",
                    type = InsightType.SAVING_TIP,
                    title = context.getString(R.string.ins_night_title),
                    message = context.getString(R.string.ins_night_msg),
                    actionLabel = context.getString(R.string.ins_night_action),
                    actionRoute = "add_night_schedule"
                )
            )
        }
        
        return tips
    }

    // ─── Helpers ───
    private fun bytesToGB(bytes: Long): Double = bytes / (1024.0 * 1024.0 * 1024.0)
    
    private fun formatHours(hours: Double): String {
        return when {
            hours < 1 -> context.getString(R.string.ins_hours_min, (hours * 60).toInt())
            hours < 2 -> context.getString(R.string.ins_hours_one)
            else -> context.getString(R.string.ins_hours_many, hours.toInt())
        }
    }
    private fun currentDayId(): String {
        val cal = Calendar.getInstance()
        return "${cal.get(Calendar.YEAR)}_${cal.get(Calendar.DAY_OF_YEAR)}"
    }
    private fun getCurrentHour(): Int =
        Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
}
