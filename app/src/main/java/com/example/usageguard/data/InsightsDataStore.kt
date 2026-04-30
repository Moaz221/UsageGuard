package com.example.usageguard.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.usageguard.data.model.SmartInsight
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

val Context.insightsDataStore: DataStore<Preferences>
    by preferencesDataStore(name = "insights")

class InsightsDataStore(private val context: Context) {

    companion object {
        val INSIGHTS_KEY = stringPreferencesKey("insights_json")
        val DISMISSED_IDS_KEY = stringSetPreferencesKey("dismissed_ids")
        val READ_IDS_KEY = stringSetPreferencesKey("read_ids")
    }

    private val json = Json { ignoreUnknownKeys = true }

    val insights: Flow<List<SmartInsight>>
        get() = context.insightsDataStore.data.map { prefs ->
            val raw = prefs[INSIGHTS_KEY] ?: "[]"
            try {
                json.decodeFromString<List<SmartInsight>>(raw)
            } catch (e: Exception) {
                emptyList()
            }
        }

    val dismissedIds: Flow<Set<String>>
        get() = context.insightsDataStore.data.map {
            it[DISMISSED_IDS_KEY] ?: emptySet()
        }

    val readIds: Flow<Set<String>>
        get() = context.insightsDataStore.data.map {
            it[READ_IDS_KEY] ?: emptySet()
        }

    suspend fun saveInsights(insights: List<SmartInsight>) {
        context.insightsDataStore.edit { prefs ->
            prefs[INSIGHTS_KEY] = json.encodeToString(insights)
        }
    }

    suspend fun dismissInsight(id: String) {
        context.insightsDataStore.edit { prefs ->
            val current = prefs[DISMISSED_IDS_KEY] ?: emptySet()
            prefs[DISMISSED_IDS_KEY] = current + id
        }
    }

    suspend fun markAsRead(id: String) {
        context.insightsDataStore.edit { prefs ->
            val current = prefs[READ_IDS_KEY] ?: emptySet()
            prefs[READ_IDS_KEY] = current + id
        }
    }

    suspend fun clearAllDismissed() {
        context.insightsDataStore.edit { prefs ->
            prefs[DISMISSED_IDS_KEY] = emptySet()
        }
    }
}
