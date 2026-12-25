# 架构设计与开发计划（双 Profile 固件 + 双向瞬发 + 跨平台翻译钩子）

> 文档状态：**阶段 1–3 与 `v4.13.0`–`v4.17.1` 满速/瘦身/全栈审阅加固/固定签名正式版/BLE 5.0 2M PHY 极速流式 Notify 传图与 `Win+Shift+S` 自动发图均已合入 `main` 并通过云端 CI，双机旧版烧录与 Mac/旧 Win10 主流程已实机通过，`Airkey-B156` 已完成 `v4.17.1` 极速双向固件烧录与回读校验（待拔插联调实测，`Airkey-C07E` 待按需补刷）**  
> 更新日期：2026-12-25  
> 适用项目：`airkey-esp32-s3-zero`（Waveshare ESP32-S3-Zero + Android **Airkey v4.17.1 / versionCode 40077**；协议 `Clip-V2 / Hook-V3 / Deploy-V3` + `AKIMG` 高清图片分卷）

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
    PC_CLIP["PC 双向剪贴板助手（默认首选）\n(Airkey_Clipboard_Win / Mac · Clip-V2)"]
    PC_HOOK["PC 纯键盘翻译钩子（兜底备用）\n(Airkey_Hook_Win / Mac · Hook-V3)"]
    USB_RAW["USB 接口 1: Vendor Raw HID\n(64B 报文, 0xCA 回传 / 0xCC 瞬发粘贴)"]
    USB_KB["USB 接口 0: 标准 HID 键盘\n(GBK 10档滚键 / UMOD:4 Hook-V3 双键和弦)"]
    ESP["Waveshare ESP32-S3-Zero\n(TinyUSB 1000Hz + 128KB PSRAM + NimBLE)"]
    BLE_DOWN["BLE 0x1237 Indicate/Notify\n(MTU 517 分片 + CRC16 剪贴板回传)"]
    BLE_UP["BLE 0x1235 Write / 0x1236 Status\n(TEXTN / HOOKB / PASTE_B64 / STOP)"]
    PHONE["Android 手机 · Airkey v4.17.1\n(固定签名 · BLE 2M PHY 极速 Notify + Win+Shift+S 自动传图 + Deploy-V3)"]

    PC_CLIP <-->|"0xCA 回传 / 0xCC 瞬发"| USB_RAW <--> ESP
    ESP -->|"0x1237 分片推送"| BLE_DOWN --> PHONE
    PHONE -->|"TEXTN / HOOKB / PASTE_B64 / STOP"| BLE_UP --> ESP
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
- **`0x1235`（Write）**：`TEXT:`、`TEXTN:`（转义 `\n`/`\t`/`\\`，支持 2-in-Flight 流水线）、`HOOKB:<base64>`（Hook V3 Raw Deflate 二进制帧透传）、`KEY:`、`MOD:`、`UNI:`、`UMOD:2|4`、`SPEED:1..10`、`ASCII_ALT:0|1`、`KEY_ROLL:0|1`、`CLIP_CAP:2`（手机声明 V2 能力）、`PASTE_BEGIN/B64/END`（支持 `flags` bit1=`DEFLATE` 与按 MTU 动态分片）、`DEBUG`、`STOP`。
- **`0x1236`（Notify）**：`OK`、`OK:PASTED`、`OK:PASTED_MANUAL`、`OK:STOPPED`、`ERR:*`、`DBG:*`，以及订阅后经 `usb_keepalive_task` 15ms 节拍补发的 `STATUS:READY`、`STATUS:FW=X.Y.Z`、`STATUS:CAPS=TEXTN,HOOK3,HOOKB...`、`STATUS:CLIP2=%u`、`STATUS:USB=0|1`、`STATUS:OS=WIN|MAC`、`STATUS:PASTE=0|1[,OS=*][,V=2]`（均兼容低 MTU=23 拆分）。
- **`0x1237`（极速流式 Notify 优先 / Indicate 兼容，`v4.17.0` 叠加 BLE 5.0 2M PHY + 251B DLE + 7.5–15ms 低延迟连接间隔）**：`0xC1` 10 字节头（`pkt[8]=flags`, `pkt[9]=len_byte2` 24 位总长）+ `0xC2` 按 `MTU - 7`（最高 505 B）流式推送至手机，手机端重组、CRC16 校验：若 `flags=0` 且载荷以 18 字节 `\xffAKIMG\x01` 开头则路由至 **`ClipboardImageCodec.ImagePartAssembler`**（按 1–6 卷重组完整 JPEG、校验整图 CRC-16 与 SOI/EOI 并以 `AtomicFile` 落盘，60s 超时自清，独立 12 MiB 图片预算）；其余走文本流式 384 KiB 防炸弹解压与严格 UTF-8 解码入库。

