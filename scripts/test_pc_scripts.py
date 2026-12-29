#!/usr/bin/env python3
"""
Unified verification suite for Airkey PC scripts (single ultra-slim source in tools/),
Deploy-V3 Base44 offline assets, live Heredoc simulation, and optional macOS ctypes smoke.

Run cross-platform checks on Linux/macOS:
  python3 scripts/test_pc_scripts.py
Run with macOS CoreGraphics/IOKit/Carbon ctypes smoke (on macOS):
  python3 scripts/test_pc_scripts.py --macos-native
"""
from __future__ import annotations

import argparse
import os
import pathlib
import struct
import subprocess
import sys
import tempfile
import zlib

ROOT = pathlib.Path(__file__).resolve().parent.parent


def deflate_raw(data: bytes) -> bytes:
    c = zlib.compressobj(6, zlib.DEFLATED, -15)
    return c.compress(data) + c.flush()


def encode_hook_v3_frame(text: str, crc16_fn, compress: bool) -> bytes:
    raw = text.encode("utf-8")
    body = (bytes([0xFE]) + deflate_raw(raw)) if compress else raw
    crc = crc16_fn(body)
    return body + bytes([(crc >> 8) & 0xFF, crc & 0xFF])


def test_mac_clipboard_logic(native: bool) -> None:
    p = ROOT / "tools" / "macos" / "Airkey_Clipboard_Mac.command"
    src = p.read_text("utf-8").split("\n###AKCM###\n", 1)[1]
    ns = {"__name__": "test"}
    exec(compile(src, str(p), "exec"), ns)

    assert ns["crc16"](b"123456789") == 0x29B1
    sample = ("患者男，BP 120/80 mmHg，SpO₂ 98%。\n" * 6).encode("utf-8")
    crc = ns["crc16"](sample)
    asm = ns["PA"]()
    sf = bytearray(64)
    sf[0], sf[1], sf[2], sf[3], sf[4], sf[5] = 0xCC, 1, 9, 1, len(sample) & 255, len(sample) >> 8
    assert asm.feed(bytes(sf)) is None
    for sq, off in enumerate(range(0, len(sample), 58)):
        ch = sample[off : off + 58]
        df = bytearray(64)
        df[0], df[1], df[2], df[3], df[4], df[5] = 0xCC, 2, 9, len(ch), sq & 255, sq >> 8
        df[6 : 6 + len(ch)] = ch
        assert asm.feed(bytes(df)) is None
    ef = bytearray(64)
    ef[0], ef[1], ef[2], ef[3], ef[4], ef[5] = 0xCC, 3, 9, 1, crc & 255, crc >> 8
    ev = asm.feed(bytes(ef))
    assert ev is not None and ev[0] == "OK" and ev[1] == 9 and ev[2][0] == sample

    # V2 Deflate (>64 KiB plain) + 384 KiB ZipBomb guard
    v2p = ("患者男，BP 120/80 mmHg，SpO₂ 98%。\n" * 2000).encode("utf-8")
    v2w = ns["dfz"](v2p)
    v2c = ns["crc16"](v2w)
    sf2 = bytearray(64)
    sf2[0], sf2[1], sf2[2], sf2[3] = 0xCC, 1, 10, 3
    sf2[4], sf2[5], sf2[6], sf2[7] = (
        len(v2w) & 255,
        (len(v2w) >> 8) & 255,
        (len(v2w) >> 16) & 255,
        (len(v2w) >> 24) & 255,
    )
    assert asm.feed(bytes(sf2)) is None
    for sq, off in enumerate(range(0, len(v2w), 58)):
        ch = v2w[off : off + 58]
        df = bytearray(64)
        df[0], df[1], df[2], df[3], df[4], df[5] = 0xCC, 2, 10, len(ch), sq & 255, sq >> 8
        df[6 : 6 + len(ch)] = ch
        assert asm.feed(bytes(df)) is None
    ef2 = bytearray(64)
    ef2[0], ef2[1], ef2[2], ef2[3], ef2[4], ef2[5] = 0xCC, 3, 10, 3, v2c & 255, v2c >> 8
    ev2 = asm.feed(bytes(ef2))
    assert ev2 is not None and ev2[0] == "OK" and ev2[1] == 10 and ev2[2][0] == v2p

    bomb = ns["dfz"](b"0" * (420 * 1024))
    try:
        ns["ifz"](bomb)
        raise AssertionError("Clip V2 ZipBomb not rejected")
    except ValueError:
        pass

    # AKIMG multi-part packing invariants (cross-platform)
    fake_jpg = b"\xff\xd8" + bytes((i * 29) % 256 for i in range(5000)) + b"\xff\xd9"
    img_parts = ns["pack_img"](fake_jpg, 1600, 900, 2000)
    assert len(img_parts) == 3
    rebuilt = b""
    for idx, pk in enumerate(img_parts):
        assert pk[:7] == b"\xffAKIMG\x01"
        fl, iid, pi, pt, pw, ph, tc = struct.unpack("<BHBBHHH", pk[7:18])
        assert fl == 0 and pi == idx and pt == 3 and pw == 1600 and ph == 900 and tc == ns["crc16"](fake_jpg)
        rebuilt += pk[18:]
    assert rebuilt == fake_jpg

    # Auto-snip pure-image UTI filtering, byte-signature dedup & 24-item FIFO queue
    assert ns["is_pure_snip"](("public.png",)) is True
    assert ns["is_pure_snip"](("public.tiff", "NeXT TIFF v4.0 pasteboard type")) is True
    assert ns["is_pure_snip"](("public.jpeg",)) is True
    assert ns["is_pure_snip"](()) is False
    assert ns["is_pure_snip"](("public.utf8-plain-text",)) is False
    assert ns["is_pure_snip"](("public.png", "public.utf8-plain-text")) is False
    assert ns["is_pure_snip"](("public.png", "public.file-url", "NSFilenamesPboardType")) is False
    assert ns["is_pure_snip"](("public.png", "public.html")) is False
    assert ns["is_pure_snip"](("public.tiff", "public.rtf")) is False
    assert ns["is_pure_snip"](("public.tiff", "public.url")) is False

    assert ns["img_sig"](b"") == 0
    big_a = bytes((i * 37) % 256 for i in range(20000))
    big_b = bytearray(big_a); big_b[10000] ^= 0x5A
    assert ns["img_sig"](big_a) == ns["img_sig"](big_a) != 0
    assert ns["img_sig"](big_a) != ns["img_sig"](bytes(big_b))

    sq = ns["SQ"]()
    assert sq.mx == 24
    ok1, cnt1 = sq.enq(("img", b"1", ".png", True, "AUTO"))
    assert ok1 and cnt1 == 1
    it1, rem1 = sq.pop()
    assert it1[1] == b"1" and rem1 == 0
    for idx in range(24):
        ok_i, cnt_i = sq.enq(("img", f"{idx}".encode(), ".png", True, "AUTO"))
        assert ok_i and cnt_i == idx + 2  # +1 in-flight item while busy=True
    ok_ov, cnt_ov = sq.enq(("img", b"overflow", ".png", True, "AUTO"))
    assert not ok_ov and cnt_ov == 24
    assert sq.done() == 24
    it2, rem2 = sq.pop()
    assert it2[1] == b"0" and rem2 == 23
    assert sq.clear() == 23
    assert sq.done() == 0 and sq.pop() == (None, 0)

    if native:
        # Live macOS /usr/bin/sips HD downscale + JPEG encoding test
        def _mk_png(w: int, h: int) -> bytes:
            row = bytes(((i * 19) % 256) if (i % 4) != 3 else 255 for i in range(w * 4))
            raw_rows = b"".join(b"\x00" + row for _ in range(h))
            def _ck(t: bytes, d: bytes) -> bytes:
                return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)
            return b"\x89PNG\r\n\x1a\n" + _ck(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)) + _ck(b"IDAT", zlib.compress(raw_rows)) + _ck(b"IEND", b"")

        big_jpg, bw, bh = ns["enc_img"](_mk_png(2400, 1200), ".png", ns["IMGP"] * ns["IMGMX"])
        assert big_jpg is not None and big_jpg[:2] == b"\xff\xd8" and big_jpg[-2:] == b"\xff\xd9"
        assert 1024 <= max(bw, bh) <= 1600 and bw == bh * 2 and len(big_jpg) <= ns["IMGP"] * ns["IMGMX"]

        out = subprocess.check_output([str(p), "--version"], text=True).strip()
        assert ns["VER"] in out and ns["PT"] in out, f"Unexpected --version: {out}"
        assert ns["fpid"]() >= 0
        assert isinstance(ns["pb_cc"](), int) and ns["pb_cc"]() >= 0
        pts = ns["pb_types"]()
        assert isinstance(pts, tuple) and all(isinstance(x, str) for x in pts)
        io_inst = ns["IO"]()
        assert io_inst.i.IOHIDManagerCreate is not None
        assert io_inst.i.IOHIDDeviceRegisterRemovalCallback is not None
        # Verify CFRunLoopGetCurrent + CFRunLoopRunInMode work cleanly on a background worker thread
        import threading
        rl_ok = []
        def _bg_rl():
            rl = io_inst.c.CFRunLoopGetCurrent()
            io_inst.c.CFRunLoopRunInMode(io_inst.dm, 0.005, True)
            rl_ok.append(bool(rl))
        t_rl = threading.Thread(target=_bg_rl); t_rl.start(); t_rl.join(2.0)
        assert rl_ok == [True], "Background CFRunLoop smoke failed"
        hk = ns["HK"]()
        if hk.open():
            assert hk.poll() is False
            hk.close()
            assert hk.on is False
    print(f"[OK] Airkey_Clipboard_Mac.command logic tests passed (native={native})")


