#!/usr/bin/env python3
"""
CareKey ESP32-S3-Zero 双向剪贴板 macOS 客户端（纯系统标准库 + IOKit，零第三方依赖）

仅使用 USB Vendor Raw HID (VID=0x303A, PID=0x4012, UsagePage=0xFF00)，
无需 U 盘/串口权限，且 Vendor UsagePage 在 macOS 下无需「输入监控」权限即可工作。

常用命令：
  python3 carekey_clip_mac.py --send             # 发送当前 macOS 剪贴板到手机（默认）
  python3 carekey_clip_mac.py --copy-and-send    # 模拟 Cmd+C 复制当前选中文字并发送
  python3 carekey_clip_mac.py --watch            # 实时监听剪贴板变化并自动推给手机
  python3 carekey_clip_mac.py --ping             # 检测板子与手机 BLE (0x1237) 状态
  python3 carekey_clip_mac.py --text "测试文本"  # 发送指定文本
  python3 carekey_clip_mac.py --self-test        # 离线协议与 IOKit 绑定自检
"""

from __future__ import annotations

import argparse
import ctypes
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
CMD_CANCEL = 0x04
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
    """CRC-16/CCITT-FALSE: poly=0x1021, init=0xFFFF."""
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
            return "手机已连蓝牙，但未安装/启用双向版 CareKey Lite App"
        return "手机蓝牙未连接 ESP32-S3-Zero"
    if status == RSP_ERR_TOO_LARGE:
        return "剪贴板文本超过 32 KB 上限"
    if status == RSP_ERR_CRC:
        return "USB 校验失败（CRC 不匹配），请重试"
    if status == RSP_ERR_SEQ:
        return "USB 分包序号异常，请重试"
    if status == RSP_ERR_BUSY:
        return "上一条剪贴板仍在推送给手机，请稍候"
    if status == RSP_ERR_BLE_FAIL:
        return "蓝牙推送给手机失败（可能中途断开）"
    return f"设备返回错误码 0x{status:02X} ({info})"