### 3.2.1 `AKIMG` 电脑剪贴板高清图片智能快传分卷协议（`v4.16.0`–`v4.17.0`）
- **帧封装与向下兼容**：固件 `raw_hid_clip.c` 对 `0xCA` 载荷（`flags=0`，≤128 KiB）按不透明二进制字节转发并校整卷 CRC-16。因合法 UTF-8 文本数学上绝不可能以字节 `0xFF` 开头，上层在每卷头部封装 18 字节固定帧头 `\xffAKIMG\x01` + `imgId(2B)` + `partIdx(1B)` + `partCount(1..6, 1B)` + `width(2B)` + `height(2B)` + `totalCrc16(2B)` + JPEG 分片（单卷有效载荷 ≤`120 KiB`，总图最高 ~`720 KiB`），既兼容已刷 `v4.15.0` 开发板，刷入 `v4.17.0` 双向固件后更可跑满 **BLE 5.0 2M PHY + 251B DLE + 极速流式 Notify** 通道。
- **零选项智能快传高清梯级**：PC 端（Win 原生 Win32 `PNG`/`CF_DIB (BI_BITFIELDS)`/`CF_BITMAP` + `System.Drawing` 白底双三次缩放 / Mac 原生 `NSPasteboard` + `/usr/bin/sips`）对截图或单张图片文件按 `1600/q78 (≤240KB) → 1600/q70 (≤240KB) → 1440/q68 (≤360KB) → 1280/q62 → 1024/q54` 自动择优编码并落入 1–6 卷（局部截图 ≤1600px 原尺寸不缩放，全屏大图优先 1–2 卷，配合 `v4.17.0` 极速固件仅需数秒秒传），用户无需做任何画质选择。
- **手机端零存储权限闭环**：借助 `FileProvider`（`clipboard_images/`）与 Android 10+ `MediaStore`（Android 9 回退系统分享），零外部存储权限实现收件箱缩略图/双指缩放预览、复制图片、保存至 `Pictures/Airkey` 以及单/多选图片附带提示词 `ACTION_SEND` / `ACTION_SEND_MULTIPLE` 直发手机 AI App 识图并回填。

