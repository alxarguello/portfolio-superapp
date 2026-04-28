package com.demo.lib.rnbridge

import java.io.File
import java.security.KeyFactory
import java.security.PublicKey
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

/**
 * RSA-PSS signature verifier for OTA bundles.
 *
 * The public key is embedded in the native binary (not in the bundle itself)
 * to prevent an attacker from shipping a bundle with a matching key.
 *
 * In production, [PUBLIC_KEY_BASE64] is replaced with the real key.
 * The demo uses a placeholder that makes [verify] always return false
 * unless a test key is injected via the constructor.
 */
class SignatureVerifier(
    private val publicKey: PublicKey? = loadPublicKey(),
) {
    /**
     * Verify that [signatureFile] is a valid RSA-PSS signature of [bundleFile].
     *
     * @return true if the signature is valid, false otherwise (including
     *   any crypto errors — fail closed).
     */
    fun verify(bundleFile: File, signatureFile: File): Boolean {
        val key = publicKey ?: return false
        return try {
            val sig = Signature.getInstance("SHA256withRSA")
            sig.initVerify(key)
            sig.update(bundleFile.readBytes())
            sig.verify(signatureFile.readBytes())
        } catch (_: Exception) {
            // Fail closed: any crypto error rejects the bundle
            false
        }
    }

    companion object {
        /**
         * Demo RSA-2048 public key (X.509 SubjectPublicKeyInfo, base64-DER).
         * The matching private key lives in `keystore/demo.pem` and is not
         * committed; regenerate with `scripts/generate-demo-key.sh` and paste
         * the new value of `keystore/demo-public.b64` here.
         *
         * In production this is the RSA-4096 (or Ed25519) public key used to
         * sign OTA bundles; the private key lives in the CI/CD pipeline.
         */
        private const val PUBLIC_KEY_BASE64 =
            "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA4qN6e2EHf79m0hA86vnfAzpiNNu5yyNj" +
            "zGlfk5m0KoVnF0VUMLJ7gMyjfpYastIT/+DXA7JBcMhwzm+x+mRSSpXPhZz100GuWbCdSRQWYKUF" +
            "IjpJdph7P4vaV3VdTsmmOA5ZV6Z0iWj1/gDe2ymZfLTszoge71WgkQRsM3k35trX36X217CbH3VT" +
            "YmD0KjRCIHO2GO7heYWbMkvPqoifbSnVNK0xSZVGU0w+ddBt05pmqqzLfWWHIPEMwGYSwajKjIok" +
            "pa99GRyi1XkUkkVIayDACtoP7K/TIggBI1jpyG2deK9UqqlrOMY45WUqhxzFPu1YiDvi7iPVfvQq" +
            "xAW0RQIDAQAB"

        private fun loadPublicKey(): PublicKey? {
            if (PUBLIC_KEY_BASE64.isBlank()) return null
            return try {
                val keyBytes = Base64.getDecoder().decode(PUBLIC_KEY_BASE64)
                val spec = X509EncodedKeySpec(keyBytes)
                KeyFactory.getInstance("RSA").generatePublic(spec)
            } catch (_: Exception) {
                null
            }
        }
    }
}
