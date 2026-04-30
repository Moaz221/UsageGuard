package com.example.usageguard.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

@Serializable
enum class InsightType(val priority: Int) {
    CRITICAL_USAGE(1),
    LIMIT_PREDICTION(2),
    TOP_CONSUMER(3),
    UNUSUAL_USAGE(4),
    SAVING_TIP(5),
    GOOD_NEWS(6),
    ACHIEVEMENT(7);
    
    val displayName: String
        get() = when (this) {
            CRITICAL_USAGE -> "Critical Usage"
            LIMIT_PREDICTION -> "Limit Prediction"
            TOP_CONSUMER -> "Top Consumer"
            UNUSUAL_USAGE -> "Unusual Activity"
            SAVING_TIP -> "Smart Tip"
            GOOD_NEWS -> "Good News"
            ACHIEVEMENT -> "Achievement"
        }
    
    val icon: ImageVector
        get() = when (this) {
            CRITICAL_USAGE -> Icons.Default.Warning
            LIMIT_PREDICTION -> Icons.AutoMirrored.Filled.TrendingUp
            TOP_CONSUMER -> Icons.Default.LocalFireDepartment
            UNUSUAL_USAGE -> Icons.Default.Notifications
            SAVING_TIP -> Icons.Default.Lightbulb
            GOOD_NEWS -> Icons.Default.CheckCircle
            ACHIEVEMENT -> Icons.Default.EmojiEvents
        }
    
    val color: Color
        get() = when (this) {
            CRITICAL_USAGE -> Color(0xFFEF4444)
            LIMIT_PREDICTION -> Color(0xFFF59E0B)
            TOP_CONSUMER -> Color(0xFFFF5722)
            UNUSUAL_USAGE -> Color(0xFF9C27B0)
            SAVING_TIP -> Color(0xFFFFD54F)
            GOOD_NEWS -> Color(0xFF4CAF50)
            ACHIEVEMENT -> Color(0xFFD4A017)
        }
}

@Serializable
data class SmartInsight(
    val id: String,
    val type: InsightType,
    val title: String,
    val message: String,
    val actionLabel: String? = null,
    val actionRoute: String? = null,  // "block:packageName" أو "limit:packageName"
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val packageName: String? = null
) {
    fun timeAgo(): String {
        val diff = System.currentTimeMillis() - timestamp
        val minutes = diff / 60_000
        val hours = diff / 3_600_000
        val days = diff / 86_400_000
        
        return when {
            minutes < 1 -> "Just now"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 -> "${hours}h ago"
            days < 7 -> "${days}d ago"
            else -> "Long ago"
        }
    }
}