class _MacIOKit:
    def __init__(self):
        self.cf = ctypes.CDLL("/System/Library/Frameworks/CoreFoundation.framework/CoreFoundation")
        self.iokit = ctypes.CDLL("/System/Library/Frameworks/IOKit.framework/IOKit")

        # CoreFoundation 函数签名
        self.cf.CFRelease.argtypes = [ctypes.c_void_p]
        self.cf.CFRelease.restype = None

        self.cf.CFStringCreateWithCString.argtypes = [ctypes.c_void_p, ctypes.c_char_p, ctypes.c_uint32]
        self.cf.CFStringCreateWithCString.restype = ctypes.c_void_p

        self.cf.CFNumberCreate.argtypes = [ctypes.c_void_p, ctypes.c_long, ctypes.c_void_p]
        self.cf.CFNumberCreate.restype = ctypes.c_void_p

        self.cf.CFDictionaryCreateMutable.argtypes = [
            ctypes.c_void_p,
            ctypes.c_long,
            ctypes.c_void_p,
            ctypes.c_void_p,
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

        # IOKit HID 函数签名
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
        pairs = [
            (b"VendorID", self.vid),
            (b"ProductID", self.pid),
            (b"PrimaryUsagePage", self.usage_page),
        ]
        for key_bytes, val_int in pairs:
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
                f"未检测到双向固件 ESP32-S3-Zero (VID=0x{self.vid:04X}, PID=0x{self.pid:04X}, UsagePage=0x{self.usage_page:04X})。"
                "请确认已插入板子并刷入 bidirectional_hid 固件。"
            )

        try:
            count = api.cf.CFSetGetCount(dev_set)
            if count <= 0:
                self.close()
                raise RuntimeError("未匹配到 CareKey Raw HID 设备")
            arr = (ctypes.c_void_p * count)()
            api.cf.CFSetGetValues(dev_set, arr)
            self.device = arr[0]
        finally:
            api.cf.CFRelease(dev_set)

        run_loop = api.cf.CFRunLoopGetCurrent()
        api.iokit.IOHIDDeviceRegisterInputReportCallback(
            self.device, self._in_buf, FRAME_SIZE, self._cb, None
        )
        api.iokit.IOHIDDeviceScheduleWithRunLoop(
            self.device, run_loop, self.api.kCFRunLoopDefaultMode
        )

    def close(self):
        api = self.api
        if self.device:
            try:
                run_loop = api.cf.CFRunLoopGetCurrent()
                api.iokit.IOHIDDeviceUnscheduleFromRunLoop(
                    self.device, run_loop, self.api.kCFRunLoopDefaultMode
                )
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
        if len(frame64) != FRAME_SIZE:
            raise ValueError("frame must be 64 bytes")
        buf = (ctypes.c_uint8 * FRAME_SIZE).from_buffer_copy(frame64)
        ret = self.api.iokit.IOHIDDeviceSetReport(
            self.device, kIOHIDReportTypeOutput, 0, buf, FRAME_SIZE
        )
        if ret != 0:
            raise RuntimeError(f"USB Raw HID 发送失败 (IOReturn=0x{ret & 0xFFFFFFFF:08X})")

    def read_response(self, expected_msg_id: int, timeout_sec: float = 2.0) -> dict | None:
        deadline = time.monotonic() + timeout_sec
        while time.monotonic() < deadline:
            while self._rx_queue:
                raw = self._rx_queue.popleft()
                rsp = parse_response(raw)
                if expected_msg_id == 0 or rsp["msg_id"] == expected_msg_id:
                    return rsp
            remain = deadline - time.monotonic()
            if remain <= 0:
                break
            self.api.cf.CFRunLoopRunInMode(
                self.api.kCFRunLoopDefaultMode, min(0.05, remain), True
            )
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
        t0 = time.monotonic()
        if not text:
            return False, "剪贴板为空（无文本内容）"
        utf8 = text.encode("utf-8")
        if len(utf8) > MAX_BYTES:
            return False, f"文本过长（{len(utf8)} 字节），超过 32 KB 上限"

        self._rx_queue.clear()
        msg_id = self._next_msg_id()
        crc = crc16_ccitt(utf8)

        # 1) START
        self.write_frame(build_frame(CMD_START, msg_id, arg16=len(utf8)))
        start_rsp = self.read_response(msg_id, timeout_sec=2.0)
        if not start_rsp:
            return False, "设备未响应 START 帧"
        if start_rsp["status"] != RSP_ACK_OK:
            return False, describe_error(start_rsp["status"], start_rsp["info"])

        # 2) DATA 分片
        seq = 0
        offset = 0
        while offset < len(utf8):
            chunk = utf8[offset : offset + PAYLOAD_MAX]
            self.write_frame(build_frame(CMD_DATA, msg_id, arg16=seq, payload=chunk))
            offset += len(chunk)
            seq += 1

        # 3) END
        self.write_frame(build_frame(CMD_END, msg_id, arg16=crc))
        final_rsp = self.read_response(msg_id, timeout_sec=10.0)
        elapsed_ms = int((time.monotonic() - t0) * 1000)
        if not final_rsp:
            return False, "等待手机接收确认超时"
        if final_rsp["status"] == RSP_OK_SENT:
            return True, f"已发往手机：{len(text)} 字（{len(utf8)} B，耗时 {elapsed_ms} ms）"
        return False, describe_error(final_rsp["status"], final_rsp["info"])


def read_macos_clipboard() -> str:
    res = subprocess.run(["pbpaste"], capture_output=True, check=False)
    return res.stdout.decode("utf-8", errors="replace")


def simulate_cmd_c():
    subprocess.run(
        [
            "osascript",
            "-e",
            'tell application "System Events" to keystroke "c" using {command down}',
        ],
        capture_output=True,
        check=False,
    )
    time.sleep(0.18)


def notify_macos(title: str, message: str, enabled: bool = True):
    if not enabled:
        return
    script = 'on run argv\ndisplay notification (item 2 of argv) with title (item 1 of argv)\nend run'
    subprocess.run(["osascript", "-e", script, title, message], capture_output=True, check=False)


