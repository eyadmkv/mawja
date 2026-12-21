package com.eyadmkv.mawja.core.playback

import com.eyadmkv.mawja.core.model.Station
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The tree the car browses, built from data so it can be proved without a head unit.
 *
 * What a car needs from a media app is small and unforgiving: a root, categories that always exist,
 * and items that can be opened. These are the assertions for exactly that.
 */
class CarBrowseTreeTest {

    private fun station(id: String, name: String, city: String? = null) = Station(
        id = id,
        name = name,
        streamUrl = "https://example.test/$id",
        city = city,
        countryCode = "EG",
    )

    private val stations = listOf(
        station("s1", "نجوم إف إم", "القاهرة"),
        station("s2", "الدحيح"),
    )
    private val favorites = listOf(station("s2", "الدحيح"))

    private val titles = CarTitles(root = "موجة", stations = "المحطات", favorites = "المفضلة")

    @Test
    fun `the root is browsable and carries the two categories`() {
        val tree = CarBrowseTree.build(stations, favorites, titles)

        assertEquals(CarBrowseTree.ROOT_ID, tree.id)
        assertTrue("the root must be browsable or the car cannot open it", tree.browsable)
        assertFalse("the root is not a thing to play", tree.playable)
        assertEquals(
            listOf(CarBrowseTree.STATIONS_ID, CarBrowseTree.FAVORITES_ID),
            tree.children.map { it.id },
        )
    }

    @Test
    fun `stations are playable items with their own identity`() {
        val tree = CarBrowseTree.build(stations, favorites, titles)
        val children = CarBrowseTree.childrenOf(tree, CarBrowseTree.STATIONS_ID)

        assertEquals(listOf("s1", "s2"), children.map { it.id })
        assertEquals(listOf("نجوم إف إم", "الدحيح"), children.map { it.title })
        assertTrue("a station must be playable from the car", children.all { it.playable })
        assertFalse("a station is not a category", children.first().browsable)
        assertEquals("القاهرة", children.first().subtitle)
    }

    @Test
    fun `favourites are their own category and can be empty without disappearing`() {
        val withFavorites = CarBrowseTree.build(stations, favorites, titles)
        assertEquals(
            listOf("s2"),
            CarBrowseTree.childrenOf(withFavorites, CarBrowseTree.FAVORITES_ID).map { it.id },
        )

        val empty = CarBrowseTree.build(stations, emptyList(), titles)
        assertTrue(
            "an empty favourites category must still be there, or the car looks broken",
            empty.children.any { it.id == CarBrowseTree.FAVORITES_ID },
        )
        assertTrue(CarBrowseTree.childrenOf(empty, CarBrowseTree.FAVORITES_ID).isEmpty())
    }

    @Test
    fun `a tree with nothing cached still answers`() {
        val empty = CarBrowseTree.build(emptyList(), emptyList(), titles)
        assertEquals(2, empty.children.size)
        assertTrue(CarBrowseTree.childrenOf(empty, CarBrowseTree.STATIONS_ID).isEmpty())
    }

    @Test
    fun `an unknown id resolves to nothing rather than to a wrong item`() {
        val tree = CarBrowseTree.build(stations, favorites, titles)
        assertNull(CarBrowseTree.nodeOf(tree, "no-such-station"))
        assertTrue(CarBrowseTree.childrenOf(tree, "no-such-category").isEmpty())
    }

    @Test
    fun `every node can be found by id, which is what the car asks for`() {
        val tree = CarBrowseTree.build(stations, favorites, titles)
        assertEquals("s1", CarBrowseTree.nodeOf(tree, "s1")?.id)
        assertEquals(CarBrowseTree.STATIONS_ID, CarBrowseTree.nodeOf(tree, CarBrowseTree.STATIONS_ID)?.id)
        assertEquals(CarBrowseTree.ROOT_ID, CarBrowseTree.nodeOf(tree, CarBrowseTree.ROOT_ID)?.id)
    }
}
