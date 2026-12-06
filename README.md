# Airkey ESP32-S3-Zero 蓝牙转 USB HID 桥接固件项目

本项目基于 `mechanismlab/carekey-suite`（`lite-input` 分支）的 ESP32-S3 桥接固件进行移植、审计与后续优化，面向 **Waveshare ESP32-S3-Zero** 开发板，用于在医院隔离内网的简体中文 Windows 电脑上通过标准 USB HID 键盘录入病历文字。

## 核心链路

```text
Android 手机（Airkey 双向临床版）
    ▲│  BLE GATT 0x1234（0x1235 写命令 / 0x1236 状态 / 0x1237 双向剪贴板回传）
    │▼
Waveshare ESP32-S3-Zero（ESP32-S3FH4R2，4MB Flash + 2MB Quad PSRAM）
    ▲│  原生 USB HID（免驱：接口 0 标准键盘 + 可选接口 1 64B Vendor Raw HID）
    │▼
Windows 10/11（HIS / 个人电脑）与 macOS（单文件脚本 Ctrl+Alt+C / Control+Option+C 一键回传）
```

## 目录结构

- [docs/STATUS.md](docs/STATUS.md) — **当前项目进度、验证状态与 AI 交接快照**
- [docs/DEVLOG.md](docs/DEVLOG.md) — **项目开发日志（里程碑演进、架构决策与踩坑复盘）**
- [docs/REQUIREMENTS.md](docs/REQUIREMENTS.md) — 需求说明书（业务场景、约束、功能目标与验收标准）
- [docs/DEVELOPMENT_PLAN.md](docs/DEVELOPMENT_PLAN.md) — 双向剪贴板回传架构设计与分阶段计划
- [docs/HARDWARE_COMPATIBILITY.md](docs/HARDWARE_COMPATIBILITY.md) — ESP32-S3-Zero 硬件兼容性与双 App 协议核查报告
- [docs/FIRMWARE_REVIEW.md](docs/FIRMWARE_REVIEW.md) — 原版固件代码审计与优化建议清单
- `firmware/` — ESP32-S3-Zero 专属 ESP-IDF 固件源码（支持 `keyboard_only` 纯单向与 `bidirectional_hid` 双向剪贴板双 Profile 隔离构建）
- `tools/` — Windows / macOS 双向剪贴板单文件助手（`Airkey_Clipboard_Win.bat` / `Airkey_Clipboard_Mac.command`）、跨平台纯键盘翻译钩子（`Airkey_Hook_Win.bat` / `Airkey_Hook_Mac.command`）与 WebHID 调试页，详见 [tools/README.md](tools/README.md)
- `android/` — 基于 Jetpack Compose + Material 3 Expressive（Orion 风格）打造的 Airkey Android 客户端源码（支持 **4 Tab 临床分块工作台与患者档案 `.md` 导出** + 持久化记忆的 **3 Tab 极简快速输入模式**，内置三层可编辑临床模板树、按日期折叠病程时间轴、按需 `INTERNET` 可选 AI 润色/拆块且 API Key 由 Android Keystore `AES-GCM` 加密保存、零外部存储权限且禁用云备份、双链路 BLE+USB 状态指示与 USB 未挂载发字拦截、静默自动重连、`0x1237` 动态开关、按宿主机系统自动切换编码、双向瞬发粘贴优先与动态批次极速打字降级、快捷微键、`ASCII_ALT`/`DEBUG` 诊断及离线 PC 脚本一键键入部署，向下兼容单向固件）
- `.github/workflows/` — GitHub Actions 云端自动构建工作流（固件双 Profile、Airkey Android APK 与 PC/离线引导脚本自动化校验）
- `scripts/` — 本地构建脚本 [build_zero.sh](scripts/build_zero.sh)、烧录脚本 [flash_zero.sh](scripts/flash_zero.sh)、离线引导脚本生成器 [gen_android_bootstrap_assets.py](scripts/gen_android_bootstrap_assets.py) 及原版参考脚本

## 双固件 Profile 说明

