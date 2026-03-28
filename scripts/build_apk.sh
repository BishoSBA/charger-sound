#!/usr/bin/env bash
# Build a shareable debug APK and copy it to the project root for easy access.
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(dirname "$SCRIPT_DIR")"
APK_SRC="$PROJECT_DIR/app/build/outputs/apk/debug/app-debug.apk"
APK_DEST="$PROJECT_DIR/ChargerSound.apk"

cd "$PROJECT_DIR"

echo "Building ChargerSound debug APK..."
./gradlew assembleDebug

cp "$APK_SRC" "$APK_DEST"

echo ""
echo "Done! APK ready at:"
echo "  $APK_DEST"
echo ""
echo "Install on a connected device:"
echo "  adb install -r ChargerSound.apk"
