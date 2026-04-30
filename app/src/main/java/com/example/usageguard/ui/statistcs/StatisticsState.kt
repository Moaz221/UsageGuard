package com.example.usageguard.ui.statistics

import com.example.usageguard.data.repository.DailyUsageData
import com.example.usageguard.data.repository.MonthlyUsageData

data class StatisticsState(
    // الشهر الحالي المعروض
    val selectedYear: Int = 0,
    val selectedMonth: Int = 0,       // 0 = January, 11 = December
    val selectedMonthName: String = "",

    // بيانات الشهر المحدد (يوم بيوم)
    val dailyUsageList: List<DailyUsageData> = emptyList(),

    // إجمالي الشهر المحدد
    val monthTotalBytes: Long = 0L,
    val monthMobileBytes: Long = 0L,
    val monthWifiBytes: Long = 0L,

    // مقارنة 3 شهور
    val last3Months: List<MonthlyUsageData> = emptyList(),

    // أعلى أيام استخدام
    val topUsageDays: List<DailyUsageData> = emptyList(),

    // نسبة التغيير عن الشهر السابق
    val changePercentage: Double = 0.0,
    val isIncrease: Boolean = true,

    // Loading
    val isLoading: Boolean = false
) {
    fun monthTotalGB(): Double = monthTotalBytes / (1024.0 * 1024.0 * 1024.0)
    fun monthMobileGB(): Double = monthMobileBytes / (1024.0 * 1024.0 * 1024.0)
    fun monthWifiGB(): Double = monthWifiBytes / (1024.0 * 1024.0 * 1024.0)

    fun mobilePercentage(): Float {
        if (monthTotalBytes <= 0) return 0f
        return (monthMobileBytes.toFloat() / monthTotalBytes.toFloat()).coerceIn(0f, 1f)
    }

    fun wifiPercentage(): Float {
        if (monthTotalBytes <= 0) return 0f
        return (monthWifiBytes.toFloat() / monthTotalBytes.toFloat()).coerceIn(0f, 1f)
    }
}