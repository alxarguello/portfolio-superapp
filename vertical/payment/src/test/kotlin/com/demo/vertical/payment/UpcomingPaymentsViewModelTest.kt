package com.demo.vertical.payment

import app.cash.turbine.test
import com.demo.lib.storage.PaymentStatus
import com.demo.vertical.payment.usecase.LoadUpcomingPaymentsUseCase
import com.demo.vertical.payment.viewmodel.UpcomingPaymentsUiState
import com.demo.vertical.payment.viewmodel.UpcomingPaymentsViewModel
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
class UpcomingPaymentsViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var useCase: LoadUpcomingPaymentsUseCase

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        useCase = LoadUpcomingPaymentsUseCase()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state transitions to Ready with payments`() = runTest(testDispatcher) {
        val viewModel = UpcomingPaymentsViewModel(useCase)

        viewModel.uiState.test {
            val state = when (val first = awaitItem()) {
                is UpcomingPaymentsUiState.Ready -> first
                else -> awaitItem() as UpcomingPaymentsUiState.Ready
            }
            assertTrue(state.payments.isNotEmpty())
        }
    }

    @Test
    fun `seed data includes overdue and due soon payments`() = runTest(testDispatcher) {
        val viewModel = UpcomingPaymentsViewModel(useCase)

        viewModel.uiState.test {
            val state = when (val first = awaitItem()) {
                is UpcomingPaymentsUiState.Ready -> first
                else -> awaitItem() as UpcomingPaymentsUiState.Ready
            }
            val statuses = state.payments.map { it.status }.toSet()
            assertTrue(PaymentStatus.OVERDUE in statuses || PaymentStatus.DUE_SOON in statuses)
        }
    }

    @Test
    fun `markPaid removes payment from list`() = runTest(testDispatcher) {
        val viewModel = UpcomingPaymentsViewModel(useCase)

        viewModel.uiState.test {
            var state = when (val first = awaitItem()) {
                is UpcomingPaymentsUiState.Ready -> first
                else -> awaitItem() as UpcomingPaymentsUiState.Ready
            }
            val initialCount = state.payments.size

            viewModel.markPaid(state.payments.first().id)

            state = awaitItem() as UpcomingPaymentsUiState.Ready
            assertEquals(initialCount - 1, state.payments.size)
        }
    }

    @Test
    fun `marking all paid transitions to Empty`() = runTest(testDispatcher) {
        val viewModel = UpcomingPaymentsViewModel(useCase)

        viewModel.uiState.test {
            var state = when (val first = awaitItem()) {
                is UpcomingPaymentsUiState.Ready -> first
                else -> awaitItem() as UpcomingPaymentsUiState.Ready
            }

            // Mark all as paid
            state.payments.forEach { viewModel.markPaid(it.id) }

            // Consume intermediate states until Empty
            var current: UpcomingPaymentsUiState = state
            while (current !is UpcomingPaymentsUiState.Empty) {
                current = awaitItem()
            }
            assertEquals(UpcomingPaymentsUiState.Empty, current)
        }
    }
}
