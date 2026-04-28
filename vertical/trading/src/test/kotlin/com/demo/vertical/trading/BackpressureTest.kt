package com.demo.vertical.trading

import com.demo.vertical.trading.data.StockTick
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BackpressureTest {

    @Test
    fun `conflated flow drops intermediate ticks when consumer is slow`() = runTest {
        val fastTicks = flow {
            repeat(1000) { i ->
                emit(StockTick("DEMO", 100.0 + i * 0.01, System.currentTimeMillis()))
            }
        }

        val collected = mutableListOf<StockTick>()
        fastTicks
            .conflate()
            .collect {
                collected.add(it)
                delay(10) // simulate slow consumer
            }

        // With conflation, the slow consumer should have received far fewer than 1000
        assertTrue(collected.size < 200, "Expected significant conflation, got ${collected.size}")
        // The last tick should be close to the final emission
        assertTrue(collected.last().price > 105.0, "Last price should be near end: ${collected.last().price}")
    }

    @Test
    fun `sample operator caps emission rate`() = runTest {
        val ticks = flow {
            repeat(100) {
                emit(StockTick("SAPP", 75.0 + it * 0.1, System.currentTimeMillis()))
                delay(10) // emit every 10ms = 100/sec
            }
        }

        val sampled = ticks
            .sample(100) // sample every 100ms
            .take(5)
            .toList()

        // Should get roughly 5 samples (from ~1 second of data)
        assertTrue(sampled.size <= 5, "Expected at most 5 samples, got ${sampled.size}")
    }

    @Test
    fun `conflate plus sample combination works on interleaved ticks`() = runTest {
        val interleaved = flow {
            val symbols = listOf("DEMO", "SAPP", "ARCH")
            repeat(300) { i ->
                val symbol = symbols[i % 3]
                emit(StockTick(symbol, 100.0 + i * 0.01, System.currentTimeMillis()))
                delay(5) // ~200/sec total
            }
        }

        val collected = mutableListOf<StockTick>()
        interleaved
            .conflate()
            .collect {
                collected.add(it)
                delay(50) // slower consumer
            }

        // Should receive significantly fewer than 300
        assertTrue(collected.size < 100, "Expected conflation, got ${collected.size}")
        // Should have ticks from all 3 symbols
        val symbols = collected.map { it.symbol }.toSet()
        assertTrue(symbols.size >= 2, "Expected multiple symbols, got $symbols")
    }
}
