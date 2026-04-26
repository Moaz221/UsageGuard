package com.example.usageguard.ui.dashboard

data class DashboardState(
    val totalUsedGB: Double = 0.0,
    val limitGB: Double = 2.0,
    val isVpnEnabled: Boolean = false,
    val isRunning: Boolean = false,
    val recentAlerts: List<AppAlert> = emptyList(),
    val todayUseGB: Double = 0.0,
    val videoUseGB: Double = 0.0,
    val otherUseGB: Double = 0.0,
    val alertThreshold: Double = 0.8, // ⭐ جديد لنسبة التنبيه

    // ⭐ جديد: لطلب إذن الـ VPN من الشاشة
    val shouldRequestVpnPermission: Boolean = false
) {
    fun usagePercentage(): Int {
        return ((totalUsedGB / limitGB) * 100)
            .toInt()
            .coerceIn(0, 100)
    }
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