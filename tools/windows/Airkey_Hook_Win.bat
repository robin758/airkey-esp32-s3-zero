@echo off
chcp 65001 >nul
setlocal
set "AIRKEY_SELF=%~f0"
set "AIRKEY_ARG1=%~1"
if /i "%AIRKEY_ARG1%"=="--self-test" goto :run_fg

:: 默认双击静默驻留托盘（零管理员权限、纯键盘 F19..F20 翻译钩子，抗 UTF-8 与输入法抢字）
start "" powershell.exe -STA -NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -Command "$m = '###__AIRKEY_HOOK_' + 'PS1_START__###'; $parts = (Get-Content -LiteralPath $env:AIRKEY_SELF -Raw -Encoding UTF8) -split $m, 2; Invoke-Expression $parts[1]"
exit /b 0

:run_fg
powershell.exe -STA -NoProfile -ExecutionPolicy Bypass -Command "$m = '###__AIRKEY_HOOK_' + 'PS1_START__###'; $parts = (Get-Content -LiteralPath $env:AIRKEY_SELF -Raw -Encoding UTF8) -split $m, 2; Invoke-Expression $parts[1]"
exit /b %ERRORLEVEL%

###__AIRKEY_HOOK_PS1_START__###
Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$modeArg = $env:AIRKEY_ARG1
if ([string]::IsNullOrEmpty($modeArg)) { $modeArg = "--tray" }

if ($ExecutionContext.SessionState.LanguageMode -ne "FullLanguage") {
    $msg = "当前 PowerShell 处于 $($ExecutionContext.SessionState.LanguageMode) 受限模式，无法安装低级键盘钩子。若系统默认是 GBK (CP936)，请直接在 Airkey App 选择「Windows · GBK（十进制）」免脚本输入。"
    Write-Host "[ERROR] $msg" -ForegroundColor Red
    if ($modeArg -eq "--tray") {
        try {
            Add-Type -AssemblyName System.Windows.Forms -ErrorAction SilentlyContinue
            [System.Windows.Forms.MessageBox]::Show($msg, "Airkey 翻译钩子", [System.Windows.Forms.MessageBoxButtons]::OK, [System.Windows.Forms.MessageBoxIcon]::Error) | Out-Null
        } catch {}
    }
    exit 2
}

$csharpSource = @'
using System;
using System.Collections.Concurrent;
using System.Collections.Generic;
using System.Diagnostics;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Runtime.InteropServices;
using System.Text;
using System.Threading;
using System.Windows.Forms;
using Microsoft.Win32;

namespace AirkeyHook
{
    public static class HookCodec
    {
        public const string ALPHABET = "abcdefghijklmnopqrstuvwxyz234567";
        public const int MAX_FRAME_CHARS = 8192;
        private static readonly UTF8Encoding StrictUtf8 = new UTF8Encoding(false, true);

        public static ushort Crc16Ccitt(byte[] data, int offset, int length)
        {
            ushort crc = 0xFFFF;
            for (int i = offset; i < offset + length; i++)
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

        public static string EncodeFramePayload(string text)
        {
            if (string.IsNullOrEmpty(text)) return "";
            byte[] utf8 = Encoding.UTF8.GetBytes(text);
            ushort crc = Crc16Ccitt(utf8, 0, utf8.Length);
            byte[] full = new byte[utf8.Length + 2];
            Buffer.BlockCopy(utf8, 0, full, 0, utf8.Length);
            full[utf8.Length] = (byte)((crc >> 8) & 0xFF);
            full[utf8.Length + 1] = (byte)(crc & 0xFF);
            return Base32Encode(full);
        }

        public static string Base32Encode(byte[] data)
        {
            if (data == null || data.Length == 0) return "";
            StringBuilder sb = new StringBuilder((data.Length * 8 + 4) / 5);
            int bitBuf = 0;
            int bitCount = 0;
            for (int i = 0; i < data.Length; i++)
            {
                bitBuf = (bitBuf << 8) | data[i];
                bitCount += 8;
                while (bitCount >= 5)
                {
                    bitCount -= 5;
                    sb.Append(ALPHABET[(bitBuf >> bitCount) & 0x1F]);
                }
            }
            if (bitCount > 0)
            {
                sb.Append(ALPHABET[(bitBuf << (5 - bitCount)) & 0x1F]);
            }
            return sb.ToString();
        }

        public static bool TryDecodeFramePayload(string b32, out string text, out string error)
        {
            text = null;
            error = null;
            if (string.IsNullOrEmpty(b32) || b32.Length > MAX_FRAME_CHARS)
            {
                error = "EMPTY_OR_TOO_LONG";
                return false;
            }
            byte[] raw;
            if (!TryBase32Decode(b32, out raw))
            {
                error = "BAD_BASE32";
                return false;
            }
            if (raw.Length < 3)
            {
                error = "TOO_SHORT";
                return false;
            }
            int payloadLen = raw.Length - 2;
            ushort expectedCrc = (ushort)((raw[payloadLen] << 8) | raw[payloadLen + 1]);
            ushort actualCrc = Crc16Ccitt(raw, 0, payloadLen);
            if (actualCrc != expectedCrc)
            {
                error = string.Format("CRC_MISMATCH(calc={0:X4},want={1:X4})", actualCrc, expectedCrc);
                return false;
            }
            try
            {
                text = StrictUtf8.GetString(raw, 0, payloadLen);
            }
            catch (DecoderFallbackException)
            {
                error = "BAD_UTF8";
                return false;
            }
            return true;
        }

        public static bool TryBase32Decode(string s, out byte[] bytes)
        {
            bytes = null;
            if (string.IsNullOrEmpty(s)) return false;
            List<byte> output = new List<byte>((s.Length * 5) / 8);
            int bitBuf = 0;
            int bitCount = 0;
            for (int i = 0; i < s.Length; i++)
            {
                char ch = s[i];
                int val;
                if (ch >= 'a' && ch <= 'z') val = ch - 'a';
                else if (ch >= 'A' && ch <= 'Z') val = ch - 'A';
                else if (ch >= '2' && ch <= '7') val = 26 + (ch - '2');
                else return false;

                bitBuf = (bitBuf << 5) | val;
                bitCount += 5;
                if (bitCount >= 8)
                {
                    bitCount -= 8;
                    output.Add((byte)((bitBuf >> bitCount) & 0xFF));
                }
            }
            if (bitCount >= 5)
            {
                return false;
            }
            if (bitCount > 0)
            {
                int mask = (1 << bitCount) - 1;
                if ((bitBuf & mask) != 0) return false;
            }
            bytes = output.ToArray();
            return true;
        }
    }

