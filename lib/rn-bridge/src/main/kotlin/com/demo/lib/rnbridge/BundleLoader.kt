package com.demo.lib.rnbridge

import android.content.Context
import com.demo.lib.rnbridge.ota.BundleVersionStore
import com.demo.lib.rnbridge.ota.SharedPreferencesBundleVersionStore
import java.io.File

/**
 * Resolves and manages React Native bundles.
 *
 * Bundle resolution order:
 * 1. Staged OTA bundle at `filesDir/bundles/<bundleId>.bundle`
 *    — only if the version store records a staged version AND the signature verifies
 *    against the public key embedded in [SignatureVerifier].
 * 2. APK asset fallback at `assets://bundles/<bundleId>.bundle`.
 *
 * Resolution is synchronous (called from `BundleLoader.resolveBundle` on
 * cold start, before any coroutine scope exists) — that is why the version
 * store exposes a synchronous [SharedPreferencesBundleVersionStore.snapshot]
 * read alongside the suspending [BundleVersionStore.stagedVersion].
 *
 * In production, this also creates and caches `ReactInstanceManager` per
 * bundle via the [ReactViewFactory]. The demo uses [StubReactViewFactory].
 *
 * Thread-safe singleton — use [getInstance] to obtain the instance.
 */
open class BundleLoader internal constructor(
    private val filesDir: File,
    private val signatureVerifier: SignatureVerifier = SignatureVerifier(),
    val viewFactory: ReactViewFactory = StubReactViewFactory(),
    private val versionSnapshot: () -> Map<String, Int> = { emptyMap() },
) {
    private val otaDir = File(filesDir, "bundles")

    /**
     * Resolve the bundle path for [bundleId].
     *
     * Returns the OTA path if a staged version is recorded, the OTA file
     * pair exists, and the signature verifies. Otherwise falls back to the
     * APK-embedded asset path. **Fail-closed:** any verification or read
     * failure routes back to the APK asset.
     */
    fun resolveBundle(bundleId: String): String {
        val stagedVersion = versionSnapshot()[bundleId]
        if (stagedVersion != null && stagedVersion > 0) {
            val otaBundle = File(otaDir, "$bundleId.bundle")
            val otaSignature = File(otaDir, "$bundleId.bundle.sig")
            if (otaBundle.exists() && otaSignature.exists() &&
                signatureVerifier.verify(otaBundle, otaSignature)) {
                return otaBundle.absolutePath
            }
        }
        return "assets://bundles/$bundleId.bundle"
    }

    /**
     * Return the active version for [bundleId]: the staged OTA version if
     * served, otherwise `null` to indicate the APK asset is being used.
     * Settings reads this for its per-vertical version display.
     */
    fun activeVersion(bundleId: String): Int? {
        val staged = versionSnapshot()[bundleId] ?: return null
        if (staged <= 0) return null
        val otaBundle = File(otaDir, "$bundleId.bundle")
        val otaSignature = File(otaDir, "$bundleId.bundle.sig")
        return if (otaBundle.exists() && otaSignature.exists() &&
            signatureVerifier.verify(otaBundle, otaSignature)) staged else null
    }

    /** Check if a verifiable OTA bundle is available for [bundleId]. */
    fun hasOtaBundle(bundleId: String): Boolean = activeVersion(bundleId) != null

    companion object {
        @Volatile
        private var instance: BundleLoader? = null

        fun getInstance(context: Context): BundleLoader =
            instance ?: synchronized(this) {
                instance ?: build(context).also { instance = it }
            }

        private fun build(context: Context): BundleLoader {
            val app = context.applicationContext
            val versionStore = SharedPreferencesBundleVersionStore(app)
            return BundleLoader(
                filesDir = app.filesDir,
                versionSnapshot = { versionStore.snapshot() },
            )
        }

        /** Replace the singleton for testing. */
        fun setInstance(loader: BundleLoader) {
            synchronized(this) { instance = loader }
        }

        /** Reset singleton (for tests). */
        fun resetInstance() {
            synchronized(this) { instance = null }
        }

        /** Create a BundleLoader for testing with a custom files directory. */
        fun createForTest(
            filesDir: File,
            signatureVerifier: SignatureVerifier = SignatureVerifier(),
            viewFactory: ReactViewFactory = StubReactViewFactory(),
            versionSnapshot: () -> Map<String, Int> = { emptyMap() },
        ): BundleLoader = BundleLoader(filesDir, signatureVerifier, viewFactory, versionSnapshot)
    }
}
