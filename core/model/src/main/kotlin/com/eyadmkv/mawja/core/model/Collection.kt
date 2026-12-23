package com.eyadmkv.mawja.core.model

/**
 * A collection as a screen needs it: the name, and how much is in it.
 *
 * The contents are resolved separately, because a station lives in the stations table and a show
 * lives in the podcast subscriptions; a collection only holds references to them.
 */
data class Collection(
    val id: String,
    val name: String,
    val itemCount: Int = 0,
)

/** What a collection can hold. [wire] is what is stored, so the value cannot drift from the row. */
enum class CollectionKind(val wire: String) {
    Station("station"),
    Show("show");

    companion object {
        fun fromWire(value: String): CollectionKind? = entries.firstOrNull { it.wire == value }
    }
}
