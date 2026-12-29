# 架构设计与开发计划（双 Profile 固件 + 双向瞬发 + 跨平台翻译钩子）

> 文档状态：**阶段 1–3 与 `v4.13.0`–`v4.29.0` 全链路能力（含 `v4.22.0` 3 车道并行纯 HID 174 KB/s、`v4.23.0` 按日期图库收件箱/无限存图、`v4.24.0`–`v4.26.0` 安卓全站 18 页 UI 视觉减负、`v4.27.0` 收件箱多患者分包采集/跨天顺延编号/移组/双模式批量导出与极简页识图修复、`v4.28.0` Windows 24 张 FIFO 连续截图自动排队/传图中禁点下一位/分块去已发文字留按钮变色，以及 `v4.29.0` macOS 截屏自动入队 24 张 FIFO 排队、官方 Gradle 8.13 Wrapper 与 `scripts/prepush_check.sh` 本地推前全量门禁）均已合入 `main` 并通过云端 CI**  
> 更新日期：2026-12-30  
> 适用项目：`airkey-esp32-s3-zero`（Waveshare ESP32-S3-Zero + Android **Airkey v4.29.0 / versionCode 40090**；协议 `Clip-V2 / Hook-V3 / Deploy-V3` + `AKIMG` 高清图片分卷）

---

## 1. 设计原则与边界约束

1. **严格隔离两套固件 Profile（不破坏纯单向安全基线）**：
   - **`keyboard_only`（纯单向标准键盘）**：仅枚举 1 个标准 `HID Keyboard Device`（单接口、零额外数据口），100% 维持医院内网单向录入边界，同时原生支持 `Windows · GBK` 与 `UMOD:4` 纯键盘翻译钩子协议。
   - **`bidirectional_hid`（个人电脑 / 经授权环境）**：使用独立 USB VID/PID `0x303A:0x4012`，扩展接口 1–3 为 3 车道并行标准 `Vendor Raw HID 64B`（`UsagePage 0xFF00/0xFF01/0xFF02`，无 U 盘/MTP/串口）与 BLE `0x1237`，提供电脑→手机图文剪贴板极速回传与手机→电脑瞬发粘贴。
2. **标准协议、向下兼容、禁止隐蔽绕过**：
   - USB 侧全部归属标准 `HIDClass`，不采用任何试图绕过企业/医院端点防泄漏（DLP）管控的隐蔽信道手段；
   - BLE 侧独立扩展 `0x1237` 并保留 `0x1235/0x1236` 原协议与 `MAC_HEX` 兼容空操作，老版本 App 仍可平滑连接基础打字。

---

## 2. 总体架构

```mermaid
flowchart LR
    PC_CLIP["PC 双向剪贴板助手（默认首选）\n(Airkey_Clipboard_Win / Mac · Clip-V2)"]
    PC_HOOK["PC 纯键盘翻译钩子（兜底备用）\n(Airkey_Hook_Win / Mac · Hook-V3)"]
    USB_RAW["USB 接口 1–3: 3 车道并行 Vendor Raw HID\n(0xFF00 主控 + 0xFF01/0xFF02 并发, 理论 174 KB/s)"]
    USB_KB["USB 接口 0: 标准 HID 键盘\n(GBK 10档滚键 / UMOD:4 Hook-V3 双键和弦)"]
    ESP["Waveshare ESP32-S3-Zero\n(TinyUSB 1000Hz + 128KB PSRAM + NimBLE)"]
    BLE_DOWN["BLE 0x1237 Indicate/Notify\n(MTU 517 分片 + CRC16 剪贴板回传)"]
    BLE_UP["BLE 0x1235 Write / 0x1236 Status\n(TEXTN / HOOKB / PASTE_B64 / STOP)"]
    PHONE["Android 手机 · Airkey v4.29.0\n(固定签名 · 全站低噪 UI + 分包采集/连拍队列/双模式导出 + 临床 AI v8)"]

    PC_CLIP <-->|"0xCA 回传 / 0xCC 瞬发"| USB_RAW <--> ESP
    ESP -->|"0x1237 分片推送"| BLE_DOWN --> PHONE
    PHONE -->|"TEXTN / HOOKB / PASTE_B64 / STOP"| BLE_UP --> ESP
    ESP -->|"纯键盘 HID"| USB_KB --> PC_HOOK
```

