package com.example.usageguard.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore by preferencesDataStore(name = "settings")

class PreferenceManager(private val context: Context) {

    companion object {
        val ONBOARDING_KEY = booleanPreferencesKey("onboarding_completed")
        val PERMISSION_KEY = booleanPreferencesKey("permission_completed")
    }

    val isOnboardingCompleted: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            // ⚡ المهم: لو حصل error، ارجع preferences فاضية بدل ما تعلق
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            preferences[ONBOARDING_KEY] ?: false
        }

    val isPermissionCompleted: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            preferences[PERMISSION_KEY] ?: false
        }

    suspend fun saveOnboardingCompleted(completed: Boolean = true) {
        context.dataStore.edit { preferences ->
            preferences[ONBOARDING_KEY] = completed
        }
    }

    suspend fun savePermissionCompleted(completed: Boolean = true) {
        context.dataStore.edit { preferences ->
            preferences[PERMISSION_KEY] = completed
        }
    }

    /** إعادة تشغيل شاشات الترحيب والصلاحيات من الأول */
    suspend fun resetIntro() {
        context.dataStore.edit { preferences ->
            preferences[ONBOARDING_KEY] = false
            preferences[PERMISSION_KEY] = false
        }
    }
}