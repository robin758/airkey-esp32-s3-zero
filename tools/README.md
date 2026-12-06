# PC 端单文件助手与纯键盘翻译钩子使用说明（Windows 10/11 & macOS）

本目录提供两套纯明文、零第三方依赖的单文件脚本，按你的使用环境二选一即可：

| 脚本类型 | 适用固件 / 连接方式 | 能力与特点 | Windows 单文件 | macOS 单文件 |
| :--- | :--- | :--- | :--- | :--- |
| **双向剪贴板助手（首选）** | `bidirectional_hid` 固件（`0x303A:0x4012`） | 手机→电脑 0.2s 瞬发粘贴（**彻底绕过编码**）+ 电脑→手机快捷键回传剪贴板 | `tools/windows/Airkey_Clipboard_Win.bat` | `tools/macos/Airkey_Clipboard_Mac.command` |
| **纯键盘翻译钩子（跨平台抗 UTF-8）** | **`keyboard_only` 纯键盘固件**、双向固件、手机蓝牙直连 HID 全部兼容 | 监听 `F19 + Base32(UTF-8+CRC16) + F20` 无修饰键帧并直接注入 Unicode：**无视 Windows GBK/UTF-8、无需切 macOS 十六进制输入法、零快捷键误触、免受中文输入法干扰** | `tools/windows/Airkey_Hook_Win.bat` | `tools/macos/Airkey_Hook_Mac.command` |

---

## 一、纯键盘翻译钩子（Win UTF-8 / macOS 免切输入法 / 纯键盘固件）

### 1. Windows 10 / 11：`tools/windows/Airkey_Hook_Win.bat`
- **零管理员权限、零第三方依赖**：纯明文 `.bat` 内嵌 PowerShell 5.1 + C# 5.0（`WH_KEYBOARD_LL` 低级键盘钩子 + 后台线程 `SendInput(KEYEVENTF_UNICODE)`）。
- **使用步骤**：
  1. 双击 **`Airkey_Hook_Win.bat`**，静默驻留右下角托盘（Airkey 青蓝键帽图标）；
  2. 手机 Airkey App 将中文输入模式切为 **「通用 · 钩子翻译（Win / Mac 零误触）」**；
  3. 无论 Windows 是否开启 Beta UTF-8、无论当前是中文还是英文输入法，均可直接在记事本 / 浏览器 / Word / HIS 零误触上屏（右键托盘可随时暂停、查看已翻译帧数统计或退出）。
- **防卡键安全阀**：随时按 `Esc` 或超过 1.5 秒无后续帧按键，钩子立即自动释放键盘并透传，绝不锁死键盘；CRC-16 校验未通过的残帧自动静默丢弃。
- **命令行自检**：`Airkey_Hook_Win.bat --self-test`

### 2. macOS：`tools/macos/Airkey_Hook_Mac.command`
- **零第三方依赖**：纯系统 `python3` + `ctypes` 调用原生 `CoreGraphics CGEventTap` + `CGEventKeyboardSetUnicodeString`（自动按 ≤16 `UniChar` 切分且不拆分 Emoji 代理对）。
- **使用步骤**：
  1. 在 Finder 直接双击 **`Airkey_Hook_Mac.command`**（或在终端运行）；
  2. **首次使用**按提示在 **「系统设置 → 隐私与安全性 → 辅助功能」** 勾选当前终端 App（勾选后窗口会自动检测到权限并立即启动监听）；
  3. 手机 Airkey App 切为 **「通用 · 钩子翻译（Win / Mac 零误触）」**，**无需切换 macOS「Unicode 十六进制输入法」**，保持日常简体拼音即可直接输出中英文、标点、换行与 Emoji；按 `Ctrl+C` 安全退出。
- **命令行自检**：`./tools/macos/Airkey_Hook_Mac.command --self-test`

---

## 二、双向剪贴板助手（`bidirectional_hid` 固件首选）

> 前提：ESP32-S3-Zero 已刷入 `bidirectional_hid` 固件，手机已安装 Airkey App 并连上蓝牙。仅走 USB Vendor Raw HID（`0x303A:0x4012`, `UsagePage 0xFF00`），无 U 盘/串口/网络。

### 1. Windows 10 / 11：`tools/windows/Airkey_Clipboard_Win.bat`
1. 直接双击 **`Airkey_Clipboard_Win.bat`**（无黑框，静默停靠在右下角系统托盘）；
2. 手机向电脑发送文字时，自动通过 Raw HID 写入剪贴板并硬件触发 `Ctrl+V` 整段秒出（无视系统编码）；
3. 在任意窗口选中文字按 **`Ctrl + Alt + C`** → 自动复制并直接发送到手机（无新选中时发送当前剪贴板）；
4. 右键托盘图标可点击「发送当前剪贴板」「检测 ESP32 与手机状态」「开启/暂停手机瞬发粘贴」或「退出」。

