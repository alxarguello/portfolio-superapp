package com.demo.lib.rnbridge.ota

import kotlinx.serialization.Serializable

/**
 * OTA bundle manifest served at `/bundles/manifest.json`.
 *
 * The server publishes one entry per available bundle. The client compares
 * each entry's [BundleEntry.version] against its own staged version and
 * downloads only the bundles whose version is strictly newer.
 *
 * `bundleUrl` and `signatureUrl` are absolute paths relative to the bundle
 * service host; `BundleDownloader` resolves them against the configured base.
 */
@Serializable
data class BundleManifest(
    val bundles: Map<String, BundleEntry>,
) {
    @Serializable
    data class BundleEntry(
        val bundleId: String,
        val version: Int,
        val bundleUrl: String,
        val signatureUrl: String,
        /** SHA-256 of the bundle bytes, hex lowercase. Defends against partial downloads / proxy corruption before signature verification runs. */
        val sha256: String,
    )
}
