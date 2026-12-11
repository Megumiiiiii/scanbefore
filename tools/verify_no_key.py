#!/usr/bin/env python3
"""Fail if Coingecko key material ends up inside the built APK.

The track rule is blunt: anything inside an APK can be extracted, so a leaked
key disqualifies the submission. This scans every entry of the APK for the
Coingecko key header names and — when COINGECKO_API_KEY is set in the
environment — for the literal key value too.

Usage: python3 tools/verify_no_key.py app/build/outputs/apk/debug/app-debug.apk
"""

import os
import sys
import zipfile

MARKERS = ["x-cg-pro-api-key", "x-cg-demo-api-key", "COINGECKO_API_KEY"]


def main() -> int:
    if len(sys.argv) != 2:
        print("usage: verify_no_key.py <path-to-apk>", file=sys.stderr)
        return 2

    apk = sys.argv[1]
    if not os.path.exists(apk):
        print(f"APK not found: {apk}", file=sys.stderr)
        return 2

    markers = list(MARKERS)
    env_key = os.environ.get("COINGECKO_API_KEY", "")
    if len(env_key) >= 8:
        markers.append(env_key)

    hits = []
    with zipfile.ZipFile(apk) as archive:
        for info in archive.infolist():
            if info.is_dir():
                continue
            blob = archive.read(info).lower()
            for marker in markers:
                if marker.encode().lower() in blob:
                    label = "COINGECKO_API_KEY (env value)" if marker == env_key else marker
                    hits.append(f"{info.filename} contains {label}")

    size_mb = os.path.getsize(apk) / (1024 * 1024)
    if hits:
        print("FAIL: Coingecko key material found in the APK:", file=sys.stderr)
        for hit in hits:
            print(f"  - {hit}", file=sys.stderr)
        return 1

    checked = ", ".join("key value" if m == env_key else m for m in markers)
    print(f"OK: scanned {apk} ({size_mb:.1f} MB) for [{checked}] — nothing found")
    return 0


if __name__ == "__main__":
    sys.exit(main())
