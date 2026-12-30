package com.example.usageguard.ui.achievements

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.usageguard.data.model.AchievementId

/**
 * أيقونة لكل إنجاز بدل الإيموجي (قاعدة: مفيش إيموجي في الواجهة).
 */
fun achievementIcon(id: AchievementId): ImageVector = when (id) {
    AchievementId.DATA_SAVER_BRONZE,
    AchievementId.DATA_SAVER_SILVER,
    AchievementId.DATA_SAVER_GOLD -> Icons.Default.Savings

    AchievementId.SHIELD_NOVICE,
    AchievementId.SHIELD_GUARDIAN,
    AchievementId.SHIELD_MASTER -> Icons.Default.Shield

    AchievementId.CONSISTENT_3 -> Icons.Default.BarChart
    AchievementId.CONSISTENT_7 -> Icons.Default.Insights
    AchievementId.CONSISTENT_30 -> Icons.Default.EmojiEvents

    AchievementId.EARLY_BIRD -> Icons.Default.Verified
    AchievementId.BLOCK_MASTER -> Icons.Default.Block
    AchievementId.SCHEDULE_PRO -> Icons.Default.Schedule
    AchievementId.PERFECT_WEEK -> Icons.Default.CalendarToday
    AchievementId.UNDER_LIMIT_14 -> Icons.Default.Insights
    AchievementId.SCHEDULE_FIRST -> Icons.Default.Schedule
    AchievementId.BLOCK_FIVE -> Icons.Default.Block
    AchievementId.TWO_MONTHS -> Icons.Default.CalendarToday
    AchievementId.POINTS_1000 -> Icons.Default.EmojiEvents
    AchievementId.LEGEND -> Icons.Default.Star
}
