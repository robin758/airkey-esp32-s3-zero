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
import zlib
from typing import Dict, List, Optional, Tuple

HOOK_V3_DEFLATE_MAGIC = 0xFE
MAX_FRAME_BYTES = 2048
MAX_DECOMPRESSED_BYTES = 65536
FRAME_TIMEOUT_SEC = 1.5
MAGIC_USER_DATA = 0x414B484B  # "AKHK"

# HIToolbox/Events.h 物理按键码（独立于当前输入法与 CapsLock 状态）
KVK_RETURN = 0x24
KVK_TAB = 0x30
KVK_ESCAPE = 0x35
KVK_F19 = 0x50
KVK_F20 = 0x5A

# 钩子 V3 双键 16x16 零序和弦映射：
#   Bank H (0..15):  a..p   （高位半字节）
#   Bank L (16..31): q..z, 2..7 （低位半字节，与 Bank H 完全互斥，100% 顺序无关）
KEYCODE_TO_SLOT: Dict[int, int] = {
    0x00: 0,   # a (H0)
    0x0B: 1,   # b (H1)
    0x08: 2,   # c (H2)
    0x02: 3,   # d (H3)
    0x0E: 4,   # e (H4)
    0x03: 5,   # f (H5)
    0x05: 6,   # g (H6)
    0x04: 7,   # h (H7)
    0x22: 8,   # i (H8)
    0x26: 9,   # j (H9)
    0x28: 10,  # k (H10)
    0x25: 11,  # l (H11)
    0x2E: 12,  # m (H12)
    0x2D: 13,  # n (H13)
    0x1F: 14,  # o (H14)
    0x23: 15,  # p (H15)
    0x0C: 16,  # q (L0)
    0x0F: 17,  # r (L1)
    0x01: 18,  # s (L2)
    0x11: 19,  # t (L3)
    0x20: 20,  # u (L4)
    0x09: 21,  # v (L5)
    0x0D: 22,  # w (L6)
    0x07: 23,  # x (L7)
    0x10: 24,  # y (L8)
    0x06: 25,  # z (L9)
    0x13: 26,  # 2 (L10)
    0x14: 27,  # 3 (L11)
    0x15: 28,  # 4 (L12)
    0x17: 29,  # 5 (L13)
    0x16: 30,  # 6 (L14)
    0x1A: 31,  # 7 (L15)
}
SLOT_TO_KEYCODE: Dict[int, int] = {v: k for k, v in KEYCODE_TO_SLOT.items()}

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


def deflate_raw(data: bytes) -> bytes:
    co = zlib.compressobj(6, zlib.DEFLATED, -15)
    return co.compress(data) + co.flush()


def inflate_raw_bounded(data: bytes, max_bytes: int = MAX_DECOMPRESSED_BYTES) -> Optional[bytes]:
    if not data:
        return None
    try:
        dec = zlib.decompressobj(-15)
        out = dec.decompress(data, max_bytes + 1)
        if len(out) > max_bytes or dec.unconsumed_tail:
            return None
        tail = dec.flush()
        if len(out) + len(tail) > max_bytes:
            return None
        return out + tail
    except zlib.error:
        return None


def encode_frame_bytes(text: str, compress: bool = True) -> bytes:
    if not text:
        return b""
    utf8 = text.encode("utf-8")
    body = utf8
    if compress:
        comp = deflate_raw(utf8)
        if 1 + len(comp) < len(utf8):
            body = bytes([HOOK_V3_DEFLATE_MAGIC]) + comp
    crc = crc16_ccitt(body)
    return body + bytes([(crc >> 8) & 0xFF, crc & 0xFF])


def decode_frame_bytes(raw: bytes) -> Tuple[Optional[str], Optional[str]]:
    if not raw or len(raw) > MAX_FRAME_BYTES:
        return None, "EMPTY_OR_TOO_LONG"
    if len(raw) < 3:
        return None, "TOO_SHORT"
    body = raw[:-2]
    expected_crc = (raw[-2] << 8) | raw[-1]
    actual_crc = crc16_ccitt(body)
    if actual_crc != expected_crc:
        return None, f"CRC_MISMATCH(calc={actual_crc:04X},want={expected_crc:04X})"
    if body[0] == HOOK_V3_DEFLATE_MAGIC:
        if len(body) < 2:
            return None, "BAD_DEFLATE_EMPTY"
        plain = inflate_raw_bounded(body[1:], MAX_DECOMPRESSED_BYTES)
        if plain is None:
            return None, "BAD_DEFLATE_OR_BOMB"
        body = plain
    try:
        return body.decode("utf-8", errors="strict"), None
    except UnicodeDecodeError:
        return None, "BAD_UTF8"


