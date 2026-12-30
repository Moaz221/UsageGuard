package com.example.usageguard.ui.settings

// ⭐ Enums للـ Settings
enum class LimitOption(val displayName: String, val valueGB: Double) {
    GB_1("1 GB", 1.0),
    GB_2("2 GB", 2.0),
    GB_3("3 GB", 3.0),
    GB_5("5 GB", 5.0),
    GB_10("10 GB", 10.0),
    CUSTOM("Custom", -1.0)
}

enum class LimitPeriod(val displayName: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

enum class BlockMode(val displayName: String) {
    TOP_3("Block Top 3 Apps"),
    VIDEO_ONLY("Block Video Apps Only"),
    ALL_LIMITED("Block All Limited Apps")
}

data class SettingsState(
    // Data Limit
    val dataLimitGB: Double = 2.0,
    val selectedLimitOption: LimitOption = LimitOption.GB_2,

    // Alert Threshold
    val alertThresholdPercent: Double = 0.8, // 80%

    // Auto Block
    val autoBlockEnabled: Boolean = false,
    val blockMode: BlockMode = BlockMode.TOP_3,

    // ⭐ Billing Cycle
    val limitPeriod: LimitPeriod = LimitPeriod.DAILY,
    val billingCycleStartDay: Int = 1, // 1-31

    // ⭐ Block on Mobile Data Only
    val blockOnlyOnMobileData: Boolean = false,

    // ⭐ Grace Period
    val gracePeriodEnabled: Boolean = false,
    val gracePeriodSeconds: Int = 30, // 0, 10, 30, 60

    // ⭐ Performance Intervals
    val activeMonitorIntervalSeconds: Int = 30,
    val backgroundMonitorIntervalSeconds: Int = 30,

    // ⭐ General
    val mobileDataWarningEnabled: Boolean = true,
    val dataShieldEnabled: Boolean = false,
    /** القيم اللي فوق اتقرأت فعلاً من الستور (مش defaults) */
    val isLoaded: Boolean = false,

    // ⭐ Smart Mode - Block all except active app
    val smartModeEnabled: Boolean = false
)
