package com.eyadmkv.mawja.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.eyadmkv.mawja.core.podcast.SubscribedShow
import com.eyadmkv.mawja.core.podcast.SubscriptionStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json

private val Context.podcastDataStore: DataStore<Preferences> by preferencesDataStore("mawja_podcasts")

/**
 * The subscriptions, kept on the phone as one JSON list.
 *
 * [SubscriptionStore] is a blocking interface on purpose: the podcast module has no coroutines
 * dependency and its tests are plain functions. The repository already runs these calls on its own
 * dispatcher, so the DataStore read is bridged here rather than spread through the app.
 *
 * A list that will not parse is treated as no subscriptions rather than as a crash: a bad write
 * must not cost the user the app.
 */
class SubscriptionsStore(context: Context) : SubscriptionStore {

    private val context = context.applicationContext
    private val json = Json { ignoreUnknownKeys = true }

    override fun load(): List<SubscribedShow> = runBlocking {
        val stored = context.podcastDataStore.data.first()[SUBSCRIPTIONS_KEY] ?: return@runBlocking null
        runCatching { json.decodeFromString<List<SubscribedShow>>(stored) }.getOrNull()
    } ?: emptyList()

    override fun save(shows: List<SubscribedShow>) {
        runBlocking {
            context.podcastDataStore.edit { it[SUBSCRIPTIONS_KEY] = json.encodeToString(shows) }
        }
    }

    private companion object {
        val SUBSCRIPTIONS_KEY = stringPreferencesKey("subscriptions")
    }
}
