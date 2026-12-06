# 架构设计与开发计划（双 Profile 固件 + 双向瞬发 + 跨平台翻译钩子）

> 文档状态：**阶段 1–5 全部开发与云端 CI 验证已完成，待真机端到端验收**  
> 更新日期：2026-12-07  
> 适用项目：`airkey-esp32-s3-zero`（Waveshare ESP32-S3-Zero + Android **Airkey v4.3.0**）

---

## 1. 设计原则与边界约束

1. **严格隔离两套固件 Profile（不破坏纯单向安全基线）**：
   - **`keyboard_only`（纯单向标准键盘）**：仅枚举 1 个标准 `HID Keyboard Device`（单接口、零额外数据口），100% 维持医院内网单向录入边界，同时原生支持 `Windows · GBK` 与 `UMOD:4` 纯键盘翻译钩子协议。
   - **`bidirectional_hid`（个人电脑 / 经授权环境）**：使用独立 USB VID/PID `0x303A:0x4012`，扩展接口 1 为标准 `Vendor Raw HID 64B`（`UsagePage 0xFF00`，无 U 盘/MTP/串口）与 BLE `0x1237`，提供电脑→手机剪贴板回传与手机→电脑瞬发粘贴。
2. **标准协议、向下兼容、禁止隐蔽绕过**：
   - USB 侧全部归属标准 `HIDClass`，不采用任何试图绕过企业/医院端点防泄漏（DLP）管控的隐蔽信道手段；
   - BLE 侧独立扩展 `0x1237` 并保留 `0x1235/0x1236` 原协议与 `MAC_HEX` 兼容空操作，老版本 App 仍可平滑连接基础打字。

---

## 2. 总体架构

```mermaid
flowchart LR
    PC_CLIP["PC 双向剪贴板助手\n(Airkey_Clipboard_Win / Mac)"]
    PC_HOOK["PC 纯键盘翻译钩子\n(Airkey_Hook_Win / Mac)"]
    USB_RAW["USB 接口 1: Vendor Raw HID\n(64B 报文, 0xCA 回传 / 0xCC 瞬发粘贴)"]
    USB_KB["USB 接口 0: 标准 HID 键盘\n(GBK 十进制 / UMOD:4 F19..F20 钩子帧)"]
    ESP["Waveshare ESP32-S3-Zero\n(TinyUSB 1000Hz + 512KB PSRAM + NimBLE)"]
    BLE_DOWN["BLE 0x1237 Indicate/Notify\n(MTU 分片 + CRC16 剪贴板回传)"]
    BLE_UP["BLE 0x1235 Write / 0x1236 Status\n(TEXTN 2-in-Flight / PASTE_B64 / STOP)"]
    PHONE["Android 手机 · Airkey v4.3.0\n(Orion M3 Expressive · 临床分块 + 极简模式)"]

    PC_CLIP <-->|"0xCA 回传 / 0xCC 瞬发"| USB_RAW <--> ESP
    ESP -->|"0x1237 分片推送"| BLE_DOWN --> PHONE
    PHONE -->|"TEXTN / PASTE_B64 / STOP"| BLE_UP --> ESP
    ESP -->|"纯键盘 HID"| USB_KB --> PC_HOOK
```

### USB 设备枚举说明
- `keyboard_only`：仅枚举 1 个 `HID Keyboard Device`（无复合设备）。
- `bidirectional_hid`：枚举为 `USB Composite Device`（独立 PID `0x4012` 防 Windows 描述符缓存冲突），下挂接口 0（标准键盘）与接口 1（`HID-compliant vendor-defined device`），无 `USBSTOR` 磁盘、无 `WPD/MTP`、无 `COM` 串口。

---

## 3. 核心通信协议规范

### 3.1 USB Vendor Raw HID 帧格式（接口 1，64 字节固定报告）
- **PC → ESP32（`magic = 0xCA`）**：
  - `Byte 0`：`0xCA`
  - `Byte 1`：`cmd`（`0x01 START`，`0x02 DATA`，`0x03 END`，`0x04 CANCEL`，`0x10 PING`，`0x20 HELPER_HELLO` 租约心跳，`0x21 PASTE_ACK`）
  - `Byte 2`：`msg_id`
  - `Byte 3`：`payload_len`（0–58）或 `meta`（如 `OS_CODE: 1=Win, 2=Mac` / `PASTE_ACK` 状态码）
  - `Byte 4–5`：`arg16`（小端 uint16：`START` 放总字节数、`DATA` 放分片序号、`END` 放 `CRC-16/CCITT-FALSE`、`HELPER_HELLO` 放租约秒数）
  - `Byte 6–63`：最多 58 字节 UTF-8 载荷（单条上限 `32 KB`）
