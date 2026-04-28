package com.demo.vertical.contacts

import app.cash.turbine.test
import com.demo.lib.storage.impl.entity.ContactEntity
import com.demo.vertical.contacts.usecase.LoadContactsUseCase
import com.demo.vertical.contacts.viewmodel.ContactsListUiState
import com.demo.vertical.contacts.viewmodel.ContactsListViewModel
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

@OptIn(ExperimentalCoroutinesApi::class)
class ContactsListViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var fakeDao: FakeContactDao
    private lateinit var useCase: LoadContactsUseCase

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        fakeDao = FakeContactDao()
        useCase = LoadContactsUseCase(fakeDao)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `Loading then Ready with all contacts`() = runTest(testDispatcher) {
        fakeDao.insertContacts(listOf(
            ContactEntity("c1", "Alice Johnson", "alice@demo.com", "+1-555-0101"),
            ContactEntity("c2", "Bob Smith", "bob@demo.com", "+1-555-0102"),
            ContactEntity("c3", "Carol Williams", "carol@demo.com", "+1-555-0103"),
        ))

        val viewModel = ContactsListViewModel(useCase)

        viewModel.uiState.test {
            val ready = when (val first = awaitItem()) {
                is ContactsListUiState.Ready -> first
                else -> awaitItem() as ContactsListUiState.Ready
            }
            assertEquals(3, ready.contacts.size)
            assertEquals("Alice Johnson", ready.contacts[0].name)
            assertEquals("Bob Smith", ready.contacts[1].name)
            assertEquals("Carol Williams", ready.contacts[2].name)
        }
    }

    @Test
    fun `search Ali filters to matching contacts`() = runTest(testDispatcher) {
        fakeDao.insertContacts(listOf(
            ContactEntity("c1", "Alice Johnson", "alice@demo.com", "+1-555-0101"),
            ContactEntity("c2", "Bob Smith", "bob@demo.com", "+1-555-0102"),
            ContactEntity("c3", "Alina Garcia", "alina@demo.com", "+1-555-0103"),
        ))

        val viewModel = ContactsListViewModel(useCase)

        viewModel.uiState.test {
            // Skip to Ready
            when (val first = awaitItem()) {
                is ContactsListUiState.Ready -> first
                else -> awaitItem() as ContactsListUiState.Ready
            }

            viewModel.onSearchQueryChanged("Ali")
            val filtered = awaitItem() as ContactsListUiState.Ready
            assertEquals(2, filtered.contacts.size)
            assertTrue(filtered.contacts.all { it.name.contains("Ali", ignoreCase = true) })
            assertEquals("Ali", filtered.searchQuery)
        }
    }

    @Test
    fun `empty search restores full list`() = runTest(testDispatcher) {
        fakeDao.insertContacts(listOf(
            ContactEntity("c1", "Alice Johnson", "alice@demo.com", "+1-555-0101"),
            ContactEntity("c2", "Bob Smith", "bob@demo.com", "+1-555-0102"),
        ))

        val viewModel = ContactsListViewModel(useCase)

        viewModel.uiState.test {
            when (val first = awaitItem()) {
                is ContactsListUiState.Ready -> first
                else -> awaitItem() as ContactsListUiState.Ready
            }

            viewModel.onSearchQueryChanged("Ali")
            val filtered = awaitItem() as ContactsListUiState.Ready
            assertEquals(1, filtered.contacts.size)

            viewModel.onSearchQueryChanged("")
            val restored = awaitItem() as ContactsListUiState.Ready
            assertEquals(2, restored.contacts.size)
        }
    }
}
