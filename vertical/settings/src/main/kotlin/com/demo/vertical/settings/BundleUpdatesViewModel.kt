package com.demo.vertical.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.demo.lib.rnbridge.ota.BundleUpdateService
import com.demo.lib.rnbridge.ota.BundleVersionStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Drives the BundleUpdates screen.
 *
 * `stagedVersions` reflects the [BundleVersionStore] (persisted across
 * launches via SharedPreferences). It does NOT imply the user is currently
 * seeing that version in their RN screens — `BundleLoader` only swaps the
 * served bundle on cold start, so a staged-but-not-active mismatch is
 * normal between staging and the next launch.
 *
 * "Check for updates" runs `BundleUpdateService.runUpdate()` directly in
 * `viewModelScope`. The pipeline reads from on-device assets, so there is
 * no transport / WorkManager / retry concern — the result is available
 * within a frame or two and surfaced via [lastOutcome]. Production wraps
 * this in a WorkManager-scheduled background path; that's deferred as an
 * explicit hardening item rather than included in the demo.
 */
@HiltViewModel
class BundleUpdatesViewModel @Inject constructor(
    private val service: BundleUpdateService,
    versionStore: BundleVersionStore,
) : ViewModel() {

    val knownBundles: List<String> = listOf("sendmoney", "payment", "shop", "trading")

    val stagedVersions: StateFlow<Map<String, Int>> = versionStore.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private val _lastOutcome = MutableStateFlow<LastOutcome?>(null)
    val lastOutcome: StateFlow<LastOutcome?> = _lastOutcome.asStateFlow()

    private val _isChecking = MutableStateFlow(false)
    val isChecking: StateFlow<Boolean> = _isChecking.asStateFlow()

    fun checkForUpdates() {
        if (_isChecking.value) return
        _isChecking.value = true
        viewModelScope.launch {
            val outcome = service.runUpdate()
            _lastOutcome.value = LastOutcome(
                timestamp = System.currentTimeMillis(),
                summary = summarize(outcome),
            )
            _isChecking.value = false
        }
    }

    fun displayName(bundleId: String): String = when (bundleId) {
        "sendmoney" -> "Send Money"
        "payment" -> "Payment"
        "shop" -> "Shop"
        "trading" -> "Trading"
        else -> bundleId.replaceFirstChar { it.uppercase() }
    }

    data class LastOutcome(val timestamp: Long, val summary: String)

    private fun summarize(outcome: BundleUpdateService.Outcome): String = when (outcome) {
        is BundleUpdateService.Outcome.Success -> when {
            outcome.staged.isNotEmpty() -> "Staged ${outcome.staged.size} bundle(s): " +
                outcome.staged.joinToString { "${it.bundleId} v${it.version}" }
            outcome.upToDate.isNotEmpty() -> "All ${outcome.upToDate.size} bundle(s) already up to date"
            else -> "No bundles in manifest"
        }
        is BundleUpdateService.Outcome.PartialFailure -> {
            val stagedPart = if (outcome.staged.isEmpty()) "" else
                "Staged ${outcome.staged.size}: ${outcome.staged.joinToString { "${it.bundleId} v${it.version}" }}. "
            val failedPart = "Failed ${outcome.failed.size}: " +
                outcome.failed.joinToString { "${it.bundleId} (${it.reason})" }
            stagedPart + failedPart
        }
        BundleUpdateService.Outcome.Retry -> "Manifest fetch failed (transport) — will retry"
        BundleUpdateService.Outcome.Failure -> "Manifest malformed — won't retry"
    }
}
