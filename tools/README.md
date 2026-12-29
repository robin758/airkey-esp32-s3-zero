# PC 端单文件助手与纯键盘翻译钩子使用说明（Windows 10/11 & macOS）

本目录仅保留 **4 份单源极简版**纯明文、零第三方依赖的单文件脚本（已取消历史“完整版/离线精简版”双份维护，100% 保留全部业务功能、托盘/终端控制、状态诊断、**方案 A1 3 车道并行纯 HID 极速传图 + Win/Mac 双端 90ms 截屏自动入队 24 张 FIFO 自动排队 + 单遍轻高清压图**、`--version` 统一版本查询与离线极速落盘能力；自动化回归测试已独立迁至 `scripts/test_pc_scripts.py` 与 `scripts/test_pc_scripts.ps1`），按使用环境二选一即可：

| 脚本类型 | 适用固件 / 连接方式 | 能力与特点 | Windows 单文件 | macOS 单文件 |
| :--- | :--- | :--- | :--- | :--- |
| **双向剪贴板助手（官方默认首选）** | `bidirectional_hid` 固件（`0x303A:0x4012`） | **V2 最高 384 KiB（约 13 万汉字）文本 + 高清单遍轻压极速传图（刷入 `v4.22.0`+ 固件自动开启 3 车道并行纯 HID 理论 174 KB/s，彻底跑满 BLE 5.0 2M PHY；老 `v4.18.0` 固件无缝自动降级单车道）双向互通**：手机→电脑瞬发粘贴（**彻底绕过编码** + 切窗防误贴保护）+ 电脑→手机 **Win `Win+Shift+S` / Mac `Cmd+Ctrl+Shift+4` 90ms 截屏自动入队（24 张 FIFO 自动排队零漏图）** 或手动快捷键共用队列回传文字/图片；自带在线心跳，关闭后 Windows 自动保底回 GBK 不乱码 | `tools/windows/Airkey_Clipboard_Win.bat` | `tools/macos/Airkey_Clipboard_Mac.command` |
| **纯键盘翻译钩子 V3（兜底备用）** | **`keyboard_only` 纯键盘固件**、双向固件、手机蓝牙直连 HID 全部兼容 | 仅作双向剪贴板助手不可用时的纯键盘兜底方案：监听 `F19 + 2-Key 16×16 零序双键和弦 + Raw Deflate + CRC16 + F20` 无修饰键帧并注入 Unicode（千字约 0.7 秒；电脑未开脚本会输出乱码） | `tools/windows/Airkey_Hook_Win.bat` | `tools/macos/Airkey_Hook_Mac.command` |

> **Windows 运行环境与三层兜底**：两份 Windows `.bat` 脚本及离线落盘均依赖 **Windows 10/11 原生内置的 PowerShell 5.1 + .NET Framework 4.5+ / `csc.exe`**（均免管理员权限）。若遇到**未升级的 Win7 裸机 / XP、医院杀毒拦截 PowerShell/动态编译，或 USB 外设管控屏蔽自定义 HID**：优先换用不依赖自定义 HID 的 `Airkey_Hook_Win.bat`；若完全无法运行脚本，直接不跑任何脚本，使用双向/单向固件默认自动降级的 **`Windows · GBK（十进制）`** 纯硬件键盘直打即可（老机在手机端调至 5–7 档）。

---

## 一、纯键盘翻译钩子（Win UTF-8 / macOS 免切输入法 / 纯键盘固件）

### 1. Windows 10 / 11：`tools/windows/Airkey_Hook_Win.bat`
- **零管理员权限、零第三方依赖**：纯明文 `.bat` 内嵌 PowerShell 5.1 + C# 5.0（`WH_KEYBOARD_LL` 低级键盘钩子 + 独立 STA 后台线程）。
- **使用步骤**：
  1. 双击 **`Airkey_Hook_Win.bat`**（V3 双键和弦+解压版，需配套 `v4.13.0`+ App 与固件；Windows 托盘采用零字节系统图标以换取最快离线传输），静默驻留右下角托盘并显示当前版本与 `Hook-V3` 协议代号；
  2. 手机 Airkey App 将中文输入模式切为 **「兜底 · 钩子翻译（需手动开钩子脚本）」**（默认 10 档即可千字约 0.7 秒极速上屏；极老 HIS 若遇丢帧可降至 6–7 档；重连 Windows 后 App 会自动保底切回 `Windows · GBK` 并在无助手且停留在钩子模式时发前弹窗拦防乱码）；
  3. 无论 Windows 是否开启 Beta UTF-8、无论当前是中文还是英文输入法，均可直接在记事本 / 浏览器 / Word / HIS 零误触上屏。
