#!/usr/bin/env bash
set -euo pipefail

# Airkey ESP32-S3-Zero macOS 单文件双向剪贴板脚本（纯系统 python3 + IOKit + Carbon 热键，零第三方依赖）
#
# 用法：
#   1. 在 Finder 直接双击本文件：自动开启【手机 → Mac 瞬发粘贴】与原生全局快捷键【Control + Option + C → 发送到手机】；
#      无需配置「快捷指令」，且免「输入监控/辅助功能」权限即可响应热键（若为终端勾选一次辅助功能，还可选中文字免按 Cmd+C 直接传）。
#   2. 仍兼容 macOS「快捷指令 Shortcuts」管道调用（无终端运行时自动发送选中文本或剪贴板）。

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
marker = "\n###__AIRKEY_" + "PY_START__###\n"
src = open(p, "r", encoding="utf-8").read().split(marker, 1)[1]
exec(compile(src, p, "exec"), {"__name__": "__main__", "__file__": p})
' "$@"
exit 0

###__AIRKEY_PY_START__###
from __future__ import annotations

import argparse
import ctypes
import fcntl
import os
import select
import signal
import subprocess
import sys
import tempfile
import threading
import time
import zlib
from collections import deque

DEFAULT_VID = 0x303A
DEFAULT_PID = 0x4012
RAW_USAGE_PAGE = 0xFF00

FRAME_SIZE = 64
HEADER_SIZE = 6
PAYLOAD_MAX = 58
V1_MAX_BYTES = 32768
MAX_BYTES = 131072         # 128 KiB 物理线上载荷上限
MAX_PLAIN_BYTES = 393216   # 384 KiB 明文/解压安全上限（约 13 万汉字）
MIN_COMPRESS_BYTES = 128

CLIP_FLAG_DEFLATE = 0x01
PASTE_FLAG_AUTO_PASTE = 0x01
PASTE_FLAG_DEFLATE = 0x02

MAGIC_REQ = 0xCA
MAGIC_RSP = 0xCB
MAGIC_PUSH = 0xCC

CMD_START = 0x01
CMD_DATA = 0x02
CMD_END = 0x03
CMD_CANCEL = 0x04
CMD_PING = 0x10
CMD_HELPER_HELLO = 0x20
CMD_PASTE_ACK = 0x21

PUSH_START = 0x01
PUSH_DATA = 0x02
PUSH_END = 0x03
PUSH_CANCEL = 0x04

PASTE_ACK_OK = 0x00
PASTE_ACK_ERR_CRC = 0x01
PASTE_ACK_ERR_SEQ = 0x02
PASTE_ACK_ERR_CLIP = 0x03
PASTE_ACK_OK_MANUAL = 0x04

OS_CODE_MAC = 2
HELPER_PROTO_V2 = 2
HELPER_LEASE_SEC = 12
HELPER_HEARTBEAT_SEC = 4.0

RSP_ACK_OK = 0x00
RSP_OK_SENT = 0x01
RSP_ERR_NO_PHONE = 0x02
RSP_ERR_TOO_LARGE = 0x03
RSP_ERR_CRC = 0x04
RSP_ERR_SEQ = 0x05
RSP_ERR_BUSY = 0x06
RSP_ERR_BLE_FAIL = 0x07
RSP_ERR_OLD_PHONE = 0x08

FLAG_BLE_CONN = 0x01
FLAG_CLIP_SUB = 0x02
FLAG_PASTE_ONLINE = 0x08
FLAG_FW_V2 = 0x10
FLAG_PHONE_V2 = 0x20

kCFStringEncodingUTF8 = 0x08000100
kCFNumberSInt32Type = 3
kIOHIDOptionsTypeNone = 0
kIOHIDReportTypeOutput = 1

IOHIDReportCallback = ctypes.CFUNCTYPE(
    None,
    ctypes.c_void_p,
    ctypes.c_int32,
    ctypes.c_void_p,
    ctypes.c_uint32,
    ctypes.c_uint32,
    ctypes.POINTER(ctypes.c_uint8),
    ctypes.c_long,
)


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


def deflate_raw(raw: bytes) -> bytes:
    comp = zlib.compressobj(level=6, method=zlib.DEFLATED, wbits=-15)
    return comp.compress(raw) + comp.flush()


def inflate_raw_bounded(compressed: bytes, max_plain_bytes: int = MAX_PLAIN_BYTES) -> bytes:
    if not compressed:
        raise ValueError("empty compressed stream")
    decomp = zlib.decompressobj(wbits=-15)
    out = decomp.decompress(compressed, max_plain_bytes + 1)
    if len(out) > max_plain_bytes or decomp.unconsumed_tail:
        raise ValueError("decompressed payload exceeds safe limit")
    tail = decomp.flush()
    if len(out) + len(tail) > max_plain_bytes:
        raise ValueError("decompressed payload exceeds safe limit")
    full = out + tail
    if not full or not decomp.eof:
        raise ValueError("truncated deflate stream")
    return full


_OBJC_FRONTMOST_CACHE = None


def get_frontmost_app_pid() -> int:
    """零辅助功能权限、亚毫秒级获取 macOS 当前前台应用 PID（用于粘贴防误贴校验）。"""
    global _OBJC_FRONTMOST_CACHE
    try:
        if _OBJC_FRONTMOST_CACHE is None:
            objc = ctypes.CDLL("/usr/lib/libobjc.dylib")
            ctypes.CDLL("/System/Library/Frameworks/AppKit.framework/AppKit")
            objc.objc_getClass.argtypes = [ctypes.c_char_p]
            objc.objc_getClass.restype = ctypes.c_void_p
            objc.sel_registerName.argtypes = [ctypes.c_char_p]
            objc.sel_registerName.restype = ctypes.c_void_p
            msg_ptr = ctypes.CFUNCTYPE(ctypes.c_void_p, ctypes.c_void_p, ctypes.c_void_p)(("objc_msgSend", objc))
            msg_int = ctypes.CFUNCTYPE(ctypes.c_int32, ctypes.c_void_p, ctypes.c_void_p)(("objc_msgSend", objc))
            ws_cls = objc.objc_getClass(b"NSWorkspace")
            sel_shared = objc.sel_registerName(b"sharedWorkspace")
            sel_front = objc.sel_registerName(b"frontmostApplication")
            sel_pid = objc.sel_registerName(b"processIdentifier")
            _OBJC_FRONTMOST_CACHE = (msg_ptr, msg_int, ws_cls, sel_shared, sel_front, sel_pid)
        msg_ptr, msg_int, ws_cls, sel_shared, sel_front, sel_pid = _OBJC_FRONTMOST_CACHE
        ws = msg_ptr(ws_cls, sel_shared)
        if not ws:
            return 0
        app = msg_ptr(ws, sel_front)
        if not app:
            return 0
        return int(msg_int(app, sel_pid))
    except Exception:
        return 0


def build_frame(
    cmd: int,
    msg_id: int,
    arg16: int = 0,
    payload: bytes = b"",
    meta: int | None = None,
) -> bytes:
    if len(payload) > PAYLOAD_MAX:
        raise ValueError("payload exceeds 58 bytes")
    buf = bytearray(FRAME_SIZE)
    buf[0] = MAGIC_REQ
    buf[1] = cmd & 0xFF
    buf[2] = msg_id & 0xFF
    buf[3] = (len(payload) if meta is None else meta) & 0xFF
    buf[4] = arg16 & 0xFF
    buf[5] = (arg16 >> 8) & 0xFF
    if payload:
        buf[HEADER_SIZE : HEADER_SIZE + len(payload)] = payload
    return bytes(buf)


