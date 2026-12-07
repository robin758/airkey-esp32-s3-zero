#!/usr/bin/env bash
set -euo pipefail

# Airkey ESP32-S3-Zero macOS 单文件纯键盘翻译钩子（纯系统 python3 + CoreGraphics CGEventTap，零第三方依赖）
#
# 用法：
#   1. 在 Finder 直接双击本文件（或在终端运行），首次需在「系统设置 → 隐私与安全性 → 辅助功能」勾选终端。
#   2. 手机 Airkey App 切换到「通用 · 钩子翻译（Win / Mac 零误触）」即可跨中文输入法零误触上屏。
#   3. 无需切换 macOS「Unicode 十六进制输入法」，同时兼容纯键盘固件、双向固件与手机蓝牙直连。

PY_BIN=""
for cand in /opt/homebrew/bin/python3 /usr/local/bin/python3 "$(command -v python3 2>/dev/null || true)" /usr/bin/python3; do
  if [[ -z "$cand" || ! -x "$cand" ]]; then
    continue
  fi
  if [[ "$cand" == "/usr/bin/python3" ]] && ! xcode-select -p >/dev/null 2>&1; then
    continue
  fi
  PY_BIN="$cand"
  break
done

if [[ -z "$PY_BIN" ]]; then
  echo "错误：未找到可用的 python3。请在终端执行 xcode-select --install（或安装 Homebrew Python 3）后重试。" >&2
  exit 1
fi

SCRIPT_PATH="$(cd "$(dirname "$0")" && pwd)/$(basename "$0")"
export AIRKEY_SCRIPT_PATH="$SCRIPT_PATH"

exec "$PY_BIN" -c '
import os
p = os.environ["AIRKEY_SCRIPT_PATH"]
marker = "\n###__AIRKEY_HOOK_" + "PY_START__###\n"
src = open(p, "r", encoding="utf-8").read().split(marker, 1)[1]
exec(compile(src, p, "exec"), {"__name__": "__main__", "__file__": p})
' "$@"
exit 0

###__AIRKEY_HOOK_PY_START__###
from __future__ import annotations

import argparse
import ctypes
import ctypes.util
import fcntl
import os
import queue
import signal
import sys
import tempfile
import threading
import time
from typing import Dict, List, Optional, Tuple

BASE32_ALPHABET = "abcdefghijklmnopqrstuvwxyz234567"
MAX_FRAME_CHARS = 8192
FRAME_TIMEOUT_SEC = 1.5
MAGIC_USER_DATA = 0x414B484B  # "AKHK"

# HIToolbox/Events.h 物理按键码（独立于当前输入法与 CapsLock 状态）
KVK_RETURN = 0x24
KVK_TAB = 0x30
KVK_ESCAPE = 0x35
KVK_F19 = 0x50
KVK_F20 = 0x5A

KEYCODE_TO_BASE32: Dict[int, str] = {
    0x00: "a",
    0x0B: "b",
    0x08: "c",
    0x02: "d",
    0x0E: "e",
    0x03: "f",
    0x05: "g",
    0x04: "h",
    0x22: "i",
    0x26: "j",
    0x28: "k",
    0x25: "l",
    0x2E: "m",
    0x2D: "n",
    0x1F: "o",
    0x23: "p",
    0x0C: "q",
    0x0F: "r",
    0x01: "s",
    0x11: "t",
    0x20: "u",
    0x09: "v",
    0x0D: "w",
    0x07: "x",
    0x10: "y",
    0x06: "z",
    0x13: "2",
    0x14: "3",
    0x15: "4",
    0x17: "5",
    0x16: "6",
    0x1A: "7",
}
BASE32_TO_KEYCODE: Dict[str, int] = {v: k for k, v in KEYCODE_TO_BASE32.items()}