    public sealed class FrameStateMachine
    {
        public const uint VK_ESCAPE = 0x1B;
        public const uint VK_F19 = 0x82;
        public const uint VK_F20 = 0x83;
        public const long FRAME_TIMEOUT_MS = 1500;

        private volatile bool _receiving = false;
        private long _lastKeyTickMs = 0;
        private readonly StringBuilder _buf = new StringBuilder(256);

        public bool IsReceiving { get { return _receiving; } }

        public bool IsReceivingAt(long nowMs)
        {
            if (!_receiving) return false;
            long last = Interlocked.Read(ref _lastKeyTickMs);
            if (last > 0 && (nowMs - last) > FRAME_TIMEOUT_MS)
            {
                return false;
            }
            return true;
        }

        public void Reset()
        {
            _receiving = false;
            Interlocked.Exchange(ref _lastKeyTickMs, 0);
            _buf.Length = 0;
        }

        /// <summary>
        /// 处理一次按键按下事件。返回 swallow=true 表示吞掉该键不传给目标软件；
        /// 若收到完整帧，completedPayload 返回待解码的 Base32 载荷。
        /// </summary>
        public bool OnKeyDown(uint vkCode, long nowMs, out string completedPayload)
        {
            completedPayload = null;
            long prevTs = Interlocked.Read(ref _lastKeyTickMs);
            if (_receiving && prevTs > 0 && (nowMs - prevTs) > FRAME_TIMEOUT_MS)
            {
                Reset();
            }

            if (vkCode == VK_F19)
            {
                _buf.Length = 0;
                _receiving = true;
                Interlocked.Exchange(ref _lastKeyTickMs, nowMs);
                return true;
            }

            if (vkCode == VK_F20)
            {
                if (_receiving)
                {
                    completedPayload = _buf.ToString();
                    Reset();
                }
                return true;
            }

            if (!_receiving)
            {
                return false;
            }

            if (vkCode == VK_ESCAPE)
            {
                // 用户按下 Esc 立即释放键盘并透传，物理上绝不锁死键盘
                Reset();
                return false;
            }

            char mapped = MapVkToBase32Char(vkCode);
            if (mapped != '\0')
            {
                if (_buf.Length < HookCodec.MAX_FRAME_CHARS)
                {
                    _buf.Append(mapped);
                    Interlocked.Exchange(ref _lastKeyTickMs, nowMs);
                }
                else
                {
                    Reset();
                }
                return true;
            }

            // 收到非协议按键时自动退出接收态并透传，避免阻塞用户真实打字
            Reset();
            return false;
        }

        public static char MapVkToBase32Char(uint vkCode)
        {
            if (vkCode >= 0x41 && vkCode <= 0x5A)
            {
                return (char)('a' + (vkCode - 0x41));
            }
            if (vkCode >= 0x32 && vkCode <= 0x37)
            {
                return (char)('2' + (vkCode - 0x32));
            }
            return '\0';
        }
    }

    public static class UnicodeInjector
    {
        public static readonly UIntPtr MAGIC_EXTRA_INFO = new UIntPtr(0x414B484Bu);

        public const int PACED_BATCH_INPUTS = 16;
        public const int PACED_BATCH_DELAY_MS = 12;

        private const uint INPUT_KEYBOARD = 1;
        private const uint KEYEVENTF_KEYUP = 0x0002;
        private const uint KEYEVENTF_UNICODE = 0x0004;
        private const ushort VK_TAB = 0x09;
        private const ushort VK_RETURN = 0x0D;
        private const ushort VK_SHIFT = 0x10;
        private const ushort VK_MENU = 0x12;
        private const ushort VK_LCONTROL = 0xA2;
        private const ushort VK_LWIN = 0x5B;
        private const ushort VK_RWIN = 0x5C;
        private const ushort VK_V = 0x56;
        private const ushort SCAN_TAB = 0x0F;
        private const ushort SCAN_RETURN = 0x1C;
        private const ushort SCAN_CONTROL = 0x1D;
        private const ushort SCAN_V = 0x2F;

        [StructLayout(LayoutKind.Sequential)]
        private struct INPUT
        {
            public uint type;
            public InputUnion U;
        }

        [StructLayout(LayoutKind.Explicit)]
        private struct InputUnion
        {
            [FieldOffset(0)] public MOUSEINPUT mi;
            [FieldOffset(0)] public KEYBDINPUT ki;
            [FieldOffset(0)] public HARDWAREINPUT hi;
        }

        [StructLayout(LayoutKind.Sequential)]
        private struct MOUSEINPUT
        {
            public int dx;
            public int dy;
            public uint mouseData;
            public uint dwFlags;
            public uint time;
            public UIntPtr dwExtraInfo;
        }

        [StructLayout(LayoutKind.Sequential)]
        private struct KEYBDINPUT
        {
            public ushort wVk;
            public ushort wScan;
            public uint dwFlags;
            public uint time;
            public UIntPtr dwExtraInfo;
        }

        [StructLayout(LayoutKind.Sequential)]
        private struct HARDWAREINPUT
        {
            public uint uMsg;
            public ushort wParamL;
            public ushort wParamH;
        }

        [DllImport("user32.dll", SetLastError = true)]
        private static extern uint SendInput(uint nInputs, INPUT[] pInputs, int cbSize);

        [DllImport("user32.dll")]
        private static extern short GetAsyncKeyState(int vKey);

