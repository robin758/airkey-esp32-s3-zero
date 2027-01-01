#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

if [ -z "${JAVA_HOME:-}" ] && [ -d "/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home" ]; then
    export JAVA_HOME="/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home"
fi
if [ -z "${ANDROID_HOME:-}" ] && [ -d "/opt/homebrew/share/android-commandlinetools" ]; then
    export ANDROID_HOME="/opt/homebrew/share/android-commandlinetools"
    export ANDROID_SDK_ROOT="$ANDROID_HOME"
fi

cleanup_daemons() {
    ./gradlew --stop >/dev/null 2>&1 || true
    pkill -f "org\.jetbrains\.kotlin\.daemon\.KotlinCompileDaemon" >/dev/null 2>&1 || true
}
trap cleanup_daemons EXIT

echo "==> [0/3] Running fast static preflight (prepush_liquid.sh)..."
bash "$SCRIPT_DIR/prepush_liquid.sh"

echo "==> [1/3] Running JVM unit tests (testDebugUnitTest)..."
./gradlew testDebugUnitTest --stacktrace

echo "==> [2/3] Running Android Lint (lintLite)..."
./gradlew lintLite --stacktrace

echo "==> [3/3] Building R8-minified APK (assembleLite)..."
./gradlew assembleLite --stacktrace

APK_PATH="$(find app/build/outputs/apk/lite -name '*.apk' | head -n 1)"
if [ -z "$APK_PATH" ] || [ ! -f "$APK_PATH" ]; then
    echo "ERROR: Built APK not found under app/build/outputs/apk/lite"
    exit 1
fi

echo "==> Verifying bundled JSONs, offline PC scripts & pet sprites inside $APK_PATH ..."
APK_LIST="$(unzip -Z1 "$APK_PATH")"
for required in \
    "airkey/ai_prompts.json" \
    "airkey/clinical_templates.json" \
    "airkey/devlog_digests.json" \
    "airkey/offline_scripts.json" \
    "airkey/pet_dialogues.json" \
    "assets/pc_scripts/Deploy_Airkey_Win.bat" \
    "assets/pc_scripts/Deploy_Airkey_Mac.command" \
    "assets/pc_scripts/Deploy_Airkey_Hook_Win.bat" \
    "assets/pc_scripts/Deploy_Airkey_Hook_Mac.command" \
    "assets/pets/orange_cat/sheet.png" \
    "assets/pets/shinchan/sheet.png"; do
    if ! grep -Fxq "$required" <<< "$APK_LIST"; then
        echo "ERROR: Missing required bundled asset in APK: $required"
        exit 1
    fi
done

echo "==> PASS: Airkey Liquid unit tests, lint, APK build & asset verification all succeeded!"
echo "    APK: $SCRIPT_DIR/$APK_PATH ($(du -h "$APK_PATH" | awk '{print $1}'))"