# CoreGraphics / CoreFoundation 常量（直接核对自 macOS SDK CGEventTypes.h）
K_CG_HID_EVENT_TAP = 0
K_CG_SESSION_EVENT_TAP = 1
K_CG_HEAD_INSERT_EVENT_TAP = 0
K_CG_EVENT_TAP_OPTION_DEFAULT = 0
K_CG_EVENT_KEY_DOWN = 10
K_CG_EVENT_KEY_UP = 11
K_CG_EVENT_TAP_DISABLED_BY_TIMEOUT = 0xFFFFFFFE
K_CG_EVENT_TAP_DISABLED_BY_USER_INPUT = 0xFFFFFFFF
K_CG_KEYBOARD_EVENT_KEYCODE = 9
K_CG_EVENT_SOURCE_USER_DATA = 42
K_CG_EVENT_SOURCE_STATE_HID_SYSTEM = 1
K_CG_EVENT_SOURCE_STATE_PRIVATE = -1


def crc16_ccitt(data: bytes) -> int:
    crc = 0xFFFF
    for byte in data:
        crc ^= byte << 8
        for _ in range(8):
            if crc & 0x8000:
                crc = ((crc << 1) ^ 0x1021) & 0xFFFF
            else:
                crc = (crc << 1) & 0xFFFF
    return crc


def base32_encode_nopad(data: bytes) -> str:
    if not data:
        return ""
    out: List[str] = []
    bit_buf = 0
    bit_count = 0
    for b in data:
        bit_buf = (bit_buf << 8) | b
        bit_count += 8
        while bit_count >= 5:
            bit_count -= 5
            out.append(BASE32_ALPHABET[(bit_buf >> bit_count) & 0x1F])
    if bit_count > 0:
        out.append(BASE32_ALPHABET[(bit_buf << (5 - bit_count)) & 0x1F])
    return "".join(out)


def base32_decode_nopad(text: str) -> Optional[bytes]:
    if not text:
        return None
    out = bytearray()
    bit_buf = 0
    bit_count = 0
    for ch in text:
        o = ord(ch)
        if 97 <= o <= 122:  # 'a'..'z'
            val = o - 97
        elif 65 <= o <= 90:  # 'A'..'Z'
            val = o - 65
        elif 50 <= o <= 55:  # '2'..'7'
            val = 26 + (o - 50)
        else:
            return None
        bit_buf = (bit_buf << 5) | val
        bit_count += 5
        if bit_count >= 8:
            bit_count -= 8
            out.append((bit_buf >> bit_count) & 0xFF)
    if bit_count >= 5:
        return None
    if bit_count > 0:
        mask = (1 << bit_count) - 1
        if (bit_buf & mask) != 0:
            return None
    return bytes(out)


def encode_frame_payload(text: str) -> str:
    if not text:
        return ""
    utf8 = text.encode("utf-8")
    crc = crc16_ccitt(utf8)
    raw = utf8 + bytes([(crc >> 8) & 0xFF, crc & 0xFF])
    return base32_encode_nopad(raw)


def decode_frame_payload(payload: str) -> Tuple[Optional[str], Optional[str]]:
    if not payload or len(payload) > MAX_FRAME_CHARS:
        return None, "EMPTY_OR_TOO_LONG"
    raw = base32_decode_nopad(payload)
    if raw is None:
        return None, "BAD_BASE32"
    if len(raw) < 3:
        return None, "TOO_SHORT"
    body = raw[:-2]
    expected_crc = (raw[-2] << 8) | raw[-1]
    actual_crc = crc16_ccitt(body)
    if actual_crc != expected_crc:
        return None, f"CRC_MISMATCH(calc={actual_crc:04X},want={expected_crc:04X})"
    try:
        return body.decode("utf-8", errors="strict"), None
    except UnicodeDecodeError:
        return None, "BAD_UTF8"


def chunk_utf16_units(text: str, max_units: int = 16) -> List[List[int]]:
    """按完整 Unicode 码点切分为 ≤max_units 的 UTF-16LE 单元块，绝不拆分代理对。"""
    chunks: List[List[int]] = []
    current: List[int] = []
    for ch in text:
        raw = ch.encode("utf-16-le")
        units = [int.from_bytes(raw[i : i + 2], "little") for i in range(0, len(raw), 2)]
        if current and len(current) + len(units) > max_units:
            chunks.append(current)
            current = []
        current.extend(units)
    if current:
        chunks.append(current)
    return chunks