        private static bool HasConflictingPhysicalModifiers()
        {
            return ((GetAsyncKeyState(VK_SHIFT) & 0x8000) != 0) ||
                   ((GetAsyncKeyState(VK_MENU) & 0x8000) != 0) ||
                   ((GetAsyncKeyState(VK_LWIN) & 0x8000) != 0) ||
                   ((GetAsyncKeyState(VK_RWIN) & 0x8000) != 0);
        }

        public static int InputStructSize()
        {
            return Marshal.SizeOf(typeof(INPUT));
        }

        private static INPUT MakeVirtualKey(ushort vk, ushort scanCode, bool keyUp)
        {
            INPUT inp = new INPUT();
            inp.type = INPUT_KEYBOARD;
            inp.U.ki.wVk = vk;
            inp.U.ki.wScan = scanCode;
            inp.U.ki.dwFlags = keyUp ? KEYEVENTF_KEYUP : 0u;
            inp.U.ki.time = 0;
            inp.U.ki.dwExtraInfo = MAGIC_EXTRA_INFO;
            return inp;
        }

        private static INPUT MakeUnicodeUnit(char ch, bool keyUp)
        {
            INPUT inp = new INPUT();
            inp.type = INPUT_KEYBOARD;
            inp.U.ki.wVk = 0;
            inp.U.ki.wScan = (ushort)ch;
            inp.U.ki.dwFlags = keyUp ? (KEYEVENTF_UNICODE | KEYEVENTF_KEYUP) : KEYEVENTF_UNICODE;
            inp.U.ki.time = 0;
            inp.U.ki.dwExtraInfo = MAGIC_EXTRA_INFO;
            return inp;
        }

        public static string NormalizeForClipboard(string rawText)
        {
            if (string.IsNullOrEmpty(rawText)) return "";
            return rawText.Replace("\r\n", "\n").Replace("\r", "\n").Replace("\n", "\r\n");
        }

        /// <summary>返回 1=成功，0=物理修饰键占用（调用方应无感降级逐字输入），-1=SendInput/UIPI 失败</summary>
        public static int SendCtrlV(out int win32Err)
        {
            win32Err = 0;
            // 等待用户松开物理 Shift/Alt/Win，避免 Ctrl+V 被串扰成 Ctrl+Shift+V / Ctrl+Alt+V
            int waitMs = 0;
            while (waitMs < 240 && HasConflictingPhysicalModifiers())
            {
                Thread.Sleep(15);
                waitMs += 15;
            }
            if (HasConflictingPhysicalModifiers())
            {
                return 0;
            }
            int cbSize = Marshal.SizeOf(typeof(INPUT));
            INPUT[] ctrlDown = new INPUT[] { MakeVirtualKey(VK_LCONTROL, SCAN_CONTROL, false) };
            if (SendInput(1, ctrlDown, cbSize) < 1)
            {
                win32Err = Marshal.GetLastWin32Error();
                return -1;
            }
            Thread.Sleep(5);
            INPUT[] vDown = new INPUT[] { MakeVirtualKey(VK_V, SCAN_V, false) };
            if (SendInput(1, vDown, cbSize) < 1)
            {
                win32Err = Marshal.GetLastWin32Error();
                SendInput(1, new INPUT[] { MakeVirtualKey(VK_LCONTROL, SCAN_CONTROL, true) }, cbSize);
                return -1;
            }
            Thread.Sleep(15);
            bool upOk = SendInput(1, new INPUT[] { MakeVirtualKey(VK_V, SCAN_V, true) }, cbSize) >= 1;
            Thread.Sleep(5);
            bool ctrlUpOk = SendInput(1, new INPUT[] { MakeVirtualKey(VK_LCONTROL, SCAN_CONTROL, true) }, cbSize) >= 1;
            if (!ctrlUpOk)
            {
                Thread.Sleep(10);
                ctrlUpOk = SendInput(1, new INPUT[] { MakeVirtualKey(VK_LCONTROL, SCAN_CONTROL, true) }, cbSize) >= 1;
            }
            if (!upOk || !ctrlUpOk)
            {
                win32Err = Marshal.GetLastWin32Error();
                return -1;
            }
            return 1;
        }

        public static bool InjectText(string rawText, out int win32Err)
        {
            return InjectText(rawText, null, out win32Err);
        }

        public static bool InjectText(string rawText, Func<bool> shouldAbort, out int win32Err)
        {
            win32Err = 0;
            if (string.IsNullOrEmpty(rawText)) return true;
            string text = rawText.Replace("\r\n", "\n").Replace("\r", "\n");
            int cbSize = Marshal.SizeOf(typeof(INPUT));
            List<INPUT> batch = new List<INPUT>(PACED_BATCH_INPUTS + 4);

            for (int i = 0; i < text.Length; i++)
            {
                if (shouldAbort != null && shouldAbort()) return true;
                char ch = text[i];
                if (ch == '\n')
                {
                    batch.Add(MakeVirtualKey(VK_RETURN, SCAN_RETURN, false));
                    batch.Add(MakeVirtualKey(VK_RETURN, SCAN_RETURN, true));
                }
                else if (ch == '\t')
                {
                    batch.Add(MakeVirtualKey(VK_TAB, SCAN_TAB, false));
                    batch.Add(MakeVirtualKey(VK_TAB, SCAN_TAB, true));
                }
                else if (char.IsHighSurrogate(ch) && (i + 1) < text.Length && char.IsLowSurrogate(text[i + 1]))
                {
                    char low = text[++i];
                    batch.Add(MakeUnicodeUnit(ch, false));
                    batch.Add(MakeUnicodeUnit(low, false));
                    batch.Add(MakeUnicodeUnit(low, true));
                    batch.Add(MakeUnicodeUnit(ch, true));
                }
                else
                {
                    batch.Add(MakeUnicodeUnit(ch, false));
                    batch.Add(MakeUnicodeUnit(ch, true));
                }

                if (batch.Count >= PACED_BATCH_INPUTS)
                {
                    uint sent = SendInput((uint)batch.Count, batch.ToArray(), cbSize);
                    if (sent < (uint)batch.Count)
                    {
                        win32Err = Marshal.GetLastWin32Error();
                        return false;
                    }
                    batch.Clear();
                    if (shouldAbort != null && shouldAbort()) return true;
                    Thread.Sleep(PACED_BATCH_DELAY_MS);
                }
            }

            if (batch.Count > 0)
            {
                uint sent = SendInput((uint)batch.Count, batch.ToArray(), cbSize);
                if (sent < (uint)batch.Count)
                {
                    win32Err = Marshal.GetLastWin32Error();
                    return false;
                }
                if (text.Length >= 4)
                {
                    Thread.Sleep(8);
                }
            }
            return true;
        }

