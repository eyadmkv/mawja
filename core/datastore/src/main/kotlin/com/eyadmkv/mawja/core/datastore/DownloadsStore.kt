package com.eyadmkv.mawja.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.downloadsDataStore: DataStore<Preferences> by preferencesDataStore("mawja_downloads")

/**
 * Whether episodes may be downloaded over mobile data.
 *
 * Off by default, because he pays for his data: a download that starts on its own is the one thing
 * a download list must never do. This is a different question from whether to stream, which the app
 * does not gate at all, and the two are kept apart on purpose.
 */
class DownloadsStore(private val context: Context) {

    val overMobileData: Flow<Boolean> = context.downloadsDataStore.data.map { preferences ->
        preferences[OVER_MOBILE_DATA] ?: false
    }

    suspend fun setOverMobileData(allowed: Boolean) {
        context.downloadsDataStore.edit { it[OVER_MOBILE_DATA] = allowed }
    }

    private companion object {
        val OVER_MOBILE_DATA = booleanPreferencesKey("downloads_over_mobile_data")
    }
}