class FrameStateMachine:
    def __init__(self, timeout_sec: float = FRAME_TIMEOUT_SEC) -> None:
        self._timeout_sec = timeout_sec
        self._receiving = False
        self._last_key_ts = 0.0
        self._buf: List[str] = []

    @property
    def is_receiving(self) -> bool:
        return self._receiving

    def reset(self) -> None:
        self._receiving = False
        self._last_key_ts = 0.0
        self._buf.clear()

    def on_key_down(self, keycode: int, now_sec: float) -> Tuple[bool, Optional[str]]:
        """返回 (swallow, completed_payload)。"""
        if self._receiving and self._last_key_ts > 0.0 and (now_sec - self._last_key_ts) > self._timeout_sec:
            self.reset()

        if keycode == KVK_F19:
            self._buf.clear()
            self._receiving = True
            self._last_key_ts = now_sec
            return True, None

        if keycode == KVK_F20:
            completed: Optional[str] = None
            if self._receiving:
                completed = "".join(self._buf)
                self.reset()
            return True, completed

        if not self._receiving:
            return False, None

        if keycode == KVK_ESCAPE:
            # 用户按 Esc 立即复位并透传，绝不锁死键盘
            self.reset()
            return False, None

        mapped = KEYCODE_TO_BASE32.get(keycode)
        if mapped is not None:
            if len(self._buf) < MAX_FRAME_CHARS:
                self._buf.append(mapped)
                self._last_key_ts = now_sec
            else:
                self.reset()
            return True, None

        # 收到非协议键自动退出接收态并透传
        self.reset()
        return False, None


CGEventTapCallBack = ctypes.CFUNCTYPE(
    ctypes.c_void_p,
    ctypes.c_void_p,
    ctypes.c_uint32,
    ctypes.c_void_p,
    ctypes.c_void_p,
)