### USB 设备枚举说明
- `keyboard_only`：仅枚举 1 个 `HID Keyboard Device`（无复合设备）。
- `bidirectional_hid`：枚举为 `USB Composite Device`（独立 PID `0x4012`、`bcdDevice=0x0200` 触发 PnP 干净刷新），下挂接口 0（标准键盘）与接口 1–3（3 车道 `HID-compliant vendor-defined device`：`0xFF00` 主控/双向 + `0xFF01`/`0xFF02` 64B OUT 1ms + 8B 占位 IN 32ms，100% 向下兼容老脚本），无 `USBSTOR` 磁盘、无 `WPD/MTP`、无 `COM` 串口。

---

## 3. 核心通信协议规范

### 3.1 USB Vendor Raw HID 帧格式（接口 1–3 三车道并行，64 字节固定报告，V1/V2 兼容）
- **PC → ESP32（`magic = 0xCA`）**：
  - `Byte 0`：`0xCA`
  - `Byte 1`：`cmd`（`0x01 START`，`0x02 DATA`，`0x03 END`，`0x04 CANCEL`，`0x10 PING`，`0x20 HELPER_HELLO` 租约心跳，`0x21 PASTE_ACK`）
  - `Byte 2`：`msg_id`
  - `Byte 3`：`START` 放 `flags`（bit0=`FLAG_DEFLATE` Raw Deflate RFC 1951），`DATA` 放 `payload_len`（0–58），`HELPER_HELLO` 放 `OS_CODE`（1=Win, 2=Mac），`PASTE_ACK` 放状态码（`0x00 OK`、`0x01 CRC`、`0x02 SEQ`、`0x03 CLIP`、`0x04 OK_MANUAL` 切窗防误贴）
  - `Byte 4–5`：`arg16`（小端 uint16：`START` 放总字节数低 16 位、`DATA` 放分片序号、`END` 放 `CRC-16/CCITT-FALSE`、`HELPER_HELLO` 放租约秒数上限 120s）
  - `Byte 6–7`：`START` 放总字节数高 16 位（32 位总长，V1 时为 0）；`Byte 8–11` 可选放流式预置 CRC（Magic `'C','R'` + uint16 LE，`v4.18.0`+ 双向固件检测到后开启 USB↔BLE 并发流水线转发，旧固件自动忽略保持 100% 兼容）；`HELPER_HELLO` 的 `Byte 6` 放协议版本（`2`=V2）
  - `Byte 6–63`：`DATA` 帧放最多 58 字节线上载荷（PSRAM 物理上限 `128 KiB`，无 PSRAM 自动回退 `32 KiB`，端到端压缩后明文上限 `384 KiB`）；`v4.22.0` 起 `DATA` 帧可按 `seq % 3` 条带化并发投递至接口 1/2/3（`0xFF00`/`0xFF01`/`0xFF02`，理论 174 KB/s），固件通过 288 字节位图按 `seq` 乱序入槽并推进连续前缀给 BLE 流水线（`START`/`END`/`PING`/`HELLO` 始终走主控接口 1 `0xFF00`）
- **ESP32 → PC 应答（`magic = 0xCB`）**：返回 `ACK_OK` / `OK_SENT` / `ERR_NO_PHONE` / `ERR_TOO_LARGE` / `ERR_CRC` / `ERR_SEQ` / `ERR_BUSY` / `ERR_BLE_FAIL` / `ERR_OLD_PHONE (0x08)`，`Byte 3` 附带状态位（bit4=固件 V2，bit5=手机 V2，bit6=`0x40` 固件支持 3 车道乱序并行），帧尾 `Byte 60–63` 固定附带 `'V', 0x02, cap_kb_lo, cap_kb_hi`。
- **ESP32 → PC 瞬发粘贴推送（`magic = 0xCC`）**：`PUSH_START (0x01)`（`Byte 3` bit0=`autoPaste`、bit1=`FLAG_DEFLATE`；`Byte 4–7` 32 位线上长度）→ `PUSH_DATA (0x02)` → `PUSH_END (0x03)`（带 CRC16）；PC 助手解压、严格校验 UTF-8、写入剪贴板并比对首尾前台窗口：未切窗回 `0x00` 由 ESP32 触发 `Ctrl+V`/`Cmd+V`，已切窗回 `0x04` 跳过按键防误贴。

