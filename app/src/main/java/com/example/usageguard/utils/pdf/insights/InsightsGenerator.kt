package com.example.usageguard.utils.pdf.insights

import com.example.usageguard.data.model.UsageReportData
import com.example.usageguard.utils.pdf.components.InsightCard
import kotlin.math.abs

/**
 * 🧠 InsightsGenerator - محرك الرؤى الذكية (Rule-Based)
 * 
 * بيحلل البيانات ويطلع رؤى شخصية بناءً على:
 * - الاتجاهات الزمنية (Trends)
 * - النسب (Ratios)
 * - المقارنات (Comparisons)
 * - الأنماط (Patterns)
 */
object InsightsGenerator {

    /**
     * يولّد قائمة رؤى مرتبة حسب الأولوية
     * (الأهم أولاً)
     */
    fun generate(data: UsageReportData): List<InsightCard.Config> {
        val insights = mutableListOf<InsightCard.Config>()

        // 🔴 1. Critical: تجاوز الحد
        analyzeLimitStatus(data)?.let { insights.add(it) }

        // 📈 2. الاتجاه (مهم جداً)
        analyzeTrend(data)?.let { insights.add(it) }

        // ⚡ 3. Peak Day
        analyzePeakDay(data)?.let { insights.add(it) }

        // 🌐 4. WiFi vs Mobile
        analyzeNetworkBalance(data)?.let { insights.add(it) }

        // 🏆 5. Top App Dominance
        analyzeTopApp(data)?.let { insights.add(it) }

        // 📊 6. Category dominance
        analyzeCategoryBalance(data)?.let { insights.add(it) }

        // ✅ 7. Good habits (نختم بإيجابي)
        analyzeGoodHabits(data)?.let { insights.add(it) }

        // ★ 8. Smart recommendation
        generateRecommendation(data)?.let { insights.add(it) }

        return insights.take(6)  // أفضل 6 رؤى
    }

    // ═══════════════════════════════════════════════
    // 🔴 1. تحليل حالة الـ Limit (FIXED)
    // ═══════════════════════════════════════════════
    private fun analyzeLimitStatus(data: UsageReportData): InsightCard.Config? {
        if (data.limitGB <= 0) return null

        val percent = data.totalUsageGB / data.limitGB * 100
        val percentInt = percent.toInt()
        val remaining = (data.limitGB - data.totalUsageGB).coerceAtLeast(0.0)

        return when {
            percent >= 95 -> InsightCard.Config(
                type = InsightCard.Type.DANGER,
                title = "Limit Almost Reached",
                message = "You've used %d%% of your %.1f GB limit. Only %.2f GB remaining. Consider switching to WiFi only."
                    .format(percentInt, data.limitGB, remaining)
            )

            percent >= 75 -> InsightCard.Config(
                type = InsightCard.Type.WARNING,
                title = "High Usage Alert",
                message = "You've used %d%% of your data limit. At this rate, you may exceed your %.1f GB limit soon."
                    .format(percentInt, data.limitGB)
            )

            percent >= 50 -> InsightCard.Config(
                type = InsightCard.Type.INFO,
                title = "Moderate Usage",
                message = "You're at %d%% of your limit with %.2f GB remaining. You're on track."
                    .format(percentInt, remaining)
            )

            percent < 30 -> InsightCard.Config(
                type = InsightCard.Type.SUCCESS,
                title = "Excellent Control",
                message = "Only %d%% of your limit used! You have %.2f GB still available."
                    .format(percentInt, remaining)
            )

            else -> null
        }
    }

