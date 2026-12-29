package com.example.usageguard.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.blockHistoryDataStore by preferencesDataStore(name = "block_history")

enum class BlockReason { MANUAL, LIMIT, SCHEDULE }

data class BlockEvent(
    val timestamp: Long,
    val packageName: String,
    val reason: BlockReason
)

class BlockHistoryDataStore(private val context: Context) {

    companion object {
        val HISTORY_KEY = stringSetPreferencesKey("block_events")
        private const val SEPARATOR = "|"
        private const val MAX_ENTRIES = 200
    }

    /** كل الأحداث من الأحدث للأقدم */
    val events: Flow<List<BlockEvent>>
        get() = context.blockHistoryDataStore.data.map { prefs ->
            (prefs[HISTORY_KEY] ?: emptySet())
                .mapNotNull { encoded -> decode(encoded) }
                .sortedByDescending { it.timestamp }
        }

    suspend fun record(packageName: String, reason: BlockReason) {
        context.blockHistoryDataStore.edit { prefs ->
            val current = prefs[HISTORY_KEY] ?: emptySet()
            val updated = current + encode(BlockEvent(System.currentTimeMillis(), packageName, reason))

            // منسيبش السجل يكبر بلا حدود
            val trimmed = updated
                .mapNotNull { decode(it) }
                .sortedByDescending { it.timestamp }
                .take(MAX_ENTRIES)
                .map { encode(it) }
                .toSet()

            prefs[HISTORY_KEY] = trimmed
        }
    }

    suspend fun clear() {
        context.blockHistoryDataStore.edit { prefs -> prefs.remove(HISTORY_KEY) }
    }

    private fun encode(event: BlockEvent): String =
        "${event.timestamp}$SEPARATOR${event.packageName}$SEPARATOR${event.reason.name}"

    private fun decode(raw: String): BlockEvent? {
        val parts = raw.split(SEPARATOR)
        if (parts.size != 3) return null
        val timestamp = parts[0].toLongOrNull() ?: return null
        val reason = runCatching { BlockReason.valueOf(parts[2]) }.getOrNull() ?: BlockReason.MANUAL
        return BlockEvent(timestamp, parts[1], reason)
    }
}
