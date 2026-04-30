package com.example.usageguard.ui.apps

data class AppItem(
    val name: String,
    val packageName: String,
    val usageBytes: Long,
    val lastUsed: String,
    val isVideoApp: Boolean,
    val isBlocked: Boolean,
    val hasCustomLimit: Boolean = false,
    val customLimitGB: Double = 0.0
) {
    fun formattedUsage(): String {
        return when {
            usageBytes >= 1_073_741_824L -> "%.1f GB".format(usageBytes / 1_073_741_824.0)
            usageBytes >= 1_048_576L -> "%.1f MB".format(usageBytes / 1_048_576.0)
            usageBytes >= 1024L -> "%.1f KB".format(usageBytes / 1024.0)
            else -> "$usageBytes B"
        }
    }

    fun usageGB(): Double {
        return usageBytes / (1024.0 * 1024.0 * 1024.0)
    }
}

enum class AppsTab(val title: String) {
    ALL("All"),
    BLOCKED("Blocked"),
    VIDEO("Video")
}