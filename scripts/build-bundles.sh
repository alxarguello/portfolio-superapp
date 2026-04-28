#!/usr/bin/env bash
# Build the four RN bundles (sendmoney, payment, shop, trading) via Metro
# and copy the output into app/src/main/assets/bundles/.
#
# Prerequisites (one-time setup):
#   1. Install Node 18+ and npm 9+
#   2. cd rn-bundles && npm install
#      (~300 MB of node_modules — react-native, metro, hermes, etc.)
#
# After this script runs:
#   - app/src/main/assets/bundles/{sendmoney,payment,shop,trading}.bundle
#   - Each bundle is a minified JS file produced by Metro.
#   - Run ./scripts/sign-bundles.sh next to produce .bundle.sig files
#     (only needed for OTA delivery — APK-shipped bundles inherit the
#      APK's signature, so the verifier never inspects them).

set -euo pipefail

cd "$(dirname "$0")/.."
WORKSPACE="rn-bundles"
TARGET="app/src/main/assets/bundles"

if [[ ! -d "$WORKSPACE/node_modules" ]]; then
    echo "error: $WORKSPACE/node_modules not found." >&2
    echo "       Run: cd $WORKSPACE && npm install" >&2
    exit 1
fi

mkdir -p "$TARGET"

for bundle_id in sendmoney payment shop trading; do
    entry="$WORKSPACE/$bundle_id/index.js"
    if [[ ! -f "$entry" ]]; then
        echo "error: $entry not found — bundle $bundle_id has no entry point." >&2
        exit 1
    fi
    out="$TARGET/$bundle_id.bundle"
    echo "Building $bundle_id → $out"
    (
        cd "$WORKSPACE"
        npx react-native bundle \
            --platform android \
            --dev false \
            --entry-file "$bundle_id/index.js" \
            --bundle-output "../$out" \
            --assets-dest "../$TARGET/assets-$bundle_id"
    )
    bundle_size=$(wc -c < "$out" | tr -d ' ')
    echo "  ✓ $bundle_id ${bundle_size}B"
done

echo
echo "All 4 bundles built. Next: ./scripts/sign-bundles.sh (for OTA staging)"