- **ESP32 → PC 应答（`magic = 0xCB`）**：返回 `ACK_OK` / `OK_SENT` / `ERR_NO_PHONE` / `ERR_TOO_LARGE` / `ERR_CRC` / `ERR_SEQ` / `ERR_BUSY` / `ERR_BLE_FAIL` 及状态标志位。
- **ESP32 → PC 瞬发粘贴推送（`magic = 0xCC`）**：`PUSH_START (0x01)` → `PUSH_DATA (0x02)` → `PUSH_END (0x03)`（带 CRC16）；PC 助手校验写入系统剪贴板并回 `PASTE_ACK (0x21)` 后，ESP32 硬件发送 4 步稳健 `Ctrl+V` / `Cmd+V`，绕过一切键盘编码。

### 3.2 BLE 通道（Service `0x1234`）
- **`0x1235`（Write）**：`TEXT:`、`TEXTN:`（转义 `\n`/`\t`/`\\`，支持 2-in-Flight 流水线）、`KEY:`、`MOD:`、`UNI:`、`UMOD:2|4`、`SPEED:1..10`、`ASCII_ALT:0|1`、`KEY_ROLL:0|1`、`PASTE_BEGIN/B64/END`、`DEBUG`、`STOP`。
- **`0x1236`（Notify）**：`OK`、`OK:PASTED`、`OK:STOPPED`、`ERR:*`、`DBG:*`，以及订阅后经 `usb_keepalive_task` 15ms 节拍补发的 `STATUS:READY`、`STATUS:CAPS=TEXTN,HOOK`、`STATUS:USB=0|1`、`STATUS:OS=WIN|MAC`、`STATUS:PASTE=0|1`。
- **`0x1237`（Indicate 优先 / Notify 兼容）**：ESP32 将 PC 剪贴板按协商 `MTU - 3` 分片推送至手机，手机端重组并校验 CRC16 后解码入库。

### 3.3 跨平台纯键盘翻译钩子协议（Airkey Hook Protocol v1，`UMOD:4`）
- **适用范围**：`keyboard_only` 纯键盘固件、`bidirectional_hid` 固件与手机蓝牙直连 HID（`TypingEngine.kt`）全部统一实现。
- **线缆帧格式**：`[F19 (0x6E)] + Base32_NoPad(UTF-8 字节 || CRC16-CCITT-FALSE 2B 大端) + [F20 (0x6F)]`
  - 帧定界选用 `F19 / F20`（实测 macOS `HIToolbox/Events.h` 原生最高至 `kVK_F20 = 0x5A`，无 `F21..F24`；Windows 对应 `VK_F19 = 0x82`、`VK_F20 = 0x83`）；
  - Base32 字符表采用 RFC 4648 小写无填充 `"abcdefghijklmnopqrstuvwxyz234567"`（32 个无 Shift 键，全程不发修饰键、不做 CapsLock 反转，彻底避免应用内快捷键误触与中英文输入法干扰）；
  - 按 ≤ 48 UTF-8 字节在完整码点边界分帧，`\n` / `\t` 内嵌于 UTF-8 载荷由 PC 钩子分别转为物理 `Return` / `Tab`；
  - PC 钩子回调仅 O(1) 入队，由后台独立线程执行 Unicode 注入（Win：`SendInput(KEYEVENTF_UNICODE)` + `dwExtraInfo=0x414B484B` 防回环；Mac：`CGEventKeyboardSetUnicodeString` ≤ 16 `UniChar` 防代理对拆分 + `kCGEventSourceUserData=0x414B484B`），并内置 `Esc` 与 `1.5s` 超时安全阀防锁键。

---

## 4. 分阶段开发里程碑

- **阶段 1 · ESP32-S3-Zero 双 Profile 固件与极速卡帧**：[x] 已完成
  - 双 Profile 矩阵云端编译（`keyboard_only` + `bidirectional_hid`）；
  - 1000Hz `tud_hid_report_complete_cb` USB 帧同步、10 档精确节奏表、`TEXTN:`、实验性 `KEY_ROLL`、Raw HID `0xCA/0xCC` 双向通道、保守硬件 OS 识别、NVS 断电记忆、2 分钟夜间息灯与初始 `STATUS` 节拍补发。
