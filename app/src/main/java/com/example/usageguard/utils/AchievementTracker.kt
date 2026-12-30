package com.example.usageguard.utils

import android.content.Context
import com.example.usageguard.data.AchievementsDataStore
import com.example.usageguard.data.BlockListDataStore
import com.example.usageguard.data.SchedulesDataStore
import com.example.usageguard.data.model.AchievementId
import com.example.usageguard.data.model.WeeklyChallenge
import com.example.usageguard.data.repository.DataUsageRepository
import com.example.usageguard.data.settings.SettingsDataStore
import kotlinx.coroutines.flow.first

class AchievementTracker(private val context: Context) {

    private val achievementsStore = AchievementsDataStore(context)
    private val settingsStore = SettingsDataStore(context)
    private val blockListStore = BlockListDataStore(context)
    private val schedulesStore = SchedulesDataStore(context)
    private val repository = DataUsageRepository(context)

    /**
     * Run كل التحققات
     */
    suspend fun checkAllAchievements(): List<AchievementId> {
        val newlyUnlocked = mutableListOf<AchievementId>()
        val unlockedSet = achievementsStore.unlockedAchievements.first()
            .map { it.id }
            .toSet()

        try {
            // Update counters first
            achievementsStore.incrementDaysTracked()

            val limitGB = settingsStore.dataLimitGB.first()
            val apps = repository.getAppsDataUsage().first()
            val totalGB = apps.sumOf { it.usageBytes } / (1024.0 * 1024.0 * 1024.0)
            val percentageUsed = if (limitGB > 0) totalGB / limitGB else 0.0
            
            achievementsStore.recordDayUsage(percentageUsed)

            // Track blocked apps count
            val blockedCount = blockListStore.blockedPackages.first().size
            achievementsStore.setAppsBlockedCount(blockedCount)

            // ─── Check Each Achievement ───
            val daysTracked = achievementsStore.daysTracked.first()
            val daysVpn = achievementsStore.daysVpnActive.first()
            val daysUnderLimit = achievementsStore.daysUnderLimit.first()
            val daysUnder50 = achievementsStore.daysUnder50.first()
            val maxBlocked = achievementsStore.appsBlockedCount.first()
            val schedulesCount = schedulesStore.schedules.first()
                .count { it.isEnabled }

            // ─── Saving ───
            checkAndUnlock(
                AchievementId.DATA_SAVER_BRONZE,
                percentageUsed <= 0.8,
                unlockedSet, newlyUnlocked
            )
            checkAndUnlock(
                AchievementId.DATA_SAVER_SILVER,
                daysUnderLimit >= 7,
                unlockedSet, newlyUnlocked
            )
            checkAndUnlock(
                AchievementId.DATA_SAVER_GOLD,
                daysUnder50 >= 30,
                unlockedSet, newlyUnlocked
            )

            // ─── Shield ───
            val isVpnRunning = context.getSharedPreferences("vpn_state", Context.MODE_PRIVATE)
                .getBoolean("is_running", false)
            if (isVpnRunning) achievementsStore.incrementVpnActive()
            
            checkAndUnlock(
                AchievementId.SHIELD_NOVICE,
                daysVpn >= 1,
                unlockedSet, newlyUnlocked
            )
            checkAndUnlock(
                AchievementId.SHIELD_GUARDIAN,
                daysVpn >= 7,
                unlockedSet, newlyUnlocked
            )
            checkAndUnlock(
                AchievementId.SHIELD_MASTER,
                daysVpn >= 30,
                unlockedSet, newlyUnlocked
            )

            // ─── Consistency ───
            checkAndUnlock(
                AchievementId.CONSISTENT_3,
                daysTracked >= 3,
                unlockedSet, newlyUnlocked
            )
            checkAndUnlock(
                AchievementId.CONSISTENT_7,
                daysTracked >= 7,
                unlockedSet, newlyUnlocked
            )
            checkAndUnlock(
                AchievementId.CONSISTENT_30,
                daysTracked >= 30,
                unlockedSet, newlyUnlocked
            )

            // ─── Special ───
            checkAndUnlock(
                AchievementId.EARLY_BIRD,
                limitGB > 0,
                unlockedSet, newlyUnlocked
            )
            checkAndUnlock(
                AchievementId.BLOCK_MASTER,
                maxBlocked >= 10,
                unlockedSet, newlyUnlocked
            )
            checkAndUnlock(
                AchievementId.SCHEDULE_PRO,
                schedulesCount >= 3,
                unlockedSet, newlyUnlocked
            )
            checkAndUnlock(
                AchievementId.PERFECT_WEEK,
                daysUnderLimit >= 7,
                unlockedSet, newlyUnlocked
            )

            // ─── إنجازات إضافية ───
            checkAndUnlock(
                AchievementId.UNDER_LIMIT_14,
                daysUnderLimit >= 14,
                unlockedSet, newlyUnlocked
            )
            checkAndUnlock(
                AchievementId.SCHEDULE_FIRST,
                schedulesCount >= 1,
                unlockedSet, newlyUnlocked
            )
            checkAndUnlock(
                AchievementId.BLOCK_FIVE,
                maxBlocked >= 5,
                unlockedSet, newlyUnlocked
            )
            checkAndUnlock(
                AchievementId.TWO_MONTHS,
                daysTracked >= 60,
                unlockedSet, newlyUnlocked
            )
            checkAndUnlock(
                AchievementId.POINTS_1000,
                achievementsStore.totalPoints.first() >= 1000,
                unlockedSet, newlyUnlocked
            )

            // ─── Legend (Last) ───
            val totalUnlocked = achievementsStore.unlockedAchievements.first().size
            checkAndUnlock(
                AchievementId.LEGEND,
                totalUnlocked >= 13,
                unlockedSet, newlyUnlocked
            )

        } catch (e: Exception) {
            // silent fail
        }

        return newlyUnlocked
    }

    private suspend fun checkAndUnlock(
        achievement: AchievementId,
        condition: Boolean,
        unlockedSet: Set<String>,
        newlyUnlocked: MutableList<AchievementId>
    ) {
        if (condition && !unlockedSet.contains(achievement.name)) {
            achievementsStore.unlockAchievement(achievement.name)
            newlyUnlocked.add(achievement)
        }
    }

    /**
     * إنشاء weekly challenge جديد
     */
    suspend fun createWeeklyChallenge(targetGB: Double): WeeklyChallenge {
        val now = System.currentTimeMillis()
        val weekMillis = 7 * 24 * 60 * 60 * 1000L
        
        val challenge = WeeklyChallenge(
            id = "challenge_${now}",
            title = "Save Data Challenge",
            description = "Use less than ${"%.1f".format(targetGB)} GB this week",
            targetGB = targetGB,
            startDate = now,
            endDate = now + weekMillis,
            rewardEmoji = "🥇",
            rewardTitle = "Gold Saver"
        )
        
        achievementsStore.saveChallenge(challenge)
        return challenge
    }

    suspend fun updateCurrentChallenge() {
        try {
            val apps = repository.getAppsDataUsage().first()
            val totalGB = apps.sumOf { it.usageBytes } / (1024.0 * 1024.0 * 1024.0)
            achievementsStore.updateChallengeProgress(totalGB)
        } catch (_: Exception) { }
    }
}
