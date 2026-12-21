package com.eyadmkv.mawja.core.playback

import com.eyadmkv.mawja.core.model.Countries
import com.eyadmkv.mawja.core.model.Station

/**
 * A node of the car's browse tree, before media3 sees it.
 *
 * The tree is built as plain data so it can be tested without a session, a head unit or an Android
 * runtime: [CarBrowseTree.build] takes what is cached and returns what the car will be shown, and
 * the service is the only place that turns a node into a `MediaItem`.
 */
/** The three labels the car shows, in the app's own language, resolved by the service. */
data class CarTitles(val root: String, val stations: String, val favorites: String)

data class BrowseNode(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val artworkUrl: String? = null,
    val playable: Boolean = false,
    val children: List<BrowseNode> = emptyList(),
) {
    val browsable: Boolean get() = children.isNotEmpty() || !playable
}

/**
 * The audio a broadcaster's station is playing right now.
 *
 * The URL is signed and expires, so it is resolved when it is needed and never stored.
 */
data class LiveRendition(val url: String, val artworkUrl: String?)

/** Where the car's tree gets its stations. Implemented by the app, which owns the cache. */
interface CarLibrarySource {
    suspend fun stations(): List<Station>
    suspend fun favorites(): List<Station>

    /**
     * The audio for a broadcaster's station, resolved now.
     *
     * [mediaId] is the station's id. Null for an ordinary station, which carries its own URL, and
     * when the broadcast cannot be reached at this moment. The default keeps every other
     * implementation ordinary-stations-only.
     */
    suspend fun rendition(mediaId: String): LiveRendition? = null
}

/**
 * The source the service reads, set once when the app starts.
 *
 * A plain holder rather than dependency injection because the system constructs the service, and
 * the car may start it before any screen exists. A null source is a valid state: the tree still
 * answers, with the two categories and nothing in them.
 */
object CarLibrary {
    @Volatile
    var source: CarLibrarySource? = null
}

/**
 * The browse tree the car is shown: a root, the stations, and the favourites.
 *
 * Both categories are always present, even when empty, because a category that disappears is a
 * browse tree that looks broken; the car shows the category and says it has nothing in it.
 */
object CarBrowseTree {

    const val ROOT_ID = "mawja"
    const val STATIONS_ID = "mawja:stations"
    const val FAVORITES_ID = "mawja:favorites"

    fun root(titles: CarTitles): BrowseNode = BrowseNode(
        id = ROOT_ID,
        title = titles.root,
        children = listOf(
            BrowseNode(id = STATIONS_ID, title = titles.stations),
            BrowseNode(id = FAVORITES_ID, title = titles.favorites),
        ),
    )

    /** The tree from what is cached, in the order the app itself would show it. */
    fun build(
        stations: List<Station>,
        favorites: List<Station>,
        titles: CarTitles,
        language: String = "ar",
    ): BrowseNode = BrowseNode(
        id = ROOT_ID,
        title = titles.root,
        children = listOf(
            BrowseNode(
                id = STATIONS_ID,
                title = titles.stations,
                children = stations.map { it.toNode(language) },
            ),
            BrowseNode(
                id = FAVORITES_ID,
                title = titles.favorites,
                children = favorites.map { it.toNode(language) },
            ),
        ),
    )

    /** The children of a node id, or an empty list for an id this tree does not know. */
    fun childrenOf(tree: BrowseNode, parentId: String): List<BrowseNode> = when (parentId) {
        ROOT_ID -> tree.children
        STATIONS_ID -> tree.children.firstOrNull { it.id == STATIONS_ID }?.children.orEmpty()
        FAVORITES_ID -> tree.children.firstOrNull { it.id == FAVORITES_ID }?.children.orEmpty()
        else -> emptyList()
    }

    /** Every node in the tree, by id, so the car can ask for one item back. */
    fun nodeOf(tree: BrowseNode, id: String): BrowseNode? {
        if (tree.id == id) return tree
        for (child in tree.children) {
            val found = nodeOf(child, id)
            if (found != null) return found
        }
        return null
    }

    private fun Station.toNode(language: String): BrowseNode = BrowseNode(
        id = id,
        title = name,
        subtitle = city ?: Countries.nameOf(countryCode, language),
        artworkUrl = logoUrl,
        playable = true,
    )
}
