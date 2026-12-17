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

/** The day the user was last asked about an update, so a declined prompt stays quiet until tomorrow. */
class UpdatePromptStore(private val context: Context) {

    val lastPromptedOn: Flow<String?> = context.updateDataStore.data.map { it[PROMPTED_KEY] }

    suspend fun setLastPromptedOn(day: String) {
        context.updateDataStore.edit { it[PROMPTED_KEY] = day }
    }

    private companion object {
        val PROMPTED_KEY = stringPreferencesKey("last_prompted_on")
    }
}
