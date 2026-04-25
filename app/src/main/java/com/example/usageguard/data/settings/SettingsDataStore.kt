package com.example.usageguard.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_settings")

class SettingsDataStore(private val context: Context) {

    companion object {
        val DATA_LIMIT_KEY = doublePreferencesKey("data_limit_gb")
        val ALERT_THRESHOLD_KEY = doublePreferencesKey("alert_threshold_percent") // 0.8 = 80%
    }

    // ⭐ جلب الحد الأقصى (Default: 2.0 GB)
    val dataLimit: Flow<Double>
        get() = context.settingsDataStore.data.map { preferences ->
            preferences[DATA_LIMIT_KEY] ?: 2.0
        }

    // ⭐ جلب نسبة التنبيه (Default: 80%)
    val alertThreshold: Flow<Double>
        get() = context.settingsDataStore.data.map { preferences ->
            preferences[ALERT_THRESHOLD_KEY] ?: 0.8
        }

    // ⭐ حفظ الحد الأقصى
    suspend fun saveDataLimit(limitGB: Double) {
        context.settingsDataStore.edit { preferences ->
            preferences[DATA_LIMIT_KEY] = limitGB
        }
    }

    // ⭐ حفظ نسبة التنبيه
    suspend fun saveAlertThreshold(percent: Double) {
        context.settingsDataStore.edit { preferences ->
            preferences[ALERT_THRESHOLD_KEY] = percent
        }
    }
}
