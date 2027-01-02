#!/usr/bin/env bash
# =============================================================================
# Airkey Liquid Push-Preflight Gate (Zero-Download / Zero-Daemon)
# =============================================================================
# 在不下载额外 Android SDK 37 / Gradle 9.6 且不启动 Java 守护进程的前提下，
# 1 秒内本地拦截绝大多数会导致 GitHub Actions 云端 CI 失败或运行时崩溃的问题：
#   1. 工程骨架与 Git 卫生检查（双前端并存、无误跟踪编译产物）
#   2. Gradle 9 / AGP 9 / 同包名覆盖对齐 / 版本号与 CI SDK 配置对齐检查
#   3. 只读后端挂载、Manifest 声明类、资源去重与 5 JSON / 4 脚本 / 2 精灵图校验
#   4. Kotlin 静态语法（括号配平、包声明、核心跨模块符号契约）与 Liquid Glass 防崩红线
#   5. GitHub Actions Workflow YAML 结构与内嵌 bash 语法检查
#   6. 隐私路径与敏感密钥防泄漏扫描
#
# 用法:
#   bash android-liquid/prepush_liquid.sh            # 默认：极速纯静态检查（0 下载，0 Java 内存）
#   bash android-liquid/prepush_liquid.sh --ci       # CI 内部调用
#   bash android-liquid/prepush_liquid.sh --full-local  # 额外执行本地完整编译/单测/Lint 并在结束时自动释放 Java 内存
# =============================================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
cd "$REPO_ROOT"

CI_MODE=0
FULL_LOCAL=0
for arg in "$@"; do
    case "$arg" in
        --ci) CI_MODE=1 ;;
        --full-local) FULL_LOCAL=1 ;;
        -h|--help)
            sed -n '2,20p' "$0"
            exit 0
            ;;
        *)
            echo "ERROR: Unknown argument: $arg" >&2
            exit 2
            ;;
    esac
done

echo "=== [1/6] Scaffold & Git hygiene ==="
if [ -d .git ] && [ "$CI_MODE" -eq 0 ]; then
    CUR_BRANCH="$(git branch --show-current || true)"
    TRACKED_JUNK="$(git ls-files -- 'android-liquid/.gradle/*' 'android-liquid/.kotlin/*' 'android-liquid/build/*' 'android-liquid/app/build/*' 'android-liquid/local.properties' 'android-liquid/*.apk' 'android-liquid/**/*.apk' || true)"
    if [ -n "$TRACKED_JUNK" ]; then
        echo "ERROR: Build outputs or local.properties must not be tracked under android-liquid/:" >&2
        echo "$TRACKED_JUNK" >&2
        exit 1
    fi
    echo "[OK] Branch '${CUR_BRANCH:-detached}' hygiene clean; no tracked build artifacts under android-liquid/."
else
    echo "[OK] CI / non-git mode: skipped local git hygiene check."
fi

for req_file in \
    "android-liquid/gradlew" \
    "android-liquid/gradle/wrapper/gradle-wrapper.jar" \
    "android-liquid/gradle/wrapper/gradle-wrapper.properties" \
    "android-liquid/settings.gradle" \
    "android-liquid/build.gradle" \
    "android-liquid/app/build.gradle" \
    "android-liquid/gradle.properties" \
    ".github/workflows/build-android-liquid.yml"; do
    if [ ! -f "$req_file" ]; then
        echo "ERROR: Missing required file: $req_file" >&2
        exit 1
    fi
done
if [ ! -x "android-liquid/gradlew" ]; then
    echo "ERROR: android-liquid/gradlew is not executable (run: chmod +x android-liquid/gradlew)" >&2
    exit 1
fi
echo "[OK] Gradle wrapper & project scaffold files intact."

echo "=== [2/6] AGP 9 / SDK / Version / Package alignment contract ==="
python3 - "$REPO_ROOT" <<'PY'
import json, pathlib, re, sys

root = pathlib.Path(sys.argv[1])
version_json = json.loads((root / "version.json").read_text(encoding="utf-8"))
expected_ver = version_json["version"]
expected_code = int(version_json["androidVersionCode"])

app_gradle = (root / "android-liquid/app/build.gradle").read_text(encoding="utf-8")
root_gradle = (root / "android-liquid/build.gradle").read_text(encoding="utf-8")
workflow_yml = (root / ".github/workflows/build-android-liquid.yml").read_text(encoding="utf-8")

errors = []

if 'applicationId "com.airkey.app"' not in app_gradle:
    errors.append('applicationId must stay "com.airkey.app" to support in-place overwrite with original Airkey')

