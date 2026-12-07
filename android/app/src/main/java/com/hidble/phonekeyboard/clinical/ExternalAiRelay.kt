package com.hidble.phonekeyboard.clinical

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.hidble.phonekeyboard.PcClipboardStore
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
    val dismissedClipFingerprint: String? = null
)

/** 回程确认弹窗使用的结构化预览数据 */
data class ExternalAiReturnPreview(
    val relay: PendingExternalAiRelay,
    val rawReply: String,
    val cleanedPlainText: String,
    val parsedBlockMap: Map<String, String>,
    val blockKeyToTitle: Map<String, String>,
    val sourceLabel: String,
    val replyFingerprint: String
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
    private val MD_HEADING_PREFIX_REGEX = Regex("(?m)^[ \\t]*#{1,6}[ \\t]+")
    private val MD_QUOTE_PREFIX_REGEX = Regex("(?m)^[ \\t]*>[ \\t]?")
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
                val parsed = AiPolishClient.parseAdmissionJsonResult(rawReply, t.targets)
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

            is ExternalAiRelayTarget.QuickInput,
            is ExternalAiRelayTarget.SingleBlock -> {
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
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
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
            if (context !is Activity) {
                launcherIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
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
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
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
