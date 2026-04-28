package com.demo.vertical.shop

import androidx.paging.PagingSource
import com.demo.lib.storage.impl.entity.ProductRoomEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class ProductDaoTest {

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
                description = "Stub $i",
                priceInCents = 1000L + i,
                category = category,
                imageUrl = "https://demo.invalid/$i.jpg",
                rank = count - i + 1, // higher rank for lower index
            )
        }

    @Test
    fun `pagingSource first page returns loadSize items with correct nextKey`() = runTest {
        dao.insertAll(seed(50))

        val pagingSource = dao.pagingSource("all")
        val result = pagingSource.load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 20, placeholdersEnabled = false),
        )

        assertNotNull(result)
        result as PagingSource.LoadResult.Page
        assertEquals(20, result.data.size)
        assertNull(result.prevKey)
        assertEquals(1, result.nextKey)
        // Highest-ranked item should come first
        assertEquals("p1", result.data.first().id)
    }

    @Test
    fun `pagingSource second page returns next 20 items`() = runTest {
        dao.insertAll(seed(50))

        val pagingSource = dao.pagingSource("all")
        val result = pagingSource.load(
            PagingSource.LoadParams.Append(key = 1, loadSize = 20, placeholdersEnabled = false),
        ) as PagingSource.LoadResult.Page

        assertEquals(20, result.data.size)
        assertEquals(0, result.prevKey)
        assertEquals(2, result.nextKey)
        assertEquals("p21", result.data.first().id)
    }

    @Test
    fun `pagingSource last page has nextKey null`() = runTest {
        dao.insertAll(seed(50))

        val pagingSource = dao.pagingSource("all")
        val result = pagingSource.load(
            PagingSource.LoadParams.Append(key = 2, loadSize = 20, placeholdersEnabled = false),
        ) as PagingSource.LoadResult.Page

        assertEquals(10, result.data.size)
        assertNull(result.nextKey)
    }

    @Test
    fun `pagingSource filters by category`() = runTest {
        dao.insertAll(seed(20, category = "electronics") + seed(15, category = "apparel"))

        val pagingSource = dao.pagingSource("apparel")
        val result = pagingSource.load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 20, placeholdersEnabled = false),
        ) as PagingSource.LoadResult.Page

        assertEquals(15, result.data.size)
        assertNull(result.nextKey)
        result.data.forEach { assertEquals("apparel", it.category) }
    }

    @Test
    fun `observeProducts returns category-filtered list ordered by rank`() = runTest {
        dao.insertAll(seed(5, category = "books"))

        val products = dao.observeProducts("books").first()
        assertEquals(5, products.size)
        assertEquals("p1", products.first().id) // highest rank
    }
}
