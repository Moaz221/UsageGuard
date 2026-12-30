package com.example.usageguard.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.settingsDataStore: DataStore<Preferences>
        by preferencesDataStore(name = "user_settings")

class SettingsDataStore(private val context: Context) {

    /**
     * ترحيل مرة واحدة: النسخ القديمة كانت بتكتب DAILY كـdefault من غير ما المستخدم
     * يختار حاجة، فالداشبورد كان بيحسب دورة يومية والإعدادات بتعرض شهري.
     * لو مفيش flag إنه اختار بنفسه والقيمة DAILY ويوم 1 → نحولها MONTHLY/1.
     * @return true لو اتعمل ترحيل
     */
    suspend fun migrateLegacyCycleIfNeeded(): Boolean {
        var migrated = false
        context.settingsDataStore.edit { prefs ->
            val chosen = prefs[CYCLE_CHOSEN_KEY] ?: false
            val period = prefs[LIMIT_PERIOD_KEY] ?: "MONTHLY"
            val startDay = prefs[BILLING_CYCLE_START_DAY_KEY] ?: 1
            if (!chosen && period == "DAILY" && startDay == 1) {
                prefs[LIMIT_PERIOD_KEY] = "MONTHLY"
                prefs[BILLING_CYCLE_START_DAY_KEY] = 1
                prefs[CYCLE_CHOSEN_KEY] = true
                migrated = true
            }
        }
        return migrated
    }

    companion object {
        // Data Limit
        val DATA_LIMIT_GB_KEY = doublePreferencesKey("data_limit_gb")
        val ALERT_THRESHOLD_KEY = doublePreferencesKey("alert_threshold_percent")
        val AUTO_BLOCK_KEY = booleanPreferencesKey("auto_block_enabled")

        // General
        val DATA_SHIELD_ENABLED_KEY = booleanPreferencesKey("data_shield_enabled")
        val MOBILE_DATA_WARNING_ENABLED_KEY = booleanPreferencesKey("mobile_data_warning_enabled")

        // ⭐ Billing Cycle
        val LIMIT_PERIOD_KEY = stringPreferencesKey("limit_period") // "DAILY", "WEEKLY", "MONTHLY"
        val BILLING_CYCLE_START_DAY_KEY = intPreferencesKey("billing_cycle_start_day") // 1-31
        /** المستخدم غيّر الدورة بنفسه؟ (بنستخدمه عشان مانلمسش اختياره في الترحيل) */
        val CYCLE_CHOSEN_KEY = booleanPreferencesKey("billing_cycle_chosen")

        // ⭐ Block Mode
        val BLOCK_MODE_KEY = stringPreferencesKey("block_mode") // "TOP_3", "VIDEO_ONLY", "ALL_LIMITED"

        // ⭐ Block on Mobile Data Only
        val BLOCK_ONLY_MOBILE_KEY = booleanPreferencesKey("block_only_mobile_data")

        // ⭐ Grace Period
        val GRACE_PERIOD_ENABLED_KEY = booleanPreferencesKey("grace_period_enabled")
        val GRACE_PERIOD_SECONDS_KEY = intPreferencesKey("grace_period_seconds")

        // ⭐ Performance Intervals
        val ACTIVE_MONITOR_INTERVAL_KEY = intPreferencesKey("active_monitor_interval_seconds")
        val BACKGROUND_MONITOR_INTERVAL_KEY = intPreferencesKey("background_monitor_interval_seconds")

        // ⭐ Smart Mode
        val SMART_MODE_ENABLED_KEY = booleanPreferencesKey("smart_mode_enabled")
    }

    // ============================================
    // Reads (Flows)
    // ============================================

    val dataLimitGB: Flow<Double>
        get() = context.settingsDataStore.data.map { prefs ->
            prefs[DATA_LIMIT_GB_KEY] ?: 2.0
        }

    val alertThreshold: Flow<Double>
        get() = context.settingsDataStore.data.map { prefs ->
            prefs[ALERT_THRESHOLD_KEY] ?: 0.8
        }

    val autoBlockEnabled: Flow<Boolean>
        get() = context.settingsDataStore.data.map { prefs ->
            prefs[AUTO_BLOCK_KEY] ?: false
        }

    val dataShieldEnabled: Flow<Boolean>
        get() = context.settingsDataStore.data.map { prefs ->
            prefs[DATA_SHIELD_ENABLED_KEY] ?: false
        }

