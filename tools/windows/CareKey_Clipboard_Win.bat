@echo off
chcp 65001 >nul
setlocal
set "CAREKEY_SELF=%~f0"
set "CAREKEY_ARG1=%~1"
if /i "%~1"=="--once" goto :run_fg
if /i "%~1"=="--ping" goto :run_fg
if /i "%~1"=="--self-test" goto :run_fg

:: 默认双击静默启动托盘（仅注册 Ctrl+Alt+C 一键复制并发送到手机）
start "" powershell.exe -STA -NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -Command "$m = '###__CAREKEY_' + 'PS1_START__###'; $parts = (Get-Content -LiteralPath $env:CAREKEY_SELF -Raw -Encoding UTF8) -split $m, 2; Invoke-Expression $parts[1]"
exit /b 0

:run_fg
powershell.exe -STA -NoProfile -ExecutionPolicy Bypass -Command "$m = '###__CAREKEY_' + 'PS1_START__###'; $parts = (Get-Content -LiteralPath $env:CAREKEY_SELF -Raw -Encoding UTF8) -split $m, 2; Invoke-Expression $parts[1]"
exit /b %ERRORLEVEL%

###__CAREKEY_PS1_START__###
Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$modeArg = $env:CAREKEY_ARG1
if ([string]::IsNullOrEmpty($modeArg)) { $modeArg = "--tray" }

if ($ExecutionContext.SessionState.LanguageMode -ne "FullLanguage") {
    $msg = "当前 PowerShell 处于 $($ExecutionContext.SessionState.LanguageMode) 受限模式，无法调用系统 hid.dll。请改用 tools/web/clipboard-debug.html（Chrome/Edge WebHID）或联系管理员放行。"
    Write-Host "[ERROR] $msg" -ForegroundColor Red
    if ($modeArg -eq "--tray") {
        try {
            Add-Type -AssemblyName System.Windows.Forms -ErrorAction SilentlyContinue
            [System.Windows.Forms.MessageBox]::Show($msg, "CareKey 剪贴板助手", [System.Windows.Forms.MessageBoxButtons]::OK, [System.Windows.Forms.MessageBoxIcon]::Error) | Out-Null
        } catch {}
    }
    exit 2
}

$csharpSource = @'
using System;
using System.Diagnostics;
using System.Drawing;
using System.Runtime.InteropServices;
using System.Text;
using System.Threading;
using System.Windows.Forms;
using Microsoft.Win32.SafeHandles;

namespace CareKeyClipboard
{
    public sealed class SendResult
    {
        public bool Success { get; set; }
        public byte StatusCode { get; set; }
        public byte Flags { get; set; }
        public ushort Detail { get; set; }
        public int ByteCount { get; set; }
        public int CharCount { get; set; }
        public long ElapsedMs { get; set; }
        public string Message { get; set; }
    }

    public static class NativeHid
    {
        public const ushort DEFAULT_VID = 0x303A;
        public const ushort DEFAULT_PID = 0x4012;
        public const ushort RAW_USAGE_PAGE = 0xFF00;

        public const int FRAME_SIZE = 64;
        public const int HEADER_SIZE = 6;
        public const int PAYLOAD_MAX = 58;
        public const int MAX_BYTES = 32768;

        public const byte MAGIC_REQ = 0xCA;
        public const byte MAGIC_RSP = 0xCB;

        public const byte CMD_START = 0x01;
        public const byte CMD_DATA = 0x02;
        public const byte CMD_END = 0x03;
        public const byte CMD_PING = 0x10;

        public const byte RSP_ACK_OK = 0x00;
        public const byte RSP_OK_SENT = 0x01;
        public const byte RSP_ERR_NO_PHONE = 0x02;
        public const byte RSP_ERR_TOO_LARGE = 0x03;
        public const byte RSP_ERR_CRC = 0x04;
        public const byte RSP_ERR_SEQ = 0x05;
        public const byte RSP_ERR_BUSY = 0x06;
        public const byte RSP_ERR_BLE_FAIL = 0x07;

        private const uint DIGCF_PRESENT = 0x00000002;
        private const uint DIGCF_DEVICEINTERFACE = 0x00000010;
        private const uint GENERIC_READ = 0x80000000;
        private const uint GENERIC_WRITE = 0x40000000;
        private const uint FILE_SHARE_READ = 0x00000001;
        private const uint FILE_SHARE_WRITE = 0x00000002;
        private const uint OPEN_EXISTING = 3;
        private const uint FILE_FLAG_OVERLAPPED = 0x40000000;
        private const int ERROR_IO_PENDING = 997;
        private const uint WAIT_OBJECT_0 = 0x00000000;

        private static int _msgSeq = 0;

        [StructLayout(LayoutKind.Sequential)]
        private struct SP_DEVICE_INTERFACE_DATA
        {
            public int cbSize;
            public Guid InterfaceClassGuid;
            public int Flags;
            public IntPtr Reserved;
        }

        [StructLayout(LayoutKind.Sequential)]
        private struct HIDD_ATTRIBUTES
        {
            public int Size;
            public ushort VendorID;
            public ushort ProductID;
            public ushort VersionNumber;
        }

