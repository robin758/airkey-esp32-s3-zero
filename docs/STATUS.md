# 项目进度与 AI 交接快照（Status & Handoff）

> 更新日期：2026-12-21  
> 公开仓库：`https://github.com/robin758/airkey-esp32-s3-zero`  
> 当前主干基线：**`main`（Tag `v4.12.0`，已从 `feat/clipboard-v2` fast-forward 合入收口；后续请从 `main` 切短周期 `feat/*` / `fix/*` 分支开发）**  
> 详细演进与踩坑复盘见 [DEVLOG.md](DEVLOG.md)  
> 最近一次云端构建全绿（**双向剪贴板 V2 `v4.12.0`**，三端新产物已拉回本机 `dist/` 并完成 `shasum -a 256 -c` 校验）：
> - 固件双 Profile + 主机 C99 ASan/UBSan 门禁单测（ESP-IDF `v5.2.2`，Commit `7bdd4cb`）：Actions Run `50782804196`（128 KiB PSRAM 分级缓冲 + BLE MTU=517 + V1/V2 能力协商与防误贴回执，`host-unit-tests` + `bidirectional_hid` + `keyboard_only` 全绿；注：前序 `dfc2200` 已完成真机烧录与 macOS 握手，新版 `7bdd4cb` 固件待重刷实机）
> - Airkey 双向临床版 APK + 11 组（75 项）JVM 单元测试 + **`lintLite` 零错误门禁**（`com.airkey.app` **v4.12.0 / versionCode 40067**，应用名 `Airkey`，Commit `6360d98`）：Actions Run `50783163634`（含离线资产、像素精灵图与自动落盘模板 3 项 `--check` 校验）
> - PC 完整脚本 + 4 份极简离线引导脚本解压编译（含 V2 Raw Deflate + Zip Bomb 防护 + macOS 前台 PID 检测）、**直接从 `OutputSessionController.kt` 源码提取的 Win 空白 `cmd` + Mac 空白终端 Heredoc 自动落盘**与 `--check` 校验（Commit `e2c355f`）：Actions Run `50782721079`（`windows-latest` + `macos-latest` 一次全绿）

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
  - `firmware/main/raw_hid_clip.c` 与 `firmware/main/ble_gatt.c` 实现双接口 TinyUSB 描述符（独立 PID `0x4012`）、64B Raw HID V1/V2 帧解析（`START/DATA/END/CANCEL/PING` + CRC-16/CCITT-FALSE，V2 128 KiB PSRAM 分级物理缓冲 + 端到端压缩支持 384 KiB 明文，无 PSRAM 自动回退 32 KiB）、`clip_tx_task` 按协商 MTU（最高 517）分片并通过 `0x1237` Indicate (`BLE_HS_EDONE`) / Notify 推送至手机、亮白青双闪回传灯效，以及 `STATUS:USB=0/1` 实时推送、2 分钟空闲自动息灯（夜班护眼）与 NVS 偏好断电记忆（`umod`/`speed`/`aalt`/`mhex`）；
  - `.github/workflows/build-firmware.yml` 支持双 Profile 矩阵自动构建与 `workflow_dispatch` 单选/双选。
- [x] **Windows 10/11 与 macOS 单文件零依赖助手 & 纯键盘翻译钩子 + 离线纯 ASCII 引导部署 + WebHID 调试页（`tools/` + `scripts/gen_android_bootstrap_assets.py`）**：
  - `tools/windows/Airkey_Clipboard_Win.bat`：双向剪贴板单文件助手（纯明文 `.bat` 内嵌 PowerShell 5.1 + C# 5.0 调 `SetupAPI`/`hid.dll`/`RegisterHotKey`），双击静默驻留托盘（32×32 GDI+ 1:1 复刻 Android Airkey 图标），支持 `Ctrl+Alt+C` 一键复制回传手机与后台 `0xCC` 瞬发粘贴（绕过一切编码）；
  - `tools/macos/Airkey_Clipboard_Mac.command`：macOS 双向剪贴板单文件助手（纯系统 `python3` + `ctypes` 调 `IOKit.framework`，零第三方依赖），支持后台瞬发粘贴与「快捷指令」绑定 `Control+Option+C` 回传剪贴板；
  - `tools/windows/Airkey_Hook_Win.bat`：Windows 纯键盘翻译钩子（免管理员，内嵌 `WH_KEYBOARD_LL` + 独立 STA 后台线程 + `dwExtraInfo=0x414B484B` 防回环 + `Esc`/1.5s 超时安全阀 + 32×32 Airkey 托盘图标），拦截 `F19 + Base32(UTF-8+CRC16) + F20` 直接上屏，支持托盘二选一「平滑节拍逐字（每批 8 字停 12ms 不憋 HIS）/ 粘贴加速（自动合并积压帧 + 暂存剪贴板 `Ctrl+V` + 260ms 空闲还原 + 占用降级）」与托盘/菜单实时 `OK / 丢帧` 提示，彻底解决 Beta UTF-8 乱码与长文卡顿，兼容纯键盘固件、双向固件与手机蓝牙直连；
  - `tools/macos/Airkey_Hook_Mac.command`：macOS 纯键盘翻译钩子（纯系统 `python3` + `CoreGraphics CGEventTap` + `CGEventKeyboardSetUnicodeString` ≤16 UniChar 防代理对拆分 + 首次自动引导「辅助功能」授权 + 超时自恢复），无需切换「Unicode 十六进制输入法」即可跨中文输入法直接打字；
  - `scripts/gen_android_bootstrap_assets.py` + `scripts/offline_templates/*_Lite.*`：保留 `tools/` 完整可读版不变，专供离线键入部署生成 4 份极致精简的 100% 纯 ASCII + SHA-256 校验引导脚本打入 APK（Windows 改用裸 `DeflateStream`：`Deploy_Airkey_Win.bat` 10.2 KB / 117 行、`Deploy_Airkey_Hook_Win.bat` 8.3 KB / 97 行、`Deploy_Airkey_Mac.command` 9.0 KB / 102 行、`Deploy_Airkey_Hook_Mac.command` 5.6 KB / 68 行）；
  - `tools/web/clipboard-debug.html` + `serve.sh`：Chrome/Edge WebHID 调试台。
