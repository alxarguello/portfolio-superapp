package com.demo.vertical.trading

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.demo.lib.storage.OperationState
import com.demo.test.FakeAppDataStore
import com.demo.vertical.trading.data.TickSimulator
import com.demo.vertical.trading.usecase.ExecuteTradeUseCase
import com.demo.vertical.trading.viewmodel.TradingEvent
import com.demo.vertical.trading.viewmodel.TradingUiState
import com.demo.vertical.trading.viewmodel.TradingViewModel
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
class TradingViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var fakeDataStore: FakeAppDataStore
    private lateinit var useCase: ExecuteTradeUseCase
    private val tickSimulator = TickSimulator()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        fakeDataStore = FakeAppDataStore()
        useCase = ExecuteTradeUseCase(fakeDataStore)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(savedState: SavedStateHandle = SavedStateHandle()): TradingViewModel =
        TradingViewModel(savedState, useCase, tickSimulator)

    @Test
    fun `initial state is Idle`() = runTest(testDispatcher) {
        assertEquals(TradingUiState.Idle, createViewModel().uiState.value)
    }

    @Test
    fun `executeTrade transitions to Pending`() = runTest(testDispatcher) {
        val vm = createViewModel()
        vm.executeTrade("DEMO", "BUY", 10.0)
        assertTrue(vm.uiState.value is TradingUiState.Pending)
    }

    @Test
    fun `executeTrade emits NavigateToConfirm event with symbol, side, quantity, and price`() = runTest(testDispatcher) {
        val vm = createViewModel()
        vm.events.test {
            vm.executeTrade("SAPP", "SELL", 5.0)
            val event = awaitItem()
            assertTrue(event is TradingEvent.NavigateToConfirm)
            event as TradingEvent.NavigateToConfirm
            assertEquals("SAPP", event.symbol)
            assertEquals("SELL", event.side)
            assertEquals(5.0, event.quantity)
            // Price is 0.0 here because settlePrice wasn't called in this unit test;
            // the real screen calls settlePrice on screen entry. The contract is that
            // price is always populated (placeholder 0.0 if settle hasn't run yet).
            assertEquals(0.0, event.price)
        }
    }

    @Test
    fun `onOperationStateChanged CONFIRMED transitions to Success`() = runTest(testDispatcher) {
        val vm = createViewModel()
        vm.executeTrade("DEMO", "BUY", 10.0)
        vm.onOperationStateChanged(OperationState.CONFIRMED)
        assertEquals(TradingUiState.Success, vm.uiState.value)
    }

    @Test
    fun `onOperationStateChanged FAILED transitions to Error`() = runTest(testDispatcher) {
        val vm = createViewModel()
        vm.executeTrade("DEMO", "BUY", 10.0)
        vm.onOperationStateChanged(OperationState.FAILED)
        assertTrue(vm.uiState.value is TradingUiState.Error)
    }

    @Test
    fun `SavedStateHandle preserves symbol and side`() = runTest(testDispatcher) {
        val savedState = SavedStateHandle()
        val vm1 = TradingViewModel(savedState, useCase, tickSimulator)
        vm1.symbol = "ARCH"
        vm1.side = "SELL"
        vm1.quantity = "5"

        val vm2 = TradingViewModel(savedState, useCase, tickSimulator)
        assertEquals("ARCH", vm2.symbol)
        assertEquals("SELL", vm2.side)
        assertEquals("5", vm2.quantity)
    }
}
