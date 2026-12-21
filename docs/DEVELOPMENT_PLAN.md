# 架构设计与开发计划（双 Profile 固件 + 双向瞬发 + 跨平台翻译钩子）

> 文档状态：**阶段 1–3、阶段 A/B 与双向剪贴板 V2 十二倍扩容（`v4.12.0` / `feat/clipboard-v2`）已全部完成并通过云端三端 CI，进入阶段 4 完整真机端到端验收**  
> 更新日期：2026-12-21  
> 适用项目：`airkey-esp32-s3-zero`（Waveshare ESP32-S3-Zero + Android **Airkey v4.12.0**）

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
    PHONE["Android 手机 · Airkey v4.12.0\n(Orion M3 Expressive · 剪贴板 V2 384KiB + AI 分裂按钮 + 像素宠物)"]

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

### 3.1 USB Vendor Raw HID 帧格式（接口 1，64 字节固定报告，V1/V2 兼容）
- **PC → ESP32（`magic = 0xCA`）**：
  - `Byte 0`：`0xCA`
  - `Byte 1`：`cmd`（`0x01 START`，`0x02 DATA`，`0x03 END`，`0x04 CANCEL`，`0x10 PING`，`0x20 HELPER_HELLO` 租约心跳，`0x21 PASTE_ACK`）
  - `Byte 2`：`msg_id`
  - `Byte 3`：`START` 放 `flags`（bit0=`FLAG_DEFLATE` Raw Deflate RFC 1951），`DATA` 放 `payload_len`（0–58），`HELPER_HELLO` 放 `OS_CODE`（1=Win, 2=Mac），`PASTE_ACK` 放状态码（`0x00 OK`、`0x01 CRC`、`0x02 SEQ`、`0x03 CLIP`、`0x04 OK_MANUAL` 切窗防误贴）
  - `Byte 4–5`：`arg16`（小端 uint16：`START` 放总字节数低 16 位、`DATA` 放分片序号、`END` 放 `CRC-16/CCITT-FALSE`、`HELPER_HELLO` 放租约秒数上限 120s）
  - `Byte 6–7`：`START` 放总字节数高 16 位（32 位总长，V1 时为 0）；`HELPER_HELLO` 的 `Byte 6` 放协议版本（`2`=V2）
  - `Byte 6–63`：`DATA` 帧放最多 58 字节线上载荷（PSRAM 物理上限 `128 KiB`，无 PSRAM 自动回退 `32 KiB`，端到端压缩后明文上限 `384 KiB`）
- **ESP32 → PC 应答（`magic = 0xCB`）**：返回 `ACK_OK` / `OK_SENT` / `ERR_NO_PHONE` / `ERR_TOO_LARGE` / `ERR_CRC` / `ERR_SEQ` / `ERR_BUSY` / `ERR_BLE_FAIL` / `ERR_OLD_PHONE (0x08)`，`Byte 3` 附带状态位（bit4=固件 V2，bit5=手机 V2），帧尾 `Byte 60–63` 固定附带 `'V', 0x02, cap_kb_lo, cap_kb_hi`。
- **ESP32 → PC 瞬发粘贴推送（`magic = 0xCC`）**：`PUSH_START (0x01)`（`Byte 3` bit0=`autoPaste`、bit1=`FLAG_DEFLATE`；`Byte 4–7` 32 位线上长度）→ `PUSH_DATA (0x02)` → `PUSH_END (0x03)`（带 CRC16）；PC 助手解压、严格校验 UTF-8、写入剪贴板并比对首尾前台窗口：未切窗回 `0x00` 由 ESP32 触发 `Ctrl+V`/`Cmd+V`，已切窗回 `0x04` 跳过按键防误贴。

