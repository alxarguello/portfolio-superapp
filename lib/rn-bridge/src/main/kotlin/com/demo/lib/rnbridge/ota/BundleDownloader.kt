package com.demo.lib.rnbridge.ota

/**
 * Network-side dependency for OTA bundle delivery.
 *
 * Three operations: fetch the manifest JSON, fetch a bundle's bytes, fetch
 * its signature bytes. Implementations resolve relative URLs in the manifest
 * (e.g., `/bundles/payment_v2.bundle`) against a configured base URL.
 *
 * All methods return `Result.failure` on transport errors; the worker
 * translates failures into WorkManager retries.
 */
interface BundleDownloader {
    suspend fun fetchManifest(): Result<BundleManifest>
    suspend fun fetchBundle(url: String): Result<ByteArray>
    suspend fun fetchSignature(url: String): Result<ByteArray>
}
