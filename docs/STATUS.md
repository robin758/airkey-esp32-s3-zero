# 项目进度与 AI 交接快照（Status & Handoff）

> 更新日期：2026-12-06  
> 公开仓库：`https://github.com/robin758/airkey-esp32-s3-zero`  
> 当前开发分支：`feat/airkey-encoding-icon`（云端最新全绿基线 `aa0b127` / Android `v4.1.1`，旧分支 `feat/clinical-templates` 已清理；`main` 保持 `ea0e120` 稳定不动）  
> 详细演进与踩坑复盘见 [DEVLOG.md](DEVLOG.md)  
> 最近一次云端构建全绿（产物已拉回本机 `dist/` 并完成 SHA-256 校验）：
> - 固件双 Profile（ESP-IDF `v5.2.2`，Commit `510bc01` / `aa0b127`）：Actions Run `47653441006`（`keyboard_only` + `bidirectional_hid`）
> - Airkey 双向临床版 APK（`com.airkey.app` **v4.1.1 / versionCode 40046**，应用名 `Airkey`，Commit `aa0b127`）：Actions Run `47653441074`（3m59s）
> - PC 单文件脚本 & 离线引导脚本还原校验（`windows-latest` `cmd` + PS 5.1 C# 5.0 + `macos-latest` IOKit + WebHID）：Actions Run `47589369434`（PC 脚本无变动沿用全绿校验）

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
  - `tools/windows/Airkey_Clipboard_Win.bat`：唯一自包含单文件（纯明文 `.bat` 内嵌 PowerShell 5.1 + C# 5.0 调 `SetupAPI`/`hid.dll`/`RegisterHotKey`），双击静默驻留托盘（32×32 GDI+ 1:1 复刻 Android Airkey 图标），仅注册 `Ctrl+Alt+C` 一键复制并发送（无新选中时兜底发已有剪贴板），同时后台监听 `0xCC` 手机瞬发粘贴；
  - `tools/macos/Airkey_Clipboard_Mac.command`：唯一自包含单文件（内嵌纯系统 `python3` + `ctypes` 调 `IOKit.framework`，无需第三方库与输入监控权限），支持后台监听手机瞬发粘贴与「快捷指令」绑定 `Control+Option+C` 静默回传剪贴板；
  - `scripts/gen_android_bootstrap_assets.py`：自动将两份 PC 脚本压缩封装为 100% 纯 ASCII 且带 SHA-256 校验的离线引导脚本打入 APK（`Deploy_Airkey_Win.bat` / `Deploy_Airkey_Mac.command`），并同步 `tools/windows/Airkey_Enable_Win_Hex.bat`（纯 ASCII + CRLF）至 `android/app/src/main/assets/pc_scripts/Airkey_Enable_Win_Hex.bat`，供无网/无 U 盘电脑通过 ESP32 键盘直接键入运行；
  - `tools/web/clipboard-debug.html` + `serve.sh`：Chrome/Edge WebHID 调试台。
- [x] **Airkey（原 CareKey Lite Clinical，Orion Material 3 Expressive）Android App（`android/` + 云端打包）**：
  - 基于 Jetpack Compose + Material 3 Expressive（`material3:1.5.0-alpha15` + `MotionScheme.expressive()`），支持 **4 Tab 临床分块工作台（输入 / 患者 / 收件箱 / 设置）** 与持久化记忆的 **3 Tab 极简快速输入模式**；内置三层可编辑临床模板树（科室 → 疾病谱 → 文书分类 → 分块模板，支持新增/重命名/复制衍生、模板块可选 AI 角色与上下文绑定及 SAF JSON 备份）、**病程 / 评估 / 沟通 / 其他 4 栏目按日期多条折叠时间轴**（含纯 M3 日历与表盘/键盘双模式 24h 时钟）、查房/日常/沟通/出院情况与医嘱预设底稿、入院统一语音采集 AI 拆块、首程/评估/沟通/出院诊疗经过全闭环 AI 生成与首程病例特点自动引用、**9 场景完全透明 AI 配置**（仅保留 DeepSeek 快捷预设）与编辑器「当前 AI 规则提示条（点击直达对应规则）」；
  - 隐私与安全边界：零外部存储权限、按需 `INTERNET`（仅在用户主动触发 AI 润色/拉取模型/测试连接时请求）、API Key 使用 Android Keystore `AES-GCM` 加密保存、配置 `data_extraction_rules.xml` 全面禁止云备份与设备间迁移、患者/模板/剪贴板文件均采用 `AtomicFile` 原子写盘与损坏备份恢复；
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
    - **全栈稳定性、编辑器流畅度与模块化拆分加固（`510bc01` + `aa0b127` / `v4.1.1`）**：
      - 固件侧（`bridge.c`）：订阅 `0x1236` 后改由 `usb_keepalive_task` 按 15ms 节拍重试发送初始 `STATUS` 序列防丢包；修复 `type_alt_hex()` 小键盘 `+` 键缺少 `key_up_ms` 释放间隔；`utf8_next()` 补齐续字节/过长编码/代理区校验；
      - Android 通信层（`BoardBleManager.kt` / `OutputRouter.kt`）：配置同步（含 `KEY_ROLL`）与快捷微键统一经 `commandMutex` 串行差量同步与滑杆 180ms 防抖合并，消除孤儿 `"OK"` 干扰流水线 ACK 与 NVS 频写，移除 `onResume()`/重连重复下发；
      - 编辑页性能与 UI 模块化（`PatientNotesStore.kt` / `LiteKeyboardActivity.kt` / `LiteWorkspaceDialogs.kt` / `AiSettingsScreen.kt` / `CourseNoteSheets.kt`）：规则条改用 `remember` 缓存的轻量上下文就绪快照，完整 AI 上下文改为点击 AI 时惰性构建；下沉 `LogStore.entries` 订阅粒度；拆分超大 UI 文件保持职责单一。