- [x] **Airkey（原 CareKey Lite Clinical，Orion Material 3 Expressive）Android App（`android/` + 云端打包）**：
  - 基于 Jetpack Compose + Material 3 Expressive（`material3:1.5.0-alpha15` + `MotionScheme.expressive()`），支持 **4 Tab 临床分块工作台（输入 / 患者 / 收件箱 / 设置）** 与持久化记忆的 **3 Tab 极简快速输入模式**；内置三层可编辑临床模板树（科室 → 疾病谱 → 文书分类 → 分块模板，支持新增/重命名/复制衍生、模板块可选 AI 角色与上下文绑定及 SAF JSON 备份）、**病程 / 评估 / 沟通 / 其他 4 栏目按日期多条折叠时间轴**（含纯 M3 日历与表盘/键盘双模式 24h 时钟）、查房/日常/沟通/出院情况与医嘱预设底稿、入院统一语音采集 AI 拆块、首程/评估/沟通/出院诊疗经过全闭环 AI 生成与首程病例特点自动引用、**9 场景完全透明 AI 双模式配置**（API 直连保留 DeepSeek 快捷预设，同时支持零 API 手机 AI App 接力 ChatGPT / Gemini / DeepSeek App / 豆包并自动解析回填）与编辑器「当前 AI 规则提示条（点击直达对应规则）」；
  - 隐私与安全边界：零外部存储权限、零无障碍/悬浮窗侵入权限、按需 `INTERNET`（仅在用户主动触发 API 润色/拉取模型/测试连接时请求，手机 AI 接力模式无需额外联网，通过零权限 `<queries>` 与标准 Intent/剪贴板焦点协同）、API Key 使用 Android Keystore `AES-GCM` 加密保存、配置 `data_extraction_rules.xml` 全面禁止云备份与设备间迁移、患者/模板/剪贴板文件均采用 `AtomicFile` 原子写盘与损坏备份恢复；
  - 双链路与通信核心：`BoardBleManager.kt` 实现统一 GATT 串行队列（`WriteChar`/`WriteDesc` + `WriteNoRsp` + `CONNECTION_PRIORITY_HIGH`）、按需配置同步、多监听订阅、运行时 `0x1237` 动态开关、`commandMutex` 串行命令应答、Base64 瞬发粘贴与码点安全分片；`OutputSessionController.kt` 支持瞬发粘贴优先（失败自动降级极速打字）、按速度档动态批次（12/24/48 码点）、暂停/急停与返回键二次确认；`OutputRouter.kt` 统一支持 ESP32 与手机直连蓝牙 HID 的快捷微键；
  - `PcClipboardStore.kt` 实现 CRC-16 与分片/字节上限防 OOM 校验、独立文件原子持久化最近 20 条历史、前台自动写剪贴板开关与隐私受控通知（按 ID 传递而非 Intent 明文）；
  - **1000Hz 极速打字 + 双向 Raw HID 瞬发粘贴 + 品牌更名 Airkey + 编码精简与系统自动识别（2026-12-05 ~ 12-06 新增）**：
    - **极速打字与瞬发粘贴**：`firmware/sdkconfig.defaults` 开启 `CONFIG_FREERTOS_HZ=1000`；`bridge.c` 引入 10 档精确毫秒节奏表与 Raw HID `0xCC` 手机→PC 瞬发粘贴通道（PC 助手租约心跳 + `PASTE_BEGIN/B64/END` + 硬件 `Ctrl+V`/`Cmd+V`），Mac/Win 助手支持监听瞬发粘贴，离线自动无感降级极速打字；
    - **纯硬件宿主机 OS 识别与自动切换编码（保守防误切）**：固件基于高置信度信号（PC 助手握手、NumLock LED 置位、或挂载后 1.8s 内主动下发初始 LED 报告）推送 `STATUS:OS=WIN|MAC` 并在 `DBG:` 附加 `os=MAC|WIN|UNK`；未收到初始 LED 报告时保持 `UNK` 不盲目切为 Mac，彻底杜绝不回 LED 的 Windows 主机被误切 `Mac Hex` 导致浏览器 `Alt+D/E/F` 快捷键乱跳；App 结合 ESP32 信号与手机直连蓝牙 HID 设备名识别自动切码，同一会话内保留用户手动覆盖；
    - **纯键盘防误触与抗丢字加固**：修复固件 `ensure_num_lock_on()` 在主机未回报 LED 时盲按 `NumLock` 反而按关引发 `Alt+Left/Right/Home` 跳转的隐患（仅在明确回报 `OFF` 时单次切换，未知时推送 `STATUS:NUMLOCK=UNKNOWN` 日志提醒）；固件与 `TypingEngine.kt` 均加入连续同键防吞键延迟与汉字 `Alt` 组合后紧跟普通键/`Enter` 的清空缓冲，并托底高速档（7~10 档）`Alt` 释放余量；App 设置页与快捷参数抽屉新增持久化「单行防回车跳转」开关，防 Edge 搜索框/聊天框中途发 `Enter` 提交跳转；
    - **编码精简为 3 项 + Win Hex 注册表脚本 + 手机直连 HID 补齐 Mac 十六进制**：移除易出错的 `Decimal(0)` / `Alt+X(3)` 并平滑迁移至 `GBK(2)`，UI 精简为 `Windows · GBK（十进制）`、`Windows · Unicode（十六进制）`、`macOS · Unicode（十六进制）` 三选一，新增 `tools/windows/Airkey_Enable_Win_Hex.bat` / 内置 `Airkey_Enable_Win_Hex.bat`（纯 ASCII + CRLF，免管理员写入 `EnableHexNumpad=1`）；`TypingEngine.kt` / `HidProtocol.kt` / `KeyboardRuntime.kt` 补齐手机直连蓝牙 HID 的 `macOS Option + 4位主键盘 HEX`（含 UTF-16 代理对）与 Win Hex `NumLock` 检查；
    - **全栈更名 Airkey & Win 托盘图标同步**：修复 `src/lite` 变体覆盖导致安装后仍显示旧名的问题，统一桌面应用名为 `Airkey`、包名 `com.airkey.app`（版本 `4.0.0`，APK `Airkey-Bidirectional-v4.0.0.apk`）、手机蓝牙 HID 名 `Airkey`、ESP32 BLE 广播名 `Airkey-<MAC后4位>`、双向 USB 名 `Airkey Dual HID` / `Airkey Raw HID`（蓝牙过滤仍兼容 `CareKey`/`ESP32`/`键盘终端`，NVS 保留 `"carekey"` 命名空间防老硬件丢配置），PC 脚本与 WebHID 页面全线更名为 `Airkey_*`，Windows 托盘图标以 GDI+ 32×32 抗锯齿 1:1 复刻 Android 青蓝渐变三元几何键帽图标；
    - **模板页滑底流畅度优化**：`TemplateLibraryScreen` 引入 O(1) 截断预览（`compactTemplatePreview`）、轻量卡片 `TemplateBlockItemCard` 与单次布局 `verticalScroll`，隔离 `.imePadding()` 至空白块页签并固定 `AddCourseNoteSheet` 底部提交栏，消除滑到底部冷排版长模板造成的掉帧卡顿；
    - **全 9 场景临床 AI 省 Token 与精炼化改造**：`PatientNotesStore` 新增精简入院摘要、未编辑占位模板过滤、首程精简基线（去鉴别/去重复依据）、查房原鉴别基线、近期病程与出院精简病程轴；`AiPolishClient` 剥离模板虚构参考范例、锁定初步诊断时免重复生成 `prelim_dx`、补齐查房递进鉴别与结果回报/病情变化沟通/术前评估路由、消除出院评估/沟通 3 重上下文重叠与 400 字预设底稿回喂，并按 9 场景加非思考模式安全 `max_tokens` 兜底；`AiPolishStore` 升级全部 9 组默认提示词对齐病历书写规范并附带不覆盖手改内容的一次性 v2 迁移；
    - **纯硬件键盘极速卡帧与 BLE 流水线升级（`6877b43`）**：固件实现 `tud_hid_report_complete_cb` 1ms USB 帧完成事件同步、消除汉字末位重复等待、新增 `hid_press_ascii` 英数快通道、重标定 6–10 档（1–5 档老 HIS 节奏零改动，10 档标准按/抬约 55–65 汉字/秒）、新增内嵌换行/Tab 的 `TEXTN:` 指令（`STATUS:CAPS=TEXTN`）与默认关闭的实验性不同位滚键 `KEY_ROLL:0|1`（NVS `"kroll"` 持久化，10 档可达 ~75–85 汉字/秒）；Android 端 `BoardBleManager` 升级 FIFO ACK 队列与 2-in-Flight BLE 滑动窗口流水线（正文与离线脚本部署均消除批间/换行往返停顿并兼容旧固件），设置页新增默认关闭的「实验性：滚键极速输出 (KEY_ROLL)」开关。
    - **全栈稳定性、编辑器流畅度与模块化拆分加固（`510bc01` + `aa0b127` / `v4.1.1`）**：固件初始 `STATUS` 15ms 节拍补发与 UTF-8 严检；Android `commandMutex` 串行差量配置同步与滑杆 180ms 防抖；编辑页规则条轻量缓存 + AI 上下文惰性构建；拆分 `LiteWorkspaceDialogs.kt` / `AiSettingsScreen.kt` / `CourseNoteSheets.kt`。
    - **跨平台纯键盘「翻译钩子」与极简 2 项编码方案（`e3e7515` + `639bc74` + `145a994` + `9695836` / `v4.2.0`）**：
      - 彻底移除易误触快捷键的 Windows/macOS 十六进制模式及 `Airkey_Enable_Win_Hex.bat`，收敛为 **方案 B 极简 2 项编码**：`Windows · GBK（十进制）` (`UMOD:2`，默认中文 Win 零脚本) 与 `通用 · 钩子翻译（Win / Mac 零误触）` (`UMOD:4`，`F19 + Base32(UTF-8 + CRC16-BE) + F20`，全程无修饰键、无视 GBK/UTF-8 与 CapsLock/输入法)；双向瞬发粘贴在线时 UI 顶部提示自动绕过编码；
      - ESP32 固件（`bridge.c` 双 Profile 共享 `crc16_ccitt`，上报 `STATUS:CAPS=TEXTN,HOOK`，保留 `MAC_HEX` 静默兼容空操作，旧 NVS `umod=1` 平滑迁至 `4`）与手机直连蓝牙 HID（`TypingEngine.kt`）均完整实现钩子协议；
      - 新增 Win/Mac 单文件翻译钩子及 4 个纯 ASCII 离线部署包；离线部署期间自动临时切回明文态（`UMOD:2` + `ASCII_ALT:0`）并在结束后恢复用户原编码；自动系统识别更新为 `MAC → 通用 · 钩子翻译`、`WIN → Windows · GBK`。
    - **离线 ASCII 引导脚本极致精简（~60% 瘦身）与老电脑记事本防卡顿节拍（`ef0c8b0` + `50281cb` + `c28212f` + `e36a9bc` / `v4.2.1`）**：
      - 针对老旧 Windows 电脑记事本键入离线脚本中途卡顿的真机反馈，新增 4 份极简离线模板（保留 Overlapped I/O 缓冲钉住、CRC-16、IOKit 内存安全、防回环与 `Esc`/1.5s 安全阀，剥离 `--self-test`/GDI+ 绘图/长文案，Win 引导头改用 `DeflateStream` + 96 列折行），4 份资产全面压至 4.9–7.5 KB（60–89 行）；
      - Android `OutputSessionController` + `BoardBleManager` 离线部署改用单批在途（`maxInFlight=1`）、每 2 行留 60ms 记事本 UI 微喘息，并补充关闭记事本「自动换行」与 `cmd copy con` 零卡顿提示。
    - **macOS 空白终端免手敲一键落盘 `~/Downloads` 优化（`cfd3ed2` / `v4.2.2`）**：
      - 针对 macOS 离线部署手敲 `cat > ...` / `Ctrl+D` / `chmod +x` 繁琐且污染桌面的痛点，`OutputSessionController` 对 macOS 两份离线脚本（剪贴板助手与翻译钩子）在输出时自动包裹单引号 Heredoc 单条复合语句（`d="$HOME/Downloads"; f=...; o=...` + `mkdir -p "$d" && cat << 'EOF_AK' >| "$f" && bash "$f" --extract-only && rm -f "$f" && open -R "$o"`）；
      - 用户只需切英文（ABC）并打开空白「终端」点「3秒后开始输出」，全程 0 手敲命令；`EOF_AK` 回车后才触盘（避免首次 macOS 文件夹权限弹窗吃掉后续按键），自动校验还原至 `~/Downloads`、清理临时 `Deploy_*`、赋予 `+x` 并弹出访达定位，由用户自主双击启动（底层 `.command` 源码资产与「复制源码」保持原样）。
    - **macOS 原生全局 `Control+Option+C` 热键 + Windows 空白 `cmd` 免手敲落盘「下载」与详尽引导（`a7d2829` / `v4.2.3`）**：
      - 在 `tools/macos/Airkey_Clipboard_Mac.command` 与 `scripts/offline_templates/Airkey_Clipboard_Mac_Lite.command` 内置 macOS 原生 `Carbon.framework` `RegisterEventHotKey`（免「快捷指令」配置、免权限弹窗即全局响应 `Control+Option+C`，有辅助功能权限时自动等修饰键松开并注入纯净 `Cmd+C`，无权限时直发当前剪贴板，非阻塞右上角通知）；重打离线资产 `Deploy_Airkey_Mac.command`（6.9 KB / 80 行）；
      - Windows 两份离线部署脚本在 `OutputSessionController` 升级为「空白 `cmd` 两阶段免手敲落盘」：先发 12 行短 `set` + `powershell -NoP -Ep Bypass` `ReadLine()` 接收器，自动停顿 2.2s 等老电脑冷启动 PowerShell，再仅发纯 Base64 载荷 + `EOF_AK`，自动 Deflate 解压 + SHA-256 校验直接落盘 `%USERPROFILE%\Downloads\Airkey_*.bat`（无临时 `Deploy_*` 文件、无记事本卡顿、无 `.txt` 改后缀问题）并调用 `explorer /select` 弹窗定位；全面补全 4 份脚本的详尽分步部署指引。
    - **直连蓝牙 HID F19/F20 修复、瞬发粘贴动态超时队列加固、旧固件 HOOK 前置提示与 Mac 单实例锁（`bd3e781` / `v4.2.4`）**：
      - 修复 `HidDeviceManager.kt` 手机直连蓝牙 HID 的 `REPORT_DESCRIPTOR` 键码上限仅 `0x65` (101) 导致 `MODE_HOOK` 帧定界键 `F19 (0x6E)` / `F20 (0x6F)` 被主机 HID 解析器丢弃的问题，提升 `Logical Maximum` / `Usage Maximum` 至 `0x73`（覆盖 `F13–F24`）；
      - 加固 `BoardBleManager.sendInstantPasteAwait()`：按实际字节数与协商 `MTU` 动态计算超时（`4.5s–25s`），并在超时/取消时原子剔除 `gattOpQueue` 中尚未发出的 `PASTE_B64`/`PASTE_END` 残留（保留正在发出的单条行尾防粘连），避免降级打字时堵塞或滞后粘贴；
      - `BoardLinkSnapshot` 透出 `supportsHookMode: Boolean?`，在设置页与快捷参数抽屉前置提示不支持 `HOOK` 的旧固件，并在自动识别 macOS 时避免对旧固件盲切 `UMOD:4`；
      - 修复完整版 `Airkey_Clipboard_Mac.command` 在 `RegisterEventHotKey` 失败时未清理 `InstallEventHandler` 的资源泄漏，并为完整版与离线精简版 macOS 剪贴板助手补齐 `/tmp/airkey_clipboard_mac.lock` 非阻塞单实例锁（不阻塞 `--self-test`/快捷指令单次发送），重打 `Deploy_Airkey_Mac.command`（7.0 KB / 81 行）。
    - **设置页二级分类精简与仅首次 Win/Mac 电脑适配向导（`d4f0a89` / `v4.3.0`）**：
      - 重构 `SettingsTabScreen.kt` 为无搜索框紧凑主屏（~1.2 屏：置顶「电脑适配向导」、临床模板/AI/极简模式 + 4 个带实时摘要的分类二级子页：连接与硬件诊断、打字编码与速度、双向剪贴板、外观与主题，并支持系统返回键退回主屏；「打字、编码与速度」内将 4 项低频防误触微调默认折叠）；
      - 新增 `PcSetupWizardSheet.kt` 交互式 Win/Mac 电脑适配向导与 `FirstUsePcGuideBanner` 仅首次使用轻引导条（通过 `PcClipboardStore.KEY_PC_GUIDE_COMPLETED` 持久化：完成向导、点「知道了」或系统检测到电脑剪贴板助手上线后永久隐藏，老用户仍可随时从设置或快捷抽屉手动进入）；
      - Windows 路径内置「一键试打测试（发『你好Airkey』，强制走纯键盘 GBK 绕过瞬发粘贴）」分流：支持 GBK 可选免脚本直打或升级双向剪贴板助手，出问号/乱码则按需求对比推荐双向剪贴板助手 vs 纯键盘翻译钩子；macOS 路径直接对比「免辅助功能权限的双向剪贴板助手」与「不占剪贴板的纯键盘翻译钩子」；部署翻译钩子结束后自动切为 `通用 · 钩子翻译`。
    - **全栈深度架构与代码审查整改（Batches 1–6，Commits `c2324eb`..`d8029b5` / `v4.3.1` → `v4.4.0`）**：
      - **明确保留的 3 项有意设计边界**：BLE 即插即用零鉴权零加密、患者病历/PC 剪贴板本地明文 JSON 存储、云端 AI 原文直传与新建沟通默认自动生成；
      - **Batch 1（P0 数据安全与关键缺陷，`v4.3.1`）**：修复瞬发粘贴超时未捕获导致降级打字失效、`BlockWorkspaceScreen` 新建块按当前栏目写入 `RecordStage`、SAF 导出改用 `"wt"` 截断写入并经 `SavedStateHandle`+缓存落盘防进程被杀留空文件、`BoardBleManager.connectAndWait` 回调竞态修复、`PatientNotesStore` 非守护单线程写盘与 `flushSync()`、离线部署安全文件名校验/支持手机直连蓝牙部署翻译钩子/Win PowerShell 停顿增至 3.2s、`build-firmware.yml` 消除命令注入、`build-android.yml` 支持可选固定 Release Keystore；
      - **Batch 2（ESP32-S3-Zero 固件并发与稳定性）**：保留 Windows 挂载初期 LED 报告防 OS 误判、修复 `usb_keepalive_task` 有符号滴答回绕、补齐 `s_hid_failed` 快速失败、8 槽 `s_raw_rsp_queue` + `raw_rsp_task` 解耦 Raw HID `tusb_tsk`、BLE `s_conn_gen`/`s_disconnect_seq`/`s_ind_in_flight` 跨连接防串扰、C11 原子环形缓冲与 `portMUX` 自旋锁、256 项查表 CRC-16、敏感剪贴板缓冲清零、`parse_uint_strict`、NVS 1.5s 防抖写盘与 UTF-8 扫描响应边界；
      - **Batch 3（PC 助手与脚本安全）**：Windows/macOS 完整与极简版剪贴板/钩子脚本全面加固（私密锁路径防多用户碰撞、UTF-8 编码统一、`SendInput` 错误日志、Win Hook `VK_PROCESSKEY` 过滤与热键去抖、Mac `osascript` `argv` 传参防注入、WebHID 48KB 上限与安全 `textContent`、`gen_android_bootstrap_assets.py --check`、重打 4 份离线资产、`flash_zero.sh` 多固件防误刷、`build_zero.sh` 参数校验、`serve.sh` 仅绑 `127.0.0.1`）；
      - **Batch 4（Android 核心并发与安全边界）**：抽取共享 256 项查表 `Crc16Ccitt`、`BoardBleManager` 2.5s GATT 队列看门狗 + 1.5s MTU 回退 + 异常中止清理队列发 `STOP` + 扫描 250ms 节流、`AiPolishStore` Keystore 密钥损坏自动删键重建与禁止静默明文回退、`AiPolishClient` 强制 HTTPS 禁重定向/主域后缀匹配/词边界推理模型正则/未闭合 `<think>` 剥离/400 降级保留 JSON 截断检查、`PcClipboardStore` 通知防伪 nonce + API 33+ `EXTRA_IS_SENSITIVE` + 隐藏后台通知预览开关 + `AtomicFile` `.bak` 恢复路径、`ClinicalTemplateStore` v2 `schemaVersion` 包装 + 5MB 上限 + 冲突「另存为副本/覆盖同名」弹窗 + 非守护写盘、`HidDeviceManager`/`KeyboardRuntime`/`TypingEngine` 串行化与取消补发 `F20`、单块/批量 AI 按 `patientId` 互斥与 `updatedAtMs` 手改冲突确认弹窗、移除未用 `BLUETOOTH_ADVERTISE`；
      - **Batch 5（UI 架构、性能、对比度与无障碍）**：`LiteConnectionActivity` 接入 `LiteConnectionViewModel` + 12s 超时清理 + 电脑设备优先筛选 + `ActivityResultContracts`、编辑器本地 `TextFieldValue` 200ms 防抖与 `blockExternalSyncVersion` 精确同步 + 极简草稿持久化 + ≥10 字清空确认、全应用切 `collectAsStateWithLifecycle()` 与 `enableEdgeToEdge()`、`ExpressiveShapes` 单例 `CachedPolygonShape` 零重组分配、`OrionMorphHero` 60fps 旋转下沉至 `graphicsLayer`、浅色模式 WCAG AA ≥4.5:1 语义文本色、`Switch` 整行合并与 48dp 点击热区修复、删除 143 行死代码 `OfflineScriptDeploySheet`、`AiSettingsScreen` 未保存返回确认与 `BringIntoViewRequester` 精准定位；
      - **Batch 6（模块化、双端单测与 CI 供应链加固，`v4.4.0`）**：固件拆分纯 C99 `protocol_core.c/h`（+ `firmware/tests/test_protocol_core.c` ASan/UBSan 单测）与 `rgb_led.c/h`；`LiteWorkspaceViewModel` 新增 `Channel<WorkspaceUiEvent>` 彻底解耦 Activity Toast/切码回调；抽离 `ExpressiveSharedParts.kt`；新增 6 组 Android 纯 JVM 单元测试并收紧 `proguard-rules.pro`（APK 由 6.1 MB 降至 5.7 MB）；三条 CI 工作流全部补充 `pull_request` 触发、升级并 SHA 锁定 v5 Actions 与 `espressif/idf:v5.2.2@sha256:...`、接入 C99 单测、JVM 单测、`--check` 资产同步校验与 macOS Heredoc 自动落盘仿真。
    - **默认极简模式、通用模板库精简与默认 8 档速度（Commit `0beb7ab` / `v4.5.0`）**：
      - Android App 首次启动默认开启「极简模式（单框快速输入）」，`PcClipboardStore` 持久记忆用户切换状态，冷启动首帧无闪烁；
      - 精简内置临床模板库，删除「心血管内科」及其 7 个专病模板，仅保留「通用科室 → 通用模板」及全部 9 类通用文书模板；`ClinicalTemplateStore` 升级 `schemaVersion = 3` 自动为老用户无损清理旧内置 `dept_cardiology`（保留通用科室与用户自建科室），`PatientNotesStore` 平滑兼容历史患者档案；
      - 统一默认打字速度常量 `TypingEngine.DEFAULT_SPEED_LEVEL = 8`（应用至 `LiteKeyboardActivity` / `OutputRouter` / `KeyboardRuntime` / `TypingEngine`），连接板子后自动同步 8 档至固件 NVS。
    - **默认开启「防中文输入法截胡 (`ASCII_ALT`)」并修复向导 GBK 试打（Commit `3d29048` / `v4.5.1`）**：
      - 真机实测确认：Windows 中文输入法状态下，主输入框开启 `ASCII_ALT` 可使中英文均直接上屏不弹拼音候选框，而此前向导一键试打 `sendGbkProbeSample()` 硬编码 `asciiAltEnabled = false` 导致试打 `你好Airkey` 被截胡；
      - `PcClipboardStore.isAsciiAltEnabled()` 与 `LiteKeyboardActivity` 默认值改为 `true`（保持记忆开关，离线部署脚本期间仍临时切为 `false` 并在结束后自动恢复）；修复 `sendGbkProbeSample()` 改用 `asciiAltEnabled = true`。
    - **Windows 翻译钩子方案 A 升级：平滑逐字 / 粘贴加速二选一 + `OK/丢帧` 状态提示（Commit `ecb6a4a` / `v4.6.0`）**：
      - 结合医院真实 HIS 实测结论（该 HIS 控件原生屏蔽一切 `Alt+小键盘` 组合码，双向剪贴板助手 0.2s 秒贴完全畅通，原版钩子在 1000 字 8/10 档下因 60-INPUT 猛冲逐字 `SendInput` 引发 HIS 憋死重绘及 `WH_KEYBOARD_LL` 自我回环过载）：
      - 同步升级 `tools/windows/Airkey_Hook_Win.bat` 与 `scripts/offline_templates/Airkey_Hook_Win_Lite.bat`（零固件改动）：默认「平滑逐字」改为每批 16 INPUT（8 字）+ 12ms 重绘喘息并补齐 Enter/Tab 扫描码；新增托盘二选一开关「粘贴加速 (`Ctrl+V`)」，在独立 STA 工作线程自动合并积压帧、规范 `\r\n`、暂存原剪贴板文本、发送带 `MAGIC_EXTRA_INFO` 与硬件扫描码的 `Ctrl+V`、留出 110ms HIS 消化窗并于空闲 260ms 且剪贴板序号未变时自动还原（剪贴板被占时无感降级平滑逐字）；托盘悬停提示与右键菜单实时展示 `OK / 丢帧` 统计，CRC 丢帧时弹出限频提醒建议降至 6–7 档；
      - 重建纯 ASCII 离线资产 `Deploy_Airkey_Hook_Win.bat`（7.3 KB / 88 行），更新 `OutputSessionController` 部署指引文案与 `verify-tools.yml` 校验用例，Android 递增至 `v4.6.0`（`versionCode 40057`）。
    - **Android 端底部悬浮药丸像素陪伴宠物：默认蜡笔小新 + 小橘猫双皮肤与专属台词互动（Commits `c2d5ee6` + `1c7f351` + `3913613` + `9ac6272` / `v4.7.0` → `v4.8.0`）**：
      - 内置双像素皮肤精灵图：默认 **`像素蜡笔小新`**（`android/app/src/main/assets/pets/shinchan/sheet.png`，`256×512` 无损 RGBA / `64×64` 单帧 × 8 动作，25.8 KB）与可选 **`像素小橘猫`**（`scripts/gen_pixel_pet_sprites.py` 生成 `assets/pets/orange_cat/sheet.png`，`128×256` / `32×32` 单帧 × 8 动作，3.1 KB），按 `PetSkinSpec` 自适应显示尺寸与精确脚底落脚补偿（小新 `52dp/4.5dp`、小橘猫 `48dp/3dp`）；
      - 新增独立模块 `ui/pet/`（`PixelPetModels.kt` / `PixelPetDialogues.kt` / `PixelPetEngine.kt` / `PixelPetAssets.kt` / `PixelPetDockOverlay.kt`）与纯 JVM 单元测试 `PixelPetEngineTest.kt`：纯只读观察现有 BLE/USB/打字/AI/剪贴板快照（零耦合底层传输与病历逻辑），支持小新与小橘猫两套独立台词包（单次轻点按顺序轮播俏皮话、趴地打盹台词、拖拽松手落地台词与工况状态提示）、按字数动态气泡停留时长（`2.2s–3.8s`）与 `252dp` 双行居中防截断气泡；原生 Compose `Canvas` + `FilterQuality.None` 渲染与夜间深色/OLED 轻柔降亮，绑定 `Lifecycle.State.RESUMED` 退后台/弹键盘/进全屏页/开弹窗自动休眠；
      - 紧贴 `OrionFloatingPillDock` 悬浮药丸上沿落脚（`onPillMetricsChanged` 动态适配 3 Tab/4 Tab 与横竖屏旋转），仅本体响应轻点与手指拎起拖拽（根窗口 `localToRoot` 防抖动 + 浮升至指尖上方 `56dp` 并微放大 `1.15×` 避开拇指遮挡 + 松手从浮起位无缝双轴弹簧回落药丸对应水平落点，空白区 100% 穿透），默认开启并在「设置 → 外观与主题」提供双皮肤实时预览切换卡片、总开关与「漫步互动 / 安静停靠」切换；Android 递增至 `v4.8.0`（`versionCode 40060`）。
    - **手机 AI App「一键接力模式」：零 API 接力 ChatGPT / Gemini / DeepSeek App / 豆包（Commit `b6c1e5b` / `v4.9.0`）**：
      - 完整保留现有 DeepSeek API 直连模式与配置的同时，新增 **「API 直连 / 手机 AI 接力」双模式共存架构**（`clinical/ExternalAiRelay.kt` + `ui/expressive/ExternalAiRelaySheets.kt`），覆盖全部 9 大临床 AI 场景（含入院统一采集 JSON 多块拆解与首次病程三块生成）；
      - 将 `AiPolishClient` 全部 9 场景提示词组装与 JSON 解析抽离为纯函数 `AiPromptPayload` / `build*Prompt` / `parse*JsonResult`，外部接力与 API 直连 100% 共享临床上下文拼装、去重与防幻觉规则；
      - `AndroidManifest.xml` 声明零权限 `<queries>`（精准检测本机已安装的 `com.openai.chatgpt` / `com.google.android.apps.bard` / `com.deepseek.chat` / `com.larus.nova` 与通用 `ACTION_SEND`）并注册「回填到 Airkey 病历」系统文本分享入口；唤起时同步写入剪贴板兜底并按偏好优先尝试包定向 `ACTION_SEND` 预填（不支持自动平滑降级主界面打开）；
      - 回程支持双路径闭环：① 复制后切回前台通过 `onWindowFocusChanged` + SHA-256 指纹去重（自动排除刚发出的提示词本身与 30 分钟超时守卫）自动弹出 `ExternalAiRelayReturnSheet` 预览确认；② 在外部 AI 内直接点「分享 → 回填到 Airkey 病历」直达预览（无挂起接力时支持直接填入当前块/快速输入/存为新块）；顶部悬浮 `PendingExternalAiRelayBanner` 适配分屏/小窗随时一键「从剪贴板回填 / 重发 / 关闭」，完整复用手改冲突检测、Markdown/`<think>` 清洗（保留 `___` 占位符）及单块/整批增量撤销；
      - 4 处 AI 入口（极简输入、分块/沉浸编辑器、入院拆块、病程/评估/沟通卡片）均在主 AI 按钮旁新增紧凑「手机 AI」快捷按钮，即使默认保持 DeepSeek API 直连亦可单次一键接力至 ChatGPT / Gemini / DeepSeek App / 豆包 / 系统分享 / 仅复制提示词；新增 `ExternalAiRelayTest.kt` 单测并递增至 `v4.9.0`（`versionCode 40061`）。
    - **全栈审阅优化与 Phase 1+2 深度加固（Commits `1883942`..`c171d52` / `v4.9.1`）**：
      - **ESP32-S3-Zero 固件协议、并发与功耗**：`protocol_core.{h,c}` 实现 1–2 次 `memcpy` 批量环形缓冲读写、严格校验 `parse_uint_strict` 控制空白与 RFC 4648 Base64 填充位、扩展临床上下标降级表（`₅..₉`/`⁰`/`⁴..⁹`/`⁺`/`⁻`）、新增 `airkey_is_ble_stop_packet` 行首匹配防 BLE MTU 拆包误触急停；`bridge.c` 实现原子 `s_stop_seq` 不再二次误清 STOP 后恢复指令、钩子急停强制补发 `F20` 收尾、低 MTU=23 自动拆分 `STATUS:CAPS` / `PASTE` / `NUMLOCK` / `DBG` 通知、新增 `tud_mount_cb`/`tud_umount_cb` 快速清理 KVM 瞬断状态、消除 24.85 天 tick 回绕租约与 LED 唤醒隐患、敏感 `s_paste_buf`/`s_clip_buf` 全路径清零、GPIO0 下降沿中断唤醒 + `rgb_led.c` 事件通知低功耗休眠；
      - **Android 端核心、手机 AI 接力与像素宠物**：`LiteKeyboardActivity` 升为 `singleTask` 防外部 AI 分享分裂任务栈，冷启动先经 `ExternalAiRelayPersistence`（`AtomicFile` + 30min 过期）恢复挂起接力再处理 `ACTION_SEND`（并忽略历史重放）、切回前台先查 `primaryClipDescription` 元数据去重防 Android 12–15 频繁剪贴板弹窗、忽略电脑 0x1237 自动复制指纹、低 MTU 下 macOS 自动切码等待 `STATUS:CAPS=HOOK` 不再锁死、入院 AI 回调读取实时 Store 防 200ms 防抖脏快照、独立分享回填新块用独立标题并补切极简模式；`BlockEditorScreen` 去除重复「手机 AI」按钮；`ExternalAiRelaySheets` 下移悬浮条避开顶栏并支持 JSON 预览卡点按展开全文；`BoardBleManager` 增加按操作 token 独立超时与 `stopEpoch`、粘贴取消补发 `STOP`；`HidDeviceManager` 防 `onResume` 代理连接泄漏；`TypingEngine` 锁内原子覆盖模式/速率；`AiPolishClient` 异步中断 `HttpURLConnection`、多 JSON 候选择优与嵌套对象展平；`AiPolishStore` Keystore 瞬态错误保留密文；`PatientNotesStore` 写盘失败保留脏快照提示并补齐模板 AI 属性；`PixelPetDockOverlay`/`PixelPetEngine` 修复手势异常与生命周期退出后的 `Animatable` 残留与气泡顶部防裁切（默认皮肤保持 `shinchan` 蜡笔小新不变）；
      - **PC 工具（Win/Mac 完整与离线精简版）与 WebHID**：修复 Windows 路径含 `!` 字符崩溃；Windows 钩子粘贴加速不再覆盖图片/文件等非文本剪贴板、写入 `Win+V`/云剪贴板排除格式、多帧连续粘贴校验序列号防覆盖用户复制、补齐物理修饰键检测与退出线程优雅等待；Windows 剪贴板助手优雅先停监听线程再发 `Hello(0)`、Overlapped 迟到包补读不丢帧、补齐 `\r\n` 规范与 UIPI 检测、同步 Lite 版 4 处漂移；macOS 钩子增加 `CFMachPortCreateRunLoopSource` 空指针防崩与 2s 休眠唤醒自愈重建、`SIGHUP`/`SIGTERM` 清理与按 UID 隔离锁文件；macOS 剪贴板助手支持长文本 45s 续租与 `Cmd+C` 变更轮询；WebHID 页面新增 `sessionGen` 防旧会话重连竞态；重打 4 份纯 ASCII 离线资产（`5.5–8.7 KB`）；
      - **CI 门禁加固与单测扩充**：`build-firmware.yml` 改为 `build.needs: [prepare, host-unit-tests]` 强制单测阻断；`build-android.yml` 将 Release Keystore 密钥收窄至仅打包步骤并接入 `gen_pixel_pet_sprites.py --check`；三条工作流补充 `concurrency` 与 `fix/**` 分支触发；扩充固件 C99 单测与 4 组 Android JVM 回归单测，递增至 `v4.9.1`（`versionCode 40062`）。
    - **Material 3 AI 分裂按钮全端统一与设置页角落开发摘要（Commit `122a2ae` / `v4.10.0`）**：
      - 新增 `OrionAiSplitActionButton`（56dp）与 `OrionCompactAiSplitButton`（34dp），将极简首页、沉浸/单块编辑页、入院拆块及病程/评估/沟通横幅的 AI 入口统一升级为「主执行区 + `2dp` 分割缝 + `▾` 切换尾翼」分裂按钮：接力模式去除冗余 `接力·` 前缀直显目标短名（`GPT` / `Gemini` / `DeepSeek` / `豆包` / `选 AI`），API 模式收敛超长场景文案为 `AI 润色` / `AI 生成`，并移除编辑页键盘收起态重复的 `手机AI` 胶囊、统一键盘弹起工具栏辅助切换图标为 `换AI`，彻底解决窄屏文字截断与双手机图标撞车；
      - 新增纯离线 `DevlogDigestSheet.kt`（按日期倒序精简汇总 `2026-12-01` 至 `2026-12-08` 共 7 个开发日里程碑），入口低调置于设置首页右下角（`Airkey v4.10.0 · 开发摘要 ›`）并同步支持点击右上角版本号胶囊弹出，接入 `hasActiveModalOverlay` 自动暂停像素宠物；新增 `AiSplitAndDevlogTest.kt` 单元回归测试并递增至 `v4.10.0`（`versionCode 40063`）。
    - **入院「现病史」一般情况模板与首次病程「病例特点」2–3 行查体概括模板补全及 AI 链路联动（Commit `1b4e174` / `v4.10.1`）**：
      - 对齐《病历书写基本规范》与查房/日常病程统一查体风格：在 `ClinicalTemplateCatalog.kt` 中为「入院记录 → 现病史」补齐「发病以来一般情况常规模板」（精神、饮食、睡眠、大小便、体力及体重），为「首次病程记录 → 病例特点」补齐 2–3 行基本生命体征与心肺腹/双下肢查体概括模板；同步在 `ClinicalQualityGuard.kt` 完善现病史与病例特点质控要点；
      - 编辑器「模板参考提示」快捷插入升级（`ClinicalTemplateCatalog.extractInsertableTemplateAction` + `BlockEditorScreen.kt`）：现病史直显「填入一般情况」、病例特点直显「填入查体模板」、既往/个人/婚育/家族史与体格检查直显「填入模板」，一键在光标处纯净插入可入病历正文而不混入教学提纲；
      - 修复 `AiPolishClient.compactTemplateHintForAdmissionSplit()` 对现病史模板的 160 字截断问题（完整透传一般情况常规模板），并在 `LiteWorkspaceViewModel.kt` 为空 `templateHint` 的首程病例特点补齐默认查体模板兜底；升级 `AiPolishStore.kt` 中②单块润色、③入院拆块、④首程生成默认规则（支持 API 直连与手机 AI 接力共用）并新增 v3 无损迁移（不覆盖用户手改提示词）；
      - 老用户无损升级：`ClinicalTemplateStore.kt` 升至 `schemaVersion = 4` 自动升级未手改的旧默认现病史/病例特点模板，`PatientNotesStore.kt` 加载已有患者时同步刷新完全匹配旧默认的 `templateHint`；补充 7 项 JVM 回归测试（`ClinicalTemplateSchemaTest` + `AiPolishClientTest`）与 `DevlogDigestSheet.kt` 2026-12-18 摘要，按修订号递增至 `v4.10.1`（`versionCode 40064`）。
    - **全栈代码审阅与阶段 A 稳定性止血及三端一致性加固（Commit `1248179` / `v4.10.2`）**：
      - **ESP32-S3-Zero 固件**：BLE 断连在 `s_rb_mtx` 内原子清空 512KB 环形缓冲并中止当前打字/粘贴且不向新连接误发 `OK:STOPPED`；修复 `handle_paste_end()` 被急停唤醒后误报 `ERR:PASTE_PC_CLIP`；修复 `rgb_led.c` 高速打字 100–450Hz RMT 刷新风暴（改为墙钟相位 + 边沿唤醒，息灯态 `portMAX_DELAY` 零空转）；`protocol_core.c` 新增 `airkey_debug_next_chunk` 落地低 MTU=23 无损 `DBG+:` / `DBG:END` 分片；`gatt_cmd_access()` 拒绝 >520B 超长写入（`BLE_ATT_ERR_INVALID_ATTR_VALUE_LEN`）并加锁保护 `s_rx_at_line_start`；补充 `CLIP_STATE_RECEIVING` 超时归零与重启清零、`s_state_spinlock` 保护 USB 挂载/OS 状态、严格 `F1..F24` 解析、钩子防孤立 `F20` 与 OS 枚举 `_Static_assert`；
      - **Android 端（`v4.10.2` / `versionCode 40065`）**：抽离纯 Kotlin `BleStopAckTracker`（跟踪未发/失败 `STOP` 扣减，防止计数泄漏破坏板载物理 `BOOT` 急停）与 `BleDebugAssembler`（完整重组低 MTU `DBG+:`/`DBG:END`），默认 `mtu` 修正为 `23`；修复 `AiPolishStore` Keystore 瞬态异常时保存其他设置误抹原密文并新增设置页免重启「重试读取密钥」；修复 `AiPolishClient.runCancellableHttp()` 取消 TOCTOU 竞态；`OutputSessionController.sendGbkProbeSample()` 手机蓝牙直连分支保存 `sendJob` 补齐取消控制；批量 API 拆块/首程生成回填补齐 `blockExternalSyncVersion++`；`PcClipboardStore` 持久化安装级通知 nonce（杀进程冷启动点通知仍可一键复制）并切换非守护 IO + `flushSync()`；`ExternalAiRelayPersistence` 迁至 `androidx.core.util.AtomicFile` + 非守护后台线程 + `flushSync()`；`TypingEngine.gbkClinicalFallback()` 同步对齐固件全部 24 项临床上下标；`ClinicalTemplateStore` 损坏备份兼容 `.bak`；`ExpressiveTheme` 将 `enableEdgeToEdge` 改用 `DisposableEffect` 减少根部重复调用；补充 `BoardBleProtocolHelpersTest` 等 3 组 JVM 回归测试（共 10 组）与 `2026-12-21` 开发摘要；
      - **Windows / macOS PC 脚本与离线资产**：`Airkey_Clipboard_Win`（完整与 Lite）将监听与热键剪贴板读写全部切至 STA 线程彻底消除退出时 `OnFormClosing.Join` UI 线程死锁，并补齐 Windows `Win+V`/云剪贴板隐私排除标记；`Airkey_Hook_Win`（完整与 Lite）在粘贴加速遇物理修饰键占用时自动无感降级平滑逐字输入（不再丢块，Lite 消除 UIPI 误报）；`Airkey_Clipboard_Mac`（完整与 Lite）在热键修饰键未松开时中止注入并改用 `kCGEventSourceStatePrivate`；重生成 4 份纯 ASCII 离线资产（`5.6–9.0 KB` / `68–105 行`）。
    - **阶段 B 工程化收口、核心大文件模块化拆解、CI 门禁闭环与合入 `main`（Commits `dcce696`..`77fb203` / Tag `v4.11.0`）**：
      - **ESP32-S3-Zero 固件 5 模块拆解**：将 3,345 行 `bridge.c` 拆分为 `bridge_internal.h`、`ble_gatt.c`（428 行）、`usb_keyboard.c`（929 行）、`raw_hid_clip.c`（914 行，单向 Profile 零告警空桩）与 `nvs_prefs.c`（80 行），主文件 `bridge.c` 瘦身至 748 行；
      - **Android Top 3 核心文件拆解与单测扩充**：`AiPolishClient.kt`（1,767 → 278 行）拆出 `clinical/AiHttpTransport.kt`、`clinical/AiPromptBuilder.kt`、`clinical/AiResultParser.kt`；`BoardBleManager.kt` 抽出零 Android 依赖的 `BoardBleProtocol.kt`（状态行解析、UTF-8 代理对分片、差量同步规划、急停追踪与低 MTU 重组）并在 `BoardBleProtocolHelpersTest.kt` 补齐状态机回归单测；`LiteKeyboardActivity.kt`（2,360 → 2,083 行）抽出 `SafStorageCoordinator.kt` 与 `ClipboardIntentCoordinator.kt`；修复 `LiteConnectionActivity.kt`/`KeyboardRuntime.kt`/`themes.xml` 3 处 `lintLite` 历史 Error，更新 `DevlogDigestSheet.kt` 摘要并递增至 **`v4.11.0`（`versionCode 40066`）**；
      - **CI 门禁闭环与合入 `main`**：`build-android.yml` 接入 `gradle lintLite` 零错误强门禁（失败自动上传 Lint 报告）；新增 `scripts/extract_autodeploy_from_android.py` 并在 `verify-tools.yml` 改为直接从 `OutputSessionController.kt` 源码提取 Win/Mac 自动落盘指令执行仿真（彻底消除测试与 App 源码脱钩）；将 `feat/airkey-encoding-icon` fast-forward 合入 `main` 并打基线 Tag **`v4.11.0`**。
    - **双向剪贴板 V2 十二倍扩容（384 KiB）、BLE MTU 517 提速与临床级防误贴护栏（Commits `8f48c60`..`6360d98` / `v4.12.0`）**：
      - **容量与速率双突破**：ESP32-S3-Zero 固件在 PSRAM 模式下将双向物理缓冲由 32 KiB 扩至 **128 KiB**（无 PSRAM 自动回退 32 KiB，绝不 OOM），`sdkconfig.defaults` 与 `ble_gatt.c` 启用 **`MTU=517`**（`clip_tx_task` 单包有效载荷由 240 B 增至 505 B）；PC（C# `DeflateStream` / Python `zlib` / Web `CompressionStream`）与 Android（`ClipboardCodecV2.kt` 原生 `Deflater`/`Inflater`）实现**端到端自动 Raw Deflate 透明压缩**（ESP32 零解压算力开销），明文同步上限由 32 KiB（~1 万字）提升至 **`384 KiB`（约 13.1 万纯汉字 / 15–20 万混排，稳避 Android Binder 1 MB 上限）**，理论综合提速约 5–7 倍；
      - **100% 向后兼容 V1 与精准能力协商**：复用 `0xCA`/`0xCC` `START` 预留字节扩为 32 位长度、`0xC1` 预留 `pkt[8..9]` 扩为 flags + 24 位长度、`0xCB` `flags` bit4/bit5 与帧尾 `rsp[60..63]` 透出固件/手机 V2 能力与实际 KB 上限；Android 经 `commandMutex` 串行握手 `CLIP_CAP:2`（连旧固件不发、零孤儿 OK）；任一端未升级时 ≤32 KiB 正常走 V1 明文，>32 KiB 明确指出需升级组件并**严禁静默降级为逐字硬件打字**；
      - **前台窗口防误贴与端侧加固**：Windows（`GetForegroundWindow` + `AboveNormal` 接收线程）与 macOS（零权限 `NSWorkspace.frontmostApplication.processIdentifier`）在收到 `0xCC START` 时记录前台窗口，写剪贴板后若检测到切窗则回传 `PASTE_ACK_OK_MANUAL (0x04)`，固件跳过 `Ctrl+V/Cmd+V` 并回报 `OK:PASTED_MANUAL` 提示手动粘贴；三端接入流式 384 KiB 防 Zip Bomb 解压与严格 UTF-8 解码；Android 收件箱新增接收进度条、列表预览截断、`ClipboardDetailSheet` 段落 `LazyColumn` 懒渲染、2 MiB 历史总预算与极简草稿迁至独立 `AtomicFile`（解除 32,000 字截断）；重建 4 份纯 ASCII 离线资产（`5.6–10.2 KB` / `68–117 行`），新增 `ClipboardCodecV2Test`（Android 单测增至 11 组 75 项）并递增至 **`v4.12.0`（`versionCode 40067`）**。

