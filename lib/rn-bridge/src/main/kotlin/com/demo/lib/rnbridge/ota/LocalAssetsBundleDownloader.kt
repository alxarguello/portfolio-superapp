package com.demo.lib.rnbridge.ota

import android.content.Context
import kotlinx.serialization.json.Json
import java.io.IOException

/**
 * Self-contained OTA "downloader" that reads from the APK's `ota/` asset
 * directory instead of a network endpoint.
 *
 * The demo ships these files under `app/src/main/assets/ota/`:
 *   - `manifest.json`               — declares which bundles are available
 *   - `<bundleId>_v<version>.bundle`     — bundle payload(s)
 *   - `<bundleId>_v<version>.bundle.sig` — signature(s)
 *
 * Pointing OTA at on-device assets keeps the demo self-contained: every
 * step of the pipeline (manifest fetch → digest verify → signature verify
 * → atomic stage → version-store update → cold-start activation) runs
 * locally with zero network. Production swaps this binding for a
 * Ktor/OkHttp-backed `HttpBundleDownloader`; the [BundleDownloader]
 * interface is the seam.
 *
 * The manifest's `bundleUrl` and `signatureUrl` fields are interpreted as
 * paths relative to the assets root (e.g., `ota/payment_v2.bundle`).
 */
class LocalAssetsBundleDownloader(
    private val context: Context,
    private val manifestAssetPath: String = "ota/manifest.json",
    private val json: Json = Json { ignoreUnknownKeys = true },
) : BundleDownloader {

    override suspend fun fetchManifest(): Result<BundleManifest> = runCatching {
        val raw = readAsset(manifestAssetPath)
            ?: throw IOException("manifest asset not found: $manifestAssetPath")
        try {
            json.decodeFromString(BundleManifest.serializer(), String(raw, Charsets.UTF_8))
        } catch (e: Exception) {
            throw OtaManifestParseException("malformed manifest at $manifestAssetPath", e)
        }
    }

    override suspend fun fetchBundle(url: String): Result<ByteArray> = runCatching {
        readAsset(url) ?: throw IOException("bundle asset not found: $url")
    }

    override suspend fun fetchSignature(url: String): Result<ByteArray> = runCatching {
        readAsset(url) ?: throw IOException("signature asset not found: $url")
    }

    private fun readAsset(path: String): ByteArray? = try {
        context.assets.open(path).use { it.readBytes() }
    } catch (_: IOException) {
        null
    }
}
