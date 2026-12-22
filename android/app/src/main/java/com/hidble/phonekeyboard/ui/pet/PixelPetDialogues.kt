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
    private val packs: Map<String, PetDialoguePack> by lazy {
        val root = ResourceJsonLoader.loadObject("pet_dialogues.json")
        fun parse(o: JSONObject) = PetDialoguePack(
            tapCycleLines = o.getJSONArray("tapCycleLines").toStringList(),
            sleepLine = o.getString("sleepLine"),
            dragLandLine = o.getString("dragLandLine"),
            sendDoneLine = o.getString("sendDoneLine"),
            clipboardReceivedLine = o.getString("clipboardReceivedLine"),
            connectedInstantLine = o.getString("connectedInstantLine"),
            connectedReadyLine = o.getString("connectedReadyLine"),
            typingActiveLine = o.getString("typingActiveLine"),
            typingPausedLine = o.getString("typingPausedLine"),
            aiBusyLine = o.getString("aiBusyLine"),
            errorAlertLine = o.getString("errorAlertLine"),
            usbUnmountedLine = o.getString("usbUnmountedLine"),
            reconnectingLine = o.getString("reconnectingLine"),
            previewEasterEggLine = o.getString("previewEasterEggLine")
        )
        mapOf(
            PetSkins.SKIN_SHINCHAN_ID to parse(root.getJSONObject("shinchan")),
            PetSkins.SKIN_ORANGE_CAT_ID to parse(root.getJSONObject("orange_cat"))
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