def chunk_utf16_units(text: str, max_units: int = 20) -> List[List[int]]:
    """按完整 Unicode 码点切分为 ≤max_units（macOS 上限 20）的 UTF-16LE 单元块，绝不拆分代理对。"""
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
    """钩子 V3 双键 16x16 零序和弦帧状态机：支持乱序到达、同组冲突检测与故障帧吞键隔离。"""

    def __init__(self, timeout_sec: float = FRAME_TIMEOUT_SEC) -> None:
        self._timeout_sec = timeout_sec
        self._receiving = False
        self._corrupt = False
        self._last_key_ts = 0.0
        self._hi = -1
        self._lo = -1
        self._buf = bytearray()

    @property
    def is_receiving(self) -> bool:
        return self._receiving

    def reset(self) -> None:
        self._receiving = False
        self._corrupt = False
        self._last_key_ts = 0.0
        self._hi = -1
        self._lo = -1
        self._buf.clear()

    def on_key_down(self, keycode: int, now_sec: float) -> Tuple[bool, Optional[bytes]]:
        """返回 (swallow, completed_frame_bytes)；若帧内发生错位/缺键，F20 返回空 bytes 触发丢帧计数而不泄键。"""
        if self._receiving and self._last_key_ts > 0.0 and (now_sec - self._last_key_ts) > self._timeout_sec:
            self.reset()

        if keycode == KVK_F19:
            self._buf.clear()
            self._receiving = True
            self._corrupt = False
            self._hi = -1
            self._lo = -1
            self._last_key_ts = now_sec
            return True, None

        if keycode == KVK_F20:
            completed: Optional[bytes] = None
            if self._receiving:
                if (not self._corrupt) and self._hi < 0 and self._lo < 0 and len(self._buf) >= 3:
                    completed = bytes(self._buf)
                else:
                    completed = b""
                self.reset()
            return True, completed

        if not self._receiving:
            return False, None

        if keycode == KVK_ESCAPE:
            # 用户按 Esc 立即复位并透传，绝不锁死键盘
            self.reset()
            return False, None

        slot = KEYCODE_TO_SLOT.get(keycode)
        if slot is not None:
            self._last_key_ts = now_sec
            if not self._corrupt:
                if slot < 16:
                    if self._hi >= 0:
                        self._corrupt = True
                    else:
                        self._hi = slot
                else:
                    if self._lo >= 0:
                        self._corrupt = True
                    else:
                        self._lo = slot - 16
                if (not self._corrupt) and self._hi >= 0 and self._lo >= 0:
                    if len(self._buf) < MAX_FRAME_BYTES:
                        self._buf.append((self._hi << 4) | self._lo)
                        self._hi = -1
                        self._lo = -1
                    else:
                        self._corrupt = True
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
        time.sleep(0.002)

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
                for units in chunk_utf16_units(part, max_units=20):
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
        self.payload_queue: "queue.Queue[Optional[bytes]]" = queue.Queue(maxsize=256)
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
                if completed is not None:
                    if len(completed) == 0:
                        self.err_count += 1
                    else:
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
            text, err = decode_frame_bytes(payload)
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
        print("  Airkey macOS 翻译钩子 V3 已就绪（双键和弦 + 压缩极速）")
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

    # 2. 验证 32 个双键和弦键码映射完整无冲突（Bank H 0..15 / Bank L 16..31）
    assert len(KEYCODE_TO_SLOT) == 32, f"expected 32 keycodes, got {len(KEYCODE_TO_SLOT)}"
    assert set(KEYCODE_TO_SLOT.values()) == set(range(32))

    # 3. 验证 CRC-16/CCITT-FALSE 标准向量
    crc = crc16_ccitt(b"123456789")
    assert crc == 0x29B1, f"CRC mismatch: 0x{crc:04X}"

    # 4. 验证未压缩短句 + 压缩长病历的 2-Key 16x16 双键和弦乱序回环（交替先低位/先高位）
    sample_plain = "患者男，62岁；SpO₂ 98%，BMI 24.5 kg/m²。\n第一行\tTab对齐\nEmoji😀测试!"
    sample_comp = (sample_plain + " 复查血常规示WBC 9.2，CRP 18.6mg/L，继续当前方案治疗。\n") * 25
    for label, txt, use_comp in [("plain", sample_plain, False), ("deflate", sample_comp, True)]:
        raw_frame = encode_frame_bytes(txt, compress=use_comp)
        if use_comp:
            assert raw_frame[0] == HOOK_V3_DEFLATE_MAGIC, "Expected Deflate magic 0xFE"
            assert len(raw_frame) < len(txt.encode("utf-8")) // 3
        fsm = FrameStateMachine()
        t = 10.0
        sw, comp = fsm.on_key_down(KVK_F19, t)
        assert sw and comp is None
        for idx, b in enumerate(raw_frame):
            hi_kc = SLOT_TO_KEYCODE[(b >> 4) & 0x0F]
            lo_kc = SLOT_TO_KEYCODE[16 + (b & 0x0F)]
            pair = (hi_kc, lo_kc) if (idx % 2 == 0) else (lo_kc, hi_kc)  # 验证 100% 顺序无关
            for kc in pair:
                t += 0.001
                sw, comp = fsm.on_key_down(kc, t)
                assert sw and comp is None
        t += 0.002
        sw, comp = fsm.on_key_down(KVK_F20, t)
        assert sw and comp == raw_frame, f"{label} frame mismatch"
        decoded, err = decode_frame_bytes(comp)
        assert decoded == txt and err is None, f"{label} decode failed: {err}"

    # 5. 验证篡改 CRC、同组冲突漏键与 Zip Bomb（>64 KiB）必被拦截
    tampered = bytearray(encode_frame_bytes(sample_plain, compress=False))
    tampered[-1] ^= 0xFF
    bad_text, _ = decode_frame_bytes(bytes(tampered))
    assert bad_text is None

    bomb_body = bytes([HOOK_V3_DEFLATE_MAGIC]) + deflate_raw(b"A" * (MAX_DECOMPRESSED_BYTES + 4096))
    bomb_crc = crc16_ccitt(bomb_body)
    bomb_frame = bomb_body + bytes([(bomb_crc >> 8) & 0xFF, bomb_crc & 0xFF])
    bomb_txt, bomb_err = decode_frame_bytes(bomb_frame)
    assert bomb_txt is None and bomb_err == "BAD_DEFLATE_OR_BOMB", f"ZipBomb not blocked: {bomb_err}"

    fsm_err = FrameStateMachine()
    sw, _ = fsm_err.on_key_down(KVK_F19, 50.0); assert sw
    sw, _ = fsm_err.on_key_down(SLOT_TO_KEYCODE[0], 50.001); assert sw
    sw, _ = fsm_err.on_key_down(SLOT_TO_KEYCODE[1], 50.002); assert sw  # 重复 Bank H -> 故障但继续吞键不泄键
    sw, comp_err = fsm_err.on_key_down(KVK_F20, 50.003)
    assert sw and comp_err == b""

    # 6. 验证 UTF-16 分片绝不拆分代理对（20 单元上限）
    emoji_heavy = "中" * 19 + "😀" + "文" * 10
    chunks = chunk_utf16_units(emoji_heavy, max_units=20)
    rebuilt = b"".join(int(u).to_bytes(2, "little") for c in chunks for u in c).decode("utf-16-le")
    assert rebuilt == emoji_heavy
    assert all(len(c) <= 20 for c in chunks)
    assert len(chunks[0]) == 19 and len(chunks[1]) == 12

    # 7. 验证 Esc 与超时安全阀
    fsm = FrameStateMachine()
    sw, _ = fsm.on_key_down(KVK_F19, 100.0)
    assert sw and fsm.is_receiving
    sw, _ = fsm.on_key_down(KVK_ESCAPE, 100.1)
    assert (not sw) and (not fsm.is_receiving)

    sw, _ = fsm.on_key_down(KVK_F19, 200.0)
    assert sw and fsm.is_receiving
    sw, _ = fsm.on_key_down(SLOT_TO_KEYCODE[0], 202.0)
    assert (not sw) and (not fsm.is_receiving)

    print(
        f"[SELF-TEST OK] Airkey_Hook_Mac.command V3 loaded CoreGraphics, "
        f"CRC16=0x{crc:04X}, 2-Key 16x16 chord + Deflate + ZipBomb + UTF-16(20) & safety valves OK"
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
