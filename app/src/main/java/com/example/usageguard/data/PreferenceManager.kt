package com.example.usageguard.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

class PreferenceManager(private val context: Context) {

    companion object {
        val ONBOARDING_KEY = booleanPreferencesKey("onboarding_completed")
        val PERMISSION_KEY = booleanPreferencesKey("permission_completed")
    }

    // ⭐ إرجاع false إذا كانت القيمة null (أول مرة تشغيل)
    val isOnboardingCompleted: Flow<Boolean>
        get() = context.dataStore.data.map { preferences ->
            preferences[ONBOARDING_KEY] ?: false
        }

    val isPermissionCompleted: Flow<Boolean>
        get() = context.dataStore.data.map { preferences ->
            preferences[PERMISSION_KEY] ?: false
        }

    suspend fun saveOnboardingCompleted() {
        context.dataStore.edit { preferences ->
            preferences[ONBOARDING_KEY] = true
        }
    }

    suspend fun savePermissionCompleted() {
        context.dataStore.edit { preferences ->
            preferences[PERMISSION_KEY] = true
        }
    }
}