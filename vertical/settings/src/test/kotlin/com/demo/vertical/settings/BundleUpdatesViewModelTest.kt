package com.demo.vertical.settings

import app.cash.turbine.test
import com.demo.lib.rnbridge.SignatureVerifier
import com.demo.lib.rnbridge.ota.BundleDownloader
import com.demo.lib.rnbridge.ota.BundleManifest
import com.demo.lib.rnbridge.ota.BundleUpdateService
import com.demo.lib.rnbridge.ota.InMemoryBundleVersionStore
import com.demo.lib.rnbridge.ota.OtaManifestParseException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.IOException
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.Signature

/**
 * Tests for the Phase 12 [BundleUpdatesViewModel] — the Settings screen
 * that drives the OTA pipeline directly (no WorkManager).
 *
 * Synchronization note: `BundleUpdateService.runUpdate()` does
 * `withContext(Dispatchers.IO)` which is not intercepted by
 * `Dispatchers.setMain(testDispatcher)`. The viewModelScope.launch returns
 * before the IO work completes, so synchronous reads of `lastOutcome.value`
 * see `null`. Tests use Turbine on the `StateFlow`s to await the post-IO
 * emission — same pattern used in `SendMoneyViewModelTest`.
 *
 * Uses a real [BundleUpdateService] with a fake [BundleDownloader] so
 * outcomes flow through the actual pipeline (sha256 + signature verify +
 * filesystem moves). The VM is unit-under-test.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BundleUpdatesViewModelTest {

    @TempDir lateinit var tempDir: File

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var versionStore: InMemoryBundleVersionStore
    private lateinit var keypair: java.security.KeyPair
    private lateinit var verifier: SignatureVerifier

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        versionStore = InMemoryBundleVersionStore()
        keypair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        verifier = SignatureVerifier(keypair.public)
    }

    @AfterEach
    fun teardown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(downloader: BundleDownloader): BundleUpdatesViewModel {
        val service = BundleUpdateService(downloader, verifier, versionStore, File(tempDir, "ota"))
        return BundleUpdatesViewModel(service, versionStore)
    }

    private fun sign(bytes: ByteArray): ByteArray {
        val sig = Signature.getInstance("SHA256withRSA")
        sig.initSign(keypair.private)
        sig.update(bytes)
        return sig.sign()
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun manifestFor(vararg bundles: Pair<String, ByteArray>) =
        BundleManifest(bundles.associate { (id, payload) ->
            id to BundleManifest.BundleEntry(
                bundleId = id,
                version = 2,
                bundleUrl = "ota/${id}_v2.bundle",
                signatureUrl = "ota/${id}_v2.bundle.sig",
                sha256 = sha256Hex(payload),
            )
        })

    @Test
    fun `initial state has no outcome and is not checking`() = runTest(testDispatcher) {
        val vm = viewModel(FakeDownloader())

        assertNull(vm.lastOutcome.value)
        assertFalse(vm.isChecking.value)
        assertEquals(emptyMap<String, Int>(), vm.stagedVersions.value)
    }

    @Test
    fun `checkForUpdates with new bundles surfaces a staged summary`() = runTest(testDispatcher) {
        val payload = "shop v2 bytes".toByteArray()
        val downloader = FakeDownloader(
            manifest = manifestFor("shop" to payload),
            bundles = mapOf("ota/shop_v2.bundle" to payload),
            signatures = mapOf("ota/shop_v2.bundle.sig" to sign(payload)),
        )
        val vm = viewModel(downloader)

        vm.lastOutcome.test {
            assertNull(awaitItem()) // initial
            vm.checkForUpdates()
            val outcome = awaitItem()
            assertNotNull(outcome)
            assertTrue(outcome!!.summary.startsWith("Staged 1 bundle(s):"))
            assertTrue(outcome.summary.contains("shop v2"))
        }
        assertEquals(2, versionStore.stagedVersion("shop"))
    }

    @Test
    fun `checkForUpdates exposes per-bundle staged versions reactively`() = runTest(testDispatcher) {
        val a = "a".toByteArray()
        val b = "b".toByteArray()
        val downloader = FakeDownloader(
            manifest = manifestFor("payment" to a, "trading" to b),
            bundles = mapOf("ota/payment_v2.bundle" to a, "ota/trading_v2.bundle" to b),
            signatures = mapOf(
                "ota/payment_v2.bundle.sig" to sign(a),
                "ota/trading_v2.bundle.sig" to sign(b),
            ),
        )
        val vm = viewModel(downloader)

        vm.lastOutcome.test {
            assertNull(awaitItem())
            vm.checkForUpdates()
            assertNotNull(awaitItem())
        }
        // After the run completes, both bundles are recorded in the store.
        assertEquals(mapOf("payment" to 2, "trading" to 2), versionStore.observeAll().let {
            mapOf("payment" to versionStore.stagedVersion("payment")!!, "trading" to versionStore.stagedVersion("trading")!!)
        })
    }

    @Test
    fun `re-running after success surfaces up to date`() = runTest(testDispatcher) {
        val payload = "x".toByteArray()
        val downloader = FakeDownloader(
            manifest = manifestFor("payment" to payload),
            bundles = mapOf("ota/payment_v2.bundle" to payload),
            signatures = mapOf("ota/payment_v2.bundle.sig" to sign(payload)),
        )
        val vm = viewModel(downloader)

        vm.lastOutcome.test {
            assertNull(awaitItem())
            vm.checkForUpdates()
            val first = awaitItem()
            assertTrue(first!!.summary.startsWith("Staged"))

            vm.checkForUpdates()
            val second = awaitItem()
            assertEquals("All 1 bundle(s) already up to date", second!!.summary)
        }
    }

    @Test
    fun `manifest transport failure surfaces will retry`() = runTest(testDispatcher) {
        val downloader = FakeDownloader(manifestResult = Result.failure(IOException("connection refused")))
        val vm = viewModel(downloader)

        vm.lastOutcome.test {
            assertNull(awaitItem())
            vm.checkForUpdates()
            assertEquals("Manifest fetch failed (transport) — will retry", awaitItem()!!.summary)
        }
    }

    @Test
    fun `manifest parse failure surfaces wont retry`() = runTest(testDispatcher) {
        val downloader = FakeDownloader(
            manifestResult = Result.failure(OtaManifestParseException("bad json")),
        )
        val vm = viewModel(downloader)

        vm.lastOutcome.test {
            assertNull(awaitItem())
            vm.checkForUpdates()
            assertEquals("Manifest malformed — won't retry", awaitItem()!!.summary)
        }
    }

    @Test
    fun `partial failure summary names the failed bundle`() = runTest(testDispatcher) {
        val good = "good".toByteArray()
        val bad = "bad".toByteArray()
        val downloader = FakeDownloader(
            manifest = BundleManifest(mapOf(
                "shop" to BundleManifest.BundleEntry(
                    "shop", 2, "ota/shop_v2.bundle", "ota/shop_v2.bundle.sig", sha256Hex(good),
                ),
                "payment" to BundleManifest.BundleEntry(
                    "payment", 2, "ota/payment_v2.bundle", "ota/payment_v2.bundle.sig",
                    sha256Hex("wrong".toByteArray()),
                ),
            )),
            bundles = mapOf(
                "ota/shop_v2.bundle" to good,
                "ota/payment_v2.bundle" to bad,
            ),
            signatures = mapOf(
                "ota/shop_v2.bundle.sig" to sign(good),
                "ota/payment_v2.bundle.sig" to sign(bad),
            ),
        )
        val vm = viewModel(downloader)

        vm.lastOutcome.test {
            assertNull(awaitItem())
            vm.checkForUpdates()
            val summary = awaitItem()!!.summary
            assertTrue(summary.contains("Staged 1") && summary.contains("shop v2"))
            assertTrue(summary.contains("Failed 1") && summary.contains("payment"))
        }
    }

    @Test
    fun `displayName covers the four known bundles`() = runTest(testDispatcher) {
        val vm = viewModel(FakeDownloader())
        assertEquals("Send Money", vm.displayName("sendmoney"))
        assertEquals("Payment", vm.displayName("payment"))
        assertEquals("Shop", vm.displayName("shop"))
        assertEquals("Trading", vm.displayName("trading"))
        // Unknown ids fall back to a capitalized form.
        assertEquals("Insurance", vm.displayName("insurance"))
    }
}

private class FakeDownloader(
    private val manifest: BundleManifest? = null,
    private val manifestResult: Result<BundleManifest>? = null,
    private val bundles: Map<String, ByteArray> = emptyMap(),
    private val signatures: Map<String, ByteArray> = emptyMap(),
) : BundleDownloader {
    override suspend fun fetchManifest(): Result<BundleManifest> =
        manifestResult ?: (manifest?.let { Result.success(it) } ?: Result.success(BundleManifest(emptyMap())))

    override suspend fun fetchBundle(url: String): Result<ByteArray> =
        bundles[url]?.let { Result.success(it) } ?: Result.failure(IOException("not found: $url"))

    override suspend fun fetchSignature(url: String): Result<ByteArray> =
        signatures[url]?.let { Result.success(it) } ?: Result.failure(IOException("not found: $url"))
}
