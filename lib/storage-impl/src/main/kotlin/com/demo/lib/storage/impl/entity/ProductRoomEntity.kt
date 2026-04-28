package com.demo.lib.storage.impl.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for products in the Shop catalogue.
 *
 * Seeded with 50 stub products at database creation.
 * Supports Paging 3 via [ProductDao.pagingSource].
 */
@Entity(tableName = "products")
data class ProductRoomEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val priceInCents: Long,
    val category: String,
    val imageUrl: String,
    val rank: Int,
)
