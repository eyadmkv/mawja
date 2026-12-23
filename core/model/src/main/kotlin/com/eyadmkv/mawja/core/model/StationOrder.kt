package com.eyadmkv.mawja.core.model

/**
 * How Explore orders what it found. The values are the directory's own `order` parameter, so the
 * screen and the request cannot drift apart.
 */
enum class StationOrder(val apiValue: String, val descending: Boolean) {
    /** What people actually listen to: the directory's click count. */
    Popular("clickcount", descending = true),

    /** What listeners voted up, which is a different question from what is played most. */
    Voted("votes", descending = true),

    /** A to Z, so a station can be found when its name is the only thing known. */
    Name("name", descending = false),

    /**
     * What the directory changed most recently, which is the honest reading of "recently added":
     * a station just added and a station just fixed are the same thing to a listener. The
     * directory's order key is `changetimestamp`; `lastchangetime` is its field, not its key.
     */
    Recent("changetimestamp", descending = true),
}
