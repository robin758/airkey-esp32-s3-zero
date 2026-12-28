package com.hidble.phonekeyboard.clinical

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.util.AtomicFile
import com.hidble.phonekeyboard.PcClipboardStore
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.UUID

/** AI 运行方式：应用内 API 直连 vs 手机外部 AI App 接力 */
enum class AiExecutionMode(
    val id: String,
    val label: String,
    val desc: String
) {
    API("api", "API 直连", "应用内自动请求 DeepSeek 等接口，一步直出"),
    EXTERNAL_APP("external_app", "手机 AI 接力", "零 API，携病历上下文唤起 GPT / Gemini / DeepSeek / 豆包，复制或分享回填");

    companion object {
        fun fromId(raw: String?): AiExecutionMode =
            entries.firstOrNull { it.id == raw } ?: API
    }
}

/** 外部 AI 接力目标 App（含主流四款及通用选择/分享） */
enum class ExternalAiApp(
    val id: String,
    val label: String,
    val shortLabel: String,
    val packageName: String,
    val desc: String
) {
    CHATGPT("chatgpt", "ChatGPT", "GPT", "com.openai.chatgpt", "OpenAI ChatGPT 客户端"),
    GEMINI("gemini", "Gemini", "Gemini", "com.google.android.apps.bard", "Google Gemini 客户端"),
    DEEPSEEK("deepseek", "DeepSeek App", "DeepSeek", "com.deepseek.chat", "DeepSeek 官方客户端"),
    DOUBAO("doubao", "豆包", "豆包", "com.larus.nova", "字节跳动豆包客户端"),
    ASK_EVERY_TIME("ask", "每次选择", "选 AI", "", "每次点击弹出手机 AI 快捷选择面板"),
    SYSTEM_SHARE("system_share", "系统分享面板", "分享", "", "调用系统分享，支持 Claude / Kimi / 元宝等任意 App");

    val isConcreteApp: Boolean
        get() = packageName.isNotBlank()

    companion object {
        val DIRECT_APPS: List<ExternalAiApp> = listOf(CHATGPT, GEMINI, DEEPSEEK, DOUBAO)

        fun fromId(raw: String?): ExternalAiApp =
            entries.firstOrNull { it.id == raw } ?: CHATGPT
    }
}

/** 合并后的提示词载荷（供 API 直连与外部 AI App 接力共用，确保 9 大临床场景规则 100% 一致） */
data class AiPromptPayload(
    val systemPrompt: String,
    val userPrompt: String,
    val maxTokens: Int?,
    val expectJsonObject: Boolean
) {
    /** 合并为适合外部消费级 AI App 单输入框直接粘贴/分享发送的完整提示词 */
    fun toExternalSingleMessage(): String = buildString {
        val sys = systemPrompt.trim()
        if (sys.isNotEmpty()) {
            appendLine("【全局角色与书写要求】")
            appendLine(sys)
            appendLine()
        }
        append(userPrompt.trim())
        appendLine()
        appendLine()
        if (expectJsonObject) {
            append("【重要输出要求】请仅输出单个合法 JSON 代码块，不要附加任何开场白、说明文字或结束语，以便程序一键自动解析填回各病历分块。")
        } else {
            append("【重要输出要求】请仅直接输出最终纯文本病历正文，不要添加「好的」「以下是润色结果」等开场白、结束语或 Markdown 格式符号，以便复制后直接回填。")
        }
    }.trim()
}

/** 外部 AI 接力回填目标 */
sealed class ExternalAiRelayTarget {
    data class QuickInput(
        val backupText: String
    ) : ExternalAiRelayTarget()

    data class SingleBlock(
        val patientId: String,
        val blockId: String,
        val blockTitle: String,
        val startedUpdatedAtMs: Long,
        val originalDraft: String,
        val batchScopeTag: String? = null
    ) : ExternalAiRelayTarget()

    data class AdmissionSplit(
        val patientId: String,
        val templates: List<BlockTemplateNode>,
        val targets: List<AdmissionTargetBlock>,
        val overwriteExisting: Boolean
    ) : ExternalAiRelayTarget()

    data class FirstCourseGenerate(
        val patientId: String,
        val groupId: String,
        val groupTitle: String,
        val targets: List<CourseTargetBlock>,
        val fixedPrelimDx: String,
        val overwriteExisting: Boolean
    ) : ExternalAiRelayTarget()