### 3.2 BLE 通道（Service `0x1234`，Preferred MTU=517）
- **`0x1235`（Write）**：`TEXT:`、`TEXTN:`（转义 `\n`/`\t`/`\\`，支持 2-in-Flight 流水线）、`HOOKB:<base64>`（Hook V3 Raw Deflate 二进制帧透传）、`KEY:`、`MOD:`、`UNI:`、`UMOD:2|4`、`SPEED:1..10`、`ASCII_ALT:0|1`、`KEY_ROLL:0|1`、`CLIP_CAP:2`（手机声明 V2 能力）、`PASTE_BEGIN/B64/END`（支持 `flags` bit1=`DEFLATE` 与按 MTU 动态分片）、`DEBUG`、`STOP`。
- **`0x1236`（Notify）**：`OK`、`OK:PASTED`、`OK:PASTED_MANUAL`、`OK:STOPPED`、`ERR:*`、`DBG:*`，以及订阅后经 `usb_keepalive_task` 15ms 节拍补发的 `STATUS:READY`、`STATUS:FW=X.Y.Z`、`STATUS:CAPS=TEXTN,HOOK3,HOOKB...`、`STATUS:CLIP2=%u`、`STATUS:USB=0|1`、`STATUS:OS=WIN|MAC`、`STATUS:PASTE=0|1[,OS=*][,V=2]`（均兼容低 MTU=23 拆分）。
- **`0x1237`（极速流式 Notify 优先 / Indicate 兼容，`v4.17.0` 叠加 BLE 5.0 2M PHY + 251B DLE + 7.5–15ms 低延迟连接间隔）**：`0xC1` 10 字节头（`pkt[8]=flags`, `pkt[9]=len_byte2` 24 位总长）+ `0xC2` 按 `MTU - 7`（最高 505 B）流式推送至手机，手机端重组、CRC16 校验：若 `flags=0` 且载荷以 18 字节 `\xffAKIMG\x01` 开头则路由至 **`ClipboardImageCodec.ImagePartAssembler`**（按 1–6 卷重组完整 JPEG、校验整图 CRC-16 与 SOI/EOI 并以 `AtomicFile` 落盘，60s 超时自清，**`v4.23.0` 起已解除图片张数与体积自动淘汰上限**并后台预热 L2 `320px` 微缩略图）；其余走文本流式 384 KiB 防炸弹解压与严格 UTF-8 解码入库（文字独立 300 条 / 8 MiB 预算）。

### 3.2.1 `AKIMG` 电脑剪贴板高清图片智能快传分卷协议（`v4.16.0`–`v4.22.0`）
- **帧封装与向下兼容**：固件 `raw_hid_clip.c` 对 `0xCA` 载荷（`flags=0`，≤128 KiB）按不透明二进制字节转发并校整卷 CRC-16。因合法 UTF-8 文本数学上绝不可能以字节 `0xFF` 开头，上层在每卷头部封装 18 字节固定帧头 `\xffAKIMG\x01` + `imgId(2B)` + `partIdx(1B)` + `partCount(1..6, 1B)` + `width(2B)` + `height(2B)` + `totalCrc16(2B)` + JPEG 分片（单卷有效载荷 ≤`120 KiB`，总图最高 ~`720 KiB`），既兼容旧单车道开发板，刷入 **`v4.22.0`** 3 车道双向固件后更可打穿 USB 58 KB/s 死顶（174 KB/s 3 车道异步队列）跑满 **BLE 5.0 2M PHY + 251B DLE + 极速流式 Notify** 通道。
- **零选项单遍轻高清梯级（`v4.22.0`）**：PC 端（Win 原生 Win32 `PNG`/`CF_DIB (BI_BITFIELDS)`/`CF_BITMAP` + `System.Drawing` 白底 `HighQualityBilinear` 缩放 / Mac 原生 `NSPasteboard` + `/usr/bin/sips`）按截图尺寸一步选准首档（长边 ≤1440px 原尺寸 `q72`；>1440px 首档 `1600/q70`），95% 截图仅编 1 遍即落入单卷 ≤`118 KB` 直接发走；仅极密超大图超过 `118 KB` 时自动尝试 `1440/q66`（≤118 KB 单卷）或保底回退 `1600/q70`（≤240 KB 2 卷高清）及 `1440/q60 → 1280/q58 → 1024/q52`，用户无需做任何画质选择。
- **手机端零存储权限闭环（`v4.23.0` 全面升级）**：借助 `FileProvider`（`clipboard_images/`）、Android 10+ `MediaStore`（Android 9 回退系统分享）与 SAF `CreateDocument("application/zip")`，零外部存储权限实现收件箱按日期 3/4 列网格平铺（L1 内存 `LruCache` + L2 磁盘 `320px` 微缩略图二级缓存、2 线程限流）、`HorizontalPager` 大图左右滑与无冲突双指缩放、Google Photos 风格长按滑选、复制图片、批量保存至 `Pictures/Airkey`（带进度）、批量分享、打包导出 ZIP、批量合并文字以及单/多选图片附带提示词 `ACTION_SEND` / `ACTION_SEND_MULTIPLE` 直发手机 AI App 识图并回填。