class MacNativeBridge:
    def __init__(self) -> None:
        as_path = ctypes.util.find_library("ApplicationServices")
        cf_path = ctypes.util.find_library("CoreFoundation")
        if not as_path or not cf_path:
            raise RuntimeError("无法加载 macOS ApplicationServices / CoreFoundation 框架")
        self.app_svc = ctypes.CDLL(as_path)
        self.cf = ctypes.CDLL(cf_path)
        self._bind()

    def _bind(self) -> None:
        a = self.app_svc
        c = self.cf

        # Accessibility 权限检查
        a.AXIsProcessTrusted.argtypes = []
        a.AXIsProcessTrusted.restype = ctypes.c_bool

        a.AXIsProcessTrustedWithOptions.argtypes = [ctypes.c_void_p]
        a.AXIsProcessTrustedWithOptions.restype = ctypes.c_bool

        # CoreFoundation 辅助
        c.CFDictionaryCreate.argtypes = [
            ctypes.c_void_p,
            ctypes.POINTER(ctypes.c_void_p),
            ctypes.POINTER(ctypes.c_void_p),
            ctypes.c_long,
            ctypes.c_void_p,
            ctypes.c_void_p,
        ]
        c.CFDictionaryCreate.restype = ctypes.c_void_p

        c.CFRelease.argtypes = [ctypes.c_void_p]
        c.CFRelease.restype = None

        c.CFMachPortCreateRunLoopSource.argtypes = [ctypes.c_void_p, ctypes.c_void_p, ctypes.c_long]
        c.CFMachPortCreateRunLoopSource.restype = ctypes.c_void_p

        c.CFMachPortIsValid.argtypes = [ctypes.c_void_p]
        c.CFMachPortIsValid.restype = ctypes.c_bool

        c.CFMachPortInvalidate.argtypes = [ctypes.c_void_p]
        c.CFMachPortInvalidate.restype = None

        c.CFRunLoopGetCurrent.argtypes = []
        c.CFRunLoopGetCurrent.restype = ctypes.c_void_p

        c.CFRunLoopAddSource.argtypes = [ctypes.c_void_p, ctypes.c_void_p, ctypes.c_void_p]
        c.CFRunLoopAddSource.restype = None

        c.CFRunLoopRemoveSource.argtypes = [ctypes.c_void_p, ctypes.c_void_p, ctypes.c_void_p]
        c.CFRunLoopRemoveSource.restype = None

        c.CFRunLoopRunInMode.argtypes = [ctypes.c_void_p, ctypes.c_double, ctypes.c_bool]
        c.CFRunLoopRunInMode.restype = ctypes.c_int32

        # CoreGraphics 事件拦截与注入
        a.CGEventTapCreate.argtypes = [
            ctypes.c_uint32,
            ctypes.c_uint32,
            ctypes.c_uint32,
            ctypes.c_uint64,
            CGEventTapCallBack,
            ctypes.c_void_p,
        ]
        a.CGEventTapCreate.restype = ctypes.c_void_p

        a.CGEventTapEnable.argtypes = [ctypes.c_void_p, ctypes.c_bool]
        a.CGEventTapEnable.restype = None

        a.CGEventTapIsEnabled.argtypes = [ctypes.c_void_p]
        a.CGEventTapIsEnabled.restype = ctypes.c_bool

        a.CGEventGetIntegerValueField.argtypes = [ctypes.c_void_p, ctypes.c_uint32]
        a.CGEventGetIntegerValueField.restype = ctypes.c_int64

        a.CGEventSetIntegerValueField.argtypes = [ctypes.c_void_p, ctypes.c_uint32, ctypes.c_int64]
        a.CGEventSetIntegerValueField.restype = None

        a.CGEventSetFlags.argtypes = [ctypes.c_void_p, ctypes.c_uint64]
        a.CGEventSetFlags.restype = None

        a.CGEventSourceCreate.argtypes = [ctypes.c_int32]
        a.CGEventSourceCreate.restype = ctypes.c_void_p

        a.CGEventSourceSetUserData.argtypes = [ctypes.c_void_p, ctypes.c_int64]
        a.CGEventSourceSetUserData.restype = None

        a.CGEventCreateKeyboardEvent.argtypes = [ctypes.c_void_p, ctypes.c_uint16, ctypes.c_bool]
        a.CGEventCreateKeyboardEvent.restype = ctypes.c_void_p

        a.CGEventKeyboardSetUnicodeString.argtypes = [
            ctypes.c_void_p,
            ctypes.c_ulong,
            ctypes.POINTER(ctypes.c_uint16),
        ]
        a.CGEventKeyboardSetUnicodeString.restype = None

        a.CGEventPost.argtypes = [ctypes.c_uint32, ctypes.c_void_p]
        a.CGEventPost.restype = None

        self.kCFRunLoopCommonModes = ctypes.c_void_p.in_dll(c, "kCFRunLoopCommonModes").value
        self.kCFRunLoopDefaultMode = ctypes.c_void_p.in_dll(c, "kCFRunLoopDefaultMode").value
        self.kCFBooleanTrue = ctypes.c_void_p.in_dll(c, "kCFBooleanTrue").value
        self.kCFTypeDictionaryKeyCallBacks = ctypes.c_void_p.in_dll(c, "kCFTypeDictionaryKeyCallBacks")
        self.kCFTypeDictionaryValueCallBacks = ctypes.c_void_p.in_dll(c, "kCFTypeDictionaryValueCallBacks")
        self.kAXTrustedCheckOptionPrompt = ctypes.c_void_p.in_dll(a, "kAXTrustedCheckOptionPrompt").value

    def is_accessibility_trusted(self, prompt: bool = False) -> bool:
        if not prompt:
            return bool(self.app_svc.AXIsProcessTrusted())
        keys = (ctypes.c_void_p * 1)(self.kAXTrustedCheckOptionPrompt)
        vals = (ctypes.c_void_p * 1)(self.kCFBooleanTrue)
        opts = self.cf.CFDictionaryCreate(
            None,
            keys,
            vals,
            1,
            ctypes.byref(self.kCFTypeDictionaryKeyCallBacks),
            ctypes.byref(self.kCFTypeDictionaryValueCallBacks),
        )
        try:
            return bool(self.app_svc.AXIsProcessTrustedWithOptions(opts))
        finally:
            if opts:
                self.cf.CFRelease(opts)

    def _create_source(self) -> ctypes.c_void_p:
        src = self.app_svc.CGEventSourceCreate(K_CG_EVENT_SOURCE_STATE_PRIVATE)
        if not src:
            src = self.app_svc.CGEventSourceCreate(K_CG_EVENT_SOURCE_STATE_HID_SYSTEM)
        if src:
            self.app_svc.CGEventSourceSetUserData(src, MAGIC_USER_DATA)
        return src

    def _post_virtual_key(self, src: ctypes.c_void_p, keycode: int) -> None:
        for is_down in (True, False):
            ev = self.app_svc.CGEventCreateKeyboardEvent(src, keycode, is_down)
            if not ev:
                continue
            try:
                self.app_svc.CGEventSetFlags(ev, 0)
                self.app_svc.CGEventSetIntegerValueField(ev, K_CG_EVENT_SOURCE_USER_DATA, MAGIC_USER_DATA)
                self.app_svc.CGEventPost(K_CG_HID_EVENT_TAP, ev)
            finally:
                self.cf.CFRelease(ev)
        time.sleep(0.004)

    def _post_unicode_units(self, src: ctypes.c_void_p, units: List[int]) -> None:
        if not units:
            return
        buf = (ctypes.c_uint16 * len(units))(*units)
        ev_down = self.app_svc.CGEventCreateKeyboardEvent(src, 0, True)
        if ev_down:
            try:
                self.app_svc.CGEventSetFlags(ev_down, 0)
                self.app_svc.CGEventSetIntegerValueField(ev_down, K_CG_EVENT_SOURCE_USER_DATA, MAGIC_USER_DATA)
                self.app_svc.CGEventKeyboardSetUnicodeString(ev_down, len(units), buf)
                self.app_svc.CGEventPost(K_CG_HID_EVENT_TAP, ev_down)
            finally:
                self.cf.CFRelease(ev_down)
        ev_up = self.app_svc.CGEventCreateKeyboardEvent(src, 0, False)
        if ev_up:
            try:
                self.app_svc.CGEventSetFlags(ev_up, 0)
                self.app_svc.CGEventSetIntegerValueField(ev_up, K_CG_EVENT_SOURCE_USER_DATA, MAGIC_USER_DATA)
                self.app_svc.CGEventPost(K_CG_HID_EVENT_TAP, ev_up)
            finally:
                self.cf.CFRelease(ev_up)
        time.sleep(0.004)

    def inject_text(self, raw_text: str) -> None:
        if not raw_text:
            return
        text = raw_text.replace("\r\n", "\n").replace("\r", "\n")
        src = self._create_source()
        try:
            segment: List[str] = []

            def flush_segment() -> None:
                if not segment:
                    return
                part = "".join(segment)
                segment.clear()
                for units in chunk_utf16_units(part, max_units=16):
                    self._post_unicode_units(src, units)

            for ch in text:
                if ch == "\n":
                    flush_segment()
                    self._post_virtual_key(src, KVK_RETURN)
                elif ch == "\t":
                    flush_segment()
                    self._post_virtual_key(src, KVK_TAB)
                else:
                    segment.append(ch)
            flush_segment()
        finally:
            if src:
                self.cf.CFRelease(src)