命令行可选参数：
- `Airkey_Clipboard_Win.bat --ping`：命令行检测板子与手机连接状态；
- `Airkey_Clipboard_Win.bat --once`：单次发送当前剪贴板后退出；
- `Airkey_Clipboard_Win.bat --self-test`：离线编译与协议自检。

### 2. macOS：`tools/macos/Airkey_Clipboard_Mac.command`
> Vendor Raw HID (`UsagePage 0xFF00`) 在 macOS 下**无需** U 盘权限，也**无需**「输入监控」权限。

#### 绑定全局快捷键 `Control + Option + C`（一次配置，30 秒完成）
1. 打开 macOS 自带的 **快捷指令（Shortcuts）** App，点右上角 `+` 新建快捷指令，命名为 `复制到手机`；
2. 点击右上角 **ⓘ（快捷指令详情）**：
   - 勾选 **用作快速操作**；
   - 在 **添加键盘快捷键** 里录入 **`Control + Option + C`**；
   - 勾选「接收」并选择 **文本**（或保留默认「任意」）；
3. 右侧搜索拖入操作 **运行 Shell 脚本（Run Shell Script）**：
   - 将「输入」设为 **快捷指令输入**；
   - 脚本内容只填这唯一一行（替换为你的实际路径）：
     ```bash
     "/你的路径/airkey-esp32-s3-zero/tools/macos/Airkey_Clipboard_Mac.command"
     ```
4. 以后在任意应用里选中文字按 **`Control + Option + C`**，立刻发送到手机并弹右上角通知！

#### 直接双击监听 / 调试
- 在 Finder 直接双击 **`Airkey_Clipboard_Mac.command`**，可自动监听手机瞬发粘贴并打开简洁测试菜单。

---

## 三、跨平台 WebHID 调试页（备用）

目录：`tools/web/`
- 运行 `./tools/web/serve.sh` 后，在 Chrome/Edge 打开 `http://localhost:8765/clipboard-debug.html` 可进行网页端测试。

---

## 四、无网 / 无 U 盘电脑离线部署（通过手机 App 键盘一键键入）

如果目标 Windows 或 macOS 电脑未联网且禁 U 盘，可直接用手机上的 **Airkey App** 通过 ESP32-S3-Zero 模拟键盘，将内置的 **4 个极简纯 ASCII 自校验引导脚本**（已较完整版瘦身约 60%，仅 4.9–7.5 KB / 60–89 行，且部署过程自带老电脑记事本防卡顿喘息；即使手机当前处于「钩子翻译」模式，部署期间也会自动切回明文 ASCII 并在结束后恢复）一键键入电脑：

1. 在电脑端将输入法切换为**英文状态（ABC）**：
   - **Windows**：打开空白记事本并**取消勾选「格式 → 自动换行」**（老旧电脑更推荐直接打开 `cmd` 运行 `copy con Desktop\Deploy_Airkey_Win.bat` 或 `Deploy_Airkey_Hook_Win.bat`，零界面重绘开销，打完按 `Ctrl+Z` 回车保存）；
   - **macOS（零手敲全自动）**：按 `Cmd + 空格` 搜「终端」打开一个**空白终端窗口**即可，**不用自己敲任何命令**（手机输出时会自动包入单引号 Heredoc、`mkdir -p ~/Downloads`、SHA-256 校验解包、`chmod +x`、删除临时 `Deploy_*` 文件并调用 `open -R` 弹出访达定位）；
2. 在手机 App 进入设置 → **「离线部署电脑脚本」**（或在编码设置底部点「一键部署翻译钩子脚本」），选择对应脚本：
   - `Deploy_Airkey_Win.bat`（约 7.5 KB / 89 行）→ 自动校验 SHA-256 还原极简离线版 `Airkey_Clipboard_Win.bat`
   - `Deploy_Airkey_Mac.command`（约 5.3 KB / 63 行）→ 自动落盘至 `~/Downloads/Airkey_Clipboard_Mac.command` 并弹访达定位
   - `Deploy_Airkey_Hook_Win.bat`（约 5.0 KB / 62 行）→ 自动校验 SHA-256 还原极简离线版 `Airkey_Hook_Win.bat`
   - `Deploy_Airkey_Hook_Mac.command`（约 4.9 KB / 60 行）→ 自动落盘至 `~/Downloads/Airkey_Hook_Mac.command` 并弹访达定位
3. 确认后有 **3 秒倒计时**，趁此将光标点入空白记事本（Win）或空白终端窗口（Mac），手机自动键入（可随时急停）；
4. **Windows** 键入完成后保存改名为 `.bat` 双击运行；**macOS** 键入完成后会自动校验落盘到「下载」文件夹并弹出访达高亮目标 `.command` 文件，直接双击即可启动（终端本地生成无隔离标记，不会触发「无法验证开发者」拦截）。