        [StructLayout(LayoutKind.Sequential)]
        private struct HIDP_CAPS
        {
            public ushort Usage;
            public ushort UsagePage;
            public ushort InputReportByteLength;
            public ushort OutputReportByteLength;
            public ushort FeatureReportByteLength;
            [MarshalAs(UnmanagedType.ByValArray, SizeConst = 17)]
            public ushort[] Reserved;
            public ushort NumberLinkCollectionNodes;
            public ushort NumberInputButtonCaps;
            public ushort NumberInputValueCaps;
            public ushort NumberInputDataIndices;
            public ushort NumberOutputButtonCaps;
            public ushort NumberOutputValueCaps;
            public ushort NumberOutputDataIndices;
            public ushort NumberFeatureButtonCaps;
            public ushort NumberFeatureValueCaps;
            public ushort NumberFeatureDataIndices;
        }

        [DllImport("hid.dll", SetLastError = true)]
        private static extern void HidD_GetHidGuid(out Guid hidGuid);

        [DllImport("hid.dll", SetLastError = true)]
        private static extern bool HidD_GetAttributes(SafeFileHandle hidDeviceObject, ref HIDD_ATTRIBUTES attributes);

        [DllImport("hid.dll", SetLastError = true)]
        private static extern bool HidD_GetPreparsedData(SafeFileHandle hidDeviceObject, out IntPtr preparsedData);

        [DllImport("hid.dll", SetLastError = true)]
        private static extern bool HidD_FreePreparsedData(IntPtr preparsedData);

        [DllImport("hid.dll", SetLastError = true)]
        private static extern int HidP_GetCaps(IntPtr preparsedData, out HIDP_CAPS capabilities);

        [DllImport("setupapi.dll", SetLastError = true, CharSet = CharSet.Auto)]
        private static extern IntPtr SetupDiGetClassDevs(
            ref Guid classGuid, IntPtr enumerator, IntPtr hwndParent, uint flags);

        [DllImport("setupapi.dll", SetLastError = true, CharSet = CharSet.Auto)]
        private static extern bool SetupDiEnumDeviceInterfaces(
            IntPtr deviceInfoSet, IntPtr deviceInfoData, ref Guid interfaceClassGuid,
            uint memberIndex, ref SP_DEVICE_INTERFACE_DATA deviceInterfaceData);

        [DllImport("setupapi.dll", SetLastError = true, CharSet = CharSet.Auto)]
        private static extern bool SetupDiGetDeviceInterfaceDetail(
            IntPtr deviceInfoSet, ref SP_DEVICE_INTERFACE_DATA deviceInterfaceData,
            IntPtr deviceInterfaceDetailData, uint deviceInterfaceDetailDataSize,
            out uint requiredSize, IntPtr deviceInfoData);

        [DllImport("setupapi.dll", SetLastError = true, CharSet = CharSet.Auto)]
        private static extern bool SetupDiDestroyDeviceInfoList(IntPtr deviceInfoSet);

        [DllImport("kernel32.dll", SetLastError = true, CharSet = CharSet.Auto)]
        private static extern SafeFileHandle CreateFile(
            string lpFileName, uint dwDesiredAccess, uint dwShareMode,
            IntPtr lpSecurityAttributes, uint dwCreationDisposition,
            uint dwFlagsAndAttributes, IntPtr hTemplateFile);

        [DllImport("kernel32.dll", SetLastError = true)]
        private static extern bool WriteFile(
            SafeFileHandle hFile, IntPtr lpBuffer, uint nNumberOfBytesToWrite,
            out uint lpNumberOfBytesWritten, IntPtr lpOverlapped);

        [DllImport("kernel32.dll", SetLastError = true)]
        private static extern bool ReadFile(
            SafeFileHandle hFile, IntPtr lpBuffer, uint nNumberOfBytesToRead,
            out uint lpNumberOfBytesRead, IntPtr lpOverlapped);

        [DllImport("kernel32.dll", SetLastError = true)]
        private static extern bool GetOverlappedResult(
            SafeFileHandle hFile, IntPtr lpOverlapped,
            out uint lpNumberOfBytesTransferred, bool bWait);

        [DllImport("kernel32.dll", SetLastError = true)]
        private static extern bool CancelIoEx(SafeFileHandle hFile, IntPtr lpOverlapped);

        [DllImport("kernel32.dll", SetLastError = true)]
        private static extern uint WaitForSingleObject(IntPtr hHandle, uint dwMilliseconds);

        public static string ReadClipboardTextSafe()
        {
            for (int i = 0; i < 6; i++)
            {
                try
                {
                    if (Clipboard.ContainsText())
                    {
                        return Clipboard.GetText();
                    }
                    return "";
                }
                catch
                {
                    Thread.Sleep(30);
                }
            }
            return "";
        }

        public static ushort Crc16Ccitt(byte[] data)
        {
            ushort crc = 0xFFFF;
            for (int i = 0; i < data.Length; i++)
            {
                crc ^= (ushort)(data[i] << 8);
                for (int b = 0; b < 8; b++)
                {
                    if ((crc & 0x8000) != 0)
                        crc = (ushort)((crc << 1) ^ 0x1021);
                    else
                        crc = (ushort)(crc << 1);
                }
            }
            return crc;
        }

        private static byte NextMsgId()
        {
            int next = Interlocked.Increment(ref _msgSeq);
            byte id = (byte)(next & 0xFF);
            if (id == 0) id = 1;
            return id;
        }

