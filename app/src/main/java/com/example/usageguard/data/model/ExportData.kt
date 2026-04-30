package com.example.usageguard.data.model

data class UsageReportData(
    val periodStart: Long,
    val periodEnd: Long,
    val totalUsageGB: Double,
    val mobileUsageGB: Double,
    val wifiUsageGB: Double,
    val limitGB: Double,
    val dailyUsage: List<DailyEntry>,
    val topApps: List<AppUsageEntry>,
    val categoryBreakdown: Map<String, Double>
)

data class DailyEntry(
    val date: Long,
    val totalGB: Double,
    val mobileGB: Double,
    val wifiGB: Double
)

data class AppUsageEntry(
    val name: String,
    val packageName: String,
    val usageGB: Double,
    val percentage: Double,
    val category: String
)
