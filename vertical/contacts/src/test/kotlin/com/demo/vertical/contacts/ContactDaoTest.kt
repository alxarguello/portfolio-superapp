package com.demo.vertical.contacts

import com.demo.lib.storage.impl.entity.ContactEntity
import com.demo.lib.storage.impl.entity.TransactionEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class ContactDaoTest {

    private lateinit var dao: FakeContactDao

    @BeforeEach
    fun setup() {
        dao = FakeContactDao()
    }

    @Test
    fun `observeAll returns contacts sorted by name`() = runTest {
        dao.insertContacts(listOf(
            ContactEntity("c2", "Bob Smith", "bob@demo.com", "+1-555-0102"),
            ContactEntity("c1", "Alice Johnson", "alice@demo.com", "+1-555-0101"),
            ContactEntity("c3", "Carol Williams", "carol@demo.com", "+1-555-0103"),
        ))

        val contacts = dao.observeAll().first()
        assertEquals(3, contacts.size)
        assertEquals("Alice Johnson", contacts[0].name)
        assertEquals("Bob Smith", contacts[1].name)
        assertEquals("Carol Williams", contacts[2].name)
    }

    @Test
    fun `observeById returns single contact`() = runTest {
        dao.insertContacts(listOf(
            ContactEntity("c1", "Alice Johnson", "alice@demo.com", "+1-555-0101"),
            ContactEntity("c2", "Bob Smith", "bob@demo.com", "+1-555-0102"),
        ))

        val contact = dao.observeById("c1").first()
        assertEquals("Alice Johnson", contact?.name)
    }

    @Test
    fun `observeById returns null for unknown id`() = runTest {
        val contact = dao.observeById("unknown").first()
        assertNull(contact)
    }

    @Test
    fun `observeRecentTransactions returns last 3 sorted by date desc`() = runTest {
        dao.insertTransactions(listOf(
            TransactionEntity("t1", "c1", 5000, "SENT", "CONFIRMED", 1000L),
            TransactionEntity("t2", "c1", 2500, "RECEIVED", "CONFIRMED", 2000L),
            TransactionEntity("t3", "c1", 7500, "SENT", "CONFIRMED", 3000L),
            TransactionEntity("t4", "c1", 1200, "SENT", "CONFIRMED", 4000L),
        ))

        val transactions = dao.observeRecentTransactions("c1").first()
        assertEquals(3, transactions.size)
        assertEquals("t4", transactions[0].id)
        assertEquals("t3", transactions[1].id)
        assertEquals("t2", transactions[2].id)
    }

    @Test
    fun `transactionPagingSource returns correct page`() = runTest {
        val txns = (1..25).map {
            TransactionEntity("t$it", "c1", (it * 100).toLong(), "SENT", "CONFIRMED", it.toLong())
        }
        dao.insertTransactions(txns)

        val pagingSource = dao.transactionPagingSource("c1")
        val result = pagingSource.load(
            androidx.paging.PagingSource.LoadParams.Refresh(
                key = null,
                loadSize = 20,
                placeholdersEnabled = false,
            )
        )

        val page = result as androidx.paging.PagingSource.LoadResult.Page
        assertEquals(20, page.data.size)
        assertEquals(1, page.nextKey)
        assertNull(page.prevKey)
    }
}
