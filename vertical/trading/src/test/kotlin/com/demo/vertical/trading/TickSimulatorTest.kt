package com.demo.vertical.trading

import com.demo.vertical.trading.data.TickSimulator
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TickSimulatorTest {

    private val simulator = TickSimulator()

    @Test
    fun `emits ticks for all three symbols`() = runTest {
        val ticks = simulator.ticks().take(30).toList()
        val symbols = ticks.map { it.symbol }.toSet()
        assertEquals(setOf("DEMO", "SAPP", "ARCH"), symbols)
    }

    @Test
    fun `prices stay within bounded range`() = runTest {
        val ticks = simulator.ticks().take(300).toList()

        for (tick in ticks) {
            val seed = TickSimulator.SEED_STOCKS.first { it.first == tick.symbol }
            val initialPrice = seed.second
            assertTrue(tick.price >= initialPrice * 0.75, "${tick.symbol} price too low: ${tick.price}")
            assertTrue(tick.price <= initialPrice * 1.25, "${tick.symbol} price too high: ${tick.price}")
        }
    }

    @Test
    fun `emits interleaved symbols in round-robin`() = runTest {
        val ticks = simulator.ticks().take(9).toList()
        // First 3 should cover all symbols, next 3 same, etc.
        val firstThree = ticks.take(3).map { it.symbol }.toSet()
        assertEquals(3, firstThree.size, "First 3 ticks should be 3 different symbols")
    }

    @Test
    fun `timestamps are monotonically non-decreasing`() = runTest {
        val ticks = simulator.ticks().take(30).toList()
        for (i in 1 until ticks.size) {
            assertTrue(ticks[i].timestamp >= ticks[i - 1].timestamp)
        }
    }
}