### 3.3 跨平台纯键盘翻译钩子协议（Airkey Hook Protocol V3，`UMOD:4` — 兜底方案）
- **定位与适用范围**：仅作双向剪贴板助手不可用时的**纯键盘兜底方案**，`keyboard_only` 纯键盘固件、`bidirectional_hid` 固件与手机蓝牙直连 HID（`TypingEngine.kt` + `HookCodecV3.kt`）全部统一实现；因纯单向 HID 物理上无法探测电脑端钩子脚本是否开启，Android 端已配「识别 Windows 自动保底 GBK + 顶部橙色兜底胶囊 + 首次发送前防乱码弹窗拦截」三重护栏。
- **V3 线缆帧格式**：`[F19 (0x6E)] + 2-Key 16×16 零序双键和弦([0xFE + RawDeflate(UTF-8) | 原文] + CRC16-CCITT-FALSE 2B 大端) + [F20 (0x6F)]`
  - 帧定界选用 `F19 / F20`（macOS 原生最高 `kVK_F20 = 0x5A`；Windows `VK_F19 = 0x82`、`VK_F20 = 0x83`）；
  - 双键和弦将 32 个无修饰键分为 Bank H（`a..p`，高 4 bit）与 Bank L（`q..z, 2..7`，低 4 bit），1 份 USB 键盘报告同时传 1 完整字节且 100% 顺序无关，叠加手机端 `HookCodecV3` Raw Deflate 透明压缩与 `HOOKB:` 透传，972 字长文压进 ~0.71 秒（零修饰键、无视 CapsLock/输入法与 GBK/UTF-8）；
  - PC 钩子回调零分配 O(1) 入队（Win 用 `Marshal.ReadInt32/ReadIntPtr` 防 300ms 静默摘钩，Mac 先读键码保护帧内不透传 `Cmd` 修饰键），由后台独立线程执行 64 KiB 防炸弹解压与 Unicode 注入（Win：`SendInput(KEYEVENTF_UNICODE)` 平滑逐字或可选 `Ctrl+V` 粘贴加速；Mac：`CGEventKeyboardSetUnicodeString` ≤ 20 `UniChar`/2ms 切片不拆代理对），并内置 `Esc` 与 `1.5s` 超时安全阀防锁键。

---

## 4. 分阶段开发里程碑

- **阶段 1 · ESP32-S3-Zero 双 Profile 模块化固件、满速 V3 与 BLE 5.0 2M PHY 极速回传升级**：[x] 已完成（`v4.17.0` 功能基线 + `v4.17.1` 版本同步 Run `51770271593`，已刷 `v4.17.0` 免重刷，旧版 `v4.15.0` 建议刷入一次开启满速传图）
  - 双 Profile 矩阵云端编译（ESP-IDF `v5.2.2` + `ccache`）+ 强制阻断构建的 GCC C99 ASan/UBSan 主机单测（`firmware/tests/test_protocol_core.c`），固件拆解为 `bridge.c` / `ble_gatt.c` / `usb_keyboard.c` / `raw_hid_clip.c` / `nvs_prefs.c` / `protocol_core.c` / `rgb_led.c` + `airkey_version.h`；
  - 1000Hz `tud_hid_report_complete_cb` 帧同步、10 档默认满速 + `KEY_ROLL=1`（1–4 档自动禁滚键护老 HIS）+ 数字小键盘直出、`TEXTN:` / `HOOKB:` 透传、Raw HID `0xCA/0xCC` 双向 V2 通道（128 KiB PSRAM 分级缓冲 + **BLE 5.0 2M PHY + 251B DLE + 7.5–15ms 低延迟连接间隔 + 520B NimBLE MSYS_2/ACL 大缓冲池 + 解除 Notify 15ms 限速** + `MTU=517` + 低 MTU `STATUS:CLIP2` 拆分 + `PASTE_ACK_OK_MANUAL` 防误贴回执）、保守 OS 识别（忽略 Mac CapsLock-only LED）、NVS 避让打字写盘、2 分钟夜间息灯（`PING`/`HELLO` 不刷新空闲计时）、`airkey_secure_zero()` 防优化擦除敏感缓冲与 KVM 瞬断重置。
