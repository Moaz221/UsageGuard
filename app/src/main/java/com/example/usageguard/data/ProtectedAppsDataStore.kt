package com.example.usageguard.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.protectedAppsDataStore: DataStore<Preferences> 
    by preferencesDataStore(name = "protected_apps")

class ProtectedAppsDataStore(private val context: Context) {

    companion object {
        val PROTECTED_PACKAGES_KEY = stringSetPreferencesKey("protected_packages")
    }

    /**
     * ⭐ التطبيقات المحمية - VPN مش بيأثر عليها أبداً
     */
    val protectedPackages: Flow<Set<String>>
        get() = context.protectedAppsDataStore.data.map { preferences ->
            preferences[PROTECTED_PACKAGES_KEY] ?: emptySet()
        }

    /**
     * إضافة تطبيق للقائمة المحمية
     */
    suspend fun addToProtectedList(packageName: String) {
        context.protectedAppsDataStore.edit { preferences ->
            val current = preferences[PROTECTED_PACKAGES_KEY] ?: emptySet()
            preferences[PROTECTED_PACKAGES_KEY] = current + packageName
        }
    }

    /**
     * إزالة تطبيق من القائمة المحمية
     */
    suspend fun removeFromProtectedList(packageName: String) {
        context.protectedAppsDataStore.edit { preferences ->
            val current = preferences[PROTECTED_PACKAGES_KEY] ?: emptySet()
            preferences[PROTECTED_PACKAGES_KEY] = current - packageName
        }
    }

    /**
     * Toggle - إضافة أو إزالة
     */
    suspend fun toggleProtection(packageName: String, shouldProtect: Boolean) {
        if (shouldProtect) {
            addToProtectedList(packageName)
        } else {
            removeFromProtectedList(packageName)
        }
    }

    /**
     * مسح كل القائمة
     */
    suspend fun clearAll() {
        context.protectedAppsDataStore.edit { preferences ->
            preferences[PROTECTED_PACKAGES_KEY] = emptySet()
        }
    }
}