- **右键托盘功能（二选一上屏策略 + 实时丢帧诊断）**：
  - **顶部状态行 & 鼠标悬停提示**：实时展示当前模式与 `OK / 丢弃` 帧数；若高速档触发 CRC 丢帧会弹出提醒建议降至 6–7 档；
  - **粘贴加速 (`Ctrl+V`) 开关（互斥切换）**：
    - **关（默认 · 平滑逐字）**：每批 8 字停 12ms 平滑 `SendInput`，不占剪贴板，适合连 `Ctrl+V` 都禁用的输入框；
    - **开（粘贴加速）**：自动合并积压多帧并暂存原剪贴板纯文本（同时写入 `Win+V`/云剪贴板排除标记）→ `Ctrl+V` 一次性上屏 → 空闲且序号未变时自动还原原剪贴板，彻底消除老旧 HIS 1000 字长文逐字重绘卡死（若当前剪贴板含图片/文件等非文本内容或被外部程序占用，自动保护不覆盖并无感降级平滑逐字）；
  - **暂停拦截 / 重新挂载键盘钩子 / 退出**：支持随时暂停或锁屏唤醒后一键重挂。
- **防卡键安全阀**：随时按 `Esc` 或超过 1.5 秒无后续帧按键，钩子立即自动释放键盘并透传，绝不锁死键盘；CRC-16 校验未通过的残帧自动丢弃并计入丢帧数。
- **命令行参数与离线自检**：`Airkey_Hook_Win.bat --version`（查看版本与协议代号）；完整自动化编译与 V3 和弦/防炸弹测试见 `scripts/test_pc_scripts.ps1`。

### 2. macOS：`tools/macos/Airkey_Hook_Mac.command`
- **零第三方依赖**：纯系统 `python3` + `ctypes` 调用原生 `CoreGraphics CGEventTap` + `CGEventKeyboardSetUnicodeString`（V3 双键和弦 + `zlib` 64 KiB 防炸弹解压，按官方 20 `UniChar` 上限 / 2ms 切分且不拆分 Emoji 代理对，每 2 秒巡检合盖睡眠/唤醒后自动重建事件钩子）。
- **使用步骤**：
  1. 在 Finder 直接双击 **`Airkey_Hook_Mac.command`**（或在终端运行）；
  2. **首次使用**按提示在 **「系统设置 → 隐私与安全性 → 辅助功能」** 勾选当前终端 App（勾选后窗口会自动检测到权限并立即启动监听）；
  3. 手机 Airkey App 切为 **「兜底 · 钩子翻译（需手动开钩子脚本）」**，**无需切换 macOS「Unicode 十六进制输入法」**，保持日常简体拼音即可直接输出中英文、标点、换行与 Emoji；按 `Ctrl+C` 安全退出（日常有双向固件的 Mac 仍建议优先使用免辅助功能权限的「双向剪贴板助手」）。
- **命令行参数与离线自检**：`./tools/macos/Airkey_Hook_Mac.command --version`（查看版本与协议代号）；完整自动化 V3 和弦/防炸弹与原生 ctypes 测试见 `python3 scripts/test_pc_scripts.py --macos-native`。

---

## 二、双向剪贴板助手（`bidirectional_hid` 固件首选）

> 前提：ESP32-S3-Zero 已刷入 `bidirectional_hid` 固件（刷入 **`v4.22.0`+** 双向固件可开启 **3 车道并行纯 HID 174 KB/s + USB↔BLE 真流水线边收边发 + 零延时 BLE 5.0 2M PHY Notify** 极速传图，亦 100% 向下兼容已刷 `v4.15.0`–`v4.21.0` 开发板），手机已安装 Airkey App 并连上蓝牙。仅走纯 USB Vendor Raw HID（`0x303A:0x4012`, `UsagePage 0xFF00/0xFF01/0xFF02`），无 U 盘/串口/网络。三端均升级至 V2 后自动启用 Raw Deflate 透明压缩与 BLE MTU=517，单条文本上限由 32 KiB 扩至 **384 KiB（约 13.1 万汉字 / 15–20 万混排）**；内置 **单遍轻高清压图（小图原尺寸 `q72`、大图首档 `1600/q70` 优先压进单卷 ≤118 KB，超密大图自动走 2–6 卷高清最高 ~720 KiB，手机端不限张数按日期图库网格收纳并支持多选 AI 识图与批量相册/ZIP 导出）**，同时 100% 向下兼容 V1 旧端；若传输途中电脑前台窗口发生切换，将自动触发**防误贴保护**（仅写入剪贴板并提示手动 `Ctrl+V` / `Cmd+V`）。