        public static void InjectText(string rawText)
        {
            int ignored;
            InjectText(rawText, out ignored);
        }
    }

    public sealed class HookTrayForm : Form
    {
        private const int WH_KEYBOARD_LL = 13;
        private const int WM_KEYDOWN = 0x0100;
        private const int WM_KEYUP = 0x0101;
        private const int WM_SYSKEYDOWN = 0x0104;
        private const int WM_SYSKEYUP = 0x0105;
        private const uint LLKHF_INJECTED = 0x00000010;

        private delegate IntPtr LowLevelKeyboardProc(int nCode, IntPtr wParam, IntPtr lParam);

        [StructLayout(LayoutKind.Sequential)]
        private struct KBDLLHOOKSTRUCT
        {
            public uint vkCode;
            public uint scanCode;
            public uint flags;
            public uint time;
            public UIntPtr dwExtraInfo;
        }

        [DllImport("user32.dll", SetLastError = true)]
        private static extern IntPtr SetWindowsHookEx(int idHook, LowLevelKeyboardProc lpfn, IntPtr hMod, uint dwThreadId);

        [DllImport("user32.dll", SetLastError = true)]
        private static extern bool UnhookWindowsHookEx(IntPtr hhk);

        [DllImport("user32.dll", SetLastError = true)]
        private static extern IntPtr CallNextHookEx(IntPtr hhk, int nCode, IntPtr wParam, IntPtr lParam);

        [DllImport("kernel32.dll", CharSet = CharSet.Auto, SetLastError = true)]
        private static extern IntPtr GetModuleHandle(string lpModuleName);

        [DllImport("user32.dll", SetLastError = true)]
        private static extern bool DestroyIcon(IntPtr hIcon);

        [DllImport("user32.dll")]
        private static extern uint GetClipboardSequenceNumber();

        private readonly NotifyIcon _tray;
        private readonly ToolStripMenuItem _toggleItem;
        private readonly ToolStripMenuItem _pasteItem;
        private readonly ToolStripMenuItem _statsItem;
        private readonly LowLevelKeyboardProc _hookProc;
        private readonly FrameStateMachine _fsm = new FrameStateMachine();
        private readonly bool[] _swallowedVks = new bool[256];
        private readonly ConcurrentQueue<string> _queue = new ConcurrentQueue<string>();
        private readonly AutoResetEvent _queueEvent = new AutoResetEvent(false);
        private readonly Stopwatch _clock = Stopwatch.StartNew();

        private IntPtr _hookHandle = IntPtr.Zero;
        private Thread _workerThread = null;
        private volatile bool _enabled = true;
        private volatile bool _pasteMode = false;
        private volatile bool _stopping = false;
        private long _okCount = 0;
        private long _errCount = 0;
        private long _lastUipiWarnMs = -60000;
        private long _lastDropWarnMs = -60000;
        private long _lastTipUpdateMs = -5000;

        public HookTrayForm()
        {
            this.ShowInTaskbar = false;
            this.WindowState = FormWindowState.Minimized;
            this.FormBorderStyle = FormBorderStyle.FixedToolWindow;
            this.Opacity = 0;
            this.Width = 1;
            this.Height = 1;

            _hookProc = new LowLevelKeyboardProc(HookCallback);

            ContextMenuStrip menu = new ContextMenuStrip();

            _statsItem = new ToolStripMenuItem("状态：监听中·平滑逐字 | OK 0 / 丢弃 0");
            _statsItem.Click += delegate
            {
                long ok = Interlocked.Read(ref _okCount);
                long err = Interlocked.Read(ref _errCount);
                string modeLabel = _pasteMode ? "粘贴加速 (Ctrl+V)" : "平滑逐字 (纯键盘)";
                string msg = string.Format("状态：{0} | 上屏：{1}\n已翻译：{2} 帧 | 丢弃：{3} 帧",
                    _enabled ? "监听中" : "已暂停", modeLabel, ok, err);
                ShowBalloon("Airkey 翻译钩子状态", msg, ToolTipIcon.Info);
            };

            _toggleItem = new ToolStripMenuItem("翻译钩子已开启（点击暂停）");
            _toggleItem.Checked = true;
            _toggleItem.Click += delegate
            {
                _enabled = !_enabled;
                if (!_enabled)
                {
                    _fsm.Reset();
                    Array.Clear(_swallowedVks, 0, _swallowedVks.Length);
                    string dump;
                    while (_queue.TryDequeue(out dump)) { }
                    _queueEvent.Set();
                }
                _toggleItem.Checked = _enabled;
                _toggleItem.Text = _enabled ? "翻译钩子已开启（点击暂停）" : "翻译钩子已暂停（点击恢复）";
                RefreshStatusUi();
            };

            _pasteItem = new ToolStripMenuItem("粘贴加速 (Ctrl+V)：关（当前平滑逐字）");
            _pasteItem.Checked = false;
            _pasteItem.Click += delegate
            {
                _pasteMode = !_pasteMode;
                _pasteItem.Checked = _pasteMode;
                _pasteItem.Text = _pasteMode
                    ? "粘贴加速 (Ctrl+V)：开（长文防卡顿）"
                    : "粘贴加速 (Ctrl+V)：关（当前平滑逐字）";
                RefreshStatusUi();
                ShowBalloon(
                    _pasteMode ? "已开启粘贴加速 (Ctrl+V)" : "已切回平滑逐字输入",
                    _pasteMode
                        ? "解码后合并暂存剪贴板并粘贴，适合医院 HIS 长文防卡顿；发完自动还原原剪贴板文本。"
                        : "纯键盘小批平滑吐字，不占用剪贴板，适合禁用粘贴的输入框。",
                    ToolTipIcon.Info
                );
            };

            ToolStripMenuItem rehookItem = new ToolStripMenuItem("重新挂载键盘钩子");
            rehookItem.Click += delegate { ReinstallHook(true); };

            ToolStripMenuItem exitItem = new ToolStripMenuItem("退出 Airkey 翻译钩子");
            exitItem.Click += delegate { Close(); };

            menu.Items.Add(_statsItem);
            menu.Items.Add(new ToolStripSeparator());
            menu.Items.Add(_toggleItem);
            menu.Items.Add(_pasteItem);
            menu.Items.Add(rehookItem);
            menu.Items.Add(new ToolStripSeparator());
            menu.Items.Add(exitItem);
            menu.Opening += delegate { RefreshStatusUi(); };

            _tray = new NotifyIcon();
            _tray.Icon = BuildTrayIcon();
            _tray.Text = "Airkey钩子[逐字] OK:0 丢:0";
            _tray.ContextMenuStrip = menu;
            _tray.DoubleClick += delegate { _statsItem.PerformClick(); };
            _tray.Visible = true;
        }

