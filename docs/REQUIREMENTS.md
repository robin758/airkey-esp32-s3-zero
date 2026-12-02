# 需求说明书

## 1. 使用背景与痛点

- **目标电脑环境**：医院内网电脑，运行**简体中文 Windows**（默认 ANSI 代码页为 CP936/GBK）。
  - 处于隔离内网，无法访问外网；
  - 限制 U 盘与手机数据线文件传输；
  - 不能在电脑端安装未知驱动或常驻桌面辅助软件；
  - 电脑本身可能不具备蓝牙功能。
- **核心业务场景**：临床病历书写记录，需要将手机上编辑或语音转写好的文本录入到内网电脑的 **HIS 电子病历系统**输入框中。

## 2. 系统边界与端侧组成

| 角色 | 选型 | 说明 |
| :--- | :--- | :--- |
| **手机端** | Android 手机（Android 9+） | 适配 CareKey 双版本 App：<br>• **CareKey Lite**（`com.hidble.carekeyboard.lite`）：轻量直接打字、常用语、暂停/继续/停止<br>• **CareKey Clinical**（`com.hidble.carekeyboard`）：住院患者管理、临床文书工作台、可选大模型 |
| **桥接硬件** | **Waveshare ESP32-S3-Zero** | 主控 `ESP32-S3FH4R2`（4MB Flash + 2MB Quad PSRAM，原生 USB，板载 GPIO21 WS2812 RGB 灯，GPIO0 BOOT 键） |
| **目标电脑** | 简体中文 Windows | 仅识别为标准免驱 **USB HID 有线键盘**，单向按键输入 |

## 3. 核心功能需求

1. **中英数混合录入**：稳定支持简体中文汉字、中文标点、英文字母（大小写）、数字、常用医学符号（如 `/`、`%`、`.`、`-`、`+`、`()`、`:`）、空格与换行混合输入。
2. **HIS 文本框高兼容性**：
   - 必须支持 **GBK 模式**（`Alt + 小键盘十进制机内码`），不依赖目标电脑支持 `Alt+X`；
   - 保留 `Alt+X`、Unicode 十进制、Alt 十六进制模式切换能力，以适配不同版本 HIS、Word 或浏览器；
   - 自动检测并确保主机 `NumLock` 开启，防止小键盘按键失效。
3. **双 App 协议通用**：同一份 ESP32-S3-Zero 固件同时兼容 CareKey Lite 与 CareKey Clinical 两个 Android App，无需因切换 App 重刷固件。
4. **可控与安全阀机制**：
   - 支持速度档位调节（1–10 档），在防丢字与录入效率之间平衡；
   - 支持手机端发送暂停、继续、急停（`STOP`）以及板载物理 `BOOT` 键紧急停止并立即松开所有按键，防止卡键或误打到错误窗口；
   - 保持 USB HID 防休眠保活，避免长时间待机后 Windows 挂起 USB 键盘导致首段文字丢失。
5. **硬件适配、双系统与双向剪贴板回传（经授权/个人电脑）**：
   - 充分利用 ESP32-S3-Zero 板载 `GPIO21` WS2812 RGB 状态灯，直观展示供电、USB 挂载、BLE 连接、打字中、回传成功与急停状态；
   - 支持基于芯片 BLE MAC 后 4 位自动生成唯一蓝牙名称、以及 Windows GBK + macOS Unicode 十六进制双系统中文输入；
   - 通过双 Profile 隔离构建：默认 `keyboard_only` 保持纯单接口键盘；`bidirectional_hid` 扩展第 2 个标准 `Vendor Raw HID` 接口（无 U 盘/串口）与 BLE `0x1237`，配合 Windows/macOS 单文件零依赖快捷键脚本（`Ctrl+Alt+C` / `Control+Option+C`）将电脑文字回传至手机剪贴板，并在手机端支持随时一键开启/退订 `0x1237` 通道；
   - 提供 GitHub Actions 云端自动编译固件与 Android APK 的工程化工作流。

## 4. 合规与安全边界

- 在医院授权的电脑上可以进行双向信息传递。
- 本项目属于技术验证与开发工程，并非经认证的医疗器械；若拟接入医院实际生产环境，需遵守所在医院信息科关于外设准入、数据脱敏与信息安全的管理规范。

## 5. 验收基准（真机阶段）

- [ ] 在个人简体中文 Windows 电脑记事本、Word 及模拟传统输入框中，GBK 模式下连续输入 500 字中英数+标点+空格+换行混合病历文本，**零丢字、零丢空格、零乱码**；
- [ ] 分别用 `CareKey Lite`（`v4.0-test30-lite8`）和 `CareKey Clinical`（`4.0-test35`）连接同一块 ESP32-S3-Zero，均能正常扫描、连接、切换模式、调速、输出与急停；
- [ ] 在 Windows `NumLock` 关闭状态下发起中文 GBK 输出，固件可自动打开 `NumLock` 并正确上屏；
- [ ] 在中文输入法开启状态下，验证中英混排（如 `BP 120/80 mmHg，SpO2 98%`）的输入表现；
- [ ] 长文输出中途触发手机“停止”或按下板载 `BOOT` 键，1 秒内停止输出且无 `Alt/Shift` 卡键残留；
- [ ] 在 Windows 10/11（`CareKey_Clipboard_Win.bat`）与 macOS（`CareKey_Clipboard_Mac.command`）上选中中英数混排及长文本按 `Ctrl+Alt+C` / `Control+Option+C`，经 `bidirectional_hid` 固件零乱码回传至 CareKey Lite 2.0 手机端，并验证关闭设置中的 `0x1237` 开关后电脑端能实时收到未开启提示。
