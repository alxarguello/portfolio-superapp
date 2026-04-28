package com.demo.test

import com.demo.lib.flags.FeatureFlag
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * In-memory [FeatureFlag] implementation for tests.
 *
 * All flags default to enabled. Use [enable] / [disable] to control
 * flag state during test execution.
 */
class FakeFeatureFlag : FeatureFlag {
    private val flags = MutableStateFlow<Map<String, Boolean>>(emptyMap())

    override fun isEnabled(key: String, default: Boolean): Boolean =
        flags.value[key] ?: default

    override fun observe(key: String): Flow<Boolean> =
        flags.map { it[key] ?: true }

    /** Enable a flag. */
    fun enable(key: String) {
        flags.value = flags.value + (key to true)
    }

    /** Disable a flag. */
    fun disable(key: String) {
        flags.value = flags.value + (key to false)
    }

    /** Reset all flags to their defaults. */
    fun reset() {
        flags.value = emptyMap()
    }
}