def build_start_frame(msg_id: int, wire_len: int, flags: int = 0) -> bytes:
    buf = bytearray(FRAME_SIZE)
    buf[0] = MAGIC_REQ
    buf[1] = CMD_START
    buf[2] = msg_id & 0xFF
    buf[3] = flags & 0xFF
    buf[4] = wire_len & 0xFF
    buf[5] = (wire_len >> 8) & 0xFF
    buf[6] = (wire_len >> 16) & 0xFF
    buf[7] = (wire_len >> 24) & 0xFF
    return bytes(buf)


class PastePushAssembler:
    """接收并重组固件经 Raw HID IN (0xCC) 推送的「手机 -> Mac 瞬发粘贴」文本（兼容 V1 与 V2 压缩）。"""

    def __init__(self):
        self.reset()

    def reset(self):
        self.active = False
        self.msg_id = 0
        self.flags = 0
        self.start_pid = 0
        self.expected_len = 0
        self.expected_seq = 0
        self.buf = bytearray()

    def feed(self, frame: bytes):
        if len(frame) < FRAME_SIZE or frame[0] != MAGIC_PUSH:
            return None
        cmd = frame[1]
        msg_id = frame[2]
        meta = frame[3]
        arg16 = frame[4] | (frame[5] << 8)

        if cmd == PUSH_START:
            total_len = frame[4] | (frame[5] << 8) | (frame[6] << 16) | (frame[7] << 24)
            if (meta & ~(PASTE_FLAG_AUTO_PASTE | PASTE_FLAG_DEFLATE)) != 0 or total_len <= 0 or total_len > MAX_BYTES:
                self.reset()
                return ("ERROR", msg_id, PASTE_ACK_ERR_SEQ)
            self.active = True
            self.msg_id = msg_id
            self.flags = meta
            self.start_pid = get_frontmost_app_pid()
            self.expected_len = total_len
            self.expected_seq = 0
            self.buf = bytearray()
            return None

        if cmd == PUSH_CANCEL:
            if self.active and msg_id == self.msg_id:
                self.reset()
            return None

        if cmd == PUSH_DATA:
            if not self.active or msg_id != self.msg_id:
                return None
            if arg16 != self.expected_seq or meta > PAYLOAD_MAX or len(self.buf) + meta > self.expected_len:
                self.reset()
                return ("ERROR", msg_id, PASTE_ACK_ERR_SEQ)
            if meta > 0:
                self.buf.extend(frame[HEADER_SIZE : HEADER_SIZE + meta])
            self.expected_seq += 1
            return None

        if cmd == PUSH_END:
            if not self.active or msg_id != self.msg_id:
                return None
            raw = bytes(self.buf)
            expected_len = self.expected_len
            flags = self.flags
            start_pid = self.start_pid
            self.reset()
            if len(raw) != expected_len:
                return ("ERROR", msg_id, PASTE_ACK_ERR_SEQ)
            if crc16_ccitt(raw) != arg16:
                return ("ERROR", msg_id, PASTE_ACK_ERR_CRC)
            plain = raw
            if flags & PASTE_FLAG_DEFLATE:
                try:
                    plain = inflate_raw_bounded(raw, MAX_PLAIN_BYTES)
                except Exception:
                    return ("ERROR", msg_id, PASTE_ACK_ERR_CRC)
            elif len(plain) > MAX_PLAIN_BYTES:
                return ("ERROR", msg_id, PASTE_ACK_ERR_SEQ)
            return ("COMPLETE", msg_id, (plain, flags, start_pid))

        return None


def parse_response(frame: bytes) -> dict:
    if len(frame) < FRAME_SIZE or frame[0] != MAGIC_RSP:
        raise ValueError("invalid response frame")
    info_raw = frame[6:60].split(b"\x00", 1)[0]
    info = info_raw.decode("ascii", errors="replace")
    fw_cap_bytes = V1_MAX_BYTES
    if frame[60] == 0x56 and frame[61] == 0x02:
        cap_kb = frame[62] | (frame[63] << 8)
        if cap_kb >= 32:
            fw_cap_bytes = min(cap_kb * 1024, MAX_BYTES)
    return {
        "status": frame[1],
        "msg_id": frame[2],
        "flags": frame[3],
        "detail": frame[4] | (frame[5] << 8),
        "info": info,
        "fw_cap_bytes": fw_cap_bytes,
    }


def describe_error(status: int, info: str) -> str:
    if status == RSP_ACK_OK:
        return "设备就绪"
    if status == RSP_OK_SENT:
        return "已发送到手机"
    if status == RSP_ERR_NO_PHONE:
        if info in ("NO_0x1237_SUB", "OLD_APP"):
            return "手机已连蓝牙，但未安装双向版 Airkey App"
        return "手机蓝牙未连接 ESP32-S3-Zero"
    if status == RSP_ERR_TOO_LARGE:
        return "文本超过开发板传输上限"
    if status == RSP_ERR_OLD_PHONE:
        return "手机 Airkey App 为旧版（仅支持 32 KiB），请升级手机 App"
    if status == RSP_ERR_CRC:
        return "USB 校验失败（CRC 不匹配），请重试"
    if status == RSP_ERR_SEQ:
        return "USB 分包序号异常，请重试"
    if status == RSP_ERR_BUSY:
        return "上一条仍在推送给手机，请稍候"
    if status == RSP_ERR_BLE_FAIL:
        return "蓝牙推送给手机失败（可能中途断开）"
    return f"设备错误 0x{status:02X} ({info})"


class _MacIOKit:
    def __init__(self):
        self.cf = ctypes.CDLL("/System/Library/Frameworks/CoreFoundation.framework/CoreFoundation")
        self.iokit = ctypes.CDLL("/System/Library/Frameworks/IOKit.framework/IOKit")

        self.cf.CFRelease.argtypes = [ctypes.c_void_p]
        self.cf.CFRelease.restype = None

        self.cf.CFRetain.argtypes = [ctypes.c_void_p]
        self.cf.CFRetain.restype = ctypes.c_void_p

        self.cf.CFStringCreateWithCString.argtypes = [ctypes.c_void_p, ctypes.c_char_p, ctypes.c_uint32]
        self.cf.CFStringCreateWithCString.restype = ctypes.c_void_p

        self.cf.CFNumberCreate.argtypes = [ctypes.c_void_p, ctypes.c_long, ctypes.c_void_p]
        self.cf.CFNumberCreate.restype = ctypes.c_void_p

        self.cf.CFDictionaryCreateMutable.argtypes = [
            ctypes.c_void_p, ctypes.c_long, ctypes.c_void_p, ctypes.c_void_p
        ]
        self.cf.CFDictionaryCreateMutable.restype = ctypes.c_void_p

        self.cf.CFDictionarySetValue.argtypes = [ctypes.c_void_p, ctypes.c_void_p, ctypes.c_void_p]
        self.cf.CFDictionarySetValue.restype = None

        self.cf.CFSetGetCount.argtypes = [ctypes.c_void_p]
        self.cf.CFSetGetCount.restype = ctypes.c_long

        self.cf.CFSetGetValues.argtypes = [ctypes.c_void_p, ctypes.POINTER(ctypes.c_void_p)]
        self.cf.CFSetGetValues.restype = None

        self.cf.CFRunLoopGetCurrent.argtypes = []
        self.cf.CFRunLoopGetCurrent.restype = ctypes.c_void_p

        self.cf.CFRunLoopRunInMode.argtypes = [ctypes.c_void_p, ctypes.c_double, ctypes.c_bool]
        self.cf.CFRunLoopRunInMode.restype = ctypes.c_int32

        self.kCFTypeDictionaryKeyCallBacks = ctypes.c_void_p.in_dll(self.cf, "kCFTypeDictionaryKeyCallBacks")
        self.kCFTypeDictionaryValueCallBacks = ctypes.c_void_p.in_dll(self.cf, "kCFTypeDictionaryValueCallBacks")
        self.kCFRunLoopDefaultMode = ctypes.c_void_p.in_dll(self.cf, "kCFRunLoopDefaultMode")

        self.iokit.IOHIDManagerCreate.argtypes = [ctypes.c_void_p, ctypes.c_uint32]
        self.iokit.IOHIDManagerCreate.restype = ctypes.c_void_p

        self.iokit.IOHIDManagerSetDeviceMatching.argtypes = [ctypes.c_void_p, ctypes.c_void_p]
        self.iokit.IOHIDManagerSetDeviceMatching.restype = None

        self.iokit.IOHIDManagerOpen.argtypes = [ctypes.c_void_p, ctypes.c_uint32]
        self.iokit.IOHIDManagerOpen.restype = ctypes.c_int32

        self.iokit.IOHIDManagerClose.argtypes = [ctypes.c_void_p, ctypes.c_uint32]
        self.iokit.IOHIDManagerClose.restype = ctypes.c_int32

        self.iokit.IOHIDManagerCopyDevices.argtypes = [ctypes.c_void_p]
        self.iokit.IOHIDManagerCopyDevices.restype = ctypes.c_void_p

        self.iokit.IOHIDDeviceRegisterInputReportCallback.argtypes = [
            ctypes.c_void_p,
            ctypes.POINTER(ctypes.c_uint8),
            ctypes.c_long,
            IOHIDReportCallback,
            ctypes.c_void_p,
        ]
        self.iokit.IOHIDDeviceRegisterInputReportCallback.restype = None

        self.iokit.IOHIDDeviceScheduleWithRunLoop.argtypes = [ctypes.c_void_p, ctypes.c_void_p, ctypes.c_void_p]
        self.iokit.IOHIDDeviceScheduleWithRunLoop.restype = None

        self.iokit.IOHIDDeviceUnscheduleFromRunLoop.argtypes = [ctypes.c_void_p, ctypes.c_void_p, ctypes.c_void_p]
        self.iokit.IOHIDDeviceUnscheduleFromRunLoop.restype = None

        self.iokit.IOHIDDeviceSetReport.argtypes = [
            ctypes.c_void_p,
            ctypes.c_uint32,
            ctypes.c_long,
            ctypes.POINTER(ctypes.c_uint8),
            ctypes.c_long,
        ]
        self.iokit.IOHIDDeviceSetReport.restype = ctypes.c_int32


