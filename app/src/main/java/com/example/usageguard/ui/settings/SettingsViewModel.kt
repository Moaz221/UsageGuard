package com.example.usageguard.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.usageguard.data.settings.SettingsDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsDataStore = SettingsDataStore(application.applicationContext)

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    init {
        // المجموعة الأولى: إعدادات السعة والدورة المحاسبية
        viewModelScope.launch {
            combine(
                settingsDataStore.dataLimitGB,
                settingsDataStore.alertThreshold,
                settingsDataStore.autoBlockEnabled,
                settingsDataStore.limitPeriod,
                settingsDataStore.billingCycleStartDay
            ) { limit, threshold, autoBlock, period, startDay ->
                _state.update { it.copy(
                    dataLimitGB = limit,
                    selectedLimitOption = getOptionFromValue(limit),
                    alertThresholdPercent = threshold,
                    autoBlockEnabled = autoBlock,
                    limitPeriod = getPeriodFromString(period),
                    billingCycleStartDay = startDay,
                    isLoaded = true
                ) }
            }.collect {}
        }

        // المجموعة الثانية: وضع الحظر وفترة السماح
        viewModelScope.launch {
            combine(
                settingsDataStore.blockMode,
                settingsDataStore.blockOnlyOnMobileData,
                settingsDataStore.gracePeriodEnabled,
                settingsDataStore.gracePeriodSeconds
            ) { mode, mobileOnly, graceEnabled, graceSecs ->
                _state.update { it.copy(
                    blockMode = getBlockModeFromString(mode),
                    blockOnlyOnMobileData = mobileOnly,
                    gracePeriodEnabled = graceEnabled,
                    gracePeriodSeconds = graceSecs
                ) }
            }.collect {}
        }

        // المجموعة الثالثة: الأداء والتحذيرات العامة
        viewModelScope.launch {
            combine(
                settingsDataStore.activeMonitorIntervalSeconds,
                settingsDataStore.backgroundMonitorIntervalSeconds,
                settingsDataStore.mobileDataWarningEnabled,
                settingsDataStore.dataShieldEnabled
            ) { active, background, warning, shield ->
                _state.update { it.copy(
                    activeMonitorIntervalSeconds = active,
                    backgroundMonitorIntervalSeconds = background,
                    mobileDataWarningEnabled = warning,
                    dataShieldEnabled = shield
                ) }
            }.collect {}
        }

        // ⭐ المجموعة الرابعة الجديدة - Smart Mode
        viewModelScope.launch {
            settingsDataStore.smartModeEnabled.collect { smartMode ->
                _state.update { it.copy(smartModeEnabled = smartMode) }
            }
        }
    }

    // ============================================
    // Data Limit
    // ============================================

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

    // ============================================
    // Alert Threshold
    // ============================================

    fun setAlertThreshold(percent: Double) {
        _state.update { it.copy(alertThresholdPercent = percent) }
        viewModelScope.launch {
            settingsDataStore.saveAlertThreshold(percent)
        }
    }

    // ============================================
    // Auto Block & Block Mode
    // ============================================

    fun toggleAutoBlock(enabled: Boolean) {
        _state.update { it.copy(autoBlockEnabled = enabled) }
        viewModelScope.launch {
            settingsDataStore.saveAutoBlock(enabled)
        }
    }

    fun setBlockMode(mode: BlockMode) {
        _state.update { it.copy(blockMode = mode) }
        viewModelScope.launch {
            settingsDataStore.saveBlockMode(mode.name)
        }
    }

    // ============================================
    // Billing Cycle
    // ============================================

    fun setLimitPeriod(period: LimitPeriod) {
        _state.update { it.copy(limitPeriod = period) }
        viewModelScope.launch {
            settingsDataStore.saveLimitPeriod(period.name)
        }
    }

    fun setBillingCycleStartDay(day: Int) {
        _state.update { it.copy(billingCycleStartDay = day) }
        viewModelScope.launch {
            settingsDataStore.saveBillingCycleStartDay(day)
        }
    }

    // ============================================
    // Block Only on Mobile Data
    // ============================================

    fun toggleBlockOnlyOnMobileData(enabled: Boolean) {
        _state.update { it.copy(blockOnlyOnMobileData = enabled) }
        viewModelScope.launch {
            settingsDataStore.saveBlockOnlyOnMobileData(enabled)
        }
    }

    // ============================================
    // Grace Period
    // ============================================

    fun toggleGracePeriod(enabled: Boolean) {
        _state.update { it.copy(gracePeriodEnabled = enabled) }
        viewModelScope.launch {
            settingsDataStore.saveGracePeriodEnabled(enabled)
        }
    }

    fun setGracePeriodSeconds(seconds: Int) {
        _state.update { it.copy(gracePeriodSeconds = seconds) }
        viewModelScope.launch {
            settingsDataStore.saveGracePeriodSeconds(seconds)
        }
    }

    // ============================================
    // Performance Intervals
    // ============================================

    fun setActiveMonitorInterval(seconds: Int) {
        _state.update { it.copy(activeMonitorIntervalSeconds = seconds) }
        viewModelScope.launch {
            settingsDataStore.saveActiveMonitorInterval(seconds)
        }
    }

    fun setBackgroundMonitorInterval(seconds: Int) {
        _state.update { it.copy(backgroundMonitorIntervalSeconds = seconds) }
        viewModelScope.launch {
            settingsDataStore.saveBackgroundMonitorInterval(seconds)
        }
    }

    // ============================================
    // General
    // ============================================

    fun toggleMobileDataWarning(enabled: Boolean) {
        _state.update { it.copy(mobileDataWarningEnabled = enabled) }
        viewModelScope.launch {
            settingsDataStore.saveMobileDataWarningEnabled(enabled)
        }
    }

    fun toggleDataShield(enabled: Boolean) {
        _state.update { it.copy(dataShieldEnabled = enabled) }
        viewModelScope.launch {
            settingsDataStore.saveDataShieldEnabled(enabled)
        }
    }

    // ============================================
    // ⭐ Smart Mode
    // ============================================

    fun toggleSmartMode(enabled: Boolean) {
        _state.update { it.copy(smartModeEnabled = enabled) }
        viewModelScope.launch {
            settingsDataStore.saveSmartModeEnabled(enabled)

            // ⭐ تنبيه الـ VPN service لإعادة التشغيل بالـ mode الجديد
            val intent = android.content.Intent("com.example.usageguard.UPDATE_BLOCK_LIST")
            getApplication<Application>().sendBroadcast(intent)
        }
    }

    // ============================================
    // Helpers
    // ============================================

    private fun getOptionFromValue(value: Double): LimitOption {
        return LimitOption.entries.find { it.valueGB == value } ?: LimitOption.CUSTOM
    }

    private fun getPeriodFromString(period: String): LimitPeriod {
        return try {
            LimitPeriod.valueOf(period)
        } catch (e: Exception) {
            LimitPeriod.DAILY
        }
    }

    private fun getBlockModeFromString(mode: String): BlockMode {
        return try {
            BlockMode.valueOf(mode)
        } catch (e: Exception) {
            BlockMode.TOP_3
        }
    }
}