if "../../android/app/src/lite/res" not in app_gradle:
    errors.append("lite sourceSet must mount ../../android/app/src/lite/res so @string/lite_app_name resolves to Airkey")

m_code = re.search(r'\bversionCode\s+(\d+)', app_gradle)
if not m_code or int(m_code.group(1)) != expected_code:
    errors.append(f"versionCode mismatch: expected {expected_code} from version.json, got {m_code.group(1) if m_code else None}")

m_name = re.search(r'\bversionName\s+"([^"]+)"', app_gradle)
if not m_name or not m_name.group(1).startswith(f"{expected_ver}-liquid"):
    errors.append(f'versionName should start with "{expected_ver}-liquid", got {m_name.group(1) if m_name else None}')

if "org.jetbrains.kotlin.android" in app_gradle or "org.jetbrains.kotlin.android" in root_gradle:
    errors.append("AGP 9 built-in Kotlin forbids applying org.jetbrains.kotlin.android")

if "proguard-android.txt" in app_gradle:
    errors.append("AGP 9 removed proguard-android.txt; must use proguard-android-optimize.txt")

if not re.search(r'\bresValues\s+true\b', app_gradle):
    errors.append("AGP 9 requires buildFeatures { resValues true } when resValue is used")

if "addGeneratedSourceDirectory" not in app_gradle:
    errors.append("app/build.gradle must mount shared backend via AGP 9 addGeneratedSourceDirectory (otherwise Lint fails with MissingClass)")

m_sdk = re.search(r'release\((\d+)\)\s*\{\s*minorApiLevel\s*=\s*(\d+)', app_gradle)
if not m_sdk:
    errors.append("compileSdk release(major) { minorApiLevel = minor } not found in android-liquid/app/build.gradle")
else:
    sdk_tag = f"platforms;android-{m_sdk.group(1)}.{m_sdk.group(2)}"
    if sdk_tag not in workflow_yml:
        errors.append(f"CI workflow missing SDK package '{sdk_tag}' required by app/build.gradle")

# Duplicate local strings.xml breaks mergeResources against ../../android/app/src/main/res
dup_res = list((root / "android-liquid/app/src/main/res").rglob("strings.xml")) if (root / "android-liquid/app/src/main/res").exists() else []
if dup_res:
    errors.append(f"Duplicate strings.xml in android-liquid/app/src/main/res conflicts with shared res: {dup_res}")

if errors:
    for e in errors:
        print(f"ERROR: {e}", file=sys.stderr)
    sys.exit(1)

print(f"[OK] AGP 9 config, package com.airkey.app, v{m_name.group(1)} (code={expected_code}) & CI SDK {sdk_tag} aligned.")
PY

echo "=== [3/6] Shared backend, Manifest classes & bundled assets ==="
python3 - "$REPO_ROOT" <<'PY'
import json, pathlib, re, sys

root = pathlib.Path(sys.argv[1])
orig_java = root / "android/app/src/main/java"
liquid_java = root / "android-liquid/app/src/main/java"
errors = []

# 1. Bundled JSONs must exist and parse cleanly
for jf in [
    "ai_prompts.json",
    "clinical_templates.json",
    "devlog_digests.json",
    "offline_scripts.json",
    "pet_dialogues.json",
]:
    p = root / "android/app/src/main/resources/airkey" / jf
    if not p.is_file():
        errors.append(f"Missing bundled JSON: {p}")
    else:
        try:
            json.loads(p.read_text(encoding="utf-8"))
        except Exception as exc:
            errors.append(f"Invalid JSON in {p}: {exc}")

# 2. Bundled offline PC scripts & pet sprite sheets
for rel in [
    "assets/pc_scripts/Deploy_Airkey_Win.bat",
    "assets/pc_scripts/Deploy_Airkey_Mac.command",
    "assets/pc_scripts/Deploy_Airkey_Hook_Win.bat",
    "assets/pc_scripts/Deploy_Airkey_Hook_Mac.command",
    "assets/pets/orange_cat/sheet.png",
    "assets/pets/shinchan/sheet.png",
]:
    p = root / "android/app/src/main" / rel
    if not p.is_file() or p.stat().st_size == 0:
        errors.append(f"Missing or empty bundled asset: {p}")

