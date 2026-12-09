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
    fun chunkSlicingKeepsBinderIpcUnderLimit() {
        val sample = "a".repeat(250_000)
        val chunks = ChineseLocalizationLoader.splitIntoChunks(sample)
        assertEquals(3, chunks.size)
        assertEquals(100_000, chunks[0].length)
        assertEquals(100_000, chunks[1].length)
        assertEquals(50_000, chunks[2].length)
        assertEquals(sample, chunks.joinToString(""))
        assertTrue(ChineseLocalizationLoader.splitIntoChunks("").isEmpty())
    }

    @Test
    fun assetScriptsAndDictionaryMatchDesktopParityAndWebViewIsolation() {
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
            assertTrue(zh.contains("isOfficialTopUrl"))
            assertTrue(zh.contains("__agyZhCnCmd"))
            assertTrue(zh.contains("__agyZhCnDictReq"))
            assertTrue(zh.contains("accounts.google.com"))
            assertTrue(zh.contains("aria-placeholder"))
            assertTrue(zh.contains("getZhCnDictChunkCount"))
            assertFalse(zh.contains("cls.indexOf('monaco-')"))
            assertFalse(zh.contains("['placeholder', 'title', 'aria-label']"))
            assertFalse(zh.contains("cur.getAttribute('translate') === 'no'"))
            assertFalse(zh.contains(", .notranslate,"))

            val obs = java.io.File(assetsDir, "session_observer.js").readText()
            assertTrue(obs.contains("attachShadow"))
            assertTrue(obs.contains("contentDocument"))
            assertTrue(obs.contains(".antigravity.google.com"))
            assertTrue(obs.contains("isOfficialTopUrl"))
            assertTrue(obs.contains("__agyObsCmd"))
            assertTrue(obs.contains("monaco-editor"))
            assertFalse(obs.contains("cls.indexOf('monaco-')"))

            val promptScript = AntigravityConfig.buildPromptInjectionScript("请先分析原因", false, "pr_test_1")
            assertTrue(promptScript.contains("RELAYED:"))
            assertTrue(promptScript.contains("isSearchLike"))
            assertTrue(promptScript.contains("beforeinput"))
            assertTrue(promptScript.contains("onPromptCmdResult"))
            assertTrue(AntigravityConfig.NATIVE_FEEL_INJECTION_SCRIPT.contains("accounts.google.com"))
            assertTrue(AntigravityConfig.NATIVE_FEEL_INJECTION_SCRIPT.contains("agyIsSearchInput"))

            val dictFile = java.io.File(assetsDir, "zh_cn_dict.json")
            assertTrue(dictFile.exists())
            val dict = org.json.JSONObject(dictFile.readText(Charsets.UTF_8))
            assertTrue(dict.length() > 4000)

            assertEquals("会话列表", dict.getString("Conversations"))
            assertEquals("搜索对话...", dict.getString("Search for conversations..."))
            assertEquals("提问任何问题，使用 @ 提及，/ 执行操作", dict.getString("Ask anything, @ to mention, / for actions"))
            assertEquals("提供反馈", dict.getString("Give Feedback"))
            assertEquals("设置", dict.getString("Settings"))
            assertEquals("通用常规", dict.getString("General"))
            assertEquals("应用设置", dict.getString("Application"))
            assertEquals("外观", dict.getString("Appearance"))
            assertEquals("快捷键", dict.getString("Shortcuts"))
            assertEquals("通知设置", dict.getString("Notifications"))
            assertEquals("驱动模型", dict.getString("Models"))
            assertEquals("浏览器", dict.getString("Browser"))
            assertEquals("思考中", dict.getString("Thinking"))

            assertFalse(dict.has("Antigravity"))
            assertFalse(dict.has("Low"))
            assertFalse(dict.has("Medium"))
            assertFalse(dict.has("High"))
            assertFalse(dict.has("XHigh"))
            assertFalse(dict.has("now"))
        }
    }
}