    /** 日常病程一句话口述拆填 3 块（症状与体征 / 辅助检查 / 病情分析与诊疗计划） */
    data class DailyCourseSplit(
        val patientId: String,
        val groupId: String,
        val groupTitle: String,
        val targets: List<CourseTargetBlock>,
        val overwriteExisting: Boolean
    ) : ExternalAiRelayTarget()

    /** 多图 / 单图识图转文字与内容提取（支持记忆临床发起目标，回程一键追加到采集框 / 辅助检查 / 当前块 / 直发电脑） */
    data class VisionExtract(
        val imageCount: Int = 1,
        val imageIds: List<Long> = emptyList(),
        val preferredPatientId: String = "",
        val preferredBlockId: String = "",
        val preferredTargetKind: String = "",
        val preferredTargetLabel: String = ""
    ) : ExternalAiRelayTarget()
}

/** 正在等待外部 AI 回复的挂起接力任务 */
data class PendingExternalAiRelay(
    val id: String = UUID.randomUUID().toString(),
    val createdAtMs: Long = System.currentTimeMillis(),
    val targetApp: ExternalAiApp,
    val targetAppLabel: String,
    val sceneLabel: String,
    val promptText: String,
    val promptFingerprint: String,
    val expectJsonBlocks: Boolean,
    val target: ExternalAiRelayTarget,
    val dismissedClipFingerprint: String? = null,
    val attachedImageIds: List<Long> = emptyList()
)

/** 回程确认弹窗使用的结构化预览数据 */
data class ExternalAiReturnPreview(
    val relay: PendingExternalAiRelay,
    val rawReply: String,
    val cleanedPlainText: String,
    val parsedBlockMap: Map<String, String>,
    val blockKeyToTitle: Map<String, String>,
    val sourceLabel: String,
    val replyFingerprint: String,
    val explicitEmptyKeys: Set<String> = emptySet()
)

/** 用户在快捷接力面板中可做出的单次派发选择 */
sealed class ExternalAiDispatchChoice {
    data object UseConfiguredApi : ExternalAiDispatchChoice()
    data class UseExternalApp(val app: ExternalAiApp) : ExternalAiDispatchChoice()
    data object CopyPromptOnly : ExternalAiDispatchChoice()
}

/** 唤起外部 AI App 的结果 */
sealed class ExternalAiLaunchResult {
    data class LaunchedViaShare(val appLabel: String) : ExternalAiLaunchResult()
    data class LaunchedViaAppMain(val appLabel: String) : ExternalAiLaunchResult()
    data class OpenedSystemChooser(val fallbackFromAppLabel: String? = null) : ExternalAiLaunchResult()
    data object CopiedOnly : ExternalAiLaunchResult()
    data class ClipboardFailed(val reason: String) : ExternalAiLaunchResult()
}

/** 外部 AI 接力纯逻辑与 Android Intent 唤起工具 */
object ExternalAiRelayHelper {

    const val AUTO_DETECT_MAX_AGE_MS: Long = 30 * 60 * 1000L

    private val OUTER_FENCE_REGEX = Regex("(?s)^```[a-zA-Z0-9_-]*[ \\t]*\\n(.*?)\\n```$")
    private val SINGLE_FENCE_REGEX = Regex("(?s)```[a-zA-Z0-9_-]*[ \\t]*\\n(.*?)\\n```")
    private val MD_HEADING_PREFIX_REGEX = Regex("(?m)^[ \\t]*#{1,6}[ \\t]+")
    // 仅剥离典型 Markdown 引用前缀，保留行首临床数值阈值（如 >38.5℃、> 140/90 mmHg、>= 38℃）
    private val MD_QUOTE_PREFIX_REGEX = Regex("(?m)^[ \\t]*>[ \\t]+(?![0-9=±+\\-.])")
    private val EXCESS_BLANK_LINES_REGEX = Regex("\\n{3,}")

    /** 归一化文本 SHA-256 指纹，用于精准区分「刚发出的提示词」与「外部 AI 新回复」 */
    fun computeTextFingerprint(text: String): String {
        val normalized = text.replace("\r\n", "\n").trim()
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(normalized.toByteArray(Charsets.UTF_8))
        return buildString(digest.size * 2) {
            digest.forEach { b ->
                val v = b.toInt() and 0xFF
                append("0123456789abcdef"[v ushr 4])
                append("0123456789abcdef"[v and 0x0F])
            }
        }
    }