    val mobileDataWarningEnabled: Flow<Boolean>
        get() = context.settingsDataStore.data.map { prefs ->
            prefs[MOBILE_DATA_WARNING_ENABLED_KEY] ?: true
        }

    // ⭐ Billing Cycle
    val limitPeriod: Flow<String>
        get() = context.settingsDataStore.data.map { prefs ->
            prefs[LIMIT_PERIOD_KEY] ?: "MONTHLY"
        }

    val billingCycleStartDay: Flow<Int>
        get() = context.settingsDataStore.data.map { prefs ->
            prefs[BILLING_CYCLE_START_DAY_KEY] ?: 1
        }

    // ⭐ Block Mode
    val blockMode: Flow<String>
        get() = context.settingsDataStore.data.map { prefs ->
            prefs[BLOCK_MODE_KEY] ?: "TOP_3"
        }

    // ⭐ Block on Mobile Data Only
    val blockOnlyOnMobileData: Flow<Boolean>
        get() = context.settingsDataStore.data.map { prefs ->
            prefs[BLOCK_ONLY_MOBILE_KEY] ?: false
        }

    // ⭐ Grace Period
    val gracePeriodEnabled: Flow<Boolean>
        get() = context.settingsDataStore.data.map { prefs ->
            prefs[GRACE_PERIOD_ENABLED_KEY] ?: false
        }

    val gracePeriodSeconds: Flow<Int>
        get() = context.settingsDataStore.data.map { prefs ->
            prefs[GRACE_PERIOD_SECONDS_KEY] ?: 30
        }

    // ⭐ Performance Intervals
    val activeMonitorIntervalSeconds: Flow<Int>
        get() = context.settingsDataStore.data.map { prefs ->
            prefs[ACTIVE_MONITOR_INTERVAL_KEY] ?: 30
        }

    val backgroundMonitorIntervalSeconds: Flow<Int>
        get() = context.settingsDataStore.data.map { prefs ->
            prefs[BACKGROUND_MONITOR_INTERVAL_KEY] ?: 30
        }

    // ⭐ Smart Mode Flow
    val smartModeEnabled: Flow<Boolean>
        get() = context.settingsDataStore.data.map { prefs ->
            prefs[SMART_MODE_ENABLED_KEY] ?: false
        }

    // ============================================
    // Writes
    // ============================================

    suspend fun saveDataLimit(limitGB: Double) {
        context.settingsDataStore.edit { prefs ->
            prefs[DATA_LIMIT_GB_KEY] = limitGB
        }
    }

    suspend fun saveAlertThreshold(percent: Double) {
        context.settingsDataStore.edit { prefs ->
            prefs[ALERT_THRESHOLD_KEY] = percent
        }
    }

    suspend fun saveAutoBlock(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[AUTO_BLOCK_KEY] = enabled
        }
    }

    suspend fun saveDataShieldEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[DATA_SHIELD_ENABLED_KEY] = enabled
        }
    }

    suspend fun saveMobileDataWarningEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[MOBILE_DATA_WARNING_ENABLED_KEY] = enabled
        }
    }

    suspend fun saveLimitPeriod(period: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[LIMIT_PERIOD_KEY] = period
            prefs[CYCLE_CHOSEN_KEY] = true
        }
    }

    suspend fun saveBillingCycleStartDay(day: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[BILLING_CYCLE_START_DAY_KEY] = day.coerceIn(1, 31)
            prefs[CYCLE_CHOSEN_KEY] = true
        }
    }

    suspend fun saveBlockMode(mode: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[BLOCK_MODE_KEY] = mode
        }
    }

    suspend fun saveBlockOnlyOnMobileData(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[BLOCK_ONLY_MOBILE_KEY] = enabled
        }
    }

    suspend fun saveGracePeriodEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[GRACE_PERIOD_ENABLED_KEY] = enabled
        }
    }

    suspend fun saveGracePeriodSeconds(seconds: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[GRACE_PERIOD_SECONDS_KEY] = seconds
        }
    }

    suspend fun saveActiveMonitorInterval(seconds: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[ACTIVE_MONITOR_INTERVAL_KEY] = seconds
        }
    }

    suspend fun saveBackgroundMonitorInterval(seconds: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[BACKGROUND_MONITOR_INTERVAL_KEY] = seconds
        }
    }

    suspend fun saveSmartModeEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[SMART_MODE_ENABLED_KEY] = enabled
        }
    }
}
