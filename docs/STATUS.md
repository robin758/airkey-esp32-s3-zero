# 项目进度与 AI 交接快照（Status & Handoff）

> 更新日期：2026-12-03  
> 公开仓库：`https://github.com/robin758/carekey-esp32-s3-zero`  
> 当前开发分支：`feat/clinical-templates`（Commit `246f1e6`，`main` 保持 `ea0e120` 稳定不动）  
> 详细演进与踩坑复盘见 [DEVLOG.md](DEVLOG.md)  
> 最近一次云端构建全绿：
> - 固件双 Profile（ESP-IDF `v5.2.2`）：Actions Run `46843185304`（`keyboard_only` + `bidirectional_hid`，固件源码自 `54312f5` 起未改动）
> - CareKey Lite 3.7 临床 AI 闭环测试版 APK（`feat/clinical-templates` 分支，按需 `INTERNET` 仅用于用户主动点击 AI 操作，零存储权限；新增 AI 提示词默认留空 + 3 套预设可选、极简模式 AI 润色、入院病史统一语音采集框 AI 一键拆块与 5 大模板块「特异性前置+模板去冲突补全」、首次病程 5 块拆分与依入院一键生成特点/初诊/依据 + 鉴别诊断扩展 + 诊疗计划留空可单块润色、防误覆盖轻确认与整批撤销、点选式日历/时钟选择器、病程默认全部折叠单开互斥及自定义命名修复）：Actions Run `47143546004`（2m36s，**6.0 MB**，`lite20-clinical`）
> - PC 单文件脚本 & 离线引导脚本还原校验（Win `cmd` + PS 5.1 + macOS IOKit + WebHID）：Actions Run `46816407515`

---

## 1. 目标与边界

- **硬件**：**Waveshare ESP32-S3-Zero**（标准版 `ESP32-S3FH4R2`，4MB Flash + 2MB Quad PSRAM）。
- **双 Profile 隔离架构**：
  1. **`keyboard_only`（纯单向标准键盘）**：仅枚举 1 个标准 `HID Keyboard Device`，保持原单向安全边界。
  2. **`bidirectional_hid`（双向剪贴板回传，仅用于个人电脑或经授权环境）**：使用独立 USB VID/PID `0x303A:0x4012`，枚举为 `HID Keyboard (接口 0)` + `Vendor Raw HID 64B (接口 1, UsagePage 0xFF00)`（无 U 盘/MTP/串口），BLE `0x1234` 新增 `0x1237`（优先 Indicate，兼容 Notify），实现「Windows 10/11 & macOS 剪贴板 → ESP32-S3-Zero → Android 手机」回传。
- **硬性红线**：公开仓库严禁写入个人真实邮箱、本机绝对路径、Token、密码或真实患者信息（本地 git 保持 GitHub noreply 邮箱）。

---

## 2. 已完成工作清单

- [x] **单向键盘基线（P0 + P1）**：GBK 汉字表 + macOS 十六进制模式、空格修复、HID 互斥锁与超时看门狗、物理 `BOOT` + BLE `STOP` 彻底急停、拔插重置 `NumLock/CapsLock`、`CapsLock` 自动大小写补偿、断线残片清理、MAC 后 4 位蓝牙后缀、`GPIO21` WS2812 RGB 状态灯。
- [x] **ESP32-S3-Zero 双向 HID 固件（`ENABLE_BIDIRECTIONAL_HID=1`）**：
  - `firmware/sdkconfig.bidirectional_hid.defaults`（`CONFIG_TINYUSB_HID_COUNT=2`）；
  - `firmware/main/bridge.c` 实现双接口 TinyUSB 描述符（独立 PID `0x4012`）、64B Raw HID 帧解析（`START/DATA/END/CANCEL/PING` + CRC-16/CCITT-FALSE，上限 32 KB）、PSRAM 缓冲、`clip_tx_task` 按协商 MTU 分片并通过 `0x1237` Indicate (`BLE_HS_EDONE`) / Notify 推送至手机、亮白青双闪回传灯效，以及 `STATUS:USB=0/1` 实时推送、2 分钟空闲自动息灯（夜班护眼）与 NVS 偏好断电记忆（`umod`/`speed`/`aalt`/`mhex`）；
  - `.github/workflows/build-firmware.yml` 支持双 Profile 矩阵自动构建与 `workflow_dispatch` 单选/双选。
