#!/usr/bin/env bash
# Sign every .bundle in app/src/main/assets/bundles/ with the demo private key.
# Produces a sibling .bundle.sig file per bundle.
# BundleLoader picks up signatures at OTA-stage time (filesDir/bundles/*.sig);
# APK-shipped bundles are never signature-checked because the APK signature
# already covers them.
#
# Usage: ./scripts/sign-bundles.sh [--ota-dir <path>]
#   Default target dir: app/src/main/assets/bundles
#   Override with --ota-dir to sign downloaded OTA bundles in filesDir/bundles.
#
# Algorithm: SHA256withRSA (PKCS#1 v1.5).
# Upgrade target: RSA-PSS — change the openssl invocation to
#   `openssl dgst -sha256 -sigopt rsa_padding_mode:pss -sign ...`
#   and SignatureVerifier.kt to `Signature.getInstance("RSASSA-PSS")`.

set -euo pipefail

cd "$(dirname "$0")/.."
KEY="keystore/demo.pem"
TARGET="app/src/main/assets/bundles"

while [[ $# -gt 0 ]]; do
    case "$1" in
        --ota-dir)
            TARGET="$2"; shift 2 ;;
        *)
            echo "Unknown arg: $1" >&2; exit 2 ;;
    esac
done

if [[ ! -f "$KEY" ]]; then
    echo "error: $KEY not found. Run ./scripts/generate-demo-key.sh first." >&2
    exit 1
fi
if [[ ! -d "$TARGET" ]]; then
    echo "error: target dir $TARGET does not exist." >&2
    exit 1
fi

count=0
for bundle in "$TARGET"/*.bundle; do
    [[ -e "$bundle" ]] || continue
    sig="$bundle.sig"
    openssl dgst -sha256 -sign "$KEY" -out "$sig" "$bundle"
    bundle_size=$(wc -c < "$bundle" | tr -d ' ')
    sig_size=$(wc -c < "$sig" | tr -d ' ')
    echo "signed $(basename "$bundle") (bundle=${bundle_size}B sig=${sig_size}B)"
    count=$((count+1))
done

if [[ $count -eq 0 ]]; then
    echo "warning: no .bundle files found in $TARGET" >&2
    exit 1
fi
echo "Signed $count bundle(s)."