        private static SafeFileHandle OpenDevice(ushort vid, ushort pid, out int outReportLen, out int inReportLen)
        {
            outReportLen = 65;
            inReportLen = 65;

            Guid hidGuid;
            HidD_GetHidGuid(out hidGuid);
            IntPtr devInfo = SetupDiGetClassDevs(ref hidGuid, IntPtr.Zero, IntPtr.Zero, DIGCF_PRESENT | DIGCF_DEVICEINTERFACE);
            if (devInfo == IntPtr.Zero || devInfo == new IntPtr(-1))
            {
                return null;
            }

            try
            {
                uint index = 0;
                while (true)
                {
                    SP_DEVICE_INTERFACE_DATA ifData = new SP_DEVICE_INTERFACE_DATA();
                    ifData.cbSize = Marshal.SizeOf(typeof(SP_DEVICE_INTERFACE_DATA));
                    if (!SetupDiEnumDeviceInterfaces(devInfo, IntPtr.Zero, ref hidGuid, index, ref ifData))
                    {
                        break;
                    }
                    index++;

                    uint reqSize;
                    SetupDiGetDeviceInterfaceDetail(devInfo, ref ifData, IntPtr.Zero, 0, out reqSize, IntPtr.Zero);
                    if (reqSize == 0) continue;

                    IntPtr detailBuf = Marshal.AllocHGlobal((int)reqSize);
                    try
                    {
                        int cbSize = (IntPtr.Size == 8) ? 8 : (4 + Marshal.SystemDefaultCharSize);
                        Marshal.WriteInt32(detailBuf, cbSize);
                        uint dummy;
                        if (!SetupDiGetDeviceInterfaceDetail(devInfo, ref ifData, detailBuf, reqSize, out dummy, IntPtr.Zero))
                        {
                            continue;
                        }
                        string path = Marshal.PtrToStringAuto(IntPtr.Add(detailBuf, 4));
                        if (string.IsNullOrEmpty(path)) continue;
                        string vidPidFilter = string.Format("vid_{0:x4}&pid_{1:x4}", vid, pid);
                        if (path.IndexOf(vidPidFilter, StringComparison.OrdinalIgnoreCase) < 0) continue;

                        SafeFileHandle handle = CreateFile(
                            path, GENERIC_READ | GENERIC_WRITE, FILE_SHARE_READ | FILE_SHARE_WRITE,
                            IntPtr.Zero, OPEN_EXISTING, FILE_FLAG_OVERLAPPED, IntPtr.Zero);
                        if (handle.IsInvalid)
                        {
                            handle.Dispose();
                            continue;
                        }

                        HIDD_ATTRIBUTES attrs = new HIDD_ATTRIBUTES();
                        attrs.Size = Marshal.SizeOf(typeof(HIDD_ATTRIBUTES));
                        bool matched = false;
                        if (HidD_GetAttributes(handle, ref attrs) && attrs.VendorID == vid && attrs.ProductID == pid)
                        {
                            IntPtr preparsed;
                            if (HidD_GetPreparsedData(handle, out preparsed))
                            {
                                try
                                {
                                    HIDP_CAPS caps;
                                    if (HidP_GetCaps(preparsed, out caps) >= 0 &&
                                        caps.UsagePage == RAW_USAGE_PAGE &&
                                        caps.OutputReportByteLength >= FRAME_SIZE + 1 &&
                                        caps.InputReportByteLength >= FRAME_SIZE + 1)
                                    {
                                        outReportLen = caps.OutputReportByteLength;
                                        inReportLen = caps.InputReportByteLength;
                                        matched = true;
                                    }
                                }
                                finally
                                {
                                    HidD_FreePreparsedData(preparsed);
                                }
                            }
                        }

                        if (matched)
                        {
                            return handle;
                        }
                        handle.Dispose();
                    }
                    finally
                    {
                        Marshal.FreeHGlobal(detailBuf);
                    }
                }
            }
            finally
            {
                SetupDiDestroyDeviceInfoList(devInfo);
            }
            return null;
        }

        private static IntPtr AllocOverlapped(IntPtr eventHandle)
        {
            int size = Marshal.SizeOf(typeof(NativeOverlapped));
            IntPtr ptr = Marshal.AllocHGlobal(size);
            for (int i = 0; i < size; i++)
            {
                Marshal.WriteByte(ptr, i, 0);
            }
            NativeOverlapped ov = new NativeOverlapped();
            ov.EventHandle = eventHandle;
            Marshal.StructureToPtr(ov, ptr, false);
            return ptr;
        }

