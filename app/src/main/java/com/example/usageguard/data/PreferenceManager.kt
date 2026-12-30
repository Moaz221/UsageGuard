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

    // ⭐ نسخة SharedPreferences متزامنة: الفلاج مايضيعش لو الداتا ستور اتأخر/اتعطل
    private val introPrefs = context.getSharedPreferences("intro_flags", Context.MODE_PRIVATE)

    fun isOnboardingCompletedNow(): Boolean =
        introPrefs.getBoolean(ONBOARDING_KEY.name, false)

    fun isPermissionCompletedNow(): Boolean =
        introPrefs.getBoolean(PERMISSION_KEY.name, false)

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
            // الـSharedPreferences أولًا (كتابة متزامنة)، وبعدها الداتا ستور
            introPrefs.getBoolean(ONBOARDING_KEY.name, false) || (preferences[ONBOARDING_KEY] ?: false)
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
            introPrefs.getBoolean(PERMISSION_KEY.name, false) || (preferences[PERMISSION_KEY] ?: false)
        }

    suspend fun saveOnboardingCompleted(completed: Boolean = true) {
        // كتابة متزامنة أولًا: مضمونة حتى لو العملية اتقتلت بعدها
        introPrefs.edit().putBoolean(ONBOARDING_KEY.name, completed).commit()
        context.dataStore.edit { preferences ->
            preferences[ONBOARDING_KEY] = completed
        }
    }

    suspend fun savePermissionCompleted(completed: Boolean = true) {
        introPrefs.edit().putBoolean(PERMISSION_KEY.name, completed).commit()
        context.dataStore.edit { preferences ->
            preferences[PERMISSION_KEY] = completed
        }
    }

    /** إعادة تشغيل شاشات الترحيب والصلاحيات من الأول */
    suspend fun resetIntro() {
        introPrefs.edit()
            .putBoolean(ONBOARDING_KEY.name, false)
            .putBoolean(PERMISSION_KEY.name, false)
            .commit()
        context.dataStore.edit { preferences ->
            preferences[ONBOARDING_KEY] = false
            preferences[PERMISSION_KEY] = false
        }
    }
}