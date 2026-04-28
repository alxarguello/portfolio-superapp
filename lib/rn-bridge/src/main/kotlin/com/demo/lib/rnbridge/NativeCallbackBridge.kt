package com.demo.lib.rnbridge

import java.util.concurrent.ConcurrentHashMap

/**
 * Callback bridge for JS → Native communication.
 *
 * React Native screens call `NativeCallbackBridge.emit(screenName, event)`
 * from JS. The native side registers listeners per screen name via [register].
 *
 * Lifecycle:
 * 1. [ReactNativeScreen] calls [register] in `DisposableEffect`
 * 2. JS emits events via the bridge
 * 3. [ReactNativeScreen] calls [Registration.unregister] in `onDispose`
 *
 * Thread-safe: uses [ConcurrentHashMap] internally.
 */
object NativeCallbackBridge {

    private val listeners = ConcurrentHashMap<String, (String) -> Unit>()

    /**
     * Register a callback for events from [screenName].
     *
     * @return A [Registration] handle to unregister the callback.
     */
    fun register(screenName: String, callback: (String) -> Unit): Registration {
        listeners[screenName] = callback
        return Registration(screenName)
    }

    /**
     * Emit an event from JS to the registered native callback.
     *
     * Called by the React Native bridge module. If no listener is registered
     * for [screenName], the event is silently dropped.
     */
    fun emit(screenName: String, event: String) {
        listeners[screenName]?.invoke(event)
    }

    /** Handle for unregistering a callback. */
    class Registration internal constructor(private val screenName: String) {
        fun unregister() {
            listeners.remove(screenName)
        }
    }

    /** Reset all registrations (for tests). */
    fun reset() {
        listeners.clear()
    }
}
