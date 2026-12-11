#!/usr/bin/env bash
# Mobile Wallet Adapter 2.0.8 ships two AARs whose AndroidManifest declares the
# same package (com.solanamobile.mobilewalletadapter.clientlib):
#
#   mobile-wallet-adapter-clientlib       -> protocol + Java API
#   mobile-wallet-adapter-clientlib-ktx   -> Kotlin coroutine API
#
# AGP 9 rejects that ("Namespace ... is used in multiple modules and/or
# libraries"), which blocks the build before any of our code is compiled.
#
# This script re-packages the *clientlib* AAR with a distinct namespace. Nothing
# else changes: same classes, same bytecode, only the manifest's package
# attribute is rewritten. The app depends on the patched file instead of the
# Maven artifact (see app/build.gradle.kts).
#
# Usage: ./tools/patch-mwa-aar.sh [version]
set -euo pipefail

VERSION="${1:-2.0.8}"
ARTIFACT="mobile-wallet-adapter-clientlib"
BASE="https://repo1.maven.org/maven2/com/solanamobile/${ARTIFACT}/${VERSION}"
OUT_DIR="$(cd "$(dirname "$0")/.." && pwd)/app/libs"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

mkdir -p "$OUT_DIR"
echo "→ downloading ${ARTIFACT}-${VERSION}.aar"
curl -fsSL -o "$WORK/in.aar" "${BASE}/${ARTIFACT}-${VERSION}.aar"

mkdir -p "$WORK/unpacked"
( cd "$WORK/unpacked" && unzip -q ../in.aar )

MANIFEST="$WORK/unpacked/AndroidManifest.xml"
if [ ! -f "$MANIFEST" ]; then
  echo "✗ no AndroidManifest.xml in the AAR" >&2
  exit 1
fi

echo "→ rewriting manifest namespace"
python3 - "$MANIFEST" <<'PY'
import re, sys
path = sys.argv[1]
text = open(path, encoding="utf-8").read()
patched, count = re.subn(
    r'package="[^"]*"',
    'package="com.solana.mobilewalletadapter.clientlib.core"',
    text,
    count=1,
)
if count != 1:
    raise SystemExit("could not find a package attribute to rewrite")
open(path, "w", encoding="utf-8").write(patched)
PY

( cd "$WORK/unpacked" && zip -q -r -X "$WORK/out.aar" . )
cp "$WORK/out.aar" "$OUT_DIR/${ARTIFACT}-${VERSION}-namespaced.aar"

echo "✓ wrote app/libs/${ARTIFACT}-${VERSION}-namespaced.aar"
echo "  namespace is now com.solanamobile.mobilewalletadapter.clientlib.core"
