package com.demo.lib.storage

/**
 * Query parameters for paginated product listing.
 *
 * @property category Filter by category, or "all" for no filter.
 */
data class ProductQuery(
    val category: String = "all",
)
