package com.example.usageguard.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.usageguard.data.DeviceSummaryBuilder
import com.example.usageguard.data.model.DeviceSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** استهلاك النهاردة لكل تطبيق — بيتقرا من نفس مصادر الإحصائيات */
class TodayUsageViewModel(application: Application) : AndroidViewModel(application) {

    private val builder = DeviceSummaryBuilder(application)

    private val _summary = MutableStateFlow<DeviceSummary?>(null)
    val summary: StateFlow<DeviceSummary?> = _summary.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val summary = runCatching { builder.build(topApps = 5) }.getOrNull()
            if (summary != null) _summary.value = summary
        }
    }
}