    // ═══════════════════════════════════════════════
    // 📈 2. تحليل الاتجاه (Trend Analysis)
    // ═══════════════════════════════════════════════
    private fun analyzeTrend(data: UsageReportData): InsightCard.Config? {
        if (data.dailyUsage.size < 4) return null

        val midPoint = data.dailyUsage.size / 2
        val firstHalf = data.dailyUsage.take(midPoint)
        val secondHalf = data.dailyUsage.drop(midPoint)

        if (firstHalf.isEmpty() || secondHalf.isEmpty()) return null

        val firstAvg = firstHalf.sumOf { it.totalGB } / firstHalf.size
        val secondAvg = secondHalf.sumOf { it.totalGB } / secondHalf.size

        if (firstAvg <= 0) return null

        val changePercent = (secondAvg - firstAvg) / firstAvg * 100

        return when {
            changePercent >= 30 -> InsightCard.Config(
                type = InsightCard.Type.WARNING,
                title = "Usage Increasing Rapidly",
                message = "Your daily average jumped %.0f%% recently ".format(changePercent) +
                        "(from %.2f to %.2f GB/day). ".format(firstAvg, secondAvg) +
                        "Review recent app installations or settings."
            )

            changePercent >= 15 -> InsightCard.Config(
                type = InsightCard.Type.INFO,
                title = "Usage Trending Up",
                message = "Daily usage increased by %.0f%% ".format(changePercent) +
                        "compared to earlier in the period."
            )

            changePercent <= -20 -> InsightCard.Config(
                type = InsightCard.Type.SUCCESS,
                title = "Great Improvement!",
                message = "Your daily usage dropped %.0f%% ".format(abs(changePercent)) +
                        "(from %.2f to %.2f GB/day). Keep it up!".format(firstAvg, secondAvg)
            )

            else -> null
        }
    }

    // ═══════════════════════════════════════════════
    // ⚡ 3. تحليل أعلى يوم (Peak Day)
    // ═══════════════════════════════════════════════
    private fun analyzePeakDay(data: UsageReportData): InsightCard.Config? {
        val days = data.dailyUsage
        if (days.size < 3) return null

        val peakDay = days.maxByOrNull { it.totalGB } ?: return null
        val avgUsage = days.sumOf { it.totalGB } / days.size

        if (avgUsage <= 0) return null

        val peakRatio = peakDay.totalGB / avgUsage

        // لو اليوم الذروة أعلى من المتوسط بمرتين أو أكتر
        if (peakRatio >= 2.5) {
            val dateStr = java.text.SimpleDateFormat("MMM dd", java.util.Locale.ENGLISH)
                .format(java.util.Date(peakDay.date))

            return InsightCard.Config(
                type = InsightCard.Type.INFO,
                title = "Unusual Peak Detected",
                message = "On $dateStr, you used %.2f GB ".format(peakDay.totalGB) +
                        "(${peakRatio.toInt()}× your daily average of %.2f GB). ".format(avgUsage) +
                        "Was this a streaming session or large download?"
            )
        }

        return null
    }

    // ═══════════════════════════════════════════════
    // 🌐 4. تحليل توازن الشبكة (WiFi vs Mobile)
    // ═══════════════════════════════════════════════
    private fun analyzeNetworkBalance(data: UsageReportData): InsightCard.Config? {
        if (data.totalUsageGB <= 0) return null

        val wifiPercent = data.wifiUsageGB / data.totalUsageGB * 100
        val mobilePercent = data.mobileUsageGB / data.totalUsageGB * 100

        return when {
            mobilePercent >= 70 -> InsightCard.Config(
                type = InsightCard.Type.WARNING,
                title = "Heavy Mobile Data Usage",
                message = "%d%% of your data was over mobile network (%.2f GB). Connect to WiFi when possible to save your mobile plan."
                    .format(mobilePercent.toInt(), data.mobileUsageGB)
            )

            mobilePercent in 40.0..70.0 -> InsightCard.Config(
                type = InsightCard.Type.TIP,
                title = "Balance Your Networks",
                message = "Mobile data usage is %.0f%% (%.2f GB). ".format(
                    mobilePercent, data.mobileUsageGB
                ) + "Try to favor WiFi for video streaming and downloads."
            )

            wifiPercent >= 80 -> InsightCard.Config(
                type = InsightCard.Type.SUCCESS,
                title = "Smart Network Usage",
                message = "%d%% of your data went through WiFi! You're saving your mobile plan effectively."
                    .format(wifiPercent.toInt())
            )

            else -> null
        }
    }

    // ═══════════════════════════════════════════════
    // 🏆 5. هل تطبيق واحد بيستهلك كتير؟
    // ═══════════════════════════════════════════════
    private fun analyzeTopApp(data: UsageReportData): InsightCard.Config? {
        val topApp = data.topApps.firstOrNull() ?: return null

        return when {
            topApp.percentage >= 40 -> InsightCard.Config(
                type = InsightCard.Type.WARNING,
                title = "One App Dominates",
                message = "%s consumed %.0f%% of your data (%.2f GB). Consider lowering its quality settings or restricting background data."
                    .format(topApp.name, topApp.percentage, topApp.usageGB)
            )

            topApp.percentage >= 25 -> InsightCard.Config(
                type = InsightCard.Type.INFO,
                title = "Top Data Consumer",
                message = "%s used %.2f GB (%d%% of total). It's your top consumer in the %s category."
                    .format(topApp.name, topApp.usageGB, topApp.percentage.toInt(), topApp.category)
            )

            else -> null
        }
    }

