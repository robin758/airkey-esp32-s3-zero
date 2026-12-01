# 项目进度与 AI 交接快照（Status & Handoff）

> 更新日期：2026-12-01  
> 公开仓库：`https://github.com/robin758/carekey-esp32-s3-zero`  
> 当前基线 Commit：`32e9647`（`main` 分支）  
> 最近一次成功云端构建：GitHub Actions Run `46677431366`（ESP-IDF `v5.2.2`，耗时 2m7s，零警告零错误）

---

## 1. 目标与边界（后续接手必读）

- **目标**：为 **Waveshare ESP32-S3-Zero**（标准版 `ESP32-S3FH4R2`，4MB Flash + 2MB Quad PSRAM）维护一套**纯单向蓝牙转 USB HID 键盘桥接固件**，将 Android 手机文字（中/英/数/标点/空格/换行混合）稳定录入简体中文 Windows（如医院内网 HIS 电子病历）或 macOS 电脑。
- **配套手机端**：同一份固件直接兼容上游 `mechanismlab/carekey-suite` 的双版本 Android App（均走 BLE GATT `0x1234 / 0x1235 / 0x1236`，无需改 App 代码）：
  - **CareKey Lite**（`lite-input` 分支，`com.hidble.carekeyboard.lite`）：轻量纯打字、常用语、四按钮发送控制（逐字 ACK）。
  - **CareKey Clinical**（`medical-record-app-v4` 分支，`com.hidble.carekeyboard`）：住院患者管理、临床文书、可选大模型。
- **硬性红线**：
  1. **只做纯单向标准 USB HID 键盘输入**，绝不实现反向读取/导出受控内网电脑剪贴板或文件的通道；
  2. 公开仓库严禁写入任何个人真实邮箱、本机绝对路径、Token、密码或真实患者信息（本地 git 必须保持 GitHub noreply 邮箱）。

---

## 2. 已完成工作清单

- [x] **上游调研与基线搬迁**：对比 `carekey-suite` 各分支后，确认仅 `lite-input` 分支固件完整实现了 GBK 汉字映射表与自动 `NumLock`（`medical-record-app-v4` 分支自带固件为旧版、缺 GBK），已将 `lite-input` 固件源码完整搬迁到 `firmware/`。
- [x] **硬件逐项兼容核查**：确认与标准版 ESP32-S3-Zero（4MB Flash DIO + 2MB Quad PSRAM、USB `GPIO19/20`、UART0 `GPIO43/44`、BOOT `GPIO0`、WS2812 `GPIO21`）完全匹配，详见 [HARDWARE_COMPATIBILITY.md](HARDWARE_COMPATIBILITY.md)。
- [x] **P0 Bug 修复**（`firmware/main/bridge.c`）：
  1. 修复 `handle_command()` 裁剪行尾空格导致 `CareKey Lite` 逐字发送空格丢失的 Bug；
  2. 引入 `s_hid_mtx` 互斥锁与 `s_key_down_since` 超时判断，消除 `usb_keepalive_task` 误杀正在进行的 `Alt + 小键盘` 汉字输入竞态。
- [x] **P1 功能与稳定性优化**：
  1. 彻底化急停：物理 `BOOT(GPIO0)` 与手机 `STOP` 均置位 `s_stop_requested`、清空环形缓冲并清零半截命令行 `len = 0`；
  2. 拔插换电脑自动重置主机 `NumLock` / `CapsLock` 记忆状态；
  3. **`CapsLock` 自动大小写补偿**：检测到主机大写锁定开启时，输出英文字母自动反转 `Shift`，不篡改电脑大写灯；
  4. **蓝牙断线残片清理**：断开后读空缓冲自动丢弃末尾未闭合断包残片，且不误中断已完整提交的长文；
  5. **USB 英文描述符解耦**：蓝牙广播名保持 `ESP32蓝牙键盘终端-XXXX`（默认取芯片 BLE MAC 后 4 位，防多机重名），USB 侧改为纯英文 `Generic / USB HID Keyboard`；
  6. **点亮 `GPIO21` WS2812 RGB 状态灯**（`espressif/led_strip ~3.0.0`，默认微雪官方 `RGB` 序、低亮度 `18/255`）；
  7. **Windows + macOS 双系统中文支持**：`GBK (UMOD:2)` 供 Windows HIS 使用；`Hex (UMOD:1)` 默认映射为 macOS `Option + 主键盘 4 位十六进制`（配合 macOS 自带「Unicode 十六进制输入」使用，支持 BMP 与 UTF-16 代理对，且不按 `NumLock`）；
  8. 预留扩展指令 `ASCII_ALT:0|1`（防中文输入法劫持可见 ASCII）、`MAC_HEX:0|1` 与增强版 `DEBUG` 状态回显。
