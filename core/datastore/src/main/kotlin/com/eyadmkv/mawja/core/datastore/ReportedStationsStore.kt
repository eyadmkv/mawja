package com.eyadmkv.mawja.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.reportedDataStore: DataStore<Preferences> by preferencesDataStore("mawja_reported")

/**
 * The stations the listener has told us are dead.
 *
 * Kept here rather than in Room because it is one small set that never needs a query: the app asks
 * "is this one reported" while drawing a row, and nothing joins it. Radio Browser has no endpoint
 * for a broken report, so this is the user's own list, not a claim sent to the directory.
 */
class ReportedStationsStore(private val context: Context) {

    val reported: Flow<Set<String>> = context.reportedDataStore.data.map { it[REPORTED_KEY].orEmpty() }

    suspend fun report(stationId: String) {
        context.reportedDataStore.edit { it[REPORTED_KEY] = it[REPORTED_KEY].orEmpty() + stationId }
    }

    suspend fun withdraw(stationId: String) {
        context.reportedDataStore.edit { it[REPORTED_KEY] = it[REPORTED_KEY].orEmpty() - stationId }
    }

    suspend fun clear() {
        context.reportedDataStore.edit { it.remove(REPORTED_KEY) }
    }

    private companion object {
        val REPORTED_KEY = stringSetPreferencesKey("reported_stations")
    }
}
