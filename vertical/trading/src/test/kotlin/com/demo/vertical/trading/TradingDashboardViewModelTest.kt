package com.demo.vertical.trading

import app.cash.turbine.test
import com.demo.vertical.trading.data.StockTick
import com.demo.vertical.trading.data.TickSimulator
import com.demo.vertical.trading.data.TradingPosition
import com.demo.vertical.trading.usecase.LoadPortfolioUseCase
import com.demo.vertical.trading.viewmodel.TradingDashboardUiState
import com.demo.vertical.trading.viewmodel.TradingDashboardViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/**
 * Tests for [TradingDashboardViewModel] — the VM that aggregates
 * `List<TradingPosition>` from [LoadPortfolioUseCase] into a UiState
 * (totalValue, totalGainLoss).
 *
 * The real `LoadPortfolioUseCase.observe()` applies `sample(5_000)` for the
 * backpressure demo, which makes synchronous unit testing impractical
 * (the sample window is real-time on non-test schedulers and the use case
 * doesn't expose a hook to bypass it). The use case's `observe()` is
 * therefore `open` so tests can substitute a `Flow<List<TradingPosition>>`
 * driven by a `MutableStateFlow` and exercise the VM's pure aggregation
 * logic deterministically.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TradingDashboardViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterEach
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `Ready state aggregates positions at averageCost when prices match`() = runTest(testDispatcher) {
        val positions = listOf(
            TradingPosition("DEMO", "DemoTech", 10.0, 145.00, 145.00),
            TradingPosition("SAPP", "SuperApp", 25.0, 72.00, 72.00),
            TradingPosition("ARCH", "ArchDesign", 5.0, 210.00, 210.00),
        )
        val vm = TradingDashboardViewModel(FakeLoadPortfolioUseCase(positions))

        vm.uiState.test {
            val ready = awaitReady(this)
            assertEquals(3, ready.positions.size)
            // totalValue = sum(quantity * currentPrice)
            assertEquals(10.0 * 145.00 + 25.0 * 72.00 + 5.0 * 210.00, ready.totalValue, 0.001)
            // totalGainLoss = 0 when currentPrice == averageCost
            assertEquals(0.0, ready.totalGainLoss, 0.001)
        }
    }

    @Test
    fun `Ready state reflects price gain or loss against averageCost`() = runTest(testDispatcher) {
        val positions = listOf(
            TradingPosition("DEMO", "DemoTech", 10.0, averageCost = 145.00, currentPrice = 200.00),
            TradingPosition("SAPP", "SuperApp", 25.0, averageCost = 72.00, currentPrice = 100.00),
            TradingPosition("ARCH", "ArchDesign", 5.0, averageCost = 210.00, currentPrice = 250.00),
        )
        val vm = TradingDashboardViewModel(FakeLoadPortfolioUseCase(positions))

        vm.uiState.test {
            val ready = awaitReady(this)

            val expectedTotal = 10.0 * 200.00 + 25.0 * 100.00 + 5.0 * 250.00
            assertEquals(expectedTotal, ready.totalValue, 0.001)

            val expectedGainLoss = (200.00 - 145.00) * 10.0 +
                (100.00 - 72.00) * 25.0 +
                (250.00 - 210.00) * 5.0
            assertEquals(expectedGainLoss, ready.totalGainLoss, 0.001)
        }
    }

    @Test
    fun `Loading is the initial state when upstream has not emitted`() = runTest(testDispatcher) {
        // observe() returns a flow that never emits → stateIn keeps the initial Loading.
        val vm = TradingDashboardViewModel(NeverEmittingUseCase)

        assertEquals(TradingDashboardUiState.Loading, vm.uiState.value)
    }

    @Test
    fun `Error state surfaces upstream exception message`() = runTest(testDispatcher) {
        val vm = TradingDashboardViewModel(ThrowingUseCase("boom"))

        vm.uiState.test {
            var item = awaitItem()
            while (item is TradingDashboardUiState.Loading) item = awaitItem()
            assertTrue(item is TradingDashboardUiState.Error, "expected Error but got $item")
            assertEquals("boom", (item as TradingDashboardUiState.Error).message)
        }
    }

    private suspend fun awaitReady(turbine: app.cash.turbine.ReceiveTurbine<TradingDashboardUiState>): TradingDashboardUiState.Ready {
        var item = turbine.awaitItem()
        while (item is TradingDashboardUiState.Loading) item = turbine.awaitItem()
        assertTrue(item is TradingDashboardUiState.Ready, "expected Ready but got $item")
        return item as TradingDashboardUiState.Ready
    }
}

/** Use case backed by a MutableStateFlow so tests can drive emissions. */
private class FakeLoadPortfolioUseCase(initial: List<TradingPosition>) :
    LoadPortfolioUseCase(SilentTickSimulator) {
    private val state = MutableStateFlow(initial)
    override fun observe(): Flow<List<TradingPosition>> = state.asStateFlow()
}

private object NeverEmittingUseCase : LoadPortfolioUseCase(SilentTickSimulator) {
    override fun observe(): Flow<List<TradingPosition>> = emptyFlow()
}

private class ThrowingUseCase(private val message: String) :
    LoadPortfolioUseCase(SilentTickSimulator) {
    override fun observe(): Flow<List<TradingPosition>> = kotlinx.coroutines.flow.flow {
        throw RuntimeException(message)
    }
}

/** Tick simulator that never emits — only used to satisfy LoadPortfolioUseCase's constructor. */
private object SilentTickSimulator : TickSimulator() {
    override fun ticks(): Flow<StockTick> = emptyFlow()
}
