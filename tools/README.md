# PC 端双向剪贴板单文件脚本使用说明（Windows 10/11 & macOS）

Windows 和 macOS 各自**只需拷贝唯一 1 个自包含脚本**，纯明文代码、零第三方依赖、仅走 USB Vendor Raw HID（`0x303A:0x4012`, `UsagePage 0xFF00`）。

> 前提：ESP32-S3-Zero 已刷入 `bidirectional_hid` 固件，手机已安装双向版 CareKey Lite App 并连上蓝牙。

---

## 一、Windows 10 / 11：唯一单文件 `tools/windows/CareKey_Clipboard_Win.bat`

1. 直接双击 **`CareKey_Clipboard_Win.bat`**（无黑框，静默停靠在右下角系统托盘）；
2. 在任意窗口选中文字，按 **`Ctrl + Alt + C`** → 自动复制并直接发送到手机（若没新选中文字，则发送当前剪贴板已有内容）；
3. 右键右下角托盘图标可点击「发送当前剪贴板」「检测 ESP32 与手机状态」或「退出」。

命令行可选参数：
- `CareKey_Clipboard_Win.bat --ping`：命令行检测板子与手机连接状态；
- `CareKey_Clipboard_Win.bat --once`：单次发送当前剪贴板后退出。

---

## 二、macOS：唯一单文件 `tools/macos/CareKey_Clipboard_Mac.command`

> Vendor Raw HID (`UsagePage 0xFF00`) 在 macOS 下**无需** U 盘权限，也**无需**「输入监控」权限。

### 绑定全局快捷键 `Control + Option + C`（一次配置，30 秒完成）
1. 打开 macOS 自带的 **快捷指令（Shortcuts）** App，点右上角 `+` 新建快捷指令，命名为 `复制到手机`；
2. 点击右上角 **ⓘ（快捷指令详情）**：
   - 勾选 **用作快速操作**；
   - 在 **添加键盘快捷键** 里录入 **`Control + Option + C`**；
   - 勾选「接收」并选择 **文本**（或保留默认「任意」）；
3. 右侧搜索拖入操作 **运行 Shell 脚本（Run Shell Script）**：
   - 将「输入」设为 **快捷指令输入**（选中文字时直接传给脚本，连辅助功能模拟按键权限都不需要！）；
   - 脚本内容只填这唯一一行（替换为你的实际路径）：
     ```bash
     "/你的路径/carekey-esp32-s3-zero/tools/macos/CareKey_Clipboard_Mac.command"
     ```
4. 以后在任意应用里选中文字按 **`Control + Option + C`**，立刻发送到手机并弹右上角通知！

### 直接双击调试
- 在 Finder 直接双击 **`CareKey_Clipboard_Mac.command`**，会自动检测板子与手机连接状态，并打开简洁菜单（可一键测试发剪贴板、或临时开启 `Cmd+C` 自动监听）。

---

## 三、跨平台 WebHID 调试页（备用）

目录：`tools/web/`
- 运行 `./tools/web/serve.sh` 后，在 Chrome/Edge 打开 `http://localhost:8765/clipboard-debug.html` 可进行网页端测试。
