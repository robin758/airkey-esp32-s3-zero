# Airkey ESP32-S3-Zero 蓝牙转 USB HID 桥接固件项目

本项目基于 `mechanismlab/carekey-suite`（`lite-input` 分支）的 ESP32-S3 桥接固件进行移植、审计与后续优化，面向 **Waveshare ESP32-S3-Zero** 开发板，用于在医院隔离内网的简体中文 Windows 电脑上通过标准 USB HID 键盘录入病历文字。

## 核心链路

```text
Android 手机（Airkey 双向临床版）
    ▲│  BLE GATT 0x1234（0x1235 写命令 / 0x1236 状态 / 0x1237 双向剪贴板回传）
    │▼
Waveshare ESP32-S3-Zero（ESP32-S3FH4R2，4MB Flash + 2MB Quad PSRAM）
    ▲│  原生 USB HID（免驱：接口 0 标准键盘 + 可选接口 1–3 三车道并行 64B Vendor Raw HID）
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
- `version.json` — **三端统一语义化版本单一真相源**（同时驱动 Android `versionName`/`versionCode`、固件 `airkey_version.h` + BLE `STATUS:FW` + 产物文件名、PC 4 份脚本 `--version` 与协议代号 `Clip-V2 / Hook-V3 / Deploy-V3`），配合 `python3 scripts/bump_version.py patch|minor|major` 一键递增同步与 `--check` CI 强制校验
- `firmware/` — ESP32-S3-Zero 专属 ESP-IDF 模块化固件源码（`bridge.c` / `ble_gatt.c` / `usb_keyboard.c` / `raw_hid_clip.c` / `nvs_prefs.c` / `protocol_core.c` / `rgb_led.c` / `airkey_version.h`，支持 `keyboard_only` 纯单向与 `bidirectional_hid` 双向剪贴板双 Profile 隔离构建）
- `tools/` — 单源极简版 Windows / macOS 双向剪贴板助手（`Airkey_Clipboard_Win.bat` 437 行 / `Airkey_Clipboard_Mac.command` 609 行，**双端均已支持 384 KiB 文本 + 方案 A1 3 车道并行纯 HID 极速传图 + 截屏 90ms 毫秒级入队 24 张 FIFO 自动排队零漏图**——Windows `Win+Shift+S`、macOS `Cmd+Ctrl+Shift+4` 截完区域直接自动发往手机，均内置防 Word/浏览器/文件误发护栏、15 秒去重、`Auto Img ON/OFF` 开关与手动快捷键共用队列）、跨平台纯键盘翻译钩子（`Airkey_Hook_Win.bat` / `Airkey_Hook_Mac.command`，均支持 `--version`）与 WebHID 调试页，详见 [tools/README.md](tools/README.md)
- `android/` — 基于 Jetpack Compose + Material 3 Expressive（Orion 风格）打造的 Airkey Android 客户端源码（内联 72 枚官方 Material Rounded 矢量图标移除 35 MB 图标库与 AppCompat/MDC，5 份静态临床模板/AI 提示词/开发摘要/宠物台词/离线向导配置外置为 `src/main/resources/airkey/*.json`；全局关闭系统 StretchOverscroll 并为全应用底部抽屉接入边缘残余惯性拦截与懒加载，保障上下/左右滑动边界顺滑无顿挫；**`v4.27.0` 收件箱多患者分包采集、跨天顺延编号与双模式一键批量导出 + 极简页识图按钮修复（叠加 `v4.24.0`–`v4.26.0` 全站 18 页 UI 视觉减负与 4 项 Bug 修复）**：收件箱支持纯手机端轻量「分包采集」（平时零占屏、切页/息屏持续归集电脑回传图文，默认 `MMdd-病例NN` 脱敏命名、同天间断「结束→继续」自动顺延不撞号、空袋不耗号、跨天归 `01` 与旧组续收补图）、按日期/按分组双视图与多选「移至分组」、一键 **「导出 1 个总 ZIP（内按患者分子文件夹 + 可选 `notes.txt`）」** 或 **「选 1 次目录批量写出每患者独立 `.zip`」**，同步修复极简页图片速览卡 `✨ 识图` 按钮误填占位符的 Bug；全站 12+ 枚弹框统一迁移 `OrionModalSheet`（修复 `VisionAiRelaySheet` 嵌套滚动崩溃隐患），根治 `OrionSelectableCard` 副标题、`OrionActionButton` 长标签截断与 `PatientDetailScreen`/`LiteConnectionActivity` 分段圆角断裂 Bug；顶部连接条全状态统一纤薄为 34dp 单行状态条；**3 Tab 极简快速输入模式**（默认开启并记忆）采用弹性布局 + 底部固定发送栏（弹键盘始终贴键盘上方一键直发、自动隐藏底部剪贴板速览卡、微键与常用语默认折叠）；**4 Tab 临床分块工作台与患者档案 `.md` 导出**全面采用 M3 Expressive 单层分段分组列表（零外框套白框、去彩色六边形与胶囊汤）——工作台顶栏患者头无框化（根治 `普通·3天` 截断 Bug），6 栏目改用吸顶 M3 下划线标签栏并彻底移除无意义的「全部」堆积视图（默认直入「入院」且切床保留当前栏目），入院折叠态合并语音采集与「首次病程」为一条 40dp 轻量工具栏，发送钮按状态分权（仅未发/改后未重发块亮主色实心钮，已发最新块退为浅灰轻图标仍可一键重发，空/无阳性免改 HIS 块压缩为 46dp 单行灰条）；患者档案采用单行顶栏 + 按需折叠搜索 + M3 `SingleChoiceSegmentedButtonRow` + 单科室自动隐藏筛选 + 86dp 单层分段行（轻点整行直达工作台，次级管理收进 `⋮`），患者详情页同步去「全部」复用下划线标签栏；单块/沉浸编辑页将模板/质控/导入/AI 规则合并为单行互斥胶囊并随弹键盘自动收起（释放 35–50% 正文空间）、微键与常用语默认折叠并新增可选 **「连发 ▸」** 发完本块自动跳过空块切至下一已填块；设置主页、AI 配置页（主/备用模式渐进折叠 + 5 档分段条 + 9 项无边框分段手风琴）、临床模板库（套用/管理切换默认隐藏 12 枚 CRUD 按钮）、外部 AI 接力（单行 ~50dp 待回填浮条）、新建病程（两段式分段日期时间栏）、蓝牙连接页（50dp 横向状态卡）、电脑适配向导（单行横幅/单层 `GBK_OK`/合并部署页头）与运行日志（修复浅色 WCAG AA 对比度）全面统一为低噪原生 M3 分段视觉语言；完整覆盖 **`v4.19.0`–`v4.21.0` 临床全周期工作流与 AI v8 升级**（在院/已出院归档与自然床号排序、患者病情分级与病程到期提醒——普通 3 天/病重 2 天/病危 1 天/自定义 1–7 天、入院拆块后一键衔接新建并 AI 生成首次病程、**首次病程「诊疗计划」默认留空并支持留空依主诊断+入院病史或框内直输主诊断，结合最新临床诊疗指南按「保→查→治→盯」生成个体化首程计划**、首次查房按「验→改→拍→防」强制锁定主诊断与指南纠偏、3 独立块日常病程升级普通病房「按活跃问题写 POMR：变→因→效→调」因果闭环、**入院大框、日常病程 3 块及任意单块编辑页均支持连续拍不限张数纸质/监护/化验/检查/医嘱照片并混选相册与电脑收件箱截图，一步打包发往手机 AI 生成或拆填**、出院诊疗经过自动对比入院 vs 出院前血检验并 100% 汇总影像/超声/内镜等全部非血检查、每块实时显示 `已发 ✓ / 改后未重发 / 无阳性·免改 HIS` 徽标与编辑页 `‹ 上一块 / 下一块 ›` 连续翻页 + `___`/`【待核对】` 高亮跳转、全应用所有 AI 入口均配可点击直达对应规则的透明标签；临床 AI 提示词 v8 融入语音纠错与心内科+国家病历规范红线：入院 HIS 增量阳性模式、初步诊断纯编号清单、首程病例特点保留阴性+阳性完整简短查体、首程鉴别按每个目标疾病分大项各列 5–7 个且单条精简 1–2 句约 45–80 字、独立入院/病情变化/术前/出院评估与含患方提问答复及双方签署栏的 4 大沟通模板），内置精简通用科室/通用模板全套标准文书、按日期折叠病程时间轴、**`v4.23.0`–`v4.27.0` 收件箱按日期/按分组图库网格、分包采集与无限存图引擎（默认按 `今天/昨天/M月d日` 平铺、有分组支持一键切「按分组」、3/4 列紧凑正方形照片墙单屏可见 9–16 张 + 紧凑双行文字卡、彻底解除图片 100 条/64 MB 上限并内置零依赖 L1 内存 `LruCache` + L2 磁盘 `320px` 微缩略图二级缓存与「清理 30 天前旧图」、支持 Google Photos 风格长按滑选 + 移至分组 + 选当天/选此组 + 大图 `HorizontalPager` 左右滑切图与批量导出相册/系统分享/单组与总 ZIP 或批量独立 ZIP/合并文字/多图及整组 AI 识图）**、**AI 双模式共存**——支持按需 `INTERNET` 直连 DeepSeek 等 API 且 API Key 由 Android Keystore `AES-GCM` 加密保存，同时支持零 API **手机 AI App 一键接力**唤起 ChatGPT / Gemini / DeepSeek App / 豆包并复制或系统分享自动解析回填含 JSON 拆块、零外部存储权限且禁用云备份、底部悬浮药丸像素陪伴宠物（默认蜡笔小新 / 可切小橘猫，支持状态联动、台词轮播与浮升避指拖拽）、双链路 BLE+USB 状态指示与固件版本 `FW vX.Y.Z` 展示、USB 未挂载发字拦截、静默自动重连、`0x1237` 动态开关、按宿主机系统自动切换编码、双向瞬发粘贴优先与动态批次极速打字降级、快捷微键、`ASCII_ALT`/`DEBUG` 诊断及离线 PC 脚本一键键入部署，向下兼容单向固件）
- `android-liquid/` — 平行并存的 **Liquid Glass + Haze 2.2** 液态玻璃版 Android 前端工程（与原版统一使用包名 `com.airkey.app`、应用名 `Airkey` 与同源正式签名，同版本号可免卸载直接互相覆盖并 100% 共享数据；已完成阶段 1–3.3 深度重构：独立纯白底蓝青靛流动渐变「A」键翼自适应矢量图标、1 FBO 单次离屏捕获共享顶栏、静止合并底栏胶囊与跨 Tab 悬浮迷你状态胶囊、2×2 Bento 硬件遥测看板、弹性挤压动作条、`≥680dp` 宽屏 `NavigationRail`、GitHub Primer 柔白大底 `#FAFBFC` + 轻雾卡 `#F2F4F8` + 纯白悬浮玻璃三层配色、6 套 Apple/Linear 现代明亮浅色主色与圆点色盘、48dp 轻盈主按钮、防顶撞状态栏乳白玉同心玻璃弹窗、全端 20dp `LiquidPopupMenu` / 无硬边 `LiquidSegmentedTrack` / 统一纯白确认弹窗、柔和浅底发送钮临床工作台/患者进度卡、收件箱分包横条原地自动滑出与 0 角标默认分组纯净照片墙；自动只读复用 `android/` 全部后端与 124 项 JVM 单测并扩充至 **128 项**，配零下载静态推前门禁 `android-liquid/prepush_liquid.sh` 与独立云端工作流 `build-android-liquid.yml`，支持 `bump_version.py` 版本联动与整目录删除零残留回退），详见 [android-liquid/README.md](android-liquid/README.md)
- `.github/workflows/` — GitHub Actions 云端自动构建工作流（固件双 Profile + ESP-IDF `ccache` 并行构建、Android 原版 `./gradlew` 8.13 + 并行 `lint-lite`、Android 液态版 `android-liquid` Gradle 9.6 + 并行 `lint-liquid` 独立按目录触发，以及 Ubuntu 跨平台 + Windows PowerShell 5.1 并行 PC 脚本校验，均配明确 `timeout-minutes` 护栏；`verify-macos-native` 默认改为本机 Mac 执行并在云端仅按需手动勾选）
- `scripts/` — 三端版本同步器 [bump_version.py](scripts/bump_version.py)、**推送前本地全量预检门禁 [prepush_check.sh](scripts/prepush_check.sh)**（自动探测本机 JDK 17 与 Android SDK 35，一键跑完版本/资产、`--macos-native`、固件 C99 ASan/UBSan、Android `./gradlew testLiteUnitTest` + 可选 `--lint` 与隐私防泄漏）、本地构建脚本 [build_zero.sh](scripts/build_zero.sh)、烧录脚本 [flash_zero.sh](scripts/flash_zero.sh)、Deploy-V3 零 Shift Base44 离线资产生成器 [gen_android_bootstrap_assets.py](scripts/gen_android_bootstrap_assets.py)、自动落盘模板同源校验器 [extract_autodeploy_from_android.py](scripts/extract_autodeploy_from_android.py)、独立 PC 脚本自动化回归套件 [test_pc_scripts.py](scripts/test_pc_scripts.py) / [test_pc_scripts.ps1](scripts/test_pc_scripts.ps1) 与像素小橘猫精灵图生成器 [gen_pixel_pet_sprites.py](scripts/gen_pixel_pet_sprites.py)

## 双固件 Profile 说明

- **`keyboard_only`（纯单向标准键盘）**：仅枚举 1 个标准 `HID Keyboard Device`，保持原单向安全边界。
- **`bidirectional_hid`（双向剪贴板扩展，用于个人电脑或经授权环境）**：使用独立 USB PID（`0x303A:0x4012`，`bcdDevice=0x0200`），枚举为 `HID Keyboard (接口 0)` + **3 车道并行 `Vendor Raw HID 64B`（接口 1 `0xFF00` 主控/双向 + 接口 2/3 `0xFF01`/`0xFF02` 高速数据车道，理论 174 KB/s，100% 纯 HID 无 U 盘/MTP/串口且向下兼容老脚本）**，并在 BLE `0x1234` 下新增 `0x1237` 特征值（`MTU=517` + **BLE 5.0 2M PHY + 251B DLE + 7.5–15ms 低延迟连接间隔 + 520B NimBLE 大缓冲池 + 极速流式 Notify** + 128 KiB PSRAM 分级缓冲 + PC/手机端自动 Raw Deflate 压缩），实现双向剪贴板极速互通：**V2 文本上限 `384 KiB`（约 13.1 万纯汉字 / 15–20 万混排，CRC-16/CCITT-FALSE 与严格 UTF-8 校验，内置切窗防误贴保护）**；并支持 **电脑→手机高清图片智能快传分卷回传（`AKIMG` 协议，单遍轻高清压图，小图原尺寸 `q72` 不缩、大图首档 `1600px/q70` 优先单卷 ≤118 KB，最高 6 卷 ~720 KiB，支持截图与单张图片文件复制）**，同时向下兼容 V1 32 KiB 旧端。
- 两个 Profile 均内置 `STATUS:USB=0/1` 实时挂载上报、2 分钟空闲自动息灯（夜班护眼）与 NVS 偏好断电记忆（模式/速率/`ASCII_ALT`）。

## 三端统一版本命名规范与自动更新

本项目以根目录 [version.json](version.json) 作为唯一版本真相源，执行 **“产品版本 `vX.Y.Z` 三端统一 + 协议代号（`Clip-V2` / `Hook-V3` / `Deploy-V3`）独立演进”** 规范：

| 端侧 | 产物文件名 / 标识 | 运行时版本展示 | 自动同步位置 |
| :--- | :--- | :--- | :--- |
| **Android App（原版 / Liquid）** | `Airkey-Bidirectional-vX.Y.Z.apk` / `Airkey-Liquid-vX.Y.Z-liquid.apk` | 设置页右上角 `vX.Y.Z`（Liquid 版附 `-liquid`）+ 开发摘要 | `android/app/build.gradle` + `android-liquid/app/build.gradle`（`versionName` / `versionCode`） |
| **ESP32-S3-Zero 固件** | `Airkey-FW-vX.Y.Z-zero_4mb-<profile>-merged.bin` | BLE `STATUS:FW=X.Y.Z` + `DBG:` + App 硬件页显示 `FW vX.Y.Z` | `firmware/main/airkey_version.h` |
| **PC 端 4 份单源脚本** | 保持固定文件名 `Airkey_{Clipboard,Hook}_{Win,Mac}.{bat,command}`（免改快捷方式） | 启动横幅 / 托盘菜单头 + 命令行 `--version` | `tools/{windows,macos}/*` + `assets/pc_scripts/Deploy_*` |

- **一键递增与同步**：每次迭代前运行 `python3 scripts/bump_version.py patch|minor|major`（修复 `patch` / 新特性 `minor` / 破坏性升级 `major`），自动更新 `version.json` 并全量同步上述三端文件与 4 份离线部署资产；
- **CI 强制门禁**：三条 GitHub Actions 均执行 `python3 scripts/bump_version.py --check`，任一端漏同步将立即阻断构建。

## 本地开发预检与云端编译烧录

### 本地推前一键预检（推荐开发机配置，推送前 100% 拦截编译与单测错误）
- **macOS 标准工具链路径（Homebrew，无需安装 Android Studio）**：
  - JDK 17：`/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home`（`brew install openjdk@17`）
  - Android SDK 35：`/opt/homebrew/share/android-commandlinetools`（`brew install --cask android-commandlinetools`，含 `platforms/android-35` 与 `build-tools/35.0.0`）
  - Gradle 8.13：统一使用仓库内置 **`android/gradlew`**（锁定 `gradle-8.13-bin.zip`，避免与系统全局 `gradle 9.x` 冲突）
- **一键预检命令**：推送前执行 `bash scripts/prepush_check.sh`（改动 Android UI/Compose/资源时加 `--lint`），自动探测上述路径并本地跑完版本同步、PC 脚本（macOS 自动加 `--macos-native`）、固件 C99 ASan/UBSan、Android `./gradlew testLiteUnitTest`（+ `lintLite`）与隐私扫描。
- **本地与云端分工**：本地负责推送前 10–30 秒排雷（消灭云端反复红灯）；云端 GitHub Actions 负责真实 `windows-latest` PowerShell 5.1/.NET 实测、容器化 `espressif/idf:v5.2.2` 免装本地 ESP-IDF 出双固件，以及零残留环境的固定 Release Keystore 正式签名与产物/SHA-256 长期归档。

### 云端编译与烧录（最终用户免装环境）

1. 在 GitHub 仓库的 **Actions** 中下载最新构建产物：
   - **Build ESP32-S3-Zero Firmware**：按 `version.json` 动态产出 `Airkey-FW-v<version>-zero_4mb-keyboard_only-merged.bin`（纯单向）与 `Airkey-FW-v<version>-zero_4mb-bidirectional_hid-merged.bin`（双向版，当前 **`v4.30.0`**，与 `v4.22.0`–`v4.29.0` 方案 A1 固件功能 100% 一致，含 **3 车道并行纯 HID（理论 174 KB/s）+ 288B 乱序流式重组** 叠加 USB↔BLE 流水线与 BLE 5.0 2M PHY + 251B DLE + 7.5–15ms 连接间隔 + 520B NimBLE 缓冲池，已刷 `v4.27.0`/`v4.29.0` 的三块开发板均无需重刷，C99 ASan/UBSan 门禁保护）；
   - **Build Airkey Liquid Android APK（液态玻璃新前端）**：按 `version.json` 动态产出 `Airkey-Liquid-v<version>-liquid.apk`（当前 **`v4.30.0-liquid` / `versionCode 40091`**，包名 `com.airkey.app` / 应用名 `Airkey` / 固定 Release Keystore 正式签名，与原版免卸载互盖；含阶段 1–3.3 全量液态玻璃视觉重构、纯白底流动渐变「A」键翼矢量图标、最新 `v4.30.0` 内嵌开发摘要、**128 项** JVM 单测与 `lint-liquid` 零错误门禁）；
   - **Build Airkey Android APK（原版双向临床前端）**：按 `version.json` 动态产出 `Airkey-Bidirectional-v<version>.apk`（当前 **`v4.30.0` / `versionCode 40091`**，包名 `com.airkey.app`；已接入仓库固定 Release Keystore 正式签名，可免卸载直接覆盖固定签名 `v4.15.3`–`v4.29.0` 升级；同源 `./gradlew` 8.13 + 并行 `lint-lite` 门禁，覆盖 **15 组 124 项 JVM 单测**、APK 全资产打包门禁与 R8 `mapping.txt` 归档；同步内置 `v4.30.0` 最新开发摘要与 4 份 Deploy-V3 离线脚本资产，完整保留 macOS `Cmd+Ctrl+Shift+4` 与 Windows `Win+Shift+S` 双端 24 张 FIFO 自动截屏排队、收件箱多患者分包采集/双模式零权限批量导出、全站 18 页视觉减负及临床工作流 AI v8，同时兼容单向与双向固件）。
2. 将 Waveshare ESP32-S3-Zero 进入下载模式：**按住 `BOOT` 键不放 → 点按一下 `RESET` 键 → 松开 `BOOT` 键**。
3. 选择以下任一方式刷入合并固件（烧录地址均为 **`0x0`**）：
   - **浏览器免安装刷机**：用 Chrome / Edge 打开 [Espressif ESP Tool JS](https://espressif.github.io/esptool-js/)，连接开发板串口，地址填 `0x0`，选择对应 `*-merged.bin` 点击 Program。
   - **命令行刷机**：安装轻量工具 `pip3 install esptool` 后执行 `./scripts/flash_zero.sh <merged.bin路径>`。

## Windows / macOS 不同场景使用速查

同一份固件同时支持 Windows 与 macOS，无需重刷，按实际环境选最省事的路径即可：

| 使用场景 | 硬件 / 固件要求 | 电脑端准备 | 手机 Airkey 编码设置 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| **① 双向瞬发粘贴（首选）** | `bidirectional_hid` 固件 | 运行剪贴板助手：`Airkey_Clipboard_Win.bat` / `Airkey_Clipboard_Mac.command` | **无需关心编码**（助手在线自动走秒贴） | 约 0.2s 整段秒出，无视 GBK/UTF-8 与输入法；支持 `Ctrl+Alt+C` / `Control+Option+C` 一键回传**剪贴板文字或高清图片**（截图/单张图片文件自动智能分卷） |
| **② Windows 默认 GBK 裸机（老 HIS）** | 任意固件 / 手机蓝牙直连 | **零脚本、免配置** | **`Windows · GBK（十进制）`** | 即插即用；默认 10 档满速 + 滚键开 + 数字小键盘直出（纯中文 ~92 字/秒、混排 120+ 字/秒），老 HIS 可调低档位 |
| **③ 兜底：Windows 开了 Beta UTF-8 或 HIS 屏蔽 Alt 码（且无法用剪贴板助手）** | 任意固件（含 `keyboard_only`）/ 手机蓝牙直连 | 双击运行 `Airkey_Hook_Win.bat`（V3 免管理员驻留托盘） | **`兜底 · 钩子翻译`** | 纯键盘 **V3 双键 16×16 零序和弦 + Raw Deflate**（千字约 0.7 秒），**零快捷键误触**；右键可切「平滑逐字 / 粘贴加速 (`Ctrl+V`)」并查看 `OK/丢帧`（仅作剪贴板助手不可用时的兜底） |
| **④ 兜底：macOS 纯键盘（无法开剪贴板助手）** | 任意固件（含 `keyboard_only`）/ 手机蓝牙直连 | 双击运行 `Airkey_Hook_Mac.command`（V3 首次勾选终端「辅助功能」） | **`兜底 · 钩子翻译`** | **无需切换「Unicode 十六进制输入法」**，保持日常简体拼音千字约 0.7 秒极速直出（Mac 日常首选仍推荐免权限双向剪贴板助手） |
| **⑤ 无网 / 禁 U 盘电脑部署脚本** | ESP32-S3-Zero（任意固件）或手机直连蓝牙（仅翻译钩子） | 切英文输入法；**Win 开空白 `cmd` / Mac 开空白「终端」（全程 0 手敲命令）** | 设置 → **「离线部署电脑脚本」** | 内置 4 份 **Deploy-V3 零 Shift Base44（Mac LZMA9 / Win Deflate9，免疫 CapsLock）** 离线部署包：**Mac 自动 9 档 ~10–14 秒 / Win 空白 `cmd` 零回显自动 7 档稳健落盘约 1.5–2 分钟（点击开始先弹确认提示，若失败手动调至 5 档重试，每行打 `.` 同步且支持急停自动 `Esc` 干净退场；日常 GBK 仍维持 10 档）**，自动校验 SHA-256 落盘「下载」并弹窗定位，详情见 [tools/README.md](tools/README.md) |

> **Windows 环境前提与三层降级规则**：
> - **系统要求**：Windows 离线部署与脚本运行依赖系统自带的 **PowerShell 5.1 + .NET Framework 4.5+ / `csc.exe`**（Windows 10/11 均原生内置、免管理员权限）；**未升级 .NET 4.5+ 的 Win7 裸机、XP，或被医院杀毒/AppLocker 禁止运行 PowerShell/动态编译的电脑**无法运行脚本。
> - **自动降级与防乱码守护**：刷入 `bidirectional_hid` 固件后，电脑运行剪贴板助手即自动走 **① 双向瞬发粘贴**；若电脑未运行助手、拔插到受限/Win7 电脑或瞬发超时，App **默认自动保底切回 ② `Windows · GBK` 免脚本直打**（零软件依赖；单次超 32 KiB 除外，防误触拦截不自动逐字敲）。仅在剪贴板助手不可用时才需展开使用兜底方案 **③/④ 翻译钩子 V3**：未检测到剪贴板助手且停留在兜底钩子模式时，顶部胶囊亮橙色警告，首次发送前自动弹窗拦截并提供一键「切回 GBK 并发送」，彻底防止忘开脚本打出乱码。

## 临床 AI 双模式（API 直连 / 手机 AI App 一键接力）

Airkey 内置 10 大临床场景上下文拼装、去重与结构化 JSON 拆块解析（极简润色、单块整理、入院拆块、首次病程与指南驱动诊疗计划、诊断依据、鉴别诊断、日常 3 块拆填与 POMR 病程/查房分析计划、评估与医患沟通、出院诊疗经过），支持两种模式并存：

- **API 直连（默认，如 DeepSeek API）**：在「设置 → AI 配置」填入接口与 API Key（Android Keystore `AES-GCM` 加密保存），点击 AI 按钮应用内一步自动出字并支持手改冲突保护与一键撤销。
- **手机 AI App 一键接力（零 API，支持 ChatGPT / Gemini / DeepSeek App / 豆包，覆盖 10 大临床场景 + 不限张数单/多图带图生成与综合识图）**：
  - 无需放弃已配好的 DeepSeek API：在极简输入、单块/沉浸编辑器、入院拆块及病程/评估/沟通卡片的 AI 分裂按钮右侧点击 **`▾` 尾翼**（或长按 AI 主按钮），即可弹出 2×2 面板选择手机已安装的 **ChatGPT / Gemini / DeepSeek App / 豆包**（或系统分享至 Claude/Kimi/元宝、仅复制提示词、单次切用已配 API）；也可在「AI 配置 → 0. 默认 AI 运行方式」切换为默认接力模式；
  - **不限张数连续连拍 / 相册 / 电脑截图多源混选与 AI 综合识图**：支持在收件箱（已解除图片张数与体积自动淘汰上限）、入院统一采集框、日常病程 3 块口述框以及**任意单块编辑页**直接连续拍照、相册多选或勾选电脑回传截图（不设张数上限），通过 `FileProvider`（零外部存储权限）连同场景上下文或识图预设（**综合检验/检查提取 / 精准 OCR 转文字 / 自动记忆的自定义提示词**）一键打包传给 ChatGPT / Gemini / DeepSeek App / 豆包或系统分享；
  - **去程**：自动按当前场景拼好完整提示词并同步写入剪贴板兜底，文本场景优先通过 `ACTION_SEND` 预填、识图场景通过 `ACTION_SEND` / `ACTION_SEND_MULTIPLE` 附带图片与提示词唤起目标 App；
  - **回程**：在外部 AI 生成后点 **「复制」** 切回 Airkey（自动指纹去重弹窗确认，分屏/小窗下可点顶部接力条「从剪贴板回填」），或直接点 **「分享 → 回填到 Airkey 病历」**；识图回传弹框额外支持 **「直接发送到电脑」「填入输入框」「存为患者新块」**，单块自动清理 Markdown/`<think>`（保留 `___` 占位符），入院拆块与首次病程自动解析 JSON 填入各分块并完整支持撤销。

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
- [x] 完成 `v4.15.0`–`v4.29.0` 全链路演进：固定 Release Keystore 签名、自动保底 GBK、电脑剪贴板高清图片回传与多图 AI 识图、**Windows（`Win+Shift+S`）与 macOS（`Cmd+Ctrl+Shift+4`）双端截完自动入队 + 24 张 FIFO 连续截图自动排队**、`v4.18.0` USB↔BLE 真流水线边收边发 + 零延时 Notify、`v4.19.0`–`v4.21.0` 临床工作流与 AI v8 + 单块直挂不限张数照片发手机 AI、`v4.22.0` **方案 A1 3 车道并行纯 HID（理论 174 KB/s）**、`v4.23.0` 按日期 3/4 列图库收件箱 + 无限存图、`v4.24.0`–`v4.26.0` Android 全站 18 页 UI 视觉减负与 4 项 Bug 修复、`v4.27.0` 收件箱多患者分包采集/跨天顺延编号/框选移组/双模式零权限批量导出与极简页 `✨ 识图` 修复、`v4.28.0` 收件箱传图中禁点「下一位 ▸」（「结束」保持可用）与分块列表去除发送状态文字保留按钮变色，以及 **`v4.29.0` macOS 截屏自动入队 24 张 FIFO 排队、官方 Gradle 8.13 Wrapper 与 `scripts/prepush_check.sh` 本地推前全量门禁**
- [x] **`Airkey-B156`、`Airkey-C07E` 与 `Airkey-A4CA` 三板实机均已刷入双向 3 车道固件并完成 `verify_flash` 回读校验**（4.0–4.1s 写入 831,344 B，`-- verify OK (digest matched)`；与 `v4.28.0`–`v4.30.0` 固件功能 100% 一致无需重刷）
- [x] **完成 `v4.30.0` 全端发版（Tag `v4.30.0` / `versionCode 40091`）与平行液态玻璃前端 `android-liquid/` 阶段 1–3.3 深度重构**（统一包名 `com.airkey.app` / 应用名 `Airkey` / 固定 Release 签名，独立纯白底流动渐变「A」键翼矢量图标 + 单次离屏捕获 1 FBO + GitHub Primer 柔白轻雾三层浅色配色与 6 套 Apple/Linear 现代明亮主色 + 48dp 轻盈主按钮 + Bento 硬件看板 + 悬浮迷你状态胶囊 + 乳白玉防遮挡玻璃弹窗与全站纯白确认框 + 全端 20dp `LiquidPopupMenu` & 无硬边 `LiquidSegmentedTrack` + 柔和发送钮工作台 + 收件箱分包横条自动滑出与 0 角标默认分组照片墙 + 双前端共享 `v4.30.0` App 内开发摘要 + 128 项 JVM 单测与 `lint-liquid` 0 errors，可与原版 `v4.30.0` 免卸载互盖）
- [ ] 待手机端实测 `Airkey-Liquid-v4.30.0-liquid.apk` / `Airkey-Bidirectional-v4.30.0.apk`（核验 `v4.30.0` 版本号与新增 `2027-01-02` 开发摘要、流动「A」键翼图标、统一磨砂空间管理抽屉与收件箱 0 角标默认分组相册）及双端新版 PC 助手连截排队体验