    // ═══════════════════════════════════════════════
    // 📊 6. تحليل توازن الفئات
    // ═══════════════════════════════════════════════
    private fun analyzeCategoryBalance(data: UsageReportData): InsightCard.Config? {
        if (data.categoryBreakdown.isEmpty() || data.totalUsageGB <= 0) return null

        val sorted = data.categoryBreakdown.entries.sortedByDescending { it.value }
        val top = sorted.firstOrNull() ?: return null
        val topPercent = top.value / data.totalUsageGB * 100

        // لو فئة واحدة بتاخد أكتر من 50%
        if (topPercent >= 50) {
            val advice = when (top.key.lowercase()) {
                "streaming", "video" -> "Consider lowering video quality (720p instead of 1080p)"
                "social", "social media" -> "Disable auto-play videos in social apps"
                "gaming", "games" -> "Download large game updates over WiFi only"
                "messaging" -> "Disable auto-download for media in messaging apps"
                "browser", "browsing" -> "Use data-saver mode in your browser"
                else -> "Review apps in this category for optimization"
            }

            return InsightCard.Config(
                type = InsightCard.Type.TIP,
                title = "%s Dominates".format(top.key),
                message = "%s took %.0f%% of your data (%.2f GB). %s."
                    .format(top.key, topPercent, top.value, advice)
            )
        }

        return null
    }

    // ═══════════════════════════════════════════════
    // ✅ 7. عادات إيجابية
    // ═══════════════════════════════════════════════
    private fun analyzeGoodHabits(data: UsageReportData): InsightCard.Config? {
        val days = data.dailyUsage
        if (days.size < 3) return null

        val avg = days.sumOf { it.totalGB } / days.size
        val variance = days.map { (it.totalGB - avg) * (it.totalGB - avg) }.sum() / days.size
        val stdDev = kotlin.math.sqrt(variance)

        // لو الاستخدام منتظم (low variance)
        if (avg > 0 && stdDev / avg < 0.3) {
            return InsightCard.Config(
                type = InsightCard.Type.SUCCESS,
                title = "Consistent Usage",
                message = "Your daily usage is very stable (avg %.2f GB/day). ".format(avg) +
                        "Predictable patterns make it easier to manage your data plan."
            )
        }

        return null
    }

    // ═══════════════════════════════════════════════
    // ★ 8. توصية ذكية
    // ═══════════════════════════════════════════════
    private fun generateRecommendation(data: UsageReportData): InsightCard.Config? {
        val days = data.dailyUsage
        if (days.isEmpty()) return null

        val avg = days.sumOf { it.totalGB } / days.size
        val recommendedDailyLimit = avg * 0.85  // 15% أقل من المتوسط

        val mobileHeavy = data.totalUsageGB > 0 &&
                (data.mobileUsageGB / data.totalUsageGB) >= 0.5

        val recommendation = when {
            mobileHeavy && data.topApps.any { it.category.equals("Streaming", true) } ->
                "Block streaming apps on mobile data only. " +
                        "Set a daily soft-limit of %.2f GB.".format(recommendedDailyLimit)

            avg > 2.0 ->
                "Set a daily limit of %.2f GB to reduce usage gradually. ".format(recommendedDailyLimit) +
                        "Enable smart blocking for high-consumption apps."

            else ->
                "Schedule heavy downloads during WiFi hours. " +
                        "Enable background data restrictions for non-essential apps."
        }

        return InsightCard.Config(
            type = InsightCard.Type.TIP,
            title = "Smart Recommendation",
            message = recommendation
        )
    }

    // ═══════════════════════════════════════════════
    // 🔧 Helper: تقدير عدد أيام الفترة
    // ═══════════════════════════════════════════════
    private fun estimateDaysInPeriod(data: UsageReportData): Int {
        val durationMs = data.periodEnd - data.periodStart
        return (durationMs / (1000L * 60 * 60 * 24)).toInt().coerceAtLeast(1)
    }
}
