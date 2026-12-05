# 项目进度与 AI 交接快照（Status & Handoff）

> 更新日期：2026-12-05  
> 公开仓库：`https://github.com/robin758/carekey-esp32-s3-zero`  
> 当前开发分支：`feat/clinical-templates`（`lite24-clinical`，基线 Commits `60f23dc`..`832afea`；`main` 保持 `ea0e120` 稳定不动）  
> 详细演进与踩坑复盘见 [DEVLOG.md](DEVLOG.md)  
> 最近一次云端构建全绿（产物均已拉回本地 `dist/` 完成 SHA-256 校验）：
> - 固件双 Profile（ESP-IDF `v5.2.2`）：Actions Run `47269176813`（`keyboard_only` 784 KB + `bidirectional_hid` 788 KB）
> - CareKey Lite Clinical 测试版 APK（`feat/clinical-templates`，按需 `INTERNET` 仅用于用户主动点击 AI 操作，零存储权限）：Actions Run `47296949083`（3m50s，**6.0 MB**，`lite24-clinical`）
> - PC 单文件脚本 & 离线引导脚本还原校验（`windows-latest` `cmd` + PS 5.1 C# 5.0 + `macos-latest` IOKit + WebHID）：Actions Run `47269181098`（Win 14s + Mac 9s）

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
- [x] **CareKey Lite Clinical（Orion Material 3 Expressive）Android App（`android/` + 云端打包）**：
  - 基于 Jetpack Compose + Material 3 Expressive（`material3:1.5.0-alpha15` + `MotionScheme.expressive()`），支持 **4 Tab 临床分块工作台（输入 / 患者 / 收件箱 / 设置）** 与持久化记忆的 **3 Tab 极简快速输入模式**；内置三层可编辑临床模板树（科室 → 疾病谱 → 文书分类 → 分块模板，支持新增/重命名/复制衍生、模板块可选 AI 角色与上下文绑定及 SAF JSON 备份）、**病程 / 评估 / 沟通 / 其他 4 栏目按日期多条折叠时间轴**（含纯 M3 日历与表盘/键盘双模式 24h 时钟）、查房/日常/沟通/出院情况与医嘱预设底稿、入院统一语音采集 AI 拆块、首程/评估/沟通/出院诊疗经过全闭环 AI 生成与首程病例特点自动引用、**9 场景完全透明 AI 配置**（仅保留 DeepSeek 快捷预设）与编辑器「当前 AI 规则提示条（点击直达对应规则）」；
  - 隐私与安全边界：零外部存储权限、按需 `INTERNET`（仅在用户主动触发 AI 润色/拉取模型/测试连接时请求）、API Key 使用 Android Keystore `AES-GCM` 加密保存、配置 `data_extraction_rules.xml` 全面禁止云备份与设备间迁移、患者/模板/剪贴板文件均采用 `AtomicFile` 原子写盘与损坏备份恢复；
  - 双链路与通信核心：`BoardBleManager.kt` 实现统一 GATT 串行队列（`WriteChar`/`WriteDesc`）、多监听订阅、运行时 `0x1237` 动态开关、`commandMutex` 串行命令应答与码点安全分片；`OutputSessionController.kt` 支持小批次（8 码点）加速发送、暂停/急停与返回键二次确认；`OutputRouter.kt` 统一支持 ESP32 与手机直连蓝牙 HID 的快捷微键；
  - `PcClipboardStore.kt` 实现 CRC-16 与分片/字节上限防 OOM 校验、独立文件原子持久化最近 20 条历史、前台自动写剪贴板开关与隐私受控通知（按 ID 传递而非 Intent 明文）；
  - **按电脑系统自动切换编码（2026-12-05 新增）**：
    - **ESP32 固件端（`firmware/main/bridge.c`，同时支持单向与双向 Profile）**：基于纯硬件 USB HID 键盘枚举特征（`tud_hid_set_report_cb` 初始 LED Output Report 与 NumLock 位、`tud_hid_set_idle_cb` 及挂载后 1.8s 稳态防抖，双向模式下可被 PC 助手握手覆盖）自动识别 Windows / macOS，通过 `STATUS:OS=MAC|WIN` 实时推送并在 `DBG:` 中附加 `os=MAC|WIN|UNK`；
    - **Android App 端**：`BoardBleManager.kt` 新增 `detectedHostOs` 解析上述状态，`LiteKeyboardActivity.kt` 结合 ESP32 信号与手机直连蓝牙 HID 设备名启发式识别，识别到 macOS 自动切为 `macOS 十六进制 (UMOD=1, MAC_HEX=1)`、识别到 Windows 自动切为 `Windows GBK (UMOD=2)`，同一宿主机会话内保留用户手动覆盖不反复抢切，并在设置页与快捷输入参数面板提供持久化开关。
