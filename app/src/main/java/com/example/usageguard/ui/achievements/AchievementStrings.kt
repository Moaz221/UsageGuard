package com.example.usageguard.ui.achievements

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.usageguard.R
import com.example.usageguard.data.model.AchievementId
import com.example.usageguard.data.model.AchievementTier

/** اسم ووصف الإنجاز بلغة التطبيق */
@Composable
fun achievementTitle(id: AchievementId): String = stringResource(
    when (id) {
        AchievementId.DATA_SAVER_BRONZE -> R.string.ach_data_saver_bronze_title
        AchievementId.DATA_SAVER_SILVER -> R.string.ach_data_saver_silver_title
        AchievementId.DATA_SAVER_GOLD -> R.string.ach_data_saver_gold_title
        AchievementId.SHIELD_NOVICE -> R.string.ach_shield_novice_title
        AchievementId.SHIELD_GUARDIAN -> R.string.ach_shield_guardian_title
        AchievementId.SHIELD_MASTER -> R.string.ach_shield_master_title
        AchievementId.CONSISTENT_3 -> R.string.ach_consistent_3_title
        AchievementId.CONSISTENT_7 -> R.string.ach_consistent_7_title
        AchievementId.CONSISTENT_30 -> R.string.ach_consistent_30_title
        AchievementId.EARLY_BIRD -> R.string.ach_early_bird_title
        AchievementId.BLOCK_MASTER -> R.string.ach_block_master_title
        AchievementId.SCHEDULE_PRO -> R.string.ach_schedule_pro_title
        AchievementId.PERFECT_WEEK -> R.string.ach_perfect_week_title
        AchievementId.UNDER_LIMIT_14 -> R.string.ach_under_limit_14_title
        AchievementId.SCHEDULE_FIRST -> R.string.ach_schedule_first_title
        AchievementId.BLOCK_FIVE -> R.string.ach_block_five_title
        AchievementId.TWO_MONTHS -> R.string.ach_two_months_title
        AchievementId.POINTS_1000 -> R.string.ach_points_1000_title
        AchievementId.LEGEND -> R.string.ach_legend_title
    }
)

@Composable
fun achievementDescription(id: AchievementId): String = stringResource(
    when (id) {
        AchievementId.DATA_SAVER_BRONZE -> R.string.ach_data_saver_bronze_desc
        AchievementId.DATA_SAVER_SILVER -> R.string.ach_data_saver_silver_desc
        AchievementId.DATA_SAVER_GOLD -> R.string.ach_data_saver_gold_desc
        AchievementId.SHIELD_NOVICE -> R.string.ach_shield_novice_desc
        AchievementId.SHIELD_GUARDIAN -> R.string.ach_shield_guardian_desc
        AchievementId.SHIELD_MASTER -> R.string.ach_shield_master_desc
        AchievementId.CONSISTENT_3 -> R.string.ach_consistent_3_desc
        AchievementId.CONSISTENT_7 -> R.string.ach_consistent_7_desc
        AchievementId.CONSISTENT_30 -> R.string.ach_consistent_30_desc
        AchievementId.EARLY_BIRD -> R.string.ach_early_bird_desc
        AchievementId.BLOCK_MASTER -> R.string.ach_block_master_desc
        AchievementId.SCHEDULE_PRO -> R.string.ach_schedule_pro_desc
        AchievementId.PERFECT_WEEK -> R.string.ach_perfect_week_desc
        AchievementId.UNDER_LIMIT_14 -> R.string.ach_under_limit_14_desc
        AchievementId.SCHEDULE_FIRST -> R.string.ach_schedule_first_desc
        AchievementId.BLOCK_FIVE -> R.string.ach_block_five_desc
        AchievementId.TWO_MONTHS -> R.string.ach_two_months_desc
        AchievementId.POINTS_1000 -> R.string.ach_points_1000_desc
        AchievementId.LEGEND -> R.string.ach_legend_desc
    }
)

@Composable
fun tierName(tier: AchievementTier): String = stringResource(
    when (tier) {
        AchievementTier.BRONZE -> R.string.ach_tier_bronze
        AchievementTier.SILVER -> R.string.ach_tier_silver
        AchievementTier.GOLD -> R.string.ach_tier_gold
        AchievementTier.PLATINUM -> R.string.ach_tier_platinum
        AchievementTier.DIAMOND -> R.string.ach_tier_diamond
    }
)
