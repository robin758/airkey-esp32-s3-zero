package com.hidble.phonekeyboard

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hidble.phonekeyboard.ui.expressive.DebugReportState
import com.hidble.phonekeyboard.ui.expressive.OfflineAutoDeployMode
import com.hidble.phonekeyboard.ui.expressive.OfflineScriptOption
import com.hidble.phonekeyboard.ui.expressive.OutputProgressState
import com.hidble.phonekeyboard.ui.expressive.StatusBannerState
import com.hidble.phonekeyboard.ui.expressive.StatusTone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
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

        private const val MAX_INSTANT_PASTE_V1_BYTES = ClipboardCodecV2.V1_MAX_BYTES
        private const val BOARD_BATCH_FAST_CODEPOINTS = 80
        private const val BOARD_BATCH_FAST_UTF8_BYTES = 300
        private const val BOARD_BATCH_MID_CODEPOINTS = 32
        private const val BOARD_BATCH_MID_UTF8_BYTES = 128
        private const val BOARD_BATCH_SAFE_CODEPOINTS = 12
        private const val BOARD_BATCH_SAFE_UTF8_BYTES = 48
        private val SAFE_DEPLOY_FILENAME_REGEX = Regex("^[A-Za-z0-9._-]+$")
        private const val WIN_CMD_STAGE_PAUSE_MS = 4200L

        internal fun isSafeDeployFileName(name: String): Boolean =
            SAFE_DEPLOY_FILENAME_REGEX.matches(name) && !name.contains("..") && name != "."

        /** 将纯文本转为固件 TEXTN: 转义载荷（仅转义 \\ / \n / \t，UTF-8 中文零膨胀） */
        internal fun escapeForTextN(raw: String): String {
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

        /** 离线脚本两阶段速度与滚键策略（Windows 封顶 7 档无滚键、macOS 主体封顶 9 档开滚键；尊重用户更低手动档位） */
        internal data class OfflineDeploySpeedPlan(
            val stage1Speed: Int,
            val stage2Speed: Int,
            val stage2KeyRolling: Boolean
        )

        internal fun resolveOfflineDeploySpeedPlan(
            autoDeployMode: OfflineAutoDeployMode,
            userSpeedLevel: Int
        ): OfflineDeploySpeedPlan {
            val safe = userSpeedLevel.coerceIn(1, 10)
            return when (autoDeployMode) {
                OfflineAutoDeployMode.WIN_CMD_DOWNLOADS -> OfflineDeploySpeedPlan(
                    stage1Speed = safe.coerceIn(1, 7),
                    stage2Speed = safe.coerceIn(1, 7),
                    stage2KeyRolling = false
                )
                OfflineAutoDeployMode.MAC_TERMINAL_DOWNLOADS -> OfflineDeploySpeedPlan(
                    stage1Speed = safe.coerceIn(1, 8),
                    stage2Speed = safe.coerceIn(1, 9),
                    stage2KeyRolling = true
                )
                OfflineAutoDeployMode.NONE -> OfflineDeploySpeedPlan(
                    stage1Speed = safe.coerceIn(1, 6),
                    stage2Speed = safe.coerceIn(1, 6),
                    stage2KeyRolling = false
                )
            }
        }

        /**
         * 从内置 Deploy_Airkey*_Win.bat 提取 SHA-256 与零 Shift Base44 载荷，生成空白 cmd 两阶段稳健落盘指令：
         * - stage1：19 行短 cmd set + PowerShell 5.1 Base44/Deflate/SHA-256 接收器（默认封顶 7 档无滚键稳发；
         *   真机交互 cmd 自动走 [Console]::ReadKey($true) 零回显直读、每行仅打 1 个 "." 防 conhost 滚屏阻塞，
         *   并监听 Esc 键 150ms 排空残键优雅退出；管道重定向自动回退 ReadLine() 兼容 CI 仿真）；
         * - stage2：纯零 Shift Base44 行 + eof99（默认封顶 7 档无滚键逐行单批同步发送，彻底消除队列积压与假完成，
         *   支持随时急停，100% 免疫 CapsLock，直接落盘「下载」并弹窗定位；老机失败可手动调至 5 档重试）。
         */
        internal fun buildWinCmdAutoDeployPlan(
            scriptLines: List<String>,
            restoredFileName: String
        ): Pair<List<String>, List<String>>? {
            if (!isSafeDeployFileName(restoredFileName)) return null
            val hashLine = scriptLines.firstOrNull { it.startsWith("set \"H=") && it.endsWith("\"") } ?: return null
            val sha256 = hashLine.removePrefix("set \"H=").removeSuffix("\"").trim()
            if (sha256.length != 64 || !sha256.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
            val markerIdx = scriptLines.indexOf("---AKB44---")
            if (markerIdx < 0 || markerIdx + 1 >= scriptLines.size) return null
            val b44Lines = scriptLines.subList(markerIdx + 1, scriptLines.size).filter { it.isNotBlank() }
            if (b44Lines.isEmpty()) return null
            if (b44Lines.any { it.trim().equals("eof99", ignoreCase = true) }) return null

            val stage1 = listOf(
                "set \"D=%USERPROFILE%\\Downloads\"",
                "set \"O=%D%\\$restoredFileName\"",
                "set \"H=$sha256\"",
                "set \"P=\$ErrorActionPreference='Stop';try{\$sb=New-Object Text.StringBuilder;\"",
                "set \"P=%P%if([Console]::IsInputRedirected){while((\$x=[Console]::In.ReadLine()) -ne \$null -and \$x.Trim().ToLower() -ne 'eof99'){[void]\$sb.Append(\$x.Trim().ToLower())}}\"",
                "set \"P=%P%else{[Console]::Write('[RX]');\$ls=New-Object Text.StringBuilder 256;while(\$true){\$n=[int]([Console]::ReadKey(\$true)).KeyChar;\"",
                "set \"P=%P%if(\$n -eq 13){\$t=\$ls.ToString().Trim().ToLower();\$ls.Length=0;if(\$t -eq 'eof99'){break};[void]\$sb.Append(\$t);[Console]::Write('.')}\"",
                "set \"P=%P%elseif(\$n -eq 27){Start-Sleep -Milliseconds 150;while([Console]::KeyAvailable){[void][Console]::ReadKey(\$true)};throw 'Aborted'}\"",
                "set \"P=%P%elseif(\$n -gt 32){[void]\$ls.Append([char]\$n)}};[Console]::WriteLine()};\$b=\$sb.ToString();\"",
                "set \"P=%P%\$a='0123456789abcdefghijklmnopqrstuvwxyz-=[];,./';\$m=New-Object System.Collections.Generic.List[byte];\"",
                "set \"P=%P%for(\$i=0;\$i -lt \$b.Length;){if(\$i+1 -ge \$b.Length){throw 'b44'};\$x=\$a.IndexOf(\$b[\$i++]);\$y=\$a.IndexOf(\$b[\$i++]);\"",
                "set \"P=%P%if(\$x -lt 0 -or \$y -lt 0){throw 'b44'};if(\$i -lt \$b.Length){\$z=\$a.IndexOf(\$b[\$i++]);if(\$z -lt 0){throw 'b44'};\"",
                "set \"P=%P%\$v=\$x+\$y*44+\$z*1936;if(\$v -gt 65535){throw 'b44'};\$m.Add([byte](\$v -shr 8));\$m.Add([byte](\$v -band 255))\"",
                "set \"P=%P%}else{\$v=\$x+\$y*44;if(\$v -gt 255){throw 'b44'};\$m.Add([byte]\$v)}};\"",
                "set \"P=%P%\$ms=New-Object IO.MemoryStream(,\$m.ToArray());\$ds=New-Object IO.Compression.DeflateStream(\$ms,[IO.Compression.CompressionMode]0);\$os=New-Object IO.MemoryStream;\$ds.CopyTo(\$os);\$r=\$os.ToArray();\"",
                "set \"P=%P%\$s=([BitConverter]::ToString([Security.Cryptography.SHA256]::Create().ComputeHash(\$r)) -replace '-','').ToLower();\"",
                "set \"P=%P%if(\$s -ne \$env:H){throw 'SHA mismatch'};if(-not (Test-Path -LiteralPath \$env:D)){md \$env:D|Out-Null};\"",
                "set \"P=%P%[IO.File]::WriteAllBytes(\$env:O,\$r);Write-Host ('[OK] '+\$env:O);Start-Process explorer ('/select,'+[char]34+\$env:O+[char]34)}catch{Write-Host ('[FAIL] '+\$_.Exception.Message);exit 1}\"",
                "powershell -NoP -Ep Bypass -C \"%P%\""
            )
            val stage2 = buildList(b44Lines.size + 1) {
                addAll(b44Lines)
                add("eof99")
            }
            return stage1 to stage2
        }

        /**
         * 从内置 Deploy_Airkey*_Mac.command 提取 SHA-256 与零 Shift Base44/LZMA 载荷，生成空白终端两阶段极速落盘指令：
         * - stage1：2 行精简内联 python3 Base44/LZMA/SHA-256 Heredoc 接收器（8 档无滚键稳发，直到 eof99 才触盘防权限弹窗中断）；
         * - stage2：纯零 Shift Base44 行 + eof99（默认封顶 9 档 1ms 滚键极速发完，免临时文件，自动赋 +x 并弹出访达定位）。
         */
        internal fun buildMacHeredocAutoDeployPlan(
            scriptLines: List<String>,
            finalName: String
        ): Pair<List<String>, List<String>>? {
            if (!isSafeDeployFileName(finalName)) return null
            val hashLine = scriptLines.firstOrNull { it.startsWith("H=\"") && it.endsWith("\"") } ?: return null
            val sha256 = hashLine.removePrefix("H=\"").removeSuffix("\"").trim()
            if (sha256.length != 64 || !sha256.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
            val markerIdx = scriptLines.indexOf("---AKB44---")
            if (markerIdx < 0 || markerIdx + 1 >= scriptLines.size) return null
            val b44Lines = scriptLines.subList(markerIdx + 1, scriptLines.size).filter { it.isNotBlank() }
            if (b44Lines.isEmpty()) return null
            if (b44Lines.any { it.trim().equals("eof99", ignoreCase = true) }) return null

            val stage1 = listOf(
                "d=\"\$HOME/Downloads\"; o=\"\$d/$finalName\"; h=\"$sha256\"; P=\"\"; for c in /opt/homebrew/bin/python3 /usr/local/bin/python3 \"\$(command -v python3 2>/dev/null||true)\" /usr/bin/python3; do [ -x \"\$c\" ]||continue; [ \"\$c\" = \"/usr/bin/python3\" ]&&[ \"\$(uname)\" = \"Darwin\" ]&&! xcode-select -p >/dev/null 2>&1&&continue; P=\"\$c\"; break; done",
                "[ -n \"\$P\" ] && \"\$P\" -c 'import hashlib,itertools,lzma,os,sys; a=\"0123456789abcdefghijklmnopqrstuvwxyz-=[];,./\"; s=\"\".join(itertools.takewhile(lambda t:t!=\"eof99\",(l.strip().lower() for l in iter(sys.stdin.readline,\"\")))); len(s)%3!=1 or sys.exit(\"b44\"); m=bytearray(); [m.extend((a.index(s[i])+a.index(s[i+1])*44+(a.index(s[i+2])*1936 if i+2<len(s) else 0)).to_bytes(2 if i+2<len(s) else 1,\"big\")) for i in range(0,len(s),3)]; r=lzma.decompress(m); hashlib.sha256(r).hexdigest()==sys.argv[2] or sys.exit(\"SHA mismatch\"); os.makedirs(os.path.dirname(sys.argv[1]),exist_ok=True); open(sys.argv[1],\"wb\").write(r); os.chmod(sys.argv[1],0o755); print(\"[OK]\",sys.argv[1])' \"\$o\" \"\$h\" && open -R \"\$o\""
            )
            val stage2 = buildList(b44Lines.size + 1) {
                addAll(b44Lines)
                add("eof99")
            }
            return stage1 to stage2
        }
    }

    var outputProgress by mutableStateOf(OutputProgressState())
        private set

    var customStatusBanner by mutableStateOf<StatusBannerState?>(null)

    var debugReportState by mutableStateOf<DebugReportState?>(null)

    var gbkProbeActive by mutableStateOf(false)
        private set

    val isOutputActive: Boolean
        get() = outputControl != null

    private var outputControl: TextOutputControl? = null
    private var sendJob: Job? = null
    private var diagnosticsJob: Job? = null
    private var diagnosticsRunning = false
    private var outputGeneration = 0
    private var activeOutputIsBoard = false
    private var activeOutputIsOfflineDeploy = false
    private var activeOfflineAutoDeployMode = OfflineAutoDeployMode.NONE
    private var activeOfflineSentAnyKeys = false
    private var activeOnOutputCompleted: ((Boolean) -> Unit)? = null

    private var cachedOfflineScriptOptions: List<OfflineScriptOption>? = null

    fun buildOfflineScriptOptions(context: Context): List<OfflineScriptOption> {
        cachedOfflineScriptOptions?.let { return it }
        val arr = ResourceJsonLoader.loadArrayOrNull("offline_scripts.json") ?: return emptyList()
        val parsed = buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val assetPath = o.optString("assetPath")
                if (assetPath.isBlank()) continue
                val mode = runCatching {
                    OfflineAutoDeployMode.valueOf(o.optString("autoDeployMode"))
                }.getOrDefault(OfflineAutoDeployMode.NONE)
                val stats = describeAssetStats(context, assetPath, o.optString("fallbackStats"))
                val stepsArr = o.optJSONArray("steps")
                add(
                    OfflineScriptOption(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        subtitle = stats + o.optString("subtitleSuffix"),
                        assetPath = assetPath,
                        targetFileName = o.optString("targetFileName"),
                        autoDeployMode = mode,
                        restoredFileName = o.optString("restoredFileName").ifBlank { null },
                        steps = if (stepsArr != null) with(ResourceJsonLoader) { stepsArr.toStringList() } else emptyList()
                    )
                )
            }
        }
        if (parsed.isNotEmpty()) cachedOfflineScriptOptions = parsed
        return parsed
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
        onToast: (String, Boolean) -> Unit,
        onCompleted: ((Boolean) -> Unit)? = null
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

        val pasteChannelOnline = terminal.isBoard && instantPasteEnabled && BoardLink.isPcPasteReady()
        var canTryInstantPaste = false
        if (pasteChannelOnline) {
            when (
                val plan = ClipboardCodecV2.encodeForInstantPaste(
                    text = text,
                    boardMaxWireBytes = BoardLink.boardClipV2MaxWireBytes(),
                    helperSupportsV2 = BoardLink.isPcHelperClipV2()
                )
            ) {
                ClipboardCodecV2.PasteEncodePlan.Empty -> Unit
                is ClipboardCodecV2.PasteEncodePlan.Ready -> {
                    canTryInstantPaste = true
                }
                is ClipboardCodecV2.PasteEncodePlan.UpgradeRequired -> {
                    // 超过 32 KiB 但缺少 V2 支持：明确告知待升级组件，严禁静默降级为逐字狂打数万字
                    LogStore.append(LogChannel.BOARD_PC, LogLevel.WARN, "瞬发粘贴已拦截（需升级 ${plan.component}）：${plan.reason}")
                    customStatusBanner = StatusBannerState(plan.reason, StatusTone.WARN)
                    onToast(plan.reason, true)
                    return
                }
                is ClipboardCodecV2.PasteEncodePlan.TooLarge -> {
                    LogStore.append(LogChannel.BOARD_PC, LogLevel.WARN, "瞬发粘贴已拦截（超限）：${plan.reason}")
                    customStatusBanner = StatusBannerState(plan.reason, StatusTone.WARN)
                    onToast(plan.reason, true)
                    return
                }
            }
        }

        val generation = ++outputGeneration
        val control = TextOutputControl()
        outputControl = control
        activeOutputIsBoard = terminal.isBoard
        activeOutputIsOfflineDeploy = false
        activeOnOutputCompleted = onCompleted
        gbkProbeActive = false
        val targetDevice = when {
            terminal.isBoard -> BoardLink.connectedName() ?: fallbackDeviceName
            KeyboardRuntime.snapshot().connected -> KeyboardRuntime.snapshot().deviceName ?: fallbackDeviceName
            else -> fallbackDeviceName
        } ?: terminal.displayName
        val total = text.codePointCount(0, text.length)
        val utf8Bytes = text.toByteArray(Charsets.UTF_8).size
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
            sendJob = KeyboardRuntime.typeTextControlled(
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
                            BoardLink.sendInstantPasteAwait(
                                text = text,
                                autoPaste = true,
                                timeoutMs = 4500L,
                                onProgress = { sentBytes, totalBytes ->
                                    if (totalBytes > 0) {
                                        val approxChars = (total.toLong() * sentBytes.toLong() / totalBytes.toLong())
                                            .toInt()
                                            .coerceIn(0, total)
                                        control.onProgress?.invoke(approxChars, total)
                                    }
                                }
                            )
                        } catch (_: TimeoutCancellationException) {
                            "ERR:PASTE_TIMEOUT"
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
                        if (pasteResult == "OK:PASTED_MANUAL") {
                            val elapsedMs = (SystemClock.elapsedRealtime() - t0).coerceAtLeast(1L)
                            control.onProgress?.invoke(total, total)
                            finishOutput(
                                generation,
                                true,
                                "已写入电脑剪贴板（${total} 字，${elapsedMs}ms）：检测到窗口已切换，请手动粘贴"
                            )
                            return@launch
                        }
                        if (control.cancelled) throw CancellationException("Output stopped")
                        if (!BoardLink.isConnected()) error("开发板连接已断开")
                        // 大文本（>32 KiB）或显式版本/容量错误严禁静默降级为逐字硬件打字
                        if (utf8Bytes > MAX_INSTANT_PASTE_V1_BYTES ||
                            pasteResult.startsWith("ERR:UPGRADE:") ||
                            pasteResult.startsWith("ERR:PASTE_OLD_HELPER") ||
                            pasteResult.startsWith("ERR:PASTE_TOO_LARGE")
                        ) {
                            val errMsg = when {
                                pasteResult.startsWith("ERR:UPGRADE:") ->
                                    pasteResult.substringAfter("ERR:UPGRADE:").substringAfter(':', pasteResult)
                                pasteResult.startsWith("ERR:PASTE_TOO_LARGE:") ->
                                    pasteResult.removePrefix("ERR:PASTE_TOO_LARGE:")
                                pasteResult == "ERR:PASTE_OLD_HELPER" ->
                                    "电脑剪贴板助手为旧版（仅支持 32 KiB），请更新电脑端脚本后重试"
                                else ->
                                    "大文本瞬发未成功（$pasteResult），为防误触已取消自动降级逐字打字，请检查连接后重试"
                            }
                            LogStore.append(LogChannel.BOARD_PC, LogLevel.ERROR, errMsg)
                            finishOutput(generation, false, errMsg)
                            return@launch
                        }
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

    /**
     * 供「电脑适配向导」使用的 Windows GBK 一键试打测试：
     * 强制走纯键盘 GBK 模式（绕过瞬发粘贴），向当前光标发送短测试词「你好Airkey」，
     * 发送结束后自动恢复开发板原编码偏好，供用户根据肉眼所见判断电脑是否支持 GBK。
     */
    fun sendGbkProbeSample(
        context: Context,
        speedLevel: Int,
        restoreUnicodeMode: Int,
        restoreAsciiAltEnabled: Boolean,
        restoreKeyRollingEnabled: Boolean,
        onNotConnected: () -> Unit,
        onResult: (Boolean, String) -> Unit
    ) {
        if (outputControl != null) {
            onResult(false, "当前已有输出任务在进行，请先暂停或停止")
            return
        }
        val app = context.applicationContext
        val terminal = OutputRouter.selected(app)
        if (!OutputRouter.isConnected(app, terminal)) {
            onResult(false, "请先连接 ESP32-S3-Zero 或电脑蓝牙")
            onNotConnected()
            return
        }
        if (terminal.isBoard && BoardLink.isConnected() && BoardLink.isBoardUsbMounted() == false) {
            onResult(false, "开发板 USB 尚未插入电脑，请检查数据线")
            return
        }

        val sampleText = "你好Airkey"
        val generation = ++outputGeneration
        val control = TextOutputControl()
        outputControl = control
        activeOutputIsBoard = terminal.isBoard
        activeOutputIsOfflineDeploy = false
        gbkProbeActive = true
        val probeSpeed = speedLevel.coerceIn(1, 6)

        if (terminal.id == TerminalRegistry.PHONE_HID) {
            sendJob = KeyboardRuntime.typeTextControlled(
                text = sampleText,
                speed = probeSpeed,
                control = control,
                unicodeMode = TypingEngine.MODE_GBK
            ) { success, message ->
                scope.launch {
                    KeyboardRuntime.hidProtocol()?.setUnicodeMode(TypingEngine.sanitizeMode(restoreUnicodeMode))
                    KeyboardRuntime.hidProtocol()?.setSpeed(speedLevel.coerceIn(1, 10))
                    if (generation == outputGeneration) {
                        outputControl = null
                        sendJob = null
                        gbkProbeActive = false
                    }
                    onResult(
                        success,
                        if (success) "已发送「$sampleText」，请查看电脑输入框是否正常显示中文" else message
                    )
                }
            }
        } else {
            sendJob = scope.launch {
                var overrode = false
                try {
                    val board = BoardLink.get(app)
                    if (!board.isConnected()) error("开发板连接已断开")
                    overrode = true
                    board.ensureTypingConfigSynced(
                        speedLevel = probeSpeed,
                        unicodeMode = TypingEngine.MODE_GBK,
                        asciiAltEnabled = true,
                        keyRollingEnabled = false
                    )
                    val resp = board.sendTextAwait(sampleText, timeoutMs = 10_000L)
                    if (resp.startsWith("ERR")) error(resp)
                    if (generation == outputGeneration) {
                        outputControl = null
                        sendJob = null
                        gbkProbeActive = false
                    }
                    onResult(true, "已发送「$sampleText」，请查看电脑输入框是否正常显示中文")
                } catch (_: CancellationException) {
                    if (generation == outputGeneration) {
                        outputControl = null
                        sendJob = null
                        gbkProbeActive = false
                    }
                    onResult(false, "试打已取消")
                } catch (e: Exception) {
                    if (generation == outputGeneration) {
                        outputControl = null
                        sendJob = null
                        gbkProbeActive = false
                    }
                    onResult(false, e.message ?: "试打发送失败")
                } finally {
                    if (generation == outputGeneration) {
                        gbkProbeActive = false
                    }
                    if (overrode && BoardLink.isConnected()) {
                        val sanitizedRestoreMode = TypingEngine.sanitizeMode(restoreUnicodeMode)
                        val safeRestoreMode = if (
                            sanitizedRestoreMode == TypingEngine.MODE_HOOK &&
                            BoardLink.supportsHookMode() == false
                        ) {
                            TypingEngine.MODE_GBK
                        } else {
                            sanitizedRestoreMode
                        }
                        BoardLink.invalidateConfigSync()
                        BoardLink.syncAllSettings(
                            speedLevel = speedLevel.coerceIn(1, 10),
                            unicodeMode = safeRestoreMode,
                            asciiAltEnabled = restoreAsciiAltEnabled,
                            keyRollingEnabled = restoreKeyRollingEnabled,
                            debounceMs = 0L
                        )
                    }
                }
            }
        }
    }

    /** 若当前正在执行向导 GBK 一键试打，立即中止并释放发送锁 */
    fun cancelGbkProbe() {
        if (!gbkProbeActive) return
        val wasBoard = activeOutputIsBoard
        gbkProbeActive = false
        outputGeneration++
        outputControl?.cancel()
        // 先发 STOP 递增 stopEpoch 并清队列，再取消协程，防止 Main.immediate 同步触发 finally 恢复指令被抹杀或双发 STOP
        if (wasBoard) BoardLink.stopOutput() else KeyboardRuntime.releaseAll()
        sendJob?.cancel()
        sendJob = null
        outputControl = null
    }

    fun launchOfflineScriptDeploy(
        context: Context,
        option: OfflineScriptOption,
        unicodeMode: Int,
        speedLevel: Int,
        asciiAltEnabled: Boolean,
        keyRollingEnabled: Boolean = false,
        postDeployUnicodeMode: Int? = null,
        onPostDeployModeApplied: ((Int) -> Unit)? = null,
        onNotConnected: () -> Unit,
        onBeforeStart: () -> Unit,
        onToast: (String, Boolean) -> Unit,
        onBlocked: ((String) -> Unit)? = null
    ): Boolean {
        fun reject(message: String, isLong: Boolean = true): Boolean {
            onToast(message, isLong)
            onBlocked?.invoke(message)
            return false
        }
        // 若刚在向导里做过「一键试打测试」且尚未彻底收口，自动先清理，不让旧试打状态卡死脚本部署按钮
        if (gbkProbeActive) {
            cancelGbkProbe()
        }
        if (outputControl != null) {
            return reject("当前已有输出任务在进行，请先停止旧任务后再开始", false)
        }
        val app = context.applicationContext
        val isHookScript = option.id == "win_hook" || option.id == "mac_hook"
        val useBoard = BoardLink.isConnected()
        val usePhoneHid = !useBoard && KeyboardRuntime.snapshot().connected
        if (!useBoard && !usePhoneHid) {
            reject("请先连接 ESP32-S3-Zero 开发板或手机直连蓝牙", false)
            onNotConnected()
            return false
        }
        if (usePhoneHid && !isHookScript) {
            return reject("双向剪贴板助手需连接 ESP32-S3-Zero 开发板；手机直连蓝牙请改用「翻译钩子」脚本", true)
        }
        if (useBoard && !checkBoardUsbReadyForTyping(TerminalRegistry.byId(TerminalRegistry.ESP32_S3)) { m, l ->
                onToast(m, l)
                onBlocked?.invoke(m)
            }
        ) {
            return false
        }
        val scriptText = readAssetAscii(app, option.assetPath)
        if (scriptText.isNullOrBlank()) {
            return reject("未找到内置脚本资源：${option.assetPath}", true)
        }
        val scriptLines = scriptText.replace("\r\n", "\n").split('\n').dropLastWhile { it.isEmpty() }
        val restoredFile = option.restoredFileName
        val finalName = restoredFile ?: option.targetFileName
        if (!isSafeDeployFileName(option.targetFileName) ||
            !isSafeDeployFileName(finalName)
        ) {
            return reject("离线脚本文件名校验失败，已中止部署", true)
        }
        // 离线免手敲部署分阶段构造：
        // - macOS 空白终端：2 行 python3 零 Shift Base44/LZMA 接收器（8 档无滚键稳发）+ 400ms 启动窗 + 纯小写 Base44 主体（自动封顶 9 档滚键，免疫 CapsLock）；
        // - Windows 空白 cmd：19 行 cmd set + PowerShell 零回显接收器（自动封顶 7 档无滚键）+ 4.2s 启动窗 + 纯小写零 Shift Base44 主体（自动封顶 7 档无滚键逐行单批；老机失败可手动调至 5 档重试）。
        val stage1Lines: List<String>
        val stage2Lines: List<String>
        val stagePauseMs: Long
        val isAutoTerminalDeploy = option.autoDeployMode != OfflineAutoDeployMode.NONE
        when (option.autoDeployMode) {
            OfflineAutoDeployMode.MAC_TERMINAL_DOWNLOADS -> {
                val macPlan = buildMacHeredocAutoDeployPlan(scriptLines, finalName)
                if (macPlan == null) {
                    return reject("内置 macOS 引导载荷解析失败，已中止部署（请改用「复制源码」）", true)
                }
                stage1Lines = macPlan.first
                stage2Lines = macPlan.second
                stagePauseMs = 400L
            }
            OfflineAutoDeployMode.WIN_CMD_DOWNLOADS -> {
                val winCmdPlan = buildWinCmdAutoDeployPlan(scriptLines, finalName)
                if (winCmdPlan == null) {
                    return reject("内置 Windows 引导载荷解析失败，已中止部署（请改用「复制源码」）", true)
                }
                stage1Lines = winCmdPlan.first
                stage2Lines = winCmdPlan.second
                stagePauseMs = WIN_CMD_STAGE_PAUSE_MS
            }
            OfflineAutoDeployMode.NONE -> {
                stage1Lines = scriptLines
                stage2Lines = emptyList()
                stagePauseMs = 0L
            }
        }
        val totalLines = stage1Lines.size + stage2Lines.size
        val isWinCmdDeploy = option.autoDeployMode == OfflineAutoDeployMode.WIN_CMD_DOWNLOADS
        val speedPlan = resolveOfflineDeploySpeedPlan(option.autoDeployMode, speedLevel)
        val stage1Speed = speedPlan.stage1Speed
        val stage2Speed = speedPlan.stage2Speed
        val stage2KeyRolling = speedPlan.stage2KeyRolling
        onBeforeStart()
        LogStore.append(
            LogChannel.BOARD_PC,
            LogLevel.INFO,
            "开始离线部署脚本：$finalName（共 $totalLines 行，通道 ${if (useBoard) "ESP32" else "手机直连HID"}，头 ${stage1Speed}档 / 零Shift主体 ${stage2Speed}档${if (stage2KeyRolling) "·滚键" else "·无滚键单批"}）"
        )

        val generation = ++outputGeneration
        val control = TextOutputControl()
        outputControl = control
        activeOutputIsBoard = useBoard
        activeOutputIsOfflineDeploy = true
        activeOfflineAutoDeployMode = option.autoDeployMode
        activeOfflineSentAnyKeys = false
        val targetDevice = if (useBoard) {
            BoardLink.connectedName() ?: "ESP32-S3-Zero"
        } else {
            KeyboardRuntime.snapshot().deviceName ?: "直连电脑"
        }
        outputProgress = OutputProgressState(
            active = true,
            paused = false,
            countdownSec = 3,
            sent = 0,
            total = totalLines,
            taskTitle = if (restoredFile != null) "自动部署 $restoredFile" else "释放 ${option.targetFileName}",
            unitLabel = "行",
            deviceLabel = targetDevice
        )
        customStatusBanner = when (option.autoDeployMode) {
            OfflineAutoDeployMode.WIN_CMD_DOWNLOADS -> StatusBannerState(
                "已自动调至 ${stage2Speed} 档稳健传输（目标：$targetDevice），请耐心等待完成",
                StatusTone.ACCENT
            )
            OfflineAutoDeployMode.MAC_TERMINAL_DOWNLOADS -> StatusBannerState(
                "已自动调至 ${stage2Speed} 档传输 macOS 脚本（目标：$targetDevice）",
                StatusTone.ACCENT
            )
            OfflineAutoDeployMode.NONE -> StatusBannerState("目标设备：$targetDevice", StatusTone.ACCENT)
        }

        control.onProgress = { sent, total ->
            scope.launch {
                if (generation == outputGeneration && outputControl === control) {
                    outputProgress = outputProgress.copy(sent = sent, total = total, countdownSec = 0)
                }
            }
        }

        sendJob = scope.launch {
            var overrodeTypingPrefs = false
            var deploySucceeded = false
            val restoreMode = TypingEngine.sanitizeMode(unicodeMode)
            val targetPostMode = postDeployUnicodeMode?.let { TypingEngine.sanitizeMode(it) }
            try {
                for (sec in 3 downTo 1) {
                    control.checkpoint()
                    if (control.cancelled) throw CancellationException("Output stopped")
                    outputProgress = outputProgress.copy(countdownSec = sec)
                    delay(1000)
                }
                outputProgress = outputProgress.copy(countdownSec = 0)
                activeOfflineSentAnyKeys = true

                if (useBoard) {
                    val board = BoardLink.get(app)
                    if (!board.isConnected()) error("开发板连接已断开")
                    // 阶段 1（命令头含复杂标点/Shift）：8 档无滚键稳发，杜绝引号/管道符号错位
                    overrodeTypingPrefs = true
                    board.invalidateConfigSync()
                    board.ensureTypingConfigSynced(
                        speedLevel = stage1Speed,
                        unicodeMode = TypingEngine.MODE_GBK,
                        asciiAltEnabled = false,
                        keyRollingEnabled = false
                    )

                    sendOfflineLinesChunked(
                        board = board,
                        lines = stage1Lines,
                        sentOffset = 0,
                        totalLines = totalLines,
                        control = control,
                        maxBatchChars = if (isAutoTerminalDeploy) 420 else 200,
                        maxLinesPerBatch = 2,
                        maxInFlight = 1,
                        interBatchDelayMs = when {
                            isWinCmdDeploy -> 25L
                            isAutoTerminalDeploy -> 0L
                            else -> 60L
                        }
                    )
                    if (stage2Lines.isNotEmpty()) {
                        if (stagePauseMs > 0L) {
                            if (isWinCmdDeploy) {
                                customStatusBanner = StatusBannerState(
                                    "等待电脑启动 PowerShell（约 ${stagePauseMs / 1000} 秒）…",
                                    StatusTone.ACCENT
                                )
                            }
                            var waited = 0L
                            while (waited < stagePauseMs) {
                                control.checkpoint()
                                if (control.cancelled) throw CancellationException("Output stopped")
                                delay(100L)
                                waited += 100L
                            }
                        }
                        if (isWinCmdDeploy) {
                            customStatusBanner = StatusBannerState(
                                "${stage2Speed} 档零回显逐行同步中（请耐心等待完成，黑框每行打一个 .，可随时急停）",
                                StatusTone.ACCENT
                            )
                        }
                        // 阶段 2（100% 零 Shift Base44）：
                        // - Win cmd：自动封顶 7 档无滚键 + 逐行单批 + 25ms 喘息，配合零回显 ReadKey($true) 稳健抗卡顿；
                        // - Mac 终端：自动封顶 9 档 1ms 滚键 + 450B 2-in-flight 零空等。
                        board.ensureTypingConfigSynced(
                            speedLevel = stage2Speed,
                            unicodeMode = TypingEngine.MODE_GBK,
                            asciiAltEnabled = false,
                            keyRollingEnabled = stage2KeyRolling
                        )
                        sendOfflineLinesChunked(
                            board = board,
                            lines = stage2Lines,
                            sentOffset = stage1Lines.size,
                            totalLines = totalLines,
                            control = control,
                            maxBatchChars = if (isWinCmdDeploy) 260 else 450,
                            maxLinesPerBatch = if (isWinCmdDeploy) 1 else 4,
                            maxInFlight = if (isWinCmdDeploy) 1 else 2,
                            interBatchDelayMs = if (isWinCmdDeploy) 25L else 0L
                        )
                    }
                } else {
                    overrodeTypingPrefs = true
                    sendOfflineLinesPhoneHid(
                        lines = stage1Lines,
                        sentOffset = 0,
                        totalLines = totalLines,
                        speedLevel = stage1Speed,
                        control = control,
                        fastMode = isAutoTerminalDeploy
                    )
                    if (stage2Lines.isNotEmpty()) {
                        if (stagePauseMs > 0L) {
                            if (isWinCmdDeploy) {
                                customStatusBanner = StatusBannerState(
                                    "等待电脑启动 PowerShell（约 ${stagePauseMs / 1000} 秒）…",
                                    StatusTone.ACCENT
                                )
                            }
                            var waited = 0L
                            while (waited < stagePauseMs) {
                                control.checkpoint()
                                if (control.cancelled) throw CancellationException("Output stopped")
                                delay(100L)
                                waited += 100L
                            }
                        }
                        if (isWinCmdDeploy) {
                            customStatusBanner = StatusBannerState(
                                "${stage2Speed} 档零回显逐行同步中（请耐心等待完成，黑框每行打一个 .，可随时急停）",
                                StatusTone.ACCENT
                            )
                        }
                        sendOfflineLinesPhoneHid(
                            lines = stage2Lines,
                            sentOffset = stage1Lines.size,
                            totalLines = totalLines,
                            speedLevel = stage2Speed,
                            control = control,
                            fastMode = !isWinCmdDeploy
                        )
                    }
                }

                if (isWinCmdDeploy) {
                    customStatusBanner = StatusBannerState("传输完毕，等待电脑校验 SHA-256 落盘…", StatusTone.ACCENT)
                    var settle = 0L
                    while (settle < 800L) {
                        control.checkpoint()
                        if (control.cancelled) throw CancellationException("Output stopped")
                        delay(100L)
                        settle += 100L
                    }
                }

                deploySucceeded = true
                if (targetPostMode != null) {
                    onPostDeployModeApplied?.invoke(targetPostMode)
                }
                val modeTip = if (targetPostMode == TypingEngine.MODE_HOOK) "（本次会话已切为「兜底 · 钩子翻译」）" else ""
                val doneMessage = when (option.autoDeployMode) {
                    OfflineAutoDeployMode.WIN_CMD_DOWNLOADS ->
                        "传输完成！请确认电脑黑框显示 [OK] 并弹出「下载\\$finalName」$modeTip（若报 [FAIL] 请手动将打字速度调至 5 档重试）"
                    OfflineAutoDeployMode.MAC_TERMINAL_DOWNLOADS ->
                        "已自动落盘 ~/Downloads/$finalName$modeTip！请在访达中双击启动"
                    OfflineAutoDeployMode.NONE ->
                        "脚本释放完成$modeTip！请保存为 ${option.targetFileName} 并双击运行"
                }
                finishOutput(generation, true, doneMessage)
            } catch (_: CancellationException) {
                if (generation == outputGeneration && !control.cancelled) {
                    finishOutput(generation, false, "脚本释放已中断（如电脑终端仍在等待输入，请按 Ctrl+C 复位）")
                }
            } catch (error: Exception) {
                finishOutput(generation, false, error.message ?: "脚本释放失败")
            } finally {
                if (generation == outputGeneration) {
                    activeOutputIsOfflineDeploy = false
                    activeOfflineAutoDeployMode = OfflineAutoDeployMode.NONE
                    activeOfflineSentAnyKeys = false
                }
                if (overrodeTypingPrefs) {
                    val requestedFinalMode = if (deploySucceeded && targetPostMode != null) targetPostMode else restoreMode
                    if (useBoard && BoardLink.isConnected()) {
                        val safeFinalMode = if (
                            requestedFinalMode == TypingEngine.MODE_HOOK &&
                            BoardLink.supportsHookMode() == false
                        ) {
                            TypingEngine.MODE_GBK
                        } else {
                            requestedFinalMode
                        }
                        BoardLink.invalidateConfigSync()
                        BoardLink.syncAllSettings(
                            speedLevel = speedLevel.coerceIn(1, 10),
                            unicodeMode = safeFinalMode,
                            asciiAltEnabled = asciiAltEnabled,
                            keyRollingEnabled = keyRollingEnabled,
                            debounceMs = 0L
                        )
                    } else if (!useBoard) {
                        KeyboardRuntime.hidProtocol()?.setUnicodeMode(requestedFinalMode)
                        KeyboardRuntime.hidProtocol()?.setSpeed(speedLevel.coerceIn(1, 10))
                    }
                }
            }
        }
        return true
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
        val wasOfflineDeploy = activeOutputIsOfflineDeploy
        val abortMode = if (wasOfflineDeploy && activeOfflineSentAnyKeys) {
            activeOfflineAutoDeployMode
        } else {
            OfflineAutoDeployMode.NONE
        }
        val abortIsBoard = activeOutputIsBoard
        val abortGen = ++outputGeneration
        outputControl?.cancel()
        // 先发 STOP 递增 stopEpoch，再 cancel 协程，避免瞬发粘贴 finally 双发 STOP 或抹杀离线部署的偏好恢复同步
        if (abortIsBoard) BoardLink.stopOutput() else KeyboardRuntime.releaseAll()
        sendJob?.cancel()
        sendJob = null
        outputControl = null
        gbkProbeActive = false
        activeOutputIsOfflineDeploy = false
        activeOfflineAutoDeployMode = OfflineAutoDeployMode.NONE
        activeOfflineSentAnyKeys = false
        outputProgress = OutputProgressState()
        if (abortMode != OfflineAutoDeployMode.NONE) {
            scope.launch {
                delay(160L)
                if (outputGeneration != abortGen) return@launch
                when (abortMode) {
                    OfflineAutoDeployMode.WIN_CMD_DOWNLOADS -> {
                        if (abortIsBoard) {
                            if (BoardLink.isConnected()) BoardLink.sendKey("ESC")
                        } else {
                            KeyboardRuntime.sendQuickKey("ESC")
                        }
                    }
                    OfflineAutoDeployMode.MAC_TERMINAL_DOWNLOADS -> {
                        if (abortIsBoard) {
                            if (BoardLink.isConnected()) BoardLink.sendMod("CTRL+C")
                        } else {
                            KeyboardRuntime.sendQuickMod("CTRL+C")
                        }
                    }
                    OfflineAutoDeployMode.NONE -> Unit
                }
            }
        }
        val finalMsg = when {
            abortMode == OfflineAutoDeployMode.WIN_CMD_DOWNLOADS ->
                "$statusMessage（已补发 Esc 退出电脑接收器，若仍等待可按 Ctrl+C）"
            abortMode == OfflineAutoDeployMode.MAC_TERMINAL_DOWNLOADS ->
                "$statusMessage（已补发 Ctrl+C 退出电脑终端接收器）"
            wasOfflineDeploy ->
                "$statusMessage（若电脑终端仍在等待输入，请按 Ctrl+C 复位）"
            else -> statusMessage
        }
        customStatusBanner = StatusBannerState(finalMsg, StatusTone.NORMAL)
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
        gbkProbeActive = false
        activeOutputIsOfflineDeploy = false
        activeOfflineAutoDeployMode = OfflineAutoDeployMode.NONE
        activeOfflineSentAnyKeys = false
        if (outputControl != null) {
            val wasBoard = activeOutputIsBoard
            outputGeneration++
            outputControl?.cancel()
            if (wasBoard) BoardLink.stopOutput() else KeyboardRuntime.releaseAll()
            sendJob?.cancel()
            outputControl = null
            sendJob = null
            outputProgress = OutputProgressState()
        }
    }

    private suspend fun sendOfflineLinesPhoneHid(
        lines: List<String>,
        sentOffset: Int,
        totalLines: Int,
        speedLevel: Int,
        control: TextOutputControl,
        fastMode: Boolean = false
    ) {
        if (lines.isEmpty()) return
        val batchSize = if (fastMode) 4 else 1
        var idx = 0
        while (idx < lines.size) {
            control.checkpoint()
            if (control.cancelled) throw CancellationException("Output stopped")
            val end = minOf(idx + batchSize, lines.size)
            val chunk = lines.subList(idx, end).joinToString(separator = "\n", postfix = "\n")
            KeyboardRuntime.typeTextControlledSuspend(
                text = chunk,
                speed = speedLevel,
                control = control,
                unicodeMode = TypingEngine.MODE_GBK
            )
            control.onProgress?.invoke(sentOffset + end, totalLines)
            idx = end
            if (!fastMode && idx % 2 == 0) delay(60L)
        }
    }

    /** 离线脚本分批发送：空白终端模式走 450B 2-in-flight 零空等；传统记事本模式保持 200B 单批 + 60ms 喘息。 */
    private suspend fun sendOfflineLinesChunked(
        board: BoardBleManager,
        lines: List<String>,
        sentOffset: Int,
        totalLines: Int,
        control: TextOutputControl,
        maxBatchChars: Int = 200,
        maxLinesPerBatch: Int = 2,
        maxInFlight: Int = 1,
        interBatchDelayMs: Long = 60L
    ) {
        if (lines.isEmpty()) return
        if (board.supportsTextEscaped()) {
            val commands = mutableListOf<String>()
            val endLines = mutableListOf<Int>()
            val batchSb = StringBuilder(maxBatchChars + 64)
            var linesInBatch = 0
            for ((index, line) in lines.withIndex()) {
                val escaped = escapeForTextN(line) + "\\n"
                if (linesInBatch > 0 && (batchSb.length + escaped.length > maxBatchChars || linesInBatch >= maxLinesPerBatch)) {
                    commands += "TEXTN:$batchSb"
                    endLines += sentOffset + index
                    batchSb.setLength(0)
                    linesInBatch = 0
                }
                batchSb.append(escaped)
                linesInBatch++
            }
            if (batchSb.isNotEmpty()) {
                commands += "TEXTN:$batchSb"
                endLines += sentOffset + lines.size
            }
            board.streamCommandsPipelined(
                commands = commands,
                maxInFlight = maxInFlight,
                timeoutMs = 25_000L,
                interBatchDelayMs = interBatchDelayMs,
                isPaused = { control.paused },
                isCancelled = { control.cancelled },
                onPauseWait = { control.checkpoint() },
                onCommandAck = { completedIdx ->
                    control.onProgress?.invoke(endLines[completedIdx], totalLines)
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
                control.onProgress?.invoke(sentOffset + index + 1, totalLines)
                if ((index + 1) % 2 == 0) delay(50L)
            }
        }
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

        // 钩子 V3 极速通道：手机端 Raw Deflate 透明压缩 + 固件 HOOKB:<base64> 双键 16x16 零序和弦直出（千字约 0.7 秒）
        if (unicodeMode == TypingEngine.MODE_HOOK && board.supportsHookBinary()) {
            val frames = HookCodecV3.encodeTextToFrames(text)
            if (frames.isEmpty()) return
            val total = text.codePointCount(0, text.length)
            val hookCommands = frames.map { HookCodecV3.buildHookBCommand(it.body) }
            val hookProgress = frames.map { it.endCodePointCount }
            board.streamCommandsPipelined(
                commands = hookCommands,
                maxInFlight = if (speedLevel >= 4) 2 else 1,
                timeoutMs = 25_000L,
                isPaused = { control.paused },
                isCancelled = { control.cancelled },
                onPauseWait = { control.checkpoint() },
                onCommandAck = { completedIdx ->
                    control.onProgress?.invoke(hookProgress[completedIdx], total)
                }
            )
            return
        }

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
        val completedCallback = activeOnOutputCompleted
        activeOnOutputCompleted = null
        outputControl = null
        sendJob = null
        gbkProbeActive = false
        activeOutputIsOfflineDeploy = false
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
        completedCallback?.invoke(success)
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

    internal fun parseDebugReport(raw: String): DebugReportState {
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
