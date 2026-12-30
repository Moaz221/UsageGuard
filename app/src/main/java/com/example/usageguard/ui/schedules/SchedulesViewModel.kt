package com.example.usageguard.ui.schedules

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.usageguard.data.SchedulesDataStore
import com.example.usageguard.data.model.AppCategory
import com.example.usageguard.data.model.ScheduleRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SchedulesState(
    val rules: List<ScheduleRule> = emptyList(),
    val isLoading: Boolean = true
)

class SchedulesViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val schedulesStore = SchedulesDataStore(context)

    private val _state = MutableStateFlow(SchedulesState())
    val state: StateFlow<SchedulesState> = _state.asStateFlow()

    init {
        loadRules()
    }

    private fun loadRules() {
        viewModelScope.launch {
            schedulesStore.schedules.collect { rules ->
                _state.update { it.copy(rules = rules, isLoading = false) }
            }
        }
    }

    fun addRule(rule: ScheduleRule) {
        viewModelScope.launch {
            schedulesStore.addRule(rule)
            notifyService()
        }
    }

    fun updateRule(rule: ScheduleRule) {
        viewModelScope.launch {
            schedulesStore.updateRule(rule)
            notifyService()
        }
    }

    fun deleteRule(id: String) {
        viewModelScope.launch {
            schedulesStore.deleteRule(id)
            notifyService()
        }
    }

    fun toggleRule(id: String, enabled: Boolean) {
        viewModelScope.launch {
            schedulesStore.toggleRule(id, enabled)
            notifyService()
        }
    }

    fun addPreset(preset: SchedulePreset) {
        val rule = preset.toRule()
        addRule(rule)
    }

    private fun notifyService() {
        val intent = android.content.Intent("com.example.usageguard.UPDATE_BLOCK_LIST")
        context.sendBroadcast(intent)
    }
}

// ─── Presets ───
enum class SchedulePreset(
    val displayName: String,
    val nameRes: Int,
    val emoji: String,
    val startHour: Int,
    val endHour: Int,
    val categories: Set<String>
) {
    NIGHT_MODE(
        "وضع الليل",
        com.example.usageguard.R.string.sched_preset_night,
        "🌙",
        0, 7,
        setOf(AppCategory.SOCIAL_MEDIA.name, AppCategory.VIDEO_STREAMING.name)
    ),
    STUDY_TIME(
        "وقت المذاكرة",
        com.example.usageguard.R.string.sched_preset_study,
        "📚",
        16, 18,
        setOf(AppCategory.GAMES.name, AppCategory.SOCIAL_MEDIA.name)
    ),
    WORK_HOURS(
        "وقت الشغل",
        com.example.usageguard.R.string.sched_preset_work,
        "💼",
        9, 17,
        setOf(AppCategory.SOCIAL_MEDIA.name, AppCategory.GAMES.name, AppCategory.VIDEO_STREAMING.name)
    ),
    BEDTIME(
        "وقت النوم",
        com.example.usageguard.R.string.sched_preset_bedtime,
        "🛌",
        23, 6,
        setOf(
            AppCategory.SOCIAL_MEDIA.name,
            AppCategory.GAMES.name,
            AppCategory.VIDEO_STREAMING.name,
            AppCategory.NEWS.name
        )
    );

    fun toRule(): ScheduleRule = ScheduleRule(
        id = ScheduleRule.newId(),
        name = displayName,
        emoji = emoji,
        startHour = startHour,
        startMinute = 0,
        endHour = endHour,
        endMinute = 0,
        blockedCategories = categories,
        isEnabled = true
    )
}
