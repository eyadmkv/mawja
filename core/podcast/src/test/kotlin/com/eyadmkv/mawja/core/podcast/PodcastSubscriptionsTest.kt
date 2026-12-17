package com.eyadmkv.mawja.core.podcast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PodcastSubscriptionsTest {

    private val finjan = PodcastShow(
        id = "985515827",
        title = "فنجان مع عبدالرحمن أبومالح",
        author = "ثمانية",
        imageUrl = "https://example.test/finjan.jpg",
        feedUrl = "https://example.test/finjan.rss",
    )

    private val daheeh = PodcastShow(
        id = "1847596356",
        title = "الدحيح",
        author = "Global Digital Media",
        feedUrl = "https://example.test/daheeh.rss",
    )

    @Test
    fun `subscribing adds in the order the user tapped`() {
        val subscriptions = PodcastSubscriptions(InMemorySubscriptionStore()) { 1_000L }
        assertTrue(subscriptions.toggle(finjan))
        assertTrue(subscriptions.toggle(daheeh))
        assertEquals(listOf("985515827", "1847596356"), subscriptions.all().map { it.id })
        assertEquals(1_000L, subscriptions.all().first().subscribedAtEpochMs)
    }

    @Test
    fun `toggling twice removes it again`() {
        val subscriptions = PodcastSubscriptions(InMemorySubscriptionStore()) { 1L }
        assertTrue(subscriptions.toggle(finjan))
        assertFalse(subscriptions.toggle(finjan))
        assertTrue(subscriptions.all().isEmpty())
        assertFalse(subscriptions.isSubscribed("985515827"))
    }

    @Test
    fun `subscribing twice does not duplicate the show`() {
        val subscriptions = PodcastSubscriptions(InMemorySubscriptionStore()) { 1L }
        subscriptions.subscribe(finjan)
        subscriptions.subscribe(finjan)
        assertEquals(1, subscriptions.all().size)
    }

    @Test
    fun `unsubscribing something that is not there is not an error`() {
        val subscriptions = PodcastSubscriptions(InMemorySubscriptionStore()) { 1L }
        assertTrue(subscriptions.unsubscribe("nope").isEmpty())
    }

    @Test
    fun `a refresh updates the stored copy without reordering the list`() {
        val subscriptions = PodcastSubscriptions(InMemorySubscriptionStore()) { 1L }
        subscriptions.subscribe(finjan)
        subscriptions.subscribe(daheeh)
        subscriptions.refresh(finjan.copy(title = "فنجان", imageUrl = "https://example.test/new.jpg"))
        assertEquals(listOf("985515827", "1847596356"), subscriptions.all().map { it.id })
        assertEquals("فنجان", subscriptions.all().first().title)
        assertEquals(1L, subscriptions.all().first().subscribedAtEpochMs)
    }

    @Test
    fun `the stored form round trips`() {
        val shows = listOf(
            SubscribedShow("1", "فنجان", "ثمانية", "https://example.test/a.jpg", "https://example.test/a.rss", 5L),
            SubscribedShow("2", "الدحيح", null, null, null, 6L),
        )
        assertEquals(shows, SubscriptionCodec.decode(SubscriptionCodec.encode(shows)))
    }

    @Test
    fun `a corrupt or empty value reads as no subscriptions`() {
        assertTrue(SubscriptionCodec.decode(null).isEmpty())
        assertTrue(SubscriptionCodec.decode("").isEmpty())
        assertTrue(SubscriptionCodec.decode("not json").isEmpty())
        assertTrue(SubscriptionCodec.decode("null").isEmpty())
    }

    @Test
    fun `an old stored entry without the newer fields still loads`() {
        val legacy = """[{"id":"9","title":"قديم"}]"""
        val shows = SubscriptionCodec.decode(legacy)
        assertEquals(1, shows.size)
        assertEquals("قديم", shows.single().title)
        assertEquals(0L, shows.single().subscribedAtEpochMs)
    }
}
