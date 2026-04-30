package com.example.usageguard.data.model

import kotlinx.serialization.Serializable

@Serializable
data class ScheduleRule(
    val id: String,
    val name: String,
    val emoji: String,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val activeDays: Set<Int> = setOf(0, 1, 2, 3, 4, 5, 6), // Sun-Sat
    val blockedCategories: Set<String> = emptySet(), // AppCategory names
    val blockedPackages: Set<String> = emptySet(), // specific apps
    val isEnabled: Boolean = true
) {
    fun startTimeStr(): String = "%02d:%02d".format(startHour, startMinute)
    fun endTimeStr(): String = "%02d:%02d".format(endHour, endMinute)

    fun isActiveNow(): Boolean {
        if (!isEnabled) return false

        val now = java.util.Calendar.getInstance()
        val currentDay = (now.get(java.util.Calendar.DAY_OF_WEEK) - 1) // 0=Sun
        if (!activeDays.contains(currentDay)) return false

        val currentMinutes = now.get(java.util.Calendar.HOUR_OF_DAY) * 60 +
                now.get(java.util.Calendar.MINUTE)
        val startMinutes = startHour * 60 + startMinute
        val endMinutes = endHour * 60 + endMinute

        return if (endMinutes > startMinutes) {
            currentMinutes in startMinutes until endMinutes
        } else {
            // Overnight (e.g., 23:00 to 07:00)
            currentMinutes >= startMinutes || currentMinutes < endMinutes
        }
    }

    companion object {
        val DAYS_SHORT = listOf("S", "M", "T", "W", "T", "F", "S")
        val DAYS_FULL = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")

        fun newId(): String = "rule_${System.currentTimeMillis()}"

        fun preset(name: String, emoji: String, startHour: Int, endHour: Int) = ScheduleRule(
            id = newId(),
            name = name,
            emoji = emoji,
            startHour = startHour,
            startMinute = 0,
            endHour = endHour,
            endMinute = 0
        )
    }
}
