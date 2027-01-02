# Airkey Liquid (`android-liquid/`)

并行隔离版 Airkey Android 前端工程，借鉴 SimpMusic-UI 的 **Liquid Glass + Haze 2.2** 现代视觉体系重构，与原版 [`../android/`](../android/) 完全零冲突共存。

## 隔离与一键回退设计

- **双前端平行并存**：与原版 `android/` 共处于主干 `main`，日常开发互不干扰（各自独立触发 GitHub Actions 工作流）；原版底层后端、`firmware/`、`tools/`、`scripts/` 全部只读复用。
- **同包名无缝互盖**：与原版统一使用包名 `com.airkey.app`、应用名 `Airkey` 及同一套云端正式签名密钥，两版可直接免卸载互相覆盖安装并 100% 共享病例/收件箱/模板/AI 配置；液态玻璃专属偏好仍独立存于 `airkey_liquid_ui_prefs`，互切不冲突。
- **版本号自动联动**：执行 `python3 scripts/bump_version.py patch|minor|major` 时会自动同步更新 `android-liquid/app/build.gradle` 的 `versionCode` 与 `versionName`（自动保留 `-liquid` 后缀）；若删除 `android-liquid/`，版本脚本自动静默跳过。
- **源码自动覆写机制**：通过 AGP 9 Variant API（`SyncSharedBackendTask` + `addGeneratedSourceDirectory`）自动同步 `../../android/app/src/main/java` 中的 39 个核心后端、协议、AI 与像素宠物类，凡是存在于 `android-liquid/app/src/main/java` 同路径下的前端文件自动覆写生效。
- **一键回退**：删除 `android-liquid/` 及 `.github/workflows/build-android-liquid.yml` 即可 100% 恢复纯单前端仓库，原版构建零受影响。

## 核心技术栈

- **Gradle 9.6.0 · AGP 9.5.3 · Kotlin 2.5.0 · `compileSdk 37.2` · `targetSdk 35` · `minSdk 28`**
- **Jetpack Compose BOM `2026.11.01` · Material3 `1.5.0`**
- **`dev.chrisbanes.haze` `2.2.0`**（`haze` / `haze-blur` / `haze-blur-materials`，Android 12+ 硬件毛玻璃，Android 11- 自动安全降级不透明实色）
- **`io.github.kyant0:backdrop:2.0.2`** + **`io.github.kyant0:shapes:1.2.1`**（三层常驻悬浮液态滑动胶囊、实时折射弹层、圆形液态玻璃按钮与状态芯片）
- **`com.materialkolor:material-kolor:5.0.1`**

## 主要视觉与交互特性（阶段 1–3.3 完整重构）

1. **单次离屏捕获渲染底座（3 FBO → 1 FBO，性能模式 0 FBO）**：
   - 全应用 9 个主 Tab 与全屏二级页接入根级兄弟节点共享顶栏（`SharedTopBarHost` / `RegisterSharedTopBar` / `SharedBackdropTopBarOverlay`），彻底消除多层 `hazeSource` + `layerBackdrop` 嵌套捕获；
   - `LiquidRenderingPolicy`（正常模式 / 极速性能模式，低内存或 Android 11- 自动默认性能模式）在设置外观页一键切换；
   - 底栏常驻悬浮三层液态滑动胶囊（`LiquidGlassCapsuleDock`）启用静止态着色器合并（轻点零额外 Shader，仅横向拖拽切入完整折射透镜与可选棱镜色散），并与上方跨 Tab 悬浮迷你状态胶囊（`FloatingStatusMiniCapsule`）共享单份 900ms 延迟 + 滚动避让亮度采样器。