class AirkeyMacHid:
    _msg_counter = 0

    def __init__(self, vid: int = DEFAULT_VID, pid: int = DEFAULT_PID, usage_page: int = RAW_USAGE_PAGE):
        self.vid = vid
        self.pid = pid
        self.usage_page = usage_page
        self.api = _MacIOKit()
        self.manager = None
        self.device = None
        self._in_buf = (ctypes.c_uint8 * FRAME_SIZE)()
        self._rx_queue: deque[bytes] = deque()
        self._push_queue: deque[bytes] = deque()
        self._cb = IOHIDReportCallback(self._on_input_report)

    def _on_input_report(self, _ctx, _result, _sender, _rtype, _report_id, report_ptr, report_len):
        if report_len >= FRAME_SIZE and report_ptr:
            raw = bytes(report_ptr[i] for i in range(FRAME_SIZE))
            if raw[0] == MAGIC_RSP:
                self._rx_queue.append(raw)
            elif raw[0] == MAGIC_PUSH:
                self._push_queue.append(raw)

    @classmethod
    def _next_msg_id(cls) -> int:
        cls._msg_counter = (cls._msg_counter + 1) & 0xFF
        if cls._msg_counter == 0:
            cls._msg_counter = 1
        return cls._msg_counter

    def __enter__(self):
        self.open()
        return self

    def __exit__(self, exc_type, exc_val, exc_tb):
        self.close()

    def _make_match_dict(self):
        cf = self.api.cf
        d = cf.CFDictionaryCreateMutable(
            None,
            0,
            ctypes.byref(self.api.kCFTypeDictionaryKeyCallBacks),
            ctypes.byref(self.api.kCFTypeDictionaryValueCallBacks),
        )
        if not d:
            raise RuntimeError("无法创建 macOS HID 匹配字典")
        for key_bytes, val_int in (
            (b"VendorID", self.vid),
            (b"ProductID", self.pid),
            (b"PrimaryUsagePage", self.usage_page),
        ):
            k = cf.CFStringCreateWithCString(None, key_bytes, kCFStringEncodingUTF8)
            v_num = ctypes.c_int32(val_int)
            v = cf.CFNumberCreate(None, kCFNumberSInt32Type, ctypes.byref(v_num))
            cf.CFDictionarySetValue(d, k, v)
            cf.CFRelease(k)
            cf.CFRelease(v)
        return d

    def open(self):
        api = self.api
        self.manager = api.iokit.IOHIDManagerCreate(None, kIOHIDOptionsTypeNone)
        if not self.manager:
            raise RuntimeError("无法创建 macOS IOHIDManager")
        match = self._make_match_dict()
        try:
            api.iokit.IOHIDManagerSetDeviceMatching(self.manager, match)
        finally:
            api.cf.CFRelease(match)
        ret = api.iokit.IOHIDManagerOpen(self.manager, kIOHIDOptionsTypeNone)
        if ret != 0:
            self.close()
            raise RuntimeError(f"打开 IOHIDManager 失败 (IOReturn=0x{ret & 0xFFFFFFFF:08X})")
        dev_set = api.iokit.IOHIDManagerCopyDevices(self.manager)
        if not dev_set:
            self.close()
            raise RuntimeError(
                f"未检测到双向固件 ESP32-S3-Zero (VID=0x{self.vid:04X}, PID=0x{self.pid:04X})，请确认已插入板子并刷入 bidirectional_hid 固件。"
            )
        try:
            count = api.cf.CFSetGetCount(dev_set)
            if count <= 0:
                self.close()
                raise RuntimeError("未匹配到 Airkey Raw HID 设备")
            arr = (ctypes.c_void_p * count)()
            api.cf.CFSetGetValues(dev_set, arr)
            self.device = api.cf.CFRetain(arr[0])
        finally:
            api.cf.CFRelease(dev_set)
        run_loop = api.cf.CFRunLoopGetCurrent()
        api.iokit.IOHIDDeviceRegisterInputReportCallback(self.device, self._in_buf, FRAME_SIZE, self._cb, None)
        api.iokit.IOHIDDeviceScheduleWithRunLoop(self.device, run_loop, self.api.kCFRunLoopDefaultMode)

    def close(self):
        api = self.api
        if self.device:
            try:
                api.iokit.IOHIDDeviceRegisterInputReportCallback(
                    self.device, self._in_buf, 0, IOHIDReportCallback(0), None
                )
            except Exception:
                pass
            try:
                api.iokit.IOHIDDeviceUnscheduleFromRunLoop(
                    self.device, api.cf.CFRunLoopGetCurrent(), self.api.kCFRunLoopDefaultMode
                )
            except Exception:
                pass
            try:
                api.cf.CFRelease(self.device)
            except Exception:
                pass
            self.device = None
        if self.manager:
            try:
                api.iokit.IOHIDManagerClose(self.manager, kIOHIDOptionsTypeNone)
            except Exception:
                pass
            try:
                api.cf.CFRelease(self.manager)
            except Exception:
                pass
            self.manager = None

    def write_frame(self, frame64: bytes):
        buf = (ctypes.c_uint8 * FRAME_SIZE).from_buffer_copy(frame64)
        ret = self.api.iokit.IOHIDDeviceSetReport(self.device, kIOHIDReportTypeOutput, 0, buf, FRAME_SIZE)
        if ret != 0:
            raise RuntimeError(f"USB Raw HID 发送失败 (IOReturn=0x{ret & 0xFFFFFFFF:08X})")

    def read_response(self, expected_msg_id: int, timeout_sec: float = 2.0) -> dict | None:
        deadline = time.monotonic() + timeout_sec
        while time.monotonic() < deadline:
            while self._rx_queue:
                rsp = parse_response(self._rx_queue.popleft())
                if expected_msg_id == 0 or rsp["msg_id"] == expected_msg_id:
                    return rsp
            remain = deadline - time.monotonic()
            if remain <= 0:
                break
            self.api.cf.CFRunLoopRunInMode(self.api.kCFRunLoopDefaultMode, min(0.05, remain), True)
        return None

    def ping_raw(self, timeout_sec: float = 2.0) -> dict | None:
        self._rx_queue.clear()
        msg_id = self._next_msg_id()
        self.write_frame(build_frame(CMD_PING, msg_id))
        return self.read_response(msg_id, timeout_sec=timeout_sec)

    def ping(self) -> tuple[bool, str]:
        rsp = self.ping_raw(timeout_sec=2.0)
        if not rsp:
            return False, "等待 ESP32-S3-Zero 响应超时"
        ble_conn = bool(rsp["flags"] & FLAG_BLE_CONN)
        clip_sub = bool(rsp["flags"] & FLAG_CLIP_SUB)
        paste_on = bool(rsp["flags"] & FLAG_PASTE_ONLINE)
        fw_v2 = bool(rsp["flags"] & FLAG_FW_V2)
        phone_v2 = bool(rsp["flags"] & FLAG_PHONE_V2)
        cap_kb = rsp["fw_cap_bytes"] // 1024
        mtu = rsp["detail"]
        paste_tag = " · 瞬发粘贴在线" if paste_on else ""
        v2_tag = (
            f" · V2 压缩通道({cap_kb}KiB/最高384KiB)"
            if (fw_v2 and phone_v2)
            else (" · 固件V2(待手机升级)" if fw_v2 else " · V1(32KiB)")
        )
        if ble_conn and clip_sub:
            return True, f"USB 与手机双向通道全部就绪（BLE MTU={mtu}{paste_tag}{v2_tag}）"
        if ble_conn:
            return False, f"USB 正常、手机已连蓝牙，但手机未订阅 0x1237（请安装双向版 Airkey{paste_tag}）"
        return False, f"USB Raw HID 正常，但手机尚未连接蓝牙{paste_tag}"

    def send_helper_hello(self, lease_sec: int = HELPER_LEASE_SEC) -> None:
        msg_id = self._next_msg_id()
        f = bytearray(build_frame(CMD_HELPER_HELLO, msg_id, arg16=lease_sec, meta=OS_CODE_MAC))
        f[6] = HELPER_PROTO_V2
        self.write_frame(bytes(f))

    def send_paste_ack(self, msg_id: int, status: int, byte_len: int = 0) -> None:
        self.write_frame(build_frame(CMD_PASTE_ACK, msg_id, arg16=byte_len & 0xFFFF, meta=status))

    def poll_push_frames(self, timeout_sec: float = 0.03) -> list[bytes]:
        if not self._push_queue:
            self.api.cf.CFRunLoopRunInMode(self.api.kCFRunLoopDefaultMode, timeout_sec, True)
        out: list[bytes] = []
        while self._push_queue:
            out.append(self._push_queue.popleft())
        # 防止共享模式下其他进程的 0xCB 响应在监听模式中堆积
        if len(self._rx_queue) > 32:
            self._rx_queue.clear()
        return out

    def clear_stale_push(self) -> None:
        self._push_queue.clear()

    def send_text(self, text: str, renew_paste_lease: bool = False) -> tuple[bool, str]:
        last_res = (False, "发送失败")
        for attempt in range(2):
            ok, msg, retryable = self._send_text_once(text, renew_paste_lease=renew_paste_lease)
            if ok or not retryable or attempt == 1:
                self._push_queue.clear()
                return ok, msg
            last_res = (ok, msg)
            time.sleep(0.22)
        self._push_queue.clear()
        return last_res

    def _send_text_once(self, text: str, renew_paste_lease: bool = False) -> tuple[bool, str, bool]:
        t0 = time.monotonic()
        if not text:
            return False, "剪贴板为空（无文本内容）", False
        utf8 = text.encode("utf-8")
        if len(utf8) > MAX_PLAIN_BYTES:
            return False, f"文本过长（{len(utf8) // 1024} KiB），超过单次 384 KiB（约 13 万汉字）上限", False

        fw_v2 = False
        phone_v2 = False
        fw_cap_bytes = V1_MAX_BYTES
        prsp = self.ping_raw(timeout_sec=1.5)
        if prsp:
            pf = prsp["flags"]
            if not (pf & FLAG_BLE_CONN):
                return False, "手机蓝牙未连接 ESP32-S3-Zero", False
            if not (pf & FLAG_CLIP_SUB):
                return False, "手机已连蓝牙，但未订阅 0x1237（请安装双向版 Airkey App）", False
            fw_v2 = bool(pf & FLAG_FW_V2)
            phone_v2 = bool(pf & FLAG_PHONE_V2)
            fw_cap_bytes = prsp["fw_cap_bytes"]

        can_v2 = fw_v2 and phone_v2
        if not can_v2 and len(utf8) > V1_MAX_BYTES:
            hint = (
                "文本超过 32 KiB，请升级 ESP32-S3-Zero 固件至 V2 版本"
                if not fw_v2
                else "文本超过 32 KiB，请升级手机 Airkey App 至 V2 版本"
            )
            return False, hint, False

        wire = utf8
        start_flags = 0
        if can_v2 and len(utf8) >= MIN_COMPRESS_BYTES:
            deflated = deflate_raw(utf8)
            if deflated and len(deflated) < len(utf8):
                wire = deflated
                start_flags = CLIP_FLAG_DEFLATE

        if len(wire) > fw_cap_bytes:
            return (
                False,
                f"压缩后仍为 {(len(wire) + 1023) // 1024} KiB，超过开发板传输上限 {fw_cap_bytes // 1024} KiB",
                False,
            )

        if renew_paste_lease and len(wire) > 2048:
            try:
                self.send_helper_hello(90 if len(wire) > V1_MAX_BYTES else 60)
            except Exception:
                pass

        self._rx_queue.clear()
        msg_id = self._next_msg_id()
        crc = crc16_ccitt(wire)

        self.write_frame(build_start_frame(msg_id, len(wire), start_flags))
        start_rsp = self.read_response(msg_id, timeout_sec=2.0)
        if not start_rsp:
            return False, "设备未响应 START 帧", False
        if start_rsp["status"] != RSP_ACK_OK:
            st = start_rsp["status"]
            return False, describe_error(st, start_rsp["info"]), st in (RSP_ERR_CRC, RSP_ERR_SEQ, RSP_ERR_BUSY)

        seq = 0
        offset = 0
        while offset < len(wire):
            chunk = wire[offset : offset + PAYLOAD_MAX]
            self.write_frame(build_frame(CMD_DATA, msg_id, arg16=seq, payload=chunk))
            offset += len(chunk)
            seq += 1

        self.write_frame(build_frame(CMD_END, msg_id, arg16=crc))
        final_timeout = min(90.0, max(12.0, 12.0 + len(wire) / 1000.0))
        final_rsp = self.read_response(msg_id, timeout_sec=final_timeout)
        elapsed_ms = int((time.monotonic() - t0) * 1000)
        if not final_rsp:
            return False, "等待手机接收确认超时", False
        if final_rsp["status"] == RSP_OK_SENT:
            size_desc = f"{len(utf8)} B→压缩 {len(wire)} B" if start_flags else f"{len(utf8)} B"
            return True, f"已发往手机：{len(text)} 字（{size_desc}，耗时 {elapsed_ms} ms）", False
        st = final_rsp["status"]
        return False, describe_error(st, final_rsp["info"]), st in (RSP_ERR_CRC, RSP_ERR_SEQ, RSP_ERR_BUSY)


