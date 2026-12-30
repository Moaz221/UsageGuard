package com.example.usageguard.ui.dashboard

import com.example.usageguard.ui.settings.BlockMode
import com.example.usageguard.ui.settings.LimitPeriod

data class DashboardState(
    // Usage Data
    val totalUsedGB: Double = 0.0,
    val limitGB: Double = 2.0,
    val todayUseGB: Double = 0.0,
    val videoUseGB: Double = 0.0,
    val otherUseGB: Double = 0.0,
    val mobileUseGB: Double = 0.0,
    val wifiUseGB: Double = 0.0,

    // Alerts
    val recentAlerts: List<AppAlert> = emptyList(),

    // VPN State
    val isVpnEnabled: Boolean = false,
    val isRunning: Boolean = false,
    val shouldRequestVpnPermission: Boolean = false,

    // Threshold
    val alertThreshold: Double = 0.8,

    // ⭐ Billing Cycle
    val limitPeriod: LimitPeriod = LimitPeriod.DAILY,
    val billingCycleStartDay: Int = 1,
    val currentCycleStart: Long = 0L, // timestamp
    val daysRemaining: Int = 0,
    val elapsedDays: Int = 1,

    // ⭐ Block Mode
    val blockMode: BlockMode = BlockMode.TOP_3,

    // ⭐ تحليل حقيقي للكلام اللي تحت الأرقام
    val topApps: List<TopAppUsage> = emptyList(),
    val dailyBytes: List<Long> = emptyList(),        // آخر 7 أيام، من الأقدم للأحدث
    val avgDailyBytes: Long = 0L,
    val deltaPercent: Int? = null,                   // معدلك أعلى/أقل من المستدام بكام %
    val daysToEmpty: Int? = null,
    val daysEarly: Int? = null,
    val limitRows: List<AppLimitRow> = emptyList(),

    // Loading & Permissions
    val isLoading: Boolean = false,
    val hasPermission: Boolean = false,
    val errorMessage: String? = null
) {
    val remainingGB: Double get() = (limitGB - totalUsedGB).coerceAtLeast(0.0)

    val remainingBytes: Long get() = (remainingGB * 1024.0 * 1024.0 * 1024.0).toLong()

    fun usagePercentage(): Int {
        if (limitGB <= 0.0) return 0
        return ((totalUsedGB / limitGB) * 100).toInt().coerceIn(0, 100)
    }

    /** نفس النسبة بس بالكسور: عشان تحت 1% تظهر 0.42% مش 0% */
    fun usagePercentageExact(): Double {
        if (limitGB <= 0.0) return 0.0
        return ((totalUsedGB / limitGB) * 100).coerceIn(0.0, 100.0)
    }
}

/** تطبيق في قايمة "مين بياكل الباقة" */
data class TopAppUsage(
    val name: String,
    val packageName: String,
    val bytes: Long,
    val mobileBytes: Long = 0L
)

/** صف في كارت "حدود التطبيقات" */
data class AppLimitRow(
    val name: String,
    val packageName: String,
    val limitGB: Double,
    val usedTodayBytes: Long
) {
    val overLimit: Boolean get() = limitGB > 0 && usedTodayBytes >= (limitGB * 1024.0 * 1024.0 * 1024.0)
}

data class AppAlert(
    val appName: String,
    val packageName: String,
    val iconRes: Int? = null,
    val alertMessage: String,
    val timeAgo: String,
    val severity: AlertSeverity
)

enum class AlertSeverity {
    WARNING,
    CRITICAL
}
