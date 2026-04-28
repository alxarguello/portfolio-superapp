package com.demo.lib.rnbridge.ota

import com.demo.lib.rnbridge.SignatureVerifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/**
 * Pure-logic OTA update pipeline. Stateless; safe to call from any context.
 *
 * Lives behind [BundleUpdateWorker] (CoroutineWorker wrapper) and the
 * "Check for updates" Settings affordance. Splitting the worker concern
 * from the pipeline lets tests construct this directly with fake deps,
 * and lets non-WorkManager call sites (Settings button, dev-loop scripts)
 * trigger updates without juggling `WorkerParameters`.
 *
 * The pipeline per bundle:
 *   1. Compare manifest version to current staged version.
 *   2. If newer, download bundle + signature bytes.
 *   3. Verify SHA-256 against the manifest's declared digest.
 *   4. Write to a temp path under the OTA dir.
 *   5. Verify the RSA signature against the temp bundle.
 *   6. Atomic rename to the final path; rename signature alongside.
 *   7. Update the version store.
 *
 * If any step fails for a bundle, that bundle is skipped (no partial state)
 * and the pipeline continues with the next. The overall outcome is:
 *   - [Outcome.Success]   — manifest fetched; every bundle either up-to-date or successfully staged
 *   - [Outcome.PartialFailure] — manifest fetched; one or more bundles failed but at least one staged or all were up-to-date
 *   - [Outcome.Retry]     — manifest fetch itself failed (transport error)
 *   - [Outcome.Failure]   — manifest fetch returned malformed data (permanent)
 */
class BundleUpdateService(
    private val downloader: BundleDownloader,
    private val verifier: SignatureVerifier,
    private val versionStore: BundleVersionStore,
    /** Directory where verified OTA bundles land. Typically `Context.filesDir/bundles`. */
    private val otaDir: File,
) {

    sealed interface Outcome {
        data class Success(val staged: List<StagedBundle>, val upToDate: List<String>) : Outcome
        data class PartialFailure(val staged: List<StagedBundle>, val failed: List<FailedBundle>) : Outcome
        data object Retry : Outcome
        data object Failure : Outcome
    }

    data class StagedBundle(val bundleId: String, val version: Int)
    data class FailedBundle(val bundleId: String, val reason: String)

    suspend fun runUpdate(): Outcome = withContext(Dispatchers.IO) {
        otaDir.mkdirs()
        val manifestResult = downloader.fetchManifest()
        val manifest = manifestResult.getOrElse {
            // Distinguish transport failure (retry) from malformed payload (give up)
            return@withContext if (it is OtaManifestParseException) Outcome.Failure else Outcome.Retry
        }

        val staged = mutableListOf<StagedBundle>()
        val failed = mutableListOf<FailedBundle>()
        val upToDate = mutableListOf<String>()

        for ((bundleId, entry) in manifest.bundles) {
            val current = versionStore.stagedVersion(bundleId) ?: 0
            if (entry.version <= current) {
                upToDate.add(bundleId)
                continue
            }

            val result = stageBundle(bundleId, entry)
            when (result) {
                is StageResult.Ok -> staged.add(StagedBundle(bundleId, entry.version))
                is StageResult.Err -> failed.add(FailedBundle(bundleId, result.reason))
            }
        }

        when {
            failed.isEmpty() -> Outcome.Success(staged, upToDate)
            else -> Outcome.PartialFailure(staged, failed)
        }
    }

    private sealed interface StageResult {
        data object Ok : StageResult
        data class Err(val reason: String) : StageResult
    }

    private suspend fun stageBundle(bundleId: String, entry: BundleManifest.BundleEntry): StageResult {
        val bundleBytes = downloader.fetchBundle(entry.bundleUrl).getOrElse {
            return StageResult.Err("download-bundle: ${it.message}")
        }
        val signatureBytes = downloader.fetchSignature(entry.signatureUrl).getOrElse {
            return StageResult.Err("download-signature: ${it.message}")
        }

        val computedSha = sha256Hex(bundleBytes)
        if (!computedSha.equals(entry.sha256, ignoreCase = true)) {
            return StageResult.Err("sha256-mismatch: expected=${entry.sha256} got=$computedSha")
        }

        val tempBundle = File(otaDir, "$bundleId.bundle.tmp")
        val tempSig = File(otaDir, "$bundleId.bundle.sig.tmp")
        try {
            tempBundle.writeBytes(bundleBytes)
            tempSig.writeBytes(signatureBytes)

            if (!verifier.verify(tempBundle, tempSig)) {
                return StageResult.Err("signature-invalid")
            }

            // Atomic-ish rename. On the same filesystem this is atomic on POSIX;
            // a partial stage (bundle moved but sig not yet) is recoverable on
            // next boot because BundleLoader requires both files plus a valid sig.
            val finalBundle = File(otaDir, "$bundleId.bundle")
            val finalSig = File(otaDir, "$bundleId.bundle.sig")
            if (!tempBundle.renameTo(finalBundle)) {
                return StageResult.Err("rename-bundle-failed")
            }
            if (!tempSig.renameTo(finalSig)) {
                // Bundle is in place but sig isn't; clean up so next boot
                // doesn't see a verifiable-against-stale-sig file.
                finalBundle.delete()
                return StageResult.Err("rename-sig-failed")
            }

            versionStore.setStagedVersion(bundleId, entry.version)
            return StageResult.Ok
        } finally {
            // Clean up temps in case any path bailed before rename
            tempBundle.delete()
            tempSig.delete()
        }
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(bytes)
        return buildString(digest.size * 2) {
            for (b in digest) {
                val v = b.toInt() and 0xFF
                if (v < 16) append('0')
                append(v.toString(16))
            }
        }
    }
}

/** Thrown by a [BundleDownloader.fetchManifest] implementation when the manifest body cannot be parsed (permanent error — do not retry). */
class OtaManifestParseException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)
