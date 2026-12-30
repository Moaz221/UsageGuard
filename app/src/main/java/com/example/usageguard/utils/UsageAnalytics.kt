package com.example.usageguard.utils

import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * حسابات الكلام التحليلي في الداشبورد (كلها pure عشان تتختبر).
 * مفيش أي رقم ثابت هنا: كل حاجة بتتحسب من الاستهلاك الحقيقي.
 */
object UsageAnalytics {

    /**
     * المعدل اليومي اللي يخليك ماشي على الحد بالظبط
     * (الحد ÷ عدد أيام الدورة الكاملة).
     */
    fun sustainableDailyBytes(limitBytes: Long, cycleDays: Int): Long {
        if (limitBytes <= 0L || cycleDays <= 0) return 0L
        return limitBytes / cycleDays
    }

    /**
     * معدلك اليومي أعلى (أو أقل) من المعدل المستدام بكام في المية.
     * بيرجع null لو مفيش بيانات كفاية.
     */
    fun deltaPercent(avgDailyBytes: Long, sustainableBytes: Long): Int? {
        if (sustainableBytes <= 0L) return null
        val diff = (avgDailyBytes - sustainableBytes).toDouble() / sustainableBytes
        return (diff * 100).roundToInt()
    }

    /**
     * بالسرعة دي الباقة تخلص بعد كام يوم.
     * null = مفيش استهلاك مسجّل.
     */
    fun daysToEmpty(remainingBytes: Long, avgDailyBytes: Long): Int? {
        if (remainingBytes <= 0L) return 0
        if (avgDailyBytes <= 0L) return null
        return ceil(remainingBytes.toDouble() / avgDailyBytes).toInt().coerceAtLeast(1)
    }

    /**
     * هتخلص قبل آخر الدورة بكام يوم (موجب = بدري، سالب = هتفضل معاك زيادة).
     */
    fun daysEarly(daysLeftInCycle: Int, daysToEmpty: Int?): Int? {
        if (daysToEmpty == null) return null
        return daysLeftInCycle - daysToEmpty
    }

    /** متوسط الأيام اللي فاتت (لرسم البياني) */
    fun averageOf(values: List<Long>): Long {
        val used = values.filter { it > 0L }
        if (used.isEmpty()) return 0L
        return used.sum() / used.size
    }

    /**
     * أعلى N عناصر من خريطة (package → bytes) بأسمائها.
     * [nameOf] بترجع اسم التطبيق من الباكدج.
     */
    fun topApps(
        usageByPackage: Map<String, Long>,
        limit: Int = 3,
        nameOf: (String) -> String
    ): List<Triple<String, String, Long>> =
        usageByPackage.entries
            .filter { it.value > 0L }
            .sortedByDescending { it.value }
            .take(limit)
            .map { Triple(nameOf(it.key), it.key, it.value) }
}