### 3.2 BLE 通道（Service `0x1234`，Preferred MTU=517）
- **`0x1235`（Write）**：`TEXT:`、`TEXTN:`（转义 `\n`/`\t`/`\\`，支持 2-in-Flight 流水线）、`KEY:`、`MOD:`、`UNI:`、`UMOD:2|4`、`SPEED:1..10`、`ASCII_ALT:0|1`、`KEY_ROLL:0|1`、`CLIP_CAP:2`（手机声明 V2 能力）、`PASTE_BEGIN/B64/END`（支持 `flags` bit1=`DEFLATE` 与按 MTU 动态分片）、`DEBUG`、`STOP`。
- **`0x1236`（Notify）**：`OK`、`OK:PASTED`、`OK:PASTED_MANUAL`、`OK:STOPPED`、`ERR:*`、`DBG:*`，以及订阅后经 `usb_keepalive_task` 15ms 节拍补发的 `STATUS:READY`、`STATUS:CAPS=TEXTN,HOOK,CLIP2=%u`、`STATUS:USB=0|1`、`STATUS:OS=WIN|MAC`、`STATUS:PASTE=0|1[,OS=*][,V=2]`（均兼容低 MTU=23 拆分）。
- **`0x1237`（Indicate 优先 / Notify 兼容）**：`0xC1` 10 字节头（`pkt[8]=flags`, `pkt[9]=len_byte2` 24 位总长）+ `0xC2` 按 `MTU - 7`（最高 505 B）分片推送至手机，手机端重组、CRC16 校验、流式 384 KiB 防炸弹解压与严格 UTF-8 解码入库。

### 3.3 跨平台纯键盘翻译钩子协议（Airkey Hook Protocol v1，`UMOD:4`）
- **适用范围**：`keyboard_only` 纯键盘固件、`bidirectional_hid` 固件与手机蓝牙直连 HID（`TypingEngine.kt`）全部统一实现。
- **线缆帧格式**：`[F19 (0x6E)] + Base32_NoPad(UTF-8 字节 || CRC16-CCITT-FALSE 2B 大端) + [F20 (0x6F)]`
  - 帧定界选用 `F19 / F20`（实测 macOS `HIToolbox/Events.h` 原生最高至 `kVK_F20 = 0x5A`，无 `F21..F24`；Windows 对应 `VK_F19 = 0x82`、`VK_F20 = 0x83`）；
  - Base32 字符表采用 RFC 4648 小写无填充 `"abcdefghijklmnopqrstuvwxyz234567"`（32 个无 Shift 键，全程不发修饰键、不做 CapsLock 反转，彻底避免应用内快捷键误触与中英文输入法干扰）；
  - 按 ≤ 48 UTF-8 字节在完整码点边界分帧，`\n` / `\t` 内嵌于 UTF-8 载荷由 PC 钩子分别转为物理 `Return` / `Tab`；
  - PC 钩子回调仅 O(1) 入队，由后台独立线程执行 Unicode 注入（Win：`SendInput(KEYEVENTF_UNICODE)` + `dwExtraInfo=0x414B484B` 防回环；Mac：`CGEventKeyboardSetUnicodeString` ≤ 16 `UniChar` 防代理对拆分 + `kCGEventSourceUserData=0x414B484B`），并内置 `Esc` 与 `1.5s` 超时安全阀防锁键。

---

## 4. 分阶段开发里程碑

- **阶段 1 · ESP32-S3-Zero 双 Profile 模块化固件、极速卡帧与剪贴板 V2**：[x] 已完成（最新 Commit `7bdd4cb` / Run `50782804196`）
  - 双 Profile 矩阵云端编译（`keyboard_only` + `bidirectional_hid`）+ 强制阻断构建的 GCC C99 ASan/UBSan 主机单测（`firmware/tests/test_protocol_core.c`），固件主逻辑已拆解为 `bridge.c` / `ble_gatt.c` / `usb_keyboard.c` / `raw_hid_clip.c` / `nvs_prefs.c` / `protocol_core.c` / `rgb_led.c`；
  - 1000Hz `tud_hid_report_complete_cb` USB 帧同步、10 档精确节奏表、`TEXTN:`、实验性 `KEY_ROLL`、Raw HID `0xCA/0xCC` 双向 V2 通道（128 KiB PSRAM 分级缓冲 + BLE `MTU=517` + 能力协商 + `PASTE_ACK_OK_MANUAL` 防误贴回执）、保守硬件 OS 识别、NVS 断电记忆、2 分钟夜间息灯（`rgb_led` 墙钟相位 + 边沿唤醒与 `portMAX_DELAY` 休眠）、GPIO0 下降沿中断唤醒、BLE 断连清环停打、急停防误报、低 MTU=23 无损 `DBG+:`/`DBG:END` 分片、`tud_mount/umount` KVM 瞬断重置与防 24.85 天 tick 回绕。
