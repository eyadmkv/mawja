package com.eyadmkv.mawja.core.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface CollectionDao {

    @Query("SELECT * FROM collections ORDER BY position ASC, createdAt ASC")
    fun collections(): Flow<List<CollectionEntity>>

    /** Collections with how much is in each, in one query rather than one count per row. */
    @Query(
        "SELECT c.id AS id, c.name AS name, " +
            "(SELECT COUNT(*) FROM collection_items i WHERE i.collectionId = c.id) AS itemCount " +
            "FROM collections c ORDER BY c.position ASC, c.createdAt ASC",
    )
    fun collectionsWithCount(): Flow<List<CollectionCountRow>>

    @Query("SELECT * FROM collections ORDER BY position ASC, createdAt ASC")
    suspend fun collectionsOnce(): List<CollectionEntity>

    @Query("SELECT * FROM collections WHERE id = :id LIMIT 1")
    suspend fun collection(id: String): CollectionEntity?

    @Query("SELECT COUNT(*) FROM collection_items WHERE collectionId = :id")
    fun itemCount(id: String): Flow<Int>

    @Upsert
    suspend fun upsertCollection(collection: CollectionEntity)

    @Query("DELETE FROM collections WHERE id = :id")
    suspend fun deleteCollection(id: String)

    @Query("DELETE FROM collection_items WHERE collectionId = :id")
    suspend fun deleteItemsOf(id: String)

    @Query("SELECT * FROM collection_items WHERE collectionId = :id ORDER BY position ASC, addedAt ASC")
    fun itemsOf(id: String): Flow<List<CollectionItemEntity>>

    @Query("SELECT * FROM collection_items WHERE collectionId = :id ORDER BY position ASC, addedAt ASC")
    suspend fun itemsOnce(id: String): List<CollectionItemEntity>

    @Upsert
    suspend fun upsertItem(item: CollectionItemEntity)

    @Query("DELETE FROM collection_items WHERE collectionId = :collectionId AND itemId = :itemId")
    suspend fun removeItem(collectionId: String, itemId: String)

    @Query("UPDATE collection_items SET position = :position WHERE collectionId = :collectionId AND itemId = :itemId")
    suspend fun setItemPosition(collectionId: String, itemId: String, position: Int)
}

/** One collection and how many items it holds; the shape [CollectionDao.collectionsWithCount] returns. */
data class CollectionCountRow(
    val id: String,
    val name: String,
    val itemCount: Int,
)
