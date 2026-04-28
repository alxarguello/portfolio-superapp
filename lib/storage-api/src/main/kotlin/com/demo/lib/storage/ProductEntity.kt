package com.demo.lib.storage

/**
 * Domain representation of a product in the Shop vertical catalog.
 *
 * Used as the item type for paginated product lists. The storage-impl
 * module maps this to/from the Room entity.
 *
 * @property id Unique product identifier.
 * @property name Display name.
 * @property description Product description.
 * @property priceInCents Price in the smallest currency unit.
 * @property category Product category for filtering.
 * @property imageUrl URL for the product thumbnail.
 * @property rank Sort rank for display ordering (higher = more prominent).
 */
data class ProductEntity(
    val id: String,
    val name: String,
    val description: String,
    val priceInCents: Long,
    val category: String,
    val imageUrl: String,
    val rank: Int,
)