- **阶段 2 · Windows / macOS 单文件工具、剪贴板 V2 与翻译钩子**：[x] 已完成（最新 Commit `e2c355f` / Run `50782721079`）
  - 双向剪贴板助手：`tools/windows/Airkey_Clipboard_Win.bat`（V2 Raw Deflate 384 KiB + Zip Bomb 防护 + `GetForegroundWindow` 切窗防误贴 + `AboveNormal` 独立 STA 线程免死锁 + `Win+V`/云剪贴板隐私排除 + Overlapped I/O `GCHandle` 钉住 + 32×32 GDI+ 托盘图标）与 `tools/macos/Airkey_Clipboard_Mac.command`（V2 `zlib` 384 KiB + Zip Bomb 防护 + 零权限 `NSWorkspace` 前台 PID 防误贴 + IOKit `CFRetain/CFRelease` + 原生 Carbon `RegisterEventHotKey` 全局 `Control+Option+C` 热键 + 私有事件源修饰键保护 + 60–90s 大文本续租 + 非阻塞单实例锁）；
  - 纯键盘翻译钩子：`tools/windows/Airkey_Hook_Win.bat`（免管理员 `WH_KEYBOARD_LL` + 独立 STA 后台线程，托盘支持「平滑逐字 / 粘贴加速 (`Ctrl+V`)」互斥切换、物理修饰键冲突无感降级逐字、图片/文件非文本剪贴板保护、`Win+V` 排除标记与实时 `OK/丢帧` 提示）与 `tools/macos/Airkey_Hook_Mac.command`（`CGEventTap` + 自动辅助功能轮询 + 2s 休眠唤醒自恢复重建）；
  - 4 份极简离线模板（`scripts/offline_templates/*_Lite.*`）+ `scripts/gen_android_bootstrap_assets.py` + `scripts/extract_autodeploy_from_android.py`，纯 ASCII 离线引导包保持 **5.6–10.2 KB（68–117 行）**，全路径兼容含 `!` 目录，CI 直接从 Android `OutputSessionController.kt` 源码提取落盘命令在 `windows-latest` 与 `macos-latest` 仿真落盘并验证 V1+V2 压缩与防炸弹。