- **阶段 2 · Windows / macOS 单文件工具与翻译钩子**：[x] 已完成
  - 双向剪贴板助手：`tools/windows/Airkey_Clipboard_Win.bat`（Overlapped I/O `GCHandle` 钉住 + 32×32 GDI+ 托盘图标）与 `tools/macos/Airkey_Clipboard_Mac.command`（IOKit `CFRetain/CFRelease` + Shortcuts 快捷键）；
  - 纯键盘翻译钩子：`tools/windows/Airkey_Hook_Win.bat`（免管理员 `WH_KEYBOARD_LL`）与 `tools/macos/Airkey_Hook_Mac.command`（`CGEventTap` + 自动辅助功能轮询）；
  - 4 份极简离线模板（`scripts/offline_templates/*_Lite.*`）+ `scripts/gen_android_bootstrap_assets.py`，将纯 ASCII 离线引导包压缩至 **4.9–7.5 KB（60–89 行）**，全套通过 GitHub Actions `windows-latest` 与 `macos-latest` 解压编译及运行时实测。
- **阶段 3 · Android Airkey（Orion Material 3 Expressive）客户端**：[x] 已完成
  - 4 Tab 临床分块工作台（三层临床模板树、病程/评估/沟通/其他 4 栏目按日期时间轴、9 场景透明 AI 配置、Obsidian `.md` 导出）+ 持久化 3 Tab 极简模式；
  - `BoardBleManager` 串行队列 + `commandMutex` 差量配置同步与防抖 + 2-in-Flight 流水线 + `OutputSessionController` 瞬发粘贴优先与老电脑记事本 60ms 喘息离线部署；
  - 全栈更名 Airkey，编码极简为 2 项（`Windows · GBK` + `通用 · 钩子翻译`），设置页二级分类精简与仅首次 Win/Mac 电脑适配向导上线，当前版本 `v4.3.0`（`versionCode 40052`）。
- **阶段 4 · 端到端真机联调与验收**：[ ] 待真机实测
  - 按 [STATUS.md](STATUS.md) 第 4 节与 [REQUIREMENTS.md](REQUIREMENTS.md) 第 4 节清单，在 ESP32-S3-Zero 真机、Android 手机、老旧 Windows（GBK / Beta UTF-8）与 macOS 上完成全链路实机验收。

---

## 5. 已知技术风险与应对策略

| 风险点 | 原因 | 应对策略 |
| :--- | :--- | :--- |
| Windows Beta UTF-8 导致 GBK 全问号 `?` / 旧十六进制快捷键乱跳 | CP65001 不解析双字节 GBK Alt 码；Win Hex 的 `Alt+A~F` 会误触浏览器/Office 快捷键 | 彻底废弃十六进制模式，改用 **瞬发粘贴**（首选）或 **`UMOD:4` 纯键盘翻译钩子**（全程无修饰键零误触） |
| 老旧 Windows 记事本离线部署中途卡顿 | 经典 Win32 `Edit` 控件在高频大批量灌字及开启「自动换行」时易发生重绘队列阻塞 | 离线包通过极简模板瘦身 ~60%（7.5 KB / 89 行）+ `maxInFlight=1` 每 2 行 60ms 喘息 + 引导关闭「自动换行」或改用 `cmd copy con` |
| 目标电脑管控拦截第 2 个 USB 接口 | 极严端点管控仅放行纯标准键盘 | 严守 `keyboard_only` 单接口基线（仍完整支持 GBK 与纯键盘翻译钩子） |
| macOS 钩子需要辅助功能权限 | `CGEventTap` 拦截全局键码受系统 TCC 保护 | `Airkey_Hook_Mac.command` 首次自动弹窗并轮询授权，勾选终端后自动启动；双向剪贴板脚本（Vendor Raw HID）则免辅助功能权限 |
| Android 后台静默写剪贴板受限 | Android 10+ 隐私策略限制后台读写剪贴板 | 前台自动写入系统剪贴板 + 后台发带按 ID 传递的一键复制隐私通知 + App 收件箱保留 20 条原子持久化历史 |