- [x] **Windows 10/11 与 macOS 单文件零依赖 HID 快捷键脚本 + 离线纯 ASCII 引导部署 + WebHID 调试页（`tools/` + `scripts/gen_android_bootstrap_assets.py`）**：
  - `tools/windows/CareKey_Clipboard_Win.bat`：唯一自包含单文件（纯明文 `.bat` 内嵌 PowerShell 5.1 + C# 5.0 调 `SetupAPI`/`hid.dll`/`RegisterHotKey`），双击静默驻留托盘，仅注册 `Ctrl+Alt+C` 一键复制并发送（无新选中时兜底发已有剪贴板）；
  - `tools/macos/CareKey_Clipboard_Mac.command`：唯一自包含单文件（内嵌纯系统 `python3` + `ctypes` 调 `IOKit.framework`，无需第三方库与输入监控权限），在自带「快捷指令」里绑定 `Control+Option+C` 即静默复制并发送，Finder 直接双击则打开检测/测试菜单；
  - `scripts/gen_android_bootstrap_assets.py`：自动将两份 PC 脚本压缩封装为 100% 纯 ASCII 且带 SHA-256 校验的离线引导脚本打入 APK（`Deploy_CareKey_Win.bat` / `Deploy_CareKey_Mac.command`），供无网/无 U 盘电脑通过 ESP32 键盘直接键入保存、改后缀双击即可原地还原运行；
  - `tools/web/clipboard-debug.html` + `serve.sh`：Chrome/Edge WebHID 调试台。
- [x] **CareKey Lite 3.2 Orion 风格 Material 3 Expressive Android App（`android/` + 云端打包）**：
  - 基于 Jetpack Compose + Material 3 Expressive（`material3:1.5.0-alpha15` + `MotionScheme.expressive()`）打造，支持 **4 Tab 临床分块模式（输入 / 患者 / 收件箱 / 设置）** 与设置页持久化记忆的 **3 Tab 极简模式（单框快速输入 + 一键沉浸放大编辑 / 收件箱 / 设置）** 切换；首屏默认 **Ocean 海洋青（浅色）**，内置 5 档明暗、6 套精选调色板、Android 12+ Material You 壁纸动态取色与全新 **方案 A 三元几何键帽自适应图标**；
  - 临床自由分块工作台与患者归档（`PatientNotesStore.kt` / `BlockWorkspaceScreen.kt` / `BlockEditorScreen.kt` / `PatientsTabScreen.kt`）：纯本地离线存储，每名患者自由增删改分块、单块全屏放大沉浸录入、单块发送与「全部信息块带 `【块标题】` 发送」、收件箱「存为新块」自动建块、患者搜索与全屏复盘，以及通过 Android SAF 零权限导出兼容 **Obsidian** 的 `.md` 文件（YAML Frontmatter + H1/H2）；
  - 顶部双段双链路状态药丸（`手机↔硬件` ｜ `硬件↔电脑`）+ 冷启动静默自动重连 + **USB 未挂载发字前置拦截** + 设置页 **「运行日志（本次连接）」**（纯内存 300 条环形上限、下次新连接自动清空、隐私脱敏不含病历正文、按链路/错误筛选、一键复制与 SAF 导出 `.txt`）；
  - 集成一键粘贴（轻点粘贴 / 长按直接粘贴并发送）、5 枚高频编辑微键（`回车`/`退格`/`Tab`/`撤销`/`全选`，自动适配 Win `Ctrl` 与 Mac `Cmd`）、发送中 M3E 波浪进度条（`LinearWavyProgressIndicator`）、`ASCII_ALT` / `MAC_HEX` 开关、硬件 `DEBUG` 结构化诊断抽屉，以及 3 秒倒计时按行批量键入的「离线部署电脑脚本」抽屉；
  - `BoardBleManager.kt` 实现 `0x1236` → `0x1237` 级联 CCCD 订阅与**运行时动态取消/恢复 `0x1237` 订阅开关**（连单向固件自动兼容降级，兼容 Android 9–15）；
  - `PcClipboardStore.kt` 实现 CRC-16 重组、最近 20 条持久化历史、独立「自动写入手机剪贴板」开关与后台通知「一键复制」；无 `INTERNET` 与存储权限，由 `.github/workflows/build-android.yml` 产出 **5.4 MB** 的 `CareKey-Lite-Bidirectional-v4.0-test30-lite14-orion.apk`。

---

## 3. 当前验证状态（严禁虚报）