- [x] **真机反馈临床工作流/UI 升级 + 全栈 P0/P1/P2 深度审计修复与加固（`lite22-clinical`，云端 3 条 CI 已全绿）**：
  - **真机临床与 UI 精修**：彻底根治「评估/沟通/出院/其他」点「套用模板」因重复 ID 导致的闪退（迁移双层去重 + `itemsIndexed` 组合键）；升级首次病程诊疗计划、查房 5 块（增设「辅助检查」独立块）、日常病程 3 块默认底稿并启动无损自动迁移；实现入院/首程初步诊断自动同步与一键导入、查房一键导入首程诊断与鉴别、独立「依诊断生成诊断依据（场景 ⑤）」与「查房/日常病程分析计划生成（场景 ⑦）」；AI 配置页仅留 DeepSeek 预设并透明展示全部 7 场景触发入口/自动上下文/回填目标，修复标题截断；日期/时间选择器升级为纯 Compose Material 3 日历与 24h 时钟；
  - **固件**：移除重复注册 `ble_gap_event_listener_register` 修复 GAP/Indication 双触发竞态；限制 `MAX_CONNECTIONS=1`；超长行 `discard_until_eol` 丢弃残片；GBK 临床上下标安全降级（`SpO₂`/`kg/m²`/`•`/NBSP）；收紧 `STOP` 独立包识别、`REPORT_ID_KEYBOARD` 与 `strtok_r`；
  - **PC 工具与脚本**：修复 Windows `.bat` Overlapped I/O 缓冲钉住（`GCHandle` + 堆 `NativeOverlapped` + `CancelIoEx`/`GetOverlappedResult`）与 GDI/线程安全；修复 macOS IOKit `CFRetain/CFRelease`、Homebrew `python3` 优先与 UTF-8 环境变量；WebHID 并发锁与 waiter 生命周期清理；`build_zero.sh` Profile 目录隔离与 `flash_zero.sh` 无复位校验烧录；重新生成 Win/Mac 离线引导脚本（单行 ≤ 79 字符、移除 `eval`、补全错误退出）；
  - **Android 核心与 UI**：拆分 `LiteWorkspaceViewModel` + `OutputSessionController`；批量 AI 改用增量 `BatchUndoPatch` 撤销并严格按 `(patientId, scopeTag)` 隔离状态；`PatientNotesStore` 350ms 异步防抖写盘；修复临床编辑器光标移动重复写盘、长按粘贴误覆盖保护、心内/全科质控分流、筛选态上移/下移、模型列表搜索与全量展开、空态停止 60fps 无限旋转及多处键盘遮挡/无障碍语义。

---

## 3. 当前验证状态（严禁虚报）

- **已在本机与云端 CI 验证（基于最新 Commits `60f23dc`..`832afea`）**：
  - GitHub Actions 3 条工作流全绿：
    - **Build CareKey Lite Android APK**（Run `47296949083`，3m50s）：产出 `CareKey-Lite-Bidirectional-v4.0-test30-lite24-clinical.apk`（6.0 MB，R8 混淆与资源压缩通过，拉回本地 `dist/carekey-lite-clinical-apk/` 经 `SHA256SUMS.txt` 校验 `OK`，内置 Win/Mac 离线脚本齐全）；
    - **Build ESP32-S3-Zero Firmware**（Run `47269176813`，`keyboard_only` 1m46s / `bidirectional_hid` 2m0s）：双 Profile 合并固件（784 KB / 788 KB）编译通过，拉回本地 `dist/` 校验 `SHA256SUMS.txt` 全部 `OK`；
    - **Verify PC Clipboard Scripts**（Run `47269181098`，Win 14s + Mac 9s）：`windows-latest` 原生 `cmd` + PowerShell 5.1 编译并跑通 `CareKey_Clipboard_Win.bat --self-test`、`Deploy_CareKey_Win.bat` 字节级 `fc /b` 校验、`macos-latest` IOKit 自检、`Deploy_CareKey_Mac.command` 字节级 `cmp -s` 校验与 WebHID CRC-16 校验全部通过；
  - 本机额外核验：35 个 Kotlin 文件括号/签名/成员引用、XML、`bash -n`、`py_compile`、`node --check` 与隐私/密钥扫描全部通过。