### 3.3 跨平台纯键盘翻译钩子协议（Airkey Hook Protocol V3，`UMOD:4` — 兜底方案）
- **定位与适用范围**：仅作双向剪贴板助手不可用时的**纯键盘兜底方案**，`keyboard_only` 纯键盘固件、`bidirectional_hid` 固件与手机蓝牙直连 HID（`TypingEngine.kt` + `HookCodecV3.kt`）全部统一实现；因纯单向 HID 物理上无法探测电脑端钩子脚本是否开启，Android 端已配「识别 Windows 自动保底 GBK + 顶部橙色兜底胶囊 + 首次发送前防乱码弹窗拦截」三重护栏。
- **V3 线缆帧格式**：`[F19 (0x6E)] + 2-Key 16×16 零序双键和弦([0xFE + RawDeflate(UTF-8) | 原文] + CRC16-CCITT-FALSE 2B 大端) + [F20 (0x6F)]`
  - 帧定界选用 `F19 / F20`（macOS 原生最高 `kVK_F20 = 0x5A`；Windows `VK_F19 = 0x82`、`VK_F20 = 0x83`）；
  - 双键和弦将 32 个无修饰键分为 Bank H（`a..p`，高 4 bit）与 Bank L（`q..z, 2..7`，低 4 bit），1 份 USB 键盘报告同时传 1 完整字节且 100% 顺序无关，叠加手机端 `HookCodecV3` Raw Deflate 透明压缩与 `HOOKB:` 透传，972 字长文压进 ~0.71 秒（零修饰键、无视 CapsLock/输入法与 GBK/UTF-8）；
  - PC 钩子回调零分配 O(1) 入队（Win 用 `Marshal.ReadInt32/ReadIntPtr` 防 300ms 静默摘钩，Mac 先读键码保护帧内不透传 `Cmd` 修饰键），由后台独立线程执行 64 KiB 防炸弹解压与 Unicode 注入（Win：`SendInput(KEYEVENTF_UNICODE)` 平滑逐字或可选 `Ctrl+V` 粘贴加速；Mac：`CGEventKeyboardSetUnicodeString` ≤ 20 `UniChar`/2ms 切片不拆代理对），并内置 `Esc` 与 `1.5s` 超时安全阀防锁键。

---

## 4. 分阶段开发里程碑