---

## 3. 当前验证状态（严禁虚报）

- **已在本机与云端 CI 验证**：
  - GitHub Actions 最近一次三端全绿（**双向剪贴板 V2 `v4.12.0`**，产物均已拉回本机 `dist/` 并完成 `shasum -a 256 -c` 校验 `OK`）：
    - **Build Airkey Android APK**（Commit `6360d98`，Run `50783163634`）：离线脚本/精灵图/自动落盘模板 3 项 `--check` + 11 组（75 项）JVM 单元测试（含新增 `ClipboardCodecV2Test` 384 KiB 压缩/ZipBomb/严格 UTF-8/能力协商/2 MiB 历史预算全量断言）+ **`lintLite` 零错误门禁**全过，产出 `Airkey-Bidirectional-v4.12.0.apk`（`versionCode 40067`，5.8 MB / 6,124,256 B，SHA-256 `f1cf05d9f1b3ccae97548fec768052959e4e51cb26f5926ec4411644cb6be5f5`）；
    - **Build ESP32-S3-Zero Firmware**（Commit `7bdd4cb`，Run `50782804196`）：`host-unit-tests`（GCC C99 + ASan/UBSan 门禁，新增 V2 32/24 位帧编解码断言）与双 Profile（MTU=517 + 128 KiB PSRAM 分级）构建全绿，产出 `ESP32-S3-Zero-zero_4mb-bidirectional_hid-merged.bin`（806 KB / 825,040 B，SHA-256 `48f49dd8a85d72ab5ee93b1d89b6e311fe991d0afeda674a69c7ce5faf42310c`）与 `ESP32-S3-Zero-zero_4mb-keyboard_only-merged.bin`（794 KB / 812,672 B，SHA-256 `f5bcaeaa216c4a1b76b06e238ccbb1bc6e39eb730d82c43b34dd51dfe1ed3188`）；
    - **Verify PC Scripts**（Commit `e2c355f`，Run `50782721079`）：`windows-latest` 与 `macos-latest` 一次全绿，覆盖完整版与 4 份离线精简版 PowerShell 5.1/Python 解压编译、V1+V2 Raw Deflate 大文本（>64 KiB）重组、Zip Bomb 拦截、macOS 零权限前台 PID 检测、**源码实时提取的 Win 空白 `cmd` 与 Mac 空白终端 Heredoc 落盘仿真**、`--check` 同步校验、ASCII/CRLF 约束与 WebHID CRC-16。
