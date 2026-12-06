package com.hidble.phonekeyboard

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hidble.phonekeyboard.ui.expressive.DebugReportState
import com.hidble.phonekeyboard.ui.expressive.OfflineScriptOption
import com.hidble.phonekeyboard.ui.expressive.OutputProgressState
import com.hidble.phonekeyboard.ui.expressive.StatusBannerState
import com.hidble.phonekeyboard.ui.expressive.StatusTone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * 统一封装文字/分块发送到电脑、离线释放脚本、暂停/急停与硬件 DEBUG 诊断的状态与协程生命周期。
 */
class OutputSessionController(
    private val scope: CoroutineScope
) {
    companion object {
        const val ASSET_WIN_BOOTSTRAP = "pc_scripts/Deploy_Airkey_Win.bat"
        const val ASSET_MAC_BOOTSTRAP = "pc_scripts/Deploy_Airkey_Mac.command"
        const val ASSET_WIN_HOOK_BOOTSTRAP = "pc_scripts/Deploy_Airkey_Hook_Win.bat"
        const val ASSET_MAC_HOOK_BOOTSTRAP = "pc_scripts/Deploy_Airkey_Hook_Mac.command"

        private const val MAX_INSTANT_PASTE_BYTES = 32 * 1024
        private const val BOARD_BATCH_FAST_CODEPOINTS = 48
        private const val BOARD_BATCH_FAST_UTF8_BYTES = 180
        private const val BOARD_BATCH_MID_CODEPOINTS = 24
        private const val BOARD_BATCH_MID_UTF8_BYTES = 96
        private const val BOARD_BATCH_SAFE_CODEPOINTS = 12
        private const val BOARD_BATCH_SAFE_UTF8_BYTES = 48
    }

    var outputProgress by mutableStateOf(OutputProgressState())
        private set

    var customStatusBanner by mutableStateOf<StatusBannerState?>(null)

    var debugReportState by mutableStateOf<DebugReportState?>(null)

    val isOutputActive: Boolean
        get() = outputControl != null

    private var outputControl: TextOutputControl? = null
    private var sendJob: Job? = null
    private var diagnosticsJob: Job? = null
    private var diagnosticsRunning = false
    private var outputGeneration = 0
    private var activeOutputIsBoard = false

    fun buildOfflineScriptOptions(context: Context): List<OfflineScriptOption> {
        val winSub = describeAssetStats(context, ASSET_WIN_BOOTSTRAP, "约 7.5 KB · 89 行")
        val macSub = describeAssetStats(context, ASSET_MAC_BOOTSTRAP, "约 5.3 KB · 63 行")
        val winHookSub = describeAssetStats(context, ASSET_WIN_HOOK_BOOTSTRAP, "约 4.9 KB · 62 行")
        val macHookSub = describeAssetStats(context, ASSET_MAC_HOOK_BOOTSTRAP, "约 4.9 KB · 60 行")
        return listOf(
            OfflineScriptOption(
                id = "win",
                title = "Windows 双向剪贴板助手（极简离线版）",
                subtitle = "$winSub · 瞬发粘贴（免编码）+ Ctrl+Alt+C 回传",
                assetPath = ASSET_WIN_BOOTSTRAP,
                targetFileName = "Deploy_Airkey_Win.bat",
                steps = listOf(
                    "将 Windows 电脑切换为【英文输入法】；",
                    "打开空白记事本并取消勾选「格式 → 自动换行」（老旧电脑更推荐在 cmd 输入 copy con Desktop\\Deploy_Airkey_Win.bat 回车接收，零卡顿，打完按 Ctrl+Z 回车保存）；",
                    "点下方「3秒后开始输出」，打完保存并将 .txt 改名为 Deploy_Airkey_Win.bat；",
                    "双击运行，自动校验 SHA-256 还原 Airkey_Clipboard_Win.bat 并常驻托盘！"
                )
            ),
            OfflineScriptOption(
                id = "mac",
                title = "macOS 双向剪贴板助手（极简离线版）",
                subtitle = "$macSub · 免手敲命令，自动存到「下载」",
                assetPath = ASSET_MAC_BOOTSTRAP,
                targetFileName = "Deploy_Airkey_Mac.command",
                autoTerminalRestoredFileName = "Airkey_Clipboard_Mac.command",
                steps = listOf(
                    "将 Mac 切换为【英文输入法（ABC）】；",
                    "按 Cmd+空格 搜「终端」打开一个空白终端窗口（不用自己敲任何命令）；",
                    "点下方「3秒后开始输出」，点击一下空白终端窗口坐等自动完成；",
                    "手机会自动写入 ~/Downloads、校验还原 Airkey_Clipboard_Mac.command、清理临时文件并弹出访达定位，双击即可启动！"
                )
            ),
            OfflineScriptOption(
                id = "win_hook",
                title = "Windows 纯键盘翻译钩子（极简离线版）",
                subtitle = "$winHookSub · 免管理员，F19/F20 零误触，抗 UTF-8",
                assetPath = ASSET_WIN_HOOK_BOOTSTRAP,
                targetFileName = "Deploy_Airkey_Hook_Win.bat",
                steps = listOf(
                    "将 Windows 电脑切换为【英文输入法】；",
                    "打开空白记事本并取消勾选「格式 → 自动换行」（老旧电脑也可在 cmd 输入 copy con Desktop\\Deploy_Airkey_Hook_Win.bat 回车接收，打完按 Ctrl+Z 回车保存）；",
                    "点下方「3秒后开始输出」，打完保存并将 .txt 改名为 Deploy_Airkey_Hook_Win.bat；",
                    "双击运行还原 Airkey_Hook_Win.bat 并常驻托盘，手机选「通用 · 钩子翻译」即可无视 GBK/UTF-8 与输入法零误触打字！"
                )
            ),
            OfflineScriptOption(
                id = "mac_hook",
                title = "macOS 纯键盘翻译钩子（极简离线版）",
                subtitle = "$macHookSub · 免手敲命令，自动存到「下载」",
                assetPath = ASSET_MAC_HOOK_BOOTSTRAP,
                targetFileName = "Deploy_Airkey_Hook_Mac.command",
                autoTerminalRestoredFileName = "Airkey_Hook_Mac.command",
                steps = listOf(
                    "将 Mac 切换为【英文输入法（ABC）】；",
                    "按 Cmd+空格 搜「终端」打开一个空白终端窗口（不用自己敲任何命令）；",
                    "点下方「3秒后开始输出」，点击一下空白终端窗口坐等自动完成；",
                    "自动校验还原 ~/Downloads/Airkey_Hook_Mac.command 并弹出访达定位；双击启动后在「隐私与安全性 → 辅助功能」勾选终端，手机选「通用 · 钩子翻译」即可！"
                )
            )
        )
    }

    fun readAssetAscii(context: Context, assetPath: String): String? = runCatching {
        context.assets.open(assetPath).bufferedReader(Charsets.US_ASCII).use { it.readText() }
    }.getOrNull()

    fun checkBoardUsbReadyForTyping(
        terminal: TerminalDefinition,
        onToast: (String, Boolean) -> Unit
    ): Boolean {
        if (terminal.isBoard && BoardLink.isConnected() && BoardLink.isBoardUsbMounted() == false) {
            val msg = "开发板 USB 尚未连接电脑，请检查数据线后再发送"
            LogStore.append(LogChannel.BOARD_PC, LogLevel.WARN, "发送已前置拦截：$msg")
            customStatusBanner = StatusBannerState(msg, StatusTone.WARN)
            onToast(msg, true)
            return false
        }
        return true
    }

    fun startOutputWithText(
        context: Context,
        rawText: String,
        taskTitle: String = "正在输入到电脑",
        unicodeMode: Int,
        speedLevel: Int,
        asciiAltEnabled: Boolean,
        keyRollingEnabled: Boolean = false,
        instantPasteEnabled: Boolean = true,
        singleLineSafeEnabled: Boolean = false,
        fallbackDeviceName: String?,
        onNotConnected: () -> Unit,
        onToast: (String, Boolean) -> Unit
    ) {
        if (outputControl != null) {
            onToast("当前已有输出任务在进行，请先暂停或急停", false)
            return
        }
        val normalized = rawText.replace("\r\n", "\n").replace('\r', '\n')
        val text = if (singleLineSafeEnabled) {
            normalized.replace(Regex("[\\n\\t]+"), " ").trim()
        } else {
            normalized
        }
        if (text.isBlank()) {
            onToast("请先输入要发送的文字", false)
            return
        }
        val app = context.applicationContext
        val terminal = OutputRouter.selected(app)
        if (!OutputRouter.isConnected(app, terminal)) {
            customStatusBanner = StatusBannerState("尚未连接设备，请先连接", StatusTone.WARN)
            onToast("请先连接 ESP32-S3-Zero 或电脑", false)
            onNotConnected()
            return
        }
        if (!checkBoardUsbReadyForTyping(terminal, onToast)) return

        val generation = ++outputGeneration
        val control = TextOutputControl()
        outputControl = control
        activeOutputIsBoard = terminal.isBoard
        val targetDevice = when {
            KeyboardRuntime.snapshot().connected -> KeyboardRuntime.snapshot().deviceName
            BoardLink.isConnected() -> BoardLink.connectedName()
            else -> fallbackDeviceName
        } ?: terminal.displayName
        val total = text.codePointCount(0, text.length)
        val canTryInstantPaste = terminal.isBoard &&
            instantPasteEnabled &&
            BoardLink.isPcPasteReady() &&
            text.toByteArray(Charsets.UTF_8).size in 1..MAX_INSTANT_PASTE_BYTES
        LogStore.append(
            LogChannel.BOARD_PC,
            LogLevel.INFO,
            "开始向电脑输入：共 $total 字（模式=$unicodeMode，速度=${speedLevel}档${if (keyRollingEnabled && terminal.isBoard) "，滚键" else ""}${if (singleLineSafeEnabled) "，单行防回车" else ""}，通道=${
                when {
                    !terminal.isBoard -> "直连HID"
                    canTryInstantPaste -> "ESP32·瞬发粘贴优先"
                    else -> "ESP32·极速打字"
                }
            }）"
        )
        outputProgress = OutputProgressState(
            active = true,
            paused = false,
            countdownSec = 0,
            sent = 0,
            total = total,
            taskTitle = taskTitle,
            unitLabel = "字",
            deviceLabel = targetDevice
        )
        customStatusBanner = StatusBannerState("目标设备：$targetDevice", StatusTone.ACCENT)

        control.onProgress = { sent, all ->
            scope.launch {
                if (generation == outputGeneration && outputControl === control) {
                    outputProgress = outputProgress.copy(sent = sent, total = all)
                }
            }
        }

        if (terminal.id == TerminalRegistry.PHONE_HID) {
            KeyboardRuntime.typeTextControlled(
                text = text,
                speed = speedLevel,
                control = control,
                unicodeMode = unicodeMode
            ) { success, message ->
                scope.launch { finishOutput(generation, success, message) }
            }
        } else {
            sendJob = scope.launch {
                try {
                    if (canTryInstantPaste) {
                        val t0 = SystemClock.elapsedRealtime()
                        outputProgress = outputProgress.copy(taskTitle = "瞬发粘贴 · $taskTitle")
                        val pasteResult = try {
                            BoardLink.sendInstantPasteAwait(text, autoPaste = true, timeoutMs = 4500L)
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (e: Exception) {
                            "ERR:${e.message ?: "PASTE_FAIL"}"
                        }
                        if (pasteResult == "OK:PASTED") {
                            val elapsedMs = (SystemClock.elapsedRealtime() - t0).coerceAtLeast(1L)
                            control.onProgress?.invoke(total, total)
                            finishOutput(generation, true, "瞬发完成：$total 字（${elapsedMs}ms）")
                            return@launch
                        }
                        if (control.cancelled) throw CancellationException("Output stopped")
                        if (!BoardLink.isConnected()) error("开发板连接已断开")
                        LogStore.append(
                            LogChannel.BOARD_PC,
                            LogLevel.WARN,
                            "瞬发粘贴未成功（$pasteResult），自动降级为极速硬件打字"
                        )
                        outputProgress = outputProgress.copy(taskTitle = taskTitle)
                    }

                    sendToBoardControlled(
                        context = app,
                        text = text,
                        control = control,
                        unicodeMode = unicodeMode,
                        speedLevel = speedLevel,
                        asciiAltEnabled = asciiAltEnabled,
                        keyRollingEnabled = keyRollingEnabled
                    )
                    finishOutput(generation, true, "发送完成：$total / $total 字")
                } catch (_: CancellationException) {
                    if (generation == outputGeneration && !control.cancelled) {
                        finishOutput(generation, false, "发送已中断")
                    }
                } catch (error: Exception) {
                    finishOutput(generation, false, error.message ?: "发送失败")
                }
            }
        }
    }

    fun launchOfflineScriptDeploy(
        context: Context,
        option: OfflineScriptOption,
        unicodeMode: Int,
        speedLevel: Int,
        asciiAltEnabled: Boolean,
        onNotConnected: () -> Unit,
        onBeforeStart: () -> Unit,
        onToast: (String, Boolean) -> Unit
    ) {
        if (outputControl != null) {
            onToast("当前已有输出任务在进行，请先停止", false)
            return
        }
        if (!BoardLink.isConnected()) {
            onToast("请先连接 ESP32-S3-Zero 开发板", false)
            onNotConnected()
            return
        }
        if (!checkBoardUsbReadyForTyping(TerminalRegistry.byId(TerminalRegistry.ESP32_S3), onToast)) return
        val app = context.applicationContext
        val scriptText = readAssetAscii(app, option.assetPath)
        if (scriptText.isNullOrBlank()) {
            onToast("未找到内置脚本资源：${option.assetPath}", true)
            return
        }
        val scriptLines = scriptText.replace("\r\n", "\n").split('\n').dropLastWhile { it.isEmpty() }
        val restoredMacFile = option.autoTerminalRestoredFileName
        // macOS 空白终端免手敲部署：整条 heredoc + 校验解包 + 删临时文件 + 访达定位在单条复合语句中声明，
        // 直到 EOF_AK 回车后才访问 ~/Downloads，避免首次触发 macOS 文件夹权限弹窗时吞掉后续按键。
        val lines = if (restoredMacFile != null) {
            buildList(scriptLines.size + 3) {
                add("d=\"\$HOME/Downloads\"; f=\"\$d/${option.targetFileName}\"; o=\"\$d/$restoredMacFile\"")
                add("mkdir -p \"\$d\" && cat << 'EOF_AK' >| \"\$f\" && bash \"\$f\" --extract-only && rm -f \"\$f\" && open -R \"\$o\"")
                addAll(scriptLines)
                add("EOF_AK")
            }
        } else {
            scriptLines
        }
        onBeforeStart()
        LogStore.append(
            LogChannel.BOARD_PC,
            LogLevel.INFO,
            "开始离线部署脚本：${restoredMacFile ?: option.targetFileName}（共 ${lines.size} 行，速度 ${speedLevel} 档）"
        )

        val generation = ++outputGeneration
        val control = TextOutputControl()
        outputControl = control
        activeOutputIsBoard = true
        val targetDevice = BoardLink.connectedName() ?: "ESP32-S3-Zero"
        outputProgress = OutputProgressState(
            active = true,
            paused = false,
            countdownSec = 3,
            sent = 0,
            total = lines.size,
            taskTitle = if (restoredMacFile != null) "自动部署 $restoredMacFile" else "释放 ${option.targetFileName}",
            unitLabel = "行",
            deviceLabel = targetDevice
        )
        customStatusBanner = StatusBannerState("目标设备：$targetDevice", StatusTone.ACCENT)

        control.onProgress = { sent, total ->
            scope.launch {
                if (generation == outputGeneration && outputControl === control) {
                    outputProgress = outputProgress.copy(sent = sent, total = total, countdownSec = 0)
                }
            }
        }

        sendJob = scope.launch {
            var overrodeTypingPrefs = false
            val restoreMode = TypingEngine.sanitizeMode(unicodeMode)
            try {
                for (sec in 3 downTo 1) {
                    control.checkpoint()
                    if (control.cancelled) throw CancellationException("Output stopped")
                    outputProgress = outputProgress.copy(countdownSec = sec)
                    delay(1000)
                }
                outputProgress = outputProgress.copy(countdownSec = 0)

                val board = BoardLink.get(app)
                if (!board.isConnected()) error("开发板连接已断开")
                val spdResp = board.sendCommandAwait("SPEED:$speedLevel")
                if (spdResp.startsWith("ERR")) error(spdResp)
                // 离线引导脚本 100% 纯 ASCII：强制切回直打明文态（UMOD:2 + ASCII_ALT:0），避免钩子模式或 Alt 码干扰记事本/终端释放
                val modeResp = board.sendCommandAwait("UMOD:${TypingEngine.MODE_GBK}")
                if (modeResp.startsWith("ERR")) error(modeResp)
                board.sendCommandAwait("ASCII_ALT:0")
                board.invalidateConfigSync()
                overrodeTypingPrefs = true

                if (board.supportsTextEscaped()) {
                    // 老旧电脑记事本防卡死节拍：每批 ≤ 2 行（约 190 ASCII 字符）、单批在途并在批间留 60ms 给 Win32 记事本排空 UI 队列
                    val commands = mutableListOf<String>()
                    val endLines = mutableListOf<Int>()
                    val batchSb = StringBuilder(220)
                    var linesInBatch = 0
                    for ((index, line) in lines.withIndex()) {
                        val escaped = escapeForTextN(line) + "\\n"
                        if (linesInBatch > 0 && (batchSb.length + escaped.length > 200 || linesInBatch >= 2)) {
                            commands += "TEXTN:$batchSb"
                            endLines += index
                            batchSb.setLength(0)
                            linesInBatch = 0
                        }
                        batchSb.append(escaped)
                        linesInBatch++
                    }
                    if (batchSb.isNotEmpty()) {
                        commands += "TEXTN:$batchSb"
                        endLines += lines.size
                    }
                    board.streamCommandsPipelined(
                        commands = commands,
                        maxInFlight = 1,
                        timeoutMs = 25_000L,
                        interBatchDelayMs = 60L,
                        isPaused = { control.paused },
                        isCancelled = { control.cancelled },
                        onPauseWait = { control.checkpoint() },
                        onCommandAck = { completedIdx ->
                            control.onProgress?.invoke(endLines[completedIdx], lines.size)
                        }
                    )
                } else {
                    for ((index, line) in lines.withIndex()) {
                        control.checkpoint()
                        if (control.cancelled) throw CancellationException("Output stopped")
                        if (line.isNotEmpty()) {
                            val resp = board.sendCommandAwait("TEXT:$line", timeoutMs = 25_000)
                            if (resp.startsWith("ERR")) error(resp)
                        }
                        val enterResp = board.sendCommandAwait("KEY:ENTER", timeoutMs = 15_000)
                        if (enterResp.startsWith("ERR")) error(enterResp)
                        control.onProgress?.invoke(index + 1, lines.size)
                        if ((index + 1) % 2 == 0) delay(50L)
                    }
                }
                val doneMessage = if (restoredMacFile != null) {
                    "已自动落盘 ~/Downloads/$restoredMacFile！请在访达中双击启动"
                } else {
                    "脚本释放完成！请保存为 ${option.targetFileName} 并双击运行"
                }
                finishOutput(generation, true, doneMessage)
            } catch (_: CancellationException) {
                if (generation == outputGeneration && !control.cancelled) {
                    finishOutput(generation, false, "脚本释放已中断")
                }
            } catch (error: Exception) {
                finishOutput(generation, false, error.message ?: "脚本释放失败")
            } finally {
                if (overrodeTypingPrefs && BoardLink.isConnected()) {
                    if (restoreMode != TypingEngine.MODE_GBK) {
                        BoardLink.setUnicodeMode(restoreMode)
                    }
                    if (asciiAltEnabled) {
                        BoardLink.setAsciiAltInGbk(true)
                    }
                }
            }
        }
    }

    fun togglePauseOutput() {
        val control = outputControl ?: return
        val nextPaused = !outputProgress.paused
        control.paused = nextPaused
        outputProgress = outputProgress.copy(paused = nextPaused)
        customStatusBanner = if (nextPaused) {
            StatusBannerState("已暂停输出，点击继续或红色急停", StatusTone.WARN)
        } else {
            StatusBannerState("目标设备：${outputProgress.deviceLabel}", StatusTone.ACCENT)
        }
    }

    fun stopOutput(statusMessage: String) {
        if (outputControl == null) return
        outputGeneration++
        outputControl?.cancel()
        sendJob?.cancel()
        sendJob = null
        if (activeOutputIsBoard) BoardLink.stopOutput() else KeyboardRuntime.releaseAll()
        outputControl = null
        outputProgress = OutputProgressState()
        customStatusBanner = StatusBannerState(statusMessage, StatusTone.NORMAL)
    }

    fun runBoardDiagnostics(
        context: Context,
        onToast: (String, Boolean) -> Unit
    ) {
        if (!BoardLink.isConnected()) {
            onToast("请先连接 ESP32-S3-Zero 开发板", false)
            return
        }
        if (outputControl != null) {
            onToast("正在发送中，请等待完成或先急停", false)
            return
        }
        if (diagnosticsRunning) {
            onToast("诊断查询进行中，请稍候…", false)
            return
        }
        diagnosticsRunning = true
        onToast("正在查询开发板内部状态…", false)
        diagnosticsJob?.cancel()
        diagnosticsJob = scope.launch {
            try {
                val raw = BoardLink.sendCommandAwait("DEBUG", timeoutMs = 10_000)
                debugReportState = parseDebugReport(raw)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onToast("诊断查询失败：${e.message}", true)
            } finally {
                diagnosticsRunning = false
            }
        }
    }

    fun cancelAll() {
        diagnosticsJob?.cancel()
        diagnosticsJob = null
        diagnosticsRunning = false
        if (outputControl != null) {
            outputGeneration++
            outputControl?.cancel()
            sendJob?.cancel()
            if (activeOutputIsBoard) BoardLink.stopOutput() else KeyboardRuntime.releaseAll()
            outputControl = null
            sendJob = null
            outputProgress = OutputProgressState()
        }
    }

    /** 将纯文本转为固件 TEXTN: 转义载荷（仅转义 \\ / \n / \t，UTF-8 中文零膨胀） */
    private fun escapeForTextN(raw: String): String {
        val sb = StringBuilder(raw.length + 8)
        for (i in raw.indices) {
            when (val ch = raw[i]) {
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\t' -> sb.append("\\t")
                '\r' -> {}
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * 高速流式分批发送至 ESP32-S3-Zero：
     * - 固件支持 TEXTN: 时将多行换行/Tab 直接内嵌于单条指令并启用 2-in-flight BLE 滑动窗口预喂，
     *   配合固件 1000Hz TinyUSB 帧完成事件同步，彻底消灭批间与换行往返停顿；
     * - 连接未升级旧固件时自动无感回退 TEXT: + KEY:ENTER，100% 向下兼容；
     * - 暂停立即停止预喂、STOP 仍具备毫秒级清缓冲急停能力。
     */
    private suspend fun sendToBoardControlled(
        context: Context,
        text: String,
        control: TextOutputControl,
        unicodeMode: Int,
        speedLevel: Int,
        asciiAltEnabled: Boolean,
        keyRollingEnabled: Boolean = false
    ) {
        val board = BoardLink.get(context)
        if (!board.isConnected()) error("当前设备尚未连接")
        board.ensureTypingConfigSynced(
            speedLevel = speedLevel,
            unicodeMode = unicodeMode,
            asciiAltEnabled = asciiAltEnabled,
            keyRollingEnabled = keyRollingEnabled
        )

        val (maxCp, maxBytes) = when {
            speedLevel >= 8 -> BOARD_BATCH_FAST_CODEPOINTS to BOARD_BATCH_FAST_UTF8_BYTES
            speedLevel >= 5 -> BOARD_BATCH_MID_CODEPOINTS to BOARD_BATCH_MID_UTF8_BYTES
            else -> BOARD_BATCH_SAFE_CODEPOINTS to BOARD_BATCH_SAFE_UTF8_BYTES
        }

        val codePoints = text.codePoints().toArray()
        val total = codePoints.size
        val commands = mutableListOf<String>()
        val progressMarks = mutableListOf<Int>()
        val useEscapedText = board.supportsTextEscaped()

        if (useEscapedText) {
            var idx = 0
            val sb = StringBuilder(maxCp * 2)
            while (idx < total) {
                sb.setLength(0)
                var batchCpCount = 0
                var batchBytes = 0
                while (idx < total && batchCpCount < maxCp) {
                    val cp = codePoints[idx]
                    val pieceBytes = when (cp) {
                        '\\'.code, '\n'.code, '\t'.code -> 2
                        else -> when {
                            cp <= 0x7F -> 1
                            cp <= 0x7FF -> 2
                            cp <= 0xFFFF -> 3
                            else -> 4
                        }
                    }
                    if (batchCpCount > 0 && batchBytes + pieceBytes > maxBytes) {
                        break
                    }
                    when (cp) {
                        '\\'.code -> sb.append("\\\\")
                        '\n'.code -> sb.append("\\n")
                        '\t'.code -> sb.append("\\t")
                        else -> sb.appendCodePoint(cp)
                    }
                    batchBytes += pieceBytes
                    batchCpCount++
                    idx++
                }
                if (batchCpCount > 0) {
                    commands += "TEXTN:$sb"
                    progressMarks += idx
                }
            }
        } else {
            var idx = 0
            val sb = StringBuilder(maxCp * 2)
            while (idx < total) {
                sb.setLength(0)
                var batchCpCount = 0
                var batchBytes = 0
                while (idx < total && batchCpCount < maxCp) {
                    val cp = codePoints[idx]
                    if (cp == '\n'.code) {
                        if (batchCpCount == 0) {
                            sb.append('\n')
                            batchCpCount = 1
                            idx++
                        }
                        break
                    }
                    val cpBytes = when {
                        cp <= 0x7F -> 1
                        cp <= 0x7FF -> 2
                        cp <= 0xFFFF -> 3
                        else -> 4
                    }
                    if (batchCpCount > 0 && batchBytes + cpBytes > maxBytes) {
                        break
                    }
                    sb.appendCodePoint(cp)
                    batchBytes += cpBytes
                    batchCpCount++
                    idx++
                }
                val chunk = sb.toString()
                commands += if (chunk == "\n") "KEY:ENTER" else "TEXT:$chunk"
                progressMarks += idx
            }
        }

        board.streamCommandsPipelined(
            commands = commands,
            maxInFlight = if (speedLevel >= 4) 2 else 1,
            timeoutMs = 25_000L,
            isPaused = { control.paused },
            isCancelled = { control.cancelled },
            onPauseWait = { control.checkpoint() },
            onCommandAck = { completedIdx ->
                control.onProgress?.invoke(progressMarks[completedIdx], total)
            }
        )
    }

    private fun finishOutput(generation: Int, success: Boolean, message: String) {
        if (generation != outputGeneration) return
        outputControl = null
        sendJob = null
        outputProgress = OutputProgressState()
        LogStore.append(
            LogChannel.BOARD_PC,
            if (success) LogLevel.OK else LogLevel.ERROR,
            "输出结束：$message"
        )
        customStatusBanner = StatusBannerState(
            message = message,
            tone = if (success) StatusTone.SUCCESS else StatusTone.DANGER
        )
    }

    private fun describeAssetStats(context: Context, assetPath: String, fallback: String): String {
        return runCatching {
            val bytes = context.assets.open(assetPath).use { it.readBytes() }
            val text = bytes.toString(Charsets.US_ASCII)
            val lines = text.replace("\r\n", "\n").split('\n').dropLastWhile { it.isEmpty() }.size
            val kb = String.format(Locale.US, "%.1f", bytes.size / 1024.0)
            "约 $kb KB · $lines 行"
        }.getOrDefault(fallback)
    }

    private fun parseDebugReport(raw: String): DebugReportState {
        val body = raw.removePrefix("DBG:").trim()
        val kv = linkedMapOf<String, String>()
        body.split(' ').forEach { token ->
            val eq = token.indexOf('=')
            if (eq > 0) kv[token.substring(0, eq)] = token.substring(eq + 1)
        }
        if (kv.isEmpty()) {
            return DebugReportState(raw, "原始响应：$raw", listOf("原始响应" to raw))
        }
        val umodText = when (kv["umod"]) {
            "2" -> "Windows · GBK（十进制） (2)"
            "4" -> "通用 · 钩子翻译（Win/Mac 零误触） (4)"
            "1" -> "旧版十六进制 (1 · 建议升级固件)"
            else -> kv["umod"] ?: "-"
        }
        val rows = buildList {
            add("蓝牙链路（手机↔板子）" to "已连接")
            add("USB 挂载（板子↔电脑）" to if (kv["mount"] == "1") "已挂载到电脑" else "未挂载（仅供电）")
            add("USB 休眠状态" to if (kv["susp"] == "1") "已挂起（发字自动唤醒）" else "活跃正常")
            add("USB HID 就绪" to if (kv["hidrdy"] == "1") "就绪" else "忙碌/未就绪")
            add("主机 NumLock" to "${kv["nl"] ?: "-"}（已知/开启）")
            add("主机 CapsLock" to "${kv["cl"] ?: "-"}（已知/开启）")
            add("中文模式 / 速度" to "$umodText · ${kv["spd"] ?: "-"} 档")
            add("防输入法截胡 (ASCII_ALT)" to if (kv["aalt"] == "1") "开启" else "关闭")
            kv["kroll"]?.let { add("滚键极速模式 (实验性)" to if (it == "1") "开启" else "关闭") }
            kv["caps"]?.let { add("流式协议能力" to it) }
            add("固件 Profile" to if (kv["bidir"] == "1") "双向 (0x303A:0x4012)" else "纯单向键盘")
            kv["csub"]?.let { add("0x1237 订阅状态" to "$it（Notify/Indicate）") }
            kv["os"]?.let { os ->
                val osText = when (os.uppercase(Locale.US)) {
                    "MAC" -> "macOS"
                    "WIN" -> "Windows"
                    else -> os
                }
                add("硬件识别宿主机" to osText)
            }
            kv["phelp"]?.let { ph ->
                val text = when (ph) {
                    "1/2" -> "在线（macOS · Cmd+V 瞬发）"
                    "1/1" -> "在线（Windows · Ctrl+V 瞬发）"
                    "1/0" -> "在线（自动匹配系统）"
                    else -> "未检测到（自动走极速打字）"
                }
                add("PC 瞬发粘贴助手" to text)
            }
            kv["hz"]?.let { add("固件调度时钟" to "$it Hz") }
            kv["sn"]?.let { add("设备序列号" to it) }
        }
        val formatted = rows.joinToString("\n") { (k, v) -> "• $k：$v" }
        return DebugReportState(raw = raw, formattedText = formatted, rows = rows)
    }
}
