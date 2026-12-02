# PC 端双向剪贴板脚本使用说明（Windows 10/11 & macOS）

本目录提供**纯明文脚本、零第三方依赖、仅走 USB HID 传输**的电脑端剪贴板回传工具，配合刷入 `bidirectional_hid` 固件的 Waveshare ESP32-S3-Zero 与双向版 CareKey Lite Android App 使用。

> 前提：ESP32-S3-Zero 需刷入 `bidirectional_hid` 固件（USB VID/PID `0x303A:0x4012`，接口 0 标准键盘 + 接口 1 Vendor Raw HID `UsagePage 0xFF00`）。

---

## 一、Windows 10 / 11（纯 `.bat` + 系统自带 PowerShell，无需 `.exe`）

目录：`tools/windows/`

| 脚本文件 | 用途 |
| :--- | :--- |
| `start_tray_hotkeys.bat` | **推荐日常使用**：启动后台系统托盘助手，注册全局快捷键 |
| `send_clipboard_once.bat` | 单次发送当前剪贴板文字到手机后立即退出 |
| `check_device.bat` | 检测 ESP32-S3-Zero Raw HID 与手机蓝牙（`0x1237`）状态 |

### 默认全局快捷键（运行 `start_tray_hotkeys.bat` 后生效）
- **`Ctrl + Alt + S`**：将当前 Windows 剪贴板文字发送到手机；
- **`Ctrl + Alt + C`**：自动模拟 `Ctrl+C` 复制当前选中文字并立刻发送到手机；
- **右键系统托盘图标**：可随时开启/关闭「自动监听 `Ctrl+C` 实时推给手机」、手动发送、检测设备或退出；
- **双击托盘图标**：立即发送当前剪贴板。

> 注：如果某台电脑通过组策略将 PowerShell 锁定在 `ConstrainedLanguage` 模式，脚本会自动提示，此时可改用下方 `tools/web/clipboard-debug.html`（Chrome/Edge WebHID）。

---

## 二、macOS（纯系统 `python3` + `IOKit`，零第三方依赖）

目录：`tools/macos/`

> Vendor Raw HID (`UsagePage 0xFF00`) 在 macOS 下**不需要**「输入监控」权限，也不需要 U 盘/文件传输权限。

| 脚本文件 | 用途 |
| :--- | :--- |
| `send_clipboard.command` | 一键发送当前 macOS 剪贴板文字到手机，并弹右上角系统通知 |
| `watch_clipboard.command` | 实时监听剪贴板变化（按 `Cmd+C` 自动发给手机，按 `Ctrl+C` 退出） |
| `check_device.command` | 检测 ESP32-S3-Zero Raw HID 与手机蓝牙状态 |

### 为 macOS 绑定全局快捷键（30 秒配置，系统自带「快捷指令」）
1. 打开 macOS 自带的 **快捷指令（Shortcuts）** App，点右上角 `+` 新建快捷指令，命名为 `发剪贴板到手机`；
2. 右侧搜索并拖入操作：**运行 Shell 脚本（Run Shell Script）**；
3. 脚本内容填入（替换为你的实际路径）：
   ```bash
   python3 /你的路径/carekey-esp32-s3-zero/tools/macos/carekey_clip_mac.py --send
   ```
   - 如果想按一次快捷键直接把**当前选中文字**发给手机（无需先 `Cmd+C`），可把上面参数改为 `--copy-and-send`（首次需在「系统设置 → 隐私与安全性 → 辅助功能」勾选快捷指令）；
4. 点击右上角 ⓘ（快捷指令详情）→ 勾选 **用作快速操作** → 在 **添加键盘快捷键** 里录入顺手的组合键（例如 `Control + Option + S`）；
5. 此后在任意应用里按下 `Control + Option + S` 即可瞬间把文字传到手机剪贴板！

---

## 三、跨平台 WebHID 调试页（Chrome / Edge）

目录：`tools/web/`

- 因为浏览器安全要求，WebHID 不能用 `file://` 直接双击打开，需通过 `http://localhost` 或 `https://` 访问。
- 运行 `./tools/web/serve.sh` 后，在 Chrome/Edge 打开 `http://localhost:8765/clipboard-debug.html` 即可一键测试 `PING`、粘贴即发、读取剪贴板和查看通信日志。
