package com.danmotive.qrscanner.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.historyDataStore by preferencesDataStore(
    name = "history"
)

data class HistoryEntry(
    val value: String,
    val timestamp: Long
)

internal fun updatedHistory(
    existing: List<HistoryEntry>,
    entry: HistoryEntry,
    limit: Int
): List<HistoryEntry> =
    (listOf(entry) + existing.filterNot { it.value == entry.value }).take(limit)

class HistoryRepository(context: Context) {

    private val dataStore = context.applicationContext.historyDataStore

    val scans: Flow<List<HistoryEntry>> =
        dataStore.data.map { decode(it[SCANS]) }

    val generated: Flow<List<HistoryEntry>> =
        dataStore.data.map { decode(it[GENERATED]) }

    suspend fun addScan(value: String) {
        add(SCANS, HistoryEntry(value = value, timestamp = System.currentTimeMillis()))
    }

    suspend fun addGenerated(value: String) {
        add(GENERATED, HistoryEntry(value = value, timestamp = System.currentTimeMillis()))
    }

    private suspend fun add(key: Preferences.Key<String>, entry: HistoryEntry) {
        dataStore.edit { preferences ->
            preferences[key] = encode(
                updatedHistory(decode(preferences[key]), entry, HISTORY_LIMIT)
            )
        }
    }

    private fun encode(entries: List<HistoryEntry>): String =
        JSONArray().apply {
            entries.forEach { entry ->
                put(
                    JSONObject()
                        .put(KEY_VALUE, entry.value)
                        .put(KEY_TIMESTAMP, entry.timestamp)
                )
            }
        }.toString()

    private fun decode(raw: String?): List<HistoryEntry> {
        if (raw.isNullOrEmpty()) return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    add(
                        HistoryEntry(
                            value = item.getString(KEY_VALUE),
                            timestamp = item.getLong(KEY_TIMESTAMP)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private companion object {
        const val HISTORY_LIMIT = 50
        const val KEY_VALUE = "value"
        const val KEY_TIMESTAMP = "timestamp"
        val SCANS = stringPreferencesKey("scans")
        val GENERATED = stringPreferencesKey("generated")
    }
}
