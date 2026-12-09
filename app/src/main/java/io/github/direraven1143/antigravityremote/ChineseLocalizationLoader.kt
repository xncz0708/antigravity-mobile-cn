package io.github.direraven1143.antigravityremote

import android.content.Context

object ChineseLocalizationLoader {
    @Volatile
    private var cachedScript: String? = null

    fun loadScript(context: Context): String {
        cachedScript?.let { return it }
        return synchronized(this) {
            cachedScript ?: runCatching {
                context.assets.open("zh_cn.js").bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.getOrDefault("").also { cachedScript = it }
        }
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
