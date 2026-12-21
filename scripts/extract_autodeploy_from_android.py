#!/usr/bin/env python3
"""Extract Windows/macOS blank-terminal auto-deploy commands directly from OutputSessionController.kt.

Single source of truth for CI (verify-tools.yml & build-android.yml): ensures tests always execute
the exact stage1 / Heredoc commands shipped in the Android app, preventing silent test/code drift.
"""
from __future__ import annotations

import argparse
import pathlib
import re
import sys

REPO_ROOT = pathlib.Path(__file__).resolve().parent.parent
CONTROLLER_PATH = (
    REPO_ROOT
    / "android/app/src/main/java/com/hidble/phonekeyboard/OutputSessionController.kt"
)
ASSETS_DIR = REPO_ROOT / "android/app/src/main/assets/pc_scripts"


def unescape_kotlin_string(raw: str) -> str:
    """Decode a Kotlin double-quoted string literal (keeping $ident placeholders intact)."""
    out: list[str] = []
    i = 0
    n = len(raw)
    while i < n:
        ch = raw[i]
        if ch == "\\" and i + 1 < n:
            nxt = raw[i + 1]
            if nxt == '"':
                out.append('"')
            elif nxt == "\\":
                out.append("\\")
            elif nxt == "$":
                out.append("$")
            elif nxt == "n":
                out.append("\n")
            elif nxt == "r":
                out.append("\r")
            elif nxt == "t":
                out.append("\t")
            else:
                raise ValueError(f"Unsupported escape sequence \\{nxt} in: {raw}")
            i += 2
        else:
            out.append(ch)
            i += 1
    return "".join(out)


def parse_kotlin_string_literals(block: str) -> list[str]:
    """Extract top-level double-quoted Kotlin string literals from a listOf(...) or add(...) block."""
    literals: list[str] = []
    i = 0
    n = len(block)
    while i < n:
        if block[i] == '"':
            i += 1
            start = i
            while i < n:
                if block[i] == "\\":
                    i += 2
                    continue
                if block[i] == '"':
                    break
                i += 1
            if i >= n:
                raise ValueError("Unterminated Kotlin string literal")
            literals.append(unescape_kotlin_string(block[start:i]))
            i += 1
        else:
            i += 1
    return literals


def extract_win_stage1_template(src: str) -> tuple[list[str], str]:
    fn_match = re.search(
        r"internal fun buildWinCmdAutoDeployPlan\b.*?(?=\n        internal fun |\n    \})",
        src,
        flags=re.S,
    )
    if not fn_match:
        raise RuntimeError("Could not locate buildWinCmdAutoDeployPlan in OutputSessionController.kt")
    fn_body = fn_match.group(0)

    stage1_match = re.search(r"val stage1 = listOf\((.*?)\n            \)", fn_body, flags=re.S)
    if not stage1_match:
        raise RuntimeError("Could not locate stage1 listOf(...) in buildWinCmdAutoDeployPlan")
    lines = parse_kotlin_string_literals(stage1_match.group(1))
    if len(lines) < 8:
        raise RuntimeError(f"Unexpected stage1 line count: {len(lines)}")

    sentinel_match = re.search(r'add\("([A-Za-z0-9_]+)"\)', fn_body)
    if not sentinel_match:
        raise RuntimeError("Could not locate stage2 EOF sentinel in buildWinCmdAutoDeployPlan")
    sentinel = sentinel_match.group(1)
    return lines, sentinel


def extract_mac_heredoc_template(src: str) -> tuple[list[str], str]:
    fn_match = re.search(
        r"internal fun buildMacHeredocAutoDeployLines\b.*?(?=\n    \})",
        src,
        flags=re.S,
    )
    if not fn_match:
        raise RuntimeError("Could not locate buildMacHeredocAutoDeployLines in OutputSessionController.kt")
    fn_body = fn_match.group(0)

    body_match = re.search(r"return buildList\([^)]*\)\s*\{(.*?)\n            \}", fn_body, flags=re.S)
    if not body_match:
        raise RuntimeError("Could not locate return buildList block in buildMacHeredocAutoDeployLines")
    lits = parse_kotlin_string_literals(body_match.group(1))
    if len(lits) != 3:
        raise RuntimeError(f"Expected 3 string literals (2 header lines + EOF sentinel), got {len(lits)}")
    return lits[:2], lits[2]


def build_win_plan(boot_path: pathlib.Path, restored_name: str, src: str) -> tuple[list[str], list[str]]:
    raw_lines = boot_path.read_text("ascii").replace("\r\n", "\n").split("\n")
    h_line = next((ln for ln in raw_lines if ln.startswith('set "H=') and ln.endswith('"')), None)
    if not h_line:
        raise RuntimeError(f"Missing SHA-256 line in {boot_path}")
    sha256 = h_line[len('set "H=') : -1].strip()
    if len(sha256) != 64:
        raise RuntimeError(f"Invalid SHA-256 length in {boot_path}: {sha256}")
    try:
        m_idx = raw_lines.index("---AKB64---")
    except ValueError as exc:
        raise RuntimeError(f"Missing ---AKB64--- marker in {boot_path}") from exc
    b64_lines = [ln for ln in raw_lines[m_idx + 1 :] if ln.strip()]
    if not b64_lines:
        raise RuntimeError(f"Empty Base64 payload in {boot_path}")

    tpl_lines, sentinel = extract_win_stage1_template(src)
    stage1 = [
        ln.replace("$restoredFileName", restored_name).replace("$sha256", sha256)
        for ln in tpl_lines
    ]
    stage2 = b64_lines + [sentinel]
    return stage1, stage2