### 1. Windows 10 / 11：`tools/windows/Airkey_Clipboard_Win.bat`
1. 直接双击 **`Airkey_Clipboard_Win.bat`**（无黑框，静默停靠在右下角系统托盘；`v4.16.1`+ 双击新版会自动关闭接管已运行的同代托盘实例，若仍运行更老版本会明确弹窗提醒先右键 `Exit` 退出旧图标）；
2. **截完区域自动发图 + 连续截图自动排队（默认开启）**：在电脑上按 **`Win + Shift + S`** 框选截图松手后，脚本通过系统 `AddClipboardFormatListener` 零轮询感知并在 **90ms** 防抖后毫秒级将截图拷贝进内存 FIFO 队列（上限 **24 张**，支持同一患者连续快截零漏图，手工 `Ctrl+Alt+C` 同步无阻塞入队），后台单线程借助常驻 TX 句柄缓存、**3 车道 × 4 槽异步重叠 `WriteFile` 流水线**与单遍轻高清压图按序**自动秒传到手机收件箱**，无需再按 `Ctrl+Alt+C` 或等待上一张传完（托盘实时显示队列余量 `(Q:N)` 并仅在队空时弹窗，检测可看到 `L:3`，成功气泡带 `[3L]` 标识）；内置四道防误发护栏（自动排除纯文字、资源管理器文件与 Word/浏览器带 `HTML/RTF` 格式的复制、15 秒同图像素指纹去重、未连手机静默跳过并清队，并可在托盘右键随时切换 **`Auto Img ON / OFF`**）；
3. 手机向电脑发送文字时，自动通过 Raw HID 解压校验写入剪贴板（附带 `Win+V` 与云剪贴板隐私排除标记）并硬件触发 `Ctrl+V` 整段秒出（无视系统编码；若检测到前台窗口已切换则跳过按键并弹托盘气泡提醒手动粘贴）；
4. 手动发送文字或 Word/浏览器/文件图片：选中文字或复制图片后按 **`Ctrl + Alt + C`**（或右键托盘点 `Send Clipboard`）→ 自动识别文字或图片：文字智能压缩直发；截图与单张图片文件（PNG/JPG/BMP/GIF/TIF）走 Windows 原生 **Win32 `PNG`/`CF_DIB (BI_BITFIELDS)`/`CF_BITMAP` + WinForms 四层读取** 与 `System.Drawing` 智能快传分卷回传手机（即便前台是管理员窗口导致 UIPI 拦截 `Ctrl+C`，只要剪贴板已有截图或文字仍直接发走）；
5. 右键托盘图标可直接查看实时 **`Status:` 最近一次发送结果/错误诊断**（鼠标悬停亦可查看，不受系统勿扰模式屏蔽气泡影响），并可点击「开启/关闭 `Auto Img`」「发送当前剪贴板」「检测 ESP32 与手机状态（含 `L:3` 车道数）」「开启/暂停手机瞬发粘贴」或「退出」。

命令行可选参数：
- `Airkey_Clipboard_Win.bat --version`：输出当前统一版本号与协议代号（如 `Airkey_Clipboard_Win v4.29.0 Clip-V2`）；
- 完整离线编译、V1+V2 Deflate、`Win+Shift+S` PNG/32位 `BI_BITFIELDS` DIB 读取、`IsPureSnip` 防误发过滤、自适应 JPEG/AKIMG 分卷与防 Zip Bomb 回归测试运行 `powershell -NoP -Ep Bypass -File scripts/test_pc_scripts.ps1`。

### 2. macOS：`tools/macos/Airkey_Clipboard_Mac.command`
> Vendor Raw HID (`UsagePage 0xFF00/0xFF01/0xFF02`)、Carbon `RegisterEventHotKey`、原生 `AppKit NSPasteboard`（含 `changeCount` 自动截屏监听与 `NSAutoreleasePool` 零泄漏释放）、`/usr/bin/sips` 与 `NSWorkspace` 前台应用检测在 macOS 下均**无需** U 盘权限，也**无需**「输入监控 / 辅助功能」权限，**无需再配置「快捷指令」**！