def run_self_test() -> int:
    # 1) 验证标准 CRC-16/CCITT-FALSE 测试向量 ("123456789" -> 0x29B1)
    check = crc16_ccitt(b"123456789")
    assert check == 0x29B1, f"CRC mismatch: 0x{check:04X} != 0x29B1"

    # 2) 验证中英混排分片与重组
    sample = "患者男，BP 120/80 mmHg，SpO2 98%，T 37.5℃。\n主诉：胸闷 2 天。" * 10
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
        assert f[0] == MAGIC_REQ and f[1] == CMD_DATA and f[2] == 7
        plen = f[3]
        reassembled.extend(f[HEADER_SIZE : HEADER_SIZE + plen])
    assert bytes(reassembled) == raw
    assert crc16_ccitt(bytes(reassembled)) == crc

    # 3) 验证系统 IOKit / CoreFoundation 符号绑定完整
    api = _MacIOKit()
    assert api.iokit.IOHIDManagerCreate is not None
    assert api.cf.CFRunLoopRunInMode is not None

    print(f"[SELF-TEST OK] CRC16(123456789)=0x{check:04X}, frames={len(frames)}, IOKit bindings verified.")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description="CareKey ESP32-S3-Zero macOS 剪贴板回传工具")
    group = parser.add_mutually_exclusive_group()
    group.add_argument("--send", action="store_true", help="发送当前剪贴板文本到手机（默认）")
    group.add_argument("--copy-and-send", action="store_true", help="先模拟 Cmd+C 复制当前选中文字再发送")
    group.add_argument("--watch", action="store_true", help="实时监听剪贴板变化并自动推给手机")
    group.add_argument("--ping", action="store_true", help="检测板子与手机双向通道状态")
    group.add_argument("--text", type=str, help="直接发送指定文本")
    group.add_argument("--self-test", action="store_true", help="运行离线协议与 IOKit 绑定自检")
    parser.add_argument("--vid", type=lambda s: int(s, 0), default=DEFAULT_VID, help="USB VID (默认 0x303A)")
    parser.add_argument("--pid", type=lambda s: int(s, 0), default=DEFAULT_PID, help="USB PID (默认 0x4012)")
    parser.add_argument("--no-notify", action="store_true", help="禁用 macOS 右上角系统通知")
    args = parser.parse_args()

    if args.self_test:
        return run_self_test()

    notify_on = not args.no_notify

    if args.ping:
        try:
            with CareKeyMacHid(args.vid, args.pid) as hid:
                ok, msg = hid.ping()
            print(f"[{'OK' if ok else 'WARN'}] {msg}")
            notify_macos("CareKey 设备检测", msg, notify_on)
            return 0 if ok else 1
        except Exception as e:
            print(f"[ERROR] {e}", file=sys.stderr)
            notify_macos("CareKey 设备检测失败", str(e), notify_on)
            return 2

    if args.watch:
        print("CareKey macOS 剪贴板自动监听已启动（复制文字即自动发往手机，按 Ctrl+C 退出）...")
        last_text = read_macos_clipboard()
        try:
            while True:
                time.sleep(0.25)
                current = read_macos_clipboard()
                if current and current != last_text:
                    last_text = current
                    try:
                        with CareKeyMacHid(args.vid, args.pid) as hid:
                            ok, msg = hid.send_text(current)
                        tag = "OK" if ok else "FAIL"
                        print(f"[{time.strftime('%H:%M:%S')}] [{tag}] {msg}")
                        notify_macos("CareKey 自动同步" if ok else "CareKey 发送失败", msg, notify_on)
                    except Exception as e:
                        print(f"[{time.strftime('%H:%M:%S')}] [ERROR] {e}", file=sys.stderr)
                        notify_macos("CareKey 发送失败", str(e), notify_on)
        except KeyboardInterrupt:
            print("\n已停止剪贴板监听。")
            return 0

    if args.copy_and_send:
        simulate_cmd_c()
        text = read_macos_clipboard()
    elif args.text is not None:
        text = args.text
    else:
        text = read_macos_clipboard()

    try:
        with CareKeyMacHid(args.vid, args.pid) as hid:
            ok, msg = hid.send_text(text)
        print(f"[{'OK' if ok else 'FAIL'}] {msg}")
        notify_macos("CareKey 发送成功" if ok else "CareKey 发送失败", msg, notify_on)
        return 0 if ok else 1
    except Exception as e:
        print(f"[ERROR] {e}", file=sys.stderr)
        notify_macos("CareKey 发送失败", str(e), notify_on)
        return 2


if __name__ == "__main__":
    sys.exit(main())
