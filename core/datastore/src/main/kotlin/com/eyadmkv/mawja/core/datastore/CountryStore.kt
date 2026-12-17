package com.eyadmkv.mawja.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.eyadmkv.mawja.core.model.Countries
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.countryDataStore: DataStore<Preferences> by preferencesDataStore("mawja_settings")

/**
 * The market the user picked. Egypt on first run, and whatever they choose afterwards, so the list
 * is never whatever the phone's locale happens to be.
 */
class CountryStore(private val context: Context) {

    val countryCode: Flow<String> = context.countryDataStore.data.map { preferences ->
        preferences[COUNTRY_KEY]?.takeIf { Countries.byCode(it) != null } ?: Countries.default.code
    }

    suspend fun setCountry(code: String) {
        if (Countries.byCode(code) == null) return
        context.countryDataStore.edit { it[COUNTRY_KEY] = code }
    }

    private companion object {
        val COUNTRY_KEY = stringPreferencesKey("country_code")
    }
}
