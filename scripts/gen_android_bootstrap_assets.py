#!/usr/bin/env python3
"""
将 tools/windows/CareKey_Clipboard_Win.bat 与 tools/macos/CareKey_Clipboard_Mac.command
打包为 100% 纯 ASCII、自带 SHA-256 完整性校验的自解压引导脚本，输出到 Android assets/pc_scripts/。

设计目的：
  当目标 Windows/macOS 电脑未联网时，可直接通过 CareKey Lite App + ESP32-S3-Zero
  将纯 ASCII 引导脚本“敲”进记事本/文本编辑，改名为 .bat 或 .command 后双击，
  即可自动校验防丢字并还原出完整明文单文件脚本并启动。
"""

import base64
import gzip
import hashlib
import textwrap
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
WIN_SRC = ROOT / "tools" / "windows" / "CareKey_Clipboard_Win.bat"
MAC_SRC = ROOT / "tools" / "macos" / "CareKey_Clipboard_Mac.command"
OUT_DIR = ROOT / "android" / "app" / "src" / "main" / "assets" / "pc_scripts"


def encode_payload(raw: bytes) -> tuple[str, str]:
    sha256 = hashlib.sha256(raw).hexdigest().lower()
    gz = gzip.compress(raw, compresslevel=9, mtime=0)
    b64 = base64.b64encode(gz).decode("ascii")
    wrapped = "\n".join(textwrap.wrap(b64, 76))
    return sha256, wrapped


def build_win_bootstrap(raw: bytes) -> str:
    sha256, wrapped = encode_payload(raw)
    ps_cmd = (
        "$t=(Get-Content -LiteralPath $env:SRC -Raw);"
        "$m='---CAREKEY_'+'B64---';"
        "$b=($t -split $m,2)[1] -replace '\\s','';"
        "$gz=[Convert]::FromBase64String($b);"
        "$ms=New-Object IO.MemoryStream(,$gz);"
        "$ds=New-Object IO.Compression.GZipStream($ms,[IO.Compression.CompressionMode]::Decompress);"
        "$os=New-Object IO.MemoryStream;"
        "$ds.CopyTo($os);"
        "$raw=$os.ToArray();"
        "$sha=([BitConverter]::ToString([Security.Cryptography.SHA256]::Create().ComputeHash($raw)) -replace '-','').ToLower();"
        "if($sha -ne $env:WANT_SHA){Write-Host '[FAIL] Checksum mismatch. Retry at slower speed.' -ForegroundColor Red; exit 1};"
        "[IO.File]::WriteAllBytes($env:OUT,$raw);"
        "Write-Host ('[OK] Restored: '+$env:OUT) -ForegroundColor Green"
    )
    lines = [
        "@echo off",
        "setlocal",
        'set "SRC=%~f0"',
        'set "OUT=%~dp0CareKey_Clipboard_Win.bat"',
        f'set "WANT_SHA={sha256}"',
        f'powershell.exe -NoProfile -ExecutionPolicy Bypass -Command "{ps_cmd}"',
        "if errorlevel 1 (pause & exit /b 1)",
        'if /i "%~1"=="--extract-only" exit /b 0',
        'call "%OUT%"',
        "exit /b 0",
        "---CAREKEY_B64---",
        wrapped,
        "",
    ]
    out = "\n".join(lines)
    assert out.isascii(), "Windows bootstrap must be pure ASCII"
    return out


def build_mac_bootstrap(raw: bytes) -> str:
    sha256, wrapped = encode_payload(raw)
    lines = [
        "#!/usr/bin/env bash",
        "set -euo pipefail",
        'DIR="$(cd "$(dirname "$0")" && pwd)"',
        'OUT="$DIR/CareKey_Clipboard_Mac.command"',
        f'WANT_SHA="{sha256}"',
        'MARK="---CAREKEY_""B64---"',
        "DECODE_CMD='base64 -D'",
        "if ! echo '' | base64 -D >/dev/null 2>&1; then DECODE_CMD='base64 -d'; fi",
        'awk -v m="$MARK" \'f{print} $0==m{f=1}\' "$0" | tr -d \' \\r\\n\\t\' | eval "$DECODE_CMD" | gunzip > "$OUT.tmp"',
        'GOT_SHA="$(shasum -a 256 "$OUT.tmp" | awk \'{print $1}\')"',
        'if [ "$GOT_SHA" != "$WANT_SHA" ]; then',
        '  rm -f "$OUT.tmp"',
        '  echo "[FAIL] Checksum mismatch. Retry at slower speed."',
        "  exit 1",
        "fi",
        'mv "$OUT.tmp" "$OUT"',
        'chmod +x "$OUT"',
        'echo "[OK] Restored: $OUT"',
        'if [ "${1:-}" = "--extract-only" ]; then exit 0; fi',
        'exec "$OUT" "$@"',
        "---CAREKEY_B64---",
        wrapped,
        "",
    ]
    out = "\n".join(lines)
    assert out.isascii(), "macOS bootstrap must be pure ASCII"
    return out


def main() -> None:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    win_raw = WIN_SRC.read_bytes()
    mac_raw = MAC_SRC.read_bytes()

    win_out = OUT_DIR / "Deploy_CareKey_Win.bat"
    mac_out = OUT_DIR / "Deploy_CareKey_Mac.command"

    win_txt = build_win_bootstrap(win_raw)
    mac_txt = build_mac_bootstrap(mac_raw)

    win_out.write_text(win_txt, encoding="ascii", newline="\n")
    mac_out.write_text(mac_txt, encoding="ascii", newline="\n")

    print(f"[GEN OK] {win_out.name}: {len(win_txt)} ASCII chars ({len(win_txt.splitlines())} lines)")
    print(f"[GEN OK] {mac_out.name}: {len(mac_txt)} ASCII chars ({len(mac_txt.splitlines())} lines)")


if __name__ == "__main__":
    main()
