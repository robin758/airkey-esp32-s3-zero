#!/usr/bin/env bash
set -euo pipefail

# CareKey ESP32-S3-Zero macOS 单文件双向剪贴板脚本（纯系统 python3 + IOKit，零第三方依赖）
#
# 用法：
#   1. 在 macOS 自带「快捷指令 Shortcuts」里新建「运行 Shell 脚本」，填入本文件绝对路径，
#      并绑定全局快捷键 Control+Option+C：
#      触发后自动复制当前选中文字并发送到手机（未选中则发送当前剪贴板）。
#   2. 在 Finder 直接双击本文件：自动检测板子状态并打开简洁测试菜单。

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
  echo "错误：未找到 python3。" >&2
  exit 1
fi

SCRIPT_PATH="$(cd "$(dirname "$0")" && pwd)/$(basename "$0")"
export CAREKEY_SCRIPT_PATH="$SCRIPT_PATH"

exec "$PY_BIN" -c '
import os
p = os.environ["CAREKEY_SCRIPT_PATH"]
marker = "\n###__CAREKEY_" + "PY_START__###\n"
src = open(p, "r", encoding="utf-8").read().split(marker, 1)[1]
exec(compile(src, p, "exec"), {"__name__": "__main__", "__file__": p})
' "$@"
exit 0

###__CAREKEY_PY_START__###
from __future__ import annotations

import argparse
import ctypes
import os
import subprocess
import sys
import time
from collections import deque

DEFAULT_VID = 0x303A
DEFAULT_PID = 0x4012
RAW_USAGE_PAGE = 0xFF00

FRAME_SIZE = 64
HEADER_SIZE = 6
PAYLOAD_MAX = 58
MAX_BYTES = 32768

MAGIC_REQ = 0xCA
MAGIC_RSP = 0xCB

CMD_START = 0x01
CMD_DATA = 0x02
CMD_END = 0x03
CMD_PING = 0x10

RSP_ACK_OK = 0x00
RSP_OK_SENT = 0x01
RSP_ERR_NO_PHONE = 0x02
RSP_ERR_TOO_LARGE = 0x03
RSP_ERR_CRC = 0x04
RSP_ERR_SEQ = 0x05
RSP_ERR_BUSY = 0x06
RSP_ERR_BLE_FAIL = 0x07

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


def build_frame(cmd: int, msg_id: int, arg16: int = 0, payload: bytes = b"") -> bytes:
    if len(payload) > PAYLOAD_MAX:
        raise ValueError("payload exceeds 58 bytes")
    buf = bytearray(FRAME_SIZE)
    buf[0] = MAGIC_REQ
    buf[1] = cmd & 0xFF
    buf[2] = msg_id & 0xFF
    buf[3] = len(payload) & 0xFF
    buf[4] = arg16 & 0xFF
    buf[5] = (arg16 >> 8) & 0xFF
    if payload:
        buf[HEADER_SIZE : HEADER_SIZE + len(payload)] = payload
    return bytes(buf)


def parse_response(frame: bytes) -> dict:
    if len(frame) < FRAME_SIZE or frame[0] != MAGIC_RSP:
        raise ValueError("invalid response frame")
    info_raw = frame[6:].split(b"\x00", 1)[0]
    info = info_raw.decode("ascii", errors="replace")
    return {
        "status": frame[1],
        "msg_id": frame[2],
        "flags": frame[3],
        "detail": frame[4] | (frame[5] << 8),
        "info": info,
    }


def describe_error(status: int, info: str) -> str:
    if status == RSP_ACK_OK:
        return "设备就绪"
    if status == RSP_OK_SENT:
        return "已发送到手机"
    if status == RSP_ERR_NO_PHONE:
        if info in ("NO_0x1237_SUB", "OLD_APP"):
            return "手机已连蓝牙，但未安装双向版 CareKey Lite App"
        return "手机蓝牙未连接 ESP32-S3-Zero"
    if status == RSP_ERR_TOO_LARGE:
        return "文本超过 32 KB 上限"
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


