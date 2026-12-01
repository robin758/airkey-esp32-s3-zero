# CareKey ESP32-S3-Zero 蓝牙转 USB HID 桥接固件项目

本项目基于 `mechanismlab/carekey-suite`（`lite-input` 分支）的 ESP32-S3 桥接固件进行移植、审计与后续优化，面向 **Waveshare ESP32-S3-Zero** 开发板，用于在医院隔离内网的简体中文 Windows 电脑上通过标准 USB HID 键盘录入病历文字。

## 核心链路

```text
Android 手机（Lite 版 / Clinical 临床版）
    │  BLE GATT（Service 0x1234 / Cmd 0x1235 / Status 0x1236）
    ▼
Waveshare ESP32-S3-Zero（ESP32-S3FH4R2，4MB Flash + 2MB Quad PSRAM）
    │  原生 USB HID 键盘（TinyUSB，免驱，支持 GBK / Alt+X / 十进制 / 十六进制）
    ▼
简体中文 Windows 内网电脑（HIS 电子病历输入框）
```

## 目录结构

- [docs/STATUS.md](docs/STATUS.md) — **当前项目进度、验证状态与 AI 交接快照**
- [docs/REQUIREMENTS.md](docs/REQUIREMENTS.md) — 需求说明书（业务场景、约束、功能目标与验收标准）
- [docs/HARDWARE_COMPATIBILITY.md](docs/HARDWARE_COMPATIBILITY.md) — ESP32-S3-Zero 硬件兼容性与双 App 协议核查报告
- [docs/FIRMWARE_REVIEW.md](docs/FIRMWARE_REVIEW.md) — 原版固件代码审计与优化建议清单
- `firmware/` — 基于 `carekey-suite-lite` 优化后的 ESP32-S3-Zero 专属 ESP-IDF 固件源码（已修复 P0 缺陷并新增 GPIO21 RGB 状态灯）
- `.github/workflows/build-firmware.yml` — GitHub Actions 云端自动编译工作流（无需本地安装 ESP-IDF，支持手动切换板型/灯色/编号/防输入法参数）
- `scripts/` — 本地构建脚本 [build_zero.sh](scripts/build_zero.sh)、烧录脚本 [flash_zero.sh](scripts/flash_zero.sh) 及原版参考脚本

## 云端编译与烧录（无需本地装 ESP-IDF）

1. 在 GitHub 仓库的 **Actions → Build ESP32-S3-Zero Firmware** 中下载最新构建产物（`ESP32-S3-Zero-zero_4mb-bridge-merged.bin`），或点击 **Run workflow** 按需自选配置重新编译。
2. 将 Waveshare ESP32-S3-Zero 进入下载模式：**按住 `BOOT` 键不放 → 点按一下 `RESET` 键 → 松开 `BOOT` 键**。
3. 选择以下任一方式刷入合并固件（烧录地址均为 **`0x0`**）：
   - **浏览器免安装刷机**：用 Chrome / Edge 打开 [Espressif ESP Tool JS](https://espressif.github.io/esptool-js/)，连接开发板串口，地址填 `0x0`，选择 `ESP32-S3-Zero-zero_4mb-bridge-merged.bin` 点击 Program。
   - **命令行刷机**：安装轻量工具 `pip3 install esptool` 后执行 `./scripts/flash_zero.sh <merged.bin路径>`。

## Windows / macOS 双系统中文输入说明

同一份固件默认同时支持 Windows 与 macOS，无需重刷，只需在手机 App 切换中文模式：

- **Windows（医院 HIS 首选）**：手机 App 选 **`GBK`** 模式，电脑无需更改任何设置，自动开启小键盘 `NumLock` 输出汉字。
- **macOS**：在 Mac 输入法里启用并切换到系统自带的 **「Unicode 十六进制输入」**，手机 App 选 **`十六进制`** 模式即可直接打出汉字和标点（默认 `DEFAULT_HEX_MODE_FOR_MACOS=1`）。

## RGB 状态灯说明（GPIO21）

| 状态 | 灯光表现 |
| :--- | :--- |
| 急停触发（1.2 秒） | 红灯快闪 |
| HID 发送超时 / 异常 | 紫红闪烁 |
| 正在输出文字 | 绿灯快闪 |
| 手机 BLE 已连接就绪 | 蓝青灯常亮 |
| USB 已挂载，等待手机连接 | 琥珀黄慢闪 |
| 仅供电未挂载 USB | 暗红慢闪 |

> 若真机测试红绿颜色互换，在 GitHub Actions 点击 **Run workflow** 将 `rgb_order` 切换为 `grb` 重新构建即可。

## 上游项目与许可

本项目基于 [mechanismlab/carekey-suite](https://github.com/mechanismlab/carekey-suite)（`lite-input` 分支，MIT License）的 ESP32-S3 桥接固件派生优化，沿用 [MIT License](LICENSE)。

## 当前状态

- [x] 完成需求整理与文档落盘
- [x] 完成双 App（`CareKey Lite` / `CareKey Clinical`）BLE 协议兼容性核查
- [x] 完成 Waveshare ESP32-S3-Zero 硬件逐项兼容性核查
- [x] 完成 P0 + P1 固件代码优化（空格修复、HID 互斥锁与超时看门狗、急停彻底化、换机重置 NumLock/CapsLock、`CapsLock` 自动大小写补偿、断线残片自动清理、USB 英文描述符解耦、GPIO21 RGB 状态灯、MAC 后 4 位唯一命名、可选 `ASCII_ALT` 模式）
- [x] 配置 GitHub Actions 云端自动编译工作流与本地刷机脚本
- [ ] 待完成 ESP32-S3-Zero 真机烧录与 Windows HIS 实测验收