#### 开箱即用（双击即双向 + 截屏自动入队 24 张 FIFO 排队）
1. 在 Finder 直接双击 **`Airkey_Clipboard_Mac.command`**，终端打印 `[ONLINE]` 且默认开启 **`Auto Img ON`** 即就绪（窗口保持打开或最小化均可）；
2. **截完区域自动发图 + 连续截图自动排队（默认开启，对齐 Windows 体验）**：在 Mac 上按 **`Cmd + Ctrl + Shift + 4`**（或 `Cmd + Ctrl + Shift + 3` / 第三方纯截屏工具）截屏到剪贴板后，主线程通过零权限 `NSPasteboard.changeCount()` 感知并在 **90ms** 防抖后毫秒级将截图拷贝进内存 **FIFO 队列（上限 24 张）**，独立后台 `hid_loop` 线程独占 `Hid`/`CFRunLoop` 顺序通过 `/usr/bin/sips` 单遍轻高清压图与 3 车道 Raw HID 稳传至手机收件箱（连截不丢图、队列余量显示 `(Q:N)`、自动连截仅在整队发完时弹一次右上角通知防刷屏）；内置四道防误发护栏（自动排除纯文字、Finder 文件与 Word/浏览器 `HTML/RTF/URL` 复制、全图 CRC32 15 秒去重、断连/`NoPhone`/`OldApp` 静默清队并重置指纹），在终端输入 **`a`** 回车可随时切换 **`Auto Img ON / OFF`**；
3. **手机 → Mac**：手机点击发送，自动解压校验写入剪贴板并硬件触发 `Cmd+V` 整段秒贴（若检测到传输途中切换了前台应用，自动转为仅写剪贴板并弹通知提醒手动 `Cmd+V`）；
4. **Mac → 手机手动发送（内置原生全局快捷键 `Control + Option + C`，与自动截屏共用 24 张 FIFO 队列不卡顿）**：
   - **免权限默认模式**：在任意软件先 `Cmd + C` 复制文字/网页图片，或在 Finder 选中单张图片文件按 `Cmd+C`，再按 **`Control + Option + C`** 即可毫秒级入队并顺序发送至手机收件箱；
   - **可选 1 步直传**：若希望选中文字免按 `Cmd + C` 直接按 `Control + Option + C` 自动复制并发送，在「系统设置 → 隐私与安全性 → 辅助功能」勾选一次当前终端 App 后重开脚本即可；
   - 终端窗口内支持输入 **`a`** 回车开关自动发图、`s` 回车手动入队发送剪贴板（文字或图片）、`p` 回车检测 ESP32/手机与 V2/3 车道状态、`q` 回车退出（亦支持 `--version` 与「快捷指令」管道调用；完整回归自检运行 `python3 scripts/test_pc_scripts.py --macos-native`）。

---

## 三、跨平台 WebHID 调试页（备用）

目录：`tools/web/`
- 运行 `./tools/web/serve.sh` 后，在 Chrome/Edge 打开 `http://localhost:8765/clipboard-debug.html` 可进行网页端测试。

---

## 四、无网 / 无 U 盘电脑离线部署（双端免手敲命令，自动存进「下载」文件夹）

如果目标 Windows 或 macOS 电脑未联网且禁 U 盘，可直接用手机 **Airkey App**（设置 → **「离线部署电脑脚本」**）通过 ESP32-S3-Zero 模拟键盘一键部署（两份「纯键盘翻译钩子 V3」脚本同样支持通过**手机直连电脑蓝牙 HID** 免硬件离线部署）。全套 4 份纯 ASCII 自校验脚本已升级至 **Deploy-V3：零 Shift 44 进制编码（Base44 `0-9 a-z - = [ ] ; , . /`，200 列定宽切片，100% 免疫 CapsLock）+ macOS `lzma` Level 9 / Windows `Deflate` Level 9 极限压缩**，部署期间 App 自动切换适配节拍并在结束后恢复原编码与 10 档日常速度：**macOS 自动 9 档约 10–14 秒、Windows 空白 `cmd` 零回显自动 7 档稳健落盘约 1.5–2 分钟（点击开始先弹确认提示，若失败请手动调至 5 档重试，支持随时急停自动退场）**，0 手敲自动校验 SHA-256 落盘至系统「下载」文件夹并弹窗定位：

