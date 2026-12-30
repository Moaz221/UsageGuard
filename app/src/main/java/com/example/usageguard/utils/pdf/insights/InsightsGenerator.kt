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
                title = "قربت من الحد",
                message = String.format(java.util.Locale.US, "استهلكت %d بالمئة من حد %.1f جيجا، والفاضي %.2f جيجا بس. جرّب تستخدم الواي فاي لوحده.", percentInt, data.limitGB, remaining)
            )

            percent >= 75 -> InsightCard.Config(
                type = InsightCard.Type.WARNING,
                title = "تنبيه: استهلاك عالي",
                message = String.format(java.util.Locale.US, "وصلت %d بالمئة من حد الباقة. بالمعدل ده ممكن تعدّي %.1f جيجا قريب.", percentInt, data.limitGB)
            )

            percent >= 50 -> InsightCard.Config(
                type = InsightCard.Type.INFO,
                title = "استهلاك متوسط",
                message = String.format(java.util.Locale.US, "أنت على %d بالمئة من الحد وفاضل %.2f جيجا. ماشي في السكة الصح.", percentInt, remaining)
            )

            percent < 30 -> InsightCard.Config(
                type = InsightCard.Type.SUCCESS,
                title = "تحكم ممتاز",
                message = String.format(java.util.Locale.US, "استهلكت %d بالمئة بس من الحد! لسه متاح %.2f جيجا.", percentInt, remaining)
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
                title = "الاستهلاك بيزيد بسرعة",
                message = String.format(java.util.Locale.US, "متوسطك اليومي زاد %.0f بالمئة في الفترة الأخيرة ", changePercent) +
                        String.format(java.util.Locale.US, "(من %.2f لـ %.2f جيجا/يوم). ", firstAvg, secondAvg) +
                        "راجع التطبيقات اللي نزّلتها أو إعداداتها."
            )

            changePercent >= 15 -> InsightCard.Config(
                type = InsightCard.Type.INFO,
                title = "الاستهلاك في زيادة",
                message = String.format(java.util.Locale.US, "الاستهلاك اليومي زاد %.0f بالمئة ", changePercent) +
                        "عن أول الفترة."
            )

            changePercent <= -20 -> InsightCard.Config(
                type = InsightCard.Type.SUCCESS,
                title = "تحسّن كبير!",
                message = String.format(java.util.Locale.US, "استهلاكك اليومي قل %.0f بالمئة ", abs(changePercent)) +
                        String.format(java.util.Locale.US, "(من %.2f لـ %.2f جيجا/يوم). كمّل كده!", firstAvg, secondAvg)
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
            val dateStr = java.text.SimpleDateFormat("d MMM", java.util.Locale.forLanguageTag("ar-EG-u-nu-latn"))
                .format(java.util.Date(peakDay.date))

            return InsightCard.Config(
                type = InsightCard.Type.INFO,
                title = "قمة غير معتادة",
                message = String.format(java.util.Locale.US, "يوم %s استهلكت %.2f جيجا ", dateStr, peakDay.totalGB) +
                        String.format(java.util.Locale.US, "(${peakRatio.toInt()}× متوسطك اليومي %.2f جيجا). ", avgUsage) +
                        "كانت جلسة فيديو ولا تحميل كبير؟"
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
                title = "استهلاك موبايل عالي",
                message = String.format(java.util.Locale.US, "%d بالمئة من بياناتك كانت على شبكة الموبايل (%.2f جيجا). اتصل بالواي فاي لما تقدر توفر باقتك.", mobilePercent.toInt(), data.mobileUsageGB)
            )

            mobilePercent in 40.0..70.0 -> InsightCard.Config(
                type = InsightCard.Type.TIP,
                title = "وازن بين الشبكتين",
                message = String.format(java.util.Locale.US, "استهلاك الموبايل %.0f بالمئة (%.2f جيجا). ",
                    mobilePercent, data.mobileUsageGB
                ) + "جرّب تعتمد على الواي فاي في الفيديو والتحميلات."
            )

            wifiPercent >= 80 -> InsightCard.Config(
                type = InsightCard.Type.SUCCESS,
                title = "استخدام ذكي للشبكة",
                message = String.format(java.util.Locale.US, "%d بالمئة من بياناتك عدّت على الواي فاي! كده بتوفر باقتك.", wifiPercent.toInt())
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
                title = "تطبيق واحد مسيطر",
                message = String.format(java.util.Locale.US, "%s استهلك %.0f بالمئة من بياناتك (%.2f جيجا). جرّب تقلل جودة الفيديو فيه أو تقفل البيانات في الخلفية.", topApp.name, topApp.percentage, topApp.usageGB)
            )

            topApp.percentage >= 25 -> InsightCard.Config(
                type = InsightCard.Type.INFO,
                title = "أكبر مستهلك",
                message = String.format(java.util.Locale.US, "%s استهلك %.2f جيجا (%d بالمئة من الإجمالي). أكبر مستهلك في فئة %s.", topApp.name, topApp.usageGB, topApp.percentage.toInt(), topApp.category)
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
                "streaming", "video", "فيديو" -> "قلل جودة الفيديو (720p بدل 1080p)"
                "social", "social media", "تواصل" -> "اقفل التشغيل التلقائي للفيديو في تطبيقات التواصل"
                "gaming", "games", "ألعاب" -> "نزّل تحديثات الألعاب الكبيرة على الواي فاي بس"
                "messaging", "محادثة" -> "اقفل التحميل التلقائي للميديا في تطبيقات المحادثة"
                "browser", "browsing", "تصفح" -> "استخدم وضع توفير البيانات في المتصفح"
                else -> "راجع التطبيقات في الفئة دي"
            }

            return InsightCard.Config(
                type = InsightCard.Type.TIP,
                title = String.format(java.util.Locale.US, "%s هي المسيطرة", top.key),
                message = String.format(java.util.Locale.US, "%s خدت %.0f بالمئة من بياناتك (%.2f جيجا). %s.", top.key, topPercent, top.value, advice)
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
                title = "استهلاك منتظم",
                message = String.format(java.util.Locale.US, "استهلاكك اليومي ثابت جدًا (متوسط %.2f جيجا/يوم). ", avg) +
                        "النمط الثابت بيسهّل عليك تتحكم في باقتك."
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
                "اقفل تطبيقات الفيديو على بيانات الموبايل بس. " +
                        String.format(java.util.Locale.US, "وحط حد يومي مرن %.2f جيجا.", recommendedDailyLimit)

            avg > 2.0 ->
                String.format(java.util.Locale.US, "حط حد يومي %.2f جيجا عشان تقلل الاستهلاك بالتدريج. ", recommendedDailyLimit) +
                        "وفعّل الحجب الذكي للتطبيقات اللي بتاكل بيانات كتير."

            else ->
                "نزّل الملفات الكبيرة في وقت الواي فاي. " +
                        "وقيّد البيانات في الخلفية للتطبيقات غير الضرورية."
        }

        return InsightCard.Config(
            type = InsightCard.Type.TIP,
            title = "توصية ذكية",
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
