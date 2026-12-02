# 开发计划（单向验收 + 双向剪贴板回传扩展）

> 文档状态：**阶段 1–3 开发与云端构建已完成，待阶段 0 & 4 真机联调**  
> 更新日期：2026-12-02  
> 适用项目：`carekey-esp32-s3-zero`（Waveshare ESP32-S3-Zero）

---

## 1. 设计原则与边界约束

在新增「Windows 复制文字 → ESP32-S3 → Android 手机」双向能力时，遵循以下两条硬性原则：

1. **严格隔离两套固件 Profile（不破坏现有单向基线）**：
   - **`keyboard_only`（默认构建）**：保持**纯单向标准 USB HID 键盘**（单接口，零新增数据口），100% 延续 [REQUIREMENTS.md](REQUIREMENTS.md) 与 [STATUS.md](STATUS.md) 的安全红线与医院内网单向录入边界。
   - **`bidirectional_hid`（显式开关构建）**：仅面向**个人 Windows 电脑或经明确授权的环境**，通过编译开关 / GitHub Actions 手动勾选开启，增加 `Vendor Raw HID` 回传通道与 BLE `0x1237` 特征值。
2. **标准协议、向下兼容、禁止隐蔽绕过**：
   - USB 侧采用标准 `HIDClass` 复合设备（`HID Keyboard + Vendor Raw HID`），不使用存储类（U 盘/MTP）、不占串口号，也不采用任何试图绕过企业/医院端点防泄漏（DLP）管控的隐蔽信道手段；
   - BLE 侧新增独立特征值 `0x1237`，**不改动 `0x1235 / 0x1236`**，保证未修改的原版 CareKey Lite / Clinical App 仍能正常连接打字，不会将回传文本误判为打字 ACK。

---

## 2. 总体架构（`bidirectional_hid` 模式）

```mermaid
flowchart LR
    PC["Windows 电脑剪贴板\n(热键小工具 / WebHID 网页)"]
    USB_OUT["USB 接口 1: Vendor Raw HID\n(64B 报文, UsagePage 0xFF00)"]
    ESP["Waveshare ESP32-S3-Zero\n(TinyUSB 复合设备 + PSRAM 缓冲 + NimBLE)"]
    USB_IN["USB 接口 0: 标准 HID 键盘\n(保持原单向打字不变)"]
    BLE_DOWN["BLE GATT 0x1237 Notify/Indicate\n(按 MTU 分片 + CRC16 校验)"]
    BLE_UP["BLE GATT 0x1235 Write / 0x1236 Status\n(原手机→电脑打字通道)"]
    PHONE["Android 手机\n(CareKey Lite 扩展版 / 接收端)"]

    PC -->|"UTF-8 分帧"| USB_OUT --> ESP
    ESP -->|"分片推送"| BLE_DOWN --> PHONE
    PHONE -->|"TEXT/KEY/STOP"| BLE_UP --> ESP
    ESP -->|"GBK / Alt+X / Hex"| USB_IN --> PC
```

### Windows 设备管理器视角说明
- `keyboard_only` 模式：仅枚举 1 个 `HID Keyboard Device`（无复合设备）。
- `bidirectional_hid` 模式：枚举为 `USB Composite Device`，下挂：
  - 接口 0：`HID Keyboard Device`（标准键盘）；
  - 接口 1：`HID-compliant vendor-defined device`（全部归属 `HIDClass`，与常见带宏/灯控的机械键盘结构一致；无 `USBSTOR` 磁盘、无 `WPD/MTP` 便携设备、无 `COM` 串口）。
- 两个模式使用**不同 USB PID**，避免同一台 Windows 电脑切换刷机后因描述符缓存导致无法重新枚举复合设备。

---

## 3. 通信协议草案（PC → ESP32 → 手机）

