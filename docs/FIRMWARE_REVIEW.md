# 原版固件代码审计与优化建议清单

> 审计对象：`firmware/main/bridge.c`、`firmware/sdkconfig.defaults`（2026-12-29 同步：现已完整模块化为 `bridge.c` + `ble_gatt.c` + `usb_keyboard.c` + `raw_hid_clip.c` + `nvs_prefs.c` + `protocol_core.c` + `rgb_led.c` + `gbk_table.c` + `airkey_version.h`，并配套 `firmware/tests/test_protocol_core.c` 主机 C99 ASan/UBSan 强阻断门禁单测）
> 更新状态：**下文原始 P0/P1/P2 问题以及后续全部架构加固（双向剪贴板 V2 128 KiB PSRAM/MTU=517、`Hook-V3` 双键和弦与 `HOOKB:` 透传、`v4.15.0` Batch A+B 低 MTU `STATUS:CLIP2` 拆分 / 钩子急停强补 `F20` / 1–4 档禁滚键 / `airkey_secure_zero()` 敏感擦除 / `PING` 不阻止 2 分钟夜班息灯 / NVS 避让打字写盘、`v4.17.0` BLE 5.0 2M PHY + 251B DLE + 7.5–15ms 低延迟间隔 + 520B NimBLE MSYS_2/ACL 大缓冲池、`v4.18.0` `0xCA START` `'C','R'` 预置 CRC USB↔BLE 真流水线边收边发与零延时 Notify，以及 `v4.22.0`+ 方案 A1 `CONFIG_TINYUSB_HID_COUNT=4` 3 车道并行纯 HID 174 KB/s + 288B 无堆乱序流式重组 + `bcdDevice=0x0200`）均已落地并通过 GitHub Actions `espressif/idf:v5.2.2` 云端编译与 C99 ASan/UBSan 单测**（截至 `v4.26.0` Run `52517808663`，固件逻辑与 `v4.22.0`–`v4.25.0` 一致；`Airkey-B156` 已实机刷入 `v4.25.0` 3 车道固件并回读校验通过，`Airkey-C07E` 刷入 `v4.26.0` 即可激活 3 车道并行提速；完整进展详见 [DEVLOG.md](DEVLOG.md) 与 [STATUS.md](STATUS.md)）。

---

## P0 — 严重 Bug（强烈建议优先修复）

### 1. 空格字符被固件吃掉（直接影响 Lite App 逐字发送与句末空格）
- **问题位置**：`firmware/main/bridge.c` 第 609 行
  ```c
  while (n > 0 && (line[n - 1] == '\r' || line[n - 1] == ' ')) line[--n] = 0;
  ```
- **触发机制**：
  - `CareKey Lite`（`LiteKeyboardActivity.kt` 第 311–316 行）会按字符逐个调用 `sendTextAwait(" ")`，向固件发送 `TEXT: \n`。
  - 固件第 609 行在拆分 `cmd:arg` 之前把整行末尾空格清零，导致 `TEXT: ` 变成 `TEXT:`（空载荷），直接跳过按键并返回 `OK`。
  - 结果：使用 Lite App 时，病历中**所有空格都会凭空消失**（如 `BP 120/80 mmHg` 变成 `BP120/80mmHg`）；Clinical App 按块发送时，块尾空格也会丢失。
- **修复思路**：第 609 行只去除 `\r`，**绝不能裁剪 `TEXT:` 载荷中的空格**（若需去除非 `TEXT` 命令参数尾随空格，仅在 `KEY/MOD/SPEED/UMOD` 等命令分支内处理）。

### 2. USB 看门狗与打字任务的并发竞态（会中途强行松开 `Alt` 导致汉字乱码）
- **问题位置**：`firmware/main/bridge.c` 第 269–290 行（`usb_keepalive_task`）与第 518–563 行（`type_alt_numpad_decimal` / `type_alt_hex`）
- **触发机制**：
  - 输入一个 GBK 汉字（按住 `Alt` + 敲 5 位小键盘数字 + 释放 `Alt`）全程需要约 150–300ms，期间 `s_key_down` 持续为 `true`。
  - `usb_keepalive_task` 每 5 秒唤醒一次，**没有任何超时计时判断也没有互斥锁**，一旦唤醒瞬间恰好撞上 `s_key_down == true`，就会误判为“卡键”，立刻直接向 TinyUSB 发送 `hid_send_report(0, NULL)` 强制松开 `Alt` 键！
  - 结果：正在输入的汉字瞬间被打断，变成一串散落的数字或乱码；同时 `safety_task`、`data_task`、`usb_keepalive_task` 三个任务并发调用 `tud_hid_keyboard_report()` 缺乏互斥保护。
- **修复思路**：
  1. 为所有 USB HID 报告发送引入统一的 `SemaphoreHandle_t s_hid_mtx` 互斥锁；
  2. 记录最近一次按键状态变更时间戳 `s_key_down_since_ms`，看门狗仅在 **按键按下超过安全阈值（如 > 2000ms）且 `data_task` 非活跃打字状态** 时才触发防卡键释放。