def build_mac_heredoc(
    boot_path: pathlib.Path,
    target_name: str,
    final_name: str,
    src: str,
    headless: bool,
) -> str:
    script_lines = boot_path.read_text("ascii").replace("\r\n", "\n").split("\n")
    while script_lines and script_lines[-1] == "":
        script_lines.pop()

    headers, sentinel = extract_mac_heredoc_template(src)
    rendered = [
        ln.replace("$targetFileName", target_name).replace("$finalName", final_name)
        for ln in headers
    ]
    if headless:
        finder_suffix = ' && open -R "$o"'
        if not rendered[1].endswith(finder_suffix):
            raise RuntimeError(f"Expected macOS Heredoc line 2 to end with {finder_suffix!r}, got: {rendered[1]!r}")
        rendered[1] = rendered[1][: -len(finder_suffix)] + ' && test -f "$o"'

    all_lines = rendered + script_lines + [sentinel]
    return "\n".join(all_lines) + "\n"


def run_check(src: str) -> None:
    win_tpl, win_eof = extract_win_stage1_template(src)
    assert len(win_tpl) == 12, f"Expected 12 Windows stage1 lines, got {len(win_tpl)}"
    assert any("$restoredFileName" in ln for ln in win_tpl), "Missing $restoredFileName in Windows stage1"
    assert any("$sha256" in ln for ln in win_tpl), "Missing $sha256 in Windows stage1"
    assert win_tpl[-1].startswith("powershell "), f"Unexpected final Windows stage1 line: {win_tpl[-1]}"
    assert win_eof == "EOF_AK", f"Unexpected Windows EOF sentinel: {win_eof}"

    mac_hdr, mac_eof = extract_mac_heredoc_template(src)
    assert "$targetFileName" in mac_hdr[0] and "$finalName" in mac_hdr[0]
    assert mac_hdr[1].endswith(' && open -R "$o"')
    assert mac_eof == "EOF_AK", f"Unexpected macOS EOF sentinel: {mac_eof}"

    for boot_name, restored in (
        ("Deploy_Airkey_Win.bat", "Airkey_Clipboard_Win.bat"),
        ("Deploy_Airkey_Hook_Win.bat", "Airkey_Hook_Win.bat"),
    ):
        s1, s2 = build_win_plan(ASSETS_DIR / boot_name, restored, src)
        assert all(ln.isascii() for ln in s1), f"Non-ASCII in Windows stage1 for {boot_name}"
        assert s2[-1] == win_eof and len(s2) > 5

    for boot_name, final_name in (
        ("Deploy_Airkey_Mac.command", "Airkey_Clipboard_Mac.command"),
        ("Deploy_Airkey_Hook_Mac.command", "Airkey_Hook_Mac.command"),
    ):
        heredoc = build_mac_heredoc(ASSETS_DIR / boot_name, boot_name, final_name, src, headless=True)
        assert heredoc.isascii(), f"Non-ASCII in macOS Heredoc for {boot_name}"
        assert ' && test -f "$o"\n' in heredoc

    print("[OK] OutputSessionController.kt auto-deploy templates parsed and verified against all 4 assets!")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="Validate Android auto-deploy templates against assets")
    parser.add_argument("--win-boot", type=pathlib.Path, help="Path to Deploy_Airkey*_Win.bat")
    parser.add_argument("--restored-name", help="Restored Windows .bat filename")
    parser.add_argument("--out-stage1", type=pathlib.Path, help="Output path for Windows stage1 .cmd")
    parser.add_argument("--out-stage2", type=pathlib.Path, help="Output path for Windows stage2 lines")
    parser.add_argument("--mac-boot", type=pathlib.Path, help="Path to Deploy_Airkey*_Mac.command")
    parser.add_argument("--target-name", help="Temporary macOS bootstrap filename")
    parser.add_argument("--final-name", help="Final macOS script filename")
    parser.add_argument("--headless", action="store_true", help="Replace Finder open -R with test -f for CI")
    args = parser.parse_args()

    src = CONTROLLER_PATH.read_text("utf-8")

    if args.check:
        run_check(src)
        return 0

    if args.win_boot:
        if not (args.restored_name and args.out_stage1 and args.out_stage2):
            parser.error("--win-boot requires --restored-name, --out-stage1, and --out-stage2")
        s1, s2 = build_win_plan(args.win_boot, args.restored_name, src)
        args.out_stage1.write_bytes(("\r\n".join(s1) + "\r\n").encode("ascii"))
        args.out_stage2.write_bytes(("\n".join(s2) + "\n").encode("ascii"))
        return 0

    if args.mac_boot:
        if not (args.target_name and args.final_name):
            parser.error("--mac-boot requires --target-name and --final-name")
        sys.stdout.write(build_mac_heredoc(args.mac_boot, args.target_name, args.final_name, src, args.headless))
        return 0

    parser.print_help()
    return 2


if __name__ == "__main__":
    raise SystemExit(main())