- [x] **真机反馈临床工作流/UI 升级 + 全栈 P0/P1/P2 深度审计修复与加固（`lite22-clinical`，云端 3 条 CI 已全绿）**：
  - **真机临床与 UI 精修**：彻底根治「评估/沟通/出院/其他」点「套用模板」因重复 ID 导致的闪退（迁移双层去重 + `itemsIndexed` 组合键）；升级首次病程诊疗计划、查房 5 块（增设「辅助检查」独立块）、日常病程 3 块默认底稿并启动无损自动迁移；实现入院/首程初步诊断自动同步与一键导入、查房一键导入首程诊断与鉴别、独立「依诊断生成诊断依据（场景 ⑤）」与「查房/日常病程分析计划生成（场景 ⑦）」；AI 配置页仅留 DeepSeek 预设并透明展示全部 7 场景触发入口/自动上下文/回填目标，修复标题截断；日期/时间选择器升级为纯 Compose Material 3 日历与 24h 时钟；
  - **固件**：移除重复注册 `ble_gap_event_listener_register` 修复 GAP/Indication 双触发竞态；限制 `MAX_CONNECTIONS=1`；超长行 `discard_until_eol` 丢弃残片；GBK 临床上下标安全降级（`SpO₂`/`kg/m²`/`•`/NBSP）；收紧 `STOP` 独立包识别、`REPORT_ID_KEYBOARD` 与 `strtok_r`；
  - **PC 工具与脚本**：修复 Windows `.bat` Overlapped I/O 缓冲钉住（`GCHandle` + 堆 `NativeOverlapped` + `CancelIoEx`/`GetOverlappedResult`）与 GDI/线程安全；修复 macOS IOKit `CFRetain/CFRelease`、Homebrew `python3` 优先与 UTF-8 环境变量；WebHID 并发锁与 waiter 生命周期清理；`build_zero.sh` Profile 目录隔离与 `flash_zero.sh` 无复位校验烧录；重新生成 Win/Mac 离线引导脚本（单行 ≤ 79 字符、移除 `eval`、补全错误退出）；
  - **Android 核心与 UI**：拆分 `LiteWorkspaceViewModel` + `OutputSessionController`；批量 AI 改用增量 `BatchUndoPatch` 撤销并严格按 `(patientId, scopeTag)` 隔离状态；`PatientNotesStore` 350ms 异步防抖写盘；修复临床编辑器光标移动重复写盘、长按粘贴误覆盖保护、心内/全科质控分流、筛选态上移/下移、模型列表搜索与全量展开、空态停止 60fps 无限旋转及多处键盘遮挡/无障碍语义。

---

## 3. 当前验证状态（严禁虚报）

- **已在本机与云端 CI 验证**：
  - GitHub Actions 最近一次全绿（`feat/airkey-encoding-icon`，产物已同步至本机 `dist/` 并完成 `shasum -a 256 -c` 校验）：
    - **Build Airkey Android APK**（Commit `aa0b127`，Run `47653441074`，3m59s）：动态按 `build.gradle` 产出 `Airkey-Bidirectional-v4.1.1.apk`（`versionCode 40046`，6.0 MB，SHA-256 `ebc190e033fc9ac9e8389d70b2da707d46f08e7d4f89cf2d28dd66f6be5b5231`）；
    - **Build ESP32-S3-Zero Firmware**（Commit `510bc01` / `aa0b127`，Run `47653441006`）：产出 `ESP32-S3-Zero-zero_4mb-bidirectional_hid-merged.bin`（820 KB，SHA-256 `c80107bc2e682ffdc821ab8844960190bd8068e22e1d8ef37cff93a05752504c`）与 `ESP32-S3-Zero-zero_4mb-keyboard_only-merged.bin`（786 KB，SHA-256 `ee1a9f9d27f915f4dd4ccaa59b2fbc7afe17d02e007cb56112c05c50896b0cde`）；
    - **Verify PC Clipboard Scripts**（Run `47589369434`，基于 `947d6c7`，PC 脚本本次未改动）：Win / Mac / WebHID 全绿。