def read_clipboard() -> str:
    env = dict(os.environ)
    env.pop("LC_ALL", None)
    env["LANG"] = "en_US.UTF-8"
    env["LC_CTYPE"] = "UTF-8"
    try:
        res = subprocess.run(["pbpaste", "-Prefer", "txt"], capture_output=True, check=False, env=env, timeout=2.0)
        return res.stdout.decode("utf-8", errors="replace")
    except (subprocess.TimeoutExpired, OSError):
        return ""


def write_clipboard(text: str) -> bool:
    env = dict(os.environ)
    env.pop("LC_ALL", None)
    env["LANG"] = "en_US.UTF-8"
    env["LC_CTYPE"] = "UTF-8"
    try:
        res = subprocess.run(["pbcopy"], input=text.encode("utf-8"), capture_output=True, check=False, env=env, timeout=2.0)
        return res.returncode == 0
    except (subprocess.TimeoutExpired, OSError):
        return False


def simulate_cmd_c(notify_on: bool = False) -> bool:
    try:
        res = subprocess.run(
            ["osascript", "-e", 'tell application "System Events" to keystroke "c" using {command down}'],
            capture_output=True,
            check=False,
            timeout=2.0,
        )
    except subprocess.TimeoutExpired:
        return False
    if res.returncode != 0:
        err = res.stderr.decode("utf-8", errors="replace").strip()
        if "1002" in err or "assistive" in err.lower() or "not allowed" in err.lower():
            print("[WARN] 模拟 Cmd+C 需要辅助功能权限；建议将快捷指令输入设为「快捷指令输入」免权限传文本。", file=sys.stderr)
            if notify_on:
                notify("Airkey 提示", "模拟复制缺少辅助功能权限，改发已有剪贴板（建议快捷指令设为接收文本）", True)
        return False
    time.sleep(0.18)
    return True


