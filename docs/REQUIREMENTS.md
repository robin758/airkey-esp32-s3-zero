# 需求说明书

> 更新日期：2026-12-07  
> 适用项目：`airkey-esp32-s3-zero`（当前版本：Android **Airkey v4.3.0** + ESP32-S3-Zero 双 Profile 固件）

## 1. 使用背景与痛点

- **目标电脑环境**：
  - **医院内网电脑**：运行简体中文 Windows（默认代码页 CP936/GBK，或部分新机开启了 Beta UTF-8 / CP65001），通常处于隔离内网、禁用 U 盘与手机文件传输、不便于安装未知驱动或 `.exe`，且主机可能无蓝牙；
  - **个人 / 授权多系统电脑**：Windows 10/11 与 macOS 办公/学习环境，希望兼顾高速录入、免切输入法与双向剪贴板互通。
- **核心业务场景**：临床病历书写与日常跨端文字录入，需要将手机上整理、语音转写或 AI 润色好的文本快速准确地输入到电脑的 **HIS 电子病历系统**、浏览器、Word 或任意编辑器中，并在授权环境下将电脑检查结果快速回传至手机。

## 2. 系统边界与端侧组成

| 角色 | 选型 | 说明 |
| :--- | :--- | :--- |
| **手机端** | Android 手机（Android 9+） | **Airkey**（`com.airkey.app`，Orion Material 3 Expressive）：<br>• 支持 **4 Tab 临床分块工作台**（三层临床模板树、按日期病程/评估/沟通/其他时间轴、可选透明 9 场景 AI、Obsidian `.md` 导出）<br>• 支持持久化记忆的 **3 Tab 极简快速输入模式**<br>• 同时支持 **ESP32-S3-Zero 桥接** 与 **手机蓝牙直连 HID**（并保持 BLE `0x1234` 协议向下兼容） |
| **桥接硬件** | **Waveshare ESP32-S3-Zero** | 主控 `ESP32-S3FH4R2`（4MB Flash + 2MB Quad PSRAM，原生 USB，板载 GPIO21 WS2812 RGB 灯，GPIO0 `BOOT` 急停键） |
| **目标电脑** | Windows 10/11 & macOS | 免驱原生 USB HID：`keyboard_only` 仅识别为标准有线键盘；`bidirectional_hid` 扩展 64B `Vendor Raw HID`（无 U 盘/MTP/串口） |

## 3. 核心功能需求

1. **中英数混合与临床符号录入**：稳定支持简体中文、中文标点、英文字母（自动补偿主机 `CapsLock`）、数字、常用医学符号（含 GBK 缺失上下标 `SpO₂`/`kg/m²`/`•` 安全降级）、空格、Tab 与换行混合输入。
2. **极简 3 层输入策略（彻底解决编码乱码与快捷键误触）**：
   - **优先级 1 · 双向瞬发粘贴（`bidirectional_hid` + PC 剪贴板助手）**：通过 Raw HID `0xCC` 写入电脑剪贴板并硬件触发 `Ctrl+V` / `Cmd+V`，整段约 0.2 秒秒出，**完全绕过系统编码与输入法**，离线自动降级为纯键盘打字；
   - **优先级 2 · `Windows · GBK（十进制）`（`UMOD:2`，默认中文 Win / 老 HIS 零脚本裸机）**：`Alt + 小键盘十进制 GBK 机内码`；仅在主机明确回报 `NumLock=OFF` 时单次开启（未知状态绝不盲按防误关），可选 `ASCII_ALT` 防中文输入法截胡；
   - **优先级 3 · `通用 · 钩子翻译`（`UMOD:4`，Win Beta UTF-8 / macOS 免切输入法 / 纯键盘零误触）**：已全面淘汰易误触应用内 `Alt+D/E/F` 快捷键的 Windows/macOS 十六进制模式，改用统一纯键盘帧协议 `F19 + Base32(UTF-8 + CRC16-BE) + F20`（全程零修饰键），配合免安装单文件钩子（Win `Airkey_Hook_Win.bat` 免管理员 / Mac `Airkey_Hook_Mac.command` 一次性辅助功能授权）直接注入 Unicode 上屏，同时兼容 `keyboard_only` 固件、`bidirectional_hid` 固件与手机蓝牙直连 HID。
