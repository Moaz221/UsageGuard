package com.example.usageguard.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.usageguard.data.model.ScheduleRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

val Context.schedulesDataStore: DataStore<Preferences>
    by preferencesDataStore(name = "schedules")

class SchedulesDataStore(private val context: Context) {

    companion object {
        val SCHEDULES_KEY = stringPreferencesKey("schedule_rules_json")
    }

    private val json = Json { ignoreUnknownKeys = true }

    val schedules: Flow<List<ScheduleRule>>
        get() = context.schedulesDataStore.data.map { prefs ->
            val raw = prefs[SCHEDULES_KEY] ?: "[]"
            try {
                json.decodeFromString<List<ScheduleRule>>(raw)
            } catch (e: Exception) {
                emptyList()
            }
        }

    suspend fun saveAll(rules: List<ScheduleRule>) {
        context.schedulesDataStore.edit { prefs ->
            prefs[SCHEDULES_KEY] = json.encodeToString(rules)
        }
    }

    suspend fun addRule(rule: ScheduleRule) {
        val current = currentRules()
        saveAll(current + rule)
    }

    suspend fun updateRule(rule: ScheduleRule) {
        val current = currentRules()
        saveAll(current.map { if (it.id == rule.id) rule else it })
    }

    suspend fun deleteRule(id: String) {
        val current = currentRules()
        saveAll(current.filter { it.id != id })
    }

    suspend fun toggleRule(id: String, enabled: Boolean) {
        val current = currentRules()
        saveAll(current.map {
            if (it.id == id) it.copy(isEnabled = enabled) else it
        })
    }

    private suspend fun currentRules(): List<ScheduleRule> {
        return schedules.first()
    }
}