- **阶段 1 · ESP32-S3-Zero 双 Profile 模块化固件、满速 V3 与方案 A1 3 车道并行纯 HID 极速回传升级**：[x] 已完成（`v4.29.0` Run `52560865160`；`Airkey-B156` 与 `Airkey-C07E` 双板均已实机刷入功能一致的 `v4.27.0` 3 车道固件并通过回读校验，免重刷）
  - 双 Profile 矩阵云端编译（ESP-IDF `v5.2.2` + `ccache`，带 `timeout-minutes` 护栏）+ 强制阻断构建的 GCC C99 ASan/UBSan 主机单测（`firmware/tests/test_protocol_core.c`，覆盖 128 KiB 3 车道乱序重组、重复帧幂等与错长拦截），固件拆解为 `bridge.c` / `ble_gatt.c` / `usb_keyboard.c` / `raw_hid_clip.c` / `nvs_prefs.c` / `protocol_core.c` / `rgb_led.c` + `airkey_version.h`；
  - 1000Hz `tud_hid_report_complete_cb` 帧同步、10 档默认满速 + `KEY_ROLL=1`（1–4 档自动禁滚键护老 HIS）+ 数字小键盘直出、`TEXTN:` / `HOOKB:` 透传、**`CONFIG_TINYUSB_HID_COUNT=4` 3 车道并行纯 HID（`0xFF00`/`0xFF01`/`0xFF02`，理论 174 KB/s，288B 无堆乱序位图 + `bit6=0x40` 多车道宣告 + `bcdDevice=0x0200`）** + Raw HID `0xCA/0xCC` 双向 V2 通道（128 KiB PSRAM 分级缓冲 + `0xCA START` `'C','R'` 预置 CRC 真流水线边收边发 + 零延时 Notify + BLE 5.0 2M PHY + 251B DLE + 7.5–15ms 低延迟连接间隔 + 520B NimBLE MSYS_2/ACL 大缓冲池 + `MTU=517` + 低 MTU `STATUS:CLIP2` 拆分 + `PASTE_ACK_OK_MANUAL` 防误贴回执）、保守 OS 识别、NVS 避让打字写盘、2 分钟夜间息灯、`airkey_secure_zero()` 敏感擦除与 KVM 瞬断重置。
- **阶段 2 · Windows / macOS 精简单源工具、双端 24 张连拍 FIFO 自动排队、Deploy-V3 离线资产与同源 CI 校验**：[x] 已完成（`v4.29.0` / `main` Run `52560865125`）
  - 统一收口为 4 份单源极简脚本（统一 `--version`，独立回归套件迁至 `scripts/test_pc_scripts.{py,ps1}`）：
    - 双向剪贴板助手：`Airkey_Clipboard_Win.bat`（437 行 / 36.7 KB，完整保留 V2 384 KiB 文本 + **`Win+Shift+S` `AddClipboardFormatListener` 90ms 毫秒级入队 24 张 FIFO 自动排队零漏图** + **3 车道 × 4 槽异步重叠 `WriteFile` 流水线 `WrPipe` + 常驻 TX 句柄/能力缓存 + `HidD_FlushQueue` + 单遍 `HighQualityBilinear` 轻高清压图** + Win32 四层截图读取 + 新版自动接管旧托盘实例 + 托盘 `Status:`/`L:3` 诊断 + 防误贴 + `H.StopReq`）与 `Airkey_Clipboard_Mac.command`（609 行 / 26.1 KB，对齐 Windows 完整体验：零权限 `NSPasteboard.changeCount()` 90ms 防抖自动截屏监听 + `objc_autoreleasePoolPush/Pop` 零泄漏 + `is_pure_snip` 屏蔽文本/文件/HTML/RTF/URL + 全图 CRC32 15 秒去重 + 24 张内存 FIFO 队列 `SQ` + 独立后台 `hid_loop` 线程独占 `Hid`/`CFRunLoop` 3 车道顺序稳发 + `[a]` 切换 `Auto Img ON/OFF` + Carbon 全局热键共用队列 + 单遍 `sips` 轻高清压图 + 零权限 `NSWorkspace` 防误贴 + 秒级拔线感知）；
    - 纯键盘翻译钩子 V3（兜底备用）：`Airkey_Hook_Win.bat`（零分配 `Marshal.ReadInt32/ReadIntPtr` 回调防 300ms 摘钩 + 独立 STA 平滑逐字/粘贴加速二选一）与 `Airkey_Hook_Mac.command`（先读键码防帧内透传 `Cmd` + `CGEventTap` 休眠自恢复）；
  - `scripts/gen_android_bootstrap_assets.py` 生成 4 份 **Deploy-V3 零 Shift Base44（200 列定宽无折行，免疫 CapsLock 与 `PYTHONOPTIMIZE`）+ Mac `lzma` L9 / Win `Deflate` L9**（共 317 行）；`verify-tools.yml` 默认自动并行执行 Ubuntu 跨平台（含 `shellcheck`，~5 秒）+ Windows PowerShell 5.1（~21 秒）校验，macOS 原生测试默认经本机 `scripts/prepush_check.sh` 实跑并在云端按需手动勾选 `workflow_dispatch`。