- **实测问题排查与已知环境限制（2026-12-05 新增）**：
  - **Windows 10 传统记事本中文无法显示（GBK 全 `?` / 旧版 Alt+X 乱码 / 十进制变字母）**：经核查 `firmware/main/bridge.c`、`gbk_table.c` 与 Windows 输入机制，十进制变字母（`codepoint % 256`）反证了固件 HID 键盘、`Left Alt`、小键盘数字与 `NumLock` 均工作正常；问题源于 Windows 10 系统与记事本特性（故已移除 `Alt+X` 与十进制模式）：
    1. **GBK 全变问号 `?`** 为系统代码页/输入法未按 CP936 解析双字节 GBK Alt 码所致：① 关闭「区域 → 管理 → 更改系统区域设置」里的 **Beta UTF-8 (CP65001)** 并确认非 Unicode 语言为 **中文(简体，中国)**（需重启）；② 或直接运行 `Airkey_Enable_Win_Hex.bat`（写入 `EnableHexNumpad=1`，注销/重启一次）改用 **Windows · Unicode（十六进制）**（兼容 Beta UTF-8）；③ 开启 Win10 2004+ 微软拼音「常规 → 兼容性（使用以前版本的微软拼音输入法）」并保持中文输入法而非独立 `ENG` 键盘布局；④ 双向固件下运行 `Airkey_Clipboard_Win.bat` 走瞬发粘贴可直接绕过 Alt 码限制。
- **尚未验证（需真实硬件与真机环境实测）**：
  - **尚未在 ESP32-S3-Zero 真机上烧录最新 `keyboard_only` / `bidirectional_hid` 固件并完成 1000Hz 极速打字、瞬发粘贴与纯硬件 OS 识别实机联调**；
  - 尚未在真实 Android 手机上安装最新 Airkey APK（`com.airkey.app`）验证全部临床流程、手机直连蓝牙 HID 的 macOS 十六进制打字，亦尚未在真实 Windows 10/11、macOS 与 Android 手机之间完成端到端双向剪贴板传输、瞬发粘贴与离线键入脚本（含 `Airkey_Enable_Win_Hex.bat`）实测。

---

## 4. 下一步真机联调验收清单

1. **刷机与装 App**：
   - 将最新 `ESP32-S3-Zero-zero_4mb-bidirectional_hid-merged.bin` 通过 `https://espressif.github.io/esptool-js/` 从偏移 `0x0` 刷入板子（或本地 `./scripts/flash_zero.sh`）；
   - 安装最新 `Airkey-Bidirectional-v4.1.1.apk`（`com.airkey.app` / `versionCode 40046`，可直接覆盖旧版），核验双链路状态药丸、模板页滑底流畅度、长病历编辑页打字流畅度、全 9 场景精简 AI 输出、评估/沟通/出院/其他按日期折叠卡片、单行防回车跳转开关、实验性滚键开关（默认关闭，连上即同步）与 Obsidian `.md` 导出。
3. **单向打字、控制键与硬件运维验证（手机 → 电脑）**：
   - 验证 RGB 灯色（若红绿反色在 Actions 选 `rgb_order = grb` 重编）、2 分钟静默空闲自动息灯与操作唤醒，以及拔插重启后 NVS 偏好（模式/速度/`ASCII_ALT`/`MAC_HEX`）断电记忆；
   - 验证小批次加速发字、暂停/急停与返回键拦截、快捷微键（ESP32 与手机直连 HID 均生效），以及设置页「硬件状态诊断（DEBUG）」输出；
   - Windows 10/11（记事本 / Word / HIS）测试 GBK 模式（含 `SpO₂`/`kg/m²`/`•` 降级与 `ASCII_ALT`）；macOS 切「Unicode 十六进制输入」测试中英混排。
4. **离线电脑脚本键入部署与双向剪贴板验证（电脑 → 手机）**：
   - 离线键入并还原 `Deploy_Airkey_Win.bat` / `Airkey_Enable_Win_Hex.bat` / `Deploy_Airkey_Mac.command`，校验 SHA-256 与运行；
   - Windows（`Ctrl+Alt+C`）与 macOS（`Control+Option+C`）实测长文本/中文/Emoji 回传、前台自动复制、后台隐私通知按 ID 一键复制及打字/回传交替无卡死。