class MacHookRunner:
    def __init__(self, native: MacNativeBridge) -> None:
        self.native = native
        self.fsm = FrameStateMachine()
        self.swallowed_keycodes: set[int] = set()
        self.payload_queue: "queue.Queue[Optional[str]]" = queue.Queue(maxsize=256)
        self.stop_event = threading.Event()
        self.tap_ref: Optional[int] = None
        self.ok_count = 0
        self.err_count = 0
        self._callback_ref = CGEventTapCallBack(self._event_callback)

    def _event_callback(self, proxy: int, event_type: int, event: int, refcon: int) -> Optional[int]:
        try:
            if event_type in (K_CG_EVENT_TAP_DISABLED_BY_TIMEOUT, K_CG_EVENT_TAP_DISABLED_BY_USER_INPUT):
                self.fsm.reset()
                self.swallowed_keycodes.clear()
                if self.tap_ref:
                    self.native.app_svc.CGEventTapEnable(self.tap_ref, True)
                return event

            user_data = self.native.app_svc.CGEventGetIntegerValueField(event, K_CG_EVENT_SOURCE_USER_DATA)
            if user_data == MAGIC_USER_DATA:
                return event

            keycode = int(self.native.app_svc.CGEventGetIntegerValueField(event, K_CG_KEYBOARD_EVENT_KEYCODE))
            if event_type == K_CG_EVENT_KEY_DOWN:
                swallow, completed = self.fsm.on_key_down(keycode, time.monotonic())
                if completed:
                    try:
                        self.payload_queue.put_nowait(completed)
                    except queue.Full:
                        self.err_count += 1
                if swallow:
                    self.swallowed_keycodes.add(keycode)
                    return None
            elif event_type == K_CG_EVENT_KEY_UP:
                if keycode in self.swallowed_keycodes or keycode in (KVK_F19, KVK_F20):
                    self.swallowed_keycodes.discard(keycode)
                    return None

            return event
        except Exception:
            return event

    def _worker_loop(self) -> None:
        while not self.stop_event.is_set():
            try:
                payload = self.payload_queue.get(timeout=0.25)
            except queue.Empty:
                continue
            if payload is None:
                break
            text, err = decode_frame_payload(payload)
            if text is not None:
                try:
                    self.native.inject_text(text)
                    self.ok_count += 1
                    preview = text.replace("\n", "\\n")
                    if len(preview) > 28:
                        preview = preview[:28] + "…"
                    print(f"[Airkey 翻译 #{self.ok_count}] 已上屏 ({len(text)} 字): {preview}", flush=True)
                except Exception as exc:
                    self.err_count += 1
                    print(f"[Airkey 异常] 注入失败: {exc}", flush=True)
            else:
                self.err_count += 1
                print(f"[Airkey 丢弃] 帧校验未通过: {err}", flush=True)

    def run(self) -> int:
        if not self.native.is_accessibility_trusted(prompt=False):
            print("============================================================")
            print("  Airkey macOS 翻译钩子需要一次性「辅助功能」权限")
            print("============================================================")
            print("1. 已尝试弹出系统授权窗口；若未弹出，请打开：")
            print("   系统设置 → 隐私与安全性 → 辅助功能")
            print("2. 勾选「终端 / Terminal」（或你当前运行的终端 App）。")
            print("3. 勾选完成后，本窗口会自动检测到权限并立即启动（按 Ctrl+C 取消）。")
            print("")
            self.native.is_accessibility_trusted(prompt=True)
            while not self.stop_event.is_set():
                if self.native.is_accessibility_trusted(prompt=False):
                    print("[OK] 已获取辅助功能权限，正在启动键盘翻译钩子…", flush=True)
                    break
                time.sleep(1.0)
            if self.stop_event.is_set():
                return 0

        mask = (1 << K_CG_EVENT_KEY_DOWN) | (1 << K_CG_EVENT_KEY_UP)
        def create_tap_and_source(run_loop_ref):
            t = self.native.app_svc.CGEventTapCreate(
                K_CG_SESSION_EVENT_TAP,
                K_CG_HEAD_INSERT_EVENT_TAP,
                K_CG_EVENT_TAP_OPTION_DEFAULT,
                mask,
                self._callback_ref,
                None,
            )
            if not t:
                t = self.native.app_svc.CGEventTapCreate(
                    K_CG_HID_EVENT_TAP,
                    K_CG_HEAD_INSERT_EVENT_TAP,
                    K_CG_EVENT_TAP_OPTION_DEFAULT,
                    mask,
                    self._callback_ref,
                    None,
                )
            if not t:
                return None, None
            s = self.native.cf.CFMachPortCreateRunLoopSource(None, t, 0)
            if not s:
                self.native.cf.CFMachPortInvalidate(t)
                self.native.cf.CFRelease(t)
                return None, None
            self.native.cf.CFRunLoopAddSource(run_loop_ref, s, self.native.kCFRunLoopCommonModes)
            self.native.app_svc.CGEventTapEnable(t, True)
            return t, s

        def release_tap_and_source(run_loop_ref, t, s):
            if t:
                self.native.app_svc.CGEventTapEnable(t, False)
            if s:
                self.native.cf.CFRunLoopRemoveSource(run_loop_ref, s, self.native.kCFRunLoopCommonModes)
                self.native.cf.CFRelease(s)
            if t:
                self.native.cf.CFMachPortInvalidate(t)
                self.native.cf.CFRelease(t)

        run_loop = self.native.cf.CFRunLoopGetCurrent()
        tap, source = create_tap_and_source(run_loop)
        if not tap or not source:
            print(
                "[ERROR] 无法创建 CGEventTap/RunLoopSource。请确认「系统设置 → 隐私与安全性 → 辅助功能」已勾选当前终端，必要时重启终端后再试。",
                file=sys.stderr,
            )
            return 2

        self.tap_ref = tap

        worker = threading.Thread(target=self._worker_loop, name="AirkeyHookInjector", daemon=True)
        worker.start()

        print("============================================================")
        print("  Airkey macOS 翻译钩子已就绪（F19/F20 零误触模式）")
        print("============================================================")
        print("• 手机 Airkey 切换到「通用 · 钩子翻译」即可无视输入法直接打中文。")
        print("• 无需切换 macOS「Unicode 十六进制输入法」。")
        print("• 请保持本窗口开启（可最小化），按 Ctrl+C 安全退出。")
        print("", flush=True)

        last_health_check = time.monotonic()
        try:
            while not self.stop_event.is_set():
                self.native.cf.CFRunLoopRunInMode(self.native.kCFRunLoopDefaultMode, 0.25, False)
                now = time.monotonic()
                if now - last_health_check >= 2.0:
                    last_health_check = now
                    if not tap or not self.native.cf.CFMachPortIsValid(tap):
                        # 休眠唤醒/锁屏导致 tap 失效时自动重建，避免假在线无响应
                        release_tap_and_source(run_loop, tap, source)
                        self.fsm.reset()
                        self.swallowed_keycodes.clear()
                        tap, source = create_tap_and_source(run_loop)
                        self.tap_ref = tap
                        if tap:
                            print("[Airkey] 检测到系统唤醒，已自动恢复键盘翻译钩子。", flush=True)
                    elif not self.native.app_svc.CGEventTapIsEnabled(tap):
                        self.fsm.reset()
                        self.swallowed_keycodes.clear()
                        self.native.app_svc.CGEventTapEnable(tap, True)
        finally:
            self.stop_event.set()
            try:
                self.payload_queue.put_nowait(None)
            except queue.Full:
                pass
            release_tap_and_source(run_loop, tap, source)
            self.tap_ref = None
            worker.join(timeout=1.0)
            print(f"\n[Airkey] 已退出翻译钩子（累计上屏 {self.ok_count} 帧，校验丢弃 {self.err_count} 帧）。")
        return 0


