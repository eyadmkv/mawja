package com.eyadmkv.mawja.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A collection the user made: Morning, Studying, News, Night.
 *
 * [position] is the order the collections are shown in, stored rather than derived, so renaming
 * one does not move it.
 */
@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val position: Int = 0,
    val createdAt: Long = 0,
)
