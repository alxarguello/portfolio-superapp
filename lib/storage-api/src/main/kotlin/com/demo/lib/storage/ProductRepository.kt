package com.demo.lib.storage

import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for paginated product access.
 *
 * The storage-impl module provides a Room-backed implementation that
 * returns a `PagingSource<Int, ProductEntity>` from a `@Dao` query.
 *
 * At the API layer, this interface exposes a Flow-based observation API
 * to keep the module pure Kotlin (no Android/Paging dependency).
 * The impl module bridges this to Paging 3's PagingSource for the UI layer.
 */
interface ProductRepository {
    /** Observe products matching [query], ordered by rank descending. */
    fun observeProducts(query: ProductQuery): Flow<List<ProductEntity>>
}