- **阶段 3 · Android Airkey（Orion Material 3 Expressive）客户端、双模式 AI、像素宠物与剪贴板 V2**：[x] 已完成（最新 Commit `6360d98` / Run `50783163634`）
  - 默认极简快速输入模式（持久化记忆，默认 8 档速度 + 默认开启 `ASCII_ALT`；极简草稿迁至独立 `AtomicFile` 解除 32,000 字截断）+ 可切 4 Tab 临床分块工作台（精简通用科室/通用模板 9 类标准文书、病程/评估/沟通/其他 4 栏目按日期时间轴、9 场景透明 AI 配置与手改冲突保护、Obsidian `.md` 导出）；
  - `ClipboardCodecV2` + `BoardBleManager` + `BoardBleProtocol`（MTU=517、384 KiB Raw Deflate、Zip Bomb 防护、严格 UTF-8、三端协商缺端升级提示、超限严禁静默降级打字、`OK:PASTED_MANUAL` 防误贴提示、收发实时进度条、2 MiB 历史总预算与 10 万字 `LazyColumn` 懒渲染）+ `SafStorageCoordinator` + `ClipboardIntentCoordinator` + 拆分的 `AiHttpTransport`/`AiPromptBuilder`/`AiResultParser`；11 组（75 项）纯 JVM 单测、`lintLite` 零错误强门禁与 R8 精简；
  - 全栈更名 Airkey，编码极简为 2 项（`Windows · GBK` + `通用 · 钩子翻译`），设置页二级分类精简、仅首次 Win/Mac 电脑适配向导与设置页角落**按日期开发摘要抽屉**（`DevlogDigestSheet.kt`）上线；
  - 新增纯只读观察的**底部悬浮药丸像素陪伴宠物**（`ui/pet/`：默认 `64×64` 像素蜡笔小新 + 可切 `32×32` 像素小橘猫，8 组工况联动动作、单次轻点顺序轮播台词与双行防截断气泡、手指拎起浮升 `56dp` 防拇指遮挡拖拽与松手弹性回落、`RESUMED` 生命周期与拖拽异常自动复位）；
  - 新增**手机 AI App 一键接力模式**（`clinical/ExternalAiRelay.kt` + `ExternalAiRelaySheets.kt`：与 DeepSeek API 直连双模式共存，零 API 携 9 场景临床上下文唤起 ChatGPT / Gemini / DeepSeek App / 豆包，支持后台非守护异步持久化防丢、剪贴板元数据去重防 Android 12–15 弹窗误读、JSON 预览卡展开与系统分享一键解析回填），并将全端 AI 入口统一升级为 **Material 3 分裂按钮**；补齐入院现病史一般情况与首程查体概括模板，当前已递增至 **`v4.12.0`（`versionCode 40067`）**。
- **阶段 4 · 端到端真机联调与验收**：[ ] 进行中（前序 `dfc2200` 固件已验证真机烧录与 macOS 握手；最新 `v4.12.0` 三端 V2 产物已拉回本机 `dist/` 并完成 SHA-256 校验，待重刷固件与装包实机验收）
  - 按 [STATUS.md](STATUS.md) 第 4 节与 [REQUIREMENTS.md](REQUIREMENTS.md) 第 4 节清单，在 ESP32-S3-Zero 真机、Android 手机、老旧 Windows（GBK / Beta UTF-8 / HIS）与 macOS 上完成全链路实机验收。

---

## 5. 已知技术风险与应对策略

| 风险点 | 原因 | 应对策略 |
| :--- | :--- | :--- |
| Windows Beta UTF-8 导致 GBK 全问号 `?` / 旧十六进制快捷键乱跳 | CP65001 不解析双字节 GBK Alt 码；Win Hex 的 `Alt+A~F` 会误触浏览器/Office 快捷键 | 彻底废弃十六进制模式，改用 **瞬发粘贴**（首选）或 **`UMOD:4` 纯键盘翻译钩子**（全程无修饰键零误触） |
| 老旧 Windows 离线部署中途卡顿或建文件繁琐 | 经典 Win32 记事本在高频灌字下易重绘阻塞，手敲 `copy con` 易出错 | 离线包保持 8.1–8.7 KB + Android 升级为「空白 `cmd` 两阶段免手敲落盘」（先发 12 行接收器停顿 3.2s 等 PowerShell 冷启动，再传 Base64 校验直接落盘「下载」并弹出资源管理器定位，兼容含 `!` 路径） |
| 目标电脑管控拦截第 2 个 USB 接口 | 极严端点管控仅放行纯标准键盘 | 严守 `keyboard_only` 单接口基线（仍完整支持 GBK 与纯键盘翻译钩子） |
| macOS 钩子需要辅助功能权限 | `CGEventTap` 拦截全局键码受系统 TCC 保护 | `Airkey_Hook_Mac.command` 首次自动弹窗并轮询授权，勾选终端后自动启动；双向剪贴板脚本（Vendor Raw HID）则免辅助功能权限 |
| Android 后台静默写剪贴板受限 | Android 10+ 隐私策略限制后台读写剪贴板 | 前台自动写入系统剪贴板 + 后台发带按 ID 传递的一键复制隐私通知 + App 收件箱保留 20 条原子持久化历史 |