- **实测问题排查与已知环境限制**：
  - **部分医院 HIS 病历控件原生屏蔽 `Alt + 小键盘`**：实测实体键盘手工按 `Alt+45217 / 50403 / 020320` 亦无响应，故纯 GBK Alt 码不适用于该类 HIS；**日常首选双向剪贴板助手**（实测约 0.2s 整段秒贴畅通无阻），备选升级后的 **Windows 翻译钩子（开启右键「粘贴加速」或 6–7 档平滑逐字）**。
  - **Windows 10/11 GBK 模式出现全问号 `?`（系统开启 Beta UTF-8）**：因 Windows 十六进制 Alt 码会触发应用内 `Alt+D/E/F` 快捷键乱跳，已全面废弃十六进制模式，改为三条清晰路径：① 双向固件优先运行 `Airkey_Clipboard_Win.bat` 走瞬发粘贴（彻底绕过编码）；② 纯键盘场景下，默认 GBK (CP936) Windows 直接用 **`Windows · GBK（十进制）`** 免脚本打字（现默认开启 `ASCII_ALT` 防中文输入法截胡）；③ 若 Windows 开启了 Beta UTF-8 (CP65001) 或使用 macOS，运行对应单文件翻译钩子（`Airkey_Hook_Win.bat` / `Airkey_Hook_Mac.command`，均支持纯 ASCII 离线键入部署）并将手机切为 **`通用 · 钩子翻译`**，零误触、无视编码与中文输入法直接上屏。