class _EventHotKeyID(ctypes.Structure):
    _fields_ = [("signature", ctypes.c_uint32), ("id", ctypes.c_uint32)]


class _EventTypeSpec(ctypes.Structure):
    _fields_ = [("eventClass", ctypes.c_uint32), ("eventKind", ctypes.c_uint32)]


_CarbonEventHandler = ctypes.CFUNCTYPE(ctypes.c_int32, ctypes.c_void_p, ctypes.c_void_p, ctypes.c_void_p)


def is_accessibility_trusted() -> bool:
    try:
        appserv = ctypes.CDLL("/System/Library/Frameworks/ApplicationServices.framework/ApplicationServices")
        appserv.AXIsProcessTrusted.argtypes = []
        appserv.AXIsProcessTrusted.restype = ctypes.c_bool
        return bool(appserv.AXIsProcessTrusted())
    except Exception:
        return False


def post_clean_cmd_c() -> bool:
    """在已具备辅助功能权限时，等待物理 Control/Option 松开后注入纯净 Cmd+C。"""
    try:
        cg = ctypes.CDLL("/System/Library/Frameworks/CoreGraphics.framework/CoreGraphics")
        cf = ctypes.CDLL("/System/Library/Frameworks/CoreFoundation.framework/CoreFoundation")
        cg.CGEventSourceFlagsState.argtypes = [ctypes.c_int32]
        cg.CGEventSourceFlagsState.restype = ctypes.c_uint64
        cg.CGEventSourceCreate.argtypes = [ctypes.c_int32]
        cg.CGEventSourceCreate.restype = ctypes.c_void_p
        cg.CGEventCreateKeyboardEvent.argtypes = [ctypes.c_void_p, ctypes.c_uint16, ctypes.c_bool]
        cg.CGEventCreateKeyboardEvent.restype = ctypes.c_void_p
        cg.CGEventSetFlags.argtypes = [ctypes.c_void_p, ctypes.c_uint64]
        cg.CGEventPost.argtypes = [ctypes.c_uint32, ctypes.c_void_p]
        cf.CFRelease.argtypes = [ctypes.c_void_p]

        # 等待用户松开触发热键的 Control (0x40000) / Option (0x80000)，最长 0.35s
        dl = time.monotonic() + 0.35
        while time.monotonic() < dl:
            if (cg.CGEventSourceFlagsState(0) & 0x000C0000) == 0:
                break
            time.sleep(0.015)
        if (cg.CGEventSourceFlagsState(0) & 0x000C0000) != 0:
            return False

        prev_clip = read_clipboard()
        src = cg.CGEventSourceCreate(-1)  # kCGEventSourceStatePrivate（避免继承残留物理修饰键）
        if not src:
            src = cg.CGEventSourceCreate(1)  # kCGEventSourceStateHIDSystemState
        try:
            for down in (True, False):
                ev = cg.CGEventCreateKeyboardEvent(src, 8, down)  # kVK_ANSI_C = 8
                if ev:
                    cg.CGEventSetFlags(ev, 0x00100000)  # kCGEventFlagMaskCommand
                    cg.CGEventPost(0, ev)  # kCGHIDEventTap
                    cf.CFRelease(ev)
        finally:
            if src:
                cf.CFRelease(src)
        # 轮询剪贴板变化（最长 280ms），兼顾重型应用复制延迟与快速响应
        poll_dl = time.monotonic() + 0.28
        time.sleep(0.06)
        while time.monotonic() < poll_dl:
            if read_clipboard() != prev_clip:
                break
            time.sleep(0.03)
        return True
    except Exception:
        return False


class MacGlobalHotkey:
    """macOS 原生 Carbon RegisterEventHotKey（免辅助功能/输入监控权限全局注册 Control+Option+C）。"""

    KVK_ANSI_C = 8
    MOD_CTRL_OPT = 0x1000 | 0x0800  # controlKey | optionKey
    EVENT_CLASS_KEYBOARD = 0x6B657962  # 'keyb'
    EVENT_HOTKEY_PRESSED = 6

    def __init__(self):
        self.carbon = None
        self.active = False
        self._disp = None
        self._hk_ref = ctypes.c_void_p()
        self._handler_ref = ctypes.c_void_p()
        self._fired = False
        self._cb = _CarbonEventHandler(self._on_event)

    def _on_event(self, _next, _evt, _ud):
        self._fired = True
        return 0

    def open(self) -> tuple[bool, str]:
        try:
            c = ctypes.CDLL("/System/Library/Frameworks/Carbon.framework/Carbon")
            c.GetApplicationEventTarget.argtypes = []
            c.GetApplicationEventTarget.restype = ctypes.c_void_p
            c.GetEventDispatcherTarget.argtypes = []
            c.GetEventDispatcherTarget.restype = ctypes.c_void_p
            c.RegisterEventHotKey.argtypes = [
                ctypes.c_uint32,
                ctypes.c_uint32,
                _EventHotKeyID,
                ctypes.c_void_p,
                ctypes.c_uint32,
                ctypes.POINTER(ctypes.c_void_p),
            ]
            c.RegisterEventHotKey.restype = ctypes.c_int32
            c.UnregisterEventHotKey.argtypes = [ctypes.c_void_p]
            c.UnregisterEventHotKey.restype = ctypes.c_int32
            c.InstallEventHandler.argtypes = [
                ctypes.c_void_p,
                _CarbonEventHandler,
                ctypes.c_ulong,
                ctypes.POINTER(_EventTypeSpec),
                ctypes.c_void_p,
                ctypes.POINTER(ctypes.c_void_p),
            ]
            c.InstallEventHandler.restype = ctypes.c_int32
            c.RemoveEventHandler.argtypes = [ctypes.c_void_p]
            c.RemoveEventHandler.restype = ctypes.c_int32
            c.ReceiveNextEvent.argtypes = [
                ctypes.c_ulong,
                ctypes.POINTER(_EventTypeSpec),
                ctypes.c_double,
                ctypes.c_bool,
                ctypes.POINTER(ctypes.c_void_p),
            ]
            c.ReceiveNextEvent.restype = ctypes.c_int32
            c.GetEventClass.argtypes = [ctypes.c_void_p]
            c.GetEventClass.restype = ctypes.c_uint32
            c.GetEventKind.argtypes = [ctypes.c_void_p]
            c.GetEventKind.restype = ctypes.c_uint32
            c.SendEventToEventTarget.argtypes = [ctypes.c_void_p, ctypes.c_void_p]
            c.SendEventToEventTarget.restype = ctypes.c_int32
            c.ReleaseEvent.argtypes = [ctypes.c_void_p]
            c.ReleaseEvent.restype = None

            target = c.GetApplicationEventTarget()
            self._disp = c.GetEventDispatcherTarget()
            if not target or not self._disp:
                return False, "WindowServer 不可用"
            spec = _EventTypeSpec(self.EVENT_CLASS_KEYBOARD, self.EVENT_HOTKEY_PRESSED)
            st_h = c.InstallEventHandler(target, self._cb, 1, ctypes.byref(spec), None, ctypes.byref(self._handler_ref))
            if st_h != 0:
                return False, f"InstallEventHandler 失败 ({st_h})"
            self.carbon = c
            hk_id = _EventHotKeyID(0x414B4350, 1)  # 'AKCP'
            st_r = c.RegisterEventHotKey(self.KVK_ANSI_C, self.MOD_CTRL_OPT, hk_id, target, 0, ctypes.byref(self._hk_ref))
            if st_r != 0:
                self.close()
                return False, f"Control+Option+C 可能已被其他软件占用 (err={st_r})"
            self.active = True
            return True, "Control+Option+C 全局热键已就绪"
        except Exception as e:
            return False, str(e)

    def poll(self) -> bool:
        if not self.active or self.carbon is None:
            return False
        evt = ctypes.c_void_p()
        c = self.carbon
        while c.ReceiveNextEvent(0, None, 0.0, True, ctypes.byref(evt)) == 0 and evt.value:
            if c.GetEventClass(evt) == self.EVENT_CLASS_KEYBOARD and c.GetEventKind(evt) == self.EVENT_HOTKEY_PRESSED:
                self._fired = True
            c.SendEventToEventTarget(evt, self._disp)
            c.ReleaseEvent(evt)
        if self._fired:
            self._fired = False
            return True
        return False

    def close(self):
        c = self.carbon
        if c is not None:
            if self._hk_ref.value:
                try:
                    c.UnregisterEventHotKey(self._hk_ref)
                except Exception:
                    pass
                self._hk_ref = ctypes.c_void_p()
            if self._handler_ref.value:
                try:
                    c.RemoveEventHandler(self._handler_ref)
                except Exception:
                    pass
                self._handler_ref = ctypes.c_void_p()
        self.active = False
        self.carbon = None


