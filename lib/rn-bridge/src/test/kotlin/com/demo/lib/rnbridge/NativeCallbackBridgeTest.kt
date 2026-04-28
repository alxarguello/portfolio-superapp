package com.demo.lib.rnbridge

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class NativeCallbackBridgeTest {

    @AfterEach
    fun tearDown() {
        NativeCallbackBridge.reset()
    }

    @Test
    fun `registered callback receives emitted events`() {
        var received: String? = null
        NativeCallbackBridge.register("TestScreen") { received = it }

        NativeCallbackBridge.emit("TestScreen", "confirmed")

        assertEquals("confirmed", received)
    }

    @Test
    fun `emit to unregistered screen is silently dropped`() {
        // Should not throw
        NativeCallbackBridge.emit("NoSuchScreen", "event")
    }

    @Test
    fun `unregister removes the callback`() {
        var received: String? = null
        val reg = NativeCallbackBridge.register("TestScreen") { received = it }

        reg.unregister()
        NativeCallbackBridge.emit("TestScreen", "should-not-arrive")

        assertNull(received)
    }

    @Test
    fun `multiple screens have independent callbacks`() {
        val events = mutableListOf<String>()
        NativeCallbackBridge.register("ScreenA") { events.add("A:$it") }
        NativeCallbackBridge.register("ScreenB") { events.add("B:$it") }

        NativeCallbackBridge.emit("ScreenA", "ping")
        NativeCallbackBridge.emit("ScreenB", "pong")

        assertEquals(listOf("A:ping", "B:pong"), events)
    }
}
