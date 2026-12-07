package com.hidble.phonekeyboard.ui.pet

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 像素宠物精灵图离线解码与轻量缓存：
 * - 关闭系统密度缩放（inScaled = false），保持原始 32×32 像素网格零插值；
 * - 仅在宠物开启时按需于 Dispatchers.IO 异步加载，关闭时零解码开销。
 */
object PixelPetAssets {
    private val cacheLock = Any()
    private val cache = HashMap<String, ImageBitmap>()

    fun peek(skin: PetSkinSpec): ImageBitmap? = synchronized(cacheLock) {
        cache[skin.assetPath]
    }

    suspend fun load(context: Context, skin: PetSkinSpec): ImageBitmap? {
        peek(skin)?.let { return it }
        val appContext = context.applicationContext
        val decoded = withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply {
                    inScaled = false
                }
                appContext.assets.open(skin.assetPath).use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
                }
            }.getOrNull()
        } ?: return null

        synchronized(cacheLock) {
            cache[skin.assetPath] = decoded
        }
        return decoded
    }
}
