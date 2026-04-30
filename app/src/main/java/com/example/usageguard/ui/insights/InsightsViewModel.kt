package com.example.usageguard.ui.insights

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.usageguard.data.InsightsDataStore
import com.example.usageguard.data.model.SmartInsight
import com.example.usageguard.data.repository.DataUsageRepository
import com.example.usageguard.data.settings.SettingsDataStore
import com.example.usageguard.utils.InsightsEngine
import com.example.usageguard.utils.SmartNotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InsightsState(
    val insights: List<SmartInsight> = emptyList(),
    val isLoading: Boolean = false,
    val unreadCount: Int = 0
)

class InsightsViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val insightsStore = InsightsDataStore(context)
    private val repository = DataUsageRepository(context)
    private val settingsStore = SettingsDataStore(context)
    private val engine = InsightsEngine(context, repository, settingsStore)
    private val notificationHelper = SmartNotificationHelper(context)

    private val _state = MutableStateFlow(InsightsState())
    val state: StateFlow<InsightsState> = _state.asStateFlow()

    init {
        loadInsights()
    }

    fun loadInsights() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }

            try {
                val newInsights = engine.generateInsights()
                val dismissedIds = insightsStore.dismissedIds.first()
                val readIds = insightsStore.readIds.first()

                // فلتر اللي اتشطف
                val filtered = newInsights
                    .filter { !dismissedIds.contains(it.id) }
                    .map { it.copy(isRead = readIds.contains(it.id)) }

                insightsStore.saveInsights(filtered)

                _state.update {
                    it.copy(
                        insights = filtered,
                        unreadCount = filtered.count { ins -> !ins.isRead },
                        isLoading = false
                    )
                }

                // ⭐ إرسال notifications للـ insights المهمة الجديدة
                filtered.filter {
                    !it.isRead && (
                        it.type.priority <= 2  // CRITICAL أو PREDICTION
                    )
                }.forEach { notificationHelper.showInsight(it) }

            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    fun dismissInsight(id: String) {
        viewModelScope.launch {
            insightsStore.dismissInsight(id)
            _state.update { current ->
                current.copy(
                    insights = current.insights.filter { it.id != id },
                    unreadCount = current.insights.count { !it.isRead && it.id != id }
                )
            }
        }
    }

    fun markAsRead(id: String) {
        viewModelScope.launch {
            insightsStore.markAsRead(id)
            _state.update { current ->
                current.copy(
                    insights = current.insights.map {
                        if (it.id == id) it.copy(isRead = true) else it
                    },
                    unreadCount = (current.unreadCount - 1).coerceAtLeast(0)
                )
            }
        }
    }

    fun handleAction(insight: SmartInsight) {
        markAsRead(insight.id)
        // الـ action نفسه هيتم في الـ Screen
    }
}