- **阶段 3 · Android Airkey 客户端、本地 Gradle 8.13 同源预检、收件箱分包采集与全站 18 页 UI 减负**：[x] 已完成（`v4.29.0` / `versionCode 40090` / 固定 Release Keystore Run `52560865254`，15 组 124 项 JVM 单测 + 并行 `lint-lite` 零错误）
  - 本地与云端同源编译门禁（`v4.29.0`）：在 `android/` 补齐官方 Gradle `8.13` Wrapper（`gradlew*` + `gradle/wrapper/`），彻底隔离本机 Homebrew `gradle 9.x` 冲突；新增 `scripts/prepush_check.sh`（自动探测 `/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home` 与 `/opt/homebrew/share/android-commandlinetools`，本地推前拦截版本/资产、`--macos-native`、固件 C99、Android `./gradlew testLiteUnitTest` + `--lint` 与隐私扫描）；`build-android.yml` 同步切至 `./gradlew` 实现本地与云端 100% 同源丝滑一次全绿；
  - 收件箱多患者分包采集、跨天顺延编号、防误切护栏与双模式批量导出 + 工作台分块去已发文字 + 极简页识图修复（`v4.27.0`–`v4.28.0`，0 新增依赖/图标）：`ReceivedClipboardItem` 扩展向后兼容字段 `batchId`/`batchLabel`；全局 `PcClipboardStore.activeBatch` 跨页/息屏持续归集电脑图文，持久化每日序号支持同天多次「结束→继续」自动顺延 `MMdd-病例NN`、空袋不耗号、跨天归 `01` 及旧组续收补图；传图中或未收内容时顶部「下一位 ▸」自动置灰禁用而「结束」始终可用；提供「按日期 / 按分组」轻切换、组头整组 `✨ AI 识图`、多选「移至分组」与「批量导出分组」`OrionModalSheet`（同时支持 1 个总 ZIP 分子文件夹与原生 `OpenDocumentTree` 选 1 次目录批量写出每患者独立 `.zip`）；输入工作台病程组头与单个分块移除冗余「已发/未发」文字、保留发送圆钮变色提示；修复极简页剪贴板图片速览卡 `✨ 识图` 误填占位符 Bug；
  - 内联 72 枚 Material Rounded 图标（含 `MoreVert`）、5 份静态配置外置为 `airkey/*.json`、单热 Gradle 进程 + 并行 `lint-lite` 零错误门禁 + 密钥隔离 **15 组 121 项** JVM 单测 + R8 `mapping.txt` 归档，固定 Release Keystore 正式签名支持无卸载无缝覆盖升级；`PcClipboardStore` 接收进度改为每 8 包刷新节流适配 140 KB/s 满速传图；`LiteWorkspaceViewModel` 已按职责解耦拆出 `ClinicalContextAssembler` 与 `ClinicalAiCoordinator`，全局关闭 StretchOverscroll 并为全应用底部抽屉接入边缘惯性拦截根治滑动顿挫；
  - 全站 18 页 UI 视觉减负与 4 项 Bug 修复（`v4.24.0`–`v4.26.0`，0 新增文件、0 新增图标、零持久化 Schema 改动，`v4.26.0` 单次净精简 1,069 行 UI 样板并使 APK 瘦身 49 KB）：`TopDualLinkBar` 全状态统一纤薄为 34dp 单行状态条；`ExpressiveComponents` 新增公共 `ClinicalStageTabRow`（吸顶 M3 下划线 6 栏目，彻底移除无意义「全部」，工作台与患者详情页共用）；`BlockWorkspaceScreen` 无框患者头根治 `普通·3天` 截断、入院折叠态合一为 40dp 轻量工具栏（`✨ 语音采集拆块` + `首次病程 →`）、`PatientBlockCard` 改为 M3 Expressive 单层分段分组列表（零套娃内框、状态驱动发送钮仅突出未发/改后项并淡化已发项、空/免改 HIS 块压缩为 46dp 单行灰条）、`CourseNoteGroupCard` 头部收拢为 `➤ + ⋮ + ⌄` 与日常口述草稿防丢；`PatientsTabScreen` 单行顶栏 + 按需折叠搜索 + `SingleChoiceSegmentedButtonRow` + 单科室自动隐藏筛选 + 86dp 单层分段行整行直达工作台；`BlockEditorScreen` 顶部 4 类参考条合并为单行互斥胶囊并随弹键盘自动收起（释放 35–50% 正文区）、底部微键与常用语默认折叠、翻块条新增可选 **「连发 ▸」**；`KeyboardTabScreen` 底部固定发送栏 + 默认折叠微键常用语；`v4.26.0` 进一步将全站 12 枚弹框统一至 `OrionModalSheet`（修复 `VisionAiRelaySheet` 嵌套 `verticalScroll` 崩溃隐患），修复 `OrionSelectableCard` 副标题、`OrionActionButton` 长标签截断与 `PatientDetailScreen`/`LiteConnectionActivity` 分段圆角断裂，并同步重构设置主页、AI 配置页（主/备用模式渐进折叠 + 5 档分段条 + 9 项无边框手风琴）、临床模板库（套用/管理切换默认隐藏 12 枚 CRUD 按钮）、外部 AI 单行待回填浮条、新建病程两段式分段日期时间栏、蓝牙连接页 50dp 横向状态卡、电脑适配向导（-371 行）与运行日志浅色对比度；
  - 收件箱升级为按日期分组 3/4 列相册网格与无限存图引擎（`v4.23.0`）：新建 `ClipboardImageCache.kt`（零依赖 L1 `LruCache` + L2 磁盘 `320px` 微缩略图 + 2 线程限流）与 `InboxGrouping.kt`（按日分组、64 位字节统计与勾选序合并文字）；`ClipboardCodecV2.enforceSplitHistoryBudget()` 彻底解除图片条数与体积淘汰上限（仅 <200 MB 剩余空间拒写、文字独立 300 条 / 8 MiB），`PcClipboardStore` 改为 O(1) 精准删图与按天数清理 30 天前旧图；`InboxTabScreen` 支持默认「全部」/「图片」/「文字」切换、3/4 列切换记忆、Google Photos 风格长按滑选（带边缘自动滚动）、按日「选当天」与底部单手批量栏（AI 识图 / 批量存相册带进度 / 批量分享 / 零权限 SAF 打包导出 ZIP / 合并复制填入文字 / 批量删除）；`InboxImageDetailSheet` 升级 `HorizontalPager` 左右滑切图与无冲突缩放；4 Tab 临床工作台输入页移除底部剪贴板大卡（3 Tab 极简模式保留），入院大框/日常 3 块/任意单块编辑页与识图抽屉均支持不限张数多源混选一步直发手机 AI 生成或拆填；
  - 临床 AI 提示词 v8（API 直连与手机 AI 接力共用 + 无损自动迁移，模板库升至 `schemaVersion 6`，全端入口带可点规则直达标签）：入院既往/个人/婚育/家族/体格检查走 HIS 增量阳性模式（现病史一般情况保留）、初步诊断纯编号清单、首程「病例特点」保留阴性+阳性完整简短查体、首程「鉴别诊断」按目标疾病分大项各列 5–7 个且单条精简 45–80 字、**首程「诊疗计划」默认留空并按初步诊断/框内直输主诊断＋入院病史＋最新诊疗指南生成「保→查→治→盯」个体化计划**、**首次查房强制锁定主诊断按「验→改→拍→防」指南纠偏**、**日常 3 块病程升级普通病房「按活跃问题写 POMR：变→因→效→调」因果闭环并支持病情分级到期提醒（普通 3 天/病重 2 天/病危 1 天/自定义 1–7 天）**、出院自动对照血检验并全量汇总非血检查、独立四维评估与规范签字沟通模板，深度融入语音纠错及心内科+国家病历红线（脱敏无机构名）；
  - 同步保留完整离线部署 7 档稳健落盘（固定底栏 + 页内确认卡与诊断条）、自动保底 GBK、兜底钩子发前防乱码弹框、HIS `已发 ✓` 内容指纹追踪、底部悬浮药丸像素宠物与双工作台能力。
