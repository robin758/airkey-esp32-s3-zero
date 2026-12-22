package com.hidble.phonekeyboard

import org.json.JSONArray
import org.json.JSONObject

/**
 * 统一静态 JSON 资源读取器（从 src/main/resources/airkey/ 加载，同时兼容 Android APK 与纯 JVM 单元测试）。
 */
internal object ResourceJsonLoader {
    private fun loadText(name: String): String {
        val path = "airkey/$name"
        val stream = ResourceJsonLoader::class.java.classLoader?.getResourceAsStream(path)
            ?: ResourceJsonLoader::class.java.getResourceAsStream("/$path")
            ?: error("Missing bundled resource: $path")
        return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    fun loadObject(name: String): JSONObject = JSONObject(loadText(name))
    fun loadArray(name: String): JSONArray = JSONArray(loadText(name))

    fun JSONArray.toStringList(): List<String> = List(length()) { optString(it) }
}
