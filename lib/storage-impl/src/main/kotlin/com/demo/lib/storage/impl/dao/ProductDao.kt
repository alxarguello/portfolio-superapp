package com.demo.lib.storage.impl.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.demo.lib.storage.impl.entity.ProductRoomEntity
import kotlinx.coroutines.flow.Flow

/**
 * Room DAO for the Shop product catalogue.
 *
 * [pagingSource] generates a Paging 3 PagingSource automatically
 * from the @Query annotation — no manual implementation needed.
 */
@Dao
interface ProductDao {
    @Query("SELECT * FROM products WHERE (:category = 'all' OR category = :category) ORDER BY rank DESC")
    fun pagingSource(category: String): PagingSource<Int, ProductRoomEntity>

    @Query("SELECT * FROM products WHERE (:category = 'all' OR category = :category) ORDER BY rank DESC")
    fun observeProducts(category: String): Flow<List<ProductRoomEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(products: List<ProductRoomEntity>)
}
