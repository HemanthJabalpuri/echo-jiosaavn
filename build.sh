#!/usr/bin/env bash
set -euo pipefail

# One-step build:
#   1. Zip the whole source tree (src + build files + README) into assets/source.zip
#   2. Run the Gradle echoPackage to produce the .ewasm (which bundles assets/)
#
# Usage: ./build.sh

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
OUT_DIR="$ROOT/assets"
OUT="$OUT_DIR/source.zip"

mkdir -p "$OUT_DIR"
rm -f "$OUT"

# Zip everything that makes up the source archive, excluding build/tooling noise.
(cd "$ROOT" && zip -r -q "$OUT" \
    src \
    build.gradle.kts \
    settings.gradle.kts \
    gradle.properties \
    README.md \
    LICENSE \
    -x '*/.gradle/*' \
    -x '*/build/*' \
    -x '*/.git/*' \
    -x '*/.idea/*' \
    -x '*.iml')

echo "Created $OUT ($(du -h "$OUT" | cut -f1))"

# Build the .ewasm package (this bundles assets/ into the package).
cd "$ROOT"
./gradlew echoPackage "$@"

# Verify source.zip ended up inside the .ewasm
VERSION=$(grep -m1 -oE 'version\s*=\s*"[^"]+"' "$ROOT/build.gradle.kts" | sed -E 's/.*"([^"]+)"/\1/')
if [ -z "$VERSION" ]; then
    echo "ERROR: could not read version from build.gradle.kts" >&2
    exit 1
fi

EWASM="$ROOT/build/echo/jiosaavn-${VERSION}.ewasm"
if [ ! -f "$EWASM" ]; then
    echo "ERROR: expected $EWASM not found" >&2
    ls "$ROOT"/build/echo/ >&2
    exit 1
fi

if unzip -l "$EWASM" | grep -q 'assets/source\.zip'; then
    echo "OK: assets/source.zip is inside $(basename "$EWASM")"
else
    echo "ERROR: assets/source.zip missing from $(basename "$EWASM")" >&2
    unzip -l "$EWASM" | sed -n '1,40p' >&2   # dump listing to help debug
    exit 1
fi