        private static bool WriteFrame(SafeFileHandle handle, int outReportLen, byte[] frame64, int timeoutMs)
        {
            byte[] buf = new byte[outReportLen];
            buf[0] = 0x00;
            Buffer.BlockCopy(frame64, 0, buf, 1, Math.Min(FRAME_SIZE, outReportLen - 1));

            GCHandle pin = GCHandle.Alloc(buf, GCHandleType.Pinned);
            IntPtr ovPtr = IntPtr.Zero;
            try
            {
                using (ManualResetEvent evt = new ManualResetEvent(false))
                {
                    IntPtr evtHandle = evt.SafeWaitHandle.DangerousGetHandle();
                    ovPtr = AllocOverlapped(evtHandle);
                    uint written;
                    bool ok = WriteFile(handle, pin.AddrOfPinnedObject(), (uint)buf.Length, out written, ovPtr);
                    if (!ok)
                    {
                        int err = Marshal.GetLastWin32Error();
                        if (err != ERROR_IO_PENDING) return false;
                        uint wait = WaitForSingleObject(evtHandle, (uint)timeoutMs);
                        if (wait != WAIT_OBJECT_0)
                        {
                            CancelIoEx(handle, ovPtr);
                            uint ignored;
                            GetOverlappedResult(handle, ovPtr, out ignored, true);
                            return false;
                        }
                        if (!GetOverlappedResult(handle, ovPtr, out written, false)) return false;
                    }
                    return written > 0;
                }
            }
            finally
            {
                if (ovPtr != IntPtr.Zero) Marshal.FreeHGlobal(ovPtr);
                if (pin.IsAllocated) pin.Free();
            }
        }

        private static byte[] ReadResponse(SafeFileHandle handle, int inReportLen, int timeoutMs, byte expectedMsgId)
        {
            Stopwatch sw = Stopwatch.StartNew();
            byte[] buf = new byte[inReportLen];
            GCHandle pin = GCHandle.Alloc(buf, GCHandleType.Pinned);
            try
            {
                while (sw.ElapsedMilliseconds < timeoutMs)
                {
                    int remain = timeoutMs - (int)sw.ElapsedMilliseconds;
                    if (remain <= 0) break;

                    Array.Clear(buf, 0, buf.Length);
                    IntPtr ovPtr = IntPtr.Zero;
                    try
                    {
                        using (ManualResetEvent evt = new ManualResetEvent(false))
                        {
                            IntPtr evtHandle = evt.SafeWaitHandle.DangerousGetHandle();
                            ovPtr = AllocOverlapped(evtHandle);
                            uint read;
                            bool ok = ReadFile(handle, pin.AddrOfPinnedObject(), (uint)buf.Length, out read, ovPtr);
                            if (!ok)
                            {
                                int err = Marshal.GetLastWin32Error();
                                if (err != ERROR_IO_PENDING) return null;
                                uint wait = WaitForSingleObject(evtHandle, (uint)remain);
                                if (wait != WAIT_OBJECT_0)
                                {
                                    CancelIoEx(handle, ovPtr);
                                    uint ignored;
                                    GetOverlappedResult(handle, ovPtr, out ignored, true);
                                    return null;
                                }
                                if (!GetOverlappedResult(handle, ovPtr, out read, false)) return null;
                            }
                            if (read >= FRAME_SIZE + 1 && buf[1] == MAGIC_RSP)
                            {
                                byte[] frame = new byte[FRAME_SIZE];
                                Buffer.BlockCopy(buf, 1, frame, 0, FRAME_SIZE);
                                if (expectedMsgId == 0 || frame[2] == expectedMsgId)
                                {
                                    return frame;
                                }
                            }
                        }
                    }
                    finally
                    {
                        if (ovPtr != IntPtr.Zero) Marshal.FreeHGlobal(ovPtr);
                    }
                }
            }
            finally
            {
                if (pin.IsAllocated) pin.Free();
            }
            return null;
        }

        private static string ExtractAsciiInfo(byte[] rsp)
        {
            int end = 6;
            while (end < FRAME_SIZE && rsp[end] != 0) end++;
            if (end <= 6) return "";
            return Encoding.ASCII.GetString(rsp, 6, end - 6);
        }

        private static string DescribeError(byte status, string info)
        {
            switch (status)
            {
                case RSP_ACK_OK: return "设备就绪";
                case RSP_OK_SENT: return "已发送到手机";
                case RSP_ERR_NO_PHONE:
                    if (info == "NO_0x1237_SUB" || info == "OLD_APP")
                        return "手机已连蓝牙，但未安装双向版 CareKey Lite App";
                    return "手机蓝牙未连接 ESP32-S3-Zero";
                case RSP_ERR_TOO_LARGE: return "文本超过 32 KB 上限";
                case RSP_ERR_CRC: return "USB 校验失败（CRC 不匹配），请重试";
                case RSP_ERR_SEQ: return "USB 分包序号异常，请重试";
                case RSP_ERR_BUSY: return "上一条仍在推送给手机，请稍候";
                case RSP_ERR_BLE_FAIL: return "蓝牙推送给手机失败（可能中途断开）";
                default: return string.Format("设备错误 0x{0:X2} ({1})", status, info);
            }
        }