---

## P1 — 医院 HIS 实战痛点与体验优化

### 3. 中文输入法开启状态下，英文字母与标点被输入法劫持
- **场景问题**：医院电脑默认常驻中文拼音输入法（搜狗/微软拼音）。在 GBK 模式下，`bridge.c` 对中文走 `Alt + 小键盘 GBK`，但对 `< 0x80` 的英文、数字、标点仍直接发送普通 ASCII 键码（第 568–572 行）。一旦目标电脑当前处于**中文输入状态**，输入 `BP 120/80 mmHg` 时，`B`、`P`、`m`、`m`、`H`、`g` 会被打进拼音候选框，`/`、`.`、`,` 会变成中文标点 `、`、`。`、`，`。
- **优化方案**：
  - 方案 A（推荐，可做成可选模式或开关）：在 GBK 模式下，对易受输入法干扰的 ASCII 字符（英文字母、标点）也可采用 Windows `Alt + 小键盘十进制 ASCII 码`（如 `Alt + 66` 输出 `B`，无视中英文输入法状态；注：需实机验证目标 HIS 编辑器是否接受两位/三位 Alt 码）；
  - 方案 B：或保留当前默认行为（速度快），在出现英文干扰时提醒切到英文状态，或通过扩展命令切换“强制 Alt 码 ASCII 模式”。

### 4. 利用 ESP32-S3-Zero 板载 `GPIO21` WS2812 RGB 状态灯
- **现状**：ESP32-S3-Zero 板载了一颗很亮的 WS2812 RGB 灯（`GPIO21`），当前固件完全没有驱动，插在电脑上无法用肉眼判断工作状态。
- **优化方案**：引入 ESP-IDF 官方 `led_strip` 组件（RMT 驱动），用低亮度呼吸/常亮灯光区分状态（防止夜间值班刺眼）：
  - **红灯慢闪**：已上电但 USB HID 未挂载 / 等待连接；
  - **黄/橙灯**：USB HID 已挂载，等待手机 BLE 连接；
  - **蓝/青灯常亮**：手机 BLE 已连接就绪；
  - **绿灯闪烁**：正在高速打字输出；
  - **红灯快闪**：触发急停或 HID 发送异常。

### 5. `STOP` 急停后的状态同步与残留行缓冲清理
- **问题位置**：`firmware/main/bridge.c` 第 694–701 行、第 708–720 行
- **细节隐患**：
  - `data_task` 收到 `s_stop_requested` 后清空了环形缓冲，但**局部变量 `len`（已读入 `line[]` 的半截命令）没有清零**！如果在拼装半条命令时触发急停，下一次发送的新命令会拼接在旧残片后面导致 `ERR:INVALID_CMD` 或乱输出。
  - `safety_task`（物理 `BOOT` 键急停）里只调用了 `clear_pending_input()`，**未置位 `s_stop_requested = true`**，若 `data_task` 正在 `handle_text()` 的长循环中，按下 `BOOT` 键无法立刻打断当前正在执行的这一条 `TEXT` 命令！
- **修复思路**：物理 `BOOT` 键同样置位 `s_stop_requested = true`，且 `data_task` 消费 `s_stop_requested` 时同步将 `len = 0`。

---

## P2 — 工程化、安全性与多设备运维优化

### 6. BLE 名称/序号可配置与基础防误连
- **现状**：目前广播名写死在编译宏 `ESP32蓝牙键盘终端-0001`，且无任何鉴权，同一办公室如果有两块板子或多人使用，容易连错或被他人误连。
- **优化方案**：
  - 至少支持在编译脚本中自定义序号后缀（或读取芯片 MAC 后 4 位自动生成唯一名称，如 `ESP32蓝牙键盘终端-7450`），避免多块板子同名；
  - 进阶可支持 NVS 持久化保存自定义名称，或启用 BLE 配对/绑定（Just Works / Passkey）与白名单重连。

### 7. 可选自定义 USB `VID/PID` 与产品描述符
- **现状**：`usb_hid_init()` 传入 `.device_descriptor = NULL`，使用 TinyUSB 默认乐鑫开发板 VID/PID（`0x303A:0x4004`），产品字符串含中文 `"ESP32蓝牙键盘终端-0001"`。
- **优化方案**：支持显式配置标准英文产品描述与可配置 VID/PID，提升在老旧 Windows 7 / 医院终端管控系统中的识别兼容性。

### 8. 补齐 macOS 构建与一键烧录脚本
- **现状**：原项目仅有 Windows PowerShell（`.ps1`）和 `.cmd` 脚本。
- **优化方案**：在 `scripts/` 下补充 `build_zero.sh` 和 `flash_zero.sh`，方便直接在当前 Mac 上完成编译、合并固件、校验 SHA-256 与烧录。
