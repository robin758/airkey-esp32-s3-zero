# 硬件兼容性与双 App 协议核查报告

> **历史文档说明（2026-12-30 同步）**：下文保留了早期迁移自 `carekey-suite` 基线时的原始核查记录。截至当前 **`v4.29.0`**（`main` 主干；协议代号 `Clip-V2 / Hook-V3 / Deploy-V3` + `AKIMG` 单遍轻高清图片，双向固件含 `v4.22.0`+ **方案 A1 `CONFIG_TINYUSB_HID_COUNT=4` 3 车道并行纯 HID 174 KB/s + 288B 乱序流式重组 + USB↔BLE 真流水线 + 零延时 BLE 5.0 2M PHY / 251B DLE Notify**），项目已演进为统一 **Airkey** 客户端（包名 `com.airkey.app`，已配固定 Release Keystore 正式签名与本地/云端同源 Gradle 8.13 Wrapper 预检门禁，完成 Win/Mac 双端 24 张连拍自动排队、收件箱多患者分包采集/传图中禁切下一位/双模式批量导出、全站 18 页 M3 分段视觉减负与纯变色分块发送钮）与 ESP32-S3-Zero 模块化双 Profile 固件；实机两块标准版 `ESP32-S3FH4R2`（4MB Flash / 2MB Quad PSRAM）——`Airkey-B156` 与 `Airkey-C07E` 均已实机刷入 **`v4.27.0`** 3 车道双向固件并通过回读校验（与 `v4.28.0`–`v4.29.0` 固件功能 100% 一致无需重刷）：
> - **BLE 广播名与版本同步**：`Airkey-<MAC后4位>`（App 扫描仍兼容旧名 `CareKey` / `ESP32` / `键盘终端`），统一 `version.json` 驱动 `STATUS:FW=X.Y.Z`；
> - **GATT 特征与 V2 图文双扩容**：`0x1237`（`v4.17.0` 优先极速流式 Notify / 兼容 Indicate）叠加 **BLE 5.0 2M PHY + 251B DLE + 7.5–15ms 低延迟连接间隔 + 520B NimBLE 缓冲池** 与 `MTU=517` + 128 KiB PSRAM 分级缓冲 + 端到端 Raw Deflate 384 KiB 文本双向同步，高速透传 PC 剪贴板 `AKIMG` 1–6 卷高清 JPEG 图片（最高 ~720 KiB），低 MTU=23 自动拆分 `STATUS:CLIP2` 等状态通知；
> - **USB 双 Profile**：`keyboard_only`（纯单向标准键盘）与 `bidirectional_hid`（独立 VID/PID `0x303A:0x4012`、`bcdDevice=0x0200`，接口 0 键盘 + 接口 1–3 三车道并行 64B Vendor Raw HID `0xFF00/0xFF01/0xFF02`，含 `tud_mount/umount` KVM 瞬断快速重置）；
> - **中文编码命令与防乱码保底**：收敛为 `UMOD:2`（`Windows · GBK（默认免脚本）`，默认 10 档满速 + 滚键开 + 数字小键盘直出，识别 Windows 自动保底回 GBK）与 `UMOD:4`（`兜底 · 钩子翻译 V3` 双键和弦 + `HOOKB:` 透传），并新增 `TEXTN:`、`KEY_ROLL:`、`CLIP_CAP:2`、`PASTE_*` 与 `DEBUG`；
> - **低功耗与多板型配置**：固件模块化为 `bridge.c` / `ble_gatt.c` / `usb_keyboard.c` / `raw_hid_clip.c` / `nvs_prefs.c` / `protocol_core.c` / `rgb_led.c` + `airkey_version.h`，GPIO0 `BOOT` 急停下降沿中断唤醒，`PING`/`HELLO` 不刷新 2 分钟夜间息灯计时，并提供 `firmware/sdkconfig.zero_n8r8.defaults` 支持 8MB Flash / 8MB Octal PSRAM；最新构建与验证状态请以 [STATUS.md](STATUS.md) 为准。

> 核查基线：
> - 固件源码：`carekey-suite-lite/terminals/sources/multi-target-6/esp32_bridge_firmware/`
> - 预编译参考固件：`carekey-suite-lite/releases/v4.0-test30-lite7/firmware/ESP32-S3-SuperMini-0001-bridge-merged.bin`
> - 目标开发板：**Waveshare ESP32-S3-Zero**（标准版 `ESP32-S3FH4R2`）

---

## 一、双 App 兼容性核查结论：**完全适配**

经逐文件对比 `carekey-suite`（`medical-record-app-v4`，Clinical 临床版）与 `carekey-suite-lite`（`lite-input`，Lite 轻量版）的 Android 端通信代码：

