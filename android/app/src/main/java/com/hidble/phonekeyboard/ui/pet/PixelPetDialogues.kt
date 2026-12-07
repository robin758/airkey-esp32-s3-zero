package com.hidble.phonekeyboard.ui.pet

/**
 * 按宠物皮肤隔离的台词包（纯数据，零 Android 依赖）。
 */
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

    val SHINCHAN = PetDialoguePack(
        tapCycleLines = listOf(
            "大姐姐，摸脸之前要先请我吃小熊饼干哦～",
            "你再这样，人家会误会的啦～",
            "小姐，你喜欢吃青椒吗？",
            "请欣赏本人今天最有礼貌的那一面～",
            "夏听雨和 Gemini 用 ❤️ 做的哦～人家负责可爱！"
        ),
        sleepLine = "我在等漂亮大姐姐经过。你别挡住我啦！",
        dragLandLine = "请欣赏本人今天最有礼貌的那一面～",
        sendDoneLine = "发完啦！请欣赏本人今天最有礼貌的那一面～",
        clipboardReceivedLine = "收到电脑剪贴板啦～快收好！",
        connectedInstantLine = "瞬发就绪啦，0.2s 秒贴哦～",
        connectedReadyLine = "硬件连上啦～随时准备出发！",
        typingActiveLine = "哒哒哒～正在帮大姐姐打字哦！",
        typingPausedLine = "先歇会儿～点继续接着打！",
        aiBusyLine = "动感脑瓜正在努力润色中…",
        errorAlertLine = "有点小状况，点顶部看看啦！",
        usbUnmountedLine = "蓝牙连啦，数据线还没插电脑哦！",
        reconnectingLine = "正在努力找回开发板哦…",
        previewEasterEggLine = "夏听雨和 Gemini 用 ❤️ 做的哦～人家负责可爱！"
    )

    val ORANGE_CAT = PetDialoguePack(
        tapCycleLines = listOf(
            "喵～摸头前要先交小鱼干哦！",
            "你再这样 rua，本喵的毛都要炸啦～",
            "呼噜呼噜…今天也要高效干活喵～",
            "请欣赏本喵今天最优雅的甩尾～",
            "随时待命！点发送我就哒哒哒上阵喵～"
        ),
        sleepLine = "别吵本喵晒太阳啦，有活再叫我喵…",
        dragLandLine = "稳稳落地！看本喵优雅的尾巴～",
        sendDoneLine = "发完啦！奖励一条小鱼干喵！",
        clipboardReceivedLine = "叼来一条电脑剪贴板喵！",
        connectedInstantLine = "连上啦，瞬发粘贴就绪喵！",
        connectedReadyLine = "硬件已连接喵～",
        typingActiveLine = "双爪哒哒哒极速打字中喵…",
        typingPausedLine = "先暂停歇爪，点继续再打喵",
        aiBusyLine = "本喵正在开动小脑瓜润色…",
        errorAlertLine = "链路有提示，点顶部看看喵",
        usbUnmountedLine = "蓝牙连啦，USB 还没插电脑喵",
        reconnectingLine = "正在努力重连开发板喵…",
        previewEasterEggLine = "喵～摸头前要先交小鱼干哦！"
    )

    fun forSkin(skinId: String?): PetDialoguePack = when (skinId) {
        PetSkins.SKIN_ORANGE_CAT_ID -> ORANGE_CAT
        else -> SHINCHAN
    }

    /** 按文案长度动态计算气泡停留时长（2.2s–3.8s），确保长台词看得清 */
    fun bubbleDurationMs(text: String): Long =
        (2_000L + text.length * 65L).coerceIn(2_200L, 3_800L)
}
