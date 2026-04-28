# OTA Bundle Signing — Demo Keystore

This directory holds the demo RSA keypair used to sign OTA bundles in development.

## Files

| File | Purpose | Committed? |
|---|---|---|
| `demo.pem` | RSA-2048 **private key** (PEM, PKCS#8). Used by `scripts/sign-bundles.sh` to sign bundles. | **No** — gitignored. Regenerate locally. |
| `demo-public.pem` | Matching public key (PEM). Reference copy. | Yes |
| `demo-public.b64` | Public key as base64-encoded DER (X.509 SubjectPublicKeyInfo). The exact string embedded in `lib/rn-bridge/.../SignatureVerifier.kt`. | Yes |

## Regenerating the demo keypair

```bash
./scripts/generate-demo-key.sh
```

This produces all three files. After regenerating, paste the contents of
`demo-public.b64` into `SignatureVerifier.PUBLIC_KEY_BASE64` and re-build —
otherwise the new private key signs bundles that the verifier rejects.

## Production

In production:

- The private key lives in the CI/CD pipeline (GitHub Actions secret, AWS KMS,
  Google Cloud KMS, etc.) — **never** on a developer machine.
- The public key is rotated via a new app release (it is embedded in the native
  binary, not the bundle, per ADR-009 / Section 17 → Bundle Security).
- A bundle signed by an old key fails verification on devices that have only
  the new public key, and vice versa — so rotations require a transition
  window where the verifier accepts both keys.

This demo uses RSA-2048 for speed; production should use RSA-4096 or Ed25519.
The signature algorithm is `SHA256withRSA` (PKCS#1 v1.5). RSA-PSS is the
named target in ARCHITECTURE.md but PKCS#1 v1.5 is what ships in this demo;
upgrading to PSS is a one-line change in both `sign-bundles.sh` and
`SignatureVerifier.kt`.
