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

import argparse
import base64
import hashlib
import sys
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


def encode_deflate_b32(raw: bytes) -> tuple[str, str]:
    """Deflate level 9 + 零 Shift 纯小写 Base32（a-z, 2-7，无 '=' 填充，免疫 CapsLock 与 Shift 抖动）。"""
    sha256 = hashlib.sha256(raw).hexdigest().lower()
    comp = zlib.compressobj(level=9, method=zlib.DEFLATED, wbits=-15)
    deflated = comp.compress(raw) + comp.flush()
    b32 = base64.b32encode(deflated).decode("ascii").lower().rstrip("=")
    wrapped = "\n".join(textwrap.wrap(b32, 96))
    return sha256, wrapped


def build_win_bootstrap(raw: bytes, output_filename: str) -> str:
    sha256, wrapped = encode_deflate_b32(raw)
    lines = [
        "@echo off",
        "setlocal",
        'set "F=%~f0"',
        'set "A1=%~1"',
        f'set "O=%~dp0{output_filename}"',
        f'set "H={sha256}"',
        'set "P=$ErrorActionPreference=\'Stop\';try{"',
        'set "P=%P%$t=Get-Content -LiteralPath $env:F -Raw;"',
        'set "P=%P%$b=(($t -split (\'---AK\'+\'B32---\'),2)[1] -replace \'\\s\',\'\').ToLower();"',
        'set "P=%P%$m=New-Object System.Collections.Generic.List[byte];$f=0;$c=0;foreach($k in $b.ToCharArray()){$v=[int]$k;if($v -ge 97 -and $v -le 122){$v-=97}elseif($v -ge 50 -and $v -le 55){$v-=24}else{throw \'bad b32\'};$f=(($f -shl 5) -bor $v);$c+=5;if($c -ge 8){$c-=8;$m.Add([byte](($f -shr $c) -band 255));$f=$f -band 255}};"',
        'set "P=%P%$ms=New-Object IO.MemoryStream(,$m.ToArray());$ds=New-Object IO.Compression.DeflateStream($ms,[IO.Compression.CompressionMode]0);"',
        'set "P=%P%$os=New-Object IO.MemoryStream;$ds.CopyTo($os);$r=$os.ToArray();"',
        'set "P=%P%$s=[BitConverter]::ToString([Security.Cryptography.SHA256]::Create().ComputeHash($r));"',
        'set "P=%P%if(($s -replace \'-\',\'\').ToLower() -ne $env:H){throw \'SHA mismatch\'};"',
        'set "P=%P%[IO.File]::WriteAllBytes($env:O,$r);Write-Host (\'[OK] \'+$env:O);"',
        'set "P=%P%}catch{Write-Host (\'[FAIL] \'+$_.Exception.Message);exit 1}"',
        'powershell -NoP -Ep Bypass -C "%P%"',
        "if errorlevel 1 (pause & exit /b 1)",
        'if /i "%A1%"=="--extract-only" exit /b 0',
        'call "%O%"',
        "exit /b 0",
        "---AKB32---",
        wrapped,
        "",
    ]
    out = "\n".join(lines)
    assert out.isascii(), f"Windows bootstrap for {output_filename} must be pure ASCII"
    return out


def build_mac_bootstrap(raw: bytes, output_filename: str) -> str:
    sha256, wrapped = encode_deflate_b32(raw)
    lines = [
        "#!/usr/bin/env bash",
        "set -euo pipefail",
        'D="$(cd "$(dirname "$0")" && pwd)"',
        f'O="$D/{output_filename}"',
        f'H="{sha256}"',
        'P=""',
        'for c in /opt/homebrew/bin/python3 /usr/local/bin/python3 "$(command -v python3 2>/dev/null||true)" /usr/bin/python3; do',
        '  [ -x "$c" ]||continue;[ "$c" = "/usr/bin/python3" ]&&! xcode-select -p >/dev/null 2>&1&&continue;P="$c";break',
        "done",
        '[ -n "$P" ]||{ echo "[FAIL] No python3" >&2; exit 1; }',
        '"$P" -c \'import base64,hashlib,os,sys,zlib; t=open(sys.argv[1],"r",encoding="ascii").read(); s="".join(t.split("---AK"+"B32---",1)[1].split()).upper(); r=zlib.decompress(base64.b32decode(s+"="*(-len(s)%8)),-15); assert hashlib.sha256(r).hexdigest()==sys.argv[3],"SHA mismatch"; open(sys.argv[2],"wb").write(r); os.chmod(sys.argv[2],0o755); print("[OK]",sys.argv[2])\' "$0" "$O" "$H"',
        '[ "${1:-}" = "--extract-only" ] && exit 0',
        'exec "$O" "$@"',
        "---AKB32---",
        wrapped,
        "",
    ]
    out = "\n".join(lines)
    assert out.isascii(), f"macOS bootstrap for {output_filename} must be pure ASCII"
    return out


def normalize_win_crlf(src: Path, write_back: bool = False) -> bytes:
    orig = src.read_bytes()
    raw = orig.replace(b"\r\n", b"\n").replace(b"\r", b"\n").replace(b"\n", b"\r\n")
    if write_back and raw != orig:
        src.write_bytes(raw)
    return raw


def main() -> int:
    parser = argparse.ArgumentParser(description="生成或校验 Android 离线 PC 引导脚本资产")
    parser.add_argument("--check", action="store_true", help="只读校验现有资产是否与模板及生成器完全一致")
    args = parser.parse_args()

    if not args.check:
        OUT_DIR.mkdir(parents=True, exist_ok=True)

    drift: list[str] = []

    for src, target_name, out_name in WIN_TARGETS:
        raw = normalize_win_crlf(src, write_back=False)
        txt = build_win_bootstrap(raw, target_name)
        expected_bytes = txt.replace("\r\n", "\n").replace("\n", "\r\n").encode("ascii")
        out_path = OUT_DIR / out_name
        if args.check:
            if not out_path.exists() or out_path.read_bytes() != expected_bytes:
                drift.append(out_name)
        else:
            if not out_path.exists() or out_path.read_bytes() != expected_bytes:
                out_path.write_bytes(expected_bytes)
            print(f"[GEN OK] {out_name:32s}: {len(txt):5d} ASCII chars ({len(txt.splitlines()):3d} lines) -> {target_name} ({len(raw)}B)")

    for src, target_name, out_name in MAC_TARGETS:
        raw = src.read_bytes().replace(b"\r\n", b"\n")
        txt = build_mac_bootstrap(raw, target_name)
        expected_bytes = txt.replace("\r\n", "\n").encode("ascii")
        out_path = OUT_DIR / out_name
        if args.check:
            if not out_path.exists() or out_path.read_bytes() != expected_bytes:
                drift.append(out_name)
        else:
            if not out_path.exists() or out_path.read_bytes() != expected_bytes:
                out_path.write_bytes(expected_bytes)
            print(f"[GEN OK] {out_name:32s}: {len(txt):5d} ASCII chars ({len(txt.splitlines()):3d} lines) -> {target_name} ({len(raw)}B)")

    if args.check:
        if drift:
            print(f"[CHECK FAIL] Out-of-sync assets: {', '.join(drift)}. Run: python3 scripts/gen_android_bootstrap_assets.py", file=sys.stderr)
            return 1
        print("[CHECK OK] All 4 Android offline bootstrap assets match templates and generator byte-for-byte.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
