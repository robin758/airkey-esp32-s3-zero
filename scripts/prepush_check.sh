#!/usr/bin/env bash
# Airkey unified local pre-push verification gate.
# Catches version drift, asset mismatch, PC script bugs, firmware protocol errors,
# Android Kotlin/Compose compile errors, JVM unit test failures, and optional Lint
# locally BEFORE pushing to GitHub Actions.
#
# Usage:
#   bash scripts/prepush_check.sh          # Full fast gate (~15-30s with warm Gradle cache)
#   bash scripts/prepush_check.sh --lint   # Also run Android lintLite (recommended after UI/res edits)
#   bash scripts/prepush_check.sh --no-android  # Skip Android Gradle checks
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

RUN_LINT=0
RUN_ANDROID=1
for arg in "$@"; do
  case "$arg" in
    --lint) RUN_LINT=1 ;;
    --no-android) RUN_ANDROID=0 ;;
    -h|--help)
      sed -n '2,10p' "$0"
      exit 0
      ;;
    *)
      echo "[FAIL] Unknown argument: $arg" >&2
      exit 2
      ;;
  esac
done

echo "=== [1/5] Version, offline assets, pet sprites & auto-deploy sync ==="
python3 scripts/bump_version.py --check
python3 scripts/gen_android_bootstrap_assets.py --check
python3 scripts/gen_pixel_pet_sprites.py --check
python3 scripts/extract_autodeploy_from_android.py --check

echo "=== [2/5] PC scripts, shell syntax & WebHID verification ==="
bash -n scripts/build_zero.sh scripts/flash_zero.sh scripts/prepush_check.sh tools/web/serve.sh
if [ "$(uname -s)" = "Darwin" ]; then
  python3 scripts/test_pc_scripts.py --macos-native
else
  python3 scripts/test_pc_scripts.py
fi
if command -v node >/dev/null 2>&1; then
  node -e '
    const fs = require("fs");
    const html = fs.readFileSync("tools/web/clipboard-debug.html", "utf8");
    const sm = html.match(/<script[^>]*>([\s\S]*?)<\/script>/);
    if (!sm) throw new Error("<script> block not found");
    new Function(sm[1]);
    const m = html.match(/function crc16Ccitt\(bytes\)\s*\{[\s\S]*?\n    \}/);
    if (!m) throw new Error("crc16Ccitt not found");
    const fn = new Function("bytes", m[0] + "\nreturn crc16Ccitt(bytes);");
    const got = fn(new TextEncoder().encode("123456789"));
    if (got !== 0x29B1) throw new Error("CRC mismatch: " + got.toString(16));
    console.log("[OK] WebHID script syntax & CRC16(123456789)=0x" + got.toString(16).toUpperCase());
  '
fi

echo "=== [3/5] Firmware C99 host unit tests (ASan + UBSan) ==="
CC_BIN="${CC:-cc}"
TMP_BIN="$(mktemp "${TMPDIR:-/tmp}/airkey_proto_test.XXXXXX")"
trap 'rm -f "$TMP_BIN"' EXIT
"$CC_BIN" -std=c99 -Wall -Wextra -Werror -fsanitize=address,undefined \
  firmware/main/protocol_core.c \
  firmware/tests/test_protocol_core.c \
  -o "$TMP_BIN"
"$TMP_BIN"

echo "=== [4/5] Android local Gradle 8.13 compile & JVM unit tests ==="
if [ "$RUN_ANDROID" -eq 1 ]; then
  # Resolve JDK 17 automatically (macOS Homebrew / Linux / env override)
  if [ -z "${JAVA_HOME:-}" ] || ! "$JAVA_HOME/bin/java" -version 2>&1 | grep -q '"17\.'; then
    for cand in \
      "/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home" \
      "/opt/homebrew/opt/openjdk@17" \
      "/usr/local/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home" \
      "/usr/lib/jvm/java-17-openjdk-amd64" \
      "/usr/lib/jvm/temurin-17-jdk-amd64"; do
      if [ -x "$cand/bin/java" ]; then
        export JAVA_HOME="$cand"
        break
      fi
    done
    if [ -z "${JAVA_HOME:-}" ] && [ -x /usr/libexec/java_home ]; then
      JAVA_HOME="$(/usr/libexec/java_home -v 17 2>/dev/null || true)"
      export JAVA_HOME
    fi
  fi
  if [ -z "${JAVA_HOME:-}" ] || [ ! -x "$JAVA_HOME/bin/java" ]; then
    echo "[FAIL] JDK 17 not found. Install via: brew install openjdk@17" >&2
    exit 1
  fi
  export PATH="$JAVA_HOME/bin:$PATH"

  # Resolve Android SDK automatically (macOS Homebrew android-commandlinetools / standard paths)
  if [ -z "${ANDROID_HOME:-}" ] && [ -n "${ANDROID_SDK_ROOT:-}" ]; then
    export ANDROID_HOME="$ANDROID_SDK_ROOT"
  fi
  if [ -z "${ANDROID_HOME:-}" ] || [ ! -d "${ANDROID_HOME:-}" ]; then
    for cand in \
      "/opt/homebrew/share/android-commandlinetools" \
      "/usr/local/share/android-commandlinetools" \
      "$HOME/Library/Android/sdk" \
      "$HOME/Android/Sdk"; do
      if [ -d "$cand/platforms" ]; then
        export ANDROID_HOME="$cand"
        break
      fi
    done
  fi
  if [ -z "${ANDROID_HOME:-}" ] || [ ! -d "$ANDROID_HOME/platforms" ]; then
    echo "[FAIL] Android SDK not found. Install via: brew install --cask android-commandlinetools && sdkmanager 'platforms;android-35' 'build-tools;35.0.0'" >&2
    exit 1
  fi
  export ANDROID_SDK_ROOT="$ANDROID_HOME"

  echo "[INFO] JAVA_HOME=$JAVA_HOME"
  echo "[INFO] ANDROID_HOME=$ANDROID_HOME"

  TASKS=(testLiteUnitTest)
  if [ "$RUN_LINT" -eq 1 ]; then
    TASKS+=(lintLite)
  fi
  (cd "$ROOT/android" && ./gradlew "${TASKS[@]}" --stacktrace)
else
  echo "[SKIP] Android Gradle check skipped (--no-android)"
fi

echo "=== [5/5] Privacy & local-path leak check ==="
if git grep -nE '/Users/[A-Za-z0-9._-]+|AIza[0-9A-Za-z_-]{30,}|sk-[A-Za-z0-9]{20,}|BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY' -- ':!scripts/prepush_check.sh'; then
  echo "[FAIL] Potential local path or secret detected in tracked files!" >&2
  exit 1
fi
echo "[OK] Privacy check clean."
echo "=== ALL AIRKEY PRE-PUSH CHECKS PASSED ==="