        private void RefreshStatusUi()
        {
            if (this.IsDisposed || _stopping) return;
            long ok = Interlocked.Read(ref _okCount);
            long err = Interlocked.Read(ref _errCount);
            bool hookAlive = _hookHandle != IntPtr.Zero;
            string modeFull = !hookAlive ? "钩子未挂载" : (_enabled ? (_pasteMode ? "监听中·粘贴加速" : "监听中·平滑逐字") : "已暂停");
            string modeShort = !hookAlive ? "异常" : (_enabled ? (_pasteMode ? "粘贴" : "逐字") : "暂停");
            _statsItem.Text = string.Format("状态：{0} | OK {1} / 丢弃 {2}", modeFull, ok, err);
            string tip = string.Format("Airkey钩子[{0}] OK:{1} 丢:{2}", modeShort, ok, err);
            if (tip.Length > 63) tip = tip.Substring(0, 63);
            _tray.Text = tip;
        }

        private void ScheduleStatusRefresh(bool force)
        {
            long nowMs = _clock.ElapsedMilliseconds;
            long prevMs = Interlocked.Read(ref _lastTipUpdateMs);
            if (!force && (nowMs - prevMs) < 500) return;
            Interlocked.Exchange(ref _lastTipUpdateMs, nowMs);
            SafeBeginInvoke(new Action(RefreshStatusUi));
        }

        protected override void OnHandleCreated(EventArgs e)
        {
            base.OnHandleCreated(e);
            _stopping = false;
            // 预热热路径 JIT，防止首次按键触发 CLR 编译超过 Windows LowLevelHooksTimeout
            string dummy;
            _fsm.OnKeyDown(0, 0, out dummy);
            _fsm.Reset();

            _workerThread = new Thread(WorkerLoop);
            _workerThread.SetApartmentState(ApartmentState.STA);
            _workerThread.IsBackground = true;
            _workerThread.Name = "AirkeyHookInjector";
            _workerThread.Start();

            SystemEvents.SessionSwitch += OnSessionSwitch;
            SystemEvents.PowerModeChanged += OnPowerModeChanged;

            if (InstallHookInternal())
            {
                ShowBalloon(
                    "Airkey 翻译钩子已就绪",
                    "手机选「通用 · 钩子翻译」即可零误触上屏；右键托盘可切换「平滑逐字 / 粘贴加速」并查看 OK/丢帧。",
                    ToolTipIcon.Info
                );
            }
            else
            {
                int err = Marshal.GetLastWin32Error();
                ShowBalloon("Airkey 翻译钩子启动失败", "无法安装键盘钩子 (Win32=" + err + ")。", ToolTipIcon.Error);
            }
        }

        private bool InstallHookInternal()
        {
            if (_hookHandle != IntPtr.Zero)
            {
                UnhookWindowsHookEx(_hookHandle);
                _hookHandle = IntPtr.Zero;
            }
            _fsm.Reset();
            Array.Clear(_swallowedVks, 0, _swallowedVks.Length);
            IntPtr hMod = GetModuleHandle(null);
            _hookHandle = SetWindowsHookEx(WH_KEYBOARD_LL, _hookProc, hMod, 0);
            return _hookHandle != IntPtr.Zero;
        }

        private void ReinstallHook(bool notify)
        {
            if (this.IsDisposed || _stopping) return;
            bool ok = InstallHookInternal();
            int err = ok ? 0 : Marshal.GetLastWin32Error();
            RefreshStatusUi();
            if (notify)
            {
                ShowBalloon(
                    ok ? "键盘钩子已重新挂载" : "键盘钩子挂载失败",
                    ok ? "已恢复 F19/F20 翻译监听。" : "无法安装键盘钩子 (Win32=" + err + ")。",
                    ok ? ToolTipIcon.Info : ToolTipIcon.Error
                );
            }
        }

        private void OnSessionSwitch(object sender, SessionSwitchEventArgs e)
        {
            if (e.Reason == SessionSwitchReason.SessionUnlock || e.Reason == SessionSwitchReason.ConsoleConnect)
            {
                SafeBeginInvoke(new Action(delegate { ReinstallHook(false); }));
            }
        }

        private void OnPowerModeChanged(object sender, PowerModeChangedEventArgs e)
        {
            if (e.Mode == PowerModes.Resume)
            {
                SafeBeginInvoke(new Action(delegate { ReinstallHook(false); }));
            }
        }

