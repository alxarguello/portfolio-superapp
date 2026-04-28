package com.demo.vertical.sendmoney

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.demo.lib.storage.OperationState
import com.demo.test.FakeAppDataStore
import com.demo.vertical.sendmoney.usecase.SendMoneyUseCase
import com.demo.vertical.sendmoney.viewmodel.SendMoneyEvent
import com.demo.vertical.sendmoney.viewmodel.SendMoneyUiState
import com.demo.vertical.sendmoney.viewmodel.SendMoneyViewModel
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
class SendMoneyViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var fakeDataStore: FakeAppDataStore
    private lateinit var useCase: SendMoneyUseCase

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        fakeDataStore = FakeAppDataStore()
        useCase = SendMoneyUseCase(fakeDataStore)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(savedState: SavedStateHandle = SavedStateHandle()): SendMoneyViewModel =
        SendMoneyViewModel(savedState, useCase, fakeDataStore)

    @Test
    fun `initial state is Idle`() = runTest(testDispatcher) {
        val vm = createViewModel()
        assertEquals(SendMoneyUiState.Idle, vm.uiState.value)
    }

    @Test
    fun `send transitions to Pending`() = runTest(testDispatcher) {
        val vm = createViewModel()
        vm.send("alice@demo.com", "100.00", "EMAIL")

        val state = vm.uiState.value
        assertTrue(state is SendMoneyUiState.Pending, "Expected Pending but got $state")
    }

    @Test
    fun `send emits NavigateToConfirm event with recipient, amount, and method`() = runTest(testDispatcher) {
        val vm = createViewModel()

        vm.events.test {
            vm.send("alice@demo.com", "100.00", "EMAIL")
            val event = awaitItem()
            assertTrue(event is SendMoneyEvent.NavigateToConfirm)
            event as SendMoneyEvent.NavigateToConfirm
            assertEquals("alice@demo.com", event.recipient)
            assertEquals("100.00", event.amount)
            assertEquals("EMAIL", event.method)
        }
    }

    @Test
    fun `onOperationStateChanged CONFIRMED transitions to Success`() = runTest(testDispatcher) {
        val vm = createViewModel()
        vm.send("alice@demo.com", "100.00", "EMAIL")
        assertTrue(vm.uiState.value is SendMoneyUiState.Pending)

        vm.onOperationStateChanged(OperationState.CONFIRMED)

        assertEquals(SendMoneyUiState.Success, vm.uiState.value)
    }

    @Test
    fun `onOperationStateChanged FAILED transitions to Error`() = runTest(testDispatcher) {
        val vm = createViewModel()
        vm.send("alice@demo.com", "100.00", "EMAIL")
        assertTrue(vm.uiState.value is SendMoneyUiState.Pending)

        vm.onOperationStateChanged(OperationState.FAILED)

        val state = vm.uiState.value
        assertTrue(state is SendMoneyUiState.Error, "Expected Error but got $state")
    }

    @Test
    fun `SavedStateHandle preserves email across process death`() = runTest(testDispatcher) {
        val savedState = SavedStateHandle()
        val vm1 = SendMoneyViewModel(savedState, useCase, fakeDataStore)
        vm1.recipientEmail = "alice@demo.com"
        vm1.amount = "50.00"

        val vm2 = SendMoneyViewModel(savedState, useCase, fakeDataStore)
        assertEquals("alice@demo.com", vm2.recipientEmail)
        assertEquals("50.00", vm2.amount)
    }
}
