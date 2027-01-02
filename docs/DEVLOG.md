# 项目开发日志（Development Log）

> 项目：`airkey-esp32-s3-zero`（Waveshare ESP32-S3-Zero 蓝牙 ↔ USB HID 键盘 / 双向剪贴板桥接）  
> 原则：如实记录每次架构决策、实现变更、踩坑复盘与构建验证状态；未执行真机实测的内容绝不标注为已真机通过。

---

## 2027-01-02｜`android-liquid/` 外观页玻璃预览满铺高对比中轴与浅色通透区间校准（Commit `20e4f9f` / `v4.30.0-liquid`）

- **背景与真机反馈**：真机实测外观设置「玻璃磨砂通透度」预览框时，发现可拖动的 `↔ 滑动试看玻璃` 胶囊正好悬在上下两行之间的纯空白走廊上，左右拖动时下方无文字/色块可看，同时浅色玻璃白罩下限高达 `0.70` 导致「清透」与「平衡默认」层次拉不开。
- **改动（仅触及 `android-liquid/`，原版 `android/` 与固件/PC 零改动）**：
  1. **预览盒中轴满铺高对比临床正文与鲜明色标（[SettingsTabScreen.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/expressive/SettingsTabScreen.kt)）**：预览盒扩至 `116dp` 并铺满 3 行高对比临床正文 + 鲜明彩色标签（主色 `02床`、薄荷青 `双向就绪`、暖橙 `BP 138/86` 与蓝/青/橙三段渐变底），确保透镜滑动轨道正下方贯穿清晰文字与色块；透镜改为 `132×58dp` 大视窗胶囊并将提示收敛到底部小字 `↔ 拖动试看`，顺手将上方开关副标题改为通俗大白话。
  2. **拓宽浅色玻璃「清透 ↔ 默认 ↔ 浓雾」动态范围（[LiquidGlassSurface.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/foundation/LiquidGlassSurface.kt)）**：浅色 `liquidGlass` 白雾下限由 `0.70–0.85` 回调至 `0.46–0.62`、`clearing` 系数由 `0.30` 降至 `0.22`，使「清透」档呈 ~12% 晶体级透明折射、「默认 50%」呈 ~52% 柔和磨砂浮层、「浓雾」档维持 ~85% 厚雾，兼顾浅色三层明度秩序与真实液态玻璃质感。
- **验证状态（云端 Liquid 单线 CI 一次全绿，APK 校验通过，待真机覆盖验收）**：
  - 本地门禁：`bash android-liquid/prepush_liquid.sh` **6/6 全绿**；
  - 云端 CI（Commit `20e4f9f`，Actions Run `53267585600`）：仅触发 `Build Airkey Liquid Android APK` 并**一次全绿**（`build-liquid-apk` **3m28s** + `lint-liquid` **3m57s**，**128 项** JVM 单测 + Lint `0 errors`），产出 `Airkey-Liquid-v4.30.0-liquid.apk`（**5,056,751 B**，SHA-256 `c39f334f910bde125d16c9409d91ecb923da556aa82d6e3d22ea8ace04ee66d3`，已落盘 `dist/airkey-liquid-apk/` 完成 `shasum -a 256 -c`、`aapt2` 与 `apksigner` 证书指纹 `0A:E9:A0:B0:...` 核验）。

---

## 2027-01-02｜`android-liquid/` 图标精修：去除流动「A」顶部圆点并居中微放大（Commit `71072a1` / `v4.30.0-liquid`）

- **背景与真机反馈**：手机桌面实机安装 `v4.30.0-liquid` 后发现原「A」字顶部无线圆点在桌面缩略尺度下视觉类似小人头部 / 字母 `Å`，且略微压低了「A」字重心。
- **改动（仅触及 `android-liquid/` 图标资源，原版 `android/` 与固件/PC 零改动）**：
  - 从 [ic_launcher_foreground.xml](../android-liquid/app/src/lite/res/drawable/ic_launcher_foreground.xml) 与单色图层 [ic_launcher_monochrome.xml](../android-liquid/app/src/lite/res/drawable/ic_launcher_monochrome.xml) 中移除顶部圆点路径，保留蓝青靛流动渐变「A」丝带与内部悬浮空格胶囊横杠，并通过 `<group>` 整体向上平移 `-4.3` 并微放大至 `1.14×`（单色图层 `1.06×`，全图形保持在 `66dp` 自适应安全圆内，外接半径 `32.5 < 33.0`）。
- **验证状态（云端 Liquid 单线 CI 一次全绿，APK 矢量解包实证通过，待真机覆盖验收）**：
  - 本地门禁：XML 解析核验（前景 4 路径、单色 3 路径）+ `bash android-liquid/prepush_liquid.sh` **6/6 全绿**；
  - 云端 CI（Commit `71072a1`，Actions Run `53266232382`）：仅触发 `Build Airkey Liquid Android APK` 并**一次全绿**（`build-liquid-apk` **3m0s** + `lint-liquid` **2m0s**，**128 项** JVM 单测 + Lint `0 errors`），产出 `Airkey-Liquid-v4.30.0-liquid.apk`（**5,040,367 B**，SHA-256 `488c6b64afec0964ba8fb20b5ea8180fa05a2e87be3434ceba3a4db095e48c5f`，已拉回 `dist/airkey-liquid-apk/` 完成 `shasum -a 256 -c`、`aapt2 dump xmltree` 实证去顶圆点居中 4 路径与 `apksigner` 证书指纹 `0A:E9:A0:B0:...` 核验）。

---

## 2027-01-02｜`v4.30.0` 全端版本统一递增、App 内「开发摘要」更新与四路 CI 正式发版（Commit `2765b64` / Tag `v4.30.0`）

- **背景与目标**：`android-liquid/` 已连续完成并入主干与阶段 1–3.3 全量视觉/交互/图标重构，期间一直沿用 `v4.29.0`（`versionCode 40090`），App 内共享的「开发摘要」（`devlog_digests.json`）也仍停留在 `2026-12-30` 的 `v4.29.0`。本次按仓库版本规范正式递增次版本号至 **`v4.30.0`**（`versionCode 40091`），同步更新 App 内开发摘要并完成全端四路 CI 归档与项目文档收口。
- **核心变更**：
  1. **三端版本号自动递增与同步（`python3 scripts/bump_version.py minor`）**：[version.json](../version.json) 递增至 **`4.30.0`**（`androidVersionCode: 40091`），自动同步原版 [android/app/build.gradle](../android/app/build.gradle)（`4.30.0`）、液态版 [android-liquid/app/build.gradle](../android-liquid/app/build.gradle)（`4.30.0-liquid`）、固件 [firmware/main/airkey_version.h](../firmware/main/airkey_version.h)、4 份 `tools/` 单源 PC 脚本版本常量及 4 份 `android/app/src/main/assets/pc_scripts/Deploy_*` 离线部署资产。
  2. **双前端共享 App 内「开发摘要」更新（[devlog_digests.json](../android/app/src/main/resources/airkey/devlog_digests.json)）**：新增 `2027-01-02` 条目《`v4.30.0` 平行液态玻璃前端上线、现代流动「A」矢量图标与全站视觉体系重构》，完整浓缩平行前端零污染并存与 1 FBO 性能底座、GitHub Primer 浅色三层明度景深与 6 套现代明亮主色/48dp 轻盈主按钮/统一磨砂弹窗与菜单分段原语、纯白底流动渐变「A」键翼矢量图标以及收件箱分包横条原地滑出与 0 角标默认分组相册；`android/` 与 `android-liquid/` 共享同一份资源，两版设置页「开发摘要」同步生效。
  3. **项目文档同步与发布 Tag**：更新 [docs/STATUS.md](STATUS.md)、[docs/DEVLOG.md](DEVLOG.md) 与根目录 [README.md](../README.md)，回填四路 CI Run ID 与产物校验哈希，并打上版本 Tag **`v4.30.0`**。
- **验证状态（本地双端门禁 + 云端四路 CI 一次性全部绿灯，产物校验通过，待真机安装抽检）**：
  - **本机推前全量门禁**：`bash scripts/prepush_check.sh`（5/5 全绿，含版本/离线资产 `--check`、`--macos-native`、固件 C99 ASan/UBSan、Gradle 8.13 编译与 124+ 项 JVM 单测——验证 `AirkeyDevlogDigests` 严格倒序与非空断言通过，跑完即停 Gradle 守护进程释放内存）+ `bash android-liquid/prepush_liquid.sh`（6/6 全绿）；
  - **云端 GitHub Actions 四路全绿（Commit `2765b64`）**：
    - `Build Airkey Liquid Android APK`（Run `53261806597`）：`build-liquid-apk` **2m56s** + `lint-liquid` **1m34s**（**128 项** JVM 单测 + Lint `0 errors`），产出 `Airkey-Liquid-v4.30.0-liquid.apk`（**5,040,811 B**，SHA-256 `7ad797568add29bf44b2c16a1a906579aefae795d355f6a077d2616e3e3f45a6`，已落盘 `dist/airkey-liquid-apk/`）；
    - `Build Airkey Android APK`（Run `53261806536`）：`build-lite-apk` **1m51s** + `lint-lite` **2m20s**（**124 项** JVM 单测 + Lint `0 errors`），产出 `Airkey-Bidirectional-v4.30.0.apk`（**7,790,245 B**，SHA-256 `cabf4fca9b37389f90b768719ab8cf45ee03a0ed1ee5aad974ca438c4a8f7ad9`，已落盘 `dist/v4.30.0/android/`）；两版 APK 均经 `shasum -a 256 -c`、`aapt2`（`com.airkey.app` / `versionCode 40091`）、内嵌 `airkey/devlog_digests.json` 解包与 `apksigner` 证书指纹 `0A:E9:A0:B0:...` 一致性校验通过；
    - `Build ESP32-S3-Zero Firmware`（Run `53261806603`）：`host-unit-tests` **9s** + `keyboard_only` **1m07s**（815,072 B，SHA-256 `aa990c0bcef10f801086b22544221228d17b7cd65af3b9918e7293a1c32ff885`）+ `bidirectional_hid` **1m06s**（831,344 B，SHA-256 `3c9a51b54ba14f01936093e2fe6d9abb420a690c0fe62978505c4af6f741bd8d`），已落盘 `dist/v4.30.0/fw-{bi,kbd}/`；固件功能协议零改动，**已刷 `v4.27.0`/`v4.29.0` 的 `Airkey-B156`/`C07E`/`A4CA` 均无需重刷**；
    - `Verify PC Scripts`（Run `53261806525`）：Ubuntu 跨平台 **6s** + Windows PowerShell 5.1 **27s** 全过（`verify-macos-native` 按规则跳过并由本机门禁覆盖）。

---

## 2027-01-02｜`android-liquid/` 阶段 3.3：现代流动「A」键翼矢量图标、全站旧弹窗统一与收件箱 0 角标默认分组相册（Commit `a73f779` / `v4.29.0-liquid`）

- **背景与真机反馈**：用户对比桌面现代旗舰图标文件夹（Gemini / DeepSeek / ChatGPT / Antigravity / Kimi）提出 3 项进一步收口：① 重设计 Airkey Liquid 桌面图标以融入现代纯白底极简视觉阵营；② 收件箱照片墙索性彻底取消病例号角标，改用「按分组」查看；③ 发现「收件箱空间管理」等遗留原生灰蓝底 `AlertDialog` 尚未与新磨砂白玉体系对齐。
- **阶段 3.3 核心改动（全部隔离在 `android-liquid/` 内，原版 `android/` 零改动）**：
  1. **纯白底流动渐变「A」键翼自适应矢量图标（[android-liquid/app/src/lite/res/drawable/](../android-liquid/app/src/lite/res/drawable/) + [android-liquid/app/build.gradle](../android-liquid/app/build.gradle)）**：经 3 套生图概念预览（流动渐变「A」键翼 / 半透悬浮双键光弧 / Kimi 极夜黑「A」）选定方案 1 后，1:1 手工精调为 5 路径无损 Android VectorDrawable（纯白 `#FFFFFF` 底 + 晴空蓝 `#0A84FF` → 柔靛 `#5B5CE2` → 薄荷青 `#14CFAF` 折叠丝带「A」+ 底部悬浮空格胶囊 + 顶部无线信号点 + Android 13+ 单色主题图层），利用 `lite` buildType 资源优先级覆写主工程图标，零冲突且不污染原版 `android/`。
  2. **全站遗留 `AlertDialog` 统一收口与静态门禁（[InboxTabScreen.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/expressive/InboxTabScreen.kt) + [ExpressiveSharedParts.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/expressive/ExpressiveSharedParts.kt) + [BlockWorkspaceScreen.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/expressive/BlockWorkspaceScreen.kt) + [prepush_liquid.sh](../android-liquid/prepush_liquid.sh)）**：
     - 将「收件箱空间管理」（`InboxCleanupDialog`）与「修改分组名称」（`RenameBatchDialog`）由原生灰蓝 `AlertDialog` 升级为统一同心磨砂玻璃 `OrionModalSheet`；
     - 将全站通用确认框 `OrionConfirmDialog` 升级为纯白浮层（`surfaceBright`，`tonalElevation = 0.dp`，`26dp` 圆角），替换工作台原始清空采集 `AlertDialog`，并在 `prepush_liquid.sh` 补齐禁止在 `ui/expressive/` 中新增原始 `AlertDialog` 的静态红线。
  3. **收件箱 0 角标纯净照片墙 + 默认按分组视图（[InboxTabScreen.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/expressive/InboxTabScreen.kt)）**：彻底移除 `InboxPhotoGridTile` 上全部角标（按日期/按分组双视图均为 0 遮挡照片墙），并在检测到已有病例分组且用户未手动切视图时默认呈现「按分组」视图；页面底色按用户偏好保持当前 `#FAFBFC`。
- **验证状态（云端 CI 一次全绿，APK 图标资源解包实证通过，待真机安装验收）**：
  - 本地门禁：`xml.etree.ElementTree` 3 份图标 XML 校验 + `bash android-liquid/prepush_liquid.sh` **6/6 全绿**；
  - 云端 CI（Commit `a73f779`，Actions Run `53260282121`）：仅触发 `Build Airkey Liquid Android APK` 并**一次全绿**（`build-liquid-apk` **3m21s** + `lint-liquid` **4m20s**，**128 项** JVM 单测与 Android Lint `0 errors` 通过），产出 `Airkey-Liquid-v4.29.0-liquid.apk`（**5,039,907 B**，SHA-256 `5e66c6c7a4b766de2d311b6a09a3c6d2c6af994954d0f898927ee0263e758db6`，已拉回 `dist/airkey-liquid-apk/` 完成 `shasum -a 256 -c`、`aapt2 dump xmltree` 实证内含新版 `#FFFFFF` 背景与 5 路径渐变「A」键翼前景矢量、以及 `apksigner` 证书指纹 `0A:E9:A0:B0:...` 一致性校验）。

---

## 2027-01-02｜`android-liquid/` 阶段 3.2：6 套 Apple/Tailwind/Linear 明亮主色、48dp 轻盈主按钮、外观页去噪与收件箱照片墙极简角标（Commit `0f619a2` / `v4.29.0-liquid`）

- **背景与真机反馈**：阶段 3.1 真机验收中用户指出 5 处关键视觉与认知噪音：① 外观页中的 `API 37 · 模糊✓ · AGSL✓ · 1 FBO` 调试条含义不明；② 「极光渐变 / 浅底病历 / 暗黑高对比」试色底图切换条容易被误认为 App 全局样式开关且离页重置；③ 收件箱照片墙每张缩略图叠两枚黑块（左上病例号 + 右下分钟），12 张图冒出 24 枚黑标遮挡画面；④ 底部 56dp 深色实心长条主按钮在柔白轻雾页面上视觉过重；⑤ 原版 M3 Tone-40 精选调色板 6 套主色在浅色模式下整体偏暗老重（且带 2.5dp 粗黑波浪边）。
- **阶段 3.2 核心改动（全部隔离在 `android-liquid/` 内，原版 `android/` 零改动）**：
  1. **6 套现代明亮浅色主色与圆点色板选择器（[LiquidTheme.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/theme/LiquidTheme.kt) + [SettingsTabScreen.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/expressive/SettingsTabScreen.kt)）**：新增 `modernLiquidPaletteVisual(paletteId)`，在不改动原版 `android/` 色板文件的前提下，将浅色模式 6 套主色重标定为现代通透色阶（海洋青 `#0A84FF`、星辰靛 `#5E6AD2`、薄荷青 `#0D9488`、森林绿 `#22A06B`、晨玫瑰 `#E5486D`、暖日落 `#F06A28`）；将精选色板展示由粗黑边波浪饼干升级为圆润渐变压纹圆点 + 2dp 同色外环。
  2. **外观设置去开发术语与误导项（[SettingsTabScreen.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/expressive/SettingsTabScreen.kt)）**：彻底移除 `API/AGSL/FBO` 开发者诊断条与 3 选 1 预览底图切换条，保留紧跟当前真实明暗主题的紧凑实时试看玻璃条 + 「清透 ↔ 浓雾」滑块，并将「极速性能模式（零离屏捕获）」「0 重组」「零额外着色器开销」等黑话全面改写为大白话。
  3. **主操作按钮轻量化至 48dp（[ExpressiveComponents.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/expressive/ExpressiveComponents.kt)）**：将 `OrionActionButton` 与并排的 `OrionAiSplitActionButton` 统一由 56dp 瘦身至现代标准的 `48dp` 胶囊高度（并同步对齐 `24dp` 外圆角与 `18dp` 图标），配合提亮主色彻底消除大色块压迫感。
  4. **收件箱照片墙极简去重角标（[InboxTabScreen.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/expressive/InboxTabScreen.kt)）**：移除所有缩略图右下角的 `HH:mm` 黑底时间角标；「按分组」视图缩略图实现 0 遮挡；「按日期」视图改为仅在连续同一病例的第 1 张图左上角显示 1 枚轻盈圆胶囊微标（后续同组图不再重复叠标）。
- **验证状态（云端 CI 一次全绿，待真机目视验收）**：
  - 本地门禁：`bash android-liquid/prepush_liquid.sh` **6/6 全绿**；
  - 云端 CI（Commit `0f619a2`，Actions Run `53258068321`）：仅触发 `Build Airkey Liquid Android APK` 并**一次全绿**（`lint-liquid` **3m1s** + `build-liquid-apk` **3m11s**，**128 项** JVM 单测与 Android Lint `0 errors` 通过），产出 `Airkey-Liquid-v4.29.0-liquid.apk`（**5,053,979 B**，SHA-256 `ec7f5981aa61a9294b384d80136a842029a3b13071d400fd3f8cccd10c2947e1`，已拉回 `dist/airkey-liquid-apk/` 完成 `shasum -a 256 -c`、`aapt2` 与 `apksigner` 证书指纹 `0A:E9:A0:B0:...` 一致性校验）。

---

## 2027-01-02｜`android-liquid/` 阶段 3.1：GitHub Primer 柔白大底 + 轻雾卡浅色体系、柔和发送圆钮与收件箱分包横条原地自动滑出（Commit `4c2cd12` / `v4.29.0-liquid`）

- **背景与真机反馈**：阶段 3 实机测试后用户反馈两点关键体验：① 在收件箱点击右上角「分包采集」后，顶部 `0102-病例01` 控制条被挤出视口上方，必须手动下拉列表才能看见；② 临床工作台浅色下“纯白卡片 `#FFFFFF` 贴在冷灰 `#EFEFF4` 背景上”仍有贴片违和感，叠加右侧连排高饱和蓝紫实心发送圆球导致画面对比偏硬。
- **阶段 3.1 核心改动（全部隔离在 `android-liquid/` 内，原版 `android/` 零改动）**：
  1. **修复收件箱「分包采集」横条隐藏 Bug（[InboxTabScreen.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/expressive/InboxTabScreen.kt)）**：将 `ActiveBatchCollectionBar` 与 `CompactInboxStatusStrip` 合并进第 0 项固定稳定槽位 `key = "inbox_top_banners"` 并以 `AnimatedVisibility(expandVertically + fadeIn)` 原地展开，同时在 `LaunchedEffect(activeBatch?.batchId)` 与顶栏/菜单点击「分包采集」回调中自动调用 `gridState.animateScrollToItem(0)`，彻底根治 Compose `LazyVerticalGrid` 锚点将新增首项顶到视口外的问题。
  2. **GitHub Primer / Notion / Linear 反向柔白浅色体系（[LiquidTheme.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/theme/LiquidTheme.kt) + [LiquidGlassSurface.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/foundation/LiquidGlassSurface.kt) + [LiquidGlassCapsuleDock.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/components/LiquidGlassCapsuleDock.kt) + [LiquidPopupMenu.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/components/LiquidPopupMenu.kt) + [LiquidSegmentedTrack.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/components/LiquidSegmentedTrack.kt) + [GlassSettingGroup.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/components/GlassSettingGroup.kt) + [FloatingStatusMiniCapsule.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/components/FloatingStatusMiniCapsule.kt)）**：
     - 浅色大底升级为洁净柔白 `#FAFBFC`、石墨炭墨主文字 `#1F2328`、蓝灰次文字 `#59636E`，正文卡片改为极淡轻雾 `#F2F4F8`（配 `0.75dp` 轻发丝边），空块退为 `#F7F8FB` 近乎隐入背景；
     - 纯白 `#FFFFFF`（`surfaceBright`）专用于顶/底栏液态玻璃胶囊、大圆角悬浮菜单、分段滑动拇指与玻璃抽屉外壳，使悬浮液态玻璃成为浅色全屏唯一的纯白发光浮层；
     - 轻度沉稳降噪主色与柔和容器色阶，并统一 `FloatingStatusMiniCapsule` 分包提示副标题为中性低噪文字色，同步更新设置页玻璃实验室浅色底图至 `#FAFBFC`。
  3. **柔和工作台右侧连排发送钮（[BlockWorkspaceScreen.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/expressive/BlockWorkspaceScreen.kt) + [PatientsTabScreen.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/expressive/PatientsTabScreen.kt) + [ExpressiveComponents.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/expressive/ExpressiveComponents.kt) + [KeyboardTabScreen.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/expressive/KeyboardTabScreen.kt)）**：将病历分块与病程组头右侧的发送圆钮由高饱和实心圆球改为柔和浅底主色图标钮（`primary@12%` + `0.75dp` 细边 + `primary` 图标），仅保留底部整段发送按钮为实心主色；补齐患者卡、栏目胶囊与输入卡轻发丝边框，并将当前患者床号徽章同步柔化为主色浅容器。
- **验证状态（云端 CI 一次全绿，待真机实测视觉与收件箱分包手感）**：
  - 本地门禁：`bash android-liquid/prepush_liquid.sh` **6/6 全绿**；
  - 云端 CI（Commit `4c2cd12`，Actions Run `53253186677`）：仅触发 `Build Airkey Liquid Android APK` 并**一次全绿**（`build-liquid-apk` **2m29s** + `lint-liquid` **3m12s**，**128 项** JVM 单测与 Android Lint `0 errors` 通过），产出 `Airkey-Liquid-v4.29.0-liquid.apk`（**5,053,979 B**，SHA-256 `dcd5effb49d6811cd2ac65041107b1362ad9f498a5f69bee055255e41901952d`，已拉回 `dist/airkey-liquid-apk/` 完成 `shasum -a 256 -c`、`aapt2` 与 `apksigner` 证书指纹 `0A:E9:A0:B0:...` 一致性校验）。

---

## 2027-01-02｜`android-liquid/` 阶段 3 视觉体系统一与核心工作台重构：雾面浅灰底、乳白玉玻璃弹窗、全端大圆角悬浮菜单与临床进度卡（Commit `1f041ba` / `v4.29.0-liquid`）

- **背景与真机截图诊断**：结合阶段 1+2 真机 6 张实拍截图，精准定位 5 类影响整体观感的根因：① 浅色底面 `#FAFAFA` 与纯白卡片 `#FFFFFF` 仅差 2% 明度，叠加浅色顶部淡紫 `AmbientThemeGlow` 产生“纯白贴白底 + 发灰发紫脏感”；② `GlassModalSheet` 浅色背景先叠 48% 黑色遮罩再折射导致玻璃壳体发灰泥、且与内部不透明死白卡片及半透灰卡形成 4 种材质打架；③ `GlassModalSheet` 关闭系统窗口边距后未加 `statusBarsPadding()` 与高度上限，致使 `DevlogDigestSheet`（开发摘要）直接顶入顶部状态栏撞上时间与电量；④ 临床分块工作台栏目条呈直角白横条、患者卡片与分块采用 `4dp` 近似直角分段 + 硬紫方框，且全应用 11 处 `⋮` 菜单与 11 处分段选择条沿用原生 Material3 `4dp` 方角/黑灰硬描边样式；⑤ 工作台 `首次病程 >` 浅绿描边与 `无阳性·免改 HIS` 刺眼青绿文字与主题色系割裂。
- **阶段 3 核心重构（全部隔离在 `android-liquid/` 内，原版 `android/` 零改动）**：
  1. **浅色层级体系与玻璃壳体重塑（[LiquidTheme.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/theme/LiquidTheme.kt) + [HazeAndScrim.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/foundation/HazeAndScrim.kt) + [GlassModalSheet.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/components/GlassModalSheet.kt) + [LiquidGlassCapsuleDock.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/components/LiquidGlassCapsuleDock.kt) + [LiquidGlassSurface.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/foundation/LiquidGlassSurface.kt) + [GlassSettingGroup.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/components/GlassSettingGroup.kt)）**：
     - 浅色底面切换为 iOS 分组雾面浅灰 `#EFEFF4` + 纯白 `#FFFFFF` 无描边悬浮卡片（7% 清晰层级），浅色模式下禁用顶部偏紫光晕（深色/暮灰/OLED 模式保留低噪氛围光晕）；
     - 彻底修复 `DevlogDigestSheet` 等长弹窗顶撞状态栏：在 `GlassSheetSurface` 强制叠加 `statusBarsPadding().padding(top = 12.dp)` 与 `86%` 屏幕高度上限；
     - 浅色玻璃弹窗改为轻薄 5% 底层降亮 + 乳白玉磨砂遮罩（`0.84–0.90`）与 `0.75dp` 亮白高光边，并在 `SheetTheme(glassActive)` 内统一协调抽屉内部 `surfaceContainer*` 瓷面/曜石色阶与 `OrionSelectableCard`，免改原版 `android/` 共享弹窗即消除全应用 12+ 个弹窗材质割裂；
     - 同步优化浅色底栏与顶栏液态胶囊的柔影、亮边与选中滑块淡主色高光，提升浅色背景下的浮层辨识度。
  2. **全端统一现代交互原语（新增 [LiquidPopupMenu.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/components/LiquidPopupMenu.kt) + [LiquidSegmentedTrack.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/components/LiquidSegmentedTrack.kt)）**：
     - 复用 Material3 `1.5.0` 原生锚点弹出能力打造 `20dp` 大圆角、柔光细边、带圆角图标徽章与危险操作分割线的 `LiquidPopupMenu`，一次性替换全应用 **11 处**原生 `4dp` 直角 `DropdownMenu`；
     - 新增无黑灰硬描边、带弹簧同心纯白浮起滑块的 `LiquidSegmentedTrack`，一次性替换全应用 **11 处**原生 `SingleChoiceSegmentedButtonRow`；
     - 在 [prepush_liquid.sh](../android-liquid/prepush_liquid.sh) 新增静态红线门禁，防止后续在 `ui/expressive/` 中回退使用原始 `DropdownMenu` 或 `SingleChoiceSegmentedButtonRow`。
  3. **临床工作台与患者列表结构升级（[BlockWorkspaceScreen.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/expressive/BlockWorkspaceScreen.kt) + [PatientsTabScreen.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/expressive/PatientsTabScreen.kt) + [ExpressiveComponents.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/expressive/ExpressiveComponents.kt)）**：
     - `ClinicalStageTabRow` 升级为无直角、无底横线的漂浮圆角胶囊栏（选中态主色胶囊 + 未选中纯白胶囊）；
     - 临床工作台顶部整合为 22dp 患者焦点卡（床号徽章 + 快速切患 + 当前阶段录入进度条与字数统计 + 圆形操作钮），非空病历块全面升级为独立 `20dp` 纯白大圆角卡片（`8dp` 呼吸间距 + 圆形序号徽章），空块/`免改 HIS` 视觉退居次级 `16dp` 柔灰卡并统一为中性低噪胶囊，同时去除 `首次病程 >` 与 `今日日常` 的刺眼青绿混色；
     - 患者列表全面改用独立 `20dp` 纯白圆角卡片（`10dp` 间距，消灭 `4dp` 方角与硬紫矩形边框），当前患者以左侧 3.5dp 主色竖条 + 主色床号徽章凸显，并新增内联入院完成度微型进度条；同步统一 `InboxTabScreen`、`BlockEditorScreen`、`SettingsTabScreen`（含玻璃实验室浅色底图对齐 `#EFEFF4`）、`AiSettingsScreen`、`RuntimeLogScreen` 与 `ClinicalTemplateSheets`。
- **验证状态（云端 CI 一次全绿，待真机实测视觉与手感）**：
  - 本地门禁：`bash android-liquid/prepush_liquid.sh` **6/6 全绿**（33 个 Kotlin 文件含新增统一菜单/分段门禁）；
  - 云端 CI（Commit `1f041ba`，Actions Run `53250398820`）：仅触发 `Build Airkey Liquid Android APK` 并**一次全绿**（`build-liquid-apk` **3m20s** + `lint-liquid` **3m18s**，**128 项** JVM 单测与 Android Lint `0 errors` 通过），产出 `Airkey-Liquid-v4.29.0-liquid.apk`（**5,037,595 B**，SHA-256 `cf236dade56f976ae407bd6901b2d71708fd13d8a778b622893a6d866ea48c07`，已拉回 `dist/airkey-liquid-apk/` 完成 `shasum -a 256 -c`、`aapt2` 与 `apksigner` 证书指纹 `0A:E9:A0:B0:...` 一致性校验）。

---

## 2027-01-02｜`android-liquid/` 阶段 2 功能驱动 UI/交互重构：Bento 硬件遥测看板、弹性挤压动作条、交互式玻璃实验室与宽屏侧边栏（Commits `4434fc4`..`6b624ec` / `v4.29.0-liquid`）

- **背景与目标**：在阶段 1 完成高性能渲染底座（3 FBO → 1 FBO）后，只读查阅 Airkey 底层能力（`BoardLinkSnapshot`、`TypingEngine`、`OutputSessionController`、`PcClipboardStore`）并参考 `SimpMusic-UI`（`GlassExpressive UI Kit`），严格从真实高频临床与硬件桥接功能出发，仅在 `android-liquid/` 内完成页面 UI、微交互与信息流精简（原版 `android/` 与固件/PC 脚本零改动）。
- **阶段 2 核心重构（全部隔离在 `android-liquid/` 内）**：
  1. **2×2 细线 Bento 硬件遥测看板（[BentoHardwareTiles.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/components/BentoHardwareTiles.kt)）**：接入 [LiteConnectionActivity.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/LiteConnectionActivity.kt) 与「设置 → 连接与硬件诊断」，将原先挤在单行副标题里的硬件状态拆为 4 枚 1px 细线低噪单层卡片（无线链路 + 实时波形条、电脑 USB 挂载/宿主机 OS 及未插 USB 琥珀预警、双向通道 + 0.2s 瞬发 / V2 384KB 状态、打字速度弧形表盘或运行诊断异常计数），点按对应卡片直达连接/诊断/向导/日志。
  2. **M3 Expressive 弹簧挤压动作条（[ElasticActionControls.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/components/ElasticActionControls.kt)）**：接入发送中进度卡 `ActiveSendingProgressCard`（`暂停/继续` + `急停`）与连接页主操作栏（`断开/重连上次` + `扫描设备`），按下时主按钮物理膨胀并压回邻近按钮与圆角形变，性能模式下自动静帧零开销。
  3. **极简输入页效率升级（[KeyboardTabScreen.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/expressive/KeyboardTabScreen.kt) + [DeliveryEstimator.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/foundation/DeliveryEstimator.kt)）**：输入卡头部新增实时发送通道与预计耗时徽章（`瞬发 ~0.2s` / `GBK ~Xs` / `钩子 ~Xs`，点击直达模式与调速抽屉），主发送按钮随瞬发在线态动态切换为「瞬发到电脑」；将最高频的 3 枚微键（`回车` / `退格` / `撤销`）提至输入卡底部单行直达，免去先展开折叠区的二次点击，`Tab`/`全选`/自定义常用语保留一键展开。
  4. **设置页减噪 + 交互式液态玻璃实验室（[SettingsTabScreen.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/expressive/SettingsTabScreen.kt)）**：取消设置首页常驻占屏搜索栏，改为顶栏右上角液态玻璃放大镜按需展开；外观二级页升级为「交互式液态玻璃实验室」，支持切换 3 套实景底图（`极光渐变` / `浅底病历` / `暗黑高对比`）、左右拖拽真实光学折射透镜实测可读性，并附带本机 API / RenderEffect / AGSL / 实时 FBO 计数自检条。
  5. **收件箱头部瘦身 + 宽屏/折叠屏侧边栏自适应**：[InboxTabScreen.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/expressive/InboxTabScreen.kt) 将筛选分段栏、视图切换、批量导出与 1-tap `3列/4列` 密度切换收紧为更紧凑头部，释放首屏图片网格空间；[LiteKeyboardActivity.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/LiteKeyboardActivity.kt) 通过 `BoxWithConstraints` 在宽度 `≥ 680dp` 时自动切换左侧 M3 `NavigationRail`（保留未读红点与底部悬浮迷你状态胶囊），窄屏手机仍保持常驻液态滑动胶囊与像素宠物。
  6. **回归与排障**：首次推送 `4434fc4`（Run `53238904915`）因宽屏 `Row → Box` 内未限定顶层 `AnimatedVisibility` 触发 `RowScope` 重载冲突，于 `6b624ec` 显式限定 `androidx.compose.animation.AnimatedVisibility` 后一次全绿；新增 [DeliveryEstimatorTest.kt](../android-liquid/app/src/test/java/com/hidble/phonekeyboard/ui/liquid/DeliveryEstimatorTest.kt) 扩充至 **128 项** JVM 单测，并将阶段 2 核心导出契约纳入 [prepush_liquid.sh](../android-liquid/prepush_liquid.sh)。
- **验证状态（云端 CI 全绿，待真机实测体验）**：
  - 本地门禁：`bash android-liquid/prepush_liquid.sh` **6/6 全绿**；
  - 云端 CI（Commit `6b624ec`，Actions Run `53239143343`）：仅触发 `Build Airkey Liquid Android APK` 并**全绿**（`build-liquid-apk` **3m19s** + `lint-liquid` **4m7s**，**128 项** JVM 单测与 Android Lint `0 errors` 通过），产出 `Airkey-Liquid-v4.29.0-liquid.apk`（**5,053,979 B**，SHA-256 `785e08bb347748ee8eecd31329d8201d6a52bba5d1864690a40560f01da6b648`，已拉回 `dist/airkey-liquid-apk/` 完成 `shasum -a 256 -c`、`aapt2` 与 `apksigner` 证书指纹 `0A:E9:A0:B0:...` 一致性校验）。

---

## 2027-01-02｜`android-liquid/` 阶段 1 深度重构：对标 GlassExpressive 6 条性能红线 + 跨 Tab 悬浮迷你状态胶囊（Commit `d29f3d9` / `v4.29.0-liquid`）

- **背景与根因**：对照最新 `SimpMusic-UI`（`GlassExpressive UI Kit`）与真机首次卡顿反馈排查发现，初版 `android-liquid/` 存在四处关键性能瓶颈：① 主壳层 `appBackdrop` 与各 Tab/二级页内的 `hazeSource` + `screenBackdrop` 叠加形成**三重全屏离屏 FBO 捕获**；② 底部悬浮胶囊选中滑块静止态持续运行第二层 `drawBackdrop` 并在首次点击冷编译色散着色器；③ `GlassLuminance` 未避让列表快速甩滑，且 `GlassModalSheet` 逐帧读取 `sheetState.requireOffset()` 触发全树重排重组（叠加首次主线程读取 `devlog_digests.json`）；④ 缺少低端机/老系统自动性能模式与跨 Tab 悬浮任务状态条。
- **阶段 1 核心改造（仅修改 `android-liquid/`，原版 `android/` 零改动）**：
  1. **单次离屏捕获共享顶栏架构（3 FBO → 1 FBO，关闭/性能模式 0 FBO）**：在 [GlassChrome.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/components/GlassChrome.kt) 新增 `SharedTopBarHost` / `RegisterSharedTopBar` / `SharedBackdropTopBarOverlay` / `SharedBackdropTopBarContainer`（复用根 `appBackdrop` 的 `drawPlainBackdrop` 并分离背景渐隐层避免前景双重重组），在 [LiteKeyboardActivity.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/LiteKeyboardActivity.kt) 与 [LiteConnectionActivity.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/LiteConnectionActivity.kt) 彻底移除全部 9 个主 Tab/二级页内的 `.hazeSource()` 与 `.airkeyLayerBackdrop(screenBackdrop)` 重复捕获，并在 [prepush_liquid.sh](../android-liquid/prepush_liquid.sh) 新增静态门禁禁止再叠双 FBO。
  2. **底栏静止着色器合并 + 共享滚动避让亮度采样**：升级 [LiquidGlassCapsuleDock.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/components/LiquidGlassCapsuleDock.kt) 在静止与轻点切 Tab 时退化为零 Shader 轻量化高光胶囊 + 0.75dp 渐变描边（稳态 GPU 省 50% 并消除首次点按色散冷编译卡顿），仅横向拖拽时动态切入完整折射透镜与色散；[GlassLuminance.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/foundation/GlassLuminance.kt) 增加 900ms 启动宽限与 `LocalScrollInProgress` 滚动避让，各滚动列表统一绑定 `BindScrollInProgress(...)`。
  3. **无重排同心圆角弹窗 + 开发日志异步预热 + 性能模式**：重构 [GlassModalSheet.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/components/GlassModalSheet.kt) 移除逐帧 `requireOffset()` 布局重排并收敛 `blurScale` 至 `2.2f`；启动后在 `Dispatchers.IO` 静默预热 `AirkeyDevlogDigests.entries`；新增 [LiquidGlassConfig.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/foundation/LiquidGlassConfig.kt)（`LiquidRenderingPolicy.Normal/Performance`、`isRenderEffectBlurSupported()`、`isOpticalGlassSupported()`），在「设置 → 外观、液态玻璃与主题」开放「极速性能模式（零离屏捕获）」与「拖拽透镜棱镜色散」开关（低内存 / Android 11- 自动默认开启性能模式）。
  4. **跨 Tab 全局悬浮液态迷你状态胶囊**：新增 [FloatingStatusMiniCapsule.kt](../android-liquid/app/src/main/java/com/hidble/phonekeyboard/ui/liquid/components/FloatingStatusMiniCapsule.kt) 位于 `appBackdrop` 外部与底栏共享同一份亮度采样，在离开输入页或收件箱时持续显示正在向电脑输出的波浪进度/暂停/急停、电脑大图接收进度或分包采集进度（出现时像素宠物自动避让防遮挡）；同步将主 Tab 切换动画提速至 `120ms/90ms`；新增 [LiquidRenderingPolicyTest.kt](../android-liquid/app/src/test/java/com/hidble/phonekeyboard/ui/liquid/LiquidRenderingPolicyTest.kt) 覆盖性能策略与迷你胶囊优先级规则。
- **验证状态（云端 CI 一次全绿，待真机实测体验对比）**：
  - 本地门禁：`bash android-liquid/prepush_liquid.sh` **6/6 全绿**（含新增的防双 FBO 静态规则）；
  - 云端 CI（Commit `d29f3d9`，Actions Run `53237460978`）：仅触发 `Build Airkey Liquid Android APK` 并**一次全绿**（`build-liquid-apk` **3m17s** + `lint-liquid` **3m52s**，全部 **126 项** JVM 单测与 Android Lint `0 errors` 通过），产出 `Airkey-Liquid-v4.29.0-liquid.apk`（**5,004,827 B**，较上一版再瘦身 72 KB，SHA-256 `b6b936cea1c439c62e3734b7a9b01aefd556ae745508e61046c84221d39a044f`，已拉回 `dist/airkey-liquid-apk/` 完成 `shasum -a 256 -c`、`aapt2` 与 `apksigner` 证书指纹 `0A:E9:A0:B0:...` 校验）。

---

## 2027-01-02｜主干并入平行液态玻璃前端工程 `android-liquid/` 并统一包名 `com.airkey.app` / 应用名 `Airkey`（Commits `008a365`..`a34d5da` / `v4.29.0-liquid`）

- **背景与目标**：在不污染原版 `android/` 前端的前提下，将基于 **Liquid Glass + Haze 2.2 + Backdrop 2.0.2** 重构的新版安卓前端以独立子工程 `android-liquid/` 并入 `main`，统一包名 `com.airkey.app`、应用名 `Airkey` 与同源正式签名，实现双前端独立开发、同版本号免卸载互相覆盖（病例/收件箱/模板/AI 配置 100% 互通）且随时可整目录删除回退。
- **核心架构与整合改动（保持 `v4.29.0` / `versionCode 40090` 基准不变）**：
  1. **独立前端子工程与同包名统一（[android-liquid/](../android-liquid/)，Commit `a34d5da`）**：采用 Gradle `9.6.0` / AGP `9.5.3` / Kotlin `2.5.0` / `compileSdk 37.2` / Compose BOM `2026.11.01` / Material3 `1.5.0`，统一包名 `com.airkey.app` 并直接复用 `android/app/src/{main,lite}/res` 中的应用名 `Airkey` 与系统分享标签 `回填到 Airkey 病历`（设置页副标题同步统一为 `Airkey · ESP32-S3-Zero 双向键鼠桥接`，液态玻璃偏好仍独立保存在 `airkey_liquid_ui_prefs`）；通过 AGP 9 Variant API（`SyncSharedBackendTask` + `addGeneratedSourceDirectory`）自动同步 `android/app/src/main/java` 中的共享后端、资源、离线脚本与 124 项 JVM 单测，前端页面同路径自动覆写。
  2. **双前端零冲突协作配置（Commits `ff49bce` + `a34d5da`）**：
     - [build-android-liquid.yml](../.github/workflows/build-android-liquid.yml)：监听 `main` / `feat/**` / `fix/**` 下的 `android-liquid/**` 变动，拆分为并行 `build-liquid-apk` + `lint-liquid` 双 Job 并启用分支 Gradle 缓存，修改 `android/` 时不触发液态版构建，反之亦然；
     - [prepush_liquid.sh](../android-liquid/prepush_liquid.sh)：0.3 秒零下载、零 Java 守护进程的 6 项静态推送前门禁（工程骨架与 Git 卫生、AGP 9/SDK/版本/同包名与 `lite/res` 对齐、后端/Manifest/资源核验、Kotlin 语法与 Liquid Glass 防崩溃静态规则、工作流 YAML/Bash 校验、隐私扫描），支持在 `main` 上直接运行；
     - [bump_version.py](../scripts/bump_version.py)：新增 `sync_liquid_gradle()`，执行 `patch|minor|major` 或 `--check` 时自动联动同步 `android-liquid/app/build.gradle`（自动保留 `-liquid` 后缀）；若未来删除 `android-liquid/` 目录则静默跳过，保障一键回退。
- **本地预检与云端 CI 验证（全部一次全绿）**：
  - **本机预检**：`bash android-liquid/prepush_liquid.sh`（6/6 全过）与 `bash scripts/prepush_check.sh`（5/5 全过，含 `--macos-native`、固件 C99 ASan/UBSan 与原版 Gradle 8.13 单测），结束后自动停止 Gradle 守护进程；
  - **云端 CI（最新同包名 Commit `a34d5da` + 四路整合 Commit `ff49bce`）**：
    - `Build Airkey Liquid Android APK`（Commit `a34d5da`，Run `53234962770`）：**一次全绿**（命中 `main` 缓存：`lint-liquid` **3m5s** + `build-liquid-apk` **3m15s**，且仅单条工作流触发），产出 `Airkey-Liquid-v4.29.0-liquid.apk`（5,077,028 B，SHA-256 `a06ac6f16a8f49e20eac8726f881c74537f784deba13614cc4680cbfb4c3dbce`，已拉回 `dist/airkey-liquid-apk/` 完成 `shasum -a 256 -c`、`aapt2` 核验 `com.airkey.app` / `Airkey` 与 `apksigner` 证书指纹 `0A:E9:A0:B0:...` 一致性校验）；
    - 四路联动回归（Commit `ff49bce`）：`Build Airkey Android APK`（Run `53232989748`，`57s`/`59s`）、`Build ESP32-S3-Zero Firmware`（Run `53232989772`）、`Verify PC Scripts`（Run `53232989803`）与 `Build Airkey Liquid Android APK`（Run `53232989809`）全部一次全绿。

---

## 2026-12-30｜macOS 截屏自动入队 24 张 FIFO 排队对齐 Windows + 官方 Gradle 8.13 Wrapper & 本机推前预检根治云端红灯（Commit `f928813` / `v4.29.0`）

- **背景与根因排查**：
  - **macOS 体验补齐**：`v4.28.0` 落地 Windows 24 张 FIFO 连续截图自动排队后，[Airkey_Clipboard_Mac.command](../tools/macos/Airkey_Clipboard_Mac.command)（533 行）仍停留在单线程同步手按 `Control+Option+C` 发图，缺少类似 Windows `Win+Shift+S` 的自动截屏监听与连拍队列；
  - **云端 CI 频发红灯根因诊断**：回查近 8 次失败记录（`v4.19.0`–`v4.27.0`）发现 **100% 全部发生在 `Build Airkey Android APK` 首次推送**（缺 `import`、枚举名写错、缺 `@OptIn`、单测构造参数失配、`edit_file` 误匹配两处）。进一步核查本机环境发现 macOS **早已安装 `/opt/homebrew/opt/openjdk@17` 与 `/opt/homebrew/share/android-commandlinetools`（且内置 `platforms/android-35` 与 `build-tools/35.0.0`）**，之所以此前未能本地编译拦截，仅因 `android/` 缺少锁定 `8.13` 的官方 Gradle Wrapper（本机 Homebrew 全局 `gradle` 为 `9.7.0`，与 AGP `8.13.2` 冲突）且缺少统一推前预检脚本。
- **核心实现变更（递增至 `v4.29.0` / `versionCode 40090`，双板已刷 `v4.27.0` 无需重刷）**：
  1. **macOS 剪贴板助手自动截屏入队 + 24 张 FIFO 排队（`tools/macos/Airkey_Clipboard_Mac.command` 533 → 609 行，+76 行；`Deploy_Airkey_Mac.command` 79 → 88 行 / 15,830 ASCII 字符，离线 9 档部署仅增 ~1 秒）**：
     - 复用现有 ObjC `_PB` 缓存并抽取统一 `_pbr()` 封装 `objc_autoreleasePoolPush/Pop`（防止 24/7 常驻轮询产生 ObjC autorelease 内存增长），新增零权限 `pb_cc()`（`NSPasteboard.changeCount()`）、`pb_types()` 与 `is_pure_snip()`（仅放行纯图片 UTI，严格屏蔽纯文本/Finder 文件/Word 与浏览器 `HTML/RTF/URL`）及全图硬件 CRC32 `img_sig()`（15 秒去重，单测捕获分片抽样漏检隐患后升级为全字节 CRC32）；
     - 解决 macOS 并发核心约束（Carbon `HK.poll()` 须留主线程、`IOHIDDeviceScheduleWithRunLoop` 回调须与 `Hid.open()` 同属同一 `CFRunLoop` 线程）：主线程以 ~40ms 节奏非阻塞运行 `HK.poll()`、`NSPasteboard.changeCount()` 90ms 防抖抓图与终端命令（新增 `[a]` 随时切换 `Auto Img ON/OFF`，默认 `ON`），毫秒级把截图/文本压入 24 张 FIFO 队列 `SQ`；独立后台 `hid_loop` 线程独占 `Hid` 及其 `CFRunLoop`，按序执行 `sips` 轻高清压图与 3 车道 Raw HID 传输并维持手机→Mac `0xCC` 粘贴与 4s 心跳（队列有积压时 `h.poll(0.0)` 零停等连发；有余量显示 `(Q:N)`、自动连截仅队空弹通知、断连/`NoPhone`/`OldApp` 自动清队并清指纹）；移除已无调用的冗余 `send_clip()`；
     - 扩充 [test_pc_scripts.py](../scripts/test_pc_scripts.py)：覆盖 `is_pure_snip`、`img_sig`、`SQ` 24 张上限/并发计数/清空及 `--macos-native` 下的真机 `pb_cc()`、`pb_types()` 与子线程 `CFRunLoop` 烟测。
  2. **官方 Gradle 8.13 Wrapper、本地推前一键门禁与云端工作流加固**：
     - 在 `android/` 生成并提交官方 Gradle `8.13` Wrapper（`gradlew`、`gradlew.bat`、`gradle/wrapper/gradle-wrapper.{properties,jar}`），锁定 `gradle-8.13-bin.zip` 彻底隔离系统全局 `gradle 9.x`；
     - 新增 [scripts/prepush_check.sh](../scripts/prepush_check.sh)（支持默认极速全检与 `--lint`）：自动探测本机 JDK 17（`/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home`）与 Android SDK 35（`/opt/homebrew/share/android-commandlinetools`），依次执行 4 项版本/资产 `--check`、PC 脚本（macOS 自动加 `--macos-native`）与 WebHID 校验、固件 C99 ASan/UBSan 主机单测、本地 `./gradlew testLiteUnitTest`（+ `--lint` 时的 `lintLite`）及隐私防泄漏扫描；
     - 云端 [build-android.yml](../.github/workflows/build-android.yml) 统一切换为仓库内 `./gradlew` 与本地 100% 同源，[build-firmware.yml](../.github/workflows/build-firmware.yml) 与 [verify-tools.yml](../.github/workflows/verify-tools.yml) 补齐 `timeout-minutes` 护栏并将 `scripts/prepush_check.sh` 纳入 `bash -n` 与 `shellcheck` 门禁。
- **本机预检与云端 CI 验证（本机与云端三路全部一次全绿，待 Mac/手机实机抽检）**：
  - **本机预检**：`bash scripts/prepush_check.sh --lint` 5 项全绿（`testLiteUnitTest` + `lintLite` 0 errors、macOS 原生测试、固件 C99 ASan/UBSan、隐私扫描一次通过）；
  - `Build Airkey Android APK`（Commit `f928813`，Run `52560865254`）：**一次全绿**（`build-lite-apk` **2m10s** + 并行 `lint-lite` **2m53s** `0 errors`，**15 组 124 项** JVM 单测 + 固定 Release Keystore 正式签名全过），产出 `Airkey-Bidirectional-v4.29.0.apk`（`versionCode 40090`，7,789,341 B，单 `classes.dex`，SHA-256 `92fa7e3ea4766e963f1ad1467c6cc28c41f0931bcf2dbc26a6ec9b11b9ba641f`，APK v2 固定证书一致 `0A:E9:A0:B0:...`，支持免卸载直接覆盖升级）；
  - `Build ESP32-S3-Zero Firmware`（Commit `f928813`，Run `52560865160`）：**一次全绿**（`host-unit-tests` **5s** + `keyboard_only` **1m18s** + `bidirectional_hid` **1m20s**），产出 `Airkey-FW-v4.29.0-zero_4mb-bidirectional_hid-merged.bin`（831,344 B，SHA-256 `abd65f214deb353f2820f122cd577f5368d458a9a3c37d2ad5ec5780d7daf367`，与双板已刷 `v4.27.0` 功能一致免重刷）与 `Airkey-FW-v4.29.0-zero_4mb-keyboard_only-merged.bin`（815,072 B，SHA-256 `ee65a864e41a55b3a2ff689b3708fc5b70822800a38eae86ccf07e49ec5f5e27`）；
  - `Verify PC Scripts`（Commit `f928813`，Run `52560865125`）：**一次全绿**（Ubuntu **5s** 含 `shellcheck` + Windows PowerShell 5.1 **21s** 全过；本机 macOS `--macos-native` 实跑全过）；三端产物均已拉回 `dist/v4.29.0/` 完成 `shasum -a 256 -c` 校验 `OK`。
- **同日第 3 块新板实机烧录与 3 车道握手验证**：新接入标准版 ESP32-S3-Zero（`QFN56 rev v0.2`，4MB XMC Flash + 2MB Quad PSRAM，基址 MAC `44:7b:30:da:a4:c8`，蓝牙名 **`Airkey-A4CA`**）通过 `./scripts/flash_zero.sh` 完成 **`Airkey-FW-v4.29.0-zero_4mb-bidirectional_hid-merged.bin`**（831,344 B，4.1s 写入，`1630.8 kbit/s`）烧录与回读校验（`-- verify OK (digest matched)`）；重启后 macOS 免驱枚举 `Airkey Dual HID (0x303A:0x4012, bcdDevice=0x0200, SN=A4CA)`，实机 3 车道 Raw HID 握手返回 **`Phone:ON Clip:ON V2:YES L:3 Cap:128KB`**（全部 3 车道打开且已连手机）。

---

## 2026-12-29｜Windows 连续截图自动 FIFO 排队 + 收件箱传图中禁切下一位 + 分块列表去发送状态文字（Commit `73f502d` / `v4.28.0`）

- **背景与实查问题**：
  - 核查 [Airkey_Clipboard_Win.bat](../tools/windows/Airkey_Clipboard_Win.bat) 发现：同一患者快速连续 `Win+Shift+S` 截多张图时，若上一张尚在传输中（`busy == 1`），`AutoTrig()` 会直接静默返回丢弃后续截图，且发送结束后不会补发；
  - 结合多患者分包采集体验与极简视觉偏好，同步提出两项交互精简：① 单个患者图片尚在传输中或未收内容时，顶部「下一位 ▸」按钮应禁用无效以防串包，同时「结束」按钮保持随时可用；② 输入工作台病程与单个分块卡移除冗余的 `· ✓ 已发 / · 未发 / · 改后未重发` 文字，仅保留右侧发送圆钮变色提示。
- **核心实现变更（递增至 `v4.28.0` / `versionCode 40089`，双板已刷 `v4.27.0` 无需重刷）**：
  1. **Windows 剪贴板助手 FIFO 连拍排队（`tools/windows/Airkey_Clipboard_Win.bat` 437 行 + `Deploy_Airkey_Win.bat` 118 行）**：
     - 新增线程安全内存发送队列 `Queue<Qi>`（上限 24 张）与单线程后台消费循环 `Drain()`：`Win+Shift+S` 松手 90ms 后主 STA 线程毫秒级拷贝抓图入队并释放剪贴板（保留 15s 像素指纹去重），后台顺序走 3 车道逐张稳发，绝不与 ESP32 并发撞车 `ERR_BUSY` 也绝不静默漏图；
     - 手工 `Ctrl+Alt+C` / `Send Clipboard` 统一并入同一排队通道；托盘状态实时展示队列余量（`(Q:N)`）并仅在队空时弹气泡免打扰；断连或退出时安全释放全部队列 `Bitmap` 句柄防内存/GDI 泄漏。
  2. **收件箱传图中防误切下一位（`PcClipboardStore.kt`、`InboxTabScreen.kt`）**：
     - `PcClipboardStore.advanceToNextBatch` 增加在途接收判断 `isTransferInProgressLocked()`（`activeMsgId >= 0 || imageAssembler.hasPendingAssembly()`）；`ActiveBatchCollectionBar` 在 `isReceiving || (itemCount <= 0 && !isResumedExisting)` 时自动置灰禁用「下一位 ▸」（传图中显示 `接收中…`，点击无效），同时「结束」按钮始终保持可用。
  3. **输入工作台去发送状态文字、保留按键变色（`BlockWorkspaceScreen.kt`）**：
     - 移除 `CourseNoteGroupCard` 组头的 `· ✓ 已发` 后缀与 `PatientBlockCard` 单块卡片的 `· ✓ 已发 / · 改后未重发 / · 未发` 文字，完整保留发送圆钮主色（未发/改后）与浅灰（已发最新）变色提示。
- **云端 CI 验证与产物核验（三路一次全绿，待真机实测）**：
  - `Build Airkey Android APK`（Commit `73f502d`，Run `52536642850`）：**一次全绿**（`build-lite-apk` **3m4s** + 并行 `lint-lite` **2m29s** `0 errors`，**15 组 124 项** JVM 单测 + 固定 Release Keystore 正式签名全过），产出 `Airkey-Bidirectional-v4.28.0.apk`（`versionCode 40089`，7,787,585 B，单 `classes.dex`，SHA-256 `fac413c14bb04a6525fd4efad824fafbd4b85c96d84c09985a2191d518927185`，APK v2 固定证书一致 `0A:E9:A0:B0:...`，支持免卸载直接覆盖升级）；
  - `Build ESP32-S3-Zero Firmware`（Commit `73f502d`，Run `52536643031`）：**一次全绿**（`host-unit-tests` **5s** + `bidirectional_hid` **1m16s** + `keyboard_only` **1m12s**），产出 `Airkey-FW-v4.28.0-zero_4mb-bidirectional_hid-merged.bin`（831,344 B，SHA-256 `49b29210b3f76e765154790428288970dbfbedbcd5ae15ea5bbaebb6287db165`，与双板已刷 `v4.27.0` 功能一致免重刷）与 `Airkey-FW-v4.28.0-zero_4mb-keyboard_only-merged.bin`（815,072 B，SHA-256 `334e1058c430a62e3b9447ddf4209c127bec826bcb2a324338c3ee6973ac110f`）；
  - `Verify PC Scripts`（Commit `73f502d`，Run `52536642851`）：**一次全绿**（Ubuntu **6s** + Windows PowerShell 5.1 **33s** 全过；本机 macOS `--macos-native` 实跑全过）；三端产物均已拉回 `dist/v4.28.0/` 完成 `shasum -a 256 -c` 校验 `OK`。

---

## 2026-12-29｜收件箱多患者分包采集、跨天顺延编号与双模式一键批量导出 + 极简页识图按钮修复（Commits `3422a24` + `99edddf` / `v4.27.0`）

- **背景与临床痛点**：
  - 实机测试 `v4.26.0` 暴露出两项高频场景需求：① 极简输入页底部剪贴板速览卡在最新一条为图片时，右上角纯 `✨` 按钮触发了未分流的 `onFillLatestClip`（`LiteKeyboardActivity.kt:488`），误把图片占位字符串 `[拍照报告 1536×2048 · 658 KB]` 塞进文本输入框而未打开 AI 识图抽屉，且纯图标缺乏文字引导；② 在大范围收集多位患者病历与检查截图时，所有电脑截屏全部混入按日平铺流，事后需反复手动滑选、逐个导出独立 ZIP 并手工起名，极耗时。
  - 按「纯 Android 端升级（0 硬件改动、0 PC 脚本改动、0 新增依赖与图标）、严守低视觉负担 M3 Expressive 单层分段规范」实施完整三段式（采集 → 整理 → 导出）闭环与 Bug 修复。
- **核心实现变更（递增至 `v4.27.0` / `versionCode 40088`）**：
  1. **分组数据模型与面向间断/跨天的永不撞号编号引擎（`InboxGrouping.kt`、`PcClipboardStore.kt`）**：
     - `ReceivedClipboardItem` 新增向后兼容的可空字段 `batchId` / `batchLabel`（旧历史 JSON 自动兼容为未分组，零数据迁移）；
     - `PcClipboardStore` 维护全局 `StateFlow<ActiveInboxBatch?>`（切页或熄屏持续自动归集电脑回传图文，隔离本机相机导入防串包），持久化每日已用最大序号 `inbox_batch_last_date_v1` / `inbox_batch_last_seq_v1`；
     - 默认脱敏编号 **`MMdd-病例NN`**（如 `1229-病例01`），实现五大防冲突保障：① 同天反复「结束→再继续」取 `max(持久化序号, 当天现存最大序号)+1` 自动顺延（即使已改床号或导出后清空收件箱，下午仍从 `04` 顺延不撞名）；② 跨天自动归 `01`；③ 空袋不落盘不消耗编号（收到第 1 条才推进计数）；④ 支持旧组 `⋮ → 继续收进此组` 漏图续收；⑤ 底层唯一 `batchId` 隔离，改重名绝不混包；
     - 纯 Kotlin `InboxGrouping` 扩展 `groupByBatch`、`listDistinctBatches`、`computeNextDailyBatch`、`sanitizeFileNameSegment`、`buildUniqueExportBaseNames`、`shortBatchBadge`，并在 `InboxGroupingTest.kt` 补齐 3 组完整 JVM 单测（Android 总单测增至 **15 组 124 项**）。
  2. **双模式零权限一键批量导出（`ClipboardImageHelper.kt`、`SafStorageCoordinator.kt`）**：
     - 新增 `writeSingleBatchToZipStream` 与 `writeBatchesToMasterZipStream`（组内图片按时间正序 `001_HHmmss.jpg` 编号，自动汇总同组电脑文字为 `notes.txt`，全程 `Deflater.NO_COMPRESSION` 零重压秒打包，非法字符清洗 + 同名防覆盖）；
     - `SafStorageCoordinator` 基于 Android SDK 原生 `OpenDocumentTree` + `DocumentsContract`（零新增依赖、零外部存储权限）同时支持 **方式 A（`CreateDocument` 导出 1 个总 ZIP 内按患者分子文件夹）** 与 **方式 B（`OpenDocumentTree` 选 1 次目录批量写出每个患者独立 `.zip`）**，单组导出复用原有 ZIP 通道。
  3. **低噪分包采集条、双视图切换、手动框选「移至分组」与极简页识图修复（`InboxTabScreen.kt`、`ExpressiveComponents.kt`、`LiteKeyboardActivity.kt`）**：
     - 收件箱顶栏增加轻量分包入口（空状态也可直接开启，平时零额外占位），开启后滑出单层无嵌套 `ActiveBatchCollectionBar`（点击名称秒改名 + `下一位 ▸` + `结束`）；
     - 存在分组时渐进展示「按日期 / 按分组」轻切换行与「批量导出」入口：按日期视图在缩略图左上角附极轻短角标；按分组视图支持组头折叠、免滑选整组 **`✨ AI 识图`** 与 `⋮`（导出此组 ZIP / 继续收进此组 / 重命名 / 解散保留原图 / 删整组）；
     - 多选底栏保持单排胶囊并置入 **`移至分组`**（弹出统一 `OrionModalSheet`：新建顺延分组并移入 / 移入已有组 / 移出回未分组）与红垃圾桶删除；批量导出统一走 `BatchExportGroupsSheet`（`OrionModalSheet` 单层分段勾选 + 可选 `notes.txt` + 底部双模式一键导出）；
     - 修复 `LiteKeyboardActivity.kt` `onFillLatestClip` 漏判 `clip.isImage` 的 Bug（图片点击直弹 `VisionAiRelaySheet`，不再误填占位文字进输入框），并将 `SharedClipboardMiniCard` 右上角按钮改为带字轻胶囊 **`✨ 识图`** / **`填入`**。
  4. **CI 踩坑与秒修**：
     - 首次推送 `3422a24` 固件与 PC 脚本一次全绿，Android 编译捕获 `PcClipboardStore.kt:277` 一处因 `edit_file` 匹配两处而误插进 `addLocalImportedImage` 的 3 行 `batchSeqToCommit`，Commit `99edddf` 删除后 Android 全栈编译、15 组 124 项 JVM 单测与并行 `lint-lite` 一次全绿。
- **云端 CI 验证与产物核验（三路全绿，待手机覆盖安装真机抽检）**：
  - `Build Airkey Android APK`（Commit `99edddf`，Run `52528712923`）：**全绿**（`build-lite-apk` **3m16s** + 并行 `lint-lite` **4m0s** `0 errors`，**15 组 124 项** JVM 单测 + 固定 Release Keystore 正式签名全过），产出 `Airkey-Bidirectional-v4.27.0.apk`（`versionCode 40088`，7,787,221 B，单 `classes.dex`，SHA-256 `17cf0a8a85bb07a8a3a56e2f7e4de68868e47347cbcca96226f788b5879f5e4a`，APK v2 固定证书一致 `0A:E9:A0:B0:...`，支持免卸载直接覆盖升级）；
  - `Build ESP32-S3-Zero Firmware`（Commit `3422a24`，Run `52528222746`）：**一次全绿**（`host-unit-tests` **6s** + `bidirectional_hid` **1m7s** + `keyboard_only` **1m13s**），产出 `Airkey-FW-v4.27.0-zero_4mb-bidirectional_hid-merged.bin`（831,344 B，SHA-256 `be77d4b030f5b792168d504dd06609a80087a9e71ba3ecf6c`，功能与 `v4.22.0`–`v4.26.0` 3 车道固件 100% 一致，已刷 `v4.25.0` 的 `Airkey-B156` 无需重刷）与 `Airkey-FW-v4.27.0-zero_4mb-keyboard_only-merged.bin`（815,072 B，SHA-256 `471564809c77b8fa6a31f35ad2776b3ae6b2dafef8d7c6fd3bf62b15acc17d35`）；
  - `Verify PC Scripts`（Commit `3422a24`，Run `52528222731`）：**一次全绿**（Ubuntu **4s** + Windows PowerShell 5.1 **27s**；本机 macOS `--macos-native` 实跑全过）；三端产物均已拉回 `dist/v4.27.0/` 完成 `shasum -a 256 -c` 校验 `OK`。
- **同日双板实机烧录记录**：已完成 **`Airkey-B156`**（4.1s 写入，`1628.7 kbit/s`）与 **`Airkey-C07E`**（4.0s 写入，`1650.9 kbit/s`）两块 ESP32-S3-Zero 开发板的最新 **`Airkey-FW-v4.27.0-zero_4mb-bidirectional_hid-merged.bin`**（831,344 B）实机烧录与全量回读校验（均 `-- verify OK (digest matched)`），双板均已就绪开启 3 车道并行传图。

---

## 2026-12-29｜安卓端全站 18 个页面与弹窗视觉减负、一致性收口与 4 项真 Bug 根治（Commits `b4e29c6` + `ff9c436` / `v4.26.0`）

- **背景与全量前端审阅结论**：
  - `v4.25.0` 完成工作台与患者档案去噪后，对 Android 端其余全部 26 个 Compose UI 文件（24,179 行）开展全量视觉负荷审阅，定位全站性残留问题：外框套白框双层嵌套、高频页面残留“胶囊汤”、同屏多套手搓切换条未用原生 M3 `SingleChoiceSegmentedButtonRow`、未统一的 `ModalBottomSheet` 样板，以及 **4 项实机可见 UI Bug**：① `ClinicalInboxQuickPickSheet` 按钮文案远超 `OrionActionButton` 单行上限被强制截断；② `QuickModeSpeedSheet` 与 `SettingsTypingSubPage` 的 `OrionSelectableCard` 副标题（42–45 字）被 `maxLines = 1` 截断；③ `PatientDetailScreen` 与 `LiteConnectionActivity` 的 `LazyColumn` `spacedBy(12/14.dp)` 扯断了分段列表圆角；④ `RuntimeLogScreen` 与 `PcSetupWizardSheet` 在浅色模式下直接使用高亮原色导致文本对比度不足。
  - 按「批次 1（核心高频与快捷弹窗）+ 批次 2（设置、AI、模板、外部 AI、病程、连接与向导日志）」分步全量收口，严格遵守 **0 新增文件、0 新增图标（维持 72 枚）、0 删减功能、0 改存储 Schema** 原则，净删减 **-1,069 行** UI 样板代码且 APK 反降 49 KB。
- **核心实现变更（递增至 `v4.26.0` / `versionCode 40087`）**：
  1. **批次 1A · 编辑页与工作台展开态（`BlockEditorScreen.kt`、`BlockWorkspaceScreen.kt`）**：
     - 编辑页移除与左返回键重复的右侧「完成」药丸并改为 `⋮` 溢出菜单（改标题/复制全文/清空/AI 规则），辅助面板默认收起、去模板嵌套白框与未选胶囊边框、规则胶囊退为轻链接「规则 ›」、正文框未聚焦去外框、底栏折叠态收窄并将「连发 ▸」并入紧凑工具行；
     - 工作台展开态（入院语音采集卡与日常 3 块口述卡）去彩色外框与满宽规则条（规则链接迁入标题行）、复用 `AiInlineErrorBanner`、精简占位文案并移除底部多余 3 行提示与非空时的重复「新增分块」卡。
  2. **批次 1B · 极简首页、剪贴板速览卡与收件箱全栈（`KeyboardTabScreen.kt`、`ExpressiveComponents.kt`、`InboxTabScreen.kt`、`InboxImageSheets.kt`）**：
     - 极简输入页与 `SharedClipboardMiniCard` 拍平为单层 `surfaceContainerLowest`（去内嵌输入白框、Cookie 图标与底排双满宽按钮，改右上角轻图标）；
     - 收件箱改为单行顶栏（就绪态退为内联绿点、去满宽绿条，列数与清理收进 `⋮`）、原生 M3 `SingleChoiceSegmentedButtonRow` 筛选、单层分段文字卡与单排胶囊多选底栏（次级分享/ZIP/合并文字收进 `⋮`）；
     - `InboxImageDetailSheet` 与 `VisionAiRelaySheet` 迁至 `OrionModalSheet`（并消除内层冗余 `verticalScroll` 崩溃隐患），大图视口扩至 `390dp` 且底排三按钮退为 `TextButton`，识图抽屉默认折叠 215 字提示词（仅 `CUSTOM` 自动展开）让 2×2 手机 AI 首屏直达。
  3. **批次 1C · 患者详情页与快捷抽屉（`PatientsTabScreen.kt`、`ExpressiveSheets.kt`、`ClinicalIntakeSheets.kt`）**：
     - `PatientDetailScreen` 顶栏收口 `⋮`（编辑/复制 MD）+ 单行操作条（导出 `.md`/去录入），`LazyColumn` 改 `spacedBy(0.dp)` + 精确 `2.dp` 缝隙修复分段圆角断裂，**移除全部每块底部三枚 `PatientCardPill`** 改为整块点编 + 右上轻复制/30dp 圆形发电脑图标，展开日期组用 `HorizontalDivider` 拍平；`QuickPatientSwitcherSheet` 隐藏常态 `普通·3天` 胶囊并防标题挤出；`PatientMetaSheet` 单科室自动隐藏科室选择并改 M3 分段病情级别；
     - `QuickModeSpeedSheet` 将瞬发就绪横幅并入副标题、**缩短 `OrionSelectableCard` 副标题至 ≤18 字根治截断**、合并 3 开关+向导为一组 4 项分段单层列表；`ClipboardDetailSheet` 危险删除按钮退为居中红色 `TextButton`；
     - `ClinicalInboxQuickPickSheet` 与 `PatientCareLevelQuickSheet` 迁至 `OrionModalSheet`，复用扩展后的 `AttachedReportImagesStrip(onClearAll = ...)` 消除 ~75 行重复代码、**缩短 `OrionActionButton` 文案根治按钮截断**、电脑文字改单层分段列表、病情分级改为分段列表 + 可折叠提醒周期 + 原生 `Switch` 归档。
  4. **批次 2A · 设置主页与 AI 配置页（`SettingsTabScreen.kt`、`AiSettingsScreen.kt`）**：
     - 设置主页收敛彩虹多边形图标为统一简洁圆标（仅连通/异常染状态色）、合并单行电脑向导分区、去除常态「已就绪/接力就绪」胶囊与重复底部开发摘要入口；打字子页同步修复 `OrionSelectableCard` 截断并改标准 `OrionRow` 向导入口；外观子页明暗 5 项与宠物 3 项行为全面切为原生 M3 `SingleChoiceSegmentedButtonRow` 并拍平宠物台词框；
     - `AiSettingsScreen` 顶部改 M3 分段切换主模式（仅展开当前主模式，备用模式折叠为单行可展开摘要条），思考强度改 5 格 M3 `SingleChoiceSegmentedButtonRow`，9 项场景规则合并为一组无描边单层分段手风琴（去每行状态胶囊与展开态嵌套色盒），底栏统一 `OrionActionButton`。
  5. **批次 2B · 外部 AI 接力、病程记录与临床模板库（`ExternalAiRelaySheets.kt`、`CourseNoteSheets.kt`、`ClinicalTemplateSheets.kt`）**：
     - 外部 AI 3 个抽屉全迁 `OrionModalSheet`；`PendingExternalAiRelayBanner` 瘦身为 **~50dp 单行悬浮条**（整条点按即从剪贴板回填 + 右侧紧凑重发/关闭）；2×2 AI 卡片去四色边框与已装胶囊，辅助入口合并为分段列表，回填页改分段分块列表 + M3 分段覆盖策略并把识图 4 排按钮收口为 1 主行 + 1 轻行；
     - `CourseNoteSheets` 全迁 `OrionModalSheet`，日期时间改 2 槽一体分段条 + 轻量今天/昨天/前天按钮，修复 `AddCourseNoteSheet` 断号并折叠自定义小分块输入框、拍平自动 AI 沟通卡；
     - `ClinicalTemplateSheets` 彻底分离「套用」与「管理」视图（套用态默认隐藏 12 枚 CRUD 按钮改顶栏「管理」一键切换，管理态去重复底部导入导出按钮），单科室非管理态自动隐藏，模板块改无描边分段卡片并内联直填/AI 标签，4 个编辑子弹窗全迁 `OrionModalSheet`。
  6. **批次 2C · 蓝牙连接、电脑适配向导、运行日志与开发摘要（`LiteConnectionActivity.kt`、`PcSetupWizardSheet.kt`、`RuntimeLogScreen.kt`、`DevlogDigestSheet.kt`）**：
     - `LiteConnectionActivity` 将 290dp 居中 Hero 瘦身为横向 50dp 紧凑状态卡（3 枚状态胶囊合一为单行摘要）、去重复刷新图标与双曲奇空状态、修复 `LazyColumn` `14.dp` 缝隙扯断设备分段圆角并删除冗余行内胶囊；
     - `PcSetupWizardSheet` 首次引导条瘦身为单行轻条（去重复关闭按钮），向导切为 M3 分段 OS 选择、解套 `GBK_OK` 三层绿框嵌套、删除 macOS 重复说明条、单脚本部署页合并顶栏与标题节省 ~72dp 且限制最多 1 条高优状态条、全部 4 份脚本列表改分段双行卡防截断、修复浅色模式对比度（净减 **-371 行**）；
     - `RuntimeLogScreen` 改为 M3 分段筛选条 + 2dp 分段列表 + 等宽单行元信息（去每行双胶囊并用 `safeText`/`cautionText` 修复浅色对比度），空日志自动禁用底栏复制/导出；`DevlogDigestSheet` 改为无描边单层分段列表（仅最新一天保留日期胶囊）。
  7. **CI 踩坑与快速修复**：
     - 首次推送 `b4e29c6` 固件与 PC 脚本一次全绿，18 个修改的 Kotlin 文件（10,753 行变更）仅 `AiSettingsScreen.kt:560` 误写 2 处枚举名（`AUTO`/`OFF` → `ThinkingEffort.DEFAULT`/`NONE`），Commit `ff9c436` 秒修后 Android 构建、15 组 121 项单测与并行 `lint-lite` 一次全绿。
- **云端 CI 验证与产物核验（三路全绿，待手机覆盖安装真机抽检）**：
  - `Build Airkey Android APK`（Commit `ff9c436`，Run `52518259778`）：**全绿**（`build-lite-apk` **2m2s** + 并行 `lint-lite` **3m59s** `0 errors`，**15 组 121 项** JVM 单测含 72 图标视口全检 + 固定 Release Keystore 正式签名全过），产出 `Airkey-Bidirectional-v4.26.0.apk`（`versionCode 40087`，7,656,385 B 较 `v4.25.0` 瘦身 49 KB，单 `classes.dex`，SHA-256 `6235e2d51e39840b7feaed3640da39840a507c0ae9d77db7c92e6b940dfccbd6`，APK v2 固定证书一致 `0A:E9:A0:B0:...`，支持免卸载直接覆盖升级）；
  - `Build ESP32-S3-Zero Firmware`（Commit `b4e29c6`，Run `52517808663`）：**一次全绿**（`host-unit-tests` **6s** + `keyboard_only` **1m10s** + `bidirectional_hid` **1m20s**），产出 `Airkey-FW-v4.26.0-zero_4mb-bidirectional_hid-merged.bin`（831,344 B，SHA-256 `f9049e8bcae4e1ad4899803cdb4a8177f40df86803535e1738a49df98ed0f3f1`，与 `v4.22.0`–`v4.25.0` 3 车道固件功能 100% 一致，已刷 `v4.25.0` 的 `Airkey-B156` 无需重刷）与 `Airkey-FW-v4.26.0-zero_4mb-keyboard_only-merged.bin`（815,072 B，SHA-256 `619ed93461a13ca13143cde137138c445f28726b12c4573f8a1631752cc782b8`）；
  - `Verify PC Scripts`（Commit `b4e29c6`，Run `52517808704`）：**一次全绿**（Ubuntu + Windows PowerShell 5.1 全过；本机 macOS `--macos-native` 实跑全过）；三端产物均已拉回 `dist/v4.26.0/` 完成 `shasum -a 256 -c` 校验 `OK`。

---

## 2026-12-29｜输入工作台、患者档案与患者详情页彻底去噪减负改版：34dp 单行顶栏、去「全部」下划线栏目、M3 单层分段列表与状态驱动发送钮（Commits `fb38d06` + `3b8a04f` / `v4.25.0`）

- **背景与实机截图诊断**：
  - 安装 `v4.24.0` 实机体验后，用户反馈「输入工作台」与「患者档案」双页面视觉负担仍偏重，且「全部」筛选框无实际临床意义。逐像素审查两张实机截图定位根源：① 输入工作台顶部连叠 5 层带框模块（双栏 4 行连接框 + 患者大卡 + 药丸栏目条 + 满宽紫色语音横幅 + 满宽青绿首程横幅）吃掉近 45% 屏高，且患者卡内 `普通·3天` 绿胶囊在实机被挤压截断成单字 **`普`**；② 分块采用“浅紫描边外卡套纯白内框”套娃双层卡片，且已发送（`已发 ✓`）的前 3 块依然并排亮着高饱和实心深蓝大发送圆钮，视觉层次倒置；③ 患者档案顶栏冗余 + 单科室仍占一整排无意义的 `全部(2) / 通用科室(2)` + 单卡塞满 11+ 个圆胶囊与按钮（~220dp 高）。
  - 结合 GitHub 成熟开源项目（`simpledotorg/simple-android`、`ohs-foundation/android-fhir`、OpenMRS O3、`OpenNote-Compose`、`ReadYou`）与 Material Design 3 Expressive 分段列表及 Completed State De-emphasis 规范，实施双页面彻底去噪重构。
- **核心实现变更（0 新增文件、0 新增图标、0 改动底层存储 Schema，递增至 `v4.25.0` / `versionCode 40086`）**：
  1. **顶栏全状态纤薄单行化 & 公共下划线栏目栏（`ExpressiveComponents.kt`）**：
     - `DualLinkDisplay` / `DualLinkStatusPill` / `TopDualLinkBar` 全状态统一收敛为 **34dp 极简单行条**（正常/未连低噪安静，仅 `蓝牙已连 · USB 未插` / 重连中 / 兜底钩子亮警示色；详细双段诊断一键进连接页），同时轻量化工作台与极简模式；
     - 新增公共 `ClinicalStageTabRow`（纯文字 + 轻计数 + 底部 2.5dp 指示条 + 1dp 细底线，**彻底移除无意义的「全部」**），由 `BlockWorkspaceScreen` 与 `PatientDetailScreen` 共用，删除重复胶囊样板。
  2. **输入工作台去框、合并横幅与 M3 单层分段列表（`BlockWorkspaceScreen.kt`、`LiteWorkspaceViewModel.kt`、`LiteKeyboardActivity.kt`、`LiteWorkspaceDialogs.kt`）**：
     - 顶部患者条彻底去框化为 ~46dp 无框页头：左床号姓名下拉 + 次行纯文本分级/到期（仅病危/病重/到期染警示色，仅自定义科室/专病时带出，**彻底根治「普」字截断 Bug**），右精简为 `+`（模板/加块）与 `⋮`（套模板/新建空白块/病情分级/编辑患者/查看汇总导出 `.md`）；
     - `selectedWorkspaceStage` 由可空改为非空默认 `RecordStage.ADMISSION`（切床保持当前栏目，新建/清空患者复位 `ADMISSION`），吸顶固定 `ClinicalStageTabRow`；
     - 入院栏目折叠态将原两张 ~68dp 彩色大横幅合并为 **1 条 40dp 轻量工具行**（`✨ 语音采集拆块 · N字 ⌄` + `首次病程 →`，错误或解析中自动展开不漏报错），释放 >100dp 首屏空间；
     - `PatientBlockCard` 彻底取消“外卡套白框”双层嵌套、彩色六边形与状态药丸框，采用缓存零分配的 `segmentedCardShape(outer=22dp, inner=4dp)` + `2dp` 细缝实现 **M3 Expressive 单层分段列表**：
       - **未发 / 改后未重发块**：亮醒目主色实心发送钮（`cs.primary`），0.3 秒抓出待办；
       - **已发最新块（`SENT_UP_TO_DATE`）**：行内绿色纯字 `· ✓ 已发`，发送钮退为低对比浅灰轻图标（仍可一键重发，不再满屏深蓝抢戏）；
       - **空块 / 无阳性免改 HIS 块**：压缩为 **46dp 极简单行灰条**（隐去空白框与无效发送钮，点击照常编辑）；
     - `CourseNoteGroupCard` 组头右侧收拢为 `➤（按发送态分色）+ ⋮（改日期标题/加块/删除）+ ⌄`，日常口述折叠态同步瘦身为单行轻条；底栏静态常态文案去噪。
  3. **患者档案 & 详情页极简重构（`PatientsTabScreen.kt`）**：
     - 顶栏单行化（`患者档案 共N位` + 折叠搜索 `🔍` / `≥6` 位自动常显 + `⋮` 导出全部/清空全部 + 主色 `+ 新建`）；
     - `在院 / 待补 / 已出院` 升级为官方 M3 `SingleChoiceSegmentedButtonRow` 一体分段栏；**全库仅 1 个科室时自动彻底隐藏科室筛选行**（消灭无意义的 `全部(2) / 通用科室(2)`）；
     - 患者卡重构为 ~86dp M3 单层分段行：去掉卡片内全部灰色胶囊、底部 3 枚大药丸与孤立铅笔/垃圾桶，**轻点整行直达该患者工作台**，仅当前/病危/病重/今日待补亮色标注，低频管理统一收进右侧 `⋮` 菜单；`PatientDetailScreen` 同步移除「全部」并复用 `ClinicalStageTabRow`。
  4. **CI 踩坑与快速修复**：
     - 首次推送 `fb38d06` 固件与 PC 脚本一次全绿，Android 编译仅报 `LiteWorkspaceDialogs.kt:691` 漏 1 行 `RecordStage` 导入，Commit `3b8a04f` 补齐后 Android 全栈编译、15 组 121 项单测与并行 `lint-lite` 一次全绿。
- **云端 CI 验证与产物核验（三路全绿，待手机覆盖安装真机抽检）**：
  - `Build Airkey Android APK`（Commit `3b8a04f`，Run `52508586918`）：**全绿**（`build-lite-apk` **2m12s** + 并行 `lint-lite` **3m36s** `0 errors`，**15 组 121 项** JVM 单测含 72 图标视口全检 + 固定 Release Keystore 正式签名全过），产出 `Airkey-Bidirectional-v4.25.0.apk`（`versionCode 40086`，7,705,513 B，单 `classes.dex`，SHA-256 `b9d972d853d214aa018e1971dd75a11d98ac61dbd77f1b0a6cef42e340d88091`，APK v2 固定证书一致 `0A:E9:A0:B0:...`，支持免卸载直接覆盖升级）；
  - `Build ESP32-S3-Zero Firmware`（Commit `fb38d06`，Run `52508169704`）：**一次全绿**（`host-unit-tests` **7s** + `keyboard_only` **1m4s** + `bidirectional_hid` **1m5s**），产出 `Airkey-FW-v4.25.0-zero_4mb-bidirectional_hid-merged.bin`（831,344 B，SHA-256 `be70628c47e3580fcde406d075c4990602963dea3f2e14c47683759de9eaa002`，功能与 `v4.22.0`–`v4.24.0` 3 车道固件 100% 一致）与 `Airkey-FW-v4.25.0-zero_4mb-keyboard_only-merged.bin`（815,072 B，SHA-256 `397e2802169e25b0b9e080aed69c7a399ecdc6d8733bfa412c6667eb266892eb`）；
  - `Verify PC Scripts`（Commit `fb38d06`，Run `52508169497`）：**一次全绿**（Ubuntu + Windows PowerShell 5.1 全过；本机 macOS `--macos-native` 实跑全过）；三端产物均已拉回 `dist/` 完成 `shasum -a 256 -c` 校验 `OK`。
- **同日实机烧录记录**：已完成 **`Airkey-B156`** 开发板（`ESP32-S3 QFN56 rev v0.2`，4MB Flash / 2MB PSRAM）最新 **`Airkey-FW-v4.25.0-zero_4mb-bidirectional_hid-merged.bin`** 实机烧录（4.1s 写入 831,344 B，`1626.0 kbit/s`）与全量回读校验（`-- verify OK (digest matched)`）；另一块 **`Airkey-C07E`** 目前仍为 `v4.18.0`，可随时刷入 `v4.25.0`。

---

## 2026-12-29｜Android 输入界面全栈瘦身与流畅交互升级：顶栏纤薄化、工作台高密度吸顶、编辑页多合一胶囊与「连发 ▸」、极简底部固定发送栏（Commit `1ca3938` / `v4.24.0`）

- **背景与交互审阅结论**：
  - 逐文件审阅极简首页（`KeyboardTabScreen`）、临床分块工作台（`BlockWorkspaceScreen`）、单块/沉浸编辑页（`BlockEditorScreen`）与顶栏（`ExpressiveComponents`）后定位 5 处高频摩擦：① 顶栏全连通态仍常驻 48dp+ 双层四段文字；② 工作台分块卡单卡高达 ~200dp（冗余放大图标 + 整行底部 5 按钮），一屏仅露 1.5–2 块，6 栏目切换随列表滚走，日常病程口述框不能折叠且局部 `remember` 易丢草稿；③ 编辑页正文框上方最多叠 6–7 层参考/状态条、弹键盘被压成窄缝，底部键盘收起又叠 4 层；④ 极简首页整页滚动，弹起输入法时「发送到电脑」主按钮常被顶出可视区；⑤ 逐框往 HIS 粘贴时需反复手动点下一块。
- **核心实现变更（0 新增文件、0 改动底层协议与存储 Schema，递增至 `v4.24.0` / `versionCode 40085`）**：
  1. **顶栏双链路胶囊全连通态纤薄化（`ExpressiveComponents.kt`）**：`DualLinkDisplay` 新增 `compactHealthyLabel`，蓝牙+USB 正常连通或手机蓝牙直连时自动折叠为 **38dp 单行胶囊**（右侧模式/速度胶囊同步收窄为 38dp），断连、未插 USB 或兜底钩子告警仍完整展示双段诊断，外部签名 100% 兼容。
  2. **临床分块工作台瘦身、吸顶与防丢（`BlockWorkspaceScreen.kt`、`AirkeyIcons.kt`、`AirkeyIconsTest.kt`、`LiteWorkspaceViewModel.kt`）**：
     - `PatientBlockCard` 去掉重复放大键（整卡可点进编辑）并移除整行底部工具条，将低频「粘贴 / 修改标题 / 上移 / 下移 / 删除」收进右上角原生 M3 `DropdownMenu`（追加第 72 枚官方 Material Rounded 矢量图标 `AirkeyIcons.MoreVert`），`已发 ✓` 块缩 2 行弱化、未发/改后块 3 行聚焦、空块单行轻提示，单卡由 ~200dp 压至 ~118–132dp（一屏可见 4–5 块）；
     - 6 栏目筛选条升级 `LazyColumn` `stickyHeader` 吸顶固定；日常病程一句话口述框新增自动折叠头（已有正文默认收起）并将草稿托管至 `LiteWorkspaceViewModel.dailyCourseDrafts` 切页/折叠不丢字。
  3. **单块 / 沉浸编辑页顶部多合一胶囊、默认折叠微键与「连发 ▸」（`BlockEditorScreen.kt`、`LiteKeyboardActivity.kt`）**：
     - 将正文框上方原 4 类参考卡（模板参考、质控要点、联动导入、AI 规则）合并为单行横向紧凑胶囊条（~34dp）与互斥单展开槽（弹起输入法自动收起），正文框最低高度提升至 `210dp/280dp` 释放 35%–50% 可视空间；
     - 底部低频电脑微键与常用语默认折叠至 `[微键/常用语 ▾]`（键盘弹起/收起一致，点按原地展开）；
     - 翻块条新增可选 **`连发 ▸`** 开关（`LiteWorkspaceViewModel.autoAdvanceAfterBlockSend`），复用 `startOutputWithText` 真实成功回调触发 `maybeAutoAdvanceExpandedBlock`，发完本块自动跳过空块无缝切至下一已填块。
  4. **极简模式输入首页弹性布局与底部固定发送栏（`KeyboardTabScreen.kt`）**：
     - 重构为「固定顶栏 + `weight(1f)` 滚动输入区 + 底部固定主操作栏（`AI 分裂按钮 + 发送到电脑` / 发送中切暂停急停）」，弹起软键盘自动隐藏底部剪贴板速览卡，主发送栏紧贴输入法上方永不跑出屏幕；收起键盘时稳贴悬浮药丸与像素宠物上方；微键与常用语默认折叠、规则①收为标题行小徽章、静态常态文案去噪。
- **云端 CI 验证与产物核验（三路一次全绿，待手机覆盖安装真机抽检）**：
  - `Build Airkey Android APK`（Commit `1ca3938`，Run `52487380660`）：**一次全绿**（`build-lite-apk` **2m0s** + 并行 `lint-lite` **2m56s** `0 errors`，**15 组 121 项** JVM 单测含 72 图标视口全检 + 固定 Release Keystore 正式签名全过），产出 `Airkey-Bidirectional-v4.24.0.apk`（`versionCode 40085`，7,656,409 B，单 `classes.dex`，SHA-256 `258c61c2ecde69a6830b5b11ac8e4e9ec519b6e0086e46fb0a6f392c55ed0663`，APK v2 固定证书一致 `0A:E9:A0:B0:...`，支持免卸载直接覆盖升级）；
  - `Build ESP32-S3-Zero Firmware`（Commit `1ca3938`，Run `52487380688`）：**一次全绿**（`host-unit-tests` **4s** + 双 Profile 全过），产出 `Airkey-FW-v4.24.0-zero_4mb-bidirectional_hid-merged.bin`（831,344 B，SHA-256 `a2a467114f1893f8f67d6462b8aba4269a8ac1dcf1c296019c5aa1007b1a786a`，功能与 `v4.22.0`/`v4.23.0` 一致）与 `Airkey-FW-v4.24.0-zero_4mb-keyboard_only-merged.bin`（815,072 B，SHA-256 `10a8bdc63026d15b28afc6c56ebb2bf4a4d305f4c68f31303cb0302cb43f66bb`）；
  - `Verify PC Scripts`（Commit `1ca3938`，Run `52487380739`）：**一次全绿**（Ubuntu **5s** + Windows PowerShell 5.1 全过；本机 macOS `--macos-native` 实跑全过）；三端产物均已拉回 `dist/` 完成 `shasum -a 256 -c` 校验 `OK`。

---

## 2026-12-29｜Android 收件箱按日期图库网格、不限张数存图、L1/L2 二级缩略图缓存与批量相册/ZIP 导出（Commits `43c59b3` + `eebb30c` + `6fc8b0e` / `v4.23.0`）

- **背景与体验升级目标**：
  - 随着电脑 3 车道极速传图与不限张数连拍入账的日常化，原单列宽卡收件箱单屏仅可见 2 张图、图片受 `100 条 / 64 MiB` 硬上限静默淘汰且批量全选仅支持 AI 识图与删除，查图与归档效率偏低。对照成熟开源相册交互与本机零依赖 Compose 架构，在不破坏既有代码结构、不引入重型第三方图库的前提下，一次性完成收件箱展示、存储引擎与批量导出三大升级（**纯 Android 端功能升级，装新版 APK 即可用**）。
- **核心实现变更（递增至 `v4.23.0` / `versionCode 40084`）**：
  1. **无限存图 + 零依赖 L1/L2 双层缩略图缓存 + O(1) 精准删图（`ClipboardImageCache.kt`、`ClipboardCodecV2.kt`、`ClipboardImageHelper.kt`、`PcClipboardStore.kt`、`LiteKeyboardActivity.kt`）**：
     - 新增 `ClipboardCodecV2.enforceSplitHistoryBudget()` 将图片与文字历史解耦：**彻底解除图片条数与 64 MiB 自动淘汰上限**（仅在机身可用空间 `< 200 MB` 时安全拒写防撑爆手机），纯文字独立保留 `300 条 / 8 MiB` 预算（旧 `enforceHistoryByteBudget` 原样保留兼容历史单测）；
     - 新增零外部依赖 `ClipboardImageCache`：L1 按可用堆内存动态分 1/8（8–32 MiB，`RGB_565` 常驻约 180–280 张 320px 缩略图，Compose 首帧同步命中零闪烁，并在 `LiteKeyboardActivity.onTrimMemory(TRIM_MEMORY_BACKGROUND)` 自动释内存）+ L2 磁盘微缩略图（`cacheDir/clipboard_thumbs/` 320px JPEG q78，8–15 KB/张，新图落盘后台预热、单张解码 `< 2ms`）+ `Dispatchers.IO.limitedParallelism(2)` 2 线程解码限流防甩滑掉帧；
     - `PcClipboardStore` 移除启动 `loadHistoryLocked()` 同步 `exists()` 循环（改为每进程仅跑一次的非阻塞后台完整性与孤儿清理）、删图改为 `ClipboardImageHelper.deleteImageAndThumb()` O(1) 精准删除原图+微缩略图+驱逐 L1、新增持久化 `3列/4列` 网格列数与 `deleteImagesOlderThan(30)` 按天数清理旧图。
  2. **按日期分组 3/4 列图库网格、Google Photos 风格长按滑选与单手底部批量工具栏（`InboxGrouping.kt`、`InboxTabScreen.kt`、`SafStorageCoordinator.kt`）**：
     - 新增纯 Kotlin `InboxGrouping.kt`（零 Android 依赖）：按本地日历生成 `今天 · M月d日 / 昨天 · M月d日 / M月d日 / yyyy年M月d日` 分组、支持 `全部 / 图片 / 文字` 筛选、64 位 `Long` 累计体积统计（防 >2 GiB 溢出）与按勾选序合并多条文字；
     - 重写 `InboxTabScreen.kt` 为 `LazyVerticalGrid`：默认进「全部」视图，顶部保留 `全部 / 图片(N) / 文字(M)` 胶囊与持久化 `3列 / 4列` 切列按钮，就绪态压为单行状态条让出最大可视面积；同日照片以 3/4 列紧凑正方形密集平铺（单屏可见 9–16 张）、文字紧跟在同日照片下方以双行紧凑跨列卡呈现；
     - 多选态原生接入 `detectDragGesturesAfterLongPress` 长按拖动连选（带边缘自动滚动与震动、系统返回键 `BackHandler` 退多选）、每个日期头内置「选当天 / 已选当天」快捷开关，底部悬浮单手大拇指直达 M3 批量工具栏：支持 **多图 AI 识图 / 批量导出至相册 `Pictures/Airkey`（带实时进度条）/ 批量系统分享 / 零权限 SAF 打包导出 ZIP（`ZipOutputStream` `STORED` 零重压零拷贝直写原图）/ 批量合并复制与合并填入或存块 / 批量删除**；右上角清理入口升级为「收件箱空间管理」弹窗（清理 30 天前旧图片 / 清空全部）。
  3. **大图 `HorizontalPager` 左右滑切图与无冲突缩放（`InboxImageSheets.kt`、`LiteWorkspaceDialogs.kt`）**：
     - `InboxImageThumbnail` 默认 `maxEdgePx` 调为 `360` 并全面接入 L1/L2 双层缓存（大图 2048px 加载时以已缓存缩略图秒占位无缝替换，消除全局所有缩略图条闪烁）；
     - `InboxImageDetailSheet` 升级为 `HorizontalPager`（标题显示 `电脑高清图片 · 3 / 18` 与拍摄时间），通过 `awaitEachGesture` + `touchSlop` 严格区分未放大时的单指左右切图与双指缩放/放大后单指平移/双击复位（零手势冲突），在预览中删除图片自动平滑切到下一张直至删空关闭。
  4. **CI 踩坑与快速修复**：
     - 首次提交 `43c59b3` 固件与 PC 脚本一次全绿，Android 编译提示 `CompactInboxStatusStrip` 缺少 `@OptIn(ExperimentalMaterial3ExpressiveApi::class)`（Commit `eebb30c` 补齐后主代码编译与 `lint-lite` 全绿）；
     - 二次提交 `eebb30c` 运行单测时，新增单测误写不存在的 `ReceivedClipboardItem.kind` 参数（该模型以 `imageFileName` 判图），Commit `6fc8b0e` 对齐构造器后全绿通过（新增 `InboxGroupingTest` 4 项 + `splitHistoryBudget` 1 项，Android 总单测增至 **15 组 121 项**）。
- **云端 CI 验证与产物核验（三路全绿，待手机覆盖安装真机抽检）**：
  - `Build Airkey Android APK`（Commit `6fc8b0e`，Run `52481011872`）：**全绿**（`build-lite-apk` **1m49s** + 并行 `lint-lite` **1m07s** `0 errors`，**15 组 121 项** JVM 单测 + 固定 Release Keystore 正式签名全过），产出 `Airkey-Bidirectional-v4.23.0.apk`（`versionCode 40084`，7,607,161 B，单 `classes.dex`，SHA-256 `162cc7a894aaeeb200e80dd54436c1f1c6584c8b0a6be39ed968c94615dd09c8`，APK v2 固定证书一致 `0A:E9:A0:B0:...`，支持免卸载直接覆盖升级）；
  - `Build ESP32-S3-Zero Firmware`（Commit `43c59b3`，Run `52478804906`）：**一次全绿**（`host-unit-tests` **7s** + `keyboard_only` **1m10s** + `bidirectional_hid` **1m19s**），产出 `Airkey-FW-v4.23.0-zero_4mb-bidirectional_hid-merged.bin`（831,344 B，SHA-256 `fb70e887e6e7ee1dc1d2fd74a353d81061796d4252f9c4f5c5408e145c54868a`，与 `v4.22.0` 3 车道固件功能 100% 一致）与 `Airkey-FW-v4.23.0-zero_4mb-keyboard_only-merged.bin`（815,072 B，SHA-256 `255281ca19c36b2b03d0c69c7b4bc591516ce97f5feab6ca672522dc013048e3`）；
  - `Verify PC Scripts`（Commit `43c59b3`，Run `52478804863`）：**一次全绿**（Ubuntu **5s** + Windows PowerShell 5.1 **18s**；本机 macOS `--macos-native` 实跑全过）；三端产物均已拉回 `dist/` 完成 `shasum -a 256 -c` 校验 `OK`。

---

## 2026-12-29｜方案 A1 电脑截图极速回传：3 车道并行纯 HID、异步重叠队列与单遍轻高清压图（Commit `39299e7` / `v4.22.0`）

- **背景与实查瓶颈**：
  - 逐段核查源码与硬件协议物理天花板后确认：原 `v4.18.0`–`v4.21.0` 架构下，蓝牙段已拉满 BLE 5.0 2M PHY + 251B DLE + MTU 517 + 零延时流式 Notify（实测上限 ~100–140 KB/s），但电脑→ESP32 的 USB 段受 Full-Speed 单 HID Interrupt OUT 端点物理死顶（64B/1ms = **58 KB/s 有效载荷**）且 Windows 为同步单帧 `WriteFile` 易漏帧，导致 120 KB 截图仅 USB 段就需 >2 秒，蓝牙大半时间在空等；同时 PC 端每次发图还有 `200ms` 防抖、重枚举 USB + `PingRaw` 握手及 `EncImg` 2–3 遍重复编码约 0.4 秒固定空耗。
  - 核查 `esp_tinyusb` 源码确认其隐藏限制（`CFG_TUD_HID_EP_BUFSIZE` 默认锁死 64B，不适合硬上控制通道大包 Feature Report），但 ESP32-S3 DWC2 原生支持 5 个活跃 IN 端点且 `esp_tinyusb` 原生支持 `CONFIG_TINYUSB_HID_COUNT=4`——因此落地**更稳、100% 纯 HID 免驱的 3 车道并行方案 A1**。
- **核心实现变更（三端同步升级至 `v4.22.0` / `versionCode 40083`，需重刷双向固件与换用新版 PC 脚本）**：
  1. **ESP32-S3-Zero 3 车道并行纯 HID 与乱序流式重组（`sdkconfig.bidirectional_hid.defaults`、`bridge_internal.h`、`usb_keyboard.c`、`protocol_core.{h,c}`、`raw_hid_clip.c`、`test_protocol_core.c`）**：
     - 启用 `CONFIG_TINYUSB_HID_COUNT=4`：保留接口 0（键盘 `0x81`）与接口 1（主控/双向 Raw HID 车道 0 `0xFF00` `0x02/0x82`，100% 向下兼容老脚本），新增接口 2/3（并行高速数据车道 `0xFF01`/`0xFF02`，`0x03/0x04` 64B Interrupt OUT 1ms + `0x83/0x84` 8B 规范占位 Interrupt IN 32ms，极省总线带宽与 DWC2 TX FIFO），3 车道合计理论 **174 KB/s** 彻底喂饱 BLE 5.0 2M PHY；同步将 `bcdDevice` 由 `0x0100` 升至 `0x0200` 触发 Windows PnP 干净刷新 4 接口枚举；
     - `protocol_core` 新增 288 字节无堆分配乱序位图重组器 `airkey_clip_rx_map_init/place/complete`（覆盖 128 KiB / 2,260 帧，支持 3 车道乱序写入、重复包幂等与连续前沿 `contig_bytes` 实时推进喂给 BLE 流水线），`clip_status_flags` 置 `bit6 (0x40)` 宣告多车道支持；补齐 `test_protocol_core.c` 128 KiB 3 车道乱序/补洞/重复/错长 C99 ASan/UBSan 回归单测。
  2. **Windows / macOS 异步多车道流水线 + 去前置空耗 + 单遍轻高清压图（`Airkey_Clipboard_Win.bat`、`Airkey_Clipboard_Mac.command`、`test_pc_scripts.ps1`）**：
     - Windows（414 行）新增 `OpenLanes()` 发现 1–3 条车道、`WrPipe`（每车道 4 槽预钉选异步重叠 `WriteFile` 队列，结束/异常均 `CancelIoEx` + 阻塞回收杜绝释放期写坏内存）、常驻 TX 句柄/能力缓存（首传后免重复 USB 枚举与 `Ping` 握手，拔插/断错自动重置重试）+ `HidD_FlushQueue` 瞬清旧 `0xCC` 队列、`Win+Shift+S` 防抖缩至 **90ms**；`EncImg()` 改用 `HighQualityBilinear` 单遍首档策略（≤1440px 原尺寸 `q72`，>1440px 首档 `1600/q70`，95% 截图仅编 1 次），并在托盘 `Ping` 显示 `L:3`、成功气泡附 `[3L]`；
     - macOS（533 行）同步支持 3 车道并发发帧、单遍 `/usr/bin/sips` 首档压图与 `L:3`/`[3L]` 状态回报；老 `v4.18.0` 固件无缝降级单车道异步模式。
  3. **Android 收件箱高吞吐收包进度节流与 Deploy-V3 离线资产同步（`PcClipboardStore.kt`、`devlog_digests.json`、`Deploy_Airkey_*`）**：
     - `PcClipboardStore.onBlePacket` 将进度 `StateFlow` 节流为每 8 包及首/尾包刷新，减少 140 KB/s 满速传图期间的 UI 频繁重组；`bump_version.py minor` 同步递增三端版本至 `v4.22.0`（`versionCode 40083`）并重打 4 份 Deploy-V3 资产（`Deploy_Airkey_Win.bat` 仅微增 11 行至 115 行）。
- **云端 CI 验证与产物核验（三路一次全绿，待重刷双板固件实机测速）**：
  - `Build ESP32-S3-Zero Firmware`（Run `52428793322`）：**一次全绿**（`host-unit-tests` **5s** + `keyboard_only` **1m3s** + `bidirectional_hid` **1m19s**），产出 `Airkey-FW-v4.22.0-zero_4mb-bidirectional_hid-merged.bin`（831,344 B，SHA-256 `d5ef921a01f40cbd825e94937db63854ad1507b8c2e7086f065315e1b353bb3e`，**需重刷开发板以激活 3 车道**）与 `Airkey-FW-v4.22.0-zero_4mb-keyboard_only-merged.bin`（815,072 B，SHA-256 `a9184b3e20240fce16b288c1322e4599e2ac4e8a909f451c5f18c92488c6ac60`）；
  - `Verify PC Scripts`（Run `52428793318`）：**一次全绿**（Ubuntu **11s** + Windows PowerShell 5.1 **19s**，含小图 1280×720 原尺寸单遍压图与 C# 5.0 完整编译测试；本机 macOS `--macos-native` 实跑全过）；
  - `Build Airkey Android APK`（Run `52428793317`）：**一次全绿**（`build-lite-apk` **2m24s** + 并行 `lint-lite` **2m28s** `0 errors`，**14 组 116 项** JVM 单测 + 固定 Release Keystore 正式签名全过），产出 `Airkey-Bidirectional-v4.22.0.apk`（`versionCode 40083`，7,443,033 B，单 `classes.dex`，SHA-256 `e89a517cf64b9a45e9b275ca10489e7a3a8b6d5a3ac2e20d5bab22ba6225cf45`，APK v2 固定证书一致 `0A:E9:A0:B0:...`）；三端产物均已拉回 `dist/` 完成 `shasum -a 256 -c` 校验 `OK`。

---

## 2026-12-28｜首程/首次查房/日常诊疗计划规则 v8、取消 9 张图片上限与单块直挂照片发手机 AI（Commits `ecf7370` + `3bd1410` / `v4.21.0`）

- **背景与临床需求**：
  - 结合住院医师普通病房真实临床推演时间轴（第 1 天首程「保→查→治→盯」→ 第 2 天首次上级查房「验→改→拍→防」→ 第 3 天起日常病程按活跃问题 POMR「变→因→效→调」），针对性补齐 3 项核心能力：① 新建首次病程「诊疗计划」改为默认留空（不再强塞通用“二级护理”预填稿，仍保留「填入正文」入口），支持留空依主诊断＋入院病史或框内直输主诊断，结合最新临床诊疗指南个体化起草计划；② 首次查房与日常病程升级指南纠偏与按活跃问题因果闭环；③ 全面解除 9 张图片数量上限，并在任意单块编辑页打通直接挂载现场照片（症状/体征/生命体征/检验/检查/医嘱）一步发往手机 AI。
- **核心实现变更（纯 Android 端升级至 `v4.21.0` / `versionCode 40082`，双板已刷 `v4.18.0` 固件免重刷）**：
  1. **首程「诊疗计划」默认留空与指南驱动「保→查→治→盯」生成（`clinical_templates.json`、`ClinicalTemplateStore.kt`、`AiPromptBuilder.kt`、`ai_prompts.json`、`AiPolishStore.kt`）**：
     - 移除 `_fc_plan` 的 `prefill: true`，升级 `ClinicalTemplateStore` `schemaVersion 5→6` 无损将未手改的内置预填默认计划转为留空（用户自定义模板 100% 保留）；
     - `AiPromptBuilder` 将 `SectionKeys.PLAN` 路由至规则④并自动带入「当前初步诊断 + 入院精简资料 + 同组病例特点」，过滤内置通用“二级护理”提示防回喂，同时支持空框生成与框内直输主诊断/医嘱要点；加入明确安全护栏（结合权威临床诊疗指南给出方案方向、药物大类与禁忌核查前提，绝不编造未下达的具体毫克数与频次）。
  2. **首次查房「验→改→拍→防」& 日常病程普通病房 POMR「变→因→效→调」（`ai_prompts.json`、`AiPromptBuilder.kt`、`ClinicalContextAssembler.kt`、`AiPolishStore.kt`）**：
     - `COURSE_ANALYSIS_PLAN` 开启 `defaultUsePrelimDx = true` 必带主诊断，强化上级查房结合主诊断最新诊疗指南与 48–72h 新回报验证初诊、揪出诱因、给出维持/调药理由及拍板操作/警戒红线；
     - 日常病程单块与 3 块拆填升级为提炼今日 1–3 个活跃问题（主病 + 新异常/药物副反应 + 波动基础病），每题按「变→因（沿原发病进展/药物作用/隐匿诱因三条因果链分析）→效→调（理由+复查验证时间）」写出严密因果闭环，并扩充多模态读图指令覆盖症状/体征、监护仪/生命体征/出入量、化验单、影像与医嘱；新增 `AiPolishStore` 无损 `v7→v8` 自动迁移，同步放宽 `maxTokens`（日常拆填至 2200、单块 1050–1450）。
  3. **全面解除图片张数上限并打通单块编辑页直挂照片一步发手机 AI（`ClipboardCodecV2.kt`、`PcClipboardStore.kt`、`SafStorageCoordinator.kt`、`LiteWorkspaceViewModel.kt`、`ClinicalAiCoordinator.kt`、`ClinicalIntakeSheets.kt`、`InboxImageSheets.kt`、`ExternalAiRelaySheets.kt`、`BlockWorkspaceScreen.kt`、`BlockEditorScreen.kt`、`LiteWorkspaceDialogs.kt`、`LiteKeyboardActivity.kt`）**：
     - 清除全部 9 张/18 张图片硬上限，并将 `PcClipboardStore.MAX_HISTORY` 扩至 `100`、`ClipboardCodecV2.MAX_HISTORY_IMAGE_BYTES` 扩至 `64 MiB`，防止大批量连拍期间淘汰先拍的照片文件；
     - 新增 `blockAttachedImages` 状态与清理逻辑，在 `BlockEditorScreen` 复用 `AttachedReportImagesStrip`（`LazyRow`），开放「附照片/识图」按钮直接挂载任意数量照片，点击「带图生成」即携本块完整上下文、规则与全部照片一步发往手机 AI（即使正文框为空或未配 DeepSeek API Key 也可直接发起）；
     - 补充 4 项 JVM 回归单测（`AiPolishClientTest` + `ClinicalTemplateSchemaTest`，Android 总单测增至 **14 组 116 项**）；首次提交 `ecf7370` 在 `ClinicalTemplateStore.kt` 迁移辅助方法内误引外层参数 `fromSchemaVersion`，于 Commit `3bd1410` 拆出独立 `upgradeLegacyPrefilledFirstCoursePlan` 后全绿。
- **云端 CI 验证与产物核验（三路全绿，待手机覆盖安装真机实测）**：
  - `Build Airkey Android APK`（Commit `3bd1410`，Run `52295036811`）：**全绿**（`build-lite-apk` **2m0s** + 并行 `lint-lite` **2m50s** `0 errors`，**14 组 116 项** JVM 单测 + 固定 Release Keystore 正式签名全过），产出 `Airkey-Bidirectional-v4.21.0.apk`（`versionCode 40082`，7,440,469 B，单 `classes.dex`，SHA-256 `aaa33f4871fccdd8f76494995a78496034449757e226566e310710052076cf49`，APK v2 固定证书一致 `0A:E9:A0:B0:...`，支持免卸载覆盖升级）；
  - `Build ESP32-S3-Zero Firmware`（Commit `ecf7370`，Run `52294465184`）：**一次全绿**（`host-unit-tests` **5s** + `keyboard_only` **1m8s** + `bidirectional_hid` **1m22s**），产出 `Airkey-FW-v4.21.0-zero_4mb-bidirectional_hid-merged.bin`（829,920 B，SHA-256 `da608ef4461e84103f17c01c8c3afb8e32a67c86b08dc073f43d2a411fad98fa`，功能与双板已刷 `v4.18.0` 100% 一致，免重刷）与 `Airkey-FW-v4.21.0-zero_4mb-keyboard_only-merged.bin`（815,072 B，SHA-256 `5665e3ca1da44b200a9469164e58106edc85581dbdc5334888ddbdb26fd1626e`）；
  - `Verify PC Scripts`（Commit `ecf7370`，Run `52294465141`）：**一次全绿**（Ubuntu + Windows PowerShell 5.1 全过；本机 macOS `--macos-native` 实跑全过）；三端产物已拉回 `dist/` 完成 `shasum -a 256 -c` 校验 `OK`。

---

## 2026-12-28｜真机实测 7 项临床体验打磨：多源连拍带图一步拆填、全局滑动零顿挫、全端 AI 规则标注与临床规范 v7（Commits `b672831` + `b04a6b7` / `v4.20.0`）

- **背景与真机实测反馈**：
  - 用户体验 `v4.19.0` 后整理提交 7 项一线痛点与 5 张截图：① 患者卡片 `[普通·3天]` 标签下沉错位；② 极简首页、入院大框、日常 3 块拆填与卡片横幅缺少 AI 规则标注；③ 首次病程鉴别诊断点数达标但单条字数偏长；④ 开发摘要上下滑到顶/底及收件箱截图横条左右滑到底会“顿一下”；⑤ 检验与检查报告常混杂在一起，且拍纸质报告每次只能拍 1 张、无法连续连拍或混选相册/收件箱截图，也不能和口语录入文字合并一步发给手机 AI；⑥ 首程病例特点查体需保留完整简短的阴性+阳性查体（类似日常病程）；⑦ 需对照心内科与国家病历书写规范进一步优化评估与沟通模板。
- **核心实现变更（纯 Android 端升级至 `v4.20.0` / `versionCode 40081`，双板已刷 `v4.18.0` 固件免重刷）**：
  1. **患者卡片与顶栏标签对齐修复（`PatientsTabScreen.kt`、`BlockWorkspaceScreen.kt`）**：
     - 定位原因为可点击 `Surface(onClick = ...)` 触发 Material 3 `48dp` 最小触控高度把标签往下顶偏并撑开下方留白；改为紧凑视觉 `Surface + .clip(CircleShape).clickable` 并配 `itemVerticalAlignment = Alignment.CenterVertically`，将统计信息独立成行紧贴下方。
  2. **全局上下/左右滑动边界零顿挫（`ExpressiveTheme.kt`、`ExpressiveSharedParts.kt`、`DevlogDigestSheet.kt` 及全应用 `ModalBottomSheet`）**：
     - 在 `AirkeyExpressiveTheme` 全局提供 `LocalOverscrollFactory provides null`，彻底消除 Android 12–15 `StretchOverscroll` 在边缘触发渲染层切换导致的顿挫；
     - 新增 `rememberSheetSmoothNestedScroll()` 拦截 `onPostFling` 残余惯性（防止抽屉内部快速甩滑触顶/触底拉扯外层 `ModalBottomSheet` 拖拽状态机，静止慢拉仍可正常收起）并接入全部抽屉；
     - `DevlogDigestSheet` 改用 `LazyColumn` 懒加载并补齐 `2026-12-27 v4.19.0` 与 `2026-12-28 v4.20.0` 摘要；`ClinicalInboxQuickPickSheet` 与 `VisionAiRelaySheet` 缩略图横条改为 `LazyRow` 懒加载。
  3. **全端 AI 入口统一规则直达标签（`ExpressiveSharedParts.kt`、`BlockWorkspaceScreen.kt`、`KeyboardTabScreen.kt`、`InboxImageSheets.kt`）**：
     - 新增统一组件 `AiRuleDirectBadge`，在极简输入首页（规则①）、入院统一语音采集框（规则③）、日常病程 3 块口述框（规则⑦）、首程/评估/沟通卡片横幅（规则④/⑧）补齐可点击直达「AI 配置」对应规则的标注条，并在识图面板明确标注当前识图规则与回填目标。
  4. **混杂报告综合识图 + 连续连拍多源图片篮（最多 9 张）+「口述文字+报告图」一步发手机 AI 拆填（`InboxImageSheets.kt`、`ClinicalIntakeSheets.kt`、`SafStorageCoordinator.kt`、`AiPromptBuilder.kt`、`ExternalAiRelay.kt`、`ClinicalAiCoordinator.kt`、`LiteWorkspaceViewModel.kt`、`BlockWorkspaceScreen.kt`、`LiteWorkspaceDialogs.kt`、`LiteKeyboardActivity.kt`）**：
     - 合并原分立的化验单与影像超声识图预设为默认 **`综合检验/检查提取`**（同时兼容混杂多页的血检验、心电/超声/内镜/CT/MRI/病理与用药诊断），保留药盒/处方、精准 OCR、自定义；
     - 升级 `ClinicalInboxQuickPickSheet` 为「多源待选图片篮（最多 9 张）」：拍照后不关闭抽屉而是连续追加（可连拍多张），并可自由混选相册多图（上限提至 9 张）与电脑收件箱截图；`VisionAiRelaySheet` 同步增加 `+ 继续拍` / `+ 加相册`；
     - 入院统一语音采集框与日常病程 3 块口述框支持直接挂载多张报告图（支持仅挂图或口述+图片融合），点击手机 AI 接力时经 `ExternalAiRelayHelper.launchExternalAppWithImages()` 一次打包图片与完整 JSON 拆块规则发往手机 AI，复制 JSON 回复切回即一步填完各分块（纯文本 API 模式挂图时自动弹窗引导切手机 AI 一步带图拆填）；`PendingExternalAiRelay` 新增 `attachedImageIds` 持久化以支持重发。
  5. **临床 AI 提示词 v7 与评估/沟通规范模板升级（`ai_prompts.json`、`AiPolishStore.kt`、`clinical_templates.json`、`ClinicalTemplateCatalog.kt`、`ClinicalTemplateStore.kt`、`AiPromptBuilder.kt`）**：
     - 首程「鉴别诊断」维持每目标疾病 5–7 个点，新增单条字数硬约束 **1–2 句、约 45–80 字**并保留危重致命疾病红线；
     - 首程「病例特点」明确强制保留 **阴性 + 阳性完整简短版查体**（覆盖生命体征/SpO₂、头颈口唇颈静脉、双肺、心脏、腹部及双下肢，类似日常病程查体风格，异常前置替换、其余补全简短阴性）；
     - 对照心内科+国家病历规范为 `病情变化评估` 与 `术前/操作前评估` 配独立专属模板，完善四维评估子项与 4 大沟通模板（含患方具体提问/医师答复与文末双方签署栏）；新增 `AiPolishStore` 无损 `v6→v7` 迁移与 `ClinicalTemplateStore` `schemaVersion 4→5` 无损升级；补充 6 项 JVM 回归单测（Android 总单测增至 **14 组 112 项**）。
  6. **CI 踩坑与即时修复**：首次提交 `b672831` 固件、PC 与 `lint-lite` 全绿，仅 `AiPolishClientTest` 第 165 行旧单测仍断言旧文案 `"2–3行基本生命体征"`，于 Commit `b04a6b7` 更新断言为新版阴性+阳性完整查体规则后全绿。
- **云端 CI 验证与产物核验（三路全绿，待手机覆盖安装真机实测）**：
  - `Build Airkey Android APK`（Commit `b04a6b7`，Run `52219815088`）：**全绿**（`build-lite-apk` **2m11s** + 并行 `lint-lite` **1m01s** `0 errors`，**14 组 112 项** JVM 单测 + 固定 Release Keystore 正式签名全过），产出 `Airkey-Bidirectional-v4.20.0.apk`（`versionCode 40081`，7,422,405 B，单 `classes.dex`，SHA-256 `62b545341951510678e1df5c2d1ad5df65de667d69d3c6c4501f090c1d2176d3`，APK v2 固定证书一致 `0A:E9:A0:B0:...`，支持免卸载覆盖升级）；
  - `Build ESP32-S3-Zero Firmware`（Commit `b672831`，Run `52219224301`）：**一次全绿**（`host-unit-tests` **5s** + 双 Profile 全过），产出 `Airkey-FW-v4.20.0-zero_4mb-bidirectional_hid-merged.bin`（829,920 B，SHA-256 `7a428df69100743e812f947cf501c3093a59ad55d357e9df01d003ca7f1d7013`，功能与双板已刷 `v4.18.0` 100% 一致，免重刷）与 `Airkey-FW-v4.20.0-zero_4mb-keyboard_only-merged.bin`（815,072 B，SHA-256 `864beb320d7c737570e01c24972515dfd8f3ade4b380c236ca4f7fcda07d28c3`）；
  - `Verify PC Scripts`（Commit `b672831`，Run `52219224335`）：**一次全绿**（Ubuntu **5s** + Windows PowerShell 5.1 **22s**；本机 macOS `--macos-native` 实跑全过）；三端产物已拉回 `dist/` 完成 `shasum -a 256 -c` 校验 `OK`。

---

## 2026-12-27｜临床工作流全周期微重构、AI 提示词 v6、病情分级日常病程与出院检验检查自动汇总（Commits `e092a56` + `33985b9` / `v4.19.0`）

- **背景与临床痛点**：
  - 结合一线住院医生真实工作流（床旁纸质记录 + 语音转文字口述采集 → AI 格式化拆块 → 入院/首程逐框发往 HIS → 普通病人每 3 天、病重每 2 天、病危每天补日常病程 → 平时从 HIS 弹窗复制或拍照导入超声/内镜/检验单 → 出院诊疗经过需对照入院 vs 出院前复查血检验，并把影像/超声/内镜等全部非血检查写齐），经全链路代码与提示词审阅，合并原三阶段方案为一版正式发布 **`v4.19.0`（`versionCode 40080`）**（纯 Android 端升级，固件与 PC 脚本功能与 `v4.18.0` 100% 一致，两块已刷 `v4.18.0` 开发板免重刷）。
- **核心实现变更**：
  1. **架构微重构与数据模型 `schemaVersion 5→6`**：
     - 抽取 `ClinicalContextAssembler.kt`：统一承接病情分级（`PatientCareLevel`：普通 3 天 / 病重 2 天 / 病危 1 天 / 自定义 1–7 天）、病程到期计算（`CourseDueStatus`）、自然床号排序、确定性 64 位 FNV-1a 内容指纹发送态（`BlockSendStatus`）、`___`/`【待核对】` 占位符定位、出院辅助检查结构化汇总（`buildStructuredFindingsForDischarge`）、纳入 `OTHER` 栏目与字符预算控制、修正 `isPureRoutineNegativeHistory` 与 3 级 DDX 基线；
     - 抽取 `ClinicalAiCoordinator.kt`：完整接管全部单块/批量 AI、`DailyCourseSplit`、手机 AI 接力与识图回填、手改冲突保护与撤销，将 `LiteWorkspaceViewModel.kt` 由 **2,140 行瘦身至 505 行**；
     - `PatientNotesStore.kt` 升级 `schemaVersion = 6`（新增患者 `careLevel`/`courseIntervalDays`/`archived` 与分块 `lastSentAtMs`/`lastSentContentFingerprint`，新增 `flushAsync`、`markBlocksSent`、`applyParsedDailyCourseBlocks`、`appendToAdmissionCapture`、`appendToBlock`，覆盖拆块时按 AI 显式空值清空无阳性块，并在跨栏目迁移时清理历史残留元信息）；修复 `ClinicalTemplateStore` 同名科室冲突匹配及 `clinical_templates.json`「心率齐」→「心律齐」。
  2. **临床 AI 提示词 v6 与解析/传输容错升级（`ai_prompts.json`、`AiPolishStore.kt`、`AiPromptBuilder.kt`、`AiResultParser.kt`、`AiHttpTransport.kt`）**：
     - 全场景升级至 **v6**（附无损 `v5→v6` 自动迁移，绝不覆盖用户手改提示词）：融入床旁语音同音误识别/口语自纠规则与待核标 `【待核对】`、逐块微规则 `blockMicroRuleFor`、修复 `CASE_SUMMARY` 非空草稿路由与字数冲突、日常病程分析计划注入近期病程轴与病情分级、出院诊疗经过明确「**血检验对比入院首次 vs 出院前最近一次复查，影像/超声/内镜/心电/病理等非血检查 100% 全量纳入**」，动态提升 DDX/入院/首程/出院 `maxTokens` 并新增 `buildDailyCourseSplitPrompt` / `parseDailyCourseCapture`；
     - `AiResultParser.kt` 升级 `ParsedBlockResult` 保留显式空键、支持 JSON 尾逗号/未转义换行预修复及 `【主诉】`/`### 主诉` 标题二次兜底提取；`AiHttpTransport.kt` 新增 HTTP 400/422 去掉 `temperature` 干净重试与推理模型空 `content` 清晰提示。
  3. **全周期临床工作台、零权限多源识图入账与 HIS 逐框核对（`ClinicalIntakeSheets.kt`、`BlockWorkspaceScreen.kt`、`BlockEditorScreen.kt`、`PatientsTabScreen.kt`、`ExternalAiRelay*.kt`、`InboxImageSheets.kt`、`OutputSessionController.kt`）**：
     - **零权限拍照/相册/电脑收件箱直通识图回填**：新增 `ClinicalIntakeSheets.kt`（`TakePicture` + `GetMultipleContents("image/*")` + 电脑收件箱图文速选），扩充 5 组临床识图预设（新增「心电/超声/内镜/影像」与「药盒/处方/用药清单」），并打通 `VisionExtract` 定向回填当前编辑块或入院采集框；
     - **入院→首程无缝流转 & 病情分级日常病程**：入院拆块后自动显示「下一步：一键新建首次病程并 AI 生成」条；患者页新增在院/已出院归档切换、自然床号排序、顶部「今日待补病程」筛选、弹窗搜索与 1 键切病情分级；日常病程保持 **3 独立块**（`症状与体征` / `辅助检查` / `病情分析与诊疗计划`），新增 `+ 今日日常` 快捷按钮、展开态「一句话口述 · AI 拆填 3 块」以及编辑页「参考上次查体/计划」「汇总全部辅助检查」快捷导入；
     - **HIS 逐框发送状态与防错编辑**：`OutputSessionController` 新增真实发送完成回调精准更新 FNV-1a 指纹，工作台每块实时显示 `已发 ✓` / `改后未重发` / `未发` / `无阳性 · 免改 HIS`；编辑器改光标处原生内联粘贴、新增 `‹ 上一块 / 下一块 ›` 连续翻页、`___`/`【待核对】` 实时高亮跳转选中与发送前温和提醒；修复首页全部视角日期徽标。
  4. **回归测试与踩坑记录**：
     - 在 `AiPolishClientTest.kt`、`PatientNotesLogicTest.kt`、`ExternalAiRelayTest.kt` 补充 10 项回归单测（Android 总单测增至 **14 组 106 项**）；
     - 首次提交 `e092a56` 在 Android CI（Run `52131159383`）暴露 `BlockWorkspaceScreen.kt` 在 `LazyListScope` 内调用 `remember(patient.blocks)` 的 Compose 编译错误，于 Commit `33985b9` 将 `hasFirstCourse` 移出 `LazyColumn` 作用域后一次全绿。
- **云端 CI 验证与产物核验（三路全绿，待手机覆盖安装真机实测）**：
  - `Build Airkey Android APK`（Commit `33985b9`，Run `52131563995`）：**全绿**（`build-lite-apk` **2m57s** + 并行 `lint-lite` **3m30s** `0 errors`，**14 组 106 项** JVM 单测 + 固定 Release Keystore 正式签名全过），产出 `Airkey-Bidirectional-v4.19.0.apk`（`versionCode 40080`，7,369,381 B，单 `classes.dex`，SHA-256 `1e823ee904c399cff05a4f70dd8dc6125aed31beeb6c3ab9e5035522cc129993`，APK v2 固定证书核验一致 `0A:E9:A0:B0:...`，支持免卸载直接覆盖升级）；
  - `Build ESP32-S3-Zero Firmware`（Commit `e092a56`，Run `52131159347`）：**一次全绿**（`host-unit-tests` **4s** + `keyboard_only` **1m11s** + `bidirectional_hid` **1m06s**），产出 `Airkey-FW-v4.19.0-zero_4mb-bidirectional_hid-merged.bin`（829,920 B，SHA-256 `eba18d09597d98137a1a747b55f1079843c6e3edfd145758c8ec463a1af1b389`，功能与双板已刷 `v4.18.0` 100% 一致，免重刷）与 `Airkey-FW-v4.19.0-zero_4mb-keyboard_only-merged.bin`（815,072 B，SHA-256 `553fea2ce919a692e11044b80bb1411b585eccb3ee70bf9141ad8b32d595c320`）；
  - `Verify PC Scripts`（Commit `e092a56`，Run `52131159394`）：**一次全绿**（Ubuntu + Windows PowerShell 5.1 全过；`verify-macos-native` 按规则跳过并已于本机 macOS 实跑 `--macos-native` 全过）；三端产物已拉回 `dist/` 并完成 `shasum -a 256 -c` 校验 `OK`。

---

## 2026-12-25（续7）｜修正首次病程「鉴别诊断」为按每个目标疾病分大项分别展开 5–7 个鉴别疾病（Commit `86028ef` / `v4.18.1`）

- **用户实测纠偏**：
  - `v4.18.0` 误把医生在首程鉴别框输入的病名当作“待排除的备选鉴别疾病”；用户明确说明：医生输入的是**需要分别做鉴别诊断的目标疾病**（如输入 `扩张型心肌病、慢性心功能不全`），应按每个输入疾病分大项，分别为每个疾病列出 5–7 个需要与之鉴别的其他疾病。
- **核心实现变更（纯 Android 端，固件与 PC 脚本功能与 `v4.18.0` 100% 一致免重刷/免重换）**：
  - 更新 `ai_prompts.json`（`ddx_prompt` + `legacyV4` + `scenes[ddx]`）、`clinical_templates.json` 与 `AiPromptBuilder.kt`：明确医生输入的为目标疾病，按「一、关于『疾病A』的鉴别诊断」「二、关于『疾病B』的鉴别诊断」分大项，分别为每个目标疾病列出 **5–7 个**最需要与之鉴别的其他疾病（未填写时按【初步诊断】主要疾病分别展开），每条写透支持/不支持与下一步措施并严守危重病不凭单一阴性排除红线；API `maxTokens` 扩至 `2400` 防截断；
  - `AiPolishStore.kt` 新增 v4→v5 无损自动迁移（已装 `v4.18.0` 未手改用户升级即自动更新 `ddx_prompt`）；更新 `AiPolishClientTest.kt` 用「扩张型心肌病、慢性心功能不全」验证新提示词与 v4→v5 迁移，经 `bump_version.py patch` 递增至 **`v4.18.1`（`versionCode 40079`）**。
- **云端 CI 验证与产物核验（三路一次全绿）**：
  - `Build Airkey Android APK`（Run `51792427948`）：**一次全绿**（`build-lite-apk` **2m02s** + 并行 `lint-lite` **2m38s**，**14 组 97 项** JVM 单测 + 固定 Release Keystore 签名全过），产出 `Airkey-Bidirectional-v4.18.1.apk`（7,187,697 B，单 `classes.dex`，SHA-256 `a12470f80e065ca20e6e127fe8e20a25d9b16d59143b6342d76cf0decd4a0c53`，APK v2 固定证书核验一致支持无缝覆盖升级）；
  - `Build ESP32-S3-Zero Firmware`（Run `51792427992`）与 `Verify PC Scripts`（Run `51792427969`）：均**一次全绿**（仅版本同步，双板免重刷，产物已拉回 `dist/` 并完成 `shasum -a 256 -c` 校验 `OK`）。

---

## 2026-12-25（续6）｜USB↔BLE 流水线传图提速、收件箱重构批量删除、工作台清爽化与临床 AI 提示词全面升级（Commits `a75110f` + `74d35ff` / `v4.18.0`）

- **背景与真机反馈（一次性解决 7 项一线痛点）**：
  1. 收件箱历史记录卡片把时间、尺寸、操作胶囊与删除按钮全塞在顶部同一行，在常规手机宽度下删除按钮被挤出屏幕边界且最新卡片缺删除按钮、多选模式不支持图文全选与批量删除；
  2. `v4.17.1` 实测 150 KB 截图传至手机已提速至 ~2s，用户希望进一步榨干免驱 HID+BLE 速度潜力（选择方案 2B：固件 + PC 流水线深度优化）；
  3. 医院 HIS 入院记录已内置常规阴性模板（既往史/个人史/婚育史/家族史/体格检查），此前 AI 自动补全成段“否认……”反而干扰粘贴；初步诊断只需要干净编号列表（不要标题前缀或空“入院诊断：”行）；
  4. 4 Tab 临床工作台输入页底部的电脑剪贴板大卡片占地过大，统一放收件箱即可（极简 3 Tab 模式保留）；
  5. 鉴别诊断受旧版 `3–5种 / 200–280字` 死限束缚，转发外部 AI 时无法按医生自填病名逐一写透；同时需结合心血管内科住院病历规范与国家《病历书写基本规范》系统升级全套 AI 提示词与质控提醒。
- **核心实现变更（三端联动升级至 `v4.18.0` / `versionCode 40078`，建议重刷双向固件开启流式流水线）**：
  1. **ESP32 固件 + PC 端 USB↔BLE 真流水线边收边发（`protocol_core.{h,c}`、`test_protocol_core.c`、`raw_hid_clip.c`、`Airkey_Clipboard_{Win,Mac}`）**：
     - `0xCA START` 帧复用空闲 `Byte 8..11` 携带可选预置 CRC（Magic `'C','R'` + uint16 LE，`airkey_clip_decode_usb_start_crc()` 附 C99 ASan/UBSan 单测，100% 向前/向后兼容旧脚本与旧固件）；
     - 新固件在极速 Notify 模式下进入 `CLIP_STATE_STREAMING`，USB 写入 PSRAM 与 `clip_tx_task` 推送 BLE `0x1237` 并发重叠执行，尾包严格等待 `END` 且全量 CRC-16 校核一致后才发出（绝不将损坏数据确认给手机）；移除 Notify 成功后固定 `vTaskDelay(1)`（每 8 包 `taskYIELD()`，仅遇 `ENOMEM/EBUSY` 才退避 2ms）；
     - Windows 新增可复用 Overlapped 写器 `H.Wr` 消除 2,650 次每帧缓冲/内核事件分配，自动发图防抖缩至 `200ms`；Win/Mac 图片编码优先在 `1600/q76 → 1600/q70 → 1440/q72` 下压进 **单卷 ≤118 KB**（消除 150 KB 拆 2 卷停等，超密大图自动复用 `1600/q70` 走 2–6 卷高清）；
  2. **收件箱卡片重构与图文通选批量删除 + 工作台清爽化（`InboxTabScreen.kt`、`PcClipboardStore.kt`、`BlockWorkspaceScreen.kt`、`LiteKeyboardActivity.kt`）**：
     - 收件箱最新卡片与历史卡片统一为「顶行元信息 + 右上角固定删除按钮（绝不被挤压）+ 中区预览 + 独立底行动作按钮（单行永不折行）」；
     - 顶部「多选」升级为图文通选（长按任意文字或图片进入），支持「全选/全不选」「批量删除（确认弹窗 + `PcClipboardStore.deleteItems()` 单次原子写盘清理图片）」与所选含图时的「AI 识图」；
     - 仅移除 4 Tab 临床分块工作台输入页底部的 `SharedClipboardMiniCard`，完整保留 3 Tab 极简快速输入模式底部的剪贴板卡片。
  3. **临床 AI 提示词与质控提醒全面升级（`ai_prompts.json`、`AiPolishStore.kt`、`AiPromptBuilder.kt`、`AiResultParser.kt`、`AiPolishClient.kt`、`ExternalAiRelay.kt`、`ClinicalQualityGuard.kt`、`clinical_templates.json`、`InboxImageSheets.kt`）**：
     - 入院既往/个人/婚育/家族/体格检查全面切换为 **HIS 增量阳性模式**（AI 拆解与单块润色仅喂阳性采集要点、不再塞否认长模板，无阳性直接输出 `""`）；现病史末尾「一般情况」与首次病程「病例特点」2–3 行查体概括保持自动补全；
     - 入院与首程「初步诊断」限定纯编号列表，并在 `AiResultParser.cleanPrelimDxOutput()` 中自动剥离多余的 `初步诊断：` / 空 `入院诊断：` 行（API 直连与手机 AI 接力双路径生效）；
     - 首程「鉴别诊断」升级为 **方案 6A**：解除 `3–5种 / 200–280字` 死限、扩展 `maxTokens` 至 `1800`，100% 覆盖医生输入的每一个拟鉴别疾病（未填则选 5–7 种核心疾病）逐病写透支持/不支持与下一步措施；
     - 全 9 场景提示词、质控提醒 `ClinicalQualityGuard` 与化验单识图预设融入心血管内科住院病历与国家《病历书写基本规范》核心红线（脱敏无机构名：房颤心率/脉率分测与脉搏短绌、杂音禁把超声当听诊、危重病禁凭单一阴性下排除定论、入院后结果不倒写院前、沟通必含患方提问答复与拒查全要素、识图模糊标 `【模糊待核】`），经 `AiPolishStore` v3→v4 无损自动迁移（绝不覆盖手改提示词）；新增 5 组临床 AI 回归单测并递增至 **`v4.18.0`（`versionCode 40078`）**。
- **云端 CI 验证与产物核验（三路全绿，待重刷 `v4.18.0` 双向固件与覆盖装包实机复测）**：
  - `Verify PC Scripts`（Commit `a75110f`，Run `51787193515`）：**19 秒一次全绿**（Ubuntu **5s** + Windows PowerShell 5.1 **19s**；`verify-macos-native` 按新规则跳过并已于本机 macOS 实跑 `--macos-native` 全过）；
  - `Build ESP32-S3-Zero Firmware`（Commit `a75110f`，Run `51787193406`）：**一次全绿**（`host-unit-tests` **6s** + `keyboard_only` **1m05s** / `bidirectional_hid` **1m16s**），产出 `Airkey-FW-v4.18.0-zero_4mb-bidirectional_hid-merged.bin`（829,920 B，SHA-256 `743d5365c7dbb7ecdc8c2efc6d7a94fda4976452adf7d0128409c1e16c5c226b`）与 `Airkey-FW-v4.18.0-zero_4mb-keyboard_only-merged.bin`（815,072 B，SHA-256 `2534096a219c7894dac762bc9488be34f3349c4f2137540b5579d7a847282f85`）；
  - `Build Airkey Android APK`（Commit `74d35ff`，Run `51787589305`；首跑捕获 `InboxTabScreen.kt` 弹窗参数 `dangerConfirm` 笔误并单行修复）：**全绿**（`build-lite-apk` **2m25s** + 并行 `lint-lite` **3m25s**，**14 组 96 项** JVM 单测 + 固定 Release Keystore 签名全过），产出 `Airkey-Bidirectional-v4.18.0.apk`（`versionCode 40078`，7,170,953 B，单 `classes.dex`，SHA-256 `cd9154367ee754af0a8b59ea6c468d7d6bcf0c5c0b2ed0f88a74babf98310895`，APK v2 固定证书一致支持无缝覆盖升级）；三端产物已拉回 `dist/` 完成 `shasum -a 256 -c` 校验 `OK`。
- **双板实机烧录与校验记录（2026-12-25 晚）**：
  - 通过 `./scripts/flash_zero.sh` 在 macOS 上对两块标准版 Waveshare ESP32-S3-Zero（**`Airkey-B156`** 与 **`Airkey-C07E`**，Embedded Flash 4MB / Embedded PSRAM 2MB，revision `v0.2`）全部完成 `Airkey-FW-v4.18.0-zero_4mb-bidirectional_hid-merged.bin` 实机烧录（4.1s / 4.0s 写入 829,920 B）与 `verify_flash` 全量回读校验通过（两块均 `-- verify OK (digest matched)`）；拔插 USB 退出下载模式后的 `v4.18.0` 流式传图提速、收件箱批量删除与新版临床 AI 端到端联调待实测。

---

## 2026-12-25（续5）｜Windows `Win+Shift+S` 截完区域自动发往手机与四道防误发护栏（Commit `26a74de` / `v4.17.1`）

- **背景与目标**：
  - 用户希望在 Windows 上使用 **`Win + Shift + S`** 框选截图后直接自动发往手机收件箱，无需再按 `Ctrl+Alt+C` 快捷键或点击托盘 `Send Clipboard`，同时不破坏日常办公复制体验与精简体积。
- **核心实现变更（`tools/windows/Airkey_Clipboard_Win.bat` + `scripts/test_pc_scripts.ps1` + 离线资产同步，固件与 `v4.17.0` 功能完全一致免重刷）**：
  1. **系统剪贴板零轮询监听**：在托盘隐形窗体接入 Win32 `AddClipboardFormatListener` / `RemoveClipboardFormatListener` 监听 `WM_CLIPBOARDUPDATE (0x031D)`（平时 0% CPU 占用），启动时同步记录初始剪贴板序号防启动误发；
  2. **四道防误发护栏**：
     - **`H.IsPureSnip()` 纯截图过滤**：自动排除纯文本、资源管理器文件列表以及浏览器/Word 复制图片时附带的 `HTML Format` / `Rich Text Format`，精准响应 `Win+Shift+S` / `PrintScreen` / 微信 / QQ 纯截图（手动 `Ctrl+Alt+C` 与 `Send Clipboard` 不受限制）；
     - **400ms 防抖 + 双重去重**：WinForms `Timer` 400ms 防抖合并截图工具多次剪贴板更新，叠加剪贴板序号与 `H.ImgSig()` 15 秒像素采样指纹去重（手动触发发送后同步刷新 `lseq`/`lsig` 杜绝二次重复发送）；
     - **离线静默不打扰**：手机未连蓝牙 / ESP32 未插时静默跳过并仅更新托盘 `Status:`，不弹报错气泡；
     - **托盘一键开关**：右键菜单新增默认勾选的 **`Auto Img ON / OFF`** 开关，可随时一键停用。
  3. **体积控制与回归单测**：`Airkey_Clipboard_Win.bat` 精炼控制在 **322 行 / 28.8 KB**，`Deploy_Airkey_Win.bat` 离线载荷 77 行 / 15,357 字符（仍小于 `v4.16.1` 的 79 行 / 15,602 字符）；`scripts/test_pc_scripts.ps1` 补齐 `IsPureSnip`（纯 PNG 通过、HTML+PNG 与纯文本拦截）与 `ImgSig` 回归单测，经 `bump_version.py patch` 递增至 **`v4.17.1`（`versionCode 40077`）**。
- **云端 CI 验证与产物核验（三路一次全绿，总耗时 2m18s，待 Windows 真机实测）**：
  - `Verify PC Scripts`（Commit `26a74de`，Run `51770271557`）：**21 秒一次全绿**（Ubuntu **9s** + Windows PowerShell 5.1 **21s**，实跑通过 `IsPureSnip`、`ImgSig`、`Win+Shift+S` 纯 `PNG` & 32 位 `BI_BITFIELDS` `CF_DIB` 与 `1600×800` 智能快传单测；`verify-macos-native` 按新规则跳过并已于本机 macOS 通过 `--macos-native`）；
  - `Build Airkey Android APK`（Commit `26a74de`，Run `51770271554`）：**一次全绿**（`build-lite-apk` **1m55s** + 并行 `lint-lite` **2m04s**，14 组 91 项单测 + 固定 Release Keystore 签名全过），产出 `Airkey-Bidirectional-v4.17.1.apk`（`versionCode 40077`，7,167,785 B，SHA-256 `22773d56180c15b8762a877f6326445a3ee422e105f1200ea6f3344f763f740c`，APK v2 固定证书一致支持无缝覆盖升级）；
  - `Build ESP32-S3-Zero Firmware`（Commit `26a74de`，Run `51770271593`）：**一次全绿**（`host-unit-tests` **6s** + `bidirectional_hid` **1m06s** / `keyboard_only` **1m21s**，与 `v4.17.0` 固件功能一致），产出 `Airkey-FW-v4.17.1-zero_4mb-bidirectional_hid-merged.bin`（SHA-256 `9431ffe3b35dc252f549f33367bf03dd4b582b099e9836ce7a9e1b61e21573fa`）与 `Airkey-FW-v4.17.1-zero_4mb-keyboard_only-merged.bin`（SHA-256 `91b3ce5670c3e60b7bb565ee3fc44a25a919280a64795b2ab51ecfb40c4edd14`）；三端产物已拉回 `dist/` 完成 `shasum -a 256 -c` 校验 `OK`。
- **实机烧录与校验记录（2026-12-25 晚）**：
  - 通过 `./scripts/flash_zero.sh` 在 macOS 上对开发板 **`Airkey-B156`**（标准版 `ESP32-S3FH4R2`，Embedded Flash 4MB / Embedded PSRAM 2MB，revision `v0.2`）完成 `Airkey-FW-v4.17.1-zero_4mb-bidirectional_hid-merged.bin` 实机烧录（4.1s 写入 827,824 B）与 `verify_flash` 全量回读校验（`-- verify OK (digest matched)`）；设备手动进入下载模式后 RTS 复位仍停留在 USB-Serial/JTAG 口，需拔插一次 USB 或按板载 `RESET` 键切入正常 HID 运行态。另一块开发板 `Airkey-C07E` 暂未补刷，`v4.17.1` BLE 2M PHY 极速传图与 `Win+Shift+S` 自动发图端到端联调待实测。

---

## 2026-12-25（续4）｜电脑传图 BLE 5.0 2M PHY + 极速流式 Notify 全链路提速与 Windows 剪贴板脚本大幅瘦身（Commit `080feaf` / `v4.17.0`）

- **背景与目标**：
  - 结合用户反馈「电脑传图至手机速度偏慢」与「尽量精简离线剪贴板助手脚本，同时保持 Windows 离线部署默认 7 档稳健不提档」，在用户同意重刷一次开发板固件的前提下，执行全链路端到端传图提速 + Windows/macOS 脚本精简，递增至 **`v4.17.0`（`versionCode 40076`）**。
- **核心实现变更（三端联动升级，建议重刷开发板双向固件以开启满速通道）**：
  1. **ESP32-S3-Zero 双向固件 BLE 5.0 2M PHY + 251B DLE + 极速流式 Notify（`firmware/sdkconfig.bidirectional_hid.defaults`、`ble_gatt.c`、`raw_hid_clip.c`）**：
     - 双向 Profile 扩容 NimBLE 缓冲池（`MSYS_2` 24×520B、`ACL_BUF_COUNT=32`），单包 505B 剪贴板分片免链式分配；
     - `BLE_GAP_EVENT_CONNECT` 主动发起 **BLE 5.0 2M PHY**（`ble_gap_set_prefered_le_phy`）+ **251B DLE**（`ble_gap_set_data_len`）+ **7.5–15ms 低延迟连接间隔**（`ble_gap_update_params`），并补充 `MTU` / `PHY_UPDATE_COMPLETE` 日志；
     - `clip_ble_send_packet()` 解除旧版 Notify 每包写死的 `15ms` 限速，改为依赖 NimBLE ACL/mbuf 真实背压（`ENOMEM`/`EBUSY` 4ms 退避至多 50 次）+ `1ms` 轻量让权（尾包留 `4ms` 排空），彻底打破此前 Indicate 停等模式 ~12–18 KB/s 的速率瓶颈。
  2. **Android 端同步切为极速 Notify + 请求 2M PHY（`BoardBleManager.kt`）**：
     - `0x1237` CCCD 订阅（连接初始订阅 + 设置页运行时开关两处）改为 **优先 `ENABLE_NOTIFICATION_VALUE`**（兼容 Indicate 回退，同时向下兼容尚未重刷的 `v4.15.0` 开发板）；
     - `onConnectionStateChange` 连接成功即双向调用 `callbackGatt.setPreferredPhy(PHY_LE_2M_MASK, PHY_LE_2M_MASK, PHY_OPTION_NO_PREFERRED)`；
     - 严格遵守用户要求，保持 `OutputSessionController.kt` Windows 离线脚本默认 **7 档无滚键**不变。
  3. **Windows / macOS 剪贴板助手大幅精简 + 智能快传高清图梯级（`Airkey_Clipboard_Win.bat`、`Airkey_Clipboard_Mac.command` + 4 份 Deploy-V3 离线资产）**：
     - 合并 Win/Mac 文字与图片发送的公共 `PING`/租约握手，合并 Win `CopySend`/`SendNow` 为统一 `Trig(bool doCopy)`，去除与 Win32 `OpenClipboard` 重叠的 WinForms `IDataObject` 双套读图逻辑与冗余 `HI` 结构体/长文案，**100% 保留** Win32 `PNG` / `CF_DIB (BI_BITFIELDS)` / `CF_BITMAP` + `Clipboard.GetImage()` + 单张图片文件四层 `Win+Shift+S` 读取、新版自动接管旧托盘、托盘实时 `Status:` 诊断与 `Win+V` 隐私标记；
     - `Airkey_Clipboard_Win.bat` 源码由 **437 行 / 30.6 KB → 295 行 / 26.0 KB**（净减 **142 行 / -32%**），`Deploy_Airkey_Win.bat` 离线打字载荷由 **15,602 字符（79 行）→ 14,460 字符（73 行，净减 1,142 字符）**；
     - Win/Mac 图片默认编码升级为智能快传高清梯级：局部小图（≤1600px）保持原尺寸 `q78` 零缩放，全屏大图优先 `1600px/q78`（目标 ≤240 KiB，1–2 卷，大幅压缩传输字节且保持 1080p 手机与 AI OCR 清晰度），自动适配至 `1600/q70 → 1440/q68 → 1280/q62 → 1024/q54`。
  4. **单测与版本同步**：同步更新 `scripts/test_pc_scripts.{py,ps1}` 2400×1200 自适应缩放校验与 `devlog_digests.json`，经 `bump_version.py minor` 递增至 **`v4.17.0`（`versionCode 40076`）**。
- **云端 CI 验证与产物核验（三路一次全绿，待重刷开发板实机实测）**：
  - `Build ESP32-S3-Zero Firmware`（Commit `080feaf`，Run `51765827893`）：**一次全绿**（`host-unit-tests` **5s** + `bidirectional_hid` **1m26s** / `keyboard_only` **1m11s**），产出 `Airkey-FW-v4.17.0-zero_4mb-bidirectional_hid-merged.bin`（827,824 B，SHA-256 `12e9c7044be855c7fa9dcfdb65c5cdb89b56397e30483cd85387d95a65b13c22`）与 `Airkey-FW-v4.17.0-zero_4mb-keyboard_only-merged.bin`（815,072 B，SHA-256 `c140c6b4a742d57d6386db5490c0db315e578d3bb10515c27721969c40584fe0`）；
  - `Build Airkey Android APK`（Commit `080feaf`，Run `51765827854`）：**一次全绿**（`build-lite-apk` **3m20s** + 并行 `lint-lite` **2m16s**，14 组 91 项单测 + 固定 Release Keystore 正式签名全过），产出 `Airkey-Bidirectional-v4.17.0.apk`（`versionCode 40076`，7,167,105 B，SHA-256 `a7db173e8d211653ca596ae208962f39b09ca36364005c69d232c8bc3fc12556`，APK v2 固定证书一致支持无缝覆盖升级）；
  - `Verify PC Scripts`（Commit `080feaf`，Run `51765827806`）：**16 秒一次全绿**（Ubuntu **7s** + Windows PowerShell 5.1 **16s**，实跑通过精简版 295 行 `Airkey_Clipboard_Win.bat`、`Win+Shift+S` 纯 `PNG` 剪贴板 & 32 位 `BI_BITFIELDS` `CF_DIB` & `1600×800` 智能快传回归单测；`verify-macos-native` 按新规则跳过并已于本机 macOS 通过 `--macos-native`）；三端产物已拉回 `dist/` 完成 `shasum -a 256 -c` 校验 `OK`。

---

## 2026-12-25（续3）｜Windows `Win+Shift+S` 五层截图读取加固、旧托盘实例自动接管与托盘状态诊断（Commit `27a3cfe` / `v4.16.1`）

- **真机实测问题反馈与根因**：
  - 用户在 Windows 上实测 `Win+Shift+S` 截图后，`Win+V` 剪贴板历史显示为空，但 Word 中可直接粘贴出图片；点托盘 `Send Clipboard` 手机未收到，按 `Ctrl+Alt+C` 也没反应。
  - 逐层排查定位 3 项根因：
    1. **`.NET WinForms Clipboard.GetImage()` 对 `Win+Shift+S` 截图存在兼容缺口**：Windows 截图工具常写入 `PNG` 注册格式、32 位 `CF_DIB (BI_BITFIELDS)` 或 `CF_DIBV5`（>4 MB 时 `Win+V` 会自动忽略，但 Word 会直接读取），旧版 `GetClipImg()` 仅调 `Clipboard.GetImage()` 且异常被静默吞掉返回 `null`；
    2. **旧托盘脚本静默占位**：若右下角仍运行着旧版 `Airkey_Clipboard_Win.bat`，双击新版会因 `Local\AirkeyClipboardTrayMutex` 已存在而静默 `exit 0`，导致实际触发的仍是无传图能力的老版本；
    3. **系统通知关闭时无可视化诊断 + 管理员窗口 UIPI 误拦截**：Windows 勿扰模式下 `ShowBalloonTip` 不可见且托盘菜单缺少状态行；前台为管理员窗口时 `Ctrl+Alt+C` 遇 UIPI 拦截 `Ctrl+C` 即提前返回，未能直接发走剪贴板里已有的截图。
- **核心实现变更（`tools/windows/Airkey_Clipboard_Win.bat` + `scripts/test_pc_scripts.ps1` + 4 份 Deploy-V3 资产同步，ESP32 固件功能/协议零改动免重刷）**：
  1. **五层截图读取链**：新增 Win32 原生 `OpenClipboard` / `GetClipboardData` 读取（`PNG` / `image/png` → `CF_DIB (8)` 完整构造 14B `BITMAPFILEHEADER` 与 32 位 `BI_BITFIELDS` 12B / `BI_ALPHABITFIELDS` 16B 掩码 → `CF_BITMAP (2)` `Image.FromHbitmap` → `CF_DIBV5 (17)`），随后回退 WinForms `IDataObject` 流（`PNG`/`image/png`/`JFIF`/`image/jpeg`/`Dib`）、`Clipboard.GetImage()` 与单张图片文件（扩展支持 `.gif/.tif/.tiff`）；统一克隆为脱离句柄的 `24bppRgb` 白底位图，且避免仅含空白字符的文本掩盖图片；
  2. **自动接管旧托盘实例**：新增命名事件 `Local\AirkeyClipboardStopEvt`，双击新版自动发信号优雅关闭旧 `v4.16.1`+ 托盘实例并无缝接管；若遇到不监听该事件的更老版本（`<= v4.16.0`）仍占锁，明确弹出 `MessageBox` 提醒先右键旧托盘图标 `Exit` 再重开；
  3. **托盘实时状态与 UIPI 兜底**：托盘菜单新增只读 `Status:` 状态行并同步刷新悬停提示（`Empty` 时输出 Win32 格式编号 `cf:...` 便于秒定原因）；`Ctrl+Alt+C` 遇管理员窗口 UIPI 拦截时若剪贴板已有截图/文字仍直接发送；
  4. **回归单测与版本同步**：在 `scripts/test_pc_scripts.ps1` 新增 32 位 `BI_BITFIELDS` `CF_DIB` 解码单测与纯 `PNG` 剪贴板（无 `CF_BITMAP`）STA 读取单测，经 `bump_version.py patch` 递增至 **`v4.16.1`（`versionCode 40075`）**并同步重打 `Deploy_Airkey_Win.bat`（105 行，纯 ASCII + CRLF）。
- **云端 CI 验证与产物核验（三路一次全绿，总耗时 2m45s，待 Windows 真机复测）**：
  - `Verify PC Scripts`（Commit `27a3cfe`，Run `51757198178`）：**16 秒一次全绿**（Ubuntu **5s** + Windows PowerShell 5.1 **16s**，实跑通过 `Win+Shift+S` 纯 `PNG` 剪贴板与 32 位 `BI_BITFIELDS` `CF_DIB` 单测；`verify-macos-native` 按新规则跳过并已于本机 macOS 通过 `--macos-native`）；
  - `Build Airkey Android APK`（Commit `27a3cfe`，Run `51757198177`）：**一次全绿**（`build-lite-apk` **1m33s** + 并行 `lint-lite` **2m16s**，14 组 91 项单测 + 固定 Release Keystore 签名全过），产出 `Airkey-Bidirectional-v4.16.1.apk`（`versionCode 40075`，7,167,989 B，SHA-256 `546c55773878f0240388499920ad3911b32697613ead19a212e82a5057b0ca5f`，APK v2 固定证书一致支持无缝覆盖升级）；
  - `Build ESP32-S3-Zero Firmware`（Commit `27a3cfe`，Run `51757198197`）：**一次全绿**（`host-unit-tests` **7s** + `bidirectional_hid` **1m06s** / `keyboard_only` **1m04s**，仅版本号同步为 `4.16.1`，免重刷已刷 `v4.15.0` 开发板），产出 `Airkey-FW-v4.16.1-zero_4mb-bidirectional_hid-merged.bin`（SHA-256 `e7521a8d91a0de726ff5b0f3c7604ab84d33c4e96a2212debe185e75f6d187eb`）与 `Airkey-FW-v4.16.1-zero_4mb-keyboard_only-merged.bin`（SHA-256 `3fb3212a3835e5073f3350e04370dc40ec1edbc02a882725598e7cb7e73b4245`）；三端产物已拉回 `dist/` 完成 `shasum -a 256 -c` 校验 `OK`。

---

## 2026-12-25（续2）｜电脑剪贴板高清图片智能自动分卷回传（免改固件）与收件箱多图联动手机 AI 识图（Commit `4736e26` / `v4.16.0`）

- **背景与目标**：
  - 用户希望把电脑剪贴板里的图片（如检验报告/检查截图或复制的图片文件）也能顺畅传到手机上，且采用 **“智能自动分卷：默认高清且快传、免手动选画质”** 体验，并直接打通手机 AI App 接力，支持单张或多选多张图片执行识图转文字、检验提取或自定义提示词；同时要求**不改动已刷机两块 ESP32-S3-Zero（`v4.15.0`）固件逻辑与协议**，免重刷开发板。
- **核心实现变更（PC 剪贴板助手 + Android 端，固件仅同步版本号 `4.16.0`、协议与功能零改动）**：
  1. **零固件改动 `AKIMG` 智能多卷二进制协议（`ClipboardImageCodec.kt`、`ClipboardImageCodecTest.kt`）**：
     - 透明复用已烧录 `v4.15.0` 固件的 128 KiB PSRAM Raw HID V2 → BLE `0x1237` 通道（固件对 `flags=0` 载荷按不透明字节转发并做单卷 CRC-16 校验）。因合法 UTF-8 文本首字节绝不可能是 `0xFF`，上层在每卷封装 18 字节固定帧头 `\xffAKIMG\x01` + `imgId(2B)` + `partIdx(1B)` + `partCount(1..6, 1B)` + `width(2B)` + `height(2B)` + `totalLen(4B)` + `totalCrc16(2B)` + JPEG 分片（每卷有效载荷 ≤`120 KiB`，总图最高 ~`720 KiB`）；
     - `ImagePartAssembler` 支持乱序到达、重复卷去重、60 秒超时自清理，以及拼接后整图 CRC-16 与 JPEG SOI/EOI 双重校验。
  2. **Windows / macOS 双向剪贴板助手零依赖高清自适应编码与自动分卷（`Airkey_Clipboard_Win.bat`、`Airkey_Clipboard_Mac.command` + 重打 4 份 Deploy-V3 资产）**：
     - 保持零画质开关、零第三方依赖：触发 `Ctrl+Alt+C` / `Control+Option+C` 或托盘/终端发送时自动判断剪贴板是文字还是图片（同时支持截图位图与单张常见图片文件复制）；
     - Windows 通过 .NET 内置 `System.Drawing` 白底双三次缩放，macOS 通过原生 `AppKit NSPasteboard`（`public.png` / `public.tiff` / `public.jpeg` / `NSFilenamesPboardType`）+ `/usr/bin/sips`，统一按 `2048/q86 → 2048/q78 → 1600/q75 → 1440/q68 → 1280/q60 → 1024/q52` 清晰度梯级择优压缩至 1–6 卷并在传输中自动 `Hello(90/60)` 续租；
     - 同步通过 `gen_android_bootstrap_assets.py` 重生成 4 份 Deploy-V3 资产（`Deploy_Airkey_Win.bat` 92 行 / `Deploy_Airkey_Mac.command` 75 行，总计 278 行）。
  3. **Android 零存储权限图片接收、预览与多选 AI 识图闭环（`file_paths.xml`、`AndroidManifest.xml`、`ClipboardImageHelper.kt`、`ClipboardCodecV2.kt`、`PcClipboardStore.kt`、`ClipboardIntentCoordinator.kt`、`ExternalAiRelay.kt`、`AirkeyIcons.kt`、`InboxImageSheets.kt`、`InboxTabScreen.kt`、`ExternalAiRelaySheets.kt`、`ExpressiveComponents.kt`、`LiteWorkspaceViewModel.kt`、`LiteWorkspaceDialogs.kt`、`LiteKeyboardActivity.kt`）**：
     - **零外部存储权限闭环**：新增 `FileProvider`（`clipboard_images/`）与 `<queries>` `image/*` 声明；`PcClipboardStore` 扩展图片元数据与独立 `12 MiB` 图片磁盘总预算（与 2 MiB 文本预算隔离），图片正文走 `AtomicFile` 原子落盘并自动清理孤儿 `.jpg`，通知与前台/后台均支持图片提醒与跳转详情；
     - **高清预览与收件箱多选**：新增第 71 枚内联矢量图标 `AirkeyIcons.Image`；收件箱卡片与极简/工作台迷你卡片直接展示图片缩略图、分辨率/大小与多卷接收进度条；点开 `InboxImageDetailSheet` 支持双指缩放/双击还原、复制图片 URI、零权限保存至系统相册 `Pictures/Airkey`（Android 10+ `MediaStore`，Android 9 自动回退系统分享）、分享原图与「AI 识图」；顶部新增「多选识图」并支持长按图片卡片按点击顺序标号（`1, 2, 3…`）排序多选；
     - **多图联动手机 AI 识图与一键回发**：新增 `ExternalAiRelayTarget.VisionExtract(imageCount, imageIds)` 与持久化记忆的自定义识图提示词；`VisionAiRelaySheet` 展示有序已选图片预览条、3 组快捷预设（**精准 OCR 转文字 / 提取检验检查异常值 / 自定义提示词**）与手机 AI App 2×2 面板（ChatGPT / Gemini / DeepSeek App / 豆包 + 系统分享），发往外部 AI 时同时携带 1~N 张图片 `FileProvider` URI（`ACTION_SEND` / `ACTION_SEND_MULTIPLE` + `ClipData` 授读权限）并写入提示词到剪贴板兜底；复制或分享 AI 识图结果回到 Airkey 时，回传预览弹框新增 **「直接发送到电脑」** 与 **「存为患者新块」**（并保留「填入输入框」）。
  4. **单测与版本同步**：通过 `python3 scripts/bump_version.py minor` 统一三端版本至 **`v4.16.0`（`versionCode 40074`）**，新增 `ClipboardImageCodecTest.kt`（4 项）、扩充 `ExternalAiRelayTest.kt`（VisionExtract 序列化测试）与 `AirkeyIconsTest.kt`（71 枚图标视口校验），并在 `scripts/test_pc_scripts.py` / `scripts/test_pc_scripts.ps1` 补齐 Win `System.Drawing` 与 Mac `sips` 2400→2048px 高清缩放及 `AKIMG` 多卷回归测试；Android 单测增至 **14 组 91 项**。
- **云端 CI 验证与 CI 提速优化（三路全绿，待真机实测）**：
  - `Build Airkey Android APK`（Commit `4736e26`，Run `51753364359`）：**一次全绿**（`build-lite-apk` **2m14s** + 并行 `lint-lite` **3m25s**，14 组 91 项单测 + APK 全资产门禁 + R8 mapping 归档 + 固定 Release Keystore 正式签名全过），产出 `Airkey-Bidirectional-v4.16.0.apk`（`versionCode 40074`，7,166,085 B，单 `classes.dex`，SHA-256 `b3e5f8e70a72a52d1c5d4dc6cd6c09368e0d7004b130c34f4f0856643d38271d`，APK v2 证书指纹实测与固定签名 `v4.15.3` 一致，支持免卸载直接覆盖升级）；
  - `Build ESP32-S3-Zero Firmware`（Commit `4736e26` Run `51753364406` / `main` Run `51755180975`）：**一次全绿**（`host-unit-tests` **6–10s** + `bidirectional_hid` **1m10s** / `keyboard_only` **1m16s**，仅版本号同步为 `4.16.0`，已刷 `v4.15.0` 开发板免重刷），产出 `Airkey-FW-v4.16.0-zero_4mb-bidirectional_hid-merged.bin`（827,248 B，SHA-256 `07bd1e24e929790a62a80d8abaac27c92d270e500f370c2812b7565543b051e6`）与 `Airkey-FW-v4.16.0-zero_4mb-keyboard_only-merged.bin`（815,072 B，SHA-256 `3ce6c40e7087cef7e084aed8e4903c34825a588ec639fc5e5c152f1fcbb89b00`）；
  - `Verify PC Scripts`（`main` 合并 Run `51755180999`）：**三平台全绿**（Ubuntu **5s** + Windows PowerShell 5.1 含 C# `System.Drawing` 2400→2048px 自适应 JPEG + `AKIMG` 多卷测试 **20s** + `macos-15` 原生 `sips` **9s**）；三端产物已拉回 `dist/` 完成 `shasum -a 256 -c` 校验 `OK`；
  - **云端 CI 跳过默认 macOS 排队优化（Commit `8e0fa03` / Run `51755342522`）**：鉴于 GitHub Actions `macos-15` 托管池高峰期经常排队（特性分支 Run `51753364482` 排队逾 14 分钟）且项目以 Windows 为主、macOS 原生测试均可在本机 Mac 直接完成，修改 `.github/workflows/verify-tools.yml` 将 `verify-macos-native` 改为仅在手动 `workflow_dispatch` 勾选 `run_macos_native=true` 时按需触发；默认 push/PR 仅自动并行跑 Ubuntu 跨平台（含 Mac 脚本逻辑/Base44/LZMA，**5s**）+ Windows PowerShell 5.1（**19s**），Run `51755342522` **19 秒全绿完成**。

---

## 2026-12-25（续）｜离线部署按键失灵根治、自动保底 Windows GBK 防乱码守护与剪贴板默认首选（Commits `0cdc546` + `4362e1c` / `v4.15.3`）

- **背景与真机反馈**：
  1. 部分安卓机型在离线脚本部署页点击「3秒后开始输出」时界面完全无反应、电脑也不开始输出，仿佛按键失灵；
  2. 未安装任何脚本或电脑端脚本关闭后，若 App 仍停留在「钩子翻译」模式，发字会直接打出大量乱码（因钩子 V3 走纯单向 HID 键盘，物理上无法探测电脑钩子脚本是否开启，且旧逻辑会永久记住 Windows 的钩子偏好或在连过 Mac 后强切钩子）；
  3. 日常体验上双向剪贴板助手更稳更快且有在线心跳，纯键盘翻译钩子应明确收为兜底方案，防止用户误装。
- **核心实现变更（纯 Android 端改造，ESP32 固件功能/协议零改动，免重刷已刷机开发板）**：
  1. **根治「3秒后开始输出」无反应（`PcSetupWizardSheet.kt`、`OutputSessionController.kt`、`LiteWorkspaceDialogs.kt`、`LiteKeyboardActivity.kt`）**：
     - 将 `SingleScriptDeployView` 重构为「固定顶栏 + 独立滚动中间步骤区 + 固定底部安全操作栏（`navigationBarsPadding()` + 原生 `Button`/`FilledTonalButton`）」，彻底避开全面屏手势区及 `ModalBottomSheet` 滚动/拖拽手势吞点击；
     - 取消叠在 `ModalBottomSheet` 之上的第二系统确认窗 `OrionConfirmDialog`（杜绝部分国产 ROM 双弹窗 Z 轴遮挡），改为在固定底栏内联展开 Windows 7 档传输确认卡并配 `BackHandler`；
     - `launchOfflineScriptDeploy()` 新增 `onBlocked` 回调并自动先行清理残留 `gbkProbeActive`；7 处前置拦截全部在按钮上方亮红条写明原因并附一键「去连接设备 / 改选翻译钩子 / 停止旧任务」，顶部同步显示实时连接/USB 就绪条；启动倒计时时一并收起 AI 设置、日志与模板选择全屏遮挡页。
  2. **自动保底切回 Windows GBK + 3 层防乱码守护（`LiteKeyboardActivity.kt`、`LiteWorkspaceViewModel.kt`、`LiteWorkspaceDialogs.kt`、`ExpressiveComponents.kt`）**：
     - **自动保底 GBK**：取消将 Windows 永久记忆为 `MODE_HOOK` 的旧逻辑，识别 Windows 或检测到 Windows 双向剪贴板助手在线时均自动把底层备用编码稳回 `Windows · GBK`（关掉助手或换插裸机无缝退回 GBK 不乱码）；连 Mac 时若双向剪贴板助手已在线则跳过强切兜底钩子；
     - **发送前防乱码拦一道**：新增 `PendingHookFallbackSend` 与会话级 `hookFallbackConfirmedThisSession`（断连/USB 拔出/切回 GBK 自动重置），当无剪贴板助手在线且底层仍停留在兜底钩子模式时，首次发送前弹窗拦截（不输出任何乱码）：Windows/未知系统提供一键「切回 GBK 并发送」，Mac 提供「部署剪贴板助手」，确认在用钩子可点「已开钩子，继续」且本次会话不再打扰；
     - **顶部模式胶囊醒目区分**：`TopDualLinkBar` 接入 `pcPasteActive`，剪贴板助手在线显示绿色 `瞬发·X档`，普通裸机显示 `GBK·X档`，无助手且处于钩子模式时亮橙色警告图标 + `兜底钩子·X档`。
  3. **默认主推双向剪贴板助手、将钩子收为兜底防误装（`PcSetupWizardSheet.kt`、`SettingsTabScreen.kt`、`ExpressiveSheets.kt`）**：
     - Win/Mac 适配向导首屏只主推 1 张大卡「双向剪贴板助手」，纯键盘翻译钩子默认收进底部折叠条 `HookFallbackDisclosureBar`（仅手机直连蓝牙或旧单向固件不可用剪贴板助手时自动展开）；
     - 堵掉设置页直达钩子部署页的旧快捷入口，统一改入电脑适配向导；在支持双向剪贴板助手的设备上点进钩子部署页时，顶部亮出防误装提醒并附一键「改用推荐的双向剪贴板助手 →」；
     - 「全部 4 份脚本」拆分为「官方默认推荐 · 双向剪贴板助手」与「兜底备用 · 纯键盘翻译钩子」两组；速切抽屉与设置页模式名统一为 `Windows · GBK（默认免脚本）` 与 `兜底 · 钩子翻译（需手动开钩子脚本）`。
  4. **固定 Release Keystore 签名与仓库分支收口**：
     - 针对跨版本覆盖安装旧临时签名版报「安装失败(-7) 与已安装应用签名不同」的问题，为 GitHub Actions 配置 4 项 `ANDROID_KEYSTORE_*` 固定正式签名私密变量（30 年有效期 `CN=Airkey` RSA-4096 证书），并重跑 Run `51748735374` 拆包验证 APK v2 签名区块一致；首次卸载旧临时签名版装入固定签名 `v4.15.3` 后，后续所有新版本均可无损覆盖升级；
     - 将全部 8 条已合并历史开发分支在本地与远端一并安全清理，仅保留与本地 100% 同步的唯一主分支 `main` 及全部 `v4.11.0`–`v4.15.3` 发布标签。
- **CI 踩坑与验证结果（三路全绿，待真机实测复验）**：
  - 首推 Commit `0cdc546` 时 Kotlin 编译与 `lint-lite`（2m27s）均一次通过，但 `AiSplitAndDevlogTest` 拦截了 `devlog_digests.json` 中两条同日 `2026-12-25` 摘要（单测强制要求日期严格递减）；合并为单条 `2026-12-25` 摘要（Commit `4362e1c`）后重新触发 Android CI 全绿：
  - `Build Airkey Android APK`（首次临时签名 Run `51746757783`，随后已为仓库配置固定 Release Keystore 4 项 GitHub Secrets 并重跑 Run `51748735374`）：**全绿**（`build-lite-apk` **41s** + 并行 `lint-lite` **43s**，13 组 87 项单测 + APK 全资产门禁 + R8 mapping 归档全过），产出固定签名版 `Airkey-Bidirectional-v4.15.3.apk`（`versionCode 40073`，7,047,649 B，单 `classes.dex`，SHA-256 `c4d87b15a87d6650342c4a5f94729f5445f8ae811bce0ed370acd7b5d5013bb3`，APK v2 签名区块实测核验为固定 `CN=Airkey` 正式证书，后续版本免卸载无缝覆盖升级）；
  - `Build ESP32-S3-Zero Firmware`（Commit `0cdc546`，Run `51745858549`）：**一次全绿**（`host-unit-tests` **6s** + `bidirectional_hid` 1m03s / `keyboard_only` 1m11s，仅同步版本号 `4.15.3`，免重刷开发板），产出 `Airkey-FW-v4.15.3-zero_4mb-bidirectional_hid-merged.bin`（827,248 B，SHA-256 `0b45977381ff71a5e031f43bb3812698afc586f8687a1fdcd426a3807c687731`）与 `Airkey-FW-v4.15.3-zero_4mb-keyboard_only-merged.bin`（815,072 B，SHA-256 `085e8f48110cf710f55cd93367fa668ff43df025bb3cd7b26ba6181072c4f91e`）；
  - `Verify PC Scripts`（Commit `0cdc546`，Run `51745858534`）：**三平台全绿**（Ubuntu **7s** + Windows PowerShell 5.1 **19s** + `macos-15` **7s**）；三端产物已拉回 `dist/` 完成 `shasum -a 256 -c` 校验 `OK`。

---

## 2026-12-25｜离线脚本智能降档提示（Win 7 档 / Mac 9 档）与全栈审阅 P0 闭环加固（Commits `48c445d` + `fbf6b6f` / `v4.15.2`）

- **背景与目标**：
  - 结合医院多台 Windows 终端实际部署稳健性诉求与 6 路全栈深度代码审阅结果，在不改动 ESP32-S3-Zero 固件功能/协议（两块已刷 `v4.15.0` 开发板免重刷）的前提下，完成离线脚本传输档位优化 + 确认提示弹窗，并一次性清零 Android 端、PC 4 份单源脚本及 CI 签名链的 8 项核心 P0/高危稳定性缺陷，递增至 **`v4.15.2`（`versionCode 40072`）**。
- **核心实现变更**：
  1. **离线脚本分平台自动档位与提示弹窗（`OutputSessionController.kt`、`PcSetupWizardSheet.kt`、`offline_scripts.json`）**：
     - Windows 普通 GBK 硬件打字维持出厂默认 **10 档**；新增 `OutputSessionController.resolveOfflineDeploySpeedPlan()`，传输 Windows 剪贴板助手与翻译钩子脚本时自动封顶 **7 档无滚键**（用户手动降到 5 档重试时尊重 5 档不强拉回 7 档），传输 macOS 离线脚本时主体自动封顶 **9 档开滚键**（命令头维持 8 档无滚键稳发）；
     - 在 `PcSetupWizardSheet.kt` 点击 Windows 脚本的「3秒后开始输出」时先弹出 `OrionConfirmDialog` 提醒（默认 7 档传输预计约 1.5–2 分钟，请耐心等待完成；若传输失败请手动调节至 5 档重试），并同步状态条、完成提示与 `offline_scripts.json` 引导文案。
  2. **Android 端传输、编辑器、模板与剪贴板高危修复**：
     - **BLE 急停与配置同步防假死**：`BleStopAckTracker` 新增连续 STOP 合并计数与 `1500ms` 超时自愈窗口；`OutputSessionController` 所有取消入口（`stopOutput` / `cancelGbkProbe` / `cancelAll`）改为先 `BoardLink.stopOutput()` 再 `sendJob?.cancel()`，并在恢复偏好前调用新增的 `BoardLink.invalidateConfigSync()`；`BoardBleManager.configScope` 由 `Main.immediate` 切为 `Dispatchers.Default` + `CoroutineStart.LAZY` + `isActive` 判活彻底消除僵尸 `configSyncJob`；`sendInstantPasteAwait` `finally` 对提前 `ERR:*` 残余分片强制清场；
     - **编辑器防丢稿与精准同步**：`LiteWorkspaceViewModel` 以 `BlockExternalSyncEvent(version, patientId, updatedBlocks)` 替代全局 `blockExternalSyncVersion` 根除 `StateFlow` 帧差与跨块覆盖；`ExpandedBlockEditorScreen` 与 `AdmissionUnifiedCaptureCard` 接入 `ON_PAUSE` 监听与 ViewModel 草稿刷盘回调，`LiteKeyboardActivity.onPause()` 先强制刷出 200ms 未提交草稿再执行 `PatientNotesStore` + `PcClipboardStore(500ms)` + `ClinicalTemplateStore(500ms)` 同步落盘；
     - **模板导入安全与剪贴板防复活**：`ClinicalTemplateStore` 新增 `deduplicateTemplateIds()` 在解析与导入提交时保证四层同级 ID 唯一，拆离 `prepareImportDepartments()` 使 v1 专病备份不再凭空注入 `dept_general` 误覆用户通用科室且自动补齐 v3→v4 提示词升级；`PcClipboardStore.onBlePacket` 在持锁内原子递增 `historyWriteGen` 杜绝并发清空后重启复活。
  3. **PC 单源脚本与 Android CI 签名安全加固**：
     - `tools/macos/Airkey_Hook_Mac.command` 调整事件回调先读取 `kc`，处于 `fm.rx` 或 `F19/F20`/已吞键抬起时绝不透传修饰键，根除碰触 `Cmd` 触发 `Cmd+Q/W` 风险；
     - `tools/windows/Airkey_Hook_Win.bat` 钩子回调改用零分配 `Marshal.ReadInt32/ReadIntPtr` 与静态 `DM` 哨兵（移除回调内 `Drop()/BeginInvoke`），托盘刷新节流放宽至 `2000ms`，防止老机 300ms 静默摘钩；
     - `tools/macos/Airkey_Clipboard_Mac.command` 修正 `Hid.close()` 注销顺序为 `Unschedule → Unregister → Close → Release`，注册 `IOHIDDeviceRegisterRemovalCallback` 毫秒级感知拔线，改用 `ct.string_at` 提速并在大包发完后立即 `hello(12)` 缩回租约；
     - `tools/windows/Airkey_Clipboard_Win.bat` 新增 `H.StopReq` 中断大包传输、`Monitor.TryEnter` 防退出死锁与大包后自动缩回 `12s` 租约；两份 Windows `.bat` 均改用 `setlocal DisableDelayedExpansion` 并将互斥锁检查前置至 `Add-Type` 之前；
     - `.github/workflows/build-android.yml` 拆离无密钥单测与签名打包步骤、阻断部分 Secret 缺失静默降级、补全 APK 全资产校验并归档 R8 `mapping.txt`（`proguard-rules.pro` 保留 `SourceFile,LineNumberTable`）；新增 3 项 Android 回归单测（共 **13 组 87 项**）。
- **云端 CI 验证与产物核验（三路全绿，待日常真机复验）**：
  - `Build Airkey Android APK`（Commit `fbf6b6f`，Run `51737361619`）：**全绿**（`build-lite-apk` **2m16s** + 并行 `lint-lite` **3m07s**），13 组 87 项单测 + APK 全资产门禁 + R8 mapping 归档全过，产出 `Airkey-Bidirectional-v4.15.2.apk`（`versionCode 40072`，7,014,725 B，SHA-256 `6ad10e9398b42ea0607be4ef150e2c21b7cc9798ad9078f1a0bd8781f31ea1ef`）；
  - `Build ESP32-S3-Zero Firmware`（Commit `48c445d`，Run `51737057882`）：**一次全绿**（`host-unit-tests` **4s** + `bidirectional_hid` 1m20s / `keyboard_only` 1m07s，仅同步版本号 `4.15.2`，与已刷 `v4.15.0` 开发板完全兼容免重刷），产出 `Airkey-FW-v4.15.2-zero_4mb-bidirectional_hid-merged.bin`（827,248 B，SHA-256 `c1a92434528452d5be5f6d9cd3723d6fa988327134596dd07802b4bacc9fcb0e`）与 `Airkey-FW-v4.15.2-zero_4mb-keyboard_only-merged.bin`（815,072 B，SHA-256 `4d1ed21e04e585d239faa2182e0d54cafe525fc6c076d30c74d02dfb0d530995`）；
  - `Verify PC Scripts`（Commit `48c445d`，Run `51737057851`）：**三平台全绿**（Ubuntu **5s** + Windows PowerShell 5.1 **16s** + `macos-15` 原生 ctypes **10s**）；三端产物已拉回 `dist/` 完成 `shasum -a 256 -c` 校验 `OK`。

---

## 2026-12-23｜老旧 Windows 10 空白 `cmd` 零回显防爆队列落盘与急停干净退场修复（Commit `ae2ddfe` / `v4.15.1`）

- **真机问题复现与根因**：
  - 两块 ESP32-S3-Zero（`Airkey-B156`、`Airkey-C07E`）刷入 `v4.15.0` 双向固件并通过 macOS 枚举、Raw HID `PING`（`128 KiB PSRAM`）及 macOS 离线落盘实机验收；但在旧 Windows 10 实测 `cmd` 离线部署 `Airkey_Clipboard_Win.bat` 时，出现「前半段快 → 手机进度先到 100% 但电脑越打越慢 → 无法急停 → 末尾报 `[FAIL]`」现象。
  - 根因：Windows `stage2` 按 10 档滚键（`1ms/字` ≈ 940 键/秒）+ `maxInFlight=2` + `0ms` 停顿在 11 秒内灌入 10,550 个按键（>2 万条 Win32 键盘消息），远超旧 Win10 传统 `conhost.exe` 逐字 GDI 绘字 + 200 列 3 行折行滚屏的消费速率（~150–300 字/秒），导致 Windows 键盘消息队列积压溢出丢字符（且老机冷起 PowerShell 易超 `2.8s`），触发 Base44/SHA-256 拦截报 `[FAIL]`，同时积压按键导致手机假完成与急停失效。
- **核心实现变更（纯 Android 端，免重刷固件，不影响 macOS 7–11 秒满速）**：
  1. **零回显直读 + 进度打点 + `Esc` 清残键退出（`OutputSessionController.kt`）**：Windows `stage1` 升级为 19 行纯 PowerShell 5.1 接收器（零 `!` 字符、零 `Add-Type`），真机交互 `cmd`（`![Console]::IsInputRedirected`）走 `[Console]::ReadKey($true)` + `[Text.StringBuilder]`，先输出 `[RX]`、每收 1 行仅打 1 个 `.`，消除 10,496 次屏幕重绘；监听 `Esc (27)` 延迟 150ms 循环 `KeyAvailable` 排空残键后报 `Aborted` 干净退出；管道重定向自动回退 `ReadLine()` 兼容 CI 仿真。
  2. **发送端 1:1 防洪控速**：`WIN_CMD_STAGE_PAUSE_MS` 增至 **`4.2s`**（状态条提示等待启动 PowerShell）；Windows `stage2` 封顶 **9 档无滚键**（`2ms/字` ≈ 440 字/秒，支持手动再降档）+ **`maxInFlight=1`、`maxLinesPerBatch=1`、`interBatchDelayMs=25ms`**，使 Windows 队列积压恒为 ≈ 0、手机进度与黑框 `.` 1:1 同步，传输尾补 `800ms` 校验等待。
  3. **急停自动补发收场键**：`stopOutput()` 记录 `activeOfflineAutoDeployMode` 与 `activeOfflineSentAnyKeys`，急停停发后 160ms（未开新一轮输出时）自动向 Win 补发 `KEY:ESC`、向 Mac 补发 `MOD:CTRL+C`，优雅退出电脑端接收器。
  4. **单测、向导与 CI 门禁同步**：同步更新 `extract_autodeploy_from_android.py`、`OutputSessionControllerTest.kt`、`test_pc_scripts.ps1`（校验新接收器不变量与管道实测）、`offline_scripts.json`、`devlog_digests.json`，执行 `bump_version.py patch` 递增至 **`v4.15.1`（`versionCode 40071`）**。
- **云端 CI 验证与产物核验**：
  - `Build Airkey Android APK`（Commit `ae2ddfe`，Run `51102881023`）：**一次全绿**（`build-lite-apk` **1m41s** + 并行 `lint-lite` **3m02s**），13 组 84 项单测与 5 份 JSON APK 门禁全过，产出 `Airkey-Bidirectional-v4.15.1.apk`（`versionCode 40071`，7,046,509 B，SHA-256 `9cfb815d3b967f88fe8704631a8cc0d48e71ec740768c7bd1243ec812317c5b4`）；
  - `Build ESP32-S3-Zero Firmware`（Commit `ae2ddfe`，Run `51102881322`）：**一次全绿**（`host-unit-tests` **4s** + `bidirectional_hid` 1m12s / `keyboard_only` 1m08s），产出 `Airkey-FW-v4.15.1-zero_4mb-bidirectional_hid-merged.bin`（827,248 B，SHA-256 `adc147e6a836d712f9681bd7104b4ffb4e912a3ec1900faef962a4169bcfe342`）与 `Airkey-FW-v4.15.1-zero_4mb-keyboard_only-merged.bin`（815,072 B，SHA-256 `181d7092909a703b550d0a9e8f395a8ca395ac991e49a04350ac6723c813fe32`）（固件与 `v4.15.0` 功能完全一致）；
  - `Verify PC Scripts`（Commit `ae2ddfe`，Run `51102881180`）：**三平台全绿**（Ubuntu 跨平台 **7s** + Windows PowerShell 5.1 **24s** 含新 19 行零回显 `ReadKey($true)` + `Esc` 急停接收器校验 + `macos-15` 原生 ctypes **9s**）；三端产物已拉回 `dist/` 完成 `shasum -a 256 -c` 校验 `OK`。
- **真机验收结果（2026-12-23 晨）**：
  - 安装 `Airkey-Bidirectional-v4.15.1.apk` 在原旧 Windows 10 电脑上实测空白 `cmd` 零回显离线部署 `Airkey_Clipboard_Win.bat` **一次通过**（`[RX]` + 53 点 + `[OK] ...\Downloads\Airkey_Clipboard_Win.bat`，SHA-256 校验通过）且落盘脚本实机可用；分支已 fast-forward 合入 `main` 并打附注标签 **`v4.15.1`**（部署中途急停退场、2 分钟夜间息灯与 10 万字级压测留待日常顺手抽检）。

---

## 2026-12-22（续2）｜全栈代码审阅 Batch A+B 加固与单源文档精简（Commits `2b1fec3`..`70a1699` / `v4.15.0`）

- **背景与目标**：
  - 在 `v4.14.0` 体系化瘦身基础上，对全栈约 5.47 万行代码（ESP32-S3-Zero 固件、Android 核心/AI/UI/单测、PC 单源脚本、WebHID、Deploy-V3 及 CI 工作流）完成行级代码审阅，随即执行 **Batch A（全部 P0/P1 缺陷）+ Batch B（高收益零风险 P2 与精简脚本/精简文档）** 全量修复并统一递增至 **`v4.15.0`（`versionCode 40070`）**。
- **核心实现变更**：
  1. **ESP32-S3-Zero 固件（`protocol_core.{h,c}` / `bridge_internal.h` / `bridge.c` / `ble_gatt.c` / `usb_keyboard.c` / `raw_hid_clip.c` / `nvs_prefs.c` / `test_protocol_core.c`）**：
     - **协议与低 MTU=23 闭环**：新增 `airkey_format_clip2_low_mtu()`（16B `STATUS:CLIP2=<kb>`）解决低 MTU 截断 `CLIP2=128`；缩短超 20B 错误码为 `ERR:BAD_CODEPOINT` / `ERR:NO_PASTE`；低 MTU `notify_paste_state` 统一走节拍化发送；
     - **键盘、OS 识别与急停**：统一 `is_key_rolling_allowed()`（`s_key_rolling && s_speed >= 5`）消除 1–4 档老 HIS 误滚键；修复钩子 V3 急停因 `s_hid_failed` 跳过 `F20` 强制闭合；忽略 Mac CapsLock-only `{0x02}` LED 误判 OS 并处理 2B Report-ID 前缀；`ensure_num_lock_on()` 增加失败锁存退避；KVM <200ms 瞬断补发 `STATUS:USB=0`；
     - **并发、功耗与敏感擦除**：`ble_handle_link_down_cleanup()` 统一覆盖 `DISCONNECT` 与 `on_reset()`；`BLE_GAP_EVENT_NOTIFY_TX`、`PASTE_ACK`、`clip_ble_send_packet()` 与 `s_initial_status_pending` 补齐 `s_state_spinlock`；`PING`/`HELPER_HELLO` 不再刷新空闲计时（恢复 2 分钟夜班息灯）；新增 `airkey_secure_zero()` 防优化擦除敏感命令/钩子/Base64 失败/剪贴板缓冲且在回包前清零切 `IDLE`；NVS 延后打字期间写盘；扩增任务栈并加 `_Static_assert(CFG_TUD_HID_EP_BUFSIZE >= 64)`。
  2. **Android 端（`v4.15.0` / `versionCode 40070`）**：
     - **P0 传输与状态修复**：`OutputSessionController` 将 V2 超限校验前置至 `outputControl = control` 之前，根治拦截后永久锁死输出；`BoardBleManager.streamCommandsPipelined()` 改为 `first()` 等待完成后再出队，消除超时/异常后流水线错位；`connectGatt()` 纳入 `gattLock` 锁内；GATT 回调校验 `activeOp` 类型与 UUID，STOP ACK 在途期间隔离普通 ACK，避免锁嵌套；
     - **数据安全、临床 AI 与防串写**：`AiPolishStore` 解密改走只读 Keystore 查询，瞬态异常绝不重建密钥毁密文；`ExternalAiRelay` 收紧 Markdown 引用正则保留行首临床数值（`>38.5℃` / `> 140/90`）；`AiResultParser` 仅在 `depth > 0` 切换引号状态防前言 `3"` 破坏 JSON 解析；`AiHttpTransport` 拒绝非可见 ASCII 的 API Key 并补齐取消传播；`PcClipboardStore` 增写盘代次计数防乱序覆盖；编辑器传递显式 `(patientId, blockId)` 防切患者/切块串写草稿并解除撤销阻断；
     - **UI、蓝牙与单测**：修复 `AirkeyIcons.ContentPasteGo` 相对坐标越界并开启 `autoMirror`、`Clear` 复用 `Close`；`LiteConnectionActivity` 蓝牙发现广播切 `RECEIVER_EXPORTED`（修 Android 13+）且仅清自有回调；`QuickModeSpeedSheet` 支持滚动并持久化 Win 编码；`TypingEngine` 断连重置 LED 与 `NonCancellable` 补发 `F20`；单测扩充至 **13 组 84 项**（含 70 枚图标全路径视口边界与 5 份 JSON schema 校验）。
  3. **PC 单源脚本、WebHID、Deploy-V3 与精简文档（`tools/` + `scripts/`）**：
     - **单源脚本与 WebHID**：Win 剪贴板托盘 Ping 增并发互斥；Win 钩子补回 `VK_PROCESSKEY (0xE5)` 过滤、帧内非和弦杂键吞键至 `F20` 与修饰键忙检；Mac 剪贴板缓存 `_IO`、补 `osascript --`、修饰键未松中止发送、拔线 Ping 异常兜底；Mac 钩子校验 `dc.eof`、吞杂键至 `F20` 并透传系统修饰键；`serve.sh` 仅在 Darwin 探测 `xcode-select`；`clipboard-debug.html` 修正 384 KiB 标题与离线 PING 防护；
     - **Deploy-V3 瘦身与 CapsLock 免疫**：`gen_android_bootstrap_assets.py` 改用定宽 200 列切片替代 `textwrap.wrap`（消除 Base44 连字符提前折行，4 份资产总行数由 295 → **253 行 / -14%**）；macOS 空白终端接收器升级自动探测 Homebrew/CLT `python3`、去除 `assert`（免疫 `PYTHONOPTIMIZE=2`）并改用大小写不敏感 `eof99`（100% 免疫 CapsLock）；`tools/README.md` 同步精简删除已废止的旧版参数说明。
  4. **CI 门禁补齐（`.github/workflows/` + `scripts/`）**：
     - `build-firmware.yml` 恢复 `build.needs: [host-unit-tests]` 强阻断并移除 `ccache` 键中 `${{ github.sha }}` 防缓存淘汰；`build-android.yml` 新增 `unzip -l` 门禁强校验 5 份 `airkey/*.json` 入包；`verify-tools.yml` 新增 WebHID `<script>` 全量语法检查；`bump_version.py --check` 联动资产一致性校验。
- **CI 踩坑复盘**：
  - 首轮 CI 检出 Kotlin <2.2 不支持 inline lambda 内 `continue`（`ifBlank { continue }` 改为显式 `if`）、`AiPolishStore.kt` 漏 `import org.json.JSONObject`、C# 5.0 `catch(Exception ex)` 与后续 `var ex` 作用域冲突，以及 `AirkeyIconsTest.kt` 同包多余导入 `OfflineAutoDeployMode`，均已逐一修复并一次通过。
- **云端 CI 实测数据与产物核验**：
  - `Build ESP32-S3-Zero Firmware`（Commit `2b1fec3`，Run `51084824288`）：**一次全绿**（`host-unit-tests` **5s** 门禁 + `bidirectional_hid` 1m26s / `keyboard_only` 1m07s），产出 `Airkey-FW-v4.15.0-zero_4mb-bidirectional_hid-merged.bin`（827,248 B，SHA-256 `042da9325f2fdce0bbdeea91a9703faf743fb5bf930acda21d5f8bf9188a6352`）与 `Airkey-FW-v4.15.0-zero_4mb-keyboard_only-merged.bin`（815,072 B，SHA-256 `d2372179ae5e35fbb2b65b5c419a7c515a60a0b4a965595d53f04911a9fa7bc6`）；
  - `Build Airkey Android APK`（Commit `70a1699`，Run `51088088492`）：**全绿**（`build-lite-apk` **2m52s** + 并行 `lint-lite` **2m12s**），13 组 84 项 JVM 单测、4 项 `--check` 与 APK 5 份 JSON 门禁全过，产出 `Airkey-Bidirectional-v4.15.0.apk`（`versionCode 40070`，7,046,301 B，单 `classes.dex`，SHA-256 `550a3591b8888698074500da801bd337134b6b37141a08392bc8d10c29522368`）；
  - `Verify PC Scripts`（Commit `70a1699`，Run `51088982814`）：**三平台全绿**（Ubuntu 跨平台 **7s** + Windows PowerShell 5.1 **17s** + `macos-15` 原生 ctypes **10s**，完整覆盖 WebHID JS 语法、Win C# 5.0 与 `bash`/`zsh` CapsLock + `PYTHONOPTIMIZE=2` 自动落盘）；三端产物已拉回本机 `dist/` 完成 `shasum -a 256 -c` 校验 `OK`（注：`v4.15.0` 三端产物尚未完成真机刷机与装包实测）。

---

## 2026-12-22（续）｜四维体系化优化：三端统一版本源、单源极简 PC 脚本 + Deploy-V3、全端构建提速与 Android 无损代码瘦身（Commits `2b3f28d`..`63f4326` / `v4.14.0`）

- **背景与目标**：
  - 随着三端持续迭代，逐渐暴露出四类工程瓶颈：① 三端版本口径分散（Android 有 `versionName/versionCode`，固件文件名无版本号、PC 脚本无统一版本查询）；② `tools/` 完整脚本与 `scripts/offline_templates/` 精简脚本双份维护达 292 KB / 6,624 行，实际日常与离线部署只需 1 份极简脚本；③ Android 云端单次构建耗时高达 7m02s（35 MB `material-icons-extended` 引发 12,000+ 类编译与 R8 耗时近 100s，且串行 `debug`+`lint`+`--no-daemon` 重复编译）；④ 大段静态提示词/模板/调色板/弹窗样板导致 Android Kotlin 源码膨胀至 38,981 行。
  - 在 **100% 保留 Android 功能、UI 视觉、主题、宠物、9 场景 AI 与全部 CI 质检门禁**的前提下，落地四阶段体系化改造。
- **核心实现变更**：
  1. **阶段 1：三端统一语义化版本源与自动同步（`version.json` + `scripts/bump_version.py` + `firmware/main/airkey_version.h`）**：
     - 建立根目录唯一真相源 `version.json`（`version: "4.14.0"`, `androidVersionCode: 40069`, 独立协议代号 `Clip-V2 / Hook-V3 / Deploy-V3`）与 `scripts/bump_version.py`（支持 `patch|minor|major|--sync|--check`）；
     - 固件新增 `airkey_version.h`，BLE 握手新增 `STATUS:FW=4.14.0` 并在 `DBG:` 附带 `fw=4.14.0`，产出固件名统一升级为 `Airkey-FW-vX.Y.Z-zero_4mb-<profile>-merged.bin`；Android `BoardBleProtocol`/`BoardBleManager`/`SettingsTabScreen` 解析并实时展示 `FW v4.14.0`；PC 4 份脚本保持固定文件名（免改快捷方式），内置 `--version` 与托盘/横幅版本头；三条 CI 均接入 `bump_version.py --check` 强制校验；工作区自动版本规则同步切为 `bump_version.py`。
  2. **阶段 2：单源极简 PC 脚本收口 + Deploy-V3 零 Shift Base44 极速离线部署**：
     - 删除 `scripts/offline_templates/` 与 4 份冗余完整脚本，收敛为 `tools/{windows,macos}/` 4 份单源极简脚本（292 KB / 6,624 行 → **59 KB / 983 行**，净减 **5,641 行 / -80%**）：Windows 保留托盘全部功能、Ping、`--version` 与 `SystemIcons.Application` 零字节系统图标，macOS 表驱动 `ctypes` 并保留 `[p] ping` / `--version`；离线编译与逻辑单测独立迁至 `scripts/test_pc_scripts.{py,ps1}`；
     - `gen_android_bootstrap_assets.py`、`OutputSessionController.kt`、`extract_autodeploy_from_android.py` 全面升级 **Deploy-V3**：**零 Shift 44 进制编码（Base44 `0123456789abcdefghijklmnopqrstuvwxyz-=[];,./`，标记 `---AKB44---`，200 列折行，100% 免疫 CapsLock，2B→3C 较 Base32 再降 6.25% 字符）+ macOS `lzma` FORMAT_ALONE Level 9 / Windows `Deflate` Level 9**，4 份资产载荷压至 Mac 5,504 / 9,352 字符（~7–11s）、Win 8,433 / 10,552 字符（~13–16s），保持 SHA-256 强制校验。
  3. **阶段 3：三端构建流水线全面提速与重型依赖清除**：
     - **Android**：新建 `ui/expressive/AirkeyIcons.kt`（118 行单类，完整内联 70 枚官方 Google Material Rounded 矢量图标并保留 7 枚 `autoMirror`）+ `AirkeyIconsTest.kt`，移除 `material-icons-extended`（35 MB）、`appcompat`、`com.google.android.material`、`ui-tooling*`；`LiteKeyboardActivity`/`LiteConnectionActivity` 迁至 `ComponentActivity` + `Theme.DeviceDefault.*`；`build-android.yml` 改为单热 Gradle 进程 `testLiteUnitTest assembleLite` + 并行 `lint-lite` Job（`checkTestSources false`），`gradle.properties` 开启缓存/并行/`-Xmx6g -XX:+UseParallelGC`，`build.gradle` 切换 `proguard-android.txt`（`minifyLiteWithR8` 由 98s 骤降至 **30s**）；
     - **Firmware**：`build-firmware.yml` 移除串行 `prepare` Job 改为内联 `fromJson` 矩阵 + 并行 `host-unit-tests`（7s）+ ESP-IDF `ccache`（命中后编译打包仅 **15–18 秒**）；
     - **PC Scripts**：`verify-tools.yml` 拆为 Ubuntu 跨平台（6s）+ Windows PowerShell 5.1（19s）+ `macos-15` 稳定池原生 ctypes（9s）三路并行（避开拥堵的 `macos-latest`/`macos-26` 池并排除 `!tools/**/*.md` 纯文档触发）。
  4. **阶段 4：Android 100% 功能/UI 无损代码瘦身**：
     - 新建 `ResourceJsonLoader.kt`，将 5 份静态配置外置至 `src/main/resources/airkey/{clinical_templates,ai_prompts,devlog_digests,offline_scripts,pet_dialogues}.json`（同时兼容纯 JVM 单测与 Android APK ClassLoader）；
     - `ExpressivePalettes.kt` 压为位完全一致的紧凑 ARGB 表（671 → 155 行）；新建 `AtomicTextFileIo.kt` 统一 4 大存储模块原子写盘与损坏备份；在 `ExpressiveSharedParts.kt` 抽取 `OrionModalSheet` / `OrionConfirmDialog` / `OrionInlineNoteBox` 统一重构弹窗与抽屉，并将 `AiSettingsScreen.kt` 9 项场景提示词卡片表驱动化；`src/main` Kotlin 由 38,981 行净减 **1,608 行**至 **37,373 行**，同步扩展 `AirkeyIconsTest.kt` 覆盖全部 5 份 JSON 与 6 套调色板（总单测增至 13 组 82 项）。
- **踩坑复盘**：
  - `build-firmware.yml` 初期将 `matrix.profile` 写入 `job.if` 导致 GitHub Actions YAML 校验报错，改为在 `strategy.matrix.profile` 内联 `fromJson(...)` 后立即全绿；
  - Ubuntu 跨平台校验执行 Mac `.command` `--extract-only` 时触发 `! xcode-select -p` 跳过 `/usr/bin/python3`，补 `[ "$(uname)" = "Darwin" ]&&` 守卫后 Ubuntu 6 秒秒过；
  - `verify-macos-native` 使用 `macos-latest`（2026 年底指向 `macos-26`）遭遇托管机分配掉线重排超时 8+ 分钟，切换为显式 `macos-15` 后立即降至 **9 秒**。
- **云端 CI 实测数据与产物核验（三端全绿）**：
  - `Build Airkey Android APK`（Commit `e7470b7`，Run `51069268213`）：`build-lite-apk` **2m38s**（`minifyLiteWithR8` **30s**）、并行 `lint-lite` **2m43s**（总耗时 **3m08s**，较旧版 7m02s 提速 **2.24×–2.67×**），13 组 82 项 JVM 单测与 4 项 `--check` 一次全绿；产出 `Airkey-Bidirectional-v4.14.0.apk`（`versionCode 40069`，7,029,569 B，单 `classes.dex`，ZIP 3.03 MB，SHA-256 `897ffa5f11fc1665d45c4b7ec1c2a132add93a1061aa9d805d1ae86402719664`），`unzip -l` 已确认 5 份 `airkey/*.json` 与 4 份 Deploy-V3 资产完整入包；
  - `Build ESP32-S3-Zero Firmware`（Commit `e7470b7`，Run `51069304385`）：`host-unit-tests` **7s** 并行、命中 `ccache` 后编译打包 **15–18s**，产出 `Airkey-FW-v4.14.0-zero_4mb-bidirectional_hid-merged.bin`（826,336 B，SHA-256 `7dd5341e4a69b1ef2a9516be0a04e5a60e0df3d6d08c8b19ed63060de77b739b`）与 `Airkey-FW-v4.14.0-zero_4mb-keyboard_only-merged.bin`（814,544 B，SHA-256 `6863cb6a19b5477efbf1f8425632e0a92ecd865dfee7c2642f288eecae4950ff`）；
  - `Verify PC Scripts`（Commit `63f4326`，Run `51071998524`）：三平台并行 **总耗时 19 秒**全绿（Ubuntu 6s / `macos-15` 9s / Windows PowerShell 5.1 19s）；三端产物均已拉回本机 `dist/` 并完成 `shasum -a 256 -c` 校验 `OK`（注：`v4.14.0` 三端产物尚未在真机重刷与装包实测）。

---

## 2026-12-22｜纯键盘全链路 V3 物理满速突破：GBK 3.2×、零 Shift 离线部署 6–8×、钩子 V3 双键和弦+压缩千字 0.7 秒（Commit `7e9f0dc` / `v4.13.0`）

- **背景与目标**：
  - 在完成双向剪贴板 V2 扩容后，针对无双向通道的纯键盘场景（Windows GBK 免脚本、无网/禁 U 盘离线部署脚本、以及跨平台纯键盘翻译钩子）进行无兼容包袱的协议级极限提速与出厂默认满速改造，同时严守临床输入稳定性（零乱码、零快捷键串扰、SHA-256 与 CRC-16 强校验）。
- **核心实现变更**：
  1. **ESP32-S3-Zero 固件（`protocol_core.{h,c}` / `bridge_internal.h` / `usb_keyboard.c` / `bridge.c` / `ble_gatt.c` / `test_protocol_core.c`）**：
     - **GBK 默认满速与数值快通道**：出厂默认调至 `s_speed = 10`、`s_key_rolling = true`；重标定 10 档为 `{1,1,0,2,2}`（单汉字 ~10.8ms ≈ 92 汉字/秒，较原默认 8 档 29 汉字/秒提速 3.2×），保留 8/9 档（~55/70 字/秒）与 1–7 档老机稳健区；在 `UNI_MODE_GBK && s_ascii_alt_in_gbk` 且确认 `NumLock=ON` 时，纯数字 `0–9` 改走小键盘 `KEY_KP_0..KEY_KP_9` 直出快通道（混排 120+ 字/秒），按目标键分级细化 `wait_after_alt_before_plain_for`（`KP` 6ms / `Space` 8ms / `Enter` 10ms / 其余 14ms）。
     - **零 Shift ASCII 安全滚键**：`hid_press_ascii` 在 `s_key_rolling && s_speed >= 5`（非 Enter/Tab）下支持同修饰键不同键 1ms 单帧滚键（零 Shift Base32 速率 ~940 字/秒）；遇修饰键切换（Shift 0↔1）或同键连击严格发 `(0, NULL)` 并留足 `≥2ms` 释放窗，辅以 `flush_ascii_rollover()` 在命令尾/急停/断连彻底清场。
     - **钩子 V3 双键 16×16 零序和弦与 `HOOKB`**：`protocol_core` 新增 `airkey_hook_hi_to_usage`（`a..p`）与 `airkey_hook_lo_to_usage`（`q..z,2..7`）及 `test_hook_v3_chord` 32 键互斥单测；`send_hook_raw_frame` 用标准 6KRO 的 2 键槽位 1 份报告传 1 完整字节（87.9% 无碰撞直切、12.1% 碰撞插 1 帧释放，100% 顺序无关）；`MAX_CMD_LINE` 扩至 1600，新增 **`HOOKB:<base64>`**（支持 1,024 B 压缩线载，零 zlib 依赖），双 Profile 均广播 `STATUS:CAPS=TEXTN,HOOK3,HOOKB...`。
  2. **Win / Mac 翻译钩子 V3 与零 Shift Base32 离线资产（`tools/` + `scripts/` + `verify-tools.yml`）**：
     - `Airkey_Hook_Win.bat` / `Airkey_Hook_Win_Lite.bat` 与 `Airkey_Hook_Mac.command` / `Airkey_Hook_Mac_Lite.command` 全面升级 V3 双键 16×16 状态机（乱序无关 + 同组重复键故障保持吞键至 `F20` 防泄字）、原生 Deflate 流式解压（`0xFE` 魔术前缀 + 64 KiB 防 Zip Bomb + 严格 UTF-8）；Win 粘贴加速合并上限扩至 16 KiB，Mac 提升至官方 20 UTF-16 单元 / 2ms 注入。
     - `gen_android_bootstrap_assets.py` 将 4 份离线引导资产全线升级为 **Deflate Level 9 + 零 Shift 小写 Base32（`---AKB32---`，免疫 CapsLock）+ SHA-256**；`extract_autodeploy_from_android.py` 与 `verify-tools.yml` 同步升级覆盖零 Shift 落盘仿真与 V3 双键和弦乱序/防炸弹测试。
  3. **Android 端（`v4.13.0` / `versionCode 40068`）**：
     - 新增纯 Kotlin `HookCodecV3.kt` 与 `HookCodecV3Test.kt`（4 KiB 切块 Raw Deflate + ≤1,024 B 自动二分 + `HOOKB:` 组包 + 双键和弦解码校验）；
     - `OutputSessionController.kt` 接入 `HOOKB:` 2-in-flight 流水线、`TEXTN:` 80 码点/300 B 高速批，以及 Win `cmd`（14 行短接收器 + 2.8s PS 缓冲）与 Mac 终端（2 行内联 `python3` Heredoc）分段调速（头 8 档无滚键 + 零 Shift Base32 主体 10 档 1ms 滚键 + 450 B `2-in-flight` 零空等，耗时由 59–108s 压缩至 7.5–17s）；
     - `TypingEngine.kt` 升级 `DEFAULT_SPEED_LEVEL = 10`、蓝牙直连 `5ms` 安全底线、GBK 滚键与钩子 V3 双键和弦（直连千字由 ~65s 降至 ~4.2s）；`PcClipboardStore.kt` 将 `isKeyRollingEnabled` 默认改为 `true` 并新增老默认 `(8, false)` 一次性无损迁至 `(10, true)`（不覆盖手动低速档）；同步更新设置页、向导提示与 `DevlogDigestSheet.kt`。
- **云端 CI 验证与产物核验（首轮一次通过）**：
  - `Build ESP32-S3-Zero Firmware`（Commit `7e9f0dc`，Run `51054107486`）：C99 ASan/UBSan 主机单测 + 双 Profile 首轮全绿，产出 `ESP32-S3-Zero-zero_4mb-bidirectional_hid-merged.bin`（826,288 B，SHA-256 `11c2342dade10af0079aa482c0f6cbf9c2156a3d6c7b68acdd1a53c070558ef9`）与 `ESP32-S3-Zero-zero_4mb-keyboard_only-merged.bin`（814,480 B，SHA-256 `0acc6a990d8a3d2d766714e8840574053dba533fc8cfc60a13406c41b61062e6`）；
  - `Build Airkey Android APK`（Commit `7e9f0dc`，Run `51054107451`）：3 项 `--check` + 12 组 79 项 JVM 单测 + **`lintLite` 零错误门禁** + R8 打包首轮全绿，产出 `Airkey-Bidirectional-v4.13.0.apk`（`versionCode 40068`，6,142,440 B / ~5.9 MB，SHA-256 `ff1a6efbbb9aa513382be7b7412dda05359d78a365dfb842badbb7f5292f782b`）；
  - `Verify PC Scripts`（Commit `7e9f0dc`，Run `51054107407`）：**全绿**（`verify-windows-bat` + `verify-macos-and-web` 全部一次运行通过；其中 `verify-macos-and-web` 首次遭遇 GitHub `macos-latest` arm64 资源池排队超时未获配机器，重跑后立即获配并一次全过）；三端产物已拉回本机 `dist/` 并完成 `shasum -a 256 -c` 校验 `OK`（注：新版 `v4.13.0` 三端尚未真机重刷与装包实测）。

---

## 2026-12-21（续2）｜双向剪贴板 V2 十二倍扩容（384 KiB）、BLE MTU 517 提速与临床级防误贴护栏（Commits `8f48c60`..`6360d98` / `v4.12.0`）

- **背景与目标**：
  - 既有双向剪贴板 V1 协议三端硬上限为 32 KiB（纯中文约 10,922 字），面对全套检验单、长病程汇总与整份大病历容易触顶；同时现有 BLE `0x1237` 使用 `MTU=247` + `INDICATE` 仅约 6–8 KB/s，且 `OutputSessionController` 超 32 KiB 会静默降级为硬件逐字打字，存在长文误触与传完切窗误贴风险。
  - 在综合评估“32 KiB 分段 2PC”与“PSRAM 扩容 + 压缩 + MTU 517”方案并核验 Android Binder 1 MB 剪贴板事务墙后，落地融合版 **V2 方案 B+**：物理线上上限 128 KiB（PSRAM 分级）+ 端到端 Raw Deflate 压缩（明文硬上限 384 KiB ≈ 13.1 万纯汉字 / 15–20 万混排）+ BLE MTU 517 + 三端精确协商 + 切窗防误贴 + 禁静默降级 + 收发进度条与懒加载渲染。
- **核心实现变更**：
  1. **ESP32-S3-Zero 固件（`sdkconfig.defaults` / `protocol_core.{h,c}` / `bridge_internal.h` / `raw_hid_clip.c` / `ble_gatt.c` / `bridge.c` / `test_protocol_core.c`）**：
     - **PSRAM 分级扩容与 MTU 517**：`raw_hid_clip_init()` 优先分配 128 KiB × 2 PSRAM（无 PSRAM 自动回退 32 KiB 内部 RAM 防 OOM），所有长度状态升级为 `uint32_t`；`sdkconfig.defaults` 配置 `CONFIG_BT_NIMBLE_ATT_PREFERRED_MTU=517`，`ble_gatt.c` 调用 `ble_att_set_preferred_mtu(517)`，`clip_tx_task()` 组包缓冲扩至 516 B（单包有效载荷上限 505 B）。
     - **零破坏 V2 帧与能力协商**：`protocol_core.{h,c}` 新增 `airkey_clip_decode_usb_len32` / `airkey_clip_encode_usb_len32` / `airkey_clip_build_ble_start` / `airkey_clip_requires_v2` 并纳入 C99 ASan/UBSan 单元测试；`0xCA/0xCC START` 用 `byte[6..7]` 扩 32 位长度，`0xC1` 用预留 `pkt[8..9]` 存 `flags + byte2`（24 位总长）；`0xCB` `flags` bit4/bit5 与尾字节 `rsp[60..63]` 统一回报固件/手机 V2 状态与实际 KB 上限；`HELLO` 租约上限放宽至 120s 并识别 `raw[6]>=2` 为 V2 助手；新增 `CLIP_CAP:2` 指令（断连/退订清零）与 `STATUS:CAPS=TEXTN,HOOK,CLIP2=%u` / `STATUS:PASTE=1,OS=*,V=2`（兼容低 MTU=23 拆分）。
     - **防乱码与防误贴回执**：固件对未升 V2 的对端直接拦截压缩/超 32 KiB 帧（回 `OLD_APP` / `ERR:PASTE_OLD_HELPER`）；新增 `PASTE_ACK_OK_MANUAL (0x04)`，收到时跳过硬件 `Ctrl+V/Cmd+V` 并回报手机 `OK:PASTED_MANUAL`，`PASTE_ACK` 等待放宽至 3.5s。
  2. **Android 端（`v4.12.0` / `versionCode 40067`）**：
     - 新增零 Android 依赖模块 `ClipboardCodecV2.kt`（Raw Deflate RFC 1951 压缩、流式 384 KiB 防 Zip Bomb 解压、严格 UTF-8 解码、V1/V2 编码与缺端升级判定、24 位 `0xC1` 解析、按 MTU 动态计算 `PASTE_B64` 分片与 2 MiB 历史总字节预算淘汰）与 `ClipboardCodecV2Test.kt`（全套单测增至 11 组 75 项）；
     - `BoardBleManager.kt` / `BoardBleProtocol.kt`：升级 `requestMtu(517)` 与 509 B 单包写分片；通过 `commandMutex` 串行执行 `CLIP_CAP:2` 握手（旧固件不发、零孤儿 OK）；`sendInstantPasteAwait` 支持压缩、动态分片、45s 动态超时、写回调实时进度与 `OK:PASTED_MANUAL`；
     - `OutputSessionController.kt`：助手在线时超 32 KiB 若缺固件/电脑助手 V2 支持或超 384 KiB，直接拦截并精确指明升级组件，**严禁静默降级为逐字硬件打字**；
     - `PcClipboardStore.kt` / `InboxTabScreen.kt` / `ExpressiveSheets.kt`：新增大包接收 `receiveProgress` 实时进度条、2 MiB 历史总字节预算、极简草稿迁出 `SharedPreferences` 至独立 `AtomicFile`（解除 32,000 字截断并无缝迁移旧键）、收件箱列表预览截断（240–400 字）与 `ClipboardDetailSheet` 段落 `LazyColumn` 懒加载；更新 `DevlogDigestSheet.kt` 摘要。
  3. **PC 全端脚本、WebHID 与离线资产**：
     - `tools/windows/Airkey_Clipboard_Win.bat` & `scripts/offline_templates/Airkey_Clipboard_Win_Lite.bat`：接入 C# 原生 `DeflateStream` 智能压缩/防炸弹解压、32 位长度、`PING` 能力探测与升级提示、严格 UTF-8、`GetForegroundWindow()` 首尾比对切窗防误贴（回 `0x04` 并弹托盘气泡）、`AboveNormal` 监听线程与 V2 自测；
     - `tools/macos/Airkey_Clipboard_Mac.command` & `scripts/offline_templates/Airkey_Clipboard_Mac_Lite.command`：接入 Python 原生 `zlib(wbits=-15)` 压缩/防炸弹解压、32 位长度、`PING` 探测、严格 UTF-8、零权限 `ctypes/AppKit NSWorkspace.frontmostApplication.processIdentifier` 切窗防误贴（回 `0x04` 并通知）与 V2 自测；
     - `tools/web/clipboard-debug.html` 接入浏览器原生 `CompressionStream("deflate-raw")` 与 384 KiB 计数；重生成 4 份纯 ASCII 离线引导资产（`Deploy_Airkey_Win.bat` 10.2 KB / 117 行、`Deploy_Airkey_Mac.command` 9.0 KB / 102 行），同步扩展 `verify-tools.yml` 覆盖 Win/Mac Lite V2 压缩与 Zip Bomb 拦截测试。
- **云端 CI 验证与产物核验（三端全绿）**：
  - `Build ESP32-S3-Zero Firmware`（Commit `7bdd4cb`，Run `50782804196`）：C99 ASan/UBSan 主机单测 + 双 Profile 一次全绿，产出 `ESP32-S3-Zero-zero_4mb-bidirectional_hid-merged.bin`（825,040 B，SHA-256 `48f49dd8a85d72ab5ee93b1d89b6e311fe991d0afeda674a69c7ce5faf42310c`）与 `ESP32-S3-Zero-zero_4mb-keyboard_only-merged.bin`（812,672 B，SHA-256 `f5bcaeaa216c4a1b76b06e238ccbb1bc6e39eb730d82c43b34dd51dfe1ed3188`）；
  - `Verify PC Scripts`（Commit `e2c355f`，Run `50782721079`）：`windows-latest` + `macos-latest` 完整版/极简版 V1+V2 Deflate、Zip Bomb、前台 PID 与源码同源自动落盘仿真一次全绿；
  - `Build Airkey Android APK`（Commit `6360d98`，Run `50783163634`）：3 项 `--check` + 11 组 75 项 JVM 单测 + **`lintLite` 零错误门禁** + R8 打包全绿，产出 `Airkey-Bidirectional-v4.12.0.apk`（`versionCode 40067`，6,124,256 B / ~5.8 MB，SHA-256 `f1cf05d9f1b3ccae97548fec768052959e4e51cb26f5926ec4411644cb6be5f5`）；
  - 三端产物均已拉回本机 `dist/` 并通过 `shasum -a 256 -c SHA256SUMS.txt` 全量校验 `OK`（注：新版 V2 固件 `7bdd4cb`、`v4.12.0` APK 与 V2 PC 脚本尚未在真机重刷与装包实测）。

---

## 2026-12-21（续）｜阶段 B 工程化收口：核心大文件模块化拆解、CI Lint/同源落盘门禁与合入 `main` 发布 `v4.11.0`（Commits `dcce696`..`77fb203`）

- **背景与目标**：
  - 经过多轮快速特性迭代后，`feat/airkey-encoding-icon` 领先 `main` 达 91 个提交未合入，且 Top 4 核心文件体量过大（`bridge.c` 3,345 行、`LiteKeyboardActivity.kt` 2,360 行、`BoardBleManager.kt` 2,167 行、`AiPolishClient.kt` 1,767 行），同时 CI 缺少 Android Lint 门禁且 `verify-tools.yml` 存在硬编码拷贝 `OutputSessionController.kt` 自动落盘指令的脱钩盲区。
- **核心架构与工程改动**：
  1. **ESP32-S3-Zero 固件 5 模块拆解（`firmware/main/` + `CMakeLists.txt`）**：
     - 将 3,345 行单体 `bridge.c` 按职责拆分为：`bridge_internal.h`（共享常量、类型、外部状态与 `_Static_assert`）、`ble_gatt.c`（428 行：NimBLE GATT/GAP、PSRAM 环形缓冲锁封装与低 MTU 分片通知）、`usb_keyboard.c`（929 行：TinyUSB 描述符/回调、10 档卡帧节奏、GBK Alt 码与 UMOD:4 钩子编码）、`raw_hid_clip.c`（914 行：`ENABLE_BIDIRECTIONAL_HID` 下的 Vendor Raw HID 64B 剪贴板回传与瞬发粘贴，单向 Profile 零告警空桩）、`nvs_prefs.c`（80 行：1.5s 防抖断电记忆）；主控 `bridge.c` 瘦身至 **748 行**，聚焦状态定义、急停、保活看门狗、命令分发与 `app_main`。
  2. **Android Top 3 核心文件拆解与纯 JVM 单测扩充（`v4.11.0` / `versionCode 40066`）**：
     - **临床 AI 引擎拆分**：将 1,767 行 `AiPolishClient.kt` 拆分为 `clinical/AiHttpTransport.kt`（强制 HTTPS / 取消即时断 Socket / 400 降级）、`clinical/AiPromptBuilder.kt`（9 场景路由与 Prompt 组装）与 `clinical/AiResultParser.kt`（`<think>` 剥离与多候选 JSON 平衡解析），`AiPolishClient.kt` 收敛为 278 行对外兼容门面；
     - **BLE 协议层与状态机脱离 Android SDK**：从 `BoardBleManager.kt` 抽离零 Android 依赖的 `BoardBleProtocol.kt`（含 `BoardLinkSnapshot`、`BleStopAckTracker`、`BleDebugAssembler`、`BleCommandChunker`、`BleStatusLineParser`、`BleConfigSyncPlanner`），在 `BoardBleProtocolHelpersTest.kt` 补齐代理对切分、低 MTU 分包、全量 `0x1236` 状态行解析、差量同步规划与 OS 推断/状态条回归单测；
     - **主 Activity 协调器抽离**：从 `LiteKeyboardActivity.kt`（2,360 → 2,083 行）抽离 `SafStorageCoordinator.kt`（SAF 4 类导出/导入与运行日志报告）与 `ClipboardIntentCoordinator.kt`（系统剪贴板、通知/分享 Intent、短语持久化、直连 OS 推断与默认状态条）；
     - 同步更新 `DevlogDigestSheet.kt` `2026-12-21` 摘要，并修复 `lintLite` 检出的 3 项历史 Error（`LiteConnectionActivity.kt` / `KeyboardRuntime.kt` 已受权限保护的蓝牙调用补 `@SuppressLint("MissingPermission")`，`values/themes.xml` 与 `values-night/themes.xml` 的 `android:forceDarkAllowed` 补 `tools:targetApi="q"`）。
  3. **CI 质量门禁闭环（`.github/workflows/{build-android.yml,verify-tools.yml}` + `scripts/extract_autodeploy_from_android.py`）**：
     - `android/app/build.gradle` 新增 `lint { abortOnError true }` 配置，`build-android.yml` 正式接入 **`gradle lintLite --no-daemon --stacktrace`** 强门禁（失败自动上传 `android-lint-report`）；
     - 新增 `scripts/extract_autodeploy_from_android.py` 直接从 `OutputSessionController.kt` 源码解析提取 Windows `stage1` 与 macOS Heredoc 落盘模板，`verify-tools.yml` 彻底删除硬编码拷贝并改为直接执行源码实时提取出的指令（同时监听 `OutputSessionController.kt` 变更触发），彻底消除测试与 App 源码脱钩盲区。
  4. **收口合入 `main` 并打基线 Tag `v4.11.0`**：
     - 结束 `feat/airkey-encoding-icon` 长期游离，fast-forward 合入 `main` 并在 `main` 发布附注标签 **`v4.11.0`**，后续按 `feat/*`、`fix/*` 短周期分支开发。
- **云端 CI 验证与产物核验（三端全绿）**：
  - `Build ESP32-S3-Zero Firmware`（Commit `dcce696`，Run `50757178505`）：C99 ASan/UBSan 主机单测 + 5 模块化双 Profile 一次全绿，产出 `ESP32-S3-Zero-zero_4mb-bidirectional_hid-merged.bin`（822,960 B，SHA-256 `25a2793629b6fcdec4042e10166efffa768188c1b96deb9a8f2e6b654d0625bd`）与 `ESP32-S3-Zero-zero_4mb-keyboard_only-merged.bin`（812,560 B，SHA-256 `705b3ffc8443be097b605450f9ab65a4f1b04dcdcf347fe81c3b7963e1a9f496`）；
  - `Verify PC Scripts`（Commit `dcce696`，Run `50757178512`）：`windows-latest` + `macos-latest` 源码实时提取自动落盘仿真与全套脚本校验一次全绿；
  - `Build Airkey Android APK`（Commit `77fb203`，Run `50758626847`）：资产/精灵图/落盘模板 3 项 `--check` + 10 组扩充 JVM 单测 + **`lintLite` 零 Error 门禁** + R8 打包全绿，产出 `Airkey-Bidirectional-v4.11.0.apk`（`versionCode 40066`，6,106,000 B / ~5.8 MB，SHA-256 `1197320de671eee14903cac573b98a42d6e9c8ded6c5145cbf431b9f7514dd50`）；
  - 三端产物均已拉回本机 `dist/` 并通过 `shasum -a 256 -c SHA256SUMS.txt` 全量校验 `OK`（注：新版 `dcce696` 固件与 `v4.11.0` APK 尚未在真机重刷与装包实测）。

---

## 2026-12-21｜全栈代码审阅与阶段 A 稳定性止血及三端一致性加固（Commit `1248179` / `v4.10.2`）

- **审阅背景**：
  - 在筹备下一阶段优化与开发前，对全栈约 5.6 万行代码（ESP32-S3-Zero 固件、Android v4.10.1、Win/Mac 完整与极简脚本、WebHID 及三条 CI 工作流）完成全量只读代码审阅，识别出 14 项 P1 级竞态/缺陷与多处三端一致性漂移，随即执行阶段 A 稳定性止血修复。
- **核心实现变更**：
  1. **ESP32-S3-Zero 固件（`firmware/main/{bridge.c,rgb_led.c,protocol_core.{h,c}}` + `test_protocol_core.c`）**：
     - **BLE 断连防盲打**：`BLE_GAP_EVENT_DISCONNECT` 在 `s_rb_mtx` 内原子清空 512KB 环形缓冲、重置行首标记并中止在途打字/粘贴；`data_task` 区分 `stop_triggered` 与 `disc_triggered`，断连清场且不向随后重连的新会话误发 `OK:STOPPED`。
     - **瞬发粘贴急停防误报**：`handle_paste_end()` 在 `xSemaphoreTake(s_paste_ack_sem)` 被急停唤醒后立即复检 `s_stop_requested` 退出，消除误报 `ERR:PASTE_PC_CLIP`。
     - **RGB LED 消除 RMT 刷新风暴**：`rgb_led.c` 改为边沿唤醒（仅非打字→打字或息灯唤醒时通知），闪烁相位按真实 100ms 墙钟 tick 计算而非唤醒次数自增，夜间息灯态直接 `portMAX_DELAY` 零空转。
     - **低 MTU=23 诊断无损分片**：`protocol_core.c` 新增 `airkey_debug_next_chunk()`，低 MTU 下以 `DBG+:<part>` 切片（≤20B）并以 `DBG:END` 收尾（高 MTU 保持单包 `DBG:...` 向下兼容），并在 `test_protocol_core.c` 新增低 MTU 重组与 24 项临床上下标全表断言。
     - **其他健壮性加固**：`gatt_cmd_access()` 拒收 >520B 超长写入（`BLE_ATT_ERR_INVALID_ATTR_VALUE_LEN`）并加锁保护 `s_rx_at_line_start`；`CLIP_STATE_RECEIVING` 补齐 5s 超时归零与重启清零；`tud_mount_cb`/`tud_hid_set_idle_cb`/`tud_hid_set_report_cb`/`usb_keepalive_task` 统一用 `s_state_spinlock` 保护 USB 挂载与 OS 状态；`key_from_name` 用 `airkey_parse_uint_strict` 严校 `F1..F24`；`send_hook_utf8_chunk` 在发 `F19` 前复检急停避免孤立 `F20`；增加 `PC_HELPER_OS_* == HOST_OS_*` 编译期 `_Static_assert`。
  2. **Android 客户端（`v4.10.2` / `versionCode 40065`）**：
     - **BLE 急停计数与低 MTU 诊断**：抽离纯 Kotlin `BleStopAckTracker`（随队列清理、派发失败、写超时、写错误精确扣减未发 `STOP`，`streamCommandsPipelined` 补发 `STOP` 统一走 `enqueueStopLocked()`），彻底根治后续板载物理 `BOOT` 急停失效风险；新增 `BleDebugAssembler` 完整拼装低 MTU `DBG+:`/`DBG:END` 回报；修正默认与回退 `mtu` 为 `23`。
     - **AI 密钥库保护与 HTTP 取消竞态**：`AiPolishStore` 跟踪 `hasPreservedEncryptedKey`，在 Keystore 瞬态异常时保存其他 AI 设置不再覆盖抹除原有加密 API Key，并在 `AiSettingsScreen` 警告条提供免重启「重试读取密钥」与恢复自动回填；`AiPolishClient.runCancellableHttp()` 改为 `registerConn` 双重检查消除连接前取消 TOCTOU。
     - **输出、编辑器与持久化一致性**：`OutputSessionController.sendGbkProbeSample()` 手机直连分支保存 `sendJob` 补齐取消链路；`LiteWorkspaceViewModel` 入院拆块/首程生成 API 回填补增 `blockExternalSyncVersion++` 防止已打开编辑器退回覆盖 AI 结果；`PcClipboardStore` 改为安装级持久化通知 nonce（杀后台冷启动点击通知仍可一键复制）并切换非守护 IO + `flushSync()`；`ExternalAiRelayPersistence` 迁至 `androidx.core.util.AtomicFile` + 非守护单线程 IO + `flushSync()`（在 `onPause`/`onDestroy` 刷盘）；`TypingEngine.gbkClinicalFallback()` 对齐固件补全全部 24 项临床上下标；`ClinicalTemplateStore` 损坏备份兼容 `.bak`；`ExpressiveTheme` 将 `enableEdgeToEdge` 改入 `DisposableEffect(view, lightBars)`；更新 `DevlogDigestSheet.kt` 2026-12-21 摘要，新增 `BoardBleProtocolHelpersTest.kt` 等回归单测（共 10 组），按修订号递增至 `v4.10.2`（`versionCode 40065`）。
  3. **PC 工具与离线资产（Win/Mac 完整 + 极简）**：
     - `Airkey_Clipboard_Win.bat` / `_Lite.bat`：将监听线程与热键复制线程均改为独立 STA 线程（显式 `new ThreadStart(...)`）直接读写剪贴板，彻底消除退出时 `OnFormClosing.Join` 的 WinForms UI 线程死锁；写入 0.2s 秒贴时附带 Windows `ExcludeClipboardContentFromMonitorProcessing`、`CanIncludeInClipboardHistory`、`CanUploadToCloudClipboard` 隐私排除标记，避免病历污染 `Win+V` 与云剪贴板。
     - `Airkey_Hook_Win.bat` / `_Lite.bat`：`SendCtrlV` / `Cv` 明确区分成功 (`1`)、物理修饰键冲突 (`0`) 与 `SendInput`/UIPI 失败 (`-1`)，遇修饰键占用时无感降级为平滑逐字输入不再丢块，并消除 Lite 版 UIPI 误报。
     - `Airkey_Clipboard_Mac.command` / `_Lite.command`：`post_clean_cmd_c` 等待 0.35s 后若物理 Control/Option 仍按住则跳过注入，并改用 `kCGEventSourceStatePrivate` 创建键盘事件源。
     - 重生成 4 份纯 ASCII 离线资产（`Deploy_Airkey_Win.bat` 9.0 KB / 105 行、`Deploy_Airkey_Hook_Win.bat` 8.3 KB / 97 行、`Deploy_Airkey_Mac.command` 7.7 KB / 89 行、`Deploy_Airkey_Hook_Mac.command` 5.6 KB / 68 行）。
- **云端 CI 验证与产物核验（Commit `1248179`，三端一次全绿）**：
  - `Build ESP32-S3-Zero Firmware`（Run `50753585188`）：C99 ASan/UBSan 主机单测 + 双 Profile 全绿，产出 `ESP32-S3-Zero-zero_4mb-bidirectional_hid-merged.bin`（822,976 B，SHA-256 `0bab931f088acd0523157604893e9716b561e500665de58ecacb16e53f32f798`）与 `ESP32-S3-Zero-zero_4mb-keyboard_only-merged.bin`（812,592 B，SHA-256 `f328f2088f93615147e582c821f3e4d0f099a2f175c2be9c745c3b68b402ebf0`）；
  - `Build Airkey Android APK`（Run `50753585257`，5m15s）：资产/精灵图双 `--check` + 10 组 JVM 单测 + R8 打包全绿，产出 `Airkey-Bidirectional-v4.10.2.apk`（`versionCode 40065`，6,106,000 B / ~5.8 MB，SHA-256 `e723bb1919a8a5605a3293a642376b722a33945c17e1fa1e95484e876af5f3c6`）；
  - `Verify PC Scripts`（Run `50753585300`）：`windows-latest` + `macos-latest` 全套自检、离线解压编译与自动落盘仿真一次全绿；
  - 上述三端产物均已拉回本机 `dist/` 并完成 `shasum -a 256 -c SHA256SUMS.txt` 全量校验 `OK`（注：新版 `1248179` 固件与 `v4.10.2` APK 尚未刷入/装入真机实测）。

---

## 2026-12-18｜临床模板补全：入院现病史「一般情况」与首次病程「病例特点」2–3 行查体概括模板及 AI 联动（Commit `1b4e174` / `v4.10.1`）

- **临床实际使用反馈与根因定位**：
  - 日常使用中发现两处临床书写缺口：① 入院记录「现病史」仅写了 6 步提纲，缺乏《病历书写基本规范》标准的「发病以来一般情况」常规模板句，且 `AiPolishClient.compactTemplateHintForAdmissionSplit()` 对非标准化分块在 **160 字处硬截断**，导致入院统一语音采集做 AI 拆块时现病史第 4–6 步（含一般情况）根本未传给模型；② 首次病程记录「病例特点」未像查房/日常病程/出院记录那样附带 2–3 行基本生命体征与心肺腹查体概括模板，且原首程 AI 提示词写着“无鉴别意义的常规阴性项不必写入”，容易引导模型在生成病例特点时遗漏基本查体概括。
- **核心实现变更**：
  1. **补齐规范临床模板与质控要点（`ClinicalTemplateCatalog.kt` / `ClinicalQualityGuard.kt`）**：
     - 在「入院记录 → 现病史」新增 `HPI_GENERAL_CONDITION_TEMPLATE`（`患者自发病以来，一般情况可，精神状态良好，饮食、睡眠正常，大小便无明显异常，体力无明显下降，近期体重无明显增减。`）及防前后矛盾提示；
     - 在「首次病程记录 → 病例特点」新增 `CASE_SUMMARY_PE_TEMPLATE`（与查房/日常病程保持统一的 2–3 行生命体征、神志、双肺、心脏、腹部及双下肢查体概括常规模板）；
     - 同步更新 `ClinicalQualityGuard.kt` 现病史质控并补齐 `CASE_SUMMARY` 病例特点质控要点。
  2. **编辑器「填入正文」纯净插句升级（`ClinicalTemplateCatalog.extractInsertableTemplateAction` / `BlockEditorScreen.kt`）**：
     - 识别现病史「一般情况常规模板：」、病例特点「查体概括常规模板：」以及既往/个人/婚育/家族史/体格检查的常规模板段，按钮自动显示为 **`填入一般情况`** / **`填入查体模板`** / **`填入模板`**，点击仅在光标处插入纯净可入病历的模板正文，不混入写作教学提纲与括号提示。
  3. **修复 AI 截断与升级 3 组默认临床提示词（`AiPolishClient.kt` / `AiPolishStore.kt` / `LiteWorkspaceViewModel.kt` / `AiSettingsScreen.kt`）**：
     - 修复 `compactTemplateHintForAdmissionSplit()` 对 `SectionKeys.HPI` 的 160 字截断问题，确保一般情况常规模板完整透传给 API 直连与手机 AI 接力；`LiteWorkspaceViewModel.executeFirstCourseAiGenerate()` 为空白 `templateHint` 的首程病例特点补齐默认查体概括模板兜底；
     - 升级 `DEFAULT_BLOCK_POLISH_PROMPT`、`DEFAULT_ADMISSION_SPLIT_PROMPT`、`DEFAULT_FIRST_COURSE_PROMPT`：现病史拆分/润色要求末尾按一般情况常规模板规范收尾并自动剔除与前文阳性症状冲突表述；首程病例特点要求保留 2–3 行基本生命体征与心肺腹/双下肢查体概括（阳性前置替换、未测数值保留 `___`，禁照抄入院长查体亦禁省略查体）；同步加入 `KEY_PROMPT_CLINICAL_TEMPLATE_MIGRATED_V3` 无损迁移（不覆盖用户手改提示词）。
  4. **老用户本地模板树与已有患者无损升级（`ClinicalTemplateStore.kt` / `PatientNotesStore.kt`）**：
     - 模板库 `CURRENT_SCHEMA_VERSION` 升至 `4`，对未手改的旧版默认现病史/病例特点自动无损升级，用户自建/手改模板完整保留；
     - `PatientNotesStore.loadFromDiskLocked()` 同步刷新已有患者档案中仍严格等于旧版默认的 `templateHint`，确保老患者开箱即生效；
     - 同步在 `DevlogDigestSheet.kt` 追加 `2026-12-18` 摘要、`LiteWorkspaceDialogs.kt` 同步默认回退版本，新增 7 项 JVM 单测（`ClinicalTemplateSchemaTest` + `AiPolishClientTest`），按修订号递增 `android/app/build.gradle` 至 `versionName "4.10.1"` / `versionCode 40064`。
- **云端 CI 验证与产物核验**：
  - `Build Airkey Android APK`（Commit `1b4e174`，Run `50308080386`，4m38s）：离线脚本与像素精灵图双 `--check` + 9 组 JVM 单元测试 + R8 打包一次全绿，产出 `Airkey-Bidirectional-v4.10.1.apk`（`versionCode 40064`，6,089,416 B / ~5.8 MB，SHA-256 `ea50c43f85c44dca5b59a18f7d90b556dcb07846581da7f43a803e70d1abc340`），已拉回本机 `dist/airkey-bidirectional-apk/` 完成 `shasum -a 256 -c SHA256SUMS.txt` 校验 `OK` 并确认 4 份离线脚本与双宠物图集完整入包（固件沿用 `dfc2200` Run `47873596786`，PC 脚本沿用 `1883942` Run `47872763448`；待真机装包复测新模板与 AI 输出效果）。

---

## 2026-12-08（续）｜AI 按键升级 Material 3 分裂按钮全端统一与设置页角落按日期开发摘要（Commit `122a2ae` / `v4.10.0`）

- **真机截图反馈与痛点定位**：
  - 真机切换到「手机 AI 接力」模式后，极简首页、沉浸输入与单块编辑页底部三按钮（`[📱 接力...] + [📱] + [发送]`）因 `OrionActionButton` 默认 `24dp` 宽水平内边距与 `56dp` 独立圆钮挤占导致文字被截成 `接...` / `接力...`，且左右两个 AI 按钮同为 `PhoneAndroid` 图标难以区分；同时编辑页键盘收起态上方快捷栏还存在第 3 枚重复的 `📱 手机AI` 胶囊，入院拆块与病程/评估/沟通横幅也存在同样双手机图标撞车；
  - 另需在设置页角落提供一个安静、精简的按日期开发摘要入口，方便随时回看演进记录。
- **核心实现变更**：
  1. **Material 3 分裂按钮全端统一（`ExpressiveComponents.kt` / `KeyboardTabScreen.kt` / `BlockEditorScreen.kt` / `BlockWorkspaceScreen.kt` / `ExternalAiRelaySheets.kt`）**：
     - 新增 `OrionAiSplitActionButton`（56dp 高度，与 `OrionActionButton` 严格对齐：`28dp` 外圆角 + `6dp` 内圆角 + `2dp` 分割缝 + `38dp` 窄尾翼 `▾`）、`OrionCompactAiSplitButton`（34dp 紧凑版）与 `resolveSplitAiButtonLabel()`：接力模式去除冗余 `接力·` 前缀直显简短目标名（`GPT` / `Gemini` / `DeepSeek` / `豆包` / `选 AI` / `分享`），API 模式超长场景文案自动收敛为 `AI 润色` / `AI 生成`（编辑器顶部 AI 规则提示条保持完整规则名不变）；左主区单点执行默认 AI、长按或点击右尾翼 `▾` 弹出 AI 切换/手机接力选择面板（`ExternalAiAppPickerSheet` 已配 API 时标题同步切换为「切换 AI / 手机接力」）；
     - 极简输入首页、沉浸/单块编辑页底部全面改为「AI 分裂按钮 + 发送到电脑」双主区布局（同步开放 `OrionActionButton` 可选 `contentPadding` 收紧至 `16dp`）；编辑页键盘收起态移除上方重复的 `手机AI` 胶囊，键盘弹起单行工具栏同步区分图标（接力模式下辅助切换胶囊改为 `SyncAlt` + `换AI`）；入院拆块与病程/评估/沟通横幅同步换用 `OrionCompactAiSplitButton`，彻底消除全端双手机图标撞车。
  2. **设置页角落按日期开发摘要（`DevlogDigestSheet.kt` / `SettingsTabScreen.kt` / `LiteWorkspaceViewModel.kt` / `LiteKeyboardActivity.kt` / `LiteWorkspaceDialogs.kt`）**：
     - 新增纯离线 `DevlogDigestSheet.kt` 与 `AirkeyDevlogDigests`（按日期倒序精简汇总 `2026-12-01` 至 `2026-12-08` 共 7 个开发日里程碑）；
     - 在 `SettingsTabScreen` 首页右下角新增低调入口 `Airkey v4.10.0 · 开发摘要 ›`，同时将右上角版本号胶囊设为可点触发；`LiteWorkspaceViewModel.showDevlogDigestSheet` 纳入 `hasActiveModalOverlay` 确保抽屉弹出时像素宠物自动暂停隐藏。
  3. **单测与语义化升版**：新增 `AiSplitAndDevlogTest.kt`（9 组 JVM 单元测试覆盖分裂按钮标签收敛与开发摘要日期倒序完整性校验）；按新增特性递增 `android/app/build.gradle` 至 `versionName "4.10.0"` / `versionCode 40063`。
- **云端 CI 验证与产物核验**：
  - `Build Airkey Android APK`（Commit `122a2ae`，Run `47966993430`，3m49s）：离线脚本与像素精灵图双 `--check` + 9 组 JVM 单元测试 + R8 打包一次全绿，产出 `Airkey-Bidirectional-v4.10.0.apk`（`versionCode 40063`，6,089,416 B / ~5.8 MB，SHA-256 `2aeb0cbc258c6b4d8a9d034e69ab80a283bcc8e36cfedb8e64993169e943bd8e`），已拉回本机 `dist/airkey-bidirectional-apk/` 完成 `shasum -a 256 -c SHA256SUMS.txt` 校验 `OK` 并确认 4 份离线脚本与双宠物图集完整入包（固件沿用 `dfc2200` Run `47873596786`，PC 脚本沿用 `1883942` Run `47872763448`；待真机装包复测按钮视觉与开发摘要抽屉）。

---

## 2026-12-08｜全栈审阅优化与 Phase 1+2 深度加固（固件 + Android + PC 工具 + CI 门禁）（Commits `1883942`..`c171d52` / `v4.9.1`）

- **背景与范围**：
  - 在 `v4.6.0`–`v4.9.0` 连续落地 Windows 翻译钩子粘贴加速、像素陪伴宠物（默认蜡笔小新 + 小橘猫）与手机 AI App 一键接力后，对全栈四端（ESP32-S3-Zero 固件、Android 客户端、Win/Mac 完整与离线精简脚本、GitHub Actions CI）进行深度审阅，并一次性执行 Phase 1 + Phase 2 稳定性、并发安全、低功耗与边界缺陷加固（保持 3 项有意设计边界不变、保持默认宠物皮肤 `shinchan` 蜡笔小新不变、留在 `feat/airkey-encoding-icon` 暂不合入 `main`）。
- **核心变更**：
  1. **ESP32-S3-Zero 固件（`firmware/main/{protocol_core,bridge,rgb_led}.*` + `test_protocol_core.c`）**：
     - `protocol_core`：环形缓冲升级为 1–2 次 `memcpy` 并新增 `airkey_rb_pop_bulk`；`airkey_parse_uint_strict` 拦截控制空白（修复 `\v-1` 绕过）；临床上下标降级表补全 `₅..₉`/`⁰`/`⁴..⁹`/`⁺`/`⁻`；`airkey_hook_b32_to_usage` 补越界保护；`airkey_b64_decode` 严格按 RFC 4648 校验 4 字符块与非零填充位；新增 `airkey_is_ble_stop_packet(..., at_line_start)` 防止 BLE MTU 拆包在行中误把正文 `STOP\n` 当急停；
     - `bridge.c` & `rgb_led.c`：`trigger_emergency_stop` 在互斥锁内原子清空旧缓冲并递增 `s_stop_seq`，`data_task` 不再二次清空，防止急停后立即下发的配置恢复指令被吞；钩子帧在 `F19` 与 `F20` 间急停时通过 `hid_press_force_close_f20()` 强制补发 `F20` 防电脑端卡住 1.5s；低 MTU=23 场景自动拆分 `STATUS:CAPS`、`STATUS:PASTE`、`STATUS:NUMLOCK` 与 `DBG:`；新增 `tud_mount_cb`/`tud_umount_cb` 快速清理 KVM 瞬断状态；消除 24.85 天 32-bit tick 回绕引发的 PC 租约复燃、OS 窗口重开与 RGB 误亮；敏感 `s_paste_buf`/`s_clip_buf` 全错误/退出路径清零；`safety_task` 改用 GPIO0 下降沿 ISR + 500ms 兜底、`rgb_led` 改用任务通知休眠；补齐 `s_state_spinlock` 跨任务快照与 `conn_handle` 校验。
  2. **Android 客户端（`v4.9.1` / `versionCode 40062`）**：
     - **手机 AI 接力与编辑体验**：`AndroidManifest.xml` 将 `LiteKeyboardActivity` 改为 `singleTask`；新增 `ExternalAiRelayPersistence`（`AtomicFile` + 30min 过期）并在 `onCreate` 处理 `ACTION_SEND` 前恢复，防国产 ROM 杀后台丢失 JSON 拆块上下文；`onWindowFocusChanged` 先查 `primaryClipDescription` 元数据（MIME + `timestamp`）去重，消除 Android 12–15 关闭应用内弹窗时反复弹剪贴板读取提示；忽略电脑 0x1237 自动复制指纹；`handleIncomingSharedTextIntent` 忽略 `FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY`；独立分享存新块改用 `来自手机AI HH:mm`（`SectionKeys.FREE`），填快速输入在分块模式下自动切入极简模式；`BlockEditorScreen` 去除重复的「手机 AI」按钮；`ExternalAiRelaySheets` 下移悬浮条避开顶栏并支持 JSON 预览卡点击展开/收起全文；`LiteKeyboardActivity` 入院 AI 回调读取 `PatientNotesStore` 实时快照避免 200ms 防抖脏状态；
     - **BLE / 直连 HID / 存储 / AI 引擎 / 像素宠物**：`BoardBleManager` 增加每操作独立 `activeOpToken` 超时防误杀新操作、`stopEpoch`/`pendingStopAckCount` 防迟到 `OK:STOPPED` 误取消恢复指令、瞬发粘贴取消/超时自动发 `STOP` 防粘贴+打字双写、低 MTU 下 macOS 自动切码等待 `STATUS:CAPS=HOOK` 抵达不再锁死；`HidDeviceManager` 加 `proxyConnecting` 防 `onResume` 代理连接泄漏；`TypingEngine`/`KeyboardRuntime`/`OutputSessionController` 在互斥锁内原子覆盖模式与速度并保存手机 HID `sendJob`；`AiPolishClient` 异步断开 `HttpURLConnection` 防主线程阻塞、多 `{...}` 候选择优与嵌套对象展平；`AiPolishStore` 仅在确定性密钥损坏时删密文、保留 Keystore 瞬态错误密文；`PatientNotesStore` 写盘失败保留脏快照提示并拷贝模板 AI 字段；`PixelPetDockOverlay`/`PixelPetEngine` 修复手势异常与退后台后的 `Animatable` 残留、气泡顶部状态栏防裁切与非拖拽 `onDragEnd` 保护；
     - **单测扩充**：扩充 `ExternalAiRelayTest`、`AiPolishClientTest`、`PixelPetEngineTest`、`TypingEngineHookProtocolTest`。
  3. **PC 工具（Windows/macOS 完整与精简离线版）+ WebHID + 构建脚本**：
     - 修复全部 Windows `.bat` 及 `gen_android_bootstrap_assets.py` 因过早开启 `EnableDelayedExpansion` 导致路径含 `!` 字符时崩断的问题；
     - `Airkey_Hook_Win.bat` / `_Lite.bat`：修复 FSM 超时/溢出时间戳，粘贴加速保护图片/文件等非文本剪贴板不覆盖（降级逐字）、写入 `Win+V`/云剪贴板排除格式、连续多帧校验剪贴板序号防覆盖用户复制、`SendCtrlV` 校验物理修饰键与 `SendInput` 释放结果、队列上限 256 与退出线程等待 1500ms；
     - `Airkey_Clipboard_Win.bat` / `_Lite.bat`：退出先停监听线程再发 `Hello(0)`、Overlapped 超时检查迟到完成包不丢帧、规范 `0xCC` 换行与检测 UIPI 阻断、同步 Lite 版 4 处漂移；
     - `Airkey_Hook_Mac.command` / `_Lite.command`：`CFMachPortCreateRunLoopSource` 空指针防 SIGSEGV、每 2s 巡检休眠唤醒后重建 `CGEventTap`、`SIGHUP` 捕获、回调异常兜底与按 UID 隔离锁文件；
     - `Airkey_Clipboard_Mac.command` / `_Lite.command`：注册 `SIGTERM`/`SIGHUP` 退出清理 `Hello(0)`、大文本 45s 续租、`Cmd+C` 变更轮询与防 `[w]` 双发；
     - `tools/web/clipboard-debug.html` 增加 `sessionGen` 取消令牌与连接锁；`scripts/build_zero.sh` 自动清理过期 `sdkconfig`；重打 4 份纯 ASCII 离线资产（`5.5–8.7 KB`）。
  4. **CI 门禁加固（`.github/workflows/`）**：
     - `build-firmware.yml` 将 `build.needs` 改为 `[prepare, host-unit-tests]` 强制单测阻断构建；`build-android.yml` 收窄 Release Keystore 密钥作用域至仅 `Assemble` 步骤并新增 `gen_pixel_pet_sprites.py --check`；三条工作流均新增 `concurrency` 与 `fix/**` 触发，`verify-tools.yml` 补充 `trap` 清理临时目录。
- **云端 CI 排查与全绿产物核验**：
  - 首次推送 `1883942` 时 `Verify PC Scripts`（Run `47872763448`）与固件 `keyboard_only`/C99 单测一次通过；定位并修复 `bridge.c` 双向辅助函数前向声明顺序（`dfc2200`）及 Android 新增单测 3 处常量/类型签名（`dfc2200` + `c171d52`）后三端全部转绿：
    - `Build ESP32-S3-Zero Firmware`（Commit `dfc2200`，Run `47873596786`）：产出 `ESP32-S3-Zero-zero_4mb-bidirectional_hid-merged.bin`（821,744 B，SHA-256 `c9b0e4392d5ae26222cf42d9dbced38d2de97ae72016d05ca5556de1326094b6`）与 `ESP32-S3-Zero-zero_4mb-keyboard_only-merged.bin`（811,648 B，SHA-256 `de70128924b12f86ed8e711a1574cf8959e0deb0a0dd071a0f93c4d4c540c07b`）；
    - `Build Airkey Android APK`（Commit `c171d52`，Run `47874267219`，4m53s）：产出 `Airkey-Bidirectional-v4.9.1.apk`（`versionCode 40062`，6,073,028 B，SHA-256 `5ccbd8c6251f3f92acc1d8629c3143219b12c34b7da518bd1ed39174eaff64fc`，已核验 4 份离线脚本与双宠物精灵图完整入包）；
    - `Verify PC Scripts`（Commit `1883942`，Run `47872763448`）：Windows 完整+离线 Lite 编译运行与 macOS 完整+离线 Lite + WebHID 全绿；
    - 以上 3 组产物均已拉回本机 `dist/` 并经 `shasum -a 256 -c SHA256SUMS.txt` 校验 `OK`；**真机烧录与初步验证**：已使用 `./scripts/flash_zero.sh` 将新版 `bidirectional_hid` 固件（`dfc2200`）刷入真实 ESP32-S3-Zero 并完成回读校验 `-- verify OK (digest matched)`，复位后 macOS 正常枚举 `Airkey Dual HID`（`0x303A:0x4012`）且新版 `Airkey_Clipboard_Mac.command --ping` Raw HID 握手正常（返回 `USB Raw HID 正常，但手机尚未连接蓝牙`）；手机端 `v4.9.1` 装包与 BLE/Windows 端到端联调待测。

---

## 2026-12-07（续八）｜新增手机 AI App「一键接力模式」：零 API 接力 ChatGPT / Gemini / DeepSeek / 豆包（Commit `b6c1e5b` / `v4.9.0`）

- **需求背景与共存架构**：
  - 医生手机上已安装 ChatGPT、Gemini、DeepSeek、豆包等消费级 AI App，但无 OpenAI / Gemini API Key，同时已在 Airkey 内配置好 DeepSeek API；在不破坏既有 DeepSeek API 直连、且不引入高风险无障碍脚本/WebView 破解的前提下，落地**方案 A：手机 AI App 一键接力闭环**，完整复用 Airkey 既有 9 大临床场景上下文拼装、去重与 JSON 拆块解析能力。
- **核心实现**：
  1. **提示词抽离与零冗余共用**：重构 `AiPolishClient.kt`，抽出 `AiPromptPayload`、`buildQuickPolishPrompt`、`buildClinicalBlockPrompt`、`buildAdmissionSplitPrompt`、`buildFirstCoursePrompt` 以及 `parseAdmissionJsonResult` / `parseFirstCourseJsonResult`，让 API 直连与外部 AI App 接力 100% 共用同一套临床上下文组装与结构化解析协议，`toExternalSingleMessage()` 自动合并全局系统提示词并附带防开场白/防 Markdown 约束；
  2. **接力核心引擎与 Android 11–15 包可见性**：新增 `clinical/ExternalAiRelay.kt`（定义 `AiExecutionMode`、`ExternalAiApp` 覆盖 `com.openai.chatgpt` / `com.google.android.apps.bard` / `com.deepseek.chat` / `com.larus.nova` / `每次选择` / `系统分享`，`ExternalAiRelayHelper` 实现已安装检测、总是先写剪贴板兜底 + 按偏好优先包定向 `ACTION_SEND` 预填 + 自动降级主界面打开 + SHA-256 指纹去重 + Markdown/`<think>` 清洗且保留 `___` 临床空白占位符）；`AndroidManifest.xml` 声明零运行时权限 `<queries>` 并为 `LiteKeyboardActivity` 注册 `ACTION_SEND (text/plain)`「回填到 Airkey 病历」系统分享入口；
  3. **全链路状态编排与双路径回程闭环**：`LiteWorkspaceViewModel.kt` 新增挂起接力任务状态、防覆盖与手改冲突保护复用、单块/整批增量撤销复用及新建沟通自动生成防突兀跳出保护；`LiteKeyboardActivity.kt` 通过 `onWindowFocusChanged(true)`（延迟 140ms 适配 Android 10–15 剪贴板焦点策略）自动识别切回后的新剪贴板回复，并在 `onCreate`/`onNewIntent` 承接系统分享回传；
  4. **交互抽屉、悬浮条与 4 处快捷入口**：新增 `ui/expressive/ExternalAiRelaySheets.kt`（2×2 常用 App 接力选择抽屉、顶层悬浮接力等待条、支持单文本可编辑与 JSON 多块分块卡片预览及覆盖策略切换的回填抽屉、以及无挂起接力时的独立分享去向抽屉）；`AiSettingsScreen.kt` 新增 `0. 默认 AI 运行方式` 与默认接力 App / 优先分享预填开关（接力模式允许无 API Key 保存）；极简输入、分块/沉浸编辑器、入院拆块及病程/评估/沟通卡片的 AI 按钮旁均新增紧凑「手机 AI」快捷按钮，保持 DeepSeek API 默认直连时也能单次一键接力手机 AI；
  5. **单测与语义化升版**：新增 `ExternalAiRelayTest.kt` 覆盖模式枚举、无 Key 接力就绪、单消息合并、清洗保留 `___`、剪贴板指纹去重/超时守卫、首程 JSON 解析锁初步诊断及入院拆块共用协议；按新增特性递增 `android/app/build.gradle` 至 `versionName "4.9.0"` / `versionCode 40061`。
- **云端 CI 验证与产物核验**：
  - `Build Airkey Android APK`（Commit `b6c1e5b`，Run `47849693311`，5m38s）：资产 `--check` + 8 组纯 JVM 单元测试 + R8 打包一次全绿，产出 `Airkey-Bidirectional-v4.9.0.apk`（`versionCode 40061`，5.8 MB，SHA-256 `c27011d1a0bed157bd6087d869e87a6f602185ccb22baa91c2bffa86211ee1dd`），已拉回本机 `dist/airkey-bidirectional-apk/` 完成 `shasum -a 256 -c` 校验 `OK` 并确认 4 份离线脚本与双像素宠物图集完整入包（待真机装包联调实测 4 款外部 AI App 接力体验）。

---

## 2026-12-07（续七）｜新增默认「像素蜡笔小新」皮肤、双皮肤切换与双角色互动台词系统（Commit `9ac6272` / `v4.8.0`）

- **功能升级内容**：
  1. **导入 64×64 精细像素蜡笔小新精灵图并设为默认皮肤**：将 `Shinchan-Sprite-256x512.png`（25.8 KB，4 列 × 8 行，`64×64` 单帧，0 半透明噪点，脚底精准对齐 `y = 58`）入包至 `android/app/src/main/assets/pets/shinchan/sheet.png`；`PetSkinSpec` 新增 `shortLabel`、`displaySizeDp` 与 `groundingOverlapDp`（小新 `52dp/4.5dp`、小橘猫 `48dp/3dp`），`PcClipboardStore.getPixelPetSkinId` 默认切为 `"shinchan"`；
  2. **双角色专属台词包与单次轻点轮播**：新增 `ui/pet/PixelPetDialogues.kt` 隔离管理小新与小橘猫全部互动话语——小新支持 5 句单次轻点顺序轮播（小熊饼干、误会啦、喜欢吃青椒吗、最有礼貌的那一面、夏听雨和 Gemini 彩蛋）、趴地打盹台词（「我在等漂亮大姐姐经过。你别挡住我啦！」）、拖拽松手落地台词与小新口吻业务状态提示；小橘猫同步补齐全套猫咪轮播/趴睡/落地台词；
  3. **双行自适应防截断气泡与外观设置双皮肤切换**：`PixelPetStatusBubble` 放宽至 `252.dp`、`maxLines = 2` 居中排版并按文案长度动态计算停留时长（`2.2s–3.8s`）；`SettingsTabScreen` 的「外观与主题 → 像素陪伴宠物」升级为小新 / 小橘猫双卡片实时动态预览切换与签名台词展示，主屏摘要动态反映当前角色；
  4. **单测扩充与语义化升版**：扩充 `PixelPetEngineTest.kt` 覆盖单点顺序轮播、双皮肤趴睡与拖拽落地台词验证，按新增特性递增 `android/app/build.gradle` 至 `versionName "4.8.0"` / `versionCode 40060`。
- **云端 CI 验证与产物核验**：
  - `Build Airkey Android APK`（Commit `9ac6272`，Run `47842045274`，3m25s）：资产 `--check` + 7 组纯 JVM 单元测试 + R8 打包一次全绿，产出 `Airkey-Bidirectional-v4.8.0.apk`（`versionCode 40060`，5.7 MB，SHA-256 `9b3cf421e8c13ab7662b9c2362f2c8e29a40cd4b895f09cebf5ae7b41839f895`），已拉回本机 `dist/airkey-bidirectional-apk/` 完成 `shasum -a 256 -c` 校验 `OK`，并确认 `shinchan/sheet.png`（25,821 B）与 `orange_cat/sheet.png`（3,131 B）双图集完整入包（待真机装包实测）。

---

## 2026-12-07（续六）｜像素小橘猫拖拽浮升至指尖上方防拇指遮挡（Commit `3913613` / `v4.7.1`）

- **真机测试反馈与优化**：
  - 真机实测 `v4.7.0` 反馈：用手指拖拽小橘猫时，48dp 宠物本体直接贴在指尖下方，会被拇指挡住看不到拎起晃荡动画；
  - 修改 `PixelPetDockOverlay.kt`：拖拽触发时通过独立 `graphicsLayer` 动画将小橘猫平滑浮升至指尖上方 `56.dp` 并轻微放大至 `1.15×`（不扰动外层手势坐标系），顶部拖拽边界同步预留 `56.dp` 状态栏余量防裁切；松手瞬间通过 `CoroutineStart.UNDISPATCHED` 将当前浮升位移无缝并入 `dropDeltaY`，从浮起位置直接双轴弹簧落回底部药丸上沿，零跳变、取消/暂停安全复位；
  - 按修订号递增 `android/app/build.gradle` 至 `versionName "4.7.1"` / `versionCode 40059`。
- **云端 CI 验证与产物核验**：
  - `Build Airkey Android APK`（Commit `3913613`，Run `47833192437`，5m21s）：全绿通过，产出 `Airkey-Bidirectional-v4.7.1.apk`（`versionCode 40059`，5.7 MB，SHA-256 `bc6881fe937dc2cf5960ec94f761c113d60fa5abd8968759411ab6b02e944281`），已拉回本机 `dist/airkey-bidirectional-apk/` 并完成 `shasum -a 256 -c` 校验 `OK`（待真机装包复测拖拽观感）。

---

## 2026-12-07（续五）｜Android 端底部药丸像素小橘猫陪伴宠物（Commits `c2d5ee6` + `1c7f351` / `v4.7.0`）

- **需求与零侵入架构设计**：
  - 参考底部输入栏像素陪伴宠物交互，为 Airkey Android 端新增默认开启的**像素小橘猫**，紧贴 `OrionFloatingPillDock` 悬浮药丸导航栏上沿落脚，跨主 Tab 展示并在软键盘弹起、进入全屏二级页或打开弹窗/底部抽屉时自动隐藏/暂停；
  - 严格隔离跨端与核心链路：零改动固件、`tools/` 与 `assets/pc_scripts/`，宠物模块作为纯只读观察者读取 `boardState`、`phoneHidState`、`outputProgress`、`aiPolishing`/`aiBatchBusyScope`、`latestClip?.id` 与 `banner.tone`，绝不写入 BLE/发字/病历存储。
- **实现内容**：
  1. **零依赖像素精灵图资产**：新增 `scripts/gen_pixel_pet_sprites.py`（纯 Python `struct + zlib`，支持 `--check` 校验与双主题预览）生成 `android/app/src/main/assets/pets/orange_cat/sheet.png`（`128×256` PNG / 3.1 KB，`32×32` 单帧 × 4 列 × 8 行：端坐摇尾眨眼、漫步、Bongo Cat 迷你键盘快敲、AI 思考发光灯泡、开心起跳冒爱心、蜷缩打盹 `zZ`、竖耳炸毛感叹号告警、拎起后颈垂爪晃荡）；
  2. **纯 Kotlin 状态机与 JVM 单测**：新增 `ui/pet/PixelPetModels.kt` 与 `PixelPetEngine.kt`（优先级 `DRAGGED > REACT > TYPING > THINKING > ALERT > CELEBRATE > SLEEP > WALK/IDLE`，冷启动不误庆祝历史剪贴板、急停不误报发送完成、1D 轨道动态缩放钳制、空闲/未连降频休眠），并新增 `PixelPetEngineTest.kt` 覆盖全状态转移与边界条件；
  3. **零重组 Compose 渲染与手指拖拽**：新增 `PixelPetAssets.kt`（`inScaled = false` IO 异步解码缓存）与 `PixelPetDockOverlay.kt`（`Canvas` + `FilterQuality.None` 最近邻裁剪、水平镜像复用、`Lifecycle.State.RESUMED` 自动停帧、夜间深色/OLED 轻柔降亮；仅 `48×48dp` 本体通过 `PointerInputScope.awaitPointerEventScope` + `LayoutCoordinates.localToRoot` 防抖处理轻点短气泡与 2D 全屏拎起拖拽，松手以双轴弹性动画落回药丸对应水平安全落点，空白区 100% 穿透）；
  4. **主界面挂载与外观设置接入**：`OrionFloatingPillDock` 新增 `onPillMetricsChanged` 动态上报药丸实测宽度与顶边高度（适配 3 Tab/4 Tab、`configChanges` 不重建与各类导航栏）；`LiteWorkspaceViewModel` 新增 `hasActiveModalOverlay`；`PcClipboardStore` 仅持久化低频外观偏好（开关/行为模式/皮肤 ID）；`SettingsTabScreen` 的「外观与主题」子页新增「像素陪伴宠物」分组（开关 + 动态小橘猫预览 + 「漫步互动 / 安静停靠」切换），版本号按次版本递增至 `v4.7.0`（`versionCode 40058`）。
- **云端 CI 验证与产物核验**：
  - 首次推送 `c2d5ee6`（Run `47829650123`）因 Compose BOM 下 `awaitEachPointer` 导入差异报错，提交 `1c7f351` 改用核心成员 `PointerInputScope.awaitPointerEventScope` 后重跑一次全绿；
  - `Build Airkey Android APK`（Commit `1c7f351`，Run `47830164220`，3m56s）：离线脚本 `--check` + 7 组纯 JVM 单元测试 + R8/shrinkResources 打包全绿，产出 `Airkey-Bidirectional-v4.7.0.apk`（`versionCode 40058`，5.7 MB，SHA-256 `0a9986def1b8514820c314f7517c3caa7ed52731392b216093c11a3065bf0de0`），已拉回本机 `dist/airkey-bidirectional-apk/` 完成 `shasum -a 256 -c` 校验 `OK` 并确认 `assets/pets/orange_cat/sheet.png`（3,131 B）完整入包（固件沿用 `0947515` Run `47734575244`，PC 脚本沿用 `ecb6a4a` Run `47822536711`；待真机装包实测）。

---

## 2026-12-07（续四）｜Windows 翻译钩子方案 A 升级：平滑逐字 / 粘贴加速二选一与 `OK/丢帧` 状态提示（Commit `ecb6a4a` / `v4.6.0`）

- **医院真机与 HIS 实测诊断**：
  - 在医院 Windows 电脑与 HIS 病历系统真机实测确认：① 该 HIS 病历控件本身屏蔽所有 Windows `Alt + 小键盘` 组合码（实体键盘手工按 `Alt+45217 / 50403 / 020320` 均无响应），纯 GBK Alt 码不适用于该套 HIS；② **双向剪贴板助手（`Airkey_Clipboard_Win.bat`）表现极佳、整段秒贴无卡顿**，为该电脑日常首选；③ 原版钩子模式（`Airkey_Hook_Win.bat`）在 100–200 字正常，但 1000 字配合 8/10 档出现长时间不显示/阻塞；
  - 根因定位：原钩子脚本以 60 INPUT（30 字）/ 2ms 间隙连续猛冲 `SendInput(KEYEVENTF_UNICODE)`，不仅把老 HIS 控件的 `WM_PAINT` 重绘憋死，其发出的 2,000 次模拟按键还会反向重新触发钩子自身的 `WH_KEYBOARD_LL` 回调，与板子 8–10 档高速发来的 10,000+ 次物理按/抬事件挤在同一条消息链上导致超时或 CRC 静默丢帧；经评估固件层 48B 分帧与 1000Hz 轮询已接近平衡上限，无需改固件/重刷板子，仅升级电脑端脚本即可显著改善。
- **方案 A 升级内容（同步覆盖完整版与极简离线版）**：
  1. **平滑节拍逐字输入（默认，不占剪贴板）**：`tools/windows/Airkey_Hook_Win.bat` 与 `scripts/offline_templates/Airkey_Hook_Win_Lite.bat` 将 `SendInput` 批次调优为每批 16 INPUT（8 字）+ 12ms 呼吸间隙（帧尾补 8ms 喘息），并为 `Enter`/`Tab` 补齐硬件扫描码，消除老 HIS 逐字重绘阻塞；
  2. **托盘右键二选一开关「粘贴加速 (`Ctrl+V`)」**：与平滑逐字互斥切换；后台工作线程切为 `ApartmentState.STA`，开启后自动合并队列积压多帧、规范 `\r\n` 换行、暂存原剪贴板纯文本并发送带 `MAGIC_EXTRA_INFO` 与硬件扫描码（`0x1D`/`0x2F`）的 `Ctrl+V`（留 110ms 供 HIS 读取）；当所有帧收完且空闲 ≥260ms、同时 `GetClipboardSequenceNumber()` 未被用户改写时自动还原原剪贴板；若剪贴板被外部程序锁定，自动无感降级为平滑逐字输入绝不丢字；
  3. **托盘悬停 & 右键菜单实时 `OK / 丢帧` 提示**：在托盘悬停文案（严格截断 ≤63 字符防 WinForms 越界）和右键顶部状态项实时展示当前模式与 `OK / 丢弃` 帧数；CRC 校验丢帧时弹出 15 秒限频提醒建议将手机速度调至 6–7 档；
  4. **资产重建、CI 增强与语义化升版**：重新生成 `android/app/src/main/assets/pc_scripts/Deploy_Airkey_Hook_Win.bat`（7,469 B / 88 行，纯 ASCII + CRLF），更新 `OutputSessionController.kt` 部署说明与 `.github/workflows/verify-tools.yml` 校验断言，递增 `android/app/build.gradle` 至 `versionName "4.6.0"` / `versionCode 40057`。
- **云端 CI 验证与产物核验**：
  - `Verify PC Scripts`（Commit `ecb6a4a`，Run `47822536711`）：`windows-latest`（26s）与 `macos-latest`（8s）全绿，完整版自检、极简版解压编译与空白 `cmd`/Heredoc 仿真全部通过；
  - `Build Airkey Android APK`（Commit `ecb6a4a`，Run `47822536743`，5m37s）：资产 `--check` + 6 组 JVM 单元测试 + R8 构建全绿，产出 `Airkey-Bidirectional-v4.6.0.apk`（`versionCode 40057`，5.6 MB，SHA-256 `090ae1bb7467eb8091b8ab0fab87ab9fd879d98aa4fe3f2c28a17386b222dad7`），已拉回本机 `dist/airkey-bidirectional-apk/` 并经 `shasum -a 256 -c SHA256SUMS.txt` 校验 `OK`（固件沿用已刷机全绿 Commit `0947515` Run `47734575244`；待装包并重部署新版钩子脚本后在医院 HIS 实测）。

---

## 2026-12-07（续三）｜默认开启防中文输入法截胡（`ASCII_ALT`）与修复向导 GBK 试打（Commit `3d29048` / `v4.5.1`）

- **真机测试反馈与根因定位**：
  - 在 Windows 中文输入法常驻环境下真机实测 ESP32-S3-Zero 双向固件（`0947515`）+ `v4.5.0`：主输入框开启「防中文输入法截胡 (`ASCII_ALT`)」后中英文均可直接上屏、不弹拼音候选框，但电脑适配向导里的「一键试打测试（发『你好Airkey』）」仍会弹出中文输入法悬浮框；
  - 查明根因：`OutputSessionController.sendGbkProbeSample()` 硬编码了 `asciiAltEnabled = false`，强制临时关闭了防截胡导致英文部分 `Airkey` 被输入法截进拼音框。
- **修复与优化**：
  - `OutputSessionController.kt`：`sendGbkProbeSample()` 改为 `asciiAltEnabled = true`，保证向导试打在中文输入法状态下同样直出 `你好Airkey`；
  - `PcClipboardStore.kt` / `LiteKeyboardActivity.kt` / `SettingsTabScreen.kt`：将 `isAsciiAltEnabled()` 默认值改为 `true`（保持开关记忆，离线部署脚本期间仍临时切 `false` 结束后自动恢复），更新设置项副标题说明；
  - `android/app/build.gradle`：按修订号递增至 `versionName "4.5.1"` / `versionCode 40056`（固件零改动无需重刷）。
- **云端 CI 验证与产物核验**：
  - `Build Airkey Android APK`（Commit `3d29048`，Run `47799360558`，4m51s）：全绿，产出 `Airkey-Bidirectional-v4.5.1.apk`（`versionCode 40056`，5.6 MB，SHA-256 `98951686d6ed9ef0b13ad4a46b356444102a430d6799a3462eee9e555da803fb`），已拉回本机 `dist/airkey-bidirectional-apk/` 并经 `shasum -a 256 -c SHA256SUMS.txt` 校验 `OK`（待装包复测向导试打）。

---

## 2026-12-07（续二）｜默认极简模式、精简通用模板库、默认 8 档速度与真机固件烧录（Commit `0beb7ab` / `v4.5.0`）

- **产品体验调整**：
  1. **启动默认极简模式 + 开关记忆**：`PcClipboardStore.isMinimalModeEnabled()` 默认值改为 `true`，`LiteKeyboardActivity.minimalMode` 初值同步为 `true` 防冷启动首帧闪烁；用户手动切换临床分块模式或极简模式照常持久记忆；
  2. **内置模板库精简为仅「通用科室 → 通用模板」**：重构 `ClinicalTemplateCatalog.kt` 与 `ClinicalQualityGuard.kt`，删除内置「心血管内科」科室及 7 个心内专病模板，完整保留「通用科室 → 通用模板」及其下全部 9 类通用临床文书分类；`ClinicalTemplateStore.kt` 升级 `CURRENT_SCHEMA_VERSION = 3`，老版本升级时自动移除旧内置 `dept_cardiology` 且完整保留「通用科室」与用户自建科室（外部手动导入备份不受影响），`PatientNotesStore.kt` 兼容旧档案平滑归并至通用模板；
  3. **默认打字速度提升至 8 档**：新增 `TypingEngine.DEFAULT_SPEED_LEVEL = 8`，统一替换 `LiteKeyboardActivity` / `OutputRouter` / `KeyboardRuntime` / `TypingEngine` 原默认 `5` 档并更新 `SettingsTabScreen` 提示文案；
  4. **单测与语义化升版**：在 `ClinicalTemplateSchemaTest` 与 `TypingEngineHookProtocolTest` 新增默认 8 档、默认仅通用科室/9 类通用文书、以及 v2→v3 迁移清理断言；递增 `android/app/build.gradle` 至 `versionName "4.5.0"` / `versionCode 40055`。
- **真机烧录与云端 CI 验证**：
  - 本机使用 `./scripts/flash_zero.sh -p /dev/cu.usbmodem1101` 将新版双向固件 `ESP32-S3-Zero-zero_4mb-bidirectional_hid-merged.bin`（Commit `0947515`，SHA-256 `44a2b2376087d2f46ee11f4de5b254cd6ae41842dca236baa434aa2093ea320a`）刷入真实 ESP32-S3-Zero 并完成回读校验 `-- verify OK (digest matched)`（已清除覆盖 `0x000000..0x0CDFFF`，含旧固件与 NVS）；
  - `Build Airkey Android APK`（Commit `0beb7ab`，Run `47772078410`，5m26s）：资产 `--check` + 6 组 JVM 单元测试 + R8 构建全绿，产出 `Airkey-Bidirectional-v4.5.0.apk`（`versionCode 40055`，5.6 MB，SHA-256 `a48f6b1b5f0350bd7d289126a307004a0e4ca67f2aacb862fcabe16fb3e7f5d8`），已拉回本机 `dist/airkey-bidirectional-apk/` 并经 `shasum -a 256 -c SHA256SUMS.txt` 校验 `OK`（待板子复位与手机装包后真机实测）。

---

## 2026-12-07（续）｜全栈架构与代码深度审查整改（Batches 1–6，Commits `c2324eb`..`d8029b5` / `v4.3.1` → `v4.4.0`）

- **审查范围与有意设计边界**：
  - 对 ESP32-S3-Zero 固件、Android 客户端、Windows/macOS 完整与极简离线脚本、离线资产生成器、本地构建/烧录脚本与 GitHub Actions CI 进行了全面逐文件架构与安全审查，并按 6 个批次完成系统整改；
  - 按产品定位明确保持 3 项有意设计不变：① BLE 即插即用零鉴权零加密；② 病历与剪贴板本地明文 JSON 存储；③ 云端 AI 原文直传与新建沟通默认自动生成。
- **6 个批次核心变更汇总**：
  1. **Batch 1 — P0 数据安全与关键缺陷（`c2324eb` + `03ed8ae` / `v4.3.1`）**：
     - `OutputSessionController.kt`：捕获 `TimeoutCancellationException` 使瞬发粘贴超时能正确降级极速打字；离线部署支持手机直连蓝牙 HID 部署翻译钩子、增加安全文件名校验与 `EOF_AK` 哨兵检查、Windows PowerShell 启动停顿提升至 `3.2s`；
     - `BlockWorkspaceScreen.kt` / `LiteKeyboardActivity.kt`：修复不同栏目下新建空白块误写回 `ADMISSION`；SAF 导出全部使用 `"wt"` 模式截断写入，并通过 `SavedStateHandle` + `cacheDir/saf_exports` 暂存防进程被杀留下 0 字节空文件；
     - `BoardBleManager.kt` & `PatientNotesStore.kt`：修复 `connectAndWait` 回调丢失竞态；`PatientNotesStore` 改为非守护单线程写入执行器并在退后台/销毁时 `flushSync()`；
     - `.github/workflows/build-firmware.yml` & `build-android.yml`：消除 `${{ inputs.* }}` Shell 注入风险，Android CI 支持可选固定 `ANDROID_KEYSTORE_*` Release 签名并清理临时密钥库。
  2. **Batch 2 — ESP32-S3-Zero 固件并发、BLE 与协议加固（`2dbebf1`）**：
     - `bridge.c`：保留 Windows USB 挂载初期 LED 报告防止误判 OS；修复 `usb_keepalive_task` 有符号滴答回绕；新增 `s_hid_failed` 快速失败；将 Raw HID 应答迁移至 8 槽 `s_raw_rsp_queue` + 独立 `raw_rsp_task`（不再阻塞 `tusb_tsk`）；新增 `s_conn_gen`/`s_disconnect_seq`/`s_ind_in_flight` 杜绝跨连接 Indication 串扰；环形缓冲改用 C11 原子操作与 `portMUX` 自旋锁；CRC-16 升级为 256 项查表；敏感剪贴板缓冲释放/清零保护；`parse_uint_strict`、`1.5s` NVS 防抖保存、`CFG_TUD_HID >= 2` 编译期断言、静态 `s_gatt_rx_tmp` 与 UTF-8 扫描响应截断保护。
  3. **Batch 3 — PC 助手、翻译钩子、离线模板与工具脚本（`98588c7`）**：
     - Windows/macOS 完整版与极简离线版共 8 份脚本统一加固：每用户私密锁文件防多用户共享 `/tmp` 碰撞、`SendInput` 错误提示与 `VK_PROCESSKEY` 过滤、Mac `osascript` 通过 `argv` 传参防注入、统一 UTF-8 读写、WebHID 48KB 载荷上限与安全 `textContent`、`gen_android_bootstrap_assets.py` 新增 `--check` 一致性校验并重打 4 份离线资产、`flash_zero.sh` 多镜像防误刷、`build_zero.sh` 参数完整性校验、`serve.sh` 仅绑定 `127.0.0.1`。
  4. **Batch 4 — Android 核心通信、AI 安全、存储与并发（`7c81150`）**：
     - 抽取共享 256 项查表 `Crc16Ccitt.kt` 消除 3 处重复实现；`BoardBleManager.kt` 增加 2.5s GATT 队列看门狗、1.5s MTU 回退发现服务、异常中止清理队列并补发 `STOP`、按 MAC 250ms 扫描节流及 `0x1237` 退订回滚；
     - `AiPolishStore.kt` 实现 Android Keystore 密钥失效自动删键重建，拒绝静默明文回退并透出 `keyStoreWarning`；`AiPolishClient.kt` 强制仅 HTTPS、禁用 3xx 重定向、校验 API Key 换行/控制字符、以域名后缀匹配替代子串匹配、推理模型正则加词边界、剥离未闭合 `<think>` 并在 HTTP 400 降级重试中保留 JSON 截断拦截；
     - `PcClipboardStore.kt` 移除未认证 Intent 明文回传改用进程级防伪 `nonce`、API 33+ 标记 `ClipDescription.EXTRA_IS_SENSITIVE`、新增「隐藏后台通知正文预览」开关，三大 Store 均去除 `!file.exists()` 短路以保留 `AtomicFile` `.bak` 自动恢复；
     - `ClinicalTemplateStore.kt` 升级 `{ "schemaVersion": 2, "departments": [...] }` 包装格式（兼容 v1 裸数组）、5MB 导入上限、导入冲突「另存为副本 / 覆盖同名」弹窗与非守护写盘 `flushSync()`；
     - `HidDeviceManager` / `KeyboardRuntime` / `TypingEngine` 串行化状态机并支持取消补发 `F20`；`LiteWorkspaceViewModel` 统一按 `patientId` 互斥单块与批量 AI 并检测 `updatedAtMs` 弹出手改冲突确认框；清理未使用的 `BLUETOOTH_ADVERTISE` 权限。
  5. **Batch 5 — Android UI 架构、性能、无障碍与防跳光标（`ecb7dbc`）**：
     - `LiteConnectionActivity.kt` 接入 `LiteConnectionViewModel`、12s 手机直连超时与断连清理、400ms 扫描列表节流、经典蓝牙电脑设备优先筛选（含「显示全部」切换）及 `ActivityResultContracts`；
     - `BlockEditorScreen.kt` / `BlockWorkspaceScreen.kt` 改用本地 `TextFieldValue` + 200ms 防抖写回与 `blockExternalSyncVersion` 精确外部同步（彻底解决中文拼音组合输入跳光标），补齐 ≥10 字清空确认、AI 进行中返回确认与极简草稿持久化；
     - 全应用统一迁移至 `collectAsStateWithLifecycle()` 与 `ComponentActivity.enableEdgeToEdge()`；引入 `ExpressiveShapes` 单例缓存、`OrionMorphHero` 旋转下沉 `graphicsLayer` 零重组、浅色模式 WCAG AA ≥4.5:1 语义色、整行 `.toggleable` `Switch` 与 48dp 最小触控热区、删除死代码 `OfflineScriptDeploySheet`、`AiSettingsScreen` 未保存确认与 `BringIntoViewRequester` 场景直达。
  6. **Batch 6 — 模块化、自动化双端单测与 CI 供应链加固（`0947515` + `d8029b5` / `v4.4.0`）**：
     - 固件拆出纯 C99 `firmware/main/protocol_core.{h,c}` 与独立 `firmware/main/rgb_led.{h,c}`（`bridge.c` 精简 ~440 行），新增 `firmware/tests/test_protocol_core.c` 主机 ASan/UBSan 单元测试；
     - Android `LiteWorkspaceViewModel` 新增 `Channel<WorkspaceUiEvent>` 彻底解耦 Activity Toast 与切码回调；抽取 `ExpressiveSharedParts.kt` 复用的分段圆角缓存与 AI 错误提示条；新增 6 组纯 JVM 单元测试（`Crc16CcittTest` / `TypingEngineHookProtocolTest` / `OutputSessionControllerTest` / `AiPolishClientTest` / `ClinicalTemplateSchemaTest` / `PatientNotesLogicTest`）；收紧 `proguard-rules.pro`（APK 由 6.1 MB 降至 5.7 MB）；递增版本至 `versionName "4.4.0"` / `versionCode 40054`；
     - 三条 GitHub Actions 工作流全部补充 `pull_request` 触发、升级并全 SHA 锁定 v5 Actions 与 `espressif/idf:v5.2.2@sha256:782e5a5dc615adffea73f8c9461573b6cb20e39464e7f928f3df68f5f65bdad9`，并接入固件 C99 单测、Android JVM 单测、离线资产 `--check` 校验、`shellcheck` 与 macOS Heredoc 自动落盘仿真。
- **云端 CI 验证与产物核验（里程碑 `v4.3.1` + 终版 `v4.4.0` 双全绿）**：
  - 里程碑 `v4.3.1`（`03ed8ae`）：`Build Airkey Android APK` Run `47730970697`、`Build ESP32-S3-Zero Firmware` Run `47730526809`、`Verify PC Scripts` Run `47730526816` 全部成功；
  - 终版 `v4.4.0`（`0947515` + `d8029b5`，踩坑修复 `ExpressiveShapes` 的 `MaterialShapes.*.toShape()` 为 `@Composable` 扩展，改为纯单例 `CachedPolygonShape`）：
    - `Build Airkey Android APK`（Commit `d8029b5`，Run `47735027104`，4m33s）：6 组 JVM 单测 + 资产 `--check` + R8 打包全绿，产出 `Airkey-Bidirectional-v4.4.0.apk`（`versionCode 40054`，5.7 MB，SHA-256 `0bdf89e79205385b9b073772bd88878e8ae974d8df645c7335125bd5837937a9`）；
    - `Build ESP32-S3-Zero Firmware`（Commit `0947515`，Run `47734575244`）：C99 ASan/UBSan 单测（5s）与双 Profile 构建（各 2m5s）全绿，产出 `ESP32-S3-Zero-zero_4mb-bidirectional_hid-merged.bin`（824 KB，SHA-256 `44a2b2376087d2f46ee11f4de5b254cd6ae41842dca236baa434aa2093ea320a`）与 `ESP32-S3-Zero-zero_4mb-keyboard_only-merged.bin`（789 KB，SHA-256 `cd3e3cdb30861b658499e21864cc7dfa43f05663baaf1dbe42e9a34cd88ce1af`）；
    - `Verify PC Scripts`（Commit `0947515`，Run `47734575241`）：`windows-latest`（20s）与 `macos-latest`（9s）全绿；
    - 以上 3 组产物均已拉回本机 `dist/` 并经 `shasum -a 256 -c SHA256SUMS.txt` 校验 `OK`（尚未在真机硬件上完成刷机装包实测）。

---

## 2026-12-07｜设置页二级分类精简与仅首次使用 Win/Mac 电脑适配向导（Commit `d4f0a89` / `v4.3.0`）

- **用户痛点与产品设计**：
  1. **设置页过长不易查找**：原单列平铺设置页长达 ~4 屏，高频与低频选项混排且横向色板占满一整屏；按用户要求不增加多余搜索框，改为 **紧凑主屏（~1.2 屏）+ 4 个带实时状态摘要的二级子页**；
  2. **新手首次连 Win/Mac 不知何时免脚本、何时装剪贴板助手或翻译钩子，且老手不应被重复弹窗打扰**：新增 **仅首次使用引导一次** 的非阻塞轻引导条与交互式电脑适配向导，用过一次或检测到电脑助手上线后即永久隐藏，后续换新电脑时仍可从设置页置顶入口随时主动打开。
- **核心实现变更**：
  - **紧凑设置主屏 + 4 个分类二级子页（`SettingsTabScreen.kt` / `LiteWorkspaceViewModel.kt` / `LiteKeyboardActivity.kt`）**：
    - 主屏保留置顶「电脑适配向导与脚本部署」、临床模板库/AI 配置/极简模式，下方收敛为 4 个带实时摘要的分类子页入口（`连接与硬件诊断`、`打字、编码与速度`、`双向剪贴板`、`外观与主题`），接入 `BackHandler` 支持系统返回键退回设置主屏，切换 Tab 自动复位；
    - `打字、编码与速度` 子页核心区仅展示中文输入模式、打字速度滑杆与优先瞬发粘贴，将 4 项低频防误触微调（按系统自动切码、单行防回车、`ASCII_ALT`、实验性 `KEY_ROLL`）收进默认折叠区「进阶与防误触微调」。
  - **交互式 Win/Mac 电脑适配向导与仅首次轻引导条（`PcSetupWizardSheet.kt` / `OutputSessionController.kt` / `PcClipboardStore.kt` / `LiteWorkspaceDialogs.kt` / `BlockWorkspaceScreen.kt` / `KeyboardTabScreen.kt`）**：
    - `PcClipboardStore` 新增 `KEY_PC_GUIDE_COMPLETED` 持久化标记：完成向导、点击「知道了，不再提示」或检测到 `boardState.pcPasteReady == true` 后自动标为已完成，主输入页顶部 `FirstUsePcGuideBanner` 永久隐藏；
    - `OutputSessionController.sendGbkProbeSample()` 提供 Windows 一键试打测试（强制走纯键盘 GBK 绕过瞬发粘贴发送 `你好Airkey`，测试完毕自动还原开发板原模式）：正常出中文引导免脚本直打或按需升级双向剪贴板助手，出问号/乱码按需求清晰对比推荐「Windows 双向剪贴板助手（首选：0.2s 秒贴 + `Ctrl+Alt+C` 回传）」与「Windows 纯键盘翻译钩子（备选：不占剪贴板 / 纯单向）」；
    - macOS 分支跳过 GBK 测试，直接对比「macOS 双向剪贴板助手（首选：免辅助功能权限 + 0.2s 秒贴 + `Control+Option+C` 回传）」与「macOS 纯键盘翻译钩子（备选：不占剪贴板，首次需勾一次辅助功能）」；
    - `launchOfflineScriptDeploy()` 支持 `postDeployUnicodeMode` 闭环：部署完 Win/Mac 翻译钩子后自动将手机输入模式切为 `通用 · 钩子翻译`（`UMOD:4`），部署双向剪贴板助手页内实时显示 `pcPasteReady` 绿灯上线反馈；
  - **语义化版本递增（`android/app/build.gradle`）**：按新增特性递增次版本至 `versionName "4.3.0"` / `versionCode 40052`。
- **云端 CI 验证与产物核验**：
  - `Build Airkey Android APK`（Commit `d4f0a89`，Run `47671257301`，4m0s）：全绿，产出 `Airkey-Bidirectional-v4.3.0.apk`（`versionCode 40052`，6.1 MB，SHA-256 `f9576126f9e43ec9a9c5e0472306627a760985511b3eb67bad6f83a79350cdad`），已拉回本机 `dist/airkey-bidirectional-apk/` 并经 `shasum -a 256 -c SHA256SUMS.txt` 校验 `OK`（固件沿用全绿 Run `47657447983`，PC 脚本沿用全绿 Run `47669214240`；待装包真机验收）。

---

## 2026-12-06（续七）｜直连蓝牙 HID 补齐 F19/F20 描述符上限、瞬发粘贴动态超时/队列清理、旧固件 HOOK 提示与 Mac 单实例锁（Commit `bd3e781` / `v4.2.4`）

- **问题根因与修复要点**：
  1. **手机直连蓝牙 HID 钩子定界键超界（`HidDeviceManager.kt`）**：此前标准键盘 `REPORT_DESCRIPTOR` 将 `Logical Maximum` / `Usage Maximum` 设为 `0x65`（101），导致 `MODE_HOOK` 帧头/帧尾 `KEY_F19 (0x6E)` / `KEY_F20 (0x6F)` 超出描述符声明上限，在 Windows/macOS 标准 HID 解析器中易被静默丢弃；现已提升两处上限至 `0x73`（115，覆盖 `F13–F24` 且保持合法单字节有符号正值）；
  2. **大文本 / 低 MTU 瞬发粘贴超时与残留队列清理（`BoardBleManager.kt`）**：`sendInstantPasteAwait()` 原固定 `4500ms` 超时且失败后未清理 `gattOpQueue` 中未发出的 `PASTE_B64`/`PASTE_END` 分片；现改用按字节数与协商 `MTU` 动态计算超时（`4.5s–25s`），将 `PASTE_BEGIN`/`PASTE_B64`/`PASTE_END` 与 `PendingAck` 在同一 `gattLock` 块原子入队，并在超时/取消/异常退出时剔除队列中尚未开始发送的后续 `PASTE_*` 残留（保留正在发出的单条行尾防粘连），彻底避免降级打字时被堵塞或滞后触发粘贴；
  3. **固件 `HOOK` 能力状态透出与旧固件前置提示（`BoardBleManager.kt` / `SettingsTabScreen.kt` / `ExpressiveSheets.kt` / `LiteWorkspaceDialogs.kt` / `LiteKeyboardActivity.kt`）**：在 `BoardLinkSnapshot` 新增 `supportsHookMode: Boolean?`（由 `STATUS:CAPS`、`STATUS:USB` 与 `DBG:` 推导，避免刚连上时误报闪烁）；在设置页与快捷参数抽屉对不支持 `HOOK` 的旧固件前置温和提示，且自动识别 macOS 时不再对明确不支持 `HOOK` 的旧固件盲切 `UMOD:4`；
  4. **macOS 剪贴板助手资源清理与单实例保护（`tools/macos/Airkey_Clipboard_Mac.command` / `scripts/offline_templates/Airkey_Clipboard_Mac_Lite.command` / `Deploy_Airkey_Mac.command`）**：修复完整版 `MacGlobalHotkey.open()` 在 `RegisterEventHotKey` 失败路径下因 `self.carbon` 尚未赋值导致已安装 `InstallEventHandler` 未释放的泄漏；为完整版 `run_listen()` 与离线精简版长驻模式补齐 `/tmp/airkey_clipboard_mac.lock` 非阻塞单实例文件锁（不阻塞 `--self-test` 及快捷指令管道单次调用），并重新生成 `Deploy_Airkey_Mac.command`（`6,986` ASCII 字符 / `81` 行）；
  5. **语义化版本递增（`android/app/build.gradle`）**：按问题修复递增修订号至 `versionName "4.2.4"` / `versionCode 40051`。
- **本机与云端 CI 验证结果**：
  - 本机实测：`scripts/gen_android_bootstrap_assets.py` 重打 4 份纯 ASCII 离线资产通过；完整版 `Airkey_Clipboard_Mac.command --self-test`、`Airkey_Hook_Mac.command --self-test`、离线解压逐字节比对、完整版与精简版单实例文件锁（含不阻塞 `--self-test`）及 `Carbon RegisterEventHotKey` 注册与清理全部通过；
  - `Verify PC Scripts`（Commit `bd3e781`，Run `47669214240`）：全绿（Win 23s / Mac 7s）；
  - `Build Airkey Android APK`（Commit `bd3e781`，Run `47669214219`，3m24s）：产出 `Airkey-Bidirectional-v4.2.4.apk`（`versionCode 40051`，6.1 MB，SHA-256 `5268d196b42dfb3a6ca42942e208b1ac64082111935085762076ce5b01f96172`），已拉回本机 `dist/airkey-bidirectional-apk/` 并经 `shasum -a 256 -c SHA256SUMS.txt` 校验 `OK`（固件本次未改动，沿用全绿 Run `47657447983`；真机联调待装包实测）。

---

## 2026-12-06（续六）｜macOS 原生全局 `Control+Option+C` 热键与 Windows 空白 `cmd` 免手敲自动落盘「下载」（Commit `a7d2829` / `v4.2.3`）

- **真机实测与反馈**：
  - 已在真实 ESP32-S3-Zero + Mac + Android 环境下跑通「手机 → Mac 瞬发粘贴」与「Mac 终端输入 `s` 回车回传手机」双向链路；
  - 真机体验暴露两项摩擦点：① macOS 剪贴板助手此前依赖手动配置「快捷指令」，双击后按 `Control+Option+C` 无响应；② Windows 离线部署提示在 `cmd` 手敲 `copy con` + `Ctrl+Z` 依然繁琐，且用户希望离线部署步骤指引更详尽清晰。
- **macOS 原生全局 `Control + Option + C` 热键（`tools/macos/Airkey_Clipboard_Mac.command` + `scripts/offline_templates/Airkey_Clipboard_Mac_Lite.command`）**：
  - 接入 macOS 原生 `Carbon.framework` `RegisterEventHotKey`（`kVK_ANSI_C=8`, `controlKey|optionKey=0x1800`）+ `InstallEventHandler` + 非阻塞 `ReceiveNextEvent` 轮询，零第三方依赖、免配「快捷指令」、免系统权限弹窗即可在任意前台应用全局响应 `Control + Option + C`；
  - 触发时自动检测 `AXIsProcessTrusted()`：若终端已授权「辅助功能」，先等待物理 Control/Option 释放（最长 0.35s，防止合成 `Ctrl+Opt+Cmd+C` 串键）再经 `CGEventPost` 注入纯净 `Cmd+C` 自动复制选中文字并发送；若未授权，直接发送当前剪贴板且不弹系统权限打扰，并经非阻塞 `osascript` 发送右上角系统通知；
  - 重新生成 `Deploy_Airkey_Mac.command`（`6,861` ASCII 字符 / `80` 行，仍较旧版精简超 50%）。
- **Windows 空白 `cmd` 免手敲两阶段自动落盘「下载」与详尽指引（`OutputSessionController.kt` + `ExpressiveSheets.kt` + `build.gradle`）**：
  - 新增 `OfflineAutoDeployMode`（`WIN_CMD_DOWNLOADS` / `MAC_TERMINAL_DOWNLOADS`），Windows 离线部署时 `buildWinCmdAutoDeployPlan()` 从内置 `Deploy_Airkey*_Win.bat` 动态提取 SHA-256 与纯 Base64 载荷，先向空白 `cmd` 发送 12 行短 `set` + `powershell -NoP -Ep Bypass` `[Console]::In.ReadLine()` 接收器（零 `!` 规避延迟扩展、零记事本重绘卡顿），自动可中断停顿 **2.2 秒** 等老旧电脑拉起 PowerShell，随后仅发送纯 Base64 行 + `EOF_AK`；
  - 自动 Deflate 解压 + SHA-256 校验，直接生成 `%USERPROFILE%\Downloads\Airkey_Clipboard_Win.bat` / `Airkey_Hook_Win.bat`（无临时 `Deploy_*` 文件、无隐藏 `.txt` 改名坑），并调用 `Start-Process explorer ('/select,'+[char]34+$env:O+[char]34)` 弹出资源管理器高亮选中，由用户自主双击启动；
  - 全面重写 4 项脚本的详尽分步部署指引（覆盖输入法检查、唤出空白 `cmd`/`终端`、倒计时单击聚焦与勿拖拽提醒、PowerShell 2 秒停顿说明、首次 Mac 访问「下载」弹窗处理及启动后快捷键用法）；
  - `android/app/build.gradle` 递增至 `versionName "4.2.3"` / `versionCode 40050`。
- **云端 CI 升级与验证结果**：
  - `.github/workflows/verify-tools.yml` 新增 `Simulate Windows blank cmd zero-typing auto-deploy into Downloads` 步骤（在 `windows-latest` 实跑 `cmd.exe` 12 行 `stage1` + 管道喂入 `stage2` Base64 + `EOF_AK`，逐字节核对落盘文件与模板一致）及 macOS `CarbonHotKey` 校验；
  - `Verify PC Clipboard Scripts`（Commit `a7d2829`，Run `47666847150`）：全绿（Win 20s / Mac 11s）；
  - `Build Airkey Android APK`（Commit `a7d2829`，Run `47666847078`，4m3s）：产出 `Airkey-Bidirectional-v4.2.3.apk`（`versionCode 40050`，6.1 MB，SHA-256 `0b11c2700192c758e86e16232d6a16a44b52e0b57a0f10c6c7cb20951b056923`），已拉回本机 `dist/` 并经 `shasum -a 256 -c` 校验 `OK`。

---

## 2026-12-06（续五）｜macOS 离线部署「空白终端免手敲」一键自动落盘 `~/Downloads`（Commit `cfd3ed2` / `v4.2.2`）

- **真机使用痛点**：此前 macOS 离线部署需要用户手动在终端敲 `cat > ~/Desktop/Deploy_Airkey_Mac.command`、按 `Ctrl+D`、再敲 `chmod +x` 并落盘桌面，既容易拼错路径（如漏写 `Downloads` 的 `s`），又不如 Windows 右键新建记事本直观。
- **零手敲全自动终端落盘方案（`OutputSessionController.kt` + `ExpressiveSheets.kt` + `build.gradle`）**：
  - 保留 `android/app/src/main/assets/pc_scripts/Deploy_Airkey_*.command` 纯净源码不动（「复制源码」与 CI 测试零影响），同时保持 Windows 记事本改 `.bat` 习惯不变；
  - `OfflineScriptOption` 新增可选字段 `autoTerminalRestoredFileName`（`mac` → `Airkey_Clipboard_Mac.command`，`mac_hook` → `Airkey_Hook_Mac.command`）；
  - `launchOfflineScriptDeploy()` 在输出 macOS 脚本时自动在头尾包裹单条复合 Heredoc 命令：
    1. `d="$HOME/Downloads"; f="$d/Deploy_Airkey_*.command"; o="$d/Airkey_*.command"`（纯变量赋值，零磁盘 I/O）；
    2. `mkdir -p "$d" && cat << 'EOF_AK' >| "$f" && bash "$f" --extract-only && rm -f "$f" && open -R "$o"`；
    3. 紧接 60–63 行纯 ASCII 脚本并以 `EOF_AK` 结束；
  - **关键细节**：整条 `mkdir && cat << 'EOF_AK' >| "$f" && bash --extract-only && rm -f && open -R` 在单一复合命令中声明，`EOF_AK` 回车之后**没有任何后续按键**，因此即便目标 Mac 首次触发「终端想访问下载文件夹」系统授权弹窗也不会吞掉任何按键；校验失败时 `&&` 短路保留 `[FAIL] SHA mismatch` 且不弹访达；校验成功后自动删掉临时 `Deploy_*`、赋予 `+x`、弹出访达定位到 `~/Downloads` 中的最终脚本，由用户自主双击启动；
  - `android/app/build.gradle` 按修订号递增至 `versionName "4.2.2"` / `versionCode 40049`。
- **验证与云端构建**：
  - 本机实测：在真实交互式 `/bin/zsh -f -i` 与 `/bin/bash --norc --noprofile -i` PTY 环境中对 `Deploy_Airkey_Mac.command` 与 `Deploy_Airkey_Hook_Mac.command` 共 4 组完整跑通（还原文件字节数与可执行权限通过、临时文件自动清理）；
  - 真机刷写：已对本机接入的 Waveshare ESP32-S3-Zero 清空旧固件并刷入 `ESP32-S3-Zero-zero_4mb-bidirectional_hid-merged.bin`（`verify OK (digest matched)`）；
  - `Build Airkey Android APK`（Commit `cfd3ed2`，Run `47663752076`，4m8s）：产出 `Airkey-Bidirectional-v4.2.2.apk`（`versionCode 40049`，6.0 MB，SHA-256 `0a06a5d01abf657479c95179d7cda9a0b5fd1a53188670afea5a2a6e9e471852`），已拉回本机 `dist/` 并经 `shasum -a 256 -c` 校验 `OK`（固件与 PC 脚本本次未改动，沿用全绿 Run `47657447983` / `47660690371`；待手机装包实测端到端部署）。

---

## 2026-12-06（续四）｜离线 ASCII 引导脚本极致精简（~60% 瘦身）与老电脑记事本防卡顿节拍（Commits `ef0c8b0` + `50281cb` + `c28212f` + `e36a9bc` / `v4.2.1`）

- **真机反馈背景**：在配置较老的 Windows 电脑上通过记事本离线接收 `Deploy_Airkey_Win.bat`（原 18.2 KB / 249 行）时，传到一半出现卡顿并等待较久才输完。根因系 ① 离线脚本体积过大（打包了 `--self-test`、GDI+ 手绘图标与长文案）且 ② 经典 Win32 记事本在高频 `2-in-flight` 连续灌字与自动换行状态下易发生 UI 重绘队列积压。
- **极致精简离线模板（`scripts/offline_templates/*_Lite.*` + `scripts/gen_android_bootstrap_assets.py`）**：
  - 保留 `tools/` 目录下 4 份完整可读源码不动；另建 4 份极简离线模板，完整保留所有核心防崩溃加固（Windows `FILE_FLAG_OVERLAPPED` + `GCHandle` 钉住 + `CancelIoEx`/`GetOverlappedResult`、CRC-16、`WH_KEYBOARD_LL` 防回环 + `Esc`/1.5s 安全阀 + `BalloonTipText` 非空保护；macOS `IOKit CFRetain/CFRelease`、`CGEventTap` 超时自恢复与 ≤16 `UniChar` 代理对安全分片），剥离 `--self-test`/`--ping`/`--once`、70 行 GDI+ 手绘图标（改用 `SystemIcons.Application`）及冗余长文案；
  - Windows 引导头由 `GZipStream` 改为裸 `DeflateStream`（显式 `[IO.Compression.CompressionMode]0` 消除 PS 5.1 构造函数重载歧义）+ 96 列折行，4 份纯 ASCII 资产全线大幅瘦身：
    - `Deploy_Airkey_Win.bat`：`18,207` 字符 / `249` 行 → **`7,563` 字符 / `89` 行**（`-58.5%`）；
    - `Deploy_Airkey_Hook_Win.bat`：`12,346` 字符 / `173` 行 → **`4,983` 字符 / `62` 行**（`-59.6%`）；
    - `Deploy_Airkey_Mac.command`：`13,793` 字符 / `194` 行 → **`5,252` 字符 / `63` 行**（`-61.9%`）；
    - `Deploy_Airkey_Hook_Mac.command`：`11,365` 字符 / `163` 行 → **`4,904` 字符 / `60` 行**（`-56.8%`）。
- **Android 离线部署防卡顿与升版 `v4.2.1`（`BoardBleManager.kt` / `OutputSessionController.kt` / `ExpressiveSheets.kt` / `build.gradle`）**：
  - `streamCommandsPipelined()` 新增可选 `interBatchDelayMs`（普通正文默认 `0L` 零影响）；`launchOfflineScriptDeploy` 改用单批在途（`maxInFlight = 1`）、每批 ≤ 2 行（~200 ASCII 字节）且批间留 **60ms 微喘息**（旧固件逐行回退路径每 2 行留 50ms），并在部署步骤中提示取消记事本「格式 → 自动换行」或改用 `cmd copy con` 零卡顿接收；
  - `android/app/build.gradle` 递增至 `versionName "4.2.1"` / `versionCode 40048`。
- **云端 CI 升级与验证结果**：
  - 升级 `.github/workflows/verify-tools.yml`：不仅运行 `tools/` 4 份完整版 `--self-test`，还直接在 `windows-latest`（PS 5.1 `Add-Type` 编译 + `AKC`/`AKH` 运行时协议/结构体大小/安全阀断言）与 `macos-latest`（`IOKit`/`CoreGraphics` 符号与协议断言）实测解压还原出的 4 份极简离线脚本（踩坑修复：PS 5.1 内联测试块改用纯 ASCII Unicode 转义防无 BOM 编码误读）；
  - `Verify PC Scripts`（Commit `e36a9bc`，Run `47660690371`）：全绿（Mac 9s / Win 14s）；
  - `Build Airkey Android APK`（Commit `c28212f`，Run `47660583414`，3m10s）：`Airkey-Bidirectional-v4.2.1.apk`（6.0 MB，SHA-256 `f8d8b2a7ab348ccf0059d5b0fee9df1c425fed6aa53da2dcb61e76bf6c16be90`），已拉回本机 `dist/` 并经 `shasum -a 256 -c` 校验 `OK`（固件本次未改动，沿用全绿 Run `47657447983`；待老旧 Windows 真机实测新版离线部署流畅度）。

---

## 2026-12-06（续三）｜跨平台纯键盘「翻译钩子」与极简 2 项编码方案（Commits `e3e7515` + `639bc74` + `145a994` + `9695836` / `v4.2.0`）

- **架构决策与痛点根治（方案 B · 极简 2 项编码）**：
  - 针对纯键盘模式下 Windows 开启 16 进制 Unicode（`Alt+小键盘++A~F`）在浏览器/HIS/Office 中反复误触 `Alt+D/E/F` 快捷键、开启 Beta UTF-8 后 GBK Alt 码失效，以及 macOS 十六进制需要切输入法的问题，正式设计并落地统一跨平台纯键盘 **Airkey Hook Protocol v1**：`[F19 (0x6E)] + Base32(UTF-8 字节 || CRC16-CCITT-FALSE 2B 大端) + [F20 (0x6F)]`（选用 `F19/F20` 因实测 macOS `HIToolbox/Events.h` 不含 `kVK_F21..F24`；载荷仅用 32 个无 Shift 键 `a–z` + `2–7`，全程无任何修饰键、免疫 CapsLock 与中英文输入法）；
  - 彻底移除 Windows/macOS 十六进制编码路径与 `Airkey_Enable_Win_Hex.bat`，编码设置极简收敛为 **2 项**：① `Windows · GBK（十进制）`（`UMOD:2`，默认中文 Win 零脚本裸机）；② `通用 · 钩子翻译（Win / Mac 零误触）`（`UMOD:4`，同时抗 Win UTF-8 与免切 macOS 输入法，并同时兼容 `keyboard_only` 纯键盘固件、`bidirectional_hid` 固件与手机蓝牙直连 HID）；双向剪贴板瞬发粘贴在线时 UI 提示自动绕过编码。
- **PC 端双平台零依赖单文件翻译钩子与 4 项纯 ASCII 离线部署（`e3e7515` / `9695836`）**：
  - 新增 `tools/windows/Airkey_Hook_Win.bat`（CRLF，免管理员，PowerShell 5.1 + C# 5.0 `WH_KEYBOARD_LL` 低级键盘钩子 + 独立后台线程 `SendInput(KEYEVENTF_UNICODE)` + 40B/28B 完整 `INPUT` 联合体 + `dwExtraInfo=0x414B484B` 防回环 + 吞键表对称屏蔽 KeyUp + `\n`→`VK_RETURN`/`\t`→`VK_TAB`/代理对处理 + `Esc`/1.5s 超时安全阀 + 32×32 GDI+ Airkey 托盘图标 + `--self-test`）；
  - 新增 `tools/macos/Airkey_Hook_Mac.command`（纯系统 `python3` + `ctypes` 调 `CoreGraphics CGEventTap` + 核对自 macOS SDK 的 32 个物理 ANSI 键码表 + `CGEventKeyboardSetUnicodeString` ≤16 `UniChar` 码点安全分片 + `kCGEventSourceUserData` 防回环 + 超时自动重新启用 Tap + 首次自动弹窗并轮询等待「辅助功能」授权 + `--self-test`）；
  - 更新 `scripts/gen_android_bootstrap_assets.py` 与 `.github/workflows/verify-tools.yml`：自动打包全部 4 个纯 ASCII 带 SHA-256 校验的离线引导脚本至 `android/app/src/main/assets/pc_scripts/`（`Deploy_Airkey_Win.bat` / `Deploy_Airkey_Mac.command` / `Deploy_Airkey_Hook_Win.bat` 173 行 / `Deploy_Airkey_Hook_Mac.command` 163 行），CI 在 `windows-latest` 与 `macos-latest` 自动执行 4 份脚本自检与逐字节还原验证（踩坑修复：`cmd` 中未转义 `&` 导致最后一行 `echo` 报错，提交 `9695836` 改为 `and` 后全绿）。
- **ESP32-S3-Zero 固件与手机直连蓝牙 HID 实现 `UMOD:4`（`639bc74` / `145a994`）**：
  - `firmware/main/bridge.c`：将 `crc16_ccitt()` 移出 `#if ENABLE_BIDIRECTIONAL_HID` 供双 Profile 共享，新增 `KEY_F19`/`KEY_F20`、`UNI_MODE_HOOK = 4` 与按 48 字节码点边界分片的 `send_hook_utf8_chunk()`（打字不反转 CapsLock Shift、遇急停立即终止不发 `F20`），上报 `STATUS:CAPS=TEXTN,HOOK`；NVS 旧值 `1` 平滑迁移至 `4`，保留 `MAC_HEX` 静默回 `"OK"` 兼容旧 App，同步清理 `CMakeLists.txt` / `build-firmware.yml` / `build_zero.sh` 中废弃的 `DEFAULT_HEX_MODE_FOR_MACOS`；本机用 `clang` 实测 C 编码器与 Python 钩子解码器逐字节一致；
  - `TypingEngine.kt` / `HidProtocol.kt` / `KeyboardRuntime.kt`：补齐手机直连蓝牙 HID 的 `MODE_HOOK = 4` 完整帧发送与 `KEY_F19`/`KEY_F20` 支持。
- **Android 端精简 UI、离线部署防冲突保护与 `v4.2.0` 升版（`145a994`）**：
  - `SettingsTabScreen.kt` / `ExpressiveSheets.kt` / `ExpressiveComponents.kt` / `LiteKeyboardActivity.kt` / `LiteWorkspaceDialogs.kt` / `OutputSessionController.kt` / `BoardBleManager.kt` / `OutputRouter.kt` / `PcClipboardStore.kt`：移除 `macHexEnabled` 全链路状态与 3 选 1 卡片，界面精简为 2 张编码卡片 + 瞬发粘贴就绪提示条 + 一键部署翻译钩子直达入口；快捷组合键 `⌘A/⌘Z` 改为按实际识别的宿主机系统（`effectiveDetectedOs == "MAC"`）判断；系统自动切码改为 `MAC → 通用·钩子翻译`、`WIN → Windows·GBK`；关键防呆修复：`launchOfflineScriptDeploy` 在释放纯 ASCII 引导脚本期间强制下发 `UMOD:2` + `ASCII_ALT:0` 并在结束后恢复原编码，确保已切到钩子模式时仍可正常把脚本打进记事本/终端；
  - `android/app/build.gradle` 按语义化新特性递增至 `versionName "4.2.0"` / `versionCode 40047`。
- **云端三端 CI 全绿与本地 `dist/` SHA-256 核验**：
  - `Verify PC Scripts`（Commit `9695836`，Run `47657767444`）：Windows & macOS 双钩子 + 双剪贴板助手 + 4 个离线引导脚本逐字节校验全绿；
  - `Build ESP32-S3-Zero Firmware`（Commit `639bc74` / `145a994`，Run `47657447983`）：双向整包 `5d129b8cc722174bb991dcabb6e55614b10af5929b02d972e34bc3aa943b6076`、纯单向整包 `f870db62ea7dc5d6c0bc4bf32987f7864e2a97bec46068f12408435de9ebcae7`；
  - `Build Airkey Android APK`（Commit `145a994`，Run `47657447928`，2m56s）：`Airkey-Bidirectional-v4.2.0.apk`（6.1 MB，SHA-256 `ea3b08502f410e9c4bf407593111e8cf45ae9bd39a43b3437bad1369d423045a`）；以上产物均已拉回本地 `dist/` 并经 `shasum -a 256 -c` 校验 `OK`（待真机刷固件、装包与 Win/Mac 端到端实测验收）。

---

## 2026-12-06（续二）｜全栈稳定性加固（BLE 串行配置防 ACK 错位 / 固件节拍状态回报与 Win Hex `+` 键修复）、编辑页性能优化与超大 UI 文件拆分（Commits `510bc01` + `aa0b127` / `v4.1.1`）

- **固件稳定性加固**（`firmware/main/bridge.c`）：
  - **初始 `STATUS` 节拍化补发**：移除 `BLE_GAP_EVENT_SUBSCRIBE` 回调中无间隔连发 4~5 条 `notify_status()` 的做法，改为置位 `s_initial_status_pending` 并唤醒 `usb_keepalive_task`（改用 `ulTaskNotifyTake` 即时唤醒）按 15ms 间隔有序补发（遇 `BLE_HS_ENOMEM` 最多重试 3 次），避免蓝牙瞬时拥塞导致 `STATUS:CAPS=TEXTN` 或 `STATUS:USB=1` 丢包；
  - **修复 Win Hex `+` 键抬起间隔缺失**：新增 `alt_tap_key_strict(KEY_KP_ADD)`，确保小键盘 `+` 键在标准模式与实验性 `KEY_ROLL` 模式下均完整执行按/抬并补齐 `key_up_ms` 后再输入首位十六进制数字；
  - **加固 UTF-8 解码边界**：`utf8_next()` 补齐续字节 `(s[i] & 0xC0) == 0x80`、过长编码与 UTF-16 代理区校验，遇到损坏字节流安全单字节跳过。
- **Android BLE 配置同步与流水线 ACK 防竞态加固**（`BoardBleManager.kt` / `OutputRouter.kt` / `LiteKeyboardActivity.kt`）：
  - 在 `BoardBleManager` 中新增基于独立 `configLock` + `commandMutex` 的串行差量配置同步循环（`scheduleConfigSync` / `syncConfigLocked` / `syncAllSettings`），将速度滑杆拖动合并防抖（180ms）避免连续写 ESP32 NVS Flash，并将快捷微键（`KEY:`/`MOD:`）纳入 `commandMutex` 消费自身 `"OK"`，彻底杜绝孤儿 `"OK"` 污染 `streamCommandsPipelined` 的 `pendingCommandAcks` 队头；
  - `OutputRouter.applySettingsToBoard()` 补齐 `KEY_ROLL` 同步并改走差量串行入口（连接后合并去重；收到 `STATUS:CAPS=TEXTN` 时自动补发待同步 `KEY_ROLL`）；移除 `LiteKeyboardActivity.onResume()` 与 `maybeSilentReconnectBoard()` 的重复同步调用。
- **临床编辑页主线程性能优化**（`PatientNotesStore.kt` / `LiteKeyboardActivity.kt`）：
  - 新增 `computeBlockEditorContextPresence()` 与 `buildBlockAiContextPayload()`，将 `ExpandedBlockEditorScreen` 渲染期间原本每敲一字重算 9 组全患者摘要字符串的开销改为基于非当前块快照键 `remember` 缓存的轻量布尔检查，完整上下文仅在点击 AI 按钮时惰性构建；
  - 将 `LogStore.entries.collectAsState()` 下沉至设置 Tab 与运行日志页内部，避免 BLE 日志更新触发输入页与编辑页整树重组。
- **超大 UI 文件模块化拆分（零功能变更）**：
  - 将 `LiteKeyboardActivity.kt` 中约 700 行底部抽屉与确认弹窗编排抽离至 `ui/expressive/LiteWorkspaceDialogs.kt`（`LiteKeyboardActivity.kt` 由 2523 行收敛至 1835 行）；
  - 将 `ui/expressive/ClinicalTemplateSheets.kt`（3013 行）按业务职责拆分为模板库与 CRUD（`ClinicalTemplateSheets.kt`）、全屏 AI 配置（`AiSettingsScreen.kt`）与按日期记录抽屉/M3 日期时钟选择器（`CourseNoteSheets.kt`）。
- **版本递增与云端构建校验（基于 `feat/airkey-encoding-icon` `510bc01` + `aa0b127`，双端一次全绿并拉回 `dist/`）**：
  - `android/app/build.gradle` 按语义化修订号递增至 `versionName "4.1.1"` / `versionCode 40046`；
  - `Build Airkey Android APK`（Run `47653441074`，3m59s）：`Airkey-Bidirectional-v4.1.1.apk`（6.0 MB，SHA-256 `ebc190e033fc9ac9e8389d70b2da707d46f08e7d4f89cf2d28dd66f6be5b5231`）；
  - `Build ESP32-S3-Zero Firmware`（Run `47653441006`）：双向整包 `c80107bc2e682ffdc821ab8844960190bd8068e22e1d8ef37cff93a05752504c`（820 KB）、纯单向整包 `ee1a9f9d27f915f4dd4ccaa59b2fbc7afe17d02e007cb56112c05c50896b0cde`（786 KB）；
  - `Verify PC Clipboard Scripts`（Run `47589369434`，PC 脚本未改动沿用全绿）；以上产物均已本机 `shasum -a 256 -c` 校验 `OK`（待真机烧录与实测验收）。

---

## 2026-12-06（续）｜纯硬件键盘极速升级：USB 1ms 卡帧同步、TEXTN 多行 BLE 流水线、ASCII 快通道与实验性滚键开关（Commit `6877b43`）

- **固件侧提速与精确卡帧**（`firmware/main/bridge.c`）：
  - 实现 `tud_hid_report_complete_cb(instance == 0)` + `s_hid_tx_done_sem` 二值信号量（兼容 ISR/任务上下文，`STOP` 同步唤醒），将键盘报告提交精确对齐到主机 1ms USB SOF 帧，消除 `vTaskDelay` 盲等抖动与丢帧风险；
  - `alt_hold_key(..., is_last)` 消除汉字末位编码抬起后的双重等待；新增 `hid_press_ascii()` 在 ≥5 档省去连续不同 ASCII 键的额外 `char_gap`（相邻同键保留防吞键间隔，中转英/回车完整保留 `wait_after_alt_before_plain()`）；
  - 保持 1～5 档老旧 HIS 稳健区总耗时零退化，重标定 6～10 档（8 档 ~34–38 汉字/秒，10 档标准按/抬 ~55–65 汉字/秒、英文 450+ 字/秒）；
  - 新增 `TEXTN:` 转义多行指令（支持 `\n` / `\t` / `\\`，并在 BLE 订阅与 `DEBUG` 上报 `STATUS:CAPS=TEXTN`）与默认关闭的实验性不同位数字滚键指令 `KEY_ROLL:0|1`（NVS `"kroll"` 持久化，Win Hex 的 `+` 键保持独立按/抬确保模式切入稳定，10 档可达 ~75–85 汉字/秒）。
- **Android 侧 2-in-Flight 流水线与设置项**（`BoardBleManager.kt` / `OutputSessionController.kt` / `PcClipboardStore.kt` / `SettingsTabScreen.kt` / `LiteKeyboardActivity.kt`）：
  - `BoardBleManager` 将单一 `pendingCommandAck` 升级为线程安全 FIFO 队列 `pendingCommandAcks`，新增 `streamCommandsPipelined(maxInFlight = 2)`，在 ESP32 键入第 `i` 批时将第 `i+1` 批预喂入 512 KB PSRAM 缓冲，彻底消除批间与换行 BLE 往返停顿；保留暂停排空与 `STOP` 毫秒级急停；
  - 正文发送与离线脚本部署（3～4 行合包）均在检测到 `STATUS:CAPS=TEXTN` 时启用 `TEXTN:` + 2-in-Flight，连旧固件自动无感回落 `TEXT:` + `KEY:ENTER` 并跳过不支持的 `KEY_ROLL`；
  - 设置页「打字与编码」新增默认关闭的 **「实验性：滚键极速输出 (KEY_ROLL)」** 开关并接入硬件诊断显示与日志头导出。
- **云端构建与产物校验（基于 `feat/airkey-encoding-icon` `6877b43`，全部一次全绿并拉回 `dist/`）**：
  - `Build ESP32-S3-Zero Firmware`（Run `47630620978`）：双向整包 `c1a82386db812a1cab4bc09922c393cf30e43de74aade500e6081cfbc8eed1c3`、纯单向整包 `d0b6b2c0e16b4a3ba4673d995a99c55b378c1e411ff5f61567bb22ef2e8470ef`；
  - `Build Airkey Android APK`（Commit `16192f8` 升版至 `v4.1.0` / `versionCode 40045` 并改为 CI 动态解析 `build.gradle` 命名 APK，Run `47651756686`，3m17s）：`Airkey-Bidirectional-v4.1.0.apk`（6.0 MB，SHA-256 `685365f5066bb4238ec78f48c782fe333a95c069af932631af6242fcfe7e33c0`）；
  - `Verify PC Clipboard Scripts`（Run `47589369434`，PC 脚本未改动沿用全绿）；以上产物均已本地 `shasum -a 256 -c` 校验通过（待真机刷固件与实测验收）。

---

## 2026-12-06｜全栈更名 Airkey v4.0.0、纯键盘防误触加固、模板页滑底优化与全 9 场景 AI 省 Token 改造（Commits `395a370` + `d7f5077`）

- **全栈更名 Airkey（v4.0.0）与 Win 托盘图标 1:1 复刻**：
  - 统一 Android 包名 `com.airkey.app`、版本 `4.0.0`、修复 `src/lite/res/values/strings.xml` 变体覆盖导致的旧应用名残留（桌面统一显示 `Airkey`），同步通知图标 `ic_notif_airkey.xml` 与手机蓝牙 HID 名 `Airkey`；
  - 同步 ESP32 BLE 广播名 `Airkey-<MAC4>`、USB 名称 `Airkey Dual HID` / `Airkey Raw HID`（保留 `carekey` NVS 命名空间与蓝牙过滤兼容），PC 端脚本全面更名为 `Airkey_Clipboard_Win.bat`、`Airkey_Clipboard_Mac.command`、`Airkey_Enable_Win_Hex.bat` 及内置离线包 `Deploy_Airkey_*`，Windows 托盘图标以 GDI+ 32×32 抗锯齿 1:1 复刻 Android 青蓝三元键帽；
  - 手机直连蓝牙 HID（`TypingEngine.kt` / `HidProtocol.kt` / `KeyboardRuntime.kt`）补齐 macOS 十六进制输入与 Win Hex `NumLock` 检查；精简编码为 3 项并新增纯 ASCII + CRLF 的 `Airkey_Enable_Win_Hex.bat` 注册表脚本及 CI 校验。
- **纯键盘防误触 / 防乱跳 4 项加固**（`firmware/main/bridge.c` / `TypingEngine.kt` / `SettingsTabScreen.kt` / `ExpressiveSheets.kt`）：
  - 移除固件在未知 LED 状态下的盲按 `NumLock` 切换，仅明确回报 `OFF` 时单次切换，未知时推送 `STATUS:NUMLOCK=UNKNOWN`；
  - 收紧宿主机 OS 识别，未收到初始 LED 报告时保持 `UNK` 不盲切 Mac，杜绝 Windows 主机被误切 `Mac Hex` 引发浏览器 `Alt+D/E/F` 快捷键乱跳；
  - 固件与 `TypingEngine` 补齐连续同键防吞键缓冲、汉字 `Alt` 组合后清空延迟与高档位 `Alt` 释放余量；
  - App 设置页与快捷抽屉新增持久化「单行防回车跳转」开关，防止搜索框/聊天框中途发 `Enter` 提交跳转。
- **模板页滑底卡顿优化**（`ClinicalTemplateSheets.kt`）：
  - `TemplateLibraryScreen` 引入 O(1) 截断预览 `compactTemplatePreview`、轻量卡片 `TemplateBlockItemCard` 与单次布局 `verticalScroll`，隔离 `.imePadding()` 至空白块页签，固定 `AddCourseNoteSheet` 底部按钮，消除滑底冷排版长模板导致的掉帧卡顿。
- **全 9 场景临床 AI 省 Token 与病历规范精炼化改造**（`PatientNotesStore.kt` / `AiPolishStore.kt` / `AiPolishClient.kt` / `LiteWorkspaceViewModel.kt` / `LiteKeyboardActivity.kt` / `BlockEditorScreen.kt` / `BlockWorkspaceScreen.kt` / `ClinicalTemplateSheets.kt`）：
  - 对照心血管内科住院病历规范与《病历书写基本规范》，升级全部 9 组默认提示词并附带不覆盖手改内容的一次性 v2 无感迁移；
  - `PatientNotesStore` 新增精简入院摘要、未编辑空白占位模板过滤、首程精简基线（剔除鉴别诊断与重复诊断依据）、查房原鉴别基线、近期病程与出院精简病程轴；
  - `AiPolishClient` 剥离模板虚构参考范例、锁定初步诊断时跳过重复输出 `prelim_dx`、修复查房递进鉴别（`ROUND_DDX`）与病程沟通/病情及术前评估（场景 ⑧）路由、消除出院评估/沟通 3 重上下文重叠与 400 字预设底稿回喂，并按 9 场景添加非思考模式安全 `max_tokens` 兜底（推理/思考模型自动跳过防截断）。
- **分支清理与三端云端 CI 全绿（基于 `feat/airkey-encoding-icon` `d7f5077`，已删除旧分支 `feat/clinical-templates`）**：
  - `Build Airkey Android APK`（Run `47587982411`，2m27s）：`Airkey-Bidirectional-v4.0.0.apk`（6.0 MB，SHA-256 `40d75fb282f54bff450058a6c206913413951d9fbfcafc50576810ab94111525`）；
  - `Build ESP32-S3-Zero Firmware`（Run `47587982389`，`keyboard_only` 2m00s / `bidirectional_hid` 1m38s）：双向整包 `81e03454f4b5423ea297d32630176ad68782919b4f6fa0fdb841c8d649d727a3`（818 KB）、纯单向整包 `60b770816b7339e7b4b6a44c7a855ea980be2c8968b0f2ea29b1e27bf088ce7e`（785 KB）；
  - `Verify PC Clipboard Scripts`（Run `47587982394`）：Win / Mac / WebHID 全绿；产物已拉回本机 `dist/` 并通过 `SHA256SUMS.txt` 校验（待真机实测验收）。

---

## 2026-12-04｜评估/沟通/出院全闭环 AI 生成、默认开启沟通自动生成开关与预设话术/医嘱底稿（Commits `e0295c7` + `832afea` / `lite24-clinical`）

- **评估与医患沟通一键 AI 闭环 + 9 场景透明 AI 配置**（`ClinicalModels.kt` / `AiPolishStore.kt` / `AiPolishClient.kt` / `LiteWorkspaceViewModel.kt` / `BlockWorkspaceScreen.kt` / `ClinicalTemplateSheets.kt` / `ClinicalQualityGuard.kt`）：
  - **入院评估**：折叠卡片顶部与编辑页均新增「依据首次病程 AI 生成」入口（无首程自动回退入院记录），支持防覆盖确认与一键撤销；
  - **出院评估**：自动按优先级汇总「出院记录 + 住院全部病程时间轴 + 入院基线」生成四维出院评估；
  - **入院首次谈话 / 出院前沟通**：在「+ 添加沟通」抽屉内置默认开启且持久记忆的「创建后自动用 AI 结合病历生成」开关（未配 AI 或无前文时静默保留预设话术底稿），卡片顶部与编辑页同样支持手动一键生成与撤销；
  - **其他医患沟通（结果回报 / 病情变化 / 操作手术等）**：全部从原纯提示语升级为可直接编辑发进 HIS 的标准预设话术底稿（`prefillContent = true`），老用户未改动旧模板启动自动无损升级；
  - **「AI 配置」扩展至全部 9 项透明场景**：新增 **⑧ 评估与医患沟通 · 依病历自动生成** 与 **⑨ 出院记录 · 汇总全病程生成「诊疗经过」**，编辑器顶部规则条实时显示命中的规则与上下文字段并支持一键直达。
- **出院记录全面减负**（`ClinicalTemplateCatalog.kt` / `ClinicalTemplateStore.kt` / `PatientNotesStore.kt` / `BlockEditorScreen.kt` / `LiteKeyboardActivity.kt`）：
  - **「出院 · 入院时情况」**：套用出院模板时自动预填首次病程「病例特点」，编辑页顶部保留「从首程导入病例特点」一键重同步按钮（防误覆盖）；
  - **「出院 · 诊疗经过」**：接入场景 ⑨，一键汇总入院基线与住院全部病程时间轴生成规范诊疗经过；
  - **「出院 · 出院情况与医嘱」**：区分全科通用与心内专病升级为可直接微调发电脑的预设标准底稿（`prefillContent = true`），自动无损升级未改动旧模板。
- **云端构建与校验（Run `47296949083`，3m50s，绿色通过）**：产出 `CareKey-Lite-Bidirectional-v4.0-test30-lite24-clinical.apk`（**6.0 MB**，SHA-256 `3d145e09aec150045251fe7a225c59a1720f02c9b59a18fe10fdedbe0a5d6cc3`），拉回本地 `dist/carekey-lite-clinical-apk/` 校验 `OK`，内置 Win/Mac 离线脚本齐全（待 Android 真机实测验收）。

---

## 2026-12-04｜模板块可选 AI 角色与上下文绑定、编辑器 AI 规则直达提示条、评估/沟通/其他按日期多条记录（Commits `2c75a65` + `4668862` / `lite23-clinical`）

- **模板块可选 AI 角色与自动上下文绑定（默认保持自动，不增加日常操作负担）**（`ClinicalModels.kt` / `ClinicalTemplateStore.kt` / `PatientNotesStore.kt` / `ClinicalTemplateSheets.kt`）：
  - 为 `BlockTemplateNode` 与 `PatientBlock` 新增向下兼容的 `aiSceneMode`（默认 `auto`）与 `aiContextFlags`（多选：`入院记录` / `初步诊断` / `首次病程基线` / `本次同组其他分块`）；
  - 模板块编辑抽屉新增默认折叠的「AI 规则与自动上下文（选填）」折叠卡，常规块保持默认即可，「其他」栏目自建新文书（如术前小结、阶段小结、转科记录）可按需勾选自动带入前文上下文并支持空框直接生成；
  - 底层统一规则解析器补齐语义兜底（支持在自定义查房里手建「病情分析」「诊疗计划」自动命中场景 ⑦，以及入院「入院诊断」标题兜底）。
- **编辑器「当前 AI 规则提示条」一眼可见 + 点击直达对应规则**（`AiPolishClient.kt` / `LiteWorkspaceViewModel.kt` / `BlockEditorScreen.kt` / `ClinicalTemplateSheets.kt`）：
  - 抽取统一单一事实源 `AiPolishClient.resolveBlockAiPlan()`，让编辑器展示与实际请求 100% 一致；
  - 临床与极简编辑页均新增紧凑的「AI 规则：⑤/⑥/⑦/④/②/① … + 关联上下文状态（`初步诊断✓ · 入院记录✓` / `待补`）」提示条；点击提示条直接跳转「AI 配置」并自动滚动展开对应场景规则卡片，便于现场查看或微调提示词。
- **「评估」「沟通」「其他」全面升级为按日期多条折叠卡片时间轴**（`ClinicalModels.kt` / `ClinicalTemplateCatalog.kt` / `PatientNotesStore.kt` / `BlockWorkspaceScreen.kt` / `PatientsTabScreen.kt` / `ClinicalTemplateSheets.kt` / `LiteKeyboardActivity.kt`）：
  - 统一 `RecordStage.isDatedMultiRecord`（覆盖 `病程 / 评估 / 沟通 / 其他` 4 栏目），均支持顶部「`共 N 次 · [日期正序/倒序] [+ 添加评估/沟通/文书]`」、快捷类型预设（`其他` 优先展示用户自建文书分类）、M3 日历与 24h 时钟、多条折叠卡片独立展开编辑、整次发送电脑与按日期归档的标准 Markdown 导出；老患者已有数据自动无损兼容。
- **云端构建与校验（Run `47273977445`，3m14s，绿色通过）**：产出 `CareKey-Lite-Bidirectional-v4.0-test30-lite23-clinical.apk`（**6.0 MB**，SHA-256 `12ab6ea92ee2795ccfae8532912ab61d53d3a0acd8f79f601c7a9e9475cec0ce`），拉回本地 `dist/carekey-lite-clinical-apk/` 校验 `OK`，内置 Win/Mac 离线脚本齐全（待 Android 真机实测验收）。

---

## 2026-12-04｜真机反馈临床工作流与 UI 精修 + 全栈 P0/P1/P2 审计加固（`lite22-clinical`）

### 1. 真机使用反馈驱动的临床工作流与 UI 升级（Android）
- **根治「评估 / 沟通 / 出院 / 其他」点击「套用模板」闪退**（`ClinicalTemplateStore.kt` / `ClinicalTemplateSheets.kt`）：
  - 根因：旧版 `migrateToSixStages()` 将 `"出院评估"` 按 `contains("出院")` 误迁入 `DISCHARGE` 后又在 `ASSESSMENT` 重复补插同 ID `"${dis.id}_discharge_assess"`，点击后 4 个栏目自动滚动 `LazyRow(key = { it.id })` 时触发 Compose 重复 Key `IllegalArgumentException`；
  - 修复：迁移时同时修正分类归属并按分类 ID / 分块 ID 双层去重；模板库 `LazyRow` 与 `LazyColumn` 升级为 `itemsIndexed` 组合键兜底防闪退。
- **默认病程与首程模板升级 + 启动无损自动迁移**（`ClinicalModels.kt` / `ClinicalTemplateCatalog.kt` / `ClinicalTemplateStore.kt`）：
  - 首次病程「诊疗计划」内置常规可编辑默认底稿（`prefillContent = true`，新建即带入常规护理/监测/完善检查/对症支持底稿，ACS/心衰保留专病底稿）；
  - 上级医师查房（首次主治/首次主任/主治/主任查房）统一升级为 **5 块结构**：`症状与查体`（带通用/心内常规阴性默认底稿）→ `辅助检查`（`SectionKeys.ROUND_LABS`，留空专供粘贴电脑新结果）→ `病情分析与诊断依据` → `鉴别诊断` → `诊疗计划`；
  - 日常病程升级为 **3 块结构**：`症状与体征`（带默认底稿）→ `辅助检查` → `病情分析与诊疗计划`；
  - 老用户覆盖安装时自动识别未改动的旧版默认分类并无损升级，完整保留用户自建或改名的分块。
- **首程/入院/查房数据联动一键导入 + 7 场景完全透明 AI 配置**（`PatientNotesStore.kt` / `AiPolishStore.kt` / `AiPolishClient.kt` / `LiteWorkspaceViewModel.kt` / `BlockEditorScreen.kt` / `LiteKeyboardActivity.kt` / `ClinicalTemplateSheets.kt`）：
  - **初步诊断防偏离与一键同步**：新建首次病程自动预填入院已有的「初步诊断」；首程 AI 批量生成强制以入院初步诊断为准；单块编辑页支持一键「同步入院初步诊断」（已有内容时弹「追加 / 覆盖 / 取消」防误覆盖）；
  - **独立「依初步诊断生成诊断依据」（场景 ⑤）**：医生调整/增删初步诊断后，在「诊断依据」编辑页点「AI 依诊断生成」即可结合最新初步诊断 + 入院资料逐条生成对应依据，并写入独立可编辑提示词；
  - **查房一键导入首程内容**：查房「病情分析与诊断依据」支持一键「从首程导入诊断与依据」，「鉴别诊断」支持一键「从首程导入鉴别诊断」（同样具备防覆盖弹窗）；
  - **查房与日常病程 AI 智能生成分析/计划（场景 ⑦）**：自动汇总首次病程基线资料 + 本次病程当日症状查体与粘贴的新辅助检查 + 医生输入的病情变化/医嘱要点，生成贴合本次查房/病程的分析或诊疗计划；
  - **AI 配置页极致精简与全透明**：快捷端点预设精简为仅保留 `DeepSeek`（其余自由填写 URL/Model）；场景提示词扩展至全部 **7 项**，每张手风琴卡片完整透明展示「触发位置」「自动传入上下文」「输出与回填目标」与可自由编辑/清空/恢复推荐的提示词，并修复卡片长标题截断（`maxLines = 2`）。
- **日期/时间选择器彻底 Material 3 主题化**（`ClinicalTemplateSheets.kt`）：
  - 将原系统 Holo/弹窗式 `android.app.DatePickerDialog` 与 `TimePickerDialog` 替换为纯 Jetpack Compose Material 3 `DatePickerDialog` + `DatePicker`（内置 UTC 午夜毫秒转换，避免 UTC+8 偏移一天）以及支持表盘/键盘双模式切换的 24 小时 M3 `TimePicker`/`TimeInput`，100% 跟随当前 Orion 主题配色与浅/深色模式。

### 2. 全栈代码深度审计与 P0/P1/P2 集中修复加固（固件 + PC 脚本 + Android 核心与 UI）

- **ESP32-S3-Zero 固件安全与健壮性**（`firmware/main/bridge.c` / `firmware/sdkconfig.defaults`）：
  - **P0**：移除 `app_main()` 中重复注册的 `ble_gap_event_listener_register(&s_gap_listener, gap_event_cb, NULL)`，根治 GAP 与 `NOTIFY_TX`（Indication）事件双触发竞态；将 `CONFIG_BT_NIMBLE_MAX_CONNECTIONS` 由 `3` 收紧为 `1` 以匹配单连接状态机。
  - **P1**：超长行缓冲溢出时进入 `discard_until_eol` 丢弃至行尾，防止半截残片被误解析为下一条命令；GBK 模式新增 `gbk_clinical_fallback_cp()`，将 `SpO₂`/`kg/m²`/`cm³`/`•`/NBSP 等临床常见非 GBK 符号安全降级防乱码；放宽 `gatt_cmd_access` 临时缓冲至 `520B`、收紧 `contains_stop_command()` 为独立 `STOP` 包匹配、替换 `REPORT_ID_KEYBOARD` 并改用可重入 `strtok_r`。
- **PC 工具、WebHID 与构建/烧录/离线引导脚本**（`tools/` / `scripts/` / `android/.../assets/pc_scripts/`）：
  - **P0**：修复 `CareKey_Clipboard_Win.bat` 异步 Overlapped HID 读写内存安全漏洞——使用 `GCHandle.Alloc(..., Pinned)` 固定收发缓冲、`Marshal.AllocHGlobal` 分配零初始化 `NativeOverlapped`，超时 `CancelIoEx` 后通过 `GetOverlappedResult(..., true)` 等待内核撤回 I/O 再释放内存；同步修复 `start ""` 移除 `/b`、受限语言模式弹窗提示、VID/PID 路径预筛、动态最终超时与失败重试、GDI `DestroyIcon` 与 UI 线程 `SafeBeginInvoke`。
  - **P1/P2**：`CareKey_Clipboard_Mac.command` 优先选用 Homebrew/本机 `python3` 并显式 `CFRetain`/`CFRelease` 与 UTF-8 环境；`clipboard-debug.html` 增加并发操作锁与 waiter/拔线状态清理；`build_zero.sh` 隔离 Profile 构建目录与相对路径校验文件；`flash_zero.sh` 默认 `--flash-size keep` 并改为 `write_flash --after no_reset` + `verify_flash --before no_reset --after hard_reset`；`gen_android_bootstrap_assets.py` 重构并重新生成 Win/Mac 离线引导脚本（单行 ≤ 79 字符、移除 `eval`、补全错误退出与临时文件清理）。
- **Android 通信、隐私安全、存储与 AI 引擎**（`android/` 核心与 `clinical/`）：
  - **P0 隐私与安全**：`AiPolishStore` 改用 Android Keystore `AES/GCM/NoPadding` 加密存储 API Key（自动兼容迁移旧明文）；新增 `res/xml/data_extraction_rules.xml` 全面禁止云备份与设备间传输；`PcClipboardStore` 改用独立 `AtomicFile` 异步落盘、增加分片/总字节数防 OOM 上限，后台通知改为仅传递 `EXTRA_COPY_CLIPBOARD_ID` 且设为 `VISIBILITY_PRIVATE`；`HidKeyboardService` 适配 Android 14+ `FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE` 异常降级；`BoardBleManager` 统一 GATT `WriteChar`/`WriteDesc` 串行队列、支持多监听订阅（修复与连接页回调互踩）、`commandMutex` 串行应答与码点安全分片；`TypingEngine` 默认 `MODE_GBK` 并补齐 GBK 临床降级与断线异常透传。
  - **P0/P1 模板、患者与 AI**：修复 `ClinicalTemplateStore.migrateToSixStages()` 误将「出院评估」迁入出院并重复生成 Bug，引入独立 `SectionKeys.DISCHARGE_ASSESS`，将 `ClinicalTemplateCatalog` 通用模板判定改为白名单排除心内专病（阻断心内模板泄漏至自定义科室），并新增文书分类重命名；`PatientNotesStore` 升级为 350ms 异步防抖 `AtomicFile` 写盘 + `flushSync()` + 损坏自动 `.bak` 备份与 `loadError` 提示，批量 AI 撤销由整表覆盖升级为增量 `BatchUndoPatch`；`AiPolishClient` 改用 `suspendCancellableCoroutine` 支持真中断 HTTP 连接、修复 JSON `null`/数组解析与 `<think>` 剥离、增加 2 MB 响应上限与按端点分流思考参数。
- **Android UI 架构拆分与交互/性能优化**（`LiteKeyboardActivity.kt` / `LiteWorkspaceViewModel.kt` / `OutputSessionController.kt` / `ui/expressive/`）：
  - 将 2955 行 `LiteKeyboardActivity` 拆分为 `LiteWorkspaceViewModel`（跨配置重建保留草稿/SAF 载荷/导航与按 `(patientId, scopeTag)` 严格隔离的 AI 状态）与 `OutputSessionController`（板端文本发送优化为 8 码点小批次提速、诊断防重入锁、动态读取离线脚本行数大小），并在主界面增加传输中返回键二次确认。
  - 修复临床编辑器光标移动误触发写盘、长按粘贴防误覆盖已有病历弹窗确认、按科室分流心内/全科质控清单、入院采集卡可自由折叠且折叠态保留撤销入口、筛选态与病程组内分块精准上移/下移、AI 模型列表支持搜索与展开全部、多个底部抽屉补齐 `imePadding()`、`DatePickerDialog`/`TimePickerDialog` 退出销毁防泄漏、空态关闭 60fps 无限旋转、动态读取 App 版本号、抽取共用顶栏/剪贴板卡片与无障碍语义加固。
- **云端构建与校验（Commits `60f23dc` + `57a326e`，3 条工作流一次全绿）**：
  - **Android `lite` APK**（Run `47269176174`，3m8s）：产出 `CareKey-Lite-Bidirectional-v4.0-test30-lite22-clinical.apk`（**5.9 MB**），拉回本地 `dist/carekey-lite-clinical-apk/` 经 `SHA256SUMS.txt` 校验 `OK`，内置最新 Win/Mac 离线脚本齐全；
  - **ESP32-S3-Zero 双 Profile 固件**（Run `47269176813`，`keyboard_only` 1m46s / `bidirectional_hid` 2m0s）：产出 `784 KB` 与 `788 KB` 合并固件，拉回本地 `dist/` 校验 `SHA256SUMS.txt` 全部 `OK`；
  - **PC 单文件脚本 & 离线引导自检**（Run `47269181098`，`windows-latest` 14s + `macos-latest` 9s）：`CareKey_Clipboard_Win.bat --self-test`、Windows/macOS 离线引导脚本字节级还原校验与 WebHID CRC-16 全部通过；
  - **真机状态**：待 Android 真机实测与 ESP32-S3-Zero 实机刷机联调验证。

---

## 2026-12-04｜全场景 AI 提示词透明配置、修复拉模型清 Key Bug、精简出院评估与标杆通用模板（Commit `22707ae` / `lite21-clinical`）

- **修复「AI 配置」页点「获取可用模型」清空已填 API Key 的真机 Bug**（`ClinicalTemplateSheets.kt` / `AiPolishStore.kt`）：
  - 根因：拉取模型列表后写入本地缓存触发 `AiPolishConfig` 状态流刷新，导致以 `remember(config)` 绑定的输入框草稿（含未点保存的 API Key）被重置回旧值；
  - 修复：将编辑页全部草稿状态改为进入页面单次初始化 `remember`，并将 `updateCachedModels` 改为仅静默更新模型列表缓存，彻底杜绝误清空。
- **精简命名为「AI 配置」+ 全部 5 处 AI 场景提示词与规则透明开放**（`SettingsTabScreen.kt` / `BlockEditorScreen.kt` / `AiPolishStore.kt` / `AiPolishClient.kt` / `ClinicalTemplateSheets.kt`）：
  - 设置入口与页面标题统一更名为简洁的 **「AI 配置」**；
  - 保留「4. 全局基础提示词（默认留空，适用全部场景）」，下方新增 **「5. 各场景 AI 提示词与规则」** 5 张折叠手风琴卡片，完整透明列出 App 内所有用到 AI 的位置：① 快速输入润色、② 单块病历润色（含诊疗计划）、③ 入院大框 AI 拆解填入各块、④ 首次病程联动入院记录生成核心块、⑤ 鉴别诊断 AI 润色/展开鉴别；每张卡片均用白话注明程序自动附带的上下文及回填位置，并支持自由编辑、一键「恢复推荐」或「清空」；`AiPolishClient` 实时读取这 5 份配置执行。
- **「评估」大类补齐精简版「出院评估」+ 全面打磨全科「通用科室 · 通用模板」**（`ClinicalTemplateCatalog.kt` / `ClinicalTemplateStore.kt`）：
  - 新增与「入院评估」同体量的单块四维 **「出院评估」**（诊断符合度 / 住院疗效与转归 / 出院状态与预后风险 / 延续用药与复诊宣教），并对所有已有科室/病种无损自动迁移补齐；
  - 结合临床病历书写规范与国家《病历书写基本规范》，将首位「通用科室 · 通用模板」彻底去心内化、去院名化打磨为全院内/外科普适标杆模板（多科主诉示例、全科 6 步现病史、国家标准完整阴性既往/个人/婚育/家族底稿、全系统完整体格检查底稿、全科版查房/日常病程/医患沟通与**全科通用出院健康宣教**，并与心血管内科动脉粥样硬化宣教干净分离）。
- **云端构建与校验（Run `47154478068`，3m42s，一次通过）**：产出 `CareKey-Lite-Bidirectional-v4.0-test30-lite21-clinical.apk`（**6.0 MB**），`SHA256SUMS.txt` 校验 `OK`，内置 Win/Mac 离线脚本齐全（待 Android 真机实测验证）。

---

## 2026-12-03｜入院统一语音采集 AI 拆块、首程 5 块联动生成、极简模式 AI 润色与点选式日期时间（Commit `246f1e6` / `lite20-clinical`）

- **AI 系统提示词默认留空 + 预设库选用 + 极简模式全面接入 AI**（`AiPolishStore.kt` / `AiPolishClient.kt` / `ClinicalTemplateSheets.kt` / `KeyboardTabScreen.kt` / `BlockEditorScreen.kt`）：
  - 默认系统提示词改为留空（自动无损迁移旧版强填默认词，保留用户自编词），设置页提供 3 套一键填入预设（`临床病历规范润色` / `口语转简洁书面语` / `通用快速润色`）及「清空」与自由编辑；
  - 极简/快速输入模式（主输入框与全屏沉浸输入框）全面接入「✨ AI 润色」与一键「撤销还原」。
- **入院病史统一语音采集框 + AI 智能拆解分块**（`PatientNotesStore.kt` Schema v5 / `ClinicalTemplateCatalog.kt` / `BlockWorkspaceScreen.kt` / `AiPolishClient.kt`）：
  - 「入院」栏目顶部新增可折叠「入院病史统一语音采集（AI 自动拆块）」大框并持久化于患者档案（导出 `.md` 时不混入原始草稿）；
  - 点击「AI 拆解填入各块」自动按当前患者科室/病种入院模板生成并填充各独立分块；其中 `既往史 / 个人史 / 婚育史 / 家族史 / 体格检查` 5 块严格采用「**患者阳性/特异性发现前置 + 参照当前模板自动剔除冲突项补全其余常规阴性项**」规则；
  - 检测到已有已填分块时自动弹出轻确认框（「仅填空白块」/「覆盖重填」/「取消」），并支持一键「整批撤销」。
- **首次病程升级为 5 独立块 + 联动入院记录 AI 生成**（`ClinicalTemplateCatalog.kt` / `ClinicalTemplateStore.kt` / `PatientNotesStore.kt` / `BlockWorkspaceScreen.kt` / `BlockEditorScreen.kt`）：
  - 首次病程无损拆分为 5 块：`病例特点` / `初步诊断` / `诊断依据` / `鉴别诊断` / `诊疗计划`（自动兼容迁移旧版 4 块模板及已建患者首程）；
  - 首程卡片顶部新增「联动入院记录 AI 生成（病例特点 / 初步诊断 / 诊断依据）」一键入口（含防误覆盖弹窗与整批撤销，**诊疗计划保持留空**且仍可在单块编辑页按需 AI 润色）；
  - 单块编辑页中「病例特点 / 初步诊断 / 诊断依据」支持空框直接「AI 依入院生成」；「鉴别诊断」支持语音报出待鉴别疾病名（或留空）后结合入院信息由 AI 展开鉴别要点。
- **病程交互、点选日期时间与模板库去重**（`ClinicalTemplateSheets.kt` / `PatientsTabScreen.kt` / `LiteKeyboardActivity.kt`）：
  - 添加新病程与修改病程日期全面升级为点选式 **日历日期选择器 + 24 小时时钟选择器**（保留今天/昨天/前天快选）；
  - 病程列表默认全部折叠（新建/切换患者/切栏目后亦保持折叠），点击一条展开时其余自动关闭；
  - 修复为病程新增小模块时的自由命名体验（加 `imePadding()` 防键盘遮挡、锁定本次病程并展示病程高频模块名，且新建病程第 3 步亦支持手输添加自定义模块名）；
  - 去除新建科室/疾病谱抽屉中「通用模板」与「通用科室」的重复起步选项。
- **云端构建与校验（Run `47143546004`，2m36s，一次通过）**：产出 `CareKey-Lite-Bidirectional-v4.0-test30-lite20-clinical.apk`（**6.0 MB**），`SHA256SUMS.txt` 校验 `OK`，内置 Win/Mac 离线脚本齐全（待 Android 真机实测闭环流程）。

---

## 2026-12-03｜AI 模型自动拉取/思考强度/置顶测试反馈 + 按日期折叠病程时间轴（Commit `cb5c6ce` / `lite19-clinical`）

- **AI 设置页体验全面升级**（`AiPolishStore.kt` / `AiPolishClient.kt` / `ClinicalTemplateSheets.kt` / `SettingsTabScreen.kt` / `LiteKeyboardActivity.kt`）：
  - **测试连接反馈置顶固定**：将测试结果横幅从滚动区底部移出，固定贴在底部「测试连接 / 保存设置」操作栏正上方（同步弹出简短 Toast），点击测试后无需滚动一眼看到结果；
  - **一键拉取并手动点选可用模型**：新增 `GET {baseUrl}/models` 模型拉取与本地缓存能力，点击「获取可用模型」后渲染可点击的模型芯片列表直接选用（保留输入框兜底，并针对 DeepSeek 预置快捷芯片）；
  - **5 档思考强度选择**：新增 `默认 / 关闭思考 / 轻度 / 中度 / 深度`（`ThinkingEffort`），请求时自动附带 `reasoning_effort`（DeepSeek 端点同步附带 `thinking: {type}`），并在遇到不支持思考参数的端点/旧模型返回 HTTP 400 时自动静默降级重试，避免兼容性报错。
- **「病程」栏目升级为按日期排序的折叠时间轴**（`PatientNotesStore.kt` Schema v4 / `ClinicalTemplateCatalog.kt` / `ClinicalTemplateStore.kt` / `BlockWorkspaceScreen.kt` / `PatientsTabScreen.kt` / `ClinicalTemplateSheets.kt`）：
  - 新增按日期归组的 `CourseNoteGroup` 模型（`courseGroupId` / `courseDate` / `courseTitle`），自动向下兼容旧版未分组病程块；
  - 内置 6 步住院临床顺位快选与智能下一步推荐（**首次病程记录 → 首次主治查房 → 首次主任查房 → 日常病程记录 → 主治查房 → 主任查房**），同步为所有科室/病种补齐并无损迁移「日常病程记录」模板；
  - 首页「病程」与患者详情「查看 → 病程」均改为按日期排序的折叠病程卡片（支持一键切换日期正序/倒序），点开单次病程卡片才展开其下小病程分块；支持修改日期与标题、为单次病程追加小分块、一键发送整次病程（带日期头）到电脑，以及删除整次病程；
  - 患者卡片胶囊改显 `病程 N次`，标准 Markdown 导出将「病程记录」严格按日期正序归档为 `## 病程记录` → `### yyyy-MM-dd HH:mm · 标题` → `#### 小病程分块`。
- **云端构建与校验（Run `47126302169`，3m47s，一次通过）**：产出 `CareKey-Lite-Bidirectional-v4.0-test30-lite19-clinical.apk`（**5.9 MB**），`SHA256SUMS.txt` 校验 `OK`，内置 Win/Mac 离线脚本齐全（待 Android 真机实测模型拉取、思考强度与按日期折叠病程流程）。

---

## 2026-12-03｜通用科室、DeepSeek 兼容 AI 防幻觉润色、全屏丝滑模板库与患者两级筛选（Commit `75cfe9a` / `lite18-clinical`）

- **内置首位「通用科室」**（`ClinicalTemplateCatalog.kt` / `ClinicalTemplateStore.kt`）：在默认模板树首位新增 `通用科室`（含全科/内科通用的 7 类住院文书骨架），覆盖升级时自动无损前插而不影响用户已自建科室与病种。
- **DeepSeek / OpenAI 兼容 AI 病历润色引擎**（`AiPolishStore.kt` / `AiPolishClient.kt` / `BlockEditorScreen.kt` / `ClinicalTemplateSheets.kt`）：
  - 新增零第三方依赖的 OpenAI Chat Completions 兼容客户端（默认对齐 DeepSeek `https://api.deepseek.com` / `deepseek-chat`，内置 DeepSeek 对话、DeepSeek 推理、硅基流动、通义千问一键预设及自定义端点）；
  - 编辑器上下分框界面新增「✨ AI 润色」按钮（键盘弹起时位于底部单行工具栏首位，收起时与「发送到电脑」并排），发送「科室/病种 + 模块标题 + 上方参考模板 + 质控要点 + 医生原始草稿」及**防幻觉临床系统提示词**（严禁虚构症状/体征/数值/药名、严禁照搬范例数值、保持时间与阴阳性前后一致、纯正文输出），润色后回填下框并提供一键「撤销还原」；
  - `AndroidManifest.xml` 新增按需 `INTERNET` 权限，仅在用户手动点击「AI 润色」或「测试连接」时发起请求，API Key 仅存本机私有配置且绝不写入日志或导出文件。
- **设置页置顶「临床模板与 AI 助手」分组 + 模板库升级为全屏 `LazyColumn` 页面**（`SettingsTabScreen.kt` / `ClinicalTemplateSheets.kt`）：
  - 将「临床模板库管理」（展示实时科室/病种数）与「AI 病历润色设置」（展示就绪状态）置于设置页最醒目顶部独立分组；
  - 将原 `ModalBottomSheet` 模板库改造为全屏 `TemplateLibraryScreen`（顶部返回/导入导出 + 纯 `LazyColumn` + 底部固定主操作栏），彻底根治底部抽屉滑到顶/底时的拖拽手势顿挫。
- **患者页与查看页全面精简对齐**（`PatientsTabScreen.kt` / `PatientNotesStore.kt`）：
  - 患者卡片去除零碎小块标签，仅展示简洁的病历大分类进度胶囊（如 `入院 4/9`、`病程 0/4`）；
  - 患者列表顶部默认只显示科室栏，点选具体科室后下方才展开该科室疾病统计筛选；
  - 患者「查看」详情页新增与首页一致的 6 栏目筛选条（`全部 / 入院 / 病程 / 评估 / 沟通 / 出院 / 其他`），标准 Markdown 导出升级为按临床阶段顺序自动规范合并。
- **云端构建与校验（Run `47117873840`，3m38s，一次通过）**：产出 `CareKey-Lite-Bidirectional-v4.0-test30-lite18-clinical.apk`（**5.8 MB**），`SHA256SUMS.txt` 校验 `OK`，内置 Win/Mac 离线脚本齐全（待 Android 真机实测与 DeepSeek API 连通验证）。

---

## 2026-12-03｜二轮真机体验精修：修复键盘遮挡输入框、6 栏目对齐自动跳转与去除默认患者（Commit `a0f007e` / `lite17-clinical`）

- **键盘弹起布局彻底重构**（`BlockEditorScreen.kt`）：将编辑页中部改为 `verticalScroll` 可滚区域，下框正文区锁定最小可视高度 `168dp`（键盘收起时 `240dp`），上框「模板参考提示」在键盘弹起时限高 `92dp` 内部可滚；键盘弹起时「发送」按钮置顶至标题栏，底部三行工具条收敛为单行紧凑横向条，彻底解决软键盘压扁/遮挡正文输入框的问题。
- **首页 6 栏目与模板分类严格对齐 + 自动跳转定位**（`ClinicalModels.kt` / `ClinicalTemplateCatalog.kt` / `ClinicalTemplateStore.kt` / `ClinicalTemplateSheets.kt`）：
  - 首页筛选升级为 `全部` + 6 栏目：`入院` / `病程` / `评估` / `沟通` / `出院` / `其他`，与模板库中的 7 类文书（`入院记录` / `首次病程记录` / `主治主任查房` / `入院评估` / `医患沟通记录` / `出院记录` / `其他文书`）严格绑定；
  - 升级读取旧版模板树时无损保留用户已自建科室/病种，自动迁移阶段归属并补齐「其他文书」；
  - 从首页任意栏目点「套用模板」或「模板/加块」时，自动选中对应文书分类并通过 `LazyRow` 自动水平滚入视野，无需再次手动寻找。
- **去除自动生成的默认患者 + 修复按钮截断**（`PatientNotesStore.kt` / `BlockWorkspaceScreen.kt` / `PatientsTabScreen.kt`）：初始及清空后保持干净 0 患者空态并直接展示「新建患者档案」主按钮；修复首页空分块卡片右侧按钮「`+ 新建空…`」文字截断。
- **云端构建与校验（Run `47112463776`，3m6s，一次通过）**：产出 `CareKey-Lite-Bidirectional-v4.0-test30-lite17-clinical.apk`（**5.7 MB**），`SHA256SUMS.txt` 校验 `OK`，确认零 `INTERNET` 权限且内置 Win/Mac 离线脚本齐全（待 Android 真机复测验证）。

---

## 2026-12-03｜临床快速录入交互大幅精简、三层可编辑模板树与上下分框语音编辑器（Commit `3087c10` / `lite16-clinical`）

### 1. 真机体验复盘后的减法重构（聚焦“快、清、准”）
- **移除冗余界面与弹窗干扰**：
  - 彻底移除「入院初始态」快照条/弹窗、全部「复盘」按钮与 `学习复盘` 阶段、编辑器「下一处待填 (`N`)」按钮与卡片 `待填 N 处` 徽章、「病种短语」切换条以及发送前质控弹窗拦截（点击发送即直发电脑）；
  - 新建/默认患者不再自动生成多余的空白「随记」块，升级读取旧版数据时自动清理未填写过的旧「随记」空块；
  - 顶部阶段筛选精简为 4 枚：`全部` / `入院` / `病程` / `出院与沟通`；编辑器保留顶部可折叠「质控要点」作为纯提醒。
- **核心编辑器范式改造——“上框模板参考 + 下框独立语音录入”**（`BlockEditorScreen.kt`）：
  - 套用常规病历模板时，模板内容存入 `PatientBlock.templateHint` 展示在上方可折叠「模板参考提示」卡中（支持需要时一键「填入正文」），下方独立正文框默认留空供医生对照提示直接语音听写，也为后续接入 AI 润色回填再发电脑预留清晰结构；
  - 出院健康宣教保留在对应疾病谱「出院记录」的最后一个分块，标记 `prefillContent = true` 套用即直填正文。
- **三层可编辑临床模板库引擎**（`ClinicalTemplateStore.kt` / `ClinicalTemplateCatalog.kt` / `ClinicalTemplateSheets.kt`）：
  - 统一组织为「**科室 → 疾病谱（每科首位带「通用模板」应对多症状未明诊断）→ 病历文书分类 → 分块模板**」并持久化保存（`carekey_template_tree_v1.json`）；
  - 入院记录按分块式 HIS 习惯将「既往史」「个人史」「婚育史」「家族史」拆分为 4 个独立模块（共 9 块）；
  - 支持自由新增/重命名/删除科室、疾病谱、文书分类与分块模板，并支持**以任意已有科室或疾病谱模板为蓝本一键复制衍生**后再微调，以及 SAF 零权限 JSON 导入/导出备份；同步在「设置」页开放「临床模板库管理」直达入口。
- **首页直接编辑当前/默认患者 + 标准 Markdown 合并导出**（`BlockWorkspaceScreen.kt` / `PatientsTabScreen.kt` / `PatientNotesStore.kt`）：
  - 首页当前/默认患者卡新增直接编辑按钮，新建与编辑患者改为「先选科室 → 再选疾病谱（含通用模板）」；
  - 患者详情页与导出升级为干净标准的单文件 Markdown（YAML Frontmatter + 摘要引用 + 按文书大类自动分组的 H2/H3 结构，自动跳过空白块且绝不混入参考提示）。
- **云端构建与校验（Run `47107098765`，2m27s，一次通过）**：
  - 产出 `CareKey-Lite-Bidirectional-v4.0-test30-lite16-clinical.apk`（**5.7 MB**），本地下载校验 `SHA256SUMS.txt` `OK`，确认零 `INTERNET` 权限且内置 Win/Mac 离线脚本齐全（待 Android 真机二次体验反馈）。

---

## 2026-12-03｜临床文书模板引擎初版（Commit `76b9dcc` / `lite15-clinical`）

### 1. 架构升级与数据层（Commit `76b9dcc`）
- **开发分支与安全回退保障**：在独立分支 `feat/clinical-templates` 推进开发（`main` 保持 `ea0e120` 稳定不动），同步保留本地全量备份快照；ESP32-S3-Zero 固件代码零改动，Android 客户端继续严守零联网/零外部存储权限。
- **新增临床领域引擎（`com.hidble.phonekeyboard.clinical/`）**：
  - `ClinicalModels.kt`：定义 4 阶段分组（`初始与入院` / `病程查房` / `沟通与出院` / `学习复盘`，其中 `学习复盘` 强制 `sendableToHis = false` 防止误发进 HIS）、心血管内科 7 大疾病谱（胸痛/ACS、心衰、高血压、室上速、房颤、晕厥/头晕、动脉硬化/通用，架构预留跨科室 `departmentId`）、10 类核心住院文书模型、`InitialBaseline`（入院初始状态快照）与 `RetrospectiveSummary`（最终诊断/诊断修正/核心收获）。
  - `ClinicalTemplateCatalog.kt`：内置全面**去院名化**的 6 大住院文书（入院记录 24h、首次病程 8h、主治/主任查房 48h/72h、入院评估、医患沟通 4 场景、出院记录 24h）× 7 大疾病谱骨架与附录 6 大疾病/术后标准出院健康宣教；实现跨文书变量渲染（`{{主诉}}`/`{{生命体征}}`/`{{关键辅检}}`/`{{过敏史}}`/`{{初步诊断}}` 自动从患者初始快照或已有语义块预填，未填处保留 `【占位槽】`）及按病种动态切换的高频阴阳性/查体微短语胶囊。
  - `ClinicalQualityGuard.kt`：提供分块定向质控红线速查清单与发前纯本地体检（扫描未填 `【...】`/`____`、诊断依据丙级病历套话红线、尿量与二便矛盾、水肿矛盾、房颤心率脉率核对、SpO₂ 吸氧状态漏注、危重体位与步入病房矛盾及 18 位证件号脱敏提醒；无问题零弹窗，命中后支持一键跳转修改或人工核实放行）。
  - `CustomTemplateStore.kt`：支持将任意信息块「存为我的自定义模板」（可自定义科室名便于轮转扩展），并支持 SAF 零权限 JSON 导出备份与导入合并。
- **患者存储向下兼容升级（`PatientNotesStore.kt` Schema v2）**：
  - 兼容读取旧版 v1 JSON；新建患者默认自动生成可自由修改的脱敏床号（`01床` 顺延）与代号（`患者 A` 顺延）；升级 Obsidian `.md` 导出为「YAML Frontmatter + 入院初始状态快照表格 + 按阶段分组住院文书 + 临床复盘摘要」。
- **工作台、编辑器与复盘页全面升级**：
  - `BlockWorkspaceScreen.kt`：新增顶部疾病谱徽章、紧凑折叠「入院初始态」快照条、方式 1 阶段筛选胶囊、块待填槽计数提示与「模板/加块」统一抽屉（`ClinicalTemplateSheets.kt`）；学习复盘阶段屏蔽发电脑按钮；
  - `BlockEditorScreen.kt`：放大编辑页新增可折叠质控红线速查条、工具栏「下一处待填 (`N`)」一键全选跳转覆盖与病种快捷短语切换（极简模式保持原样零干扰）；
  - `PatientsTabScreen.kt`：新增按疾病谱与「诊断修正」筛选胶囊、卡片展示初态/终诊/收获，复盘全屏页增加初始态对比卡与最终结论卡。
- **云端构建与校验（Run `47098156185`，3m56s，一次通过）**：
  - `.github/workflows/build-android.yml` 增配 `feat/**` 分支构建，产出 `CareKey-Lite-Bidirectional-v4.0-test30-lite15-clinical.apk`（**5.7 MB**），拉回本地 `dist/carekey-lite-clinical-apk/` 后 `SHA256SUMS.txt` 校验 `OK`，确认零 `INTERNET` 权限且内置 Win/Mac 离线脚本齐全（待 Android 真机实测体验与 ESP32-S3-Zero 实机联调）。

---

## 2026-12-02｜双向剪贴板回传全链路开发、单文件 PC 脚本精简与云端构建全绿

### 1. 双向剪贴板回传全栈实现（Commits `7177aeb`、`c949b95`）
- **需求与架构定型**（详见 [DEVELOPMENT_PLAN.md](DEVELOPMENT_PLAN.md)）：
  - 在严守默认 `keyboard_only` 纯单向安全基线的前提下，新增可选 `bidirectional_hid` Profile（面向个人电脑或经授权的 Windows 10/11、macOS 仅放行 HID 传输的环境）；
  - `bidirectional_hid` 固件为单向版的超集：刷入这一份即同时支持「手机 → 电脑单向打字」与「电脑 → 手机剪贴板回传」。
- **ESP32-S3-Zero 固件改造**（`firmware/main/bridge.c`、`firmware/sdkconfig.bidirectional_hid.defaults`、`firmware/main/CMakeLists.txt`）：
  - 新增 `ENABLE_BIDIRECTIONAL_HID` 编译宏（默认 `0`）与 `CONFIG_TINYUSB_HID_COUNT=2`；
  - 双向模式使用独立 USB VID/PID `0x303A:0x4012`（避免 Windows 缓存旧单接口描述符），枚举为接口 0 标准 HID 键盘 + 接口 1 `Vendor Raw HID`（64 字节固定双向帧、`UsagePage 0xFF00`、无 Report ID）；
  - 实现 64 字节二进制协议（`START / DATA / END / CANCEL / PING` + `CRC-16/CCITT-FALSE`，单条上限 32 KB，PSRAM 缓冲），`tud_hid_set_report_cb` 按 `instance` 隔离并同时兼容 Interrupt OUT（`report_type=0`）与 Control `SET_REPORT`（`report_type=OUTPUT`）；
  - BLE Service `0x1234` 新增特征 `0x1237`（`READ | NOTIFY | INDICATE`），`clip_tx_task` 按 `ble_att_mtu(conn)` 动态分片，优先走 `INDICATE` 等待 `BLE_GAP_EVENT_NOTIFY_TX` 中的 `BLE_HS_EDONE` 确认逐包零丢包，兼容 `NOTIFY` 降级；
  - 新增 WS2812 回传成功亮白青双闪（500ms）灯效；
  - `.github/workflows/build-firmware.yml` 升级为双 Profile 矩阵自动构建，产出明确分离的 `keyboard_only` 与 `bidirectional_hid` 合并固件。
- **CareKey Lite 双向 Android App 迁入与扩展**（`android/` + `.github/workflows/build-android.yml`）：
  - 基于上游 `carekey-suite-lite/android`（MIT）迁入本仓库（移除旧版内置二进制固件，经扫描确认零敏感信息）；
  - `BoardBleManager.kt` 实现 `0x1236 → 0x1237` 级联 CCCD 订阅（优先 Indicate，无 `0x1237` 时自动降级兼容单向固件），兼容 Android 9–14（API 28–34）双回调签名；
  - 新增 `PcClipboardStore.kt` 与 `InpatientApplication.kt` 全局生命周期监听：收件重组与 20 条持久化历史下沉至单例，不随 `Activity.onPause` 丢包；前台自动写入系统剪贴板并刷新卡片，后台弹出带「一键复制」动作的高优先级通知（点按回前台触发剪贴板写入，适配 Android 10+ 后台剪贴板限制）；
  - `LiteKeyboardActivity` 新增「来自电脑剪贴板」卡片（状态、预览、复制、填入输入框、历史弹窗）并升级版本号至 `v4.0-test30-lite9-bidir`；
  - 修复 `PcClipboardStore.kt` 一处 Kotlin `when/if` 表达式分支收尾问题（Commit `c949b95`）后，GitHub Actions（JDK 17 + Gradle 8.4）打包成功。
- **跨平台 WebHID 调试页**：
  - 新增 `tools/web/clipboard-debug.html` 与本地启动脚本 `tools/web/serve.sh`，供 Chrome/Edge 在 `http://localhost` 调试 `PING` 与收发日志。

### 2. PC 端脚本精简为“每平台唯一单文件” + 单快捷键聚焦（Commit `4483e45`）
- **体验复盘与简化**：
  - 结合实际高频习惯（选中文字 → 按 `Ctrl+Alt+C` 一键复制并自动发送到手机），移除冗余快捷键与分散的多入口脚本；
  - **Windows 10/11**：将原 4 个文件合并为唯一单文件 `tools/windows/CareKey_Clipboard_Win.bat`（UTF-8 无 BOM + CRLF，`.bat` 内嵌 PowerShell 5.1 + C# 5.0 调系统 `SetupAPI`/`hid.dll`/`RegisterHotKey`），双击静默驻留托盘，仅注册 `Ctrl+Alt+C`（自动等待松开 `Alt`、模拟 `Ctrl+C` 并轮询 `GetClipboardSequenceNumber` 极速读取；无新选中时自动兜底发已有剪贴板）；
  - **macOS**：将原 4 个文件合并为唯一单文件 `tools/macos/CareKey_Clipboard_Mac.command`（内嵌纯系统 `python3` + `ctypes` 调 `IOKit.framework`，零 pip 依赖，Vendor HID 无需输入监控权限）；通过系统自带「快捷指令 Shortcuts」绑定 `Control+Option+C` 即可直接接收选中文本静默发往手机，Finder 双击则打开检测与测试菜单。

### 3. 关键技术踩坑与规避记录
1. **TinyUSB Interrupt OUT 回调参数**：Interrupt OUT 触发 `tud_hid_set_report_cb` 时传入 `report_type == 0 (HID_REPORT_TYPE_INVALID)` 而非 `HID_REPORT_TYPE_OUTPUT`，因此接口 1 帧解析不能限制 `report_type == OUTPUT`。
2. **NimBLE Indication 确认状态码**：`BLE_GAP_EVENT_NOTIFY_TX` 对 Indication 发出瞬间先报 `status == 0`，收到对端 ATT Confirmation 才报 `status == BLE_HS_EDONE`，流控信号量仅应在 `status != 0` 时释放并校验 `BLE_HS_EDONE`。
3. **Windows PowerShell 5.1 内联 C# 兼容性**：系统内置 `Add-Type` 使用 C# 5.0 编译器，所有内联代码须避免 `$"..."`、`?.`、`out var` 等 C# 6+ 语法，并通过 `windows-latest` CI 实测验证。
4. **单文件自切片分隔符自命中**：`.bat` 与 `.command` 读取自身源码做字符串 `split` 时，分隔符字面量必须拆段拼接（如 `'###__CAREKEY_' + 'PS1_START__###'`），防止切中引导命令自身；同时 macOS 避免用 heredoc 占用 `stdin`，以完整保留交互终端 `isatty()` 与「快捷指令」输入透传。

### 4. 今日云端构建与校验结果（均已拉回 `dist/` 并完成 SHA-256 校验）
- **Build ESP32-S3-Zero Firmware**（Run `46807579900`）：`keyboard_only`（801 KB）与 `bidirectional_hid`（806 KB）双 Profile 全绿；
- **Build CareKey Lite Android APK**（Run `46808067569`）：`CareKey-Lite-Bidirectional-v4.0-test30-lite9.apk`（12 MB）构建成功；
- **Verify PC Clipboard Scripts**（Run `46810626738`）：`windows-latest` 原生 `cmd.exe` 执行 `CareKey_Clipboard_Win.bat --self-test`、`macos-latest` 执行 `CareKey_Clipboard_Mac.command --self-test` 及 WebHID CRC16 自检全部通过；
- **待办**：尚未在 ESP32-S3-Zero 真机、真实 Windows/macOS 与 Android 手机上完成烧录与端到端实机联调。

### 5. CareKey Lite 2.0 液态磨玻璃 UI 全面重构与 BLE `0x1237` 动态开关（Commit `328c092`）
- **视觉升级（Morning Mist Liquid Glass 晨雾白液态磨玻璃 + Obsidian Night 曜石青深色双主题）**：
  - 新增 `AmbientGlassBackgroundView.kt`：绘制柔和多色弥散光晕底幕（浅色：晨雾底 + 薄荷青/晴空蓝/淡紫光斑；深色：深炭蓝 + 深海青/靛蓝光斑），Android 12+ 自动叠加硬件加速 `RenderEffect.createBlurEffect(90f)`；
  - 全面采用半透明斜向渐变磨玻璃卡片 + 1.25dp 亮白折射高光边 + 冷调柔影 + 13 枚统一线性矢量图标，替代原有扁平深色堆砌表单与原生 `Spinner`/Unicode 字符；
  - 重构主界面为顶部 56dp 双药丸胶囊（连接状态 + 模式/速度设置）+ 大面积沉浸式输入卡片（内联横向常用语胶囊条）+ 动态变形发送控制条（待机单主按钮 / 发送中平滑切为实时进度条+暂停+红色急停）+ 底部悬浮双 Tab 液态玻璃导航胶囊（「输入」/「收件箱」）；
  - 重构底部设置抽屉（`BottomSheetDialog`，Android 12+ 启用窗口级 `FLAG_BLUR_BEHIND` 实时高斯虚化背景），收纳 2×2 中文模式芯片组、打字速度滑杆、外观主题三段切换（默认晨雾白浅色）；
  - 重构设备连接页（`LiteConnectionActivity`），升级为圆角磨玻璃卡片列表，支持按 RSSI 渲染 3 档信号强度格数图标与 `ESP32 终端` / `直连电脑` 类型徽章。
- **BLE `0x1237` 运行时动态订阅/退订开关**：
  - `BoardBleManager.setClipboardReceiveEnabled()` 支持不断连蓝牙即时向 `0x1237` CCCD 写入 `DISABLE_NOTIFICATION_VALUE` 或 `ENABLE_INDICATION_VALUE`，开关关闭后 ESP32 立即感知并向 PC 回报未订阅状态；同步新增「前台自动写入手机剪贴板」独立开关。
- **云端构建**：GitHub Actions Run `46813763204` 一次编译通过（1m41s），产出 `CareKey-Lite-Bidirectional-v4.0-test30-lite10-glass.apk`。

### 6. 双链路状态指示、高频效率增强、硬件防刺眼/断电记忆与离线 PC 脚本一键部署（Commit `54312f5`）
- **ESP32-S3-Zero 固件增强**（`firmware/main/bridge.c`）：
  - **双链路 USB 状态实时上报**：订阅 BLE `0x1236` 时立即回报一次 `STATUS:USB=1/0`，`tud_mounted()` 挂载/拔出跳变时实时推送，供手机端同时区分「手机 ↔ ESP32 蓝牙」与「ESP32 ↔ 电脑 USB」两段链路；
  - **2 分钟空闲自动息灯（夜班护眼）**：引入 `LED_IDLE_OFF_MS = 120000`，仅在静默待机超时后自动熄灭 WS2812 RGB 灯，任意蓝牙/USB 事件、命令或剪贴板回传瞬时唤醒；
  - **NVS 断电记忆**：使用 `nvs_flash`（命名空间 `carekey`）在值变化时按需持久化 `umod`、`speed`、`aalt`、`mhex` 四项偏好，重启自动恢复且避免无效擦写。
- **CareKey Lite 2.0 效率与运维增强（`v4.0-test30-lite11-glass`）**：
  - **冷启动静默自动重连 + 双链路顶部胶囊**：主界面冷启动后在后台静默尝试直连上次 ESP32，顶部状态药丸新增「手机↔板」与「板↔电脑」双状态圆点及文案（如 `蓝牙已连 · USB 已连` / `蓝牙已连 · 电脑未连`）；
  - **一键粘贴与高频控制微键**：输入框工具栏新增「粘贴」胶囊（轻点粘贴进输入框、长按直接粘贴并发送），以及 `回车`、`退格`、`Tab`、`撤销`、`全选` 5 个高频微键（选 macOS 十六进制模式时 `撤销`/`全选` 自动切换为 `Cmd+Z`/`Cmd+A`，Windows 模式自动走 `Ctrl+Z`/`Ctrl+A`）；
  - **防输入法干扰开关与硬件 DEBUG 诊断弹窗**：设置抽屉新增 `ASCII_ALT`（GBK 下用 `Alt` 码发英文防中文输入法劫持）开关，并接入硬件 `DEBUG` 实时参数读取弹窗（展示固件 USB 挂载、NumLock/CapsLock、模式与速率状态）。
- **离线 PC 脚本部署（免 U 盘免联网通过键盘键入生成脚本）**：
  - 新增构建生成器 `scripts/gen_android_bootstrap_assets.py`：将 `tools/windows/CareKey_Clipboard_Win.bat` 与 `tools/macos/CareKey_Clipboard_Mac.command` 经 `gzip + base64` 压缩封装为 **100% 纯 ASCII 自校验引导脚本**（内置 SHA-256 完整性校验与自动还原，规避 Windows 记事本 ANSI/UTF-8 编码损坏并将总打字量缩减约 60%–70%），生成 `android/app/src/main/assets/pc_scripts/Deploy_CareKey_Win.bat`（12,693 字符 / 163 行）与 `Deploy_CareKey_Mac.command`（9,925 字符 / 141 行）；
  - 设置抽屉新增「离线部署电脑脚本」入口：提供 Windows / macOS 选择与改后缀引导，确认后 3 秒倒计时供用户将电脑光标点入空白记事本/文本编辑器，随即按行批量发送 `TEXT:<line>` + `KEY:ENTER`（支持实时行数进度显示与随时红色急停）；电脑端保存改后缀双击运行即可自动校验并原地还原出完整 `CareKey_Clipboard_Win.bat` 或 `CareKey_Clipboard_Mac.command`（自动 `chmod +x`）；
  - `.github/workflows/build-android.yml` 与 `.github/workflows/verify-tools.yml` 同步集成自动刷新生成与跨平台还原字节级比对校验（Windows `fc /b`、macOS `cmp -s`）。
- **最新云端构建与校验（全绿并已拉回 `dist/` 完成 SHA-256 校验，待真机实测）**：
  - **Verify PC Clipboard Scripts**（Run `46816407515`）：Win/macOS 单文件脚本自检 + 离线引导脚本还原字节一致校验 + WebHID CRC16 全绿；
  - **Build CareKey Lite Android APK**（Run `46816407599`，1m39s）：产出 `CareKey-Lite-Bidirectional-v4.0-test30-lite11-glass.apk`（12 MB）；
  - **Build ESP32-S3-Zero Firmware**（Run `46816407567`）：产出 `keyboard_only`（784 KB）与 `bidirectional_hid`（788 KB）双 Profile 合并固件。

### 7. CareKey Lite 3.0 Orion 风格 Material 3 Expressive（Jetpack Compose）三 Tab 全面重构（Commits `c006579`、`66d898f`、`0cf8f11`）
- **架构升级（原生 Compose + M3E，底层协议 100% 复用并加固）**：
  - 将 Android 构建链升级至 Gradle `8.13` + AGP `8.13.2` + Kotlin `2.1.21` + `compose-bom:2026.05.01` + `androidx.compose.material3:material3:1.5.0-alpha15` + `androidx.graphics:graphics-shapes:1.0.1`（保留 `viewBinding` 共存）；
  - `BoardBleManager.kt` 补充 `BoardLinkSnapshot` 响应式 `StateFlow`（消除多页面回调相互覆盖）、`onCharacteristicChanged` 过期 GATT 防护、`OK:STOPPED` 急停清理与 `MAC_HEX:0/1` 指令同步；
  - `PcClipboardStore.kt` 扩展 5 档明暗模式（浅色 / 暮灰 Dusk / 深色 / 纯黑 OLED / 自动）、6 套精选调色板（默认 **海洋青 Ocean**）与 Android 12+ Material You 壁纸动态取色持久化（全离线零联网，不下载远程字体）。
- **Orion Store 风格三 Tab 界面重构（`ui/expressive/`）**：
  - **输入 Tab**（`KeyboardTabScreen.kt`）：顶部双链路状态药丸（手机↔ESP32 蓝牙 + ESP32↔电脑 USB）+ 右侧模式/速率速切胶囊；`28dp` 柔和色阶输入卡集成一键粘贴（轻点粘贴 / 长按直接粘贴并发送）、5 枚自适应 Win/Mac 快捷编辑微键与内联常用语胶囊；待机大主按钮按压弹性形变，发送/离线脚本释放时平滑切换为 M3E **波浪进度条（`LinearWavyProgressIndicator`）** + 暂停/红色急停；底部附带电脑剪贴板速览卡；
  - **收件箱 Tab**（`InboxTabScreen.kt`）：实时双向通道状态横幅、最新一条高亮大卡与 28dp/4dp 分段圆角历史列表（支持全文底部抽屉查看/复制/填入/删除），空态配缓慢自转的 9 瓣曲奇徽章（`MaterialShapes.Cookie9Sided`）；
  - **设置 Tab**（`SettingsTabScreen.kt`）：告别拥挤弹窗，采用 Orion 招牌的彩色粉彩几何底托图标 + 4 组 28dp/4dp 分段设置卡（连接与 `DEBUG` 硬件诊断 / 2×2 中文模式+速率滑杆+`ASCII_ALT`+`MAC_HEX` / `0x1237` 动态开关+自动复制+离线部署 Win/Mac 脚本抽屉 / 5 档明暗+Material You+6 套调色板即时热切换）；
  - **底部悬浮药丸三 Tab Dock**（`OrionFloatingPillDock`）：居中悬浮药丸导航，软键盘弹起时自动平滑收起不遮挡输入；
  - **设备连接页**（`LiteConnectionActivity.kt`）：顶部 `OrionMorphHero` 90° 弹簧形变状态徽章 + 双链路状态标签 + `LoadingIndicator` 扫描按钮 + ESP32 置顶且按 RSSI 排序的分段设备列表。
- **构建踩坑与性能优化**：
  - 首次云端构建中 Kotlin 编译 0 报错一次通过，但 `mergeExtDexLite` 触发 Gradle 默认 512MB 堆 OOM；通过配置 `org.gradle.jvmargs=-Xmx4g` 解决（Commit `66d898f`）；
  - 随后将 `lite` 切换为 `debuggable false` + 安全 R8 裁剪（`minifyEnabled true`、`shrinkResources true`、完整保留 `com.hidble.phonekeyboard.**` 并沿用 debug 签名可无痛覆盖安装，Commit `0cf8f11`），解锁 Compose 正式级流畅动效的同时将 APK 从 67 MB 压降至 **5.7 MB**；
  - **云端构建**：GitHub Actions Run `46840559885` 全绿（3m21s），产出 `CareKey-Lite-Bidirectional-v4.0-test30-lite12-orion.apk`（5.7 MB）。

### 8. 全仓无关文件大扫除与零联网权限精简（Commit `a5eed1b`）
- **清理无关代码与遗留资源（共移除 113 个文件 / 15,864 行）**：
  - 删除上游遗留的 19 个临床住院病历与大模型 LLM Kotlin 类及 `medical-record-workspace.html`，仅保留 14 个核心蓝牙/键盘/剪贴板业务类 + 7 个 `ui/expressive/` Compose 页面；
  - 删除已被 Compose 100% 替代的 `AmbientGlassBackgroundView.kt`、全部 23 个旧 XML 布局、废弃 drawable 与旧版色表，并移除 `viewBinding`、`constraintlayout`、`recyclerview` 依赖；
  - 删除非目标板卡遗留文件 `scripts/build_supermini_firmware.ps1`、`firmware/sdkconfig.yds3.defaults`、旧版 `android/gradle/wrapper` 与本机残留测试包；
  - 从 `AndroidManifest.xml` 中移除 `INTERNET`（联网权限）、`FOREGROUND_SERVICE_DATA_SYNC` 与 `LlmRunService`，使 CareKey Lite 成为真正的**零联网权限纯离线蓝牙工具**。
- **最新云端复验全绿**：
  - `Build CareKey Lite Android APK`（Run `46843185339`，2m33s）：APK 进一步瘦身至 **5.2 MB**，本地 SHA-256 校验 `OK` 且内置 Win/Mac 离线脚本齐全；
  - `Build ESP32-S3-Zero Firmware`（Run `46843185304`）：双 Profile 固件构建同步全绿（待真机烧录实测）。

### 9. 临床自由分块工作台、患者归档复盘与 Obsidian `.md` 导出、极简模式开关、USB 未挂载发字拦截及方案 A 自适应图标（Commit `8133b0e`）
- **方案 A 全新 Orion 海洋青自适应图标**：
  - 按 Orion 几何秩序重构 Android Adaptive Icon（`ic_launcher_background.xml` 海洋青渐变 `#00D2B4 → #0077C2 → #0049E6`、`ic_launcher_foreground.xml` 居中 0.76 缩放纯白三元几何键帽、`ic_launcher_monochrome.xml` Android 13+ Material You 单色图层与 `ic_notif_carekey.xml` 24dp 纯白通知小图标），并清理过时 PNG mipmap 与旧图标资源。
- **固件状态闭环加固（USB 未插电脑发字前置拦截）**：
  - `LiteKeyboardActivity` 在文本发送、快捷微键及离线脚本释放前统一校验 `BoardLink.isBoardUsbMounted() == false`，当蓝牙已连板子但 USB 未挂载电脑时立刻友好拦截并弹出提示，避免干等 15 秒触发固件 `ERR:HID_NOT_READY`。
- **临床自由分块录入 + 放大沉浸编辑器 + 患者归档与 Obsidian `.md` 导出**：
  - 新增纯离线原子 JSON 存储 `PatientNotesStore.kt`（本机私有目录 `carekey_patients_v1.json`，零联网/零存储权限）：每位患者自由增删改信息块（新建患者默认仅含 1 个空白块「随记」，不强加固定模板；添加块时提供常见临床标签参考也可任意命名）；
  - 新增 `BlockWorkspaceScreen.kt` 与 `BlockEditorScreen.kt`：支持顶部快速切换患者、单块放大全屏沉浸录入（含粘贴轻点/长按直发、5 枚自适应微键、常用语与单块发送）、上下调整块顺序、单块直接发送至电脑（适配 HIS 分框字段），以及「发送全部信息块到电脑（自动带 `【块标题】` 分段）」；
  - 收件箱「填入」智能联动：分块模式下点击「存为新块」会自动为当前患者新建带时间戳的信息块（如 `来自电脑 14:25`）；极简模式下直接填入单输入框；
  - 新增底部第 2 Tab「患者」（`PatientsTabScreen.kt`）：支持按患者名/备注/块标题/内容搜索、查看每名患者所有分块摘要与字数、进入全屏临床复盘视图，并通过 Android SAF（`ActivityResultContracts.CreateDocument("text/markdown")`）零权限导出单个或全部患者为 **Obsidian 兼容 `.md` 文件**（含 YAML Frontmatter、H1/H2 结构与 `#CareKey` 标签）。
- **极简模式持久开关**：
  - 设置页顶部新增「工作模式 → 极简模式（单框快速输入）」开关（持久化至 `PcClipboardStore`，下次启动自动记住状态）；开启后隐藏「患者」Tab 与分块界面，自动切回 3 Tab（输入 / 收件箱 / 设置）极速单框工作流；关闭即无缝恢复 4 Tab（输入 / 患者 / 收件箱 / 设置）且原有患者数据完整保留。
- **云端构建与校验（全绿并已拉回 `dist/`，待真机实测）**：
  - `Build CareKey Lite Android APK`（Run `46851165537`，3m29s，一次通过）：产出 `CareKey-Lite-Bidirectional-v4.0-test30-lite13-orion.apk`（**5.4 MB**，零联网/零存储权限），本地 `SHA256SUMS.txt` 校验 `OK` 且内置 Win/Mac 离线脚本完整；核心固件代码本次未做任何改动。

### 10. 顶部双段链路状态、设置页断行修复、内存环形运行日志与极简沉浸式输入（Commit `328664b`）
- **顶部双链路状态药丸升级（布局 A）**：
  - 重构 `DualLinkStatusPill` 为单行双层双段药丸，无论是否连接均始终明确展示左侧 `手机↔硬件`（蓝牙状态）与右侧 `硬件↔电脑`（USB 状态：待连硬件 / USB 未插 / USB 已连 / USB 双向），手机直连电脑时切换为 `手机↔电脑` / `硬件桥接`；统一复用于临床分块首页与极简模式首页。
- **修复设置页文字截断**：
  - 移除 `OrionRow` 副标题 `maxLines = 2` 硬截断限制，确保所有设置项说明在常规与系统大字号下完整自然换行。
- **设置页新增「运行日志（本次连接）」**：
  - 升级 `LogStore.kt` 为线程安全纯内存环形缓冲区（上限 **300 条**，超限淘汰最旧记录，绝不落盘卡顿），按「下一次发起新连接时自动清空上一轮」策略管理，保证断线/握手失败后仍可完整回看与导出；
  - 在 `BoardBleManager.kt`、`PcClipboardStore.kt`、`LiteConnectionActivity.kt`、`LiteKeyboardActivity.kt` 关键节点埋入脱敏诊断事件（BLE 连接/GATT 错误码/MTU/0x1236&0x1237 订阅、`STATUS:USB` 拔插、发字拦截、ACK 超时、剪贴板 CRC-16 校验），**绝不记录任何患者病历或剪贴板正文**；
  - 新增 `RuntimeLogScreen.kt`：支持按「全部 / 错误警告 / 手机↔硬件 / 硬件↔电脑」筛选、最新日志置顶、一键复制与 SAF 零权限导出 `.txt`（自动附带 App 版本、机型/系统版本与当前双链路状态诊断头）。
- **极简模式新增「放大」沉浸式输入**：
  - 极简输入框头部增加「放大」按钮，抽出 `ImmersiveTextEditorCore` 统一驱动临床分块放大编辑与 `MinimalImmersiveEditorScreen`，同步保留粘贴（轻点/长按直发）、5 枚微键、常用语、波浪进度条与直发电脑体验。
- **云端构建与校验（全绿并已拉回 `dist/`）**：
  - `Build CareKey Lite Android APK`（Run `46856372610`，2m50s，一次通过）：产出 `CareKey-Lite-Bidirectional-v4.0-test30-lite14-orion.apk`（**5.4 MB**，零联网/零存储权限），本地 `SHA256SUMS.txt` 校验 `OK`；核心固件源码未改动。

---

## 2026-12-01｜项目建仓、单向键盘基线审计优化与双系统中文支持

### 1. 基线调研与建仓（Commit `76ac1f6`）
- 对比上游 `carekey-suite` 分支，确认仅 `lite-input` 分支固件完整实现 GBK 汉字映射与自动 `NumLock`，迁入源码并逐项核查 Waveshare ESP32-S3-Zero（`ESP32-S3FH4R2`，4MB Flash + 2MB Quad PSRAM，USB `GPIO19/20`，UART0 `GPIO43/44`，BOOT `GPIO0`，WS2812 `GPIO21`）硬件与双 App（Lite / Clinical）协议兼容性；
- 修复 P0 缺陷：
  1. 修复 `handle_command()` 裁剪行尾空格导致 Lite 逐字发送空格全部丢失；
  2. 引入 `s_hid_mtx` 与按键超时阈值，根除保活看门狗打断正常 `Alt + 小键盘` 汉字输入的竞态；
- 完成 P1 增强：彻底化 `BOOT` / `STOP` 急停（清环形缓冲 + 清半截命令行）、拔插重置 `NumLock`、点亮 `GPIO21` WS2812 RGB 状态灯、基于 BLE MAC 后 4 位自动命名、新增 `ASCII_ALT` 可选防输入法干扰指令，并建立 GitHub Actions（`espressif/idf:v5.2.2`）云端自动编译工作流。

### 2. 稳定性加固与 macOS 中文支持（Commits `bde89dc`、`32e9647`、`061b102`）
- 新增主机 `CapsLock` 状态追踪与英文字母自动 `Shift` 反转补偿；
- 新增蓝牙断线后读空环形缓冲自动清理未闭合残片；
- 解耦蓝牙中文广播名与 USB 纯英文描述符（`Generic / USB HID Keyboard`）；
- 实现 macOS 双系统中文支持：将 App「十六进制」模式（`UMOD:1`）默认映射为 macOS `Option + 主键盘 4 位十六进制`（支持 BMP 与 UTF-16 代理对，无需按 `NumLock`），并在本机 macOS 实测系统自带「Unicode 十六进制输入」`Option+533b` 正常输出汉字「医」；
- 云端构建通过（Run `46677431366`），输出合并固件并落盘项目交接快照 [STATUS.md](STATUS.md)。
