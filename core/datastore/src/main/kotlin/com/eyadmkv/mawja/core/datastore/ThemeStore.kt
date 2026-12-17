package com.eyadmkv.mawja.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.eyadmkv.mawja.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore("mawja_theme")

/**
 * The chosen colour scheme, remembered across restarts. System by default, because a phone that is
 * set to dark should not open a white app.
 */
class ThemeStore(private val context: Context) {

    val themeMode: Flow<ThemeMode> = context.themeDataStore.data.map { preferences ->
        runCatching { ThemeMode.valueOf(preferences[THEME_KEY] ?: ThemeMode.System.name) }
            .getOrDefault(ThemeMode.System)
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.themeDataStore.edit { it[THEME_KEY] = mode.name }
    }

    private companion object {
        val THEME_KEY = stringPreferencesKey("theme_mode")
    }
}