- **尚未验证（需真实硬件与真机环境实测）**：
  - 前序双向固件 `dfc2200` 已完成真机烧录与 macOS 握手；但 **最新 `v4.12.0` 三端产物（V2 固件 `7bdd4cb`、Android `v4.12.0`、新版 V2 Win/Mac 脚本）尚未重刷真机与装包联调**：重点待实测 ① V2 固件 `7bdd4cb` + Android `v4.12.0` + 新版 Win/Mac 脚本三端协商 `MTU=517` 与 `CLIP2=128` 握手，双向实测 1 万字 / 5 万字 / 10 万字（~300–384 KiB）长病历同步耗时、进度条、切窗防误贴（`OK:PASTED_MANUAL`）、超 384 KiB / 旧端混用精确拦截提示及 10 万字收件箱 `LazyColumn` 流畅度；② 阶段 A/B 改造项（BLE 断连清环停打、8–10 档绿灯平滑闪烁、瞬发粘贴急停不误报、低 MTU 诊断、物理 `BOOT` 急停、冷重启剪贴板通知复制、Windows 退出零卡顿与 `Win+V` 排除标记）。

---

## 4. 下一步真机联调验收清单

1. **装包与刷机全链路验收（`v4.12.0` + V2 固件 `7bdd4cb`）**：
   - 使用 `./scripts/flash_zero.sh dist/esp32-s3-zero-zero_4mb-bidirectional_hid-firmware/ESP32-S3-Zero-zero_4mb-bidirectional_hid-merged.bin` 重刷 ESP32-S3-Zero，并安装 `dist/airkey-bidirectional-apk/Airkey-Bidirectional-v4.12.0.apk`（`com.airkey.app` / `versionCode 40067`）；
   - **双向剪贴板 V2 专项实测**：在 Win/Mac 运行新版 `Airkey_Clipboard_*` 助手（先 `--ping` 核验 `BLE MTU=517` 与 `V2 压缩通道(128KiB/最高384KiB)`），双向实测 1 万字 / 5 万字 / 10 万字长文同步与进出进度条、传输途中切窗验证防误贴提示（仅写剪贴板不自动 `Ctrl+V/Cmd+V`）、超过 384 KiB 拒收与旧脚本/旧固件混用精确升级提示、以及 10 万字在收件箱与详情弹窗的滚动流畅度；
   - 同步实测阶段 A/B 改造项：BLE 断连即时清环停打、8–10 档高速打字绿灯平滑 5Hz 闪烁、瞬发粘贴中途急停不误报、硬件诊断全字段完整展示、多次急停后物理 `BOOT` 键仍生效、杀后台后点剪贴板通知一键复制、Windows 退出零卡顿与 `Win+V` 隐私排除、以及现病史/首程模板 / AI 分裂按钮 / 手机 AI 接力 / 像素蜡笔小新体验。
