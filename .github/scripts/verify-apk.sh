#!/usr/bin/env bash
set -euo pipefail
APK="${1:?apk path required}"
APK_LABEL="$(basename "$APK")"

if [ ! -f "$APK" ]; then
  echo "APK not found: $APK"
  exit 1
fi

AAPT2=$(find "${ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}/build-tools" -name aapt2 2>/dev/null | sort -V | tail -1 || true)
APKSIGNER=$(find "${ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}/build-tools" -name apksigner 2>/dev/null | sort -V | tail -1 || true)

echo "== APK: $APK_LABEL"
ls -lh "$APK"

if [ -n "$AAPT2" ]; then
  echo "== aapt2 badging"
  "$AAPT2" dump badging "$APK" | sed -n '1,40p'
  PKG=$("$AAPT2" dump badging "$APK" | grep -oP "package: name='\K[^']+" | head -1 || true)
  if [ "$PKG" != "com.infinity.animecompanion" ]; then
    echo "Unexpected package name: ${PKG:-<none>}"
    exit 1
  fi
else
  echo "aapt2 not found; skipping badging"
fi

if [ -n "$APKSIGNER" ]; then
  echo "== apksigner verify"
  "$APKSIGNER" verify --print-certs "$APK"
else
  echo "apksigner not found"
  exit 1
fi

echo "APK verification passed."
