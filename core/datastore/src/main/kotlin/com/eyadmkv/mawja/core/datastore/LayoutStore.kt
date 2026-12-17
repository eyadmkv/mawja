package com.eyadmkv.mawja.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.eyadmkv.mawja.core.model.LayoutMode
import kotlinx.coroutines.flow.Flow
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.layoutDataStore: DataStore<Preferences> by preferencesDataStore("mawja_layout")

/**
 * Whether the lists are shown as rows or as a grid. Remembered across restarts: the choice is a
 * preference, not a per-screen state.
 */
class LayoutStore(private val context: Context) {

    val layoutMode: Flow<LayoutMode> = context.layoutDataStore.data.map { preferences ->
        when (preferences[LAYOUT_KEY]) {
            LayoutMode.Grid.name -> LayoutMode.Grid
            else -> LayoutMode.List
        }
    }

    suspend fun setLayoutMode(mode: LayoutMode) {
        context.layoutDataStore.edit { it[LAYOUT_KEY] = mode.name }
    }

    private companion object {
        val LAYOUT_KEY = stringPreferencesKey("layout_mode")
    }
}
