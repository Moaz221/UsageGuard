package com.example.usageguard.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.settingsDataStore: DataStore<Preferences>
        by preferencesDataStore(name = "user_settings")

class SettingsDataStore(private val context: Context) {

    companion object {
        val DATA_LIMIT_GB_KEY = doublePreferencesKey("data_limit_gb")
        val ALERT_THRESHOLD_KEY = doublePreferencesKey("alert_threshold_percent")
        val AUTO_BLOCK_KEY = booleanPreferencesKey("auto_block_enabled")
    }

    // ⭐ الليميت (default: 2.0 GB)
    val dataLimitGB: Flow<Double>
        get() = context.settingsDataStore.data.map { prefs ->
            prefs[DATA_LIMIT_GB_KEY] ?: 2.0
        }

    // ⭐ نسبة التنبيه (default: 80%)
    val alertThreshold: Flow<Double>
        get() = context.settingsDataStore.data.map { prefs ->
            prefs[ALERT_THRESHOLD_KEY] ?: 0.8
        }

    // ⭐ AutoBlock (default: false)
    val autoBlockEnabled: Flow<Boolean>
        get() = context.settingsDataStore.data.map { prefs ->
            prefs[AUTO_BLOCK_KEY] ?: false
        }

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
}