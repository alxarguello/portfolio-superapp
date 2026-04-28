package com.demo.lib.rnbridge.ota

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Persists the version of each successfully-staged OTA bundle.
 *
 * Reads at cold start by [com.demo.lib.rnbridge.BundleLoader] to decide
 * whether to serve the OTA bundle or the APK asset. Writes happen at the
 * end of [BundleUpdateService.runUpdate] after signature verification
 * succeeds and the bundle is moved to its final location.
 *
 * Production impl is backed by SharedPreferences (or DataStore) — see
 * [SharedPreferencesBundleVersionStore]. Tests use [InMemoryBundleVersionStore].
 */
interface BundleVersionStore {
    /** Currently staged OTA version for [bundleId], or `null` if none. */
    suspend fun stagedVersion(bundleId: String): Int?

    /** Persist [version] as the staged OTA version for [bundleId]. */
    suspend fun setStagedVersion(bundleId: String, version: Int)

    /** Remove the staged version for [bundleId] (e.g., after deletion / rollback). */
    suspend fun clear(bundleId: String)

    /** Observe all staged versions; used by Settings to display per-vertical bundle versions. */
    fun observeAll(): Flow<Map<String, Int>>
}

/** In-memory store for tests. Thread-safe via [MutableStateFlow]. */
class InMemoryBundleVersionStore : BundleVersionStore {
    private val versions = MutableStateFlow<Map<String, Int>>(emptyMap())

    override suspend fun stagedVersion(bundleId: String): Int? = versions.value[bundleId]

    override suspend fun setStagedVersion(bundleId: String, version: Int) {
        versions.update { it + (bundleId to version) }
    }

    override suspend fun clear(bundleId: String) {
        versions.update { it - bundleId }
    }

    override fun observeAll(): Flow<Map<String, Int>> = versions.asStateFlow()
}