- [x] **GitHub Actions 云端自动编译**：`.github/workflows/build-firmware.yml` 使用官方 `espressif/idf:v5.2.2` 镜像，支持 `push` 自动构建与 `workflow_dispatch` 手动选参（`zero_4mb` / `zero_n8r8`、`rgb` / `grb`、`serial_number`、`ascii_alt_in_gbk`、`hex_mode_for_macos`），输出 `0x0` 单文件合并固件与 `SHA256SUMS.txt`。

---

## 3. 当前验证状态（严禁虚报）

- **已验证**：
  - GitHub Actions `espressif/idf:v5.2.2` 云端编译通过（Run `46677431366`），生成 `ESP32-S3-Zero-zero_4mb-bridge-merged.bin`（783 KB，4MB DIO 80MHz，`chip_id=9`，App 分区剩余 ~52%），SHA-256 校验全部 `OK`；
  - 本机 macOS 上已手动验证启用系统自带「Unicode 十六进制输入」后，`Option + 533b` 可正常输出汉字「医」。
- **尚未验证**：
  - **尚未在 ESP32-S3-Zero 真机上完成固件烧录与联调测试**；
  - 尚未在目标 Windows（尤其是 Win10/Win11 及医院 HIS 文本框）实机验证 GBK、十进制、Alt+X 模式及 `ASCII_ALT` 表现。

---

## 4. 下一步明确待办（供下一任 AI / 开发者直接按序推进）

### 第一阶段：真机首刷与基础验收（拿到 ESP32-S3-Zero 后立即执行）
1. **烧录固件**：按住 `BOOT` → 点按 `RESET` → 松开 `BOOT` 进入下载模式，用 Chrome 打开 `https://espressif.github.io/esptool-js/`（地址 `0x0`）或 `./scripts/flash_zero.sh` 刷入最新合并包 `ESP32-S3-Zero-zero_4mb-bridge-merged.bin`。
2. **灯色核验**：观察 `GPIO21` 灯色（待连蓝牙=琥珀黄慢闪、BLE 已连=蓝青常亮、打字=绿灯快闪、急停=红灯快闪）。若红绿反色，在 GitHub Actions 选 `rgb_order = grb` 重编即可。
3. **macOS 双系统验证**：切到 `U+ Unicode 十六进制输入`，手机 App 选「十六进制」，验证中英数 + 空格 + 换行输出与急停。
4. **Windows / HIS 核心验证**：
   - 在目标简体中文 Windows（分别测记事本、Word、浏览器及 HIS 文本框）测试 **`GBK` 模式**输入 `患者男，BP 120/80 mmHg，SpO2 98%，T 37.5℃。`；
   - 验证主机 `NumLock` 关着时能否自动开启、主机 `CapsLock` 开着时 `mmHg`/`SpO2` 大小写是否准确；
   - 验证在**中文拼音输入法开启状态**下，`BP`/`mmHg` 是否被输入法截胡；若被截胡，在 GitHub Actions 勾选 `ascii_alt_in_gbk=true` 重编实测；
   - 核对 Windows「十进制模式（`UMOD:0`）」在 Word / Win11 新版记事本中的表现（当前 `bridge.c` 发带前导 `0` 的 `Alt+021307`，如实测 RichEdit 需要不带前导 `0` 的 `Alt+21307`，可针对性调整）。

### 第二阶段：真机跑稳后的可选体验增强（按需挑选）
- [ ] **夜间护眼自动息灯**：空闲 1–2 分钟后自动调暗/熄灭 RGB 灯，打字或事件触发即亮；
- [ ] **物理 `BOOT` 键空闲双击**：正在打字时短按仍 0 延迟急停；空闲双击切换 `ASCII_ALT` 模式（彩灯闪色反馈）；
- [ ] **偏好设置 NVS 断电记忆**：断电保存 `ASCII_ALT` / 默认模式与速度；
- [ ] **BLE 配对绑定（防同事误连/蹭连）**：需真机实测双 App 配对弹窗与重连稳定性，并配套长按 `BOOT` 3 秒清绑定；
- [ ] **单文件 Web Bluetooth 备用发送/调试页**：方便临时用 iPhone / 浏览器应急发字或发 `DEBUG` 查板子内部状态。