        public static SendResult Ping(ushort vid, ushort pid)
        {
            Stopwatch sw = Stopwatch.StartNew();
            int outLen, inLen;
            using (SafeFileHandle handle = OpenDevice(vid, pid, out outLen, out inLen))
            {
                if (handle == null)
                {
                    return new SendResult
                    {
                        Success = false,
                        ElapsedMs = sw.ElapsedMilliseconds,
                        Message = string.Format("未检测到双向固件 ESP32-S3-Zero (VID=0x{0:X4}, PID=0x{1:X4})，请确认已插入板子并刷入 bidirectional_hid 固件。", vid, pid)
                    };
                }

                byte msgId = NextMsgId();
                byte[] ping = new byte[FRAME_SIZE];
                ping[0] = MAGIC_REQ;
                ping[1] = CMD_PING;
                ping[2] = msgId;

                if (!WriteFrame(handle, outLen, ping, 1500))
                {
                    return new SendResult { Success = false, ElapsedMs = sw.ElapsedMilliseconds, Message = "向 USB Raw HID 写入 PING 失败" };
                }

                byte[] rsp = ReadResponse(handle, inLen, 2000, msgId);
                if (rsp == null)
                {
                    return new SendResult { Success = false, ElapsedMs = sw.ElapsedMilliseconds, Message = "等待 ESP32-S3-Zero 响应超时" };
                }

                byte flags = rsp[3];
                ushort mtu = (ushort)(rsp[4] | (rsp[5] << 8));
                bool bleConn = (flags & 0x01) != 0;
                bool clipSub = (flags & 0x02) != 0;
                string summary;
                if (bleConn && clipSub)
                    summary = string.Format("USB 与手机双向通道全部就绪（BLE MTU={0}）", mtu);
                else if (bleConn)
                    summary = "USB 正常、手机已连蓝牙，但手机端未订阅 0x1237（请安装双向版 CareKey Lite）";
                else
                    summary = "USB Raw HID 正常，但手机尚未连接蓝牙";

                return new SendResult
                {
                    Success = (bleConn && clipSub),
                    StatusCode = rsp[1],
                    Flags = flags,
                    Detail = mtu,
                    ElapsedMs = sw.ElapsedMilliseconds,
                    Message = summary
                };
            }
        }

        public static SendResult SendText(string text, ushort vid, ushort pid)
        {
            SendResult last = null;
            for (int attempt = 0; attempt < 2; attempt++)
            {
                last = SendTextOnce(text, vid, pid);
                if (last.Success) return last;
                bool retryable = (last.StatusCode == RSP_ERR_CRC ||
                                  last.StatusCode == RSP_ERR_SEQ ||
                                  last.StatusCode == RSP_ERR_BUSY);
                if (!retryable || attempt == 1) return last;
                Thread.Sleep(220);
            }
            return last;
        }

        private static SendResult SendTextOnce(string text, ushort vid, ushort pid)
        {
            Stopwatch sw = Stopwatch.StartNew();
            if (string.IsNullOrEmpty(text))
            {
                return new SendResult { Success = false, Message = "未检测到可发送的文字（请先选中文字后按 Ctrl+Alt+C）" };
            }

            byte[] utf8 = Encoding.UTF8.GetBytes(text);
            if (utf8.Length > MAX_BYTES)
            {
                return new SendResult
                {
                    Success = false,
                    ByteCount = utf8.Length,
                    CharCount = text.Length,
                    Message = string.Format("文本过长（{0} 字节），超过 32 KB 上限", utf8.Length)
                };
            }

            int outLen, inLen;
            using (SafeFileHandle handle = OpenDevice(vid, pid, out outLen, out inLen))
            {
                if (handle == null)
                {
                    return new SendResult
                    {
                        Success = false,
                        ElapsedMs = sw.ElapsedMilliseconds,
                        Message = "未找到 ESP32-S3-Zero 双向 HID 设备（请确认已插好板子并刷 bidirectional_hid 固件）"
                    };
                }

                byte msgId = NextMsgId();
                ushort crc = Crc16Ccitt(utf8);

                byte[] frame = new byte[FRAME_SIZE];
                frame[0] = MAGIC_REQ;
                frame[1] = CMD_START;
                frame[2] = msgId;
                frame[3] = 0;
                frame[4] = (byte)(utf8.Length & 0xFF);
                frame[5] = (byte)((utf8.Length >> 8) & 0xFF);

                if (!WriteFrame(handle, outLen, frame, 1500))
                {
                    return new SendResult { Success = false, ElapsedMs = sw.ElapsedMilliseconds, Message = "发送 START 帧失败" };
                }

                byte[] startRsp = ReadResponse(handle, inLen, 2000, msgId);
                if (startRsp == null)
                {
                    return new SendResult { Success = false, ElapsedMs = sw.ElapsedMilliseconds, Message = "设备未响应 START 帧" };
                }
                if (startRsp[1] != RSP_ACK_OK)
                {
                    return new SendResult
                    {
                        Success = false,
                        StatusCode = startRsp[1],
                        Flags = startRsp[3],
                        ElapsedMs = sw.ElapsedMilliseconds,
                        Message = DescribeError(startRsp[1], ExtractAsciiInfo(startRsp))
                    };
                }

                ushort seq = 0;
                int offset = 0;
                while (offset < utf8.Length)
                {
                    int chunk = Math.Min(PAYLOAD_MAX, utf8.Length - offset);
                    Array.Clear(frame, 0, FRAME_SIZE);
                    frame[0] = MAGIC_REQ;
                    frame[1] = CMD_DATA;
                    frame[2] = msgId;
                    frame[3] = (byte)chunk;
                    frame[4] = (byte)(seq & 0xFF);
                    frame[5] = (byte)((seq >> 8) & 0xFF);
                    Buffer.BlockCopy(utf8, offset, frame, HEADER_SIZE, chunk);

                    if (!WriteFrame(handle, outLen, frame, 2000))
                    {
                        return new SendResult { Success = false, ElapsedMs = sw.ElapsedMilliseconds, Message = string.Format("发送数据分片 #{0} 失败", seq) };
                    }
                    offset += chunk;
                    seq++;
                }

                Array.Clear(frame, 0, FRAME_SIZE);
                frame[0] = MAGIC_REQ;
                frame[1] = CMD_END;
                frame[2] = msgId;
                frame[3] = 0;
                frame[4] = (byte)(crc & 0xFF);
                frame[5] = (byte)((crc >> 8) & 0xFF);

                if (!WriteFrame(handle, outLen, frame, 2000))
                {
                    return new SendResult { Success = false, ElapsedMs = sw.ElapsedMilliseconds, Message = "发送 END 帧失败" };
                }

                int finalTimeoutMs = Math.Min(35000, Math.Max(10000, 10000 + utf8.Length));
                byte[] finalRsp = ReadResponse(handle, inLen, finalTimeoutMs, msgId);
                if (finalRsp == null)
                {
                    return new SendResult { Success = false, ElapsedMs = sw.ElapsedMilliseconds, Message = "等待手机接收确认超时" };
                }

                bool ok = (finalRsp[1] == RSP_OK_SENT);
                return new SendResult
                {
                    Success = ok,
                    StatusCode = finalRsp[1],
                    Flags = finalRsp[3],
                    Detail = (ushort)(finalRsp[4] | (finalRsp[5] << 8)),
                    ByteCount = utf8.Length,
                    CharCount = text.Length,
                    ElapsedMs = sw.ElapsedMilliseconds,
                    Message = ok
                        ? string.Format("已发往手机：{0} 字（{1} B，耗时 {2} ms）", text.Length, utf8.Length, sw.ElapsedMilliseconds)
                        : DescribeError(finalRsp[1], ExtractAsciiInfo(finalRsp))
                };
            }
        }
    }

