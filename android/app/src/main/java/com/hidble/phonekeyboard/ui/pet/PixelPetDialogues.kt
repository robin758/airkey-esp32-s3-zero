package com.hidble.phonekeyboard.ui.pet

import com.hidble.phonekeyboard.ResourceJsonLoader
import com.hidble.phonekeyboard.ResourceJsonLoader.toStringList
import org.json.JSONObject

/** 按宠物皮肤隔离的台词包（纯数据，零 Android 依赖）。 */
data class PetDialoguePack(
    val tapCycleLines: List<String>,
    val sleepLine: String,
    val dragLandLine: String,
    val sendDoneLine: String,
    val clipboardReceivedLine: String,
    val connectedInstantLine: String,
    val connectedReadyLine: String,
    val typingActiveLine: String,
    val typingPausedLine: String,
    val aiBusyLine: String,
    val errorAlertLine: String,
    val usbUnmountedLine: String,
    val reconnectingLine: String,
    val previewEasterEggLine: String
)

object PixelPetDialogues {
    private val fallbackPack = PetDialoguePack(
        tapCycleLines = listOf("Airkey 已就绪~"),
        sleepLine = "待机休眠中…",
        dragLandLine = "落地啦！",
        sendDoneLine = "发送完成！",
        clipboardReceivedLine = "收到电脑剪贴板！",
        connectedInstantLine = "瞬发粘贴已就绪！",
        connectedReadyLine = "开发板已连接！",
        typingActiveLine = "正在输入中…",
        typingPausedLine = "已暂停输出",
        aiBusyLine = "AI 处理中…",
        errorAlertLine = "注意查看提示哦",
        usbUnmountedLine = "请检查 USB 数据线",
        reconnectingLine = "正在重连…",
        previewEasterEggLine = "点击试试看~"
    )

    private val packs: Map<String, PetDialoguePack> by lazy {
        val root = ResourceJsonLoader.loadObjectOrNull("pet_dialogues.json")
            ?: return@lazy mapOf(
                PetSkins.SKIN_SHINCHAN_ID to fallbackPack,
                PetSkins.SKIN_ORANGE_CAT_ID to fallbackPack
            )
        fun parse(o: JSONObject?): PetDialoguePack {
            if (o == null) return fallbackPack
            val lines = o.optJSONArray("tapCycleLines")?.toStringList()?.filter { it.isNotBlank() }
                ?.takeIf { it.isNotEmpty() } ?: fallbackPack.tapCycleLines
            return PetDialoguePack(
                tapCycleLines = lines,
                sleepLine = o.optString("sleepLine", fallbackPack.sleepLine),
                dragLandLine = o.optString("dragLandLine", fallbackPack.dragLandLine),
                sendDoneLine = o.optString("sendDoneLine", fallbackPack.sendDoneLine),
                clipboardReceivedLine = o.optString("clipboardReceivedLine", fallbackPack.clipboardReceivedLine),
                connectedInstantLine = o.optString("connectedInstantLine", fallbackPack.connectedInstantLine),
                connectedReadyLine = o.optString("connectedReadyLine", fallbackPack.connectedReadyLine),
                typingActiveLine = o.optString("typingActiveLine", fallbackPack.typingActiveLine),
                typingPausedLine = o.optString("typingPausedLine", fallbackPack.typingPausedLine),
                aiBusyLine = o.optString("aiBusyLine", fallbackPack.aiBusyLine),
                errorAlertLine = o.optString("errorAlertLine", fallbackPack.errorAlertLine),
                usbUnmountedLine = o.optString("usbUnmountedLine", fallbackPack.usbUnmountedLine),
                reconnectingLine = o.optString("reconnectingLine", fallbackPack.reconnectingLine),
                previewEasterEggLine = o.optString("previewEasterEggLine", fallbackPack.previewEasterEggLine)
            )
        }
        mapOf(
            PetSkins.SKIN_SHINCHAN_ID to parse(root.optJSONObject("shinchan")),
            PetSkins.SKIN_ORANGE_CAT_ID to parse(root.optJSONObject("orange_cat"))
        )
    }

    val SHINCHAN: PetDialoguePack get() = packs.getValue(PetSkins.SKIN_SHINCHAN_ID)
    val ORANGE_CAT: PetDialoguePack get() = packs.getValue(PetSkins.SKIN_ORANGE_CAT_ID)

    fun forSkin(skinId: String?): PetDialoguePack =
        packs[skinId] ?: SHINCHAN

    /** 按文案长度动态计算气泡停留时长（2.2s–3.8s），确保长台词看得清 */
    fun bubbleDurationMs(text: String): Long =
        (2_000L + text.length * 65L).coerceIn(2_200L, 3_800L)
}
