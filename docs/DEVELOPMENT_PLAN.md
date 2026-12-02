# 开发计划（单向验收 + 双向剪贴板回传扩展）

> 文档状态：**已确认方案，正在并行实施（待云端编译后统一真机联调）**  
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
- [ ] 新增 `firmware/sdkconfig.bidirectional_hid.defaults`（启用 `CONFIG_TINYUSB_HID_COUNT=2`）。
- [ ] 在 `firmware/main/bridge.c` 中通过编译宏 `ENABLE_BIDIRECTIONAL_HID`（默认 `0`）条件编译：
  - 注册 USB 接口 1（64B Generic IN/OUT HID）与独立 USB PID；
  - 实现 USB 帧接收重组、PSRAM 临时缓冲（32 KB 上限）、CRC16 校验与 USB IN 状态回执；
  - 在 BLE Service `0x1234` 下新增特征值 `0x1237`，实现动态 MTU 分片与节流发送；
  - 补充 WS2812 回传成功/手机未连接短脉冲灯效提示。
- [ ] 扩展 `.github/workflows/build-firmware.yml`：新增 `usb_profile` 参数（`keyboard_only` / `bidirectional_hid`，默认 `keyboard_only`），同时支持云端双版本一键编译与 SHA-256 校验。
- [ ] （可选备选）若目标电脑确需串口方案，后续再按需评估 `bidirectional_cdc` Profile。

### 阶段 2：Windows PC 端发送工具（按用户确认选型）
- [ ] **方案 A（推荐，日常体验最佳）：免安装单文件 Windows 热键托盘工具**
  - 按 `VID/PID + UsagePage 0xFF00` 自动发现 ESP32-S3，无需选串口号、无需联网；
  - 支持全局快捷键（默认如 `Ctrl+Alt+S`）一键发送当前 Windows 剪贴板文本；
  - 可选提供“自动监听剪贴板”开关（默认关闭，防误发密码/隐私内容）；
  - 系统托盘气泡提示发送成功 / 手机未连接 / 板子未插入；
  - 通过 GitHub Actions `windows-latest` 自动构建免安装单文件 `.exe` 与校验和。
- [ ] **方案 B（最轻量验证）：纯前端 WebHID 网页工具（`tools/pc-clipboard-webhid.html`）**
  - 供 Chrome/Edge 在 `https://`（如 GitHub Pages）或本地 `http://localhost` 打开使用（注：浏览器安全限制 WebHID 不支持 `file://` 直接打开）；
  - 支持点击连接设备、粘贴框 `Ctrl+V` 即发、一键读取剪贴板发送、状态日志显示，兼作跨平台（Windows/macOS）调试工具。

### 阶段 3：Android 手机端接收与写入剪贴板（按用户确认选型）
- [ ] **方案 A（推荐，双向合一）：扩展 CareKey Lite Android App**
  - 在 `BoardBleManager.kt` 中支持级联订阅 `0x1236`（原打字状态）与 `0x1237`（PC 剪贴板回传），互不干扰；
  - 实现 `0x1237` 分片重组与 CRC16 校验；
  - 收到完整文本后：
    - App 在前台时自动写入 Android 系统剪贴板（`ClipboardManager.setPrimaryClip`）并弹出提示；
    - 界面新增「来自电脑」收件卡片与最近历史列表（支持一键再复制、清空、或直接填入输入框编辑）；
    - App 在后台时发送带「一键复制」动作的系统通知（兼容国产 ROM 后台剪贴板限制）。
- [ ] **方案 B（临时验证备选）：Web Bluetooth 接收调试页**
  - 用于不改 APK 时的快速链路验证（注意当前固件为单 BLE 连接，测试时需先断开 CareKey App）。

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
   - 基于 CareKey Lite 源码扩展，迁入本仓库 `android/` 目录，通过 GitHub Actions 云端打包 APK；
   - 向下兼容单向固件（无 `0x1237` 时自动跳过订阅）；
   - 前台时自动写入 Android 系统剪贴板并更新收件卡片/历史；切到后台时发送带「一键复制」动作的系统通知（点击回前台完成写入，适配 Android 10+ 后台剪贴板限制）。
4. **推进节奏**：
   - 并行完成固件 `bidirectional_hid`、Windows `.bat` / macOS 脚本、WebHID 调试页与 CareKey Lite 双向 Android App，通过 GitHub Actions 完成云端编译验收，随后统一真机联调。
