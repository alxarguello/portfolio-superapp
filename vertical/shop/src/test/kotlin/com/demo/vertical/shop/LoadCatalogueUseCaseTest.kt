package com.demo.vertical.shop

import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.testing.asSnapshot
import com.demo.lib.storage.ProductQuery
import com.demo.lib.storage.impl.entity.ProductRoomEntity
import com.demo.vertical.shop.usecase.LoadCatalogueUseCase
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/**
 * Tests for the Phase 10 [LoadCatalogueUseCase].
 *
 * Drives the use case against [FakeProductDao] (the project's standard
 * pattern — see ContactDaoTest / ProductDaoTest). Verifies:
 *   - Pages map Room entities → API-layer ProductEntity correctly
 *   - Category filter ("all" vs specific) is honored
 *   - Rank-descending sort is preserved end-to-end
 *
 * Uses Paging 3's `asSnapshot { }` test helper to materialize a flat list
 * from the `Flow<PagingData<…>>` so we can assert content. Without
 * `asSnapshot`, asserting on a Flow<PagingData> requires manual
 * AsyncPagingDataDiffer wiring which adds noise and tests a mechanism
 * already covered by the Paging library itself.
 */
class LoadCatalogueUseCaseTest {

    private lateinit var dao: FakeProductDao

    @BeforeEach
    fun setup() {
        dao = FakeProductDao()
    }

    private fun seed(count: Int, category: String = "electronics"): List<ProductRoomEntity> =
        (1..count).map { i ->
            ProductRoomEntity(
                id = "p$i",
                name = "Item $i",
                description = "stub $i",
                priceInCents = 1000L + i,
                category = category,
                imageUrl = "https://demo.invalid/$i.jpg",
                rank = count - i + 1, // higher rank for lower index
            )
        }

    @Test
    fun `observe maps Room entity to API ProductEntity`() = runTest {
        dao.insertAll(seed(1, category = "books"))
        val useCase = LoadCatalogueUseCase(dao)

        val snapshot = useCase.observe(ProductQuery(category = "all")).asSnapshot()

        assertEquals(1, snapshot.size)
        val product = snapshot.first()
        assertEquals("p1", product.id)
        assertEquals("Item 1", product.name)
        assertEquals("stub 1", product.description)
        assertEquals(1001L, product.priceInCents)
        assertEquals("books", product.category)
        assertEquals("https://demo.invalid/1.jpg", product.imageUrl)
        assertEquals(1, product.rank)
    }

    @Test
    fun `observe with default query returns all products ordered by rank desc`() = runTest {
        dao.insertAll(seed(5))
        val useCase = LoadCatalogueUseCase(dao)

        val snapshot = useCase.observe().asSnapshot()

        assertEquals(5, snapshot.size)
        assertEquals(listOf("p1", "p2", "p3", "p4", "p5"), snapshot.map { it.id })
        // Ranks are descending in this seed
        assertTrue(snapshot.zipWithNext().all { (a, b) -> a.rank >= b.rank })
    }

    @Test
    fun `observe with category filter returns only matching products`() = runTest {
        dao.insertAll(seed(20, category = "electronics") + seed(10, category = "apparel"))
        val useCase = LoadCatalogueUseCase(dao)

        val snapshot = useCase.observe(ProductQuery(category = "apparel")).asSnapshot()

        assertEquals(10, snapshot.size)
        snapshot.forEach { assertEquals("apparel", it.category) }
    }

    @Test
    fun `observe pages match LoadCatalogueUseCase PAGE_SIZE`() = runTest {
        // Seed twice the page size so paging is observable
        dao.insertAll(seed(LoadCatalogueUseCase.PAGE_SIZE * 2 + 5))
        val useCase = LoadCatalogueUseCase(dao)

        val snapshot = useCase.observe().asSnapshot {
            // Force-load enough pages to materialize all seeded items
            scrollTo(LoadCatalogueUseCase.PAGE_SIZE * 2)
        }

        // asSnapshot loads pages until the requested index is reached
        assertTrue(snapshot.size >= LoadCatalogueUseCase.PAGE_SIZE * 2)
    }

    @Test
    fun `pagingSource emits empty page when category has no matches`() = runTest {
        dao.insertAll(seed(5, category = "books"))

        val pagingSource = dao.pagingSource("nonexistent")
        val result = pagingSource.load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 20, placeholdersEnabled = false),
        ) as PagingSource.LoadResult.Page

        assertTrue(result.data.isEmpty())
    }
}