def test_mac_hook_logic(native: bool) -> None:
    p = ROOT / "tools" / "macos" / "Airkey_Hook_Mac.command"
    src = p.read_text("utf-8").split("\n###AKHM###\n", 1)[1]
    hns = {"__name__": "test"}
    exec(compile(src, str(p), "exec"), hns)

    assert hns["crc16"](b"123456789") == 0x29B1
    assert len(hns["KM"]) == 32 and set(hns["KM"].values()) == set(range(32))

    txt_plain = "患者男，62岁；SpO₂ 98%，BMI 24.5 kg/m²。\n第一行\tTab对齐\nEmoji😀测试!"
    txt_comp = (txt_plain + " CRP 18.6mg/L\n") * 25
    inv = {v: k for k, v in hns["KM"].items()}

    for txt, use_comp in ((txt_plain, False), (txt_comp, True)):
        raw_frame = encode_hook_v3_frame(txt, hns["crc16"], compress=use_comp)
        fsm = hns["FSM"]()
        t = 10.0
        sw, comp = fsm.key(0x50, t)
        assert sw and comp is None
        for idx, b in enumerate(raw_frame):
            hi_kc, lo_kc = inv[(b >> 4) & 0x0F], inv[16 + (b & 0x0F)]
            for kc in ((hi_kc, lo_kc) if idx % 2 == 0 else (lo_kc, hi_kc)):
                t += 0.001
                sw, comp = fsm.key(kc, t)
                assert sw and comp is None
        sw, comp = fsm.key(0x5A, t + 0.001)
        assert sw and comp == raw_frame
        assert hns["dec"](comp) == txt

    # 64 KiB ZipBomb rejection
    bomb_body = bytes([0xFE]) + deflate_raw(b"A" * 70000)
    bcrc = hns["crc16"](bomb_body)
    assert hns["dec"](bomb_body + bytes([(bcrc >> 8) & 0xFF, bcrc & 0xFF])) is None

    # Fault frame isolation (two hi keys in a row OR stray non-chord key -> swallow until F20 -> emit empty drop marker)
    fsm = hns["FSM"]()
    sw, _ = fsm.key(0x50, 50.0); assert sw
    sw, _ = fsm.key(inv[0], 50.001); assert sw
    sw, _ = fsm.key(inv[1], 50.002); assert sw
    sw, comp = fsm.key(0x5A, 50.003); assert sw and comp == b""

    sw, _ = fsm.key(0x50, 60.0); assert sw
    sw, _ = fsm.key(0x31, 60.001); assert sw and fsm.rx  # stray Space must be swallowed, not leak rest of frame
    sw, comp = fsm.key(0x5A, 60.002); assert sw and comp == b""

    # Esc & 1.5s timeout safety valves
    sw, _ = fsm.key(0x50, 100.0); assert sw and fsm.rx
    sw, _ = fsm.key(0x35, 100.1); assert not sw and not fsm.rx
    sw, _ = fsm.key(0x50, 200.0); assert sw and fsm.rx
    sw, _ = fsm.key(0x00, 202.0); assert not sw and not fsm.rx

    # UTF-16 surrogate-safe chunking (<=20 units)
    eh = "中" * 19 + "😀" + "文" * 10
    cks = hns["u16_chunks"](eh)
    assert len(cks[0]) == 19 and len(cks[1]) == 12

    if native:
        out = subprocess.check_output([str(p), "--version"], text=True).strip()
        assert hns["VER"] in out and hns["PT"] in out, f"Unexpected --version: {out}"
        nt = hns["Native"]()
        sr = nt.src()
        if sr:
            nt.c.CFRelease(sr)
    print(f"[OK] Airkey_Hook_Mac.command V3 tests passed (native={native})")


