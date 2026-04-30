package com.example.usageguard.ui.achievements

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.usageguard.data.AchievementsDataStore
import com.example.usageguard.data.model.AchievementId
import com.example.usageguard.data.model.UnlockedAchievement
import com.example.usageguard.data.model.WeeklyChallenge
import com.example.usageguard.utils.AchievementTracker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AchievementDisplay(
    val id: AchievementId,
    val isUnlocked: Boolean,
    val unlockedAt: Long? = null
)

data class AchievementsState(
    val achievements: List<AchievementDisplay> = emptyList(),
    val currentChallenge: WeeklyChallenge? = null,
    val totalPoints: Int = 0,
    val unlockedCount: Int = 0,
    val daysTracked: Int = 0,
    val daysVpnActive: Int = 0,
    val newlyUnlocked: List<AchievementId> = emptyList(),
    val isLoading: Boolean = true
)

class AchievementsViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val achievementsStore = AchievementsDataStore(context)
    private val tracker = AchievementTracker(context)

    private val _state = MutableStateFlow(AchievementsState())
    val state: StateFlow<AchievementsState> = _state.asStateFlow()

    init {
        loadData()
        checkAchievements()
    }

    fun loadData() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }

            val unlocked = achievementsStore.unlockedAchievements.first()
            val unlockedMap = unlocked.associateBy { it.id }

            val allAchievements = AchievementId.entries.map { id ->
                AchievementDisplay(
                    id = id,
                    isUnlocked = unlockedMap.containsKey(id.name),
                    unlockedAt = unlockedMap[id.name]?.unlockedAt
                )
            }

            val challenge = achievementsStore.currentChallenge.first()
            val totalPoints = achievementsStore.totalPoints.first()
            val daysTracked = achievementsStore.daysTracked.first()
            val daysVpn = achievementsStore.daysVpnActive.first()

            _state.update {
                it.copy(
                    achievements = allAchievements,
                    currentChallenge = challenge,
                    totalPoints = totalPoints,
                    unlockedCount = unlocked.size,
                    daysTracked = daysTracked,
                    daysVpnActive = daysVpn,
                    isLoading = false
                )
            }
        }
    }

    fun checkAchievements() {
        viewModelScope.launch {
            val newlyUnlocked = tracker.checkAllAchievements()
            tracker.updateCurrentChallenge()
            
            if (newlyUnlocked.isNotEmpty()) {
                _state.update { it.copy(newlyUnlocked = newlyUnlocked) }
                loadData()  // Reload
            }
        }
    }

    fun startNewChallenge(targetGB: Double) {
        viewModelScope.launch {
            tracker.createWeeklyChallenge(targetGB)
            loadData()
        }
    }

    fun dismissNewlyUnlocked() {
        _state.update { it.copy(newlyUnlocked = emptyList()) }
    }
}
