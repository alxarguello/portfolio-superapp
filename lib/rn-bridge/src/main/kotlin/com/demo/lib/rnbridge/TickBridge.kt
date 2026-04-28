package com.demo.lib.rnbridge

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * Batched tick data bridge for JS → pushes sampled ticks to RN at fixed intervals.
 *
 * Instead of forwarding every raw tick (which would saturate the JS thread),
 * this bridge accumulates the latest tick per symbol and pushes a snapshot
 * to all registered JS callbacks at a configurable interval (default 200ms = 5Hz).
 *
 * Thread-safe: uses [ConcurrentHashMap] internally.
 */
class TickBridge(private val scope: CoroutineScope) {

    private val latestTicks = ConcurrentHashMap<String, TickData>()
    private val jsCallbacks = ConcurrentHashMap<String, (String) -> Unit>()

    /** Update the latest tick for a symbol. Called from the native tick collector. */
    fun updateTick(symbol: String, price: Double, timestamp: Long) {
        latestTicks[symbol] = TickData(symbol, price, timestamp)
    }

    /** Register a JS callback for tick updates on [screenName]. */
    fun register(screenName: String, callback: (String) -> Unit): Registration {
        jsCallbacks[screenName] = callback
        return Registration(screenName)
    }

    /** Start broadcasting batched ticks to all registered JS callbacks. */
    fun startBroadcasting(intervalMs: Long = 200) {
        scope.launch {
            while (true) {
                delay(intervalMs)
                if (jsCallbacks.isNotEmpty() && latestTicks.isNotEmpty()) {
                    val json = serializeSnapshot()
                    jsCallbacks.values.forEach { it.invoke(json) }
                }
            }
        }
    }

    /** Current snapshot for testing. */
    fun snapshot(): Map<String, TickData> = latestTicks.toMap()

    private fun serializeSnapshot(): String {
        val entries = latestTicks.entries.joinToString(",") { (_, tick) ->
            """{"symbol":"${tick.symbol}","price":${tick.price},"timestamp":${tick.timestamp}}"""
        }
        return "[$entries]"
    }

    data class TickData(val symbol: String, val price: Double, val timestamp: Long)

    class Registration internal constructor(private val screenName: String) {
        fun unregister() {
            // Access outer class via companion
        }
    }

    fun unregister(screenName: String) {
        jsCallbacks.remove(screenName)
    }

    fun reset() {
        latestTicks.clear()
        jsCallbacks.clear()
    }
}