2. **新版 Windows / macOS 纯键盘翻译钩子 & GBK 双路径验证（手机 → 电脑）**：
   - **Windows 医院 HIS / Beta UTF-8**：重新部署或运行新版 `Airkey_Hook_Win.bat`，手机选 `通用 · 钩子翻译`（长文推荐 6–7 档），分别测试 **「平滑逐字」** 与 **「粘贴加速 (`Ctrl+V`)」** 输入 1000 字长文，核验含图片剪贴板不被破坏、`Win+V` 历史不污染、HIS 不卡死与托盘实时 `OK / 丢帧`；
   - **Windows 默认 GBK 裸机**：选 `Windows · GBK（十进制）`，测试记事本 / Word 中英混排与 `SpO₂`/`kg/m²`/`₅..₉`/`⁺`/`⁻` 降级；
   - **macOS 免切输入法**：运行新版 `Airkey_Hook_Mac.command`（授予终端「辅助功能」权限），保持默认简体拼音输入法，验证中英混排、换行、Tab、Emoji 及合盖睡眠唤醒后自动恢复监听。
3. **离线部署与双向剪贴板验证（电脑 ↔ 手机）**：
   - 在已选中 `通用 · 钩子翻译` 状态下测试一键离线部署 4 份新版脚本（`5.6–10.2 KB`），确认释放期间自动切回明文 ASCII 且结束后自动恢复钩子模式、SHA-256 校验还原成功；
   - Windows（`Ctrl+Alt+C`）与 macOS（`Control+Option+C`）实测瞬发粘贴与电脑→手机剪贴板回传（含路径含 `!` 的目录测试）。
