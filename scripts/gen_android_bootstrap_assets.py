#!/usr/bin/env python3
"""
将 tools/ 中统一的 4 份极简 Windows / macOS PC 脚本，打包为 100% 纯 ASCII、
Deploy-V3（零 Shift Base44 + Win Deflate9 / Mac LZMA9 + SHA-256 校验）自解压引导脚本，
输出至 Android assets/pc_scripts/。

单一真源：tools/windows/ 与 tools/macos/ 直接作为唯一 PC 脚本来源，不再维护重复的完整版与精简版。
"""
from __future__ import annotations

import argparse
import hashlib
import json
import lzma
import sys
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT_DIR = ROOT / "android" / "app" / "src" / "main" / "assets" / "pc_scripts"
VERSION_FILE = ROOT / "version.json"

B44_ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyz-=[];,./"
assert len(B44_ALPHABET) == 44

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


def load_release_tag() -> str:
    data = json.loads(VERSION_FILE.read_text(encoding="utf-8"))
    p = data["protocols"]
    return f"v{data['version']} (Deploy-V{int(p['deploy'])})"


def encode_b44(data: bytes) -> str:
    """Zero-Shift Base44 (2 bytes -> 3 chars, 1 trailing byte -> 2 chars, CapsLock-immune via .lower())."""
    out: list[str] = []
    n = len(data)
    i = 0
    while i < n:
        if i + 1 < n:
            v = (data[i] << 8) | data[i + 1]
            c0 = v % 44
            v //= 44
            c1 = v % 44
            c2 = v // 44
            out.append(B44_ALPHABET[c0] + B44_ALPHABET[c1] + B44_ALPHABET[c2])
            i += 2
        else:
            v = data[i]
            out.append(B44_ALPHABET[v % 44] + B44_ALPHABET[v // 44])
            i += 1
    return "".join(out)


def decode_b44(text: str) -> bytes:
    s = "".join(text.split()).lower()
    if len(s) % 3 == 1:
        raise ValueError("Invalid Base44 length")
    out = bytearray()
    for i in range(0, len(s), 3):
        c0 = B44_ALPHABET.index(s[i])
        c1 = B44_ALPHABET.index(s[i + 1])
        if i + 2 < len(s):
            c2 = B44_ALPHABET.index(s[i + 2])
            v = c0 + c1 * 44 + c2 * 1936
            out.extend(v.to_bytes(2, "big"))
        else:
            v = c0 + c1 * 44
            out.extend(v.to_bytes(1, "big"))
    return bytes(out)


def build_win_bootstrap(raw: bytes, output_filename: str, tag: str) -> str:
    sha256 = hashlib.sha256(raw).hexdigest().lower()
    comp = zlib.compressobj(level=9, method=zlib.DEFLATED, wbits=-15)
    deflated = comp.compress(raw) + comp.flush()
    b44 = encode_b44(deflated)
    assert decode_b44(b44) == deflated
    wrapped = "\n".join(b44[i : i + 200] for i in range(0, len(b44), 200))
    lines = [
        "@echo off",
        f"rem Airkey {tag}",
        "setlocal",
        'set "F=%~f0"',
        'set "A1=%~1"',
        f'set "O=%~dp0{output_filename}"',
        f'set "H={sha256}"',
        'set "P=$ErrorActionPreference=\'Stop\';try{"',
        'set "P=%P%$t=Get-Content -LiteralPath $env:F -Raw;"',
        'set "P=%P%$b=(($t -split (\'---AK\'+\'B44---\'),2)[1] -replace \'\\s\',\'\').ToLower();"',
        f'set "P=%P%$a=\'{B44_ALPHABET}\';$m=New-Object System.Collections.Generic.List[byte];"',
        'set "P=%P%for($i=0;$i -lt $b.Length;){if($i+1 -ge $b.Length){throw \'b44\'};$x=$a.IndexOf($b[$i++]);$y=$a.IndexOf($b[$i++]);if($x -lt 0 -or $y -lt 0){throw \'b44\'};if($i -lt $b.Length){$z=$a.IndexOf($b[$i++]);if($z -lt 0){throw \'b44\'};$v=$x+$y*44+$z*1936;if($v -gt 65535){throw \'b44\'};$m.Add([byte]($v -shr 8));$m.Add([byte]($v -band 255))}else{$v=$x+$y*44;if($v -gt 255){throw \'b44\'};$m.Add([byte]$v)}};"',
        'set "P=%P%$ms=New-Object IO.MemoryStream(,$m.ToArray());$ds=New-Object IO.Compression.DeflateStream($ms,[IO.Compression.CompressionMode]0);"',
        'set "P=%P%$os=New-Object IO.MemoryStream;$ds.CopyTo($os);$r=$os.ToArray();"',
        'set "P=%P%$s=([BitConverter]::ToString([Security.Cryptography.SHA256]::Create().ComputeHash($r)) -replace \'-\',\'\').ToLower();"',
        'set "P=%P%if($s -ne $env:H){throw \'SHA mismatch\'};[IO.File]::WriteAllBytes($env:O,$r);Write-Host (\'[OK] \'+$env:O);"',
        'set "P=%P%}catch{Write-Host (\'[FAIL] \'+$_.Exception.Message);exit 1}"',
        'powershell -NoP -Ep Bypass -C "%P%"',
        "if errorlevel 1 (",
        'if /i not "%A1%"=="--extract-only" pause',
        "exit /b 1",
        ")",
        'if /i "%A1%"=="--extract-only" exit /b 0',
        'call "%O%"',
        "exit /b 0",
        "---AKB44---",
        wrapped,
        "",
    ]
    out = "\n".join(lines)
    assert out.isascii(), f"Windows bootstrap for {output_filename} must be pure ASCII"
    return out


def build_mac_bootstrap(raw: bytes, output_filename: str, tag: str) -> str:
    sha256 = hashlib.sha256(raw).hexdigest().lower()
    compressed = lzma.compress(raw, format=lzma.FORMAT_ALONE, preset=9)
    assert lzma.decompress(compressed) == raw
    b44 = encode_b44(compressed)
    assert decode_b44(b44) == compressed
    wrapped = "\n".join(b44[i : i + 200] for i in range(0, len(b44), 200))
    lines = [
        "#!/usr/bin/env bash",
        f"# Airkey {tag}",
        "set -euo pipefail",
        'D="$(cd "$(dirname "$0")" && pwd)"',
        f'O="$D/{output_filename}"',
        f'H="{sha256}"',
        'P=""',
        'for c in /opt/homebrew/bin/python3 /usr/local/bin/python3 "$(command -v python3 2>/dev/null||true)" /usr/bin/python3; do',
        '  [ -x "$c" ]||continue;[ "$c" = "/usr/bin/python3" ]&&[ "$(uname)" = "Darwin" ]&&! xcode-select -p >/dev/null 2>&1&&continue;P="$c";break',
        "done",
        '[ -n "$P" ]||{ echo "[FAIL] No python3" >&2; exit 1; }',
        f'"$P" -c \'import hashlib,lzma,os,sys; a="{B44_ALPHABET}"; t=open(sys.argv[1],"r",encoding="ascii").read(); s="".join(t.split("---AK"+"B44---",1)[1].split()).lower(); len(s)%3!=1 or sys.exit("b44"); m=bytearray(); [m.extend((a.index(s[i])+a.index(s[i+1])*44+(a.index(s[i+2])*1936 if i+2<len(s) else 0)).to_bytes(2 if i+2<len(s) else 1,"big")) for i in range(0,len(s),3)]; r=lzma.decompress(m); hashlib.sha256(r).hexdigest()==sys.argv[3] or sys.exit("SHA mismatch"); open(sys.argv[2],"wb").write(r); os.chmod(sys.argv[2],0o755); print("[OK]",sys.argv[2])\' "$0" "$O" "$H"',
        '[ "${1:-}" = "--extract-only" ] && exit 0',
        'exec "$O" "$@"',
        "---AKB44---",
        wrapped,
        "",
    ]
    out = "\n".join(lines)
    assert out.isascii(), f"macOS bootstrap for {output_filename} must be pure ASCII"
    return out


def normalize_win_crlf(src: Path) -> bytes:
    orig = src.read_bytes()
    return orig.replace(b"\r\n", b"\n").replace(b"\r", b"\n").replace(b"\n", b"\r\n")


def main() -> int:
    parser = argparse.ArgumentParser(description="生成或校验 Android 离线 PC 引导脚本资产（Deploy-V3 Base44）")
    parser.add_argument("--check", action="store_true", help="只读校验现有资产是否与 tools/ 源码及生成器完全一致")
    args = parser.parse_args()

    tag = load_release_tag()
    if not args.check:
        OUT_DIR.mkdir(parents=True, exist_ok=True)

    drift: list[str] = []

    for src, target_name, out_name in WIN_TARGETS:
        raw = normalize_win_crlf(src)
        txt = build_win_bootstrap(raw, target_name, tag)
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
        txt = build_mac_bootstrap(raw, target_name, tag)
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
        print(f"[CHECK OK] All 4 Android offline bootstrap assets match tools/ sources byte-for-byte ({tag}).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