### 3.1 USB Vendor Raw HID 帧格式（接口 1，64 字节固定报告）
- `Report Size = 64 bytes`，同时兼容 Interrupt OUT（`WriteFile` / WebHID `sendReport`）与 Control `SET_REPORT`：
  - Byte 0：`magic = 0xCA`
  - Byte 1：`type`（`0x01 = START`，`0x02 = DATA`，`0x03 = END`，`0x04 = CANCEL`，`0x10 = PING/STATUS`）
  - Byte 2：`msg_id`（单调递增消息编号，区分多次复制）
  - Byte 3：`payload_len`（本包有效字节数，0–58）
  - Byte 4–5：`seq`（uint16 小端分包序号；`START` 包里放 `total_bytes`，`END` 包里放 `crc16`）
  - Byte 6–63：最多 58 字节 UTF-8 负载
- ESP32 → PC（Interrupt IN 64B 状态回执）：
  - 返回 `OK_SENT`（已推给手机）、`ERR_NO_PHONE`（手机未连接 BLE）、`ERR_TOO_LARGE`（超过单条上限，暂定 32 KB）、`ERR_CRC`（校验失败），让 PC 端能给出明确成功/失败提示。

### 3.2 BLE 剪贴板回传通道（Service `0x1234` → 新增特征值 `0x1237`）
- 特征 UUID：`00001237-0000-1000-8000-00805f9b34fb`（`READ | NOTIFY` 或 `INDICATE`）
- 分片策略：
  - ESP32 从 PSRAM 收到完整且 CRC16 校验通过的 UTF-8 文本后，按当前连接协商的 `MTU - 3`（Android 端已请求 `MTU = 247`，单包有效负载约 240 字节）分片推送；
  - 首包携带 `msg_id + total_len + crc16`，后续按序号推送原始 UTF-8 字节，手机端拼完并校验 CRC16 通过后再整体解码为字符串，杜绝半个汉字乱码或丢包。

---

## 4. 分阶段开发里程碑

### 阶段 0：硬件首刷与单向基线验收（前置验证）
- [ ] 使用现有已构建的 `keyboard_only` 固件完成 ESP32-S3-Zero 首刷与基础验收（灯色、macOS 十六进制、Windows GBK / NumLock / CapsLock / 急停，细项见 [STATUS.md](STATUS.md) 第 4 节）。
- [ ] 在目标 Windows 电脑上确认 USB 管控范围（验证当前禁用策略是否仅限存储/手机传输，以及是否放行 `Vendor HID`）。

### 阶段 1：ESP32-S3-Zero 双向固件开发（可选 Profile）
- [x] 新增 `firmware/sdkconfig.bidirectional_hid.defaults`（启用 `CONFIG_TINYUSB_HID_COUNT=2`）。
- [x] 在 `firmware/main/bridge.c` 中通过编译宏 `ENABLE_BIDIRECTIONAL_HID`（默认 `0`）条件编译：
  - 注册 USB 接口 1（64B Generic IN/OUT HID）与独立 USB PID（`0x303A:0x4012`）；
  - 实现 USB 帧接收重组、PSRAM 临时缓冲（32 KB 上限）、CRC-16/CCITT-FALSE 校验与 USB IN 状态回执；
  - 在 BLE Service `0x1234` 下新增特征值 `0x1237`，实现动态 MTU 分片与 `INDICATE` (`BLE_HS_EDONE`) / `NOTIFY` 发送；
  - 补充 WS2812 回传成功（亮白青双闪）/ 异常（紫红短闪）灯效提示。
- [x] 扩展 `.github/workflows/build-firmware.yml`：支持 `keyboard_only` / `bidirectional_hid` / `both` 矩阵云端一键编译与 SHA-256 校验（Run `46807579900` 全绿）。

### 阶段 2：Windows & macOS 单文件纯 HID 快捷键脚本（已按最终选型落地）
- [x] **Windows 10/11 唯一单文件**（`tools/windows/CareKey_Clipboard_Win.bat`）：
  - 纯明文 `.bat` 内嵌 PowerShell 5.1 + C# 5.0 调系统 `SetupAPI`/`hid.dll`/`RegisterHotKey`，零第三方依赖、无需 `.exe`；
  - 双击静默驻留系统托盘，仅注册高频快捷键 **`Ctrl+Alt+C`**（自动复制选中文字并发送到手机，无新选中时兜底发当前剪贴板）；右键托盘提供手动发送、设备检测与退出；
  - 已通过 GitHub Actions `windows-latest` 原生 `cmd.exe` + PowerShell 5.1 自检（Run `46810626738`）。
