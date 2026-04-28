package com.demo.vertical.trading.usecase

import com.demo.vertical.trading.data.StockTick
import com.demo.vertical.trading.data.TickSimulator
import com.demo.vertical.trading.data.TradingPosition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.flow.scan
import javax.inject.Inject

open class LoadPortfolioUseCase @Inject constructor(
    private val tickSimulator: TickSimulator,
) {
    private val holdings = MutableStateFlow(SEED_HOLDINGS)

    /**
     * Observe portfolio positions with live prices.
     * Applies backpressure: `conflate() + scan() + sample(5000ms)`.
     *
     * `open` so tests can substitute a controllable flow without going
     * through the real `sample(5_000)` window — which uses real time on
     * non-test schedulers and is impractical to synchronize against in
     * unit tests.
     */
    open fun observe(): Flow<List<TradingPosition>> {
        val latestTicks = tickSimulator.ticks()
            .conflate()
            .scan(emptyMap<String, StockTick>()) { acc, tick -> acc + (tick.symbol to tick) }
            .sample(5_000) // 1 UI update per 5 seconds — backpressure demo

        return combine(holdings, latestTicks) { positions, ticks ->
            positions.map { pos ->
                val tick = ticks[pos.symbol]
                pos.copy(currentPrice = tick?.price ?: pos.averageCost)
            }
        }
    }

    fun updateHoldings(symbol: String, quantityDelta: Double) {
        holdings.value = holdings.value.map { pos ->
            if (pos.symbol == symbol) pos.copy(quantity = pos.quantity + quantityDelta) else pos
        }
    }

    companion object {
        private val SEED_HOLDINGS = listOf(
            TradingPosition("DEMO", "DemoTech Inc.", 10.0, 145.00, 150.00),
            TradingPosition("SAPP", "SuperApp Corp.", 25.0, 72.00, 75.50),
            TradingPosition("ARCH", "ArchDesign Ltd.", 5.0, 210.00, 220.00),
        )
    }
}