2. **功能驱动交互与核心工作台重构**：
   - **2×2 细线 Bento 硬件遥测看板（`BentoHardwareTiles`）**：接入蓝牙连接页与「设置 → 连接与硬件诊断」，直显无线链路波形、USB 挂载/OS 状态、双向瞬发/384KB 通道与打字速度弧形表盘/异常日志计数；
   - **弹性挤压动作条（`ElasticPushActionRow`）**：接入发送进度卡（暂停/急停）与连接页主动作栏；
   - **临床分块工作台与患者列表**：顶栏升级为 22dp 患者焦点卡（床号徽章 + 当前阶段完成度进度条），栏目条改为漂浮圆角胶囊，非空病历块与患者行全面升级为独立 20dp 纯白圆角卡（空块/免改 HIS 退居次级 16dp 柔灰卡，当前患者以左侧主色竖条凸显并附内联入院进度微条）；
   - **极简输入页 & 收件箱 & 宽屏自适应**：输入页新增发送通道与耗时预估徽章（点击直达模式/调速）及底部高频 3 枚微键（回车/退格/撤销）单行直达；收件箱支持一键切换 `3列/4列` 密度、分包采集横条原地自动滑出、0 角标纯净照片墙与有分组时默认「按分组」视图；宽屏/折叠屏（`≥ 680dp`）自动切至左侧 `NavigationRail`。
3. **统一现代视觉原语、独立现代矢量图标与防遮挡玻璃弹窗**：
   - **独立自适应矢量图标（`src/lite/res/drawable/ic_launcher_*.xml`）**：纯白 `#FFFFFF` 底 + 蓝青靛流动渐变「A」键翼（含悬浮空格胶囊与顶部无线信号点）及 Android 13+ 单色主题图层，零污染覆写且不影响原版 `android/` 图标；
   - **GitHub Primer 反向柔白层级 + 6 套现代明亮主色与乳白玉玻璃弹窗（`GlassModalSheet` + `SheetTheme`）**：浅色模式采用洁净柔白大底 `#FAFBFC` + 轻雾卡片 `#F2F4F8`（`0.75dp` 轻发丝边），纯白 `#FFFFFF` 仅留给顶/底栏液态玻璃胶囊、悬浮弹出菜单、纯白确认框与滑动胶囊（深色/暮灰/OLED 保留低噪 25° 氛围光晕）；6 套精选调色板浅色主色对标 Apple HIG / Tailwind / Linear 全面提亮并升级为圆点外环选择器，全站主按钮瘦身为 `48dp` 轻盈胶囊；空间管理与分组改名等弹窗全部收口至防顶撞状态栏的同心玻璃抽屉；
   - **全应用统一菜单、分段条与弹框门禁**：新增 20dp 大圆角悬浮菜单 `LiquidPopupMenu`（替换全端 11 处原生 `DropdownMenu`）、无硬描边弹簧滑动分段条 `LiquidSegmentedTrack`（替换全端 11 处原生 `SingleChoiceSegmentedButtonRow`）与纯白 `OrionConfirmDialog`，并由 `prepush_liquid.sh` 静态门禁统一守卫；
   - **设置页按需搜索 + 跟随当前主题的简洁磨砂试看条**：设置首页顶部采用按需展开的放大镜搜索；外观二级页移除开发者技术指标，保留紧跟当前明暗主题的可滑动磨砂预览条与「清透 ↔ 浓雾」实时滑块。

## 推送前检测与云端构建

### 1. 极速本地推送前检测（推荐，0 下载、0 Java 内存）

```bash
bash android-liquid/prepush_liquid.sh
```

约 1 秒内完成工程骨架与 Git 卫生检查、AGP 9 / SDK / 版本对齐校验、Manifest 与内嵌资源核验、全部 Kotlin 括号配平与 Liquid Glass 防崩溃静态分析、GitHub Actions YAML/Bash 语法检查以及隐私路径扫描，**不会下载 SDK 37 或启动任何 Java 守护进程**。

### 2. 云端 GitHub Actions 自动出包

在 `main`（或任意 `feat/**` / `fix/**` 分支）改动 `android-liquid/**` 并推送后，[build-android-liquid.yml](../.github/workflows/build-android-liquid.yml) 会在云端自动完成单测、Lint 与 R8 打包并产出 `Airkey-Liquid-vX.Y.Z-liquid.apk`；只改 `android/` 时不会触发本工作流，反之亦然。

### 3. 可选本地完整构建（需本地 SDK 37.2，结束时自动释放 Java 进程）

```bash
bash android-liquid/check.sh
```

本地构建产物位置：`android-liquid/app/build/outputs/apk/lite/app-lite.apk`