class CareKeyMacHid:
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
        self._cb = IOHIDReportCallback(self._on_input_report)

    def _on_input_report(self, _ctx, _result, _sender, _rtype, _report_id, report_ptr, report_len):
        if report_len >= FRAME_SIZE and report_ptr:
            raw = bytes(report_ptr[i] for i in range(FRAME_SIZE))
            if raw[0] == MAGIC_RSP:
                self._rx_queue.append(raw)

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
                raise RuntimeError("未匹配到 CareKey Raw HID 设备")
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

    def ping(self) -> tuple[bool, str]:
        self._rx_queue.clear()
        msg_id = self._next_msg_id()
        self.write_frame(build_frame(CMD_PING, msg_id))
        rsp = self.read_response(msg_id, timeout_sec=2.0)
        if not rsp:
            return False, "等待 ESP32-S3-Zero 响应超时"
        ble_conn = bool(rsp["flags"] & 0x01)
        clip_sub = bool(rsp["flags"] & 0x02)
        mtu = rsp["detail"]
        if ble_conn and clip_sub:
            return True, f"USB 与手机双向通道全部就绪（BLE MTU={mtu}）"
        if ble_conn:
            return False, "USB 正常、手机已连蓝牙，但手机未订阅 0x1237（请安装双向版 CareKey Lite）"
        return False, "USB Raw HID 正常，但手机尚未连接蓝牙"

    def send_text(self, text: str) -> tuple[bool, str]:
        last_res = (False, "发送失败")
        for attempt in range(2):
            ok, msg, retryable = self._send_text_once(text)
            if ok or not retryable or attempt == 1:
                return ok, msg
            last_res = (ok, msg)
            time.sleep(0.22)
        return last_res

    def _send_text_once(self, text: str) -> tuple[bool, str, bool]:
        t0 = time.monotonic()
        if not text:
            return False, "剪贴板为空（无文本内容）", False
        utf8 = text.encode("utf-8")
        if len(utf8) > MAX_BYTES:
            return False, f"文本过长（{len(utf8)} 字节），超过 32 KB 上限", False

        self._rx_queue.clear()
        msg_id = self._next_msg_id()
        crc = crc16_ccitt(utf8)

        self.write_frame(build_frame(CMD_START, msg_id, arg16=len(utf8)))
        start_rsp = self.read_response(msg_id, timeout_sec=2.0)
        if not start_rsp:
            return False, "设备未响应 START 帧", False
        if start_rsp["status"] != RSP_ACK_OK:
            st = start_rsp["status"]
            return False, describe_error(st, start_rsp["info"]), st in (RSP_ERR_CRC, RSP_ERR_SEQ, RSP_ERR_BUSY)

        seq = 0
        offset = 0
        while offset < len(utf8):
            chunk = utf8[offset : offset + PAYLOAD_MAX]
            self.write_frame(build_frame(CMD_DATA, msg_id, arg16=seq, payload=chunk))
            offset += len(chunk)
            seq += 1

        self.write_frame(build_frame(CMD_END, msg_id, arg16=crc))
        final_timeout = min(35.0, max(10.0, 10.0 + len(utf8) / 1000.0))
        final_rsp = self.read_response(msg_id, timeout_sec=final_timeout)
        elapsed_ms = int((time.monotonic() - t0) * 1000)
        if not final_rsp:
            return False, "等待手机接收确认超时", False
        if final_rsp["status"] == RSP_OK_SENT:
            return True, f"已发往手机：{len(text)} 字（{len(utf8)} B，耗时 {elapsed_ms} ms）", False
        st = final_rsp["status"]
        return False, describe_error(st, final_rsp["info"]), st in (RSP_ERR_CRC, RSP_ERR_SEQ, RSP_ERR_BUSY)


def read_clipboard() -> str:
    env = dict(os.environ)
    env.pop("LC_ALL", None)
    env["LANG"] = "en_US.UTF-8"
    env["LC_CTYPE"] = "UTF-8"
    res = subprocess.run(["pbpaste", "-Prefer", "txt"], capture_output=True, check=False, env=env)
    return res.stdout.decode("utf-8", errors="replace")


def simulate_cmd_c(notify_on: bool = False) -> bool:
    res = subprocess.run(
        ["osascript", "-e", 'tell application "System Events" to keystroke "c" using {command down}'],
        capture_output=True,
        check=False,
    )
    if res.returncode != 0:
        err = res.stderr.decode("utf-8", errors="replace").strip()
        if "1002" in err or "assistive" in err.lower() or "not allowed" in err.lower():
            print("[WARN] 模拟 Cmd+C 需要辅助功能权限；建议将快捷指令输入设为「快捷指令输入」免权限传文本。", file=sys.stderr)
            if notify_on:
                notify("CareKey 提示", "模拟复制缺少辅助功能权限，改发已有剪贴板（建议快捷指令设为接收文本）", True)
        return False
    time.sleep(0.18)
    return True


