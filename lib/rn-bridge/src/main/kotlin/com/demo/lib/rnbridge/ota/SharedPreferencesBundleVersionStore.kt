package com.demo.lib.rnbridge.ota

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Production [BundleVersionStore] backed by SharedPreferences. Lighter than
 * DataStore-Proto for the OTA case (a flat `bundleId → version` map) and
 * synchronously readable on cold start, which matches how
 * [com.demo.lib.rnbridge.BundleLoader] resolves bundles before the first
 * coroutine scope is established.
 */
class SharedPreferencesBundleVersionStore(context: Context) : BundleVersionStore {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val state = MutableStateFlow(currentSnapshot())

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        state.value = currentSnapshot()
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    override suspend fun stagedVersion(bundleId: String): Int? = withContext(Dispatchers.IO) {
        if (prefs.contains(bundleId)) prefs.getInt(bundleId, 0).takeIf { it > 0 } else null
    }

    override suspend fun setStagedVersion(bundleId: String, version: Int) = withContext(Dispatchers.IO) {
        prefs.edit().putInt(bundleId, version).apply()
    }

    override suspend fun clear(bundleId: String) = withContext(Dispatchers.IO) {
        prefs.edit().remove(bundleId).apply()
    }

    override fun observeAll() = state.asStateFlow()

    /** Synchronous snapshot for cold-start reads from [BundleLoader]. */
    fun snapshot(): Map<String, Int> = state.value

    private fun currentSnapshot(): Map<String, Int> =
        prefs.all.mapNotNull { (k, v) -> if (v is Int) k to v else null }.toMap()

    companion object {
        private const val PREFS_NAME = "superapp_ota_versions"
    }
}