# 3. Every Manifest-referenced local class (.ClassName) must exist in unified source set
for manifest_rel in [
    "android/app/src/main/AndroidManifest.xml",
    "android/app/src/lite/AndroidManifest.xml",
]:
    mp = root / manifest_rel
    if not mp.is_file():
        errors.append(f"Missing manifest: {mp}")
        continue
    text = mp.read_text(encoding="utf-8")
    for cls in sorted(set(re.findall(r'android:name="\.([A-Za-z0-9_.]+)"', text))):
        rel_kt = pathlib.Path("com/hidble/phonekeyboard") / (cls.replace(".", "/") + ".kt")
        rel_java = pathlib.Path("com/hidble/phonekeyboard") / (cls.replace(".", "/") + ".java")
        found = any((base / r).is_file() for base in (liquid_java, orig_java) for r in (rel_kt, rel_java))
        if not found:
            errors.append(f"Manifest class '.{cls}' from {manifest_rel} not found in unified sources")

if errors:
    for e in errors:
        print(f"ERROR: {e}", file=sys.stderr)
    sys.exit(1)

print("[OK] 5 bundled JSONs, 4 offline scripts, 2 pet sprites & all Manifest classes verified.")
PY

echo "=== [4/6] Kotlin static syntax, Liquid Glass guardrails & API contracts ==="
python3 - "$REPO_ROOT" <<'PY'
import pathlib, re, sys

root = pathlib.Path(sys.argv[1])
liquid_java = root / "android-liquid/app/src/main/java"
kt_files = sorted(liquid_java.rglob("*.kt"))
if not kt_files:
    print("ERROR: No Kotlin source files found under android-liquid/app/src/main/java", file=sys.stderr)
    sys.exit(1)

def strip_kotlin_strings_and_comments(src: str) -> str:
    out = []
    i = 0
    n = len(src)
    block_depth = 0
    while i < n:
        c = src[i]
        nxt = src[i + 1] if i + 1 < n else ""
        if block_depth > 0:
            if c == "/" and nxt == "*":
                block_depth += 1
                i += 2
            elif c == "*" and nxt == "/":
                block_depth -= 1
                i += 2
            else:
                out.append("\n" if c == "\n" else " ")
                i += 1
            continue
        # Line comment
        if c == "/" and nxt == "/":
            while i < n and src[i] != "\n":
                i += 1
            continue
        # Block comment (Kotlin supports nested /* /* */ */)
        if c == "/" and nxt == "*":
            block_depth = 1
            i += 2
            continue
        # Raw triple-quoted string """..."""
        if src[i:i+3] == '"""':
            i += 3
            while i < n:
                if src[i:i+3] == '"""':
                    i += 3
                    break
                out.append("\n" if src[i] == "\n" else " ")
                i += 1
            continue
        # Regular double-quoted string (skip ${...} templates conservatively by letting braces balance inside or skipping simple strings)
        if c == '"':
            i += 1
            while i < n:
                if src[i] == "\\":
                    i += 2
                    continue
                if src[i] == '"':
                    i += 1
                    break
                if src[i] == "\n":
                    out.append("\n")
                i += 1
            continue
        # Char literal
        if c == "'":
            i += 1
            while i < n:
                if src[i] == "\\":
                    i += 2
                    continue
                if src[i] == "'":
                    i += 1
                    break
                i += 1
            continue
        out.append(c)
        i += 1
    return "".join(out)

errors = []
pairs = {")": "(", "}": "{", "]": "["}
openers = set(pairs.values())