- **阶段 2 · Windows / macOS 精简单源工具、自动截屏传图、Deploy-V3 离线资产与 CI 校验**：[x] 已完成（`v4.17.1` / `main` Run `51770271557`）
  - 废止双份维护，统一收口为 4 份单源极简脚本（74 KB / 1,204 行，统一 `--version`，独立回归套件迁至 `scripts/test_pc_scripts.{py,ps1}`）：
    - 双向剪贴板助手：`Airkey_Clipboard_Win.bat`（322 行 / 28.8 KB，完整保留 V2 384 KiB 文本 + **`Win+Shift+S` `AddClipboardFormatListener` 零轮询自动发图含四道防误发护栏与托盘 `Auto Img ON/OFF` 开关** + Win32 原生 `PNG`/`CF_DIB (BI_BITFIELDS)`/`CF_BITMAP` 四层截图读取 + `1600px/q78` 智能快传 `AKIMG` 分卷 + 新版自动接管旧托盘实例 + 托盘实时 `Status:` 诊断 + 防误贴 + `H.StopReq`）与 `Airkey_Clipboard_Mac.command`（合并握手 + `NSPasteboard`/`sips` `1600px/q78` 智能快传 `AKIMG` 图片 + 零权限 `NSWorkspace` 防误贴 + Carbon 全局热键 + 秒级拔线感知）；
    - 纯键盘翻译钩子 V3（兜底备用）：`Airkey_Hook_Win.bat`（零分配 `Marshal.ReadInt32/ReadIntPtr` 回调防 300ms 摘钩 + 独立 STA 平滑逐字/粘贴加速二选一）与 `Airkey_Hook_Mac.command`（先读键码防帧内透传 `Cmd` + `CGEventTap` 休眠自恢复）；
  - `scripts/gen_android_bootstrap_assets.py` 升级 **Deploy-V3 零 Shift Base44（200 列定宽无折行，免疫 CapsLock 与 `PYTHONOPTIMIZE`）+ Mac `lzma` L9 / Win `Deflate` L9**（共 289 行，Win 剪贴板离线载荷 77 行 / 15,357 字符）；`verify-tools.yml` 默认自动并行执行 Ubuntu 跨平台（~5–7 秒）+ Windows PowerShell 5.1（含 `IsPureSnip` 过滤、`Win+Shift+S` `PNG`/32 位 `BI_BITFIELDS` DIB 读取、`1600px` 缩放与 `AKIMG` 打包，~16 秒）校验，macOS 原生 `ctypes`/`sips` 测试改为本机 Mac 执行并在云端按需手动勾选 `workflow_dispatch`。
- **阶段 3 · Android Airkey 客户端、极速 Notify + 2M PHY、多图 AI 识图与固定签名发布**：[x] 已完成（`v4.17.1` / `versionCode 40077` / 固定 Release Keystore Run `51770271554`）
  - 内联 71 枚 Material Rounded 图标（移除 35 MB `material-icons-extended`）、5 份静态配置外置为 `airkey/*.json`、单热 Gradle 进程 + 并行 `lint-lite` 门禁 + 密钥隔离 **14 组 91 项** JVM 单测 + R8 `mapping.txt` 归档，并已配置仓库固定 Release Keystore 正式签名实现无卸载无缝覆盖升级；
  - 电脑图片智能分卷接收与手机 AI 识图闭环：`ClipboardImageCodec` + `ClipboardImageHelper` + `FileProvider`（零外部存储权限）+ `PcClipboardStore` 12 MiB 独立图片预算与孤儿清理 + `InboxImageSheets`（双指缩放预览、零权限保存相册、编号多选 1..N 张图发往 ChatGPT/Gemini/DeepSeek/豆包或系统分享、OCR/检验异常/记忆自定义提示词、回传结果一键直发电脑或存为患者病历块）；
  - 离线部署全面加固：Win 空白 `cmd` 零回显 `[Console]::ReadKey($true)` 接收器（4.2s PS 等待 + 自动 7 档无滚键稳健落盘 + 失败手调 5 档重试 + 急停补发 `Esc`）、Mac 自动 9 档滚键落盘；部署页重构为固定底栏避开全面屏手势冲突、页内嵌 7 档确认卡消除双弹窗叠层、全部前置拦截页内亮红条并附一键恢复按钮；
  - 自动保底与引导收口：识别 Windows 或 Windows 剪贴板助手在线自动保底回 GBK，无助手处于兜底钩子模式时顶部亮橙色警告且首次发送前自动弹窗拦截（Win 一键「切回 GBK 并发送」）；适配向导首屏仅主推双向剪贴板助手，翻译钩子默认折叠为兜底并配防误装提示；
  - 同时完整保留双工作台（极简 / 临床分块）、双模式 AI（API 直连 / 手机 AI 接力，全端统一 Material 3 分裂按钮）、底部悬浮药丸像素宠物、退后台 `onPause()` 强制草稿刷盘与模板导入 ID 去重等全套临床级防护。