    public sealed class TrayHostForm : Form
    {
        private const int WM_HOTKEY = 0x0312;
        private const uint MOD_ALT = 0x0001;
        private const uint MOD_CONTROL = 0x0002;
        private const uint MOD_NOREPEAT = 0x4000;
        private const int HOTKEY_COPY_AND_SEND = 1;

        private const byte VK_CONTROL = 0x11;
        private const byte VK_MENU = 0x12;
        private const byte VK_LMENU = 0xA4;
        private const byte VK_RMENU = 0xA5;
        private const byte VK_C = 0x43;
        private const uint KEYEVENTF_KEYUP = 0x0002;

        private readonly ushort _vid;
        private readonly ushort _pid;
        private readonly NotifyIcon _tray;
        private int _sendingFlag;

        [DllImport("user32.dll", SetLastError = true)]
        private static extern bool RegisterHotKey(IntPtr hWnd, int id, uint fsModifiers, uint vk);

        [DllImport("user32.dll", SetLastError = true)]
        private static extern bool UnregisterHotKey(IntPtr hWnd, int id);

        [DllImport("user32.dll")]
        private static extern short GetAsyncKeyState(int vKey);

        [DllImport("user32.dll")]
        private static extern uint GetClipboardSequenceNumber();

        [DllImport("user32.dll")]
        private static extern void keybd_event(byte bVk, byte bScan, uint dwFlags, UIntPtr dwExtraInfo);

        [DllImport("user32.dll", SetLastError = true)]
        private static extern bool DestroyIcon(IntPtr hIcon);

        public TrayHostForm(ushort vid, ushort pid)
        {
            _vid = vid;
            _pid = pid;

            this.ShowInTaskbar = false;
            this.WindowState = FormWindowState.Minimized;
            this.FormBorderStyle = FormBorderStyle.FixedToolWindow;
            this.Size = new Size(0, 0);
            this.Opacity = 0;

            ContextMenuStrip menu = new ContextMenuStrip();
            ToolStripMenuItem sendNowItem = new ToolStripMenuItem("发送当前剪贴板到手机");
            sendNowItem.Click += delegate { SendCurrentClipboard("托盘发送"); };

            ToolStripMenuItem pingItem = new ToolStripMenuItem("检测 ESP32 与手机状态");
            pingItem.Click += delegate { TriggerPing(); };

            ToolStripMenuItem exitItem = new ToolStripMenuItem("退出 CareKey 剪贴板助手");
            exitItem.Click += delegate { Close(); };

            menu.Items.Add(sendNowItem);
            menu.Items.Add(pingItem);
            menu.Items.Add(new ToolStripSeparator());
            menu.Items.Add(exitItem);

            _tray = new NotifyIcon();
            _tray.Icon = BuildTrayIcon();
            _tray.Text = "CareKey 剪贴板回传（选中文字按 Ctrl+Alt+C 复制并发送）";
            _tray.ContextMenuStrip = menu;
            _tray.DoubleClick += delegate { TriggerPing(); };
            _tray.Visible = true;
        }

