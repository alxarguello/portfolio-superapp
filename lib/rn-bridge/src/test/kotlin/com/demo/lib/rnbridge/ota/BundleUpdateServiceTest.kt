package com.demo.lib.rnbridge.ota

import com.demo.lib.rnbridge.SignatureVerifier
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.Signature

class BundleUpdateServiceTest {

    @TempDir lateinit var tempDir: File
    private lateinit var otaDir: File
    private lateinit var versionStore: InMemoryBundleVersionStore
    private lateinit var keypair: java.security.KeyPair
    private lateinit var verifier: SignatureVerifier

    @BeforeEach
    fun setup() {
        otaDir = File(tempDir, "bundles")
        versionStore = InMemoryBundleVersionStore()
        keypair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        verifier = SignatureVerifier(keypair.public)
    }

    private fun sign(bytes: ByteArray, key: PrivateKey = keypair.private): ByteArray {
        val sig = Signature.getInstance("SHA256withRSA")
        sig.initSign(key)
        sig.update(bytes)
        return sig.sign()
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun service(downloader: BundleDownloader) =
        BundleUpdateService(downloader, verifier, versionStore, otaDir)

    @Test
    fun `staging a new bundle writes files, updates version store, and reports Success`() = runTest {
        val payload = "payment v2 bundle bytes".toByteArray()
        val sig = sign(payload)
        val downloader = FakeDownloader(
            manifest = BundleManifest(mapOf(
                "payment" to BundleManifest.BundleEntry(
                    bundleId = "payment",
                    version = 2,
                    bundleUrl = "ota/payment_v2.bundle",
                    signatureUrl = "ota/payment_v2.bundle.sig",
                    sha256 = sha256Hex(payload),
                ),
            )),
            bundles = mapOf("ota/payment_v2.bundle" to payload),
            signatures = mapOf("ota/payment_v2.bundle.sig" to sig),
        )

        val outcome = service(downloader).runUpdate()

        assertTrue(outcome is BundleUpdateService.Outcome.Success, "got $outcome")
        outcome as BundleUpdateService.Outcome.Success
        assertEquals(listOf(BundleUpdateService.StagedBundle("payment", 2)), outcome.staged)
        assertEquals(2, versionStore.stagedVersion("payment"))

        val finalBundle = File(otaDir, "payment.bundle")
        val finalSig = File(otaDir, "payment.bundle.sig")
        assertTrue(finalBundle.exists())
        assertTrue(finalSig.exists())
        assertEquals(payload.toList(), finalBundle.readBytes().toList())
    }

    @Test
    fun `bundle whose version is older than staged is skipped as upToDate`() = runTest {
        versionStore.setStagedVersion("payment", 5)
        val payload = "old".toByteArray()
        val downloader = FakeDownloader(
            manifest = BundleManifest(mapOf(
                "payment" to BundleManifest.BundleEntry(
                    bundleId = "payment",
                    version = 2,
                    bundleUrl = "x",
                    signatureUrl = "y",
                    sha256 = sha256Hex(payload),
                ),
            )),
        )
        val outcome = service(downloader).runUpdate()

        outcome as BundleUpdateService.Outcome.Success
        assertEquals(emptyList<BundleUpdateService.StagedBundle>(), outcome.staged)
        assertEquals(listOf("payment"), outcome.upToDate)
        assertEquals(5, versionStore.stagedVersion("payment"))
    }

    @Test
    fun `sha256 mismatch rejects bundle without writing it`() = runTest {
        val payload = "real bytes".toByteArray()
        val sig = sign(payload)
        val downloader = FakeDownloader(
            manifest = BundleManifest(mapOf(
                "payment" to BundleManifest.BundleEntry(
                    bundleId = "payment",
                    version = 2,
                    bundleUrl = "ota/p.bundle",
                    signatureUrl = "ota/p.bundle.sig",
                    sha256 = sha256Hex("different bytes".toByteArray()), // wrong digest
                ),
            )),
            bundles = mapOf("ota/p.bundle" to payload),
            signatures = mapOf("ota/p.bundle.sig" to sig),
        )

        val outcome = service(downloader).runUpdate()

        assertTrue(outcome is BundleUpdateService.Outcome.PartialFailure)
        outcome as BundleUpdateService.Outcome.PartialFailure
        assertEquals(1, outcome.failed.size)
        assertTrue(outcome.failed.first().reason.startsWith("sha256-mismatch"))
        assertNull(versionStore.stagedVersion("payment"))
        assertFalse(File(otaDir, "payment.bundle").exists())
    }

    @Test
    fun `signature verification failure rejects bundle without writing it`() = runTest {
        // Sign with a different key so verifier rejects
        val wrongKey = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val payload = "tampered".toByteArray()
        val sig = sign(payload, wrongKey.private)
        val downloader = FakeDownloader(
            manifest = BundleManifest(mapOf(
                "payment" to BundleManifest.BundleEntry(
                    bundleId = "payment",
                    version = 2,
                    bundleUrl = "ota/p.bundle",
                    signatureUrl = "ota/p.bundle.sig",
                    sha256 = sha256Hex(payload),
                ),
            )),
            bundles = mapOf("ota/p.bundle" to payload),
            signatures = mapOf("ota/p.bundle.sig" to sig),
        )

        val outcome = service(downloader).runUpdate() as BundleUpdateService.Outcome.PartialFailure
        assertEquals("signature-invalid", outcome.failed.first().reason)
        assertNull(versionStore.stagedVersion("payment"))
        assertFalse(File(otaDir, "payment.bundle").exists())
    }

    @Test
    fun `manifest fetch transport failure returns Retry`() = runTest {
        val downloader = FakeDownloader(manifestResult = Result.failure(java.io.IOException("connection refused")))
        val outcome = service(downloader).runUpdate()
        assertEquals(BundleUpdateService.Outcome.Retry, outcome)
    }

    @Test
    fun `manifest parse failure returns Failure not Retry`() = runTest {
        val downloader = FakeDownloader(
            manifestResult = Result.failure(OtaManifestParseException("malformed JSON")),
        )
        val outcome = service(downloader).runUpdate()
        assertEquals(BundleUpdateService.Outcome.Failure, outcome)
    }

    @Test
    fun `partial failure - one bundle stages, another fails`() = runTest {
        val good = "good bytes".toByteArray()
        val bad = "bad bytes".toByteArray()
        val downloader = FakeDownloader(
            manifest = BundleManifest(mapOf(
                "payment" to BundleManifest.BundleEntry(
                    "payment", 2, "ota/payment.bundle", "ota/payment.bundle.sig", sha256Hex(good),
                ),
                "trading" to BundleManifest.BundleEntry(
                    "trading", 2, "ota/trading.bundle", "ota/trading.bundle.sig", sha256Hex("wrong".toByteArray()),
                ),
            )),
            bundles = mapOf(
                "ota/payment.bundle" to good,
                "ota/trading.bundle" to bad,
            ),
            signatures = mapOf(
                "ota/payment.bundle.sig" to sign(good),
                "ota/trading.bundle.sig" to sign(bad),
            ),
        )

        val outcome = service(downloader).runUpdate() as BundleUpdateService.Outcome.PartialFailure
        assertEquals(listOf(BundleUpdateService.StagedBundle("payment", 2)), outcome.staged)
        assertEquals(1, outcome.failed.size)
        assertEquals("trading", outcome.failed.first().bundleId)
        assertEquals(2, versionStore.stagedVersion("payment"))
        assertNull(versionStore.stagedVersion("trading"))
    }

    @Test
    fun `re-running after success skips already-staged bundles`() = runTest {
        val payload = "payload".toByteArray()
        val sig = sign(payload)
        val downloader = FakeDownloader(
            manifest = BundleManifest(mapOf(
                "payment" to BundleManifest.BundleEntry(
                    "payment", 2, "ota/p.bundle", "ota/p.bundle.sig", sha256Hex(payload),
                ),
            )),
            bundles = mapOf("ota/p.bundle" to payload),
            signatures = mapOf("ota/p.bundle.sig" to sig),
        )

        val first = service(downloader).runUpdate()
        assertTrue(first is BundleUpdateService.Outcome.Success)
        val second = service(downloader).runUpdate() as BundleUpdateService.Outcome.Success
        assertEquals(emptyList<BundleUpdateService.StagedBundle>(), second.staged)
        assertEquals(listOf("payment"), second.upToDate)
    }

    @Test
    fun `staged bundle survives the renames - both files present after Success`() = runTest {
        val payload = "x".toByteArray()
        val sig = sign(payload)
        val downloader = FakeDownloader(
            manifest = BundleManifest(mapOf(
                "shop" to BundleManifest.BundleEntry(
                    "shop", 3, "ota/s.bundle", "ota/s.bundle.sig", sha256Hex(payload),
                ),
            )),
            bundles = mapOf("ota/s.bundle" to payload),
            signatures = mapOf("ota/s.bundle.sig" to sig),
        )
        service(downloader).runUpdate()
        assertNotNull(File(otaDir, "shop.bundle").takeIf { it.exists() })
        assertNotNull(File(otaDir, "shop.bundle.sig").takeIf { it.exists() })
        assertFalse(File(otaDir, "shop.bundle.tmp").exists())
        assertFalse(File(otaDir, "shop.bundle.sig.tmp").exists())
    }
}

private class FakeDownloader(
    private val manifest: BundleManifest? = null,
    private val manifestResult: Result<BundleManifest>? = null,
    private val bundles: Map<String, ByteArray> = emptyMap(),
    private val signatures: Map<String, ByteArray> = emptyMap(),
) : BundleDownloader {
    override suspend fun fetchManifest(): Result<BundleManifest> =
        manifestResult ?: (manifest?.let { Result.success(it) } ?: Result.failure(IllegalStateException("no manifest")))

    override suspend fun fetchBundle(url: String): Result<ByteArray> =
        bundles[url]?.let { Result.success(it) } ?: Result.failure(java.io.IOException("not found: $url"))

    override suspend fun fetchSignature(url: String): Result<ByteArray> =
        signatures[url]?.let { Result.success(it) } ?: Result.failure(java.io.IOException("not found: $url"))
}