- [x] **macOS 唯一单文件**（`tools/macos/CareKey_Clipboard_Mac.command`）：
  - 内嵌纯系统 `python3` + `ctypes` 直调 `IOKit.framework`（零第三方库、Vendor HID 无需输入监控权限）；
  - 配合系统自带「快捷指令 Shortcuts」绑定 **`Control+Option+C`** 即可静默将选中文字发往手机并弹通知；Finder 直接双击进入检测与测试菜单；
  - 已通过本机与 GitHub Actions `macos-latest` 自检（Run `46810626738`）。
- [x] **跨平台 WebHID 调试页**（`tools/web/clipboard-debug.html` + `serve.sh`）：
  - 供 Chrome/Edge 在 `http://localhost` 或 `https://` 调试 `PING`、粘贴即发与收发日志。

### 阶段 3：Android 手机端接收、写入剪贴板与 2.0 液态磨玻璃 UI 重构
- [x] 迁入 `CareKey Lite` 源码至 `android/`，并新增 `.github/workflows/build-android.yml` 云端自动编译 `CareKey-Lite-Bidirectional-v4.0-test30-lite10-glass.apk`（Run `46813763204` 通过）。
- [x] 在 `BoardBleManager.kt` 中实现级联订阅 `0x1236` → `0x1237`（优先 Indicate，连单向固件自动兼容降级，适配 Android 9–14），并支持**运行时动态订阅/退订 BLE `0x1237`**（关开关即写 `DISABLE_NOTIFICATION_VALUE`，不断连蓝牙且电脑端即时感知）。
- [x] 新增全局单例 `PcClipboardStore.kt` 与 `InpatientApplication.kt` 前后台感知：
  - 实现 `0x1237` 分片重组、CRC-16/CCITT-FALSE 校验与最近 20 条持久化历史；
  - 前台按独立开关自动写入 Android 系统剪贴板，后台发送带「一键复制」动作的高优先级通知（兼容 Android 10+ 限制）。
- [x] **CareKey Lite 2.0 液态磨玻璃 UI 全面重构**（Commit `328c092`）：
  - 默认 **Morning Mist Liquid Glass（晨雾白液态磨玻璃）** + 支持一键切换「曜石黑 / 跟随系统」，含 `AmbientGlassBackgroundView` 多色弥散光晕底幕（Android 12+ `RenderEffect` 硬件加速模糊）、半透明折射描边卡片与 13 枚统一线性矢量图标；
  - 顶部 56dp 双悬浮药丸 + 大面积输入卡（内联横向常用语胶囊条）+ 发送中动态变形进度/急停条 + 底部悬浮双 Tab 液态玻璃导航胶囊（「输入」/「收件箱」）；
  - 底部毛玻璃设置抽屉（Android 12+ `FLAG_BLUR_BEHIND` 实时高斯虚化），整合 2×2 模式芯片组、速度滑杆、BLE `0x1237` 开关、自动写入剪贴板开关与主题切换；
  - 重构设备连接页为圆角磨玻璃卡片列表，支持 3 档 RSSI 信号格数与 `ESP32 终端` / `直连电脑` 类型徽章。

### 阶段 4：端到端联调、验收与二期键盘优化
- [ ] **端到端验收清单**：
  1. `keyboard_only` 默认构建零回归（单接口 HID、双 App 打字完全不受影响）；
  2. `bidirectional_hid` 模式下，Windows 端单句中文、中英数符号混排、5 KB 长文、多行换行、Emoji 回传至安卓手机**零丢字、零乱码**；
  3. 手机断开 BLE 时在 Windows 触发发送，PC 端准确收到「手机未连接」提示且板子不卡死；
  4. 手机正在向 Windows 打字期间与回传功能交替切换，USB HID 键盘与 BLE 均无死锁或卡键；
  5. 拔插 ESP32-S3 或手机断线重连后，双向通道自动恢复。
- [ ] **原二期键盘增强项（按优先级顺延至双向跑通后）**：夜间空闲自动息灯、NVS 断电记忆、空闲双击 `BOOT` 切换 `ASCII_ALT`、BLE 配对绑定防误连。

---

## 5. 已知技术风险与应对策略