- **阶段 4 · 真机联调与日常抽检**：[~] 核心主链路均已通过，`Airkey-B156` 与 `Airkey-C07E` 双板均已实机刷入 `v4.27.0` 3 车道固件；Mac/Windows 双端连拍自动排队、`L:3` 测速与 `v4.29.0` APK 待真机验收
  - 此前已完成 `Airkey-B156` 与 `Airkey-C07E` 双板 `v4.27.0` 3 车道双向固件烧录校验（4.0–4.1s，`-- verify OK`；与 `v4.28.0`–`v4.29.0` 固件功能一致免重刷）、`Airkey-B156` `v4.17.1` Windows 传图 ~2s 实测、macOS 实机全通及旧 Win10 `v4.15.1` 零回显离线部署一次通过；手机覆盖安装 `v4.29.0` APK 并换用新版 `Airkey_Clipboard_Mac.command`（609 行）/ `Airkey_Clipboard_Win.bat`（437 行）后，重点实测双端快速连截 24 张 FIFO 排队、传图中禁点下一位、分包导出与分块纯变色按钮（详见 [STATUS.md](STATUS.md) 第 4 节）。

---

## 5. 已知技术风险与应对策略

| 风险点 | 原因 | 应对策略 |
| :--- | :--- | :--- |
| 未装或关闭脚本时忘切 GBK 导致打出乱码 | 纯键盘翻译钩子走单向 HID 物理上无法探测脚本是否开启；旧逻辑曾永久记住 Win 钩子或连 Mac 后强切钩子 | 识别 Windows 或 Win 剪贴板助手在线一律自动保底回 `Windows · GBK`；Mac 助手在线不强切钩子；无助手处于钩子模式时顶部亮橙色警告，首次发送前弹窗拦住并支持一键「切回 GBK 并发送」；向导默认折叠钩子防误装 |
| 部分安卓机型离线部署点击「3秒后开始输出」无反应 | 底部按钮随长说明滚动落入全面屏手势区被吞触控、双弹窗 Z 轴叠层遮挡、国产 ROM 屏蔽 Toast 致静默拦截 | 底部操作栏固定不滚动 + 原生稳定按钮、Win 7 档提示改为底栏内嵌确认卡、全部前置拦截页内亮红条并附一键修复入口、自动清残留试打与遮挡全屏页 |
| 跨版本 APK 覆盖安装报「签名不同 (-7)」 | 未配固定签名密钥时 GitHub Actions 每次生成临时随机 Debug Keystore | 仓库已配置 4 项 `ANDROID_KEYSTORE_*` 固定 Release Keystore 私密变量（30 年有效期），首次卸载旧临时签名版装入 `v4.15.3` 固定签名版后，后续升版永久免卸载覆盖升级 |
| 老旧 Windows 离线部署队列溢出或记事本卡顿 | 传统 `conhost.exe` 逐字 GDI 绘字慢，高速滚键灌爆消息队列导致假完成与 `[FAIL]` | 升级空白 `cmd` 19 行零回显 `ReadKey($true)` 接收器（每行仅打 `.`）+ 4.2s PS 等待 + 自动 7 档无滚键逐行单批（老机失败可手调 5 档重试）+ 急停自动补发 `Esc` 排空残键 |
| Windows Beta UTF-8 导致 GBK 全问号 `?` / 目标电脑管控第 2 USB 接口 | CP65001 不解析 GBK Alt 码；极严管控仅放行纯标准键盘 | 日常**默认首选**双向剪贴板助手 V2（绕过编码、免权限）；无法使用剪贴板助手时展开兜底方案 `UMOD:4` 纯键盘翻译钩子 V3（严守 `keyboard_only` 单接口基线） |
| macOS 钩子需要辅助功能权限 / Android 后台剪贴板受限 | `CGEventTap` 受系统 TCC 保护；Android 10+ 限制后台写剪贴板 | Mac 日常首选**免辅助功能权限**的双向剪贴板助手；Android 前台自动写剪贴板 + 后台按 ID 传递一键复制隐私通知 + 收件箱原子持久化（图片不设条数与体积自动淘汰上限、仅 `<200 MB` 剩余空间拒写，文字独立 300 条 / 8 MiB 预算） |
