package io.github.direraven1143.antigravityremote

import android.content.Context

object ChineseLocalizationLoader {
    private const val DICT_ASSET_NAME = "zh_cn_dict.json"
    private const val SCRIPT_ASSET_NAME = "zh_cn.js"
    internal const val CHUNK_CHAR_SIZE = 100_000

    @Volatile
    private var cachedScript: String? = null

    @Volatile
    private var cachedDictChunks: List<String>? = null

    fun loadScript(context: Context): String {
        cachedScript?.let { return it }
        return synchronized(this) {
            cachedScript ?: runCatching {
                context.assets.open(SCRIPT_ASSET_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.getOrDefault("").also { cachedScript = it }
        }
    }

    internal fun splitIntoChunks(raw: String, chunkSize: Int = CHUNK_CHAR_SIZE): List<String> {
        if (raw.isEmpty() || chunkSize <= 0) return emptyList()
        val result = ArrayList<String>((raw.length + chunkSize - 1) / chunkSize)
        var start = 0
        while (start < raw.length) {
            val end = minOf(start + chunkSize, raw.length)
            result.add(raw.substring(start, end))
            start = end
        }
        return result
    }

    private fun loadDictChunks(context: Context): List<String> {
        cachedDictChunks?.let { return it }
        return synchronized(this) {
            cachedDictChunks ?: runCatching {
                val raw = context.assets.open(DICT_ASSET_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
                splitIntoChunks(raw, CHUNK_CHAR_SIZE)
            }.getOrDefault(emptyList()).also { cachedDictChunks = it }
        }
    }

    fun getDictChunkCount(context: Context): Int = loadDictChunks(context).size

    fun getDictChunk(context: Context, index: Int): String {
        val chunks = loadDictChunks(context)
        return if (index in chunks.indices) chunks[index] else ""
    }

    fun buildInjectionScript(context: Context, enabled: Boolean): String {
        val body = loadScript(context)
        if (body.isBlank()) return ""
        return "window.__AGY_ZH_CN_ENABLED__ = $enabled;\n$body"
    }

    fun buildDocumentStartScript(context: Context): String {
        val body = loadScript(context)
        if (body.isBlank()) return ""
        return "try { delete window.__AGY_ZH_CN_ENABLED__; } catch (_) { window.__AGY_ZH_CN_ENABLED__ = undefined; }\n$body"
    }

    fun buildToggleScript(enabled: Boolean): String {
        return "window.__AGY_ZH_CN_ENABLED__ = $enabled; if (typeof window.__agySetZhCnEnabled === 'function') { window.__agySetZhCnEnabled($enabled); }"
    }

    fun buildRescanScript(enabled: Boolean): String {
        return "window.__AGY_ZH_CN_ENABLED__ = $enabled; if (typeof window.__agyRescanZhCn === 'function') { window.__agyRescanZhCn(); }"
    }
}
