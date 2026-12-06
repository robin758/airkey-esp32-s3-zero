#!/usr/bin/env python3
"""
将 scripts/offline_templates/ 中的极致精简 Windows / macOS 离线脚本，打包为 100% 纯 ASCII、
自带 SHA-256 完整性校验的自解压引导脚本，输出至 Android assets/pc_scripts/。

生成清单（共 4 个极致精简纯 ASCII 资产）：
  - Deploy_Airkey_Win.bat          -> 还原极简离线版 Airkey_Clipboard_Win.bat
  - Deploy_Airkey_Mac.command      -> 还原极简离线版 Airkey_Clipboard_Mac.command
  - Deploy_Airkey_Hook_Win.bat     -> 还原极简离线版 Airkey_Hook_Win.bat
  - Deploy_Airkey_Hook_Mac.command -> 还原极简离线版 Airkey_Hook_Mac.command

说明：
  - tools/ 下的完整版脚本保留全部注释、精美手绘托盘图标与 --self-test，供直接拷贝使用；
  - 离线引导包专用 scripts/offline_templates/*_Lite.*，在保留全部核心稳定加固（Overlapped I/O
    缓冲钉住、CRC-16、IOKit CFRetain/CFRelease、WH_KEYBOARD_LL/CGEventTap 防回环与 Esc/1.5s
    安全阀）的前提下，将键盘传输字符数压缩至原来的 ~35%–50%，显著减轻老旧电脑记事本输入负担。
"""

import base64
import gzip
import hashlib
import textwrap
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
TPL_DIR = ROOT / "scripts" / "offline_templates"
OUT_DIR = ROOT / "android" / "app" / "src" / "main" / "assets" / "pc_scripts"

WIN_TARGETS = [
    (
        TPL_DIR / "Airkey_Clipboard_Win_Lite.bat",
        "Airkey_Clipboard_Win.bat",
        "Deploy_Airkey_Win.bat",
    ),
    (
        TPL_DIR / "Airkey_Hook_Win_Lite.bat",
        "Airkey_Hook_Win.bat",
        "Deploy_Airkey_Hook_Win.bat",
    ),
]

MAC_TARGETS = [
    (
        TPL_DIR / "Airkey_Clipboard_Mac_Lite.command",
        "Airkey_Clipboard_Mac.command",
        "Deploy_Airkey_Mac.command",
    ),
    (
        TPL_DIR / "Airkey_Hook_Mac_Lite.command",
        "Airkey_Hook_Mac.command",
        "Deploy_Airkey_Hook_Mac.command",
    ),
]


def encode_deflate_raw(raw: bytes) -> tuple[str, str]:
    sha256 = hashlib.sha256(raw).hexdigest().lower()
    comp = zlib.compressobj(level=9, method=zlib.DEFLATED, wbits=-15)
    deflated = comp.compress(raw) + comp.flush()
    b64 = base64.b64encode(deflated).decode("ascii")
    wrapped = "\n".join(textwrap.wrap(b64, 96))
    return sha256, wrapped


def encode_gzip(raw: bytes) -> tuple[str, str]:
    sha256 = hashlib.sha256(raw).hexdigest().lower()
    gz = gzip.compress(raw, compresslevel=9, mtime=0)
    b64 = base64.b64encode(gz).decode("ascii")
    wrapped = "\n".join(textwrap.wrap(b64, 96))
    return sha256, wrapped


