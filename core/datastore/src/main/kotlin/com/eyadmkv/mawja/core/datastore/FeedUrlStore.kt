package com.eyadmkv.mawja.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.eyadmkv.mawja.core.podcast.FeedUrlCache
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json

private val Context.feedUrlDataStore: DataStore<Preferences> by preferencesDataStore("mawja_feed_urls")

/**
 * Feed addresses resolved from Apple's lookup, kept on the phone as one JSON map of show id to URL.
 *
 * Without this, every process start costs a lookup for every chart show opened. A map that will not
 * parse is treated as empty: the worst case is one extra lookup, never a crash.
 */
class FeedUrlStore(context: Context) : FeedUrlCache {

    private val context = context.applicationContext
    private val json = Json { ignoreUnknownKeys = true }

    override fun get(showId: String): String? = read()[showId]

    override fun put(showId: String, feedUrl: String) {
        val next = read() + (showId to feedUrl)
        runBlocking {
            context.feedUrlDataStore.edit { it[URLS_KEY] = json.encodeToString(next) }
        }
    }

    private fun read(): Map<String, String> = runBlocking {
        val stored = context.feedUrlDataStore.data.first()[URLS_KEY] ?: return@runBlocking null
        runCatching { json.decodeFromString<Map<String, String>>(stored) }.getOrNull()
    } ?: emptyMap()

    private companion object {
        val URLS_KEY = stringPreferencesKey("feed_urls")
    }
}