        private static Icon BuildTrayIcon()
        {
            using (Bitmap bmp = new Bitmap(16, 16))
            using (Graphics g = Graphics.FromImage(bmp))
            {
                g.Clear(Color.FromArgb(16, 32, 42));
                using (Pen border = new Pen(Color.FromArgb(53, 215, 196), 1.5f))
                {
                    g.DrawRectangle(border, 1, 2, 13, 11);
                }
                using (Brush key = new SolidBrush(Color.FromArgb(79, 195, 247)))
                {
                    g.FillRectangle(key, 3, 5, 3, 2);
                    g.FillRectangle(key, 7, 5, 3, 2);
                    g.FillRectangle(key, 11, 5, 2, 2);
                    g.FillRectangle(key, 4, 9, 8, 2);
                }
                IntPtr hIcon = bmp.GetHicon();
                try
                {
                    using (Icon raw = Icon.FromHandle(hIcon))
                    {
                        return (Icon)raw.Clone();
                    }
                }
                finally
                {
                    DestroyIcon(hIcon);
                }
            }
        }

        protected override void OnHandleCreated(EventArgs e)
        {
            base.OnHandleCreated(e);
            bool ok = RegisterHotKey(this.Handle, HOTKEY_COPY_AND_SEND, MOD_CONTROL | MOD_ALT | MOD_NOREPEAT, (uint)Keys.C);
            string tip = ok
                ? "选中任意文字后按 Ctrl+Alt+C，自动复制并发送到手机。"
                : "快捷键 Ctrl+Alt+C 可能被其他软件占用，可右键托盘手动发送。";
            ShowBalloon("CareKey 剪贴板助手已启动", tip, ok ? ToolTipIcon.Info : ToolTipIcon.Warning);
        }

        protected override void OnFormClosing(FormClosingEventArgs e)
        {
            UnregisterHotKey(this.Handle, HOTKEY_COPY_AND_SEND);
            _tray.Visible = false;
            _tray.Dispose();
            base.OnFormClosing(e);
        }

        protected override void WndProc(ref Message m)
        {
            if (m.Msg == WM_HOTKEY && m.WParam.ToInt32() == HOTKEY_COPY_AND_SEND)
            {
                TriggerCopyAndSend();
            }
            base.WndProc(ref m);
        }

        private void SafeBeginInvoke(Action action)
        {
            try
            {
                if (!this.IsDisposed && this.IsHandleCreated)
                {
                    this.BeginInvoke(action);
                }
            }
            catch
            {
            }
        }

        private void TriggerCopyAndSend()
        {
            if (Interlocked.CompareExchange(ref _sendingFlag, 1, 0) != 0)
            {
                ShowBalloon("正在发送中", "请等待上一条剪贴板传输完成。", ToolTipIcon.Warning);
                return;
            }

            ThreadPool.QueueUserWorkItem(delegate
            {
                try
                {
                    // 先等待用户短暂松开 Alt（最多 260ms），并显式抬起 Alt/C 避免干扰 Ctrl+C
                    int waited = 0;
                    while (waited < 260 && ((GetAsyncKeyState(VK_MENU) & 0x8000) != 0))
                    {
                        Thread.Sleep(20);
                        waited += 20;
                    }
                    keybd_event(VK_LMENU, 0, KEYEVENTF_KEYUP, UIntPtr.Zero);
                    keybd_event(VK_RMENU, 0, KEYEVENTF_KEYUP, UIntPtr.Zero);
                    keybd_event(VK_MENU, 0, KEYEVENTF_KEYUP, UIntPtr.Zero);
                    keybd_event(VK_C, 0, KEYEVENTF_KEYUP, UIntPtr.Zero);
                    Thread.Sleep(25);

                    uint seqBefore = GetClipboardSequenceNumber();
                    keybd_event(VK_CONTROL, 0, 0, UIntPtr.Zero);
                    keybd_event(VK_C, 0, 0, UIntPtr.Zero);
                    Thread.Sleep(25);
                    keybd_event(VK_C, 0, KEYEVENTF_KEYUP, UIntPtr.Zero);
                    keybd_event(VK_CONTROL, 0, KEYEVENTF_KEYUP, UIntPtr.Zero);

                    // 轮询剪贴板序号，一旦复制完成立即读取（最多等 300ms）
                    int poll = 0;
                    while (poll < 300 && GetClipboardSequenceNumber() == seqBefore)
                    {
                        Thread.Sleep(25);
                        poll += 25;
                    }
                    Thread.Sleep(20);

                    string text = "";
                    if (!this.IsDisposed && this.IsHandleCreated)
                    {
                        this.Invoke(new Action(delegate { text = NativeHid.ReadClipboardTextSafe(); }));
                    }

                    SendResult res = NativeHid.SendText(text, _vid, _pid);
                    SafeBeginInvoke(new Action(delegate
                    {
                        string title = res.Success ? "CareKey 已复制到手机" : "CareKey 发送失败";
                        ShowBalloon(title, res.Message, res.Success ? ToolTipIcon.Info : ToolTipIcon.Error);
                    }));
                }
                catch (Exception ex)
                {
                    SafeBeginInvoke(new Action(delegate
                    {
                        ShowBalloon("CareKey 异常", ex.Message, ToolTipIcon.Error);
                    }));
                }
                finally
                {
                    Interlocked.Exchange(ref _sendingFlag, 0);
                }
            });
        }