- **已验证（编译与自动化脚本自检）**：
  - GitHub Actions `espressif/idf:v5.2.2` 双 Profile 固件编译通过（Run `46843185304`；本地 `dist/` 对应 Run `46816407567` 同源码镜像，`SHA256SUMS.txt` 全部 `OK`）；
  - GitHub Actions `ubuntu-latest` CareKey Lite 3.2 零联网权限 APK 编译通过（Run `46856372610`，5.4 MB），本地拉取后 `SHA256SUMS.txt` 校验 `OK` 且内置 Win/Mac 离线脚本校验齐全；
  - GitHub Actions `windows-latest`（原生 `cmd.exe` 运行 `CareKey_Clipboard_Win.bat --self-test` 与 `Deploy_CareKey_Win.bat --extract-only` + `fc /b` 字节级比对）与 `macos-latest`（`CareKey_Clipboard_Mac.command --self-test`、`Deploy_CareKey_Mac.command --extract-only` + `cmp -s` 字节级比对与 WebHID HTML CRC16）全部通过（Run `46816407515`）；
  - 本机 macOS 手动验证系统自带「Unicode 十六进制输入」`Option + 533b` 输出「医」，以及本机 `Deploy_CareKey_Mac.command --extract-only` 还原字节一致。
- **尚未验证（待真机实测）**：
  - **尚未在 ESP32-S3-Zero 真机上烧录 `keyboard_only` 或 `bidirectional_hid` 固件并完成实机联调**；
  - 尚未在真实 Windows 10/11、macOS 与 Android 手机之间完成端到端双向剪贴板传输、离线键盘键入部署脚本及 Windows HIS 文本框实测。

---

## 4. 下一步真机联调验收清单

1. **刷机与装 App**：
   - 将 `ESP32-S3-Zero-zero_4mb-bidirectional_hid-merged.bin`（单份固件即完整包含单向打字 + 双向剪贴板）通过 `https://espressif.github.io/esptool-js/` 从偏移 `0x0` 刷入板子；
   - 在 Android 手机安装 `CareKey-Lite-Bidirectional-v4.0-test30-lite14-orion.apk`（5.4 MB，零联网/零存储权限），检查顶部双段链路状态（`手机↔硬件` ｜ `硬件↔电脑`）、设置页文字完整显示与「运行日志」复制/导出 `.txt`、极简模式「放大」沉浸输入、临床分块与 Obsidian `.md` 导出、USB 未连电脑发字前置拦截及 `0x1237` 实时开关。
2. **单向打字、控制键与硬件运维验证（手机 → 电脑）**：
   - 验证 RGB 灯色（若红绿反色在 Actions 选 `rgb_order = grb` 重编）、2 分钟静默空闲自动息灯与操作唤醒，以及拔插重启后 NVS 偏好（模式/速度/`ASCII_ALT`）断电记忆；
   - 验证一键粘贴（轻点/长按直发）、`回车`/`退格`/`Tab`/`撤销`/`全选` 快捷微键（Win 走 `Ctrl`、Mac 走 `Cmd`），以及设置抽屉「硬件状态诊断（DEBUG）」输出；
   - macOS 切「Unicode 十六进制输入」+ App 选「十六进制」测试中英数混排与急停；
   - Windows 10/11（记事本 / Word / HIS）测试 GBK 模式、`NumLock`/`CapsLock` 自动适配及开启设置抽屉「防输入法干扰（`ASCII_ALT`）」的效果。
3. **离线电脑脚本键入部署验证**：
   - 在未联网/无脚本的 Windows（记事本）或 macOS（文本编辑纯文本模式）打开空白文档，在 App 设置抽屉点击「离线部署电脑脚本」→ 选对应平台 → 3 秒倒计时内点入文本框 → 等待按行键入完成并保存为 `.bat` / `.command` → 双击运行验证 SHA-256 校验通过并原地还原出可执行脚本。
4. **双向剪贴板验证（电脑 → 手机）**：
   - Windows 双击 `CareKey_Clipboard_Win.bat` 启动托盘，右键检测状态后选中文字按 `Ctrl+Alt+C` 实测一键复制并发送到手机；
   - macOS 双击 `CareKey_Clipboard_Mac.command` 检测设备，或通过「快捷指令」绑定 `Control+Option+C` 实测纯 HID 回传（含中文、多行、5 KB 长文、Emoji、前台自动写剪贴板、切后台点通知复制）；
   - 验证断线/未连手机时错误提示准确、打字与剪贴板回传交替无卡死。
