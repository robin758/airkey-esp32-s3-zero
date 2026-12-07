package com.hidble.phonekeyboard.ui.pet

/**
 * 底部像素宠物状态（与 4 列 × 8 行精灵图行号一一对应）。
 */
enum class PetMood(
    val row: Int,
    val frameCount: Int,
    val frameDurationMs: Long
) {
    IDLE(row = 0, frameCount = 4, frameDurationMs = 280L),
    WALK(row = 1, frameCount = 4, frameDurationMs = 140L),
    TYPING(row = 2, frameCount = 4, frameDurationMs = 100L),
    THINKING(row = 3, frameCount = 4, frameDurationMs = 170L),
    HAPPY(row = 4, frameCount = 4, frameDurationMs = 125L),
    SLEEP(row = 5, frameCount = 4, frameDurationMs = 460L),
    ALERT(row = 6, frameCount = 4, frameDurationMs = 170L),
    DRAGGED(row = 7, frameCount = 4, frameDurationMs = 125L)
}

/**
 * 像素宠物行为模式（持久化至 PcClipboardStore）。
 */
enum class PetMotionMode(
    val code: Int,
    val label: String,
    val description: String
) {
    ROAM(
        code = 0,
        label = "漫步互动",
        description = "在底部导航栏上沿自由散步、联动状态，支持轻点与拖拽"
    ),
    QUIET(
        code = 1,
        label = "安静停靠",
        description = "安静停在导航栏上沿，保留状态反应、轻点与拖拽"
    );

    companion object {
        fun fromCode(code: Int): PetMotionMode =
            entries.firstOrNull { it.code == code } ?: ROAM
    }
}

/**
 * 精灵图皮肤元信息（支持不同单帧分辨率与精确脚底落脚补偿）。
 */
data class PetSkinSpec(
    val id: String,
    val name: String,
    val shortLabel: String,
    val subtitle: String,
    val assetPath: String,
    val frameWidthPx: Int = 32,
    val frameHeightPx: Int = 32,
    val cols: Int = 4,
    val rows: Int = 8,
    val displaySizeDp: Float = 48f,
    val groundingOverlapDp: Float = 3f
)

object PetSkins {
    const val SKIN_SHINCHAN_ID = "shinchan"
    const val SKIN_ORANGE_CAT_ID = "orange_cat"
    const val DEFAULT_SKIN_ID = SKIN_SHINCHAN_ID

    val SHINCHAN = PetSkinSpec(
        id = SKIN_SHINCHAN_ID,
        name = "像素蜡笔小新",
        shortLabel = "蜡笔小新",
        subtitle = "64×64 精细像素 · 俏皮台词轮播",
        assetPath = "pets/shinchan/sheet.png",
        frameWidthPx = 64,
        frameHeightPx = 64,
        cols = 4,
        rows = 8,
        displaySizeDp = 52f,
        groundingOverlapDp = 4.5f
    )

    val ORANGE_CAT = PetSkinSpec(
        id = SKIN_ORANGE_CAT_ID,
        name = "像素小橘猫",
        shortLabel = "小橘猫",
        subtitle = "32×32 复古像素 · 橘白条纹猫咪",
        assetPath = "pets/orange_cat/sheet.png",
        frameWidthPx = 32,
        frameHeightPx = 32,
        cols = 4,
        rows = 8,
        displaySizeDp = 48f,
        groundingOverlapDp = 3f
    )

    val all: List<PetSkinSpec> = listOf(SHINCHAN, ORANGE_CAT)

    fun byId(id: String?): PetSkinSpec =
        all.firstOrNull { it.id == id } ?: SHINCHAN
}

/**
 * 宠物只读外部业务信号快照（绝不反向修改 BLE / 发字 / AI / 病历状态）。
 */
data class PetSignalSnapshot(
    val connected: Boolean = false,
    val reconnecting: Boolean = false,
    val usbMounted: Boolean? = null,
    val pcPasteReady: Boolean = false,
    val clipboardSubscribed: Boolean = false,
    val typingActive: Boolean = false,
    val typingPaused: Boolean = false,
    val lastOutputSucceeded: Boolean = false,
    val aiBusy: Boolean = false,
    val hasErrorAlert: Boolean = false,
    val latestClipId: Long = 0L
)

/**
 * 松手拖拽回落参数：供 UI 层从释放点平滑弹性回落至药丸上沿落脚点。
 */
data class PetDragDropResult(
    val releaseTotalXPx: Float,
    val releaseOffsetYPx: Float,
    val landedTrackXPx: Float
)

/**
 * 单帧纯绘制状态快照（供 Compose 最内层绘制读取，零外层重组）。
 */
data class PetRenderState(
    val mood: PetMood = PetMood.IDLE,
    val frameIndex: Int = 0,
    val facingRight: Boolean = true,
    val trackXPx: Float = 0f,
    val dragOffsetXPx: Float = 0f,
    val dragOffsetYPx: Float = 0f,
    val isDragging: Boolean = false,
    val bubbleText: String? = null
) {
    val totalOffsetXPx: Float
        get() = trackXPx + dragOffsetXPx
}
