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

    // ⭐ Block Mode
    val blockMode: BlockMode = BlockMode.TOP_3,

    // Loading & Permissions
    val isLoading: Boolean = false,
    val hasPermission: Boolean = false,
    val errorMessage: String? = null
) {
    fun usagePercentage(): Int {
        if (limitGB <= 0.0) return 0
        return ((totalUsedGB / limitGB) * 100).toInt().coerceIn(0, 100)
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
