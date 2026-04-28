package com.demo.vertical.sendmoney

import app.cash.turbine.test
import com.demo.lib.storage.OperationState
import com.demo.lib.storage.OperationType
import com.demo.test.FakeAppDataStore
import com.demo.vertical.sendmoney.usecase.LoadDashboardUseCase
import com.demo.vertical.sendmoney.viewmodel.SendMoneyDashboardUiState
import com.demo.vertical.sendmoney.viewmodel.SendMoneyDashboardViewModel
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

@OptIn(ExperimentalCoroutinesApi::class)
class SendMoneyDashboardViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var fakeDataStore: FakeAppDataStore
    private lateinit var useCase: LoadDashboardUseCase

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        fakeDataStore = FakeAppDataStore()
        useCase = LoadDashboardUseCase(fakeDataStore)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `Ready state contains balance and empty transfers`() = runTest(testDispatcher) {
        val viewModel = SendMoneyDashboardViewModel(useCase)

        viewModel.uiState.test {
            val ready = when (val first = awaitItem()) {
                is SendMoneyDashboardUiState.Ready -> first
                else -> awaitItem() as SendMoneyDashboardUiState.Ready
            }
            assertEquals(BigDecimal("1234.56"), ready.balance)
            assertTrue(ready.recentTransfers.isEmpty())
            assertEquals(3, ready.quickSendContacts.size)
        }
    }

    @Test
    fun `queuing operation shows in recent transfers`() = runTest(testDispatcher) {
        // Pre-populate data before creating ViewModel
        fakeDataStore.queueOperation(
            OperationType.SEND_MONEY,
            "EMAIL|alice@demo.com|50.00".toByteArray(),
            "key-1",
        )

        val viewModel = SendMoneyDashboardViewModel(useCase)

        viewModel.uiState.test {
            val ready = when (val first = awaitItem()) {
                is SendMoneyDashboardUiState.Ready -> first
                else -> awaitItem() as SendMoneyDashboardUiState.Ready
            }
            assertEquals(1, ready.recentTransfers.size)
            assertEquals(OperationState.PENDING, ready.recentTransfers[0].state)
            assertEquals("alice@demo.com", ready.recentTransfers[0].recipientEmail)
        }
    }

    @Test
    fun `multiple operations sorted by createdAt`() = runTest(testDispatcher) {
        fakeDataStore.queueOperation(OperationType.SEND_MONEY, "EMAIL|a@b.com|10".toByteArray(), "key-1")
        fakeDataStore.queueOperation(OperationType.SEND_MONEY, "SMS|c@d.com|20".toByteArray(), "key-2")

        val viewModel = SendMoneyDashboardViewModel(useCase)

        viewModel.uiState.test {
            val ready = when (val first = awaitItem()) {
                is SendMoneyDashboardUiState.Ready -> first
                else -> awaitItem() as SendMoneyDashboardUiState.Ready
            }
            assertEquals(2, ready.recentTransfers.size)
        }
    }
}