- **`keyboard_only`（纯单向标准键盘）**：仅枚举 1 个标准 `HID Keyboard Device`，保持原单向安全边界。
- **`bidirectional_hid`（双向剪贴板扩展，用于个人电脑或经授权环境）**：使用独立 USB PID（`0x303A:0x4012`），枚举为 `HID Keyboard (接口 0)` + `Vendor Raw HID 64B (接口 1, UsagePage 0xFF00)`，无 U 盘/MTP/串口，并在 BLE `0x1234` 下新增 `0x1237` 特征值，实现「Windows/macOS 剪贴板 → ESP32-S3-Zero → Android 手机」双向回传（单条上限 32 KB，CRC-16/CCITT-FALSE 校验）。
- 两个 Profile 均内置 `STATUS:USB=0/1` 实时挂载上报、2 分钟空闲自动息灯（夜班护眼）与 NVS 偏好断电记忆（模式/速率/`ASCII_ALT`）。

## 云端编译与烧录（无需本地装 ESP-IDF / Android SDK）

1. 在 GitHub 仓库的 **Actions** 中下载最新构建产物：
   - **Build ESP32-S3-Zero Firmware**：分别产出 `ESP32-S3-Zero-zero_4mb-keyboard_only-merged.bin`（纯单向）与 `ESP32-S3-Zero-zero_4mb-bidirectional_hid-merged.bin`（双向版）；
   - **Build Airkey Android APK**：按 `build.gradle` 版本号动态产出 `Airkey-Bidirectional-v<versionName>.apk`（当前 `v4.2.0`，包名 `com.airkey.app`，约 6.1 MB，零存储权限、按需 `INTERNET` 仅用于用户主动点击 AI 润色/模型拉取，Orion 风格 Material 3 Expressive UI，支持三层临床模板树、病程/评估/沟通/其他 4 栏目按日期多条折叠时间轴、入院语音采集拆块、首程/评估/沟通/出院全闭环一键 AI 生成与首程病例特点自动引用、9 场景精简透明 AI 配置与编辑器规则直达、模板块可选 AI 角色与上下文绑定、Obsidian `.md` 导出、极简模式切换、顶部双段链路状态、300 条环形运行日志、USB 未连拦截、BLE `0x1237` 动态开关、2-in-Flight 流水线与 `TEXTN:` 多行流式传输、极简 2 项编码（GBK + 跨平台翻译钩子）、按系统自动切换编码、单行防回车跳转、实验性滚键极速开关、瞬发粘贴优先与 4 项纯 ASCII 离线电脑脚本一键键入部署，同时兼容单向与双向固件）。
