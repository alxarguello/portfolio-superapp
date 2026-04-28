package com.demo.lib.flags

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * In-memory feature flag implementation for the demo app.
 *
 * All flags default to enabled. Flags can be toggled at runtime via
 * [setEnabled] (e.g., from a debug settings screen). In production,
 * this would be replaced by a LaunchDarkly or Firebase Remote Config
 * implementation bound via Hilt `@Binds`.
 */
class StubFeatureFlag : FeatureFlag {
    private val flags = MutableStateFlow<Map<String, Boolean>>(emptyMap())

    override fun isEnabled(key: String, default: Boolean): Boolean =
        flags.value[key] ?: default

    override fun observe(key: String): Flow<Boolean> =
        flags.map { it[key] ?: true }

    /** Set a flag value at runtime. Used by debug settings and tests. */
    fun setEnabled(key: String, enabled: Boolean) {
        flags.value = flags.value + (key to enabled)
    }
}
