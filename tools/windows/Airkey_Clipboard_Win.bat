@echo off
chcp 65001 >nul
setlocal
set "AIRKEY_SELF=%~f0"
set "AIRKEY_ARG1=%~1"
if /i "%AIRKEY_ARG1%"=="--once" goto :run_fg
if /i "%AIRKEY_ARG1%"=="--ping" goto :run_fg
if /i "%AIRKEY_ARG1%"=="--self-test" goto :run_fg

:: 默认双击静默启动托盘（仅注册 Ctrl+Alt+C 一键复制并发送到手机）
start "" powershell.exe -STA -NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -Command "$m = '###__AIRKEY_' + 'PS1_START__###'; $parts = (Get-Content -LiteralPath $env:AIRKEY_SELF -Raw -Encoding UTF8) -split $m, 2; Invoke-Expression $parts[1]"
exit /b 0

:run_fg
powershell.exe -STA -NoProfile -ExecutionPolicy Bypass -Command "$m = '###__AIRKEY_' + 'PS1_START__###'; $parts = (Get-Content -LiteralPath $env:AIRKEY_SELF -Raw -Encoding UTF8) -split $m, 2; Invoke-Expression $parts[1]"
exit /b %ERRORLEVEL%

###__AIRKEY_PS1_START__###
Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$modeArg = $env:AIRKEY_ARG1
if ([string]::IsNullOrEmpty($modeArg)) { $modeArg = "--tray" }

if ($ExecutionContext.SessionState.LanguageMode -ne "FullLanguage") {
    $msg = "当前 PowerShell 处于 $($ExecutionContext.SessionState.LanguageMode) 受限模式，无法调用系统 hid.dll。请改用 tools/web/clipboard-debug.html（Chrome/Edge WebHID）或联系管理员放行。"
    Write-Host "[ERROR] $msg" -ForegroundColor Red
    if ($modeArg -eq "--tray") {
        try {
            Add-Type -AssemblyName System.Windows.Forms -ErrorAction SilentlyContinue
            [System.Windows.Forms.MessageBox]::Show($msg, "Airkey 剪贴板助手", [System.Windows.Forms.MessageBoxButtons]::OK, [System.Windows.Forms.MessageBoxIcon]::Error) | Out-Null
        } catch {}
    }
    exit 2
}

$csharpSource = @'
using System;
using System.Diagnostics;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Runtime.InteropServices;
using System.Text;
using System.Threading;
using System.Windows.Forms;
using Microsoft.Win32.SafeHandles;

