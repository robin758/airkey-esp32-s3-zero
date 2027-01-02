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

## 主要视觉与交互特性

1. **三层常驻悬浮液态滑动胶囊（`LiquidGlassCapsuleDock`）**：支持 3-Tab 极简模式与 4-Tab 临床模式、横向拖拽与速度挤压/拉伸、色散折射透镜、每 2.5 秒背景亮度采样自适应遮罩、按压液态膨胀，以及与底部像素陪伴宠物 `PixelPetDockOverlay` 的严密图层解耦与精确坐标同步。
2. **动态氛围光晕 + Haze 2.2 吸顶毛玻璃**：所有主 Tab 与全屏二级页配备随连接/AI/错误状态呼吸变化的 360dp 斜向氛围光晕（绘制阶段跟随滚动，零重组），滚动后顶栏平滑淡入 ultraThin 实时毛玻璃。
3. **全局悬浮玻璃弹层（`GlassModalSheet`）**：通过覆写 `OrionModalSheet` 统一升级全应用 12+ 底部抽屉，支持机身物理 R 角同心圆角、压暗背景折射、拉满高自动过渡实色与 `SheetTheme` 明暗自适配。
4. **设置页实时搜索与液态玻璃实时预览**：设置首页集成搜索栏实时过滤分组与行项；外观二级页新增液态玻璃总开关、Clear ↔ Tinted 磁吸滑块与实时光学折射预览条、以及三档应用字号缩放。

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
