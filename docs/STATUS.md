# 项目进度与 AI 交接快照（Status & Handoff）

> 更新日期：2026-12-02  
> 公开仓库：`https://github.com/robin758/carekey-esp32-s3-zero`  
> 当前基线 Commit：`328c092`（`main` 分支）  
> 详细演进与踩坑复盘见 [DEVLOG.md](DEVLOG.md)  
> 最近一次云端构建全绿：
> - 固件双 Profile（ESP-IDF `v5.2.2`）：Actions Run `46807579900`（`keyboard_only` 1m50s + `bidirectional_hid` 1m58s）
> - CareKey Lite 2.0 液态磨玻璃 APK（Gradle 8.4 / JDK 17）：Actions Run `46813763204`（1m41s）
> - PC 端单文件脚本校验（Win `cmd` + PS 5.1 + macOS IOKit + WebHID）：Actions Run `46810626738`

---

## 1. 目标与边界

- **硬件**：**Waveshare ESP32-S3-Zero**（标准版 `ESP32-S3FH4R2`，4MB Flash + 2MB Quad PSRAM）。
- **双 Profile 隔离架构**：
  1. **`keyboard_only`（纯单向标准键盘）**：仅枚举 1 个标准 `HID Keyboard Device`，保持原单向安全边界。
  2. **`bidirectional_hid`（双向剪贴板回传，仅用于个人电脑或经授权环境）**：使用独立 USB VID/PID `0x303A:0x4012`，枚举为 `HID Keyboard (接口 0)` + `Vendor Raw HID 64B (接口 1, UsagePage 0xFF00)`（无 U 盘/MTP/串口），BLE `0x1234` 新增 `0x1237`（优先 Indicate，兼容 Notify），实现「Windows 10/11 & macOS 剪贴板 → ESP32-S3-Zero → Android 手机」回传。
- **硬性红线**：公开仓库严禁写入个人真实邮箱、本机绝对路径、Token、密码或真实患者信息（本地 git 保持 GitHub noreply 邮箱）。

---

## 2. 已完成工作清单

- [x] **单向键盘基线（P0 + P1）**：GBK 汉字表 + macOS 十六进制模式、空格修复、HID 互斥锁与超时看门狗、物理 `BOOT` + BLE `STOP` 彻底急停、拔插重置 `NumLock/CapsLock`、`CapsLock` 自动大小写补偿、断线残片清理、MAC 后 4 位蓝牙后缀、`GPIO21` WS2812 RGB 状态灯。
- [x] **ESP32-S3-Zero 双向 HID 固件（`ENABLE_BIDIRECTIONAL_HID=1`）**：
  - `firmware/sdkconfig.bidirectional_hid.defaults`（`CONFIG_TINYUSB_HID_COUNT=2`）；
  - `firmware/main/bridge.c` 实现双接口 TinyUSB 描述符（独立 PID `0x4012`）、64B Raw HID 帧解析（`START/DATA/END/CANCEL/PING` + CRC-16/CCITT-FALSE，上限 32 KB）、PSRAM 缓冲、`clip_tx_task` 按协商 MTU 分片并通过 `0x1237` Indicate (`BLE_HS_EDONE`) / Notify 推送至手机，以及亮白青双闪回传成功灯效；
  - `.github/workflows/build-firmware.yml` 支持双 Profile 矩阵自动构建与 `workflow_dispatch` 单选/双选。
- [x] **Windows 10/11 与 macOS 单文件零依赖 HID 快捷键脚本 + WebHID 调试页（`tools/`）**：
  - `tools/windows/CareKey_Clipboard_Win.bat`：唯一自包含单文件（纯明文 `.bat` 内嵌 PowerShell 5.1 + C# 5.0 调 `SetupAPI`/`hid.dll`/`RegisterHotKey`），双击静默驻留托盘，仅注册 `Ctrl+Alt+C` 一键复制并发送（无新选中时兜底发已有剪贴板）；
  - `tools/macos/CareKey_Clipboard_Mac.command`：唯一自包含单文件（内嵌纯系统 `python3` + `ctypes` 调 `IOKit.framework`，无需第三方库与输入监控权限），在自带「快捷指令」里绑定 `Control+Option+C` 即静默复制并发送，Finder 直接双击则打开检测/测试菜单；
  - `tools/web/clipboard-debug.html` + `serve.sh`：Chrome/Edge WebHID 调试台。
