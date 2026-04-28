package com.demo.vertical.trading.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/**
 * High-frequency stock tick simulator.
 *
 * Emits [StockTick] at ~60/sec (3 symbols × 20Hz each) using a random walk
 * with bounded ±20% drift and slight upward bias. This simulates a real
 * WebSocket feed where all symbols arrive on a single interleaved channel.
 *
 * Downstream consumers MUST apply backpressure operators (`conflate()`,
 * `sample()`) — collecting this raw flow in a UI context will drop frames.
 */
@Singleton
open class TickSimulator @Inject constructor() {

    open fun ticks(): Flow<StockTick> = flow {
        val prices = SEED_STOCKS.associate { it.first to it.second }.toMutableMap()
        while (true) {
            for ((symbol, currentPrice) in prices) {
                val delta = (Random.nextDouble() - 0.48) * 0.50 // slight upward bias
                val initialPrice = SEED_STOCKS.first { it.first == symbol }.second
                val newPrice = (currentPrice + delta).coerceIn(
                    initialPrice * 0.80,
                    initialPrice * 1.20,
                )
                prices[symbol] = newPrice
                emit(StockTick(symbol, newPrice, System.currentTimeMillis()))
            }
            delay(50) // ~60 ticks/sec total
        }
    }.flowOn(Dispatchers.Default)

    companion object {
        val SEED_STOCKS = listOf(
            Triple("DEMO", 150.00, "DemoTech Inc."),
            Triple("SAPP", 75.50, "SuperApp Corp."),
            Triple("ARCH", 220.00, "ArchDesign Ltd."),
        )
    }
}
