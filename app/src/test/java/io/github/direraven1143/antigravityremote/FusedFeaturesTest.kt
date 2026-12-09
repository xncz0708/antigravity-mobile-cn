package io.github.direraven1143.antigravityremote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FusedFeaturesTest {

    @Test
    fun alertCooldownSuppressesForegroundDuplicatesAndUnknownEvents() {
        val now = 1_000_000L
        assertFalse(SessionAlertNotifier.shouldEmitAlert("approval", alertsEnabled = false, isAppInForeground = false, lastSentAtMs = 0L, nowMs = now))
        assertFalse(SessionAlertNotifier.shouldEmitAlert("approval", alertsEnabled = true, isAppInForeground = true, lastSentAtMs = 0L, nowMs = now))
        assertFalse(SessionAlertNotifier.shouldEmitAlert("unknown", alertsEnabled = true, isAppInForeground = false, lastSentAtMs = 0L, nowMs = now))
        assertTrue(SessionAlertNotifier.shouldEmitAlert("approval", alertsEnabled = true, isAppInForeground = false, lastSentAtMs = 0L, nowMs = now))
        assertFalse(
            SessionAlertNotifier.shouldEmitAlert(
                "approval",
                alertsEnabled = true,
                isAppInForeground = false,
                lastSentAtMs = now - 2_000L,
                nowMs = now
            )
        )
        assertTrue(
            SessionAlertNotifier.shouldEmitAlert(
                "completed",
                alertsEnabled = true,
                isAppInForeground = false,
                lastSentAtMs = now - SessionAlertNotifier.ALERT_COOLDOWN_MS - 1L,
                nowMs = now
            )
        )
    }

    @Test
    fun quickPhrasesAndAccountAliasesRoundTripCleanly() {
        assertEquals(CustomQuickPhrases.DEFAULT_PHRASES, CustomQuickPhrases.decodeJson(null))
        assertTrue(CustomQuickPhrases.decodeJson("[]").isEmpty())

        val sample = listOf(QuickPhrase("检查单测", "请运行全部单测并总结结果", autoSubmit = true))
        val encoded = CustomQuickPhrases.encodeJson(sample)
        assertEquals(sample, CustomQuickPhrases.decodeJson(encoded))

        val aliases = mapOf(0 to "主号", 2 to "测试号")
        assertEquals(aliases, CustomQuickPhrases.decodeAccountAliases(CustomQuickPhrases.encodeAccountAliases(aliases)))
    }

    @Test
    fun scriptConfigBuildersReflectBooleanFlags() {
        val zhOff = ChineseLocalizationLoader.buildToggleScript(false)
        assertTrue(zhOff.contains("window.__AGY_ZH_CN_ENABLED__ = false"))
        assertTrue(zhOff.contains("window.__agySetZhCnEnabled(false)"))

        val zhRescan = ChineseLocalizationLoader.buildRescanScript(true)
        assertTrue(zhRescan.contains("window.__AGY_ZH_CN_ENABLED__ = true"))
        assertTrue(zhRescan.contains("window.__agyRescanZhCn()"))

        val obs = SessionObserverLoader.buildConfigUpdateScript(alertsEnabled = true, dangerHighlightEnabled = false)
        assertTrue(obs.contains("window.__AGY_EVENT_ALERTS__ = true"))
        assertTrue(obs.contains("window.__AGY_DANGER_HIGHLIGHT__ = false"))
        assertTrue(obs.contains("window.__agyUpdateObserverConfig(true, false)"))
    }

    @Test
    fun assetScriptsIncludeShadowDomAndSubdomainSupport() {
        val candidates = listOf(
            java.io.File("src/main/assets"),
            java.io.File("app/src/main/assets")
        )
        val assetsDir = candidates.firstOrNull { it.isDirectory }
        if (assetsDir != null) {
            val zh = java.io.File(assetsDir, "zh_cn.js").readText()
            assertTrue(zh.contains("attachShadow"))
            assertTrue(zh.contains("contentDocument"))
            assertTrue(zh.contains(".antigravity.google.com"))
            assertTrue(zh.contains("aria-placeholder"))

            val obs = java.io.File(assetsDir, "session_observer.js").readText()
            assertTrue(obs.contains("attachShadow"))
            assertTrue(obs.contains("contentDocument"))
            assertTrue(obs.contains(".antigravity.google.com"))
        }
    }
}
