package com.example.usageguard.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.usageguard.data.model.UnlockedAchievement
import com.example.usageguard.data.model.WeeklyChallenge
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

val Context.achievementsDataStore: DataStore<Preferences>
    by preferencesDataStore(name = "achievements")

class AchievementsDataStore(private val context: Context) {

    companion object {
        val UNLOCKED_KEY = stringPreferencesKey("unlocked_json")
        val CHALLENGE_KEY = stringPreferencesKey("current_challenge_json")
        
        // Counters للـ progress tracking
        val DAYS_TRACKED_KEY = intPreferencesKey("days_tracked")
        val DAYS_VPN_ACTIVE_KEY = intPreferencesKey("days_vpn_active")
        val DAYS_UNDER_LIMIT_KEY = intPreferencesKey("days_under_limit")
        val DAYS_UNDER_50_KEY = intPreferencesKey("days_under_50")
        val APPS_BLOCKED_COUNT_KEY = intPreferencesKey("apps_blocked_count")
        val LAST_TRACK_DATE_KEY = longPreferencesKey("last_track_date")
        val LAST_VPN_DATE_KEY = longPreferencesKey("last_vpn_date")
        
        // Total points
        val TOTAL_POINTS_KEY = intPreferencesKey("total_points")
    }

    private val json = Json { ignoreUnknownKeys = true }

    // ─── Unlocked Achievements ───
    val unlockedAchievements: Flow<List<UnlockedAchievement>>
        get() = context.achievementsDataStore.data.map { prefs ->
            val raw = prefs[UNLOCKED_KEY] ?: "[]"
            try {
                json.decodeFromString<List<UnlockedAchievement>>(raw)
            } catch (e: Exception) {
                emptyList()
            }
        }

    suspend fun unlockAchievement(achievementId: String) {
        val current = unlockedAchievements.first().toMutableList()
        if (current.none { it.id == achievementId }) {
            current.add(UnlockedAchievement(id = achievementId))
            context.achievementsDataStore.edit { prefs ->
                prefs[UNLOCKED_KEY] = json.encodeToString(current.toList())
                // ضيف 100 نقطة لكل achievement
                prefs[TOTAL_POINTS_KEY] = (prefs[TOTAL_POINTS_KEY] ?: 0) + 100
            }
        }
    }

    // ─── Weekly Challenge ───
    val currentChallenge: Flow<WeeklyChallenge?>
        get() = context.achievementsDataStore.data.map { prefs ->
            val raw = prefs[CHALLENGE_KEY] ?: return@map null
            try {
                json.decodeFromString<WeeklyChallenge>(raw)
            } catch (e: Exception) {
                null
            }
        }

    suspend fun saveChallenge(challenge: WeeklyChallenge) {
        context.achievementsDataStore.edit { prefs ->
            prefs[CHALLENGE_KEY] = json.encodeToString(challenge)
        }
    }

    suspend fun updateChallengeProgress(currentGB: Double) {
        val challenge = currentChallenge.first() ?: return
        val updated = challenge.copy(
            currentUsageGB = currentGB,
            isCompleted = currentGB <= challenge.targetGB && 
                          System.currentTimeMillis() >= challenge.endDate
        )
        saveChallenge(updated)
    }

    // ─── Counters ───
    val daysTracked: Flow<Int>
        get() = context.achievementsDataStore.data.map { it[DAYS_TRACKED_KEY] ?: 0 }

    val daysVpnActive: Flow<Int>
        get() = context.achievementsDataStore.data.map { it[DAYS_VPN_ACTIVE_KEY] ?: 0 }

    val daysUnderLimit: Flow<Int>
        get() = context.achievementsDataStore.data.map { it[DAYS_UNDER_LIMIT_KEY] ?: 0 }

    val daysUnder50: Flow<Int>
        get() = context.achievementsDataStore.data.map { it[DAYS_UNDER_50_KEY] ?: 0 }

    val appsBlockedCount: Flow<Int>
        get() = context.achievementsDataStore.data.map { it[APPS_BLOCKED_COUNT_KEY] ?: 0 }

    val totalPoints: Flow<Int>
        get() = context.achievementsDataStore.data.map { it[TOTAL_POINTS_KEY] ?: 0 }

    // ─── Counter Updates ───
    suspend fun incrementDaysTracked() {
        val today = todayId()
        context.achievementsDataStore.edit { prefs ->
            val lastDate = prefs[LAST_TRACK_DATE_KEY] ?: 0L
            if (lastDate != today) {
                prefs[DAYS_TRACKED_KEY] = (prefs[DAYS_TRACKED_KEY] ?: 0) + 1
                prefs[LAST_TRACK_DATE_KEY] = today
            }
        }
    }

    suspend fun incrementVpnActive() {
        val today = todayId()
        context.achievementsDataStore.edit { prefs ->
            val lastDate = prefs[LAST_VPN_DATE_KEY] ?: 0L
            if (lastDate != today) {
                prefs[DAYS_VPN_ACTIVE_KEY] = (prefs[DAYS_VPN_ACTIVE_KEY] ?: 0) + 1
                prefs[LAST_VPN_DATE_KEY] = today
            }
        }
    }

    suspend fun recordDayUsage(percentageOfLimit: Double) {
        context.achievementsDataStore.edit { prefs ->
            if (percentageOfLimit <= 0.8) {
                prefs[DAYS_UNDER_LIMIT_KEY] = (prefs[DAYS_UNDER_LIMIT_KEY] ?: 0) + 1
            }
            if (percentageOfLimit <= 0.5) {
                prefs[DAYS_UNDER_50_KEY] = (prefs[DAYS_UNDER_50_KEY] ?: 0) + 1
            }
        }
    }

    suspend fun setAppsBlockedCount(count: Int) {
        context.achievementsDataStore.edit { prefs ->
            val current = prefs[APPS_BLOCKED_COUNT_KEY] ?: 0
            if (count > current) {
                prefs[APPS_BLOCKED_COUNT_KEY] = count
            }
        }
    }

    private fun todayId(): Long {
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }
}