def test_assets_and_heredoc() -> None:
    win_boots = [
        ROOT / "android/app/src/main/assets/pc_scripts/Deploy_Airkey_Win.bat",
        ROOT / "android/app/src/main/assets/pc_scripts/Deploy_Airkey_Hook_Win.bat",
    ]
    mac_boots = [
        ROOT / "android/app/src/main/assets/pc_scripts/Deploy_Airkey_Mac.command",
        ROOT / "android/app/src/main/assets/pc_scripts/Deploy_Airkey_Hook_Mac.command",
    ]
    for p in win_boots:
        raw = p.read_bytes()
        assert raw.isascii(), f"{p} not ASCII"
        assert b"\r\n" in raw and b"\n" not in raw.replace(b"\r\n", b""), f"{p} must be CRLF"
    for p in mac_boots:
        assert p.read_bytes().isascii(), f"{p} not ASCII"
    for p in (
        ROOT / "tools/windows/Airkey_Clipboard_Win.bat",
        ROOT / "tools/windows/Airkey_Hook_Win.bat",
    ):
        raw = p.read_bytes()
        assert b"\r\n" in raw and b"\n" not in raw.replace(b"\r\n", b""), f"{p} must be CRLF"

    # Extract-only (including PYTHONOPTIMIZE=2) + live bash/zsh blank-terminal simulation (including CapsLock uppercase EOF99)
    with tempfile.TemporaryDirectory() as td:
        tdp = pathlib.Path(td)
        shells = [["bash", "-euo", "pipefail"]]
        if pathlib.Path("/bin/zsh").exists():
            shells.append(["/bin/zsh", "-euo", "pipefail"])
        for boot, target in (
            ("Deploy_Airkey_Mac.command", "Airkey_Clipboard_Mac.command"),
            ("Deploy_Airkey_Hook_Mac.command", "Airkey_Hook_Mac.command"),
        ):
            src_boot = ROOT / "android/app/src/main/assets/pc_scripts" / boot
            dst_boot = tdp / boot
            dst_boot.write_bytes(src_boot.read_bytes())
            os.chmod(dst_boot, 0o755)
            env_opt = dict(os.environ, PYTHONOPTIMIZE="2")
            subprocess.run([str(dst_boot), "--extract-only"], env=env_opt, check=True)
            assert (tdp / target).read_bytes() == (ROOT / "tools/macos" / target).read_bytes()

            s1_path = tdp / f"{boot}.s1.sh"
            s2_path = tdp / f"{boot}.s2.txt"
            subprocess.run(
                [
                    sys.executable,
                    str(ROOT / "scripts/extract_autodeploy_from_android.py"),
                    "--mac-boot",
                    str(src_boot),
                    "--final-name",
                    target,
                    "--out-stage1",
                    str(s1_path),
                    "--out-stage2",
                    str(s2_path),
                    "--headless",
                ],
                check=True,
            )
            s2_normal = s2_path.read_text("ascii")
            s2_caps = s2_normal.upper()  # Simulate CapsLock ON (EOF99 + uppercase B44)
            for sh in shells:
                for tag, s2_data in (("normal", s2_normal), ("caps", s2_caps)):
                    fake_home = tdp / f"home_{pathlib.Path(sh[0]).name}_{tag}_{target}"
                    fake_home.mkdir()
                    env = dict(os.environ, HOME=str(fake_home), PYTHONOPTIMIZE="2")
                    subprocess.run(sh + [str(s1_path)], input=s2_data, text=True, env=env, check=True)
                    assert (fake_home / "Downloads" / target).read_bytes() == (ROOT / "tools/macos" / target).read_bytes()
                    assert not (fake_home / "Downloads" / boot).exists()
    print("[OK] Deploy-V3 Base44/LZMA extract-only, live bash/zsh CapsLock & PYTHONOPTIMIZE=2 invariants passed!")


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--macos-native", action="store_true", help="Also verify macOS ctypes bindings")
    args = ap.parse_args()
    test_mac_clipboard_logic(args.macos_native)
    test_mac_hook_logic(args.macos_native)
    test_assets_and_heredoc()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
