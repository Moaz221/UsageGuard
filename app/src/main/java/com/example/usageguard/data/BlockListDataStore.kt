package com.example.usageguard.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.blockListDataStore: DataStore<Preferences> by preferencesDataStore(name = "block_list")

class BlockListDataStore(private val context: Context) {

    companion object {
        val BLOCKED_PACKAGES_KEY = stringSetPreferencesKey("blocked_packages")
    }

    // ⭐ جلب القائمة المحظورة
    val blockedPackages: Flow<Set<String>>
        get() = context.blockListDataStore.data.map { preferences ->
            preferences[BLOCKED_PACKAGES_KEY] ?: emptySet()
        }

    // ⭐ إضافة تطبيق للقائمة
    suspend fun addToBlockList(packageName: String) {
        context.blockListDataStore.edit { preferences ->
            val current = preferences[BLOCKED_PACKAGES_KEY] ?: emptySet()
            preferences[BLOCKED_PACKAGES_KEY] = current + packageName
        }
    }

    // ⭐ إزالة تطبيق من القائمة
    suspend fun removeFromBlockList(packageName: String) {
        context.blockListDataStore.edit { preferences ->
            val current = preferences[BLOCKED_PACKAGES_KEY] ?: emptySet()
            preferences[BLOCKED_PACKAGES_KEY] = current - packageName
        }
    }

    // ⭐ تبديل الحالة (Toggle)
    suspend fun toggleBlockList(packageName: String, shouldBlock: Boolean) {
        if (shouldBlock) {
            addToBlockList(packageName)
        } else {
            removeFromBlockList(packageName)
        }
    }
}