#!/usr/bin/env python3
"""
将 Windows / macOS 双向剪贴板助手与纯键盘翻译钩子单文件脚本，打包为 100% 纯 ASCII、
自带 SHA-256 完整性校验的自解压引导脚本，同步输出至 Android assets/pc_scripts/。

生成清单（共 4 个纯 ASCII 资产）：
  - Deploy_Airkey_Win.bat         -> 还原 Airkey_Clipboard_Win.bat
  - Deploy_Airkey_Mac.command     -> 还原 Airkey_Clipboard_Mac.command
  - Deploy_Airkey_Hook_Win.bat    -> 还原 Airkey_Hook_Win.bat
  - Deploy_Airkey_Hook_Mac.command -> 还原 Airkey_Hook_Mac.command

设计目的：
  当目标 Windows/macOS 电脑未联网或禁 U 盘时，可直接通过 Airkey App（纯键盘模拟）
  将纯 ASCII 引导脚本“敲”进记事本/文本编辑，改名为 .bat 或 .command 后双击，
  即可自动校验防丢字并还原出完整单文件脚本并启动。
"""

import base64
import gzip
import hashlib
import textwrap
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT_DIR = ROOT / "android" / "app" / "src" / "main" / "assets" / "pc_scripts"

WIN_TARGETS = [
    (
        ROOT / "tools" / "windows" / "Airkey_Clipboard_Win.bat",
        "Airkey_Clipboard_Win.bat",
        "Deploy_Airkey_Win.bat",
    ),
    (
        ROOT / "tools" / "windows" / "Airkey_Hook_Win.bat",
        "Airkey_Hook_Win.bat",
        "Deploy_Airkey_Hook_Win.bat",
    ),
]

MAC_TARGETS = [
    (
        ROOT / "tools" / "macos" / "Airkey_Clipboard_Mac.command",
        "Airkey_Clipboard_Mac.command",
        "Deploy_Airkey_Mac.command",
    ),
    (
        ROOT / "tools" / "macos" / "Airkey_Hook_Mac.command",
        "Airkey_Hook_Mac.command",
        "Deploy_Airkey_Hook_Mac.command",
    ),
]


def encode_payload(raw: bytes) -> tuple[str, str]:
    sha256 = hashlib.sha256(raw).hexdigest().lower()
    gz = gzip.compress(raw, compresslevel=9, mtime=0)
    b64 = base64.b64encode(gz).decode("ascii")
    wrapped = "\n".join(textwrap.wrap(b64, 76))
    return sha256, wrapped


def build_win_bootstrap(raw: bytes, output_filename: str) -> str:
    sha256, wrapped = encode_payload(raw)
    # 拆为每行 <= 78 字符的短 PowerShell 语句，避免低速键盘离线部署时单行触发超时
    lines = [
        "@echo off",
        "setlocal",
        'set "SRC=%~f0"',
        f'set "OUT=%~dp0{output_filename}"',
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
    assert out.isascii(), f"Windows bootstrap for {output_filename} must be pure ASCII"
    return out


def build_mac_bootstrap(raw: bytes, output_filename: str) -> str:
    sha256, wrapped = encode_payload(raw)
    lines = [
        "#!/usr/bin/env bash",
        "set -euo pipefail",
        'DIR="$(cd "$(dirname "$0")" && pwd)"',
        f'OUT="$DIR/{output_filename}"',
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
    assert out.isascii(), f"macOS bootstrap for {output_filename} must be pure ASCII"
    return out


def main() -> None:
    OUT_DIR.mkdir(parents=True, exist_ok=True)

    for src, target_name, out_name in WIN_TARGETS:
        raw = src.read_bytes()
        assert b"\r\n" in raw and b"\n" not in raw.replace(b"\r\n", b""), (
            f"{src.name} must use CRLF line endings for Windows cmd.exe"
        )
        txt = build_win_bootstrap(raw, target_name)
        out_path = OUT_DIR / out_name
        with open(out_path, "w", encoding="ascii", newline="\r\n") as f:
            f.write(txt)
        print(f"[GEN OK] {out_name}: {len(txt)} ASCII chars ({len(txt.splitlines())} lines) -> {target_name}")

    for src, target_name, out_name in MAC_TARGETS:
        raw = src.read_bytes()
        txt = build_mac_bootstrap(raw, target_name)
        out_path = OUT_DIR / out_name
        with open(out_path, "w", encoding="ascii", newline="\n") as f:
            f.write(txt)
        print(f"[GEN OK] {out_name}: {len(txt)} ASCII chars ({len(txt.splitlines())} lines) -> {target_name}")


if __name__ == "__main__":
    main()
