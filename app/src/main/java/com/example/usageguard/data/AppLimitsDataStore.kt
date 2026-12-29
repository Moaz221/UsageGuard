package com.example.usageguard.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.appLimitsDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_limits")

class AppLimitsDataStore(private val context: Context) {

    companion object {
        // limit_{packageName}
        private fun getLimitKey(packageName: String) =
            doublePreferencesKey("limit_$packageName")

        // enabled_{packageName}
        private fun getEnabledKey(packageName: String) =
            booleanPreferencesKey("enabled_$packageName")

        val ALL_LIMITS_KEY = stringSetPreferencesKey("all_package_names")
    }

    // ⭐ كل الليميتات
    val allAppLimits: Flow<Map<String, Double>>
        get() = context.appLimitsDataStore.data.map { prefs ->
            val packageNames = prefs[ALL_LIMITS_KEY] ?: emptySet()

            packageNames.associateWith { packageName ->
                prefs[getLimitKey(packageName)] ?: 0.0
            }
        }

    data class AppLimitState(val limitGB: Double, val enabled: Boolean)

    /** كل الليميتات + حالة التفعيل في قراءة واحدة (بدل قراءتين لكل تطبيق) */
    val allLimitsWithState: Flow<Map<String, AppLimitState>>
        get() = context.appLimitsDataStore.data.map { prefs ->
            val packageNames = prefs[ALL_LIMITS_KEY] ?: emptySet()
            packageNames.associateWith { packageName ->
                AppLimitState(
                    limitGB = prefs[getLimitKey(packageName)] ?: 0.0,
                    enabled = prefs[getEnabledKey(packageName)] ?: false
                )
            }
        }

    // ⭐ ليميت تطبيق واحد
    fun getAppLimit(packageName: String): Flow<Double?> {
        return context.appLimitsDataStore.data.map { prefs ->
            prefs[getLimitKey(packageName)]
        }
    }

    // ⭐ هل الليميت مفعّل؟
    fun isPerAppLimitEnabled(packageName: String): Flow<Boolean> {
        return context.appLimitsDataStore.data.map { prefs ->
            prefs[getEnabledKey(packageName)] ?: false
        }
    }

    // ⭐ حفظ ليميت لتطبيق + تفعيله
    suspend fun saveAppLimit(packageName: String, limitGB: Double) {
        context.appLimitsDataStore.edit { prefs ->
            val allPackages = (prefs[ALL_LIMITS_KEY] ?: emptySet()).toMutableSet()
            allPackages.add(packageName)
            prefs[ALL_LIMITS_KEY] = allPackages

            prefs[getLimitKey(packageName)] = limitGB
            prefs[getEnabledKey(packageName)] = true
        }
    }

    // ⭐ إزالة الليميت نهائيًا
    suspend fun removeAppLimit(packageName: String) {
        context.appLimitsDataStore.edit { prefs ->
            val allPackages = (prefs[ALL_LIMITS_KEY] ?: emptySet()).toMutableSet()
            allPackages.remove(packageName)
            prefs[ALL_LIMITS_KEY] = allPackages

            prefs.remove(getLimitKey(packageName))
            prefs.remove(getEnabledKey(packageName))
        }
    }

    //  تفعيل / تعطيل الليميت بدون حذف الرقم
    suspend fun toggleAppLimitStatus(packageName: String, enabled: Boolean) {
        context.appLimitsDataStore.edit { prefs ->
            prefs[getEnabledKey(packageName)] = enabled
        }
    }
}