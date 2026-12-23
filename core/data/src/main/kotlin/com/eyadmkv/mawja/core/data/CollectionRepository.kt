package com.eyadmkv.mawja.core.data

import com.eyadmkv.mawja.core.database.CollectionDao
import com.eyadmkv.mawja.core.database.CollectionEntity
import com.eyadmkv.mawja.core.database.CollectionItemEntity
import com.eyadmkv.mawja.core.model.Collection
import com.eyadmkv.mawja.core.model.CollectionKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * The collections the user makes out of stations and shows.
 *
 * A collection holds references, never copies: a station stays in the stations table, so a
 * refresh of the directory cannot leave a collection pointing at something that has been replaced.
 * Resolution to real stations happens where the collection is shown, through [StationRepository].
 */
class CollectionRepository(
    private val dao: CollectionDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {

    fun collections(): Flow<List<Collection>> =
        dao.collectionsWithCount().map { rows ->
            rows.map { Collection(id = it.id, name = it.name, itemCount = it.itemCount) }
        }

    fun items(collectionId: String): Flow<List<CollectionItemEntity>> = dao.itemsOf(collectionId)

    /** @return the new collection's id, so the caller can open it straight away. */
    suspend fun create(name: String): String {
        val id = UUID.randomUUID().toString()
        val position = dao.collectionsOnce().size
        dao.upsertCollection(
            CollectionEntity(id = id, name = name.trim(), position = position, createdAt = clock()),
        )
        return id
    }

    suspend fun rename(id: String, name: String) {
        val existing = dao.collection(id) ?: return
        if (name.isBlank()) return
        dao.upsertCollection(existing.copy(name = name.trim()))
    }

    suspend fun delete(id: String) {
        // The items go with it: a row pointing at a collection that no longer exists is litter.
        dao.deleteItemsOf(id)
        dao.deleteCollection(id)
    }

    /** Adding something already in the collection moves nothing: the pair is the key. */
    suspend fun add(collectionId: String, itemId: String, kind: CollectionKind) {
        val next = (dao.itemsOnce(collectionId).maxOfOrNull { it.position } ?: -1) + 1
        dao.upsertItem(
            CollectionItemEntity(
                collectionId = collectionId,
                itemId = itemId,
                kind = kind.wire,
                position = next,
                addedAt = clock(),
            ),
        )
    }

    suspend fun remove(collectionId: String, itemId: String) {
        dao.removeItem(collectionId, itemId)
    }

    /** Reorder by moving one item to [toIndex]; positions are rewritten so no two rows share one. */
    suspend fun move(collectionId: String, itemId: String, toIndex: Int) {
        val ordered = dao.itemsOnce(collectionId).map { it.itemId }.toMutableList()
        val from = ordered.indexOf(itemId)
        if (from < 0) return
        ordered.removeAt(from)
        ordered.add(toIndex.coerceIn(0, ordered.size), itemId)
        ordered.forEachIndexed { index, id -> dao.setItemPosition(collectionId, id, index) }
    }

    /** A collection's stations in their own order, resolved against the cache. */
    suspend fun stationsIn(collectionId: String, stations: StationRepository) =
        dao.itemsOnce(collectionId)
            .filter { it.kind == CollectionKind.Station.wire }
            .mapNotNull { item -> stations.cachedStation(item.itemId) }
}
