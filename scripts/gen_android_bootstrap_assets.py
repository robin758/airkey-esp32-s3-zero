#!/usr/bin/env python3
"""
将 tools/windows/Airkey_Clipboard_Win.bat 与 tools/macos/Airkey_Clipboard_Mac.command
打包为 100% 纯 ASCII、自带 SHA-256 完整性校验的自解压引导脚本，并同步
tools/windows/Airkey_Enable_Win_Hex.bat（纯 ASCII + CRLF）至 Android assets/pc_scripts/。

设计目的：
  当目标 Windows/macOS 电脑未联网时，可直接通过 Airkey App + ESP32-S3-Zero
  将纯 ASCII 引导脚本“敲”进记事本/文本编辑，改名为 .bat 或 .command 后双击，
  即可自动校验防丢字并还原出完整明文单文件脚本并启动。
"""

import base64
import gzip
import hashlib
import textwrap
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
WIN_SRC = ROOT / "tools" / "windows" / "Airkey_Clipboard_Win.bat"
WIN_HEX_SRC = ROOT / "tools" / "windows" / "Airkey_Enable_Win_Hex.bat"
MAC_SRC = ROOT / "tools" / "macos" / "Airkey_Clipboard_Mac.command"
OUT_DIR = ROOT / "android" / "app" / "src" / "main" / "assets" / "pc_scripts"


def encode_payload(raw: bytes) -> tuple[str, str]:
    sha256 = hashlib.sha256(raw).hexdigest().lower()
    gz = gzip.compress(raw, compresslevel=9, mtime=0)
    b64 = base64.b64encode(gz).decode("ascii")
    wrapped = "\n".join(textwrap.wrap(b64, 76))
    return sha256, wrapped


def build_win_bootstrap(raw: bytes) -> str:
    sha256, wrapped = encode_payload(raw)
    # 拆为每行 <= 78 字符的短 PowerShell 语句，避免低速键盘离线部署时单行触发 25s 超时
    lines = [
        "@echo off",
        "setlocal",
        'set "SRC=%~f0"',
        'set "OUT=%~dp0Airkey_Clipboard_Win.bat"',
        f'set "WANT_SHA={sha256}"',
        'set "P=$ErrorActionPreference=\'Stop\';try{"',
        'set "P=%P%$t=Get-Content -LiteralPath $env:SRC -Raw;"',
        'set "P=%P%$m=\'---AIRKEY_\'+\'B64---\';"',
        'set "P=%P%$b=($t -split $m,2)[1] -replace \'\\s\',\'\';"',
        'set "P=%P%$gz=[Convert]::FromBase64String($b);"',
        'set "P=%P%$ms=New-Object IO.MemoryStream(,$gz);"',
        'set "P=%P%$cm=[IO.Compression.CompressionMode]::Decompress;"',
        'set "P=%P%$ds=New-Object IO.Compression.GZipStream($ms,$cm);"',
        'set "P=%P%$os=New-Object IO.MemoryStream;$ds.CopyTo($os);"',
        'set "P=%P%$raw=$os.ToArray();"',
        'set "P=%P%$h=[Security.Cryptography.SHA256]::Create();"',
        'set "P=%P%$s=([BitConverter]::ToString($h.ComputeHash($raw)));"',
        'set "P=%P%$sha=($s -replace \'-\',\'\').ToLower();"',
        'set "P=%P%if($sha -ne $env:WANT_SHA){throw \'SHA mismatch\'};"',
        'set "P=%P%[IO.File]::WriteAllBytes($env:OUT,$raw);"',
        'set "P=%P%Write-Host (\'[OK] Restored: \'+$env:OUT);"',
        'set "P=%P%}catch{Write-Host (\'[FAIL] \'+$_.Exception.Message);exit 1}"',
        'powershell.exe -NoProfile -ExecutionPolicy Bypass -Command "%P%"',
        "if errorlevel 1 (pause & exit /b 1)",
        'if /i "%~1"=="--extract-only" exit /b 0',
        'call "%OUT%"',
        "exit /b 0",
        "---AIRKEY_B64---",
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
        'OUT="$DIR/Airkey_Clipboard_Mac.command"',
        f'WANT_SHA="{sha256}"',
        'MARK="---AIRKEY_""B64---"',
        'B64_FLAG="-D"',
        'if ! echo "" | base64 -D >/dev/null 2>&1; then B64_FLAG="-d"; fi',
        'trap \'rm -f "$OUT.tmp"\' EXIT',
        'if ! awk -v m="$MARK" \'{sub(/\\r$/,"")} f{print} $0==m{f=1}\' "$0" \\',
        '  | tr -d \' \\r\\n\\t\' | base64 "$B64_FLAG" | gunzip > "$OUT.tmp"; then',
        '  echo "[FAIL] Decode error. Check quotes/speed and retry."',
        "  exit 1",
        "fi",
        'GOT_SHA="$(shasum -a 256 "$OUT.tmp" | awk \'{print $1}\')"',
        'if [ "$GOT_SHA" != "$WANT_SHA" ]; then',
        '  echo "[FAIL] Checksum mismatch. Retry at slower speed."',
        "  exit 1",
        "fi",
        'mv "$OUT.tmp" "$OUT"',
        'trap - EXIT',
        'chmod +x "$OUT"',
        'echo "[OK] Restored: $OUT"',
        'if [ "${1:-}" = "--extract-only" ]; then exit 0; fi',
        'exec "$OUT" "$@"',
        "---AIRKEY_B64---",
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
    win_hex_txt = WIN_HEX_SRC.read_text(encoding="ascii").replace("\r\n", "\n").replace("\r", "\n")
    assert win_hex_txt.isascii(), "Windows Hex registry helper must be pure ASCII"
    if not win_hex_txt.endswith("\n"):
        win_hex_txt += "\n"

    win_out = OUT_DIR / "Deploy_Airkey_Win.bat"
    win_hex_out = OUT_DIR / "Airkey_Enable_Win_Hex.bat"
    mac_out = OUT_DIR / "Deploy_Airkey_Mac.command"

    win_txt = build_win_bootstrap(win_raw)
    mac_txt = build_mac_bootstrap(mac_raw)

    with open(win_out, "w", encoding="ascii", newline="\r\n") as f:
        f.write(win_txt)
    with open(win_hex_out, "w", encoding="ascii", newline="\r\n") as f:
        f.write(win_hex_txt)
    with open(mac_out, "w", encoding="ascii", newline="\n") as f:
        f.write(mac_txt)

    print(f"[GEN OK] {win_out.name}: {len(win_txt)} ASCII chars ({len(win_txt.splitlines())} lines)")
    print(f"[GEN OK] {win_hex_out.name}: {len(win_hex_txt)} ASCII chars ({len(win_hex_txt.splitlines())} lines)")
    print(f"[GEN OK] {mac_out.name}: {len(mac_txt)} ASCII chars ({len(mac_txt.splitlines())} lines)")


if __name__ == "__main__":
    main()