- **阶段 4 · 真机联调与日常抽检**：[~] 核心主链路与 `Airkey-B156` `v4.17.1` 烧录校验已通过，端到端 `v4.17.1` 极速自动发图与多图 AI 识图待真机验收
  - 已完成双块 ESP32-S3-Zero（`Airkey-B156` / `Airkey-C07E`）`v4.15.0` 双向固件烧录校验、macOS 实机全通、旧 Win10 `v4.15.1` 零回显离线部署一次通过，以及 **`Airkey-B156` 的 `v4.17.1` 双向固件烧录与 `verify_flash` 回读校验通过**（`Airkey-C07E` 待按需补刷）；`v4.17.1` 覆盖安装、BLE 2M PHY 极速流式 Notify 传图、`Win+Shift+S` 自动发图与多图 AI 识图闭环、底栏触控、防乱码弹窗、急停退场、2 分钟息灯与 10 万字级 V2 压测按 [STATUS.md](STATUS.md) 第 4 节抽检即可。

---

## 5. 已知技术风险与应对策略

| 风险点 | 原因 | 应对策略 |
| :--- | :--- | :--- |
| 未装或关闭脚本时忘切 GBK 导致打出乱码 | 纯键盘翻译钩子走单向 HID 物理上无法探测脚本是否开启；旧逻辑曾永久记住 Win 钩子或连 Mac 后强切钩子 | 识别 Windows 或 Win 剪贴板助手在线一律自动保底回 `Windows · GBK`；Mac 助手在线不强切钩子；无助手处于钩子模式时顶部亮橙色警告，首次发送前弹窗拦住并支持一键「切回 GBK 并发送」；向导默认折叠钩子防误装 |
| 部分安卓机型离线部署点击「3秒后开始输出」无反应 | 底部按钮随长说明滚动落入全面屏手势区被吞触控、双弹窗 Z 轴叠层遮挡、国产 ROM 屏蔽 Toast 致静默拦截 | 底部操作栏固定不滚动 + 原生稳定按钮、Win 7 档提示改为底栏内嵌确认卡、全部前置拦截页内亮红条并附一键修复入口、自动清残留试打与遮挡全屏页 |
| 跨版本 APK 覆盖安装报「签名不同 (-7)」 | 未配固定签名密钥时 GitHub Actions 每次生成临时随机 Debug Keystore | 仓库已配置 4 项 `ANDROID_KEYSTORE_*` 固定 Release Keystore 私密变量（30 年有效期），首次卸载旧临时签名版装入 `v4.15.3` 固定签名版后，后续升版永久免卸载覆盖升级 |
| 老旧 Windows 离线部署队列溢出或记事本卡顿 | 传统 `conhost.exe` 逐字 GDI 绘字慢，高速滚键灌爆消息队列导致假完成与 `[FAIL]` | 升级空白 `cmd` 19 行零回显 `ReadKey($true)` 接收器（每行仅打 `.`）+ 4.2s PS 等待 + 自动 7 档无滚键逐行单批（老机失败可手调 5 档重试）+ 急停自动补发 `Esc` 排空残键 |
| Windows Beta UTF-8 导致 GBK 全问号 `?` / 目标电脑管控第 2 USB 接口 | CP65001 不解析 GBK Alt 码；极严管控仅放行纯标准键盘 | 日常**默认首选**双向剪贴板助手 V2（绕过编码、免权限）；无法使用剪贴板助手时展开兜底方案 `UMOD:4` 纯键盘翻译钩子 V3（严守 `keyboard_only` 单接口基线） |
| macOS 钩子需要辅助功能权限 / Android 后台剪贴板受限 | `CGEventTap` 受系统 TCC 保护；Android 10+ 限制后台写剪贴板 | Mac 日常首选**免辅助功能权限**的双向剪贴板助手；Android 前台自动写剪贴板 + 后台按 ID 传递一键复制隐私通知 + 收件箱原子持久化 20 条历史 |
