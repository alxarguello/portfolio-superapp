package com.demo.vertical.payment

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.demo.lib.storage.OperationState
import com.demo.test.FakeAppDataStore
import com.demo.vertical.payment.usecase.InitiatePaymentUseCase
import com.demo.vertical.payment.usecase.LoadUpcomingPaymentsUseCase
import com.demo.vertical.payment.viewmodel.PaymentEvent
import com.demo.vertical.payment.viewmodel.PaymentUiState
import com.demo.vertical.payment.viewmodel.PaymentViewModel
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
class PaymentViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var fakeDataStore: FakeAppDataStore
    private lateinit var useCase: InitiatePaymentUseCase
    private lateinit var upcomingPayments: LoadUpcomingPaymentsUseCase

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        fakeDataStore = FakeAppDataStore()
        useCase = InitiatePaymentUseCase(fakeDataStore)
        upcomingPayments = LoadUpcomingPaymentsUseCase()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(savedState: SavedStateHandle = SavedStateHandle()): PaymentViewModel =
        PaymentViewModel(savedState, useCase, upcomingPayments)

    @Test
    fun `initial state is Idle`() = runTest(testDispatcher) {
        assertEquals(PaymentUiState.Idle, createViewModel().uiState.value)
    }

    @Test
    fun `pay transitions to Pending`() = runTest(testDispatcher) {
        val vm = createViewModel()
        vm.pay("merchant-1", "100.00", "MERCHANT")
        assertTrue(vm.uiState.value is PaymentUiState.Pending)
    }

    @Test
    fun `pay emits NavigateToConfirm event`() = runTest(testDispatcher) {
        val vm = createViewModel()
        vm.events.test {
            vm.pay("merchant-1", "100.00", "MERCHANT")
            assertTrue(awaitItem() is PaymentEvent.NavigateToConfirm)
        }
    }

    @Test
    fun `onOperationStateChanged CONFIRMED transitions to Success`() = runTest(testDispatcher) {
        val vm = createViewModel()
        vm.pay("merchant-1", "100.00", "MERCHANT")
        vm.onOperationStateChanged(OperationState.CONFIRMED)
        assertEquals(PaymentUiState.Success, vm.uiState.value)
    }

    @Test
    fun `onOperationStateChanged FAILED transitions to Error`() = runTest(testDispatcher) {
        val vm = createViewModel()
        vm.pay("merchant-1", "100.00", "MERCHANT")
        vm.onOperationStateChanged(OperationState.FAILED)
        assertTrue(vm.uiState.value is PaymentUiState.Error)
    }

    @Test
    fun `SavedStateHandle preserves merchantId`() = runTest(testDispatcher) {
        val savedState = SavedStateHandle()
        val vm1 = PaymentViewModel(savedState, useCase, upcomingPayments)
        vm1.merchantId = "m-123"
        vm1.amount = "75.00"

        val vm2 = PaymentViewModel(savedState, useCase, upcomingPayments)
        assertEquals("m-123", vm2.merchantId)
        assertEquals("75.00", vm2.amount)
    }

    @Test
    fun `pay with upcomingPaymentId marks that upcoming payment paid`() = runTest(testDispatcher) {
        val seed = upcomingPayments.allPayments().first()
        val vm = createViewModel()

        vm.pay(seed.merchantId, "100.00", "MERCHANT", upcomingPaymentId = seed.id)

        val remainingIds = upcomingPayments.allPayments()
            .filter { it.status != com.demo.lib.storage.PaymentStatus.PAID }
            .map { it.id }
        assertTrue(seed.id !in remainingIds)
    }

    @Test
    fun `pay without upcomingPaymentId does not mark anything paid`() = runTest(testDispatcher) {
        val before = upcomingPayments.allPayments()
            .filter { it.status != com.demo.lib.storage.PaymentStatus.PAID }
            .size
        val vm = createViewModel()

        vm.pay("merchant-1", "100.00", "MERCHANT")

        val after = upcomingPayments.allPayments()
            .filter { it.status != com.demo.lib.storage.PaymentStatus.PAID }
            .size
        assertEquals(before, after)
    }
}