- [x] **CareKey Lite 2.0 液态磨玻璃 Android App（`android/` + 云端打包）**：
  - 全面重构为 **Morning Mist Liquid Glass（晨雾白液态磨玻璃，支持深色/跟随系统一键切换）**，含弥散光晕底幕（Android 12+ `RenderEffect` 模糊）、毛玻璃底部设置抽屉、动态变形进度/急停控制条、内联常用语胶囊条、独立剪贴板收件箱与卡片式信号格数连接页；
  - `BoardBleManager.kt` 实现 `0x1236` → `0x1237` 级联 CCCD 订阅与**运行时动态取消/恢复 `0x1237` 订阅开关**（连单向固件自动兼容降级，兼容 Android 9–14）；
  - `PcClipboardStore.kt` 实现 CRC-16 重组、最近 20 条持久化历史、独立「自动写入手机剪贴板」开关与后台通知「一键复制」，由 `.github/workflows/build-android.yml` 云端自动打出 `CareKey-Lite-Bidirectional-v4.0-test30-lite10-glass.apk`。

---

## 3. 当前验证状态（严禁虚报）

- **已验证（编译与自动化脚本自检）**：
  - GitHub Actions `espressif/idf:v5.2.2` 双 Profile 固件编译通过（Run `46807579900`），本地拉取后 `SHA256SUMS.txt` 全部 `OK`；
  - GitHub Actions `ubuntu-latest` CareKey Lite 双向 APK 编译通过（Run `46808067569`），本地拉取后 `SHA256SUMS.txt` 校验 `OK`；
  - GitHub Actions `windows-latest`（原生 `cmd.exe` 运行 `CareKey_Clipboard_Win.bat --self-test`，PowerShell 5.1 内联 C# 5.0 编译 + CRC16）与 `macos-latest`（`CareKey_Clipboard_Mac.command --self-test` + WebHID HTML CRC16）全部通过（Run `46810626738`）；
  - 本机 macOS 手动验证系统自带「Unicode 十六进制输入」`Option + 533b` 输出「医」。
- **尚未验证（待真机实测）**：
  - **尚未在 ESP32-S3-Zero 真机上烧录 `keyboard_only` 或 `bidirectional_hid` 固件并完成实机联调**；
  - 尚未在真实 Windows 10/11、macOS 与 Android 手机之间完成端到端双向剪贴板传输及 Windows HIS 文本框实测。

---

## 4. 下一步真机联调验收清单

1. **刷机与装 App**：
   - 将 `ESP32-S3-Zero-zero_4mb-bidirectional_hid-merged.bin`（单份固件即完整包含单向打字 + 双向剪贴板）通过 `https://espressif.github.io/esptool-js/` 从偏移 `0x0` 刷入板子；
   - 在 Android 手机安装 `CareKey-Lite-Bidirectional-v4.0-test30-lite10-glass.apk`，检查晨雾白磨玻璃与曜石黑深色渲染效果，连接板子后确认顶部药丸显示 `ESP32-XXXX · 双向`，并实测设置抽屉中关闭/开启 `0x1237` 开关是否实时同步给电脑端。
2. **单向打字验证（手机 → 电脑）**：
   - 验证 RGB 灯色（若红绿反色在 Actions 选 `rgb_order = grb` 重编）；
   - macOS 切「Unicode 十六进制输入」+ App 选「十六进制」测试中英数混排与急停；
   - Windows 10/11（记事本 / Word / HIS）测试 GBK 模式、`NumLock`/`CapsLock` 自动适配及中文输入法干扰（需要时试 `ascii_alt_in_gbk=true`）。
3. **双向剪贴板验证（电脑 → 手机）**：
   - Windows 双击 `tools/windows/CareKey_Clipboard_Win.bat` 启动托盘，右键检测状态后选中文字按 `Ctrl+Alt+C` 实测一键复制并发送到手机；
   - macOS 双击 `tools/macos/CareKey_Clipboard_Mac.command` 检测设备，或通过「快捷指令」绑定 `Control+Option+C` 实测纯 HID 回传（含中文、多行、5 KB 长文、Emoji、前台自动写剪贴板、切后台点通知复制）；
   - 验证断线/未连手机时错误提示准确、打字与剪贴板回传交替无卡死。