def notify(title: str, message: str, enabled: bool = True, nonblocking: bool = False):
    if not enabled:
        return
    script = "on run argv\ndisplay notification (item 2 of argv) with title (item 1 of argv)\nend run"
    cmd = ["osascript", "-e", script, title, message]
    if nonblocking:
        def _send_async():
            try:
                subprocess.run(cmd, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, check=False, timeout=5.0)
            except Exception:
                pass
        threading.Thread(target=_send_async, daemon=True).start()
    else:
        try:
            subprocess.run(cmd, capture_output=True, check=False, timeout=5.0)
        except Exception:
            pass


def send_clipboard_text(text: str, vid: int, pid: int, notify_on: bool) -> int:
    try:
        with AirkeyMacHid(vid, pid) as hid:
            ok, msg = hid.send_text(text)
        print(f"[{'OK' if ok else 'FAIL'}] {msg}")
        notify("Airkey 已复制到手机" if ok else "Airkey 发送失败", msg, notify_on)
        return 0 if ok else 1
    except Exception as e:
        print(f"[ERROR] {e}", file=sys.stderr)
        notify("Airkey 发送失败", str(e), notify_on)
        return 2


def run_ping(vid: int, pid: int, notify_on: bool) -> int:
    try:
        with AirkeyMacHid(vid, pid) as hid:
            ok, msg = hid.ping()
        print(f"[{'OK' if ok else 'WARN'}] {msg}")
        notify("Airkey 设备检测", msg, notify_on)
        return 0 if ok else 1
    except Exception as e:
        print(f"[ERROR] {e}", file=sys.stderr)
        notify("Airkey 设备检测失败", str(e), notify_on)
        return 2


def run_watch(vid: int, pid: int, notify_on: bool) -> int:
    print("已开启自动监听：按 Cmd+C 复制任意文字即自动发往手机（按 Ctrl+C 停止）...")
    last_text = read_clipboard()
    try:
        while True:
            time.sleep(0.25)
            cur = read_clipboard()
            if cur and cur != last_text:
                last_text = cur
                send_clipboard_text(cur, vid, pid, notify_on)
    except KeyboardInterrupt:
        print("\n已停止监听。")
        return 0


def run_self_test() -> int:
    check = crc16_ccitt(b"123456789")
    assert check == 0x29B1, f"CRC mismatch: 0x{check:04X}"
    sample = "患者男，BP 120/80 mmHg，SpO₂ 98%，T 37.5℃。\n" * 10
    raw = sample.encode("utf-8")
    crc = crc16_ccitt(raw)
    frames = [build_frame(CMD_START, 7, arg16=len(raw))]
    seq = 0
    for i in range(0, len(raw), PAYLOAD_MAX):
        frames.append(build_frame(CMD_DATA, 7, arg16=seq, payload=raw[i : i + PAYLOAD_MAX]))
        seq += 1
    frames.append(build_frame(CMD_END, 7, arg16=crc))
    assert all(len(f) == FRAME_SIZE for f in frames)
    reassembled = bytearray()
    for f in frames[1:-1]:
        reassembled.extend(f[HEADER_SIZE : HEADER_SIZE + f[3]])
    assert bytes(reassembled) == raw and crc16_ccitt(bytes(reassembled)) == crc

    # 自检手机 -> Mac 瞬发粘贴 0xCC 帧重组与 CRC 校验
    asm = PastePushAssembler()
    push_frames = []
    start_f = bytearray(FRAME_SIZE)
    start_f[0], start_f[1], start_f[2], start_f[3] = MAGIC_PUSH, PUSH_START, 9, 1
    start_f[4], start_f[5] = len(raw) & 0xFF, (len(raw) >> 8) & 0xFF
    push_frames.append(bytes(start_f))
    seq = 0
    for i in range(0, len(raw), PAYLOAD_MAX):
        chunk = raw[i : i + PAYLOAD_MAX]
        df = bytearray(FRAME_SIZE)
        df[0], df[1], df[2], df[3] = MAGIC_PUSH, PUSH_DATA, 9, len(chunk)
        df[4], df[5] = seq & 0xFF, (seq >> 8) & 0xFF
        df[HEADER_SIZE : HEADER_SIZE + len(chunk)] = chunk
        push_frames.append(bytes(df))
        seq += 1
    end_f = bytearray(FRAME_SIZE)
    end_f[0], end_f[1], end_f[2], end_f[3] = MAGIC_PUSH, PUSH_END, 9, 1
    end_f[4], end_f[5] = crc & 0xFF, (crc >> 8) & 0xFF
    push_frames.append(bytes(end_f))

    final_ev = None
    for pf in push_frames:
        ev = asm.feed(pf)
        if ev is not None:
            final_ev = ev
    assert final_ev is not None and final_ev[0] == "COMPLETE" and final_ev[1] == 9 and final_ev[2][0] == raw

    # 自检 V2：大文本 (>64 KiB) Raw Deflate 32位长度重组 + Zip Bomb 拦截 + 前台 PID 接口
    v2_text = "  患者男性，68岁，SpO₂ 98%，一般情况可，心肺听诊无殊。\n" * 1800
    v2_plain = v2_text.encode("utf-8")
    assert len(v2_plain) > 65536
    v2_wire = deflate_raw(v2_plain)
    v2_crc = crc16_ccitt(v2_wire)
    asm2 = PastePushAssembler()
    sf2 = bytearray(FRAME_SIZE)
    sf2[0], sf2[1], sf2[2], sf2[3] = MAGIC_PUSH, PUSH_START, 10, PASTE_FLAG_AUTO_PASTE | PASTE_FLAG_DEFLATE
    sf2[4] = len(v2_wire) & 0xFF
    sf2[5] = (len(v2_wire) >> 8) & 0xFF
    sf2[6] = (len(v2_wire) >> 16) & 0xFF
    sf2[7] = (len(v2_wire) >> 24) & 0xFF
    assert asm2.feed(bytes(sf2)) is None
    for sq, off in enumerate(range(0, len(v2_wire), PAYLOAD_MAX)):
        ck = v2_wire[off : off + PAYLOAD_MAX]
        df2 = bytearray(FRAME_SIZE)
        df2[0], df2[1], df2[2], df2[3] = MAGIC_PUSH, PUSH_DATA, 10, len(ck)
        df2[4], df2[5] = sq & 0xFF, (sq >> 8) & 0xFF
        df2[HEADER_SIZE : HEADER_SIZE + len(ck)] = ck
        assert asm2.feed(bytes(df2)) is None
    ef2 = bytearray(FRAME_SIZE)
    ef2[0], ef2[1], ef2[2], ef2[3] = MAGIC_PUSH, PUSH_END, 10, PASTE_FLAG_AUTO_PASTE | PASTE_FLAG_DEFLATE
    ef2[4], ef2[5] = v2_crc & 0xFF, (v2_crc >> 8) & 0xFF
    ev2 = asm2.feed(bytes(ef2))
    assert ev2 is not None and ev2[0] == "COMPLETE" and ev2[2][0].decode("utf-8", errors="strict") == v2_text

    bomb = deflate_raw(b"0" * (420 * 1024))
    bomb_blocked = False
    try:
        inflate_raw_bounded(bomb, MAX_PLAIN_BYTES)
    except ValueError:
        bomb_blocked = True
    assert bomb_blocked, "Zip bomb must be rejected"
    _pid = get_frontmost_app_pid()
    assert isinstance(_pid, int) and _pid >= 0

    api = _MacIOKit()
    assert api.iokit.IOHIDManagerCreate is not None
    hk = MacGlobalHotkey()
    hk_ok, hk_msg = hk.open()
    if hk_ok:
        hk.close()
    print(
        f"[SELF-TEST OK] macOS single-file .command CRC16=0x{check:04X}, frames={len(frames)}, "
        f"V1+V2 deflate({len(v2_plain)}B->{len(v2_wire)}B) & ZipBomb OK, frontPID={_pid}, IOKit OK, "
        f"CarbonHotKey={'OK' if hk_ok else 'SKIP(' + hk_msg + ')'}."
    )
    return 0