        private void SafeBeginInvoke(Action action)
        {
            try
            {
                if (!this.IsDisposed && this.IsHandleCreated && !_stopping)
                {
                    this.BeginInvoke(action);
                }
            }
            catch
            {
            }
        }

        protected override void OnFormClosing(FormClosingEventArgs e)
        {
            _stopping = true;
            _enabled = false;
            SystemEvents.SessionSwitch -= OnSessionSwitch;
            SystemEvents.PowerModeChanged -= OnPowerModeChanged;
            if (_hookHandle != IntPtr.Zero)
            {
                UnhookWindowsHookEx(_hookHandle);
                _hookHandle = IntPtr.Zero;
            }
            _queueEvent.Set();
            bool joined = true;
            if (_workerThread != null)
            {
                try { joined = _workerThread.Join(1500); } catch { joined = false; }
                _workerThread = null;
            }
            if (joined) _queueEvent.Dispose();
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

        private IntPtr HookCallback(int nCode, IntPtr wParam, IntPtr lParam)
        {
            if (nCode >= 0 && _enabled)
            {
                KBDLLHOOKSTRUCT info = (KBDLLHOOKSTRUCT)Marshal.PtrToStructure(lParam, typeof(KBDLLHOOKSTRUCT));
                if ((info.flags & LLKHF_INJECTED) != 0 && info.dwExtraInfo == UnicodeInjector.MAGIC_EXTRA_INFO)
                {
                    return CallNextHookEx(_hookHandle, nCode, wParam, lParam);
                }

                int msg = wParam.ToInt32();
                uint vk = info.vkCode;
                if (msg == WM_KEYDOWN || msg == WM_SYSKEYDOWN)
                {
                    string completed;
                    bool swallow = _fsm.OnKeyDown(vk, _clock.ElapsedMilliseconds, out completed);
                    if (completed != null && completed.Length > 0)
                    {
                        if (_queue.Count < 256)
                        {
                            _queue.Enqueue(completed);
                            _queueEvent.Set();
                        }
                        else
                        {
                            OnFrameDropped();
                        }
                    }
                    if (swallow)
                    {
                        if (vk < 256) _swallowedVks[vk] = true;
                        return (IntPtr)1;
                    }
                }
                else if (msg == WM_KEYUP || msg == WM_SYSKEYUP)
                {
                    if ((vk < 256 && _swallowedVks[vk]) ||
                        vk == FrameStateMachine.VK_F19 ||
                        vk == FrameStateMachine.VK_F20)
                    {
                        if (vk < 256) _swallowedVks[vk] = false;
                        return (IntPtr)1;
                    }
                }
            }
            return CallNextHookEx(_hookHandle, nCode, wParam, lParam);
        }

        private static bool TryBackupClipboardText(out string prevText, out bool hadText, out bool safeToOverwrite)
        {
            prevText = null;
            hadText = false;
            safeToOverwrite = false;
            for (int i = 0; i < 6; i++)
            {
                try
                {
                    // 严禁破坏用户剪贴板中的图片或文件列表，遇非纯文本时自动回落平滑逐字
                    if (Clipboard.ContainsImage() || Clipboard.ContainsFileDropList())
                    {
                        safeToOverwrite = false;
                        return true;
                    }
                    if (Clipboard.ContainsText())
                    {
                        prevText = Clipboard.GetText();
                        hadText = true;
                        safeToOverwrite = true;
                        return true;
                    }
                    IDataObject dobj = Clipboard.GetDataObject();
                    string[] fmts = dobj != null ? dobj.GetFormats() : null;
                    if (fmts == null || fmts.Length == 0)
                    {
                        hadText = false;
                        safeToOverwrite = true;
                        return true;
                    }
                    safeToOverwrite = false;
                    return true;
                }
                catch
                {
                    Thread.Sleep(20);
                }
            }
            return false;
        }

        private static bool TrySetClipboardTextPrivate(string text, int retryTimes, int retryDelayMs, out uint seqAfter)
        {
            seqAfter = 0;
            try
            {
                DataObject data = new DataObject();
                data.SetText(text, TextDataFormat.UnicodeText);
                // 附带 Windows 剪贴板隐私标记，避免病历粘贴污染 Win+V 历史与云剪贴板同步
                data.SetData("ExcludeClipboardContentFromMonitorProcessing", new System.IO.MemoryStream(new byte[] { 1 }));
                data.SetData("CanIncludeInClipboardHistory", new System.IO.MemoryStream(new byte[] { 0, 0, 0, 0 }));
                data.SetData("CanUploadToCloudClipboard", new System.IO.MemoryStream(new byte[] { 0, 0, 0, 0 }));
                Clipboard.SetDataObject(data, true, retryTimes, retryDelayMs);
                seqAfter = GetClipboardSequenceNumber();
                return true;
            }
            catch
            {
                try
                {
                    Clipboard.SetDataObject(text, true, retryTimes, retryDelayMs);
                    seqAfter = GetClipboardSequenceNumber();
                    return true;
                }
                catch
                {
                    return false;
                }
            }
        }

        private static void RestoreOrClearClipboard(ref bool hasBackup, ref bool backupHadText, ref string backupText, uint lastClipSeq, int retryTimes)
        {
            if (hasBackup && GetClipboardSequenceNumber() == lastClipSeq)
            {
                if (backupHadText && backupText != null)
                {
                    uint ignoredSeq;
                    TrySetClipboardTextPrivate(backupText, retryTimes, 25, out ignoredSeq);
                }
                else
                {
                    // 原剪贴板本为空时清空，防止临床敏感病历文本永久残留系统剪贴板
                    try { Clipboard.Clear(); } catch { }
                }
            }
            hasBackup = false;
            backupHadText = false;
            backupText = null;
        }

        private void WarnUipiIfNeeded()
        {
            long nowMs = _clock.ElapsedMilliseconds;
            if (nowMs - Interlocked.Read(ref _lastUipiWarnMs) >= 8000)
            {
                Interlocked.Exchange(ref _lastUipiWarnMs, nowMs);
                SafeBeginInvoke(new Action(delegate
                {
                    ShowBalloon(
                        "目标窗口拒绝输入（UIPI）",
                        "前台窗口可能是管理员权限程序，普通权限钩子无法写入。请以管理员身份运行本脚本，或改用双向瞬发粘贴。",
                        ToolTipIcon.Warning
                    );
                }));
            }
        }

        private void OnFrameDropped()
        {
            long errTotal = Interlocked.Increment(ref _errCount);
            ScheduleStatusRefresh(true);
            long nowMs = _clock.ElapsedMilliseconds;
            if (nowMs - Interlocked.Read(ref _lastDropWarnMs) >= 15000)
            {
                Interlocked.Exchange(ref _lastDropWarnMs, nowMs);
                SafeBeginInvoke(new Action(delegate
                {
                    ShowBalloon(
                        "检测到丢帧（CRC 校验未通过）",
                        string.Format("累计丢弃 {0} 帧；高速档下系统易丢键，建议将手机速度调至 6–7 档。", errTotal),
                        ToolTipIcon.Warning
                    );
                }));
            }
        }

        private void InjectPacedWithAccounting(string text, int frameCount)
        {
            try
            {
                int win32Err;
                if (UnicodeInjector.InjectText(text, delegate { return _stopping || !_enabled; }, out win32Err))
                {
                    if (!_stopping && _enabled)
                    {
                        Interlocked.Add(ref _okCount, frameCount);
                        ScheduleStatusRefresh(false);
                    }
                }
                else
                {
                    Interlocked.Add(ref _errCount, frameCount);
                    ScheduleStatusRefresh(true);
                    WarnUipiIfNeeded();
                }
            }
            catch
            {
                Interlocked.Add(ref _errCount, frameCount);
                ScheduleStatusRefresh(true);
            }
        }

        private void WorkerLoop()
        {
            bool hasBackup = false;
            bool backupHadText = false;
            string backupText = null;
            uint lastClipSeq = 0;
            long lastPasteTick = 0;

            while (!_stopping)
            {
                string payload;
                if (!_enabled || !_queue.TryDequeue(out payload))
                {
                    if (!_enabled)
                    {
                        string dump;
                        while (_queue.TryDequeue(out dump)) { }
                    }
                    long nowMs = _clock.ElapsedMilliseconds;
                    if (hasBackup && (!_enabled || !_fsm.IsReceivingAt(nowMs)) &&
                        (nowMs - lastPasteTick) >= 260)
                    {
                        RestoreOrClearClipboard(ref hasBackup, ref backupHadText, ref backupText, lastClipSeq, 6);
                        ScheduleStatusRefresh(true);
                    }
                    _queueEvent.WaitOne(hasBackup ? 100 : 250);
                    continue;
                }

                string firstText;
                string err;
                if (!HookCodec.TryDecodeFramePayload(payload, out firstText, out err))
                {
                    OnFrameDropped();
                    continue;
                }

                if (_pasteMode)
                {
                    // 粘贴加速模式：自动合并队列中已积压的多帧，减少 Ctrl+V 次数与 HIS 重绘开销
                    StringBuilder burst = new StringBuilder(firstText);
                    int frameCount = 1;
                    string extra;
                    while (_enabled && !_stopping && burst.Length < 4096 && _queue.TryDequeue(out extra))
                    {
                        string extraText;
                        string extraErr;
                        if (HookCodec.TryDecodeFramePayload(extra, out extraText, out extraErr))
                        {
                            burst.Append(extraText);
                            frameCount++;
                        }
                        else
                        {
                            OnFrameDropped();
                        }
                    }

                    string chunk = burst.ToString();
                    // 若用户在连续批间隙手动复制了新内容，立即放弃过期备份并重新备份
                    if (hasBackup && GetClipboardSequenceNumber() != lastClipSeq)
                    {
                        hasBackup = false;
                        backupHadText = false;
                        backupText = null;
                    }

                    bool safeToPaste = hasBackup;
                    if (!hasBackup)
                    {
                        bool safeOverwrite;
                        bool backedUp = TryBackupClipboardText(out backupText, out backupHadText, out safeOverwrite);
                        safeToPaste = backedUp && safeOverwrite;
                    }

                    uint seqAfter = 0;
                    if (safeToPaste && TrySetClipboardTextPrivate(UnicodeInjector.NormalizeForClipboard(chunk), 8, 25, out seqAfter))
                    {
                        hasBackup = true;
                        lastClipSeq = seqAfter;
                        try
                        {
                            int win32Err;
                            int cvRes = UnicodeInjector.SendCtrlV(out win32Err);
                            lastPasteTick = _clock.ElapsedMilliseconds;
                            if (cvRes > 0)
                            {
                                Interlocked.Add(ref _okCount, frameCount);
                                ScheduleStatusRefresh(false);
                                // 留出 HIS 响应 Ctrl+V 读取剪贴板的时间，防止下一批过快覆盖
                                Thread.Sleep(110);
                            }
                            else if (cvRes == 0)
                            {
                                // 物理修饰键占用导致暂缓 Ctrl+V：立即无感降级为平滑逐字输入，绝不丢弃整块文本
                                InjectPacedWithAccounting(chunk, frameCount);
                            }
                            else
                            {
                                Interlocked.Add(ref _errCount, frameCount);
                                ScheduleStatusRefresh(true);
                                WarnUipiIfNeeded();
                            }
                        }
                        catch
                        {
                            Interlocked.Add(ref _errCount, frameCount);
                            ScheduleStatusRefresh(true);
                        }
                    }
                    else
                    {
                        if (!hasBackup)
                        {
                            backupText = null;
                            backupHadText = false;
                        }
                        // 剪贴板锁定、含图片/文件或粘贴冲突时无感降级为平滑逐字输入，绝不丢字不毁数据
                        InjectPacedWithAccounting(chunk, frameCount);
                    }
                }
                else
                {
                    if (hasBackup)
                    {
                        RestoreOrClearClipboard(ref hasBackup, ref backupHadText, ref backupText, lastClipSeq, 6);
                    }
                    InjectPacedWithAccounting(firstText, 1);
                }
            }

            if (hasBackup)
            {
                RestoreOrClearClipboard(ref hasBackup, ref backupHadText, ref backupText, lastClipSeq, 3);
            }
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

        private void ShowBalloon(string title, string text, ToolTipIcon icon)
        {
            if (this.IsDisposed || _stopping) return;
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
    $errMsg = "Airkey 翻译钩子初始化失败：" + $_.Exception.Message
    Write-Host "[ERROR] $errMsg" -ForegroundColor Red
    if ($modeArg -eq "--tray") {
        try {
            Add-Type -AssemblyName System.Windows.Forms -ErrorAction SilentlyContinue
            [System.Windows.Forms.MessageBox]::Show($errMsg, "Airkey 翻译钩子", [System.Windows.Forms.MessageBoxButtons]::OK, [System.Windows.Forms.MessageBoxIcon]::Error) | Out-Null
        } catch {}
    }
    exit 2
}

if ($modeArg -eq "--self-test") {
    $expectedInputSize = if ([IntPtr]::Size -eq 8) { 40 } else { 28 }
    $actualInputSize = [AirkeyHook.UnicodeInjector]::InputStructSize()
    if ($actualInputSize -ne $expectedInputSize) {
        throw "INPUT struct size mismatch: got $actualInputSize, expected $expectedInputSize"
    }

    $crcBytes = [System.Text.Encoding]::ASCII.GetBytes("123456789")
    $crc = [AirkeyHook.HookCodec]::Crc16Ccitt($crcBytes, 0, $crcBytes.Length)
    if ($crc -ne 0x29B1) {
        throw ("CRC16 mismatch: got 0x{0:X4}, expected 0x29B1" -f $crc)
    }

    $sample = "患者男，62岁；SpO₂ 98%，BMI 24.5 kg/m²。`n第一行`tTab对齐`nEmoji😀测试!"
    $encoded = [AirkeyHook.HookCodec]::EncodeFramePayload($sample)
    if ($encoded -notmatch '^[a-z2-7]+$') {
        throw "Base32 output contains invalid chars: $encoded"
    }

    $fsm = New-Object AirkeyHook.FrameStateMachine
    $completed = $null
    $sw = $fsm.OnKeyDown([AirkeyHook.FrameStateMachine]::VK_F19, 100, [ref]$completed)
    if (-not $sw) { throw "F19 was not swallowed" }
    $t = 105
    foreach ($ch in $encoded.ToCharArray()) {
        $vk = if ($ch -ge 'a' -and $ch -le 'z') { [uint32](0x41 + ([int]$ch - [int][char]'a')) } else { [uint32](0x32 + ([int]$ch - [int][char]'2')) }
        $sw = $fsm.OnKeyDown($vk, $t, [ref]$completed)
        if (-not $sw) { throw "Payload char '$ch' was not swallowed" }
        $t += 5
    }
    $sw = $fsm.OnKeyDown([AirkeyHook.FrameStateMachine]::VK_F20, $t, [ref]$completed)
    if (-not $sw -or $completed -ne $encoded) {
        throw "F20 did not complete expected payload"
    }

    $decoded = $null
    $err = $null
    $ok = [AirkeyHook.HookCodec]::TryDecodeFramePayload($completed, [ref]$decoded, [ref]$err)
    if (-not $ok -or $decoded -ne $sample) {
        throw "Decode failed: ok=$ok err=$err"
    }

    # 验证篡改 CRC 必被拦截
    $tampered = $encoded.Substring(0, $encoded.Length - 1) + $(if ($encoded.EndsWith("a")) { "b" } else { "a" })
    $badText = $null
    $badErr = $null
    if ([AirkeyHook.HookCodec]::TryDecodeFramePayload($tampered, [ref]$badText, [ref]$badErr)) {
        throw "Tampered payload should have failed CRC"
    }

    # 验证 Esc 与超时安全复位
    [void]$fsm.OnKeyDown([AirkeyHook.FrameStateMachine]::VK_F19, 1000, [ref]$completed)
    $escSw = $fsm.OnKeyDown([AirkeyHook.FrameStateMachine]::VK_ESCAPE, 1010, [ref]$completed)
    if ($escSw -or $fsm.IsReceiving) { throw "ESC did not release hook state" }
    [void]$fsm.OnKeyDown([AirkeyHook.FrameStateMachine]::VK_F19, 2000, [ref]$completed)
    $toSw = $fsm.OnKeyDown(0x41, 4000, [ref]$completed)
    if ($toSw -or $fsm.IsReceiving) { throw "Timeout did not reset hook state" }

    # 验证平滑节拍参数与剪贴板换行规范化
    if ([AirkeyHook.UnicodeInjector]::PACED_BATCH_INPUTS -ne 16) {
        throw "Unexpected PACED_BATCH_INPUTS"
    }
    $normClip = [AirkeyHook.UnicodeInjector]::NormalizeForClipboard("a`nb`r`nc`rd")
    if ($normClip -ne "a`r`nb`r`nc`r`nd") {
        throw "NormalizeForClipboard mismatch"
    }

    Write-Host ("[SELF-TEST OK] Airkey_Hook_Win.bat compiled, INPUT={0}B, CRC16=0x{1:X4}, paced/paste & safety valves OK" -f $actualInputSize, $crc) -ForegroundColor Green
    exit 0
}

$createdNew = $false
$mutex = New-Object System.Threading.Mutex($true, "Local\AirkeyHookTranslatorMutex", [ref]$createdNew)
if (-not $createdNew) {
    exit 0
}

try {
    [System.Windows.Forms.Application]::EnableVisualStyles()
    $form = New-Object AirkeyHook.HookTrayForm
    [System.Windows.Forms.Application]::Run($form)
} finally {
    $mutex.ReleaseMutex()
    $mutex.Dispose()
}