def run_self_test() -> int:
    # 1. 验证 CoreGraphics / CoreFoundation 符号绑定（不依赖辅助功能权限）
    native = MacNativeBridge()
    src = native._create_source()
    if src:
        native.cf.CFRelease(src)

    # 2. 验证 32 个 Base32 键码映射完整无冲突
    assert len(KEYCODE_TO_BASE32) == 32, f"expected 32 keycodes, got {len(KEYCODE_TO_BASE32)}"
    assert set(KEYCODE_TO_BASE32.values()) == set(BASE32_ALPHABET)

    # 3. 验证 CRC-16/CCITT-FALSE 标准向量
    crc = crc16_ccitt(b"123456789")
    assert crc == 0x29B1, f"CRC mismatch: 0x{crc:04X}"

    # 4. 验证完整编解码 + 状态机回环（含中英文、上下标、换行、Tab、Emoji 代理对）
    sample = "患者男，62岁；SpO₂ 98%，BMI 24.5 kg/m²。\n第一行\tTab对齐\nEmoji😀测试!"
    encoded = encode_frame_payload(sample)
    assert encoded and all(c in BASE32_ALPHABET for c in encoded), f"invalid base32: {encoded}"

    fsm = FrameStateMachine()
    t = 10.0
    sw, comp = fsm.on_key_down(KVK_F19, t)
    assert sw and comp is None
    for ch in encoded:
        t += 0.005
        sw, comp = fsm.on_key_down(BASE32_TO_KEYCODE[ch], t)
        assert sw and comp is None
    t += 0.005
    sw, comp = fsm.on_key_down(KVK_F20, t)
    assert sw and comp == encoded

    decoded, err = decode_frame_payload(comp)
    assert decoded == sample and err is None, f"decode failed: {err}"

    # 5. 验证篡改与非规范尾部必被拦截
    tampered = encoded[:-1] + ("b" if encoded[-1] == "a" else "a")
    bad_text, _ = decode_frame_payload(tampered)
    assert bad_text is None
    extra_text, _ = decode_frame_payload(encoded + "a")
    assert extra_text is None

    # 6. 验证 UTF-16 分片绝不拆分代理对
    emoji_heavy = "中" * 15 + "😀" + "文" * 10
    chunks = chunk_utf16_units(emoji_heavy, max_units=16)
    rebuilt = b"".join(int(u).to_bytes(2, "little") for c in chunks for u in c).decode("utf-16-le")
    assert rebuilt == emoji_heavy
    assert all(len(c) <= 16 for c in chunks)
    # 第一块只能装 15 个汉字（15 UniChars），不能把 2-UniChar 的 😀 劈开
    assert len(chunks[0]) == 15 and len(chunks[1]) == 12

    # 7. 验证 Esc 与超时安全阀
    sw, _ = fsm.on_key_down(KVK_F19, 100.0)
    assert sw and fsm.is_receiving
    sw, _ = fsm.on_key_down(KVK_ESCAPE, 100.1)
    assert (not sw) and (not fsm.is_receiving)

    sw, _ = fsm.on_key_down(KVK_F19, 200.0)
    assert sw and fsm.is_receiving
    sw, _ = fsm.on_key_down(BASE32_TO_KEYCODE["a"], 202.0)
    assert (not sw) and (not fsm.is_receiving)

    print(
        f"[SELF-TEST OK] Airkey_Hook_Mac.command loaded CoreGraphics, "
        f"CRC16=0x{crc:04X}, 32-keycodes & UTF-16 surrogate chunks & safety valves OK"
    )
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description="Airkey macOS 纯键盘翻译钩子")
    parser.add_argument("--self-test", action="store_true", help="运行离线协议与 CoreGraphics 符号自检")
    args = parser.parse_args()

    if args.self_test:
        return run_self_test()

    lock_path = os.path.join(tempfile.gettempdir(), f"airkey_hook_mac_{os.getuid()}.lock")
    lock_fd = None
    try:
        raw_fd = os.open(lock_path, os.O_CREAT | os.O_RDWR | os.O_NOFOLLOW, 0o600)
        lock_fd = os.fdopen(raw_fd, "r+")
        fcntl.flock(lock_fd.fileno(), fcntl.LOCK_EX | fcntl.LOCK_NB)
    except OSError:
        if lock_fd is not None:
            try:
                lock_fd.close()
            except OSError:
                pass
        print("[Airkey] 翻译钩子已在运行中，无需重复启动。")
        return 0

    native = MacNativeBridge()
    runner = MacHookRunner(native)

    def handle_sig(signum: int, frame: object) -> None:
        runner.stop_event.set()

    signal.signal(signal.SIGINT, handle_sig)
    signal.signal(signal.SIGTERM, handle_sig)
    if hasattr(signal, "SIGHUP"):
        signal.signal(signal.SIGHUP, handle_sig)

    try:
        return runner.run()
    finally:
        try:
            fcntl.flock(lock_fd.fileno(), fcntl.LOCK_UN)
        except OSError:
            pass
        lock_fd.close()


if __name__ == "__main__":
    raise SystemExit(main())