def notify(title: str, message: str, enabled: bool = True):
    if not enabled:
        return
    script = "on run argv\ndisplay notification (item 2 of argv) with title (item 1 of argv)\nend run"
    subprocess.run(["osascript", "-e", script, title, message], capture_output=True, check=False)


def send_clipboard_text(text: str, vid: int, pid: int, notify_on: bool) -> int:
    try:
        with CareKeyMacHid(vid, pid) as hid:
            ok, msg = hid.send_text(text)
        print(f"[{'OK' if ok else 'FAIL'}] {msg}")
        notify("CareKey 已复制到手机" if ok else "CareKey 发送失败", msg, notify_on)
        return 0 if ok else 1
    except Exception as e:
        print(f"[ERROR] {e}", file=sys.stderr)
        notify("CareKey 发送失败", str(e), notify_on)
        return 2


def run_ping(vid: int, pid: int, notify_on: bool) -> int:
    try:
        with CareKeyMacHid(vid, pid) as hid:
            ok, msg = hid.ping()
        print(f"[{'OK' if ok else 'WARN'}] {msg}")
        notify("CareKey 设备检测", msg, notify_on)
        return 0 if ok else 1
    except Exception as e:
        print(f"[ERROR] {e}", file=sys.stderr)
        notify("CareKey 设备检测失败", str(e), notify_on)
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
    sample = "患者男，BP 120/80 mmHg，SpO2 98%，T 37.5℃。\n" * 10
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
    api = _MacIOKit()
    assert api.iokit.IOHIDManagerCreate is not None
    print(f"[SELF-TEST OK] macOS single-file .command CRC16=0x{check:04X}, frames={len(frames)}, IOKit OK.")
    return 0


def interactive_menu(vid: int, pid: int, notify_on: bool) -> int:
    script_path = os.environ.get("CAREKEY_SCRIPT_PATH", "CareKey_Clipboard_Mac.command")
    print("=" * 64)
    print("  CareKey ESP32-S3-Zero macOS 双向剪贴板单文件助手")
    print("=" * 64)
    run_ping(vid, pid, False)
    print("")
    print("一键配置全局快捷键 Control+Option+C（复制并发送到手机）：")
    print("  1. 打开自带「快捷指令 Shortcuts」→ 新建 → 拖入「运行 Shell 脚本」")
    print(f'  2. 脚本框只填这一行："{script_path}"')
    print("  3. 右上角 ⓘ → 勾选「用作快速操作」→ 添加键盘快捷键 Control+Option+C")
    print("     （推荐同时把「运行 Shell 脚本」的输入设为「快捷指令输入」，零辅助功能权限！）")
    print("-" * 64)
    while True:
        print("\n请选择操作： [1] 发送当前剪贴板  [2] 检测板子状态  [3] 临时监听 Cmd+C  [q] 退出")
        try:
            choice = input("> ").strip().lower()
        except EOFError:
            return 0
        if choice == "1":
            send_clipboard_text(read_clipboard(), vid, pid, notify_on)
        elif choice == "2":
            run_ping(vid, pid, False)
        elif choice == "3":
            run_watch(vid, pid, notify_on)
        elif choice in ("q", "quit", "exit"):
            return 0


def main() -> int:
    parser = argparse.ArgumentParser(description="CareKey ESP32-S3-Zero macOS 单文件剪贴板工具")
    group = parser.add_mutually_exclusive_group()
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
    # - 被 Finder 双击打开（有交互终端）时，进入简洁检测与测试菜单
    if not sys.stdin.isatty():
        piped = sys.stdin.read()
        if piped and piped.strip():
            return send_clipboard_text(piped, args.vid, args.pid, notify_on)
        simulate_cmd_c(notify_on)
        return send_clipboard_text(read_clipboard(), args.vid, args.pid, notify_on)

    return interactive_menu(args.vid, args.pid, notify_on)


if __name__ == "__main__":
    sys.exit(main())
