package com.example.usageguard.utils

import android.content.Context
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
            val apps = repository.getAppsDataUsage().first()
            
            val totalBytes = apps.sumOf { it.usageBytes }
            val usedGB = bytesToGB(totalBytes)
            val percentage = if (limitGB > 0) usedGB / limitGB else 0.0
            
            // ─── 1. Critical Usage (>= 95%) ───
            if (percentage >= 0.95) {
                insights.add(
                    SmartInsight(
                        id = "critical_usage_${currentDayId()}",
                        type = InsightType.CRITICAL_USAGE,
                        title = "🚨 Almost Out of Data!",
                        message = "You've used ${(percentage * 100).toInt()}% of your ${DataSizeFormatter.format(limitGB)} limit. " +
                                "Only ${DataSizeFormatter.format(limitGB - usedGB)} remaining.",
                        actionLabel = "Block All Now",
                        actionRoute = "block_all"
                    )
                )
            }
            
            // ─── 2. Limit Prediction (Smart Forecasting) ───
            val prediction = predictLimitReach(usedGB, limitGB)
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
                        title = "🎉 Great Job!",
                        message = "You've only used ${(percentage * 100).toInt()}% of your data today. " +
                                "Keep up the good saving habits!"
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
    private fun predictLimitReach(usedGB: Double, limitGB: Double): SmartInsight? {
        if (limitGB <= 0 || usedGB <= 0) return null
        
        val percentage = usedGB / limitGB
        if (percentage >= 1.0) return null
        if (percentage < 0.3) return null  // مفيش داعي للقلق
        
        val now = Calendar.getInstance()
        val hourOfDay = now.get(Calendar.HOUR_OF_DAY)
        
        // معدل الاستهلاك بالساعة
        val ratePerHour = if (hourOfDay > 0) usedGB / hourOfDay else 0.0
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
                title = "⚠️ Limit reaching in ${formatHours(hoursUntilLimit)}",
                message = "At your current rate, you'll hit your limit at $timeStr today. " +
                        "Consider activating Data Shield now.",
                actionLabel = "Activate Shield",
                actionRoute = "activate_shield"
            )
            
            isToday -> SmartInsight(
                id = "prediction_${currentDayId()}_today",
                type = InsightType.LIMIT_PREDICTION,
                title = "📊 Limit forecast: $timeStr",
                message = "You're consuming data faster than expected. " +
                        "At this rate, your limit will be reached today around $timeStr.",
                actionLabel = "View Details",
                actionRoute = "view_stats"
            )
            
            daysAhead in 1..3 -> {
                val dayName = SimpleDateFormat("EEEE", Locale.getDefault())
                    .format(predictedTime.time)
                SmartInsight(
                    id = "prediction_${currentDayId()}_week",
                    type = InsightType.LIMIT_PREDICTION,
                    title = "📅 Limit forecast: $dayName",
                    message = "Your data will run out by $dayName at $timeStr. " +
                            "You might want to slow down.",
                    actionLabel = "Set Limits",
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
            title = "🔥 ${topApp.name} is consuming a lot",
            message = "${topApp.name} used ${DataSizeFormatter.format(bytesToGB(topApp.usageBytes))} (${percentage.toInt()}% of total). " +
                    "You can block it or set a limit.",
            actionLabel = "Block App",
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
            title = "📈 Unusual activity detected",
            message = "${unusualApp.name} is using ${DataSizeFormatter.format(bytesToGB(unusualApp.usageBytes))}, " +
                    "which is much higher than usual.",
            actionLabel = "Review",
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
                    title = "💡 Save data on videos",
                    message = "$videoNames consume a lot of data. " +
                            "Try setting them to 'WiFi Only' to save mobile data.",
                    actionLabel = "Set WiFi Only",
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
                    title = "💡 Try Smart Mode",
                    message = "Smart Mode automatically blocks apps you're not using. " +
                            "Could save you up to 40% of your data!",
                    actionLabel = "Enable Smart Mode",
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
                    title = "🌙 Set up Night Mode",
                    message = "Block social media at night to sleep better and save data. " +
                            "Most people save 500MB+ per night.",
                    actionLabel = "Add Schedule",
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
            hours < 1 -> "${(hours * 60).toInt()} min"
            hours < 2 -> "1 hour"
            else -> "${hours.toInt()} hours"
        }
    }
    private fun currentDayId(): String {
        val cal = Calendar.getInstance()
        return "${cal.get(Calendar.YEAR)}_${cal.get(Calendar.DAY_OF_YEAR)}"
    }
    private fun getCurrentHour(): Int =
        Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
}