for f in kt_files:
    raw = f.read_text(encoding="utf-8")
    rel = f.relative_to(liquid_java)
    # 1. Package matches directory
    expected_pkg = ".".join(rel.parent.parts)
    m_pkg = re.search(r'^\s*package\s+([A-Za-z0-9_.]+)', raw, re.MULTILINE)
    if not m_pkg or m_pkg.group(1) != expected_pkg:
        errors.append(f"{rel}: package declaration '{m_pkg.group(1) if m_pkg else None}' != directory '{expected_pkg}'")

    cleaned = strip_kotlin_strings_and_comments(raw)

    # 2. Balanced {}, (), []
    stack = []
    line_no = 1
    for ch in cleaned:
        if ch == "\n":
            line_no += 1
        elif ch in openers:
            stack.append((ch, line_no))
        elif ch in pairs:
            if not stack or stack[-1][0] != pairs[ch]:
                top = f"{stack[-1][0]}@{stack[-1][1]}" if stack else "EMPTY"
                errors.append(f"{rel}:{line_no}: unmatched closing '{ch}' (stack top: {top})")
                break
            stack.pop()
    else:
        if stack:
            ch, ln = stack[-1]
            errors.append(f"{rel}:{ln}: unclosed '{ch}' (depth={len(stack)})")

    # 3. Anti-crash Backdrop self-recursion rule
    # Only GlassModalSheet.kt (separate Dialog Window), LiquidGlassCapsuleDock.kt (root sibling outside layerBackdrop),
    # and LiquidBackdrop.kt (definition) may read LocalAppBackdrop.current.
    if "LocalAppBackdrop.current" in cleaned and f.name not in ("GlassModalSheet.kt", "LiquidGlassCapsuleDock.kt", "LiquidBackdrop.kt"):
        errors.append(f"{rel}: forbidden LocalAppBackdrop.current read inside app content tree (causes RuntimeShader recursion crash); use LocalScreenBackdrop.current")

    # 4. Anti-SIGSEGV RenderScript rule
    if re.search(r'\b(RenderScript|forceRenderScript)\b', cleaned):
        errors.append(f"{rel}: RenderScript blur must never be forced (SIGSEGV risk on Android 11-)")

    # 5. Single-Capture FBO rule (SimpMusic-UI Guideline #1): never stack hazeSource + airkeyLayerBackdrop
    if ".hazeSource(" in cleaned and ".airkeyLayerBackdrop(" in cleaned:
        errors.append(f"{rel}: stacked .hazeSource() + .airkeyLayerBackdrop() causes double full-screen FBO capture")

    # 6. Unified Liquid UI surface guardrails: no legacy 4dp DropdownMenu, hard-outlined SingleChoiceSegmentedButtonRow, or raw AlertDialog in ui/expressive
    if rel.as_posix().startswith("com/hidble/phonekeyboard/ui/expressive/"):
        if re.search(r'\bDropdownMenu\s*\(', cleaned):
            errors.append(f"{rel}: use unified LiquidPopupMenu instead of raw Material3 DropdownMenu")
        if re.search(r'\bSingleChoiceSegmentedButtonRow\s*\(', cleaned):
            errors.append(f"{rel}: use unified LiquidSegmentedTrack instead of hard-outlined SingleChoiceSegmentedButtonRow")
        if f.name != "ExpressiveSharedParts.kt" and re.search(r'\bAlertDialog\s*\(', cleaned):
            errors.append(f"{rel}: use OrionModalSheet or OrionConfirmDialog instead of raw Material3 AlertDialog")

# 5. Cross-module & unit-test exported symbol contract checks
contract_checks = [
    ("com/hidble/phonekeyboard/ui/expressive/ExpressiveTheme.kt", ["fun AirkeyExpressiveTheme("]),
    ("com/hidble/phonekeyboard/ui/expressive/ExpressiveSharedParts.kt", ["fun OrionModalSheet("]),
    ("com/hidble/phonekeyboard/ui/expressive/ExpressiveComponents.kt", [
        "fun OrionFloatingPillDock(",
        "fun OrionSection(",
        "fun OrionRow(",
        "fun OrionToggleRow(",
        "fun resolveSplitAiButtonLabel(",
        "fun TopDualLinkBar(",
    ]),
    ("com/hidble/phonekeyboard/ui/expressive/PatientsTabScreen.kt", [
        "fun PatientsTabScreen(",
        "fun PatientDetailScreen(",
    ]),
    ("com/hidble/phonekeyboard/ui/expressive/SettingsTabScreen.kt", [
        "enum class SettingsSubPage",
        "fun SettingsTabScreen(",
    ]),
    ("com/hidble/phonekeyboard/ui/liquid/components/LiquidGlassCapsuleDock.kt", [
        "fun LiquidGlassCapsuleDock(",
    ]),
    ("com/hidble/phonekeyboard/ui/liquid/components/GlassChrome.kt", [
        "fun GlassHazeTopBarContainer(",
        "fun GlassDetailTopBar(",
        "fun LiquidWavyProgressBar(",
        "fun SharedBackdropTopBarContainer(",
        "fun RegisterSharedTopBar(",
        "fun SharedBackdropTopBarOverlay(",
    ]),
    ("com/hidble/phonekeyboard/ui/liquid/components/FloatingStatusMiniCapsule.kt", [
        "fun shouldShowFloatingStatusMiniCapsule(",
        "fun FloatingStatusMiniCapsule(",
    ]),
    ("com/hidble/phonekeyboard/ui/liquid/components/BentoHardwareTiles.kt", [
        "fun AirkeyBentoTile(",
        "fun AirkeyHardwareBentoGrid(",
    ]),
    ("com/hidble/phonekeyboard/ui/liquid/components/ElasticActionControls.kt", [
        "fun ElasticPushActionRow(",
    ]),
    ("com/hidble/phonekeyboard/ui/liquid/components/LiquidPopupMenu.kt", [
        "fun LiquidPopupMenu(",
        "fun LiquidPopupMenuItem(",
        "fun LiquidPopupDivider(",
    ]),
    ("com/hidble/phonekeyboard/ui/liquid/components/LiquidSegmentedTrack.kt", [
        "fun LiquidSegmentedTrack(",
    ]),
    ("com/hidble/phonekeyboard/ui/liquid/foundation/DeliveryEstimator.kt", [
        "object DeliveryEstimator",
    ]),
    ("com/hidble/phonekeyboard/ui/liquid/foundation/LiquidGlassConfig.kt", [
        "enum class LiquidRenderingPolicy",
        "fun isRenderEffectBlurSupported(",
        "fun isOpticalGlassSupported(",
        "fun BindScrollInProgress(",
    ]),
]
for rel_path, symbols in contract_checks:
    p = liquid_java / rel_path
    if not p.is_file():
        errors.append(f"Missing contract file: {rel_path}")
        continue
    txt = p.read_text(encoding="utf-8")
    for sym in symbols:
        if sym not in txt:
            errors.append(f"{rel_path}: missing required exported symbol '{sym}'")