| 风险点 | 原因 | 应对策略 |
| :--- | :--- | :--- |
| 目标 Windows 拦截第 2 个接口 | 若电脑启用了极严端点管控（仅允许纯 Boot 键盘或按 VID/PID 白名单），`Vendor HID` 或 `USB Composite Device` 可能被禁用 | 阶段 0 先确认策略类型；若是个人/已授权电脑，在策略中放行对应 VID/PID；若受单位管控，严守纯单向 `keyboard_only` 基线 |
| Windows 缓存旧 USB 描述符 | 同 VID/PID/序列号从单接口切到双接口时，Windows 可能不刷新驱动绑定 | `bidirectional_hid` 模式使用独立 USB PID |
| WebHID 本地 `file://` 不可用 | Chrome/Edge 要求 WebHID 运行在安全上下文（`https://` 或 `localhost`） | 日常使用优先推荐免安装单文件桌面热键工具；WebHID 通过 GitHub Pages 或本地 `localhost` 运行 |
| Android 后台静默写剪贴板受限 | Android 10+ 及国产定制系统对后台读写剪贴板有隐私拦截 | 前台自动写入系统剪贴板 + 后台发带「一键复制」按钮的系统通知 + App 内保留收件历史 |
| 长文本 BLE 丢包/乱码 | BLE 单包 MTU 有限，直接裸发 UTF-8 易截断多字节汉字或打满 NimBLE 缓冲 | 帧头 + 序号 + 全文 CRC16 校验 + 节流/Indicate 确认，全部收齐校验通过后再解码 |

---

## 6. 已确认选型与落地约束（2026-12-02 确认）

1. **目标电脑与权限环境**：
   - Windows 10/11 与 macOS 均仅放行 USB HID 传输（禁用 U 盘/手机文件传输），不额外装驱动、不下载未知 `.exe`；
   - Windows 10/11 使用纯明文 `.bat` + 系统内置 PowerShell（内联 Win32 `SetupAPI`/`hid.dll`/`RegisterHotKey`）实现快捷键操作；
   - macOS 使用系统自带 `python3` + `ctypes` 直调 `IOKit.framework`（零第三方依赖）+ `.command` 脚本（可配合「快捷指令 Shortcuts」绑定全局快捷键，也支持剪贴板自动监听模式）；
   - 另附单文件 WebHID 调试页供跨平台联调。
2. **USB 设备标识与帧协议**：
   - `keyboard_only`（默认构建）：单接口标准 HID 键盘，不改变既有 VID/PID 与描述符；
   - `bidirectional_hid`（显式开关构建）：独立 USB VID/PID `0x303A:0x4012`（`HID Keyboard 接口 0` + `Vendor Raw HID 64B 接口 1, UsagePage 0xFF00, 无 Report ID`），单条剪贴板上限 `32 KB`，校验采用 `CRC-16/CCITT-FALSE`（多项式 `0x1021`，初值 `0xFFFF`）；
   - BLE Service `0x1234` 新增 `0x1237`（`READ | NOTIFY | INDICATE`，Android 端优先订阅 `INDICATE` 逐包确认零丢包，兼容 `NOTIFY`）。
3. **Android 端选型与行为**：
   - 基于 CareKey Lite 源码扩展并重构为 **2.0 液态磨玻璃 UI**（默认晨雾白浅色，支持曜石黑/跟随系统），迁入本仓库 `android/` 目录，通过 GitHub Actions 云端打包 APK；
   - 向下兼容单向固件（无 `0x1237` 时自动跳过订阅），并在底部毛玻璃设置抽屉内提供实时同步取消/恢复 BLE `0x1237` 订阅的总开关与独立的自动写剪贴板开关；
   - 前台按开关自动写入 Android 系统剪贴板并同步更新主界面预览与独立收件箱；切到后台时发送带「一键复制」动作的系统通知（点击回前台完成写入，适配 Android 10+ 后台剪贴板限制）。
4. **推进节奏**：
   - 并行完成固件 `bidirectional_hid`、Windows `.bat` / macOS 脚本、WebHID 调试页与 CareKey Lite 双向 Android App，通过 GitHub Actions 完成云端编译验收，随后统一真机联调。