    /**
     * 清洗外部消费级 AI App（ChatGPT / Gemini / DeepSeek / 豆包）复制回来的纯文本：
     * - 剥离 <think>...</think> 思维链；
     * - 解包整段外层 Markdown 代码块围栏（如 ```text ... ```）；
     * - 去掉 ** 加粗与行首 # 标题符号（绝不误删临床模板占位符 ___）；
     * - 保留全部医疗数值、标点与自然换行。
     */
    fun cleanExternalPlainReply(raw: String): String {
        var text = AiPolishClient.stripThinkingTags(raw)
            .replace("\r\n", "\n")
            .trim()
        if (text.isEmpty()) return ""

        val fenced = OUTER_FENCE_REGEX.matchEntire(text)
        if (fenced != null) {
            val inner = fenced.groupValues[1].trim()
            if (!inner.contains("```")) {
                text = inner
            }
        } else {
            // 消费级 AI 常在代码块前后附带简短开场白/结语（如「好的，以下是润色结果：」），单块围栏且外围极短时自动解包
            val allFences = SINGLE_FENCE_REGEX.findAll(text).toList()
            if (allFences.size == 1) {
                val match = allFences.first()
                val inner = match.groupValues[1].trim()
                val before = text.substring(0, match.range.first).trim()
                val after = text.substring(match.range.last + 1).trim()
                if (inner.isNotEmpty() && !inner.contains("```") && (before.length + after.length) <= 64) {
                    text = inner
                }
            }
        }

        text = text.replace("**", "")
        text = MD_HEADING_PREFIX_REGEX.replace(text, "")
        text = MD_QUOTE_PREFIX_REGEX.replace(text, "")
        text = EXCESS_BLANK_LINES_REGEX.replace(text, "\n\n")
        return text.trim()
    }

    /** 判断切回前台时读取到的剪贴板文本是否应当自动弹出「回填预览」 */
    fun shouldAutoPromptClipboardReply(
        relay: PendingExternalAiRelay,
        clipboardText: String,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (nowMs - relay.createdAtMs > AUTO_DETECT_MAX_AGE_MS) return false
        val trimmed = clipboardText.trim()
        if (trimmed.isEmpty()) return false
        val fp = computeTextFingerprint(trimmed)
        if (fp == relay.promptFingerprint) return false
        if (relay.dismissedClipFingerprint != null && fp == relay.dismissedClipFingerprint) return false
        return true
    }

    /** 根据挂起任务类型构建回程预览（自动区分纯文本与 JSON 多块解析） */
    fun buildReturnPreview(
        relay: PendingExternalAiRelay,
        rawReply: String,
        sourceLabel: String
    ): ExternalAiReturnPreview {
        val fp = computeTextFingerprint(rawReply)
        return when (val t = relay.target) {
            is ExternalAiRelayTarget.AdmissionSplit -> {
                val parsed = AiPolishClient.parseAdmissionJsonResultDetailed(rawReply, t.targets)
                val titleMap = t.targets.associate { it.sectionKey to it.title }
                ExternalAiReturnPreview(
                    relay = relay,
                    rawReply = rawReply,
                    cleanedPlainText = cleanExternalPlainReply(rawReply),
                    parsedBlockMap = parsed.values,
                    blockKeyToTitle = titleMap,
                    sourceLabel = sourceLabel,
                    replyFingerprint = fp,
                    explicitEmptyKeys = parsed.explicitEmptyKeys
                )
            }

            is ExternalAiRelayTarget.FirstCourseGenerate -> {
                val parsed = AiPolishClient.parseFirstCourseJsonResult(rawReply, t.targets, t.fixedPrelimDx)
                val titleMap = buildMap {
                    t.targets.forEach { put(it.sectionKey, it.title) }
                    put(SectionKeys.PRELIM_DX, "初步诊断")
                }
                ExternalAiReturnPreview(
                    relay = relay,
                    rawReply = rawReply,
                    cleanedPlainText = cleanExternalPlainReply(rawReply),
                    parsedBlockMap = parsed,
                    blockKeyToTitle = titleMap,
                    sourceLabel = sourceLabel,
                    replyFingerprint = fp
                )
            }

            is ExternalAiRelayTarget.DailyCourseSplit -> {
                val parsed = AiPolishClient.parseDailyCourseJsonResult(rawReply, t.targets)
                val titleMap = t.targets.associate { it.sectionKey to it.title }
                ExternalAiReturnPreview(
                    relay = relay,
                    rawReply = rawReply,
                    cleanedPlainText = cleanExternalPlainReply(rawReply),
                    parsedBlockMap = parsed,
                    blockKeyToTitle = titleMap,
                    sourceLabel = sourceLabel,
                    replyFingerprint = fp
                )
            }

            is ExternalAiRelayTarget.SingleBlock -> {
                val plain = cleanExternalPlainReply(rawReply)
                val finalPlain = if (t.blockTitle.contains("初步诊断")) {
                    AiResultParser.cleanPrelimDxOutput(plain)
                } else {
                    plain
                }
                ExternalAiReturnPreview(
                    relay = relay,
                    rawReply = rawReply,
                    cleanedPlainText = finalPlain,
                    parsedBlockMap = emptyMap(),
                    blockKeyToTitle = emptyMap(),
                    sourceLabel = sourceLabel,
                    replyFingerprint = fp
                )
            }

            is ExternalAiRelayTarget.QuickInput,
            is ExternalAiRelayTarget.VisionExtract -> {
                ExternalAiReturnPreview(
                    relay = relay,
                    rawReply = rawReply,
                    cleanedPlainText = cleanExternalPlainReply(rawReply),
                    parsedBlockMap = emptyMap(),
                    blockKeyToTitle = emptyMap(),
                    sourceLabel = sourceLabel,
                    replyFingerprint = fp
                )
            }
        }
    }