def run_listen(vid: int, pid: int, notify_on: bool, interactive: bool = False) -> int:
    lock_file = None
    lock_path = os.path.join(tempfile.gettempdir(), f"airkey_clipboard_mac_{os.getuid()}.lock")
    try:
        fd = os.open(lock_path, os.O_CREAT | os.O_RDWR | os.O_NOFOLLOW, 0o600)
        lock_file = os.fdopen(fd, "r+", encoding="utf-8")
        fcntl.flock(lock_file.fileno(), fcntl.LOCK_EX | fcntl.LOCK_NB)
    except OSError:
        if lock_file is not None:
            try:
                lock_file.close()
            except Exception:
                pass
        print("[INFO] Airkey macOS 双向助手已在运行，无需重复打开。", flush=True)
        return 0

    stop_requested = [False]

    def _on_stop_sig(_signum, _frame):
        stop_requested[0] = True

    signal.signal(signal.SIGINT, _on_stop_sig)
    signal.signal(signal.SIGTERM, _on_stop_sig)
    if hasattr(signal, "SIGHUP"):
        signal.signal(signal.SIGHUP, _on_stop_sig)

    hk = MacGlobalHotkey()
    hk_ok, hk_msg = hk.open()
    ax_trusted = is_accessibility_trusted()
    print("=" * 66)
    print("  Airkey ESP32-S3-Zero macOS 双向瞬发助手（手机秒贴 + 全局热键回传）")
    print("=" * 66)
    if interactive:
        print("已自动开启双向模式（保持本窗口打开即可，最小化不影响）：")
        print("  • 手机 → Mac：手机点击发送 → 约 0.1~0.3 秒整段秒贴进当前光标")
        if hk_ok:
            if ax_trusted:
                print("  • Mac → 手机：任意窗口选中文字直接按【Control + Option + C】自动复制并秒传手机")
            else:
                print("  • Mac → 手机：先 Cmd+C 复制，再在任意窗口按【Control + Option + C】秒传手机（免权限）")
                print("    （提示：若想省去先按 Cmd+C，在「隐私与安全性 → 辅助功能」勾选终端后重开即可）")
        else:
            print(f"  • [WARN] 全局快捷键未启用：{hk_msg}（仍可用终端 [s] 或 [w] 发送）")
        print("  • 控制台命令（输入字母回车）：[s] 发剪贴板给手机  [p] 检测状态  [w] 开关Cmd+C自动发  [q] 退出")
        print("-" * 66)
    else:
        print(f"已启动后台监听模式（热键：{hk_msg}，按 Ctrl+C 退出）...")

    hid: AirkeyMacHid | None = None
    asm = PastePushAssembler()
    last_hb = 0.0
    last_connect_try = 0.0
    last_hk_ts = 0.0
    watch_enabled = False
    last_clip = read_clipboard()
    last_pasted_text = ""
    last_clip_poll = 0.0
    disconnected_announced = False

    def close_hid(send_offline: bool):
        nonlocal hid
        if hid is not None:
            if send_offline:
                try:
                    hid.send_helper_hello(0)
                except Exception:
                    pass
            hid.close()
            hid = None

    try:
        while not stop_requested[0]:
            now = time.monotonic()

            if hid is None:
                if now - last_connect_try >= 1.5:
                    last_connect_try = now
                    cand = AirkeyMacHid(vid, pid)
                    try:
                        cand.open()
                        cand.send_helper_hello(HELPER_LEASE_SEC)
                        ok, status_msg = cand.ping()
                        hid = cand
                        asm.reset()
                        last_hb = now
                        disconnected_announced = False
                        print(f"[ONLINE] 瞬发粘贴已就绪 | {status_msg}", flush=True)
                    except Exception as e:
                        cand.close()
                        if not disconnected_announced:
                            print(f"[WAIT] 等待插入双向固件 ESP32-S3-Zero... ({e})", flush=True)
                            disconnected_announced = True
                time.sleep(0.08)
            else:
                try:
                    if now - last_hb >= HELPER_HEARTBEAT_SEC:
                        hid.send_helper_hello(HELPER_LEASE_SEC)
                        last_hb = now

                    for pf in hid.poll_push_frames(0.03):
                        ev = asm.feed(pf)
                        if ev is None:
                            continue
                        kind, mid, data = ev
                        if kind == "COMPLETE":
                            plain_bytes, p_flags, start_pid = data
                            try:
                                text = plain_bytes.decode("utf-8", errors="strict")
                            except UnicodeDecodeError:
                                hid.send_paste_ack(mid, PASTE_ACK_ERR_CRC, 0)
                                print("[FAIL] 收到非法 UTF-8 剪贴板数据，已拒绝写入", file=sys.stderr, flush=True)
                                continue
                            if write_clipboard(text):
                                last_pasted_text = text
                                last_clip = text
                                end_pid = get_frontmost_app_pid()
                                focus_changed = (
                                    bool(p_flags & PASTE_FLAG_AUTO_PASTE)
                                    and start_pid > 0
                                    and end_pid > 0
                                    and end_pid != start_pid
                                )
                                ack_st = PASTE_ACK_OK_MANUAL if focus_changed else PASTE_ACK_OK
                                hid.send_paste_ack(mid, ack_st, len(plain_bytes))
                                preview = text.replace("\n", " ")[:24]
                                if focus_changed:
                                    print(
                                        f"[PASTE-MANUAL] 窗口已切换，仅写入剪贴板 {len(text)} 字（{len(plain_bytes)} B），请手动 Cmd+V",
                                        flush=True,
                                    )
                                    notify(
                                        "已写入剪贴板（防误贴）",
                                        f"检测到窗口已切换，已安全保存 {len(text)} 字，请手动按 Cmd+V",
                                        notify_on,
                                        nonblocking=True,
                                    )
                                else:
                                    print(
                                        f"[PASTE] 已瞬发粘贴 {len(text)} 字（{len(plain_bytes)} B）：{preview}{'…' if len(text) > 24 else ''}",
                                        flush=True,
                                    )
                            else:
                                hid.send_paste_ack(mid, PASTE_ACK_ERR_CLIP, 0)
                                print("[FAIL] 写入 macOS 剪贴板失败", file=sys.stderr, flush=True)
                        elif kind == "ERROR":
                            hid.send_paste_ack(mid, int(data), 0)
                            print(f"[WARN] 收到异常瞬发粘贴帧 (err={data})，已通知手机降级打字", file=sys.stderr, flush=True)

                    if watch_enabled and now - last_clip_poll >= 0.3:
                        last_clip_poll = now
                        cur = read_clipboard()
                        if cur and cur != last_clip and cur != last_pasted_text:
                            last_clip = cur
                            ok, msg = hid.send_text(cur, renew_paste_lease=True)
                            asm.reset()
                            last_hb = time.monotonic()
                            print(f"[{'OK' if ok else 'FAIL'}] Cmd+C 自动发送：{msg}", flush=True)
                            notify("Airkey 已复制到手机" if ok else "Airkey 发送失败", msg, notify_on, nonblocking=True)
                except Exception as e:
                    print(f"[WARN] USB 连接中断，等待重新插回板子... ({e})", flush=True)
                    close_hid(send_offline=False)
                    disconnected_announced = True
                    last_connect_try = now

            if hk.poll() and (now - last_hk_ts >= 0.35):
                last_hk_ts = now
                if hid is None:
                    print("[WARN] 快捷键触发：ESP32-S3-Zero 未连接，无法发送", flush=True)
                    notify("Airkey 未连接", "请先插入双向固件 ESP32-S3-Zero", notify_on, nonblocking=True)
                else:
                    try:
                        if is_accessibility_trusted():
                            post_clean_cmd_c()
                        txt = read_clipboard()
                        last_clip = txt
                        ok, msg = hid.send_text(txt, renew_paste_lease=True)
                        asm.reset()
                        last_hb = time.monotonic()
                        print(f"[{'OK' if ok else 'FAIL'}] Control+Option+C：{msg}", flush=True)
                        notify("Airkey 已复制到手机" if ok else "Airkey 发送失败", msg, notify_on, nonblocking=True)
                    except Exception as e:
                        print(f"[WARN] 快捷键发送中断，将自动重连... ({e})", flush=True)
                        notify("Airkey 连接中断", str(e), notify_on, nonblocking=True)
                        close_hid(send_offline=False)
                        disconnected_announced = True
                        last_connect_try = now

            if interactive:
                try:
                    ready_in, _, _ = select.select([sys.stdin], [], [], 0)
                except Exception:
                    ready_in = []
                if ready_in:
                    line = sys.stdin.readline()
                    if not line:
                        break
                    choice = line.strip().lower()
                    if choice in ("q", "quit", "exit"):
                        break
                    elif choice in ("s", "1"):
                        if hid is None:
                            print("[WARN] 板子未连接，无法发送", flush=True)
                        else:
                            try:
                                cur_txt = read_clipboard()
                                last_clip = cur_txt
                                ok, msg = hid.send_text(cur_txt, renew_paste_lease=True)
                                asm.reset()
                                last_hb = time.monotonic()
                                print(f"[{'OK' if ok else 'FAIL'}] {msg}", flush=True)
                            except Exception as e:
                                print(f"[WARN] 发送时 USB 中断，将自动重连... ({e})", flush=True)
                                close_hid(send_offline=False)
                                disconnected_announced = True
                                last_connect_try = now
                    elif choice in ("p", "2"):
                        if hid is None:
                            print("[WARN] 板子未连接", flush=True)
                        else:
                            try:
                                ok, msg = hid.ping()
                                print(f"[{'OK' if ok else 'WARN'}] {msg}", flush=True)
                            except Exception as e:
                                print(f"[WARN] 检测时 USB 中断，将自动重连... ({e})", flush=True)
                                close_hid(send_offline=False)
                                disconnected_announced = True
                                last_connect_try = now
                    elif choice in ("w", "3"):
                        watch_enabled = not watch_enabled
                        last_clip = read_clipboard()
                        print(f"[INFO] Cmd+C 自动发往手机已{'开启' if watch_enabled else '关闭'}", flush=True)
    except KeyboardInterrupt:
        print("\n已停止 Airkey 助手。")
    finally:
        hk.close()
        close_hid(send_offline=True)
        if lock_file is not None:
            try:
                fcntl.flock(lock_file.fileno(), fcntl.LOCK_UN)
            except Exception:
                pass
            try:
                lock_file.close()
            except Exception:
                pass
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description="Airkey ESP32-S3-Zero macOS 单文件双向助手")
    group = parser.add_mutually_exclusive_group()
    group.add_argument("--listen", action="store_true", help="后台常驻监听手机瞬发粘贴（免辅助功能权限）")
    group.add_argument("--copy-and-send", action="store_true", help="模拟 Cmd+C 复制选中文字并发送到手机")
    group.add_argument("--send", action="store_true", help="直接发送当前剪贴板文本")
    group.add_argument("--watch", action="store_true", help="监听 Cmd+C 自动发送到手机")
    group.add_argument("--ping", action="store_true", help="检测板子与手机状态")
    group.add_argument("--text", type=str, help="直接发送指定文本")
    group.add_argument("--self-test", action="store_true", help="离线协议与 IOKit 绑定自检")
    parser.add_argument("--vid", type=lambda s: int(s, 0), default=DEFAULT_VID)
    parser.add_argument("--pid", type=lambda s: int(s, 0), default=DEFAULT_PID)
    parser.add_argument("--no-notify", action="store_true")
    args = parser.parse_args()

    if args.self_test:
        return run_self_test()

    notify_on = not args.no_notify

    if args.listen:
        return run_listen(args.vid, args.pid, notify_on, interactive=False)
    if args.ping:
        return run_ping(args.vid, args.pid, notify_on)
    if args.watch:
        return run_watch(args.vid, args.pid, notify_on)
    if args.text is not None:
        return send_clipboard_text(args.text, args.vid, args.pid, notify_on)
    if args.send:
        return send_clipboard_text(read_clipboard(), args.vid, args.pid, notify_on)
    if args.copy_and_send:
        simulate_cmd_c(notify_on)
        return send_clipboard_text(read_clipboard(), args.vid, args.pid, notify_on)

    # 无参数调用：
    # - 被「快捷指令 Shortcuts」后台调用（无交互终端）时，直接发送传入选中文本，或自动模拟 Cmd+C 复制并发送
    # - 被 Finder 双击打开（有交互终端）时，立即进入双向瞬发守护模式（同时支持快捷发送/检测）
    if not sys.stdin.isatty():
        piped = sys.stdin.read()
        if piped and piped.strip():
            return send_clipboard_text(piped, args.vid, args.pid, notify_on)
        simulate_cmd_c(notify_on)
        return send_clipboard_text(read_clipboard(), args.vid, args.pid, notify_on)

    return run_listen(args.vid, args.pid, notify_on, interactive=True)


if __name__ == "__main__":
    sys.exit(main())