def build_win_bootstrap(raw: bytes, output_filename: str) -> str:
    sha256, wrapped = encode_deflate_raw(raw)
    lines = [
        "@echo off",
        "setlocal",
        'set "F=%~f0"',
        f'set "O=%~dp0{output_filename}"',
        f'set "H={sha256}"',
        'set "P=$ErrorActionPreference=\'Stop\';try{"',
        'set "P=%P%$t=Get-Content -LiteralPath $env:F -Raw;"',
        'set "P=%P%$b=($t -split (\'---AK\'+\'B64---\'),2)[1] -replace \'\\s\',\'\';"',
        'set "P=%P%$ms=New-Object IO.MemoryStream(,[Convert]::FromBase64String($b));"',
        'set "P=%P%$cm=[IO.Compression.CompressionMode]0;$ds=New-Object IO.Compression.DeflateStream($ms,$cm);"',
        'set "P=%P%$os=New-Object IO.MemoryStream;$ds.CopyTo($os);$r=$os.ToArray();"',
        'set "P=%P%$s=[BitConverter]::ToString([Security.Cryptography.SHA256]::Create().ComputeHash($r));"',
        'set "P=%P%if(($s -replace \'-\',\'\').ToLower() -ne $env:H){throw \'SHA mismatch\'};"',
        'set "P=%P%[IO.File]::WriteAllBytes($env:O,$r);Write-Host (\'[OK] \'+$env:O);"',
        'set "P=%P%}catch{Write-Host (\'[FAIL] \'+$_.Exception.Message);exit 1}"',
        'powershell -NoP -Ep Bypass -C "%P%"',
        "if errorlevel 1 (pause & exit /b 1)",
        'if /i "%~1"=="--extract-only" exit /b 0',
        'call "%O%"',
        "exit /b 0",
        "---AKB64---",
        wrapped,
        "",
    ]
    out = "\n".join(lines)
    assert out.isascii(), f"Windows bootstrap for {output_filename} must be pure ASCII"
    return out


def build_mac_bootstrap(raw: bytes, output_filename: str) -> str:
    sha256, wrapped = encode_gzip(raw)
    lines = [
        "#!/usr/bin/env bash",
        "set -euo pipefail",
        'D="$(cd "$(dirname "$0")" && pwd)"',
        f'O="$D/{output_filename}"',
        f'H="{sha256}"',
        'M="---AK""B64---"',
        'F="-D"; echo "" | base64 -D >/dev/null 2>&1 || F="-d"',
        'trap \'rm -f "$O.t"\' EXIT',
        'awk -v m="$M" \'{sub(/\\r$/,"")} f{print} $0==m{f=1}\' "$0" | tr -d \' \\r\\n\\t\' | base64 "$F" | gunzip > "$O.t"',
        'G="$(shasum -a 256 "$O.t" | awk \'{print $1}\')"',
        '[ "$G" = "$H" ] || { echo "[FAIL] SHA mismatch"; exit 1; }',
        'mv "$O.t" "$O"; trap - EXIT; chmod +x "$O"; echo "[OK] $O"',
        '[ "${1:-}" = "--extract-only" ] && exit 0',
        'exec "$O" "$@"',
        "---AKB64---",
        wrapped,
        "",
    ]
    out = "\n".join(lines)
    assert out.isascii(), f"macOS bootstrap for {output_filename} must be pure ASCII"
    return out


def normalize_win_crlf(src: Path) -> bytes:
    raw = src.read_bytes().replace(b"\r\n", b"\n").replace(b"\r", b"\n").replace(b"\n", b"\r\n")
    src.write_bytes(raw)
    return raw


def main() -> None:
    OUT_DIR.mkdir(parents=True, exist_ok=True)

    for src, target_name, out_name in WIN_TARGETS:
        raw = normalize_win_crlf(src)
        txt = build_win_bootstrap(raw, target_name)
        out_path = OUT_DIR / out_name
        with open(out_path, "w", encoding="ascii", newline="\r\n") as f:
            f.write(txt)
        print(f"[GEN OK] {out_name:32s}: {len(txt):5d} ASCII chars ({len(txt.splitlines()):3d} lines) -> {target_name} ({len(raw)}B)")

    for src, target_name, out_name in MAC_TARGETS:
        raw = src.read_bytes().replace(b"\r\n", b"\n")
        src.write_bytes(raw)
        txt = build_mac_bootstrap(raw, target_name)
        out_path = OUT_DIR / out_name
        with open(out_path, "w", encoding="ascii", newline="\n") as f:
            f.write(txt)
        print(f"[GEN OK] {out_name:32s}: {len(txt):5d} ASCII chars ({len(txt.splitlines()):3d} lines) -> {target_name} ({len(raw)}B)")


if __name__ == "__main__":
    main()
