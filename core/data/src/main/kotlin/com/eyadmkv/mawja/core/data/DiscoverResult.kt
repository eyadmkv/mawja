package com.eyadmkv.mawja.core.data

import com.eyadmkv.mawja.core.model.Station

/**
 * What Explore got back: the stations, and whether the directory answered at all.
 *
 * The two are separate on purpose. An empty list means nothing matches the filters, which is a
 * real answer the screen states; [offline] means the question was never answered, which the screen
 * says differently.
 */
data class DiscoverResult(val stations: List<Station>, val offline: Boolean)
