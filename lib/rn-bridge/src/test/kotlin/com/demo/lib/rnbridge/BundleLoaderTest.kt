package com.demo.lib.rnbridge

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.security.KeyPairGenerator
import java.security.Signature

class BundleLoaderTest {

    @TempDir
    lateinit var tempDir: File

    private fun createLoader(
        signatureVerifier: SignatureVerifier = SignatureVerifier(publicKey = null),
        versionSnapshot: () -> Map<String, Int> = { emptyMap() },
    ): BundleLoader = BundleLoader.createForTest(tempDir, signatureVerifier, versionSnapshot = versionSnapshot)

    @Test
    fun `resolveBundle returns asset path when no OTA bundle exists`() {
        val loader = createLoader()
        assertEquals("assets://bundles/sendmoney.bundle", loader.resolveBundle("sendmoney"))
    }

    @Test
    fun `resolveBundle returns asset path when no version is staged even if files exist`() {
        // OTA file pair on disk but no version recorded — fail closed: the
        // OTA worker is the only writer of the version store, so absence
        // means we never verified-and-committed this bundle.
        val bundlesDir = File(tempDir, "bundles").apply { mkdirs() }
        File(bundlesDir, "shop.bundle").writeBytes("data".toByteArray())
        File(bundlesDir, "shop.bundle.sig").writeBytes("data".toByteArray())

        val loader = createLoader(versionSnapshot = { emptyMap() })
        assertEquals("assets://bundles/shop.bundle", loader.resolveBundle("shop"))
    }

    @Test
    fun `resolveBundle returns asset path when OTA exists but no signature file`() {
        File(tempDir, "bundles").mkdirs()
        File(File(tempDir, "bundles"), "sendmoney.bundle").writeBytes("data".toByteArray())

        val loader = createLoader(versionSnapshot = { mapOf("sendmoney" to 2) })
        assertEquals("assets://bundles/sendmoney.bundle", loader.resolveBundle("sendmoney"))
    }

    @Test
    fun `resolveBundle returns asset path when OTA signature is invalid`() {
        val bundlesDir = File(tempDir, "bundles").apply { mkdirs() }
        File(bundlesDir, "shop.bundle").writeBytes("data".toByteArray())
        File(bundlesDir, "shop.bundle.sig").writeBytes("bad-sig".toByteArray())

        val loader = createLoader(versionSnapshot = { mapOf("shop" to 2) })
        assertEquals("assets://bundles/shop.bundle", loader.resolveBundle("shop"))
    }

    @Test
    fun `resolveBundle returns OTA path when version is staged AND signature is valid`() {
        val bundleContent = "valid bundle".toByteArray()
        val (publicKey, _, sigBytes) = generateKeyPairAndSign(bundleContent)

        val bundlesDir = File(tempDir, "bundles").apply { mkdirs() }
        val bundleFile = File(bundlesDir, "payment.bundle").apply { writeBytes(bundleContent) }
        File(bundlesDir, "payment.bundle.sig").writeBytes(sigBytes)

        val loader = createLoader(
            signatureVerifier = SignatureVerifier(publicKey),
            versionSnapshot = { mapOf("payment" to 2) },
        )
        assertEquals(bundleFile.absolutePath, loader.resolveBundle("payment"))
    }

    @Test
    fun `activeVersion returns the staged version when OTA is valid`() {
        val bundleContent = "valid".toByteArray()
        val (publicKey, _, sigBytes) = generateKeyPairAndSign(bundleContent)

        val bundlesDir = File(tempDir, "bundles").apply { mkdirs() }
        File(bundlesDir, "trading.bundle").writeBytes(bundleContent)
        File(bundlesDir, "trading.bundle.sig").writeBytes(sigBytes)

        val loader = createLoader(
            signatureVerifier = SignatureVerifier(publicKey),
            versionSnapshot = { mapOf("trading" to 7) },
        )
        assertEquals(7, loader.activeVersion("trading"))
    }

    @Test
    fun `activeVersion returns null when OTA is staged but invalid`() {
        val bundlesDir = File(tempDir, "bundles").apply { mkdirs() }
        File(bundlesDir, "trading.bundle").writeBytes("data".toByteArray())
        File(bundlesDir, "trading.bundle.sig").writeBytes("bad".toByteArray())

        val loader = createLoader(versionSnapshot = { mapOf("trading" to 7) })
        assertNull(loader.activeVersion("trading"))
    }

    @Test
    fun `hasOtaBundle returns false when no OTA exists`() {
        assertFalse(createLoader().hasOtaBundle("sendmoney"))
    }

    @Test
    fun `hasOtaBundle returns true when version is staged AND OTA is valid`() {
        val bundleContent = "valid bundle".toByteArray()
        val (publicKey, _, sigBytes) = generateKeyPairAndSign(bundleContent)

        val bundlesDir = File(tempDir, "bundles").apply { mkdirs() }
        File(bundlesDir, "shop.bundle").writeBytes(bundleContent)
        File(bundlesDir, "shop.bundle.sig").writeBytes(sigBytes)

        val loader = createLoader(
            signatureVerifier = SignatureVerifier(publicKey),
            versionSnapshot = { mapOf("shop" to 3) },
        )
        assertTrue(loader.hasOtaBundle("shop"))
    }

    private fun generateKeyPairAndSign(data: ByteArray): Triple<java.security.PublicKey, ByteArray, ByteArray> {
        val kpg = KeyPairGenerator.getInstance("RSA")
        kpg.initialize(2048)
        val keyPair = kpg.generateKeyPair()

        val sig = Signature.getInstance("SHA256withRSA")
        sig.initSign(keyPair.private)
        sig.update(data)

        return Triple(keyPair.public, data, sig.sign())
    }
}