2. 将 Waveshare ESP32-S3-Zero 进入下载模式：**按住 `BOOT` 键不放 → 点按一下 `RESET` 键 → 松开 `BOOT` 键**。
3. 选择以下任一方式刷入合并固件（烧录地址均为 **`0x0`**）：
   - **浏览器免安装刷机**：用 Chrome / Edge 打开 [Espressif ESP Tool JS](https://espressif.github.io/esptool-js/)，连接开发板串口，地址填 `0x0`，选择对应 `*-merged.bin` 点击 Program。
   - **命令行刷机**：安装轻量工具 `pip3 install esptool` 后执行 `./scripts/flash_zero.sh <merged.bin路径>`。

## Windows / macOS 双系统中文输入说明

同一份固件同时支持 Windows 与 macOS，无需重刷，按场景优先选择以下 3 条极简路径：

1. **首选（双向固件 + 已开剪贴板助手）：瞬发粘贴，完全无视编码**
   - 电脑运行 `Airkey_Clipboard_Win.bat` 或 `Airkey_Clipboard_Mac.command` 后，手机点击发送会自动通过 Raw HID `0xCC` 写入剪贴板并触发 `Ctrl+V` / `Cmd+V` 整段秒出，彻底绕过系统代码页（GBK / UTF-8）与输入法。
2. **Windows 默认 GBK 裸机（医院 HIS，无需任何电脑脚本）：`Windows · GBK（十进制）`**
   - 手机 App 选 **`Windows · GBK（十进制）`**（`UMOD:2`），自动确认小键盘 `NumLock` 通过 `Alt + GBK 机内码` 输出汉字。
   - 若打中文全出问号 `?`，说明该 Windows 开启了 **Beta UTF-8 (CP65001)**（位于 `控制面板 → 区域 → 管理 → 更改系统区域设置`）：既可关闭 Beta UTF-8 并重启，也可直接切到下方 **「通用 · 钩子翻译」** 彻底免疫编码差异。
3. **Windows Beta UTF-8 / macOS / 纯键盘零误触：`通用 · 钩子翻译（Win / Mac 零误触）`**
   - 电脑运行单文件纯键盘翻译钩子（Windows：`tools/windows/Airkey_Hook_Win.bat`，免管理员静默托盘；macOS：`tools/macos/Airkey_Hook_Mac.command`，首次需在「系统设置 → 隐私与安全性 → 辅助功能」勾选终端），手机选 **`通用 · 钩子翻译`**（`UMOD:4`）。
   - 原理：键盘以 `F19 + Base32(UTF-8 + CRC16) + F20` 纯无修饰键帧发送，电脑端钩子在系统底层静默拦截并直接注入 Unicode 文本——**彻底告别十六进制模式误触 `Alt+D/E/F` 快捷键、无需切换 macOS「Unicode 十六进制输入法」、无视 GBK/UTF-8 与中英文输入法**，且同时兼容 `keyboard_only` 纯键盘固件、`bidirectional_hid` 固件与手机蓝牙直连 HID；无网电脑还可通过手机 App「离线部署电脑脚本」用纯键盘直接键入还原。

## RGB 状态灯说明（GPIO21）

| 状态 | 灯光表现 |
| :--- | :--- |
| 急停触发（1.2 秒） | 红灯快闪 |
| HID 发送超时 / 异常 / 回传失败 | 紫红闪烁 |
| 电脑剪贴板回传成功（0.5 秒） | 亮白青双闪 |
| 正在输出文字 | 绿灯快闪 |
| 手机 BLE 已连接就绪 | 蓝青灯常亮（空闲 2 分钟自动息灯，有操作即亮） |
| USB 已挂载，等待手机连接 | 琥珀黄慢闪（空闲 2 分钟自动息灯） |
| 仅供电未挂载 USB | 暗红慢闪（空闲 2 分钟自动息灯） |

> 若真机测试红绿颜色互换，在 GitHub Actions 点击 **Run workflow** 将 `rgb_order` 切换为 `grb` 重新构建即可。

## 上游项目与许可

本项目基于 [mechanismlab/carekey-suite](https://github.com/mechanismlab/carekey-suite)（`lite-input` 分支，MIT License）的 ESP32-S3 桥接固件派生优化，沿用 [MIT License](LICENSE)。

## 当前状态

- [x] 完成需求整理、硬件兼容性核查、双 App 协议核查与代码审计文档
- [x] 完成 P0 + P1 单向键盘优化（空格修复、HID 互斥锁与超时看门狗、急停彻底化、换机重置 `NumLock/CapsLock`、`CapsLock` 自动大小写补偿、断线残片清理、USB 英文描述符解耦、GPIO21 RGB 状态灯、MAC 后 4 位命名、Windows GBK + macOS 十六进制双系统中文）
- [x] 完成双向剪贴板回传全栈开发、CareKey Lite Clinical（三层临床模板树 + 按日期病程 + 透明可配 AI 助手）及全栈 P0/P1/P2 深度审计加固（固件 GAP/GBK/缓冲、Win Overlapped I/O 与 macOS IOKit、Android Keystore 加密与 GATT 队列/ViewModel 拆分/小批次发送）
- [x] 完成云端 GitHub Actions 双 Profile 固件（`keyboard_only` / `bidirectional_hid`）、Airkey Android APK（`v4.2.0`）与 PC 剪贴板助手/翻译钩子脚本全绿校验，并完成本机 `dist/` 产物 SHA-256 核验
- [ ] 待完成 ESP32-S3-Zero 真机烧录、Android 手机装包与端到端实测验收
