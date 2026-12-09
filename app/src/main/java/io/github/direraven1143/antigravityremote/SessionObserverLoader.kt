package io.github.direraven1143.antigravityremote

import android.content.Context

/**
 * Loads and updates the read-only DOM observer script that handles high-risk button
 * visual borders and background approval/completion alerts independently of UI translation.
 */
object SessionObserverLoader {
    @Volatile
    private var cachedScript: String? = null

    fun loadScript(context: Context): String {
        cachedScript?.let { return it }
        return synchronized(this) {
            cachedScript ?: runCatching {
                context.assets.open("session_observer.js").bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.getOrDefault("").also { cachedScript = it }
        }
    }

    fun buildInjectionScript(
        context: Context,
        alertsEnabled: Boolean,
        dangerHighlightEnabled: Boolean
    ): String {
        val body = loadScript(context)
        if (body.isBlank()) return ""
        return "window.__AGY_EVENT_ALERTS__ = $alertsEnabled;\n" +
            "window.__AGY_DANGER_HIGHLIGHT__ = $dangerHighlightEnabled;\n" +
            body
    }

    fun buildDocumentStartScript(context: Context): String {
        val body = loadScript(context)
        if (body.isBlank()) return ""
        return "try { delete window.__AGY_EVENT_ALERTS__; delete window.__AGY_DANGER_HIGHLIGHT__; } catch (_) {}\n$body"
    }

    fun buildConfigUpdateScript(
        alertsEnabled: Boolean,
        dangerHighlightEnabled: Boolean
    ): String {
        return "window.__AGY_EVENT_ALERTS__ = $alertsEnabled; " +
            "window.__AGY_DANGER_HIGHLIGHT__ = $dangerHighlightEnabled; " +
            "if (typeof window.__agyUpdateObserverConfig === 'function') { " +
            "window.__agyUpdateObserverConfig($alertsEnabled, $dangerHighlightEnabled); }"
    }
}
