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
- `firmware/` — ESP32-S3-Zero 专属 ESP-IDF 模块化固件源码（`bridge.c` / `ble_gatt.c` / `usb_keyboard.c` / `raw_hid_clip.c` / `nvs_prefs.c` / `protocol_core.c` / `rgb_led.c`，支持 `keyboard_only` 纯单向与 `bidirectional_hid` 双向剪贴板双 Profile 隔离构建）
- `tools/` — Windows / macOS 双向剪贴板单文件助手（`Airkey_Clipboard_Win.bat` / `Airkey_Clipboard_Mac.command`）、跨平台纯键盘翻译钩子（`Airkey_Hook_Win.bat` / `Airkey_Hook_Mac.command`）与 WebHID 调试页，详见 [tools/README.md](tools/README.md)
- `android/` — 基于 Jetpack Compose + Material 3 Expressive（Orion 风格）打造的 Airkey Android 客户端源码（默认开启并记忆 **3 Tab 极简快速输入模式**，支持切换 **4 Tab 临床分块工作台与患者档案 `.md` 导出**，内置精简通用科室/通用模板 9 类标准文书、按日期折叠病程时间轴、**AI 双模式共存**——支持按需 `INTERNET` 直连 DeepSeek 等 API 且 API Key 由 Android Keystore `AES-GCM` 加密保存，同时支持零 API **手机 AI App 一键接力**唤起 ChatGPT / Gemini / DeepSeek App / 豆包并复制或系统分享自动解析回填含 JSON 拆块、零外部存储权限且禁用云备份、底部悬浮药丸像素陪伴宠物（默认蜡笔小新 / 可切小橘猫，支持状态联动、台词轮播与浮升避指拖拽）、双链路 BLE+USB 状态指示与 USB 未挂载发字拦截、静默自动重连、`0x1237` 动态开关、按宿主机系统自动切换编码、双向瞬发粘贴优先与动态批次极速打字降级、快捷微键、`ASCII_ALT`/`DEBUG` 诊断及离线 PC 脚本一键键入部署，向下兼容单向固件）
- `.github/workflows/` — GitHub Actions 云端自动构建工作流（固件双 Profile、Airkey Android APK 与 PC/离线引导脚本自动化校验）
- `scripts/` — 本地构建脚本 [build_zero.sh](scripts/build_zero.sh)、烧录脚本 [flash_zero.sh](scripts/flash_zero.sh)、离线引导脚本生成器 [gen_android_bootstrap_assets.py](scripts/gen_android_bootstrap_assets.py)、自动落盘模板同源校验器 [extract_autodeploy_from_android.py](scripts/extract_autodeploy_from_android.py)、像素小橘猫精灵图生成器 [gen_pixel_pet_sprites.py](scripts/gen_pixel_pet_sprites.py) 与 4 份极简离线模板 `scripts/offline_templates/`（5.6–10.2 KB / 68–117 行）

## 双固件 Profile 说明

- **`keyboard_only`（纯单向标准键盘）**：仅枚举 1 个标准 `HID Keyboard Device`，保持原单向安全边界。
- **`bidirectional_hid`（双向剪贴板扩展，用于个人电脑或经授权环境）**：使用独立 USB PID（`0x303A:0x4012`），枚举为 `HID Keyboard (接口 0)` + `Vendor Raw HID 64B (接口 1, UsagePage 0xFF00)`，无 U 盘/MTP/串口，并在 BLE `0x1234` 下新增 `0x1237` 特征值（`MTU=517` + 128 KiB PSRAM 分级缓冲 + PC/手机端自动 Raw Deflate 压缩），实现双向剪贴板互通：**V2 单条明文上限 `384 KiB`（约 13.1 万纯汉字 / 15–20 万混排，CRC-16/CCITT-FALSE 与严格 UTF-8 校验，内置切窗防误贴保护）**，并 100% 向下兼容 V1 32 KiB 旧端。
- 两个 Profile 均内置 `STATUS:USB=0/1` 实时挂载上报、2 分钟空闲自动息灯（夜班护眼）与 NVS 偏好断电记忆（模式/速率/`ASCII_ALT`）。

## 云端编译与烧录（无需本地装 ESP-IDF / Android SDK）