### 1. Windows 10 / 11 详细部署步骤（空白 `cmd` 零手敲零回显，自动 7 档约 1.5–2 分钟）
1. **切英文输入法**：确认 ESP32-S3-Zero 已插稳电脑 USB 口，把 Windows 输入法切到 **纯英文状态**（任务栏右下角显示「英」或「ENG」）；
2. **开空白黑框**：按键盘 **`Win + R`** 打开「运行」，输入 **`cmd`** 后按回车，弹出一个空白黑色命令提示符窗口（**什么命令都不用自己打，不用敲 `copy con` 也不用按 `Ctrl+Z`**）；
3. **手机触发并确认提示**：在手机 Airkey App 进入 设置 →「电脑适配向导与脚本部署」，默认主推 `Windows 双向剪贴板助手`（需双向固件；若不可用可展开底部兜底方案选 `Windows 纯键盘翻译钩子`），点固定在底部的 **「3秒后开始输出」** 并在页内展开的 7 档提示卡点击「知道了，3秒后开始」；趁 3 秒倒计时用鼠标**单击一下黑框内部**激活光标（注意不要按住拖拽选中文字），随后放开鼠标键盘；
4. **等待零回显同步落盘**：手机自动以 **7 档无滚键**稳发 19 行短接收命令并停顿约 **4.2 秒**等待电脑拉起 PowerShell（黑框出现 `[RX]` 即就绪），随后继续以 **7 档无滚键逐行单批**零回显发送 Base44 载荷（黑框每收完一行打一个 `.`，与手机进度 1:1 同步，老机同样稳健；若极老机器仍报 `[FAIL]`，请手动将打字速度调至 **5 档**后重试；中途点击手机「红色急停」会自动补发 `Esc` 排空残键并干净退回 `cmd`）；发完 `eof99` 校验 SHA-256 通过后直接生成 `%USERPROFILE%\Downloads\Airkey_Clipboard_Win.bat`（或 `Airkey_Hook_Win.bat`，不留临时文件），并自动弹出文件资源管理器高亮选中它；
5. **双击启动**：直接在弹出的资源管理器里**双击**该 `.bat` 文件即可静默驻留右下角托盘使用（传输完成后 App 自动恢复日常 10 档 GBK 速度）。

### 2. macOS 详细部署步骤（空白「终端」零手敲，自动 9 档约 10–14 秒）
1. **切英文输入法**：确认 ESP32-S3-Zero 已插稳 Mac USB 口，将输入法切换为 **英文 ABC**（屏幕右上角菜单栏显示「ABC」或「U.S.」）；
2. **开空白终端**：按 **`Cmd + 空格`** 打开聚焦搜索，输入 **`终端`**（或 `Terminal`）按回车，打开一个空白终端窗口（**什么命令都不用自己打**）；
3. **手机触发并聚焦**：在手机 Airkey App 进入 设置 →「离线部署电脑脚本」，选择 `macOS 双向剪贴板助手` 或 `macOS 纯键盘翻译钩子`，点 **「3秒后开始输出」**；趁 3 秒倒计时用鼠标**单击一下空白终端窗口**让光标落进去，随后放开鼠标键盘；
4. **等待自动校验落盘**：手机先以 8 档稳发 2 行内联 `python3`（自动探测 Homebrew / 系统 Python）Base44+LZMA 接收器，随后自动切 **9 档零 Shift 1ms 滚键**高速灌入 Base44 载荷至 `eof99`（大小写不敏感，免疫 CapsLock），传输结束瞬间才触盘解压、校验 SHA-256、写入 `~/Downloads/Airkey_Clipboard_Mac.command`（或 `Airkey_Hook_Mac.command`）、赋予 `+x` 权限并弹出访达高亮定位（若 Mac 首次弹窗询问「终端想访问下载文件夹」，点 **「好」** 即可，不会丢失任何字符）；
5. **双击启动**：直接在弹出的访达中**双击**该 `.command` 文件即可运行（终端本地生成无隔离标记，不会触发「无法验证开发者」拦截）。

> 附：如需手工复制独立脚本文件，可在手机部署抽屉点左下角 **「复制源码」** 获取 4 份 Deploy-V3 零 Shift Base44 自解压脚本（`Deploy_Airkey_Hook_Mac.command` 6.8 KB / 43 行、`Deploy_Airkey_Hook_Win.bat` 10.0 KB / 68 行、`Deploy_Airkey_Mac.command` 15.8 KB / 88 行、`Deploy_Airkey_Win.bat` 20.0 KB / 118 行，共 317 行）。
