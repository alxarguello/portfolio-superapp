package com.demo.lib.flags

import kotlinx.coroutines.flow.Flow

/**
 * Feature flag evaluation abstraction.
 *
 * Implementations connect to flag management services (e.g., LaunchDarkly,
 * Firebase Remote Config). The demo uses [StubFeatureFlag] which is backed
 * by an in-memory map togglable from a debug settings screen.
 *
 * Usage: the shell checks flags before routing to a vertical. If a vertical's
 * flag is disabled, the shell shows a "temporarily unavailable" screen.
 *
 * Contract obligations:
 * - [isEnabled] must never throw — return [default] on any evaluation error.
 * - [observe] must emit the current value immediately and then on every change.
 * - Implementations must be thread-safe.
 */
interface FeatureFlag {
    /**
     * Synchronously evaluate a flag.
     *
     * @param key Flag identifier (e.g., "vertical.shop").
     * @param default Value returned if the flag is not found or evaluation fails.
     */
    fun isEnabled(key: String, default: Boolean = false): Boolean

    /**
     * Observe a flag's value reactively.
     *
     * Emits the current value immediately and re-emits on every change.
     * This allows Compose UI to recompose when a flag is toggled at runtime.
     */
    fun observe(key: String): Flow<Boolean>
}
