package com.example.usageguard.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.usageguard.data.settings.SettingsDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsDataStore = SettingsDataStore(application.applicationContext)

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    init {
        // 1. قراءة ليميت البيانات
        viewModelScope.launch {
            settingsDataStore.dataLimitGB.collect { limit ->
                _state.update { 
                    it.copy(
                        dataLimitGB = limit,
                        selectedLimitOption = getOptionFromValue(limit)
                    ) 
                }
            }
        }

        // 2. قراءة نسبة التنبيه
        viewModelScope.launch {
            settingsDataStore.alertThreshold.collect { threshold ->
                _state.update { it.copy(alertThresholdPercent = threshold) }
            }
        }

        // 3. قراءة حالة الحظر التلقائي (Auto Block)
        viewModelScope.launch {
            settingsDataStore.autoBlockEnabled.collect { enabled ->
                _state.update { it.copy(autoBlockEnabled = enabled) }
            }
        }
    }

    fun selectLimitOption(option: LimitOption) {
        _state.update { 
            it.copy(
                selectedLimitOption = option,
                dataLimitGB = if (option != LimitOption.CUSTOM) option.valueGB else it.dataLimitGB
            ) 
        }

        if (option != LimitOption.CUSTOM) {
            viewModelScope.launch {
                settingsDataStore.saveDataLimit(option.valueGB)
            }
        }
    }

    fun setCustomLimit(valueGB: Double) {
        if (valueGB > 0) {
            _state.update { it.copy(dataLimitGB = valueGB) }
            viewModelScope.launch {
                settingsDataStore.saveDataLimit(valueGB)
            }
        }
    }

    fun setAlertThreshold(percent: Double) {
        _state.update { it.copy(alertThresholdPercent = percent) }
        viewModelScope.launch {
            settingsDataStore.saveAlertThreshold(percent)
        }
    }

    // ⭐ تحديث: حفظ حالة الحظر التلقائي في الـ DataStore
    fun toggleAutoBlock(enabled: Boolean) {
        _state.update { it.copy(autoBlockEnabled = enabled) }
        viewModelScope.launch {
            settingsDataStore.saveAutoBlock(enabled)
        }
    }

    private fun getOptionFromValue(value: Double): LimitOption {
        return LimitOption.entries.find { it.valueGB == value } ?: LimitOption.CUSTOM
    }
}