1. 在 GitHub 仓库的 **Actions** 中下载最新构建产物：
   - **Build ESP32-S3-Zero Firmware**：分别产出 `ESP32-S3-Zero-zero_4mb-keyboard_only-merged.bin`（纯单向）与 `ESP32-S3-Zero-zero_4mb-bidirectional_hid-merged.bin`（双向版）；
   - **Build Airkey Android APK**：按 `build.gradle` 版本号动态产出 `Airkey-Bidirectional-v<versionName>.apk`（当前 `v4.12.0`，包名 `com.airkey.app`，约 5.8 MB，新增 **双向剪贴板 V2：384 KiB 明文上限 / 约 13 万汉字、自动 Raw Deflate 压缩、BLE MTU=517 提速、切窗防误贴提示、超限严禁静默降级打字、收发进度条与 10 万字懒加载渲染**，默认极简模式启动并记忆开关、**支持「DeepSeek API 直连 / 手机 AI App 接力」双模式共存**——底部与各临床入口统一采用 Material 3 分裂按钮（左主区直显简短目标名防截断 + 右 `▾` 尾翼一键切换手机 AI / API 直连），零 API 携 9 场景临床上下文唤起手机 ChatGPT / Gemini / DeepSeek App / 豆包并通过复制切回自动检测或「分享 → 回填到 Airkey 病历」一键解析回填，支持后台持久化恢复、剪贴板元数据去重防 Android 12–15 弹窗误读、入院/首程 JSON 多块拆解预览展开与手改冲突/撤销保护、设置页角落内置按日期开发摘要抽屉、默认开启底部悬浮药丸上沿像素陪伴宠物（默认 `64×64` 像素蜡笔小新，可在「外观与主题」实时切换 `32×32` 像素小橘猫或开关/切换漫步与安静模式，支持 8 组状态联动、双角色专属单点轮播/趴睡/落地台词双行防截断气泡、以及手指拎起浮升避指拖拽与弹性回落）、默认 8 档极速稳定打字、默认开启 `ASCII_ALT` 防中文输入法截胡、零存储权限、按需 `INTERNET` 仅用于用户主动点击 API 润色/模型拉取且强制 HTTPS + Keystore 损坏自愈，Orion 风格 Material 3 Expressive UI，内置精简通用科室/通用模板 9 类标准文书（含现病史发病以来一般情况常规模板、首程病例特点 2–3 行查体概括模板与编辑器「填入一般情况 / 填入查体模板」纯净快捷插句）且支持自由扩展与导入冲突副本选择、病程/评估/沟通/其他 4 栏目按日期多条折叠时间轴、防跳光标防抖编辑器、入院语音采集拆块、首程/评估/沟通/出院全闭环一键 AI 生成与手改冲突保护、9 场景精简透明 AI 配置与编辑器规则直达、Obsidian `.md` 导出、独立文件极简草稿持久化、精简主屏 + 4 个分类二级子页设置（含「隐藏后台通知正文预览」隐私开关）、仅首次 Win/Mac 电脑适配向导、蓝牙直连电脑优先筛选、顶部双段链路状态、300 条环形运行日志、USB 未连拦截、BLE `0x1237` 动态开关、2-in-Flight 流水线与 `TEXTN:` 多行流式传输、极简 2 项编码、按系统自动切换编码、单行防回车跳转、实验性滚键极速开关、动态超时瞬发粘贴优先与 4 项极简纯 ASCII 离线脚本部署（Win 空白 `cmd` + Mac 空白终端均 0 手敲自动落盘「下载」并支持手机直连蓝牙部署翻译钩子；Win 翻译钩子支持右键切换平滑逐字/粘贴加速且保护图片/文件剪贴板与 `Win+V` 不污染），同时兼容单向与双向固件）。