namespace AirkeyClipboard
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
        public const byte MAGIC_PUSH = 0xCC;

        public const byte CMD_START = 0x01;
        public const byte CMD_DATA = 0x02;
        public const byte CMD_END = 0x03;
        public const byte CMD_CANCEL = 0x04;
        public const byte CMD_PING = 0x10;
        public const byte CMD_HELPER_HELLO = 0x20;
        public const byte CMD_PASTE_ACK = 0x21;

        public const byte PUSH_START = 0x01;
        public const byte PUSH_DATA = 0x02;
        public const byte PUSH_END = 0x03;
        public const byte PUSH_CANCEL = 0x04;

        public const byte PASTE_ACK_OK = 0x00;
        public const byte PASTE_ACK_ERR_CRC = 0x01;
        public const byte PASTE_ACK_ERR_SEQ = 0x02;
        public const byte PASTE_ACK_ERR_CLIP = 0x03;

        public const byte OS_CODE_WIN = 1;
        public const ushort HELPER_LEASE_SEC = 12;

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
        private static readonly object _hidOutLock = new object();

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

        [DllImport("hid.dll", SetLastError = true)]
        private static extern bool HidD_SetNumInputBuffers(SafeFileHandle hidDeviceObject, uint numberBuffers);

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

        public static bool WriteClipboardTextSafe(string text)
        {
            if (string.IsNullOrEmpty(text))
            {
                for (int i = 0; i < 8; i++)
                {
                    try { Clipboard.Clear(); return true; }
                    catch { Thread.Sleep(35); }
                }
                return false;
            }
            try
            {
                // 附带 Windows 剪贴板隐私标记，避免秒贴病历污染 Win+V 历史与云剪贴板同步
                DataObject data = new DataObject();
                data.SetText(text, TextDataFormat.UnicodeText);
                data.SetData("ExcludeClipboardContentFromMonitorProcessing", new System.IO.MemoryStream(new byte[] { 1 }));
                data.SetData("CanIncludeInClipboardHistory", new System.IO.MemoryStream(new byte[] { 0, 0, 0, 0 }));
                data.SetData("CanUploadToCloudClipboard", new System.IO.MemoryStream(new byte[] { 0, 0, 0, 0 }));
                Clipboard.SetDataObject(data, true, 12, 40);
                return true;
            }
            catch
            {
                try
                {
                    Clipboard.SetDataObject(text, true, 12, 40);
                    return true;
                }
                catch
                {
                    return false;
                }
            }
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

        public static SafeFileHandle OpenDevice(ushort vid, ushort pid, out int outReportLen, out int inReportLen)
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
                            // 扩大 Windows hidclass 内核输入队列（默认仅 32 帧），防止 1000Hz 突发 0xCC 长文瞬发溢出丢帧
                            if (!HidD_SetNumInputBuffers(handle, 512))
                            {
                                HidD_SetNumInputBuffers(handle, 256);
                            }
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
            ResetOverlapped(ptr, eventHandle);
            return ptr;
        }

        private static void ResetOverlapped(IntPtr ptr, IntPtr eventHandle)
        {
            int size = Marshal.SizeOf(typeof(NativeOverlapped));
            for (int i = 0; i < size; i++)
            {
                Marshal.WriteByte(ptr, i, 0);
            }
            NativeOverlapped ov = new NativeOverlapped();
            ov.EventHandle = eventHandle;
            Marshal.StructureToPtr(ov, ptr, false);
        }

        private static bool WriteFrame(SafeFileHandle handle, int outReportLen, byte[] frame64, int timeoutMs)
        {
            lock (_hidOutLock)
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
        }

        public sealed class ReusableHidReader : IDisposable
        {
            private readonly SafeFileHandle _handle;
            private readonly byte[] _buf;
            private GCHandle _pin;
            private readonly ManualResetEvent _evt;
            private IntPtr _ovPtr;
            private bool _disposed;

            public ReusableHidReader(SafeFileHandle handle, int inReportLen)
            {
                _handle = handle;
                _buf = new byte[inReportLen];
                _pin = GCHandle.Alloc(_buf, GCHandleType.Pinned);
                _evt = new ManualResetEvent(false);
                _ovPtr = AllocOverlapped(_evt.SafeWaitHandle.DangerousGetHandle());
            }

            public int Read(int timeoutMs, out byte[] frame64)
            {
                frame64 = null;
                if (_disposed || _ovPtr == IntPtr.Zero) return -1;
                _evt.Reset();
                IntPtr evtHandle = _evt.SafeWaitHandle.DangerousGetHandle();
                ResetOverlapped(_ovPtr, evtHandle);
                uint read = 0;
                bool ok = ReadFile(_handle, _pin.AddrOfPinnedObject(), (uint)_buf.Length, out read, _ovPtr);
                if (!ok)
                {
                    int err = Marshal.GetLastWin32Error();
                    if (err != ERROR_IO_PENDING) return -1;
                    uint wait = WaitForSingleObject(evtHandle, (uint)timeoutMs);
                    if (wait != WAIT_OBJECT_0)
                    {
                        CancelIoEx(_handle, _ovPtr);
                        uint lateRead = 0;
                        bool completed = GetOverlappedResult(_handle, _ovPtr, out lateRead, true);
                        if (!completed || lateRead < FRAME_SIZE + 1)
                        {
                            return 0;
                        }
                        read = lateRead;
                    }
                    else if (!GetOverlappedResult(_handle, _ovPtr, out read, false))
                    {
                        return -1;
                    }
                }
                if (read >= FRAME_SIZE + 1)
                {
                    frame64 = new byte[FRAME_SIZE];
                    Buffer.BlockCopy(_buf, 1, frame64, 0, FRAME_SIZE);
                    return 1;
                }
                return 0;
            }

            public void Dispose()
            {
                if (_disposed) return;
                _disposed = true;
                if (_ovPtr != IntPtr.Zero)
                {
                    Marshal.FreeHGlobal(_ovPtr);
                    _ovPtr = IntPtr.Zero;
                }
                _evt.Dispose();
                if (_pin.IsAllocated) _pin.Free();
            }
        }

        public static bool SendHelperHello(SafeFileHandle handle, int outReportLen, ushort leaseSec)
        {
            byte[] frame = new byte[FRAME_SIZE];
            frame[0] = MAGIC_REQ;
            frame[1] = CMD_HELPER_HELLO;
            frame[2] = NextMsgId();
            frame[3] = OS_CODE_WIN;
            frame[4] = (byte)(leaseSec & 0xFF);
            frame[5] = (byte)((leaseSec >> 8) & 0xFF);
            return WriteFrame(handle, outReportLen, frame, 600);
        }

        public static bool SendPasteAck(SafeFileHandle handle, int outReportLen, byte msgId, byte status, ushort byteLen)
        {
            byte[] frame = new byte[FRAME_SIZE];
            frame[0] = MAGIC_REQ;
            frame[1] = CMD_PASTE_ACK;
            frame[2] = msgId;
            frame[3] = status;
            frame[4] = (byte)(byteLen & 0xFF);
            frame[5] = (byte)((byteLen >> 8) & 0xFF);
            return WriteFrame(handle, outReportLen, frame, 600);
        }

        public static int ReadRawFrame(SafeFileHandle handle, int inReportLen, int timeoutMs, out byte[] frame64)
        {
            frame64 = null;
            byte[] buf = new byte[inReportLen];
            GCHandle pin = GCHandle.Alloc(buf, GCHandleType.Pinned);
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
                        if (err != ERROR_IO_PENDING) return -1;
                        uint wait = WaitForSingleObject(evtHandle, (uint)timeoutMs);
                        if (wait != WAIT_OBJECT_0)
                        {
                            CancelIoEx(handle, ovPtr);
                            uint lateRead = 0;
                            bool completed = GetOverlappedResult(handle, ovPtr, out lateRead, true);
                            if (!completed || lateRead < FRAME_SIZE + 1) return 0;
                            read = lateRead;
                        }
                        else if (!GetOverlappedResult(handle, ovPtr, out read, false)) return -1;
                    }
                    if (read >= FRAME_SIZE + 1)
                    {
                        frame64 = new byte[FRAME_SIZE];
                        Buffer.BlockCopy(buf, 1, frame64, 0, FRAME_SIZE);
                        return 1;
                    }
                    return 0;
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
                                    uint lateRead = 0;
                                    bool completed = GetOverlappedResult(handle, ovPtr, out lateRead, true);
                                    if (!completed || lateRead < FRAME_SIZE + 1) return null;
                                    read = lateRead;
                                }
                                else if (!GetOverlappedResult(handle, ovPtr, out read, false)) return null;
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
                        return "手机已连蓝牙，但未安装双向版 Airkey App";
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
                bool pasteOn = (flags & 0x08) != 0;
                string pasteTag = pasteOn ? " · 瞬发粘贴在线" : "";
                string summary;
                if (bleConn && clipSub)
                    summary = string.Format("USB 与手机双向通道全部就绪（BLE MTU={0}{1}）", mtu, pasteTag);
                else if (bleConn)
                    summary = "USB 正常、手机已连蓝牙，但手机端未订阅 0x1237（请安装双向版 Airkey" + pasteTag + "）";
                else
                    summary = "USB Raw HID 正常，但手机尚未连接蓝牙" + pasteTag;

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
            return SendText(text, vid, pid, false);
        }

        public static SendResult SendText(string text, ushort vid, ushort pid, bool keepPasteLease)
        {
            SendResult last = null;
            for (int attempt = 0; attempt < 2; attempt++)
            {
                last = SendTextOnce(text, vid, pid, keepPasteLease);
                if (last.Success) return last;
                bool retryable = (last.StatusCode == RSP_ERR_CRC ||
                                  last.StatusCode == RSP_ERR_SEQ ||
                                  last.StatusCode == RSP_ERR_BUSY);
                if (!retryable || attempt == 1) return last;
                Thread.Sleep(220);
            }
            return last;
        }

        private static SendResult SendTextOnce(string text, ushort vid, ushort pid, bool keepPasteLease)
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

                // 若大文本回传可能耗时超过 12s，提前将瞬发租约延至 45s 防中途瞬发掉线
                if (keepPasteLease && utf8.Length > 2048)
                {
                    SendHelperHello(handle, outLen, 45);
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

    public sealed class PastePushResult
    {
        public bool IsComplete { get; set; }
        public bool IsError { get; set; }
        public byte MsgId { get; set; }
        public byte ErrorStatus { get; set; }
        public byte[] Utf8Bytes { get; set; }
    }

    public sealed class PastePushAssembler
    {
        private bool _active;
        private byte _msgId;
        private int _expectedLen;
        private int _expectedSeq;
        private byte[] _buf;
        private int _receivedLen;

        public void Reset()
        {
            _active = false;
            _msgId = 0;
            _expectedLen = 0;
            _expectedSeq = 0;
            _buf = null;
            _receivedLen = 0;
        }

        public PastePushResult Feed(byte[] frame)
        {
            if (frame == null || frame.Length < NativeHid.FRAME_SIZE || frame[0] != NativeHid.MAGIC_PUSH)
            {
                return null;
            }
            byte cmd = frame[1];
            byte msgId = frame[2];
            byte meta = frame[3];
            ushort arg16 = (ushort)(frame[4] | (frame[5] << 8));

            if (cmd == NativeHid.PUSH_START)
            {
                if (arg16 == 0 || arg16 > NativeHid.MAX_BYTES)
                {
                    Reset();
                    return new PastePushResult { IsError = true, MsgId = msgId, ErrorStatus = NativeHid.PASTE_ACK_ERR_SEQ };
                }
                _active = true;
                _msgId = msgId;
                _expectedLen = arg16;
                _expectedSeq = 0;
                _buf = new byte[arg16];
                _receivedLen = 0;
                return null;
            }

            if (cmd == NativeHid.PUSH_CANCEL)
            {
                if (_active && msgId == _msgId) Reset();
                return null;
            }

            if (cmd == NativeHid.PUSH_DATA)
            {
                if (!_active || msgId != _msgId) return null;
                if (arg16 != _expectedSeq || meta > NativeHid.PAYLOAD_MAX || _receivedLen + meta > _expectedLen)
                {
                    Reset();
                    return new PastePushResult { IsError = true, MsgId = msgId, ErrorStatus = NativeHid.PASTE_ACK_ERR_SEQ };
                }
                if (meta > 0)
                {
                    Buffer.BlockCopy(frame, NativeHid.HEADER_SIZE, _buf, _receivedLen, meta);
                    _receivedLen += meta;
                }
                _expectedSeq++;
                return null;
            }

            if (cmd == NativeHid.PUSH_END)
            {
                if (!_active || msgId != _msgId) return null;
                byte[] raw = _buf;
                int gotLen = _receivedLen;
                int wantLen = _expectedLen;
                Reset();
                if (raw == null || gotLen != wantLen)
                {
                    return new PastePushResult { IsError = true, MsgId = msgId, ErrorStatus = NativeHid.PASTE_ACK_ERR_SEQ };
                }
                ushort crc = NativeHid.Crc16Ccitt(raw);
                if (crc != arg16)
                {
                    return new PastePushResult { IsError = true, MsgId = msgId, ErrorStatus = NativeHid.PASTE_ACK_ERR_CRC };
                }
                return new PastePushResult { IsComplete = true, MsgId = msgId, Utf8Bytes = raw };
            }

            return null;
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
        private readonly ToolStripMenuItem _pasteToggleItem;
        private int _sendingFlag;
        private volatile bool _stopListener;
        private volatile bool _pasteEnabled = true;
        private Thread _pasteThread;

        [DllImport("user32.dll", SetLastError = true)]
        private static extern bool RegisterHotKey(IntPtr hWnd, int id, uint fsModifiers, uint vk);

        [DllImport("user32.dll", SetLastError = true)]
        private static extern bool UnregisterHotKey(IntPtr hWnd, int id);

        [DllImport("user32.dll")]
        private static extern short GetAsyncKeyState(int vKey);

        [DllImport("user32.dll")]
        private static extern uint GetClipboardSequenceNumber();

        [StructLayout(LayoutKind.Sequential)]
        private struct INPUT
        {
            public uint type;
            public INPUTUNION U;
        }
        [StructLayout(LayoutKind.Explicit)]
        private struct INPUTUNION
        {
            [FieldOffset(0)] public MOUSEINPUT mi;
            [FieldOffset(0)] public KEYBDINPUT ki;
            [FieldOffset(0)] public HARDWAREINPUT hi;
        }
        [StructLayout(LayoutKind.Sequential)]
        private struct MOUSEINPUT { public int dx, dy; public uint mouseData, dwFlags, time; public UIntPtr dwExtraInfo; }
        [StructLayout(LayoutKind.Sequential)]
        private struct KEYBDINPUT { public ushort wVk, wScan; public uint dwFlags, time; public UIntPtr dwExtraInfo; }
        [StructLayout(LayoutKind.Sequential)]
        private struct HARDWAREINPUT { public uint uMsg; public ushort wParamL, wParamH; }

        [DllImport("user32.dll", SetLastError = true)]
        private static extern uint SendInput(uint nInputs, INPUT[] pInputs, int cbSize);

        [DllImport("user32.dll")]
        private static extern uint MapVirtualKey(uint uCode, uint uMapType);

        [DllImport("user32.dll", SetLastError = true)]
        private static extern bool DestroyIcon(IntPtr hIcon);

        private static INPUT MakeKeyInput(ushort vk, bool keyUp)
        {
            INPUT inp = new INPUT();
            inp.type = 1;
            inp.U.ki.wVk = vk;
            inp.U.ki.wScan = (ushort)MapVirtualKey(vk, 0);
            inp.U.ki.dwFlags = keyUp ? KEYEVENTF_KEYUP : 0u;
            return inp;
        }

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
            _pasteToggleItem = new ToolStripMenuItem("手机 → 电脑瞬发粘贴（0.2秒整段秒出）");
            _pasteToggleItem.CheckOnClick = true;
            _pasteToggleItem.Checked = true;
            _pasteToggleItem.CheckedChanged += delegate
            {
                _pasteEnabled = _pasteToggleItem.Checked;
                ShowBalloon(
                    _pasteEnabled ? "瞬发粘贴已开启" : "瞬发粘贴已暂停",
                    _pasteEnabled ? "手机发字将瞬间整段粘贴到光标处。" : "已切回纯硬件打字模式。",
                    ToolTipIcon.Info
                );
            };

            ToolStripMenuItem sendNowItem = new ToolStripMenuItem("发送当前剪贴板到手机");
            sendNowItem.Click += delegate { SendCurrentClipboard("托盘发送"); };

            ToolStripMenuItem pingItem = new ToolStripMenuItem("检测 ESP32 与手机状态");
            pingItem.Click += delegate { TriggerPing(); };

            ToolStripMenuItem exitItem = new ToolStripMenuItem("退出 Airkey 助手");
            exitItem.Click += delegate { Close(); };

            menu.Items.Add(_pasteToggleItem);
            menu.Items.Add(new ToolStripSeparator());
            menu.Items.Add(sendNowItem);
            menu.Items.Add(pingItem);
            menu.Items.Add(new ToolStripSeparator());
            menu.Items.Add(exitItem);

            _tray = new NotifyIcon();
            _tray.Icon = BuildTrayIcon();
            _tray.Text = "Airkey 双向助手（手机秒贴 + Ctrl+Alt+C 传剪贴板）";
            _tray.ContextMenuStrip = menu;
            _tray.DoubleClick += delegate { TriggerPing(); };
            _tray.Visible = true;
        }

        private static GraphicsPath CreateRoundedRectPath(float x, float y, float w, float h, float r)
        {
            float d = r * 2f;
            GraphicsPath path = new GraphicsPath();
            path.AddArc(x, y, d, d, 180f, 90f);
            path.AddArc(x + w - d, y, d, d, 270f, 90f);
            path.AddArc(x + w - d, y + h - d, d, d, 0f, 90f);
            path.AddArc(x, y + h - d, d, d, 90f, 90f);
            path.CloseFigure();
            return path;
        }

        private static Icon BuildTrayIcon()
        {
            // 1:1 复刻 Android Airkey 应用图标：青蓝对角渐变圆角底 + 白色三元几何键帽（方键 + 信号圆 + 空格药丸）
            const int size = 32;
            using (Bitmap bmp = new Bitmap(size, size))
            using (Graphics g = Graphics.FromImage(bmp))
            {
                g.SmoothingMode = SmoothingMode.AntiAlias;
                g.PixelOffsetMode = PixelOffsetMode.HighQuality;
                g.Clear(Color.Transparent);

                using (GraphicsPath bgPath = CreateRoundedRectPath(0.5f, 0.5f, size - 1f, size - 1f, 7.2f))
                using (LinearGradientBrush bgBrush = new LinearGradientBrush(
                    new PointF(0f, 0f), new PointF(size, size), Color.FromArgb(0, 210, 180), Color.FromArgb(0, 73, 230)))
                {
                    ColorBlend blend = new ColorBlend();
                    blend.Colors = new Color[]
                    {
                        Color.FromArgb(0, 210, 180),
                        Color.FromArgb(0, 119, 194),
                        Color.FromArgb(0, 73, 230)
                    };
                    blend.Positions = new float[] { 0.0f, 0.52f, 1.0f };
                    bgBrush.InterpolationColors = blend;
                    g.FillPath(bgBrush, bgPath);
                }

                float s = (size / 108f) * 0.86f;
                float ox = (size - 108f * s) * 0.5f;
                float oy = (size - 108f * s) * 0.5f;

                using (SolidBrush white = new SolidBrush(Color.White))
                {
                    using (GraphicsPath sq = CreateRoundedRectPath(ox + 26f * s, oy + 28.5f * s, 25f * s, 25f * s, 7.5f * s))
                    {
                        g.FillPath(white, sq);
                    }
                    g.FillEllipse(white, ox + 57f * s, oy + 28.5f * s, 25f * s, 25f * s);
                    using (GraphicsPath pill = CreateRoundedRectPath(ox + 26f * s, oy + 60.5f * s, 56f * s, 20f * s, 10f * s))
                    {
                        g.FillPath(white, pill);
                    }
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
            _stopListener = false;
            _pasteThread = new Thread(PasteListenerLoop);
            _pasteThread.SetApartmentState(ApartmentState.STA);
            _pasteThread.IsBackground = true;
            _pasteThread.Name = "AirkeyPasteListener";
            _pasteThread.Start();

            string tip = ok
                ? "已开启手机瞬发粘贴；选中文字按 Ctrl+Alt+C 可传剪贴板到手机。"
                : "已开启手机瞬发粘贴（Ctrl+Alt+C 可能被占用，可右键托盘发送）。";
            ShowBalloon("Airkey 双向助手已启动", tip, ok ? ToolTipIcon.Info : ToolTipIcon.Warning);
        }

        protected override void OnFormClosing(FormClosingEventArgs e)
        {
            _stopListener = true;
            UnregisterHotKey(this.Handle, HOTKEY_COPY_AND_SEND);
            // 先等待后台监听线程退出，避免其晚于退租包再补发 Hello(12) 导致 12s 假在线
            if (_pasteThread != null)
            {
                try { _pasteThread.Join(1200); } catch { }
                _pasteThread = null;
            }
            try
            {
                int outLen, inLen;
                using (SafeFileHandle h = NativeHid.OpenDevice(_vid, _pid, out outLen, out inLen))
                {
                    if (h != null) NativeHid.SendHelperHello(h, outLen, 0);
                }
            }
            catch
            {
            }
            _tray.Visible = false;
            Icon ic = _tray.Icon;
            _tray.Icon = null;
            if (ic != null) ic.Dispose();
            ContextMenuStrip cms = _tray.ContextMenuStrip;
            _tray.ContextMenuStrip = null;
            if (cms != null) cms.Dispose();
            _tray.Dispose();
            base.OnFormClosing(e);
        }

        private void PasteListenerLoop()
        {
            PastePushAssembler asm = new PastePushAssembler();
            while (!_stopListener)
            {
                int outLen, inLen;
                SafeFileHandle handle = NativeHid.OpenDevice(_vid, _pid, out outLen, out inLen);
                if (handle == null)
                {
                    for (int i = 0; i < 15 && !_stopListener; i++) Thread.Sleep(100);
                    continue;
                }

                try
                {
                    using (NativeHid.ReusableHidReader reader = new NativeHid.ReusableHidReader(handle, inLen))
                    {
                        asm.Reset();
                        bool lastEnabled = _pasteEnabled;
                        Stopwatch hbSw = Stopwatch.StartNew();
                        NativeHid.SendHelperHello(handle, outLen, lastEnabled ? NativeHid.HELPER_LEASE_SEC : (ushort)0);

                        while (!_stopListener)
                        {
                            bool curEnabled = _pasteEnabled;
                            if (curEnabled != lastEnabled && Thread.VolatileRead(ref _sendingFlag) == 0)
                            {
                                lastEnabled = curEnabled;
                                if (!NativeHid.SendHelperHello(handle, outLen, curEnabled ? NativeHid.HELPER_LEASE_SEC : (ushort)0))
                                {
                                    break;
                                }
                                hbSw.Restart();
                            }
                            else if (curEnabled && hbSw.ElapsedMilliseconds >= 4000)
                            {
                                if (Thread.VolatileRead(ref _sendingFlag) == 0)
                                {
                                    if (!NativeHid.SendHelperHello(handle, outLen, NativeHid.HELPER_LEASE_SEC))
                                    {
                                        break;
                                    }
                                    hbSw.Restart();
                                }
                            }

                            byte[] rawFrame;
                            int rr = reader.Read(250, out rawFrame);
                            if (rr < 0)
                            {
                                break;
                            }
                            if (rr == 0 || rawFrame == null || rawFrame[0] != NativeHid.MAGIC_PUSH)
                            {
                                continue;
                            }
                            if (!curEnabled)
                            {
                                continue;
                            }

                            PastePushResult res = asm.Feed(rawFrame);
                            if (res == null) continue;

                            if (res.IsError)
                            {
                                NativeHid.SendPasteAck(handle, outLen, res.MsgId, res.ErrorStatus, 0);
                                continue;
                            }
                            if (res.IsComplete && res.Utf8Bytes != null)
                            {
                                string text = Encoding.UTF8.GetString(res.Utf8Bytes)
                                    .Replace("\r\n", "\n").Replace("\r", "\n").Replace("\n", "\r\n");
                                bool copied = false;
                                if (!_stopListener)
                                {
                                    // 监听线程为独立 STA 线程，直接写剪贴板彻底消除退出时 OnFormClosing.Join 的 UI 线程死锁
                                    copied = NativeHid.WriteClipboardTextSafe(text);
                                }
                                NativeHid.SendPasteAck(
                                    handle,
                                    outLen,
                                    res.MsgId,
                                    copied ? NativeHid.PASTE_ACK_OK : NativeHid.PASTE_ACK_ERR_CLIP,
                                    copied ? (ushort)res.Utf8Bytes.Length : (ushort)0
                                );
                            }
                        }
                    }
                }
                catch
                {
                }
                finally
                {
                    handle.Dispose();
                }

                if (!_stopListener) Thread.Sleep(800);
            }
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

            Thread sendWorker = new Thread(new ThreadStart(delegate
            {
                try
                {
                    // 等待用户松开热键 Alt/Ctrl（最多 400ms），并用 SendInput + 硬件扫描码发送纯净 Ctrl+C，避免误激活菜单栏
                    int waited = 0;
                    while (waited < 400 && (((GetAsyncKeyState(VK_MENU) & 0x8000) != 0) || ((GetAsyncKeyState(VK_CONTROL) & 0x8000) != 0)))
                    {
                        Thread.Sleep(20);
                        waited += 20;
                    }
                    int cbInp = Marshal.SizeOf(typeof(INPUT));
                    if ((GetAsyncKeyState(VK_LMENU) & 0x8000) != 0 || (GetAsyncKeyState(VK_RMENU) & 0x8000) != 0)
                    {
                        INPUT[] relAlt = new INPUT[] { MakeKeyInput(VK_LMENU, true), MakeKeyInput(VK_RMENU, true) };
                        SendInput((uint)relAlt.Length, relAlt, cbInp);
                        Thread.Sleep(20);
                    }

                    uint seqBefore = GetClipboardSequenceNumber();
                    INPUT[] copyDown = new INPUT[] { MakeKeyInput(VK_CONTROL, false), MakeKeyInput(VK_C, false) };
                    uint downSent = SendInput((uint)copyDown.Length, copyDown, cbInp);
                    Thread.Sleep(25);
                    INPUT[] copyUp = new INPUT[] { MakeKeyInput(VK_C, true), MakeKeyInput(VK_CONTROL, true) };
                    uint upSent = SendInput((uint)copyUp.Length, copyUp, cbInp);
                    if (downSent < (uint)copyDown.Length || upSent < (uint)copyUp.Length)
                    {
                        SafeBeginInvoke(new Action(delegate
                        {
                            ShowBalloon("无法自动复制（UIPI 拦截）", "前台窗口为管理员权限，请先手动按 Ctrl+C 后右键托盘发送。", ToolTipIcon.Warning);
                        }));
                        return;
                    }

                    // 轮询剪贴板序号，一旦复制完成立即读取（最多等 300ms）
                    int poll = 0;
                    while (poll < 300 && GetClipboardSequenceNumber() == seqBefore)
                    {
                        Thread.Sleep(25);
                        poll += 25;
                    }
                    Thread.Sleep(20);

                    string text = NativeHid.ReadClipboardTextSafe();

                    SendResult res = NativeHid.SendText(text, _vid, _pid, _pasteEnabled);
                    SafeBeginInvoke(new Action(delegate
                    {
                        string title = res.Success ? "Airkey 已复制到手机" : "Airkey 发送失败";
                        ShowBalloon(title, res.Message, res.Success ? ToolTipIcon.Info : ToolTipIcon.Error);
                    }));
                }
                catch (Exception ex)
                {
                    SafeBeginInvoke(new Action(delegate
                    {
                        ShowBalloon("Airkey 异常", ex.Message, ToolTipIcon.Error);
                    }));
                }
                finally
                {
                    Interlocked.Exchange(ref _sendingFlag, 0);
                }
            }));
            sendWorker.SetApartmentState(ApartmentState.STA);
            sendWorker.IsBackground = true;
            sendWorker.Start();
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
                    SendResult res = NativeHid.SendText(text, _vid, _pid, _pasteEnabled);
                    SafeBeginInvoke(new Action(delegate
                    {
                        string title = res.Success ? ("Airkey 发送成功 (" + source + ")") : "Airkey 发送失败";
                        ShowBalloon(title, res.Message, res.Success ? ToolTipIcon.Info : ToolTipIcon.Error);
                    }));
                }
                catch (Exception ex)
                {
                    SafeBeginInvoke(new Action(delegate
                    {
                        ShowBalloon("Airkey 异常", ex.Message, ToolTipIcon.Error);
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
                        ShowBalloon("Airkey 设备检测", res.Message, res.Success ? ToolTipIcon.Info : ToolTipIcon.Warning);
                    }));
                }
                catch (Exception ex)
                {
                    SafeBeginInvoke(new Action(delegate
                    {
                        ShowBalloon("Airkey 检测异常", ex.Message, ToolTipIcon.Error);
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
            if (this.IsDisposed || _stopListener) return;
            try
            {
                _tray.BalloonTipTitle = title;
                _tray.BalloonTipText = string.IsNullOrEmpty(text) ? " " : text;
                _tray.BalloonTipIcon = icon;
                _tray.ShowBalloonTip(2500);
            }
            catch
            {
            }
        }
    }
}
'@

try {
    Add-Type -TypeDefinition $csharpSource -ReferencedAssemblies @("System.Windows.Forms", "System.Drawing")
} catch {
    $errMsg = "Airkey 助手初始化失败：" + $_.Exception.Message
    Write-Host "[ERROR] $errMsg" -ForegroundColor Red
    if ($modeArg -eq "--tray") {
        try {
            Add-Type -AssemblyName System.Windows.Forms -ErrorAction SilentlyContinue
            [System.Windows.Forms.MessageBox]::Show($errMsg, "Airkey 剪贴板助手", [System.Windows.Forms.MessageBoxButtons]::OK, [System.Windows.Forms.MessageBoxIcon]::Error) | Out-Null
        } catch {}
    }
    exit 2
}

if ($modeArg -eq "--self-test") {
    $crc = [AirkeyClipboard.NativeHid]::Crc16Ccitt([System.Text.Encoding]::ASCII.GetBytes("123456789"))
    if ($crc -ne 0x29B1) {
        throw ("CRC16 mismatch: got 0x{0:X4}, expected 0x29B1" -f $crc)
    }
    $sampleText = ("患者男，BP 120/80 mmHg，SpO2 98%，T 37.5℃。`n" * 6)
    $rawBytes = [System.Text.Encoding]::UTF8.GetBytes($sampleText)
    $sampleCrc = [AirkeyClipboard.NativeHid]::Crc16Ccitt($rawBytes)
    $asm = New-Object AirkeyClipboard.PastePushAssembler
    $sf = New-Object byte[] 64
    $sf[0] = 0xCC; $sf[1] = 0x01; $sf[2] = 5; $sf[3] = 1
    $sf[4] = [byte]($rawBytes.Length -band 0xFF); $sf[5] = [byte](($rawBytes.Length -shr 8) -band 0xFF)
    [void]$asm.Feed($sf)
    $seq = 0; $off = 0
    while ($off -lt $rawBytes.Length) {
        $chunk = [Math]::Min(58, $rawBytes.Length - $off)
        $df = New-Object byte[] 64
        $df[0] = 0xCC; $df[1] = 0x02; $df[2] = 5; $df[3] = [byte]$chunk
        $df[4] = [byte]($seq -band 0xFF); $df[5] = [byte](($seq -shr 8) -band 0xFF)
        [Array]::Copy($rawBytes, $off, $df, 6, $chunk)
        [void]$asm.Feed($df)
        $off += $chunk; $seq++
    }
    $ef = New-Object byte[] 64
    $ef[0] = 0xCC; $ef[1] = 0x03; $ef[2] = 5; $ef[3] = 1
    $ef[4] = [byte]($sampleCrc -band 0xFF); $ef[5] = [byte](($sampleCrc -shr 8) -band 0xFF)
    $res = $asm.Feed($ef)
    if ($null -eq $res -or -not $res.IsComplete) {
        throw "PastePushAssembler self-test did not complete"
    }
    $decoded = [System.Text.Encoding]::UTF8.GetString($res.Utf8Bytes)
    if ($decoded -ne $sampleText) {
        throw "PastePushAssembler text mismatch"
    }
    Write-Host ("[SELF-TEST OK] Windows single-file .bat compiled, CRC16(123456789)=0x{0:X4}, paste-push OK" -f $crc) -ForegroundColor Green
    exit 0
}

if ($modeArg -eq "--ping") {
    $res = [AirkeyClipboard.NativeHid]::Ping([AirkeyClipboard.NativeHid]::DEFAULT_VID, [AirkeyClipboard.NativeHid]::DEFAULT_PID)
    if ($res.Success) {
        Write-Host "[OK] $($res.Message)" -ForegroundColor Green
        exit 0
    } else {
        Write-Host "[WARN] $($res.Message)" -ForegroundColor Yellow
        exit 1
    }
}

if ($modeArg -eq "--once") {
    $text = [AirkeyClipboard.NativeHid]::ReadClipboardTextSafe()
    $res = [AirkeyClipboard.NativeHid]::SendText($text, [AirkeyClipboard.NativeHid]::DEFAULT_VID, [AirkeyClipboard.NativeHid]::DEFAULT_PID)
    if ($res.Success) {
        Write-Host "[OK] $($res.Message)" -ForegroundColor Green
        exit 0
    } else {
        Write-Host "[FAIL] $($res.Message)" -ForegroundColor Red
        exit 1
    }
}

$createdNew = $false
$mutex = New-Object System.Threading.Mutex($true, "Local\AirkeyClipboardTrayMutex", [ref]$createdNew)
if (-not $createdNew) {
    exit 0
}

try {
    [System.Windows.Forms.Application]::EnableVisualStyles()
    $form = New-Object AirkeyClipboard.TrayHostForm([AirkeyClipboard.NativeHid]::DEFAULT_VID, [AirkeyClipboard.NativeHid]::DEFAULT_PID)
    [System.Windows.Forms.Application]::Run($form)
} finally {
    $mutex.ReleaseMutex()
    $mutex.Dispose()
}
