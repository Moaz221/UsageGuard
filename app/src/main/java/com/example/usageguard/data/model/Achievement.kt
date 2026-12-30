package com.example.usageguard.data.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

@Serializable
enum class AchievementTier(val displayName: String, val colorInt: Long) {
    BRONZE("Bronze", 0xFFCD7F32),
    SILVER("Silver", 0xFFC0C0C0),
    GOLD("Gold", 0xFFD4A017),
    PLATINUM("Platinum", 0xFFE5E4E2),
    DIAMOND("Diamond", 0xFFB9F2FF);
    
    val color: Color get() = Color(colorInt)
}

@Serializable
enum class AchievementId(
    val displayName: String,
    val description: String,
    val emoji: String,
    val tier: AchievementTier,
    val targetValue: Int  // depends on type
) {
    // ─── Saving Achievements ───
    DATA_SAVER_BRONZE(
        "Data Saver",
        "Use less than 80% of your daily limit",
        "💰",
        AchievementTier.BRONZE,
        1
    ),
    DATA_SAVER_SILVER(
        "Smart Saver",
        "Save data for 7 days in a row",
        "🥈",
        AchievementTier.SILVER,
        7
    ),
    DATA_SAVER_GOLD(
        "Master Saver",
        "Use less than 50% for 30 days",
        "🥇",
        AchievementTier.GOLD,
        30
    ),
    
    // ─── Shield Achievements ───
    SHIELD_NOVICE(
        "Shield Beginner",
        "Activate VPN for the first time",
        "🛡️",
        AchievementTier.BRONZE,
        1
    ),
    SHIELD_GUARDIAN(
        "Shield Guardian",
        "Keep VPN active for 7 days",
        "⚔️",
        AchievementTier.SILVER,
        7
    ),
    SHIELD_MASTER(
        "Shield Master",
        "Keep VPN active for 30 days",
        "👑",
        AchievementTier.GOLD,
        30
    ),
    
    // ─── Consistency ───
    CONSISTENT_3(
        "Getting Started",
        "Track usage for 3 days",
        "📊",
        AchievementTier.BRONZE,
        3
    ),
    CONSISTENT_7(
        "Weekly Tracker",
        "Track usage for 7 days",
        "📈",
        AchievementTier.SILVER,
        7
    ),
    CONSISTENT_30(
        "Monthly Champion",
        "Track usage for 30 days",
        "🏆",
        AchievementTier.GOLD,
        30
    ),
    
    // ─── Special ───
    EARLY_BIRD(
        "Early Bird",
        "Set up your first limit",
        "🌅",
        AchievementTier.BRONZE,
        1
    ),
    BLOCK_MASTER(
        "Block Master",
        "Block 10 different apps",
        "🚫",
        AchievementTier.SILVER,
        10
    ),
    SCHEDULE_PRO(
        "Schedule Pro",
        "Create 3 active schedules",
        "⏰",
        AchievementTier.GOLD,
        3
    ),
    PERFECT_WEEK(
        "Perfect Week",
        "Complete a week without exceeding limits",
        "💎",
        AchievementTier.PLATINUM,
        7
    ),
    // ─── إنجازات إضافية (مراجعة ٣٠ ديسمبر) ───
    UNDER_LIMIT_14(
        "Two Weeks Under Limit",
        "Stay under your limit for 14 days",
        "📉",
        AchievementTier.BRONZE,
        14
    ),
    SCHEDULE_FIRST(
        "First Schedule",
        "Create your first time-based rule",
        "⏰",
        AchievementTier.BRONZE,
        1
    ),
    BLOCK_FIVE(
        "Blocker",
        "Block 5 apps at once",
        "🚫",
        AchievementTier.BRONZE,
        5
    ),
    TWO_MONTHS(
        "Two Months Tracking",
        "Track your usage for 60 days",
        "📅",
        AchievementTier.GOLD,
        60
    ),
    POINTS_1000(
        "Point Collector",
        "Collect 1000 points",
        "🏅",
        AchievementTier.GOLD,
        1000
    ),

    LEGEND(
        "Data Legend",
        "Unlock all other achievements",
        "🌟",
        AchievementTier.DIAMOND,
        13
    );
}

@Serializable
data class UnlockedAchievement(
    val id: String,  // AchievementId.name
    val unlockedAt: Long = System.currentTimeMillis(),
    val progress: Int = 0
)

@Serializable
data class WeeklyChallenge(
    val id: String,
    val title: String,
    val description: String,
    val targetGB: Double,
    val currentUsageGB: Double = 0.0,
    val startDate: Long = System.currentTimeMillis(),
    val endDate: Long = System.currentTimeMillis() + 7 * 24 * 60 * 60 * 1000L,
    val isCompleted: Boolean = false,
    val rewardEmoji: String = "🥇",
    val rewardTitle: String = "Gold Saver"
) {
    fun progressPercent(): Float {
        if (targetGB <= 0) return 0f
        return (currentUsageGB / targetGB).toFloat().coerceIn(0f, 1f)
    }
    
    fun daysRemaining(): Int {
        val diff = endDate - System.currentTimeMillis()
        return (diff / (24 * 60 * 60 * 1000L)).toInt().coerceAtLeast(0)
    }
}