3. **无网 / 禁 U 盘电脑纯键盘离线部署**：
   - 内置 4 份极致精简（4.9–7.5 KB / 60–89 行）、100% 纯 ASCII 且自带 SHA-256 完整性校验的离线自解压引导脚本（覆盖 Win/Mac 双向剪贴板助手与翻译钩子）；
   - 部署期间自动临时切回明文 ASCII（`UMOD:2` + `ASCII_ALT:0`）并在结束后恢复原模式，采用单批在途与批间 60ms 微喘息防老旧 Windows 记事本 UI 阻塞卡死。
4. **可控、高速与安全阀机制**：
   - 1000Hz USB 帧完成同步 + 1–10 档精确调速 + `TEXTN:` BLE 2-in-Flight 流水线 + 可选实验性滚键（默认关闭）+ 单行防回车跳转开关；
   - 手机端暂停/继续/急停（`STOP`）与板载物理 `BOOT` 键紧急停止，1 秒内清空缓冲并释放全部按键；翻译钩子内置 `Esc` 与 1.5 秒超时安全阀绝不锁键；
   - USB HID 防休眠保活、2 分钟空闲夜间自动息灯、NVS 偏好断电记忆与拔插换机状态重置。
5. **隐私与合规边界**：
   - Android 端零外部存储权限、禁止系统云备份与设备迁移、按需 `INTERNET`（仅用户主动触发 AI 润色/模型拉取时使用）、API Key 经 Android Keystore `AES-GCM` 加密保存、所有本地病历/模板/剪贴板均采用 `AtomicFile` 原子写盘；
   - 严格双 Profile 隔离（默认 `keyboard_only` 保持纯单向键盘，`bidirectional_hid` 仅用于个人或经授权电脑）；公开仓库严禁写入个人真实邮箱、本机绝对路径、密钥或真实患者信息。
   - 本项目属于技术验证与开发工程，并非经认证的医疗器械；若拟接入医院实际生产环境，需遵守所在医院信息科关于外设准入、数据脱敏与信息安全的管理规范。

## 4. 验收基准（真机阶段）

- [ ] **Windows 默认 GBK 裸机**：在简体中文 Windows 记事本 / Word / 传统输入框中，选 `Windows · GBK（十进制）` 连续输入 500 字中英数+标点+上下标+换行病历，**零丢字、零丢空格、零乱码**，且 `NumLock` 关闭时能自动开启；
- [ ] **Windows Beta UTF-8 翻译钩子**：运行 `Airkey_Hook_Win.bat` 并将手机切为 `通用 · 钩子翻译`，在记事本 / Edge / Word（中英文输入法下）输入多行病历、标点、上下标与 Emoji，**零快捷键误触、零乱码**，按 `Esc` 或手机急停立即释放不锁键；
- [ ] **macOS 翻译钩子**：运行 `Airkey_Hook_Mac.command`（授予终端辅助功能权限）并保持默认简体拼音输入法，验证无需切换「Unicode 十六进制输入法」即可完整输入中英文、换行、Tab 与 Emoji；
- [ ] **离线纯 ASCII 部署（老旧 Windows 复测）**：在老旧 Windows 记事本（关闭自动换行）或 `cmd copy con` 中测试新版极简 `Deploy_Airkey_Win.bat`（7.5 KB / 89 行）与 `Deploy_Airkey_Hook_Win.bat`（5.0 KB / 62 行），验证全程顺畅不卡顿、SHA-256 校验通过并成功双击还原运行；
- [ ] **双向剪贴板与瞬发粘贴**：在 Windows（`Airkey_Clipboard_Win.bat` / `Ctrl+Alt+C`）与 macOS（`Airkey_Clipboard_Mac.command` / `Control+Option+C`）上实测双向传字，验证手机→电脑自动绕过编码瞬发秒贴、电脑→手机长文本/Emoji 零乱码回传，以及关闭设置中 `0x1237` 开关后电脑端即时感知。
