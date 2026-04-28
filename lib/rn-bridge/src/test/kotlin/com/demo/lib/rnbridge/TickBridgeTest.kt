package com.demo.lib.rnbridge

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TickBridgeTest {

    @Test
    fun `updateTick stores latest tick per symbol`() {
        val bridge = TickBridge(kotlinx.coroutines.GlobalScope)
        bridge.updateTick("DEMO", 150.0, 1000L)
        bridge.updateTick("SAPP", 75.0, 1001L)
        bridge.updateTick("DEMO", 151.0, 1002L)

        val snapshot = bridge.snapshot()
        assertEquals(2, snapshot.size)
        assertEquals(151.0, snapshot["DEMO"]?.price)
        assertEquals(75.0, snapshot["SAPP"]?.price)
    }

    @Test
    fun `registered callback receives broadcasts`() = runTest {
        val bridge = TickBridge(backgroundScope)
        val received = mutableListOf<String>()
        bridge.register("TestScreen") { received.add(it) }
        bridge.updateTick("DEMO", 150.0, 1000L)
        bridge.startBroadcasting(intervalMs = 200)

        advanceTimeBy(1100)

        assertTrue(received.size in 4..6, "Expected ~5 broadcasts, got ${received.size}")
    }

    @Test
    fun `broadcast contains JSON with tick data`() = runTest {
        val bridge = TickBridge(backgroundScope)
        var lastJson = ""
        bridge.register("TestScreen") { lastJson = it }
        bridge.updateTick("DEMO", 150.25, 1000L)
        bridge.startBroadcasting(intervalMs = 100)

        advanceTimeBy(150)

        assertTrue(lastJson.contains("DEMO"), "JSON should contain symbol")
        assertTrue(lastJson.contains("150.25"), "JSON should contain price")
    }

    @Test
    fun `unregister stops callbacks for that screen`() = runTest {
        val bridge = TickBridge(backgroundScope)
        var count = 0
        bridge.register("TestScreen") { count++ }
        bridge.updateTick("DEMO", 150.0, 1000L)
        bridge.startBroadcasting(intervalMs = 100)

        advanceTimeBy(350)
        val countBefore = count

        bridge.unregister("TestScreen")
        advanceTimeBy(500)

        assertEquals(countBefore, count, "Should stop receiving after unregister")
    }
}
