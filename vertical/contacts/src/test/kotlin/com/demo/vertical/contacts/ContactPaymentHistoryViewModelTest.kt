package com.demo.vertical.contacts

import androidx.lifecycle.SavedStateHandle
import androidx.paging.testing.asSnapshot
import com.demo.lib.storage.OperationState
import com.demo.lib.storage.TransactionSummary
import com.demo.lib.storage.impl.entity.TransactionEntity
import com.demo.vertical.contacts.usecase.LoadContactHistoryUseCase
import com.demo.vertical.contacts.viewmodel.ContactPaymentHistoryViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.math.BigDecimal

/**
 * Tests for [ContactPaymentHistoryViewModel].
 *
 * The VM is a pure pass-through: it reads `contactId` from
 * [SavedStateHandle] and exposes `loadContactHistory.observe(contactId)`
 * via `cachedIn(viewModelScope)`. Tests verify:
 *   - The `contactId` route arg flows correctly into the use case
 *   - The mapped `TransactionSummary` items reach the consumer
 *   - An unknown contactId surfaces as an empty PagingData
 *
 * Uses [FakeContactDao] (project's standard pattern) and Paging 3's
 * `asSnapshot { }` to materialize the flow into an assertable list.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ContactPaymentHistoryViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var dao: FakeContactDao

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        dao = FakeContactDao()
    }

    @AfterEach
    fun teardown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(contactId: String): ContactPaymentHistoryViewModel =
        ContactPaymentHistoryViewModel(
            savedStateHandle = SavedStateHandle(mapOf("contactId" to contactId)),
            loadContactHistory = LoadContactHistoryUseCase(dao),
        )

    @Test
    fun `transactions flow exposes the contact's history mapped to TransactionSummary`() = runTest {
        dao.insertTransactions(listOf(
            TransactionEntity("t1", "c1", 5000, "SENT", "CONFIRMED", 100L),
            TransactionEntity("t2", "c1", 2500, "RECEIVED", "CONFIRMED", 200L),
            TransactionEntity("t3", "c2", 9999, "SENT", "PENDING", 300L), // different contact
        ))

        val snapshot = viewModel("c1").transactions.asSnapshot()

        assertEquals(2, snapshot.size)
        // Sorted descending by createdAt — t2 (200) before t1 (100)
        assertEquals(listOf("t2", "t1"), snapshot.map { it.id })
        // Mapping check on the most-recent entry
        val first = snapshot.first()
        assertEquals("c1", first.contactId)
        assertEquals(BigDecimal("25.00"), first.amount)
        assertEquals(TransactionSummary.TransactionType.RECEIVED, first.type)
        assertEquals(OperationState.CONFIRMED, first.state)
        assertEquals(200L, first.createdAt)
    }

    @Test
    fun `transactions flow filters by contactId`() = runTest {
        dao.insertTransactions(listOf(
            TransactionEntity("t1", "c1", 1000, "SENT", "CONFIRMED", 100L),
            TransactionEntity("t2", "c2", 2000, "SENT", "CONFIRMED", 200L),
            TransactionEntity("t3", "c1", 3000, "SENT", "CONFIRMED", 300L),
        ))

        val c1Snapshot = viewModel("c1").transactions.asSnapshot()
        val c2Snapshot = viewModel("c2").transactions.asSnapshot()

        assertEquals(setOf("t1", "t3"), c1Snapshot.map { it.id }.toSet())
        assertEquals(setOf("t2"), c2Snapshot.map { it.id }.toSet())
    }

    @Test
    fun `transactions flow is empty when contact has no history`() = runTest {
        dao.insertTransactions(listOf(
            TransactionEntity("t1", "c1", 1000, "SENT", "CONFIRMED", 100L),
        ))

        val snapshot = viewModel("c-unknown").transactions.asSnapshot()

        assertTrue(snapshot.isEmpty())
    }

    @Test
    fun `missing contactId in SavedStateHandle defaults to empty string`() = runTest {
        // VM falls back to "" when no arg is set; should produce an empty result
        // since no transaction is associated with contactId="".
        dao.insertTransactions(listOf(
            TransactionEntity("t1", "c1", 1000, "SENT", "CONFIRMED", 100L),
        ))
        val vm = ContactPaymentHistoryViewModel(
            savedStateHandle = SavedStateHandle(),
            loadContactHistory = LoadContactHistoryUseCase(dao),
        )

        val snapshot = vm.transactions.asSnapshot()
        assertTrue(snapshot.isEmpty())
    }
}