- **实测问题排查与已知环境限制（2026-12-05 新增）**：
  - **Windows 10 传统记事本中文无法显示（GBK 全 `?` / Alt+X 乱码 / 十进制全是字母）**：经核查 `firmware/main/bridge.c`、`gbk_table.c` 与 Windows 输入机制，十进制变字母（`codepoint % 256`）反证了固件 HID 键盘、`Left Alt`、小键盘数字与 `NumLock` 均工作正常；问题源于 Windows 10 系统与记事本特性：
    1. Win10 传统记事本（Win32 `Edit` 控件）原生不支持 `Alt+X`（仅 RichEdit / Word / Win11 记事本支持），且对 `Alt+0+十进制` 仅取模 256 映射单字节 ANSI 字符；
    2. **GBK 全变问号 `?`** 为系统代码页/输入法未按 CP936 解析双字节 GBK Alt 码所致，需排查：① 关闭「区域 → 管理 → 更改系统区域设置」里的 **Beta UTF-8 (CP65001)** 并确认非 Unicode 语言为 **中文(简体，中国)**（需重启）；② 开启 Win10 2004+ 微软拼音「常规 → 兼容性（使用以前版本的微软拼音输入法）」；③ 保持中文输入法而非独立 `ENG` 键盘布局；④ 双向固件下运行 `CareKey_Clipboard_Win.bat` 走瞬发粘贴可直接绕过 Alt 码限制。
- **尚未验证（需真实硬件与真机环境实测）**：
  - **尚未在 ESP32-S3-Zero 真机上烧录最新 `keyboard_only` / `bidirectional_hid` 固件并完成实机联调**；
  - 尚未在真实 Android 手机上安装最新 `lite22-clinical` APK 验证全部临床流程（评估/沟通/出院/其他套用模板、查房 5 块/日常病程 3 块自动升级、7 场景 AI 接口、M3 日历时钟），亦尚未在真实 Windows 10/11、macOS 与 Android 手机之间完成端到端双向剪贴板传输与离线键入脚本实测。

---

## 4. 下一步真机联调验收清单

1. **刷机与装 App**：
   - 将最新 `ESP32-S3-Zero-zero_4mb-bidirectional_hid-merged.bin` 通过 `https://espressif.github.io/esptool-js/` 从偏移 `0x0` 刷入板子（或本地 `./scripts/flash_zero.sh`）；
   - 安装最新 `lite24-clinical` APK，核验双链路状态药丸、评估/沟通/出院/其他套用模板零闪退、评估/沟通/其他按日期多次新建折叠卡片、入院/出院评估一键 AI 生成、入院/出院沟通默认开启自动 AI 生成开关与其他沟通预设话术底稿、出院「入院时情况」自动预填首程病例特点与一键重同步、出院诊疗经过 AI 汇总与出院情况医嘱预设底稿、模板块可选 AI 角色与上下文绑定、编辑器当前 AI 规则条一键直达 9 场景配置、纯 M3 日历与时钟选择器及 Obsidian `.md` 导出。
3. **单向打字、控制键与硬件运维验证（手机 → 电脑）**：
   - 验证 RGB 灯色（若红绿反色在 Actions 选 `rgb_order = grb` 重编）、2 分钟静默空闲自动息灯与操作唤醒，以及拔插重启后 NVS 偏好（模式/速度/`ASCII_ALT`/`MAC_HEX`）断电记忆；
   - 验证小批次加速发字、暂停/急停与返回键拦截、快捷微键（ESP32 与手机直连 HID 均生效），以及设置页「硬件状态诊断（DEBUG）」输出；
   - Windows 10/11（记事本 / Word / HIS）测试 GBK 模式（含 `SpO₂`/`kg/m²`/`•` 降级与 `ASCII_ALT`）；macOS 切「Unicode 十六进制输入」测试中英混排。
4. **离线电脑脚本键入部署与双向剪贴板验证（电脑 → 手机）**：
   - 离线键入并还原 `Deploy_CareKey_Win.bat` / `Deploy_CareKey_Mac.command`，校验 SHA-256 与运行；
   - Windows（`Ctrl+Alt+C`）与 macOS（`Control+Option+C`）实测长文本/中文/Emoji 回传、前台自动复制、后台隐私通知按 ID 一键复制及打字/回传交替无卡死。
