package com.example.usageguard.ui.settings

data class SettingsState(
    val dataLimitGB: Double = 2.0,
    val alertThresholdPercent: Double = 0.8, // 80%
    val autoBlockEnabled: Boolean = false,
    val selectedLimitOption: LimitOption = LimitOption.GB_2
)

enum class LimitOption(val displayName: String, val valueGB: Double) {
    GB_1("1 GB", 1.0),
    GB_2("2 GB", 2.0),
    GB_3("3 GB", 3.0),
    GB_5("5 GB", 5.0),
    GB_10("10 GB", 10.0),
    CUSTOM("Custom", -1.0) // هنحدد الرقم يدوي
}