if errors:
    for e in errors:
        print(f"ERROR: {e}", file=sys.stderr)
    sys.exit(1)

print(f"[OK] {len(kt_files)} Kotlin files passed syntax balance, Liquid Glass anti-crash rules & API contract checks.")
PY

echo "=== [5/6] GitHub Actions Workflow YAML & embedded bash syntax ==="
python3 - "$REPO_ROOT" <<'PY'
import pathlib, re, subprocess, sys

root = pathlib.Path(sys.argv[1])
wf = root / ".github/workflows/build-android-liquid.yml"
text = wf.read_text(encoding="utf-8")

# Check tabs (YAML forbids leading tabs)
for idx, line in enumerate(text.splitlines(), 1):
    if "\t" in line:
        print(f"ERROR: Tab character in {wf}:{idx}", file=sys.stderr)
        sys.exit(1)

# Extract every 'run: |' block with pure stdlib Python so 'bash -n' runs even without PyYAML
lines = text.splitlines()
blocks = []
i = 0
while i < len(lines):
    m = re.match(r'^(\s*)(?:-\s*)?run:\s*\|\s*$', lines[i])
    if m:
        base_indent = len(m.group(1))
        i += 1
        buf = []
        block_indent = None
        while i < len(lines):
            ln = lines[i]
            if ln.strip() == "":
                buf.append("")
                i += 1
                continue
            cur_indent = len(ln) - len(ln.lstrip(" "))
            if cur_indent <= base_indent:
                break
            if block_indent is None:
                block_indent = cur_indent
            buf.append(ln[min(block_indent, cur_indent):])
            i += 1
        blocks.append("\n".join(buf))
        continue
    i += 1

for key in ["name:", "jobs:", "working-directory: android-liquid", "assembleLite", "testDebugUnitTest", "lintLite"]:
    if key not in text:
        print(f"ERROR: Expected '{key}' in {wf}", file=sys.stderr)
        sys.exit(1)

if not blocks:
    print(f"ERROR: No multi-line 'run: |' bash blocks parsed in {wf}", file=sys.stderr)
    sys.exit(1)

for idx, run_cmd in enumerate(blocks, 1):
    sanitized = re.sub(r'\$\{\{[^}]+\}\}', 'GHA_EXPR', run_cmd)
    res = subprocess.run(["bash", "-n"], input=sanitized, text=True, capture_output=True)
    if res.returncode != 0:
        print(f"ERROR: bash -n failed in workflow block #{idx}:\n{res.stderr}", file=sys.stderr)
        sys.exit(1)

print(f"[OK] Workflow YAML structural check passed; {len(blocks)} embedded bash blocks passed 'bash -n'.")
PY

echo "=== [6/6] Privacy & local-path leak check ==="
SCAN_TARGETS=(android-liquid .github/workflows/build-android-liquid.yml)
if grep -rnE "(/Users/[A-Za-z0-9._-]+|/home/[A-Za-z0-9._-]+|sk-[A-Za-z0-9]{20,}|ghp_[A-Za-z0-9]{20,}|BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY)" \
    --exclude-dir=build --exclude-dir=.gradle --exclude="*.jar" \
    "${SCAN_TARGETS[@]}"; then
    echo "ERROR: Potential local path or secret leak detected above!" >&2
    exit 1
fi
echo "[OK] Privacy & local-path scan clean."

if [ "$FULL_LOCAL" -eq 1 ]; then
    echo "=== [--full-local] Running local Gradle check.sh (will auto-stop daemons on exit) ==="
    bash "$SCRIPT_DIR/check.sh"
fi

echo "=== ALL AIRKEY LIQUID PRE-PUSH CHECKS PASSED ==="
