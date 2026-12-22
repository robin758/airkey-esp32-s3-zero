package com.hidble.phonekeyboard

import org.json.JSONArray
import org.json.JSONObject

/**
 * 统一静态 JSON 资源读取器（从 src/main/resources/airkey/ 加载，同时兼容 Android APK 与纯 JVM 单元测试）。
 */
internal object ResourceJsonLoader {
    private fun loadTextOrNull(name: String): String? = runCatching {
        val path = "airkey/$name"
        val stream = ResourceJsonLoader::class.java.classLoader?.getResourceAsStream(path)
            ?: ResourceJsonLoader::class.java.getResourceAsStream("/$path")
            ?: return@runCatching null
        stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }.getOrNull()

    fun loadObjectOrNull(name: String): JSONObject? =
        loadTextOrNull(name)?.let { runCatching { JSONObject(it) }.getOrNull() }

    fun loadArrayOrNull(name: String): JSONArray? =
        loadTextOrNull(name)?.let { runCatching { JSONArray(it) }.getOrNull() }

    fun loadObject(name: String): JSONObject =
        loadObjectOrNull(name) ?: error("Missing or corrupt bundled resource: airkey/$name")

    fun loadArray(name: String): JSONArray =
        loadArrayOrNull(name) ?: error("Missing or corrupt bundled resource: airkey/$name")

    fun JSONArray.toStringList(): List<String> = List(length()) { optString(it) }
}
