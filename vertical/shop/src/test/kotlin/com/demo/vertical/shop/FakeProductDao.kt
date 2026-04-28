package com.demo.vertical.shop

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.demo.lib.storage.impl.dao.ProductDao
import com.demo.lib.storage.impl.entity.ProductRoomEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * In-memory ProductDao for unit tests — mirrors the SQL semantics of the
 * real Room-generated implementation: filter by category ("all" matches
 * everything) and sort by rank descending. Page key is page index (0-based).
 */
class FakeProductDao : ProductDao {

    private val products = MutableStateFlow<List<ProductRoomEntity>>(emptyList())

    override fun pagingSource(category: String): PagingSource<Int, ProductRoomEntity> =
        object : PagingSource<Int, ProductRoomEntity>() {
            override suspend fun load(params: LoadParams<Int>): LoadResult<Int, ProductRoomEntity> {
                val filtered = products.value
                    .filter { category == "all" || it.category == category }
                    .sortedByDescending { it.rank }
                val page = params.key ?: 0
                val pageSize = params.loadSize
                val start = page * pageSize
                val end = minOf(start + pageSize, filtered.size)
                val data = if (start < filtered.size) filtered.subList(start, end) else emptyList()
                return LoadResult.Page(
                    data = data,
                    prevKey = if (page > 0) page - 1 else null,
                    nextKey = if (end < filtered.size) page + 1 else null,
                )
            }

            override fun getRefreshKey(state: PagingState<Int, ProductRoomEntity>): Int? = null
        }

    override fun observeProducts(category: String): Flow<List<ProductRoomEntity>> =
        products.map { list ->
            list.filter { category == "all" || it.category == category }
                .sortedByDescending { it.rank }
        }

    override suspend fun insertAll(products: List<ProductRoomEntity>) {
        this.products.update { current -> current + products }
    }
}