        private void SendCurrentClipboard(string source)
        {
            if (Interlocked.CompareExchange(ref _sendingFlag, 1, 0) != 0)
            {
                ShowBalloon("正在发送中", "请等待上一条剪贴板传输完成。", ToolTipIcon.Warning);
                return;
            }
            string text = NativeHid.ReadClipboardTextSafe();
            ThreadPool.QueueUserWorkItem(delegate
            {
                try
                {
                    SendResult res = NativeHid.SendText(text, _vid, _pid);
                    SafeBeginInvoke(new Action(delegate
                    {
                        string title = res.Success ? ("CareKey 发送成功 (" + source + ")") : "CareKey 发送失败";
                        ShowBalloon(title, res.Message, res.Success ? ToolTipIcon.Info : ToolTipIcon.Error);
                    }));
                }
                catch (Exception ex)
                {
                    SafeBeginInvoke(new Action(delegate
                    {
                        ShowBalloon("CareKey 异常", ex.Message, ToolTipIcon.Error);
                    }));
                }
                finally
                {
                    Interlocked.Exchange(ref _sendingFlag, 0);
                }
            });
        }

        private void TriggerPing()
        {
            if (Interlocked.CompareExchange(ref _sendingFlag, 1, 0) != 0)
            {
                ShowBalloon("正在忙碌", "请等待当前发送或检测完成。", ToolTipIcon.Warning);
                return;
            }
            ThreadPool.QueueUserWorkItem(delegate
            {
                try
                {
                    SendResult res = NativeHid.Ping(_vid, _pid);
                    SafeBeginInvoke(new Action(delegate
                    {
                        ShowBalloon("CareKey 设备检测", res.Message, res.Success ? ToolTipIcon.Info : ToolTipIcon.Warning);
                    }));
                }
                catch (Exception ex)
                {
                    SafeBeginInvoke(new Action(delegate
                    {
                        ShowBalloon("CareKey 检测异常", ex.Message, ToolTipIcon.Error);
                    }));
                }
                finally
                {
                    Interlocked.Exchange(ref _sendingFlag, 0);
                }
            });
        }

        private void ShowBalloon(string title, string text, ToolTipIcon icon)
        {
            _tray.BalloonTipTitle = title;
            _tray.BalloonTipText = string.IsNullOrEmpty(text) ? " " : text;
            _tray.BalloonTipIcon = icon;
            _tray.ShowBalloonTip(2500);
        }
    }
}
'@

try {
    Add-Type -TypeDefinition $csharpSource -ReferencedAssemblies @("System.Windows.Forms", "System.Drawing")
} catch {
    $errMsg = "CareKey 助手初始化失败：" + $_.Exception.Message
    Write-Host "[ERROR] $errMsg" -ForegroundColor Red
    if ($modeArg -eq "--tray") {
        try {
            Add-Type -AssemblyName System.Windows.Forms -ErrorAction SilentlyContinue
            [System.Windows.Forms.MessageBox]::Show($errMsg, "CareKey 剪贴板助手", [System.Windows.Forms.MessageBoxButtons]::OK, [System.Windows.Forms.MessageBoxIcon]::Error) | Out-Null
        } catch {}
    }
    exit 2
}

if ($modeArg -eq "--self-test") {
    $crc = [CareKeyClipboard.NativeHid]::Crc16Ccitt([System.Text.Encoding]::ASCII.GetBytes("123456789"))
    if ($crc -ne 0x29B1) {
        throw ("CRC16 mismatch: got 0x{0:X4}, expected 0x29B1" -f $crc)
    }
    Write-Host ("[SELF-TEST OK] Windows single-file .bat compiled & CRC16(123456789)=0x{0:X4}" -f $crc) -ForegroundColor Green
    exit 0
}

if ($modeArg -eq "--ping") {
    $res = [CareKeyClipboard.NativeHid]::Ping([CareKeyClipboard.NativeHid]::DEFAULT_VID, [CareKeyClipboard.NativeHid]::DEFAULT_PID)
    if ($res.Success) {
        Write-Host "[OK] $($res.Message)" -ForegroundColor Green
        exit 0
    } else {
        Write-Host "[WARN] $($res.Message)" -ForegroundColor Yellow
        exit 1
    }
}

if ($modeArg -eq "--once") {
    $text = [CareKeyClipboard.NativeHid]::ReadClipboardTextSafe()
    $res = [CareKeyClipboard.NativeHid]::SendText($text, [CareKeyClipboard.NativeHid]::DEFAULT_VID, [CareKeyClipboard.NativeHid]::DEFAULT_PID)
    if ($res.Success) {
        Write-Host "[OK] $($res.Message)" -ForegroundColor Green
        exit 0
    } else {
        Write-Host "[FAIL] $($res.Message)" -ForegroundColor Red
        exit 1
    }
}

$createdNew = $false
$mutex = New-Object System.Threading.Mutex($true, "Local\CareKeyClipboardTrayMutex", [ref]$createdNew)
if (-not $createdNew) {
    exit 0
}

try {
    [System.Windows.Forms.Application]::EnableVisualStyles()
    $form = New-Object CareKeyClipboard.TrayHostForm([CareKeyClipboard.NativeHid]::DEFAULT_VID, [CareKeyClipboard.NativeHid]::DEFAULT_PID)
    [System.Windows.Forms.Application]::Run($form)
} finally {
    $mutex.ReleaseMutex()
    $mutex.Dispose()
}
