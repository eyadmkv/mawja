package com.eyadmkv.mawja.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.updateDataStore: DataStore<Preferences> by preferencesDataStore("mawja_update")

/**
 * The two days the updater remembers.
 *
 * [lastPromptedOn] keeps a declined prompt quiet until tomorrow. [lastCheckedOn] is the newer of the
 * two and the more important one: GitHub answers an unauthenticated caller sixty times an hour per
 * address, and a carrier's address is shared by everyone behind it, so asking on every cold start
 * would eventually be told there is nothing to download. One check a day is what the app does.
 */
class UpdatePromptStore(private val context: Context) {

    val lastPromptedOn: Flow<String?> = context.updateDataStore.data.map { it[PROMPTED_KEY] }

    val lastCheckedOn: Flow<String?> = context.updateDataStore.data.map { it[CHECKED_KEY] }

    suspend fun setLastPromptedOn(day: String) {
        context.updateDataStore.edit { it[PROMPTED_KEY] = day }
    }

    suspend fun setLastCheckedOn(day: String) {
        context.updateDataStore.edit { it[CHECKED_KEY] = day }
    }

    private companion object {
        val PROMPTED_KEY = stringPreferencesKey("last_prompted_on")
        val CHECKED_KEY = stringPreferencesKey("last_checked_on")
    }
}
