package com.eyadmkv.mawja.core.database

import androidx.room.Entity
import androidx.room.Index

/**
 * One thing inside a collection. A station and a podcast show are both "items"; [kind] says which,
 * because the two are resolved from different places and the screen has to know how to open them.
 *
 * The pair is the key: the same station cannot sit in the same collection twice.
 */
@Entity(
    tableName = "collection_items",
    primaryKeys = ["collectionId", "itemId"],
    indices = [Index("collectionId")],
)
data class CollectionItemEntity(
    val collectionId: String,
    val itemId: String,
    val kind: String,
    val position: Int = 0,
    val addedAt: Long = 0,
)
