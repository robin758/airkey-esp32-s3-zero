# 硬件兼容性与双 App 协议核查报告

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
