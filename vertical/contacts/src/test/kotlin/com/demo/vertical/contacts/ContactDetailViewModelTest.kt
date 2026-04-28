package com.demo.vertical.contacts

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.demo.lib.storage.impl.entity.ContactEntity
import com.demo.lib.storage.impl.entity.TransactionEntity
import com.demo.vertical.contacts.usecase.LoadContactDetailUseCase
import com.demo.vertical.contacts.viewmodel.ContactDetailUiState
import com.demo.vertical.contacts.viewmodel.ContactDetailViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ContactDetailViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var fakeDao: FakeContactDao
    private lateinit var useCase: LoadContactDetailUseCase

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        fakeDao = FakeContactDao()
        useCase = LoadContactDetailUseCase(fakeDao)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads contact and recent transactions`() = runTest(testDispatcher) {
        fakeDao.insertContacts(listOf(
            ContactEntity("c1", "Alice Johnson", "alice@demo.com", "+1-555-0101"),
        ))
        fakeDao.insertTransactions(listOf(
            TransactionEntity("t1", "c1", 5000, "SENT", "CONFIRMED", 1000L),
            TransactionEntity("t2", "c1", 2500, "RECEIVED", "CONFIRMED", 2000L),
            TransactionEntity("t3", "c1", 7500, "SENT", "PENDING", 3000L),
            TransactionEntity("t4", "c1", 1200, "SENT", "CONFIRMED", 500L),
        ))

        val savedStateHandle = SavedStateHandle(mapOf("contactId" to "c1"))
        val viewModel = ContactDetailViewModel(savedStateHandle, useCase)

        viewModel.uiState.test {
            val ready = when (val first = awaitItem()) {
                is ContactDetailUiState.Ready -> first
                else -> awaitItem() as ContactDetailUiState.Ready
            }
            assertEquals("Alice Johnson", ready.contact.name)
            assertEquals("alice@demo.com", ready.contact.email)
            assertEquals(3, ready.recentTransactions.size)
            // Most recent first
            assertEquals("t3", ready.recentTransactions[0].id)
            assertEquals("t2", ready.recentTransactions[1].id)
            assertEquals("t1", ready.recentTransactions[2].id)
        }
    }

    @Test
    fun `unknown contact shows error`() = runTest(testDispatcher) {
        val savedStateHandle = SavedStateHandle(mapOf("contactId" to "unknown"))
        val viewModel = ContactDetailViewModel(savedStateHandle, useCase)

        viewModel.uiState.test {
            val error = when (val first = awaitItem()) {
                is ContactDetailUiState.Error -> first
                else -> awaitItem() as ContactDetailUiState.Error
            }
            assertEquals("Contact not found", error.message)
        }
    }
}
