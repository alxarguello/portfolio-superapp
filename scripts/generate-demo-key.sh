#!/usr/bin/env bash
# Generate (or regenerate) the demo RSA-2048 keypair used for OTA bundle signing.
# Outputs three files into ./keystore/:
#   demo.pem            — private key (PKCS#8 PEM); gitignored.
#   demo-public.pem     — public key (PEM); committed for reference.
#   demo-public.b64     — public key (base64-DER, single line); paste into SignatureVerifier.kt.
#
# After running, copy the contents of demo-public.b64 into
# lib/rn-bridge/.../SignatureVerifier.kt → PUBLIC_KEY_BASE64.

set -euo pipefail

cd "$(dirname "$0")/.."
KEYDIR="keystore"
mkdir -p "$KEYDIR"

echo "Generating RSA-2048 private key → $KEYDIR/demo.pem"
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out "$KEYDIR/demo.pem" 2>/dev/null
chmod 600 "$KEYDIR/demo.pem"

echo "Deriving public key → $KEYDIR/demo-public.pem"
openssl rsa -in "$KEYDIR/demo.pem" -pubout -out "$KEYDIR/demo-public.pem" 2>/dev/null

echo "Encoding public key as base64-DER → $KEYDIR/demo-public.b64"
openssl rsa -in "$KEYDIR/demo.pem" -pubout -outform DER 2>/dev/null \
    | base64 \
    | tr -d '\n' \
    > "$KEYDIR/demo-public.b64"
echo >> "$KEYDIR/demo-public.b64"

echo
echo "Done. Paste the contents of $KEYDIR/demo-public.b64 into"
echo "  lib/rn-bridge/src/main/kotlin/com/demo/lib/rnbridge/SignatureVerifier.kt"
echo "  → PUBLIC_KEY_BASE64"
echo
echo "Then sign bundles: ./scripts/sign-bundles.sh"