    fun isAppInstalled(context: Context, app: ExternalAiApp): Boolean {
        if (!app.isConcreteApp) return true
        val pm = context.packageManager
        val pkg = app.packageName
        if (runCatching { pm.getLaunchIntentForPackage(pkg) }.getOrNull() != null) {
            return true
        }
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkg, 0)
            }
            true
        }.getOrDefault(false)
    }

    fun installedStates(context: Context): Map<ExternalAiApp, Boolean> =
        ExternalAiApp.DIRECT_APPS.associateWith { isAppInstalled(context, it) }

    /**
     * 执行外部 AI App 接力唤起：
     * 1. 始终先写入手机剪贴板作为 100% 兜底；
     * 2. 若目标为具体 App 且已安装：优先尝试包定向 ACTION_SEND 预填（按开关），不支持或异常时自动平滑降级为打开 App 主界面；
     * 3. 若未安装或选了系统分享：弹出系统文本分享面板。
     */
    fun launchExternalApp(
        context: Context,
        app: ExternalAiApp,
        promptText: String,
        preferShareIntent: Boolean,
        copyOnly: Boolean = false
    ): ExternalAiLaunchResult {
        val copied = PcClipboardStore.copyToSystemClipboard(context, promptText)
        if (!copied) {
            return ExternalAiLaunchResult.ClipboardFailed("写入剪贴板失败，请重试")
        }
        if (copyOnly) {
            return ExternalAiLaunchResult.CopiedOnly
        }
        if (app == ExternalAiApp.SYSTEM_SHARE || !app.isConcreteApp) {
            return launchSystemChooser(context, promptText, fallbackFromAppLabel = null)
        }

        val pm = context.packageManager
        val pkg = app.packageName
        if (!isAppInstalled(context, app)) {
            return launchSystemChooser(context, promptText, fallbackFromAppLabel = app.label)
        }

        if (preferShareIntent) {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, promptText)
                setPackage(pkg)
                // 始终在新任务栈打开外部 AI App，避免将其压入 Airkey 自身任务栈导致返回/分享错乱
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val matches = querySendActivities(pm, sendIntent)
            if (matches.isNotEmpty()) {
                val launched = runCatching {
                    context.startActivity(sendIntent)
                    true
                }.getOrDefault(false)
                if (launched) {
                    return ExternalAiLaunchResult.LaunchedViaShare(app.label)
                }
            }
        }

        val launcherIntent = runCatching { pm.getLaunchIntentForPackage(pkg) }.getOrNull()
        if (launcherIntent != null) {
            launcherIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val launched = runCatching {
                context.startActivity(launcherIntent)
                true
            }.getOrDefault(false)
            if (launched) {
                return ExternalAiLaunchResult.LaunchedViaAppMain(app.label)
            }
        }

        return launchSystemChooser(context, promptText, fallbackFromAppLabel = app.label)
    }

    /**
     * 携带 1..N 张收件箱图片 + 识图提示词唤起手机外部 AI App：
     * 1. 提示词始终先写入手机剪贴板作为 100% 兜底（部分 AI App 接收分享图片时会忽略 EXTRA_TEXT，直接粘贴即可）；
     * 2. 通过 FileProvider 授予只读临时权限，优先按目标包定向发起 ACTION_SEND / ACTION_SEND_MULTIPLE；
     * 3. 若目标 App 未安装或未声明多图分享入口，自动平滑拉起系统图片分享面板。
     */
    fun launchExternalAppWithImages(
        context: Context,
        app: ExternalAiApp,
        imageItems: List<com.hidble.phonekeyboard.ReceivedClipboardItem>,
        promptText: String,
        copyOnly: Boolean = false
    ): ExternalAiLaunchResult {
        val cleanPrompt = promptText.trim()
        if (cleanPrompt.isNotEmpty()) {
            val copied = PcClipboardStore.copyToSystemClipboard(context, cleanPrompt)
            if (!copied) {
                return ExternalAiLaunchResult.ClipboardFailed("写入提示词到剪贴板失败，请重试")
            }
        }
        if (copyOnly) {
            return ExternalAiLaunchResult.CopiedOnly
        }
        val uris = ArrayList<android.net.Uri>(imageItems.size)
        imageItems.forEach { item ->
            com.hidble.phonekeyboard.ClipboardImageHelper.getContentUri(context, item)?.let { uris.add(it) }
        }
        if (uris.isEmpty()) {
            return ExternalAiLaunchResult.ClipboardFailed("未找到可分享的图片文件")
        }

        if (app == ExternalAiApp.SYSTEM_SHARE || !app.isConcreteApp || !isAppInstalled(context, app)) {
            val base = com.hidble.phonekeyboard.ClipboardImageHelper.buildImageShareIntent(
                uris = uris,
                extraText = cleanPrompt.ifEmpty { null },
                targetPackage = null
            )
            val chooser = Intent.createChooser(
                base,
                if (uris.size == 1) "选择手机 AI App 识图" else "选择手机 AI App 识别 ${uris.size} 张图片"
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val ok = runCatching { context.startActivity(chooser); true }.getOrDefault(false)
            return if (ok) {
                ExternalAiLaunchResult.OpenedSystemChooser(
                    fallbackFromAppLabel = if (app.isConcreteApp && !isAppInstalled(context, app)) app.label else null
                )
            } else {
                ExternalAiLaunchResult.CopiedOnly
            }
        }

        val pm = context.packageManager
        val pkg = app.packageName
        val directIntent = com.hidble.phonekeyboard.ClipboardImageHelper.buildImageShareIntent(
            uris = uris,
            extraText = cleanPrompt.ifEmpty { null },
            targetPackage = pkg
        )
        if (querySendActivities(pm, directIntent).isNotEmpty()) {
            uris.forEach { uri ->
                runCatching {
                    context.grantUriPermission(pkg, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            val launched = runCatching {
                context.startActivity(directIntent)
                true
            }.getOrDefault(false)
            if (launched) {
                return ExternalAiLaunchResult.LaunchedViaShare(app.label)
            }
        }

        // 目标 App 未声明对应单图/多图 SEND 过滤器时，平滑降级至系统分享面板（已携带全部图片与提示词）
        val fallbackBase = com.hidble.phonekeyboard.ClipboardImageHelper.buildImageShareIntent(
            uris = uris,
            extraText = cleanPrompt.ifEmpty { null },
            targetPackage = null
        )
        val chooser = Intent.createChooser(
            fallbackBase,
            if (uris.size == 1) "选择手机 AI App 识图" else "选择手机 AI App 识别 ${uris.size} 张图片"
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooserOk = runCatching { context.startActivity(chooser); true }.getOrDefault(false)
        return if (chooserOk) {
            ExternalAiLaunchResult.OpenedSystemChooser(fallbackFromAppLabel = app.label)
        } else {
            ExternalAiLaunchResult.CopiedOnly
        }
    }

    private fun launchSystemChooser(
        context: Context,
        promptText: String,
        fallbackFromAppLabel: String?
    ): ExternalAiLaunchResult {
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, promptText)
        }
        val chooser = Intent.createChooser(baseIntent, "选择手机 AI App 接力").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
        return if (launched) {
            ExternalAiLaunchResult.OpenedSystemChooser(fallbackFromAppLabel)
        } else {
            ExternalAiLaunchResult.CopiedOnly
        }
    }

    private fun querySendActivities(pm: PackageManager, intent: Intent) =
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
        }.getOrDefault(emptyList())
}

/**
 * 挂起外部 AI 接力任务的轻量本地原子持久化：
 * 避免国产 ROM 切去 ChatGPT / Gemini / DeepSeek / 豆包时在后台回收 Airkey 进程导致接力上下文与 JSON 拆块协议丢失。
 */
object ExternalAiRelayPersistence {
    private const val FILE_NAME = "airkey_pending_relay_v1.json"
    private val lock = Any()
    private var writeGeneration = 0L
    private val ioExecutor = com.hidble.phonekeyboard.AtomicTextFileIo.newSingleIoExecutor("airkey-relay-io")

    fun save(context: Context, relay: PendingExternalAiRelay) {
        val app = context.applicationContext
        val json = runCatching { serialize(relay) }.getOrNull() ?: return
        val gen = synchronized(lock) { ++writeGeneration }
        ioExecutor.execute {
            if (synchronized(lock) { gen < writeGeneration }) return@execute
            runCatching { com.hidble.phonekeyboard.AtomicTextFileIo.writeUtf8(File(app.filesDir, FILE_NAME), json) }
        }
    }

    fun clear(context: Context) {
        val app = context.applicationContext
        val gen = synchronized(lock) { ++writeGeneration }
        ioExecutor.execute {
            if (synchronized(lock) { gen < writeGeneration }) return@execute
            runCatching { AtomicFile(File(app.filesDir, FILE_NAME)).delete() }
        }
    }

    /** 退后台/退出前等待单线程落盘队列刷完，保证切往外部 AI App 前接力上下文已安全落盘 */
    fun flushSync(timeoutMs: Long = 1000L) =
        com.hidble.phonekeyboard.AtomicTextFileIo.flush(ioExecutor, timeoutMs)

    fun loadValid(context: Context, nowMs: Long = System.currentTimeMillis()): PendingExternalAiRelay? {
        flushSync()
        val file = File(context.applicationContext.filesDir, FILE_NAME)
        val raw = runCatching { com.hidble.phonekeyboard.AtomicTextFileIo.readUtf8(file) }.getOrNull() ?: return null
        val parsed = runCatching { deserialize(raw) }.getOrNull()
        if (parsed == null || nowMs - parsed.createdAtMs > ExternalAiRelayHelper.AUTO_DETECT_MAX_AGE_MS) {
            clear(context)
            return null
        }
        return parsed
    }

    internal fun serialize(relay: PendingExternalAiRelay): String {
        val root = JSONObject().apply {
            put("id", relay.id)
            put("createdAtMs", relay.createdAtMs)
            put("targetAppId", relay.targetApp.id)
            put("targetAppLabel", relay.targetAppLabel)
            put("sceneLabel", relay.sceneLabel)
            put("promptText", relay.promptText)
            put("promptFingerprint", relay.promptFingerprint)
            put("expectJsonBlocks", relay.expectJsonBlocks)
            if (relay.dismissedClipFingerprint != null) {
                put("dismissedClipFingerprint", relay.dismissedClipFingerprint)
            }
            if (relay.attachedImageIds.isNotEmpty()) {
                put("attachedImageIds", JSONArray(relay.attachedImageIds))
            }
            val tObj = JSONObject()
            when (val t = relay.target) {
                is ExternalAiRelayTarget.QuickInput -> {
                    tObj.put("type", "quick")
                    tObj.put("backupText", t.backupText)
                }
                is ExternalAiRelayTarget.SingleBlock -> {
                    tObj.put("type", "single")
                    tObj.put("patientId", t.patientId)
                    tObj.put("blockId", t.blockId)
                    tObj.put("blockTitle", t.blockTitle)
                    tObj.put("startedUpdatedAtMs", t.startedUpdatedAtMs)
                    tObj.put("originalDraft", t.originalDraft)
                    if (t.batchScopeTag != null) tObj.put("batchScopeTag", t.batchScopeTag)
                }
                is ExternalAiRelayTarget.AdmissionSplit -> {
                    tObj.put("type", "admission")
                    tObj.put("patientId", t.patientId)
                    tObj.put("overwriteExisting", t.overwriteExisting)
                    tObj.put("templates", JSONArray().apply {
                        t.templates.forEach { tpl ->
                            put(JSONObject().apply {
                                put("id", tpl.id)
                                put("title", tpl.title)
                                put("stage", tpl.stage.id)
                                put("sectionKey", tpl.sectionKey)
                                put("promptText", tpl.promptText)
                                put("prefillContent", tpl.prefillContent)
                                put("aiSceneMode", tpl.aiSceneMode)
                                put("aiContextFlags", JSONArray(tpl.aiContextFlags))
                            })
                        }
                    })
                    tObj.put("targets", JSONArray().apply {
                        t.targets.forEach { at ->
                            put(JSONObject().apply {
                                put("sectionKey", at.sectionKey)
                                put("title", at.title)
                                put("templateHint", at.templateHint)
                                put("isTemplateStandardized", at.isTemplateStandardized)
                            })
                        }
                    })
                }
                is ExternalAiRelayTarget.FirstCourseGenerate -> {
                    tObj.put("type", "first_course")
                    tObj.put("patientId", t.patientId)
                    tObj.put("groupId", t.groupId)
                    tObj.put("groupTitle", t.groupTitle)
                    tObj.put("fixedPrelimDx", t.fixedPrelimDx)
                    tObj.put("overwriteExisting", t.overwriteExisting)
                    tObj.put("targets", JSONArray().apply {
                        t.targets.forEach { ct ->
                            put(JSONObject().apply {
                                put("sectionKey", ct.sectionKey)
                                put("title", ct.title)
                                put("templateHint", ct.templateHint)
                            })
                        }
                    })
                }
                is ExternalAiRelayTarget.DailyCourseSplit -> {
                    tObj.put("type", "daily_course")
                    tObj.put("patientId", t.patientId)
                    tObj.put("groupId", t.groupId)
                    tObj.put("groupTitle", t.groupTitle)
                    tObj.put("overwriteExisting", t.overwriteExisting)
                    tObj.put("targets", JSONArray().apply {
                        t.targets.forEach { ct ->
                            put(JSONObject().apply {
                                put("sectionKey", ct.sectionKey)
                                put("title", ct.title)
                                put("templateHint", ct.templateHint)
                            })
                        }
                    })
                }
                is ExternalAiRelayTarget.VisionExtract -> {
                    tObj.put("type", "vision")
                    tObj.put("imageCount", t.imageCount)
                    tObj.put("imageIds", JSONArray(t.imageIds))
                    if (t.preferredPatientId.isNotBlank()) tObj.put("preferredPatientId", t.preferredPatientId)
                    if (t.preferredBlockId.isNotBlank()) tObj.put("preferredBlockId", t.preferredBlockId)
                    if (t.preferredTargetKind.isNotBlank()) tObj.put("preferredTargetKind", t.preferredTargetKind)
                    if (t.preferredTargetLabel.isNotBlank()) tObj.put("preferredTargetLabel", t.preferredTargetLabel)
                }
            }
            put("target", tObj)
        }
        return root.toString()
    }

    internal fun deserialize(raw: String): PendingExternalAiRelay? {
        val root = JSONObject(raw)
        val tObj = root.optJSONObject("target") ?: return null
        val target: ExternalAiRelayTarget = when (tObj.optString("type")) {
            "quick" -> ExternalAiRelayTarget.QuickInput(
                backupText = tObj.optString("backupText", "")
            )
            "single" -> ExternalAiRelayTarget.SingleBlock(
                patientId = tObj.optString("patientId", ""),
                blockId = tObj.optString("blockId", ""),
                blockTitle = tObj.optString("blockTitle", ""),
                startedUpdatedAtMs = tObj.optLong("startedUpdatedAtMs", -1L),
                originalDraft = tObj.optString("originalDraft", ""),
                batchScopeTag = if (tObj.has("batchScopeTag") && !tObj.isNull("batchScopeTag")) {
                    tObj.optString("batchScopeTag")
                } else null
            )
            "admission" -> {
                val tplArr = tObj.optJSONArray("templates") ?: JSONArray()
                val templates = buildList {
                    for (i in 0 until tplArr.length()) {
                        val o = tplArr.optJSONObject(i) ?: continue
                        val flagArr = o.optJSONArray("aiContextFlags")
                        val flags = buildList {
                            if (flagArr != null) {
                                for (j in 0 until flagArr.length()) {
                                    val f = flagArr.optString(j).trim()
                                    if (f.isNotEmpty()) add(f)
                                }
                            }
                        }
                        add(
                            BlockTemplateNode(
                                id = o.optString("id"),
                                title = o.optString("title"),
                                stage = RecordStage.fromId(o.optString("stage")),
                                sectionKey = o.optString("sectionKey"),
                                promptText = o.optString("promptText"),
                                prefillContent = o.optBoolean("prefillContent", false),
                                aiSceneMode = o.optString("aiSceneMode", AiSceneModes.AUTO),
                                aiContextFlags = flags
                            )
                        )
                    }
                }
                val tgtArr = tObj.optJSONArray("targets") ?: JSONArray()
                val targets = buildList {
                    for (i in 0 until tgtArr.length()) {
                        val o = tgtArr.optJSONObject(i) ?: continue
                        add(
                            AdmissionTargetBlock(
                                sectionKey = o.optString("sectionKey"),
                                title = o.optString("title"),
                                templateHint = o.optString("templateHint"),
                                isTemplateStandardized = o.optBoolean("isTemplateStandardized", false)
                            )
                        )
                    }
                }
                ExternalAiRelayTarget.AdmissionSplit(
                    patientId = tObj.optString("patientId"),
                    templates = templates,
                    targets = targets,
                    overwriteExisting = tObj.optBoolean("overwriteExisting", false)
                )
            }
            "first_course" -> {
                val tgtArr = tObj.optJSONArray("targets") ?: JSONArray()
                val targets = buildList {
                    for (i in 0 until tgtArr.length()) {
                        val o = tgtArr.optJSONObject(i) ?: continue
                        add(
                            CourseTargetBlock(
                                sectionKey = o.optString("sectionKey"),
                                title = o.optString("title"),
                                templateHint = o.optString("templateHint")
                            )
                        )
                    }
                }
                ExternalAiRelayTarget.FirstCourseGenerate(
                    patientId = tObj.optString("patientId"),
                    groupId = tObj.optString("groupId"),
                    groupTitle = tObj.optString("groupTitle"),
                    targets = targets,
                    fixedPrelimDx = tObj.optString("fixedPrelimDx"),
                    overwriteExisting = tObj.optBoolean("overwriteExisting", false)
                )
            }
            "daily_course" -> {
                val tgtArr = tObj.optJSONArray("targets") ?: JSONArray()
                val targets = buildList {
                    for (i in 0 until tgtArr.length()) {
                        val o = tgtArr.optJSONObject(i) ?: continue
                        add(
                            CourseTargetBlock(
                                sectionKey = o.optString("sectionKey"),
                                title = o.optString("title"),
                                templateHint = o.optString("templateHint")
                            )
                        )
                    }
                }
                ExternalAiRelayTarget.DailyCourseSplit(
                    patientId = tObj.optString("patientId"),
                    groupId = tObj.optString("groupId"),
                    groupTitle = tObj.optString("groupTitle"),
                    targets = targets,
                    overwriteExisting = tObj.optBoolean("overwriteExisting", true)
                )
            }
            "vision" -> {
                val idArr = tObj.optJSONArray("imageIds")
                val ids = buildList {
                    if (idArr != null) {
                        for (i in 0 until idArr.length()) {
                            val v = idArr.optLong(i, -1L)
                            if (v > 0L) add(v)
                        }
                    }
                }
                ExternalAiRelayTarget.VisionExtract(
                    imageCount = tObj.optInt("imageCount", ids.size.coerceAtLeast(1)).coerceAtLeast(1),
                    imageIds = ids,
                    preferredPatientId = tObj.optString("preferredPatientId", ""),
                    preferredBlockId = tObj.optString("preferredBlockId", ""),
                    preferredTargetKind = tObj.optString("preferredTargetKind", ""),
                    preferredTargetLabel = tObj.optString("preferredTargetLabel", "")
                )
            }
            else -> return null
        }
        val attachedIdArr = root.optJSONArray("attachedImageIds")
        val attachedIds = buildList {
            if (attachedIdArr != null) {
                for (i in 0 until attachedIdArr.length()) {
                    val v = attachedIdArr.optLong(i, -1L)
                    if (v > 0L) add(v)
                }
            }
        }
        return PendingExternalAiRelay(
            id = root.optString("id", UUID.randomUUID().toString()),
            createdAtMs = root.optLong("createdAtMs", 0L),
            targetApp = ExternalAiApp.fromId(root.optString("targetAppId")),
            targetAppLabel = root.optString("targetAppLabel", "手机 AI"),
            sceneLabel = root.optString("sceneLabel", "AI 接力"),
            promptText = root.optString("promptText", ""),
            promptFingerprint = root.optString("promptFingerprint", ""),
            expectJsonBlocks = root.optBoolean("expectJsonBlocks", false),
            target = target,
            dismissedClipFingerprint = if (root.has("dismissedClipFingerprint") && !root.isNull("dismissedClipFingerprint")) {
                root.optString("dismissedClipFingerprint")
            } else null,
            attachedImageIds = attachedIds
        )
    }
}