| 核查项 | CareKey Clinical (`medical-record-app-v4`) | CareKey Lite (`lite-input`) | Lite 固件 (`bridge.c`) | 兼容性 |
| :--- | :--- | :--- | :--- | :---: |
| **GATT Service UUID** | `00001234-0000-1000-8000-00805f9b34fb` | 完全一致 | `0x1234` | 一致 |
| **写命令特征 UUID** | `00001235-0000-1000-8000-00805f9b34fb` | 完全一致 | `0x1235` | 一致 |
| **状态通知特征 UUID** | `00001236-0000-1000-8000-00805f9b34fb` | 完全一致 | `0x1236` | 一致 |
| **设备广播名匹配** | `TerminalRegistry.kt` 含 `"ESP32蓝牙键盘终端"` | `TerminalRegistry.kt` 完全一致（diff 为空） | 默认 `"ESP32蓝牙键盘终端-0001"` | 一致 |
| **协议命令集** | `TEXT:` / `KEY:` / `MOD:` / `UNI:` / `UMOD:` / `SPEED:` / `STOP` | 完全一致（`OutputRouter.kt` diff 为空） | 全部实现，包含 `UMOD:0..3` | 一致 |
| **发送与 ACK 机制** | 批量分块 `sendText()` 下发，忽略普通 `OK` 通知 | `LiteKeyboardActivity` 逐字 `sendTextAwait()` 等待每条命令回复 `OK` | 每条命令执行完均 `notify_status("OK")` | 向上兼容 |

**结论**：同一块刷入 `lite-input` 固件的 ESP32-S3-Zero，可以直接同时适配 **CareKey Lite** 和 **CareKey Clinical** 两个 Android App（且两款 App 包名独立，可在同一手机并存）。

> **重要提醒**：`medical-record-app-v4` 分支自带的旧版固件**未实现 GBK 模式**（`UMOD:2` 会返回 `ERR:UNI_MODE_NOT_READY`），因此即使使用 Clinical 临床版 App，板子上也必须刷 `lite-input` 分支的固件。

---

## 二、Waveshare ESP32-S3-Zero 硬件兼容性核查结论：**完全兼容**

### 1. 源码与配置逐项核对

| 硬件维度 | Waveshare ESP32-S3-Zero（标准版） | Lite 固件 (`sdkconfig.defaults` / `bridge.c`) | 兼容性判定 |
| :--- | :--- | :--- | :---: |
| **SoC 芯片** | `ESP32-S3FH4R2`（ESP32-S3 QFN56） | `CONFIG_IDF_TARGET="esp32s3"` | 兼容 |
| **Flash 容量与模式** | 内置 **4MB Flash** | `CONFIG_ESPTOOLPY_FLASHSIZE="4MB"`；预编译固件头部实测为 `DIO / 4MB / 80MHz / chip_id=9` | 兼容 |
| **PSRAM 容量与模式** | 内置 **2MB Quad PSRAM** | `CONFIG_SPIRAM=y` + `CONFIG_SPIRAM_MODE_QUAD=y`；启动申请 512KB 缓冲，失败时自动降级为 32KB 内部 RAM | 兼容 |
| **原生 USB 引脚** | Type-C 直连 `GPIO19 (D−)` / `GPIO20 (D+)` | TinyUSB `external_phy = false`（使用芯片固定内部 USB PHY，自动占用 GPIO19/20） | 兼容 |
| **Console 日志口** | 丝印 TX=`GPIO43`，RX=`GPIO44`（UART0） | `CONFIG_ESP_CONSOLE_UART_DEFAULT=y`、`SECONDARY_NONE=y`，把原生 USB 完全让给 HID | 兼容 |
| **实体按键 GPIO** | `BOOT` 键接 `GPIO0` | `bridge.c` 唯一配置的 GPIO 为 `BOOT_BTN_GPIO = GPIO_NUM_0`（下降沿急停） | 兼容 |
| **板载 RGB LED** | WS2812 接 `GPIO21` | 原版固件未操作 `GPIO21` | 无冲突（可后续扩展为状态指示灯） |
| **2.4G 天线 / BLE** | 板载陶瓷天线，支持 Bluetooth 5 (LE) | NimBLE Peripheral 模式 | 兼容 |

### 2. 预编译固件二进制头核实

已对搬迁的 `prebuilt/lite7-fast/ESP32-S3-SuperMini-0001-bridge-merged.bin`（750,576 字节）做镜像头校验：
- Bootloader `@0x0`：`magic=0xe9`，`flash_mode=DIO`，`flash_size=4MB`，`flash_freq=80MHz`，`chip_id=9 (ESP32-S3)`
- App `@0x10000`：`magic=0xe9`，`chip_id=9 (ESP32-S3)`

### 3. 硬件版本注意事项

- 以上结论默认针对标准版 **ESP32-S3-Zero（4MB Flash / 2MB Quad PSRAM）**。
- 如果实际采购的板子是升级版 **ESP32-S3-Zero-N8R8（8MB Flash / 8MB Octal PSRAM）**：
  - 4MB DIO 固件通常也能刷入启动（PSRAM 识别失败会走 `bridge.c` 第 952 行自动降级至 32KB 内部 RAM 缓冲）；
  - 若想启用 8MB Octal PSRAM 与 8MB Flash，只需修改 `sdkconfig.defaults` 为 `8MB` + `CONFIG_SPIRAM_MODE_OCT=y` 重新编译即可。
- 当前结论基于源码与固件镜像静态审计，**尚未在 ESP32-S3-Zero 真机上完成烧录与实测**。
