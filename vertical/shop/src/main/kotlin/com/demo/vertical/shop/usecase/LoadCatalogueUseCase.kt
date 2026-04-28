package com.demo.vertical.shop.usecase

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.demo.lib.storage.ProductEntity
import com.demo.lib.storage.ProductQuery
import com.demo.lib.storage.impl.dao.ProductDao
import com.demo.lib.storage.impl.entity.ProductRoomEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Paginated product catalogue access for the Shop vertical.
 *
 * Returns a Flow of PagingData backed by Room's PagingSource.
 * The RN side reaches this through NetworkBridge endpoints (Phase 11).
 *
 * Maps the Room entity to the API-layer [ProductEntity] so callers
 * outside storage-impl don't need to import the impl package.
 */
class LoadCatalogueUseCase(private val productDao: ProductDao) {

    fun observe(query: ProductQuery = ProductQuery()): Flow<PagingData<ProductEntity>> =
        Pager(
            config = PagingConfig(pageSize = PAGE_SIZE, enablePlaceholders = false),
            pagingSourceFactory = { productDao.pagingSource(query.category) },
        ).flow.map { pagingData -> pagingData.map { it.toDomain() } }

    private fun ProductRoomEntity.toDomain() = ProductEntity(
        id = id,
        name = name,
        description = description,
        priceInCents = priceInCents,
        category = category,
        imageUrl = imageUrl,
        rank = rank,
    )

    companion object {
        const val PAGE_SIZE = 20
    }
}