2. 将 Waveshare ESP32-S3-Zero 进入下载模式：**按住 `BOOT` 键不放 → 点按一下 `RESET` 键 → 松开 `BOOT` 键**。
3. 选择以下任一方式刷入合并固件（烧录地址均为 **`0x0`**）：
   - **浏览器免安装刷机**：用 Chrome / Edge 打开 [Espressif ESP Tool JS](https://espressif.github.io/esptool-js/)，连接开发板串口，地址填 `0x0`，选择对应 `*-merged.bin` 点击 Program。
   - **命令行刷机**：安装轻量工具 `pip3 install esptool` 后执行 `./scripts/flash_zero.sh <merged.bin路径>`。

## Windows / macOS 不同场景使用速查

同一份固件同时支持 Windows 与 macOS，无需重刷，按实际环境选最省事的路径即可：

| 使用场景 | 硬件 / 固件要求 | 电脑端准备 | 手机 Airkey 编码设置 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| **① 双向瞬发粘贴（首选）** | `bidirectional_hid` 固件 | 运行剪贴板助手：`Airkey_Clipboard_Win.bat` / `Airkey_Clipboard_Mac.command` | **无需关心编码**（助手在线自动走秒贴） | 约 0.2s 整段秒出，无视 GBK/UTF-8 与输入法；支持 `Ctrl+Alt+C` / `Control+Option+C` 回传剪贴板 |
| **② Windows 默认 GBK 裸机（老 HIS）** | 任意固件 / 手机蓝牙直连 | **零脚本、免配置** | **`Windows · GBK（十进制）`** | 即插即用；未开 Beta UTF-8、小键盘 NumLock 开启即可；可选 `ASCII_ALT` 防输入法截胡 |
| **③ Windows 开了 Beta UTF-8 或 HIS 屏蔽 Alt 码** | 任意固件（含 `keyboard_only`）/ 手机蓝牙直连 | 双击运行 `Airkey_Hook_Win.bat`（免管理员驻留托盘） | **`通用 · 钩子翻译`** | 纯键盘 `F19 + Base32(UTF-8+CRC16) + F20`，**零快捷键误触**；右键可切「平滑逐字 / 粘贴加速 (`Ctrl+V`)」并查看 `OK/丢帧` |
| **④ macOS 纯键盘（不开剪贴板助手）** | 任意固件（含 `keyboard_only`）/ 手机蓝牙直连 | 双击运行 `Airkey_Hook_Mac.command`（首次勾选终端「辅助功能」） | **`通用 · 钩子翻译`** | **无需切换「Unicode 十六进制输入法」**，保持日常简体拼音直接打字 |
| **⑤ 无网 / 禁 U 盘电脑部署脚本** | ESP32-S3-Zero（任意固件）或手机直连蓝牙（仅翻译钩子） | 切英文输入法；**Win 开空白 `cmd` / Mac 开空白「终端」（全程 0 手敲命令）** | 设置 → **「离线部署电脑脚本」** | 内置 4 份极简纯 ASCII 自校验引导脚本（5.6–10.2 KB / 68–117 行），全自动校验落盘「下载」文件夹并弹出文件管理器高亮定位，详情见 [tools/README.md](tools/README.md) |

## 临床 AI 双模式（API 直连 / 手机 AI App 一键接力）

Airkey 内置 9 大临床场景上下文拼装、去重与结构化 JSON 拆块解析（入院拆块、首程生成、诊断依据、鉴别诊断、查房分析/计划、评估与医患沟通、出院诊疗经过、极简润色），支持两种模式并存：

- **API 直连（默认，如 DeepSeek API）**：在「设置 → AI 配置」填入接口与 API Key（Android Keystore `AES-GCM` 加密保存），点击 AI 按钮应用内一步自动出字并支持手改冲突保护与一键撤销。
- **手机 AI App 一键接力（零 API，支持 ChatGPT / Gemini / DeepSeek App / 豆包）**：
  - 无需放弃已配好的 DeepSeek API：在极简输入、单块/沉浸编辑器、入院拆块及病程/评估/沟通卡片的 AI 分裂按钮右侧点击 **`▾` 尾翼**（或长按 AI 主按钮），即可弹出 2×2 面板选择手机已安装的 **ChatGPT / Gemini / DeepSeek App / 豆包**（或系统分享至 Claude/Kimi/元宝、仅复制提示词、单次切用已配 API）；也可在「AI 配置 → 0. 默认 AI 运行方式」切换为默认接力模式；
  - **去程**：自动按当前场景拼好完整提示词并同步写入剪贴板兜底，优先通过 `ACTION_SEND` 预填或直接打开目标 App；
  - **回程**：在外部 AI 生成后点 **「复制」** 切回 Airkey（自动指纹去重弹窗确认，分屏/小窗下可点顶部接力条「从剪贴板回填」），或直接点 **「分享 → 回填到 Airkey 病历」**；单块自动清理 Markdown/`<think>`（保留 `___` 占位符），入院拆块与首次病程自动解析 JSON 填入各分块并完整支持撤销。

> 临床使用提醒：无论使用 API 直连还是消费级 AI App，发送前请务必脱敏（去除患者姓名、住院号、身份证号、电话等敏感信息）。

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
- [x] 完成双向剪贴板回传全栈开发、Airkey（原 CareKey Lite Clinical，三层临床模板树 + 按日期病程 + 9 场景透明 AI 助手）、跨平台纯键盘翻译钩子（`UMOD:4`）、极简离线 ASCII 引导部署（~60% 瘦身 + 记事本防卡顿）及全栈深度审计加固
- [x] 完成全栈架构与代码审查整改（Batches 1–6，含固件模块化与 C99 ASan/UBSan 单测、Android 6 组 JVM 单元测试、Keystore 自愈与 HTTPS/重定向收紧、防跳光标防抖编辑器、通知预览隐私开关、R8 精简与 CI 供应链 SHA 锁定）
- [x] 完成云端 GitHub Actions 双 Profile V2 固件（`keyboard_only` / `bidirectional_hid` + C99 ASan/UBSan 强门禁单测 + 128 KiB PSRAM / MTU 517）、Airkey Android APK（`v4.12.0` + 11 组 75 项 JVM 单测 + `lintLite` 零错误门禁，含双向剪贴板 V2 384 KiB 压缩扩容与防误贴护栏）与 PC 脚本 V1+V2 源码同源落盘校验全绿，完成本机 `dist/` 产物 SHA-256 核验
- [ ] 待完成 Android `v4.12.0` 装包、新版 V2 固件（`7bdd4cb`）刷机与新版 V2 PC 脚本重部署后的真机端到端验收（重点含 1–10 万字长病历 V2 双向压缩同步、MTU 517 速率、切窗防误贴与旧端兼容提示，以及阶段 A/B 稳定性加固、临床模板/AI 分裂按钮/手机 AI 接力/像素蜡笔小新/医院 HIS 1000 字长文与免手敲离线部署）
